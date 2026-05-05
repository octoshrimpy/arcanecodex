package com.arcanecodex.gui;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.enchanting.EnchantmentData;
import com.arcanecodex.ui.MenuFactory;
import com.arcanecodex.ui.MenuItems;
import com.arcanecodex.ui.MenuType;
import com.arcanecodex.ui.SlotLayout;
import com.arcanecodex.ui.UiSession;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the Knowledge Altar inventory GUI.
 *
 * Four modes (switchable via tabs):
 *   STUDY      — Input slot for a Template -> confirm to learn
 *   EXPERIMENT — Two input slots for Essence Dust -> attempt derivation
 *   ITEM_STUDY — Input slot for any enchanted item -> learn one unknown enchantment
 *   BOOK_CRAFT — Browse known enchantments, select one, provide materials -> craft enchanted book
 */
public class KnowledgeAltarGUI {

    private final ArcaneCodex plugin;
    private final MenuFactory menuFactory;
    private final MenuItems menuItems;

    public static final String MODE_STUDY      = "study";
    public static final String MODE_EXPERIMENT = "experiment";
    public static final String MODE_ITEM_STUDY = "item_study";
    public static final String MODE_BOOK_CRAFT = "book_craft";

    private static final Component TITLE = Component.text("Knowledge Altar", NamedTextColor.DARK_AQUA);

    public KnowledgeAltarGUI(ArcaneCodex plugin, MenuFactory menuFactory, MenuItems menuItems) {
        this.plugin = plugin;
        this.menuFactory = menuFactory;
        this.menuItems = menuItems;
    }

    // ─── Build methods ───

    /**
     * Build the Knowledge Altar inventory for the given mode (non-book-craft modes).
     */
    public Inventory buildStudyInventory(Player player, String mode) {
        Inventory inv = menuFactory.create(MenuType.KNOWLEDGE_ALTAR, mode, 27, TITLE);

        buildTabs(inv, mode);

        switch (mode) {
            case MODE_STUDY -> inv.setItem(SlotLayout.ALTAR_INPUT_1, menuItems.emptyInputSlot());
            case MODE_EXPERIMENT -> {
                inv.setItem(SlotLayout.ALTAR_INPUT_1, menuItems.emptyInputSlot());
                inv.setItem(SlotLayout.ALTAR_INPUT_2, menuItems.emptyInputSlot());
            }
            case MODE_ITEM_STUDY -> inv.setItem(SlotLayout.ALTAR_INPUT_1, menuItems.emptyInputSlot());
            case MODE_BOOK_CRAFT -> {
                buildBookCraftList(inv, player, 0);
                return inv;
            }
        }

        // Create a temporary session for dynamic slot refresh
        UiSession tempSession = new UiSession();
        tempSession.setAltarMode(mode);
        refreshDynamicSlots(inv, player, tempSession);
        inv.setItem(SlotLayout.ALTAR_CLOSE, menuItems.closeButton());
        return inv;
    }

    /**
     * Build the book craft list view at the given page.
     */
    public Inventory buildBookCraftList(Player player, int page) {
        Inventory inv = menuFactory.create(MenuType.KNOWLEDGE_ALTAR, MODE_BOOK_CRAFT, 27, TITLE);
        buildBookCraftList(inv, player, page);
        return inv;
    }

