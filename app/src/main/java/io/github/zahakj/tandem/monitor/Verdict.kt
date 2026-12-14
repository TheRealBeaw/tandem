package io.github.zahakj.tandem.monitor

/*
 * The monitor's one-line verdict (pure, tested in VerdictTest): why the game runs as it does, from what was measured.
 * The order is the order of causes: heat cuts every clock, so it comes first; then, only while the game is behind its
 * cadence (FrameStats.behind), memory, the GPU and the CPU; then pacing for a game that keeps its rate but not its rhythm.
 * Peanuts+ knows its own bottleneck (shader compiles, say) better than any outside reading, so its word wins there.
 * With frame generation on, every judgement is of real frames: the display's count and cadence hold made-up frames,
 * so they are taken out (the rate) or left aside for Peanuts+' own (the target, the rhythm).
 */

enum class VerdictKind {
    /** No Shizuku: no frames, no GPU or CPU to judge by. */
    NoAccess,
    /** Frames are being read; not enough yet. */
    Waiting,
    /** The game stopped presenting (paused, or a still menu). */
    Paused,
    Thermal,
    Memory,
    /** Peanuts+ says it builds shaders. */
    Compiling,
    GpuBound,
    /** The GPU is full while its clock is held well under its top (a power mode, or a cap). */
    GpuHeldLow,
    CpuSingle,
    CpuAll,
    /** Behind, with neither the GPU nor the CPU full: it waits on something (sync, loading, the emulator's own pacing). */
    Waits,
    Uneven,
    Smooth,
}

data class Verdict(val kind: VerdictKind, val mhz: Int? = null, val core: Int? = null, val ghz: Float? = null, val fps: Float? = null)

data class VerdictIn(
    val access: Boolean,
    val stats: FrameStats?,
    /** No new frame for a while. */
    val stale: Boolean = false,
    /** The game's own rate (Peanuts+), and the target the sampler holds (TargetTracker), when known: they beat the display's. */
    val gameFps: Float? = null,
    val gameTarget: Float? = null,
    /** Frame generation's made-up frames a second (Peanuts+); null: it is off. */
    val generatedFps: Float? = null,
    /** Peanuts+' own share of off-cadence frames (0..1), when it says. */
    val gameOffCadence: Float? = null,
    val gpuBusy: Int? = null,
    val gpuMhz: Int? = null,
    val gpuMaxMhz: Int? = null,
    /** kgsl's thermal_pwrlevel: above 0 the GPU's top clocks are cut for heat. */
    val gpuThermalLevel: Int? = null,
    val cores: List<CoreNow> = emptyList(),
    /** PowerManager's thermal status (0 none … 6 shutdown), -1 unknown. */
    val thermalStatus: Int = -1,
    val pressure: Pressure? = null,
    val memAvailable: Float? = null,
    val peanutsBottleneck: String? = null,
)

/**
 * The verdict shown, held steady (pure, tested in VerdictTest): a sample's verdict replaces it only once it has held
 * for [holdMs], so a verdict never flaps from one second to the next. Right after the game's target changes (Bayonetta
 * capping itself at 30 for a cutscene and back at 60 for play) the frame rate takes a few seconds to follow, and for
 * those seconds it reads "behind" the new target or above it: the verdict stays as it was for [settleMs]. The first
 * verdict, and one after waiting or without access, shows at once; a new reading of the same kind updates its figures.
 */
class VerdictHold(private val holdMs: Long = 2_500, private val settleMs: Long = 4_000) {
    private var shown: Verdict? = null
    private var nextKind: VerdictKind? = null
    private var nextSince = 0L
    private var lastTarget: Float? = null
    private var targetAt = Long.MIN_VALUE / 2

    fun reset() { shown = null; nextKind = null; lastTarget = null; targetAt = Long.MIN_VALUE / 2 }

    /** The verdict to show at [now] (ms) for this sample's [v], the game's target being [target]. */
    fun next(now: Long, v: Verdict, target: Float?): Verdict {
        val t = lastTarget
        if (target != null && t != null && kotlin.math.abs(target - t) > 0.5f) targetAt = now
        if (target != null) lastTarget = target
        val s = shown
        if (s == null || s.kind == v.kind || s.kind == VerdictKind.Waiting || s.kind == VerdictKind.NoAccess) {
            nextKind = null
            shown = v
            return v
        }
        if (now - targetAt < settleMs) { nextKind = null; return s }
        if (nextKind != v.kind) { nextKind = v.kind; nextSince = now }
        if (now - nextSince < holdMs) return s
        nextKind = null
        shown = v
        return v
    }
}

