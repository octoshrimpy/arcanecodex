package com.arcanecodex.ui;

import com.arcanecodex.enchanting.EnchantmentData;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class UiSession {

    // ─── Transition flag ───

    private boolean suppressCloseHandling;

    public boolean suppressCloseHandling() {
        return suppressCloseHandling;
    }

    public void setSuppressCloseHandling(boolean suppress) {
        this.suppressCloseHandling = suppress;
    }

    /**
     * Consumes the suppress flag: returns true and resets to false if it was set.
     */
    public boolean consumeSuppressClose() {
        if (suppressCloseHandling) {
            suppressCloseHandling = false;
            return true;
        }
        return false;
    }

    // ─── Knowledge Altar state ───

    private String altarMode;       // "study", "experiment", "item_study", "book_craft"
    private Location altarBlock;
    private int bookCraftPage;
    private String bookCraftEnchantKey;   // non-null = confirm view
    private int bookCraftEnchantLevel;

    public String altarMode() {
        return altarMode;
    }

    public void setAltarMode(String altarMode) {
        this.altarMode = altarMode;
    }

    public Location altarBlock() {
        return altarBlock;
    }

    public void setAltarBlock(Location altarBlock) {
        this.altarBlock = altarBlock;
    }

    public int bookCraftPage() {
        return bookCraftPage;
    }

    public void setBookCraftPage(int bookCraftPage) {
        this.bookCraftPage = bookCraftPage;
    }

    public String bookCraftEnchantKey() {
        return bookCraftEnchantKey;
    }

    public void setBookCraftEnchantKey(String key) {
        this.bookCraftEnchantKey = key;
    }

    public int bookCraftEnchantLevel() {
        return bookCraftEnchantLevel;
    }

    public void setBookCraftEnchantLevel(int level) {
        this.bookCraftEnchantLevel = level;
    }

    public boolean isBookCraftConfirmView() {
        return bookCraftEnchantKey != null;
    }

    // ─── Chisel state ───

    private ItemStack chiselTarget;
    private Location chiselLectern;

    public ItemStack chiselTarget() {
        return chiselTarget;
    }

    public void setChiselTarget(ItemStack chiselTarget) {
        this.chiselTarget = chiselTarget;
    }

    public Location chiselLectern() {
        return chiselLectern;
    }

    public void setChiselLectern(Location chiselLectern) {
        this.chiselLectern = chiselLectern;
    }

    // ─── Smithing Enchant state ───

    private List<EnchantmentData> smithingOptions;
    private ItemStack smithingTargetItem;
    private String smithingEssenceType;
    private Material smithingCatalyst;

    public List<EnchantmentData> smithingOptions() {
        return smithingOptions;
    }

    public void setSmithingOptions(List<EnchantmentData> options) {
        this.smithingOptions = options;
    }

    public ItemStack smithingTargetItem() {
        return smithingTargetItem;
    }

    public void setSmithingTargetItem(ItemStack item) {
        this.smithingTargetItem = item;
    }

    public String smithingEssenceType() {
        return smithingEssenceType;
    }

    public void setSmithingEssenceType(String type) {
        this.smithingEssenceType = type;
    }

    public Material smithingCatalyst() {
        return smithingCatalyst;
    }

    public void setSmithingCatalyst(Material catalyst) {
        this.smithingCatalyst = catalyst;
    }
}
