package io.github.zahakj.tandem.ui

import android.app.Presentation
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.withStyle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.activity.setViewTreeOnBackPressedDispatcherOwner
import coil.compose.AsyncImage
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.remember
import io.github.zahakj.tandem.Collections
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.Dates
import io.github.zahakj.tandem.DateKind
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.everPlayed
import io.github.zahakj.tandem.LaunchDisplay
import io.github.zahakj.tandem.Launcher
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.data.playStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

/** Details for whatever is highlighted, shown on the second (bottom) screen. */
class BottomScreen(private val activity: ComponentActivity, display: Display) : Presentation(activity, display) {
    private var view: ComposeView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Never take input focus from the top screen: controller keys always arrive at the activity, which hands
        // them on here (forwardKey) while the library is on this screen.
        window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        // Behind the first frame: the theme's backdrop colour, never the dialog theme's grey.
        window?.let { io.github.zahakj.tandem.StartLook.paint(it, io.github.zahakj.tandem.StartLook.colorOf(Themes.live)) }
        setContentView(
            ComposeView(context).apply {
                setViewTreeLifecycleOwner(activity)
                setViewTreeSavedStateRegistryOwner(activity)
                setViewTreeOnBackPressedDispatcherOwner(activity)
                setContent { BottomRoot(activity, this@BottomScreen, this) }
                QuietSemantics.watch(this)
            }.also { view = it },
        )
        // No Android bars on Tandem's bottom screen either (they follow the focused window of the display, which
        // FocusGuard keeps Tandem's own).
        io.github.zahakj.tandem.SystemBars.hide(window)
        // Laid out over the whole screen from the first frame, bars or not: when a game closes, Android's bar can show
        // for a moment before the bottom-screen home hides it again, and the page must not move up and back down.
        window?.let { w ->
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(w, false)
            w.attributes = w.attributes.apply {
                fitInsetsTypes = 0
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
            w.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        }
        view?.viewTreeObserver?.addOnDrawListener { drawn++ }
    }

    /** Frames drawn since it was last shown ([unpark]): the companion over it waits for a few (GameCompanion.dismissOnce). */
    @Volatile var drawn = 0
        private set

    override fun onStart() {
        super.onStart()
        io.github.zahakj.tandem.SystemBars.hide(window)
        showing = this
        ScreenRoles.bottomShowing = true
    }

    override fun onStop() {
        guard?.let { handler.removeCallbacks(it) }
        guard = null
        parked = false
        // Showing the details again replaces this window with a new one, whose start can come before this stop.
        forget(this)
        super.onStop()
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) io.github.zahakj.tandem.LaunchFrom.touch(bottom = true)
        return io.github.zahakj.tandem.Idle.onTouch(ev) || super.dispatchTouchEvent(ev)
    }

    /**
     * Keys normally reach the activity, which hands them on here ([forwardKey]); this window never takes the focus.
     * But the AYN Thor hands controller input to the presentation of the app in front by itself, and does so while
     * Tandem's screensaver ([io.github.zahakj.tandem.TandemDream]) covers the top screen: then the key wakes it. A
     * key that arrives here any other time goes through the activity, so it is handled exactly as on the top screen
     * (A selects, Start and the screensaver work), never half-handled by this window alone.
     */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        // Hidden in the background: never a key's destination (a hidden window gets none anyway).
        if (parked) return false
        if (io.github.zahakj.tandem.Dreaming.onKey(event)) return true
        val main = activity as? io.github.zahakj.tandem.MainActivity
        if (main != null && main.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) return main.dispatchKeyEvent(event)
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(ev: android.view.MotionEvent): Boolean {
        if (parked) return false
        if (io.github.zahakj.tandem.Dreaming.onMotion(ev)) return true
        val main = activity as? io.github.zahakj.tandem.MainActivity
        if (main != null && main.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) return main.dispatchGenericMotionEvent(ev)
        return super.dispatchGenericMotionEvent(ev)
    }

    /** Hidden while Tandem is in the background ([park]); still the bottom screen Tandem shows when it comes back. */
    var parked = false
        private set

    /**
     * Tandem went to the background: the window is hidden instead of taken down, so coming back shows it again with
     * no new window and no new composition. Hidden means gone from the display: it draws nothing, can't be touched
     * and is no input target, so the controller and the screen belong to whatever runs there (a game, its
     * companion, the bottom-screen home). Its content stops moving with the activity's lifecycle.
     */
    fun park() {
        if (parked || !isShowing) return
        parked = true
        guard?.let { handler.removeCallbacks(it) }
        guard = null
        window?.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        hide()
    }

    /** Shows the parked window again. False when there is nothing to show (it was taken down meanwhile). */
    fun unpark(): Boolean {
        if (!parked) return isShowing
        parked = false
        window?.clearFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        drawn = 0
        // On a hidden (not dismissed) dialog, show() only makes its window visible again.
        show()
        io.github.zahakj.tandem.SystemBars.hide(window)
        showing = this
        ScreenRoles.bottomShowing = true
        return isShowing
    }

    /**
     * Back after the screensaver (this screen stayed up under it): the library here takes the controls again at
     * once, and [ControlsGuard] checks a moment later that it really holds them.
     */
    fun afterDream() {
        takeControls()
        if (ScreenRoles.libraryOnBottom) watchControls()
    }

    /**
     * A key from the controller (already remapped: A is select) for the library drawn here. True when it was used.
     * With the library here and nothing on this screen holding the focus (so nothing could use the key), it asks for
     * the focus and tries once more; if that finds nothing to focus either, [ControlsGuard] puts things right within
     * a second instead of leaving every button but X dead.
     */
    fun forwardKey(event: android.view.KeyEvent): Boolean {
        val v = view ?: return false
        if (v.dispatchKeyEvent(event)) return true
        if (event.action != android.view.KeyEvent.ACTION_DOWN || !ScreenRoles.libraryOnBottom || v.hasFocus()) return false
        if (v.requestFocus()) {
            Nav.focusTick++
            return v.dispatchKeyEvent(event)
        }
        if (event.repeatCount == 0) watchControls()
        return false
    }

    /** Home, or back with the library here: make sure it holds the controls (and its remembered item the focus). */
    fun takeControls() {
        view?.let { if (!it.hasFocus()) it.requestFocus() }
        Nav.focusTick++
    }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var guard: Runnable? = null

    /** Checks once, [ControlsGuard.GRACE_MS] from now, that the library here can take the controls; fixes it if not. */
    internal fun watchControls() {
        if (guard != null) return
        Nav.focusTick++
        val check = Runnable {
            guard = null
            val v = view
            val fix = ControlsGuard.decide(
                libraryOnBottom = ScreenRoles.libraryOnBottom && showing === this@BottomScreen,
                focused = v?.hasFocus() == true || v?.requestFocus() == true,
                libraryLoaded = Libraries.all != null,
                scanning = LibraryScan.scanning,
                onHome = Nav.route == Route.Home,
            )
            if (fix != ControlsGuard.Fix.None) android.util.Log.w("Tandem", "Bottom screen without the controls: $fix")
            when (fix) {
                ControlsGuard.Fix.None, ControlsGuard.Fix.Wait -> Unit
                ControlsGuard.Fix.Load -> LibraryScan.ensureLoaded(activity)
                ControlsGuard.Fix.SwapBack -> ScreenRoles.swapFailed()
            }
        }
        guard = check
        handler.postDelayed(check, ControlsGuard.GRACE_MS)
    }

    companion object {
        /** The bottom screen on show right now. */
        private var showing: BottomScreen? = null

        private fun forget(screen: BottomScreen) {
            if (showing === screen) {
                showing = null
                ScreenRoles.bottomShowing = false
            }
        }

        /** Shows the bottom screen on the first secondary display, if the device has one. */
        fun showOn(activity: ComponentActivity): BottomScreen? {
            val display = LaunchDisplay.presentation(activity) ?: return null
            val screen = runCatching { BottomScreen(activity, display) }.getOrNull() ?: return null
            return try {
                screen.show()
                screen
            } catch (t: Throwable) {
                // Dialog.show() runs onStart (which marks the bottom screen as showing) before adding the window, so a
                // window Android refused would leave the library "on the bottom screen" with no bottom screen: the top
                // screen showed the details and nothing anywhere took the controls.
                android.util.Log.w("Tandem", "Couldn't show the bottom screen", t)
                forget(screen)
                null
            }
        }
    }
}

