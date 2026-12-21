package io.github.zahakj.tandem.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.data.CoverCandidate
import io.github.zahakj.tandem.data.CoverRule
import io.github.zahakj.tandem.data.CoverSource
import io.github.zahakj.tandem.data.Packaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * A game's cover filling its block edge to edge, in every view and for every system: the best of its real pictures
 * for the block's shape and size, cropped to it ([CoverRule], the rule and why). No case, band or title is drawn
 * round it. [size] is the block's size when it can't be measured (an unbounded parent). [only]: a picture the block
 * was already shaped to (Keep cover proportions), drawn as it is instead of choosing one. [onShown] runs once the
 * picture is drawn (or there is none).
 */
@Composable
fun GameCover(game: Game, size: Dp = 120.dp, fill: Boolean = false, only: CoverArts.Art? = null, onShown: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fallback = with(density) { size.roundToPx() }
        val w = if (constraints.hasBoundedWidth && constraints.maxWidth > 0) constraints.maxWidth else fallback
        val h = if (constraints.hasBoundedHeight && constraints.maxHeight > 0) constraints.maxHeight else fallback
        val arts = CoverArts.of(ctx, game)
        // Rounded so a block that grows a few px (a highlight's scale is a layer, not a size) keeps its answer.
        val bw = bucket(w); val bh = bucket(h)
        val fit = remember(arts, bw, bh, fill) { arts?.let { a -> CoverRule.choose(a.map { CoverCandidate(it.source, it.width, it.height) }, w, h, if (fill) Float.MAX_VALUE else CoverRule.MAX_FILL) } }
        when {
            only != null -> {
                Box(Modifier.fillMaxSize().background(coverGround(game)))
                AsyncImage(
                    coverRequest(ctx, only.file, bw, bh), game.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                    onSuccess = { onShown?.invoke() }, onError = { onShown?.invoke() },
                )
            }
            // Still reading the pictures' sizes (a moment, once per session): the box art, cropped where the rule will crop
            // it once it knows them ([BoxCrop]), so the picture does not jump inside its card when they arrive.
            arts == null -> {
                val box = remember(game.key, game.meta.box) { Libraries.of(game)?.box(game) }
                if (box != null) {
                    Box(Modifier.fillMaxSize().background(coverGround(game)))
                    AsyncImage(coverRequest(ctx, box, bw, bh), game.title, Modifier.fillMaxSize(), alignment = BoxCrop, contentScale = ContentScale.Crop)
                }
            }
            fit == null -> {
                PlainGameArt(game, Modifier.fillMaxSize())
                if (onShown != null) LaunchedEffect(game.key) { onShown() }
            }
            fit.whole -> WholeCover(arts[fit.index], w, h, game, onShown)
            else -> {
                val art = arts[fit.index]
                // Key art's crop is found in the picture: until it is (a moment, once per picture), the picture waits rather
                // than showing centred and then sliding over inside its card.
                val align: Alignment? = if (!fit.detect) BiasAlignment(fit.biasX, fit.biasY) else {
                    val aspect = w.toFloat() / h
                    val known = remember(art.file, (aspect * 20).toInt()) { ArtPick.knownAlignment(art.file, aspect) }
                    produceState(known, art.file, (aspect * 20).toInt()) {
                        if (value == null) value = withContext(Dispatchers.IO) { ArtPick.cropAlignment(art.file, aspect) }
                    }.value
                }
                // An opaque ground in the system's colour lies under the picture, so a cover with see-through parts (a
                // cut-out PNG, a faded scan) never shows the wallpaper through it, and the title on it only while the
                // picture decodes, so it never shows through a see-through cover either.
                var drawn by remember(art.file) { mutableStateOf(false) }
                Box(Modifier.fillMaxSize().background(coverGround(game)))
                if (!drawn) PlainGameArt(game, Modifier.fillMaxSize())
                if (align != null) AsyncImage(
                    coverRequest(ctx, art.file, bw, bh), game.title, Modifier.fillMaxSize(), alignment = align, contentScale = ContentScale.Crop,
                    onSuccess = { drawn = true; onShown?.invoke() }, onError = { onShown?.invoke() },
                )
            }
        }
    }
}

