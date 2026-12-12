package com.fyre.deftinventory.cache;

import com.fyre.deftinventory.DeftInventoryOptimizer;
import com.fyre.deftinventory.config.DeftInventoryConfig;
import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bounded OpenGL 2.1 texture cache for static GUI item icons.
 *
 * On a cache miss, the vanilla icon is rendered once over a temporarily
 * transparent scissored region. The original pixels behind the icon are
 * restored immediately after the icon texture is copied. This prevents the
 * slot background from becoming part of the cached texture.
 */
public final class GpuIconCache {
    private static final int ICON_SIZE = 16;
    private static final int HARD_LIMIT = 256;
    private static final int ATLAS_CELL_SIZE = 64, ATLAS_COLUMNS = 16, ATLAS_SIZE = 1024;
    private static int atlasTexture, nextSlot;
    // GUI-to-framebuffer geometry changes only on resize / GUI-scale changes.
    // Keep the divisions and ceil calculations out of the per-icon hot path.
    private static int lastScreenWidth = -1, lastScreenHeight = -1;
    private static int lastGuiWidth = -1, lastGuiHeight = -1;
    private static double cachedScaleX = 1.0D, cachedScaleY = 1.0D;
    private static int cachedIconWidth = ICON_SIZE, cachedIconHeight = ICON_SIZE;
    private static final ThreadLocal<Boolean> CAPTURING =
            new ThreadLocal<Boolean>() {
                @Override protected Boolean initialValue() { return Boolean.FALSE; }
            };
    private static final Map<Key, Entry> ENTRIES =
            new LinkedHashMap<Key, Entry>(128, 0.75F, true);
    // Reuse one mutable lookup key per render thread; only cache insertions allocate a stable key.
    private static final ThreadLocal<Key> LOOKUP_KEY = new ThreadLocal<Key>() {
        @Override protected Key initialValue() { return new Key(null, 0, 0, 0); }
    };
    // Eligibility is stable for an item/damage/GUI scale until resource reload.
    // This avoids resolving the baked model on every hotbar frame.
    private static final Map<Key, Boolean> ELIGIBILITY =
            new LinkedHashMap<Key, Boolean>(128, 0.75F, true);
    private static boolean disabledAfterError;
    // Config is sampled once at the render-tick boundary, never per icon.
    private static boolean enabledThisFrame;
    private static int maxEntriesThisFrame = 96;

    private GpuIconCache() { }

    /** Refresh window geometry once per rendered frame, not once per icon. */
    public static void beginFrame() {
        enabledThisFrame = !disabledAfterError && DeftInventoryConfig.ENABLE_GPU_ICON_CACHE.get();
        maxEntriesThisFrame = DeftInventoryConfig.MAX_GPU_ICON_CACHE_ENTRIES.get();
        if (!enabledThisFrame) return;
        try {
            refreshGeometry(Minecraft.getInstance().getWindow());
        } catch (Throwable ignored) {
            // Keep the vanilla fallback available during early window startup.
        }
    }

    /**
     * Returns true when this method drew a cached icon or performed the first
     * vanilla draw and captured it. False leaves rendering entirely to vanilla.
     */
    public static boolean renderOrCapture(ItemRenderer renderer, ItemStack stack, int x, int y) {
        if (CAPTURING.get() || stack == null || stack.isEmpty()
                || stack.hasTag() || stack.isEnchanted()
                || disabledAfterError || !enabledThisFrame) {
            return false;
        }

        Key key = createKey(stack);
        if (key == null) {
            return false;
        }

        // A cached entry was already checked for eligibility when it was
        // first captured. Skip the separate eligibility-map lookup on hits.
        Entry cached = ENTRIES.get(key);
        if (cached != null) {
            return drawAtlasIcon(cached, x, y);
        }

        // Resolve model eligibility only on cache misses.
        if (!isEligible(stack, key)) {
            return false;
        }

        // The thread-local probe must never be retained by a map.
        return renderVanillaAndCapture(renderer, stack, x, y, key.copy());
    }

    /** Called before Minecraft rebuilds item/texture resources. */
    public static void clear() {
        for (Entry entry : ENTRIES.values()) deleteDisplayList(entry.displayList);
        ENTRIES.clear(); ELIGIBILITY.clear();
        if (atlasTexture != 0) GL11.glDeleteTextures(atlasTexture);
        atlasTexture = 0; nextSlot = 0; disabledAfterError = false; enabledThisFrame = false;
        lastScreenWidth = lastScreenHeight = lastGuiWidth = lastGuiHeight = -1;
    }

