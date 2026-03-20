package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.codex.PlayerCodex;
import com.arcanecodex.config.RecipeConfig;
import com.arcanecodex.gui.GUIManager;
import com.arcanecodex.gui.KnowledgeAltarGUI;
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
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.concurrent.ThreadLocalRandom;

/**
 * Handles all Knowledge Altar interactions and Codex item right-click.
 *
 * Any lectern that currently has an Enchanter's Codex resting on it acts as a
 * Knowledge Altar. No special item or recipe is required — just place the Codex
 * on any lectern to activate it.
 *
 * Interactions with a lectern that has a Codex on it:
 *   Regular right-click  — opens the Knowledge Altar GUI (four study modes)
 *   Shift + right-click  — opens the Enchanter's Codex viewer
 *
 * Knowledge Altar GUI modes:
 *   STUDY      — absorb a template → permanent knowledge (XP + heart cost)
 *   EXPERIMENT — combine two essence types → derive an enchantment (XP + heart cost on success)
 *   ITEM_STUDY — study an enchanted item → learn one unknown enchantment (XP + heart cost)
 *   BOOK_CRAFT — craft an enchanted book from a known enchantment (essence + catalyst + XP + heart cost)
 *
 * Also intercepts right-click on the Enchanter's Codex item (in hand, not on a lectern)
 * to open the book GUI directly.
 *
 * Item handling design:
 *   All GUI chrome (tabs, buttons, placeholders) carry PDC key "gui_item = true".
 *   The click handler ALWAYS cancels events and manually manages item movement in
 *   input slots. Shift-clicks from the player's inventory are routed to the first
 *   available input slot. On close, any real items left in input slots are returned.
 */
public class KnowledgeAltarListener implements Listener {

    private final ArcaneCodex plugin;

    public KnowledgeAltarListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    // ─── Right-click: Knowledge Altar (lectern + codex) + Codex item in hand ───

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();

