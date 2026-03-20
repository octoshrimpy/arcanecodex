package com.arcanecodex.commands;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.codex.PlayerCodex;
import com.arcanecodex.enchanting.EnchantmentData;
import com.arcanecodex.enchanting.EssenceDust;
import com.arcanecodex.transmutation.TransmuteHandler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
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
 *   /codex give <player> template <enchant> <level> [amount]  — Give template items
 *   /codex give <player> essence <type> [amount]              — Give essence dust
 *   /codex learn <player> <enchantment> <level>               — Force-learn enchantment
 *   /codex reset <player>                                     — Reset player's codex
 *   /codex inspect <player>                                   — View player's known enchantments
 */
public class CodexCommand implements CommandExecutor, TabCompleter {

    private final ArcaneCodex plugin;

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
            case "help" -> {
                sendHelp(sender);
                yield true;
            }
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
            case "learn" -> handleLearn(sender, args);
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

        // /codex give <player> template <enchant> <level> [amount]
        // /codex give <player> essence <type> [amount]
        if (args.length < 4) {
            sender.sendMessage(Component.text(
                    "Usage: /codex give <player> <template|essence> <type> [level] [amount]",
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
            case "template" -> {
                if (args.length < 5) {
                    sender.sendMessage(Component.text(
                            "Usage: /codex give <player> template <enchantment> <level> [amount]",
                            NamedTextColor.RED));
                    return true;
                }
                String enchantment = args[3].toLowerCase();
                int level = parseInt(args[4], sender);
                if (level <= 0) return true;
                int amount = args.length >= 6 ? parseInt(args[5], sender) : 1;
                if (amount <= 0) return true;

                var item = plugin.getTemplateItem().createTemplate(enchantment, level);
                if (item == null) {
                    sender.sendMessage(Component.text("Unknown enchantment: " + enchantment, NamedTextColor.RED));
                    return true;
                }
                item.setAmount(amount);
                target.getInventory().addItem(item);
                sender.sendMessage(Component.text(
                        "Gave " + amount + "x " + enchantment + " " + level + " template to " + target.getName(),
                        NamedTextColor.GREEN));
            }
            case "essence" -> {
                String essenceType = args[3].toLowerCase();
                int amount = args.length >= 5 ? parseInt(args[4], sender) : 1;
                if (amount <= 0) return true;

                var item = plugin.getEssenceDust().createEssence(essenceType);
                if (item == null) {
                    sender.sendMessage(Component.text("Unknown essence type: " + essenceType, NamedTextColor.RED));
                    return true;
                }
                item.setAmount(amount);
                target.getInventory().addItem(item);
                sender.sendMessage(Component.text(
                        "Gave " + amount + "x " + essenceType + " essence to " + target.getName(),
                        NamedTextColor.GREEN));
            }
            default -> sender.sendMessage(Component.text(
                    "Unknown item type. Use 'template' or 'essence'.", NamedTextColor.RED));
        }

        return true;
    }

    private boolean handleLearn(CommandSender sender, String[] args) {
        if (!sender.hasPermission("arcanecodex.admin.learn")) {
            sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
            return true;
        }

        // /codex learn <player> <enchantment> <level>
        if (args.length < 4) {
            sender.sendMessage(Component.text(
                    "Usage: /codex learn <player> <enchantment> <level>", NamedTextColor.RED));
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(Component.text("Player not found: " + args[1], NamedTextColor.RED));
            return true;
        }

        String enchantment = args[2].toLowerCase();
        int level = parseInt(args[3], sender);
        if (level <= 0) return true;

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
                inv.addItem(essence);
                count++;
            }
        }

