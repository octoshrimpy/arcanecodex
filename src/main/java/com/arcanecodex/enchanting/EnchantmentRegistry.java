package com.arcanecodex.enchanting;

import com.arcanecodex.ArcaneCodex;

import java.util.*;

/**
 * Central registry of all enchantment metadata for ArcaneCodex.
 *
 * Maps each vanilla enchantment to its:
 * - Essence type (school) for both applying and categorizing
 * - Max level, compatible items, conflict list
 * - Location hints for the Codex's "???" entries
 * - Protection budget cost (for the protection enchantment budget system)
 *
 * This is the single source of truth for enchantment data within the plugin.
 * All other systems (Codex GUI, smithing table, knowledge altar) query this registry.
 */
public class EnchantmentRegistry {

    private final ArcaneCodex plugin;

    /** Enchantment key → data */
    private final Map<String, EnchantmentData> enchantments = new LinkedHashMap<>();

    public EnchantmentRegistry(ArcaneCodex plugin) {
        this.plugin = plugin;
        registerAll();
    }

    public void reload() {
        enchantments.clear();
        registerAll();
    }

    /**
     * Register all known enchantments with their metadata.
     * This is the authoritative list — add new enchantments here.
     */
    private void registerAll() {
        // ─── Combat ───
        register("sharpness", "Sharpness", 5, "combat", List.of(),
                "Swords, Axes", List.of("smite", "bane_of_arthropods"),
                "Found in villages and strongholds", 0);

        register("smite", "Smite", 5, "combat", List.of("nether"),
                "Swords, Axes", List.of("sharpness", "bane_of_arthropods"),
                "Blend arcane and defense knowledge at the Knowledge Altar", 0);

        register("bane_of_arthropods", "Bane", 5, "combat", List.of(),
                "Swords, Axes", List.of("sharpness", "smite"),
                "Blend combat and mining knowledge at the Knowledge Altar", 0);

        register("knockback", "Knockback", 2, "combat", List.of(),
                "Swords", List.of(),
                "Found in villages and dungeons", 0);

        register("fire_aspect", "Fire Aspect", 2, "combat", List.of("nether"),
                "Swords", List.of(),
                "Found in desert and jungle temples", 0);

        register("looting", "Looting", 3, "combat", List.of(),
                "Swords", List.of(),
                "Found in bastion remnants", 0);

        register("sweeping_edge", "Sweeping Edge", 3, "combat", List.of(),
                "Swords", List.of(),
                "Found in igloos", 0);

        register("density", "Density", 5, "combat", List.of(),
                "Maces", List.of("breach"),
                "Found in trial chambers", 0);

        register("breach", "Breach", 4, "combat", List.of(),
                "Maces", List.of("density"),
                "Found in trial chambers", 0);

        register("wind_burst", "Wind Burst", 3, "ender", List.of(),
                "Maces", List.of(),
                "Found in trial chambers", 0);

        // ─── Defense ───
        register("protection", "Protection", 4, "defense", List.of(),
                "Armor", List.of(),
                "Found in villages and strongholds", 1.0);

        register("fire_protection", "Fire Protection", 4, "defense", List.of("nether"),
                "Armor", List.of(),
                "Found in mineshafts and nether fortresses", 0.5);

        register("blast_protection", "Blast Protection", 4, "defense", List.of(),
                "Armor", List.of(),
                "Found in desert and jungle temples", 0.5);

        register("projectile_protection", "Projectile Protection", 4, "defense", List.of(),
                "Armor", List.of(),
                "Found in pillager outposts", 0.5);

        register("thorns", "Thorns", 3, "defense", List.of(),
                "Armor (Chestplate preferred)", List.of(),
                "Found in desert and jungle temples", 0);

        register("feather_falling", "Feather Falling", 4, "movement", List.of("defense"),
                "Boots", List.of(),
                "Found in dungeons", 0);

        // ─── Mining ───
        register("efficiency", "Efficiency", 5, "mining", List.of(),
                "Tools, Shears", List.of(),
                "Found in villages and end cities", 0);

        register("fortune", "Fortune", 3, "mining", List.of(),
                "Tools", List.of("silk_touch"),
                "Found in mineshafts and dungeons", 0);

        register("silk_touch", "Silk Touch", 1, "mining", List.of(),
                "Tools", List.of("fortune"),
                "Blend mining mastery with arcane knowledge at the Knowledge Altar", 0);

        // ─── Arcane (Utility) ───
        register("unbreaking", "Unbreaking", 3, "arcane", List.of(),
                "All damageable items", List.of(),
                "Found in villages and strongholds", 0);

        register("mending", "Mending", 2, "arcane", List.of("ender"),
                "All damageable items", List.of("infinity"),
                "Found in ancient cities (I) and end cities (II)", 0);

        register("infinity", "Infinity", 1, "arcane", List.of("ranged"),
                "Bows", List.of("mending"),
                "Found in woodland mansions", 0);

        register("lure", "Lure", 3, "arcane", List.of(),
                "Fishing Rods", List.of(),
                "Found in dungeons", 0);

        register("luck_of_the_sea", "Luck of the Sea", 3, "arcane", List.of(),
                "Fishing Rods", List.of(),
                "Found in dungeons", 0);

        // ─── Aquatic ───
        register("respiration", "Respiration", 3, "aquatic", List.of(),
                "Helmets", List.of(),
                "Found in shipwrecks and underwater ruins", 0);

        register("aqua_affinity", "Aqua Affinity", 1, "aquatic", List.of(),
                "Helmets", List.of(),
                "Found in shipwrecks and underwater ruins", 0);

        register("depth_strider", "Depth Strider", 3, "aquatic", List.of("movement"),
                "Boots", List.of("frost_walker"),
                "Found in shipwrecks and underwater ruins", 0);

        register("impaling", "Impaling", 5, "aquatic", List.of(),
                "Tridents", List.of(),
                "Found in shipwrecks and underwater ruins", 0);

        register("riptide", "Riptide", 3, "aquatic", List.of(),
                "Tridents", List.of("loyalty", "channeling"),
                "Found in shipwrecks", 0);

        register("loyalty", "Loyalty", 3, "aquatic", List.of(),
                "Tridents", List.of("riptide"),
                "Found in shipwrecks", 0);

        register("channeling", "Channeling", 1, "aquatic", List.of(),
                "Tridents", List.of("riptide"),
                "Found in shipwrecks", 0);

        // ─── Ranged ───
        register("power", "Power", 5, "ranged", List.of(),
                "Bows", List.of(),
                "Found in woodland mansions", 0);

        register("punch", "Punch", 2, "ranged", List.of(),
                "Bows", List.of(),
                "Found in woodland mansions", 0);

        register("flame", "Flame", 1, "ranged", List.of("nether"),
                "Bows", List.of(),
                "Found in woodland mansions", 0);

        register("piercing", "Piercing", 4, "ranged", List.of(),
                "Crossbows", List.of("multishot"),
                "Found in bastion remnants", 0);

        register("multishot", "Multishot", 1, "ranged", List.of(),
                "Crossbows", List.of("piercing"),
                "Found in woodland mansions", 0);

        register("quick_charge", "Quick Charge", 3, "ranged", List.of(),
                "Crossbows", List.of(),
                "Found in woodland mansions", 0);

        // ─── Movement ───
        register("soul_speed", "Soul Speed", 3, "movement", List.of("nether"),
                "Boots", List.of(),
                "Found in nether fortresses and ancient cities", 0);

        register("swift_sneak", "Swift Sneak", 3, "ender", List.of("movement"),
                "Leggings", List.of(),
                "Found in ancient cities", 0);

        register("frost_walker", "Frost Walker", 2, "movement", List.of(),
                "Boots", List.of("depth_strider"),
                "Found in igloos", 0);

        // ─── Curses ───
        register("vanishing_curse", "Curse of Vanishing", 1, "ender", List.of(),
                "Any item", List.of(),
                "Blend ender and redstone essence at the Knowledge Altar", 0);

        register("binding_curse", "Curse of Binding", 1, "arcane", List.of(),
                "Armor", List.of(),
                "Blend arcane and redstone essence at the Knowledge Altar", 0);

        plugin.getLogger().info("Registered " + enchantments.size() + " enchantments in the registry.");
    }

