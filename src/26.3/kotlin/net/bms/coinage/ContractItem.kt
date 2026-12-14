package net.bms.coinage

import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.level.Level

class ContractItem(properties: Properties) : Item(Contracts.properties(properties)) {
    override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResult {
        if (player is ServerPlayer && !Contracts.sign(player, hand)) return InteractionResult.FAIL
        return InteractionResult.SUCCESS
    }
}
