package com.arcanecodex.transmutation;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.transmutation.MaterialLadder.Tier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Core transmutation logic — transforms items between material tiers
 * while preserving enchantments, durability percentage, custom data, and trims.
 *
 * Transmutation flow:
 * 1. Validate: source item is tiered gear, template is upgrade/downgrade,
 *    target material matches the destination tier
 * 2. Determine target tier (current ± 1)
 * 3. Create new item of target material
 * 4. Copy over: enchantments, display name, lore, PDC data, trim patterns
 * 5. Scale durability as a percentage of max
 * 6. Apply material trait for the new tier
 */
public class TransmuteHandler {

    private final ArcaneCodex plugin;
    private final NamespacedKey originalMaterialKey;
    private final NamespacedKey upgradeTemplateKey;
    private final NamespacedKey downgradeTemplateKey;
    private static final Component ARCANE_CODEX_FOOTER = Component.text("Arcane Codex", NamedTextColor.DARK_GRAY)
            .decoration(TextDecoration.ITALIC, false);

    /** PDC keys that should NOT be copied during transferProperties */
    private final Set<NamespacedKey> excludedPdcKeys;

    public TransmuteHandler(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.originalMaterialKey = plugin.key("original_material");
        this.upgradeTemplateKey = plugin.key("upgrade_template");
        this.downgradeTemplateKey = plugin.key("downgrade_template");
        this.excludedPdcKeys = Set.of(
                originalMaterialKey,
                plugin.key("copper_gear"),
                plugin.key("copper_type"),
                plugin.key("oxidation_stage"),
                plugin.key("material_trait")
        );
    }

    /**
     * Attempt to transmute an item to a new tier.
     *
     * @param sourceItem the item being transmuted
     * @param isUpgrade true for upgrade, false for downgrade
     * @param targetMaterial the material provided in the right slot (for validation)
     * @return the transmuted item, or null if transmutation is invalid
     */
    public ItemStack transmute(ItemStack sourceItem, boolean isUpgrade, Material targetMaterial) {
        MaterialLadder ladder = plugin.getMaterialLadder();

        Tier currentTier = ladder.getTier(sourceItem);
        if (currentTier == null) return null;

        Tier targetTier = isUpgrade ? ladder.getNextTier(currentTier) : ladder.getPreviousTier(currentTier);
        if (targetTier == null) return null;

        // Validate the target material matches the destination tier
        boolean isArmor = ladder.isArmor(sourceItem);
        if (!ladder.isValidTargetMaterial(targetMaterial, targetTier, isArmor)) {
            return null;
        }

        // Create the transmuted item
        Material equivalent = ladder.getEquivalentMaterial(sourceItem, targetTier);
        if (equivalent == null) return null;
        ItemStack result = new ItemStack(equivalent);

        // Transfer properties
        transferProperties(sourceItem, result);

        // Scale durability
        if (plugin.getConfigManager().isPreserveDurabilityPercent()) {
            scaleDurability(sourceItem, result);
        }

        // Record original material for history tracking
        ItemMeta resultMeta = result.getItemMeta();
        if (resultMeta != null) {
            String originalMat = getOriginalMaterial(sourceItem);
            if (originalMat == null) {
                originalMat = sourceItem.getType().name();
            }
            resultMeta.getPersistentDataContainer()
                    .set(originalMaterialKey, PersistentDataType.STRING, originalMat);
            result.setItemMeta(resultMeta);
        }

        // Apply material trait for the new tier
        if (plugin.getConfigManager().isMaterialTraitsEnabled()) {
            plugin.getMaterialTrait().applyTrait(result, targetTier);
        }

        return result;
    }

    /**
     * Transfer enchantments, display name, lore, and other metadata from source to result.
     */
    private void transferProperties(ItemStack source, ItemStack result) {
        ItemMeta sourceMeta = source.getItemMeta();
        ItemMeta resultMeta = result.getItemMeta();
        if (sourceMeta == null || resultMeta == null) return;

        // Enchantments
        if (plugin.getConfigManager().isPreserveEnchantments()) {
            for (var entry : sourceMeta.getEnchants().entrySet()) {
                resultMeta.addEnchant(entry.getKey(), entry.getValue(), true);
            }
        }

        // Display name
        if (sourceMeta.hasDisplayName()) {
            resultMeta.displayName(sourceMeta.displayName());
        }

        // Lore — filter out trait lines ("⬥ ") since applyTrait() will re-add for the new tier
        if (sourceMeta.hasLore()) {
            PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
            List<Component> filteredLore = new ArrayList<>();
            for (Component line : sourceMeta.lore()) {
                String text = plain.serialize(line);
                if (text.startsWith("⬥ ")) continue;
                filteredLore.add(line);
            }
            if (!filteredLore.isEmpty()) {
                resultMeta.lore(filteredLore);
            }
        }

        // Copy PDC data, excluding keys managed by transmutation/copper/trait systems
        var sourcePdc = sourceMeta.getPersistentDataContainer();
        var resultPdc = resultMeta.getPersistentDataContainer();
        for (NamespacedKey key : sourcePdc.getKeys()) {
            if (excludedPdcKeys.contains(key)) continue;

            // Copy string values (most common)
            String strVal = sourcePdc.get(key, PersistentDataType.STRING);
            if (strVal != null) {
                resultPdc.set(key, PersistentDataType.STRING, strVal);
                continue;
            }
            Integer intVal = sourcePdc.get(key, PersistentDataType.INTEGER);
            if (intVal != null) {
                resultPdc.set(key, PersistentDataType.INTEGER, intVal);
            }
            // Additional PDC types can be copied as needed
        }

        // TODO: Copy armor trim data if preserve_trims is enabled
        // This requires checking for ArmorMeta and copying TrimPattern

        result.setItemMeta(resultMeta);
    }

