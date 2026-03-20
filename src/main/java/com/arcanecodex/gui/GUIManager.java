package com.arcanecodex.gui;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.codex.CodexGUI;
import com.arcanecodex.enchanting.EnchantmentData;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Central GUI lifecycle manager.
 *
 * Tracks which custom GUIs are open for which players to correctly
 * route InventoryClickEvent handling.
 *
 * GUI types managed:
 * - Codex (written book — no session tracking needed)
 * - Knowledge Altar (template study, experimentation, item study, book craft modes)
 * - Chisel (enchantment selection for removal)
 * - Smithing Enchant (enchantment selection overlay before applying at smithing table)
 */
public class GUIManager {

    private final ArcaneCodex plugin;
    private final CodexGUI codexGUI;
    private final KnowledgeAltarGUI knowledgeAltarGUI;
    private final ChiselGUI chiselGUI;
    private final SmithingEnchantGUI smithingEnchantGUI;

    /** Tracks open GUI type per player */
    private final Map<UUID, GUISession> activeSessions = new HashMap<>();

    /**
     * Players whose next InventoryCloseEvent is a GUI-to-GUI transition (tab switch).
     * The close handler should return items but NOT clear the session.
     */
    private final Set<UUID> guiTransitions = new HashSet<>();

    public GUIManager(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.codexGUI = new CodexGUI(plugin);
        this.knowledgeAltarGUI = new KnowledgeAltarGUI(plugin);
        this.chiselGUI = new ChiselGUI(plugin);
        this.smithingEnchantGUI = new SmithingEnchantGUI(plugin);
    }

    // ─── Codex ───

    public void openCodex(Player player) {
        codexGUI.openFor(player);
    }

    public void updateCodexItem(Player player, ItemStack codexItem) {
        codexGUI.writePages(player, codexItem);
    }

    // ─── Knowledge Altar ───

    /** Open Knowledge Altar in Study mode (no block context). */
    public void openKnowledgeAltar(Player player) {
        openKnowledgeAltarMode(player, KnowledgeAltarGUI.Mode.STUDY, null);
    }

    /** Open Knowledge Altar in a specific mode (no block context). */
    public void openKnowledgeAltarMode(Player player, KnowledgeAltarGUI.Mode mode) {
        openKnowledgeAltarMode(player, mode, null);
    }

    /** Open Knowledge Altar in a specific mode, with block context for bookshelf proximity. */
    public void openKnowledgeAltarMode(Player player, KnowledgeAltarGUI.Mode mode, Block block) {
        Location blockLoc = block != null ? block.getLocation() : null;
        Inventory inv = knowledgeAltarGUI.buildStudyInventory(player, mode);
        activeSessions.put(player.getUniqueId(), GUISession.knowledgeAltar(mode, blockLoc));
        guiTransitions.add(player.getUniqueId());
        player.openInventory(inv);
    }

    /** Open book craft list view at the given page. */
    public void openBookCraftList(Player player, int page, Block block) {
        Location blockLoc = block != null ? block.getLocation() : null;
        Inventory inv = knowledgeAltarGUI.buildBookCraftList(player, page);
        activeSessions.put(player.getUniqueId(), GUISession.bookCraftList(blockLoc, page));
        guiTransitions.add(player.getUniqueId());
        player.openInventory(inv);
    }

    /** Open book craft confirm view for a specific enchantment. */
    public void openBookCraftConfirm(Player player, String enchantKey, int enchantLevel, Location blockLoc, int listPage) {
        Inventory inv = knowledgeAltarGUI.buildBookCraftConfirm(player, enchantKey, enchantLevel);
        activeSessions.put(player.getUniqueId(), GUISession.bookCraftConfirm(blockLoc, listPage, enchantKey, enchantLevel));
        guiTransitions.add(player.getUniqueId());
        player.openInventory(inv);
    }

    // ─── Chisel ───

    public void openChisel(Player player, ItemStack targetItem) {
        Inventory inv = chiselGUI.buildChiselInventory(player, targetItem);
        if (inv == null) return;
        activeSessions.put(player.getUniqueId(), GUISession.chisel());
        player.openInventory(inv);
    }

    // ─── Smithing Enchant ───

    public void openSmithingEnchant(Player player, List<EnchantmentData> available,
                                     ItemStack targetItem, String essenceType, Material catalystMaterial) {
        Inventory inv = smithingEnchantGUI.buildEnchantInventory(player, available, targetItem,
                essenceType, catalystMaterial);
        activeSessions.put(player.getUniqueId(),
                GUISession.smithingEnchant(available, targetItem.clone(), essenceType, catalystMaterial));
        player.openInventory(inv);
    }

