package io.github.zahakj.tandem.data

import io.github.zahakj.tandem.data.GridDrop.Action
import io.github.zahakj.tandem.data.GridDrop.Held
import io.github.zahakj.tandem.data.GridDrop.Target
import org.junit.Assert.assertEquals
import org.junit.Test

/** The owner's rules for a drop: swap by default, a rest makes or fills a folder, widgets never go in one. */
class GridDropTest {
    private val tile = Held("s:gb")
    private val widget = Held("widget:battery", widget = true)
    private val folderHeld = Held("folder:a", folder = true)
    private val otherTile = Target("s:gba")
    private val folder = Target("folder:emu", folder = true, folderTakes = true)

    @Test
    fun aQuickDropSwaps() {
        assertEquals(Action.SWAP, GridDrop.decide(tile, otherTile, dwelled = false, swapFits = true))
        assertEquals(Action.SWAP, GridDrop.decide(tile, folder, dwelled = false, swapFits = true))
        assertEquals(Action.SWAP, GridDrop.decide(tile, Target("gap:4", empty = true), dwelled = true, swapFits = true))
    }

    @Test
    fun aRestOnAFolderPutsItIn() {
        assertEquals(Action.INTO_FOLDER, GridDrop.decide(tile, folder, dwelled = true, swapFits = true))
        assertEquals(Action.INTO_FOLDER, GridDrop.decide(folderHeld, folder, dwelled = true, swapFits = false))
        // A folder that can't take it (itself inside, too deep): a plain swap.
        assertEquals(Action.SWAP, GridDrop.decide(folderHeld, folder.copy(folderTakes = false), dwelled = true, swapFits = true))
    }

    @Test
    fun aRestOnATileMakesANewFolder() {
        assertEquals(Action.NEW_FOLDER, GridDrop.decide(tile, otherTile, dwelled = true, swapFits = true))
        assertEquals(Action.SWAP, GridDrop.decide(tile, otherTile.copy(gridHoldsFolders = false), dwelled = true, swapFits = true))
        assertEquals(Action.SWAP, GridDrop.decide(folderHeld, otherTile, dwelled = true, swapFits = true))
    }

    @Test
    fun aWidgetNeverGoesInAFolder() {
        assertEquals(Action.SWAP, GridDrop.decide(widget, folder, dwelled = true, swapFits = true))
        assertEquals(Action.SWAP, GridDrop.decide(widget, otherTile, dwelled = true, swapFits = true))
        assertEquals(null, GridDrop.dwellAction(widget, folder))
        assertEquals(null, GridDrop.dwellAction(tile, Target("widget:x", widget = true)))
    }

    @Test
    fun aSwapThatWouldOverlapIsRefused() {
        assertEquals(Action.REFUSED, GridDrop.decide(widget, otherTile, dwelled = false, swapFits = false))
        assertEquals(Action.REFUSED, GridDrop.decide(tile, Target("widget:x", widget = true), dwelled = true, swapFits = false))
        assertEquals(Action.NOTHING, GridDrop.decide(tile, null, dwelled = false, swapFits = true))
        assertEquals(Action.NOTHING, GridDrop.decide(tile, Target("s:gb"), dwelled = true, swapFits = true))
    }
}
