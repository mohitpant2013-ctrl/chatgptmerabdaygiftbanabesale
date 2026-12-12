package com.fyre.deftinventory.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class DeftInventoryConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLE_FRAME_MODEL_CACHE;
    public static final ForgeConfigSpec.IntValue MAX_RETAINED_ENTRIES;
    public static final ForgeConfigSpec.BooleanValue LOG_CACHE_STATS;
    public static final ForgeConfigSpec.BooleanValue ENABLE_GPU_ICON_CACHE;
    public static final ForgeConfigSpec.IntValue MAX_GPU_ICON_CACHE_ENTRIES;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("rendering");
        ENABLE_FRAME_MODEL_CACHE = builder
                .comment("Reuse baked item models across frames only when the model has no override predicates.")
                .define("enableFrameModelCache", true);
        MAX_RETAINED_ENTRIES = builder
                .comment("Maximum number of retained ItemStack identities in the static-model cache.")
                .defineInRange("maxRetainedEntries", 256, 16, 1024);
        LOG_CACHE_STATS = builder
                .comment("Log aggregate CPU model-cache counters approximately every 10 seconds.")
                .define("logCacheStats", false);
        ENABLE_GPU_ICON_CACHE = builder
                .comment("Experimental OpenGL GUI icon cache. Disabled by default until OptiFine, resource-pack, and custom-HUD runtime testing is complete. Enable manually only if you accept possible visual incompatibilities.")
                .define("enableGpuIconCache", false);
        MAX_GPU_ICON_CACHE_ENTRIES = builder
                .comment("Maximum GPU icon textures retained. Evicted textures are deleted from OpenGL.")
                .defineInRange("maxGpuIconCacheEntries", 96, 8, 256);
        builder.pop();
        SPEC = builder.build();
    }

    private DeftInventoryConfig() { }
}
