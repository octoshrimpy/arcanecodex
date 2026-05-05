package com.arcanecodex.gui;

import com.arcanecodex.ui.MenuFactory;
import com.arcanecodex.ui.MenuItems;
import com.arcanecodex.ui.MenuType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;

import java.util.List;

public final class AnchorReferenceGUI {

    private final MenuFactory menuFactory;
    private final MenuItems menuItems;

    public AnchorReferenceGUI(MenuFactory menuFactory, MenuItems menuItems) {
        this.menuFactory = menuFactory;
        this.menuItems = menuItems;
    }

    public Inventory buildAnchors() {
        Inventory inv = menuFactory.create(MenuType.ANCHOR_REFERENCE, "anchors", 54,
                Component.text("Anchor Reference", NamedTextColor.DARK_AQUA));
        row(inv, 0, "IDENTITY", Material.NAME_TAG, List.of("Name Tag", "Banner", "Armor Trim", "Banner Pattern"));
        row(inv, 1, "INSTRUCTION", Material.PAPER, List.of("Paper", "Book", "Spell Page", "Map"));
        row(inv, 2, "BODY / SOUL", Material.BONE, List.of("Bone", "Skull", "Echo Shard", "Soul Link"));
        row(inv, 3, "PLACE", Material.LODESTONE, List.of("Lodestone", "Waystone", "Beacon", "Conduit", "Respawn Anchor"));
        row(inv, 4, "ROUTE", Material.COMPASS, List.of("Compass", "Bound Page", "Wayfinder Tome", "Recall Crystal"));
        inv.setItem(49, menuItems.action(Material.BOOK, "Crafting Grammar", List.of(), "anchor_grammar", ""));
        inv.setItem(53, menuItems.closeButton());
        return inv;
    }

    public Inventory buildGrammar() {
        Inventory inv = menuFactory.create(MenuType.ANCHOR_REFERENCE, "grammar", 54,
                Component.text("Crafting Grammar", NamedTextColor.DARK_AQUA));
        row(inv, 0, "FUEL", Material.BLAZE_POWDER, List.of("Catalyst", "Soul Catalyst", "XP Bottle"));
        row(inv, 1, "MEMORY", Material.AMETHYST_SHARD, List.of("Amethyst", "Lapis", "Echo Shard"));
        row(inv, 2, "EFFECT", Material.PRISMARINE_SHARD, List.of("Blaze Powder", "Copper", "Prismarine", "Sculk"));
        row(inv, 3, "ANCHOR", Material.LODESTONE, List.of("Lodestone", "Waystone", "Bone", "Name Tag"));
        row(inv, 4, "INSTR", Material.PAPER, List.of("Paper", "Book", "Spell Page", "Map"));
        inv.setItem(49, menuItems.action(Material.ARROW, "Anchor Board", List.of(), "anchor_board", ""));
        inv.setItem(53, menuItems.closeButton());
        return inv;
    }

    private void row(Inventory inv, int row, String heading, Material material, List<String> items) {
        int start = row * 9;
        inv.setItem(start, menuItems.action(material,
                Component.text(heading, NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false),
                List.of(), "noop", ""));
        for (int i = 0; i < items.size() && i < 8; i++) {
            inv.setItem(start + i + 1, menuItems.placeholder(items.get(i), material));
        }
    }
}
