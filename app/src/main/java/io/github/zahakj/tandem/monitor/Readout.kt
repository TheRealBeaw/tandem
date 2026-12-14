package io.github.zahakj.tandem.monitor

/*
 * The frame rate the panel leads with, held steady (pure, tested in ReadoutTest).
 *
 * Samples come and go: the game pauses a moment, a frame record arrives late, Peanuts+' file misses a beat. Shown raw,
 * the number and the whole page flipped between a game and no game. Instead the last real reading stays up, marked
 * stale, for as long as the same app is still in front; only another app in front (or Tandem's own) ends it. The game's
 * own count (Peanuts+) is kept for a while after its file goes quiet before the display's count takes over, so the
 * figure doesn't jump between the two.
 *
 * The figure is always of real frames: with frame generation on, its made-up frames go in [Readout.generated], beside
 * it, never in it.
 */

/**
 * What the panel shows: the rate, whether the game counted it, whether it is the last reading held over, and the rate
 * real frames aim at. [generated]: frame generation's made-up frames a second, shown apart (null: it is off).
 */
data class Readout(val fps: Float, val game: Boolean, val stale: Boolean, val target: Float?, val generated: Float? = null, val cap: Boolean = false) {
    val fg: Boolean get() = generated != null
}

class ReadoutHold(private val gameGraceMs: Long = 8_000) {
    private var last: Readout? = null
    private var lastPkg: String? = null
    private var lastGameAt = Long.MIN_VALUE / 2

    fun reset() { last = null; lastPkg = null; lastGameAt = Long.MIN_VALUE / 2 }

    /** The next reading from [s], live when its frames are being timed now (not waiting, paused or without access). */
    fun next(s: Snapshot): Readout? {
        val k = s.verdict.kind
        return next(s, s.timed && !s.stale && k != VerdictKind.Waiting && k != VerdictKind.NoAccess && k != VerdictKind.Paused)
    }

    /**
     * The next reading from [s]: real frames only (the game's own, else the display's less any generated frames),
     * aiming at the real frames' target, else (frame generation off) the refresh rate. [live]: frames are being timed now.
     */
    fun next(s: Snapshot, live: Boolean): Readout? = next(
        live, s.peanuts?.realFps ?: s.content, PeanutsFrames.real(s.peanuts, s.frames?.fps),
        s.target ?: s.refreshHz.takeIf { it > 0f && !s.fg }, s.pkg, s.at, s.generated,
        TargetTracker.said(s.peanuts?.capFps, s.peanuts?.interval)?.takeIf { s.refreshHz <= 0f || it < s.refreshHz * 0.95f },
    )

    /**
     * The next reading, from a sample at [now] (ms): [live] when frames are being timed now, [gameFps] / [displayFps]
     * the two counts (either may be missing; neither holds generated frames), [target] the rate aimed at, [pkg] the app
     * in front, [generated] frame generation's made-up frames a second, [cap] a cap the game itself set under the
     * screen's rate (Peanuts+' cap_fps or present interval: Bayonetta's 30 in a cutscene). Null: nothing to show.
     *
     * Calm: the figure moves only by [STEP] or more (59.4 and 59.6 don't flip 59 and 60), and under a cap the game set
     * it never reads above it, as the count over the last seconds catches up with the cap (no "45 of 30").
     */
    fun next(live: Boolean, gameFps: Float?, displayFps: Float?, target: Float?, pkg: String?, now: Long, generated: Float? = null, cap: Float? = null): Readout? {
        if (pkg != null && lastPkg != null && pkg != lastPkg) reset()
        val held = last
        if (live && (gameFps != null || displayFps != null)) {
            val capped = cap != null && target != null && kotlin.math.abs(target - cap) <= 0.5f
            fun calm(fps: Float): Float {
                val f = if (capped) minOf(fps, cap!!) else fps
                val was = held?.takeIf { !it.stale }?.fps ?: return f
                return if (kotlin.math.abs(f - was) < STEP) was else f
            }
            val r = when {
                gameFps != null -> { lastGameAt = now; Readout(calm(gameFps), true, false, target, generated, capped) }
                // The game's own count went quiet a moment ago: keep its last figure rather than jump to the display's.
                held != null && held.game && now - lastGameAt <= gameGraceMs -> held.copy(stale = true)
                else -> Readout(calm(displayFps!!), false, false, target, generated, capped)
            }
            last = r
            if (pkg != null) lastPkg = pkg
            return r
        }
        val l = last ?: return null
        return l.copy(stale = true)
    }

    companion object {
        /** The least change the figure makes (fps): smaller wobbles keep the figure shown. */
        const val STEP = 0.75f
    }
}
