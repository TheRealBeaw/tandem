package io.github.zahakj.tandem.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.pow
import kotlinx.coroutines.asCoroutineDispatcher
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.findRootCoordinates

/*
 * Text that always reads, whatever is behind it (docs/UI-RULES.md, "Text on wallpaper").
 *
 * Screens draw straight over the wallpaper, and a theme pack's wallpaper can be anything: a bright, busy picture under
 * the theme's pale secondary text made help lines and empty-page notes vanish. Secondary text never sits on the
 * wallpaper itself. It sits on a [LegibleSurface]: the theme's card colour, made just opaque enough that the theme's
 * text and a muted colour (shifted if it must be) reach WCAG's 4.5:1 against that card laid over ANY backdrop, from
 * black to white. Measured, not guessed: [Contrast] works the ratios out from the colours, and ContrastTest checks
 * them on light, dark and busy samples.
 */

/** WCAG 2 contrast maths (pure, tested in ContrastTest). */
object Contrast {
    /** Body text. */
    const val BODY = 4.5f
    /** Large text (18 sp, or 14 sp bold) and graphics. */
    const val LARGE = 3f

    private fun channel(c: Float): Float = if (c <= 0.03928f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)

    /** Relative luminance, 0 (black) to 1 (white), of an opaque colour. */
    fun luminance(c: Color): Float = 0.2126f * channel(c.red) + 0.7152f * channel(c.green) + 0.0722f * channel(c.blue)

    fun ratio(la: Float, lb: Float): Float = (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)

    fun ratio(a: Color, b: Color): Float = ratio(luminance(a), luminance(b))

    /** [top] (with its alpha) laid over the opaque [bottom], as Android blends them. */
    fun over(top: Color, bottom: Color): Color {
        val a = top.alpha
        return Color(top.red * a + bottom.red * (1 - a), top.green * a + bottom.green * (1 - a), top.blue * a + bottom.blue * (1 - a), 1f)
    }

    /**
     * The lowest contrast opaque [text] can have against [surface] (with its alpha) laid over any backdrop between
     * [dark] and [light]: the ratio falls as the surface's luminance nears the text's, so the worst case is one of the
     * two ends, or 1 when the text's luminance lies between them.
     */
    fun worst(text: Color, surface: Color, dark: Color = Color.Black, light: Color = Color.White): Float {
        val lt = luminance(text)
        val l1 = luminance(over(surface, dark))
        val l2 = luminance(over(surface, light))
        if (lt > minOf(l1, l2) && lt < maxOf(l1, l2)) return 1f
        return minOf(ratio(lt, l1), ratio(lt, l2))
    }

    /** [surface] made just opaque enough (in steps of 0.02, from [floor]) for [text] to reach [min] over any backdrop. */
    fun surfaceFor(text: Color, surface: Color, min: Float = BODY, floor: Float = 0.7f, dark: Color = Color.Black, light: Color = Color.White): Color {
        var a = floor.coerceIn(0f, 1f)
        while (a < 1f && worst(text, surface.copy(alpha = a), dark, light) < min) a = (a + 0.02f).coerceAtMost(1f)
        return surface.copy(alpha = a)
    }

    /**
     * [color] as close to itself as it can stay while reaching [min] on [surface] over any backdrop: shifted towards
     * [toward] (the theme's text) first, then towards black or white, whichever reads better.
     */
    fun readable(color: Color, surface: Color, toward: Color, min: Float = BODY, dark: Color = Color.Black, light: Color = Color.White): Color {
        val c = color.copy(alpha = 1f)
        if (worst(c, surface, dark, light) >= min) return c
        for (i in 1..10) { val t = lerp(c, toward.copy(alpha = 1f), i / 10f); if (worst(t, surface, dark, light) >= min) return t }
        val ink = if (worst(Color.White, surface, dark, light) >= worst(Color.Black, surface, dark, light)) Color.White else Color.Black
        for (i in 1..10) { val t = lerp(toward.copy(alpha = 1f), ink, i / 10f); if (worst(t, surface, dark, light) >= min) return t }
        return ink
    }
}

