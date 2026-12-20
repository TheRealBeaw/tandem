package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The cover rule (CoverRule.kt) for every system's kinds of art at every view's block. The art sets are the sizes
 * scrapes really bring (the owner's library: 256 px Switch 2 icons saved as box fronts, 1024 px store icons, 3840 ×
 * 1240 SteamGridDB heroes, 600 × 900 grids, tiny eShop fronts).
 */
class CoverRuleTest {
    private fun scan(w: Int, h: Int) = CoverCandidate(CoverSource.Scan, w, h)
    private fun box(w: Int, h: Int) = CoverCandidate(CoverSource.Box, w, h)
    private fun key(w: Int, h: Int) = CoverCandidate(CoverSource.Key, w, h)

    /** The blocks covers are drawn in on the Thor's top screen (2.3 px a dp), in px. */
    private enum class View(val w: Int, val h: Int) {
        Square(230, 230), Portrait(345, 493), Wide(295, 184), ListRow(92, 92), BigSquare(414, 414),
        SwitchCase(246, 400), Spotlight3ds(244, 276),
    }

    private class Sys(val name: String, val art: List<CoverCandidate>)

    private val systems = listOf(
        Sys("3DS", listOf(box(1024, 1024), scan(880, 1000), key(1920, 620), key(400, 240))),
        Sys("DS", listOf(box(512, 512), scan(576, 640), key(1920, 1080))),
        Sys("GBA", listOf(box(512, 512), scan(640, 640), key(1280, 720))),
        Sys("Switch", listOf(box(1024, 1024), scan(396, 644), key(3840, 1240))),
        // A square picture in a Switch box-front folder is filed as box art, not a scan (CoverArts, Packaging.isScan).
        Sys("Switch 2, a 256 px icon saved as its box front", listOf(box(256, 256), box(1024, 1024), key(3840, 1240))),
        Sys("Switch 2, a 600 x 900 front", listOf(scan(600, 900), box(1024, 1024), key(3840, 1240))),
        Sys("Wii U", listOf(box(1024, 1024), scan(700, 1000), key(1920, 1080))),
        Sys("Windows, a SteamGridDB grid as its box", listOf(box(600, 900), key(1920, 620))),
        Sys("Vita", listOf(box(512, 512), scan(600, 770), key(1920, 1080))),
        Sys("3DS, only a tiny front", listOf(scan(140, 134))),
        Sys("an Android app, only its icon", listOf(box(192, 192))),
        Sys("only key art", listOf(key(1920, 1080))),
    )

    @Test fun everySystemInEveryViewFillsItsBlockWithItsSharpestFittingArt() {
        for (s in systems) for (v in View.entries) {
            val fit = CoverRule.choose(s.art, v.w, v.h)
            assertNotNull("${s.name} in $v", fit)
            fit!!
            val c = s.art[fit.index]
            val zoom = CoverRule.zoom(c.width, c.height, v.w, v.h)
            if (fit.whole) {
                // Shown whole only when nothing could fill the block without being blown up past the limit.
                assertTrue("${s.name} in $v: shown whole", s.art.all { CoverRule.score(it, v.w, v.h) == 0f || CoverRule.zoom(it.width, it.height, v.w, v.h) > CoverRule.MAX_FILL })
                continue
            }
            // A filled block is never cropped past its kind's limit nor blown up past MAX_FILL.
            assertTrue("${s.name} in $v: kept", CoverRule.keep(c.width, c.height, v.w, v.h) >= c.source.minKeep)
            assertTrue("${s.name} in $v: zoom $zoom", zoom <= CoverRule.MAX_FILL)
            // Nothing soft wins while a sharp picture of a kind as good fits the block as well.
            if (zoom > CoverRule.SOFT) for (o in s.art) {
                val sharp = CoverRule.zoom(o.width, o.height, v.w, v.h) <= CoverRule.SOFT
                val asGood = o.source.weight >= c.source.weight && CoverRule.keep(o.width, o.height, v.w, v.h) >= CoverRule.keep(c.width, c.height, v.w, v.h) * 0.8f
                assertFalse("${s.name} in $v: a sharper picture was there", sharp && asGood && CoverRule.score(o, v.w, v.h) > 0f)
            }
            // A box cut down in height keeps its top (the band, the title); one cut across keeps its middle.
            val taller = c.width.toFloat() / c.height < v.w.toFloat() / v.h
            if (c.source.boxLike && taller) assertTrue("${s.name} in $v: from the top", fit.biasY < 0f)
            if (c.source.boxLike && !taller) assertEquals(0f, fit.biasY, 0f)
            if (!c.source.boxLike) assertTrue(fit.detect)
        }
    }

