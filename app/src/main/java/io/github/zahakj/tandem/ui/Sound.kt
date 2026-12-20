package io.github.zahakj.tandem.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.zahakj.tandem.Library
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.audio.FocusHold
import io.github.zahakj.tandem.audio.PendingPlays
import io.github.zahakj.tandem.audio.Sfx
import io.github.zahakj.tandem.audio.SfxSynth
import io.github.zahakj.tandem.audio.SoundPack
import io.github.zahakj.tandem.audio.Tracks
import io.github.zahakj.tandem.data.Store
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.pow
import kotlin.random.Random

/**
 * UI sounds. They are synthesized in code (see [SfxSynth]) the first time they are needed, cached as tiny WAV files
 * at the device's own sample rate, and played through a [SoundPool], which mixes them on Android's fast audio path
 * (well under 20 ms) without allocating per sound.
 *
 * Only the chosen pack is kept loaded. Pip's voice is made in the background on first use.
 */
object Sounds {
    private const val VERSION = 5
    @Volatile private var pool: SoundPool? = null
    private var dir: File? = null
    private var rate = 48000
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "tandem-sfx").apply { priority = Thread.MIN_PRIORITY } }
    private val main = Handler(Looper.getMainLooper())

    /**
     * SoundPool starts a sound on the thread that asks for it, and that takes 4 to 5 ms on the Thor (60 ms or more
     * when its audio track starts again after a quiet moment): long enough to drop a frame on every D-pad tick. So
     * every play, stop and volume change runs on this thread. A play hands back a ticket at once; [streams] keeps
     * the stream of each ticket that is stopped or faded later (touched on this thread only).
     */
    private val player by lazy { Handler(HandlerThread("tandem-sfx-play", Process.THREAD_PRIORITY_AUDIO).apply { start() }.looper) }
    private val tickets = AtomicInteger()
    private val streams = HashMap<Int, Int>()

    /** Samples SoundPool has finished loading: playing one before that silently does nothing. */
    private val ready = ConcurrentHashMap.newKeySet<Int>()

    /** One play request, made on the UI thread and started on the player thread. [resolve] finds its sample then. */
    private class Req(val resolve: () -> Int, val kind: Sfx, val vol: Float, val rate: Float, val priority: Int, val keep: Boolean, val ticket: Int, val at: Long)

    /** Requests whose sample wasn't loaded yet (just after a cold start): they play once it is (player thread only). */
    private val pending = PendingPlays<Req>()

    /**
     * Logs each play request (tag TandemSfx): whether its sample was ready and how long it took to start. Off unless
     * the frame overlay is on (Developer) or `adb shell setprop log.tag.TandemSfx DEBUG`; read again when Tandem returns.
     */
    @Volatile private var debug = false
    private const val TAG = "TandemSfx"

    private fun refreshDebug() {
        debug = DevTools.frameOverlay || runCatching { Log.isLoggable(TAG, Log.DEBUG) }.getOrDefault(false)
    }

    /** Loaded sample ids by "pack/kind" and "pip/<n>". */
    private val ids = ConcurrentHashMap<String, Int>()
    /** The same for each pack's sounds, by [Sfx.ordinal] (0 = not loaded yet), so playing one builds no key string. */
    private val packIds = ConcurrentHashMap<SoundPack, IntArray>()
    private val loading = ConcurrentHashMap.newKeySet<String>()
    private var loadedPack: SoundPack? = null

    /** Recorded sounds from [SoundFiles.folder], by [Sfx.ordinal] (0 = none: the synthesized one plays). */
    @Volatile private var fileIds = IntArray(Sfx.entries.size)
    @Volatile private var filesFrom: File? = null
    @Volatile private var filesKey: String? = null

    /** Loads the recorded sounds that play now ([SoundFiles]), unloading the last set. Cheap when nothing changed. */
    fun refreshFiles() {
        val dir = SoundFiles.folder()
        val key = dir?.let { it.path + "@" + it.lastModified() }
        if (key == filesKey) return
        filesKey = key
        worker.execute {
            val p = pool ?: return@execute
            val old = fileIds
            val next = IntArray(Sfx.entries.size)
            if (dir != null) {
                val loaded = HashMap<File, Int>()
                SoundFiles.map(dir).forEachIndexed { i, f ->
                    if (f != null) next[i] = loaded.getOrPut(f) { runCatching { p.load(f.path, 1) }.getOrDefault(0) }
                }
            }
            fileIds = next
            filesFrom = dir
            old.filter { it != 0 }.distinct().forEach { ready.remove(it); p.unload(it) }
        }
    }

    private var lastAt = 0L
    /** When Tandem last played one of its own sounds (any kind): the music doesn't mistake it for someone's music. */
    @Volatile var playedAt = 0L
        private set
    private var lastKind: Sfx? = null
    private var lastMoveAt = 0L
    private var quietUntil = 0L
    /** The hush is only for a highlight landing by itself ([hushLanding]): the player's own next move ends it. */
    @Volatile private var landingHush = false

    // A virtual cursor from the D-pad, so ticks rise and fall a little as you move around.
    private var row = 0
    private var col = 0
    private var holding = false
    private val rowSteps = floatArrayOf(0f, 2f, 4f, 7f, 9f)

    fun init(ctx: Context) {
        if (pool != null) return
        rate = SynthEngine.outputRate(ctx)
        refreshDebug()
        val p = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    // Game usage: the volume buttons control UI sounds and music together, like on a console.
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        // Before any load: a sample counts as ready only once SoundPool says so, and what waited for it plays then.
        p.setOnLoadCompleteListener { _, id, status ->
            if (status == 0) { ready.add(id); player.post { flushPending() } }
        }
        pool = p
        dir = File(ctx.cacheDir, "sounds").apply { mkdirs() }
        // Old cache files from earlier versions.
        dir?.listFiles()?.filter { !it.name.startsWith("v$VERSION-") }?.forEach { it.delete() }
        // First of all, the silence that keeps the audio output awake ([prime]).
        worker.execute { load(SILENCE) { FloatArray(rate / 5) } }
        ensurePack(SoundPack.of(Store.settings.look.soundPack))
        refreshFiles()
        worker.execute {
            for (i in 0 until 4) load("pip/$i") { SfxSynth.pipSyllable(i, rate) }
            load("hold") { SfxSynth.holdRise(rate, HOLD_MS / 1000.0) }
        }
    }

    /** Makes sure [pack] is loaded and the previous one is unloaded. Cheap when nothing changed. */
    fun ensurePack(pack: SoundPack) {
        if (loadedPack == pack) return
        val old = loadedPack
        loadedPack = pack
        worker.execute {
            val table = packIds.getOrPut(pack) { IntArray(Sfx.entries.size) }
            for (k in Sfx.entries) {
                val key = "${pack.id}/${k.name}"
                load(key) { SfxSynth.render(pack, k, rate) }
                table[k.ordinal] = ids[key] ?: 0
            }
            if (old != null && old != pack && loadedPack != old) unloadPack(old)
        }
    }

    private fun unloadPack(pack: SoundPack) {
        packIds.remove(pack)
        for (k in Sfx.entries) ids.remove("${pack.id}/${k.name}")?.let { ready.remove(it); pool?.unload(it) }
    }

    /** Renders (or reuses the cached file for) [key] and loads it. Runs on the worker thread. */
    private fun load(key: String, make: () -> FloatArray) {
        if (ids.containsKey(key) || !loading.add(key)) return
        try {
            val f = File(dir ?: return, "v$VERSION-${rate}-${key.replace('/', '-')}.wav")
            if (!f.isFile) writeWav(f, make(), rate)
            pool?.load(f.path, 1)?.let { ids[key] = it }
        } catch (e: Exception) {
            Log.w("Tandem", "Couldn't make sound $key", e)
        } finally {
            loading.remove(key)
        }
    }

    // --- Keeping the output awake ---------------------------------------------------------------------------------

    private const val SILENCE = "silence"
    private var primeStream = 0
    private val unprimeNow = Runnable { if (primeStream != 0) { pool?.stop(primeStream); primeStream = 0 } }

    @Volatile private var primeUntil = 0L

    /** The silence that keeps the output awake is (or is about to be) playing: it is Tandem's, not someone's music. */
    val priming: Boolean get() = SystemClock.uptimeMillis() < primeUntil

    /**
     * Keeps the audio output awake for [ms]: a looping sample of silence through the same pool, usage and stream as
     * every UI sound. Android puts an idle output to sleep a few seconds after its last sound, and on the Thor (as on
     * many Qualcomm devices) the first short sound after that is late or clipped while the path powers up again; so
     * is one that plays just as a game's own audio stream is torn down (it was closed). Called when Tandem comes back,
     * while the Resume page has the highlight, and when a game is closed. Costs one silent stream; safe from any thread.
     */
    fun prime(ms: Long) {
        refreshDebug()
        if (!Store.settings.look.sounds) return
        primeUntil = SystemClock.uptimeMillis() + ms
        player.post {
            val p = pool ?: return@post
            val id = ids[SILENCE]?.takeIf { it in ready } ?: return@post
            // Highest priority: when every stream is busy, SoundPool never takes this one for another sound.
            if (primeStream == 0) primeStream = p.play(id, 1f, 1f, 3, -1, 1f)
            player.removeCallbacks(unprimeNow)
            player.postDelayed(unprimeNow, ms)
        }
    }

    /** Lets the output sleep again: a game is starting (it has the output now), or Tandem left the screen. */
    fun unprime() { primeUntil = 0L; player.post { player.removeCallbacks(unprimeNow); unprimeNow.run() } }

    // --- What the UI calls ------------------------------------------------------------------------------------

    /**
     * The highlight moved: a tick, felt too. Not while Tandem is hushed, nor for the highlight settling on a page
     * just turned (one L1 / R1 is one [page], whatever focus does next).
     */
    fun move() {
        val now = SystemClock.uptimeMillis()
        if (now < quietUntil || !settle.allowMove(now)) return
        play(Sfx.Move)
        Feel.move()
    }
    fun select() { play(Sfx.Select) }
    fun back() { play(Sfx.Back) }
    fun error() { play(Sfx.Error) }
    fun toggle() { play(Sfx.ToggleOn) }
    fun toggle(on: Boolean) { play(if (on) Sfx.ToggleOn else Sfx.ToggleOff) }
    fun menuOpen() { play(Sfx.MenuOpen) }
    fun menuClose() { play(Sfx.MenuClose) }
    fun favorite() { play(Sfx.Favorite) }
    fun confirm() { play(Sfx.Confirm) }

    /**
     * The press that closes a running game: its confirm now, on the press's own frame, not when the emulator has
     * gone (force-stopping it takes Shizuku half a second or more). The output is kept awake while the game's audio
     * stream is torn down, so nothing that plays then is swallowed.
     */
    fun closeGame() { prime(3000); confirm() }
    /** An Undo (from a toast, Select or a menu) took a step back. */
    fun undo() { play(Sfx.Back) }

    /** The rising tone under a hold-to-confirm ring (HoldConfirm.kt); returns the ticket for [stopHold]. */
    fun holdRise(): Int {
        if (!Store.settings.look.sounds) return 0
        val id = ids["hold"] ?: return 0
        return playId(id, Sfx.Confirm, 0.7f, 1f, keep = true)
    }

    /** Stops a [holdRise] tone: let go early, or the hold confirmed and [confirm] takes over. */
    fun stopHold(ticket: Int) { if (ticket != 0) player.post { streams.remove(ticket)?.let { pool?.stop(it) } } }
    fun achievement() { play(Sfx.Achievement) }
    /** Real good news (a new trophy or achievement, new games found): the sound, and the built-in music's jingle. */
    fun goodNews() { play(Sfx.Achievement); Music.jingle() }
    fun key() { play(Sfx.Key) }
    fun saverIn() { play(Sfx.SaverIn) }
    fun saverOut() { play(Sfx.SaverOut) }
    /** L1 / R1 turned to the next system, collection, settings page or tab. */
    fun page() {
        settle.page(SystemClock.uptimeMillis())
        play(Sfx.Page)
        Feel.page()
    }

    private val settle = SettleGate()
    /** The two screens traded places. */
    fun swap() { play(Sfx.Swap) }

    private var lastFoundAt = 0L

    /** Scraping found art for a game. Safe from any thread; at most a few blips a second. */
    fun found() {
        val now = SystemClock.uptimeMillis()
        if (now - lastFoundAt < 350) return
        lastFoundAt = now
        play(Sfx.Found, volume = 0.7f)
    }

    /**
     * A game is starting: the sound pack's launch sting (or the recorded `launch` sound).
     *
     * The emulator covers Tandem about 0.75-0.85 s after A (the launch animation is 0.6 s, then Android starts the
     * emulator; measured on the Thor for RetroArch, Azahar and Eden), so every launch sound is over within 0.6 s and
     * decays on its own. If a game ever comes up sooner, [fadeTail] eases what's left out instead of cutting it.
     */
    fun launch() {
        // The music fades out (in a quarter of a second) under the launch sound and stays off while the game runs
        // (even on the other screen).
        Music.gameLaunched()
        unprime()
        markTail(play(Sfx.Launch, keep = true), base(Sfx.Launch))
    }

    // The launch sound still ringing (its ticket), so it can be faded rather than cut when Tandem leaves the screen.
    // All of it lives on the player thread.
    private var tailTicket = 0
    private var tailUntil = 0L
    private var tailVolume = 0f
    private var tailGain = 0f
    private val tailStep = object : Runnable {
        override fun run() {
            val p = pool ?: return
            val stream = streams[tailTicket] ?: return
            tailGain -= 0.2f
            if (tailGain <= 0f) { p.stop(stream); streams.remove(tailTicket); tailTicket = 0; return }
            val v = tailVolume * tailGain * tailGain
            p.setVolume(stream, v, v)
            player.postDelayed(this, 12)
        }
    }

    private fun markTail(ticket: Int, vol: Float) {
        if (ticket == 0) return
        val until = SystemClock.uptimeMillis() + 800
        val v = (vol * Store.settings.look.soundVolume).coerceIn(0f, 1f)
        player.post {
            player.removeCallbacks(tailStep)
            if (tailTicket != ticket) streams.remove(tailTicket)
            tailTicket = ticket
            tailUntil = until
            tailVolume = v
            tailGain = 1f
        }
    }

    /** Tandem is leaving the screen: a launch sound that is still ringing fades out over 60 ms instead of stopping dead. */
    fun fadeTail() {
        unprime()
        player.post {
            if (tailTicket == 0 || SystemClock.uptimeMillis() > tailUntil) return@post
            player.removeCallbacks(tailStep)
            tailStep.run()
        }
    }

    /** Pip "says" [text]: a few quick chirpy syllables, more for longer messages. */
    fun pipSays(text: String) {
        val look = Store.settings.look
        if (!look.sounds || !look.pipVoice) return
        val words = text.split(' ').count { it.any(Char::isLetter) }
        // Two to four soft notes, unhurried, never more than a few steps apart: a hum, not chatter.
        val n = (words / 2 + 2).coerceIn(2, 4)
        val rnd = Random(text.hashCode())
        val scale = floatArrayOf(0f, 2f, 4f, 7f)
        var t = 90L
        for (i in 0 until n) {
            val syl = rnd.nextInt(4)
            // Questions lift a little at the end; everything else settles down.
            val semis = if (i == n - 1) (if (text.trimEnd().endsWith("?")) 5f else -2f) else scale[rnd.nextInt(scale.size)]
            val r = 2f.pow(semis / 12f)
            main.postDelayed({ ids["pip/$syl"]?.let { playId(it, Sfx.Toast, 0.42f, r, mark = false) } }, t)
            t += 120L + rnd.nextInt(30)
        }
    }

    /** A toast appeared: a soft pop, then Pip's voice. */
    fun toast(text: String) {
        // A richer sound (favorite, error...) just played for the same action: let it speak alone.
        val busy = lastKind != null && lastKind != Sfx.Move && lastKind != Sfx.Select && SystemClock.uptimeMillis() - lastAt < 250
        if (!busy) play(Sfx.Toast)
        pipSays(text)
    }

    /** Plays a short demo of [pack] (used when choosing a pack). */
    fun preview(pack: SoundPack) {
        ensurePack(pack)
        val seq = listOf(Sfx.Move to 0L, Sfx.Move to 110L, Sfx.Select to 260L, Sfx.ToggleOn to 520L, Sfx.Favorite to 760L)
        for ((k, at) in seq) main.postDelayed({
            packIds[pack]?.get(k.ordinal)?.takeIf { it != 0 }?.let { playId(it, k, base(k), 1f, mark = false) }
        }, at + 120)
    }

    /** No focus ticks for a moment, e.g. while Tandem comes back and puts focus where you left it. */
    fun hush(ms: Long) { quietUntil = SystemClock.uptimeMillis() + ms; landingHush = false }

    /**
     * A screen is about to put the highlight somewhere by itself (B back to a list, a page opening): no ticks while
     * it lands, however many rows it passes or asks again, until [ms] is up or the D-pad moves. Without it a page
     * turn in a long list ticked once per row the focus settled through, a stacked burst.
     */
    fun hushLanding(ms: Long = 900) { quietUntil = SystemClock.uptimeMillis() + ms; landingHush = true }

    /** The D-pad moved; [repeat] > 0 while it is held down. */
    fun onDirection(dx: Int, dy: Int, repeat: Int) {
        row += dy; col += dx
        holding = repeat > 0
        if (landingHush) { landingHush = false; quietUntil = 0L }   // the player's own move ticks
        settle.direction(SystemClock.uptimeMillis())
    }

    /**
     * Plays [kind] from the chosen pack (on the player thread); returns its ticket, 0 when nothing plays. [keep]: the
     * ticket is stopped or faded later.
     */
    fun play(kind: Sfx, volume: Float = 1f, keep: Boolean = false): Int {
        val look = Store.settings.look
        if (!look.sounds) return 0
        val now = SystemClock.uptimeMillis()
        val since = now - lastAt
        val pack = SoundPack.of(look.soundPack)
        var rate = 1f
        var vol = base(kind) * volume
        when (kind) {
            Sfx.Move -> {
                if (now < quietUntil) return 0
                // A screen opening moves focus right after a select; never tick over a richer sound.
                if (lastKind != Sfx.Move && since < 180) return 0
                // Holding the D-pad: fewer, softer ticks so it never gets tiring.
                val gap = if (holding) 85 else 40
                if (now - lastMoveAt < gap) return 0
                lastMoveAt = now
                if (holding) vol *= 0.7f
                // The cursor's place nudges the pitch; the Modern pack only by a shade, so it stays one sound.
                val semis = rowSteps[((row % 5) + 5) % 5] * 0.5f + (if (col and 1 == 1) 0.5f else 0f)
                rate = 2f.pow(semis * (if (pack == SoundPack.Modern) 0.35f else 1f) / 12f)
            }
            // A launch, toggle or any special sound replaces the plain select that follows it.
            Sfx.Select -> if (lastKind != null && lastKind != Sfx.Move && lastKind != Sfx.Select && since < 160) return 0
            Sfx.MenuClose -> if (lastKind != null && lastKind != Sfx.Move && since < 250) return 0
            Sfx.MenuOpen -> if (lastKind != null && lastKind != Sfx.Move && lastKind != Sfx.Select && since < 250) return 0
            // Flipping through pages with L1 / R1 held: no more than about eight a second.
            Sfx.Page -> if (lastKind == Sfx.Page && since < 120) return 0
            else -> {}
        }
        ensurePack(pack)
        // A recorded sound plays as it was made: no pitch nudges.
        fileIds[kind.ordinal].takeIf { it != 0 }?.let { return playId(it, kind, vol, 1f, keep = keep) }
        // Not loaded yet (just after a cold start): it plays as soon as it is, rather than not at all.
        return submit({ packIds[pack]?.get(kind.ordinal) ?: 0 }, kind, vol, rate, keep = keep)
    }

    private fun playId(id: Int, kind: Sfx, vol: Float, rate: Float, mark: Boolean = true, keep: Boolean = false): Int =
        submit({ id }, kind, vol, rate, mark, keep)

    private fun submit(resolve: () -> Int, kind: Sfx, vol: Float, rate: Float, mark: Boolean = true, keep: Boolean = false): Int {
        if (pool == null) return 0
        playedAt = SystemClock.uptimeMillis()
        if (mark) { lastAt = playedAt; lastKind = kind }
        val v = (vol * Store.settings.look.soundVolume).coerceIn(0f, 1f)
        // When all streams are busy, SoundPool drops the lowest priority first: ticks give way to everything else.
        val priority = when (kind) { Sfx.Move, Sfx.Key -> 0; Sfx.Launch, Sfx.Achievement -> 2; else -> 1 }
        val r = rate.coerceIn(0.5f, 2f)
        val ticket = tickets.incrementAndGet().let { if (it == 0) tickets.incrementAndGet() else it }
        val req = Req(resolve, kind, v, r, priority, keep, ticket, SystemClock.uptimeMillis())
        player.post {
            val id = resolve()
            if (id != 0 && id in ready) start(req, id) else {
                pending.add(req, req.at)
                if (debug) Log.d(TAG, "${kind.name} waits: sample ${if (id == 0) "not made yet" else "still loading"}")
            }
        }
        return ticket
    }

    /** Starts [req] with sample [id] (player thread). */
    private fun start(req: Req, id: Int) {
        // AYN may have Tandem at the bottom screen's (often silent) volume: asks for the focus back first (Music).
        Music.ensureHeard()
        val stream = pool?.play(id, req.vol, req.vol, req.priority, 0, req.rate) ?: 0
        if (req.keep && stream != 0) streams[req.ticket] = stream
        if (debug) Log.d(TAG, "${req.kind.name} played=${stream != 0} latency=${SystemClock.uptimeMillis() - req.at}ms primed=${primeStream != 0}")
    }

    /** A sample finished loading: what waited for it plays now, unless it waited too long (player thread). */
    private fun flushPending() {
        if (pending.size == 0) return
        val now = SystemClock.uptimeMillis()
        val due = pending.drain(now) { r -> r.resolve().let { id -> id != 0 && id in ready } }
        for ((req, _) in due) start(req, req.resolve())
    }

    private fun base(kind: Sfx): Float = when (kind) {
        Sfx.Move, Sfx.Key -> 0.6f
        Sfx.Launch, Sfx.Achievement -> 0.95f
        else -> 0.8f
    }

    private fun writeWav(file: File, samples: FloatArray, rate: Int) {
        val data = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) data.putShort((s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort())
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + data.capacity()); put("WAVE".toByteArray())
            put("fmt ".toByteArray()); putInt(16); putShort(1); putShort(1); putInt(rate); putInt(rate * 2); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(data.capacity())
        }
        val tmp = File(file.path + ".tmp")
        FileOutputStream(tmp).use { it.write(header.array()); it.write(data.array()) }
        tmp.renameTo(file)
    }
}

