package io.github.zahakj.tandem

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When the companion's window takes the input focus (CompanionFocus in GameCompanion.kt). */
class CompanionFocusTest {

    @Test fun takesTheFocusWhileKeysGoToIt() {
        // Restored after an update: started on the bottom screen, the focused app there. A window without the focus
        // left every press waiting for an ANR.
        assertTrue(CompanionFocus.focusable(topResumed = true, typing = false, panelKeys = false))
        // Typing a note: the keyboard needs it, top or not.
        assertTrue(CompanionFocus.focusable(topResumed = false, typing = true, panelKeys = false))
    }

    @Test fun staysOutOfTheGamesWayOtherwise() {
        assertFalse(CompanionFocus.focusable(topResumed = false, typing = false, panelKeys = false))
        // Held up with the controller: the panel's own window has the focus.
        assertFalse(CompanionFocus.focusable(topResumed = true, typing = false, panelKeys = true))
        assertFalse(CompanionFocus.focusable(topResumed = true, typing = true, panelKeys = true))
    }
}
