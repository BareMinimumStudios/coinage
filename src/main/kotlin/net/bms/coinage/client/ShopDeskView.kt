package net.bms.coinage.client

import net.bms.coinage.ShopRole
import net.bms.coinage.description
import net.bms.coinage.client.ShopTheme.BRASS
import net.bms.coinage.client.ShopTheme.GOLD
import net.bms.coinage.client.ShopTheme.GOLD_EDGE
import net.bms.coinage.client.ShopTheme.INK
import net.bms.coinage.client.ShopTheme.MUTED
import net.bms.coinage.client.ShopTheme.SLOT_SHADE
import net.bms.coinage.client.ShopTheme.WOOD_DARK
import net.bms.coinage.client.ShopTheme.bevel
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.network.chat.Component

internal fun DeskCanvas.pricingLine(font: Font, left: Int, y: Int, dynamic: Boolean, page: String? = null) {
    val key = if (dynamic) "dynamic_coins" else "pricing_fixed"
    val color = if (dynamic) GOLD else INK
    val end = if (page == null) 167 else 159 - font.width(page)
    val text = ShopTheme.fit(font, Component.translatable("gui.coinage.$key").string, end - 25)
    val width = 13 + font.width(text)
    val x = if (page == null) (176 - width) / 2 else 9
    if (x > 16) fill(left + 9, y + 3, left + x - 6, y + 4, BRASS)
    if (x + width + 6 < end) fill(left + x + width + 6, y + 3, left + end, y + 4, BRASS)
    symbol(if (dynamic) ShopSymbol.MARKET else ShopSymbol.LOCK, left + x + 4, y + 4, color)
    write(font, text, left + x + 13, y, color)
    if (page != null) write(font, page, left + 167 - font.width(page), y, MUTED)
}

