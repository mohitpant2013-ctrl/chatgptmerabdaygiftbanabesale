package com.fyre.deftinventory.highlight;

import com.fyre.deftinventory.DeftInventoryOptimizer;
import com.fyre.deftinventory.config.DeftInventoryConfig;
import com.fyre.deftinventory.config.DeftInventoryConfig.HighlightStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiContainerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Draws a configurable Totem marker only on slots backed by the local player's
 * inventory while the player's own inventory screen is open.
 */
@Mod.EventBusSubscriber(modid = DeftInventoryOptimizer.MOD_ID,
        value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class TotemHighlightRenderer {
    private TotemHighlightRenderer() { }

    @SubscribeEvent
    public static void onInventoryBackground(GuiContainerEvent.DrawBackground event) {
        // Hard boundary: never render on chest or any other container GUI.
        if (!(event.getGuiContainer() instanceof InventoryScreen)
                || !DeftInventoryConfig.ENABLE_TOTEM_HIGHLIGHT.get()) {
            return;
        }

        PlayerEntity player = Minecraft.getInstance().player;
        if (player == null) return;

        int alpha = DeftInventoryConfig.TOTEM_ALPHA.get();
        if (alpha == 0) return;

        int color = (alpha << 24)
                | (DeftInventoryConfig.TOTEM_RED.get() << 16)
                | (DeftInventoryConfig.TOTEM_GREEN.get() << 8)
                | DeftInventoryConfig.TOTEM_BLUE.get();
        HighlightStyle style = DeftInventoryConfig.TOTEM_STYLE.get();
        int thickness = Math.max(1, Math.min(4, DeftInventoryConfig.OUTLINE_THICKNESS.get()));

        InventoryScreen screen = (InventoryScreen) event.getGuiContainer();
        int left = screen.getGuiLeft();
        int top = screen.getGuiTop();

        for (Slot slot : player.inventoryContainer.inventorySlots) {
            if (slot == null
                    || slot.inventory != player.inventory
                    || !slot.getHasStack()
                    || slot.getStack().getItem() != Items.TOTEM_OF_UNDYING
                    || !isEnabledPlayerSlot(slot.getSlotIndex())) {
                continue;
            }
            drawHighlight(event, left + slot.xPos, top + slot.yPos, color, style, thickness);
        }
    }

    /**
     * Player inventory indices: hotbar 0-8, main 9-35, armor 36-39,
     * offhand 40. The local-inventory check happens before this mapping.
     */
    private static boolean isEnabledPlayerSlot(int index) {
        if (index >= 0 && index <= 8) return DeftInventoryConfig.HIGHLIGHT_HOTBAR.get();
        if (index >= 9 && index <= 35) return DeftInventoryConfig.HIGHLIGHT_MAIN_INVENTORY.get();
        if (index >= 36 && index <= 39) return DeftInventoryConfig.HIGHLIGHT_ARMOR.get();
        if (index == 40) return DeftInventoryConfig.HIGHLIGHT_OFFHAND.get();
        return false;
    }

    private static void drawHighlight(GuiContainerEvent.DrawBackground event, int x, int y,
                                      int color, HighlightStyle style, int thickness) {
        if (style == HighlightStyle.FILL || style == HighlightStyle.BOTH) {
            AbstractGui.fill(event.getMatrixStack(), x, y, x + 16, y + 16, color);
        }
        if (style == HighlightStyle.OUTLINE || style == HighlightStyle.BOTH) {
            AbstractGui.fill(event.getMatrixStack(), x, y, x + 16, y + thickness, color);
            AbstractGui.fill(event.getMatrixStack(), x, y + 16 - thickness, x + 16, y + 16, color);
            AbstractGui.fill(event.getMatrixStack(), x, y + thickness, x + thickness, y + 16 - thickness, color);
            AbstractGui.fill(event.getMatrixStack(), x + 16 - thickness, y + thickness, x + 16, y + 16 - thickness, color);
        }
    }
}
