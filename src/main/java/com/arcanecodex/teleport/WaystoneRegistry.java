package com.arcanecodex.teleport;

import com.arcanecodex.ArcaneCodex;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.*;

public final class WaystoneRegistry {

    private final ArcaneCodex plugin;
    private final File file;
    private final Map<String, WaystoneData> waystones = new HashMap<>();
    private final Map<UUID, Set<String>> discovered = new HashMap<>();
    private final Map<UUID, String> lastDiscovered = new HashMap<>();
    private org.bukkit.scheduler.BukkitTask pendingSave;

    public WaystoneRegistry(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "waystones.yml");
        load();
    }

    public void register(Location location, UUID owner) {
        register(location, owner, null);
    }

    public void register(Location location, UUID owner, String displayName) {
        WaystoneData data = new WaystoneData(new Location(location.getWorld(),
                location.getBlockX(), location.getBlockY(), location.getBlockZ()), owner,
                plugin.getConfigManager().isWaystonePublicDefault(), displayName);
        waystones.put(data.key(), data);
        requestSave();
    }

    public void remove(Location location) {
        String key = WaystoneData.key(location);
        waystones.remove(key);
        discovered.values().forEach(set -> set.remove(key));
        lastDiscovered.entrySet().removeIf(entry -> entry.getValue().equals(key));
        requestSave();
    }

    public boolean isWaystone(Location location) {
        return waystones.containsKey(WaystoneData.key(location));
    }

    public WaystoneData at(Location location) {
        return waystones.get(WaystoneData.key(location));
    }

    public boolean discover(Player player, Location location) {
        String key = WaystoneData.key(location);
        if (!waystones.containsKey(key)) return false;
        boolean added = discovered.computeIfAbsent(player.getUniqueId(), ignored -> new HashSet<>()).add(key);
        lastDiscovered.put(player.getUniqueId(), key);
        requestSave();
        return added;
    }

    public boolean hasDiscovered(Player player, Location location) {
        return discovered.getOrDefault(player.getUniqueId(), Set.of()).contains(WaystoneData.key(location));
    }

    public List<WaystoneData> discovered(Player player) {
        Set<String> keys = discovered.getOrDefault(player.getUniqueId(), Set.of());
        return keys.stream().map(waystones::get).filter(Objects::nonNull).toList();
    }

    public Location lastDiscovered(Player player) {
        String key = lastDiscovered.get(player.getUniqueId());
        WaystoneData data = key == null ? null : waystones.get(key);
        return data == null ? null : data.location().clone().add(0.5, 1.0, 0.5);
    }

    public WaystoneData byKey(String key) {
        return waystones.get(key);
    }

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        var section = yaml.getConfigurationSection("waystones");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                UUID worldUuid = parseUuid(section.getString(key + ".world"));
                var world = worldUuid == null ? null : Bukkit.getWorld(worldUuid);
                if (world == null) continue;
                Location location = new Location(world,
                        section.getInt(key + ".x"),
                        section.getInt(key + ".y"),
                        section.getInt(key + ".z"));
                String ownerRaw = section.getString(key + ".owner");
                UUID owner = parseUuid(ownerRaw);
                boolean isPublic = section.getBoolean(key + ".public", false);
                String displayName = section.getString(key + ".name");
                waystones.put(key, new WaystoneData(location, owner, isPublic, displayName));
            }
        }
        var discoveredSection = yaml.getConfigurationSection("discovered");
        if (discoveredSection != null) {
            for (String playerId : discoveredSection.getKeys(false)) {
                UUID uuid = parseUuid(playerId);
                if (uuid != null) discovered.put(uuid, new HashSet<>(discoveredSection.getStringList(playerId)));
            }
        }
        var lastSection = yaml.getConfigurationSection("last_discovered");
        if (lastSection != null) {
            for (String playerId : lastSection.getKeys(false)) {
                UUID uuid = parseUuid(playerId);
                if (uuid != null) lastDiscovered.put(uuid, lastSection.getString(playerId));
            }
        }
    }

    private void requestSave() {
        if (pendingSave != null && !pendingSave.isCancelled()) return;
        pendingSave = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            pendingSave = null;
            save();
        }, 20L);
    }

    public void save() {
        if (pendingSave != null) {
            pendingSave.cancel();
            pendingSave = null;
        }
        YamlConfiguration yaml = new YamlConfiguration();
        for (WaystoneData data : waystones.values()) {
            String path = "waystones." + data.key();
            yaml.set(path + ".world", data.location().getWorld().getUID().toString());
            yaml.set(path + ".x", data.location().getBlockX());
            yaml.set(path + ".y", data.location().getBlockY());
            yaml.set(path + ".z", data.location().getBlockZ());
            yaml.set(path + ".owner", data.owner() == null ? null : data.owner().toString());
            yaml.set(path + ".public", data.isPublic());
            yaml.set(path + ".name", data.displayName());
        }
        discovered.forEach((player, keys) -> yaml.set("discovered." + player, new ArrayList<>(keys)));
        lastDiscovered.forEach((player, key) -> yaml.set("last_discovered." + player, key));
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save waystones.yml: " + e.getMessage());
        }
    }

    private UUID parseUuid(String raw) {
        if (raw == null) return null;
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Skipping malformed UUID in waystones.yml: " + raw);
            return null;
        }
    }
}
