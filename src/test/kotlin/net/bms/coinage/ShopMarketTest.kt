package net.bms.coinage

import com.mojang.serialization.JsonOps
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigInteger

class ShopMarketTest {
    @Test
    fun `history retains the last six bundle prices and directions across resets and saves`() {
        val market = ShopMarket()
        repeat(8) { market.sale("apple", it + 1L, -4, -12) }
        market.sale("apple", 20L, 2, 6)
        market.refresh(100, 60) {}
        val encoded = ShopMarket.codec.encodeStart(JsonOps.INSTANCE, market).result().orElseThrow()
        val loaded = ShopMarket.codec.parse(JsonOps.INSTANCE, encoded).result().orElseThrow()
        assertEquals(listOf(20L, 2L, 8L, -4L, 7L, -4L, 6L, -4L, 5L, -4L, 4L, -4L), loaded.history("apple"))
        assertEquals(100L, loaded.quote("apple", 100, "100 + pressure"))
    }

    @Test
    fun `fixed trades leave other prices untouched and the least recently traded item expires`() {
        val market = ShopMarket()
        repeat(256) { market.sale("item$it", 10, 1, 0) }
        market.sale("item0", 5, -1, 0)
        market.sale("new", 7, 1, 0)
        assertEquals(0L, market.revision)
        assertEquals(emptyList<Long>(), market.history("item1"))
        assertEquals(listOf(5L, -1L, 10L, 1L), market.history("item0"))
    }

    @Test
    fun `percentage rounding matches exact arithmetic up to the balance cap`() {
        val cap = BigInteger.valueOf(Long.MAX_VALUE)
        for (percent in 50..150) {
            val threshold = Long.MAX_VALUE / maxOf(100, percent) * 100
            for (base in listOf(1L, 2L, 49L, 50L, 99L, 100L, 101L, threshold, threshold + 1, Long.MAX_VALUE)) {
                val expected = (base.toBigInteger() * percent.toBigInteger() + 50.toBigInteger()) / 100.toBigInteger()
                assertEquals(expected.min(cap).toLong(), ShopMarket.scalePrice(base, percent))
            }
        }
    }

    @Test
    fun `managed prices replace the owner base per unit and respect market pressure`() {
        val market = ShopMarket()
        fun quote(rule: String, formula: String = "100 + pressure") =
            market.quote("minecraft:carrot", 999L, formula, 4, mapOf("minecraft:carrot" to rule))
        assertEquals(20L, quote("3..5..8"))
        market.record("minecraft:carrot", 50)
        assertEquals(28L, quote("7"))
        assertEquals(30L, quote("3..5..8"))
        assertEquals(20L, quote("3..5..8", "bad"))
        repeat(2) { market.record("minecraft:carrot", -50) }
        assertEquals(28L, quote("7"))
        assertEquals(12L, quote("3..5..8"))
        assertEquals(20L, quote("5..5"))
    }

    @Test
    fun `item limits apply to each item in a bundle even at reset and on formula failure`() {
        val market = ShopMarket()
        val rules = mapOf("minecraft:apple" to "3..8")
        fun price(base: Long, formula: String = "100 + pressure") =
            market.quote("minecraft:apple", base, formula, 4, rules)
        assertEquals(12L, price(1))
        market.record("minecraft:apple", 50)
        assertEquals(32L, price(28))
        assertEquals(32L, price(90, "bad"))
        market.record("minecraft:apple", -50)
        market.record("minecraft:apple", -50)
        assertEquals(12L, price(16))
        market.refresh(1, 60) {}
        assertEquals(32L, price(100))
        assertEquals(100L, market.quote("minecraft:bread", 100, "100", 4, rules))
    }

    @Test
    fun `invalid ranges are rejected and equal endpoints allow a fixed unit price`() {
        for (bad in listOf("0", "-1..3", "7..2", "1..", "0..10", "3..2..8", "2..9..8", "1..${Long.MAX_VALUE}")) {
            assertEquals(null, MarketRule.parse(bad))
        }
        assertEquals(MarketRule(5, 5, 5), MarketRule.parse("5 .. 5"))
    }

    @Test
    fun `supply reduces its own price and raises prices of other goods`() {
        val market = ShopMarket()
        market.refresh(0, 60) {}
        val expression = "100 + pressure + spillover"
        market.record("minecraft:wheat", -20)
        assertEquals(80L, market.quote("minecraft:wheat", 100, expression))
        assertEquals(102L, market.quote("minecraft:carrot", 100, expression))
        market.record("minecraft:wheat", 10)
        assertEquals(90L, market.quote("minecraft:wheat", 100, expression))
        assertEquals(101L, market.quote("minecraft:carrot", 100, expression))
        market.record("minecraft:wheat", 30)
        market.record("minecraft:carrot", -40)
        assertEquals(124L, market.quote("minecraft:wheat", 100, expression))
        assertEquals(60L, market.quote("minecraft:carrot", 100, expression))
        assertEquals(100L, market.quote("minecraft:wheat", 100, "bad expression"))
    }

    @Test
    fun `prices are bounded and saved pressure expires after a reset`() {
        val market = ShopMarket()
        val interval = MarketConfig().resetIntervalSeconds.get()
        assertEquals(7_200, interval)
        market.refresh(0, interval) {}
        market.record("minecraft:wheat", -100)
        val encoded = ShopMarket.codec.encodeStart(JsonOps.INSTANCE, market).result().orElseThrow()
        val loaded = ShopMarket.codec.parse(JsonOps.INSTANCE, encoded).result().orElseThrow()
        assertEquals(50L, loaded.quote("minecraft:wheat", 100, "100 + pressure * 10"))
        assertEquals(Long.MAX_VALUE, loaded.quote("minecraft:carrot", Long.MAX_VALUE, "150"))
        assertEquals(105L, loaded.quote("minecraft:carrot", 100, "100 + spillover"))
        val expression = "100 + pressure"
        loaded.refresh(143_999, 60) { error("Reset fired before the saved deadline") }
        assertEquals(50L, loaded.quote("minecraft:wheat", 100, expression))
        loaded.refresh(144_000, 60) {}
        assertEquals(100L, loaded.quote("minecraft:wheat", 100, expression))

        loaded.record("minecraft:wheat", -20)
        loaded.refresh(145_199, 60) { error("Custom interval reset early") }
        assertEquals(80L, loaded.quote("minecraft:wheat", 100, expression))
        assertEquals(102L, loaded.quote("minecraft:carrot", 100, "100 + spillover"))
        loaded.refresh(145_200, 60) {}
        assertEquals(100L, loaded.quote("minecraft:wheat", 100, expression))
    }
}