/** The colours of one [LegibleSurface]: its fill, and text, secondary text and accents that read on it. */
class Legible(val surface: Color, val text: Color, val muted: Color, private val toward: Color) {
    /** An accent made readable here (a title in the theme's colour, a value). */
    fun accent(c: Color, min: Float = Contrast.BODY): Color = Contrast.readable(c, surface, toward, min)

    companion object {
        /** The colours for the live theme: its card, opaque enough for its own text, over any backdrop. */
        fun of(t: ThemeSpec, base: Color = t.card, floor: Float = 0.9f): Legible {
            val surface = Contrast.surfaceFor(t.text, base.copy(alpha = 1f), Contrast.BODY, floor)
            val text = Contrast.readable(t.text, surface, t.text)
            val muted = Contrast.readable(t.muted, surface, t.text)
            return Legible(surface, text, muted, t.text)
        }
    }
}

/** The surface the text inside is on, so nested helpers ([HelpLine]) don't lay a second one. */
val LocalLegible = staticCompositionLocalOf<Legible?> { null }

/** The live theme's [Legible], remembered per theme. */
@Composable
fun legible(): Legible {
    LocalLegible.current?.let { return it }
    val t = Themes.live
    return remember(t.card, t.text, t.muted) { Legible.of(t) }
}

/**
 * A rounded card of the theme's own colour behind secondary text, help and empty-page notes that would otherwise sit
 * on the wallpaper. Inside, [Legible.text] and [Legible.muted] (from [legible]) always reach 4.5:1.
 */
@Composable
fun LegibleSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radius.L),
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.(Legible) -> Unit,
) {
    val nested = LocalLegible.current != null
    val l = legible()
    CompositionLocalProvider(LocalLegible provides l) {
        // Already on one: no second card inside the first.
        Column((if (nested) modifier else modifier.background(l.surface, shape)).padding(padding)) { content(l) }
    }
}

/**
 * One line of help: a small glyph and the line, ellipsized, on its own soft surface unless it is already on one.
 * Help is never more than this; the rest belongs in the guide.
 */
