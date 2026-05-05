package com.arcanecodex.gui;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.commands.CodexCommand;
import com.arcanecodex.enchanting.EnchantmentData;
import com.arcanecodex.ui.MenuFactory;
import com.arcanecodex.ui.MenuItems;
import com.arcanecodex.ui.MenuType;
import com.arcanecodex.ui.SlotLayout;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Chest GUI for selecting an enchantment to apply at the smithing table.
 */
public class SmithingEnchantGUI {

    private final ArcaneCodex plugin;
    private final MenuFactory menuFactory;
    private final MenuItems menuItems;

    private static final Component TITLE = Component.text("Select Enchantment", NamedTextColor.DARK_PURPLE);

    public SmithingEnchantGUI(ArcaneCodex plugin, MenuFactory menuFactory, MenuItems menuItems) {
        this.plugin = plugin;
        this.menuFactory = menuFactory;
        this.menuItems = menuItems;
    }

    /**
     * Build the enchantment selection inventory.
     */
    public Inventory buildEnchantInventory(Player player, List<EnchantmentData> available,
                                            ItemStack targetItem, String essenceType, Material catalystMat) {
        Inventory inv = menuFactory.create(MenuType.SMITHING_ENCHANT, essenceType, 27, TITLE);

        // Row 1: Target item info
        ItemStack display = targetItem.clone();
        var displayMeta = display.getItemMeta();
        if (displayMeta != null) {
            List<Component> lore = displayMeta.hasLore() ? new ArrayList<>(displayMeta.lore()) : new ArrayList<>();
            lore.add(Component.empty());
            lore.add(Component.text("Select an enchantment below", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Essence: " + capitalize(essenceType), NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Tier Gem: " + formatMaterial(catalystMat), NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false));
            displayMeta.lore(lore);
            display.setItemMeta(displayMeta);
        }
        menuItems.stamp(display, "noop", "");
        inv.setItem(SlotLayout.DISPLAY_ITEM, display);

        // Row 2: Enchantment options
        var codex = plugin.getCodexManager().getCodex(player);
        int catalystMaxLevel = getCatalystMaxLevel(catalystMat);

        for (int i = 0; i < Math.min(available.size(), SlotLayout.OPTION_SLOTS.length); i++) {
            EnchantmentData data = available.get(i);
            int level = Math.min(codex.getKnownLevel(data.key()), catalystMaxLevel);
            int essenceCost = level * plugin.getConfigManager().getEssencePerLevel();

            ItemStack icon = menuItems.action(Material.ENCHANTED_BOOK,
                    Component.text(data.displayName() + " " + CodexCommand.toRoman(level),
                            NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false),
                    List.of(
                            "Essence cost: " + essenceCost + "x " + capitalize(essenceType),
                            "Applies to: " + data.applicableItems(),
                            "",
                            "Click to apply"
                    ),
                    "apply", data.key());

            inv.setItem(SlotLayout.OPTION_SLOTS[i], icon);
        }

        // Row 3: Cancel
        inv.setItem(SlotLayout.CANCEL, menuItems.cancelButton());

        return inv;
    }

    // ─── Utilities ───

    private int getCatalystMaxLevel(Material material) {
        return switch (material) {
            case LAPIS_LAZULI     -> plugin.getConfigManager().getCatalystMaxLevel("lapis");
            case LAPIS_BLOCK      -> plugin.getConfigManager().getCatalystMaxLevel("lapis_block");
            case AMETHYST_BLOCK   -> plugin.getConfigManager().getCatalystMaxLevel("amethyst_block");
            case EMERALD_BLOCK    -> plugin.getConfigManager().getCatalystMaxLevel("emerald_block");
            case DIAMOND_BLOCK    -> plugin.getConfigManager().getCatalystMaxLevel("diamond_block");
            case NETHER_STAR      -> 99;
            default               -> 1;
        };
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    private String formatMaterial(Material mat) {
        return mat.name().replace("_", " ").toLowerCase();
    }
}
