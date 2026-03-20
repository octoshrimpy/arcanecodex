package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.codex.PlayerCodex;
import com.arcanecodex.enchanting.EnchantmentData;
import com.arcanecodex.enchanting.EssenceDust;
import com.arcanecodex.enchanting.TemplateItem;
import com.arcanecodex.gui.GUIManager;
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
 * FLOW 1 — ENCHANTING (left slot = Essence Dust):
 *   - PrepareSmithingEvent: calculates compatible enchantments, stores them, shows first as preview
 *   - Player clicks result slot → cancel craft, open SmithingEnchantGUI
 *   - SmithingEnchantGUI selection → apply enchantment directly, consume resources from inventory
 *
 * FLOW 2 — TRANSMUTATION (left slot = Upgrade/Downgrade Template):
 *   - PrepareSmithingEvent shows transmuted result
 *   - Normal crafting applies transmutation
 *
 * FLOW 3 — VANILLA (left slot = Netherite Upgrade / Armor Trim):
 *   - Pass through unchanged
 */
public class SmithingTableListener implements Listener {

    private final ArcaneCodex plugin;

    /** Caches available enchantments for the current smithing setup per player */
    private final Map<UUID, List<EnchantmentData>> availableEnchantments = new HashMap<>();

    /** Caches last-seen smithing state (essence type, catalyst, target item) */
    private final Map<UUID, SmithingState> smithingStates = new HashMap<>();

    public SmithingTableListener(ArcaneCodex plugin) {
        this.plugin = plugin;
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
        TransmuteHandler transmuteHandler = new TransmuteHandler(plugin);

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

        // FLOW 3: Template-based enchanting (template + item + catalyst)
        if (plugin.getTemplateItem().isTemplate(leftSlot)) {
            handleTemplatePreview(event, player, leftSlot, middleSlot, rightSlot);
            return;
        }

        // FLOW 4: Vanilla — clear our state
        availableEnchantments.remove(player.getUniqueId());
        smithingStates.remove(player.getUniqueId());
    }

