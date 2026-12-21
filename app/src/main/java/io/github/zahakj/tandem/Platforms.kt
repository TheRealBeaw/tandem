package io.github.zahakj.tandem

import android.content.Context
import android.util.Log
import io.github.zahakj.tandem.data.ScanCache
import io.github.zahakj.tandem.data.SystemPrefs
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A game system and how to start its emulator. Loaded from assets/platforms.json (or the user's copy). */
data class Platform(
    val id: String,
    /** The name as platforms.json (or Cocoon) gives it. Show [name]. */
    val title: String,
    /** A few letters for tiles, e.g. "3DS". */
    val shortName: String,
    /** Folder names under ROMs, or absolute paths the user added in Systems. */
    val folders: List<String>,
    val extensions: Set<String>,
    val skipDirs: Set<String>,
    val artIds: List<String>,
    /** Every emulator that can run this system, installed or not, in platforms.json order. */
    val allPlayers: List<LaunchSpec>,
    /** Other names for this system, e.g. Cocoon's "vita" for "psvita". Lowercase. */
    val aliases: Set<String> = emptySet(),
    /** For systems imported from Cocoon/Daijisho files: which file names are games, when it isn't just extensions. */
    val accept: Regex? = null,
    /** Games that aren't files in a folder (Android games); null means scan [folders]. */
    val source: ((Platform) -> List<Game>)? = null,
    /** Art to use when a game has none of its own (Android games use their app icon). */
    val fallbackArt: ((Game) -> File?)? = null,
) {
    /** True for the Android Games system, whose games are installed apps. */
    val isApps: Boolean get() = id == AndroidApps.PLATFORM_ID

    /**
     * The system's name to show. Console names stay as they are in every language; Android Games is Tandem's own
     * and is said in the language ("Jeux Android", "Androidゲーム"), read each time so it follows a change.
     */
    val name: String get() = if (isApps && Tx.ready) Tx.s(R.string.library_android_games) else title

    /** Whether a file called [name] is a game for this system. */
    fun matches(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext.isNotEmpty() && ext in extensions) return true
        // A game that is only a launch line (CustomLaunch.kt): in any system but Android's own apps.
        if (ext == CustomLaunch.EXT && !isApps) return true
        // Catch-all patterns from other frontends would otherwise pick up their own lists and notes.
        return ext !in NOT_GAMES && accept?.matches(name) == true
    }

    private companion object {
        val NOT_GAMES = setOf("xml", "txt", "nfo", "db", "ini", "cfg", "log", "md")
    }

    /**
     * Emulators that are installed right now, the system's chosen default first. Uninstalled ones are left out,
     * so menus only ever offer something that can actually start.
     */
    val players: List<LaunchSpec>
        get() {
            if (isApps) return allPlayers
            val installed = listed.filter { it.component == LaunchSpec.ANY_APP || (Emulators.isInstalled(it.packageName) && !RetroArchCores.missing(it)) }
            val preferred = SystemPrefs.config(id).player
            return PlayerChoices.oneEdenDuo(installed).sortedBy { if (it.name == preferred) 0 else 1 }
        }

    /** [allPlayers] and the app the system was set to play in, when it is one of the user's ([OtherApps]). */
    val listed: List<LaunchSpec>
        get() = if (isApps) allPlayers else OtherApps.with(allPlayers, SystemPrefs.config(id).player)

    /**
     * The emulator for [game]: its own choice if that is installed (and takes this file), else [defaultPlayerFor]. A
     * choice is kept even when it is Peanuts Native for a game Peanuts hasn't prepared: the picker said so.
     */
    fun playerFor(game: Game): LaunchSpec? {
        // The game's own launch line comes before any emulator (CustomLaunch.kt).
        CustomLaunch.specFor(game)?.let { return it }
        val ps = playersFor(game, players)
        return game.meta.emulator?.let { name -> ps.firstOrNull { it.name == name } } ?: defaultPlayerFor(game, ps)
    }

    /**
     * The emulator [game] plays in when nobody chose one: Peanuts Native for a Switch game it has built (its custom
     * build for a Switch 2 game, the only one that plays them), the app that has a game of DroidDeck's or
     * GameNative's library, else the system's default. A Switch game Peanuts hasn't built never goes there unasked.
     */
    fun defaultPlayerFor(game: Game, ps: List<LaunchSpec> = playersFor(game, players)): LaunchSpec? {
        PeanutsNative.playerFor(game, ps, chosen = null)?.let { return it }
        AppLibraries.playerFor(game, ps, chosen = null)?.let { return it }
        if (id == "switch") return PlayerChoices.switchDefault(ps, NupFiles.isSwitch2(game)) { PeanutsNative.plays(game, it.packageName) }
        // A Vita game with a native port installed plays there (VitaPorts.kt).
        if (id == VitaPorts.PLATFORM) return VitaPorts.default(ps)
        return ps.firstOrNull()
    }

    /**
     * The players for [game], out of [all]: the ones that open its file, and for an app's game the apps that have it.
     * An app the game itself was set to play in ([OtherApps]) comes last.
     */
    fun playersFor(game: Game, all: List<LaunchSpec> = players): List<LaunchSpec> =
        if (isApps) byFile(game, all) else OtherApps.with(byFile(game, all), game.meta.emulator)

    private fun byFile(game: Game, all: List<LaunchSpec>): List<LaunchSpec> {
        val byFile = playersFor(game.file.name, all)
        // A multi-disc game also goes to players that take its discs but not playlists (they get disc 1, Discs.kt).
        val disc = game.discs.firstOrNull()?.let { playersFor(it.name, all) }.orEmpty()
        val both = if (disc.isEmpty()) byFile else all.filter { it in byFile || it in disc }
        // Switch: a Switch 2 game (04…) plays in the custom Peanuts build or Asterwake alone; one kept unpacked or only as a package
        // only in the native apps, the Peanuts one it belongs to first; any other lists them beside the emulators (PlayerChoices.forSwitch).
        if (id == "switch") {
            val peanutsOnly = game.unpacked || game.nup
            val ps = PlayerChoices.forSwitch(if (peanutsOnly) all else both, NupFiles.isSwitch2(game), peanutsOnly, PeanutsNative.appFor(game))
            return if (peanutsOnly) ps else AppLibraries.playersFor(game, ps)
        }
        // Vita: a native port lists only for the games it plays, by the title ID in the shortcut (VitaPorts.kt).
        if (id == VitaPorts.PLATFORM && both.any { VitaPorts.isPort(it.packageName) }) {
            return VitaPorts.forTitle(both, VitaPorts.titleId(game.file))
        }
        return AppLibraries.playersFor(game, both)
    }

    /**
     * The players that open [fileName], out of [all]. A file a player [LaunchSpec.owns] (a streamed game's .moonlight)
     * goes to that player only, even while it isn't installed: the list is then empty and the player is asked for,
     * since no emulator of the system can read the file. The other players take every other file of the system.
     */
    fun playersFor(fileName: String, all: List<LaunchSpec> = players): List<LaunchSpec> {
        if (allPlayers.any { it.owns && it.accepts(fileName) }) return all.filter { it.owns && it.accepts(fileName) }
        val rest = all.filter { !it.owns }
        return rest.filter { it.accepts(fileName) }.ifEmpty { rest }
    }
}

