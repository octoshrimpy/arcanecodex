package com.arcanecodex.codex;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.commands.CodexCommand;
import com.arcanecodex.enchanting.EnchantmentData;
import com.arcanecodex.enchanting.EnchantmentRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import java.util.*;

/**
 * Builds the Codex written book — a paginated enchantment encyclopedia.
 *
 * Layout:
 *   Page 1: Summary (known/total, progress by school)
 *   Pages 2+: Enchantments grouped by school, one school per page.
 *             Known enchantments: colored name + level + applicable items + conflicts
 *             Unknown enchantments: "???" + school hint + location hint
 *
 * Displayed by calling player.openBook(item) with a WRITTEN_BOOK ItemStack.
 * This is read-only and immersive — no clicking required.
 */
public class CodexGUI {

    private final ArcaneCodex plugin;

    /** Ordered school display names */
    private static final List<String> SCHOOL_ORDER = List.of(
            "combat", "defense", "mining", "arcane",
            "aquatic", "ranged", "movement", "nether", "ender"
    );

    public CodexGUI(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    /**
     * Build the Codex book ItemStack for a player and open it.
     */
    public void openFor(Player player) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        writePages(player, book);
        player.openBook(book);
    }

    /**
     * Write current knowledge pages into an existing Codex ItemStack's BookMeta.
     * Used to keep the physical book item up-to-date before native lectern interactions.
     */
    public void writePages(Player player, ItemStack codexItem) {
        PlayerCodex codex = plugin.getCodexManager().getCodex(player);
        EnchantmentRegistry registry = plugin.getEnchantmentRegistry();

        BookMeta meta = (BookMeta) codexItem.getItemMeta();
        if (meta == null) meta = (BookMeta) new ItemStack(Material.WRITTEN_BOOK).getItemMeta();

        meta.setTitle("Enchanter's Codex");
        meta.setAuthor(player.getName());
        meta.setGeneration(BookMeta.Generation.ORIGINAL);

        List<Component> pages = new ArrayList<>();

        // Page 1: Summary
        pages.add(buildSummaryPage(codex, registry));

        // Pages 2+: One page per school
        for (String school : SCHOOL_ORDER) {
            List<EnchantmentData> schoolEnchants = registry.getAllEnchantments().stream()
                    .filter(e -> e.essenceType().equals(school))
                    .sorted(Comparator.comparing(EnchantmentData::displayName))
                    .toList();
            if (schoolEnchants.isEmpty()) continue;

            List<List<EnchantmentData>> chunks = chunkList(schoolEnchants, 4);
            for (int i = 0; i < chunks.size(); i++) {
                pages.add(buildSchoolPage(school, chunks.get(i), i, chunks.size(), codex));
            }
        }

        meta.pages(pages);
        codexItem.setItemMeta(meta);
    }

    // ─── Page Builders ───

    private Component buildSummaryPage(PlayerCodex codex, EnchantmentRegistry registry) {
        int total = registry.getAllEnchantments().size();
        int known = codex.getKnownCount();

        Component page = Component.text("✦ Enchanter's Codex ✦\n", NamedTextColor.DARK_PURPLE)
                .decoration(TextDecoration.BOLD, true)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text("─────────────\n", NamedTextColor.GRAY)
                        .decoration(TextDecoration.BOLD, false))
                .append(Component.text("Known: ", NamedTextColor.BLACK)
                        .decoration(TextDecoration.BOLD, false))
                .append(Component.text(known + "/" + total + "\n", NamedTextColor.DARK_GREEN)
                        .decoration(TextDecoration.BOLD, false))
                .append(Component.text("─────────────\n", NamedTextColor.GRAY));

