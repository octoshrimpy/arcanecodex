package com.arcanecodex.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player learns a new enchantment via any method.
 * Cancellable — cancel to prevent the knowledge being recorded.
 */
public class EnchantmentLearnedEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    public enum LearnSource { TEMPLATE, ITEM_STUDY, EXPERIMENTATION, ADMIN_COMMAND }

    private final String enchantmentKey;
    private final int level;
    private final LearnSource source;
    private boolean cancelled;

    public EnchantmentLearnedEvent(Player player, String enchantmentKey, int level, LearnSource source) {
        super(player);
        this.enchantmentKey = enchantmentKey;
        this.level = level;
        this.source = source;
    }

    public String getEnchantmentKey() { return enchantmentKey; }
    public int getLevel() { return level; }
    public LearnSource getSource() { return source; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { this.cancelled = cancel; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
