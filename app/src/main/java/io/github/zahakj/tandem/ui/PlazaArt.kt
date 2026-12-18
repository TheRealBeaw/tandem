package io.github.zahakj.tandem.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The Plaza, drawn: the Dock, a deck above a sea of clouds. Back to front: the sky (its colours following the clock),
 * its stars and the moon (or the sun by day), a glow along the horizon; a sea of clouds with little islands floating in
 * it, each with a two-storey house (a top and a bottom, like Tandem); the Beacon in the middle, a lighthouse shaped like
 * Pip that sends out rings while Bump is on; strings of coloured lights from the sky's corners down to it; then the
 * deck itself, polished so the sky and everyone on it shows faintly in it, rail lights along its edge, lamps and
 * planters. Every Duo you met is a star in the sky, joined in the order you met them: the highlighted one's shines.
 *
 * The scene is laid out on a 1920 × 960 frame (the top screen under Tandem's bar), scaled to the canvas's height and
 * centred. What never moves is drawn once into a picture for the size and the light of the hour; each frame draws that
 * picture, the Beacon's rings, the lights' shimmer, the constellation and the crowd. Each Duo comes from a picture kept
 * per look (AvatarArt.kt's DuoSprites), its reflection from the same picture, and only its feet and arms are drawn live.
 * No blur anywhere: every glow is a radial gradient. A frame allocates nothing.
 */

/** Colours from Tandem's theme (kept for callers; the Dock wears its own). */
class PlazaLook(val accents: List<Color>)

class PlazaPainter {
    private var w = 0f
    private var h = 0f
    /** The frame's scale (canvas pixels per frame unit) and where the 1920-wide frame starts. */
    private var s = 1f
    private var ox = 0f
    private var back: ImageBitmap? = null
    private val bakeScope = CanvasDrawScope()
    private var bakedKey = -1L
    private val tod = TimeOfDay()

    // Kept shapes and brushes.
    private val scratch = Path()
    private val deck = Path()
    private val heart = Path()
    private val star5 = Path()
    private val star4 = Path().also { starPathTo(it, 4, 0.32f) }
    private val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 9f))
    private val shadowBrush = Brush.radialGradient(0f to Color(0xFF05040A).copy(alpha = 0.42f), 0.6f to Color(0xFF05040A).copy(alpha = 0.18f), 1f to Color.Transparent, center = Offset.Zero, radius = 1f)
    private val mintGlow = glow(Color(0xFF8EECC8))
    private val pinkGlow = glow(Color(0xFFFF9DB0))
    private val whiteGlow = glow(Color.White)
    private val bulbGlows = BULBS.map { glow(Color(it)) }

    // The constellation: one star per Duo met, in the order met.
    private var starCount = 0
    private var starColors = arrayOfNulls<Color>(0)
    private var starKeys = arrayOfNulls<String>(0)
    private var starFocus = -1
    private var bumping = false

    init {
        heartPath(heart)
        starPathTo(star5, 5, 0.48f)
    }

    // --- Where things are ------------------------------------------------------------------------------------------

    /** How much nearer things look at the front: the scale at the back of the walk (z 0) is [S_FAR] of the front's. */
    private fun scale(z: Float): Float = 1f / (1f / S_FAR + (1f - 1f / S_FAR) * z)
    private fun sx(x: Float, z: Float): Float = w / 2f + x * 960f * s * scale(z)
    private fun sy(z: Float): Float = h * NEAR_Y * scale(z)

    /** Pixels to a Duo unit at depth [z]. */
    private fun unit(z: Float): Float = s * DUO_PX * scale(z)

    private fun measure(width: Float, height: Float) {
        w = width
        h = height
        s = height / 960f
        ox = (width - 1920f * s) / 2f
    }

    /**
     * Where [world]'s highlighted Duo is on a canvas [width] × [height], in pixels, into [out]: x, the top of its head (a
     * crest or hat included), its height, and half the width of its Top. False when nobody is highlighted. Worked out
     * from the world rather than the last frame drawn, so the Plaza's name card is placed in the same frame as the Duo
     * it names.
     */
    fun focusAnchor(world: PlazaWorld, width: Float, height: Float, out: FloatArray): Boolean = anchor(world, width, height, out, owner = false)

    /** Like [focusAnchor], for the owner's own Duo (so the name card can keep off it). */
    fun ownerAnchor(world: PlazaWorld, width: Float, height: Float, out: FloatArray): Boolean = anchor(world, width, height, out, owner = true)

    /** The Beacon's two screens on a canvas [width] × [height], in pixels, into [out]: left, top, right, bottom. */
    fun beaconBox(width: Float, height: Float, out: FloatArray) {
        if (width != w || height != h) measure(width, height)
        out[0] = w / 2f - 100f * s
        out[1] = 186f * s
        out[2] = w / 2f + 100f * s
        out[3] = 378f * s
    }

    private fun anchor(world: PlazaWorld, width: Float, height: Float, out: FloatArray, owner: Boolean): Boolean {
        if (width != w || height != h) measure(width, height)
        val list = world.walkers
        for (n in 0 until world.count) {
            val wk = list[world.order[n]]
            if (if (owner) !wk.isMe else !wk.focused) continue
            val px = unit(wk.z)
            val r = DuoRig.of(wk.spec)
            val tall = -r.top * px
            val fy = sy(wk.z) - wk.hop * tall + 5f * wk.sit * px
            out[0] = sx(wk.x, wk.z)
            out[1] = fy + r.top * px
            out[2] = tall
            if (out.size > 3) out[3] = max(r.w, r.bw) / 2f * r.sz * px
            return true
        }
        return false
    }

    /**
     * The Duos met, for the constellation: [keys] in the order met, each star in its [colors]; [focused] is the one
     * highlighted. Call when they change (cheap when they don't).
     */
    fun constellation(keys: List<String>, colors: List<Color>, focused: String?) {
        val n = min(keys.size, MAX_STARS)
        if (starKeys.size < n) {
            starKeys = arrayOfNulls(n)
            starColors = arrayOfNulls(n)
        }
        for (i in 0 until n) {
            starKeys[i] = keys[i]
            starColors[i] = colors[i]
        }
        starCount = n
        starFocus = if (focused == null) -1 else (0 until n).firstOrNull { starKeys[it] == focused } ?: -1
    }

    /** Where the highlighted star is (x, y, its radius), for its name: false when none is. */
    fun focusStar(width: Float, height: Float, out: FloatArray): Boolean {
        if (starFocus < 0) return false
        if (width != w || height != h) measure(width, height)
        starAt(starFocus, out)
        out[2] = 7f * s
        return true
    }

    private fun starAt(i: Int, out: FloatArray) {
        val fx: Float
        val fy: Float
        if (i < ANCHORS.size / 2) {
            fx = ANCHORS[i * 2]
            fy = ANCHORS[i * 2 + 1]
        } else {
            // Past the drawn path, more stars scatter over the open sky (the same place every time).
            val k = i * 2654435761L
            fx = 560f + ((k ushr 8) and 0x3ff).toFloat() / 1023f * 800f
            fy = 20f + ((k ushr 20) and 0x3ff).toFloat() / 1023f * 120f
        }
        out[0] = ox + fx * s
        out[1] = fy * s
    }

    // --- The frame -------------------------------------------------------------------------------------------------

    /**
     * Draws the Dock with [world] on it at [time] seconds of ambient time, at [hour] of the day (0..24). [still] draws
     * the calm version (nothing drifts or pulses); [bumping] sends rings from the Beacon.
     */
    fun draw(scope: DrawScope, world: PlazaWorld, time: Float, hour: Float, look: PlazaLook, still: Boolean, bumping: Boolean = false) = with(scope) {
        tod.at(hour)
        this@PlazaPainter.bumping = bumping
        if (size.width != w || size.height != h || back == null) {
            measure(size.width, size.height)
            bakedKey = -1L
        }
        val key = tod.key()
        if (key != bakedKey || back == null) {
            bake()
            bakedKey = key
        }
        val t = if (still) 0f else time
        back?.let { drawImage(it) }
        withTransform({ translate(ox, 0f); scale(s, s, Offset.Zero) }) {
            constellation(t, still)
            beacon(t, still)
            shimmer(t, still)
        }
        people(world, t, still)
        overlays(world, t, still)
    }

    // --- The picture of what stays put -----------------------------------------------------------------------------

    private fun bake() {
        val iw = w.toInt().coerceAtLeast(1)
        val ih = h.toInt().coerceAtLeast(1)
        val img = back?.takeIf { it.width == iw && it.height == ih } ?: ImageBitmap(iw, ih)
        bakeScope.draw(androidx.compose.ui.unit.Density(1f), LayoutDirection.Ltr, Canvas(img), Size(w, h)) {
            drawRect(Color.Transparent, blendMode = BlendMode.Clear)
            withTransform({ translate(ox, 0f); scale(s, s, Offset.Zero) }) {
                // The frame's left and right edges in frame units, past 0..1920 when the canvas is wider.
                val l = -ox / s
                val r = (w - ox) / s
                sky(l, r)
                clouds(l, r, 428f, 22, 40f, 78f, tod.seaA, 3, 0.95f)
                islet(250f, 332f, 0.95f, false)
                islet(1740f, 366f, 0.7f, true)
                islet(610f, 380f, 0.42f, true)
                clouds(l, r, 470f, 18, 46f, 84f, tod.seaB, 9, 1f)
                beaconStand()
                lightStrings()
                deckFloor(l, r)
                benches()
                lamp(168f, 656f, 1f)
                lamp(1690f, 596f, 0.82f)
                planter(330f, 596f, 0.8f)
                planter(1590f, 596f, 0.8f)
            }
        }
        back = img
    }

    private fun DrawScope.sky(l: Float, r: Float) {
        drawRect(
            Brush.verticalGradient(0f to tod.sky[0], 0.3f to tod.sky[1], 0.58f to tod.sky[2], 0.8f to tod.sky[3], 0.93f to tod.sky[4], 1f to tod.sky[5], startY = 0f, endY = 560f),
            Offset(l, 0f), Size(r - l, 600f),
        )
        // Stars: a fine dusting, and a few bright four-pointed ones.
        if (tod.stars > 0.01f) {
            val rnd = java.util.Random(42)
            for (i in 0 until 150) {
                val x = l + rnd.nextFloat() * (r - l)
                val y = 10f + rnd.nextFloat() * rnd.nextFloat() * 330f
                val q = 0.6f + rnd.nextFloat() * 1.6f
                drawCircle(Color.White, q, Offset(x, y), alpha = (0.25f + rnd.nextFloat() * 0.7f) * tod.stars)
            }
            for (i in 0 until 5) {
                val x = BRIGHT[i * 2]
                val y = BRIGHT[i * 2 + 1]
                withTransform({ translate(x, y); scale(22f, 22f, Offset.Zero) }) { drawCircle(whiteGlow, 1f, Offset.Zero, alpha = 0.5f * tod.stars) }
                withTransform({ translate(x, y); scale(9f, 9f, Offset.Zero) }) { drawPath(star4, Color.White, alpha = 0.9f * tod.stars) }
            }
        }
        // The moon, or the sun.
        if (tod.moon > 0.01f) {
            val mx = 1560f
            val my = 150f
            drawCircle(Brush.radialGradient(0f to Color(0xFFFFE9C9).copy(alpha = 0.35f), 1f to Color(0x00FFE9C9), center = Offset(mx, my), radius = 150f), 150f, Offset(mx, my), alpha = tod.moon)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFAF0), Color(0xFFFFE2BD)), Offset(mx - 12f, my - 14f), 50f), 62f, Offset(mx, my), alpha = tod.moon)
            drawCircle(Color(0xFFF3CFA6), 10f, Offset(mx - 20f, my - 18f), alpha = 0.5f * tod.moon)
            drawCircle(Color(0xFFF3CFA6), 15f, Offset(mx + 18f, my + 20f), alpha = 0.4f * tod.moon)
            drawCircle(Color(0xFFF3CFA6), 6f, Offset(mx + 12f, my - 24f), alpha = 0.4f * tod.moon)
        }
        if (tod.sun > 0.01f) {
            val sx = 1520f
            val sy = tod.sunY
            drawCircle(Brush.radialGradient(0f to Color(0xFFFFF4D8).copy(alpha = 0.7f), 0.3f to Color(0xFFFFF4D8).copy(alpha = 0.25f), 1f to Color(0x00FFF4D8), center = Offset(sx, sy), radius = 260f), 260f, Offset(sx, sy), alpha = tod.sun)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFFF6), Color(0xFFFFEBC2)), Offset(sx - 10f, sy - 12f), 60f), 56f, Offset(sx, sy), alpha = tod.sun)
        }
        // The horizon's glow.
        withTransform({ translate(960f, 520f); scale(1100f, 150f, Offset.Zero) }) {
            drawCircle(Brush.radialGradient(0f to tod.horizon.copy(alpha = 0.7f), 1f to tod.horizon.copy(alpha = 0f), center = Offset.Zero, radius = 1f), 1f, Offset.Zero)
        }
    }

    /** A bank of round clouds along [y], [n] of them, lit from above, and solid below. */
    private fun DrawScope.clouds(l: Float, r: Float, y: Float, n: Int, rMin: Float, rMax: Float, c: Array<Color>, seed: Int, alpha: Float) {
        val q = java.util.Random(seed.toLong())
        val brush = Brush.verticalGradient(0f to c[0], 0.5f to c[1], 1f to c[2], startY = y - rMax * 0.7f, endY = y + 200f)
        val p = scratch
        p.reset()
        val from = min(-60f, l - 60f)
        val to = max(1980f, r + 60f)
        val count = (n * (to - from) / 2040f).toInt().coerceAtLeast(n)
        for (i in 0 until count) {
            val x = from + (i / (count - 1f)) * (to - from) + (q.nextFloat() - 0.5f) * 60f
            val rad = rMin + q.nextFloat() * (rMax - rMin)
            p.addOval(Rect(Offset(x, y + (q.nextFloat() - 0.5f) * 22f + rad * 0.35f), rad))
        }
        p.addRect(Rect(from, y + 20f, to, y + 600f))
        drawPath(p, brush, alpha = alpha)
    }

    /** A little floating island with a two-storey house (a top and a bottom) and a tree. */
    private fun DrawScope.islet(x: Float, y: Float, k: Float, flip: Boolean) {
        val lit = tod.lights
        withTransform({ translate(x, y); scale(if (flip) -k else k, k, Offset.Zero) }) {
            val rock = scratch
            rock.reset()
            rock.moveTo(-120f, 0f); rock.quadraticTo(-100f, 60f, -40f, 78f); rock.quadraticTo(-10f, 120f, 14f, 84f); rock.quadraticTo(70f, 70f, 120f, 0f); rock.close()
            drawPath(rock, Brush.verticalGradient(listOf(tod.prop(0xFF3A2C6E, 0xFF8E84D2), tod.prop(0xFF1C1640, 0xFF6A60B4)), 0f, 110f))
            drawRoundRect(Brush.verticalGradient(listOf(tod.prop(0xFF5B4AA0, 0xFFB9B0F0), tod.prop(0xFF3A2C6E, 0xFF8E84D2)), -12f, 12f), Offset(-124f, -12f), Size(248f, 24f), CornerRadius(12f))
            drawLine(tod.prop(0xFFFF9FA6, 0xFFFFFFFF), Offset(-112f, -10f), Offset(112f, -10f), 2.5f, StrokeCap.Round, alpha = 0.7f)
            // The house.
            drawRoundRect(tod.prop(0xFF463885, 0xFFA49AE2), Offset(-64f, -50f), Size(76f, 40f), CornerRadius(13f))
            drawRoundRect(tod.prop(0xFF54459A, 0xFFB4AAEE), Offset(-70f, -100f), Size(88f, 50f), CornerRadius(16f))
            if (lit > 0.05f) withTransform({ translate(-26f, -75f); scale(70f, 50f, Offset.Zero) }) { drawCircle(bulbGlows[1], 1f, Offset.Zero, alpha = 0.8f * lit) }
            drawRoundRect(lerp(Color(0xFFE9E4FF), Color(0xFFFFE49A), lit), Offset(-58f, -90f), Size(64f, 30f), CornerRadius(9f))
            drawRoundRect(lerp(Color(0xFFE9E4FF), Color(0xFFFFB4A2), lit), Offset(-50f, -40f), Size(22f, 22f), CornerRadius(6f))
            drawRoundRect(lerp(Color(0xFFE9E4FF), Color(0xFFFFE49A), lit), Offset(-20f, -40f), Size(22f, 22f), CornerRadius(6f))
            // The tree.
            drawRoundRect(tod.prop(0xFF2B2157, 0xFF6A60B4), Offset(62f, -40f), Size(8f, 30f), CornerRadius(3f))
            drawCircle(Brush.verticalGradient(listOf(tod.prop(0xFF4F8F9A, 0xFF8FD8B8), tod.prop(0xFF2D4F78, 0xFF5FB0A0)), -86f, -30f), 28f, Offset(66f, -58f))
            drawCircle(tod.prop(0xFF2D4F78, 0xFF5FB0A0), 18f, Offset(48f, -44f))
        }
    }

    /** The Beacon's pole, base and body; its glow, face and rings are drawn live ([beacon]). */
    private fun DrawScope.beaconStand() {
        val bx = 960f
        // Its light, soft round the head.
        withTransform({ translate(bx, 252f); scale(330f, 330f, Offset.Zero) }) { drawCircle(mintGlow, 1f, Offset.Zero, alpha = 0.55f) }
        scratch.reset()
        scratch.moveTo(bx - 20f, 520f); scratch.lineTo(bx - 11f, 350f); scratch.lineTo(bx + 11f, 350f); scratch.lineTo(bx + 20f, 520f); scratch.close()
        drawPath(scratch, Brush.horizontalGradient(listOf(tod.prop(0xFF6A5AB8, 0xFFB4AAEE), tod.prop(0xFF2B2157, 0xFF7A70C4)), bx - 20f, bx + 20f))
        drawRoundRect(tod.prop(0xFF3A2C6E, 0xFF8E84D2), Offset(bx - 34f, 486f), Size(68f, 34f), CornerRadius(10f))
        drawRoundRect(Color(0xFFB8A8FF), Offset(bx - 24f, 284f), Size(48f, 20f), CornerRadius(9f))
        // A soft halo round each screen.
        withTransform({ translate(bx, 331f); scale(100f, 50f, Offset.Zero) }) { drawCircle(bulbGlows[3], 1f, Offset.Zero, alpha = 0.7f) }
        withTransform({ translate(bx, 246f); scale(118f, 70f, Offset.Zero) }) { drawCircle(mintGlow, 1f, Offset.Zero, alpha = 0.8f) }
        // The bottom screen, with Tandem's pad on it.
        drawRoundRect(shellBrush(Color(0xFF8FD3FF), 300f, 362f), Offset(bx - 66f, 300f), Size(132f, 62f), CornerRadius(22f))
        drawRoundRect(Color(0xFF10101C), Offset(bx - 52f, 311f), Size(104f, 40f), CornerRadius(13f))
        withTransform({ translate(bx, 331f); scale(30f, 18f, Offset.Zero) }) { drawCircle(bulbGlows[4], 1f, Offset.Zero) }
        drawRoundRect(Color(0xFFB8A8FF), Offset(bx - 34f, 328f), Size(20f, 7f), CornerRadius(2.5f))
        drawRoundRect(Color(0xFFB8A8FF), Offset(bx - 27.5f, 321.5f), Size(7f, 20f), CornerRadius(2.5f))
        drawCircle(Color(0xFFFFB4A2), 5.5f, Offset(bx + 16f, 326f))
        drawCircle(Color(0xFFFFE49A), 5.5f, Offset(bx + 30f, 336f))
        // The top screen; its face is live.
        drawRoundRect(shellBrush(Color(0xFF8EECC8), 202f, 290f), Offset(bx - 82f, 202f), Size(164f, 88f), CornerRadius(28f))
        drawLine(Color.White, Offset(bx - 66f, 210f), Offset(bx - 74f, 230f), 5f, StrokeCap.Round, alpha = 0.45f)
        drawRoundRect(Color(0xFF0B0A12), Offset(bx - 68f, 215f), Size(136f, 62f), CornerRadius(17f))
    }

    /** Strings of coloured lights from the sky's corners down to the Beacon. */
    private fun DrawScope.lightStrings() {
        val lit = tod.lights
        for (side in 0..1) {
            val x0 = if (side == 0) -30f else 1950f
            val x1 = if (side == 0) 930f else 990f
            val y0 = 76f
            val y1 = 292f
            val cx = (x0 + x1) / 2f
            val cy = (y0 + y1) / 2f + 150f
            scratch.reset()
            scratch.moveTo(x0, y0); scratch.quadraticTo(cx, cy, x1, y1)
            drawPath(scratch, tod.prop(0xFF0E0B20, 0xFF5A5296), alpha = 0.8f, style = Stroke(3f))
            for (i in 1 until 16) {
                val t = i / 16f
                val x = (1 - t) * (1 - t) * x0 + 2 * (1 - t) * t * cx + t * t * x1
                val y = (1 - t) * (1 - t) * y0 + 2 * (1 - t) * t * cy + t * t * y1
                val c = (i + side * 3) % BULBS.size
                if (lit > 0.05f) withTransform({ translate(x, y + 10f); scale(26f, 26f, Offset.Zero) }) { drawCircle(bulbGlows[c], 1f, Offset.Zero, alpha = lit) }
                drawRoundRect(lerp(lerp(Color(BULBS[c]), Color.White, 0.55f), Color(BULBS[c]), lit), Offset(x - 6f, y + 2f), Size(12f, 17f), CornerRadius(6f))
            }
        }
    }

    /** The deck: a wide polished oval, its boards in rings round the middle, the sky's light in it, a rim of light. */
    private fun DrawScope.deckFloor(l: Float, r: Float) {
        val dx = 960f
        val dy = 920f
        val rx = 1290f
        val ry = 420f
        drawOval(tod.prop(0xFF0D0A22, 0xFF5A5296), Offset(dx - rx, dy + 22f - ry), Size(rx * 2f, ry * 2f))
        deck.reset()
        deck.addOval(Rect(dx - rx, dy - ry, dx + rx, dy + ry))
        clipPath(deck) {
            // The floor's colour, brightest a little behind the middle.
            withTransform({ scale(1f, 630f / 1935f, Offset(dx, 710f)) }) {
                drawCircle(Brush.radialGradient(0f to tod.deck[0], 0.45f to tod.deck[1], 1f to tod.deck[2], center = Offset(dx, 710f), radius = 1935f), 1935f, Offset(dx, 710f))
            }
            val cy = dy - ry * 0.18f
            val pen = Stroke(2.5f)
            for (k in floatArrayOf(0.22f, 0.42f, 0.62f, 0.82f)) {
                drawOval(Color.White, Offset(dx - rx * k, cy - ry * k * 0.92f), Size(rx * k * 2f, ry * k * 0.92f * 2f), alpha = 0.055f, style = pen)
            }
            for (i in 0 until 24) {
                val a = i * 15f * PI.toFloat() / 180f
                drawLine(Color.White, Offset(dx + rx * 0.22f * cos(a), cy + ry * 0.2f * sin(a)), Offset(dx + rx * 1.1f * cos(a), cy + ry * 1.02f * sin(a)), 2.5f, alpha = 0.04f)
            }
            // The sky reflected in the polish, the Beacon's light, the lamps' pools.
            pool(tod.horizon, 0.32f, dx, 520f, 620f, 110f)
            pool(Color(0xFF8EECC8), 0.22f, dx, 580f, 300f, 150f)
            if (tod.lights > 0.05f) {
                pool(Color(0xFFFFE49A), 0.3f * tod.lights, 170f, 680f, 260f, 80f)
                pool(Color(0xFFFFE49A), 0.3f * tod.lights, 1750f, 680f, 260f, 80f)
            }
            // A pad inlaid at the deck's heart.
            drawRoundRect(Color(0xFFB8A8FF), Offset(dx - 150f, 650f), Size(300f, 44f), CornerRadius(16f), alpha = 0.1f)
            drawRoundRect(Color(0xFFB8A8FF), Offset(dx - 46f, 608f), Size(92f, 128f), CornerRadius(16f), alpha = 0.1f)
        }
        drawOval(
            Brush.horizontalGradient(0f to Color(0xFFFFB0C0), 0.2f to Color(0xFFB8A8FF).copy(alpha = 0.5f), 0.5f to Color(0x00B8A8FF), startX = dx - rx, endX = dx + rx),
            Offset(dx - rx, dy - ry), Size(rx * 2f, ry * 2f), style = Stroke(4f),
        )
        // Rail lights along the back edge.
        val lit = tod.lights
        var x = 60f
        while (x <= 1860f) {
            if (abs(x - dx) >= 60f) {
                val q = (x - dx) / rx
                val y = dy - ry * sqrt(max(0f, 1f - q * q)) - 2f
                drawRoundRect(tod.prop(0xFF3A2C6E, 0xFF8E84D2), Offset(x - 3f, y - 20f), Size(6f, 22f), CornerRadius(3f))
                if (lit > 0.05f) withTransform({ translate(x, y - 24f); scale(16f, 16f, Offset.Zero) }) { drawCircle(bulbGlows[1], 1f, Offset.Zero, alpha = lit) }
                drawCircle(lerp(Color(0xFFFFF8E6), Color(0xFFFFE49A), lit), 5.5f, Offset(x, y - 24f))
            }
            x += 100f
        }
    }

    private fun DrawScope.pool(c: Color, a: Float, x: Float, y: Float, rx: Float, ry: Float) {
        withTransform({ translate(x, y); scale(rx, ry, Offset.Zero) }) {
            drawCircle(Brush.radialGradient(0f to c.copy(alpha = a), 1f to c.copy(alpha = 0f), center = Offset.Zero, radius = 1f), 1f, Offset.Zero)
        }
    }

    /** A lamp post: a lantern of two stacked screens. */
    private fun DrawScope.lamp(x: Float, y: Float, k: Float) {
        val lit = tod.lights
        withTransform({ translate(x, y); scale(k, k, Offset.Zero) }) {
            withTransform({ translate(0f, 2f); scale(40f, 8f, Offset.Zero) }) { drawCircle(shadowBrush, 1f, Offset.Zero) }
            drawRoundRect(Brush.horizontalGradient(listOf(tod.prop(0xFF6A5AB8, 0xFFB4AAEE), tod.prop(0xFF2B2157, 0xFF7A70C4)), -7f, 7f), Offset(-7f, -210f), Size(14f, 212f), CornerRadius(7f))
            drawRoundRect(tod.prop(0xFF3A2C6E, 0xFF8E84D2), Offset(-22f, -10f), Size(44f, 14f), CornerRadius(7f))
            if (lit > 0.05f) withTransform({ translate(0f, -258f); scale(90f, 80f, Offset.Zero) }) { drawCircle(bulbGlows[1], 1f, Offset.Zero, alpha = lit) }
            drawRoundRect(Brush.verticalGradient(listOf(lerp(Color(0xFFFFFDF6), Color(0xFFFFF6D6), lit), lerp(Color(0xFFF2ECFF), Color(0xFFFFD98A), lit)), -292f, -252f), Offset(-34f, -292f), Size(68f, 40f), CornerRadius(14f))
            drawRoundRect(Brush.verticalGradient(listOf(lerp(Color(0xFFFFF4F0), Color(0xFFFFD9CF), lit), lerp(Color(0xFFF2E4F0), Color(0xFFFFA893), lit)), -246f, -216f), Offset(-27f, -246f), Size(54f, 30f), CornerRadius(12f))
            drawRoundRect(Color(0xFFB8A8FF), Offset(-10f, -254f), Size(20f, 10f), CornerRadius(4f))
        }
    }

    /**
     * A chunky cushioned bench behind each pair of [PlazaWorld.SEATS], where Duos settle a while: a padded back, a solid
     * base and a soft seat cushion.
     */
    private fun DrawScope.benches() {
        val seats = PlazaWorld.SEATS
        for (pair in 0 until seats.size / 4) {
            val z = seats[pair * 4 + 1]
            val k = scale(z)
            val a = 960f + seats[pair * 4] * 960f * k
            val b = 960f + seats[pair * 4 + 2] * 960f * k
            val x0 = min(a, b) - 46f * k
            val x1 = max(a, b) + 46f * k
            val y = 960f * NEAR_Y * k
            val top = y - 26f * k
            withTransform({ translate((x0 + x1) / 2f, y + 2f); scale((x1 - x0) * 0.56f, 9f * k, Offset.Zero) }) { drawCircle(shadowBrush, 1f, Offset.Zero) }
            // A chunky cushioned bench: a padded back, a solid base and a soft seat cushion on top.
            val deep = tod.prop(0xFF2B2157, 0xFF7A70C4)
            val mid = tod.prop(0xFF5B4AA0, 0xFFB4AAEE)
            val back = top - 84f * k
            val light = tod.prop(0xFF8576D0, 0xFFE4DCFF)
            drawRoundRect(
                Brush.verticalGradient(listOf(light, mid), back, top - 14f * k),
                Offset(x0 + 8f * k, back), Size(x1 - x0 - 16f * k, 74f * k), CornerRadius(30f * k),
            )
            drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(x0 + 30f * k, back + 8f * k), Size(x1 - x0 - 60f * k, 6f * k), CornerRadius(3f * k))
            // Two buttoned tufts on the padded back.
            for (f in floatArrayOf(0.33f, 0.67f)) drawCircle(deep, 4f * k, Offset(x0 + (x1 - x0) * f, back + 36f * k))
            drawRoundRect(
                Brush.verticalGradient(listOf(deep, tod.prop(0xFF1E1745, 0xFF6158A8)), top, y),
                Offset(x0 + 6f * k, top - 4f * k), Size(x1 - x0 - 12f * k, y - top + 4f * k), CornerRadius(12f * k),
            )
            drawRoundRect(
                Brush.verticalGradient(listOf(tod.prop(0xFF7566C2, 0xFFD6CEFF), tod.prop(0xFF3A2C6E, 0xFF9A8FDA)), top - 22f * k, top + 8f * k),
                Offset(x0, top - 22f * k), Size(x1 - x0, 30f * k), CornerRadius(15f * k),
            )
            drawRoundRect(Color.White.copy(alpha = 0.2f), Offset(x0 + 14f * k, top - 18f * k), Size(x1 - x0 - 28f * k, 5f * k), CornerRadius(2.5f * k))
        }
    }

    /** A planter of glowing sprouts. */
    private fun DrawScope.planter(x: Float, y: Float, k: Float) {
        withTransform({ translate(x, y); scale(k, k, Offset.Zero) }) {
            withTransform({ translate(0f, 4f); scale(62f, 10f, Offset.Zero) }) { drawCircle(shadowBrush, 1f, Offset.Zero) }
            val stem = Color(0xFF6FCF9F)
            for (i in 0 until 4) {
                val dx = -34f + i * 22.6f
                val ex = dx + if (i % 2 == 1) 10f else -10f
                val ey = -84f - (i % 2) * 16f
                scratch.reset()
                scratch.moveTo(dx, -40f); scratch.quadraticTo(dx - 4f, -70f - (i % 2) * 14f, ex, ey)
                drawPath(scratch, stem, style = Stroke(5f, cap = StrokeCap.Round))
                val c = SPROUTS[i]
                withTransform({ translate(ex, ey - 4f); scale(22f, 22f, Offset.Zero) }) { drawCircle(bulbGlows[c], 1f, Offset.Zero, alpha = 0.4f + 0.6f * tod.lights) }
                drawCircle(Color(BULBS[c]), 8f, Offset(ex, ey - 4f))
            }
            drawRoundRect(Brush.verticalGradient(listOf(tod.prop(0xFF5B4AA0, 0xFFB4AAEE), tod.prop(0xFF2B2157, 0xFF7A70C4)), -40f, 4f), Offset(-54f, -40f), Size(108f, 44f), CornerRadius(18f))
            drawRoundRect(tod.prop(0xFF7566C2, 0xFFD0C8FA), Offset(-54f, -40f), Size(108f, 12f), CornerRadius(6f))
        }
    }

    // --- What moves ------------------------------------------------------------------------------------------------

    /** The Beacon's face (it blinks now and then) and, while Bump is on, rings going out from it. */
    private fun DrawScope.beacon(t: Float, still: Boolean) {
        val bx = 960f
        val by = 252f
        val ring = Color(0xFFB8F5DC)
        if (bumping) {
            if (still) {
                for (i in 0 until 3) drawCircle(ring, RINGS[i], Offset(bx, by), alpha = RING_A[i], style = Stroke(3f - i * 0.7f))
            } else for (i in 0 until 3) {
                val p = ((t / 3.6f) + i / 3f) % 1f
                val rad = 100f + p * 230f
                val a = 0.55f * (1f - p) * (1f - p)
                drawCircle(ring, rad, Offset(bx, by), alpha = a, style = Stroke(3f - 1.6f * p))
            }
        } else {
            drawCircle(ring, 120f, Offset(bx, by), alpha = 0.18f, style = Stroke(2f))
        }
        // The face: two round eyes, a smile, cheeks, glowing on the glass.
        val blink = if (still) 0f else ((t % 4.7f) - 4.5f).let { if (it in 0f..0.2f) 1f - abs(it - 0.1f) / 0.1f else 0f }
        val glowC = Color(0xFFF6F3FF)
        val fy = 241f
        for (sx in SIDES) {
            val x = bx + sx * 32f
            withTransform({ translate(x, fy); scale(20f, 18f, Offset.Zero) }) { drawCircle(whiteGlow, 1f, Offset.Zero, alpha = 0.35f) }
            drawOval(Color(0xFFFFB4A2), Offset(x + sx * 16f - 8f, fy + 6f), Size(16f, 11f), alpha = 0.8f)
            if (blink > 0.5f) {
                drawLine(glowC, Offset(x - 9f, fy), Offset(x + 9f, fy), 4.6f, StrokeCap.Round)
            } else {
                drawCircle(glowC, 11f, Offset(x, fy))
                drawCircle(Color(0xFF0B0A12), 5.2f, Offset(x + 2.3f, fy - 1.7f))
                drawCircle(glowC, 2.4f, Offset(x + 4.6f, fy - 4.4f))
            }
        }
        scratch.reset()
        scratch.moveTo(bx - 8.4f, fy + 16f); scratch.quadraticTo(bx, fy + 25f, bx + 8.4f, fy + 16f)
        drawPath(scratch, glowC, style = Stroke(3.9f, cap = StrokeCap.Round))
    }

    /** The light strings shimmering: a soft brightening running along each. */
    private fun DrawScope.shimmer(t: Float, still: Boolean) {
        val lit = tod.lights
        if (lit < 0.2f || still) return
        for (side in 0..1) {
            val x0 = if (side == 0) -30f else 1950f
            val x1 = if (side == 0) 930f else 990f
            val cx = (x0 + x1) / 2f
            val cy = 184f + 150f
            for (i in 1 until 16) {
                val tt = i / 16f
                val a = sin(t * 1.7f - i * 0.55f + side * 1.3f)
                if (a < 0.6f) continue
                val x = (1 - tt) * (1 - tt) * x0 + 2 * (1 - tt) * tt * cx + tt * tt * x1
                val y = (1 - tt) * (1 - tt) * 76f + 2 * (1 - tt) * tt * cy + tt * tt * 292f
                val c = (i + side * 3) % BULBS.size
                withTransform({ translate(x, y + 10f); scale(34f, 34f, Offset.Zero) }) { drawCircle(bulbGlows[c], 1f, Offset.Zero, alpha = (a - 0.6f) * 2f * lit) }
            }
        }
    }

    /** Every Duo met is a star, joined in the order met; the highlighted one is larger, ringed. */
    private fun DrawScope.constellation(t: Float, still: Boolean) {
        val n = starCount
        if (n == 0) return
        val vis = 0.35f + 0.65f * max(tod.stars, tod.lights)
        val p0 = STAR_XY
        // The lines between them, dashed, as far as the drawn path goes.
        val linked = min(n, ANCHORS.size / 2)
        if (linked > 1) {
            scratch.reset()
            for (i in 0 until linked) {
                val x = ANCHORS[i * 2]
                val y = ANCHORS[i * 2 + 1]
                if (i == 0) scratch.moveTo(x, y) else scratch.lineTo(x, y)
            }
            drawPath(scratch, Color.White, alpha = 0.22f * vis, style = Stroke(1.6f, pathEffect = dash))
        }
        for (i in 0 until n) {
            starAtFrame(i, p0)
            val x = p0[0]
            val y = p0[1]
            val c = starColors[i] ?: Color.White
            val tw = if (still) 0.85f else 0.7f + 0.3f * sin(t * (1.1f + (i % 5) * 0.27f) + i * 1.7f)
            if (i == starFocus) {
                withTransform({ translate(x, y); scale(34f, 34f, Offset.Zero) }) { drawCircle(whiteGlow, 1f, Offset.Zero, alpha = 0.6f) }
                drawCircle(c, 15f, Offset(x, y), alpha = 0.5f, style = Stroke(1.6f))
                val pulse = if (still) 0f else (t * 0.6f) % 1f
                drawCircle(c, 22f + pulse * 10f, Offset(x, y), alpha = 0.3f * (1f - pulse), style = Stroke(1.2f))
                withTransform({ translate(x, y); scale(11f, 11f, Offset.Zero) }) { drawPath(star4, Color.White) }
                drawCircle(c, 3.4f, Offset(x, y))
            } else {
                withTransform({ translate(x, y); scale(14f, 14f, Offset.Zero) }) { drawCircle(whiteGlow, 1f, Offset.Zero, alpha = 0.35f * tw * vis) }
                drawCircle(c, 3.6f, Offset(x, y), alpha = vis)
                drawCircle(Color.White, 1.6f, Offset(x, y), alpha = tw * vis)
            }
        }
    }

    /** Where star [i] is in frame units. */
    private fun starAtFrame(i: Int, out: FloatArray) {
        starAt(i, out)
        out[0] = (out[0] - ox) / s
        out[1] = out[1] / s
    }

    // --- The crowd ---------------------------------------------------------------------------------------------------

    private var frameId = 0L

    private fun DrawScope.people(world: PlazaWorld, t: Float, still: Boolean) {
        frameId++
        val list = world.walkers
        for (n in 0 until world.count) {
            val wk = list[world.order[n]]
            val z = wk.z
            val fx = sx(wk.x, z)
            val fy = sy(z)
            val px = unit(z)
            val r = DuoRig.of(wk.spec)
            val tall = -r.top * px
            val lift = wk.hop * tall
            val p = wk.pose
            p.blink = wk.blink
            p.lookX = wk.lookX
            p.lookY = 0f
            p.wave = wk.wave
            p.waveSwing = if (still) 0.3f else sin(t * 7.2f + (wk.seed and 7))
            // Stretched rising from a hop, squashed landing.
            p.squash = wk.squash + (if (wk.hopV > 0f) -0.35f else 0f)
            p.cheer = wk.cheer.coerceIn(0f, 1f)
            p.turn = wk.turn
            p.walk = wk.walk
            p.phase = wk.phase
            p.sit = wk.sit
            val sprite = DuoSprites.of(wk.spec, p, px, frameId)
            // Its reflection in the polished deck, then the soft spot it stands on.
            if (sprite != null) withTransform({ translate(fx, fy + 6f * px + lift * 0.5f); scale(px, -0.9f * px, Offset.Zero) }) {
                drawDuoSprite(r, p, sprite, alpha = REFLECT * tod.reflect)
            }
            val sh = 1f - (wk.hop * 4f).coerceIn(0f, 0.45f)
            withTransform({ translate(fx, fy + 2f * px); scale(r.bw * 0.48f * r.sz * px * sh, 11f * px * sh, Offset.Zero) }) { drawCircle(shadowBrush, 1f, Offset.Zero) }
            if (wk.focused) focusRing(fx, fy + 2f * px, px, t, still)
            withTransform({ translate(fx, fy - lift); scale(px, px, Offset.Zero) }) {
                if (sprite != null) drawDuoSprite(r, p, sprite) else drawDuo(r, p, shadow = false)
            }
        }
    }

    /** The highlight on the deck: a pink pool, a bright ring and a fainter one outside it, gently breathing. */
    private fun DrawScope.focusRing(x: Float, y: Float, px: Float, t: Float, still: Boolean) {
        val pulse = if (still) 0.5f else 0.5f + 0.5f * sin(t * 3.2f)
        withTransform({ translate(x, y); scale(118f * px, 26f * px, Offset.Zero) }) { drawCircle(pinkGlow, 1f, Offset.Zero, alpha = 0.8f) }
        val rx = (100f + 4f * pulse) * px
        val ry = (21f + 1f * pulse) * px
        drawOval(Color(0xFFFFC2CF), Offset(x - rx, y - ry), Size(rx * 2f, ry * 2f), style = Stroke(4f * px))
        drawOval(Color(0xFFFFC2CF), Offset(x - rx * 1.26f, y - ry * 1.33f), Size(rx * 2.52f, ry * 2.66f), alpha = 0.4f, style = Stroke(2f * px))
    }

    // --- Bubbles -----------------------------------------------------------------------------------------------------

    private fun DrawScope.overlays(world: PlazaWorld, t: Float, still: Boolean) {
        val list = world.walkers
        for (n in 0 until world.count) {
            val wk = list[world.order[n]]
            val px = unit(wk.z)
            val r = DuoRig.of(wk.spec)
            val ch = -r.top * px
            val fx = sx(wk.x, wk.z)
            val top = sy(wk.z) - wk.hop * ch + r.top * px
            if (wk.emote >= 0 && wk.emoteAge >= 0f) bubble(wk, fx, top, ch)
            if (!wk.focused && wk.fresh && wk.act != PlazaWorld.Act.Chat && !still) {
                // Someone new: a little twinkle over their head.
                val tw = 0.6f + 0.4f * sin(t * 4f + wk.seed)
                sparkle(fx + ch * 0.26f, top + ch * 0.04f, ch * 0.05f * tw, Color(0xFFFFE49A))
                sparkle(fx + ch * 0.36f, top + ch * 0.12f, ch * 0.028f * tw, Color.White)
            }
        }
    }

    private fun DrawScope.sparkle(x: Float, y: Float, r: Float, color: Color) {
        withTransform({ translate(x, y); scale(r, r, Offset.Zero) }) { drawPath(star4, color) }
    }

    private fun DrawScope.bubble(wk: PlazaWorld.Walker, fx: Float, top: Float, ch: Float) {
        val age = wk.emoteAge
        val pop = easeOutBack((age / 0.28f).coerceIn(0f, 1f))
        val fade = (wk.emoteLeft / 0.25f).coerceIn(0f, 1f)
        if (pop <= 0.01f || fade <= 0.01f) return
        // Off to the side the speaker faces, so a pair's bubbles don't cover each other.
        val side = if (wk.turn >= 0f) 1f else -1f
        val r = ch * 0.12f * pop
        val bx = fx + side * ch * 0.3f
        val by = top - r * 0.6f
        val a = fade
        // Dark glass, like the Plaza's cards, with a fine light rim and a little tail.
        val bw = r * 2.3f
        val bh = r * 1.8f
        val left = bx - bw / 2f
        val topY = by - bh / 2f
        scratch.reset()
        scratch.moveTo(bx - side * r * 0.5f, by + r * 0.55f)
        scratch.quadraticTo(bx - side * r * 0.1f, by + r * 1.25f, fx + side * ch * 0.12f, top + ch * 0.04f)
        scratch.quadraticTo(bx + side * r * 0.25f, by + r * 0.95f, bx + side * r * 0.15f, by + r * 0.6f)
        scratch.close()
        drawPath(scratch, Color(0xFF1A1636).copy(alpha = 0.94f * a))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF2A2452), Color(0xFF151230)), topY, topY + bh), Offset(left, topY), Size(bw, bh), CornerRadius(bh * 0.5f), alpha = 0.95f * a)
        drawRoundRect(Color.White.copy(alpha = 0.2f * a), Offset(left, topY), Size(bw, bh), CornerRadius(bh * 0.5f), style = Stroke(max(1f, r * 0.04f)))
        emoteIcon(wk.emote, bx, by, r * 0.62f, a, wk)
    }

    private fun DrawScope.emoteIcon(kind: Int, x: Float, y: Float, s: Float, a: Float, wk: PlazaWorld.Walker) {
        when (kind) {
            PlazaWorld.Emote.Heart -> withTransform({ translate(x, y + s * 0.1f); scale(s, s, Offset.Zero) }) { drawPath(heart, Color(0xFFFF9DB0).copy(alpha = a)) }
            PlazaWorld.Emote.Star -> withTransform({ translate(x, y + s * 0.08f); scale(s * 1.05f, s * 1.05f, Offset.Zero) }) { drawPath(star5, Color(0xFFFFE49A).copy(alpha = a)) }
            PlazaWorld.Emote.Note -> {
                val c = Color(0xFF8FD3FF).copy(alpha = a)
                drawOval(c, Offset(x - s * 0.75f, y + s * 0.25f), Size(s * 0.7f, s * 0.52f))
                drawOval(c, Offset(x + s * 0.1f, y + s * 0.05f), Size(s * 0.7f, s * 0.52f))
                drawLine(c, Offset(x - s * 0.1f, y + s * 0.5f), Offset(x - s * 0.1f, y - s * 0.7f), s * 0.16f)
                drawLine(c, Offset(x + s * 0.75f, y + s * 0.3f), Offset(x + s * 0.75f, y - s * 0.9f), s * 0.16f)
                drawLine(c, Offset(x - s * 0.1f, y - s * 0.66f), Offset(x + s * 0.75f, y - s * 0.86f), s * 0.3f)
            }
            PlazaWorld.Emote.Dots -> for (i in -1..1) {
                val hop = sin(wk.emoteAge * 8f - i * 0.9f).coerceAtLeast(0f) * s * 0.2f
                drawCircle(Color(0xFFF6F3FF).copy(alpha = a), s * 0.2f, Offset(x + i * s * 0.6f, y - hop))
            }
            PlazaWorld.Emote.Bang -> {
                val c = Color(0xFFFFB4A2).copy(alpha = a)
                drawRoundRect(c, Offset(x - s * 0.16f, y - s * 0.85f), Size(s * 0.32f, s * 1.1f), CornerRadius(s * 0.16f))
                drawCircle(c, s * 0.18f, Offset(x, y + s * 0.62f))
            }
            PlazaWorld.Emote.Pad -> {
                val c = Color(0xFFB8A8FF).copy(alpha = a)
                drawRoundRect(c, Offset(x - s * 0.66f, y - s * 0.1f), Size(s * 0.6f, s * 0.2f), CornerRadius(s * 0.08f))
                drawRoundRect(c, Offset(x - s * 0.46f, y - s * 0.3f), Size(s * 0.2f, s * 0.6f), CornerRadius(s * 0.08f))
                drawCircle(Color(0xFFFFB4A2).copy(alpha = a), s * 0.16f, Offset(x + s * 0.36f, y - s * 0.14f))
                drawCircle(Color(0xFFFFE49A).copy(alpha = a), s * 0.16f, Offset(x + s * 0.66f, y + s * 0.14f))
            }
            else -> {
                val c = Color(0xFF8EECC8).copy(alpha = a)
                drawCircle(c, s * 0.2f, Offset(x - s * 0.34f, y - s * 0.16f))
                drawCircle(c, s * 0.2f, Offset(x + s * 0.34f, y - s * 0.16f))
                drawArc(c, 20f, 140f, false, Offset(x - s * 0.45f, y - s * 0.2f), Size(s * 0.9f, s * 0.66f), style = Stroke(s * 0.16f, cap = StrokeCap.Round))
            }
        }
    }

    companion object {
        /** The scale at the back of the walk relative to the front. */
        const val S_FAR = 0.74f

        /** Where the front of the walk is, down the canvas. */
        const val NEAR_Y = 0.875f

        /** Frame pixels to a Duo unit at the front of the walk. */
        const val DUO_PX = 0.96f

        /** How strongly the deck mirrors the Duos. */
        private const val REFLECT = 0.14f

        /** The most stars the constellation keeps. */
        const val MAX_STARS = 120

        private val SIDES = floatArrayOf(-1f, 1f)
        private val BULBS = longArrayOf(0xFF8EECC8, 0xFFFFE49A, 0xFFFFB4A2, 0xFF8FD3FF, 0xFFB8A8FF, 0xFFFF9DB0)
        private val SPROUTS = intArrayOf(0, 1, 5, 3)
        private val RINGS = floatArrayOf(120f, 200f, 290f)
        private val RING_A = floatArrayOf(0.5f, 0.28f, 0.13f)
        private val BRIGHT = floatArrayOf(220f, 90f, 1240f, 60f, 700f, 40f, 1720f, 210f, 450f, 210f)
        private val STAR_XY = FloatArray(2)

        /**
         * Where the constellation's stars go, in the order met: a path winding out from the middle of the sky across
         * both halves, clear of the header's pills, the moon and the Beacon's head.
         */
        private val ANCHORS = floatArrayOf(
            700f, 70f, 790f, 118f, 880f, 66f, 1030f, 52f, 1110f, 118f, 1200f, 74f, 1300f, 120f, 1390f, 52f,
            1350f, 210f, 1250f, 250f, 1150f, 200f, 790f, 190f, 660f, 150f, 590f, 220f, 470f, 250f, 360f, 214f,
            250f, 250f, 130f, 224f, 60f, 300f, 1440f, 280f, 1560f, 300f, 1680f, 250f, 1800f, 200f, 1880f, 120f,
            1700f, 60f, 600f, 40f,
        )

        private fun glow(c: Color) = Brush.radialGradient(0f to c.copy(alpha = 0.55f), 0.4f to c.copy(alpha = 0.18f), 1f to c.copy(alpha = 0f), center = Offset.Zero, radius = 1f)

        /** The mockups' shell gradient for the Beacon. */
        private fun shellBrush(c: Color, y0: Float, y1: Float) = Brush.verticalGradient(0f to lerp(c, Color.White, 0.22f), 0.5f to c, 1f to lerp(c, Color(0xFF1A1035), 0.24f), startY = y0, endY = y1)

        private fun easeOutBack(x: Float): Float {
            val c1 = 1.70158f
            val c3 = c1 + 1f
            val p = x - 1f
            return 1f + c3 * p * p * p + c1 * p * p
        }

        private fun heartPath(p: Path) {
            p.moveTo(0f, 0.85f)
            p.cubicTo(-0.4f, 0.5f, -1f, 0.15f, -1f, -0.3f)
            p.cubicTo(-1f, -0.75f, -0.6f, -0.95f, -0.32f, -0.95f)
            p.cubicTo(-0.12f, -0.95f, 0f, -0.8f, 0f, -0.62f)
            p.cubicTo(0f, -0.8f, 0.12f, -0.95f, 0.32f, -0.95f)
            p.cubicTo(0.6f, -0.95f, 1f, -0.75f, 1f, -0.3f)
            p.cubicTo(1f, 0.15f, 0.4f, 0.5f, 0f, 0.85f)
            p.close()
        }

        fun starPathTo(p: Path, points: Int, inner: Float) {
            for (i in 0 until points * 2) {
                val a = -PI.toFloat() / 2f + i * PI.toFloat() / points
                val r = if (i % 2 == 0) 1f else inner
                if (i == 0) p.moveTo(cos(a) * r, sin(a) * r) else p.lineTo(cos(a) * r, sin(a) * r)
            }
            p.close()
        }
    }
}

