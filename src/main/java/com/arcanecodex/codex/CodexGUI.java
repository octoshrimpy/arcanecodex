package com.arcanecodex.codex;

import com.arcanecodex.ArcaneCodex;
import com.arcanecodex.commands.CodexCommand;
import com.arcanecodex.enchanting.EnchantmentData;
import com.arcanecodex.enchanting.EnchantmentRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.persistence.PersistentDataType;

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

    /** Short description shown on hover for each known enchantment in the Codex. */
    private static final Map<String, String> DESCRIPTIONS = Map.ofEntries(
        Map.entry("sharpness",             "Increases melee damage"),
        Map.entry("smite",                 "Deals extra damage to undead"),
        Map.entry("bane_of_arthropods",    "Deals extra damage to arthropods"),
        Map.entry("knockback",             "Knocks enemies back on hit"),
        Map.entry("fire_aspect",           "Sets enemies on fire"),
        Map.entry("looting",               "Increases mob drop quantity"),
        Map.entry("sweeping_edge",         "Boosts sweeping attack damage"),
        Map.entry("density",               "Increases mace fall damage bonus"),
        Map.entry("breach",                "Reduces enemy armor effectiveness"),
        Map.entry("wind_burst",            "Launches you upward on mace hit"),
        Map.entry("protection",            "Reduces all damage taken"),
        Map.entry("fire_protection",       "Reduces fire damage taken"),
        Map.entry("blast_protection",      "Reduces explosion damage taken"),
        Map.entry("projectile_protection", "Reduces projectile damage taken"),
        Map.entry("thorns",                "Damages attackers when hit"),
        Map.entry("feather_falling",       "Reduces fall damage"),
        Map.entry("efficiency",            "Increases tool mining speed"),
        Map.entry("fortune",               "Increases block drop quantity"),
        Map.entry("silk_touch",            "Harvests blocks in their natural form"),
        Map.entry("unbreaking",            "Reduces item durability loss"),
        Map.entry("mending",               "Repairs gear using experience orbs"),
        Map.entry("infinity",              "Arrows are not consumed on use"),
        Map.entry("lure",                  "Decreases fishing wait time"),
        Map.entry("luck_of_the_sea",       "Increases fishing treasure chance"),
        Map.entry("respiration",           "Extends underwater breathing time"),
        Map.entry("aqua_affinity",         "Increases underwater mining speed"),
        Map.entry("depth_strider",         "Increases movement speed underwater"),
        Map.entry("impaling",              "Deals extra damage to aquatic mobs"),
        Map.entry("riptide",               "Launches you when thrown in water or rain"),
        Map.entry("loyalty",               "Trident returns after being thrown"),
        Map.entry("channeling",            "Summons lightning on hit during storms"),
        Map.entry("power",                 "Increases bow damage"),
        Map.entry("punch",                 "Knocks back enemies hit by arrows"),
        Map.entry("flame",                 "Sets enemies on fire with arrows"),
        Map.entry("piercing",              "Arrows pass through multiple entities"),
        Map.entry("multishot",             "Fires three arrows at once"),
        Map.entry("quick_charge",          "Reduces crossbow reload time"),
        Map.entry("soul_speed",            "Increases speed on soul sand and soil"),
        Map.entry("swift_sneak",           "Increases movement speed while sneaking"),
        Map.entry("frost_walker",          "Turns water to ice beneath your feet"),
        Map.entry("vanishing_curse",       "Item disappears on death"),
        Map.entry("binding_curse",         "Cannot remove this item from its slot")
    );

    /** Ordered school display names */
    private static final List<String> SCHOOL_ORDER = List.of(
            "combat", "defense", "mining", "arcane",
            "aquatic", "ranged", "movement", "ender"
    );

    public CodexGUI(ArcaneCodex plugin) {
        this.plugin = plugin;
    }

    /**
     * Build the Codex book ItemStack for a player and open it.
     */
    public void openFor(Player player) {
        NamespacedKey seenKey = plugin.key("codex_seen");
        if (!player.getPersistentDataContainer().has(seenKey)) {
            player.getPersistentDataContainer().set(seenKey, PersistentDataType.BYTE, (byte) 1);
            player.sendMessage(Component.text("New to ArcaneCodex? Run ", NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false)
                    .append(Component.text("/codex help", NamedTextColor.GOLD)
                            .decoration(TextDecoration.ITALIC, false)
                            .clickEvent(ClickEvent.runCommand("/codex help")))
                    .append(Component.text(" for the basics.", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false)));
        }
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

        // Pre-compute school → first page number (1-indexed) so summary can link to them
        Map<String, Integer> schoolPageMap = new LinkedHashMap<>();
        int pageNum = 2; // page 1 is the summary
        for (String school : SCHOOL_ORDER) {
            List<EnchantmentData> schoolEnchants = registry.getAllEnchantments().stream()
                    .filter(e -> e.essenceType().equals(school))
                    .sorted(Comparator.comparing(EnchantmentData::displayName))
                    .toList();
            if (schoolEnchants.isEmpty()) continue;
            schoolPageMap.put(school, pageNum);
            pageNum += chunkList(schoolEnchants, 4).size();
        }

        List<Component> pages = new ArrayList<>();

        // Page 1: Summary (with school hotlinks)
        pages.add(buildSummaryPage(codex, registry, schoolPageMap));

        // Pages 2+: One page per school
        for (String school : SCHOOL_ORDER) {
            List<EnchantmentData> schoolEnchants = registry.getAllEnchantments().stream()
                    .filter(e -> e.essenceType().equals(school))
                    .sorted(Comparator.comparing(EnchantmentData::displayName))
                    .toList();
            if (schoolEnchants.isEmpty()) continue;

            List<List<EnchantmentData>> chunks = chunkList(schoolEnchants, 4);
            for (int i = 0; i < chunks.size(); i++) {
                pages.add(buildSchoolPage(school, chunks.get(i), i, chunks.size(), codex, registry));
            }
        }

        meta.pages(pages);
        codexItem.setItemMeta(meta);
    }

    // ─── Page Builders ───

    private Component buildSummaryPage(PlayerCodex codex, EnchantmentRegistry registry,
                                        Map<String, Integer> schoolPageMap) {
        int total = registry.getAllEnchantments().size();
        int known = codex.getKnownCount();

        Component page = Component.text("✦ Codex ✦\n", NamedTextColor.DARK_PURPLE)
                .decoration(TextDecoration.BOLD, true)
                .decoration(TextDecoration.ITALIC, false)
                .append(Component.text("────────────\n", NamedTextColor.GRAY)
                        .decoration(TextDecoration.BOLD, false))
                .append(Component.text("Known: ", NamedTextColor.BLACK)
                        .decoration(TextDecoration.BOLD, false))
                .append(Component.text(known + "/" + total + "\n", NamedTextColor.DARK_GREEN)
                        .decoration(TextDecoration.BOLD, false))
                .append(Component.text("────────────\n\n", NamedTextColor.GRAY)
                        .decoration(TextDecoration.BOLD, false));

        // Progress per school, each line is a hotlink to that school's first page
        Component schools = Component.empty();
        for (String school : SCHOOL_ORDER) {
            long schoolTotal = registry.getAllEnchantments().stream()
                    .filter(e -> e.essenceType().equals(school)).count();
            if (schoolTotal == 0) continue;
            long schoolKnown = registry.getAllEnchantments().stream()
                    .filter(e -> e.essenceType().equals(school) && codex.knows(e.key()))
                    .count();

            boolean complete = schoolKnown == schoolTotal;
            NamedTextColor countColor = complete ? schoolColor(school) : NamedTextColor.DARK_GRAY;
            NamedTextColor nameColor = complete ? NamedTextColor.DARK_GREEN : NamedTextColor.DARK_GRAY;

            Component schoolLine = Component.text("◆ ", schoolColor(school))
                    .decoration(TextDecoration.BOLD, false)
                    .decoration(TextDecoration.ITALIC, false)
                    .append(Component.text(schoolKnown + "/" + schoolTotal + " ", countColor)
                            .decoration(TextDecoration.BOLD, false)
                            .decoration(TextDecoration.ITALIC, false))
                    .append(Component.text(capitalize(school) + " ", nameColor)
                            .decoration(TextDecoration.BOLD, false)
                            .decoration(TextDecoration.ITALIC, false))
                    .append(Component.text("⏩\n", NamedTextColor.GRAY)
                            .decoration(TextDecoration.BOLD, false)
                            .decoration(TextDecoration.ITALIC, false));

            Integer targetPage = schoolPageMap.get(school);
            if (targetPage != null) {
                schoolLine = schoolLine.clickEvent(ClickEvent.changePage(targetPage));
            }

            schools = schools.append(schoolLine);
        }

        return page.append(schools);
    }

    private Component buildSchoolPage(String school, List<EnchantmentData> enchants,
                                       int chunkIndex, int totalChunks, PlayerCodex codex,
                                       EnchantmentRegistry registry) {
        String header = capitalize(school);
        if (totalChunks > 1) header += " " + (chunkIndex + 1) + "/" + totalChunks;

        Component backArrow = Component.text("← ", NamedTextColor.GRAY)
                .decoration(TextDecoration.BOLD, false)
                .decoration(TextDecoration.ITALIC, false)
                .hoverEvent(HoverEvent.showText(Component.text("back to index", NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false)))
                .clickEvent(ClickEvent.changePage(1));

        Component page = Component.empty()
                .append(backArrow)
                .append(Component.text("[ " + header + " ]\n", schoolColor(school))
                        .decoration(TextDecoration.BOLD, true)
                        .decoration(TextDecoration.ITALIC, false))
                .append(Component.text("────────────\n", NamedTextColor.GRAY)
                        .decoration(TextDecoration.BOLD, false));

        for (EnchantmentData data : enchants) {
            boolean known = codex.knows(data.key());
            int level = codex.getKnownLevel(data.key());

            if (known) {
                String levelLine = level < data.maxLevel()
                        ? (level == 1 ? "I/?" : "I-" + CodexCommand.toRoman(level) + "/?")
                        : "I-" + CodexCommand.toRoman(level);
                String desc = DESCRIPTIONS.getOrDefault(data.key(), "");
                Component hoverText = Component.text(levelLine + "\n", schoolColor(school))
                        .decoration(TextDecoration.BOLD, false)
                        .decoration(TextDecoration.ITALIC, false)
                        .append(Component.text(desc, NamedTextColor.WHITE)
                                .decoration(TextDecoration.ITALIC, false));
                if (data.locationHint() != null) {
                    hoverText = hoverText.append(Component.text("\n" + data.locationHint(), NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, true));
                }
                if (!data.conflicts().isEmpty()) {
                    Component conflictsSection = Component.text("\nConflicts:", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false);
                    for (String conflict : data.conflicts()) {
                        EnchantmentData conflictData = registry.getEnchantment(conflict);
                        conflictsSection = conflictsSection
                                .append(Component.text("\n - ", NamedTextColor.DARK_RED)
                                        .decoration(TextDecoration.ITALIC, false))
                                .append(conflictNameComponent(conflict, conflictData, codex));
                    }
                    hoverText = hoverText.append(conflictsSection);
                }
                Component nameComponent = Component.text("◆ " + data.displayName() + "\n", schoolColor(school))
                        .decoration(TextDecoration.BOLD, true)
                        .decoration(TextDecoration.ITALIC, false)
                        .hoverEvent(HoverEvent.showText(hoverText));
                page = page.append(nameComponent);
                page = page.append(
                        Component.text("  " + data.applicableItems() + "\n", NamedTextColor.DARK_GRAY)
                                .decoration(TextDecoration.BOLD, false)
                                .decoration(TextDecoration.ITALIC, false));
            } else {
                Random enchantRand = new Random(data.key().hashCode());
                Component magicName = Component.text("◇ ", schoolColor(school))
                        .decoration(TextDecoration.BOLD, false)
                        .decoration(TextDecoration.ITALIC, false)
                        .append(randomGalactic(registry, enchantRand, schoolColor(school)))
                        .append(Component.text("\n"));
                if (data.locationHint() != null) {
                    magicName = magicName.hoverEvent(HoverEvent.showText(
                            Component.text(data.locationHint(), NamedTextColor.GRAY)
                                    .decoration(TextDecoration.ITALIC, true)));
                }
                page = page.append(magicName)
                        .append(Component.text("\n", NamedTextColor.BLACK));
            }
            page = page.append(Component.text("\n", NamedTextColor.BLACK));
        }

        return page;
    }

    // ─── Utilities ───

    /** Standard Galactic Alphabet symbols for unknown enchantment display. */
    private static final char[] GALACTIC_CHARS = {
        'ᚠ', 'ᚢ', 'ᚦ', 'ᚨ', 'ᚱ', 'ᚲ', 'ᚷ', 'ᚹ', 'ᚺ', 'ᚾ',
        'ᛁ', 'ᛇ', 'ᛈ', 'ᛉ', 'ᛊ', 'ᛏ', 'ᛒ', 'ᛖ', 'ᛗ', 'ᛚ', 'ᛞ', 'ᛟ',
        'ɸ', 'Ⴣ', 'ɨ', '⚐', 'თ', 'ᛷ', 'ᛲ', 'ᛳ', 'ᛯ', 'ʞ',
        '⸘', '‼', '⁂', 'Δ', 'Ξ', 'þ', 'ω', 'Ђ', '⚓', 'ს', 'ʆ', '☄', '⌛', '☆', '◎'
    };