object Verdicts {
    const val GPU_FULL = 90
    const val CORE_FULL = 0.9f
    const val ALL_FULL = 0.8f

    fun judge(v: VerdictIn): Verdict {
        val s = v.stats
        val fg = v.generatedFps != null
        // Real frames only: with frame generation on, the display's count less the made-up frames.
        val fps = v.gameFps ?: s?.fps?.let { if (fg) (it - v.generatedFps!!).coerceAtLeast(0f) else it }
        if (s == null && v.gameFps == null) {
            return Verdict(if (!v.access) VerdictKind.NoAccess else if (v.stale) VerdictKind.Paused else VerdictKind.Waiting)
        }
        if (v.stale) return Verdict(VerdictKind.Paused)
        val target = v.gameTarget?.takeIf { it > 0f } ?: s?.target?.takeIf { it > 0f }?.let { if (fg) it / PeanutsFrames.fgFactor(fps, s.fps) else it }
        // Behind the target the sampler holds (TargetTracker: the game's beat, not the rate now), else the cadence's.
        val behind = if (fps != null && target != null) fps < target * 0.93f else s?.behind == true
        val peanuts = v.peanutsBottleneck?.uppercase()
        if (v.thermalStatus >= 2 || peanuts == "THROTTLING" || (behind && (v.gpuThermalLevel ?: 0) > 0 && (v.gpuBusy ?: 0) >= GPU_FULL)) {
            return Verdict(VerdictKind.Thermal, mhz = v.gpuMhz, fps = fps)
        }
        if (behind) {
            when (peanuts) {
                "COMPILING" -> return Verdict(VerdictKind.Compiling, fps = fps)
                "MEMORY" -> return Verdict(VerdictKind.Memory, fps = fps)
                "GPU-BOUND", "GPU_BOUND" -> return gpu(v, fps)
                "CPU-BOUND", "CPU_BOUND" -> return cpu(v, fps) ?: Verdict(VerdictKind.CpuAll, fps = fps)
            }
            val p = v.pressure
            if ((p != null && (p.full10 >= 5f || p.some10 >= 25f)) || (v.memAvailable != null && v.memAvailable < 0.06f)) {
                return Verdict(VerdictKind.Memory, fps = fps)
            }
            if ((v.gpuBusy ?: 0) >= GPU_FULL) return gpu(v, fps)
            cpu(v, fps)?.let { return it }
            return Verdict(VerdictKind.Waits, fps = fps)
        }
        // The display's rhythm interleaves made-up frames with frame generation on: then only Peanuts+' own counts (a
        // stutter on screen is one either way).
        val offCadence = if (fg) v.gameOffCadence ?: 0f else s?.offCadence ?: 0f
        if (offCadence >= 0.15f || (s != null && s.stutters >= 2)) return Verdict(VerdictKind.Uneven, fps = fps)
        return Verdict(VerdictKind.Smooth, fps = fps)
    }

    private fun gpu(v: VerdictIn, fps: Float?): Verdict {
        val mhz = v.gpuMhz
        val max = v.gpuMaxMhz
        val low = mhz != null && max != null && max > 0 && mhz < max * 0.8f
        return Verdict(if (low) VerdictKind.GpuHeldLow else VerdictKind.GpuBound, mhz = mhz, fps = fps)
    }

    /** One core full while the rest idle along (a game's main thread), or all of them busy; null when neither. */
    private fun cpu(v: VerdictIn, fps: Float?): Verdict? {
        if (v.cores.isEmpty()) return null
        val top = v.cores.maxBy { it.load }
        val others = v.cores.filter { it !== top }
        val rest = if (others.isEmpty()) 0f else others.map { it.load }.average().toFloat()
        if (top.load >= CORE_FULL && rest < 0.6f) return Verdict(VerdictKind.CpuSingle, core = top.id, ghz = top.khz?.let { it / 1e6f }, fps = fps)
        if (v.cores.map { it.load }.average() >= ALL_FULL) return Verdict(VerdictKind.CpuAll, fps = fps)
        return null
    }
}
