package net.bms.coinage.client

import kotlin.math.roundToInt
import net.bms.coinage.ClientPurseState
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.ShopEditorData
import net.bms.coinage.ShopTrade
import net.bms.coinage.client.ShopTheme.BORDER
import net.bms.coinage.client.ShopTheme.BRASS
import net.bms.coinage.client.ShopTheme.ERROR
import net.bms.coinage.client.ShopTheme.GOLD
import net.bms.coinage.client.ShopTheme.GOLD_EDGE
import net.bms.coinage.client.ShopTheme.HOVER
import net.bms.coinage.client.ShopTheme.INK
import net.bms.coinage.client.ShopTheme.MUTED
import net.bms.coinage.client.ShopTheme.SLOT
import net.bms.coinage.client.ShopTheme.SLOT_SHADE
import net.bms.coinage.client.ShopTheme.SUCCESS
import net.bms.coinage.client.ShopTheme.WOOD_DARK
import net.bms.coinage.client.ShopTheme.bevel
import net.bms.coinage.client.ShopTheme.frame
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.AbstractWidget
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.anti_ad.mc.ipn.api.IPNIgnore

@IPNIgnore
internal class CoinageShopScreen(menu: ShopClientMenu, inventory: Inventory, title: Component) :
    AbstractContainerScreen<ShopClientMenu>(menu, inventory, title, 176, 222) {
    init {
        inventoryLabelY = imageHeight - 94
    }

    private lateinit var less: ShopTheme.Control
    private lateinit var more: ShopTheme.Control
    private var completed = false
    private lateinit var one: ShopTheme.Control
    private lateinit var stack: ShopTheme.Control
    private lateinit var maximum: ShopTheme.Control
    private lateinit var confirm: Button
    private lateinit var back: Button
    private lateinit var history: Button
    private lateinit var desk: ShopDesk
    private lateinit var earlier: Button
    private lateinit var later: Button
    private var activityPage = 0
    private val ownerView get() = ShopEditorData.isStockView(menu.slots[53].item)
    private lateinit var manage: Button
    private lateinit var tools: ShopTheme.Control
    private lateinit var hoppers: ShopTheme.Control
    private lateinit var collect: Button
    private lateinit var refund: Button
    private lateinit var fundCoins: Button
    private lateinit var fundPurse: Button
    private lateinit var help: Button
    private var ownerHelp = false
    private lateinit var previousOffers: Button
    private lateinit var nextOffers: Button
    private var scrollGrabOffset: Double? = null
    private var requestedPage = -1
    private val pageLabel get() = menu.slots[48].item.hoverName
    private val pageArguments get() = (pageLabel.contents as? TranslatableContents)
        ?.takeIf { it.key == "gui.coinage.shop_page" }?.args
    private val pageCount get() = pageArguments?.getOrNull(1)?.toString()?.toIntOrNull()?.coerceAtLeast(1) ?: 1
    private val currentPage get() = (pageArguments?.getOrNull(0)?.toString()?.toIntOrNull() ?: 1) - 1
    private val offerScrollbar get() = browsing && pageCount > 1
    private val thumbHeight get() = (SCROLL_HEIGHT / pageCount).coerceAtLeast(12)
    private val thumbOffset get() = (currentPage.toDouble() / (pageCount - 1) * (SCROLL_HEIGHT - thumbHeight)).roundToInt()

    private var priceColumn = 0
    private var offerRows = emptyList<OfferRow>()

    private val activityOpen get() = ShopEditorData.isActivityOpen(menu.slots[51].item)
    private val selected get() = menu.slots[36].item
    private val ordering get() = !ownerView && !activityOpen && !selected.isEmpty
    private val paneOpen get() = ordering || activityOpen
    private val contractOpen get() = desk.pending && !paneOpen && !ownerView
    private val browsing get() = !ownerView && !paneOpen && !desk.pending
    private val pawn get() = ShopEditorData.isPawnShop(menu.slots[53].item)
    private val finish = ShopTheme.Finish.WALNUT
    private val activityCount get() = (36..44).count { !menu.slots[it].item.isEmpty }
        .takeIf { !menu.slots[36].item.isEmpty } ?: 0
    private val lastActivityPage get() = ((activityCount - 1).coerceAtLeast(0)) / 3
    private val canManage get() = ShopEditorData.canManage(menu.slots[53].item)

    override fun init() {
        super.init()
        // At high GUI scales the injected sorting filter can sit above the viewport.
        children().filterIsInstance<AbstractWidget>().filter { it.y < 0 &&
            it.javaClass.name.startsWith("com.nemonotfound.nemos.inventory.sorting.")
        }.forEach { it.visible = false }
        if (ShopClient.reserveSearchBar) topPos = minOf(topPos, (height - imageHeight - 22).coerceAtLeast(0))
        less = button("gui.coinage.order_less", 8, 55, 16, 14) { click(37) }
        one = button("gui.coinage.order_one_short", 26, 55, 40, 14) { click(38) }
        stack = button("gui.coinage.order_stack_short", 68, 55, 40, 14) { click(39) }
        maximum = button("gui.coinage.order_max_short", 110, 55, 40, 14) { click(40) }
        more = button("gui.coinage.order_more", 152, 55, 16, 14) { click(41) }
        less.setTooltip(Tooltip.create(Component.translatable("gui.coinage.order_reduce")))
        more.setTooltip(Tooltip.create(Component.translatable("gui.coinage.order_increase")))
        one.setTooltip(Tooltip.create(Component.translatable("gui.coinage.quantity_one")))
        stack.setTooltip(Tooltip.create(Component.translatable("gui.coinage.quantity_stack")))
        maximum.setTooltip(Tooltip.create(Component.translatable("gui.coinage.quantity_max")))
        back = button("gui.back", 34, 91, 52, 15) { click(44) }
        confirm = button("gui.coinage.confirm_purchase_short", 90, 91, 52, 15) { click(42) }
        history = button("gui.coinage.recent_activity", 27, 109, 59, 15) { click(51) }
        val previousDesk = if (::desk.isInitialized) desk else null
        desk = ShopDesk(menu, ::click, {
            Minecraft.getInstance().gui.setScreen(ShopEditScreen(this))
        }, ::button)
        previousDesk?.let(desk::restore)
        scrollGrabOffset = null
        manage = button("gui.coinage.shop_manage", 90, 108, 59, 16) {
            ownerHelp = false
            click(47)
        }
        tools = button("gui.coinage.shop_tools", 28, 41, 120, 16) {
            Minecraft.getInstance().gui.setScreen(ShopToolsScreen(this, pawn))
        }
        hoppers = button("gui.coinage.owner_hoppers", 77, 76, 22, 22) { click(45) }.apply { icon = ItemStack(Items.HOPPER) }
        refund = button("gui.coinage.withdraw_funds", 118, 110, 50, 14) { click(49, 1) }
        refund.setTooltip(ShopTips.hint(refund.message, Component.translatable("gui.coinage.withdraw_funds_hint")))
        collect = button("gui.coinage.owner_collect", 89, 93, 70, 12) { click(49) }
        fundCoins = button("gui.coinage.owner_fund_coins", 8, 110, 50, 14) { click(50) }
        fundCoins.setTooltip(ShopTips.hint(fundCoins.message, Component.translatable("gui.coinage.owner_fund_coins_hint")))
        fundPurse = button("gui.coinage.owner_fund_purse", 63, 110, 50, 14) { click(50, 1) }
        fundPurse.setTooltip(ShopTips.hint(fundPurse.message, Component.translatable("gui.coinage.owner_fund_purse_hint")))
        help = button("gui.coinage.owner_help", 90, 19, 16, 13) {
            ownerHelp = !ownerHelp
            refreshButtons()
        }
        previousOffers = button("gui.coinage.recent_later", 8, 108, 16, 16) { click(46) }
        nextOffers = button("gui.coinage.recent_earlier", 152, 108, 16, 16) { click(52) }
        previousOffers.setTooltip(Tooltip.create(Component.translatable("gui.coinage.owner_prev_page")))
        nextOffers.setTooltip(Tooltip.create(Component.translatable("gui.coinage.owner_next_page")))
        offerRows = (0 until ShopTrade.OFFERS_PER_PAGE).map { index ->
            addRenderableWidget(OfferRow(index, leftPos + 8, topPos + 18 + index * 26))
        }
        earlier = button("gui.coinage.recent_earlier", 152, 110, 16, 14) { moveActivityPage(1) }
        later = button("gui.coinage.recent_later", 8, 110, 16, 14) { moveActivityPage(-1) }
        earlier.setTooltip(Tooltip.create(Component.translatable("gui.coinage.older_trades")))
        later.setTooltip(Tooltip.create(Component.translatable("gui.coinage.newer_trades")))
        refreshButtons()
    }

    private fun moveActivityPage(direction: Int) {
        activityPage = (activityPage + direction).coerceIn(0, lastActivityPage)
        refreshButtons()
    }

    private fun button(key: String, x: Int, y: Int, w: Int, h: Int, action: () -> Unit): ShopTheme.Control =
        addRenderableWidget(ShopTheme.Control(font, leftPos + x, topPos + y, w, h, Component.translatable(key),
            key == "gui.coinage.confirm_purchase_short", { finish }, action))

    private fun click(index: Int, button: Int = 0) {
        if (!menu.carried.isEmpty) return
        // Send the server slot action without predicting a pickup of a shop control.
        ShopScreenClick.send(menu, index, button)
    }

    override fun containerTick() {
        super.containerTick()
        refreshButtons()
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontal: Double, vertical: Double): Boolean {
        if (PursePopupClient.active(this) != null) return true
        if (vertical != 0.0 && (activityOpen || (ownerView && desk.display)) &&
            mouseX >= leftPos + 8 && mouseX < leftPos + 168 &&
            mouseY >= topPos + 35 && mouseY < topPos + 124) {
            if (activityOpen) moveActivityPage(if (vertical > 0) -1 else 1)
            else if (previousOffers.visible) click(if (vertical > 0) 46 else 52)
            return true
        }
        if (offerScrollbar && vertical != 0.0 &&
            mouseX >= leftPos + 8 && mouseX < leftPos + 168 &&
            mouseY >= topPos + SCROLL_TOP && mouseY < topPos + SCROLL_TOP + SCROLL_HEIGHT) {
            click(if (vertical > 0) 46 else 52)
            return true
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical)
    }

    private fun grabScrollbar(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (button != 0 || !offerScrollbar || !menu.carried.isEmpty ||
            mouseX < leftPos + SCROLL_X || mouseX >= leftPos + 168) return false
        val relativeY = mouseY - topPos - SCROLL_TOP
        if (relativeY < 0 || relativeY >= SCROLL_HEIGHT) return false
        val offset = relativeY - thumbOffset
        scrollGrabOffset = if (offset >= 0 && offset < thumbHeight) offset else thumbHeight / 2.0
        requestedPage = currentPage
        dragScrollbar(mouseY, button)
        return true
    }

    private fun dragScrollbar(mouseY: Double, button: Int): Boolean {
        val grab = scrollGrabOffset ?: return false
        if (button != 0) return false
        if (offerScrollbar && menu.carried.isEmpty) {
            val travel = SCROLL_HEIGHT - thumbHeight
            val fraction = ((mouseY - topPos - SCROLL_TOP - grab) / travel).coerceIn(0.0, 1.0)
            val page = (fraction * (pageCount - 1)).roundToInt()
            if (page != requestedPage) {
                Minecraft.getInstance().connection?.send(ServerboundContainerButtonClickPacket(menu.containerId, page))
                requestedPage = page
            }
        }
        return true
    }

    private fun releaseScrollbar(button: Int): Boolean {
        if (button != 0 || scrollGrabOffset == null) return false
        scrollGrabOffset = null
        return true
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean =
        desk.grab(event.x() - leftPos, event.y() - topPos, event.button() - 1) ||
        grabScrollbar(event.x(), event.y(), event.button() - 1) || super.mouseClicked(event, doubleClick)

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean =
        desk.rotate(dragX, event.button() - 1) || dragScrollbar(event.y(), event.button() - 1) || super.mouseDragged(event, dragX, dragY)

    override fun mouseReleased(event: MouseButtonEvent): Boolean =
        desk.release(event.button() - 1) || releaseScrollbar(event.button() - 1) || super.mouseReleased(event)

    private fun refreshButtons() {
        desk.refresh(ownerView, !ownerView && !paneOpen, activityOpen)
        val open = ordering
        priceColumn = 24
        for (row in offerRows) {
            row.refresh()
            if (row.visible) priceColumn = maxOf(priceColumn, row.priceWidth)
        }
        previousOffers.visible = (browsing || (ownerView && desk.display)) && (!menu.slots[46].item.isEmpty || !menu.slots[52].item.isEmpty)
        nextOffers.visible = previousOffers.visible
        previousOffers.setY(topPos + if (ownerView) 106 else 109)
        nextOffers.setY(topPos + if (ownerView) 106 else 109)
        nextOffers.setX(leftPos + if (ownerView) 73 else 152)
        previousOffers.setHeight(if (ownerView) 12 else 15)
        nextOffers.setHeight(if (ownerView) 12 else 15)
        previousOffers.active = !menu.slots[46].item.isEmpty
        nextOffers.active = !menu.slots[52].item.isEmpty
        for (button in listOf(less, one, stack, maximum, more, confirm, back)) button.visible = open
        val order = menu.slots[42].item
        val batches = menu.slots[37].item.count
        less.active = batches > 1
        more.active = batches < ShopTrade.MAX_BATCHES
        val success = open && menu.slots[43].item.hoverName.style.color == SUCCESS_STYLE
        if (success && !completed && PurseClient.config.tradeSound) {
            Minecraft.getInstance().player?.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, .25f, 1.45f)
        }
        completed = success
        val selectedSlot = ShopEditorData.previewQuantitySlot(order)
        one.chosen = selectedSlot == 38
        stack.chosen = selectedSlot == 39
        maximum.chosen = selectedSlot == 40
        confirm.active = open && !order.isEmpty
        confirm.message = Component.translatable(if (pawn) "gui.coinage.confirm_sale_short" else "gui.coinage.confirm_purchase_short")
        confirm.setTooltip(if (!confirm.active) null else {
            val total = ShopEditorData.previewTotal(order)
            val units = ShopEditorData.previewUnits(order)
            val payment = ShopEditorData.paymentName(order)
            val color = if (pawn) ChatFormatting.GREEN else ChatFormatting.RED
            val amount = if (payment == null) CurrencyTooltip.inline(total, ClientPurseState.rates, color)
                else Component.literal("$total × $payment").withStyle(color)
            val summary = Component.translatable(if (units == 1) "gui.coinage.single_summary" else "gui.coinage.order_summary",
                units, amount)
            ShopTips.hint(confirm.message, if (payment == null) summary
                else paymentHint(summary, ShopEditorData.paymentIcon(order), total))
        })
        history.visible = canManage && desk.canRead && !ownerView && !ordering
        history.message = Component.translatable(if (activityOpen) "gui.coinage.back_to_offers" else "gui.coinage.recent_activity")
        manage.visible = canManage && !ordering
        manage.setX(leftPos + when {
            ownerView && desk.display -> 130
            ownerView -> 110
            !desk.canRead -> 58
            else -> 90
        })
        manage.setY(topPos + if (ownerView && desk.display) 112 else if (ownerView) 19 else 109)
        manage.width = if (ownerView && desk.display) 39 else if (ownerView) 58 else 59
        manage.setHeight(if (ownerView) 13 else 15)
        manage.message = Component.translatable(if (ownerView) "gui.coinage.back_to_offers" else "gui.coinage.shop_manage")
        if (!ownerView || !desk.stock) ownerHelp = false
        menu.canTakeStock = desk.canRead
        menu.stockOpen = ownerView && desk.stock && !activityOpen && !ownerHelp
        tools.visible = ownerView && desk.settings
        hoppers.visible = tools.visible
        collect.visible = ownerView && desk.panel.owner && desk.stock
        help.visible = ownerView && desk.stock
        fundCoins.visible = collect.visible && pawn
        fundPurse.visible = fundCoins.visible
        refund.visible = fundCoins.visible
        if (ownerView) {
            collect.setX(leftPos + if (pawn) 113 else 108)
            collect.setY(topPos + if (pawn) 93 else 110)
            collect.width = if (pawn) 55 else 60
            collect.setHeight(14)
            val data = menu.slots[53].item
            val hoppersOn = ShopEditorData.isAutomationEnabled(data)
            hoppers.message = Component.translatable("gui.coinage.owner_hoppers",
                Component.translatable(if (hoppersOn) "options.on" else "options.off"))
            hoppers.enabledIndicator = hoppersOn
            hoppers.setTooltip(ShopTips.hint(hoppers.message, menu.slots[45].item.hoverName))
            val coins = ShopEditorData.storedCoins(data)
            refund.active = coins > 0L
            collect.active = (!pawn && coins > 0L) || ShopEditorData.hasPayments(data)
            collect.message = Component.translatable(if (pawn) "gui.coinage.take_goods" else "gui.coinage.owner_collect")
            collect.setTooltip(ShopTips.hint(collect.message, if (pawn) Component.translatable(
                if (collect.active) "gui.coinage.take_goods_hint" else "gui.coinage.no_purchases")
                else if (ShopEditorData.hasPayments(data)) Component.translatable(
                    if (coins > 0L) "gui.coinage.collect_register" else "gui.coinage.collect_items")
                else if (collect.active) CurrencyTooltip.inline(coins, ClientPurseState.rates, ChatFormatting.GREEN)
                else Component.translatable("gui.coinage.owner_nothing_to_collect")))
            help.message = Component.literal(if (ownerHelp) "<" else "?")
            help.setTooltip(Tooltip.create(if (ownerHelp) Component.translatable("gui.coinage.back_short") else stockHelp()))
        }
        activityPage = if (activityOpen) activityPage.coerceAtMost(lastActivityPage) else 0
        earlier.visible = activityOpen && lastActivityPage > 0
        later.visible = earlier.visible
        earlier.active = activityPage < lastActivityPage
        later.active = activityPage > 0
    }

    private fun stockHelp() = Component.translatable(when {
        !desk.panel.owner -> "gui.coinage.rights_" + desk.panel.role?.name?.lowercase()
        pawn -> "gui.coinage.owner_help_pawn"
        else -> "gui.coinage.owner_help_shop"
    })

    private fun showSlot(y: Int): Boolean =
        !contractOpen && (y >= 139 || (y in 36..72 && ownerView && desk.stock && !activityOpen && !ownerHelp))

    override fun isHovering(x: Int, y: Int, width: Int, height: Int, mouseX: Double, mouseY: Double): Boolean =
        showSlot(y) && super.isHovering(x, y, width, height, mouseX, mouseY)

    override fun extractSlot(graphics: GuiGraphicsExtractor, slot: Slot, mouseX: Int, mouseY: Int) {
        if (showSlot(slot.y)) super.extractSlot(graphics, slot, mouseX, mouseY)
    }

    override fun extractLabels(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        if (contractOpen) return
        val heading = if (ownerView) desk.title else menu.slots[53].item.get(DataComponents.CUSTOM_NAME) ?: title
        val headingWidth = ShopTheme.directionBadge(graphics, font, 149, 4, finish, pawn) - 12
        graphics.text(font, ShopTheme.fit(font, heading.string, headingWidth), 8, 6, GOLD, false)
        graphics.text(font, playerInventoryTitle, 8, 128, INK, false)
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        graphics.fill(0, 0, width, height, 0x880F0905.toInt())
        val left = leftPos
        val top = topPos
        if (contractOpen) {
            desk.contract(graphics, font, left, top)
            return
        }
        // Keep the hotbar coordinates fixed and trim only the bottom rail on short EMI screens.
        val frameHeight = if (ShopClient.reserveSearchBar) (height - top - 22).coerceIn(218, imageHeight) else imageHeight
        frame(graphics, left, top, imageWidth, frameHeight, finish)
        ShopTheme.shopRails(graphics, left, top, imageWidth, frameHeight, finish, compact = frameHeight < imageHeight)
        for (index in 9 until menu.slots.size) {
            val slot = menu.slots[index]
            if (!showSlot(slot.y)) continue
            val x = left + slot.x - 1
            val y = top + slot.y - 1
            bevel(graphics, x, y, x + 18, y + 18, finish.slot, ShopTheme.SLOT_SHADE, finish.grain)
        }
        if (ownerView) desk.draw(graphics, font, left, top, finish, activityOpen,
            if (previousOffers.visible) Component.literal("${currentPage + 1} / $pageCount") else null, ::priceCoins)
        if (ownerView && ownerHelp) {
            graphics.fill(left + 7, top + 35, left + 169, top + 89, finish.tray)
            val helpText = stockHelp()
            font.split(helpText, 150).take(4).forEachIndexed { index, line ->
                graphics.text(font, line, left + 12, top + 42 + index * 10, INK, false)
            }
        }
        if (paneOpen) {
            val insetTop = top + if (ordering) 32 else 36
            val insetBottom = top + if (ordering) 112 else 108
            bevel(graphics, left + 5, insetTop, left + 171, insetBottom, finish.tray, WOOD_DARK, finish.grain)
        }
        if (browsing) {
            bevel(graphics, left + 6, top + 17, left + 170, top + 96, finish.tray, SLOT_SHADE, finish.grain)
            if (offerScrollbar) {
                val x = left + SCROLL_X
                val y = top + SCROLL_TOP
                bevel(graphics, x, y, left + 168, y + SCROLL_HEIGHT, SLOT, SLOT_SHADE, BORDER)
                val thumbY = y + thumbOffset
                bevel(graphics, x, thumbY, left + 168, thumbY + thumbHeight, BRASS, GOLD_EDGE, WOOD_DARK)
                val gripY = thumbY + thumbHeight / 2
                graphics.fill(x + 2, gripY - 1, left + 166, gripY, WOOD_DARK)
                graphics.fill(x + 2, gripY, left + 166, gripY + 1, GOLD_EDGE)
            }
            val page = if (previousOffers.visible) "${currentPage + 1} / $pageCount" else null
            val dynamic = desk.panel.approved && desk.panel.enabled && (0..2).any {
                val item = menu.slots[it].item
                !item.isEmpty && ShopEditorData.paymentName(item) == null && item.marketRule()?.fixed != true
            }
            graphics.pricingLine(font, left, top + 98, dynamic, page)
            if (!canManage && !previousOffers.visible) {
                val hint = Component.translatable(if (pawn) "gui.coinage.sell_hint" else "gui.coinage.buy_hint")
                val fitted = ShopTheme.fit(font, hint.string, 156)
                graphics.text(font, fitted, left + (imageWidth - font.width(fitted)) / 2, top + 113, MUTED, false)
            }
            if (menu.slots[0].item.isEmpty)
                graphics.text(font, Component.translatable("gui.coinage.shop_no_offers"), left + 8, top + 28, MUTED, false)
        }
        if (ordering) {
            graphics.item(selected, left + 8, top + 35)
            val batches = menu.slots[37].item.count
            val countText = if (batches > 1) Component.translatable("gui.coinage.order_bundles", batches).string else ""
            val countWidth = font.width(countText).coerceAtMost(70)
            graphics.write(font, ShopTheme.fit(font, selected.hoverName.string, 127 - countWidth), left + 29, top + 39, INK)
            if (countWidth > 0) graphics.write(font, ShopTheme.fit(font, countText, countWidth), left + 161 - countWidth, top + 39, GOLD)
            val quote = menu.slots[42].item
            val dynamic = desk.panel.approved && desk.panel.enabled && selected.marketRule()?.fixed != true &&
                ShopEditorData.paymentName(selected) == null
            graphics.pricingLine(font, left, top + 21, dynamic)
            val units = ShopEditorData.previewUnits(quote)
            val total = ShopEditorData.previewTotal(quote)
            val notice = menu.slots[43].item.takeUnless(ItemStack::isEmpty)?.hoverName
            val barter = notice == null && !quote.isEmpty && ShopEditorData.paymentName(quote) != null
            val price = if (notice == null && !quote.isEmpty && !barter) priceCoins(total) else null
            val summary = when {
                notice != null -> Component.literal(ShopTheme.fit(font, notice.string, 154))
                quote.isEmpty -> Component.translatable("gui.coinage.order_choose_quantity")
                else -> {
                    val count = Component.translatable(if (units == 1) "gui.coinage.single_item" else "gui.coinage.order_item_count", units)
                    val reserved = if (price != null) font.width(price) else 14 + font.width(total.toString())
                    if (reserved > 146) Component.translatable("gui.coinage.offer_price_tooltip")
                    else Component.literal(ShopTheme.fit(font, count.string, 146 - reserved))
                }
            }
            val success = notice?.style?.color == SUCCESS_STYLE
            val color = if (notice == null) INK else if (success) SUCCESS else ERROR
            bevel(graphics, left + 8, top + 72, left + 168, top + 87, if (success) 0xFF253923.toInt() else finish.slot, SLOT_SHADE, finish.grain)
            graphics.text(font, summary, left + 11, top + 76, color, false)
            if (price != null && font.width(price) <= 146)
                graphics.text(font, price, left + 161 - font.width(price), top + 76, GOLD, false)
            if (barter) {
                val edge = left + 161 - 14 - font.width(total.toString())
                graphics.payment(font, ShopEditorData.paymentIcon(quote), total, edge, top + 76)
            }
        } else if (activityOpen) {
            if (earlier.visible && ownerView) {
                val page = "${activityPage + 1} / ${lastActivityPage + 1}"
                graphics.write(font, page, left + (imageWidth - font.width(page)) / 2, top + 113, MUTED)
            }
            if (activityCount == 0) {
                graphics.text(font, Component.translatable("gui.coinage.no_activity"), left + 8, top + 61, MUTED, false)
            }
            for (row in 0..2) {
                val receipt = receiptAt(row) ?: break
                val y = top + RECEIPT_TOP + row * RECEIPT_HEIGHT
                val hovered = mouseX in (left + 7)..(left + 168) && mouseY in y until (y + RECEIPT_HEIGHT)
                bevel(graphics, left + 7, y, left + 169, y + RECEIPT_HEIGHT - 1, if (hovered) HOVER else finish.face,
                    if (hovered) GOLD_EDGE else finish.grain, WOOD_DARK)
                bevel(graphics, left + 8, y + 1, left + 27, y + RECEIPT_HEIGHT - 2, finish.slot, SLOT_SHADE, finish.grain)
                graphics.item(receipt, left + 9, y + 3)
                val trade = (receipt.hoverName.contents as? TranslatableContents)?.args
                val itemName = trade?.getOrNull(2) as? Component
                val title = if (itemName == null) receipt.hoverName else
                    Component.translatable("gui.coinage.order_quantity", trade[1], itemName)
                if (ShopEditorData.paymentName(receipt) != null) {
                    val count = ShopEditorData.previewTotal(receipt)
                    val room = 131 - 19 - font.width(count.toString())
                    val player = trade?.firstOrNull()?.toString().orEmpty()
                    graphics.write(font, ShopTheme.fit(font, title.string, room), left + 30, y + 2, INK)
                    graphics.write(font, ShopTheme.fit(font, player, room), left + 30, y + 12, MUTED)
                    graphics.payment(font, ShopEditorData.paymentIcon(receipt), count, left + 35 + room, y + 7)
                    continue
                }
                graphics.text(font, ShopTheme.fit(font, title.string, 135), left + 30, y + 2, INK, false)
                val total = receipt.get(DataComponents.LORE)?.lines()?.firstOrNull() ?: continue
                val price = (total.contents as? TranslatableContents)?.args?.firstOrNull()?.toString()?.toLongOrNull()
                val full = price?.let(::priceCoins) ?: total
                val amount = if (font.width(full) <= 131) full
                    else Component.literal(ShopTheme.fit(font, total.string, 108))
                val amountWidth = font.width(amount)
                if (amountWidth <= 131) {
                    val playerWidth = 131 - amountWidth - 4
                    if (playerWidth > 0)
                        graphics.text(font, font.plainSubstrByWidth(trade?.firstOrNull()?.toString().orEmpty(), playerWidth),
                            left + 30, y + 12, MUTED, false)
                    graphics.text(font, amount, left + 161 - amountWidth, y + 12, GOLD, false)
                }
            }
        }
    }

    private fun receiptAt(row: Int) = (activityPage * 3 + row).takeIf { it < activityCount }
        ?.let { menu.slots[36 + it].item }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        if (PursePopupClient.active(this) != null) super.extractRenderState(graphics, -1000, -1000, partialTick)
        else super.extractRenderState(graphics, mouseX, mouseY, partialTick)
    }

    override fun extractTooltip(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        if (PursePopupClient.active(this) != null) return
        super.extractTooltip(graphics, mouseX, mouseY)
        if (ownerView && desk.stock && desk.panel.owner && mouseY - topPos in 93..106 &&
            mouseX - leftPos in 8..(if (pawn) 109 else 168)) {
            graphics.setTooltipForNextFrame(font, priceCoins(desk.balance), mouseX, mouseY)
            return
        }
        if (ordering && menu.carried.isEmpty && mouseX - leftPos in 8..165 && mouseY - topPos in 73..86) {
            val order = menu.slots[42].item
            if (!order.isEmpty && (ShopEditorData.paymentName(order) != null || font.width(priceCoins(ShopEditorData.previewTotal(order))) > 146)) {
                graphics.setTooltipForNextFrame(font, order, mouseX, mouseY)
                return
            }
        }
        if (browsing && menu.carried.isEmpty) {
            val offer = offerRows.firstOrNull { row ->
                row.visible && mouseX in row.x until (row.x + row.width) && mouseY in row.y until (row.y + row.height)
            }?.preview()
            if (offer != null) graphics.setTooltipForNextFrame(font, offer, mouseX, mouseY)
        }
        if (!activityOpen || !menu.carried.isEmpty || mouseX !in (leftPos + 7)..(leftPos + 168)) return
        val y = mouseY - topPos - RECEIPT_TOP
        if (y !in 0 until RECEIPT_HEIGHT * 3 || y % RECEIPT_HEIGHT == RECEIPT_HEIGHT - 1) return
        val receipt = receiptAt(y / RECEIPT_HEIGHT) ?: return
        graphics.setTooltipForNextFrame(font, receipt, mouseX, mouseY)
    }

    private inner class OfferRow(private val index: Int, x: Int, y: Int) :
        Button(x, y, 160, 24, Component.empty(), { click(index) }, DEFAULT_NARRATION) {
        private var cachedValue = -1L
        private var cachedRates = ClientPurseState.rates
        private var cachedCoins: Component = Component.empty()
        private var amount: Component = Component.empty()
        private var movement = 0
        var priceWidth = 0
            private set
        private var narrated = ItemStack.EMPTY
        private var paymentItem = ItemStack.EMPTY
        val offer get() = menu.slots[index].item
        private val tips = ShopTips()
        fun preview() = tips.offer(offer, availability(offer), ShopEditorData.availableUnits(offer) == 0)

        fun refresh() {
            val rowWidth = if (offerScrollbar) 150 else 160
            visible = browsing && !offer.isEmpty
            if (!visible || narrated === offer && cachedRates == ClientPurseState.rates && width == rowWidth) return
            width = rowWidth
            narrated = offer
            movement = ShopTips.movement(offer)
            paymentItem = if (ShopEditorData.paymentName(offer) == null) ItemStack.EMPTY
                else ShopEditorData.paymentIcon(offer)
            val value = ShopEditorData.offerPrice(offer)
            val rates = ClientPurseState.rates
            if (cachedValue != value || cachedRates != rates) {
                cachedValue = value
                cachedRates = rates
                cachedCoins = priceCoins(value)
            }
            val coins = cachedCoins
            val priceSpace = width - 78 - if (movement != 0) 9 else 0
            amount = if (font.width(coins) <= priceSpace) coins else Component.translatable("gui.coinage.price_brief")
            priceWidth = if (paymentItem.isEmpty) font.width(amount) else 14 + font.width(value.toString())
            if (movement != 0) priceWidth += 9
            message = Component.translatable("gui.coinage.offer_row_narration", offer.hoverName,
                price(offer), availability(offer))
        }

        private fun price(stack: ItemStack): Component =
            paymentLabel(stack, ShopEditorData.offerPrice(stack))

        private fun availability(stack: ItemStack): Component {
            val units = ShopEditorData.availableUnits(stack)
            val key = when {
                units == ShopTrade.UNLIMITED -> if (pawn) "gui.coinage.pawn_unlimited" else "gui.coinage.stock_unlimited"
                units == 0 -> if (pawn) "gui.coinage.pawn_unavailable" else "gui.coinage.stock_sold_out"
                pawn -> "gui.coinage.pawn_accepting"
                else -> "gui.coinage.stock_available"
            }
            return Component.translatable(key, units)
        }

        override fun extractContents(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
            val stack = offer
            if (stack.isEmpty) return
            val highlight = isHoveredOrFocused
            val available = ShopEditorData.availableUnits(stack)
            bevel(graphics, x, y, x + width, y + height, if (highlight) HOVER else if (available == 0) finish.tray else finish.face,
                if (highlight) GOLD_EDGE else finish.grain, WOOD_DARK)
            bevel(graphics, x + 3, y + 3, x + 21, y + 21, finish.slot, SLOT_SHADE, finish.grain)
            graphics.item(stack, x + 4, y + 4)
            val name = if (stack.count == 1) stack.hoverName else Component.translatable("gui.coinage.order_quantity", stack.count, stack.hoverName)
            val value = ShopEditorData.offerPrice(stack)
            val nameWidth = width - 40 - priceColumn
            val status = ShopTips.stockLine(font, nameWidth, availability(stack).string, available, pawn)
            graphics.text(font, ShopTheme.fit(font, name.string, nameWidth), x + 24, y + 3,
                if (available == 0) MUTED else INK, false)
            val edge = x + width - 7 - priceWidth + if (movement == 0) 0 else 9
            val divider = x + width - 12 - priceColumn
            val priceY = y + 8
            graphics.fill(divider, y + 5, divider + 1, y + height - 5, finish.grain)
            if (movement != 0) {
                val tint = if ((movement > 0) == pawn) SUCCESS else ERROR
                graphics.write(font, if (movement > 0) "↑" else "↓", edge - 9, priceY, tint)
            }
            if (paymentItem.isEmpty) graphics.text(font, amount, edge, priceY, GOLD, false)
            else graphics.payment(font, paymentItem, value, edge, priceY)
            graphics.text(font, status, x + 24, y + 14,
                if (available == 0) ERROR else MUTED, false)
        }
    }

    private fun paymentLabel(stack: ItemStack, total: Long): Component =
        ShopEditorData.paymentName(stack)?.let { Component.literal("$total × $it") } ?: priceCoins(total)

    private fun priceCoins(value: Long): Component =
        CurrencyTooltip.inline(value, ClientPurseState.rates, ChatFormatting.WHITE)

    companion object {
        private const val RECEIPT_TOP = 39
        private const val RECEIPT_HEIGHT = 22
        private const val SCROLL_X = 160
        private const val SCROLL_TOP = 18
        private const val SCROLL_HEIGHT = 76
        private val SUCCESS_STYLE = Component.empty().withStyle(ChatFormatting.GREEN).style.color
    }
}