/**
 * A typed intent extra from platforms.json. [values] hold templates like "{file.id}". An [optional] one is left out
 * when it comes out empty or names a tag the file doesn't have (`{tags.x}` then doesn't stand in the file's id).
 */
data class Extra(val type: String, val values: List<String>, val optional: Boolean = false)

/** Changes to a [LaunchSpec] for one kind of file: by extension, or "dir" for games that are folders. */
data class SpecPatch(val action: String?, val game: String?, val data: String?, val extras: Map<String, Extra>)

/**
 * How to hand a game to an emulator. See the comment at the top of platforms.json for every field.
 * [game] is "data", "data-file", "extra-uri:<key>", "extra-path:<key>" or "none".
 */
data class LaunchSpec(
    val name: String,
    /** "package/activity", or [ANY_APP] to open the file with whatever app handles it. */
    val component: String,
    val action: String?,
    val game: String,
    val extras: Map<String, Extra>,
    /** A template for the intent data, e.g. "gamenative://run?appid={file.id}". */
    val data: String? = null,
    /** A template for the MIME type, e.g. "{file.mime}". */
    val type: String? = null,
    val categories: List<String> = emptyList(),
    /** Extra Intent.FLAG_ACTIVITY_* flags, from imported "am start" lines. */
    val flags: Int = 0,
    val byExtension: Map<String, SpecPatch> = emptyMap(),
    /** Where to get the emulator: a web page (GitHub releases work with Obtainium) or null for the Play Store. */
    val store: String? = null,
    /** Only for files whose name matches (imported players); null takes every file of the system. */
    val accept: Regex? = null,
    /** Where this player came from when it isn't built in, e.g. "Cocoon". */
    val origin: String? = null,
    /** Its [accept]ed files are its alone: no other player of the system is offered for them ("own": true). */
    val owns: Boolean = false,
    /** It can't open a multi-disc game's .m3u (as a shared document): it is handed disc 1 instead ("firstDisc": true; Discs.kt). */
    val firstDisc: Boolean = false,
) {
    val packageName: String get() = component.substringBefore('/')

    fun accepts(fileName: String): Boolean = accept?.matches(fileName) ?: true

    /** This spec with the changes for [file] applied (a folder game, or a particular extension). */
    fun forFile(file: File): LaunchSpec {
        val patch = (if (file.isDirectory) byExtension["dir"] else null) ?: byExtension[file.extension.lowercase()] ?: return this
        return copy(
            action = patch.action ?: action,
            game = patch.game ?: game,
            data = patch.data ?: data,
            extras = extras + patch.extras,
        )
    }

    companion object {
        const val ANY_APP = "*"
    }
}

