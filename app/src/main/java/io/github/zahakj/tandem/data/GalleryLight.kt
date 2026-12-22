package io.github.zahakj.tandem.data

/**
 * The Gallery's aura (GalleryApp.kt), as plain functions on ARGB pixels (GalleryLightTest): a tiny copy of a picture
 * made soft and dim enough to sit behind white words, and a picture's average colour for when it has no lively one.
 */
object GalleryLight {
    /** How bright the aura may get (of 255): white words keep their contrast on it. */
    const val CEILING = 132

    /**
     * [px] ([w] by [h]) smoothed with its neighbours (so a tiny copy of pixel art has no speckle), opaque, and scaled
     * so its brightest channel is [CEILING] at most.
     */
    fun soften(px: IntArray, w: Int, h: Int): IntArray {
        val out = IntArray(px.size)
        for (y in 0 until h) for (x in 0 until w) {
            var r = 0; var g = 0; var b = 0; var n = 0
            for (dy in -1..1) for (dx in -1..1) {
                val xx = x + dx; val yy = y + dy
                if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue
                val p = px[yy * w + xx]
                // The middle counts double.
                val k = if (dx == 0 && dy == 0) 2 else 1
                r += ((p shr 16) and 0xff) * k; g += ((p shr 8) and 0xff) * k; b += (p and 0xff) * k; n += k
            }
            out[y * w + x] = ArtColor.argb(r / n, g / n, b / n)
        }
        var top = 1
        for (p in out) top = maxOf(top, (p shr 16) and 0xff, (p shr 8) and 0xff, p and 0xff)
        // Dimmed a little whatever it is; more when it is bright.
        val scale = minOf(0.8f, CEILING.toFloat() / top)
        for (i in out.indices) {
            val p = out[i]
            out[i] = ArtColor.argb((((p shr 16) and 0xff) * scale).toInt(), (((p shr 8) and 0xff) * scale).toInt(), ((p and 0xff) * scale).toInt())
        }
        return out
    }

    /** The plain average of [px], kept from going darker than a dim grey or brighter than a soft one. */
    fun average(px: IntArray): Int {
        if (px.isEmpty()) return ArtColor.argb(96, 96, 96)
        var r = 0L; var g = 0L; var b = 0L
        for (p in px) { r += (p shr 16) and 0xff; g += (p shr 8) and 0xff; b += p and 0xff }
        val n = px.size
        return ArtColor.argb((r / n).toInt().coerceIn(72, 200), (g / n).toInt().coerceIn(72, 200), (b / n).toInt().coerceIn(72, 200))
    }

    /**
     * How much of a picture's width, on each side, is a black border baked into the file (a handheld's picture saved
     * on a wide canvas), from a copy [w] by [h]: the narrower of the two all-black runs of columns, as a fraction of
     * the width, with a hair more so no sliver is left. 0 when there is none, when it is under 3 % (a dark edge, not a
     * border), or when the picture is black nearly all over.
     */
    fun sideBars(px: IntArray, w: Int, h: Int): Float {
        if (w <= 0 || h <= 0 || px.size < w * h) return 0f
        fun black(x: Int): Boolean {
            for (y in 0 until h) { val p = px[y * w + x]; if (maxOf((p shr 16) and 0xff, (p shr 8) and 0xff, p and 0xff) > 14) return false }
            return true
        }
        var left = 0
        while (left < w && black(left)) left++
        var right = 0
        while (right < w - left && black(w - 1 - right)) right++
        val cols = minOf(left, right)
        val f = cols.toFloat() / w
        return if (f < 0.03f || left + right > w * 0.7f) 0f else minOf(f + 0.004f, 0.4f)
    }
}
