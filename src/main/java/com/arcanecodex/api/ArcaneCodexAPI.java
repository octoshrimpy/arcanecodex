package com.arcanecodex.api;

import com.arcanecodex.api.events.EnchantmentLearnedEvent.LearnSource;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Set;

/**
 * Public API for ArcaneCodex. Obtain via ArcaneCodex.getAPI().
 * All fire* methods call the corresponding Bukkit event and return whether
 * the event was NOT cancelled (i.e. true = proceed, false = cancelled).
 */
public interface ArcaneCodexAPI {

    /**
     * Returns true if the player has learned the given enchantment at the given level.
     * @param player the player
     * @param enchantmentKey namespaced or plain key (e.g. "sharpness" or "minecraft:sharpness")
     * @param level enchantment level (1-based)
     */
    boolean hasKnowledge(Player player, String enchantmentKey, int level);

    /**
     * Returns all enchantment keys the player has any knowledge of.
     */
    Set<String> getKnownEnchantments(Player player);

    /**
     * Grants the player knowledge of an enchantment at the given level.
     * Fires {@link com.arcanecodex.api.events.EnchantmentLearnedEvent}.
     * @return false if the event was cancelled
     */
    boolean grantKnowledge(Player player, String enchantmentKey, int level, LearnSource source);

    /**
     * Resets all Codex knowledge for a player.
     * Fires {@link com.arcanecodex.api.events.CodexResetEvent}.
     * @param initiator who triggered the reset (may equal the player)
     * @return false if the event was cancelled
     */
    boolean resetCodex(Player player, CommandSender initiator);

    /**
     * Fires {@link com.arcanecodex.api.events.EnchantmentAppliedEvent}.
     * Called after an enchantment is successfully applied at the smithing table.
     * @return false if the event was cancelled
     */
    boolean fireEnchantmentApplied(Player player, String enchantmentKey, int level, ItemStack resultItem);

    /**
     * Fires {@link com.arcanecodex.api.events.MaterialTransmutedEvent}.
     * Called after a material transmutation succeeds.
     * @return false if the event was cancelled
     */
    boolean fireMaterialTransmuted(Player player, ItemStack sourceItem, ItemStack resultItem);

    /**
     * Fires {@link com.arcanecodex.api.events.ExperimentationEvent}.
     * Called when a player attempts an experimentation at the Knowledge Altar.
     * @return false if the event was cancelled
     */
    boolean fireExperimentation(Player player, String essenceType1, String essenceType2,
                                String outputEnchantment, int outputLevel,
                                boolean success, double successChance);
}
