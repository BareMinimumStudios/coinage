package net.bms.coinage.client

import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.CurrencyValues
import net.bms.coinage.ShopEditPayloads
import net.bms.coinage.ShopEditorData
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import org.lwjgl.glfw.GLFW

internal class ShopEditScreen(private val parent: AbstractContainerScreen<*>) :
    Screen(Component.translatable("gui.coinage.edit_offers")) {
    private val shopMenu = parent.menu
    private val pawn = ShopEditorData.isPawnShop(shopMenu.slots[53].item)
    private val finish = ShopTheme.Finish.WALNUT
    private val client get() = Minecraft.getInstance()
    private lateinit var price: EditBox
    private lateinit var save: Button
    private lateinit var delete: Button
    private var confirming = false
    private var picking: Boolean? = null
    private var productSlot = -1
    private var paymentSlot = -1
    private var amount = ""
    private lateinit var quantity: EditBox
    private var useExisting = false
    private var pending: Int? = null
    private var sentAt = 0L
    private var status = Component.empty()
    private val single = ShopEditorData.panel(shopMenu.slots[53].item).presentation.design.single
    private var savedNumber = 0
    private var paymentMode = "coins"
    private var savedPrice = "silver"
    private val existing get() = shopMenu.slots.take(3).map { it.item }.filter { ShopEditorData.offerNumber(it) > 0 }
    private val selected get() = existing.firstOrNull { ShopEditorData.offerNumber(it) == savedNumber }
    private val currentItem get(): ItemStack = if (useExisting) selected ?: ItemStack.EMPTY
        else if (productSlot >= 0) shopMenu.slots[productSlot].item
        else shopMenu.carried.takeUnless { it.isEmpty } ?: client.player?.mainHandItem ?: ItemStack.EMPTY

    private fun managedPrice(): Long? {
        if (paymentMode != "coins" || currentItem.isEmpty) return null
        val panel = ShopEditorData.panel(shopMenu.slots[53].item)
        if (!panel.approved || !panel.enabled) return null
        return currentItem.marketRule()?.bundle(amount.toIntOrNull()?.coerceIn(1, 100) ?: 1)
    }

    private val panelLeft get() = (width - PANEL_WIDTH) / 2
    private val panelHeight get() = if (confirming) 85 else PANEL_HEIGHT
    private val panelTop get() = (height - panelHeight) / 2

    override fun init() {
        val left = panelLeft
        val top = panelTop
        if (savedNumber == 0) {
            val initial = existing.firstOrNull()
            if (initial != null) {
                savedNumber = ShopEditorData.offerNumber(initial)
                savedPrice = ShopEditorData.offerPrice(initial).toString()
                useExisting = true
                if (ShopEditorData.paymentName(initial) != null) paymentMode = "keep"
            } else savedNumber = ShopEditorData.nextOffer(shopMenu.slots[53].item)
        }
        picking?.let {
            inventoryPicker(left, top, it)
            return
        }
        if (confirming) {
            control(Component.translatable("gui.coinage.delete_offer"), left + 36, top + 60, 72) {
                confirming = false
                rebuildWidgets()
                submit(true)
            }
            control(Component.translatable("gui.cancel"), left + 117, top + 60, 72) { onClose() }
            return
        }
        if (amount.isEmpty()) amount = currentItem.count.coerceAtLeast(1).toString()
        quantity = addRenderableWidget(EditBox(font, left + 158, top + 54, 31, 12,
            Component.translatable(if (pawn) "gui.coinage.wanted_per_trade" else "gui.coinage.offer_template"))).apply {
            setBordered(false)
            setMaxLength(3)
            value = amount
            setResponder { text ->
                val digits = text.filter { it in '0'..'9' }
                if (digits != text) value = digits else amount = text
            }
        }
        price = addRenderableWidget(EditBox(font, left + 137, top + 89, 73, 12,
            Component.translatable("gui.coinage.offer_price"))).apply {
            setBordered(false)
            setMaxLength(ShopEditPayloads.MAX_EXPRESSION)
            value = savedPrice
            setResponder { savedPrice = it }
        }
        if (!single) {
            existing.forEachIndexed { index, offer ->
                val id = ShopEditorData.offerNumber(offer)
                val name = Component.translatable("gui.coinage.slot_offer", id, offer.count, offer.hoverName)
                addRenderableWidget(ShopTheme.Control(font, left + 121 + index * 24, top + 18, 20, 20,
                    name, false, { finish }) { if (pending == null && savedNumber != id) select(offer) }).apply {
                    icon = offer
                    chosen = savedNumber == id
                    setTooltip(Tooltip.create(name))
                }
            }
            control(Component.translatable("gui.coinage.new_offer"), left + 195, top + 21, 18) {
                if (pending != null) return@control
                status = Component.empty()
                savedNumber = ShopEditorData.nextOffer(shopMenu.slots[53].item)
                paymentMode = "coins"
                price.value = "silver"
                useExisting = false
                updateSource()
            }.apply {
                symbol = ShopSymbol.ADD
                setTooltip(Tooltip.create(message))
            }
        }
        choice(left + 12, top + 49, currentItem, currentItem.takeUnless { it.isEmpty }?.hoverName
            ?: Component.translatable("gui.coinage.choose_product"), false)
        val payment = when (paymentMode) {
            "item" -> if (paymentSlot >= 0) shopMenu.slots[paymentSlot].item else client.player?.offhandItem ?: ItemStack.EMPTY
            "keep" -> selected?.let(ShopEditorData::paymentIcon) ?: ItemStack.EMPTY
            else -> ItemStack.EMPTY
        }
        val label = when (paymentMode) {
            "item" -> payment.hoverName
            "keep" -> Component.literal(selected?.let(ShopEditorData::paymentName).orEmpty())
            else -> Component.translatable("gui.coinage.use_coins_label")
        }
        choice(left + 12, top + 84, payment, label, true)
        val quantityHint = Tooltip.create(Component.translatable("gui.coinage.quantity_tip"))
        quantity.setTooltip(quantityHint)
        control(Component.literal("-"), left + 134, top + 52, 17) { adjust(-1) }.setTooltip(quantityHint)
        control(Component.literal("+"), left + 196, top + 52, 17) { adjust(1) }.setTooltip(quantityHint)
        save = control(Component.translatable("gui.coinage.save_offer"), left + 12, top + 110, 82, primary = true) { submit(false) }
        control(Component.translatable("gui.cancel"), left + 100, top + 110, 82) { onClose() }
        delete = control(Component.translatable("gui.coinage.delete_offer"), left + 193, top + 110, 20) {
            if (pending == null && selected != null) {
                confirming = true
                rebuildWidgets()
            }
        }.apply {
            symbol = ShopSymbol.TRASH
            active = selected != null && pending == null
            setTooltip(Tooltip.create(message))
        }
        price.visible = managedPrice() == null
        setInitialFocus(if (price.visible) price else quantity)
    }

    private fun control(label: Component, x: Int, y: Int, width: Int, primary: Boolean = false, action: () -> Unit): ShopTheme.Control =
        addRenderableWidget(ShopTheme.Control(font, x, y, width, 14, label, primary, { finish }, action))

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontal: Double, vertical: Double): Boolean {
        if (vertical != 0.0 && picking == null && !confirming && pending == null &&
            mouseX - panelLeft in 134.0..<213.0 && mouseY - panelTop in 51.0..<67.0) {
            adjust(if (vertical > 0) 1 else -1)
            return true
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical)
    }

    private fun adjust(delta: Int) {
        if (pending != null) return
        val step = if (PurseDraw.shiftDown()) 10 else 1
        val limit = currentItem.maxStackSize.coerceAtLeast(1)
        quantity.value = ((amount.toIntOrNull() ?: 0) + delta * step).coerceIn(1, limit).toString()
    }

    private fun choice(x: Int, y: Int, item: ItemStack, label: Component, payment: Boolean) {
        val button = ShopTheme.Control(font, x, y, 118, 20, label, false, { finish }) {
            if (pending != null) return@Control
            picking = payment
            rebuildWidgets()
        }
        button.showIconName = true
        button.icon = item
        button.setTooltip(Tooltip.create(paymentHint(Component.translatable(if (payment)
            "gui.coinage.choose_payment" else "gui.coinage.choose_product"), item)))
        addRenderableWidget(button)
    }

    private fun inventoryPicker(left: Int, top: Int, payment: Boolean) {
        for (i in 0 until 36) {
            val slot = 54 + i
            val stack = shopMenu.slots[slot].item
            val button = ShopTheme.Control(font, left + 14 + i % 9 * 22,
                top + 29 + i / 9 * 22 + if (i >= 27) 4 else 0, 22, 22,
                if (stack.isEmpty) Component.empty() else stack.hoverName, false, { finish }) {
                choose(slot, payment)
            }
            button.active = !stack.isEmpty
            button.icon = stack
            if (!stack.isEmpty) button.setTooltip(Tooltip.create(paymentHint(stack.hoverName, stack)))
            addRenderableWidget(button)
        }
        if (payment) {
            control(Component.translatable("gui.coinage.use_coins"), left + 14, top + 127, 62) {
                paymentMode = "coins"
                savedPrice = "silver"
                closePicker()
            }
        }
        val held = if (payment) client.player?.offhandItem else shopMenu.carried.takeUnless { it.isEmpty } ?: client.player?.mainHandItem
        control(Component.translatable(if (payment) "gui.coinage.offhand" else "gui.coinage.cursor_template"),
            left + 82, top + 127, 62) { choose(-1, payment) }.active = held != null && !held.isEmpty
        control(Component.translatable("gui.cancel"), left + 150, top + 127, 62) { closePicker() }
    }

    private fun choose(slot: Int, payment: Boolean) {
        if (payment) {
            paymentSlot = slot
            paymentMode = "item"
            savedPrice = "1"
        } else {
            useExisting = false
            productSlot = slot
            amount = "1"
        }
        closePicker()
    }

    private fun closePicker() {
        status = Component.empty()
        picking = null
        rebuildWidgets()
    }

    private fun updateSource() {
        productSlot = -1
        paymentSlot = -1
        amount = currentItem.count.coerceAtLeast(1).toString()
        rebuildWidgets()
    }

    private fun select(offer: ItemStack) {
        status = Component.empty()
        savedNumber = ShopEditorData.offerNumber(offer)
        paymentMode = if (ShopEditorData.paymentName(offer) == null) "coins" else "keep"
        price.value = ShopEditorData.offerPrice(offer).toString()
        useExisting = true
        updateSource()
    }

    private fun submit(removing: Boolean) {
        val offer = savedNumber.takeIf { it > 0 } ?: return
        if (picking != null || pending != null || !ShopClient.available()) return
        val request = ShopClient.nextRequest()
        pending = request
        sentAt = System.nanoTime()
        status = Component.translatable("gui.coinage.saving_offer")
        ShopClient.send(ShopEditPayloads.Edit(shopMenu.containerId, request, offer,
            if (removing) "" else if (paymentMode == "coins") managedPrice()?.toString() ?: price.value else "$paymentMode:" + price.value, useExisting, removing,
            productSlot, paymentSlot, amount.toIntOrNull() ?: 0))
    }

    fun receive(reply: ShopEditPayloads.Result) {
        if (reply.containerId != shopMenu.containerId || reply.requestId != pending) return
        pending = null
        if (reply.code == 0) onClose()
        else status = Component.translatable("gui.coinage.shop_edit_error_" + reply.code).withStyle(ChatFormatting.RED)
    }

    override fun tick() {
        if (client.player?.containerMenu !== shopMenu) {
            client.setScreen(null)
            return
        }
        if (pending != null && System.nanoTime() - sentAt > 5_000_000_000L) {
            pending = null
            status = Component.translatable("gui.coinage.shop_edit_timeout").withStyle(ChatFormatting.RED)
        }
        if (picking != null || confirming) return
        val ready = pending == null && ShopClient.available() && savedNumber > 0
        price.visible = managedPrice() == null
        price.active = price.visible
        save.active = ready && !currentItem.isEmpty && (!price.visible || price.value.isNotBlank()) &&
            (amount.toIntOrNull() ?: 0) in 1..currentItem.maxStackSize
        delete.active = ready && selected != null
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) &&
            !confirming && picking == null && price.isFocused && save.active) {
            submit(false)
            return true
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun onClose() {
        if (confirming) {
            confirming = false
            rebuildWidgets()
            return
        }
        if (picking != null) return closePicker()
        client.setScreen(if (client.player?.containerMenu === shopMenu) parent else null)
    }

    override fun isPauseScreen() = false

    // The inherited render calls this after our panel; draw its blur first instead.
    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {}

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick)
        val left = panelLeft
        val top = panelTop
        graphics.fill(0, 0, width, height, 0x99000000.toInt())
        ShopTheme.frame(graphics, left, top, PANEL_WIDTH, panelHeight, finish)
        ShopTheme.shopRails(graphics, left, top, PANEL_WIDTH, panelHeight, finish)
        picking?.let { payment ->
            val key = if (payment) "gui.coinage.choose_payment" else "gui.coinage.choose_product"
            graphics.drawString(font, Component.translatable(key), left + 12, top + 6, ShopTheme.GOLD, false)
            graphics.drawString(font, Component.translatable("gui.coinage.sample_hint"), left + 14, top + 18, ShopTheme.MUTED, false)
            super.render(graphics, mouseX, mouseY, partialTick)
            return
        }
        if (confirming) {
            graphics.drawString(font, Component.translatable("gui.coinage.delete_offer"), left + 12, top + 6, ShopTheme.GOLD, false)
            val prompt = Component.translatable("gui.coinage.confirm_delete", savedNumber, selected?.hoverName ?: Component.empty())
            font.split(prompt, 189).take(3).forEachIndexed { index, line ->
                graphics.drawString(font, line, left + 18, top + 24 + index * 10, ShopTheme.INK, false)
            }
            super.render(graphics, mouseX, mouseY, partialTick)
            return
        }
        val badgeLeft = ShopTheme.directionBadge(graphics, font, left + PANEL_WIDTH - 12, top + 4, finish, pawn)
        graphics.drawString(font, ShopTheme.fit(font, if (pawn) Component.translatable("gui.coinage.wanted_items").string else title.string, badgeLeft - left - 16), left + 12, top + 6, ShopTheme.GOLD, false)
        val heading = if (single) Component.translatable("gui.coinage.one_product")
            else Component.translatable("gui.coinage.offer_id", savedNumber)
        graphics.drawString(font, heading, left + 12, top + 24, ShopTheme.GOLD, false)
        graphics.drawString(font, Component.translatable(if (pawn) "gui.coinage.wanted_per_trade" else "gui.coinage.offer_template"), left + 12, top + 39, ShopTheme.INK, false)
        graphics.drawString(font, Component.translatable(if (pawn) "gui.coinage.payout_per_trade" else "gui.coinage.payment_per_trade"), left + 12, top + 74, ShopTheme.INK, false)
        field(graphics, left + 155, top + 51, 37, quantity.isFocused)
        val locked = managedPrice()
        field(graphics, left + 134, top + 86, 79, locked == null && price.isFocused)
        if (locked != null) {
            graphics.symbol(ShopSymbol.LOCK, left + 143, top + 94, ShopTheme.GOLD)
            val coins = CurrencyTooltip.inline(locked, CurrencyValues.current(), ChatFormatting.WHITE)
            if (font.width(coins) <= 58) graphics.write(font, coins.visualOrderText, left + 152, top + 90, ShopTheme.INK)
            else graphics.write(font, ShopTheme.fit(font, locked.toString(), 58), left + 152, top + 90, ShopTheme.GOLD)
        }
        val hint = when {
            status.string.isNotEmpty() -> status
            currentItem.isEmpty -> Component.translatable("gui.coinage.choose_product")
            (amount.toIntOrNull() ?: 0) !in 1..currentItem.maxStackSize ->
                Component.translatable("gui.coinage.invalid_quantity", currentItem.maxStackSize)
            locked != null -> Component.translatable(if (currentItem.marketRule()?.fixed == true)
                "gui.coinage.market_locked" else "gui.coinage.market_locked_base", locked)
            else -> Component.translatable("gui.coinage.selection_hint")
        }
        font.split(hint, 201).take(2).forEachIndexed { index, line ->
            graphics.drawString(font, line, left + 12, top + 128 + index * 9, ShopTheme.MUTED, false)
        }
        super.render(graphics, mouseX, mouseY, partialTick)
    }
    private fun field(graphics: GuiGraphics, x: Int, y: Int, width: Int, focused: Boolean) {
        ShopTheme.bevel(graphics, x, y, x + width, y + 16, finish.slot,
            if (focused) ShopTheme.GOLD_EDGE else ShopTheme.SLOT_SHADE,
            if (focused) ShopTheme.GOLD_EDGE else finish.grain)
    }
    companion object {
        private const val PANEL_WIDTH = 225
        private const val PANEL_HEIGHT = 151
    }
}
