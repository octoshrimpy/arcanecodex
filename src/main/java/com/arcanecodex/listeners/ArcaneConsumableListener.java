package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Handles consuming Arcane Essence Dust for random magical effects.
 *
 * Arcane Essence has a FoodComponent with canAlwaysEat=true, so Minecraft
 * handles the eating animation natively. This listener intercepts the
 * consume event to apply a weighted random effect.
 */
public class ArcaneConsumableListener implements Listener {

    private final ArcaneCodex plugin;

    /** All possible outcomes when consuming arcane essence. */
    private final List<ArcaneEffect> effects = List.of(
            // Nothing at all
            new ArcaneEffect("The essence fizzles and fades.", ArcaneConsumableListener::doNothing, 10),
            new ArcaneEffect("You feel... nothing.", ArcaneConsumableListener::doNothing, 10),

            // Harmful
            new ArcaneEffect("The sky answers!", ArcaneConsumableListener::strikeLightning, 4),
            new ArcaneEffect("You burst into flames!", ArcaneConsumableListener::catchFire, 5),
            new ArcaneEffect("Your experience drains away...", ArcaneConsumableListener::loseXP, 5),
            new ArcaneEffect("You feel violently ill.", p -> applyEffect(p, PotionEffectType.POISON, 5, 0), 4),
            new ArcaneEffect("The world blurs...", p -> applyEffect(p, PotionEffectType.NAUSEA, 8, 0), 4),
            new ArcaneEffect("Your limbs grow heavy.", p -> applyEffect(p, PotionEffectType.SLOWNESS, 10, 1), 4),
            new ArcaneEffect("Hunger gnaws at you.", p -> applyEffect(p, PotionEffectType.HUNGER, 10, 1), 4),
            new ArcaneEffect("Darkness creeps in...", p -> applyEffect(p, PotionEffectType.DARKNESS, 8, 0), 4),

            // Beneficial
            new ArcaneEffect("Power surges through you!", p -> applyEffect(p, PotionEffectType.STRENGTH, 15, 0), 4),
            new ArcaneEffect("You feel swift as the wind.", p -> applyEffect(p, PotionEffectType.SPEED, 15, 1), 4),
            new ArcaneEffect("Your body mends itself.", p -> applyEffect(p, PotionEffectType.REGENERATION, 10, 1), 4),
            new ArcaneEffect("You feel light as air.", p -> applyEffect(p, PotionEffectType.JUMP_BOOST, 15, 1), 4),
            new ArcaneEffect("The night recedes from your eyes.", p -> applyEffect(p, PotionEffectType.NIGHT_VISION, 30, 0), 4),
            new ArcaneEffect("A protective aura surrounds you.", p -> applyEffect(p, PotionEffectType.RESISTANCE, 10, 0), 3),
            new ArcaneEffect("You feel impossibly fast.", p -> applyEffect(p, PotionEffectType.HASTE, 15, 1), 4),
            new ArcaneEffect("You absorb ambient experience.", ArcaneConsumableListener::gainXP, 4),
            new ArcaneEffect("You become one with the shadows.", p -> applyEffect(p, PotionEffectType.INVISIBILITY, 15, 0), 3),
            new ArcaneEffect("Your skin hardens.", p -> applyEffect(p, PotionEffectType.FIRE_RESISTANCE, 20, 0), 3),

            // Chaotic
            new ArcaneEffect("Bats erupt from the essence!", ArcaneConsumableListener::spawnBats, 4),
            new ArcaneEffect("The weather shifts...", ArcaneConsumableListener::changeWeather, 4),
            new ArcaneEffect("You glow with arcane light.", p -> applyEffect(p, PotionEffectType.GLOWING, 15, 0), 4),
            new ArcaneEffect("You feel both strong and fragile.", ArcaneConsumableListener::glassCannonEffect, 3)
    );

    /** Total weight of all effects for weighted random selection. */
    private final int totalWeight;

    public ArcaneConsumableListener(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.totalWeight = effects.stream().mapToInt(ArcaneEffect::weight).sum();
    }

    @EventHandler
    public void onConsume(PlayerItemConsumeEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        String essenceType = plugin.getEssenceDust().getEssenceType(item);
        if (!"arcane".equals(essenceType)) return;

        // Mystical sound on top of the eating sound
        player.playSound(player.getLocation(), Sound.ENTITY_WITCH_DRINK, 0.6f, 1.2f);

        // Pick a weighted random effect
        ArcaneEffect chosen = pickWeightedRandom();
        player.sendActionBar(Component.text(chosen.message(), NamedTextColor.DARK_PURPLE));
        chosen.action().accept(player);

        plugin.getAdvancementManager().grant(player, "chaos_consumption");
    }

    private ArcaneEffect pickWeightedRandom() {
        int roll = ThreadLocalRandom.current().nextInt(totalWeight);
        int cumulative = 0;
        for (ArcaneEffect effect : effects) {
            cumulative += effect.weight();
            if (roll < cumulative) return effect;
        }
        return effects.get(effects.size() - 1);
    }

    // ─── Effect implementations ───

    private static void doNothing(Player player) {
        // Intentionally empty
    }

    private static void applyEffect(Player player, PotionEffectType type, int durationSeconds, int amplifier) {
        player.addPotionEffect(new PotionEffect(type, durationSeconds * 20, amplifier, true, true, true));
    }

    private static void strikeLightning(Player player) {
        player.getWorld().strikeLightning(player.getLocation());
    }

    private static void catchFire(Player player) {
        player.setFireTicks(5 * 20); // 5 seconds
    }

    private static void loseXP(Player player) {
        int loss = Math.min(player.getTotalExperience(), 50 + ThreadLocalRandom.current().nextInt(100));
        player.giveExp(-loss);
    }

    private static void gainXP(Player player) {
        int gain = 50 + ThreadLocalRandom.current().nextInt(150);
        player.giveExp(gain);
    }

    private static void spawnBats(Player player) {
        Location loc = player.getEyeLocation();
        int count = 3 + ThreadLocalRandom.current().nextInt(5);
        for (int i = 0; i < count; i++) {
            player.getWorld().spawnEntity(
                    loc.clone().add(
                            ThreadLocalRandom.current().nextDouble(-1, 1),
                            ThreadLocalRandom.current().nextDouble(-0.5, 1),
                            ThreadLocalRandom.current().nextDouble(-1, 1)),
                    EntityType.BAT);
        }
    }

    private static void changeWeather(Player player) {
        var world = player.getWorld();
        if (world.hasStorm()) {
            world.setStorm(false);
            world.setThundering(false);
        } else {
            world.setStorm(true);
            world.setThundering(ThreadLocalRandom.current().nextBoolean());
            world.setWeatherDuration(6000 + ThreadLocalRandom.current().nextInt(6000)); // 5-10 minutes
        }
    }

    private static void glassCannonEffect(Player player) {
        applyEffect(player, PotionEffectType.STRENGTH, 15, 1);
        applyEffect(player, PotionEffectType.SPEED, 15, 0);
        applyEffect(player, PotionEffectType.WEAKNESS, 15, 0); // net: Strength II - Weakness I
        applyEffect(player, PotionEffectType.MINING_FATIGUE, 15, 0);
    }

    private record ArcaneEffect(String message, java.util.function.Consumer<Player> action, int weight) {}
}
