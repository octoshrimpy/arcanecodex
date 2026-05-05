package com.arcanecodex.config;

import com.arcanecodex.ArcaneCodex;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Loads and provides access to the main config.yml settings.
 * All configurable values from the plan are accessible via typed getters.
 */
public class ConfigManager {

    private final ArcaneCodex plugin;

    public ConfigManager(ArcaneCodex plugin) {
        this.plugin = plugin;
        plugin.saveDefaultConfig();
    }

    public void reload() {
        plugin.reloadConfig();
    }

    private FileConfiguration config() {
        return plugin.getConfig();
    }

    // ─── Codex ───

    /**
     * @return List of starting knowledge entries like "sharpness:1"
     */
    public java.util.List<String> getStartingKnowledge() {
        return config().getStringList("codex.starting_knowledge");
    }

    // ─── Knowledge Altar ───

    public double getExperimentationBaseChance() {
        return config().getDouble("knowledge_altar.experimentation_base_chance", 0.40);
    }

    public double getBookshelfBonusPerBook() {
        return config().getDouble("knowledge_altar.bookshelf_bonus_per_book", 0.05);
    }

    public int getBookshelfMaxRadius() {
        return config().getInt("knowledge_altar.bookshelf_max_radius", 4);
    }

    // ─── Enchanting Table ───

    public boolean isEnchantingTableEnabled() {
        return config().getBoolean("enchanting_table.enabled", true);
    }

    public int getEnchantingTableMaxLevel() {
        return config().getInt("enchanting_table.max_level", 2);
    }

    // ─── Smithing Table Enchanting ───

    public int getEssencePerLevel() {
        return config().getInt("enchanting.essence_per_level", 1);
    }

    public int getMending2ExtraEnderEssence() {
        return config().getInt("enchanting.mending_2_extra_ender_essence", 2);
    }

    // ─── Tier Gems ───

    /**
     * Get the max enchantment level a tier gem material supports.
     * Falls back to the old catalysts key for existing configs.
     * @param tierGemKey one of: lapis, lapis_block, amethyst_block, emerald_block, diamond_block
     */
    public int getCatalystMaxLevel(String tierGemKey) {
        if (config().contains("tier_gems." + tierGemKey)) {
            return config().getInt("tier_gems." + tierGemKey, 1);
        }
        return config().getInt("catalysts." + tierGemKey, 1);
    }

    // ─── Grindstone ───

    public int getGrindstoneEssencePerLevel() {
        return config().getInt("grindstone.essence_per_level", 1);
    }

    public boolean doesGrindstoneResetAnvilCounter() {
        return config().getBoolean("grindstone.resets_anvil_counter", true);
    }

    // ─── Anvil ───

    public boolean isAnvilPriorWorkPenalty() {
        return config().getBoolean("anvil.prior_work_penalty", false);
    }

    public int getAnvilMaxCost() {
        return config().getInt("anvil.max_cost", 50);
    }

    public int getAnvilRepairCost() {
        return config().getInt("anvil.repair_cost", 5);
    }

    public int getAnvilRenameCost() {
        return config().getInt("anvil.rename_cost", 1);
    }

    public int getAnvilBookCostPerLevel() {
        return config().getInt("anvil.book_cost_per_level", 2);
    }

    public int getAnvilCombineCostPerEnchant() {
        return config().getInt("anvil.combine_cost_per_enchant", 3);
    }

    public int getAnvilDurabilityUses() {
        return config().getInt("anvil.durability_uses", 100);
    }

    // ─── Chisel ───

    public int getChiselDurability() {
        return config().getInt("chisel.durability", 64);
    }

    public boolean doesChiselReturnBook() {
        return config().getBoolean("chisel.returns_book", true);
    }

    public double getChiselSuccessChance() {
        return config().getDouble("chisel.success_chance", 0.50);
    }

    public double getChiselPartialChance() {
        return config().getDouble("chisel.partial_chance", 0.30);
    }

