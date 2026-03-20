package com.arcanecodex.gui;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.enchanting.EnchantmentData;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the Knowledge Altar inventory GUI.
 *
 * Four modes (switchable via tabs):
 *   STUDY      — Input slot for a Template → confirm to learn
 *   EXPERIMENT — Two input slots for Essence Dust → attempt derivation
 *   ITEM_STUDY — Input slot for any enchanted item → learn one unknown enchantment
 *   BOOK_CRAFT — Browse known enchantments, select one, provide materials → craft enchanted book
 *
 * Layout (27-slot chest, 3 rows):
 *   Row 1: Mode tabs [Study | Experiment | Item Study | Book Craft] | spacers
 *   Row 2: Input slot(s) | spacers | result preview | spacer | confirm
 *   Row 3: Status message | spacers | close button
 *
 * BOOK_CRAFT list view (enchantment selection):
 *   Row 1: Mode tabs | [←] [→] (page nav, slots 7–8)
 *   Row 2: Up to 5 enchantment items (slots 9–13)
 *   Row 3: Status | close
 *
 * BOOK_CRAFT confirm view (after selecting an enchantment):
 *   Row 1: Mode tabs | [←back] (slot 8)
 *   Row 2: [Enchant display 9] | [Essence slot 10] | [Catalyst slot 12] | [Result preview 14] | [Confirm 16]
 *   Row 3: Cost info (22) | close (26)
 *
 * All GUI-controlled items (non-input slots) are marked with PDC key "gui_item = true".
 * This allows the listener to distinguish GUI chrome from real player items in input slots.
 */
public class KnowledgeAltarGUI {

    private final ArcaneCodex plugin;

    public enum Mode { STUDY, EXPERIMENT, ITEM_STUDY, BOOK_CRAFT }

    private static final Component TITLE = Component.text("Knowledge Altar", NamedTextColor.DARK_AQUA);

    // Shared fixed slot assignments
    private static final int SLOT_TAB_STUDY      = 0;
    private static final int SLOT_TAB_EXPERIMENT = 1;
    private static final int SLOT_TAB_ITEM_STUDY = 2;
    private static final int SLOT_TAB_BOOK_CRAFT = 3;
    private static final int SLOT_INPUT_1        = 10;
    private static final int SLOT_INPUT_2        = 12;
    private static final int SLOT_RESULT_PREVIEW = 14;
    private static final int SLOT_CONFIRM        = 16;
    private static final int SLOT_STATUS         = 22;
    private static final int SLOT_CLOSE          = 26;

    // Book craft list view
    private static final int SLOT_PAGE_PREV       = 7;
    private static final int SLOT_PAGE_NEXT       = 8;
    private static final int[] SLOTS_ENCHANT_LIST = {9, 10, 11, 12, 13};

    // Book craft confirm view
    private static final int SLOT_BACK            = 8;

    /** Max enchantments shown per page in book craft list view */
    public static final int BOOK_CRAFT_PAGE_SIZE = SLOTS_ENCHANT_LIST.length;

    public KnowledgeAltarGUI(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    // ─── Build methods ───

    /**
     * Build the Knowledge Altar inventory for the given mode (non-book-craft modes).
     */
    public Inventory buildStudyInventory(Player player, Mode mode) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);

        buildTabs(inv, mode);

        switch (mode) {
            case STUDY -> {
                inv.setItem(SLOT_INPUT_1, emptyInputSlot());
                inv.setItem(SLOT_RESULT_PREVIEW, guiPlaceholder("Result", Material.GRAY_STAINED_GLASS_PANE));
                inv.setItem(SLOT_STATUS, status("Place an Enchantment Template to study it."));
            }
            case EXPERIMENT -> {
                inv.setItem(SLOT_INPUT_1, emptyInputSlot());
                inv.setItem(SLOT_INPUT_2, emptyInputSlot());
                double baseChance = plugin.getConfigManager().getExperimentationBaseChance();
                inv.setItem(SLOT_RESULT_PREVIEW, guiPlaceholder("Result", Material.GRAY_STAINED_GLASS_PANE));
                inv.setItem(SLOT_STATUS, status("Base success: " + (int)(baseChance * 100) + "%. Nearby enchanted books boost it."));
            }
            case ITEM_STUDY -> {
                inv.setItem(SLOT_INPUT_1, emptyInputSlot());
                inv.setItem(SLOT_RESULT_PREVIEW, guiPlaceholder("Result", Material.GRAY_STAINED_GLASS_PANE));
                inv.setItem(SLOT_STATUS, status("Place any enchanted item. The item will be consumed."));
            }
            case BOOK_CRAFT -> {
                buildBookCraftList(inv, player, 0);
                return inv;
            }
        }

