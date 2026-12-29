package net.bms.coinage

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.EnchantmentHelper

internal enum class MatchMode { EXACT, ANY, CUSTOM }
internal enum class OrderIdentity { ACCOUNT, NICKNAME, CUSTOM, ANONYMOUS }
internal enum class OrderTab { REQUESTED, ACCEPTED, COMPLETED }

internal object OrderTime {
    const val YEAR = 365 * 86400
    private val units = linkedMapOf("d" to 86400, "h" to 3600, "m" to 60, "s" to 1)
    private val part = Regex("""(\d{1,8})\s*([dhms])""")

    fun parse(text: String, unit: String = "h"): Int? {
        val raw = text.trim().lowercase()
        if (raw.length !in 1..40) return null
        val input = if (raw.all(Char::isDigit)) raw + unit else raw
        var seconds = 0L
        var offset = 0
        val seen = mutableSetOf<String>()
        for (match in part.findAll(input)) {
            if (input.substring(offset, match.range.first).isNotBlank()) return null
            val (number, suffix) = match.destructured
            if (!seen.add(suffix)) return null
            seconds += number.toLong() * units.getValue(suffix)
            offset = match.range.last + 1
        }
        if (input.substring(offset).isNotBlank() || seconds !in 1..YEAR.toLong()) return null
        return seconds.toInt()
    }

    fun format(seconds: Int): String {
        var left = seconds.coerceAtLeast(0)
        val parts = mutableListOf<String>()
        for ((key, scale) in units) {
            val value = left / scale
            if (value > 0) parts += "$value$key"
            left %= scale
        }
        return parts.joinToString(" ").ifEmpty { "0s" }
    }
}

internal fun String.orderText(max: Int) = length <= max &&
    none { it.isISOControl() || it == '§' || it.category == CharCategory.FORMAT }

internal data class OrderTerms(
    val mode: MatchMode = MatchMode.EXACT,
    val durability: Int = 0,
    val enchantments: String = "",
    val name: String = "",
    val title: String = "",
    val notes: String = "",
    val craft: Map<String, String> = emptyMap()
) {
    val levels: Map<String, Int>? by lazy {
        val result = linkedMapOf<String, Int>()
        if (enchantments.isNotBlank()) {
            for (part in enchantments.lowercase().split(',')) {
                val match = enchantment.matchEntire(part.trim()) ?: return@lazy null
                val (key, level) = match.destructured
                val id = if (':' in key) key else "minecraft:$key"
                if (result.put(id, level.ifEmpty { "1" }.toInt()) != null || result.size > 4) return@lazy null
            }
        }
        result
    }

    fun valid(stack: ItemStack, available: Map<String, Int>): Boolean {
        if (!title.orderText(32) || !notes.orderText(120) || !name.orderText(32) || !enchantments.orderText(128)) return false
        if (mode != MatchMode.CUSTOM) return durability == 0 && name.isEmpty() && enchantments.isEmpty() && craft.isEmpty()
        if (durability !in 0..100 || durability > 0 && !stack.isDamageableItem) return false
        if (durability == 0 && name.isBlank() && enchantments.isBlank() && craft.isEmpty()) return false
        if (!CraftRequirements.valid(stack, craft)) return false
        return levels?.all { (id, level) -> level in 1..(available[id] ?: 0) } == true
    }

    fun matches(template: ItemStack, stack: ItemStack): Boolean {
        if (stack.isEmpty || template.item !== stack.item) return false
        when (mode) {
            MatchMode.EXACT -> return ItemStack.isSameItemSameComponents(template, stack)
            MatchMode.ANY -> return true
            MatchMode.CUSTOM -> Unit
        }
        if (name.isNotEmpty() && stack.get(DataComponents.CUSTOM_NAME)?.string != name) return false
        if (durability > 0 && (!stack.isDamageableItem ||
                (stack.maxDamage - stack.damageValue) * 100L < durability.toLong() * stack.maxDamage)) return false
        if (!CraftRequirements.matches(stack, craft)) return false
        val required = levels ?: return false
        if (required.isEmpty()) return true
        val actual = EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()
        return required.all { (id, level) ->
            actual.any { it.key.unwrapKey().orElse(null)?.let(::enchantmentId) == id && it.intValue >= level }
        }
    }

    companion object {
        private val enchantment = Regex("""([a-z0-9_./-]+(?::[a-z0-9_./-]+)?)(?:\s+(\d{1,3}))?""")
        val codec: Codec<OrderTerms> = RecordCodecBuilder.create { b ->
            b.group(
                Codec.STRING.xmap(MatchMode::valueOf, MatchMode::name).fieldOf("match").forGetter(OrderTerms::mode),
                Codec.INT.fieldOf("durability").forGetter(OrderTerms::durability),
                Codec.STRING.fieldOf("enchants").forGetter(OrderTerms::enchantments),
                Codec.STRING.fieldOf("name").forGetter(OrderTerms::name),
                Codec.STRING.fieldOf("title").forGetter(OrderTerms::title),
                Codec.STRING.fieldOf("notes").forGetter(OrderTerms::notes),
                Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("craft", emptyMap()).forGetter(OrderTerms::craft)
            ).apply(b, ::OrderTerms)
        }
    }
}

// Kept in the world save only. Neither account names nor undelivered contents belong on the public scroll.
internal data class OrderStorage(
    val buyerName: String = "",
    val workerName: String = "",
    val cargo: List<ItemStack> = emptyList(),
    val created: Long = 0,
    val buyerWarned: Boolean = false,
    val workerWarned: Boolean = false,
    val privateNames: List<String> = emptyList(),
    val recipient: String = "",
    val recipientName: String = "",
    val seal: String = "",
    val issue: Int = 0,
    val notifyBuyer: Boolean = false,
    val notifyWorker: Boolean = false
) {
    companion object {
        val codec: Codec<OrderStorage> = RecordCodecBuilder.create { b ->
            b.group(
                Codec.STRING.fieldOf("buyer").forGetter(OrderStorage::buyerName),
                Codec.STRING.fieldOf("worker").forGetter(OrderStorage::workerName),
                ItemStack.CODEC.listOf().fieldOf("cargo").forGetter(OrderStorage::cargo),
                Codec.LONG.fieldOf("created").forGetter(OrderStorage::created),
                Codec.BOOL.fieldOf("buyer_warned").forGetter(OrderStorage::buyerWarned),
                Codec.BOOL.fieldOf("worker_warned").forGetter(OrderStorage::workerWarned),
                Codec.STRING.listOf().optionalFieldOf("private_names", emptyList()).forGetter(OrderStorage::privateNames),
                Codec.STRING.optionalFieldOf("recipient", "").forGetter(OrderStorage::recipient),
                Codec.STRING.optionalFieldOf("recipient_name", "").forGetter(OrderStorage::recipientName),
                Codec.STRING.optionalFieldOf("seal", "").forGetter(OrderStorage::seal),
                Codec.intRange(0, Int.MAX_VALUE).optionalFieldOf("issue", 0).forGetter(OrderStorage::issue),
                Codec.BOOL.optionalFieldOf("notify_buyer", false).forGetter(OrderStorage::notifyBuyer),
                Codec.BOOL.optionalFieldOf("notify_worker", false).forGetter(OrderStorage::notifyWorker)
            ).apply(b, ::OrderStorage)
        }
    }
}