    // ─── Session Management ───

    public GUISession getSession(UUID playerId) {
        return activeSessions.get(playerId);
    }

    public void clearSession(UUID playerId) {
        activeSessions.remove(playerId);
    }

    /**
     * Returns true and clears the flag if the next close event is a GUI transition.
     * Called by the close handler to decide whether to clear the session.
     */
    public boolean consumeGuiTransition(UUID playerId) {
        return guiTransitions.remove(playerId);
    }

    public boolean hasActiveGUI(UUID playerId) {
        return activeSessions.containsKey(playerId);
    }

    public KnowledgeAltarGUI getKnowledgeAltarGUI() {
        return knowledgeAltarGUI;
    }

    public void closeAll() {
        for (UUID playerId : activeSessions.keySet()) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player != null) {
                player.closeInventory();
            }
        }
        activeSessions.clear();
    }

    // ─── Types ───

    public enum GUIType {
        CODEX,
        KNOWLEDGE_ALTAR,
        CHISEL,
        SMITHING_ENCHANT
    }

    /**
     * Immutable session state for an open custom GUI.
     */
    public static final class GUISession {
        private final GUIType type;
        private final KnowledgeAltarGUI.Mode altarMode;
        private final Location altarBlock;           // null if unknown (for bookshelf proximity)
        private final int bookCraftPage;             // current page in list view
        private final String bookCraftEnchantKey;    // null = list view; non-null = confirm view
        private final int bookCraftEnchantLevel;
        private final List<EnchantmentData> smithingOptions;
        private final ItemStack smithingTargetItem;
        private final String smithingEssenceType;
        private final Material smithingCatalyst;

        private GUISession(GUIType type, KnowledgeAltarGUI.Mode altarMode, Location altarBlock,
                           int bookCraftPage, String bookCraftEnchantKey, int bookCraftEnchantLevel,
                           List<EnchantmentData> smithingOptions, ItemStack smithingTargetItem,
                           String smithingEssenceType, Material smithingCatalyst) {
            this.type = type;
            this.altarMode = altarMode;
            this.altarBlock = altarBlock;
            this.bookCraftPage = bookCraftPage;
            this.bookCraftEnchantKey = bookCraftEnchantKey;
            this.bookCraftEnchantLevel = bookCraftEnchantLevel;
            this.smithingOptions = smithingOptions;
            this.smithingTargetItem = smithingTargetItem;
            this.smithingEssenceType = smithingEssenceType;
            this.smithingCatalyst = smithingCatalyst;
        }

        // ─── Factories ───

        static GUISession knowledgeAltar(KnowledgeAltarGUI.Mode mode, Location block) {
            return new GUISession(GUIType.KNOWLEDGE_ALTAR, mode, block, 0, null, 0, null, null, null, null);
        }

        static GUISession bookCraftList(Location block, int page) {
            return new GUISession(GUIType.KNOWLEDGE_ALTAR, KnowledgeAltarGUI.Mode.BOOK_CRAFT, block, page, null, 0, null, null, null, null);
        }

        static GUISession bookCraftConfirm(Location block, int listPage, String enchantKey, int enchantLevel) {
            return new GUISession(GUIType.KNOWLEDGE_ALTAR, KnowledgeAltarGUI.Mode.BOOK_CRAFT, block, listPage, enchantKey, enchantLevel, null, null, null, null);
        }

        static GUISession chisel() {
            return new GUISession(GUIType.CHISEL, null, null, 0, null, 0, null, null, null, null);
        }

        static GUISession smithingEnchant(List<EnchantmentData> options, ItemStack target,
                                           String essenceType, Material catalyst) {
            return new GUISession(GUIType.SMITHING_ENCHANT, null, null, 0, null, 0, options, target, essenceType, catalyst);
        }

        // ─── Accessors ───

        public GUIType type()                              { return type; }
        public KnowledgeAltarGUI.Mode altarMode()         { return altarMode != null ? altarMode : KnowledgeAltarGUI.Mode.STUDY; }
        public Location altarBlock()                       { return altarBlock; }
        public int bookCraftPage()                         { return bookCraftPage; }
        public boolean isBookCraftConfirmView()            { return bookCraftEnchantKey != null; }
        public String bookCraftEnchantKey()                { return bookCraftEnchantKey; }
        public int bookCraftEnchantLevel()                 { return bookCraftEnchantLevel; }
        public List<EnchantmentData> smithingOptions()     { return smithingOptions; }
        public ItemStack smithingTargetItem()              { return smithingTargetItem; }
        public String smithingEssenceType()                { return smithingEssenceType; }
        public Material smithingCatalyst()                 { return smithingCatalyst; }
    }
}