        // Progress per school
        Component schools = Component.empty();
        for (String school : SCHOOL_ORDER) {
            long schoolTotal = registry.getAllEnchantments().stream()
                    .filter(e -> e.essenceType().equals(school)).count();
            long schoolKnown = registry.getAllEnchantments().stream()
                    .filter(e -> e.essenceType().equals(school) && codex.knows(e.key()))
                    .count();

            NamedTextColor color = schoolKnown == schoolTotal ? NamedTextColor.DARK_GREEN : NamedTextColor.DARK_GRAY;
            String check = schoolKnown == schoolTotal ? "✓ " : "  ";
            schools = schools.append(Component.text(
                    check + capitalize(school) + ": " + schoolKnown + "/" + schoolTotal + "\n",
                    color).decoration(TextDecoration.ITALIC, false));
        }

        return page.append(schools);
    }

    private Component buildSchoolPage(String school, List<EnchantmentData> enchants,
                                       int chunkIndex, int totalChunks, PlayerCodex codex) {
        String header = capitalize(school);
        if (totalChunks > 1) header += " (" + (chunkIndex + 1) + "/" + totalChunks + ")";

        Component page = Component.text("[ " + header + " ]\n", schoolColor(school))
                .decoration(TextDecoration.BOLD, true)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text("─────────────\n", NamedTextColor.GRAY)
                        .decoration(TextDecoration.BOLD, false));

        for (EnchantmentData data : enchants) {
            boolean known = codex.knows(data.key());
            int level = codex.getKnownLevel(data.key());

            if (known) {
                String levelStr = level < data.maxLevel()
                        ? CodexCommand.toRoman(level) + "/" + CodexCommand.toRoman(data.maxLevel())
                        : CodexCommand.toRoman(level) + " ✓";
                page = page.append(
                        Component.text("◆ " + data.displayName() + " " + levelStr + "\n", schoolColor(school))
                                .decoration(TextDecoration.BOLD, false)
                                .decoration(TextDecoration.ITALIC, false));
                page = page.append(
                        Component.text("  " + data.applicableItems() + "\n", NamedTextColor.DARK_GRAY)
                                .decoration(TextDecoration.ITALIC, false));
                if (!data.conflicts().isEmpty()) {
                    String conflictList = String.join(", ", data.conflicts());
                    page = page.append(
                            Component.text("  ✗ " + conflictList + "\n", NamedTextColor.DARK_RED)
                                    .decoration(TextDecoration.ITALIC, false));
                }
            } else {
                page = page.append(
                        Component.text("◇ ???\n", NamedTextColor.DARK_GRAY)
                                .decoration(TextDecoration.BOLD, false)
                                .decoration(TextDecoration.ITALIC, false));
                if (data.locationHint() != null) {
                    page = page.append(
                            Component.text("  " + data.locationHint() + "\n", NamedTextColor.GRAY)
                                    .decoration(TextDecoration.BOLD, false)
                                    .decoration(TextDecoration.ITALIC, true));
                }
            }
            page = page.append(Component.text("\n", NamedTextColor.BLACK));
        }

        return page;
    }

    // ─── Utilities ───

    private static <T> List<List<T>> chunkList(List<T> list, int chunkSize) {
        List<List<T>> chunks = new ArrayList<>();
        for (int i = 0; i < list.size(); i += chunkSize) {
            chunks.add(list.subList(i, Math.min(i + chunkSize, list.size())));
        }
        return chunks;
    }

    private NamedTextColor schoolColor(String school) {
        return switch (school) {
            case "combat" -> NamedTextColor.DARK_RED;
            case "defense" -> NamedTextColor.DARK_BLUE;
            case "mining" -> NamedTextColor.GOLD;
            case "arcane" -> NamedTextColor.DARK_PURPLE;
            case "aquatic" -> NamedTextColor.DARK_AQUA;
            case "nether" -> NamedTextColor.RED;
            case "ender" -> NamedTextColor.DARK_PURPLE;
            case "ranged" -> NamedTextColor.GRAY;
            case "movement" -> NamedTextColor.GREEN;
            default -> NamedTextColor.BLACK;
        };
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
