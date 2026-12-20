package io.github.zahakj.tandem

import android.os.Environment
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.zahakj.tandem.data.CoverSource
import io.github.zahakj.tandem.data.GameMeta
import io.github.zahakj.tandem.data.Media
import io.github.zahakj.tandem.data.MediaKind
import io.github.zahakj.tandem.data.Packaging
import io.github.zahakj.tandem.data.ScanCache
import io.github.zahakj.tandem.data.SortOrder
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.data.SystemPrefs
import java.io.File

/**
 * One game file. [group] is the subfolder it sits in (for example a genre), or null at the top level. [root] is the
 * game folder tree it was found in when that isn't the ROMs folder (LibraryRoots): its art is looked for there first.
 */
@androidx.compose.runtime.Immutable
data class Game(
    val platform: Platform,
    val file: File,
    val fileTitle: String,
    val group: String?,
    val root: File? = null,
    /** A game on several discs (Discs.kt): every disc in order, [file] being its playlist or disc 1. Empty for most games. */
    val discs: List<File> = emptyList(),
    /** A Switch game kept as a folder of unpacked files (base/exefs/main, GameFinder): only Peanuts Native plays it. */
    val unpacked: Boolean = false,
    /** A game kept as a Peanuts Native package (.nup, GameFinder): its title ID, from the folder Peanuts builds it in. */
    val titleId: String? = null,
) {
    /** The name its art goes by: the file's without its extension, an unpacked game's whole folder name. */
    val stem: String get() = if (unpacked) file.name else file.nameWithoutExtension

    /** A game Peanuts Native keeps as its own package (.nup), with no dump beside it: only Peanuts plays it. */
    val nup: Boolean get() = NupFiles.isNup(file.name)

    /** Stable id for Tandem's data: survives moving the file between subfolders. */
    val key: String = "${platform.id}/${file.name}"

    val meta: GameMeta get() = Store.get(key)
    val title: String get() = meta.title ?: fileTitle
}

/**
 * Everything found for one system: its games, where their artwork is, and the [folders] found to be the system's in
 * every root (empty when its games were all found loose, among other systems').
 */
class PlatformLibrary(val platform: Platform, val games: List<Game>, val art: ArtIndex, val folders: List<File> = emptyList()) {
    /** Subfolder names, in alphabetical order. */
    val groups: List<String> = games.mapNotNull { it.group }.distinct().sortedBy { it.lowercase() }

    fun gamesIn(group: String?): List<Game> = byGroup[group].orEmpty()

    /**
     * The games of each subfolder (null: the loose ones), in [games]' order, grouped once: opening a system asked for
     * each subfolder's games in turn, filtering every game of the system each time.
     */
    private val byGroup: Map<String?, List<Game>> by lazy { games.groupBy { it.group } }

    /**
     * The game's cover. For a system whose covers are tall retail cases (Switch and Switch 2,
     * [io.github.zahakj.tandem.data.Packaging.casesFirst]) a scan of the real box front comes before a square icon,
     * whether the icon was found in the art folders or picked as the box in its details (Cocoon's edits are icons);
     * a box picked from any other folder still wins.
     */
    fun box(game: Game): File? {
        val picked = FileChecks.file(game.meta.box)
        // A box the player chose in Edit game (the field locked) is theirs wherever it was saved, the icon folder included.
        val chosen = picked != null && io.github.zahakj.tandem.data.MediaKind.Box.field in game.meta.lockedFields
        if (!chosen && io.github.zahakj.tandem.data.Packaging.casesFirst(platform.id) && io.github.zahakj.tandem.data.Packaging.frontBeats(picked?.path)) {
            art.find(ArtIndex.Kind.Front, game)?.let { return it }
        }
        return picked ?: art.find(ArtIndex.Kind.Box, game) ?: platform.fallbackArt?.invoke(game)
    }
    fun hero(game: Game): File? = FileChecks.file(game.meta.hero) ?: art.find(ArtIndex.Kind.Hero, game)
    /**
     * The game's logo, only if it can float over art: scrapers sometimes save a title card (an opaque picture) as the
     * "logo", which would cover the hero and look doubled. Those are skipped and the title is shown as text instead.
     */
    fun logo(game: Game): File? = (FileChecks.file(game.meta.logo) ?: art.find(ArtIndex.Kind.Logo, game))?.takeIf { FileChecks.isCutout(it) }
    fun screenshot(game: Game): File? = FileChecks.file(game.meta.screenshot)
    /** A scan of the game's real box front, and of its spine, when there is one (only the Shelf view uses them). */
    fun boxFront(game: Game): File? = art.find(ArtIndex.Kind.Front, game)
    fun boxSpine(game: Game): File? = art.find(ArtIndex.Kind.Spine, game)

