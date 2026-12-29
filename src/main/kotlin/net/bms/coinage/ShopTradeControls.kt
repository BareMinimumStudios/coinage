package net.bms.coinage

import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

internal class ShopTradeControls(private val shop: ShopEntity, private val display: SimpleContainer) {
    private var selected: ShopOffer? = null
    private var quote: Quote? = null
    private var requested = 1
    private var activityOpen = false
    private var notice: Component? = null

    private data class Quote(val batches: Int, val unitPrice: Long, val quantitySlot: Int)

    fun select(offer: ShopOffer, price: Long) {
        activityOpen = false
        notice = null
        requested = 1
        selected = offer
        quote = Quote(1, price, 38)
    }

    fun click(slot: Int, player: ServerPlayer, canManage: Boolean) {
        if (slot == 51 && canManage) {
            activityOpen = !activityOpen
            selected = null
            quote = null
            notice = null
            return
        }
        val offer = selected ?: return
        if (slot == 44) {
            selected = null
            quote = null
            notice = null
            return
        }
        if (slot == 42) {
            val order = quote ?: return
            quote = null
            val reason = shop.trade(player, offer, order.batches, order.unitPrice)
            if (reason == null) {
                notice = Component.translatable("gui.coinage.order_complete").withStyle(ChatFormatting.GREEN)
            } else showFailure(reason)
            return
        }
        if (slot !in 37..41) return
        if (!shop.hasOffer(offer)) {
            quote = null
            showFailure(ShopTrade.Failure.OFFER_CHANGED)
            return
        }
        val current = shop.quote(offer, shop.market(player))
        val batches = when (slot) {
            37 -> ShopTrade.step(requested, -1)
            38 -> 1
            39 -> offer.stack.maxStackSize / offer.stack.count
            40 -> shop.maxBatches(player, offer, current)
            else -> ShopTrade.step(requested, 1)
        }
        requested = batches.coerceIn(1, ShopTrade.MAX_BATCHES)
        val result = shop.evaluate(player, offer, current, requested)
        if (result is ShopTrade.Rejected) {
            quote = null
            showFailure(result.reason)
            return
        }
        notice = null
        quote = Quote(requested, current, slot)
    }

    fun rejectStaleOrder(player: ServerPlayer): Boolean {
        val offer = selected ?: return false
        if (activityOpen) return false
        val order = quote
        val reason = when {
            !shop.hasOffer(offer) -> ShopTrade.Failure.OFFER_CHANGED
            order == null -> null
            shop.quote(offer, shop.market(player)) != order.unitPrice -> ShopTrade.Failure.PRICE_CHANGED
            else -> (shop.evaluate(player, offer, order.unitPrice, order.batches) as? ShopTrade.Rejected)?.reason
        }
        quote = null
        if (reason != null) showFailure(reason)
        else notice = Component.translatable("gui.coinage.trade_order_changed").withStyle(ChatFormatting.RED)
        return true
    }

    private fun showFailure(reason: ShopTrade.Failure) {
        notice = Component.translatable("gui.coinage.trade_" + reason.key).withStyle(ChatFormatting.RED)
    }

    fun render(canManage: Boolean) {
        for (slot in 36..44) display.setItem(slot, ItemStack.EMPTY)
        display.setItem(51, if (canManage) control(ItemStack(Items.BOOK),
            if (activityOpen) "gui.coinage.close_activity" else "gui.coinage.recent_activity").apply {
            if (activityOpen) ShopEditorData.markActivityOpen(this)
        } else ItemStack.EMPTY)
        if (canManage && activityOpen) {
            val entries = shop.recentActivity()
            for ((index, entry) in entries.withIndex()) {
                display.setItem(36 + index, entry.item.copy().apply {
                    if (!entry.payment.isEmpty) {
                        ShopEditorData.markOrderPreview(this, entry.units, entry.price, 0)
                        ShopEditorData.markPayment(this, entry.payment)
                    }
                    set(DataComponents.CUSTOM_NAME, Component.translatable(
                        if (shop.shopBlock.pawn) "gui.coinage.activity_sale" else "gui.coinage.activity_purchase",
                        entry.player, entry.units, entry.item.hoverName).withStyle { it.withItalic(false) })
                    set(DataComponents.LORE, menuLore(buildList {
                        add((if (entry.payment.isEmpty) Component.translatable("gui.coinage.order_total", entry.price)
                            else Component.literal(entry.price.toString() + " × " + entry.payment.hoverName.string)).withStyle(ChatFormatting.GOLD))
                        addAll(pouchRows(entry.payment, entry.price))
                        if (entry.payroll > 0) add(Component.translatable("gui.coinage.staff_paid", entry.payroll)
                            .withStyle(ChatFormatting.AQUA))
                    }))
                })
            }
            if (entries.isEmpty()) display.setItem(40, control(ItemStack(Items.PAPER), "gui.coinage.no_activity"))
            return
        }
        val offer = selected ?: return
        // The selection outlives the quote after a purchase or a rejected quantity.
        display.setItem(36, offer.stack.copy().apply {
            if (offer.barter) ShopEditorData.markPayment(this, offer.payment)
        })
        // The stepper reflects the last requested bundle count, including rejected orders.
        display.setItem(37, ItemStack(Items.PAPER, requested))
        display.setItem(38, control(ItemStack(Items.PAPER), "gui.coinage.quantity_one"))
        display.setItem(39, control(ItemStack(Items.CHEST), "gui.coinage.quantity_stack"))
        display.setItem(40, control(ItemStack(Items.HOPPER), "gui.coinage.quantity_max"))
        display.setItem(44, control(ItemStack(Items.BARRIER), "gui.coinage.cancel_order"))
        notice?.let { message ->
            display.setItem(43, ItemStack(Items.PAPER).apply { set(DataComponents.ITEM_NAME, message) })
        }
        val order = quote ?: return
        val total = ShopTrade.total(order.unitPrice, order.batches) ?: return
        val units = offer.stack.count * order.batches
        val confirmation = control(ItemStack(Items.EMERALD),
            if (shop.shopBlock.pawn) "gui.coinage.confirm_sale" else "gui.coinage.confirm_purchase",
            listOf(
                Component.translatable("gui.coinage.order_quantity", units, offer.stack.hoverName).withStyle(ChatFormatting.AQUA),
                (if (offer.barter) offer.amount(total) else Component.translatable("gui.coinage.order_total", total)).copy().withStyle(ChatFormatting.GOLD)
            ) + pouchRows(offer.payment, total))
        ShopEditorData.markOrderPreview(confirmation, units, total, order.quantitySlot)
        if (offer.barter) ShopEditorData.markPayment(confirmation, offer.payment)
        display.setItem(42, confirmation)
    }

