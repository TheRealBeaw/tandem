package io.github.zahakj.tandem.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtLightTest {
    private fun flat(argb: Int, w: Int = 64, h: Int = 36) = ArtLight.of(IntArray(w * h) { argb }, w, h)

    @Test fun darkArtNeedsNothing() {
        // Hollow Knight-like: near black with a few mid-grey cells.
        val w = 64; val h = 36
        val px = IntArray(w * h) { i -> if (i % 17 == 0) 0xff505868.toInt() else 0xff10141c.toInt() }
        assertEquals(0f, ArtLight.of(px, w, h).need(0f, 0f, 1f, 1f), 0f)
    }

    @Test fun whiteArtNeedsAll() {
        assertEquals(1f, flat(0xfff4f6fa.toInt()).need(0f, 0f, 1f, 1f), 0.06f)
    }

    @Test fun onlyTheRegionCounts() {
        // Bright top half (a sky), dark bottom half.
        val w = 64; val h = 36
        val px = IntArray(w * h) { i -> if (i / w < h / 2) 0xffffffff.toInt() else 0xff101010.toInt() }
        val l = ArtLight.of(px, w, h)
        assertEquals(1f, l.need(0f, 0f, 1f, 0.2f), 0.06f)
        assertEquals(0f, l.need(0f, 0.6f, 1f, 1f), 0f)
    }

    @Test fun darkTextNeedsTheOpposite() {
        assertEquals(1f, flat(0xff000000.toInt()).need(0f, 0f, 1f, 1f, lightText = false), 0f)
        assertEquals(0f, flat(0xffffffff.toInt()).need(0f, 0f, 1f, 1f, lightText = false), 0f)
    }

    @Test fun shadeIsDarkAndKeepsHue() {
        val s = flat(0xffa0c8ff.toInt()).shade
        assertTrue(Contrast.luminance(s) < 0.1f)
        assertTrue(s.blue > s.red)
    }

    @Test fun shadowAtZeroIsTheBase() {
        val base = androidx.compose.ui.graphics.Shadow(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.7f), androidx.compose.ui.geometry.Offset(0f, 1.5f), 8f)
        assertEquals(base, artShadow(0f, base, 30f))
        assertEquals(null, artShadow(0f, null, 30f))
        assertEquals(30f, artShadow(1f, base, 30f)!!.blurRadius, 0.001f)
    }

    @Test fun scrimReachesBodyContrastForWhiteWords() {
        for (v in listOf(0x70, 0x90, 0xb0, 0xd0, 0xf0, 0xff)) {
            val l = flat((0xff shl 24) or (v shl 16) or (v shl 8) or v)
            val a = l.need(0f, 0f, 1f, 1f) * ArtLight.COVER_MAX
            val g = v / 255f
            val under = Contrast.over(l.shade.copy(alpha = a), androidx.compose.ui.graphics.Color(g, g, g))
            assertTrue("grey $v", Contrast.ratio(androidx.compose.ui.graphics.Color.White, under) >= 4.5f)
        }
    }
}
