package com.arcanecodex.config;

import com.arcanecodex.ArcaneCodex;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

/**
 * Loads experimentation derivation paths from derivations.yml.
 *
 * Each derivation defines two input essence types and an output enchantment
 * that can be discovered at the Knowledge Altar.
 */
public class RecipeConfig {

    private final ArcaneCodex plugin;
    private final File file;
    private final List<Derivation> derivations = new ArrayList<>();

    public RecipeConfig(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "derivations.yml");
        if (!file.exists()) {
            plugin.saveResource("derivations.yml", false);
        }
        load();
    }

    public void reload() {
        derivations.clear();
        load();
    }

    private void load() {
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);
        var derivationList = config.getMapList("derivations");

        for (var entry : derivationList) {
            @SuppressWarnings("unchecked")
            List<String> inputs = (List<String>) entry.get("inputs");
            String output = (String) entry.get("output");
            int level = entry.containsKey("level") ? ((Number) entry.get("level")).intValue() : 1;
            double chanceModifier = entry.containsKey("chance_modifier")
                    ? ((Number) entry.get("chance_modifier")).doubleValue() : 1.0;

            if (inputs != null && inputs.size() == 2 && output != null) {
                derivations.add(new Derivation(inputs.get(0), inputs.get(1), output, level, chanceModifier));
            }
        }

        plugin.getLogger().info("Loaded " + derivations.size() + " experimentation derivation paths.");
    }

    /**
     * Find all derivations that match the given pair of essence types (order-independent).
     */
    public List<Derivation> findDerivations(String essenceType1, String essenceType2) {
        List<Derivation> matches = new ArrayList<>();
        for (Derivation d : derivations) {
            if (d.matches(essenceType1, essenceType2)) {
                matches.add(d);
            }
        }
        return matches;
    }

    /**
     * @return All loaded derivations (unmodifiable).
     */
    public List<Derivation> getAllDerivations() {
        return Collections.unmodifiableList(derivations);
    }

    /**
     * Represents a single experimentation derivation path.
     */
    public record Derivation(
            String input1,
            String input2,
            String outputEnchantment,
            int maxLevel,
            double chanceModifier
    ) {
        /**
         * Check if this derivation matches the given essence pair (order-independent).
         */
        public boolean matches(String type1, String type2) {
            return (input1.equals(type1) && input2.equals(type2))
                    || (input1.equals(type2) && input2.equals(type1));
        }
    }
}
