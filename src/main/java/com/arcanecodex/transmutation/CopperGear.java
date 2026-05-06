package com.arcanecodex.transmutation;

import com.arcanecodex.ArcaneCodex;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Map;

/**
 * Manages copper gear — a custom equipment tier between stone and iron.
 *
 * Copper tools and armor don't exist in vanilla. They're implemented as
 * existing vanilla items (iron tier) with modified attributes, custom model data,
 * and PDC tags for identification.
 *
 * Copper gear is created exclusively via transmutation (no crafting recipe).
 *
 * Stats (between stone and iron):
 *   Sword:       5.5 attack damage, 1.6 attack speed
 *   Pickaxe:     3.5 attack damage, 1.2 attack speed
 *   Axe:         8.5 attack damage, 0.9 attack speed
 *   Shovel:      3.0 attack damage, 1.0 attack speed
 *   Hoe:         0.5 attack damage, 3.0 attack speed
 *   Helmet:      2.5 armor, 0 toughness
 *   Chestplate:  5.5 armor, 0 toughness
 *   Leggings:    4.5 armor, 0 toughness
 *   Boots:       1.5 armor, 0 toughness
 *   Durability:  ~220 (tools), ~180 (armor) — between stone (131) and iron (250)
 *
 * Oxidation: purely cosmetic, changes custom_model_data over time.
 */
public class CopperGear {

    private final ArcaneCodex plugin;
    private final NamespacedKey copperGearKey;
    private final NamespacedKey copperTypeKey;
    private final NamespacedKey oxidationStageKey;

    /** Custom model data base for copper gear (offset by gear type) */
    private static final int COPPER_CMD_BASE = 3000;
    private static final Component ARCANE_CODEX_FOOTER = Component.text("Arcane Codex", NamedTextColor.DARK_GRAY)
            .decoration(TextDecoration.ITALIC, false);

    /** Copper gear types and their base vanilla item + stats */
    public enum CopperType {
        SWORD(Material.IRON_SWORD, "Copper Sword", 5.5, 1.6, 220),
        PICKAXE(Material.IRON_PICKAXE, "Copper Pickaxe", 3.5, 1.2, 220),
        AXE(Material.IRON_AXE, "Copper Axe", 8.5, 0.9, 220),
        SHOVEL(Material.IRON_SHOVEL, "Copper Shovel", 3.0, 1.0, 220),
        HOE(Material.IRON_HOE, "Copper Hoe", 0.5, 3.0, 220),
        HELMET(Material.IRON_HELMET, "Copper Helmet", 2.5, 0, 180),
        CHESTPLATE(Material.IRON_CHESTPLATE, "Copper Chestplate", 5.5, 0, 180),
        LEGGINGS(Material.IRON_LEGGINGS, "Copper Leggings", 4.5, 0, 180),
        BOOTS(Material.IRON_BOOTS, "Copper Boots", 1.5, 0, 180);

        private final Material baseMaterial;
        private final String displayName;
        private final double primaryStat;   // attack damage for weapons, armor for armor
        private final double secondaryStat; // attack speed for weapons, toughness for armor
        private final int durability;

        CopperType(Material baseMaterial, String displayName,
                   double primaryStat, double secondaryStat, int durability) {
            this.baseMaterial = baseMaterial;
            this.displayName = displayName;
            this.primaryStat = primaryStat;
            this.secondaryStat = secondaryStat;
            this.durability = durability;
        }

        public Material getBaseMaterial() { return baseMaterial; }
        public String getDisplayName() { return displayName; }
        public double getPrimaryStat() { return primaryStat; }
        public double getSecondaryStat() { return secondaryStat; }
        public int getDurability() { return durability; }
    }

    /** Maps vanilla tool types to their copper equivalent */
    private static final Map<String, CopperType> TOOL_TYPE_MAP = Map.of(
            "SWORD", CopperType.SWORD,
            "PICKAXE", CopperType.PICKAXE,
            "AXE", CopperType.AXE,
            "SHOVEL", CopperType.SHOVEL,
            "HOE", CopperType.HOE,
            "HELMET", CopperType.HELMET,
            "CHESTPLATE", CopperType.CHESTPLATE,
            "LEGGINGS", CopperType.LEGGINGS,
            "BOOTS", CopperType.BOOTS
    );

    public CopperGear(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.copperGearKey = plugin.key("copper_gear");
        this.copperTypeKey = plugin.key("copper_type");
        this.oxidationStageKey = plugin.key("oxidation_stage");
    }

    /**
     * Check if an item is custom copper gear.
     */
    public boolean isCopperGear(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(copperGearKey, PersistentDataType.BYTE);
    }

