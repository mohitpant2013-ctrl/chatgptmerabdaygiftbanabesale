package com.fyre.deftinventory.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class DeftInventoryConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLE_FRAME_MODEL_CACHE;
    public static final ForgeConfigSpec.IntValue MAX_RETAINED_ENTRIES;
    public static final ForgeConfigSpec.BooleanValue LOG_CACHE_STATS;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("rendering");
        ENABLE_FRAME_MODEL_CACHE = builder
                .comment("Reuse resolved baked models for repeated requests involving the same ItemStack object during one render frame. Tagged stacks always use vanilla resolution.")
                .define("enableFrameModelCache", true);
        MAX_RETAINED_ENTRIES = builder
                .comment("Hard upper bound on retained stack identities. Entries are valid for one frame only and are evicted through a bounded ring.")
                .defineInRange("maxRetainedEntries", 256, 16, 1024);
        LOG_CACHE_STATS = builder
                .comment("Log aggregate cache counters approximately every 10 seconds. Disable for minimum logging overhead.")
                .define("logCacheStats", false);
        builder.pop();
        SPEC = builder.build();
    }

    private DeftInventoryConfig() { }
}