    private void register(String key, String displayName, int maxLevel,
                          String essenceType, List<String> altEssenceTypes,
                          String applicableItems, List<String> conflicts,
                          String locationHint, double protectionCost) {
        enchantments.put(key, new EnchantmentData(
                key, displayName, maxLevel, essenceType, altEssenceTypes,
                applicableItems, conflicts, locationHint, protectionCost
        ));
    }

    /**
     * Get data for a specific enchantment by key.
     * @return null if not found
     */
    public EnchantmentData getEnchantment(String key) {
        return enchantments.get(key);
    }

    /**
     * @return All registered enchantments (unmodifiable).
     */
    public Collection<EnchantmentData> getAllEnchantments() {
        return Collections.unmodifiableCollection(enchantments.values());
    }

    /**
     * Get all enchantments that can be applied using a specific essence type.
     * Checks both primary and alternate essence types.
     */
    public List<EnchantmentData> getByEssenceType(String essenceType) {
        List<EnchantmentData> results = new ArrayList<>();
        for (EnchantmentData data : enchantments.values()) {
            if (data.essenceType().equals(essenceType) || data.altEssenceTypes().contains(essenceType)) {
                results.add(data);
            }
        }
        return results;
    }

    /**
     * Check if two enchantments conflict with each other.
     */
    public boolean doConflict(String key1, String key2) {
        EnchantmentData data = enchantments.get(key1);
        return data != null && data.conflicts().contains(key2);
    }

    /**
     * Calculate the total protection budget used on an item based on its current enchantments.
     * @param enchantmentLevels map of enchantment key → current level on the item
     * @return total protection points consumed
     */
    public double calculateProtectionBudget(Map<String, Integer> enchantmentLevels) {
        double total = 0;
        for (var entry : enchantmentLevels.entrySet()) {
            EnchantmentData data = enchantments.get(entry.getKey());
            if (data != null && data.isProtectionEnchantment()) {
                total += data.protectionPointsAt(entry.getValue());
            }
        }
        return total;
    }
}
