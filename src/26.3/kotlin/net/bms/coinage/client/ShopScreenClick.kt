package net.bms.coinage.client

import it.unimi.dsi.fastutil.ints.Int2ObjectMaps
import net.bms.coinage.SHOP_ACTION_BUTTON
import net.minecraft.client.Minecraft
import net.minecraft.network.HashedStack
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket
import net.minecraft.world.inventory.ContainerInput

internal object ShopScreenClick {
    fun send(menu: ShopClientMenu, index: Int, button: Int = 0) {
        val client = Minecraft.getInstance()
        if (client.player?.containerMenu !== menu || !menu.carried.isEmpty) return
        client.connection?.send(ServerboundContainerClickPacket(
            menu.containerId, menu.stateId, index.toShort(), (SHOP_ACTION_BUTTON + button).toByte(), ContainerInput.PICKUP, Int2ObjectMaps.emptyMap(), HashedStack.EMPTY
        ))
    }
}
