package io.github.zahakj.tandem.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Dates
import io.github.zahakj.tandem.CacheFolder
import io.github.zahakj.tandem.DeleteRules
import io.github.zahakj.tandem.DeleteVerdict
import io.github.zahakj.tandem.FileEntry
import io.github.zahakj.tandem.FileOrder
import io.github.zahakj.tandem.FileSort
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.Library
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.SizedPath
import io.github.zahakj.tandem.StorageActions
import io.github.zahakj.tandem.StorageKind
import io.github.zahakj.tandem.StorageProbe
import io.github.zahakj.tandem.StorageReport
import io.github.zahakj.tandem.StorageRules
import io.github.zahakj.tandem.Tx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.withContext
import java.io.File

/*
 * System › Storage: the internal storage's used and free space split by what fills it (StorageKind: games, PC games,
 * art and videos, emulator data, Tandem, apps, other), measured on a background thread that stops when the page
 * closes and is kept between visits (StorageProbe.scan); a file browser (folders first, sized as they are measured,
 * sorted by size, name or date with X); smart places (largest files, emulator caches, old shader caches, Tandem's
 * cache); and Y › Delete with a held confirm that says what goes and how much it frees. A game's file is deleted the
 * game's way (DeleteGame.kt), so the library follows; what may go at all is DeleteRules (StorageMap.kt).
 */

/** What the list on the right shows. */
sealed interface StorageView {
    val key: String

    data object Places : StorageView { override val key = "places" }
    data class Folder(val rel: String) : StorageView { override val key = "dir:$rel" }
    data object Largest : StorageView { override val key = "largest" }
    data class Caches(val oldOnly: Boolean) : StorageView { override val key = if (oldOnly) "old" else "caches" }
}

/** A row in the list: a place, a folder, a file or a cache folder. */
class StorageEntry(
    val key: String,
    val title: String,
    val detail: String?,
    val bytes: Long?,
    val color: Color,
    val glyph: Glyph,
    /** Where it is, relative to shared storage; null for places that aren't one folder. */
    val rel: String? = null,
    val isDir: Boolean = false,
    val modified: Long = 0,
    val game: Game? = null,
    val cache: CacheFolder? = null,
    /** Shown read-only: A explains instead of opening, and Delete isn't offered. */
    val locked: Boolean = false,
    val open: (() -> Unit)? = null,
)

object StoragePage {
    const val ROUTE = "tool:system:storage"
    /** Screenshots (app/src/shots): show what was set, measure nothing. */
    internal var still = false
    /** A finished scan younger than this is shown as it is; an older one is measured again on opening. */
    private const val FRESH_MS = 10 * 60_000L

    var report by mutableStateOf<StorageReport?>(null)
    var scanning by mutableStateOf(false)
    var rules by mutableStateOf<DeleteRules?>(null)
    var storageRules: StorageRules? = null
    /** Bumped to measure again. */
    var rescan by mutableIntStateOf(0)
    private var handled = 0
    val stack = mutableStateListOf<StorageView>()
    val view: StorageView get() = stack.lastOrNull() ?: StorageView.Places
    var sort by mutableStateOf(FileSort.Size)
    /** Folders measured while browsing (deeper than the scan keeps), by relative path. */
    val sizes = mutableStateMapOf<String, Long>()
    /** Bumped after a delete, so listings are read again. */
    var version by mutableIntStateOf(0)
    var focused by mutableStateOf<StorageEntry?>(null)
    var menu by mutableStateOf<StorageEntry?>(null)
    /** Where each row's icon is, so Y lifts the icon rather than the whole wide row (a thin strip once it fits). */
    private val icons = HashMap<String, androidx.compose.ui.layout.LayoutCoordinates>()

    fun iconAt(key: String, at: androidx.compose.ui.layout.LayoutCoordinates) { icons[key] = at }

    /** Y (or a long press) on [e]: its options, lifted from its icon. */
    fun openMenu(e: StorageEntry) {
        icons[e.key]?.takeIf { it.isAttached }?.let { ActionMenu.focusAt(it, 0.32f) }
        menu = e
    }

    fun routeOf(v: StorageView) = "$ROUTE:${v.key}"

    /**
     * Which side holds the highlight: the list on the end side (true) or the categories. Only that side asks for the
     * focus, so the two never pass it back and forth (each ask was a tick and a new bottom screen).
     */
    var listSide by mutableStateOf(true)
    /** When the list last changed view (a folder opened or left), for [onKinds]. */
    private var turnedAt = 0L
    /** The highlight is about to land in a new view by itself: that landing makes no sound. */
    var landing = false
    /** The last listing of each folder opened, shown at once when it is opened again (B back out). */
    val listings = HashMap<String, List<FileEntry>>()

    private fun turned() {
        icons.clear()
        listSide = true
        landing = true
        turnedAt = android.os.SystemClock.uptimeMillis()
    }

    /** A category took the highlight. A move the list made by itself while turning (focus falling over) doesn't count. */
    fun onKinds() {
        if (android.os.SystemClock.uptimeMillis() - turnedAt > 700) listSide = false
        focused = null
    }

    /** A row of the list took the highlight; [quiet] when it landed there by itself. */
    fun onEntry(e: StorageEntry) {
        listSide = true
        if (landing) { landing = false; Sounds.hush(60) }
        // While the D-pad is held the bottom screen waits for the highlight to rest (Selection.follow), as in Settings.
        io.github.zahakj.tandem.Selection.follow { focused = e }
    }

    fun push(v: StorageView) { stack.add(v); turned(); Nav.focusTick++ }

