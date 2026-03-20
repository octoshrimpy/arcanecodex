package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.gui.ChiselGUI;
import com.arcanecodex.gui.GUIManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Handles the Enchantment Chisel tool for targeted enchantment removal.
 *
 * Usage:
 * 1. Player holds the Chisel in their main hand
 * 2. Right-clicks on an enchanted item in their inventory (or uses a command)
 *    OR: Right-clicks while sneaking to open a selection GUI
 * 3. GUI shows all enchantments on the target item
 * 4. Player clicks one to extract it
 *
 * Result:
 * - Selected enchantment is removed from the target item
 * - An Enchanted Book with that enchantment is created (if config: returns_book = true)
 * - OR: the enchantment is simply destroyed (if config: returns_book = false)
 * - Chisel loses 1 durability
 * - All other enchantments on the target remain untouched
 *
 * This is the surgical alternative to the grindstone (which strips ALL enchantments).
 */
public class ChiselListener implements Listener {

    private final ArcaneCodex plugin;

    /** Tracks which item the player is chiseling (for the GUI interaction) */
    private final Map<UUID, ItemStack> chiselTargets = new HashMap<>();

    public ChiselListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    /**
     * Detect when a player right-clicks while holding the Chisel.
     * Opens a GUI to select an item from their inventory to chisel.
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player player = event.getPlayer();
        ItemStack mainHand = player.getInventory().getItemInMainHand();

        if (!isChisel(mainHand)) return;
        if (!player.hasPermission("arcanecodex.chisel")) {
            player.sendMessage(Component.text("You don't have permission to use the Chisel.", NamedTextColor.RED));
            return;
        }

        event.setCancelled(true);

        // For now: chisel the item in the off-hand
        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (offHand.getType().isAir() || offHand.getEnchantments().isEmpty()) {
            player.sendMessage(Component.text(
                    "Hold an enchanted item in your off-hand, then right-click with the Chisel.",
                    NamedTextColor.YELLOW));
            return;
        }

        // Store the target and open the Chisel GUI
        chiselTargets.put(player.getUniqueId(), offHand);
        plugin.getGuiManager().openChisel(player, offHand);
    }

    /**
     * Handle clicks in the Chisel GUI.
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        GUIManager.GUISession session = plugin.getGuiManager().getSession(player.getUniqueId());
        if (session == null || session.type() != GUIManager.GUIType.CHISEL) return;

        event.setCancelled(true);

        int slot = event.getRawSlot();

        // Cancel button (slot 22)
        if (slot == 22) {
            player.closeInventory();
            return;
        }

        // Enchantment selection (slots 9-17)
        if (slot >= 9 && slot <= 17) {
            handleEnchantmentExtraction(player, slot - 9);
        }
    }

    /**
     * Clean up when the Chisel GUI is closed.
     */
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            chiselTargets.remove(player.getUniqueId());
            plugin.getGuiManager().clearSession(player.getUniqueId());
        }
    }

    /**
     * Extract a specific enchantment from the target item.
     *
     * @param player the player using the chisel
     * @param enchantmentIndex index of the enchantment to extract (order from getEnchantments)
     */
    private void handleEnchantmentExtraction(Player player, int enchantmentIndex) {
        ItemStack target = chiselTargets.get(player.getUniqueId());
        if (target == null || target.getEnchantments().isEmpty()) return;

        // Get the enchantment at the given index
        List<Map.Entry<Enchantment, Integer>> enchantList = new ArrayList<>(target.getEnchantments().entrySet());
        if (enchantmentIndex >= enchantList.size()) return;

        Map.Entry<Enchantment, Integer> chosen = enchantList.get(enchantmentIndex);
        Enchantment enchant = chosen.getKey();
        int level = chosen.getValue();

        // Remove enchantment from target item
        target.removeEnchantment(enchant);

        // Roll for extraction outcome
        double roll = ThreadLocalRandom.current().nextDouble();
        double successChance = plugin.getConfigManager().getChiselSuccessChance();
        double partialChance = plugin.getConfigManager().getChiselPartialChance();
        String enchantName = ChiselGUI.formatEnchantmentName(enchant);

        if (plugin.getConfigManager().doesChiselReturnBook() && roll < successChance) {
            // Full success: book at original level
            ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
            EnchantmentStorageMeta bookMeta = (EnchantmentStorageMeta) book.getItemMeta();
            bookMeta.addStoredEnchant(enchant, level, true);
            book.setItemMeta(bookMeta);
            giveItem(player, book);

            player.sendMessage(Component.text(
                    "Extracted " + enchantName + " " + com.arcanecodex.commands.CodexCommand.toRoman(level),
                    NamedTextColor.GREEN));

        } else if (plugin.getConfigManager().doesChiselReturnBook() && roll < successChance + partialChance && level > 1) {
            // Partial success: book at one level lower
            int reducedLevel = level - 1;
            ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
            EnchantmentStorageMeta bookMeta = (EnchantmentStorageMeta) book.getItemMeta();
            bookMeta.addStoredEnchant(enchant, reducedLevel, true);
            book.setItemMeta(bookMeta);
            giveItem(player, book);

            player.sendMessage(Component.text(
                    "The extraction was imprecise... recovered " + enchantName + " " +
                    com.arcanecodex.commands.CodexCommand.toRoman(reducedLevel),
                    NamedTextColor.YELLOW));

        } else {
            // Complete fail: essence dust of the enchantment's school
            String enchantKey = enchant.getKey().getKey();
            var enchantData = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
            String essenceType = enchantData != null ? enchantData.essenceType() : "arcane";
            int dustCount = Math.max(1, level);

            ItemStack dust = plugin.getEssenceDust().createEssence(essenceType);
            if (dust != null) {
                dust.setAmount(dustCount);
                giveItem(player, dust);
            }

            player.sendMessage(Component.text(
                    "The enchantment shattered! Salvaged " + dustCount + " essence dust.",
                    NamedTextColor.RED));
        }

        // Damage the chisel (1 durability per extraction)
        ItemStack chisel = player.getInventory().getItemInMainHand();
        if (isChisel(chisel) && chisel.getItemMeta() instanceof Damageable damageable) {
            int maxDura = plugin.getConfigManager().getChiselDurability();
            damageable.setDamage(damageable.getDamage() + 1);
            if (damageable.getDamage() >= maxDura) {
                chisel.setAmount(0); // Break the chisel
                player.sendMessage(Component.text("Your Enchantment Chisel broke!", NamedTextColor.RED));
            } else {
                chisel.setItemMeta(damageable);
            }
        }

        // Close GUI
        player.closeInventory();
    }

    /**
     * Check if an item is the Enchantment Chisel.
     */
    public boolean isChisel(ItemStack item) {
        if (item == null || item.getType() != Material.AMETHYST_SHARD) return false;
        if (!item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(plugin.key("chisel"), PersistentDataType.BYTE);
    }

    private void giveItem(Player player, ItemStack item) {
        var overflow = player.getInventory().addItem(item);
        for (ItemStack dropped : overflow.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), dropped);
        }
    }
}
