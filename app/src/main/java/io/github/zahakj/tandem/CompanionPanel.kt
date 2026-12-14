package io.github.zahakj.tandem

import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.zahakj.tandem.monitor.OverlayOwner
import io.github.zahakj.tandem.monitor.Pad
import io.github.zahakj.tandem.ui.CompanionScreen
import io.github.zahakj.tandem.ui.TandemTheme

/**
 * Whether the held-up panel's controller has gone to the game (plain, tested in CompanionPanelTest): it has it ([keys],
 * no note being [typing]), its companion became the activity keys go to once it took it ([topSeen]) and no longer is
 * ([topNow]: the top screen was touched), and the panel's own way in, which can pass the top through a trampoline,
 * is over ([sinceTakeMs]).
 */
object PanelKeys {
    const val GRACE_MS = 1_500L

    fun leftForGame(keys: Boolean, typing: Boolean, topSeen: Boolean, topNow: Boolean, sinceTakeMs: Long): Boolean =
        keys && !typing && topSeen && !topNow && sinceTakeMs >= GRACE_MS
}

/*
 * The companion held up: Tandem's one place on the bottom screen during play, over whatever is there.
 *
 * The middle button (or the Monitor shortcut picked on another handheld) opens the companion (or, as the player chose,
 * straight its Monitor view). The companion activity can't do that by itself: an emulator that draws its own bottom screen does it in a
 * Presentation window (Peanuts+), and Android stacks those over every activity on that display, so the companion would
 * open unseen underneath. So the companion draws itself in a window of its own above it (an app overlay, as Tandem
 * Monitor's window was), takes the controller while it is up, and gives it back to the game when it goes:
 *
 * - Monitor ⇄ the companion: the companion's Monitor card, and the Monitor's Companion button (or B) back.
 * - Leaving (the middle button again, B on the companion): the window goes, the controller goes back to the game, and
 *   the bottom screen is what it was: the emulator's own screen where it draws one, the companion or the art where it
 *   doesn't. A companion opened only for this (a game whose emulator uses both screens, CompanionMode off) closes.
 *
 * The controller: while it is held up the window has the focus, the screen's own as any app's (its D-pad, a hat on the
 * Thor, the stick and every button arrive as they would at an app; Tandem's accessibility service still passes the
 * buttons on when the focus is late). Its task comes to the front of the bottom screen for that, over an app opened
 * there. When it goes (or lets go) the game is brought to the front again, which gives it the focus back: the
 * companion activity underneath never takes the focus, so it must never be left the focused app with no window to
 * take keys (Android then calls Tandem not responding after five seconds of a key waiting: seen 2026-12-05).
 *
 * It must never wedge (on 2026-12-05 one stayed up, frozen and deaf, until Tandem was killed). So:
 * - The window has a lifecycle of its own (OverlayOwner), resumed while it shows: Compose stops drawing a window whose
 *   lifecycle is stopped, and the activity underneath is stopped whenever something covers it.
 * - The controller comes through Tandem's accessibility service ([onServiceKey]): the window never takes the focus,
 *   the game keeps it, and nothing (no shell, no Shizuku, no tap on the screen) has to move it back. Only without that
 *   service does the window take the focus, the old way (a tap through the shell), and hand it back when it goes.
 * - A watchdog: held with the controller and untouched for [IDLE_MS], the controller goes back to the game (the panel
 *   stays, watching); the screen going off, the activity going or the window lost close it; and if Tandem's main
 *   thread stops answering for [WEDGED_MS] while it is up, the process ends, which takes the window with it.
 *
 * While it is held up, the activity underneath draws nothing (one companion composed at a time), and nothing samples
 * unless the Monitor view shows.
 */
class CompanionPanel(private val a: CompanionActivity) {
    /** Held up over the bottom screen. */
    var up by mutableStateOf(false)
        private set

    /** It has the controller (B, the D-pad and the shoulders work here). */
    var keys by mutableStateOf(false)
        private set

    /** The emulator draws its own bottom screen under this one: leaving shows it again. */
    var overGame by mutableStateOf(false)
        internal set

