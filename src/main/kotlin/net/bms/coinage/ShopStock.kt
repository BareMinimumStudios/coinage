package net.bms.coinage

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.Containers
import net.minecraft.world.SimpleContainer
import net.minecraft.world.WorldlyContainer
import net.minecraft.world.item.ItemStack

class ShopStock(private val shop: ShopEntity) : SimpleContainer(27), WorldlyContainer {
    override fun setChanged() {
        super.setChanged()
        shop.setChanged()
    }

    override fun getSlotsForFace(side: Direction): IntArray = if (shop.automationEnabled && this === shop.automationInventory) SLOTS else NO_SLOTS
    override fun canPlaceItemThroughFace(slot: Int, stack: ItemStack, side: Direction?): Boolean =
        shop.automationEnabled && this === shop.stock && !shop.shopBlock.pawn
    override fun canTakeItemThroughFace(slot: Int, stack: ItemStack, side: Direction): Boolean =
        shop.automationEnabled && this === shop.register && shop.shopBlock.pawn

    companion object {
        private val SLOTS = IntArray(27) { it }
        private val NO_SLOTS = intArrayOf()
    }
}

// Detach everything before spawning the first item. Drop callbacks can re-enter block removal.
internal fun ShopEntity.drainDrops(): List<ItemStack> = buildList {
    val coins = takeCoins()
    for (container in listOf(stock, register)) {
        for (slot in 0 until container.containerSize) {
            val stack = container.removeItemNoUpdate(slot)
            if (!stack.isEmpty) add(stack)
        }
    }
    if (coins > 0) add(MoneyBagItem.create(coins))
}

internal fun ShopEntity.dropContents(level: ServerLevel, pos: BlockPos) {
    for (stack in drainDrops()) {
        Containers.dropItemStack(level, pos.x + .5, pos.y + .5, pos.z + .5, stack)
    }
}

internal fun ShopEntity.collectRegister(player: ServerPlayer): Boolean {
    if (register.isEmpty) return false
    val till = InventoryTransactions.Staged(register)
    val inventory = InventoryTransactions.Staged(player.inventory)
    var collected = false
    for (slot in 0 until till.containerSize) {
        val stack = till.getItem(slot)
        if (stack.isEmpty || !shopBlock.pawn && ShopReceipts.value(stack) != 0L) continue
        val before = stack.count
        InventoryTransactions.insert(inventory, stack, 36)
        if (before != stack.count) collected = true
    }
    if (collected) {
        till.commit()
        inventory.commit()
    }
    if (!register.isEmpty) {
        val key = if (!shopBlock.pawn && register.items.any { ShopReceipts.value(it) != 0L })
            "gui.coinage.register_coins_waiting" else "gui.coinage.register_space"
        player.sendSystemMessage(Component.translatable(key))
    }
    return collected
}