    private fun control(item: ItemStack, name: String, lore: List<Component> = emptyList()): ItemStack = item.apply {
        set(DataComponents.ITEM_NAME, Component.translatable(name))
        if (lore.isNotEmpty()) set(DataComponents.LORE, menuLore(lore))
    }

    companion object {
        private fun pouchRows(payment: ItemStack, count: Long): List<Component> {
            if (payment.item !is MoneyBagItem) return emptyList()
            return buildList {
                if (count > 1) add(Component.translatable("gui.coinage.each_bag").withStyle(ChatFormatting.GRAY))
                CurrencyTooltip.appendRows(MoneyBagItem.value(payment), CurrencyValues.current(), ChatFormatting.WHITE) { add(it) }
            }
        }

        fun barterPreview(item: ItemStack, offer: ShopOffer, pawn: Boolean) {
            val lore = item.get(DataComponents.LORE)?.lines().orEmpty()
            val key = if (pawn) "gui.coinage.receive_item" else "gui.coinage.payment_item"
            item.set(DataComponents.LORE, menuLore(
                listOf(Component.translatable(key, offer.amount()).withColor(if (pawn) 0xB7DFAB else 0xFFAB9B),
                    Component.translatable("gui.coinage.pricing_fixed").withStyle(ChatFormatting.GRAY)) +
                    pouchRows(offer.payment, offer.price), lore
            ))
        }

        fun preview(item: ItemStack, base: Long, current: Long, minutes: Long?, pawn: Boolean, range: LongRange? = null) {
            val lore = item.get(DataComponents.LORE)?.lines().orEmpty()
            item.set(DataComponents.LORE, menuLore(buildList {
                val rates = CurrencyValues.current()
                fun coins(value: Long) = CurrencyTooltip.inline(value, rates, ChatFormatting.WHITE)
                val priceKey = if (pawn) "gui.coinage.price_paid" else "gui.coinage.price_cost"
                val amount = CurrencyTooltip.inline(current, rates, if (pawn) ChatFormatting.GREEN else ChatFormatting.RED)
                add(Component.translatable(priceKey, amount, item.count).withStyle(ChatFormatting.GOLD))
                add(Component.translatable(if (minutes == null) "gui.coinage.pricing_fixed" else "gui.coinage.pricing_dynamic")
                    .withStyle(if (minutes == null) ChatFormatting.GRAY else ChatFormatting.AQUA))
                if (range != null) add(Component.translatable("gui.coinage.market_limits", coins(range.first), coins(range.last))
                    .withStyle(ChatFormatting.GRAY))
                if (current != base) {
                    val rising = current > base
                    val key = if (rising) "gui.coinage.market_up" else "gui.coinage.market_down"
                    val change = Component.translatable(key, maxOf(base, current) - minOf(base, current))
                        .withStyle(if (rising == pawn) ChatFormatting.GREEN else ChatFormatting.RED)
                    add(Component.translatable("gui.coinage.base_price", coins(base))
                        .withStyle(ChatFormatting.GRAY).append(change))
                }
                if (minutes != null) {
                    add(Component.translatable("gui.coinage.market_reset_minutes", minutes).withStyle(ChatFormatting.AQUA))
                }
            }, lore))
        }
    }
}