@Composable
fun HelpLine(text: String, modifier: Modifier = Modifier, glyph: Glyph? = Glyph.Info, color: Color? = null) {
    val on = LocalLegible.current
    val l = on ?: legible()
    val ink = color?.let { l.accent(it) } ?: l.muted
    val inner = @Composable {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (glyph != null) { Box(Modifier.size(14.dp)) { GlyphIcon(glyph, ink) }; Spacer(Modifier.width(8.dp)) }
            Text(text, style = MaterialTheme.typography.labelMedium, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (on != null) Box(modifier) { inner() }
    else Box(modifier.background(l.surface, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp)) { inner() }
}

/**
 * An empty page, a sign-in prompt or a note (UI-RULES.md "Panels, empty pages"): a card with an icon (Pip by
 * default), one line, at most one short detail line and the buttons that do the obvious thing. Centred, never wider
 * than [maxWidth], on a [LegibleSurface] so it reads on any wallpaper.
 */
@Composable
fun PromptCard(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    glyph: Glyph? = null,
    color: Color = Palette.Accent,
    mood: Int = 2,
    maxWidth: Dp = 460.dp,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        LegibleSurface(Modifier.widthIn(max = maxWidth), RoundedCornerShape(24.dp), padding = 20.dp) { l ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (glyph != null) GlyphChip(glyph, l.accent(color, Contrast.LARGE), 44.dp, round = true) else Pip(64.dp, mood = mood)
                Spacer(Modifier.height(10.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = l.text, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!detail.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(detail, style = MaterialTheme.typography.bodyMedium, color = l.muted, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                if (actions != null) {
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically, content = actions)
                }
            }
        }
    }
}

/** "L1 R1 Switch tab" beside a tab strip, on its own soft pill so it reads on any wallpaper. */
@Composable
fun TabSwitchHint(label: String) {
    val l = legible()
    Row(Modifier.background(l.surface, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        ButtonHint("L1", "", l.muted)
        Spacer(Modifier.width(6.dp))
        ButtonHint("R1", label, l.muted)
    }
}

/*
 * Text over art (docs/UI-RULES.md, "Text on art"), the way a console's home screen does it: measured, not guessed.
 *
 * Every picture shown as a backdrop (KenBurns, Prism's) is measured once, off the main thread, from a tiny decode
 * (about 64 px, a JPEG's own downscale, so no full decode): a 32 x 18 grid of its brightness as cropped on screen and
 * the colour of its darker parts. Text over it ([ArtSpot]) asks how bright the art is behind its own place and gets
 * a scrim only as deep as that needs: nothing on dark art (which therefore looks exactly as before), more on a white
 * sky or snow, tinted from the art's own shadows so it reads as part of the picture, and fading in with the art. The
 * words keep their colour; only their soft shadow ([overArt], [artText]) grows with the scrim. No layers, blurs or
 * bitmaps are drawn: one cached gradient per spot, its alpha animated.
 */

/** A picture's brightness where text can sit on it: a [COLS] x [ROWS] grid of luma (0 to 1) as cropped on screen. */
@androidx.compose.runtime.Immutable
class ArtLight(private val luma: FloatArray, /** Its darker parts' colour, deepened: the scrim's tint. */ val shade: Color) {
    /**
     * How much text over the share [l], [t], [r], [b] of the picture (0 to 1) needs help: 0 on dark art, 1 on bright
     * art for [lightText] (the other way round for a light theme's dark text). Leans on the brightest tenth, since a
     * single white patch behind a word is what loses it.
     */
    fun need(l: Float, t: Float, r: Float, b: Float, lightText: Boolean = true): Float {
        val c0 = (l.coerceIn(0f, 1f) * COLS).toInt().coerceIn(0, COLS - 1)
        val c1 = (kotlin.math.ceil(r.coerceIn(0f, 1f) * COLS).toInt() - 1).coerceIn(c0, COLS - 1)
        val r0 = (t.coerceIn(0f, 1f) * ROWS).toInt().coerceIn(0, ROWS - 1)
        val r1 = (kotlin.math.ceil(b.coerceIn(0f, 1f) * ROWS).toInt() - 1).coerceIn(r0, ROWS - 1)
        val n = (c1 - c0 + 1) * (r1 - r0 + 1)
        val v = FloatArray(n)
        var i = 0
        var sum = 0f
        for (y in r0..r1) for (x in c0..c1) { val l2 = luma[y * COLS + x]; v[i++] = l2; sum += l2 }
        v.sort()
        val avg = sum / n
        return if (lightText) cover(0.4f * avg + 0.6f * v[((n - 1) * 0.9f).toInt()], shadeLuma)
        else 1f - ramp(0.4f * avg + 0.6f * v[((n - 1) * 0.1f).toInt()], 0.22f, 0.58f)
    }

    private val shadeLuma = 0.2126f * shade.red + 0.7152f * shade.green + 0.0722f * shade.blue

    companion object {
        const val COLS = 32
        const val ROWS = 18

        /**
         * The deepest a scrim gets ([need] 1): enough for white words to reach about 5:1 on pure white, with the
         * shade's own colour (sRGB blends: about 0.43 encoded is the brightest ground white words keep 5:1 on).
         */
        const val COVER_MAX = 0.62f
        private const val WHITE_OK = 0.43f

        /**
         * The scrim [ground] (encoded luma) needs under white words for WCAG's 4.5:1 with a little to spare, as a share
         * of [COVER_MAX]: the alpha a with (1 - a) * ground + a * shade = [WHITE_OK].
         */
        internal fun cover(ground: Float, shade: Float): Float {
            if (ground <= WHITE_OK) return 0f
            val a = (ground - WHITE_OK) / (ground - shade).coerceAtLeast(0.05f)
            return (a / COVER_MAX).coerceIn(0f, 1f)
        }

        private fun ramp(v: Float, a: Float, b: Float): Float { val t = ((v - a) / (b - a)).coerceIn(0f, 1f); return t * t * (3f - 2f * t) }

        /** From [w] x [h] ARGB pixels of the picture as cropped on screen (already small). Pure, for tests. */
        fun of(px: IntArray, w: Int, h: Int): ArtLight {
            val luma = FloatArray(COLS * ROWS)
            val rs = FloatArray(COLS * ROWS); val gs = FloatArray(COLS * ROWS); val bs = FloatArray(COLS * ROWS)
            for (cy in 0 until ROWS) for (cx in 0 until COLS) {
                val x0 = cx * w / COLS; val x1 = maxOf(x0 + 1, (cx + 1) * w / COLS).coerceAtMost(w)
                val y0 = cy * h / ROWS; val y1 = maxOf(y0 + 1, (cy + 1) * h / ROWS).coerceAtMost(h)
                var r = 0f; var g = 0f; var b = 0f; var n = 0
                for (y in y0 until y1) for (x in x0 until x1) {
                    val p = px[y * w + x]
                    r += (p shr 16 and 0xff); g += (p shr 8 and 0xff); b += (p and 0xff); n++
                }
                val k = cy * COLS + cx
                if (n > 0) { rs[k] = r / n / 255f; gs[k] = g / n / 255f; bs[k] = b / n / 255f }
                luma[k] = 0.2126f * rs[k] + 0.7152f * gs[k] + 0.0722f * bs[k]
            }
            // The darker third of the picture, its colour kept but deepened to a scrim's darkness.
            val order = luma.indices.sortedBy { luma[it] }.take(COLS * ROWS / 3)
            var r = 0f; var g = 0f; var b = 0f
            for (k in order) { r += rs[k]; g += gs[k]; b += bs[k] }
            r /= order.size; g /= order.size; b /= order.size
            val l = 0.2126f * r + 0.7152f * g + 0.0722f * b
            val k = minOf(0.6f, 0.07f / maxOf(l, 0.001f))
            return ArtLight(luma, Color(r * k, g * k, b * k))
        }
    }
}

/**
 * Measures pictures for [ArtLight], once each: a small LRU by picture (and crop), filled on one background-priority
 * thread, never the main one, and only for art that stays on screen a moment ([SETTLE_MS]), so skimming a row decodes
 * nothing extra. A file is read straight from its own downscale (a JPEG decodes at 1/8 size or less), about 64 px.
 */
object ArtLights {
    private val cache = android.util.LruCache<String, ArtLight>(96)

    fun clear() = cache.evictAll()
    private val thread = java.util.concurrent.Executors.newSingleThreadExecutor { r ->
        Thread({ android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND); r.run() }, "ArtLight").apply { isDaemon = true }
    }.asCoroutineDispatcher()

    /** How long a picture stays before it is measured. */
    const val SETTLE_MS = 320L

    /** The time the last measurement took, in ms (logged, for the perf check). */
    @Volatile var lastMs = 0f

    private fun keyOf(data: Any): String =
        if (data is java.io.File) data.path + "@" + Images.stampOf(data.path) else data.toString()

    /** [model] (a file or a Coil request) as shown cropped into a box of [aspect] at [align]. */
    suspend fun measure(ctx: android.content.Context, model: Any, aspect: Float, align: Alignment, rtl: Boolean): ArtLight? {
        if (aspect <= 0f) return null
        val data = (model as? coil.request.ImageRequest)?.data ?: model
        val key = keyOf(data) + "|" + (aspect * 50).toInt() + "|" + align + "|" + rtl
        cache.get(key)?.let { return it }
        kotlinx.coroutines.delay(SETTLE_MS)
        return kotlinx.coroutines.withContext(thread) {
            cache.get(key) ?: run {
                val t0 = android.os.SystemClock.currentThreadTimeMillis()
                val bmp = small(ctx, data) ?: return@run null
                val w = bmp.width; val h = bmp.height
                if (w <= 0 || h <= 0) return@run null
                val cw: Int; val ch: Int
                if (w.toFloat() / h > aspect) { ch = h; cw = (h * aspect).toInt().coerceIn(1, w) } else { cw = w; ch = (w / aspect).toInt().coerceIn(1, h) }
                val at = align.align(androidx.compose.ui.unit.IntSize(cw, ch), androidx.compose.ui.unit.IntSize(w, h),
                    if (rtl) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr)
                val px = IntArray(cw * ch)
                bmp.getPixels(px, 0, cw, at.x.coerceIn(0, w - cw), at.y.coerceIn(0, h - ch), cw, ch)
                if (data is java.io.File) bmp.recycle()
                ArtLight.of(px, cw, ch).also {
                    lastMs = (android.os.SystemClock.currentThreadTimeMillis() - t0).toFloat()
                    android.util.Log.d("ArtLight", "measured ${w}x$h in ${lastMs.toInt()} ms cpu")
                    cache.put(key, it)
                }
            }
        }
    }

    /** About 64 px of the picture: a file by its own downscale, anything else through Coil at that size. */
    private suspend fun small(ctx: android.content.Context, data: Any): android.graphics.Bitmap? {
        if (data is java.io.File) return runCatching {
            val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(data.path, o)
            if (o.outWidth <= 0 || o.outHeight <= 0) return null
            var sample = 1
            while (minOf(o.outWidth, o.outHeight) / (sample * 2) >= 64) sample *= 2
            android.graphics.BitmapFactory.decodeFile(data.path, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
        val req = coil.request.ImageRequest.Builder(ctx).data(data).size(64, 64)
            .precision(coil.size.Precision.INEXACT).scale(coil.size.Scale.FILL).allowHardware(false)
            .memoryCachePolicy(coil.request.CachePolicy.DISABLED).build()
        return ((coil.Coil.imageLoader(ctx).execute(req) as? coil.request.SuccessResult)?.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
    }
}

/** One backdrop on screen: where it lies (root px, uncropped) and, once measured, its [ArtLight]. */
@androidx.compose.runtime.Stable
class ArtReport internal constructor(val slot: ScreenSlot, /** A wallpaper: under any art, whichever came last. */ val floor: Boolean = false) {
    var bounds by androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
    var light by androidx.compose.runtime.mutableStateOf<ArtLight?>(null)
}

/** The backdrops on screen now, newest last. */
object ArtUnder {
    private val reports = androidx.compose.runtime.mutableStateListOf<ArtReport>()

    internal fun add(r: ArtReport) { reports.add(r) }
    internal fun remove(r: ArtReport) { reports.remove(r) }

    /** The newest measured backdrop on [slot] covering at least half of [rect] (root px). */
    fun under(slot: ScreenSlot, rect: androidx.compose.ui.geometry.Rect): ArtReport? {
        if (rect.width <= 0f || rect.height <= 0f) return null
        for (pass in 0..1) for (i in reports.indices.reversed()) {
            val r = reports[i]
            if (r.slot != slot || r.light == null || r.floor != (pass == 1)) continue
            val o = r.bounds.intersect(rect)
            if (o.width > 0f && o.height > 0f && o.width * o.height >= 0.5f * rect.width * rect.height) return r
        }
        return null
    }

    /** [ArtLight.need] of whatever art is under [rect] on [slot]; 0 with none. */
    fun need(slot: ScreenSlot, rect: androidx.compose.ui.geometry.Rect, lightText: Boolean): Float {
        val r = under(slot, rect) ?: return 0f
        val b = r.bounds
        if (b.width <= 0f || b.height <= 0f) return 0f
        return r.light!!.need((rect.left - b.left) / b.width, (rect.top - b.top) / b.height, (rect.right - b.left) / b.width, (rect.bottom - b.top) / b.height, lightText)
    }

    private val whole = HashMap<ScreenSlot, androidx.compose.runtime.State<Float>>()

    /** The need over the whole of the newest backdrop on [slot], stepped: for text with no [ArtSpot] of its own. */
    fun wholeNeed(slot: ScreenSlot): androidx.compose.runtime.State<Float> = whole.getOrPut(slot) {
        androidx.compose.runtime.derivedStateOf {
            val dark = Themes.live.dark
            val r = reports.lastOrNull { it.slot == slot && it.light != null && !it.floor } ?: reports.lastOrNull { it.slot == slot && it.light != null }
            step(r?.light?.need(0f, 0f, 1f, 1f, dark) ?: 0f)
        }
    }

    /** Text shadows change in quarter steps, so a new picture recomposes text only when it matters. */
    internal fun step(v: Float): Float = kotlin.math.round(v * 4f) / 4f
}

/**
 * Reports the picture this modifier's node shows ([model], cropped at [alignment]) to [ArtUnder], measured once.
 * Put it on a backdrop's image before any graphicsLayer that moves it.
 */
@Composable
fun rememberArtReport(model: Any?, alignment: Alignment = Alignment.Center, floor: Boolean = false): Modifier {
    if (model == null) return Modifier
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val slot = LocalScreenSlot.current
    val rtl = isRtl
    val report = remember(slot) { ArtReport(slot, floor) }
    androidx.compose.runtime.DisposableEffect(report) { ArtUnder.add(report); onDispose { ArtUnder.remove(report) } }
    val aspect = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val a = aspect.floatValue
    androidx.compose.runtime.LaunchedEffect(model, a, alignment, rtl) {
        if (a > 0f) report.light = runCatching { ArtLights.measure(ctx, model, a, alignment, rtl) }.getOrNull()
    }
    return remember(report) {
        Modifier.onGloballyPositioned { c ->
            val p = c.positionInRoot()
            val b = androidx.compose.ui.geometry.Rect(p.x, p.y, p.x + c.size.width, p.y + c.size.height)
            if (b != report.bounds) report.bounds = b
            val ar = c.size.width.toFloat() / c.size.height.coerceAtLeast(1)
            if (kotlin.math.abs(ar - aspect.floatValue) > 0.01f) aspect.floatValue = ar
        }
    }
}

/** How the scrim behind an [ArtSpot] is shaped. */
enum class ArtScrim {
    /** None: only the words' shadow follows the art. */
    None,
    /** A soft ellipse behind a block of words (a logo and its facts). */
    Soft,
    /** A band from the top edge down past the words (tabs, headers under the top bar), across the whole width. */
    Top,
}

/**
 * The place of some text over art and how much help it needs there: [need] (animated, for the scrim), [shade] (the
 * art's own dark colour) and [textNeed] (stepped, for the words' shadow). [region] is the share of the place the
 * words take (mirrored in right to left).
 */
@androidx.compose.runtime.Stable
class ArtSpot internal constructor(val region: androidx.compose.ui.geometry.Rect, /** Light words on it (a dark theme's, or [rememberArtSpot]'s white). */ val lightText: Boolean = true) {
    internal val rect = androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
    internal val box = androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Rect.Zero)
    internal var rootWidth = 0f
    internal val anim = androidx.compose.animation.core.Animatable(0f)
    internal lateinit var target: androidx.compose.runtime.State<Float>
    internal lateinit var shadeState: androidx.compose.runtime.State<Color?>
    internal lateinit var stepped: androidx.compose.runtime.State<Float>

    val need: Float get() = anim.value
    val shade: Color? get() = shadeState.value
    val textNeed: Float get() = stepped.value
}

/** An [ArtSpot] for text placed by [artScrim] (or [ArtSpot.place]). */
@Composable
fun rememberArtSpot(region: androidx.compose.ui.geometry.Rect = WholeRegion, white: Boolean = false): ArtSpot {
    val slot = LocalScreenSlot.current
    val lightText = white || Themes.live.dark
    val spot = remember(region, lightText) { ArtSpot(region, lightText) }
    remember(spot, slot, lightText) {
        spot.target = androidx.compose.runtime.derivedStateOf { ArtUnder.need(slot, spot.rect.value, lightText) }
        spot.shadeState = androidx.compose.runtime.derivedStateOf { ArtUnder.under(slot, spot.rect.value)?.light?.shade }
        spot.stepped = androidx.compose.runtime.derivedStateOf { ArtUnder.step(spot.target.value) }
        Unit
    }
    val still = Motion.style == AnimationStyle.Off || io.github.zahakj.tandem.data.Store.settings.reduceMotion
    androidx.compose.runtime.LaunchedEffect(spot, slot, lightText, still) {
        androidx.compose.runtime.snapshotFlow { spot.target.value }.collect { t ->
            if (still) spot.anim.snapTo(t) else spot.anim.animateTo(t, Motion.timed(450))
        }
    }
    return spot
}

/** The whole place. */
val WholeRegion = androidx.compose.ui.geometry.Rect(0f, 0f, 1f, 1f)

/** Measures where this spot's text lies; [artScrim] does it too. */
@Composable
fun Modifier.placeArtSpot(spot: ArtSpot): Modifier {
    val rtl = isRtl
    return this.then(remember(spot, rtl) {
        Modifier.onGloballyPositioned { c ->
            val p = c.positionInRoot()
            val w = c.size.width.toFloat(); val h = c.size.height.toFloat()
            spot.rootWidth = c.findRootCoordinates().size.width.toFloat()
            val g = spot.region
            val (l, r) = if (rtl) (1f - g.right) to (1f - g.left) else g.left to g.right
            val b = androidx.compose.ui.geometry.Rect(p.x, p.y, p.x + w, p.y + h)
            if (b != spot.box.value) spot.box.value = b
            val rr = androidx.compose.ui.geometry.Rect(p.x + l * w, p.y + g.top * h, p.x + r * w, p.y + g.bottom * h)
            if (rr != spot.rect.value) spot.rect.value = rr
        }
    })
}

/**
 * Places [spot] and draws its scrim behind this node: [shape] of the art's own dark colour (the theme's ground under
 * a light theme's dark words), at an alpha that is the spot's [ArtSpot.need], so zero on dark art. One cached brush,
 * rebuilt only when the art or the place changes; drawing outside the node's bounds, never clipped by it.
 */
@Composable
fun Modifier.artScrim(spot: ArtSpot, shape: ArtScrim): Modifier {
    val placed = placeArtSpot(spot)
    // Already over a scrim of its own (the details' words around a story): no second one under part of it.
    if (shape == ArtScrim.None || LocalArtScrimmed.current) return placed
    val dark = spot.lightText
    val ground = Palette.Night
    // Remembered: a recomposition around it (the Start panel opening) neither rebuilds the brush nor redraws.
    return placed.then(remember(spot, shape, dark, ground) { Modifier.drawWithCache {
        val ink = (if (dark) spot.shade ?: Color.Black else ground.copy(alpha = 1f))
        val box = spot.box.value
        val rect = spot.rect.value
        val clear = ink.copy(alpha = 0f)
        // The words' share of this node, in its own px.
        val l = rect.left - box.left; val t = rect.top - box.top
        val rw = rect.width; val rh = rect.height
        when (shape) {
            ArtScrim.Soft -> {
                // A rounded pane of the art's shade just past the words, its edge blurred away (an analytic round-rect
                // blur on the GPU, recorded once; no layer, no RenderEffect): flat and as deep as the words need right
                // under them, nothing a little way off. The old ellipse thinned out under a wide block's ends.
                val feather = 26.dp.toPx()
                val padX = 14.dp.toPx(); val padY = 8.dp.toPx()
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(255, (ink.red * 255).toInt(), (ink.green * 255).toInt(), (ink.blue * 255).toInt())
                    maskFilter = android.graphics.BlurMaskFilter(feather, android.graphics.BlurMaskFilter.Blur.NORMAL)
                }
                val r = android.graphics.RectF(l - padX, t - padY, l + rw + padX, t + rh + padY)
                val corner = minOf(28.dp.toPx(), r.height() / 2f)
                onDrawWithContent {
                    val a = spot.need * ArtLight.COVER_MAX
                    if (a > 0.004f && rw > 0f) {
                        paint.alpha = (a * 255f).toInt().coerceIn(0, 255)
                        drawContext.canvas.nativeCanvas.drawRoundRect(r, corner, corner, paint)
                    }
                    drawContent()
                }
            }
            else -> {
                // From the screen's top edge (above this node) to a word-height past the words.
                val top = -box.top
                val end = t + rh + rh * 1.4f
                val brush = Brush.verticalGradient(0f to ink.copy(alpha = ArtLight.COVER_MAX), ((t + rh - top) / (end - top)).coerceIn(0.05f, 0.95f) to ink.copy(alpha = 0.46f), 1f to clear, startY = top, endY = end)
                val x0 = -box.left
                val wide = maxOf(spot.rootWidth, size.width + box.left)
                onDrawWithContent {
                    val a = spot.need
                    if (a > 0.004f) drawRect(brush, androidx.compose.ui.geometry.Offset(x0, top), androidx.compose.ui.geometry.Size(wide, end - top), alpha = a)
                    drawContent()
                }
            }
        }
    } })
}

/** Hands [spot]'s stepped need to the [overArt] and [artText] words inside. */
@Composable
fun ProvideArtNeed(spot: ArtSpot, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalArtNeed provides spot.textNeed, LocalArtScrimmed provides true, content = content)

/** Inside a [ProvideArtNeed]: the words here are over that spot's scrim already. */
val LocalArtScrimmed = staticCompositionLocalOf { false }

/** How much the words here need help from their shadow (0 to 1, stepped); null: ask the whole backdrop. */
val LocalArtNeed = androidx.compose.runtime.compositionLocalOf<Float?> { null }

/** The words' need here: their [ArtSpot]'s, else the whole backdrop's. */
@Composable
fun artNeed(): Float = LocalArtNeed.current ?: ArtUnder.wholeNeed(LocalScreenSlot.current).value

/** The widest blur an art shadow grows to on bright art. */
private val GlowMax = 8.dp

/**
 * Text over the art: a soft dark shadow under light words on dark themes, a soft halo of the background around dark
 * words on light ones, growing into a wide soft glow where the art behind is bright ([artNeed]); on dark art it is the
 * plain shadow it always was.
 */
@Composable
fun TextStyle.overArt(): TextStyle {
    val need = artNeed()
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { GlowMax.toPx() }
    return if (Themes.live.dark) onArt(need, px) else halo(need, px)
}

/** White words over art whatever the theme (a dark shadow always), growing with the art's brightness like [overArt]. */
@Composable
fun TextStyle.artText(): TextStyle {
    val need = artNeed()
    return onArt(need, with(androidx.compose.ui.platform.LocalDensity.current) { GlowMax.toPx() })
}

/** A light theme's halo: the ground around dark words, widening with [need]. */
fun TextStyle.halo(need: Float, maxBlurPx: Float): TextStyle =
    copy(shadow = Shadow(Palette.Night.copy(alpha = 0.9f + 0.1f * need), Offset.Zero, 10f + (maxBlurPx - 10f).coerceAtLeast(0f) * need))

/**
 * [base] (null: none) as a shadow that grows with [need] into a wide soft glow of [ink]: [base] itself at 0, so text
 * over dark art is drawn exactly as it was.
 */
fun artShadow(need: Float, base: Shadow?, maxBlurPx: Float, ink: Color = Color.Black): Shadow? {
    if (need <= 0f) return base
    val b = base ?: Shadow(ink.copy(alpha = 0f), Offset.Zero, 0f)
    return Shadow(
        ink.copy(alpha = b.color.alpha + (0.96f - b.color.alpha).coerceAtLeast(0f) * need),
        Offset(b.offset.x, b.offset.y + (1f - b.offset.y) * need),
        b.blurRadius + (maxBlurPx - b.blurRadius).coerceAtLeast(0f) * need,
    )
}
