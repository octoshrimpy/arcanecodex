package com.arcanecodex.transmutation;

import com.arcanecodex.ArcaneCodex;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Defines the material tier ordering for transmutation.
 *
 * The material ladder:
 *   Wood/Leather ←→ Stone/Chainmail ←→ Copper ←→ Iron ←→ Gold ←→ Diamond ←→ Netherite
 *
 * Each tier maps specific item materials (e.g., IRON_SWORD, DIAMOND_CHESTPLATE)
 * and the target material required to transmute to that tier.
 *
 * Provides methods to:
 * - Determine an item's current material tier
 * - Get the next/previous tier
 * - Validate transmutation materials
 * - Map between equivalent items across tiers (iron sword → diamond sword)
 */
public class MaterialLadder {

    /** Ordered list of material tiers, lowest to highest */
    public enum Tier {
        WOOD_LEATHER(0),
        STONE_CHAIN(1),
        COPPER(2),
        IRON(3),
        GOLD(4),
        DIAMOND(5),
        NETHERITE(6);

        private final int index;
        Tier(int index) { this.index = index; }
        public int getIndex() { return index; }
    }

    /**
     * Maps vanilla materials to their tier.
     * Example: IRON_SWORD → IRON, DIAMOND_CHESTPLATE → DIAMOND
     */
    private static final Map<Material, Tier> MATERIAL_TIERS = new HashMap<>();

    /**
     * Maps tier → the material item required in the smithing table right slot.
     */
    private static final Map<Tier, Material> TIER_MATERIALS = Map.of(
            Tier.WOOD_LEATHER, Material.OAK_PLANKS,       // or LEATHER for armor
            Tier.STONE_CHAIN, Material.COBBLESTONE,       // or IRON_NUGGET for chain
            Tier.COPPER, Material.COPPER_BLOCK,
            Tier.IRON, Material.IRON_BLOCK,
            Tier.GOLD, Material.GOLD_BLOCK,
            Tier.DIAMOND, Material.DIAMOND_BLOCK,
            Tier.NETHERITE, Material.NETHERITE_INGOT
    );