    /**
     * Scale durability from source to result as a percentage of max.
     * A 50% used iron sword becomes a 50% used diamond sword.
     */
    private void scaleDurability(ItemStack source, ItemStack result) {
        if (!(source.getItemMeta() instanceof Damageable sourceDmg)) return;
        if (!(result.getItemMeta() instanceof Damageable resultDmg)) return;

        int sourceMaxDura = source.getType().getMaxDurability();
        int resultMaxDura = result.getType().getMaxDurability();
        if (sourceMaxDura <= 0 || resultMaxDura <= 0) return;

        // Calculate durability percentage remaining
        double percentRemaining = 1.0 - ((double) sourceDmg.getDamage() / sourceMaxDura);
        percentRemaining = Math.max(0, Math.min(1, percentRemaining));

        // Apply to result
        int resultDamage = (int) Math.round(resultMaxDura * (1.0 - percentRemaining));
        resultDmg.setDamage(resultDamage);
        result.setItemMeta((ItemMeta) resultDmg);
    }

    /**
     * Get the original material of an item (before any transmutations).
     * @return the original material name, or null if never transmuted
     */
    public String getOriginalMaterial(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer()
                .get(originalMaterialKey, PersistentDataType.STRING);
    }

    /**
     * Check if an ItemStack is an Upgrade Template.
     */
    public boolean isUpgradeTemplate(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(upgradeTemplateKey, PersistentDataType.BYTE);
    }

    /**
     * Check if an ItemStack is a Downgrade Template.
     */
    public boolean isDowngradeTemplate(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer()
                .has(downgradeTemplateKey, PersistentDataType.BYTE);
    }

    /**
     * Create an Upgrade Template item.
     * Base item: Smithing Template with PDC tag and lore.
     */
    public ItemStack createUpgradeTemplate() {
        ItemStack item = new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
        var meta = item.getItemMeta();

        meta.displayName(net.kyori.adventure.text.Component.text("Upgrade Template",
                        net.kyori.adventure.text.format.NamedTextColor.AQUA)
                .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
        meta.lore(java.util.List.of(
                net.kyori.adventure.text.Component.text("Transmutes gear one tier UP", net.kyori.adventure.text.format.NamedTextColor.GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.text("Use at the Smithing Table", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.text("All enchantments preserved", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.empty(),
                net.kyori.adventure.text.Component.text("Right slot: block of the target tier", net.kyori.adventure.text.format.NamedTextColor.GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.text("Oak Planks / Cobblestone / Copper Block", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.text("Iron Block / Gold Block / Diamond Block", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.text("Netherite Ingot", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                ARCANE_CODEX_FOOTER
        ));
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        meta.getPersistentDataContainer().set(upgradeTemplateKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Create a Downgrade Template item.
     */
    public ItemStack createDowngradeTemplate() {
        ItemStack item = new ItemStack(Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE);
        var meta = item.getItemMeta();

        meta.displayName(net.kyori.adventure.text.Component.text("Downgrade Template",
                        net.kyori.adventure.text.format.NamedTextColor.GOLD)
                .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
        meta.lore(java.util.List.of(
                net.kyori.adventure.text.Component.text("Transmutes gear one tier DOWN", net.kyori.adventure.text.format.NamedTextColor.GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.text("Use at the Smithing Table", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.text("All enchantments preserved", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.empty(),
                net.kyori.adventure.text.Component.text("Right slot: block of the target tier", net.kyori.adventure.text.format.NamedTextColor.GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.text("Oak Planks / Cobblestone / Copper Block", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.text("Iron Block / Gold Block / Diamond Block", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                net.kyori.adventure.text.Component.text("Netherite Ingot", net.kyori.adventure.text.format.NamedTextColor.DARK_GRAY)
                        .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                ARCANE_CODEX_FOOTER
        ));
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        meta.getPersistentDataContainer().set(downgradeTemplateKey, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
        return item;
    }
}
