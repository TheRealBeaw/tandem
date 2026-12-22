package io.github.zahakj.tandem.data

/**
 * The Gallery's timeline (GalleryApp.kt), as plain functions (GalleryTimelineTest): which pictures an album holds,
 * the order they show in (newest day first; in a day, one group per game, the game shot most recently first), the
 * groups' bounds, and where the D-pad, the shoulders and the date scrubber go from a picture. The same moves serve the
 * wall of albums, laid out in groups of its own.
 */
object GalleryTimeline {
    /** One picture or clip: [day] is its local day (epoch day), [game] its game's key and [system] its system's id when known. */
    data class Item(val path: String, val time: Long, val day: Long, val game: String?, val system: String?, val video: Boolean)

    /** A run of [size] items from [start] that share a day and a game. */
    data class Section(val start: Int, val size: Int, val day: Long, val game: String?) {
        val end: Int get() = start + size
        operator fun contains(i: Int): Boolean = i in start until end
    }

    /** An arranged album: its items in order, and the groups they fall in. */
    class Arranged(val items: List<Item>, val sections: List<Section>)

    // --- Albums --------------------------------------------------------------------------------------------------

    const val ALL = "all"
    const val SHOTS = "shots"
    const val CLIPS = "clips"
    const val FAVS = "favs"
    const val ON_THIS_DAY = "today"
    /** This week: today and the six days before. */
    const val RECENT = "recent"
    const val RECENT_DAYS = 7
    private const val GAME = "g:"
    private const val SYSTEM = "s:"

    fun gameAlbum(key: String) = GAME + key
    fun systemAlbum(id: String) = SYSTEM + id
    fun gameOf(album: String): String? = album.takeIf { it.startsWith(GAME) }?.removePrefix(GAME)
    fun systemOf(album: String): String? = album.takeIf { it.startsWith(SYSTEM) }?.removePrefix(SYSTEM)

    /**
     * What [album] holds of [items]. [favs] are the favourites' paths; [month] and [dayOfMonth] are today's, [year]
     * this year, and [date] gives an item's (year, month, day of month), for On this day: the same date in an earlier year.
     * [today] is today's epoch day, for This week.
     */
    fun filter(
        items: List<Item>, album: String, favs: Set<String>,
        year: Int = 0, month: Int = 0, dayOfMonth: Int = 0, today: Long = 0, date: (Item) -> Triple<Int, Int, Int> = { Triple(0, 0, 0) },
    ): List<Item> = when {
        album == RECENT -> items.filter { it.day > today - RECENT_DAYS && it.day <= today }
        album == ALL -> items
        album == SHOTS -> items.filter { !it.video }
        album == CLIPS -> items.filter { it.video }
        album == FAVS -> items.filter { it.path in favs }
        album == ON_THIS_DAY -> items.filter { val (y, m, d) = date(it); y < year && m == month && d == dayOfMonth }
        gameOf(album) != null -> gameOf(album).let { k -> items.filter { it.game == k } }
        systemOf(album) != null -> systemOf(album).let { s -> items.filter { it.system == s } }
        else -> items
    }

    /** An album with its count and its cover (the newest item), for the wall of albums. */
    data class Album(val id: String, val count: Int, val cover: Item?, val newest: Long)

    /** The games' albums (newest first) and the systems' (most pictures first), from [items]. */
    fun gameAlbums(items: List<Item>): List<Album> = byKey(items) { it.game }.map { (k, v) -> Album(gameAlbum(k), v.size, v.maxByOrNull { it.time }, v.maxOf { it.time }) }
        .sortedByDescending { it.newest }

    fun systemAlbums(items: List<Item>): List<Album> = byKey(items) { it.system }.map { (k, v) -> Album(systemAlbum(k), v.size, v.maxByOrNull { it.time }, v.maxOf { it.time }) }
        .sortedWith(compareByDescending<Album> { it.count }.thenByDescending { it.newest })

    private fun byKey(items: List<Item>, key: (Item) -> String?): Map<String, List<Item>> {
        val out = LinkedHashMap<String, MutableList<Item>>()
        for (i in items) key(i)?.let { out.getOrPut(it) { ArrayList() } += i }
        return out
    }

    // --- Order and groups ----------------------------------------------------------------------------------------

    /**
     * [items] in the timeline's order: newest day first; in a day one group per game (pictures of no known game
     * make a group of their own), the group with the newest picture first; in a group newest first. Ties keep a
     * stable order by path, so the grid never shuffles between scans.
     */
    fun arrange(items: List<Item>): Arranged {
        val byDay = items.groupBy { it.day }.toSortedMap(compareByDescending { it })
        val out = ArrayList<Item>(items.size)
        val sections = ArrayList<Section>()
        for ((day, inDay) in byDay) {
            val groups = inDay.groupBy { it.game }.values.map { g -> g.sortedWith(newestFirst) }
                .sortedWith(compareByDescending<List<Item>> { it.first().time }.thenBy { it.first().game.orEmpty() })
            for (g in groups) {
                sections += Section(out.size, g.size, day, g.first().game)
                out += g
            }
        }
        return Arranged(out, sections)
    }

