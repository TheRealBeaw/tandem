package io.github.zahakj.tandem.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Settings tiles: a sketch moves only on the highlighted tile; every other tile shows a still frame. */
class SettingsMotionTest {
    @Test fun onlyTheHighlightedTileMoves() {
        assertEquals(true, sketchMoves(focused = true, still = false))
        assertEquals(false, sketchMoves(focused = false, still = false))
        // Reduce motion or animations Off: nothing moves, highlighted or not.
        assertEquals(false, sketchMoves(focused = true, still = true))
    }

    @Test fun everyMovingSketchAsksForTheHighlight() {
        val root = listOf(File(".."), File(".")).first { File(it, "app/src/main/java").isDirectory }
        val src = File(root, "app/src/main/java/io/github/zahakj/tandem/ui/SettingsTiles.kt").readLines()
        val moving = src.filter { "rememberAmbient(" in it }
        assertTrue(moving.isNotEmpty())
        moving.forEach { assertTrue("a tile sketch moves without the highlight: ${it.trim()}", "focused" in it || "LocalTileFocused" in it) }
    }
}
