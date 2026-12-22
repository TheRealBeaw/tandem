package io.github.zahakj.tandem

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import io.github.zahakj.tandem.monitor.Pad as P
import kotlinx.coroutines.launch
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.SystemPrefs
import io.github.zahakj.tandem.ui.CompanionScreen
import io.github.zahakj.tandem.ui.TandemTheme
import io.github.zahakj.tandem.ui.Themes
import java.lang.ref.WeakReference

/** How long a middle-button press takes to settle (the panel's window in or out, the controller moved) before the next. */
private const val PRESS_SETTLE_MS = 500L

/**
 * The bottom screen while a game plays on the top one.
 *
 * Tandem's details panel on the bottom screen is a Presentation owned by [MainActivity]; when a game starts on the top
 * screen the activity stops, the presentation goes away and Android would show its own secondary-display launcher
 * down there. So just before the game starts, Tandem opens [CompanionActivity] on the bottom display, underneath the
 * presentation (presentation windows sit above activity windows): when the presentation goes, the companion is
 * already there. Coming back to Tandem shows the presentation again first and only then finishes the companion, so
 * the stock launcher never flashes.
 *
 * What it shows is chosen for every game at once (Settings › Two screens › While playing), per system and per game, the
 * most particular choice winning: the game's art, Tandem's companion (Pip, clock, quick bar, toggles), a dark screen
 * (Screen off, ScreenOff.kt: black and still until a tap, the biggest battery saving there is on the OLED panel), or
 * nothing (the emulator uses both screens itself: 3DS, DS).
 */
object GameCompanion {
    const val ART = "art"
    const val TANDEM = "tandem"
    /** Screen off: the companion is up, black and still, so the panel's pixels are off (ScreenOff.kt). */
    const val DARK = "dark"
    /** Leave to emulator: no companion at all. */
    const val OFF = "off"
    /** A keyboard and trackpad for the game (ui/DeckPanel.kt): offered for PC games and streams ([DeckGames]). */
    const val DECK = "deck"
    /** Tandem Monitor drawn in the companion itself, when it can't have its own window (ui/SystemMonitor.kt). */
    const val MONITOR = "monitor"

    /** The modes, id to label (made when read, in the language then). */
    val choices: List<Pair<String, String>> get() = listOf(
        ART to Tx.s(R.string.screens_companion_art), TANDEM to Tx.s(R.string.screens_companion_tandem),
        DARK to Tx.s(R.string.screens_companion_dark), OFF to Tx.s(R.string.screens_companion_off),
    )
    private val deckChoice get() = DECK to Tx.s(R.string.screens_companion_deck)

    /** The choices for a game or system; the Deck only where a keyboard and mouse make sense ([deck]). */
    fun choices(deck: Boolean): List<Pair<String, String>> = if (deck) choices.take(2) + deckChoice + choices.drop(2) else choices

    fun label(mode: String): String = (choices + deckChoice).firstOrNull { it.first == mode }?.second ?: Tx.s(R.string.screens_companion_art)

    /** [label] without its detail, for small cards: the Deck is just "Deck" there. */
    fun shortLabel(mode: String): String = if (mode == DECK) Tx.s(R.string.controls_deck) else label(mode)

    /**
     * The next choice after [mode] (or with [by] -1 the one before), for rows that cycle; [deck] says whether the Deck
     * is among them.
     */
    fun next(mode: String, deck: Boolean = false, by: Int = 1): String {
        val list = choices(deck)
        return list[((list.indexOfFirst { it.first == mode } + by) % list.size + list.size) % list.size].first
    }

    /**
     * Systems whose default emulators draw on both screens (Azahar/Citra, melonDS/DraStic). Not Wii U: Cemu for
     * Android (info.cemu.cemu, 0.5.2) draws nothing on the second screen, so leaving it to the emulator showed
     * Android's stock secondary-display launcher there; it gets the game art like any other system. Someone whose
     * emulator does use the second screen picks "Leave to emulator" in the system's options (or a game's).
     */
    private val dualSystems = setOf("n3ds", "nds")
    /*
     * Peanuts Native (nxnative) runs the game's companion on the second screen itself. Cemu Plus draws the GamePad
     * there; DSnes, GBA DS, PPSSPP Duo and RetroDS draw maps, menus or controls of their own.
     */
    private val dualApps = listOf(
        "azahar", "citra", "lime3ds", "borked3ds", "mandarine", "melonds", "drastic", "nxnative",
        "cemuplus", "dsnes", "gbads", "ppssppduo", "retrods",
    )

    fun usesBothScreens(platformId: String, pkg: String?): Boolean =
        platformId in dualSystems || pkg?.lowercase()?.let { p -> dualApps.any { it in p } } == true ||
            BananaNative.fillsLowerScreen(pkg)

    /** The choice for every system and game without one of their own (Settings › Two screens › While playing): game art unless changed. */
    fun defaultMode(): String = HomeStore.settings.companion ?: ART

    /** What a system's games get by default: the user's choice for it, else [defaultMode] (or nothing for dual-screen emulators). */
    fun systemMode(platform: Platform): String =
        CompanionMode.resolve(null, SystemPrefs.config(platform.id).companion, usesBothScreens(platform.id, platform.players.firstOrNull()?.packageName), defaultMode())

    /** What [game] gets: its own choice, else its system's, else the setting for everyone. */
    fun modeFor(game: Game, pkg: String? = null): String {
        val emu = pkg ?: if (game.platform.isApps) null else game.platform.playerFor(game)?.packageName
        // Peanuts fills the second screen only for a game it has a companion for; any other gets the art like Eden.
        val both = usesBothScreens(game.platform.id, emu) &&
            !(PeanutsNative.isPeanuts(emu) && PeanutsNative.of(game, emu!!)?.companion != true)
        return CompanionMode.resolve(game.meta.companion, SystemPrefs.config(game.platform.id).companion, both, defaultMode())
    }

    /** True once this process has opened a companion (so the theme and stores are already loaded). */
    @Volatile var launchedHere = false
        private set

    /**
     * True while Tandem's own bottom-screen window (the details, or the library when the screens are swapped) is
     * showing. It is a presentation, so it sits above the companion: a companion opened underneath it waits for this
     * to go false before playing its entrance, instead of finishing it unseen and then popping in.
     */
    var tandemBelow by mutableStateOf(false)
        internal set

    @Volatile private var generation = 0
    @Volatile private var shownAt = 0L

    /** A game was started a moment ago: Tandem is on its way out, and the companion is coming. */
    fun recentlyShown(): Boolean = android.os.SystemClock.elapsedRealtime() - shownAt < 4_000L
    private var current: WeakReference<CompanionActivity>? = null
    private val main = Handler(Looper.getMainLooper())

