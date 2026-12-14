package io.github.zahakj.tandem.audio

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DualVolumeTest {
    @Test fun onlyTheVolumeKeysStep() {
        assertEquals(1, DualVolume.direction(KeyEvent.KEYCODE_VOLUME_UP))
        assertEquals(-1, DualVolume.direction(KeyEvent.KEYCODE_VOLUME_DOWN))
        assertEquals(0, DualVolume.direction(KeyEvent.KEYCODE_VOLUME_MUTE))
        assertEquals(0, DualVolume.direction(KeyEvent.KEYCODE_BUTTON_A))
    }

    @Test fun sameRangeMovesOneStepAPress() {
        val f = DualVolume.Follower(15)
        assertEquals(8, f.next(7, 1, 15))
        assertEquals(10, f.next(8, 2, 15))
        assertEquals(9, f.next(10, -1, 15))
    }

    @Test fun aGapBetweenTheScreensIsKept() {
        // The player set the bottom lower in the Monitor: the keys move both, the gap stays.
        val f = DualVolume.Follower(15)
        var top = 10
        var bottom = 4
        repeat(3) { top += 1; bottom = f.next(bottom, 1, 15) }
        assertEquals(6, top - bottom)
    }

    @Test fun aLongerTopRangeIsFollowedByShare() {
        val f = DualVolume.Follower(15)
        var bottom = 0
        repeat(5) { bottom = f.next(bottom, 1, 25) }
        assertEquals(3, bottom)
        repeat(20) { bottom = f.next(bottom, 1, 25) }
        assertEquals(15, bottom)
    }

    @Test fun turningBackDropsTheLeftover() {
        val f = DualVolume.Follower(15)
        assertEquals(5, f.next(5, 1, 25)) // 0.6 kept
        assertEquals(5, f.next(5, -1, 25)) // the other way: starts again from nothing
        assertEquals(4, f.next(5, -1, 25))
    }

    @Test fun staysInRange() {
        val f = DualVolume.Follower(15)
        assertEquals(15, f.next(15, 1, 15))
        assertEquals(0, f.next(0, -3, 15))
        assertEquals(0, f.next(1, -4, 15))
        // Nothing to do without a top range or a press.
        assertEquals(7, f.next(7, 0, 15))
        assertEquals(7, f.next(7, 1, 0))
    }

    @Test fun aPressCountsOnceThoughTwoPlacesSeeIt() {
        val once = DualVolume.Once()
        assertTrue(once.first(KeyEvent.KEYCODE_VOLUME_UP, 1000L, 0)) // the key service
        assertFalse(once.first(KeyEvent.KEYCODE_VOLUME_UP, 1000L, 0)) // the window, same press
        assertTrue(once.first(KeyEvent.KEYCODE_VOLUME_UP, 1000L, 1)) // held: a repeat is a new step
        assertTrue(once.first(KeyEvent.KEYCODE_VOLUME_UP, 2000L, 0)) // the next press
    }

    @Test fun followsWhatAndroidMovedNotThePresses() {
        assertEquals(0, DualVolume.steps(1, mediaBefore = 4, mediaNow = 4)) // AYN's first press only showed its panel
        assertEquals(2, DualVolume.steps(3, mediaBefore = 4, mediaNow = 6))
        assertEquals(0, DualVolume.steps(1, mediaBefore = 15, mediaNow = 15)) // already at the top
        assertEquals(-1, DualVolume.steps(-1, mediaBefore = 5, mediaNow = 4))
        assertEquals(2, DualVolume.steps(2, mediaBefore = null, mediaNow = 4)) // can't read it: the presses
    }

    @Test fun aynMovingItItselfIsLeftAlone() {
        assertTrue(DualVolume.movedByOthers(before = 7, now = 8, wrote = null))
        assertFalse(DualVolume.movedByOthers(before = 7, now = 7, wrote = null))
        // Tandem's own write landing after the run began isn't someone else's.
        assertFalse(DualVolume.movedByOthers(before = 7, now = 9, wrote = 9))
    }
}
