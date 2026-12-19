package io.github.zahakj.tandem.ui

import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.data.CoverSource
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class CoverArtsTest {
    private fun art(source: CoverSource, w: Int, h: Int) = CoverArts.Art(File("$source-$w-$h"), source, w, h)

    @Test
    fun aTallCoverFillsTheHeightOfItsSlot() {
        val size = art(CoverSource.Box, 800, 1000).fit(200.dp, 200.dp)
        assertEquals(160f, size.width.value, 0.01f)
        assertEquals(200f, size.height.value, 0.01f)
    }

    @Test
    fun aWideCoverFillsTheWidthOfItsSlot() {
        val size = art(CoverSource.Box, 899, 800).fit(200.dp, 200.dp)
        assertEquals(200f, size.width.value, 0.01f)
        assertEquals(200f / (899f / 800f), size.height.value, 0.01f)
    }

    @Test
    fun aBannerOrAStripNeverMakesAnAbsurdCard() {
        assertEquals(1.8f, art(CoverSource.Key, 3000, 1000).ratio, 0.001f)
        assertEquals(0.5f, art(CoverSource.Box, 100, 1000).ratio, 0.001f)
    }
}
