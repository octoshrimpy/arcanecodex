package com.arcanecodex;

import com.arcanecodex.advancements.AdvancementManager;
import com.arcanecodex.api.ArcaneCodexAPIImpl;
import com.arcanecodex.codex.CodexManager;
import com.arcanecodex.codex.SacrificeManager;
import com.arcanecodex.commands.CodexCommand;
import com.arcanecodex.config.ConfigManager;
import com.arcanecodex.config.LootConfig;
import com.arcanecodex.config.RecipeConfig;
import com.arcanecodex.enchanting.EnchantmentRegistry;
import com.arcanecodex.enchanting.EssenceDust;
import com.arcanecodex.enchanting.TemplateItem;
import com.arcanecodex.gui.GUIManager;
import com.arcanecodex.items.ArcaneItems;
import com.arcanecodex.teleport.SoulLinkManager;
import com.arcanecodex.teleport.TeleportItemFactory;
import com.arcanecodex.teleport.TeleportManager;
import com.arcanecodex.teleport.WaystoneBlockHandler;
import com.arcanecodex.teleport.WaystoneRegistry;
import com.arcanecodex.listeners.*;
import com.arcanecodex.transmutation.CopperGear;
import com.arcanecodex.transmutation.MaterialLadder;
import com.arcanecodex.transmutation.MaterialTrait;
import com.arcanecodex.transmutation.TransmuteHandler;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.*;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * ArcaneCodex — Unified Enchanting & Material Overhaul
 *
 * Replaces Minecraft's RNG enchanting with a knowledge-based system:
 * discover enchantment templates, study them, then apply deterministically.
 * Also adds material transmutation to upgrade/downgrade gear while preserving enchantments.
 */
public final class ArcaneCodex extends JavaPlugin {

    private static ArcaneCodex instance;
    private static final Component ARCANE_CODEX_FOOTER = Component.text("Arcane Codex", NamedTextColor.DARK_GRAY)
            .decoration(TextDecoration.ITALIC, false);

    private ConfigManager configManager;
    private LootConfig lootConfig;
    private RecipeConfig recipeConfig;
    private CodexManager codexManager;
    private EnchantmentRegistry enchantmentRegistry;
    private EssenceDust essenceDust;
    private TemplateItem templateItem;
    private GUIManager guiManager;
    private MaterialLadder materialLadder;
    private MaterialTrait materialTrait;
    private CopperGear copperGear;
    private ArcaneCodexAPIImpl apiImpl;
    private SacrificeManager sacrificeManager;
    private AdvancementManager advancementManager;
    private ArcaneItems arcaneItems;
    private WaystoneRegistry waystoneRegistry;
    private TeleportManager teleportManager;
    private TeleportItemFactory teleportItemFactory;
    private SoulLinkManager soulLinkManager;

    @Override
    public void onEnable() {
        instance = this;

        // Load configuration
        configManager = new ConfigManager(this);
        lootConfig = new LootConfig(this);
        recipeConfig = new RecipeConfig(this);

        // Initialize core systems
        enchantmentRegistry = new EnchantmentRegistry(this);
        essenceDust = new EssenceDust(this);
        templateItem = new TemplateItem(this);
        codexManager = new CodexManager(this);
        guiManager = new GUIManager(this);

        // Initialize transmutation
        materialLadder = new MaterialLadder(this);
        materialTrait = new MaterialTrait(this);
        copperGear = new CopperGear(this);

        // Initialize public API
        apiImpl = new ArcaneCodexAPIImpl(this);

        // Initialize advancement system (before sacrifice so it is non-null when rituals fire)
        advancementManager = new AdvancementManager(this);

        // Initialize sacrifice system
        sacrificeManager = new SacrificeManager(this);

        // Initialize universal magic items and teleport systems
        arcaneItems = new ArcaneItems(this);
        waystoneRegistry = new WaystoneRegistry(this);
        teleportManager = new TeleportManager(this);
        teleportItemFactory = new TeleportItemFactory(this);
        soulLinkManager = new SoulLinkManager(this);

        // Register custom recipes
        registerRecipes();

        // Register event listeners
        registerListeners();

        // Register commands
        var codexCmd = getCommand("codex");
        if (codexCmd != null) {
            var handler = new CodexCommand(this);
            codexCmd.setExecutor(handler);
            codexCmd.setTabCompleter(handler);
        }

        getLogger().info("ArcaneCodex enabled — enchanting reimagined.");
    }

