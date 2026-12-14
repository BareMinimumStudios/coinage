package net.bms.coinage

// Style IDs are persisted in block states and used by the item preview. New finishes append
// to the original ranges so a saved shop never changes its appearance on upgrade.
internal enum class ShopDesign(val surface: Int, private val styles: List<Int>) {
    COUNTER(12, listOf(0)),
    CRATE(9, (1..4) + (39..45)),
    CASE(10, (5..8) + (46..52)),
    SHELF(10, (9..12) + (53..59)),
    HOOK(5, (13..16) + (60..66)),
    PEDESTAL(12, (17..20) + (67..73)),
    BLANKET(1, (21..36).toList()),
    SILL(3, listOf(37, 38));

    val single get() = this != COUNTER
    fun accepts(offers: Int) = !single || offers <= 1
    val first get() = styles.first()
    val finishes get() = styles.size

    fun next() = entries[(ordinal + 1) % entries.size]
    fun finishKey(style: Int) = when (this) {
        COUNTER, BLANKET, SILL -> "finish_$style"
        else -> "wood_" + styles.indexOf(style)
    }

    fun nextFinish(style: Int) = styles[(styles.indexOf(style) + 1) % finishes]

    companion object {
        const val LAST = 73
        private val byStyle = Array(LAST + 1) { id -> entries.single { id in it.styles } }
        fun of(id: Int) = byStyle.getOrNull(id) ?: COUNTER
    }
}