    fun pop() {
        if (stack.isEmpty()) return
        turned()
        val left = stack.removeAt(stack.lastIndex)
        FocusMemory.remember(routeOf(view), "e:" + when (left) {
            is StorageView.Folder -> "dir:" + left.rel
            StorageView.Largest -> "place:largest"
            is StorageView.Caches -> if (left.oldOnly) "place:old" else "place:caches"
            StorageView.Places -> "places"
        })
        Nav.focusTick++
    }

    /** Opens the folder at [rel] from the places: the places stay under it, so B comes back. */
    fun browse(rel: String) { stack.clear(); push(StorageView.Folder(rel)) }

    /** A folder's size: what the scan measured, or what browsing measured since. */
    fun sizeOf(rel: String): Long? = sizes[rel] ?: report?.dirs?.get(rel)

    fun needsScan(): Boolean {
        val r = report ?: return true
        return rescan != handled || !r.complete || System.currentTimeMillis() - r.at > FRESH_MS
    }

    suspend fun run(ctx: Context) {
        if (still) return
        if (report == null) report = withContext(Dispatchers.IO) { StorageProbe.load(ctx) }
        // Free space as it is now (the Monitor and the side panel read the same), not as it was at the last scan.
        val (free, total) = withContext(Dispatchers.IO) { StorageProbe.volume() }
        if (total > 0) report = report?.copy(free = free, total = total)
        withContext(Dispatchers.IO) {
            val r = StorageProbe.deleteRules(ctx)
            val s = StorageProbe.rules(ctx)
            withContext(Dispatchers.Main) { rules = r; storageRules = s }
        }
        if (!needsScan()) return
        handled = rescan
        val showPartial = report?.complete != true
        scanning = true
        val main = Handler(Looper.getMainLooper())
        try {
            val done = withContext(Dispatchers.IO) {
                StorageProbe.scan(ctx, { isActive }) { p -> if (showPartial) main.post { if (scanning) report = p } }
            }
            if (done != null) {
                report = done
                sizes.clear()
                withContext(Dispatchers.IO) { StorageProbe.save(ctx, done) }
            }
        } finally {
            scanning = false
        }
    }

    /** What is in the folder at [rel], sorted. Blocking. */
    fun list(rel: String, by: FileSort): List<FileEntry> {
        val dir = StorageProbe.file(rel)
        val entries = dir.listFiles().orEmpty().map { f ->
            val r = if (rel.isEmpty()) f.name else "$rel/${f.name}"
            val isDir = f.isDirectory
            FileEntry(f.name, r, isDir, if (isDir) sizeOf(r) else f.length(), f.lastModified())
        }
        return FileOrder.sort(entries, by)
    }

    fun kindLabel(k: StorageKind): String = Tx.s(
        when (k) {
            StorageKind.Games -> R.string.system_disk_kind_games
            StorageKind.Pc -> R.string.system_disk_kind_pc
            StorageKind.Media -> R.string.system_disk_kind_media
            StorageKind.Emulators -> R.string.system_disk_kind_emulators
            StorageKind.Tandem -> R.string.system_disk_kind_tandem
            StorageKind.Apps -> R.string.system_disk_kind_apps
            StorageKind.Other -> R.string.system_disk_kind_other
        },
    )

    fun kindColor(k: StorageKind): Color = when (k) {
        StorageKind.Games -> Palette.Mint
        StorageKind.Pc -> Palette.Sky
        StorageKind.Media -> Palette.Peach
        StorageKind.Emulators -> Palette.Lavender
        StorageKind.Tandem -> Palette.Butter
        StorageKind.Apps -> Color(0xFF7C8AA8)
        StorageKind.Other -> Palette.Muted
    }

    fun sortLabel(s: FileSort): String = Tx.s(
        when (s) {
            FileSort.Size -> R.string.system_disk_sort_size
            FileSort.Name -> R.string.system_disk_sort_name
            FileSort.Date -> R.string.system_disk_sort_date
        },
    )

    /** A on a category: where its space is. */
    fun openKind(ctx: Context, k: StorageKind) {
        val roms = StorageProbe.rel(Library.romsDir) ?: "ROMs"
        when (k) {
            StorageKind.Games -> browse(roms)
            StorageKind.Pc -> {
                val pc = report?.systems?.firstOrNull { storageRules?.ruleAt(it.rel) == StorageKind.Pc }?.rel
                browse(pc ?: roms)
            }
            StorageKind.Media -> browse("$roms/downloaded_media")
            StorageKind.Emulators -> { stack.clear(); push(StorageView.Caches(false)) }
            StorageKind.Tandem -> clearTandemCache(ctx)
            StorageKind.Apps -> Panels.openApps()
            StorageKind.Other -> browse("")
        }
    }

    fun clearTandemCache(ctx: Context) {
        Confirm.hold(Tx.s(R.string.system_disk_tandem_clear_ask), Tx.s(R.string.system_disk_tandem_clear_detail), Tx.s(R.string.system_disk_tandem_clear)) {
            var freed = 0L
            inBackground({ freed = StorageProbe.clearOwnCache(ctx) }) {
                Sounds.confirm()
                Toasts.show(Tx.s(R.string.system_disk_tandem_cleared, size(freed)))
                report = report?.let { it.copy(free = it.free + freed, kinds = it.kinds + (StorageKind.Tandem.name to (it.kind(StorageKind.Tandem) - freed).coerceAtLeast(0))) }
            }
        }
    }

