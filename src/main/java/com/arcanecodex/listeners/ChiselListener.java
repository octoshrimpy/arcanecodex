package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.gui.ChiselGUI;
import com.arcanecodex.ui.ArcaneMenuHolder;
import com.arcanecodex.ui.MenuItems;
import com.arcanecodex.ui.MenuType;
import com.arcanecodex.ui.UiSession;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Lectern;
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
            player.sendActionBar(Component.text("You don't have permission to use the Chisel.", NamedTextColor.RED));
            return;
        }

        event.setCancelled(true);

        Block clicked = event.getClickedBlock();
        if (clicked == null || clicked.getType() != Material.LECTERN) {
            player.sendActionBar(Component.text(
                    "Use the Chisel on a Lectern with a writable book.",
                    NamedTextColor.YELLOW));
            return;
        }

        ItemStack offHand = player.getInventory().getItemInOffHand();
        if (offHand.getType().isAir() || offHand.getEnchantments().isEmpty()) {
            player.sendActionBar(Component.text(
                    "Hold an enchanted item in off-hand, then right-click the Lectern.",
                    NamedTextColor.YELLOW));
            return;
        }

        if (plugin.getConfigManager().doesChiselReturnBook() && !hasWritableBook(clicked)) {
            player.sendActionBar(Component.text(
                    "Place a writable book on the Lectern first.",
                    NamedTextColor.YELLOW));
            return;
        }

        // Store the target in session and open the Chisel GUI
        UiSession session = plugin.getGuiManager().getSessionStore().session(player.getUniqueId());
        session.setChiselTarget(offHand);
        session.setChiselLectern(clicked.getLocation());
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

        boolean returnsBook = plugin.getConfigManager().doesChiselReturnBook();
        if (returnsBook && !hasWritableBook(session.chiselLectern())) {
            player.sendActionBar(Component.text("The Lectern needs a writable book.", NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        target.removeEnchantment(enchant);

        double roll = ThreadLocalRandom.current().nextDouble();
        double successChance = plugin.getConfigManager().getChiselSuccessChance();
        double partialChance = plugin.getConfigManager().getChiselPartialChance();
        String enchantName = ChiselGUI.formatEnchantmentName(enchant);

        if (returnsBook && roll < successChance) {
            ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
            EnchantmentStorageMeta bookMeta = (EnchantmentStorageMeta) book.getItemMeta();
            bookMeta.addStoredEnchant(enchant, level, true);
            book.setItemMeta(bookMeta);
            consumeLecternBook(session.chiselLectern());
            giveItem(player, book);

            player.sendActionBar(Component.text(
                    "Extracted " + enchantName + " " + com.arcanecodex.commands.CodexCommand.toRoman(level),
                    NamedTextColor.GREEN));

        } else if (returnsBook && roll < successChance + partialChance && level > 1) {
            int reducedLevel = level - 1;
            ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
            EnchantmentStorageMeta bookMeta = (EnchantmentStorageMeta) book.getItemMeta();
            bookMeta.addStoredEnchant(enchant, reducedLevel, true);
            book.setItemMeta(bookMeta);
            consumeLecternBook(session.chiselLectern());
            giveItem(player, book);

            player.sendActionBar(Component.text(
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

            if (returnsBook) {
                consumeLecternBook(session.chiselLectern());
            }

            player.sendActionBar(Component.text(
                    "The enchantment shattered! Salvaged " + dustCount + " essence dust.",
                    NamedTextColor.RED));
            player.sendMessage(Component.text(
                    "Enchantment shattered — salvaged " + dustCount + " " + essenceType + " essence",
                    NamedTextColor.RED));
        }

        // Damage the chisel
        ItemStack chisel = player.getInventory().getItemInMainHand();
        if (isChisel(chisel) && chisel.getItemMeta() instanceof Damageable damageable) {
            int maxDura = plugin.getConfigManager().getChiselDurability();
            damageable.setMaxDamage(maxDura);
            damageable.setDamage(damageable.getDamage() + level);
            if (damageable.getDamage() >= maxDura) {
                chisel.setAmount(0);
                player.sendActionBar(Component.text("Your Enchantment Chisel broke!", NamedTextColor.RED));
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

    private boolean hasWritableBook(Location location) {
        if (location == null || location.getWorld() == null) return false;
        return hasWritableBook(location.getBlock());
    }

    private boolean hasWritableBook(Block block) {
        if (block == null || block.getType() != Material.LECTERN) return false;
        BlockState state = block.getState();
        if (!(state instanceof Lectern lectern)) return false;
        ItemStack book = lectern.getInventory().getItem(0);
        return book != null && book.getType() == Material.WRITABLE_BOOK;
    }

    private void consumeLecternBook(Location location) {
        if (location == null || location.getWorld() == null) return;
        BlockState state = location.getBlock().getState();
        if (!(state instanceof Lectern lectern)) return;
        ItemStack book = lectern.getInventory().getItem(0);
        if (book == null || book.getType() != Material.WRITABLE_BOOK) return;
        if (book.getAmount() <= 1) {
            lectern.getInventory().setItem(0, null);
        } else {
            book.setAmount(book.getAmount() - 1);
            lectern.getInventory().setItem(0, book);
        }
    }
}
