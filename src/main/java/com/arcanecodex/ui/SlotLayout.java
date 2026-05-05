package com.arcanecodex.ui;

/**
 * Centralized slot position constants for chest GUIs.
 */
public final class SlotLayout {

    private SlotLayout() {}

    // ─── Shared selection layout (Chisel + SmithingEnchant) ───
    // Row 1 center: display item; Row 2: options; Row 3: cancel

    public static final int DISPLAY_ITEM = 4;
    public static final int CANCEL = 22;
    public static final int[] OPTION_SLOTS = {9, 10, 11, 12, 13, 14, 15, 16, 17};

    // ─── Knowledge Altar layout ───

    public static final int ALTAR_TAB_STUDY      = 0;
    public static final int ALTAR_TAB_EXPERIMENT = 1;
    public static final int ALTAR_TAB_ITEM_STUDY = 2;
    public static final int ALTAR_TAB_BOOK_CRAFT = 3;
    public static final int ALTAR_INPUT_1        = 10;
    public static final int ALTAR_INPUT_2        = 12;
    public static final int ALTAR_RESULT_PREVIEW = 14;
    public static final int ALTAR_CONFIRM        = 16;
    public static final int ALTAR_STATUS         = 22;
    public static final int ALTAR_CLOSE          = 26;

    // Book craft list view
    public static final int ALTAR_PAGE_PREV       = 7;
    public static final int ALTAR_PAGE_NEXT       = 8;
    public static final int[] ALTAR_ENCHANT_LIST  = {9, 10, 11, 12, 13};
    public static final int ALTAR_ENCHANT_PAGE_SIZE = ALTAR_ENCHANT_LIST.length;

    // Book craft confirm view
    public static final int ALTAR_BACK            = 8;
}