    /**
     * Opens the companion on the bottom screen for [game], before the game itself starts (so the game, started last,
     * keeps the controller). Does nothing in single-screen mode, without a second screen, or when the game starts on
     * the bottom screen ([bottom]) or its emulator uses both screens. [earlierMs] is what was already played this
     * session, when the game is brought back rather than started. Safe from any thread.
     */
    fun show(ctx: Context, game: Game, pkg: String?, bottom: Boolean, earlierMs: Long = 0L) {
        app = ctx.applicationContext
        val mode = modeFor(game, pkg)
        bottomGame = if (bottom) pkg else null
        if (bottom || SystemPrefs.data.singleScreen) { dismiss(); session = null; return }
        val display = LaunchDisplay.secondary(ctx) ?: return
        val lib = Libraries.of(game)
        val info = CompanionInfo(
            key = game.key,
            title = game.title,
            system = game.platform.shortName,
            systemId = game.platform.id,
            hero = (lib?.pinned(game, bottom = true) ?: lib?.hero(game) ?: lib?.screenshot(game))?.path,
            box = lib?.box(game)?.path,
            logo = lib?.logo(game)?.path,
            mode = mode,
            pkg = pkg,
            start = System.currentTimeMillis(),
            earlier = earlierMs,
            manual = Manuals.forGame(game)?.path,
        )
        // The emulator uses both screens: no companion now, but the middle button can still hold one up (CompanionPanel).
        // Remembered for a restart too (after dismiss forgets the last one): Tandem's process is often killed under a
        // heavy game, and the middle button then said Nothing playing. CompanionRestore never reopens an OFF companion.
        if (mode == OFF) {
            dismiss()
            val kept = info.takeUnless { Privacy.isHidden(game) }
            session = kept
            main.post { if (session === kept) CompanionRestore.save(ctx.applicationContext, kept) }
            return
        }
        session = null
        generation++
        shownAt = android.os.SystemClock.elapsedRealtime()
        // Kept so the companion can come back by itself if Tandem's process is restarted mid-game; never for a
        // hidden game, which the companion would show by name and art without the private-mode reveal.
        CompanionRestore.save(ctx, info.takeUnless { Privacy.isHidden(game) })
        launchedHere = true
        open(ctx, info, display.displayId)
    }