internal fun ShopDesk.draw(
    graphics: DeskCanvas, font: Font, left: Int, top: Int, finish: ShopTheme.Finish,
    activityOpen: Boolean, page: Component?, priceCoins: (Long) -> Component
) {
    fun label(key: String) = Component.translatable("gui.coinage.$key")
    fun center(text: String, x: Int, y: Int, width: Int, color: Int) {
        val shown = ShopTheme.fit(font, text, width)
        graphics.write(font, shown, left + x - font.width(shown) / 2, top + y, color)
    }
    if (!display) {
        graphics.fill(left + 8, top + 25, left + (if (stock) 86 else 105), top + 26, finish.grain)
        val caption = label(when (tab) {
            ShopTab.STOCK -> if (pawn) "payout_items" else "owner_stock"
            ShopTab.STAFF -> when (panel.status) {
                1 -> "staff_wait"
                2 -> "staff_signed"
                else -> "desk_staff"
            }
            ShopTab.HISTORY -> if (pawn) "purchase_log" else "desk_history"
            ShopTab.MARKET -> "market_status"
            else -> "desk_settings"
        })
        val shown = ShopTheme.fit(font, caption.string, if (stock) 76 else 90)
        graphics.fill(left + 7, top + 19, left + 12 + font.width(shown), top + 31, finish.body)
        graphics.write(font, shown, left + 8, top + 22, GOLD)
    }
    if (activityOpen) return
    when {
        tab == ShopTab.STAFF -> {
            val brown = 0xFF50301E.toInt()
            val paper = 0xFFEAD29D.toInt()
            val start = 35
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
            graphics.face(name, left + 34, top + 42, 14)
            center(name, 93, 42, 86, brown)
            if (!panel.owner || panel.status != 0) center(label("role_" + role.name.lowercase()).string, 88, 56, 110, brown)
            val terms = label("rights_" + role.name.lowercase())
            val configuring = panel.owner && panel.status == 0 && panel.payroll
            if (configuring) center(label("pay_prompt").string, 88, 74, 136, brown)
            else font.split(terms, 138).take(2).forEachIndexed { index, line ->
                graphics.write(font, line, left + 88 - font.width(line) / 2, top + 72 + 10 * index, brown)
            }
            if (!configuring) {
                center(panel.pay.description().string, 88, 92, 136, brown)
            }
            if (!panel.owner) return
            val x = left + 144
            val y = top + 108
            graphics.fill(x - 4, y - 3, x + 5, y + 4, 0xFF812D23.toInt())
            graphics.fill(x - 3, y - 4, x + 4, y + 5, 0xFF812D23.toInt())
            bevel(graphics, x - 3, y - 3, x + 4, y + 4, 0xFFAE3D24.toInt(), 0xFFEA7451.toInt(), 0xFF602013.toInt())
            graphics.fill(x - 1, y - 1, x + 2, y + 2, GOLD_EDGE)
        }
        display -> {
            bevel(graphics, left + 8, top + 21, left + 89, top + 99, finish.tray, SLOT_SHADE, finish.grain)
            counter()?.let { shop ->
                graphics.counterModel(shop, shopItem(shop), left + 48, top + 55, angle)
            }
            center(label("drag").string, 48, 88, 76, MUTED)
            if (panel.presentation.design.single) {
                if (!adjusting) center(label("one_product").string, 130, 25, 74, GOLD)
                center(label("single_hint").string, 130, 83, 74, MUTED)
                center(label("single_counter").string, 130, 95, 74, MUTED)
            } else center(label("pin_label").string, 130, 76, 74, GOLD)
            if (page != null) center(page.string, 48, 108, 46, MUTED)
        }
        tab == ShopTab.MARKET && panel.operator -> {
            bevel(graphics, left + 8, top + 36, left + 168, top + 94, finish.tray, SLOT_SHADE, finish.grain)
            val active = panel.approved && panel.enabled
            fun row(y: Int, key: String, value: String, color: Int) {
                val title = ShopTheme.fit(font, label(key).string, 80)
                graphics.write(font, title, left + 16, top + y, MUTED)
                val shown = ShopTheme.fit(font, value, 138 - font.width(title))
                graphics.write(font, shown, left + 160 - font.width(shown), top + y, color)
            }
            val state = when {
                active -> "market_dynamic"
                panel.approved -> "market_paused"
                else -> "market_fixed"
            }
            row(43, "market_coins", label(state).string, if (active) GOLD else INK)
            row(58, "market_barter", label("market_fixed").string, INK)
            graphics.fill(left + 15, top + 71, left + 161, top + 72, finish.rail)
            if (active) {
                val time = Component.translatable("gui.coinage.market_minutes", panel.resetMinutes)
                row(78, "market_reset", time.string, GOLD)
            } else {
                center(label(if (panel.enabled) "market_available" else "market_disabled").string, 88, 78, 142, MUTED)
            }
        }
        settings -> {
            bevel(graphics, left + 9, top + 36, left + 167, top + 119, finish.tray, SLOT_SHADE, finish.grain)
            val state = Component.translatable(if (automation) "options.on" else "options.off")
            center(Component.translatable("gui.coinage.owner_hoppers", state).string, 88, 64, 140, GOLD)
            center(label("settings_tip").string, 88, 104, 149, MUTED)
        }
        stock && !panel.owner -> {
            val role = panel.role ?: return
            center(label("role_" + role.name.lowercase()).string, 88, 95, 140, GOLD)
            center(label(if (canRead) "take_hint" else "insert_hint").string, 57, 113, 98, MUTED)
        }
        stock && panel.owner -> {
            val coins = priceCoins(balance)
            val caption = label(if (pawn) "balance_short" else "coin_balance").string
            if (!pawn) {
                val status = label(if (hasPayments) "item_payments" else "no_item_payments")
                graphics.write(font, ShopTheme.fit(font, status.string, 94), left + 9, top + 113,
                    if (hasPayments) GOLD else MUTED)
            }
            val amountWidth = font.width(coins)
            val space = if (pawn) 99 else 158
            val margin = font.width(caption) + 6
            val showLabel = margin + amountWidth <= space
            if (showLabel) graphics.write(font, caption, left + 9, top + 96, GOLD)
            if (amountWidth <= space) {
                val x = left + 9 + if (showLabel) margin else 0
                graphics.write(font, coins.visualOrderText, x, top + 96, GOLD)
            } else {
                graphics.write(font, ShopTheme.fit(font, balance.toString() + " b", space), left + 9, top + 96, INK)
            }
        }
    }
}

