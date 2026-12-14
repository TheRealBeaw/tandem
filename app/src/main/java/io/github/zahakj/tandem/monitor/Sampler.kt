package io.github.zahakj.tandem.monitor

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.system.Os
import android.system.OsConstants
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import io.github.zahakj.tandem.MemInfo
import io.github.zahakj.tandem.MemoryMap
import io.github.zahakj.tandem.Shell
import java.io.BufferedReader
import java.io.File
import java.io.OutputStreamWriter
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/*
 * Tandem Monitor's sampling. Its first rule is that it must not cost the game anything it could notice:
 *
 *  - One `sh` through Shizuku for as long as the monitor shows ([PersistentShell]); a sample is one line written to
 *    it, not a new Shizuku process. All sysfs and proc files of a sample come from one `grep -H` (one fork, in the
 *    shell, not in the game), about once a second (every two in the mini readout, every three while the game shows
 *    no new frames).
 *  - Frame timing is `dumpsys SurfaceFlinger --latency` every 0.8 to 2 s ([FrameMath.pollMs]): SurfaceFlinger keeps
 *    the last 127 presents, so each read gets everything since the last one instead of polling per frame. It runs on
 *    SurfaceFlinger's main thread for well under a millisecond; at one read a second or two that is the one cost the
 *    game's display pipeline sees.
 *  - The live graph (FrameFeed.kt), only while the whole panel shows: Peanuts+' ring of game frames every 200 ms,
 *    read with the shell's builtin `read` (no process started, a few microseconds), or, for other apps, the
 *    `--latency` dump every 500 ms instead of every one or two seconds. The mini readout has no graph and no feed.
 *  - Which files to read (the thermal zones worth showing, the cores' top clocks) is worked out once per start.
 *  - Hidden, or the screen off: [stop]; no thread runs, no shell lives, nothing wakes.
 *  - Its own cost is measured, not assumed: Tandem's process time from /proc/self/stat and the shell's (with its
 *    finished children: every grep and dumpsys) from /proc/<sh>/stat, as a percentage of one core over the last
 *    minute ([Snapshot.selfPct], [Snapshot.shellPct]).
 *
 * Frames never depend on Shizuku alone. In order:
 *  - The game's own, handed to Tandem over GameKeepAlive's binder (GameFeed.kt: Peanuts+), with no shell at all.
 *  - Any app's, from SurfaceFlinger, through a shell: Shizuku's, else root's (`su`, RootShell.kt).
 *  - Neither: the panel says plainly that there are no frames to time, and why.
 * Without a shell the same files are read directly where Android lets an app (memory, some temperatures, the battery,
 * the clocks): no GPU load and no CPU load.
 */

