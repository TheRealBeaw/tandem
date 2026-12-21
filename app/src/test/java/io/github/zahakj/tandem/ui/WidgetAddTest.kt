package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.data.GridSlots
import io.github.zahakj.tandem.data.GridSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Issue #68: a widget picked on the grid lands somewhere it fits, with no empty spot or widget row needed first. */
class WidgetAddTest {
    // A full first page of a 2-row sideways grid (lanes = 2), then nothing.
    private val full = listOf("s:a", "s:b", "s:c", "s:d", "s:e", "s:f")
    private val present = full.toSet()

    @Test fun anEmptySpotKeepsItsPlace() {
        assertEquals(3, WidgetAdd.slotFor(full, 2, emptyMap(), present, 0, GridSpan(2, 2), vertical = false, spot = 3, from = 0))
    }

    @Test fun withNoSpotItGoesInTheFirstRoomAfterTheTile() {
        val one = WidgetAdd.slotFor(full, 2, emptyMap(), present, 0, GridSpan.ONE, vertical = false, spot = null, from = 0)
        assertEquals(full.size, one)
        // A 2×2 needs whole free cells: never over a tile.
        val big = WidgetAdd.slotFor(full, 2, emptyMap(), present, 0, GridSpan(2, 2), vertical = false, spot = null, from = 2)
        assertTrue(big >= full.size)
        assertTrue(GridSlots.fits(full, 2, mapOf("w" to GridSlots.extent(GridSpan(2, 2), false)), "w", big, present))
    }

    @Test fun aGapIsUsedWhenThereIsOne() {
        val gappy = listOf("s:a", "", "s:c", "s:d")
        assertEquals(1, WidgetAdd.slotFor(gappy, 2, emptyMap(), setOf("s:a", "s:c", "s:d"), 0, GridSpan.ONE, vertical = false, spot = null, from = 0))
    }

    @Test fun l1AndR1StepThroughTheSizesAndStopAtTheEnds() {
        val all = GridSpan.ALL
        assertEquals(GridSpan(1, 2), WidgetAdd.step(all, GridSpan(2, 1), 1))
        assertEquals(GridSpan(1, 1), WidgetAdd.step(all, GridSpan(2, 1), -1))
        assertEquals(GridSpan(2, 2), WidgetAdd.step(all, GridSpan(2, 2), 1))
        assertEquals(GridSpan(1, 1), WidgetAdd.step(all, GridSpan(1, 1), -1))
        // A size the widget does not come in starts from the first.
        assertEquals(GridSpan(1, 2), WidgetAdd.step(listOf(GridSpan(1, 1), GridSpan(1, 2)), GridSpan(2, 2), 1))
        assertEquals(GridSpan.ONE, WidgetAdd.step(emptyList(), GridSpan.ONE, 1))
    }
}
