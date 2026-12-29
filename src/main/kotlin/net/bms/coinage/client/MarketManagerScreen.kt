package net.bms.coinage.client

import kotlin.math.abs
import net.bms.coinage.CoinAmount
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.CurrencyValues
import net.bms.coinage.ShopEntity
import net.bms.coinage.ShopOffer
import net.minecraft.ChatFormatting
import net.bms.coinage.MarketRule
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.EditBox
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack

internal fun ItemStack.marketRule() = CurrencyValues.configuration?.market
    ?.rule(BuiltInRegistries.ITEM.getKey(item).toString())

internal fun ShopEntity.displayBase(offer: ShopOffer): Long {
    if (!marketApproved || offer.barter || CurrencyValues.configuration?.market?.enabled != true) return offer.price
    return offer.stack.marketRule()?.bundle(offer.stack.count) ?: offer.price
}

internal class MarketManagerScreen(parent: CoinageShopScreen?) : MarketCanvas(parent) {
    private data class Entry(val id: String, val stack: ItemStack, val name: String)
    private val items by lazy {
        BuiltInRegistries.ITEM.mapNotNull { item ->
            val stack = item.defaultInstance
            if (stack.isEmpty) null else Entry(BuiltInRegistries.ITEM.getKey(item).toString(), stack, stack.hoverName.string)
        }.sortedBy { it.name.lowercase() }
    }
    private val market get() = CurrencyValues.configuration?.market
    private val finish = ShopTheme.Finish.WALNUT
    private val left get() = (width - 248) / 2
    private val top get() = (height - 198) / 2
    private var selected: Entry? = null
    private var sales: List<Long>? = null
    private var adding = false
    private var dynamic = true
    private var query = ""
    private var page = 0
    private var results = emptyList<Entry>()
    private var values = arrayOf("", "", "")
    private var confirm = false
    private var pending = false
    private var sent = 0L
    private var error = false
    private val rows = mutableListOf<ShopTheme.Control>()
    private lateinit var previous: ShopTheme.Control
    private lateinit var next: ShopTheme.Control
    private val pages get() = maxOf(1, (results.size + 4) / 5)
    private fun label(key: String) = Component.translatable("gui.coinage.$key")
    private fun button(text: Component, x: Int, y: Int, w: Int, h: Int = 16, primary: Boolean = false, action: () -> Unit) =
        addRenderableWidget(ShopTheme.Control(font, left + x, top + y, w, h, text, primary, { finish }) {
            if (!pending) action()
        })

    private fun field(key: String, x: Int, y: Int, w: Int, initial: String, change: (String) -> Unit) =
        addRenderableWidget(EditBox(font, left + x, top + y, w, 16, label(key))).apply {
            setMaxLength(64)
            value = initial
            setResponder { change(it) }
        }

    override fun init() {
        rows.clear()
        val item = selected
        if (item != null) {
            if (sales != null) {
                button(Component.translatable("gui.back"), 166, 172, 70) {
                    sales = null
                    rebuildWidgets()
                }
                return
            }
            editor(item)
            return
        }
        val search = field("market_search", 12, 25, 142, query) {
            query = it
            page = 0
            filter()
        }
        search.setHint(label("market_search"))
        button(label(if (adding) "market_list" else "market_add"), 159, 25, 77, primary = true) {
            adding = !adding
            query = ""
            page = 0
            rebuildWidgets()
        }
        repeat(5) { i ->
            rows += button(Component.empty(), 12, 47 + i * 24, 140, 20) {
                val entry = results.getOrNull(page * 5 + i) ?: return@button
                val rule = market?.rule(entry.id)
                selected = entry
                dynamic = rule?.fixed != true
                values = arrayOf(rule?.minimum?.toString().orEmpty(), rule?.base?.toString().orEmpty(),
                    rule?.maximum?.toString().orEmpty())
                rebuildWidgets()
            }
        }
        previous = button(Component.literal("<"), 12, 172, 21) { page--; refresh() }
        next = button(Component.literal(">"), 94, 172, 21) { page++; refresh() }
        button(Component.translatable("gui.done"), 161, 172, 75) { onClose() }
        filter()
        setInitialFocus(search)
    }

    private fun filter() {
        val keys = market?.priceLimits.orEmpty().keys
        results = items.filter { (id, _, name) ->
            (adding || id in keys) && (name.contains(query, true) || id.contains(query, true))
        }
        refresh()
    }

    private fun refresh() {
        page = page.coerceIn(0, pages - 1)
        previous.active = page > 0
        next.active = page + 1 < pages
        rows.forEachIndexed { index, row ->
            val entry = results.getOrNull(page * 5 + index)
            row.visible = entry != null
            if (entry != null) {
                row.icon = entry.stack
                row.showIconName = true
                row.message = entry.stack.hoverName
                row.setTooltip(ShopTips.hint(entry.stack.hoverName, Component.literal(entry.id)))
            }
        }
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontal: Double, vertical: Double): Boolean {
        if (selected != null || vertical == 0.0) return false
        page += if (vertical > 0) -1 else 1
        refresh()
        return true
    }

