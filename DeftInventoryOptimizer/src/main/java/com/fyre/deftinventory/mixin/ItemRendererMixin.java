package com.fyre.deftinventory.mixin;

import com.fyre.deftinventory.cache.FrameModelCache;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.model.IBakedModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @Inject(method = "getModel(Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;Lnet/minecraft/entity/LivingEntity;)Lnet/minecraft/client/renderer/model/IBakedModel;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void deftinventory$lookupFrameModel(ItemStack stack, World world, LivingEntity entity,
                                                 CallbackInfoReturnable<IBakedModel> cir) {
        IBakedModel cached = FrameModelCache.find(stack, world, entity);
        if (cached != null) cir.setReturnValue(cached);
    }

    @Inject(method = "getModel(Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;Lnet/minecraft/entity/LivingEntity;)Lnet/minecraft/client/renderer/model/IBakedModel;",
            at = @At("RETURN"), require = 0)
    private void deftinventory$storeFrameModel(ItemStack stack, World world, LivingEntity entity,
                                                CallbackInfoReturnable<IBakedModel> cir) {
        FrameModelCache.store(stack, world, entity, cir.getReturnValue());
    }
}
