package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.gui.ChiselGUI;
import com.arcanecodex.ui.ArcaneMenuHolder;
import com.arcanecodex.ui.MenuItems;
import com.arcanecodex.ui.MenuType;
import com.arcanecodex.ui.UiSession;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Handles the Enchantment Chisel tool for targeted enchantment removal.
 */
public class ChiselListener implements Listener {

    private final ArcaneCodex plugin;

    public ChiselListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    private MenuItems menuItems() {
        return plugin.getGuiManager().getMenuItems();
    }

    /**
     * Detect when a player right-clicks while holding the Chisel.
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

        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (offHand.getType().isAir() || offHand.getEnchantments().isEmpty()) {
            player.sendMessage(Component.text(
                    "Hold an enchanted item in your off-hand, then right-click with the Chisel.",
                    NamedTextColor.YELLOW));
            return;
        }

        // Store the target in session and open the Chisel GUI
        UiSession session = plugin.getGuiManager().getSessionStore().session(player.getUniqueId());
        session.setChiselTarget(offHand);
        plugin.getGuiManager().openChisel(player, offHand);
    }

    /**
     * Handle clicks in the Chisel GUI.
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof ArcaneMenuHolder holder)) return;
        if (holder.menuType() != MenuType.CHISEL) return;

        event.setCancelled(true);

        String action = menuItems().action(event.getCurrentItem());
        if (action == null) return;

        switch (action) {
            case "cancel" -> player.closeInventory();
            case "extract" -> {
                String id = menuItems().id(event.getCurrentItem());
                if (id != null) {
                    handleEnchantmentExtraction(player, Integer.parseInt(id));
                }
            }
        }
    }

    /**
     * Clean up when the Chisel GUI is closed.
     */
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof ArcaneMenuHolder holder)) return;
        if (holder.menuType() != MenuType.CHISEL) return;

        plugin.getGuiManager().getSessionStore().clear(player.getUniqueId());
    }

    /**
     * Extract a specific enchantment from the target item.
     */
    private void handleEnchantmentExtraction(Player player, int enchantmentIndex) {
        UiSession session = plugin.getGuiManager().getSessionStore().session(player.getUniqueId());
        ItemStack target = session.chiselTarget();
        if (target == null || target.getEnchantments().isEmpty()) return;

        List<Map.Entry<Enchantment, Integer>> enchantList = new ArrayList<>(target.getEnchantments().entrySet());
        if (enchantmentIndex >= enchantList.size()) return;

        Map.Entry<Enchantment, Integer> chosen = enchantList.get(enchantmentIndex);
        Enchantment enchant = chosen.getKey();
        int level = chosen.getValue();

        target.removeEnchantment(enchant);

        double roll = ThreadLocalRandom.current().nextDouble();
        double successChance = plugin.getConfigManager().getChiselSuccessChance();
        double partialChance = plugin.getConfigManager().getChiselPartialChance();
        String enchantName = ChiselGUI.formatEnchantmentName(enchant);

        if (plugin.getConfigManager().doesChiselReturnBook() && roll < successChance) {
            ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
            EnchantmentStorageMeta bookMeta = (EnchantmentStorageMeta) book.getItemMeta();
            bookMeta.addStoredEnchant(enchant, level, true);
            book.setItemMeta(bookMeta);
            giveItem(player, book);

            player.sendMessage(Component.text(
                    "Extracted " + enchantName + " " + com.arcanecodex.commands.CodexCommand.toRoman(level),
                    NamedTextColor.GREEN));

        } else if (plugin.getConfigManager().doesChiselReturnBook() && roll < successChance + partialChance && level > 1) {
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

        // Damage the chisel
        ItemStack chisel = player.getInventory().getItemInMainHand();
        if (isChisel(chisel) && chisel.getItemMeta() instanceof Damageable damageable) {
            int maxDura = plugin.getConfigManager().getChiselDurability();
            damageable.setDamage(damageable.getDamage() + 1);
            if (damageable.getDamage() >= maxDura) {
                chisel.setAmount(0);
                player.sendMessage(Component.text("Your Enchantment Chisel broke!", NamedTextColor.RED));
            } else {
                chisel.setItemMeta(damageable);
            }
        }

        plugin.getAdvancementManager().grant(player, "surgical_extraction");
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
