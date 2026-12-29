package net.bms.coinage

import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level

class ContractItem(properties: Properties) : Item(Contracts.properties(properties)) {
    // Smoker checks the glint override component to award Perfectly Smoked.
    override fun isFoil(stack: ItemStack) = super.isFoil(stack) || ShopEditorData.signature(stack).isNotEmpty() ||
        ShopEditorData.commission(stack).isNotEmpty()

    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
        if (player is ServerPlayer && !Contracts.review(player, hand)) return InteractionResultHolder.fail(player.getItemInHand(hand))
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide)
    }
}
