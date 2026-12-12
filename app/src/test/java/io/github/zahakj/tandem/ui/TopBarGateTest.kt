package io.github.zahakj.tandem.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The top bar takes the focus only on purpose (Focus.kt, TopBarGate). The bug: opening a system's world on the
 * Console, Find landing on a game in Stage, or Shelves coming back left the highlight on the system bar's first
 * button (or the running-games chip) instead of the game, because the focus fell to the first thing in the window.
 */
class TopBarGateTest {
    @Test fun theFocusFallingIntoTheBarOnItsOwnIsRefused() {
        assertFalse(TopBarGate.mayFocus(held = false, up = false, asked = false))
    }

    @Test fun upFromThePageReachesIt() {
        assertTrue(TopBarGate.mayFocus(held = false, up = true, asked = false))
    }

    @Test fun leftAndRightMoveAlongIt() {
        assertTrue(TopBarGate.mayFocus(held = true, up = false, asked = false))
    }

    @Test fun askingOnPurposeReachesIt() {
        // Spotlight's and Stage's own way in (TopBarFocus.enter), a tap, B back from an app opened from the bar.
        assertTrue(TopBarGate.mayFocus(held = false, up = false, asked = true))
    }

    @Test fun anUpPressOpensTheWayOnlyWhileItIsHandled() {
        TopBarFocus.byUp { assertTrue(TopBarFocus.mayFocus()) }
        assertFalse(TopBarFocus.mayFocus())
        TopBarFocus.ask { assertTrue(TopBarFocus.mayFocus()) }
        assertFalse(TopBarFocus.mayFocus())
    }
}
