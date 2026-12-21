package io.github.zahakj.tandem.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.transform.Transformation
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.Game
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Only an actual game can take over the wallpaper. Systems and folders keep the user's theme. */
@Composable
internal fun BoxScope.PrismAtmosphere(
    entry: HomeEntry, accent: Color, still: Boolean, focused: Boolean,
    w: Dp, h: Dp, railY: Dp, axis: Dp, selectedY: Dp,
) {
    if (w.value <= 0f || h.value <= 0f) return
    val live = rememberAmbient(!still && focused && Motion.style != AnimationStyle.Minimal &&
        !Nav.overlayOpen && Layers.top == null, livelyOnly = true)
    val rtl = isRtl
    PrismGameBackdrop(entry.game, w, h, still)

    Image(remember { prismSilk() }, null,
        Modifier.offset(y = h * 0.39f).fillMaxWidth().height(h * 0.55f).graphicsLayer {
            val phase = if (live) Ambient.pingPong(6500, lively = true) - 0.5f else 0f
            translationY = size.height * phase * 0.1f
            scaleY = 1f + phase * 0.15f
            scaleX = if (rtl) -1f else 1f
        }, colorFilter = ColorFilter.tint(accent), contentScale = ContentScale.FillBounds)
    for (y in listOf(railY, selectedY)) {
        val r = h * if (y == railY) 0.16f else 0.245f
        Spacer(Modifier.offset(x = axis - r, y = y - r).size(r * 2)
            .background(Brush.radialGradient(listOf(accent.copy(alpha = 0.33f), accent.copy(alpha = 0f)))))
    }
}

@Composable
internal fun prismBackdropSize(w: Dp, h: Dp): IntSize {
    val scale = minOf(LocalDensity.current.density, 1280f / maxOf(w.value, h.value))
    return IntSize((w.value * scale).roundToInt().coerceAtLeast(1), (h.value * scale).roundToInt().coerceAtLeast(1))
}

internal fun prismBackdropRequest(context: Context, file: File, size: IntSize, rtl: Boolean, stamp: Int) =
    ImageRequest.Builder(context).data(file).size(size.width, size.height)
        .allowHardware(false).transformations(PrismBackdrop(size.width, size.height, rtl, stamp)).build()

@Composable
private fun PrismGameBackdrop(game: Game?, w: Dp, h: Dp, still: Boolean) {
    val context = LocalContext.current
    val slot = LocalScreenSlot.current
    val rtl = isRtl
    val home = Nav.route == Route.Home
    // The highlighted game's art whatever else holds the focus (a system bar button above the list) and behind any
    // screen opened from here. Nothing here reads TopBarFocus.held: it is a plain counter that recomposes nothing.
    val showGame = game != null
    val file = remember(game, game?.meta, Libraries.all, slot) {
        game?.let { g ->
            Libraries.of(g)?.let { lib ->
                lib.pinned(g, bottom = slot == ScreenSlot.Bottom) ?: lib.keyArt(g)
            }
        }
    }
    val stamp = file?.let { Images.stampOf(it.path) } ?: 0
    val size = prismBackdropSize(w, h)
    // Changing selection cancels only the pending decode. Keep the last result on screen
    // while scrolling, and start the first load as soon as the console opens.
    val ready by produceState<Bitmap?>(null, game?.key, file, stamp, size, rtl, still, showGame) {
        if (!still && value != null && showGame) delay(85)
        value = file?.let {
            val request = prismBackdropRequest(context, it, size, rtl, stamp)
            val result = context.imageLoader.execute(request) as? SuccessResult
            (result?.drawable as? BitmapDrawable)?.bitmap
        }
    }
    val opacity = remember { Animatable(0f) }
    val blend = remember { Animatable(0f) }
    var base by remember { mutableStateOf<Bitmap?>(null) }
    var incoming by remember { mutableStateOf<Bitmap?>(null) }
    val minimal = Motion.style == AnimationStyle.Minimal
    val themeFadeMs = if (minimal) 80 else 120
    // Kept while another screen is in front (the home isn't drawn then): shown again, its first frame has the art.
    LaunchedEffect(ready, still) {
        val target = ready
        if (still) {
            base = target
            incoming = null
            opacity.snapTo(if (target == null) 0f else 1f)
        } else if (target == null) {
            if (base != null) opacity.animateTo(0f, tween(themeFadeMs))
            base = null
            incoming = null
        } else {
            if (base == null) base = target
            if (opacity.value < 1f) launch { opacity.animateTo(1f, tween(themeFadeMs)) }

            // Finish or reverse an interrupted blend before reusing the upper layer.
            if (incoming != null) {
                val reverse = base === target
                blend.animateTo(if (reverse) 0f else 1f, tween(65))
                if (!reverse) base = incoming
                incoming = null
            }
            if (base !== target) {
                blend.snapTo(0f)
                incoming = target
                blend.animateTo(1f, tween(if (minimal) 120 else 260))
                base = target
                incoming = null
            }
        }
    }
    val opaque by remember { derivedStateOf { opacity.value >= 1f } }
    WallpaperCover.Cover(slot, home && opaque && base != null)
    // Both textures are opaque. Only the one on top fades during a game-to-game swap.
    // Measured once (ArtLights) for the band under the lists, which deepens over bright art (PrismHome).
    val report = rememberArtReport(file)
    base?.let {
        Image(remember(it) { it.asImageBitmap() }, null, Modifier.fillMaxSize().then(report).graphicsLayer {
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = opacity.value
        }, contentScale = ContentScale.FillBounds)
    }
    incoming?.let {
        Image(remember(it) { it.asImageBitmap() }, null, Modifier.fillMaxSize().graphicsLayer {
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = opacity.value * blend.value
        }, contentScale = ContentScale.FillBounds)
    }
}

