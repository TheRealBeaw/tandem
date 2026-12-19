package io.github.zahakj.tandem.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** How far a Ken Burns hero is enlarged and shifted (issue #57: a 1080p hero lost its sides on the Thor's 1080p screen). */
class KenBurnsFrameTest {
    // The Thor's top screen, and its density rounded up so the bounds hold on denser screens too.
    private val w = 1920f
    private val h = 1080f
    private val density = 3f
    private val amounts = listOf(0.6f, 1f, 1.5f)
    private val dirs = listOf(-1f, 0f, 1f)
    private val phases = (0..20).map { it / 20f }

    @Test fun aStillPictureIsNotEnlarged() {
        val f = KenBurnsFrame.Still
        assertEquals(1f, f.scale, 0f)
        assertEquals(0f, f.dx, 0f)
        assertEquals(0f, f.dy, 0f)
    }

    @Test fun aPausedPictureHoldsTheMiddleUnshifted() {
        val f = KenBurnsFrame.at(0.5f, 1.5f, 1f, -1f, density, w, h)
        assertEquals(0f, f.dx, 0f)
        assertEquals(0f, f.dy, 0f)
        assertEquals(1.03f, f.scale, 0.0001f)
    }

    @Test fun theShiftNeverShowsAnEdge() {
        for (a in amounts) for (x in dirs) for (y in dirs) for (v in phases) {
            val f = KenBurnsFrame.at(v, a, x, y, density, w, h)
            // Scaled about the centre: the picture reaches scale * w / 2 each side, and must still reach past the edge.
            assertTrue("v=$v a=$a x=$x", f.scale * w / 2f >= w / 2f + abs(f.dx) - 0.01f)
            assertTrue("v=$v a=$a y=$y", f.scale * h / 2f >= h / 2f + abs(f.dy) - 0.01f)
        }
    }

    @Test fun aMovingPictureIsEnlargedFarLessThanBefore() {
        // It was 1.08 + 0.08 * amount * v: up to 1.24, a ninth of the width gone from each side.
        val most = amounts.flatMap { a -> dirs.flatMap { x -> dirs.flatMap { y -> phases.map { v -> KenBurnsFrame.at(v, a, x, y, density, w, h).scale } } } }.max()
        assertTrue("most $most", most <= 1.12f)
    }

    @Test fun noSpaceNoFraming() {
        assertEquals(1f, KenBurnsFrame.at(1f, 1.5f, 1f, 1f, density, 0f, 0f).scale, 0f)
    }
}
