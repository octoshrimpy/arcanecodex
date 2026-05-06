package com.arcanecodex.teleport;

import com.arcanecodex.ArcaneCodex;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

public final class TeleportManager {

    private final ArcaneCodex plugin;
    private final Map<UUID, Channel> channels = new HashMap<>();
    private final CooldownStore cooldowns = new CooldownStore();

    public TeleportManager(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    public CooldownStore cooldowns() {
        return cooldowns;
    }

    public boolean isChanneling(Player player) {
        return channels.containsKey(player.getUniqueId());
    }

    public void channel(Player player, Location destination, int seconds, Runnable onComplete) {
        channel(player, destination, seconds, () -> {
            if (onComplete != null) onComplete.run();
            return true;
        });
    }

    public void channel(Player player, Location destination, int seconds, BooleanSupplier beforeTeleport) {
        if (destination == null || destination.getWorld() == null) {
            player.sendActionBar(Component.text("No valid teleport destination", NamedTextColor.RED));
            return;
        }
        if (!isSafe(destination)) {
            player.sendActionBar(Component.text("Destination blocked", NamedTextColor.RED));
            return;
        }
        cancel(player, false);
        Location start = player.getLocation().clone();
        int totalTicks = Math.max(1, seconds * 20);
        int[] elapsedTicks = {0};

        BukkitTask progressTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || !isChanneling(player)) return;
            elapsedTicks[0] = Math.min(totalTicks, elapsedTicks[0] + 2);
            double progress = Math.min(1.0, elapsedTicks[0] / (double) totalTicks);
            player.sendActionBar(Component.text("Channeling " + progressBar(progress) + " " + Math.min(100, (int) Math.round(progress * 100)) + "%",
                    NamedTextColor.AQUA));
            spawnChannelParticles(player, elapsedTicks[0]);
        }, 0L, 2L);

        BukkitTask completionTask = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            Channel channel = channels.remove(player.getUniqueId());
            if (channel != null) channel.progressTask().cancel();
            if (!player.isOnline()) return;
            if (!sameBlock(start, player.getLocation())) {
                player.sendActionBar(Component.text("Teleport cancelled", NamedTextColor.YELLOW));
                return;
            }
            if (beforeTeleport != null && !beforeTeleport.getAsBoolean()) {
                return;
            }
            Location departure = player.getLocation().clone();
            playTeleportSound(departure);
            player.teleport(destination);
            playTeleportSound(player.getLocation());
            spawnArrivalParticles(player.getLocation());
            player.sendActionBar(Component.text("Teleported", NamedTextColor.GREEN));
            plugin.getApiImpl().fireTeleportPerformed(player, destination);
        }, totalTicks);
        channels.put(player.getUniqueId(), new Channel(progressTask, completionTask));
    }

    public void instant(Player player, Location destination, Runnable onComplete) {
        if (destination == null || destination.getWorld() == null || !isSafe(destination)) {
            player.sendActionBar(Component.text("No safe teleport destination is available.", NamedTextColor.RED));
            return;
        }
        Location departure = player.getLocation().clone();
        playTeleportSound(departure);
        player.teleport(destination);
        playTeleportSound(player.getLocation());
        spawnArrivalParticles(player.getLocation());
        if (onComplete != null) onComplete.run();
        plugin.getApiImpl().fireTeleportPerformed(player, destination);
    }

    public void cancel(Player player, boolean notify) {
        Channel channel = channels.remove(player.getUniqueId());
        if (channel != null) {
            channel.progressTask().cancel();
            channel.completionTask().cancel();
            if (notify) {
                player.sendActionBar(Component.text("Teleport cancelled", NamedTextColor.YELLOW));
                player.sendMessage(Component.text("Teleport cancelled", NamedTextColor.YELLOW));
            }
        }
    }

    private String progressBar(double progress) {
        int width = 24;
        int filled = Math.max(0, Math.min(width, (int) Math.round(progress * width)));
        return "[" + "|".repeat(filled) + ".".repeat(width - filled) + "]";
    }

    private void spawnChannelParticles(Player player, long tick) {
        Location center = player.getLocation().clone().add(0, 1.0, 0);
        double angle = tick * 0.35;
        for (int i = 0; i < 3; i++) {
            double offset = angle + i * (Math.PI * 2 / 3);
            double radius = 0.75;
            Location particle = center.clone().add(Math.cos(offset) * radius, i * 0.45 - 0.35, Math.sin(offset) * radius);
            player.getWorld().spawnParticle(Particle.PORTAL, particle, 2, 0.03, 0.03, 0.03, 0.01);
        }
    }

    private void spawnArrivalParticles(Location location) {
        location.getWorld().spawnParticle(Particle.POOF, location.clone().add(0, 0.8, 0),
                30, 0.55, 0.55, 0.55, 0.02);
        location.getWorld().spawnParticle(Particle.PORTAL, location.clone().add(0, 0.8, 0),
                45, 0.6, 0.8, 0.6, 0.08);
    }

    private void playTeleportSound(Location location) {
        if (location.getWorld() == null) return;
        location.getWorld().playSound(location, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.0f);
    }

    private boolean isSafe(Location location) {
        Location feet = location.clone();
        Location head = location.clone().add(0, 1, 0);
        Location ground = location.clone().add(0, -1, 0);
        return feet.getBlock().isPassable()
                && head.getBlock().isPassable()
                && ground.getBlock().getType().isSolid()
                && feet.getBlock().getType() != Material.LAVA
                && head.getBlock().getType() != Material.LAVA;
    }

    private boolean sameBlock(Location a, Location b) {
        return a.getWorld() != null && b.getWorld() != null
                && a.getWorld().equals(b.getWorld())
                && a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }

    private record Channel(BukkitTask progressTask, BukkitTask completionTask) {}
}