    /**
     * Get the copper type of an item.
     * @return the CopperType, or null if not copper gear
     */
    public CopperType getCopperType(ItemStack item) {
        if (!isCopperGear(item)) return null;
        String typeName = item.getItemMeta().getPersistentDataContainer()
                .get(copperTypeKey, PersistentDataType.STRING);
        if (typeName == null) return null;
        try {
            return CopperType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Create a copper gear item equivalent to the given source item.
     * Used during transmutation to/from copper tier.
     *
     * @param sourceItem the item being transmuted (determines which copper type)
     * @return the copper gear item, or null if no equivalent exists
     */
    public ItemStack createCopperEquivalent(ItemStack sourceItem) {
        String toolType = extractToolType(sourceItem.getType().name());
        if (toolType == null) return null;

        CopperType copperType = TOOL_TYPE_MAP.get(toolType);
        if (copperType == null) return null;

        return createCopperItem(copperType);
    }

    /**
     * Create a copper gear item of the specified type.
     */
    public ItemStack createCopperItem(CopperType type) {
        if (!plugin.getConfigManager().isCopperGearEnabled()) return null;

        ItemStack item = new ItemStack(type.getBaseMaterial());
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return null;

        // Display name
        meta.displayName(Component.text(type.getDisplayName(), NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false));

        // Lore
        meta.lore(List.of(
                Component.text("Copper Tier", NamedTextColor.GOLD)
                        .decoration(TextDecoration.ITALIC, false),
                ARCANE_CODEX_FOOTER
        ));

        // PDC tags
        var pdc = meta.getPersistentDataContainer();
        pdc.set(copperGearKey, PersistentDataType.BYTE, (byte) 1);
        pdc.set(copperTypeKey, PersistentDataType.STRING, type.name());
        pdc.set(oxidationStageKey, PersistentDataType.INTEGER, 0);

        // Custom model data for texture
        meta.setCustomModelData(COPPER_CMD_BASE + type.ordinal());

        // Override attributes to copper-tier stats
        applyAttributes(meta, type);

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Apply copper-tier attribute modifiers, overriding the iron base stats.
     */
    private void applyAttributes(ItemMeta meta, CopperType type) {
        boolean isWeapon = switch (type) {
            case SWORD, PICKAXE, AXE, SHOVEL, HOE -> true;
            default -> false;
        };

        if (isWeapon) {
            // Attack damage
            meta.addAttributeModifier(Attribute.ATTACK_DAMAGE,
                    new AttributeModifier(
                            plugin.key("copper_attack_damage"),
                            type.getPrimaryStat() - 1, // -1 because base player damage is 1
                            AttributeModifier.Operation.ADD_NUMBER,
                            EquipmentSlotGroup.MAINHAND
                    ));
            // Attack speed
            meta.addAttributeModifier(Attribute.ATTACK_SPEED,
                    new AttributeModifier(
                            plugin.key("copper_attack_speed"),
                            type.getSecondaryStat() - 4, // -4 because base attack speed is 4
                            AttributeModifier.Operation.ADD_NUMBER,
                            EquipmentSlotGroup.MAINHAND
                    ));
        } else {
            // Armor value
            EquipmentSlotGroup slot = switch (type) {
                case HELMET -> EquipmentSlotGroup.HEAD;
                case CHESTPLATE -> EquipmentSlotGroup.CHEST;
                case LEGGINGS -> EquipmentSlotGroup.LEGS;
                case BOOTS -> EquipmentSlotGroup.FEET;
                default -> EquipmentSlotGroup.ARMOR;
            };

            meta.addAttributeModifier(Attribute.ARMOR,
                    new AttributeModifier(
                            plugin.key("copper_armor"),
                            type.getPrimaryStat(),
                            AttributeModifier.Operation.ADD_NUMBER,
                            slot
                    ));
            // Toughness (0 for copper)
            meta.addAttributeModifier(Attribute.ARMOR_TOUGHNESS,
                    new AttributeModifier(
                            plugin.key("copper_armor_toughness"),
                            type.getSecondaryStat(),
                            AttributeModifier.Operation.ADD_NUMBER,
                            slot
                    ));
        }
    }

    /**
     * Get the oxidation stage of a copper item (0-3, cosmetic only).
     * 0 = fresh, 1 = exposed, 2 = weathered, 3 = oxidized
     */
    public int getOxidationStage(ItemStack item) {
        if (!isCopperGear(item)) return 0;
        Integer stage = item.getItemMeta().getPersistentDataContainer()
                .get(oxidationStageKey, PersistentDataType.INTEGER);
        return stage != null ? stage : 0;
    }

    /**
     * Advance the oxidation stage by one (called by a scheduled task).
     * Updates custom_model_data for visual change.
     *
     * @return true if oxidation advanced, false if already fully oxidized or waxed
     */
    public boolean advanceOxidation(ItemStack item) {
        if (!isCopperGear(item)) return false;

        int currentStage = getOxidationStage(item);
        if (currentStage >= 3) return false;

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;

        int newStage = currentStage + 1;
        meta.getPersistentDataContainer().set(oxidationStageKey, PersistentDataType.INTEGER, newStage);

        // Update CMD to show oxidized texture variant
        CopperType type = getCopperType(item);
        if (type != null) {
            meta.setCustomModelData(COPPER_CMD_BASE + type.ordinal() + (newStage * 10));
        }

        item.setItemMeta(meta);
        return true;
    }

    /**
     * Extract the tool type suffix from a material name.
     * E.g., "IRON_SWORD" → "SWORD", "DIAMOND_CHESTPLATE" → "CHESTPLATE"
     */
    private String extractToolType(String materialName) {
        for (String suffix : TOOL_TYPE_MAP.keySet()) {
            if (materialName.endsWith("_" + suffix) || materialName.equals(suffix)) {
                return suffix;
            }
        }
        return null;
    }
}
