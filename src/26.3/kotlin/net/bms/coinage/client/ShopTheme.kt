package net.bms.coinage.client

import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack

internal object ShopTheme {
    const val OUTLINE = 0xFF201510.toInt()
    const val BACKGROUND = 0xFF51392B.toInt()
    const val HEADER = 0xFF3C291F.toInt()
    const val PANEL = 0xFF432F25.toInt()
    const val SLOT = 0xFF38271F.toInt()
    const val SLOT_SHADE = 0xFF251812.toInt()
    const val SLOT_EDGE = 0xFF2D1D16.toInt()
    const val WOOD_LIGHT = 0xFF8D6549.toInt()
    const val WOOD_DARK = 0xFF2B1B14.toInt()
    const val BUTTON = 0xFF644635.toInt()
    const val BRASS = 0xFFA97942.toInt()
    const val BORDER = 0xFF6E5040.toInt()
    const val HOVER = 0xFF513A2E.toInt()
    const val GOLD_EDGE = 0xFFD7A257.toInt()
    const val ERROR = 0xFFFF8A80.toInt()
    const val SUCCESS = 0xFF9CDA96.toInt()
    const val INK = 0xFFFFF0DD.toInt()
    const val GOLD = 0xFFFFD494.toInt()
    const val MUTED = 0xFFD0B6A5.toInt()

    enum class Finish(
        val rail: Int, val grain: Int, val tray: Int, val face: Int,
        val body: Int, val header: Int, val slot: Int
    ) {
        WALNUT(0xFF805736.toInt(), 0xFF9B7149.toInt(), 0xFF322119.toInt(), 0xFF513629.toInt(),
            BACKGROUND, HEADER, SLOT),
        EBONY(0xFF624238.toInt(), 0xFF8C6454.toInt(), 0xFF281C20.toInt(), 0xFF453039.toInt(),
            BACKGROUND, HEADER, SLOT)
    }

    fun finish(pawn: Boolean) = if (pawn) Finish.EBONY else Finish.WALNUT

    fun fit(font: Font, text: String, width: Int): String {
        if (font.width(text) <= width) return text
        val ellipsis = "…"
        return font.plainSubstrByWidth(text, (width - font.width(ellipsis)).coerceAtLeast(0)) + ellipsis
    }

    fun directionBadge(graphics: GuiGraphicsExtractor, font: Font, right: Int, top: Int, finish: Finish, pawn: Boolean): Int {
        val key = if (pawn) "gui.coinage.shop_buys_items" else "gui.coinage.shop_sells_items"
        val label = fit(font, Component.translatable(key).string, 72)
        val left = right - font.width(label) - 8
        bevel(graphics, left, top, right, top + 11, finish.face, WOOD_DARK, finish.grain)
        graphics.text(font, label, left + 4, top + 2, GOLD, false)
        return left
    }

    fun shopRails(graphics: GuiGraphicsExtractor, left: Int, top: Int, width: Int, height: Int, finish: Finish, compact: Boolean = false) {
        val right = left + width
        val bottom = top + height
        bevel(graphics, left + 2, top + 4, left + 6, bottom - 4, finish.rail, finish.grain, WOOD_DARK)
        bevel(graphics, right - 6, top + 4, right - 2, bottom - 4, finish.rail, finish.grain, WOOD_DARK)
        val railTop = if (compact) top + 214 else bottom - 7
        bevel(graphics, left + 2, railTop, right - 2, bottom - 2, finish.rail, finish.grain, WOOD_DARK)
        for (x in listOf(left + 3, right - 6)) {
            bevel(graphics, x - 1, top + 3, x + 3, top + 7, BRASS, GOLD_EDGE, WOOD_DARK)
            graphics.fill(x, top + 4, x + 2, top + 5, finish.header)
        }
        for (offset in 24 until height - 14 step 29) {
            graphics.fill(left + 4, top + offset, left + 5, top + offset + 9, finish.grain)
            graphics.fill(right - 5, top + offset + 7, right - 4, top + offset + 16, WOOD_DARK)
        }
        graphics.fill(left + 4, bottom - 5, left + 6, bottom - 3, BRASS)
        graphics.fill(right - 6, bottom - 5, right - 4, bottom - 3, BRASS)
    }