/**
 * The bottom screen's content: the details, or (with the screens swapped) the whole library, given the activity as
 * its context so everything that starts apps, asks for results or handles Back works exactly as on the top screen.
 */
@Composable
private fun BottomRoot(activity: ComponentActivity, screen: BottomScreen, view: ComposeView) {
    val main = activity as? io.github.zahakj.tandem.MainActivity
    SwapStage(ScreenSlot.Bottom) { BottomStageContent(activity, main, screen, view) }
}

@Composable
private fun BottomStageContent(activity: ComponentActivity, main: io.github.zahakj.tandem.MainActivity?, screen: BottomScreen, view: ComposeView) {
    if (ScreenRoles.libraryOnBottom && main != null) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalContext provides activity,
            androidx.activity.compose.LocalOnBackPressedDispatcherOwner provides activity,
            androidx.activity.compose.LocalActivityResultRegistryOwner provides activity,
        ) { LibraryRoot(main) }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            view.requestFocus()
            // The startup splash has nothing to focus, so the check below waits for the library. Something must be
            // loading it: on a cold start the first scan may have belonged to the top screen's library, which this
            // screen just replaced (see ScanRunner).
            LibraryScan.ensureLoaded(activity)
            val libraries = androidx.compose.runtime.snapshotFlow { Libraries.all }
            if (kotlinx.coroutines.withTimeoutOrNull(4000) { libraries.first { it != null } } == null) {
                LibraryScan.ensureLoaded(activity)
                libraries.first { it != null }
            }
            // If the controls never arrive here (the device won't focus a view on this screen), swap back.
            delay(1500)
            if (ScreenRoles.libraryOnBottom && !view.hasFocus()) screen.watchControls()
        }
    } else {
        TandemTheme { BottomContent() }
    }
}


/**
 * The details screen follows the highlight at once for a press, but not every step of a skim (a held D-pad repeats
 * every 50 ms): each step there would compose a whole new details page and cross-fade a full-screen picture, and the
 * two screens share one render thread, so the other screen's frames came late. Like Spotlight's art
 * ([SpotlightSteps.ART_SETTLE_MS]), it shows the highlight once it rests.
 */
object DetailsSkim {
    /** A change this soon after the one before it is part of a skim. */
    const val SKIM_MS = 300L

    /** How long the highlight rests in a skim before the details show it. */
    const val SETTLE_MS = SpotlightSteps.ART_SETTLE_MS

    /** The wait before showing a highlight that changed [sinceLast] ms after the change before it. */
    fun wait(sinceLast: Long): Long = if (sinceLast in 0 until SKIM_MS) SETTLE_MS else 0L
}

/** [selected] as the details show it: at once, or in a skim once it rests ([DetailsSkim]). */
@Composable
private fun skimSettled(selected: Selected): Selected {
    var shown by remember { mutableStateOf(selected) }
    val lastChange = remember { longArrayOf(-DetailsSkim.SKIM_MS) }
    androidx.compose.runtime.LaunchedEffect(selected) {
        if (shown == selected) return@LaunchedEffect
        val now = android.os.SystemClock.uptimeMillis()
        val wait = DetailsSkim.wait(now - lastChange[0])
        lastChange[0] = now
        if (wait > 0) kotlinx.coroutines.delay(wait)
        shown = selected
    }
    return shown
}

