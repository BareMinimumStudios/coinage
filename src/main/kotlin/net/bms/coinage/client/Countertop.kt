package net.bms.coinage.client

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import net.bms.coinage.ClientPurseState
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.ExchangeRates
import net.bms.coinage.ShopDesign
import net.bms.coinage.DisplayMode
import net.bms.coinage.ShopEntity
import net.bms.coinage.ShopPresentation
import net.minecraft.ChatFormatting
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.core.component.DataComponents
import net.minecraft.world.phys.AABB
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.state.properties.BlockStateProperties

internal class Countertop(private var presentation: ShopPresentation = ShopPresentation()) {
    private val mode get() = presentation.mode
    var count = 0
    var facing = 0f
    var rotation = 0f
    var lift = 0.0

    val hook get() = presentation.design == ShopDesign.HOOK
    private val mat get() = presentation.design == ShopDesign.BLANKET
    val shelf get() = presentation.design == ShopDesign.SHELF
    val crate get() = presentation.design == ShopDesign.CRATE
    val case get() = presentation.design == ShopDesign.CASE
    var quantity: Component? = null
        private set
    var payment = ItemStack.EMPTY
        private set
    var sign: Component? = null
        private set

    fun update(shop: ShopEntity, partialTick: Float, distanceSquared: Double = 0.0) {
        count = when {
            distanceSquared > 48 * 48 -> 0
            distanceSquared > 24 * 24 -> minOf(shop.displayCount, 1)
            else -> shop.displayCount
        }
        nearby = distanceSquared < 12 * 12
        presentation = shop.presentation
        payment = ItemStack.EMPTY
        sign = null
        quantity = null
        if (count == 0) return
        spaceBelow = hook && nearby && shop.level?.isEmptyBlock(shop.blockPos.below()) == true
        if (nearby && shop.hasSingleProduct && presentation.design.single) {
            val offer = shop.displayOffer(0)
            val key = Label(if (crate) 0 else offer.stack.count, offer.price, ClientPurseState.rates)
            if (crate) quantity = amounts.getOrPut(offer.stack.count) { Component.literal("×${offer.stack.count}") }
            payment = offer.payment
            sign = if (offer.barter) key.caption(Component.literal("   " + payment.count)) else labels.getOrPut(key) {
                if (labels.size >= 128) labels.clear()
                key.caption(CurrencyTooltip.inline(offer.price, ClientPurseState.rates, ChatFormatting.WHITE))
            }
        }
        facing = when (shop.blockState.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction.NORTH -> 180f
            Direction.EAST -> 90f
            Direction.WEST -> -90f
            else -> 0f
        }
        val time = ((shop.level?.gameTime ?: 0L) % 144L) + partialTick
        rotation = if (mode == DisplayMode.TURN) time * 2.5f else 0f
        lift = if (mat || mode == DisplayMode.FLOAT) .065 + .045 * sin(time * Math.PI / 36) else 0.0
    }

    // Coordinates are relative to the center of the block, facing the customer.
    private enum class Board(val y: Double, val z: Double, val width: Float, val scale: Float, val tilt: Float = 0f) {
        SHELF(8.75 / 16, -.022, .7f, .015f),
        CRATE(.14, .669, .44f, .018f, -22.5f),
        CASE(.514375, .454, .44f, .018f, -22.5f),
        HOOK(11.0 / 16, .036, .56f, .016f),
        PEDESTAL(5.5 / 16, .332, .61f, .017f),
        BLANKET(.007, .307, .56f, .016f, -90f),
        SILL(1.36 / 16, .499, .63f, .014f)
    }

    fun placeSign(pose: PoseStack, width: Int): Float {
        val board = when (presentation.design) {
            ShopDesign.SHELF -> Board.SHELF
            ShopDesign.CRATE -> Board.CRATE
            ShopDesign.CASE -> Board.CASE
            ShopDesign.HOOK -> Board.HOOK
            ShopDesign.PEDESTAL -> Board.PEDESTAL
            ShopDesign.BLANKET -> Board.BLANKET
            ShopDesign.SILL -> Board.SILL
            ShopDesign.COUNTER -> return 0f
        }
        pose.translate(.5, board.y, .5)
        pose.turnShop(Axis.YP, facing)
        pose.translate(0.0, 0.0, board.z)
        if (board.tilt != 0f) pose.turnShop(Axis.XP, board.tilt)
        return minOf(board.scale, board.width / maxOf(1, width))
    }