    /**
     * Every picture that could fill a screen behind the game, with what kind it is: the details' own choices first,
     * then what is in the art folders, then the box art. [io.github.zahakj.tandem.ui.ArtPick] chooses among them.
     */
    fun backdrops(game: Game): List<Backdrop> {
        val m = game.meta
        val out = ArrayList<Backdrop>(6)
        fun add(f: File?, kind: Backdrop.Kind) { if (f != null && out.none { it.file == f }) out += Backdrop(f, kind) }
        add(FileChecks.file(m.hero), Backdrop.Kind.Key)
        add(FileChecks.file(m.titleScreen), Backdrop.Kind.Title)
        add(FileChecks.file(m.screenshot), Backdrop.Kind.Play)
        for (f in art.wides(game)) add(f, Backdrop.Kind.of(f.parentFile?.name.orEmpty()))
        add(box(game), Backdrop.Kind.Box)
        return out
    }

    /**
     * The pictures behind the game on one screen: the one pinned for that screen ([bottom] or the top) in its edit
     * screen when it is still there, alone, so ArtPick can only take it; else every candidate, for ArtPick to choose.
     */
    fun screenBackdrops(game: Game, bottom: Boolean): List<Backdrop> =
        pinned(game, bottom)?.let { listOf(Backdrop(it, Backdrop.Kind.Key)) } ?: backdrops(game)

    /** The picture pinned behind the game on the bottom screen ([bottom]) or the top one, if it is still there. */
    fun pinned(game: Game, bottom: Boolean): File? = FileChecks.file(if (bottom) game.meta.bottomArt else game.meta.topArt)

    /**
     * The game's key art as the layouts that fill the top screen behind it draw it (Console, Carousel, Stage, Continue):
     * the picture chosen for the top screen in Edit game when there is one, else its hero, else a screenshot.
     */
    fun keyArt(game: Game): File? = pinned(game, bottom = false) ?: hero(game) ?: screenshot(game)

    /**
     * Every picture that could be the game's cover, with what it is (data/CoverRule.kt chooses among them for each
     * block): the box picked in its details first, then from each art folder its newest picture (a scan saved by a
     * scrape that the index hasn't seen yet too), then the details' key art, title screen and screenshot, then the
     * system's own fallback (an Android app's icon). Logos, spines and videos are never covers.
     */
    fun coverPictures(game: Game): List<Pair<File, CoverSource>> {
        val m = game.meta
        val out = LinkedHashMap<File, CoverSource>()
        fun add(f: File?, s: CoverSource?) { if (f != null && s != null && f !in out) out[f] = s }
        // A box Cocoon or a scrape filed among the icons is box art like any other; one picked from anywhere else is the player's.
        // A box chosen in Edit game (its field locked) is the player's too, though the picker saves it among the icons.
        FileChecks.file(m.box)?.let { f -> add(f, if (Packaging.frontBeats(f.path) && MediaKind.Box.field !in m.lockedFields) CoverSource.Box else CoverSource.Picked) }
        art.every(game).groupBy { it.parentFile?.path }.values.forEach { inFolder ->
            val newest = inFolder.maxByOrNull { it.lastModified() } ?: return@forEach
            add(newest, CoverSource.ofFolder(newest.parentFile?.name.orEmpty()))
        }
        listOf("jpg", "png").map { File(Media.dirFor(game, MediaKind.Front), "${game.stem}.$it") }
            .firstOrNull { it.isFile }?.let { add(it, CoverSource.Scan) }
        for (p in listOf(m.hero, m.titleScreen, m.screenshot)) add(FileChecks.file(p), CoverSource.Key)
        add(platform.fallbackArt?.invoke(game), CoverSource.Box)
        return out.toList()
    }