/** Everything the monitor shows at one moment. Immutable: the screen gets a new one per sample. */
data class Snapshot(
    val at: Long = 0,
    /** A privileged shell (Shizuku, else root): any app's frames, the GPU and the CPU load can be read. */
    val access: Boolean = false,
    /** Where the frames come from: [VIA_GAME] (the game hands them over, GameFeed.kt), the shell's way, or null (none). */
    val via: String? = null,
    val pkg: String? = null,
    val frames: FrameStats? = null,
    /** The 1 % low over the last 20 s (the headline's stretch is too short for it). */
    val low1: Float? = null,
    /** The last few seconds' frame times (ms), oldest first, for the graph. */
    val graph: FloatArray = FloatArray(0),
    val refreshHz: Float = 0f,
    val stale: Boolean = false,
    val peanuts: PeanutsFrames? = null,
    /** The game's real frames a second counted from its picture (ContentRate.kt), where it repeats presents. */
    val content: Float? = null,
    val gpuBusy: Int? = null,
    val gpuMhz: Int? = null,
    val gpuMaxMhz: Int? = null,
    val gpuThermal: Int? = null,
    val cores: List<CoreNow> = emptyList(),
    val temps: Map<ZoneKind, Float> = emptyMap(),
    val power: Power? = null,
    /** No source ever gave the battery's draw: the card shows the level instead of an empty value. */
    val noPower: Boolean = false,
    val battery: Int? = null,
    val mem: MemInfo? = null,
    val pressure: Pressure? = null,
    val fan: Int? = null,
    /** How hard the fan runs, 0..100 (Fan), where the handheld says. */
    val fanPct: Int? = null,
    val thermalStatus: Int = -1,
    val verdict: Verdict = Verdict(VerdictKind.Waiting),
    /** The last minute's display (or game) rate, one value a sample; NaN where there was none. */
    val history: FloatArray = FloatArray(0),
    /** Its process's cost (Tandem's whole app when [inApp], drawing included), the sampling thread's alone, the shell's. */
    val selfPct: Float? = null,
    val samplerPct: Float? = null,
    val shellPct: Float? = null,
    /** Sampled inside Tandem's own process (System's Monitor tab), not the monitor's. */
    val inApp: Boolean = false,
    /** The target, held (TargetTracker); null: worked out from this snapshot alone (the screenshots). */
    val aim: Float? = null,
    /** Pip's face, held (MoodHold); null: from this snapshot alone. */
    val face: PipFace? = null,
    /** The live graph's frames, updated between samples (FrameFeed.kt); null: draw [graph] as it is (screenshots). */
    val live: LiveFrames? = null,
) {
    /** Frame generation is on (Peanuts+ says so): the display's counts hold made-up frames. */
    val fg: Boolean get() = peanuts?.fg == true
    /** Frames a second frame generation made up; null while it is off. */
    val generated: Float? get() = peanuts?.generatedFps
    /** The rate to lead with, real frames only: the game's own when Peanuts+ says it, else the display's less any generated frames. */
    val headline: Float? get() = peanuts?.realFps ?: content ?: PeanutsFrames.real(peanuts, frames?.fps)
    val gameCounted: Boolean get() = peanuts?.realFps != null || content != null
    /** What the display showed, generated frames and all. */
    val shown: Float? get() = peanuts?.displayFps ?: frames?.fps
    /** The rate real frames aim at: held by the sampler (TargetTracker), else from this snapshot (PeanutsFrames.realTarget). */
    val target: Float? get() = aim ?: PeanutsFrames.realTarget(peanuts, frames?.target, frames?.fps)
    /** The 1 % low of real frames: Peanuts+' own, else the display's, but not while generated frames fill it. */
    val lowFps: Float? get() = peanuts?.low1 ?: low1?.takeUnless { fg }
    /** Frames can be timed: the game hands its own over, or a privileged shell reads the display's. */
    val timed: Boolean get() = access || peanuts != null

    companion object {
        const val VIA_GAME = "game"
    }
}

/** The live graph's newest [FrameWindow], set on the main thread several times a second while the graph shows. */
class LiveFrames {
    var window by androidx.compose.runtime.mutableStateOf(FrameWindow.EMPTY)
}

/** One `sh` through Shizuku, kept open: [run] writes a command and reads its output up to an end mark. */
class PersistentShell {
    private var proc: Process? = null
    private var input: OutputStreamWriter? = null
    private var output: BufferedReader? = null
    private val watchdog = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "tandem-monitor-watch").apply { isDaemon = true } }

    val alive: Boolean get() = proc != null

    /** How the open shell runs: through Shizuku, or as root (`su`, RootShell); null while none is open. */
    @Volatile var via: String? = null
        private set

    /** A shell is open, or could be opened now (Shizuku, else root): what timing any app's frames needs. Blocking. */
    @Synchronized
    fun ensure(): Boolean = open()

    private fun open(): Boolean {
        if (proc != null) return true
        val shizuku = Shell.spawn(listOf("sh"))
        val p = shizuku ?: RootShell.spawn() ?: return false
        via = if (shizuku != null) VIA_SHIZUKU else VIA_ROOT
        proc = p
        input = OutputStreamWriter(p.outputStream)
        output = p.inputStream.bufferedReader()
        // Nothing reads stderr: send it nowhere, so it can never fill up and stall the shell.
        input?.apply { write("exec 2>/dev/null\n"); flush() }
        return true
    }

    /** [cmd]'s output, or null when the shell isn't there or the command took longer than [timeoutMs]. Blocking. */
    @Synchronized
    fun run(cmd: String, timeoutMs: Long = 4_000): String? {
        if (!open()) return null
        val w = input ?: return null
        val r = output ?: return null
        var guard: ScheduledFuture<*>? = null
        return try {
            guard = watchdog.schedule({ close() }, timeoutMs, TimeUnit.MILLISECONDS)
            w.write(cmd); w.write("\necho $END\n"); w.flush()
            val sb = StringBuilder()
            while (true) {
                val line = r.readLine() ?: run { close(); return null }
                if (line == END) break
                sb.append(line).append('\n')
            }
            sb.toString()
        } catch (t: Throwable) {
            close()
            null
        } finally {
            guard?.cancel(false)
        }
    }

    fun close() {
        val p = proc ?: return
        proc = null
        via = null
        runCatching { input?.close() }
        input = null
        output = null
        Shell.release(p)
    }

    fun shutdown() { close(); watchdog.shutdownNow() }

    companion object {
        const val END = "__tandem_monitor_end__"
        const val VIA_SHIZUKU = "shizuku"
        const val VIA_ROOT = "root"
    }
}

