package io.github.zahakj.tandem.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.Library
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.PackParts
import io.github.zahakj.tandem.data.Store
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Which format a pack's theme.json is written in. */
enum class PackFormat(@StringRes private val res: Int) {
    Tandem(R.string.look_pack_format_tandem), Cocoon(R.string.look_pack_format_cocoon);

    val label: String get() = Tx.s(res)
}

/**
 * An installed theme pack: its theme, the art it brings and where it came from.
 *
 * [removable] is true for packs in `ROMs/tandem/themes` (Tandem copied or imported them); packs Cocoon installed in
 * `ROMs/themes` belong to Cocoon and are never deleted by Tandem.
 */
data class ThemePack(
    val id: String,
    val dir: File,
    val format: PackFormat,
    val name: String,
    val author: String,
    val description: String,
    val version: String,
    val spec: ThemeSpec,
    val art: PackArt,
    val preview: File?,
    /** Asset packs this theme uses, as (name, author): "Example - Smart Folders" by "Someone". See [creditLines]. */
    val credits: List<Pair<String, String?>>,
    val removable: Boolean,
    /**
     * The pack's music, in order: audio files named by theme.json's "music", in its music/ folder, or in the Cocoon
     * music asset packs its asset_refs name.
     */
    val music: List<File> = emptyList(),
    /** The folder of the pack's UI sounds (its own sounds/, or a Cocoon sound asset pack it names), if any. */
    val sounds: File? = null,
) {
    val hasWallpaper: Boolean get() = spec.wallpaperTop != null || spec.wallpaperBottom != null

    /** "62 system icons · 60 heroes · wallpaper", for the pack list. */
    val contents: String
        get() = buildList {
            add(Tx.s(R.string.look_pack_has_colours))
            if (art.iconCount > 0) add(Tx.p(R.plurals.look_pack_has_icons, art.iconCount))
            if (art.heroCount > 0) add(Tx.p(R.plurals.look_pack_has_heroes, art.heroCount))
            if (art.collectionCount > 0) add(Tx.p(R.plurals.look_pack_has_collection_icons, art.collectionCount))
            if (art.overlayCount > 0) add(Tx.p(R.plurals.look_pack_has_frames, art.overlayCount))
            if (spec.wallpaperTop != null && spec.wallpaperBottom != null) add(Tx.s(R.string.look_pack_has_two_wallpapers))
            else if (hasWallpaper) add(Tx.s(R.string.look_pack_has_wallpaper))
            if (music.isNotEmpty()) add(Tx.p(R.plurals.look_pack_has_songs, music.size))
        }.joinParts()

    /** The asset packs it uses, each as "Name by Author" (or just its name), for its Art: line. */
    fun creditLines(): List<String> = credits.map { (name, author) -> if (author != null) Tx.s(R.string.look_pack_credit, name, author) else name }
}

/**
 * Art for systems and collections from a pack. Reads the Cocoon smart folder layout (`by_platform/<id>/icon.png`,
 * `favorites/icon.png`...) and Tandem's own (`systems/<id>/icon.png`, `collections/<kind>/icon.png`). Lookups are
 * cached, so asking for the same icon every frame costs a map read.
 */
