package net.bms.coinage.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack

internal abstract class MarketCanvas(private val parent: CoinageShopScreen?, titleKey: String = "market_manager") :
    Screen(Component.translatable("gui.coinage.$titleKey")) {
    protected open fun hoveredItem(x: Int, y: Int): ItemStack? = null
    protected abstract fun drawPanel(graphics: DeskCanvas)

    override fun extractRenderState(graphics: DeskCanvas, mouseX: Int, mouseY: Int, partialTick: Float) {
        graphics.fill(0, 0, width, height, 0x880F0905.toInt())
        drawPanel(graphics)
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
        hoveredItem(mouseX, mouseY)?.let { graphics.setTooltipForNextFrame(font, it, mouseX, mouseY) }
    }

    override fun onClose() {
        val client = Minecraft.getInstance()
        client.gui.setScreen(parent?.takeIf { client.player?.containerMenu === it.menu })
    }

    override fun isPauseScreen() = false
}
