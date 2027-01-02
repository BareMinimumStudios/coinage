package net.bms.coinage

import net.bms.coinage.client.ShopTips
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.network.chat.Component
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.SlotAccess
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

class ShopTradeTest {
    @Test
    fun `step buttons adjust whole offers within the trade limits`() {
        assertEquals(1, ShopTrade.step(1, -1))
        assertEquals(2, ShopTrade.step(1, 1))
        assertEquals(8, 4 * ShopTrade.step(3, -1))
        assertEquals(500L, ShopTrade.total(250L, ShopTrade.step(1, 1)))
        assertEquals(ShopTrade.MAX_BATCHES, ShopTrade.step(ShopTrade.MAX_BATCHES, 1))
    }

    @Test
    fun `only changing market prices show an arrow`() {
        fun direction(current: Long, minutes: Long?): Int {
            val item = ItemStack(Items.APPLE)
            ShopTradeControls.preview(item, 10, current, minutes, pawn = false)
            return ShopTips.movement(item)
        }
        assertEquals(1, direction(12, 10))
        assertEquals(-1, direction(8, 10))
        assertEquals(0, direction(10, 10))
        assertEquals(0, direction(12, null))
    }

    @Test
    fun registerWarningChecksTheEntirePaymentAndItsComponents() {
        val till = SimpleContainer(2)
        val payment = ItemStack(Items.EMERALD, 3)
        till.setItem(0, ItemStack(Items.EMERALD, 62))
        val token = ItemStack(Items.EMERALD)
        token.set(DataComponents.CUSTOM_NAME, Component.literal("Token"))
        till.setItem(1, token)
        assertEquals(0, ShopTrade.registerBatches(till, payment))
        till.setItem(1, ItemStack(Items.EMERALD, 63))
        assertEquals(1, ShopTrade.registerBatches(till, payment))
        till.setItem(0, ItemStack.EMPTY)
        assertEquals(21, ShopTrade.registerBatches(till, payment))
    }

    @Test
    fun onlyCountersAllowMultipleOffers() {
        for (design in ShopDesign.entries) {
            assertEquals(true, design.accepts(1))
            assertEquals(design == ShopDesign.COUNTER, design.accepts(2))
        }
    }

    @Test
    fun `existing payments credit once and leave merchandise and pawn purchases alone`() {
        val till = SimpleContainer(3)
        till.setItem(0, ItemStack(Items.PAPER, 20))
        till.setItem(1, ItemStack(Items.GOLDEN_APPLE))
        till.setItem(2, ItemStack(Items.EMERALD, 6))
        // The unit test registry contains vanilla items only. Model two currency values and a barter item.
        fun value(stack: ItemStack) = when (stack.item) {
            Items.PAPER -> 100L * stack.count
            Items.GOLDEN_APPLE -> 405L
            else -> 0L
        }
        assertEquals(43L, ShopReceipts.deposit(till, 43, true, ::value))
        val balance = ShopReceipts.deposit(till, 43, false, ::value)
        assertEquals(2448L, balance)
        assertTrue(till.getItem(0).isEmpty)
        assertTrue(till.getItem(1).isEmpty)
        assertEquals(6, till.countItem(Items.EMERALD))
        assertEquals(balance, ShopReceipts.deposit(till, balance, false, ::value))
    }

    @Test
    fun `a register that cannot release a payment or fit its value keeps the payment`() {
        val till = object : SimpleContainer(1) {
            var locked = true
            override fun removeItemNoUpdate(slot: Int): ItemStack =
                if (locked) getItem(slot).copy() else super.removeItemNoUpdate(slot)
        }
        till.setItem(0, ItemStack(Items.PAPER))
        assertEquals(5L, ShopReceipts.deposit(till, 5, false) { 10L })
        till.locked = false
        assertEquals(5L, ShopReceipts.deposit(till, 5, false) { Long.MAX_VALUE })
        assertEquals(5L, ShopReceipts.deposit(till, 5, false) { null })
        assertEquals(1, till.countItem(Items.PAPER))
        assertEquals(Long.MAX_VALUE, ShopReceipts.deposit(till, 0, false) { Long.MAX_VALUE })
        assertTrue(till.isEmpty)
        assertEquals(0L, ShopReceipts.deposit(till, 0, false) { Long.MAX_VALUE })
    }

