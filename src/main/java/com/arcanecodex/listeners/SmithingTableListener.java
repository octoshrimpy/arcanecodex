package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.codex.PlayerCodex;
import com.arcanecodex.enchanting.EnchantmentData;
import com.arcanecodex.enchanting.EssenceDust;
import com.arcanecodex.enchanting.TemplateItem;
import com.arcanecodex.ui.ArcaneMenuHolder;
import com.arcanecodex.ui.MenuItems;
import com.arcanecodex.ui.MenuType;
import com.arcanecodex.ui.UiSession;
import com.arcanecodex.transmutation.TransmuteHandler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.SmithingInventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Handles the smithing table's dual-purpose functionality:
 *
 * FLOW 1 — ENCHANTING (left slot = Essence Dust)
 * FLOW 2 — TRANSMUTATION (left slot = Upgrade/Downgrade Template)
 * FLOW 3 — TEMPLATE ENCHANTING (left slot = Enchantment Template)
 * FLOW 4 — VANILLA
 */
public class SmithingTableListener implements Listener {

    private final ArcaneCodex plugin;
    private final TransmuteHandler transmuteHandler;

    /** Caches available enchantments for the current smithing setup per player */
    private final Map<UUID, List<EnchantmentData>> availableEnchantments = new HashMap<>();

    /** Caches last-seen smithing state (essence type, catalyst, target item) */
    private final Map<UUID, SmithingState> smithingStates = new HashMap<>();

    public SmithingTableListener(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.transmuteHandler = new TransmuteHandler(plugin);
    }

    private MenuItems menuItems() {
        return plugin.getGuiManager().getMenuItems();
    }

    /**
     * Prepare the smithing table result based on what's in the slots.
     */
    @EventHandler
    public void onPrepareSmithing(PrepareSmithingEvent event) {
        SmithingInventory inv = event.getInventory();
        if (!(event.getView().getPlayer() instanceof Player player)) return;

        ItemStack leftSlot   = inv.getItem(0);
        ItemStack middleSlot = inv.getItem(1);
        ItemStack rightSlot  = inv.getItem(2);

        if (leftSlot == null || middleSlot == null || rightSlot == null) {
            availableEnchantments.remove(player.getUniqueId());
            smithingStates.remove(player.getUniqueId());
            return;
        }

        EssenceDust essenceDust = plugin.getEssenceDust();

        // FLOW 1: Enchanting
        if (essenceDust.isEssenceDust(leftSlot)) {
            handleEnchantingPreview(event, player, leftSlot, middleSlot, rightSlot);
            return;
        }

        // FLOW 2: Transmutation
        if (transmuteHandler.isUpgradeTemplate(leftSlot) || transmuteHandler.isDowngradeTemplate(leftSlot)) {
            handleTransmutationPreview(event, player, leftSlot, middleSlot, rightSlot, transmuteHandler);
            return;
        }

        // FLOW 3: Template-based enchanting
        if (plugin.getTemplateItem().isTemplate(leftSlot)) {
            handleTemplatePreview(event, player, leftSlot, middleSlot, rightSlot);
            return;
        }

        // FLOW 4: Vanilla
        availableEnchantments.remove(player.getUniqueId());
        smithingStates.remove(player.getUniqueId());

        if (leftSlot.getType() == Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE
                && rightSlot.getType() != Material.NETHERITE_INGOT) {
            event.setResult(null);
        }
    }

    private void handleEnchantingPreview(PrepareSmithingEvent event, Player player,
                                          ItemStack essence, ItemStack targetItem, ItemStack catalyst) {
        if (!player.hasPermission("arcanecodex.use")) {
            player.sendActionBar(Component.text("You lack the knowledge to enchant here", NamedTextColor.RED));
            return;
        }

        String essenceType = plugin.getEssenceDust().getEssenceType(essence);
        if (essenceType == null) return;

        int catalystMaxLevel = getCatalystMaxLevel(catalyst.getType());
        if (catalystMaxLevel <= 0) return;

        PlayerCodex codex = plugin.getCodexManager().getCodex(player);
        List<EnchantmentData> compatible = buildCompatibleList(player, codex, essenceType,
                catalystMaxLevel, targetItem);

        availableEnchantments.put(player.getUniqueId(), compatible);
        smithingStates.put(player.getUniqueId(),
                new SmithingState(essenceType, catalyst.getType(), targetItem.clone()));

        if (compatible.isEmpty()) {
            event.setResult(null);
            return;
        }

        EnchantmentData first = compatible.get(0);
        int level = Math.min(codex.getKnownLevel(first.key()), catalystMaxLevel);

        ItemStack preview = targetItem.clone();
        Enchantment enchant = Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(first.key()));
        if (enchant != null) {
            preview.addUnsafeEnchantment(enchant, level);
        }
        event.setResult(preview);