    private val newestFirst = compareByDescending<Item> { it.time }.thenBy { it.path }

    /** The group [index] falls in (its place in [sections]), or -1. */
    fun sectionAt(sections: List<Section>, index: Int): Int {
        var lo = 0
        var hi = sections.size - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val s = sections[mid]
            when {
                index < s.start -> hi = mid - 1
                index >= s.end -> lo = mid + 1
                else -> return mid
            }
        }
        return -1
    }

    /**
     * How many of [cols] columns a group's index card takes at the head of its first row: one beside a full row of
     * pictures, wider (three at most) when the group is shorter than the row, so no row stands half empty and no
     * picture is ever stretched to fill one.
     */
    fun lead(size: Int, cols: Int): Int = if (cols < 2 || size <= 0) 0 else (cols - size).coerceIn(1, minOf(3, cols - 1))

    // --- Moving --------------------------------------------------------------------------------------------------

    /**
     * Where the D-pad goes from [index] in a grid of [cols] columns whose groups each start on a new row. [dx] steps
     * along the order (1 next, -1 previous, across groups); [dy] a row down (1) or up (-1), keeping the column, into
     * the next or previous group too, onto its last item when that row is shorter. At either end it stays.
     * [lead] is how many cells stand before a group's first item in its first row (its index card, by the group's
     * size): a column under or over the card lands on the item beside it.
     */
    fun move(sections: List<Section>, index: Int, cols: Int, dx: Int, dy: Int, lead: (Int) -> Int = { 0 }): Int {
        val total = sections.lastOrNull()?.end ?: 0
        if (total == 0) return -1
        val i = index.coerceIn(0, total - 1)
        if (dx != 0) return (i + dx).coerceIn(0, total - 1)
        if (dy == 0 || cols <= 0) return i
        val si = sectionAt(sections, i)
        val s = sections[si]
        val l = lead(s.size).coerceIn(0, cols - 1)
        val p = i - s.start + l
        val col = p % cols
        val row = p / cols
        val lastPos = s.size - 1 + l
        return if (dy > 0) {
            when {
                row < lastPos / cols -> s.start + minOf((row + 1) * cols + col, lastPos) - l
                si + 1 < sections.size -> sections[si + 1].let { n ->
                    val ln = lead(n.size).coerceIn(0, cols - 1)
                    n.start + col.coerceIn(ln, maxOf(ln, minOf(n.size - 1 + ln, cols - 1))) - ln
                }
                else -> i
            }
        } else {
            when {
                row > 0 -> s.start + maxOf((row - 1) * cols + col, l) - l
                si > 0 -> sections[si - 1].let { pv ->
                    val lp = lead(pv.size).coerceIn(0, cols - 1)
                    val last = pv.size - 1 + lp
                    pv.start + maxOf(minOf((last / cols) * cols + col, last), lp) - lp
                }
                else -> i
            }
        }
    }

    /**
     * L1 / R1: the first item of the next group ([dir] 1), or of this group when [index] is past its first, else
     * of the previous one ([dir] -1). Stays at the ends.
     */
    fun jumpGroup(sections: List<Section>, index: Int, dir: Int): Int {
        val si = sectionAt(sections, index)
        if (si < 0) return index
        return if (dir > 0) sections.getOrNull(si + 1)?.start ?: index
        else if (index > sections[si].start) sections[si].start
        else sections.getOrNull(si - 1)?.start ?: index
    }

    /** L2 / R2: the same as [jumpGroup], by day: the first item of the next day, or of this day, else the day before. */
    fun jumpDay(sections: List<Section>, index: Int, dir: Int): Int {
        val si = sectionAt(sections, index)
        if (si < 0) return index
        val day = sections[si].day
        val firstOfDay = sections.subList(0, si + 1).indexOfLast { it.day != day } + 1
        return if (dir > 0) sections.subList(si, sections.size).firstOrNull { it.day != day }?.start ?: index
        else if (index > sections[firstOfDay].start) sections[firstOfDay].start
        else {
            if (firstOfDay == 0) return index
            val prevDay = sections[firstOfDay - 1].day
            sections[sections.subList(0, firstOfDay).indexOfFirst { it.day == prevDay }].start
        }
    }

    /** The item at [fraction] (0 top, 1 bottom) of the timeline, for the date scrubber. */
    fun atFraction(total: Int, fraction: Float): Int = if (total <= 0) -1 else (fraction.coerceIn(0f, 1f) * (total - 1) + 0.5f).toInt()

    /** Where [index] sits along the timeline, 0 to 1, for the scrubber's thumb. */
    fun fractionOf(total: Int, index: Int): Float = if (total <= 1) 0f else index.coerceIn(0, total - 1).toFloat() / (total - 1)

    /**
     * The grid's own index of item [index]: each group's header takes a cell of the lazy grid before its items, and
     * [lead] cells come before the first group (an On this day card, say).
     */
    fun gridIndex(sections: List<Section>, index: Int, lead: Int = 0): Int {
        val si = sectionAt(sections, index)
        return if (si < 0) lead else lead + index + si + 1
    }
}
