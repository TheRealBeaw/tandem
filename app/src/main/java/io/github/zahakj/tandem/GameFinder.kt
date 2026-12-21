package io.github.zahakj.tandem

import io.github.zahakj.tandem.data.ScanCache
import java.io.File
import java.text.Normalizer

/**
 * Which system a folder's name means, generously: "3DS", "n3ds", "Nintendo 3DS", "nintendo-3ds" and "3DS ROMs" are
 * all the 3DS. Case, spaces, punctuation and accents don't count, nor do notes in brackets ("(Digital)"), a trailing
 * "roms" or "games", or a maker in front ("Sony - PlayStation 2", the way No-Intro names its sets). A system answers
 * to its id and folders from platforms.json, its aliases, its short and full names, and a few common nicknames
 * ([NICKNAMES]). Pure.
 */
class SystemNames(platforms: List<Platform>) {
    private val byName: Map<String, List<Platform>> = HashMap<String, List<Platform>>().also { m ->
        // A folder platforms.json gives several systems (an imported system next to a built-in one) is all of
        // theirs, as it always was. Otherwise earlier lists win a clash: what platforms.json says outright beats a
        // display name, which beats a nickname.
        for (p in platforms) for (n in listOf(p.id) + p.folders.filter { !it.startsWith("/") }) {
            val k = squash(n)
            if (k.isNotEmpty()) m[k] = (m[k].orEmpty() + p).distinctBy { it.id }
        }
        val lists: List<(Platform) -> Collection<String>> = listOf(
            { p -> p.aliases },
            { p -> listOf(p.shortName, p.title) },
            { p -> NICKNAMES[p.id].orEmpty() },
        )
        for (names in lists) for (p in platforms) for (n in names(p)) squash(n).takeIf { it.isNotEmpty() }?.let { m.putIfAbsent(it, listOf(p)) }
    }

    /** The system [folderName] means, or null when it means none. */
    fun of(folderName: String): Platform? = allOf(folderName).firstOrNull()

    /** Every system [folderName] means: one, or several when platforms.json gives them the same folder. */
    fun allOf(folderName: String): List<Platform> {
        for (k in keys(folderName)) byName[k]?.let { return it }
        return emptyList()
    }

