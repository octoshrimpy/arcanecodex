package com.arcanecodex.ui;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class UiSessionStore {
    private final Map<UUID, UiSession> sessions = new HashMap<>();

    public UiSession session(UUID playerId) {
        return sessions.computeIfAbsent(playerId, ignored -> new UiSession());
    }

    public void clear(UUID playerId) {
        sessions.remove(playerId);
    }

    public boolean has(UUID playerId) {
        return sessions.containsKey(playerId);
    }

    public Iterable<UUID> playerIds() {
        return sessions.keySet();
    }
}
