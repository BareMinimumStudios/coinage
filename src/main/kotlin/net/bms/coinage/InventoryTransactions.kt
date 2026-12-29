package net.bms.coinage

import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.item.ItemStack

internal object InventoryTransactions {
    private fun storageSize(container: Container): Int = if (container is Inventory) 36 else container.containerSize

    // Simulate transfers without notifying live slots or having to roll back a partial insert.
    class Staged(private val source: Container) : SimpleContainer(source.containerSize) {
        private var committed = false

        init {
            for (slot in 0 until source.containerSize) items[slot] = source.getItem(slot).copy()
        }

        override fun canPlaceItem(slot: Int, stack: ItemStack) = source.canPlaceItem(slot, stack)
        override fun getMaxStackSize() = source.maxStackSize

        fun commit() {
            check(!committed)
            committed = true
            var changed = false
            for (slot in 0 until containerSize) {
                val stack = getItem(slot)
                if (ItemStack.matches(source.getItem(slot), stack)) continue
                source.setItem(slot, stack)
                changed = true
            }
            if (changed) source.setChanged()
        }
    }

    // A modded merchant may refuse removal. Never refund a stack still present in the input.
    fun takePayment(inputs: Container, slot: Int, expected: ItemStack): Boolean {
        if (expected.isEmpty || !ItemStack.matches(inputs.getItem(slot), expected)) return false
        val payment = expected.copy()
        val removed = inputs.removeItemNoUpdate(slot)
        if (!inputs.getItem(slot).isEmpty) return false
        if (ItemStack.matches(payment, removed)) return true
        if (!removed.isEmpty) inputs.setItem(slot, removed)
        return false
    }

    fun insert(container: Container, incoming: ItemStack, limit: Int = storageSize(container)): Boolean {
        if (incoming.isEmpty) return false
        for (emptySlots in listOf(false, true)) {
            for (slot in 0 until minOf(limit, container.containerSize)) {
                val stack = container.getItem(slot)
                if (stack.isEmpty != emptySlots || !container.canPlaceItem(slot, incoming)) continue
                if (!stack.isEmpty && !ItemStack.isSameItemSameComponents(stack, incoming)) continue
                val capacity = minOf(container.maxStackSize, incoming.maxStackSize) - stack.count
                val count = minOf(capacity, incoming.count)
                if (count <= 0) continue
                if (stack.isEmpty) container.setItem(slot, incoming.copyWithCount(count)) else stack.grow(count)
                incoming.shrink(count)
                container.setChanged()
                if (incoming.isEmpty) return true
            }
        }
        return false
    }

    fun removeMatching(container: Container, template: ItemStack, limit: Int = storageSize(container)): Boolean {
        if (template.isEmpty) return false
        var remaining = template.count
        for (slot in 0 until minOf(limit, container.containerSize)) {
            val stack = container.getItem(slot)
            if (!ItemStack.isSameItemSameComponents(stack, template)) continue
            val take = minOf(stack.count, remaining)
            stack.shrink(take)
            remaining -= take
            if (remaining == 0) {
                container.setChanged()
                return true
            }
        }
        return false
    }
}
