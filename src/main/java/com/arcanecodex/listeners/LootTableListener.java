package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.config.LootConfig;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootTable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Injects Enchantment Templates into structure loot chests.
 *
 * When a loot chest is generated (e.g., player opens a dungeon chest for the first time),
 * this listener rolls against the template chance and adds a random template from
 * the structure's pool if successful.
 *
 * The loot tables are configured in loot_tables.yml with per-structure weights
 * and template pools. This does NOT modify world generation — it adds items
 * to existing vanilla structure chests.
 *
 * Template injection respects the configurable chance per chest and per-structure weights.
 */
public class LootTableListener implements Listener {

    private final ArcaneCodex plugin;

    public LootTableListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    /**
     * Inject templates into generated loot when a structure chest is first opened.
     */
    @EventHandler
    public void onLootGenerate(LootGenerateEvent event) {
        LootTable lootTable = event.getLootTable();
        if (lootTable == null) return;

        // Determine which structure this loot table belongs to
        String structureName = mapLootTableToStructure(lootTable.getKey().getKey());
        if (structureName == null) return;

        LootConfig lootConfig = plugin.getLootConfig();
        List<String> templates = lootConfig.getTemplatesForStructure(structureName);
        if (templates.isEmpty()) return;

        // Roll for template chance
        double baseChance = plugin.getConfigManager().getTemplateChancePerChest();
        double weight = lootConfig.getWeight(structureName);
        double chance = baseChance * weight;

        if (ThreadLocalRandom.current().nextDouble() > chance) return;

        // Pick a random template entry from the pool
        String templateEntry = templates.get(ThreadLocalRandom.current().nextInt(templates.size()));

        // Parse the entry (e.g., "sharpness:2-4") into individual possibilities
        List<Map.Entry<String, Integer>> possibilities = LootConfig.parseTemplateEntry(templateEntry);
        if (possibilities.isEmpty()) return;

        // Pick a random possibility
        var chosen = possibilities.get(ThreadLocalRandom.current().nextInt(possibilities.size()));

        // Create the template item
        ItemStack template = plugin.getTemplateItem().createTemplate(chosen.getKey(), chosen.getValue());
        if (template == null) return;

        // Add to the loot
        event.getLoot().add(template);
    }

    /**
     * Map a vanilla loot table key to our structure name.
     * Vanilla loot table keys look like: "chests/village_plains_house", "chests/end_city_treasure", etc.
     *
     * @param lootTableKey the vanilla loot table key
     * @return our structure name, or null if not a mapped structure
     */
    private String mapLootTableToStructure(String lootTableKey) {
        if (lootTableKey == null) return null;

        // Normalize: strip "chests/" prefix if present
        String key = lootTableKey.replace("chests/", "");

        // Village variants
        if (key.contains("village")) return "village";

        // Direct mappings
        if (key.contains("pillager_outpost")) return "pillager_outpost";
        if (key.contains("abandoned_mineshaft") || key.contains("mineshaft")) return "mineshaft";
        if (key.contains("ruined_portal")) return "ruined_portal";
        if (key.contains("desert_pyramid") || key.contains("desert_temple")) return "desert_temple";
        if (key.contains("jungle_temple") || key.contains("jungle_pyramid")) return "jungle_temple";
        if (key.contains("shipwreck")) return "shipwreck";
        if (key.contains("underwater_ruin")) return "underwater_ruin";
        if (key.contains("stronghold")) return "stronghold";
        if (key.contains("nether_bridge") || key.contains("nether_fortress")) return "nether_fortress";
        if (key.contains("bastion")) return "bastion_remnant";
        if (key.contains("trial_chambers") || key.contains("trial_chamber")) return "trial_chamber";
        if (key.contains("end_city")) return "end_city";
        if (key.contains("ancient_city")) return "ancient_city";
        if (key.contains("woodland_mansion")) return "woodland_mansion";
        if (key.contains("simple_dungeon") || key.contains("monster_room")) return "dungeon";
        if (key.contains("igloo")) return "igloo";

        return null;
    }
}