object Platforms {
    private const val TAG = "Tandem"
    const val RETROARCH = "com.retroarch.aarch64"
    const val RETROARCH_ACTIVITY = "com.retroarch.browser.retroactivity.RetroActivityFuture"

    private var builtIn: Pair<Long, List<Platform>>? = null

    /** Enabled systems, ready to scan. Call off the main thread. */
    fun load(ctx: Context): List<Platform> = all(ctx).filter { SystemPrefs.config(it.id).enabled }

    /**
     * Every known system, enabled or not: Tandem's own list (or the user's copy), plus systems and emulators from
     * Cocoon/Daijisho platform files in ROMs/platforms, plus Android Games, with the user's extra folders added.
     * Call off the main thread.
     */
    fun all(ctx: Context): List<Platform> {
        SystemPrefs.init(ctx)
        ScanCache.init(ctx)
        AppLibraries.init(ctx)
        Emulators.refresh(ctx)
        OtherApps.init(ctx)
        // A launch shim is a helper app with no icon of its own that only starts an emulator. Installed packages
        // without a launcher entry are treated as one, and imported players that go through them are skipped.
        val shims = HashMap<String, Boolean>()
        val isShim = { pkg: String ->
            shims.getOrPut(pkg) { Emulators.isInstalled(pkg) && !AndroidApps.isLaunchable(ctx, pkg) }
        }
        val merged = CocoonPlatforms.merge(builtIn(ctx), CocoonPlatforms.read(), isShim)
        RetroArchCores.refresh(merged.flatMap { it.allPlayers })
        val emulators = merged.flatMap { p -> p.allPlayers.map { it.packageName } }.toSet()
        return (merged + AndroidApps.platform(ctx, emulators)).distinctBy { it.id }.map { p ->
            val extra = SystemPrefs.config(p.id).folders
            if (extra.isEmpty()) p else p.copy(folders = (p.folders + extra).distinct())
        }
    }

    /** platforms.json, parsed once (again only when the user's copy changes). */
    private fun builtIn(ctx: Context): List<Platform> {
        // The user's own copy wins, so systems and emulators can be changed without rebuilding the app.
        val custom = File(Library.romsDir, "tandem/platforms.json")
        val stamp = custom.lastModified()
        builtIn?.let { (s, list) -> if (s == stamp) return list }
        val asset = { ctx.assets.open("platforms.json").bufferedReader().use { it.readText() } }
        val text = runCatching { if (custom.isFile) custom.readText() else null }.getOrNull() ?: asset()
        val list = runCatching { JSONObject(text).getJSONArray("platforms") }.getOrElse {
            // A typo in the user's copy shouldn't leave them with nothing; fall back to the built-in list.
            Log.w(TAG, "Couldn't read ${custom.path}, using the built-in systems", it)
            JSONObject(asset()).getJSONArray("platforms")
        }
        fun parseAll(l: JSONArray) = (0 until l.length()).mapNotNull { i ->
            runCatching { parse(l.getJSONObject(i)) }.onFailure { Log.w(TAG, "Skipping system #$i", it) }.getOrNull()
        }
        var parsed = parseAll(list)
        // Players the user's copy adds (or renames) are marked as theirs, for the emulator picker's source tag.
        if (custom.isFile) {
            val ours = runCatching { parseAll(JSONObject(asset()).getJSONArray("platforms")) }.getOrDefault(emptyList())
                .flatMap { p -> p.allPlayers.map { it.component to it.name } }.toSet()
            if (ours.isNotEmpty()) parsed = parsed.map { p ->
                p.copy(allPlayers = p.allPlayers.map { s -> if (s.component to s.name in ours) s else s.copy(origin = PlayerChoices.YOURS) })
            }
        }
        // Native ports of Vita games join the Vita system's players, whichever platforms.json is in use (VitaPorts.kt).
        parsed = parsed.map(VitaPorts::withPorts)
        // Builds of Asterwake beside it join wherever Asterwake is (BananaNative.kt).
        parsed = parsed.map(BananaNative::withVariants)
        builtIn = stamp to parsed
        return parsed
    }