    /** Every picture Tandem has for the game, for the art picker: its details' own, then everything in the art folders. */
    fun everyPicture(game: Game): List<File> {
        val m = game.meta
        val out = LinkedHashSet<File>()
        listOf(m.hero, m.titleScreen, m.screenshot, m.box, m.logo, m.topArt, m.bottomArt).forEach { p -> FileChecks.file(p)?.let(out::add) }
        out += art.every(game)
        platform.fallbackArt?.invoke(game)?.let(out::add)
        return out.toList()
    }
}

/** A picture that can fill the screen behind a game, and what kind of picture it is (key art beats a screenshot). */
data class Backdrop(val file: File, val kind: Kind) {
    enum class Kind(val weight: Float) {
        Key(1f), Title(0.62f), Play(0.56f), Box(0.4f);

        companion object {
            fun of(dir: String): Kind = when (dir.lowercase()) {
                "hero", "fanart" -> Key
                "screenshot_title", "titlescreens" -> Title
                else -> Play
            }
        }
    }
}

/**
 * Whether an art file a game's details point at exists. Screens ask for every card on every recomposition, so the
 * answer is kept for a few seconds instead of touching storage each time.
 */
object FileChecks {
    private const val FRESH_MS = 15_000L
    private val known = java.util.concurrent.ConcurrentHashMap<String, Pair<Boolean, Long>>()

    fun file(path: String?): File? {
        if (path == null) return null
        val now = android.os.SystemClock.uptimeMillis()
        val hit = known[path]
        val exists = if (hit != null && now - hit.second < FRESH_MS) hit.first else File(path).isFile.also { known[path] = it to now }
        return if (exists) File(path) else null
    }

    /** A logo's answer from [isCutout], for the file as it was at [modified]. */
    private class Cut(val modified: Long, val cutout: Boolean)

    private val cutout = java.util.concurrent.ConcurrentHashMap<String, Cut>()
    /** When each answer's file date was last checked, so it is checked at most every [FRESH_MS]. */
    private val cutoutChecked = java.util.concurrent.ConcurrentHashMap<String, Long>()
    @Volatile private var cutoutFile: File? = null
    private val cutoutSaving = java.util.concurrent.atomic.AtomicBoolean(false)

    /**
     * True when the picture has transparent areas, the way a real logo does. Decided from a tiny decode (a few
     * kilobytes, once per file), checking the corners, which are see-through on cut-out logos. The answers are kept
     * on disk ([load]): a logo is decoded once, not on the main thread of every cold start's first frame.
     */
    fun isCutout(f: File): Boolean {
        val path = f.path
        val now = android.os.SystemClock.uptimeMillis()
        val known = cutout[path]
        if (known != null) {
            val checked = cutoutChecked[path]
            if (checked != null && now - checked < FRESH_MS) return known.cutout
            cutoutChecked[path] = now
            if (f.lastModified() == known.modified) return known.cutout
        }
        val modified = f.lastModified()
        val answer = decideCutout(f)
        cutout[path] = Cut(modified, answer)
        cutoutChecked[path] = now
        saveCutouts()
        return answer
    }

    /** Reads the answers [isCutout] kept. Call off the main thread, early (LibraryScan.prefetch does). */
    fun load(ctx: android.content.Context) {
        if (cutoutFile != null) return
        val f = File(ctx.applicationContext.filesDir, "cutouts.txt")
        runCatching {
            if (f.isFile) f.forEachLine { line ->
                val a = line.indexOf('\t')
                val b = line.indexOf('\t', a + 1)
                if (a > 0 && b > a) cutout.putIfAbsent(line.substring(b + 1), Cut(line.substring(0, a).toLong(), line[a + 1] == '1'))
            }
        }
        cutoutFile = f
    }