/**
 * What the music player is doing, for the now-playing card. [title] is a song's name or a file's, never translated;
 * the card says what the piece is like ([io.github.zahakj.tandem.audio.Song.mood]) or where it comes from
 * ([Music.source]) as it shows, in the language of the moment.
 */
data class NowPlaying(val id: String, val title: String, val own: Boolean)

/**
 * Background music: the theme pack's own music while it is the theme ([themeTracks]), else the user's files from
 * `ROMs/tandem/music/`, else Tandem's own synthesized soundtrack ([Tracks]).
 *
 * It plays only while Tandem is on screen: it fades out and fully stops (no audio thread, no CPU) when a game starts
 * or the screen turns off, and fades back in when you return. It asks Android for audio focus, pauses for calls and
 * other apps, ducks under notifications, and stays quiet if another app was already playing music.
 */
object Music {
    val dir: File get() = File(Library.romsDir, "tandem/music")
    private val extensions = setOf("mp3", "ogg", "oga", "opus", "flac", "m4a", "aac", "wav")
    private val main = Handler(Looper.getMainLooper())
    private var app: Context? = null
    private var player: MediaPlayer? = null
    private var queue = ArrayDeque<File>()
    @Volatile private var visible = false
    private var fade = 0f
    private var duck = 1f
    private var dim = 1f
    /** Down while a game's soundbite plays ([soundbite]). */
    private var bite = 1f
    private var biteOn = false
    private val BITE = Any()
    @Volatile private var gameUp = false
    /** Another app was playing when we came back: leave it alone until next time. */
    @Volatile private var yielded = false