    @Test
    fun barterMovesExactItemsToTheRegisterWithoutTouchingCoins() {
        val player = SimpleContainer(36)
        val stock = SimpleContainer(27)
        val till = SimpleContainer(1)
        val token = ItemStack(Items.PAPER, 2)
        token.set(DataComponents.CUSTOM_NAME, Component.literal("Market token"))
        val offer = ShopOffer(0, 2, ItemStack(Items.APPLE, 3), token)
        fun order() = ShopTrade.evaluate(player, stock, 99, 21, offer, 2, 2, false, false, till)
        player.setItem(0, ItemStack(Items.PAPER, 4))
        stock.setItem(0, ItemStack(Items.APPLE, 6))
        assertEquals(ShopTrade.Rejected(ShopTrade.Failure.PAYMENT_MISSING), order())
        player.setItem(0, token.copyWithCount(4))
        till.setItem(0, ItemStack(Items.STONE, 64))
        assertEquals(ShopTrade.Rejected(ShopTrade.Failure.REGISTER_FULL), order())
        assertEquals(4, player.getItem(0).count)
        assertEquals(6, stock.getItem(0).count)
        till.clearContent()
        val plan = order() as ShopTrade.Plan
        assertEquals(99L, plan.balance)
        assertEquals(21L, plan.storedCoins)
        assertTrue(plan.commit())
        assertEquals(true, stock.isEmpty)
        assertEquals(6, player.getItem(0).count)
        assertEquals(true, ItemStack.matches(token.copyWithCount(4), till.getItem(0)))
    }

    @Test
    fun pawnBarterPaysFromStockAndStoresThePurchaseSeparately() {
        val player = SimpleContainer(36)
        val stock = SimpleContainer(27)
        val till = SimpleContainer(1)
        val offer = ShopOffer(0, 2, ItemStack(Items.WHEAT, 5), ItemStack(Items.EMERALD, 2))
        player.setItem(0, offer.stack.copy())
        stock.setItem(0, offer.payment.copy())
        val plan = ShopTrade.evaluate(player, stock, 0, 0, offer, 2, 1, true, false, till) as ShopTrade.Plan
        assertTrue(plan.commit())
        assertEquals(true, ItemStack.matches(offer.payment, player.getItem(0)))
        assertEquals(true, ItemStack.matches(offer.stack, till.getItem(0)))
        assertEquals(true, stock.isEmpty)
    }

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

