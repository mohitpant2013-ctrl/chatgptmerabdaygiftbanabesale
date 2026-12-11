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
                .comment("Cache baked item models across frames only when the model has no override predicates. NBT-bearing, dynamic, and custom-renderer items always use vanilla resolution.")
                .define("enableFrameModelCache", true);
        MAX_RETAINED_ENTRIES = builder
                .comment("Hard upper bound on retained ItemStack identities in the static-model cache. Entries are invalidated after model reloads.")
                .defineInRange("maxRetainedEntries", 256, 16, 1024);
        LOG_CACHE_STATS = builder
                .comment("Log aggregate cache counters approximately every 10 seconds. Disable for minimum logging overhead.")
                .define("logCacheStats", false);
        builder.pop();
        SPEC = builder.build();
    }

    private DeftInventoryConfig() { }
}