    var now by mutableStateOf<NowPlaying?>(null)
        private set

    fun tracks(): List<File> = dir.listFiles().orEmpty().filter { it.isFile && it.extension.lowercase() in extensions }.sortedBy { it.name.lowercase() }

    /** The theme pack in use, when it has music and its music is on; null otherwise. */
    private fun themePack(): ThemePack? {
        val look = Store.settings.look
        return ThemePacks.byId(look.theme)?.takeIf { it.music.isNotEmpty() && ThemePacks.parts(it.id).music }
    }

    /** The theme pack's music, when it plays ([themePack]). */
    fun themeTracks(): List<File> = themePack()?.music.orEmpty()

    /** The files that play now: the theme's, else the music folder's (with My music on). Empty: the soundtrack plays. */
    private fun files(): List<File> = themeTracks().ifEmpty { if (Store.settings.look.myMusic) tracks() else emptyList() }

    /** Which list [queue] was taken from, so switching theme starts the new list instead of finishing the old. */
    private var queueFrom: List<File> = emptyList()

    fun init(ctx: Context) { app = ctx.applicationContext }

    /**
     * The Tandem windows on screen. Android can run a second home activity for a moment (after an update, or when it
     * brings the launcher back), and that one stopping must not silence the one still showing: the music stops only
     * when none is left.
     */
    private val shownBy = HashSet<Int>()

