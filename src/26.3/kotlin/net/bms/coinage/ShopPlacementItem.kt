package net.bms.coinage

import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemLore
import net.minecraft.world.level.Level

internal class ShopPlacementItem(block: ShopBlock, properties: Properties) : BlockItem(
    block, properties.component(DataComponents.LORE, ItemLore(listOf(Component.translatable("tooltip.coinage.choose_design"))))
) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        if (!player.isShiftKeyDown) return super.use(level, player, hand)
        val stack = player.getItemInHand(hand)
        if (!level.isClientSide()) {
            stack.selectShopDesign(stack.shopDesign().next())
            (player as? ServerPlayer)?.sendOverlayMessage(stack.hoverName)
        }
        return InteractionResult.SUCCESS
    }
}

internal fun ItemStack.shopDesign() = ShopDesign.of(get(DataComponents.ITEM_MODEL)?.path?.removePrefix("display_")?.toIntOrNull() ?: 0)

internal fun ItemStack.selectShopDesign(design: ShopDesign) {
    val base = ItemStack(item)
    if (design == ShopDesign.COUNTER) {
        set(DataComponents.ITEM_MODEL, base.get(DataComponents.ITEM_MODEL))
        set(DataComponents.ITEM_NAME, base.get(DataComponents.ITEM_NAME))
        return
    }
    set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(MOD_ID, "display_${design.first}"))
    val label = Component.translatable("gui.coinage.design_${design.name.lowercase()}")
    set(DataComponents.ITEM_NAME, Component.translatable("item.coinage.shop_design", base.hoverName, label))
}
