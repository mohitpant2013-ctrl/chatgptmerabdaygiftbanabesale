package com.fyre.deftinventory.cache;

import com.fyre.deftinventory.DeftInventoryOptimizer;
import com.fyre.deftinventory.config.DeftInventoryConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.MainWindow;
import org.lwjgl.opengl.GL11;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Small GPU-resident cache for static 16x16 GUI item icons.
 *
 * The first draw is vanilla. At the end of that draw, the already-rendered icon
 * is copied from the active framebuffer into a GL 1.1 texture. Later hotbar and
 * inventory draws use one textured quad instead of resolving/drawing the model.
 *
 * This deliberately excludes NBT, enchant glint, override models and custom
 * renderers. Count and durability overlays are rendered by vanilla separately.
 * All methods are called from ItemRenderer on the client render thread.
 */
public final class GpuIconCache {
    private static final int ICON_SIZE = 16;
    private static final int HARD_LIMIT = 256;
    private static final Map<Key, Entry> ENTRIES =
            new LinkedHashMap<Key, Entry>(128, 0.75F, true);
    private static boolean disabledAfterError;

    private GpuIconCache() { }

    public static boolean renderIfCached(ItemStack stack, int x, int y) {
        if (!isEligible(stack)) {
            return false;
        }

        Key key = createKey(stack);
        if (key == null) {
            return false;
        }

        Entry entry = ENTRIES.get(key);
        if (entry == null) {
            return false;
        }

        boolean pushed = false;
        try {
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            pushed = true;
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, entry.textureId);

            // OpenGL 2.1 compatibility-profile textured quad. Texture V is
            // flipped because glCopyTexImage2D reads from the lower-left origin.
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

    public static void captureAfterVanillaRender(ItemStack stack, int x, int y) {
        if (disabledAfterError || !isEligible(stack)) {
            return;
        }

        Key key = createKey(stack);
        if (key == null || ENTRIES.containsKey(key)) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        MainMainWindow window = minecraft.getWindow();
        int framebufferWidth = window.getScreenWidth();
        int framebufferHeight = window.getScreenHeight();
        if (framebufferWidth <= 0 || framebufferHeight <= 0
                || window.getGuiScaledWidth() <= 0 || window.getGuiScaledHeight() <= 0) {
            return;
        }

        double scaleX = framebufferWidth / (double) window.getGuiScaledWidth();
        double scaleY = framebufferHeight / (double) window.getGuiScaledHeight();
        int pixelX = MathHelper.floor(x * scaleX);
        int pixelY = framebufferHeight - MathHelper.ceil((y + ICON_SIZE) * scaleY);
        int pixelWidth = Math.max(1, MathHelper.ceil(ICON_SIZE * scaleX));
        int pixelHeight = Math.max(1, MathHelper.ceil(ICON_SIZE * scaleY));

        if (pixelX < 0 || pixelY < 0 || pixelX + pixelWidth > framebufferWidth
                || pixelY + pixelHeight > framebufferHeight) {
            return;
        }

        int textureId = 0;
        boolean pushed = false;
        try {
            GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
            pushed = true;
            textureId = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textureId);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
            GL11.glCopyTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8,
                    pixelX, pixelY, pixelWidth, pixelHeight, 0);
            GL11.glPopAttrib();
            pushed = false;

            ENTRIES.put(key, new Entry(textureId, pixelWidth, pixelHeight));
            textureId = 0;
            trimToLimit();
        } catch (Throwable error) {
            if (pushed) {
                safePopAttrib();
            }
            if (textureId != 0) {
                GL11.glDeleteTextures(textureId);
            }
            disableForSession(error);
        }
    }

    /** Called before Minecraft rebuilds item/texture resources. */
    public static void clear() {
        for (Entry entry : ENTRIES.values()) {
            GL11.glDeleteTextures(entry.textureId);
        }
        ENTRIES.clear();
        disabledAfterError = false;
    }

    private static boolean isEligible(ItemStack stack) {
        if (disabledAfterError || !DeftInventoryConfig.ENABLE_GPU_ICON_CACHE.get()
                || stack == null || stack.isEmpty() || stack.hasTag() || stack.isEnchanted()) {
            return false;
        }

        try {
            IBakedModel model = Minecraft.getInstance().getItemRenderer().getModel(stack, null, null);
            return model != null && !model.isCustomRenderer()
                    && model.getOverrides() != null && model.getOverrides().isEmpty();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Key createKey(ItemStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft.getWindow();
        int width = Math.max(1, MathHelper.ceil(ICON_SIZE
                * window.getWidth() / (double) window.getGuiScaledWidth()));
        int height = Math.max(1, MathHelper.ceil(ICON_SIZE
                * window.getHeight() / (double) window.getGuiScaledHeight()));
        return new Key(stack.getItem(), stack.getDamageValue(), width, height);
    }

    private static void trimToLimit() {
        int limit = DeftInventoryConfig.MAX_GPU_ICON_CACHE_ENTRIES.get();
        while (ENTRIES.size() > Math.min(HARD_LIMIT, limit)) {
            Iterator<Map.Entry<Key, Entry>> iterator = ENTRIES.entrySet().iterator();
            if (!iterator.hasNext()) {
                return;
            }
            Entry oldest = iterator.next().getValue();
            iterator.remove();
            GL11.glDeleteTextures(oldest.textureId);
        }
    }

    private static void safePopAttrib() {
        try {
            GL11.glPopAttrib();
        } catch (Throwable ignored) {
            // Preserve the vanilla renderer if the driver rejected the cache path.
        }
    }

    private static void disableForSession(Throwable error) {
        if (!disabledAfterError) {
            disabledAfterError = true;
            DeftInventoryOptimizer.LOGGER.warn(
                    "GPU item-icon cache disabled for this session; vanilla item rendering remains active.", error);
            clearTexturesAfterFailure();
        }
    }

    private static void clearTexturesAfterFailure() {
        try {
            for (Entry entry : ENTRIES.values()) {
                GL11.glDeleteTextures(entry.textureId);
            }
            ENTRIES.clear();
        } catch (Throwable ignored) {
            ENTRIES.clear();
        }
    }

    private static final class Key {
        private final Item item;
        private final int damage;
        private final int width;
        private final int height;

        private Key(Item item, int damage, int width, int height) {
            this.item = item;
            this.damage = damage;
            this.width = width;
            this.height = height;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Key)) return false;
            Key key = (Key) other;
            return item == key.item && damage == key.damage
                    && width == key.width && height == key.height;
        }

        @Override
        public int hashCode() {
            int result = System.identityHashCode(item);
            result = 31 * result + damage;
            result = 31 * result + width;
            result = 31 * result + height;
            return result;
        }
    }

    private static final class Entry {
        private final int textureId;
        private final int width;
        private final int height;

        private Entry(int textureId, int width, int height) {
            this.textureId = textureId;
            this.width = width;
            this.height = height;
        }
    }
}
