package net.bms.coinage.client

import net.bms.coinage.Contracts
import net.bms.coinage.ShopAdministration
import net.bms.coinage.ShopEditPayloads
import net.bms.coinage.ShopEditorData
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.world.InteractionHand

internal object ShopClient {
    var send: (ShopEditPayloads.Edit) -> Unit = {}
    var available: () -> Boolean = { false }
    private var requestId = 0

    var reserveSearchBar = false
        private set

    fun draft(hand: InteractionHand, count: Int) {
        Minecraft.getInstance().gui.setScreen(CommissionScreen(hand, count))
    }

    fun initialize(emiLoaded: Boolean) {
        ShopEditPayloads.receiveCommission = { reply ->
            val screen = Minecraft.getInstance().gui.screen()
            if (screen is CommissionScreen) screen.receive(reply)
            else if (screen == null && reply.nickname == null) Minecraft.getInstance().gui.setScreen(CommissionScreen(page = reply))
        }
        reserveSearchBar = emiLoaded
        ShopEditPayloads.receive = receiveTools@{ reply ->
            val screen = Minecraft.getInstance().gui.screen()
            if (reply.code == Contracts.REVIEW) {
                val count = reply.values.singleOrNull()?.toInt() ?: return@receiveTools
                val hand = InteractionHand.values().firstOrNull { it.name == reply.text } ?: return@receiveTools
                if (screen == null && count in 1..16) Minecraft.getInstance().gui.setScreen(SignContractScreen(hand, count))
                return@receiveTools
            }
            if (screen is ShopToolsScreen) {
                screen.receive(reply)
                return@receiveTools
            }
            when (reply.code) {
                ShopAdministration.OPEN_MARKET -> Minecraft.getInstance().gui.setScreen(MarketManagerScreen(screen as? CoinageShopScreen))
                ShopAdministration.HISTORY -> (screen as? MarketManagerScreen)?.history(reply.text, reply.values)
                ShopAdministration.SAVED, ShopAdministration.INVALID ->
                    (screen as? MarketManagerScreen)?.result(reply.code == ShopAdministration.SAVED)
                else -> (screen as? ShopEditScreen)?.receive(reply)
            }
        }
    }

    fun nextRequest(): Int = ++requestId

    fun tick() {
        val client = Minecraft.getInstance()
        val screen = client.gui.screen() as? ContainerScreen ?: return
        if (screen.menu.slots.size != 90) return
        val player = client.player ?: return
        if (player.containerMenu !== screen.menu || !ShopEditorData.isShop(screen.menu.slots[53].item)) return
        val menu = ShopClientMenu(screen.menu)
        player.containerMenu = menu
        client.gui.setScreen(CoinageShopScreen(menu, player.inventory, screen.title))
    }
}
