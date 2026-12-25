package net.bms.coinage

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import redempt.crunch.Crunch

internal data class MarketRule(val minimum: Long, val base: Long?, val maximum: Long) {
    val fixed get() = minimum == maximum
    fun bundle(count: Int) = base?.times(count.toLong())

    companion object {
        // min..max retains an owner's base. A single price or min..base..max sets it server-wide.
        fun parse(value: String?): MarketRule? {
            if (value == null || value.length > 96) return null
            val parts = value.split("..")
            if (parts.size !in 1..3) return null
            val prices = parts.map { it.trim().toLongOrNull() ?: return null }
            val low = prices.first()
            val high = prices.last()
            if (low !in 1..high || high > Long.MAX_VALUE / 100) return null
            val base = when {
                parts.size == 3 -> prices[1].takeIf { it in low..high } ?: return null
                low == high -> low
                else -> null
            }
            return MarketRule(low, base, high)
        }
    }
}

internal class ShopMarket {
    private val history = linkedMapOf<String, List<Long>>()

    fun history(item: String): List<Long> = history[item].orEmpty()

    // Newest first. Each pair stores the bundle price and signed quantity (negative for buybacks).
    fun sale(item: String, price: Long, quantity: Int, pressureUnits: Int) {
        if (price <= 0 || quantity == 0) return
        val previous = history.remove(item).orEmpty()
        history[item] = listOf(price, quantity.toLong()) + previous.take(10)
        if (history.size > 256) history.remove(history.keys.first())
        if (pressureUnits != 0) record(item, pressureUnits)
    }

    private val pressure = HashMap<String, Int>()
    private var totalSupplyPressure = 0L
    private var resetAt = 0L
    var revision = 0L
        private set

    fun refresh(now: Long, intervalSeconds: Int, dirty: () -> Unit) {
        if (resetAt > now) return
        pressure.clear()
        totalSupplyPressure = 0L
        resetAt = now + intervalSeconds * 20L
        revision++
        dirty()
    }

    fun secondsUntilReset(now: Long): Long = (resetAt - now).coerceAtLeast(0) / 20

    fun record(item: String, units: Int) {
        val next = ((pressure[item] ?: 0) + units.coerceIn(-50, 50)).coerceIn(-50, 50)
        setPressure(item, next)
        revision++
    }

    private fun setPressure(item: String, value: Int) {
        val previous = pressure[item] ?: 0
        totalSupplyPressure += previous.coerceAtMost(0) - value.coerceAtMost(0)
        if (value == 0) pressure.remove(item) else pressure[item] = value
    }

    fun quote(item: String, base: Long, expression: String, count: Int = 1, limits: Map<String, String> = emptyMap()): Long {
        val rule = MarketRule.parse(limits[item])
        if (rule == null || count !in 1..100 || base <= 0) return adjustedPrice(item, base, expression)
        if (rule.fixed) return rule.minimum * count
        val price = adjustedPrice(item, rule.bundle(count) ?: base, expression)
        return price.coerceIn(rule.minimum * count, rule.maximum * count)
    }

    private fun adjustedPrice(item: String, base: Long, expression: String): Long {
        if (pressure.isEmpty() || base <= 0 || expression.length > 96) return base
        val itemPressure = pressure[item] ?: 0
        val otherSupplyPressure = totalSupplyPressure + itemPressure.coerceAtMost(0)
        val spillover = (otherSupplyPressure / 10).coerceAtMost(10)
        val formula = variables.replace(expression) {
            if (it.value == "pressure") "($itemPressure)" else "($spillover)"
        }
        if (!arithmetic.matches(formula)) return base
        val percent = try {
            Crunch.evaluateExpression(formula)
        } catch (_: RuntimeException) {
            return base
        }
        if (!percent.isFinite()) return base
        val multiplier = percent.coerceIn(50.0, 150.0).toInt()
        return scalePrice(base, multiplier)
    }

    companion object {
        // Split before multiplying so even balances near Long.MAX_VALUE round safely.
        internal fun scalePrice(base: Long, percent: Int): Long {
            val hundreds = base / 100
            val remainder = (base % 100 * percent + 50) / 100
            if (hundreds > (Long.MAX_VALUE - remainder) / percent) return Long.MAX_VALUE
            return (hundreds * percent + remainder).coerceAtLeast(1)
        }

        private val variables = Regex("""\b(pressure|spillover)\b""")
        private val arithmetic = Regex("[0-9+*()/ .-]{1,160}")

        val codec: Codec<ShopMarket> = RecordCodecBuilder.create { instance ->
            instance.group(
                Codec.LONG.fieldOf("reset_at").forGetter<ShopMarket> { it.resetAt },
                Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("pressure")
                    .forGetter<ShopMarket> { it.pressure.toMap() },
                Codec.unboundedMap(Codec.STRING, Codec.LONG.listOf(0, 12))
                    .optionalFieldOf("history", emptyMap()).forGetter<ShopMarket> { it.history }
            ).apply(instance) { resetAt, pressure, history ->
                ShopMarket().apply {
                    this.resetAt = resetAt
                    history.entries.toList().takeLast(256).forEach { (item, values) ->
                        if (values.size % 2 == 0) this.history[item] = values
                    }
                    pressure.forEach { (item, value) -> setPressure(item, value.coerceIn(-50, 50)) }
                }
            }
        }
    }
}