    // ─── Transmutation ───

    public boolean isPreserveEnchantments() {
        return config().getBoolean("transmutation.preserve_enchantments", true);
    }

    public boolean isPreserveDurabilityPercent() {
        return config().getBoolean("transmutation.preserve_durability_percent", true);
    }

    public boolean isPreserveTrims() {
        return config().getBoolean("transmutation.preserve_trims", true);
    }

    public boolean isCopperGearEnabled() {
        return config().getBoolean("transmutation.copper_gear_enabled", true);
    }

    public boolean isMaterialTraitsEnabled() {
        return config().getBoolean("transmutation.material_traits_enabled", true);
    }

    // ─── Templates ───

    public int getDuplicationMaterialCount() {
        return config().getInt("templates.duplication_material_count", 7);
    }

    public int getDuplicationDiamondCost() {
        return config().getInt("templates.duplication_diamond_cost", 1);
    }

    // ─── Loot ───

    public double getTemplateChancePerChest() {
        return config().getDouble("loot.template_chance_per_chest", 0.35);
    }

    // ─── Rituals ───

    public int getRitualHeartsPerLevel() {
        return config().getInt("rituals.hearts_per_level", 2);
    }

    public int getRitualXpPerLevel() {
        return config().getInt("rituals.xp_per_level", 5);
    }

    public int getRitualRecoveryMinutesPerLevel() {
        return config().getInt("rituals.recovery_minutes_per_level", 3);
    }

    public int getRitualBookCraftEssencePerLevel() {
        return config().getInt("rituals.book_crafting.essence_per_level", 1);
    }

    public boolean isRitualBookCraftRequiresCatalyst() {
        return config().getBoolean("rituals.book_crafting.requires_catalyst", true);
    }

    // ─── Teleport ───

    public int getTeleportChannelSeconds(String key, int fallback) {
        return config().getInt("teleport.channel_seconds." + key, fallback);
    }

    public int getCoordinateRiftBaseCost() {
        return config().getInt("teleport.coord_rift.base_cost", 8);
    }

    public int getCoordinateRiftPer1000BlocksCost() {
        return config().getInt("teleport.coord_rift.per_1000_blocks", 1);
    }

    public int getCoordinateRiftCooldownMinutes() {
        return config().getInt("teleport.coord_rift.cooldown_minutes", 20);
    }

    public boolean isCoordinateRiftCrossDimension() {
        return config().getBoolean("teleport.coord_rift.cross_dimension", false);
    }

    public int getUnstableRiftMinRange() {
        return config().getInt("teleport.unstable_rift.min_range", 2000);
    }

    public int getUnstableRiftMaxRange() {
        return config().getInt("teleport.unstable_rift.max_range", 8000);
    }

    public int getUnstableRiftCooldownMinutes() {
        return config().getInt("teleport.unstable_rift.cooldown_minutes", 10);
    }

    public int getSoulLinkExpiryMinutes() {
        return config().getInt("teleport.soul_link.expiry_minutes", 45);
    }

    public int getWaystoneTravelCost() {
        return config().getInt("teleport.waystones.travel_cost", 0);
    }

    public boolean isWaystonePublicDefault() {
        return config().getBoolean("teleport.waystones.public_default", false);
    }

    public int getEnderLinkRequestTimeoutSeconds() {
        return config().getInt("teleport.ender_link.request_timeout_seconds", 30);
    }

    // ─── Mob Drops ───

    public boolean isMobDropsEnabled() {
        return config().getBoolean("mob_drops.enabled", true);
    }

    public double getMobDropBaseChance() {
        return config().getDouble("mob_drops.base_chance", 0.03);
    }

    /**
     * @return Mob type name → essence type string, e.g. "ZOMBIE" → "combat"
     */
    public String getMobEssenceType(String mobType) {
        return config().getString("mob_drops.mappings." + mobType, null);
    }
}
