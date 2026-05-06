package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.codex.PlayerCodex;
import com.arcanecodex.config.RecipeConfig;
import com.arcanecodex.gui.KnowledgeAltarGUI;
import com.arcanecodex.ui.ArcaneMenuHolder;
import com.arcanecodex.ui.MenuItems;
import com.arcanecodex.ui.MenuType;
import com.arcanecodex.ui.SlotLayout;
import com.arcanecodex.ui.UiSession;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.ChiseledBookshelf;
import org.bukkit.block.Lectern;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Handles all Knowledge Altar interactions and Codex item right-click.
 */
public class KnowledgeAltarListener implements Listener {

    private final ArcaneCodex plugin;
    private final Map<UUID, List<ItemStack>> pendingReturnQueue = new HashMap<>();

    public KnowledgeAltarListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    private void queueReturn(Player player, ItemStack item) {
        pendingReturnQueue.computeIfAbsent(player.getUniqueId(), k -> new ArrayList<>()).add(item.clone());
    }

    private void drainReturnQueue(Player player) {
        List<ItemStack> pending = pendingReturnQueue.get(player.getUniqueId());
        if (pending == null || pending.isEmpty()) return;
        pending.removeIf(item -> player.getInventory().addItem(item.clone()).isEmpty());
        if (pending.isEmpty()) {
            pendingReturnQueue.remove(player.getUniqueId());
        } else {
            player.sendActionBar(Component.text(
                    "Inventory full — " + pending.size() + " item(s) held at altar", NamedTextColor.RED));
        }
    }

    private MenuItems menuItems() {
        return plugin.getGuiManager().getMenuItems();
    }

    // ─── Right-click: Knowledge Altar (lectern + codex) + Codex item in hand ───

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();

