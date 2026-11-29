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
    private val finish = ShopTheme.finish(ShopEditorData.isPawnShop(shopMenu.slots[53].item))
    private val client get() = Minecraft.getInstance()
    private lateinit var number: EditBox
    private lateinit var price: EditBox
    private lateinit var save: Button
    private lateinit var delete: Button
    private lateinit var source: Button
    private var useExisting = false
    private var pending: Int? = null
    private var sentAt = 0L
    private var status = Component.empty()
    private var savedNumber = ShopEditorData.nextOffer(shopMenu.slots[53].item).toString()
    private var savedPrice = "silver"
    private val existing get() = shopMenu.slots.take(9).map { it.item }.filter { ShopEditorData.offerNumber(it) > 0 }
    private val selected get() = existing.firstOrNull { ShopEditorData.offerNumber(it) == number.value.toIntOrNull() }
    private val currentItem get(): ItemStack = if (useExisting) selected ?: ItemStack.EMPTY
        else shopMenu.carried.takeUnless { it.isEmpty } ?: client.player?.mainHandItem ?: ItemStack.EMPTY

    private val panelLeft get() = (width - PANEL_WIDTH) / 2
    private val panelTop get() = (height - PANEL_HEIGHT) / 2

    override fun init() {
        val left = panelLeft
        val top = panelTop
        number = addRenderableWidget(EditBox(font, left + 15, top + 34, 52, 12,
            Component.translatable("gui.coinage.offer_number"))).apply {
            setBordered(false)
            setMaxLength(10)
            setFilter { value -> value.all(Char::isDigit) }
            value = savedNumber
            setResponder {
                savedNumber = it
                selected?.let { offer ->
                    price.value = ShopEditorData.offerPrice(offer).toString()
                    useExisting = true
                }
                updateSource()
            }
        }
        price = addRenderableWidget(EditBox(font, left + 15, top + 62, 194, 12,
            Component.translatable("gui.coinage.offer_price"))).apply {
            setBordered(false)
            setMaxLength(ShopEditPayloads.MAX_EXPRESSION)
            value = savedPrice
            setResponder { savedPrice = it }
        }
        control(Component.literal("<"), left + 76, top + 33, 18) { select(-1) }
        control(Component.literal(">"), left + 98, top + 33, 18) { select(1) }
        control(Component.translatable("gui.coinage.new_offer"), left + 122, top + 33, 91) {
            number.value = ShopEditorData.nextOffer(shopMenu.slots[53].item).toString()
            price.value = "silver"
            useExisting = false
            updateSource()
        }
        source = control(Component.empty(), left + 12, top + 112, 201) {
            useExisting = !useExisting
            updateSource()
        }
        save = control(Component.translatable("gui.coinage.save_offer"), left + 24, top + 131, 55, primary = true) { submit(false) }
        delete = control(Component.translatable("gui.coinage.delete_offer").withStyle(ChatFormatting.RED),
            left + 85, top + 131, 55) { submit(true) }
        control(Component.translatable("gui.cancel"), left + 146, top + 131, 55) { onClose() }
        updateSource()
        setInitialFocus(price)
    }

    private fun control(label: Component, x: Int, y: Int, width: Int, primary: Boolean = false, action: () -> Unit): Button =
        addRenderableWidget(ShopTheme.Control(font, x, y, width, 14, label, primary, { finish }, action))

    private fun updateSource() {
        if (::source.isInitialized) source.message = Component.translatable(
            if (useExisting) "gui.coinage.existing_template" else "gui.coinage.cursor_template")
    }

    private fun select(direction: Int) {
        val offers = existing
        if (offers.isEmpty()) return
        val current = offers.indexOfFirst { ShopEditorData.offerNumber(it) == number.value.toIntOrNull() }
        val index = if (current < 0) 0 else Math.floorMod(current + direction, offers.size)
        number.value = ShopEditorData.offerNumber(offers[index]).toString()
    }

    private fun submit(removing: Boolean) {
        val offer = number.value.toIntOrNull()?.takeIf { it > 0 } ?: return
        if (pending != null || !ShopClient.available()) return
        val request = ShopClient.nextRequest()
        pending = request
        sentAt = System.nanoTime()
        status = Component.translatable("gui.coinage.saving_offer")
        ShopClient.send(ShopEditPayloads.Edit(shopMenu.containerId, request, offer,
            if (removing) "" else price.value, useExisting, removing))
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
        val ready = pending == null && ShopClient.available() && number.value.toIntOrNull()?.let { it > 0 } == true
        save.active = ready && price.value.isNotBlank()
        delete.active = ready
        source.active = pending == null
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) &&
            (number.isFocused || price.isFocused) && save.active) {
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
        val badgeLeft = ShopTheme.directionBadge(graphics, font, left + PANEL_WIDTH - 12, top + 4, finish)
        graphics.drawString(font, ShopTheme.fit(font, title.string, badgeLeft - left - 16), left + 12, top + 6, ShopTheme.GOLD, false)
        graphics.drawString(font, Component.translatable("gui.coinage.offer_number"), left + 12, top + 21, ShopTheme.INK, false)
        graphics.drawString(font, Component.translatable("gui.coinage.offer_price"), left + 12, top + 49, ShopTheme.INK, false)
        graphics.drawString(font, Component.translatable("gui.coinage.offer_template"), left + 12, top + 78, ShopTheme.INK, false)
        field(graphics, left + 12, top + 31, 58, number.isFocused)
        field(graphics, left + 12, top + 59, 201, price.isFocused)
        ShopTheme.bevel(graphics, left + 12, top + 88, left + 213, top + 109,
            finish.tray, ShopTheme.WOOD_DARK, finish.grain)
        ShopTheme.bevel(graphics, left + 14, top + 90, left + 32, top + 108,
            finish.slot, ShopTheme.SLOT_SHADE, finish.grain)
        val item = currentItem
        val description = if (!item.isEmpty) {
            graphics.renderItem(item, left + 15, top + 91)
            Component.literal("${item.count} × ${item.hoverName.string}")
        } else Component.translatable(
            if (useExisting) "gui.coinage.existing_offer_hint" else "gui.coinage.empty_template_hint")
        font.split(description, 173).take(2).forEachIndexed { index, line ->
            graphics.drawString(font, line, left + 36, top + 90 + index * 9,
                if (item.isEmpty) ShopTheme.MUTED else ShopTheme.INK, false)
        }
        font.split(status, 201).take(2).forEachIndexed { index, line ->
            graphics.drawString(font, line, left + 12, top + 150 + index * 9, ShopTheme.INK, false)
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
        private const val PANEL_HEIGHT = 172
    }
}
