package com.arcanecodex.teleport;

import com.arcanecodex.ArcaneCodex;
import org.bukkit.inventory.ItemStack;

public final class TeleportItemFactory {
    private final ArcaneCodex plugin;

    public TeleportItemFactory(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    public ItemStack create(String id) {
        return plugin.getArcaneItems().create(id);
    }
}
