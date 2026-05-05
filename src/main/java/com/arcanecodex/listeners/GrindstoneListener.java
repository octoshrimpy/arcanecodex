package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.enchanting.EnchantmentData;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.inventory.GrindstoneInventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Reworks the grindstone into an Essence Dust refinery.
 *
 * Vanilla behavior: grindstone strips enchantments and returns XP.
 * ArcaneCodex behavior: grindstone strips enchantments and returns Essence Dust
 * matching the enchantments' schools.
 *
 * Conversion rate: 1 Essence Dust per enchantment level stripped
 *   - Sharpness III → 3 Combat Essence
 *   - Protection IV → 4 Defense Essence
 *   - Sharpness III + Unbreaking II → 3 Combat + 2 Arcane
 *
 * Also resets the anvil work counter (prior work penalty) on the output item
 * if configured to do so.
 *
 * This makes every enchanted item valuable as raw material for the
 * deterministic enchanting system.
 */
public class GrindstoneListener implements Listener {

    private final ArcaneCodex plugin;

    public GrindstoneListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPrepareGrindstone(PrepareGrindstoneEvent event) {
        GrindstoneInventory grindstone = event.getInventory();
        ItemStack top = grindstone.getItem(0);
        ItemStack bottom = grindstone.getItem(1);
        if (isSingleAmethystShard(top, bottom) || isSingleAmethystShard(bottom, top)) {
            event.setResult(plugin.getArcaneItems().create(com.arcanecodex.items.ArcaneItems.AMETHYST_DUST, 2));
        }
    }

    /**
     * When a player takes the result from the grindstone, give them Essence Dust
     * instead of XP for the removed enchantments.
     */
    @EventHandler
    public void onGrindstoneResult(InventoryClickEvent event) {
        if (event.getInventory().getType() != InventoryType.GRINDSTONE) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;

        // Only care about clicks on the result slot (slot 2 in grindstone)
        if (event.getSlotType() != InventoryType.SlotType.RESULT) return;
        if (event.getCurrentItem() == null || event.getCurrentItem().getType().isAir()) return;

        GrindstoneInventory grindstone = (GrindstoneInventory) event.getInventory();

        if (isSingleAmethystShard(grindstone.getItem(0), grindstone.getItem(1))
                || isSingleAmethystShard(grindstone.getItem(1), grindstone.getItem(0))) {
            event.setCancelled(true);
            grindstone.setItem(0, null);
            grindstone.setItem(1, null);
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                ItemStack dust = plugin.getArcaneItems().create(com.arcanecodex.items.ArcaneItems.AMETHYST_DUST, 2);
                var overflow = player.getInventory().addItem(dust);
                overflow.values().forEach(dropped -> player.getWorld().dropItemNaturally(player.getLocation(), dropped));
            });
            return;
        }

        // Collect all enchantments from both input slots
        Map<String, Integer> removedEnchantments = new HashMap<>();
        collectEnchantments(grindstone.getItem(0), removedEnchantments);
        collectEnchantments(grindstone.getItem(1), removedEnchantments);

        if (removedEnchantments.isEmpty()) return;

        // Calculate essence dust to give per school
        Map<String, Integer> essenceAmounts = new HashMap<>();
        int essencePerLevel = plugin.getConfigManager().getGrindstoneEssencePerLevel();

        for (var entry : removedEnchantments.entrySet()) {
            EnchantmentData data = plugin.getEnchantmentRegistry().getEnchantment(entry.getKey());
            if (data == null) continue;

            String essenceType = data.essenceType();
            int amount = entry.getValue() * essencePerLevel;
            essenceAmounts.merge(essenceType, amount, Integer::sum);
        }

        // Give essence dust to the player (scheduled for next tick to avoid conflicts)
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            for (var entry : essenceAmounts.entrySet()) {
                ItemStack essence = plugin.getEssenceDust().createEssence(entry.getKey());
                if (essence != null) {
                    essence.setAmount(entry.getValue());
                    // Add to inventory, drop excess on ground
                    var overflow = player.getInventory().addItem(essence);
                    for (ItemStack dropped : overflow.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), dropped);
                    }
                }
            }
            plugin.getAdvancementManager().grant(player, "dust_to_dust");
        });

        // Reset anvil work counter if configured
        if (plugin.getConfigManager().doesGrindstoneResetAnvilCounter()) {
            ItemStack result = event.getCurrentItem();
            if (result != null && result.getItemMeta() instanceof org.bukkit.inventory.meta.Repairable repairable) {
                repairable.setRepairCost(0);
                result.setItemMeta(repairable);
            }
        }
    }

    /**
     * Collect enchantments from an item into the accumulator map.
     */
    private void collectEnchantments(ItemStack item, Map<String, Integer> accumulator) {
        if (item == null || !item.hasItemMeta()) return;

        for (Map.Entry<Enchantment, Integer> entry : item.getEnchantments().entrySet()) {
            String key = entry.getKey().getKey().getKey();
            // Use max level if same enchantment appears on both inputs
            accumulator.merge(key, entry.getValue(), Math::max);
        }
    }

    private boolean isSingleAmethystShard(ItemStack candidate, ItemStack other) {
        return candidate != null
                && candidate.getType() == org.bukkit.Material.AMETHYST_SHARD
                && (other == null || other.getType().isAir());
    }
}
