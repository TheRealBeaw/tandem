package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.pageSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The system bar's buttons (the round tools at the top of the home). The bugs: Y offered Pin to dock in Prism, which
 * has no dock (and the pinned button then vanished from the bar too); closing that menu put the highlight on the game
 * below, not the button; and highlighting a button swapped the game's art behind the page for the theme.
 */
class BarToolsTest {
    @Test fun onlyPrismHasNoDock() {
        for (layout in listOf("shelves", "grid", "carousel", "list", "console", "orbit")) {
            assertTrue(layout, Dock.shownIn(layout, showDock = true))
            assertFalse(layout, Dock.shownIn(layout, showDock = false))
        }
        assertFalse(Dock.shownIn("prism", showDock = true))
        assertFalse(Dock.shownIn("prism", showDock = false))
    }

    @Test fun spotlightAndStageListPinnedAppsWithTheDockBarOff() {
        assertTrue(Dock.shownIn("spotlight", showDock = false))
        assertTrue(Dock.shownIn("stage", showDock = false))
    }

    @Test fun aPopupOverTheButtonHandsTheHighlightBack() {
        assertEquals("stats", TopBarGate.returnAfterLosing("stats", covered = true, was = null))
    }

    @Test fun downToThePageLeavesTheButton() {
        assertNull(TopBarGate.returnAfterLosing("stats", covered = false, was = null))
        // Opening its app set the way back already; leaving for that screen keeps it.
        assertEquals("gallery", TopBarGate.returnAfterLosing("gallery", covered = false, was = "gallery"))
    }

    @Test fun theBarDoesNotTakeOverWhatThePageHighlights() {
        val game = Selected.App("org.example.game")
        assertEquals(game, pageSelection(game, Selected.Bar("stats")))
        assertEquals(game, pageSelection(pageSelection(game, Selected.Bar("stats")), Selected.Bar("gallery")))
        val next = Selected.App("org.example.other")
        assertEquals(next, pageSelection(game, next))
        assertEquals(Selected.Home, pageSelection(game, Selected.Home))
    }
}
