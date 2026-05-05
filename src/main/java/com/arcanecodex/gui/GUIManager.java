package com.arcanecodex.gui;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.codex.CodexGUI;
import com.arcanecodex.enchanting.EnchantmentData;
import com.arcanecodex.ui.MenuFactory;
import com.arcanecodex.ui.MenuItems;
import com.arcanecodex.ui.UiSession;
import com.arcanecodex.ui.UiSessionStore;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.UUID;

/**
 * Central GUI lifecycle manager.
 *
 * Delegates inventory creation to the new ui library (MenuFactory, MenuItems, UiSessionStore).
 * Retains CodexGUI (book viewer, not a chest GUI).
 */
public class GUIManager {

    private final ArcaneCodex plugin;
    private final CodexGUI codexGUI;
    private final KnowledgeAltarGUI knowledgeAltarGUI;
    private final ChiselGUI chiselGUI;
    private final SmithingEnchantGUI smithingEnchantGUI;
    private final WaystoneSelectGUI waystoneSelectGUI;
    private final AnchorReferenceGUI anchorReferenceGUI;
    private final MenuFactory menuFactory;
    private final MenuItems menuItems;
    private final UiSessionStore sessionStore;

    public GUIManager(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.menuFactory = new MenuFactory();
        this.menuItems = new MenuItems(plugin);
        this.sessionStore = new UiSessionStore();
        this.codexGUI = new CodexGUI(plugin);
        this.knowledgeAltarGUI = new KnowledgeAltarGUI(plugin, menuFactory, menuItems);
        this.chiselGUI = new ChiselGUI(plugin, menuFactory, menuItems);
        this.smithingEnchantGUI = new SmithingEnchantGUI(plugin, menuFactory, menuItems);
        this.waystoneSelectGUI = new WaystoneSelectGUI(plugin, menuFactory, menuItems);
        this.anchorReferenceGUI = new AnchorReferenceGUI(menuFactory, menuItems);
    }

    // ─── Codex ───

    public void openCodex(Player player) {
        codexGUI.openFor(player);
    }

    public void updateCodexItem(Player player, ItemStack codexItem) {
        codexGUI.writePages(player, codexItem);
    }

    // ─── Knowledge Altar ───

    public void openKnowledgeAltar(Player player) {
        openKnowledgeAltarMode(player, KnowledgeAltarGUI.MODE_STUDY, null);
    }

    public void openKnowledgeAltarMode(Player player, String mode) {
        openKnowledgeAltarMode(player, mode, null);
    }

    public void openKnowledgeAltarMode(Player player, String mode, Block block) {
        Location blockLoc = block != null ? block.getLocation() : null;
        Inventory inv = knowledgeAltarGUI.buildStudyInventory(player, mode);

        UiSession session = sessionStore.session(player.getUniqueId());
        session.setAltarMode(mode);
        session.setAltarBlock(blockLoc);
        session.setSuppressCloseHandling(true);

        player.openInventory(inv);
    }

    public void openBookCraftList(Player player, int page, Block block) {
        Location blockLoc = block != null ? block.getLocation() : null;
        Inventory inv = knowledgeAltarGUI.buildBookCraftList(player, page);

        UiSession session = sessionStore.session(player.getUniqueId());
        session.setAltarMode(KnowledgeAltarGUI.MODE_BOOK_CRAFT);
        session.setAltarBlock(blockLoc);
        session.setBookCraftPage(page);
        session.setBookCraftEnchantKey(null);
        session.setSuppressCloseHandling(true);

        player.openInventory(inv);
    }

    public void openBookCraftConfirm(Player player, String enchantKey, int enchantLevel, Location blockLoc, int listPage) {
        Inventory inv = knowledgeAltarGUI.buildBookCraftConfirm(player, enchantKey, enchantLevel);

        UiSession session = sessionStore.session(player.getUniqueId());
        session.setAltarMode(KnowledgeAltarGUI.MODE_BOOK_CRAFT);
        session.setAltarBlock(blockLoc);
        session.setBookCraftPage(listPage);
        session.setBookCraftEnchantKey(enchantKey);
        session.setBookCraftEnchantLevel(enchantLevel);
        session.setSuppressCloseHandling(true);

        player.openInventory(inv);
    }

    // ─── Chisel ───

    public void openChisel(Player player, ItemStack targetItem) {
        Inventory inv = chiselGUI.buildChiselInventory(player, targetItem);
        if (inv == null) return;

        UiSession session = sessionStore.session(player.getUniqueId());
        session.setChiselTarget(targetItem);

        player.openInventory(inv);
    }

    // ─── Smithing Enchant ───

    public void openSmithingEnchant(Player player, List<EnchantmentData> available,
                                     ItemStack targetItem, String essenceType, Material catalystMaterial) {
        Inventory inv = smithingEnchantGUI.buildEnchantInventory(player, available, targetItem,
                essenceType, catalystMaterial);

        UiSession session = sessionStore.session(player.getUniqueId());
        session.setSmithingOptions(available);
        session.setSmithingTargetItem(targetItem.clone());
        session.setSmithingEssenceType(essenceType);
        session.setSmithingCatalyst(catalystMaterial);

        player.openInventory(inv);
    }

    // ─── Teleport / Reference ───

    public void openWaystoneSelect(Player player, String mode) {
        openWaystoneSelect(player, mode, 0, null);
    }

    public void openWaystoneSelect(Player player, String mode, int page) {
        openWaystoneSelect(player, mode, page, null);
    }

    public void openWaystoneSelect(Player player, String mode, int page, String currentWaystoneKey) {
        player.openInventory(waystoneSelectGUI.build(player, mode, page, currentWaystoneKey));
    }

    public void openAnchorReference(Player player) {
        player.openInventory(anchorReferenceGUI.buildAnchors());
    }

    public void openAnchorGrammar(Player player) {
        player.openInventory(anchorReferenceGUI.buildGrammar());
    }

    // ─── Accessors ───

    public MenuFactory getMenuFactory() {
        return menuFactory;
    }

    public MenuItems getMenuItems() {
        return menuItems;
    }

    public UiSessionStore getSessionStore() {
        return sessionStore;
    }

    public KnowledgeAltarGUI getKnowledgeAltarGUI() {
        return knowledgeAltarGUI;
    }

    public void closeAll() {
        for (UUID playerId : sessionStore.playerIds()) {
            Player player = plugin.getServer().getPlayer(playerId);
            if (player != null) {
                player.closeInventory();
            }
        }
    }
}
