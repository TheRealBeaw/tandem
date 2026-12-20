package io.github.zahakj.tandem.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.zahakj.tandem.PerfProfile
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.Executors

/** Settings for running games, Home-screen mode, the screensaver and privacy. Kept apart from the library settings. */
@Serializable
data class HomeSettings(
    /** Close the previous emulator when a different game starts. null means "on" (it needs Shizuku either way). */
    val closePrevious: Boolean? = null,
    /** Ask first when starting a game would close one still running (ui/CloseAsk.kt). Needs Shizuku to see them. */
    val askBeforeClosing: Boolean = true,
    /** Keep the original Basic opt-in. Only the matching external watcher gets a launch signal. */
    val wakeAynRamBasic: Boolean = false,
    val wakeAynRamPlus: Boolean = false,
    /** Package names pinned to the dock, in order. null until the user changes it, so a sensible default shows. */
    val dock: List<String>? = null,
    val showDock: Boolean = true,
    /** Minutes of no input before the screensaver; 0 = off. */
    val screensaverMinutes: Int = 0,
    /** Hidden games can only be revealed with L1 + R1 + Select, and the Settings toggle is ignored. */
    val privateMode: Boolean = false,
    /** Games still open are frozen a minute after the screen goes off, so the handheld can really sleep (SleepFreeze.kt). */
    val freezeAsleep: Boolean = true,
    /** Do Not Disturb while a game plays (Immersion.kt). Needs Do Not Disturb access, which Shizuku can grant. */
    val immersion: Boolean = true,
    /** In private mode, airplane mode goes on while a hidden game plays (Offline.kt). Needs Shizuku. */
    val offlineHidden: Boolean = false,
    /** With [offlineHidden], the handheld stays offline until the hidden game's app has closed, not just left (Offline.kt). */
    val offlineUntilClosed: Boolean = true,
    /** The performance mode, fan mode and refresh rate while any game plays, on an AYN device (Performance.kt). Null fields keep what is set. */
    val perf: PerfProfile = PerfProfile(),
    /**
     * The bottom screen while a game plays, for every system and game without a choice of its own: "art", "tandem",
     * "dark" (Screen off) or "off" (GameCompanion). null is game art; dual-screen emulators still get the screen.
     */
    val companion: String? = null,
    /** Minutes without a touch on the bottom screen before it goes dark while a game plays (ScreenOff.kt); 0 is never. */
    val companionOffAfter: Int = 0,
    /**
     * The apps on the companion's app row (CompanionShelf.kt), in order: the few the player picked. null until changed,
     * so a starting set shows (the browser and Discord, when installed).
     */
    val companionApps: List<String>? = null,
    /** The Deck (ui/DeckPanel.kt): how far the game's pointer goes for a finger's movement (1 = as far). */
    val deckSensitivity: Float = 1.5f,
    /** A click sound and a haptic tick for each key on the Deck. */
    val deckSounds: Boolean = true,
    val deckHaptics: Boolean = true,
    /** The keyboard the Deck opens with: DeckLayouts.FULL or GAME. */
    val deckLayout: String = "full",
)

/** One stretch of play: game key, start time (ms) and length in seconds. Short names keep the file small. */
@Serializable
data class PlaySession(val k: String, val s: Long, val d: Long) {
    val end: Long get() = s + d * 1000
}

/** RetroAchievements sign-in and which RetroAchievements game each Tandem game matched (0 = no match). */
@Serializable
data class RaAccount(
    val user: String = "",
    val key: String = "",
    val enabled: Boolean = false,
    val matches: Map<String, Int> = emptyMap(),
    /** The disc-hashing revision (RaDisc.REVISION) the matches were made with: older "no match"es of disc games are looked up again. */
    val discHashes: Int = 0,
)

/**
 * Play history, home settings and the RetroAchievements account, as JSON in the app's files folder, the same way
 * [Store] keeps the library: Compose state in memory, written atomically on a background thread.
 */
object HomeStore {
    private const val MAX_SESSIONS = 5000
    /** Two stints of the same game this close together (popping out to Tandem and back) count as one session. */
    private const val MERGE_GAP_MS = 5 * 60 * 1000L

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    private val writer = Executors.newSingleThreadExecutor()
    private var dir: File? = null

    var settings by mutableStateOf(HomeSettings())
        private set
    var sessions by mutableStateOf<List<PlaySession>>(emptyList())
        private set
    var ra by mutableStateOf(RaAccount())
        private set
    /** The RetroAchievements key is kept sealed in achievements.json ([SecretSeal]). */
    private val raSeal = SealedFields("achievements.json", setOf("key"))