        // Lectern with a Codex on it
        if (clicked != null && clicked.getType() == Material.LECTERN) {
            BlockState state = clicked.getState();
            if (!(state instanceof Lectern lectern)) return;

            ItemStack bookOnLectern = lectern.getInventory().getItem(0);
            if (isCodex(bookOnLectern)) {
                if (player.isSneaking()) {
                    plugin.getGuiManager().updateCodexItem(player, bookOnLectern);
                    lectern.getInventory().setItem(0, bookOnLectern);
                } else {
                    event.setCancelled(true);
                    if (!player.hasPermission("arcanecodex.use")) {
                        player.sendActionBar(Component.text("You don't have permission to use the Knowledge Altar.", NamedTextColor.RED));
                        return;
                    }
                    drainReturnQueue(player);
                    plugin.getAdvancementManager().grant(player, "open_the_altar");
                    plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.MODE_STUDY, clicked);
                }
                return;
            }
            return;
        }

        // Codex item right-click in hand
        ItemStack held = player.getInventory().getItemInMainHand();
        if (isCodex(held)) {
            event.setCancelled(true);
            plugin.getGuiManager().openCodex(player);
        }
    }

    // ─── Inventory close: return items ───

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof ArcaneMenuHolder holder)) return;
        if (holder.menuType() != MenuType.KNOWLEDGE_ALTAR) return;

        // Return any real items left in input slots
        returnInputSlotItems(player, event.getInventory());

        UiSession session = plugin.getGuiManager().getSessionStore().session(player.getUniqueId());
        boolean isTransition = session.consumeSuppressClose();
        if (!isTransition) {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) {
                    plugin.getGuiManager().getSessionStore().clear(player.getUniqueId());
                    return;
                }
                var topInv = player.getOpenInventory().getTopInventory();
                if (topInv.getType() == InventoryType.CRAFTING) {
                    plugin.getGuiManager().getSessionStore().clear(player.getUniqueId());
                }
            });
        }
    }

    // ─── Inventory clicks ───

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof ArcaneMenuHolder holder)) return;
        if (holder.menuType() != MenuType.KNOWLEDGE_ALTAR) return;

        UiSession session = plugin.getGuiManager().getSessionStore().session(player.getUniqueId());
        int slot = event.getRawSlot();
        int topSize = event.getView().getTopInventory().getSize();
        String mode = session.altarMode();

        // Shift-click from player inventory -> route to first available input slot
        if (event.isShiftClick() && slot >= topSize) {
            event.setCancelled(true);
            handleShiftFromPlayer(player, event, session);
            refreshGUIAfterInputChange(player, event.getView().getTopInventory(), session);
            player.updateInventory();
            return;
        }

        // Allow normal clicks in player inventory (pick up / put down items on cursor)
        if (slot >= topSize) return;

        // Cancel all clicks in the top inventory — we manage item movement manually
        event.setCancelled(true);

        // Route by action on clicked item
        String action = menuItems().action(event.getCurrentItem());
        if (action != null) {
            switch (action) {
                case "tab_study" -> {
                    if (!KnowledgeAltarGUI.MODE_STUDY.equals(mode)) {
                        plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.MODE_STUDY, blockFromSession(session));
                        return;
                    }
                }
                case "tab_experiment" -> {
                    if (!KnowledgeAltarGUI.MODE_EXPERIMENT.equals(mode)) {
                        plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.MODE_EXPERIMENT, blockFromSession(session));
                        return;
                    }
                }
                case "tab_item_study" -> {
                    if (!KnowledgeAltarGUI.MODE_ITEM_STUDY.equals(mode)) {
                        plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.MODE_ITEM_STUDY, blockFromSession(session));
                        return;
                    }
                }
                case "tab_book_craft" -> {
                    if (!KnowledgeAltarGUI.MODE_BOOK_CRAFT.equals(mode)) {
                        plugin.getGuiManager().openBookCraftList(player, 0, blockFromSession(session));
                        return;
                    }
                }
                case "close" -> {
                    player.closeInventory();
                    return;
                }
                case "confirm" -> {
                    if (KnowledgeAltarGUI.MODE_BOOK_CRAFT.equals(mode)) {
                        handleBookCraftConfirm(player, session, event);
                    } else {
                        handleStudyConfirm(player, event, session);
                    }
                    refreshGUIAfterInputChange(player, event.getView().getTopInventory(), session);
                    player.updateInventory();
                    return;
                }
                case "page_prev" -> {
                    int newPage = Math.max(0, session.bookCraftPage() - 1);
                    plugin.getGuiManager().openBookCraftList(player, newPage, blockFromSession(session));
                    return;
                }
                case "page_next" -> {
                    plugin.getGuiManager().openBookCraftList(player, session.bookCraftPage() + 1, blockFromSession(session));
                    return;
                }
                case "back_to_list" -> {
                    plugin.getGuiManager().openBookCraftList(player, session.bookCraftPage(), blockFromSession(session));
                    return;
                }
                case "select_enchant" -> {
                    String id = menuItems().id(event.getCurrentItem());
                    if (id != null && id.contains(":")) {
                        String[] parts = id.split(":", 2);
                        String key = parts[0];
                        int level = Integer.parseInt(parts[1]);
                        plugin.getGuiManager().openBookCraftConfirm(player, key, level,
                                session.altarBlock(), session.bookCraftPage());
                    }
                    return;
                }
                case "cancel", "noop", "input_placeholder" -> {
                    // input_placeholder falls through to input slot handling below
                    if (!"input_placeholder".equals(action)) return;
                }
            }
        }

        // Input slot handling
        boolean isInput1 = slot == SlotLayout.ALTAR_INPUT_1;
        boolean isInput2 = slot == SlotLayout.ALTAR_INPUT_2 &&
                (KnowledgeAltarGUI.MODE_EXPERIMENT.equals(mode) ||
                 (KnowledgeAltarGUI.MODE_BOOK_CRAFT.equals(mode) && session.isBookCraftConfirmView()));
        if (isInput1 || isInput2) {
            handleInputSlotClick(player, event, slot);
            refreshGUIAfterInputChange(player, event.getView().getTopInventory(), session);
        }

        player.updateInventory();
    }

    // ─── Inventory drag ───

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof ArcaneMenuHolder holder)) return;
        if (holder.menuType() != MenuType.KNOWLEDGE_ALTAR) return;
        event.setCancelled(true);
        player.updateInventory();
    }

    // ─── Input slot item management ───

    private void handleInputSlotClick(Player player, InventoryClickEvent event, int slot) {
        Inventory topInv = event.getView().getTopInventory();
        ItemStack cursor = event.getCursor();
        ItemStack current = topInv.getItem(slot);

        boolean currentIsGui = menuItems().isGuiItem(current);

        if (cursor != null && !cursor.getType().isAir()) {
            if (currentIsGui) {
                topInv.setItem(slot, cursor.clone());
                event.getView().setCursor(new ItemStack(Material.AIR));
            } else {
                event.getView().setCursor(current.clone());
                topInv.setItem(slot, cursor.clone());
            }
        } else if (!currentIsGui && current != null && !current.getType().isAir()) {
            event.getView().setCursor(current.clone());
            topInv.setItem(slot, menuItems().emptyInputSlot());
        }
    }

    private void handleShiftFromPlayer(Player player, InventoryClickEvent event, UiSession session) {
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir()) return;

        String mode = session.altarMode();
        Inventory topInv = event.getView().getTopInventory();

        int[] inputSlots;
        if (KnowledgeAltarGUI.MODE_EXPERIMENT.equals(mode)) {
            inputSlots = new int[]{SlotLayout.ALTAR_INPUT_1, SlotLayout.ALTAR_INPUT_2};
        } else if (KnowledgeAltarGUI.MODE_BOOK_CRAFT.equals(mode) && session.isBookCraftConfirmView()) {
            inputSlots = new int[]{SlotLayout.ALTAR_INPUT_1, SlotLayout.ALTAR_INPUT_2};
        } else if (KnowledgeAltarGUI.MODE_BOOK_CRAFT.equals(mode)) {
            return;
        } else {
            inputSlots = new int[]{SlotLayout.ALTAR_INPUT_1};
        }

        for (int inputSlot : inputSlots) {
            ItemStack existing = topInv.getItem(inputSlot);
            if (menuItems().isGuiItem(existing)) {
                topInv.setItem(inputSlot, clicked.clone());
                event.setCurrentItem(new ItemStack(Material.AIR));
                return;
            }
        }
    }

    private void returnInputSlotItems(Player player, Inventory inv) {
        for (int slot : new int[]{SlotLayout.ALTAR_INPUT_1, SlotLayout.ALTAR_INPUT_2}) {
            ItemStack item = inv.getItem(slot);
            if (item == null || item.getType().isAir()) continue;
            if (menuItems().isGuiItem(item)) continue;

            var leftover = player.getInventory().addItem(item.clone());
            if (!leftover.isEmpty()) {
                leftover.values().forEach(l -> queueReturn(player, l));
                player.sendActionBar(Component.text(
                        "Inventory full — items held at altar", NamedTextColor.RED));
            }
        }
    }

    // ─── Confirm handlers ───

    private void handleStudyConfirm(Player player, InventoryClickEvent event, UiSession session) {
        ItemStack input1 = event.getInventory().getItem(SlotLayout.ALTAR_INPUT_1);
        ItemStack input2 = event.getInventory().getItem(SlotLayout.ALTAR_INPUT_2);

        if (menuItems().isGuiItem(input1)) input1 = null;
        if (menuItems().isGuiItem(input2)) input2 = null;

        if (input1 == null) return;

        switch (session.altarMode()) {
            case KnowledgeAltarGUI.MODE_STUDY -> {
                String enchantKey = plugin.getTemplateItem().getTemplateEnchantment(input1);
                if (enchantKey != null) {
                    int level = plugin.getTemplateItem().getTemplateLevel(input1);
                    handleTemplateStudy(player, enchantKey, level, input1, event, session);
                } else {
                    player.sendActionBar(Component.text("This is not an Enchantment Template.", NamedTextColor.RED));
                }
            }
            case KnowledgeAltarGUI.MODE_EXPERIMENT -> {
                if (input2 == null) {
                    player.sendActionBar(Component.text("Place two essence items to experiment.", NamedTextColor.YELLOW));
                    return;
                }
                handleExperimentation(player, input1, input2, session, event);
            }
            case KnowledgeAltarGUI.MODE_ITEM_STUDY -> {
                if (!input1.getEnchantments().isEmpty() || hasEnchantedStorageMeta(input1)) {
                    handleItemStudy(player, input1, event, session);
                } else {
                    player.sendActionBar(Component.text("This item has no enchantments to study.", NamedTextColor.RED));
                }
            }
        }
    }

    private void handleTemplateStudy(Player player, String enchantKey, int level,
                                      ItemStack template, InventoryClickEvent event, UiSession session) {
        PlayerCodex codex = plugin.getCodexManager().getCodex(player);

        if (codex.knows(enchantKey, level)) {
            player.sendActionBar(Component.text(
                    "You already know this enchantment at level " + level + " or higher.",
                    NamedTextColor.YELLOW));
            return;
        }

        if (!player.hasPermission("arcanecodex.bypass.studycost")) {
            if (!plugin.getSacrificeManager().applySacrifice(player, level)) return;
        }

        if (!player.hasPermission("arcanecodex.bypass.studycost")) {
            template.setAmount(template.getAmount() - 1);
            if (template.getAmount() <= 0) {
                event.getInventory().setItem(SlotLayout.ALTAR_INPUT_1, menuItems().emptyInputSlot());
            }
        }

        boolean newKnowledge = codex.learnEnchantment(enchantKey, level);
        plugin.getApiImpl().fireEnchantmentLearned(player, enchantKey, level,
                com.arcanecodex.api.events.EnchantmentLearnedEvent.LearnSource.TEMPLATE);
        plugin.getCodexManager().saveCodex(player);

        if (newKnowledge) {
            var data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
            String displayName = data != null ? data.displayName() : enchantKey;
            player.sendActionBar(Component.text(
                    "Learned: " + displayName + " " + com.arcanecodex.commands.CodexCommand.toRoman(level) + "!",
                    NamedTextColor.GREEN));
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.0f);
        }

        // Refresh in place — don't reopen the GUI, so remaining templates stay in slots
        refreshGUIAfterInputChange(player, event.getView().getTopInventory(), session);
    }

    private void handleExperimentation(Player player, ItemStack input1, ItemStack input2,
                                        UiSession session, InventoryClickEvent event) {
        String essence1 = plugin.getEssenceDust().getEssenceType(input1);
        String essence2 = plugin.getEssenceDust().getEssenceType(input2);
        if (essence1 == null || essence2 == null) {
            player.sendActionBar(Component.text("Place Essence Dust items to experiment.", NamedTextColor.YELLOW));
            return;
        }
        if (!player.getInventory().contains(Material.EXPERIENCE_BOTTLE)) {
            player.sendActionBar(Component.text("Experimentation requires Fuel: XP Bottle.", NamedTextColor.YELLOW));
            return;
        }
        if (!hasSpellPage(player)) {
            player.sendActionBar(Component.text("Experimentation requires Instruction: Spell Page.", NamedTextColor.YELLOW));
            return;
        }

        PlayerCodex codex = plugin.getCodexManager().getCodex(player);
        var derivations = plugin.getRecipeConfig().findDerivations(essence1, essence2);
        if (derivations.isEmpty()) {
            player.sendActionBar(Component.text("No known derivation for these essence types.", NamedTextColor.YELLOW));
            return;
        }

        var unknown = derivations.stream()
                .filter(d -> !codex.knows(d.outputEnchantment(), d.maxLevel()))
                .toList();
        if (unknown.isEmpty()) {
            player.sendActionBar(Component.text(
                    "You already know all enchantments derivable from this combination.",
                    NamedTextColor.YELLOW));
            return;
        }

        RecipeConfig.Derivation chosen = unknown.get(ThreadLocalRandom.current().nextInt(unknown.size()));

        Block altarBlock = blockFromSession(session);
        double chance = calculateExperimentChance(altarBlock) * chosen.chanceModifier();

        boolean success = ThreadLocalRandom.current().nextDouble() < chance;

        if (success && !player.hasPermission("arcanecodex.bypass.studycost")) {
            if (!plugin.getSacrificeManager().applySacrifice(player, chosen.maxLevel())) {
                return;
            }
        }

        input1.setAmount(input1.getAmount() - 1);
        input2.setAmount(input2.getAmount() - 1);
        player.getInventory().removeItem(new ItemStack(Material.EXPERIENCE_BOTTLE, 1));
        removeSpellPage(player);
        if (input1.getAmount() <= 0)
            event.getInventory().setItem(SlotLayout.ALTAR_INPUT_1, menuItems().emptyInputSlot());
        if (input2.getAmount() <= 0)
            event.getInventory().setItem(SlotLayout.ALTAR_INPUT_2, menuItems().emptyInputSlot());

        plugin.getApiImpl().fireExperimentation(player, essence1, essence2,
                chosen.outputEnchantment(), chosen.maxLevel(), success, chance);

        if (success) {
            codex.learnEnchantment(chosen.outputEnchantment(), chosen.maxLevel());
            plugin.getApiImpl().fireEnchantmentLearned(player, chosen.outputEnchantment(),
                    chosen.maxLevel(), com.arcanecodex.api.events.EnchantmentLearnedEvent.LearnSource.EXPERIMENTATION);
            plugin.getCodexManager().saveCodex(player);

            var data = plugin.getEnchantmentRegistry().getEnchantment(chosen.outputEnchantment());
            String name = data != null ? data.displayName() : chosen.outputEnchantment();
            player.sendActionBar(Component.text("Experiment successful! Learned: " + name +
                    " " + com.arcanecodex.commands.CodexCommand.toRoman(chosen.maxLevel()) + "!", NamedTextColor.GREEN));
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);
        } else {
            int pct = (int) Math.round(chance * 100);
            player.sendActionBar(Component.text(
                    "Experiment failed. (" + pct + "% chance) Essence dust consumed.", NamedTextColor.RED));
            player.sendMessage(Component.text(
                    "Experiment failed (" + pct + "% chance) — essence consumed", NamedTextColor.RED));
        }

        // Refresh in place — don't reopen the GUI, so remaining essence stays in slots
        refreshGUIAfterInputChange(player, event.getView().getTopInventory(), session);
    }

    private void handleItemStudy(Player player, ItemStack item, InventoryClickEvent event, UiSession session) {
        PlayerCodex codex = plugin.getCodexManager().getCodex(player);

        var unknownEnchants = item.getEnchantments().entrySet().stream()
                .filter(e -> !codex.knows(e.getKey().getKey().getKey(), e.getValue()))
                .toList();

        if (unknownEnchants.isEmpty() && item.getItemMeta() instanceof EnchantmentStorageMeta esm) {
            unknownEnchants = esm.getStoredEnchants().entrySet().stream()
                    .filter(e -> !codex.knows(e.getKey().getKey().getKey(), e.getValue()))
                    .toList();
        }

        if (unknownEnchants.isEmpty()) {
            player.sendActionBar(Component.text("Nothing new to learn from this item.", NamedTextColor.YELLOW));
            return;
        }

        var chosen = unknownEnchants.get(ThreadLocalRandom.current().nextInt(unknownEnchants.size()));
        String enchantKey = chosen.getKey().getKey().getKey();
        int level = chosen.getValue();

        if (!player.hasPermission("arcanecodex.bypass.studycost")) {
            if (!plugin.getSacrificeManager().applySacrifice(player, level)) return;
        }

        item.setAmount(0);
        event.getInventory().setItem(SlotLayout.ALTAR_INPUT_1, menuItems().emptyInputSlot());

        codex.learnEnchantment(enchantKey, level);
        plugin.getApiImpl().fireEnchantmentLearned(player, enchantKey, level,
                com.arcanecodex.api.events.EnchantmentLearnedEvent.LearnSource.ITEM_STUDY);
        plugin.getCodexManager().saveCodex(player);

        var data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
        String displayName = data != null ? data.displayName() : enchantKey;
        player.sendActionBar(Component.text(
                "Studied and learned: " + displayName + " " +
                        com.arcanecodex.commands.CodexCommand.toRoman(level) + "!",
                NamedTextColor.GREEN));

        refreshGUIAfterInputChange(player, event.getView().getTopInventory(), session);
    }

    private void handleBookCraftConfirm(Player player, UiSession session, InventoryClickEvent event) {
        String enchantKey  = session.bookCraftEnchantKey();
        int enchantLevel   = session.bookCraftEnchantLevel();

        ItemStack essenceSlot  = event.getInventory().getItem(SlotLayout.ALTAR_INPUT_1);
        ItemStack catalystSlot = event.getInventory().getItem(SlotLayout.ALTAR_INPUT_2);

        if (menuItems().isGuiItem(essenceSlot))  essenceSlot  = null;
        if (menuItems().isGuiItem(catalystSlot)) catalystSlot = null;

        int essenceNeeded = plugin.getConfigManager().getRitualBookCraftEssencePerLevel() * enchantLevel;

        if (essenceSlot == null || essenceSlot.getType().isAir()) {
            player.sendActionBar(Component.text("Place the required Essence Dust in the first slot.", NamedTextColor.RED));
            return;
        }
        String essenceType = plugin.getEssenceDust().getEssenceType(essenceSlot);
        if (essenceType == null) {
            player.sendActionBar(Component.text("The first slot must contain Essence Dust.", NamedTextColor.RED));
            return;
        }
        if (essenceSlot.getAmount() < essenceNeeded) {
            player.sendActionBar(Component.text(
                    "Not enough Essence Dust. Need " + essenceNeeded + " (have " + essenceSlot.getAmount() + ").",
                    NamedTextColor.RED));
            return;
        }

        if (plugin.getConfigManager().isRitualBookCraftRequiresCatalyst()) {
            Material requiredCatalyst = catalystForLevel(enchantLevel);
            if (catalystSlot == null || catalystSlot.getType() != requiredCatalyst) {
                player.sendActionBar(Component.text(
                        "Wrong Tier Gem. Need: " + tierGemNameForLevel(enchantLevel), NamedTextColor.RED));
                return;
            }
        }

        PlayerCodex codex = plugin.getCodexManager().getCodex(player);
        if (!codex.knows(enchantKey, enchantLevel)) {
            player.sendActionBar(Component.text("You no longer know this enchantment.", NamedTextColor.RED));
            return;
        }

        if (!player.hasPermission("arcanecodex.bypass.studycost")) {
            if (!plugin.getSacrificeManager().applySacrifice(player, enchantLevel)) return;
        }

        essenceSlot.setAmount(essenceSlot.getAmount() - essenceNeeded);
        if (essenceSlot.getAmount() <= 0)
            event.getInventory().setItem(SlotLayout.ALTAR_INPUT_1, menuItems().emptyInputSlot());

        if (plugin.getConfigManager().isRitualBookCraftRequiresCatalyst() && catalystSlot != null) {
            catalystSlot.setAmount(catalystSlot.getAmount() - 1);
            if (catalystSlot.getAmount() <= 0)
                event.getInventory().setItem(SlotLayout.ALTAR_INPUT_2, menuItems().emptyInputSlot());
        }

        Enchantment bukkit = org.bukkit.Registry.ENCHANTMENT.get(
                org.bukkit.NamespacedKey.minecraft(enchantKey));
        if (bukkit == null) {
            player.sendActionBar(Component.text("Unknown enchantment: " + enchantKey, NamedTextColor.RED));
            return;
        }

        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        EnchantmentStorageMeta esm = (EnchantmentStorageMeta) book.getItemMeta();
        esm.addStoredEnchant(bukkit, enchantLevel, true);
        book.setItemMeta(esm);

        var leftover = player.getInventory().addItem(book);
        boolean queued = !leftover.isEmpty();
        if (queued) {
            leftover.values().forEach(l -> queueReturn(player, l));
        }

        var data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
        String name = data != null ? data.displayName() : enchantKey;
        String bookLabel = "Crafted: " + name + " " + com.arcanecodex.commands.CodexCommand.toRoman(enchantLevel) + " book!";
        if (queued) {
            player.sendActionBar(Component.text(bookLabel + " (Inventory full — held at altar)", NamedTextColor.YELLOW));
        } else {
            player.sendActionBar(Component.text(bookLabel, NamedTextColor.GREEN));
        }
        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 0.8f);

        plugin.getAdvancementManager().grant(player, "im_the_villager_now");

        plugin.getGuiManager().openBookCraftList(player, session.bookCraftPage(), blockFromSession(session));
    }

    // ─── Bookshelf proximity ───

    public double calculateExperimentChance(Block altarBlock) {
        double baseChance = plugin.getConfigManager().getExperimentationBaseChance();
        if (altarBlock == null) return baseChance;

        double bookBonus  = plugin.getConfigManager().getBookshelfBonusPerBook();
        int maxRadius     = plugin.getConfigManager().getBookshelfMaxRadius();
        int enchantedBooks = countNearbyEnchantedBooks(altarBlock, maxRadius);

        return Math.min(1.0, baseChance + (enchantedBooks * bookBonus));
    }

    private int countNearbyEnchantedBooks(Block center, int radius) {
        int count = 0;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    Block nearby = center.getRelative(x, y, z);
                    if (nearby.getType() != Material.CHISELED_BOOKSHELF) continue;
                    BlockState state = nearby.getState();
                    if (!(state instanceof ChiseledBookshelf bookshelf)) continue;
                    for (ItemStack book : bookshelf.getInventory().getContents()) {
                        if (book != null && book.getType() == Material.ENCHANTED_BOOK) count++;
                    }
                }
            }
        }
        return count;
    }

    // ─── GUI refresh ───

    private void refreshGUIAfterInputChange(Player player, Inventory topInv, UiSession session) {
        plugin.getGuiManager().getKnowledgeAltarGUI().refreshDynamicSlots(topInv, player, session);
    }

    // ─── Utilities ───

    private Block blockFromSession(UiSession session) {
        if (session == null || session.altarBlock() == null) return null;
        return session.altarBlock().getBlock();
    }

    private boolean isCodex(ItemStack item) {
        if (item == null || item.getType() != Material.WRITTEN_BOOK || !item.hasItemMeta()) return false;
        return Boolean.TRUE.equals(item.getItemMeta().getPersistentDataContainer()
                .get(plugin.key("codex"), PersistentDataType.BOOLEAN));
    }

    private boolean hasEnchantedStorageMeta(ItemStack item) {
        return item.getItemMeta() instanceof EnchantmentStorageMeta esm
                && !esm.getStoredEnchants().isEmpty();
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

    private void removeSpellPage(Player player) {
        var contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (!plugin.getArcaneItems().is(item, com.arcanecodex.items.ArcaneItems.SPELL_PAGE)) continue;
            item.setAmount(item.getAmount() - 1);
            return;
        }
    }
}
