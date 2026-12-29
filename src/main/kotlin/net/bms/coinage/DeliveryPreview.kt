package net.bms.coinage

import java.util.UUID
import net.minecraft.world.Container
import net.minecraft.world.item.ItemStack

internal class DeliveryPreview(
    order: Commission,
    inventory: Container,
    private val privateNames: List<String> = order.privateNames,
    eligible: (ItemStack) -> Boolean = { true }
) {
    var hidden = false
        private set
    val id: Long = UUID.randomUUID().mostSignificantBits
    private val orderId = order.id
    private val revision = order.revision
    // Compare and escrow the original stack. Only show the supplier what the buyer will receive.
    private data class Entry(val slot: Int, val original: ItemStack, val shown: ItemStack)
    private val entries = (0 until 36).mapNotNull { slot ->
        val stack = inventory.getItem(slot)
        if (!order.terms.matches(order.item, stack)) return@mapNotNull null
        val original = stack.copy()
        val shown = if (privateNames.isEmpty()) original else original.copy().apply { maskMaker(privateNames) }
        if (eligible(shown)) Entry(slot, original, shown) else {
            hidden = true
            null
        }
    }
    val stacks = entries.map { it.shown }

    fun submit(request: CommissionRequest, order: Commission, book: CommissionBook, player: UUID,
               inventory: Container): Commission? {
        if (request.preview != id || orderId != order.id || order.revision != revision ||
            request.quantity !in 1..(order.quantity - order.delivered)) return null
        var left = request.quantity
        val taken = mutableMapOf<Int, ItemStack>()
        for ((index, entry) in entries.withIndex()) {
            if (left == 0) break
            if ((request.selection and (1L shl index)) == 0L) continue
            val slot = entry.slot
            val sample = entry.original
            if (!ItemStack.matches(inventory.getItem(slot), sample)) return null
            val count = minOf(left, sample.count)
            taken[slot] = sample.copyWithCount(count)
            left -= count
        }
        if (left != 0) return null
        val result = book.deliver(order, player, request.quantity, taken.values.toList(), privateNames) ?: return null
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
        // Cancelled and expired orders return the supplier's original attribution.
        if (paid) stack.maskMaker(privateNames)
        val before = stack.count
        val fits = InventoryTransactions.insert(inventory, stack)
        left -= before - stack.count
        if (!fits) break
    }
    return remaining - left
}