        player.sendActionBar(Component.text(
                "Click result to choose enchantment (" + compatible.size() + " available)",
                NamedTextColor.GREEN));
    }

    private void handleTemplatePreview(PrepareSmithingEvent event, Player player,
                                        ItemStack template, ItemStack targetItem, ItemStack catalyst) {
        if (!player.hasPermission("arcanecodex.use")) {
            player.sendActionBar(Component.text("You lack the knowledge to enchant here", NamedTextColor.RED));
            return;
        }

        TemplateItem templateManager = plugin.getTemplateItem();
        String enchantKey = templateManager.getTemplateEnchantment(template);
        int templateLevel = templateManager.getTemplateLevel(template);
        if (enchantKey == null || templateLevel <= 0) return;

        int catalystMaxLevel = getCatalystMaxLevel(catalyst.getType());
        if (catalystMaxLevel <= 0 || catalystMaxLevel < templateLevel) {
            player.sendActionBar(Component.text(
                    "Tier Gem too weak for this template level", NamedTextColor.RED));
            event.setResult(null);
            return;
        }

        Enchantment enchant = Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(enchantKey));
        if (enchant == null) return;

        ItemStack preview = targetItem.clone();
        preview.addUnsafeEnchantment(enchant, templateLevel);
        event.setResult(preview);

        EnchantmentData data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
        String displayName = data != null ? data.displayName() : enchantKey;
        player.sendActionBar(Component.text(
                "Apply " + displayName + " " +
                com.arcanecodex.commands.CodexCommand.toRoman(templateLevel),
                NamedTextColor.GREEN));
    }

    private void handleTransmutationPreview(PrepareSmithingEvent event, Player player,
                                             ItemStack template, ItemStack sourceItem,
                                             ItemStack targetMaterial, TransmuteHandler handler) {
        if (!player.hasPermission("arcanecodex.transmute")) return;

        boolean isUpgrade = transmuteHandler.isUpgradeTemplate(template);
        ItemStack result = transmuteHandler.transmute(sourceItem, isUpgrade, targetMaterial.getType());
        if (result != null) {
            event.setResult(result);
        } else {
            event.setResult(null);
        }
    }

    /**
     * Handle clicks in the smithing table.
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory() instanceof SmithingInventory)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getRawSlot() != 3) return;

        ItemStack leftSlot = event.getInventory().getItem(0);
        if (leftSlot == null) return;

        // Enchanting flow: open GUI
        if (plugin.getEssenceDust().isEssenceDust(leftSlot)) {
            List<EnchantmentData> available = availableEnchantments.get(player.getUniqueId());
            SmithingState state = smithingStates.get(player.getUniqueId());

            if (available == null || available.isEmpty() || state == null) return;

            event.setCancelled(true);
            plugin.getGuiManager().openSmithingEnchant(player, available,
                    state.targetItem(), state.essenceType(), state.catalystMat());
        }
        // Template flow
        else if (plugin.getTemplateItem().isTemplate(leftSlot)) {
            // Vanilla handles the craft
        }
        // Transmutation flow
        else {
            ItemStack middle = event.getInventory().getItem(1);
            ItemStack rightSlot = event.getInventory().getItem(2);
            ItemStack result = event.getCurrentItem();

            if (transmuteHandler.isUpgradeTemplate(leftSlot) || transmuteHandler.isDowngradeTemplate(leftSlot)) {
                if (middle == null || rightSlot == null || result == null || result.getType().isAir()) {
                    event.setCancelled(true);
                    return;
                }
                boolean isUpgrade = transmuteHandler.isUpgradeTemplate(leftSlot);
                ItemStack validated = transmuteHandler.transmute(middle, isUpgrade, rightSlot.getType());
                if (validated == null) {
                    event.setCancelled(true);
                    return;
                }
                plugin.getServer().getScheduler().runTask(plugin, () ->
                        plugin.getApiImpl().fireMaterialTransmuted(player, middle, result));
            }
        }
    }

    /**
     * Handle clicks in the SmithingEnchantGUI.
     */
    @EventHandler
    public void onSmithingGUIClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof ArcaneMenuHolder holder)) return;
        if (holder.menuType() != MenuType.SMITHING_ENCHANT) return;

        event.setCancelled(true);

        String action = menuItems().action(event.getCurrentItem());
        if (action == null) return;

        switch (action) {
            case "cancel" -> player.closeInventory();
            case "apply" -> {
                String enchantKey = menuItems().id(event.getCurrentItem());
                if (enchantKey == null) return;

                UiSession session = plugin.getGuiManager().getSessionStore().session(player.getUniqueId());
                List<EnchantmentData> options = session.smithingOptions();
                if (options == null) return;

                EnchantmentData selected = options.stream()
                        .filter(e -> e.key().equals(enchantKey))
                        .findFirst().orElse(null);
                if (selected == null) return;

                applyEnchantmentFromGUI(player, session, selected);
            }
        }
    }

    /**
     * Apply the selected enchantment after the GUI selection.
     */
    private void applyEnchantmentFromGUI(Player player, UiSession session, EnchantmentData selected) {
        PlayerCodex codex = plugin.getCodexManager().getCodex(player);
        String essenceType = session.smithingEssenceType();
        Material catalystMat = session.smithingCatalyst();
        ItemStack targetItem = session.smithingTargetItem();

        int catalystMaxLevel = getCatalystMaxLevel(catalystMat);
        int level = Math.min(codex.getKnownLevel(selected.key()), catalystMaxLevel);
        int essenceCost = level * plugin.getConfigManager().getEssencePerLevel();

        int enderCost = 0;
        if ("mending".equals(selected.key()) && level == 2) {
            enderCost = plugin.getConfigManager().getMending2ExtraEnderEssence();
        }

        int targetSlot = findItem(player, targetItem);
        if (targetSlot < 0) {
            player.sendActionBar(Component.text("Item not found in inventory.", NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        int essenceAvailable = countMaterial(player, Material.GLOWSTONE_DUST, essenceType);
        if (essenceAvailable < essenceCost) {
            player.sendActionBar(Component.text(
                    "Not enough " + essenceType + " essence. Need " + essenceCost + ", have " + essenceAvailable + ".",
                    NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        if (!hasMaterial(player, catalystMat, 1)) {
            player.sendActionBar(Component.text(
                    "Missing Tier Gem: " + catalystFriendlyName(catalystMat) + ".",
                    NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        if (enderCost > 0 && countMaterial(player, Material.GLOWSTONE_DUST, "ender") < enderCost) {
            player.sendActionBar(Component.text(
                    "Mending II requires " + enderCost + " Ender Essence.", NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        ItemStack enchantedItem = player.getInventory().getItem(targetSlot).clone();
        Enchantment enchant = Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(selected.key()));
        if (enchant == null) {
            player.sendActionBar(Component.text("Unknown enchantment: " + selected.key(), NamedTextColor.RED));
            player.closeInventory();
            return;
        }
        enchantedItem.addUnsafeEnchantment(enchant, level);

        removeEssence(player, essenceCost, essenceType);
        removeMaterial(player, catalystMat, 1);
        if (enderCost > 0) removeEssence(player, enderCost, "ender");
        player.getInventory().setItem(targetSlot, enchantedItem);

        plugin.getApiImpl().fireEnchantmentApplied(player, selected.key(), level, enchantedItem);
        plugin.getCodexManager().saveCodex(player);

        player.sendActionBar(Component.text(
                "Applied: " + selected.displayName() + " " +
                        com.arcanecodex.commands.CodexCommand.toRoman(level) + "!",
                NamedTextColor.GREEN));
        player.playSound(player.getLocation(),
                org.bukkit.Sound.BLOCK_SMITHING_TABLE_USE, 1.0f, 1.0f);

        player.closeInventory();
    }

    /**
     * Clean up state when smithing table or GUI is closed.
     */
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;

        // Clean up smithing enchant GUI session
        if (event.getInventory().getHolder() instanceof ArcaneMenuHolder holder
                && holder.menuType() == MenuType.SMITHING_ENCHANT) {
            plugin.getGuiManager().getSessionStore().clear(player.getUniqueId());
        }

        // Clear smithing table state
        if (event.getInventory() instanceof SmithingInventory) {
            availableEnchantments.remove(player.getUniqueId());
            smithingStates.remove(player.getUniqueId());
        }
    }

    // ─── Helpers ───

    private List<EnchantmentData> buildCompatibleList(Player player, PlayerCodex codex,
                                                       String essenceType, int catalystMaxLevel,
                                                       ItemStack targetItem) {
        List<EnchantmentData> compatible = new ArrayList<>();
        boolean isGold = plugin.getMaterialTrait().hasTrait(targetItem, "lustrous");

        Map<String, Integer> currentEnchants = new HashMap<>();
        for (var entry : targetItem.getEnchantments().entrySet()) {
            currentEnchants.put(entry.getKey().getKey().getKey(), entry.getValue());
        }

        int existingCount = targetItem.getEnchantments().size();
        int maxEnchants = isGold ? Integer.MAX_VALUE : getEnchantLimit(targetItem);

        for (EnchantmentData data : plugin.getEnchantmentRegistry().getByEssenceType(essenceType)) {
            if (!codex.knows(data.key())) continue;

            int knownLevel = codex.getKnownLevel(data.key());
            int applicable = Math.min(knownLevel, catalystMaxLevel);
            if (applicable <= 0) continue;

            boolean hasConflict = false;
            for (String existing : currentEnchants.keySet()) {
                if (plugin.getEnchantmentRegistry().doConflict(data.key(), existing)) {
                    hasConflict = true;
                    break;
                }
            }
            if (hasConflict) continue;

            if (targetItem.getEnchantmentLevel(
                    Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(data.key()))) >= applicable) continue;

            if (data.isProtectionEnchantment()) {
                double budget = plugin.getEnchantmentRegistry().calculateProtectionBudget(currentEnchants);
                if (budget + data.protectionPointsAt(applicable) > 5.0) continue;
            }

            if (!isGold && existingCount >= maxEnchants) continue;

            compatible.add(data);
        }

        return compatible;
    }

    private int getEnchantLimit(ItemStack item) {
        return 10;
    }

    private int getCatalystMaxLevel(Material material) {
        return switch (material) {
            case LAPIS_LAZULI   -> plugin.getConfigManager().getCatalystMaxLevel("lapis");
            case LAPIS_BLOCK    -> plugin.getConfigManager().getCatalystMaxLevel("lapis_block");
            case AMETHYST_BLOCK -> plugin.getConfigManager().getCatalystMaxLevel("amethyst_block");
            case EMERALD_BLOCK  -> plugin.getConfigManager().getCatalystMaxLevel("emerald_block");
            case DIAMOND_BLOCK  -> plugin.getConfigManager().getCatalystMaxLevel("diamond_block");
            case NETHER_STAR    -> 99;
            default             -> 0;
        };
    }

    private int findItem(Player player, ItemStack target) {
        var contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack slot = contents[i];
            if (slot == null || slot.getType() != target.getType()) continue;
            return i;
        }
        return -1;
    }

    private int countMaterial(Player player, Material mat, String essenceType) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null || item.getType() != mat) continue;
            if (essenceType != null) {
                String type = plugin.getEssenceDust().getEssenceType(item);
                if (!essenceType.equals(type)) continue;
            }
            count += item.getAmount();
        }
        return count;
    }

    private boolean hasMaterial(Player player, Material mat, int amount) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == mat) count += item.getAmount();
        }
        return count >= amount;
    }

    private void removeEssence(Player player, int amount, String essenceType) {
        int remaining = amount;
        var contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (item == null || item.getType() != Material.GLOWSTONE_DUST) continue;
            if (!essenceType.equals(plugin.getEssenceDust().getEssenceType(item))) continue;

            int toRemove = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - toRemove);
            remaining -= toRemove;
        }
    }

    private void removeMaterial(Player player, Material mat, int amount) {
        player.getInventory().removeItem(new ItemStack(mat, amount));
    }

    // ─── State Record ───

    private String catalystFriendlyName(Material material) {
        return switch (material) {
            case LAPIS_LAZULI   -> "Lapis Lazuli";
            case LAPIS_BLOCK    -> "Lapis Block";
            case AMETHYST_BLOCK -> "Amethyst Block";
            case EMERALD_BLOCK  -> "Emerald Block";
            case DIAMOND_BLOCK  -> "Diamond Block";
            case NETHER_STAR    -> "Nether Star";
            default             -> material.name().toLowerCase().replace("_", " ");
        };
    }

    private record SmithingState(String essenceType, Material catalystMat, ItemStack targetItem) {}
}
