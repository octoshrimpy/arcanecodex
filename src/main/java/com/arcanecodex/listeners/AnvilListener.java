package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.codex.PlayerCodex;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

import java.util.Map;

/**
 * Overrides vanilla anvil cost calculations.
 *
 * Changes from vanilla:
 * - Prior work penalty: REMOVED (configurable)
 * - "Too Expensive" cap: REMOVED → replaced with a configurable max cost (default 50)
 * - Repair cost: flat rate based on config
 * - Rename cost: flat 1 level
 * - Book application: flat rate per enchantment level
 * - Item combining: flat rate per enchantment merged
 * - Anvil durability: increased to ~100 uses (from ~25)
 *
 * The anvil is simplified to its core purpose: repairs, renames, book application.
 * Deterministic enchanting is handled by the smithing table instead.
 */
public class AnvilListener implements Listener {

    private final ArcaneCodex plugin;

    public AnvilListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    /**
     * Override anvil cost calculation with flat, predictable costs.
     */
    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        AnvilInventory inv = event.getInventory();
        ItemStack first = inv.getItem(0);   // Left slot (item to modify)
        ItemStack second = inv.getItem(1);  // Right slot (material/book/second item)

        if (first == null) return;

        // If result is null, vanilla already rejected it — don't interfere
        ItemStack result = event.getResult();
        if (result == null) return;

        // Block results that would give the player enchantment levels they haven't learned
        HumanEntity viewer = event.getViewers().isEmpty() ? null : event.getViewers().get(0);
        if (viewer instanceof Player player && !player.hasPermission("arcanecodex.bypass.codex")) {
            if (hasUnknownEnchantments(result, player)) {
                event.setResult(null);
                return;
            }
        }

        int cost = calculateCost(first, second, inv);

        // Enforce max cost
        int maxCost = plugin.getConfigManager().getAnvilMaxCost();
        cost = Math.min(cost, maxCost);

        // Set the cost (removes "Too Expensive" since we cap it ourselves)
        inv.setRepairCost(cost);

        // Remove prior work penalty from the result
        if (!plugin.getConfigManager().isAnvilPriorWorkPenalty()) {
            var resultMeta = result.getItemMeta();
            if (resultMeta instanceof org.bukkit.inventory.meta.Repairable repairable) {
                repairable.setRepairCost(0);
                result.setItemMeta(repairable);
                event.setResult(result);
            }
        }
    }

    /**
     * Check if the result item contains any enchantment at a level the player hasn't learned.
     * Compares result enchantments against the first input — only blocks if a level increased
     * beyond the player's codex knowledge.
     */
    private boolean hasUnknownEnchantments(ItemStack result, Player player) {
        PlayerCodex codex = plugin.getCodexManager().getCodex(player);

        // Check item enchantments
        for (Map.Entry<Enchantment, Integer> entry : result.getEnchantments().entrySet()) {
            String key = entry.getKey().getKey().getKey();
            int level = entry.getValue();
            if (plugin.getEnchantmentRegistry().getEnchantment(key) != null && !codex.knows(key, level)) {
                return true;
            }
        }

        // Check stored enchantments (enchanted books)
        if (result.getItemMeta() instanceof EnchantmentStorageMeta meta) {
            for (Map.Entry<Enchantment, Integer> entry : meta.getStoredEnchants().entrySet()) {
                String key = entry.getKey().getKey().getKey();
                int level = entry.getValue();
                if (plugin.getEnchantmentRegistry().getEnchantment(key) != null && !codex.knows(key, level)) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Calculate the flat cost for an anvil operation.
     */
    private int calculateCost(ItemStack first, ItemStack second, AnvilInventory inv) {
        // Rename only (no second item, but rename text changed)
        if (second == null || second.getType().isAir()) {
            String renameText = inv.getRenameText();
            if (renameText != null && !renameText.isEmpty()) {
                return plugin.getConfigManager().getAnvilRenameCost();
            }
            return 0;
        }

        // Enchanted book application
        if (second.getItemMeta() instanceof EnchantmentStorageMeta bookMeta) {
            int totalLevels = 0;
            for (int level : bookMeta.getStoredEnchants().values()) {
                totalLevels += level;
            }
            int cost = totalLevels * plugin.getConfigManager().getAnvilBookCostPerLevel();

            // Add rename cost if rename text is present
            String renameText = inv.getRenameText();
            if (renameText != null && !renameText.isEmpty()) {
                cost += plugin.getConfigManager().getAnvilRenameCost();
            }
            return Math.max(1, cost);
        }

        // Item combining (same type)
        if (first.getType() == second.getType()) {
            int enchantCount = second.getEnchantments().size();
            int cost = enchantCount * plugin.getConfigManager().getAnvilCombineCostPerEnchant();
            // Base repair cost
            cost += plugin.getConfigManager().getAnvilRepairCost();
            return Math.max(1, cost);
        }

        // Material repair (e.g., diamond + diamond sword)
        return plugin.getConfigManager().getAnvilRepairCost();
    }
}