/** A picture too small to fill its block sharply: shown whole, enlarged at most [CoverRule.SOFT], over a blur of itself. */
@Composable
private fun WholeCover(art: CoverArts.Art, w: Int, h: Int, game: Game, onShown: (() -> Unit)?) {
    val ctx = LocalContext.current
    val density = LocalDensity.current
    val (dw, dh) = remember(art, w, h) { CoverRule.containSize(art.width, art.height, w, h) }
    val stamp = Images.stampOf(art.file.path)
    val small = remember(art.file, stamp) { ImageRequest.Builder(ctx).data(art.file).size(96).build() }
    // Opaque under the blur: a small picture never lets the wallpaper through round it.
    Box(Modifier.fillMaxSize().background(coverGround(game))) {
        AsyncImage(small, null, Modifier.fillMaxSize().blur(24.dp, BlurredEdgeTreatment.Rectangle).graphicsLayer { alpha = 0.8f }, contentScale = ContentScale.Crop)
        AsyncImage(
            coverRequest(ctx, art.file, bucket(dw), bucket(dh)), game.title,
            Modifier.align(Alignment.Center).size(with(density) { dw.toDp() }, with(density) { dh.toDp() }).softEdges(0.05f),
            contentScale = ContentScale.Fit, onSuccess = onShown?.let { f -> { _ -> f() } }, onError = onShown?.let { f -> { _ -> f() } },
        )
    }
}

/**
 * What lies under every cover: an opaque wash of the system's colour deepened into the theme's night, so a see-through
 * cover (a cut-out icon, a faded scan, the blur round a small picture) reads as one solid card on any wallpaper.
 */
internal fun coverGround(game: Game): Brush {
    val c = SystemColors.of(game.platform.id).copy(alpha = 1f)
    val night = Palette.Night.copy(alpha = 1f)
    return Brush.linearGradient(listOf(androidx.compose.ui.graphics.lerp(c, night, 0.45f), androidx.compose.ui.graphics.lerp(c, night, 0.78f)))
}

/**
 * A box picture's crop worked out from the picture as drawn ([CoverRule.boxBiasY]): the same place the rule puts it
 * once the pictures' sizes are read, for the first frames before they are.
 */
internal object BoxCrop : Alignment {
    override fun align(size: IntSize, space: IntSize, layoutDirection: LayoutDirection): IntOffset =
        BiasAlignment(0f, CoverRule.boxBiasY(size.width, size.height, space.width, space.height, slack = 0.01f)).align(size, space, layoutDirection)
}

private fun bucket(px: Int) = ((px + 31) / 32) * 32

/**
 * A request decoding [file] to cover a [w] x [h] px block (FILL: a wide picture cropped into a tall block is decoded
 * at the block's height, not shrunk to fit its width and then blown up).
 */
private fun coverRequest(ctx: Context, file: File, w: Int, h: Int): ImageRequest {
    // The save count (Images.stampOf) in the key: a new box saved over this path is a new request, so it shows at once.
    val key = "cover:${file.path}:${w}x$h#" + Images.stampOf(file.path)
    return ImageRequest.Builder(ctx).data(file).size(w.coerceAtLeast(1), h.coerceAtLeast(1)).scale(coil.size.Scale.FILL)
        .precision(coil.size.Precision.INEXACT).memoryCacheKey(key).crossfade(160).build()
}

/**
 * Every game's cover pictures with their sizes ([io.github.zahakj.tandem.PlatformLibrary.coverPictures]), read from
 * the pictures' headers in the background. The first game asked for reads the whole library in one pass (a header is
 * a few hundred bytes), so a grid or carousel finds its covers ready. A game's list is read again when its details
 * pick other art or the library is scanned again, and [forget] drops one game's list when a picture of it is saved.
 *
 * One reader works at a time ([ReadQueue]). A scrape saves several pictures a second; each used to drop every game's
 * list, and the next cover drawn started another pass over the whole library. With a big system those passes took
 * longer than the saves between them: they filled every Dispatchers.IO thread (Coil's too, so covers stopped
 * loading) and piled up until the app ran out of memory (#47).
 */
object CoverArts {
    class Art(val file: File, val source: CoverSource, val width: Int, val height: Int) {
        /** Width over height, held between [MIN_RATIO] and [MAX_RATIO] so a banner or a strip never makes a card absurd. */
        val ratio: Float get() = (width.toFloat() / height).coerceIn(MIN_RATIO, MAX_RATIO)

