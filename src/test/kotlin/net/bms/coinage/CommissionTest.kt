package net.bms.coinage

import com.google.gson.JsonParser
import com.mojang.serialization.JsonOps
import java.util.UUID
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.SimpleContainer
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.CustomData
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
    fun `replacement keeps escrow and restricts signing to the original invited account`() {
        val invite = order.copy(storage = OrderStorage(recipient = worker.toString(), recipientName = "Hazel", seal = "original"))
        assertTrue(book.fund(invite))
        assertNull(book.reissue(invite, worker))
        val replacement = book.reissue(invite, buyer)!!
        assertFalse(replacement.storage.seal == invite.storage.seal)
        assertFalse(replacement.revision == invite.revision)
        assertEquals(replacement.revision, replacement.visibleTo(buyer).revision)
        assertEquals("Hazel", replacement.visibleTo(buyer).supplier)
        assertEquals("", replacement.visibleTo(worker).supplier)
        assertEquals(OrderStorage(issue = 1), replacement.visibleTo(worker).storage)
        assertEquals(0L, ledger.balance(buyer))
        assertNull(book.reissue(invite, buyer))
        assertNull(book.accept(invite, worker, "Hazel"))
        assertNull(book.accept(replacement, UUID.randomUUID(), "Hazel"))
        assertNull(book.decline(replacement, UUID.randomUUID()))
        val signed = book.accept(replacement, worker, "Anonymous")!!
        assertNull(book.reissue(signed, buyer))
        assertEquals("Anonymous", signed.visibleTo(buyer).supplier)
    }

    @Test
    fun `operator refund returns partial goods once and survives a full purse`() {
        assertTrue(book.fund(order))
        val partial = book.deliver(book.accept(order, worker, "Hazel")!!, worker, 4)!!
        ledger.setBalance(buyer, Long.MAX_VALUE)
        val closed = book.resolve(partial)!!
        assertNull(book.resolve(partial))
        assertNull(book.resolve(closed))
        assertTrue(closed.refundable)
        assertTrue(closed.canCollect(worker))
        assertFalse(closed.canCollect(buyer))
        assertNull(book.deliver(closed, worker, 8))
        ledger.setBalance(buyer, 0)
        val refunded = book.retryRefund(closed, buyer)!!
        assertTrue(book.collect(refunded, worker, 4)!!.settled)
        assertEquals(203L, ledger.balance(buyer))
        assertEquals(0L, ledger.balance(worker))
    }

    @Test
    fun `offline batches collapse into one saved notification for each player`() {
        assertTrue(book.fund(order))
        val partial = book.deliver(book.accept(order, worker, "Hazel")!!, worker, 4)!!
        val paid = book.deliver(partial, worker, 8)!!
        assertNull(book.resolve(paid))
        val encoded = OrderStorage.codec.encodeStart(JsonOps.INSTANCE, paid.storage).getOrThrow()
        val storage = OrderStorage.codec.parse(JsonOps.INSTANCE, encoded).getOrThrow()
        val restored = PurseLedger().commissions
        restored.restore(listOf(paid.copy(storage = storage)))
        val messages = mutableListOf<UUID>()
        for (player in listOf(buyer, worker, buyer, worker)) {
            restored.notifyPending(player) {
                assertTrue(it.paid)
                assertEquals(12, it.delivered)
                messages += player
            }
        }
        assertEquals(listOf(buyer, worker), messages)
        restored.restore(restored.snapshot())
        restored.notifyPending(buyer) { error("duplicate alert") }
        restored.notifyPending(worker) { error("duplicate alert") }
    }

    @Test
    fun `only funded orders can be signed and the signer cannot be the customer`() {
        assertFalse(book.fund(order.copy(price = 204)))
        assertFalse(book.fund(order.copy(price = -1)))
        assertEquals(203L, ledger.balance(buyer))
        assertTrue(book.fund(order))
        assertFalse(book.fund(order))
        assertNull(book.accept(order, buyer, "Rowan"))
        assertEquals(0L, ledger.balance(buyer))
        assertTrue(book.decline(order, worker)!!.refunded)
        assertNull(book.decline(order, worker))
        assertEquals(203L, ledger.balance(buyer))
    }

    @Test
    fun `only the last delivery pays and only the buyer can collect once`() {
        assertTrue(book.fund(order))
        val signed = book.accept(order, worker, "Hazel")!!
        assertNull(book.decline(order, worker))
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

    @Test
    fun `duration accepts mixed units and rejects ambiguous or overflowing input`() {
        assertEquals(196200, OrderTime.parse("2d 6h 30m"))
        assertEquals(90, OrderTime.parse("1M30s"))
        assertEquals(180, OrderTime.parse("3", "m"))
        assertEquals(172800, OrderTime.parse("2", "d"))
        assertEquals(1, OrderTime.parse("1", "s"))
        assertEquals(3600, OrderTime.parse("1"))
        for (s in listOf("", "-2s", "1.5h", "0h", "3s1s", "4h 1", "25x", "366d", "999999999999d")) {
            assertNull(OrderTime.parse(s), s)
        }
        for (n in listOf(1, 60, 3601, 123456, OrderTime.YEAR)) assertEquals(n, OrderTime.parse(OrderTime.format(n)))
    }

    @Test
    fun `matching supports exact default arbitrary variants and required names`() {
        val named = order.item.copy().apply { set(DataComponents.CUSTOM_NAME, Component.literal("Honeycrisp")) }
        assertFalse(order.terms.matches(order.item, named))
        assertTrue(OrderTerms(MatchMode.ANY).matches(order.item, named))
        assertFalse(OrderTerms(MatchMode.ANY).matches(order.item, ItemStack(Items.APPLE)))
        val custom = OrderTerms(MatchMode.CUSTOM, name = "Honeycrisp")
        assertTrue(custom.matches(order.item, named))
        assertFalse(custom.matches(order.item, order.item))
        val registry = mapOf("minecraft:sharpness" to 5, "example:custom" to 3)
        assertTrue(custom.copy(enchantments = "sharpness 3, example:custom 2").valid(named, registry))
        for (bad in listOf("sharpness 6", "sharpness 0", "no_such", "sharpness, minecraft:sharpness")) {
            assertFalse(custom.copy(enchantments = bad).valid(named, registry))
        }
        assertFalse(custom.copy(durability = 10).valid(named, registry))
        assertFalse(custom.copy(notes = "a\nb").valid(named, registry))
    }

    @Test
    fun `delivery preview locks the selected stacks and refuses swaps and repeat submissions`() {
        val source = SimpleContainer(36)
        val named = order.item.copyWithCount(7).apply { set(DataComponents.CUSTOM_NAME, Component.literal("Honeycrisp")) }
        source.setItem(0, order.item.copyWithCount(5))
        source.setItem(1, named.copy())
        val draft = order.copy(terms = OrderTerms(MatchMode.ANY))
        assertTrue(book.fund(draft))
        val active = book.accept(draft, worker, "Hazel")!!
        val preview = DeliveryPreview(active, source)
        val submit = CommissionRequest(CommissionAction.DELIVER, active.id, active.revision,
            quantity = 4, selection = 2L, preview = preview.id)
        source.setItem(1, order.item.copyWithCount(7))
        assertNull(preview.submit(submit, active, book, worker, source))
        assertEquals(7, source.getItem(1).count)
        source.setItem(1, named.copy())
        assertNull(preview.submit(submit.copy(quantity = 8), active, book, worker, source))
        assertNull(preview.submit(submit, active, book, buyer, source))
        assertNull(preview.submit(submit.copy(selection = -1L), active, book, worker, source))
        assertNull(preview.submit(submit.copy(progress = -1), active, book, worker, source))
        val first = preview.submit(submit, active, book, worker, source)!!
        assertNull(preview.submit(submit, first, book, worker, source))
        assertEquals(5, source.getItem(0).count)
        assertEquals(3, source.getItem(1).count)
        val next = DeliveryPreview(first, source)
        val paid = next.submit(submit.copy(quantity = 8, preview = next.id, selection = 3, progress = first.revision),
            first, book, worker, source)!!
        assertEquals(203L, ledger.balance(worker))
        assertEquals(12, paid.remaining)
        assertTrue(source.isEmpty)
        val dest = SimpleContainer(36)
        for (i in 1 until 36) dest.setItem(i, ItemStack(Items.STONE, 64))
        assertNull(book.collectInto(paid, worker, dest))
        assertTrue(dest.getItem(0).isEmpty)
        val partial = book.collectInto(paid, buyer, dest)!!
        assertEquals(4, partial.collected)
        assertEquals("Honeycrisp", dest.getItem(0).hoverName.string)
        assertNull(book.collectInto(partial, buyer, dest))
        dest.setItem(1, ItemStack.EMPTY)
        assertNull(book.collectInto(paid, buyer, dest))
        assertTrue(dest.getItem(1).isEmpty)
        val receipt = book.collectInto(partial, buyer, dest)!!
        assertNull(book.collectInto(partial, buyer, dest))
        assertNull(book.collectInto(receipt, buyer, dest))
        assertEquals(7, dest.getItem(0).count)
        assertEquals(5, dest.getItem(1).count)
        assertTrue(receipt.storage.cargo.isEmpty())
    }

    @Test
    fun `an anonymous order never sends the other account or private cargo`() {
        val privateOrder = order.copy(customer = "~Willow Farm", supplier = "Anonymous", worker = worker,
            cancellation = buyer.toString(), storage = OrderStorage("Rowan", "Hazel", listOf(order.item)))
        val visible = privateOrder.visibleTo(worker)
        assertEquals(worker, visible.worker)
        assertEquals(UUID(0, 0), visible.buyer)
        assertEquals(OrderStorage(), visible.storage)
        assertEquals("other", visible.cancellation)
        assertEquals("~Willow Farm", visible.customer)
        assertEquals(UUID(0, 0), privateOrder.visibleTo(buyer).worker)
        assertEquals(OrderTab.REQUESTED, privateOrder.tab(buyer))
        assertEquals(OrderTab.ACCEPTED, privateOrder.tab(worker))
        assertEquals(OrderTab.COMPLETED, privateOrder.copy(state = CommissionState.EXPIRED).tab(worker))
    }

    @Test
    fun `nickname previews reject decorated accounts and normalize markers`() {
        assertEquals("~Juniper", nicknameSignature(" ~Juniper ", "Rowan"))
        assertEquals("~Juniper", nicknameSignature("Juniper", "Rowan"))
        assertEquals("~Juniper", nicknameSignature("#Juniper", "Rowan"))
        for (value in listOf(null, "", "Rowan", "[Admin] rowan", "Rowan | June", "§cJune", "J".repeat(33))) {
            assertNull(nicknameSignature(value, "Rowan"))
        }
    }

    private fun stamped(maker: String, reforger: String, count: Int = 1) = order.item.copyWithCount(count).apply {
        set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            put("temperandtang", CompoundTag().apply {
                putString("trait", "honed")
                put("craftsmanship", CompoundTag().apply {
                    putString("maker", maker)
                    putString("reforged_by", reforger)
                    putString("grade", "SUPERIOR")
                    putInt("mastery", 12)
                })
            })
        }))
    }

    @Test
    fun `private preview masks only the supplier and verifies the unmodified original`() {
        val draft = order.copy(quantity = 2, terms = OrderTerms(MatchMode.CUSTOM,
            craft = mapOf("grade" to "fine", "trait" to "honed")))
        assertTrue(book.fund(draft))
        val active = book.accept(draft, worker, PRIVATE_SIGNATURE, "Hazel", listOf("Hazel", "Cedar"))!!
        val source = SimpleContainer(36)
        source.setItem(0, stamped("Hazel", "Kit", 3))
        val preview = DeliveryPreview(active, source)
        assertTrue(ItemStack.matches(stamped("Anonymous", "Kit", 3), preview.stacks.single()))
        val submit = CommissionRequest(CommissionAction.DELIVER, active.id, active.revision,
            quantity = 2, selection = 1, preview = preview.id)
        source.setItem(0, stamped("Anonymous", "Kit", 3))
        assertNull(preview.submit(submit, active, book, worker, source))
        source.setItem(0, stamped("Hazel", "Kit", 3))
        val paid = preview.submit(submit, active, book, worker, source)!!
        assertTrue(ItemStack.matches(stamped("Hazel", "Kit"), source.getItem(0)))
        assertTrue(paid.visibleTo(buyer).storage.privateNames.isEmpty())
        assertEquals(203L, ledger.balance(worker))
        val destination = SimpleContainer(36)
        assertEquals(2, book.collectInto(paid, buyer, destination)!!.collected)
        assertTrue(ItemStack.matches(stamped("Anonymous", "Kit", 2), destination.getItem(0)))
    }

    @Test
    fun `private partial deliveries return with the original maker after expiry`() {
        val draft = order.copy(terms = OrderTerms(MatchMode.ANY))
        assertTrue(book.fund(draft))
        val active = book.accept(draft, worker, PRIVATE_SIGNATURE, "Hazel")!!
        val original = stamped("Kit", "Hazel", 3)
        val partial = book.deliver(active, worker, 3, listOf(original))!!
        book.expire(partial.deadline)
        val expired = book[partial.id]!!
        assertTrue(expired.canCollect(worker))
        val destination = SimpleContainer(36)
        assertEquals(3, book.collectInto(expired, worker, destination)!!.collected)
        assertTrue(ItemStack.matches(original, destination.getItem(0)))
        assertEquals(203L, ledger.balance(buyer))
    }

    @Test
    fun `exact items hide only the supplier stamp on the public page and at collection`() {
        val draft = order.copy(item = stamped("Kit", "Cedar"), quantity = 1)
        assertTrue(book.fund(draft))
        val active = book.accept(draft, worker, PRIVATE_SIGNATURE, "Hazel", listOf("Hazel", "Cedar"))!!
        val expected = stamped("Kit", "Anonymous")
        assertTrue(ItemStack.matches(expected, active.visibleTo(buyer).item))
        assertTrue(ItemStack.matches(stamped("Kit", "Cedar"), active.item))
        val paid = book.deliver(active, worker, 1)!!
        val destination = SimpleContainer(36)
        assertEquals(1, book.collectInto(paid, buyer, destination)!!.collected)
        assertTrue(ItemStack.matches(expected, destination.getItem(0)))
        val saved = OrderStorage.codec.encodeStart(JsonOps.INSTANCE, active.storage).getOrThrow()
        assertEquals(active.storage, OrderStorage.codec.parse(JsonOps.INSTANCE, saved).getOrThrow())
        saved.asJsonObject.remove("private_names")
        assertTrue(OrderStorage.codec.parse(JsonOps.INSTANCE, saved).getOrThrow().privateNames.isEmpty())
    }

    @Test
    fun `bowyer and jeweler stamps are masked without changing quality or unrelated data`() {
        val stack = ItemStack(Items.BOW)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            put("temperandtang:bowyer", CompoundTag().apply {
                putString("maker", "Hazel")
                putInt("quality", 94)
            })
            put("temperandtang", CompoundTag().apply { putString("jeweler", "~Cedar") })
            putString("maker", "Unrelated")
        }))
        stack.maskMaker(listOf("Hazel", "Cedar"))
        val data = stack.get(DataComponents.CUSTOM_DATA)!!.copyTag()
        assertEquals("Anonymous", data.child("temperandtang:bowyer").stringValue("maker"))
        assertEquals(94, data.child("temperandtang:bowyer").intValue("quality"))
        assertEquals("Anonymous", data.child("temperandtang").stringValue("jeweler"))
        assertEquals("Unrelated", data.stringValue("maker"))
    }

    @Test
    fun `private preview skips identifying stacks without mutating them`() {
        val named = order.item.copy().apply { set(DataComponents.CUSTOM_NAME, Component.literal("Hazel")) }
        val source = SimpleContainer(36)
        source.setItem(0, named)
        val draft = order.copy(terms = OrderTerms(MatchMode.ANY))
        val preview = DeliveryPreview(draft, source) { !it.has(DataComponents.CUSTOM_NAME) }
        assertTrue(preview.hidden)
        assertTrue(preview.stacks.isEmpty())
        assertEquals("Hazel", source.getItem(0).hoverName.string)
    }

    @Test
    fun `workshop requirements survive saves and compare current ranks instead of historic peaks`() {
        val terms = OrderTerms(MatchMode.CUSTOM, craft = mapOf("grade" to "fine", "geometry" to "keen:2", "trait" to "honed"))
        val saved = OrderTerms.codec.encodeStart(JsonOps.INSTANCE, terms).getOrThrow()
        assertEquals(terms, OrderTerms.codec.parse(JsonOps.INSTANCE, saved).getOrThrow())
        saved.asJsonObject.remove("craft")
        assertTrue(OrderTerms.codec.parse(JsonOps.INSTANCE, saved).getOrThrow().craft.isEmpty())
        val blade = ItemStack(Items.IRON_SWORD)
        fun sword(grade: String, rank: Int, trait: String = "honed") = blade.copy().apply {
            set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
                put("temperandtang", CompoundTag().apply {
                    putString("trait", trait)
                    put("craftsmanship", CompoundTag().apply { putString("grade", grade) })
                    put("finishes", CompoundTag().apply {
                        put("geometry", CompoundTag().apply {
                            putString("id", "keen")
                            putInt("rank", rank)
                            putInt("best_rank", 5)
                        })
                    })
                })
            }))
        }
        assertFalse(terms.matches(blade, blade))
        assertFalse(terms.matches(blade, sword("ROUGH", 3)))
        assertFalse(terms.matches(blade, sword("MASTERWORK", 1)))
        assertFalse(terms.matches(blade, sword("FINE", 2, "heavy")))
        assertTrue(terms.matches(blade, sword("FINE", 2)))
        assertTrue(terms.matches(blade, sword("SUPERIOR", 4)))
        assertFalse(terms.copy(mode = MatchMode.ANY).valid(blade, emptyMap()))
    }

    @Test
    fun `bow quality uses the bowyer mark`() {
        val stack = ItemStack(Items.BOW)
        val terms = OrderTerms(MatchMode.CUSTOM, craft = mapOf("bow" to "85", "bow_trait" to "rare"))
        assertFalse(terms.matches(stack, stack))
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            put("temperandtang:bowyer", CompoundTag().apply {
                putInt("quality", 85)
                putString("trait", "rare")
            })
        }))
        assertTrue(terms.matches(stack, stack))
        assertFalse(terms.copy(craft = mapOf("bow" to "86")).matches(stack, stack))
        assertFalse(terms.copy(craft = mapOf("grade" to "fine")).matches(stack, stack))
    }

    @Test
    fun `reminders respect the configured lead time and retry only offline participants`() {
        val fresh = order.copy(deadline = 100000L)
        assertTrue(book.fund(fresh))
        book.accept(fresh, worker, "Hazel")
        val sent = mutableListOf<UUID>()
        book.remind(90000L, 0) { _, _ -> error("disabled") }
        book.remind(89999L, 10) { _, _ -> error("early") }
        book.remind(90000L, 10) { id, _ -> sent.add(id); id == buyer }
        book.remind(95000L, 10) { id, _ -> sent.add(id) }
        book.restore(book.snapshot())
        book.remind(99000L, 10) { _, _ -> error("repeat") }
        assertEquals(listOf(buyer, worker, worker), sent)
    }

    companion object {
        @BeforeAll
        @JvmStatic
        fun bootstrap() = bootstrapShopTradeItems()
    }
}
