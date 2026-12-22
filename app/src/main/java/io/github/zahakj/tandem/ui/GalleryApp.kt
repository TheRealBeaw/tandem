package io.github.zahakj.tandem.ui

import android.os.Environment
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideIn
import androidx.compose.animation.slideOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.DateKind
import io.github.zahakj.tandem.Dates
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.GalleryLight
import io.github.zahakj.tandem.data.GalleryTimeline
import io.github.zahakj.tandem.data.MediaKind
import io.github.zahakj.tandem.data.ShotPicks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

/*
 * Gallery: screenshots from the ROMs folder, emulators' own screenshot folders and Android's, and the companion's
 * clips, matched to the game each one belongs to (by file or folder name). It uses both screens like a darkroom:
 *  - It opens on the shelf: every album a pile of prints on the other screen (AlbumWall), the highlighted pile played
 *    as a slow reel on the top screen (AlbumReel). A dives into a pile, B comes back out.
 *  - In an album the top screen is the stage (Stage): the highlighted picture as a print on its own light, growing
 *    to the whole screen and on to 4x with A; clips play inline. The other screen is the contact sheet (Timeline):
 *    even thumbnails by day and game (GalleryTimeline), an index card at the head of each group, a date scrubber
 *    and the button hints.
 *  - Both screens are lit by the highlighted picture (GalleryAura), worked out once a picture and never blurred live.
 * Y has the options: favourite, share, slideshow, wallpaper, game art, select, delete.
 */

/** One screenshot, or a clip. */
class Shot(val file: File, val time: Long, val source: String, val game: Game?) {
    val video: Boolean get() = file.extension.equals("mp4", ignoreCase = true)
}

object Gallery {
    /** Where screenshots usually land, relative to the shared storage root. Missing folders are skipped. */
    private val FOLDERS = listOf(
        "ROMs/screenshots" to "Tandem", io.github.zahakj.tandem.GameClip.DIR to "Tandem", "RetroArch/screenshots" to "RetroArch", "Pictures/Screenshots" to "Android",
        "DCIM/Screenshots" to "Android", "Pictures/RetroArch" to "RetroArch", "PSP/SCREENSHOT" to "PPSSPP",
        "citra-emu/screenshots" to "Citra", "lime3ds-emu/screenshots" to "Lime3DS", "Azahar/screenshots" to "Azahar",
        "duckstation/screenshots" to "DuckStation", "AetherSX2/snaps" to "AetherSX2", "NetherSX2/snaps" to "NetherSX2",
        "dolphin-mmjr/ScreenShots" to "Dolphin", "Dolphin/ScreenShots" to "Dolphin", "mupen64plus/screenshots" to "Mupen64",
        "Pictures/Dolphin" to "Dolphin", "Pictures/Eden" to "Eden", "Pictures/yuzu" to "Yuzu", "Pictures/Citron" to "Citron",
        "Pictures/Winlator" to "Winlator", "melonDS/screenshots" to "melonDS", "Pictures/Vita3K" to "Vita3K",
    )
    private val IMAGE = setOf("png", "jpg", "jpeg", "webp", "mp4")
    private const val MAX = 3000

    /** Scans every folder (blocking: call off the main thread). Newest first. */
    fun scan(): List<Shot> {
        val root = Environment.getExternalStorageDirectory()
        val out = ArrayList<Pair<File, String>>()
        val seen = HashSet<String>()
        for ((rel, label) in FOLDERS) {
            val dir = File(root, rel)
            if (!dir.isDirectory) continue
            dir.walkTopDown().maxDepth(3).filter { it.isFile && it.extension.lowercase() in IMAGE && !it.name.startsWith(".") }.forEach { f ->
                if (out.size < MAX && seen.add(f.canonicalPath)) out += f to label
            }
        }
        // Matched against every game, so screenshots of hidden games can be left out too (unless they are showing).
        val matcher = Matcher(Libraries.games)
        return out.map { (f, label) -> Shot(f, f.lastModified(), label, matcher.match(f)) }
            .filter { it.game == null || io.github.zahakj.tandem.Privacy.canShow(it.game) }.sortedByDescending { it.time }
    }

    /** Matches a screenshot's name (or its folder's) to a game: the longest game title or file name it starts with. */
    private class Matcher(games: List<Game>) {
        private val names: List<Pair<String, Game>> = games.flatMap { g -> listOf(normalize(g.title) to g, normalize(g.stem) to g) }
            .filter { it.first.length >= 4 }.sortedByDescending { it.first.length }

        fun match(f: File): Game? {
            val stem = normalize(f.nameWithoutExtension)
            val parent = normalize(f.parentFile?.name.orEmpty())
            for ((n, g) in names) if (stem.startsWith(n) || parent == n) return g
            return null
        }
    }

    var version by mutableIntStateOf(0)
}

/** The pictures marked ★, by path, kept in Tandem's own preferences. */
object GalleryFavs {
    private const val PREFS = "gallery"
    private const val KEY = "favs"
    private var loaded = false

    var paths by mutableStateOf<Set<String>>(emptySet())
        private set

    private fun prefs() = Tx.context.applicationContext.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)

    fun load() {
        if (loaded) return
        loaded = true
        paths = prefs().getStringSet(KEY, null)?.toSet().orEmpty()
    }

    fun has(path: String): Boolean = path in paths

    /** Marks [all] ★ ([on]) or not, and says so. */
    fun set(all: Collection<String>, on: Boolean) {
        load()
        paths = if (on) paths + all else paths - all.toSet()
        prefs().edit().putStringSet(KEY, HashSet(paths)).apply()
        if (on) Sounds.favorite() else Sounds.toggle(false)
        Toasts.show(Tx.s(if (on) R.string.apps_gallery_faved else R.string.apps_gallery_unfaved))
    }

    /** Forgets the ones whose files are gone (after a delete). */
    fun drop(gone: Collection<String>) {
        if (gone.none { it in paths }) return
        paths = paths - gone.toSet()
        prefs().edit().putStringSet(KEY, HashSet(paths)).apply()
    }
}

/**
 * An album on the shelf: [count] pictures and clips ([clips] of them clips), its newest as [cover], the newest three
 * as its [pile], the stills its [reel] plays on the top screen, a [medal] (1 gold, 2 silver, 3 bronze) for the
 * most-shot games, and a line about it ([blurb]) for the collections.
 */
class GalleryAlbum(
    val id: String, val title: String, val count: Int, val cover: Shot?, val color: Color, val glyph: Glyph, val game: Game? = null,
    val pile: List<Shot> = listOfNotNull(cover), val reel: List<Shot> = listOfNotNull(cover), val clips: Int = 0, val medal: Int = 0, val blurb: String? = null,
)

/** What the Gallery shows: the arranged album, its groups, and where each picture is. */
class GalleryView(val shots: List<Shot>, val sections: List<GalleryTimeline.Section>) {
    val index: Map<String, Int> = HashMap<String, Int>(shots.size * 2).also { m -> shots.forEachIndexed { i, s -> m[s.file.path] = i } }
}

/** The Gallery's state, shared by both screens: the top one drives it with the buttons, the other one draws the browser. */
object GalleryUi {
    const val ID = "gallery"
    val route: String get() = Route.Tool(ID).key
    /** The focus route of the top screen's picture (the picture under the highlight is [atPath], kept on [route]). */
    const val HERO_ROUTE = "gallery:hero"
    /** The size the grid's thumbnails decode at: the top screen shows the same picture from the cache at once. */
    const val THUMB_PX = 320

    var shots by mutableStateOf<List<Shot>?>(null)
    var album by mutableStateOf(GalleryTimeline.ALL)
    var atPath by mutableStateOf<String?>(null)
    private var lastIndex = 0

    var albumsOpen by mutableStateOf(false)
    var albumAt by mutableStateOf<String?>(null)
    var selecting by mutableStateOf(false)
    var picks by mutableStateOf(emptySet<String>())
    var menu by mutableStateOf(false)
    var slideshow by mutableStateOf(false)
    /** A clip playing with its sound (A on a clip). */
    var playing by mutableStateOf(false)
    /** How far in the picture is: 0 the framed print, 1 the whole screen, then 2 and 4 times that. And where it is moved to, in pixels of the top screen. */
    var zoom by mutableFloatStateOf(0f)
    var pan by mutableStateOf(Offset.Zero)
    /** A finger is zooming or dragging the picture: it follows at once instead of springing after. */
    var touching by mutableStateOf(false)
    /** The framed print and the whole top screen, in pixels, as the stage last laid them out. */
    var print = IntSize.Zero
    var room = IntSize.Zero
    /** Each picture's shape (width over height) once it has loaded, so its print is its shape from the first frame next time. */
    val ratios = HashMap<String, Float>()
    /** The way the highlight last went (along the order, and by rows), for the print's slide in. */
    var movedX = 0
    var movedY = 0

    val zoomed: Boolean get() = zoom > 0.01f

    /** The scale at which the framed print fills the whole screen. */
    val fill: Float
        get() = if (print.width <= 0 || print.height <= 0 || room.width <= 0) 1.3f
        else minOf(room.width.toFloat() / print.width, room.height.toFloat() / print.height).coerceAtLeast(1.02f)

    /** The print's real scale at [zoom], and back. */
    fun scaleAt(zoom: Float): Float = if (zoom <= 1f) 1f + (fill - 1f) * zoom else fill * zoom
    fun zoomAt(scale: Float): Float = if (scale <= fill) ((scale - 1f) / (fill - 1f)).coerceIn(0f, 1f) else scale / fill

    /** [pan] kept so the picture at [zoom] never leaves an edge of the screen bare (nowhere to go until it is bigger than the screen). */
    fun clampPan(pan: Offset, zoom: Float): Offset {
        val k = scaleAt(zoom)
        val mx = ((print.width * k - room.width) / 2f).coerceAtLeast(0f)
        val my = ((print.height * k - room.height) / 2f).coerceAtLeast(0f)
        return Offset(pan.x.coerceIn(-mx, mx), pan.y.coerceIn(-my, my))
    }

    fun zoomTo(to: Float) { zoom = to; pan = clampPan(pan, to) }

    /** A on the highlighted picture: use it (picking), tick it (selecting), play a clip over the whole screen, or the next zoom step. */
    fun primary() {
        val s = current() ?: return
        when {
            selecting -> togglePick(s.file.path)
            picking -> if (!s.video) ImagePick.pick(s.file)
            s.video -> { playing = !playing; zoomTo(if (playing) 1f else 0f); Sounds.select(); Feel.thump() }
            // The print, the whole screen, twice, four times, and back.
            else -> { zoomTo(if (zoom < 0.5f) 1f else if (zoom < 1.5f) 2f else if (zoom < 3f) 4f else 0f); Sounds.select(); Feel.thump() }
        }
    }

    fun startSlideshow() { pan = Offset.Zero; zoom = 1f; playing = false; slideshow = true }

    fun stopSlideshow() { slideshow = false; zoomTo(0f) }
    /** Columns of the browser's grid, as the other screen lays it out. */
    var cols by mutableIntStateOf(4)
    /** When the date last jumped (a trigger, the scrubber), for the month bubble. */
    var jumpedAt by mutableLongStateOf(0L)

