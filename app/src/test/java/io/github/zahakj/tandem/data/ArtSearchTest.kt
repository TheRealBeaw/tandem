package io.github.zahakj.tandem.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ArtSearchTest {
    private val ss = ScrapeSource.ScreenScraper
    private val lb = ScrapeSource.LaunchBox
    private val libretro = ScrapeSource.Libretro

    private val asked = ArrayList<ScrapeSource>()
    private val fetched = ArrayList<String>()
    private val lines = ArrayList<String>()

    private fun search(offers: Map<ScrapeSource, List<RankedUrl>>, failing: Set<String> = emptySet(), preferred: ScrapeSource? = null) = ArtSearch(
        offers.keys.toList(),
        offer = { s -> asked += s; offers.getValue(s) },
        fetch = { _, art -> fetched += art.url; if (art.url in failing) null else File(art.url) },
        trace = { lines += it },
        label = "Box \"Game\"",
        preferred = preferred,
    )

    @Test fun theSourcePreferredForAKindIsTakenAsFoundWhateverItsRegion() = runBlocking {
        val sgdb = ScrapeSource.SteamGridDb
        val offers = linkedMapOf(sgdb to listOf(RankedUrl("sgdb-logo", 1)), ss to listOf(RankedUrl("ss-us", 0)))
        assertEquals("sgdb-logo", search(offers, preferred = sgdb).run()!!.art.url)
        assertEquals(listOf(sgdb), asked)
        asked.clear()
        // Without that preference the asked region wins, as for every other source.
        assertEquals("ss-us", search(offers).run()!!.art.url)
    }

    @Test fun theSourceThatHasTheAskedRegionBeatsAnEarlierOneThatDoesNot() = runBlocking {
        val found = search(linkedMapOf(
            ss to listOf(RankedUrl("ss-us", 1)),
            libretro to listOf(RankedUrl("libretro-br", 0)),
        )).run()!!
        assertEquals(libretro, found.source)
        assertEquals("libretro-br", found.art.url)
    }

    @Test fun theEarlierSourceWinsATie() = runBlocking {
        val found = search(linkedMapOf(
            ss to listOf(RankedUrl("ss-us", 1)),
            lb to listOf(RankedUrl("lb-us", 1)),
        )).run()!!
        assertEquals(ss, found.source)
    }

    @Test fun nothingAfterTheAskedRegionIsAsked() = runBlocking {
        val s = search(linkedMapOf(
            ss to listOf(RankedUrl("ss-br", 0)),
            lb to listOf(RankedUrl("lb-br", 0)),
        ))
        assertEquals("ss-br", s.run()!!.art.url)
        assertEquals(listOf(ss), asked)
        assertEquals(listOf("ss-br"), fetched)
    }

    @Test fun whenTheAskedRegionDoesNotDownloadTheNextBestDoes() = runBlocking {
        val found = search(
            linkedMapOf(ss to listOf(RankedUrl("ss-br", 0)), lb to listOf(RankedUrl("lb-us", 1)), libretro to listOf(RankedUrl("libretro-eu", 3))),
            failing = setOf("ss-br"),
        ).run()!!
        assertEquals("lb-us", found.art.url)
        assertEquals(listOf("ss-br", "lb-us"), fetched)
    }

    @Test fun aWorseRankedPictureIsUsedWhenItIsTheOnlyOne() = runBlocking {
        val found = search(linkedMapOf(ss to listOf(RankedUrl("ss-jp", 4)), lb to emptyList())).run()!!
        assertEquals("ss-jp", found.art.url)
        assertEquals(listOf(ss, lb), asked)
    }

    @Test fun aSourceOffersItsFirstTwoPicturesOnly() = runBlocking {
        val s = search(
            linkedMapOf(ss to listOf(RankedUrl("a", 2), RankedUrl("b", 2), RankedUrl("c", 2))),
            failing = setOf("a", "b", "c"),
        )
        assertNull(s.run())
        assertEquals(listOf("a", "b"), fetched)
        assertTrue(s.offered)
    }

    @Test fun nothingOfferedMeansNothingIsMarkedOffered() = runBlocking {
        val s = search(linkedMapOf(ss to emptyList(), lb to emptyList()))
        assertNull(s.run())
        assertFalse(s.offered)
    }

    @Test fun aPictureListedByTwoSourcesIsDownloadedOnce() = runBlocking {
        val s = search(
            linkedMapOf(ss to listOf(RankedUrl("same", 1)), lb to listOf(RankedUrl("same", 1))),
            failing = setOf("same"),
        )
        assertNull(s.run())
        assertEquals(listOf("same"), fetched)
    }

    @Test fun theTraceSaysWhyTheRegionWon() = runBlocking {
        search(linkedMapOf(
            ss to listOf(RankedUrl("https://ss.example/a.png", 1, "us")),
            libretro to listOf(RankedUrl("https://libretro.example/b.png", 0, "Brazil")),
        )).run()
        assertEquals(
            listOf(
                "Box \"Game\": asked ScreenScraper, it offered us(1) ss.example/a.png",
                "Box \"Game\": asked Libretro, it offered Brazil(0) libretro.example/b.png",
                "Box \"Game\": chose Libretro Brazil(0) libretro.example/b.png: the asked region, the sources after it are not asked",
            ),
            lines,
        )
    }

    @Test fun theTraceNamesWhatLostWhenNoSourceHadTheRegion() = runBlocking {
        search(linkedMapOf(
            ss to listOf(RankedUrl("https://ss.example/a.png", 3, "eu")),
            lb to listOf(RankedUrl("https://lb.example/b.png", 1, "North America")),
        )).run()
        val last = lines.last()
        assertTrue(last, last.startsWith("Box \"Game\": chose LaunchBox North America(1) lb.example/b.png: no source had the asked region"))
        assertTrue(last, last.endsWith("ahead of ScreenScraper eu(3) ss.example/a.png"))
    }

    @Test fun theTraceReportsAFailedDownloadAndANoRegionPicture() = runBlocking {
        search(
            linkedMapOf(ss to listOf(RankedUrl("https://ss.example/a.png", 0, "br")), lb to listOf(RankedUrl("https://lb.example/b.png", 2))),
            failing = setOf("https://ss.example/a.png"),
        ).run()
        assertTrue(lines.any { it == "Box \"Game\": ScreenScraper br(0) ss.example/a.png did not download" })
        assertTrue(lines.last().startsWith("Box \"Game\": chose LaunchBox no region(2) lb.example/b.png"))
    }

    @Test fun theTraceNeverCarriesAQueryString() = runBlocking {
        search(linkedMapOf(
            ss to listOf(RankedUrl("https://api.screenscraper.fr/api2/mediaJeu.php?devid=id&devpassword=secret&sspassword=other", 0, "br")),
        )).run()
        assertTrue(lines.isNotEmpty())
        for (l in lines) {
            assertFalse(l, l.contains("secret") || l.contains("other") || l.contains("devid") || l.contains('?'))
        }
        assertTrue(lines.any { it.contains("api.screenscraper.fr/api2/mediaJeu.php") })
    }

    @Test fun anAddressIsWrittenWithoutSchemeQueryOrFragment() {
        assertEquals("host/p/a.png", TraceUrl.of("https://host/p/a.png?x=1#f"))
        assertEquals("host/p", TraceUrl.of("http://host/p"))
        assertEquals("no-scheme/x", TraceUrl.of("no-scheme/x?y"))
    }

    @Test fun aPictureWithNoRegionKeepsItsPlaceAgainstOneWithoutEither() = runBlocking {
        // ScreenScraper's heroes name no region; they must not lose to another source's picture that names none either.
        val chain = RegionChain.of(Region.BR)
        val found = search(linkedMapOf(
            ss to listOf(RankedUrl("ss-hero", ScreenScraper.rankOf("", chain))),
            lb to listOf(RankedUrl("lb-hero", chain.neutral)),
        )).run()!!
        assertEquals(ss, found.source)
    }

    @Test fun theBetterLanguageWinsATieOnRegion() = runBlocking {
        val found = search(linkedMapOf(
            ss to listOf(RankedUrl("ss-us", 1, languageRank = 2)),
            libretro to listOf(RankedUrl("libretro-us", 1, languageRank = 1)),
        )).run()!!
        assertEquals("libretro-us", found.art.url)
    }

    @Test fun theRegionBeatsTheLanguage() = runBlocking {
        val found = search(linkedMapOf(
            ss to listOf(RankedUrl("ss-us", 1, languageRank = 2)),
            lb to listOf(RankedUrl("lb-eu", 2, languageRank = 0)),
        )).run()!!
        assertEquals("ss-us", found.art.url)
    }
}
