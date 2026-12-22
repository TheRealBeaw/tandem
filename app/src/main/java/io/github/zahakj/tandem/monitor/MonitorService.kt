package io.github.zahakj.tandem.monitor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.zahakj.tandem.FocusGuard
import io.github.zahakj.tandem.GameResume
import io.github.zahakj.tandem.LaunchDisplay
import io.github.zahakj.tandem.Processes
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Shell
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.ui.MonitorHub
import io.github.zahakj.tandem.ui.MonitorTheme
import rikka.shizuku.ShizukuProvider
import java.util.concurrent.Executors

/**
 * Tandem's panel, in a process of its own (`:monitor`): a small service that draws the panel (Hub.kt, ui/MonitorHub.kt)
 * as an overlay window on the bottom screen, samples only while that window shows ([Sampler]), and answers the Thor's
 * middle button.
 *
 * It is apart from Tandem's process on purpose: a crash in Tandem's screens can't take the panel down, and one here
 * can't take Tandem down. It loads none of Tandem's stores; its settings are MonitorPrefs' small file. A crash is
 * written down ([MonitorPrefs.writeCrash], shown in System › Monitor) and the process comes back by itself.
 *
 * While the middle button is Tandem's, the service is always up, in the foreground with a silent notification:
 * started with Tandem, at boot and after an update (MonitorStarter), kept by Tandem's binding (MonitorLink) and
 * brought back by Android if it is ever killed (START_STICKY). Up but hidden, it costs next to nothing: no thread, no
 * timer, no sampling; it sleeps in its looper until a broadcast (the middle button, the screen going on or off) or a
 * message from Tandem wakes it.
 */
