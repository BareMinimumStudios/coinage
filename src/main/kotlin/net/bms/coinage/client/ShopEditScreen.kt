package net.bms.coinage.client

import net.bms.coinage.ShopEditPayloads
import net.bms.coinage.ShopEditorData
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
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
    private lateinit var source: Button
    private var useExisting = false
    private var pending: Int? = null
    private var sentAt = 0L
    private var status = Component.empty()
    private val single = ShopEditorData.panel(shopMenu.slots[53].item).presentation.design.single
    private var savedNumber = 0
    private var paymentMode = "coins"
    private lateinit var paymentButton: Button
    private var savedPrice = "silver"
    private val existing get() = shopMenu.slots.take(3).map { it.item }.filter { ShopEditorData.offerNumber(it) > 0 }
    private val selected get() = existing.firstOrNull { ShopEditorData.offerNumber(it) == savedNumber }
    private val currentItem get(): ItemStack = if (useExisting) selected ?: ItemStack.EMPTY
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
        price = addRenderableWidget(EditBox(font, left + 15, top + 89, 111, 12,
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
        paymentButton = control(Component.empty(), left + 134, top + 87, 79) {
            if (paymentMode == "coins") {
                val held = client.player?.offhandItem ?: ItemStack.EMPTY
                if (held.isEmpty) {
                    status = Component.translatable("gui.coinage.need_payment")
                } else {
                    paymentMode = "item"
                    price.value = held.count.toString()
                    status = Component.empty()
                }
            } else {
                paymentMode = "coins"
                price.value = "silver"
                status = Component.empty()
            }
            updateSource()
        }
        source = control(Component.empty(), left + 134, top + 52, 79) {
            status = Component.empty()
            useExisting = !useExisting
            updateSource()
        }
        save = control(Component.translatable("gui.coinage.save_offer"), left + 24, top + 110, 55, primary = true) { submit(false) }
        delete = control(Component.translatable("gui.coinage.delete_offer").withStyle(ChatFormatting.RED),
            left + 85, top + 110, 55) { submit(true) }
        control(Component.translatable("gui.cancel"), left + 146, top + 110, 55) { onClose() }
        updateSource()
        setInitialFocus(price)
    }

    private fun control(label: Component, x: Int, y: Int, width: Int, primary: Boolean = false, action: () -> Unit): Button =
        addRenderableWidget(ShopTheme.Control(font, x, y, width, 14, label, primary, { finish }, action))

    private fun paymentCaption(): Component {
        val item = when (paymentMode) {
            "item" -> client.player?.offhandItem?.hoverName?.string
            "keep" -> selected?.let(ShopEditorData::paymentName)
            else -> null
        }
        return if (item == null) Component.translatable("gui.coinage.offer_price")
            else Component.literal(ShopTheme.fit(font, Component.translatable("gui.coinage.pay_with", item).string, 199))
    }

    private fun updateSource() {
        if (::paymentButton.isInitialized) {
            paymentButton.message = Component.translatable(if (paymentMode == "coins") "gui.coinage.use_item" else "gui.coinage.use_coins")
        }
        if (::source.isInitialized) source.message = Component.translatable(
            if (useExisting) "gui.coinage.cursor_template" else "gui.coinage.existing_template")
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
        if (pending != null || !ShopClient.available()) return
        val request = ShopClient.nextRequest()
        pending = request
        sentAt = System.nanoTime()
        status = Component.translatable("gui.coinage.saving_offer")
        ShopClient.send(ShopEditPayloads.Edit(shopMenu.containerId, request, offer,
            if (removing) "" else if (paymentMode == "coins") price.value else "$paymentMode:" + price.value, useExisting, removing))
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
        val ready = pending == null && ShopClient.available() && savedNumber > 0
        save.active = ready && !currentItem.isEmpty && price.value.isNotBlank()
        delete.active = ready && selected != null
        source.active = pending == null && selected != null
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
        val badgeLeft = ShopTheme.directionBadge(graphics, font, left + PANEL_WIDTH - 12, top + 4, finish, pawn)
        graphics.drawString(font, ShopTheme.fit(font, title.string, badgeLeft - left - 16), left + 12, top + 6, ShopTheme.GOLD, false)
        val heading = if (single) Component.translatable("gui.coinage.one_product")
            else Component.translatable("gui.coinage.offer_id", savedNumber)
        graphics.drawString(font, heading, left + 12, top + 24, ShopTheme.GOLD, false)
        graphics.drawString(font, Component.translatable("gui.coinage.offer_template"), left + 12, top + 39, ShopTheme.INK, false)
        graphics.drawString(font, paymentCaption(), left + 12, top + 75, ShopTheme.INK, false)
        field(graphics, left + 12, top + 86, 118, price.isFocused)
        ShopTheme.bevel(graphics, left + 12, top + 49, left + 130, top + 69,
            finish.slot, ShopTheme.SLOT_SHADE, finish.grain)
        val item = currentItem
        if (!item.isEmpty) {
            graphics.renderItem(item, left + 14, top + 51)
            val name = item.count.toString() + " × " + item.hoverName.string
            graphics.drawString(font, ShopTheme.fit(font, name, 93), left + 33, top + 55, ShopTheme.INK, false)
        } else {
            graphics.drawString(font, Component.translatable("gui.coinage.hold_product"), left + 17, top + 55, ShopTheme.MUTED, false)
        }
        val hint = when {
            status.string.isNotEmpty() -> status
            useExisting -> Component.translatable("gui.coinage.saved_stack_hint")
            else -> Component.translatable("gui.coinage.stack_hint")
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