/** Everything on the details screen. Public so the swapped-screens mode can show it on the other display. */
@Composable
fun BottomContent() {
    // A game that was hidden (or rescanned away) while highlighted is never left on show.
    val selected = when (val s = skimSettled(Selection.current)) {
        is Selected.GameItem -> if (Libraries.of(s.game) == null || !Privacy.canShow(s.game)) Selected.Home else s
        else -> s
    }
    val mode = Store.settings.bottomMode
    // How far down Spotlight's status pill reaches (top right), so the now-playing banner drops below it.
    var pillClear by remember { mutableStateOf(0.dp) }
    val spotlight = mode != "clock" && Spotlight.wanted(selected)
    // The wallpaper is the screen's own, drawn by its SwapStage. The details sit above a running scrape's card,
    // never under it.
    // Trying layouts the details step back: their button pill (A Open, L1 R1 Groups) would say the wrong thing.
    Box(Modifier.fillMaxSize().clearOfScrapeCard().awayWhileTrying()) { Details(selected, mode, spotlight) { pillClear = it } }
    // Trying layouts (Start › Layout): a card of the one on the other screen, so both screens say the same, and the
    // try-on's buttons where the details' button pill was.
    androidx.compose.animation.AnimatedVisibility(
        LayoutSwitch.open, Modifier.fillMaxSize(),
        enter = fadeIn(Motion.fade(180)) + androidx.compose.animation.scaleIn(Motion.move(), initialScale = 0.9f), exit = fadeOut(Motion.fade(140)),
    ) {
        Box(Modifier.fillMaxSize().background(Palette.NightDeep.copy(alpha = 0.35f)), contentAlignment = Alignment.Center) {
            LayoutTryOnCard(Modifier.padding(24.dp))
            TryOnHints(Modifier.align(Alignment.BottomEnd).padding(14.dp))
        }
    }

    // What's new on the other screen: the deck's slides, the one on show lit, so both screens say the same.
    androidx.compose.animation.AnimatedVisibility(
        io.github.zahakj.tandem.ui.whatsnew.WhatsNew.open, Modifier.fillMaxSize(),
        enter = fadeIn(Motion.fade(180)) + androidx.compose.animation.scaleIn(Motion.move(), initialScale = 0.92f), exit = fadeOut(Motion.fade(140)),
    ) {
        Box(Modifier.fillMaxSize().background(Palette.NightDeep.copy(alpha = 0.6f)).swallowTaps(), contentAlignment = Alignment.Center) {
            io.github.zahakj.tandem.ui.whatsnew.WhatsNewCompanion(Modifier.padding(20.dp))
        }
    }
    // A running scrape's card, along the bottom edge (under the screensaver's dimming, which BottomExtras draws).
    ScrapeCard()
    BottomExtras(bannerTop = if (spotlight) pillClear else 0.dp)
    ThemeOverlay()
}

@Composable
private fun Details(selected: Selected, mode: String, spotlight: Boolean, onPill: (androidx.compose.ui.unit.Dp) -> Unit) {
    val prism = Nav.route == Route.Home && Store.settings.look.homeLayout == "prism"
    if (LookQr.link != null) {
        // Share my look › Show QR: a code for a phone's camera.
        LookQrScreen()
    } else if (SmartFolderForm.folderId != null) {
        // The smart folder editor's live preview (SmartFolderForm.kt).
        SmartPreview()
    } else if (PlazaBottom.active) {
        // The Plaza's highlighted visitor, or your own card while Me is open (PlazaScreen.kt).
        PlazaBottomView()
    } else if (HandbookBottom.active) {
        // The Handbook: the page's contents or the picture being read (HandbookScreen.kt).
        HandbookBottomView()
    } else if (RadioPanel.open != null) {
        // The Wi-Fi or Bluetooth list's highlighted network or device (RadioPopups.kt).
        RadioBottomView()
    } else if (GalleryBottom.active) {
        // The Gallery's browser: the timeline or the albums, the date scrubber and its hints (GalleryApp.kt).
        GalleryBottomView()
    } else if (SystemBottom.active) {
        // System's highlighted app or file, or the breakdown of its tab (SystemApp.kt).
        SystemBottomView()
    } else if (mode == "clock") {
        ClockFace()
    } else AnimatedContent(
        spotlight to selected, contentKey = { it.first }, label = "bottom-kind",
        transitionSpec = {
            val from = initialState.second
            val to = targetState.second
            if (prism && ((from is Selected.System && to is Selected.GameItem) ||
                    (from is Selected.GameItem && to is Selected.System))) {
                fadeIn(Motion.fade(prismPageMs)) togetherWith fadeOut(Motion.fade(80))
            } else fadeIn(Motion.fade(220)) togetherWith fadeOut(Motion.fade(160))
        },
    ) { (big, s) ->
        // Systems, folders, collections and apps (and on the icon grid, games too) in Spotlight's full-screen look;
        // moving between a game and a system cross-fades from one look to the other, each keeping what it showed.
        // Match Prism's console lift in either direction without changing subsequent list navigation.
        val entering = prism && transition.currentState == EnterExitState.PreEnter
        if (big) {
            SpotlightView(s, showNameWithIcon = entering && s is Selected.System, onStatusPill = onPill)
        } else {
            Box(Modifier.fillMaxSize()) { LayoutDetails(s, mode, logoDelayMs = if (entering) 0L else 140L) }
        }
    }
}

/** A game (and anything Spotlight doesn't show) in the details of the layouts other than the icon grid. */
@Composable
private fun LayoutDetails(selected: Selected, mode: String, logoDelayMs: Long) {
    run {
        SpotlightGround(mode != "art" && mode != "both" && selected is Selected.GameItem)
        AnimatedContent(selected, transitionSpec = { fadeIn(Motion.fade(260)) togetherWith fadeOut(Motion.fade(200)) }, label = "bottom") { s ->
            when (s) {
                is Selected.GameItem -> GameDetails(s.game, mode, logoDelayMs)
                is Selected.Group -> GroupDetails(s.title, s.subtitle, s.games, s.color, s.target != null)
                is Selected.System -> {
                    val games = remember(s.library, Store.meta, Privacy.view) { Collections.visible(s.library.games) }
                    SystemDetails(s.library.platform, games)
                }
                is Selected.Setting -> SettingDetails(s)
                is Selected.App -> AppDetails(s.pkg, chrome = true)
                is Selected.Bar -> SystemBarPreview(s.id)
                // Inside Settings the screen is a calm companion (its wallpaper stills and softens, Backdrops.kt): an
                // open page's summary, or Pip's greeting over all of it, never widget cards floating over half of it.
                Selected.Home -> if (Nav.inSettings) SettingsIdle.page?.let { SettingDetails(it) } ?: Greeting() else BottomWidgets { Greeting() }
            }
        }
    }
}

