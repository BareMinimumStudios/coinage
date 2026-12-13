package net.bms.coinage.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.core.component.DataComponents
import net.minecraft.util.FormattedCharSequence
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.ResolvableProfile

internal typealias DeskCanvas = GuiGraphicsExtractor

internal fun DeskCanvas.write(font: Font, text: String, x: Int, y: Int, color: Int) {
    text(font, text, x, y, color, false)
}

internal fun DeskCanvas.write(font: Font, text: FormattedCharSequence, x: Int, y: Int, color: Int) {
    text(font, text, x, y, color, false)
}

internal fun DeskCanvas.model(stack: ItemStack, x: Int, y: Int, scale: Float = 1f) {
    val matrix = pose()
    matrix.pushMatrix()
    matrix.translate(x.toFloat(), y.toFloat())
    matrix.scale(scale, scale)
    item(stack, -8, -8)
    matrix.popMatrix()
}

internal fun portrait(name: String): ItemStack {
    val head = ItemStack(Items.PLAYER_HEAD)
    val info = Minecraft.getInstance().connection?.getPlayerInfo(name) ?: return head
    head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(info.profile))
    return head
}
