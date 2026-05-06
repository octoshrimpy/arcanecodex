package com.arcanecodex.codex;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player enchantment knowledge tracker.
 *
 * Stores which enchantments a player has learned and at what max level.
 * Data is persisted via the player's PersistentDataContainer (managed by CodexManager).
 *
 * The Codex starts with default knowledge (configurable) and grows as the player
 * studies templates, experiments, or studies enchanted items.
 */
public class PlayerCodex {

    private final UUID playerUuid;

    /** Enchantment key (e.g., "sharpness") → max learned level */
    private final Map<String, Integer> knownEnchantments = new HashMap<>();

    public PlayerCodex(UUID playerUuid) {
        this.playerUuid = playerUuid;
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    /**
     * Learn an enchantment at a specific level.
     * Only updates if the new level is higher than what's already known.
     *
     * @param enchantment the enchantment key (e.g., "sharpness")
     * @param level the level learned
     * @return true if new knowledge was gained (level increased or new enchantment)
     */
    public boolean learnEnchantment(String enchantment, int level) {
        int current = knownEnchantments.getOrDefault(enchantment, 0);
        if (level > current) {
            knownEnchantments.put(enchantment, level);
            return true;
        }
        return false;
    }

    /**
     * Remove all knowledge for one enchantment.
     *
     * @return true if anything was removed
     */
    public boolean unlearnEnchantment(String enchantment) {
        return knownEnchantments.remove(enchantment) != null;
    }

    /**
     * Check if the player knows a specific enchantment at or above a given level.
     */
    public boolean knows(String enchantment, int level) {
        return knownEnchantments.getOrDefault(enchantment, 0) >= level;
    }

    /**
     * Check if the player knows any level of this enchantment.
     */
    public boolean knows(String enchantment) {
        return knownEnchantments.containsKey(enchantment);
    }

    /**
     * Get the max level the player knows for an enchantment.
     * @return 0 if not known
     */
    public int getKnownLevel(String enchantment) {
        return knownEnchantments.getOrDefault(enchantment, 0);
    }

    /**
     * @return Unmodifiable view of all known enchantments and their max levels.
     */
    public Map<String, Integer> getKnownEnchantments() {
        return Collections.unmodifiableMap(knownEnchantments);
    }

    /**
     * @return Number of unique enchantments known.
     */
    public int getKnownCount() {
        return knownEnchantments.size();
    }

    /**
     * Clear all knowledge (used by admin reset).
     */
    public void clear() {
        knownEnchantments.clear();
    }

    /**
     * Bulk-set knowledge from saved data.
     * Used by CodexManager when loading from PersistentDataContainer.
     */
    public void setAll(Map<String, Integer> data) {
        knownEnchantments.clear();
        knownEnchantments.putAll(data);
    }

    /**
     * Serialize knowledge to a compact string for PDC storage.
     * Format: "enchant1:level1;enchant2:level2;..."
     */
    public String serialize() {
        if (knownEnchantments.isEmpty()) return "";

        StringBuilder sb = new StringBuilder();
        knownEnchantments.forEach((enchant, level) -> {
            if (!sb.isEmpty()) sb.append(';');
            sb.append(enchant).append(':').append(level);
        });
        return sb.toString();
    }

    /**
     * Deserialize knowledge from a PDC-stored string.
     */
    public static Map<String, Integer> deserialize(String data) {
        Map<String, Integer> result = new HashMap<>();
        if (data == null || data.isEmpty()) return result;

        for (String entry : data.split(";")) {
            String[] parts = entry.split(":");
            if (parts.length == 2) {
                try {
                    result.put(parts[0], Integer.parseInt(parts[1]));
                } catch (NumberFormatException ignored) {
                    // Skip malformed entries
                }
            }
        }
        return result;
    }
}
