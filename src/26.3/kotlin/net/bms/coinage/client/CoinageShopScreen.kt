package net.bms.coinage.client

import net.bms.coinage.ClientPurseState
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.ShopEditorData
import net.bms.coinage.ShopTrade
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.core.component.DataComponents
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.contents.TranslatableContents
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket
import kotlin.math.roundToInt
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

internal class CoinageShopScreen(menu: ChestMenu, inventory: Inventory, title: Component) :
    ContainerScreen(menu, inventory, title) {
    private lateinit var one: Button
    private lateinit var stack: Button
    private lateinit var maximum: Button
    private lateinit var confirm: Button
    private lateinit var back: Button
    private lateinit var history: Button
    private lateinit var edit: Button
    private lateinit var earlier: Button
    private lateinit var later: Button
    private var activityPage = 0
    private val ownerView get() = ShopEditorData.isStockView(menu.slots[53].item)
    private lateinit var manage: Button
    private lateinit var hoppers: Button
    private lateinit var collect: Button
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

    private var offerRows = emptyList<OfferRow>()

    private val activityOpen get() = !ownerView && ShopEditorData.isActivityOpen(menu.slots[51].item)
    private val selected get() = menu.slots[36].item
    private val ordering get() = !ownerView && !activityOpen && !selected.isEmpty
    private val paneOpen get() = ordering || activityOpen
    private val browsing get() = !ownerView && !paneOpen
    private val pawn get() = ShopEditorData.isPawnShop(menu.slots[53].item)
    private val activityCount get() = (36..44).count { !menu.slots[it].item.isEmpty }
        .takeIf { !menu.slots[36].item.isEmpty } ?: 0
    private val lastActivityPage get() = ((activityCount - 1).coerceAtLeast(0)) / 3
    private val canManage get() = ShopEditorData.canManage(menu.slots[53].item)

    override fun init() {
        super.init()
        one = button("gui.coinage.order_one_short", 13, 52, 52, 12) { click(38) }
        stack = button("gui.coinage.order_stack_short", 68, 52, 52, 12) { click(39) }
        maximum = button("gui.coinage.order_max_short", 123, 52, 40, 12) { click(40) }
        one.setTooltip(Tooltip.create(Component.translatable("gui.coinage.quantity_one")))
        stack.setTooltip(Tooltip.create(Component.translatable("gui.coinage.quantity_stack")))
        maximum.setTooltip(Tooltip.create(Component.translatable("gui.coinage.quantity_max")))
        back = button("gui.back", 39, 80, 42, 12) { click(44) }
        confirm = button("gui.coinage.confirm_purchase_short", 85, 80, 52, 12) { click(42) }
        history = button("gui.coinage.recent_activity", 27, 108, 59, 16) { click(51) }
        edit = button("gui.coinage.edit_offers", 91, 20, 62, 12) {
            Minecraft.getInstance().gui.setScreen(ShopEditScreen(this))
        }
        manage = button("gui.coinage.shop_manage", 90, 108, 59, 16) {
            ownerHelp = false
            click(47)
        }
        hoppers = button("gui.coinage.owner_hoppers", 17, 93, 70, 12) { click(45) }
        collect = button("gui.coinage.owner_collect", 89, 93, 70, 12) { click(49) }
        fundCoins = button("gui.coinage.owner_fund_coins", 45, 111, 39, 12) { click(50) }
        fundCoins.setTooltip(Tooltip.create(Component.translatable("gui.coinage.owner_fund_coins_hint")))
        fundPurse = button("gui.coinage.owner_fund_purse", 86, 111, 39, 12) { click(50, 1) }
        fundPurse.setTooltip(Tooltip.create(Component.translatable("gui.coinage.owner_fund_purse_hint")))
        help = button("gui.coinage.owner_help", 129, 111, 39, 12) {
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
        earlier = button("gui.coinage.recent_earlier", 152, 38, 16, 16) { moveActivityPage(1) }
        later = button("gui.coinage.recent_later", 134, 38, 16, 16) { moveActivityPage(-1) }
        earlier.setTooltip(Tooltip.create(Component.translatable("gui.coinage.older_trades")))
        later.setTooltip(Tooltip.create(Component.translatable("gui.coinage.newer_trades")))
        refreshButtons()
    }

    private fun moveActivityPage(direction: Int) {
        activityPage = (activityPage + direction).coerceIn(0, lastActivityPage)
        refreshButtons()
    }

    private fun quantityLabel(key: String, selected: Boolean): Component {
        val label = Component.translatable(key)
        return if (selected) Component.translatable("gui.coinage.selected_quantity", label).withStyle(ChatFormatting.GOLD) else label
    }

    private fun button(key: String, x: Int, y: Int, w: Int, h: Int, action: () -> Unit): Button =
        addRenderableWidget(ShopButton(leftPos + x, topPos + y, w, h, Component.translatable(key), action))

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
        grabScrollbar(event.x(), event.y(), event.button()) || super.mouseClicked(event, doubleClick)

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean =
        dragScrollbar(event.y(), event.button()) || super.mouseDragged(event, dragX, dragY)

    override fun mouseReleased(event: MouseButtonEvent): Boolean =
        releaseScrollbar(event.button()) || super.mouseReleased(event)

    private fun refreshButtons() {
        val open = ordering
        for (row in offerRows) row.refresh()
        previousOffers.visible = (browsing || ownerView) && (!menu.slots[46].item.isEmpty || !menu.slots[52].item.isEmpty)
        nextOffers.visible = previousOffers.visible
        previousOffers.setY(topPos + if (ownerView) 111 else 108)
        nextOffers.setY(topPos + if (ownerView) 111 else 108)
        nextOffers.setX(leftPos + if (ownerView) 26 else 152)
        previousOffers.setHeight(if (ownerView) 12 else 16)
        nextOffers.setHeight(if (ownerView) 12 else 16)
        previousOffers.active = !menu.slots[46].item.isEmpty
        nextOffers.active = !menu.slots[52].item.isEmpty
        for (button in listOf(one, stack, maximum, confirm, back)) button.visible = open
        val order = menu.slots[42].item
        val selectedSlot = ShopEditorData.previewQuantitySlot(order)
        one.message = quantityLabel("gui.coinage.order_one_short", selectedSlot == 38)
        stack.message = quantityLabel("gui.coinage.order_stack_short", selectedSlot == 39)
        maximum.message = quantityLabel("gui.coinage.order_max_short", selectedSlot == 40)
        confirm.active = open && !order.isEmpty
        confirm.setTooltip(if (!confirm.active) null else Tooltip.create(Component.translatable(
            "gui.coinage.order_summary", ShopEditorData.previewUnits(order), ShopEditorData.previewTotal(order))))
        confirm.message = Component.translatable(if (ShopEditorData.isPawnShop(menu.slots[53].item))
            "gui.coinage.confirm_sale_short" else "gui.coinage.confirm_purchase_short")
        history.visible = canManage && !ownerView && !ordering
        history.message = Component.translatable(if (activityOpen) "gui.coinage.back_to_offers" else "gui.coinage.recent_activity")
        manage.visible = canManage && (ownerView || !ordering)
        manage.setX(leftPos + if (ownerView) 23 else 90)
        manage.setY(topPos + if (ownerView) 20 else 108)
        manage.width = if (ownerView) 62 else 59
        manage.setHeight(if (ownerView) 12 else 16)
        manage.message = Component.translatable(if (ownerView) "gui.coinage.back_to_offers" else "gui.coinage.shop_manage")
        edit.visible = ownerView && ShopClient.available()
        if (!ownerView) ownerHelp = false
        hoppers.visible = ownerView
        collect.visible = ownerView
        help.visible = ownerView
        fundCoins.visible = ownerView && pawn
        fundPurse.visible = fundCoins.visible
        if (ownerView) {
            val compact = previousOffers.visible && pawn
            fundCoins.setX(leftPos + if (compact) 45 else 18)
            fundCoins.width = if (compact) 39 else 44
            fundPurse.setX(leftPos + if (compact) 86 else 66)
            fundPurse.width = if (compact) 39 else 44
            help.setX(leftPos + when {
                compact -> 129
                pawn -> 114
                else -> 111
            })
            help.width = when {
                compact -> 39
                pawn -> 44
                else -> 48
            }
            val data = menu.slots[53].item
            val hoppersOn = ShopEditorData.isAutomationEnabled(data)
            hoppers.message = Component.translatable("gui.coinage.owner_hoppers",
                Component.translatable(if (hoppersOn) "options.on" else "options.off"))
            hoppers.setTooltip(Tooltip.create(menu.slots[45].item.hoverName))
            val coins = ShopEditorData.storedCoins(data)
            collect.active = coins > 0L
            collect.setTooltip(Tooltip.create(if (collect.active) menu.slots[49].item.hoverName
                else Component.translatable("gui.coinage.owner_nothing_to_collect")))
            help.message = Component.translatable(if (ownerHelp) "gui.coinage.owner_stock" else "gui.coinage.owner_help")
        }
        activityPage = if (activityOpen) activityPage.coerceAtMost(lastActivityPage) else 0
        earlier.visible = activityOpen && lastActivityPage > 0
        later.visible = earlier.visible
        earlier.active = activityPage < lastActivityPage
        later.active = activityPage > 0
    }

    private fun showSlot(y: Int): Boolean =
        y >= 139 || (y in 36..72 && ownerView && !ownerHelp)

    override fun isHovering(x: Int, y: Int, width: Int, height: Int, mouseX: Double, mouseY: Double): Boolean =
        showSlot(y) && super.isHovering(x, y, width, height, mouseX, mouseY)

    override fun extractSlot(graphics: GuiGraphicsExtractor, slot: Slot, mouseX: Int, mouseY: Int) {
        if (showSlot(slot.y)) super.extractSlot(graphics, slot, mouseX, mouseY)
    }

    override fun extractLabels(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        val heading = if (ownerView) Component.translatable("gui.coinage.shop_stock_view") else title
        graphics.text(font, font.plainSubstrByWidth(heading.string, 160), 8, 6, INK, false)
        graphics.text(font, playerInventoryTitle, 8, 128, INK, false)
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        val left = leftPos
        val top = topPos
        graphics.fill(left + 1, top, left + imageWidth - 1, top + imageHeight, OUTLINE)
        graphics.fill(left, top + 1, left + imageWidth, top + imageHeight - 1, OUTLINE)
        bevel(graphics, left + 1, top + 1, left + imageWidth - 1, top + imageHeight - 1,
            BACKGROUND, WOOD_LIGHT, WOOD_DARK)
        graphics.fill(left + 3, top + 3, left + imageWidth - 3, top + 16, HEADER)
        graphics.fill(left + 3, top + 3, left + imageWidth - 3, top + 4, BRASS)
        graphics.fill(left + 3, top + 16, left + imageWidth - 3, top + 17, WOOD_DARK)
        bevel(graphics, left + 5, top + 137, left + 171, top + 215, PANEL, WOOD_DARK, BORDER)
        for (slot in menu.slots) {
            if (!showSlot(slot.y)) continue
            val x = left + slot.x
            val y = top + slot.y
            bevel(graphics, x - 1, y - 1, x + 17, y + 17, SLOT, SLOT_SHADE, WOOD_LIGHT)
            graphics.fill(x, y, x + 16, y + 1, SLOT_EDGE)
            graphics.fill(x, y + 1, x + 1, y + 16, SLOT_EDGE)
        }
        if (ownerView && !pawn && previousOffers.visible) {
            val page = menu.slots[48].item.hoverName
            if (font.width(page) <= 43)
                graphics.text(font, page, left + 64 - font.width(page) / 2, top + 113, MUTED, false)
        }
        if (ownerView && ownerHelp) {
            graphics.fill(left + 7, top + 35, left + 169, top + 89, PANEL)
            val helpText = Component.translatable(if (pawn) "gui.coinage.owner_help_pawn" else "gui.coinage.owner_help_shop")
            font.split(helpText, 150).take(4).forEachIndexed { index, line ->
                graphics.text(font, line, left + 12, top + 42 + index * 10, INK, false)
            }
        }
        if (paneOpen) {
            val insetTop = top + if (ordering) 32 else 36
            val insetBottom = top + if (ordering) 96 else 108
            bevel(graphics, left + 5, insetTop, left + 171, insetBottom, PANEL, WOOD_DARK, WOOD_LIGHT)
        }
        if (browsing) {
            val page = pageLabel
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
            if (previousOffers.visible)
                graphics.text(font, page, left + (imageWidth - font.width(page)) / 2, top + 96, MUTED, false)
            if (menu.slots[0].item.isEmpty)
                graphics.text(font, Component.translatable("gui.coinage.shop_no_offers"), left + 8, top + 28, MUTED, false)
        }
        if (ordering) {
            graphics.item(selected, left + 8, top + 35)
            graphics.text(font, font.plainSubstrByWidth(selected.hoverName.string, 138), left + 29, top + 39, INK, false)
            val quote = menu.slots[42].item
            val units = ShopEditorData.previewUnits(quote)
            val total = ShopEditorData.previewTotal(quote)
            val notice = menu.slots[43].item.takeUnless(ItemStack::isEmpty)?.hoverName
            val summary = when {
                notice != null -> Component.literal(notice.string)
                quote.isEmpty -> Component.translatable("gui.coinage.order_choose_quantity")
                else -> {
                    val coins = priceCoins(total)
                    val count = Component.translatable("gui.coinage.order_item_count", units)
                    val combined = Component.empty().append(count).append("  ").append(coins)
                    when {
                        font.width(combined) <= 157 -> combined
                        font.width(coins) <= 157 -> coins
                        else -> Component.translatable("gui.coinage.offer_price_tooltip")
                    }
                }
            }
            val color = if (notice == null) INK else if (notice.style.color == SUCCESS_STYLE) SUCCESS else ERROR
            graphics.text(font, summary, left + 8, top + 68, color, false)
        } else if (activityOpen) {
            graphics.text(font, Component.translatable("gui.coinage.recent_activity"), left + 8, top + 42, GOLD, false)
            if (activityCount == 0) {
                graphics.text(font, Component.translatable("gui.coinage.no_activity"), left + 8, top + 61, MUTED, false)
            }
            for (row in 0..2) {
                val receipt = receiptAt(row) ?: break
                val y = top + 54 + row * 17
                val hovered = mouseX in (left + 7)..(left + 168) && mouseY in y until (y + 17)
                graphics.fill(left + 7, y, left + 169, y + 16, if (hovered) HOVER else PANEL)
                graphics.item(receipt, left + 9, y)
                graphics.text(font, font.plainSubstrByWidth(receipt.hoverName.string, 137), left + 28, y, INK, false)
                val total = receipt.get(DataComponents.LORE)?.lines()?.firstOrNull() ?: continue
                graphics.text(font, font.plainSubstrByWidth(total.string, 137), left + 28, y + 8, GOLD, false)
            }
        }
    }

    private fun receiptAt(row: Int) = (activityPage * 3 + row).takeIf { it < activityCount }
        ?.let { menu.slots[36 + it].item }

    override fun extractTooltip(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        super.extractTooltip(graphics, mouseX, mouseY)
        if (browsing && menu.carried.isEmpty) {
            val offer = offerRows.firstOrNull { row ->
                row.visible && mouseX in row.x until (row.x + row.width) && mouseY in row.y until (row.y + row.height)
            }?.offer
            if (offer != null) graphics.setTooltipForNextFrame(font, offer, mouseX, mouseY)
        }
        if (!activityOpen || !menu.carried.isEmpty || mouseX !in (leftPos + 7)..(leftPos + 168)) return
        val y = mouseY - topPos - 54
        if (y !in 0 until 51) return
        val receipt = receiptAt(y / 17) ?: return
        graphics.setTooltipForNextFrame(font, receipt, mouseX, mouseY)
    }

    private inner class OfferRow(private val index: Int, x: Int, y: Int) :
        Button(x, y, 160, 24, Component.empty(), { click(index) }, DEFAULT_NARRATION) {
        val offer get() = menu.slots[index].item

        fun refresh() {
            width = if (offerScrollbar) 150 else 160
            visible = browsing && !offer.isEmpty
            if (visible) message = Component.translatable("gui.coinage.offer_row_narration", offer.hoverName,
                price(offer), availability(offer))
        }

        private fun price(stack: ItemStack): Component =
            Component.translatable("gui.coinage.offer_row_price", ShopEditorData.offerPrice(stack))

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
            bevel(graphics, x, y, x + width, y + height, if (highlight) HOVER else PANEL,
                if (highlight) GOLD_EDGE else WOOD_LIGHT, WOOD_DARK)
            bevel(graphics, x + 3, y + 3, x + 21, y + 21, SLOT, SLOT_SHADE, BORDER)
            graphics.item(stack, x + 4, y + 5)
            val name = if (stack.count == 1) stack.hoverName else Component.translatable("gui.coinage.order_quantity", stack.count, stack.hoverName)
            val coins = priceCoins(ShopEditorData.offerPrice(stack))
            val amount = if (font.width(coins) <= 96) coins else Component.translatable("gui.coinage.offer_price_tooltip")
            graphics.text(font, font.plainSubstrByWidth(name.string, width - 28 - font.width(amount)), x + 24, y + 4, INK, false)
            graphics.text(font, amount, x + width - 4 - font.width(amount), y + 4, GOLD, false)
            graphics.text(font, availability(stack), x + 24, y + 15, if (available == 0) ERROR else MUTED, false)
        }
    }

    private inner class ShopButton(x: Int, y: Int, width: Int, height: Int, label: Component, action: () -> Unit) :
        Button(x, y, width, height, label, { action() }, DEFAULT_NARRATION) {
        override fun extractContents(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
            val highlighted = active && isHoveredOrFocused
            val primary = this === confirm && active
            val edge = when {
                highlighted || primary -> GOLD_EDGE
                active -> WOOD_LIGHT
                else -> BORDER
            }
            val fill = when {
                !active -> BACKGROUND
                highlighted -> HOVER
                primary -> HOVER
                else -> BUTTON
            }
            bevel(graphics, x, y, x + width, y + height, fill, edge, WOOD_DARK)
            val shown = if (font.width(message) <= width - 4) message
                else Component.literal(font.plainSubstrByWidth(message.string, width - 4))
            val color = if (!active) MUTED else if (primary) GOLD else INK
            graphics.text(font, shown, x + (width - font.width(shown)) / 2, y + (height - font.lineHeight) / 2, color, false)
        }
    }

    private fun bevel(
        graphics: GuiGraphicsExtractor, left: Int, top: Int, right: Int, bottom: Int,
        face: Int, upperEdge: Int, lowerEdge: Int
    ) {
        graphics.fill(left, top, right, bottom, face)
        graphics.fill(left, top, right - 1, top + 1, upperEdge)
        graphics.fill(left, top + 1, left + 1, bottom - 1, upperEdge)
        graphics.fill(right - 1, top + 1, right, bottom, lowerEdge)
        graphics.fill(left + 1, bottom - 1, right - 1, bottom, lowerEdge)
    }

    private fun priceCoins(value: Long): Component =
        CurrencyTooltip.inline(value, ClientPurseState.rates, ChatFormatting.WHITE)

    companion object {
        private const val SCROLL_X = 160
        private const val SCROLL_TOP = 18
        private const val SCROLL_HEIGHT = 76
        private val SUCCESS_STYLE = Component.empty().withStyle(ChatFormatting.GREEN).style.color
        private const val OUTLINE = 0xFF201510.toInt()
        private const val BACKGROUND = 0xFF51392B.toInt()
        private const val HEADER = 0xFF3C291F.toInt()
        private const val PANEL = 0xFF432F25.toInt()
        private const val SLOT = 0xFF38271F.toInt()
        private const val SLOT_SHADE = 0xFF251812.toInt()
        private const val SLOT_EDGE = 0xFF2D1D16.toInt()
        private const val WOOD_LIGHT = 0xFF8D6549.toInt()
        private const val WOOD_DARK = 0xFF2B1B14.toInt()
        private const val BUTTON = 0xFF644635.toInt()
        private const val BRASS = 0xFFA97942.toInt()
        private const val BORDER = 0xFF6E5040.toInt()
        private const val HOVER = 0xFF513A2E.toInt()
        private const val GOLD_EDGE = 0xFFD7A257.toInt()
        private const val ERROR = 0xFFFF8A80.toInt()
        private const val SUCCESS = 0xFF9CDA96.toInt()
        private const val INK = 0xFFFFF0DD.toInt()
        private const val GOLD = 0xFFFFD494.toInt()
        private const val MUTED = 0xFFD0B6A5.toInt()
    }
}
