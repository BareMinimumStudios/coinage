package net.bms.coinage

internal enum class ShopDisplayQuality {
    FAST, BALANCED, FULL;

    fun productCount(available: Int, distanceSquared: Double, range: Int): Int = when {
        distanceSquared > range * range -> 0
        distanceSquared > 24 * 24 || reduced(distanceSquared) && distanceSquared >= 12 * 12 -> minOf(available, 1)
        else -> available
    }

    fun reduced(distanceSquared: Double) =
        this == FAST || this == BALANCED && distanceSquared > 64.0
}
