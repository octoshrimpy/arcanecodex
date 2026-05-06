package com.arcanecodex.teleport;

import org.bukkit.Location;

import java.util.UUID;

public record WaystoneData(Location location, UUID owner, boolean isPublic, String displayName) {
    public WaystoneData {
        location = location == null ? null : location.clone();
        displayName = displayName == null || displayName.isBlank() ? null : displayName;
    }

    @Override
    public Location location() {
        return location == null ? null : location.clone();
    }

    public String key() {
        return key(location);
    }

    public static String key(Location location) {
        if (location == null || location.getWorld() == null) return "";
        return location.getWorld().getUID() + ":" + location.getBlockX() + ":" + location.getBlockY() + ":" + location.getBlockZ();
    }
}
