package com.arcanecodex.api;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.api.events.*;
import com.arcanecodex.api.events.EnchantmentLearnedEvent.LearnSource;
import com.arcanecodex.codex.PlayerCodex;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Set;

/**
 * Internal implementation of {@link ArcaneCodexAPI}.
 * Obtained via {@code ArcaneCodex.getApiImpl()} internally,
 * or {@code ArcaneCodex.getAPI()} for external plugins.
 */
public class ArcaneCodexAPIImpl implements ArcaneCodexAPI {

    private final ArcaneCodex plugin;

    public ArcaneCodexAPIImpl(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    // ─── Knowledge queries ───────────────────────────────────────────────────

    @Override
    public boolean hasKnowledge(Player player, String enchantmentKey, int level) {
        return plugin.getCodexManager().getCodex(player).knows(enchantmentKey, level);
    }

    @Override
    public Set<String> getKnownEnchantments(Player player) {
        return plugin.getCodexManager().getCodex(player).getKnownEnchantments().keySet();
    }

    // ─── Knowledge mutation ──────────────────────────────────────────────────

    @Override
    public boolean grantKnowledge(Player player, String enchantmentKey, int level, LearnSource source) {
        EnchantmentLearnedEvent event = new EnchantmentLearnedEvent(player, enchantmentKey, level, source);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return false;

        plugin.getCodexManager().getCodex(player).learnEnchantment(enchantmentKey, level);
        plugin.getCodexManager().saveCodex(player);
        return true;
    }

    @Override
    public boolean resetCodex(Player player, CommandSender initiator) {
        CodexResetEvent event = new CodexResetEvent(player, initiator);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return false;

        plugin.getCodexManager().resetCodex(player);
        return true;
    }

    // ─── Convenience fire methods (used internally by listeners) ────────────

    /**
     * Fires {@link EnchantmentLearnedEvent} and, if not cancelled, records knowledge.
     * Use this from listeners instead of calling grantKnowledge directly.
     */
    public boolean fireEnchantmentLearned(Player player, String enchantmentKey, int level, LearnSource source) {
        return grantKnowledge(player, enchantmentKey, level, source);
    }

    @Override
    public boolean fireEnchantmentApplied(Player player, String enchantmentKey, int level, ItemStack resultItem) {
        EnchantmentAppliedEvent event = new EnchantmentAppliedEvent(player, enchantmentKey, level, resultItem);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    @Override
    public boolean fireMaterialTransmuted(Player player, ItemStack sourceItem, ItemStack resultItem) {
        MaterialTransmutedEvent event = new MaterialTransmutedEvent(player, sourceItem, resultItem);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    @Override
    public boolean fireExperimentation(Player player, String essenceType1, String essenceType2,
                                       String outputEnchantment, int outputLevel,
                                       boolean success, double successChance) {
        ExperimentationEvent event = new ExperimentationEvent(
                player, essenceType1, essenceType2,
                outputEnchantment, outputLevel,
                success, successChance);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    /**
     * Fires {@link TemplateStudiedEvent} and, if not cancelled, records knowledge.
     */
    public boolean fireTemplateStudied(Player player, ItemStack template, String enchantmentKey, int level) {
        TemplateStudiedEvent event = new TemplateStudiedEvent(player, template, enchantmentKey, level);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return false;

        plugin.getCodexManager().getCodex(player).learnEnchantment(enchantmentKey, level);
        plugin.getCodexManager().saveCodex(player);
        return true;
    }

    public boolean fireTeleportPerformed(Player player, Location destination) {
        TeleportPerformedEvent event = new TeleportPerformedEvent(player, destination);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    public boolean fireWaystoneDiscovered(Player player, Location waystone) {
        WaystoneDiscoveredEvent event = new WaystoneDiscoveredEvent(player, waystone);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    public boolean fireSoulLinked(Player player, Location waystone) {
        SoulLinkedEvent event = new SoulLinkedEvent(player, waystone);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }
}