    static {
        // Swords
        MATERIAL_TIERS.put(Material.WOODEN_SWORD, Tier.WOOD_LEATHER);
        MATERIAL_TIERS.put(Material.STONE_SWORD, Tier.STONE_CHAIN);
        MATERIAL_TIERS.put(Material.COPPER_SWORD, Tier.COPPER);
        MATERIAL_TIERS.put(Material.IRON_SWORD, Tier.IRON);
        MATERIAL_TIERS.put(Material.GOLDEN_SWORD, Tier.GOLD);
        MATERIAL_TIERS.put(Material.DIAMOND_SWORD, Tier.DIAMOND);
        MATERIAL_TIERS.put(Material.NETHERITE_SWORD, Tier.NETHERITE);

        // Pickaxes
        MATERIAL_TIERS.put(Material.WOODEN_PICKAXE, Tier.WOOD_LEATHER);
        MATERIAL_TIERS.put(Material.STONE_PICKAXE, Tier.STONE_CHAIN);
        MATERIAL_TIERS.put(Material.COPPER_PICKAXE, Tier.COPPER);
        MATERIAL_TIERS.put(Material.IRON_PICKAXE, Tier.IRON);
        MATERIAL_TIERS.put(Material.GOLDEN_PICKAXE, Tier.GOLD);
        MATERIAL_TIERS.put(Material.DIAMOND_PICKAXE, Tier.DIAMOND);
        MATERIAL_TIERS.put(Material.NETHERITE_PICKAXE, Tier.NETHERITE);

        // Axes
        MATERIAL_TIERS.put(Material.WOODEN_AXE, Tier.WOOD_LEATHER);
        MATERIAL_TIERS.put(Material.STONE_AXE, Tier.STONE_CHAIN);
        MATERIAL_TIERS.put(Material.COPPER_AXE, Tier.COPPER);
        MATERIAL_TIERS.put(Material.IRON_AXE, Tier.IRON);
        MATERIAL_TIERS.put(Material.GOLDEN_AXE, Tier.GOLD);
        MATERIAL_TIERS.put(Material.DIAMOND_AXE, Tier.DIAMOND);
        MATERIAL_TIERS.put(Material.NETHERITE_AXE, Tier.NETHERITE);

        // Shovels
        MATERIAL_TIERS.put(Material.WOODEN_SHOVEL, Tier.WOOD_LEATHER);
        MATERIAL_TIERS.put(Material.STONE_SHOVEL, Tier.STONE_CHAIN);
        MATERIAL_TIERS.put(Material.COPPER_SHOVEL, Tier.COPPER);
        MATERIAL_TIERS.put(Material.IRON_SHOVEL, Tier.IRON);
        MATERIAL_TIERS.put(Material.GOLDEN_SHOVEL, Tier.GOLD);
        MATERIAL_TIERS.put(Material.DIAMOND_SHOVEL, Tier.DIAMOND);
        MATERIAL_TIERS.put(Material.NETHERITE_SHOVEL, Tier.NETHERITE);

        // Hoes
        MATERIAL_TIERS.put(Material.WOODEN_HOE, Tier.WOOD_LEATHER);
        MATERIAL_TIERS.put(Material.STONE_HOE, Tier.STONE_CHAIN);
        MATERIAL_TIERS.put(Material.COPPER_HOE, Tier.COPPER);
        MATERIAL_TIERS.put(Material.IRON_HOE, Tier.IRON);
        MATERIAL_TIERS.put(Material.GOLDEN_HOE, Tier.GOLD);
        MATERIAL_TIERS.put(Material.DIAMOND_HOE, Tier.DIAMOND);
        MATERIAL_TIERS.put(Material.NETHERITE_HOE, Tier.NETHERITE);

        // Helmets
        MATERIAL_TIERS.put(Material.LEATHER_HELMET, Tier.WOOD_LEATHER);
        MATERIAL_TIERS.put(Material.CHAINMAIL_HELMET, Tier.STONE_CHAIN);
        MATERIAL_TIERS.put(Material.COPPER_HELMET, Tier.COPPER);
        MATERIAL_TIERS.put(Material.IRON_HELMET, Tier.IRON);
        MATERIAL_TIERS.put(Material.GOLDEN_HELMET, Tier.GOLD);
        MATERIAL_TIERS.put(Material.DIAMOND_HELMET, Tier.DIAMOND);
        MATERIAL_TIERS.put(Material.NETHERITE_HELMET, Tier.NETHERITE);

        // Chestplates
        MATERIAL_TIERS.put(Material.LEATHER_CHESTPLATE, Tier.WOOD_LEATHER);
        MATERIAL_TIERS.put(Material.CHAINMAIL_CHESTPLATE, Tier.STONE_CHAIN);
        MATERIAL_TIERS.put(Material.COPPER_CHESTPLATE, Tier.COPPER);
        MATERIAL_TIERS.put(Material.IRON_CHESTPLATE, Tier.IRON);
        MATERIAL_TIERS.put(Material.GOLDEN_CHESTPLATE, Tier.GOLD);
        MATERIAL_TIERS.put(Material.DIAMOND_CHESTPLATE, Tier.DIAMOND);
        MATERIAL_TIERS.put(Material.NETHERITE_CHESTPLATE, Tier.NETHERITE);

        // Leggings
        MATERIAL_TIERS.put(Material.LEATHER_LEGGINGS, Tier.WOOD_LEATHER);
        MATERIAL_TIERS.put(Material.CHAINMAIL_LEGGINGS, Tier.STONE_CHAIN);
        MATERIAL_TIERS.put(Material.COPPER_LEGGINGS, Tier.COPPER);
        MATERIAL_TIERS.put(Material.IRON_LEGGINGS, Tier.IRON);
        MATERIAL_TIERS.put(Material.GOLDEN_LEGGINGS, Tier.GOLD);
        MATERIAL_TIERS.put(Material.DIAMOND_LEGGINGS, Tier.DIAMOND);
        MATERIAL_TIERS.put(Material.NETHERITE_LEGGINGS, Tier.NETHERITE);

        // Boots
        MATERIAL_TIERS.put(Material.LEATHER_BOOTS, Tier.WOOD_LEATHER);
        MATERIAL_TIERS.put(Material.CHAINMAIL_BOOTS, Tier.STONE_CHAIN);
        MATERIAL_TIERS.put(Material.COPPER_BOOTS, Tier.COPPER);
        MATERIAL_TIERS.put(Material.IRON_BOOTS, Tier.IRON);
        MATERIAL_TIERS.put(Material.GOLDEN_BOOTS, Tier.GOLD);
        MATERIAL_TIERS.put(Material.DIAMOND_BOOTS, Tier.DIAMOND);
        MATERIAL_TIERS.put(Material.NETHERITE_BOOTS, Tier.NETHERITE);
    }