/**
 * The light of the hour on the Dock: the sky's colours, the cloud sea's, the deck's, how dark the props are, how much
 * the lights glow, how many stars are out, the moon and the sun, eased between night, dawn, day, golden hour and dusk
 * (the Dock's best look, from 20:00 to 22:30).
 */
internal class TimeOfDay {
    var hour = 12f; private set
    val sky = Array(6) { Color.White }
    val seaA = Array(3) { Color.White }
    val seaB = Array(3) { Color.White }
    val deck = Array(3) { Color.White }
    var horizon = Color.White; private set
    /** 0 by day (the props pale and lit by the sky) .. 1 at dusk and night. */
    var dark = 0f; private set
    var lights = 0f; private set
    var stars = 0f; private set
    var moon = 0f; private set
    var sun = 0f; private set
    var sunY = 160f; private set
    /** How clearly the deck mirrors the Duos (a little less by day). */
    var reflect = 1f; private set

    /** A prop's colour for the hour: [night] after dark, [day] by day. */
    fun prop(night: Long, day: Long): Color = lerp(Color(day), Color(night), dark)

    /** A number that changes when the light has changed enough to draw the Dock again (about every ten minutes as it turns). */
    fun key(): Long {
        var k = 0L
        for (c in sky) k = k * 31 + (c.red * 40).toInt() + (c.green * 40).toInt() * 41 + (c.blue * 40).toInt() * 1681
        return k * 31 + (lights * 30).toInt() + (stars * 30).toInt() * 31 + (sun * 30).toInt() * 961
    }