    /** Writes the answers a few seconds after a new one, off the main thread. */
    private fun saveCutouts() {
        val f = cutoutFile ?: return
        if (!cutoutSaving.compareAndSet(false, true)) return
        Thread({
            runCatching {
                Thread.sleep(3_000)
                cutoutSaving.set(false)
                val tmp = File(f.path + ".tmp")
                tmp.bufferedWriter().use { w -> for ((p, c) in cutout) w.append(c.modified.toString()).append('\t').append(if (c.cutout) '1' else '0').append('\t').append(p).append('\n') }
                tmp.renameTo(f)
            }.onFailure { cutoutSaving.set(false) }
        }, "tandem-cutouts").apply { isDaemon = true; priority = Thread.MIN_PRIORITY }.start()
    }

    private fun decideCutout(f: File): Boolean {
        val ext = f.extension.lowercase()
        if (ext == "jpg" || ext == "jpeg") return false
        return runCatching {
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeFile(f.path, bounds)
            val opts = android.graphics.BitmapFactory.Options().apply {
                inSampleSize = maxOf(1, maxOf(bounds.outWidth, bounds.outHeight) / 64)
            }
            val b = android.graphics.BitmapFactory.decodeFile(f.path, opts) ?: return@runCatching true
            val w = b.width - 1; val h = b.height - 1
            val corners = listOf(b.getPixel(0, 0), b.getPixel(w, 0), b.getPixel(0, h), b.getPixel(w, h))
            val transparent = b.hasAlpha() && corners.count { (it ushr 24) < 40 } >= 2
            b.recycle()
            transparent
        }.getOrDefault(true)
    }

    /** After files were deleted, or a rescan. The logo answers stay; each file's date is checked again first. */
    fun clear() { known.clear(); cutoutChecked.clear() }
}

object Library {
    /**
     * Tandem's own folder on internal storage: its data (ROMs/tandem, manuals, notes, screenshots, scraped art) lives
     * here, and it is always read for games too. It needn't exist: games can be anywhere (LibraryRoots), and the
     * folder is made the first time Tandem saves something of its own.
     */
    val romsDir: File = File(Environment.getExternalStorageDirectory(), "ROMs")

    /** Games found so far by the scan running now (the startup splash counts them up). */
    @Volatile var found = 0
        private set

    /** Per root path, the games left out as copies of ones an earlier root holds (see [LibraryRoots.shadowed]). */
    var shadowed by mutableStateOf<Map<String, LibraryRoots.Shadowed>>(emptyMap())
        private set

    /**
     * Finds every game. With [quick], folders are read from the scan cache without touching storage, so the library
     * shows instantly at startup; a normal scan then only re-lists folders that changed.
     */
    fun scan(platforms: List<Platform>, quick: Boolean = false): List<PlatformLibrary> {
        if (!quick) found = 0
        val roots = roots()
        val all = find(platforms, quick, roots) { n -> if (!quick) found += n }
        shadowed = all.shadowed
        val libs = platforms.mapNotNull { platform ->
            val games = all.games[platform.id].orEmpty()
            if (games.isEmpty()) null
            else PlatformLibrary(platform, games, ArtIndex(platform.artIds, quick, roots), all.folders[platform.id].orEmpty())
        }
        // The games' manuals (ROMs/manuals) are matched by name like their art, so they are looked for with the games.
        Manuals.index(libs, quick)
        ScanCache.save()
        // Discs that were games of their own before they were one multi-disc game hand it their records (Discs.kt).
        val moves = Discs.moves(libs.flatMap { it.games }, Store.meta, io.github.zahakj.tandem.data.HomeStore.sessions.mapTo(HashSet()) { it.k })
        if (moves.isNotEmpty()) {
            Store.updateAll(moves.mapNotNull { (key, m) -> m.first?.let { merged -> key to { _: GameMeta -> merged } } }.toMap())
            moves.values.flatMap { it.second }.forEach { Store.remove(it) }
            io.github.zahakj.tandem.data.HomeStore.rekey(moves.flatMap { (key, m) -> m.second.map { it to key } }.toMap())
        }
        // Remember when each game first showed up, for "Recently added".
        val now = System.currentTimeMillis()
        val known = Store.meta
        Store.updateAll(
            libs.flatMap { it.games }.filter { (known[it.key]?.firstSeen ?: 0L) == 0L }
                .associate { g -> g.key to { m: GameMeta -> m.copy(firstSeen = g.file.lastModified().takeIf { it > 0 } ?: now) } },
        )
        return libs
    }

