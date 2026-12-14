package net.bms.coinage.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import java.util.WeakHashMap
import net.bms.coinage.ShopEntity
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

internal class ShopDisplayRenderer(context: BlockEntityRendererProvider.Context) : BlockEntityRenderer<ShopEntity> {
    private val items = context.itemRenderer
    private val counter = Countertop()
    private val extents = WeakHashMap<BakedModel, AABB>()

    // 1.21.1 has no ItemStackRenderState. Measure the baked mesh once per resolved model.
    private fun measure(model: BakedModel): AABB {
        if (model.isCustomRenderer) return Countertop.fallback
        val pose = PoseStack()
        model.transforms.getTransform(ItemDisplayContext.GROUND).apply(false, pose)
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

    override fun render(shop: ShopEntity, partialTick: Float, pose: PoseStack, buffers: MultiBufferSource, light: Int, overlay: Int) {
        val level = shop.level ?: return
        val camera = Minecraft.getInstance().gameRenderer.mainCamera.position
        counter.update(shop, partialTick, camera.distanceToSqr(shop.blockPos.center))
        if (counter.count == 0) return
        val brightness = LevelRenderer.getLightColor(level, shop.blockPos.above())
        for (index in 0 until counter.count) {
            val stack = shop.displayItem(index)
            val model = items.getModel(stack, level, null, index)
            val bounds = extents.getOrPut(model) { measure(model) }
            val tilt = counter.tilt(stack, model.isGui3d)
            val scale = counter.fit(index, bounds, tilt)
            pose.pushPose()
            pose.translate(.5, counter.base, .5)
            pose.mulPose(Axis.YP.rotationDegrees(counter.facing))
            val pile = counter.placements(index, tilt)
            if (pile.isEmpty()) pose.translate(counter.offset(index), 0.0, counter.depth(index))
            // The original pile is specified looking north, opposite our local Z axis.
            val incline = if (pile.isEmpty()) counter.slope else -counter.slope
            if (incline != 0f) pose.mulPose(Axis.XP.rotationDegrees(incline))
            for (copy in 0 until maxOf(1, pile.size)) {
                pose.pushPose()
                if (pile.isNotEmpty()) {
                    val item = pile[copy]
                    pose.translate(-item.x.toDouble(), item.y - .3, item.z.toDouble())
                    pose.mulPose(Axis.YP.rotationDegrees(item.yaw + 180f))
                    pose.mulPose(Axis.XP.rotationDegrees(item.pitch))
                    val size = minOf(scale, 1f)
                    pose.scale(size, size, size * 1.6f)
                } else {
                    pose.translate(0.0, counter.height(index), 0.0)
                    pose.scale(scale, if (counter.mat) scale * .04f else scale, scale)
                    pose.mulPose(Axis.YP.rotationDegrees(counter.yaw(index)))
                    pose.mulPose(Axis.XP.rotationDegrees(tilt))
                }
                val center = bounds.center
                pose.translate(-center.x, -center.y, -center.z)
                items.renderStatic(stack, ItemDisplayContext.GROUND, brightness, OverlayTexture.NO_OVERLAY, pose, buffers, level, index)
                pose.popPose()
            }
            pose.popPose()
        }
        val sign = counter.sign ?: return
        val font = Minecraft.getInstance().font
        val width = font.width(sign)
        val size = minOf(.018f, .44f / maxOf(1, width))
        pose.pushPose()
        pose.translate(.5, if (counter.crate) .14 else .514375, .5)
        pose.mulPose(Axis.YP.rotationDegrees(counter.facing))
        pose.translate(0.0, 0.0, if (counter.crate) .669 else .454)
        pose.mulPose(Axis.XP.rotationDegrees(-22.5f))
        counter.quantity?.let { quantity ->
            pose.pushPose()
            pose.translate(0.0, .172, 0.0)
            pose.scale(.018f, -.018f, .018f)
            font.drawInBatch(quantity, -font.width(quantity) / 2f, -4f, 0xFFFFD35C.toInt(), false,
                pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, brightness)
            pose.popPose()
        }
        pose.scale(size, -size, size)
        font.drawInBatch(sign, -width / 2f, -4f, -1, false, pose.last().pose(), buffers,
            Font.DisplayMode.NORMAL, 0, brightness)
        pose.popPose()
    }
}
