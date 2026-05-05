package com.arcanecodex.ui;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;

public final class MenuFactory {

    public Inventory create(MenuType type, String payload, int size, Component title) {
        ArcaneMenuHolder holder = new ArcaneMenuHolder(type, payload);
        Inventory inventory = Bukkit.createInventory(holder, size, title);
        holder.inventory(inventory);
        return inventory;
    }
}
