package net.bms.coinage.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.bms.coinage.client.ShopPreview;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
abstract class ShopPreviewMixin {
    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void coinage$preview(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector nodes,
                                 CameraRenderState camera, CallbackInfo callback) {
        if (state instanceof ShopPreview preview) {
            preview.draw(pose, nodes);
            callback.cancel();
        }
    }
}
