package io.github.zahakj.tandem.data

import io.github.zahakj.tandem.Privacy

import android.content.Context
import android.os.Process
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.zahakj.tandem.BuildConfig
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** Which games a scrape covers. Hidden games are always left out. */
sealed interface ScrapeScope {
    data object All : ScrapeScope
    data class System(val platformId: String) : ScrapeScope
    data class Folder(val platformId: String, val folder: String) : ScrapeScope
    data class One(val key: String) : ScrapeScope
}

data class ScrapeOptions(
    val kinds: Set<MediaKind>,
    val metadata: Boolean,
    val mode: ScrapeMode,
    val region: Region,
    val languages: List<String>,
    val details: Set<MetaType> = MetaType.entries.toSet(),
    /** Sources to ask, in order. */
    val sources: List<ScrapeSource> = ScrapeSource.defaultOrder,
    /** The user agreed to download (or refresh) the LaunchBox database first. */
    val downloadLaunchBox: Boolean = false,
    /** A name to search by instead of the game's title (Find art › Search by another name…); one game's run only. */
    val searchName: String? = null,
) {
    /** The details this run looks for. */
    val types: Set<MetaType> get() = if (metadata) details else emptySet()

    /**
     * What this run fetches for a game with details [m], [has] telling which art it already has (from any frontend,
     * or put there by hand; a picture an older Tandem kept smaller counts as not had, so it comes back sharper). Art
     * and details are judged separately: a game with every picture but no description still gets its details. Locked
     * fields (what the user picked or edited) are left out. [missed]: kinds no source had for it lately
     * ([ScrapeMarks]), left out too unless this run redoes everything.
     */
    fun needs(m: GameMeta, has: (MediaKind) -> Boolean): Pair<List<MediaKind>, List<MetaType>> = needs(m, { false }, has)

    fun needs(m: GameMeta, missed: (MediaKind) -> Boolean, has: (MediaKind) -> Boolean): Pair<List<MediaKind>, List<MetaType>> {
        val locked = m.lockedFields
        val force = mode == ScrapeMode.Refresh
        return kinds.filter { k -> k.field !in locked && (force || (!has(k) && !missed(k))) } to
            types.filter { t -> t.fields.any { it !in locked } && (force || t.missing(m)) }
    }

    companion object {
        /**
         * The art every scrape fetches, whatever else is picked: what the library's layouts and a game's own screen
         * show. Find art and Scrape library both ask for these ([from]), so they get the same.
         */
        val CORE_KINDS = setOf(MediaKind.Box, MediaKind.Hero, MediaKind.Logo, MediaKind.Gameplay)

        /**
         * The options for a scrape from settings [s], shared by Scrape library and a game's Find art so both fetch
         * the same things: the core art plus any extras picked, and the details picked. [mode] is the setting's unless
         * given (Find art redoes its one game); [also] adds kinds (pictures an older Tandem kept smaller). What the
         * user picked or edited by hand (locked fields) is never replaced.
         */
        fun from(s: ScrapeSettings, mode: ScrapeMode? = null, also: Set<MediaKind> = emptySet(), sources: List<ScrapeSource> = s.active) =
            ScrapeOptions(
                s.kinds + CORE_KINDS + also, s.metadata, mode ?: s.mode, s.regionPref, s.languageChain,
                // Only the details a source being asked can give: the rest would count as missing on every run.
                s.details.filter { t -> sources.any { t in it.details } }.toSet(),
                sources = sources,
            )
    }
}

enum class RunState { Running, Paused, Done, Cancelled }

/** A cover (or other picture) that just arrived, for the live progress view. */
data class Found(val key: String, val title: String, val file: File)

/**
 * One scrape: what it covers and how far it got. The fields are Compose state, refreshed from the workers'
 * counters at most four times a second so a big run never floods the UI with recompositions.
 */
class ScrapeRun(val scope: ScrapeScope, val options: ScrapeOptions, val total: Int) {
    var state by mutableStateOf(RunState.Running)
    var done by mutableIntStateOf(0)
    var withArt by mutableIntStateOf(0)
    /** Games a source knew but whose downloads (or lookups) kept failing; another run may get them. */
    var failed by mutableIntStateOf(0)
    var withDetails by mutableIntStateOf(0)
    var upToDate by mutableIntStateOf(0)
    var bytes by mutableLongStateOf(0L)
    var current by mutableStateOf("")
    /** The source being asked right now ("LaunchBox", "libretro"…), for the progress card. */
    var source by mutableStateOf("")
    /** Seconds left at the recent pace, rounded so the label doesn't change every tick; null until there's a pace. */
    var eta by mutableStateOf<Int?>(null)
    /** True when the user paused it (rather than a game being in front). */
    var held by mutableStateOf(false)
    /** 0..1 while getting ready (downloading the LaunchBox database), else null. */
    var prep by mutableStateOf<Float?>(null)
    var recent by mutableStateOf<List<Found>>(emptyList())
    /** Keys of games nothing was found for. */
    var missed by mutableStateOf<List<String>>(emptyList())
    var notes by mutableStateOf<List<String>>(emptyList())
    /** Sources really asked about a game in this run (set up, and covering its system), by name, in order. */
    var asked by mutableStateOf<List<String>>(emptyList())
    /** The kinds of picture this run saved, for a one-game run's summary ("Found box art and hero"). */
    var gotKinds by mutableStateOf<Set<MediaKind>>(emptySet())
    val finished get() = state == RunState.Done || state == RunState.Cancelled
    val missedCount get() = missed.size
    /** Missed games no source knew at all (the rest of [missed] are [failed]). */
    val notFound get() = (missed.size - failed).coerceAtLeast(0)
}

