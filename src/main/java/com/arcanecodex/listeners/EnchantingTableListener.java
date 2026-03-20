package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import org.bukkit.enchantments.EnchantmentOffer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;

/**
 * Caps the enchanting table at Tier I-II enchantments.
 *
 * The enchanting table becomes the "quick and dirty" early-game option:
 * - Still works with vanilla RNG
 * - Capped at max level II for any enchantment
 * - Bookshelves improve odds within that cap but don't raise it
 * - Useful for disposable gear before the player has a Codex workflow
 *
 * Once players have Knowledge Altar + smithing table, the enchanting table
 * is naturally outclassed (by design).
 */
public class EnchantingTableListener implements Listener {

    private final ArcaneCodex plugin;

    public EnchantingTableListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    /**
     * Modify enchantment offers to cap at the configured max level.
     * Fires when a player places an item in the enchanting table.
     */
    @EventHandler
    public void onPrepareEnchant(PrepareItemEnchantEvent event) {
        if (!plugin.getConfigManager().isEnchantingTableEnabled()) {
            event.setCancelled(true);
            return;
        }

        int maxLevel = plugin.getConfigManager().getEnchantingTableMaxLevel();

        // Cap each offer's enchantment level
        for (EnchantmentOffer offer : event.getOffers()) {
            if (offer != null && offer.getEnchantmentLevel() > maxLevel) {
                offer.setEnchantmentLevel(maxLevel);
            }
        }
    }

    /**
     * Enforce the cap when the enchantment is actually applied.
     * This catches any enchantments that slip through the prepare event.
     */
    @EventHandler
    public void onEnchantItem(EnchantItemEvent event) {
        if (!plugin.getConfigManager().isEnchantingTableEnabled()) {
            event.setCancelled(true);
            return;
        }

        int maxLevel = plugin.getConfigManager().getEnchantingTableMaxLevel();

        // Cap all enchantments in the result
        var enchantsToAdd = event.getEnchantsToAdd();
        for (var entry : enchantsToAdd.entrySet()) {
            if (entry.getValue() > maxLevel) {
                enchantsToAdd.put(entry.getKey(), maxLevel);
            }
        }
    }
}
