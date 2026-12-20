package io.github.zahakj.tandem.data

import kotlin.math.pow
import kotlin.math.roundToInt

/*
 * The one rule for a game's cover, on every system and in every view (grid tiles of each shape, the icon grid, list
 * rows, the carousel, Spotlight, Shelves, the Shelf's open case, the Y card, cartridge labels). Described in docs/ARCHITECTURE.md, "Covers".
 *
 * A cover always fills its block edge to edge with real art; Tandem never draws a case, band, logo or title round it.
 * Of every picture the game has, the one that fills the block best is shown, cropped to it:
 *   - Its kind: a real box scan first, then box art (the box picked in its details, store icons, 600 × 900 grids),
 *     then key art (hero, fan art, title screens, screenshots), which only wins where nothing box-like fits (a wide
 *     card) and never in a tall or square block while the game has a box. A box the player picked themselves (not one of the icons Cocoon or a scrape filed) leads its kind.
 *   - How much of it the crop keeps: a picture whose shape is far off the block's (a 3 : 1 banner in a portrait card)
 *     is not cropped into it at all.
 *   - How sharp it stays: enlarged past [SOFT] it counts for much less, so a 256 px icon never wins over a 1024 px one.
 * Boxes are cropped from the top (the printed band and the title live there), key art round its busiest part. When
 * even the best would be enlarged past [MAX_FILL] (only a tiny picture exists), it is shown whole, enlarged no further
 * than [SOFT], over a blur of itself that fills the block.
 */

/** What a picture is, from where it was found, which says how it fits a cover and how it is cropped. */
enum class CoverSource(val weight: Float, val minKeep: Float) {
    /** A scan of the real box's front (box2dfront, boxart). */
    Scan(1.05f, 0.55f),
    /** Box art: the box picked in the details, the scrape's box ("icon"), "covers". */
    Box(1f, 0.55f),
    /** Box art the player picked themselves, from anywhere but the folders scrapes file icons in. */
    Picked(1.2f, 0.55f),
    /** Key art, title screens and screenshots: wide pictures, used where no box-like picture fits. */
    Key(0.75f, 0.45f);

    /** True for the kinds that are a box, cropped from the top. */
    val boxLike: Boolean get() = this != Key

    companion object {
        /** The source of a picture found in the art folder [folder] (its name), or null for one that is never a cover. */
        fun ofFolder(folder: String): CoverSource? = when (folder.lowercase()) {
            "box2dfront", "boxart", "boxfront" -> Scan
            "icon", "icons", "covers", "box", "grid", "grids" -> Box
            "hero", "fanart", "screenshot_title", "titlescreens", "screenshot_gameplay", "screenshots" -> Key
            else -> null
        }
    }
}

/** One picture a cover could show: where it came from and its size in px. */
class CoverCandidate(val source: CoverSource, val width: Int, val height: Int)

object CoverRule {
    /** Enlarged more than this, a picture looks soft. */
    const val SOFT = 1.5f
    /** Past this, the best picture is shown whole over a blur of itself rather than blown up to fill the block. */
    const val MAX_FILL = 2f
    /** A crop keeping at least this much of a picture costs nothing. */
    private const val FREE_KEEP = 0.9f

    /** How the cover is drawn: [index] of the picture; [whole] shown whole over its blur; [bias] where its crop sits. */
    class Fit(val index: Int, val whole: Boolean, val biasX: Float, val biasY: Float, val detect: Boolean)

    /** How much of an [sw] x [sh] picture a crop to a [w] x [h] block keeps (1: all of it). */
    fun keep(sw: Int, sh: Int, w: Int, h: Int): Float {
        if (sw <= 0 || sh <= 0 || w <= 0 || h <= 0) return 0f
        val a = sw.toFloat() / sh
        val f = w.toFloat() / h
        return minOf(a, f) / maxOf(a, f)
    }

    /** How far an [sw] x [sh] picture is enlarged to fill a [w] x [h] block (under 1: shrunk). */
    fun zoom(sw: Int, sh: Int, w: Int, h: Int): Float =
        if (sw <= 0 || sh <= 0) Float.MAX_VALUE else maxOf(w.toFloat() / sw, h.toFloat() / sh)

    /** How well [c] fills a [w] x [h] px block, 0 when it can't sensibly (cropped past its kind's limit). */
    fun score(c: CoverCandidate, w: Int, h: Int): Float {
        val k = keep(c.width, c.height, w, h)
        if (k <= 0f || k < c.source.minKeep) return 0f
        val z = zoom(c.width, c.height, w, h)
        // Enlarged up to SOFT barely counts (a bigger copy still wins a tie); past it, much more.
        val sharp = minOf(1f, 1f / z).pow(0.2f) * (if (z <= SOFT) 1f else (SOFT / z).pow(2))
        return c.source.weight * minOf(1f, k / FREE_KEEP) * sharp
    }

