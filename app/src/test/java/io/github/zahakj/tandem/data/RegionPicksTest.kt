package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Each source's own way of picking by region, with Brazil asked for. */
class RegionPicksTest {
    private fun media(region: String, url: String) = SsMedia("box-2D", region, url, "png", 0L)

    private fun game(vararg media: SsMedia) = SsGame(null, null, emptyList(), null, null, null, null, null, media.toList())

    @Test fun screenScraperTakesBrazilThenTheUsaThenEuropeThenTheWorld() {
        val all = game(media("eu", "eu"), media("us", "us"), media("wor", "wor"), media("br", "br"))
        assertEquals("br", ScreenScraper.pick(all, MediaKind.Box, Region.BR)!!.url)
        assertEquals("us", ScreenScraper.pick(game(media("eu", "eu"), media("us", "us"), media("wor", "wor")), MediaKind.Box, Region.BR)!!.url)
        assertEquals("eu", ScreenScraper.pick(game(media("eu", "eu"), media("wor", "wor"), media("jp", "jp")), MediaKind.Box, Region.BR)!!.url)
        assertEquals("wor", ScreenScraper.pick(game(media("wor", "wor"), media("jp", "jp")), MediaKind.Box, Region.BR)!!.url)
    }

    @Test fun screenScraperTakesAPictureWithNoRegionBeforeEuropeForBrazilButAfterItForTheOthers() {
        val noRegion = game(media("eu", "eu"), media("", "plain"), media("wor", "wor"))
        assertEquals("plain", ScreenScraper.pick(noRegion, MediaKind.Box, Region.BR)!!.url)
        assertEquals("us", ScreenScraper.pick(game(media("us", "us"), media("", "plain")), MediaKind.Box, Region.BR)!!.url)
        assertEquals("wor", ScreenScraper.pick(noRegion, MediaKind.Box, Region.US)!!.url)
    }

    @Test fun screenScraperKeepsTheOldOrderForTheOtherRegions() {
        val all = game(media("jp", "jp"), media("eu", "eu"), media("us", "us"), media("wor", "wor"))
        assertEquals("us", ScreenScraper.pick(all, MediaKind.Box, Region.US)!!.url)
        assertEquals("eu", ScreenScraper.pick(all, MediaKind.Box, Region.EU)!!.url)
        assertEquals("jp", ScreenScraper.pick(all, MediaKind.Box, Region.JP)!!.url)
        assertEquals("wor", ScreenScraper.pick(all, MediaKind.Box, Region.World)!!.url)
    }

    @Test fun screenScraperPutsItsOwnRegionJustBeforeJapan() {
        assertEquals(listOf("us", "wor", "eu", "ss", "jp"), ScreenScraper.regionOrder(RegionChain.of(Region.US)))
        assertEquals(listOf("br", "us", "ss", "eu", "wor", "jp"), ScreenScraper.regionOrder(RegionChain.of(Region.BR)))
        // Japan asked for: its own pictures first, as before, and ScreenScraper's own last.
        assertEquals(listOf("jp", "wor", "us", "eu", "ss"), ScreenScraper.regionOrder(RegionChain.of(Region.JP)))
        assertEquals("jp", ScreenScraper.pick(game(media("ss", "ss"), media("jp", "jp")), MediaKind.Box, Region.JP)!!.url)
        assertNull(ScreenScraper.pick(game(), MediaKind.Box, Region.BR))
    }

    private fun libretroOrder(pref: Region, rom: String, vararg names: String) = Match.ranking(pref, rom).order(names.toList())

    @Test fun libretroPrefersBrazilThenTheUsaThenEuropeThenTheWorldForABrazilianPlayer() {
        val names = arrayOf("Game (Japan)", "Game (World)", "Game (Europe)", "Game (USA)", "Game (Brazil)")
        assertEquals(
            listOf("Game (Brazil)", "Game (USA)", "Game (Europe)", "Game (World)", "Game (Japan)"),
            libretroOrder(Region.BR, "Game.sfc", *names),
        )
    }

    @Test fun libretroTakesThePreferredRegionBeforeTheRomsOwn() {
        val names = arrayOf("Game (USA)", "Game (Europe)", "Game (Brazil)", "Game (USA, Brazil)")
        assertEquals(
            listOf("Game (USA, Brazil)", "Game (Brazil)", "Game (USA)", "Game (Europe)"),
            libretroOrder(Region.BR, "Game (USA).sfc", *names),
        )
    }

    @Test fun libretroUsesTheRomsRegionOnlyToChooseBetweenEquals() {
        val names = arrayOf("Game (USA) (Rev 1)", "Game (USA, Europe)")
        assertEquals(names.toList(), libretroOrder(Region.BR, "Game.sfc", *names))
        assertEquals(names.reversed(), libretroOrder(Region.BR, "Game (Europe).sfc", *names))
    }

    @Test fun libretroPutsABetaOrPrototypeLast() {
        assertEquals(
            listOf("Game (Japan)", "Game (Brazil) (Beta)"),
            libretroOrder(Region.BR, "Game.sfc", "Game (Brazil) (Beta)", "Game (Japan)"),
        )
        assertEquals(listOf("Game", "Game (USA) (Proto)"), libretroOrder(Region.US, "Game.sfc", "Game (USA) (Proto)", "Game"))
    }

    @Test fun libretroFollowsTheChainOfEveryOtherRegion() {
        val names = arrayOf("Game (Japan)", "Game (Europe)", "Game (World)", "Game (USA)")
        assertEquals(listOf("Game (USA)", "Game (World)", "Game (Europe)", "Game (Japan)"), libretroOrder(Region.US, "Game.sfc", *names))
        assertEquals(listOf("Game (World)", "Game (USA)", "Game (Europe)", "Game (Japan)"), libretroOrder(Region.World, "Game.sfc", *names))
        assertEquals(listOf("Game (Japan)", "Game (World)", "Game (USA)", "Game (Europe)"), libretroOrder(Region.JP, "Game.sfc", *names))
    }

    @Test fun screenScraperOffersItsPicturesInTheOrderItWouldPickThem() {
        val sonic = game(media("au", "au"), media("br", "br"), media("eu", "eu"), media("jp", "jp"), media("kr", "kr"), media("ss", "ss"), media("us", "us"))
        assertEquals(listOf("br", "us", "ss", "eu", "jp", "au", "kr"), ScreenScraper.candidates(sonic, MediaKind.Box, Region.BR).map { it.url })
        assertEquals("us", ScreenScraper.candidates(sonic, MediaKind.Box, Region.US).first().url)
        assertEquals(ScreenScraper.pick(sonic, MediaKind.Box, Region.BR)!!.url, ScreenScraper.candidates(sonic, MediaKind.Box, Region.BR).first().url)
    }

    @Test fun theCoverChooserPutsEverySourcesBrazilianCoverFirst() {
        val chain = RegionChain.of(Region.BR)
        fun c(source: String, rank: Int?) = Candidate(MediaKind.Box, source, "$source-$rank", "", "", rank)
        val found = listOf(
            c("LaunchBox", chain.rankOf(Region.BR)), c("LaunchBox", chain.rankOf(Region.EU)),
            c("SteamGridDB", null), c("ScreenScraper", chain.rankOf(Region.BR)), c("ScreenScraper", chain.rankOf(Region.US)),
        )
        assertEquals(
            listOf("LaunchBox-0", "ScreenScraper-0", "ScreenScraper-1", "SteamGridDB-null", "LaunchBox-${chain.rankOf(Region.EU)}"),
            Candidate.ordered(found, chain).map { it.url },
        )
    }
}