    /**
     * Every tree games are read from: the ROMs folder, then the folders added in Settings (LibraryRoots), in the
     * order they were added. A root that isn't there right now (an SD card taken out, or no ROMs folder at all)
     * lists as empty, so its games are simply missing until it is back.
     */
    fun roots(): List<File> = listOf(romsDir) + SystemPrefs.data.roots.map(::File)

    /** What the game folders hold: each system's games, by system id, and the folders found to be each system's. */
    class Found(val games: Map<String, List<Game>>, val folders: Map<String, List<File>>, val shadowed: Map<String, LibraryRoots.Shadowed> = emptyMap())

    /**
     * The games of [platforms]: from their own source (Android games), or from every root, each walked once and its
     * files handed to the systems they belong to (GameFinder: a folder per system, one system's folder, or a mix).
     * Game keys are "system/file name", so the same name twice (two subfolders, both n3ds/ and 3ds/, or the same
     * file in two roots) would clash; the first one found wins, with roots in order (the ROMs folder first), the
     * folders platforms.json names in its order, then other folders named for the system, then files found loose.
     * [counted] hears how many games each root added, for the splash.
     */
    fun find(platforms: List<Platform>, quick: Boolean = false, roots: List<File> = roots(), counted: (Int) -> Unit = {}): Found {
        val finder = GameFinder(platforms) { ScanCache.list(it, quick) }
        val perRoot = LinkedHashMap<String, MutableList<List<Game>>>()
        val folders = LinkedHashMap<String, MutableList<File>>()
        for (root in roots) {
            val main = root == romsDir
            val found = finder.find(root, tag = if (main) null else root, main = main)
            for ((id, games) in found.games) perRoot.getOrPut(id) { mutableListOf() } += games
            for ((id, dirs) in found.folders) folders.getOrPut(id) { mutableListOf() } += dirs
            if (main) for (p in platforms) {
                // A folder added in Systems is a full path of its own: walked once, with the ROMs folder.
                val own = p.folders.filter { it.startsWith("/") }.map(::File)
                if (own.isEmpty() || p.source != null) continue
                perRoot.getOrPut(p.id) { mutableListOf() } += own.flatMap { finder.walk(it, p, group = null, depth = 0, tag = null) }
                folders.getOrPut(p.id) { mutableListOf() } += own.filter { it.isDirectory }
            }
            counted(found.games.values.sumOf { it.size })
        }
        val games = platforms.associate { p ->
            // The Windows system also has the games installed in DroidDeck and GameNative, which no folder holds.
            // A Peanuts package of a game whose dump another root (or a Systems folder) holds is the dump's twin.
            val merged = LibraryRoots.merge(perRoot[p.id].orEmpty()) { it.key }.let { if (p.id == GameFinder.UNPACKED) GameFinder.withoutPackedTwins(it) else it }
            p.id to AppLibraries.withLibrary(p, p.source?.invoke(p) ?: merged)
        }
        // Copies of a game an earlier root already gave, per root, so Game folders can say why a folder looks empty.
        val shadowed = HashMap<String, LibraryRoots.Shadowed>()
        for (p in platforms) {
            if (p.source != null) continue
            for ((root, s) in LibraryRoots.shadowed(perRoot[p.id].orEmpty(), { it.key }) { it.root?.path ?: romsDir.path }) {
                val was = shadowed[root]
                shadowed[root] = LibraryRoots.Shadowed((was?.count ?: 0) + s.count, (was?.listedFrom ?: emptySet()) + s.listedFrom)
            }
        }
        return Found(games, folders, shadowed)
    }

    /** A folder from platforms.json is under [root] (the ROMs folder, or another root); one added in Systems is a full path. */
    fun folder(name: String, root: File = romsDir): File = if (name.startsWith("/")) File(name) else File(root, name)

