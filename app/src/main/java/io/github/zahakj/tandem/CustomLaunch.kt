package io.github.zahakj.tandem

import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * A game's own launch command, as in Pegasus: an `am start` line that starts the game in place of its emulator
 * (Edit game › Play › Custom launch), or a game that is nothing but such a line, a small `<name>.launch` file in a
 * system's folder (a game installed inside an app, like an Azahar title whose ROM is gone).
 *
 * The line is only read, never run: it is split into words (quotes group them) and turned into an intent by the same
 * reader Cocoon's players go through (CocoonPlatforms.parseAmStart), with no shell anywhere. It then goes through
 * [LaunchGuard] like a player from a platform file: activity flags only, never Tandem itself or its files, only the
 * game's own link as content, and Tandem asks once before it first starts a component it hasn't started this way.
 * Pure apart from reading a `.launch` file, so it is unit tested.
 */
object CustomLaunch {
    /** [LaunchSpec.origin] of a custom launch: counted as from a file ([LaunchGuard.fromFile]). */
    const val ORIGIN = "custom launch"

    /** A game file that is a launch line. */
    const val EXT = "launch"

    /** Lines longer than this aren't a launch command. */
    private const val MAX = 4096

    /** Why a line can't be a launch. */
    enum class Why { Empty, NoTarget, Shell, Tandem, TooLong, Unknown }

    sealed interface Parsed {
        data class Ok(val spec: LaunchSpec) : Parsed
        /** [word] is the part that wasn't understood, for [Why.Unknown]. */
        data class Bad(val why: Why, val word: String? = null) : Parsed
    }

    /** What a pasted line may start with and what may stand before the options: none of it changes the intent. */
    private val PREFIX = setOf("adb", "shell", "am", "start", "start-activity", "cmd", "activity")

    /** am's own options that don't change the intent, and how many words follow each. */
    private val IGNORED = mapOf("-W" to 0, "-S" to 0, "-R" to 1, "--user" to 1, "--display" to 1, "--windowingMode" to 1, "--activityType" to 1, "--task" to 1)

    /** Options the reader takes, and how many words follow each. */
    private val KNOWN = mapOf(
        "-n" to 1, "-a" to 1, "-d" to 1, "-t" to 1, "-c" to 1, "-f" to 1,
        "-e" to 2, "--es" to 2, "--esn" to 1, "--esa" to 2, "--ez" to 2, "--ei" to 2, "--el" to 2, "--ef" to 2, "--eu" to 2,
        "--activity-clear-task" to 0, "--activity-clear-top" to 0, "--activity-no-history" to 0, "--activity-single-top" to 0,
        "--activity-reorder-to-front" to 0, "--activity-new-task" to 0, "--activity-multiple-task" to 0,
    )

    /** Words a shell would treat as joining commands: a launch is one start, nothing else. */
    private val SHELL = setOf(";", "|", "||", "&", "&&", ">", ">>", "<", "2>", "2>&1")

    /**
     * [line] as a launch for [name]. [own] is Tandem's package, which a launch may never start. Without -n, an action
     * and data (`-a android.intent.action.VIEW -d https://…`) let Android pick the app.
     */
    fun parse(line: String, own: String, name: String = label()): Parsed {
        val text = line.trim()
        if (text.isEmpty()) return Parsed.Bad(Why.Empty)
        if (text.length > MAX) return Parsed.Bad(Why.TooLong)
        val words = CocoonPlatforms.tokenize(text.lines().filterNot { it.trimStart().startsWith("#") }.joinToString(" "))
        if (words.isEmpty()) return Parsed.Bad(Why.Empty)
        words.firstOrNull { it in SHELL || it.startsWith("`") || it.startsWith("$(") }?.let { return Parsed.Bad(Why.Shell, it) }
        var i = 0
        while (i < words.size && words[i] in PREFIX) i++
        val kept = ArrayList<String>()
        while (i < words.size) {
            val w = words[i]
            val skip = IGNORED[w]
            val take = KNOWN[w]
            when {
                skip != null -> i += skip
                take != null -> {
                    if (i + take >= words.size) return Parsed.Bad(Why.Unknown, w)
                    for (k in 0..take) kept += words[i + k]
                    i += take
                }
                else -> return Parsed.Bad(Why.Unknown, w)
            }
            i++
        }
        val component = kept.indices.firstOrNull { kept[it] == "-n" }?.let { kept[it + 1] }
        if (component != null) {
            val pkg = component.substringBefore('/')
            if (pkg.isBlank() || !component.contains('/') || component.substringAfter('/').isBlank()) return Parsed.Bad(Why.NoTarget)
            if (pkg == own) return Parsed.Bad(Why.Tandem)
        }
        val words2 = if (component != null) kept else {
            // No component: Android picks the app for an action with data, as "Open with" would.
            val hasAction = "-a" in kept
            val hasData = "-d" in kept
            if (!hasAction || !hasData) return Parsed.Bad(Why.NoTarget)
            listOf("-n", LaunchSpec.ANY_APP + "/" + LaunchSpec.ANY_APP) + kept
        }
        val spec = CocoonPlatforms.parseAmStart(name, words2, origin = ORIGIN) ?: return Parsed.Bad(Why.NoTarget)
        return Parsed.Ok(if (component == null) spec.copy(component = LaunchSpec.ANY_APP) else spec)
    }

