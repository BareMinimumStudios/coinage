package net.bms.coinage.client

// Each row is a twelve-pixel mask, drawn in runs to keep the GUI batch small.
private val glyphs = mapOf(
    ShopTab.STOCK to intArrayOf(0x000,0x7FE,0xC03,0x803,0xFFF,0x861,0x861,0x801,0x801,0xFFF),
    ShopTab.OFFERS to intArrayOf(0x000,0x7E0,0xC30,0x918,0x90C,0x806,0xC03,0x603,0x306,0x18C,0x0D8,0x070),
    ShopTab.DISPLAY to intArrayOf(0x060,0x1F8,0x78E,0xC03,0x801,0x861,0x8F1,0x861,0x801,0xFFF,0x000,0x7FE),
    ShopTab.STAFF to intArrayOf(0x000,0x38C,0x452,0x452,0x38C,0x000,0x38E,0x445,0x821,0x821,0xFEF),
    ShopTab.HISTORY to intArrayOf(0x000,0x3FE,0x603,0x403,0x5F3,0x403,0x5F3,0x403,0x7FF,0xC01,0x7FF),
    ShopTab.SETTINGS to intArrayOf(0x000,0x180,0xFFF,0x180,0x000,0x018,0xFFF,0x018,0x000,0x300,0xFFF,0x300)
)

internal fun DeskCanvas.tabGlyph(tab: ShopTab, x: Int, y: Int, chosen: Boolean) {
    val ink = if (chosen) ShopTheme.GOLD else ShopTheme.MUTED
    for ((row, mask) in glyphs.getValue(tab).withIndex()) {
        var col = 0
        while (col < 12) {
            if (mask and (2048 shr col) == 0) {
                col++
                continue
            }
            val start = col++
            while (col < 12 && mask and (2048 shr col) != 0) col++
            fill(x + start, y + row + 1, x + col, y + row + 2, ShopTheme.WOOD_DARK)
            fill(x + start, y + row, x + col, y + row + 1, ink)
        }
    }
}
