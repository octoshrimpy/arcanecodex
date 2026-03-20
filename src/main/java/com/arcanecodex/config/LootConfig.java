package com.arcanecodex.config;

import com.arcanecodex.ArcaneCodex;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

/**
 * Loads structure → template pool mappings from loot_tables.yml.
 *
 * Each structure has a weight (multiplier on base chance) and a list of
 * template entries like "sharpness:1-3" meaning Sharpness I, II, or III.
 */
public class LootConfig {

    private final ArcaneCodex plugin;
    private final File file;
    private FileConfiguration config;

    /** Structure name → list of template entries (e.g., "sharpness:1-3") */
    private final Map<String, List<String>> structureTemplates = new HashMap<>();

    /** Structure name → weight multiplier */
    private final Map<String, Double> structureWeights = new HashMap<>();

    public LootConfig(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "loot_tables.yml");
        if (!file.exists()) {
            plugin.saveResource("loot_tables.yml", false);
        }
        load();
    }

    public void reload() {
        structureTemplates.clear();
        structureWeights.clear();
        load();
    }

    private void load() {
        config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection structures = config.getConfigurationSection("structures");
        if (structures == null) return;

        for (String structureName : structures.getKeys(false)) {
            ConfigurationSection section = structures.getConfigurationSection(structureName);
            if (section == null) continue;

            structureWeights.put(structureName, section.getDouble("weight", 1.0));
            structureTemplates.put(structureName, section.getStringList("templates"));
        }
    }

    /**
     * Get all template entries for a structure.
     * @param structureName e.g., "village", "end_city"
     * @return list of entries like "sharpness:1-3", or empty list if unknown structure
     */
    public List<String> getTemplatesForStructure(String structureName) {
        return structureTemplates.getOrDefault(structureName, Collections.emptyList());
    }

    /**
     * Get the weight multiplier for a structure's template chance.
     */
    public double getWeight(String structureName) {
        return structureWeights.getOrDefault(structureName, 1.0);
    }

    /**
     * @return All known structure names from the loot config.
     */
    public Set<String> getStructureNames() {
        return Collections.unmodifiableSet(structureTemplates.keySet());
    }

    /**
     * Parse a template entry like "sharpness:2-4" into individual level entries.
     * @return list of [enchantment, level] pairs, e.g. [["sharpness",2], ["sharpness",3], ["sharpness",4]]
     */
    public static List<Map.Entry<String, Integer>> parseTemplateEntry(String entry) {
        List<Map.Entry<String, Integer>> results = new ArrayList<>();
        String[] parts = entry.split(":");
        if (parts.length != 2) return results;

        String enchantment = parts[0];
        String levelPart = parts[1];

        if (levelPart.contains("-")) {
            String[] range = levelPart.split("-");
            int min = Integer.parseInt(range[0]);
            int max = Integer.parseInt(range[1]);
            for (int level = min; level <= max; level++) {
                results.add(Map.entry(enchantment, level));
            }
        } else {
            results.add(Map.entry(enchantment, Integer.parseInt(levelPart)));
        }

        return results;
    }
}
