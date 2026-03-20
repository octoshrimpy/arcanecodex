package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.transmutation.MaterialTrait;
import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Implements passive material trait effects during gameplay.
 *
 * Trait effects:
 *
 * ABUNDANT (Wood/Leather):
 *   - Anvil repair costs 0 levels (intercepted at PrepareAnvilEvent)
 *
 * STURDY (Stone/Chain):
 *   - 10% chance to negate durability damage (PlayerItemDamageEvent)
 *
 * CONDUCTIVE (Copper):
 *   - Channeling effect on all copper weapons (EntityDamageByEntityEvent)
 *   - TODO: Lightning strike on hit during thunderstorms
 *
 * RELIABLE (Iron):
 *   - No effect — baseline material
 *
 * LUSTROUS (Gold):
 *   - Enforcement of +1 enchantment slot is handled in SmithingTableListener
 *   - No passive listener effect needed
 *
 * PRISMATIC (Diamond):
 *   - +10% XP from all sources (PlayerExpChangeEvent)
 *
 * UNYIELDING (Netherite):
 *   - Fire/lava immunity already exists in vanilla
 *   - Knockback resistance is applied via AttributeModifiers at transmutation time
 *
 * Mob Essence Drops:
 *   - Hostile mob death → chance to drop Essence Dust (EntityDeathEvent)
 */
public class MaterialTraitListener implements Listener {

    private final ArcaneCodex plugin;

    public MaterialTraitListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    // ─── STURDY: Durability damage reduction ───

    /**
     * Stone/Chain items with the Sturdy trait have a 10% chance to negate durability damage.
     */
    @EventHandler
    public void onItemDamage(PlayerItemDamageEvent event) {
        if (!plugin.getConfigManager().isMaterialTraitsEnabled()) return;

        ItemStack item = event.getItem();
        MaterialTrait traits = plugin.getMaterialTrait();

        if (traits.hasTrait(item, "sturdy")) {
            double reductionChance = plugin.getConfigManager()
                    .getAnvilRepairCost(); // TODO: Use proper config for sturdy %
            // Use the configured 10% reduction
            if (Math.random() < 0.10) {
                event.setCancelled(true);
            }
        }
    }

    // ─── ABUNDANT: Free anvil repair ───

    /**
     * Wood/Leather items with Abundant trait have 0 repair cost at the anvil.
     */
    @EventHandler
    public void onPrepareAnvilForTrait(PrepareAnvilEvent event) {
        if (!plugin.getConfigManager().isMaterialTraitsEnabled()) return;

        ItemStack first = event.getInventory().getItem(0);
        if (first == null) return;

        MaterialTrait traits = plugin.getMaterialTrait();
        if (traits.hasTrait(first, "abundant")) {
            // Override repair cost to 0
            event.getInventory().setRepairCost(0);
        }
    }

    // ─── PRISMATIC: XP bonus ───

    /**
     * Players with Prismatic (Diamond) gear get +10% XP from all sources.
     */
    @EventHandler
    public void onExpChange(PlayerExpChangeEvent event) {
        if (!plugin.getConfigManager().isMaterialTraitsEnabled()) return;
        if (event.getAmount() <= 0) return;

        Player player = event.getPlayer();
        MaterialTrait traits = plugin.getMaterialTrait();

        // Check all equipped items for Prismatic trait
        int prismaticCount = 0;
        for (ItemStack equipped : player.getInventory().getArmorContents()) {
            if (equipped != null && traits.hasTrait(equipped, "prismatic")) {
                prismaticCount++;
            }
        }
        // Also check main hand
        ItemStack mainHand = player.getInventory().getItemInMainHand();
        if (traits.hasTrait(mainHand, "prismatic")) {
            prismaticCount++;
        }

        if (prismaticCount > 0) {
            double bonusPercent = 0.10; // 10% per piece — TODO: make configurable
            double multiplier = 1.0 + (bonusPercent * prismaticCount);
            int newAmount = (int) Math.round(event.getAmount() * multiplier);
            event.setAmount(Math.max(event.getAmount(), newAmount)); // Never reduce XP
        }
    }

    // ─── CONDUCTIVE: Channeling on copper weapons ───

    /**
     * Copper weapons with the Conductive trait trigger lightning during thunderstorms.
     */
    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!plugin.getConfigManager().isMaterialTraitsEnabled()) return;
        if (!(event.getDamager() instanceof Player player)) return;

        MaterialTrait traits = plugin.getMaterialTrait();
        ItemStack weapon = player.getInventory().getItemInMainHand();

        if (!traits.hasTrait(weapon, "conductive")) return;
        if (!player.getWorld().isThundering()) return;

        // Strike lightning at the damaged entity's location
        if (event.getEntity() instanceof LivingEntity target) {
            target.getWorld().strikeLightning(target.getLocation());
        }
    }

    // ─── MOB ESSENCE DROPS ───

    /**
     * Hostile mobs have a configurable chance to drop Essence Dust on death.
     */
    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        if (!plugin.getConfigManager().isMobDropsEnabled()) return;

        LivingEntity entity = event.getEntity();
        if (entity instanceof Player) return; // Don't drop from players

        // Check if this mob type has an essence mapping
        String mobType = entity.getType().name();
        String essenceType = plugin.getConfigManager().getMobEssenceType(mobType);
        if (essenceType == null) return;

        // Roll for drop chance
        double chance = plugin.getConfigManager().getMobDropBaseChance();
        if (Math.random() > chance) return;

        // Create and drop the essence
        ItemStack essence = plugin.getEssenceDust().createEssence(essenceType);
        if (essence != null) {
            event.getDrops().add(essence);
        }
    }
}