    /** For the screenshots (no window there): drawn as if it had the controller, over a game's own screen or not. */
    internal fun preview(over: Boolean) { keys = true; overGame = over }

    private var frame: KeyFrame? = null
    private var owner: OverlayOwner? = null
    /** The controller reaches the panel through the accessibility service, not the window's focus. */
    private var routed = false
    private var touchedAt = 0L
    /** When the panel last took the controller ([takeKeys]), and whether its companion has been the top one since. */
    @Volatile private var takenAt = 0L
    @Volatile private var topSeen = false
    private val wm get() = a.windowContext().getSystemService(WindowManager::class.java)

    /** Holds the companion up with the controller. False when Android refuses the window (no permission to draw over apps). */
    fun open(): Boolean {
        if (frame != null) { takeKeys(); return true }
        if (!android.provider.Settings.canDrawOverlays(a)) return false
        val ctx = a.windowContext()
        val o = OverlayOwner()
        val compose = ComposeView(ctx).apply {
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            // The companion's screens look for their activity in the context (QuickBar, LeaveRow…): the window's own
            // context is a WindowContext, which once crashed Tandem here.
            setContent { CompositionLocalProvider(LocalContext provides a) { TandemTheme { a.info.value?.let { CompanionScreen(it, a, held = true) } } } }
        }
        // Compose looks its owners up from the window's root view, which is this frame, not the ComposeView.
        val f = KeyFrame(ctx).apply {
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            addView(compose)
        }
        keys = true
        routed = ControllerHomeService.instance != null
        o.start()
        val ok = runCatching { wm.addView(f, params()) }.onFailure { Log.w(TAG, "Companion panel window refused", it) }.isSuccess
        if (!ok) { keys = false; o.stop(); return false }
        frame = f
        owner = o
        up = true
        // A short way in: it rises a little as it fades up.
        if (moving()) {
            f.alpha = 0f
            f.translationY = 16f * f.resources.displayMetrics.density
            f.animate().alpha(1f).translationY(0f).setDuration(200).setInterpolator(android.view.animation.DecelerateInterpolator()).start()
        }
        active = this
        touched()
        hideBars()
        takeKeys()
        Watchdog.start(this)
        Log.i(TAG, "Companion panel up (controller through ${if (routed) "the accessibility service" else "the window's focus"})")
        return true
    }

    /** The window goes and the controller goes back to the game. */
    fun close() {
        val f = frame ?: return
        frame = null
        keys = false
        up = false
        if (active === this) active = null
        typing = false
        val o = owner
        owner = null
        val gone = { runCatching { wm.removeViewImmediate(f) }; o?.stop() }
        // A short way out (it sinks a little as it fades); still with Reduce motion, at once.
        if (moving() && f.isAttachedToWindow) {
            f.animate().alpha(0f).translationY(12f * f.resources.displayMetrics.density).setDuration(150)
                .withEndAction { gone() }.start()
        } else gone()
        handBack()
    }

    private fun moving() = !io.github.zahakj.tandem.ui.Themes.still && !io.github.zahakj.tandem.data.Store.settings.reduceMotion

    /**
     * Keeps the panel up but gives the controller back to the game (the Monitor's Watch). [handBack] false: the game
     * has the keys already (the top screen was touched), nothing to move.
     */
    fun release(handBack: Boolean = true) {
        if (!keys) return
        keys = false
        relayout()
        if (handBack) handBack()
    }

    /**
     * The companion underneath stopped being the activity keys go to (CompanionActivity.onTopResumedActivityChanged):
     * the top screen was touched, and the game has the keys again. The panel lets go of the controller, or Tandem's
     * accessibility service would go on taking every button for it ([onServiceKey]), the game getting none of them
     * until the idle watch ran out (each button counted as use: seen 2026-12-13). Checked again a moment later, past
     * the panel's own way in ([PanelKeys.GRACE_MS]): its focus moves can pass the top through another activity.
     */
    fun topLost() {
        val f = frame ?: return
        val wait = maxOf(LOST_CHECK_MS, takenAt + PanelKeys.GRACE_MS - SystemClock.uptimeMillis())
        main.postDelayed({ if (frame === f) checkTop() }, wait)
    }

    /** The companion became the activity keys go to (the panel's focus move landed). */
    fun topGained() { if (keys) topSeen = true }

    private fun checkTop() {
        if (!PanelKeys.leftForGame(keys, typing, topSeen, a.topResumedNow, SystemClock.uptimeMillis() - takenAt)) return
        Log.i(TAG, "Companion panel: the top screen took the keys, the controller goes back to the game")
        release(handBack = false)
    }

    /** Takes the controller again (the middle button pressed while it is up without it). */
    fun takeKeys() {
        val f = frame ?: return
        touched()
        takenAt = SystemClock.uptimeMillis()
        topSeen = a.topResumedNow
        // The accessibility service may have come (or gone) since the window opened.
        val route = ControllerHomeService.instance != null
        if (!keys || route != routed) { keys = true; routed = route; relayout() }
        focusHere(f)
    }

    /**
     * Moves the focus here: the companion's task to the front of its screen (over an app opened there), and a touch on
     * this window's corner through the shell, as a finger would (the window swallows it). Android gives the keys to
     * the screen touched last, and on it to this window, focusable: so the D-pad reaches it however the pad sends it
     * (on the Thor, as a hat, which no accessibility service sees). Without the shell, [FocusTrampoline] does it.
     */
    private fun focusHere(f: KeyFrame) {
        val id = a.displayId()
        val app = a.applicationContext
        Thread({
            GameCompanion.toFront(app)
            Thread.sleep(150)
            if (frame !== f || !keys) return@Thread
            if (FocusCatcher.able()) {
                f.swallowUntil = SystemClock.uptimeMillis() + 1_500
                FocusCatcher.tap(id, 2, 2)
            } else {
                // No shell: an activity started down here brings the screen up, and this window, focusable, has the keys.
                FocusTrampoline.start(app, id)
            }
        }, "companion-panel-keys").start()
    }

    /** A note being typed: the window takes the focus for the keyboard (a tap through the shell moves it here when it can). */
    private var typing = false

    fun typing(on: Boolean) {
        val f = frame ?: return
        typing = on
        relayout()
        if (on && !f.hasWindowFocus()) focusHere(f)
    }

    /** A touch or a button in the panel: the idle watch starts over. */
    fun touched() { touchedAt = SystemClock.uptimeMillis() }

    private fun relayout() {
        val f = frame ?: return
        runCatching { wm.updateViewLayout(f, params()) }
        hideBars()
    }

    private fun params(): WindowManager.LayoutParams {
        var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        // The focus while it has the controller (or a note is typed); watching, the game keeps it.
        if (!typing && !keys) flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.OPAQUE,
        ).apply {
            title = "Tandem companion"
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }

    private fun hideBars() {
        runCatching {
            frame?.windowInsetsController?.let {
                it.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                it.hide(android.view.WindowInsets.Type.systemBars())
            }
        }
    }

    /** The game's window to the front again, which takes the controller back (see [CompanionActivity.refocusGame]). */
    private fun handBack() = a.refocusGame()

    /** The watchdog's look, on the main thread, about once a second while it is up. */
    private fun check(now: Long) {
        val f = frame ?: return
        val why = when {
            a.isDestroyed || a.isFinishing -> "its companion is gone"
            !f.isAttachedToWindow && now - openedAt(f) > 3_000 -> "its window is gone"
            a.getSystemService(PowerManager::class.java)?.isInteractive == false -> "the screen went off"
            runCatching { android.provider.Settings.System.getInt(a.contentResolver, io.github.zahakj.tandem.monitor.AynKeys.SCREENS, 0) }.getOrDefault(0) == 1 -> "the bottom screen went off"
            else -> null
        }
        if (why != null) { Log.i(TAG, "Companion panel closed: $why"); close(); return }
        if (keys && now - touchedAt > IDLE_MS) { Log.i(TAG, "Companion panel untouched for ${IDLE_MS / 1000} s: the controller goes back to the game"); release() }
    }

    private fun openedAt(f: KeyFrame) = f.createdAt

    /** The window's root: the controller's buttons for the panel, the rest to Compose. */
    private inner class KeyFrame(ctx: android.content.Context) : FrameLayout(ctx) {
        val createdAt = SystemClock.uptimeMillis()
        @Volatile var swallowUntil = 0L

        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            touched()
            if (a.panelKey(event)) return true
            return passOn(event)
        }

        override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
            // The shell's tap that brought the keys here, not the player's.
            if (SystemClock.uptimeMillis() < swallowUntil && ev.x < 12f && ev.y < 12f) {
                if (ev.actionMasked == MotionEvent.ACTION_UP) swallowUntil = 0L
                return true
            }
            touched()
            a.wake()
            // Touched while watching: the panel is being used again, with the controller.
            if (!keys && ev.actionMasked == MotionEvent.ACTION_DOWN) takeKeys()
            return super.dispatchTouchEvent(ev)
        }

