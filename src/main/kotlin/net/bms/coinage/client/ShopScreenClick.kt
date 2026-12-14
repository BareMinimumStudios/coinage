package net.bms.coinage.client

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps
import net.bms.coinage.SHOP_ACTION_BUTTON
import net.minecraft.client.Minecraft
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket
import net.minecraft.world.inventory.ClickType
import net.minecraft.world.item.ItemStack

internal object ShopScreenClick {
    fun send(menu: ShopClientMenu, index: Int, button: Int = 0) {
        val client = Minecraft.getInstance()
        if (client.player?.containerMenu !== menu || !menu.carried.isEmpty) return
        client.connection?.send(ServerboundContainerClickPacket(
            menu.containerId, menu.stateId, index, SHOP_ACTION_BUTTON + button, ClickType.PICKUP, ItemStack.EMPTY, Int2ObjectMaps.emptyMap()
        ))
    }
}
