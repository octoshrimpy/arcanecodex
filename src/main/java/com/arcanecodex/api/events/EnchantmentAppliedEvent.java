package com.arcanecodex.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player applies an enchantment to an item via the smithing table flow.
 * Cancellable — cancel to prevent application (resources are NOT refunded if cancelled here).
 */
public class EnchantmentAppliedEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String enchantmentKey;
    private final int level;
    private final ItemStack resultItem;
    private boolean cancelled;

    public EnchantmentAppliedEvent(Player player, String enchantmentKey, int level, ItemStack resultItem) {
        super(player);
        this.enchantmentKey = enchantmentKey;
        this.level = level;
        this.resultItem = resultItem;
    }

    public String getEnchantmentKey() { return enchantmentKey; }
    public int getLevel() { return level; }
    public ItemStack getResultItem() { return resultItem; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { this.cancelled = cancel; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
