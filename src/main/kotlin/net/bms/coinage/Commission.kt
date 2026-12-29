package net.bms.coinage

import com.mojang.datafixers.util.Either
import com.mojang.serialization.Codec
import com.mojang.serialization.Dynamic
import com.mojang.serialization.codecs.RecordCodecBuilder
import java.util.UUID
import me.fzzyhmstrs.fzzy_config.config.ConfigSection
import me.fzzyhmstrs.fzzy_config.util.Translatable
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedInt
import net.minecraft.core.UUIDUtil
import net.minecraft.world.item.ItemStack

@Translatable.Name("Item commissions")
class CommissionConfig : ConfigSection() {
    @Translatable.Desc("Allow new commissions. Existing contracts can still be settled.")
    var enabled = true

    @Translatable.Name("Open commissions per player")
    var limit = ValidatedInt(12, 64, 1)

    @Translatable.Name("Maximum items per commission")
    var quantity = ValidatedInt(4096, 65536, 1)

    @Translatable.Name("Maximum duration in real hours")
    var hours = ValidatedInt(168, 8760, 1)
}

internal enum class CommissionState {
    OPEN, ACCEPTED, PAID, CANCELLED, EXPIRED, DECLINED
}

internal data class Commission(
    val id: UUID,
    val buyer: UUID,
    val customer: String,
    val item: ItemStack,
    val quantity: Int,
    val price: Long,
    val deadline: Long,
    val worker: UUID = buyer,
    val supplier: String = "",
    val delivered: Int = 0,
    val collected: Int = 0,
    val state: CommissionState = CommissionState.OPEN,
    val cancellation: String = "",
    val refunded: Boolean = false
) {
    // Reject repeated clicks against a previous delivery, cancellation or collection.
    val revision get() = (state.ordinal shl 19) + (if (cancellation.isEmpty()) 0 else 1 shl 18) + delivered + collected
    val active get() = state == CommissionState.OPEN || state == CommissionState.ACCEPTED
    val paid get() = state == CommissionState.PAID
    val refundable get() = !active && !paid && !refunded
    val remaining get() = delivered - collected
    val settled get() = !active && !refundable && remaining == 0
    fun involves(player: UUID) = player == buyer || player == worker
    fun canCollect(player: UUID) = !active && remaining > 0 && player == (if (paid) buyer else worker)

    companion object {
        val codec: Codec<Commission> = RecordCodecBuilder.create { builder ->
            builder.group(
                UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Commission::id),
                UUIDUtil.STRING_CODEC.fieldOf("buyer").forGetter(Commission::buyer),
                Codec.STRING.fieldOf("customer").forGetter(Commission::customer),
                ItemStack.CODEC.fieldOf("item").forGetter(Commission::item),
                Codec.intRange(1, 65536).fieldOf("quantity").forGetter(Commission::quantity),
                Codec.LONG.fieldOf("price").forGetter(Commission::price),
                Codec.LONG.fieldOf("deadline").forGetter(Commission::deadline),
                UUIDUtil.STRING_CODEC.fieldOf("worker").forGetter(Commission::worker),
                Codec.STRING.fieldOf("supplier").forGetter(Commission::supplier),
                Codec.INT.fieldOf("delivered").forGetter(Commission::delivered),
                Codec.INT.fieldOf("collected").forGetter(Commission::collected),
                Codec.STRING.xmap(CommissionState::valueOf, CommissionState::name).fieldOf("state").forGetter(Commission::state),
                Codec.STRING.fieldOf("cancellation").forGetter(Commission::cancellation),
                Codec.BOOL.fieldOf("refunded").forGetter(Commission::refunded)
            ).apply(builder, ::Commission)
        }
    }
}

// Only called on the server thread. Balances and outstanding claims share a single save.
internal class CommissionBook(private val ledger: PurseLedger, private val changed: () -> Unit) {
    private val orders = linkedMapOf<UUID, Commission>()
    private var nextExpiry = Long.MAX_VALUE

    // Keep orders for missing modded items intact until their registries are available again.
    // One unresolved sample must never prevent the rest of the purse ledger from loading.
    private val unresolved = mutableListOf<Dynamic<*>>()

    fun encode() = orders.values.map { Either.left<Commission, Dynamic<*>>(it) } +
        unresolved.map { Either.right<Commission, Dynamic<*>>(it) }

