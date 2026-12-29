package net.bms.coinage.client

import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.CurrencyValues
import net.bms.coinage.ShopEditPayloads
import net.bms.coinage.ShopEditorData
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.components.EditBox
import net.minecraft.network.chat.Component
import java.math.BigInteger

internal class ShopToolsScreen(private val shop: CoinageShopScreen, private val pawn: Boolean) :
    MarketCanvas(shop, "shop_tools") {
    private val finish = ShopTheme.Finish.WALNUT
    private val left get() = (width - 240) / 2
    private val top get() = (height - 202) / 2
    private var draft = ""
    private lateinit var nameBox: EditBox
    private var pending = 0
    private var sent = 0L
    private var message = "offer_copy_hint"
    private var loaded = false
    private var totals = emptyList<Long>()
    private var gross = BigInteger.ZERO
    private var wages = BigInteger.ZERO
    private fun label(key: String, vararg args: Any) = Component.translatable("gui.coinage.$key", *args)

    override fun init() {
        fun button(key: String, x: Int, y: Int, w: Int, h: Int = 16, action: () -> Unit) =
            addRenderableWidget(ShopTheme.Control(font, left + x, top + y, w, h, label(key), false, { finish }, action))
        nameBox = addRenderableWidget(EditBox(font, left + 12, top + 26, 154, 16, label("shop_name"))).apply {
            setMaxLength(32)
            setHint(label("shop_name"))
            value = draft
            setResponder { draft = it }
        }
        button("name_save", 170, 26, 58) { request("name:$draft") }
        for (i in 0..2) {
            val stack = shop.menu.slots[i].item
            val number = ShopEditorData.offerNumber(stack)
            if (number <= 0) continue
            button("copy_offer", 12 + i * 24, 62, 20, 20) { request("copy", number - 1) }.apply {
                icon = stack
                setTooltip(ShopTips.hint(stack.hoverName, label("copy_offer")))
            }
        }
        button("paste_offer", 137, 64, 91) { request("paste") }
        button("tools_done", 158, 175, 70) { onClose() }
        if (!loaded && pending == 0) request("summary")
    }

    private fun request(action: String, slot: Int = -1) {
        if (pending != 0) return
        pending = ShopClient.nextRequest()
        sent = System.nanoTime()
        ShopClient.send(ShopEditPayloads.Edit(shop.menu.containerId, pending, 0, action, false, productSlot = slot))
    }

    override fun tick() {
        if (pending != 0 && System.nanoTime() - sent > 5_000_000_000L) {
            pending = 0
            message = "tools_error"
        }
    }

    fun receive(reply: ShopEditPayloads.Result) {
        if (reply.containerId != shop.menu.containerId || reply.requestId != pending) return
        pending = 0
        message = when (reply.code) {
            0 -> "offer_copy_hint"
            5 -> "tools_wait"
            6 -> "tools_single"
            10 -> "name_saved"
            11 -> "offer_copied"
            12 -> "clipboard_empty"
            13 -> "offer_pasted"
            else -> "tools_error"
        }
        if (reply.values.size < 2) return
        if (!loaded || reply.code == 10) nameBox.value = reply.text
        loaded = true
        totals = reply.values
        val payments = totals.drop(2).chunked(2)
        gross = payments.sumOf { it.first().toBigInteger() }
        wages = payments.sumOf { it.last().toBigInteger() }
        if (reply.code == 13) rebuildWidgets()
    }

    override fun drawPanel(graphics: DeskCanvas) {
        ShopTheme.frame(graphics, left, top, 240, 202, finish)
        ShopTheme.shopRails(graphics, left, top, 240, 202, finish)
        fun text(line: Component, x: Int, y: Int, color: Int = ShopTheme.INK, room: Int = 216) =
            graphics.write(font, ShopTheme.fit(font, line.string, room), left + x, top + y, color)
        text(title, 12, 6, ShopTheme.GOLD)
        text(label("copy_offer"), 12, 49)
        val feedback = when (message) {
            "name_saved", "offer_copied", "offer_pasted" -> ShopTheme.SUCCESS
            "tools_error", "tools_single", "clipboard_empty" -> ShopTheme.ERROR
            else -> ShopTheme.MUTED
        }
        text(label(message), 12, 87, feedback)
        if (totals.size < 2) return
        text(label("recent_count", totals[0]), 12, 105, ShopTheme.GOLD)
        fun row(key: String, amount: BigInteger, y: Int) {
            val total = y == 150
            text(label(key), 12, y, if (total) ShopTheme.GOLD else ShopTheme.MUTED, 86)
            val coins = if (amount.abs().bitLength() > 63) Component.literal(amount.toString())
                else Component.literal(if (amount.signum() < 0) "− " else "").append(
                    CurrencyTooltip.inline(amount.abs().toLong(), CurrencyValues.current(), when {
                        total -> ChatFormatting.GOLD
                        pawn || key == "wages_paid" -> ChatFormatting.RED
                        else -> ChatFormatting.GREEN
                    }))
            val shown = if (font.width(coins) > 126 || amount.signum() == 0) Component.literal(amount.toString()) else coins
            graphics.write(font, shown.visualOrderText, left + 228 - font.width(shown), top + y, ShopTheme.INK)
        }
        row(if (pawn) "coins_spent" else "coins_received", gross, 120)
        row("wages_paid", wages, 135)
        graphics.fill(left + 12, top + 146, left + 228, top + 147, ShopTheme.BORDER)
        row(if (pawn) "total_spent" else "net_sales", if (pawn) gross + wages else gross - wages, 150)
        text(label("barter_count", totals[1]), 12, 179, ShopTheme.MUTED, 140)
    }
}
