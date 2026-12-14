package io.github.zahakj.tandem.monitor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadoutTest {
    private val game = "dev.nxnative.android.peanuts.plus"

    @Test fun aGapHoldsTheLastReadingInsteadOfFlickering() {
        val h = ReadoutHold()
        assertNull(h.next(live = false, null, null, null, game, 0))
        val a = h.next(live = true, null, 30f, 30f, game, 1_000)!!
        assertEquals(30f, a.fps); assertFalse(a.stale)
        // No frames for a while, same game in front: the last figure stays, marked stale.
        val b = h.next(live = false, null, null, null, game, 2_000)!!
        assertEquals(30f, b.fps); assertTrue(b.stale)
        val c = h.next(live = false, null, null, null, game, 600_000)!!
        assertTrue(c.stale)
        // Frames again.
        assertFalse(h.next(live = true, null, 29f, 30f, game, 601_000)!!.stale)
    }

    @Test fun anotherAppInFrontEndsIt() {
        val h = ReadoutHold()
        h.next(live = true, null, 60f, 60f, game, 0)
        assertNull(h.next(live = false, null, null, null, "io.github.zahakj.tandem", 1_000))
    }

    @Test fun theGamesOwnCountIsKeptAWhileBeforeTheDisplaysTakesOver() {
        val h = ReadoutHold(gameGraceMs = 8_000)
        val a = h.next(live = true, 17f, 34f, 20f, game, 0)!!
        assertTrue(a.game); assertEquals(17f, a.fps)
        // Peanuts+' file goes quiet: the game's 17 stays (stale), not the display's 34.
        val b = h.next(live = true, null, 34f, 20f, game, 3_000)!!
        assertTrue(b.game); assertEquals(17f, b.fps); assertTrue(b.stale)
        // Quiet for longer than the grace: the display's count, plainly.
        val c = h.next(live = true, null, 34f, 20f, game, 9_000)!!
        assertFalse(c.game); assertEquals(34f, c.fps); assertFalse(c.stale)
    }

    @Test fun frameGenerationShowsApartFromTheRealRate() {
        // Peanuts+ with frame generation: 30 real, 30 made up, 60 on screen (SurfaceFlinger agrees), no target said.
        val shown60 = FrameMath.stats(FloatArray(120) { 16.6667f }, 16.6667f)!!
        val p = PeanutsFrames(1_000, 30f, 60f, null, null, null, null, null, generatedFps = 30f)
        val snap = Snapshot(at = 1_000, access = true, pkg = game, frames = shown60, refreshHz = 60f, peanuts = p)
        val r = ReadoutHold().next(snap, live = true)!!
        assertEquals(30f, r.fps); assertTrue(r.game); assertTrue(r.fg)
        assertEquals(30f, r.generated!!, 0.001f)
        // It aims at 30 real frames (the display's 60 over two shown for each real one), never the refresh rate's 60.
        assertEquals(30f, r.target!!, 0.01f)
        assertEquals(60f, snap.shown!!, 0.001f)
        // No game count: the display's 60 less the 30 made up.
        val bare = snap.copy(peanuts = PeanutsFrames(1_000, null, null, null, null, null, null, null, generatedFps = 30f))
        val r2 = ReadoutHold().next(bare, live = true)!!
        assertEquals(30f, r2.fps, 0.01f); assertFalse(r2.game); assertTrue(r2.fg)
        assertEquals(30f, r2.target!!, 0.01f)
        assertEquals(30f, bare.headline!!, 0.01f)
        // Schema 1 and 2 (no generated_fps): as before, no frame generation.
        val r3 = ReadoutHold().next(snap.copy(peanuts = p.copy(generatedFps = null)), live = true)!!
        assertFalse(r3.fg); assertNull(r3.generated); assertEquals(30f, r3.fps)
    }

    @Test fun aSmallWobbleKeepsTheFigure() {
        val h = ReadoutHold()
        assertEquals(59.6f, h.next(live = true, 59.6f, null, 60f, game, 0)!!.fps, 0.01f)
        // 59.4 would read 59 and flip back: the figure stays.
        assertEquals(59.6f, h.next(live = true, 59.4f, null, 60f, game, 1_000)!!.fps, 0.01f)
        // A real change goes through.
        assertEquals(52f, h.next(live = true, 52f, null, 60f, game, 2_000)!!.fps, 0.01f)
    }

    @Test fun underTheGamesOwnCapItSaysSoAndNeverReadsAbove() {
        val h = ReadoutHold()
        // Bayonetta caps itself at 30 for a cutscene; the count over the last seconds is still coming down.
        val r = h.next(live = true, 45f, null, 30f, game, 0, cap = 30f)!!
        assertTrue(r.cap)
        assertEquals(30f, r.fps, 0.01f)
        // Back to play at 60: no cap under the screen's rate.
        val p = h.next(live = true, 40f, null, 60f, game, 1_000)!!
        assertFalse(p.cap)
        assertEquals(40f, p.fps, 0.01f)
    }
}