        inv.setItem(SLOT_CONFIRM, disabledButton("Confirm"));
        inv.setItem(SLOT_CLOSE, closeButton());
        return inv;
    }

    /**
     * Build the book craft list view at the given page.
     */
    public Inventory buildBookCraftList(Player player, int page) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        buildBookCraftList(inv, player, page);
        return inv;
    }

    private void buildBookCraftList(Inventory inv, Player player, int page) {
        buildTabs(inv, Mode.BOOK_CRAFT);

        var codex = plugin.getCodexManager().getCodex(player);
        var registry = plugin.getEnchantmentRegistry();

        List<EnchantmentData> known = registry.getAllEnchantments().stream()
                .filter(e -> codex.knows(e.key()))
                .sorted((a, b) -> a.displayName().compareToIgnoreCase(b.displayName()))
                .toList();

        int totalPages = Math.max(1, (int) Math.ceil((double) known.size() / BOOK_CRAFT_PAGE_SIZE));
        int clampedPage = Math.max(0, Math.min(page, totalPages - 1));
        int start = clampedPage * BOOK_CRAFT_PAGE_SIZE;

        for (int i = 0; i < BOOK_CRAFT_PAGE_SIZE; i++) {
            int idx = start + i;
            if (idx < known.size()) {
                inv.setItem(SLOTS_ENCHANT_LIST[i], buildEnchantmentListItem(known.get(idx), codex.getKnownLevel(known.get(idx).key())));
            } else {
                inv.setItem(SLOTS_ENCHANT_LIST[i], guiPlaceholder("—", Material.GRAY_STAINED_GLASS_PANE));
            }
        }

        if (clampedPage > 0) {
            inv.setItem(SLOT_PAGE_PREV, pageButton("← Previous", NamedTextColor.YELLOW));
        }
        if (clampedPage < totalPages - 1) {
            inv.setItem(SLOT_PAGE_NEXT, pageButton("Next →", NamedTextColor.YELLOW));
        }

        inv.setItem(SLOT_STATUS, status("Page " + (clampedPage + 1) + "/" + totalPages + " — Click an enchantment to craft a book."));
        inv.setItem(SLOT_CLOSE, closeButton());
    }

    /**
     * Build the book craft confirm view for a specific enchantment.
     */
    public Inventory buildBookCraftConfirm(Player player, String enchantKey, int enchantLevel) {
        Inventory inv = Bukkit.createInventory(null, 27, TITLE);
        buildTabs(inv, Mode.BOOK_CRAFT);

        var data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
        String name = data != null ? data.displayName() : enchantKey;

        // Display the selected enchantment (read-only, marked as GUI item)
        ItemStack enchantDisplay = buildEnchantmentListItem(data, enchantLevel);
        inv.setItem(9, enchantDisplay);

        // Input slots — plain glass pane so player knows to fill them
        inv.setItem(SLOT_INPUT_1, emptyInputSlot());
        if (plugin.getConfigManager().isRitualBookCraftRequiresCatalyst()) {
            inv.setItem(SLOT_INPUT_2, emptyInputSlot());
        }

        // Result preview
        ItemStack bookPreview = new ItemStack(Material.ENCHANTED_BOOK);
        var bookMeta = bookPreview.getItemMeta();
        bookMeta.displayName(Component.text("Enchanted Book: " + name, NamedTextColor.AQUA)
                .decoration(TextDecoration.ITALIC, false));
        markAsGuiItem(bookMeta);
        bookPreview.setItemMeta(bookMeta);
        inv.setItem(SLOT_RESULT_PREVIEW, bookPreview);

        inv.setItem(SLOT_CONFIRM, disabledButton("Confirm"));

        // Back button
        ItemStack back = new ItemStack(Material.ARROW);
        var backMeta = back.getItemMeta();
        backMeta.displayName(Component.text("← Back to list", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        markAsGuiItem(backMeta);
        back.setItemMeta(backMeta);
        inv.setItem(SLOT_BACK, back);

        // Cost info
        int essenceNeeded = plugin.getConfigManager().getRitualBookCraftEssencePerLevel() * enchantLevel;
        String cost = plugin.getSacrificeManager().getCostDescription(enchantLevel);
        inv.setItem(SLOT_STATUS, status("Cost: " + essenceNeeded + "x essence, 1x " + catalystNameForLevel(enchantLevel) + ", " + cost));
        inv.setItem(SLOT_CLOSE, closeButton());

        return inv;
    }

    // ─── Slot accessors ───

    public static int getSlotTabStudy()      { return SLOT_TAB_STUDY; }
    public static int getSlotTabExperiment() { return SLOT_TAB_EXPERIMENT; }
    public static int getSlotTabItemStudy()  { return SLOT_TAB_ITEM_STUDY; }
    public static int getSlotTabBookCraft()  { return SLOT_TAB_BOOK_CRAFT; }
    public static int getSlotInput1()        { return SLOT_INPUT_1; }
    public static int getSlotInput2()        { return SLOT_INPUT_2; }
    public static int getSlotResultPreview() { return SLOT_RESULT_PREVIEW; }
    public static int getSlotConfirm()       { return SLOT_CONFIRM; }
    public static int getSlotClose()         { return SLOT_CLOSE; }
    public static int getSlotPagePrev()      { return SLOT_PAGE_PREV; }
    public static int getSlotPageNext()      { return SLOT_PAGE_NEXT; }
    public static int getSlotBack()          { return SLOT_BACK; }
    public static int[] getSlotsEnchantList(){ return SLOTS_ENCHANT_LIST; }

    // ─── GUI item identification ───

    /**
     * Returns true if the item is a GUI-controlled item (not a real player item).
     * Null, air, and items without the gui_item PDC marker are considered GUI items
     * only if they are null/air. Items with the marker are definitively GUI items.
     */
    public static boolean isGuiItem(NamespacedKey guiKey, ItemStack item) {
        if (item == null || item.getType().isAir()) return true;
        if (!item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(guiKey, PersistentDataType.BOOLEAN);
    }

    /**
     * Returns an empty input slot placeholder (light gray glass pane, marked as GUI item).
     */
    public ItemStack emptyInputSlot() {
        ItemStack item = new ItemStack(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
        var meta = item.getItemMeta();
        meta.displayName(Component.text(" ", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, false));
        markAsGuiItem(meta);
        item.setItemMeta(meta);
        return item;
    }

    // ─── Helpers ───

    private void buildTabs(Inventory inv, Mode current) {
        inv.setItem(SLOT_TAB_STUDY,      tab("Study Template", Material.WARD_ARMOR_TRIM_SMITHING_TEMPLATE, current == Mode.STUDY));
        inv.setItem(SLOT_TAB_EXPERIMENT, tab("Experiment",     Material.BREWING_STAND,                    current == Mode.EXPERIMENT));
        inv.setItem(SLOT_TAB_ITEM_STUDY, tab("Study Item",     Material.ENCHANTED_BOOK,                   current == Mode.ITEM_STUDY));
        inv.setItem(SLOT_TAB_BOOK_CRAFT, tab("Craft Book",     Material.WRITABLE_BOOK,                    current == Mode.BOOK_CRAFT));
    }

    private ItemStack buildEnchantmentListItem(EnchantmentData data, int level) {
        if (data == null) return guiPlaceholder("Unknown", Material.BARRIER);

        ItemStack item = new ItemStack(Material.ENCHANTED_BOOK);
        var meta = item.getItemMeta();
        meta.displayName(Component.text(data.displayName() + " " + com.arcanecodex.commands.CodexCommand.toRoman(level),
                NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("School: " + capitalize(data.essenceType()), NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Click to craft a book", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, true));
        meta.lore(lore);

        // Store key + level in PDC for click handling
        meta.getPersistentDataContainer().set(plugin.key("craft_enchant_key"),   PersistentDataType.STRING,  data.key());
        meta.getPersistentDataContainer().set(plugin.key("craft_enchant_level"), PersistentDataType.INTEGER, level);
        markAsGuiItem(meta);

        item.setItemMeta(meta);
        return item;
    }

    private ItemStack tab(String name, Material mat, boolean active) {
        ItemStack item = new ItemStack(mat);
        var meta = item.getItemMeta();
        meta.displayName(Component.text(name, active ? NamedTextColor.GREEN : NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        if (active) meta.setEnchantmentGlintOverride(true);
        markAsGuiItem(meta);
        item.setItemMeta(meta);
        return item;
    }

    /** A non-interactive placeholder slot (chrome, never an input). */
    private ItemStack guiPlaceholder(String name, Material mat) {
        ItemStack item = new ItemStack(mat);
        var meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, false));
        markAsGuiItem(meta);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack disabledButton(String name) {
        ItemStack item = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        var meta = item.getItemMeta();
        meta.displayName(Component.text(name, NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        meta.lore(List.of(Component.text("Place required items first", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)));
        markAsGuiItem(meta);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack status(String message) {
        ItemStack item = new ItemStack(Material.PAPER);
        var meta = item.getItemMeta();
        meta.displayName(Component.text(message, NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false));
        markAsGuiItem(meta);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack closeButton() {
        ItemStack item = new ItemStack(Material.BARRIER);
        var meta = item.getItemMeta();
        meta.displayName(Component.text("Close", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        markAsGuiItem(meta);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack pageButton(String label, NamedTextColor color) {
        ItemStack item = new ItemStack(Material.ARROW);
        var meta = item.getItemMeta();
        meta.displayName(Component.text(label, color).decoration(TextDecoration.ITALIC, false));
        markAsGuiItem(meta);
        item.setItemMeta(meta);
        return item;
    }

    /** Adds the gui_item PDC marker to an already-modified meta object. */
    private void markAsGuiItem(org.bukkit.inventory.meta.ItemMeta meta) {
        meta.getPersistentDataContainer().set(plugin.key("gui_item"), PersistentDataType.BOOLEAN, true);
    }

    private String catalystNameForLevel(int level) {
        return switch (level) {
            case 1  -> "Lapis Lazuli";
            case 2  -> "Lapis Block";
            case 3  -> "Amethyst Block";
            case 4  -> "Emerald Block";
            default -> "Diamond Block";
        };
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