/**
 * The theme's background over the wallpaper while [on] (a game's details), outside the details'
 * cross-fade, so moving between games never lets the wallpaper show through between two pictures.
 */
@Composable
private fun SpotlightGround(on: Boolean) {
    WallpaperCover.Cover(LocalScreenSlot.current, on)
    val a = androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, Motion.fade(260), label = "spotlight-ground")
    val ground = Palette.Night
    Spacer(Modifier.fillMaxSize().drawBehind { val v = a.value; if (v > 0.001f) drawRect(ground, alpha = v) })
}

@Composable
private fun GameDetails(game: Game, mode: String, logoDelayMs: Long) {
    // From the list of running games Tandem already keeps, so moving between games never asks Shizuku.
    val resumable = RunningGames.list.any { it.game?.key == game.key }
    when (mode) {
        "art" -> ArtOnly(game, resumable)
        "both" -> BoxWithConstraints(Modifier.fillMaxSize()) {
            // The same room for the logo as in the details' usual look (detailsLogoBox), never more than leaves the
            // story its few lines (ArtWithInfo's paddings: 32 dp each way).
            val lines = detailsStoryLines(maxHeight)
            val logo = detailsLogoBox(maxWidth - 68.dp, maxHeight, story = storyLine(game.meta.description) != null, cap = detailsLogoCap(maxHeight, 64.dp))
            ArtWithInfo(game, resumable) {
                AnimatedLogo(game, maxWidth = logo.width, maxHeight = logo.height, entranceDelayMs = logoDelayMs,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 4.dp), textAlign = TextAlign.Center)
                GameInfo(game, resumable, descriptionLines = lines, pinHints = false)
            }
        }
        else -> ArtDetails(game, resumable, logoDelayMs)
    }
}

/**
 * A game's details, in every home layout: the game alone, never half game and half wallpaper. Its art fills the
 * screen and fades, down to where its words begin, into the theme's background (which [Details] lays behind it), so
 * the logo rests on the art and the info under it reads over any picture and any wallpaper.
 */
@Composable
private fun ArtDetails(game: Game, resumable: Boolean, logoDelayMs: Long) {
    val look = Store.settings.look
    // Where the info starts (px from the top), so the fade ends just there whatever the info's height.
    var infoTop by remember(game.key) { mutableFloatStateOf(-1f) }
    var artTop by remember { mutableFloatStateOf(0f) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val lines = detailsStoryLines(maxHeight)
        // Never more room for the logo than leaves the story its few lines (the column's paddings: 20 dp each way).
        val logo = detailsLogoBox(maxWidth - 52.dp, maxHeight, story = storyLine(game.meta.description) != null, cap = detailsLogoCap(maxHeight, 40.dp))
        Box(Modifier.fillMaxSize().onPlaced { artTop = it.positionInRoot().y }.spotlightDetailsFade { infoTop - artTop }) {
            // A picture too small to cover the screen sits at the top, above the logo and the words (ContainedArt).
            SpotlightArt(game, if (look.spotlightBackdrop == "art") "art" else "blur", look.spotlightMotion, place = Alignment.TopCenter)
        }
        if (resumable) runningOf(game)?.let { LiveBadge(it, Modifier.align(Alignment.TopEnd).padding(16.dp)) }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 26.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            AnimatedLogo(game, maxWidth = logo.width, maxHeight = logo.height, entranceDelayMs = logoDelayMs,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp), textAlign = TextAlign.Center)
            // The facts, trophies and story share one soft scrim of the art's shade, as deep as the brightest of the art
            // behind them needs for 4.5:1 (ArtSpot): none on dark art, a soft pane under white sky.
            val spot = rememberArtSpot()
            Column(
                Modifier.fillMaxWidth().onPlaced { infoTop = it.positionInRoot().y }.artScrim(spot, ArtScrim.Soft),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) { ProvideArtNeed(spot) { GameInfo(game, resumable, descriptionLines = lines, pinHints = false, onArt = true) } }
        }
    }
}

/**
 * The room a game's logo gets in its details on a screen [width] by [height] (the room beside the edges): most of the
 * width up to 420 dp, and about a third of the height (120 to 170 dp), a little less when the game has a [story] to
 * make room for it (96 to 150 dp). [AnimatedLogo] sizes it by area within that box, so a wide logo and a nearly
 * square one weigh about the same. The setting's logo size (Hero.logoScale) scales it as before, never past [cap]
 * (detailsLogoCap), so on a short screen the logo gives way before the story's few lines.
 */
internal fun detailsLogoBox(width: Dp, height: Dp, story: Boolean = false, cap: Dp = Dp.Infinity): DpSize {
    val s = (Hero.logoScale / 0.7f).coerceIn(0.6f, 1.4f)
    val h = if (story) (height * 0.24f).coerceIn(96.dp, 150.dp) else (height * 0.3f).coerceIn(120.dp, 170.dp)
    return DpSize(minOf(width * 0.86f, 420.dp), minOf(h * s, cap))
}

/** The story's guaranteed whole lines in a game's details, however much else the screen shows. */
internal const val StoryMinLines = 4

/**
 * The most height a game's logo may take in its details on a screen [height] tall with [chrome] of paddings, so that
 * under it the facts, the trophies-and-status line, the hints and [StoryMinLines] whole lines of story always fit:
 * measured from the text sizes in use (font scale included), worked out once per screen size, nothing per frame.
 */
@Composable
internal fun detailsLogoCap(height: Dp, chrome: Dp): Dp {
    val d = androidx.compose.ui.platform.LocalDensity.current
    val story = with(d) { StoryLineHeight.toDp() }
    val words = with(d) { 20.sp.toDp() }
    // The logo's own gap under it, the gaps between the rows, the facts and trophies lines, the hint pill (36 dp, a
    // little more with a large font) and the story.
    val rest = 6.dp + 7.dp * 5 + 2.dp + words * 2 + maxOf(36.dp, words + 16.dp) + story * StoryMinLines
    return (height - chrome - rest).coerceAtLeast(40.dp)
}

/**
 * How many lines of story a game's details show on a screen [height] tall: about a third of it (a paragraph, 4 to 10
 * lines of about 21 dp), never the one or two of a ticker. Fewer only on a screen too short for even the smallest
 * logo ([GameInfo] gives the story what is left, in whole lines; detailsLogoCap keeps [StoryMinLines] of them).
 */