class PackArt(
    /** Folders holding one folder per system. */
    private val systemRoots: List<File>,
    /** Folders holding favorites/, most_played/, newly_added/, recent/. */
    private val collectionRoots: List<File>,
    /** Folders holding one folder of cover frames (mask.png, overlay.png) per system. */
    private val overlayRoots: List<File>,
) {
    private fun index(roots: List<File>): Map<String, File> {
        val out = LinkedHashMap<String, File>()
        for (root in roots) for (d in root.listFiles().orEmpty()) {
            if (d.isDirectory) out.putIfAbsent(norm(d.name), d)
        }
        return out
    }

    private val systems: Map<String, File> by lazy { index(systemRoots) }
    private val collections: Map<String, File> by lazy { index(collectionRoots) }
    private val overlays: Map<String, File> by lazy { index(overlayRoots) }
    private val found = ConcurrentHashMap<String, Any>()
    private object None

    val isEmpty: Boolean get() = systemRoots.isEmpty() && collectionRoots.isEmpty() && overlayRoots.isEmpty()
    val iconCount: Int by lazy { systems.values.count { image(it, "icon") != null } }
    val heroCount: Int by lazy { systems.values.count { image(it, "hero") != null } }
    val collectionCount: Int by lazy { COLLECTIONS.count { collections[norm(it)]?.let { d -> image(d, "icon") } != null } }
    val overlayCount: Int by lazy { overlays.size }

    private fun cached(key: String, find: () -> File?): File? {
        val hit = found[key]
        if (hit != null) return hit as? File
        val f = find()
        found[key] = f ?: None
        return f
    }

    /** `icon`, `hero`, `logo`, `mask` or `overlay` for the first of [ids] the pack has. */
    fun system(ids: List<String>, kind: String): File? = cached("s:${ids.firstOrNull()}:$kind") {
        ids.asSequence().mapNotNull { systems[norm(it)] }.firstNotNullOfOrNull { image(it, kind) }
    }

    fun collection(kind: String, file: String = "icon"): File? = cached("c:$kind:$file") {
        collections[norm(kind)]?.let { image(it, file) }
    }

    /** A cover frame for a system's games: the mask the cover is cut to and the frame drawn over it. */
    fun overlay(ids: List<String>, kind: String): File? = cached("o:${ids.firstOrNull()}:$kind") {
        val dir = ids.asSequence().mapNotNull { overlays[norm(it)] }.firstOrNull() ?: return@cached null
        image(dir, kind) ?: if (kind == "overlay") {
            // Some packs name the frame after the system; take the one picture that isn't the mask.
            dir.listFiles().orEmpty().filter { it.isImage() && !it.nameWithoutExtension.contains("mask", true) }
                .singleOrNull()
        } else null
    }

    /** Every system icon in the pack, as (folder name, picture). Reads folders: call it off the main thread. */
    fun icons(): List<Pair<String, File>> = systems.values.mapNotNull { d -> image(d, "icon")?.let { d.name to it } }

    /** Every system folder, as (normalised name, folder), for Share my look. Reads folders: off the main thread. */
    fun systemFolders(): List<Pair<String, File>> = systems.entries.map { it.key to it.value }

    /** The picture of [kind] ("icon", "hero", "logo") in one of the pack's folders. */
    fun picture(dir: File, kind: String): File? = image(dir, kind)

    private fun image(dir: File, kind: String): File? =
        IMAGE_EXT.asSequence().map { File(dir, "$kind.$it") }.firstOrNull { it.isFile }

    companion object {
        val EMPTY = PackArt(emptyList(), emptyList(), emptyList())
        val COLLECTIONS = listOf("favorites", "most_played", "newly_added", "recent")
        private val IMAGE_EXT = listOf("png", "webp", "jpg", "jpeg")
        fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
        private fun File.isImage() = isFile && extension.lowercase() in IMAGE_EXT
    }
}

/**
 * Theme packs from the ROMs folder:
 * - `ROMs/tandem/themes/<pack>/theme.json`: Tandem's own format, or a Cocoon pack imported into Tandem, and
 * - `ROMs/themes/<pack>/theme.json`: packs Cocoon downloaded, with their art in `ROMs/assets/` (see docs/THEMES.md).
 *
 * Packs add colours, shapes, wallpapers and art; anything missing falls back to a built-in base theme. The art is
 * read through [systemIcon], [systemHero], [systemLogo], [collectionIcon] and [coverFrame], which follow the chosen
 * pack and its [PackParts] switches.
 */
object ThemePacks {
    val tandemDir: File get() = File(Library.romsDir, "tandem/themes")
    val cocoonDir: File get() = File(Library.romsDir, "themes")
    val cocoonAssetsDir: File get() = File(Library.romsDir, "assets")

    val videoExtensions = setOf("mp4", "webm", "mkv", "3gp")
    val imageExtensions = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")
    val audioExtensions = setOf("mp3", "ogg", "oga", "opus", "flac", "m4a", "aac", "wav")

    /** Every installed pack, Tandem's folder first. */
    var packs by mutableStateOf<List<ThemePack>>(emptyList())
        private set

    fun byId(id: String?): ThemePack? = id?.let { i -> packs.firstOrNull { it.id == i } }

    /** The most recently installed of [list] (by folder date), else the first. */
    fun newest(list: List<ThemePack>): ThemePack? = list.maxByOrNull { it.dir.lastModified() }

    /** The installed Cocoon pack to suggest when nothing names one. */
    fun newestCocoonPack(): ThemePack? = newest(packs.filter { it.format == PackFormat.Cocoon })

    /** Reads every pack again. Cheap: art folders are only listed when first used. Call off the main thread when you can. */
    fun reload() {
        startFill = false
        packs = runCatching { load() }.getOrDefault(emptyList())
        assetPacks = runCatching { loadAssetPacks() }.getOrDefault(emptyList())
        artGeneration++
    }

    /**
     * Bumped whenever the packs are read again ([reload], [refresh]), so screens that looked pictures up look again
     * (IconPacks.version). Not when [startFill] adds the packs not in use: the art on screen doesn't change.
     */
    var artGeneration by mutableIntStateOf(0)
        private set

    /** The packs read at start ([reloadForStart]) wait for the rest, read on a background thread. */
    @Volatile private var startFill = false