    /** "Mario Kart 7 (USA) (En,Fr,Es)" -> "Mario Kart 7". */
    fun cleanTitle(stem: String): String = GameFinder.cleanTitle(stem)

    /** The key [g] sorts by when games go by name: without a leading article unless that's switched off (SortKeys). */
    fun nameKey(g: Game, articles: List<String> = io.github.zahakj.tandem.data.SortKeys.current()): String =
        io.github.zahakj.tandem.data.SortKeys.name(g.title, articles, Store.settings.ignoreArticles)

    /**
     * [games] in [order], names compared by [nameKey]. With [favorites] (the favourites' keys as the list opened,
     * when Favourites first is on) those come first, each part in [order].
     */
    fun sorted(games: List<Game>, order: SortOrder, favorites: Set<String>? = null): List<Game> {
        val articles = io.github.zahakj.tandem.data.SortKeys.current()
        val keyed = games.map { it to nameKey(it, articles) }
        val byName = compareBy<Pair<Game, String>> { it.second }
        val cmp: Comparator<Pair<Game, String>> = when (order) {
            SortOrder.Name -> byName
            SortOrder.Recent -> compareByDescending<Pair<Game, String>> { it.first.meta.lastPlayed }.then(byName)
            SortOrder.MostPlayed -> compareByDescending<Pair<Game, String>> { it.first.meta.playSeconds }.then(byName)
            SortOrder.Year -> compareBy<Pair<Game, String>> { it.first.meta.year ?: Int.MAX_VALUE }.then(byName)
            SortOrder.Rating -> compareByDescending<Pair<Game, String>> { it.first.meta.rating ?: -1f }.then(byName)
            SortOrder.Added -> compareByDescending<Pair<Game, String>> { it.first.meta.firstSeen }.then(byName)
            SortOrder.System -> compareBy<Pair<Game, String>> { it.first.platform.name.lowercase() }.then(byName)
        }
        val first = if (favorites.isNullOrEmpty()) cmp else compareBy<Pair<Game, String>> { it.first.key !in favorites }.then(cmp)
        return keyed.sortedWith(first).map { it.first }
    }

    /** The favourites' keys among [games] now, for [sorted], or null when Favourites first is off. */
    fun favoritesNow(games: List<Game>): Set<String>? =
        if (!Store.settings.favoritesFirst) null else games.filter { it.meta.favorite }.mapTo(HashSet()) { it.key }
}

/**
 * Finds artwork in `<root>/downloaded_media/<system>/<kind>/`, the layout ES-DE and similar frontends use, in every
 * root games come from. A game's art is looked for in its own root first, then in the ROMs folder's (where scrapes
 * save), see [LibraryRoots.artOrder]. A file belongs to a game when its name is the game's file name (without
 * extension), optionally followed by "__" and anything else, which is how some frontends keep several versions of
 * the same picture.
 */