    fun init(ctx: Context) {
        if (dir != null) return
        val d = ctx.applicationContext.filesDir
        dir = d
        reload()
    }

    /** Reads home.json, sessions.json and achievements.json again (after a restore). Blocking. */
    fun reload() {
        val d = dir ?: return
        val h = runCatching { json.decodeFromString<HomeSettings>(File(d, "home.json").readText()) }.getOrDefault(HomeSettings())
        val s = runCatching { json.decodeFromString<List<PlaySession>>(File(d, "sessions.json").readText()) }.getOrDefault(emptyList())
        val opened = runCatching { raSeal.open(File(d, "achievements.json").readText()) }.getOrNull()
        val r = opened?.let { runCatching { json.decodeFromString<RaAccount>(it.text) }.getOrNull() } ?: RaAccount()
        synchronized(this) { settings = h; sessions = s; ra = r }
        // A key from before it was sealed is sealed now, from what was just read.
        if (opened?.migrate == true) write("achievements.json") { raSeal.seal(json.encodeToString(r)) }
    }

    fun updateSettings(change: (HomeSettings) -> HomeSettings) {
        val snapshot = synchronized(this) { change(settings).also { settings = it } }
        write("home.json", json.encodeToString(snapshot))
    }

    fun updateRa(change: (RaAccount) -> RaAccount) {
        val snapshot = synchronized(this) { change(ra).also { ra = it } }
        write("achievements.json") { raSeal.seal(json.encodeToString(snapshot)) }
    }

    fun addSession(key: String, start: Long, seconds: Long) {
        val snapshot = synchronized(this) {
            val last = sessions.lastOrNull()
            val next = if (last != null && last.k == key && start - last.end in 0..MERGE_GAP_MS) {
                sessions.dropLast(1) + last.copy(d = last.d + seconds)
            } else {
                sessions + PlaySession(key, start, seconds)
            }
            next.takeLast(MAX_SESSIONS).also { sessions = it }
        }
        write("sessions.json", json.encodeToString(snapshot))
    }

    /**
     * Gives the sessions and the RetroAchievements match of the games in [moves] (old key to new) to their new keys:
     * discs that became one multi-disc game (Discs.kt). A match the new key already has stays.
     */
    fun rekey(moves: Map<String, String>) {
        if (moves.isEmpty()) return
        val snapshot = synchronized(this) {
            if (sessions.none { it.k in moves }) null
            else sessions.map { s -> moves[s.k]?.let { s.copy(k = it) } ?: s }.also { sessions = it }
        }
        if (snapshot != null) write("sessions.json", json.encodeToString(snapshot))
        if (ra.matches.keys.any { it in moves }) updateRa { r ->
            val kept = r.matches.filterKeys { it !in moves }.toMutableMap()
            for ((old, id) in r.matches) moves[old]?.let { kept.putIfAbsent(it, id) }
            r.copy(matches = kept)
        }
    }

    /** Forgets a game's sessions, when its play history is reset. */
    fun forgetGame(key: String) {
        val snapshot = synchronized(this) { sessions.filter { it.k != key }.also { sessions = it } }
        write("sessions.json", json.encodeToString(snapshot))
    }

    /**
     * Changes the play history by hand (Stats › Sessions): [change] gets every session, oldest first. Each game whose
     * sessions changed gets its play time, play count and last played worked out again ([PlayHistory.recompute]).
     * A game Tandem no longer keeps a record of (deleted without its stats) is left without one.
     */
    fun editSessions(change: (List<PlaySession>) -> List<PlaySession>) {
        val (before, after) = synchronized(this) {
            val old = sessions
            old to PlayHistory.ordered(change(PlayHistory.ordered(old))).takeLast(MAX_SESSIONS).also { sessions = it }
        }
        write("sessions.json", json.encodeToString(after))
        val keys = PlayHistory.changedKeys(before, after).filter { it in Store.meta }
        val old = before.groupBy { it.k }
        val now = after.groupBy { it.k }
        Store.updateAll(keys.associateWith { k -> { m: GameMeta -> PlayHistory.recompute(m, old[k].orEmpty(), now[k].orEmpty()) } })
    }

    private fun write(name: String, text: String) = write(name) { text }

    /** [text] is worked out on the writer thread (sealing a key is not for the main thread). */
    private fun write(name: String, text: () -> String) {
        val d = dir ?: return
        writer.execute {
            val file = File(d, name)
            val tmp = File(d, "$name.tmp")
            tmp.writeText(text())
            tmp.renameTo(file)
        }
    }
}
