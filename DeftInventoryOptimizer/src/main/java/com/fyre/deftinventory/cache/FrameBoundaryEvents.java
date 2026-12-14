package com.fyre.deftinventory.cache;

import com.fyre.deftinventory.DeftInventoryOptimizer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Advances the cache epoch at the start of each client render tick. */
@Mod.EventBusSubscriber(modid = DeftInventoryOptimizer.MOD_ID,
        value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FrameBoundaryEvents {
    private FrameBoundaryEvents() { }

    @SubscribeEvent
    public static void onRenderTick(RenderTickEvent event) {
        if (event.phase == RenderTickEvent.Phase.START) {
            FrameModelCache.beginFrame();
        }
    }
}
