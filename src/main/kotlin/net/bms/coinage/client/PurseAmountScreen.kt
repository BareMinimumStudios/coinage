package net.bms.coinage.client

import net.bms.coinage.ClientPurseState
import net.bms.coinage.PurseWithdrawPayloads
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

internal class PurseAmountScreen(private val parent: AbstractContainerScreen<*>) :
    Screen(Component.translatable("gui.coinage.purse_amount_title")) {
    private val purseMenu = parent.menu
    private val client get() = Minecraft.getInstance()
    private lateinit var amount: EditBox
    private lateinit var coins: Button
    private lateinit var bag: Button
    private var savedAmount = "silver"
    private var pending: Int? = null
    private var sentAt = 0L
    private var status = Component.empty()

    override fun init() {
        val left = (width - 288) / 2
        val top = (height - 176) / 2
        amount = addRenderableWidget(EditBox(font, left + 12, top + 62, 264, 20,
            Component.translatable("gui.coinage.purse_amount"))).apply {
            setMaxLength(PurseWithdrawPayloads.MAX_EXPRESSION)
            value = savedAmount
            setResponder { savedAmount = it }
        }
        fun control(key: String, x: Int, action: () -> Unit) = addRenderableWidget(
            ShopTheme.Control(font, left + x, top + 106, 84, 18, Component.translatable(key),
                x == 12, { ShopTheme.Finish.WALNUT }, action))
        coins = control("gui.coinage.withdraw_coins", 12) { submit(false) }
        bag = control("gui.coinage.withdraw_bag", 102) { submit(true) }
        control("gui.cancel", 192) { onClose() }
        setInitialFocus(amount)
    }

    private fun submit(asBag: Boolean) {
        if (pending != null || !PurseAmountClient.available() || amount.value.isBlank()) return
        val request = PurseAmountClient.nextRequest()
        pending = request
        sentAt = System.nanoTime()
        status = Component.translatable("gui.coinage.purse_withdrawing")
        PurseAmountClient.send(PurseWithdrawPayloads.Withdraw(purseMenu.containerId, request, amount.value, asBag))
    }

    fun receive(reply: PurseWithdrawPayloads.Result) {
        if (reply.containerId != purseMenu.containerId || reply.requestId != pending) return
        pending = null
        if (reply.code == 0) onClose()
        else status = Component.translatable("gui.coinage.purse_withdraw_error_" + reply.code).withStyle(ChatFormatting.RED)
    }

    override fun tick() {
        if (client.player?.containerMenu !== purseMenu) {
            client.setScreen(null)
            return
        }
        if (pending != null && System.nanoTime() - sentAt > 5_000_000_000L) {
            pending = null
            status = Component.translatable("gui.coinage.purse_withdraw_timeout").withStyle(ChatFormatting.RED)
        }
        val ready = pending == null && PurseAmountClient.available() && amount.value.isNotBlank()
        coins.active = ready
        bag.active = ready
    }

    override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) && amount.isFocused && coins.active) {
            submit(false)
            return true
        }
        return super.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun onClose() {
        client.setScreen(if (client.player?.containerMenu === purseMenu) parent else null)
    }

    override fun isPauseScreen() = false

    // The inherited render calls this after our panel; draw its blur first instead.
    override fun renderBackground(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {}

    override fun render(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick)
        val left = (width - 288) / 2
        val top = (height - 176) / 2
        graphics.fill(0, 0, width, height, 0x99000000.toInt())
        ShopTheme.frame(graphics, left, top, 288, 176, ShopTheme.Finish.WALNUT)
        ShopTheme.shopRails(graphics, left, top, 288, 176, ShopTheme.Finish.WALNUT)
        graphics.drawString(font, title, left + 12, top + 6, ShopTheme.GOLD, false)
        graphics.drawString(font, Component.translatable("gui.coinage.purse_balance", ClientPurseState.balance),
            left + 12, top + 30, ShopTheme.INK, false)
        graphics.drawString(font, Component.translatable("gui.coinage.purse_amount"), left + 12, top + 50, ShopTheme.INK, false)
        graphics.drawString(font, Component.translatable("gui.coinage.purse_expression_hint"), left + 12, top + 88, ShopTheme.MUTED, false)
        font.split(status, 264).take(3).forEachIndexed { index, line ->
            graphics.drawString(font, line, left + 12, top + 136 + index * 10, ShopTheme.INK, false)
        }
        super.render(graphics, mouseX, mouseY, partialTick)
    }
}
