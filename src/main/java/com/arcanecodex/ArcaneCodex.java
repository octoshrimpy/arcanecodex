package com.arcanecodex;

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
import com.arcanecodex.listeners.*;
import com.arcanecodex.transmutation.CopperGear;
import com.arcanecodex.transmutation.MaterialLadder;
import com.arcanecodex.transmutation.MaterialTrait;
import com.arcanecodex.enchanting.TemplateItem;
import com.arcanecodex.transmutation.TransmuteHandler;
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

        // Initialize sacrifice system
        sacrificeManager = new SacrificeManager(this);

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
        // Save any pending codex data
        if (codexManager != null) {
            codexManager.saveAll();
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
                    net.kyori.adventure.text.Component.text("Right-click while holding to extract enchantments",
                                    net.kyori.adventure.text.format.NamedTextColor.GRAY)
                            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false)
            ));
            meta.getPersistentDataContainer().set(key("chisel"), org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1);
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

        // ─── Nether Star Fragment: 1 Nether Star → 4 Fragments ───
        {
            ItemStack fragment = new ItemStack(Material.QUARTZ);
            var meta = fragment.getItemMeta();
            meta.displayName(net.kyori.adventure.text.Component.text("Nether Star Fragment",
                            net.kyori.adventure.text.format.NamedTextColor.YELLOW)
                    .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            meta.lore(java.util.List.of(
                    net.kyori.adventure.text.Component.text("Required catalyst for Mending II",
                                    net.kyori.adventure.text.format.NamedTextColor.GRAY)
                            .decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC, false)
            ));
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(key("nether_star_fragment"), org.bukkit.persistence.PersistentDataType.BOOLEAN, true);
            fragment.setAmount(4);
            fragment.setItemMeta(meta);

            ShapelessRecipe fragmentRecipe = new ShapelessRecipe(key("nether_star_fragment"), fragment);
            fragmentRecipe.addIngredient(Material.NETHER_STAR);
            getServer().addRecipe(fragmentRecipe);
        }

        // ─── Template Smithing Recipes: unlock catalyst slots in the smithing table UI ───
        {
            java.util.List<Material> catalysts = java.util.List.of(
                    Material.LAPIS_LAZULI, Material.LAPIS_BLOCK,
                    Material.AMETHYST_BLOCK, Material.EMERALD_BLOCK,
                    Material.DIAMOND_BLOCK, Material.NETHER_STAR
            );
            RecipeChoice.MaterialChoice templateChoice = new RecipeChoice.MaterialChoice(
                    java.util.List.copyOf(TemplateItem.TEMPLATE_MATERIALS));

            // Broad base item list: all enchantable gear types
            java.util.List<Material> baseItems = java.util.List.of(
                    // Swords
                    Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD,
                    Material.GOLDEN_SWORD, Material.DIAMOND_SWORD, Material.NETHERITE_SWORD,
                    // Axes
                    Material.WOODEN_AXE, Material.STONE_AXE, Material.IRON_AXE,
                    Material.GOLDEN_AXE, Material.DIAMOND_AXE, Material.NETHERITE_AXE,
                    // Pickaxes
                    Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE,
                    Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE,
                    // Shovels
                    Material.WOODEN_SHOVEL, Material.STONE_SHOVEL, Material.IRON_SHOVEL,
                    Material.GOLDEN_SHOVEL, Material.DIAMOND_SHOVEL, Material.NETHERITE_SHOVEL,
                    // Hoes
                    Material.WOODEN_HOE, Material.STONE_HOE, Material.IRON_HOE,
                    Material.GOLDEN_HOE, Material.DIAMOND_HOE, Material.NETHERITE_HOE,
                    // Helmets
                    Material.LEATHER_HELMET, Material.CHAINMAIL_HELMET, Material.IRON_HELMET,
                    Material.GOLDEN_HELMET, Material.DIAMOND_HELMET, Material.NETHERITE_HELMET,
                    Material.TURTLE_HELMET,
                    // Chestplates
                    Material.LEATHER_CHESTPLATE, Material.CHAINMAIL_CHESTPLATE, Material.IRON_CHESTPLATE,
                    Material.GOLDEN_CHESTPLATE, Material.DIAMOND_CHESTPLATE, Material.NETHERITE_CHESTPLATE,
                    // Leggings
                    Material.LEATHER_LEGGINGS, Material.CHAINMAIL_LEGGINGS, Material.IRON_LEGGINGS,
                    Material.GOLDEN_LEGGINGS, Material.DIAMOND_LEGGINGS, Material.NETHERITE_LEGGINGS,
                    // Boots
                    Material.LEATHER_BOOTS, Material.CHAINMAIL_BOOTS, Material.IRON_BOOTS,
                    Material.GOLDEN_BOOTS, Material.DIAMOND_BOOTS, Material.NETHERITE_BOOTS,
                    // Ranged
                    Material.BOW, Material.CROSSBOW, Material.TRIDENT, Material.MACE,
                    // Other
                    Material.FISHING_ROD, Material.SHEARS, Material.SHIELD,
                    Material.FLINT_AND_STEEL, Material.ELYTRA
            );
            RecipeChoice.MaterialChoice baseChoice = new RecipeChoice.MaterialChoice(baseItems);

            // One recipe per catalyst to allow the smithing table UI to accept them
            for (int i = 0; i < catalysts.size(); i++) {
                // Dummy result — PrepareSmithingEvent overrides the actual outcome
                SmithingTransformRecipe recipe = new SmithingTransformRecipe(
                        key("template_smithing_" + i),
                        new ItemStack(Material.STONE),   // placeholder result
                        templateChoice,                   // template slot
                        baseChoice,                       // base slot
                        new RecipeChoice.MaterialChoice(catalysts.get(i))  // addition slot
                );
                getServer().addRecipe(recipe);
            }
        }

        getLogger().info("Registered ArcaneCodex crafting recipes.");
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
}
