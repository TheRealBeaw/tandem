package io.github.zahakj.tandem.data

import io.github.zahakj.tandem.data.GalleryTimeline.Item
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Gallery's timeline: order, groups, albums and where the buttons go. */
class GalleryTimelineTest {
    private fun item(path: String, time: Long, day: Long, game: String? = null, system: String? = null, video: Boolean = false) =
        Item(path, time, day, game, system, video)

    // Day 10: celeste at 100 and 300, mario at 200. Day 9: celeste at 50. Day 8: an unknown picture.
    private val items = listOf(
        item("c1", 100, 10, "celeste", "pc"),
        item("m1", 200, 10, "mario", "snes", video = true),
        item("c2", 300, 10, "celeste", "pc"),
        item("c0", 50, 9, "celeste", "pc"),
        item("x", 10, 8),
    )

    @Test fun arrangeGroupsByDayThenGameNewestFirst() {
        val a = GalleryTimeline.arrange(items)
        assertEquals(listOf("c2", "c1", "m1", "c0", "x"), a.items.map { it.path })
        assertEquals(
            listOf(
                GalleryTimeline.Section(0, 2, 10, "celeste"),
                GalleryTimeline.Section(2, 1, 10, "mario"),
                GalleryTimeline.Section(3, 1, 9, "celeste"),
                GalleryTimeline.Section(4, 1, 8, null),
            ),
            a.sections,
        )
    }

    @Test fun arrangeIsStableForEqualTimes() {
        val same = listOf(item("b", 5, 1, "g"), item("a", 5, 1, "g"))
        assertEquals(listOf("a", "b"), GalleryTimeline.arrange(same).items.map { it.path })
        assertEquals(listOf("a", "b"), GalleryTimeline.arrange(same.reversed()).items.map { it.path })
    }

    @Test fun filters() {
        fun paths(album: String, favs: Set<String> = emptySet()) = GalleryTimeline.filter(items, album, favs).map { it.path }
        assertEquals(5, paths(GalleryTimeline.ALL).size)
        assertEquals(listOf("m1"), paths(GalleryTimeline.CLIPS))
        assertEquals(4, paths(GalleryTimeline.SHOTS).size)
        assertEquals(listOf("c1", "x"), paths(GalleryTimeline.FAVS, setOf("x", "c1", "gone")))
        assertEquals(listOf("c1", "c2", "c0"), paths(GalleryTimeline.gameAlbum("celeste")))
        assertEquals(listOf("m1"), paths(GalleryTimeline.systemAlbum("snes")))
    }

    @Test fun onThisDayIsTheSameDateInEarlierYears() {
        val dates = mapOf("c1" to Triple(2026, 12, 20), "m1" to Triple(2025, 12, 20), "c2" to Triple(2024, 12, 21), "c0" to Triple(2023, 12, 20), "x" to Triple(2025, 11, 20))
        val got = GalleryTimeline.filter(items, GalleryTimeline.ON_THIS_DAY, emptySet(), 2026, 12, 20) { dates.getValue(it.path) }
        assertEquals(listOf("m1", "c0"), got.map { it.path })
    }

    @Test fun albumsByGameNewestFirstAndBySystemBiggestFirst() {
        val games = GalleryTimeline.gameAlbums(items)
        assertEquals(listOf("g:celeste", "g:mario"), games.map { it.id })
        assertEquals(3, games[0].count)
        assertEquals("c2", games[0].cover?.path)
        assertEquals(listOf("s:pc", "s:snes"), GalleryTimeline.systemAlbums(items).map { it.id })
        assertEquals("celeste", GalleryTimeline.gameOf("g:celeste"))
        assertEquals(null, GalleryTimeline.gameOf("s:pc"))
    }

    // Groups of 6, 2 and 5 items in a grid of 4 columns:
    //   0  1  2  3      (group A)
    //   4  5
    //   6  7            (group B)
    //   8  9 10 11      (group C)
    //  12
    private val sections = listOf(
        GalleryTimeline.Section(0, 6, 3, "a"),
        GalleryTimeline.Section(6, 2, 2, "b"),
        GalleryTimeline.Section(8, 5, 2, "c"),
    )

    @Test fun leftAndRightStepAlongTheOrderAcrossGroups() {
        assertEquals(6, GalleryTimeline.move(sections, 5, 4, 1, 0))
        assertEquals(5, GalleryTimeline.move(sections, 6, 4, -1, 0))
        assertEquals(0, GalleryTimeline.move(sections, 0, 4, -1, 0))
        assertEquals(12, GalleryTimeline.move(sections, 12, 4, 1, 0))
    }

    @Test fun downKeepsTheColumnAndLandsOnAShorterRowsLast() {
        assertEquals(5, GalleryTimeline.move(sections, 1, 4, 0, 1))
        // Column 3 has nothing in the row below: its last item.
        assertEquals(5, GalleryTimeline.move(sections, 3, 4, 0, 1))
        // From the group's last row into the next group, same column or its last.
        assertEquals(7, GalleryTimeline.move(sections, 5, 4, 0, 1))
        assertEquals(6, GalleryTimeline.move(sections, 4, 4, 0, 1))
        assertEquals(9, GalleryTimeline.move(sections, 7, 4, 0, 1))
        assertEquals(12, GalleryTimeline.move(sections, 11, 4, 0, 1))
        // The very last row stays.
        assertEquals(12, GalleryTimeline.move(sections, 12, 4, 0, 1))
    }

