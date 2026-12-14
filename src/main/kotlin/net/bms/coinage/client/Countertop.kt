package net.bms.coinage.client

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import net.bms.coinage.ShopDesign
import net.bms.coinage.DisplayMode
import net.bms.coinage.ShopEntity
import net.bms.coinage.ShopPresentation
import net.minecraft.core.Direction
import net.minecraft.core.component.DataComponents
import net.minecraft.world.phys.AABB
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.state.properties.BlockStateProperties

internal class Countertop {
    private var presentation = ShopPresentation()
    private val mode get() = presentation.mode
    var count = 0
    var facing = 0f
    var rotation = 0f
    var lift = 0.0

    fun update(shop: ShopEntity, partialTick: Float, distanceSquared: Double = 0.0) {
        count = when {
            distanceSquared > 48 * 48 -> 0
            distanceSquared > 24 * 24 -> minOf(shop.displayCount, 1)
            else -> shop.displayCount
        }
        presentation = shop.presentation
        if (count == 0) return
        facing = when (shop.blockState.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction.NORTH -> 180f
            Direction.EAST -> 90f
            Direction.WEST -> -90f
            else -> 0f
        }
        val time = ((shop.level?.gameTime ?: 0L) % 144L) + partialTick
        rotation = if (mode == DisplayMode.TURN) time * 2.5f else 0f
        lift = if (mode == DisplayMode.FLOAT) .065 + .045 * sin(time * Math.PI / 36) else 0.0
    }

    fun yaw(index: Int) = rotation +
        if (index == 0 && presentation.featured > 0) presentation.turns * 45f else 0f

    private fun lowerShelf(index: Int) = presentation.design == ShopDesign.SHELF &&
        count > 1 && presentation.place(index, count) != 0

    fun surface(index: Int) = if (lowerShelf(index)) 3 else presentation.design.surface

    fun depth(index: Int) = when (presentation.design) {
        ShopDesign.SHELF -> -.22
        ShopDesign.CRATE -> .06
        ShopDesign.CASE -> .10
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
        mode == DisplayMode.FLOAT || solid || presentation.design == ShopDesign.HOOK -> 0f
        stack.has(DataComponents.POTION_CONTENTS) -> 0f
        stack.has(DataComponents.FOOD) || stack.item == Items.BOOK ||
            stack.item == Items.WRITTEN_BOOK || stack.item == Items.ENCHANTED_BOOK -> -70f
        stack.isDamageableItem -> -38f
        else -> -15f
    }

    private val offsets = DoubleArray(3)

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
            ShopDesign.CASE, ShopDesign.CRATE -> if (count == 3) .21 else .29
            else -> width
        }
        val clearance = when (presentation.design) {
            ShopDesign.HOOK -> .34
            ShopDesign.SHELF -> .30
            ShopDesign.CASE -> .24
            else -> .48
        }
        val scale = minOf(1.0, limit / maxOf(.01, span), clearance / maxOf(.01, height))
        offsets[index] = when (presentation.design) {
            ShopDesign.HOOK -> .37 - scale * height / 2 + lift.coerceAtMost(.04)
            else -> surface(index) / 16.0 + .012 + scale * height / 2 + lift.coerceAtMost(clearance - scale * height)
        }
        return scale.toFloat()
    }

    fun height(index: Int) = offsets[index]

    companion object {
        val fallback = AABB(-.25, -.25, -.25, .25, .25, .25)
        fun usable(box: AABB): AABB = if (box.size.isFinite() && box.size > .001) box else fallback
    }
}