        assertTrue(plan.commit())
        assertEquals(64, inventory.getItem(0).count)
        assertEquals(16, inventory.getItem(1).count)
        assertEquals(0, stock.getItem(0).count)
        assertEquals(0, stock.getItem(1).count)
    }

    @Test
    fun `a pawn shop never removes items for an order it cannot fund or store`() {
        val inventory = SimpleContainer(36)
        val stock = SimpleContainer(1)
        val till = SimpleContainer(1)
        stock.setItem(0, ItemStack(Items.EMERALD, 64))
        inventory.setItem(0, ItemStack(Items.WHEAT, 64))
        till.setItem(0, ItemStack(Items.WHEAT, 48))
        val offer = ShopOffer(0, 25, ItemStack(Items.WHEAT, 8))

        assertNull(ShopTrade.plan(inventory, stock, 0, 49, offer, 25, 2, pawn = true, unlimited = false, till = till))
        assertNull(ShopTrade.plan(inventory, stock, 0, 100, offer, 25, 3, pawn = true, unlimited = false, till = till))
        assertEquals(64, inventory.getItem(0).count)
        assertEquals(48, till.getItem(0).count)

        val plan = ShopTrade.plan(inventory, stock, 0, 100, offer, 25, 2, pawn = true, unlimited = false, till = till)!!
        assertTrue(plan.commit())
        assertEquals(Items.EMERALD, stock.getItem(0).item)
        assertEquals(48, inventory.getItem(0).count)
        assertEquals(64, till.getItem(0).count)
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

    @Test
    fun `shop lines override italic lore defaults without restyling original descriptions`() {
        val original = Component.literal("Handmade").withStyle(ChatFormatting.ITALIC)
        val price = Component.literal("Price").withStyle(ChatFormatting.GOLD)
        val lines = menuLore(listOf(price), listOf(original)).lines()
        val vanilla = original.style
        assertEquals(true, lines.first().style.applyTo(vanilla).isItalic)
        assertEquals(false, lines.last().style.applyTo(vanilla).isItalic)
        assertEquals(price.style.color, lines.last().style.color)
    }

    @Test
    fun `full item lore still leaves room for the offer preview`() {
        val original = List(256) { Component.literal(it.toString()) }
        val lines = menuLore(listOf(Component.literal("Price")), original).lines()
        assertEquals(256, lines.size)
        assertEquals("Price", lines.last().string)
        assertEquals("255", original.last().string)
    }

    @Test
    fun `market tooltip colors follow the player side of the trade`() {
        val offer = ItemStack(Items.WHEAT)
        ShopTradeControls.preview(offer, 10, 12, 3, pawn = false)
        val retail = offer.get(DataComponents.LORE)!!.lines()
        assertEquals(Component.literal("").withStyle(ChatFormatting.GOLD).style.color, retail[0].style.color)
        assertEquals(Component.literal("").withStyle(ChatFormatting.RED).style.color, retail[2].siblings.single().style.color)
        assertEquals(Component.literal("").withStyle(ChatFormatting.AQUA).style.color, retail[3].style.color)

        val pawnOffer = ItemStack(Items.WHEAT)
        ShopTradeControls.preview(pawnOffer, 10, 12, null, pawn = true)
        val pawn = pawnOffer.get(DataComponents.LORE)!!.lines()
        assertEquals(Component.literal("").withStyle(ChatFormatting.GREEN).style.color, pawn[2].siblings.single().style.color)
        assertEquals(3, pawn.size)

        val fixedOffer = ItemStack(Items.WHEAT)
        ShopTradeControls.preview(fixedOffer, 10, 10, null, pawn = false)
        assertEquals(2, fixedOffer.get(DataComponents.LORE)!!.lines().size)
    }

    @Test
    fun `a quote preserves which quantity control the player selected`() {
        val quote = ItemStack(Items.WHEAT)
        ShopEditorData.markOrderPreview(quote, 64, 352, 39)
        assertEquals(64, ShopEditorData.previewUnits(quote))
        assertEquals(352L, ShopEditorData.previewTotal(quote))
        assertEquals(39, ShopEditorData.previewQuantitySlot(quote))
    }

    @Test
    fun `availability counts complete bundles and limits buyback by funds and storage`() {
        val stock = SimpleContainer(1)
        val offer = ShopOffer(0, 25, ItemStack(Items.WHEAT, 8))
        stock.setItem(0, ItemStack(Items.WHEAT, 51))
        assertEquals(48, ShopTrade.availableUnits(stock, 0, offer, 25, pawn = false, unlimited = false))
        val till = SimpleContainer(1)
        till.setItem(0, ItemStack(Items.WHEAT, 51))
        assertEquals(8, ShopTrade.availableUnits(stock, 100, offer, 25, pawn = true, unlimited = false, till = till))
        assertEquals(0, ShopTrade.availableUnits(stock, 24, offer, 25, pawn = true, unlimited = false, till = till))
        assertEquals(8, ShopTrade.availableUnits(stock, 0, offer, 25, pawn = true, unlimited = true, till = till))
        till.setItem(0, ItemStack(Items.DIRT, 64))
        assertEquals(0, ShopTrade.availableUnits(stock, 100, offer, 25, true, false, till))
        assertEquals(0, ShopTrade.availableUnits(stock, 0, offer, 25, true, true, till))
    }

    @Test
    fun `rejections distinguish missing stock and funds from capacity problems`() {
        val inventory = SimpleContainer(36)
        val stock = SimpleContainer(1)
        val offer = ShopOffer(0, 25, ItemStack(Items.WHEAT, 8))
        fun reason(balance: Long, stored: Long, pawn: Boolean): ShopTrade.Failure =
            (ShopTrade.evaluate(inventory, stock, balance, stored, offer, 25, 1, pawn, false) as ShopTrade.Rejected).reason
        assertEquals(ShopTrade.Failure.PLAYER_FUNDS, reason(24, 0, false))
        assertEquals(ShopTrade.Failure.SOLD_OUT, reason(25, 0, false))
        assertEquals(ShopTrade.Failure.SHOP_FUNDS, reason(0, 24, true))
        assertEquals(ShopTrade.Failure.PLAYER_ITEMS, reason(0, 25, true))
        inventory.setItem(0, ItemStack(Items.WHEAT, 8))
        stock.setItem(0, ItemStack(Items.DIRT, 64))
        assertEquals(ShopTrade.Failure.REGISTER_FULL, reason(0, 25, true))
        assertEquals(8, inventory.getItem(0).count)
    }

    @Test
    fun pawnPurchasesAlwaysUseRegisterEvenWithUnlimitedPayouts() {
        for (barter in listOf(false, true)) for (unlimited in listOf(false, true)) {
            val player = SimpleContainer(36)
            val stock = SimpleContainer(1)
            val till = SimpleContainer(1)
            val payment = if (barter) ItemStack(Items.EMERALD, 2) else ItemStack.EMPTY
            val offer = ShopOffer(0, 2, ItemStack(Items.APPLE, 4), payment)
            player.setItem(0, ItemStack(Items.APPLE, 16))
            stock.setItem(0, ItemStack(Items.EMERALD, 10))
            till.setItem(0, ItemStack(Items.DIRT, 64))
            fun order() = ShopTrade.evaluate(player, stock, 0, 20, offer, 2, 2, true, unlimited, till)
            assertEquals(ShopTrade.Failure.REGISTER_FULL, (order() as ShopTrade.Rejected).reason)
            assertEquals(16, player.getItem(0).count)
            assertEquals(10, stock.getItem(0).count)
            till.clearContent()
            val plan = order() as ShopTrade.Plan
            assertTrue(plan.commit())
            assertEquals(8, till.getItem(0).count)
            assertEquals(Items.APPLE, till.getItem(0).item)
            assertEquals(if (barter && !unlimited) 6 else 10, stock.getItem(0).count)
            assertEquals(if (barter) 0L else 4L, plan.balance)
            assertEquals(if (barter || unlimited) 20L else 16L, plan.storedCoins)
        }
    }

    @Test
    fun `a trade commits only once and cannot overwrite later inventory changes`() {
        val inventory = SimpleContainer(1)
        val stock = SimpleContainer(1)
        val offer = ShopOffer(0, 10, ItemStack(Items.APPLE))
        stock.setItem(0, offer.stack.copy())
        val plan = ShopTrade.plan(inventory, stock, 10, 0, offer, 10, 1, false, false)!!
        assertTrue(plan.commit())
        assertEquals(1, inventory.removeItemNoUpdate(0).count)
        stock.setItem(0, ItemStack(Items.EMERALD))
        assertFalse(plan.commit())
        assertTrue(inventory.isEmpty)
        assertEquals(Items.EMERALD, stock.getItem(0).item)
        assertNull(ShopTrade.plan(stock, stock, 10, 0, offer, 10, 1, false, true))
        assertNull(ShopTrade.plan(inventory, stock, 10, 0, offer.copy(stack = ItemStack.EMPTY), 10, 1, true, true))
    }

    @Test
    fun `output slots and refused or stale cursors never yield change`() {
        val source = SimpleContainer(1)
        val original = ItemStack(Items.APPLE)
        source.setItem(0, original)
        val output = object : Slot(source, 0, 0, 0) {
            override fun mayPlace(stack: ItemStack) = false
        }
        val normal = Slot(source, 0, 0, 0)
        val cursor = object : SlotAccess {
            var held = ItemStack.EMPTY
            var writable = false
            override fun get() = held
            override fun set(stack: ItemStack): Boolean {
                if (!writable) return false
                held = stack
                return true
            }
        }
        fun convert(slot: Slot) = CurrencyInteractions.exchange(slot, cursor, original, ItemStack.EMPTY,
            ItemStack.EMPTY, ItemStack(Items.EMERALD))
        assertFalse(convert(normal))
        cursor.writable = true
        assertFalse(convert(output))
        assertTrue(cursor.get().isEmpty)
        cursor.held = ItemStack(Items.STONE)
        assertFalse(convert(normal))
        assertEquals(Items.STONE, cursor.get().item)
        assertEquals(1, source.getItem(0).count)
        cursor.held = ItemStack.EMPTY
        assertTrue(convert(normal))
        assertFalse(convert(normal))
        assertTrue(source.isEmpty)
        assertEquals(1, cursor.get().count)
    }

    @Test
    fun `a merchant refund needs a real removal and cannot repeat`() {
        val payment = ItemStack(Items.EMERALD, 5)
        val inputs = object : SimpleContainer(1) {
            var locked = true
            override fun removeItemNoUpdate(slot: Int): ItemStack =
                if (locked) getItem(slot).copy() else super.removeItemNoUpdate(slot)
        }
        inputs.setItem(0, payment.copy())
        assertFalse(InventoryTransactions.takePayment(inputs, 0, payment))
        assertEquals(5, inputs.getItem(0).count)
        inputs.locked = false
        assertTrue(InventoryTransactions.takePayment(inputs, 0, payment))
        assertFalse(InventoryTransactions.takePayment(inputs, 0, payment))
        assertTrue(inputs.isEmpty)
    }

    @Test
    fun `all batch sizes conserve coins and goods across sales buybacks and barter`() {
        for (pawn in listOf(false, true)) for (barter in listOf(false, true)) {
            var successes = 0
            for (batches in 1..ShopTrade.MAX_BATCHES) {
                val inventory = SimpleContainer(4)
                val stock = SimpleContainer(3)
                val till = SimpleContainer(2)
                val payment = if (barter) ItemStack(Items.EMERALD, 2) else ItemStack.EMPTY
                val offer = ShopOffer(0, 2, ItemStack(Items.APPLE, 3), payment)
                val goods = if (pawn) inventory else stock
                val tokens = if (pawn) stock else inventory
                for (slot in 0..2) goods.setItem(slot, ItemStack(Items.APPLE, 64))
                if (barter) for (slot in 0..1) tokens.setItem(slot, ItemStack(Items.EMERALD, 64))
                fun total(item: Item) = listOf(inventory, stock, till).sumOf { it.countItem(item) }
                val plan = ShopTrade.plan(inventory, stock, 100, 100, offer, 2, batches, pawn, false, till)
                if (plan == null) {
                    assertEquals(192, goods.countItem(Items.APPLE))
                    assertTrue(till.isEmpty)
                } else {
                    assertTrue(plan.commit())
                    assertFalse(plan.commit())
                    successes++
                    assertEquals(200L, plan.balance + plan.storedCoins)
                    assertEquals(3 * batches, (if (pawn) till else inventory).countItem(Items.APPLE))
                    if (barter) assertEquals(2 * batches, (if (pawn) inventory else till).countItem(Items.EMERALD))
                }
                assertEquals(192, total(Items.APPLE))
                assertEquals(if (barter) 128 else 0, total(Items.EMERALD))
            }
            assertTrue(successes > 0)
        }
    }

    companion object {
        @BeforeAll
        @JvmStatic
        fun bootstrap() {
            bootstrapShopTradeItems()
        }
    }
}
