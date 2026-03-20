package com.arcanecodex.api.events;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Fired when a player consumes an Enchantment Template at the Knowledge Altar.
 * Cancellable — cancel to prevent template consumption and knowledge gain.
 */
public class TemplateStudiedEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final ItemStack template;
    private final String enchantmentKey;
    private final int level;
    private boolean cancelled;

    public TemplateStudiedEvent(Player player, ItemStack template, String enchantmentKey, int level) {
        super(player);
        this.template = template;
        this.enchantmentKey = enchantmentKey;
        this.level = level;
    }

    public ItemStack getTemplate() { return template; }
    public String getEnchantmentKey() { return enchantmentKey; }
    public int getLevel() { return level; }

    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { this.cancelled = cancel; }
    @Override public @NotNull HandlerList getHandlers() { return HANDLERS; }
    public static HandlerList getHandlerList() { return HANDLERS; }
}
