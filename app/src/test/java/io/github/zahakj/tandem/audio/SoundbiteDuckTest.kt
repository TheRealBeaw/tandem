package io.github.zahakj.tandem.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class SoundbiteDuckTest {
    private fun ticks(from: Float, ducked: Boolean): Int {
        var level = from
        var n = 0
        while (level != SoundbiteDuck.target(ducked)) { level = SoundbiteDuck.next(level, ducked); n++; if (n > 100) error("never settles") }
        return n
    }

    @Test fun ducksQuicklyAndComesBackGently() {
        assertEquals(4, ticks(1f, ducked = true))
        assertEquals(20, ticks(SoundbiteDuck.LEVEL, ducked = false))
    }

    @Test fun landsExactlyOnTheTarget() {
        assertEquals(SoundbiteDuck.LEVEL, SoundbiteDuck.next(0.25f, ducked = true))
        assertEquals(1f, SoundbiteDuck.next(0.99f, ducked = false))
    }

    @Test fun aNewSoundbiteMidSwellDucksFromWhereTheMusicIs() {
        assertEquals(0.4f, SoundbiteDuck.next(0.6f, ducked = true), 1e-6f)
    }
}
