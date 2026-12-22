package io.github.zahakj.tandem.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Up and Down in a lazy list or grid: how far it scrolls before the focus search can step to the next line. */
class LazyDpadTest {
    // A grid of three columns 100 px wide, lines 100 px tall with 10 px between, in a viewport 400 px tall.
    private fun cell(line: Int, col: Int, top: Float = 0f) =
        LaidItem(top + line * 110f, top + line * 110f + 100f, col * 110f, col * 110f + 100f)

    @Test fun aWhollyShownNeighbourIsLeftToTheFocusSearch() {
        val laid = (0..2).flatMap { l -> (0..2).map { c -> cell(l, c) } }
        assertNull(lazyScrollFor(down = false, from = laid[4], laid = laid, viewport = 400f, line = 110f, canScroll = true))
    }

    @Test fun aLinePeekingInAtTheTopIsScrolledWhollyOnScreen() {
        // Scrolled so line 0 shows only its last 30 px: Up from line 1 scrolls 70 px up first.
        val laid = (0..3).flatMap { l -> (0..2).map { c -> cell(l, c, top = -70f) } }
        assertEquals(-70f, lazyScrollFor(down = false, from = laid[3], laid = laid, viewport = 400f, line = 110f, canScroll = true)!!, 0.01f)
    }

    @Test fun aLinePeekingInAtTheBottomToo() {
        val laid = (0..3).flatMap { l -> (0..2).map { c -> cell(l, c) } }
        // Line 3 runs 330 to 430 in a 400 px viewport: Down from line 2 scrolls 30 px.
        assertEquals(30f, lazyScrollFor(down = true, from = laid[6], laid = laid, viewport = 400f, line = 110f, canScroll = true)!!, 0.01f)
    }

    @Test fun aLineNotLaidOutScrollsOneLineTowardsIt() {
        val laid = (0..2).map { c -> cell(0, c) }
        assertEquals(-110f, lazyScrollFor(down = false, from = laid[1], laid = laid, viewport = 400f, line = 110f, canScroll = true)!!, 0.01f)
    }

    @Test fun nothingBeyondTheEnds() {
        val laid = (0..2).map { c -> cell(0, c) }
        assertNull(lazyScrollFor(down = false, from = laid[1], laid = laid, viewport = 400f, line = 110f, canScroll = false))
    }

    @Test fun aFullWidthHeaderCountsAsTheNextLine() {
        val header = LaidItem(-20f, 30f)
        val laid = listOf(header) + (0..2).map { c -> cell(0, c, top = 40f) }
        assertEquals(-20f, lazyScrollFor(down = false, from = laid[2], laid = laid, viewport = 400f, line = 110f, canScroll = true)!!, 0.01f)
    }

    @Test fun aFollowingListStepsOntoAPeekingLineWithoutScrolling() {
        val laid = (0..3).flatMap { l -> (0..2).map { c -> cell(l, c) } }
        assertNull(lazyScrollFor(down = true, from = laid[6], laid = laid, viewport = 400f, line = 110f, canScroll = true, follows = true))
        // A line not laid out at all is still scrolled to.
        val one = (0..2).map { c -> cell(0, c) }
        assertEquals(-110f, lazyScrollFor(down = false, from = one[1], laid = one, viewport = 400f, line = 110f, canScroll = true, follows = true)!!, 0.01f)
    }
}
