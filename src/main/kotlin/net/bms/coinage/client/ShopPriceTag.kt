package net.bms.coinage.client

import net.bms.coinage.ClientPurseState
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.ShopEntity
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.client.gui.Font
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

internal object ShopPriceTag {
    private val prices = LongArray(3)
    private val tags = arrayOfNulls<Component>(3)
    private var rates = ClientPurseState.rates

    private fun priceTag(index: Int, price: Long): Component {
        if (rates != ClientPurseState.rates) {
            rates = ClientPurseState.rates
            tags.fill(null)
        }
        if (prices[index] == price) tags[index]?.let { return it }
        prices[index] = price
        return CurrencyTooltip.inline(price, rates, ChatFormatting.WHITE).also { tags[index] = it }
    }

    fun draw(client: Minecraft, graphics: DeskCanvas) {
        val hit = client.hitResult as? BlockHitResult ?: return
        if (hit.type != HitResult.Type.BLOCK) return
        val shop = client.level?.getBlockEntity(hit.blockPos) as? ShopEntity ?: return
        val count = shop.displayCount
        if (count == 0) return
        val font = client.font
        val key = if (shop.shopBlock.pawn) "gui.coinage.buying_base" else "gui.coinage.selling_base"
        val header = Component.translatable(key)
        val x = graphics.guiWidth() / 2
        val compact = PurseClient.config.compactHud
        val rowHeight = if (compact) 12 else 14
        val y = (graphics.guiHeight() / 2 - 27 - count * rowHeight).coerceAtLeast(4)
        val width = minOf(if (compact) 134 else 154, graphics.guiWidth() - 12)
        val left = x - width / 2
        val bottom = y + 14 + count * rowHeight
        graphics.fill(left, y, left + width, bottom, 0xE62C1F19.toInt())
        graphics.fill(left, y, left + width, y + 1, ShopTheme.GOLD_EDGE)
        graphics.fill(left, y + 1, left + width, y + 14, ShopTheme.HEADER)
        graphics.write(font, ShopTheme.fit(font, header.string, width - 10), left + 5, y + 4, ShopTheme.GOLD)
        for (i in 0 until count) {
            val offer = shop.displayOffer(i)
            val stack = offer.stack
            val price = if (offer.barter) Component.literal(offer.price.toString()) else priceTag(i, shop.displayBase(offer))
            val row = y + 16 + i * rowHeight
            val tag = if (font.width(price) <= width - 54) price else Component.literal("…")
            val end = left + width - font.width(tag) - 5 - if (offer.barter) 14 else 0
            graphics.model(stack, left + 10, row + 4, .75f)
            val name = Component.translatable("gui.coinage.order_quantity", stack.count, stack.hoverName)
            graphics.write(font, ShopTheme.fit(font, name.string, end - left - 22), left + 19, row, ShopTheme.INK)
            if (offer.barter) graphics.payment(font, offer.payment, offer.price, end, row)
            else graphics.write(font, tag.visualOrderText, end, row, ShopTheme.GOLD)
        }
    }
}

internal fun DeskCanvas.payment(font: Font, item: ItemStack, count: Long, x: Int, y: Int) {
    model(item, x + 6, y + 4, .75f)
    write(font, count.toString(), x + 14, y, ShopTheme.INK)
}
