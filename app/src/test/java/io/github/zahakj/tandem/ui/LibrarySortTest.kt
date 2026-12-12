package io.github.zahakj.tandem.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * L1 / R1 in the Library show the new order from its top (LibraryHome.kt, LibrarySort). The bug: the list kept its
 * place on the highlighted game, so the rows around it looked the same and the order seemed to change only after a
 * restart.
 */
class LibrarySortTest {
    private val order = listOf("a", "b", "c", "d", "e", "f")

    @Test fun aGameStillInTheTopRowsKeepsTheHighlight() {
        assertEquals("c", LibrarySort.landing(order, "c", rows = 4))
    }

    @Test fun aGameFurtherDownGivesItToTheFirst() {
        assertEquals("a", LibrarySort.landing(order, "f", rows = 4))
    }

    @Test fun nothingHighlightedGoesToTheFirst() {
        assertEquals("a", LibrarySort.landing(order, null, rows = 4))
        assertEquals("a", LibrarySort.landing(order, "gone", rows = 4))
    }

    @Test fun beforeTheListIsLaidOutOnlyTheFirstCounts() {
        assertEquals("a", LibrarySort.landing(order, "b", rows = 0))
        assertEquals("a", LibrarySort.landing(order, "a", rows = 0))
    }

    @Test fun anEmptyListLandsNowhere() {
        assertNull(LibrarySort.landing(emptyList(), "a", rows = 4))
    }
}
