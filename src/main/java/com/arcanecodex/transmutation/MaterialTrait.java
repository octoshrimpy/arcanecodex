package com.arcanecodex.transmutation;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.transmutation.MaterialLadder.Tier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages material traits — passive bonuses tied to an item's material tier.
 *
 * Traits make every material tier situationally useful:
 *   Wood/Leather  → Abundant   (free anvil repair)
 *   Stone/Chain   → Sturdy     (+10% durability effectiveness)
 *   Copper        → Conductive (Channeling on all weapons)
 *   Iron          → Reliable   (no special trait — baseline)
 *   Gold          → Lustrous   (+1 enchantment beyond normal limits)
 *   Diamond       → Prismatic  (+10% XP from all sources)
 *   Netherite     → Unyielding (fire immune + knockback resistance)
 *
 * Traits are applied as:
 * - Lore text (visible to the player)
 * - PDC tags (for trait detection in listeners)
 * - Attribute modifiers (where applicable, e.g., knockback resistance)
 */
public class MaterialTrait {

    private final ArcaneCodex plugin;
    private final NamespacedKey traitKey;
    private static final Component ARCANE_CODEX_FOOTER = Component.text("Arcane Codex", NamedTextColor.DARK_GRAY)
            .decoration(TextDecoration.ITALIC, false);

    public MaterialTrait(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.traitKey = plugin.key("material_trait");
    }

    /**
     * Apply the appropriate material trait to an item based on its tier.
     * Adds lore text and PDC tag. Removes any existing trait first.
     */
    public void applyTrait(ItemStack item, Tier tier) {
        if (item == null || tier == null) return;

        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        // Remove existing trait lore if present
        removeTrait(item);
        meta = item.getItemMeta(); // Re-fetch after removal

        TraitInfo trait = getTraitInfo(tier);
        if (trait == null) return; // Iron has no trait

        // Set PDC tag
        meta.getPersistentDataContainer().set(traitKey, PersistentDataType.STRING, trait.id());

        // Add trait lore line
        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        boolean hasFooter = lore.stream().anyMatch(line -> net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                .plainText().serialize(line).equals("Arcane Codex"));
        lore.removeIf(line -> net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                .plainText().serialize(line).equals("Arcane Codex"));
        lore.add(Component.empty());
        lore.add(Component.text("⬥ " + trait.name(), trait.color())
                .decoration(TextDecoration.ITALIC, false)
                .decoration(TextDecoration.BOLD, true));
        lore.add(Component.text("  " + trait.description(), NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        if (hasFooter) lore.add(ARCANE_CODEX_FOOTER);
        meta.lore(lore);

        // Apply attribute modifiers for specific traits
        applyTraitAttributes(meta, tier);

        item.setItemMeta(meta);
    }

    /**
     * Remove any existing material trait from an item.
     */
    public void removeTrait(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return;

        ItemMeta meta = item.getItemMeta();

        // Remove PDC tag
        meta.getPersistentDataContainer().remove(traitKey);

        // Remove trait lore lines (identified by the ⬥ prefix)
        if (meta.hasLore()) {
            List<Component> lore = new ArrayList<>(meta.lore());
            lore.removeIf(line -> {
                String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                        .plainText().serialize(line);
                return plain.startsWith("⬥ ") || plain.startsWith("  ") && lore.indexOf(line) > 0;
            });
            // Also remove trailing empty lines from trait section
            while (!lore.isEmpty() && lore.getLast().equals(Component.empty())) {
                lore.removeLast();
            }
            meta.lore(lore);
        }

        item.setItemMeta(meta);
    }

    /**
     * Get the trait ID from an item, if it has one.
     * @return trait ID string (e.g., "abundant", "sturdy"), or null
     */
    public String getTraitId(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer()
                .get(traitKey, PersistentDataType.STRING);
    }

    /**
     * Check if an item has a specific trait.
     */
    public boolean hasTrait(ItemStack item, String traitId) {
        return traitId.equals(getTraitId(item));
    }

    /**
     * Get trait info for a material tier.
     * @return null for Iron (no trait)
     */
    public TraitInfo getTraitInfo(Tier tier) {
        return switch (tier) {
            case WOOD_LEATHER -> new TraitInfo("abundant", "Abundant",
                    "Can be repaired at anvil for 0 levels", NamedTextColor.GREEN);
            case STONE_CHAIN -> new TraitInfo("sturdy", "Sturdy",
                    "+10% durability effectiveness", NamedTextColor.GRAY);
            case COPPER -> new TraitInfo("conductive", "Conductive",
                    "Channeling works on all copper weapons", NamedTextColor.GOLD);
            case IRON -> null; // No trait — baseline material
            case GOLD -> new TraitInfo("lustrous", "Lustrous",
                    "Can hold one additional enchantment", NamedTextColor.YELLOW);
            case DIAMOND -> new TraitInfo("prismatic", "Prismatic",
                    "+10% XP from all sources while equipped", NamedTextColor.AQUA);
            case NETHERITE -> new TraitInfo("unyielding", "Unyielding",
                    "Fire immune, +knockback resistance", NamedTextColor.DARK_RED);
        };
    }

    /**
     * Apply attribute modifiers for traits that need them (e.g., Netherite knockback resistance).
     */
    private void applyTraitAttributes(ItemMeta meta, Tier tier) {
        if (tier == Tier.NETHERITE) {
            double kbResistance = plugin.getConfigManager()
                    .getAnvilRepairCost(); // TODO: Use proper config path for netherite KB resist
            // Netherite's knockback resistance is handled via vanilla attributes already.
            // Additional per-piece resistance can be added here via AttributeModifier:
            // meta.addAttributeModifier(Attribute.GENERIC_KNOCKBACK_RESISTANCE, ...);
        }
    }

    /**
     * Trait metadata record.
     */
    public record TraitInfo(String id, String name, String description, NamedTextColor color) {}
}
