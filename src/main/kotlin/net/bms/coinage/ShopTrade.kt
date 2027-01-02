package net.bms.coinage

import net.bms.coinage.InventoryTransactions.Staged
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack

internal object ShopTrade {
    const val MAX_BATCHES = 64
    const val OFFERS_PER_PAGE = 3
    const val UNLIMITED = -1

    enum class Failure(val key: String) {
        PRICE_CHANGED("price_changed"),
        OFFER_CHANGED("offer_changed"),
        ORDER_LIMIT("order_limit"),
        SOLD_OUT("sold_out"),
        SHOP_FUNDS("shop_funds"),
        SHOP_BALANCE("shop_balance"),
        REGISTER_FULL("register_full"),
        PAYMENT_MISSING("payment_missing"),
        PLAYER_FUNDS("player_funds"),
        PLAYER_ITEMS("player_items"),
        PLAYER_SPACE("player_space"),
        PURSE_FULL("purse_full")
    }

    sealed interface Result
    data class Rejected(val reason: Failure) : Result

    class Plan(
        private val player: Staged,
        private val stock: Staged,
        val balance: Long,
        val storedCoins: Long,
        private val register: Staged? = null
    ) : Result {
        private var committed = false

        fun commit(): Boolean {
            if (committed) return false
            committed = true
            stock.commit()
            player.commit()
            register?.commit()
            return true
        }
    }

    fun step(batches: Int, delta: Int): Int =
        (batches.coerceIn(1, MAX_BATCHES) + delta.coerceIn(-1, 1)).coerceIn(1, MAX_BATCHES)

    fun total(unitPrice: Long, batches: Int): Long? =
        if (unitPrice > 0 && batches in 1..MAX_BATCHES && unitPrice <= Long.MAX_VALUE / batches) unitPrice * batches else null

    fun plan(
        inventory: Container, stock: Container, balance: Long, storedCoins: Long,
        offer: ShopOffer, unitPrice: Long, batches: Int, pawn: Boolean, unlimited: Boolean, till: Container? = null
    ): Plan? = evaluate(inventory, stock, balance, storedCoins, offer, unitPrice, batches, pawn, unlimited, till) as? Plan

    fun evaluate(
        inventory: Container, stock: Container, balance: Long, storedCoins: Long,
        offer: ShopOffer, unitPrice: Long, batches: Int, pawn: Boolean, unlimited: Boolean, till: Container? = null
    ): Result {
        val price = total(unitPrice, batches) ?: return Rejected(Failure.ORDER_LIMIT)
        if (offer.stack.isEmpty || offer.stack.count > offer.stack.maxStackSize ||
            offer.stack.count > Int.MAX_VALUE / batches || balance < 0 || storedCoins < 0 ||
            inventory === stock || inventory === till || stock === till) return Rejected(Failure.OFFER_CHANGED)
        if (offer.barter) {
            if (unitPrice != offer.payment.count.toLong() || price > Int.MAX_VALUE) return Rejected(Failure.OFFER_CHANGED)
            val credit = if (pawn) 0L else ShopReceipts.value(offer.payment)
                ?: return Rejected(Failure.SHOP_BALANCE)
            if (credit > (Long.MAX_VALUE - storedCoins) / batches) return Rejected(Failure.SHOP_BALANCE)
            val player = Staged(inventory)
            val merchandise = Staged(stock)
            val register = if (credit > 0) null else till?.let(::Staged)
            val goods = offer.stack.copyWithCount(offer.stack.count * batches)
            val payment = offer.payment.copyWithCount(price.toInt())
            val incoming = if (pawn) goods else payment
            val outgoing = if (pawn) payment else goods
            if (!InventoryTransactions.removeMatching(player, incoming, minOf(36, player.containerSize)))
                return Rejected(if (pawn) Failure.PLAYER_ITEMS else Failure.PAYMENT_MISSING)
            if (!unlimited && !InventoryTransactions.removeMatching(merchandise, outgoing)) return Rejected(Failure.SOLD_OUT)
            if (credit == 0L && (pawn || !unlimited) && (register == null || !InventoryTransactions.insert(register, incoming)))
                return Rejected(Failure.REGISTER_FULL)
            if (!InventoryTransactions.insert(player, outgoing, minOf(36, player.containerSize))) return Rejected(Failure.PLAYER_SPACE)
            return Plan(player, merchandise, balance, storedCoins + credit * batches, register)
        }
        if (pawn && !unlimited && storedCoins < price) return Rejected(Failure.SHOP_FUNDS)
        if (pawn && balance > Long.MAX_VALUE - price) return Rejected(Failure.PURSE_FULL)
        if (!pawn && storedCoins > Long.MAX_VALUE - price) return Rejected(Failure.SHOP_BALANCE)
        val playerCopy = Staged(inventory)
        val stockCopy = Staged(stock)
        val template = offer.stack
        val items = template.copyWithCount(template.count * batches)
        if (pawn) {
            if (!InventoryTransactions.removeMatching(playerCopy, items, 36)) return Rejected(Failure.PLAYER_ITEMS)
            val register = till?.let(::Staged) ?: return Rejected(Failure.REGISTER_FULL)
            if (!InventoryTransactions.insert(register, items)) return Rejected(Failure.REGISTER_FULL)
            return Plan(playerCopy, stockCopy, balance + price, if (unlimited) storedCoins else storedCoins - price, register)
        }
        val payment = CurrencyPayment.plan(playerCopy, balance, price) ?: return Rejected(Failure.PLAYER_FUNDS)
        payment.apply(playerCopy)
        if (!unlimited && !InventoryTransactions.removeMatching(stockCopy, items)) return Rejected(Failure.SOLD_OUT)
        if (!InventoryTransactions.insert(playerCopy, items, 36)) return Rejected(Failure.PLAYER_SPACE)
        return Plan(playerCopy, stockCopy, payment.balance, storedCoins + price)
    }

    fun availableUnits(stock: Container, coins: Long, offer: ShopOffer, price: Long, pawn: Boolean, unlimited: Boolean, till: Container? = null): Int {
        if (price <= 0 || offer.stack.isEmpty) return 0
        val credit = when {
            pawn -> 0L
            offer.barter -> ShopReceipts.value(offer.payment) ?: return 0
            else -> price
        }
        val room = if (credit > 0) (Long.MAX_VALUE - coins) / credit else Long.MAX_VALUE
        if (unlimited && !pawn) return if (room > 0) UNLIMITED else 0
        val batches = when {
            unlimited -> Long.MAX_VALUE
            pawn && !offer.barter -> coins / price
            else -> {
                val outgoing = if (pawn) offer.payment else offer.stack
                val supply = (0 until stock.containerSize).sumOf { slot ->
                    val item = stock.getItem(slot)
                    if (ItemStack.isSameItemSameComponents(item, outgoing)) item.count else 0
                }
                (supply / outgoing.count).toLong()
            }
        }
        if (credit > 0) return minOf(batches, room).toInt() * offer.stack.count
        val incoming = if (pawn) offer.stack else offer.payment
        if (till == null) return 0
        return minOf(batches, registerBatches(till, incoming).toLong()).toInt() * offer.stack.count
    }

    internal fun registerBatches(till: Container, incoming: ItemStack): Int {
        if (incoming.isEmpty) return 0
        val space = (0 until till.containerSize).sumOf { slot ->
            val item = till.getItem(slot)
            if (item.isEmpty || ItemStack.isSameItemSameComponents(item, incoming))
                (minOf(till.maxStackSize, incoming.maxStackSize) - item.count).coerceAtLeast(0)
            else 0
        }
        return space / incoming.count
    }
}
