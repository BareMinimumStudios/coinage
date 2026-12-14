package net.bms.coinage.client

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

    private val panelLeft get() = (width - PANEL_WIDTH) / 2
    private val panelTop get() = (height - PANEL_HEIGHT) / 2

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
            control(Component.literal("<"), left + 87, top + 21, 16) { select(-1) }.active = existing.isNotEmpty()
            control(Component.literal(">"), left + 107, top + 21, 16) { select(1) }.active = existing.isNotEmpty()
            control(Component.translatable("gui.coinage.new_offer"), left + 134, top + 21, 79) {
                status = Component.empty()
                savedNumber = ShopEditorData.nextOffer(shopMenu.slots[53].item)
                paymentMode = "coins"
                price.value = "silver"
                useExisting = false
                updateSource()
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
        control(Component.literal("-"), left + 134, top + 52, 17) { adjust(-1) }
        control(Component.literal("+"), left + 196, top + 52, 17) { adjust(1) }
        save = control(Component.translatable("gui.coinage.save_offer"), left + 24, top + 110, 55, primary = true) { submit(false) }
        delete = control(Component.translatable("gui.coinage.delete_offer").withStyle(ChatFormatting.RED),
            left + 85, top + 110, 55) { submit(true) }
        control(Component.translatable("gui.cancel"), left + 146, top + 110, 55) { onClose() }
        setInitialFocus(price)
    }

    private fun control(label: Component, x: Int, y: Int, width: Int, primary: Boolean = false, action: () -> Unit): Button =
        addRenderableWidget(ShopTheme.Control(font, x, y, width, 14, label, primary, { finish }, action))

    private fun adjust(delta: Int) {
        val limit = currentItem.maxStackSize.coerceAtLeast(1)
        quantity.value = ((amount.toIntOrNull() ?: 0) + delta).coerceIn(1, limit).toString()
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

    private fun select(direction: Int) {
        val offers = existing
        if (offers.isEmpty()) return
        val current = offers.indexOfFirst { ShopEditorData.offerNumber(it) == savedNumber }
        val index = if (current < 0) 0 else Math.floorMod(current + direction, offers.size)
        val offer = offers[index]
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
            if (removing) "" else if (paymentMode == "coins") price.value else "$paymentMode:" + price.value, useExisting, removing,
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
        if (picking != null) return
        val ready = pending == null && ShopClient.available() && savedNumber > 0
        save.active = ready && !currentItem.isEmpty && price.value.isNotBlank() &&
            (amount.toIntOrNull() ?: 0) in 1..currentItem.maxStackSize
        delete.active = ready && selected != null
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) &&
            price.isFocused && save.active) {
            submit(false)
            return true
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun onClose() {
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
        ShopTheme.frame(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT, finish)
        ShopTheme.shopRails(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT, finish)
        picking?.let { payment ->
            val key = if (payment) "gui.coinage.choose_payment" else "gui.coinage.choose_product"
            graphics.drawString(font, Component.translatable(key), left + 12, top + 6, ShopTheme.GOLD, false)
            graphics.drawString(font, Component.translatable("gui.coinage.sample_hint"), left + 14, top + 18, ShopTheme.MUTED, false)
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
        field(graphics, left + 134, top + 86, 79, price.isFocused)
        val hint = when {
            status.string.isNotEmpty() -> status
            currentItem.isEmpty -> Component.translatable("gui.coinage.choose_product")
            (amount.toIntOrNull() ?: 0) !in 1..currentItem.maxStackSize ->
                Component.translatable("gui.coinage.invalid_quantity", currentItem.maxStackSize)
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
