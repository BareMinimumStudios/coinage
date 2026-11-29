package net.bms.coinage

import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

class ShopTradeTest {
    @Test
    fun `bulk purchases use the displayed price and split stacks without changing live slots before commit`() {
        val inventory = SimpleContainer(36)
        val stock = SimpleContainer(27)
        stock.setItem(0, ItemStack(Items.WHEAT, 64))
        stock.setItem(1, ItemStack(Items.WHEAT, 16))
        val offer = ShopOffer(0, 32, ItemStack(Items.WHEAT, 8))

        val plan = ShopTrade.plan(inventory, stock, 500, 0, offer, 40, 10, pawn = false, unlimited = false)!!
        assertEquals(500 - 400L, plan.balance)
        assertEquals(400L, plan.storedCoins)
        assertEquals(64, stock.getItem(0).count)
        assertEquals(0, inventory.getItem(0).count)

        plan.apply(inventory, stock)
        assertEquals(64, inventory.getItem(0).count)
        assertEquals(16, inventory.getItem(1).count)
        assertEquals(0, stock.getItem(0).count)
        assertEquals(0, stock.getItem(1).count)
    }

    @Test
    fun `a pawn shop never removes items for an order it cannot fund or store`() {
        val inventory = SimpleContainer(36)
        val stock = SimpleContainer(1)
        inventory.setItem(0, ItemStack(Items.WHEAT, 64))
        stock.setItem(0, ItemStack(Items.WHEAT, 48))
        val offer = ShopOffer(0, 25, ItemStack(Items.WHEAT, 8))

        assertNull(ShopTrade.plan(inventory, stock, 0, 49, offer, 25, 2, pawn = true, unlimited = false))
        assertNull(ShopTrade.plan(inventory, stock, 0, 100, offer, 25, 3, pawn = true, unlimited = false))
        assertEquals(64, inventory.getItem(0).count)
        assertEquals(48, stock.getItem(0).count)

        val plan = ShopTrade.plan(inventory, stock, 0, 100, offer, 25, 2, pawn = true, unlimited = false)!!
        plan.apply(inventory, stock)
        assertEquals(48, inventory.getItem(0).count)
        assertEquals(64, stock.getItem(0).count)
        assertEquals(50L, plan.balance)
        assertEquals(50L, plan.storedCoins)
    }

    @Test
    fun `inventory capacity, exact item counts, and overflow limit whole orders`() {
        val inventory = SimpleContainer(36)
        val stock = SimpleContainer(27)
        for (slot in 0..34) inventory.setItem(slot, ItemStack(Items.DIRT, 64))
        val offer = ShopOffer(0, 1, ItemStack(Items.WHEAT, 32))
        assertNotNull(ShopTrade.plan(inventory, stock, 100, 0, offer, 1, 2, pawn = false, unlimited = true))
        assertNull(ShopTrade.plan(inventory, stock, 100, 0, offer, 1, 3, pawn = false, unlimited = true))
        assertNull(ShopTrade.total(Long.MAX_VALUE, 2))
        assertNull(ShopTrade.total(1, ShopTrade.MAX_BATCHES + 1))
    }

    companion object {
        @BeforeAll
        @JvmStatic
        fun bootstrap() {
            bootstrapShopTradeItems()
        }
    }
}
