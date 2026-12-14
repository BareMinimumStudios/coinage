package net.bms.coinage

import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ShopManagementTest {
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
}
