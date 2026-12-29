package net.bms.coinage

import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack
import net.minecraft.world.entity.player.Inventory

internal object BankTransactions {
    fun quickStack(bank: Container, inventory: Inventory): Boolean {
        val staged = InventoryTransactions.Staged(bank)
        val deposits = mutableListOf<Int>()
        for (slot in 0 until inventory.containerSize) {
            val stack = inventory.getItem(slot)
            if (stack.isEmpty || (stack.item !is CoinItem && stack.item !is MoneyBagItem)) continue
            if (!InventoryTransactions.insert(staged, stack.copy())) return false
            deposits.add(slot)
        }
        for (slot in deposits) inventory.setItem(slot, ItemStack.EMPTY)
        staged.commit()
        inventory.setChanged()
        return true
    }
}