        // ── Lectern with a Codex on it ──
        if (clicked != null && clicked.getType() == Material.LECTERN) {
            BlockState state = clicked.getState();
            if (!(state instanceof Lectern lectern)) return;

            ItemStack bookOnLectern = lectern.getInventory().getItem(0);
            if (isCodex(bookOnLectern)) {
                if (player.isSneaking()) {
                    // Shift-click: update book content then let vanilla "take book" run natively
                    plugin.getGuiManager().updateCodexItem(player, bookOnLectern);
                    lectern.getInventory().setItem(0, bookOnLectern);
                } else {
                    // Regular click: open Knowledge Altar GUI
                    event.setCancelled(true);
                    if (!player.hasPermission("arcanecodex.use")) {
                        player.sendMessage(Component.text("You don't have permission to use the Knowledge Altar.", NamedTextColor.RED));
                        return;
                    }
                    plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.Mode.STUDY, clicked);
                }
                return;
            }
            // No codex on lectern — let vanilla handle (place/read other books)
            return;
        }

        // ── Codex item right-click in hand (not clicking a lectern) ──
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

        GUIManager.GUISession session = plugin.getGuiManager().getSession(player.getUniqueId());
        if (session == null || session.type() != GUIManager.GUIType.KNOWLEDGE_ALTAR) return;

        // Return any real items left in input slots
        returnInputSlotItems(player, event.getInventory());

        boolean isTransition = plugin.getGuiManager().consumeGuiTransition(player.getUniqueId());
        if (!isTransition) {
            // Real close (ESC, close button) — schedule session clear for next tick
            // to avoid clearing a session that's being replaced by a new GUI open
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) {
                    plugin.getGuiManager().clearSession(player.getUniqueId());
                    return;
                }
                // If player now has no custom inventory open, clear the session
                var topInv = player.getOpenInventory().getTopInventory();
                if (topInv.getType() == org.bukkit.event.inventory.InventoryType.CRAFTING) {
                    plugin.getGuiManager().clearSession(player.getUniqueId());
                }
            });
        }
    }

    // ─── Inventory clicks ───

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        GUIManager.GUISession session = plugin.getGuiManager().getSession(player.getUniqueId());
        if (session == null || session.type() != GUIManager.GUIType.KNOWLEDGE_ALTAR) return;

        // Always cancel — we manage all item movement manually
        event.setCancelled(true);

        int slot = event.getRawSlot();
        int topSize = event.getView().getTopInventory().getSize(); // 27
        KnowledgeAltarGUI.Mode mode = session.altarMode();

        // Shift-click from player inventory → route to first available input slot
        if (event.isShiftClick() && slot >= topSize) {
            handleShiftFromPlayer(player, event, session);
            return;
        }

        // Ignore all other clicks outside the top inventory
        if (slot >= topSize) return;

        // ── Tab switching (only act if switching to a different mode) ──
        if (slot == KnowledgeAltarGUI.getSlotTabStudy() && mode != KnowledgeAltarGUI.Mode.STUDY) {
            plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.Mode.STUDY, blockFromSession(session));
            return;
        }
        if (slot == KnowledgeAltarGUI.getSlotTabExperiment() && mode != KnowledgeAltarGUI.Mode.EXPERIMENT) {
            plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.Mode.EXPERIMENT, blockFromSession(session));
            return;
        }
        if (slot == KnowledgeAltarGUI.getSlotTabItemStudy() && mode != KnowledgeAltarGUI.Mode.ITEM_STUDY) {
            plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.Mode.ITEM_STUDY, blockFromSession(session));
            return;
        }
        if (slot == KnowledgeAltarGUI.getSlotTabBookCraft() && mode != KnowledgeAltarGUI.Mode.BOOK_CRAFT) {
            plugin.getGuiManager().openBookCraftList(player, 0, blockFromSession(session));
            return;
        }

        // ── Close ──
        if (slot == KnowledgeAltarGUI.getSlotClose()) {
            player.closeInventory();
            return;
        }

        // ── Book craft mode routing ──
        if (mode == KnowledgeAltarGUI.Mode.BOOK_CRAFT) {
            handleBookCraftClick(player, session, slot, event);
            return;
        }

        // ── Confirm ──
        if (slot == KnowledgeAltarGUI.getSlotConfirm()) {
            handleStudyConfirm(player, event);
            return;
        }

        // ── Input slots — fully manual item handling ──
        boolean isInput1 = slot == KnowledgeAltarGUI.getSlotInput1();
        boolean isInput2 = slot == KnowledgeAltarGUI.getSlotInput2() && mode == KnowledgeAltarGUI.Mode.EXPERIMENT;
        if (isInput1 || isInput2) {
            handleInputSlotClick(player, event, slot);
        }
    }

    // ─── Book Craft click routing ───

    private void handleBookCraftClick(Player player, GUIManager.GUISession session, int slot, InventoryClickEvent event) {
        if (session.isBookCraftConfirmView()) {
            // ── Confirm view ──
            if (slot == KnowledgeAltarGUI.getSlotBack()) {
                plugin.getGuiManager().openBookCraftList(player, session.bookCraftPage(), blockFromSession(session));
                return;
            }
            if (slot == KnowledgeAltarGUI.getSlotConfirm()) {
                handleBookCraftConfirm(player, session, event);
                return;
            }
            // Input slots in confirm view
            if (slot == KnowledgeAltarGUI.getSlotInput1() || slot == KnowledgeAltarGUI.getSlotInput2()) {
                handleInputSlotClick(player, event, slot);
            }
        } else {
            // ── List view ──
            if (slot == KnowledgeAltarGUI.getSlotPagePrev()) {
                int newPage = Math.max(0, session.bookCraftPage() - 1);
                plugin.getGuiManager().openBookCraftList(player, newPage, blockFromSession(session));
                return;
            }
            if (slot == KnowledgeAltarGUI.getSlotPageNext()) {
                plugin.getGuiManager().openBookCraftList(player, session.bookCraftPage() + 1, blockFromSession(session));
                return;
            }

            // Enchantment slot clicked
            for (int enchantSlot : KnowledgeAltarGUI.getSlotsEnchantList()) {
                if (slot == enchantSlot) {
                    ItemStack clicked = event.getCurrentItem();
                    if (clicked == null || clicked.getType().isAir() || !clicked.hasItemMeta()) return;

                    var pdc = clicked.getItemMeta().getPersistentDataContainer();
                    String key   = pdc.get(plugin.key("craft_enchant_key"),   PersistentDataType.STRING);
                    Integer level = pdc.get(plugin.key("craft_enchant_level"), PersistentDataType.INTEGER);
                    if (key == null || level == null) return;

                    plugin.getGuiManager().openBookCraftConfirm(player, key, level,
                            session.altarBlock(), session.bookCraftPage());
                    return;
                }
            }
        }
    }

    // ─── Input slot item management ───

    /**
     * Manually handle a click on an input slot.
     * Swaps cursor and slot content; restores the empty placeholder when item is removed.
     */
    private void handleInputSlotClick(Player player, InventoryClickEvent event, int slot) {
        Inventory topInv = event.getView().getTopInventory();
        ItemStack cursor = event.getCursor();
        ItemStack current = topInv.getItem(slot);

        boolean currentIsGui = KnowledgeAltarGUI.isGuiItem(plugin.key("gui_item"), current);

        if (cursor != null && !cursor.getType().isAir()) {
            if (currentIsGui) {
                // Empty slot — place cursor item
                topInv.setItem(slot, cursor.clone());
                event.getView().setCursor(new ItemStack(Material.AIR));
            } else {
                // Occupied slot — swap cursor and slot
                event.getView().setCursor(current.clone());
                topInv.setItem(slot, cursor.clone());
            }
        } else if (!currentIsGui && current != null && !current.getType().isAir()) {
            // Take item from slot — restore empty placeholder
            event.getView().setCursor(current.clone());
            topInv.setItem(slot, plugin.getGuiManager().getKnowledgeAltarGUI().emptyInputSlot());
        }
    }

    /**
     * Route a shift-click from the player's inventory to the first available input slot.
     */
    private void handleShiftFromPlayer(Player player, InventoryClickEvent event, GUIManager.GUISession session) {
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType().isAir()) return;

        KnowledgeAltarGUI.Mode mode = session.altarMode();
        Inventory topInv = event.getView().getTopInventory();

        // Determine which input slots accept items in this mode/view
        int[] inputSlots;
        if (mode == KnowledgeAltarGUI.Mode.EXPERIMENT) {
            inputSlots = new int[]{KnowledgeAltarGUI.getSlotInput1(), KnowledgeAltarGUI.getSlotInput2()};
        } else if (mode == KnowledgeAltarGUI.Mode.BOOK_CRAFT && session.isBookCraftConfirmView()) {
            inputSlots = new int[]{KnowledgeAltarGUI.getSlotInput1(), KnowledgeAltarGUI.getSlotInput2()};
        } else if (mode == KnowledgeAltarGUI.Mode.BOOK_CRAFT) {
            return; // List view has no input slots
        } else {
            inputSlots = new int[]{KnowledgeAltarGUI.getSlotInput1()};
        }

        for (int inputSlot : inputSlots) {
            ItemStack existing = topInv.getItem(inputSlot);
            if (KnowledgeAltarGUI.isGuiItem(plugin.key("gui_item"), existing)) {
                topInv.setItem(inputSlot, clicked.clone());
                event.setCurrentItem(new ItemStack(Material.AIR));
                return;
            }
        }
        // No available input slot — item stays in player inventory
    }

    /**
     * Return any real items from input slots to the player's inventory.
     * Called on inventory close (both real close and tab switch).
     */
    private void returnInputSlotItems(Player player, Inventory inv) {
        for (int slot : new int[]{KnowledgeAltarGUI.getSlotInput1(), KnowledgeAltarGUI.getSlotInput2()}) {
            ItemStack item = inv.getItem(slot);
            if (item == null || item.getType().isAir()) continue;
            if (KnowledgeAltarGUI.isGuiItem(plugin.key("gui_item"), item)) continue;

            var leftover = player.getInventory().addItem(item.clone());
            leftover.values().forEach(l -> player.getWorld().dropItemNaturally(player.getLocation(), l));
        }
    }

    // ─── Confirm handlers ───

    private void handleStudyConfirm(Player player, InventoryClickEvent event) {
        GUIManager.GUISession session = plugin.getGuiManager().getSession(player.getUniqueId());
        if (session == null) return;

        ItemStack input1 = event.getInventory().getItem(KnowledgeAltarGUI.getSlotInput1());
        ItemStack input2 = event.getInventory().getItem(KnowledgeAltarGUI.getSlotInput2());

        // If the slot contains a GUI placeholder, treat as empty
        if (KnowledgeAltarGUI.isGuiItem(plugin.key("gui_item"), input1)) input1 = null;
        if (KnowledgeAltarGUI.isGuiItem(plugin.key("gui_item"), input2)) input2 = null;

        if (input1 == null) return;

        switch (session.altarMode()) {
            case STUDY -> {
                String enchantKey = plugin.getTemplateItem().getTemplateEnchantment(input1);
                if (enchantKey != null) {
                    int level = plugin.getTemplateItem().getTemplateLevel(input1);
                    handleTemplateStudy(player, enchantKey, level, input1, event);
                }
            }
            case EXPERIMENT -> {
                if (input2 == null) {
                    player.sendMessage(Component.text("Place two essence items to experiment.", NamedTextColor.YELLOW));
                    return;
                }
                handleExperimentation(player, input1, input2, session, event);
            }
            case ITEM_STUDY -> {
                if (!input1.getEnchantments().isEmpty() || hasEnchantedStorageMeta(input1)) {
                    handleItemStudy(player, input1, event);
                }
            }
            default -> { /* BOOK_CRAFT is handled separately */ }
        }
    }

    private void handleTemplateStudy(Player player, String enchantKey, int level,
                                      ItemStack template, InventoryClickEvent event) {
        PlayerCodex codex = plugin.getCodexManager().getCodex(player);

        if (codex.knows(enchantKey, level)) {
            player.sendMessage(Component.text(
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
                event.getInventory().setItem(KnowledgeAltarGUI.getSlotInput1(),
                        plugin.getGuiManager().getKnowledgeAltarGUI().emptyInputSlot());
            }
        }

        boolean newKnowledge = codex.learnEnchantment(enchantKey, level);
        plugin.getApiImpl().fireEnchantmentLearned(player, enchantKey, level,
                com.arcanecodex.api.events.EnchantmentLearnedEvent.LearnSource.TEMPLATE);
        plugin.getCodexManager().saveCodex(player);

        if (newKnowledge) {
            var data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
            String displayName = data != null ? data.displayName() : enchantKey;
            player.sendMessage(Component.text(
                    "Learned: " + displayName + " " + com.arcanecodex.commands.CodexCommand.toRoman(level) + "!",
                    NamedTextColor.GREEN));
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.0f);
        }

        plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.Mode.STUDY,
                blockFromSession(plugin.getGuiManager().getSession(player.getUniqueId())));
    }

    private void handleExperimentation(Player player, ItemStack input1, ItemStack input2,
                                        GUIManager.GUISession session, InventoryClickEvent event) {
        String essence1 = plugin.getEssenceDust().getEssenceType(input1);
        String essence2 = plugin.getEssenceDust().getEssenceType(input2);
        if (essence1 == null || essence2 == null) {
            player.sendMessage(Component.text("Place Essence Dust items to experiment.", NamedTextColor.YELLOW));
            return;
        }

        PlayerCodex codex = plugin.getCodexManager().getCodex(player);
        var derivations = plugin.getRecipeConfig().findDerivations(essence1, essence2);
        if (derivations.isEmpty()) {
            player.sendMessage(Component.text("No known derivation for these essence types.", NamedTextColor.YELLOW));
            return;
        }

        var unknown = derivations.stream()
                .filter(d -> !codex.knows(d.outputEnchantment(), d.maxLevel()))
                .toList();
        if (unknown.isEmpty()) {
            player.sendMessage(Component.text(
                    "You already know all enchantments derivable from this combination.",
                    NamedTextColor.YELLOW));
            return;
        }

        RecipeConfig.Derivation chosen = unknown.get(ThreadLocalRandom.current().nextInt(unknown.size()));

        Block altarBlock = blockFromSession(session);
        double chance = calculateExperimentChance(altarBlock) * chosen.chanceModifier();

        // Consume essence (always, win or lose)
        input1.setAmount(input1.getAmount() - 1);
        input2.setAmount(input2.getAmount() - 1);
        if (input1.getAmount() <= 0)
            event.getInventory().setItem(KnowledgeAltarGUI.getSlotInput1(),
                    plugin.getGuiManager().getKnowledgeAltarGUI().emptyInputSlot());
        if (input2.getAmount() <= 0)
            event.getInventory().setItem(KnowledgeAltarGUI.getSlotInput2(),
                    plugin.getGuiManager().getKnowledgeAltarGUI().emptyInputSlot());

        boolean success = ThreadLocalRandom.current().nextDouble() < chance;
        plugin.getApiImpl().fireExperimentation(player, essence1, essence2,
                chosen.outputEnchantment(), chosen.maxLevel(), success, chance);

        if (success) {
            if (!player.hasPermission("arcanecodex.bypass.studycost")) {
                if (!plugin.getSacrificeManager().applySacrifice(player, chosen.maxLevel())) {
                    // Can't afford sacrifice — refund essence
                    input1.setAmount(input1.getAmount() + 1);
                    input2.setAmount(input2.getAmount() + 1);
                    return;
                }
            }

            codex.learnEnchantment(chosen.outputEnchantment(), chosen.maxLevel());
            plugin.getApiImpl().fireEnchantmentLearned(player, chosen.outputEnchantment(),
                    chosen.maxLevel(), com.arcanecodex.api.events.EnchantmentLearnedEvent.LearnSource.EXPERIMENTATION);
            plugin.getCodexManager().saveCodex(player);

            var data = plugin.getEnchantmentRegistry().getEnchantment(chosen.outputEnchantment());
            String name = data != null ? data.displayName() : chosen.outputEnchantment();
            player.sendMessage(Component.text("Experiment successful! Learned: " + name +
                    " " + com.arcanecodex.commands.CodexCommand.toRoman(chosen.maxLevel()) + "!", NamedTextColor.GREEN));
            player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.2f);
        } else {
            int pct = (int) Math.round(chance * 100);
            player.sendMessage(Component.text(
                    "Experiment failed. (" + pct + "% chance) Essence dust consumed.", NamedTextColor.RED));
        }

        plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.Mode.EXPERIMENT, altarBlock);
    }

    private void handleItemStudy(Player player, ItemStack item, InventoryClickEvent event) {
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
            player.sendMessage(Component.text("Nothing new to learn from this item.", NamedTextColor.YELLOW));
            return;
        }

        var chosen = unknownEnchants.get(ThreadLocalRandom.current().nextInt(unknownEnchants.size()));
        String enchantKey = chosen.getKey().getKey().getKey();
        int level = chosen.getValue();

        if (!player.hasPermission("arcanecodex.bypass.studycost")) {
            if (!plugin.getSacrificeManager().applySacrifice(player, level)) return;
        }

        item.setAmount(0);
        event.getInventory().setItem(KnowledgeAltarGUI.getSlotInput1(),
                plugin.getGuiManager().getKnowledgeAltarGUI().emptyInputSlot());

        codex.learnEnchantment(enchantKey, level);
        plugin.getApiImpl().fireEnchantmentLearned(player, enchantKey, level,
                com.arcanecodex.api.events.EnchantmentLearnedEvent.LearnSource.ITEM_STUDY);
        plugin.getCodexManager().saveCodex(player);

        var data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
        String displayName = data != null ? data.displayName() : enchantKey;
        player.sendMessage(Component.text(
                "Studied and learned: " + displayName + " " +
                        com.arcanecodex.commands.CodexCommand.toRoman(level) + "!",
                NamedTextColor.GREEN));

        plugin.getGuiManager().openKnowledgeAltarMode(player, KnowledgeAltarGUI.Mode.ITEM_STUDY,
                blockFromSession(plugin.getGuiManager().getSession(player.getUniqueId())));
    }

    private void handleBookCraftConfirm(Player player, GUIManager.GUISession session, InventoryClickEvent event) {
        String enchantKey  = session.bookCraftEnchantKey();
        int enchantLevel   = session.bookCraftEnchantLevel();

        ItemStack essenceSlot  = event.getInventory().getItem(KnowledgeAltarGUI.getSlotInput1());
        ItemStack catalystSlot = event.getInventory().getItem(KnowledgeAltarGUI.getSlotInput2());

        // Treat GUI placeholders as empty
        if (KnowledgeAltarGUI.isGuiItem(plugin.key("gui_item"), essenceSlot))  essenceSlot  = null;
        if (KnowledgeAltarGUI.isGuiItem(plugin.key("gui_item"), catalystSlot)) catalystSlot = null;

        int essenceNeeded = plugin.getConfigManager().getRitualBookCraftEssencePerLevel() * enchantLevel;

        if (essenceSlot == null || essenceSlot.getType().isAir()) {
            player.sendMessage(Component.text("Place the required Essence Dust in the first slot.", NamedTextColor.RED));
            return;
        }
        String essenceType = plugin.getEssenceDust().getEssenceType(essenceSlot);
        if (essenceType == null) {
            player.sendMessage(Component.text("The first slot must contain Essence Dust.", NamedTextColor.RED));
            return;
        }
        if (essenceSlot.getAmount() < essenceNeeded) {
            player.sendMessage(Component.text(
                    "Not enough Essence Dust. Need " + essenceNeeded + " (have " + essenceSlot.getAmount() + ").",
                    NamedTextColor.RED));
            return;
        }

        if (plugin.getConfigManager().isRitualBookCraftRequiresCatalyst()) {
            Material requiredCatalyst = catalystForLevel(enchantLevel);
            if (catalystSlot == null || catalystSlot.getType() != requiredCatalyst) {
                player.sendMessage(Component.text(
                        "Wrong catalyst. Need: " + catalystNameForLevel(enchantLevel), NamedTextColor.RED));
                return;
            }
        }

        PlayerCodex codex = plugin.getCodexManager().getCodex(player);
        if (!codex.knows(enchantKey, enchantLevel)) {
            player.sendMessage(Component.text("You no longer know this enchantment.", NamedTextColor.RED));
            return;
        }

        if (!player.hasPermission("arcanecodex.bypass.studycost")) {
            if (!plugin.getSacrificeManager().applySacrifice(player, enchantLevel)) return;
        }

        essenceSlot.setAmount(essenceSlot.getAmount() - essenceNeeded);
        if (essenceSlot.getAmount() <= 0)
            event.getInventory().setItem(KnowledgeAltarGUI.getSlotInput1(),
                    plugin.getGuiManager().getKnowledgeAltarGUI().emptyInputSlot());

        if (plugin.getConfigManager().isRitualBookCraftRequiresCatalyst() && catalystSlot != null) {
            catalystSlot.setAmount(catalystSlot.getAmount() - 1);
            if (catalystSlot.getAmount() <= 0)
                event.getInventory().setItem(KnowledgeAltarGUI.getSlotInput2(),
                        plugin.getGuiManager().getKnowledgeAltarGUI().emptyInputSlot());
        }

        Enchantment bukkit = org.bukkit.Registry.ENCHANTMENT.get(
                org.bukkit.NamespacedKey.minecraft(enchantKey));
        if (bukkit == null) {
            player.sendMessage(Component.text("Unknown enchantment: " + enchantKey, NamedTextColor.RED));
            return;
        }

        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        EnchantmentStorageMeta esm = (EnchantmentStorageMeta) book.getItemMeta();
        esm.addStoredEnchant(bukkit, enchantLevel, true);
        book.setItemMeta(esm);

        var leftover = player.getInventory().addItem(book);
        if (!leftover.isEmpty()) {
            player.getWorld().dropItemNaturally(player.getLocation(), book);
        }

        var data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
        String name = data != null ? data.displayName() : enchantKey;
        player.sendMessage(Component.text(
                "Crafted: " + name + " " + com.arcanecodex.commands.CodexCommand.toRoman(enchantLevel) + " book!",
                NamedTextColor.GREEN));
        player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 0.8f);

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

    // ─── Utilities ───

    private Block blockFromSession(GUIManager.GUISession session) {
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

    private String catalystNameForLevel(int level) {
        return switch (level) {
            case 1  -> "Lapis Lazuli";
            case 2  -> "Lapis Block";
            case 3  -> "Amethyst Block";
            case 4  -> "Emerald Block";
            default -> "Diamond Block";
        };
    }

}