    /**
     * Tandem ([owner], an activity) is in front again: called at once when it comes back (MainActivity.onStart),
     * before any frame. It decides whether someone else's music has the stage and takes the audio focus now, so the
     * very first press back from a game or a sleep is heard (see [FocusHold]); the music itself starts a moment
     * later ([resume]), once the first frames are drawn. Calling it again for the same return changes nothing.
     */
    fun front(owner: Any) {
        val id = System.identityHashCode(owner)
        if (visible && id in shownBy) return
        shownBy += id
        visible = true
        dim = 1f
        // A soundbite left ducked when Tandem went away (a launch) is over: the music comes back at full level.
        main.removeCallbacksAndMessages(BITE)
        bite = 1f
        biteOn = false
        // Back from a game: whatever is still playing is that game, left open behind Tandem (an emulator keeps its audio
        // stream), not someone's music, so it doesn't count. Yielding to it silenced the music after every game.
        val fromGame = gameUp
        gameUp = false
        val am = audio()
        // Someone is already listening to their own music: don't talk over it. A game still open in the background
        // (back from the screensaver with an emulator left running) plays through its audio stream too; that isn't
        // someone's music either, and taking it for that kept the theme's music off after every screensaver.
        val gameOpen = io.github.zahakj.tandem.RunningGames.list.isNotEmpty()
        // Tandem's own sounds play on the same stream: a click or whoosh still ringing (the Home press that brought
        // Tandem back) made it look like someone's music, and the music stayed off. So does the silence that keeps the
        // output awake (Sounds.prime), which starts as Tandem comes back: taken for someone's music, it kept the music
        // off (and the focus away, so AYN played Tandem at the bottom screen's volume) after every wake.
        val ownSound = SystemClock.uptimeMillis() - Sounds.playedAt < 2500 || Sounds.priming
        // Our own music still fading out (Tandem left and came straight back) is on that stream too: taken for someone's
        // music, it kept Tandem silent until the next time it left the screen.
        val ownFade = SystemClock.uptimeMillis() - stoppedAt < 4000
        yielded = !ownFade && !fromGame && !gameOpen && !ownSound && am != null && am.isMusicActive && player == null && !SynthEngine.running
        if (yielded) Log.i(TAG, "Music: other music is playing, staying quiet")
        holdWanted(fresh = true)
    }