    fun frame(graphics: GuiGraphicsExtractor, left: Int, top: Int, width: Int, height: Int, finish: Finish) {
        graphics.fill(left + 1, top, left + width - 1, top + height, OUTLINE)
        graphics.fill(left, top + 1, left + width, top + height - 1, OUTLINE)
        bevel(graphics, left + 1, top + 1, left + width - 1, top + height - 1,
            finish.body, finish.grain, WOOD_DARK)
        graphics.fill(left + 3, top + 3, left + width - 3, top + 16, finish.header)
        graphics.fill(left + 3, top + 3, left + width - 3, top + 4, BRASS)
        graphics.fill(left + 3, top + 16, left + width - 3, top + 17, WOOD_DARK)
    }

    fun bevel(
        graphics: GuiGraphicsExtractor, left: Int, top: Int, right: Int, bottom: Int,
        face: Int, upperEdge: Int, lowerEdge: Int
    ) {
        graphics.fill(left, top, right, bottom, face)
        graphics.fill(left, top, right - 1, top + 1, upperEdge)
        graphics.fill(left, top + 1, left + 1, bottom - 1, upperEdge)
        graphics.fill(right - 1, top + 1, right, bottom, lowerEdge)
        graphics.fill(left + 1, bottom - 1, right - 1, bottom, lowerEdge)
    }

    class Control(
        private val font: Font, x: Int, y: Int, width: Int, height: Int, label: Component,
        private val primary: Boolean, private val finish: () -> Finish, action: () -> Unit
    ) :
        Button(x, y, width, height, label, { action() }, DEFAULT_NARRATION) {
        var showIconName = false
        var icon = ItemStack.EMPTY
        var tab: ShopTab? = null
        var chosen = false
        var symbol: ShopSymbol? = null
        var enabledIndicator: Boolean? = null

        override fun extractContents(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
            val finish = finish()
            val highlighted = active && isHoveredOrFocused
            val primary = chosen || (this.primary && active)
            val edge = when {
                highlighted || primary -> GOLD_EDGE
                active -> finish.grain
                else -> BORDER
            }
            val fill = when {
                !active -> finish.body
                highlighted -> HOVER
                chosen -> finish.rail
                primary -> HOVER
                else -> finish.face
            }
            bevel(graphics, x, y, x + width, y + height, fill, edge, WOOD_DARK)
            tab?.let {
                graphics.fill(x + width - 2, y + 1, x + width, y + height - 1, if (chosen) finish.body else finish.rail)
                if (chosen) graphics.fill(x, y + 1, x + 2, y + height - 1, GOLD_EDGE)
                graphics.tabGlyph(it, x + 5, y + 4, chosen || highlighted)
                return
            }
            symbol?.let {
                val tint = if (!active) MUTED else if (it == ShopSymbol.TRASH) 0xFFFF8585.toInt() else GOLD
                graphics.symbol(it, x + width / 2, y + height / 2, tint)
                return
            }
            if (!icon.isEmpty) {
                if (chosen) {
                    graphics.fill(x, y + 1, x + 2, y + height - 1, GOLD_EDGE)
                    graphics.fill(x + width - 2, y + 2, x + width, y + height - 2, GOLD_EDGE)
                }
                if (showIconName) graphics.item(icon, x + 3, y + (height - 16) / 2)
                else graphics.model(icon, x + width / 2, y + height / 2, if (height < 18) .75f else 1f)
                enabledIndicator?.let {
                    val right = x + width - 2
                    val bottom = y + height - 2
                    graphics.fill(right - 6, bottom - 6, right, bottom, WOOD_DARK)
                    graphics.fill(right - 5, bottom - 5, right - 1, bottom - 1,
                        if (it) 0xFF99DF77.toInt() else 0xFFEA7869.toInt())
                }
                if (showIconName) graphics.text(font, fit(font, message.string, width - 26), x + 22, y + 6, INK, false)
                return
            }
            val shown = if (font.width(message) <= width - 4) message
                else Component.literal(fit(font, message.string, width - 4))
            val color = if (!active) MUTED else if (primary) GOLD else INK
            graphics.text(font, shown, x + (width - font.width(shown)) / 2, y + (height - font.lineHeight + 2) / 2, color, false)
        }
    }

}