    @Override
    public void onDisable() {
        // Unload custom advancements from the server registry
        if (advancementManager != null) {
            advancementManager.unloadAll();
        }

        // Save any pending codex data
        if (codexManager != null) {
            codexManager.saveAll();
        }
        if (waystoneRegistry != null) {
            waystoneRegistry.save();
        }
        if (soulLinkManager != null) {
            soulLinkManager.save();
        }

        // Clean up GUI references
        if (guiManager != null) {
            guiManager.closeAll();
        }

        getLogger().info("ArcaneCodex disabled.");
    }

    private void registerListeners() {
        var pm = getServer().getPluginManager();
        pm.registerEvents(new EnchantingTableListener(this), this);
        pm.registerEvents(new SmithingTableListener(this), this);
        pm.registerEvents(new AnvilListener(this), this);
        pm.registerEvents(new GrindstoneListener(this), this);
        pm.registerEvents(new KnowledgeAltarListener(this), this);
        pm.registerEvents(new ChiselListener(this), this);
        pm.registerEvents(new LootTableListener(this), this);
        pm.registerEvents(new MaterialTraitListener(this), this);
        pm.registerEvents(new ArcaneConsumableListener(this), this);
        pm.registerEvents(new AdvancementListener(this), this);
        pm.registerEvents(new WaystoneBlockHandler(this), this);
        pm.registerEvents(new TeleportItemListener(this), this);
        pm.registerEvents(new WayfinderTomeListener(this), this);
        pm.registerEvents(new WaystoneInteractListener(this), this);
        pm.registerEvents(new AnchorReferenceListener(this), this);
    }

