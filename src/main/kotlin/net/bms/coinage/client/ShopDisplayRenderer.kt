package net.bms.coinage.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.bms.coinage.ShopEntity
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemDisplayContext

internal class ShopDisplayRenderer(context: BlockEntityRendererProvider.Context) : BlockEntityRenderer<ShopEntity> {
    private val items = context.itemRenderer
    private val counter = Countertop()

    override fun render(shop: ShopEntity, partialTick: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int) {
        val level = shop.level ?: return
        val camera = Minecraft.getInstance().gameRenderer.mainCamera.position
        counter.update(shop, partialTick, camera.distanceToSqr(shop.blockPos.center))
        if (counter.count == 0) return
        val brightness = LevelRenderer.getLightColor(level, shop.blockPos.above())
        for (index in 0 until counter.count) {
            val stack = shop.displayItem(index)
            val block = stack.item is BlockItem
            val tilt = counter.tilt(stack)
            val scale = counter.scale(block)
            pose.pushPose()
            pose.translate(.5, counter.height(block, tilt, scale), .5)
            pose.mulPose(Axis.YP.rotationDegrees(counter.facing))
            pose.translate(counter.offset(index), 0.0, if (counter.count == 3 && counter.offset(index) == 0.0) .08 else 0.0)
            pose.scale(scale, scale, scale)
            pose.mulPose(Axis.YP.rotationDegrees(counter.yaw(index)))
            pose.mulPose(Axis.XP.rotationDegrees(tilt))
            items.renderStatic(stack, ItemDisplayContext.GROUND, brightness, OverlayTexture.NO_OVERLAY, pose, buffers, level, index)
            pose.popPose()
        }
    }
}