        private val stick = io.github.zahakj.tandem.monitor.StickPad()

        /**
         * The D-pad as a hat (as an Xbox-style pad sends it) and the left stick: a press of the matching direction when
         * one is pushed past half way, once per push; never on to the game while the panel has the controller.
         */
        override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
            if (keys && ev.isFromSource(android.view.InputDevice.SOURCE_JOYSTICK) && ev.actionMasked == MotionEvent.ACTION_MOVE) {
                touched()
                val pads = stick.feed(
                    ev.getAxisValue(MotionEvent.AXIS_HAT_X), ev.getAxisValue(MotionEvent.AXIS_HAT_Y),
                    ev.getAxisValue(MotionEvent.AXIS_X), ev.getAxisValue(MotionEvent.AXIS_Y),
                )
                for (p in pads) {
                    val code = io.github.zahakj.tandem.monitor.Pad.keyCode(p)
                    a.panelKey(KeyEvent(KeyEvent.ACTION_DOWN, code))
                    a.panelKey(KeyEvent(KeyEvent.ACTION_UP, code))
                }
                return true
            }
            return super.dispatchGenericMotionEvent(ev)
        }

        /** A key that the panel leaves to its screens (a page's own D-pad focus): A presses as Enter would. */
        fun passOn(event: KeyEvent): Boolean {
            // Keys handed on by hand don't take the window out of touch mode as real ones would, and in touch mode
            // Compose's buttons can't hold the focus: a page's D-pad and A would find nothing. Out of it, then.
            if (isInTouchMode) runCatching { getChildAt(0)?.requestFocusFromTouch() }
            val e = if (event.keyCode == KeyEvent.KEYCODE_BUTTON_A) KeyEvent(event.downTime, event.eventTime, event.action, KeyEvent.KEYCODE_DPAD_CENTER, event.repeatCount) else event
            return super.dispatchKeyEvent(e)
        }

        override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
            super.onWindowFocusChanged(hasWindowFocus)
            if (hasWindowFocus) hideBars()
        }
    }

    /**
     * Keeps an eye on the panel from outside the main thread: a beat posted to the main thread every second, and a
     * thread that checks it came. A main thread silent for [WEDGED_MS] while the panel is up ends the process (Android
     * removes the window with it, the controller goes back to the game, and the companion comes back by itself), so a
     * frozen panel can never sit on the bottom screen. The thread's own sleep is checked too: when the whole process was
     * frozen (Android's freezer, the handheld asleep), nothing is judged until it has run normally again.
     */
    private object Watchdog {
        private val main = Handler(Looper.getMainLooper())
        @Volatile private var beatAt = 0L
        @Volatile private var thread: Thread? = null

        private val beat = object : Runnable {
            override fun run() {
                val p = active ?: return
                val now = SystemClock.uptimeMillis()
                beatAt = now
                p.check(now)
                if (active != null) main.postDelayed(this, BEAT_MS)
            }
        }

        fun start(p: CompanionPanel) {
            beatAt = SystemClock.uptimeMillis()
            main.removeCallbacks(beat)
            main.postDelayed(beat, BEAT_MS)
            if (thread?.isAlive == true) return
            thread = Thread({
                var last = SystemClock.uptimeMillis()
                while (active != null) {
                    try { Thread.sleep(BEAT_MS) } catch (_: InterruptedException) { break }
                    val now = SystemClock.uptimeMillis()
                    val slept = now - last
                    last = now
                    // This thread was held up as well: the whole process was, not the main thread alone.
                    if (slept > BEAT_MS * 3) { beatAt = now; continue }
                    if (active != null && now - beatAt > WEDGED_MS) {
                        Log.e(TAG, "Companion panel: Tandem's main thread hasn't answered for ${now - beatAt} ms; ending the process so the panel goes")
                        android.os.Process.killProcess(android.os.Process.myPid())
                    }
                }
            }, "companion-panel-watchdog").apply { isDaemon = true; start() }
        }
    }

    companion object {
        private const val TAG = "Tandem"
        /** Held with the controller and untouched this long: the controller goes back to the game. */
        const val IDLE_MS = 90_000L
        /** The main thread silent this long while the panel is up: wedged. */
        const val WEDGED_MS = 8_000L
        private const val BEAT_MS = 1_000L
        /** The top lost: looked at again this much later, so a passing activity of Tandem's is not taken for a touch. */
        private const val LOST_CHECK_MS = 300L
        private val main by lazy { Handler(Looper.getMainLooper()) }

        /** The panel up now, if any (one at a time: one companion). */
        @Volatile private var active: CompanionPanel? = null

        /** Keys the panel never takes: the guide button (Home), volume, power. */
        private fun theirs(code: Int) = code == KeyEvent.KEYCODE_BUTTON_MODE || code == KeyEvent.KEYCODE_HOME ||
            code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN || code == KeyEvent.KEYCODE_VOLUME_MUTE || code == KeyEvent.KEYCODE_POWER

        /**
         * A key Tandem's accessibility service sees before the game does: while the panel is up with the controller,
         * every controller button is the panel's (the game gets none of them), and true is returned. Otherwise false,
         * and the key goes on as if the panel weren't there.
         */
        fun onServiceKey(e: KeyEvent): Boolean {
            val p = active ?: return false
            if (!p.keys || !p.routed || theirs(e.keyCode)) return false
            // The top screen has the keys again (touched) and the callback hasn't let go yet: this one is the game's.
            if (PanelKeys.leftForGame(p.keys, p.typing, p.topSeen, p.a.topResumedNow, SystemClock.uptimeMillis() - p.takenAt)) {
                Handler(Looper.getMainLooper()).post { if (active === p) p.checkTop() }
                return false
            }
            if (Pad.of(e.keyCode) == null && !KeyEvent.isGamepadButton(e.keyCode)) return false
            // A key the panel leaves to its page (notes: the D-pad and A move its own focus) goes into the window.
            fun deliver(k: KeyEvent) { p.touched(); if (!p.a.panelKey(k)) p.frame?.passOn(k) }
            if (Looper.myLooper() == Looper.getMainLooper()) deliver(e)
            else {
                val copy = KeyEvent(e)
                Handler(Looper.getMainLooper()).post { if (active === p) deliver(copy) }
            }
            return true
        }

        /** The shell command whose output [gameDrawsHere] reads. */
        const val WINDOWS = "dumpsys window windows"

        private val header = Regex("""Window\{\S+ u\d+ ([^\s}/]+)[^}]*\}""")
        private val display = Regex("""mDisplayId=(\d+)""")

        /**
         * Whether the game ([pkg]) has a window of its own on display [displayId] in a `dumpsys window windows` text: the
         * emulator draws its own bottom screen there (a Presentation, or an activity of its own).
         */
        fun gameDrawsHere(dump: String?, pkg: String?, displayId: Int): Boolean {
            if (dump == null || pkg.isNullOrEmpty()) return false
            var owner: String? = null
            for (line in dump.lineSequence()) {
                header.find(line)?.let { owner = it.groupValues[1]; return@let }
                if (owner == pkg) display.find(line)?.let { if (it.groupValues[1].toIntOrNull() == displayId) return true; owner = null }
            }
            return false
        }
    }
}