/**
 * Samples while [start]ed, on its own thread, and hands each [Snapshot] to [onSample] on the main thread. [target]
 * says whose frames to time (the game's package; null: find the app in front).
 */
class Sampler(ctx: Context, private val onSample: (Snapshot) -> Unit) {
    private val app = ctx.applicationContext
    init { RootShell.init(app) }
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var running = false
    @Volatile private var thread: Thread? = null
    @Volatile var target: String? = null
    /** The mini readout: half the sample rate. */
    @Volatile var mini: Boolean = false

    private val shell = PersistentShell()
    private val line = FrameLine()
    private val track = FrameTrack()
    /** The graph's frames, for the screen (the same object for the sampler's life). */
    val live = LiveFrames()
    @Volatile private var feedPkg: String? = null
    private var lastPoll = 0L
    private var lastPollNs = 0L
    private val hz: Long = runCatching { Os.sysconf(OsConstants._SC_CLK_TCK) }.getOrDefault(100L).coerceAtLeast(1)

    // Worked out once per start.
    private var zones: Map<Int, ZoneKind> = emptyMap()
    private var maxKhz: Map<Int, Long> = emptyMap()
    private var coreIds: List<Int> = emptyList()
    private var gpuMax: Int? = null
    private var fanDevice: Int? = null