    private static boolean renderVanillaAndCapture(ItemRenderer renderer, ItemStack stack,
                                                   int x, int y, Key key) {
        PixelRect rect = getPixelRect(x, y);
        if (rect == null) {
            return false;
        }

        int backgroundTexture = 0;
        int iconTexture = 0;
        boolean pushed = false;
        boolean backgroundSaved = false;
        boolean regionCleared = false;

        try {
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            pushed = true;

            // Preserve the GUI slot exactly; only the icon's 16x16 region is
            // cleared before the original renderer paints the transparent icon.
            backgroundTexture = copyRegionToTexture(rect);
            backgroundSaved = backgroundTexture != 0;
            if (!backgroundSaved) {
                throw new IllegalStateException("Could not preserve GUI pixels for icon capture");
            }

            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(rect.x, rect.y, rect.width, rect.height);
            GL11.glColorMask(true, true, true, true);
            GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            regionCleared = true;

            CAPTURING.set(Boolean.TRUE);
            try {
                // Re-enter the real ItemRenderer method. The mixin sees the
                // guard and lets vanilla execute normally exactly once.
                renderer.renderGuiItem(stack, x, y);
            } finally {
                CAPTURING.set(Boolean.FALSE);
            }

            if (rect.width > ATLAS_CELL_SIZE || rect.height > ATLAS_CELL_SIZE) throw new IllegalStateException("GUI icon exceeds atlas cell size");
            int slot = allocateAtlasSlot();
            if (!copyRegionToAtlas(rect, slot)) throw new IllegalStateException("Could not copy icon into atlas");

            // Restore the slot/background before returning to the GUI.
            if (!drawTexture(backgroundTexture, x, y, false)) {
                throw new IllegalStateException("Could not restore GUI pixels after icon capture");
            }
            regionCleared = false;

            GL11.glPopAttrib();
            pushed = false;

            GL11.glDeleteTextures(backgroundTexture);
            backgroundTexture = 0;

            Entry entry = new Entry(slot, rect.width, rect.height);
            entry.displayList = createDisplayList(entry);
            ENTRIES.put(key, entry);
            return true;
        } catch (Throwable error) {
            CAPTURING.set(Boolean.FALSE);

            if (backgroundSaved && regionCleared) {
                try {
                    drawTexture(backgroundTexture, x, y, false);
                } catch (Throwable restoreError) {
                    error.addSuppressed(restoreError);
                }
            }
            if (pushed) {
                safePopAttrib();
            }
            if (backgroundTexture != 0) {
                GL11.glDeleteTextures(backgroundTexture);
            }
            if (iconTexture != 0) {
                GL11.glDeleteTextures(iconTexture);
            }

            disableForSession(error);
            return false;
        }
    }

    private static boolean drawTexture(int textureId, int x, int y, boolean transparentIcon) {
        boolean pushed = false;
        try {
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            pushed = true;
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            if (transparentIcon) {
                GL11.glEnable(GL11.GL_BLEND);
                GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                        GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            } else {
                GL11.glDisable(GL11.GL_BLEND);
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId);

            // Compatibility-profile textured quad; V is flipped for the
            // lower-left origin used by glCopyTexImage2D.
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glTexCoord2f(0.0F, 1.0F); GL11.glVertex3f(x, y, 0.0F);
            GL11.glTexCoord2f(1.0F, 1.0F); GL11.glVertex3f(x + ICON_SIZE, y, 0.0F);
            GL11.glTexCoord2f(1.0F, 0.0F); GL11.glVertex3f(x + ICON_SIZE, y + ICON_SIZE, 0.0F);
            GL11.glTexCoord2f(0.0F, 0.0F); GL11.glVertex3f(x, y + ICON_SIZE, 0.0F);
            GL11.glEnd();

            GL11.glPopAttrib();
            pushed = false;
            return true;
        } catch (Throwable error) {
            if (pushed) safePopAttrib();
            disableForSession(error);
            return false;
        }
    }

    private static int copyRegionToTexture(PixelRect rect) {
        int textureId = GL11.glGenTextures();
        if (textureId == 0) {
            return 0;
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
        GL11.glCopyTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8,
                rect.x, rect.y, rect.width, rect.height, 0);
        return textureId;
    }

