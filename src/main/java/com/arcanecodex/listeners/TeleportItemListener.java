package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.items.ArcaneItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.ThreadLocalRandom;

public final class TeleportItemListener implements Listener {

    private final ArcaneCodex plugin;

    public TeleportItemListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        ItemStack item = event.getItem();
        String id = plugin.getArcaneItems().id(item);
        if (id == null) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        switch (id) {
            case ArcaneItems.RECALL_CRYSTAL -> {
                event.setCancelled(true);
                Location destination = plugin.getWaystoneRegistry().lastDiscovered(player);
                int seconds = plugin.getConfigManager().getTeleportChannelSeconds("recall", 8);
                plugin.getTeleportManager().channel(player, destination, seconds,
                        () -> consumeMainHand(player, ArcaneItems.RECALL_CRYSTAL, 1));
            }
            case ArcaneItems.WARPSTONE -> {
                event.setCancelled(true);
                plugin.getGuiManager().openWaystoneSelect(player, "warpstone");
            }
            case ArcaneItems.UNSTABLE_RIFT_PEARL -> {
                event.setCancelled(true);
                long riftRemaining = plugin.getTeleportManager().cooldowns().remainingMillis(player, "unstable_rift");
                if (riftRemaining > 0) {
                    long secs = (riftRemaining + 999) / 1000;
                    long mins = secs / 60;
                    String timeStr = mins > 0 ? mins + "m " + (secs % 60) + "s" : secs + "s";
                    player.sendActionBar(Component.text("Rift unstable — " + timeStr, NamedTextColor.YELLOW));
                    return;
                }
                Location destination = randomSafeLocation(player);
                plugin.getTeleportManager().instant(player, destination, () -> {
                    consumeMainHand(player, ArcaneItems.UNSTABLE_RIFT_PEARL, 1);
                    plugin.getTeleportManager().cooldowns().set(player, "unstable_rift",
                            plugin.getConfigManager().getUnstableRiftCooldownMinutes() * 60_000L);
                });
            }
            case ArcaneItems.DEATHS_REACH -> {
                event.setCancelled(true);
                Location death = plugin.getSoulLinkManager().deathLocation(player);
                if (death != null && !death.getWorld().equals(player.getWorld())
                        && !plugin.getConfigManager().isDeathReachCrossDimension()) {
                    player.sendActionBar(Component.text("Death's Reach cannot cross dimensions", NamedTextColor.RED));
                    return;
                }
                int seconds = plugin.getConfigManager().getTeleportChannelSeconds("deaths_reach", 12);
                plugin.getTeleportManager().channel(player, death, seconds, () -> {
                    consumeMainHand(player, ArcaneItems.DEATHS_REACH, 1);
                    plugin.getSoulLinkManager().consume(player);
                });
            }
            case ArcaneItems.ENDER_LINK -> {
                event.setCancelled(true);
                player.sendActionBar(Component.text("Ender Link is not functional yet", NamedTextColor.YELLOW));
            }
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            plugin.getTeleportManager().cancel(player, true);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!plugin.getTeleportManager().isChanneling(event.getPlayer())) return;
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        if (from.getBlockX() != to.getBlockX()
                || from.getBlockY() != to.getBlockY()
                || from.getBlockZ() != to.getBlockZ()
                || !from.getWorld().equals(to.getWorld())) {
            plugin.getTeleportManager().cancel(event.getPlayer(), true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.getSoulLinkManager().recordDeath(event.getEntity(), event.getEntity().getLocation());
    }

    private Location randomSafeLocation(Player player) {
        int min = plugin.getConfigManager().getUnstableRiftMinRange();
        int max = plugin.getConfigManager().getUnstableRiftMaxRange();
        for (int i = 0; i < 32; i++) {
            double angle = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
            int distance = ThreadLocalRandom.current().nextInt(min, max + 1);
            int x = player.getLocation().getBlockX() + (int) Math.round(Math.cos(angle) * distance);
            int z = player.getLocation().getBlockZ() + (int) Math.round(Math.sin(angle) * distance);
            int y = player.getWorld().getHighestBlockYAt(x, z) + 1;
            Location destination = new Location(player.getWorld(), x + 0.5, y, z + 0.5);
            if (destination.clone().subtract(0, 1, 0).getBlock().getType().isSolid()
                    && destination.getBlock().isPassable()
                    && destination.clone().add(0, 1, 0).getBlock().isPassable()
                    && destination.getBlock().getType() != Material.LAVA) {
                return destination;
            }
        }
        return player.getWorld().getSpawnLocation();
    }

    private void consumeMainHand(Player player, String id, int amount) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (plugin.getArcaneItems().is(held, id)) held.setAmount(Math.max(0, held.getAmount() - amount));
    }
}
