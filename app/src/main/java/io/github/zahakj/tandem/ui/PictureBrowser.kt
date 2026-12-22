package io.github.zahakj.tandem.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Library
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/*
 * Choosing a picture from the handheld (custom art, a folder's design). Android's own photo picker lists every picture
 * on the device at once (texture packs, wallpapers, every scraped cover), so Tandem opens its own browser first: the
 * places pictures usually are (ROMs, Tandem's art, scraped media, Pictures, Download, the whole storage, SD cards),
 * folders first, pictures as thumbnails, driven with the D-pad. It starts in the folder used last. Android's Files app
 * (opened in that folder when it can be) and the photo picker stay a press away, for pictures elsewhere.
 *
 * Callers take a [PictureChooser] with [rememberPictureChooser] and get a Uri back the same way from all three (a file
 * Uri from the browser, which their content resolver reads like any other).
 */

/** One place on the browser's strip. */
class PicturePlace(val id: String, val label: String, val dir: File, val color: Color)

object PictureBrowser {
    /** An open browser: what it is for ([title]), whether it wants videos, and where the answer goes. */
    class Ask(val title: String, val video: Boolean, val onFile: (File) -> Unit, val files: () -> Unit, val photos: () -> Unit)

    var ask by mutableStateOf<Ask?>(null)
        private set

    /** The folder shown, and the place on the strip it is in. */
    var dir by mutableStateOf<File?>(null)
    var place by mutableStateOf<String?>(null)

    /** Folders first, then pictures by name; or newest first (X). */
    var newest by mutableStateOf(false)

    private const val PREFS = "picture_browser"

    private val IMAGES = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "heic", "heif", "avif")
    private val VIDEOS = setOf("mp4", "webm", "mkv", "mov", "m4v")

    fun open(a: Ask, ctx: Context) {
        val last = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("dir", null)?.let(::File)?.takeIf { it.isDirectory }
        dir = last ?: Library.romsDir
        place = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("place", null).takeIf { last != null } ?: "roms"
        ask = a
    }

    fun close() { ask = null }

    fun accepts(f: File, video: Boolean): Boolean = f.isFile && f.extension.lowercase() in (if (video) VIDEOS else IMAGES)

    /** [f] picked: kept as the folder to start in next time, then handed over. */
    fun pick(f: File, ctx: Context) {
        val a = ask ?: return
        f.parentFile?.let { remember(ctx, it) }
        ask = null
        Sounds.confirm()
        a.onFile(f)
    }

    private fun remember(ctx: Context, d: File) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("dir", d.path).putString("place", place).apply()

    /** The places on the strip that exist on this handheld. Reads the disk: call off the main thread. */
    fun places(ctx: Context): List<PicturePlace> {
        val root = Environment.getExternalStorageDirectory()
        val roms = Library.romsDir
        val list = mutableListOf(
            PicturePlace("roms", Tx.s(R.string.library_pictures_place_roms), roms, Palette.Mint),
            PicturePlace("art", Tx.s(R.string.library_pictures_place_art), File(roms, "tandem/art"), Palette.Butter),
            PicturePlace("media", Tx.s(R.string.library_pictures_place_media), File(roms, "downloaded_media"), Palette.Sky),
            PicturePlace("pictures", Tx.s(R.string.library_pictures_place_pictures), File(root, Environment.DIRECTORY_PICTURES), Palette.Peach),
            PicturePlace("download", Tx.s(R.string.library_pictures_place_download), File(root, Environment.DIRECTORY_DOWNLOADS), Palette.Lavender),
            PicturePlace("device", Tx.s(R.string.library_pictures_place_device), root, Palette.Muted),
        )
        // Other ROM folders and SD cards, by their own names.
        Library.roots().drop(1).forEachIndexed { i, r -> list += PicturePlace("root$i", r.name, r, Palette.Mint) }
        runCatching {
            ctx.getSystemService(StorageManager::class.java).storageVolumes.filter { !it.isPrimary }.forEachIndexed { i, v ->
                val d = v.directory ?: return@forEachIndexed
                list += PicturePlace("card$i", v.getDescription(ctx), d, Palette.Butter)
            }
        }
        return list.filter { it.dir.isDirectory }.distinctBy { it.dir.path }
    }

    /** What [d] holds for the browser: folders (no hidden ones), then the pictures (or videos) it can take. */
    fun list(d: File, video: Boolean, newest: Boolean): List<File> {
        val all = d.listFiles().orEmpty().filter { !it.name.startsWith(".") }
        val folders = all.filter { it.isDirectory }.sortedBy { it.name.lowercase() }
        val pics = all.filter { accepts(it, video) }.let { p -> if (newest) p.sortedByDescending { it.lastModified() } else p.sortedBy { it.name.lowercase() } }
        return folders + pics
    }

    /** The first picture in folder [d], for its tile (null when there is none at its top). */
    fun cover(d: File, video: Boolean): File? =
        d.listFiles().orEmpty().asSequence().filter { !it.name.startsWith(".") && accepts(it, video) }.minByOrNull { it.name.lowercase() }

    /** The folder shown, for Android's Files app to open on (only on the shared storage it can name). */
    fun startUri(): Uri? {
        val d = dir ?: return null
        val root = Environment.getExternalStorageDirectory()
        val rel = d.relativeToOrNull(root)?.path ?: return null
        return DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:$rel")
    }
}

