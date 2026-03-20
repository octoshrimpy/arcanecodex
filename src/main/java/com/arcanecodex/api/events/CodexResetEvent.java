package com.arcanecodex.api.events;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player's Codex knowledge is reset.
 * Cancellable — cancel to prevent the reset.
 */
public class CodexResetEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final CommandSender initiator;
    private boolean cancelled;

    public CodexResetEvent(Player player, CommandSender initiator) {
        super(player);
        this.initiator = initiator;
    }

    /** The admin or system that initiated the reset (may equal the player). */
    public CommandSender getInitiator() { return initiator; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { this.cancelled = cancel; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
