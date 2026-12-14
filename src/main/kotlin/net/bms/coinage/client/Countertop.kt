package net.bms.coinage.client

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
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.state.properties.BlockStateProperties

internal class Countertop(private var presentation: ShopPresentation = ShopPresentation()) {
    private val mode get() = presentation.mode
    var count = 0
    var facing = 0f
    var rotation = 0f
    var lift = 0.0

    val mat get() = presentation.design == ShopDesign.BLANKET
    val crate get() = presentation.design == ShopDesign.CRATE
    val case get() = presentation.design == ShopDesign.CASE
    var quantity: Component? = null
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
        sign = null
        quantity = null
        if (count == 0) return
        if (nearby && (case || crate)) {
            val offer = shop.displayOffer(0)
            val key = Label(if (crate) 0 else offer.stack.count, offer.price, ClientPurseState.rates)
            if (crate) quantity = amounts.getOrPut(offer.stack.count) { Component.literal(offer.stack.count.toString()) }
            sign = labels.getOrPut(key) {
                if (labels.size >= 128) labels.clear()
                val price = CurrencyTooltip.inline(offer.price, ClientPurseState.rates, ChatFormatting.WHITE)
                if (key.quantity <= 1) price
                else Component.literal("×" + offer.stack.count + "  ").append(price)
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
        lift = if (mode == DisplayMode.FLOAT) .065 + .045 * sin(time * Math.PI / 36) else 0.0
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
        ShopDesign.BLANKET -> 0.0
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
        mat -> -90f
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

    // Spud’s Shops crate placements, split into columns for multiple offers.
    data class Placement(val x: Float, val y: Float, val z: Float, val pitch: Float, val yaw: Float)
    private var nearby = false
    fun placements(index: Int, tilt: Float): List<Placement> = when {
        !crate || !nearby || tilt != -90f || mode != DisplayMode.STILL || presentation.turns != 0 -> emptyList()
        else -> piles[count - 1][presentation.place(index, count)]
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
            ShopDesign.BLANKET -> if (count == 1) .78 else width
            ShopDesign.CRATE -> when {
                count == 1 || placements(index, tilt).isNotEmpty() -> .44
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
            ShopDesign.HOOK -> .37 - scale * height / 2 + lift.coerceAtMost(.04)
            ShopDesign.BLANKET -> .001 + .04 * scale * height / 2
            ShopDesign.CRATE -> scale * height / 2 + lift
            ShopDesign.CASE -> .001 + scale * height / 2 + lift
            else -> surface(index) / 16.0 + .012 + scale * height / 2 + lift.coerceAtMost(clearance - scale * height)
        }
        return scale.toFloat()
    }

    fun height(index: Int) = offsets[index]

    private data class Label(val quantity: Int, val price: Long, val rates: ExchangeRates)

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
        private val piles = listOf(
            listOf(goods),
            listOf(goods.filter { it.x < 0 }, goods.filter { it.x >= 0 }),
            listOf(goods.filter { abs(it.x) < .15f }, goods.filter { it.x < -.15f }, goods.filter { it.x > .15f })
        )

        val fallback = AABB(-.25, -.25, -.25, .25, .25, .25)
        fun usable(box: AABB): AABB = if (box.size.isFinite() && box.size > .001) box else fallback
    }
}
