package net.bms.coinage

import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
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

    data class Plan(val player: SimpleContainer, val stock: SimpleContainer, val balance: Long, val storedCoins: Long, val register: SimpleContainer? = null) : Result {
        fun apply(inventory: Container, shop: Container, till: Container? = null) {
            if (register != null) InventoryTransactions.applyChanges(requireNotNull(till), register)
            InventoryTransactions.applyChanges(inventory, player)
            InventoryTransactions.applyChanges(shop, stock)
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
        if (offer.barter) {
            if (unitPrice != offer.payment.count.toLong() || price > Int.MAX_VALUE) return Rejected(Failure.OFFER_CHANGED)
            val player = copy(inventory)
            val merchandise = copy(stock)
            val register = till?.let(::copy)
            val goods = offer.stack.copyWithCount(offer.stack.count * batches)
            val payment = offer.payment.copyWithCount(price.toInt())
            val incoming = if (pawn) goods else payment
            val outgoing = if (pawn) payment else goods
            if (!InventoryTransactions.removeMatching(player, incoming, minOf(36, player.containerSize)))
                return Rejected(if (pawn) Failure.PLAYER_ITEMS else Failure.PAYMENT_MISSING)
            if (!unlimited && !InventoryTransactions.removeMatching(merchandise, outgoing)) return Rejected(Failure.SOLD_OUT)
            if ((pawn || !unlimited) && (register == null || !InventoryTransactions.insert(register, incoming)))
                return Rejected(Failure.REGISTER_FULL)
            if (!InventoryTransactions.insert(player, outgoing, minOf(36, player.containerSize))) return Rejected(Failure.PLAYER_SPACE)
            return Plan(player, merchandise, balance, storedCoins, register)
        }
        if (pawn && !unlimited && storedCoins < price) return Rejected(Failure.SHOP_FUNDS)
        if (pawn && balance > Long.MAX_VALUE - price) return Rejected(Failure.PURSE_FULL)
        if (!pawn && storedCoins > Long.MAX_VALUE - price) return Rejected(Failure.SHOP_BALANCE)
        val playerCopy = copy(inventory)
        val stockCopy = copy(stock)
        val template = offer.stack
        val items = template.copyWithCount(template.count * batches)
        if (pawn) {
            if (!InventoryTransactions.removeMatching(playerCopy, items, 36)) return Rejected(Failure.PLAYER_ITEMS)
            val register = till?.let(::copy) ?: return Rejected(Failure.REGISTER_FULL)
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
        if (unlimited && !pawn) return UNLIMITED
        if (price <= 0 || offer.stack.isEmpty) return 0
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
        if (!pawn && !offer.barter) {
            return minOf(batches, (Long.MAX_VALUE - coins) / price).toInt() * offer.stack.count
        }
        val incoming = if (pawn) offer.stack else offer.payment
        if (till == null) return 0
        return minOf(batches, registerBatches(till, incoming).toLong()).toInt() * offer.stack.count
    }

    internal fun registerBatches(till: Container, incoming: ItemStack): Int {
        val space = (0 until till.containerSize).sumOf { slot ->
            val item = till.getItem(slot)
            if (item.isEmpty || ItemStack.isSameItemSameComponents(item, incoming))
                (minOf(till.maxStackSize, incoming.maxStackSize) - item.count).coerceAtLeast(0)
            else 0
        }
        return space / incoming.count
    }

    private fun copy(container: Container): SimpleContainer = SimpleContainer(container.containerSize).also { copy ->
        for (slot in 0 until container.containerSize) copy.items[slot] = container.getItem(slot).copy()
    }
}