    public MaterialLadder(ArcaneCodex plugin) {
        // Plugin reference reserved for future use (e.g., config-driven tier materials)
    }

    /**
     * Get the material tier of an item.
     * @return the tier, or null if the item isn't tiered gear
     */
    public Tier getTier(ItemStack item) {
        if (item == null) return null;
        return MATERIAL_TIERS.get(item.getType());
    }

    /**
     * Get the tier one step above the given tier.
     * @return the next tier, or null if already at max (Netherite)
     */
    public Tier getNextTier(Tier tier) {
        if (tier == null || tier == Tier.NETHERITE) return null;
        return Tier.values()[tier.getIndex() + 1];
    }

    /**
     * Get the tier one step below the given tier.
     * @return the previous tier, or null if already at min (Wood/Leather)
     */
    public Tier getPreviousTier(Tier tier) {
        if (tier == null || tier == Tier.WOOD_LEATHER) return null;
        return Tier.values()[tier.getIndex() - 1];
    }

    /**
     * Get the material item required to transmute to a target tier.
     */
    public Material getTargetMaterial(Tier tier) {
        return TIER_MATERIALS.get(tier);
    }

    /**
     * Check if a material in the right slot is valid for transmuting to the target tier.
     * Handles special cases (leather for armor, iron nuggets for chainmail).
     */
    public boolean isValidTargetMaterial(Material material, Tier targetTier, boolean isArmor) {
        if (targetTier == Tier.WOOD_LEATHER && isArmor) {
            return material == Material.LEATHER;
        }
        if (targetTier == Tier.STONE_CHAIN && isArmor) {
            return material == Material.IRON_NUGGET; // Chainmail
        }
        return material == TIER_MATERIALS.get(targetTier);
    }

    /**
     * Get the equivalent item in a different material tier.
     * E.g., IRON_SWORD at DIAMOND tier → DIAMOND_SWORD.
     *
     * @param item the source item
     * @param targetTier the desired tier
     * @return the equivalent Material, or null if no mapping exists
     */
    public Material getEquivalentMaterial(ItemStack item, Tier targetTier) {
        if (item == null || targetTier == null) return null;

        String itemName = item.getType().name();
        String toolType = getToolType(itemName);
        if (toolType == null) return null;

        String prefix = getMaterialPrefix(targetTier, isArmor(item));
        if (prefix == null) return null;

        String targetName = prefix + "_" + toolType;
        try {
            return Material.valueOf(targetName);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Check if an item is armor (vs a tool/weapon).
     */
    public boolean isArmor(ItemStack item) {
        String name = item.getType().name();
        return name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS");
    }

    /**
     * Check if an item is transmutable (has a known tier).
     */
    public boolean isTransmutable(ItemStack item) {
        return getTier(item) != null;
    }

    // ─── Private Helpers ───

    private String getToolType(String materialName) {
        // Extract tool type: IRON_SWORD → SWORD, DIAMOND_CHESTPLATE → CHESTPLATE
        for (String suffix : List.of("SWORD", "PICKAXE", "AXE", "SHOVEL", "HOE",
                "HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS")) {
            if (materialName.endsWith("_" + suffix) || materialName.equals(suffix)) {
                return suffix;
            }
        }
        return null;
    }

    private String getMaterialPrefix(Tier tier, boolean isArmor) {
        return switch (tier) {
            case WOOD_LEATHER -> isArmor ? "LEATHER" : "WOODEN";
            case STONE_CHAIN -> isArmor ? "CHAINMAIL" : "STONE";
            case COPPER -> "COPPER";
            case IRON -> "IRON";
            case GOLD -> "GOLDEN";
            case DIAMOND -> "DIAMOND";
            case NETHERITE -> "NETHERITE";
        };
    }
}
