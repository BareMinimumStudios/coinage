package net.bms.coinage

import net.minecraft.world.entity.SlotAccess
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ClickAction
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

internal object CurrencyInteractions {
    // Result slots must go through vanilla pickup so their inputs are consumed.
    internal fun exchange(slot: Slot, cursor: SlotAccess, self: ItemStack, other: ItemStack,
                          replacement: ItemStack, change: ItemStack): Boolean {
        if (self.isEmpty || self === other || !slot.mayPlace(self)) return false
        if (!ItemStack.matches(slot.item, self) || !ItemStack.matches(cursor.get(), other)) return false
        if (!replacement.isEmpty && (!slot.mayPlace(replacement) ||
                replacement.count > slot.getMaxStackSize(replacement))) return false
        if (!change.isEmpty && change.count > change.maxStackSize) return false
        if (!cursor.set(change)) return false
        slot.setByPlayer(replacement)
        return true
    }

    fun click(
        self: ItemStack,
        other: ItemStack,
        slot: Slot,
        action: ClickAction,
        player: Player,
        cursor: SlotAccess
    ): Boolean {
        if (!slot.mayPickup(player) || self.count > self.maxStackSize || other.count > other.maxStackSize) return false
        val item = self.item
        val rates = CurrencyValues.current()
        if (action == ClickAction.SECONDARY && other.isEmpty) {
            val result = if (item is CoinItem && item.tier != CoinTier.BRONZE) {
                val lower = CoinageItems.descending.first { it.tier.ordinal == item.tier.ordinal - 1 }
                val count = item.denomination / lower.denomination
                if (count > 100) return false
                self.copyWithCount(self.count - 1) to ItemStack(lower, count.toInt())
            } else if (item is MoneyBagItem) {
                if (self.count != 1) return false
                val amount = PurseTransactions.value(self) ?: return false
                val coin = CoinageItems.descending.firstOrNull { rates.value(it.tier) <= amount } ?: return false
                val count = minOf(amount / coin.denomination, 100).toInt()
                val remainder = amount - count * coin.denomination
                (if (remainder == 0L) ItemStack.EMPTY else MoneyBagItem.create(remainder)) to ItemStack(coin, count)
            } else return false
            return exchange(slot, cursor, self, other, result.first, result.second)
        }
        if (action != ClickAction.PRIMARY || other.isEmpty) return false
        if (item is CoinItem && item.tier == CoinTier.PLATINUM &&
            ItemStack.isSameItemSameComponents(self, other) && self.count + other.count <= self.maxStackSize
        ) return false

        val ownValue = PurseTransactions.value(self) ?: return false
        val otherValue = PurseTransactions.value(other) ?: return false
        if (ownValue <= 0 || otherValue <= 0 || ownValue > Long.MAX_VALUE - otherValue) return false
        if (item is CoinItem && other.item === item && item.tier != CoinTier.PLATINUM) {
            val upper = CoinageItems.descending.first { it.tier.ordinal == item.tier.ordinal + 1 }
            val ratio = upper.denomination / item.denomination
            val total = self.count + other.count
            if (total >= ratio) {
                val compacted = ItemStack(upper, (total / ratio).toInt())
                val change = if (total % ratio == 0L) ItemStack.EMPTY else ItemStack(item, (total % ratio).toInt())
                return exchange(slot, cursor, self, other, compacted, change)
            }
            return false
        }
        return exchange(slot, cursor, self, other, MoneyBagItem.create(ownValue + otherValue), ItemStack.EMPTY)
    }
}
