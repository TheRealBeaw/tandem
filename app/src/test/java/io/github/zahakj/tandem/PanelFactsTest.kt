package io.github.zahakj.tandem

import io.github.zahakj.tandem.data.PanelFacts
import io.github.zahakj.tandem.data.PlaySession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/** What the bottom screen's tool panels summarise (PanelFacts). */
class PanelFactsTest {
    private val zone: ZoneId = ZoneOffset.UTC
    private val today: LocalDate = LocalDate.of(2026, 12, 18)
    private fun at(date: LocalDate, hour: Int, minute: Int = 0) = date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
    private fun s(date: LocalDate, hour: Int, minutes: Long, key: String = "snes/a.sfc", minute: Int = 0) = PlaySession(key, at(date, hour, minute), minutes * 60)

    @Test
    fun usualDayAveragesOnlyDaysWithPlayAndLeavesTodayOut() {
        val list = listOf(
            s(today, 9, 500), // today: not counted
            s(today.minusDays(1), 9, 30), s(today.minusDays(1), 20, 30), // 60 min
            s(today.minusDays(3), 9, 120), // 120 min
            s(today.minusDays(20), 9, 999), // too long ago
        )
        assertEquals(90 * 60L, PanelFacts.usualDay(list, today, zone))
        assertNull(PanelFacts.usualDay(listOf(s(today, 9, 30)), today, zone))
        assertNull(PanelFacts.usualDay(emptyList(), today, zone))
    }

    @Test
    fun ringFillsTowardsAUsualDay() {
        assertEquals(0f, PanelFacts.ringShare(0, 3600), 0f)
        assertEquals(0.5f, PanelFacts.ringShare(1800, 3600), 0.0001f)
        assertEquals(1f, PanelFacts.ringShare(7200, 3600), 0f)
        // No usual day yet: any play fills it.
        assertEquals(1f, PanelFacts.ringShare(60, null), 0f)
        assertEquals(0f, PanelFacts.ringShare(0, null), 0f)
    }

    @Test
    fun weekChangeWeighsTheLastSevenDaysAgainstTheSevenBefore() {
        val list = listOf(s(today, 9, 60), s(today.minusDays(6), 9, 15), s(today.minusDays(7), 9, 30), s(today.minusDays(13), 9, 30), s(today.minusDays(14), 9, 999))
        assertEquals(25, PanelFacts.weekChange(list, today, zone))
        val less = listOf(s(today, 9, 15), s(today.minusDays(8), 9, 60))
        assertEquals(-75, PanelFacts.weekChange(less, today, zone))
        // Nothing the week before: no comparison.
        assertNull(PanelFacts.weekChange(listOf(s(today, 9, 15)), today, zone))
    }

    @Test
    fun topGameIsTheWeeksMostPlayedAllowedOne() {
        val list = listOf(
            s(today, 9, 30, "a"), s(today.minusDays(2), 9, 30, "a"),
            s(today.minusDays(1), 9, 50, "b"),
            s(today.minusDays(9), 9, 500, "c"), // last week
            s(today, 12, 90, "hidden"),
        )
        assertEquals("a" to 3600L, PanelFacts.topGame(list, today, zone) { it != "hidden" })
        assertEquals("hidden" to 5400L, PanelFacts.topGame(list, today, zone))
        assertNull(PanelFacts.topGame(listOf(s(today.minusDays(9), 9, 30)), today, zone))
    }

    @Test
    fun daySpansMergeAndClipAtMidnight() {
        val list = listOf(
            s(today, 6, 360), // 06:00-12:00
            s(today, 11, 120), // 11:00-13:00, overlaps
            s(today.minusDays(1), 23, 120), // 23:00 yesterday to 01:00 today
            s(today, 23, 120), // 23:00 to 01:00 tomorrow
            s(today.minusDays(2), 9, 60), // another day
        )
        val spans = PanelFacts.daySpans(list, today, zone)
        assertEquals(3, spans.size)
        assertEquals(0f, spans[0].start, 0.0001f)
        assertEquals(1f / 24f, spans[0].endInclusive, 0.0001f)
        assertEquals(6f / 24f, spans[1].start, 0.0001f)
        assertEquals(13f / 24f, spans[1].endInclusive, 0.0001f)
        assertEquals(23f / 24f, spans[2].start, 0.0001f)
        assertEquals(1f, spans[2].endInclusive, 0.0001f)
    }

    @Test
    fun aShortSessionStillShowsAsAMark() {
        val spans = PanelFacts.daySpans(listOf(s(today, 12, 1)), today, zone, minSpan = 0.01f)
        assertEquals(1, spans.size)
        assertEquals(0.01f, spans[0].endInclusive - spans[0].start, 0.0001f)
        assertTrue(spans[0].start < 0.5f && spans[0].endInclusive > 0.5f)
        assertTrue(PanelFacts.daySpans(emptyList(), today, zone).isEmpty())
    }

    @Test
    fun shareAndProgress() {
        assertEquals(0.25f, PanelFacts.share(3, 12), 0.0001f)
        assertEquals(1f, PanelFacts.share(14, 12), 0f)
        assertEquals(0f, PanelFacts.share(3, 0), 0f)
        assertEquals(2 to 3, PanelFacts.progress(listOf(true, false, true)))
        assertEquals(0 to 0, PanelFacts.progress(emptyList()))
    }
}
