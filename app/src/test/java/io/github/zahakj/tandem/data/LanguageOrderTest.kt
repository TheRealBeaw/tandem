package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** How a picture's language, where its source tells it, orders what is offered. */
class LanguageOrderTest {
    private val chain = listOf("pt-BR", "pt", "en")

    private fun image(language: String, size: Int) = SteamGridDb.Image("$language-$size", "", size, size, language)

    @Test fun aReleaseNameListsItsLanguagesAndNotItsRegionCodes() {
        assertEquals(listOf("En", "Fr", "Pt-BR"), Match.languages("Game (USA) (En,Fr,Pt-BR)"))
        assertEquals(emptyList<String>(), Match.languages("Game (Japan, USA) (Rev 1)"))
        assertEquals(emptyList<String>(), Match.languages("Gradius (1986)(Konami)(JP-US)"))
        assertEquals(emptyList<String>(), Match.languages("Game (Unl)"))
    }

    @Test fun steamGridDbOffersTheLanguageOfThePlayerBeforeABiggerOne() {
        val images = listOf(image("en", 1024), image("pt", 512), image("ja", 1024), image("", 1024))
        assertEquals(listOf("-1024", "pt-512", "en-1024", "ja-1024"), SteamGridDb.ranked(MediaKind.Box, images, chain).map { it.url })
    }

    @Test fun steamGridDbKeepsTheSizeOrderWithoutALanguageChain() {
        val images = listOf(image("en", 512), image("pt", 1024))
        assertEquals(listOf("pt-1024", "en-512"), SteamGridDb.ranked(MediaKind.Box, images).map { it.url })
    }

    @Test fun libretroTakesTheBestLanguageAfterTheRegionAndBeforeTheRomsOwn() {
        val ranking = Match.ranking(Region.BR, "Game (USA).sfc", chain)
        assertEquals(
            listOf("Game (Brazil)", "Game (Brazil) (Pt)", "Game (Brazil) (En)", "Game (USA) (Pt)"),
            ranking.order(listOf("Game (USA) (Pt)", "Game (Brazil) (En)", "Game (Brazil) (Pt)", "Game (Brazil)")),
        )
    }

    @Test fun libretroTakesAnyOfTheLanguagesAReleaseListsThatFitsBest() {
        val ranking = Match.ranking(Region.BR, "Game.sfc", chain)
        assertEquals(
            listOf("Game (Europe) (En,Pt)", "Game (Europe) (En,Fr)"),
            ranking.order(listOf("Game (Europe) (En,Fr)", "Game (Europe) (En,Pt)")),
        )
    }

    @Test fun theChooserOrdersEqualRegionsByLanguage() {
        val regions = RegionChain.of(Region.BR)
        fun c(url: String, rank: Int?, language: Int) = Candidate(MediaKind.Box, "x", url, "", "", rank, language)
        val found = listOf(c("en", 1, 2), c("pt", 1, 1), c("br-en", 0, 2), c("plain", null, 0))
        assertEquals(listOf("br-en", "pt", "en", "plain"), Candidate.ordered(found, regions).map { it.url })
    }
}