    val active: Boolean get() = Nav.route == Route.Tool(ID)
    val picking: Boolean get() = ImagePick.request != null

    /** The top bar steps away: the picture zoomed, a clip playing, the slideshow. */
    val immersive: Boolean get() = active && (zoomed || slideshow || playing)

    private val zone: ZoneId get() = ZoneId.systemDefault()

    private fun item(s: Shot): GalleryTimeline.Item {
        val day = Instant.ofEpochMilli(s.time).atZone(zone).toLocalDate().toEpochDay()
        return GalleryTimeline.Item(s.file.path, s.time, day, s.game?.key, s.game?.platform?.id, s.video)
    }

    /** What album [id] holds now. */
    fun contents(id: String): List<Shot> = filtered(shots.orEmpty(), id)

    private fun filtered(all: List<Shot>, id: String): List<Shot> {
        val pool = if (picking) all.filter { !it.video } else all
        val today = java.time.LocalDate.now(zone)
        val byPath = pool.associateBy { it.file.path }
        return GalleryTimeline.filter(pool.map(::item), id, GalleryFavs.paths, today.year, today.monthValue, today.dayOfMonth, today.toEpochDay()) {
            val d = Instant.ofEpochMilli(it.time).atZone(zone).toLocalDate(); Triple(d.year, d.monthValue, d.dayOfMonth)
        }.mapNotNull { byPath[it.path] }
    }

    val view: GalleryView by derivedStateOf {
        val all = shots.orEmpty()
        val shown = filtered(all, album)
        val byPath = shown.associateBy { it.file.path }
        val a = GalleryTimeline.arrange(shown.map(::item))
        GalleryView(a.items.map { byPath.getValue(it.path) }, a.sections)
    }

    /** The shelf of albums, in its groups: the collections, the games, the systems. */
    val albums: Pair<List<GalleryAlbum>, List<GalleryTimeline.Section>> by derivedStateOf {
        // Newest first, as the scan leaves them; every album's list keeps that order.
        val all = shots.orEmpty().let { s -> if (picking) s.filter { !it.video } else s }
        val items = all.map(::item)
        val out = ArrayList<GalleryAlbum>()
        val sections = ArrayList<GalleryTimeline.Section>()
        fun group(list: List<GalleryAlbum>) { if (list.isNotEmpty()) { sections += GalleryTimeline.Section(out.size, list.size, sections.size.toLong(), null); out += list } }
        fun album(id: String, title: String, list: List<Shot>, color: Color, glyph: Glyph, game: Game? = null, medal: Int = 0, blurb: String? = null): GalleryAlbum {
            val stills = ArrayList<Shot>(REEL)
            for (s in list) if (!s.video) { stills += s; if (stills.size == REEL) break }
            return GalleryAlbum(id, title, list.size, list.firstOrNull(), color, glyph, game, list.take(3), stills.ifEmpty { list.take(1) }, list.count { it.video }, medal, blurb)
        }
        val favs = filtered(all, GalleryTimeline.FAVS)
        val today = filtered(all, GalleryTimeline.ON_THIS_DAY)
        val recent = filtered(all, GalleryTimeline.RECENT)
        val clips = all.filter { it.video }
        group(listOfNotNull(
            album(GalleryTimeline.ALL, Tx.s(R.string.apps_gallery_album_all), all, Palette.Peach, Glyph.Image, blurb = Tx.s(R.string.apps_gallery_blurb_all)),
            // This week, when it is some of the pictures and not all of them.
            recent.takeIf { it.isNotEmpty() && it.size < all.size }?.let { album(GalleryTimeline.RECENT, Tx.s(R.string.apps_gallery_album_recent), it, Palette.Mint, Glyph.Sparkle, blurb = Tx.s(R.string.apps_gallery_blurb_recent)) },
            today.takeIf { it.isNotEmpty() }?.let { album(GalleryTimeline.ON_THIS_DAY, Tx.s(R.string.apps_gallery_album_today), it, Palette.Lavender, Glyph.Calendar, blurb = Tx.s(R.string.apps_gallery_blurb_today)) },
            // No empty pile on the shelf: Favorites shows up with the first ★.
            favs.takeIf { it.isNotEmpty() }?.let { album(GalleryTimeline.FAVS, Tx.s(R.string.apps_gallery_album_favs), it, Palette.Butter, Glyph.Star, blurb = Tx.s(R.string.apps_gallery_blurb_favs)) },
            clips.takeIf { it.isNotEmpty() && all.any { !it.video } }?.let {
                album(GalleryTimeline.SHOTS, Tx.s(R.string.apps_gallery_album_shots), all.filter { s -> !s.video }, Palette.Sky, Glyph.Image, blurb = Tx.s(R.string.apps_gallery_blurb_shots))
            },
            clips.takeIf { it.isNotEmpty() }?.let { album(GalleryTimeline.CLIPS, Tx.s(R.string.apps_gallery_album_clips), it, Palette.Mint, Glyph.Film, blurb = Tx.s(R.string.apps_gallery_blurb_clips)) },
        ))
        val byGame = all.groupBy { it.game?.key }
        val games = GalleryTimeline.gameAlbums(items)
        // The three games with the most captures (two at least) stand on the podium.
        val podium = games.filter { it.count >= 2 }.sortedByDescending { it.count }.take(3).map { it.id }
        group(games.mapNotNull { a ->
            val key = GalleryTimeline.gameOf(a.id) ?: return@mapNotNull null
            val g = Libraries.byKey(key) ?: return@mapNotNull null
            album(a.id, g.title, byGame[key].orEmpty(), SystemColors.of(g.platform.id), Glyph.Gamepad, g, medal = podium.indexOf(a.id) + 1)
        })
        val systems = GalleryTimeline.systemAlbums(items)
        if (systems.size > 1) {
            val bySystem = all.groupBy { it.game?.platform?.id }
            group(systems.mapNotNull { a ->
                val id = GalleryTimeline.systemOf(a.id) ?: return@mapNotNull null
                album(a.id, Libraries.byId(id)?.platform?.name ?: id, bySystem[id].orEmpty(), SystemColors.of(id), Glyph.Cartridge)
            })
        }
        out to sections
    }

    /** How many pictures an album's reel on the top screen turns through. */
    private const val REEL = 6

    /** The album's name, for the browser's header and the menus. */
    fun albumTitle(id: String): String = albums.first.firstOrNull { it.id == id }?.title ?: when {
        id == GalleryTimeline.FAVS -> Tx.s(R.string.apps_gallery_album_favs)
        else -> Tx.s(R.string.apps_gallery_album_all)
    }

    /** The highlighted picture's place in [view]. */
    fun at(): Int {
        val v = view
        if (v.shots.isEmpty()) return -1
        return atPath?.let { v.index[it] } ?: lastIndex.coerceIn(0, v.shots.size - 1)
    }

    fun current(): Shot? = view.shots.getOrNull(at())

    /** The highlight goes to picture [i]; [mx] and [my] say which way that was (the print slides in from there). */
    fun go(i: Int, sound: Boolean = true, mx: Int = 0, my: Int = 0) {
        val s = view.shots.getOrNull(i) ?: return
        if (s.file.path == atPath) return
        movedX = mx; movedY = my
        atPath = s.file.path
        lastIndex = i
        // Over the whole screen it stays there from picture to picture (and the slideshow always is); further in, it steps back out.
        zoom = if (slideshow || (zoom > 0.99f && zoom < 1.01f && !playing)) 1f else 0f
        pan = Offset.Zero; playing = false
        FocusMemory.remember(route, s.file.path)
        if (sound) Sounds.move()
    }

    fun step(dx: Int, dy: Int) {
        val from = at()
        val to = GalleryTimeline.move(view.sections, from, cols, dx, dy) { GalleryTimeline.lead(it, cols) }
        if (to >= 0) go(to, mx = if (dy == 0) dx else 0, my = dy)
    }

    /** L1 / R1 and L2 / R2: a page's sound and tick, and the day's name by the scrubber. */
    private fun jump(to: Int, dir: Int) {
        if (to == at()) return
        go(to, sound = false, my = dir)
        Sounds.page()
        jumpedAt = android.os.SystemClock.uptimeMillis()
    }

    fun jumpGroup(dir: Int) = jump(GalleryTimeline.jumpGroup(view.sections, at(), dir), dir)

    fun jumpDay(dir: Int) = jump(GalleryTimeline.jumpDay(view.sections, at(), dir), dir)

    // --- Albums ---

    fun albumIndex(): Int = albums.first.indexOfFirst { it.id == albumAt }.coerceAtLeast(0)

    /** Set by whoever opens the Gallery on one picture (the system bar's panel): it opens on that picture, not on the shelf. */
    var landOn: String? = null
    private var landed = false
    /** The Gallery opened on its shelf this visit: B in an album comes back to it, and B on it leaves. */
    var shelfHome by mutableStateOf(false)

    /**
     * Where the Gallery opens, once its pictures are known: on the shelf of albums when there is one worth the name
     * (three piles or more), else straight on the pictures; and always on the pictures when one was asked for or a
     * picture is being picked for something.
     */
    fun land() {
        val all = shots ?: return
        if (landed) return
        landed = true
        val on = landOn
        landOn = null
        if (on != null) { atPath = on; return }
        if (picking || all.isEmpty() || albums.first.size < 3) return
        shelfHome = true
        albumAt = GalleryTimeline.ALL
        albumsOpen = true
    }

    fun openAlbums(back: Boolean = false) {
        albumAt = album
        albumsOpen = true
        zoom = 0f; pan = Offset.Zero; playing = false
        if (back) Sounds.back() else Sounds.menuOpen()
    }

    fun closeAlbums() { albumsOpen = false; Sounds.menuClose() }

    fun moveAlbum(dx: Int, dy: Int, cols: Int = 3) {
        val (list, sections) = albums
        val to = GalleryTimeline.move(sections, albumIndex(), cols, dx, dy)
        list.getOrNull(to)?.let { if (it.id != albumAt) { albumAt = it.id; Sounds.move() } }
    }

    fun jumpAlbumGroup(dir: Int) {
        val (list, sections) = albums
        list.getOrNull(GalleryTimeline.jumpGroup(sections, albumIndex(), dir))?.let { if (it.id != albumAt) { albumAt = it.id; Sounds.move() } }
    }

    /** A on a pile: into it, on its newest picture, or where you were when it is the album you just came out of. */
    fun openAlbum(id: String) {
        val back = id == album
        album = id
        albumsOpen = false
        movedX = 0; movedY = 0
        if (!back || atPath?.let { view.index.containsKey(it) } != true) {
            atPath = null; lastIndex = 0
            view.shots.firstOrNull()?.let { atPath = it.file.path }
        }
        Sounds.select()
        Feel.thump()
    }

    // --- Selecting ---

    fun startSelecting(path: String?) {
        if (picking) return
        selecting = true; picks = emptySet(); playing = false
        path?.let { picks = setOf(it) }
        Sounds.select()
    }

    fun stopSelecting() { selecting = false; picks = emptySet() }

