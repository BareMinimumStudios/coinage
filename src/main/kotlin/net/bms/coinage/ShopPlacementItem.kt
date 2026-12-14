package net.bms.coinage

import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomModelData
import net.minecraft.world.item.component.ItemLore
import net.minecraft.world.level.Level

internal class ShopPlacementItem(block: ShopBlock, properties: Properties) : BlockItem(
    block, properties.component(DataComponents.LORE, ItemLore(listOf(Component.translatable("tooltip.coinage.choose_design"))))
) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        if (!player.isShiftKeyDown) return super.use(level, player, hand)
        val stack = player.getItemInHand(hand)
        if (!level.isClientSide) {
            stack.selectShopDesign(stack.shopDesign().next())
            player.displayClientMessage(stack.hoverName, true)
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide)
    }
}

internal fun ItemStack.shopDesign() = ShopDesign.of(get(DataComponents.CUSTOM_MODEL_DATA)?.value() ?: 0)

internal fun ItemStack.selectShopDesign(design: ShopDesign) {
    val base = ItemStack(item)
    if (design == ShopDesign.COUNTER) {
        set(DataComponents.CUSTOM_MODEL_DATA, base.get(DataComponents.CUSTOM_MODEL_DATA))
        set(DataComponents.ITEM_NAME, base.get(DataComponents.ITEM_NAME))
        return
    }
    set(DataComponents.CUSTOM_MODEL_DATA, CustomModelData(design.first))
    val label = Component.translatable("gui.coinage.design_${design.name.lowercase()}")
    set(DataComponents.ITEM_NAME, Component.translatable("item.coinage.shop_design", base.hoverName, label))
}
