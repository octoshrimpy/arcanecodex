package com.arcanecodex.gui;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.commands.CodexCommand;
import com.arcanecodex.enchanting.EnchantmentData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Chest GUI for selecting an enchantment to apply at the smithing table.
 *
 * Opens when the player clicks the result slot in the smithing table while
 * Essence Dust is in the left slot. The smithing table closes and items return
 * to player inventory; this GUI then handles the selection and direct application.
 *
 * Layout (27-slot chest):
 *   Row 1, slot 4: Target item display
 *   Row 2: Enchantment options (up to 9)
 *   Row 3, slot 22: Cancel
 *
 * Clicking an enchantment:
 *   1. Validates the player still has the required essence + catalyst + item
 *   2. Consumes essence (amount = level × essence_per_level) + 1 catalyst
 *   3. Applies the enchantment to the item
 *   4. Closes the GUI
 */
public class SmithingEnchantGUI {

    private final ArcaneCodex plugin;

    private static final Component TITLE = Component.text("Select Enchantment", NamedTextColor.DARK_PURPLE);

    public SmithingEnchantGUI(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    /**
     * Build the enchantment selection inventory.
     *
     * @param player         the player
     * @param available      list of compatible enchantments the player knows
     * @param targetItem     the item to be enchanted (for display only)
     * @param essenceType    the essence type required
     * @param catalystMat    the catalyst material required
     */
    public Inventory buildEnchantInventory(Player player, List<EnchantmentData> available,
                                            ItemStack targetItem, String essenceType, Material catalystMat) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);

        // Row 1, slot 4: Target item info
        ItemStack display = targetItem.clone();
        var displayMeta = display.getItemMeta();
        if (displayMeta != null) {
            List<Component> lore = displayMeta.hasLore() ? new ArrayList<>(displayMeta.lore()) : new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text("Select an enchantment below", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Essence: " + capitalize(essenceType), NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Catalyst: " + formatMaterial(catalystMat), NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
            displayMeta.lore(lore);
            display.setItemMeta(displayMeta);
        }
        inv.setItem(4, display);

        // Row 2: Enchantment options (slots 9–17, max 9)
        var codex = plugin.getCodexManager().getCodex(player);
        int catalystMaxLevel = getCatalystMaxLevel(catalystMat);

        for (int i = 0; i < Math.min(available.size(), 9); i++) {
            EnchantmentData data = available.get(i);
            int level = Math.min(codex.getKnownLevel(data.key()), catalystMaxLevel);
            int essenceCost = level * plugin.getConfigManager().getEssencePerLevel();

            ItemStack icon = new ItemStack(Material.ENCHANTED_BOOK);
            var meta = icon.getItemMeta();
            meta.displayName(Component.text(
                    data.displayName() + " " + CodexCommand.toRoman(level),
                    NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));

            meta.lore(List.of(
                    Component.text("Essence cost: " + essenceCost + "x " + capitalize(essenceType),
                            NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.text("Applies to: " + data.applicableItems(),
                            NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.empty(),
                    Component.text("Click to apply", NamedTextColor.GREEN)
                            .decoration(TextDecoration.ITALIC, false)
            ));

            icon.setItemMeta(meta);
            inv.setItem(9 + i, icon);
        }

        // Row 3, slot 22: Cancel
        ItemStack cancel = new ItemStack(Material.BARRIER);
        var cancelMeta = cancel.getItemMeta();
        cancelMeta.displayName(Component.text("Cancel", NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));
        cancel.setItemMeta(cancelMeta);
        inv.setItem(22, cancel);

        return inv;
    }

    // ─── Utilities ───

    private int getCatalystMaxLevel(Material material) {
        return switch (material) {
            case LAPIS_LAZULI     -> plugin.getConfigManager().getCatalystMaxLevel("lapis");
            case LAPIS_BLOCK      -> plugin.getConfigManager().getCatalystMaxLevel("lapis_block");
            case AMETHYST_BLOCK   -> plugin.getConfigManager().getCatalystMaxLevel("amethyst_block");
            case EMERALD_BLOCK    -> plugin.getConfigManager().getCatalystMaxLevel("emerald_block");
            case DIAMOND_BLOCK    -> plugin.getConfigManager().getCatalystMaxLevel("diamond_block");
            case NETHER_STAR      -> 99;
            default               -> 1;
        };
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    private String formatMaterial(Material mat) {
        return mat.name().replace("_", " ").toLowerCase();
    }
}
