package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.items.ArcaneItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import com.arcanecodex.ui.ArcaneMenuHolder;
import com.arcanecodex.ui.MenuType;
import com.arcanecodex.teleport.WaystoneData;

public final class WaystoneInteractListener implements Listener {

    private final ArcaneCodex plugin;

    public WaystoneInteractListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block block = event.getClickedBlock();
        if (block == null || !plugin.getWaystoneRegistry().isWaystone(block.getLocation())) return;

        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItemInMainHand();
        String heldId = plugin.getArcaneItems().id(held);

        if (plugin.getArcaneItems().isWayfinderPage(held) && player.isSneaking()) {
            return;
        }

        event.setCancelled(true);
        boolean firstDiscovery = plugin.getWaystoneRegistry().discover(player, block.getLocation());
        if (firstDiscovery) {
            plugin.getApiImpl().fireWaystoneDiscovered(player, block.getLocation());
            plugin.getAdvancementManager().grant(player, "waystone_discovered");
        }

        if (ArcaneItems.SOUL_LINK.equals(heldId) && player.isSneaking()) {
            plugin.getSoulLinkManager().bind(player, block.getLocation().clone().add(0.5, 1.0, 0.5));
            held.setAmount(held.getAmount() - 1);
            plugin.getAdvancementManager().grant(player, "soul_linked");
            player.sendActionBar(Component.text("Soul Link bound", NamedTextColor.GREEN));
            return;
        }

        if (firstDiscovery) {
            player.sendActionBar(Component.text("Waystone discovered", NamedTextColor.GREEN));
        }
        plugin.getGuiManager().openWaystoneSelect(player, "waystone", 0, WaystoneData.key(block.getLocation()));
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof ArcaneMenuHolder holder)) return;
        if (holder.menuType() != MenuType.WAYSTONE_SELECT) return;

        event.setCancelled(true);
        String action = plugin.getGuiManager().getMenuItems().action(event.getCurrentItem());
        if ("close".equals(action)) {
            player.closeInventory();
            return;
        }
        String[] payload = holder.payload().split("\\|", 3);
        String mode = payload[0];
        int page = payload.length > 1 ? parsePage(payload[1]) : 0;
        String currentWaystoneKey = payload.length > 2 && !payload[2].isEmpty() ? payload[2] : null;
        if ("page_prev".equals(action)) {
            plugin.getGuiManager().openWaystoneSelect(player, mode, Math.max(0, page - 1), currentWaystoneKey);
            return;
        }
        if ("page_next".equals(action)) {
            plugin.getGuiManager().openWaystoneSelect(player, mode, page + 1, currentWaystoneKey);
            return;
        }
        if (!"waystone_select".equals(action)) return;

        String key = plugin.getGuiManager().getMenuItems().id(event.getCurrentItem());
        if (key != null && key.equals(currentWaystoneKey)) {
            player.sendActionBar(Component.text("You are already at this Waystone", NamedTextColor.YELLOW));
            return;
        }
        var data = plugin.getWaystoneRegistry().byKey(key);
        if (data == null) return;

        player.closeInventory();
        if ("warpstone".equals(mode)) {
            int seconds = plugin.getConfigManager().getTeleportChannelSeconds("warpstone", 10);
            plugin.getTeleportManager().channel(player, data.location().clone().add(0.5, 1.0, 0.5),
                    seconds, () -> consumeHeld(player, ArcaneItems.WARPSTONE));
        } else {
            int cost = plugin.getConfigManager().getWaystoneTravelCost();
            if (cost > 0 && !consumeCatalyst(player, cost)) {
                player.sendActionBar(Component.text("Route requires " + cost + " Catalyst", NamedTextColor.RED));
                return;
            }
            plugin.getTeleportManager().instant(player, data.location().clone().add(0.5, 1.0, 0.5), null);
        }
    }

    private void consumeHeld(Player player, String id) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (plugin.getArcaneItems().is(held, id)) held.setAmount(held.getAmount() - 1);
    }

    private boolean consumeCatalyst(Player player, int amount) {
        int available = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (plugin.getArcaneItems().is(item, ArcaneItems.CATALYST)) available += item.getAmount();
        }
        if (available < amount) return false;

        int remaining = amount;
        var contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (!plugin.getArcaneItems().is(item, ArcaneItems.CATALYST)) continue;
            int take = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - take);
            remaining -= take;
        }
        return remaining == 0;
    }

    private int parsePage(String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
