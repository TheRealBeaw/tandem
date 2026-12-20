package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class RegionChainTest {
    @Test fun brazilFallsBackToTheUsaThenEuropeAndOnlyThenTheWorld() {
        assertEquals(
            listOf(Region.BR, Region.US, Region.EU, Region.World, Region.JP),
            RegionChain.of(Region.BR).steps,
        )
    }

    @Test fun brazilComesBeforeTheWorldInTheRegionList() {
        assertEquals(listOf(Region.US, Region.EU, Region.JP, Region.BR, Region.World), Region.entries)
    }

    @Test fun forBrazilAPictureWithNoRegionComesAfterTheUsaAndBeforeEurope() {
        val chain = RegionChain.of(Region.BR)
        assertEquals(0, chain.rankOf(Region.BR))
        assertEquals(1, chain.rankOf(Region.US))
        assertEquals(2, chain.neutral)
        assertEquals(3, chain.rankOf(Region.EU))
        assertEquals(4, chain.rankOf(Region.World))
        assertEquals(5, chain.rankOf(Region.JP))
        assertEquals(6, chain.unlisted)
        assertEquals(chain.neutral, chain.rankOfCode(""))
        assertEquals(chain.neutral, ScreenScraper.rankOf("ss", chain))
        assertEquals(chain.rankOf(Region.EU), chain.rankOfTags(Match.tags("Game (Europe)")))
    }

    @Test fun forTheOtherRegionsAPictureWithNoRegionRanksWithTheWorld() {
        for (pref in Region.entries.filter { it != Region.BR }) {
            val chain = RegionChain.of(pref)
            assertEquals("$pref", chain.rankOf(Region.World), chain.neutral)
            assertEquals("$pref", chain.steps.size, chain.unlisted)
        }
        assertEquals(1, RegionChain.of(Region.US).neutral)
    }

    @Test fun otherRegionsKeepTheirOrderAndListEachOnce() {
        assertEquals(listOf(Region.US, Region.World, Region.EU, Region.JP), RegionChain.of(Region.US).steps)
        assertEquals(listOf(Region.EU, Region.World, Region.US, Region.JP), RegionChain.of(Region.EU).steps)
        assertEquals(listOf(Region.JP, Region.World, Region.US, Region.EU), RegionChain.of(Region.JP).steps)
        assertEquals(listOf(Region.World, Region.US, Region.EU, Region.JP), RegionChain.of(Region.World).steps)
    }

    @Test fun everyRegionIsInEveryChain() {
        for (pref in Region.entries) assertTrue("$pref", RegionChain.of(pref).steps.size >= 4)
        for (pref in Region.entries) assertEquals(pref, RegionChain.of(pref).steps.first())
    }

    @Test fun aRankIsThePlaceInTheChainAndUnknownOnesComeLast() {
        val chain = RegionChain.of(Region.BR)
        assertEquals(0, chain.rankOf(Region.BR))
        assertEquals(1, chain.rankOf(Region.US))
        assertEquals(0, chain.rankOfCode("br"))
        assertEquals(1, chain.rankOfCode("us"))
        assertEquals(chain.unlisted, chain.rankOfCode("pt"))
        // A picture that names no region (a hero, a screenshot) is not worse than one from a region nobody asked for.
        assertEquals(chain.neutral, chain.rankOfCode(""))
        assertEquals(chain.neutral, ScreenScraper.rankOf("", chain))
        assertEquals(chain.neutral, ScreenScraper.rankOf("ss", chain))
        assertEquals(chain.unlisted, ScreenScraper.rankOf("fr", chain))
        assertEquals(0, ScreenScraper.rankOf("br", chain))
        assertEquals(RegionChain.of(Region.US).rankOf(Region.World), RegionChain.of(Region.US).neutral)
    }

    @Test fun aNoIntroNameRanksByItsBestRegionTag() {
        val chain = RegionChain.of(Region.BR)
        assertEquals(0, chain.rankOfTags(Match.tags("Sonic Spinball (USA, Europe, Brazil) (Beta)")))
        assertEquals(1, chain.rankOfTags(Match.tags("Aladdin (USA)")))
        assertEquals(chain.unlisted, chain.rankOfTags(Match.tags("Aladdin (Germany)")))
        assertEquals(chain.unlisted, chain.rankOfTags(emptyList()))
    }

    @Test fun aCountryCodeInATosecStyleNameRanksLikeItsRegion() {
        val chain = RegionChain.of(Region.BR)
        assertEquals(0, chain.rankOfTags(Match.tags("Futebol (1991)(Milmar)(BR)[p]")))
        assertEquals(0, chain.rankOfTags(Match.tags("Alien (198x)(CCE)(NTSC)(BR)")))
        assertEquals(0, chain.rankOfTags(Match.tags("Castle of Illusion Starring Mickey Mouse (BR)")))
        assertEquals(1, chain.rankOfTags(Match.tags("Contra (1988)(Konami)(US)")))
        assertEquals(1, chain.rankOfTags(Match.tags("Gradius (1986)(Konami)(JP-US)")))
        assertEquals(chain.rankOf(Region.EU), chain.rankOfTags(Match.tags("Zelda (1987)(Nintendo)(EU)")))
        assertEquals(chain.unlisted, chain.rankOfTags(Match.tags("Game (1990)(Taito)(AS)")))
        assertEquals(chain.unlisted, chain.rankOfTags(Match.tags("Game (1990)(Taito)(NTSC)")))
    }

    @Test fun aCountryCodeCountsLikeItsTagWhenChoosingAmongPictures() {
        val names = arrayOf("Futebol (1991)(Milmar)(JP)[p]", "Futebol (1991)(Milmar)(US)[p]", "Futebol (1991)(Milmar)(BR)[p]")
        assertEquals(names.reversed(), Match.ranking(Region.BR, "Futebol.nes").order(names.toList()))
    }

    @Test fun theDevicesCountryPicksTheRegion() {
        val before = Locale.getDefault()
        try {
            for ((tag, region) in listOf(
                "pt-BR" to Region.BR, "en-US" to Region.US, "en-CA" to Region.US, "es-MX" to Region.US,
                "ja-JP" to Region.JP, "pt-PT" to Region.EU, "fr-FR" to Region.EU, "en" to Region.US,
            )) {
                Locale.setDefault(Locale.forLanguageTag(tag))
                assertEquals(tag, region, Region.fromLocale())
            }
        } finally { Locale.setDefault(before) }
    }

    @Test fun regionCodesAndTagsAreUnique() {
        assertEquals(Region.entries.size, Region.entries.map { it.code }.toSet().size)
        assertEquals(Region.entries.size, Region.entries.map { it.tag }.toSet().size)
    }
}
