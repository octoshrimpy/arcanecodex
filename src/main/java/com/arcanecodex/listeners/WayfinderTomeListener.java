package com.arcanecodex.listeners;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.items.ArcaneItems;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Lectern;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class WayfinderTomeListener implements Listener {

    private final ArcaneCodex plugin;

    public WayfinderTomeListener(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        ItemStack item = event.getItem();
        Player player = event.getPlayer();
        Block clicked = event.getClickedBlock();
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && clicked != null && clicked.getType() == Material.LECTERN) {
            if (handleLecternTomeUpdate(player, clicked)) {
                event.setCancelled(true);
                return;
            }
        }

        String id = plugin.getArcaneItems().id(item);
        if (id == null) return;

        if (plugin.getArcaneItems().isWayfinderPage(item)) {
            if (event.getAction() == Action.RIGHT_CLICK_BLOCK && clicked != null && player.isSneaking()
                    && plugin.getWaystoneRegistry().isWaystone(clicked.getLocation())) {
                event.setCancelled(true);
                plugin.getArcaneItems().bindLocation(item, clicked.getLocation());
                player.sendActionBar(Component.text("Wayfinder Page bound", NamedTextColor.GREEN));
                return;
            }

            if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                Location destination = plugin.getArcaneItems().boundLocation(item);
                if (destination == null) return;
                if (plugin.getArcaneItems().isWaxedWayfinderPage(item)
                        && plugin.getArcaneItems().wayfinderPageCharges(item) <= 0) {
                    event.setCancelled(true);
                    player.sendActionBar(Component.text("That waxed Page has no charges", NamedTextColor.YELLOW));
                    return;
                }
                event.setCancelled(true);
                int seconds = plugin.getConfigManager().getTeleportChannelSeconds("wayfinder_page", 4);
                plugin.getTeleportManager().channel(player, destination, seconds,
                        () -> plugin.getArcaneItems().consumeWayfinderPageUse(item));
            }
        } else if (ArcaneItems.WAYFINDER_TOME.equals(id)) {
            if (event.getAction() == Action.RIGHT_CLICK_BLOCK && clicked != null && clicked.getType() == Material.LECTERN
                    && !lecternHasWayfinderTome(clicked)) {
                return;
            }
            event.setCancelled(true);
            plugin.getArcaneItems().refreshWayfinderTome(item);
            player.openBook(item);
        }
    }

    private boolean lecternHasWayfinderTome(Block lecternBlock) {
        BlockState state = lecternBlock.getState();
        if (!(state instanceof Lectern lectern)) return false;
        return plugin.getArcaneItems().is(lectern.getInventory().getItem(0), ArcaneItems.WAYFINDER_TOME);
    }

    private boolean handleLecternTomeUpdate(Player player, Block lecternBlock) {
        BlockState state = lecternBlock.getState();
        if (!(state instanceof Lectern lectern)) return false;
        ItemStack tome = lectern.getInventory().getItem(0);
        if (!plugin.getArcaneItems().is(tome, ArcaneItems.WAYFINDER_TOME)) return false;

        ItemStack mainHand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();

        ItemStack page = plugin.getArcaneItems().isWayfinderPage(mainHand) ? mainHand
                : plugin.getArcaneItems().isWayfinderPage(offHand) ? offHand : null;
        ItemStack string = mainHand.getType() == Material.STRING ? mainHand
                : offHand.getType() == Material.STRING ? offHand : null;
        if (page != null && string != null) {
            Location pageDestination = plugin.getArcaneItems().boundLocation(page);
            if (pageDestination == null) {
                player.sendActionBar(Component.text("Bind the Page to a Waystone first", NamedTextColor.YELLOW));
                return true;
            }
            if (!plugin.getArcaneItems().addWayfinderPage(tome, page)) {
                player.sendActionBar(Component.text("Wayfinder Tome is full", NamedTextColor.YELLOW));
                return true;
            }
            page.setAmount(page.getAmount() - 1);
            string.setAmount(string.getAmount() - 1);
            lectern.getInventory().setItem(0, tome);
            player.sendActionBar(Component.text("Page stitched into Tome (" + plugin.getArcaneItems().wayfinderPageCount(tome) + "/8)",
                    NamedTextColor.GREEN));
            return true;
        }

        ItemStack catalyst = plugin.getArcaneItems().is(mainHand, ArcaneItems.CATALYST) ? mainHand
                : plugin.getArcaneItems().is(offHand, ArcaneItems.CATALYST) ? offHand : null;
        if (catalyst != null) {
            int amount = catalyst.getAmount();
            plugin.getArcaneItems().addWayfinderCatalyst(tome, amount);
            catalyst.setAmount(0);
            lectern.getInventory().setItem(0, tome);
            player.sendActionBar(Component.text("Stored " + amount + " Catalyst in Tome", NamedTextColor.GREEN));
            return true;
        }

        int pageCount = plugin.getArcaneItems().wayfinderPageCount(tome);
        int catalystCount = plugin.getArcaneItems().wayfinderCatalystCount(tome);
        player.sendActionBar(Component.text(
                "Tome: " + pageCount + "/8 pages  ◆  " + catalystCount + " Catalyst", NamedTextColor.GRAY));
        return false;
    }

    @EventHandler
    public void onPrepareWaxedPage(PrepareItemCraftEvent event) {
        ItemStack page = null;
        int pageCount = 0;
        int honeycombCount = 0;
        int extras = 0;

        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            if (ingredient == null || ingredient.getType().isAir()) continue;
            if (plugin.getArcaneItems().is(ingredient, ArcaneItems.WAYFINDER_PAGE)) {
                page = ingredient;
                pageCount++;
            } else if (ingredient.getType() == Material.HONEYCOMB) {
                honeycombCount++;
            } else {
                extras++;
            }
        }

        if (pageCount == 1 && honeycombCount == 1 && extras == 0) {
            ItemStack waxed = plugin.getArcaneItems().waxWayfinderPage(page);
            if (waxed != null) {
                event.getInventory().setResult(waxed);
            }
            return;
        }

        if (honeycombCount > 0 && (pageCount > 0 || extras == 1)) {
            event.getInventory().setResult(null);
        }
    }
}
