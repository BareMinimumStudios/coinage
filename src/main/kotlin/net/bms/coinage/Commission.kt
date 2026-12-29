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
import net.minecraft.core.component.DataComponents
import net.minecraft.world.item.ItemStack

@Translatable.Name("Item commissions")
class CommissionConfig : ConfigSection() {
    @Translatable.Desc("Allow new commissions. Existing contracts can still be settled.")
    var enabled = true

    @Translatable.Name("Open commissions per player")
    var limit = ValidatedInt(12, 64, 1)

    @Translatable.Name("Maximum items per commission")
    var quantity = ValidatedInt(4096, 65536, 1)

    @Translatable.Name("Minimum duration in seconds")
    var minimumSeconds = ValidatedInt(1, 1..OrderTime.YEAR)

    @Translatable.Name("Maximum duration in seconds")
    var maximumSeconds = ValidatedInt(604800, 1..OrderTime.YEAR)

    @Translatable.Name("Deadline reminder in seconds")
    @Translatable.Desc("Zero disables reminders. Short orders get a reminder in the last quarter of their duration.")
    var reminderSeconds = ValidatedInt(3600, 0..OrderTime.YEAR)

    fun durations() = minimumSeconds.get().coerceAtMost(maximumSeconds.get())..maximumSeconds.get()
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
    val refunded: Boolean = false,
    val terms: OrderTerms = OrderTerms(),
    val storage: OrderStorage = OrderStorage()
) {
    // Reject repeated clicks against a previous delivery, cancellation or collection.
    val revision get() = if (state == CommissionState.OPEN) -storage.issue
        else (state.ordinal shl 19) + (if (cancellation.isEmpty()) 0 else 1 shl 18) + delivered + collected
    val active get() = state == CommissionState.OPEN || state == CommissionState.ACCEPTED
    val paid get() = state == CommissionState.PAID
    val refundable get() = !active && !paid && !refunded
    val remaining get() = delivered - collected
    val settled get() = !active && !refundable && remaining == 0
    fun invited(player: UUID) = state == CommissionState.OPEN && player != buyer &&
        (storage.recipient.isEmpty() || storage.recipient == player.toString())

    fun validScroll(stack: ItemStack): Boolean {
        if (stack.item !== CoinageItems.contract) return false
        val tag = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return false
        return tag.stringValue("coinage_commission") == id.toString() && tag.stringValue("coinage_seal") == storage.seal
    }

    fun involves(player: UUID) = player == buyer || player == worker
    fun canCollect(player: UUID) = !active && remaining > 0 && player == (if (paid) buyer else worker)

    fun tab(player: UUID) = when {
        !active -> OrderTab.COMPLETED
        buyer == player -> OrderTab.REQUESTED
        else -> OrderTab.ACCEPTED
    }

    val privateNames: List<String>
        get() = if (supplier == PRIVATE_SIGNATURE) storage.privateNames.ifEmpty { listOf(storage.workerName) } else emptyList()

    fun publicItem() = if (supplier == PRIVATE_SIGNATURE) item.copy().apply { maskMaker(privateNames) } else item

    fun visibleTo(player: UUID): Commission {
        val hidden = UUID(0, 0)
        return copy(
            item = publicItem(),
            supplier = if (state == CommissionState.OPEN && player == buyer) storage.recipientName else supplier,
            buyer = if (buyer == player) buyer else hidden,
            worker = if (worker == player) worker else hidden,
            cancellation = if (cancellation.isNotEmpty() && cancellation != player.toString()) "other" else cancellation,
            storage = OrderStorage(issue = storage.issue)
        )
    }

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
                Codec.BOOL.fieldOf("refunded").forGetter(Commission::refunded),
                OrderTerms.codec.optionalFieldOf("terms", OrderTerms()).forGetter(Commission::terms),
                OrderStorage.codec.optionalFieldOf("storage", OrderStorage()).forGetter(Commission::storage)
            ).apply(builder, ::Commission)
        }
    }
}

