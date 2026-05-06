package com.arcanecodex.codex;

import com.arcanecodex.ArcaneCodex;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Manages the ritual sacrifice system: XP levels + max hearts.
 *
 * Every ritual that grants permanent knowledge removes XP levels and
 * reduces the player's max health. Max hearts recover gradually at a
 * fixed rate (one heart per interval). Sacrifices stack — performing
 * another ritual during recovery adds to the pending total.
 *
 * Recovery interval = (recoveryMinutesPerLevel * 60) / heartsPerLevel seconds per heart.
 * With defaults (3 min/level, 2 hearts/level): 90 seconds per heart.
 */
public class SacrificeManager {

    private final ArcaneCodex plugin;

    /**
     * Health points (not hearts) still owed back to each player.
     * 1 heart = 2 health points.
     */
    private final Map<UUID, Double> pendingRecovery = new HashMap<>();

    public SacrificeManager(ArcaneCodex plugin) {
        this.plugin = plugin;
        startRecoveryTask();
    }

    // ─── Public API ───

    /**
     * Attempt to apply the sacrifice cost for a ritual at the given enchantment level.
     * Deducts XP and reduces max health if the player can afford it.
     *
     * @return true if sacrifice applied and the ritual can proceed; false otherwise
     */
    public boolean applySacrifice(Player player, int enchantLevel) {
        int xpCost     = plugin.getConfigManager().getRitualXpPerLevel() * enchantLevel;
        int hearts     = plugin.getConfigManager().getRitualHeartsPerLevel() * enchantLevel;
        double hpCost  = hearts * 2.0;

        if (player.getLevel() < xpCost) {
            player.sendActionBar(Component.text(
                    "Not enough XP. Ritual requires " + xpCost + " levels (you have " + player.getLevel() + ").",
                    NamedTextColor.RED));
            return false;
        }

        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) return false;

        double newMax = maxHealth.getBaseValue() - hpCost;
        boolean lethal = newMax < 2.0;

        if (lethal && newMax > 0) {
            // Would leave player with less than 1 heart but not dead — too risky, refuse
            player.sendActionBar(Component.text(
                    "Not enough max hearts. Wait for recovery before performing another ritual.",
                    NamedTextColor.RED));
            return false;
        }

        // Deduct XP
        player.setLevel(player.getLevel() - xpCost);

        plugin.getAdvancementManager().grant(player, "forbidden_science");

        if (lethal) {
            // The ritual consumes the player's life force entirely
            plugin.getAdvancementManager().grant(player, "ultimate_sacrifice");
            player.sendActionBar(Component.text(
                    "The ritual demands everything. You gave your life to the arcane arts.",
                    NamedTextColor.DARK_RED));
            // Kill the player — set health to 0
            maxHealth.setBaseValue(2.0);
            player.setHealth(0);
            // Queue recovery so they respawn with normal health
            pendingRecovery.merge(player.getUniqueId(), maxHealth.getDefaultValue() - 2.0, Double::sum);
        } else {
            // Normal sacrifice: reduce max health, queue recovery
            maxHealth.setBaseValue(newMax);
            if (player.getHealth() > newMax) {
                player.setHealth(newMax);
            }
            pendingRecovery.merge(player.getUniqueId(), hpCost, Double::sum);

            player.playSound(player.getLocation(),
                    org.bukkit.Sound.ENTITY_PLAYER_HURT_SWEET_BERRY_BUSH, 1.0f, 0.5f);
            player.sendActionBar(Component.text(
                    "Sacrifice: -" + xpCost + " XP levels, -" + hearts + " max hearts. Hearts recover over time.",
                    NamedTextColor.DARK_RED));
        }

        return true;
    }

    /**
     * Returns a human-readable cost description for display in GUIs.
     */
    public String getCostDescription(int enchantLevel) {
        int xpCost = plugin.getConfigManager().getRitualXpPerLevel() * enchantLevel;
        int hearts = plugin.getConfigManager().getRitualHeartsPerLevel() * enchantLevel;
        return xpCost + " XP levels + " + hearts + " max hearts";
    }

    /**
     * @return true if the player currently has hearts recovering
     */
    public boolean isRecovering(UUID playerId) {
        return pendingRecovery.containsKey(playerId);
    }

    // ─── Recovery task ───

    private void startRecoveryTask() {
        // Interval = seconds per heart * 20 ticks/sec
        // seconds per heart = (recoveryMinutesPerLevel * 60) / heartsPerLevel
        int minutes = plugin.getConfigManager().getRitualRecoveryMinutesPerLevel();
        int hearts  = plugin.getConfigManager().getRitualHeartsPerLevel();
        long intervalTicks = Math.max(20L, (long)(minutes * 60.0 / hearts * 20));

        new BukkitRunnable() {
            @Override
            public void run() {
                tickRecovery();
            }
        }.runTaskTimer(plugin, intervalTicks, intervalTicks);
    }

    private void tickRecovery() {
        var iter = pendingRecovery.entrySet().iterator();
        while (iter.hasNext()) {
            var entry = iter.next();
            Player player = plugin.getServer().getPlayer(entry.getKey());
            if (player == null) continue; // offline: pause recovery, keep entry

            double remaining = entry.getValue();
            double restore   = Math.min(remaining, 2.0); // 1 heart per tick

            AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
            if (maxHealth != null) {
                double cap = maxHealth.getDefaultValue(); // vanilla default (20.0)
                double newMax = Math.min(maxHealth.getBaseValue() + restore, cap);
                maxHealth.setBaseValue(newMax);
            }

            remaining -= restore;
            if (remaining <= 0.001) {
                iter.remove();
            } else {
                entry.setValue(remaining);
            }
        }
    }
}
