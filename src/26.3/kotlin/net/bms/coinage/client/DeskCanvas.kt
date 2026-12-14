package net.bms.coinage.client

import com.mojang.blaze3d.vertex.PoseStack
import net.bms.coinage.ShopEntity
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.PlayerFaceExtractor
import net.minecraft.client.renderer.RenderPipelines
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

// Submit the whole preview in one depth buffer so glass, shelves and piles occlude correctly.
internal class ShopPreview(shop: ShopEntity, stack: ItemStack) : ItemEntityRenderState() {
    private val products = ShopDisplayRenderer.State()

    init {
        entityType = EntityTypes.ITEM
        count = 1
        Minecraft.getInstance().itemModelResolver.updateForTopItem(item, stack, ItemDisplayContext.NONE, shop.level, null, 0)
        products.lightCoords = 15728880
        products.counter.update(shop, 0f)
        products.counter.facing = 180f
        renderer.extractProducts(shop, products)
    }

    fun draw(pose: PoseStack, nodes: SubmitNodeCollector) {
        pose.pushPose()
        item.submit(pose, nodes, products.lightCoords, OverlayTexture.NO_OVERLAY, 0)
        pose.translate(-.5, -.5, -.5)
        renderer.submitProducts(products, pose, nodes)
        pose.popPose()
    }

    companion object {
        private val renderer by lazy { ShopDisplayRenderer(null) }
    }
}

internal fun DeskCanvas.counterModel(shop: ShopEntity, stack: ItemStack, x: Int, y: Int, angle: Float) {
    val rotation = Quaternionf().rotationZ(Math.PI.toFloat())
        .rotateX(-.38f).rotateY(Math.toRadians(angle.toDouble()).toFloat())
    entity(ShopPreview(shop, stack), 42f, Vector3f(0f, 0f, 0f), rotation, null, x - 39, y - 32, x + 39, y + 32)
}

internal fun ItemStack.previewStyle(style: Int) {
    if (style > 0) set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("coinage", "display_$style"))
}

private val shopIcons = listOf("storage", "settings", "contract_slot").associateWith {
    Identifier.fromNamespaceAndPath("coinage", "textures/gui/display/$it.png")
}

internal fun DeskCanvas.shopIcon(name: String, x: Int, y: Int) {
    val icon = shopIcons.getValue(name)
    val size = if (name == "contract_slot") 32 else 16
    blit(RenderPipelines.GUI_TEXTURED, icon, x, y, 0f, 0f, 16, 16, size, size, size, size)
}
