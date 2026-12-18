package io.github.zahakj.tandem.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/*
 * What the bottom screen's tool panels (ui/ToolPanels.kt) draw, worked out from the data alone: plain Kotlin, so
 * PanelFactsTest checks it on the JVM. Like BarFacts, every number is one Tandem really keeps; with nothing true to
 * say a function says null or nothing.
 */
object PanelFacts {
    private fun dateOf(ms: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()

    /**
     * A usual day's play: the average of the days with play among the [days] before [today] (today itself left out,
     * as it isn't over). Null when none of them had any.
     */
    fun usualDay(sessions: List<PlaySession>, today: LocalDate, zone: ZoneId, days: Int = 14): Long? {
        val perDay = HashMap<LocalDate, Long>()
        for (s in sessions) {
            val d = dateOf(s.s, zone)
            val ago = ChronoUnit.DAYS.between(d, today)
            if (ago in 1..days) perDay[d] = (perDay[d] ?: 0L) + s.d
        }
        val played = perDay.values.filter { it > 0 }
        return if (played.isEmpty()) null else played.sum() / played.size
    }

    /** How full today's ring is: today against a usual day, 0..1 (a day with no usual one yet is full once played). */
    fun ringShare(today: Long, usual: Long?): Float = when {
        today <= 0 -> 0f
        usual == null || usual <= 0 -> 1f
        else -> (today.toFloat() / usual).coerceIn(0f, 1f)
    }

    /**
     * This week (the 7 days ending [today]) against the 7 before, in whole percent: +25 is a quarter more. Null when
     * the week before had no play (nothing to weigh it against).
     */
    fun weekChange(sessions: List<PlaySession>, today: LocalDate, zone: ZoneId): Int? {
        var now = 0L
        var before = 0L
        for (s in sessions) {
            val ago = ChronoUnit.DAYS.between(dateOf(s.s, zone), today)
            when (ago) {
                in 0..6 -> now += s.d
                in 7..13 -> before += s.d
            }
        }
        if (before <= 0) return null
        return Math.round((now - before) * 100.0 / before).toInt()
    }

    /** The game played most in the 7 days ending [today] and its seconds, among [allowed] keys; null with none. */
    fun topGame(sessions: List<PlaySession>, today: LocalDate, zone: ZoneId, allowed: (String) -> Boolean = { true }): Pair<String, Long>? {
        val per = LinkedHashMap<String, Long>()
        for (s in sessions) {
            if (ChronoUnit.DAYS.between(dateOf(s.s, zone), today) !in 0..6 || !allowed(s.k)) continue
            per[s.k] = (per[s.k] ?: 0L) + s.d
        }
        return per.entries.filter { it.value > 0 }.maxByOrNull { it.value }?.toPair()
    }

    /**
     * When on [day] there was play, as spans of the day from 0 (midnight) to 1 (the next midnight), in order, with
     * spans that touch or overlap merged. A session running past midnight is cut at the day's edge; one too short to
     * see is widened to [minSpan] so it still shows as a mark.
     */
    fun daySpans(sessions: List<PlaySession>, day: LocalDate, zone: ZoneId, minSpan: Float = 0.006f): List<ClosedFloatingPointRange<Float>> {
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val len = (end - start).toFloat()
        val raw = sessions.mapNotNull { s ->
            val a = maxOf(s.s, start)
            val b = minOf(s.end, end)
            if (b < a || s.s >= end || s.end <= start) return@mapNotNull null
            var from = (a - start) / len
            var to = (b - start) / len
            if (to - from < minSpan) {
                val mid = (from + to) / 2f
                from = (mid - minSpan / 2f).coerceAtLeast(0f)
                to = (from + minSpan).coerceAtMost(1f)
            }
            from to to
        }.sortedBy { it.first }
        val out = ArrayList<ClosedFloatingPointRange<Float>>()
        for ((a, b) in raw) {
            val last = out.lastOrNull()
            if (last != null && a <= last.endInclusive) out[out.size - 1] = last.start..maxOf(last.endInclusive, b)
            else out += a..b
        }
        return out
    }

    /** Earned of all as 0..1 for a ring, never past full (an old record can hold a trophy since retired). */
    fun share(done: Int, total: Int): Float = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)

    /** How many of a list are done, from each entry's state: (done, all). */
    fun progress(done: List<Boolean>): Pair<Int, Int> = done.count { it } to done.size
}
