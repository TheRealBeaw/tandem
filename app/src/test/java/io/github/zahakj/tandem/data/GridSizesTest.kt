package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Consoles and other tiles in sizes on the icon grid (GridSizes), beside widgets. The grids are sideways with 3 rows:
 * slot i is in column i / 3, row i % 3, so a 2 × 2 at slot 0 covers slots 0, 1, 3 and 4.
 */
class GridSizesTest {
    private val e = GridSlots.EMPTY

    @Test
    fun consolesCollectionsFoldersAndGamesComeInSizesAppsDoNot() {
        assertTrue(GridSizes.sizable("s:n3ds"))
        assertTrue(GridSizes.sizable("col:fav"))
        assertTrue(GridSizes.sizable("folder:abc"))
        assertTrue(GridSizes.sizable("game:switch/zelda.nsp"))
        assertTrue(GridSizes.sizable("genres"))
        assertFalse(GridSizes.sizable("app:com.example"))
        assertFalse(GridSizes.sizable("allapps"))
        assertFalse(GridSizes.sizable("widget:clock-1"))
        assertEquals(GridSpan.ALL, GridSizes.TILE)
    }

    @Test
    fun growingAConsoleMovesOneCellTilesOutOfItsWay() {
        // The console at slot 0 grows to 2 × 1 (two columns): "a" in slot 3 moves to the first free slot after it.
        val slots = listOf("s:snes", "b", "c", "a")
        val out = GridSizes.resize(slots, 3, emptyMap(), "s:snes", GridSpan(2, 1), vertical = false)
        assertEquals(listOf("s:snes", "b", "c", e, "a"), out)
    }

    @Test
    fun aConsoleCannotGrowIntoAWidgetOrPastTheLastRow() {
        // A 2 × 2 widget sits in column 1: the console beside it can't take two columns.
        val slots = listOf("s:gba", e, e, "widget:w")
        val spans = mapOf("widget:w" to GridSpan(2, 2))
        assertNull(GridSizes.resize(slots, 3, spans, "s:gba", GridSpan(2, 1), vertical = false))
        // In the bottom row it can't be two rows tall.
        assertNull(GridSizes.resize(listOf(e, e, "s:gba"), 3, emptyMap(), "s:gba", GridSpan(1, 2), vertical = false))
    }

    @Test
    fun theNextSizeSkipsSizesThatDoNotFit() {
        val fits = mapOf(GridSpan(2, 1) to null, GridSpan(1, 2) to listOf("x"), GridSpan(2, 2) to listOf("y"))
        val next = GridSizes.next(GridSpan.ALL, GridSpan.ONE) { fits[it] }
        assertEquals(GridSpan(1, 2), next?.first)
        // Round from the biggest back to one cell, which always fits.
        assertEquals(GridSpan.ONE, GridSizes.next(GridSpan.ALL, GridSpan(2, 2)) { listOf("z") }?.first)
        // Nothing else fits: null.
        assertNull(GridSizes.next(GridSpan.ALL, GridSpan.ONE) { null })
    }

    @Test
    fun movingABigConsoleKeepsItsCellsTogether() {
        // A 2 × 1 console stepped one column on: its cells go along and the tile there moves out of the way.
        val ext = mapOf("s:nes" to GridSlots.extent(GridSpan(2, 1), vertical = false))
        val slots = listOf("s:nes", e, e, e, e, e, "a")
        val moved = GridSlots.step(slots, 3, ext, "s:nes", 1, 0)!!
        val at = moved.indexOf("s:nes")
        assertEquals(3, at)
        val owners = GridSlots.owners(moved, 3, ext)
        assertEquals(at, owners[3]); assertEquals(at, owners[6])
        assertTrue("a" in moved)
        assertEquals(moved.indexOf("a"), owners[moved.indexOf("a")])
    }

    @Test
    fun theWidgetRowGoesInCellsAfterTheTiles() {
        // Two columns of tiles; the row's 2 × 1 storage and 1 × 1 clock start in the next column.
        val slots = listOf("s:a", "s:b", "s:c", "s:d", e, "s:e")
        val placed = GridSizes.placeAll(slots, 3, emptyMap(), listOf("widget:storage" to GridSpan(2, 1), "widget:clock" to GridSpan.ONE), vertical = false, from = 6)
        assertEquals(6, placed.slots.indexOf("widget:storage"))
        assertEquals(GridSpan(2, 1), placed.spans["widget:storage"])
        assertEquals(7, placed.slots.indexOf("widget:clock"))
        assertNull(placed.spans["widget:clock"])
        // Nothing the user placed moved, gaps included.
        assertEquals(slots, placed.slots.take(6))
    }

    @Test
    fun aWidgetTallerThanTheGridKeepsItsSizeAndTheNextGoesPastIt() {
        // One row: the 2 × 2 keeps its size (drawn as tall as the grid) and covers two columns; the clock goes after.
        val placed = GridSizes.placeAll(listOf("s:a"), 1, emptyMap(), listOf("widget:w" to GridSpan(2, 2), "widget:c" to GridSpan.ONE), vertical = false, from = 1)
        assertEquals(GridSpan(2, 2), placed.spans["widget:w"])
        assertEquals(1, placed.slots.indexOf("widget:w"))
        assertEquals(3, placed.slots.indexOf("widget:c"))
    }

    @Test
    fun sizesAreKeptInTheGridFileAndOlderFilesStillRead() {
        val c = IconGridConfig(order = listOf("s:n64", e, e, "widget:w"), spans = mapOf("s:n64" to GridSpan(2, 2), "widget:w" to GridSpan(2, 1)), version = GridTree.SHORTCUTS)
        val back = GridJson.decode(GridJson.encode(c))
        assertEquals(c.spans, back.spans)
        assertEquals(c.order, back.order)
        // A file from before sizes for consoles (widgets only) reads the same: consoles are one cell.
        val old = GridJson.decode("""{"order":["s:n64","widget:w"],"spans":{"widget:w":{"w":2}},"version":${GridTree.SHORTCUTS}}""")
        assertEquals(mapOf("widget:w" to GridSpan(2, 1)), old.spans)
        assertNull(old.spans["s:n64"])
    }
}