    @Test fun upKeepsTheColumnIntoThePreviousGroupsLastRow() {
        assertEquals(1, GalleryTimeline.move(sections, 5, 4, 0, -1))
        assertEquals(5, GalleryTimeline.move(sections, 7, 4, 0, -1))
        assertEquals(7, GalleryTimeline.move(sections, 11, 4, 0, -1))
        assertEquals(8, GalleryTimeline.move(sections, 12, 4, 0, -1))
        assertEquals(2, GalleryTimeline.move(sections, 2, 4, 0, -1))
    }

    @Test fun shouldersJumpGroups() {
        assertEquals(6, GalleryTimeline.jumpGroup(sections, 2, 1))
        assertEquals(8, GalleryTimeline.jumpGroup(sections, 6, 1))
        assertEquals(12, GalleryTimeline.jumpGroup(sections, 12, 1))
        // Back: first to this group's start, then the one before.
        assertEquals(8, GalleryTimeline.jumpGroup(sections, 10, -1))
        assertEquals(6, GalleryTimeline.jumpGroup(sections, 8, -1))
        assertEquals(0, GalleryTimeline.jumpGroup(sections, 0, -1))
    }

    @Test fun triggersJumpDays() {
        // Groups B and C share day 2.
        assertEquals(6, GalleryTimeline.jumpDay(sections, 3, 1))
        assertEquals(10, GalleryTimeline.jumpDay(sections, 10, 1))
        assertEquals(6, GalleryTimeline.jumpDay(sections, 10, -1))
        assertEquals(0, GalleryTimeline.jumpDay(sections, 6, -1))
        assertEquals(0, GalleryTimeline.jumpDay(sections, 0, -1))
    }

    @Test fun sectionsAndGridIndex() {
        assertEquals(0, GalleryTimeline.sectionAt(sections, 5))
        assertEquals(1, GalleryTimeline.sectionAt(sections, 6))
        assertEquals(2, GalleryTimeline.sectionAt(sections, 12))
        assertEquals(-1, GalleryTimeline.sectionAt(sections, 13))
        // A header before each group: item 0 is cell 1, item 6 cell 8, item 8 cell 11.
        assertEquals(1, GalleryTimeline.gridIndex(sections, 0))
        assertEquals(8, GalleryTimeline.gridIndex(sections, 6))
        assertEquals(12, GalleryTimeline.gridIndex(sections, 8, lead = 1))
    }

    @Test fun scrubber() {
        assertEquals(0, GalleryTimeline.atFraction(13, 0f))
        assertEquals(12, GalleryTimeline.atFraction(13, 1f))
        assertEquals(6, GalleryTimeline.atFraction(13, 0.5f))
        assertEquals(-1, GalleryTimeline.atFraction(0, 0.5f))
        assertEquals(0.5f, GalleryTimeline.fractionOf(13, 6), 0.0001f)
        assertEquals(0f, GalleryTimeline.fractionOf(1, 0), 0f)
    }

    @Test fun indexCardFillsAShortGroupsRow() {
        assertEquals(listOf(3, 2, 1, 1, 1), listOf(1, 2, 3, 4, 9).map { GalleryTimeline.lead(it, 4) })
        assertEquals(listOf(3, 3, 2, 1), listOf(1, 3, 5, 6).map { GalleryTimeline.lead(it, 7) })
        assertEquals(0, GalleryTimeline.lead(0, 4))
    }

    // The same groups (6, 2, 5) with their index cards [#] in 4 columns:
    //  [#]  0  1  2     (group A)
    //   3   4  5
    //  [# #]   6  7     (group B)
    //  [#]  8  9 10     (group C)
    //  11  12
    @Test fun rowsKeepTheirColumnPastIndexCards() {
        val lead = { size: Int -> GalleryTimeline.lead(size, 4) }
        fun down(i: Int) = GalleryTimeline.move(sections, i, 4, 0, 1, lead)
        fun up(i: Int) = GalleryTimeline.move(sections, i, 4, 0, -1, lead)
        assertEquals(listOf(4, 5, 5), listOf(0, 1, 2).map(::down))
        // Under a card: the item beside it.
        assertEquals(listOf(6, 6, 6), listOf(3, 4, 5).map(::down))
        assertEquals(listOf(9, 10), listOf(6, 7).map(::down))
        assertEquals(listOf(12, 12, 12), listOf(8, 9, 10).map(::down))
        assertEquals(12, down(12))
        // Up from under a card: the first item of the row above.
        assertEquals(listOf(0, 0, 1), listOf(3, 4, 5).map(::up))
        assertEquals(listOf(5, 5), listOf(6, 7).map(::up))
        assertEquals(listOf(6, 6, 7), listOf(8, 9, 10).map(::up))
        assertEquals(listOf(8, 8), listOf(11, 12).map(::up))
        assertEquals(0, up(0))
    }

    @Test fun thisWeekIsTodayAndTheSixDaysBefore() {
        val more = items + item("old", 1, 3) + item("ahead", 1, 11)
        assertEquals(listOf("c1", "m1", "c2", "c0", "x"), GalleryTimeline.filter(more, GalleryTimeline.RECENT, emptySet(), today = 10).map { it.path })
        assertEquals(listOf("c0", "x", "old"), GalleryTimeline.filter(more, GalleryTimeline.RECENT, emptySet(), today = 9).map { it.path })
    }

    @Test fun emptyTimeline() {
        assertEquals(-1, GalleryTimeline.move(emptyList(), 0, 4, 1, 0))
        assertEquals(0, GalleryTimeline.arrange(emptyList()).items.size)
    }
}
