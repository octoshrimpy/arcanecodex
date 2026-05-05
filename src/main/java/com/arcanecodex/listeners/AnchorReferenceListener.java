package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.ui.ArcaneMenuHolder;
import com.arcanecodex.ui.MenuType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public final class AnchorReferenceListener implements Listener {
    private final ArcaneCodex plugin;

    public AnchorReferenceListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof ArcaneMenuHolder holder)) return;
        if (holder.menuType() != MenuType.ANCHOR_REFERENCE) return;

        event.setCancelled(true);
        String action = plugin.getGuiManager().getMenuItems().action(event.getCurrentItem());
        if ("close".equals(action)) {
            player.closeInventory();
        } else if ("anchor_grammar".equals(action)) {
            plugin.getGuiManager().openAnchorGrammar(player);
        } else if ("anchor_board".equals(action)) {
            plugin.getGuiManager().openAnchorReference(player);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof ArcaneMenuHolder holder)) return;
        if (holder.menuType() != MenuType.ANCHOR_REFERENCE) return;
        event.setCancelled(true);
    }
}