    /** Starts [CompanionActivity] for [info] on display [displayId]. Without focus: the game keeps the controller. */
    private fun open(ctx: Context, info: CompanionInfo, displayId: Int, panel: Boolean = false) {
        val intent = info.putInto(
            Intent(ctx, CompanionActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        ).putExtra(X_PANEL, panel)
        val options = ActivityOptions.makeCustomAnimation(ctx, 0, 0).setLaunchDisplayId(displayId).toBundle()
        try {
            ctx.startActivity(intent, options)
        } catch (t: Throwable) {
            Log.w("Tandem", "Couldn't open the bottom-screen companion", t)
        }
    }

    /**
     * [dismiss] once [ready] (checked on the main thread), no sooner than [minMs] and no later than [maxMs]: the
     * companion covers the bottom screen until what replaces it has drawn.
     */
    fun dismissOnce(ready: () -> Boolean, minMs: Long, maxMs: Long) {
        val gen = generation
        val start = android.os.SystemClock.uptimeMillis()
        val check = object : Runnable {
            override fun run() {
                if (gen != generation) return
                val waited = android.os.SystemClock.uptimeMillis() - start
                if (waited >= maxMs || (waited >= minMs && runCatching(ready).getOrDefault(true))) dismiss() else main.postDelayed(this, 40)
            }
        }
        main.postDelayed(check, minMs)
    }

    /** Closes the companion (Tandem is back, or a game took the bottom screen). Safe from any thread. */
    fun dismiss(afterMs: Long = 0) {
        // A game started again before this runs keeps its companion.
        val gen = generation
        val was = session
        main.postDelayed({
            if (gen != generation) return@postDelayed
            // Home is bringing the game and this companion back (keepForGame): Tandem resuming meanwhile doesn't close it.
            if (android.os.SystemClock.elapsedRealtime() < keptUntil) return@postDelayed
            current?.get()?.let { if (!it.isFinishing) it.finishQuietly() }
            current = null
            if (session === was) session = null
            app?.let {
                removeLeftover(it)
                // Nothing to bring back after a restart any more.
                CompanionRestore.save(it, null)
            }
        }, afterMs)
    }

    /**
     * Closes a companion this process doesn't know: Tandem's process was restarted (an update, a low-memory kill)
     * under it, and Android kept its task, showing it again (even relaunching it) with no game behind it. Found
     * among Tandem's own tasks, so it needs no Shizuku.
     */
    private fun removeLeftover(ctx: Context) {
        val name = CompanionActivity::class.java.name
        runCatching {
            for (task in ctx.getSystemService(android.app.ActivityManager::class.java).appTasks) {
                val info = runCatching { task.taskInfo }.getOrNull() ?: continue
                if (info.baseIntent.component?.className == name || info.baseActivity?.className == name) {
                    runCatching { task.finishAndRemoveTask() }
                }
            }
        }.onFailure { Log.w("Tandem", "Couldn't look for a companion left behind", it) }
    }

    /** Tandem is in front and staying: a companion still up was left behind (see MainActivity.leftBehindCheck). */
    fun dismissLeftBehind() {
        keptUntil = 0L
        current?.get()?.let { if (!it.isFinishing) { Log.i("Tandem", "Companion left behind with Tandem in front: closed"); it.finishQuietly() } }
        current = null
        session = null
        app?.let { CompanionRestore.save(it, null) }
    }

    /** [a]'s game is gone (GameExit): it closes by itself, Tandem stays where it is. */
    internal fun closeFor(a: CompanionActivity) {
        if (current?.get() === a) current = null
        a.finishQuietly()
        app?.let { CompanionRestore.save(it, null) }
    }

    private val restoring = java.util.concurrent.atomic.AtomicBoolean(false)

    /** The application, for forgetting the companion when it closes (see [dismiss]). */
    @Volatile private var app: Context? = null

    /** Called when the main screen starts, so [dismiss] can forget the companion even in a fresh process. */
    fun attachApp(ctx: Context) { app = ctx.applicationContext }

    /**
     * Tandem's process was (re)started while something else may be in front: an update (`adb install -r`, a store
     * update) or a low-memory kill took the companion with it, and Android's stock launcher shows on the bottom
     * screen under the game. Brings the companion back as it was, only when the game it was opened for is still the
     * app in front on the main display (asked through Shizuku; without Shizuku nothing is restored), its play session
     * is still open (Tandem hasn't come back since) and the game isn't hidden. The companion never takes focus, so
     * the game keeps the controller. Blocking checks run on a background thread; [done] runs once, on any thread.
     */
    fun restore(ctx: Context, done: () -> Unit = {}) {
        val appCtx = ctx.applicationContext
        app = appCtx
        val info = CompanionRestore.load(appCtx)
        // The update receiver and the accessibility service can both ask in the same new process; one check is enough.
        if (info == null || current?.get() != null || !restoring.compareAndSet(false, true)) { done(); return }
        val gen = generation
        Thread({
            var opened = false
            fun finish() { restoring.set(false); done() }
            try {
                SystemPrefs.init(appCtx)
                io.github.zahakj.tandem.data.Store.init(appCtx)
                val display = LaunchDisplay.secondary(appCtx)
                var front = if (Shell.waitReady(CompanionRestore.SHIZUKU_WAIT_MS)) {
                    Shell.run("dumpsys", "activity", "activities")?.let { CompanionRestore.frontPackage(it) }
                } else null
                // Updating Tandem, the default Home, puts its home in front of the game. The game's session is still
                // open (nobody went home), so the game goes back in front first, as it was.
                val pkg = info.pkg
                if (front == appCtx.packageName && pkg != null && Sessions.openKey(appCtx) == info.key) {
                    GameResume.target(Processes.snapshot(maxAgeMs = 0)?.tasks, pkg)?.let { t ->
                        GameResume.bringBack(appCtx, t)
                        Thread.sleep(500)
                        front = Shell.run("dumpsys", "activity", "activities")?.let { CompanionRestore.frontPackage(it) }
                    }
                }
                val ok = CompanionRestore.shouldRestore(
                    info, front,
                    sessionKey = Sessions.openKey(appCtx),
                    hidden = io.github.zahakj.tandem.data.Store.get(info.key).hidden,
                    singleScreen = SystemPrefs.data.singleScreen,
                    hasSecondDisplay = display != null,
                    now = System.currentTimeMillis(),
                    processStart = info.pkg?.let { p -> Processes.snapshot(maxAgeMs = 0)?.started?.get(p) },
                )
                Log.i("Tandem", "Companion after a restart: ${if (ok) "bringing it back" else "not needed"} (in front: $front, game: ${info.pkg})")
                if (ok && display != null) {
                    opened = true
                    main.post {
                        try {
                            // A game started (or Tandem came back) in the meantime: that already took care of it.
                            if (gen == generation && current?.get() == null) {
                                open(appCtx, info, display.displayId)
                                settleBars(info.pkg)
                            }
                        } finally {
                            finish()
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.w("Tandem", "Couldn't check whether to bring the companion back", t)
            } finally {
                if (!opened) finish()
            }
        }, "companion-restore").start()
    }

    /**
     * A companion opened over an app's leftovers on the bottom screen (after a restart): it sets the bars there
     * ([claimBars]) once it is up, then the controller goes back to the game ([CompanionActivity.refocusGame]).
     * Starting the companion made the bottom screen the one keys go to, and moving the game's task to the front alone
     * doesn't move them back (see [FocusCatcher]): after an update the companion was left the focused app there with
     * a window that took no keys, and every press ended in "Tandem isn't responding".
     */
    private fun settleBars(pkg: String?) {
        pkg ?: return
        main.postDelayed({
            current()?.let { it.claimBars(); it.refocusGame(afterMs = 250) }
        }, 800)
    }

    internal fun attach(a: CompanionActivity) { current = WeakReference(a) }

    /** The companion on screen, if one is up and not on its way out. */
    internal fun current(): CompanionActivity? = current?.get()?.takeIf { !it.isFinishing }

    /** The game running without a companion (its emulator uses both screens), for [panelPress]; null otherwise. */
    @Volatile private var session: CompanionInfo? = null

    /**
     * The middle button, or the Monitor shortcut (MonitorService asks, on the main thread): the companion held up over
     * the bottom screen on its Monitor view, or toggled between Monitor and the game's view when it already is
     * (CompanionPanel). For a game without a companion, one is opened for this. False when there is no game, no second
     * screen, or the window is refused: then Tandem Monitor shows on its own.
     */
    fun panelPress(ctx: Context): Boolean {
        if (SystemPrefs.data.singleScreen) return false
        current()?.let { return it.panelPress() }
        // One already on its way (a quick second press before it was made): it counts the press when it is.
        if (android.os.SystemClock.uptimeMillis() - panelAskedAt < 1_500) { panelPressesEarly++; return true }
        // A game on the bottom screen keeps it: the Monitor's own panel opens there instead.
        if (bottomGame?.let { Processes.alive(it) == true } == true) return false
        // The game's companion; else the one Tandem had before its process was restarted mid-game; else no game:
        // the companion over Tandem's own bottom screen (Monitor, apps and quick buttons).
        val s = session ?: CompanionRestore.load(ctx)?.takeIf { it.pkg != null && Processes.open(it.pkg) == true } ?: CompanionInfo.noGame()
        if (!android.provider.Settings.canDrawOverlays(ctx)) return false
        val display = LaunchDisplay.secondary(ctx) ?: return false
        panelAskedAt = android.os.SystemClock.uptimeMillis()
        panelPressesEarly = 0
        open(ctx, s, display.displayId, panel = true)
        return true
    }

    /** When a companion was last opened for the middle button, and the presses that came before it was there. */
    private var panelAskedAt = -10_000L
    internal var panelPressesEarly = 0

    /** Made: presses that came while it was on its way count now (see CompanionActivity.panelPress). */
    internal fun panelArrived(): Int { panelAskedAt = -10_000L; return panelPressesEarly.also { panelPressesEarly = 0 } }

    /** The game started on the bottom screen (no companion there), while it runs. */
    @Volatile private var bottomGame: String? = null

    /** True while the companion is up, which means a game Tandem started is running. */
    fun up(): Boolean = current?.get() != null
    internal fun detach(a: CompanionActivity) { if (current?.get() === a) current = null }

    /** The package of the game the companion is up for, if it is up. */
    fun gamePackage(): String? = current?.get()?.takeIf { !it.isFinishing }?.gamePackage

    /**
     * Home is bringing the game back with its companion (HomeBack): dismissals already on their way are dropped, as
     * when a game starts, and the focus checks leave the bottom screen to it for a moment.
     */
    /** Until when (elapsedRealtime) a dismissal leaves the companion be: Home is bringing it back. */
    @Volatile private var keptUntil = 0L
    private const val KEEP_MS = 1_500L

    fun keepForGame() {
        generation++
        keptUntil = android.os.SystemClock.elapsedRealtime() + KEEP_MS
        shownAt = android.os.SystemClock.elapsedRealtime()
    }

    /** See [CompanionActivity.claimBars]: lets the companion set the bottom screen's bars after an app had them. */
    fun claimBars() { main.post { current?.get()?.takeIf { !it.isFinishing }?.claimBars() } }

    /** Lights a dimmed or dark panel (ScreenOff.kt): Home brought the game and its companion back. Safe from any thread. */
    fun wake() { main.post { current?.get()?.takeIf { !it.isFinishing }?.wake() } }

    /** Brings the companion's task to the front of the bottom screen (it never takes the focus). Blocking. */
    fun toFront(ctx: Context): Boolean {
        val name = CompanionActivity::class.java.name
        return runCatching {
            val task = ctx.getSystemService(android.app.ActivityManager::class.java).appTasks.firstOrNull {
                val info = runCatching { it.taskInfo }.getOrNull()
                info?.baseIntent?.component?.className == name || info?.baseActivity?.className == name
            } ?: return false
            // By its id, like the game (GameResume): AppTask.moveToFront can bring Tandem's library up too, over the
            // game, and an emulator paused by that (Eden pauses whenever it is covered) stays paused.
            val id = task.taskInfo.taskId
            ctx.getSystemService(android.app.ActivityManager::class.java).moveTaskToFront(id, 0)
            true
        }.getOrElse { Log.w("Tandem", "Couldn't bring the companion back", it); false }
    }

    /** Back to Tandem on the top screen; it closes the companion itself once its own bottom screen is showing. */
    fun backToTandem(ctx: Context) {
        keptUntil = 0L
        val intent = MainActivity.frontIntent(ctx)
        val options = ActivityOptions.makeBasic().setLaunchDisplayId(android.view.Display.DEFAULT_DISPLAY).toBundle()
        runCatching { ctx.startActivity(intent, options) }.onFailure { Log.w("Tandem", "Couldn't bring Tandem back", it) }
    }

    internal const val X_KEY = "key"
    internal const val X_TITLE = "title"
    internal const val X_SYSTEM = "system"
    internal const val X_SYSTEM_ID = "systemId"
    internal const val X_HERO = "hero"
    internal const val X_BOX = "box"
    internal const val X_LOGO = "logo"
    internal const val X_MODE = "mode"
    internal const val X_PKG = "pkg"
    internal const val X_START = "start"
    internal const val X_EARLIER = "earlier"
    internal const val X_MANUAL = "manual"
    internal const val X_PANEL = "panel"
}

/** Which of [GameCompanion]'s modes a game gets. Apart from [GameCompanion], which has a main-thread handler, so tests can ask it. */
object CompanionMode {
    /**
     * The mode that wins: the game's own choice, else its system's, else nothing for an emulator that draws on both
     * screens ([dual]; the setting for everyone can't take its screen away), else the setting for everyone ([default]).
     */
    fun resolve(game: String?, system: String?, dual: Boolean, default: String): String = game ?: system ?: if (dual) GameCompanion.OFF else default

    /**
     * Whether [mode] leaves the bottom screen to the emulator. Then Tandem asks it nothing about that screen: a launch
     * extra that hides the emulator's own screen (GameScreens.EXTRA_COMPANION) is only for the styles where Tandem fills it.
     */
    fun leavesScreenToEmulator(mode: String): Boolean = mode == GameCompanion.OFF
}

/** The game on the top screen, as the companion shows it. Built from the launch intent, so it needs no library. */
data class CompanionInfo(
    val key: String,
    val title: String,
    val system: String,
    val systemId: String,
    val hero: String?,
    val box: String?,
    val logo: String?,
    val mode: String,
    val pkg: String?,
    val start: Long,
    /** Time already played this session before [start] (a game brought back from Tandem), in ms. */
    val earlier: Long = 0L,
    /** The game's manual (Manuals.kt), a file or folder path, so the companion can offer it without the library. */
    val manual: String? = null,
) {
    /** No game playing: the companion is over Tandem's own bottom screen ([noGame]). */
    val noGame: Boolean get() = key.isEmpty() && pkg == null

    /** Puts this into the companion's launch intent (read back with [from]). */
    fun putInto(i: Intent): Intent = i
        .putExtra(GameCompanion.X_KEY, key)
        .putExtra(GameCompanion.X_TITLE, title)
        .putExtra(GameCompanion.X_SYSTEM, system)
        .putExtra(GameCompanion.X_SYSTEM_ID, systemId)
        .putExtra(GameCompanion.X_HERO, hero)
        .putExtra(GameCompanion.X_BOX, box)
        .putExtra(GameCompanion.X_LOGO, logo)
        .putExtra(GameCompanion.X_MODE, mode)
        .putExtra(GameCompanion.X_PKG, pkg)
        .putExtra(GameCompanion.X_START, start)
        .putExtra(GameCompanion.X_EARLIER, earlier)
        .putExtra(GameCompanion.X_MANUAL, manual)

    companion object {
        /** No game playing: the companion over Tandem's own bottom screen. */
        fun noGame(): CompanionInfo = CompanionInfo(
            key = "", title = "Tandem", system = "", systemId = "", hero = null, box = null, logo = null,
            mode = GameCompanion.ART, pkg = null, start = System.currentTimeMillis(),
        )

        fun from(i: Intent?): CompanionInfo? {
            i ?: return null
            val key = i.getStringExtra(GameCompanion.X_KEY) ?: return null
            return CompanionInfo(
                key, i.getStringExtra(GameCompanion.X_TITLE).orEmpty(), i.getStringExtra(GameCompanion.X_SYSTEM).orEmpty(),
                i.getStringExtra(GameCompanion.X_SYSTEM_ID).orEmpty(), i.getStringExtra(GameCompanion.X_HERO),
                i.getStringExtra(GameCompanion.X_BOX), i.getStringExtra(GameCompanion.X_LOGO),
                i.getStringExtra(GameCompanion.X_MODE) ?: GameCompanion.ART, i.getStringExtra(GameCompanion.X_PKG),
                i.getLongExtra(GameCompanion.X_START, System.currentTimeMillis()),
                i.getLongExtra(GameCompanion.X_EARLIER, 0L),
                i.getStringExtra(GameCompanion.X_MANUAL),
            )
        }
    }
}

/** When the companion's window takes the input focus. Plain, for tests. */
object CompanionFocus {
    /**
     * [topResumed]: the companion is the activity keys go to (Android's top resumed one, the focused app of the screen
     * keys go to). [typing]: a note is being typed in it. [panelKeys]: held up with the controller, the panel's own
     * window has the focus. Otherwise it stays out of the game's way, but never while keys go to it: a focused app
     * with no window to take them makes each press wait five seconds, then Android calls Tandem not responding.
     */
    fun focusable(topResumed: Boolean, typing: Boolean, panelKeys: Boolean): Boolean = !panelKeys && (typing || topResumed)
}

/**
 * The bottom screen while a game plays (see [GameCompanion]). Its window never takes input focus, so the controller
 * stays with the game on the top screen; touch still works. Kept out of Recents, in its own task.
 */
class CompanionActivity : ComponentActivity() {
    internal val info = mutableStateOf<CompanionInfo?>(null)

    /** The face shown while the panel is lit: Tandem's companion, the Deck, or the game's art (a Screen off panel lights to the art). */
    val face = mutableStateOf(GameCompanion.ART)

    /**
     * When the panel was last touched, or lit by Home bringing the game back (uptimeMillis); null since it came up for
     * this game. With [shownAt], what ScreenOff needs to say whether the panel is bright, dimmed or dark.
     */
    val touchedAt = mutableStateOf<Long?>(null)
    var shownAt: Long = android.os.SystemClock.uptimeMillis()
        private set
    private var starts = 0

    private fun faceOf(mode: String): String = when (mode) {
        GameCompanion.TANDEM, GameCompanion.DECK, GameCompanion.MONITOR -> mode
        else -> GameCompanion.ART
    }

    /** A touch, or Home bringing the game back: the panel lights up (or stays lit) from now. */
    fun wake() { touchedAt.value = android.os.SystemClock.uptimeMillis() }

    /** Another game, or the same one brought back: the panel starts over, dark again when its mode is Screen off. */
    private fun freshPanel(i: CompanionInfo) {
        face.value = faceOf(i.mode)
        touchedAt.value = null
        shownAt = android.os.SystemClock.uptimeMillis()
        // Which display-off paths this Android has, for the log; once, and only when a panel is meant to be dark.
        if (i.mode == GameCompanion.DARK) ScreenOff.logFacts(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Never take the controller from the game; touch still arrives.
        window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        window.setWindowAnimations(0)
        io.github.zahakj.tandem.ui.Images.install(this)
        // Started in a fresh process (rare: Android restored it): load settings and the theme first.
        io.github.zahakj.tandem.data.Store.init(this)
        SystemPrefs.init(this)
        io.github.zahakj.tandem.data.HomeStore.init(this)
        io.github.zahakj.tandem.data.AppPrefs.init(this)
        io.github.zahakj.tandem.data.ExtrasStore.init(this)
        if (!GameCompanion.launchedHere) {
            Themes.init(this)
            // The profile line on this screen comes from what Tandem wrote down when the game started.
            Performance.startup(this)
        }
        window.setBackgroundDrawable(ColorDrawable(Themes.live.background.toArgb()))
        WindowCompat.setDecorFitsSystemWindows(window, false)
        SystemBars.hide(window)
        val first = CompanionInfo.from(intent)
        info.value = first
        if (first == null) { finishQuietly(); return }
        freshPanel(first)
        readAhead()
        GameCompanion.attach(this)
        val wake = android.content.IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_USER_PRESENT) }
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(awake, wake, RECEIVER_NOT_EXPORTED) else registerReceiver(awake, wake)
        }
        // A companion app covers this at once and it may never be started: watch for the game's end from here.
        if (CompanionApps.covering) watchGame()
        // Held up (CompanionPanel), the companion draws in its own window over this one: one at a time.
        setContent { TandemTheme { info.value?.takeIf { !panel.up }?.let { CompanionScreen(it, this) } } }
        io.github.zahakj.tandem.ui.QuietSemantics.watch(window.decorView)
        // Opened by the middle button for a game without a companion: straight up, on the Monitor.
        if (intent.getBooleanExtra(GameCompanion.X_PANEL, false)) {
            forPanel = true
            window.decorView.post {
                if (!panelPress()) { finishQuietly(); return@post }
                // Presses that came while this was on its way: as if they came now (an even number leaves it open).
                pressesWaiting += GameCompanion.panelArrived()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        CompanionInfo.from(intent)?.let { info.value = it; freshPanel(it); playedFor = null }
        GameCompanion.attach(this)
        // Another game (or the same one brought back): watch that one.
        if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) watchGame()
    }

    /** Brings Tandem back when the game ends while this is up (see [GameExit]). */
    private var watch: GameExit.Watch? = null
    /** The game a watch has seen playing in this companion (written from the watch's thread). */
    @Volatile private var playedFor: String? = null

    private fun watchGame() {
        watch?.stop()
        val game = info.value?.pkg?.takeIf { it.isNotEmpty() }
        // A watch started again (back on show after the screen was off or an app covered this) still knows the game was
        // seen playing: if it died meanwhile, the companion closes at the next look instead of waiting for it forever.
        val had = game != null && game == playedFor
        watch = game?.let { GameExit.Watch(this, it, had) { playedFor = it }.also { w -> w.start() } }
        val pkg = info.value?.pkg
        if (pkg != null && GameScreens.isFor(pkg)) GameScreens.watch(this, pkg) else GameScreens.stop(this)
    }

    override fun onStart() {
        super.onStart()
        visible = true
        watchLevels(true)
        HomeBack.coveredAt = 0L
        // Back on show after an app covered it or the handheld slept: that is as good as a touch, so a dimmed or dark
        // panel lights up for a while. The first show leaves a Screen off panel dark.
        if (starts++ > 0) wake()
        watchGame()
    }

    /** The game this is up for. */
    val gamePackage: String? get() = info.value?.pkg?.takeIf { it.isNotEmpty() }

    override fun onResume() {
        super.onResume()
        SystemBars.hide(window)
    }

    /** A note is being typed ([typing]): the window holds the focus on purpose. */
    private var typingNow = false

    /**
     * The window takes the focus now or not, by [CompanionFocus.focusable]: never left without it while this is the
     * activity keys go to, or each press would wait until Android called Tandem not responding.
     */
    private fun settleFocus() {
        if (CompanionFocus.focusable(topResumed, typingNow, panel.up && panel.keys)) window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        else window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
    }

    /**
     * This became the activity buttons go to (a touch on this screen, the AYN menu closing over the game, an app
     * closing). A window that never takes the focus would leave every button press waiting until Android called
     * Tandem not responding and offered to close it, so for as long as it is the top one it takes the presses, and
     * the game is brought back to the front (with Shizuku, which knows its task), which takes the controller again.
     */
    /** This is the activity keys go to on its screen (its screen is the one last touched, or brought to the front). */
    @Volatile private var topResumed = false

    /** See [topResumed], for the held-up panel (CompanionPanel.topLost). */
    internal val topResumedNow: Boolean get() = topResumed

    override fun onTopResumedActivityChanged(isTopResumedActivity: Boolean) {
        super.onTopResumedActivityChanged(isTopResumedActivity)
        topResumed = isTopResumedActivity
        if (typingNow) return
        // Held up with the controller: the panel's own window has the focus on purpose, the game gets it back when it
        // goes. Unless the top screen is touched: then the game has the keys again, and the panel lets go of them.
        if (panel.up && panel.keys) { if (isTopResumedActivity) panel.topGained() else panel.topLost(); return }
        if (!isTopResumedActivity) {
            window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            return
        }
        window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        SystemBars.hide(window)
        val pkg = gamePackage ?: return
        val app = applicationContext
        Thread({ GameResume.target(Processes.snapshot(maxAgeMs = 0)?.tasks, pkg)?.let { GameResume.bringBack(app, it) } }, "companion-hand-back").start()
    }

    /**
     * Gives the controller back to the game: its task to the front, which makes its screen the one keys go to. Called
     * whenever the held-up companion goes or lets go, an app opens on the bottom screen, or Game is picked. Meanwhile,
     * if this is the activity keys go to, it takes them itself (it never takes the focus otherwise): left the focused
     * app with no window that takes keys, a key waits and Android calls Tandem not responding five seconds later.
     */
    fun refocusGame(afterMs: Long = 250) {
        if (topResumed && !(panel.up && panel.keys)) window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        val pkg = gamePackage
        val app = applicationContext
        val gameScreen = if (gameOnTop) android.view.Display.DEFAULT_DISPLAY else displayId()
        Thread({
            Thread.sleep(afterMs)
            // Held up again meanwhile (a quick second press): the controller stays with the panel.
            if (panel.up && panel.keys) return@Thread
            // No game (the companion opened over Tandem, a browser, a picker): the top screen's app gets the keys back.
            if (pkg == null) { FocusCatcher.focus(app, android.view.Display.DEFAULT_DISPLAY); return@Thread }
            val tasks = Processes.snapshot(maxAgeMs = 0)?.tasks
            val target = GameResume.target(tasks, pkg)
            when {
                // The game has gone (its task too): whatever is on the top screen now gets the keys.
                tasks != null && target == null -> FocusCatcher.focus(app, android.view.Display.DEFAULT_DISPLAY)
                // In front on its screen (it already is, mostly), and that screen the one keys go to (FocusCatcher).
                target != null -> { GameResume.bringBack(app, target); FocusCatcher.focus(app, target.display) }
                // Without the shell to find its task: its launcher entry, which brings the running task forward.
                tasks == null -> {
                    GameResume.launcherIntent(app, pkg)?.let { i -> runCatching { app.startActivity(i) } }
                    FocusCatcher.focus(app, gameScreen)
                }
            }
        }, "companion-refocus").start()
    }

    /** A screenshot of the game's screen, saved and copied to the clipboard (GameShot.kt). */
    fun screenshot() {
        val title = info.value?.title ?: return
        val gameOnTop = gameOnTop
        val app = applicationContext
        // The notice shows on this screen, never over the game (CaptureNotice).
        val screen = displayId()
        Thread({ CaptureNotice.shot(app, GameShot.take(app, title, gameOnTop), screen) }, "tandem-shot").start()
    }

    /** Starts a clip of the game's screen (GameClip.kt), or stops the one being recorded. */
    fun clip() {
        if (GameClip.endsAt != 0L) {
            Thread({ GameClip.stop() }, "tandem-clip-stop").start()
            return
        }
        if (clipStarting.value) return
        val title = info.value?.title ?: return
        // At once: the press is seen before the screen-capture grant and the recorder are ready.
        CaptureNotice.clipStarting(this, displayId(), GameClip.SECONDS)
        val voice = io.github.zahakj.tandem.data.SystemPrefs.data.clipVoice
        val app = applicationContext
        // The game's sound needs the screen-capture grant: given through Shizuku, Android's ask returns at once.
        Thread({
            val sound = GameClip.grant(app, voice)
            runOnUiThread {
                if (sound && runCatching { askCapture.launch(captureAsk(title, gameOnTop, voice)) }.isSuccess) return@runOnUiThread
                clipFor = null
                recordSilent(title, gameOnTop, voice)
            }
        }, "tandem-clip-grant").start()
    }

    /** The clip waiting for the screen-capture grant. */
    private var clipFor: Triple<String, Boolean, Boolean>? = null

    private fun captureAsk(title: String, gameOnTop: Boolean, voice: Boolean): Intent {
        clipFor = Triple(title, gameOnTop, voice)
        return getSystemService(android.media.projection.MediaProjectionManager::class.java).createScreenCaptureIntent()
    }

    private val askCapture = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        val (title, gameOnTop, voice) = clipFor ?: return@registerForActivityResult
        clipFor = null
        val grant = r.data
        val code = r.resultCode
        val screen = display?.displayId ?: android.view.Display.DEFAULT_DISPLAY
        val app = applicationContext
        val pkg = gamePackage
        // Android's ask took the focus for a moment, and the game's screen shows its bars without it: the game gets
        // the focus back, and a moment to hide them again, before the clip starts.
        Thread({
            pkg?.let { p -> GameResume.target(Processes.snapshot(maxAgeMs = 0)?.tasks, p)?.let { GameResume.bringBack(app, it) } }
            Thread.sleep(700)
            runOnUiThread {
                if (code == RESULT_OK && grant != null) ClipService.start(this, code, grant, title, gameOnTop, voice, screen)
                else recordSilent(title, gameOnTop, voice)
            }
        }, "tandem-clip-focus").start()
    }

    /** A clip without the game's sound (no Shizuku grant, or capture refused): the picture, and your voice if on. */
    private fun recordSilent(title: String, gameOnTop: Boolean, voice: Boolean) {
        val app = applicationContext
        val screen = display?.displayId ?: android.view.Display.DEFAULT_DISPLAY
        Thread({ CaptureNotice.clip(app, GameClip.record(app, title, gameOnTop, null, voice), screen) }, "tandem-clip").start()
    }

    /** True when the game has the top screen (this is on the other one). */
    val gameOnTop: Boolean get() = (display?.displayId ?: android.view.Display.DEFAULT_DISPLAY) != android.view.Display.DEFAULT_DISPLAY

    /**
     * Typing a note (CompanionNotes): Android's keyboard needs a window with the focus, so for that long this one
     * takes it, and with it the controller. Afterwards it lets go again and the game is brought back to the front by
     * its task (with Shizuku), so the controller is the game's again; without Shizuku a touch on the game does that.
     */
    fun typing(on: Boolean) {
        val app = applicationContext
        typingNow = on
        // Held up over the game: its own window takes the keyboard's focus for that long (CompanionPanel).
        if (panel.up) { panel.typing(on); return }
        if (on) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
            SystemBars.hide(window)
            Thread({ GameCompanion.toFront(app) }, "companion-typing").start()
        } else {
            // Still the activity keys go to (the keyboard was on this screen): it keeps the focus until the game is
            // back and its screen the one keys go to.
            settleFocus()
            SystemBars.hide(window)
            refocusGame()
        }
    }

    /**
     * Android shows the bottom screen's bars as the last window there with the focus asked (an app opened over this,
     * say), since this never takes the focus. For a moment it may, so its own "no bars" counts; the game, brought to
     * the front right after, keeps the controller.
     */
    fun claimBars() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        SystemBars.hide(window)
        // Not while this is still the activity keys go to (the game hasn't taken them back yet): see [settleFocus].
        window.decorView.postDelayed({ settleFocus() }, 600)
    }

