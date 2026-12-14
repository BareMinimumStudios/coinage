package net.bms.coinage.client

import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ChestMenu
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack
import org.anti_ad.mc.ipn.api.IPNPlayerSideOnly

/** Keep the wire layout, but don't advertise shop controls as sortable chest storage. */
@IPNPlayerSideOnly
internal class ShopClientMenu(source: ChestMenu) : AbstractContainerMenu(MenuType.GENERIC_9x6, source.containerId) {
    var stockOpen = false
    var canTakeStock = false

    init {
        source.slots.forEachIndexed { index, slot ->
            if (index >= 54) addSlot(slot)
            else addSlot(object : Slot(slot.container, index, slot.x, slot.y) {
                override fun mayPlace(stack: ItemStack) = stockOpen && index in 9..35
                override fun mayPickup(player: Player) = stockOpen && canTakeStock && index in 9..35
            })
        }
        initializeContents(source.stateId, source.items, source.carried)
    }

    override fun stillValid(player: Player) = true

    override fun quickMoveStack(player: Player, index: Int): ItemStack {
        if (!stockOpen || index !in 54..89 && (index !in 9..35 || !canTakeStock)) return ItemStack.EMPTY
        val slot = slots[index]
        val stack = slot.item
        if (stack.isEmpty) return ItemStack.EMPTY
        val original = stack.copy()
        val moved = if (index < 54) moveItemStackTo(stack, 54, 90, true)
            else moveItemStackTo(stack, 9, 36, false)
        if (!moved) return ItemStack.EMPTY
        if (stack.isEmpty) slot.set(ItemStack.EMPTY) else slot.setChanged()
        return original
    }
}
