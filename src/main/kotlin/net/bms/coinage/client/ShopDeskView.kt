package net.bms.coinage.client

import kotlin.math.roundToInt
import net.bms.coinage.client.ShopTheme.BRASS
import net.bms.coinage.client.ShopTheme.GOLD
import net.bms.coinage.client.ShopTheme.GOLD_EDGE
import net.bms.coinage.client.ShopTheme.MUTED
import net.bms.coinage.client.ShopTheme.SLOT_SHADE
import net.bms.coinage.client.ShopTheme.WOOD_DARK
import net.bms.coinage.client.ShopTheme.bevel
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.network.chat.Component

internal fun ShopDesk.draw(
    graphics: DeskCanvas, font: Font, left: Int, top: Int, finish: ShopTheme.Finish,
    ownerView: Boolean, activityOpen: Boolean, page: Component?, priceCoins: (Long) -> Component
) {
    fun label(key: String) = Component.translatable("gui.coinage.$key")
    fun center(text: String, x: Int, y: Int, width: Int, color: Int) {
        val shown = ShopTheme.fit(font, text, width)
        graphics.write(font, shown, left + x - font.width(shown) / 2, top + y, color)
    }
    if (ownerView) {
        graphics.fill(left + 8, top + 25, left + 105, top + 26, finish.grain)
        val caption = label(when (tab) {
            ShopTab.STOCK -> "stock_label"
            ShopTab.DISPLAY -> "desk_display"
            ShopTab.STAFF -> "desk_staff"
            ShopTab.HISTORY -> "desk_history"
            else -> "desk_settings"
        })
        val shown = ShopTheme.fit(font, caption.string, 90)
        graphics.fill(left + 7, top + 19, left + 12 + font.width(shown), top + 31, finish.body)
        graphics.write(font, shown, left + 8, top + 22, GOLD)
    }
    if (activityOpen) return
    when {
        pending || tab == ShopTab.STAFF -> {
            val brown = 0xFF50301E.toInt()
            val paper = 0xFFEAD29D.toInt()
            val start = if (pending) 21 else 35
            bevel(graphics, left + 10, top + start, left + 166, top + 122, paper, 0xFFFFEDB5.toInt(), BRASS)
            for (y in listOf(start, 119)) {
                bevel(graphics, left + 8, top + y, left + 168, top + y + 4, 0xFFC8995F.toInt(), 0xFFFFE7AB.toInt(), WOOD_DARK)
            }
            if (panel.owner && panel.choices == 0) {
                font.split(label("staff_none"), 129).forEachIndexed { index, line ->
                    graphics.write(font, line, left + 22, top + 60 + index * 10, brown)
                }
                return
            }
            val role = if (panel.owner) panel.job else panel.role ?: return
            val name = if (panel.owner) panel.name else Minecraft.getInstance().player?.name?.string.orEmpty()
            if (pending) center(label("job_offer").string, 88, 28, 120, brown)
            graphics.model(face(name), left + 41, top + 49, 1.15f)
            center(name, 93, 42, 86, brown)
            if (!panel.owner || panel.status != 0) center(label("role_" + role.name.lowercase()).string, 88, 56, 110, brown)
            val terms = label("rights_" + role.name.lowercase())
            font.split(terms, 138).take(2).forEachIndexed { index, line ->
                graphics.write(font, line, left + 88 - font.width(line) / 2, top + 72 + 10 * index, brown)
            }
            val status = when {
                !panel.owner || panel.status == 0 -> "contract_terms"
                panel.status == 1 -> "staff_wait"
                else -> "staff_signed"
            }
            center(label(status).string, 88, 92, 128, brown)
            val x = left + 144
            val y = top + 108
            graphics.fill(x - 4, y - 3, x + 5, y + 4, 0xFF812D23.toInt())
            graphics.fill(x - 3, y - 4, x + 4, y + 5, 0xFF812D23.toInt())
            bevel(graphics, x - 3, y - 3, x + 4, y + 4, 0xFFAE3D24.toInt(), 0xFFEA7451.toInt(), 0xFF602013.toInt())
            graphics.fill(x - 1, y - 1, x + 2, y + 2, GOLD_EDGE)
        }
        display -> {
            bevel(graphics, left + 10, top + 36, left + 81, top + 98, finish.tray, SLOT_SHADE, finish.grain)
            center(label("preview_label").string, 45, 41, 64, GOLD)
            val shop = counter()
            if (shop != null) {
                val counter = layout
                counter.update(shop, 0f)
                graphics.model(shopItem(shop), left + 45, top + 79, 2.05f)
                for (index in 0 until counter.count) {
                    val x = left + 45 + (counter.offset(index) * 54).roundToInt()
                    val y = top + 59 - (counter.lift * 42).roundToInt()
                    graphics.model(shop.displayItem(index), x, y)
                }
            }
            center(label("pin_label").string, 132, 88, 78, GOLD)
            if (page != null) center(page.string, 48, 108, 46, MUTED)
        }
        settings -> {
            bevel(graphics, left + 9, top + 38, left + 167, top + 111, finish.tray, SLOT_SHADE, finish.grain)
            center(label("desk_automation").string, 88, 47, 140, GOLD)
            center(label("settings_tip").string, 88, 91, 149, MUTED)
        }
        stock && !panel.owner -> {
            val role = panel.role ?: return
            center(label("role_" + role.name.lowercase()).string, 88, 95, 140, GOLD)
            center(label(if (canRead) "take_hint" else "insert_hint").string, 57, 113, 98, MUTED)
        }
        stock && panel.owner -> {
            val coins = priceCoins(balance)
            if (finish == ShopTheme.Finish.WALNUT) center(label("balance_short").string, 46, 93, 78, GOLD)
            val width = font.width(coins)
            if (width <= 77) graphics.write(font, coins.visualOrderText, left + 46 - width / 2, top + (if (finish == ShopTheme.Finish.WALNUT) 104 else 95), GOLD)
        }
    }
}
