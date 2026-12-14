package com.fyre.deftinventory.config;

import net.minecraftforge.common.ForgeConfigSpec;

/** Validated client-side settings for the cache and inventory-only Totem overlay. */
public final class DeftInventoryConfig {
    public enum HighlightStyle { FILL, OUTLINE, BOTH }

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLE_FRAME_MODEL_CACHE;
    public static final ForgeConfigSpec.IntValue MAX_RETAINED_ENTRIES;
    public static final ForgeConfigSpec.BooleanValue LOG_CACHE_STATS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_TOTEM_HIGHLIGHT;
    public static final ForgeConfigSpec.IntValue TOTEM_RED;
    public static final ForgeConfigSpec.IntValue TOTEM_GREEN;
    public static final ForgeConfigSpec.IntValue TOTEM_BLUE;
    public static final ForgeConfigSpec.IntValue TOTEM_ALPHA;
    public static final ForgeConfigSpec.EnumValue<HighlightStyle> TOTEM_STYLE;
    public static final ForgeConfigSpec.IntValue OUTLINE_THICKNESS;
    public static final ForgeConfigSpec.BooleanValue HIGHLIGHT_HOTBAR;
    public static final ForgeConfigSpec.BooleanValue HIGHLIGHT_MAIN_INVENTORY;
    public static final ForgeConfigSpec.BooleanValue HIGHLIGHT_ARMOR;
    public static final ForgeConfigSpec.BooleanValue HIGHLIGHT_OFFHAND;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("performance");
        ENABLE_FRAME_MODEL_CACHE = b.comment("Reuse repeated baked-model lookups for the same stack in one render frame.")
                .define("enableFrameModelCache", true);
        MAX_RETAINED_ENTRIES = b.comment("Maximum retained stack identities; bounded to 16-1024.")
                .defineInRange("maxRetainedEntries", 256, 16, 1024);
        LOG_CACHE_STATS = b.comment("Log aggregate cache counters approximately every 10 seconds.")
                .define("logCacheStats", false);
        b.pop();

        b.push("totemHighlight");
        ENABLE_TOTEM_HIGHLIGHT = b.comment("Master switch. Rendering is hard-restricted to the player's own inventory screen.")
                .define("enabled", true);
        TOTEM_RED = b.comment("Red component, 0-255.").defineInRange("red", 255, 0, 255);
        TOTEM_GREEN = b.comment("Green component, 0-255.").defineInRange("green", 228, 0, 255);
        TOTEM_BLUE = b.comment("Blue component, 0-255.").defineInRange("blue", 92, 0, 255);
        TOTEM_ALPHA = b.comment("Opacity, 0=invisible and 255=opaque.").defineInRange("alpha", 160, 0, 255);
        TOTEM_STYLE = b.comment("FILL, OUTLINE, or BOTH.").defineEnum("style", HighlightStyle.BOTH);
        OUTLINE_THICKNESS = b.comment("Outline thickness in pixels, 1-4.").defineInRange("outlineThickness", 2, 1, 4);
        HIGHLIGHT_HOTBAR = b.comment("Highlight player hotbar slots.").define("highlightHotbar", true);
        HIGHLIGHT_MAIN_INVENTORY = b.comment("Highlight the 27 main inventory slots.").define("highlightMainInventory", true);
        HIGHLIGHT_ARMOR = b.comment("Highlight armor slots.").define("highlightArmor", true);
        HIGHLIGHT_OFFHAND = b.comment("Highlight the offhand slot.").define("highlightOffhand", true);
        b.pop();
        SPEC = b.build();
    }

    private DeftInventoryConfig() { }
}
