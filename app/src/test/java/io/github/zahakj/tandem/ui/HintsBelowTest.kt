package io.github.zahakj.tandem.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HintsBelowTest {
    private data class Row(val name: String, val dormant: Boolean)

    private fun pick(vararg rows: Row) = HintsBelow.newestAwake(rows.toList()) { it.dormant }?.name

    @Test fun theNewestRowWins() {
        assertEquals("page", pick(Row("category", false), Row("page", false)))
    }

    @Test fun aHiddenKeptScreenNeverSpeaksForTheOneInFront() {
        // Settings kept composed behind the icon grid: its "A Open · X · B Back" must not reach a tile's details.
        assertNull(pick(Row("settings", true)))
        assertEquals("folder", pick(Row("folder", false), Row("settings", true)))
    }

    @Test fun nothingShownNothingDrawn() {
        assertNull(pick())
    }
}