    companion object {
        /** Words a folder name may end in that say nothing about the system: "3DS ROMs", "gba_games". */
        private val SUFFIXES = listOf("roms", "rom", "games", "game", "isos", "iso")
        /** Makers a name may start with ("Nintendo - Game Boy Advance"), tried only when the whole name means nothing. */
        private val MAKERS = listOf("nintendo", "sony", "sega", "microsoft", "nec", "snk", "bandai", "commodore", "philips", "sharp")
        private val BRACKETS = Regex("""[(\[][^)\]]*[)\]]""")
        private val MARKS = Regex("""\p{M}+""")

        /** Other names people give systems' folders, by system id, on top of what platforms.json lists. */
        val NICKNAMES = mapOf(
            "n3ds" to listOf("new 3DS", "New Nintendo 3DS"),
            "switch" to listOf("NSW"),
            "snes" to listOf("Super NES", "Super Famicom"),
            "gbc" to listOf("Game Boy Colour"),
            "psx" to listOf("PlayStation 1", "PSOne", "PS One"),
            "pcengine" to listOf("PCE", "TurboGrafx", "TurboGrafx 16"),
            "xbox360" to listOf("X360"),
            "zxspectrum" to listOf("Spectrum"),
        )

        /** A name with only its letters and digits, lowercase, accents dropped and "&" as "and": "Pokémon Mini" -> "pokemonmini". */
        fun squash(name: String): String =
            Normalizer.normalize(name.replace("&", "and"), Normalizer.Form.NFD).replace(MARKS, "").lowercase().filter { it in 'a'..'z' || it in '0'..'9' }

        /** The ways a folder name is looked up, in order: as it is, without trailing "roms"/"games", then without a maker in front. */
        fun keys(name: String): List<String> {
            val out = LinkedHashSet<String>()
            var k = squash(name.replace(BRACKETS, " "))
            while (k.isNotEmpty()) {
                out += k
                val suffix = SUFFIXES.firstOrNull { k.length > it.length && k.endsWith(it) } ?: break
                k = k.removeSuffix(suffix)
            }
            for (each in out.toList()) MAKERS.firstOrNull { each.length > it.length && each.startsWith(it) }?.let { out += each.removePrefix(it) }
            return out.toList()
        }

        /**
         * Kinds of file that turn up in any folder (disc images, archives, pictures, documents, programs) or are only
         * part of a game. They are games only inside a folder named for a system, never on their own.
         */
        val EVERYDAY = setOf(
            "zip", "7z", "rar", "gz", "tar", "iso", "bin", "cue", "chd", "img", "mdf", "mds", "nrg", "isz", "ccd", "toc", "ecm",
            "cso", "zso", "m3u", "lst", "dat", "rom", "elf", "exe", "com", "bat", "sh", "app", "apk", "jar", "lnk", "desktop",
            "png", "jpg", "jpeg", "gif", "bmp", "webp", "pdf", "txt", "md", "nfo", "xml", "json", "html", "htm", "ini", "cfg",
            "conf", "log", "db", "sav", "srm", "state", "mp3", "ogg", "wav", "flac", "mp4", "mkv", "webm", "avi", "mov", "m4v",
            "mpg", "mpeg", "epub", "cbz", "cbr", "mobi", "azw3", "djvu", "fb2", "hex", "o", "map", "game", "pdb", "prx", "nca",
            "nso", "rpx",
        )

        /**
         * The kinds of file that mean one system wherever they sit: an extension only one of [platforms] lists (.3ds,
         * .nsp, .gba), or, when several list it, the one whose own id or folder it is (.gb is the Game Boy's, though
         * the Game Boy Color plays it too). [EVERYDAY] kinds never count.
         */
        fun looseExtensions(platforms: List<Platform>): Map<String, Platform> {
            val owners = LinkedHashMap<String, MutableList<Platform>>()
            for (p in platforms) if (p.source == null) for (e in p.extensions) if (e !in EVERYDAY) owners.getOrPut(e) { mutableListOf() } += p
            return owners.mapNotNull { (ext, ps) ->
                val p = ps.distinctBy { it.id }.singleOrNull()
                    ?: ps.filter { o -> o.id == ext || o.folders.any { it.equals(ext, ignoreCase = true) } }.distinctBy { it.id }.singleOrNull()
                p?.let { ext to it }
            }.toMap()
        }
    }
}

/**
 * Finds the games in one game folder, whatever its shape (Library.scan does it for every root):
 * - a folder of system folders, the ROMs layout: each sub-folder whose name means a system ([SystemNames]) is that
 *   system's, walked as ever (its subfolders become folders in Tandem, emulator data is skipped);
 * - one system's own folder, picked directly: when the root's own name means a system, all of it is that system's;
 * - a mix: anything else is walked too, down to [MAX_DEPTH], and a file whose kind means one system
 *   ([SystemNames.looseExtensions]) is that system's game wherever it sits. A folder named for a system on the way
 *   is that system's folder, as at the top.
 * A file is only ever found once: a system's folder is walked for its system alone (or the systems platforms.json
 * gives that folder), never for loose files. Every folder is listed once through [list] (the scan cache),
 * however many systems there are. Pure apart from [list].
 */
