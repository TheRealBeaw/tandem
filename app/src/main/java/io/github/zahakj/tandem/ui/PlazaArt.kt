package io.github.zahakj.tandem.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The Plaza, drawn: the Dock, a round deck floating high above a sea of clouds, the whole top screen under Tandem's bar.
 * Back to front: the sky, its colours following the clock and leaning towards the theme (a band of star dust and the
 * moon by night, the sun and its bloom by day), far peaks breaking through the haze on the horizon; then three banks of
 * cloud, each nearer one larger, clearer and lit from the light's side, with floating islands among them; light shafts
 * from the sun (or the Beacon after dark); the deck itself, polished stone with rings of light inlaid round the Beacon,
 * which rises from a dais at the back as a slender tower with Pip's two screens as its lantern, sweeping two beams over
 * the sky. Lamps light pools on the deck, strings of lights run from them to the tower, benches wait by the rail.
 * Every Duo met is a star in the sky, joined in the order met: the highlighted one's shines. Duos are lit by the scene:
 * tinted by the hour's ambient light, with a rim of the Beacon's light on the side facing it, and mirrored in the deck.
 * Motes of light (fireflies by night, drifting pollen by day) float in front and behind, a star shoots now and then.
 *
 * The scene is laid out on a 1920 × 1080 frame (the whole top screen, the bar over its top), scaled to the canvas's
 * height and centred. What never moves is baked, per size, hour and theme, into four pictures: the sky, the far clouds
 * and the near clouds (wider than the screen, as they drift), and the deck with its props. Each frame draws those, then
 * only light: the shafts, the Beacon's beams, face and rings, twinkles, the constellation, the crowd and the motes.
 * No blur anywhere: every glow is a gradient. A frame allocates nothing.
 */

/** Colours from Tandem's theme that the Dock follows: its accent lights the Beacon, its pastels the lights. */
class PlazaLook(
    val accents: List<Color>,
    val accent: Color = accents.firstOrNull() ?: Color(0xFF8EECC8),
    val tint: Color = accents.getOrNull(2) ?: Color(0xFFB8A8FF),
    val night: Color = Color(0xFF0B0A12),
    val dark: Boolean = true,
) {
    /** The lights' colours: the theme's five pastels. */
    val bulbs: List<Color> = accents.ifEmpty { DEFAULT }

    internal val key: Int = (((accent.hashCode() * 31 + tint.hashCode()) * 31 + night.hashCode()) * 31 + bulbs.hashCode()) * 2 + if (dark) 1 else 0

    companion object {
        private val DEFAULT = listOf(Color(0xFF8EECC8), Color(0xFFFFB4A2), Color(0xFFB8A8FF), Color(0xFF8FD3FF), Color(0xFFFFE49A))

        fun of(theme: ThemeSpec) = PlazaLook(theme.accents, theme.accent, theme.lavender, theme.backgroundDeep, theme.dark)
    }
}

class PlazaPainter {
    private var w = 0f
    private var h = 0f
    /** The frame's scale (canvas pixels per frame unit) and where the 1920-wide frame starts. */
    private var s = 1f
    private var ox = 0f
    private var sky: ImageBitmap? = null
    private var far: ImageBitmap? = null
    private var near: ImageBitmap? = null
    private var deckImg: ImageBitmap? = null
    private val bakeScope = CanvasDrawScope()
    private var bakedKey = Long.MIN_VALUE
    private val tod = TimeOfDay()
    private var look = PlazaLook(emptyList())

