package net.bms.coinage.client

import net.bms.coinage.CoinageItems
import net.bms.coinage.CurrencyValues
import net.bms.coinage.ShopEditPayloads
import net.bms.coinage.client.ShopTheme.bevel
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand

internal class SignContractScreen(private val hand: InteractionHand, private val count: Int) :
    MarketCanvas(null, "contract") {
    private val left get() = (width - 192) / 2
    private val canOrder = ShopEditPayloads.commissionsAvailable() &&
        CurrencyValues.configuration?.let { it.commissions.enabled && it.playerPayments } == true
    private val top get() = (height - if (canOrder) 190 else 164) / 2
    private val player get() = Minecraft.getInstance().player
    private fun label(key: String) = Component.translatable("gui.coinage.$key", count)

    override fun init() {
        if (canOrder) addRenderableWidget(ShopTheme.Control(font, left + 17, top + 170, 158, 18,
            label("order.new"), true, { ShopTheme.Finish.WALNUT }) { ShopClient.draft(hand, count) })
        fun button(x: Int, text: Component, primary: Boolean, action: () -> Unit) =
            addRenderableWidget(ShopTheme.Control(font, left + x, top + 131, 76, 16, text,
                primary, { ShopTheme.Finish.WALNUT }, action))
        button(17, Component.translatable("gui.cancel"), false) { onClose() }
        button(99, label(if (count > 1) "sign_all" else "desk_sign"), true) {
            Minecraft.getInstance().connection?.sendCommand("coinage contract sign ${hand == InteractionHand.OFF_HAND} $count")
            onClose()
        }
    }

    override fun tick() {
        val held = player?.getItemInHand(hand)
        if (held?.item !== CoinageItems.contract || held.count != count || player?.isAlive != true) onClose()
    }

    override fun drawPanel(graphics: DeskCanvas) {
        val x = left
        val y = top
        val ink = 0xFF442619.toInt()
        val paper = 0xFFEBD5A4.toInt()
        val light = 0xFFFFEDC6.toInt()
        bevel(graphics, x + 6, y + 5, x + 186, y + 159, paper, light, ShopTheme.WOOD_DARK)
        for (edge in intArrayOf(0, 154)) {
            bevel(graphics, x, y + edge, x + 192, y + edge + 10, 0xFFB58251.toInt(), light, ShopTheme.WOOD_DARK)
            bevel(graphics, x + 5, y + edge + 1, x + 187, y + edge + 8, 0xFFDEB477.toInt(), light, ShopTheme.BRASS)
        }
        graphics.write(font, ShopTheme.fit(font, title.string, 134), x + 17, y + 20, ink)
        graphics.waxSeal(x + 166, y + 23)
        graphics.fill(x + 17, y + 34, x + 175, y + 35, ShopTheme.BRASS)
        val name = player?.name?.string.orEmpty()
        graphics.face(name, x + 17, y + 42, 20)
        graphics.write(font, ShopTheme.fit(font, name, 132), x + 43, y + 42, ink)
        val action = label(if (count > 1) "sign_stack" else "sign_single")
        graphics.write(font, ShopTheme.fit(font, action.string, 132), x + 43, y + 54, 0xFF773221.toInt())
        var lineY = y + 72
        for (key in listOf("sign_intro", "sign_role")) {
            for (line in font.split(label(key), 158)) {
                if (lineY > y + 119) break
                graphics.write(font, line, x + 17, lineY, ink)
                lineY += 10
            }
            lineY += 3
        }
    }
}
