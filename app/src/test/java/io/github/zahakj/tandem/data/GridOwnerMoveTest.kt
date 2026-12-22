package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** D-pad moves on the owner's home grid (three rows, a two-wide widget at the end): a move swaps two items, nothing else. */
class GridOwnerMoveTest {
    private val e = GridSlots.EMPTY
    private val order = listOf(
        "col:week", "tandem:settings", "s:gb", "s:gbc", "s:gba", "s:nds", "s:n3ds", "s:psvita", "s:wiiu", "s:switch", "s:windows", "s:ps4",
        "folder:cocoon-7", "folder:cocoon-11", e, "widget:battery", "widget:sysmon", "widget:storage",
    )
    private val present = order.filter { it.isNotEmpty() }

    /** Only [a] and [b] trade places between [before] and [after]. */
    private fun assertSwapped(before: List<String>, after: List<String>, a: String, b: String) {
        val n = maxOf(before.size, after.size)
        for (i in 0 until n) {
            val x = before.getOrElse(i) { e }
            val y = after.getOrElse(i) { e }
            val want = when (x) { a -> b; b -> a; else -> x }
            assertEquals("slot $i", want, y)
        }
    }

    @Test
    fun rightOnThisWeekSwapsItWithTheTileThereAndNothingElse() {
        for (page in listOf(0, 3, 4, 5)) {
            val ext = mapOf("widget:storage" to GridSlots.extent(GridSpan(2, 1), vertical = false))
            val base = GridSlots.shown(order, 3, 3, present, ext, page)
            val (cell, moved) = GridSlots.swapStep(base, 3, ext, "col:week", -1, 1, 0, 1, present.toSet(), page)!!
            assertEquals(3, cell)
            assertSwapped(base, moved, "col:week", "s:gbc")
            // Saved and shown again, it stays exactly so: Settings and Game Boy keep the first column.
            val again = GridSlots.shown(moved, 3, 3, present, ext, page)
            assertEquals(listOf("s:gbc", "tandem:settings", "s:gb"), again.take(3))
            assertSwapped(base, again, "col:week", "s:gbc")
            // Down swaps with Settings, a second Right with the tile two columns along (the first one goes back).
            assertSwapped(base, GridSlots.swapStep(base, 3, ext, "col:week", -1, 0, 1, 1, present.toSet(), page)!!.second, "col:week", "tandem:settings")
            assertSwapped(base, GridSlots.swapStep(base, 3, ext, "col:week", cell, 1, 0, 1, present.toSet(), page)!!.second, "col:week", "s:n3ds")
        }
    }

    @Test
    fun aBiggerThisWeekSwapsOnlyWithAnEqualRoomOrIsRefused() {
        // "This week" made 2x1 (two columns wide, one row): Right moves it a column, the tile it covers takes the cell it left.
        val ext = mapOf("col:week" to GridSlots.extent(GridSpan(2, 1), vertical = false), "widget:storage" to GridSlots.extent(GridSpan(2, 1), vertical = false))
        val base = GridSlots.shown(order, 3, 3, present, ext)
        val moved = GridSlots.swapInto(base, 3, ext, "col:week", 3)!!
        val own = GridSlots.owners(moved, 3, ext)
        assertEquals(moved.indexOf("col:week"), own[6])
        // Every other tile stays in its slot, save the one it covered, which took the cell it left.
        val pushed = base.filter { it.isNotEmpty() && it != "col:week" && moved.indexOf(it) != base.indexOf(it) }
        assertEquals(1, pushed.size)
        assertEquals(0, moved.indexOf(pushed[0]))
        // A one-cell tile dropped on it, where it can't fit back: refused, nothing moves.
        assertNull(GridSlots.swapInto(base, 3, ext, "tandem:settings", base.indexOf("col:week")))
    }
}
