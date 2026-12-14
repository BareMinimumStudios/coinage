package net.bms.coinage.client

import com.mojang.math.Axis
import java.util.UUID
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.components.PlayerFaceRenderer
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.resources.DefaultPlayerSkin
import net.minecraft.core.component.DataComponents
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.FormattedCharSequence
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomModelData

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

internal fun DeskCanvas.face(name: String, x: Int, y: Int, size: Int) {
    val info = Minecraft.getInstance().connection?.getPlayerInfo(name)
    PlayerFaceRenderer.draw(this, info?.skin ?: DefaultPlayerSkin.get(UUID.nameUUIDFromBytes(name.toByteArray())), x, y, size)
}

internal fun DeskCanvas.counterModel(stack: ItemStack, x: Int, y: Int, angle: Float) {
    val client = Minecraft.getInstance()
    val matrix = pose()
    flush()
    matrix.pushPose()
    matrix.translate(x.toFloat(), y.toFloat(), 150f)
    matrix.scale(44f, -44f, 44f)
    matrix.mulPose(Axis.XP.rotationDegrees(22f))
    matrix.mulPose(Axis.YP.rotationDegrees(angle))
    client.itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, 15728880, OverlayTexture.NO_OVERLAY,
        matrix, bufferSource(), client.level, 0)
    flush()
    matrix.popPose()
}

internal fun ItemStack.previewStyle(style: Int) {
    if (style > 0) set(DataComponents.CUSTOM_MODEL_DATA, CustomModelData(style))
}

private val shopIcons = listOf("storage", "settings", "contract_slot", "storage_dark_oak", "storage_spruce").associateWith {
    ResourceLocation.fromNamespaceAndPath("coinage", "textures/gui/display/$it.png")
}

internal fun DeskCanvas.shopIcon(name: String, x: Int, y: Int) {
    val icon = shopIcons.getValue(name)
    val size = if (name == "contract_slot") 32 else 16
    blit(icon, x, y, 16, 16, 0f, 0f, size, size, size, size)
}

// Sample the nine-slot strip from the original storage atlas, keeping the vanilla slot pitch.
internal fun DeskCanvas.shopSlotRow(x: Int, y: Int, pawn: Boolean) {
    val atlas = shopIcons.getValue(if (pawn) "storage_dark_oak" else "storage_spruce")
    blit(atlas, x, y, 32f, 173f, 162, 18, 256, 256)
}