    fun at(h: Float) {
        hour = ((h % 24f) + 24f) % 24f
        var i = 0
        while (i < KEYS.size - 2 && KEYS[i + 1].hour <= hour) i++
        val a = KEYS[i]
        val b = KEYS[i + 1]
        val p = ((hour - a.hour) / (b.hour - a.hour)).coerceIn(0f, 1f)
        val e = p * p * (3f - 2f * p)
        for (j in 0 until 6) sky[j] = lerp(Color(a.sky[j]), Color(b.sky[j]), e)
        for (j in 0 until 3) {
            seaA[j] = lerp(Color(a.seaA[j]), Color(b.seaA[j]), e)
            seaB[j] = lerp(Color(a.seaB[j]), Color(b.seaB[j]), e)
            deck[j] = lerp(Color(a.deck[j]), Color(b.deck[j]), e)
        }
        horizon = lerp(Color(a.horizon), Color(b.horizon), e)
        dark = a.dark + (b.dark - a.dark) * e
        lights = a.lights + (b.lights - a.lights) * e
        stars = a.stars + (b.stars - a.stars) * e
        moon = a.moon + (b.moon - a.moon) * e
        sun = a.sun + (b.sun - a.sun) * e
        sunY = a.sunY + (b.sunY - a.sunY) * e
        reflect = 0.7f + 0.3f * dark
    }