internal fun detailsStoryLines(height: Dp): Int = (height * 0.34f / 21.dp).toInt().coerceIn(StoryMinLines, 10)

/**
 * The art above the info: whole down to a little over the logo, then fading so that from where the info begins
 * ([infoTop], px; until it is known, 55 % down) only about a tenth of it is left over the theme's background.
 */
private fun Modifier.spotlightDetailsFade(infoTop: () -> Float): Modifier =
    graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }.drawWithCache {
        val f = (infoTop().takeIf { it > 0f } ?: (size.height * 0.55f)) / size.height
        val at = f.coerceIn(0.3f, 0.9f)
        val mask = Brush.verticalGradient(
            0f to Color.Black, (at - 0.3f) to Color.Black, (at - 0.12f) to Color.Black.copy(alpha = 0.45f),
            at to Color.Black.copy(alpha = 0.14f), 1f to Color.Black.copy(alpha = 0.1f),
        )
        onDrawWithContent {
            drawContent()
            drawRect(mask, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
        }
    }

/**
 * A game's details under its logo, calm: one line of facts (with the studio and players when they fit), one compact
 * line of trophies and status when there are any, then the story on the art itself as whole lines, and the button
 * hints. The facts end with the time played (a plain fact, once). Without a story, the box and a few facts.
 */
@Composable
private fun ColumnScope.GameInfo(game: Game, resumable: Boolean, descriptionLines: Int, pinHints: Boolean = true, onArt: Boolean = false) {
    // Over art (Spotlight), the words get a shadow, as on the top screen.
    @Composable
    fun androidx.compose.ui.text.TextStyle.art() = if (onArt) overArt() else this
    // One quiet line of facts (system · year · genre · ★ and the rest), the studio and players joining it while the
    // line has room; a fact that comes in late (Native) joins the line, so nothing under it moves.
    FactsLine(game, MaterialTheme.typography.labelLarge.art(), if (onArt) Palette.Text.copy(alpha = 0.88f) else Palette.Muted, extra = playedFact(game.meta))
    // On this week's board: why, with the facts behind it (larger while the board itself is on show).
    val onBoard = WeekBoardOn.pickOf(game) != null
    WeekReason(game, onArt, large = onBoard)
    // Trophies and the game's status share one short line, so they never take the story's room.
    TrophyStatusLine(game, MaterialTheme.typography.labelLarge.art(), onArt)
    val description = remember(game.meta.description) { storyLine(game.meta.description) }
    if (description != null) {
        // The page's reading, plain on the art: as many whole lines as are left (detailsLogoCap keeps a few).
        PlainStory(description, game, Modifier.fillMaxWidth().weight(1f, fill = false), lines = descriptionLines)
    } else if (pinHints) {
        // No description: the space below shows the game's box and a few facts instead of a big empty gap.
        GameFacts(game, Modifier.weight(1f))
    }
    if (pinHints && description != null) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(2.dp))
    // In the same place and look as every other item's hints (HintBar): the end corner, on a soft pill.
    HintBar(Modifier.align(Alignment.End).awayUnderMenus()) {
        ButtonHint("A", Tx.s(if (resumable) R.string.screens_hint_resume else R.string.screens_hint_play), Palette.Mint)
        // A game still open: Y closes it (twice), as on the icon grid's Resume card.
        val running = if (resumable) runningOf(game) else null
        if (running != null) CloseHint(running, Tx.s(R.string.common_close)) else ButtonHint("Y", Tx.s(R.string.screens_hint_options), Palette.Butter, glyph = Glyph.Menu)
        // On This week's board X re-rolls the row; on Spotlight X opens the whole story, unless the X button setting
        // gave it away.
        if (onBoard) ButtonHint("X", Tx.s(R.string.week_hint_reroll), Palette.Sky)
        else if (SpotlightMode.enabled && SpotlightMode.ownsX) ButtonHint("X", Tx.s(R.string.screens_hint_more), Palette.Sky)
        else homeX().let { x -> ButtonHint("X", Tx.s(x ?: R.string.screens_hint_search), Palette.Sky, glyph = if (x == null) Glyph.Search else null) }
        // The board as a popup: L1 / R1 do nothing there.
        if (!onBoard || !WeekBoardOn.popup) ListSwitchHint()
    }
}

/** The line height of a story in a game's details. */
internal val StoryLineHeight = 21.sp

/**
 * The facts line ([gameFactsLine]) with as much of the credits as fits on the one line: studio, publisher and
 * players; then without the players; then with one studio; then the facts alone (on two lines only when even they
 * are too long for one). Measured once per game, width and text size, never per frame.
 */
