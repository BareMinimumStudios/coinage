package net.bms.coinage.client

import net.bms.coinage.ShopTrade
import net.minecraft.client.gui.Font
import net.bms.coinage.menuLore
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.world.item.ItemStack

/** Only collapse Coinage's pricing rows. Keep item lore, pouch contents and other mods' data. */
internal class ShopTips {
    private var source = ItemStack.EMPTY
    private var compact = ItemStack.EMPTY
    private var expanded = ItemStack.EMPTY

    fun offer(stack: ItemStack, stock: Component, soldOut: Boolean): ItemStack {
        if (stack !== source) {
            source = stack
            val lore = stack.get(DataComponents.LORE)?.lines().orEmpty()
            val details = mutableListOf<Component>()
            val summary = mutableListOf<Component>()
            val visible = lore.filter { line ->
                val key = (line.contents as? TranslatableContents)?.key
                if (key in totals && summary.isEmpty()) {
                    summary.add(line)
                    false
                } else if (key in pricing && details.size < 5) {
                    details.add(line)
                    false
                } else true
            }
            val status = stock.copy().withColor(if (soldOut) 0xFF9086 else 0xB7DFAB)
            val hint = Component.translatable("gui.coinage.offer_details",
                Component.literal("Shift").withColor(0xFFD494)).withColor(0xD0BFB0)
            fun preview(extra: List<Component>) = stack.copy().apply {
                set(DataComponents.LORE, menuLore(summary + status + extra, visible))
            }
            expanded = preview(details)
            compact = if (details.isEmpty()) expanded else preview(listOf(hint))
        }
        return if (PurseDraw.shiftDown()) expanded else compact
    }

    companion object {
        fun hint(title: Component, detail: Component) = Tooltip.create(
            title.copy().withColor(0xFFD494).append("\n").append(detail.copy().withColor(ShopTheme.MUTED and 0xFFFFFF))
        )

        fun stockLine(font: Font, width: Int, label: String, units: Int, pawn: Boolean): String {
            if (font.width(label) <= width) return label
            val key = when {
                units == ShopTrade.UNLIMITED -> "unlimited_brief"
                units == 0 -> if (pawn) "paused_brief" else "stock_sold_out"
                pawn -> "buy_brief"
                else -> "stock_brief"
            }
            val brief = Component.translatable("gui.coinage.$key", units).string
            return if (units > 0 && font.width(brief) > width) units.toString()
                else ShopTheme.fit(font, brief, width)
        }

        fun movement(stack: ItemStack): Int {
            val rows = stack.get(DataComponents.LORE)?.lines() ?: return 0
            if (rows.none { (it.contents as? TranslatableContents)?.key == "gui.coinage.pricing_dynamic" }) return 0
            val base = rows.lastOrNull { (it.contents as? TranslatableContents)?.key == "gui.coinage.base_price" }
            return when ((base?.siblings?.lastOrNull()?.contents as? TranslatableContents)?.key) {
                "gui.coinage.market_up" -> 1
                "gui.coinage.market_down" -> -1
                else -> 0
            }
        }

        private val totals = setOf("gui.coinage.price_cost", "gui.coinage.price_paid",
            "gui.coinage.payment_item", "gui.coinage.receive_item")
        private val pricing = setOf("gui.coinage.pricing_fixed", "gui.coinage.pricing_dynamic",
            "gui.coinage.market_limits", "gui.coinage.base_price", "gui.coinage.market_reset_minutes")
    }
}
