package net.bms.coinage.client

import net.bms.coinage.PurseClientConfig
import net.minecraft.client.gui.Font
import net.minecraft.world.item.ItemStack

internal fun DeskCanvas.balanceHud(
    font: Font, entries: List<Pair<ItemStack, String>>, changedAt: Long, config: PurseClientConfig, toastSlots: Int
) {
    val age = if (config.fadeHud) System.nanoTime() - changedAt else 0L
    if (age >= 5_500_000_000L || config.reducedMotion && age >= 5_000_000_000L) return
    val opacity = ((5_500_000_000L - age) / 500_000_000f).coerceIn(0f, 1f)
    val alpha = (255 * opacity).toInt()
    if (alpha < 5) return
    fun tint(rgb: Int) = (rgb and 0xFFFFFF) or (alpha shl 24)
    val compact = config.compactHud
    val icon = if (compact) 12 else 16
    val w = entries.sumOf { icon + 6 + font.width(it.second) } + 8
    val h = if (compact) 16 else 24
    val x = 4 + (guiWidth() - w - 8).coerceAtLeast(0) * config.hudX.get() / 100
    val y = 4 + (guiHeight() - h - 8).coerceAtLeast(0) * config.hudY.get() / 100
    // Minecraft stacks 32px toast slots down from the top right, including slide animations.
    if (toastSlots > 0 && y < toastSlots * 32 + 4 && x + w > guiWidth() - 164) return
    ShopTheme.bevel(this, x, y, x + w, y + h, tint(ShopTheme.HEADER), tint(ShopTheme.WOOD_LIGHT), tint(ShopTheme.OUTLINE))
    if (!compact) ShopTheme.bevel(this, x + 2, y + 2, x + w - 2, y + h - 2,
        tint(ShopTheme.SLOT), tint(ShopTheme.SLOT_SHADE), tint(ShopTheme.BORDER))
    fill(x + 4, y, x + w - 4, y + 1, tint(ShopTheme.GOLD_EDGE))
    var cursor = x + 4
    for ((stack, count) in entries) {
        model(stack, cursor + icon / 2, y + h / 2, opacity * icon / 16f)
        write(font, count, cursor + icon + 2, y + h / 2 - 4, tint(ShopTheme.INK))
        cursor += icon + 6 + font.width(count)
    }
}