    override fun onStop() {
        visible = false
        watchLevels(false)
        // Covered by another app (not the game's own companion app): Home brings this back first (HomeBack).
        if (!isFinishing && !CompanionApps.covering) HomeBack.coveredAt = android.os.SystemClock.elapsedRealtime()
        // Covered by the game's companion app (CompanionApps): it keeps watching for the game's end underneath.
        if (!CompanionApps.covering || isFinishing) {
            watch?.stop()
            watch = null
        }
        super.onStop()
    }

    // A key or stick move that reaches this window while Tandem's screensaver runs wakes it (see Dreaming).
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        // Volume: the bottom screen's follows Android's on a handheld that has one (VolumeKeys); the key goes on.
        io.github.zahakj.tandem.audio.VolumeKeys.onKey(this, event)
        return Dreaming.onKey(event) || super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: android.view.MotionEvent): Boolean = Dreaming.onMotion(ev) || super.dispatchGenericMotionEvent(ev)

    /** Switches between game art and the companion for this play session; a Screen off panel still goes dark again. */
    fun switchMode() {
        face.value = if (face.value == GameCompanion.TANDEM) GameCompanion.ART else GameCompanion.TANDEM
    }

    /** Shows [mode] (art, companion, the Deck or the Monitor) for this play session; a Screen off panel still goes dark again. */
    fun setMode(mode: String) {
        // With the controller (held up), the Monitor opens with its highlight showing.
        if (faceOf(mode) == GameCompanion.MONITOR) showMonitor(keys = panel.keys) else face.value = faceOf(mode)
    }

    // ---- held up over the bottom screen (CompanionPanel) ----

    val panel = CompanionPanel(this)

    /** Opened by the middle button for a game whose emulator uses both screens: it closes when the panel goes. */
    private var forPanel = false

    /** What the bottom screen showed before the middle button held the companion up: it shows that again after. */
    private var faceBefore = GameCompanion.ART

    /** The companion's highlight with the controller (CompanionNav.kt), its app picker, and Close game's two presses. */
    val nav = CompanionNav()
    val picker = io.github.zahakj.tandem.ui.CompanionPicker()
    val closeAsk = io.github.zahakj.tandem.ui.PressTwice()

    /**
     * What the companion shows, read ahead when it opens (CompanionShelf's row, whether Close game can work, the quick
     * strip's levels), so the middle button's first press shows it whole, never filling in a beat later.
     */
    var shelf: List<String>? = null
    @Volatile var closeable = false
    /** The app row's names, read ahead with it. */
    val labels = java.util.concurrent.ConcurrentHashMap<String, String>()
    internal val levels = io.github.zahakj.tandem.ui.CompanionLevels()

    private fun readAhead() {
        val app = this
        Thread({
            val row = runCatching { CompanionShelf.apps(app) }.getOrNull()
            row?.forEach { labels[it] = RunningGames.appLabel(app, it) }
            val shell = RunningGames.canClose()
            runOnUiThread { if (row != null && shelf == null) shelf = row; closeable = shell }
        }, "companion-read-ahead").start()
        lifecycleScope.launch { levels.read(this@CompanionActivity) }
    }

    /** A capture's notice in the companion's own slot (CaptureNotice), while it shows. */
    val notice = mutableStateOf<CaptureNotice.Card?>(null)
    /** A tile saying Saved for a moment (the notice turned off), and since when. */
    val flash = mutableStateOf<Pair<CompanionTool, Long>?>(null)
    /** A clip was asked for and hasn't begun (or failed) yet: the Clip tile says Starting…. */
    val clipStarting = mutableStateOf(false)
    private val noticeEnd = Runnable { notice.value = null }
    private val flashEnd = Runnable { flash.value = null }

    fun showNotice(card: CaptureNotice.Card, ms: Long) {
        window.decorView.removeCallbacks(noticeEnd)
        notice.value = card
        window.decorView.postDelayed(noticeEnd, ms)
    }

    fun flashTool(t: CompanionTool) {
        window.decorView.removeCallbacks(flashEnd)
        flash.value = t to android.os.SystemClock.uptimeMillis()
        window.decorView.postDelayed(flashEnd, 1_600)
    }

    /** Whether the companion's own face is on screen now, with its foot free for a notice. */
    fun noticeSlotShows(): Boolean =
        face.value == GameCompanion.TANDEM && picker.mode == null && (panel.up || visible) &&
            !io.github.zahakj.tandem.ui.CompanionNotes.open && !io.github.zahakj.tandem.ui.CompanionManual.open && !io.github.zahakj.tandem.ui.CompanionAchievements.open

    /** Started (on screen, as far as Android says). */
    private var visible = false

    /** For the screenshots: Close game offered as with Shizuku. */
    internal var closeDemo = false

    /** What A (false) or Y (true) does on a companion item: set by the companion's face while it shows. */
    var companionPress: ((CompanionItem, Boolean) -> Unit)? = null

    /** Tandem Monitor's panel in the Monitor view: its buttons and sections, here in Tandem's process. */
    private var hubMade: io.github.zahakj.tandem.monitor.Hub? = null
    val hub: io.github.zahakj.tandem.monitor.Hub
        get() = hubMade ?: io.github.zahakj.tandem.monitor.Hub(this, object : io.github.zahakj.tandem.monitor.HubHost {
            // B: the Monitor opened straight by the middle button leaves for the game, as the button does; opened
            // from the companion, it goes back there (and B there leaves).
            override fun close() = if (panel.up && monitorStraight) putBack() else monitorBack()
            override fun companion() = monitorBack()
            override fun watch() = panel.release()
            override val inCompanion: Boolean get() = true
        }).also { hubMade = it }

    private var overlayContext: android.content.Context? = null

    /** A context for app-overlay windows on this activity's display. */
    fun windowContext(): android.content.Context =
        overlayContext ?: createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null).also { overlayContext = it }

    fun displayId(): Int = runCatching { display?.displayId }.getOrNull() ?: android.view.Display.DEFAULT_DISPLAY

    /** The Monitor view; [keys] when it was opened with the controller (its highlight follows the D-pad). */
    fun showMonitor(keys: Boolean = false) {
        controlsFrom = null
        picker.close()
        face.value = GameCompanion.MONITOR
        hub.opened(keys)
        wake()
    }

    /** The Monitor's Controls (both screens' brightness and volume, with sliders), from the companion's quick strip. */
    /** The quick button Controls were opened from (B goes back to it), while they show. */
    private var controlsFrom: CompanionItem? = null

    fun showControls(volume: Boolean = false) {
        showMonitor(keys = panel.keys)
        controlsFrom = CompanionItem.Level(if (volume) 1 else 0)
        hub.open(io.github.zahakj.tandem.monitor.HubSection.Controls)
        // On the level that was picked: Left and Right change it at once.
        hub.focus(if (volume) io.github.zahakj.tandem.monitor.HubItem.Volume else io.github.zahakj.tandem.monitor.HubItem.Brightness)
    }

    /** From the Monitor back to the companion (its Companion button, B): the Monitor lives inside it, so it never drops you in the game. */
    fun monitorBack() {
        monitorStraight = false
        face.value = GameCompanion.TANDEM
        nav.put(CompanionItem.Monitor)
        wake()
    }

    // ---- the two places: Game ⇄ Companion ----

    /** Tandem put the game's own bottom screen away (Peanuts+, GameFeed.secondScreen) and owes it back. */
    @Volatile private var screenAway = false

    /**
     * Whether the emulator draws a bottom screen of its own under this one ([CompanionPanel.overGame]): Peanuts+ says
     * so itself; for any other, Android's window list (with Shizuku), or the game being one whose emulator uses both
     * screens (opened only for the panel). Off the main thread; [then] runs on it once known.
     */
    private fun learnBottom(then: (() -> Unit)? = null) {
        val pkg = gamePackage
        val id = displayId()
        val opened = forPanel
        Thread({
            val peanuts = io.github.zahakj.tandem.monitor.GameFeed.secondScreen(pkg, null)
            val native = opened || peanuts >= 0 || (peanuts == -2 && CompanionPanel.gameDrawsHere(Shell.run("sh", "-c", CompanionPanel.WINDOWS), pkg, id))
            runOnUiThread { panel.overGame = native; then?.invoke() }
        }, "companion-bottom").start()
    }

    /**
     * **Game**: the game's own bottom screen where the emulator draws one (the companion's window goes, and a screen
     * Tandem put away comes back), else the game's art and details. The controller goes back to the game.
     */
    fun showGame() {
        if (face.value != GameCompanion.ART) face.value = GameCompanion.ART
        wake()
        val pkg = gamePackage
        if (screenAway) { screenAway = false; Thread({ io.github.zahakj.tandem.monitor.GameFeed.secondScreen(pkg, true) }, "companion-game-screen").start() }
        // The controller to the game (the panel does it as it goes; without one, here).
        if (panel.up) panel.close() else refocusGame()
        // Opened only for the panel (the emulator uses both screens): the bottom screen is the emulator's again.
        if (forPanel) finishQuietly()
    }

    /** **Companion**: Pip and the tools, the Monitor inside; held up over the emulator's own bottom screen when it has one. */
    fun showCompanion() {
        if (face.value != GameCompanion.TANDEM) nav.home()
        face.value = GameCompanion.TANDEM
        wake()
        if (!panel.up && panel.overGame) panel.open()
    }

    /**
     * An app opened from the companion (the dock's apps: Discord to stream, say) on the bottom screen, beside the game.
     * The companion's window goes first, and Peanuts+' own bottom screen, which Android keeps above every app on that
     * display, is put away until Game brings it back.
     */
    fun openOnBottom(pkg: String) {
        picker.close()
        val intent = io.github.zahakj.tandem.ui.Dock.launchIntent(this, pkg)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED) ?: return
        val display = displayId()
        val game = gamePackage
        panel.close()
        Thread({
            if (io.github.zahakj.tandem.monitor.GameFeed.secondScreen(game, false) == 0) screenAway = true
            runOnUiThread {
                runCatching { startActivity(intent, android.app.ActivityOptions.makeBasic().setLaunchDisplayId(display).toBundle()) }
                    .onFailure { android.util.Log.w("Tandem", "Companion couldn't open $pkg on the bottom screen", it) }
                // The app shows below; the game keeps the controller (a touch on the app gives it the keys, as Android
                // always does).
                refocusGame(afterMs = 900)
            }
        }, "companion-open-app").start()
    }

    /** The middle button opens the Monitor view rather than the companion (Settings › Tandem Monitor › Middle button opens). */
    private val opensMonitor: Boolean get() = io.github.zahakj.tandem.monitor.MonitorLink.settings.opensMonitor

    /**
     * See [GameCompanion.panelPress]: the companion (or the Monitor, as the player chose), held up with the controller,
     * one press from anywhere; the same press again puts the bottom screen back as it was and gives the game the
     * controller, from whichever of its views shows (MiddleMachine: a click swaps the game's view and the companion).
     */
    /**
     * Presses come one at a time: one that arrives while the last is still settling (its window opening or closing, the
     * controller moving) waits, and when it settles the waiting presses count only by their number: an even number
     * changes nothing, an odd one toggles once from the state the last one left. After the last, a panel that is up
     * takes the controller again, so a late hand-back of an earlier press can't leave the keys with the game.
     */
    private var pressBusy = false
    /** The Monitor view is held up straight by the middle button (not reached from the companion): B leaves it for the game. */
    private var monitorStraight = false
    private var pressesWaiting = 0
    private val pressHandler = android.os.Handler(android.os.Looper.getMainLooper())

    fun panelPress(): Boolean {
        if (pressBusy) { pressesWaiting++; return true }
        val ok = panelPressNow()
        if (ok) { pressBusy = true; pressHandler.postDelayed(::pressSettled, PRESS_SETTLE_MS) }
        return ok
    }

    private fun pressSettled() {
        if (isFinishing || isDestroyed) { pressBusy = false; pressesWaiting = 0; return }
        val waiting = pressesWaiting
        pressesWaiting = 0
        if (waiting % 2 == 1) { panelPressNow(); pressHandler.postDelayed(::pressSettled, PRESS_SETTLE_MS); return }
        pressBusy = false
        if (panel.up && panel.keys) panel.takeKeys()
    }

    private fun panelPressNow(): Boolean {
        val start = if (opensMonitor) GameCompanion.MONITOR else GameCompanion.TANDEM
        if (!panel.up) {
            val before = face.value
            faceBefore = before
            monitorStraight = start == GameCompanion.MONITOR
            if (start == GameCompanion.MONITOR) showMonitor(keys = true) else { picker.close(); face.value = GameCompanion.TANDEM; nav.home(); wake() }
            if (!panel.open()) { face.value = before; return false }
            panel.overGame = forPanel
            learnBottom()
            return true
        }
        // Up (with the controller or watching, on any of its views): a click puts the bottom screen back (MiddleMachine).
        putBack()
        return true
    }

    /**
     * Lets go of the bottom screen after the middle button (its second press, B on the companion): the window goes, the
     * game gets the controller back, and the screen shows what it showed before (the emulator's own, the art, or the
     * companion as it was).
     */
    fun putBack() {
        picker.close()
        val back = when (faceBefore) { GameCompanion.MONITOR -> GameCompanion.TANDEM; else -> faceBefore }
        if (panel.overGame || forPanel) { showGame(); return }
        face.value = back
        wake()
        panel.close()
    }

    /** Back to the game (the companion's B): see [putBack]. */
    fun leave() = putBack()

    /** A controller button reaching the held-up panel. True when it was used. */
    internal fun panelKey(e: android.view.KeyEvent): Boolean {
        val pad = P.of(e.keyCode) ?: return false
        val down = e.action == android.view.KeyEvent.ACTION_DOWN
        if (face.value == GameCompanion.MONITOR) {
            // Controls opened from the companion's quick buttons: B goes back there, on the button it came from.
            val from = controlsFrom
            if (down && pad == P.B && from != null && hub.section == io.github.zahakj.tandem.monitor.HubSection.Controls) {
                monitorBack(); nav.put(from); return true
            }
            if (down) hub.onPad(pad)
            return true
        }
        val rtl = Lang.layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
        // The app picker over the companion: its own grid.
        if (picker.mode != null) {
            if (down) picker.onPad(this, pad, rtl)
            return true
        }
        val notes = io.github.zahakj.tandem.ui.CompanionNotes.open
        val page = notes || io.github.zahakj.tandem.ui.CompanionManual.open || io.github.zahakj.tandem.ui.CompanionAchievements.open
        val move = pad == P.Up || pad == P.Down || pad == P.Left || pad == P.Right
        // A page (notes, the manual, achievements): its own focus takes the D-pad and A (the window has the focus); B
        // goes up one level.
        if (page && (move || pad == P.A)) return false
        if (!down) return true
        if (e.repeatCount > 0 && !move) return true
        val companion = face.value == GameCompanion.TANDEM && !page
        when (pad) {
            P.B -> when {
                notes -> io.github.zahakj.tandem.ui.CompanionNotes.back()
                page -> { io.github.zahakj.tandem.ui.CompanionManual.hide(); io.github.zahakj.tandem.ui.CompanionAchievements.hide() }
                face.value == GameCompanion.DECK -> showCompanion()
                else -> putBack()
            }
            P.L1 -> showGame()
            P.R1 -> showCompanion()
            P.Up, P.Down, P.Left, P.Right -> if (companion) nav.move(pad, rtl) else if (face.value != GameCompanion.TANDEM) showCompanion()
            P.A -> if (companion) nav.at()?.let { companionPress?.invoke(it, false) } else if (face.value != GameCompanion.TANDEM) showCompanion()
            P.Y -> if (companion) nav.at()?.let { companionPress?.invoke(it, true) }
            P.Start -> putBack()
            else -> Unit
        }
        return true
    }

    fun finishQuietly() {
        panel.close()
        finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
    }

    /**
     * The screen back on (the power button, or the lid): the panel went with the screen, and the hand-back then could
     * not touch a dark screen, so the keys may still be down here. Give them back to the game now, or to the panel if
     * it is up.
     */
    private val awake = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: android.content.Context, i: Intent) {
            if (panel.up && panel.keys) panel.takeKeys() else refocusGame(afterMs = 400)
        }
    }

    /**
     * While this shows, the Monitor's two volume sliders follow the volumes moved anywhere else (the volume keys,
     * audio/VolumeKeys.kt, or AYN's panel), as Tandem Monitor's own panel does (MonitorService).
     */
    private fun watchLevels(on: Boolean) {
        if (on == levelsWatched) return
        levelsWatched = on
        if (on) {
            runCatching { contentResolver.registerContentObserver(android.provider.Settings.System.getUriFor(io.github.zahakj.tandem.monitor.AynKeys.BOTTOM_VOLUME), false, levelsChanged) }
            androidx.core.content.ContextCompat.registerReceiver(this, volumeChanged, android.content.IntentFilter(io.github.zahakj.tandem.monitor.MonitorService.VOLUME_CHANGED), androidx.core.content.ContextCompat.RECEIVER_EXPORTED)
        } else {
            runCatching { contentResolver.unregisterContentObserver(levelsChanged) }
            runCatching { unregisterReceiver(volumeChanged) }
        }
    }

    private var levelsWatched = false
    private val levelsChanged = object : android.database.ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) { hubMade?.levels() }
    }
    private val volumeChanged = object : android.content.BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) { hubMade?.levels() }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(awake) }
        watchLevels(false)
        pressHandler.removeCallbacksAndMessages(null)
        panel.close()
        hubMade?.shutdown()
        watch?.stop()
        watch = null
        GameScreens.stop(this)
        GameCompanion.detach(this)
        super.onDestroy()
    }
}

/**
 * The Screenshot and Clip commands (Bindings.kt) pressed inside Tandem: the same as the companion's own Screenshot and
 * Clip chips, for the game it is up for. With no companion up there is no game on the other screen to capture.
 */
object Capture {
    private fun companion(): CompanionActivity? = GameCompanion.current()

    fun screenshot() {
        companion()?.screenshot() ?: nothing()
    }

    fun clip() {
        companion()?.clip() ?: nothing()
    }

    private fun nothing() {
        io.github.zahakj.tandem.ui.Sounds.error()
        io.github.zahakj.tandem.ui.Toasts.show(Tx.s(R.string.play_no_game))
    }
}