@Composable
internal fun FactsLine(game: Game, style: androidx.compose.ui.text.TextStyle, color: Color, modifier: Modifier = Modifier, extra: String? = null) {
    val facts = listOfNotNull(gameFactsLine(game), extra).joinParts()
    val meta = game.meta
    val credits = remember(meta.developer, meta.publisher, meta.players, io.github.zahakj.tandem.Lang.revision.intValue) { creditsParts(meta) }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer(cacheSize = 4)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = constraints.maxWidth
        // The shadow never changes a line's width: measured without it, so the art's glow growing doesn't measure again.
        val plain = style.copy(shadow = null)
        val line = remember(facts, credits, width, plain) {
            val (studios, players) = credits
            listOf(
                listOf(facts) + studios + listOfNotNull(players),
                listOf(facts) + studios,
                listOf(facts) + studios.take(1),
            ).distinct().map { it.joinParts() }.firstOrNull { text ->
                !measurer.measure(text, plain, maxLines = 1, constraints = androidx.compose.ui.unit.Constraints(maxWidth = width)).hasVisualOverflow
            }
        }
        Text(line ?: facts, style = style, color = color, maxLines = if (line == null) 2 else 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * "🏆 12/40 · ▶ Playing": the game's achievements and its status on one short line under the facts, each in its own
 * colour; nothing (no room kept) when it has neither. Trophies looked up late slide the line in.
 */
@Composable
internal fun TrophyStatusLine(
    game: Game, style: androidx.compose.ui.text.TextStyle, onArt: Boolean, modifier: Modifier = Modifier, lightWords: Boolean = false,
) {
    val t = trophies(game)
    val status = game.meta.playStatus
    val sep = if (lightWords) Color.White.copy(alpha = 0.7f) else if (onArt) Palette.Text.copy(alpha = 0.6f) else Palette.Muted
    // Light words over art ([artText]: a dark glow under them) keep their colour but light enough to read on that glow
    // (a pale green "Playing" on a bright cover was lost); otherwise readable on the theme's ground.
    fun ink(c: Color) = when {
        lightWords -> Contrast.readable(c, Color.Black, Color.White)
        onArt -> Palette.readable(c)
        else -> c
    }
    val parts = listOfNotNull(t?.let { it.text to ink(it.color) }, status?.let { it.chip to ink(it.color) })
    androidx.compose.animation.AnimatedVisibility(
        parts.isNotEmpty(), modifier,
        enter = fadeIn() + androidx.compose.animation.expandVertically(), exit = fadeOut() + androidx.compose.animation.shrinkVertically(),
    ) {
        val rtl = rtlNow
        val text = androidx.compose.ui.text.buildAnnotatedString {
            parts.forEachIndexed { i, (words, c) ->
                if (i > 0) withStyle(androidx.compose.ui.text.SpanStyle(color = sep)) { append(" · ") }
                withStyle(androidx.compose.ui.text.SpanStyle(color = c)) { append(if (rtl) Tx.isolate(words) else words) }
            }
        }
        Text(text, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Button hints for what is under a popup (the Start panel, a Y menu, any overlay) fade while it is open, keeping their
 * room so nothing moves, as the icon grid's zoom hint does: they would say what the buttons did before it opened.
 */
@Composable
fun Modifier.awayUnderMenus(): Modifier {
    val covered = StartMenu.open || Nav.overlayOpen || IconGrid.menu != null
    val a by androidx.compose.animation.core.animateFloatAsState(if (covered) 0f else 1f, Motion.fade(if (covered) 90 else 220), label = "away-menus")
    return graphicsLayer { alpha = a }
}

/**
 * L1 / R1: what they do here. Inside a system, collection or genre (a page or a popup) the same thing: Zoom in its
 * grid, a long jump in its other views (ShoulderJump.kt). On Home each layout's pages or sections, the shelves, or the
 * icon grid's zoom (GroupPaging.kt).
 */
@Composable
internal fun ListSwitchHint() {
    val route = Nav.route
    val label = when (val r = route) {
        is Route.System -> ShoulderJump.label(Store.settings.look.openView)
        is Route.Collection -> if (r.id == io.github.zahakj.tandem.ThisWeek.ID) null else ShoulderJump.label(Store.settings.look.openView)
        // A system or collection open over Home: Zoom in its grid, a long jump in its other views (ShoulderJump.kt).
        Route.Home -> if (FolderPopup.route != null) ShoulderJump.label(Store.settings.look.openView) else when (Store.settings.look.homeLayout) {
            "grid" -> R.string.screens_switch_zoom
            "shelves" -> R.string.screens_switch_rows
            "orbit" -> R.string.screens_switch_groups
            // Carousel's reels, Library's order, Console's tabs, Spotlight's and Stage's strips show L1 and R1 on the
            // top screen already: no second hint for them here.
            else -> null
        }
        else -> null
    }?.let { Tx.s(it) } ?: return
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        // Zoom as a magnifier between the two (Button hints: icons), as in the icon grid's caption.
        if (label == Tx.s(R.string.screens_switch_zoom) && Store.settings.look.hintStyle != "words") {
            ZoomGlyphHint()
        } else {
            ButtonHint("L1", "", Palette.Lavender)
            ButtonHint("R1", label, Palette.Lavender)
        }
    }
}

/** L1, a magnifier with a plus, R1: zoom, said in a picture; a screen reader hears "L1 R1: Zoom". */
@Composable
internal fun ZoomGlyphHint(tappable: Boolean = true, color: Color = Palette.Text) {
    Row(
        Modifier.semantics(mergeDescendants = true) { contentDescription = listOf("L1", "R1", Tx.s(R.string.screens_switch_zoom)).joinToString(" ") },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        ButtonHint("L1", "", Palette.Lavender, tappable = tappable)
        GlyphIcon(Glyph.Zoom, color, Modifier.size(18.dp))
        ButtonHint("R1", "", Palette.Lavender, tappable = tappable)
    }
}

/** The box art (when the hero above shows something else) next to a few facts, centred in the space it has. */
@Composable
private fun GameFacts(game: Game, modifier: Modifier) {
    val lib = Libraries.of(game)
    val meta = game.meta
    val heroShown = lib?.let { it.hero(game) ?: it.screenshot(game) } != null
    val box = if (heroShown) lib?.box(game) else null
    val facts = buildList {
        add(Tx.s(R.string.screens_fact_times_played) to if (meta.playCount > 0) "${meta.playCount}" else Tx.s(R.string.screens_fact_not_yet))
        meta.timeToBeat?.takeIf { it.any }?.let { t ->
            val h = io.github.zahakj.tandem.data.TimeToBeat
            val parts = listOfNotNull(
                t.main.takeIf { it > 0 }?.let { Tx.s(R.string.screens_ttb_main, h.hours(it)) },
                t.extra.takeIf { it > 0 }?.let { Tx.s(R.string.screens_ttb_extras, h.hours(it)) },
                t.complete.takeIf { it > 0 }?.let { Tx.s(R.string.screens_ttb_100, h.hours(it)) },
            )
            add(Tx.s(R.string.screens_fact_time_to_beat) to parts.joinParts())
        }
        if (meta.lastPlayed > 0) add(Tx.s(R.string.screens_fact_last_played) to relative(meta.lastPlayed))
        if (meta.firstSeen > 0) add(Tx.s(R.string.screens_fact_added) to Dates.text(meta.firstSeen, DateKind.Added))
        game.group?.let { add(Tx.s(R.string.screens_fact_folder) to it) }
        add(Tx.s(R.string.screens_fact_file) to game.file.name)
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
        if (box != null) {
            AsyncImage(
                box, game.title,
                Modifier.fillMaxHeight(0.9f).widthIn(max = 200.dp).aspectRatio(0.8f, matchHeightConstraintsFirst = true).shadow(10.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit,
            )
        }
        // Only as many facts as fit the space: on a short area the last ones are left out, never cut in half.
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            val fit = ((maxHeight + 8.dp) / 42.dp).toInt().coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, value) in facts.take(fit)) {
                    Column {
                        Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1)
                        Text(value, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/**
 * "Switch · 2026 · Adventure · ★ 4.7 · ⚡ Native" from whatever is known, on one quiet line in place of a row of pills:
 * the system, its discs, year, genres, rating, extras, favourite and time to beat.
 */
@Composable
internal fun gameFactsLine(game: Game, genres: Boolean = true): String {
    val meta = game.meta
    return buildList {
        add(game.platform.shortName)
        // A multi-disc game shown as one tile (Discs.kt).
        if (game.discs.size > 1) add(Tx.p(R.plurals.screens_discs, game.discs.size))
        meta.year?.let { add("$it") }
        // Left out where a layout lists them in its own details (Spotlight's Genres).
        if (genres) addAll(meta.genres.map(Collections::tidyGenre).distinctBy { it.lowercase() }.take(3))
        meta.rating?.let { add("★ ${"%.1f".format(io.github.zahakj.tandem.Lang.locale, it * 5)}") }
        addAll(gameExtrasWords(game))
        if (meta.favorite) add(Tx.s(R.string.screens_favorite))
        // HowLongToBeat: the main story and 100%, when known.
        meta.timeToBeat?.takeIf { it.any }?.let { t ->
            val h = io.github.zahakj.tandem.data.TimeToBeat
            val main = listOf(t.main, t.extra).firstOrNull { it > 0 }
            add(Tx.s(R.string.screens_ttb_chip, listOfNotNull(main?.let { h.hours(it) }, t.complete.takeIf { it > 0 }?.let { Tx.s(R.string.screens_ttb_complete, h.hours(it)) }).joinParts()))
        }
    }.joinParts()
}

/** A game's studios (developer, then a different publisher) and its players ("1–4 players"), from whatever is known. */
internal fun creditsParts(m: io.github.zahakj.tandem.data.GameMeta): Pair<List<String>, String?> {
    val players = m.players?.trim()?.replace('-', '–')?.takeIf { it.isNotEmpty() }?.let { p ->
        when {
            p == "1" -> Tx.s(R.string.screens_players_one)
            p.firstOrNull()?.isDigit() == true -> Tx.s(R.string.screens_players, p)
            else -> p
        }
    }
    val studios = listOfNotNull(m.developer?.takeIf { it.isNotBlank() }, m.publisher?.takeIf { it.isNotBlank() && !it.equals(m.developer, ignoreCase = true) })
    return studios to players
}

/** "3 minutes ago", "Yesterday", or "just now". */
private fun relative(time: Long): String {
    val now = System.currentTimeMillis()
    return if (now - time < 60_000) Tx.s(R.string.screens_just_now) else Dates.relative(time, now)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupDetails(title: String, subtitle: String, games: List<Game>, color: Color, hasMenu: Boolean, icon: (@Composable () -> Unit)? = null) {
    val covers = remember(games, Store.meta) { coversOf(games, 5) }
    val played = games.sumOf { it.meta.playSeconds }
    Column(Modifier.fillMaxSize().clearOfNowPlaying().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        // The fan takes what the text leaves (up to 190 dp), so a short screen shrinks it instead of cutting the hints.
        if (icon != null) icon() else if (covers.isEmpty()) Pip(130.dp, mood = 1) else CoverFan(covers, spread = 1.4f, modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp).fillMaxHeight().weight(1f, fill = false).riseIn(title).floating(title.hashCode(), bob = 5.dp))
        Spacer(Modifier.height(22.dp))
        // The words and hints on a card that reads on any wallpaper (Legible.kt).
        LegibleSurface(Modifier.fillMaxWidth(), RoundedCornerShape(Radius.XL), padding = 14.dp) { l ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, Modifier.riseIn(title, 1, 16.dp), style = MaterialTheme.typography.displaySmall, color = l.text, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.titleMedium, color = l.accent(color), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                // Under a minute isn't worth a line.
                if (played >= 60) Text(Tx.s(R.string.screens_played_in_here, formatPlayLong(played)), style = MaterialTheme.typography.bodyMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ButtonHint("A", Tx.s(R.string.screens_hint_open), l.accent(color))
                    if (hasMenu) ButtonHint("Y", Tx.s(R.string.screens_hint_options), l.accent(Palette.Butter))
                    ListSwitchHint()
                }
            }
        }
    }
}

/**
 * A highlighted system: the theme pack's hero and logo when it has them, otherwise the cover fan (or the system's
 * own icon for Android games and pack icons: never one app's icon standing in for a whole system).
 */
@Composable
private fun SystemDetails(platform: io.github.zahakj.tandem.Platform, games: List<Game>) {
    val color = Palette.forName(platform.id)
    val shown = SystemHeroDetails(platform, games, games.sumOf { it.meta.playSeconds }) {
        ButtonHint("A", Tx.s(R.string.screens_hint_open), color)
        ButtonHint("Y", Tx.s(R.string.screens_hint_options), Palette.Butter, glyph = Glyph.Menu)
        ListSwitchHint()
    }
    if (!shown) {
        GroupDetails(
            platform.name, Tx.p(R.plurals.screens_games, games.size), games, color, true,
            icon = if (platform.isApps || ThemePacks.systemIcon(platform.id) != null) ({ SystemIcon(platform, 150.dp) }) else null,
        )
    }
}

/** A setting highlighted on the top screen, explained. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingDetails(s: Selected.Setting) {
    Column(Modifier.fillMaxSize().clearOfNowPlaying().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Pip(110.dp, mood = 0)
        Spacer(Modifier.height(16.dp))
        Text(s.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(6.dp))
        if (s.value.isNotBlank()) Pill(s.value, s.color)
        if (s.detail != null) {
            Spacer(Modifier.height(14.dp))
            // A long explanation is cut short with an ellipsis rather than pushing the hints off the screen.
            Text(s.detail, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyLarge, color = Palette.Muted, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(18.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // The settings screen hands its own hints here (HintsBelow); others say A and B.
            val below = HintsBelow.content
            if (below != null) below() else {
                ButtonHint("A", s.action, s.color)
                ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
            }
            ButtonHint("Start", Tx.s(R.string.common_close), Palette.Sky)
        }
    }
}

@Composable
private fun Greeting() {
    val now by rememberMinute()
    val libs = Libraries.all
    val showHidden = Privacy.view
    // Only games that may be shown are counted, and hidden ones are never "last played" here.
    val (total, last) = remember(libs, Store.meta, showHidden) { Collections.visibleGames().size to Collections.continuePlaying().firstOrNull() }
    // The game running now is on the banner above already, so it isn't offered twice.
    val running = nowPlaying()?.game?.key
    // Edge to edge over the wallpaper: a still shade (drawn once) deepest behind the words, so they read on any picture.
    Box(
        Modifier.fillMaxSize().background(
            androidx.compose.ui.graphics.Brush.verticalGradient(
                0f to Color.Black.copy(alpha = 0.08f), 0.45f to Color.Black.copy(alpha = 0.34f), 1f to Color.Black.copy(alpha = 0.12f),
            ),
        ).clearOfNowPlaying().padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        IdleClock(now.time, last?.takeIf { it.key != running }, total, Modifier.fillMaxSize().padding(bottom = 24.dp))
    }
}

/**
 * The idle clock, shared by the bottom screen with nothing highlighted and the Greeting widget, so the two never
 * drift apart: a big light clock and the date straight on the picture (no card), and one useful line under them, the
 * game played last (tapped, [onLast]) or how many games are ready. Sized to the room it has: the clock shrinks first,
 * then the useful line and then the date go when it is low.
 */
@Composable
internal fun IdleClock(now: Long, last: Game?, total: Int, modifier: Modifier = Modifier, onLast: (() -> Unit)? = null) {
    val d = androidx.compose.ui.platform.LocalDensity.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val clockDp = minOf(maxHeight * 0.42f, maxWidth * 0.26f, 80.dp).coerceAtLeast(22.dp)
        val clock = with(d) { clockDp.toSp() / d.fontScale }
        val showDate = maxHeight >= clockDp + 34.dp
        val showLine = maxHeight >= clockDp + 86.dp
        // White words whatever the theme: a soft scrim of the picture's shade behind them, as deep as it needs (ArtSpot).
        val spot = rememberArtSpot(white = true)
        Column(Modifier.artScrim(spot, ArtScrim.Soft), horizontalAlignment = Alignment.CenterHorizontally) { ProvideArtNeed(spot) {
            Text(
                Clock.always(java.util.Date(now)), color = Color.White, maxLines = 1,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = clock, lineHeight = clock * 1.06f, fontWeight = androidx.compose.ui.text.font.FontWeight.Light).artText(),
            )
            if (showDate) {
                val (date, date2) = remember(now / 60_000) { io.github.zahakj.tandem.Dates.lines(now, io.github.zahakj.tandem.DateKind.Today) }
                Text(date, style = MaterialTheme.typography.titleSmall.artText(), color = Color.White.copy(alpha = 0.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (date2 != null && showLine) Text(date2, style = MaterialTheme.typography.labelMedium.artText(), color = Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (showLine) {
                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.widthIn(max = 420.dp).then(if (last != null && onLast != null) Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onLast) else Modifier),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (last != null) Box(Modifier.size(30.dp).clip(RoundedCornerShape(7.dp))) { GameArt(last) }
                    Text(
                        when {
                            last != null -> listOf(Tx.s(R.string.screens_fact_last_played), last.title).joinParts()
                            total == 0 -> Tx.s(R.string.screens_no_games)
                            else -> Tx.p(R.plurals.screens_games_ready, total)
                        },
                        style = MaterialTheme.typography.titleMedium.artText(), color = Color.White.copy(alpha = 0.94f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } }
    }
}

/** What X does on the home layout in use when it isn't search: Carousel turns the box, Stage and Library find (on the top screen's hints too). */
private fun homeX(): Int? {
    val look = Store.settings.look
    if (Nav.route != Route.Home || FolderPopup.route != null || look.xButton == "swap") return null
    return when (look.homeLayout) {
        "carousel" -> R.string.home_carousel_back
        "stage", "list" -> R.string.home_stage_hint_find
        else -> null
    }
}

/**
 * Button hints a screen on the top display hands to the details screen: the hints are only ever on the bottom (the
 * details) screen, whichever display that is. A screen calls [Show] with its row; the details screen draws it in its
 * corner, in place of its own.
 */
object HintsBelow {
    private class Entry(val layer: KeptLayer?, val ownsA: Boolean, val hints: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit)
    // The newest screen's row wins; one going away leaves the others' (a settings page over its category).
    private val shown = androidx.compose.runtime.mutableStateListOf<Pair<Any, Entry>>()

    /**
     * The newest of [entries] whose screen is in front. A kept screen stays composed while hidden (Settings, warmed
     * ahead or left for Home): its row must not speak for the screen in front.
     */
    internal fun <T> newestAwake(entries: List<T>, dormant: (T) -> Boolean): T? = entries.lastOrNull { !dormant(it) }

    private val current: Entry? get() = newestAwake(shown.map { it.second }) { it.layer?.dormant == true }

    /** The row to draw: Spotlight's details (after A) and a setting's details (SettingDetails) draw it. */
    val content: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? get() = current?.hints

    /** The row says what A does itself, so whoever draws it adds no A of its own. */
    val ownsA: Boolean get() = current?.ownsA == true

    /** [ownsA]: [hints] has its own A hint. */
    @Composable
    fun Show(ownsA: Boolean = false, hints: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
        val token = androidx.compose.runtime.remember { Any() }
        val layer = LocalLayer.current as? KeptLayer
        androidx.compose.runtime.SideEffect {
            val e = Entry(layer, ownsA, hints)
            val i = shown.indexOfFirst { it.first === token }
            if (i >= 0) shown[i] = token to e else shown.add(token to e)
        }
        androidx.compose.runtime.DisposableEffect(token) { onDispose { shown.removeAll { it.first === token } } }
    }
}
