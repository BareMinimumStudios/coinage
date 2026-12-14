package net.bms.coinage

import com.mojang.serialization.MapCodec
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.Containers
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.material.Fluid
import net.minecraft.world.level.material.FluidState
import net.minecraft.world.level.block.BaseEntityBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.LiquidBlockContainer
import net.minecraft.world.level.block.Mirror
import net.minecraft.world.level.block.RenderShape
import net.minecraft.world.level.block.Rotation
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.IntegerProperty
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape

class ShopBlock(val pawn: Boolean, val unlimited: Boolean) :
    BaseEntityBlock(BlockBehaviour.Properties.of().strength(3f, 6f).noOcclusion()), LiquidBlockContainer {
    // Thin designs do not block motion. Explicitly reject flowing fluids before they can drop the shop.
    override fun canPlaceLiquid(player: Player?, level: BlockGetter, pos: BlockPos, state: BlockState, fluid: Fluid) = false

    override fun placeLiquid(level: LevelAccessor, pos: BlockPos, state: BlockState, fluid: FluidState) = false

    init {
        registerDefaultState(stateDefinition.any().setValue(STYLE, 0).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH))
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, STYLE)
    }

    override fun getStateForPlacement(context: BlockPlaceContext): BlockState =
        defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.horizontalDirection.opposite)

    override fun rotate(state: BlockState, rotation: Rotation): BlockState =
        state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)))

    override fun mirror(state: BlockState, mirror: Mirror): BlockState =
        state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)))

    override fun getShape(
        state: BlockState, level: BlockGetter, pos: BlockPos,
        context: CollisionContext
    ): VoxelShape {
        val style = if (pawn) 0 else state.getValue(STYLE)
        val facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING)
        if (ShopDesign.of(style) == ShopDesign.SHELF) return shelves.getValue(facing)
        if (ShopDesign.of(style) == ShopDesign.HOOK && facing.axis == Direction.Axis.X) return sideHook
        return shapes[style]
    }

    override fun codec(): MapCodec<ShopBlock> = simpleCodec { ShopBlock(pawn, unlimited) }
    override fun getRenderShape(state: BlockState) = RenderShape.MODEL
    override fun newBlockEntity(pos: BlockPos, state: BlockState) = ShopEntity(pos, state)

    override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
        if (placer is Player) (level.getBlockEntity(pos) as? ShopEntity)?.claim(placer)
    }

    override fun useWithoutItem(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        player: Player,
        hit: BlockHitResult
    ): InteractionResult {
        if (!level.isClientSide) {
            val shop = level.getBlockEntity(pos) as? ShopEntity ?: return InteractionResult.PASS
            shop.claim(player)
            if (!shop.applications.write(player, shop)) player.openMenu(shop)
        }
        return InteractionResult.sidedSuccess(level.isClientSide)
    }

    override fun onRemove(state: BlockState, level: Level, pos: BlockPos, replacement: BlockState, moving: Boolean) {
        if (state.block != replacement.block) {
            (level.getBlockEntity(pos) as? ShopEntity)?.let { shop ->
                Containers.dropContents(level, pos, shop.stock)
                Containers.dropContents(level, pos, shop.register)
                if (!level.isClientSide && shop.storedCoins > 0) Containers.dropItemStack(
                    level,
                    pos.x + .5,
                    pos.y + .5,
                    pos.z + .5,
                    MoneyBagItem.create(shop.storedCoins)
                )
            }
        }
        super.onRemove(state, level, pos, replacement, moving)
    }
    companion object {
        internal val STYLE = IntegerProperty.create("style", 0, ShopDesign.LAST)
        private val shelves = mapOf(
            Direction.NORTH to Block.box(0.5, 0.0, 9.0, 15.5, 14.0, 16.0),
            Direction.SOUTH to Block.box(0.5, 0.0, 0.0, 15.5, 14.0, 7.0),
            Direction.WEST to Block.box(9.0, 0.0, 0.5, 16.0, 14.0, 15.5),
            Direction.EAST to Block.box(0.0, 0.0, 0.5, 7.0, 14.0, 15.5)
        )
        private val sideHook = Block.box(5.0, 0.0, 3.0, 11.0, 16.0, 13.0)
        private val shapes = Array(ShopDesign.LAST + 1) { id ->
            when (val design = ShopDesign.of(id)) {
                ShopDesign.HOOK -> Block.box(3.0, 0.0, 5.0, 13.0, 16.0, 11.0)
                ShopDesign.CASE -> Block.box(0.0, 0.0, 0.0, 16.0, 18.0, 16.0)
                ShopDesign.BLANKET -> Block.box(1.0, 0.0, 1.0, 15.0, .125, 15.0)
                ShopDesign.CRATE -> Block.box(1.0, 0.0, 1.0, 15.0, 12.0, 15.0)
                ShopDesign.PEDESTAL -> Block.box(1.0, 0.0, 1.0, 15.0, 12.0, 15.0)
                else -> Block.box(0.0, 0.0, 0.0, 16.0, design.surface.toDouble(), 16.0)
            }
        }
    }
}