    /** Tandem ([owner]) is on screen and its first frames are drawn: the music starts (or carries on). */
    fun resume(owner: Any) {
        front(owner)
        refresh()
        heal()
    }

    /**
     * While Tandem is on screen, every few seconds: music that should play and doesn't starts again, and music that kept
     * quiet for someone else's comes back once theirs has stopped. Whatever stopped it (a focus change, a race at start),
     * it never stays off until Tandem happens to leave the screen and come back.
     */
    private val healer = object : Runnable {
        override fun run() {
            if (!visible) return
            main.postDelayed(this, HEAL_MS)
            val look = Store.settings.look
            if (gameUp || jingling || playing) return
            if (yielded) {
                if (audio()?.isMusicActive == true) return
                yielded = false
            }
            if (!look.music) { holdWanted(); return }
            Log.i(TAG, "Music: should be playing and isn't, starting it again")
            refresh()
        }
    }

    private fun heal() { main.removeCallbacks(healer); main.postDelayed(healer, HEAL_MS) }
    private const val HEAL_MS = 5_000L
    private const val TAG = "Tandem"
    /** When the music last stopped, so its fade-out isn't taken for someone else's music. */
    private var stoppedAt = 0L

    /** [owner] left the screen (a game is running, or the device slept): with no Tandem window left, fade out and stop. */
    fun pause(owner: Any) {
        shownBy -= System.identityHashCode(owner)
        if (shownBy.isNotEmpty()) { Log.i(TAG, "Music: another Tandem window stopped, still showing"); return }
        visible = false
        main.removeCallbacks(healer)
        stopAll()
        abandonFocus()
    }