class MonitorService : Service(), HubHost {
    private val main = Handler(Looper.getMainLooper())
    /** Shell work after a press (AYN's panel, the focus): one at a time, off the main thread. */
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "tandem-monitor-press") }
    private var overlay: Overlay? = null
    private var sampler: Sampler? = null
    private var settings = MonitorSettings()
    private val press = MiddlePress()
    private val kind by lazy { MonitorDevice.kind(this) }

    /** What the middle button does now: AYN's when a picked button (or nothing) opens the monitor instead. */
    private fun middle(): MiddleMode = Shortcuts.middle(settings, kind)
    private val gate = PressGate()
    private var screenOn = true
    private var lastKey: Pair<Int, Long>? = null
    /** When AYN's broadcast last carried a release: then AYN's panel toggled too. */
    @Volatile private var broadcastAt = 0L
    private val hub by lazy { Hub(this, this) }

    /** What the overlay shows. */
    private var snap by mutableStateOf(Snapshot())
    private var lastPress by mutableStateOf<String?>(null)
    /** The game on the companion, read each time the panel opens. */
    private var playing by mutableStateOf<NowPlaying?>(null)
    /** The frame rate held steady across gaps (Readout.kt). */
    private val hold = ReadoutHold()
    private var readout by mutableStateOf<Readout?>(null)
    /** One screen off: our own black window over it (display id to view). */
    private val covers = HashMap<Int, android.view.View>()
    /**
     * The bottom screen is "off" as Tandem's black cover alone: holding the button with no shell (Shizuku down, no
     * root) can't switch AYN's screen mode, so the cover goes up without it, and the next press takes it away.
     */
    private var coverOnly = false
    private var coveredLevel: Int? = null

    private val messenger = Messenger(Handler(Looper.getMainLooper()) { m -> handle(m); true })

    /** Tandem's process, for Shizuku's binder (ShizukuPeers). */
    @Volatile private var peer: Messenger? = null

    override fun onBind(intent: Intent?): IBinder = messenger.binder

    override fun onCreate() {
        super.onCreate()
        val crashed = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { MonitorPrefs.writeCrash(this, e) }
            Log.e(MonitorPrefs.TAG, "Monitor crashed", e)
            // The button goes back to AYN until the panel is up again (only if it was switched off).
            runCatching { AynPanel.restore(this) }
            crashed?.uncaughtException(t, e)
        }
        // Shizuku's binder arrives by itself only in the process that holds its provider: ask for it here.
        runCatching { ShizukuProvider.requestBinderForNonProviderProcess(this) }
        // And from Tandem's process over its link, when that one has it and this one hasn't (ShizukuPeers).
        io.github.zahakj.tandem.ShizukuPeers.ask = { peer?.let { runCatching { it.send(Message.obtain(null, MSG_ASK)) } } }
        settings = MonitorPrefs.load(this)
        // AYN's framework sends the press from the system (uid 1000), so it must stay exported; the signature permission
        // keeps every other app from sending one (AndroidManifest.xml). Ahead of AYN's receiver, should the framework ever
        // send it ordered: then the press can be kept from AYN without touching AYN's panel (the receiver below).
        ContextCompat.registerReceiver(this, middle, IntentFilter().apply { addAction(MIDDLE_ACTION); priority = 999 }, middlePermission(this), null, ContextCompat.RECEIVER_EXPORTED)
        ContextCompat.registerReceiver(this, screen, IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON) }, ContextCompat.RECEIVER_NOT_EXPORTED)
        runCatching { contentResolver.registerContentObserver(Settings.System.getUriFor(AynKeys.SCREENS), false, screensChanged) }
        // The volume keys move both volumes (audio/VolumeKeys.kt): the panel's sliders follow while it's up.
        runCatching { contentResolver.registerContentObserver(Settings.System.getUriFor(AynKeys.BOTTOM_VOLUME), false, levelsChanged) }
        ContextCompat.registerReceiver(this, volumeChanged, IntentFilter(VOLUME_CHANGED), ContextCompat.RECEIVER_EXPORTED)
        applyScreens()
        arm(stop = false)
        Log.i(MonitorPrefs.TAG, "Monitor process up, ${kind}, middle button ${middle()}, shortcut ${Shortcuts.resolve(settings, kind)}")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW -> show(intent.getIntExtra(X_DISPLAY, -1), intent.getStringExtra(X_PKG), controller = false)
            ACTION_HIDE -> hide()
            ACTION_TOGGLE -> toggle(intent.getIntExtra(X_DISPLAY, -1), intent.getStringExtra(X_PKG), controller = false)
            else -> {
                // Started (Tandem, boot, an update, or Android bringing it back): a start in the foreground must show
                // its notification at once, even when the button turned out to be AYN's; arm() takes it away then.
                if (intent?.getBooleanExtra(X_FOREGROUND, false) == true) foreground()
                settings = MonitorPrefs.load(this)
                arm()
            }
        }
        return START_STICKY
    }

    private fun handle(m: Message) {
        val data: Bundle = m.data ?: Bundle()
        when (m.what) {
            MSG_SHOW -> show(data.getInt(X_DISPLAY, -1), data.getString(X_PKG), controller = false)
            MSG_HIDE -> hide()
            MSG_TOGGLE -> toggle(data.getInt(X_DISPLAY, -1), data.getString(X_PKG), controller = false)
            MSG_PREFS -> { settings = MonitorPrefs.load(this); cantShow = false; overlay?.relayout(); arm() }
            MSG_KEY_SEEN -> lastKey = data.getInt(X_CODE) to data.getLong(X_AT)
            MSG_PRESS -> {
                val p = if (data.getBoolean(X_HOLD)) Press.Hold else Press.Tap
                pressed(p, PressSource.Key, data.getLong(X_AT, SystemClock.uptimeMillis()), data.getString(X_PKG))
            }
            MSG_SHORTCUT -> shortcut(data.getString(X_PKG))
            MSG_HELLO -> {
                // Tandem's process, connected: where to answer, and its Shizuku binder when it has one (ShizukuPeers).
                io.github.zahakj.tandem.ShizukuPeers.take(data.getBinder(io.github.zahakj.tandem.ShizukuPeers.X_BINDER), packageName)
                peer = m.replyTo
                io.github.zahakj.tandem.ShizukuPeers.own()?.let { b ->
                    runCatching { peer?.send(Message.obtain(null, MSG_SHIZUKU).apply { this.data = Bundle().apply { putBinder(io.github.zahakj.tandem.ShizukuPeers.X_BINDER, b) } }) }
                }
            }
        }
    }

    // ---- the middle button ----

    private val middle = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val now = SystemClock.uptimeMillis()
            val extras = intent.extras
            val map = extras?.keySet()?.associateWith { @Suppress("DEPRECATION") extras.get(it) }.orEmpty()
            val text = "${intent.action} ${map.entries.joinToString { "${it.key}=${it.value} (${it.value?.javaClass?.simpleName})" }} ordered=$isOrderedBroadcast"
            Log.i(MonitorPrefs.TAG, "Middle button: $text")
            MonitorPrefs.writeLastPress(this@MonitorService, "${System.currentTimeMillis()} $text")
            lastPress = text
            // The key the accessibility service saw just before is the button: learn it once.
            lastKey?.let { (code, at) ->
                MiddleLearn.learn(code, at, now)?.let { k ->
                    if (MonitorPrefs.learnedKey(this@MonitorService) != k) { MonitorPrefs.learnKey(this@MonitorService, k); Log.i(MonitorPrefs.TAG, "Middle button is key $k") }
                }
                lastKey = null
            }
            val action = MiddleExtras.action(map)
            // Sent ordered: every press Tandem answers (Home read fresh) is kept from AYN's receiver, which comes after
            // this one, and AYN's panel is left alone. Sent to all at once (as seen so far), AYN hears it too.
            val kept = isOrderedBroadcast && !cantShow &&
                Shortcuts.middle(settings.copy(home = MonitorPrefs.isHome(this@MonitorService)), kind) == MiddleMode.Monitor
            if (kept) abortBroadcast()
            // A release reached AYN's panel too: it toggled.
            if (action == MiddleExtras.UP && !kept) broadcastAt = now
            val p = press.event(action, now) ?: return
            pressed(p, PressSource.Broadcast, now, null)
        }
    }

    /**
     * One press of the middle button, from the key (Tandem's accessibility service) or AYN's broadcast. A tap opens or
     * closes the panel; a hold turns the bottom screen off, as AYN's own hold does. While the bottom screen is off,
     * a tap brings it back instead (the panel would be hidden under AYN's cover).
     */
    private fun pressed(p: Press, source: PressSource, at: Long, pkg: String?) {
        if (!gate.accept(source, at)) return
        settings = MonitorPrefs.load(this)
        // Tandem stopped (or started) being Home since the last look: the button changes hands before this press counts.
        if ((middle() to settings.home) != armed) arm()
        val mode = middle()
        if (!mode.ours(p)) return
        val screens = runCatching { Settings.System.getInt(contentResolver, AynKeys.SCREENS, 0) }.getOrDefault(0)
        // The screen's state now (Off; else the companion or this panel decide open or close themselves): MiddleMachine.
        val now = if (screens == 1 || coverOnly) Bottom.Off else if (overlay != null) Bottom.Companion else Bottom.Base
        when (MiddleMachine.act(p, now)) {
            BottomAct.ScreenOn -> if (coverOnly) { coverOnly = false; applyScreens() } else worker.execute { DeviceLink.setScreens(this, 0) }
            BottomAct.ScreenOff -> {
                // The companion held up goes too (its watchdog sees the screen off), the panel here at once.
                if (overlay != null) hide()
                worker.execute { if (!DeviceLink.setScreens(this, 1)) main.post { coverOnly = true; applyScreens() } }
            }
            else -> viaCompanion { held ->
                if (!held) toggle(-1, pkg, controller = true)
                settle(at)
            }
        }
    }

    /**
     * The picked button's gesture (Open the Monitor with, Shortcut.kt): the panel opens or closes, as a press of the
     * middle button does. While the Thor's bottom screen is off it comes back instead, the panel being under the cover.
     */
    private fun shortcut(pkg: String?) {
        settings = MonitorPrefs.load(this)
        if (!Shortcuts.resolve(settings, kind).keyActive) return
        val screens = if (kind == DeviceKind.Thor) runCatching { Settings.System.getInt(contentResolver, AynKeys.SCREENS, 0) }.getOrDefault(0) else 0
        if (coverOnly) { coverOnly = false; applyScreens(); return }
        if (screens == 1) { worker.execute { DeviceLink.setScreens(this, 0) }; return }
        viaCompanion { held ->
            if (held) return@viaCompanion
            toggle(-1, pkg, controller = true)
            // No AYN broadcast goes with this key, so nothing to close: the panel takes the controller once it is up.
            worker.execute { Thread.sleep(150); main.post { overlay?.takeKeys() } }
        }
    }

    /**
     * A press for the panel goes to the game's companion first (Tandem's process, GameCompanion.panelPress): on a
     * second screen it holds itself up on its Monitor view, so the Monitor and the companion are one place. [done] runs
     * on the main thread with true when it did; false (no game, one screen, Tandem's process not answering in time,
     * or this panel already up) leaves the press to this window. Tandem's process answers within milliseconds.
     */
    private fun viaCompanion(done: (Boolean) -> Unit) {
        if (overlay != null) { done(false); return }
        val once = java.util.concurrent.atomic.AtomicBoolean(false)
        val finish = { held: Boolean -> if (once.compareAndSet(false, true)) done(held) }
        main.postDelayed({ finish(false) }, COMPANION_WAIT_MS)
        runCatching {
            sendOrderedBroadcast(
                Intent(ACTION_PANEL).setPackage(packageName).addFlags(Intent.FLAG_RECEIVER_FOREGROUND).putExtra(X_AT, SystemClock.uptimeMillis()), null,
                object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) = finish(resultCode == PANEL_HELD) },
                main, 0, null, null,
            )
        }.onFailure { finish(false) }
    }

    /**
     * After a press that showed or hid the panel: if AYN's broadcast went out with it, AYN's panel toggled as well,
     * above Tandem's (its window layer is higher than any app's overlay), so it is closed again once AYN would listen
     * ([AynPanel.DEBOUNCE_MS]); then, the panel shown with the controller but without the keys, it is given them.
     */
    private fun settle(at: Long) {
        worker.execute {
            val wait = at + AynPanel.DEBOUNCE_MS + 60 - SystemClock.uptimeMillis()
            if (wait > 0) Thread.sleep(wait)
            if (broadcastAt >= at - 1_000) AynPanel.closeIfOpen(this, AynPanel.action(this, settings, !cantShow) == AynAction.Disable)
            Thread.sleep(150)
            main.post { overlay?.takeKeys() }
        }
    }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            screenOn = intent.action == Intent.ACTION_SCREEN_ON
            // Screen off: nothing samples, nothing draws. Back on: carry on where it was.
            if (!screenOn) sampler?.stop() else if (overlay != null) sampler?.start()
            // Back on: another launcher may have been made Home meanwhile (no broadcast says so): the button and AYN's
            // panel follow now rather than at the next press.
            if (screenOn) { settings = MonitorPrefs.load(this@MonitorService); if ((middle() to settings.home) != armed) arm() }
        }
    }

    /** The button's owner, and whether Tandem was Home, as [arm] last set them up (Home alone can change AYN's panel). */
    private var armed: Pair<MiddleMode, Boolean>? = null

    /**
     * In the foreground while the middle button (or a picked one) is Tandem's, so Android keeps the receiver. Otherwise
     * the service has nothing to wait for: out of the foreground, and stopped when [stop] (not from onCreate, which a
     * start in the foreground still has to answer); Tandem's binding, while it has one, keeps it up until it lets go.
     */
    private fun arm(stop: Boolean = true) {
        armed = middle() to settings.home
        syncAyn()
        val wanted = Shortcuts.needsService(settings, kind) || overlay != null
        if (!wanted) {
            runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
            if (stop) { Log.i(MonitorPrefs.TAG, "Monitor not needed: service stopped"); stopSelf() }
            return
        }
        foreground()
    }

    /** The panel couldn't show its window: the button goes back to AYN until the settings change. */
    @Volatile private var cantShow = false

    /**
     * AYN's panel service as AynPanel.decide has it: switched off only while Tandem is Home, answers the button and the
     * player agreed; switched back on when it is off otherwise; else left alone (no shell at all).
     */
    private fun syncAyn() {
        if (kind != DeviceKind.Thor) return
        val s = settings
        val answers = !cantShow
        if (AynPanel.action(this, s, answers) == AynAction.Leave) return
        // Shizuku reaches a process that has just started a moment later: wait for it rather than leave AYN's panel as it is.
        worker.execute { if (Shell.waitReady(30_000)) AynPanel.sync(this, s, answers) else Log.w(MonitorPrefs.TAG, "No Shizuku: AYN's panel service left as it is") }
    }

    /** One screen went off or came back (the Screens chip, a held middle button). */
    private val screensChanged = object : android.database.ContentObserver(main) {
        override fun onChange(selfChange: Boolean) = applyScreens()
    }

    /** The bottom screen's volume changed (the volume keys, AYN's panel): the panel's sliders follow while it's up. */
    private val levelsChanged = object : android.database.ContentObserver(main) {
        override fun onChange(selfChange: Boolean) { if (overlay != null) hub.levels() }
    }

    /** Android's own volume changed (sent by the system for every stream): the same. */
    private val volumeChanged = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { if (overlay != null) hub.levels() }
    }

    private fun foreground() {
        val ok = runCatching {
            if (Build.VERSION.SDK_INT >= 34) startForeground(NOTE, note(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(NOTE, note())
        }
        ok.onFailure { Log.w(MonitorPrefs.TAG, "Monitor stays in the background: ${it.javaClass.simpleName}") }
    }

    /** Said once per run of the monitor, so a press that can't open anything is never silent, and never nags in play. */
    @Volatile private var toldNoOverlay = false

    /**
     * The button was pressed but Tandem may not draw over apps: a short message now, and a notification that opens
     * Android's screen for the permission (a tap there, not a jump out of the game).
     */
    private fun noOverlayNotice() {
        if (toldNoOverlay) return
        toldNoOverlay = true
        runCatching { android.widget.Toast.makeText(this, Tx.s(R.string.monitor_no_overlay), android.widget.Toast.LENGTH_LONG).show() }
        runCatching {
            val open = android.app.PendingIntent.getActivity(this, 0, MonitorLink.overlaySettings(this), android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT)
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, Tx.s(R.string.monitor_note_channel), NotificationManager.IMPORTANCE_MIN))
            nm.notify(NOTE + 1, Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(Tx.s(R.string.monitor_overlay)).setContentText(Tx.s(R.string.monitor_no_overlay))
                .setStyle(Notification.BigTextStyle().bigText(Tx.s(R.string.monitor_overlay_help)))
                .setContentIntent(open).setAutoCancel(true).build())
        }
    }

    private fun note(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, Tx.s(R.string.monitor_note_channel), NotificationManager.IMPORTANCE_MIN))
        return Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(Tx.s(R.string.monitor_title)).setContentText(Tx.s(if (middle() != MiddleMode.Ayn) R.string.monitor_note_text else R.string.monitor_note_text_key)).setOngoing(true).build()
    }

    // ---- the overlay ----

    /** The panel goes if it is up; else it opens. */
    private fun toggle(display: Int, pkg: String?, controller: Boolean) = if (overlay != null) hide() else show(display, pkg, controller)

    private fun show(display: Int, pkg: String?, controller: Boolean, asked: Boolean = false) {
        if (!Settings.canDrawOverlays(this)) {
            if (asked) { Log.w(MonitorPrefs.TAG, "Monitor can't show: no permission to draw over apps"); cantShow = true; syncAyn(); noOverlayNotice(); return }
            // The shell may allow it (the middle button can come before anything in Tandem asked): once, off this thread.
            Thread({
                Shell.waitReady(2_000)
                Shell.run("appops", "set", packageName, "SYSTEM_ALERT_WINDOW", "allow")
                main.post { show(display, pkg, controller, asked = true) }
            }, "tandem-monitor-allow").start()
            return
        }
        settings = MonitorPrefs.load(this)
        val s = sampler ?: Sampler(this) { taken(it) }.also { sampler = it }
        s.target = pkg
        if (overlay == null) {
            playing = NowPlaying.read(this)
            hub.opened(controller)
            val d = displayFor(display) ?: return
            overlay = runCatching { Overlay(this, d).also { it.open() } }.onFailure { Log.w(MonitorPrefs.TAG, "Monitor window refused", it) }.getOrNull() ?: return
            announce(true)
        } else {
            // Shown again: come back on top.
            overlay?.raise()
        }
        if (screenOn) s.start()
        arm(stop = false)
    }

    /** A new sample: shown as it is, and the frame rate through the hold, so a gap never blanks it. */
    private fun taken(it: Snapshot) {
        snap = it
        readout = hold.next(it)
    }

    private fun hide() {
        val o = overlay ?: return
        val hadKeys = o.focusable
        val front = snap.pkg
        sampler?.stop()
        o.close()
        overlay = null
        snap = Snapshot()
        hold.reset()
        readout = null
        announce(false)
        arm(stop = false)
        if (hadKeys && o.displayId != Display.DEFAULT_DISPLAY) worker.execute { handBack(front) }
    }

    /**
     * The panel had the controller and is gone: the keys should go back to the game on the top screen by themselves.
     * When Android left them on the bottom screen instead, the game's window is brought back to the front, which
     * takes them (as the companion does when AYN's panel closes over a game).
     */
    private fun handBack(pkg: String?) {
        Thread.sleep(120)
        val focus = FocusGuard.parse(Shell.run("sh", "-c", FocusGuard.COMMAND))
        if (focus != null && focus.top == Display.DEFAULT_DISPLAY) return
        // Moving a task that is already in front doesn't bring its screen up on Android 13: a touch on a window of
        // Tandem's there does (FocusCatcher), and the app under it has the keys again.
        val front = pkg ?: focus?.byDisplay?.get(Display.DEFAULT_DISPLAY)
        front?.let { p -> GameResume.target(Processes.snapshot(maxAgeMs = 0)?.tasks, p)?.let { GameResume.bringBack(this, it) } }
        io.github.zahakj.tandem.FocusCatcher.focus(this, Display.DEFAULT_DISPLAY)
    }

    /** Tells Tandem's companion whether the monitor covers it, so it can stop drawing underneath. */
    private fun announce(shown: Boolean) {
        sendBroadcast(Intent(ACTION_SHOWN).setPackage(packageName).putExtra(X_SHOWN, shown))
    }

    /** The bottom screen ([id] when given): a presentation display, else any that isn't the default one. */
    private fun displayFor(id: Int): Display? {
        val dm = getSystemService(DisplayManager::class.java) ?: return null
        if (id >= 0) dm.getDisplay(id)?.let { return it }
        return LaunchDisplay.secondary(this) ?: dm.getDisplay(Display.DEFAULT_DISPLAY)
    }

    // ---- HubHost: what the panel asks ----

    override fun close() = hide()

    override fun watch() {
        hub.controller = false
        hub.open(HubSection.Home)
        overlay?.relayout()
    }

    /** The window holding the panel: it drops a key it doesn't use, and hands the rest to the panel. */
    private inner class KeyFrame(ctx: Context) : FrameLayout(ctx) {
        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
            val pad = Pad.of(event.keyCode) ?: return super.dispatchKeyEvent(event)
            if (!hub.controller) return super.dispatchKeyEvent(event)
            if (event.action == KeyEvent.ACTION_DOWN) hub.onPad(pad)
            return true
        }

        override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
            super.onWindowFocusChanged(hasWindowFocus)
            this@MonitorService.overlay?.let { it.focused = hasWindowFocus; if (hasWindowFocus) it.hideBars() }
        }
    }

    /** One overlay window on [display], holding the panel's Compose content. */
    private inner class Overlay(ctx: Context, display: Display) {
        val displayId = display.displayId
        private val wctx = ctx.createDisplayContext(display).createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        private val wm = wctx.getSystemService(WindowManager::class.java)
        private val owner = OverlayOwner()
        @Volatile var focused = false
        /** The window takes the keys: the panel has the controller. */
        val focusable: Boolean get() = hub.controller
        private val compose = ComposeView(wctx).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                MonitorTheme { MonitorHub(hub, snap, settings, lastPress, playing = playing, readout = readout) }
            }
        }
        // Compose looks its owners up from the window's root view, which is this frame, not the ComposeView.
        private val view = KeyFrame(wctx).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            addView(compose)
        }

        private fun params(): WindowManager.LayoutParams {
            // Never the controller's unless the panel was opened with it: the game keeps it.
            var flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
            if (!focusable) flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            return WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.OPAQUE,
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                title = "Tandem Monitor"
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                // Laid out over the whole screen, the bars' room included.
                fitInsetsTypes = 0
            }
        }

        fun open() {
            owner.start()
            wm.addView(view, params())
            hideBars()
        }

        /**
         * Taking the keys makes the panel the bottom screen's focused window, and Android shows its navigation bar for
         * it: the panel asks for the bars hidden (a swipe still brings them for a moment).
         */
        fun hideBars() {
            runCatching {
                view.windowInsetsController?.let {
                    it.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    it.hide(android.view.WindowInsets.Type.systemBars())
                }
            }
        }

        fun relayout() { runCatching { wm.updateViewLayout(view, params()) }; hideBars() }

        fun raise() {
            runCatching { wm.removeViewImmediate(view); wm.addView(view, params()) }
        }

        /**
         * The window may take the keys, but Android gives them to the screen touched last: the top one, while a game
         * plays. A touch on the panel's top corner (an empty spot) through the shell moves them here, as a finger would.
         */
        fun takeKeys() {
            // Focused on its own screen isn't enough: that screen must be the one keys go to, which a touch does.
            if (!focusable) return
            val id = displayId
            // No shell: an activity started on that screen brings it up instead.
            worker.execute { if (Shell.run("input", "-d", id.toString(), "tap", "4", "4") == null) io.github.zahakj.tandem.FocusTrampoline.start(this@MonitorService, id) }
        }

        fun close() {
            runCatching { wm.removeViewImmediate(view) }
            owner.stop()
        }
    }

    // ---- one screen off ----

    /**
     * The screens as `dual_screen_display_mode` says (0 both, 1 top only, 2 bottom only): the screen that is off gets a
     * black window of Tandem's that takes its touches, and the bottom screen's backlight goes down while it is
     * covered (put back after). AYN's own panel service stays off: it drew these covers before, but turning it back
     * on restarted AYN's assistant, which flickered the screen and could bring the keyboard up.
     */
    private fun applyScreens() {
        val mode = if (coverOnly) 1 else runCatching { Settings.System.getInt(contentResolver, AynKeys.SCREENS, 0) }.getOrDefault(0)
        val bottom = displayFor(-1)?.displayId?.takeIf { it != Display.DEFAULT_DISPLAY }
        val want = when (mode) { 1 -> bottom; 2 -> Display.DEFAULT_DISPLAY; else -> null }
        for (id in covers.keys.toList()) if (id != want) {
            covers.remove(id)?.let { v -> runCatching { (v.context.getSystemService(WindowManager::class.java)).removeViewImmediate(v) } }
            if (id == bottom) coveredLevel?.let { l -> coveredLevel = null; worker.execute { DeviceLink.setBottomBrightness(this, l) } }
        }
        if (want == null || want in covers) return
        if (mode == 1 && overlay != null) hide()
        val dm = getSystemService(DisplayManager::class.java) ?: return
        val d = dm.getDisplay(want) ?: return
        val wctx = createDisplayContext(d).createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
        val v = android.view.View(wctx).apply { setBackgroundColor(android.graphics.Color.BLACK) }
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Takes the touches on that screen (so nothing under it reacts), never the keys.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.OPAQUE,
        ).apply { title = "Tandem screen off"; fitInsetsTypes = 0; layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        if (runCatching { wctx.getSystemService(WindowManager::class.java).addView(v, p) }.isSuccess) {
            covers[want] = v
            if (want == bottom) worker.execute { DeviceLink.bottomBrightness(this)?.let { l -> coveredLevel = l; DeviceLink.setBottomBrightness(this, 0) } }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(middle) }
        runCatching { unregisterReceiver(screen) }
        runCatching { contentResolver.unregisterContentObserver(screensChanged) }
        runCatching { contentResolver.unregisterContentObserver(levelsChanged) }
        runCatching { unregisterReceiver(volumeChanged) }
        // Gone: the button is AYN's again until the panel comes back.
        Thread({ runCatching { AynPanel.restore(this) } }, "tandem-ayn-back").apply { start(); join(2_000) }
        sampler?.shutdown()
        sampler = null
        overlay?.close()
        overlay = null
        announce(false)
        worker.shutdownNow()
        super.onDestroy()
    }

    companion object {
        /** AYN's middle-button broadcast (its framework sends it on the press and on the release). */
        const val MIDDLE_ACTION = "action.tcc.button.key.event"
        /**
         * What a sender of [MIDDLE_ACTION] must hold: signature-level, so only the system and Tandem's signer have it. It is
         * named after the app's id (the manifest declares it), so a Dev build installs beside the release.
         */
        fun middlePermission(ctx: android.content.Context): String = "${ctx.packageName}.permission.MIDDLE_BUTTON"
        /** Android's volume-changed broadcast (AudioManager.VOLUME_CHANGED_ACTION, hidden from the SDK). */
        const val VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"

        const val ACTION_SHOW = "io.github.zahakj.tandem.monitor.SHOW"
        const val ACTION_HIDE = "io.github.zahakj.tandem.monitor.HIDE"
        const val ACTION_TOGGLE = "io.github.zahakj.tandem.monitor.TOGGLE"
        /** Sent to Tandem's own process when the monitor shows or goes. */
        const val ACTION_SHOWN = "io.github.zahakj.tandem.monitor.SHOWN"

        const val X_DISPLAY = "display"
        const val X_PKG = "pkg"
        const val X_SHOWN = "shown"
        const val X_CODE = "code"
        const val X_AT = "at"
        const val X_HOLD = "hold"
        const val X_FOREGROUND = "foreground"

        const val MSG_SHOW = 1
        const val MSG_HIDE = 2
        const val MSG_TOGGLE = 3
        const val MSG_PREFS = 4
        const val MSG_KEY_SEEN = 5
        const val MSG_PRESS = 6
        /** The picked button's gesture (Shortcut.kt), from Tandem's accessibility service. */
        const val MSG_SHORTCUT = 7
        /** Tandem's process says where to answer, with its Shizuku binder (ShizukuPeers); [MSG_SHIZUKU] answers with this one's. */
        const val MSG_HELLO = 8
        const val MSG_SHIZUKU = 9
        /** To Tandem's process: send [MSG_HELLO] again (this process found Shizuku missing). */
        const val MSG_ASK = 10
        /** Sent to Tandem's process: leave the game for Tandem (the panel's Tandem button). */
        const val ACTION_TO_TANDEM = "io.github.zahakj.tandem.monitor.TO_TANDEM"
        /** A press for the panel, offered to the game's companion first ([viaCompanion]); [PANEL_HELD] when it took it. */
        const val ACTION_PANEL = "io.github.zahakj.tandem.monitor.PANEL"
        const val PANEL_HELD = 1
        const val COMPANION_WAIT_MS = 700L

        private const val CHANNEL = "tandem-monitor"
        private const val NOTE = 7312

        /**
         * Starts the service in the foreground, so its process stays up for the middle button (Tandem's start, boot, an
         * update). Does nothing when the button is AYN's. Android allows it from those moments; a refusal is logged.
         */
        fun start(ctx: Context) {
            val kind = MonitorDevice.kind(ctx)
            // Only while Tandem answers a button (the middle one while Tandem is Home, or one the player picked): a player
            // who keeps another launcher and never set up a button gets no service at all. AYN's panel, when it needs
            // giving back, is MonitorStarter's and Tandem's business, never a reason to start this.
            if (!Shortcuts.needsService(MonitorPrefs.load(ctx), kind)) return
            val i = Intent(ctx, MonitorService::class.java).putExtra(X_FOREGROUND, true)
            runCatching { ContextCompat.startForegroundService(ctx, i) }.onFailure { Log.w(MonitorPrefs.TAG, "Monitor not started: ${it.javaClass.simpleName}") }
        }
    }
}

