package com.fyre.deftinventory.cache;

import com.fyre.deftinventory.DeftInventoryOptimizer;
import com.fyre.deftinventory.config.DeftInventoryConfig;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Bounded identity cache for baked item models that have no override predicates.
 *
 * Models with overrides are deliberately resolved by vanilla every time because
 * their result may depend on stack NBT, damage, world, entity, or animation state.
 * Tagged stacks and custom renderers also always use the vanilla path.
 *
 * Static models can safely be reused across frames until ModelBakeEvent invalidates
 * the cache. The identity map and eviction ring keep retained references bounded.
 */
public final class FrameModelCache {
    private static final int HARD_LIMIT = 1024;
    private static final Map<ItemStack, Entry> ENTRIES =
            new IdentityHashMap<ItemStack, Entry>(HARD_LIMIT);
    private static final ItemStack[] EVICTION_RING = new ItemStack[HARD_LIMIT];

    private static long frameId;
    private static long hits;
    private static long misses;
    private static long skipped;
    private static long lastStatsNanos = System.nanoTime();
    private static int liveEntries;
    private static int evictionCursor;
    private static int storesThisFrame;
    // Forge config values are sampled once per render frame, not for every item lookup.
    private static boolean cacheEnabledThisFrame;
    private static int maxEntriesThisFrame = 256;

    private FrameModelCache() { }

    public static IBakedModel find(ItemStack stack, World world, LivingEntity entity) {
        if (!cacheEnabledThisFrame || stack == null || stack.isEmpty() || stack.hasTag()) {
            skipped++;
            return null;
        }

        Entry entry = ENTRIES.get(stack);
        // Entries are inserted only for non-custom, override-free models and
        // cleared on model reload; rechecking isCustomRenderer on every hit is redundant.
        if (entry != null && entry.matches(stack)) {
            hits++;
            return entry.model;
        }

        misses++;
        return null;
    }

    public static void store(ItemStack stack, World world, LivingEntity entity, IBakedModel model) {
        if (!cacheEnabledThisFrame || stack == null || stack.isEmpty() || stack.hasTag()
                || model == null || model.isCustomRenderer()
                || model.getOverrides() == null || !model.getOverrides().getOverrides().isEmpty()) {
            return;
        }

        int limit = maxEntriesThisFrame;
        Entry existing = ENTRIES.get(stack);
        if (existing != null) {
            existing.update(stack, model);
            storesThisFrame++;
            return;
        }

        while (liveEntries >= limit) {
            evictOne();
        }

        int slot = findEmptySlot();
        if (slot < 0) {
            return;
        }

        ENTRIES.put(stack, new Entry(stack, model));
        EVICTION_RING[slot] = stack;
        liveEntries++;
        storesThisFrame++;
    }

    public static void beginFrame() {
        cacheEnabledThisFrame = DeftInventoryConfig.ENABLE_FRAME_MODEL_CACHE.get();
        maxEntriesThisFrame = DeftInventoryConfig.MAX_RETAINED_ENTRIES.get();
        maybeLogStats();
        frameId++;
        storesThisFrame = 0;
    }

    /** Clear retained baked-model references after the model registry is rebuilt. */
    public static void invalidate() {
        ENTRIES.clear();
        Arrays.fill(EVICTION_RING, null);
        liveEntries = 0;
        evictionCursor = 0;
        frameId++;
        cacheEnabledThisFrame = false;
    }

    private static int findEmptySlot() {
        for (int i = 0; i < HARD_LIMIT; i++) {
            int slot = (evictionCursor + i) % HARD_LIMIT;
            if (EVICTION_RING[slot] == null) {
                evictionCursor = (slot + 1) % HARD_LIMIT;
                return slot;
            }
        }
        return -1;
    }

    private static void evictOne() {
        for (int i = 0; i < HARD_LIMIT; i++) {
            int slot = (evictionCursor + i) % HARD_LIMIT;
            ItemStack oldStack = EVICTION_RING[slot];
            if (oldStack != null) {
                ENTRIES.remove(oldStack);
                EVICTION_RING[slot] = null;
                liveEntries--;
                evictionCursor = (slot + 1) % HARD_LIMIT;
                return;
            }
        }
    }

    private static void maybeLogStats() {
        if (!DeftInventoryConfig.LOG_CACHE_STATS.get()) {
            return;
        }

        long now = System.nanoTime();
        if (now - lastStatsNanos >= 10_000_000_000L) {
            DeftInventoryOptimizer.LOGGER.info(
                    "Static item model cache: hits={}, misses={}, skipped={}, storesLastFrame={}, retainedEntries={}",
                    hits, misses, skipped, storesThisFrame, liveEntries);
            hits = misses = skipped = 0L;
            lastStatsNanos = now;
        }
    }

    private static final class Entry {
        private Object item;
        private int damage;
        private IBakedModel model;

        private Entry(ItemStack stack, IBakedModel model) {
            update(stack, model);
        }

        private void update(ItemStack stack, IBakedModel model) {
            this.item = stack.getItem();
            this.damage = stack.getDamageValue();
            this.model = model;
        }

        private boolean matches(ItemStack stack) {
            return item == stack.getItem()
                    && damage == stack.getDamageValue();
        }
    }
}
