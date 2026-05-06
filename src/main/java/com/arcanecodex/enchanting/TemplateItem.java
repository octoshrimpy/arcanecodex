package com.arcanecodex.enchanting;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.commands.CodexCommand;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Manages creation and identification of Enchantment Template items.
 *
 * Templates are physical items found in structure loot chests.
 * Each represents a specific enchantment at a specific level.
 * Base item: an armor trim smithing template matching the enchantment's school.
 *
 * Templates can be used directly at the Smithing Table (template + item + tier gem),
 * or ritualized at a Codex on a Lectern to permanently learn the enchantment.
 *
 * Templates can be duplicated before using (crafting recipe).
 */
public class TemplateItem {

    private final ArcaneCodex plugin;
    private final NamespacedKey templateEnchantKey;
    private final NamespacedKey templateLevelKey;
    private static final Component ARCANE_CODEX_FOOTER = Component.text("Arcane Codex", NamedTextColor.DARK_GRAY)
            .decoration(TextDecoration.ITALIC, false);

    /** Maps each essence school to a thematically appropriate armor trim template. */
    private static final Map<String, Material> SCHOOL_TRIMS = Map.of(
            "combat",   Material.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE,
            "defense",  Material.WARD_ARMOR_TRIM_SMITHING_TEMPLATE,
            "mining",   Material.SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE,
            "arcane",   Material.VEX_ARMOR_TRIM_SMITHING_TEMPLATE,
            "aquatic",  Material.TIDE_ARMOR_TRIM_SMITHING_TEMPLATE,
            "nether",   Material.SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE,
            "ender",    Material.EYE_ARMOR_TRIM_SMITHING_TEMPLATE,
            "ranged",   Material.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE,
            "movement", Material.FLOW_ARMOR_TRIM_SMITHING_TEMPLATE
    );

    /** All trim materials used by templates, for fast identification. */
    public static final Set<Material> TEMPLATE_MATERIALS = Set.copyOf(SCHOOL_TRIMS.values());

    public TemplateItem(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.templateEnchantKey = plugin.key("template_enchant");
        this.templateLevelKey = plugin.key("template_level");
    }

    /**
     * Get the armor trim material for an essence school.
     * Falls back to SENTRY if the school is unknown.
     */
    public static Material trimForSchool(String essenceType) {
        return SCHOOL_TRIMS.getOrDefault(essenceType, Material.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE);
    }

    /**
     * Create an Enchantment Template item.
     *
     * @param enchantmentKey the enchantment (e.g., "sharpness")
     * @param level the enchantment level
     * @return the template ItemStack, or null if the enchantment is unknown
     */
    public ItemStack createTemplate(String enchantmentKey, int level) {
        EnchantmentData data = plugin.getEnchantmentRegistry().getEnchantment(enchantmentKey);
        if (data == null) return null;

        ItemStack item = new ItemStack(trimForSchool(data.essenceType()), 1);
        var meta = item.getItemMeta();

        // Display name: "Enchantment Template: Sharpness III"
        meta.displayName(Component.text("Enchantment Template: ", NamedTextColor.GOLD)
                .append(Component.text(data.displayName() + " " + CodexCommand.toRoman(level), NamedTextColor.YELLOW))
                .decoration(TextDecoration.ITALIC, false));

        // Lore with school info, tier gem, and usage instructions
        String tierGemName = tierGemForLevel(level);
        meta.lore(List.of(
                Component.text("School: " + capitalize(data.essenceType()), NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Tier Gem: " + tierGemName, NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("Smithing Table: template + item + tier gem", NamedTextColor.AQUA)
                        .decoration(TextDecoration.ITALIC, false),
                Component.text("Codex on Lectern: ritualize to learn permanently", NamedTextColor.AQUA)
                        .decoration(TextDecoration.ITALIC, false),
                Component.empty(),
                Component.text("Can be duplicated before use.", NamedTextColor.DARK_GRAY)
                        .decoration(TextDecoration.ITALIC, false),
                ARCANE_CODEX_FOOTER
        ));

        // Enchantment glow to make it look special
        meta.setEnchantmentGlintOverride(true);

        // PDC tags for identification
        var pdc = meta.getPersistentDataContainer();
        pdc.set(templateEnchantKey, PersistentDataType.STRING, enchantmentKey);
        pdc.set(templateLevelKey, PersistentDataType.INTEGER, level);

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Get the enchantment key from a template item.
     * @return the enchantment key, or null if not a template
     */
    public String getTemplateEnchantment(ItemStack item) {
        if (item == null || !TEMPLATE_MATERIALS.contains(item.getType())) return null;
        if (!item.hasItemMeta()) return null;

        return item.getItemMeta().getPersistentDataContainer()
                .get(templateEnchantKey, PersistentDataType.STRING);
    }

    /**
     * Get the enchantment level from a template item.
     * @return the level, or -1 if not a template
     */
    public int getTemplateLevel(ItemStack item) {
        if (item == null || !TEMPLATE_MATERIALS.contains(item.getType())) return -1;
        if (!item.hasItemMeta()) return -1;

        Integer level = item.getItemMeta().getPersistentDataContainer()
                .get(templateLevelKey, PersistentDataType.INTEGER);
        return level != null ? level : -1;
    }

    /**
     * Check if an ItemStack is an Enchantment Template.
     */
    public boolean isTemplate(ItemStack item) {
        return getTemplateEnchantment(item) != null;
    }

    /**
     * Get the tier gem name required for a given enchantment level.
     */
    private static String tierGemForLevel(int level) {
        return switch (level) {
            case 1 -> "Lapis Tier Gem";
            case 2 -> "Lapis Tier Gem Block";
            case 3 -> "Amethyst Tier Gem";
            case 4 -> "Emerald Tier Gem";
            case 5 -> "Diamond Tier Gem";
            default -> level > 5 ? "Nether-Star Tier Gem" : "Lapis Tier Gem";
        };
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
