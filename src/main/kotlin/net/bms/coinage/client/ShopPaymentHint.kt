package net.bms.coinage.client

import net.bms.coinage.ClientPurseState
import net.bms.coinage.CurrencyTooltip
import net.bms.coinage.MoneyBagItem
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack

internal fun paymentHint(label: Component, stack: ItemStack, count: Long = 1): Component {
    if (stack.item !is MoneyBagItem) return label
    val hint = Component.empty().append(label)
    if (count > 1) hint.append("\n").append(Component.translatable("gui.coinage.each_bag").withStyle(ChatFormatting.GRAY))
    CurrencyTooltip.appendRows(MoneyBagItem.value(stack), ClientPurseState.rates, ChatFormatting.WHITE) {
        hint.append("\n").append(it)
    }
    return hint
}
