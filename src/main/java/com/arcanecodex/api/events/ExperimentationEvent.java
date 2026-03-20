package com.arcanecodex.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player attempts an experimentation at the Knowledge Altar.
 * Cancellable — cancel to prevent the attempt (essence is still consumed).
 */
public class ExperimentationEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String essenceType1;
    private final String essenceType2;
    private final String outputEnchantment;
    private final int outputLevel;
    private final boolean success;
    private final double successChance;
    private boolean cancelled;

    public ExperimentationEvent(Player player, String essenceType1, String essenceType2,
                                 String outputEnchantment, int outputLevel,
                                 boolean success, double successChance) {
        super(player);
        this.essenceType1 = essenceType1;
        this.essenceType2 = essenceType2;
        this.outputEnchantment = outputEnchantment;
        this.outputLevel = outputLevel;
        this.success = success;
        this.successChance = successChance;
    }

    public String getEssenceType1() { return essenceType1; }
    public String getEssenceType2() { return essenceType2; }
    public String getOutputEnchantment() { return outputEnchantment; }
    public int getOutputLevel() { return outputLevel; }
    public boolean isSuccess() { return success; }
    public double getSuccessChance() { return successChance; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { this.cancelled = cancel; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