    /**
     * The cover for a [w] x [h] px block from [cands], or null when there is no picture. A near tie goes to the bigger
     * picture, an exact one to the first, so the order candidates come in (the details' own first) decides. [maxFill]:
     * how far the best picture may be enlarged before it is shown whole instead; a view of equal boxes in a row (the
     * carousel) passes no limit, so a small icon fills its box like the rest instead of standing smaller in its blur.
     */
    fun choose(cands: List<CoverCandidate>, w: Int, h: Int, maxFill: Float = MAX_FILL): Fit? {
        if (cands.isEmpty() || w <= 0 || h <= 0) return null
        val boxOnly = keyArtBeatenByABox(cands, w, h)
        var at = -1
        var top = 0f
        cands.forEachIndexed { i, c ->
            if (boxOnly && !c.source.boxLike) return@forEachIndexed
            val s = score(c, w, h)
            if (s <= 0f) return@forEachIndexed
            // Near-equal (within 2 %): the bigger copy, so a 256 px icon never stands in for the 1024 px one beside it.
            val bigger = at >= 0 && c.width.toLong() * c.height > cands[at].width.toLong() * cands[at].height
            if (s > top * 1.02f || (bigger && s >= top * 0.98f)) { top = maxOf(top, s); at = i }
        }
        if (at >= 0 && zoom(cands[at].width, cands[at].height, w, h) <= maxFill) return fitted(cands, at, w, h, false)
        // Nothing fills it sharply enough: the picture that shows biggest when shown whole (its kind counting a little).
        var best = -1
        var most = 0f
        cands.forEachIndexed { i, c ->
            if (boxOnly && !c.source.boxLike) return@forEachIndexed
            val (cw, ch) = containSize(c.width, c.height, w, h)
            val s = (cw.toFloat() * ch) / (w.toFloat() * h) * c.source.weight.pow(0.5f)
            if (s > most) { most = s; best = i }
        }
        return if (best < 0) null else fitted(cands, best, w, h, true)
    }

    /*
     * A tall or square block never shows a screenshot or title screen while the game has a box: a landscape box (SNES,
     * NES, N64) cropped to a tall card falls under its kind's limit, and the 4:3 print would take the cover. The box
     * is shown whole over its blur instead. Wide blocks keep taking key art, which is what they are for.
     */
    private fun keyArtBeatenByABox(cands: List<CoverCandidate>, w: Int, h: Int): Boolean =
        w <= h && cands.any { it.source.boxLike }

    /**
     * Where a box picture [sw] x [sh] cropped to a [w] x [h] block sits up and down: cropped in height it keeps its top,
     * where the band and the title are (a squarish one, an icon, its upper middle); across, its middle. Only the shapes
     * count, so a picture drawn at any scale gives the same answer (GameCover's first frame, before the sizes are read):
     * [slack] (a share) loosens each edge, so the pixel a scaled picture is rounded to never tips it over one.
     */
    fun boxBiasY(sw: Int, sh: Int, w: Int, h: Int, slack: Float = 0f): Float {
        if (sw <= 0 || sh <= 0 || w <= 0 || h <= 0) return 0f
        val a = sw.toFloat() / sh
        return if (a >= w.toFloat() / h * (1f - slack)) 0f else if (a >= 0.9f * (1f - slack)) -0.4f else -1f
    }

    private fun fitted(cands: List<CoverCandidate>, i: Int, w: Int, h: Int, whole: Boolean): Fit {
        val c = cands[i]
        return when {
            whole -> Fit(i, true, 0f, 0f, false)
            c.source.boxLike -> Fit(i, false, 0f, boxBiasY(c.width, c.height, w, h), false)
            // Key art is cropped round its busiest part (found in the picture itself).
            else -> Fit(i, false, 0f, 0f, true)
        }
    }

    /**
     * The picture a card keeping its cover's proportions takes its shape from, as an index into [cands]: the best
     * box-like one (a heavier kind beats a lighter, then a bigger copy beats a smaller), or the best of the rest when
     * the game has no box. Null when there is none.
     */
    fun shapeIndex(cands: List<CoverCandidate>): Int? {
        val boxes = cands.indices.filter { cands[it].source.boxLike }.ifEmpty { cands.indices.toList() }
        return boxes.maxWithOrNull(compareBy<Int>({ cands[it].source.weight }, { cands[it].width.toLong() * cands[it].height }))
    }

    /** The size, in px, an [sw] x [sh] picture is drawn at whole in a [w] x [h] block: fitted, enlarged at most [SOFT]. */
    fun containSize(sw: Int, sh: Int, w: Int, h: Int): Pair<Int, Int> {
        if (sw <= 0 || sh <= 0) return 0 to 0
        val z = minOf(w.toFloat() / sw, h.toFloat() / sh, SOFT)
        return (sw * z).roundToInt() to (sh * z).roundToInt()
    }
}
