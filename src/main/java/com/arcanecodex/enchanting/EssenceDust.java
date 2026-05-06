package com.arcanecodex.enchanting;

import com.arcanecodex.ArcaneCodex;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Map;

/**
 * Manages creation and identification of Essence Dust items.
 *
 * Essence Dust is the primary currency for applying enchantments.
 * Each type corresponds to an enchantment school and has a distinct color.
 * Base item: Glowstone Dust (with custom model data and PDC tags).
 *
 * Obtained by:
 * 1. Grinding enchanted items at the grindstone → essence matching the enchantment's school
 * 2. Grinding template duplicates → 2x essence of the template's school
 * 3. Rare mob drops (configurable)
 */
public class EssenceDust {

    private final ArcaneCodex plugin;
    private final NamespacedKey essenceTypeKey;
    private static final Component ARCANE_CODEX_FOOTER = Component.text("Arcane Codex", NamedTextColor.DARK_GRAY)
            .decoration(TextDecoration.ITALIC, false);

    /** Essence type → display name and color */
    private static final Map<String, EssenceInfo> ESSENCE_TYPES = Map.of(
            "combat", new EssenceInfo("Combat Essence", NamedTextColor.RED, 1001),
            "defense", new EssenceInfo("Defense Essence", NamedTextColor.BLUE, 1002),
            "mining", new EssenceInfo("Mining Essence", NamedTextColor.GOLD, 1003),
            "arcane", new EssenceInfo("Arcane Essence", NamedTextColor.DARK_PURPLE, 1004),
            "aquatic", new EssenceInfo("Aquatic Essence", NamedTextColor.DARK_AQUA, 1005),
            "nether", new EssenceInfo("Nether Essence", NamedTextColor.GOLD, 1006),
            "ender", new EssenceInfo("Ender Essence", NamedTextColor.DARK_PURPLE, 1007),
            "ranged", new EssenceInfo("Ranged Essence", NamedTextColor.WHITE, 1008),
            "movement", new EssenceInfo("Movement Essence", NamedTextColor.GREEN, 1009)
    );

    public EssenceDust(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.essenceTypeKey = plugin.key("essence_type");
    }

    /**
     * Create an Essence Dust item of the specified type.
     * @param essenceType one of the ESSENCE_TYPES keys
     * @return the ItemStack, or null if unknown type
     */
    public ItemStack createEssence(String essenceType) {
        EssenceInfo info = ESSENCE_TYPES.get(essenceType);
        if (info == null) return null;

        ItemStack item = new ItemStack(Material.GLOWSTONE_DUST, 1);
        var meta = item.getItemMeta();

        meta.displayName(Component.text(info.name(), info.color())
                .decoration(TextDecoration.ITALIC, false));

        meta.lore(List.of(
                Component.text("Enchanting material", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Used at the Smithing Table", NamedTextColor.DARK_GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                ARCANE_CODEX_FOOTER
        ));

        // Tag with essence type for identification
        meta.getPersistentDataContainer().set(essenceTypeKey, PersistentDataType.STRING, essenceType);

        // Custom model data for resource pack textures
        meta.setCustomModelData(info.customModelData());

        // Arcane essence is consumable regardless of hunger
        if ("arcane".equals(essenceType)) {
            var food = meta.getFood();
            food.setNutrition(0);
            food.setSaturation(0);
            food.setCanAlwaysEat(true);
            meta.setFood(food);

        }

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Get the essence type from an ItemStack, if it's an Essence Dust item.
     * @return the essence type string, or null if not essence dust
     */
    public String getEssenceType(ItemStack item) {
        if (item == null || item.getType() != Material.GLOWSTONE_DUST) return null;
        if (!item.hasItemMeta()) return null;

        return item.getItemMeta().getPersistentDataContainer()
                .get(essenceTypeKey, PersistentDataType.STRING);
    }

    /**
     * Check if an ItemStack is any type of Essence Dust.
     */
    public boolean isEssenceDust(ItemStack item) {
        return getEssenceType(item) != null;
    }

    /**
     * @return All valid essence type keys.
     */
    public static java.util.Set<String> getValidTypes() {
        return ESSENCE_TYPES.keySet();
    }

    private record EssenceInfo(String name, NamedTextColor color, int customModelData) {}
}