        // Codex item
        {
            ItemStack codex = new ItemStack(Material.WRITTEN_BOOK);
            var meta = codex.getItemMeta();
            meta.displayName(Component.text("Enchanter's Codex", net.kyori.adventure.text.format.NamedTextColor.DARK_PURPLE)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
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
            meta.getPersistentDataContainer().set(plugin.key("chisel"), PersistentDataType.BYTE, (byte) 1);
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

        // Nether Star Fragment
        {
            ItemStack fragment = new ItemStack(Material.QUARTZ);
            var meta = fragment.getItemMeta();
            meta.displayName(Component.text("Nether Star Fragment", NamedTextColor.YELLOW)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(plugin.key("nether_star_fragment"), PersistentDataType.BOOLEAN, true);
            fragment.setItemMeta(meta);
            inv.addItem(fragment);
            count++;
        }

        // All catalyst tiers
        inv.addItem(new ItemStack(Material.LAPIS_LAZULI, 4));
        inv.addItem(new ItemStack(Material.LAPIS_BLOCK, 4));
        inv.addItem(new ItemStack(Material.AMETHYST_BLOCK, 4));
        inv.addItem(new ItemStack(Material.EMERALD_BLOCK, 4));
        inv.addItem(new ItemStack(Material.DIAMOND_BLOCK, 4));

        sender.sendMessage(Component.text("Gave ArcaneCodex test kit (" + count + " custom items + catalysts).",
                NamedTextColor.GREEN));
        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(Component.text("─── ArcaneCodex Commands ───", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("/codex", NamedTextColor.AQUA)
                .append(Component.text(" — Open your Codex", NamedTextColor.GRAY)));
        if (sender.hasPermission("arcanecodex.admin")) {
            sender.sendMessage(Component.text("/codex reload", NamedTextColor.AQUA)
                    .append(Component.text(" — Reload config", NamedTextColor.GRAY)));
            sender.sendMessage(Component.text("/codex give <player> <template|essence> ...", NamedTextColor.AQUA)
                    .append(Component.text(" — Give items", NamedTextColor.GRAY)));
            sender.sendMessage(Component.text("/codex learn <player> <enchant> <level>", NamedTextColor.AQUA)
                    .append(Component.text(" — Force-learn", NamedTextColor.GRAY)));
            sender.sendMessage(Component.text("/codex reset <player>", NamedTextColor.AQUA)
                    .append(Component.text(" — Reset codex", NamedTextColor.GRAY)));
            sender.sendMessage(Component.text("/codex inspect <player>", NamedTextColor.AQUA)
                    .append(Component.text(" — View codex", NamedTextColor.GRAY)));
            sender.sendMessage(Component.text("/codex kit", NamedTextColor.AQUA)
                    .append(Component.text(" — Give all plugin items (testing)", NamedTextColor.GRAY)));
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String label, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.add("help");
            if (sender.hasPermission("arcanecodex.admin")) {
                completions.addAll(List.of("reload", "give", "learn", "reset", "inspect", "kit"));
            }
        } else if (args.length == 2 && List.of("give", "learn", "reset", "inspect").contains(args[0].toLowerCase())) {
            // Player name completion
            return null; // Bukkit default player completion
        } else if (args.length == 3 && "give".equalsIgnoreCase(args[0])) {
            completions.addAll(List.of("template", "essence"));
        } else if (args.length == 3 && "learn".equalsIgnoreCase(args[0])) {
            plugin.getEnchantmentRegistry().getAllEnchantments()
                    .forEach(e -> completions.add(e.key()));
        } else if (args.length == 4 && "give".equalsIgnoreCase(args[0])) {
            if ("essence".equalsIgnoreCase(args[2])) {
                completions.addAll(List.of("combat", "defense", "mining", "arcane",
                        "aquatic", "nether", "ender", "ranged", "movement"));
            } else if ("template".equalsIgnoreCase(args[2])) {
                plugin.getEnchantmentRegistry().getAllEnchantments()
                        .forEach(e -> completions.add(e.key()));
            }
        } else if (args.length == 4 && "learn".equalsIgnoreCase(args[0])) {
            EnchantmentData data = plugin.getEnchantmentRegistry().getEnchantment(args[2].toLowerCase());
            if (data != null) {
                for (int i = 1; i <= data.maxLevel(); i++) {
                    completions.add(String.valueOf(i));
                }
            }
        } else if (args.length == 5 && "give".equalsIgnoreCase(args[0])) {
            if ("template".equalsIgnoreCase(args[2])) {
                EnchantmentData data = plugin.getEnchantmentRegistry().getEnchantment(args[3].toLowerCase());
                if (data != null) {
                    for (int i = 1; i <= data.maxLevel(); i++) {
                        completions.add(String.valueOf(i));
                    }
                }
            } else if ("essence".equalsIgnoreCase(args[2])) {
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
