package net.bms.coinage.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

internal abstract class MarketCanvas(private val parent: CoinageShopScreen?, titleKey: String = "market_manager") :
    Screen(Component.translatable("gui.coinage.$titleKey")) {
    protected abstract fun drawPanel(graphics: DeskCanvas)

    override fun extractRenderState(graphics: DeskCanvas, mouseX: Int, mouseY: Int, partialTick: Float) {
        drawPanel(graphics)
        super.extractRenderState(graphics, mouseX, mouseY, partialTick)
    }

    override fun onClose() {
        val client = Minecraft.getInstance()
        client.gui.setScreen(parent?.takeIf { client.player?.containerMenu === it.menu })
    }

    override fun isPauseScreen() = false
}