// Bake the crop and contrast into one opaque texture on Coil's worker. Keep the upper
// artwork bright, with a darker strip under the titles and a soft shadow behind the icons.
private class PrismBackdrop(
    private val width: Int, private val height: Int, private val rtl: Boolean, stamp: Int,
) : Transformation {
    override val cacheKey = "prism-backdrop:$width:$height:$rtl:$stamp"

    override suspend fun transform(input: Bitmap, size: coil.size.Size): Bitmap {
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(result)
        val w = width.toFloat()
        val h = height.toFloat()
        val zoom = maxOf(w / input.width, h / input.height)
        val x = (w - input.width * zoom) / 2
        val y = (h - input.height * zoom) / 2
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        canvas.drawColor(0xff10121c.toInt())
        canvas.drawBitmap(input, null, android.graphics.RectF(x, y, w - x, h - y), paint)
        paint.shader = LinearGradient(0f, 0f, 0f, h,
            intArrayOf(0x4B050812, 0x0C050812, 0x32050812, 0x9E050812.toInt(),
                0xA3050812.toInt(), 0x66050812, 0x8B050812.toInt()),
            floatArrayOf(0f, 0.2f, 0.36f, 0.55f, 0.69f, 0.86f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = LinearGradient(if (rtl) w else 0f, 0f, if (rtl) 0f else w, 0f,
            intArrayOf(0x73050812, 0x53050812, 0x00050812), floatArrayOf(0f, 0.24f, 0.76f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        return result.onGpu()
    }
}

// Rasterize once to a 416 KiB alpha mask. Drawing all the translucent curves on every frame
// competes with the other screen's artwork on the Duo.
private fun prismSilk(): ImageBitmap {
    val mask = ImageBitmap(1024, 416, ImageBitmapConfig.Alpha8)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(mask), Size(1024f, 416f)) {
        val w = size.width
        val h = size.height
        val light = Brush.horizontalGradient(
            0f to Color.White.copy(alpha = 0.6f), 0.4f to Color.White.copy(alpha = 0.05f),
            0.72f to Color.White.copy(alpha = 0.44f), 1f to Color.White)
        for (i in 0..14) {
            val t = i / 14f
            val strand = Path().apply {
                moveTo(0f, h * (0.21f + 0.16f * t))
                cubicTo(w * 0.34f, h * (0.05f - 0.32f * t),
                    w * 0.43f, h * (1.42f - 0.42f * t), w, h * (0.25f + 0.37f * t))
            }
            drawPath(strand, light, 0.035f, Stroke(h * 0.065f))
            drawPath(strand, light, if (i == 0) 0.67f else 0.24f - 0.014f * i, Stroke(1.25f))
        }
    }
    return mask
}

/**
 * A copy of a picture made on Coil's worker as a hardware bitmap: it goes to the GPU there, once, instead of on the
 * render thread in the frame that first draws it (a 1280-wide backdrop was a few MB uploaded mid-glide, a dropped
 * frame on every system or game change). Only for pictures nothing reads back.
 */
internal fun Bitmap.onGpu(): Bitmap =
    if (android.os.Build.VERSION.SDK_INT >= 26 && config != Bitmap.Config.HARDWARE) copy(Bitmap.Config.HARDWARE, false) ?: this else this