/** Android's Files app (DocumentsUI), opened in the folder the browser is showing. */
private class OpenDocumentHere : ActivityResultContracts.OpenDocument() {
    override fun createIntent(context: Context, input: Array<String>): Intent = super.createIntent(context, input).apply {
        PictureBrowser.startUri()?.let { putExtra(DocumentsContract.EXTRA_INITIAL_URI, it) }
    }
}

/** Opens the picture browser; see [rememberPictureChooser]. */
class PictureChooser internal constructor(private val ctx: Context, private val files: (Boolean) -> Unit, private val photos: (Boolean) -> Unit, private val onUri: (Uri) -> Unit) {
    /** Opens the browser titled [title]; [video] for a video instead of a picture. */
    fun launch(title: String, video: Boolean = false) = PictureBrowser.open(
        PictureBrowser.Ask(title, video, onFile = { onUri(Uri.fromFile(it)) }, files = { files(video) }, photos = { photos(video) }),
        ctx,
    )
}

/**
 * A picture chooser: Tandem's own browser first, with Android's Files app and the photo picker in it. [onUri] gets the
 * chosen picture (a file Uri from the browser, a content Uri from the other two), read at once by the caller.
 */
@Composable
fun rememberPictureChooser(onUri: (Uri) -> Unit): PictureChooser {
    val ctx = LocalContext.current
    val latest by rememberUpdatedState(onUri)
    val files = rememberLauncherForActivityResult(OpenDocumentHere()) { uri -> if (uri != null) latest(uri) }
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) latest(uri) }
    return remember(ctx) {
        PictureChooser(
            ctx,
            files = { video ->
                runCatching { files.launch(if (video) arrayOf("video/*") else arrayOf("image/*")) }.onFailure { Toasts.show(Tx.s(R.string.library_pictures_no_files_app)) }
            },
            photos = { video ->
                val type = if (video) ActivityResultContracts.PickVisualMedia.VideoOnly else ActivityResultContracts.PickVisualMedia.ImageOnly
                runCatching { photos.launch(PickVisualMediaRequest(type)) }.onFailure { Toasts.show(Tx.s(R.string.library_pictures_no_photos)) }
            },
        ) { latest(it) }
    }
}

private const val ROUTE = "pictures"

