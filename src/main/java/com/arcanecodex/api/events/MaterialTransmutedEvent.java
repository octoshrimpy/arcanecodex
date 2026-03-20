package com.arcanecodex.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player transmutes an item to a new material tier.
 * Cancellable — cancel to prevent the transmutation.
 */
public class MaterialTransmutedEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final ItemStack sourceItem;
    private final ItemStack resultItem;
    private boolean cancelled;

    public MaterialTransmutedEvent(Player player, ItemStack sourceItem, ItemStack resultItem) {
        super(player);
        this.sourceItem = sourceItem;
        this.resultItem = resultItem;
    }

    public ItemStack getSourceItem() { return sourceItem; }
    public ItemStack getResultItem() { return resultItem; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { this.cancelled = cancel; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
