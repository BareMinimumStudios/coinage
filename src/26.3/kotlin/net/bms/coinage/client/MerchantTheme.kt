package net.bms.coinage.client

import net.bms.coinage.ClientPurseState
import net.bms.coinage.CoinItem
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.MoneyBagItem
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
import net.minecraft.world.inventory.MerchantMenu
import net.minecraft.world.item.ItemStack

internal object MerchantTheme {
    private val finish = ShopTheme.Finish.WALNUT

    @JvmStatic
    fun background(graphics: GuiGraphicsExtractor, menu: MerchantMenu, left: Int, top: Int, width: Int, height: Int,
                   selected: Int, scroll: Int) {
        ShopTheme.frame(graphics, left, top, width, height, finish)
        ShopTheme.shopRails(graphics, left, top, width, height, finish)
        ShopTheme.bevel(graphics, left + 5, top + 17, left + 102, top + height - 7,
            finish.tray, ShopTheme.WOOD_DARK, finish.grain)
        for (row in 0 until minOf(7, menu.offers.size - scroll)) {
            val y = top + 17 + row * 20
            val active = row + scroll == selected
            ShopTheme.bevel(graphics, left + 5, y, left + 93, y + 20,
                if (active) ShopTheme.HOVER else finish.face,
                if (active) ShopTheme.GOLD_EDGE else finish.grain, ShopTheme.WOOD_DARK)
        }
        ShopTheme.bevel(graphics, left + 93, top + 17, left + 102, top + height - 7,
            finish.slot, finish.grain, ShopTheme.WOOD_DARK)
        for (slot in menu.slots) {
            val x = left + slot.x
            val y = top + slot.y
            ShopTheme.bevel(graphics, x - 1, y - 1, x + 17, y + 17, finish.slot,
                ShopTheme.SLOT_SHADE, finish.grain)
        }
        val x = left + 191
        val y = top + 44
        graphics.fill(x, y - 1, x + 15, y + 2, ShopTheme.MUTED)
        for (step in 0..3) {
            graphics.fill(x + 11 + step, y - 4 + step, x + 12 + step, y + 5 - step, ShopTheme.MUTED)
        }
    }

    @JvmStatic
    fun scrollbarThumb(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int, height: Int, enabled: Boolean) {
        val face = if (enabled) ShopTheme.BRASS else finish.rail
        val edge = if (enabled) ShopTheme.GOLD_EDGE else finish.grain
        ShopTheme.bevel(graphics, x, y, x + width, y + height, face, edge, ShopTheme.WOOD_DARK)
        val grip = y + height / 2
        for (offset in -3..3 step 3) {
            val line = grip + offset
            graphics.fill(x + 1, line, x + width - 1, line + 1, ShopTheme.WOOD_DARK)
            graphics.fill(x + 1, line + 1, x + width - 1, line + 2, edge)
        }
    }

    @JvmStatic
    fun highlightOffer(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int, height: Int) {
        ShopTheme.bevel(graphics, x, y, x + width, y + height,
            ShopTheme.HOVER, ShopTheme.GOLD_EDGE, ShopTheme.WOOD_DARK)
    }

    @JvmStatic
    fun labels(graphics: GuiGraphicsExtractor, menu: MerchantMenu, selected: Int) {
        val offer = menu.offers.getOrNull(selected) ?: return
        val font = Minecraft.getInstance().font
        fun row(left: Component?, right: Component?, y: Int) {
            val leftWidth = left?.let { font.width(it) } ?: 0
            val rightWidth = right?.let { font.width(it) } ?: 0
            val leftX = maxOf(111, 157 - leftWidth / 2)
            val rightX = minOf(267 - rightWidth, 228 - rightWidth / 2)
            // Keep the slot icons visible and omit a redundant caption if the pair cannot fit.
            val showLeft = left != null && leftWidth <= 91
            if (showLeft) graphics.text(font, left, leftX, y, ShopTheme.GOLD, false)
            if (right != null && rightWidth <= 81 && (!showLeft || leftX + leftWidth + 4 <= rightX))
                graphics.text(font, right, rightX, y, ShopTheme.GOLD, false)
        }
        row(Component.translatable("gui.coinage.merchant_you_pay"),
            Component.translatable("gui.coinage.merchant_you_get"), 25)
        val cost = currency(offer.costA)
        val second = currency(offer.costB)
        val payment = when {
            cost != null && second != null -> Component.empty().append(cost).append(" + ").append(second)
            else -> cost ?: second
        }
        row(payment, currency(offer.result), 58)
    }

    private fun currency(stack: ItemStack): Component? {
        if (stack.isEmpty) return null
        val rates = ClientPurseState.rates
        val value = when (val item = stack.item) {
            is CoinItem -> rates.value(item.tier) * stack.count
            is MoneyBagItem -> MoneyBagItem.value(stack)
            else -> return null
        }
        return CurrencyTooltip.inline(value, rates, ChatFormatting.WHITE)
    }
}