    /**
     * At start ([Themes.init]): only the packs the look uses now (its theme, Icons from, Custom sounds) are read here,
     * so the first frame has their colours and art. Every pack lives on shared storage, and reading all of them took
     * about a quarter of a second on the Thor's main thread. The rest come with the first [refresh] (the home's
     * IconPacksDriver), or else are read on a background thread [FILL_AFTER_MS] after the start, keeping the packs
     * already read, so nothing on screen changes.
     */
    fun reloadForStart(look: io.github.zahakj.tandem.data.Look) {
        val ids = listOf(look.theme, look.iconPack, look.soundFiles.removePrefix("theme:")).distinct()
        packs = ids.mapNotNull { id ->
            val dir = when {
                id.startsWith("pack:") -> File(tandemDir, id.removePrefix("pack:"))
                id.startsWith("cocoon:") -> File(cocoonDir, id.removePrefix("cocoon:"))
                else -> return@mapNotNull null
            }
            if (!dir.isDirectory) null else runCatching { parse(dir, id, removable = id.startsWith("pack:")) }.getOrNull()
        }
        assetPacks = look.iconPack.takeIf { it.isNotBlank() && ':' !in it && '/' !in it }
            ?.let { File(cocoonAssetsDir, "smart_folders/$it") }?.takeIf { it.isDirectory }
            ?.let { runCatching { assetPack(it) }.getOrNull() }?.let(::listOf).orEmpty()
        startFill = true
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        main.postDelayed({
            if (!startFill) return@postDelayed
            Thread({
                val all = runCatching { load() }.getOrDefault(emptyList())
                val assets = runCatching { loadAssetPacks() }.getOrDefault(emptyList())
                main.post {
                    if (!startFill) return@post
                    startFill = false
                    val have = packs.associateBy { it.id }
                    packs = all.map { have[it.id] ?: it }
                    val haveAssets = assetPacks.associateBy { it.dir.name }
                    assetPacks = assets.map { haveAssets[it.dir.name] ?: it }
                    // The look moved to a pack not read at start (in its first seconds): screens look its art up now.
                    val now = Store.settings.look
                    if (now.theme != look.theme || now.iconPack != look.iconPack) artGeneration++
                }
            }, "tandem-packs").apply { priority = Thread.MIN_PRIORITY + 1 }.start()
        }, FILL_AFTER_MS)
    }

    /** When the packs not in use are read, unless a screen read them all by then ([refresh]). */
    private const val FILL_AFTER_MS = 3_000L

    /** [reload] with the reading done off the main thread. */
    private var refreshedAt = 0L