/** The browser itself, composed in the app root over the editors that open it. */
@Composable
fun PictureBrowserHost() {
    val ctx = LocalContext.current
    // The launchers for PictureAsk (choosers asked for outside a composable).
    val global = rememberPictureChooser { uri -> PictureAsk.deliver(uri) }
    androidx.compose.runtime.SideEffect { PictureAsk.chooser = global }
    val ask = PictureBrowser.ask
    val shown = rememberLatest(ask)
    val visible = ask != null
    val places by produceState(emptyList<PicturePlace>(), visible) {
        if (visible) value = withContext(Dispatchers.IO) { PictureBrowser.places(ctx) }
    }
    fun go(d: File, from: File? = null) {
        PictureBrowser.dir = d
        if (from != null) FocusMemory.remember("$ROUTE:${d.path}", from.path)
        Nav.focusTick++
    }
    // The place the folder shown is in (the deepest one that holds it).
    fun placeOf(d: File): PicturePlace? = places.filter { d.path == it.dir.path || d.path.startsWith(it.dir.path + "/") }.maxByOrNull { it.dir.path.length }
    fun up(): Boolean {
        val d = PictureBrowser.dir ?: return false
        val p = placeOf(d)
        if (p == null || d.path == p.dir.path) return false
        go(d.parentFile ?: return false, from = d)
        Sounds.back()
        return true
    }
    fun step(by: Int) {
        if (places.isEmpty()) return
        val i = places.indexOfFirst { it.id == PictureBrowser.place }.let { if (it < 0) 0 else it }
        val p = places[(i + by).mod(places.size)]
        PictureBrowser.place = p.id
        go(p.dir)
        Sounds.page()
    }
    // L1 / R1 the places, X the order; B goes up a folder before it closes (the scrim's onClose).
    InterceptButtons(visible, front = true) { b ->
        when (b) {
            Button.L1 -> { step(-1); true }
            Button.R1 -> { step(1); true }
            Button.X -> { PictureBrowser.newest = !PictureBrowser.newest; Sounds.toggle(); true }
            else -> false
        }
    }
    OverlayPanel(visible, onClose = { if (!up()) { PictureBrowser.close(); Sounds.back() } }) {
        val a = shown ?: return@OverlayPanel
        val dir = PictureBrowser.dir ?: Library.romsDir
        val here = placeOf(dir)
        val route = "$ROUTE:${dir.path}"
        val entries by produceState<List<File>?>(null, dir, a.video, PictureBrowser.newest) {
            value = withContext(Dispatchers.IO) { runCatching { PictureBrowser.list(dir, a.video, PictureBrowser.newest) }.getOrDefault(emptyList()) }
        }
        val list = entries
        val canUp = here != null && dir.path != here.dir.path
        val keys = remember(list, canUp) { (if (canUp) listOf("up") else emptyList()) + list.orEmpty().map { it.path } }
        val target = rememberFocusTarget(route, keys)
        // A folder's files arrive after it opens: the highlight lands on them then, not on the place strip.
        val loaded = list != null
        androidx.compose.runtime.LaunchedEffect(route, loaded) { if (loaded) Nav.focusTick++ }
        Column(Modifier.fillMaxSize().background(Palette.Card, RoundedCornerShape(26.dp)).padding(top = 14.dp)) {
            Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(a.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val crumb = here?.let { p -> listOf(p.label) + dir.relativeTo(p.dir).path.split('/').filter { it.isNotEmpty() } } ?: listOf(dir.path)
                    Text(crumb.joinToString("  ›  "), style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // Pictures elsewhere: Android's Files app (in this folder when it can), or the photo picker.
                ChipButton(Tx.s(R.string.library_pictures_files_app), Glyph.Folder, Palette.Sky, Modifier.takesFocus(route, "files", false)) { PictureBrowser.close(); a.files() }
                Spacer(Modifier.width(8.dp))
                ChipButton(Tx.s(R.string.library_pictures_photos), Glyph.Image, Palette.Peach, Modifier.takesFocus(route, "photos", false)) { PictureBrowser.close(); a.photos() }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                ButtonHint("L1", "", Palette.Lavender)
                LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)) {
                    items(places, key = { it.id }) { p ->
                        val on = p.id == here?.id
                        FocusCard(Modifier.height(34.dp).takesFocus(route, "place:${p.id}", false), glow = p.color, shape = RoundedCornerShape(17.dp), onClick = {
                            PictureBrowser.place = p.id
                            go(p.dir)
                        }) {
                            Box(Modifier.fillMaxHeight().background(if (on) p.color else Palette.CardHigh).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(p.label, style = MaterialTheme.typography.titleSmall, color = if (on) Palette.NightDeep else Palette.Text, maxLines = 1)
                            }
                        }
                    }
                }
                ButtonHint("R1", "", Palette.Lavender)
            }
            val grid = rememberLazyGridState()
            KeepInView(grid, keys.indexOf(target))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    list == null -> Unit
                    list.isEmpty() && !canUp -> PipNote(Tx.s(R.string.library_pictures_empty), Tx.s(R.string.library_pictures_empty_detail), mood = 2, modifier = Modifier.align(Alignment.Center))
                    else -> LazyVerticalGrid(
                        GridCells.Adaptive(140.dp),
                        Modifier.fillMaxSize().fadingEdges(grid),
                        state = grid,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = FocusRoom),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (canUp) item(key = "up", contentType = "folder") {
                            FolderTile(Tx.s(R.string.library_pictures_up), null, a.video, Modifier.takesFocus(route, "up", target == "up"), up = true) { up() }
                        }
                        items(list, key = { it.path }, contentType = { if (it.isDirectory) "folder" else "picture" }) { f ->
                            val m = Modifier.takesFocus(route, f.path, target == f.path)
                            if (f.isDirectory) FolderTile(f.name, f, a.video, m) { go(f) }
                            else PictureTile(f, a.video, m) { PictureBrowser.pick(f, ctx) }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                ButtonHint("A", Tx.s(R.string.library_pictures_hint_use), Palette.Mint)
                ButtonHint("B", if (canUp) Tx.s(R.string.library_pictures_up) else Tx.s(R.string.common_back), Palette.Lavender)
                ButtonHint("X", if (PictureBrowser.newest) Tx.s(R.string.library_pictures_sort_name) else Tx.s(R.string.library_pictures_sort_newest), Palette.Butter, onClick = {
                    PictureBrowser.newest = !PictureBrowser.newest
                })
                Spacer(Modifier.weight(1f))
                if (list != null) {
                    val n = list.count { it.isFile }
                    Text(Tx.p(R.plurals.library_pictures_count, n), style = MaterialTheme.typography.labelLarge, color = Palette.Muted)
                }
            }
        }
    }
}