    private void buildBookCraftList(Inventory inv, Player player, int page) {
        buildTabs(inv, MODE_BOOK_CRAFT);

        var codex = plugin.getCodexManager().getCodex(player);
        var registry = plugin.getEnchantmentRegistry();

        List<EnchantmentData> known = registry.getAllEnchantments().stream()
                .filter(e -> codex.knows(e.key()))
                .sorted((a, b) -> a.displayName().compareToIgnoreCase(b.displayName()))
                .toList();

        int totalPages = Math.max(1, (int) Math.ceil((double) known.size() / SlotLayout.ALTAR_ENCHANT_PAGE_SIZE));
        int clampedPage = Math.max(0, Math.min(page, totalPages - 1));
        int start = clampedPage * SlotLayout.ALTAR_ENCHANT_PAGE_SIZE;

        for (int i = 0; i < SlotLayout.ALTAR_ENCHANT_PAGE_SIZE; i++) {
            int idx = start + i;
            if (idx < known.size()) {
                inv.setItem(SlotLayout.ALTAR_ENCHANT_LIST[i],
                        buildEnchantmentListItem(known.get(idx), codex.getKnownLevel(known.get(idx).key())));
            } else {
                inv.setItem(SlotLayout.ALTAR_ENCHANT_LIST[i], menuItems.placeholder("\u2014", Material.GRAY_STAINED_GLASS_PANE));
            }
        }

        if (clampedPage > 0) {
            inv.setItem(SlotLayout.ALTAR_PAGE_PREV, menuItems.pageButton("\u2190 Previous", false));
        }
        if (clampedPage < totalPages - 1) {
            inv.setItem(SlotLayout.ALTAR_PAGE_NEXT, menuItems.pageButton("Next \u2192", true));
        }

        inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem(
                "Page " + (clampedPage + 1) + "/" + totalPages + " \u2014 Click an enchantment to craft a book."));
        inv.setItem(SlotLayout.ALTAR_CLOSE, menuItems.closeButton());
    }

    /**
     * Build the book craft confirm view for a specific enchantment.
     */
    public Inventory buildBookCraftConfirm(Player player, String enchantKey, int enchantLevel) {
        Inventory inv = menuFactory.create(MenuType.KNOWLEDGE_ALTAR, MODE_BOOK_CRAFT, 27, TITLE);
        buildTabs(inv, MODE_BOOK_CRAFT);

        var data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
        String name = data != null ? data.displayName() : enchantKey;

        // Display the selected enchantment (read-only)
        ItemStack enchantDisplay = buildEnchantmentListItem(data, enchantLevel);
        inv.setItem(9, enchantDisplay);

        // Input slots
        inv.setItem(SlotLayout.ALTAR_INPUT_1, menuItems.emptyInputSlot());
        if (plugin.getConfigManager().isRitualBookCraftRequiresCatalyst()) {
            inv.setItem(SlotLayout.ALTAR_INPUT_2, menuItems.emptyInputSlot());
        }

        // Result preview
        ItemStack bookPreview = new ItemStack(Material.ENCHANTED_BOOK);
        var bookMeta = bookPreview.getItemMeta();
        bookMeta.displayName(Component.text("Enchanted Book: " + name, NamedTextColor.AQUA)
                .decoration(TextDecoration.ITALIC, false));
        bookPreview.setItemMeta(bookMeta);
        menuItems.stamp(bookPreview, "noop", "");
        inv.setItem(SlotLayout.ALTAR_RESULT_PREVIEW, bookPreview);

        // Dynamic slots
        UiSession tempSession = new UiSession();
        tempSession.setAltarMode(MODE_BOOK_CRAFT);
        tempSession.setBookCraftEnchantKey(enchantKey);
        tempSession.setBookCraftEnchantLevel(enchantLevel);
        refreshDynamicSlots(inv, player, tempSession);

        // Back button
        inv.setItem(SlotLayout.ALTAR_BACK, menuItems.action(Material.ARROW,
                Component.text("\u2190 Back to list", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                List.of(), "back_to_list", ""));

        // Cost info
        int essenceNeeded = plugin.getConfigManager().getRitualBookCraftEssencePerLevel() * enchantLevel;
        String cost = plugin.getSacrificeManager().getCostDescription(enchantLevel);
        inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem(
                "Cost: " + essenceNeeded + "x essence, 1x " + tierGemNameForLevel(enchantLevel) + ", " + cost));
        inv.setItem(SlotLayout.ALTAR_CLOSE, menuItems.closeButton());

        return inv;
    }

    // ─── Dynamic state refresh ───

    /**
     * Refreshes the confirm button, result preview, and status slots based on current input contents.
     */
    public void refreshDynamicSlots(Inventory inv, Player player, UiSession session) {
        if (MODE_BOOK_CRAFT.equals(session.altarMode()) && !session.isBookCraftConfirmView()) return;
        inv.setItem(SlotLayout.ALTAR_CONFIRM,
                isInputValid(inv, player, session) ? menuItems.enabledConfirm() : menuItems.disabledConfirm());
        buildResultPreview(inv, player, session);
        buildStatusText(inv, player, session);
    }

    private boolean isInputValid(Inventory inv, Player player, UiSession session) {
        ItemStack input1 = inv.getItem(SlotLayout.ALTAR_INPUT_1);
        ItemStack input2 = inv.getItem(SlotLayout.ALTAR_INPUT_2);
        boolean input1Real = !menuItems.isGuiItem(input1);
        boolean input2Real = !menuItems.isGuiItem(input2);

        return switch (session.altarMode()) {
            case MODE_STUDY -> input1Real && plugin.getTemplateItem().getTemplateEnchantment(input1) != null;
            case MODE_EXPERIMENT -> {
                if (!input1Real || !input2Real) yield false;
                String e1 = plugin.getEssenceDust().getEssenceType(input1);
                String e2 = plugin.getEssenceDust().getEssenceType(input2);
                if (e1 == null || e2 == null) yield false;
                if (!player.getInventory().contains(Material.EXPERIENCE_BOTTLE)) yield false;
                if (!hasSpellPage(player)) yield false;
                yield !plugin.getRecipeConfig().findDerivations(e1, e2).isEmpty();
            }
            case MODE_ITEM_STUDY -> input1Real && (
                    !input1.getEnchantments().isEmpty() ||
                    (input1.getItemMeta() instanceof EnchantmentStorageMeta esm && !esm.getStoredEnchants().isEmpty())
            );
            case MODE_BOOK_CRAFT -> {
                if (!session.isBookCraftConfirmView()) yield false;
                if (!input1Real) yield false;
                String essenceType = plugin.getEssenceDust().getEssenceType(input1);
                if (essenceType == null) yield false;
                int needed = plugin.getConfigManager().getRitualBookCraftEssencePerLevel() * session.bookCraftEnchantLevel();
                if (input1.getAmount() < needed) yield false;
                if (plugin.getConfigManager().isRitualBookCraftRequiresCatalyst()) {
                    if (!input2Real) yield false;
                    yield input2.getType() == catalystForLevel(session.bookCraftEnchantLevel());
                }
                yield true;
            }
            default -> false;
        };
    }

    private void buildResultPreview(Inventory inv, Player player, UiSession session) {
        if (MODE_BOOK_CRAFT.equals(session.altarMode())) return;

        switch (session.altarMode()) {
            case MODE_STUDY -> {
                ItemStack input1 = inv.getItem(SlotLayout.ALTAR_INPUT_1);
                boolean input1Real = !menuItems.isGuiItem(input1);
                if (input1Real) {
                    String enchantKey = plugin.getTemplateItem().getTemplateEnchantment(input1);
                    if (enchantKey != null) {
                        int level = plugin.getTemplateItem().getTemplateLevel(input1);
                        var data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
                        String name = data != null ? data.displayName() : enchantKey;
                        ItemStack preview = new ItemStack(Material.ENCHANTED_BOOK);
                        var meta = preview.getItemMeta();
                        meta.displayName(Component.text("Learn: " + name + " " +
                                com.arcanecodex.commands.CodexCommand.toRoman(level), NamedTextColor.GOLD)
                                .decoration(TextDecoration.ITALIC, false));
                        preview.setItemMeta(meta);
                        menuItems.stamp(preview, "noop", "");
                        inv.setItem(SlotLayout.ALTAR_RESULT_PREVIEW, preview);
                        return;
                    }
                }
                inv.setItem(SlotLayout.ALTAR_RESULT_PREVIEW, menuItems.placeholder("Result", Material.GRAY_STAINED_GLASS_PANE));
            }
            case MODE_EXPERIMENT -> {
                ItemStack exp1 = inv.getItem(SlotLayout.ALTAR_INPUT_1);
                ItemStack exp2 = inv.getItem(SlotLayout.ALTAR_INPUT_2);
                boolean exp1Real = !menuItems.isGuiItem(exp1);
                boolean exp2Real = !menuItems.isGuiItem(exp2);
                if (exp1Real && exp2Real) {
                    String e1 = plugin.getEssenceDust().getEssenceType(exp1);
                    String e2 = plugin.getEssenceDust().getEssenceType(exp2);
                    if (e1 != null && e2 != null) {
                        var derivations = plugin.getRecipeConfig().findDerivations(e1, e2);
                        var codex = plugin.getCodexManager().getCodex(player);
                        var knownDerivation = derivations.stream()
                                .filter(d -> codex.knows(d.outputEnchantment()))
                                .findFirst();
                        if (knownDerivation.isPresent()) {
                            var data = plugin.getEnchantmentRegistry().getEnchantment(knownDerivation.get().outputEnchantment());
                            String name = data != null ? data.displayName() : knownDerivation.get().outputEnchantment();
                            ItemStack preview = new ItemStack(Material.ENCHANTED_BOOK);
                            var meta = preview.getItemMeta();
                            meta.displayName(Component.text("Result: " + name, NamedTextColor.GOLD)
                                    .decoration(TextDecoration.ITALIC, false));
                            preview.setItemMeta(meta);
                            menuItems.stamp(preview, "noop", "");
                            inv.setItem(SlotLayout.ALTAR_RESULT_PREVIEW, preview);
                            break;
                        }
                    }
                }
                inv.setItem(SlotLayout.ALTAR_RESULT_PREVIEW,
                        menuItems.placeholder("? Unknown", Material.GRAY_STAINED_GLASS_PANE));
            }
            case MODE_ITEM_STUDY -> {
                ItemStack input1 = inv.getItem(SlotLayout.ALTAR_INPUT_1);
                boolean input1Real = !menuItems.isGuiItem(input1);
                if (input1Real && (!input1.getEnchantments().isEmpty() ||
                        (input1.getItemMeta() instanceof EnchantmentStorageMeta esm && !esm.getStoredEnchants().isEmpty()))) {
                    var codex = plugin.getCodexManager().getCodex(player);
                    boolean hasUnknown = input1.getEnchantments().entrySet().stream()
                            .anyMatch(e -> !codex.knows(e.getKey().getKey().getKey(), e.getValue()));
                    if (!hasUnknown && input1.getItemMeta() instanceof EnchantmentStorageMeta esm2) {
                        hasUnknown = esm2.getStoredEnchants().entrySet().stream()
                                .anyMatch(e -> !codex.knows(e.getKey().getKey().getKey(), e.getValue()));
                    }
                    if (hasUnknown) {
                        inv.setItem(SlotLayout.ALTAR_RESULT_PREVIEW,
                                menuItems.placeholder("Will learn 1 enchantment", Material.ENCHANTED_BOOK));
                        return;
                    }
                }
                inv.setItem(SlotLayout.ALTAR_RESULT_PREVIEW, menuItems.placeholder("Result", Material.GRAY_STAINED_GLASS_PANE));
            }
        }
    }

    private void buildStatusText(Inventory inv, Player player, UiSession session) {
        if (MODE_BOOK_CRAFT.equals(session.altarMode())) return;

        switch (session.altarMode()) {
            case MODE_STUDY -> {
                ItemStack input1 = inv.getItem(SlotLayout.ALTAR_INPUT_1);
                boolean input1Real = !menuItems.isGuiItem(input1);
                if (!input1Real) {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("Place an Enchantment Template to study it."));
                    return;
                }
                String enchantKey = plugin.getTemplateItem().getTemplateEnchantment(input1);
                if (enchantKey == null) {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("This is not an Enchantment Template."));
                    return;
                }
                int level = plugin.getTemplateItem().getTemplateLevel(input1);
                if (plugin.getCodexManager().getCodex(player).knows(enchantKey, level)) {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("You already know this enchantment."));
                } else {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem(
                            "Ready. Cost: " + plugin.getSacrificeManager().getCostDescription(level)));
                }
            }
            case MODE_EXPERIMENT -> {
                ItemStack input1 = inv.getItem(SlotLayout.ALTAR_INPUT_1);
                ItemStack input2 = inv.getItem(SlotLayout.ALTAR_INPUT_2);
                boolean input1Real = !menuItems.isGuiItem(input1);
                boolean input2Real = !menuItems.isGuiItem(input2);
                if (!input1Real || !input2Real) {
                    double baseChance = plugin.getConfigManager().getExperimentationBaseChance();
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem(
                            "Use 2 Essence Dust, plus XP Bottle and Spell Page in inventory. Base: " + (int)(baseChance * 100) + "%"));
                    return;
                }
                String e1 = plugin.getEssenceDust().getEssenceType(input1);
                String e2 = plugin.getEssenceDust().getEssenceType(input2);
                if (e1 == null || e2 == null) {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("Both slots must contain Essence Dust."));
                    return;
                }
                var derivations = plugin.getRecipeConfig().findDerivations(e1, e2);
                if (derivations.isEmpty()) {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("No derivation for this combination."));
                    return;
                }
                if (!player.getInventory().contains(Material.EXPERIENCE_BOTTLE)) {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("Missing Fuel: XP Bottle."));
                    return;
                }
                if (!hasSpellPage(player)) {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("Missing Instruction: Spell Page."));
                    return;
                }
                int maxLevel = derivations.stream().mapToInt(d -> d.maxLevel()).max().orElse(1);
                inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem(
                        "Ready. Cost: " + plugin.getSacrificeManager().getCostDescription(maxLevel)));
            }
            case MODE_ITEM_STUDY -> {
                ItemStack input1 = inv.getItem(SlotLayout.ALTAR_INPUT_1);
                boolean input1Real = !menuItems.isGuiItem(input1);
                if (!input1Real) {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("Place any enchanted item. It will be consumed."));
                    return;
                }
                boolean hasEnchants = !input1.getEnchantments().isEmpty() ||
                        (input1.getItemMeta() instanceof EnchantmentStorageMeta esm && !esm.getStoredEnchants().isEmpty());
                if (!hasEnchants) {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("This item has no enchantments."));
                    return;
                }
                var codex = plugin.getCodexManager().getCodex(player);
                var unknown = input1.getEnchantments().entrySet().stream()
                        .filter(e -> !codex.knows(e.getKey().getKey().getKey(), e.getValue()))
                        .toList();
                if (unknown.isEmpty() && input1.getItemMeta() instanceof EnchantmentStorageMeta esm) {
                    var unknownFromBook = esm.getStoredEnchants().entrySet().stream()
                            .filter(e -> !codex.knows(e.getKey().getKey().getKey(), e.getValue()))
                            .toList();
                    if (unknownFromBook.isEmpty()) {
                        inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("Nothing new to learn from this item."));
                        return;
                    }
                    int level = unknownFromBook.get(0).getValue();
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem(
                            "Ready. Cost: " + plugin.getSacrificeManager().getCostDescription(level)));
                    return;
                }
                if (unknown.isEmpty()) {
                    inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem("Nothing new to learn from this item."));
                    return;
                }
                int level = unknown.get(0).getValue();
                inv.setItem(SlotLayout.ALTAR_STATUS, menuItems.statusItem(
                        "Ready. Cost: " + plugin.getSacrificeManager().getCostDescription(level)));
            }
        }
    }

    // ─── Helpers ───

    private void buildTabs(Inventory inv, String current) {
        inv.setItem(SlotLayout.ALTAR_TAB_STUDY, tab("Study Template", Material.WARD_ARMOR_TRIM_SMITHING_TEMPLATE,
                MODE_STUDY.equals(current), "tab_study"));
        inv.setItem(SlotLayout.ALTAR_TAB_EXPERIMENT, tab("Experiment", Material.BREWING_STAND,
                MODE_EXPERIMENT.equals(current), "tab_experiment"));
        inv.setItem(SlotLayout.ALTAR_TAB_ITEM_STUDY, tab("Study Item", Material.ENCHANTED_BOOK,
                MODE_ITEM_STUDY.equals(current), "tab_item_study"));
        inv.setItem(SlotLayout.ALTAR_TAB_BOOK_CRAFT, tab("Craft Book", Material.WRITABLE_BOOK,
                MODE_BOOK_CRAFT.equals(current), "tab_book_craft"));
    }

    private ItemStack buildEnchantmentListItem(EnchantmentData data, int level) {
        if (data == null) return menuItems.placeholder("Unknown", Material.BARRIER);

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
        meta.getPersistentDataContainer().set(plugin.key("craft_enchant_key"), PersistentDataType.STRING, data.key());
        meta.getPersistentDataContainer().set(plugin.key("craft_enchant_level"), PersistentDataType.INTEGER, level);
        item.setItemMeta(meta);
        menuItems.stamp(item, "select_enchant", data.key() + ":" + level);

        return item;
    }

    private ItemStack tab(String name, Material mat, boolean active, String action) {
        ItemStack item = new ItemStack(mat);
        var meta = item.getItemMeta();
        meta.displayName(Component.text(name, active ? NamedTextColor.GREEN : NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        if (active) meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
        menuItems.stamp(item, action, "");
        return item;
    }

    private Material catalystForLevel(int level) {
        return switch (level) {
            case 1  -> Material.LAPIS_LAZULI;
            case 2  -> Material.LAPIS_BLOCK;
            case 3  -> Material.AMETHYST_BLOCK;
            case 4  -> Material.EMERALD_BLOCK;
            default -> Material.DIAMOND_BLOCK;
        };
    }

    private String tierGemNameForLevel(int level) {
        return switch (level) {
            case 1  -> "Lapis Tier Gem";
            case 2  -> "Lapis Tier Gem Block";
            case 3  -> "Amethyst Tier Gem";
            case 4  -> "Emerald Tier Gem";
            default -> "Diamond Tier Gem";
        };
    }

    private boolean hasSpellPage(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (plugin.getArcaneItems().is(item, com.arcanecodex.items.ArcaneItems.SPELL_PAGE)) return true;
        }
        return false;
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