    // The three spaces before the payment count reserve twelve font pixels.
    fun placePayment(pose: PoseStack, width: Int, digits: Int, bounds: AABB) {
        val size = (10.0 / maxOf(1.0, bounds.xsize, bounds.ysize, bounds.zsize)).toFloat()
        pose.translate(width / 2.0 - digits - 6, 0.0, .35)
        pose.scale(size, -size, size * .04f)
        val center = bounds.center
        pose.translate(-center.x, -center.y, -center.z)
    }

    fun secondSign(pose: PoseStack) {
        if (hook) {
            pose.translate(0.0, 0.0, -2 * Board.HOOK.z)
            pose.turnShop(Axis.YP, 180f)
        } else pose.translate(0.0, -7.0 / 16, 0.0)
    }

    fun yaw(index: Int) = rotation +
        if (index == 0 && presentation.featured > 0) presentation.turns * 45f else 0f

    private fun lowerShelf(index: Int) = presentation.design == ShopDesign.SHELF &&
        count > 1 && presentation.place(index, count) != 0

    fun surface(index: Int) = if (lowerShelf(index)) 3 else presentation.design.surface

    // Work in the tray's local coordinates so yaw and scale preserve contact.
    val slope get() = when (presentation.design) {
        ShopDesign.CRATE -> 40f
        ShopDesign.CASE -> 22.5f
        else -> 0f
    }

    val base get() = when (presentation.design) {
        ShopDesign.BLANKET -> .02 / 16
        ShopDesign.CRATE -> .3
        ShopDesign.CASE -> .942
        else -> 0.0
    }

    fun depth(index: Int) = when (presentation.design) {
        ShopDesign.SHELF -> -.22
        ShopDesign.CRATE -> 0.0
        ShopDesign.CASE -> 0.0
        ShopDesign.BLANKET -> -.09
        ShopDesign.SILL -> -.08
        else -> if (count == 3 && offset(index) == 0.0) .08 else 0.0
    }

    fun offset(index: Int): Double {
        val place = presentation.place(index, count)
        if (presentation.design == ShopDesign.HOOK && count == 2) {
            return if (place == 0) -.3125 else .3125
        }
        if (presentation.design == ShopDesign.SHELF) {
            if (count < 3 || place == 0) return 0.0
            return if (place == 1) -.17 else .17
        }
        if (presentation.design == ShopDesign.CASE || presentation.design == ShopDesign.CRATE) {
            return when (count) {
                3 -> if (place == 0) 0.0 else if (place == 1) -.235 else .235
                2 -> if (place == 0) -.17 else .17
                else -> 0.0
            }
        }
        return when (count) {
            3 -> when (place) {
                1 -> -.31
                2 -> .31
                else -> 0.0
            }
            2 -> if (place == 0) -.21 else .21
            else -> 0.0
        }
    }

    fun tilt(stack: ItemStack, solid: Boolean): Float = when {
        mat -> if (solid) 0f else -30f
        solid || presentation.design == ShopDesign.HOOK -> 0f
        slope != 0f -> -90f
        mode == DisplayMode.FLOAT -> 0f
        stack.has(DataComponents.POTION_CONTENTS) -> 0f
        stack.has(DataComponents.FOOD) || stack.item == Items.BOOK ||
            stack.item == Items.WRITTEN_BOOK || stack.item == Items.ENCHANTED_BOOK -> -70f
        stack.isDamageableItem -> -38f
        else -> -15f
    }

    private val offsets = DoubleArray(3)

    // Spud’s Shops stores Y rotation before X rotation in each crate placement.
    private data class Placement(val x: Float, val y: Float, val z: Float, val yaw: Float, val pitch: Float)
    private var nearby = false
    private var spaceBelow = false
    private val showcase get() = nearby && count == 1 && mode == DisplayMode.STILL &&
        (crate || case || shelf || presentation.design == ShopDesign.HOOK || presentation.design == ShopDesign.SILL)

