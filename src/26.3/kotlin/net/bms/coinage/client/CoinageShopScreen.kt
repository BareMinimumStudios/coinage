package net.bms.coinage.client

import net.bms.coinage.ShopEditorData
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.client.gui.screens.inventory.ContainerScreen
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.inventory.Slot

internal class CoinageShopScreen(menu: ChestMenu, inventory: Inventory, title: Component) :
    ContainerScreen(menu, inventory, title) {
    private lateinit var one: Button
    private lateinit var stack: Button
    private lateinit var maximum: Button
    private lateinit var confirm: Button
    private lateinit var back: Button
    private lateinit var history: Button
    private lateinit var edit: Button

    private val activityOpen get() = ShopEditorData.isActivityOpen(menu.slots[51].item)
    private val selected get() = menu.slots[36].item
    private val ordering get() = !activityOpen && !selected.isEmpty
    private val paneOpen get() = ordering || activityOpen
    private val canManage get() = ShopEditorData.canManage(menu.slots[53].item)

    override fun init() {
        super.init()
        one = button("gui.coinage.order_one_short", 8, 58, 50, 16) { click(38) }
        stack = button("gui.coinage.order_stack_short", 63, 58, 50, 16) { click(39) }
        maximum = button("gui.coinage.order_max_short", 118, 58, 50, 16) { click(40) }
        one.setTooltip(Tooltip.create(Component.translatable("gui.coinage.quantity_one")))
        stack.setTooltip(Tooltip.create(Component.translatable("gui.coinage.quantity_stack")))
        maximum.setTooltip(Tooltip.create(Component.translatable("gui.coinage.quantity_max")))
        back = button("gui.back", 8, 92, 54, 15) { click(44) }
        confirm = button("gui.coinage.confirm_purchase_short", 68, 92, 100, 15) { click(42) }
        history = button("gui.coinage.recent_activity", 8, 126, 79, 12) { click(51) }
        edit = button("gui.coinage.edit_offers", 90, 126, 78, 12) {
            Minecraft.getInstance().gui.setScreen(ShopEditScreen(this))
        }
        refreshButtons()
    }

    private fun button(key: String, x: Int, y: Int, w: Int, h: Int, action: () -> Unit): Button =
        addRenderableWidget(Button.builder(Component.translatable(key)) { action() }
            .bounds(leftPos + x, topPos + y, w, h).build())

    private fun click(index: Int) {
        if (!menu.carried.isEmpty) return
        // Send the server slot action without predicting a pickup of a shop control.
        ShopScreenClick.send(menu, index)
    }

    override fun containerTick() {
        super.containerTick()
        refreshButtons()
    }

    private fun refreshButtons() {
        val open = ordering
        for (button in listOf(one, stack, maximum, confirm, back)) button.visible = open
        val order = menu.slots[42].item
        confirm.active = open && !order.isEmpty
        confirm.setTooltip(if (!confirm.active) null else Tooltip.create(Component.translatable(
            "gui.coinage.order_summary", ShopEditorData.previewUnits(order), ShopEditorData.previewTotal(order))))
        confirm.message = Component.translatable(if (ShopEditorData.isPawnShop(menu.slots[53].item))
            "gui.coinage.confirm_sale_short" else "gui.coinage.confirm_purchase_short").withStyle(ChatFormatting.GREEN)
        history.visible = canManage
        history.message = Component.translatable(if (activityOpen) "gui.coinage.close_activity_short" else "gui.coinage.recent_activity")
        edit.visible = canManage && ShopClient.available()
    }

    private fun showSlot(x: Int, y: Int): Boolean {
        if (y == 108 && x == 116) return false
        if (y == 90) return activityOpen
        return !paneOpen || y !in 36..72
    }

    override fun isHovering(x: Int, y: Int, width: Int, height: Int, mouseX: Double, mouseY: Double): Boolean =
        showSlot(x, y) && super.isHovering(x, y, width, height, mouseX, mouseY)

    override fun extractSlot(graphics: GuiGraphicsExtractor, slot: Slot, mouseX: Int, mouseY: Int) {
        if (showSlot(slot.x, slot.y)) super.extractSlot(graphics, slot, mouseX, mouseY)
    }

    override fun extractLabels(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int) {
        graphics.text(font, font.plainSubstrByWidth(title.string, 160), 8, 6, INK)
        if (!canManage) graphics.text(font, playerInventoryTitle, 8, 128, MUTED)
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        val left = leftPos
        val top = topPos
        graphics.fill(left, top, left + imageWidth, top + imageHeight, 0xFF2D221E.toInt())
        graphics.fill(left, top, left + imageWidth, top + 2, 0xFFD7A257.toInt())
        graphics.fill(left + 5, top + 17, left + 171, top + 35, 0xFF48332A.toInt())
        for (slot in menu.slots) {
            if (!showSlot(slot.x, slot.y)) continue
            val x = left + slot.x
            val y = top + slot.y
            graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF503A30.toInt())
            graphics.fill(x, y, x + 16, y + 16, 0xFF211915.toInt())
        }
        if (paneOpen) {
            graphics.fill(left + 5, top + 36, left + 171, top + (if (activityOpen) 88 else 107), 0xFF3A2B24.toInt())
        }
        if (ordering) {
            graphics.item(selected, left + 8, top + 39)
            graphics.text(font, font.plainSubstrByWidth(selected.hoverName.string, 138), left + 29, top + 43, INK)
            val quote = menu.slots[42].item
            val units = ShopEditorData.previewUnits(quote)
            val total = ShopEditorData.previewTotal(quote)
            val summary = when {
                quote.isEmpty -> Component.translatable("gui.coinage.order_choose_quantity")
                else -> Component.translatable("gui.coinage.order_summary", units, total).let {
                    if (font.width(it) <= 157) it else Component.translatable("gui.coinage.order_short_total", total)
                }
            }
            graphics.text(font, font.plainSubstrByWidth(summary.string, 157), left + 8, top + 78,
                if (quote.isEmpty) MUTED else GOLD)
        } else if (activityOpen) {
            graphics.text(font, Component.translatable("gui.coinage.recent_activity"), left + 8, top + 43, GOLD)
            graphics.text(font, Component.translatable("gui.coinage.activity_inspect"), left + 8, top + 58, MUTED)
        }
    }

    companion object {
        private const val INK = 0xFFFFF0DD.toInt()
        private const val GOLD = 0xFFFFD494.toInt()
        private const val MUTED = 0xFFD0B6A5.toInt()
    }
}
