package com.arcanecodex.gui;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.teleport.WaystoneData;
import com.arcanecodex.ui.MenuFactory;
import com.arcanecodex.ui.MenuItems;
import com.arcanecodex.ui.MenuType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class WaystoneSelectGUI {

    private static final int[] WAYSTONE_SLOTS = {
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26,
            27, 28, 29, 30, 31, 32, 33, 34, 35,
            36, 37, 38, 39, 40, 41, 42, 43, 44
    };

    private final ArcaneCodex plugin;
    private final MenuFactory menuFactory;
    private final MenuItems menuItems;

    public WaystoneSelectGUI(ArcaneCodex plugin, MenuFactory menuFactory, MenuItems menuItems) {
        this.plugin = plugin;
        this.menuFactory = menuFactory;
        this.menuItems = menuItems;
    }

    public Inventory build(Player player, String mode, int page, String currentWaystoneKey) {
        List<WaystoneData> waystones = plugin.getWaystoneRegistry().discovered(player);
        int totalPages = Math.max(1, (int) Math.ceil((double) waystones.size() / WAYSTONE_SLOTS.length));
        int clampedPage = Math.max(0, Math.min(page, totalPages - 1));

        String payload = mode + "|" + clampedPage + "|" + (currentWaystoneKey == null ? "" : currentWaystoneKey);
        Inventory inv = menuFactory.create(MenuType.WAYSTONE_SELECT, payload, 54,
                Component.text("Waystones", NamedTextColor.DARK_AQUA));
        int travelCost = plugin.getConfigManager().getWaystoneTravelCost();
        int start = clampedPage * WAYSTONE_SLOTS.length;
        for (int i = 0; i < WAYSTONE_SLOTS.length; i++) {
            int index = start + i;
            if (index >= waystones.size()) {
                inv.setItem(WAYSTONE_SLOTS[i], menuItems.placeholder("No Waystone", Material.GRAY_STAINED_GLASS_PANE));
                continue;
            }
            WaystoneData data = waystones.get(index);
            ItemStack item = new ItemStack(Material.LODESTONE);
            var meta = item.getItemMeta();
            boolean current = data.key().equals(currentWaystoneKey);
            meta.displayName(Component.text(displayName(data), current ? NamedTextColor.GREEN : NamedTextColor.GOLD)
                    .decoration(TextDecoration.ITALIC, false));
            java.util.List<Component> lore = new java.util.ArrayList<>();
            lore.add(Component.text(format(data), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text(current ? "Current Waystone - you are already here" : "Click to travel", NamedTextColor.DARK_GRAY)
                    .decoration(TextDecoration.ITALIC, true));
            if (!current && travelCost > 0) {
                lore.add(Component.text("Costs " + travelCost + " Catalyst", NamedTextColor.GOLD)
                        .decoration(TextDecoration.ITALIC, false));
            }
            meta.lore(lore);
            if (current) meta.setEnchantmentGlintOverride(true);
            item.setItemMeta(meta);
            menuItems.stamp(item, current ? "noop" : "waystone_select", data.key());
            inv.setItem(WAYSTONE_SLOTS[i], item);
        }
        if (clampedPage > 0) {
            inv.setItem(45, menuItems.pageButton("Previous", false));
        }
        inv.setItem(49, menuItems.statusItem(waystones.isEmpty()
                ? "Discover a Waystone first."
                : "Page " + (clampedPage + 1) + "/" + totalPages + " - choose a discovered Waystone."));
        if (clampedPage < totalPages - 1) {
            inv.setItem(53, menuItems.pageButton("Next", true));
        } else {
            inv.setItem(53, menuItems.closeButton());
        }
        return inv;
    }

    private String format(WaystoneData data) {
        return data.location().getWorld().getName() + " "
                + data.location().getBlockX() + ", "
                + (data.location().getBlockY() + 1) + ", "
                + data.location().getBlockZ();
    }

    private String displayName(WaystoneData data) {
        return data.displayName() == null ? "Waystone" : data.displayName();
    }
}
