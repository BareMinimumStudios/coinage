package net.bms.coinage

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShopDisplayQualityTest {
    @Test
    fun balancedPreservesClosePilesAndReducesDistantProducts() {
        val quality = ShopDisplayQuality.BALANCED
        assertFalse(quality.reduced(64.0))
        assertTrue(quality.reduced(65.0))
        assertEquals(3, quality.productCount(3, 143.0, 32))
        assertEquals(1, quality.productCount(3, 144.0, 32))
    }

    @Test
    fun fullPreservesOriginalProductDistances() {
        val quality = ShopDisplayQuality.FULL
        assertFalse(quality.reduced(100.0))
        assertEquals(3, quality.productCount(3, 576.0, 48))
        assertEquals(1, quality.productCount(3, 577.0, 48))
    }

    @Test
    fun allModesRespectRangeAndEmptyDisplays() {
        assertTrue(ShopDisplayQuality.FAST.reduced(1.0))
        for (quality in ShopDisplayQuality.entries) {
            for (range in listOf(12, 32, 48)) {
                val limit = (range * range).toDouble()
                assertEquals(0, quality.productCount(0, limit, range))
                assertEquals(1, quality.productCount(1, limit, range))
                assertEquals(0, quality.productCount(3, limit + 1, range))
            }
        }
    }
}
