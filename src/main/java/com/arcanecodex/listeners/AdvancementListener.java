package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.api.events.EnchantmentLearnedEvent;
import com.arcanecodex.api.events.ExperimentationEvent;
import com.arcanecodex.api.events.MaterialTransmutedEvent;
import com.arcanecodex.api.events.TemplateStudiedEvent;
import com.arcanecodex.enchanting.EnchantmentData;
import com.arcanecodex.transmutation.MaterialLadder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;

import java.util.Collection;

/**
 * Grants ArcaneCodex advancements in response to in-game actions.
 *
 * Advancements granted from outside this listener:
 *   - "surgical_extraction" — from ChiselListener
 *   - "forbidden_science"   — from SacrificeManager
 *   - "ultimate_sacrifice"  — from SacrificeManager
 *   - "dust_to_dust"        — from GrindstoneListener
 *   - "im_the_villager_now" — from KnowledgeAltarListener
 *   - "chaos_consumption"   — from ArcaneConsumableListener
 *   - "open_the_altar"     — from KnowledgeAltarListener
 */
public class AdvancementListener implements Listener {

    private final ArcaneCodex plugin;

    public AdvancementListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    // ─── Root: craft the Enchanter's Codex ───

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraftCodex(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getRecipe() instanceof ShapedRecipe recipe)) return;
        if (!recipe.getKey().equals(plugin.key("codex"))) return;

        plugin.getAdvancementManager().grant(player, "entrypoint");
        plugin.getAdvancementManager().grant(player, "root");
    }

    // ─── Blood and Ink: absorb first template ───
    // ─── Template Scholar: track each studied template ───

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTemplateStudied(TemplateStudiedEvent event) {
        Player player = event.getPlayer();
        plugin.getAdvancementManager().grant(player, "blood_and_ink");
        plugin.getAdvancementManager().grantCriterion(player, "template_scholar", event.getEnchantmentKey());
    }

    // ─── Empirical Sorcery: first successful experimentation ───

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExperimentation(ExperimentationEvent event) {
        if (!event.isSuccess()) return;
        plugin.getAdvancementManager().grant(event.getPlayer(), "empirical_sorcery");
    }

    // ─── Mending Arts + school progress + codex completion ───

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchantmentLearned(EnchantmentLearnedEvent event) {
        Player player = event.getPlayer();
        String enchantKey = event.getEnchantmentKey();

        if (enchantKey.equals("mending") && event.getLevel() >= 2) {
            plugin.getAdvancementManager().grant(player, "mending_arts");
        }

        // Award individual criterion on the school advancement (shows progress)
        EnchantmentData data = plugin.getEnchantmentRegistry().getEnchantment(enchantKey);
        if (data != null) {
            plugin.getAdvancementManager().grantCriterion(player, "school_" + data.essenceType(), enchantKey);
        }

        // Check complete codex
        checkCodexCompletion(player);
    }

    // ─── Material Alchemy + Tempered in Hellfire + Planned Obsolescence ───

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMaterialTransmuted(MaterialTransmutedEvent event) {
        Player player = event.getPlayer();
        plugin.getAdvancementManager().grant(player, "material_alchemy");

        ItemStack source = event.getSourceItem();
        ItemStack result = event.getResultItem();

        if (result != null && result.getType().name().contains("NETHERITE")) {
            plugin.getAdvancementManager().grant(player, "tempered_in_hellfire");
        }

        // Detect downgrade: result tier is lower than source tier
        if (source != null && result != null) {
            MaterialLadder ladder = plugin.getMaterialLadder();
            MaterialLadder.Tier sourceTier = ladder.getTier(source);
            MaterialLadder.Tier resultTier = ladder.getTier(result);
            if (sourceTier != null && resultTier != null
                    && resultTier.getIndex() < sourceTier.getIndex()) {
                plugin.getAdvancementManager().grant(player, "planned_obsolescence");
            }
        }
    }

    // ─── Template Collector: detect template pickup ───

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickupTemplate(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        ItemStack item = event.getItem().getItemStack();
        String enchantKey = plugin.getTemplateItem().getTemplateEnchantment(item);
        if (enchantKey != null) {
            plugin.getAdvancementManager().grant(player, "discover_a_template");
            plugin.getAdvancementManager().grantCriterion(player, "template_collector", enchantKey);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTakeTemplateFromContainer(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        // Only track items taken from a non-player inventory (chests, barrels, etc.)
        Inventory clicked = event.getClickedInventory();
        if (clicked == null || clicked.equals(player.getInventory())) return;

        ItemStack item = event.getCurrentItem();
        if (item == null) return;

        String enchantKey = plugin.getTemplateItem().getTemplateEnchantment(item);
        if (enchantKey != null) {
            plugin.getAdvancementManager().grant(player, "discover_a_template");
            plugin.getAdvancementManager().grantCriterion(player, "template_collector", enchantKey);
        }
    }

    // ─── Codex completion check ───

    private void checkCodexCompletion(Player player) {
        if (plugin.getAdvancementManager().hasGranted(player, "complete_codex")) return;

        Collection<EnchantmentData> all = plugin.getEnchantmentRegistry().getAllEnchantments();
        var codex = plugin.getCodexManager().getCodex(player);

        boolean trulyAll = all.stream().allMatch(e -> codex.knows(e.key()));
        if (trulyAll) {
            plugin.getAdvancementManager().grant(player, "complete_codex");
        }
    }
}
