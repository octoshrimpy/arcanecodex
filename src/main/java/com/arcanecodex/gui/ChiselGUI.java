package com.arcanecodex.gui;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.commands.CodexCommand;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

/**
 * Builds the Enchantment Chisel selection GUI.
 *
 * When a player right-clicks an enchanted item while holding the Chisel,
 * this GUI opens showing all enchantments on the target item.
 * The player clicks one to extract it into an Enchanted Book.
 *
 * Layout (27-slot chest, 3 rows):
 *   Row 1: Target item display + info
 *   Row 2: Enchantment options (one per enchantment on the item)
 *   Row 3: Cancel button
 *
 * Clicking an enchantment:
 * 1. Removes that enchantment from the target item
 * 2. Creates an Enchanted Book with the removed enchantment
 * 3. Consumes 1 durability from the Chisel
 * 4. Closes the GUI
 */
public class ChiselGUI {

    private final ArcaneCodex plugin;

    private static final Component TITLE = Component.text("Enchantment Chisel", NamedTextColor.LIGHT_PURPLE);

    public ChiselGUI(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    /**
     * Build the Chisel selection inventory for a target item.
     *
     * @param player the player using the chisel
     * @param targetItem the enchanted item to extract from
     * @return the inventory, or null if the item has no enchantments
     */
    public Inventory buildChiselInventory(Player player, ItemStack targetItem) {
        if (targetItem == null || targetItem.getEnchantments().isEmpty()) {
            return null;
        }

        Map<Enchantment, Integer> enchants = targetItem.getEnchantments();
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);

        // Row 1, slot 4: Display the target item (clone, for reference only)
        ItemStack display = targetItem.clone();
        var displayMeta = display.getItemMeta();
        if (displayMeta != null) {
            List<Component> lore = new java.util.ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text("Select an enchantment below to extract", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false));
            displayMeta.lore(lore);
            display.setItemMeta(displayMeta);
        }
        inv.setItem(4, display);

        // Row 2: One icon per enchantment (slots 9-17, max 9 enchantments)
        int slot = 9;
        for (var entry : enchants.entrySet()) {
            if (slot > 17) break; // Max 9 enchantments displayed

            Enchantment enchant = entry.getKey();
            int level = entry.getValue();

            ItemStack icon = new ItemStack(Material.ENCHANTED_BOOK);
            var meta = icon.getItemMeta();
            meta.displayName(Component.text(
                    formatEnchantmentName(enchant) + " " + CodexCommand.toRoman(level),
                    NamedTextColor.AQUA
            ).decoration(TextDecoration.ITALIC, false));

            boolean returnsBook = plugin.getConfigManager().doesChiselReturnBook();
            meta.lore(List.of(
                    Component.text(returnsBook
                                    ? "Click to extract to Enchanted Book"
                                    : "Click to remove (enchantment destroyed)",
                            returnsBook ? NamedTextColor.GREEN : NamedTextColor.RED)
                            .decoration(TextDecoration.ITALIC, false)
            ));

            icon.setItemMeta(meta);
            inv.setItem(slot, icon);
            slot++;
        }

        // Row 3, slot 22: Cancel button
        ItemStack cancel = new ItemStack(Material.BARRIER);
        var cancelMeta = cancel.getItemMeta();
        cancelMeta.displayName(Component.text("Cancel", NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));
        cancel.setItemMeta(cancelMeta);
        inv.setItem(22, cancel);

        return inv;
    }

    /**
     * Format a Bukkit Enchantment into a human-readable name.
     * E.g., SHARPNESS → "Sharpness", FIRE_ASPECT → "Fire Aspect"
     */
    public static String formatEnchantmentName(Enchantment enchantment) {
        String key = enchantment.getKey().getKey();
        String[] parts = key.split("_");
        StringBuilder name = new StringBuilder();
        for (String part : parts) {
            if (!name.isEmpty()) name.append(" ");
            name.append(part.substring(0, 1).toUpperCase()).append(part.substring(1).toLowerCase());
        }
        return name.toString();
    }
}
