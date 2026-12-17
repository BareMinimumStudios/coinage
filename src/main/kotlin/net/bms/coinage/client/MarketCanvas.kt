package net.bms.coinage.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

internal abstract class MarketCanvas(private val parent: CoinageShopScreen?) :
    Screen(Component.translatable("gui.coinage.market_manager")) {
    protected abstract fun drawPanel(graphics: DeskCanvas)

    override fun renderBackground(graphics: DeskCanvas, mouseX: Int, mouseY: Int, partialTick: Float) {}

    override fun render(graphics: DeskCanvas, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick)
        drawPanel(graphics)
        super.render(graphics, mouseX, mouseY, partialTick)
    }

    override fun onClose() {
        val client = Minecraft.getInstance()
        client.setScreen(parent?.takeIf { client.player?.containerMenu === it.menu })
    }

    override fun isPauseScreen() = false
}
