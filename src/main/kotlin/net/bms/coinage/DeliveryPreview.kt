package net.bms.coinage

import java.util.UUID
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack

internal class DeliveryPreview(order: Commission, inventory: Container, eligible: (ItemStack) -> Boolean = { true }) {
    var hidden = false
        private set
    val id: Long = UUID.randomUUID().mostSignificantBits
    private val orderId = order.id
    private val revision = order.revision
    private val slots = (0 until 36).filter {
        val stack = inventory.getItem(it)
        if (!order.terms.matches(order.item, stack)) return@filter false
        eligible(stack).also { if (!it) hidden = true }
    }
    val stacks = slots.map { inventory.getItem(it).copy() }

    fun submit(request: CommissionRequest, order: Commission, book: CommissionBook, player: UUID,
               inventory: Container): Commission? {
        if (request.preview != id || orderId != order.id || order.revision != revision ||
            request.quantity !in 1..(order.quantity - order.delivered)) return null
        var left = request.quantity
        val taken = mutableMapOf<Int, ItemStack>()
        for ((index, slot) in slots.withIndex()) {
            if (left == 0) break
            if ((request.selection and (1L shl index)) == 0L) continue
            val sample = stacks[index]
            if (!ItemStack.matches(inventory.getItem(slot), sample)) return null
            val count = minOf(left, sample.count)
            taken[slot] = sample.copyWithCount(count)
            left -= count
        }
        if (left != 0) return null
        val result = book.deliver(order, player, request.quantity, taken.values.toList()) ?: return null
        taken.forEach { (slot, stack) -> inventory.getItem(slot).shrink(stack.count) }
        inventory.setChanged()
        return result
    }
}

internal fun Commission.transferTo(inventory: Container): Int {
    var left = remaining
    var index = 0
    while (left > 0) {
        val stack = if (terms.mode == MatchMode.EXACT) item.copyWithCount(minOf(item.maxStackSize, left))
            else storage.cargo[index++].copy()
        val before = stack.count
        val fits = InventoryTransactions.insert(inventory, stack)
        left -= before - stack.count
        if (!fits) break
    }
    return remaining - left
}
