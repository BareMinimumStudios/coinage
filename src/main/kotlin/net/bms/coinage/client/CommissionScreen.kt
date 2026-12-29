package net.bms.coinage.client

import net.bms.coinage.ClientPurseState
import net.bms.coinage.CoinAmount
import net.bms.coinage.Commission
import net.bms.coinage.CommissionAction
import net.bms.coinage.CommissionPage
import net.bms.coinage.CommissionRequest
import net.bms.coinage.CommissionState
import net.bms.coinage.CraftRequirements
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.CurrencyValues
import net.bms.coinage.MatchMode
import net.bms.coinage.OrderIdentity
import net.bms.coinage.OrderTab
import net.bms.coinage.OrderTerms
import net.bms.coinage.OrderTime
import net.bms.coinage.ShopEditPayloads
import net.bms.coinage.orderAccount
import net.bms.coinage.orderEnchantments
import net.bms.coinage.orderText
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

    private enum class Step { SELECT, TERMS, RULES, CRAFT, ENCHANTMENTS, SIGN, ORDER, INFO, ACCEPT, PREVIEW }

    private val finish = ShopTheme.Finish.WALNUT
    private val left get() = (width - 268) / 2
    private val top get() = (height - 226) / 2
    private val player get() = Minecraft.getInstance().player
    private val rules get() = CurrencyValues.configuration?.commissions
    private val limits get() = rules?.durations() ?: 1..604800
    private val catalogue by lazy {
        BuiltInRegistries.ITEM.mapNotNull { it.defaultInstance.takeUnless(ItemStack::isEmpty)?.let(::Entry) }
            .sortedBy { it.name.lowercase() }
    }
    private val enchantments by lazy { player?.orderEnchantments().orEmpty().toSortedMap() }
    private var step = if (page == null) Step.SELECT else Step.ORDER
    private var samples = false
    private var query = ""
    private var index = 0
    private var matches = emptyList<Entry>()
    private val rows = mutableListOf<ShopTheme.Control>()
    private lateinit var previous: ShopTheme.Control
    private lateinit var next: ShopTheme.Control
    private var selected: Entry? = null
    private var quantity = "1"
    private var duration = 172800.coerceIn(limits).let {
        if (it % 3600 == 0) (it / 3600).toString() else OrderTime.format(it)
    }
    private var unit = "h"
    private var price = ""
    private var amount: Long? = null
    private var mode = MatchMode.EXACT
    private var minimum = ""
    private var requiredName = ""
    private var enchants = ""
    private var caption = ""
    private var notes = ""
    private var nickname = ""
    private var identity = OrderIdentity.ACCOUNT
    private var alias = ""
    private var recipient = ""
    private var notice = page?.notice.orEmpty()
    private var pending = 0L
    private var confirm: CommissionAction? = null
    private var received = System.nanoTime()
    private var batch = ""
    private var stackPage = 0
    private var selection = 0L
    private var enchantSearch = ""
    private val craft = linkedMapOf<String, String>()
    private var craftOptions = emptyMap<String, List<String>>()
    private var infoPage = 0
    private var enchantPage = 0
    private var enchantPages = 1
    private val terms get() = if (mode == MatchMode.CUSTOM)
        OrderTerms(mode, minimum.ifBlank { "0" }.toIntOrNull() ?: -1, enchants.trim(), requiredName.trim(), caption.trim(), notes.trim(), craft.toMap())
        else OrderTerms(mode, title = caption.trim(), notes = notes.trim())

    private fun label(key: String, vararg args: Any) = Component.translatable("gui.coinage.order.$key", *args)
    private fun button(text: Component, x: Int, y: Int, w: Int, primary: Boolean = false, h: Int = 17, action: () -> Unit) =
        addRenderableWidget(ShopTheme.Control(font, left + x, top + y, w, h, text, primary, { finish }) {
            if (pending == 0L) action()
        })

    private fun field(key: String, x: Int, y: Int, w: Int, initial: String, max: Int = 32, change: (String) -> Unit) =
        addRenderableWidget(EditBox(font, left + x, top + y, w, 17, label(key))).apply {
            setMaxLength(max)
            value = initial
            setResponder {
                notice = ""
                change(it)
            }
        }

    private fun go(next: Step) {
        notice = ""
        if (next == Step.INFO) infoPage = 0
        step = next
        confirm = null
        rebuildWidgets()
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
        reply.nickname?.let {
            nickname = it
            notice = if (it.isEmpty()) "no_nickname" else ""
            return
        }
        notice = reply.notice
        if (reply.order == null && notice.isNotEmpty()) return
        page = reply
        received = System.nanoTime()
        confirm = null
        step = if (reply.stacks.isEmpty()) Step.ORDER else Step.PREVIEW
        if (step == Step.PREVIEW) {
            stackPage = 0
            selection = (1L shl reply.stacks.size) - 1
            batch = available(reply).toString()
        }
        rebuildWidgets()
    }

    override fun init() {
        rows.clear()
        when (step) {
            Step.SELECT -> choose()
            Step.TERMS -> termsForm()
            Step.RULES -> requirements()
            Step.CRAFT -> craftsmanship()
            Step.ENCHANTMENTS -> pickEnchant()
            Step.SIGN, Step.ACCEPT -> sign()
            Step.ORDER -> detail(checkNotNull(page))
            Step.INFO -> {
                button(Component.translatable("gui.back"), 95, 198, 78) { go(Step.ORDER) }
                val size = infoLines().size
                if (size > 14) {
                    button(Component.literal("<"), 12, 198, 22) { infoPage--; rebuildWidgets() }.active = infoPage > 0
                    button(Component.literal(">"), 234, 198, 22) { infoPage++; rebuildWidgets() }.active = (infoPage + 1) * 14 < size
                }
            }
            Step.PREVIEW -> preview(checkNotNull(page))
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
        val search = field("search", 12, 26, 154, query) { query = it; index = 0; filter() }
        search.setHint(label("search"))
        button(label(if (samples) "catalogue" else "sample"), 171, 26, 85) {
            samples = !samples
            query = ""
            index = 0
            rebuildWidgets()
        }
        repeat(5) { row ->
            rows += button(Component.empty(), 12, 50 + row * 28, 244, h = 24) {
                val entry = matches.getOrNull(index * 5 + row)
                if (selected?.stack?.item !== entry?.stack?.item) {
                    craft.clear()
                    minimum = ""
                    requiredName = ""
                    enchants = ""
                    mode = MatchMode.EXACT
                }
                craftOptions = entry?.let { CraftRequirements.options(it.stack) }.orEmpty()
                selected = entry
                go(Step.TERMS)
            }
        }
        previous = button(Component.literal("<"), 12, 198, 20) { index--; filter() }
        next = button(Component.literal(">"), 100, 198, 20) { index++; filter() }
        button(Component.translatable("gui.cancel"), 182, 198, 74) { onClose() }
        filter()
        setInitialFocus(search)
    }

    private fun termsForm() {
        MatchMode.entries.forEachIndexed { i, choice ->
            button(label(choice.name.lowercase()), 12 + i * 83, 54, 78) {
                mode = choice
                go(Step.TERMS)
            }.apply {
                chosen = choice == mode
                setTooltip(ShopTips.hint(message, label(choice.name.lowercase() + "_hint")))
            }
        }
        field("quantity", 12, 91, 59, quantity, 5) { quantity = it }
        val units = listOf("s", "m", "h", "d")
        fun unitLabel(): Component {
            val suffix = duration.filter(Char::isLetter).lowercase()
            return label(when {
                suffix.isEmpty() -> "unit_$unit"
                suffix in units -> "unit_$suffix"
                else -> "mixed"
            })
        }
        val selector = button(unitLabel(), 196, 91, 60) {
            val suffix = duration.filter(Char::isLetter).lowercase()
            val current = suffix.takeIf { it in units } ?: unit
            unit = units[(units.indexOf(current) + 1) % units.size]
            if (suffix.isNotEmpty()) duration = if (suffix.length == 1) duration.filter(Char::isDigit) else ""
            go(Step.TERMS)
        }
        selector.setTooltip(ShopTips.hint(label("duration"), label("time_hint")))
        field("duration", 79, 91, 113, duration, 40) {
            duration = it
            selector.message = unitLabel()
        }.setHint(Component.literal("2d 6h 30m"))
        listOf("30m", "2h", "1d", "7d").forEachIndexed { i, value ->
            button(Component.literal(value), 79 + 45 * i, 112, 42, h = 14) {
                unit = value.last().toString()
                duration = value.dropLast(1)
                go(Step.TERMS)
            }.active = (OrderTime.parse(value) ?: 0) in limits
        }
        field("price", 12, 144, 244, price, 64) {
            price = it
            amount = CoinAmount.parse(it, 1)
        }.setHint(label("example"))
        button(Component.translatable("gui.back"), 12, 198, 72) { go(Step.SELECT) }
        button(label(if (mode == MatchMode.CUSTOM) "rules" else "details"), 127, 198, 129, true) {
            when {
                (quantity.toIntOrNull() ?: 0) !in 1..(rules?.quantity?.get() ?: 4096) -> notice = "bad_count"
                (OrderTime.parse(duration, unit) ?: 0) !in limits -> notice = "bad_duration"
                amount == null -> notice = "bad_price"
                mode == MatchMode.CUSTOM -> go(Step.RULES)
                else -> go(Step.SIGN)
            }
        }
    }

    private fun requirements() {
        field("enchants", 12, 68, 174, enchants, 128) { enchants = it }.setHint(label("enchants_hint"))
        button(label("browse"), 190, 68, 66) { go(Step.ENCHANTMENTS) }
        field("durability", 12, 112, 86, minimum, 3) { minimum = it }.apply {
            setEditable(selected?.stack?.isDamageableItem == true)
            setHint(label(if (selected?.stack?.isDamageableItem == true) "percent_hint" else "na"))
        }
        field("required_name", 108, 112, 148, requiredName) { requiredName = it }.setHint(label("optional"))
        if (craftOptions.isNotEmpty()) {
            val key = if ("recipe" in craftOptions) "brew" else "workshop"
            button(label(key, craft.size), 12, 142, 244) { go(Step.CRAFT) }.chosen = craft.isNotEmpty()
        }
        button(Component.translatable("gui.back"), 12, 198, 72) { go(Step.TERMS) }
        button(label("details"), 127, 198, 129, true) {
            if (!terms.valid(checkNotNull(selected).stack, enchantments)) notice = "bad_rules"
            else go(Step.SIGN)
        }
    }

    private fun craftLabel(value: String) = value.substringBefore(':').split('_').joinToString(" ") {
        it.replaceFirstChar(Char::uppercase)
    }

    private fun description(key: String, value: String) = when (key) {
        "recipe" -> value
        "bow" -> "$value%+"
        "grade", "quality" -> craftLabel(value) + "+"
        else -> craftLabel(value) + if (':' in value) " " + value.substringAfter(':') + "+" else ""
    }

    private fun craftsmanship() {
        craftOptions.entries.forEachIndexed { i, (key, choices) ->
            val y = 53 + i * 24
            val value = craft[key].orEmpty()
            if (choices.isEmpty()) {
                val recipe = key == "recipe"
                field(key, 93, y, 163, value, if (recipe) 80 else 3) { raw ->
                    val input = raw.trim().lowercase()
                    if (input.isEmpty()) craft.remove(key)
                    else craft[key] = if (recipe && ':' !in input) "rootandremedy:$input" else input
                }.setHint(label(if (recipe) "recipe_hint" else "percent_hint"))
            } else {
                val index = choices.indexOfFirst { it.substringBefore(':') == value.substringBefore(':') }
                val max = choices.getOrNull(index)?.substringAfter(':', "")?.toIntOrNull()
                val text = if (value.isEmpty()) label("optional") else Component.literal(craftLabel(value))
                button(text, 93, y, if (max == null) 163 else 121) {
                    val next = choices.getOrNull(index + 1)
                    if (next == null) craft.remove(key)
                    else craft[key] = if (':' in next) next.substringBefore(':') + ":1" else next
                    go(Step.CRAFT)
                }.chosen = value.isNotEmpty()
                if (max != null) {
                    val rank = value.substringAfter(':').toInt()
                    button(Component.literal("$rank+"), 218, y, 38) {
                        craft[key] = value.substringBefore(':') + ":" + (rank % max + 1)
                        go(Step.CRAFT)
                    }.active = max > 1
                }
            }
        }
        button(label("reset_craft"), 12, 198, 72) { craft.clear(); go(Step.CRAFT) }
        button(Component.translatable("gui.done"), 170, 198, 86, true) {
            if (CraftRequirements.valid(checkNotNull(selected).stack, craft)) go(Step.RULES) else notice = "bad_rules"
        }
    }

    private fun infoLines() = buildList {
        val spec = checkNotNull(page?.order).terms
        fun line(value: String, color: Int) {
            font.split(Component.literal(value), 244).forEach { add(it to color) }
        }
        if (font.width(spec.title) > 180) line(spec.title, ShopTheme.GOLD)
        for ((key, value) in spec.craft) line(label(key).string + "  " + description(key, value), ShopTheme.GOLD)
        if (spec.durability != 0) line(label("minimum", spec.durability).string, ShopTheme.INK)
        if (spec.name.isNotEmpty()) line(label("named", spec.name).string, ShopTheme.INK)
        if (spec.enchantments.isNotBlank()) line(spec.enchantments, ShopTheme.INK)
        line(label(spec.mode.name.lowercase() + "_hint").string, ShopTheme.MUTED)
        if (spec.notes.isNotBlank()) line(spec.notes, ShopTheme.GOLD)
    }

    private fun pickEnchant() {
        val options = mutableListOf<ShopTheme.Control>()
        var choices = emptyList<String>()
        fun filter() {
            choices = enchantments.keys.filter { it.contains(enchantSearch.replace(' ', '_'), true) }
            enchantPages = maxOf(1, (choices.size + 5) / 6)
            enchantPage = enchantPage.coerceIn(0, enchantPages - 1)
            previous.active = enchantPage > 0
            next.active = enchantPage + 1 < enchantPages
            options.forEachIndexed { i, option ->
                val id = choices.getOrNull(enchantPage * 6 + i)
                option.visible = id != null
                if (id != null) {
                    val level = enchantments.getValue(id)
                    val range = if (level == 1) "1" else "1–$level"
                    val name = id.removePrefix("minecraft:").replace('_', ' ').replaceFirstChar(Char::uppercase)
                    option.message = Component.literal("$name   ·   $range")
                }
            }
        }
        val search = field("enchants", 12, 25, 244, enchantSearch) {
            enchantSearch = it
            enchantPage = 0
            filter()
        }
        search.setHint(label("search_enchant"))
        repeat(6) { i ->
            options += button(Component.empty(), 12, 49 + i * 23, 244, h = 20) {
                val id = choices[enchantPage * 6 + i]
                val value = id.removePrefix("minecraft:") + " 1"
                val combined = if (enchants.isBlank()) value else "$enchants, $value"
                if (combined.length > 128 || OrderTerms(enchantments = combined).levels == null) notice = "bad_enchants"
                else {
                    enchants = combined
                    go(Step.RULES)
                }
            }
        }
        previous = button(Component.literal("<"), 12, 198, 20) { enchantPage--; filter() }
        next = button(Component.literal(">"), 100, 198, 20) { enchantPage++; filter() }
        button(Component.translatable("gui.back"), 182, 198, 74) { go(Step.RULES) }
        filter()
        setInitialFocus(search)
    }

    private fun sign() {
        val buyer = step == Step.SIGN
        if (buyer) {
            field("recipient", 142, 60, 114, recipient, 16) { recipient = it }.apply {
                setHint(label("anyone"))
                setTooltip(ShopTips.hint(label("recipient"), label("recipient_hint")))
            }
            field("caption", 12, 60, 124, caption) { caption = it }.setHint(label("caption_hint"))
            field("notes", 12, 92, 244, notes, 120) { notes = it }.setHint(label("notes_hint"))
        }
        OrderIdentity.entries.forEachIndexed { i, option ->
            button(label("as_" + option.name.lowercase()), 12 + i * 62, 125, 58) {
                identity = option
                go(step)
                if (identity == OrderIdentity.NICKNAME) {
                    nickname = ""
                    send(CommissionRequest(CommissionAction.NICKNAME))
                }
            }.chosen = identity == option
        }
        if (identity == OrderIdentity.CUSTOM) {
            field("alias", 12, 148, 244, alias, 24) { alias = it }.setHint(label("alias"))
        }
        button(Component.translatable("gui.back"), 12, 198, 72) {
            go(if (!buyer) Step.ORDER else if (mode == MatchMode.CUSTOM) Step.RULES else Step.TERMS)
        }
        button(label(if (buyer) "sign" else "accept"), 104, 198, 152, true) {
            if (identity == OrderIdentity.CUSTOM && (!alias.orderText(24) || alias.isBlank())) {
                notice = "alias_required"
                return@button
            }
            val chosenAlias = when (identity) {
                OrderIdentity.CUSTOM -> alias.trim()
                OrderIdentity.NICKNAME -> nickname.ifEmpty {
                    notice = "no_nickname"
                    return@button
                }
                else -> ""
            }
            if (buyer) {
                val entry = checkNotNull(selected)
                send(CommissionRequest(CommissionAction.FUND, progress = blanks,
                    itemId = BuiltInRegistries.ITEM.getId(entry.stack.item), slot = entry.slot,
                    quantity = quantity.toInt(), price = checkNotNull(amount), seconds = checkNotNull(OrderTime.parse(duration, unit)),
                    offhand = hand == InteractionHand.OFF_HAND, terms = terms, identity = identity, alias = chosenAlias,
                    recipient = recipient.trim()))
            } else {
                val order = checkNotNull(page?.order)
                send(CommissionRequest(CommissionAction.ACCEPT, order.id, order.revision, identity = identity, alias = chosenAlias))
            }
        }
    }

    private fun detail(view: CommissionPage) {
        fun browse(tab: OrderTab?, i: Int = 0) = send(CommissionRequest(CommissionAction.HISTORY, progress = i, tab = tab))
        if (view.tab != null) OrderTab.entries.forEachIndexed { i, tab ->
            button(label("tab_" + tab.name.lowercase()), 12 + i * 83, 22, 78) { browse(tab) }.chosen = tab == view.tab
        }
        if (view.pages > 1) {
            button(Component.literal("<"), 12, 198, 20) { browse(view.tab, view.page - 1) }.active = view.page > 0
            button(Component.literal(">"), 100, 198, 20) { browse(view.tab, view.page + 1) }.active = view.page + 1 < view.pages
        }
        button(Component.translatable("gui.done"), if (view.pages > 1) 182 else 97, 198, 74) { onClose() }
        val order = view.order ?: return
        button(label("info"), 195, 48, 57) { go(Step.INFO) }
        val me = player?.uuid
        val buyer = me == order.buyer
        fun action(key: String, type: CommissionAction) {
            button(label(key), 137, 164, 119, true) { send(CommissionRequest(type, order.id, order.revision)) }
        }
        when {
            confirm != null -> {
                button(Component.translatable("gui.back"), 12, 164, 119) { go(Step.ORDER) }
                action("confirm", checkNotNull(confirm))
            }
            buyer && order.state == CommissionState.OPEN -> {
                button(label("cancel"), 12, 164, 79) {
                    confirm = CommissionAction.CANCEL
                    rebuildWidgets()
                }
                button(label("reissue"), 95, 164, 94, true) {
                    confirm = CommissionAction.REISSUE
                    rebuildWidgets()
                }.setTooltip(ShopTips.hint(label("reissue"), label("replace_hint")))
                button(label("refresh"), 193, 164, 63) { browse(view.tab, view.page) }
            }
            order.active -> {
                val open = order.state == CommissionState.OPEN
                if (order.cancellation != me.toString()) {
                    val key = when {
                        open -> "decline"
                        order.cancellation.isNotEmpty() -> "agree"
                        else -> "ask"
                    }
                    button(label(key), 12, 164, 119) {
                        confirm = if (open) CommissionAction.DECLINE else CommissionAction.CANCEL
                        rebuildWidgets()
                    }
                }
                when {
                    buyer -> button(label("refresh"), 137, 164, 119) { browse(view.tab, view.page) }
                    open -> button(label("review_accept"), 137, 164, 119, true) { go(Step.ACCEPT) }
                    else -> action("preview", CommissionAction.PREVIEW)
                }
            }
            order.refundable && buyer -> action("refund", CommissionAction.REFUND)
            me != null && order.canCollect(me) -> action(if (buyer) "collect" else "return", CommissionAction.COLLECT)
        }
    }

    private fun available(view: CommissionPage): Int {
        val order = checkNotNull(view.order)
        var count = 0
        for ((i, stack) in view.stacks.withIndex()) if (selected(i)) count += stack.count
        return minOf(count, order.quantity - order.delivered)
    }

    private fun selected(i: Int) = (selection and (1L shl i)) != 0L

    private fun preview(view: CommissionPage) {
        val order = checkNotNull(view.order)
        val start = stackPage * 4
        if (view.stacks.size > 4) {
            button(Component.literal("<"), 205, 22, 23) { stackPage--; go(Step.PREVIEW) }.active = stackPage > 0
            button(Component.literal(">"), 233, 22, 23) { stackPage++; go(Step.PREVIEW) }.active = start + 4 < view.stacks.size
        }
        for (i in start until minOf(start + 4, view.stacks.size)) {
            val stack = view.stacks[i]
            val row = button(stack.hoverName, 12, 42 + (i - start) * 23, 171, h = 21) {
                selection = selection xor (1L shl i)
                batch = available(view).toString()
                go(Step.PREVIEW)
            }
            row.icon = stack
            row.showIconName = true
            row.chosen = selected(i)
            rows += row
        }
        field("quantity", 12, 147, 52, batch, 5) { batch = it }
        button(Component.translatable("gui.back"), 12, 198, 75) {
            send(CommissionRequest(CommissionAction.HISTORY, tab = view.tab, progress = view.page))
        }
        button(label("deliver"), 134, 198, 122, true) {
            val count = batch.toIntOrNull()
            if (count == null || count !in 1..available(view)) notice = "bad_batch"
            else send(CommissionRequest(CommissionAction.DELIVER, order.id, order.revision, quantity = count,
                preview = view.preview, selection = selection))
        }
    }

    private val displayedItem: ItemStack?
        get() = when (step) {
            Step.TERMS, Step.RULES, Step.CRAFT, Step.SIGN -> selected?.stack
            Step.INFO, Step.ACCEPT, Step.ORDER -> page?.order?.item
            else -> null
        }

    override fun hoveredItem(x: Int, y: Int): ItemStack? {
        rows.firstOrNull { it.visible && it.isMouseOver(x.toDouble(), y.toDouble()) }?.let { return it.icon }
        val row = if (step == Step.ORDER) 43 else 22
        if (step == Step.PREVIEW || step == Step.ENCHANTMENTS || x - left !in 12..190 || y - top !in row..row + 25) return null
        return displayedItem
    }

    override fun drawPanel(graphics: DeskCanvas) {
        graphics.fill(0, 0, width, height, 0x99000000.toInt())
        ShopTheme.frame(graphics, left, top, 268, 226, finish)
        ShopTheme.shopRails(graphics, left, top, 268, 226, finish)
        fun text(value: String, x: Int, y: Int, color: Int = ShopTheme.INK, room: Int = 256 - x) =
            graphics.write(font, ShopTheme.fit(font, value, room), left + x, top + y, color)
        fun right(value: String, y: Int, color: Int = ShopTheme.GOLD, room: Int = 145) {
            val shown = ShopTheme.fit(font, value, room)
            text(shown, 256 - font.width(shown), y, color)
        }
        fun coins(value: Long, y: Int, key: String) {
            val formatted = CurrencyTooltip.inline(value, ClientPurseState.rates, ChatFormatting.YELLOW)
            val start = 256 - font.width(formatted)
            if (start > 20) text(label(key).string, 12, y, ShopTheme.GOLD, start - 17)
            graphics.write(font, formatted.visualOrderText, left + start, top + y, ShopTheme.INK)
        }
        fun number(i: Int, count: Int) {
            val value = "${i + 1} / $count"
            text(value, 66 - font.width(value) / 2, 203, ShopTheme.MUTED)
        }
        fun bar(done: Int, total: Int, y: Int) {
            graphics.fill(left + 12, top + y, left + 256, top + y + 4, ShopTheme.SLOT)
            if (total > 0) graphics.fill(left + 12, top + y, left + 12 + 244 * done / total, top + y + 4, ShopTheme.GOLD_EDGE)
        }
        val view = page
        val order = view?.order
        val stack = displayedItem
        val header = when (step) {
            Step.SELECT -> if (samples) "inventory" else "catalogue"
            Step.ORDER -> order?.state?.name?.lowercase() ?: "history"
            Step.SIGN -> "details"
            Step.ACCEPT -> "signature"
            Step.ENCHANTMENTS -> "enchants"
            else -> step.name.lowercase()
        }
        val tag = label(header).string
        val heading = order?.terms?.title.orEmpty().ifBlank { title.string }
        text(heading, 12, 6, ShopTheme.GOLD, 236 - font.width(tag))
        right(tag, 6, if (order?.paid == true) ShopTheme.SUCCESS else ShopTheme.MUTED)
        if (stack != null) {
            val y = if (step == Step.ORDER) 43 else 22
            ShopTheme.bevel(graphics, left + 12, top + y, left + 256, top + y + 24, ShopTheme.SLOT,
                ShopTheme.SLOT_SHADE, ShopTheme.WOOD_LIGHT)
            graphics.model(stack, left + 25, top + y + 12)
            val units = order?.quantity ?: quantity.toIntOrNull()?.takeIf { step == Step.SIGN }
            val item = if (units == null) stack.hoverName.string else label("product", units, stack.hoverName).string
            val room = if (step == Step.ORDER || step == Step.SIGN) 142 else 213
            text(item, 39, y + 3, room = room)
            val subtitle = if (step == Step.TERMS) selected?.key.orEmpty()
                else label((order?.terms?.mode ?: mode).name.lowercase()).string
            text(subtitle, 39, y + 14, ShopTheme.MUTED, room)
        }
        when (step) {
            Step.SELECT -> {
                number(index, maxOf(1, (matches.size + 4) / 5))
                if (matches.isEmpty()) text(label("none").string, 13, 82)
            }
            Step.TERMS -> {
                text(label("quantity").string, 12, 79)
                text(label("duration").string, 79, 79)
                text(label("price").string, 12, 132)
                amount?.let { coins(it, 169, "hold") } ?: text(label("example").string, 12, 169, ShopTheme.MUTED)
            }
            Step.RULES -> {
                text(label("enchants").string, 12, 55)
                text(label("enchants_help").string, 12, 88, ShopTheme.MUTED)
                text(label("durability").string, 12, 101)
                text(label("required_name").string, 108, 101)
                if (craftOptions.isEmpty()) text(label("rules_hint").string, 12, 143, ShopTheme.GOLD)
                text(label("rules_more").string, 12, 166, ShopTheme.MUTED)
            }
            Step.CRAFT -> {
                craftOptions.keys.forEachIndexed { i, key -> text(label(key).string, 12, 58 + i * 24, room = 79) }
                text(label("craft_hint").string, 12, 174, ShopTheme.MUTED)
            }
            Step.ENCHANTMENTS -> number(enchantPage, enchantPages)
            Step.SIGN, Step.ACCEPT -> {
                if (step == Step.SIGN) {
                    text(label("caption").string, 12, 49)
                    text(label("recipient").string, 142, 49)
                    text(label("notes").string, 12, 81)
                    val time = OrderTime.format(OrderTime.parse(duration, unit) ?: 0)
                    text(time, 247 - font.width(time), 30, ShopTheme.GOLD)
                } else if (order != null) {
                    text(label("customer").string, 12, 56, ShopTheme.MUTED)
                    right(order.customer, 56)
                    text(label("invited").string, 12, 74)
                    text(label("alias_hint").string, 12, 89, ShopTheme.MUTED)
                }
                text(label("sign_as").string, 12, 114)
                if (identity != OrderIdentity.CUSTOM) {
                    val name = when (identity) {
                        OrderIdentity.ACCOUNT -> player?.orderAccount()
                        OrderIdentity.NICKNAME -> nickname
                        else -> label("anonymous").string
                    }
                    text(if (identity == OrderIdentity.ANONYMOUS) label("private_hint").string else name.orEmpty(),
                        12, 153, ShopTheme.GOLD)
                }
                val value = order?.price ?: amount
                if (value != null) coins(value, 171, if (order == null) "reserve_total" else "earn")
            }
            Step.ORDER -> {
                if (view != null && view.pages > 1) number(view.page, view.pages)
                if (order == null) text(label("empty").string, 12, 99, ShopTheme.MUTED)
                else {
                    if (view.tab == null) text(label("review_hint").string, 12, 28, ShopTheme.MUTED)
                    text(label("customer").string, 12, 73, ShopTheme.MUTED)
                    right(order.customer, 73, ShopTheme.INK)
                    text(label(if (order.state == CommissionState.OPEN) "recipient" else "supplier").string, 12, 86, ShopTheme.MUTED)
                    val openRequest = order.state == CommissionState.OPEN && order.buyer == player?.uuid
                    right(order.supplier.ifEmpty { label(if (openRequest) "anyone" else "unsigned").string }, 86, ShopTheme.INK)
                    coins(order.price, 100, when {
                        order.paid -> "paid"
                        order.refunded -> "refunded"
                        else -> "hold"
                    })
                    val done = if (order.active) order.delivered else order.collected
                    val total = if (order.active) order.quantity else order.delivered
                    text(label(if (order.active) "delivered" else "collected", done, total).string, 12, 116)
                    if (order.active) {
                        val elapsed = (System.nanoTime() - received) / 1_000_000
                        val seconds = ((order.deadline - view.serverTime - elapsed + 999) / 1000).coerceAtLeast(0)
                        right(label("time_left", OrderTime.format(seconds.toInt())).string, 116, ShopTheme.MUTED, 116)
                    } else if (order.remaining > 0) right(label("remaining", order.remaining).string, 116)
                    bar(done, total, 129)
                    text(hint(order), 12, 143, if (confirm != null) ShopTheme.ERROR else ShopTheme.MUTED)
                }
            }
            Step.INFO -> if (order != null) {
                val lines = infoLines()
                lines.drop(infoPage * 14).take(14).forEachIndexed { i, (line, color) ->
                    graphics.write(font, line, left + 12, top + 53 + i * 10, color)
                }
                if (lines.size > 14) number(infoPage, (lines.size + 13) / 14)
            }
            Step.PREVIEW -> if (view != null && order != null) {
                text(label("select_stacks").string, 12, 26, ShopTheme.GOLD)
                if (view.stacks.size > 4) text("${stackPage + 1}/${(view.stacks.size + 3) / 4}", 174, 26, ShopTheme.MUTED)
                val max = available(view)
                text(label("batch", max).string, 12, 136)
                val count = batch.toIntOrNull()?.takeIf { it in 1..max } ?: 0
                var leftToTake = count
                for ((i, part) in view.stacks.withIndex()) {
                    val taken = if (selected(i)) minOf(leftToTake, part.count) else 0
                    leftToTake -= taken
                    if (i / 4 != stackPage) continue
                    val amount = if (taken == 0) label("skipped").string else "$taken / ${part.count}"
                    right(amount, 48 + (i % 4) * 23, if (taken == 0) ShopTheme.MUTED else ShopTheme.SUCCESS, 67)
                }
                val remaining = order.quantity - order.delivered - count
                right(if (remaining == 0) label("finishes").string else label("after", remaining).string, 151, ShopTheme.INK, 185)
                coins(order.price, 171, if (remaining == 0) "earn" else "hold")
            }
        }
        if (notice.isNotEmpty()) {
            val error = when (notice) {
                "bad_count" -> label(notice, rules?.quantity?.get() ?: 4096)
                "bad_duration" -> label(notice, OrderTime.format(limits.first), OrderTime.format(limits.last))
                else -> label(notice)
            }
            text(error.string, 12, 185, if (notice == "replaced") ShopTheme.SUCCESS else ShopTheme.ERROR)
        }
    }

    private fun hint(order: Commission): String {
        val buyer = player?.uuid == order.buyer
        return label(when {
            confirm == CommissionAction.REISSUE -> "replace_hint"
            confirm != null -> "sure"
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
