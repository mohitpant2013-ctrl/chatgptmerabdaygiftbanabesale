package com.fyre.deftinventory.mixin;

import com.fyre.deftinventory.cache.FrameModelCache;
import com.fyre.deftinventory.cache.GpuIconCache;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.resources.IResourceManager;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @Inject(method = "func_184393_a", remap = false,
            at = @At("HEAD"), cancellable = true, require = 0)
    private void deftinventory$lookupFrameModel(ItemStack stack, World world, LivingEntity entity,
                                                 CallbackInfoReturnable<IBakedModel> cir) {
        IBakedModel cached = FrameModelCache.find(stack, world, entity);
        if (cached != null) cir.setReturnValue(cached);
    }

    @Inject(method = "func_184393_a", remap = false,
            at = @At("RETURN"), require = 0)
    private void deftinventory$storeFrameModel(ItemStack stack, World world, LivingEntity entity,
                                                CallbackInfoReturnable<IBakedModel> cir) {
        FrameModelCache.store(stack, world, entity, cir.getReturnValue());
    }

    @Inject(method = "func_175042_a", remap = false,
            at = @At("HEAD"), cancellable = true, require = 0)
    private void deftinventory$drawCachedGuiIcon(ItemStack stack, int x, int y, CallbackInfo ci) {
        if (GpuIconCache.renderOrCapture((ItemRenderer) (Object) this, stack, x, y)) {
            ci.cancel();
        }
    }


    @Inject(method = "onResourceManagerReload(Lnet/minecraft/resources/IResourceManager;)V",
            at = @At("HEAD"), require = 0)
    private void deftinventory$clearGpuIconsOnResourceReload(IResourceManager manager, CallbackInfo ci) {
        GpuIconCache.clear();
        FrameModelCache.invalidate();
    }
}
