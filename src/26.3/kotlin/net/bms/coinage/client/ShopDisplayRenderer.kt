package net.bms.coinage.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.bms.coinage.ShopEntity
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.state.level.CameraRenderState
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.util.LightCoordsUtil
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.phys.Vec3

internal class ShopDisplayRenderer(context: BlockEntityRendererProvider.Context) : BlockEntityRenderer<ShopEntity, ShopDisplayRenderer.State> {
    private val models = context.itemModelResolver()

    class State : BlockEntityRenderState() {
        val counter = Countertop()
        val items = Array(3) { ItemStackRenderState() }
        val bounds = Array(3) { Countertop.fallback }
        val scales = FloatArray(3)
        val angles = FloatArray(3)
    }

    override fun createRenderState() = State()

    override fun extractRenderState(shop: ShopEntity, state: State, partialTick: Float, camera: Vec3, breaking: ModelFeatureRenderer.CrumblingOverlay?) {
        super.extractRenderState(shop, state, partialTick, camera, breaking)
        val level = shop.level
        state.counter.update(shop, partialTick, camera.distanceToSqr(Vec3.atCenterOf(shop.blockPos)))
        if (level != null && state.counter.count > 0) state.lightCoords = LightCoordsUtil.getLightCoords(level, shop.blockPos.above())
        for (index in 0 until state.counter.count) {
            val stack = shop.displayItem(index)
            models.updateForTopItem(state.items[index], stack, ItemDisplayContext.GROUND, level, null, index)
            val bounds = Countertop.usable(state.items[index].modelBoundingBox)
            state.bounds[index] = bounds
            val solid = bounds.zsize > .25 * maxOf(bounds.xsize, bounds.ysize)
            state.angles[index] = state.counter.tilt(stack, solid)
            state.scales[index] = state.counter.fit(index, bounds, state.angles[index])
        }
    }

    override fun submit(state: State, pose: PoseStack, nodes: SubmitNodeCollector, camera: CameraRenderState) {
        val counter = state.counter
        for (index in 0 until counter.count) {
            val tilt = state.angles[index]
            val scale = state.scales[index]
            pose.pushPose()
            pose.translate(.5, counter.height(index), .5)
            pose.rotateDegrees(Axis.YP, counter.facing)
            pose.translate(counter.offset(index), 0.0, if (counter.count == 3 && counter.offset(index) == 0.0) .08 else 0.0)
            pose.scale(scale, scale, scale)
            pose.rotateDegrees(Axis.YP, counter.yaw(index))
            pose.rotateDegrees(Axis.XP, tilt)
            val center = state.bounds[index].center
            pose.translate(-center.x, -center.y, -center.z)
            state.items[index].submit(pose, nodes, state.lightCoords, OverlayTexture.NO_OVERLAY, 0)
            pose.popPose()
        }
    }
}
