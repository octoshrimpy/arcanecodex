package com.arcanecodex.items;

import com.arcanecodex.ArcaneCodex;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public final class ArcaneItems {

    private final ArcaneCodex plugin;
    private final NamespacedKey idKey;
    private final NamespacedKey worldKey;
    private final NamespacedKey xKey;
    private final NamespacedKey yKey;
    private final NamespacedKey zKey;
    private final NamespacedKey tomePagesKey;
    private final NamespacedKey tomeCatalystKey;
    private final NamespacedKey pageChargesKey;

    public static final String AMETHYST_DUST = "amethyst_dust";
    public static final String FERMENTED_PEARL = "fermented_pearl";
    public static final String CATALYST = "catalyst";
    public static final String SOUL_CATALYST = "soul_catalyst";
    public static final String SPELL_PAGE = "spell_page";
    public static final String RECALL_CRYSTAL = "recall_crystal";
    public static final String WAYFINDER_TOME = "wayfinder_tome";
    public static final String WAYFINDER_PAGE = "wayfinder_page";
    public static final String WAXED_WAYFINDER_PAGE = "waxed_wayfinder_page";
    public static final String WARPSTONE = "warpstone";
    public static final String WAYSTONE = "waystone";
    public static final String ENDER_LINK = "ender_link";
    public static final String SOUL_LINK = "soul_link";
    public static final String DEATHS_REACH = "deaths_reach";
    public static final String UNSTABLE_RIFT_PEARL = "unstable_rift_pearl";
    private static final Component ARCANE_CODEX_FOOTER = Component.text("Arcane Codex", NamedTextColor.DARK_GRAY)
            .decoration(TextDecoration.ITALIC, false);

    public ArcaneItems(ArcaneCodex plugin) {
        this.plugin = plugin;
        this.idKey = plugin.key("arcane_item");
        this.worldKey = plugin.key("bound_world");
        this.xKey = plugin.key("bound_x");
        this.yKey = plugin.key("bound_y");
        this.zKey = plugin.key("bound_z");
        this.tomePagesKey = plugin.key("wayfinder_tome_pages");
        this.tomeCatalystKey = plugin.key("wayfinder_tome_catalyst");
        this.pageChargesKey = plugin.key("wayfinder_page_charges");
    }

    public ItemStack create(String id) {
        return switch (id) {
            case AMETHYST_DUST -> item(Material.GLOWSTONE_DUST, id, "Amethyst Dust", NamedTextColor.LIGHT_PURPLE, 2101,
                    List.of("Memory ingredient", "Ground from Amethyst Shards"));
            case FERMENTED_PEARL -> item(Material.ENDER_PEARL, id, "Fermented Pearl", NamedTextColor.DARK_PURPLE, 2102,
                    List.of("Movement reagent", "A pearl made stable enough to fuel rituals"));
            case CATALYST -> item(Material.BLAZE_POWDER, id, "Catalyst", NamedTextColor.GOLD, 2103,
                    List.of("Universal magic fuel", "Consumed by teleportation and future rituals"));
            case SOUL_CATALYST -> item(Material.BLAZE_POWDER, id, "Soul Catalyst", NamedTextColor.DARK_RED, 2104,
                    List.of("Death-linked fuel", "Accepted only by soul and death recipes"));
            case SPELL_PAGE -> item(Material.PAPER, id, "Spell Page", NamedTextColor.AQUA, 2105,
                    List.of("Instruction ingredient", "Used to write repeatable ritual intent"));
            case RECALL_CRYSTAL -> item(Material.AMETHYST_SHARD, id, "Recall Crystal", NamedTextColor.LIGHT_PURPLE, 2201,
                    List.of("Returns to your last discovered Waystone", "Channels for 8 seconds"));
            case WAYFINDER_TOME -> {
                ItemStack tome = item(Material.WRITTEN_BOOK, id, "Wayfinder Tome", NamedTextColor.BLUE, 2202,
                        List.of("Place on a Lectern to add Pages or Catalyst", "Right-click to browse stored routes"));
                refreshWayfinderTome(tome);
                yield tome;
            }
            case WAYFINDER_PAGE -> item(Material.PAPER, id, "Wayfinder Page", NamedTextColor.BLUE, 2203,
                    List.of("Shift-right-click a Waystone to bind", "Right-click to travel to its Waystone"));
            case WAXED_WAYFINDER_PAGE -> {
                ItemStack page = item(Material.PAPER, id, "Waxed Wayfinder Page", NamedTextColor.AQUA, 22031,
                        List.of("Holds 3 Tome teleports", "Stays stitched in a Tome when depleted"));
                setWayfinderPageCharges(page, 3);
                yield page;
            }
            case WARPSTONE -> item(Material.ECHO_SHARD, id, "Warpstone", NamedTextColor.DARK_AQUA, 2204,
                    List.of("Choose any discovered Waystone", "Channels for 10 seconds"));
            case WAYSTONE -> item(Material.LODESTONE, id, "Waystone", NamedTextColor.GOLD, 2205,
                    List.of("Place, then right-click to discover", "A fixed place anchor"));
            case ENDER_LINK -> item(Material.ENDER_EYE, id, "Ender Link", NamedTextColor.DARK_PURPLE, 2206,
                    List.of("Player-to-player teleport request", "Not yet functional"));
            case SOUL_LINK -> item(Material.RECOVERY_COMPASS, id, "Soul Link", NamedTextColor.DARK_RED, 2207,
                    List.of("Bind to a Waystone before death", "Records one death location"));
            case DEATHS_REACH -> item(Material.ECHO_SHARD, id, "Death's Reach", NamedTextColor.DARK_RED, 2208,
                    List.of("Travels to your linked deathpoint", "Requires an active Soul Link"));
            case UNSTABLE_RIFT_PEARL -> item(Material.ENDER_PEARL, id, "Unstable Rift Pearl", NamedTextColor.GREEN, 2210,
                    List.of("Random safe teleport", "Lower control, lower precision"));
            default -> null;
        };
    }

    public ItemStack create(String id, int amount) {
        ItemStack item = create(id);
        if (item != null) item.setAmount(Math.max(1, Math.min(64, amount)));
        return item;
    }

    public boolean is(ItemStack item, String id) {
        return id.equals(id(item));
    }

    public String id(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
    }

    public void bindLocation(ItemStack item, Location location) {
        if (item == null || !item.hasItemMeta() || location == null || location.getWorld() == null) return;
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(worldKey, PersistentDataType.STRING, location.getWorld().getUID().toString());
        pdc.set(xKey, PersistentDataType.INTEGER, location.getBlockX());
        pdc.set(yKey, PersistentDataType.INTEGER, location.getBlockY());
        pdc.set(zKey, PersistentDataType.INTEGER, location.getBlockZ());
        List<Component> lore = loreWithoutFooter(meta);
        lore.removeIf(line -> net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(line).startsWith("Bound to "));
        String label = waystoneLabel(location);
        lore.add(0, Component.text("Bound to " + (label == null ? location.getWorld().getName() : label) + " "
                        + location.getBlockX() + ", " + (location.getBlockY() + 1) + ", " + location.getBlockZ(),
                NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        meta.setEnchantmentGlintOverride(true);
        meta.lore(withFooter(lore));
        item.setItemMeta(meta);
    }

    public Location boundLocation(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        String worldId = pdc.get(worldKey, PersistentDataType.STRING);
        Integer x = pdc.get(xKey, PersistentDataType.INTEGER);
        Integer y = pdc.get(yKey, PersistentDataType.INTEGER);
        Integer z = pdc.get(zKey, PersistentDataType.INTEGER);
        if (worldId == null || x == null || y == null || z == null) return null;
        java.util.UUID uuid;
        try {
            uuid = java.util.UUID.fromString(worldId);
        } catch (IllegalArgumentException e) {
            return null;
        }
        var world = plugin.getServer().getWorld(uuid);
        return world == null ? null : new Location(world, x + 0.5, y + 1.0, z + 0.5);
    }

    public boolean isWayfinderPage(ItemStack item) {
        String id = id(item);
        return WAYFINDER_PAGE.equals(id) || WAXED_WAYFINDER_PAGE.equals(id);
    }

    public boolean isWaxedWayfinderPage(ItemStack item) {
        return is(item, WAXED_WAYFINDER_PAGE);
    }

    public int wayfinderPageCharges(ItemStack item) {
        if (!isWaxedWayfinderPage(item)) return 0;
        Integer charges = item.getItemMeta().getPersistentDataContainer().get(pageChargesKey, PersistentDataType.INTEGER);
        return Math.max(0, charges == null ? 3 : charges);
    }

    public void setWayfinderPageCharges(ItemStack item, int charges) {
        if (!isWaxedWayfinderPage(item)) return;
        ItemMeta meta = item.getItemMeta();
        int clamped = Math.max(0, charges);
        meta.getPersistentDataContainer().set(pageChargesKey, PersistentDataType.INTEGER, clamped);
        List<Component> lore = loreWithoutFooter(meta);
        lore.removeIf(line -> net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(line).startsWith("Charges: "));
        lore.add(Component.text("Charges: " + clamped + "/3", clamped > 0 ? NamedTextColor.AQUA : NamedTextColor.RED)
                .decoration(TextDecoration.ITALIC, false));
        meta.lore(withFooter(lore));
        item.setItemMeta(meta);
    }

    public ItemStack waxWayfinderPage(ItemStack page) {
        if (!is(page, WAYFINDER_PAGE)) return null;
        ItemStack waxed = create(WAXED_WAYFINDER_PAGE);
        Location destination = boundLocation(page);
        if (destination != null) bindLocation(waxed, destination);
        setWayfinderPageCharges(waxed, 3);
        return waxed;
    }

    public boolean consumeWayfinderPageUse(ItemStack page) {
        if (isWaxedWayfinderPage(page)) {
            int charges = wayfinderPageCharges(page);
            if (charges <= 0) return false;
            setWayfinderPageCharges(page, charges - 1);
            return true;
        }
        if (is(page, WAYFINDER_PAGE)) {
            page.setAmount(page.getAmount() - 1);
            return true;
        }
        return false;
    }

    public int wayfinderPageCount(ItemStack tome) {
        return tomePageEntries(tome).size();
    }

    public int wayfinderCatalystCount(ItemStack tome) {
        if (!is(tome, WAYFINDER_TOME)) return 0;
        Integer count = tome.getItemMeta().getPersistentDataContainer().get(tomeCatalystKey, PersistentDataType.INTEGER);
        return Math.max(0, count == null ? 0 : count);
    }

    public void addWayfinderCatalyst(ItemStack tome, int amount) {
        if (!is(tome, WAYFINDER_TOME) || amount <= 0) return;
        ItemMeta meta = tome.getItemMeta();
        int next = wayfinderCatalystCount(tome) + amount;
        meta.getPersistentDataContainer().set(tomeCatalystKey, PersistentDataType.INTEGER, next);
        tome.setItemMeta(meta);
        refreshWayfinderTome(tome);
    }

    public boolean consumeWayfinderCatalyst(ItemStack tome, int amount) {
        if (!is(tome, WAYFINDER_TOME) || amount <= 0) return false;
        int current = wayfinderCatalystCount(tome);
        if (current < amount) return false;
        ItemMeta meta = tome.getItemMeta();
        int next = current - amount;
        if (next == 0) {
            meta.getPersistentDataContainer().remove(tomeCatalystKey);
        } else {
            meta.getPersistentDataContainer().set(tomeCatalystKey, PersistentDataType.INTEGER, next);
        }
        tome.setItemMeta(meta);
        refreshWayfinderTome(tome);
        return true;
    }

    public boolean addWayfinderPage(ItemStack tome, ItemStack page) {
        if (!isWayfinderPage(page)) return false;
        Location destination = boundLocation(page);
        if (destination == null) return false;
        return addWayfinderPage(tome, destination, isWaxedWayfinderPage(page), wayfinderPageCharges(page));
    }

    public boolean addWayfinderPage(ItemStack tome, Location destination) {
        return addWayfinderPage(tome, destination, false, 1);
    }

    private boolean addWayfinderPage(ItemStack tome, Location destination, boolean waxed, int charges) {
        if (!is(tome, WAYFINDER_TOME) || destination == null || destination.getWorld() == null) return false;
        List<String> entries = tomePageEntries(tome);
        if (entries.size() >= 8) return false;
        entries.add(serializePageEntry(destination, waxed, waxed ? Math.max(0, charges) : 1));
        writeTomePages(tome, entries);
        return true;
    }

    public Location peekWayfinderPage(ItemStack tome) {
        List<String> entries = tomePageEntries(tome);
        return entries.isEmpty() ? null : parsePageEntry(entries.get(0));
    }

    public Location wayfinderPageDestination(ItemStack tome, int pageNumber) {
        List<String> entries = tomePageEntries(tome);
        int index = pageNumber - 1;
        if (index < 0 || index >= entries.size()) return null;
        return parsePageEntry(entries.get(index));
    }

    public boolean isWayfinderTomePageUsable(ItemStack tome, int pageNumber) {
        List<String> entries = tomePageEntries(tome);
        int index = pageNumber - 1;
        if (index < 0 || index >= entries.size()) return false;
        TomePageEntry entry = parseTomePageEntry(entries.get(index));
        return entry != null && (!entry.waxed() || entry.charges() > 0);
    }

    public void consumeWayfinderPage(ItemStack tome) {
        consumeWayfinderPage(tome, 1);
    }

    public void consumeWayfinderPage(ItemStack tome, int pageNumber) {
        List<String> entries = tomePageEntries(tome);
        int index = pageNumber - 1;
        if (index < 0 || index >= entries.size()) return;
        TomePageEntry entry = parseTomePageEntry(entries.get(index));
        if (entry != null && entry.waxed() && entry.charges() > 0) {
            entries.set(index, serializePageEntry(entry.destination(), true, entry.charges() - 1));
        } else {
            entries.remove(index);
        }
        writeTomePages(tome, entries);
    }

    public boolean unstitchWayfinderPage(ItemStack tome, int pageNumber, org.bukkit.entity.Player player) {
        List<String> entries = tomePageEntries(tome);
        int index = pageNumber - 1;
        if (index < 0 || index >= entries.size()) return false;
        TomePageEntry entry = parseTomePageEntry(entries.get(index));
        if (entry == null || !entry.waxed() || entry.charges() > 0) return false;
        entries.remove(index);
        writeTomePages(tome, entries);

        ItemStack page = create(WAXED_WAYFINDER_PAGE);
        bindLocation(page, entry.destination());
        setWayfinderPageCharges(page, 0);
        player.getInventory().addItem(page).values().forEach(leftover ->
                player.getWorld().dropItemNaturally(player.getLocation(), leftover));
        return true;
    }

    public void refreshWayfinderTome(ItemStack tome) {
        if (!is(tome, WAYFINDER_TOME)) return;
        List<String> entries = tomePageEntries(tome);
        writeTomePages(tome, entries);
    }

    private List<String> tomePageEntries(ItemStack tome) {
        if (!is(tome, WAYFINDER_TOME)) return new java.util.ArrayList<>();
        String raw = tome.getItemMeta().getPersistentDataContainer().get(tomePagesKey, PersistentDataType.STRING);
        if (raw == null || raw.isBlank()) return new java.util.ArrayList<>();
        return new java.util.ArrayList<>(java.util.Arrays.stream(raw.split(";"))
                .filter(entry -> !entry.isBlank())
                .toList());
    }

    private void writeTomePages(ItemStack tome, List<String> entries) {
        ItemMeta meta = tome.getItemMeta();
        if (entries.isEmpty()) {
            meta.getPersistentDataContainer().remove(tomePagesKey);
        } else {
            meta.getPersistentDataContainer().set(tomePagesKey, PersistentDataType.STRING, String.join(";", entries));
        }
        List<Component> lore = new java.util.ArrayList<>();
        lore.add(Component.text("Stored Pages: " + entries.size() + "/8", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Stored Catalyst: " + wayfinderCatalystCount(tome), NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false));
        lore.add(Component.text("Place on a Lectern to add Pages or Catalyst", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, true));
        lore.add(Component.text("Right-click to browse stored routes", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, true));
        meta.lore(withFooter(lore));
        if (meta instanceof BookMeta bookMeta) {
            bookMeta.setTitle("Wayfinder Tome");
            bookMeta.setAuthor("ArcaneCodex");
            bookMeta.setGeneration(BookMeta.Generation.ORIGINAL);
            bookMeta.pages(buildTomeBookPages(entries, wayfinderCatalystCount(tome)));
        }
        tome.setItemMeta(meta);
    }

    private List<Component> buildTomeBookPages(List<String> entries, int catalystCount) {
        List<Component> pages = new java.util.ArrayList<>();
        pages.add(Component.text("Wayfinder Tome\n\n", NamedTextColor.BLUE)
                .append(Component.text("Stored Catalyst: " + catalystCount + "\n", NamedTextColor.GOLD))
                .append(Component.text("Stored Pages: " + entries.size() + "/8\n\n", NamedTextColor.DARK_AQUA))
                .append(Component.text("Add bound pages and Catalyst at a Lectern.", NamedTextColor.GRAY)));

        for (int i = 0; i < entries.size(); i++) {
            TomePageEntry entry = parseTomePageEntry(entries.get(i));
            Location destination = entry == null ? null : entry.destination();
            String target = destination == null || destination.getWorld() == null
                    ? "Unknown destination"
                    : destination.getWorld().getName() + "\n"
                    + destination.getBlockX() + ", " + destination.getBlockY() + ", " + destination.getBlockZ();
            boolean enoughCatalyst = catalystCount > 0;
            boolean waxed = entry != null && entry.waxed();
            int charges = entry == null ? 0 : entry.charges();
            Component action;
            if (waxed && charges <= 0) {
                action = Component.text("[Unstitch Page]", NamedTextColor.YELLOW)
                        .clickEvent(ClickEvent.runCommand("/codex tome unstitch " + (i + 1)));
            } else if (enoughCatalyst) {
                action = Component.text(waxed ? "[Waxed Page Teleport]" : "[Burn Page Teleport]",
                                waxed ? NamedTextColor.AQUA : NamedTextColor.RED)
                        .clickEvent(ClickEvent.runCommand("/codex tome " + (i + 1)));
            } else {
                action = Component.text("[Needs Catalyst]", NamedTextColor.DARK_RED);
            }
            pages.add(Component.text("Wayfinder Page " + (i + 1) + "\n\n", NamedTextColor.BLUE)
                    .append(Component.text(target + "\n\n", NamedTextColor.GRAY))
                    .append(waxed ? Component.text("Charges: " + charges + "/3\n", charges > 0 ? NamedTextColor.AQUA : NamedTextColor.RED)
                            : Component.text("One-use page\n", NamedTextColor.GRAY))
                    .append(Component.text("Catalyst: " + catalystCount + " / 1\n\n",
                            enoughCatalyst ? NamedTextColor.GREEN : NamedTextColor.RED))
                    .append(action));
        }
        return pages;
    }

    private Location parsePageEntry(String entry) {
        TomePageEntry parsed = parseTomePageEntry(entry);
        return parsed == null ? null : parsed.destination();
    }

    private TomePageEntry parseTomePageEntry(String entry) {
        String[] parts = entry.split(",", 4);
        if (parts.length != 4) return null;
        try {
            var world = plugin.getServer().getWorld(java.util.UUID.fromString(parts[0]));
            if (world == null) return null;
            String[] zAndMeta = parts[3].split("\\|", 3);
            int charges = zAndMeta.length >= 3 ? Integer.parseInt(zAndMeta[2]) : 1;
            boolean waxed = zAndMeta.length >= 2 && "waxed".equals(zAndMeta[1]);
            return new TomePageEntry(new Location(world,
                    Integer.parseInt(parts[1]) + 0.5,
                    Integer.parseInt(parts[2]),
                    Integer.parseInt(zAndMeta[0]) + 0.5), waxed, Math.max(0, charges));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private String serializePageEntry(Location destination, boolean waxed, int charges) {
        String base = destination.getWorld().getUID() + "," + destination.getBlockX() + ","
                + destination.getBlockY() + "," + destination.getBlockZ();
        return waxed ? base + "|waxed|" + Math.max(0, charges) : base;
    }

    private record TomePageEntry(Location destination, boolean waxed, int charges) {
    }

    private ItemStack item(Material material, String id, String name, NamedTextColor color, int customModelData, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name, color).decoration(TextDecoration.ITALIC, false));
        meta.lore(withFooter(lore.stream().<Component>map(line -> Component.text(line, NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, true))
                .toList()));
        meta.setCustomModelData(customModelData);
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id);
        item.setItemMeta(meta);
        return item;
    }

    private List<Component> withFooter(List<Component> lore) {
        List<Component> result = new ArrayList<>(lore == null ? List.of() : lore);
        result.removeIf(line -> net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(line).equals("Arcane Codex"));
        result.add(ARCANE_CODEX_FOOTER);
        return result;
    }

    private List<Component> loreWithoutFooter(ItemMeta meta) {
        List<Component> lore = meta.hasLore() && meta.lore() != null
                ? new ArrayList<>(meta.lore())
                : new ArrayList<>();
        lore.removeIf(line -> net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(line).equals("Arcane Codex"));
        return lore;
    }

    private String waystoneLabel(Location location) {
        var data = plugin.getWaystoneRegistry().at(location);
        return data == null ? null : data.displayName();
    }
}
