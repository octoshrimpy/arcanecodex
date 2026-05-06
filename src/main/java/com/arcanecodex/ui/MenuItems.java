package com.arcanecodex.ui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class MenuItems {

    private final NamespacedKey actionKey;
    private final NamespacedKey idKey;

    public MenuItems(JavaPlugin plugin) {
        this.actionKey = new NamespacedKey(plugin, "menu_action");
        this.idKey = new NamespacedKey(plugin, "menu_id");
    }

    // ─── Action item creation ───

    public ItemStack action(Material material, String name, List<String> lore, String action, String id) {
        return action(material, 1, name, lore, action, id);
    }

    public ItemStack action(Material material, Component name, List<String> lore, String action, String id) {
        ItemStack itemStack = new ItemStack(material);
        itemStack.setItemMeta(decorate(itemStack.getItemMeta(), name, lore, action, id));
        return itemStack;
    }

    public ItemStack action(Material material, int amount, String name, List<String> lore, String action, String id) {
        ItemStack itemStack = new ItemStack(material, Math.max(1, Math.min(64, amount)));
        itemStack.setItemMeta(decorate(itemStack.getItemMeta(), name, lore, action, id));
        return itemStack;
    }

    /**
     * Stamp action + id PDC tags onto an existing ItemStack's meta (mutates in place).
     */
    public void stamp(ItemStack itemStack, String action, String id) {
        if (itemStack == null || !itemStack.hasItemMeta()) return;
        ItemMeta meta = itemStack.getItemMeta();
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id == null ? "" : id);
        itemStack.setItemMeta(meta);
    }

    // ─── Action extraction ───

    public String action(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) return null;
        return itemStack.getItemMeta().getPersistentDataContainer().get(actionKey, PersistentDataType.STRING);
    }

    public String id(ItemStack itemStack) {
        if (itemStack == null || !itemStack.hasItemMeta()) return null;
        return itemStack.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
    }

    /**
     * Returns true if the item is a GUI-controlled item (has a menu_action tag).
     * Null and air items are also considered GUI items (empty slots).
     */
    public boolean isGuiItem(ItemStack item) {
        if (item == null || item.getType().isAir()) return true;
        return action(item) != null;
    }

    // ─── Common item builders ───

    public ItemStack emptyInputSlot() {
        return action(Material.LIGHT_GRAY_STAINED_GLASS_PANE,
                Component.text(" ", NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false),
                List.of(), "input_placeholder", "");
    }

    public ItemStack closeButton() {
        return action(Material.BARRIER, "Close", List.of(), "close", "");
    }

    public ItemStack cancelButton() {
        return action(Material.BARRIER, "Cancel", List.of(), "cancel", "");
    }

    public ItemStack enabledConfirm() {
        return action(Material.LIME_STAINED_GLASS_PANE,
                Component.text("Confirm", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false),
                List.of("Click to confirm"), "confirm", "");
    }

    public ItemStack disabledConfirm() {
        return action(Material.RED_STAINED_GLASS_PANE,
                Component.text("Confirm", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false),
                List.of("Place required items first"), "noop", "");
    }

    public ItemStack statusItem(String message) {
        return action(Material.PAPER,
                Component.text("Status", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false),
                wrapLore(message, 34), "noop", "");
    }

    public ItemStack pageButton(String label, boolean forward) {
        return action(Material.ARROW, label, List.of(), forward ? "page_next" : "page_prev", "");
    }

    public ItemStack placeholder(String name, Material material) {
        return action(material,
                Component.text(name, NamedTextColor.DARK_GRAY).decoration(TextDecoration.ITALIC, false),
                List.of(), "noop", "");
    }

    // ─── Internal decoration ───

    private ItemMeta decorate(ItemMeta meta, String name, List<String> lore, String action, String id) {
        return decorate(meta, Component.text(name, NamedTextColor.GOLD), lore, action, id);
    }

    private ItemMeta decorate(ItemMeta meta, Component name, List<String> lore, String action, String id) {
        meta.displayName(name.decoration(TextDecoration.ITALIC, false));
        if (lore != null && !lore.isEmpty()) {
            meta.lore(lore.stream().map(line -> Component.text(line, NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false)).toList());
        }
        meta.getPersistentDataContainer().set(actionKey, PersistentDataType.STRING, action);
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id == null ? "" : id);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        return meta;
    }

    private List<String> wrapLore(String text, int maxLineLength) {
        if (text == null || text.isBlank()) return List.of();
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split("\\s+")) {
            if (line.isEmpty()) {
                line.append(word);
                continue;
            }
            if (line.length() + 1 + word.length() > maxLineLength) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line.append(' ').append(word);
            }
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }
}
