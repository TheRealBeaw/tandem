package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.data.Look
import org.junit.Assert.assertEquals
import org.junit.Test

/** Settings › Home & layout › Systems open on: which tab a system's world on the Console opens on. */
class WorldStartTest {
    private val played = listOf("recent", "top", "all", "more")
    private val neverPlayed = listOf("all", "more")

    @Test fun recentIsTheDefaultAndKeepsTodaysBehaviour() {
        assertEquals(WorldStart.RECENT, Look().worldStart)
        assertEquals(0, WorldStart.tab(played, WorldStart.RECENT, last = "all"))
        // Nothing played: Recent is left out, so the world opens on All games as before.
        assertEquals(0, WorldStart.tab(neverPlayed, WorldStart.RECENT, last = null))
    }

    @Test fun allGamesOpensOnAllGames() {
        assertEquals(2, WorldStart.tab(played, WorldStart.ALL, last = "recent"))
        assertEquals(0, WorldStart.tab(neverPlayed, WorldStart.ALL, last = null))
    }

    @Test fun whereILeftOffReturnsToTheLastTab() {
        assertEquals(1, WorldStart.tab(played, WorldStart.LAST, last = "top"))
        assertEquals(3, WorldStart.tab(played, WorldStart.LAST, last = "more"))
        // Never opened this run, or that tab is empty now: the first tab.
        assertEquals(0, WorldStart.tab(played, WorldStart.LAST, last = null))
        assertEquals(0, WorldStart.tab(neverPlayed, WorldStart.LAST, last = "top"))
    }
}
