package net.bms.coinage

import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer

internal object ShopTrade {
    const val MAX_BATCHES = 64

    data class Plan(val player: SimpleContainer, val stock: SimpleContainer, val balance: Long, val storedCoins: Long) {
        fun apply(inventory: Container, shop: Container) {
            InventoryTransactions.applyChanges(inventory, player)
            InventoryTransactions.applyChanges(shop, stock)
        }
    }

    fun total(unitPrice: Long, batches: Int): Long? =
        if (unitPrice > 0 && batches in 1..MAX_BATCHES && unitPrice <= Long.MAX_VALUE / batches) unitPrice * batches else null

    fun plan(
        inventory: Container, stock: Container, balance: Long, storedCoins: Long,
        offer: ShopOffer, unitPrice: Long, batches: Int, pawn: Boolean, unlimited: Boolean
    ): Plan? {
        val price = total(unitPrice, batches) ?: return null
        if (pawn && ((!unlimited && storedCoins < price) || balance > Long.MAX_VALUE - price)) return null
        if (!pawn && storedCoins > Long.MAX_VALUE - price) return null
        val playerCopy = copy(inventory)
        val stockCopy = copy(stock)
        val template = offer.stack
        val items = template.copyWithCount(template.count * batches)
        if (pawn) {
            if (!InventoryTransactions.removeMatching(playerCopy, items, 36)) return null
            if (!unlimited && !InventoryTransactions.insert(stockCopy, items)) return null
            return Plan(playerCopy, stockCopy, balance + price, if (unlimited) storedCoins else storedCoins - price)
        }
        val payment = CurrencyPayment.plan(playerCopy, balance, price) ?: return null
        payment.apply(playerCopy)
        if (!unlimited && !InventoryTransactions.removeMatching(stockCopy, items)) return null
        if (!InventoryTransactions.insert(playerCopy, items, 36)) return null
        return Plan(playerCopy, stockCopy, payment.balance, storedCoins + price)
    }

    private fun copy(container: Container): SimpleContainer = SimpleContainer(container.containerSize).also { copy ->
        for (slot in 0 until container.containerSize) copy.items[slot] = container.getItem(slot).copy()
    }
}
