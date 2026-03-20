package com.arcanecodex.enchanting;

import java.util.List;

/**
 * Immutable data record for a single enchantment's metadata.
 * Used by the EnchantmentRegistry to store all enchantment information.
 *
 * @param key             internal key, e.g. "sharpness"
 * @param displayName     human-readable name, e.g. "Sharpness"
 * @param maxLevel        maximum possible level (e.g. 5 for Sharpness V)
 * @param essenceType     primary essence type needed to apply (e.g. "combat")
 * @param altEssenceTypes alternative essence types that also work (may be empty)
 * @param applicableItems description of what items this can be applied to
 * @param conflicts       list of enchantment keys that conflict with this one
 * @param locationHint    hint shown in Codex for undiscovered enchantments
 * @param protectionCost  for protection enchantments: points per level (1.0 for general, 0.5 for specific)
 */
public record EnchantmentData(
        String key,
        String displayName,
        int maxLevel,
        String essenceType,
        List<String> altEssenceTypes,
        String applicableItems,
        List<String> conflicts,
        String locationHint,
        double protectionCost
) {
    /**
     * Whether this is a protection-type enchantment that uses the protection budget system.
     */
    public boolean isProtectionEnchantment() {
        return protectionCost > 0;
    }

    /**
     * Calculate protection budget points consumed at a given level.
     */
    public double protectionPointsAt(int level) {
        return protectionCost * level;
    }
}
