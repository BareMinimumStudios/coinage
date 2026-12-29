package net.bms.coinage.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.ShopAlerts
import net.bms.coinage.ShopEntity
import net.minecraft.network.chat.Component
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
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

internal class ShopDisplayRenderer(context: BlockEntityRendererProvider.Context?) : BlockEntityRenderer<ShopEntity, ShopDisplayRenderer.State> {
    private val models = context?.itemModelResolver() ?: Minecraft.getInstance().itemModelResolver

    class State : BlockEntityRenderState() {
        val counter = Countertop()
        var warning: Component? = null
        // Most displays use one product and no barter icon.
        private val models = arrayOfNulls<ItemStackRenderState>(4)
        fun item(index: Int) = models[index] ?: ItemStackRenderState().also { models[index] = it }
        val payment get() = item(3)
        val bounds = Array(3) { Countertop.fallback }
        val scales = FloatArray(3)
        val angles = FloatArray(3)
        val solids = BooleanArray(3)
    }

    override fun createRenderState() = State()

    override fun extractRenderState(shop: ShopEntity, state: State, partialTick: Float, camera: Vec3, breaking: ModelFeatureRenderer.CrumblingOverlay?) {
        super.extractRenderState(shop, state, partialTick, camera, breaking)
        val level = shop.level
        val distance = camera.distanceToSqr(Vec3.atCenterOf(shop.blockPos))
        state.warning = if (distance < ShopAlerts.RANGE * ShopAlerts.RANGE && PurseClient.config.showShopIcons)
            CurrencyTooltip.warning(shop.alert) else null
        state.counter.update(shop, partialTick, distance)
        if (!state.counter.payment.isEmpty) {
            models.updateForTopItem(state.payment, state.counter.payment, ItemDisplayContext.GUI, level, null, 0)
        }
        if (level != null && state.counter.count > 0) state.lightCoords = LightCoordsUtil.getLightCoords(level, shop.blockPos.above())
        extractProducts(shop, state)
    }

    fun extractProducts(shop: ShopEntity, state: State) {
        val level = shop.level
        for (index in 0 until state.counter.count) {
            val item = state.item(index)
            val stack = shop.displayItem(index)
            models.updateForTopItem(item, stack, ItemDisplayContext.GROUND, level, null, index)
            val bounds = Countertop.usable(item.modelBoundingBox)
            state.bounds[index] = bounds
            val solid = bounds.zsize > .25 * maxOf(bounds.xsize, bounds.ysize)
            state.solids[index] = solid
            val context = state.counter.context(solid)
            if (context != ItemDisplayContext.GROUND) {
                models.updateForTopItem(item, stack, context, level, null, index)
                state.bounds[index] = Countertop.usable(item.modelBoundingBox)
                continue
            }
            state.angles[index] = state.counter.tilt(stack, solid)
            state.scales[index] = state.counter.fit(index, bounds, state.angles[index])
        }
    }

    fun submitProducts(state: State, pose: PoseStack, nodes: SubmitNodeCollector) {
        val counter = state.counter
        for (index in 0 until counter.count) {
            val tilt = state.angles[index]
            if (counter.showcase(pose, state.solids[index], state.bounds[index]) {
                state.item(index).submit(pose, nodes, state.lightCoords, OverlayTexture.NO_OVERLAY, 0)
            }) continue
            val scale = state.scales[index]
            pose.pushPose()
            pose.translate(.5, counter.base, .5)
            pose.rotateDegrees(Axis.YP, counter.facing)
            pose.translate(counter.offset(index), 0.0, counter.depth(index))
            if (counter.slope != 0f) pose.turnShop(Axis.XP, counter.slope)
            pose.translate(0.0, counter.height(index), 0.0)
            pose.scale(scale, scale, scale)
            pose.rotateDegrees(Axis.YP, counter.yaw(index))
            pose.rotateDegrees(Axis.XP, tilt)
            val center = state.bounds[index].center
            pose.translate(-center.x, -center.y, -center.z)
            state.item(index).submit(pose, nodes, state.lightCoords, OverlayTexture.NO_OVERLAY, 0)
            pose.popPose()
        }
    }

    override fun submit(state: State, pose: PoseStack, nodes: SubmitNodeCollector, camera: CameraRenderState) {
        val counter = state.counter
        state.warning?.let { icon ->
            pose.pushPose()
            counter.placeAlert(pose)
            pose.rotate(camera.orientation)
            counter.offsetAlert(pose)
            pose.scale(.021f, -.021f, .021f)
            nodes.submitText(pose, -Minecraft.getInstance().font.width(icon) / 2f, -4f, icon.visualOrderText,
                true, Font.DisplayMode.NORMAL, 0xF000F0, (counter.warningAlpha shl 24) or 0xFFFFFF, 0, 0)
            pose.popPose()
        }
        submitProducts(state, pose, nodes)
        val sign = counter.sign ?: return
        val font = Minecraft.getInstance().font
        val width = font.width(sign)
        pose.pushPose()
        val size = counter.placeSign(pose, width)
        counter.quantity?.let { quantity ->
            pose.pushPose()
            pose.translate(0.0, .172, 0.0)
            pose.scale(.018f, -.018f, .018f)
            nodes.submitText(pose, -font.width(quantity) / 2f, -4f, quantity.visualOrderText, false,
                Font.DisplayMode.NORMAL, state.lightCoords, (counter.signAlpha shl 24) or 0xFFD35C, 0, 0)
            pose.popPose()
        }
        repeat(if (counter.shelf || counter.hook) 2 else 1) { row ->
            pose.pushPose()
            if (row == 1) counter.secondSign(pose)
            pose.scale(size, -size, size)
            if (!counter.payment.isEmpty) {
                pose.pushPose()
                val bounds = Countertop.usable(state.payment.modelBoundingBox)
                counter.placePayment(pose, width, font.width(counter.payment.count.toString()), bounds)
                state.payment.submit(pose, nodes, state.lightCoords, OverlayTexture.NO_OVERLAY, 0)
                pose.popPose()
            }
            nodes.submitText(pose, -width / 2f, -4f, sign.visualOrderText, false, Font.DisplayMode.NORMAL,
                state.lightCoords, (counter.signAlpha shl 24) or 0xFFFFFF, 0, 0)
            pose.popPose()
        }
        pose.popPose()
    }
}

internal fun PoseStack.turnShop(axis: Axis, angle: Float) = rotateDegrees(axis, angle)
