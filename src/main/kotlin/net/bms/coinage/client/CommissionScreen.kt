package net.bms.coinage.client

import net.bms.coinage.ClientPurseState
import net.bms.coinage.CoinAmount
import net.bms.coinage.Commission
import net.bms.coinage.CommissionAction
import net.bms.coinage.CommissionPage
import net.bms.coinage.CommissionRequest
import net.bms.coinage.CommissionState
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.CurrencyValues
import net.bms.coinage.ShopEditPayloads
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.EditBox
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.ItemStack

internal class CommissionScreen(
    private val hand: InteractionHand? = null,
    private val blanks: Int = 0,
    private var page: CommissionPage? = null
) : MarketCanvas(null, "order.title") {
    private data class Entry(val stack: ItemStack, val slot: Int = -1) {
        val name = stack.hoverName.string
        val key = BuiltInRegistries.ITEM.getKey(stack.item).toString()
    }

    private val finish = ShopTheme.Finish.WALNUT
    private val left get() = (width - 248) / 2
    private val top get() = (height - 206) / 2
    private val player get() = Minecraft.getInstance().player
    private val rules get() = CurrencyValues.configuration?.commissions
    private val catalogue by lazy {
        BuiltInRegistries.ITEM.mapNotNull { it.defaultInstance.takeUnless(ItemStack::isEmpty)?.let(::Entry) }
            .sortedBy { it.name.lowercase() }
    }
    private var samples = false
    private var query = ""
    private var index = 0
    private var matches = emptyList<Entry>()
    private val rows = mutableListOf<ShopTheme.Control>()
    private lateinit var previous: ShopTheme.Control
    private lateinit var next: ShopTheme.Control
    private var selected: Entry? = null
    private var quantity = "1"
    private var hours = minOf(48, rules?.hours?.get() ?: 168).toString()
    private var price = ""
    private var notice = ""
    private var pending = 0L
    private var confirm = false

    private fun label(key: String, vararg args: Any) = Component.translatable("gui.coinage.order.$key", *args)
    private fun button(text: Component, x: Int, y: Int, w: Int, primary: Boolean = false, h: Int = 17, action: () -> Unit) =
        addRenderableWidget(ShopTheme.Control(font, left + x, top + y, w, h, text, primary, { finish }) {
            if (pending == 0L) action()
        })

    private fun field(key: String, x: Int, y: Int, w: Int, initial: String, change: (String) -> Unit) =
        addRenderableWidget(EditBox(font, left + x, top + y, w, 17, label(key))).apply {
            setMaxLength(64)
            value = initial
            setResponder {
                notice = ""
                change(it)
            }
        }

    private fun send(request: CommissionRequest) {
        pending = System.nanoTime()
        notice = ""
        ShopEditPayloads.sendCommission(request)
    }

    override fun tick() {
        if (player?.isAlive != true) onClose()
        if (pending != 0L && System.nanoTime() - pending > 5_000_000_000L) {
            pending = 0
            notice = "timeout"
        }
    }

    fun receive(reply: CommissionPage) {
        pending = 0
        notice = reply.notice
        if (reply.order == null && notice.isNotEmpty()) return
        page = reply
        confirm = false
        rebuildWidgets()
    }

    override fun init() {
        rows.clear()
        val current = page
        val entry = selected
        when {
            current != null -> detail(current)
            entry != null -> terms(entry)
            else -> choose()
        }
    }

    private fun choose() {
        val entries = if (!samples) catalogue else (0 until 36).mapNotNull { slot ->
            player?.inventory?.getItem(slot)?.takeUnless(ItemStack::isEmpty)?.let { Entry(it.copyWithCount(1), slot) }
        }
        fun filter() {
            matches = entries.filter { it.name.contains(query, true) || it.key.contains(query, true) }
            index = index.coerceIn(0, maxOf(0, matches.lastIndex / 5))
            previous.active = index > 0
            next.active = index * 5 + 5 < matches.size
            rows.forEachIndexed { i, row ->
                val entry = matches.getOrNull(index * 5 + i)
                row.visible = entry != null
                if (entry != null) {
                    row.message = entry.stack.hoverName
                    row.icon = entry.stack
                    row.showIconName = true
                }
            }
        }
        val search = field("search", 12, 26, 134, query) { query = it; index = 0; filter() }
        search.setHint(label("search"))
        button(label(if (samples) "catalogue" else "sample"), 151, 26, 85) {
            samples = !samples
            query = ""
            index = 0
            rebuildWidgets()
        }
        repeat(5) { row ->
            rows += button(Component.empty(), 12, 50 + row * 24, 224, h = 21) {
                selected = matches.getOrNull(index * 5 + row)
                rebuildWidgets()
            }
        }
        previous = button(Component.literal("<"), 12, 178, 20) { index--; filter() }
        next = button(Component.literal(">"), 100, 178, 20) { index++; filter() }
        button(Component.translatable("gui.cancel"), 162, 178, 74) { onClose() }
        filter()
        setInitialFocus(search)
    }

    private fun terms(entry: Entry) {
        field("quantity", 12, 73, 77, quantity) { quantity = it }
        field("hours", 99, 73, 137, hours) { hours = it }
        field("price", 12, 110, 224, price) { price = it }.setHint(label("example"))
        button(Component.translatable("gui.back"), 12, 178, 68) {
            selected = null
            notice = ""
            rebuildWidgets()
        }
        button(label("sign"), 86, 178, 150, true) {
            val amount = CoinAmount.parse(price, 1)
            val count = quantity.toIntOrNull()
            val duration = hours.toIntOrNull()
            when {
                count == null || count !in 1..(rules?.quantity?.get() ?: 4096) -> notice = "bad_count"
                duration == null || duration !in 1..(rules?.hours?.get() ?: 168) -> notice = "bad_hours"
                amount == null -> notice = "bad_price"
                else -> send(CommissionRequest(CommissionAction.FUND, progress = blanks,
                    itemId = BuiltInRegistries.ITEM.getId(entry.stack.item), slot = entry.slot,
                    quantity = count, price = amount, hours = duration, offhand = hand == InteractionHand.OFF_HAND))
            }
        }
    }

    private fun detail(view: CommissionPage) {
        val order = view.order
        fun browse(i: Int) = send(CommissionRequest(CommissionAction.HISTORY, progress = i))
        if (view.pages > 1) {
            button(Component.literal("<"), 12, 178, 20) { browse(view.page - 1) }.active = view.page > 0
            button(Component.literal(">"), 100, 178, 20) { browse(view.page + 1) }.active = view.page + 1 < view.pages
        }
        button(Component.translatable("gui.done"), if (view.pages > 1) 162 else 87, 178, 74) { onClose() }
        if (order == null) return
        val me = player?.uuid
        val buyer = me == order.buyer
        fun action(key: String, type: CommissionAction, primary: Boolean = true) {
            button(label(key), if (primary) 126 else 12, 148, 110, primary) {
                send(CommissionRequest(type, order.id, order.revision))
            }
        }
        when {
            confirm -> {
                button(Component.translatable("gui.back"), 12, 148, 110) { confirm = false; rebuildWidgets() }
                action("confirm", if (order.state == CommissionState.OPEN && !buyer)
                    CommissionAction.DECLINE else CommissionAction.CANCEL)
            }
            order.active -> {
                val open = order.state == CommissionState.OPEN
                if (order.cancellation != me.toString()) {
                    val key = when {
                        open && !buyer -> "decline"
                        open -> "cancel"
                        order.cancellation.isNotEmpty() -> "agree"
                        else -> "ask"
                    }
                    button(label(key), 12, 148, 110) { confirm = true; rebuildWidgets() }
                }
                when {
                    buyer -> button(label("refresh"), 126, 148, 110) { browse(view.page) }
                    open -> action("accept", CommissionAction.ACCEPT)
                    else -> action("deliver", CommissionAction.DELIVER)
                }
            }
            order.refundable && buyer -> action("refund", CommissionAction.REFUND)
            me != null && order.canCollect(me) -> action(if (buyer) "collect" else "return", CommissionAction.COLLECT)
        }
    }

    override fun hoveredItem(x: Int, y: Int): ItemStack? {
        rows.firstOrNull { it.visible && it.isMouseOver(x.toDouble(), y.toDouble()) }?.let { return it.icon }
        if (x - left !in 12..235 || y - top !in 25..52) return null
        return page?.order?.item ?: selected?.stack
    }

    override fun drawPanel(graphics: DeskCanvas) {
        graphics.fill(0, 0, width, height, 0x99000000.toInt())
        ShopTheme.frame(graphics, left, top, 248, 206, finish)
        ShopTheme.shopRails(graphics, left, top, 248, 206, finish)
        fun text(value: String, x: Int, y: Int, color: Int = ShopTheme.INK, room: Int = 236 - x) =
            graphics.write(font, ShopTheme.fit(font, value, room), left + x, top + y, color)
        fun right(value: String, y: Int, color: Int = ShopTheme.GOLD) =
            text(value, 236 - font.width(value), y, color)
        fun coins(amount: Long, y: Int, key: String) {
            val value = CurrencyTooltip.inline(amount, ClientPurseState.rates, ChatFormatting.YELLOW)
            val space = 218 - font.width(value)
            if (space > 0) text(label(key).string, 12, y, ShopTheme.GOLD, space)
            graphics.write(font, value.visualOrderText, left + 236 - font.width(value), top + y, ShopTheme.INK)
        }
        fun number(i: Int, count: Int) {
            val value = "${i + 1} / $count"
            text(value, 66 - font.width(value) / 2, 183, ShopTheme.MUTED)
        }
        val view = page
        val order = view?.order
        val stack = order?.item ?: selected?.stack
        val header = when {
            order != null -> order.state.name.lowercase()
            view != null -> "history"
            stack != null -> "terms"
            samples -> "inventory"
            else -> "catalogue"
        }
        val tag = label(header).string
        text(title.string, 12, 6, ShopTheme.GOLD, 214 - font.width(tag))
        right(tag, 6, if (order?.paid == true) ShopTheme.SUCCESS else ShopTheme.MUTED)
        if (stack == null) {
            if (view == null) number(index, maxOf(1, (matches.size + 4) / 5))
            if (view != null || matches.isEmpty()) text(label(if (view == null) "none" else "empty").string, 13, 82)
            return
        }
        ShopTheme.bevel(graphics, left + 12, top + 25, left + 236, top + 52, ShopTheme.SLOT,
            ShopTheme.SLOT_SHADE, ShopTheme.WOOD_LIGHT)
        graphics.model(stack, left + 26, top + 38)
        text(stack.hoverName.string, 41, 29, room = 189)
        text(label("exact").string, 41, 40, ShopTheme.MUTED)
        if (order == null) {
            text(label("quantity").string, 12, 61)
            text(label("hours").string, 99, 61)
            text(label("price").string, 12, 98)
            val amount = CoinAmount.parse(price, 1)
            if (amount == null) text(label("hold").string, 12, 136, ShopTheme.GOLD)
            else coins(amount, 136, "hold")
            text(label("reserve").string, 12, 155, ShopTheme.MUTED)
        } else {
            text(label("customer").string, 12, 61, ShopTheme.MUTED)
            right(order.customer, 61, ShopTheme.INK)
            text(label("supplier").string, 12, 75, ShopTheme.MUTED)
            right(order.supplier.ifEmpty { label("unsigned").string }, 75, ShopTheme.INK)
            val payment = when {
                order.paid -> "paid"
                order.refunded -> "refunded"
                else -> "hold"
            }
            coins(order.price, 89, payment)
            val done = if (order.active) order.delivered else order.collected
            val total = if (order.active) order.quantity else order.delivered
            text(label(if (order.active) "delivered" else "collected", done, total).string, 12, 104)
            if (order.active) {
                val minutes = ((order.deadline - System.currentTimeMillis() + 59999) / 60000).coerceAtLeast(0)
                right(label("left", minutes / 60, minutes % 60).string, 104, ShopTheme.MUTED)
            }
            graphics.fill(left + 12, top + 116, left + 236, top + 120, ShopTheme.SLOT)
            if (total > 0) graphics.fill(left + 12, top + 116, left + 12 + 224 * done / total, top + 120, ShopTheme.GOLD_EDGE)
            text(hint(order), 12, 130, if (confirm) ShopTheme.ERROR else ShopTheme.MUTED)
            if (view.pages > 1) number(view.page, view.pages)
        }
        if (notice.isNotEmpty()) {
            val limit = if (notice == "bad_count") rules?.quantity?.get() else rules?.hours?.get()
            text(label(notice, limit ?: 0).string, 12, 167, ShopTheme.ERROR)
        }
    }

    private fun hint(order: Commission): String {
        val buyer = player?.uuid == order.buyer
        return label(when {
            confirm -> "sure"
            order.refundable -> "capacity"
            order.refunded -> "returned"
            order.paid && order.remaining == 0 -> "complete"
            order.paid -> if (buyer) "ready" else "earned"
            order.cancellation.isNotEmpty() -> "requested"
            order.state == CommissionState.OPEN -> if (buyer) "handoff" else "invited"
            buyer -> "waiting"
            else -> "take"
        }).string
    }
}
