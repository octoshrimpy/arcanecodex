package com.arcanecodex.ui;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class ArcaneMenuHolder implements InventoryHolder {
    private final MenuType menuType;
    private final String payload;
    private Inventory inventory;

    public ArcaneMenuHolder(MenuType menuType, String payload) {
        this.menuType = menuType;
        this.payload = payload;
    }

    public MenuType menuType() {
        return menuType;
    }

    public String payload() {
        return payload;
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