    /** Re-reads the settings: starts, stops, switches track or changes volume. */
    fun refresh() {
        val look = Store.settings.look
        if (!look.music || !visible || yielded || gameUp) { stopAll(); holdWanted(); return }
        if (!holdFocus(FocusHold.Gain.Music)) { stopAll(); return }
        val files = files()
        if (files.isNotEmpty()) {
            SynthEngine.stop()
            if (files != queueFrom) { stopFile(); queue.clear(); queueFrom = files }
            val p = player
            if (p == null) next() else {
                if (!p.isPlaying) runCatching { p.start() }
                fadeTo(1f)
            }
        } else {
            stopFile()
            val ctx = app ?: return
            SynthEngine.volume = synthVolume()
            // A jingle is playing: it hands back to the groove by itself when it ends.
            if (jingling) return
            val song = Tracks.byId(trackId()) ?: Tracks.of(Store.settings.look.soundtrackId)
            // The groove loops on by itself, without a seam; it changes only when another is picked or on Next song.
            SynthEngine.onLooped = null
            SynthEngine.play(ctx, song)
            now = NowPlaying(song.id, song.title, own = false)
        }
    }

    /**
     * The built-in groove playing now: the chosen soundtrack's, or the one Next song moved on to since ([skipped],
     * which only counts while that soundtrack is still the chosen one).
     */
    fun trackId(): String {
        val chosen = Store.settings.look.soundtrackId
        skipped?.takeIf { it.first == chosen }?.let { return it.second }
        return Tracks.of(chosen).id
    }

    /** Next song on the built-in music: (the soundtrack chosen then, the groove it moved on to). */
    private var skipped: Pair<String, String>? = null

    private fun nextPiece() {
        val ids = Tracks.ids
        skipped = Store.settings.look.soundtrackId to ids[(ids.indexOf(trackId()) + 1) % ids.size]
        refresh()
    }

    /** A soundtrack was picked (perhaps the same one again): it plays, whatever Next song moved on to before. */
    fun backToChosen() {
        if (skipped == null) return
        skipped = null
        refresh()
    }

    /** Next song: another file (the theme pack's or the music folder's), or the next of the built-in grooves. */
    fun skip() {
        if (files().isNotEmpty()) { stopFile(); next() } else { jingling = false; nextPiece() }
    }

