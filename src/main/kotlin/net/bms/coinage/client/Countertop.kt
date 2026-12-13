package net.bms.coinage.client

import net.bms.coinage.DisplayMode
import net.bms.coinage.ShopEntity
import net.minecraft.core.Direction
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import kotlin.math.sin

internal class Countertop {
    var count = 0
    var facing = 0f
    var rotation = 0f
    var lift = 0.0

    fun update(shop: ShopEntity, partialTick: Float) {
        count = shop.displayCount
        facing = when (shop.blockState.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction.NORTH -> 180f
            Direction.EAST -> 90f
            Direction.WEST -> -90f
            else -> 0f
        }
        val time = ((shop.level?.gameTime ?: 0L) % 144L) + partialTick
        val mode = shop.presentation.mode
        rotation = if (mode == DisplayMode.TURN) time * 2.5f else 0f
        lift = if (mode == DisplayMode.FLOAT) .065 + .045 * sin(time * Math.PI / 36) else 0.0
    }

    fun offset(index: Int) = when (count) {
        3 -> when (index) { 1 -> -.31; 2 -> .31; else -> 0.0 }
        2 -> if (index == 0) -.21 else .21
        else -> 0.0
    }

    fun scale(block: Boolean) = when (count) {
        3 -> if (block) .75f else .56f
        2 -> if (block) .9f else .74f
        else -> if (block) .95f else .85f
    }
}
