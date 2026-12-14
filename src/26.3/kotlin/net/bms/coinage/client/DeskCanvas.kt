package net.bms.coinage.client

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.PlayerFaceExtractor
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState
import net.minecraft.client.resources.DefaultPlayerSkin
import net.minecraft.core.component.DataComponents
import net.minecraft.resources.Identifier
import net.minecraft.util.FormattedCharSequence
import net.minecraft.world.entity.EntityTypes
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import org.joml.Quaternionf
import org.joml.Vector3f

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

internal fun DeskCanvas.face(name: String, x: Int, y: Int, size: Int) {
    val info = Minecraft.getInstance().connection?.getPlayerInfo(name)
    PlayerFaceExtractor.extractRenderState(this, info?.skin ?: DefaultPlayerSkin.getDefaultSkin(), x, y, size)
}

internal fun DeskCanvas.counterModel(stack: ItemStack, x: Int, y: Int, angle: Float) {
    val client = Minecraft.getInstance()
    val state = ItemEntityRenderState()
    state.entityType = EntityTypes.ITEM
    state.count = 1
    client.itemModelResolver.updateForTopItem(state.item, stack, ItemDisplayContext.FIXED, client.level, null, 0)
    val rotation = Quaternionf().rotationZ(Math.PI.toFloat())
        .rotateX(-.38f).rotateY(Math.toRadians(angle.toDouble()).toFloat())
    entity(state, 44f, Vector3f(0f, .42f, 0f), rotation, null, x - 39, y - 32, x + 39, y + 26)
}

internal fun ItemStack.previewStyle(style: Int) {
    if (style > 0) set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("coinage", "display_$style"))
}