    /** The launch [game] has: its own line (Edit game), else, for a `.launch` file, the line in the file. Null: none. */
    fun lineFor(game: Game): String? =
        game.meta.launch?.takeIf { it.isNotBlank() } ?: if (isLaunchFile(game.file)) fileText(game.file) else null

    fun isLaunchFile(file: File): Boolean = file.extension.equals(EXT, ignoreCase = true)

    /** [lineFor] read, or null when [game] has no launch of its own. */
    fun parsedFor(game: Game, own: String): Parsed? {
        if (game.platform.isApps) return null
        val line = lineFor(game) ?: return if (isLaunchFile(game.file)) Parsed.Bad(Why.Empty) else null
        return cache.getOrPut(line + "\u0000" + own) { parse(line, own) }
    }

    /** The spec [game] starts with when it has a launch of its own that reads; null otherwise. */
    fun specFor(game: Game, own: String = BuildConfig.APPLICATION_ID): LaunchSpec? = (parsedFor(game, own) as? Parsed.Ok)?.spec

    /** What a launch problem names when the line didn't read, so there is no app to name. */
    fun placeholder(): LaunchSpec = LaunchSpec(label(), LaunchSpec.ANY_APP, null, "none", emptyMap(), origin = ORIGIN)

    /** "Custom launch", as people read it. */
    fun label(): String = if (Tx.ready) Tx.s(R.string.menus_game_launch) else "Custom launch" // tx-ok: no resources (tests)

    /** Why [bad] can't start, in plain words. */
    fun explain(bad: Parsed.Bad): String = if (!Tx.ready) bad.why.name else when (bad.why) {
        Why.Empty -> Tx.s(R.string.menus_game_launch_bad_empty)
        Why.NoTarget -> Tx.s(R.string.menus_game_launch_bad_target)
        Why.Shell -> Tx.s(R.string.menus_game_launch_bad_shell, bad.word.orEmpty())
        Why.Tandem -> Tx.s(R.string.menus_game_launch_bad_tandem)
        Why.TooLong -> Tx.s(R.string.menus_game_launch_bad_long)
        Why.Unknown -> Tx.s(R.string.menus_game_launch_bad_word, bad.word.orEmpty())
    }

    private val cache = ConcurrentHashMap<String, Parsed>()
    private val files = ConcurrentHashMap<String, Pair<Long, String?>>()

    /** A `.launch` file's text (kept until the file changes); null when it can't be read or is too big. */
    private fun fileText(f: File): String? {
        val at = f.lastModified()
        files[f.path]?.takeIf { it.first == at }?.let { return it.second }
        val text = if (!f.isFile || f.length() > MAX) null else runCatching { f.readText().removePrefix("﻿") }.getOrNull()
        files[f.path] = at to text
        return text
    }

    /**
     * A file name for a game called [title] in a system folder: no path separators or characters Android's storage
     * refuses, no leading dot, at most 80 characters, ending in `.launch`. Null when nothing is left of the name.
     */
    fun fileName(title: String): String? {
        val clean = title.replace(Regex("""[\\/:*?"<>|\u0000-\u001f]"""), " ").replace(Regex("""\s+"""), " ").trim().trimStart('.').take(80).trim()
        return if (clean.isEmpty()) null else "$clean.$EXT"
    }
}