    private class Key(
        val hour: Float, val sky: LongArray, val seaA: LongArray, val seaB: LongArray, val deck: LongArray, val horizon: Long,
        val dark: Float, val lights: Float, val stars: Float, val moon: Float, val sun: Float, val sunY: Float = 160f,
    )

    private companion object {
        private val NIGHT = Key(
            0f, longArrayOf(0xFF070614, 0xFF0F0C2A, 0xFF1D1747, 0xFF35265E, 0xFF4A3170, 0xFF5E3C7C),
            longArrayOf(0xFF8A6FB0, 0xFF5B4590, 0xFF33296A), longArrayOf(0xFF5A4590, 0xFF3A2E6E, 0xFF221B48),
            longArrayOf(0xFF3F3585, 0xFF262054, 0xFF13102C), 0xFF9A7FD0, 1f, 1f, 1f, 1f, 0f,
        )
        /** The mockup's look: deep violet above, a coral glow on the horizon, the moon up. */
        private val DUSK = Key(
            20f, longArrayOf(0xFF0C0A20, 0xFF1D1647, 0xFF4A2C78, 0xFFB85A8C, 0xFFFF9F8A, 0xFFFFD0A0),
            longArrayOf(0xFFFFD3B0, 0xFFE58AA0, 0xFFA2578F), longArrayOf(0xFFC97AA6, 0xFF7A4A94, 0xFF3A2A6E),
            longArrayOf(0xFF4A3F8F, 0xFF2C2560, 0xFF161230), 0xFFFFD9A8, 1f, 1f, 1f, 1f, 0f,
        )
        private val KEYS = arrayOf(
            NIGHT,
            Key(4.5f, NIGHT.sky, NIGHT.seaA, NIGHT.seaB, NIGHT.deck, NIGHT.horizon, 1f, 1f, 1f, 1f, 0f),
            Key(
                6.5f, longArrayOf(0xFF3A4A8F, 0xFF7A7FC0, 0xFFC9A0C8, 0xFFFFC0A8, 0xFFFFD8B0, 0xFFFFE8C8),
                longArrayOf(0xFFFFF0E0, 0xFFFFC8C0, 0xFFD898B8), longArrayOf(0xFFF0B8C8, 0xFFB88AB8, 0xFF7A6AA8),
                longArrayOf(0xFF8F88D0, 0xFF6A62B0, 0xFF4A4290), 0xFFFFF0D0, 0.55f, 0.35f, 0.15f, 0.25f, 0.6f, 330f,
            ),
            Key(
                10f, longArrayOf(0xFF4FA6E8, 0xFF6FBAF0, 0xFF94CDF5, 0xFFB8DEF8, 0xFFD6EBFB, 0xFFEEF6FF),
                longArrayOf(0xFFFFFFFF, 0xFFEEF2FF, 0xFFC8D0F0), longArrayOf(0xFFE6ECFF, 0xFFC8CFF0, 0xFFA4ABDC),
                longArrayOf(0xFFA9A3EC, 0xFF8580D4, 0xFF615BB0), 0xFFFFFFFF, 0f, 0f, 0f, 0f, 1f, 130f,
            ),
            Key(
                16.5f, longArrayOf(0xFF4FA6E8, 0xFF6FBAF0, 0xFF94CDF5, 0xFFB8DEF8, 0xFFD6EBFB, 0xFFEEF6FF),
                longArrayOf(0xFFFFFFFF, 0xFFEEF2FF, 0xFFC8D0F0), longArrayOf(0xFFE6ECFF, 0xFFC8CFF0, 0xFFA4ABDC),
                longArrayOf(0xFFA9A3EC, 0xFF8580D4, 0xFF615BB0), 0xFFFFFFFF, 0f, 0f, 0f, 0f, 1f, 150f,
            ),
            Key(
                18.3f, longArrayOf(0xFF5A6FC0, 0xFF8A86CC, 0xFFD79AB8, 0xFFFFB49A, 0xFFFFCF9E, 0xFFFFE2B8),
                longArrayOf(0xFFFFF0DC, 0xFFFFC2B0, 0xFFD68AA6), longArrayOf(0xFFE7A6BC, 0xFFA87AAE, 0xFF6E5A9E),
                longArrayOf(0xFF7D6FC0, 0xFF574A9A, 0xFF3A3070), 0xFFFFE0B0, 0.6f, 0.45f, 0.05f, 0.1f, 0.75f, 330f,
            ),
            DUSK,
            Key(22.5f, DUSK.sky, DUSK.seaA, DUSK.seaB, DUSK.deck, DUSK.horizon, 1f, 1f, 1f, 1f, 0f),
            Key(24f, NIGHT.sky, NIGHT.seaA, NIGHT.seaB, NIGHT.deck, NIGHT.horizon, 1f, 1f, 1f, 1f, 0f),
        )
    }
}
