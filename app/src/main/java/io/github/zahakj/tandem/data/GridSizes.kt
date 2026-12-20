package io.github.zahakj.tandem.data

/*
 * Sizes on the icon grid for tiles, not only widgets: a console, a collection, a folder or a game can cover 1×1, 2×1,
 * 1×2 or 2×2 cells and then wears its wide art (the console's hero and logo) instead of the square icon, so the grid
 * becomes a free board of consoles and widgets. The cells are kept like a widget's (IconGridConfig.spans, GridSlots
 * extents). This file is the plain part, unit-tested (GridSizesTest): which keys take sizes, the next size that fits,
 * and moving the old widget row's widgets into cells.
 */
object GridSizes {
    /** Tile keys that come in sizes: systems, collections, genres, home folders and games. Apps and the rest stay one cell. */
    fun sizable(key: String): Boolean =
        key.startsWith("s:") || key.startsWith("col:") || key.startsWith("folder:") || key.startsWith("game:") || key.startsWith("genre:") || key == "genres"

    /** The sizes a sizable tile can take, smallest first. */
    val TILE = GridSpan.ALL

    /**
     * The next size of [kinds] after [now] that [fits], going round; null when no other size fits. [fits] gives the
     * slots with that size, or null.
     */
    fun next(kinds: List<GridSpan>, now: GridSpan, fits: (GridSpan) -> List<String>?): Pair<GridSpan, List<String>>? {
        val start = kinds.indexOf(now)
        for (n in 1..kinds.size) {
            val s = kinds[(start + n).mod(kinds.size)]
            if (s == now) continue
            fits(s)?.let { return s to it }
        }
        return null
    }

    /**
     * [key] at size [to] in [slots] (columns by rows on screen; [vertical] for an up-and-down grid), its first cell
     * staying put, or null when it can't grow there (it would run past the last lane or into another big item).
     */
    fun resize(slots: List<String>, lanes: Int, spans: Map<String, GridSpan>, key: String, to: GridSpan, vertical: Boolean, page: Int = 0): List<String>? {
        val ext = spans.mapValues { GridSlots.extent(it.value, vertical) }
        return GridSlots.resize(slots, lanes, ext, key, GridSlots.extent(to, vertical), page)
    }

    /** What [placeAll] did: the new slots, and the size each key got. */
    data class Placed(val slots: List<String>, val spans: Map<String, GridSpan>)

    /**
     * Puts [items] (key to its size) on the grid one after another, each in the first free slot from [from] where it
     * fits whole. Nothing already placed moves. A size taller than the grid is kept: the grid draws it as tall as it is
     * (as it does any widget). For the old widget row: its widgets become widgets in cells after the tiles.
     */
    fun placeAll(slots: List<String>, lanes: Int, spans: Map<String, GridSpan>, items: List<Pair<String, GridSpan>>, vertical: Boolean, from: Int = 0, page: Int = 0): Placed {
        var out = slots
        val sizes = spans.toMutableMap()
        for ((key, want) in items) {
            val ext = sizes.mapValues { GridSlots.extent(it.value, vertical) }
            val at = GridSlots.firstFit(out, lanes, ext, from, GridSlots.extent(want, vertical), page = page)
            out = GridSlots.putAt(out, key, at)
            if (want == GridSpan.ONE) sizes -= key else sizes[key] = want
        }
        return Placed(GridSlots.trim(out), sizes)
    }
}
