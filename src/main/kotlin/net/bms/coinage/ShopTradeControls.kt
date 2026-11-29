package net.bms.coinage

import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.ItemLore

internal class ShopTradeControls(private val shop: ShopEntity, private val display: SimpleContainer) {
    private var selected: ShopOffer? = null
    private var quote: Quote? = null
    private var activityOpen = false

    private data class Quote(val batches: Int, val unitPrice: Long, val quantitySlot: Int)

    fun select(offer: ShopOffer, price: Long) {
        activityOpen = false
        selected = offer
        quote = Quote(1, price, 38)
    }

    fun click(slot: Int, player: ServerPlayer, canManage: Boolean): Boolean {
        if (slot == 51 && canManage) {
            activityOpen = !activityOpen
            selected = null
            quote = null
            return true
        }
        val offer = selected ?: return true
        if (!shop.hasOffer(offer)) {
            selected = null
            quote = null
            return false
        }
        val current = shop.quote(offer, shop.market(player))
        when (slot) {
            38 -> quote = Quote(1, current, slot)
            39 -> quote = Quote(offer.stack.maxStackSize / offer.stack.count, current, slot)
            40 -> {
                val max = shop.maxBatches(player, offer, current)
                quote = if (max > 0) Quote(max, current, slot) else null
                return max > 0
            }
            42 -> {
                val order = quote ?: return false
                quote = null
                return shop.trade(player, offer, order.batches, order.unitPrice)
            }
            44 -> {
                selected = null
                quote = null
            }
        }
        return true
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
                    set(DataComponents.CUSTOM_NAME, Component.translatable(
                        if (shop.shopBlock.pawn) "gui.coinage.activity_sale" else "gui.coinage.activity_purchase",
                        entry.player, entry.units, entry.item.hoverName))
                    set(DataComponents.LORE, ItemLore(listOf(Component.translatable("gui.coinage.order_total", entry.price).withStyle(ChatFormatting.GOLD))))
                })
            }
            if (entries.isEmpty()) display.setItem(40, control(ItemStack(Items.PAPER), "gui.coinage.no_activity"))
            return
        }
        val offer = selected?.takeIf(shop::hasOffer) ?: return
        display.setItem(36, offer.stack.copy())
        display.setItem(38, control(ItemStack(Items.PAPER), "gui.coinage.quantity_one"))
        display.setItem(39, control(ItemStack(Items.CHEST), "gui.coinage.quantity_stack"))
        display.setItem(40, control(ItemStack(Items.HOPPER), "gui.coinage.quantity_max"))
        display.setItem(44, control(ItemStack(Items.BARRIER), "gui.coinage.cancel_order"))
        val order = quote ?: return
        val total = ShopTrade.total(order.unitPrice, order.batches) ?: return
        val units = offer.stack.count * order.batches
        val confirmation = control(ItemStack(Items.EMERALD),
            if (shop.shopBlock.pawn) "gui.coinage.confirm_sale" else "gui.coinage.confirm_purchase",
            listOf(
                Component.translatable("gui.coinage.order_quantity", units, offer.stack.hoverName).withStyle(ChatFormatting.AQUA),
                Component.translatable("gui.coinage.order_total", total).withStyle(ChatFormatting.GOLD)
            ))
        ShopEditorData.markOrderPreview(confirmation, units, total, order.quantitySlot)
        display.setItem(42, confirmation)
    }

    private fun control(item: ItemStack, name: String, lore: List<Component> = emptyList()): ItemStack = item.apply {
        set(DataComponents.CUSTOM_NAME, Component.translatable(name))
        if (lore.isNotEmpty()) set(DataComponents.LORE, ItemLore(lore))
    }

    companion object {
        fun preview(item: ItemStack, base: Long, current: Long, minutes: Long?, pawn: Boolean) {
            val lore = item.get(DataComponents.LORE)?.lines().orEmpty()
            item.set(DataComponents.LORE, ItemLore(lore + buildList {
                add(Component.translatable("gui.coinage.base_price", base).withStyle(ChatFormatting.GRAY))
                add(Component.translatable("gui.coinage.current_price", current).withStyle(ChatFormatting.GOLD))
                if (current != base) {
                    val rising = current > base
                    val favorable = rising == pawn
                    val key = if (rising) "gui.coinage.market_up" else "gui.coinage.market_down"
                    add(Component.translatable(key, maxOf(base, current) - minOf(base, current))
                        .withStyle(if (favorable) ChatFormatting.GREEN else ChatFormatting.RED))
                }
                if (minutes != null) add(Component.translatable("gui.coinage.market_reset_minutes", minutes).withStyle(ChatFormatting.AQUA))
                add(Component.translatable("gui.coinage.preview_trade").withStyle(ChatFormatting.GRAY))
            }))
        }
    }
}