class GameFinder(
    platforms: List<Platform>,
    /** A playlist's entries (Discs.read); tests hand their own. */
    private val readPlaylist: (File) -> List<String> = Discs::read,
    /** A Peanuts package's title ID from its header (NupFiles.titleId); tests hand their own. */
    private val readId: (File) -> String? = NupFiles::titleId,
    private val list: (File) -> ScanCache.Listing,
) {
    private val files = platforms.filter { it.source == null }
    private val names = SystemNames(files)
    private val loose = SystemNames.looseExtensions(files)
    private val skip = files.flatMap { it.skipDirs }.toSet()
    private val unpackedSystem = files.firstOrNull { it.id == UNPACKED }

    /**
     * Whether [dir] is a Switch game kept unpacked, as dump tools leave it: base/exefs/main (its updates in
     * updates/<version>/ beside it), or one version's exefs/ at its top with the game's whole code (main, main.npdm
     * and sdk: a mod's exefs/ never has the sdk). The folders Peanuts Native takes for a dump (its LibraryWalk.isDump).
     */
    private fun unpacked(dir: File): Boolean {
        val top = list(dir).dirs
        if ("base" in top && "exefs" in list(File(dir, "base")).dirs && "main" in list(File(dir, "base/exefs")).files) return true
        if ("exefs" !in top) return false
        val code = list(File(dir, "exefs")).files
        return "main" in code && "main.npdm" in code && "sdk" in code
    }

    /**
     * [dir]'s Peanuts Native package named after it (`Some Game/Some Game.nup`, as Peanuts imports a game) as a game
     * of [group], with the title ID its build folder (`<title ID>-work/` beside it) gives. Null when there is none.
     * Whether a dump of it is listed too is settled once everything is found ([withoutPackedTwins]).
     */
    private fun packed(dir: File, platform: Platform, group: String?, tag: File?): Game? {
        val name = list(dir).files.firstOrNull { NupFiles.isNup(it) && it.substringBeforeLast('.') == dir.name } ?: return null
        return nupGame(dir, name, platform, group, tag)
    }

    /** The .nup [name] in [dir] as a game; the title ID of a build folder beside it, when it is the folder's only .nup. */
    private fun nupGame(dir: File, name: String, platform: Platform, group: String?, tag: File?): Game {
        val listing = list(dir)
        val f = File(dir, name)
        // Without a build folder beside it, the package's own header says (two small reads, while scanning).
        val id = listing.dirs.firstNotNullOfOrNull(NupFiles::workId).takeIf { listing.files.count(NupFiles::isNup) == 1 }
            ?: readId(f)
        return Game(platform, f, cleanTitle(f.nameWithoutExtension), group, tag, titleId = id)
    }

    /** A .nup in [dir] that isn't named after it (a folder of packages): a game of [dir]'s own. */
    private fun looseNup(dir: File, name: String): Boolean =
        NupFiles.isNup(name) && !name.startsWith(".") && name.substringBeforeLast('.') != dir.name

    /** One root's games per system id, each system's in the order the first one found wins, and each system's folders. */
    class Found(val games: Map<String, List<Game>>, val folders: Map<String, List<File>>)

    /** A folder found to be [platform]'s; [rank] orders a system's folders (platforms.json's own names first). */
    private class Claim(val platform: Platform, val dir: File, val rank: Int)

    /**
     * The games in [root]. [tag] is what found games carry as their root (null for the ROMs folder). The ROMs folder
     * ([main]) is never one system's folder itself, whatever its name, and keeps its own layout: only its system
     * folders hold games, never loose files or other folders in it (where updates, DLC and emulator data live).
     */
    fun find(root: File, tag: File?, main: Boolean): Found {
        val claims = mutableListOf<Claim>()
        val strays = mutableListOf<Game>()
        val own = if (main) emptyList() else names.allOf(root.name)
        if (own.isNotEmpty()) own.forEach { claims += Claim(it, root, 0) } else look(root, null, 0, tag, claims, strays, strict = main)
        val games = LinkedHashMap<String, MutableList<Game>>()
        val folders = LinkedHashMap<String, MutableList<File>>()
        for (c in claims.sortedBy { it.rank }) {
            games.getOrPut(c.platform.id) { mutableListOf() } += walk(c.dir, c.platform, null, 0, tag)
            folders.getOrPut(c.platform.id) { mutableListOf() } += c.dir
        }
        for (g in strays) games.getOrPut(g.platform.id) { mutableListOf() } += g
        games[UNPACKED]?.let { all -> games[UNPACKED] = withoutPackedTwins(all).toMutableList() }
        return Found(games, folders)
    }

    /**
     * Walks a folder that belongs to no system yet: sub-folders named for a system are claimed, files of a kind
     * only one system has are its games, and other sub-folders are walked on (their name becomes the games' folder).
     */
    private fun look(dir: File, group: String?, depth: Int, tag: File?, claims: MutableList<Claim>, strays: MutableList<Game>, strict: Boolean = false) {
        val listing = list(dir)
        if (!strict) for (name in listing.files) {
            if (name.startsWith(".")) continue
            if (unpackedSystem != null && NupFiles.isNup(name)) {
                if (looseNup(dir, name)) strays += nupGame(dir, name, unpackedSystem, group, tag)
                continue
            }
            val p = loose[name.substringAfterLast('.', "").lowercase()] ?: continue
            val f = File(dir, name)
            strays += Game(p, f, cleanTitle(f.nameWithoutExtension), group, tag)
        }
        for (name in listing.dirs) {
            if (name.startsWith(".") || name.lowercase() in OWN_DIRS || notGames(name) || NupFiles.workId(name) != null) continue
            val f = File(dir, name)
            val systems = names.allOf(name)
            if (systems.isNotEmpty()) {
                // A top-level folder platforms.json names keeps its place (n3ds/ before 3ds/); any other comes after.
                for (system in systems) {
                    val exact = if (depth == 0) system.folders.indexOfFirst { it.equals(name, ignoreCase = true) } else -1
                    claims += Claim(system, f, if (exact >= 0) exact else LATER + claims.size)
                }
                continue
            }
            if (strict) continue
            val gameDir = loose[f.extension.lowercase()]
            val dumped = unpackedSystem?.takeIf { unpacked(f) }
            if (dumped != null) {
                strays += Game(dumped, f, cleanTitle(f.name), group, tag, unpacked = true)
            } else if (f.extension.isNotEmpty() && gameDir != null) {
                strays += Game(gameDir, f, cleanTitle(f.nameWithoutExtension), group, tag)
            } else if (depth < MAX_DEPTH && name.lowercase() !in skip) {
                unpackedSystem?.let { packed(f, it, group, tag) }?.let { strays += it }
                look(f, group ?: name, depth + 1, tag, claims, strays)
            }
        }
    }

    /** The games in one of [platform]'s folders: its own files first, then its subfolders', as folders in Tandem. */
    fun walk(dir: File, platform: Platform, group: String?, depth: Int, tag: File?, exclude: Set<File> = emptySet()): List<Game> {
        val found = mutableListOf<Game>()
        val listing = list(dir)
        // A Switch game's updates and add-ons sit beside it as dumps of their own: they are not games.
        val files = listing.files.filter { !it.startsWith(".") && platform.matches(it) && File(dir, it) !in exclude && !(platform.id == UNPACKED && NupFiles.isAddOn(it)) }
        // A multi-disc game is one game: its playlist, or failing that its first disc (Discs.kt). The discs a
        // playlist lists in a subfolder are skipped there.
        val sorted = Discs.sort(dir, files, readPlaylist, ::cleanTitle)
        val hidden = if (sorted.hidden.isEmpty()) exclude else exclude + sorted.hidden
        val groups = sorted.groups.associateBy { it.file }
        val single = sorted.single.toHashSet()
        for (name in files) {
            val f = File(dir, name)
            val g = groups[f]
            if (g != null) found += Game(platform, f, g.title, group, tag, discs = g.discs)
            else if (f in single) found += Game(platform, f, cleanTitle(f.nameWithoutExtension), group, tag)
        }
        // Peanuts Native's packages: loose ones here, or one named after its folder (below). Its build folder is no game.
        val switch = platform.id in NATIVE
        if (switch) for (name in listing.files) if (looseNup(dir, name)) found += nupGame(dir, name, platform, group, tag)
        for (name in listing.dirs) {
            if (name.startsWith(".") || (switch && (NupFiles.workId(name) != null || notGames(name)))) continue
            val f = File(dir, name)
            if (f.extension.isNotEmpty() && f.extension.lowercase() in platform.extensions) {
                // A folder named like a game file is one game (PS3 "Game.ps3" folders, for example).
                found += Game(platform, f, cleanTitle(f.nameWithoutExtension), group, tag)
            } else if (switch && unpacked(f)) {
                // A Switch game kept unpacked is one game, named for its folder; its base/ and updates/ are never walked.
                found += Game(platform, f, cleanTitle(f.name), group, tag, unpacked = true)
            } else if (depth < MAX_DEPTH && name.lowercase() !in platform.skipDirs) {
                // A game Peanuts keeps as a package sits in a folder of its name: listed with this folder's games.
                if (switch) packed(f, platform, group, tag)?.let { found += it }
                // Emulators keep their own data next to the games (Azahar's nand/sdmc, for example); skip it.
                val inside = walk(f, platform, group ?: name, depth + 1, tag, hidden)
                // A Switch game's folder holds its updates and add-ons too, hidden above: a folder left with one game is that game.
                found += if (platform.id == UNPACKED && inside.size == 1) listOf(inside.single().copy(group = group)) else inside
            }
        }
        return found
    }

    companion object {
        const val MAX_DEPTH = 3
        /** The system whose games may be folders of unpacked files ([unpacked]). */
        const val UNPACKED = "switch"
        const val SWITCH2 = "switch2"
        /** The systems whose games may be folders of unpacked files ([unpacked]) or packages (.nup): Switch and Switch 2. */
        val NATIVE = listOf(UNPACKED, SWITCH2)
        private const val LATER = 1_000
        /** Tandem's own folders in ROMs and frontends' usual data folders: never games, so never walked for strays. */
        val OWN_DIRS = setOf(
            "tandem", "manuals", "notes", "screenshots", "clips", "downloaded_media", "backups", "backup", "platforms", "themes",
            "assets", "media", "gamelists", "bios", "saves", "states",
        )

        /** Words in a folder's name that say it holds add-ons for games, not games: never claimed or walked. */
        private val ADD_ONS = setOf("update", "updates", "dlc", "dlcs", "patch", "patches", "mods", "cheats")

        /** A title ID in a dump's name, as dump tools write it: "Some Game [0100ABCD12340000][v0].nsp". */
        private val TAGGED_ID = Regex("""\[([0-9A-Fa-f]{16})]""")

        /**
         * [games] without the Peanuts Native packages (.nup) of games that are listed as a dump too: Peanuts imports
         * `switch/Some Game.nsp` into `switch/Some Game/Some Game.nup`, and the dump is the one listed. A package is a
         * twin when it sits inside an unpacked game, matches a dump by name (in any root) or shares its title ID.
         * Loose packages can share a folder with unrelated dumps.
         */
        fun withoutPackedTwins(games: List<Game>): List<Game> {
            if (games.none { it.nup }) return games
            val dumps = games.filter { !it.nup }
            val unpacked = HashSet<String>()
            val named = HashSet<String>()
            val ids = HashSet<String>()
            for (d in dumps) {
                if (d.unpacked) unpacked += d.file.path
                named += twinKey(d.stem)
                TAGGED_ID.findAll(d.file.name).forEach { ids += it.groupValues[1].uppercase() }
                d.titleId?.let { ids += it.uppercase() }
            }
            return games.filter { g ->
                if (!g.nup) return@filter true
                g.file.parent.orEmpty() !in unpacked && twinKey(g.stem) !in named && (g.titleId?.uppercase() ?: "") !in ids
            }
        }

        /** A name as a package and its dump both carry it: "OCTOPATH TRAVELER" and "Octopath Traveler [v0]" match. */
        internal fun twinKey(name: String): String =
            cleanTitle(name).lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

        /** "switch-updates", "DLC", "Patches (3DS)": a folder of updates or add-ons, whose files aren't games of their own. */
        fun notGames(name: String): Boolean = name.lowercase().split(Regex("[^a-z0-9]+")).any { it in ADD_ONS }

        /** "Mario Kart 7 (USA) (En,Fr,Es)" -> "Mario Kart 7". */
        fun cleanTitle(stem: String): String =
            stem.replace(Regex("""\s*[(\[][^)\]]*[)\]]"""), "").trim().ifEmpty { stem }
    }
}