    fun togglePick(path: String) { picks = ShotPicks.toggle(picks, path); Sounds.toggle(path in picks) }

    /** X while selecting: the whole group of the highlighted picture in, or out when it all is already. */
    fun toggleGroup() {
        val v = view
        val si = GalleryTimeline.sectionAt(v.sections, at())
        val s = v.sections.getOrNull(si) ?: return
        val paths = v.shots.subList(s.start, s.end).map { it.file.path }
        picks = ShotPicks.all(paths, picks)
        Sounds.toggle(picks.containsAll(paths))
    }

    fun picked(): List<Shot> = shots.orEmpty().filter { it.file.path in picks }

    /** Leaving the Gallery: it opens on All next time, nothing selected. */
    /**
     * Leaving the Gallery: the big decodes of its pictures (the print and reel at 1280 px, full screen at 1920 px, 4 to 8 MB
     * each) leave the image cache, so they don't push the home's art out of it; thumbnails stay for next time.
     */
    fun release(ctx: android.content.Context) {
        GalleryAura.current = null
        val cache = coil.Coil.imageLoader(ctx).memoryCache ?: return
        val paths = shots?.mapTo(HashSet()) { "sized:" + it.file.path } ?: return
        for (k in cache.keys) {
            if (k.key !in paths) continue
            val b = cache[k]?.bitmap ?: continue
            if (maxOf(b.width, b.height) > THUMB_PX * 2) cache.remove(k)
        }
    }

    fun reset() {
        album = GalleryTimeline.ALL; albumsOpen = false; selecting = false; picks = emptySet(); menu = false; lastIndex = 0
        slideshow = false; playing = false; zoom = 0f; pan = Offset.Zero; touching = false
        landed = false; shelfHome = false
    }
}

/** The details screen shows the Gallery's browser while the Gallery is open. */
object GalleryBottom {
    val active: Boolean get() = GalleryUi.active
}

// --- The aura: a picture's own light ----------------------------------------------------------------------------

/** A picture's main colour and a tiny soft copy of itself ([GalleryAura.W] by [GalleryAura.H] pixels), dimmed so white words read on it. */
/** [bars]: how much of the picture's width, on each side, is a black border baked into the file (an emulator's pillarbox), 0 when none. */
class Aura(val color: Color, val mesh: androidx.compose.ui.graphics.ImageBitmap, val bars: Float = 0f)

/**
 * Both screens are lit by the highlighted picture: its [Aura] stretched soft behind the print and under the contact
 * sheet, and its colour on the highlight ring. Worked out once a picture, off the main thread, from the thumbnail
 * already in the image cache when there is one, and kept; nothing is blurred while drawing.
 */
object GalleryAura {
    const val W = 16
    const val H = 9
    private val cache = android.util.LruCache<String, Aura>(600)

    /** The light the Gallery sits in now (the last picture the highlight rested on). */
    var current by mutableStateOf<Aura?>(null)

    /** Goes up with every aura worked out: what reads [cached] while composing reads this too, and so hears of it. */
    var known by mutableIntStateOf(0)
        private set

    fun cached(path: String): Aura? = cache.get(path)

    /** The baked-in side borders of the picture at [path], once its aura is known (0 until then). */
    fun bars(path: String): Float = if (known >= 0) cache.get(path)?.bars ?: 0f else 0f

    suspend fun make(ctx: android.content.Context, file: File): Aura? = withContext(Dispatchers.Default) {
        runCatching {
            val loader = coil.Coil.imageLoader(ctx)
            val src = loader.memoryCache?.get(coil.memory.MemoryCache.Key("sized:" + file.path))?.bitmap
                ?: (loader.execute(
                    coil.request.ImageRequest.Builder(ctx).data(file).size(96).allowHardware(false)
                        .memoryCachePolicy(coil.request.CachePolicy.DISABLED).build(),
                ).drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                ?: return@runCatching null
            // A hardware bitmap's pixels can't be read: a copy can. The cache's own bitmap is never touched.
            val readable = if (src.config == android.graphics.Bitmap.Config.HARDWARE) src.copy(android.graphics.Bitmap.Config.ARGB_8888, false) else src
            val small = android.graphics.Bitmap.createScaledBitmap(readable, W, H, true)
            val px = IntArray(W * H)
            small.getPixels(px, 0, W, 0, 0, W, H)
            if (small !== readable && small !== src) small.recycle()
            // A wider, flatter copy to find a pillarbox to the nearest hundredth of the width.
            val strip = android.graphics.Bitmap.createScaledBitmap(readable, BARS_W, BARS_H, true)
            val edge = IntArray(BARS_W * BARS_H)
            strip.getPixels(edge, 0, BARS_W, 0, 0, BARS_W, BARS_H)
            if (strip !== readable && strip !== src) strip.recycle()
            if (readable !== src) readable.recycle()
            val color = io.github.zahakj.tandem.data.ArtColor.dominant(px) ?: GalleryLight.average(px)
            val mesh = android.graphics.Bitmap.createBitmap(GalleryLight.soften(px, W, H), W, H, android.graphics.Bitmap.Config.ARGB_8888)
            Aura(Color(color), mesh.asImageBitmap(), GalleryLight.sideBars(edge, BARS_W, BARS_H)).also { cache.put(file.path, it) }
        }.getOrNull()?.also { withContext(Dispatchers.Main) { known++ } }
    }

    private const val BARS_W = 100
    private const val BARS_H = 8
}

/** The aura over its whole box, fading from one picture's light to the next. */
@Composable
private fun AuraGround(alpha: Float, modifier: Modifier = Modifier) {
    androidx.compose.animation.Crossfade(GalleryAura.current, modifier, animationSpec = Motion.fade(520), label = "aura") { a ->
        if (a != null) androidx.compose.foundation.Image(
            a.mesh, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds, alpha = alpha,
            filterQuality = androidx.compose.ui.graphics.FilterQuality.Low,
        ) else Spacer(Modifier.fillMaxSize())
    }
}

/** The highlight ring's colour: the picture's own, lightened (or the accent, when highlights are set to follow it). */
@Composable
private fun auraRing(own: Color): androidx.compose.runtime.State<Color> {
    val aura = GalleryAura.current
    return androidx.compose.animation.animateColorAsState(
        Palette.highlightFor(if (aura != null) androidx.compose.ui.graphics.lerp(aura.color, Color.White, 0.42f) else own), Motion.fade(420), label = "aura-ring",
    )
}

// --- The top screen: the picture --------------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen() {
    val app = BuiltInApps.byId(GalleryUi.ID)!!
    val shots by androidx.compose.runtime.produceState(GalleryUi.shots, Gallery.version, Libraries.all, io.github.zahakj.tandem.Privacy.view) {
        GalleryFavs.load()
        val found = withContext(Dispatchers.IO) { Gallery.scan() }
        // Known before the first frame that shows them, so the Gallery lands where it means to (the shelf) at once.
        GalleryUi.shots = found
        GalleryUi.land()
        value = found
    }
    androidx.compose.runtime.SideEffect { if (GalleryUi.shots !== shots) GalleryUi.shots = shots }
    // The picture last looked at (or the one asked for) is where an album opens; the pictures known from last time land at once.
    remember { GalleryUi.atPath = FocusMemory.get(GalleryUi.route); GalleryUi.land(); 0 }
    val releaseCtx = LocalContext.current.applicationContext
    DisposableEffect(Unit) { onDispose { GalleryUi.release(releaseCtx); GalleryUi.reset(); ImagePick.cancel() } }
    val list = shots
    val view = GalleryUi.view
    val at = GalleryUi.at()
    val current = view.shots.getOrNull(at)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val active = toolActive(GalleryUi.ID) && !GalleryUi.menu
    if (GalleryUi.selecting && list != null && list.isEmpty()) GalleryUi.stopSelecting()

    /** A: what it does on the highlighted picture. */
    fun primary() {
        if (GalleryUi.albumsOpen) { GalleryUi.albums.first.getOrNull(GalleryUi.albumIndex())?.let { GalleryUi.openAlbum(it.id) }; return }
        if (GalleryUi.slideshow) { GalleryUi.stopSlideshow(); return }
        GalleryUi.primary()
    }

    // B steps out one thing at a time: the slideshow, the zoom, the selection, then to where the Gallery opened (the
    // shelf when it opened there, the pictures when the shelf was called up over them); from there it leaves.
    androidx.activity.compose.BackHandler(
        enabled = active && list?.isNotEmpty() == true &&
            (GalleryUi.slideshow || GalleryUi.zoomed || GalleryUi.playing || GalleryUi.selecting || GalleryUi.albumsOpen != GalleryUi.shelfHome),
    ) {
        when {
            GalleryUi.slideshow -> GalleryUi.stopSlideshow()
            GalleryUi.zoomed || GalleryUi.playing -> { GalleryUi.playing = false; GalleryUi.zoomTo(0f); Sounds.back() }
            GalleryUi.selecting -> GalleryUi.stopSelecting()
            GalleryUi.albumsOpen -> GalleryUi.closeAlbums()
            else -> GalleryUi.openAlbums(back = true)
        }
    }
    InterceptButtons(active) { b ->
        if (GalleryUi.slideshow) { GalleryUi.stopSlideshow(); return@InterceptButtons true }
        if (GalleryUi.albumsOpen) return@InterceptButtons when (b) {
            Button.X -> { GalleryUi.closeAlbums(); true }
            Button.L1, Button.L2 -> { GalleryUi.jumpAlbumGroup(-1); true }
            Button.R1, Button.R2 -> { GalleryUi.jumpAlbumGroup(1); true }
            else -> false
        }
        if (view.shots.isEmpty()) return@InterceptButtons if (b == Button.X && list?.isNotEmpty() == true) { GalleryUi.openAlbums(); true } else false
        when (b) {
            Button.X -> { if (GalleryUi.selecting) GalleryUi.toggleGroup() else GalleryUi.openAlbums(); true }
            Button.Y -> { if (!GalleryUi.picking) { GalleryUi.menu = true; Sounds.menuOpen() }; true }
            Button.L1 -> { GalleryUi.jumpGroup(-1); true }
            Button.R1 -> { GalleryUi.jumpGroup(1); true }
            Button.L2 -> { GalleryUi.jumpDay(-1); true }
            Button.R2 -> { GalleryUi.jumpDay(1); true }
            Button.Select -> {
                if (GalleryUi.picking) false
                else if (!GalleryUi.selecting) { GalleryUi.startSelecting(null); true }
                else { GalleryUi.picks = ShotPicks.all(view.shots.map { it.file.path }, GalleryUi.picks); Sounds.toggle(); true }
            }
            Button.Favourite -> {
                if (GalleryUi.selecting) GalleryUi.picks.takeIf { it.isNotEmpty() }?.let { p -> GalleryFavs.set(p, !GalleryFavs.paths.containsAll(p)) }
                else current?.let { GalleryFavs.set(listOf(it.file.path), !GalleryFavs.has(it.file.path)) }
                true
            }
            else -> false
        }
    }
    // The slideshow: the next picture every few seconds, round to the first after the last; clips are passed over.
    LaunchedEffect(GalleryUi.slideshow) {
        while (GalleryUi.slideshow) {
            delay(SLIDE_MS)
            val v = GalleryUi.view
            if (v.shots.isEmpty()) { GalleryUi.stopSlideshow(); break }
            val from = GalleryUi.at()
            val next = (1..v.shots.size).map { (from + it) % v.shots.size }.firstOrNull { !v.shots[it].video } ?: break
            GalleryUi.go(next, sound = false)
        }
    }

