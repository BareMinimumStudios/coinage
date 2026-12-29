package net.bms.coinage

import net.minecraft.server.level.ServerPlayer

object ShopClickGuard {
    // Reserve the upper half of the positive packet byte for explicit shop controls.
    internal fun decode(slot: Int, button: Int, carrying: Boolean): Int? {
        if (slot !in 0..8 && slot !in 36..53) return button
        if (carrying || button !in SHOP_ACTION_BUTTON..127) return null
        return button - SHOP_ACTION_BUTTON
    }

    // Quantity changes only recalculate the preview. A purchase still requires the latest quote.
    internal fun isQuantityPreview(slot: Int, button: Int) = slot in 37..41 && button == SHOP_ACTION_BUTTON

    @JvmStatic
    fun reject(player: ServerPlayer, containerId: Int, stateId: Int, slot: Int, button: Int): Boolean {
        val menu = player.containerMenu as? ShopMenu ?: return false
        val tradeControl = (slot in 0..8 || slot in 36..53) && button in SHOP_ACTION_BUTTON..127
        if (containerId != menu.containerId || !tradeControl || stateId == menu.stateId) return false
        if (isQuantityPreview(slot, button)) return false
        menu.rejectStaleClick(player)
        return true
    }
}

internal const val SHOP_ACTION_BUTTON = 64