    fun context(solid: Boolean) = when {
        !showcase -> ItemDisplayContext.GROUND
        solid && !crate -> ItemDisplayContext.NONE
        else -> ItemDisplayContext.GUI
    }

    fun showcase(pose: PoseStack, solid: Boolean, bounds: AABB, draw: () -> Unit): Boolean {
        if (!showcase) return false
        val fit = (1.0 / maxOf(1.0, bounds.xsize, bounds.ysize, bounds.zsize)).toFloat()
        pose.pushPose()
        pose.translate(.5, 0.0, .5)
        pose.turnShop(Axis.YP, facing - 180f)
        when {
            crate -> {
                if (solid) pose.translate(0.0, -.18, -.08)
                pose.translate(0.0, .3, 0.0)
                pose.turnShop(Axis.XP, 40f)
                pose.translate(0.0, -.3, 0.0)
                if (solid) pose.scale(.95f, 1.2f, .95f)
                for (item in if (solid) blocks else goods) {
                    pose.pushPose()
                    pose.translate(item.x.toDouble(), item.y.toDouble(), -item.z.toDouble())
                    pose.turnShop(Axis.YP, item.yaw)
                    pose.turnShop(Axis.XP, item.pitch - if (solid) 40f else 0f)
                    if (solid) pose.scale(.4f * fit, .31667f * fit, .4f * fit)
                    else pose.scale(.5f * fit, .5f * fit, .8f * fit)
                    draw()
                    pose.popPose()
                }
            }
            case -> {
                pose.translate(0.0, .955, 0.0)
                pose.turnShop(Axis.YP, 180f)
                pose.turnShop(Axis.XP, -67.5f)
                val size = fit * if (solid) .3f else .4f
                pose.scale(size, size, size)
                draw()
            }
            hook -> {
                pose.translate(0.0, if (solid || !spaceBelow) .25 else .02, 0.0)
                if (solid) pose.turnShop(Axis.YP, 180f) else pose.turnShop(Axis.ZP, 45f)
                val size = fit * if (solid) .5f else if (spaceBelow) .7f else .34f
                pose.scale(size, size, size)
                draw()
            }
            presentation.design == ShopDesign.SILL -> {
                val size = fit * if (solid) .22f else .31f
                for (side in -1..1) {
                    pose.pushPose()
                    val y = .163 + size * bounds.ysize / 2
                    pose.translate(side * .27, y, .09 * side * side)
                    pose.turnShop(Axis.YP, 180f + side * 20f)
                    pose.scale(size, size, size)
                    val center = bounds.center
                    pose.translate(-center.x, -center.y, -center.z)
                    draw()
                    pose.popPose()
                }
            }
            else -> {
                // Both shelf levels belong to the same offer.
                for (row in 0..1) for (side in -1..1 step 2) for (layer in 0 until (if (solid) 1 else 3)) {
                    pose.pushPose()
                    val height = if (solid) .284 else .204 + layer * .02
                    pose.translate(side * (if (solid) .23 else .2), height + row * .44, .3)
                    if (!solid) pose.turnShop(Axis.XP, 90f)
                    pose.turnShop(if (solid) Axis.YP else Axis.ZP, side * (layer + 1) * 55f)
                    val size = fit * if (solid) .2f else .4f
                    pose.scale(size, size, size)
                    draw()
                    pose.popPose()
                }
            }
        }
        pose.popPose()
        return true
    }