    if (list == null || list.isEmpty()) {
        Box(Modifier.fillMaxSize()) {
            if (list == null) PipNote(Tx.s(R.string.apps_gallery_looking), Tx.s(R.string.apps_gallery_looking_where), mood = 1, modifier = Modifier.align(Alignment.Center))
            else EmptyNote(
                Tx.s(R.string.apps_gallery_empty), Tx.s(R.string.apps_gallery_look_again),
                Modifier.takesFocus(GalleryUi.route, "empty", true), Modifier.align(Alignment.Center),
            ) { Gallery.version++ }
        }
        return
    }
    // The aura follows the highlight once it rests: nothing is worked out for a picture skimmed past.
    val lit = if (GalleryUi.albumsOpen) GalleryUi.albums.first.getOrNull(GalleryUi.albumIndex())?.cover else current
    val appCtx = LocalContext.current.applicationContext
    LaunchedEffect(lit?.file?.path) {
        val f = lit?.file ?: return@LaunchedEffect
        val known = GalleryAura.cached(f.path)
        delay(if (known == null) 160 else if (io.github.zahakj.tandem.Selection.held) 220 else 0)
        (known ?: GalleryAura.make(appCtx, f))?.let { GalleryAura.current = it }
    }
    val lift by animateDpAsState(if (GalleryUi.immersive) TopBarHeight else 0.dp, Motion.move(), label = "gallery-lift")
    Box(
        Modifier.fillMaxSize()
            // Zoomed in, playing or in a slideshow the picture takes the room of the top bar too (it slides away, App.kt).
            .layout { m, c ->
                val extra = lift.roundToPx()
                val p = m.measure(c.copy(minHeight = c.minHeight + extra, maxHeight = c.maxHeight + extra))
                layout(c.maxWidth, c.maxHeight) { p.place(0, -extra) }
            }
            .takesFocus(GalleryUi.HERO_ROUTE, "hero", true)
            .onPreviewKeyEvent { e ->
                val dir = when (e.key) {
                    Key.DirectionLeft -> -1 to 0
                    Key.DirectionRight -> 1 to 0
                    Key.DirectionUp -> 0 to -1
                    Key.DirectionDown -> 0 to 1
                    else -> return@onPreviewKeyEvent false
                }
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent true
                if (GalleryUi.slideshow) { GalleryUi.stopSlideshow(); return@onPreviewKeyEvent true }
                // Right to left, the grid runs from the right: Right steps back along it.
                val dx = if (rtl) -dir.first else dir.first
                when {
                    GalleryUi.albumsOpen -> GalleryUi.moveAlbum(dx, dir.second)
                    GalleryUi.zoom > 1.01f -> {
                        // Zoomed in, the D-pad glides the picture (a fifth of the screen a press).
                        val by = Offset(-dir.first * GalleryUi.room.width * 0.2f, -dir.second * GalleryUi.room.height * 0.2f)
                        GalleryUi.pan = GalleryUi.clampPan(GalleryUi.pan + by, GalleryUi.zoom)
                    }
                    // Over the whole screen (and no further in) the D-pad still turns the pictures.
                    else -> GalleryUi.step(dx, dir.second)
                }
                true
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                onLongClick = { if (!GalleryUi.picking && !GalleryUi.albumsOpen) GalleryUi.current()?.let { if (GalleryUi.selecting) GalleryUi.togglePick(it.file.path) else GalleryUi.startSelecting(it.file.path) } },
                onClick = { primary() },
            )
            .focusable(),
    ) {
        // Into a pile and back out to the shelf: one dives in, the other steps back.
        AnimatedContent(GalleryUi.albumsOpen, Modifier.fillMaxSize(), transitionSpec = { dive(toShelf = targetState) }, label = "gallery-top") { shelf ->
            Box(Modifier.fillMaxSize()) {
                when {
                    shelf -> AlbumReel(GalleryUi.albums.first.getOrNull(GalleryUi.albumIndex()), rtl)
                    current == null -> EmptyAlbum(Modifier.align(Alignment.Center))
                    else -> Stage(current, at, view.shots.size, app.color, rtl) { lift }
                }
            }
        }
    }
}

/** The shelf and an album trading places, on both screens: opening a pile grows into it, B shrinks back out. */
private fun dive(toShelf: Boolean): androidx.compose.animation.ContentTransform = when {
    Motion.style == AnimationStyle.Off -> EnterTransition.None togetherWith ExitTransition.None
    toShelf -> (fadeIn(Motion.timed(220, 40)) + scaleIn(Motion.timed(260), initialScale = 1.06f)) togetherWith (fadeOut(Motion.timed(150)) + scaleOut(Motion.timed(220), targetScale = 0.94f))
    else -> (fadeIn(Motion.timed(220, 40)) + scaleIn(Motion.timed(260), initialScale = 0.93f)) togetherWith (fadeOut(Motion.timed(150)) + scaleOut(Motion.timed(220), targetScale = 1.07f))
}

private const val SLIDE_MS = 5000L

/** The room round the framed print: the bottom holds the caption, and is the top's plus the top bar's height, so the print's middle is the whole screen's and A grows it in place. */
private val PrintSide = 26.dp
private val PrintTop = 14.dp
private val PrintBottom = PrintTop + TopBarHeight
private val PrintShape = RoundedCornerShape(14.dp)
private val CaptionScrim = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.62f))

/**
 * The stage: the highlighted picture as a print (its own shape, rounded, with a shadow) on its aura, and its caption
 * set straight on the stage. A new print slides in from the way the highlight moved. A grows it to the whole screen
 * and on to 2x and 4x in one spring ([GalleryUi.zoom]); clips play where they are.
 */
@Composable
private fun Stage(s: Shot, at: Int, total: Int, color: Color, rtl: Boolean, lift: () -> androidx.compose.ui.unit.Dp) {
    val held = io.github.zahakj.tandem.Selection.held
    // While skimming the picture is the thumbnail from the cache; the whole picture decodes once the highlight rests.
    var settled by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(s.file.path) { delay(if (held) 260 else 120); settled = s.file.path }
    val topBar = with(LocalDensity.current) { TopBarHeight.roundToPx() }
    // The picture's own light fills the room around it (GalleryAura): no blur is drawn.
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(if (GalleryUi.immersive) 0.dp else 22.dp)).background(Palette.NightDeep)) {
        AuraGround(0.9f, Modifier.fillMaxSize())
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(PrintBottom + 40.dp).background(CaptionScrim))
    }
    // The zoom and the move spring after what was asked; under a finger they follow at once.
    val follow = GalleryUi.touching || Motion.style == AnimationStyle.Off
    val zoom = animateFloatAsState(GalleryUi.zoom, if (follow) androidx.compose.animation.core.snap() else Motion.move(), label = "zoom")
    val pan = androidx.compose.animation.core.animateOffsetAsState(GalleryUi.pan, if (follow) androidx.compose.animation.core.snap() else Motion.move(), label = "pan")
    AnimatedContent(
        s, Modifier.pointerInput(rtl) { stageGestures(this, rtl) }, contentKey = { it.file.path }, label = "gallery-stage",
        transitionSpec = {
            when {
                held || Motion.style == AnimationStyle.Off -> EnterTransition.None togetherWith ExitTransition.None
                GalleryUi.slideshow -> fadeIn(Motion.fade(900)) togetherWith fadeOut(Motion.fade(900))
                else -> {
                    // From the way the highlight went: sideways along a row, up or down between rows.
                    val dx = GalleryUi.movedX * if (rtl) -1 else 1
                    val dy = GalleryUi.movedY
                    (fadeIn(Motion.fade(190)) + scaleIn(Motion.move(), initialScale = 0.965f) + slideIn(Motion.move()) { IntOffset(dx * it.width / 18, dy * it.height / 14) }) togetherWith
                        (fadeOut(Motion.fade(130)) + slideOut(Motion.fade(160)) { IntOffset(-dx * it.width / 26, -dy * it.height / 20) })
                }
            }
        },
    ) { shot ->
        val path = shot.file.path
        val full = settled == path
        var ratio by remember(path) { mutableFloatStateOf(GalleryUi.ratios[path] ?: (16f / 9f)) }
        var crisp by remember(path) { mutableStateOf(false) }
        val whole by androidx.compose.runtime.rememberUpdatedState(full && !shot.video)
        val shaped: (coil.compose.AsyncImagePainter.State.Success) -> Unit = remember(path) {
            { st ->
                val sz = st.painter.intrinsicSize
                if (sz.width > 0f && sz.height > 0f) {
                    val r = (sz.width / sz.height).coerceIn(0.45f, 2.6f)
                    if (abs(r - ratio) > 0.01f) { ratio = r; GalleryUi.ratios[path] = r }
                    // Only the whole picture's size says so (a thumbnail of a big one is small too).
                    if (whole) crisp = sz.width <= 640f && sz.height <= 640f
                }
            }
        }
        Box(
            Modifier.fillMaxSize()
                // The stage grows upwards when the top bar steps away; the print's own frame stays where it was.
                .layout { m, c ->
                    val extra = lift().roundToPx()
                    val p = m.measure(c.copy(minHeight = (c.minHeight - extra).coerceAtLeast(0), maxHeight = (c.maxHeight - extra).coerceAtLeast(0)))
                    layout(c.maxWidth, c.maxHeight) { p.place(0, extra) }
                }
                .onSizeChanged { GalleryUi.room = IntSize(it.width, it.height + topBar) }
                .padding(start = PrintSide, end = PrintSide, top = PrintTop, bottom = PrintBottom),
            contentAlignment = Alignment.Center,
        ) {
            // A pillarbox baked into the file (a handheld's picture saved on a wide canvas) is trimmed off, so the print is the game's own shape.
            val bars = if (shot.video) 0f else GalleryAura.bars(path)
            val printRatio by animateFloatAsState(ratio * (1f - 2f * bars), Motion.move(), label = "print-shape")
            // The slideshow drifts each picture in slowly; otherwise it sits still.
            val drift by animateFloatAsState(if (GalleryUi.slideshow && full) 1f else 0f, androidx.compose.animation.core.tween(if (GalleryUi.slideshow) SLIDE_MS.toInt() + 900 else 0), label = "drift")
            Box(
                Modifier.aspectRatio(printRatio).onSizeChanged { GalleryUi.print = it }
                    .graphicsLayer {
                        val z = zoom.value
                        val t = z.coerceIn(0f, 1f)
                        val k = GalleryUi.scaleAt(z) * (1f + 0.05f * drift)
                        scaleX = k; scaleY = k
                        translationX = pan.value.x + (if (rtl) -1 else 1) * drift * size.width * 0.012f
                        translationY = pan.value.y
                        shadowElevation = (1f - t) * 22.dp.toPx()
                        shape = if (t < 0.98f) PrintShape else androidx.compose.ui.graphics.RectangleShape
                        clip = true
                    }
                    .background(Color.Black),
            ) {
                // Under a clip too, so the print is never empty while the player gets ready.
                AsyncImage(
                    rememberSizedRequest(shot.file, if (full && !shot.video) 1920 else GalleryUi.THUMB_PX), null, Modifier.fillMaxSize(),
                    contentScale = if (bars > 0f) ContentScale.Crop else ContentScale.Fit, onSuccess = shaped,
                    // A small picture (pixel art saved at the game's own size) keeps its hard pixels when it is blown up.
                    filterQuality = if (crisp) androidx.compose.ui.graphics.FilterQuality.None else androidx.compose.ui.graphics.FilterQuality.Low,
                )
                // Clips play where they are, quietly; A plays them with their sound, over the whole screen.
                if (shot.video && full) ClipVideo(shot.file, Modifier.fillMaxSize(), volume = if (GalleryUi.playing) 1f else 0f)
                if (GalleryUi.selecting) {
                    val on = path in GalleryUi.picks
                    if (on) Box(Modifier.fillMaxSize().background(color.copy(alpha = 0.16f)))
                    PickBadge(on, color, Modifier.align(Alignment.TopStart).padding(12.dp), size = 34.dp)
                }
            }
        }
    }
    // The caption: the game, when, where from; ★ and how far along. Hidden while zoomed; the slideshow keeps it, over a shade.
    val shown = !GalleryUi.immersive || GalleryUi.slideshow
    val a by animateFloatAsState(if (shown) 1f else 0f, Motion.fade(200), label = "caption")
    if (a > 0.01f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = a }) {
        if (GalleryUi.slideshow) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(PrintBottom + 40.dp).background(CaptionScrim))
        Caption(s, at, total, Modifier.align(Alignment.BottomStart))
    }
}

