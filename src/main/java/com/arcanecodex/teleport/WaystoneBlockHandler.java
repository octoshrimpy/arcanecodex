package com.arcanecodex.teleport;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.items.ArcaneItems;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

public final class WaystoneBlockHandler implements Listener {

    private final ArcaneCodex plugin;

    public WaystoneBlockHandler(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        if (!plugin.getArcaneItems().is(event.getItemInHand(), ArcaneItems.WAYSTONE)) return;
        plugin.getWaystoneRegistry().register(event.getBlockPlaced().getLocation(), event.getPlayer().getUniqueId(),
                customWaystoneName(event.getItemInHand()));
        if (plugin.getWaystoneRegistry().discover(event.getPlayer(), event.getBlockPlaced().getLocation())) {
            plugin.getApiImpl().fireWaystoneDiscovered(event.getPlayer(), event.getBlockPlaced().getLocation());
            plugin.getAdvancementManager().grant(event.getPlayer(), "waystone_discovered");
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        if (!plugin.getWaystoneRegistry().isWaystone(event.getBlock().getLocation())) return;
        WaystoneData data = plugin.getWaystoneRegistry().at(event.getBlock().getLocation());
        boolean owner = data != null && event.getPlayer().getUniqueId().equals(data.owner());
        if (!owner && !event.getPlayer().hasPermission("arcanecodex.admin")) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(net.kyori.adventure.text.Component.text(
                    "Only the owner can break this Waystone.", net.kyori.adventure.text.format.NamedTextColor.RED));
            return;
        }
        plugin.getWaystoneRegistry().remove(event.getBlock().getLocation());
    }

    private String customWaystoneName(ItemStack item) {
        if (item == null || !item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) return null;
        String name = PlainTextComponentSerializer.plainText().serialize(item.getItemMeta().displayName());
        return "Waystone".equals(name) ? null : name;
    }
}
