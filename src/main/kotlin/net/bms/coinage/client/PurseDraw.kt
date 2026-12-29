package net.bms.coinage.client

import net.bms.coinage.MOD_ID
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation

internal object PurseDraw {
    private val texture = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/gui/purse_widget.png")
    private val panel = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/gui/purse_panel.png")

    fun region(graphics: GuiGraphics, x: Int, y: Int, u: Int, v: Int, width: Int, height: Int, inset: Boolean = false) {
        val shrink = if (inset) 2 else 0
        val left = if (inset) x + 1 else x
        val top = if (inset) y + 1 else y
        graphics.blit(texture, left, top, width - shrink, height - shrink, u.toFloat(), v.toFloat(), width, height, 128, 64)
    }

    fun begin(graphics: DeskCanvas) {
        graphics.pose().pushPose()
        graphics.pose().translate(0f, 0f, 400f)
    }

    fun draw(button: Button, graphics: DeskCanvas, mouseX: Int, mouseY: Int, partialTick: Float) =
        button.render(graphics, mouseX, mouseY, partialTick)

    fun end(graphics: DeskCanvas) = graphics.pose().popPose()

    fun background(graphics: GuiGraphics, x: Int, y: Int) {
        graphics.blit(panel, x, y, 0f, 0f, 43, 71, 64, 128)
    }

    fun shiftDown() = Screen.hasShiftDown()
    fun controlDown() = Screen.hasControlDown()
}

internal class PurseSpriteButton(x: Int, y: Int, width: Int, height: Int, text: Component,
    private val u: Int, private val v: Int, private val inset: Boolean = false, private val press: () -> Unit) :
    Button(x, y, width, height, text, OnPress { press() }, DEFAULT_NARRATION) {
    fun activate() {
        if (!active || !visible) return
        playDownSound(Minecraft.getInstance().soundManager)
        press()
    }

    override fun renderWidget(graphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        val state = if (active && isHoveredOrFocused) 1 else 0
        PurseDraw.region(graphics, x, y, u, v + state * height, width, height, inset)
    }
}