    /**
     * Y › Delete: a game's file goes the game's way (its popup, its parts, the library); anything else after a held
     * confirm naming it and the space it frees, with a warning for an app's cache or a folder of games. Refused
     * things say why.
     */
    fun askDelete(ctx: Context, e: StorageEntry) {
        val rel = e.rel ?: return
        val f = StorageProbe.file(rel)
        val game = e.game
        if (game != null && !e.isDir) { DeleteGame.ask(ctx, game); return }
        if (RunningGames.list.any { r -> r.game?.file?.absolutePath?.let { it == f.absolutePath || it.startsWith(f.absolutePath + "/") } == true }) {
            Sounds.error(); Toasts.show(Tx.s(R.string.system_disk_running)); return
        }
        var holds = 0
        var bytes = e.bytes
        var verdict: DeleteVerdict? = null
        val isDir = e.isDir || e.cache != null
        inBackground({
            val path = f.absolutePath + "/"
            holds = if (isDir) Libraries.games.count { it.file.absolutePath.startsWith(path) } else 0
            verdict = StorageProbe.deleteRules(ctx).check(StorageProbe.rel(f), isDir, holds > 0)
            if (bytes == null && verdict !is DeleteVerdict.Refuse) bytes = StorageProbe.sizeOf(f) { true }
        }) {
            when (val v = verdict) {
                is DeleteVerdict.Refuse -> { Sounds.error(); Toasts.show(refusal(v.why)) }
                null -> Unit
                else -> {
                    val n = bytes ?: 0L
                    val what = Tx.s(if (isDir) R.string.system_disk_delete_detail_folder else R.string.system_disk_delete_detail_file, rel, size(n))
                    val warning = when ((v as? DeleteVerdict.Warn)?.why) {
                        DeleteVerdict.Why.AppCache -> Tx.s(R.string.system_disk_warn_cache)
                        DeleteVerdict.Why.HoldsGames -> Tx.p(R.plurals.system_disk_warn_games, holds, holds)
                        else -> null
                    }
                    Confirm.hold(
                        Tx.s(R.string.system_disk_delete_ask, e.title),
                        listOfNotNull(what, warning).joinToString("\n\n"),
                        Tx.s(R.string.system_disk_delete),
                    ) { delete(ctx, e, f, n, holds > 0) }
                }
            }
        }
    }

    private fun delete(ctx: Context, e: StorageEntry, f: File, bytes: Long, holdsGames: Boolean) {
        var freed: Long? = null
        var free = 0L
        inBackground({
            freed = StorageProbe.delete(ctx, f, bytes, holdsGames)
            free = StorageProbe.volume().first
        }) {
            val got = freed
            if (got == null) { Sounds.error(); Toasts.show(Tx.s(R.string.system_disk_delete_failed, e.title)); return@inBackground }
            Sounds.confirm()
            Toasts.show(Tx.s(R.string.system_disk_deleted, e.title, size(got)))
            afterDelete(e, got, free)
            val rel = e.rel.orEmpty()
            if (StorageProbe.libraryRoots().any { rel.startsWith("$it/", ignoreCase = true) }) LibraryScan.rescan(ctx)
        }
    }

    /** The report without what was just deleted, so the bar, the places and the sizes agree at once. */
    private fun afterDelete(e: StorageEntry, bytes: Long, free: Long) {
        val rel = e.rel ?: return
        val r = report
        if (r != null) {
            val kind = storageRules?.kindOf(rel) ?: StorageKind.Other
            val dirs = r.dirs.filterKeys { it != rel && !it.startsWith("$rel/") }.mapValues { (k, v) ->
                if (k.isEmpty() || rel.startsWith("$k/")) (v - bytes).coerceAtLeast(0) else v
            }
            report = r.copy(
                free = if (free > 0) free else r.free + bytes,
                kinds = r.kinds + (kind.name to (r.kind(kind) - bytes).coerceAtLeast(0)),
                dirs = dirs,
                largest = r.largest.filter { it.rel != rel && !it.rel.startsWith("$rel/") },
                caches = r.caches.filter { it.path != e.cache?.path },
                systems = r.systems.filter { it.rel != rel }.map { if (rel.startsWith(it.rel + "/")) it.copy(bytes = (it.bytes - bytes).coerceAtLeast(0)) else it },
            )
        }
        sizes.keys.filter { it == rel || it.startsWith("$rel/") }.forEach { sizes.remove(it) }
        for (k in sizes.keys.toList()) if (rel.startsWith("$k/")) sizes[k] = ((sizes[k] ?: 0) - bytes).coerceAtLeast(0)
        listings.remove(rel.substringBeforeLast('/', ""))
        landing = true
        version++
        Nav.focusTick++
    }

    const val TANDEM_CACHE = "place:tandem"

    /** The ROMs folder, relative to shared storage. */
    fun romsRel(): String = StorageProbe.rel(Library.romsDir) ?: "ROMs"

    /** Y › Show in its folder (a big file): that folder's listing with the file highlighted; B comes back here. */
    fun showInFolder(rel: String) {
        val v = StorageView.Folder(rel.substringBeforeLast('/', ""))
        FocusMemory.remember(routeOf(v), "e:file:$rel")
        push(v)
    }

    /** Y › Show in Files: the Files app (which browses ROMs) on the folder that holds [rel], with it highlighted. */
    fun showInFiles(rel: String) {
        val roms = romsRel()
        val parts = rel.substring(roms.length).split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return
        var dir = Library.romsDir
        FilesState.stack.clear()
        for (p in parts.dropLast(1)) { dir = File(dir, p); FilesState.stack.add(dir) }
        FocusMemory.remember("${Route.Tool("files").key}:${dir.path}", File(dir, parts.last()).path)
        Nav.go(Route.Tool("files"))
    }

