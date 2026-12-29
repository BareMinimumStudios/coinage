package net.bms.coinage

import com.google.gson.JsonParser
import com.mojang.serialization.JsonOps
import java.util.UUID
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

class CommissionTest {
    private val buyer = UUID.randomUUID()
    private val worker = UUID.randomUUID()
    private val ledger = PurseLedger().apply { setBalance(buyer, 203) }
    private val book = ledger.commissions
    private val order = Commission(UUID.randomUUID(), buyer, "Rowan", ItemStack(Items.GOLDEN_APPLE), 12, 203, 10)

    @Test
    fun `only funded orders can be signed and the signer cannot be the customer`() {
        assertFalse(book.fund(order.copy(price = 204)))
        assertFalse(book.fund(order.copy(price = -1)))
        assertEquals(203L, ledger.balance(buyer))
        assertTrue(book.fund(order))
        assertFalse(book.fund(order))
        assertNull(book.accept(order, buyer, "Rowan"))
        assertEquals(0L, ledger.balance(buyer))
        assertTrue(book.decline(order)!!.refunded)
        assertNull(book.decline(order))
        assertEquals(203L, ledger.balance(buyer))
    }

    @Test
    fun `only the last delivery pays and only the buyer can collect once`() {
        assertTrue(book.fund(order))
        val signed = book.accept(order, worker, "Hazel")!!
        assertNull(book.decline(order))
        assertNull(book.deliver(signed, buyer, 12))
        val partial = book.deliver(signed, worker, 5)!!
        assertEquals(0L, ledger.balance(worker))
        assertNull(book.deliver(signed, worker, 7))
        assertNull(book.collect(partial, buyer, 5))
        assertNull(book.deliver(partial, worker, 8))
        val paid = book.deliver(partial, worker, 7)!!
        assertEquals(203L, ledger.balance(worker))
        assertNull(book.deliver(partial, worker, 7))
        assertNull(book.cancel(paid, buyer))
        assertNull(book.collect(paid, worker, 12))
        val first = book.collect(paid, buyer, 4)!!
        assertNull(book.collect(paid, buyer, 4))
        assertTrue(book.collect(first, buyer, 8)!!.settled)
        book.expire(11)
        assertEquals(0L, ledger.balance(buyer))
    }

    @Test
    fun `both parties must cancel and partial goods return only to the supplier`() {
        assertTrue(book.fund(order))
        val signed = book.accept(order, worker, "Hazel")!!
        val partial = book.deliver(signed, worker, 3)!!
        val pending = book.cancel(partial, buyer)!!
        assertNull(book.cancel(pending, buyer))
        assertNull(book.cancel(pending, UUID.randomUUID()))
        assertEquals(0L, ledger.balance(buyer))
        val cancelled = book.cancel(pending, worker)!!
        assertEquals(203L, ledger.balance(buyer))
        assertFalse(cancelled.canCollect(buyer))
        assertTrue(book.collect(cancelled, worker, 3)!!.settled)
    }

    @Test
    fun `expired claims survive reload and refunds wait for purse capacity`() {
        assertTrue(book.fund(order))
        val signed = book.accept(order, worker, "Hazel")!!
        book.deliver(signed, worker, 1)
        val restored = PurseLedger()
        restored.commissions.restore(book.snapshot())
        restored.setBalance(buyer, Long.MAX_VALUE)
        restored.commissions.expire(10)
        val expired = restored.commissions[order.id]!!
        assertTrue(expired.refundable)
        assertTrue(expired.canCollect(worker))
        restored.setBalance(buyer, 0)
        assertNull(restored.commissions.retryRefund(expired, worker))
        assertTrue(restored.commissions.retryRefund(expired, buyer)!!.refunded)
        assertNull(restored.commissions.retryRefund(expired, buyer))
        assertEquals(203L, restored.balance(buyer))
    }

    @Test
    fun `a full purse prevents settlement without changing the remaining delivery`() {
        assertTrue(book.fund(order))
        val signed = book.accept(order, worker, "Hazel")!!
        ledger.setBalance(worker, Long.MAX_VALUE)
        assertNull(book.deliver(signed, worker, 12))
        assertEquals(0, book[order.id]!!.delivered)
        ledger.setBalance(worker, Long.MAX_VALUE - 203)
        assertTrue(book.deliver(signed, worker, 12)!!.paid)
        assertEquals(Long.MAX_VALUE, ledger.balance(worker))
    }

    @Test
    fun `unreadable orders survive the next save without resetting purses`() {
        val raw = JsonParser.parseString("""[{"item":{"id":"missing:sample"},"price":203}]""")
        book.decode(CommissionBook.codec.parse(JsonOps.INSTANCE, raw).getOrThrow())
        assertTrue(book.history(buyer).isEmpty())
        assertEquals(raw, CommissionBook.codec.encodeStart(JsonOps.INSTANCE, book.encode()).getOrThrow())
        assertEquals(203L, ledger.balance(buyer))
    }

    @Test
    fun `pruning recent history never discards an uncollected delivery`() {
        assertTrue(book.fund(order))
        val active = book.accept(order, worker, "Hazel")!!
        book.deliver(active, worker, 12)
        ledger.setBalance(buyer, 203)
        repeat(21) {
            val next = order.copy(id = UUID.randomUUID())
            assertTrue(book.fund(next))
            assertTrue(book.cancel(next, buyer)!!.refunded)
        }
        assertEquals(17, book.history(buyer).size)
        assertTrue(book.history(buyer).first().canCollect(buyer))
        assertEquals(203L, ledger.balance(buyer))
    }

    companion object {
        @BeforeAll
        @JvmStatic
        fun bootstrap() = bootstrapShopTradeItems()
    }
}