class ArtIndex(
    artIds: List<String>, quick: Boolean = false, roots: List<File> = listOf(Library.romsDir),
    /** The ROMs folder, where scrapes save (the tests' own folder). */
    mainRoot: File = Library.romsDir,
) {
    enum class Kind(val dirs: List<String>) {
        Box(listOf("icon", "covers", "box2dfront", "boxart")),
        Hero(listOf("hero", "fanart", "screenshot_title", "titlescreens", "screenshot_gameplay", "screenshots")),
        Logo(listOf("logo", "marquees", "wheel")),
        /** Scans of the real retail box's front and spine, for the Shelf view (MediaKind.Front and .Spine). */
        Front(listOf("box2dfront")),
        Spine(listOf("box2dside")),
    }

    /** What one root's media folders hold: a picture per game and kind, and every wide picture per game. */
    private class Found(val byKind: Map<Kind, Map<String, File>>, val wides: Map<String, List<File>>, val every: Map<String, List<File>>)

    private val main = mainRoot.path
    private val perRoot: Map<String, Found> = roots.associate { it.path to read(it, artIds, quick) }

    private fun read(root: File, artIds: List<String>, quick: Boolean): Found {
        // Every wide picture of a game, one per folder (the newest edit), in [Kind.Hero]'s order of preference.
        val wides = HashMap<String, MutableList<File>>()
        // Every picture of a game in any art folder, for the art picker (several versions of one kind included).
        val every = HashMap<String, MutableList<File>>()
        val byKind = Kind.entries.associateWith { kind ->
            val byGame = HashMap<String, File>()
            for (id in artIds) for (dir in kind.dirs) {
                val folder = File(root, "downloaded_media/$id/$dir")
                for (name in ScanCache.list(folder, quick).files) {
                    val f = File(folder, name)
                    val key = key(f.name)
                    val known = byGame[key]
                    every.getOrPut(key) { mutableListOf() }.let { if (f !in it) it += f }
                    // Earlier dirs in the list are preferred; within one dir the newest edit wins.
                    if (known == null || (known.parentFile == f.parentFile && f.lastModified() > known.lastModified())) {
                        byGame[key] = f
                    }
                    if (kind == Kind.Hero) {
                        val list = wides.getOrPut(key) { mutableListOf() }
                        val same = list.indexOfFirst { it.parentFile == f.parentFile }
                        if (same < 0) list += f else if (f.lastModified() > list[same].lastModified()) list[same] = f
                    }
                }
            }
            byGame
        }
        return Found(byKind, wides, every)
    }

    /** Every picture of [game] in the art folders of every root it draws art from (its own root's first). */
    fun every(game: Game): List<File> {
        val order = LibraryRoots.artOrder(game.root?.path, main)
        val out = LinkedHashSet<File>()
        for (key in artKeys(game)) for (root in order) perRoot[root]?.every?.get(key)?.let(out::addAll)
        return out.toList()
    }

    fun find(kind: Kind, game: Game): File? {
        val order = LibraryRoots.artOrder(game.root?.path, main)
        for (key in artKeys(game)) for (root in order) perRoot[root]?.byKind?.get(kind)?.get(key)?.let { return it }
        return null
    }

    /** The names a game's art is under: its file's, then a multi-disc game's first disc's (art scraped before the discs were one game). */
    private fun artKeys(game: Game): List<String> {
        val own = game.stem.lowercase()
        val disc = game.discs.firstOrNull()?.nameWithoutExtension?.lowercase()
        val keys = if (disc == null || disc == own) listOf(own) else listOf(own, disc)
        // A Peanuts package or an unpacked dump is named as Peanuts or the dump tool spelled it, its art may be named
        // by the game's title ("The Legend of Zelda Ocarina of Time" for "…: Ocarina of Time").
        if (!game.nup && !game.unpacked) return keys
        val titled = titleKey(game.title)
        return if (titled.isEmpty() || titled in keys) keys else keys + titled
    }

    companion object {
        /** A title as art files are named after it: "Fire Emblem: Three Houses" is "fire emblem three houses". */
        fun titleKey(title: String): String = title.replace(Regex("""[:/\\?*"<>|]"""), " ").replace(Regex("""\s+"""), " ").trim().lowercase()
    }

    /**
     * The game's wide pictures (key art, title screens, screenshots), best kind first: its own root's, then those of
     * kinds its root has none of from the ROMs folder.
     */
    fun wides(game: Game): List<File> {
        val keys = artKeys(game)
        val key = keys.firstOrNull { k -> perRoot.values.any { it.wides.containsKey(k) } } ?: keys.first()
        val order = LibraryRoots.artOrder(game.root?.path, main)
        if (order.size == 1) return perRoot[order[0]]?.wides?.get(key).orEmpty()
        val out = ArrayList<File>()
        for (root in order) for (f in perRoot[root]?.wides?.get(key).orEmpty()) {
            if (out.none { it.parentFile?.name.equals(f.parentFile?.name, ignoreCase = true) }) out += f
        }
        return out
    }

    private fun key(name: String): String {
        val cut = name.indexOf("__")
        return (if (cut > 0) name.substring(0, cut) else name.substringBeforeLast('.')).lowercase()
    }
}