    /** Skipped when the packs were read in the last half minute, unless [force]d (Look again, an import). */
    suspend fun refresh(force: Boolean = false) {
        val now = android.os.SystemClock.uptimeMillis()
        if (!force && refreshedAt != 0L && now - refreshedAt < 30_000) return
        refreshedAt = now
        val list = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { load() }.getOrDefault(emptyList()).also { packs ->
                // Count and look up the art here, so the pack list and the tiles never list folders on the main thread.
                val ids = Libraries.all.orEmpty().map { it.platform.id }
                for (p in packs) { p.contents; ids.forEach { id -> p.art.system(systemIds(id), "icon") } }
            }
        }
        val assets = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { loadAssetPacks() }.getOrDefault(emptyList()).onEach { it.art.iconCount }
        }
        packs = list
        assetPacks = assets
        startFill = false
        artGeneration++
    }

    fun load(): List<ThemePack> {
        val out = mutableListOf<ThemePack>()
        for (dir in tandemDir.listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name.lowercase() }) {
            runCatching { parse(dir, "pack:${dir.name}", removable = true) }.getOrNull()?.let(out::add)
        }
        for (dir in cocoonDir.listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name.lowercase() }) {
            runCatching { parse(dir, "cocoon:${dir.name}", removable = false) }.getOrNull()?.let(out::add)
        }
        return out
    }

    // ---- Art for the rest of the app ----

    /** A Cocoon smart-folder icon pack in ROMs/assets/smart_folders, usable on its own with any theme. */
    data class AssetPack(val dir: File, val id: String?, val name: String, val author: String, val art: PackArt) {
        /** The key its switches are stored under in Look.packParts. */
        val partsKey: String get() = "assets:${dir.name}"
    }

    /** Smart-folder packs found in ROMs/assets/smart_folders. */
    var assetPacks by mutableStateOf<List<AssetPack>>(emptyList())
        private set

    private fun loadAssetPacks(): List<AssetPack> =
        File(cocoonAssetsDir, "smart_folders").listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name.lowercase() }.mapNotNull(::assetPack)

    private fun assetPack(dir: File): AssetPack? {
        val byPlatform = findDir(dir, "by_platform", 3) ?: return null
        val meta = assetMeta(dir)
        return AssetPack(
            dir, meta?.optString("id")?.ifBlank { null }, meta?.optString("name")?.ifBlank { null } ?: dir.name,
            meta?.optString("author").orEmpty(), PackArt(listOf(byPlatform), listOfNotNull(byPlatform.parentFile), emptyList()),
        )
    }

    /** The switches for pack [id]; everything on unless the user turned it off. */
    fun parts(id: String): PackParts = Store.settings.look.packParts[id] ?: PackParts()

    /**
     * Where system and collection art comes from now, as (switches key, art), following Look.iconPack: "none" draws
     * everything; "auto" uses the theme pack's own art, and with a built-in theme Tandem's own drawn art (a pack's
     * art only when chosen in Icons from: a built-in theme borrowing some pack's game art looked like a mistake);
     * otherwise the chosen theme pack or smart-folder pack.
     */
    val artSource: Pair<String, PackArt>?
        get() {
            val look = Store.settings.look
            fun asset(p: AssetPack) = p.partsKey to p.art
            fun theme(p: ThemePack) = p.id to p.art
            return when (val choice = look.iconPack) {
                ICONS_DRAWN -> null
                "auto", "" -> {
                    val own = byId(look.theme)
                    when {
                        own == null -> null
                        own.art.isEmpty -> null
                        else -> theme(own)
                    }
                }
                else -> byId(choice)?.let(::theme) ?: assetPacks.firstOrNull { it.dir.name == choice }?.let(::asset)
            }
        }

    /** The theme pack whose art is shown now, if the art comes from one. */
    val artPack: ThemePack? get() = artSource?.first?.let { byId(it) }

    /** Everything "Icons from" can choose: (Look.iconPack value, label). */
    fun iconSources(): List<Pair<String, String>> =
        listOf("auto" to Tx.s(R.string.look_icons_from_auto), ICONS_DRAWN to Tx.s(R.string.look_icons_from_drawn)) +
            packs.filter { it.art.iconCount > 0 || it.art.collectionCount > 0 }.map { it.id to it.name } +
            assetPacks.map { it.dir.name to it.name }

    private fun art(part: (PackParts) -> Boolean): PackArt? {
        val (key, art) = artSource ?: return null
        return if (part(parts(key))) art else null
    }

    /** A collection's hero picture, from smart-folder packs that have one. */
    fun collectionHero(kind: String): File? = art { it.heroes }?.collection(COLLECTION_IDS[kind] ?: kind, "hero")

    /** Names a pack might use for a system: its id, aliases, folders and art ids, and well-known synonyms. */
    fun systemIds(platformId: String): List<String> {
        val p = Libraries.byId(platformId)?.platform
        val own = buildList {
            // Android Games: Cocoon packs draw it as by_platform/androidgames, apart from Apps (android_app).
            if (platformId == io.github.zahakj.tandem.AndroidApps.PLATFORM_ID) { add("androidgames"); add("android_games") }
            add(platformId)
            if (p != null) {
                addAll(p.aliases); addAll(p.artIds); addAll(p.folders.filterNot { it.startsWith("/") }); add(p.title)
            }
        }
        return (own + own.flatMap { SYNONYMS[PackArt.norm(it)].orEmpty() }).distinct()
    }

    /**
     * Smart-folder art that isn't one system: `by_platform/android_app`, `emulators`, `steam`... [names] are the
     * pack folder names to try, in order; [kind] is "icon", "hero" or "logo".
     */
    fun folderArt(names: List<String>, kind: String): File? =
        if (names.isEmpty()) null else art { if (kind == "icon") it.icons else it.heroes }?.system(names, kind)

    /**
     * A system's square icon: real art fetched for it (WebArt.kt, when the system or Look.systemArt picks some), else its
     * art set's (SetArt.kt, when the system or Look.artSet picks one), else the pack's, or
     * null to draw Tandem's own. [style] is the system tile's style to decide by (a preview's draft); null reads the saved one.
     */
    fun systemIcon(platformId: String, style: io.github.zahakj.tandem.data.FolderStyle? = null): File? {
        WebArt.choice(platformId, style, io.github.zahakj.tandem.data.ArtSlot.Icon)?.let { return WebArt.file(platformId, it, io.github.zahakj.tandem.data.ArtSlot.Icon) }
        SetArt.setOf(platformId, style)?.let { return SetArt.file(it, platformId, SetArt.Kind.Icon) }
        return packSystemIcon(platformId)
    }

    /** A 16:9 hero picture for a system: its art set's, else the pack's. */
    fun systemHero(id: String, style: io.github.zahakj.tandem.data.FolderStyle? = null): File? {
        WebArt.choice(id, style, io.github.zahakj.tandem.data.ArtSlot.Hero)?.let { return WebArt.file(id, it, io.github.zahakj.tandem.data.ArtSlot.Hero) }
        SetArt.setOf(id, style)?.let { return SetArt.file(it, id, SetArt.Kind.Hero) }
        return art { it.heroes }?.system(systemIds(id), "hero")
    }

    /** A wide logo for a system (shown over its hero): its art set's, else the pack's. */
    fun systemLogo(id: String, style: io.github.zahakj.tandem.data.FolderStyle? = null): File? {
        WebArt.choice(id, style, io.github.zahakj.tandem.data.ArtSlot.Logo)?.let { return WebArt.file(id, it, io.github.zahakj.tandem.data.ArtSlot.Logo) }
        SetArt.setOf(id, style)?.let { return SetArt.file(it, id, SetArt.Kind.Logo) }
        return art { it.heroes }?.system(systemIds(id), "logo")
    }

    /** The pack's own square icon for a system, whatever set is chosen; null when the pack has none. */
    fun packSystemIcon(platformId: String): File? = art { it.icons }?.system(systemIds(platformId), "icon")

    /** An icon for a collection: "favorites", "most_played", "newly_added" or "recent" (Tandem's own ids work too). */
    fun collectionIcon(kind: String): File? = art { it.icons }?.collection(COLLECTION_IDS[kind] ?: kind)

    /** A frame drawn over a system's game covers, and the mask the cover is cut to. */
    fun coverFrame(platformId: String): Pair<File?, File>? {
        val a = art { it.frames } ?: return null
        val ids = systemIds(platformId)
        val overlay = a.overlay(ids, "overlay") ?: return null
        return a.overlay(ids, "mask") to overlay
    }

    const val ICONS_DRAWN = "none"

    private val COLLECTION_IDS = mapOf(
        "fav" to "favorites", "most" to "most_played", "added" to "newly_added", "continue" to "recent",
        "recently_played" to "recent", "recently_added" to "newly_added",
    )

    /** Names other frontends use for the same system. Keys are normalised. */
    private val SYNONYMS: Map<String, List<String>> = mapOf(
        "n3ds" to listOf("3ds", "nintendo3ds"), "nds" to listOf("ds", "nintendods"), "switch" to listOf("nsw", "ns"),
        "psx" to listOf("ps1", "playstation", "psone"), "ps2" to listOf("playstation2"), "psp" to listOf("playstationportable"),
        "psvita" to listOf("vita", "psv"), "genesis" to listOf("megadrive", "md"), "megadrive" to listOf("genesis"),
        "gc" to listOf("gamecube", "ngc"), "mastersystem" to listOf("sms"), "gamegear" to listOf("gg"),
        "sega32x" to listOf("32x"), "segacd" to listOf("megacd", "scd"), "dreamcast" to listOf("dc"),
        "pcengine" to listOf("tg16", "turbografx16", "pce"), "pcenginecd" to listOf("tgcd", "turbografxcd", "pcecd"),
        "windows" to listOf("pc", "steam", "win"), "android" to listOf("androidgames", "android_games"),
        "arcade" to listOf("mame", "fbneo", "fba"), "atarilynx" to listOf("lynx"), "atarijaguar" to listOf("jaguar"),
        "wonderswancolor" to listOf("wsc"), "wonderswan" to listOf("ws"), "ngpc" to listOf("neogeopocketcolor"),
        "ngp" to listOf("neogeopocket"), "virtualboy" to listOf("vb"), "gameandwatch" to listOf("gw", "gamewatch"),
        "n64" to listOf("nintendo64"), "snes" to listOf("sfc", "superfamicom", "supernintendo"),
        "nes" to listOf("famicom", "fc"), "fds" to listOf("famicomdisksystem"), "gba" to listOf("gameboyadvance"),
        "gbc" to listOf("gameboycolor"), "gb" to listOf("gameboy"), "wiiu" to listOf("wii_u"),
        "xbox360" to listOf("x360"), "zxspectrum" to listOf("zx", "spectrum"), "amstradcpc" to listOf("cpc"),
        "colecovision" to listOf("coleco"), "intellivision" to listOf("intv"), "scummvm" to listOf("scumm"),
        "dos" to listOf("msdos", "pc_dos", "dosbox"), "pico8" to listOf("pico-8"), "moonlight" to listOf("streaming"),
    )

    // ---- Reading packs ----

    private fun json(dir: File): JSONObject? = File(dir, "theme.json").takeIf { it.isFile }?.let { JSONObject(it.readText()) }

    private fun media(dir: File, name: String?): File? {
        if (name.isNullOrBlank() || name.contains("..")) return null
        fun ok(f: File) = f.isFile && f.extension.lowercase() in videoExtensions + imageExtensions
        // Cocoon packs name the file ("main.mp4") but keep it in a wallpapers/ folder next to theme.json.
        listOf(File(dir, name), File(dir, "wallpapers/$name"), File(dir, "wallpaper/$name")).firstOrNull(::ok)?.let { return it }
        val base = File(name).name
        return dir.walkTopDown().maxDepth(3).firstOrNull { it.name.equals(base, ignoreCase = true) && ok(it) }
    }

    private fun base(mode: String?): ThemeSpec = when (mode?.lowercase()) {
        "oled", "black", "amoled" -> BuiltInThemes.byIdOrDefault("oled")
        "light", "day" -> BuiltInThemes.byIdOrDefault("paper")
        else -> BuiltInThemes.PastelNight
    }

    private fun isCocoon(o: JSONObject) = o.has("color_scheme") || o.has("theme_mode") || o.has("wallpaper_main")

    private fun parse(dir: File, id: String, removable: Boolean): ThemePack? {
        val o = json(dir) ?: return null
        val cocoon = isCocoon(o)
        val spec = (if (cocoon) parseCocoon(dir, o) else parseTandem(dir, o)).copy(id = id)
        val (art, credits) = findArt(dir, o)
        val preview = listOf("preview.png", "preview.jpg", "preview.webp").map { File(dir, it) }.firstOrNull { it.isFile }
        return ThemePack(
            id = id, dir = dir, format = if (cocoon) PackFormat.Cocoon else PackFormat.Tandem,
            name = spec.name, author = o.optString("author").trim(),
            description = o.optString("description").trim(), version = o.optString("version").trim(),
            spec = spec.copy(hasArt = !art.isEmpty), art = art, preview = preview, credits = credits, removable = removable,
            music = findMusic(dir, o), sounds = findSounds(dir, o),
        )
    }

    /** Cocoon asset packs of [category] ("music", "sounds") that theme.json's asset_refs name, in order. */
    private fun refs(o: JSONObject, category: String): List<File> {
        val refs = o.optJSONArray("asset_refs") ?: return emptyList()
        return (0 until refs.length()).mapNotNull { i ->
            refs.optJSONObject(i)?.takeIf { it.optString("category") == category }
                ?.let { findAssetPack(category, it.optString("id"), it.optString("name")) }
        }
    }

    /** A UI sound folder: [dir]/sounds when it holds sounds, else [dir] itself. */
    private fun soundDir(dir: File): File? = listOf(File(dir, "sounds"), dir)
        .firstOrNull { d -> d.listFiles().orEmpty().any { it.isFile && it.extension.lowercase() in audioExtensions } }

    private fun findSounds(dir: File, o: JSONObject): File? =
        File(dir, "sounds").takeIf { it.isDirectory }?.let(::soundDir) ?: refs(o, "sounds").firstNotNullOfOrNull(::soundDir)

    /**
     * Every recorded sound pack on the device, for Sound & music › Custom sounds: (id, display name, sound folder). The
     * Cocoon sound packs in ROMs/assets/sounds (by folder name), then theme packs with sounds of their own ("theme:<id>"),
     * each folder once.
     */
    fun customSounds(): List<Triple<String, String, File>> {
        val cocoon = soundPacks()
        val seen = cocoon.map { it.third.canonicalPath }.toMutableSet()
        val themes = packs.mapNotNull { p -> p.sounds?.takeIf { seen.add(it.canonicalPath) }?.let { Triple("theme:" + p.id, Tx.s(R.string.look_pack_sounds_name, p.name), it) } }
        return cocoon + themes
    }

    /** Cocoon sound asset packs (ROMs/assets/sounds), for Sound & music: (folder name, display name, sound folder). */
    fun soundPacks(): List<Triple<String, String, File>> =
        File(cocoonAssetsDir, "sounds").listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name.lowercase() }
            .mapNotNull { d -> soundDir(d)?.let { s -> Triple(d.name, assetMeta(d)?.optString("name")?.ifBlank { null } ?: d.name, s) } }

    /**
     * A pack's music: the files theme.json's "music" names (a list of paths inside the pack), else every audio file in
     * its music/ (or bgm/, sounds/music/) folder, sorted by name. Never anything outside the pack's folder.
     */
    private fun findMusic(dir: File, o: JSONObject): List<File> {
        fun ok(f: File) = f.isFile && f.extension.lowercase() in audioExtensions
        o.optJSONArray("music")?.let { a ->
            val named = (0 until a.length()).mapNotNull { i -> a.optString(i).takeIf { it.isNotBlank() && ".." !in it }?.let { File(dir, it) } }.filter(::ok)
            if (named.isNotEmpty()) return named
        }
        fun inside(d: File) = d.walkTopDown().maxDepth(3).filter(::ok).sortedBy { it.path.lowercase() }.toList()
        val own = listOf("music", "Music", "bgm", "sounds/music").map { File(dir, it) }.firstOrNull { it.isDirectory }?.let(::inside).orEmpty()
        return own.ifEmpty { refs(o, "music").flatMap(::inside) }
    }

    /** Finds a pack's art: inside its own folder, and for Cocoon packs in the asset packs `asset_refs` names. */
    private fun findArt(dir: File, o: JSONObject): Pair<PackArt, List<Pair<String, String?>>> {
        val systems = mutableListOf<File>()
        val collections = mutableListOf<File>()
        val overlays = mutableListOf<File>()
        val credits = mutableListOf<Pair<String, String?>>()
        fun addSmartFolders(root: File) {
            val byPlatform = findDir(root, "by_platform", 3)
            if (byPlatform != null) { systems += byPlatform; collections += byPlatform.parentFile!! }
        }
        fun addOverlays(root: File) { overlays += findDir(root, "icon_overlays", 2) ?: root }

        // Tandem layout, and Cocoon asset folders copied into the pack by Import.
        File(dir, "systems").takeIf { it.isDirectory }?.let(systems::add)
        File(dir, "collections").takeIf { it.isDirectory }?.let(collections::add)
        File(dir, "overlays").takeIf { it.isDirectory }?.let(overlays::add)
        File(dir, "smart_folders").takeIf { it.isDirectory }?.let(::addSmartFolders)
        File(dir, "icon_overlays").takeIf { it.isDirectory }?.let(::addOverlays)

        // Cocoon: asset packs live in ROMs/assets/<category>/<folder>/ and are named by id in asset_refs.
        val refs = o.optJSONArray("asset_refs")
        if (refs != null) for (i in 0 until refs.length()) {
            val ref = refs.optJSONObject(i) ?: continue
            val category = ref.optString("category")
            val folder = findAssetPack(category, ref.optString("id"), ref.optString("name")) ?: continue
            when (category) {
                "smart_folders" -> addSmartFolders(folder)
                "icon_overlays" -> addOverlays(folder)
                else -> continue
            }
            val meta = assetMeta(folder)
            val name = meta?.optString("name")?.ifBlank { null } ?: ref.optString("name").ifBlank { folder.name }
            val author = meta?.optString("author")?.ifBlank { null }
            credits += name to author
        }
        return PackArt(systems.distinct(), collections.distinct(), overlays.distinct()) to credits
    }

    /** metadata.json of an asset pack, in its folder or one level down. */
    fun assetMeta(folder: File): JSONObject? {
        val f = File(folder, "metadata.json").takeIf { it.isFile }
            ?: folder.listFiles().orEmpty().filter { it.isDirectory }.map { File(it, "metadata.json") }.firstOrNull { it.isFile }
        return f?.let { runCatching { JSONObject(it.readText()) }.getOrNull() }
    }

    private fun findAssetPack(category: String, id: String, name: String): File? {
        if (category.isBlank() || category.contains('/') || category.contains("..")) return null
        val folders = File(cocoonAssetsDir, category).listFiles().orEmpty().filter { it.isDirectory }
        return folders.firstOrNull { assetMeta(it)?.optString("id")?.takeIf { s -> s.isNotBlank() } == id }
            ?: folders.firstOrNull { name.isNotBlank() && assetMeta(it)?.optString("name") == name }
            ?: folders.firstOrNull { it.name == id }
    }

    /** The first folder called [name] at most [depth] levels under [root] (including [root] itself). */
    fun findDir(root: File, name: String, depth: Int): File? {
        if (root.name.equals(name, ignoreCase = true) && root.isDirectory) return root
        if (depth <= 0) return null
        val kids = root.listFiles().orEmpty().filter { it.isDirectory }
        kids.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it }
        return kids.asSequence().mapNotNull { findDir(it, name, depth - 1) }.firstOrNull()
    }

    /** Tandem's format. Every key is optional. */
    private fun parseTandem(dir: File, o: JSONObject): ThemeSpec {
        val b = o.optString("base").takeIf { it.isNotBlank() }?.let { id -> BuiltInThemes.byIdOrDefault(id) }
            ?: base(o.optString("mode"))
        val col = o.optJSONObject("colors") ?: JSONObject()
        fun color(key: String, fallback: Color) = col.optString(key).takeIf { it.isNotBlank() }?.let(::parseColor) ?: fallback
        val shape = o.optJSONObject("shape") ?: JSONObject()
        val wall = o.optJSONObject("wallpaper") ?: JSONObject()
        val accent = color("accent", b.accent)
        val dark = when (o.optString("mode").lowercase()) { "light" -> false; "dark", "oled" -> true; else -> b.dark }
        return b.copy(
            rawName = o.optString("name").ifBlank { dir.name }, nameRes = 0,
            // Without a description or an author, it says "Theme pack" in the language.
            rawTagline = o.optString("description").takeIf { it.isNotBlank() }?.lineSequence()?.first()?.take(60).orEmpty(), taglineRes = R.string.look_pack_tandem,
            author = o.optString("author").takeIf { it.isNotBlank() }.orEmpty(), sourceRes = R.string.look_pack_tandem,
            baseId = b.id,
            dark = dark,
            background = color("background", b.background),
            backgroundDeep = color("background_deep", color("background", b.backgroundDeep)),
            card = color("card", b.card),
            cardHigh = color("card_high", b.cardHigh),
            text = color("text", b.text),
            muted = color("muted", b.muted),
            onAccent = color("on_accent", b.onAccent),
            mint = color("mint", b.mint),
            peach = color("peach", b.peach),
            lavender = color("lavender", b.lavender),
            sky = color("sky", b.sky),
            butter = color("butter", b.butter),
            accent = accent,
            glow = color("glow", accent),
            corner = shape.optDouble("corner", b.corner.toDouble()).toFloat().coerceIn(0f, 60f),
            focusScale = shape.optDouble("focus_scale", b.focusScale.toDouble()).toFloat().coerceIn(1f, 1.3f),
            highlight = HighlightStyle.of(shape.optString("highlight")) ?: b.highlight,
            highlightThickness = shape.optDouble("highlight_thickness", b.highlightThickness.toDouble()).toFloat().coerceIn(0f, 10f),
            material = SurfaceMaterial.of(o.optString("material")) ?: b.material,
            animation = AnimationStyle.of(o.optString("motion")) ?: b.animation,
            backdrop = BackdropStyle.of(o.optString("backdrop")) ?: b.backdrop,
            iconStyle = IconStyle.of(o.optString("icon_style")) ?: b.iconStyle,
            overlay = when (o.optString("overlay").lowercase()) {
                "scanlines" -> ScreenOverlay.Scanlines
                "dot_matrix", "dotmatrix" -> ScreenOverlay.DotMatrix
                "none" -> ScreenOverlay.None
                else -> b.overlay
            },
            // Written by Share my look, so a shared Cocoon look keeps its sizes.
            iconScale = o.optDouble("icon_scale", b.iconScale.toDouble()).toFloat().coerceIn(0.6f, 1.6f),
            heroLogoScale = o.optDouble("hero_logo_scale", Double.NaN).takeIf { !it.isNaN() }?.toFloat()?.coerceIn(0.2f, 1f) ?: b.heroLogoScale,
            heroGradient = o.optString("hero_gradient").takeIf { it in setOf("fade", "strong", "vignette", "none") } ?: b.heroGradient,
            wallpaperTop = media(dir, wall.optString("top")),
            wallpaperBottom = media(dir, wall.optString("bottom")),
        )
    }

    /**
     * The Cocoon format: `theme_mode`, a `color_scheme` of gradient pairs, a few `settings`, and
     * `wallpaper_main` (top screen) / `wallpaper_external` (bottom screen) files next to theme.json.
     */
    private fun parseCocoon(dir: File, o: JSONObject): ThemeSpec {
        val b = base(o.optString("theme_mode"))
        val cs = o.optJSONObject("color_scheme") ?: JSONObject()
        fun color(key: String): Color? = cs.optString(key).takeIf { it.isNotBlank() }?.let(::parseColor)
        val s = o.optJSONObject("settings") ?: JSONObject()
        val bg = color("background_gradient_start") ?: b.background
        val bgEnd = color("background_gradient_end") ?: bg
        val card = color("card_gradient_start") ?: color("tile_background") ?: b.card
        val text = color("text_primary") ?: b.text
        val accentStart = color("accent_gradient_start") ?: b.accent
        val accentEnd = color("accent_gradient_end") ?: b.sky
        // accent_glow often comes with a low alpha meant for a soft halo; use it opaque for our glow colour.
        val glow = color("accent_glow")?.copy(alpha = 1f) ?: accentStart
        val dark = (bg.red + bg.green + bg.blue) / 3f < 0.5f
        val roundness = s.optDouble("icon_roundness", Double.NaN)
        return b.copy(
            rawName = o.optString("name").ifBlank { dir.name }, nameRes = 0,
            // Without a description or an author, it says "Cocoon theme" in the language.
            rawTagline = o.optString("description").takeIf { it.isNotBlank() }?.lineSequence()?.first()?.trim()?.take(60).orEmpty(), taglineRes = R.string.look_pack_cocoon,
            author = o.optString("author").takeIf { it.isNotBlank() }.orEmpty(), sourceRes = R.string.look_pack_cocoon,
            baseId = b.id,
            dark = dark,
            background = bg,
            backgroundDeep = bgEnd,
            card = card,
            // A raised card: a touch closer to the text colour than the card itself.
            cardHigh = lerp(card, text, 0.07f),
            text = text,
            muted = color("text_secondary") ?: b.muted,
            onAccent = if (dark) bg else Color.White,
            mint = color("success") ?: b.mint,
            butter = color("warning") ?: b.butter,
            lavender = accentStart,
            sky = accentEnd,
            accent = accentStart,
            glow = glow,
            // Cocoon's roundness is a share of the icon size; Tandem's cards are about 104 dp.
            corner = if (roundness.isNaN()) b.corner else (roundness * 104).toFloat().coerceIn(0f, 52f),
            focusScale = s.optDouble("hover_scale", b.focusScale.toDouble()).toFloat().coerceIn(1f, 1.3f),
            iconScale = s.optDouble("icon_scale", 1.0).toFloat().coerceIn(0.6f, 1.6f),
            heroLogoScale = s.optDouble("hero_logo_scale", Double.NaN).takeIf { !it.isNaN() }?.toFloat()?.coerceIn(0.2f, 1f),
            heroGradient = when (s.optString("hero_gradient_style").uppercase()) {
                "NONE" -> "none"; "STRONG", "DARK" -> "strong"; "VIGNETTE" -> "vignette"; "" -> null; else -> "fade"
            },
            backdrop = if (o.has("wallpaper_main") || guessWallpaper(dir, "main") != null) BackdropStyle.Plain else b.backdrop,
            wallpaperTop = media(dir, o.optString("wallpaper_main")) ?: guessWallpaper(dir, "main"),
            wallpaperBottom = media(dir, o.optString("wallpaper_external")) ?: guessWallpaper(dir, "external"),
        )
    }
}

fun BuiltInThemes.byIdOrDefault(id: String) = (renamed[id] ?: id).let { i -> list.firstOrNull { it.id == i } } ?: PastelNight

/** A Cocoon pack's wallpaper by its usual name ("main" top, "external" bottom) in the pack or its wallpapers/ folder. */
private fun guessWallpaper(dir: File, stem: String): File? =
    listOf(dir, File(dir, "wallpapers"), File(dir, "wallpaper")).asSequence()
        .flatMap { it.listFiles().orEmpty().asSequence() }
        .firstOrNull { it.isFile && it.nameWithoutExtension.equals(stem, true) && it.extension.lowercase() in ThemePacks.videoExtensions + ThemePacks.imageExtensions }