    @Test fun aSwitch2GameWithASmallIconAsItsBoxFrontShowsItsBigIcon() {
        // Star Fox and Ocarina of Time on the owner's Thor: the 256 px box front was blown up 1.9 times in the carousel.
        val art = systems.first { it.name.startsWith("Switch 2, a 256") }.art
        for (v in listOf(View.Portrait, View.Square, View.SwitchCase, View.BigSquare)) {
            assertEquals("$v", 1, CoverRule.choose(art, v.w, v.h)!!.index)
        }
    }

    @Test fun aRealFrontWinsInTallBlocksAndTheIconInSquareOnes() {
        val art = systems.first { it.name.startsWith("Switch 2, a 600") }.art
        assertEquals(0, CoverRule.choose(art, View.Portrait.w, View.Portrait.h)!!.index)
        assertEquals(0, CoverRule.choose(art, View.SwitchCase.w, View.SwitchCase.h)!!.index)
        // Cropping the tall box to a square would cut most of it; the square store icon was made for the square.
        assertEquals(1, CoverRule.choose(art, View.Square.w, View.Square.h)!!.index)
        val switch = systems.first { it.name == "Switch" }.art
        assertEquals(1, CoverRule.choose(switch, View.Portrait.w, View.Portrait.h)!!.index)
        assertEquals(0, CoverRule.choose(switch, View.Square.w, View.Square.h)!!.index)
    }

    @Test fun wideCardsTakeWideArtWhenItFits() {
        val wii = systems.first { it.name == "Wii U" }.art
        val fit = CoverRule.choose(wii, View.Wide.w, View.Wide.h)!!
        assertEquals(CoverSource.Key, wii[fit.index].source)
        // A 3 : 1 banner never goes into a tall card.
        val windows = systems.first { it.name.startsWith("Windows") }.art
        assertEquals(0f, CoverRule.score(windows[1], View.Portrait.w, View.Portrait.h), 0f)
        assertEquals(0, CoverRule.choose(windows, View.Portrait.w, View.Portrait.h)!!.index)
    }

    @Test fun aLandscapeBoxBeatsAScreenshotInTallAndSquareBlocks() {
        // A SNES game: its box is 1.37 : 1 and its title screen and screenshot are 256 x 224 prints.
        val snes = listOf(box(1024, 746), scan(680, 500), key(256, 224), key(256, 224), key(1280, 720))
        for (v in listOf(View.Portrait, View.Square, View.BigSquare, View.SwitchCase, View.ListRow)) {
            assertTrue("$v", snes[CoverRule.choose(snes, v.w, v.h)!!.index].source.boxLike)
        }
        // Cropped to a tall card it would lose most of the box, so the box is shown whole.
        assertTrue(CoverRule.choose(snes, View.Portrait.w, View.Portrait.h)!!.whole)
        // Without a box, a print still stands in for the cover.
        val prints = snes.filter { !it.source.boxLike }
        assertEquals(CoverSource.Key, prints[CoverRule.choose(prints, View.Portrait.w, View.Portrait.h)!!.index].source)
    }

    @Test fun aTinyPictureIsShownWholeOverItsBlurNotBlownUp() {
        val tiny = listOf(scan(140, 134))
        val big = CoverRule.choose(tiny, View.Portrait.w, View.Portrait.h)!!
        assertTrue(big.whole)
        val (w, h) = CoverRule.containSize(140, 134, View.Portrait.w, View.Portrait.h)
        assertEquals(210, w)
        assertEquals(201, h)
        // In a list row it is big enough to fill.
        assertFalse(CoverRule.choose(tiny, View.ListRow.w, View.ListRow.h)!!.whole)
        // Key art that can't be cropped into the block is shown whole too, never cropped to a sliver.
        assertTrue(CoverRule.choose(listOf(key(3840, 1240)), View.Portrait.w, View.Portrait.h)!!.whole)
    }