/** Pinch to zoom, drag to move a zoomed picture, swipe sideways to step. */
private suspend fun stageGestures(scope: androidx.compose.ui.input.pointer.PointerInputScope, rtl: Boolean) = with(scope) {
    val swipe = 56.dp.toPx()
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var moved = Offset.Zero
        var pinched = false
        try {
            do {
                val e = awaitPointerEvent()
                val zoom = e.calculateZoom()
                val pan = e.calculatePan()
                if (zoom != 1f) {
                    pinched = true
                    GalleryUi.touching = true
                    GalleryUi.zoom = GalleryUi.zoomAt((GalleryUi.scaleAt(GalleryUi.zoom) * zoom).coerceIn(1f, GalleryUi.fill * 5f))
                }
                if (GalleryUi.zoom > 1.01f) {
                    if (pan != Offset.Zero) GalleryUi.touching = true
                    GalleryUi.pan = GalleryUi.clampPan(GalleryUi.pan + pan, GalleryUi.zoom)
                } else { GalleryUi.pan = Offset.Zero; moved += pan }
                if (pinched || GalleryUi.zoom > 1.01f || abs(moved.x) > viewConfiguration.touchSlop) e.changes.forEach { if (it.positionChanged()) it.consume() }
            } while (e.changes.any { it.pressed })
        } finally {
            GalleryUi.touching = false
        }
        // Let go between the print and the whole screen: it springs to the nearer one.
        if (pinched && GalleryUi.zoom < 1f) GalleryUi.zoomTo(if (GalleryUi.zoom > 0.4f) 1f else 0f)
        if (!pinched && !GalleryUi.zoomed && abs(moved.x) > swipe && abs(moved.x) > abs(moved.y) * 1.5f) {
            val next = if (moved.x < 0) 1 else -1
            GalleryUi.step(if (rtl) -next else next, 0)
        }
    }
}

/** The words under the print, set straight on the stage: the game's art and name, when and where from; ★, and how far along. */
@Composable
private fun Caption(s: Shot, at: Int, total: Int, modifier: Modifier) {
    val shade = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 1.5f), 8f)
    Row(
        modifier.fillMaxWidth().height(PrintBottom).padding(horizontal = PrintSide),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(Palette.Card), contentAlignment = Alignment.Center) {
            if (s.game != null) GameCover(s.game, size = 44.dp, fill = true)
            else GlyphIcon(if (s.video) Glyph.Film else Glyph.Image, Palette.Peach, Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                s.game?.title ?: s.source, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, shadow = shade),
                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(GalleryText.when_(s.time), if (s.game != null) s.source else null).joinParts(),
                style = MaterialTheme.typography.labelLarge.copy(shadow = shade), color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (GalleryFavs.has(s.file.path)) GlyphIcon(Glyph.Star, Palette.Butter, Modifier.size(22.dp))
        if (s.video) GlyphIcon(Glyph.Film, Palette.Mint, Modifier.size(22.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text((at + 1).toString(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, shadow = shade), color = Color.White, maxLines = 1)
            Text(" / $total", Modifier.padding(bottom = 2.dp), style = MaterialTheme.typography.labelLarge.copy(shadow = shade), color = Color.White.copy(alpha = 0.72f), maxLines = 1)
        }
    }
}

private const val REEL_MS = 3400L
private val ReelScrim = Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.10f), 0.45f to Color.Black.copy(alpha = 0.12f), 1f to Color.Black.copy(alpha = 0.82f))

/**
 * The highlighted pile on the shelf, played on the top screen: its newest pictures full bleed, each drifting slowly
 * and fading into the next, with the album's name set large over them.
 */
@Composable
private fun AlbumReel(a: GalleryAlbum?, rtl: Boolean) {
    if (a == null) return
    val held = io.github.zahakj.tandem.Selection.held
    var n by remember(a.id) { mutableIntStateOf(0) }
    val ctx = LocalContext.current.applicationContext
    // The pictures that fill the screen lead; ones with a pillarbox baked in follow (known once their auras are).
    val known = GalleryAura.known
    val frames = remember(a.id, a.reel, known) { a.reel.sortedBy { if ((GalleryAura.cached(it.file.path)?.bars ?: 0f) > 0f) 1 else 0 } }
    LaunchedEffect(a.id) {
        delay(260)
        for (s in a.reel) if (GalleryAura.cached(s.file.path) == null) GalleryAura.make(ctx, s.file)
    }
    LaunchedEffect(a.id, frames.size) {
        if (frames.size > 1) while (true) { delay(REEL_MS); n = (n + 1) % frames.size }
    }
    val shade = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 2f), 10f)
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(Palette.NightDeep)) {
        AuraGround(0.9f, Modifier.fillMaxSize())
        val frame = frames.getOrNull(n.coerceIn(0, (frames.size - 1).coerceAtLeast(0)))
        if (frame != null) androidx.compose.animation.Crossfade(frame, Modifier.fillMaxSize(), animationSpec = Motion.fade(if (held) 0 else 900), label = "reel") { f ->
            val drift = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(Unit) { drift.animateTo(1f, androidx.compose.animation.core.tween((REEL_MS + 1800).toInt(), easing = androidx.compose.animation.core.LinearEasing)) }
            // Skimming the shelf the frame is the thumbnail already in memory; the big one decodes once the highlight rests.
            // A pillarboxed picture stands at its own shape on the pile's light, never between black bars.
            val bars = GalleryAura.bars(f.file.path)
            val framed = if (bars > 0f) Modifier.fillMaxHeight().aspectRatio((GalleryUi.ratios[f.file.path] ?: (16f / 9f)) * (1f - 2f * bars)) else Modifier.fillMaxSize()
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { AsyncImage(
                rememberSizedRequest(f.file, if (held) GalleryUi.THUMB_PX else 1280), null,
                framed.graphicsLayer {
                    if (bars > 0f) { clip = true; shape = PrintShape }
                    val k = 1.03f + 0.07f * drift.value
                    scaleX = k; scaleY = k
                    translationX = (drift.value - 0.5f) * size.width * 0.02f * if (rtl) -1 else 1
                },
                contentScale = ContentScale.Crop,
            ) }
        } else Box(Modifier.fillMaxSize().background(a.color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            GlyphIcon(a.glyph, a.color, Modifier.size(110.dp))
        }
        Box(Modifier.fillMaxSize().background(ReelScrim))
        Column(Modifier.align(Alignment.BottomStart).padding(start = 30.dp, end = 30.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(58.dp).clip(RoundedCornerShape(15.dp)).background(Palette.NightDeep.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                    if (a.game != null) GameCover(a.game, size = 58.dp, fill = true) else GlyphIcon(a.glyph, a.color, Modifier.size(30.dp))
                }
                Column {
                    Text(
                        a.title, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, shadow = shade),
                        color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(a.blurb, GalleryText.count(a)).joinParts(), style = MaterialTheme.typography.titleMedium.copy(shadow = shade),
                        color = Color.White.copy(alpha = 0.82f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // Where the reel is: a dash for the frame showing, dots for the rest.
            if (frames.size > 1) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in frames.indices) {
                    val w by animateDpAsState(if (i == n) 22.dp else 6.dp, Motion.soft(), label = "reel-pip")
                    Box(Modifier.width(w).height(6.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = if (i == n) 0.95f else 0.4f)))
                }
            }
        }
    }
}

/** An album with nothing in it (Favorites before the first ★). */
@Composable
private fun EmptyAlbum(modifier: Modifier) {
    val favs = GalleryUi.album == GalleryTimeline.FAVS
    PipNote(
        Tx.s(if (favs) R.string.apps_gallery_empty_favs else R.string.apps_gallery_empty_album),
        Tx.s(if (favs) R.string.apps_gallery_empty_favs_how else R.string.apps_gallery_empty_album_how), mood = 0, modifier = modifier,
    )
}

/** Words the Gallery puts together. */
private object GalleryText {
    /** "Today", "Yesterday", "Tuesday", "3 Nov" (and the year when it isn't this one). */
    fun day(time: Long): String {
        val d = Dates.at(time).toLocalDate()
        val today = java.time.LocalDate.now(Dates.at(time).zone)
        return when {
            d == today -> Tx.s(R.string.apps_journal_today)
            d == today.minusDays(1) -> Tx.s(R.string.apps_journal_yesterday)
            d.isAfter(today.minusDays(6)) && !d.isAfter(today) -> Dates.at(time).format(java.time.format.DateTimeFormatter.ofPattern(Tx.s(R.string.apps_journal_date_weekday), Lang.locale))
            else -> Dates.text(time, DateKind.Added)
        }
    }

    /** "Today, 7:28 PM". */
    fun when_(time: Long): String = Tx.s(R.string.apps_gallery_day_time, day(time), android.text.format.DateFormat.getTimeFormat(Tx.context).format(java.util.Date(time)))

    fun month(time: Long): String = Dates.text(time, DateKind.MonthYear)

    /** "12 pictures · 3 clips", or just one of them. */
    fun count(a: GalleryAlbum): String {
        val clips = a.clips
        val pictures = a.count - clips
        return listOfNotNull(
            pictures.takeIf { it > 0 || clips == 0 }?.let { Tx.p(R.plurals.apps_gallery_n_pictures, it, it) },
            clips.takeIf { it > 0 }?.let { Tx.p(R.plurals.apps_gallery_n_clips, it, it) },
        ).joinParts()
    }
}

