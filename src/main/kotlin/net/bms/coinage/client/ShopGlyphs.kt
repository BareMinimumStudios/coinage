package net.bms.coinage.client

// Each row is a twelve-pixel mask, drawn in runs to keep the GUI batch small.
private val glyphs = mapOf(
    ShopTab.STOCK to intArrayOf(0x000,0x7FE,0xFFF,0x801,0xFFF,0x861,0x861,0x801,0x801,0x801,0xFFF,0x000),
    ShopTab.STAFF to intArrayOf(0x3FE,0x603,0x5FF,0x202,0x3F2,0x202,0x3F2,0x202,0x7FE,0xC03,0x7FE,0x000),
    ShopTab.SETTINGS to intArrayOf(0x000,0x300,0xFFF,0x300,0x000,0x018,0xFFF,0x018,0x000,0x180,0xFFF,0x180),
    ShopTab.MARKET to intArrayOf(0x000,0x00F,0x007,0x00B,0x111,0x2A0,0x440,0x800,0x000,0xFFF,0x000,0x000),
    ShopTab.OFFERS to intArrayOf(0x000,0x7E0,0xC30,0x918,0x90C,0x806,0xC03,0x603,0x306,0x18C,0x0D8,0x070),
    ShopTab.DISPLAY to intArrayOf(0x060,0x1F8,0x78E,0xC03,0x801,0x861,0x8F1,0x861,0x801,0xFFF,0x000,0x7FE),
    ShopTab.HISTORY to intArrayOf(0x000,0x3FE,0x603,0x403,0x5F3,0x403,0x5F3,0x403,0x7FF,0xC01,0x7FF),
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

internal enum class ShopSymbol(val rows: List<String>) {
    MARKET(listOf(".....####", ".......##", "......#.#", "..#..#..#", ".#.#.#...", "#...#....", ".........", "#########")),
    LOCK(listOf("...###...", "..#...#..", "..#...#..", ".#######.", ".###.###.", ".###.###.", ".#######.", ".#######.")),
    ADD(listOf(".........", "....#....", "....#....", "....#....", ".#######.", "....#....", "....#....", "....#....")),
    TRASH(listOf("...###...", ".#######.", ".........", "..#####..", "..#.#.#..", "..#.#.#..", "..#.#.#..", "..#####..")),
    ROTATE(listOf("..####..#", ".#....#.#", "#......##", "#....####", "#........", "#.......#", ".#.....#.", "..#####.."))
}

internal fun DeskCanvas.symbol(symbol: ShopSymbol, cx: Int, cy: Int, color: Int) {
    for ((row, pixels) in symbol.rows.withIndex()) {
        for ((column, pixel) in pixels.withIndex()) {
            if (pixel != '#') continue
            val x = cx - 4 + column
            val y = cy - 4 + row
            fill(x, y, x + 1, y + 1, color)
        }
    }
}
