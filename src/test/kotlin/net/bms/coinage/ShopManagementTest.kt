package net.bms.coinage

import java.util.UUID
import kotlin.math.hypot
import net.bms.coinage.client.Countertop
import net.minecraft.world.phys.AABB
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test

class ShopManagementTest {
    companion object {
        @BeforeAll
        @JvmStatic
        fun bootstrap() = bootstrapShopTradeItems()
    }

    @Test
    fun onlyQuantityPreviewsCanRunAheadOfTheLastServerUpdate() {
        for (slot in -1..90) {
            assertEquals(slot in 37..41, ShopClickGuard.isQuantityPreview(slot, SHOP_ACTION_BUTTON))
            assertFalse(ShopClickGuard.isQuantityPreview(slot, SHOP_ACTION_BUTTON + 1))
            assertFalse(ShopClickGuard.isQuantityPreview(slot, 0))
        }
    }

    @Test
    fun oversizedModelsFitDuringRotationOnEveryDisplay() {
        val models = listOf(
            AABB(-2.0, -2.0, -.25, 2.0, 2.0, .25),
            AABB(-1.0, -1.0, -1.0, 1.0, 1.0, 1.0),
            AABB(-.5, -.75, -1.75, .5, .75, 1.75)
        )
        for (design in ShopDesign.entries) {
            val display = Countertop(ShopPresentation(mode = DisplayMode.TURN, style = design.first))
            for (count in (1..3).filter(design::accepts)) {
                display.count = count
                for (box in models) {
                    val scale = display.fit(0, box, 0f)
                    assertTrue(scale > 0f)
                    assertTrue(hypot(box.xsize, box.zsize) * scale <= 1.0 / count)
                    assertTrue(box.ysize * scale <= .481)
                    assertTrue(display.height(0).isFinite())
                }
            }
        }
    }

    @Test
    fun inventorySortingCannotPressShopControls() {
        for (slot in (0..8) + (36..53)) {
            for (button in 0..8) assertNull(ShopClickGuard.decode(slot, button, false))
            assertNull(ShopClickGuard.decode(slot, SHOP_ACTION_BUTTON, true))
            assertEquals(0, ShopClickGuard.decode(slot, SHOP_ACTION_BUTTON, false))
        }
        for (action in ShopAction.entries) {
            assertEquals(action.ordinal, ShopClickGuard.decode(53, SHOP_ACTION_BUTTON + action.ordinal, false))
        }
        for (slot in (9..35) + (54..89)) {
            assertEquals(1, ShopClickGuard.decode(slot, 1, true))
        }
    }

    @Test
    fun blanketHoverClearsTheFabricEvenForLargeModels() {
        val mat = Countertop(ShopPresentation(style = ShopDesign.BLANKET.first))
        val box = AABB(-2.0, -2.0, -.25, 2.0, 2.0, .25)
        for (count in 1..3) {
            mat.count = count
            for (lift in listOf(.02, .11)) {
                mat.lift = lift
                val scale = mat.fit(0, box, 0f)
                assertEquals(.02 / 16, mat.base)
                assertEquals(lift, mat.height(0) - box.ysize * scale / 2, .00001)
                assertTrue(scale * box.xsize <= 1.0 / count)
            }
        }
    }

    @Test
    fun caseItemsFollowTheCushionSlope() {
        val display = Countertop(ShopPresentation(style = ShopDesign.CASE.first))
        assertEquals(22.5f, display.slope)
        assertEquals(0.0, display.depth(0))
        assertTrue(display.base in 0.93..0.96)
    }

    @Test
    fun onlyTheInvitedPlayerCanAcceptAndRevocationSurvivesReload() {
        val id = UUID.randomUUID()
        val staff = ShopStaff()
        assertTrue(staff.invite(id, "Rowan", ShopRole.CLERK))
        assertFalse(staff.sign(UUID.randomUUID()))
        assertNull(staff.role(id))
        assertFalse(staff.invite(id, "Rowan", ShopRole.MANAGER))
        staff.load(staff.save())
        assertTrue(staff.sign(id))
        assertFalse(staff.sign(id))
        staff.load(staff.save())
        assertEquals(ShopRole.CLERK, staff.role(id))
        assertTrue(staff.remove(id))
        staff.load(staff.save())
        assertNull(staff.role(id))
        assertFalse(staff.sign(id))
    }

    @Test
    fun presentationRoundTripsAndOldShopsHaveDefaults() {
        assertEquals(ShopPresentation(), ShopPresentation.unpack(0, 0))
        for (mode in DisplayMode.entries) for (count in 1..3) for (hide in listOf(false, true)) {
            val layout = ShopPresentation(mode, count, hide, 8)
            assertEquals(layout, ShopPresentation.unpack(layout.packed(), layout.featured))
            assertEquals(0, layout.change(ShopAction.FEATURE, 8).featured)
            assertEquals(count % 3 + 1, layout.change(ShopAction.COUNT, 0).count)
        }
    }

