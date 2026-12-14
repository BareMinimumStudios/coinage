package net.bms.coinage

// The state ID is also the preview model ID. Keep existing ranges stable across saves.
internal enum class ShopDesign(val first: Int, val finishes: Int, val surface: Int) {
    COUNTER(0, 1, 12),
    CRATE(1, 4, 11),
    CASE(5, 4, 4),
    SHELF(9, 4, 8),
    HOOK(13, 4, 5),
    PEDESTAL(17, 4, 11),
    BLANKET(21, 16, 1);

    fun next() = entries[(ordinal + 1) % entries.size]

    companion object {
        const val LAST = 36
        fun of(id: Int) = entries.last { id >= it.first }
    }
}