/** Picks a random enchantment display name and replaces each non-space character
     *  with a random Galactic symbol in the given school color. */
    private Component randomGalactic(EnchantmentRegistry registry, Random rand, NamedTextColor color) {
        List<EnchantmentData> all = new ArrayList<>(registry.getAllEnchantments());
        String template = all.get(rand.nextInt(all.size())).displayName();
        return galacticFromTemplate(template, rand, color);
    }

    private Component conflictNameComponent(String conflictKey, EnchantmentData conflictData, PlayerCodex codex) {
        if (conflictData == null) {
            return Component.text(conflictKey, NamedTextColor.DARK_RED)
                    .decoration(TextDecoration.ITALIC, false);
        }
        if (codex.knows(conflictData.key())) {
            return Component.text(conflictData.displayName(), NamedTextColor.DARK_RED)
                    .decoration(TextDecoration.ITALIC, false);
        }
        return galacticFromTemplate(conflictData.displayName(),
                new Random(conflictKey.hashCode()), schoolColor(conflictData.essenceType()));
    }

    private Component galacticFromTemplate(String template, Random rand, NamedTextColor color) {
        Component result = Component.empty();
        int totalChars = 0;
        String[] words = template.split(" ");
        for (int w = 0; w < words.length; w++) {
            if (totalChars >= 14) break;
            if (w > 0) {
                result = result.append(Component.text(" "));
                totalChars++;
            }
            int wordLen = Math.min(words[w].length(), 4);
            for (int i = 0; i < wordLen && totalChars < 14; i++) {
                char glyph = GALACTIC_CHARS[rand.nextInt(GALACTIC_CHARS.length)];
                result = result.append(Component.text(String.valueOf(glyph), color)
                        .decoration(TextDecoration.BOLD, false)
                        .decoration(TextDecoration.ITALIC, false));
                totalChars++;
            }
        }
        return result;
    }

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
            case "defense" -> NamedTextColor.BLUE;
            case "mining" -> NamedTextColor.DARK_GRAY;
            case "arcane" -> NamedTextColor.GOLD;
            case "aquatic" -> NamedTextColor.DARK_AQUA;
            case "ender" -> NamedTextColor.DARK_PURPLE;
            case "ranged" -> NamedTextColor.DARK_GREEN;
            case "movement" -> NamedTextColor.RED;
            default -> NamedTextColor.BLACK;
        };
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }
}