    // Kept shapes and brushes.
    private val scratch = Path()
    private val clip = Path()
    private val beam = Path()
    private val heart = Path()
    private val star5 = Path()
    private val star4 = Path().also { starPathTo(it, 4, 0.3f) }
    private val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 9f))
    private val shadowBrush = Brush.radialGradient(0f to Color(0xFF05040A).copy(alpha = 0.45f), 0.6f to Color(0xFF05040A).copy(alpha = 0.2f), 1f to Color.Transparent, center = Offset.Zero, radius = 1f)
    private val pinkGlow = glow(Color(0xFFFF9DB0))
    private val whiteGlow = glow(Color.White)
    private val streak = Brush.horizontalGradient(0f to Color.White.copy(alpha = 0f), 1f to Color.White, startX = -1f, endX = 0f)
    private val beamBrush = Brush.horizontalGradient(0f to Color.White.copy(alpha = 0.5f), 0.25f to Color.White.copy(alpha = 0.2f), 1f to Color.White.copy(alpha = 0f), startX = 0f, endX = 1f)

    // Made per bake (the hour's light and the theme's colours).
    private var accentGlow = glow(Color(0xFF8EECC8))
    private var bulbGlows = Array(5) { glow(Color.White) }
    private var bulbCols = Array(5) { Color.White }
    private var vignette: Brush = Brush.radialGradient(listOf(Color.Transparent, Color.Transparent))
    private var shaftBrushes = arrayOfNulls<Brush>(SHAFTS)
    private val shaftPaths = Array(SHAFTS) { Path() }
    private var shaftA = 0f
    private var rimTint: ColorFilter? = null
    private var ambient: ColorFilter? = null
    private var rimA = 0f
    private var beamCol = Color.White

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

    /** Frame units: where ground point [x], [z] is. */
    private fun gx(x: Float, z: Float): Float = 960f + x * X_SPAN * scale(z)
    private fun gy(z: Float): Float = VANISH + (FRONT - VANISH) * scale(z)

    private fun sx(x: Float, z: Float): Float = ox + gx(x, z) * s
    private fun sy(z: Float): Float = gy(z) * s

    /** Pixels to a Duo unit at depth [z]. */
    private fun unit(z: Float): Float = s * DUO_PX * scale(z)

    private fun measure(width: Float, height: Float) {
        w = width
        h = height
        s = height / 1080f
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

    /** The Beacon's lantern on a canvas [width] × [height], in pixels, into [out]: left, top, right, bottom. */
    fun beaconBox(width: Float, height: Float, out: FloatArray) {
        if (width != w || height != h) measure(width, height)
        out[0] = ox + (BX - 122f) * s
        out[1] = (LY - 78f) * s
        out[2] = ox + (BX + 122f) * s
        out[3] = (LY + 160f) * s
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
        starAtFrame(starFocus, out)
        out[0] = ox + out[0] * s
        out[1] = out[1] * s
        out[2] = 7f * s
        return true
    }

    /** Where star [i] is in frame units. */
    private fun starAtFrame(i: Int, out: FloatArray) {
        if (i < ANCHORS.size / 2) {
            out[0] = ANCHORS[i * 2]
            out[1] = ANCHORS[i * 2 + 1] + SKY_TOP
        } else {
            // Past the drawn path, more stars scatter over the open sky (the same place every time).
            val k = i * 2654435761L
            out[0] = 560f + ((k ushr 8) and 0x3ff).toFloat() / 1023f * 800f
            out[1] = SKY_TOP + 20f + ((k ushr 20) and 0x3ff).toFloat() / 1023f * 120f
        }
    }

    // --- The frame -------------------------------------------------------------------------------------------------

    /**
     * Draws the Dock with [world] on it at [time] seconds of ambient time, at [hour] of the day (0..24), in [look]'s
     * colours. [still] draws the calm version (nothing drifts or pulses); [bumping] sends rings from the Beacon.
     */
    fun draw(scope: DrawScope, world: PlazaWorld, time: Float, hour: Float, look: PlazaLook, still: Boolean, bumping: Boolean = false) = with(scope) {
        tod.at(hour, look)
        this@PlazaPainter.look = look
        this@PlazaPainter.bumping = bumping
        if (size.width != w || size.height != h || sky == null) {
            measure(size.width, size.height)
            bakedKey = Long.MIN_VALUE
        }
        val key = tod.key() * 31 + look.key
        if (key != bakedKey || sky == null) {
            bake()
            bakedKey = key
        }
        val t = if (still) 0f else time
        sky?.let { drawImage(it) }
        withTransform({ translate(ox, 0f); scale(s, s, Offset.Zero) }) {
            twinkles(t, still)
            shootingStar(t, still)
            constellation(t, still)
        }
        // The clouds drift, the far bank slower than the near: a gentle parallax.
        far?.let { drawImage(it, Offset(-PAD * s + drift(t, 0.021f, 26f) * s, FAR_TOP * s)) }
        withTransform({ translate(ox, 0f); scale(s, s, Offset.Zero) }) { shafts(t, still) }
        near?.let { drawImage(it, Offset(-PAD * s + drift(t, 0.03f, 52f) * s, NEAR_TOP * s)) }
        deckImg?.let { drawImage(it) }
        withTransform({ translate(ox, 0f); scale(s, s, Offset.Zero) }) {
            beacon(t, still)
            shimmer(t, still)
            motes(t, still, front = false)
        }
        people(world, t, still)
        overlays(world, t, still)
        withTransform({ translate(ox, 0f); scale(s, s, Offset.Zero) }) { motes(t, still, front = true) }
        drawRect(vignette)
    }

    private fun drift(t: Float, speed: Float, amp: Float): Float = sin(t * speed) * amp

    // --- The pictures of what stays put ----------------------------------------------------------------------------

    private fun picture(old: ImageBitmap?, iw: Int, ih: Int): ImageBitmap = old?.takeIf { it.width == iw && it.height == ih } ?: ImageBitmap(iw, ih)

    private fun bake() {
        val iw = w.toInt().coerceAtLeast(1)
        val ih = h.toInt().coerceAtLeast(1)
        val l = -ox / s
        val r = (w - ox) / s
        makeBrushes()
        val d = Density(1f)
        val skyBmp = picture(sky, iw, ih)
        bakeScope.draw(d, LayoutDirection.Ltr, Canvas(skyBmp), Size(w, h)) {
            drawRect(Color.Transparent, blendMode = BlendMode.Clear)
            withTransform({ translate(ox, 0f); scale(s, s, Offset.Zero) }) { skyLayer(l, r) }
        }
        sky = skyBmp
        // The cloud layers reach PAD past each side, so they can drift without showing an edge.
        val bw = (w + PAD * 2f * s).toInt()
        val farBmp = picture(far, bw, ((FAR_BOT - FAR_TOP) * s).toInt().coerceAtLeast(1))
        bakeScope.draw(d, LayoutDirection.Ltr, Canvas(farBmp), Size(bw.toFloat(), (FAR_BOT - FAR_TOP) * s)) {
            drawRect(Color.Transparent, blendMode = BlendMode.Clear)
            withTransform({ translate(ox + PAD * s, -FAR_TOP * s); scale(s, s, Offset.Zero) }) { farLayer(l - PAD, r + PAD) }
        }
        far = farBmp
        val nearBmp = picture(near, bw, ((NEAR_BOT - NEAR_TOP) * s).toInt().coerceAtLeast(1))
        bakeScope.draw(d, LayoutDirection.Ltr, Canvas(nearBmp), Size(bw.toFloat(), (NEAR_BOT - NEAR_TOP) * s)) {
            drawRect(Color.Transparent, blendMode = BlendMode.Clear)
            withTransform({ translate(ox + PAD * s, -NEAR_TOP * s); scale(s, s, Offset.Zero) }) { nearLayer(l - PAD, r + PAD) }
        }
        near = nearBmp
        val deckBmp = picture(deckImg, iw, ih)
        bakeScope.draw(d, LayoutDirection.Ltr, Canvas(deckBmp), Size(w, h)) {
            drawRect(Color.Transparent, blendMode = BlendMode.Clear)
            withTransform({ translate(ox, 0f); scale(s, s, Offset.Zero) }) { deckLayer(l, r) }
        }
        deckImg = deckBmp
    }

    /** The brushes and filters that follow the hour and the theme. */
    private fun makeBrushes() {
        accentGlow = glow(tod.glow)
        for (i in 0 until 5) {
            bulbCols[i] = look.bulbs[i % look.bulbs.size]
            bulbGlows[i] = glow(bulbCols[i])
        }
        vignette = Brush.radialGradient(
            0f to Color.Transparent, 0.62f to Color.Transparent, 1f to tod.sky[0].copy(alpha = 0.5f),
            center = Offset(w / 2f, h * 0.56f), radius = max(w, h) * 0.78f,
        )
        // Shafts of light from the sun, the moon or, after dark, the Beacon, fanning down over the clouds.
        val src = tod.shaftSource()
        val sxF = src[0]
        val syF = src[1]
        shaftA = src[2]
        val c = tod.shaftColor
        val rnd = java.util.Random(11)
        for (i in 0 until SHAFTS) {
            val a = (src[3] + (i / (SHAFTS - 1f) - 0.5f) * src[4] + (rnd.nextFloat() - 0.5f) * 0.08f)
            val len = 900f + rnd.nextFloat() * 700f
            val wid = 0.025f + rnd.nextFloat() * 0.05f
            val p = shaftPaths[i]
            p.reset()
            p.moveTo(sxF, syF)
            p.lineTo(sxF + cos(a - wid) * len, syF + sin(a - wid) * len)
            p.lineTo(sxF + cos(a + wid) * len, syF + sin(a + wid) * len)
            p.close()
            shaftBrushes[i] = Brush.linearGradient(
                0f to c.copy(alpha = 0.55f), 0.45f to c.copy(alpha = 0.18f), 1f to c.copy(alpha = 0f),
                start = Offset(sxF, syF), end = Offset(sxF + cos(a) * len, syF + sin(a) * len),
            )
        }
        rimTint = ColorFilter.tint(tod.rim, BlendMode.SrcIn)
        rimA = tod.rimStrength
        ambient = if (tod.dark < 0.05f) null else ColorFilter.lighting(tod.ambientMul, Color.Black)
        beamCol = lerp(tod.glow, Color.White, 0.45f)
    }

    // --- The sky ----------------------------------------------------------------------------------------------------

    private fun DrawScope.skyLayer(l: Float, r: Float) {
        val sk = tod.sky
        drawRect(
            Brush.verticalGradient(0f to sk[0], 0.22f to sk[1], 0.45f to sk[2], 0.68f to sk[3], 0.86f to sk[4], 1f to sk[5], startY = 0f, endY = SEA_Y + 20f),
            Offset(l, 0f), Size(r - l, SEA_Y + 20f),
        )
        drawRect(Brush.verticalGradient(listOf(sk[5], tod.haze, tod.seaDeep), SEA_Y + 20f, 1080f), Offset(l, SEA_Y + 19f), Size(r - l, 1080f - SEA_Y))
        nebula(l, r)
        stars(l, r)
        sunAndMoon()
        // The horizon's glow: wide and soft, with a brighter line where the clouds meet the sky.
        soft(Brush.radialGradient(0f to tod.horizon.copy(alpha = 0.75f), 1f to tod.horizon.copy(alpha = 0f), center = Offset.Zero, radius = 1f), 960f, SEA_Y, 1400f, 230f)
        soft(Brush.radialGradient(0f to lerp(tod.horizon, Color.White, 0.4f).copy(alpha = 0.6f), 1f to tod.horizon.copy(alpha = 0f), center = Offset.Zero, radius = 1f), tod.keyX, SEA_Y - 10f, 900f, 70f)
        peaks(l, r)
    }

    /** By night and dusk, a broad band of star dust across the sky, coloured faintly by the theme. */
    private fun DrawScope.nebula(l: Float, r: Float) {
        val a = tod.stars
        if (a < 0.02f) return
        val cols = arrayOf(tod.glow, look.tint, bulbCols[1], bulbCols[3])
        for (i in 0 until 9) {
            val t = i / 8f
            val x = l - 100f + t * (r - l + 200f)
            val y = 470f - t * 330f + sin(t * 6f) * 30f
            val c = cols[i % cols.size]
            withTransform({ translate(x, y); rotate(-22f, Offset.Zero); scale(330f, 105f, Offset.Zero) }) {
                drawCircle(Brush.radialGradient(0f to c.copy(alpha = 0.3f), 0.5f to c.copy(alpha = 0.11f), 1f to c.copy(alpha = 0f), center = Offset.Zero, radius = 1f), 1f, Offset.Zero, alpha = a)
            }
        }
        // The dust itself: fine stars packed along the band.
        val rnd = java.util.Random(5)
        for (i in 0 until 900) {
            val t = rnd.nextFloat()
            val x = l - 100f + t * (r - l + 200f)
            val off = (rnd.nextFloat() + rnd.nextFloat() + rnd.nextFloat() - 1.5f) * 120f
            val y = 470f - t * 330f + sin(t * 6f) * 30f + off
            if (y > SEA_Y - 20f) continue
            drawCircle(Color.White, 0.5f + rnd.nextFloat() * 0.9f, Offset(x, y), alpha = (0.15f + rnd.nextFloat() * 0.45f) * a)
        }
    }

    private fun DrawScope.stars(l: Float, r: Float) {
        val a = tod.stars
        if (a < 0.01f) return
        val rnd = java.util.Random(42)
        for (i in 0 until 260) {
            val x = l + rnd.nextFloat() * (r - l)
            val y = 4f + rnd.nextFloat() * rnd.nextFloat() * (SEA_Y - 60f)
            val q = 0.6f + rnd.nextFloat() * rnd.nextFloat() * 2f
            val tint = if (i % 7 == 0) Color(0xFFFFE6C8) else if (i % 5 == 0) Color(0xFFD6E4FF) else Color.White
            drawCircle(tint, q, Offset(x, y), alpha = (0.3f + rnd.nextFloat() * 0.7f) * a * (1f - y / SEA_Y * 0.55f))
        }
        for (i in 0 until BRIGHT.size / 2) {
            val x = BRIGHT[i * 2]
            val y = BRIGHT[i * 2 + 1]
            soft(whiteGlow, x, y, 26f, 26f, 0.55f * a)
            withTransform({ translate(x, y); scale(11f, 11f, Offset.Zero) }) { drawPath(star4, Color.White, alpha = 0.95f * a) }
        }
    }

    private fun DrawScope.sunAndMoon() {
        if (tod.moon > 0.01f) {
            val mx = MOON_X
            val my = MOON_Y
            val m = tod.moon
            soft(Brush.radialGradient(0f to Color(0xFFFFF0D8).copy(alpha = 0.22f), 0.4f to Color(0xFFFFE9C9).copy(alpha = 0.08f), 1f to Color(0x00FFE9C9), center = Offset.Zero, radius = 1f), mx, my, 420f, 420f, m)
            soft(Brush.radialGradient(0f to Color(0xFFFFF4E0).copy(alpha = 0.5f), 1f to Color(0x00FFF4E0), center = Offset.Zero, radius = 1f), mx, my, 120f, 120f, m)
            drawCircle(Brush.radialGradient(0f to Color(0xFFFFFCF4), 0.7f to Color(0xFFFFEBCB), 1f to Color(0xFFF6D3A8), center = Offset(mx - 16f, my - 18f), radius = 72f), 58f, Offset(mx, my), alpha = m)
            // Its seas, faint, and the shade on the side away from the sun.
            drawCircle(Color(0xFFE9C79E), 12f, Offset(mx - 18f, my - 14f), alpha = 0.35f * m)
            drawCircle(Color(0xFFE9C79E), 17f, Offset(mx + 16f, my + 18f), alpha = 0.28f * m)
            drawCircle(Color(0xFFE9C79E), 7f, Offset(mx + 14f, my - 24f), alpha = 0.3f * m)
            drawCircle(Brush.radialGradient(0f to Color(0x00000000), 0.75f to Color(0x00000000), 1f to Color(0xFF8A6A8A).copy(alpha = 0.35f), center = Offset(mx - 18f, my - 14f), radius = 80f), 58f, Offset(mx, my), alpha = m)
        }
        if (tod.sun > 0.01f) {
            val sx = tod.sunX
            val sy = tod.sunY
            val c = tod.sunColor
            val a = tod.sun
            soft(Brush.radialGradient(0f to c.copy(alpha = 0.55f), 0.25f to c.copy(alpha = 0.22f), 1f to c.copy(alpha = 0f), center = Offset.Zero, radius = 1f), sx, sy, 720f, 620f, a)
            soft(Brush.radialGradient(0f to Color.White.copy(alpha = 0.9f), 0.3f to lerp(c, Color.White, 0.6f).copy(alpha = 0.45f), 1f to c.copy(alpha = 0f), center = Offset.Zero, radius = 1f), sx, sy, 190f, 190f, a)
            drawCircle(Brush.radialGradient(listOf(Color.White, lerp(c, Color.White, 0.55f)), Offset(sx, sy), 64f), 52f, Offset(sx, sy), alpha = a)
        }
    }

    /**
     * Towers of cloud rising from the sea on the horizon, far off and soft in the haze, lit on the side the light
     * comes from: they give the sky its scale.
     */
    private fun DrawScope.peaks(l: Float, r: Float) {
        for (i in 0 until TOWERS.size / 4) {
            val x = TOWERS[i * 4]
            val ht = TOWERS[i * 4 + 1]
            val wd = TOWERS[i * 4 + 2]
            val far = TOWERS[i * 4 + 3]
            cloudTower(x, SEA_Y + 30f, ht, wd, far, 50 + i)
        }
    }

    private fun DrawScope.cloudTower(x: Float, base: Float, ht: Float, wd: Float, far: Float, seed: Int) {
        val q = java.util.Random(seed.toLong())
        val p = clip
        p.reset()
        val n = 16
        val xs = FloatArray(n)
        val ys = FloatArray(n)
        val rs = FloatArray(n)
        for (i in 0 until n) {
            val f = i / (n - 1f)
            // Wide at the foot, narrowing as it climbs, the top a rounded crown leaning a little.
            val spread = wd * (0.5f - 0.32f * f)
            val rad = wd * (0.2f - 0.08f * f) * (0.75f + q.nextFloat() * 0.5f)
            xs[i] = x + (q.nextFloat() - 0.5f) * 2f * spread + f * wd * 0.12f
            ys[i] = base - f * ht + rad * 0.3f
            rs[i] = rad
            p.addOval(Rect(xs[i] - rad, ys[i] - rad * 0.9f, xs[i] + rad, ys[i] + rad * 0.9f))
        }
        val lit = lerp(lerp(tod.cloudLit, tod.sunColor, 0.25f), tod.haze, far)
        val shade = lerp(lerp(tod.cloudShade, tod.sky[3], 0.4f), tod.haze, far * 0.8f)
        drawPath(p, Brush.verticalGradient(listOf(lit, lerp(lit, shade, 0.5f), shade), base - ht - wd * 0.2f, base))
        clipPath(p) {
            val lx = if (tod.keyX > x) 1f else -1f
            val hi = lerp(lerp(tod.cloudLit, Color.White, 0.4f), tod.haze, far * 0.7f)
            for (i in 0 until n) soft(
                Brush.radialGradient(0f to hi.copy(alpha = 0.6f), 0.6f to hi.copy(alpha = 0.12f), 1f to hi.copy(alpha = 0f), center = Offset.Zero, radius = 1f),
                xs[i] + lx * rs[i] * 0.4f, ys[i] - rs[i] * 0.4f, rs[i] * 0.95f, rs[i] * 0.75f,
            )
            // The side away from the light, in shade.
            drawRect(
                Brush.horizontalGradient(if (lx > 0f) listOf(shade.copy(alpha = 0.45f), shade.copy(alpha = 0f)) else listOf(shade.copy(alpha = 0f), shade.copy(alpha = 0.45f)), x - wd * 0.6f, x + wd * 0.6f),
                Offset(x - wd, base - ht - wd), Size(wd * 2f, ht + wd * 2f),
            )
            drawRect(Brush.verticalGradient(listOf(tod.haze.copy(alpha = 0f), tod.haze.copy(alpha = 0.85f)), base - ht * 0.6f, base), Offset(x - wd, base - ht - wd), Size(wd * 2f, ht + wd * 2f))
        }
    }

    // --- The clouds ----------------------------------------------------------------------------------------------

    private fun DrawScope.farLayer(l: Float, r: Float) {
        cloudBank(l, r, SEA_Y + 8f, 18f, 40f, 11, 0.62f, 0.6f)
        island(190f, 470f, 0.92f, false, 0.28f)
        island(1760f, 486f, 0.6f, true, 0.42f)
        island(650f, 556f, 0.3f, true, 0.66f)
        cloudBank(l, r, SEA_Y + 44f, 30f, 64f, 23, 0.38f, 0.8f)
        cloudBank(l, r, SEA_Y + 92f, 44f, 92f, 31, 0.18f, 1f)
    }

    private fun DrawScope.nearLayer(l: Float, r: Float) {
        cloudBank(l, r, 760f, 66f, 140f, 47, 0.04f, 1.15f)
        cloudBank(l, r, 880f, 90f, 170f, 53, 0f, 1.25f)
    }

    /**
     * A bank of cloud tops along [y]: round puffs, the bigger ones rising higher, filled from their lit tops to their
     * shade, each puff given volume by a highlight on the side the light comes from, then sunk into the haze by
     * [hazeAmt] (more for farther banks). [size] grows the puffs' highlights for nearer banks.
     */
    private fun DrawScope.cloudBank(l: Float, r: Float, y: Float, rMin: Float, rMax: Float, seed: Int, hazeAmt: Float, size: Float) {
        val q = java.util.Random(seed.toLong())
        val p = clip
        p.reset()
        val n = ((r - l) / (rMin + rMax) * 1.8f).toInt().coerceAtLeast(8)
        val xs = FloatArray(n)
        val ys = FloatArray(n)
        val rs = FloatArray(n)
        for (i in 0 until n) {
            val rad = rMin + q.nextFloat() * q.nextFloat() * (rMax - rMin) * 1.25f
            xs[i] = l + (i + 0.5f) / n * (r - l) + (q.nextFloat() - 0.5f) * (rMin + rMax) * 0.5f
            ys[i] = y - (rad - rMin) * 0.45f + (q.nextFloat() - 0.5f) * rMin * 0.5f
            rs[i] = rad
            p.addOval(Rect(xs[i] - rad, ys[i] - rad * 0.82f, xs[i] + rad, ys[i] + rad * 0.82f))
        }
        p.addRect(Rect(l, y, r, 1080f))
        val top = y - rMax * 1.1f
        drawPath(p, Brush.verticalGradient(0f to tod.cloudLit, 0.25f to tod.cloudMid, 1f to tod.cloudShade, startY = top, endY = y + rMax * 2.2f))
        clipPath(p) {
            val lx = ((tod.keyX - 960f) / 960f).coerceIn(-1f, 1f) * 0.35f
            val hi = lerp(tod.cloudLit, Color.White, 0.35f)
            for (i in 0 until n) {
                val rad = rs[i]
                soft(
                    Brush.radialGradient(0f to hi.copy(alpha = 0.7f), 0.55f to hi.copy(alpha = 0.18f), 1f to hi.copy(alpha = 0f), center = Offset.Zero, radius = 1f),
                    xs[i] + lx * rad, ys[i] - rad * 0.45f, rad * 0.95f * size, rad * 0.7f * size,
                )
                // A little shade where each puff tucks under the next.
                soft(
                    Brush.radialGradient(0f to tod.cloudShade.copy(alpha = 0.35f), 1f to tod.cloudShade.copy(alpha = 0f), center = Offset.Zero, radius = 1f),
                    xs[i] - lx * rad * 1.6f, ys[i] + rad * 0.62f, rad * 1.1f, rad * 0.42f,
                )
            }
            // Light from below the horizon's glow and from the Beacon, warming the nearer tops.
            soft(Brush.radialGradient(0f to tod.horizon.copy(alpha = 0.35f), 1f to tod.horizon.copy(alpha = 0f), center = Offset.Zero, radius = 1f), tod.keyX, y - rMax, 700f, rMax * 1.6f)
            if (tod.lights > 0.05f) soft(accentGlow, BX, y, 520f, rMax * 1.4f, 0.4f * tod.lights)
            if (hazeAmt > 0f) drawRect(Brush.verticalGradient(listOf(tod.haze.copy(alpha = hazeAmt), tod.haze.copy(alpha = hazeAmt * 0.6f)), top, y + rMax), Offset(l, top), Size(r - l, 1080f - top))
        }
    }

    /**
     * A floating island at [x], [y], [k] its size, [far] how far into the haze: layered rock, a lit grassy top, roots
     * and crystals hanging below, a two-storey house (a top and a bottom, like Tandem) with lit windows, a tree, and a
     * thread of water falling off its edge into the clouds.
     */
    private fun DrawScope.island(x: Float, y: Float, k: Float, flip: Boolean, far: Float) {
        val lit = tod.lights
        fun fade(c: Color) = lerp(c, tod.haze, far)
        val rockTop = fade(tod.prop(0xFF4A3A86, 0xFF9C92DA))
        val rockBot = fade(tod.prop(0xFF1A143C, 0xFF5E56A6))
        val grass = fade(lerp(tod.prop(0xFF3F7F86, 0xFF8EDBB6), tod.sunColor, 0.15f))
        withTransform({ translate(x, y); scale(if (flip) -k else k, k, Offset.Zero) }) {
            // Its glow on the clouds below.
            soft(Brush.radialGradient(0f to tod.horizon.copy(alpha = 0.25f), 1f to tod.horizon.copy(alpha = 0f), center = Offset.Zero, radius = 1f), 0f, 150f, 200f, 50f)
            // The waterfall.
            drawRect(Brush.verticalGradient(listOf(fade(Color(0xFFE6F6FF)).copy(alpha = 0.8f), fade(Color(0xFFB8E4FF)).copy(alpha = 0f)), 0f, 240f), Offset(92f, -4f), Size(9f, 244f))
            soft(Brush.radialGradient(0f to Color.White.copy(alpha = 0.4f), 1f to Color.White.copy(alpha = 0f), center = Offset.Zero, radius = 1f), 96f, 230f, 40f, 16f, 1f - far)
            val rock = scratch
            rock.reset()
            rock.moveTo(-132f, 0f)
            rock.cubicTo(-120f, 40f, -90f, 64f, -60f, 84f)
            rock.cubicTo(-40f, 120f, -10f, 170f, 8f, 196f)
            rock.cubicTo(22f, 150f, 50f, 110f, 80f, 80f)
            rock.cubicTo(110f, 56f, 128f, 30f, 132f, 0f)
            rock.close()
            drawPath(rock, Brush.verticalGradient(listOf(rockTop, rockBot), 0f, 196f))
            // Strata, and the side away from the light in shade.
            for (i in 1..3) drawLine(fade(tod.prop(0xFF5C4C9C, 0xFFB4AAEE)), Offset(-120f + i * 22f, 18f + i * 22f), Offset(110f - i * 26f, 14f + i * 22f), 2f, alpha = 0.35f)
            clipPath(rock) { drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0f), Color.Black.copy(alpha = 0.28f)), 0f, 140f), Offset(0f, 0f), Size(140f, 200f)) }
            // Crystals hanging under it, glowing after dark.
            if (lit > 0.3f) for (cx in floatArrayOf(-40f, 22f)) {
                scratch.reset()
                scratch.moveTo(cx - 8f, 70f + abs(cx) * 0.2f); scratch.lineTo(cx, 112f + abs(cx) * 0.4f); scratch.lineTo(cx + 8f, 70f + abs(cx) * 0.2f); scratch.close()
                if (lit > 0.05f) soft(accentGlow, cx, 96f, 26f, 30f, lit * (1f - far))
                drawPath(scratch, fade(lerp(tod.glow, Color.White, 0.2f)), alpha = 0.7f * lit)
            }
            // The grassy top, lit along its upper edge.
            drawRoundRect(Brush.verticalGradient(listOf(grass, fade(tod.prop(0xFF2E5068, 0xFF5FB0A0))), -14f, 16f), Offset(-136f, -14f), Size(272f, 28f), CornerRadius(14f))
            drawLine(fade(lerp(tod.sunColor, Color.White, 0.4f)), Offset(-124f, -12f), Offset(124f, -12f), 2.5f, StrokeCap.Round, alpha = 0.55f)
            // The house.
            val wall = fade(tod.prop(0xFF54459A, 0xFFC4BAF4))
            drawRoundRect(fade(tod.prop(0xFF463885, 0xFFA49AE2)), Offset(-70f, -56f), Size(84f, 44f), CornerRadius(14f))
            drawRoundRect(wall, Offset(-78f, -112f), Size(100f, 54f), CornerRadius(18f))
            drawRoundRect(fade(tod.prop(0xFF7A6AC4, 0xFFE2DCFF)), Offset(-66f, -118f), Size(76f, 8f), CornerRadius(4f), alpha = 0.6f)
            if (lit > 0.05f) soft(bulbGlows[4], -28f, -84f, 90f, 60f, 0.9f * lit * (1f - far * 0.6f))
            val win = lerp(fade(Color(0xFFE9E4FF)), Color(0xFFFFE49A), lit)
            drawRoundRect(win, Offset(-64f, -102f), Size(72f, 34f), CornerRadius(10f))
            drawRoundRect(lerp(fade(Color(0xFFE9E4FF)), Color(0xFFFFB4A2), lit), Offset(-56f, -46f), Size(24f, 24f), CornerRadius(7f))
            drawRoundRect(win, Offset(-24f, -46f), Size(24f, 24f), CornerRadius(7f))
            // The tree.
            drawRoundRect(fade(tod.prop(0xFF2B2157, 0xFF6A60B4)), Offset(64f, -48f), Size(9f, 36f), CornerRadius(3f))
            drawCircle(Brush.verticalGradient(listOf(fade(lerp(tod.prop(0xFF4F8F9A, 0xFF9AE6C2), tod.sunColor, 0.15f)), fade(tod.prop(0xFF2D4F78, 0xFF5FB0A0))), -100f, -36f), 32f, Offset(68f, -70f))
            drawCircle(fade(tod.prop(0xFF2D4F78, 0xFF5FB0A0)), 20f, Offset(48f, -52f))
            if (lit > 0.05f) for (i in 0 until 3) drawCircle(bulbCols[i + 1], 3f, Offset(52f + i * 14f, -74f + (i % 2) * 14f), alpha = lit * (1f - far * 0.5f))
        }
    }

    // --- The deck ----------------------------------------------------------------------------------------------------

    private fun DrawScope.deckLayer(l: Float, r: Float) {
        deckFloor()
        rail()
        lamp(-1.06f, 0.2f)
        lamp(1.06f, 0.2f)
        planter(-0.93f, -0.17f)
        planter(0.93f, -0.17f)
        tower()
        lightStrings()
        benches()
    }

    /** The deck: a wide disc of polished stone, its side lit by a strip of the theme's light, rings inlaid round the Beacon. */
    private fun DrawScope.deckFloor() {
        val cx = BX
        // Its thickness: the side of the disc, under the rim, darker, with a lit trim.
        drawOval(Brush.verticalGradient(listOf(tod.deckEdge, lerp(tod.deckEdge, Color.Black, 0.5f)), DCY - DRY, DCY - DRY + 400f), Offset(cx - DRX, DCY - DRY + 34f), Size(DRX * 2f, DRY * 2f))
        drawOval(tod.glow, Offset(cx - DRX + 6f, DCY - DRY + 16f), Size(DRX * 2f - 12f, DRY * 2f), alpha = 0.35f + 0.4f * tod.lights, style = Stroke(3f))
        drawOval(tod.glow, Offset(cx - DRX + 6f, DCY - DRY + 16f), Size(DRX * 2f - 12f, DRY * 2f), alpha = 0.08f + 0.12f * tod.lights, style = Stroke(16f))
        clip.reset()
        clip.addOval(Rect(cx - DRX, DCY - DRY, cx + DRX, DCY + DRY))
        clipPath(clip) {
            val top = DCY - DRY
            drawRect(Brush.verticalGradient(0f to tod.deck[0], 0.3f to tod.deck[1], 1f to tod.deck[2], startY = top, endY = 1080f), Offset(cx - DRX, top), Size(DRX * 2f, 1080f - top))
            // The sky mirrored in the polish: the horizon's glow along the far edge, the light's own streak.
            drawRect(Brush.verticalGradient(listOf(tod.horizon.copy(alpha = 0.55f), tod.horizon.copy(alpha = 0.12f), tod.horizon.copy(alpha = 0f)), top, top + 260f), Offset(cx - DRX, top), Size(DRX * 2f, 260f))
            soft(Brush.radialGradient(0f to tod.sunColor.copy(alpha = 0.35f), 1f to tod.sunColor.copy(alpha = 0f), center = Offset.Zero, radius = 1f), tod.keyX, top + 70f, 90f, 260f, max(tod.sun, tod.moon * 0.6f))
            // The Beacon's light: round the dais and mirrored down the deck.
            soft(accentGlow, BX, DAIS_Y, 560f, 170f, 0.55f + 0.35f * tod.lights)
            soft(accentGlow, BX, DAIS_Y + 150f, 70f, 230f, 0.5f * (0.4f + 0.6f * tod.lights))
            // Rings of light inlaid round the Beacon, and the seams between the stones.
            val ring = lerp(tod.glow, Color.White, 0.2f)
            for (i in 0 until 4) {
                val rx = 320f + i * 260f
                val ry = rx * 0.25f
                drawOval(ring, Offset(BX - rx, DAIS_Y + 10f - ry), Size(rx * 2f, ry * 2f), alpha = (0.16f - i * 0.025f) * (0.5f + 0.5f * tod.lights), style = Stroke(2.5f))
                drawOval(ring, Offset(BX - rx, DAIS_Y + 10f - ry), Size(rx * 2f, ry * 2f), alpha = (0.05f - i * 0.008f) * (0.5f + 0.5f * tod.lights), style = Stroke(12f))
            }
            for (i in 0 until 28) {
                val a = (i * (360f / 28f) + 6f) * PI.toFloat() / 180f
                drawLine(Color.White, Offset(BX + cos(a) * 320f, DAIS_Y + 10f + sin(a) * 80f), Offset(BX + cos(a) * 1700f, DAIS_Y + 10f + sin(a) * 425f), 1.5f, alpha = 0.035f)
            }
            // The lamps' pools.
            if (tod.lights > 0.05f) {
                for (side in SIDES) soft(bulbGlows[4], gx(side * 1.06f, 0.2f) + side * -40f, gy(0.2f) + 10f, 340f, 90f, tod.lights)
            }
            // Darker towards the near corners, so the eye goes to the middle.
            soft(Brush.radialGradient(0f to Color.Transparent, 0.55f to Color.Transparent, 1f to tod.deck[2].copy(alpha = 0.85f), center = Offset.Zero, radius = 1f), BX, DAIS_Y, 1250f, 520f)
        }
        // The rim: its edge catching the sky.
        drawOval(
            Brush.horizontalGradient(0f to tod.rimEdge.copy(alpha = 0.2f), 0.5f to tod.rimEdge, 1f to tod.rimEdge.copy(alpha = 0.2f), startX = BX - DRX, endX = BX + DRX),
            Offset(BX - DRX, DCY - DRY), Size(DRX * 2f, DRY * 2f), style = Stroke(3f),
        )
    }

    /** A glass rail round the back of the deck: posts with little lights, a pane, and a lit top bar. */
    private fun DrawScope.rail() {
        val lit = tod.lights
        scratch.reset()
        var first = true
        var x = BX - 1010f
        while (x <= BX + 1010f) {
            val y = rimY(x) - 30f
            if (first) scratch.moveTo(x, y) else scratch.lineTo(x, y)
            first = false
            x += 20f
        }
        // The pane, very faint, and the bar.
        x = BX + 1010f
        while (x >= BX - 1010f) {
            scratch.lineTo(x, rimY(x))
            x -= 20f
        }
        scratch.close()
        drawPath(scratch, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.02f)), DCY - DRY - 30f, DCY - DRY + 200f))
        x = BX - 1000f
        while (x <= BX + 1000f) {
            val y = rimY(x)
            if (abs(x - BX) > 30f) {
                drawRoundRect(tod.prop(0xFF3A2C6E, 0xFF8E84D2), Offset(x - 2.5f, y - 30f), Size(5f, 30f), CornerRadius(2.5f))
                if (lit > 0.05f) soft(bulbGlows[4], x, y - 33f, 20f, 20f, lit)
                drawCircle(lerp(Color(0xFFFFF8E6), bulbCols[4], lit * 0.6f), 4f, Offset(x, y - 33f))
            }
            x += 125f
        }
        scratch.reset()
        x = BX - 1010f
        first = true
        while (x <= BX + 1010f) {
            val y = rimY(x) - 30f
            if (first) scratch.moveTo(x, y) else scratch.lineTo(x, y)
            first = false
            x += 20f
        }
        drawPath(scratch, lerp(tod.rimEdge, Color.White, 0.2f), alpha = 0.5f, style = Stroke(2f))
    }

    /** Where the deck's rim is at [x], on its far side. */
    private fun rimY(x: Float): Float {
        val q = (x - BX) / DRX
        return DCY - DRY * sqrt(max(0f, 1f - q * q))
    }

    /**
     * The Beacon: a stepped dais at the back of the walk, a slender tower ringed with light, a balcony, and the lantern:
     * Pip's two screens, its face lit live ([beacon]).
     */
    private fun DrawScope.tower() {
        val k = LK
        // The dais: two round steps with a ring of light.
        for (step in 0..1) {
            val rx = if (step == 0) 250f else 170f
            val ry = rx * 0.23f
            val y = DAIS_Y - step * 22f
            drawOval(tod.prop(0xFF1A143C, 0xFF7068B8), Offset(BX - rx, y - ry + 18f), Size(rx * 2f, ry * 2f))
            drawRect(tod.prop(0xFF1A143C, 0xFF7068B8), Offset(BX - rx, y), Size(rx * 2f, 18f))
            drawOval(Brush.verticalGradient(listOf(tod.prop(0xFF5A4AA0, 0xFFD2CAFF), tod.prop(0xFF2E2462, 0xFF9C92DA)), y - ry, y + ry), Offset(BX - rx, y - ry), Size(rx * 2f, ry * 2f))
            drawOval(tod.glow, Offset(BX - rx * 0.82f, y - ry * 0.82f), Size(rx * 1.64f, ry * 1.64f), alpha = 0.4f + 0.4f * tod.lights, style = Stroke(2.5f))
        }
        val baseY = DAIS_Y - 30f
        val topY = LY + 150f * k / 1.3f
        // The tower, tapering, lit on the side the light comes from.
        val litLeft = tod.keyX < BX
        scratch.reset()
        scratch.moveTo(BX - 50f, baseY); scratch.lineTo(BX - 26f, topY); scratch.lineTo(BX + 26f, topY); scratch.lineTo(BX + 50f, baseY); scratch.close()
        val lightC = tod.prop(0xFF6A5AB8, 0xFFDCD4FF)
        val darkC = tod.prop(0xFF20193F, 0xFF7A70C4)
        drawPath(scratch, Brush.horizontalGradient(if (litLeft) listOf(lightC, darkC) else listOf(darkC, lightC), BX - 50f, BX + 50f))
        // A thin line of the Beacon's light running up its middle, and bands round it.
        drawLine(tod.glow, Offset(BX, baseY - 10f), Offset(BX, topY + 8f), 3f, alpha = 0.5f + 0.3f * tod.lights)
        for (i in 0 until 3) {
            val y = baseY - 50f - i * (baseY - topY - 70f) / 2.4f
            val half = 50f - (baseY - y) / (baseY - topY) * 24f + 4f
            soft(accentGlow, BX, y, half * 2.2f, 18f, 0.6f + 0.3f * tod.lights)
            drawOval(lerp(tod.glow, Color.White, 0.35f), Offset(BX - half, y - 2.5f), Size(half * 2f, 5f), alpha = 0.85f)
        }
        // The balcony under the lantern.
        val by = topY + 4f
        drawOval(tod.prop(0xFF2E2462, 0xFF9C92DA), Offset(BX - 96f, by - 6f), Size(192f, 30f))
        drawOval(Brush.verticalGradient(listOf(tod.prop(0xFF6A5AB8, 0xFFE2DCFF), tod.prop(0xFF3A2C6E, 0xFFAEA4E6)), by - 14f, by + 10f), Offset(BX - 96f, by - 14f), Size(192f, 26f))
        drawOval(tod.glow, Offset(BX - 90f, by - 11f), Size(180f, 20f), alpha = 0.5f, style = Stroke(2f))
        // The lantern's halo.
        soft(accentGlow, BX, LY + 30f, 420f, 380f, 0.75f)
        soft(accentGlow, BX, LY + 20f, 190f, 150f, 0.9f)
        withTransform({ translate(BX, LY); scale(k, k, Offset.Zero) }) {
            // The bottom screen, with Tandem's pad on it.
            drawRoundRect(shellBrush(lerp(bulbCols[3], Color(0xFF8FD3FF), 0.5f), 48f, 110f), Offset(-66f, 48f), Size(132f, 62f), CornerRadius(22f))
            drawRoundRect(Color(0xFF10101C), Offset(-52f, 59f), Size(104f, 40f), CornerRadius(13f))
            soft(bulbGlows[2], 0f, 79f, 34f, 20f, 1f)
            drawRoundRect(bulbCols[2], Offset(-34f, 76f), Size(20f, 7f), CornerRadius(2.5f))
            drawRoundRect(bulbCols[2], Offset(-27.5f, 69.5f), Size(7f, 20f), CornerRadius(2.5f))
            drawCircle(bulbCols[1], 5.5f, Offset(16f, 74f))
            drawCircle(bulbCols[4], 5.5f, Offset(30f, 84f))
            // The hinge.
            drawRoundRect(lerp(tod.glow, Color.White, 0.3f), Offset(-24f, 32f), Size(48f, 20f), CornerRadius(9f))
            // The top screen; its face is live.
            drawRoundRect(shellBrush(tod.glow, -50f, 38f), Offset(-82f, -50f), Size(164f, 88f), CornerRadius(28f))
            drawLine(Color.White, Offset(-66f, -42f), Offset(-74f, -22f), 5f, StrokeCap.Round, alpha = 0.5f)
            drawRoundRect(Color(0xFF0B0A12), Offset(-68f, -37f), Size(136f, 62f), CornerRadius(17f))
            drawRoundRect(Color.White.copy(alpha = 0.06f), Offset(-64f, -33f), Size(60f, 22f), CornerRadius(10f))
        }
    }

    /** A lamp post on the deck at ground [x], [z]: a slim post, a hooked arm and a lantern of two stacked screens. */
    private fun DrawScope.lamp(x: Float, z: Float) {
        val lit = tod.lights
        val k = scale(z) * 1.25f
        val px = gx(x, z)
        val py = gy(z)
        val side = if (x < 0f) 1f else -1f
        withTransform({ translate(px, py); scale(k, k, Offset.Zero) }) {
            soft(shadowBrush, 0f, 4f, 46f, 10f)
            val postL = tod.prop(0xFF6A5AB8, 0xFFDCD4FF)
            val postD = tod.prop(0xFF20193F, 0xFF7A70C4)
            drawRoundRect(Brush.horizontalGradient(listOf(postL, postD), -8f, 8f), Offset(-8f, -330f), Size(16f, 332f), CornerRadius(8f))
            drawRoundRect(tod.prop(0xFF3A2C6E, 0xFF8E84D2), Offset(-24f, -14f), Size(48f, 18f), CornerRadius(8f))
            // The arm, curling over towards the middle of the deck.
            scratch.reset()
            scratch.moveTo(0f, -322f); scratch.cubicTo(0f, -372f, side * 70f, -378f, side * 74f, -330f)
            drawPath(scratch, postL, style = Stroke(7f, cap = StrokeCap.Round))
            val lx = side * 74f
            if (lit > 0.05f) {
                soft(bulbGlows[4], lx, -280f, 170f, 150f, lit)
                soft(bulbGlows[4], lx, -280f, 60f, 60f, lit)
            }
            drawRoundRect(Brush.verticalGradient(listOf(lerp(Color(0xFFFFFDF6), Color(0xFFFFF6D6), lit), lerp(Color(0xFFF2ECFF), lerp(bulbCols[4], Color(0xFFFFD98A), 0.5f), lit)), -318f, -282f), Offset(lx - 30f, -320f), Size(60f, 38f), CornerRadius(13f))
            drawRoundRect(Brush.verticalGradient(listOf(lerp(Color(0xFFFFF4F0), Color(0xFFFFD9CF), lit), lerp(Color(0xFFF2E4F0), lerp(bulbCols[1], Color(0xFFFFA893), 0.5f), lit)), -276f, -246f), Offset(lx - 24f, -276f), Size(48f, 30f), CornerRadius(11f))
            drawRoundRect(lerp(tod.glow, Color.White, 0.3f), Offset(lx - 9f, -283f), Size(18f, 8f), CornerRadius(4f))
        }
    }

    /** Where the top of the lamp at ground [x], [z] hangs its lantern, in frame units, into [out]. */
    private fun lampTop(x: Float, z: Float, out: FloatArray) {
        val k = scale(z) * 1.25f
        out[0] = gx(x, z) + (if (x < 0f) 1f else -1f) * 74f * k
        out[1] = gy(z) - 330f * k
    }

    /** A planter of glowing sprouts at ground [x], [z]. */
    private fun DrawScope.planter(x: Float, z: Float) {
        val k = scale(z) * 1.1f
        withTransform({ translate(gx(x, z), gy(z)); scale(k, k, Offset.Zero) }) {
            soft(shadowBrush, 0f, 4f, 62f, 10f)
            val stem = lerp(bulbCols[0], Color(0xFF6FCF9F), 0.5f)
            for (i in 0 until 5) {
                val dx = -40f + i * 20f
                val ex = dx + if (i % 2 == 1) 12f else -10f
                val ey = -88f - (i % 2) * 22f - (if (i == 2) 14f else 0f)
                scratch.reset()
                scratch.moveTo(dx, -40f); scratch.quadraticTo(dx - 4f, -70f - (i % 2) * 14f, ex, ey)
                drawPath(scratch, stem, style = Stroke(5f, cap = StrokeCap.Round))
                val c = SPROUTS[i]
                soft(bulbGlows[c], ex, ey - 4f, 26f, 26f, 0.4f + 0.6f * tod.lights)
                drawCircle(bulbCols[c], 8f, Offset(ex, ey - 4f))
            }
            drawRoundRect(Brush.verticalGradient(listOf(tod.prop(0xFF5B4AA0, 0xFFC4BAF4), tod.prop(0xFF2B2157, 0xFF7A70C4)), -40f, 4f), Offset(-56f, -40f), Size(112f, 44f), CornerRadius(18f))
            drawRoundRect(tod.prop(0xFF7566C2, 0xFFE2DCFF), Offset(-56f, -40f), Size(112f, 12f), CornerRadius(6f))
        }
    }

    private val lampAt = FloatArray(2)

    /** Strings of coloured lights from the lamps to the tower, and from the sky's corners to the lamps. */
    private fun DrawScope.lightStrings() {
        for (side in SIDES) {
            lampTop(side * 1.06f, 0.2f, lampAt)
            val lx = lampAt[0]
            val ly = lampAt[1] + 12f
            string(lx, ly, BX + side * 30f, LY + 168f, 120f, 13, if (side < 0f) 0 else 2)
        }
    }

    private fun DrawScope.string(x0: Float, y0: Float, x1: Float, y1: Float, sag: Float, n: Int, shift: Int) {
        val lit = tod.lights
        val cx = (x0 + x1) / 2f
        val cy = (y0 + y1) / 2f + sag
        scratch.reset()
        scratch.moveTo(x0, y0); scratch.quadraticTo(cx, cy, x1, y1)
        drawPath(scratch, tod.prop(0xFF0E0B20, 0xFF5A5296), alpha = 0.7f, style = Stroke(2.5f))
        for (i in 1 until n) {
            val t = i / n.toFloat()
            val x = (1 - t) * (1 - t) * x0 + 2 * (1 - t) * t * cx + t * t * x1
            val y = (1 - t) * (1 - t) * y0 + 2 * (1 - t) * t * cy + t * t * y1
            val c = (i + shift) % 5
            if (lit > 0.05f) soft(bulbGlows[c], x, y + 9f, 24f, 24f, lit)
            drawRoundRect(lerp(lerp(bulbCols[c], Color.White, 0.55f), bulbCols[c], lit), Offset(x - 5f, y + 2f), Size(10f, 14f), CornerRadius(5f))
        }
    }

    /**
     * A chunky cushioned bench behind each pair of [PlazaWorld.SEATS], where Duos settle a while: a padded back, a solid
     * base and a soft seat cushion, lit from above.
     */
    private fun DrawScope.benches() {
        val seats = PlazaWorld.SEATS
        for (pair in 0 until seats.size / 4) {
            val z = seats[pair * 4 + 1]
            val k = scale(z)
            val a = gx(seats[pair * 4], z)
            val b = gx(seats[pair * 4 + 2], z)
            val x0 = min(a, b) - 46f * k
            val x1 = max(a, b) + 46f * k
            val y = gy(z)
            val top = y - 26f * k
            soft(shadowBrush, (x0 + x1) / 2f, y + 2f, (x1 - x0) * 0.58f, 11f * k)
            val deep = tod.prop(0xFF2B2157, 0xFF7A70C4)
            val mid = tod.prop(0xFF5B4AA0, 0xFFB4AAEE)
            val back = top - 84f * k
            val light = tod.prop(0xFF8576D0, 0xFFE4DCFF)
            drawRoundRect(Brush.verticalGradient(listOf(light, mid, deep), back, top), Offset(x0 + 8f * k, back), Size(x1 - x0 - 16f * k, 74f * k), CornerRadius(30f * k))
            drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(x0 + 30f * k, back + 8f * k), Size(x1 - x0 - 60f * k, 6f * k), CornerRadius(3f * k))
            for (f in floatArrayOf(0.33f, 0.67f)) drawCircle(deep, 4f * k, Offset(x0 + (x1 - x0) * f, back + 36f * k))
            drawRoundRect(Brush.verticalGradient(listOf(deep, tod.prop(0xFF16112F, 0xFF6158A8)), top, y), Offset(x0 + 6f * k, top - 4f * k), Size(x1 - x0 - 12f * k, y - top + 4f * k), CornerRadius(12f * k))
            drawRoundRect(Brush.verticalGradient(listOf(tod.prop(0xFF7566C2, 0xFFD6CEFF), tod.prop(0xFF3A2C6E, 0xFF9A8FDA)), top - 22f * k, top + 8f * k), Offset(x0, top - 22f * k), Size(x1 - x0, 30f * k), CornerRadius(15f * k))
            drawRoundRect(Color.White.copy(alpha = 0.22f), Offset(x0 + 14f * k, top - 18f * k), Size(x1 - x0 - 28f * k, 5f * k), CornerRadius(2.5f * k))
            // The Beacon's light catching the edge that faces it.
            val edgeX = if (x0 > BX) x0 + 2f * k else x1 - 2f * k
            drawLine(tod.glow, Offset(edgeX, back + 14f * k), Offset(edgeX, top + 2f * k), 2.5f * k, StrokeCap.Round, alpha = 0.3f + 0.4f * tod.lights)
        }
    }

    // --- What moves ------------------------------------------------------------------------------------------------

    /** Long shafts of light fanning from the light of the hour, breathing slowly. */
    private fun DrawScope.shafts(t: Float, still: Boolean) {
        if (shaftA < 0.01f) return
        for (i in 0 until SHAFTS) {
            val b = shaftBrushes[i] ?: continue
            val breathe = if (still) 0.8f else 0.55f + 0.45f * sin(t * (0.21f + i * 0.037f) + i * 1.9f)
            drawPath(shaftPaths[i], b, alpha = shaftA * breathe, blendMode = BlendMode.Plus)
        }
    }

    /** The Beacon's face (it blinks now and then), its two sweeping beams, its pulse and, while Bump is on, its rings. */
    private fun DrawScope.beacon(t: Float, still: Boolean) {
        val bx = BX
        val by = LY + 8f
        val k = LK
        // The two beams, turning: each sweeps out to one side and back as the lantern turns.
        val turn = if (still) 0.9f else t * 0.55f
        for (i in 0..1) {
            val a = turn + i * PI.toFloat()
            val reach = sin(a)
            val face = cos(a)
            val len = 1100f * abs(reach)
            if (len > 20f) withTransform({ translate(bx, by); scale(if (reach < 0f) -len else len, 1f, Offset.Zero) }) {
                beam.reset()
                beam.moveTo(0f, -10f); beam.lineTo(1f, -90f - 40f * abs(face)); beam.lineTo(1f, 70f + 30f * abs(face)); beam.lineTo(0f, 10f); beam.close()
                drawPath(beam, beamBrush, alpha = 0.3f * (0.4f + 0.6f * tod.lights) * (0.5f + 0.5f * abs(reach)), colorFilter = null, blendMode = BlendMode.Plus)
            }
            // Facing us, the lantern flares.
            if (face > 0.6f) soft(whiteGlow, bx, by, 260f * face, 200f * face, (face - 0.6f) * 1.6f * (0.4f + 0.6f * tod.lights))
        }
        val pulse = if (still) 0.5f else 0.5f + 0.5f * sin(t * 1.4f)
        soft(accentGlow, bx, by, 210f + 30f * pulse, 170f + 24f * pulse, 0.35f + 0.25f * pulse)
        val ring = lerp(tod.glow, Color.White, 0.4f)
        if (bumping) {
            if (still) {
                for (i in 0 until 3) drawCircle(ring, RINGS[i], Offset(bx, by), alpha = RING_A[i], style = Stroke(3f - i * 0.7f))
            } else for (i in 0 until 3) {
                val p = ((t / 3.6f) + i / 3f) % 1f
                val rad = 140f + p * 300f
                val a = 0.55f * (1f - p) * (1f - p)
                drawCircle(ring, rad, Offset(bx, by), alpha = a, style = Stroke(3.2f - 1.8f * p))
            }
        } else {
            drawCircle(ring, 150f, Offset(bx, by), alpha = 0.16f, style = Stroke(2f))
        }
        // The face: two round eyes, a smile, cheeks, glowing on the glass.
        val blink = if (still) 0f else ((t % 4.7f) - 4.5f).let { if (it in 0f..0.2f) 1f - abs(it - 0.1f) / 0.1f else 0f }
        val glowC = Color(0xFFF6F3FF)
        withTransform({ translate(bx, LY); scale(k, k, Offset.Zero) }) {
            val fy = -11f
            for (sx in SIDES) {
                val x = sx * 32f
                soft(whiteGlow, x, fy, 20f, 18f, 0.4f)
                drawOval(bulbCols[1], Offset(x + sx * 16f - 8f, fy + 6f), Size(16f, 11f), alpha = 0.8f)
                if (blink > 0.5f) {
                    drawLine(glowC, Offset(x - 9f, fy), Offset(x + 9f, fy), 4.6f, StrokeCap.Round)
                } else {
                    drawCircle(glowC, 11f, Offset(x, fy))
                    drawCircle(Color(0xFF0B0A12), 5.2f, Offset(x + 2.3f, fy - 1.7f))
                    drawCircle(glowC, 2.4f, Offset(x + 4.6f, fy - 4.4f))
                }
            }
            scratch.reset()
            scratch.moveTo(-8.4f, fy + 16f); scratch.quadraticTo(0f, fy + 25f, 8.4f, fy + 16f)
            drawPath(scratch, glowC, style = Stroke(3.9f, cap = StrokeCap.Round))
        }
    }

    /** The light strings shimmering: a soft brightening running along each. */
    private fun DrawScope.shimmer(t: Float, still: Boolean) {
        val lit = tod.lights
        if (lit < 0.2f || still) return
        for (side in SIDES) {
            lampTop(side * 1.06f, 0.2f, lampAt)
            val x0 = lampAt[0]
            val y0 = lampAt[1] + 12f
            val x1 = BX + side * 30f
            val y1 = LY + 168f
            val cx = (x0 + x1) / 2f
            val cy = (y0 + y1) / 2f + 120f
            for (i in 1 until 13) {
                val tt = i / 13f
                val a = sin(t * 1.7f - i * 0.55f + side * 1.3f)
                if (a < 0.6f) continue
                val x = (1 - tt) * (1 - tt) * x0 + 2 * (1 - tt) * tt * cx + tt * tt * x1
                val y = (1 - tt) * (1 - tt) * y0 + 2 * (1 - tt) * tt * cy + tt * tt * y1
                soft(bulbGlows[(i + if (side < 0f) 0 else 2) % 5], x, y + 9f, 34f, 34f, (a - 0.6f) * 2.5f * lit)
            }
        }
    }

    /** A few stars that twinkle. */
    private fun DrawScope.twinkles(t: Float, still: Boolean) {
        val a = tod.stars
        if (a < 0.05f) return
        for (i in 0 until TWINKLES.size / 2) {
            val x = TWINKLES[i * 2]
            val y = TWINKLES[i * 2 + 1] + SKY_TOP
            val tw = if (still) 0.6f else (0.5f + 0.5f * sin(t * (1.3f + (i % 4) * 0.4f) + i * 2.3f)).let { it * it }
            soft(whiteGlow, x, y, 9f + 8f * tw, 9f + 8f * tw, a * tw)
            drawCircle(Color.White, 1.2f + 1.2f * tw, Offset(x, y), alpha = a * (0.4f + 0.6f * tw))
        }
    }

    /** Now and then, a star shoots across the sky. */
    private fun DrawScope.shootingStar(t: Float, still: Boolean) {
        if (still || tod.stars < 0.3f) return
        val period = 11f
        val n = floor(t / period)
        val p = (t - n * period) / 1.1f
        if (p > 1f) return
        val k = (n.toLong() * 2654435761L) and 0xffffffL
        val x0 = 300f + (k and 0x3ff) / 1023f * 1300f
        val y0 = SKY_TOP + 40f + ((k ushr 10) and 0xff) / 255f * 140f
        val dir = if (k and 1L == 0L) 1f else -1f
        val ang = 0.42f + ((k ushr 18) and 0x3f) / 63f * 0.3f
        val dist = 420f * p
        val hx = x0 + dir * cos(ang) * dist
        val hy = y0 + sin(ang) * dist
        val fade = sin(p * PI.toFloat())
        withTransform({ translate(hx, hy); rotate((if (dir > 0f) ang else PI.toFloat() - ang) * 180f / PI.toFloat(), Offset.Zero); scale(200f, 1f, Offset.Zero) }) {
            drawRect(streak, Offset(-1f, -1.3f), Size(1f, 2.6f), alpha = fade * tod.stars)
        }
        soft(whiteGlow, hx, hy, 14f, 14f, fade * tod.stars)
    }

    /** Motes of light: fireflies after dark, drifting pollen by day; the nearer ones bigger and softer. */
    private fun DrawScope.motes(t: Float, still: Boolean, front: Boolean) {
        val day = 1f - tod.lights
        val from = if (front) MOTES / 2 else 0
        val to = if (front) MOTES else MOTES / 2
        for (i in from until to) {
            val bx = MOTE[i * 3]
            val by = MOTE[i * 3 + 1]
            val sp = MOTE[i * 3 + 2]
            val rise = if (still) 0f else (t * sp) % 520f
            val y = by - rise
            val x = bx + (if (still) 0f else sin(t * 0.6f + i) * 24f)
            val fadeIn = ((rise) / 80f).coerceIn(0f, 1f) * ((520f - rise) / 120f).coerceIn(0f, 1f)
            val blink = if (still) 0.8f else 0.55f + 0.45f * sin(t * (1.5f + i % 3) + i * 1.3f)
            val big = if (front) 2.2f else 1f
            val a = fadeIn * blink * (0.85f * tod.lights + 0.4f * day)
            if (a < 0.02f) continue
            val glowB = if (day > 0.6f) whiteGlow else bulbGlows[i % 5]
            soft(glowB, x, y, 16f * big, 16f * big, a * (if (front) 0.6f else 1f))
            drawCircle(if (day > 0.6f) Color.White else lerp(bulbCols[i % 5], Color.White, 0.5f), 2.2f * big, Offset(x, y), alpha = a * (if (front) 0.5f else 0.95f))
        }
    }

    /** Every Duo met is a star, joined in the order met; the highlighted one is larger, ringed. */
    private fun DrawScope.constellation(t: Float, still: Boolean) {
        val n = starCount
        if (n == 0) return
        val vis = 0.45f + 0.55f * max(tod.stars, tod.lights)
        val p0 = STAR_XY
        val linked = min(n, ANCHORS.size / 2)
        if (linked > 1) {
            scratch.reset()
            for (i in 0 until linked) {
                val x = ANCHORS[i * 2]
                val y = ANCHORS[i * 2 + 1] + SKY_TOP
                if (i == 0) scratch.moveTo(x, y) else scratch.lineTo(x, y)
            }
            drawPath(scratch, Color.White, alpha = 0.24f * vis, style = Stroke(1.6f, pathEffect = dash))
        }
        for (i in 0 until n) {
            starAtFrame(i, p0)
            val x = p0[0]
            val y = p0[1]
            val c = starColors[i] ?: Color.White
            val tw = if (still) 0.85f else 0.7f + 0.3f * sin(t * (1.1f + (i % 5) * 0.27f) + i * 1.7f)
            if (i == starFocus) {
                soft(whiteGlow, x, y, 38f, 38f, 0.7f)
                drawCircle(c, 15f, Offset(x, y), alpha = 0.55f, style = Stroke(1.6f))
                val pulse = if (still) 0f else (t * 0.6f) % 1f
                drawCircle(c, 22f + pulse * 12f, Offset(x, y), alpha = 0.32f * (1f - pulse), style = Stroke(1.2f))
                withTransform({ translate(x, y); scale(12f, 12f, Offset.Zero) }) { drawPath(star4, Color.White) }
                drawCircle(c, 3.4f, Offset(x, y))
            } else {
                soft(whiteGlow, x, y, 15f, 15f, 0.4f * tw * vis)
                drawCircle(c, 3.6f, Offset(x, y), alpha = vis)
                drawCircle(Color.White, 1.6f, Offset(x, y), alpha = tw * vis)
            }
        }
    }

    // --- The crowd ---------------------------------------------------------------------------------------------------

    private var frameId = 0L

    private fun DrawScope.people(world: PlazaWorld, t: Float, still: Boolean) {
        frameId++
        val list = world.walkers
        val beaconX = ox + BX * s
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
            val shown = wk.shown.coerceIn(0f, 1f)
            val sprite = DuoSprites.of(wk.spec, p, px, frameId)
            // Its reflection in the polished deck, then the soft spot it stands on.
            if (sprite != null) withTransform({ translate(fx, fy + 6f * px + lift * 0.5f); scale(px, -0.9f * px, Offset.Zero) }) {
                drawDuoSprite(r, p, sprite, alpha = REFLECT * tod.reflect * shown, filter = ambient)
            }
            val sh = 1f - (wk.hop * 4f).coerceIn(0f, 0.45f)
            withTransform({ translate(fx, fy + 2f * px); scale(r.bw * 0.5f * r.sz * px * sh, 12f * px * sh, Offset.Zero) }) { drawCircle(shadowBrush, 1f, Offset.Zero, alpha = shown) }
            if (wk.focused) focusRing(fx, fy + 2f * px, px, t, still)
            withTransform({ translate(fx, fy - lift); scale(px, px, Offset.Zero) }) {
                if (sprite != null) {
                    // A rim of the Beacon's light on the side facing it: the Duo drawn in the light's colour, nudged
                    // towards the Beacon and up, peeking out round its edge.
                    val dx = ((beaconX - fx) / (w * 0.35f)).coerceIn(-1f, 1f)
                    if (rimA > 0.01f) withTransform({ translate(dx * 4.5f, -3f) }) {
                        drawDuoSprite(r, p, sprite, alpha = rimA * shown * (0.55f + 0.45f * (1f - z * 0.5f)), filter = rimTint)
                    }
                    drawDuoSprite(r, p, sprite, alpha = shown, filter = ambient)
                } else drawDuo(r, p, shadow = false)
            }
        }
    }

    /** The highlight on the deck: a pink pool, a bright ring and a fainter one outside it, gently breathing. */
    private fun DrawScope.focusRing(x: Float, y: Float, px: Float, t: Float, still: Boolean) {
        val pulse = if (still) 0.5f else 0.5f + 0.5f * sin(t * 3.2f)
        withTransform({ translate(x, y); scale(118f * px, 26f * px, Offset.Zero) }) { drawCircle(pinkGlow, 1f, Offset.Zero, alpha = 0.85f) }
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
        const val S_FAR = 0.62f

        /** Where the walk's lines meet, and where its front is, down the frame. */
        private const val VANISH = 470f
        private const val FRONT = 952f

        /** How far across the frame the walk reaches at its front, either side of the middle. */
        private const val X_SPAN = 880f

        /** Frame pixels to a Duo unit at the front of the walk. */
        const val DUO_PX = 0.9f

        /** Where the sky starts below the top bar, and where it meets the clouds. */
        private const val SKY_TOP = 120f
        private const val SEA_Y = 600f

        /** The cloud layers' bands, and how far past each side of the screen they reach. */
        private const val FAR_TOP = 320f
        private const val FAR_BOT = 860f
        private const val NEAR_TOP = 540f
        private const val NEAR_BOT = 1080f
        private const val PAD = 70f

        /** The Beacon: its lantern's middle, the lantern's scale and the dais it stands on. */
        private const val BX = 960f
        private const val LY = 330f
        private const val LK = 1.3f
        private val DAIS_Y = VANISH + (FRONT - VANISH) * S_FAR

        /** The deck's disc: its middle and radii (its far rim at 660). */
        private const val DCY = 1104f
        private const val DRX = 1150f
        private const val DRY = 444f

        private const val MOON_X = 1540f
        private const val MOON_Y = 300f

        /** How strongly the deck mirrors the Duos. */
        private const val REFLECT = 0.13f

        /** The most stars the constellation keeps. */
        const val MAX_STARS = 120

        private const val SHAFTS = 7
        private const val MOTES = 28

        private val SIDES = floatArrayOf(-1f, 1f)
        private val SPROUTS = intArrayOf(0, 4, 1, 3, 2)
        private val RINGS = floatArrayOf(150f, 240f, 340f)
        private val RING_A = floatArrayOf(0.5f, 0.28f, 0.13f)
        private val BRIGHT = floatArrayOf(220f, 210f, 1240f, 180f, 700f, 160f, 1760f, 380f, 450f, 330f, 1380f, 420f)
        /** Cloud towers on the horizon: x, height, width, how far into the haze. */
        private val TOWERS = floatArrayOf(150f, 230f, 300f, 0.45f, 540f, 140f, 200f, 0.6f, 1590f, 170f, 220f, 0.55f, 1830f, 290f, 330f, 0.4f, -120f, 180f, 260f, 0.5f)
        private val TWINKLES = floatArrayOf(
            90f, 60f, 330f, 140f, 520f, 30f, 610f, 250f, 1010f, 10f, 1180f, 200f, 1290f, 30f, 1460f, 110f,
            1660f, 40f, 1840f, 150f, 150f, 300f, 760f, 300f, 1110f, 300f, 1700f, 290f, 420f, 380f, 1530f, 380f,
        )
        private val STAR_XY = FloatArray(2)

        /** Motes: x, starting y and how fast each rises, in frame units. */
        private val MOTE = FloatArray(MOTES * 3).also {
            val r = java.util.Random(3)
            for (i in 0 until MOTES) {
                it[i * 3] = 60f + r.nextFloat() * 1800f
                it[i * 3 + 1] = (if (i < MOTES / 2) 760f else 900f) + r.nextFloat() * 300f
                it[i * 3 + 2] = 9f + r.nextFloat() * 16f
            }
        }

        /**
         * Where the constellation's stars go, in the order met (y below the bar): a path winding out from the middle of
         * the sky across both halves, clear of the header's pills, the moon and the Beacon's lantern.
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

/** A soft glow of [b] (a radial brush at the origin, radius 1) round [x], [y]. */
internal fun DrawScope.soft(b: Brush, x: Float, y: Float, rx: Float, ry: Float, alpha: Float = 1f) {
    withTransform({ translate(x, y); scale(rx, ry, Offset.Zero) }) { drawCircle(b, 1f, Offset.Zero, alpha = alpha.coerceIn(0f, 1f)) }
}

/**
 * The bottom screen's half of the Dock, behind the Plaza's cards: the underside of the deck above, its rim of light and
 * the Beacon's light spilling over its edge, and the sea of clouds far below, in the same light as the top screen.
 * Baked per size, hour and theme; only motes and the light's breathing move.
 */
class PlazaUnderPainter {
    private var w = 0f
    private var h = 0f
    private var img: ImageBitmap? = null
    private val bakeScope = CanvasDrawScope()
    private var bakedKey = Long.MIN_VALUE
    private val tod = TimeOfDay()
    private var glowB: Brush = Brush.radialGradient(listOf(Color.Transparent, Color.Transparent))
    private var moteGlows = Array(5) { Brush.radialGradient(listOf(Color.Transparent, Color.Transparent)) }
    private var moteCols = Array(5) { Color.White }
    private val whiteGlow = Brush.radialGradient(0f to Color.White.copy(alpha = 0.55f), 0.4f to Color.White.copy(alpha = 0.18f), 1f to Color.White.copy(alpha = 0f), center = Offset.Zero, radius = 1f)
    private val scratch = Path()
    private val clip = Path()

    fun draw(scope: DrawScope, time: Float, hour: Float, look: PlazaLook, still: Boolean) = with(scope) {
        tod.at(hour, look)
        if (size.width != w || size.height != h) {
            w = size.width
            h = size.height
            bakedKey = Long.MIN_VALUE
        }
        val key = tod.key() * 31 + look.key
        if (key != bakedKey || img == null) {
            glowB = Brush.radialGradient(0f to tod.glow.copy(alpha = 0.55f), 0.4f to tod.glow.copy(alpha = 0.18f), 1f to tod.glow.copy(alpha = 0f), center = Offset.Zero, radius = 1f)
            for (i in 0 until 5) {
                moteCols[i] = look.bulbs[i % look.bulbs.size]
                moteGlows[i] = Brush.radialGradient(0f to moteCols[i].copy(alpha = 0.55f), 0.4f to moteCols[i].copy(alpha = 0.18f), 1f to moteCols[i].copy(alpha = 0f), center = Offset.Zero, radius = 1f)
            }
            bake(look)
            bakedKey = key
        }
        img?.let { drawImage(it) }
        val t = if (still) 0f else time
        val u = min(w, h)
        // The Beacon's light from above, breathing.
        val pulse = if (still) 0.5f else 0.5f + 0.5f * sin(t * 1.4f)
        soft(glowB, w / 2f, h * 0.12f, u * (0.32f + 0.04f * pulse), u * (0.26f + 0.03f * pulse), 0.4f + 0.3f * pulse)
        // Motes rising from the clouds.
        val day = 1f - tod.lights
        for (i in 0 until 18) {
            val k = (i * 2654435761L) and 0xffffffL
            val bx = (k and 0x3ff) / 1023f * w
            val sp = 0.02f + ((k ushr 10) and 0xff) / 255f * 0.04f
            val rise = if (still) ((k ushr 18) and 0x3f) / 63f else ((t * sp + ((k ushr 18) and 0x3f) / 63f) % 1f)
            val y = h * (1.02f - rise * 0.8f)
            val x = bx + (if (still) 0f else sin(t * 0.5f + i) * u * 0.02f)
            val a = (rise / 0.15f).coerceIn(0f, 1f) * ((1f - rise) / 0.3f).coerceIn(0f, 1f) * (0.85f * tod.lights + 0.35f * day)
            if (a < 0.02f) continue
            soft(if (day > 0.6f) whiteGlow else moteGlows[i % 5], x, y, u * 0.022f, u * 0.022f, a)
            drawCircle(if (day > 0.6f) Color.White else lerp(moteCols[i % 5], Color.White, 0.5f), u * 0.003f, Offset(x, y), alpha = a)
        }
    }

    private fun bake(look: PlazaLook) {
        val iw = w.toInt().coerceAtLeast(1)
        val ih = h.toInt().coerceAtLeast(1)
        val bmp = img?.takeIf { it.width == iw && it.height == ih } ?: ImageBitmap(iw, ih)
        bakeScope.draw(Density(1f), LayoutDirection.Ltr, Canvas(bmp), Size(w, h)) {
            val u = min(w, h)
            // Looking down past the deck's edge: the haze of the horizon near the top, the cloud sea deepening below.
            drawRect(Brush.verticalGradient(0f to tod.sky[3], 0.18f to tod.sky[5], 0.4f to tod.haze, 1f to tod.seaDeep))
            soft(Brush.radialGradient(0f to tod.horizon.copy(alpha = 0.55f), 1f to tod.horizon.copy(alpha = 0f), center = Offset.Zero, radius = 1f), w / 2f, h * 0.3f, w * 0.9f, h * 0.22f)
            // After dark, stars low over the horizon, between the deck and the clouds.
            if (tod.stars > 0.05f) {
                val q = java.util.Random(9)
                for (i in 0 until 90) drawCircle(Color.White, 0.6f + q.nextFloat() * 1.4f, Offset(q.nextFloat() * w, h * (0.1f + q.nextFloat() * 0.22f)), alpha = (0.2f + q.nextFloat() * 0.6f) * tod.stars)
            }
            // Banks of cloud, the nearer (lower) ones bigger and clearer.
            for (b in 0 until 4) {
                val y = h * (0.36f + b * 0.17f)
                val rMin = u * (0.04f + b * 0.03f)
                val rMax = u * (0.09f + b * 0.06f)
                bank(y, rMin, rMax, 31 + b * 7, 0.5f - b * 0.15f)
            }
            // The deck's underside, overhead: a broad dark curve, its rim lit in the theme's light.
            val deckBottom = h * 0.13f
            scratch.reset()
            scratch.moveTo(-10f, -10f)
            scratch.lineTo(w + 10f, -10f)
            scratch.lineTo(w + 10f, deckBottom * 0.35f)
            scratch.quadraticTo(w / 2f, deckBottom * 1.65f, -10f, deckBottom * 0.35f)
            scratch.close()
            drawPath(scratch, Brush.verticalGradient(listOf(lerp(tod.deckEdge, Color.Black, 0.35f), lerp(tod.deckEdge, tod.glow, 0.12f)), 0f, deckBottom))
            // Its rib lights.
            for (i in 1 until 9) {
                val x = w * i / 9f
                val q = (x - w / 2f) / (w / 2f)
                val y = deckBottom * (0.35f + 0.65f * (1f - q * q)) - u * 0.015f
                soft(moteGlows[i % 5], x, y, u * 0.03f, u * 0.02f, 0.6f + 0.4f * tod.lights)
                drawCircle(lerp(moteCols[i % 5], Color.White, 0.4f), u * 0.004f, Offset(x, y))
            }
            scratch.reset()
            scratch.moveTo(-10f, deckBottom * 0.35f)
            scratch.quadraticTo(w / 2f, deckBottom * 1.65f, w + 10f, deckBottom * 0.35f)
            drawPath(scratch, tod.glow, alpha = 0.12f + 0.1f * tod.lights, style = Stroke(u * 0.03f))
            drawPath(scratch, lerp(tod.glow, Color.White, 0.3f), alpha = 0.6f + 0.3f * tod.lights, style = Stroke(u * 0.004f))
            // A soft vignette.
            drawRect(Brush.radialGradient(0f to Color.Transparent, 0.65f to Color.Transparent, 1f to tod.sky[0].copy(alpha = 0.45f), center = Offset(w / 2f, h * 0.5f), radius = max(w, h) * 0.75f))
        }
        img = bmp
    }

    private fun DrawScope.bank(y: Float, rMin: Float, rMax: Float, seed: Int, hazeAmt: Float) {
        val q = java.util.Random(seed.toLong())
        clip.reset()
        val n = (w / (rMin + rMax) * 2.2f).toInt().coerceAtLeast(6) + 2
        val xs = FloatArray(n)
        val ys = FloatArray(n)
        val rs = FloatArray(n)
        for (i in 0 until n) {
            val rad = rMin + q.nextFloat() * q.nextFloat() * (rMax - rMin) * 1.25f
            xs[i] = -rMax + (i + 0.5f) / n * (w + rMax * 2f)
            ys[i] = y - (rad - rMin) * 0.45f + (q.nextFloat() - 0.5f) * rMin * 0.5f
            rs[i] = rad
            clip.addOval(Rect(xs[i] - rad, ys[i] - rad * 0.82f, xs[i] + rad, ys[i] + rad * 0.82f))
        }
        clip.addRect(Rect(-10f, y, w + 10f, h + 10f))
        drawPath(clip, Brush.verticalGradient(0f to tod.cloudLit, 0.25f to tod.cloudMid, 1f to tod.cloudShade, startY = y - rMax * 1.1f, endY = y + rMax * 2.2f))
        clipPath(clip) {
            val hi = lerp(tod.cloudLit, Color.White, 0.35f)
            for (i in 0 until n) {
                soft(Brush.radialGradient(0f to hi.copy(alpha = 0.65f), 0.55f to hi.copy(alpha = 0.16f), 1f to hi.copy(alpha = 0f), center = Offset.Zero, radius = 1f), xs[i], ys[i] - rs[i] * 0.45f, rs[i], rs[i] * 0.7f)
            }
            if (tod.lights > 0.05f) soft(glowB, w / 2f, y, w * 0.4f, rMax * 1.5f, 0.35f * tod.lights)
            if (hazeAmt > 0f) drawRect(tod.haze.copy(alpha = hazeAmt))
        }
    }
}

/**
 * The light of the hour on the Dock, leaning towards the theme: the sky's colours, the cloud sea's, the deck's, how dark
 * the props are, how much the lights glow, how many stars are out, the moon and the sun, eased between night, dawn,
 * day, golden hour and dusk (the Dock's best look, from 20:00 to 22:30).
 */
internal class TimeOfDay {
    var hour = 12f; private set
    val sky = Array(6) { Color.White }
    val deck = Array(3) { Color.White }
    private val seaA = Array(3) { Color.White }
    private val seaB = Array(3) { Color.White }
    var horizon = Color.White; private set
    var haze = Color.White; private set
    var seaDeep = Color.White; private set
    var cloudLit = Color.White; private set
    var cloudMid = Color.White; private set
    var cloudShade = Color.White; private set
    var deckEdge = Color.White; private set
    var rimEdge = Color.White; private set
    /** The Beacon's light: the theme's accent. */
    var glow = Color.White; private set
    var sunColor = Color.White; private set
    /** The rim light on the Duos, how strong, and the ambient light they stand in (a multiply). */
    var rim = Color.White; private set
    var rimStrength = 0f; private set
    var ambientMul = Color.White; private set
    var shaftColor = Color.White; private set
    /** 0 by day (the props pale and lit by the sky) .. 1 at dusk and night. */
    var dark = 0f; private set
    var lights = 0f; private set
    var stars = 0f; private set
    var moon = 0f; private set
    var sun = 0f; private set
    var sunX = 1500f; private set
    var sunY = 160f; private set
    /** Where the light of the hour comes from across the frame (the sun, or the moon). */
    var keyX = 1540f; private set
    /** How clearly the deck mirrors the Duos (a little less by day). */
    var reflect = 1f; private set
    private var lookKey = 0

    /** A prop's colour for the hour: [night] after dark, [day] by day. */
    fun prop(night: Long, day: Long): Color = lerp(Color(day), Color(night), dark)

    /** A number that changes when the light has changed enough to draw the Dock again (about every ten minutes as it turns). */
    fun key(): Long {
        var k = 0L
        for (c in sky) k = k * 31 + (c.red * 40).toInt() + (c.green * 40).toInt() * 41 + (c.blue * 40).toInt() * 1681
        return (k * 31 + (lights * 30).toInt() + (stars * 30).toInt() * 31 + (sun * 30).toInt() * 961) * 31 + (sunY / 10f).toInt()
    }

    /**
     * Where the shafts of light come from and how they fan, in frame units, into a new array: x, y, strength, the middle
     * angle (radians) and the spread. Called once per bake.
     */
    fun shaftSource(): FloatArray {
        // By day from the sun; after dark from the Beacon's lantern, down over the clouds.
        return if (sun > 0.3f) floatArrayOf(sunX, sunY, 0.07f * sun, (PI * 0.62).toFloat(), 1.3f)
        else floatArrayOf(960f, 340f, 0.1f * lights, (PI * 0.5).toFloat(), 2.4f)
    }

    fun at(h: Float, look: PlazaLook) {
        hour = ((h % 24f) + 24f) % 24f
        lookKey = look.key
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
        }
        for (j in 0 until 3) deck[j] = lerp(Color(a.deck[j]), Color(b.deck[j]), e)
        horizon = lerp(Color(a.horizon), Color(b.horizon), e)
        dark = a.dark + (b.dark - a.dark) * e
        lights = a.lights + (b.lights - a.lights) * e
        stars = a.stars + (b.stars - a.stars) * e
        moon = a.moon + (b.moon - a.moon) * e
        sun = a.sun + (b.sun - a.sun) * e
        sunY = a.sunY + (b.sunY - a.sunY) * e
        sunX = a.sunX + (b.sunX - a.sunX) * e
        reflect = 0.7f + 0.3f * dark

        // The theme: its accent lights the Beacon and tints the sky a little, its lavender the deck; a dark theme's
        // own night deepens the sky's top.
        glow = look.accent
        val tint = look.tint
        for (j in 1..3) sky[j] = lerp(sky[j], lerp(sky[j], tint, 0.5f), 0.22f * dark)
        if (look.dark) {
            sky[0] = lerp(sky[0], look.night, 0.45f * dark)
            sky[1] = lerp(sky[1], look.night, 0.18f * dark)
        }
        horizon = lerp(horizon, look.accent, 0.12f)
        for (j in 0 until 3) deck[j] = lerp(deck[j], lerp(tint, Color(0xFF0A0818), 0.45f + 0.18f * j + 0.2f * dark), 0.3f)
        if (!look.dark) for (j in 0 until 3) deck[j] = lerp(deck[j], Color.White, 0.08f)

        haze = lerp(sky[4], sky[5], 0.4f)
        seaDeep = lerp(seaB[2], sky[0], 0.35f)
        cloudLit = seaA[0]
        cloudMid = lerp(seaA[1], seaB[0], 0.5f)
        cloudShade = lerp(seaA[2], seaB[2], 0.5f)
        deckEdge = lerp(deck[2], Color(0xFF05040A), 0.35f)
        rimEdge = lerp(horizon, Color.White, 0.3f)
        sunColor = lerp(Color(0xFFFFF6E0), horizon, 0.55f)
        keyX = if (sun > moon) sunX else 1540f
        shaftColor = if (sun > 0.3f) lerp(sunColor, Color.White, 0.3f) else lerp(look.accent, Color.White, 0.4f)
        // Duos stand in the hour's light: after dark a little cooler and dimmer, with a strong rim of the Beacon's
        // light; by day only a faint warm rim.
        rim = lerp(lerp(sunColor, Color.White, 0.4f), lerp(look.accent, Color.White, 0.35f), dark)
        rimStrength = 0.35f + 0.5f * dark
        ambientMul = lerp(Color.White, lerp(Color(0xFFC8C4E8), lerp(sky[3], Color.White, 0.6f), 0.4f), dark * 0.5f)
    }

    private class Key(
        val hour: Float, val sky: LongArray, val seaA: LongArray, val seaB: LongArray, val deck: LongArray, val horizon: Long,
        val dark: Float, val lights: Float, val stars: Float, val moon: Float, val sun: Float, val sunY: Float = 160f, val sunX: Float = 1500f,
    )

    private companion object {
        private val NIGHT = Key(
            0f, longArrayOf(0xFF05040F, 0xFF0D0B26, 0xFF1A1544, 0xFF2E2460, 0xFF432F72, 0xFF573A80),
            longArrayOf(0xFF8A72B8, 0xFF5B4590, 0xFF2C235E), longArrayOf(0xFF5A4590, 0xFF3A2E6E, 0xFF1A1540),
            longArrayOf(0xFF3F3585, 0xFF262054, 0xFF100D26), 0xFF9A7FD0, 1f, 1f, 1f, 1f, 0f,
        )
        /** The mockup's look: deep violet above, a coral glow on the horizon, the moon up. */
        private val DUSK = Key(
            20f, longArrayOf(0xFF0A0820, 0xFF1D1647, 0xFF4A2C78, 0xFFB0548A, 0xFFFF957F, 0xFFFFC898),
            longArrayOf(0xFFFFD3B0, 0xFFE08AA2, 0xFF8E4E8C), longArrayOf(0xFFC97AA6, 0xFF7A4A94, 0xFF30245E),
            longArrayOf(0xFF4A3F8F, 0xFF2C2560, 0xFF141030), 0xFFFFD0A0, 1f, 1f, 1f, 1f, 0f,
        )
        private val KEYS = arrayOf(
            NIGHT,
            Key(4.5f, NIGHT.sky, NIGHT.seaA, NIGHT.seaB, NIGHT.deck, NIGHT.horizon, 1f, 1f, 1f, 1f, 0f),
            Key(
                6.5f, longArrayOf(0xFF2E3C80, 0xFF6A70B8, 0xFFC096C4, 0xFFFFB8A4, 0xFFFFD4AC, 0xFFFFE6C4),
                longArrayOf(0xFFFFF0E0, 0xFFFFC4BC, 0xFFC98AB0), longArrayOf(0xFFF0B8C8, 0xFFB88AB8, 0xFF6E5EA0),
                longArrayOf(0xFF8F88D0, 0xFF6A62B0, 0xFF443C88), 0xFFFFE8C8, 0.55f, 0.35f, 0.15f, 0.25f, 0.75f, 480f, 1180f,
            ),
            Key(
                10f, longArrayOf(0xFF2F86D8, 0xFF56A6EC, 0xFF86C2F2, 0xFFB2DAF8, 0xFFD4EAFB, 0xFFEEF6FF),
                longArrayOf(0xFFFFFFFF, 0xFFEAF0FF, 0xFFB8C4EA), longArrayOf(0xFFE6ECFF, 0xFFC0C8EE, 0xFF8E98D0),
                longArrayOf(0xFFB0AAF0, 0xFF8A84D8, 0xFF5E58AE), 0xFFFFFFFF, 0f, 0f, 0f, 0f, 1f, 250f, 1430f,
            ),
            Key(
                16.5f, longArrayOf(0xFF3A8EDC, 0xFF5EAAEE, 0xFF8CC6F4, 0xFFB8DCF8, 0xFFD8EBFB, 0xFFF2F6FF),
                longArrayOf(0xFFFFFFFF, 0xFFEEF0FF, 0xFFBCC4EA), longArrayOf(0xFFE6ECFF, 0xFFC4C8EE, 0xFF9298D0),
                longArrayOf(0xFFB0AAF0, 0xFF8A84D8, 0xFF5E58AE), 0xFFFFF8F0, 0f, 0f, 0f, 0f, 1f, 300f, 1460f,
            ),
            Key(
                18.3f, longArrayOf(0xFF4A5CB4, 0xFF8A80C8, 0xFFE098B0, 0xFFFFAE8C, 0xFFFFC88E, 0xFFFFDDA8),
                longArrayOf(0xFFFFEAD0, 0xFFFFB8A0, 0xFFC67898), longArrayOf(0xFFE7A6BC, 0xFFA87AAE, 0xFF5E4A90),
                longArrayOf(0xFF7D6FC0, 0xFF574A9A, 0xFF332A66), 0xFFFFD8A0, 0.6f, 0.45f, 0.05f, 0.1f, 0.9f, 470f, 1290f,
            ),
            DUSK,
            Key(22.5f, DUSK.sky, DUSK.seaA, DUSK.seaB, DUSK.deck, DUSK.horizon, 1f, 1f, 1f, 1f, 0f),
            Key(24f, NIGHT.sky, NIGHT.seaA, NIGHT.seaB, NIGHT.deck, NIGHT.horizon, 1f, 1f, 1f, 1f, 0f),
        )
    }
}