// --- The other screen: the browser ------------------------------------------------------------------------------

/** The timeline (or the wall of albums), its header, the date scrubber and the button hints. */
@Composable
fun GalleryBottomView() {
    val app = BuiltInApps.byId(GalleryUi.ID)!!
    val list = GalleryUi.shots
    // A calm, nearly opaque ground lit by the highlighted picture: thumbnails never sit on a busy wallpaper.
    Box(Modifier.fillMaxSize().background(Palette.NightDeep.copy(alpha = 0.92f))) { AuraGround(0.42f, Modifier.fillMaxSize()) }
    Column(Modifier.fillMaxSize()) {
        BrowserHeader(app.color)
        Box(Modifier.fillMaxWidth().weight(1f)) {
            AnimatedContent(GalleryUi.albumsOpen, Modifier.fillMaxSize(), transitionSpec = { dive(toShelf = targetState) }, label = "gallery-bottom") { shelf ->
                Box(Modifier.fillMaxSize()) {
                    when {
                        list == null -> PipNote(Tx.s(R.string.apps_gallery_looking), Tx.s(R.string.apps_gallery_looking_where), mood = 1, modifier = Modifier.align(Alignment.Center))
                        list.isEmpty() -> PipNote(Tx.s(R.string.apps_gallery_title), Tx.s(R.string.apps_gallery_empty), mood = 2, modifier = Modifier.align(Alignment.Center))
                        shelf -> AlbumWall(app.color)
                        GalleryUi.view.shots.isEmpty() -> EmptyAlbum(Modifier.align(Alignment.Center))
                        else -> Timeline(app.color)
                    }
                }
            }
            HintPill(Modifier.align(Alignment.BottomEnd).padding(10.dp)) { GalleryHints() }
        }
    }
}

