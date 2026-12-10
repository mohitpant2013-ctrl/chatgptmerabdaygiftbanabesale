package com.fyre.deftinventory.cache;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Invalidates references to baked models whenever Forge rebuilds the model registry. */
@Mod.EventBusSubscriber(modid = "deftinventory", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ModelReloadEvents {
    private ModelReloadEvents() { }

    @SubscribeEvent
    public static void onModelBake(ModelBakeEvent event) {
        FrameModelCache.invalidate();
    }
}
