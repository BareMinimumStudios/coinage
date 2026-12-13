package net.bms.coinage

import net.minecraft.server.level.ServerPlayer

object ShopClickGuard {
    @JvmStatic
    fun reject(player: ServerPlayer, containerId: Int, stateId: Int, slot: Int): Boolean {
        val menu = player.containerMenu as? ShopMenu ?: return false
        val tradeControl = slot in 0..8 || slot in 36..44 || slot == 47 || slot == 51 || slot == 53
        if (containerId != menu.containerId || !tradeControl || stateId == menu.stateId) return false
        menu.rejectStaleClick(player)
        return true
    }
}
