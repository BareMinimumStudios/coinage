package net.bms.coinage.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import java.util.WeakHashMap
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.ShopAlerts
import net.bms.coinage.ShopEntity
import net.minecraft.network.chat.Component
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.renderer.LevelRenderer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.phys.AABB
import org.joml.Vector3f

internal class ShopDisplayRenderer(context: BlockEntityRendererProvider.Context?) : BlockEntityRenderer<ShopEntity> {
    private val items = context?.itemRenderer ?: Minecraft.getInstance().itemRenderer
    private val counter = Countertop()
    private val showcaseExtents = WeakHashMap<BakedModel, AABB>()
    private val extents = WeakHashMap<BakedModel, AABB>()

    // 1.21.1 has no ItemStackRenderState. Measure the baked mesh once per resolved model.
    private fun measure(model: BakedModel, context: ItemDisplayContext): AABB {
        if (model.isCustomRenderer) return Countertop.fallback
        val pose = PoseStack()
        model.transforms.getTransform(context).apply(false, pose)
        pose.translate(-.5, -.5, -.5)
        val matrix = pose.last().pose()
        val random = RandomSource.create(42L)
        val low = Vector3f(Float.POSITIVE_INFINITY)
        val high = Vector3f(Float.NEGATIVE_INFINITY)
        val point = Vector3f()
        for (side in Direction.values().toList() + null) {
            random.setSeed(42L)
            for (quad in model.getQuads(null, side, random)) {
                val data = quad.vertices
                if (data.size < 12) continue
                for (i in 0..3) {
                    val start = i * (data.size / 4)
                    point.set(Float.fromBits(data[start]), Float.fromBits(data[start + 1]), Float.fromBits(data[start + 2]))
                    matrix.transformPosition(point)
                    low.min(point)
                    high.max(point)
                }
            }
        }
        if (!low.isFinite || !high.isFinite) return Countertop.fallback
        return Countertop.usable(AABB(low.x.toDouble(), low.y.toDouble(), low.z.toDouble(),
            high.x.toDouble(), high.y.toDouble(), high.z.toDouble()))
    }

    fun preview(shop: ShopEntity, pose: PoseStack, buffers: MultiBufferSource) {
        counter.update(shop, 0f)
        counter.facing = 180f
        drawProducts(shop, pose, buffers, 15728880)
    }

    private fun drawProducts(shop: ShopEntity, pose: PoseStack, buffers: MultiBufferSource, brightness: Int) {
        val level = shop.level ?: return
        for (index in 0 until counter.count) {
            val stack = shop.displayItem(index)
            val model = items.getModel(stack, level, null, index)
            val context = counter.context(model.isGui3d)
            val cache = if (context == ItemDisplayContext.GROUND) extents else showcaseExtents
            val bounds = cache.getOrPut(model) { measure(model, context) }
            if (counter.showcase(pose, model.isGui3d, bounds) {
                items.render(stack, context, false, pose, buffers, brightness, OverlayTexture.NO_OVERLAY, model)
            }) continue
            val tilt = counter.tilt(stack, model.isGui3d)
            val scale = counter.fit(index, bounds, tilt)
            pose.pushPose()
            pose.translate(.5, counter.base, .5)
            pose.mulPose(Axis.YP.rotationDegrees(counter.facing))
            pose.translate(counter.offset(index), 0.0, counter.depth(index))
            if (counter.slope != 0f) pose.turnShop(Axis.XP, counter.slope)
            pose.translate(0.0, counter.height(index), 0.0)
            pose.scale(scale, scale, scale)
            pose.mulPose(Axis.YP.rotationDegrees(counter.yaw(index)))
            pose.mulPose(Axis.XP.rotationDegrees(tilt))
            val center = bounds.center
            pose.translate(-center.x, -center.y, -center.z)
            items.render(stack, ItemDisplayContext.GROUND, false, pose, buffers, brightness, OverlayTexture.NO_OVERLAY, model)
            pose.popPose()
        }
    }

    private fun drawAlert(icon: Component, pose: PoseStack, buffers: MultiBufferSource) {
        val client = Minecraft.getInstance()
        pose.pushPose()
        counter.placeAlert(pose)
        pose.mulPose(client.gameRenderer.mainCamera.rotation())
        counter.offsetAlert(pose)
        pose.scale(.021f, -.021f, .021f)
        client.font.drawInBatch(icon, -client.font.width(icon) / 2f, -4f, (counter.warningAlpha shl 24) or 0xFFFFFF, true,
            pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0)
        pose.popPose()
    }

    override fun render(shop: ShopEntity, partialTick: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int) {
        val level = shop.level ?: return
        val camera = Minecraft.getInstance().gameRenderer.mainCamera.position
        val distance = camera.distanceToSqr(shop.blockPos.center)
        counter.update(shop, partialTick, distance)
        if (distance < ShopAlerts.RANGE * ShopAlerts.RANGE && PurseClient.config.showShopIcons) {
            CurrencyTooltip.warning(shop.alert)?.let { drawAlert(it, pose, buffers) }
        }
        if (counter.count == 0) return
        val brightness = LevelRenderer.getLightColor(level, shop.blockPos.above())
        drawProducts(shop, pose, buffers, brightness)
        val sign = counter.sign ?: return
        val font = Minecraft.getInstance().font
        val width = font.width(sign)
        pose.pushPose()
        val size = counter.placeSign(pose, width)
        counter.quantity?.let { quantity ->
            pose.pushPose()
            pose.translate(0.0, .172, 0.0)
            pose.scale(.018f, -.018f, .018f)
            font.drawInBatch(quantity, -font.width(quantity) / 2f, -4f, (counter.signAlpha shl 24) or 0xFFD35C, false,
                pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, brightness)
            pose.popPose()
        }
        repeat(if (counter.shelf || counter.hook) 2 else 1) { row ->
            pose.pushPose()
            if (row == 1) counter.secondSign(pose)
            pose.scale(size, -size, size)
            if (!counter.payment.isEmpty) {
                pose.pushPose()
                val model = items.getModel(counter.payment, level, null, 0)
                val bounds = showcaseExtents.getOrPut(model) { measure(model, ItemDisplayContext.GUI) }
                counter.placePayment(pose, width, font.width(counter.payment.count.toString()), bounds)
                items.render(counter.payment, ItemDisplayContext.GUI, false, pose, buffers, brightness, OverlayTexture.NO_OVERLAY, model)
                pose.popPose()
            }
            font.drawInBatch(sign, -width / 2f, -4f, (counter.signAlpha shl 24) or 0xFFFFFF, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, 0, brightness)
            pose.popPose()
        }
        pose.popPose()
    }
}

internal fun PoseStack.turnShop(axis: Axis, angle: Float) = mulPose(axis.rotationDegrees(angle))
