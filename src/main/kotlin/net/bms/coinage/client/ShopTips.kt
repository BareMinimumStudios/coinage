package net.bms.coinage.client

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
            val visible = lore.filter { line ->
                val key = (line.contents as? TranslatableContents)?.key
                if (key in pricing) {
                    details.add(line)
                    false
                } else true
            }
            val status = stock.copy().withColor(if (soldOut) 0xFF9086 else 0xB7DFAB)
            val hint = Component.translatable("gui.coinage.offer_details",
                Component.literal("Shift").withColor(0xFFD494)).withColor(0xD0BFB0)
            fun preview(extra: List<Component>) = stack.copy().apply {
                set(DataComponents.LORE, menuLore(listOf(status) + extra, visible))
            }
            expanded = preview(details)
            compact = if (details.isEmpty()) expanded else preview(listOf(hint))
        }
        return if (PurseDraw.shiftDown()) expanded else compact
    }

    companion object {
        fun hint(title: Component, detail: Component) = Tooltip.create(
            title.copy().withColor(0xFFD494).append("\n").append(detail.copy().withColor(0xE1C7AF))
        )

        private val pricing = setOf("gui.coinage.pricing_fixed", "gui.coinage.pricing_dynamic",
            "gui.coinage.market_limits", "gui.coinage.base_price", "gui.coinage.market_reset_minutes")
    }
}