        /** The largest block of this picture's [ratio] that fits inside [maxW] x [maxH]. */
        fun fit(maxW: Dp, maxH: Dp): DpSize =
            if (ratio > maxW / maxH) DpSize(maxW, maxW / ratio) else DpSize(maxH * ratio, maxH)
    }

    private const val MIN_RATIO = 0.5f
    private const val MAX_RATIO = 1.8f

    private class Size(val modified: Long, val length: Long, val dims: IntArray)

    // Touched on the main thread only.
    private val known = HashMap<String, MutableState<List<Art>?>>()
    /**
     * Each game's list as last read, by game key: shown while it is read again. A fresh scan replacing the libraries
     * (a moment after a cold start, over the scan cache) changes every [id]; with nothing to show meanwhile, a card fell
     * back to its plain box picture for a frame or two and then back to its chosen cover, a flash.
     */
    private val last = HashMap<String, List<Art>>()
    private val sizes = ConcurrentHashMap<String, Size>()
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private var warmedFor: Any? = null
    private val queue = ReadQueue<String, Pair<Game, MutableState<List<Art>?>>> { batch, done ->
        inBackground({
            for ((g, state) in batch) {
                val list = runCatching { look(g) }.getOrDefault(emptyList())
                main.post { last[g.key] = list; state.value = list }
            }
        }, done)
    }

    private fun id(g: Game): String {
        val m = g.meta
        return g.key + "\u0000" + m.box + "\u0000" + m.hero + "\u0000" + m.titleScreen + "\u0000" + m.screenshot + "\u0000" +
            System.identityHashCode(Libraries.of(g))
    }

    /**
     * The picture a card keeping its cover's proportions takes its shape from: the best box-like one (a box beats key
     * art, a bigger copy beats a smaller one), or the best of the rest when the game has no box.
     */
    fun shapeOf(arts: List<Art>): Art? = CoverRule.shapeIndex(arts.map { CoverCandidate(it.source, it.width, it.height) })?.let { arts[it] }

    /** [g]'s pictures; while they are read again, the ones read last time ([last]); null only before the first read. */
    fun of(ctx: Context, g: Game): List<Art>? {
        known[id(g)]?.let { return it.value ?: last[g.key] }
        val libs = Libraries.all
        val todo = if (warmedFor !== libs) { warmedFor = libs; listOf(g) + Libraries.games } else listOf(g)
        read(todo)
        return known[id(g)]?.value ?: last[g.key]
    }

    /**
     * Forgets the list of the game [gameKey], which just got the picture [path] (its size, or which picture is newest,
     * changed), and of any other game showing that file (two copies of a game share their pictures' names).
     */
    fun forget(gameKey: String, path: String) {
        val prefix = gameKey + "\u0000"
        main.post { known.entries.removeAll { (id, list) -> id.startsWith(prefix) || list.value?.any { it.file.path == path } == true } }
    }

    private fun read(games: List<Game>) {
        for (g in games) {
            val id = id(g)
            if (id in known) continue
            val state = mutableStateOf<List<Art>?>(null)
            known[id] = state
            queue.add(id, g to state)
        }
    }

    private fun look(g: Game): List<Art> {
        val lib = Libraries.of(g) ?: return emptyList()
        val spec = Cases.spec(g)
        return lib.coverPictures(g).mapNotNull { (f, source) ->
            val s = size(f) ?: return@mapNotNull null
            // A picture in a box-front folder shaped nothing like the system's box (a square store icon saved as a
            // Switch box front) is box art, not a scan.
            val real = if (source == CoverSource.Scan && !Packaging.isScan(s[0].toFloat() / s[1], spec, fromScans = true)) CoverSource.Box else source
            Art(f, real, s[0], s[1])
        }
    }

    private fun size(f: File): IntArray? {
        // One entry per path, checked against the file: a scrape saving over a picture replaces its entry, never adds one.
        val modified = f.lastModified()
        val length = f.length()
        sizes[f.path]?.takeIf { it.modified == modified && it.length == length }?.let { return it.dims }
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(f.path, o) }
        if (o.outWidth <= 0 || o.outHeight <= 0) return null
        return intArrayOf(o.outWidth, o.outHeight).also { sizes[f.path] = Size(modified, length, it) }
    }
}