    private fun parse(o: JSONObject): Platform {
        // "players" is a list; a single "launch" object is accepted too.
        val specs = o.optJSONArray("players")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } }
            ?: listOfNotNull(o.optJSONObject("launch"))
        val id = o.getString("id")
        return Platform(
            id = id,
            title = o.getString("name"),
            shortName = o.optString("short", o.getString("name")),
            folders = o.optJSONArray("folders").strings().ifEmpty { listOf(id) },
            extensions = o.optJSONArray("extensions").strings().map { it.lowercase() }.toSet(),
            skipDirs = o.optJSONArray("skipDirs").strings().map { it.lowercase() }.toSet(),
            artIds = o.optJSONArray("art").strings().ifEmpty { listOf(id) },
            allPlayers = specs.mapNotNull { s -> runCatching { parseSpec(s) }.onFailure { Log.w(TAG, "Skipping a player of $id", it) }.getOrNull() },
            aliases = o.optJSONArray("aliases").strings().map { it.lowercase() }.toSet(),
        )
    }

    /** The RetroArch player for [core] (e.g. "mgba"), in RetroArch build [pkg]. */
    fun retroArch(name: String, core: String, pkg: String = RETROARCH, extra: Map<String, Extra> = emptyMap()) = LaunchSpec(
        name = name,
        component = "$pkg/$RETROARCH_ACTIVITY",
        action = "android.intent.action.MAIN",
        game = "extra-path:ROM",
        extras = mapOf(
            "LIBRETRO" to "/data/data/{package}/cores/${core}_libretro_android.so",
            "CONFIGFILE" to "{storage}/Android/data/{package}/files/retroarch.cfg",
            "DATADIR" to "/data/data/{package}",
            "SDCARD" to "{storage}",
            "EXTERNAL" to "{storage}/Android/data/{package}/files",
        ).mapValues { Extra("string", listOf(it.value)) } + extra,
        store = "https://www.retroarch.com/?page=platforms",
    )

    private fun parseSpec(l: JSONObject): LaunchSpec {
        // {"core": "mgba"} is shorthand for RetroArch with that core.
        val core = l.optString("core").takeIf { it.isNotEmpty() }
        if (core != null) {
            return retroArch(l.optString("name", "RetroArch · $core"), core, l.optString("package", RETROARCH), extras(l.optJSONObject("extras")))
                .let { s -> l.optString("store").takeIf { it.isNotEmpty() }?.let { s.copy(store = it) } ?: s }
        }
        val component = l.getString("component")
        val patches = l.optJSONObject("byExtension")
        return LaunchSpec(
            name = l.optString("name", component.substringBefore('/')),
            component = component,
            action = if (l.has("action")) l.optString("action").ifEmpty { null } else "android.intent.action.VIEW",
            game = l.optString("game", "data"),
            extras = extras(l.optJSONObject("extras")),
            data = l.optString("data").takeIf { it.isNotEmpty() },
            type = l.optString("type").takeIf { it.isNotEmpty() },
            categories = l.optJSONArray("categories").strings(),
            byExtension = patches?.keys()?.asSequence()?.associate { key ->
                val p = patches.getJSONObject(key)
                key.lowercase() to SpecPatch(
                    action = p.optString("action").takeIf { it.isNotEmpty() },
                    game = p.optString("game").takeIf { it.isNotEmpty() },
                    data = p.optString("data").takeIf { it.isNotEmpty() },
                    extras = extras(p.optJSONObject("extras")),
                )
            } ?: emptyMap(),
            store = l.optString("store").takeIf { it.isNotEmpty() },
            // "extensions": the kinds of file this player opens (others go to the system's other players).
            accept = l.optJSONArray("extensions").strings().takeIf { it.isNotEmpty() }
                ?.let { exts -> Regex(".*\\.(" + exts.joinToString("|") { Regex.escape(it.lowercase()) } + ")", RegexOption.IGNORE_CASE) },
            owns = l.optBoolean("own"),
            firstDisc = l.optBoolean("firstDisc"),
        )
    }

    /**
     * Extras keep their JSON type: a string, a list of strings (string array), true/false, or a number. A templated
     * number or other type is written as {"int": "{file.id}"}; also "long", "bool", "float", "uri", "string", "strings".
     * Adding "optional": true to that object leaves the extra out for a file without the tag it names.
     */
    private fun extras(o: JSONObject?): Map<String, Extra> {
        if (o == null) return emptyMap()
        return o.keys().asSequence().associateWith { key ->
            when (val v = o.get(key)) {
                is JSONArray -> Extra("strings", v.strings())
                is Boolean -> Extra("bool", listOf(v.toString()))
                is Int -> Extra("int", listOf(v.toString()))
                is Long -> Extra("long", listOf(v.toString()))
                is Number -> Extra("float", listOf(v.toString()))
                is JSONObject -> {
                    val type = v.keys().asSequence().first { it != "optional" }
                    val inner = v.get(type)
                    Extra(type, if (inner is JSONArray) inner.strings() else listOf(inner.toString()), optional = v.optBoolean("optional"))
                }
                else -> Extra("string", listOf(v.toString()))
            }
        }
    }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { getString(it) }
}
