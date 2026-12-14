package io.github.zahakj.tandem.audio

import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import io.github.zahakj.tandem.Shell
import io.github.zahakj.tandem.monitor.AynKeys
import io.github.zahakj.tandem.monitor.DeviceLink
import io.github.zahakj.tandem.monitor.DevicePlan
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * The volume keys move the bottom screen's volume too, on a handheld that has one (AYN's, see [DualVolume]). Android
 * still gets every key and moves its own volume as always; this only follows. Fed by Tandem's key service (any app in
 * front, a game too) and by Tandem's own windows (when the service is off); [DualVolume.Once] keeps a press seen by
 * both from counting twice. Does nothing where the setting doesn't exist or Shizuku can't write it.
 */
object VolumeKeys {
    private const val TAG = "Tandem"

    /** Presses this close together are written as one change, and AYN gets this long to move the level itself. */
    private const val SETTLE_MS = 150L

    private val worker = Executors.newSingleThreadScheduledExecutor { r -> Thread(r, "tandem-volume").apply { isDaemon = true } }
    private val once = DualVolume.Once()
    private val follower = DualVolume.Follower(DevicePlan.BOTTOM_VOLUME_MAX)

    private val lock = Any()
    private var steps = 0
    private var before: Int? = null
    private var mediaBefore: Int? = null
    private var waiting = false

    /** Tandem's last write: worker thread only. */
    private var wrote: Int? = null

    /** Volume keys down right now: while one is held, Android ramps its volume with no press for each step. */
    private val held = HashSet<Int>()

    /** When the last volume press came: a key-up that never arrives can't keep a run open past [HOLD_MAX_MS]. */
    private var lastDown = 0L
    private const val HOLD_MAX_MS = 5000L

    /** Looks with the media volume standing still and no key held, in the run so far: two end it. */
    private var still = 0

    /** A key on its way to Android: a volume press is followed on the bottom screen. Never keeps the key. */
    fun onKey(ctx: Context, e: KeyEvent) {
        val dir = DualVolume.direction(e.keyCode)
        if (dir == 0) return
        if (e.action == KeyEvent.ACTION_UP || e.isCanceled) { synchronized(lock) { held.remove(e.keyCode) }; return }
        if (e.action != KeyEvent.ACTION_DOWN || !once.first(e.keyCode, e.downTime, e.repeatCount)) return
        val app = ctx.applicationContext
        synchronized(lock) {
            held.add(e.keyCode)
            lastDown = android.os.SystemClock.uptimeMillis()
            steps += dir
            still = 0
            if (waiting) return
            waiting = true
            // The first press of a run: the level before anyone (AYN included) moved it for these keys.
            before = bottom(app)
            mediaBefore = media(app)
        }
        schedule(app)
    }

    private fun schedule(app: Context) {
        worker.schedule({ runCatching { flush(app) }.onFailure { Log.w(TAG, "Volume keys: couldn't follow on the bottom screen", it); synchronized(lock) { waiting = false } } }, SETTLE_MS, TimeUnit.MILLISECONDS)
    }

    /**
     * Follows the run so far. A held key keeps the run open (Android, and AYN, ramp the volume while it is down and
     * may send no repeats), and so does a volume still moving: the bottom follows the media volume each look until
     * both stop, not only the presses seen.
     */
    private fun flush(app: Context) {
        val presses: Int
        val from: Int?
        val mediaFrom: Int?
        synchronized(lock) { presses = steps; from = before; mediaFrom = mediaBefore; steps = 0 }
        val mediaNow = media(app)
        // As far as Android's own volume moved: a press that only showed AYN's panel moves nothing.
        val n = DualVolume.steps(presses, mediaFrom, mediaNow)
        var at = from
        if (from != null && n != 0) at = follow(app, from, n)
        synchronized(lock) {
            val holding = held.isNotEmpty() && android.os.SystemClock.uptimeMillis() - lastDown < HOLD_MAX_MS
            if (n == 0 && !holding) still++ else still = 0
            // Not a handheld with a bottom-screen volume, or nothing moving and no key down: the run is over.
            if (at == null || still >= 2) { before = null; mediaBefore = null; waiting = false; still = 0; return }
            before = at
            mediaBefore = mediaNow
        }
        schedule(app)
    }

    /** Moves the bottom level [n] steps from [from] unless someone else moved it; the level it is at afterwards. */
    private fun follow(app: Context, from: Int, n: Int): Int? {
        val now = bottom(app) ?: return null
        // Only the write just before can have landed after this run began.
        val mine = wrote
        wrote = null
        if (DualVolume.movedByOthers(from, now, mine)) {
            Log.i(TAG, "Volume keys: the bottom screen's volume already moved ($from to $now), leaving it")
            return now
        }
        val topMax = runCatching { app.getSystemService(AudioManager::class.java).getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        val to = follower.next(now, n, topMax)
        if (to == now || !Shell.ready()) return now
        if (DeviceLink.put(listOf(AynKeys.BOTTOM_VOLUME to to.toString()))) { wrote = to; return to }
        return now
    }

    /** Android's media volume now, or null when it can't be read. */
    private fun media(ctx: Context): Int? =
        runCatching { ctx.getSystemService(AudioManager::class.java).getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrNull()

    /** AYN's bottom-screen volume now, or null where there isn't one. */
    private fun bottom(ctx: Context): Int? =
        try { Settings.System.getInt(ctx.contentResolver, AynKeys.BOTTOM_VOLUME) } catch (_: Throwable) { null }
}