    fun decode(saved: List<Either<Commission, Dynamic<*>>>) {
        unresolved.clear()
        restore(saved.mapNotNull {
            it.right().ifPresent(unresolved::add)
            it.left().orElse(null)
        })
    }

    companion object {
        val codec: Codec<List<Either<Commission, Dynamic<*>>>> = Codec.either(Commission.codec, Codec.PASSTHROUGH).listOf()
    }

    fun snapshot() = orders.values.toList()
    fun restore(saved: List<Commission>) {
        orders.clear()
        saved.forEach { orders[it.id] = it }
        schedule()
    }

    private fun schedule() {
        nextExpiry = orders.values.asSequence().filter { it.active }.minOfOrNull { it.deadline } ?: Long.MAX_VALUE
    }

    operator fun get(id: UUID) = orders[id]

    fun history(player: UUID) = orders.values.filter { it.involves(player) }.asReversed()
        .sortedBy { it.settled }

    fun atLimit(player: UUID): Boolean {
        val limit = CurrencyValues.configuration?.commissions?.limit?.get() ?: 12
        return orders.values.count { !it.settled && it.involves(player) } >= limit
    }

    fun fund(order: Commission): Boolean {
        val balance = ledger.balance(order.buyer)
        if (order.id in orders || order.price !in 1..balance || atLimit(order.buyer)) return false
        ledger.setBalance(order.buyer, balance - order.price)
        nextExpiry = minOf(nextExpiry, order.deadline)
        save(order)
        return true
    }

    private fun credit(player: UUID, amount: Long): Boolean {
        val balance = ledger.balance(player)
        if (Long.MAX_VALUE - balance < amount) return false
        ledger.setBalance(player, balance + amount)
        return true
    }

    private fun save(order: Commission): Commission {
        orders[order.id] = order
        if (order.settled) {
            // Never prune unpaid refunds, uncollected deliveries or returned goods.
            history(order.buyer).filter { it.settled && it.buyer == order.buyer }.drop(16)
                .forEach { orders.remove(it.id) }
        }
        changed()
        return order
    }

    fun expire(now: Long) {
        if (now < nextExpiry) return
        orders.values.filter { it.active && now >= it.deadline }
            .forEach { refund(it.copy(state = CommissionState.EXPIRED)) }
        schedule()
    }

    private fun refund(order: Commission) = save(order.copy(refunded = credit(order.buyer, order.price)))

    fun accept(order: Commission, id: UUID, name: String): Commission? {
        if (orders[order.id] !== order || order.state != CommissionState.OPEN || id == order.buyer || atLimit(id)) return null
        return save(order.copy(worker = id, supplier = name, state = CommissionState.ACCEPTED))
    }

    fun decline(order: Commission): Commission? {
        if (orders[order.id] !== order || order.state != CommissionState.OPEN) return null
        return refund(order.copy(state = CommissionState.DECLINED))
    }

    fun cancel(order: Commission, id: UUID): Commission? {
        if (orders[order.id] !== order || !order.involves(id) || !order.active) return null
        if (order.state == CommissionState.ACCEPTED) {
            if (order.cancellation.isEmpty()) return save(order.copy(cancellation = id.toString()))
            if (order.cancellation == id.toString()) return null
        }
        return refund(order.copy(state = CommissionState.CANCELLED))
    }

    fun retryRefund(order: Commission, id: UUID): Commission? {
        if (orders[order.id] !== order || id != order.buyer || !order.refundable) return null
        return refund(order)
    }

    fun deliver(order: Commission, id: UUID, count: Int): Commission? {
        if (orders[order.id] !== order || id != order.worker || order.state != CommissionState.ACCEPTED ||
            count !in 1..(order.quantity - order.delivered)) return null
        val delivered = order.delivered + count
        if (delivered < order.quantity) return save(order.copy(delivered = delivered))
        if (!credit(id, order.price)) return null
        return save(order.copy(delivered = delivered, state = CommissionState.PAID, cancellation = ""))
    }

    fun collect(order: Commission, id: UUID, count: Int): Commission? {
        if (orders[order.id] !== order || !order.canCollect(id) || count !in 1..order.remaining) return null
        return save(order.copy(collected = order.collected + count))
    }
}
