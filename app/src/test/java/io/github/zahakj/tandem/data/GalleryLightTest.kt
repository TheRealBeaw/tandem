package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Gallery's aura: soft, dim enough for white words, and never see-through. */
class GalleryLightTest {
    private fun channels(p: Int) = listOf((p shr 16) and 0xff, (p shr 8) and 0xff, p and 0xff)

    @Test fun aWhitePictureIsDimmedToTheCeiling() {
        val out = GalleryLight.soften(IntArray(16 * 9) { 0xFFFFFFFF.toInt() }, 16, 9)
        assertTrue(out.all { p -> channels(p).all { it in (GalleryLight.CEILING - 2)..GalleryLight.CEILING } })
        assertTrue(out.all { (it ushr 24) == 0xff })
    }

    @Test fun aDarkPictureStaysDarkAndKeepsItsHue() {
        val out = GalleryLight.soften(IntArray(16 * 9) { 0xFF102040.toInt() }, 16, 9)
        val (r, g, b) = channels(out[40])
        assertTrue(r < g && g < b && b <= 0x40)
    }

    @Test fun aSpeckIsSpreadOverItsNeighbours() {
        val px = IntArray(16 * 9) { 0xFF000000.toInt() }
        px[4 * 16 + 8] = 0xFF00FF00.toInt()
        val out = GalleryLight.soften(px, 16, 9)
        assertTrue(channels(out[4 * 16 + 8])[1] > channels(out[4 * 16 + 9])[1])
        assertTrue(channels(out[4 * 16 + 9])[1] > 0)
        assertEquals(0, channels(out[4 * 16 + 11])[1])
    }

    @Test fun averageStaysInAReadableRange() {
        assertEquals(listOf(72, 72, 72), channels(GalleryLight.average(IntArray(8) { 0xFF000000.toInt() })))
        assertEquals(listOf(200, 200, 200), channels(GalleryLight.average(IntArray(8) { 0xFFFFFFFF.toInt() })))
        assertEquals(listOf(100, 120, 140), channels(GalleryLight.average(intArrayOf(0xFF506478.toInt(), 0xFF788CA0.toInt()))))
        assertEquals(listOf(96, 96, 96), channels(GalleryLight.average(IntArray(0))))
    }

    private fun strip(w: Int, h: Int, left: Int, right: Int) = IntArray(w * h) { i -> val x = i % w; if (x < left || x >= w - right) 0xFF000000.toInt() else 0xFFE0E0E0.toInt() }

    @Test fun aPillarboxIsFoundAndAPlainPictureHasNone() {
        assertEquals(0.174f, GalleryLight.sideBars(strip(100, 8, 17, 17), 100, 8), 0.0001f)
        // Uneven: the narrower side counts, so nothing of the picture is cut.
        assertEquals(0.104f, GalleryLight.sideBars(strip(100, 8, 10, 30), 100, 8), 0.0001f)
        assertEquals(0f, GalleryLight.sideBars(strip(100, 8, 0, 0), 100, 8), 0f)
        assertEquals(0f, GalleryLight.sideBars(strip(100, 8, 20, 0), 100, 8), 0f)
        // A dark edge is no border, and a black picture is no pillarbox.
        assertEquals(0f, GalleryLight.sideBars(strip(100, 8, 2, 2), 100, 8), 0f)
        assertEquals(0f, GalleryLight.sideBars(IntArray(800) { 0xFF000000.toInt() }, 100, 8), 0f)
        assertEquals(0f, GalleryLight.sideBars(strip(100, 8, 40, 40), 100, 8), 0f)
    }
}