    private fun editor(item: Entry) {
        button(label("price_history"), 161, 24, 75) {
            Minecraft.getInstance().connection?.sendCommand("coinage market history ${item.id}")
        }
        fun mode(active: Boolean) {
            dynamic = active
            confirm = false
            error = false
            rebuildWidgets()
        }
        button(label("market_fixed"), 12, 48, 110, primary = !dynamic) { mode(false) }
        button(label("market_dynamic"), 126, 48, 110, primary = dynamic) { mode(true) }
        for (i in 0..2) {
            if (!dynamic && i != 1) continue
            val box = field(keys[i], 86, 70 + 21 * i, 150, values[i]) {
                values[i] = it
                error = false
                confirm = false
            }
            if (i == 1) setInitialFocus(box)
        }
        button(label("save_offer"), 12, 172, 70, primary = true) {
            val base = CoinAmount.parse(values[1], 1)
            val raw = if (dynamic) values.joinToString("..") { CoinAmount.parse(it, 1)?.toString().orEmpty() }
                else base?.toString().orEmpty()
            if (MarketRule.parse(raw) == null) error = true
            else send("set ${item.id} $raw")
        }
        if (item.id in market?.priceLimits.orEmpty()) {
            button(label(if (confirm) "market_confirm" else "market_remove_rule"), 89, 172, 70) {
                if (confirm) send("remove ${item.id}")
                else {
                    confirm = true
                    rebuildWidgets()
                }
            }
        }
        button(Component.translatable("gui.cancel"), 166, 172, 70) { list() }
    }

    fun history(id: String, values: List<Long>) {
        if (selected?.id != id || pending) return
        sales = values
        rebuildWidgets()
    }

    private fun send(command: String) {
        pending = true
        sent = System.nanoTime()
        Minecraft.getInstance().connection?.sendCommand("coinage market $command")
    }

    override fun tick() {
        if (pending && System.nanoTime() - sent > 5_000_000_000L) result(false)
    }

    fun result(saved: Boolean) {
        if (!pending) return
        pending = false
        if (saved) {
            if (adding) {
                adding = false
                query = ""
                page = 0
            }
            list()
        } else error = true
    }

    private fun list() {
        selected = null
        confirm = false
        error = false
        rebuildWidgets()
    }

    override fun drawPanel(graphics: DeskCanvas) {
        graphics.fill(0, 0, width, height, 0x99000000.toInt())
        ShopTheme.frame(graphics, left, top, 248, 198, finish)
        ShopTheme.shopRails(graphics, left, top, 248, 198, finish)
        fun text(value: String, x: Int, y: Int, color: Int = ShopTheme.INK, room: Int = 224) =
            graphics.write(font, ShopTheme.fit(font, value, room), left + x, top + y, color)
        val unit = ShopTheme.fit(font, label(if (sales == null) "market_unit" else "history_bundle").string, 98)
        text(title.string, 12, 6, ShopTheme.GOLD, 216 - font.width(unit))
        text(unit, 236 - font.width(unit), 6, ShopTheme.MUTED)
        val item = selected
        if (item == null) {
            if (results.isEmpty()) text(label(if (query.isEmpty()) "market_empty" else "market_no_match").string, 15, 65, ShopTheme.MUTED)
            for (i in 0..4) {
                val entry = results.getOrNull(page * 5 + i) ?: break
                val rule = market?.rule(entry.id)
                val y = 47 + i * 24
                val key = when {
                    rule == null -> "market_unlisted"
                    rule.fixed -> "market_fixed"
                    rule.base == null -> "market_limits_only"
                    else -> "market_dynamic"
                }
                val color = when {
                    rule == null -> ShopTheme.MUTED
                    rule.fixed -> ShopTheme.GOLD
                    else -> ShopTheme.SUCCESS
                }
                text(label(key).string, 159, if (rule == null) y + 6 else y + 1, color, 78)
                if (rule?.base != null) {
                    val coins = CurrencyTooltip.inline(rule.base, CurrencyValues.current(), ChatFormatting.WHITE)
                    if (font.width(coins) <= 78) graphics.write(font, coins.visualOrderText, left + 159, top + y + 11, ShopTheme.INK)
                    else text(rule.base.toString(), 159, y + 11, ShopTheme.MUTED, 78)
                } else if (rule != null) text("${rule.minimum}..${rule.maximum}", 159, y + 11, ShopTheme.MUTED, 78)
            }
            val position = "${page + 1} / $pages"
            text(position, 63 - font.width(position) / 2, 177)
        } else {
            graphics.model(item.stack, left + 21, top + 32)
            text(item.name, 36, 28, room = 120)
            sales?.let { records ->
                text(label("history_recent").string, 12, 49, ShopTheme.GOLD)
                if (records.isEmpty()) text(label("history_empty").string, 12, 76, ShopTheme.MUTED)
                records.chunked(2).forEachIndexed { index, (price, quantity) ->
                    val y = 66 + index * 17
                    val key = if (quantity > 0) "history_bought" else "history_sold"
                    text(Component.translatable("gui.coinage.$key", abs(quantity)).string, 12, y, room = 86)
                    val coins = CurrencyTooltip.inline(price, CurrencyValues.current(), ChatFormatting.WHITE)
                    val shown = if (font.width(coins) > 130) Component.literal(price.toString()) else coins
                    graphics.write(font, shown.visualOrderText, left + 236 - font.width(shown), top + y, ShopTheme.INK)
                }
                return
            }
            for (i in 0..2) if (dynamic || i == 1) text(label(keys[i]).string, 12, 74 + 21 * i, room = 70)
            val key = when {
                pending -> "saving_offer"
                error -> "market_error"
                confirm -> "market_confirm_hint"
                else -> "market_example"
            }
            text(label(key).string, 12, 137, if (error || confirm) ShopTheme.ERROR else ShopTheme.MUTED)
            text(label("market_scope").string, 12, 151, ShopTheme.GOLD)
        }
    }

    companion object {
        private val keys = listOf("market_min", "market_base", "market_max")
    }
}
