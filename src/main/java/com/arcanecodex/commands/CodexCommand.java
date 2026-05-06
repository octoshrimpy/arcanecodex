package com.arcanecodex.commands;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.codex.PlayerCodex;
import com.arcanecodex.enchanting.EnchantmentData;
import com.arcanecodex.enchanting.EssenceDust;
import com.arcanecodex.items.ArcaneItems;
import com.arcanecodex.transmutation.TransmuteHandler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Handles /codex commands for both players and admins.
 *
 * Player commands:
 *   /codex             — Open your Codex GUI
 *   /codex help        — Show help
 *
 * Admin commands (arcanecodex.admin):
 *   /codex reload                         — Reload config files
 *   /codex give <player> * [amount]                           — Give every give-command item
 *   /codex give <player> template <enchant|*> <level|*> [amount] — Give template items
 *   /codex give <player> essence <type|*> [amount]             — Give essence dust
 *   /codex learn <player> <enchantment|*> <level|*>           — Force-learn enchantment
 *   /codex unlearn <player> <enchantment|*>                   — Force-unlearn enchantment
 *   /codex reset <player>                                     — Reset player's codex
 *   /codex inspect <player>                                   — View player's known enchantments
 */
public class CodexCommand implements CommandExecutor, TabCompleter {

    private final ArcaneCodex plugin;
    private static final Component ARCANE_CODEX_FOOTER = Component.text("Arcane Codex", NamedTextColor.DARK_GRAY)
            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false);
    private static final List<HelpTerm> HELP_ITEM_TERMS = List.of(
            new HelpTerm("Waxed Wayfinder Page", NamedTextColor.LIGHT_PURPLE),
            new HelpTerm("Nether-Star Tier Gems", NamedTextColor.BLUE),
            new HelpTerm("Downgrade Templates", NamedTextColor.LIGHT_PURPLE),
            new HelpTerm("Upgrade Templates", NamedTextColor.LIGHT_PURPLE),
            new HelpTerm("Enchantment Chisel", NamedTextColor.LIGHT_PURPLE),
            new HelpTerm("Enchanter's Codex", NamedTextColor.DARK_PURPLE),
            new HelpTerm("Knowledge Altar", NamedTextColor.GOLD),
            new HelpTerm("Wayfinder Tome", NamedTextColor.GREEN),
            new HelpTerm("Wayfinder Page", NamedTextColor.LIGHT_PURPLE),
            new HelpTerm("Recall Crystal", NamedTextColor.AQUA),
            new HelpTerm("Essence Dust", NamedTextColor.YELLOW),
            new HelpTerm("Tier Gems", NamedTextColor.BLUE),
            new HelpTerm("Spell Page", NamedTextColor.LIGHT_PURPLE),
            new HelpTerm("Warpstone", NamedTextColor.AQUA),
            new HelpTerm("Waystone", NamedTextColor.AQUA),
            new HelpTerm("Catalyst", NamedTextColor.GOLD),
            new HelpTerm("templates", NamedTextColor.LIGHT_PURPLE),
            new HelpTerm("essence", NamedTextColor.YELLOW),
            new HelpTerm("Codex", NamedTextColor.DARK_PURPLE)
    );
    private static final List<String> ARCANE_ITEM_IDS = List.of(
            ArcaneItems.AMETHYST_DUST, ArcaneItems.FERMENTED_PEARL, ArcaneItems.CATALYST,
            ArcaneItems.SOUL_CATALYST, ArcaneItems.SPELL_PAGE, ArcaneItems.RECALL_CRYSTAL,
            ArcaneItems.WAYFINDER_TOME, ArcaneItems.WAYFINDER_PAGE, ArcaneItems.WAXED_WAYFINDER_PAGE, ArcaneItems.WARPSTONE,
            ArcaneItems.WAYSTONE, ArcaneItems.SOUL_LINK,
            ArcaneItems.DEATHS_REACH, ArcaneItems.UNSTABLE_RIFT_PEARL
    );

    public CodexCommand(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {

        // No args: open Codex GUI (player only)
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Only players can open the Codex.", NamedTextColor.RED));
                return true;
            }
            if (!player.hasPermission("arcanecodex.use")) {
                player.sendMessage(Component.text("You don't have permission to use the Codex.", NamedTextColor.RED));
                return true;
            }
            plugin.getGuiManager().openCodex(player);
            return true;
        }

        String sub = args[0].toLowerCase();

        return switch (sub) {
            case "help" -> handleHelp(sender, args);
            case "reload" -> {
                if (!sender.hasPermission("arcanecodex.admin.reload")) {
                    sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
                    yield true;
                }
                plugin.reload();
                sender.sendMessage(Component.text("ArcaneCodex config reloaded.", NamedTextColor.GREEN));
                yield true;
            }
            case "give" -> handleGive(sender, args);
            case "anchors" -> handleAnchors(sender);
            case "tome" -> handleTome(sender, args);
            case "learn" -> handleLearn(sender, args);
            case "unlearn" -> handleUnlearn(sender, args);
            case "reset" -> handleReset(sender, args);
            case "inspect" -> handleInspect(sender, args);
            case "kit" -> handleKit(sender);
            default -> {
                sender.sendMessage(Component.text("Unknown subcommand. Use /codex help", NamedTextColor.RED));
                yield true;
            }
        };
    }

    private boolean handleGive(CommandSender sender, String[] args) {
        if (!sender.hasPermission("arcanecodex.admin.give")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }

        // /codex give <player> * [amount]
        // /codex give <player> template <enchant|*> <level|*> [amount]
        // /codex give <player> essence <type> [amount]
        // /codex give <player> item <id> [amount]
        if (args.length < 3) {
            sender.sendMessage(Component.text(
                    "Usage: /codex give <player> <*|template|essence|item> <type|*> [level|*] [amount]",
                    NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found: " + args[1], NamedTextColor.RED));
            return true;
        }

        String itemType = args[2].toLowerCase();

        switch (itemType) {
            case "*" -> {
                int amount = args.length >= 4 ? parseInt(args[3], sender) : 1;
                if (amount <= 0) return true;
                int count = giveAllItems(target, amount) + giveAllEssences(target, amount)
                        + giveAllTemplates(target, "*", amount);
                sender.sendMessage(Component.text("Gave all give-command items (" + count + " stacks) to "
                        + target.getName() + "; overflow drops at their feet.", NamedTextColor.GREEN));
            }
            case "template" -> {
                if (args.length < 5) {
                    sender.sendMessage(Component.text(
                            "Usage: /codex give <player> template <enchantment|*> <level|*> [amount]",
                            NamedTextColor.RED));
                    return true;
                }
                String enchantment = args[3].toLowerCase();
                int amount = args.length >= 6 ? parseInt(args[5], sender) : 1;
                if (amount <= 0) return true;
                if ("*".equals(enchantment)) {
                    int count = giveAllTemplates(target, args[4], amount);
                    sender.sendMessage(Component.text("Gave " + count + " template stacks to " + target.getName()
                            + "; overflow drops at their feet.", NamedTextColor.GREEN));
                    return true;
                }
                int level = parseInt(args[4], sender);
                if (level <= 0) return true;

                var item = plugin.getTemplateItem().createTemplate(enchantment, level);
                if (item == null) {
                    sender.sendMessage(Component.text("Unknown enchantment: " + enchantment, NamedTextColor.RED));
                    return true;
                }
                item.setAmount(amount);
                giveOrDrop(target, item);
                sender.sendMessage(Component.text(
                        "Gave " + amount + "x " + enchantment + " " + level + " template to " + target.getName(),
                        NamedTextColor.GREEN));
            }
            case "essence" -> {
                if (args.length < 4) {
                    sender.sendMessage(Component.text("Usage: /codex give <player> essence <type|*> [amount]",
                            NamedTextColor.RED));
                    return true;
                }
                String essenceType = args[3].toLowerCase();
                int amount = args.length >= 5 ? parseInt(args[4], sender) : 1;
                if (amount <= 0) return true;
                if ("*".equals(essenceType)) {
                    int count = giveAllEssences(target, amount);
                    sender.sendMessage(Component.text("Gave all essence types (" + count + " stacks) to "
                            + target.getName() + "; overflow drops at their feet.", NamedTextColor.GREEN));
                    return true;
                }

                var item = plugin.getEssenceDust().createEssence(essenceType);
                if (item == null) {
                    sender.sendMessage(Component.text("Unknown essence type: " + essenceType, NamedTextColor.RED));
                    return true;
                }
                item.setAmount(amount);
                giveOrDrop(target, item);
                sender.sendMessage(Component.text(
                        "Gave " + amount + "x " + essenceType + " essence to " + target.getName(),
                        NamedTextColor.GREEN));
            }
            case "item" -> {
                if (args.length < 4) {
                    sender.sendMessage(Component.text("Usage: /codex give <player> item <id|*> [amount]",
                            NamedTextColor.RED));
                    return true;
                }
                String id = args[3].toLowerCase();
                int amount = args.length >= 5 ? parseInt(args[4], sender) : 1;
                if (amount <= 0) return true;
                if ("*".equals(id)) {
                    int count = giveAllItems(target, amount);
                    sender.sendMessage(Component.text("Gave all ArcaneCodex items (" + count + " stacks) to "
                            + target.getName() + "; overflow drops at their feet.", NamedTextColor.GREEN));
                    return true;
                }
                ItemStack item = plugin.getArcaneItems().create(id, amount);
                if (item == null) {
                    sender.sendMessage(Component.text("Unknown item id: " + id, NamedTextColor.RED));
                    return true;
                }
                giveOrDrop(target, item);
                sender.sendMessage(Component.text("Gave " + amount + "x " + id + " to " + target.getName(),
                        NamedTextColor.GREEN));
            }
            default -> sender.sendMessage(Component.text(
                    "Unknown item type. Use '*', 'template', 'essence', or 'item'.", NamedTextColor.RED));
        }

        return true;
    }

    private int giveAllItems(Player target, int amount) {
        int count = 0;
        for (String id : ARCANE_ITEM_IDS) {
            ItemStack item = plugin.getArcaneItems().create(id, amount);
            if (item == null) continue;
            giveOrDrop(target, item);
            count++;
        }
        return count;
    }

    private int giveAllEssences(Player target, int amount) {
        int count = 0;
        for (String type : EssenceDust.getValidTypes()) {
            ItemStack item = plugin.getEssenceDust().createEssence(type);
            if (item == null) continue;
            item.setAmount(amount);
            giveOrDrop(target, item);
            count++;
        }
        return count;
    }

    private int giveAllTemplates(Player target, String levelArg, int amount) {
        int count = 0;
        for (EnchantmentData data : plugin.getEnchantmentRegistry().getAllEnchantments()) {
            if ("*".equals(levelArg)) {
                for (int level = 1; level <= data.maxLevel(); level++) {
                    ItemStack item = plugin.getTemplateItem().createTemplate(data.key(), level);
                    if (item == null) continue;
                    item.setAmount(amount);
                    giveOrDrop(target, item);
                    count++;
                }
                continue;
            }

            int level;
            try {
                level = Integer.parseInt(levelArg);
            } catch (NumberFormatException e) {
                return count;
            }
            if (level < 1 || level > data.maxLevel()) continue;
            ItemStack item = plugin.getTemplateItem().createTemplate(data.key(), level);
            if (item == null) continue;
            item.setAmount(amount);
            giveOrDrop(target, item);
            count++;
        }
        return count;
    }

    private void giveOrDrop(Player target, ItemStack item) {
        if (item == null || item.getType().isAir()) return;
        target.getInventory().addItem(item).values().forEach(leftover ->
                target.getWorld().dropItemNaturally(target.getLocation(), leftover));
    }

    private boolean handleAnchors(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can open the anchor reference.", NamedTextColor.RED));
            return true;
        }
        plugin.getGuiManager().openAnchorReference(player);
        plugin.getAdvancementManager().grant(player, "anchor_scholar");
        return true;
    }

    private boolean handleTome(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can use Wayfinder Tomes.", NamedTextColor.RED));
            return true;
        }
        if (args.length < 2) {
            player.sendActionBar(Component.text("Choose a Tome page first", NamedTextColor.YELLOW));
            return true;
        }
        if ("unstitch".equalsIgnoreCase(args[1])) {
            if (args.length < 3) {
                player.sendActionBar(Component.text("Choose a depleted waxed page", NamedTextColor.YELLOW));
                return true;
            }
            int pageNumber = parseInt(args[2], sender);
            if (pageNumber <= 0) return true;
            ItemStack tome = player.getInventory().getItemInMainHand();
            if (!plugin.getArcaneItems().is(tome, ArcaneItems.WAYFINDER_TOME)) {
                player.sendActionBar(Component.text("Hold the Wayfinder Tome", NamedTextColor.RED));
                return true;
            }
            if (plugin.getArcaneItems().unstitchWayfinderPage(tome, pageNumber, player)) {
                player.sendActionBar(Component.text("Page unstitched", NamedTextColor.GREEN));
            } else {
                player.sendActionBar(Component.text("Only depleted waxed pages can be unstitched", NamedTextColor.YELLOW));
            }
            return true;
        }
        int pageNumber = parseInt(args[1], sender);
        if (pageNumber <= 0) return true;

        ItemStack tome = player.getInventory().getItemInMainHand();
        if (!plugin.getArcaneItems().is(tome, ArcaneItems.WAYFINDER_TOME)) {
            player.sendActionBar(Component.text("Hold the Wayfinder Tome", NamedTextColor.RED));
            return true;
        }

        org.bukkit.Location destination = plugin.getArcaneItems().wayfinderPageDestination(tome, pageNumber);
        if (destination == null) {
            player.sendActionBar(Component.text("That Tome page is no longer valid", NamedTextColor.RED));
            return true;
        }
        if (!plugin.getArcaneItems().isWayfinderTomePageUsable(tome, pageNumber)) {
            player.sendActionBar(Component.text("That waxed page has no charges", NamedTextColor.YELLOW));
            plugin.getArcaneItems().refreshWayfinderTome(tome);
            return true;
        }
        if (plugin.getArcaneItems().wayfinderCatalystCount(tome) < 1) {
            player.sendActionBar(Component.text("The Tome needs Catalyst", NamedTextColor.RED));
            plugin.getArcaneItems().refreshWayfinderTome(tome);
            return true;
        }

        int seconds = plugin.getConfigManager().getTeleportChannelSeconds("wayfinder_page", 4);
        plugin.getTeleportManager().channel(player, destination, seconds, () -> {
            ItemStack held = player.getInventory().getItemInMainHand();
            if (!plugin.getArcaneItems().is(held, ArcaneItems.WAYFINDER_TOME)) {
                player.sendActionBar(Component.text("Hold the Tome until channel completes", NamedTextColor.RED));
                return false;
            }
            if (!plugin.getArcaneItems().isWayfinderTomePageUsable(held, pageNumber)) {
                player.sendActionBar(Component.text("That waxed page has no charges", NamedTextColor.YELLOW));
                return false;
            }
            if (!plugin.getArcaneItems().consumeWayfinderCatalyst(held, 1)) {
                player.sendActionBar(Component.text("The Tome needs Catalyst", NamedTextColor.RED));
                return false;
            }
            plugin.getArcaneItems().consumeWayfinderPage(held, pageNumber);
            return true;
        });
        return true;
    }

    private boolean handleLearn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("arcanecodex.admin.learn")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }

        // /codex learn <player> <enchantment|*> <level|*>
        if (args.length < 4) {
            sender.sendMessage(Component.text(
                    "Usage: /codex learn <player> <enchantment|*> <level|*>", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found: " + args[1], NamedTextColor.RED));
            return true;
        }

        String enchantment = args[2].toLowerCase();
        String levelArg = args[3].toLowerCase();
        if ("*".equals(enchantment)) {
            int count = learnAll(target, levelArg, sender);
            if (count >= 0) {
                sender.sendMessage(Component.text(
                        target.getName() + " learned " + count + " enchantments.", NamedTextColor.GREEN));
            }
            return true;
        }

        EnchantmentData data = plugin.getEnchantmentRegistry().getEnchantment(enchantment);
        if (data == null) {
            sender.sendMessage(Component.text("Unknown enchantment: " + enchantment, NamedTextColor.RED));
            return true;
        }
        int level = "*".equals(levelArg) ? data.maxLevel() : parseInt(levelArg, sender);
        if (level <= 0) return true;
        level = Math.min(level, data.maxLevel());
        boolean granted = plugin.getApiImpl().fireEnchantmentLearned(
                target, enchantment, level,
                com.arcanecodex.api.events.EnchantmentLearnedEvent.LearnSource.ADMIN_COMMAND);
        if (!granted) {
            sender.sendMessage(Component.text("Knowledge grant was cancelled by a plugin.", NamedTextColor.YELLOW));
            return true;
        }
        sender.sendMessage(Component.text(
                target.getName() + " now knows " + enchantment + " " + level, NamedTextColor.GREEN));
        return true;
    }

    private int learnAll(Player target, String levelArg, CommandSender sender) {
        int count = 0;
        for (EnchantmentData data : plugin.getEnchantmentRegistry().getAllEnchantments()) {
            int level = "*".equals(levelArg) ? data.maxLevel() : parseInt(levelArg, sender);
            if (level <= 0) return -1;
            level = Math.min(level, data.maxLevel());
            boolean granted = plugin.getApiImpl().fireEnchantmentLearned(
                    target, data.key(), level,
                    com.arcanecodex.api.events.EnchantmentLearnedEvent.LearnSource.ADMIN_COMMAND);
            if (granted) count++;
        }
        return count;
    }

    private boolean handleUnlearn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("arcanecodex.admin.learn")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(Component.text("Usage: /codex unlearn <player> <enchantment|*>", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found: " + args[1], NamedTextColor.RED));
            return true;
        }

        PlayerCodex codex = plugin.getCodexManager().getCodex(target);
        String enchantment = args[2].toLowerCase();
        if ("*".equals(enchantment)) {
            int count = codex.getKnownCount();
            codex.clear();
            plugin.getCodexManager().saveCodex(target);
            sender.sendMessage(Component.text(target.getName() + " unlearned " + count + " enchantments.",
                    NamedTextColor.GREEN));
            return true;
        }

        if (plugin.getEnchantmentRegistry().getEnchantment(enchantment) == null) {
            sender.sendMessage(Component.text("Unknown enchantment: " + enchantment, NamedTextColor.RED));
            return true;
        }
        if (codex.unlearnEnchantment(enchantment)) {
            plugin.getCodexManager().saveCodex(target);
            sender.sendMessage(Component.text(target.getName() + " unlearned " + enchantment + ".",
                    NamedTextColor.GREEN));
        } else {
            sender.sendMessage(Component.text(target.getName() + " did not know " + enchantment + ".",
                    NamedTextColor.YELLOW));
        }
        return true;
    }

    private boolean handleReset(CommandSender sender, String[] args) {
        if (!sender.hasPermission("arcanecodex.admin.resetcodex")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /codex reset <player>", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found: " + args[1], NamedTextColor.RED));
            return true;
        }

        plugin.getCodexManager().resetCodex(target);
        sender.sendMessage(Component.text(
                target.getName() + "'s Codex has been reset to starting knowledge.", NamedTextColor.GREEN));
        return true;
    }

    private boolean handleInspect(CommandSender sender, String[] args) {
        if (!sender.hasPermission("arcanecodex.admin.inspectcodex")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }

        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /codex inspect <player>", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found: " + args[1], NamedTextColor.RED));
            return true;
        }

        PlayerCodex codex = plugin.getCodexManager().getCodex(target);
        sender.sendMessage(Component.text("─── " + target.getName() + "'s Codex ───", NamedTextColor.GOLD));

        var known = codex.getKnownEnchantments();
        if (known.isEmpty()) {
            sender.sendMessage(Component.text("  (empty)", NamedTextColor.GRAY));
        } else {
            known.forEach((enchant, level) ->
                    sender.sendMessage(Component.text("  " + enchant + " " + toRoman(level), NamedTextColor.AQUA)));
        }

        return true;
    }

    private boolean handleKit(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can use /codex kit.", NamedTextColor.RED));
            return true;
        }
        if (!sender.hasPermission("arcanecodex.admin")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }

        int count = 0;
        var inv = player.getInventory();
        List<ItemStack> bundledItems = new ArrayList<>();

        // One template at levels I, II, and III (3 total, not 43)
        for (int level = 1; level <= 3; level++) {
            // Pick a representative enchantment that supports this level
            for (EnchantmentData data : plugin.getEnchantmentRegistry().getAllEnchantments()) {
                if (data.maxLevel() >= level) {
                    ItemStack template = plugin.getTemplateItem().createTemplate(data.key(), level);
                    if (template != null) {
                        inv.addItem(template);
                        count++;
                    }
                    break;
                }
            }
        }

        // One of each essence type
        for (String type : EssenceDust.getValidTypes()) {
            ItemStack essence = plugin.getEssenceDust().createEssence(type);
            if (essence != null) {
                bundledItems.add(essence);
                count++;
            }
        }

        // Codex item
        {
            ItemStack codex = new ItemStack(Material.WRITTEN_BOOK);
            var meta = codex.getItemMeta();
            meta.displayName(Component.text("Enchanter's Codex", net.kyori.adventure.text.format.NamedTextColor.DARK_PURPLE)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            meta.lore(List.of(ARCANE_CODEX_FOOTER));
            meta.getPersistentDataContainer().set(plugin.key("codex"), PersistentDataType.BOOLEAN, true);
            codex.setItemMeta(meta);
            inv.addItem(codex);
            count++;
        }

        // Enchantment Chisel
        {
            ItemStack chisel = new ItemStack(Material.AMETHYST_SHARD);
            var meta = chisel.getItemMeta();
            meta.displayName(Component.text("Enchantment Chisel", NamedTextColor.AQUA)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            meta.lore(List.of(
                    Component.text("Right-click a Lectern with an enchanted off-hand item", NamedTextColor.GRAY)
                            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                    Component.text("Consumes a writable book when extracting", NamedTextColor.GRAY)
                            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                    ARCANE_CODEX_FOOTER
            ));
            meta.getPersistentDataContainer().set(plugin.key("chisel"), PersistentDataType.BYTE, (byte) 1);
            if (meta instanceof Damageable damageable) {
                damageable.setMaxDamage(plugin.getConfigManager().getChiselDurability());
                damageable.setDamage(0);
            }
            chisel.setItemMeta(meta);
            inv.addItem(chisel);
            count++;
        }

        // Upgrade + Downgrade Templates
        {
            TransmuteHandler handler = new TransmuteHandler(plugin);
            ItemStack upgrade = handler.createUpgradeTemplate();
            if (upgrade != null) { inv.addItem(upgrade); count++; }
            ItemStack downgrade = handler.createDowngradeTemplate();
            if (downgrade != null) { inv.addItem(downgrade); count++; }
        }

        // Nether-Star Tier Gem
        {
            ItemStack fragment = new ItemStack(Material.QUARTZ);
            var meta = fragment.getItemMeta();
            meta.displayName(Component.text("Nether-Star Tier Gem", NamedTextColor.YELLOW)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            meta.lore(List.of(ARCANE_CODEX_FOOTER));
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(plugin.key("nether_star_fragment"), PersistentDataType.BOOLEAN, true);
            fragment.setItemMeta(meta);
            bundledItems.add(fragment);
            count++;
        }

        // All Tier Gem tiers
        bundledItems.add(new ItemStack(Material.LAPIS_LAZULI, 4));
        bundledItems.add(new ItemStack(Material.LAPIS_BLOCK, 4));
        bundledItems.add(new ItemStack(Material.AMETHYST_BLOCK, 4));
        bundledItems.add(new ItemStack(Material.EMERALD_BLOCK, 4));
        bundledItems.add(new ItemStack(Material.DIAMOND_BLOCK, 4));

        for (String id : List.of(
                ArcaneItems.AMETHYST_DUST, ArcaneItems.FERMENTED_PEARL, ArcaneItems.CATALYST,
                ArcaneItems.SOUL_CATALYST, ArcaneItems.SPELL_PAGE, ArcaneItems.RECALL_CRYSTAL,
                ArcaneItems.WAYFINDER_TOME, ArcaneItems.WAYFINDER_PAGE, ArcaneItems.WAXED_WAYFINDER_PAGE, ArcaneItems.WARPSTONE,
                ArcaneItems.WAYSTONE, ArcaneItems.ENDER_LINK, ArcaneItems.SOUL_LINK,
                ArcaneItems.DEATHS_REACH, ArcaneItems.UNSTABLE_RIFT_PEARL)) {
            ItemStack item = plugin.getArcaneItems().create(id);
            if (item != null) {
                if (item.getMaxStackSize() > 1) {
                    bundledItems.add(item);
                } else {
                    inv.addItem(item);
                }
                count++;
            }
        }

        addBundledItems(inv, bundledItems);

        sender.sendMessage(Component.text("Gave ArcaneCodex test kit (" + count + " custom items + Tier Gems).",
                NamedTextColor.GREEN));
        return true;
    }

    private void addBundledItems(org.bukkit.inventory.PlayerInventory inventory, List<ItemStack> items) {
        List<ItemStack> currentBundle = new ArrayList<>();
        int currentCount = 0;

        for (ItemStack item : items) {
            if (item == null || item.getType().isAir()) continue;
            if (item.getMaxStackSize() <= 1 || item.getAmount() > 64) {
                inventory.addItem(item);
                continue;
            }
            if (currentCount + item.getAmount() > 64 && !currentBundle.isEmpty()) {
                giveBundle(inventory, currentBundle);
                currentBundle = new ArrayList<>();
                currentCount = 0;
            }
            currentBundle.add(item);
            currentCount += item.getAmount();
        }

        if (!currentBundle.isEmpty()) {
            giveBundle(inventory, currentBundle);
        }
    }

    private void giveBundle(org.bukkit.inventory.PlayerInventory inventory, List<ItemStack> contents) {
        ItemStack bundle = new ItemStack(Material.BUNDLE);
        BundleMeta meta = (BundleMeta) bundle.getItemMeta();
        meta.displayName(Component.text("ArcaneCodex Kit Bundle", NamedTextColor.GOLD)
                .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
        meta.lore(List.of(ARCANE_CODEX_FOOTER));
        for (ItemStack item : contents) {
            meta.addItem(item.clone());
        }
        bundle.setItemMeta(meta);

        Map<Integer, ItemStack> overflow = inventory.addItem(bundle);
        overflow.values().forEach(item -> {
            var holder = inventory.getHolder();
            if (holder instanceof Player player) {
                player.getWorld().dropItemNaturally(player.getLocation(), item);
            }
        });
    }

    private boolean handleHelp(CommandSender sender, String[] args) {
        List<HelpPage> pages = helpPages(sender.hasPermission("arcanecodex.admin"));
        int page = 1;
        if (args.length >= 2) {
            page = helpPageNumber(args[1], pages);
            if (page <= 0) {
                sender.sendMessage(Component.text("Unknown help page: " + args[1], NamedTextColor.RED));
                return true;
            }
        }
        page = Math.max(1, Math.min(page, pages.size()));
        HelpPage selected = pages.get(page - 1);

        sender.sendMessage(Component.text("─── ArcaneCodex Tutorial " + page + "/" + pages.size() + ": " + selected.title() + " ───",
                NamedTextColor.GOLD).decoration(TextDecoration.BOLD, true));
        for (Component line : selected.lines()) {
            sender.sendMessage(line);
        }
        sender.sendMessage(helpNav(page, pages.size()));
        return true;
    }

    private List<HelpPage> helpPages(boolean includeAdmin) {
        List<HelpPage> pages = new ArrayList<>();
        pages.add(helpPage("Start Here",
                helpTitle("Start Here"),
                helpLine("/codex", "Open your Enchanter's Codex."),
                helpText("The Codex tracks enchantment knowledge. Unknown entries appear as runes until discovered."),
                helpLine("/codex anchors", "Open the anchor reference for ritual grammar."),
                helpText("Core loop: find templates, study them, gather essence, then apply known magic at a Smithing Table.")
        ));
        pages.add(helpPage("Knowledge",
                helpTitle("Knowledge"),
                helpText("Templates come from structure loot, admin give commands, and plugin systems."),
                helpText("Study templates at a Knowledge Altar to add enchantments to your Codex."),
                helpText("Known entries show levels, item types, hints, and conflicts. Unknown conflicts stay hidden as runes."),
                helpText("Duplicate templates and enchanted gear can be converted into essence through plugin workflows.")
        ));
        pages.add(helpPage("Enchanting",
                helpTitle("Enchanting"),
                helpText("Use the Smithing Table flow to apply known enchantments with essence and tier materials."),
                helpText("Protection-style enchantments use a shared protection budget instead of stacking freely."),
                helpText("Some enchantments can be derived by blending schools at the Knowledge Altar."),
                helpText("Use an Enchantment Chisel on a Lectern with a writable book and an enchanted off-hand item to extract.")
        ));
        pages.add(helpPage("Transmutation",
                helpTitle("Transmutation"),
                helpText("Upgrade and Downgrade Templates change gear materials through the Smithing Table."),
                helpText("Material traits can affect behavior, repair cost, and enchanting workflows."),
                helpText("Tier gems gate stronger enchantment levels. Nether-Star Tier Gems come from Nether Stars."),
                helpText("Use /codex kit as an admin to spawn a test bundle of the major materials.")
        ));
        pages.add(helpPage("Waystones",
                helpTitle("Waystones"),
                helpText("Place a Waystone, then right-click it to discover it."),
                helpText("Right-click a discovered Waystone to open the travel menu. Your current Waystone is marked and cannot be selected."),
                helpText("Recall Crystal returns to your last discovered Waystone after channeling."),
                helpText("Warpstone lets you choose any discovered Waystone.")
        ));
        pages.add(helpPage("Pages And Tomes",
                helpTitle("Pages And Tomes"),
                helpText("Shift-right-click a Waystone with a Wayfinder Page to bind it. Bound pages glint."),
                helpText("Right-click a bound page to channel to its destination. Plain pages burn after use."),
                helpText("Craft a bound page with Honeycomb to make a Waxed Wayfinder Page with 3 charges."),
                helpText("Put a Wayfinder Tome on a Lectern. Right-click the Lectern with a bound page and String to stitch it in.")
        ));
        pages.add(helpPage("Tome Travel",
                helpTitle("Tome Travel"),
                helpText("Store Catalyst in a Tome by right-clicking its Lectern with Catalyst."),
                helpText("Right-click a held Tome to browse its index and route pages."),
                helpText("Click Burn Page Teleport or Waxed Page Teleport inside the book to channel travel."),
                helpText("Waxed Tome pages stay at 0 charges and show Unstitch Page so you can remove them.")
        ));
        pages.add(helpPage("Signals",
                helpTitle("Signals"),
                helpText("Teleport channeling uses the action bar as a loading bar and spawns particles around you."),
                helpText("Moving during channeling cancels the teleport."),
                helpText("Successful teleports play a sound and create particles at the arrival point."),
                helpText("Most temporary feedback is sent through action bar text instead of chat.")
        ));
        if (includeAdmin) {
            pages.add(helpPage("Admin",
                    helpTitle("Admin"),
                    helpLine("/codex give <player> * [amount]", "Give all give-command items; overflow drops at player feet."),
                    helpLine("/codex give <player> item|essence * [amount]", "Give all items or all essence types."),
                    helpLine("/codex give <player> template * <level|*> [amount]", "Give templates in bulk."),
                    helpLine("/codex learn|unlearn|reset|inspect", "Manage player Codex knowledge."),
                    helpLine("/codex reload", "Reload plugin configuration.")
            ));
        }
        return pages;
    }

    private HelpPage helpPage(String title, Component... lines) {
        return new HelpPage(title, helpSlug(title), List.of(lines));
    }

    private int helpPageNumber(String arg, List<HelpPage> pages) {
        try {
            return Integer.parseInt(arg);
        } catch (NumberFormatException ignored) {
            String slug = helpSlug(arg);
            for (int i = 0; i < pages.size(); i++) {
                if (pages.get(i).slug().equals(slug)) return i + 1;
            }
            return -1;
        }
    }

    private String helpSlug(String title) {
        return title.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
    }

    private Component helpNav(int page, int totalPages) {
        Component nav = Component.empty();
        if (page > 1) {
            nav = nav.append(Component.text("[Prev]", NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand("/codex help " + (page - 1))));
        } else {
            nav = nav.append(Component.text("[Prev]", NamedTextColor.DARK_GRAY));
        }
        nav = nav.append(Component.text("  /codex help <page>  ", NamedTextColor.GRAY));
        if (page < totalPages) {
            nav = nav.append(Component.text("[Next]", NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand("/codex help " + (page + 1))));
        } else {
            nav = nav.append(Component.text("[Next]", NamedTextColor.DARK_GRAY));
        }
        return nav;
    }

    private Component helpTitle(String text) {
        return Component.text(text, NamedTextColor.YELLOW)
                .decoration(TextDecoration.BOLD, true)
                .decoration(TextDecoration.ITALIC, false);
    }

    private Component helpLine(String command, String description) {
        return Component.text(command, NamedTextColor.AQUA)
                .decoration(TextDecoration.ITALIC, false)
                .append(helpRichText(" - " + description));
    }

    private Component helpText(String text) {
        return helpRichText(text);
    }

    private Component helpRichText(String text) {
        Component out = Component.empty();
        String lower = text.toLowerCase();
        int index = 0;
        while (index < text.length()) {
            HelpTerm match = null;
            for (HelpTerm term : HELP_ITEM_TERMS) {
                if (lower.startsWith(term.text().toLowerCase(), index)) {
                    match = term;
                    break;
                }
            }
            if (match == null) {
                int next = nextHelpTermIndex(lower, index + 1);
                out = out.append(Component.text(text.substring(index, next), NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false));
                index = next;
            } else {
                int end = index + match.text().length();
                out = out.append(Component.text(text.substring(index, end), match.color())
                        .decoration(TextDecoration.ITALIC, false));
                index = end;
            }
        }
        return out;
    }

    private int nextHelpTermIndex(String lower, int from) {
        int next = lower.length();
        for (HelpTerm term : HELP_ITEM_TERMS) {
            int found = lower.indexOf(term.text().toLowerCase(), from);
            if (found >= 0 && found < next) {
                next = found;
            }
        }
        return next;
    }

    private record HelpTerm(String text, NamedTextColor color) {
    }

    private record HelpPage(String title, String slug, List<Component> lines) {
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String label, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(List.of("help", "anchors"));
            if (sender.hasPermission("arcanecodex.admin")) {
                completions.addAll(List.of("reload", "give", "learn", "unlearn", "reset", "inspect", "kit"));
            }
        } else if (args.length == 2 && "help".equalsIgnoreCase(args[0])) {
            List<HelpPage> helpPages = helpPages(sender.hasPermission("arcanecodex.admin"));
            for (int i = 1; i <= helpPages.size(); i++) {
                completions.add(String.valueOf(i));
            }
            helpPages.forEach(page -> completions.add(page.slug()));
        } else if (args.length == 2 && List.of("give", "learn", "unlearn", "reset", "inspect").contains(args[0].toLowerCase())) {
            // Player name completion
            return null; // Bukkit default player completion
        } else if (args.length == 3 && "give".equalsIgnoreCase(args[0])) {
            completions.addAll(List.of("*", "template", "essence", "item"));
        } else if (args.length == 3 && "learn".equalsIgnoreCase(args[0])) {
            completions.add("*");
            plugin.getEnchantmentRegistry().getAllEnchantments()
                    .forEach(e -> completions.add(e.key()));
        } else if (args.length == 3 && "unlearn".equalsIgnoreCase(args[0])) {
            completions.add("*");
            plugin.getEnchantmentRegistry().getAllEnchantments()
                    .forEach(e -> completions.add(e.key()));
        } else if (args.length == 4 && "give".equalsIgnoreCase(args[0])) {
            if ("essence".equalsIgnoreCase(args[2])) {
                completions.addAll(List.of("*", "combat", "defense", "mining", "arcane",
                        "aquatic", "nether", "ender", "ranged", "movement"));
            } else if ("item".equalsIgnoreCase(args[2])) {
                completions.add("*");
                completions.addAll(ARCANE_ITEM_IDS);
            } else if ("template".equalsIgnoreCase(args[2])) {
                completions.add("*");
                plugin.getEnchantmentRegistry().getAllEnchantments()
                        .forEach(e -> completions.add(e.key()));
            } else if ("*".equals(args[2])) {
                completions.addAll(List.of("1", "2", "4", "8", "16", "32", "64"));
            }
        } else if (args.length == 4 && "learn".equalsIgnoreCase(args[0])) {
            if ("*".equals(args[2])) {
                completions.addAll(List.of("*", "1", "2", "3", "4", "5"));
            } else {
                EnchantmentData data = plugin.getEnchantmentRegistry().getEnchantment(args[2].toLowerCase());
                if (data != null) {
                    completions.add("*");
                    for (int i = 1; i <= data.maxLevel(); i++) {
                        completions.add(String.valueOf(i));
                    }
                }
            }
        } else if (args.length == 5 && "give".equalsIgnoreCase(args[0])) {
            if ("template".equalsIgnoreCase(args[2])) {
                if ("*".equals(args[3])) {
                    completions.addAll(List.of("*", "1", "2", "3", "4", "5"));
                } else {
                    EnchantmentData data = plugin.getEnchantmentRegistry().getEnchantment(args[3].toLowerCase());
                    if (data != null) {
                        for (int i = 1; i <= data.maxLevel(); i++) {
                            completions.add(String.valueOf(i));
                        }
                    }
                }
            } else if ("essence".equalsIgnoreCase(args[2]) || "item".equalsIgnoreCase(args[2])) {
                completions.addAll(List.of("1", "2", "4", "8", "16", "32", "64"));
            }
        } else if (args.length == 6 && "give".equalsIgnoreCase(args[0])
                && "template".equalsIgnoreCase(args[2])) {
            completions.addAll(List.of("1", "2", "4", "8", "16", "32", "64"));
        }

        String prefix = args[args.length - 1].toLowerCase();
        return completions.stream()
                .filter(s -> s.toLowerCase().startsWith(prefix))
                .collect(Collectors.toList());
    }

    private int parseInt(String s, CommandSender sender) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            sender.sendMessage(Component.text("Invalid number: " + s, NamedTextColor.RED));
            return -1;
        }
    }

    private boolean consumeArcaneItem(Player player, String id, int amount) {
        int available = countArcaneItem(player, id);
        if (available < amount) return false;

        int remaining = amount;
        var contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (!plugin.getArcaneItems().is(item, id)) continue;
            int take = Math.min(remaining, item.getAmount());
            item.setAmount(item.getAmount() - take);
            remaining -= take;
        }
        return true;
    }

    private int countArcaneItem(Player player, String id) {
        int available = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (plugin.getArcaneItems().is(item, id)) available += item.getAmount();
        }
        return available;
    }

    private boolean consumeHeldArcaneItem(Player player, String id, int amount) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!plugin.getArcaneItems().is(held, id)) return false;
        held.setAmount(Math.max(0, held.getAmount() - amount));
        return true;
    }

    /** Convert integer to Roman numeral (I-V range). */
    public static String toRoman(int num) {
        return switch (num) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(num);
        };
    }
}
