package net.bms.coinage

import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.ItemStack

internal object ShopReceipts {
    // Zero means an item payment. Null means the value cannot fit in a balance.
    fun value(stack: ItemStack): Long? {
        if (stack.item is MoneyBagItem && MoneyBagItem.value(stack) == 0L) return 0L
        return PurseTransactions.value(stack)
    }

    // Only seller registers contain payments. Never convert merchandise or pawn purchases.
    fun deposit(
        register: SimpleContainer, balance: Long, pawn: Boolean,
        valueOf: (ItemStack) -> Long? = ::value
    ): Long {
        if (pawn || register.isEmpty) return balance
        var coins = balance
        for (slot in 0 until register.containerSize) {
            val stack = register.getItem(slot)
            if (stack.isEmpty) continue
            val amount = valueOf(stack) ?: continue
            if (amount <= 0L || coins > Long.MAX_VALUE - amount) continue
            // Clearing the exact stack makes saving and reloading the same register idempotent.
            if (InventoryTransactions.takePayment(register, slot, stack)) coins += amount
        }
        return coins
    }
}