@Composable
private fun ChipButton(label: String, glyph: Glyph, color: Color, modifier: Modifier, onClick: () -> Unit) {
    FocusCard(modifier.height(38.dp), glow = color, shape = RoundedCornerShape(19.dp), onClick = onClick) {
        Row(Modifier.fillMaxHeight().background(Palette.CardHigh).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(glyph, color, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        }
    }
}

/** First pictures of folders, read once each (null: none at its top). */
private val Covers = mutableStateMapOf<String, File?>()

@Composable
private fun FolderTile(name: String, dir: File?, video: Boolean, modifier: Modifier, up: Boolean = false, onClick: () -> Unit) {
    val key = dir?.path
    if (key != null && key !in Covers) androidx.compose.runtime.LaunchedEffect(key) {
        Covers[key] = withContext(Dispatchers.IO) { runCatching { PictureBrowser.cover(dir, video) }.getOrNull() }
    }
    val cover = key?.let { Covers[it] }
    val ctx = LocalContext.current
    FocusCard(modifier.aspectRatio(1f), glow = Palette.Butter, shape = RoundedCornerShape(16.dp), onClick = onClick) {
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Palette.Butter.copy(alpha = 0.22f), Palette.CardHigh)))) {
            if (cover != null) AsyncImage(
                sizedRequest(ctx, cover, 220), null,
                Modifier.fillMaxSize().padding(start = 34.dp, top = 34.dp, end = 10.dp, bottom = 34.dp).background(Palette.NightDeep, RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Fit,
            )
            GlyphIcon(if (up) Glyph.Back else Glyph.Folder, Palette.Butter, Modifier.padding(10.dp).size(24.dp))
            Text(
                name, Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PictureTile(f: File, video: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val ctx = LocalContext.current
    FocusCard(modifier.aspectRatio(1f), glow = Palette.Mint, shape = RoundedCornerShape(16.dp), onClick = onClick) {
        Box(Modifier.fillMaxSize().background(Palette.NightDeep)) {
            AsyncImage(sizedRequest(ctx, f, 280), null, Modifier.fillMaxSize().padding(6.dp), contentScale = ContentScale.Fit)
            if (video) GlyphIcon(Glyph.Play, Palette.Text, Modifier.align(Alignment.Center).size(30.dp))
            val label = MaterialTheme.typography.labelSmall
            Text(
                f.name,
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                    .padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 5.dp),
                style = label, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Start,
            )
        }
    }
}

/**
 * For places that aren't composables (a settings row's picker card): the browser with the Files app and Photos
 * chips, as [rememberPictureChooser] gives an editor. [PictureBrowserHost] keeps the launchers.
 */
object PictureAsk {
    internal var chooser: PictureChooser? = null
    private var pending: ((Uri) -> Unit)? = null

    fun choose(title: String, video: Boolean = false, onUri: (Uri) -> Unit) {
        val c = chooser ?: return
        pending = onUri
        c.launch(title, video)
    }

    internal fun deliver(uri: Uri) { pending?.invoke(uri); pending = null }
}

/**
 * Wallpaper › Your own picture…: a picture chosen in the browser (or the Files app, or Photos) is copied into
 * ROMs/tandem/wallpapers, where the wallpaper rows list it, and put on [slot] at once.
 */
fun pickWallpaper(ctx: Context, slot: ScreenSlot) = PictureAsk.choose(Tx.s(R.string.look_wall_own_title)) { uri ->
    val app = ctx.applicationContext
    kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch {
        val made = withContext(Dispatchers.IO) { runCatching { copyWallpaper(app, uri) }.getOrNull() }
        if (made == null) { Toasts.show(Tx.s(R.string.look_wall_own_failed)); Sounds.error(); return@launch }
        Facts.refresh(app)
        updateLook { if (slot == ScreenSlot.Top) it.copy(wallTop = "file:${made.path}") else it.copy(wallBottom = "file:${made.path}") }
        Toasts.show(Tx.s(R.string.look_wall_own_done, made.name))
    }
}

/** Copies [uri] into the wallpapers folder under its own name (a number added when that name is taken). Blocking. */
internal fun copyWallpaper(ctx: Context, uri: Uri): File {
    val name = (if (uri.scheme == "file") uri.path?.let { File(it).name } else null)
        ?: ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        ?: "wallpaper.png"
    val safe = name.replace(Regex("""[\\/:*?"<>|]"""), "_")
    wallpaperDir.mkdirs()
    var out = File(wallpaperDir, safe)
    var n = 2
    while (out.exists()) { out = File(wallpaperDir, "${safe.substringBeforeLast('.')} ($n).${safe.substringAfterLast('.', "png")}"); n++ }
    ctx.contentResolver.openInputStream(uri)!!.use { i -> out.outputStream().use { o -> i.copyTo(o) } }
    return out
}
