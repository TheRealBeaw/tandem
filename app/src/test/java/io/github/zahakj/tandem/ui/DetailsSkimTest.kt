package io.github.zahakj.tandem.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/** When the details screen waits for the highlight to rest (DetailsSkim). */
class DetailsSkimTest {
    @Test fun aPressShowsAtOnce() {
        assertEquals(0L, DetailsSkim.wait(DetailsSkim.SKIM_MS))
        assertEquals(0L, DetailsSkim.wait(2_000))
    }

    @Test fun aHeldDpadWaitsForTheHighlightToRest() {
        assertEquals(DetailsSkim.SETTLE_MS, DetailsSkim.wait(50))
        assertEquals(DetailsSkim.SETTLE_MS, DetailsSkim.wait(0))
    }

    @Test fun aClockGoingBackIsNoSkim() {
        assertEquals(0L, DetailsSkim.wait(-5))
    }
}