internal fun ShopDesk.contract(graphics: DeskCanvas, font: Font, left: Int, top: Int) {
    val role = panel.role ?: return
    val name = Minecraft.getInstance().player?.name?.string.orEmpty()
    val ink = 0xFF462B1B.toInt()
    val muted = 0xFF724329.toInt()
    val paper = 0xFFEBD5A4.toInt()
    val light = 0xFFFFEAB8.toInt()
    fun text(key: String, x: Int, y: Int, width: Int, color: Int = ink) {
        val label = Component.translatable("gui.coinage.$key").string
        graphics.write(font, ShopTheme.fit(font, label, width), left + x, top + y, color)
    }
    bevel(graphics, left + 9, top + 9, left + 167, top + 211, paper, light, BRASS)
    for (x in listOf(13, 162)) graphics.fill(left + x, top + 10, left + x + 1, top + 210, 0xFFC89862.toInt())
    for (y in listOf(5, 205)) {
        bevel(graphics, left + 5, top + y, left + 171, top + y + 10, 0xFFB58251.toInt(), light, WOOD_DARK)
        bevel(graphics, left + 9, top + y + 1, left + 167, top + y + 8, 0xFFDEB477.toInt(), light, BRASS)
    }
    text("contract", 23, 24, 127)
    graphics.fill(left + 22, top + 36, left + 154, top + 37, BRASS)
    bevel(graphics, left + 22, top + 43, left + 50, top + 71, muted, BRASS, light)
    graphics.face(name, left + 24, top + 45, 24)
    graphics.write(font, ShopTheme.fit(font, name, 96), left + 57, top + 48, ink)
    text("role_" + role.name.lowercase(), 57, 60, 96, muted)
    val rights = listOf("add_stock", "take_stock", "read_log", "edit_shop")
    val allowed = when (role) {
        ShopRole.CLERK -> 1
        ShopRole.STOCKKEEPER -> 3
        ShopRole.MANAGER -> 4
    }
    for ((index, key) in rights.withIndex()) {
        val y = 81 + index * 13
        val x = left + 24
        if (index < allowed) {
            for (i in 0..2) graphics.fill(x + i, top + y + 3 + i, x + i + 1, top + y + 5 + i, 0xFF3C5A2B.toInt())
            for (i in 1..5) graphics.fill(x + 2 + i, top + y + 5 - i, x + 3 + i, top + y + 7 - i, 0xFF3C5A2B.toInt())
        } else graphics.fill(x, top + y + 3, x + 7, top + y + 4, BRASS)
        text(key, 37, y, 118, if (index < allowed) ink else muted)
    }
    graphics.fill(left + 22, top + 133, left + 154, top + 134, BRASS)
    graphics.write(font, ShopTheme.fit(font, panel.pay.description().string, 126), left + 24, top + 140, ink)
    text(if (panel.pay.wage > 0 || panel.pay.percent > 0) "pay_condition" else "duration", 24, 152, 126, muted)
    text(if (panel.pay.wage > 0 || panel.pay.percent > 0) "pay_funds" else "sign_hint", 24, 168, 126, muted)
    graphics.waxSeal(left + 143, top + 24)
}

internal fun DeskCanvas.waxSeal(sealX: Int, sealY: Int) {
    val light = 0xFFFFEAB8.toInt()
    for (i in -8..8) {
        val radius = kotlin.math.sqrt((72 - i * i).toDouble()).toInt()
        fill(sealX - radius, sealY + i, sealX + radius + 1, sealY + i + 1, 0xFF842719.toInt())
    }
    bevel(this, sealX - 5, sealY - 5, sealX + 6, sealY + 6, 0xFFB84629.toInt(), 0xFFFF8D5A.toInt(), 0xFF5E1E17.toInt())
    fill(sealX - 2, sealY - 3, sealX + 3, sealY + 4, GOLD_EDGE)
    fill(sealX - 1, sealY - 2, sealX + 1, sealY + 2, light)
}