/** Everything the chooser found for one game. */
data class Gallery(val byKind: Map<MediaKind, List<Candidate>>, val notes: List<String>)

/**
 * Scraping. Runs in its own scope so it keeps going when the user leaves the scrape screen, pauses while a game
 * is in front, and only ever touches the network after the user starts it.
 *
 * It runs on its own few low-priority threads rather than Dispatchers.IO: that pool is also where Coil loads the
 * library's art, and a scrape decoding big downloads there made covers (and everything waiting on them) stall.
 */
object Scraper {
    /** Most games worked on at once, whatever ScreenScraper's account allows. */
    private const val MAX_WORKERS = 4

    private val pool = ThreadPoolExecutor(MAX_WORKERS + 1, MAX_WORKERS + 1, 20, TimeUnit.SECONDS, LinkedBlockingQueue()) { r ->
        // Background priority (and the background CPU group): the screens' frames always come first.
        Thread({ Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND); r.run() }, "tandem-scrape").apply { isDaemon = true }
    }.apply { allowCoreThreadTimeOut(true) }.asCoroutineDispatcher()

    // Whatever slips past the run's own catches is logged, not left to crash the app.
    private val scope = CoroutineScope(SupervisorJob() + pool + kotlinx.coroutines.CoroutineExceptionHandler { _, e -> android.util.Log.e("Tandem", "Scrape failed", e) })
    private var job: Job? = null
    private var appContext: Context? = null

    var run by mutableStateOf<ScrapeRun?>(null)
        private set

    /** True while Tandem is in the background (a game is running): workers wait before their next step. */
    val backgrounded = MutableStateFlow(false)

    /** True while the user has paused the run. */
    private val held = MutableStateFlow(false)

    /** Workers wait while this is true. */
    private val blocked = combine(backgrounded, held) { a, b -> a || b }.stateIn(scope, SharingStarted.Eagerly, false)

    val running get() = run?.finished == false

    fun init(ctx: Context) { appContext = ctx.applicationContext; ScrapeMarks.init(ctx.filesDir) }

    /** True on a metered connection (mobile data, a hotspot). */
    fun metered(): Boolean = appContext?.let { LaunchBoxDb.metered(it) } == true

    /** Games a scope covers, never including hidden ones. */
    fun gamesIn(scope: ScrapeScope): List<Game> {
        val all = Libraries.games
        val picked = when (scope) {
            ScrapeScope.All -> all
            is ScrapeScope.System -> all.filter { it.platform.id == scope.platformId }
            is ScrapeScope.Folder -> all.filter { it.platform.id == scope.platformId && it.group == scope.folder }
            is ScrapeScope.One -> all.filter { it.key == scope.key }
        }
        return picked.filter { !Privacy.isHidden(it) }
    }

    /** Options for a scrape from the user's settings: see [ScrapeOptions.from]. */
    fun options(mode: ScrapeMode? = null, also: Set<MediaKind> = emptySet()): ScrapeOptions =
        ScrapeOptions.from(ScrapeConfig.settings, mode, also)

    /**
     * What [g] would get from a run with [o]: the art kinds and details it lacks (Media.has, sharper art too), less
     * the kinds no source had for it lately.
     */
    fun needsOf(g: Game, o: ScrapeOptions): Pair<List<MediaKind>, List<MetaType>> =
        o.needs(g.meta, { k -> ScrapeMarks.missed(g.key, k) }) { k -> Media.has(g, k) && !Media.shrunk(g, k) }

    /**
     * Why LaunchBox can't be used for [scope] yet: null when it's ready (or off), else what's missing. The scrape
     * screen asks before downloading (it's about 100 MB).
     */
    fun launchBoxNeeds(scope: ScrapeScope, options: ScrapeOptions): Set<String>? {
        if (ScrapeSource.LaunchBox !in options.sources) return null
        val wanted = gamesIn(scope).mapNotNull { ScrapeSystems.launchBox(it) }.toSet()
        if (wanted.isEmpty()) return null
        return wanted.takeIf { LaunchBoxDb.missing(it) }
    }

    /** Starts a scrape. Returns false when one is already running or there is nothing to do. */
    fun start(scrapeScope: ScrapeScope, options: ScrapeOptions): Boolean {
        if (running) return false
        if (io.github.zahakj.tandem.NetGate.closed) return false
        val ctx = appContext ?: return false
        val games = gamesIn(scrapeScope)
        if (games.isEmpty()) return false
        val r = ScrapeRun(scrapeScope, options, games.size)
        held.value = false
        run = r
        job = scope.launch {
            try {
                execute(ctx, r, games)
            } catch (e: Throwable) {
                rethrowCancel(e)
                android.util.Log.w("Tandem", "Scrape stopped", e)
                withContext(Dispatchers.Main) { r.notes = r.notes + Tx.s(R.string.scrape_note_stopped_early); r.state = RunState.Done }
            }
        }
        return true
    }

    fun cancel() {
        val r = run ?: return
        if (r.finished) return
        job?.cancel()
        held.value = false
        r.state = RunState.Cancelled
    }

    /** Pauses or resumes the run (the games being worked on finish first). */
    fun togglePause() {
        val r = run ?: return
        if (r.finished) return
        val hold = !held.value
        held.value = hold
        r.held = hold
        r.state = if (hold || backgrounded.value) RunState.Paused else RunState.Running
    }

    /** Forgets a finished run (back to the setup view). */
    fun dismiss() { if (run?.finished == true) run = null }

    /** What was found is saved at least this often, or as soon as this many games have something. */
    private const val FLUSH_MS = 5_000L
    private const val FLUSH_GAMES = 20

    // -----------------------------------------------------------------------------------------------------------

    /** Counters the workers update; copied into the [ScrapeRun] by a ticker. */
    private class Progress {
        val done = AtomicInteger()
        val withArt = AtomicInteger()
        val failed = AtomicInteger()
        val withDetails = AtomicInteger()
        val upToDate = AtomicInteger()
        val bytes = AtomicLong()
        @Volatile var current = ""
        @Volatile var source = ""
        @Volatile var prep: Float? = null
        val recent = ConcurrentLinkedQueue<Found>()
        val missed = ConcurrentLinkedQueue<String>()
        val notes = ConcurrentLinkedQueue<String>()
        val asked = java.util.concurrent.CopyOnWriteArraySet<ScrapeSource>()
        val gotKinds = java.util.concurrent.ConcurrentHashMap.newKeySet<MediaKind>()
        val pending = ConcurrentHashMap<String, (GameMeta) -> GameMeta>()
        /** Bumped whenever one of the lists changes, so the UI copies them only then. */
        val listVersion = AtomicInteger()
        var publishedVersion = -1
        /** (time, games done) over the last minute or so, for the time left. Main thread only. */
        val pace = ArrayDeque<Pair<Long, Int>>()

        fun note(text: String) { if (text !in notes) { notes += text; listVersion.incrementAndGet() } }
        fun found(f: Found) { recent += f; while (recent.size > 40) recent.poll(); listVersion.incrementAndGet() }
        fun miss(key: String) { missed += key; listVersion.incrementAndGet() }
    }

    private suspend fun execute(ctx: Context, r: ScrapeRun, games: List<Game>) {
        val p = Progress()
        val cfg = ScrapeConfig.settings
        val o = r.options
        val libretro = Libretro(ctx.cacheDir, o.languages)

        coroutineScope {
            // Copy progress to the UI four times a second, and save what was found in batches: each change to the
            // library's details makes every screen showing games look again, so never once per game.
            val ticker = launch(Dispatchers.Main) {
                var lastFlush = SystemClock.uptimeMillis()
                while (isActive) {
                    publish(p, r)
                    val now = SystemClock.uptimeMillis()
                    val due = p.pending.size >= FLUSH_GAMES || now - lastFlush >= FLUSH_MS || blocked.value
                    if (due && p.pending.isNotEmpty()) { flush(p); lastFlush = now }
                    delay(250)
                }
            }
            try {
                val src = o.sources
                var ss: ScreenScraper? = null
                var ssThreads = 1
                if (ScrapeSource.ScreenScraper in src && cfg.hasScreenScraper) {
                    p.current = Tx.s(R.string.scrape_now_ss_sign_in)
                    try {
                        val s = ScreenScraper(cfg)
                        ssThreads = runInterruptible { s.signIn() }
                        ss = s
                        ScrapeConfig.update { it.copy(ssVerifiedUser = it.ssUser, ssThreads = ssThreads) }
                    } catch (e: SourceDown) {
                        p.note(e.message ?: Tx.s(R.string.scrape_note_ss_unavailable))
                    } catch (e: Throwable) { rethrowCancel(e)
                        p.note(Tx.s(R.string.scrape_note_ss_unreachable))
                    }
                }
                var igdb: Igdb? = null
                if (ScrapeSource.Igdb in src && cfg.hasIgdb) {
                    p.current = Tx.s(R.string.scrape_now_igdb_sign_in)
                    try {
                        igdb = Igdb(cfg.igdbClientId, cfg.igdbSecret).also { runInterruptible { it.signIn() } }
                    } catch (e: SourceDown) {
                        p.note(e.message ?: Tx.s(R.string.scrape_note_igdb_unavailable))
                    } catch (e: Throwable) { rethrowCancel(e)
                        p.note(Tx.s(R.string.scrape_note_igdb_unreachable))
                    }
                }
                val launchBox = prepareLaunchBox(ctx, r, p, games)
                if (o.types.isNotEmpty() && src.none { s -> o.types.any { it in s.details } }) {
                    p.note(Tx.s(R.string.scrape_note_details_need))
                }
                val sources = RunSources(
                    order = src, options = o, libretro = libretro, ss = ss, ssThreads = ssThreads, launchBox = launchBox,
                    iidb = if (ScrapeSource.Iidb in src) runCatching { IidbKey.client() }.getOrElse {
                        p.note(Tx.s(R.string.scrape_iidb_key_error))
                        null
                    } else null,
                    igdb = igdb, sgdb = if (ScrapeSource.SteamGridDb in src && cfg.hasSteamGridDb) SteamGridDb(cfg.sgdbKey) else null,
                    hltb = if (ScrapeSource.Hltb in src) Hltb() else null, note = p::note,
                )
                val w = Worker(p, o, sources)

                // A few games at once: enough to hide network latency, few enough to stay gentle on the device.
                eachGame(games, maxOf(3, ssThreads).coerceAtMost(MAX_WORKERS), before = { waitIfBackgrounded(r) },
                    failed = { g, e -> gameFailed(g, e); p.failed.incrementAndGet(); p.miss(g.key) },
                    after = { p.done.incrementAndGet() },
                ) { g -> w.process(g) }
                p.current = ""
                p.source = ""
                withContext(Dispatchers.Main) { flush(p); publish(p, r); r.state = RunState.Done }
            } catch (e: CancellationException) {
                withContext(kotlinx.coroutines.NonCancellable + Dispatchers.Main) { flush(p); publish(p, r); r.state = RunState.Cancelled }
                throw e
            } finally {
                ticker.cancel()
            }
        }
    }

    /**
     * Gets the LaunchBox database ready and looks every game of the run up in it (on the device, no network).
     * Downloads it first when the user agreed to, or refreshes a month-old copy when on Wi-Fi.
     */
    private suspend fun prepareLaunchBox(ctx: Context, r: ScrapeRun, p: Progress, games: List<Game>): Map<String, LbGame> {
        if (ScrapeSource.LaunchBox !in r.options.sources) return emptyMap()
        val wanted = games.mapNotNull { ScrapeSystems.launchBox(it) }.toSet()
        if (wanted.isEmpty()) return emptyMap()
        val info = LaunchBoxDb.info
        val refresh = info != null && info.stale && !LaunchBoxDb.metered(ctx)
        if (r.options.downloadLaunchBox || refresh) {
            p.current = Tx.s(if (info == null) R.string.scrape_now_lb_downloading else R.string.scrape_now_lb_refreshing)
            try {
                runInterruptible {
                    LaunchBoxDb.download(LaunchBoxDb.wantedPlatforms() + wanted) { f ->
                        p.current = Tx.s(R.string.scrape_now_lb_progress, (f * 100).toInt())
                        p.prep = f
                    }
                }
            } catch (e: Throwable) {
                rethrowCancel(e)
                if (e is java.io.InterruptedIOException) throw CancellationException("cancelled")
                android.util.Log.w("Tandem", "LaunchBox download failed", e)
                p.note(Tx.s(when {
                    !LaunchBoxDb.online(ctx) -> R.string.scrape_note_lb_offline
                    LaunchBoxDb.info == null -> R.string.scrape_note_lb_failed
                    else -> R.string.scrape_note_lb_refresh_failed
                }))
            } finally {
                p.prep = null
            }
        }
        val index = LaunchBoxDb.index()
        if (index == null) {
            p.note(Tx.s(R.string.scrape_note_lb_needs))
            return emptyMap()
        }
        if (wanted.any { !index.has(it) } && LaunchBoxDb.info?.platforms?.containsAll(wanted) != true) {
            p.note(Tx.s(R.string.scrape_note_lb_missing_systems))
        }
        p.current = Tx.s(R.string.scrape_now_lb_looking)
        return try {
            runInterruptible { index.find(RunSources.launchBoxQueries(games, r.options.searchName)) }
        } catch (e: Throwable) {
            rethrowCancel(e)
            android.util.Log.w("Tandem", "LaunchBox lookup failed", e)
            p.note(Tx.s(R.string.scrape_note_lb_unreadable))
            emptyMap()
        }
    }

    private suspend fun waitIfBackgrounded(r: ScrapeRun) {
        if (!blocked.value) return
        withContext(Dispatchers.Main) { if (r.state == RunState.Running) r.state = RunState.Paused }
        blocked.first { !it }
        withContext(Dispatchers.Main) { if (r.state == RunState.Paused) r.state = RunState.Running }
    }

    /** Logs why one game's scrape went wrong; the run goes on with the next. */
    private fun gameFailed(g: Game, e: Throwable) {
        android.util.Log.w("Tandem", "Scrape of ${io.github.zahakj.tandem.LogSafe.game(g.key)} failed", e)
        // Whatever it held is garbage now: give the memory back before the next big picture.
        if (e is OutOfMemoryError) System.gc()
    }

    private fun publish(p: Progress, r: ScrapeRun) {
        r.done = p.done.get(); r.withArt = p.withArt.get(); r.withDetails = p.withDetails.get(); r.failed = p.failed.get()
        r.upToDate = p.upToDate.get(); r.bytes = p.bytes.get(); r.current = p.current; r.source = p.source; r.prep = p.prep
        r.eta = eta(p, r)
        val v = p.listVersion.get()
        if (v != p.publishedVersion) {
            p.publishedVersion = v
            r.recent = p.recent.toList().reversed()
            r.missed = p.missed.toList()
            r.notes = p.notes.toList()
        }
        if (r.asked.size != p.asked.size) r.asked = p.asked.sortedBy { r.options.sources.indexOf(it) }.map { it.label }
        if (r.gotKinds.size != p.gotKinds.size) r.gotKinds = p.gotKinds.toSet()
    }

    /** Seconds left at the pace of the last minute, rounded; null while paused or before there's a pace. */
    private fun eta(p: Progress, r: ScrapeRun): Int? {
        val now = SystemClock.uptimeMillis()
        val done = p.done.get()
        if (r.state != RunState.Running || p.prep != null) { p.pace.clear(); return null }
        if (p.pace.lastOrNull()?.second != done) p.pace.addLast(now to done)
        while (p.pace.size > 2 && now - p.pace.first().first > 60_000) p.pace.removeFirst()
        val (t0, d0) = p.pace.firstOrNull() ?: return null
        val left = r.total - done
        if (left <= 0) return null
        if (done - d0 < 2) return r.eta
        val secs = ((now - t0) / 1000.0 / (done - d0) * left).toInt()
        // Coarser as it grows: 5 s steps under two minutes, then whole minutes.
        return if (secs < 120) (secs + 4) / 5 * 5 else (secs + 59) / 60 * 60
    }

    private fun flush(p: Progress) {
        if (p.pending.isEmpty()) return
        val batch = HashMap(p.pending)
        batch.keys.forEach { p.pending.remove(it) }
        Store.updateAll(batch)
    }

    /**
     * Scrapes single games. Shared by every worker coroutine of a run. Sources are asked in the user's order, each
     * only for what the ones before couldn't fill, and each at most once per game.
     */
    private class Worker(val p: Progress, val o: ScrapeOptions, val sources: RunSources) {
        /** Only a debug build says why it chose a picture: the trace carries the titles of the player's games. */
        private val trace: ScrapeTrace = if (BuildConfig.DEBUG) LogcatScrapeTrace else NoScrapeTrace

        init {
            trace.line("run: region ${o.region.code}, pictures from ${RegionChain.of(o.region).codes}, text languages ${o.languages}, sources ${sources.order.map { it.name }}")
        }

        suspend fun process(g: Game) {
            val m = g.meta
            // Checked again here: the user may have hidden it after the run started.
            if (m.hidden || Privacy.isHidden(g)) return
            p.current = g.title
            val force = o.mode == ScrapeMode.Refresh
            val (kinds, types) = needsOf(g, o)
            // Pictures fetched again only to be sharper: marked as checked afterwards, however it went.
            val resharpen = kinds.filter { Media.shrunk(g, it) }
            val clip = appContext?.takeIf { Store.settings.look.gameSoundbites && ScrapeSource.Iidb in sources.order &&
                sources.covers(ScrapeSource.Iidb, g) }?.let { SoundbiteCache.file(it, g.key) }
            val miss = clip?.let { SoundbiteCache.missFile(it, sources.nameOf(g), g.platform.title, o.region) }
            val needClip = clip != null && miss != null && SoundbiteCache.needsDownload(clip, miss, force)
            if (kinds.isEmpty() && types.isEmpty() && !needClip) { p.upToDate.incrementAndGet(); return }

            val hits = HashMap<ScrapeSource, Hit?>()
            suspend fun hit(s: ScrapeSource): Hit? {
                if (s in hits) return hits[s]
                waitWhileBackgrounded()
                if (s != ScrapeSource.Hltb && sources.covers(s, g)) p.asked += s
                p.source = s.label
                return sources.lookup(s, g, kinds, needClip).also { hits[s] = it }
            }

            // Details: each field from the first source that has it.
            var details = Details()
            val filled = HashSet<MetaType>()
            for (s in sources.order) {
                val want = types.filter { it !in filled && it in s.details }
                if (want.isEmpty()) continue
                val h = hit(s) ?: continue
                for (t in want) if (h.details.has(t)) { details = details.with(t, h.details); filled += t; trace.line("${g.title}: ${t.name} from ${s.name}") }
                if (filled.size == types.size) break
            }

            // Pictures and clips: the first source with one that downloads.
            val saved = HashMap<MediaKind, File>()
            var boxUrl: String? = null
            var offered = false
            val offeredKinds = HashSet<MediaKind>()
            for (k in kinds) {
                val search = ArtSearch(
                    sources.orderFor(k, g),
                    offer = { s -> hit(s)?.media?.invoke(k).orEmpty() },
                    fetch = { s, art ->
                        p.source = s.label
                        download(g, k, art.url, s.name)?.also { if (k == MediaKind.Box) boxUrl = art.url }
                    },
                    trace = trace,
                    label = "${k.name} \"${g.title}\"",
                    preferred = sources.promoted(k, g),
                )
                search.run()?.let { saved[k] = it.file }
                if (search.offered) { offered = true; offeredKinds += k }
                when {
                    k in saved -> ScrapeMarks.found(g.key, k)
                    k !in offeredKinds -> ScrapeMarks.miss(g.key, k)
                }
            }
            resharpen.forEach { ScrapeMarks.check(g.key, it) }

            val savedClip = if (needClip) {
                val result = hit(ScrapeSource.Iidb)
                if (result?.soundbiteMissing == true) SoundbiteCache.rememberMiss(miss)
                val urls = result?.soundbites.orEmpty()
                if (urls.isNotEmpty()) {
                    // Once iiDB offers a clip, ordinary scrapes should retry even if the download fails.
                    miss.delete()
                    offered = true
                }
                urls.take(2).any { url ->
                    waitWhileBackgrounded()
                    try {
                        runInterruptible {
                            p.bytes.addAndGet(SoundbiteCache.download(clip, url).toLong())
                        }
                        true
                    } catch (e: Throwable) {
                        rethrowCancel(e)
                        false
                    }
                }
            } else false

            if (saved.isNotEmpty() || filled.isNotEmpty()) {
                val paths = saved.mapValues { it.value.path }
                val d = details
                val types2 = filled.toSet()
                val cover = boxUrl
                val prev = p.pending[g.key]
                p.pending[g.key] = { meta -> apply(prev?.invoke(meta) ?: meta, paths, d, types2, force, cover) }
            }
            if (saved.isNotEmpty() || savedClip) {
                p.gotKinds.addAll(saved.keys)
                p.withArt.incrementAndGet()
                val shown = saved[MediaKind.Box] ?: saved.entries.firstOrNull { it.key != MediaKind.Video }?.value
                if (shown != null) p.found(Found(g.key, g.title, shown))
                io.github.zahakj.tandem.ui.Sounds.found()
            }
            if (filled.isNotEmpty()) p.withDetails.incrementAndGet()
            if (saved.isEmpty() && filled.isEmpty() && !savedClip) {
                // A source had pictures but none would download: a failure (worth another try), not just a miss.
                if (offered) p.failed.incrementAndGet()
                p.miss(g.key)
            }
        }

        private suspend fun download(g: Game, k: MediaKind, url: String, source: String? = null): File? = try {
            runInterruptible {
                if (k == MediaKind.Video) {
                    // Straight to a file: four workers each holding a 24 MB clip in memory (and a copy of it) is most
                    // of a small heap.
                    val part = File(Media.dirFor(g, k), ".${g.stem}.${System.nanoTime()}.download")
                    try {
                        p.bytes.addAndGet(Net.toFile(url, part, 24 shl 20))
                        Media.saveClip(g, part, source)
                    } finally {
                        part.delete()
                    }
                } else {
                    val data = Net.bytes(url, maxBytes = 16 shl 20)
                    p.bytes.addAndGet(data.size.toLong())
                    Media.save(g, k, data, source)
                }
            }
        } catch (e: Throwable) { rethrowCancel(e)
            null
        }

        private suspend fun waitWhileBackgrounded() { if (blocked.value) blocked.first { !it } }
    }

    /**
     * Merges scraped results into a game's data. Locked fields are kept. Without [force] only empty fields are filled.
     * [boxUrl] is where a new box picture came from; only a credential-free address is kept ([CoverUrl.safe]).
     */
    fun apply(
        m: GameMeta, media: Map<MediaKind, String>, d: Details?, types: Set<MetaType>,
        force: Boolean, boxUrl: String? = null,
    ): GameMeta {
        val locked = m.lockedFields
        var out = m
        for ((k, path) in media) if (k.field !in locked) {
            out = k.set(out, path)
            if (k == MediaKind.Box) out = out.copy(coverUrl = CoverUrl.safe(boxUrl))
        }
        if (d != null) {
            fun <T> pick(field: String, current: T?, new: T?): T? =
                if (field in locked || new == null || (!force && current != null)) current else new
            for (t in types) out = when (t) {
                MetaType.Name -> out.copy(title = pick(MetaField.TITLE, out.title, d.name))
                MetaType.Description -> out.copy(description = pick(MetaField.DESCRIPTION, out.description, d.description))
                MetaType.Genres -> out.copy(genres = pick(MetaField.GENRES, out.genres.ifEmpty { null }, d.genres.ifEmpty { null }).orEmpty())
                MetaType.Credits -> out.copy(
                    developer = pick(MetaField.DEVELOPER, out.developer, d.developer),
                    publisher = pick(MetaField.PUBLISHER, out.publisher, d.publisher),
                )
                MetaType.Year -> out.copy(year = pick(MetaField.YEAR, out.year, d.year))
                MetaType.Players -> out.copy(players = pick(MetaField.PLAYERS, out.players, d.players))
                MetaType.Rating -> out.copy(rating = pick(MetaField.RATING, out.rating, d.rating))
                MetaType.TimeToBeat -> out.copy(timeToBeat = pick(MetaField.TIME, out.timeToBeat, d.time?.takeIf { it.any }))
            }
        }
        return out
    }

    // -----------------------------------------------------------------------------------------------------------
    // Per-game artwork chooser

    /** Every candidate picture from every configured source, for the art chooser. Never for hidden games. */
    suspend fun gallery(game: Game, name: String? = null): Gallery = try {
        galleryOf(game, name)
    } catch (e: Throwable) {
        // Find art is often opened while a library scrape runs: whatever goes wrong shows as no pictures, never a crash.
        rethrowCancel(e)
        android.util.Log.w("Tandem", "Find art failed", e)
        Gallery(emptyMap(), emptyList())
    }

    private suspend fun galleryOf(game: Game, name: String?): Gallery = withContext(Dispatchers.IO) {
        val title = name?.takeIf { it.isNotBlank() } ?: game.title
        if (Privacy.isHidden(game)) return@withContext Gallery(emptyMap(), listOf(Tx.s(R.string.scrape_hidden_never_sent)))
        if (io.github.zahakj.tandem.NetGate.closed) return@withContext Gallery(emptyMap(), listOf(OFFLINE_NOTE))
        val ctx = appContext ?: return@withContext Gallery(emptyMap(), emptyList())
        val cfg = ScrapeConfig.settings
        val notes = mutableListOf<String>()
        val out = HashMap<MediaKind, MutableList<Candidate>>()
        val kinds = listOf(MediaKind.Box, MediaKind.Hero, MediaKind.Logo)
        val on = cfg.active
        if (ScrapeSource.LaunchBox in on) {
            // On the device: no network.
            val lb = runCatching { runInterruptible { LaunchBoxDb.index()?.find(RunSources.launchBoxQueries(listOf(game), name))?.get(game.key) } }.getOrNull()
            if (lb != null) kinds.forEach { k ->
                out.getOrPut(k) { mutableListOf() } += lb.ranked(k, cfg.regionPref).take(8).map { Candidate(k, "LaunchBox", it.url, it.url, it.region, it.rank) }
            }
        }
        if (ScrapeSource.Igdb in on) {
            try {
                val g = runInterruptible { Igdb(cfg.igdbClientId, cfg.igdbSecret).let { it.search(title, it.platformsFor(game)) } }
                if (g != null) {
                    g.cover?.let { out.getOrPut(MediaKind.Box) { mutableListOf() } += Candidate(MediaKind.Box, "IGDB", IgdbGame.image(it, IgdbGame.COVER), IgdbGame.image(it, "cover_big")) }
                    (g.artworks + g.screenshots).take(8).forEach {
                        out.getOrPut(MediaKind.Hero) { mutableListOf() } += Candidate(MediaKind.Hero, "IGDB", IgdbGame.image(it, "1080p"), IgdbGame.image(it, "screenshot_med"))
                    }
                }
            } catch (e: SourceDown) {
                notes += e.message.orEmpty()
            } catch (e: Throwable) { rethrowCancel(e)
                notes += Tx.s(R.string.scrape_note_igdb_short)
            }
        }
        if (ScrapeSource.ScreenScraper in on) {
            try {
                val info = runInterruptible { ScreenScraper(cfg).lookup(game, if (ScrapeSystems.screenScraper(game) != null) Hashes.of(game.file) else null, cfg.languageChain, cfg.regionPref, title) }
                if (info != null) kinds.forEach { k -> out.getOrPut(k) { mutableListOf() } += ScreenScraper.candidates(info, k, cfg.regionPref) }
            } catch (e: SourceDown) {
                notes += e.message.orEmpty()
            } catch (e: Throwable) { rethrowCancel(e)
                notes += Tx.s(R.string.scrape_note_ss_short)
            }
        }
        val lr = Libretro(ctx.cacheDir, cfg.languageChain)
        if (ScrapeSource.Libretro in on) runCatching {
            out.getOrPut(MediaKind.Box) { mutableListOf() } += runInterruptible { lr.candidates(game, MediaKind.Box, cfg.regionPref) }
            out.getOrPut(MediaKind.Hero) { mutableListOf() } += runInterruptible {
                lr.candidates(game, MediaKind.Title, cfg.regionPref).take(2) + lr.candidates(game, MediaKind.Gameplay, cfg.regionPref).take(2)
            }.map { it.copy(kind = MediaKind.Hero) }
        }
        if (ScrapeSource.SteamGridDb in on) {
            try {
                val sg = SteamGridDb(cfg.sgdbKey)
                val id = runInterruptible { sg.find(title)?.first }
                if (id != null) kinds.forEach { k -> out.getOrPut(k) { mutableListOf() } += runInterruptible { sg.candidates(id, k, cfg.languageChain, ScrapeSystems.portraitBox(game.systemIds)) } }
            } catch (e: SourceDown) {
                notes += e.message.orEmpty()
            } catch (e: Throwable) { rethrowCancel(e)
                notes += Tx.s(R.string.scrape_note_sgdb_short)
            }
        }
        if (ScrapeSource.Iidb in on) {
            try {
                val art = runInterruptible { IidbKey.client()?.artwork(title, game.platform.title, cfg.regionPref, kinds) }
                art.orEmpty().forEach { (kind, urls) ->
                    out.getOrPut(kind) { mutableListOf() } += urls.map { Candidate(kind, "iiDB", it, it) }
                }
            } catch (e: Throwable) {
                rethrowCancel(e)
                notes += (e as? SourceDown)?.message ?: Tx.s(R.string.scrape_iidb_unavailable)
            }
        }
        val chain = RegionChain.of(cfg.regionPref)
        Gallery(out.mapValues { (_, v) -> Candidate.ordered(v.distinctBy { it.url }, chain) }, notes)
    }

    /** Downloads a chosen candidate, saves it and locks that picture so later scrapes keep it. */
    suspend fun use(game: Game, c: Candidate): Boolean = withContext(Dispatchers.IO) {
        if (Privacy.isHidden(game)) return@withContext false
        val file = try {
            runInterruptible { Media.save(game, c.kind, Net.bytes(c.url), c.source) }
        } catch (e: Throwable) { rethrowCancel(e)
            null
        } ?: return@withContext false
        setArt(game, c.kind, file.path, c.url)
        true
    }

    /** Saves a picture the user picked on the device as [kind] for [game], locked. */
    suspend fun useLocal(game: Game, kind: MediaKind, data: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val file = Media.saveLocal(game, kind, data) ?: return@withContext false
        setArt(game, kind, file.path)
        true
    }

    /** [url] is where the picture came from (null from the device); a new box keeps it as the cover address, if safe. */
    private fun setArt(game: Game, kind: MediaKind, path: String, url: String? = null) =
        Store.update(game.key) { m ->
            kind.set(m, path).copy(lockedFields = m.lockedFields + kind.field)
                .let { if (kind == MediaKind.Box) it.copy(coverUrl = CoverUrl.safe(url)) else it }
        }

    /** Goes back to whatever art the game had before (the folder art), unlocking it. */
    fun resetArt(game: Game, kind: MediaKind) =
        Store.update(game.key) { m ->
            kind.set(m, null).copy(lockedFields = m.lockedFields - kind.field)
                .let { if (kind == MediaKind.Box) it.copy(coverUrl = null) else it }
        }

    // -----------------------------------------------------------------------------------------------------------

    /** Size of everything Tandem downloaded. Reads the disk: call off the main thread. */
    fun downloadedSize(): Pair<Int, Long> = Media.downloaded().let { files -> files.size to files.sumOf { it.length() } }

    /**
     * Deletes Tandem's downloads. Pictures the user chose by hand (locked) stay. Game data pointing at deleted
     * files is cleared so the folder art shows again. Call off the main thread.
     */
    fun clearDownloaded(): Pair<Int, Long> {
        val keep = Store.meta.values.flatMap { m -> MediaKind.entries.filter { it.field in m.lockedFields }.mapNotNull { it.get(m) } + listOfNotNull(m.topArt, m.bottomArt) }.toSet()
        val result = Media.clear(keep)
        val changes = Store.meta.filter { (_, m) -> MediaKind.entries.any { k -> k.get(m)?.let { !File(it).isFile } == true } }
            .mapValues { { m: GameMeta -> MediaKind.entries.fold(m) { acc, k -> if (k.get(acc)?.let { !File(it).isFile } == true) k.set(acc, null) else acc } } }
        Store.updateAll(changes)
        // System art went with the rest: its folders (and their credits) go once no picture is left in them.
        File(io.github.zahakj.tandem.Library.romsDir, SystemArt.ROOT).listFiles().orEmpty().filter { d ->
            d.isDirectory && d.listFiles().orEmpty().none { WebOption.ofFile(it.name) != null }
        }.forEach { it.deleteRecursively() }
        SystemArtFetch.forget()
        return result
    }
}

/** Lets cancellation through when catching everything else. */
/** What a scrape or artwork search says in private mode. */
val OFFLINE_NOTE: String get() = Tx.s(R.string.scrape_offline)

internal fun rethrowCancel(e: Throwable) { if (e is CancellationException) throw e }

/**
 * Works through [items] with [workers] coroutines at once. One item going wrong (a source's odd answer, a picture too
 * big for memory) is passed to [failed] and the rest go on: never the end of the run, or of the app. Cancellation
 * still stops everything.
 */
internal suspend fun <T> eachGame(
    items: List<T>, workers: Int,
    before: suspend (T) -> Unit = {}, failed: (T, Throwable) -> Unit, after: (T) -> Unit = {},
    process: suspend (T) -> Unit,
) {
    val queue = Channel<T>(Channel.UNLIMITED)
    items.forEach { queue.trySend(it) }
    queue.close()
    coroutineScope {
        repeat(workers.coerceAtLeast(1)) {
            launch {
                for (item in queue) {
                    before(item)
                    ensureActive()
                    try { process(item) } catch (e: Throwable) { rethrowCancel(e); runCatching { failed(item, e) } }
                    after(item)
                }
            }
        }
    }
}