    /** A jingle is playing (or about to); [refresh] leaves it be. */
    private var jingling = false
    private var lastJingle = 0L

    /**
     * Good news (new games found, an achievement): the built-in music's short jingle cuts in, when the built-in
     * music is what plays right now, then the groove comes back. At most once a minute, so news in a row isn't a
     * medley. Safe from any thread.
     */
    fun jingle() {
        main.post {
            val now = SystemClock.uptimeMillis()
            val look = Store.settings.look
            val song = Tracks.jingle
            if (jingling || now - lastJingle < 60_000 || !look.music || !visible || yielded || gameUp) return@post
            if (!SynthEngine.running || playsFiles) return@post
            val ctx = app ?: return@post
            lastJingle = now
            jingling = true
            SynthEngine.onFinished = { main.post { if (jingling) { jingling = false; refresh() } } }
            SynthEngine.play(ctx, song, quick = true)
        }
    }

    /** Files play (the theme pack's or the music folder's) rather than the built-in soundtrack. */
    val playsFiles: Boolean get() = files().isNotEmpty()

    /** Where the music comes from right now, in a few words (now-playing card, Sound & music). */
    val source: String
        get() = themePack()?.let { Tx.s(R.string.sound_source_pack, it.name) }
            ?: Tx.s(if (files().isNotEmpty()) R.string.sound_source_folder else R.string.sound_source_builtin)

    /** A game is starting: fade out now, and stay quiet until Tandem is back in front or the game has closed. */
    fun gameLaunched() { gameUp = true; stopAll(fast = true); abandonFocus() }

    /** The launched game failed to start or is no longer running. */
    fun gameClosed() { if (gameUp) { gameUp = false; refresh() } }

    /**
     * A game's soundbite started ([on]) or ended (GameSoundbites): the music steps back under it and swells back after
     * ([io.github.zahakj.tandem.audio.SoundbiteDuck]). Main thread. While a game is starting or Tandem is away the
     * level is left alone; [front] resets it.
     */
    fun soundbite(on: Boolean) {
        if (biteOn == on) return
        biteOn = on
        main.removeCallbacksAndMessages(BITE)
        val tick = object : Runnable {
            override fun run() {
                if (gameUp || !visible) return
                bite = io.github.zahakj.tandem.audio.SoundbiteDuck.next(bite, biteOn)
                applyVolume()
                if (bite != io.github.zahakj.tandem.audio.SoundbiteDuck.target(biteOn)) main.postAtTime(this, BITE, SystemClock.uptimeMillis() + 40)
            }
        }
        main.postAtTime(tick, BITE, SystemClock.uptimeMillis())
    }

    /** Quieter while the screensaver is up. */
    fun dim(on: Boolean) { dim = if (on) 0.45f else 1f; applyVolume() }

    /** Peak levels of the soundtrack's instruments (0..1), for the visualizer; empty when nothing is playing. */
    fun levels(): FloatArray? = SynthEngine.player?.meters?.takeIf { SynthEngine.running }

    val playing: Boolean get() = SynthEngine.running || player?.isPlaying == true

    private fun synthVolume() = Store.settings.look.musicVolume * duck * dim * bite

    private fun applyVolume() {
        SynthEngine.volume = synthVolume()
        val v = fade * Store.settings.look.musicVolume * duck * dim * bite
        player?.runCatching { setVolume(v, v) }
    }

    /** Fades out and stops; [fast] (a game launching) takes a quarter of a second, so the launch sound has the room. */
    private fun stopAll(fast: Boolean = false) {
        if (playing) stoppedAt = SystemClock.uptimeMillis()
        jingling = false
        SynthEngine.stop(if (fast) 0.25f else SynthEngine.FADE_SECONDS)
        fadeTo(0f, if (fast) 0.16f else 0.08f) { stopFile() }
    }

    // --- Audio focus ---------------------------------------------------------------------------------------------

    private fun audio(): AudioManager? = app?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    /** The focus Tandem holds now and its kind; one lock, as the sound player's thread can ask for it too ([ensureHeard]). */
    private val focusLock = Any()
    private var focusRequest: AudioFocusRequest? = null
    private var focusGain: FocusHold.Gain? = null
    private val hasFocus: Boolean get() = focusRequest != null

