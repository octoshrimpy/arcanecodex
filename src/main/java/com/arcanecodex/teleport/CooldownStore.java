package com.arcanecodex.teleport;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CooldownStore {
    private final Map<UUID, Map<String, Long>> cooldowns = new HashMap<>();

    public boolean isReady(Player player, String key) {
        return remainingMillis(player, key) <= 0;
    }

    public long remainingMillis(Player player, String key) {
        long until = cooldowns.getOrDefault(player.getUniqueId(), Map.of()).getOrDefault(key, 0L);
        return Math.max(0L, until - System.currentTimeMillis());
    }

    public void set(Player player, String key, long millis) {
        cooldowns.computeIfAbsent(player.getUniqueId(), ignored -> new HashMap<>())
                .put(key, System.currentTimeMillis() + millis);
    }
}