    @Test
    fun pinnedPlacementNeverOverlapsAnotherSlot() {
        for (visible in 1..3) for (position in 0..2) for (turns in 0..7) {
            val layout = ShopPresentation(featured = 2, position = position, turns = turns)
            assertEquals(layout, ShopPresentation.unpack(layout.packed(), 2))
            assertEquals((0 until visible).toList(), (0 until visible).map { layout.place(it, visible) }.sorted())
            assertEquals((turns + 1) % 8, layout.change(ShopAction.ROTATE, 0).turns)
        }
    }

    @Test
    fun displayFitsOversizedMeshesWithoutEnlargingSmallItems() {
        val counter = Countertop()
        val wide = AABB(-3.0, -1.0, -.25, 3.0, 1.0, .25)
        val tiny = AABB(0.0, 0.0, 0.0, .1, .1, .01)
        for (count in 1..3) {
            counter.count = count
            assertEquals(1f, counter.fit(0, tiny, 0f))
            val scale = counter.fit(0, wide, -38f)
            assertTrue(scale > 0 && 6 * scale <= 1.0 / count)
            assertTrue(counter.height(0) > .75)
        }
    }

    @Test
    fun allDesignsAndFinishesRoundTripWithoutChangingTheOffer() {
        var layout = ShopPresentation(featured = 3, turns = 5, count = 2)
        val seen = mutableSetOf<Int>()
        repeat(ShopDesign.entries.size) {
            val initial = layout
            repeat(layout.design.finishes) {
                assertTrue(seen.add(layout.style))
                assertEquals(layout, ShopPresentation.unpack(layout.packed(), 3))
                layout = layout.change(ShopAction.FINISH, 0)
            }
            assertEquals(initial, layout)
            layout = layout.change(ShopAction.DESIGN, 0)
        }
        assertEquals(53, seen.size)
        for (style in (17..20) + (67..73)) assertEquals(ShopDesign.COUNTER, ShopDesign.of(style))
        for (style in 0..ShopDesign.LAST) {
            val decoded = ShopPresentation.unpack(style shl 10, 0)
            assertTrue(decoded.style in seen)
            assertEquals(ShopDesign.of(style), decoded.design)
        }
        assertEquals(ShopPresentation(featured = 3, turns = 5, count = 2), layout)
    }

    @Test
    fun originalStylesKeepTheirMaterialsWhenNewWoodsAreAdded() {
        val wooden = listOf(ShopDesign.CRATE, ShopDesign.CASE, ShopDesign.SHELF, ShopDesign.HOOK)
        for ((index, design) in wooden.withIndex()) {
            var style = 1 + index * 4
            if (design == ShopDesign.CRATE) {
                assertEquals(1, design.finishes)
                assertEquals(style, design.nextFinish(style))
                continue
            }
            repeat(11) { finish ->
                assertEquals(design, ShopDesign.of(style))
                assertEquals("wood_$finish", design.finishKey(style))
                if (finish < 4) assertEquals(1 + index * 4 + finish, style)
                style = design.nextFinish(style)
            }
            assertEquals(design.first, style)
        }
        for (style in 21..36) assertEquals(ShopDesign.BLANKET, ShopDesign.of(style))
        assertEquals(ShopDesign.SILL, ShopDesign.of(38))
    }

    @Test
    fun signedPaySurvivesRestartAndWagesOnlySettleOnceADay() {
        val staff = ShopStaff()
        val worker = UUID.randomUUID()
        val customer = UUID.randomUUID()
        var balance = 0L
        fun settle(day: Long, funds: Long = 100, buyer: UUID = customer) =
            staff.settle(day, 250, funds, buyer) { id, amount ->
                assertEquals(worker, id)
                balance += amount
                true
            }
        assertTrue(staff.invite(worker, "Moss", ShopRole.MANAGER, PayTerms(25, 5)))
        assertEquals(0L, settle(1))
        assertTrue(staff.sign(worker))
        assertEquals(0L, settle(1, buyer = worker))
        assertEquals(0L, settle(1, 36))
        assertEquals(0L, staff.settle(1, 250, 100, customer) { _, _ -> false })
        assertEquals(37L, settle(1))
        staff.load(staff.save())
        assertEquals(12L, settle(1))
        assertEquals(37L, settle(2))
        assertTrue(staff.remove(worker))
        assertEquals(0L, settle(3))
        assertEquals(86L, balance)
    }

    @Test
    fun rejectInvalidPayAndOvercommittedCommissions() {
        val staff = ShopStaff()
        fun invite(percent: Int) = staff.invite(UUID.randomUUID(), "Robin", ShopRole.CLERK, PayTerms(0, percent))
        assertFalse(invite(-1))
        repeat(5) { assertTrue(invite(20)) }
        assertFalse(invite(1))
        assertEquals(Long.MAX_VALUE / 5, PayTerms(0, 20).commission(Long.MAX_VALUE))
        val id = UUID.randomUUID()
        staff.load("$id,Robin,CLERK,true")
        assertEquals(PayTerms(), staff[id]?.pay)
        assertEquals(ShopRole.CLERK, staff.role(id))
    }
}