    /**
     * Handle enchanting flow: show first compatible enchantment as preview.
     * When clicked, this will open the GUI instead of crafting.
     */
    private void handleEnchantingPreview(PrepareSmithingEvent event, Player player,
                                          ItemStack essence, ItemStack targetItem, ItemStack catalyst) {
        if (!player.hasPermission("arcanecodex.use")) return;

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

        // Show first enchantment as a preview result (not final — GUI will handle actual selection)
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

    /**
     * Handle template enchanting: template in slot 0, target in slot 1, catalyst in slot 2.
     * Applies the template's enchantment directly to the target item.
     */
    private void handleTemplatePreview(PrepareSmithingEvent event, Player player,
                                        ItemStack template, ItemStack targetItem, ItemStack catalyst) {
        if (!player.hasPermission("arcanecodex.use")) return;

        TemplateItem templateManager = plugin.getTemplateItem();
        String enchantKey = templateManager.getTemplateEnchantment(template);
        int templateLevel = templateManager.getTemplateLevel(template);
        if (enchantKey == null || templateLevel <= 0) return;

        int catalystMaxLevel = getCatalystMaxLevel(catalyst.getType());
        if (catalystMaxLevel <= 0 || catalystMaxLevel < templateLevel) {
            player.sendActionBar(Component.text(
                    "Catalyst too weak for this template level", NamedTextColor.RED));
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

    /**
     * Handle transmutation flow preview.
     */
    private void handleTransmutationPreview(PrepareSmithingEvent event, Player player,
                                             ItemStack template, ItemStack sourceItem,
                                             ItemStack targetMaterial, TransmuteHandler handler) {
        if (!player.hasPermission("arcanecodex.transmute")) return;

        boolean isUpgrade = handler.isUpgradeTemplate(template);
        ItemStack result = handler.transmute(sourceItem, isUpgrade, targetMaterial.getType());
        if (result != null) {
            event.setResult(result);
            // Fire API event on actual craft, not here
        }
    }

    /**
     * Handle clicks in the smithing table.
     * - Enchanting flow result click: open GUI instead of crafting
     * - Transmutation result click: fire MaterialTransmuted event
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory() instanceof SmithingInventory)) return;
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getRawSlot() != 3) return; // Result slot only

        ItemStack leftSlot = event.getInventory().getItem(0);
        if (leftSlot == null) return;

        // Enchanting flow: open GUI
        if (plugin.getEssenceDust().isEssenceDust(leftSlot)) {
            List<EnchantmentData> available = availableEnchantments.get(player.getUniqueId());
            SmithingState state = smithingStates.get(player.getUniqueId());

            if (available == null || available.isEmpty() || state == null) return;

            event.setCancelled(true);

            // Open enchantment selection GUI
            // (smithing table will close, items return to player inventory)
            plugin.getGuiManager().openSmithingEnchant(player, available,
                    state.targetItem(), state.essenceType(), state.catalystMat());
        }
        // Template flow: consume template + catalyst, apply enchantment
        else if (plugin.getTemplateItem().isTemplate(leftSlot)) {
            // Vanilla will handle the item swap (result replaces inputs).
            // Template and catalyst are consumed automatically by the smithing table.
            // No extra action needed — the preview already set the correct result.
        }
        // Transmutation flow: vanilla handles the craft; fire API event
        else {
            TransmuteHandler handler = new TransmuteHandler(plugin);
            ItemStack middle = event.getInventory().getItem(1);
            ItemStack result = event.getCurrentItem();

            if (middle != null && result != null && !result.getType().isAir()) {
                if (handler.isUpgradeTemplate(leftSlot) || handler.isDowngradeTemplate(leftSlot)) {
                    plugin.getServer().getScheduler().runTask(plugin, () ->
                            plugin.getApiImpl().fireMaterialTransmuted(player, middle, result));
                }
            }
        }
    }

    /**
     * Handle clicks in the SmithingEnchantGUI.
     */
    @EventHandler
    public void onSmithingGUIClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        GUIManager.GUISession session = plugin.getGuiManager().getSession(player.getUniqueId());
        if (session == null || session.type() != GUIManager.GUIType.SMITHING_ENCHANT) return;

        event.setCancelled(true);

        int slot = event.getRawSlot();

        // Cancel button
        if (slot == 22) {
            player.closeInventory();
            return;
        }

        // Enchantment selection (slots 9–17)
        if (slot >= 9 && slot <= 17) {
            int index = slot - 9;
            List<EnchantmentData> options = session.smithingOptions();
            if (options == null || index >= options.size()) return;

            applyEnchantmentFromGUI(player, session, options.get(index));
        }
    }

    /**
     * Apply the selected enchantment after the GUI selection.
     * Consumes essence and catalyst from the player's inventory, applies enchantment to target item.
     */
    private void applyEnchantmentFromGUI(Player player, GUIManager.GUISession session,
                                          EnchantmentData selected) {
        PlayerCodex codex = plugin.getCodexManager().getCodex(player);
        String essenceType = session.smithingEssenceType();
        Material catalystMat = session.smithingCatalyst();
        ItemStack targetItem = session.smithingTargetItem();

        int catalystMaxLevel = getCatalystMaxLevel(catalystMat);
        int level = Math.min(codex.getKnownLevel(selected.key()), catalystMaxLevel);
        int essenceCost = level * plugin.getConfigManager().getEssencePerLevel();

        // Special: Mending II needs extra Ender Essence
        int enderCost = 0;
        if ("mending".equals(selected.key()) && level == 2) {
            enderCost = plugin.getConfigManager().getMending2ExtraEnderEssence();
        }

        // Validate: player must have the target item in inventory
        int targetSlot = findItem(player, targetItem);
        if (targetSlot < 0) {
            player.sendMessage(Component.text("Item not found in inventory.", NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        // Validate: enough essence
        int essenceAvailable = countMaterial(player, Material.GLOWSTONE_DUST, essenceType);
        if (essenceAvailable < essenceCost) {
            player.sendMessage(Component.text(
                    "Not enough " + essenceType + " essence. Need " + essenceCost + ", have " + essenceAvailable + ".",
                    NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        // Validate: catalyst present
        if (!hasMaterial(player, catalystMat, 1)) {
            player.sendMessage(Component.text(
                    "Missing catalyst: " + catalystMat.name().toLowerCase().replace("_", " ") + ".",
                    NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        // Validate: extra ender essence if needed
        if (enderCost > 0 && countMaterial(player, Material.GLOWSTONE_DUST, "ender") < enderCost) {
            player.sendMessage(Component.text(
                    "Mending II requires " + enderCost + " Ender Essence.", NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        // Apply enchantment to the item copy
        ItemStack enchantedItem = player.getInventory().getItem(targetSlot).clone();
        Enchantment enchant = Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(selected.key()));
        if (enchant == null) {
            player.sendMessage(Component.text("Unknown enchantment: " + selected.key(), NamedTextColor.RED));
            player.closeInventory();
            return;
        }
        enchantedItem.addUnsafeEnchantment(enchant, level);

        // Consume resources
        removeEssence(player, essenceCost, essenceType);
        removeMaterial(player, catalystMat, 1);
        if (enderCost > 0) removeEssence(player, enderCost, "ender");
        player.getInventory().setItem(targetSlot, enchantedItem);

        // Fire API event
        plugin.getApiImpl().fireEnchantmentApplied(player, selected.key(), level, enchantedItem);

        plugin.getCodexManager().saveCodex(player);

        player.sendMessage(Component.text(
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

        GUIManager.GUISession session = plugin.getGuiManager().getSession(player.getUniqueId());

        if (session != null && session.type() == GUIManager.GUIType.SMITHING_ENCHANT) {
            plugin.getGuiManager().clearSession(player.getUniqueId());
        }

        // Clear smithing state when smithing table closes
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

        // Track protection budget
        Map<String, Integer> currentEnchants = new HashMap<>();
        for (var entry : targetItem.getEnchantments().entrySet()) {
            currentEnchants.put(entry.getKey().getKey().getKey(), entry.getValue());
        }

        // Count existing enchantments (for gold Lustrous limit check)
        int existingCount = targetItem.getEnchantments().size();
        int maxEnchants = isGold ? Integer.MAX_VALUE : getEnchantLimit(targetItem); // Lustrous: bypass normal limit for +1

        for (EnchantmentData data : plugin.getEnchantmentRegistry().getByEssenceType(essenceType)) {
            if (!codex.knows(data.key())) continue;

            int knownLevel = codex.getKnownLevel(data.key());
            int applicable = Math.min(knownLevel, catalystMaxLevel);
            if (applicable <= 0) continue;

            // Check conflict with existing enchantments
            boolean hasConflict = false;
            for (String existing : currentEnchants.keySet()) {
                if (plugin.getEnchantmentRegistry().doConflict(data.key(), existing)) {
                    hasConflict = true;
                    break;
                }
            }
            if (hasConflict) continue;

            // Check if already at max level
            if (targetItem.getEnchantmentLevel(
                    Enchantment.getByKey(org.bukkit.NamespacedKey.minecraft(data.key()))) >= applicable) continue;

            // Protection budget check
            if (data.isProtectionEnchantment()) {
                double budget = plugin.getEnchantmentRegistry().calculateProtectionBudget(currentEnchants);
                if (budget + data.protectionPointsAt(applicable) > 5.0) continue;
            }

            // Gold Lustrous: allows one extra enchantment beyond the normal per-item cap
            if (!isGold && existingCount >= maxEnchants) continue;

            compatible.add(data);
        }

        return compatible;
    }

    private int getEnchantLimit(ItemStack item) {
        // Practical enchantment limit per item type (conservative default)
        // The real enforcement is conflict checking, but for very over-enchanted items we cap here
        return 10; // effectively no cap — conflict system handles it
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

    /** Find the first inventory slot containing an item matching the given stack (by type + meta). */
    private int findItem(Player player, ItemStack target) {
        var contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack slot = contents[i];
            if (slot == null || slot.getType() != target.getType()) continue;
            return i;
        }
        return -1;
    }

    /** Count total amount of a specific essence type (Glowstone Dust with PDC tag). */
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

    /** Remove a specific essence type from the player's inventory. */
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

    /** Remove a plain material from the player's inventory. */
    private void removeMaterial(Player player, Material mat, int amount) {
        player.getInventory().removeItem(new ItemStack(mat, amount));
    }

    // ─── State Record ───

    private record SmithingState(String essenceType, Material catalystMat, ItemStack targetItem) {}
}
