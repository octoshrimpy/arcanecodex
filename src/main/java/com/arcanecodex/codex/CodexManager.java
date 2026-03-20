package com.arcanecodex.codex;

import com.arcanecodex.ArcaneCodex;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.*;

/**
 * Manages loading, saving, and querying PlayerCodex instances.
 *
 * Codex data is stored in each player's PersistentDataContainer under
 * the key "arcanecodex:codex_data" as a serialized string.
 * This ensures data persists across sessions, deaths, and dimension changes
 * without needing a separate database.
 *
 * The manager caches codex instances for online players and flushes
 * to PDC on save/disconnect.
 */
public class CodexManager {

    private final ArcaneCodex plugin;
    private final NamespacedKey codexKey;

    /** Cache of online player codex data (UUID → PlayerCodex) */
    private final Map<UUID, PlayerCodex> cache = new HashMap<>();

    public CodexManager(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.codexKey = plugin.key("codex_data");
    }

    /**
     * Get or load a player's Codex.
     * Loads from PDC on first access, then cached.
     */
    public PlayerCodex getCodex(Player player) {
        return cache.computeIfAbsent(player.getUniqueId(), uuid -> loadCodex(player));
    }

    /**
     * Load codex data from the player's PersistentDataContainer.
     * If no data exists, initializes with starting knowledge from config.
     */
    private PlayerCodex loadCodex(Player player) {
        PlayerCodex codex = new PlayerCodex(player.getUniqueId());

        PersistentDataContainer pdc = player.getPersistentDataContainer();
        String data = pdc.get(codexKey, PersistentDataType.STRING);

        if (data != null && !data.isEmpty()) {
            // Existing player — load saved knowledge
            codex.setAll(PlayerCodex.deserialize(data));
        } else {
            // New player — grant starting knowledge
            initializeStartingKnowledge(codex);
        }

        return codex;
    }

    /**
     * Grant the default starting enchantments from config.
     */
    private void initializeStartingKnowledge(PlayerCodex codex) {
        List<String> starting = plugin.getConfigManager().getStartingKnowledge();
        for (String entry : starting) {
            String[] parts = entry.split(":");
            if (parts.length == 2) {
                try {
                    codex.learnEnchantment(parts[0], Integer.parseInt(parts[1]));
                } catch (NumberFormatException ignored) {
                    plugin.getLogger().warning("Invalid starting knowledge entry: " + entry);
                }
            }
        }
    }

    /**
     * Save a specific player's codex to their PDC.
     */
    public void saveCodex(Player player) {
        PlayerCodex codex = cache.get(player.getUniqueId());
        if (codex == null) return;

        PersistentDataContainer pdc = player.getPersistentDataContainer();
        pdc.set(codexKey, PersistentDataType.STRING, codex.serialize());
    }

    /**
     * Save all cached codex data (called on plugin disable).
     */
    public void saveAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            saveCodex(player);
        }
        plugin.getLogger().info("Saved codex data for " + cache.size() + " players.");
    }

    /**
     * Remove a player from cache (call on disconnect after saving).
     */
    public void unloadCodex(UUID uuid) {
        cache.remove(uuid);
    }

    /**
     * Reset a player's codex to starting knowledge.
     */
    public void resetCodex(Player player) {
        PlayerCodex codex = getCodex(player);
        codex.clear();
        initializeStartingKnowledge(codex);
        saveCodex(player);
    }

    /**
     * Check how many total enchantments exist in the registry
     * vs how many the player knows (for completion tracking).
     */
    public int getTotalEnchantmentCount() {
        return plugin.getEnchantmentRegistry().getAllEnchantments().size();
    }
}
