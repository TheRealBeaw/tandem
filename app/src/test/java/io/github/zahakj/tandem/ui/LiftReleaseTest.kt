package io.github.zahakj.tandem.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The A held to lift an item never clicks it on its release, however the lift ended (LiftRelease). */
class LiftReleaseTest {
    @Test
    fun theLiftingPressIsSwallowedUpToItsRelease() {
        LiftRelease.pending = true
        // B cancelled the move while A was still held: its repeats and its release are the lift's.
        assertTrue(LiftRelease.take(down = true, repeat = 7))
        assertTrue(LiftRelease.take(down = false, repeat = 0))
        // The next press is a click again.
        assertFalse(LiftRelease.take(down = true, repeat = 0))
        assertFalse(LiftRelease.take(down = false, repeat = 0))
    }

    @Test
    fun aNewPressMeansTheOldReleaseWasMissed() {
        LiftRelease.pending = true
        assertFalse(LiftRelease.take(down = true, repeat = 0))
        assertFalse(LiftRelease.take(down = false, repeat = 0))
    }

    @Test
    fun nothingIsSwallowedWithoutALift() {
        LiftRelease.pending = false
        assertFalse(LiftRelease.take(down = false, repeat = 0))
    }
}
