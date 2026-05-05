package com.arcanecodex.teleport;

import com.arcanecodex.ArcaneCodex;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SoulLinkManager {

    private final ArcaneCodex plugin;
    private final File file;
    private final Map<UUID, Link> links = new HashMap<>();

    public SoulLinkManager(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "soul_links.yml");
        load();
    }

    public void bind(Player player, Location waystone) {
        long expiry = System.currentTimeMillis() + plugin.getConfigManager().getSoulLinkExpiryMinutes() * 60_000L;
        links.put(player.getUniqueId(), new Link(waystone.clone(), null, expiry));
        save();
        plugin.getApiImpl().fireSoulLinked(player, waystone);
    }

    public boolean hasActiveLink(Player player) {
        Link link = links.get(player.getUniqueId());
        if (link == null) return false;
        if (link.expiresAt() < System.currentTimeMillis()) {
            links.remove(player.getUniqueId());
            save();
            return false;
        }
        return true;
    }

    public void recordDeath(Player player, Location deathLocation) {
        Link link = links.get(player.getUniqueId());
        if (link == null || !hasActiveLink(player)) return;
        links.put(player.getUniqueId(), new Link(link.waystone(), deathLocation.clone(), link.expiresAt()));
        save();
    }

    public Location deathLocation(Player player) {
        Link link = links.get(player.getUniqueId());
        if (link == null || !hasActiveLink(player)) return null;
        return link.deathLocation();
    }

    public void consume(Player player) {
        links.remove(player.getUniqueId());
        save();
    }

    private record Link(Location waystone, Location deathLocation, long expiresAt) {}

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        var section = yaml.getConfigurationSection("links");
        if (section == null) return;
        long now = System.currentTimeMillis();
        for (String playerId : section.getKeys(false)) {
            UUID uuid = parseUuid(playerId);
            if (uuid == null) continue;
            long expiresAt = section.getLong(playerId + ".expires_at");
            if (expiresAt <= now) continue;
            Location waystone = readLocation(section.getConfigurationSection(playerId + ".waystone"));
            if (waystone == null) continue;
            Location death = readLocation(section.getConfigurationSection(playerId + ".death"));
            links.put(uuid, new Link(waystone, death, expiresAt));
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        links.forEach((player, link) -> {
            String path = "links." + player;
            yaml.set(path + ".expires_at", link.expiresAt());
            writeLocation(yaml, path + ".waystone", link.waystone());
            if (link.deathLocation() != null) {
                writeLocation(yaml, path + ".death", link.deathLocation());
            }
        });
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save soul_links.yml: " + e.getMessage());
        }
    }

    private void writeLocation(YamlConfiguration yaml, String path, Location location) {
        if (location == null || location.getWorld() == null) return;
        yaml.set(path + ".world", location.getWorld().getUID().toString());
        yaml.set(path + ".x", location.getX());
        yaml.set(path + ".y", location.getY());
        yaml.set(path + ".z", location.getZ());
        yaml.set(path + ".yaw", location.getYaw());
        yaml.set(path + ".pitch", location.getPitch());
    }

    private Location readLocation(org.bukkit.configuration.ConfigurationSection section) {
        if (section == null) return null;
        UUID worldId = parseUuid(section.getString("world"));
        if (worldId == null) return null;
        var world = Bukkit.getWorld(worldId);
        if (world == null) return null;
        return new Location(world,
                section.getDouble("x"),
                section.getDouble("y"),
                section.getDouble("z"),
                (float) section.getDouble("yaw"),
                (float) section.getDouble("pitch"));
    }

    private UUID parseUuid(String raw) {
        if (raw == null) return null;
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Skipping malformed UUID in soul_links.yml: " + raw);
            return null;
        }
    }
}