    fun fit(index: Int, bounds: AABB, tilt: Float): Float {
        val radians = Math.toRadians(tilt.toDouble())
        val c = abs(cos(radians))
        val s = abs(sin(radians))
        val height = bounds.ysize * c + bounds.zsize * s
        val depth = bounds.zsize * c + bounds.ysize * s
        // Leave space for the full sweep of rotating blocks, including the corners.
        val span = if (mode == DisplayMode.TURN || (index == 0 && presentation.turns != 0))
            hypot(bounds.xsize, depth) else maxOf(bounds.xsize, depth)
        val width = when (count) { 3 -> .275; 2 -> .38; else -> .52 }
        val limit = when (presentation.design) {
            ShopDesign.SHELF -> .275
            ShopDesign.BLANKET -> if (count == 1) .53 else width
            ShopDesign.PEDESTAL -> .42
            ShopDesign.HOOK -> .28
            ShopDesign.CRATE -> when {
                count == 1 -> .44
                count == 2 -> .32
                else -> .22
            }
            ShopDesign.CASE -> if (count == 1) .4 else if (count == 2) .29 else .21
            else -> width
        }
        val clearance = when (presentation.design) {
            ShopDesign.HOOK -> .34
            ShopDesign.SHELF -> .30
            ShopDesign.CASE -> .14
            else -> .48
        }
        val scale = minOf(if (tilt == -90f) 1.6 else 1.0, limit / maxOf(.01, span), clearance / maxOf(.01, height))
        offsets[index] = when (presentation.design) {
            ShopDesign.SILL -> .163 + scale * height / 2 + lift
            ShopDesign.HOOK -> .4 - scale * height / 2 + lift.coerceAtMost(.04)
            ShopDesign.BLANKET -> lift + scale * height / 2
            ShopDesign.CRATE -> scale * height / 2 + lift
            ShopDesign.CASE -> .001 + scale * height / 2 + lift
            else -> surface(index) / 16.0 + .012 + scale * height / 2 + lift.coerceAtMost(clearance - scale * height)
        }
        return scale.toFloat()
    }

    fun height(index: Int) = offsets[index]

    private data class Label(val quantity: Int, val price: Long, val rates: ExchangeRates) {
        fun caption(amount: Component): Component {
            if (quantity == 0) return amount
            return Component.empty().append(Component.literal("×$quantity ").withStyle(ChatFormatting.YELLOW)).append(amount)
        }
    }

    companion object {
        private val amounts = mutableMapOf<Int, Component>()
        private val labels = mutableMapOf<Label, Component>()
        private val goods = listOf(
            Placement(0.02f, 0.2f, 0.33f, -8f, 0f),
            Placement(-0.23f, 0.53f, 0.26f, -4f, -4f),
            Placement(0.02f, 0.4f, 0.28f, 175f, 5f),
            Placement(0.08f, 0.6f, 0.28f, -175f, 5f),
            Placement(0.23f, 0.7f, 0.22f, 17f, -8f),
            Placement(-0.25f, 0.34f, 0.29f, -170f, 0f),
            Placement(-0.23f, 0.7f, 0.24f, 170f, 187f),
            Placement(-0.24f, 0.18f, 0.24f, -170f, -16f),
            Placement(0.24f, 0.16f, 0.3f, 165f, 0f),
            Placement(0.22f, 0.45f, 0.3f, -10f, -8f),
            Placement(0.23f, 0.72f, 0.19f, 170f, -170f),
            Placement(-0.04f, 0.77f, 0.26f, 0f, -14f)
        )
        private val blocks = listOf(
            Placement(0.02f, 0.2f, 0.33f, -8f, 0f),
            Placement(-0.23f, 0.53f, 0.26f, -4f, -4f),
            Placement(0.02f, 0.4f, 0.28f, 175f, 5f),
            Placement(0.08f, 0.6f, 0.28f, -175f, 5f),
            Placement(0.23f, 0.7f, 0.22f, 17f, -8f),
            Placement(-0.25f, 0.34f, 0.29f, -170f, 0f),
            Placement(-0.23f, 0.7f, 0.24f, 170f, 187f),
            Placement(-0.28f, 0.2f, 0.33f, -150f, 10f),
            Placement(0.24f, 0.22f, 0.35f, 165f, 0f),
            Placement(0.25f, 0.45f, 0.33f, -10f, -8f),
            Placement(0.23f, 0.79f, 0.23f, 170f, -170f),
            Placement(-0.25f, 0.79f, 0.18f, -30f, 10f),
            Placement(-0.04f, 0.79f, 0.22f, 45f, 18f)
        )

        val fallback = AABB(-.25, -.25, -.25, .25, .25, .25)
        fun usable(box: AABB): AABB = if (box.size.isFinite() && box.size > .001) box else fallback
    }
}