    // Between samples.
    private var lastTicks: Map<Int, CoreTicks> = emptyMap()
    /** Which of the app's layers holds its frames (FrameSource.kt). */
    private val source = FrameSource({ shell.run(it, timeoutMs = 6_000) }) { Log.i(MonitorPrefs.TAG, it) }
    private var nextSf = 0L
    /** The apps in front, by display, and when (and for which [target]) they were last read; 0: not since the start. */
    private var focused: Map<Int, String> = emptyMap()
    private var focusAt = 0L
    private var focusTarget: String? = null
    private var followed: String? = null
    private val history = ArrayDeque<Float>()
    private val selfTicks = ArrayDeque<Pair<Long, Long>>()
    private val shellTicks = ArrayDeque<Pair<Long, Long>>()
    private val samplerTicks = ArrayDeque<Pair<Long, Long>>()
    /** In Tandem's own process (System's Monitor tab) rather than the monitor's: its cost there is all of Tandem's. */
    private val inApp = android.app.Application.getProcessName() == ctx.packageName
    /** The game's target, held (Target.kt), and Pip's face, held (MonitorFace.kt): both for [aimPkg]. */
    private val aim = TargetTracker()
    private val moods = MoodHold()
    private val verdicts = VerdictHold()
    private var aimPkg: String? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread({ loop() }, "tandem-monitor").apply {
            // Below the game's threads: the sampler waits, the game doesn't.
            priority = Thread.MIN_PRIORITY
            start()
        }
    }

    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
        content.stop()
    }

    /** The game's picture counted (ContentRate.kt) while the full view samples a game that counts nothing itself. */
    private val content = ContentRate(app)
    @Volatile private var gameScreenId: Long? = null

    private fun loop() {
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
        // A new thread: its own clock starts again.
        samplerTicks.clear()
        try {
            prepare()
            var nextSample = 0L
            while (running) {
                val t0 = SystemClock.uptimeMillis()
                // The live graph's feed, between samples: only while the whole panel (and so the graph) shows.
                if (!mini && t0 < nextSample) runCatching { feed() }.onFailure { Log.w(MonitorPrefs.TAG, "Feed failed", it) }
                if (t0 >= nextSample) {
                    val s = runCatching { sample() }.onFailure { Log.w(MonitorPrefs.TAG, "Sample failed", it) }.getOrNull()
                    if (s != null && running) main.post { if (running) onSample(s) }
                    if (!mini) publish()
                    val every = when {
                        s?.stale == true -> 3_000L
                        mini -> 2_000L
                        else -> 1_000L
                    }
                    nextSample = t0 + every
                }
                val until = if (mini) nextSample else minOf(nextSample, t0 + FrameFeed.TICK_MS)
                val wait = until - SystemClock.uptimeMillis()
                if (wait > 0) Thread.sleep(wait)
            }
        } catch (_: InterruptedException) {
        } finally {
            shell.close()
            line.clear()
            track.clear()
            main.post { live.window = FrameWindow.EMPTY }
            lastTicks = emptyMap()
            source.reset()
            focusAt = 0L
            followed = null
            nextSf = 0L
        }
    }

    /**
     * One step of the live graph's feed (every [FrameFeed.TICK_MS]): Peanuts+' ring of game frames, read with the
     * shell's own `read` (no process started), or, for any other app, SurfaceFlinger's presents a little more often
     * than the samples need them (every half second, which keeps the graph under a second behind).
     */
    private fun feed() {
        val pkg = feedPkg ?: return
        val up = SystemClock.uptimeMillis()
        // The game's own frames: handed over (GameFeed, no shell needed), else Peanuts+' file through the shell.
        val text = GameFeed.text(app, pkg)
            ?: if (PeanutsFrames.isPeanuts(pkg) && shell.alive) shell.run("IFS= read -r l < '${PeanutsFrames.path(pkg)}'; echo \"\$l\"", timeoutMs = 1_000) else null
        if (text != null) {
            val ring = PeanutsFrames.parse(text)?.ring
            if (ring != null && track.addRing(ring, System.nanoTime()) > 0) { publish(); return }
            if (ring != null && track.ringLive(System.nanoTime())) return
        }
        if (!shell.alive) return
        if (up >= nextSf || up - lastPoll >= FAST_SF_MS) {
            pollFrames(pkg)
            nextSf = up + FrameMath.pollMs(statsFps())
        }
        publish()
    }

    private var published: Long = -1

    /** Hands the graph its frames when they changed. */
    private fun publish() {
        val stamp = track.newAt xor track.size.toLong()
        if (stamp == published) return
        published = stamp
        val w = track.window()
        main.post { if (running) live.window = w }
    }

    private fun read(paths: List<String>, filter: Boolean): Map<String, List<String>> {
        if (shell.ensure()) {
            val quoted = paths.joinToString(" ")
            // /proc/stat's interrupt lines are thousands of numbers long and say nothing here.
            val cmd = if (filter) "grep -H -v -e '^intr' -e '^softirq' $quoted /proc/\$\$/stat" else "grep -H '' $quoted"
            shell.run(cmd)?.let { return Batch.parse(it) }
        }
        // Without Shizuku: what Android lets an app read itself.
        val out = HashMap<String, List<String>>()
        for (p in paths) {
            if ('*' in p) continue
            runCatching { File(p).readLines() }.getOrNull()?.let { out[p] = it }
        }
        return out
    }

    private fun prepare() {
        val once = read(
            listOf(
                "/sys/class/thermal/thermal_zone*/type", "/sys/devices/system/cpu/cpu*/cpufreq/cpuinfo_max_freq",
                "$KGSL/max_gpuclk", "/sys/class/thermal/cooling_device*/type",
            ),
            filter = false,
        )
        val types = HashMap<Int, String>()
        val cores = HashMap<Int, Long>()
        for ((path, lines) in once) {
            val v = lines.firstOrNull()?.trim() ?: continue
            Regex("thermal_zone(\\d+)/type$").find(path)?.let { types[it.groupValues[1].toInt()] = v }
            Regex("/cpu(\\d+)/cpufreq/cpuinfo_max_freq$").find(path)?.let { m -> v.toLongOrNull()?.let { cores[m.groupValues[1].toInt()] = it } }
            Regex("cooling_device(\\d+)/type$").find(path)?.let { m -> if ("fan" in v.lowercase()) fanDevice = m.groupValues[1].toInt() }
        }
        zones = Thermal.pick(types)
        maxKhz = cores
        coreIds = cores.keys.sorted().ifEmpty { (0 until Runtime.getRuntime().availableProcessors()).toList() }
        gpuMax = Gpu.mhz(Batch.first(once, "$KGSL/max_gpuclk"))
        // The debug setting: every layer probe in the log, not only changes.
        source.verbose = MonitorPrefs.load(app).debug
        Log.i(MonitorPrefs.TAG, "Monitor reads ${zones.size} zones ${zones.entries.joinToString { "${it.key}=${types[it.key]}" }}, ${coreIds.size} cores, GPU max $gpuMax MHz, fan ${fanDevice ?: "-"}, shell ${shell.via ?: "none"}")
    }

    private fun sample(): Snapshot {
        val access = shell.ensure()
        val pkg = whose(access)
        // The game's own frames: handed over (GameFeed.kt), else Peanuts+' file, read through the shell.
        val pushed = pkg?.let { GameFeed.text(app, it) }
        val peanutsPath = pkg?.takeIf { pushed == null && access && PeanutsFrames.isPeanuts(it) }?.let { PeanutsFrames.path(it) }
        val paths = buildList {
            add("/proc/stat")
            for (c in coreIds) { add("$CPU/cpu$c/cpufreq/scaling_cur_freq"); add("$CPU/cpu$c/cpufreq/scaling_max_freq") }
            add("$KGSL/gpu_busy_percentage"); add("$KGSL/gpuclk"); add("$KGSL/devfreq/cur_freq"); add("$KGSL/thermal_pwrlevel")
            for (z in zones.keys) add("/sys/class/thermal/thermal_zone$z/temp")
            add("$BAT/current_now"); add("$BAT/voltage_now"); add("$BAT/capacity"); add("$BAT/status")
            add("/proc/meminfo"); add("/proc/pressure/memory")
            fanDevice?.let { add("/sys/class/thermal/cooling_device$it/cur_state") }
            add("${Fan.DIR}/duty"); add("${Fan.DIR}/period")
            peanutsPath?.let(::add)
        }
        val b = read(paths, filter = true)
        val now = System.currentTimeMillis()
        feedPkg = pkg
        if (pkg == null) { track.clear(); line.clear() }
        val peanuts = (pushed ?: peanutsPath?.let { p -> b[p]?.joinToString("\n") })?.let(PeanutsFrames::parse)?.takeIf { it.fresh(now) }
        peanuts?.ring?.let { track.addRing(it, System.nanoTime()) }

        // Frames: only as often as the ring needs.
        val up = SystemClock.uptimeMillis()
        if (access && pkg != null && up >= nextSf) {
            pollFrames(pkg)
            nextSf = up + FrameMath.pollMs(statsFps())
        }
        val refreshMs = if (line.refreshNs > 0) line.refreshNs / 1e6f else 0f
        val stats = FrameMath.stats(line.intervals(3_000_000_000L), refreshMs)
        val low1 = FrameMath.stats(line.intervals(20_000_000_000L), refreshMs)?.low1
        val nowNs = System.nanoTime()
        // Stale: the game's ring brought no frame for a while, or SurfaceFlinger's last dump held nothing recent. Not
        // the time since the newest present: dumps come every 0.8 to 2 s, so that used to call a running game paused
        // just before each dump (and slow the samples to one in three seconds).
        val stale = if (track.ringLive(nowNs)) track.newAt == 0L || nowNs - track.newAt > FrameFeed.STALE_NS
            else line.size > 0 && (lastPollNs - line.newest > 1_000_000_000L || nowNs - lastPollNs > 4_000_000_000L)

        val ticks = Cpu.parseStat(b["/proc/stat"])
        val loads = Cpu.load(lastTicks, ticks)
        lastTicks = ticks
        val cores = coreIds.map { c ->
            CoreNow(c, loads[c] ?: 0f, Batch.long(b, "$CPU/cpu$c/cpufreq/scaling_cur_freq"), Batch.long(b, "$CPU/cpu$c/cpufreq/scaling_max_freq"), maxKhz[c])
        }.filter { loads.containsKey(it.id) || it.khz != null }

        val temps = HashMap<ZoneKind, Float>()
        for ((z, kind) in zones) {
            val c = Thermal.celsius(Batch.first(b, "/sys/class/thermal/thermal_zone$z/temp")) ?: continue
            if (c > (temps[kind] ?: -100f)) temps[kind] = c
        }
        val status = Batch.first(b, "$BAT/status")
        val power = batteryPower(b, status)
        if (ZoneKind.Battery !in temps) sticky()?.let { s -> if (s.fourth > 0) temps[ZoneKind.Battery] = s.fourth / 10f }
        val mem = b["/proc/meminfo"]?.let { MemoryMap.parseMemInfo(it.joinToString("\n")) }
        val pressure = Psi.parse(b["/proc/pressure/memory"])
        val thermal = runCatching { app.getSystemService(PowerManager::class.java)?.currentThermalStatus ?: -1 }.getOrDefault(-1)
        val gpuBusy = Gpu.busy(Batch.first(b, "$KGSL/gpu_busy_percentage"))
        val gpuMhz = Gpu.mhz(Batch.first(b, "$KGSL/gpuclk")) ?: Gpu.mhz(Batch.first(b, "$KGSL/devfreq/cur_freq"))
        val gpuThermal = Batch.first(b, "$KGSL/thermal_pwrlevel")?.toIntOrNull()

        // The target: what the game says it aims at, else held from its frames (TargetTracker), never just the rate now.
        if (pkg != aimPkg) { aim.reset(); moods.reset(); verdicts.reset(); aimPkg = pkg }
        // The game's own count where it gives one (Peanuts+), else its picture counted where it repeats presents.
        // Never Tandem itself (its System › Monitor tab), and never once stopped (a last sample after [stop] would
        // start a counter nothing stops).
        val countPicture = !mini && running && peanuts == null && pkg != null && pkg != app.packageName && access && !stale
        if (countPicture && gameScreenId == null) gameScreenId = io.github.zahakj.tandem.GameShot.displays(io.github.zahakj.tandem.Shell.run("dumpsys", "SurfaceFlinger", "--display-id")).firstOrNull()?.toLongOrNull()
        content.want(countPicture, gameScreenId)
        if (!running) content.stop()
        val contentFps = if (countPicture) ContentRate.trueFps(stats?.fps, content.fresh()) else null
        val realFps = peanuts?.realFps ?: contentFps ?: PeanutsFrames.real(peanuts, stats?.fps)
        val refreshHz = if (refreshMs > 0) 1000f / refreshMs else 0f
        val realMs = peanuts?.ring?.us?.takeIf { it.isNotEmpty() }?.let { us -> FloatArray(us.size) { us[it] / 1000f } }
            ?: line.intervals(3_000_000_000L).takeUnless { peanuts?.fg == true }
        val target = if ((access || peanuts != null) && pkg != null) aim.next(now, realFps, realMs, refreshHz, TargetTracker.said(peanuts?.capFps, peanuts?.interval), peanuts?.targetFps, stale) else null

        val judged = Verdicts.judge(
            VerdictIn(
                access = access || peanuts != null, stats = stats, stale = stale, gameFps = peanuts?.realFps ?: contentFps, gameTarget = target,
                generatedFps = peanuts?.generatedFps, gameOffCadence = peanuts?.offCadence,
                gpuBusy = gpuBusy, gpuMhz = gpuMhz, gpuMaxMhz = gpuMax, gpuThermalLevel = gpuThermal, cores = cores,
                thermalStatus = thermal, pressure = pressure, memAvailable = mem?.let { if (it.total > 0) it.available.toFloat() / it.total else null },
                peanutsBottleneck = peanuts?.bottleneck,
            ),
        )
        // Held (VerdictHold): no flapping, and none while a new cap of the game's settles in.
        val verdict = verdicts.next(now, judged, target)
        // Real frames only: frame generation's made-up ones never count.
        val head = realFps
        // Pip: a held mood, not each second's verdict (MoodHold).
        val k = verdict.kind
        val timing = (access || peanuts != null) && pkg != null && !stale && k != VerdictKind.Waiting && k != VerdictKind.NoAccess && k != VerdictKind.Paused
        val hitch = k == VerdictKind.Uneven || (stats?.stutters ?: 0) >= 2
        val hottest = listOfNotNull(temps[ZoneKind.Cpu], temps[ZoneKind.Gpu]).maxOrNull() ?: temps.values.maxOrNull()
        val face = moods.next(now, timing, head, target, hitch, hottest, k == VerdictKind.Thermal)
        history.addLast(if (stale || head == null) Float.NaN else head)
        while (history.size > HISTORY) history.removeFirst()

        // The monitor's own cost, over the last minute.
        val selfPct = cost(selfTicks, ProcStat.parse(runCatching { File("/proc/self/stat").readText() }.getOrNull())?.own, up)
        // The sampling alone: this thread (sample runs on the loop's), so the drawing around it isn't counted.
        val samplerPct = cost(samplerTicks, ProcStat.parse(runCatching { File("/proc/self/task/${android.os.Process.myTid()}/stat").readText() }.getOrNull())?.own, up)
        val shellPct = cost(shellTicks, b.entries.firstOrNull { it.key.startsWith("/proc/") && it.key.endsWith("/stat") && it.key != "/proc/stat" }?.value?.firstOrNull()?.let { ProcStat.parse(it)?.all }, up)

        return Snapshot(
            at = now, access = access, via = if (peanuts != null && pushed != null) Snapshot.VIA_GAME else shell.via, pkg = pkg, frames = stats, low1 = low1, graph = line.intervals(6_000_000_000L),
            refreshHz = refreshHz, stale = stale, peanuts = peanuts, content = contentFps, aim = target, face = face,
            gpuBusy = gpuBusy, gpuMhz = gpuMhz, gpuMaxMhz = gpuMax, gpuThermal = gpuThermal, cores = cores, temps = temps,
            power = power, noPower = power == null && powerMisses >= NO_POWER_AFTER && !powerSeen, battery = Batch.first(b, "$BAT/capacity")?.toIntOrNull() ?: sticky()?.fifth?.takeIf { it >= 0 }, mem = mem, pressure = pressure,
            fan = fanDevice?.let { Batch.first(b, "/sys/class/thermal/cooling_device$it/cur_state")?.toIntOrNull() },
            fanPct = Fan.percent(fanFile(b, "duty"), fanFile(b, "period")),
            thermalStatus = thermal, verdict = verdict, history = history.toFloatArray(), selfPct = selfPct, samplerPct = samplerPct, shellPct = shellPct, inApp = inApp,
            live = live,
        )
    }

    /** One of the fan's files: from the sample's batch, else read directly (they are world-readable on the Thor). */
    private fun fanFile(b: Map<String, List<String>>, name: String): String? =
        Batch.first(b, "${Fan.DIR}/$name") ?: runCatching { File("${Fan.DIR}/$name").readText() }.getOrNull()

    private fun statsFps(): Float {
        val refreshMs = if (line.refreshNs > 0) line.refreshNs / 1e6f else 0f
        return FrameMath.stats(line.intervals(3_000_000_000L), refreshMs)?.fps ?: 0f
    }

    /** CPU time as % of one core between now and the oldest kept reading (up to a minute back). */
    private fun cost(q: ArrayDeque<Pair<Long, Long>>, ticks: Long?, up: Long): Float? {
        ticks ?: return null
        q.addLast(up to ticks)
        while (q.size > 2 && up - q[1].first >= 60_000) q.removeFirst()
        val (t0, k0) = q.first()
        return if (up - t0 < 5_000) null else ProcStat.percent(k0, ticks, up - t0, hz)
    }

    /**
     * Whose frames to time: [target] when some display has it in front, else the game in front (Layers.pick). The
     * displays are read (one `dumpsys window displays`, not cheap) once per start, when [target] changes, and again
     * only while the frame source finds nothing to time, at most every [REFOCUS_MS].
     */
    private fun whose(access: Boolean): String? {
        // No shell to ask the displays: the companion's game, else the app handing its frames over now.
        if (!access) return target ?: GameFeed.pusher(app)
        val up = SystemClock.uptimeMillis()
        val askedFor = target
        if (focusAt == 0L || askedFor != focusTarget || (source.trouble && up - focusAt >= REFOCUS_MS)) {
            focusAt = up
            focusTarget = askedFor
            shell.run("dumpsys window displays | grep -E 'mDisplayId=|mFocusedApp='")?.let { focused = Layers.focused(it) }
        }
        val pkg = Layers.pick(askedFor, focused, app.packageName)
        if (pkg != followed) {
            followed = pkg
            Log.i(MonitorPrefs.TAG, "Monitor follows $pkg (asked for ${askedFor ?: "-"}, in front: ${focused.entries.joinToString { "${it.key}=${it.value}" }.ifEmpty { "unknown" }})")
        }
        return pkg
    }

    /** One SurfaceFlinger read for [pkg]: the frame source picks (and re-picks) the layer; new presents go to the line and the graph. */
    private fun pollFrames(pkg: String) {
        val r = source.poll(pkg, System.nanoTime())
        lastPoll = SystemClock.uptimeMillis()
        lastPollNs = System.nanoTime()
        if (r.switched) line.clear()
        val dump = r.dump ?: return
        val added = line.add(dump)
        if (added > 0) {
            val ps = dump.presents
            track.addPresents(ps.copyOfRange(ps.size - added, ps.size), line.gapBefore(line.size - added), lastPollNs)
        }
    }

    private var stickyAt = -1L
    private var stickyNow: Sticky? = null

    // Whether each power source counts its current in µA, learned from the first reading too big for mA.
    private var sysMicro = false
    private var managerMicro = false
    private var powerSeen = false
    private var powerMisses = 0

    /**
     * The battery's draw: from sysfs (through Shizuku, or directly where Android lets an app read it), else from
     * Android's BatteryManager. Shizuku's shell often may not read the battery's sysfs files (SELinux), and the card
     * used to stay empty then; BatteryManager answers any app.
     */
    private fun batteryPower(b: Map<String, List<String>>, status: String?): Power? {
        val charging = status?.let { it.equals("Charging", true) || it.equals("Full", true) }
        val current = Batch.first(b, "$BAT/current_now")
        if (Battery.showsMicro(current)) sysMicro = true
        val p = Battery.power(current, Batch.first(b, "$BAT/voltage_now"), charging, sysMicro.takeIf { it })
            ?: sticky()?.let { s ->
                val i = s.first.toString()
                if (Battery.showsMicro(i)) managerMicro = true
                Battery.power(i, s.second.toString(), charging ?: s.third, managerMicro.takeIf { it })
            }
        if (p != null) { powerSeen = true; powerMisses = 0 } else powerMisses++
        return p
    }

    /** The battery from Android, at most once a sample. */
    private fun sticky(): Sticky? {
        val now = SystemClock.uptimeMillis()
        if (stickyAt < 0 || now - stickyAt > 500) { stickyNow = stickyOf(app); stickyAt = now }
        return stickyNow
    }

    fun shutdown() { stop(); shell.shutdown() }

    companion object {
        /** The newest full sample in this process, so a Monitor opened again starts from it, not from nothing. */
        @Volatile private var recent: Snapshot? = null

        fun keep(s: Snapshot) { if (s.at > 0) recent = s }

        /** The newest sample of [pkg] from the last [maxAgeMs], or null. */
        fun recentFor(pkg: String?, maxAgeMs: Long = 30_000): Snapshot? =
            recent?.takeIf { it.pkg == pkg && System.currentTimeMillis() - it.at < maxAgeMs }

        const val KGSL = "/sys/class/kgsl/kgsl-3d0"
        const val CPU = "/sys/devices/system/cpu"
        const val BAT = "/sys/class/power_supply/battery"
        const val HISTORY = 60
        /** While the graph shows another app's frames: SurfaceFlinger at least this often (ms). */
        const val FAST_SF_MS = 500L
        /** While nothing has frames to time: which app is in front is read again at most this often (ms). */
        const val REFOCUS_MS = 3_000L
        /** Samples without any power reading before the card stops waiting for one. */
        const val NO_POWER_AFTER = 3
    }
}

internal data class Sticky(val first: Long, val second: Int, val third: Boolean, val fourth: Int, val fifth: Int)

/**
 * Without Shizuku: the battery as Android tells any app (current in µA, voltage in mV, charging, temperature in tenths
 * of a degree, level): one sticky broadcast and one BatteryManager call.
 */
internal fun stickyOf(ctx: android.content.Context): Sticky? = runCatching {
    val i = ctx.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val bm = ctx.getSystemService(android.os.BatteryManager::class.java)
    val status = i.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
    val level = i.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
    val scale = i.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    Sticky(
        bm?.getLongProperty(android.os.BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0L,
        i.getIntExtra(android.os.BatteryManager.EXTRA_VOLTAGE, 0),
        status == android.os.BatteryManager.BATTERY_STATUS_CHARGING || status == android.os.BatteryManager.BATTERY_STATUS_FULL,
        i.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0),
        if (level >= 0) level * 100 / scale else -1,
    )
}.getOrNull()