    @Test fun withNoEnlargeLimitATinyPictureStillFillsItsBox() {
        // The carousel's boxes stand in a row at one size: a small icon fills its box like the rest.
        val tiny = listOf(scan(140, 134))
        assertFalse(CoverRule.choose(tiny, View.Portrait.w, View.Portrait.h, Float.MAX_VALUE)!!.whole)
        // Key art that can't be cropped into the block is still shown whole: no sliver.
        assertTrue(CoverRule.choose(listOf(key(3840, 1240)), View.Portrait.w, View.Portrait.h, Float.MAX_VALUE)!!.whole)
    }

    @Test fun thePlayersOwnPickLeadsItsKind() {
        val art = listOf(box(1024, 1024), CoverCandidate(CoverSource.Picked, 512, 512), scan(900, 1000))
        assertEquals(1, CoverRule.choose(art, View.Square.w, View.Square.h)!!.index)
        // Unless it would be blown up past the soft limit while a sharp one fills the block.
        assertEquals(0, CoverRule.choose(listOf(box(1024, 1024), CoverCandidate(CoverSource.Picked, 128, 128)), 414, 414)!!.index)
    }

    @Test fun noPictureNoCover() {
        assertNull(CoverRule.choose(emptyList(), 100, 100))
        assertNull(CoverRule.choose(listOf(box(0, 0)), 100, 100))
    }

    @Test fun foldersSayWhatAPictureIs() {
        assertEquals(CoverSource.Scan, CoverSource.ofFolder("box2dfront"))
        assertEquals(CoverSource.Box, CoverSource.ofFolder("icon"))
        assertEquals(CoverSource.Box, CoverSource.ofFolder("covers"))
        assertEquals(CoverSource.Key, CoverSource.ofFolder("hero"))
        assertEquals(CoverSource.Key, CoverSource.ofFolder("screenshot_title"))
        assertNull(CoverSource.ofFolder("logo"))
        assertNull(CoverSource.ofFolder("box2dside"))
        assertNull(CoverSource.ofFolder("videos"))
    }

    @Test
    fun aBoxShapesTheCardBeforeKeyArt() {
        val cands = listOf(CoverCandidate(CoverSource.Key, 2560, 826), CoverCandidate(CoverSource.Box, 633, 1024))
        assertEquals(1, CoverRule.shapeIndex(cands))
    }

    @Test
    fun ofTwoBoxesTheHeavierKindThenTheBiggerCopyShapesTheCard() {
        val box = CoverCandidate(CoverSource.Box, 633, 1024)
        assertEquals(1, CoverRule.shapeIndex(listOf(box, CoverCandidate(CoverSource.Scan, 557, 900))))
        assertEquals(1, CoverRule.shapeIndex(listOf(box, CoverCandidate(CoverSource.Box, 1266, 2048))))
    }

    @Test
    fun aGameWithOnlyKeyArtIsShapedByItAndOneWithNoArtByNothing() {
        assertEquals(0, CoverRule.shapeIndex(listOf(CoverCandidate(CoverSource.Key, 1920, 1080))))
        assertNull(CoverRule.shapeIndex(emptyList()))
    }

    /**
     * Before the pictures' sizes are read, a card draws its box art cropped by the picture as drawn (GameCover's
     * BoxCrop, which scales it to cover the block first): it must sit where the rule puts it once they are, or the art
     * slides inside its card as Tandem opens.
     */
    @Test
    fun aBoxDrawnBeforeItsSizeIsKnownSitsWhereTheRulePutsIt() {
        for (s in systems) for (v in View.values()) {
            val fit = CoverRule.choose(s.art, v.w, v.h) ?: continue
            val c = s.art[fit.index]
            if (!c.source.boxLike || fit.whole) continue
            val z = maxOf(v.w.toFloat() / c.width, v.h.toFloat() / c.height)
            val drawnW = Math.round(c.width * z); val drawnH = Math.round(c.height * z)
            // Where the picture's top lands, in px: within the pixel the drawn size was rounded to.
            fun top(bias: Float) = (v.h - drawnH) / 2f * (1f + bias)
            val early = CoverRule.boxBiasY(drawnW, drawnH, v.w, v.h, slack = 0.01f)
            assertEquals("${s.name} in $v", top(fit.biasY), top(early), 1f)
        }
    }
}
