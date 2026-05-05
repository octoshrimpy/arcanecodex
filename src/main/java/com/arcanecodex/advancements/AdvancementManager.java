package com.arcanecodex.advancements;

import com.arcanecodex.ArcaneCodex;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.entity.Player;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/**
 * Loads ArcaneCodex advancements from bundled JSON resources and provides
 * helpers to grant them to players at runtime.
 *
 * All advancements (including schools and template tracking) are defined
 * as static JSON files under data/arcanecodex/advancements/.
 */
public class AdvancementManager {

    private final ArcaneCodex plugin;

    /** All advancement keys, loaded in parent-first order. */
    private static final String[] KEYS = {
        // Level 0–1: tab root
        "entrypoint",
        "root",
        // Level 2: direct children of root
        "blood_and_ink",
        "open_the_altar",
        "surgical_extraction",
        "material_alchemy",
        // Level 3
        "school_combat",
        "school_aquatic",
        "empirical_sorcery",
        "complete_codex",
        "im_the_villager_now",
        "discover_a_template",
        "dust_to_dust",
        "tempered_in_hellfire",
        "planned_obsolescence",
        // Level 4
        "school_defense",
        "school_ranged",
        "mending_arts",
        "template_collector",
        "chaos_consumption",
        "forbidden_science",
        // Level 5
        "school_mining",
        "school_movement",
        "template_scholar",
        "ultimate_sacrifice",
        // Level 6
        "school_arcane",
        "school_ender"
    };

    public AdvancementManager(ArcaneCodex plugin) {
        this.plugin = plugin;
        loadAll();
    }

    // ─── Loading ───

    @SuppressWarnings("deprecation")
    private void loadAll() {
        int loaded = 0;

        for (String key : KEYS) {
            String path = "data/arcanecodex/advancements/" + key + ".json";
            InputStream stream = plugin.getResource(path);
            if (stream == null) {
                plugin.getLogger().warning("Missing advancement resource: " + path);
                continue;
            }
            try {
                String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                NamespacedKey nsKey = new NamespacedKey(plugin, key);
                if (Bukkit.getAdvancement(nsKey) != null) {
                    Bukkit.getUnsafe().removeAdvancement(nsKey);
                }
                Bukkit.getUnsafe().loadAdvancement(nsKey, json);
                loaded++;
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Failed to load advancement '" + key + "'", e);
            }
        }

        plugin.getLogger().info("Loaded " + loaded + "/" + KEYS.length + " ArcaneCodex advancements.");
    }

    @SuppressWarnings("deprecation")
    public void unloadAll() {
        for (String key : KEYS) {
            NamespacedKey nsKey = new NamespacedKey(plugin, key);
            if (Bukkit.getAdvancement(nsKey) != null) {
                Bukkit.getUnsafe().removeAdvancement(nsKey);
            }
        }
    }

    // ─── Granting ───

    /**
     * Grant an advancement to a player (awards all criteria at once).
     * Safe to call if already granted.
     */
    public void grant(Player player, String advancementKey) {
        NamespacedKey key = new NamespacedKey(plugin, advancementKey);
        Advancement advancement = Bukkit.getAdvancement(key);
        if (advancement == null) return;

        AdvancementProgress progress = player.getAdvancementProgress(advancement);
        if (progress.isDone()) return;

        for (String criterion : progress.getRemainingCriteria()) {
            progress.awardCriteria(criterion);
        }
    }

    /**
     * Award a single criterion on a multi-criteria advancement.
     * Used for progress-tracking advancements (schools, template collection).
     */
    public void grantCriterion(Player player, String advancementKey, String criterionName) {
        NamespacedKey key = new NamespacedKey(plugin, advancementKey);
        Advancement advancement = Bukkit.getAdvancement(key);
        if (advancement == null) return;

        AdvancementProgress progress = player.getAdvancementProgress(advancement);
        progress.awardCriteria(criterionName);
    }

    /**
     * @return true if the player has already earned this advancement.
     */
    public boolean hasGranted(Player player, String advancementKey) {
        NamespacedKey key = new NamespacedKey(plugin, advancementKey);
        Advancement advancement = Bukkit.getAdvancement(key);
        if (advancement == null) return false;
        return player.getAdvancementProgress(advancement).isDone();
    }
}