    private static boolean ensureAtlas() {
        if (atlasTexture != 0) return true;
        atlasTexture = GL11.glGenTextures(); if (atlasTexture == 0) return false;
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, atlasTexture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, ATLAS_SIZE, ATLAS_SIZE, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
        return true;
    }
    private static boolean copyRegionToAtlas(PixelRect r, int slot) {
        if (!ensureAtlas()) return false;
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, atlasTexture);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, (slot % ATLAS_COLUMNS) * ATLAS_CELL_SIZE, (slot / ATLAS_COLUMNS) * ATLAS_CELL_SIZE, r.x, r.y, r.width, r.height);
        return true;
    }
    private static int allocateAtlasSlot() {
        int limit = Math.max(1, Math.min(HARD_LIMIT, maxEntriesThisFrame));
        int reusable = -1;
        while (ENTRIES.size() >= limit) {
            Iterator<Map.Entry<Key, Entry>> it = ENTRIES.entrySet().iterator(); if (!it.hasNext()) break;
            Entry removed = it.next().getValue();
            reusable = removed.slot;
            deleteDisplayList(removed.displayList);
            it.remove();
        }
        return reusable >= 0 ? reusable : nextSlot++ % HARD_LIMIT;
    }
    // OpenGL 1.1 display lists are available on the target OpenGL 2.1 path.
    // Compile each cached quad once rather than resubmitting its vertices every frame.
    private static int createDisplayList(Entry e) {
        int list = GL11.glGenLists(1);
        if (list == 0) return 0;
        try {
            GL11.glNewList(list, GL11.GL_COMPILE);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glTexCoord2f(e.u0, e.v1); GL11.glVertex3f(0, 0, 0);
            GL11.glTexCoord2f(e.u1, e.v1); GL11.glVertex3f(ICON_SIZE, 0, 0);
            GL11.glTexCoord2f(e.u1, e.v0); GL11.glVertex3f(ICON_SIZE, ICON_SIZE, 0);
            GL11.glTexCoord2f(e.u0, e.v0); GL11.glVertex3f(0, ICON_SIZE, 0);
            GL11.glEnd();
            GL11.glEndList();
            return list;
        } catch (Throwable error) {
            try { GL11.glEndList(); } catch (Throwable ignored) { }
            deleteDisplayList(list);
            return 0;
        }
    }

    private static void deleteDisplayList(int list) {
        if (list != 0) {
            try { GL11.glDeleteLists(list, 1); } catch (Throwable ignored) { }
        }
    }

    private static boolean drawAtlasIcon(Entry e, int x, int y) {
        if (atlasTexture == 0) return false;
        boolean pushed = false;
        try {
            GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                    | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_TEXTURE_BIT | GL11.GL_CURRENT_BIT);
            pushed = true;
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA,
                    GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, atlasTexture);
            if (e.displayList != 0) {
                GL11.glPushMatrix();
                try {
                    GL11.glTranslatef(x, y, 0.0F);
                    GL11.glCallList(e.displayList);
                } finally {
                    GL11.glPopMatrix();
                }
            } else {
                GL11.glBegin(GL11.GL_QUADS);
                GL11.glTexCoord2f(e.u0, e.v1); GL11.glVertex3f(x, y, 0);
                GL11.glTexCoord2f(e.u1, e.v1); GL11.glVertex3f(x + ICON_SIZE, y, 0);
                GL11.glTexCoord2f(e.u1, e.v0); GL11.glVertex3f(x + ICON_SIZE, y + ICON_SIZE, 0);
                GL11.glTexCoord2f(e.u0, e.v0); GL11.glVertex3f(x, y + ICON_SIZE, 0);
                GL11.glEnd();
            }
            GL11.glPopAttrib();
            pushed = false;
            return true;
        } catch (Throwable error) {
            if (pushed) safePopAttrib();
            disableForSession(error);
            return false;
        }
    }

    private static boolean isEligible(ItemStack stack, Key key) {
        Boolean known = ELIGIBILITY.get(key);
        if (known != null) {
            return known.booleanValue();
        }

        boolean eligible = false;
        try {
            IBakedModel model = Minecraft.getInstance().getItemRenderer().getModel(stack, null, null);
            eligible = model != null && !model.isCustomRenderer()
                    && model.getOverrides() != null && model.getOverrides().getOverrides().isEmpty();
        } catch (Throwable ignored) {
            // A failed lookup stays on vanilla rendering; do not cache the failure.
            return false;
        }

        ELIGIBILITY.put(key.copy(), Boolean.valueOf(eligible));
        while (ELIGIBILITY.size() > HARD_LIMIT) {
            Iterator<Key> iterator = ELIGIBILITY.keySet().iterator();
            if (!iterator.hasNext()) break;
            iterator.next();
            iterator.remove();
        }
        return eligible;
    }

    private static Key createKey(ItemStack stack) {
        // Geometry is refreshed at RenderTick START; fall back during early startup.
        if (lastScreenWidth <= 0 || lastScreenHeight <= 0
                || lastGuiWidth <= 0 || lastGuiHeight <= 0) {
            if (!refreshGeometry(Minecraft.getInstance().getWindow())) return null;
        }
        int width = cachedIconWidth;
        int height = cachedIconHeight;
        Key key = LOOKUP_KEY.get();
        key.set(stack.getItem(), stack.getDamageValue(), width, height);
        return key;
    }

    private static PixelRect getPixelRect(int x, int y) {
        if (lastScreenWidth <= 0 || lastScreenHeight <= 0
                || lastGuiWidth <= 0 || lastGuiHeight <= 0) {
            if (!refreshGeometry(Minecraft.getInstance().getWindow())) return null;
        }
        int framebufferWidth = lastScreenWidth;
        int framebufferHeight = lastScreenHeight;
        int pixelX = MathHelper.floor(x * cachedScaleX);
        int pixelY = framebufferHeight - MathHelper.ceil((y + ICON_SIZE) * cachedScaleY);
        int pixelWidth = cachedIconWidth;
        int pixelHeight = cachedIconHeight;
        if (pixelX < 0 || pixelY < 0 || pixelX + pixelWidth > framebufferWidth
                || pixelY + pixelHeight > framebufferHeight) {
            return null;
        }
        return new PixelRect(pixelX, pixelY, pixelWidth, pixelHeight);
    }

    /**
     * Refreshes framebuffer scaling only when the window or GUI dimensions change.
     * This keeps floating-point division and icon-size rounding out of every icon draw.
     */
    private static boolean refreshGeometry(MainWindow window) {
        int screenWidth = window.getScreenWidth();
        int screenHeight = window.getScreenHeight();
        int guiWidth = window.getGuiScaledWidth();
        int guiHeight = window.getGuiScaledHeight();
        if (screenWidth <= 0 || screenHeight <= 0 || guiWidth <= 0 || guiHeight <= 0) {
            return false;
        }
        if (screenWidth != lastScreenWidth || screenHeight != lastScreenHeight
                || guiWidth != lastGuiWidth || guiHeight != lastGuiHeight) {
            lastScreenWidth = screenWidth;
            lastScreenHeight = screenHeight;
            lastGuiWidth = guiWidth;
            lastGuiHeight = guiHeight;
            cachedScaleX = screenWidth / (double) guiWidth;
            cachedScaleY = screenHeight / (double) guiHeight;
            cachedIconWidth = Math.max(1, MathHelper.ceil(ICON_SIZE * cachedScaleX));
            cachedIconHeight = Math.max(1, MathHelper.ceil(ICON_SIZE * cachedScaleY));
        }
        return true;
    }

    private static void safePopAttrib() {
        try {
            GL11.glPopAttrib();
        } catch (Throwable ignored) {
            // Keep vanilla rendering available if a driver rejects a cache operation.
        }
    }

    private static void disableForSession(Throwable error) {
        if (!disabledAfterError) {
            disabledAfterError = true;
            DeftInventoryOptimizer.LOGGER.warn(
                    "GPU item-icon cache disabled for this session; vanilla item rendering remains active.", error);
            try { if (atlasTexture != 0) GL11.glDeleteTextures(atlasTexture); }
            catch (Throwable ignored) { /* GL context may be unavailable. */ }
            atlasTexture=0; nextSlot=0;
            for (Entry entry : ENTRIES.values()) deleteDisplayList(entry.displayList);
            ENTRIES.clear(); ELIGIBILITY.clear();
        }
    }

    private static final class PixelRect {
        private final int x, y, width, height;
        private PixelRect(int x, int y, int width, int height) {
            this.x = x; this.y = y; this.width = width; this.height = height;
        }
    }

    private static final class Key {
        private Item item;
        private int damage, width, height, hash;
        private Key(Item item, int damage, int width, int height) {
            set(item, damage, width, height);
        }
        private void set(Item item, int damage, int width, int height) {
            this.item = item; this.damage = damage; this.width = width; this.height = height;
            int result = System.identityHashCode(item);
            result = 31 * result + damage;
            result = 31 * result + width;
            result = 31 * result + height;
            this.hash = result;
        }
        private Key copy() {
            return new Key(item, damage, width, height);
        }
        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Key)) return false;
            Key key = (Key) other;
            return item == key.item && damage == key.damage
                    && width == key.width && height == key.height;
        }
        @Override public int hashCode() {
            return hash;
        }
    }

    private static final class Entry {
        private final int slot;
        private final float u0, v0, u1, v1;
        private int displayList;
        private Entry(int slot, int width, int height) {
            this.slot = slot;
            int atlasX = (slot % ATLAS_COLUMNS) * ATLAS_CELL_SIZE;
            int atlasY = (slot / ATLAS_COLUMNS) * ATLAS_CELL_SIZE;
            this.u0 = atlasX / (float) ATLAS_SIZE;
            this.v0 = atlasY / (float) ATLAS_SIZE;
            this.u1 = (atlasX + width) / (float) ATLAS_SIZE;
            this.v1 = (atlasY + height) / (float) ATLAS_SIZE;
        }
    }
}