    /**
     * What a focus change means. Each request has a listener of its own, so a change reaching an older request
     * (Tandem asking again as a new client, see [holdFocus]) is told apart and ignored.
     */
    private fun focusListener(req: () -> AudioFocusRequest?) = AudioManager.OnAudioFocusChangeListener { change ->
        if (synchronized(focusLock) { focusRequest } !== req()) return@OnAudioFocusChangeListener
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> { duck = 1f; applyVolume(); if (visible) refresh() }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> { duck = 0.25f; applyVolume() }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> { jingling = false; SynthEngine.stop(); fadeTo(0f) { player?.takeIf { it.isPlaying }?.pause() } }
            // Lost to another app for good, unless it's the game Tandem just started: that one's back is a fresh start.
            AudioManager.AUDIOFOCUS_LOSS -> {
                Log.i(TAG, "Music: another app took the sound")
                synchronized(focusLock) { focusRequest = null; focusGain = null }
                if (!gameUp) yielded = true
                stopAll()
            }
        }
    }

    /**
     * Holds the focus of kind [gain]. [fresh] asks again even when it is held, as a new client: the new request
     * carries the window that has the focus now (AYN keeps the one from the first request), and the old one is let
     * go only after, so no other app gets the focus back in between. Safe from any thread; false when refused.
     */
    private fun holdFocus(gain: FocusHold.Gain, fresh: Boolean = false): Boolean = synchronized(focusLock) {
        if (!fresh && focusGain == gain && focusRequest != null) return true
        val am = audio() ?: return false
        var made: AudioFocusRequest? = null
        val req = AudioFocusRequest.Builder(if (gain == FocusHold.Gain.Music) AudioManager.AUDIOFOCUS_GAIN else AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setOnAudioFocusChangeListener(focusListener { made }, main)
            .setWillPauseWhenDucked(false)
            .build()
        made = req
        val old = focusRequest
        val granted = runCatching { am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED }.getOrDefault(false)
        if (granted) {
            focusRequest = req
            focusGain = gain
            if (old != null && old !== req) runCatching { am.abandonAudioFocusRequest(old) }
        }
        granted || (old != null && focusRequest === old)
    }

    private fun abandonFocus() = synchronized(focusLock) {
        val req = focusRequest ?: return@synchronized
        focusRequest = null
        focusGain = null
        runCatching { audio()?.abandonAudioFocusRequest(req) }
    }

    /** The focus Tandem should hold right now ([FocusHold.want]). */
    private fun wanted(): FocusHold.Gain? {
        val look = Store.settings.look
        return FocusHold.want(visible, gameUp, yielded, look.music, look.sounds)
    }

    /** Holds what [wanted] says, or lets the focus go. */
    private fun holdWanted(fresh: Boolean = false) {
        val gain = wanted()
        if (gain == null) abandonFocus() else holdFocus(gain, fresh)
    }

    /**
     * The library's window on the top screen has the focus again (back from a game, the screen woke, a popup on the
     * other screen closed): ask for the audio focus afresh, so AYN plays Tandem at the top screen's volume at once.
     */
    fun windowFocused() {
        topFocused = true
        if (visible) holdWanted(fresh = true)
    }

    /** The library's top-screen window lost the focus (to the bottom screen, a dialog, another app). */
    fun windowUnfocused() { topFocused = false }

    @Volatile private var topFocused = false
    private val heardGate = FocusHold.Gate()

    /**
     * Just before a UI sound starts (on the sound player's thread): if AYN has Tandem on its bottom-screen list while
     * the library is on the top screen and in front, ask for the focus again first. The request is answered (and
     * the volume changed) before it returns, so this very sound is heard. Costs one property read otherwise.
     */
    fun ensureHeard() {
        if (!visible || !topFocused || ScreenRoles.libraryOnBottom) return
        if (!FocusHold.listed(AynProps.audioUids(), android.os.Process.myUid())) return
        if (!heardGate.allow(SystemClock.uptimeMillis())) return
        val gain = wanted() ?: return
        Log.i(TAG, "Sound: AYN had Tandem at the bottom screen's volume, asking for the focus again")
        holdFocus(gain, fresh = true)
    }

    // --- The user's own files --------------------------------------------------------------------------------

    private fun next() {
        val look = Store.settings.look
        if (queue.isEmpty()) {
            val all = files()
            if (all.isEmpty()) return
            queueFrom = all
            // A pack's music keeps its order, as the pack's author arranged it; the music folder follows Shuffle.
            queue = ArrayDeque(if (look.musicShuffle && themeTracks().isEmpty()) all.shuffled() else all)
        }
        val file = queue.removeFirst()
        runCatching {
            player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                setDataSource(file.path)
                setOnCompletionListener { stopFile(); if (visible && Store.settings.look.music) next() }
                setOnErrorListener { _, _, _ -> main.post { stopFile(); next() }; true }
                prepare()
                setVolume(0f, 0f)
                start()
            }
            fade = 0f
            now = NowPlaying("file", file.nameWithoutExtension, own = true)
            fadeTo(1f)
        }.onFailure { Log.w("Tandem", "Couldn't play ${io.github.zahakj.tandem.LogSafe.file(file)}", it); stopFile() }
    }

    private fun stopFile() {
        main.removeCallbacksAndMessages(FADE)
        player?.runCatching { stop(); release() }
        player = null
        fade = 0f
    }

    private val FADE = Any()

    /** Smoothly ramps the file player's volume by [step] every 40 ms (about half a second by default), then runs [then]. */
    private fun fadeTo(target: Float, step: Float = 0.08f, then: () -> Unit = {}) {
        main.removeCallbacksAndMessages(FADE)
        val tick = object : Runnable {
            override fun run() {
                val p = player ?: return then()
                fade += (target - fade).coerceIn(-step, step)
                applyVolume()
                if (abs(target - fade) > 0.001f) main.postAtTime(this, FADE, SystemClock.uptimeMillis() + 40) else then()
                if (p !== player) return
            }
        }
        main.postAtTime(tick, FADE, SystemClock.uptimeMillis())
    }
}

/**
 * AYN's dual-screen volume list ([FocusHold]): the uids GameAssistant plays at the bottom screen's volume. Read
 * through Android's own property store (shared memory, no process, no binder), so it is cheap enough before every
 * sound. Null where it can't be read (another device, or Android refuses): nothing is asked for again then.
 */
internal object AynProps {
    private val get: java.lang.reflect.Method? by lazy {
        runCatching { Class.forName("android.os.SystemProperties").getMethod("get", String::class.java) }.getOrNull()
    }

    fun audioUids(): String? = runCatching { get?.invoke(null, "sys.audio.uids") as? String }.getOrNull()
}