@Composable
private fun BrowserHeader(color: Color) {
    val current = GalleryUi.current()
    Row(
        Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val title: String
        val glyph: Glyph
        val tint: Color
        when {
            GalleryUi.picking -> { title = ImagePick.request?.title.orEmpty(); glyph = Glyph.Image; tint = color }
            GalleryUi.selecting -> { title = Tx.p(R.plurals.apps_gallery_selected, GalleryUi.picks.size); glyph = Glyph.Checklist; tint = Palette.Mint }
            GalleryUi.albumsOpen -> { title = Tx.s(R.string.apps_gallery_albums); glyph = Glyph.Layers; tint = color }
            else -> {
                val a = GalleryUi.albums.first.firstOrNull { it.id == GalleryUi.album }
                title = a?.title ?: GalleryUi.albumTitle(GalleryUi.album); glyph = a?.glyph ?: Glyph.Image; tint = a?.color ?: color
            }
        }
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(tint.copy(alpha = 0.22f))
                .swallowTaps { if (!GalleryUi.selecting) { if (GalleryUi.albumsOpen) GalleryUi.closeAlbums() else if (GalleryUi.shots?.isNotEmpty() == true) GalleryUi.openAlbums() } },
            contentAlignment = Alignment.Center,
        ) {
            // A game's album shows its cover here.
            val g = GalleryTimeline.gameOf(GalleryUi.album)?.takeIf { !GalleryUi.albumsOpen && !GalleryUi.selecting && !GalleryUi.picking }?.let { Libraries.byKey(it) }
            if (g != null) GameCover(g, size = 30.dp, fill = true) else GlyphIcon(glyph, tint, Modifier.size(18.dp))
        }
        Text(
            title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        // Where you are: the album and what it holds ("All  24 pictures · 3 clips").
        if (!GalleryUi.albumsOpen && !GalleryUi.selecting && !GalleryUi.picking) Text(
            remember(GalleryUi.album, GalleryUi.shots, GalleryFavs.paths) { GalleryUi.albums.first.firstOrNull { it.id == GalleryUi.album }?.let { GalleryText.count(it) } } ?: GalleryUi.view.shots.size.toString(), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        if (!GalleryUi.albumsOpen && current != null) Text(GalleryText.month(current.time), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1)
    }
}

/** The bottom screen's button hints for what the Gallery is doing. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.GalleryHints() {
    val s = GalleryUi.current()
    when {
        GalleryUi.shots.isNullOrEmpty() -> ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
        GalleryUi.slideshow -> ButtonHint("B", Tx.s(R.string.apps_gallery_slideshow_stop), Palette.Peach)
        GalleryUi.albumsOpen -> {
            ButtonHint("A", Tx.s(R.string.apps_gallery_open), Palette.Mint)
            ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
        }
        GalleryUi.playing -> ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
        GalleryUi.zoomed -> {
            // Past the whole screen the D-pad moves the picture; up to it, it still turns them.
            if (GalleryUi.zoom > 1.01f) ButtonHint("✥", Tx.s(R.string.apps_gallery_pan), Palette.Sky, tappable = false)
            ButtonHint("A", Tx.s(R.string.apps_gallery_zoom), Palette.Mint)
            ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
        }
        GalleryUi.selecting -> {
            val on = s != null && s.file.path in GalleryUi.picks
            ButtonHint("A", Tx.s(if (on) R.string.apps_gallery_unselect else R.string.apps_gallery_select), Palette.Mint)
            ButtonHint("X", Tx.s(R.string.apps_gallery_select_group), Palette.Sky)
            ButtonHint("Y", Tx.s(R.string.apps_gallery_options), Palette.Butter, glyph = Glyph.Menu)
            ButtonHint("B", Tx.s(R.string.apps_gallery_select_done), Palette.Lavender)
        }
        GalleryUi.picking -> {
            if (s != null) ButtonHint("A", Tx.s(R.string.apps_gallery_use), Palette.Mint)
            ButtonHint("X", Tx.s(R.string.apps_gallery_albums), Palette.Sky)
            ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
        }
        else -> {
            if (s != null) ButtonHint("A", Tx.s(if (s.video) R.string.apps_gallery_play else R.string.apps_gallery_zoom), Palette.Mint)
            ButtonHint("X", Tx.s(R.string.apps_gallery_albums), Palette.Sky)
            if (s != null) ButtonHint("Y", Tx.s(R.string.apps_gallery_options), Palette.Butter, glyph = Glyph.Menu)
            ButtonHint("L1", "", Palette.Lavender, tappable = false)
            ButtonHint("R1", Tx.s(R.string.apps_gallery_groups), Palette.Lavender, onClick = { GalleryUi.jumpGroup(1) })
        }
    }
}

/**
 * The contact sheet: the pictures by day and game, every one the same size. Each group starts with its index card
 * (the game's art, its name, the day, how many), which widens to fill the row of a group shorter than one.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Timeline(color: Color) {
    val view = GalleryUi.view
    val at = GalleryUi.at()
    val state = rememberLazyGridState()
    val ringNow = auraRing(color)
    val ring = remember(ringNow) { { ringNow.value } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Four across on the small screen; more when the browser has a wide one (the screens swapped).
        val cols = (maxWidth / 136.dp).toInt().coerceIn(4, 7)
        androidx.compose.runtime.SideEffect { if (GalleryUi.cols != cols) GalleryUi.cols = cols }
        val cell = (maxWidth - SheetStart - SheetEnd - SheetGap * (cols - 1)) / cols
        val tall = cell * 9f / 16f
        KeepInView(state, GalleryTimeline.gridIndex(view.sections, at), room = 60.dp)
        LazyVerticalGrid(
            GridCells.Fixed(cols), Modifier.fillMaxSize().fadingEdges(state, dpad = false), state = state,
            contentPadding = PaddingValues(start = SheetStart, end = SheetEnd, top = 6.dp, bottom = 64.dp),
            horizontalArrangement = Arrangement.spacedBy(SheetGap), verticalArrangement = Arrangement.spacedBy(SheetGap),
        ) {
            view.sections.forEachIndexed { n, s ->
                val first = view.shots[s.start]
                val lead = GalleryTimeline.lead(s.size, cols)
                item(key = "h:" + first.file.path, span = { GridItemSpan(lead) }, contentType = "card") {
                    // A new day's first card says so in the Gallery's colour.
                    GroupCard(first, s, wide = lead > 1, newDay = n == 0 || view.sections[n - 1].day != s.day, color, Modifier.animateItem().height(tall))
                }
                // The group's last picture takes what is left of its row, so the next card starts a new one.
                items(
                    s.size, key = { view.shots[s.start + it].file.path },
                    span = { k -> GridItemSpan(if (k == s.size - 1) maxCurrentLineSpan else 1) }, contentType = { "shot" },
                ) { k ->
                    val i = s.start + k
                    Box(Modifier.animateItem().zIndex(if (i == at) 1f else 0f)) {
                        Thumb(view.shots[i], i == at, ring, color, Modifier.size(cell, tall)) {
                            when {
                                // Selecting, a tap ticks (or unticks) it wherever it is.
                                GalleryUi.selecting -> { GalleryUi.go(i, sound = false); GalleryUi.togglePick(view.shots[i].file.path) }
                                i == at -> tapCurrent()
                                else -> GalleryUi.go(i)
                            }
                        }
                    }
                }
            }
        }
        Scrubber(Modifier.align(Alignment.TopEnd).fillMaxHeight().padding(top = 4.dp, bottom = 60.dp, end = 4.dp), view, at)
    }
}

private val SheetStart = 14.dp
private val SheetEnd = 30.dp
private val SheetGap = 6.dp

/** A tap on the highlighted picture: what A does with it. */
private fun tapCurrent() {
    val s = GalleryUi.current() ?: return
    // On the other screen a tap is in or out: the whole screen, or the print again.
    if (!GalleryUi.selecting && !GalleryUi.picking && !s.video && GalleryUi.zoomed) { GalleryUi.zoomTo(0f); Sounds.select() } else GalleryUi.primary()
}

/**
 * A group's index card at the head of its row: the game's art, its name, the day and how many. [wide] when it takes
 * more than one column. A tap goes to the group's first picture (or, selecting, ticks the whole group).
 */
@Composable
private fun GroupCard(first: Shot, s: GalleryTimeline.Section, wide: Boolean, newDay: Boolean, color: Color, modifier: Modifier) {
    val g = first.game
    // Inside one game's album every group is that game: the day leads instead.
    val oneGame = GalleryTimeline.gameOf(GalleryUi.album) != null
    val tint = g?.let { SystemColors.of(it.platform.id) } ?: color
    val title = if (oneGame) GalleryText.day(first.time) else g?.title ?: first.source
    val day = GalleryText.day(first.time)
    val under = if (oneGame) s.size.toString() else listOf(day, s.size.toString()).joinParts()
    val dayColor = if (newDay) color else Palette.Muted
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Palette.Card.copy(alpha = 0.55f)).background(tint.copy(alpha = 0.10f))
            .swallowTaps { if (GalleryUi.selecting) { GalleryUi.go(s.start, sound = false); GalleryUi.toggleGroup() } else GalleryUi.go(s.start) },
    ) {
        if (wide) Row(Modifier.fillMaxSize().padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CardArt(g, first, 52.dp)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(under, style = MaterialTheme.typography.labelMedium, color = dayColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else Column(Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CardArt(g, first, 24.dp)
                Text(under, style = MaterialTheme.typography.labelSmall, color = dayColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CardArt(g: Game?, first: Shot, size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(Palette.Card), contentAlignment = Alignment.Center) {
        if (g != null) GameCover(g, size = size, fill = true) else GlyphIcon(if (first.video) Glyph.Film else Glyph.Image, Palette.Muted, Modifier.size(size * 0.55f))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Thumb(s: Shot, on: Boolean, ring: () -> Color, color: Color, modifier: Modifier, onTap: () -> Unit) {
    val grow by animateFloatAsState(if (on) 1f else 0f, Motion.focus(), label = "thumb")
    val shape = RoundedCornerShape(10.dp)
    val density = LocalDensity.current
    val stroke = remember(density) { androidx.compose.ui.graphics.drawscope.Stroke(with(density) { 3.5.dp.toPx() }) }
    Box(
        modifier
            .graphicsLayer { val z = 1f + 0.07f * grow; scaleX = z; scaleY = z }
            .clip(shape).background(Palette.Card)
            // The ring, in the picture's own colour: drawn, not composed, as it grows and as the colour turns.
            .drawWithContent {
                drawContent()
                if (grow > 0.01f) {
                    val w = stroke.width
                    drawRoundRect(
                        ring(), Offset(w / 2f, w / 2f), androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                        androidx.compose.ui.geometry.CornerRadius(10.dp.toPx() - w / 2f), stroke, grow,
                    )
                }
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                onLongClick = { if (!GalleryUi.picking) { GalleryUi.go(GalleryUi.view.index[s.file.path] ?: return@combinedClickable, sound = false); if (GalleryUi.selecting) GalleryUi.togglePick(s.file.path) else GalleryUi.startSelecting(s.file.path) } },
                onClick = onTap,
            ),
    ) {
        AsyncImage(rememberSizedRequest(s.file, GalleryUi.THUMB_PX), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        val picked = GalleryUi.selecting && s.file.path in GalleryUi.picks
        if (picked) Box(Modifier.fillMaxSize().background(color.copy(alpha = 0.3f)))
        if (s.video) Box(
            Modifier.align(Alignment.BottomStart).padding(4.dp).size(18.dp).clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) { GlyphIcon(Glyph.Play, Color.White, Modifier.size(10.dp)) }
        if (GalleryFavs.has(s.file.path)) GlyphIcon(Glyph.Star, Palette.Butter, Modifier.align(Alignment.TopEnd).padding(4.dp).size(14.dp))
        if (GalleryUi.selecting) PickBadge(picked, color, Modifier.align(Alignment.TopStart).padding(4.dp), size = 18.dp)
    }
}

/**
 * The date scrubber along the browser's edge: a thumb where the highlight is in the whole timeline. Drag it (or
 * tap the rail) to fly through the dates, with a tick at every group; a bubble names the day while it moves, and
 * after a shoulder or trigger jumps.
 */
@Composable
private fun Scrubber(modifier: Modifier, view: GalleryView, at: Int) {
    val total = view.shots.size
    if (total < 24) return
    var height by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var showing by remember { mutableStateOf(false) }
    LaunchedEffect(GalleryUi.jumpedAt) {
        if (GalleryUi.jumpedAt == 0L) return@LaunchedEffect
        showing = true; delay(900); showing = false
    }
    val bubble = dragging || showing
    val f = GalleryTimeline.fractionOf(total, at)
    val density = LocalDensity.current
    fun seek(y: Float) {
        if (height <= 0) return
        val to = GalleryTimeline.atFraction(total, y / height)
        val group = GalleryTimeline.sectionAt(view.sections, GalleryUi.at())
        GalleryUi.go(to, sound = false)
        // A tick under the thumb each time it crosses into another group (Feel paces them).
        if (GalleryTimeline.sectionAt(view.sections, to) != group) Feel.move()
    }
    Box(
        modifier.width(22.dp).onSizeChanged { height = it.height }
            .pointerInput(total) {
                detectVerticalDragGestures(
                    onDragStart = { dragging = true; seek(it.y) }, onDragEnd = { dragging = false }, onDragCancel = { dragging = false },
                ) { c, _ -> seek(c.position.y) }
            }
            .pointerInput(total) { detectTapGestures { seek(it.y) } },
    ) {
        Box(Modifier.align(Alignment.TopCenter).width(3.dp).fillMaxHeight().clip(RoundedCornerShape(50)).background(Palette.Muted.copy(alpha = 0.25f)))
        val y = with(density) { (f * (height - 28.dp.toPx()).coerceAtLeast(0f)).toDp() }
        Box(Modifier.align(Alignment.TopCenter).offset(y = y).width(6.dp).height(28.dp).clip(RoundedCornerShape(50)).background(Palette.Text.copy(alpha = if (bubble) 0.9f else 0.55f)))
        AnimatedVisibility(bubble, Modifier.align(Alignment.TopEnd).offset(x = (-26).dp, y = y - 2.dp), enter = fadeIn(Motion.fade(120)), exit = fadeOut(Motion.fade(260))) {
            val s = view.shots.getOrNull(at)
            if (s != null) Text(
                GalleryText.day(s.time), Modifier.clip(RoundedCornerShape(50)).background(Palette.CardHigh).padding(horizontal = 12.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1,
            )
        }
    }
}

/**
 * The shelf, the Gallery's landing: every album as a pile of prints. The collections first (everything, this week,
 * on this day, the ★ ones, clips), then a pile per game with how many it holds (a gold, silver or bronze cup on the
 * three most-shot games), then one per system.
 */
@Composable
private fun AlbumWall(color: Color) {
    val (list, sections) = GalleryUi.albums
    val at = GalleryUi.albumIndex()
    val state = rememberLazyGridState()
    val ringNow = auraRing(color)
    val ring = remember(ringNow) { { ringNow.value } }
    val si = GalleryTimeline.sectionAt(sections, at)
    val sec = sections.getOrNull(si)
    val headers = sections.indices.map { it > 0 }
    // The grid's own index: a header before each group but the first.
    fun gridIndex(i: Int): Int { val s = GalleryTimeline.sectionAt(sections, i); return i + (0 until s.coerceAtLeast(0)).count { headers[it + 1] } }
    KeepInView(state, if (sec != null && si > 0 && at - sec.start < 3) gridIndex(sec.start) - 1 else gridIndex(at), room = 8.dp)
    LazyVerticalGrid(
        GridCells.Fixed(3), Modifier.fillMaxSize().fadingEdges(state, dpad = false), state = state,
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 64.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sections.forEachIndexed { n, s ->
            if (n > 0) item(key = "ah:$n", span = { GridItemSpan(maxLineSpan) }, contentType = "heading") {
                val gamesFirst = list[s.start].game != null
                Text(
                    Tx.s(if (gamesFirst) R.string.apps_gallery_albums_games else R.string.apps_gallery_albums_systems),
                    Modifier.padding(top = 6.dp, start = 4.dp), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = Palette.Muted,
                )
            }
            items(s.size, key = { "a:" + list[s.start + it].id }, contentType = { "pile" }) { k ->
                val i = s.start + k
                AlbumPile(list[i], i == at, ring) { if (i == at) GalleryUi.openAlbum(list[i].id) else { GalleryUi.albumAt = list[i].id; Sounds.move() } }
            }
        }
    }
}

private val MedalColors = listOf(Color(0xFFF2C14E), Color(0xFFCBD3DD), Color(0xFFD08C58))
private val PileShape = RoundedCornerShape(11.dp)

/** An album as a pile of prints: its newest picture on top, the two before it fanned underneath, wider under the highlight. */
@Composable
private fun AlbumPile(a: GalleryAlbum, on: Boolean, ring: () -> Color, onTap: () -> Unit) {
    val grow by animateFloatAsState(if (on) 1f else 0f, Motion.focus(), label = "pile")
    val density = LocalDensity.current
    val stroke = remember(density) { androidx.compose.ui.graphics.drawscope.Stroke(with(density) { 3.5.dp.toPx() }) }
    Column(Modifier.fillMaxWidth().zIndex(if (on) 1f else 0f).swallowTaps(onTap), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10.5f).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp)) {
            a.pile.getOrNull(2)?.let { s ->
                PilePrint(s, 0.42f, Modifier.graphicsLayer {
                    rotationZ = -(5f + 6f * grow)
                    translationX = -(4.dp.toPx() + 9.dp.toPx() * grow); translationY = -(3.dp.toPx() + 3.dp.toPx() * grow)
                })
            }
            a.pile.getOrNull(1)?.let { s ->
                PilePrint(s, 0.26f, Modifier.graphicsLayer {
                    rotationZ = 4f + 6f * grow
                    translationX = 4.dp.toPx() + 9.dp.toPx() * grow; translationY = -(2.dp.toPx() + 4.dp.toPx() * grow)
                })
            }
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { val z = 1f + 0.05f * grow; scaleX = z; scaleY = z; shadowElevation = (4.dp.toPx() + 10.dp.toPx() * grow); shape = PileShape; clip = true }
                    .background(Palette.Card).background(a.color.copy(alpha = 0.16f))
                    .drawWithContent {
                        drawContent()
                        if (grow > 0.01f) {
                            val w = stroke.width
                            drawRoundRect(
                                ring(), Offset(w / 2f, w / 2f), androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
                                androidx.compose.ui.geometry.CornerRadius(11.dp.toPx() - w / 2f), stroke, grow,
                            )
                        }
                    },
            ) {
                if (a.cover != null) AsyncImage(rememberSizedRequest(a.cover.file, GalleryUi.THUMB_PX), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else GlyphIcon(a.glyph, a.color.copy(alpha = 0.7f), Modifier.align(Alignment.Center).size(34.dp))
                Box(
                    Modifier.align(Alignment.TopStart).padding(6.dp).size(24.dp).clip(RoundedCornerShape(7.dp)).background(if (a.game != null) Palette.Card else Palette.NightDeep.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) { if (a.game != null) GameCover(a.game, size = 24.dp, fill = true) else GlyphIcon(a.glyph, a.color, Modifier.size(14.dp)) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                a.title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (on) Palette.Text else Palette.Text.copy(alpha = 0.86f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            // The three most-shot games carry a cup.
            MedalColors.getOrNull(a.medal - 1)?.let { GlyphIcon(Glyph.Trophy, it, Modifier.size(14.dp)) }
            Text(a.count.toString(), style = MaterialTheme.typography.labelMedium, color = MedalColors.getOrNull(a.medal - 1) ?: Palette.Muted, maxLines = 1)
        }
    }
}

/** A print lower in a pile: the picture, a little in shade. */
@Composable
private fun PilePrint(s: Shot, shade: Float, layer: Modifier) {
    Box(Modifier.fillMaxSize().then(layer).clip(PileShape).background(Palette.Card)) {
        AsyncImage(rememberSizedRequest(s.file, GalleryUi.THUMB_PX), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = shade)))
    }
}

// --- Y: the options ---------------------------------------------------------------------------------------------

/** The Gallery's Y menu, for the highlighted picture or the ones selected. Composed in the app root (App.kt). */
@Composable
fun GalleryMenu() {
    val ctx = LocalContext.current
    val open = GalleryUi.menu && GalleryUi.active
    val shown = rememberLatest(if (open) GalleryUi.current() else null)
    PanelGuard(open)
    val close: () -> Unit = { GalleryUi.menu = false; Nav.focusTick++ }
    ActionMenuHost(open, onClose = close) spec@{
        val s = shown ?: return@spec null
        if (GalleryUi.selecting) return@spec selectionMenu(ctx, s, close)
        val fav = GalleryFavs.has(s.file.path)
        val g = s.game
        val actions = buildList {
            add(MenuAction("fav", Tx.s(if (fav) R.string.apps_gallery_unfav else R.string.apps_gallery_fav), Glyph.Star, Palette.Butter, value = if (fav) "★" else null) {
                GalleryFavs.set(listOf(s.file.path), !fav)
            })
            add(MenuAction("share", Tx.s(R.string.apps_gallery_share), Glyph.Share, Palette.Sky) { close(); shareShots(ctx, listOf(s)) })
            if (GalleryUi.view.shots.count { !it.video } > 1) add(MenuAction("slides", Tx.s(R.string.apps_gallery_slideshow), Glyph.Play, Palette.Lavender) {
                close(); GalleryUi.startSlideshow()
            })
            if (!s.video) add(MenuAction(
                "wall", Tx.s(R.string.apps_gallery_wallpaper), Glyph.Backdrop, Palette.Mint,
                choices = listOf(
                    MenuChoice(Tx.s(R.string.look_wall_top), false, glyph = Glyph.TopScreen) { close(); setWallpaper(ctx, s, top = true, bottom = false) },
                    MenuChoice(Tx.s(R.string.look_wall_bottom), false, glyph = Glyph.BottomScreen) { close(); setWallpaper(ctx, s, top = false, bottom = true) },
                    MenuChoice(Tx.s(R.string.widgets_place_both), false, glyph = Glyph.Screens) { close(); setWallpaper(ctx, s, top = true, bottom = true) },
                ),
            ) {})
            if (!s.video && g != null) add(MenuAction(
                "art", Tx.s(R.string.apps_gallery_game_art), Glyph.FetchArt, Palette.Peach, sub = g.title,
                choices = listOf(MediaKind.Hero, MediaKind.Gameplay, MediaKind.Title).map { k ->
                    MenuChoice(k.label, false) { close(); useAsArt(g, k, s) }
                },
            ) {})
            add(MenuAction("select", Tx.s(R.string.apps_gallery_select_several), Glyph.Checklist, Palette.Mint) { close(); GalleryUi.startSelecting(s.file.path) })
            add(MenuAction("delete", Tx.s(R.string.apps_gallery_delete), Glyph.Trash, Palette.Peach) { close(); deleteShot(s) })
        }
        MenuSpec("gallerymenu:${s.file.path}", s.game?.title ?: s.source, GalleryText.when_(s.time), Palette.Peach, actions, aspect = 16f / 9f) {
            AsyncImage(rememberSizedRequest(s.file, GalleryUi.THUMB_PX), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
private fun selectionMenu(ctx: android.content.Context, s: Shot, close: () -> Unit): MenuSpec {
    val picked = GalleryUi.picked()
    val n = picked.size
    val order = GalleryUi.view.shots.map { it.file.path }
    val allFav = n > 0 && GalleryFavs.paths.containsAll(picked.map { it.file.path })
    val actions = buildList {
        if (n > 0) {
            add(MenuAction("fav", Tx.s(if (allFav) R.string.apps_gallery_unfav else R.string.apps_gallery_fav), Glyph.Star, Palette.Butter) {
                close(); GalleryFavs.set(picked.map { it.file.path }, !allFav)
            })
            add(MenuAction("share", Tx.p(R.plurals.apps_gallery_share_many, n, n), Glyph.Share, Palette.Sky) { close(); shareShots(ctx, picked) })
        }
        add(MenuAction("all", Tx.s(if (ShotPicks.allPicked(order, GalleryUi.picks)) R.string.apps_gallery_select_none else R.string.apps_gallery_select_all), Glyph.Checklist, Palette.Mint) {
            close(); GalleryUi.picks = ShotPicks.all(order, GalleryUi.picks)
        })
        if (n > 0) add(MenuAction("delete", Tx.s(R.string.apps_gallery_delete), Glyph.Trash, Palette.Peach, value = n.toString()) {
            close(); deleteShots(picked) { GalleryUi.stopSelecting() }
        })
        add(MenuAction("done", Tx.s(R.string.apps_gallery_select_done), Glyph.Close, Palette.Lavender) { close(); GalleryUi.stopSelecting() })
    }
    return MenuSpec("gallerymenu:sel", Tx.p(R.plurals.apps_gallery_selected, n), GalleryUi.albumTitle(GalleryUi.album), Palette.Peach, actions, aspect = 16f / 9f) {
        AsyncImage(rememberSizedRequest((picked.firstOrNull() ?: s).file, GalleryUi.THUMB_PX), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

/** Copies the picture into the wallpapers folder and puts it on the screens asked for. */
private fun setWallpaper(ctx: android.content.Context, s: Shot, top: Boolean, bottom: Boolean) {
    val app = ctx.applicationContext
    kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch {
        val made = withContext(Dispatchers.IO) { runCatching { copyWallpaper(app, android.net.Uri.fromFile(s.file)) }.getOrNull() }
        if (made == null) { Toasts.show(Tx.s(R.string.look_wall_own_failed)); Sounds.error(); return@launch }
        updateLook { l -> l.copy(wallTop = if (top) "file:${made.path}" else l.wallTop, wallBottom = if (bottom) "file:${made.path}" else l.wallBottom) }
        Sounds.confirm()
        Toasts.show(Tx.s(R.string.apps_gallery_wall_done))
    }
}

/** Makes the picture the game's background, gameplay or title screen art (as a picture picked in its edit screen). */
private fun useAsArt(g: Game, k: MediaKind, s: Shot) {
    kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching { s.file.length() <= (40 shl 20) && io.github.zahakj.tandem.data.Scraper.useLocal(g, k, s.file.readBytes()) }.getOrDefault(false)
        }
        if (ok) Sounds.confirm() else Sounds.error()
        Toasts.show(if (ok) Tx.s(R.string.library_art_from_picture, k.label) else Tx.s(R.string.library_art_bad_picture))
    }
}

/**
 * Android's share sheet for screenshots or clips: pick an app, and the app asks where they go (Discord asks for the
 * channel or chat). It gets copies in Tandem's cache, through its file provider, readable only by the app picked.
 */
private fun shareShots(ctx: android.content.Context, shots: List<Shot>) {
    if (shots.isEmpty()) return
    Thread({
        val uris = runCatching {
            val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            shots.map { s ->
                val copy = File(dir, s.file.name).let { if (it.exists()) File(dir, "${it.nameWithoutExtension} (${s.time}).${it.extension}") else it }
                s.file.copyTo(copy, overwrite = true)
                androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.shots", copy)
            }
        }.getOrNull()
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            if (uris.isNullOrEmpty()) { Toasts.show(Tx.s(R.string.apps_gallery_share_failed)); return@post }
            fun typeOf(s: Shot) = if (s.video) "video/mp4" else when (s.file.extension.lowercase()) {
                "jpg", "jpeg" -> "image/jpeg"
                "webp" -> "image/webp"
                else -> "image/png"
            }
            val types = shots.map(::typeOf).distinct()
            val type = types.singleOrNull() ?: if (shots.none { it.video }) "image/*" else "*/*"
            val send = if (uris.size == 1) {
                android.content.Intent(android.content.Intent.ACTION_SEND).setType(type).putExtra(android.content.Intent.EXTRA_STREAM, uris[0])
            } else {
                android.content.Intent(android.content.Intent.ACTION_SEND_MULTIPLE).setType(type).putParcelableArrayListExtra(android.content.Intent.EXTRA_STREAM, ArrayList(uris))
            }.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = android.content.ClipData.newRawUri(shots[0].file.name, uris[0]).also { c -> uris.drop(1).forEach { c.addItem(android.content.ClipData.Item(it)) } }
            val one = shots.singleOrNull()
            val title = one?.game?.title?.let { Tx.s(R.string.apps_gallery_share_game, it) } ?: Tx.s(R.string.apps_gallery_share_title)
            runCatching { ctx.startActivity(android.content.Intent.createChooser(send, title).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { Toasts.show(Tx.s(R.string.apps_gallery_share_none)) }
        }
    }, "tandem-share").start()
}

private fun deleteShot(s: Shot, after: () -> Unit = {}) {
    val ask = Tx.s(if (s.video) R.string.apps_gallery_delete_clip_ask else R.string.apps_gallery_delete_shot_ask)
    Confirm.hold(ask, Tx.s(R.string.apps_gallery_delete_detail, s.file.name, s.source), Tx.s(R.string.apps_gallery_delete)) {
        if (s.file.delete()) {
            GalleryFavs.drop(listOf(s.file.path))
            Toasts.show(Tx.s(if (s.video) R.string.apps_gallery_clip_deleted else R.string.apps_gallery_shot_deleted)); Gallery.version++; after()
        } else Toasts.show(Tx.s(R.string.apps_gallery_delete_failed))
    }
}

/** The tick on a picture while selecting: an empty ring, or filled in the Gallery's colour with a check. */
@Composable
private fun PickBadge(on: Boolean, color: Color, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 26.dp) {
    androidx.compose.foundation.Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f
        drawCircle(Color.Black.copy(alpha = 0.35f), r)
        if (on) drawCircle(color, r - 1.dp.toPx())
        drawCircle(Color.White, r - 1.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
        if (on) {
            val u = this.size.minDimension / 24f
            val tick = androidx.compose.ui.graphics.Path().apply { moveTo(7f * u, 12.5f * u); lineTo(10.5f * u, 16f * u); lineTo(17f * u, 8.5f * u) }
            drawPath(tick, Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(2.6f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
    }
}

/** Deletes several at once after one "are you sure?", the same way as one: straight from where each was found. */
private fun deleteShots(shots: List<Shot>, after: () -> Unit = {}) {
    if (shots.isEmpty()) return
    val n = shots.size
    val clips = shots.count { it.video }
    val ask = when (clips) {
        0 -> Tx.p(R.plurals.apps_gallery_delete_shots_ask, n, n)
        n -> Tx.p(R.plurals.apps_gallery_delete_clips_ask, n, n)
        else -> Tx.p(R.plurals.apps_gallery_delete_items_ask, n, n)
    }
    Confirm.hold(ask, Tx.s(R.string.apps_gallery_delete_many_detail), Tx.s(R.string.apps_gallery_delete)) {
        Thread({
            val gone = shots.filter { it.file.delete() }
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                GalleryFavs.drop(gone.map { it.file.path })
                Toasts.show(if (gone.size == n) Tx.p(R.plurals.apps_gallery_deleted_many, n, n) else Tx.s(R.string.apps_gallery_delete_some_failed, gone.size, n))
                Gallery.version++; after()
            }
        }, "tandem-gallery-delete").start()
    }
}