// Only called on the server thread. Balances and outstanding claims share a single save.
internal class CommissionBook(private val ledger: PurseLedger, private val changed: () -> Unit) {
    private val orders = linkedMapOf<UUID, Commission>()
    private val pending = mutableMapOf<UUID, MutableSet<UUID>>()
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
        pending.clear()
        saved.forEach {
            orders[it.id] = it
            indexNotices(it)
        }
        schedule()
    }

    private fun schedule() {
        nextReminder = 0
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
        nextReminder = 0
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

    private fun indexNotices(order: Commission) {
        if (order.storage.notifyBuyer) pending.getOrPut(order.buyer) { mutableSetOf() }.add(order.id)
        if (order.storage.notifyWorker) pending.getOrPut(order.worker) { mutableSetOf() }.add(order.id)
    }

    // Coalesce offline deliveries per order. Only visit the player's pending entries on login or tick.
    fun notifyPending(player: UUID, send: (Commission) -> Unit) {
        val ids = pending.remove(player) ?: return
        for (id in ids) {
            val order = orders[id] ?: continue
            send(order)
            val storage = if (player == order.buyer) order.storage.copy(notifyBuyer = false)
                else order.storage.copy(notifyWorker = false)
            orders[id] = order.copy(storage = storage)
            changed()
        }
    }

    private fun save(order: Commission): Commission {
        indexNotices(order)
        orders[order.id] = order
        if (order.settled) {
            // Never prune unpaid refunds, uncollected deliveries or returned goods.
            history(order.buyer).filter { it.settled && it.buyer == order.buyer }.drop(16)
                .forEach {
                    orders.remove(it.id)
                    pending[it.buyer]?.remove(it.id)
                    pending[it.worker]?.remove(it.id)
                }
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

    private fun refund(order: Commission): Commission {
        val returning = order.worker != order.buyer && orders[order.id]?.active == true
        val storage = order.storage.copy(notifyBuyer = true, notifyWorker = returning || order.storage.notifyWorker)
        return save(order.copy(refunded = credit(order.buyer, order.price), storage = storage))
    }

    private var nextReminder = 0L
    private var previousLead = 0

    fun remind(now: Long, seconds: Int, notify: (UUID, Commission) -> Boolean) {
        if (seconds <= 0 || nextExpiry == Long.MAX_VALUE || now < nextReminder && previousLead == seconds) return
        previousLead = seconds
        nextReminder = Long.MAX_VALUE
        for (entry in orders.entries) {
            val order = entry.value
            val data = order.storage
            if (!order.active || now >= order.deadline || data.buyerWarned && (data.workerWarned || order.worker == order.buyer)) continue
            val lead = minOf(seconds * 1000L, (order.deadline - data.created) / 4)
            val due = order.deadline - lead
            if (now < due) {
                nextReminder = minOf(nextReminder, due)
                continue
            }
            val buyer = data.buyerWarned || notify(order.buyer, order)
            val worker = data.workerWarned || order.worker != order.buyer && notify(order.worker, order)
            if (!buyer || !worker && order.worker != order.buyer) nextReminder = minOf(nextReminder, now + 5000)
            if (buyer != data.buyerWarned || worker != data.workerWarned) {
                entry.setValue(order.copy(storage = data.copy(buyerWarned = buyer, workerWarned = worker)))
                changed()
            }
        }
    }

    fun reissue(order: Commission, player: UUID): Commission? {
        if (orders[order.id] !== order || order.buyer != player || order.state != CommissionState.OPEN ||
            order.storage.issue == Int.MAX_VALUE) return null
        return save(order.copy(storage = order.storage.copy(
            issue = order.storage.issue + 1, seal = UUID.randomUUID().toString())))
    }

    fun resolve(order: Commission): Commission? {
        if (orders[order.id] !== order || !order.active) return null
        return refund(order.copy(state = CommissionState.CANCELLED, cancellation = "operator"))
    }

    fun accept(order: Commission, id: UUID, name: String, account: String = name,
               privateNames: List<String> = emptyList()): Commission? {
        if (orders[order.id] !== order || !order.invited(id) || atLimit(id)) return null
        nextReminder = 0
        return save(order.copy(worker = id, supplier = name, state = CommissionState.ACCEPTED,
            storage = order.storage.copy(workerName = account, privateNames = privateNames)))
    }

    fun decline(order: Commission, player: UUID): Commission? {
        if (orders[order.id] !== order || !order.invited(player)) return null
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

    fun deliver(order: Commission, id: UUID, count: Int, goods: List<ItemStack> = emptyList(),
                privateNames: List<String> = order.privateNames): Commission? {
        if (orders[order.id] !== order || id != order.worker || order.state != CommissionState.ACCEPTED ||
            count !in 1..(order.quantity - order.delivered)) return null
        val storage = if (order.terms.mode == MatchMode.EXACT) order.storage else {
            if (goods.sumOf { it.count } != count || goods.any { !order.terms.matches(order.item, it) }) return null
            order.storage.copy(cargo = order.storage.cargo + goods.map { it.copy() })
        }
        val progress = order.copy(delivered = order.delivered + count,
            storage = storage.copy(privateNames = privateNames, notifyBuyer = true,
                notifyWorker = order.delivered + count == order.quantity))
        if (progress.delivered < order.quantity) return save(progress)
        if (!credit(id, order.price)) return null
        return save(progress.copy(state = CommissionState.PAID, cancellation = ""))
    }

    fun collect(order: Commission, id: UUID, count: Int): Commission? {
        if (orders[order.id] !== order || !order.canCollect(id) || count !in 1..order.remaining) return null
        var taken = count
        val storage = if (order.terms.mode == MatchMode.EXACT) order.storage else {
            val rest = order.storage.cargo.mapNotNull { stack ->
                val n = minOf(taken, stack.count)
                taken -= n
                when (n) {
                    0 -> stack
                    stack.count -> null
                    else -> stack.copyWithCount(stack.count - n)
                }
            }
            check(taken == 0)
            order.storage.copy(cargo = rest)
        }
        return save(order.copy(collected = order.collected + count, storage = storage))
    }
}
