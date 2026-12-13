package net.bms.coinage.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.core.component.DataComponents
import net.minecraft.util.FormattedCharSequence
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.ResolvableProfile

internal typealias DeskCanvas = GuiGraphics

internal fun DeskCanvas.write(font: Font, text: String, x: Int, y: Int, color: Int) {
    drawString(font, text, x, y, color, false)
}

internal fun DeskCanvas.write(font: Font, text: FormattedCharSequence, x: Int, y: Int, color: Int) {
    drawString(font, text, x, y, color, false)
}

internal fun DeskCanvas.model(stack: ItemStack, x: Int, y: Int, scale: Float = 1f) {
    val matrix = pose()
    matrix.pushPose()
    matrix.translate(x.toFloat(), y.toFloat(), 0f)
    matrix.scale(scale, scale, 1f)
    renderItem(stack, -8, -8)
    matrix.popPose()
}

internal fun portrait(name: String): ItemStack {
    val head = ItemStack(Items.PLAYER_HEAD)
    val info = Minecraft.getInstance().connection?.getPlayerInfo(name) ?: return head
    head.set(DataComponents.PROFILE, ResolvableProfile(info.profile))
    return head
}
