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
 * A bounded, frame-scoped cache. Identity table entries are reused across frames so
 * the hot path does not allocate a new map node for every slot every frame.
 * Only the exact same stack object, world and entity with the same item/damage/count
 * fingerprint can hit. NBT-bearing stacks always use vanilla resolution.
 */
public final class FrameModelCache {
    private static final int HARD_LIMIT = 1024;
    private static final Map<ItemStack, Entry> ENTRIES = new IdentityHashMap<ItemStack, Entry>(HARD_LIMIT);
    private static final ItemStack[] EVICTION_RING = new ItemStack[HARD_LIMIT];
    private static long frameId;
    private static long hits;
    private static long misses;
    private static long skipped;
    private static long lastStatsNanos = System.nanoTime();
    private static int liveEntries;
    private static int evictionCursor;
    private static int storesThisFrame;

    private FrameModelCache() { }

    public static IBakedModel find(ItemStack stack, World world, LivingEntity entity) {
        if (!DeftInventoryConfig.ENABLE_FRAME_MODEL_CACHE.get() || stack == null || stack.isEmpty() || stack.hasTag()) {
            skipped++;
            return null;
        }
        Entry entry = ENTRIES.get(stack);
        if (entry != null && entry.frameId == frameId && entry.matches(stack, world, entity)
                && !entry.model.isCustomRenderer()) {
            hits++;
            return entry.model;
        }
        misses++;
        return null;
    }

    public static void store(ItemStack stack, World world, LivingEntity entity, IBakedModel model) {
        if (!DeftInventoryConfig.ENABLE_FRAME_MODEL_CACHE.get() || stack == null || stack.isEmpty()
                || stack.hasTag() || model == null || model.isCustomRenderer()) {
            return;
        }
        int limit = DeftInventoryConfig.MAX_RETAINED_ENTRIES.get();
        Entry existing = ENTRIES.get(stack);
        if (existing != null) {
            existing.update(stack, world, entity, model, frameId);
            storesThisFrame++;
            return;
        }
        while (liveEntries >= limit) evictOne();
        int slot = findEmptySlot();
        if (slot < 0) return;
        Entry entry = new Entry(stack, world, entity, model, frameId);
        ENTRIES.put(stack, entry);
        EVICTION_RING[slot] = stack;
        liveEntries++;
        storesThisFrame++;
    }

    public static void beginFrame() {
        maybeLogStats();
        frameId++;
        storesThisFrame = 0;
    }

    /** Clear retained references after Forge rebuilds baked models. */
    public static void invalidate() {
        ENTRIES.clear();
        Arrays.fill(EVICTION_RING, null);
        liveEntries = 0;
        evictionCursor = 0;
        frameId++;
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
        if (!DeftInventoryConfig.LOG_CACHE_STATS.get()) return;
        long now = System.nanoTime();
        if (now - lastStatsNanos >= 10_000_000_000L) {
            DeftInventoryOptimizer.LOGGER.info("Frame model cache: hits={}, misses={}, skipped={}, storesLastFrame={}, retainedEntries={}",
                    hits, misses, skipped, storesThisFrame, liveEntries);
            hits = misses = skipped = 0L;
            lastStatsNanos = now;
        }
    }

    private static final class Entry {
        private Object item;
        private int damage;
        private int count;
        private World world;
        private LivingEntity entity;
        private IBakedModel model;
        private long frameId;

        private Entry(ItemStack stack, World world, LivingEntity entity, IBakedModel model, long frameId) {
            update(stack, world, entity, model, frameId);
        }

        private void update(ItemStack stack, World world, LivingEntity entity, IBakedModel model, long frameId) {
            this.item = stack.getItem();
            this.damage = stack.getDamageValue();
            this.count = stack.getCount();
            this.world = world;
            this.entity = entity;
            this.model = model;
            this.frameId = frameId;
        }

        private boolean matches(ItemStack stack, World world, LivingEntity entity) {
            return item == stack.getItem()
                    && damage == stack.getDamageValue()
                    && count == stack.getCount()
                    && this.world == world
                    && this.entity == entity;
        }
    }
}