    private void registerRecipes() {
        TransmuteHandler transmuteHandler = new TransmuteHandler(this);

        // ─── Enchanter's Codex: Book & Quill center, 4 Lapis Blocks cardinal, 4 Amethyst Shards corners ───
        {
            ItemStack codexItem = new ItemStack(Material.WRITTEN_BOOK);
            var meta = codexItem.getItemMeta();
            meta.displayName(net.kyori.adventure.text.Component.text("Enchanter's Codex",
                            net.kyori.adventure.text.format.NamedTextColor.DARK_PURPLE)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            meta.lore(java.util.List.of(ARCANE_CODEX_FOOTER));
            meta.getPersistentDataContainer().set(key("codex"), org.bukkit.persistence.PersistentDataType.BOOLEAN, true);
            codexItem.setItemMeta(meta);

            ShapedRecipe codexRecipe = new ShapedRecipe(key("codex"), codexItem);
            codexRecipe.shape("ALA", "LBL", "ALA");
            codexRecipe.setIngredient('B', Material.WRITABLE_BOOK);
            codexRecipe.setIngredient('L', Material.LAPIS_BLOCK);
            codexRecipe.setIngredient('A', Material.AMETHYST_SHARD);
            getServer().addRecipe(codexRecipe);
        }

        // ─── Enchantment Chisel: Amethyst-Copper-Amethyst ───
        {
            ItemStack chiselItem = new ItemStack(Material.AMETHYST_SHARD);
            var meta = chiselItem.getItemMeta();
            meta.displayName(net.kyori.adventure.text.Component.text("Enchantment Chisel",
                            net.kyori.adventure.text.format.NamedTextColor.LIGHT_PURPLE)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            meta.lore(java.util.List.of(
                    net.kyori.adventure.text.Component.text("Right-click a Lectern with an enchanted off-hand item",
                                    net.kyori.adventure.text.format.NamedTextColor.GRAY)
                            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                    net.kyori.adventure.text.Component.text("Consumes a writable book when extracting",
                                    net.kyori.adventure.text.format.NamedTextColor.GRAY)
                            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                    ARCANE_CODEX_FOOTER
            ));
            meta.getPersistentDataContainer().set(key("chisel"), org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
            if (meta instanceof org.bukkit.inventory.meta.Damageable damageable) {
                damageable.setMaxDamage(configManager.getChiselDurability());
                damageable.setDamage(0);
            }
            chiselItem.setItemMeta(meta);

            ShapedRecipe chiselRecipe = new ShapedRecipe(key("chisel"), chiselItem);
            chiselRecipe.shape("A A", " C ", "   ");
            chiselRecipe.setIngredient('A', Material.AMETHYST_SHARD);
            chiselRecipe.setIngredient('C', Material.COPPER_INGOT);
            getServer().addRecipe(chiselRecipe);
        }

        // ─── Upgrade Template: 4 Amethyst + 4 Copper + 1 Diamond (diamond center) ───
        {
            ItemStack upgradeItem = transmuteHandler.createUpgradeTemplate();
            if (upgradeItem != null) {
                ShapedRecipe upgradeRecipe = new ShapedRecipe(key("upgrade_template"), upgradeItem);
                upgradeRecipe.shape("ACA", "CDC", "ACA");
                upgradeRecipe.setIngredient('A', Material.AMETHYST_SHARD);
                upgradeRecipe.setIngredient('C', Material.COPPER_INGOT);
                upgradeRecipe.setIngredient('D', Material.DIAMOND);
                getServer().addRecipe(upgradeRecipe);
            }
        }

        registerEconomyRecipes();
        registerTeleportRecipes();

        // ─── Downgrade Template: 4 Amethyst + 4 Copper + 1 Redstone Block (redstone center) ───
        {
            ItemStack downgradeItem = transmuteHandler.createDowngradeTemplate();
            if (downgradeItem != null) {
                ShapedRecipe downgradeRecipe = new ShapedRecipe(key("downgrade_template"), downgradeItem);
                downgradeRecipe.shape("ACA", "CRC", "ACA");
                downgradeRecipe.setIngredient('A', Material.AMETHYST_SHARD);
                downgradeRecipe.setIngredient('C', Material.COPPER_INGOT);
                downgradeRecipe.setIngredient('R', Material.REDSTONE_BLOCK);
                getServer().addRecipe(downgradeRecipe);
            }
        }

        // ─── Nether-Star Tier Gem: 1 Nether Star -> 4 Tier Gems ───
        {
            ItemStack fragment = new ItemStack(Material.QUARTZ);
            var meta = fragment.getItemMeta();
            meta.displayName(net.kyori.adventure.text.Component.text("Nether-Star Tier Gem",
                            net.kyori.adventure.text.format.NamedTextColor.YELLOW)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            meta.lore(java.util.List.of(
                    net.kyori.adventure.text.Component.text("Required Tier Gem for Mending II",
                                    net.kyori.adventure.text.format.NamedTextColor.GRAY)
                            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false),
                    ARCANE_CODEX_FOOTER
            ));
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(key("nether_star_fragment"), org.bukkit.persistence.PersistentDataType.BOOLEAN, true);
            fragment.setAmount(4);
            fragment.setItemMeta(meta);

            ShapelessRecipe fragmentRecipe = new ShapelessRecipe(key("nether_star_tier_gem"), fragment);
            fragmentRecipe.addIngredient(Material.NETHER_STAR);
            getServer().addRecipe(fragmentRecipe);
        }

        // ─── Template Smithing Recipes: unlock tier-gem slots in the smithing table UI ───
        {
            java.util.List<Material> tierGems = java.util.List.of(
                    Material.LAPIS_LAZULI, Material.LAPIS_BLOCK,
                    Material.AMETHYST_BLOCK, Material.EMERALD_BLOCK,
                    Material.DIAMOND_BLOCK, Material.NETHER_STAR
            );
            RecipeChoice.MaterialChoice templateChoice = new RecipeChoice.MaterialChoice(
                    java.util.List.copyOf(TemplateItem.TEMPLATE_MATERIALS));

            // Broad base item list: all enchantable gear types
            java.util.List<Material> baseItems = java.util.List.of(
                    // Swords
                    Material.WOODEN_SWORD, Material.STONE_SWORD, Material.COPPER_SWORD, Material.IRON_SWORD,
                    Material.GOLDEN_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD,
                    // Axes
                    Material.WOODEN_AXE, Material.STONE_AXE, Material.COPPER_AXE, Material.IRON_AXE,
                    Material.GOLDEN_AXE, Material.DIAMOND_AXE, Material.NETHERITE_AXE,
                    // Pickaxes
                    Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.COPPER_PICKAXE, Material.IRON_PICKAXE,
                    Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE,
                    // Shovels
                    Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.COPPER_SHOVEL, Material.IRON_SHOVEL,
                    Material.GOLDEN_SHOVEL, Material.DIAMOND_SHOVEL, Material.NETHERITE_SHOVEL,
                    // Hoes
                    Material.WOODEN_HOE, Material.STONE_HOE, Material.COPPER_HOE, Material.IRON_HOE,
                    Material.GOLDEN_HOE, Material.DIAMOND_HOE, Material.NETHERITE_HOE,
                    // Helmets
                    Material.LEATHER_HELMET, Material.CHAINMAIL_HELMET, Material.COPPER_HELMET, Material.IRON_HELMET,
                    Material.GOLDEN_HELMET, Material.DIAMOND_HELMET, Material.NETHERITE_HELMET,
                    Material.TURTLE_HELMET,
                    // Chestplates
                    Material.LEATHER_CHESTPLATE, Material.CHAINMAIL_CHESTPLATE, Material.COPPER_CHESTPLATE, Material.IRON_CHESTPLATE,
                    Material.GOLDEN_CHESTPLATE, Material.DIAMOND_CHESTPLATE, Material.NETHERITE_CHESTPLATE,
                    // Leggings
                    Material.LEATHER_LEGGINGS, Material.CHAINMAIL_LEGGINGS, Material.COPPER_LEGGINGS, Material.IRON_LEGGINGS,
                    Material.GOLDEN_LEGGINGS, Material.DIAMOND_LEGGINGS, Material.NETHERITE_LEGGINGS,
                    // Boots
                    Material.LEATHER_BOOTS, Material.CHAINMAIL_BOOTS, Material.COPPER_BOOTS, Material.IRON_BOOTS,
                    Material.GOLDEN_BOOTS, Material.DIAMOND_BOOTS, Material.NETHERITE_BOOTS,
                    // Ranged
                    Material.BOW, Material.CROSSBOW, Material.TRIDENT, Material.MACE,
                    // Other
                    Material.FISHING_ROD, Material.SHEARS, Material.SHIELD,
                    Material.FLINT_AND_STEEL, Material.ELYTRA
            );
            RecipeChoice.MaterialChoice baseChoice = new RecipeChoice.MaterialChoice(baseItems);

            // One recipe per tier gem to allow the smithing table UI to accept them
            for (int i = 0; i < tierGems.size(); i++) {
                // Dummy result — PrepareSmithingEvent overrides the actual outcome
                SmithingTransformRecipe recipe = new SmithingTransformRecipe(
                        key("template_smithing_" + i),
                        new ItemStack(Material.STONE),   // placeholder result
                        templateChoice,                   // template slot
                        baseChoice,                       // base slot
                        new RecipeChoice.MaterialChoice(tierGems.get(i))  // addition slot
                );
                getServer().addRecipe(recipe);
            }
        }

        // ─── Transmutation Template Smithing Recipes: unlock tier material slots in the UI ───
        // Upgrade/Downgrade templates use NETHERITE_UPGRADE_SMITHING_TEMPLATE as the base item.
        // Vanilla locks slot 2 to netherite ingots for that template; registering dummy
        // SmithingTransformRecipes with the tier materials as the addition choice tells the
        // client to also accept those materials in slot 2.
        {
            // NETHERITE_INGOT is intentionally excluded: vanilla already accepts it in slot 2
            // for NETHERITE_UPGRADE_SMITHING_TEMPLATE, and including it here would cause our
            // dummy STONE result to appear during vanilla netherite upgrades.
            java.util.List<Material> tierMaterials = java.util.List.of(
                    Material.OAK_PLANKS,    // Wood/Leather tier
                    Material.LEATHER,       // Leather armor tier
                    Material.COBBLESTONE,   // Stone/Chainmail tier
                    Material.IRON_NUGGET,   // Chainmail armor tier
                    Material.COPPER_BLOCK,
                    Material.IRON_BLOCK,
                    Material.GOLD_BLOCK,
                    Material.DIAMOND_BLOCK
                    // NETHERITE_INGOT already accepted by vanilla — no dummy recipe needed
            );

            RecipeChoice.MaterialChoice transmutationTemplateChoice = new RecipeChoice.MaterialChoice(
                    Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE);

            java.util.List<Material> transmutableItems = java.util.List.of(
                    Material.WOODEN_SWORD, Material.STONE_SWORD, Material.COPPER_SWORD, Material.IRON_SWORD,
                    Material.GOLDEN_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD,
                    Material.WOODEN_AXE, Material.STONE_AXE, Material.COPPER_AXE, Material.IRON_AXE,
                    Material.GOLDEN_AXE, Material.DIAMOND_AXE, Material.NETHERITE_AXE,
                    Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.COPPER_PICKAXE, Material.IRON_PICKAXE,
                    Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE,
                    Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.COPPER_SHOVEL, Material.IRON_SHOVEL,
                    Material.GOLDEN_SHOVEL, Material.DIAMOND_SHOVEL, Material.NETHERITE_SHOVEL,
                    Material.WOODEN_HOE, Material.STONE_HOE, Material.COPPER_HOE, Material.IRON_HOE,
                    Material.GOLDEN_HOE, Material.DIAMOND_HOE, Material.NETHERITE_HOE,
                    Material.LEATHER_HELMET, Material.CHAINMAIL_HELMET, Material.COPPER_HELMET, Material.IRON_HELMET,
                    Material.GOLDEN_HELMET, Material.DIAMOND_HELMET, Material.NETHERITE_HELMET,
                    Material.LEATHER_CHESTPLATE, Material.CHAINMAIL_CHESTPLATE, Material.COPPER_CHESTPLATE, Material.IRON_CHESTPLATE,
                    Material.GOLDEN_CHESTPLATE, Material.DIAMOND_CHESTPLATE, Material.NETHERITE_CHESTPLATE,
                    Material.LEATHER_LEGGINGS, Material.CHAINMAIL_LEGGINGS, Material.COPPER_LEGGINGS, Material.IRON_LEGGINGS,
                    Material.GOLDEN_LEGGINGS, Material.DIAMOND_LEGGINGS, Material.NETHERITE_LEGGINGS,
                    Material.LEATHER_BOOTS, Material.CHAINMAIL_BOOTS, Material.COPPER_BOOTS, Material.IRON_BOOTS,
                    Material.GOLDEN_BOOTS, Material.DIAMOND_BOOTS, Material.NETHERITE_BOOTS
            );
            RecipeChoice.MaterialChoice transmutableBaseChoice = new RecipeChoice.MaterialChoice(transmutableItems);

            for (int i = 0; i < tierMaterials.size(); i++) {
                getServer().addRecipe(new SmithingTransformRecipe(
                        key("transmute_smithing_" + i),
                        new ItemStack(Material.STONE),              // dummy — PrepareSmithingEvent overrides result
                        transmutationTemplateChoice,
                        transmutableBaseChoice,
                        new RecipeChoice.MaterialChoice(tierMaterials.get(i))
                ));
            }
        }

        getLogger().info("Registered ArcaneCodex crafting recipes.");
    }

    private void registerEconomyRecipes() {
        ShapelessRecipe fermentedPearl = new ShapelessRecipe(key("fermented_pearl"), arcaneItems.create(ArcaneItems.FERMENTED_PEARL));
        fermentedPearl.addIngredient(Material.ENDER_PEARL);
        fermentedPearl.addIngredient(Material.BROWN_MUSHROOM);
        fermentedPearl.addIngredient(Material.SUGAR);
        getServer().addRecipe(fermentedPearl);

        addCatalystRecipe("catalyst_base", ArcaneItems.CATALYST, 4, 2, null);
        addCatalystRecipe("catalyst_chorus", ArcaneItems.CATALYST, 6, 2, Material.CHORUS_FRUIT);
        addCatalystRecipe("catalyst_ghast", ArcaneItems.CATALYST, 8, 4, Material.GHAST_TEAR);
        addCatalystRecipe("soul_catalyst_echo", ArcaneItems.SOUL_CATALYST, 8, 4, Material.ECHO_SHARD);
        addCatalystRecipe("soul_catalyst_wither", ArcaneItems.SOUL_CATALYST, 8, 4, Material.WITHER_SKELETON_SKULL);

        ShapelessRecipe spellPage = new ShapelessRecipe(key("spell_page"), arcaneItems.create(ArcaneItems.SPELL_PAGE));
        spellPage.addIngredient(Material.PAPER);
        spellPage.addIngredient(Material.LAPIS_LAZULI);
        spellPage.addIngredient(new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.AMETHYST_DUST)));
        getServer().addRecipe(spellPage);
    }

    private void addCatalystRecipe(String key, String outputId, int amount, int dustAmount, Material extra) {
        ShapelessRecipe recipe = new ShapelessRecipe(key(key), arcaneItems.create(outputId, amount));
        for (int i = 0; i < dustAmount; i++) {
            recipe.addIngredient(new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.AMETHYST_DUST)));
        }
        recipe.addIngredient(new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.FERMENTED_PEARL)));
        if (extra != null) recipe.addIngredient(extra);
        getServer().addRecipe(recipe);
    }

    private void registerTeleportRecipes() {
        ShapedRecipe recall = new ShapedRecipe(key("recall_crystal"), arcaneItems.create(ArcaneItems.RECALL_CRYSTAL));
        recall.shape("RDR", "DCD", "RDR");
        recall.setIngredient('R', Material.REDSTONE);
        recall.setIngredient('D', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.AMETHYST_DUST)));
        recall.setIngredient('C', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.CATALYST)));
        getServer().addRecipe(recall);

        ShapedRecipe tome = new ShapedRecipe(key("wayfinder_tome"), arcaneItems.create(ArcaneItems.WAYFINDER_TOME));
        tome.shape("PFP", "DBD", "PCP");
        tome.setIngredient('P', Material.PAPER);
        tome.setIngredient('F', Material.FEATHER);
        tome.setIngredient('D', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.AMETHYST_DUST)));
        tome.setIngredient('B', Material.BOOK);
        tome.setIngredient('C', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.CATALYST)));
        getServer().addRecipe(tome);

        ShapelessRecipe page = new ShapelessRecipe(key("wayfinder_page"), arcaneItems.create(ArcaneItems.WAYFINDER_PAGE));
        page.addIngredient(Material.PAPER);
        page.addIngredient(Material.FEATHER);
        page.addIngredient(new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.AMETHYST_DUST)));
        page.addIngredient(new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.CATALYST)));
        getServer().addRecipe(page);

        ShapelessRecipe waxedPage = new ShapelessRecipe(key("waxed_wayfinder_page"), arcaneItems.create(ArcaneItems.WAXED_WAYFINDER_PAGE));
        waxedPage.addIngredient(Material.PAPER);
        waxedPage.addIngredient(Material.HONEYCOMB);
        getServer().addRecipe(waxedPage);

        ShapedRecipe warpstone = new ShapedRecipe(key("warpstone"), arcaneItems.create(ArcaneItems.WARPSTONE));
        warpstone.shape("APA", "CPC", "A A");
        warpstone.setIngredient('A', Material.AMETHYST_SHARD);
        warpstone.setIngredient('P', Material.ENDER_PEARL);
        warpstone.setIngredient('C', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.CATALYST)));
        getServer().addRecipe(warpstone);

        ShapedRecipe waystone = new ShapedRecipe(key("waystone"), arcaneItems.create(ArcaneItems.WAYSTONE));
        waystone.shape("APA", "CLC", "APA");
        waystone.setIngredient('A', Material.AMETHYST_BLOCK);
        waystone.setIngredient('P', Material.ENDER_PEARL);
        waystone.setIngredient('C', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.CATALYST)));
        waystone.setIngredient('L', Material.LODESTONE);
        getServer().addRecipe(waystone);

        ShapedRecipe enderLink = new ShapedRecipe(key("ender_link"), arcaneItems.create(ArcaneItems.ENDER_LINK));
        enderLink.shape("EPE", "PCP", "EPE");
        enderLink.setIngredient('E', Material.ENDER_PEARL);
        enderLink.setIngredient('P', Material.PAPER);
        enderLink.setIngredient('C', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.CATALYST)));
        getServer().addRecipe(enderLink);

        ShapedRecipe soulLink = new ShapedRecipe(key("soul_link"), arcaneItems.create(ArcaneItems.SOUL_LINK));
        soulLink.shape("BDB", "PCP", "BDB");
        soulLink.setIngredient('B', Material.BONE);
        soulLink.setIngredient('P', Material.PAPER);
        soulLink.setIngredient('D', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.AMETHYST_DUST)));
        soulLink.setIngredient('C', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.CATALYST)));
        getServer().addRecipe(soulLink);

        ShapedRecipe deathsReach = new ShapedRecipe(key("deaths_reach"), arcaneItems.create(ArcaneItems.DEATHS_REACH));
        deathsReach.shape("BPS", "PEP", "BPS");
        deathsReach.setIngredient('B', Material.BONE);
        deathsReach.setIngredient('P', Material.ENDER_PEARL);
        deathsReach.setIngredient('S', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.SOUL_CATALYST)));
        deathsReach.setIngredient('E', Material.ECHO_SHARD);
        getServer().addRecipe(deathsReach);

        ShapedRecipe unstable = new ShapedRecipe(key("unstable_rift_pearl"), arcaneItems.create(ArcaneItems.UNSTABLE_RIFT_PEARL));
        unstable.shape("FPC", "PXP", "CPF");
        unstable.setIngredient('F', Material.CHORUS_FRUIT);
        unstable.setIngredient('P', Material.ENDER_PEARL);
        unstable.setIngredient('C', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.CATALYST)));
        unstable.setIngredient('X', new RecipeChoice.ExactChoice(arcaneItems.create(ArcaneItems.FERMENTED_PEARL)));
        getServer().addRecipe(unstable);
    }

    /**
     * Reload all configuration files.
     */
    public void reload() {
        configManager.reload();
        lootConfig.reload();
        recipeConfig.reload();
        enchantmentRegistry.reload();
        getLogger().info("ArcaneCodex configuration reloaded.");
    }

    /**
     * Create a namespaced key for this plugin.
     */
    public NamespacedKey key(String value) {
        return new NamespacedKey(this, value);
    }

    // ─── Accessors ───

    public static ArcaneCodex getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public LootConfig getLootConfig() {
        return lootConfig;
    }

    public RecipeConfig getRecipeConfig() {
        return recipeConfig;
    }

    public CodexManager getCodexManager() {
        return codexManager;
    }

    public EnchantmentRegistry getEnchantmentRegistry() {
        return enchantmentRegistry;
    }

    public EssenceDust getEssenceDust() {
        return essenceDust;
    }

    public TemplateItem getTemplateItem() {
        return templateItem;
    }

    public GUIManager getGuiManager() {
        return guiManager;
    }

    public MaterialLadder getMaterialLadder() {
        return materialLadder;
    }

    public MaterialTrait getMaterialTrait() {
        return materialTrait;
    }

    public CopperGear getCopperGear() {
        return copperGear;
    }

    public ArcaneCodexAPIImpl getApiImpl() {
        return apiImpl;
    }

    public com.arcanecodex.api.ArcaneCodexAPI getAPI() {
        return apiImpl;
    }

    public SacrificeManager getSacrificeManager() {
        return sacrificeManager;
    }

    public com.arcanecodex.advancements.AdvancementManager getAdvancementManager() {
        return advancementManager;
    }

    public ArcaneItems getArcaneItems() {
        return arcaneItems;
    }

    public WaystoneRegistry getWaystoneRegistry() {
        return waystoneRegistry;
    }

    public TeleportManager getTeleportManager() {
        return teleportManager;
    }

    public TeleportItemFactory getTeleportItemFactory() {
        return teleportItemFactory;
    }

    public SoulLinkManager getSoulLinkManager() {
        return soulLinkManager;
    }

}