    fun refusal(why: DeleteVerdict.Why): String = Tx.s(
        when (why) {
            DeleteVerdict.Why.StorageRoot -> R.string.system_disk_refuse_root
            DeleteVerdict.Why.LibraryRoot -> R.string.system_disk_refuse_library
            DeleteVerdict.Why.HoldsLibrary -> R.string.system_disk_refuse_holds_library
            DeleteVerdict.Why.SystemFolder -> R.string.system_disk_refuse_standard
            DeleteVerdict.Why.Tandem -> R.string.system_disk_refuse_tandem
            DeleteVerdict.Why.AndroidFolder -> R.string.system_disk_refuse_android
            else -> R.string.system_disk_refuse_outside
        },
    )

    fun button(b: Button): Boolean {
        return when (b) {
            Button.Y -> { focused?.let { openMenu(it) }; true }
            Button.X -> {
                sort = FileOrder.next(sort)
                Toasts.show(Tx.s(R.string.system_disk_sorted, sortLabel(sort)))
                true
            }
            Button.Select -> { rescan++; Toasts.show(Tx.s(R.string.system_disk_measuring_again)); true }
            else -> false
        }
    }
}

@Composable
internal fun StorageTab() {
    val ctx = LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    // Measures only while the page shows and Tandem is in front: a game started from here stops the walk at once.
    LaunchedEffect(owner, StoragePage.rescan) { owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) { StoragePage.run(ctx) } }
    BackHandler(enabled = StoragePage.stack.isNotEmpty() && toolActive(SystemUi.ID) && SystemUi.tab == SystemUi.STORAGE) { StoragePage.pop() }
    // A game deleted through its own popup: read the folder again once the popup has gone.
    val deleting = DeleteGame.request != null
    LaunchedEffect(deleting) { if (!deleting) StoragePage.version++ }
    Row(Modifier.fillMaxSize().padding(top = 4.dp)) {
        StorageSide(Modifier.width(300.dp).fillMaxHeight())
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) { StorageList() }
    }
}

@Composable
private fun StorageSide(modifier: Modifier) {
    val ctx = LocalContext.current
    val r = StoragePage.report
    val route = StoragePage.ROUTE
    val split = r?.split.orEmpty()
    val kinds = StorageKind.entries.filter { k -> r == null || !r.complete || (split[k] ?: 0) > 0 || k == StorageKind.Other }
    val keys = kinds.map { "kind:${it.name}" }
    val target = rememberFocusTarget(route, keys)
    val state = rememberRouteListState(route)
    KeepInView(state, keys.indexOf(target) + 1)
    LazyColumn(
        modifier.fadingEdges(state), state = state,
        contentPadding = PaddingValues(start = 0.dp, end = 0.dp, top = 0.dp, bottom = FocusRoom), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item("overview") { StorageOverview(r) }
        items(kinds, key = { it.name }) { k ->
            val bytes = split[k]
            val color = StoragePage.kindColor(k)
            FocusCard(
                Modifier.fillMaxWidth().padding(horizontal = 6.dp).height(38.dp).takesFocus(route, "kind:${k.name}", !StoragePage.listSide && "kind:${k.name}" == target),
                glow = color, shape = RoundedCornerShape(14.dp), lifts = false,
                onFocus = { StoragePage.onKinds(); Selection.current = Selected.Home },
                onClick = { StoragePage.openKind(ctx, k) },
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.width(10.dp))
                    Text(StoragePage.kindLabel(k), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val unknown = r?.privileged == false && k == StorageKind.Apps
                    Text(
                        when {
                            bytes == null || r == null -> "–"
                            unknown -> Tx.s(R.string.system_disk_needs_shizuku_short)
                            else -> size(bytes)
                        },
                        style = MaterialTheme.typography.labelLarge, color = if (unknown) Palette.Muted else Palette.readable(color), maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun StorageOverview(r: StorageReport?) {
    val used = r?.used ?: 0
    val total = r?.total ?: 0
    val fraction = if (total > 0) used.toFloat() / total else 0f
    val color = fullness(fraction, Palette.Mint)
    SystemPanel(Modifier.fillMaxWidth().padding(bottom = 4.dp), color) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(Tx.s(R.string.system_disk_free_now), style = MaterialTheme.typography.labelLarge, color = Palette.readable(color), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.Bottom) {
                Box(Modifier.weight(1f)) {
                    ShrinkToFit(alignment = Alignment.CenterStart) { Text(r?.let { size(it.free) } ?: "–", style = MaterialTheme.typography.headlineMedium, maxLines = 1) }
                }
                Text(
                    if (total > 0) Tx.s(R.string.system_disk_used_of, Tx.s(R.string.common_percent, (fraction * 100).toInt()), size(total)) else "",
                    Modifier.padding(bottom = 4.dp), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1,
                )
            }
            Spacer(Modifier.height(10.dp))
            val parts = r?.split.orEmpty().map { (k, b) -> Part(StoragePage.kindLabel(k), b, StoragePage.kindColor(k)) }
            SegmentBar(parts, total, Modifier.fillMaxWidth().height(14.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    StoragePage.scanning && r?.complete != true -> Tx.s(R.string.system_disk_measuring)
                    StoragePage.scanning -> Tx.s(R.string.system_disk_measuring_update)
                    r == null -> Tx.s(R.string.system_disk_measuring)
                    !r.privileged -> Tx.s(R.string.system_disk_without_shizuku)
                    else -> Tx.s(R.string.system_disk_measured, if (System.currentTimeMillis() - r.at < 60_000) Tx.s(R.string.library_app_just_now) else Dates.relative(r.at))
                },
                style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StorageList() {
    val ctx = LocalContext.current
    val view = StoragePage.view
    val route = StoragePage.routeOf(view)
    val r = StoragePage.report
    val byPath = remember(Libraries.all) { Libraries.games.associateBy { it.file.absolutePath } }
    val entries: List<StorageEntry>? = when (view) {
        StorageView.Places -> places(ctx, r)
        is StorageView.Folder -> {
            // A folder opened before shows its last listing at once (B back out lands where you were), then reads again.
            val listing by produceState(StoragePage.listings[view.rel], view.rel, StoragePage.version, StoragePage.sort) {
                value = withContext(Dispatchers.IO) { StoragePage.list(view.rel, StoragePage.sort) }.also { StoragePage.listings[view.rel] = it }
            }
            // Folders not measured yet, one at a time in the background; their rows fill in as each is done.
            val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            LaunchedEffect(listing, owner) {
                owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
                    for (e in listing.orEmpty().filter { it.isDir && StoragePage.sizeOf(it.rel) == null && !it.rel.equals("Android", true) }) {
                        val n = withContext(Dispatchers.IO) { StorageProbe.sizeOf(StorageProbe.file(e.rel)) { isActive } } ?: break
                        StoragePage.sizes[e.rel] = n
                    }
                }
            }
            val withSizes = listing?.map { e -> if (e.isDir) e.copy(bytes = StoragePage.sizeOf(e.rel)) else e }
            val sorted = remember(withSizes, StoragePage.sort) { withSizes?.let { FileOrder.sort(it, StoragePage.sort) } }
            sorted?.map { fileEntry(it, byPath) }
        }
        StorageView.Largest -> r?.largest?.map { s -> fileEntry(FileEntry(s.rel.substringAfterLast('/'), s.rel, false, s.bytes, s.modified), byPath, path = true) }
        is StorageView.Caches -> {
            val now = System.currentTimeMillis()
            r?.caches?.filter { !view.oldOnly || io.github.zahakj.tandem.CacheDir(it.path, it.bytes, it.modified).old(now) }?.map { cacheEntry(ctx, it) }
        }
    }
    StorageCrumb(view)
    when {
        entries == null -> {
            // Most folders list in a blink: Pip only comes out for a slow one, rather than flashing by.
            var slow by remember(view) { mutableStateOf(false) }
            LaunchedEffect(view) { kotlinx.coroutines.delay(400); slow = true }
            if (slow) PipNote(Tx.s(R.string.system_disk_looking), Tx.s(R.string.system_disk_looking_detail), mood = 1, modifier = Modifier.fillMaxSize())
        }
        entries.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val noShizuku = view is StorageView.Caches && r?.privileged == false
            EmptyNote(
                Tx.s(
                    when {
                        noShizuku -> R.string.system_disk_caches_need_shizuku
                        view is StorageView.Caches -> R.string.system_disk_caches_none
                        view is StorageView.Largest -> R.string.system_disk_largest_none
                        else -> R.string.system_disk_folder_empty
                    },
                ),
                Tx.s(if (noShizuku) R.string.system_mem_shizuku_button else R.string.system_disk_go_back),
                Modifier.takesFocus(route, "empty", StoragePage.listSide),
            ) { if (noShizuku) askShizuku() else StoragePage.pop() }
        }
        else -> {
            val keys = entries.map { "e:${it.key}" }
            val target = rememberFocusTarget(route, keys)
            val state = rememberRouteListState(route)
            KeepInView(state, keys.indexOf(target))
            val biggest = entries.maxOfOrNull { it.bytes ?: 0 }?.coerceAtLeast(1) ?: 1
            // ListScrolling: one bring-into-view scroll follows a held D-pad and glides, as in Settings (LazyDpad.kt).
            ListScrolling(state, RowScrollRoom) { LazyColumn(
                Modifier.fillMaxSize().fadingEdges(state), state = state,
                contentPadding = PaddingValues(horizontal = FocusRoomSide, vertical = FocusRoom), verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (view is StorageView.Caches) item("note") { ShizukuNote(Tx.s(R.string.system_disk_caches_note)) }
                items(entries, key = { it.key }) { e ->
                    StorageRow(e, (e.bytes ?: 0).toFloat() / biggest, Modifier.takesFocus(route, "e:${e.key}", StoragePage.listSide && "e:${e.key}" == target)) {
                        when {
                            e.open != null -> e.open.invoke()
                            e.locked -> { Sounds.error(); Toasts.show(StoragePage.refusal(DeleteVerdict.Why.AndroidFolder)) }
                            else -> Toasts.show(Tx.s(R.string.system_disk_file_said, e.title, e.bytes?.let { size(it) } ?: "–"))
                        }
                    }
                }
            } }
        }
    }
}

@Composable
private fun StorageCrumb(view: StorageView) {
    val crumb = when (view) {
        StorageView.Places -> Tx.s(R.string.system_disk_places)
        is StorageView.Folder -> (listOf(Tx.s(R.string.system_disk_internal)) + view.rel.split('/').filter { it.isNotEmpty() }).joinToString("  ›  ")
        StorageView.Largest -> Tx.s(R.string.system_disk_largest)
        is StorageView.Caches -> Tx.s(if (view.oldOnly) R.string.system_disk_old_caches else R.string.system_disk_caches)
    }
    Row(Modifier.fillMaxWidth().height(30.dp).padding(horizontal = FocusRoomSide), verticalAlignment = Alignment.CenterVertically) {
        if (StoragePage.stack.isNotEmpty()) {
            Box(Modifier.size(16.dp)) { GlyphIcon(Glyph.Back, Palette.Muted) }
            Spacer(Modifier.width(6.dp))
        }
        Text(crumb, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (view is StorageView.Folder) {
            ButtonHint("X", StoragePage.sortLabel(StoragePage.sort), Palette.Sky)
            Spacer(Modifier.width(12.dp))
        }
        ButtonHint("Y", Tx.s(R.string.system_disk_options), Palette.Peach)
    }
}

private fun places(ctx: Context, r: StorageReport?): List<StorageEntry> {
    val roms = StorageProbe.rel(Library.romsDir) ?: "ROMs"
    val now = System.currentTimeMillis()
    val caches = r?.caches.orEmpty()
    val old = caches.filter { io.github.zahakj.tandem.CacheDir(it.path, it.bytes, it.modified).old(now) }
    val extra = StorageProbe.libraryRoots().filter { !it.equals(roms, true) }
    return buildList {
        add(StorageEntry("place:storage", Tx.s(R.string.system_disk_internal), Tx.s(R.string.system_disk_place_storage), r?.used, Palette.Mint, Glyph.Drive, rel = "", isDir = true, open = { StoragePage.browse("") }))
        add(StorageEntry("place:roms", roms.substringAfterLast('/'), Tx.s(R.string.system_disk_place_roms), StoragePage.sizeOf(roms), Palette.Mint, Glyph.Cartridge, rel = roms, isDir = true, open = { StoragePage.browse(roms) }))
        for (e in extra) add(StorageEntry("place:root:$e", e.substringAfterLast('/'), Tx.s(R.string.system_disk_place_root, e), StoragePage.sizeOf(e), Palette.Mint, Glyph.Folder, rel = e, isDir = true, open = { StoragePage.browse(e) }))
        add(StorageEntry(
            "place:largest", Tx.s(R.string.system_disk_largest),
            r?.largest?.firstOrNull()?.let { Tx.s(R.string.system_disk_place_largest, size(it.bytes)) } ?: Tx.s(R.string.system_disk_place_largest_none),
            r?.largest?.sumOf { it.bytes }, Palette.Peach, Glyph.Chart, open = { StoragePage.push(StorageView.Largest) },
        ))
        add(StorageEntry(
            "place:caches", Tx.s(R.string.system_disk_caches),
            if (r?.privileged == false) Tx.s(R.string.system_disk_needs_shizuku) else Tx.p(R.plurals.system_disk_place_caches, caches.size, caches.size),
            caches.sumOf { it.bytes }.takeIf { r != null }, Palette.Lavender, Glyph.Broom, open = { StoragePage.push(StorageView.Caches(false)) },
        ))
        add(StorageEntry(
            "place:old", Tx.s(R.string.system_disk_old_caches),
            if (r?.privileged == false) Tx.s(R.string.system_disk_needs_shizuku) else Tx.p(R.plurals.system_disk_place_old, old.size, old.size, io.github.zahakj.tandem.StorageText.OLD_DAYS),
            old.sumOf { it.bytes }.takeIf { r != null }, Palette.Butter, Glyph.History, open = { StoragePage.push(StorageView.Caches(true)) },
        ))
        add(StorageEntry(
            "place:media", Tx.s(R.string.system_disk_kind_media), Tx.s(R.string.system_disk_place_media),
            StoragePage.sizeOf("$roms/downloaded_media"), Palette.Peach, Glyph.Image, rel = "$roms/downloaded_media", isDir = true,
            open = { StoragePage.browse("$roms/downloaded_media") },
        ))
        add(StorageEntry(
            StoragePage.TANDEM_CACHE, Tx.s(R.string.system_disk_tandem_cache), Tx.s(R.string.system_disk_place_tandem), null, Palette.Butter, Glyph.Refresh,
            open = { StoragePage.clearTandemCache(ctx) },
        ))
    }
}

private fun fileEntry(e: FileEntry, byPath: Map<String, Game>, path: Boolean = false): StorageEntry {
    val f = StorageProbe.file(e.rel)
    val game = if (e.isDir) null else byPath[f.absolutePath]?.takeIf { Privacy.canShow(it) }
    val android = e.rel.equals("Android", true)
    val kind = StoragePage.storageRules?.ruleAt(e.rel)
    val color = when {
        game != null -> SystemColors.of(game.platform.id)
        kind != null -> StoragePage.kindColor(kind)
        e.isDir -> Palette.Lavender
        else -> Palette.Sky
    }
    val detail = listOfNotNull(
        if (path) e.rel.substringBeforeLast('/', "").ifEmpty { null } else null,
        when {
            game != null -> Tx.s(R.string.system_disk_game_of, game.platform.name)
            android -> Tx.s(R.string.system_disk_android_folder)
            kind != null && e.isDir -> StoragePage.kindLabel(kind)
            e.isDir && e.bytes == null -> Tx.s(R.string.system_disk_measuring_folder)
            !e.isDir -> e.name.substringAfterLast('.', "").uppercase().ifEmpty { null }
            else -> null
        },
        e.modified.takeIf { it > 0 && !android }?.let { Dates.relative(it) },
    ).joinParts()
    return StorageEntry(
        "${if (e.isDir) "dir" else "file"}:${e.rel}", game?.title ?: e.name, detail, e.bytes, color,
        when {
            game != null -> Glyph.Gamepad
            android -> Glyph.Lock
            e.isDir -> Glyph.Folder
            else -> Glyph.Text
        },
        rel = e.rel, isDir = e.isDir, modified = e.modified, game = game, locked = android,
        open = when {
            android -> ({ StoragePage.stack.clear(); StoragePage.push(StorageView.Caches(false)) })
            e.isDir -> ({ StoragePage.push(StorageView.Folder(e.rel)) })
            else -> null
        },
    )
}

private fun cacheEntry(ctx: Context, c: CacheFolder): StorageEntry {
    val rel = StorageProbe.rel(File(c.path))
    val name = c.path.substringAfterLast('/')
    return StorageEntry(
        "cache:${c.path}", Tx.s(R.string.system_disk_cache_title, RunningGames.appLabel(ctx, c.pkg), name),
        listOfNotNull(c.path.substringAfter("/Android/data/${c.pkg}/", "").substringBeforeLast('/', "").ifEmpty { null }, c.modified.takeIf { it > 0 }?.let { Tx.s(R.string.system_disk_cache_changed, Dates.relative(it)) }).joinParts(),
        c.bytes, Palette.Lavender, Glyph.Broom, rel = rel, isDir = true, modified = c.modified, cache = c,
    )
}

@Composable
private fun StorageRow(e: StorageEntry, share: Float, modifier: Modifier, onClick: () -> Unit) {
    FocusCard(
        modifier.fillMaxWidth().height(54.dp), glow = e.color, shape = RoundedCornerShape(16.dp), entry = true,
        onFocus = { StoragePage.onEntry(e); Selection.current = Selected.Home },
        onLongPress = { StoragePage.focused = e; StoragePage.openMenu(e) },
        onClick = onClick,
    ) {
        Row(Modifier.fillMaxSize().padding(start = rowIconInset, end = 9.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            val g = e.game
            val icon = Modifier.onGloballyPositioned { StoragePage.iconAt(e.key, it) }
            if (g != null) Box(icon.size(40.dp).clip(RoundedCornerShape(10.dp))) { GameArt(g, Modifier.fillMaxSize()) }
            else GlyphChip(e.glyph, e.color, 40.dp, icon)
            Column(Modifier.weight(1f).padding(start = 11.dp, end = 8.dp)) {
                Text(e.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!e.detail.isNullOrBlank()) Text(e.detail, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(Modifier.width(78.dp), horizontalAlignment = Alignment.End) {
                Text(e.bytes?.let { size(it) } ?: "…", style = MaterialTheme.typography.titleSmall, color = if (e.bytes == null) Palette.Muted else Palette.Text, maxLines = 1)
                if (e.bytes != null) {
                    Spacer(Modifier.height(4.dp))
                    Canvas(Modifier.fillMaxWidth().height(5.dp).mirroredInRtl()) {
                        val rr = CornerRadius(size.height / 2)
                        drawRoundRect(Palette.NightDeep.copy(alpha = 0.7f), cornerRadius = rr)
                        drawRoundRect(e.color, size = Size((size.width * share).coerceAtLeast(size.height), size.height), cornerRadius = rr)
                    }
                }
            }
        }
    }
}

/**
 * Y on any row: open it, show it in its folder or in Files, delete it (held A), sort the folder, measure again
 * (StorageActions). Composed in the app root (App.kt), above the blurred screen: inside SystemScreen it blurred too.
 */
@Composable
internal fun StorageMenu() {
    val ctx = LocalContext.current
    val open = StoragePage.menu != null && SystemUi.tab == SystemUi.STORAGE && Nav.route == Route.Tool(SystemUi.ID)
    val shown = rememberLatest(StoragePage.menu)
    PanelGuard(open)
    ActionMenuHost(open, onClose = { StoragePage.menu = null; Nav.focusTick++ }) spec@{
        val e = shown ?: return@spec null
        val close = { StoragePage.menu = null }
        val rules = StoragePage.rules
        val verdict = when {
            e.cache != null -> DeleteVerdict.Warn(DeleteVerdict.Why.AppCache)
            e.rel != null -> rules?.check(e.rel, e.isDir)
            else -> null
        }
        val acts = StorageActions.of(e.open != null, e.rel, e.isDir, e.cache != null, StoragePage.view is StorageView.Folder, StoragePage.romsRel())
        val actions = acts.map { act ->
            when (act) {
                StorageActions.Act.Open -> MenuAction(
                    "open", Tx.s(if (e.key == StoragePage.TANDEM_CACHE) R.string.system_disk_tandem_clear else R.string.system_disk_open),
                    if (e.key == StoragePage.TANDEM_CACHE) Glyph.Broom else Glyph.FolderOpen, Palette.Mint,
                ) { close(); e.open?.invoke() }
                StorageActions.Act.ShowInFolder -> MenuAction("folder", Tx.s(R.string.system_disk_show_folder), Glyph.Folder, Palette.Sky) {
                    close(); e.rel?.let { StoragePage.showInFolder(it) }
                }
                StorageActions.Act.ShowInFiles -> MenuAction("files", Tx.s(R.string.system_disk_show_files), Glyph.Search, Palette.Sky) {
                    close(); e.rel?.let { StoragePage.showInFiles(it) }
                }
                StorageActions.Act.Delete -> {
                    val refused = verdict as? DeleteVerdict.Refuse
                    MenuAction(
                        "delete", Tx.s(if (e.game != null && !e.isDir) R.string.system_disk_delete_game else R.string.system_disk_delete_dots), Glyph.Trash, Palette.Peach,
                        value = if (refused != null) Tx.s(R.string.system_disk_protected) else e.bytes?.let { size(it) },
                        help = refused?.let { StoragePage.refusal(it.why) },
                    ) {
                        close()
                        if (refused != null) { Sounds.error(); Toasts.show(StoragePage.refusal(refused.why)) } else StoragePage.askDelete(ctx, e)
                    }
                }
                StorageActions.Act.Sort -> MenuAction(
                    "sort", Tx.s(R.string.system_disk_sort_by), Glyph.Sort, Palette.Sky, value = StoragePage.sortLabel(StoragePage.sort),
                    step = { by -> StoragePage.sort = FileSort.entries[(StoragePage.sort.ordinal + by + FileSort.entries.size) % FileSort.entries.size] },
                    choices = FileSort.entries.map { s -> MenuChoice(StoragePage.sortLabel(s), s == StoragePage.sort) { StoragePage.sort = s } },
                ) { StoragePage.sort = FileOrder.next(StoragePage.sort) }
                StorageActions.Act.Rescan -> MenuAction("rescan", Tx.s(R.string.system_disk_measure_again), Glyph.Refresh, Palette.Lavender) { close(); StoragePage.rescan++ }
            }
        }
        MenuSpec("systemmenu:${e.key}", e.title, e.bytes?.let { size(it) } ?: e.detail, e.color, actions) {
            val g = e.game
            if (g != null) GameArt(g, Modifier.fillMaxSize())
            // Opaque, so the screen behind doesn't show through the lifted icon; the glyph scales with it.
            else Box(Modifier.fillMaxSize().background(Palette.Card).background(e.color.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                GlyphIcon(e.glyph, e.color, Modifier.fillMaxSize(0.6f))
            }
        }
    }
}

// --- The bottom screen ---------------------------------------------------------------------------------------------

@Composable
internal fun StorageBottom() {
    val r = StoragePage.report
    val e = rememberSettled(StoragePage.focused) { it.key }
    Column(Modifier.fillMaxSize()) {
        if (r == null) {
            PipNote(Tx.s(R.string.system_disk_looking), Tx.s(R.string.system_disk_looking_detail), mood = 1, modifier = Modifier.fillMaxWidth().weight(1f))
            return@Column
        }
        val split = r.split
        val parts = split.filter { it.value > 0 }.map { (k, b) -> Part(StoragePage.kindLabel(k), b, StoragePage.kindColor(k)) } +
            Part(Tx.s(R.string.system_disk_free_part), r.free, Palette.NightDeep.copy(alpha = 0f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Donut(parts, Modifier.size(if (e == null) 190.dp else 150.dp), stroke = 20.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(size(r.free), style = MaterialTheme.typography.titleLarge, maxLines = 1)
                    Text(Tx.s(R.string.system_disk_free_short), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                for (p in parts.dropLast(1).sortedByDescending { it.bytes }.take(if (e == null) 7 else 5)) LegendLine(p, r.total)
            }
        }
        Spacer(Modifier.height(14.dp))
        if (e == null) {
            Text(Tx.s(R.string.system_disk_biggest_systems), style = MaterialTheme.typography.titleSmall, color = Palette.Muted, maxLines = 1)
            Spacer(Modifier.height(6.dp))
            val systems = r.systems.take(6)
            val top = systems.maxOfOrNull { it.bytes }?.coerceAtLeast(1) ?: 1
            for (s in systems) SystemLine(s, top)
            if (systems.isEmpty()) Text(Tx.s(R.string.system_disk_no_systems), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 2)
        } else EntryCard(e, r)
    }
}

@Composable
private fun SystemLine(s: SizedPath, top: Long) {
    val color = StoragePage.storageRules?.ruleAt(s.rel)?.let { StoragePage.kindColor(it) } ?: Palette.Mint
    Row(Modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(s.rel.substringAfterLast('/'), Modifier.width(110.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Canvas(Modifier.weight(1f).height(8.dp).mirroredInRtl()) {
            val rr = CornerRadius(size.height / 2)
            drawRoundRect(Palette.NightDeep.copy(alpha = 0.7f), cornerRadius = rr)
            drawRoundRect(color, size = Size((size.width * s.bytes / top).coerceAtLeast(size.height), size.height), cornerRadius = rr)
        }
        Spacer(Modifier.width(10.dp))
        Text(size(s.bytes), Modifier.width(70.dp), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1)
    }
}

@Composable
private fun EntryCard(e: StorageEntry, r: StorageReport) {
    val verdict = when {
        e.cache != null -> DeleteVerdict.Warn(DeleteVerdict.Why.AppCache)
        e.rel != null -> StoragePage.rules?.check(e.rel, e.isDir)
        else -> null
    }
    SystemPanel(Modifier.fillMaxWidth(), e.color) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val g = e.game
                if (g != null) Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))) { GameArt(g, Modifier.fillMaxSize()) }
                else GlyphChip(e.glyph, e.color, 56.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val where = e.cache?.path?.substringAfter("/Android/") ?.let { "Android/$it" } ?: e.rel?.ifEmpty { Tx.s(R.string.system_disk_internal) }
                    if (where != null) Text(where, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Fact(Tx.s(R.string.system_disk_size), e.bytes?.let { size(it) } ?: Tx.s(R.string.system_disk_measuring_short), e.color, Modifier.weight(1f))
                val share = if (r.used > 0 && e.bytes != null) Tx.s(R.string.common_percent, (e.bytes * 100 / r.used).toInt()) else "–"
                Fact(Tx.s(R.string.system_disk_of_used), share, Palette.Lavender, Modifier.weight(1f))
                if (e.modified > 0) Fact(Tx.s(R.string.system_disk_changed), Dates.relative(e.modified), Palette.Sky, Modifier.weight(1.4f))
            }
            Spacer(Modifier.height(12.dp))
            val line = when (verdict) {
                null -> e.detail
                is DeleteVerdict.Refuse -> StoragePage.refusal(verdict.why)
                DeleteVerdict.Warn(DeleteVerdict.Why.AppCache) -> Tx.s(R.string.system_disk_warn_cache)
                else -> if (e.game != null) Tx.s(R.string.system_disk_game_line) else e.bytes?.let { Tx.s(R.string.system_disk_frees, size(it)) }
            }
            if (line != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(18.dp)) { GlyphIcon(if (verdict is DeleteVerdict.Refuse) Glyph.Lock else if (verdict != null) Glyph.Trash else Glyph.Info, if (verdict is DeleteVerdict.Refuse) Palette.Butter else Palette.Muted) }
                Spacer(Modifier.width(8.dp))
                Text(line, style = MaterialTheme.typography.labelLarge, color = Palette.Text, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
