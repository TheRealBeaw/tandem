package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.launch
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.RunningGame
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.Screensaver
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection

/** Which of this area's popups are open. Only one at a time. */
object Panels {
    var switcher by mutableStateOf(false)
    var quick by mutableStateOf(false)
    var apps by mutableStateOf(false)
    var appMenu by mutableStateOf<String?>(null)
    var homeExplainer by mutableStateOf(false)
    /** The side panel (R2 on home): Pip, quick settings and notifications (SidePanel.kt). */
    var side by mutableStateOf(false)

    /** The dock or drawer app that is highlighted, for Y. */
    var focusedApp by mutableStateOf<String?>(null)
    /** The highlighted card in the game switcher, for X. */
    var focusedRunning by mutableStateOf<String?>(null)

    val anyOpen: Boolean get() = switcher || quick || side || apps || appMenu != null || homeExplainer || Screensaver.active || WidgetUi.popupOpen

    private fun blocked() = TextEntry.request != null

    /** Closes the library's own popups too, without handing focus back to the screen underneath. */
    private fun clearAll() {
        Nav.menuFor = null; Nav.groupMenu = false; Nav.search = false
        switcher = false; quick = false; side = false; apps = false; appMenu = null; homeExplainer = false
        RadioPanel.close()
    }

    fun openSwitcher() {
        if (blocked()) return
        if (switcher) { close(); return }
        clearAll()
        // A fresh focus key each time, so it opens on the first game rather than one closed earlier.
        switcherGen++
        switcher = true
    }

    fun toggleQuick() {
        if (blocked()) return
        if (quick) { close(); return }
        // Always opens on the first control (brightness), not on whatever was used last time.
        FocusMemory.forget("quick")
        clearAll(); quick = true
    }

    fun toggleSide() {
        if (blocked()) return
        if (side) { close(); return }
        FocusMemory.forget("side")
        clearAll(); side = true
        Sounds.menuOpen()
    }

    fun openApps() { if (!blocked()) { FocusMemory.forget("apps"); clearAll(); apps = true } }
    /** The app menu (AppActionMenu.kt); over the All apps drawer it opens on top, and closing it goes back there. */
    fun openAppMenu(pkg: String) {
        if (blocked()) return
        FocusMemory.forget("appmenu:$pkg:main")
        val drawer = apps
        clearAll()
        apps = drawer
        appMenu = pkg
    }

    /** Closes the app menu only, giving focus back to what is under it (the drawer, the dock, the Apps screen). */
    fun closeAppMenu() {
        appMenu = null
        Nav.focusTick++
    }
    fun openHomeExplainer() { if (!blocked()) { FocusMemory.forget("homeexplainer"); clearAll(); homeExplainer = true } }

    /** Closes whatever is open and gives focus back to the screen. */
    fun close() {
        switcher = false; quick = false; side = false; apps = false; appMenu = null; homeExplainer = false
        RadioPanel.close()
        Nav.focusTick++
    }
}

/** The most recent running game that may be shown (private games stay out of sight), for Now Playing. */
fun nowPlaying(): RunningGame? = RunningGames.list.firstOrNull { r -> r.game != null && Privacy.canShow(r.game) }

/** What [game] is running in, or null when it isn't running. */
fun runningOf(game: io.github.zahakj.tandem.Game?): RunningGame? = game?.let { g -> RunningGames.list.firstOrNull { it.game?.key == g.key } }

/**
 * The game a home's Continue place shows: the one running now, else the last one played. Reads [RunningGames.list],
 * so the place changes as soon as a game is found running or is closed.
 */
fun continueGame(): io.github.zahakj.tandem.Game? = nowPlaying()?.game ?: io.github.zahakj.tandem.Collections.continuePlaying().firstOrNull()

/** How a running game is named on screen: hidden games show only their emulator while private. */
private fun RunningGame.shownTitle(): String = game?.takeIf { Privacy.canShow(it) }?.title ?: appName

/** A card's second line: the system and what it runs in (its badge already counts the time). */
private fun RunningGame.where(): String {
    val g = game?.takeIf { Privacy.canShow(it) }
    return if (g == null) Tx.s(if (game == null) R.string.home_running_outside else R.string.home_running_running)
    else Tx.s(R.string.home_running_app, g.platform.shortName, appName)
}

private fun RunningGame.detail(): String {
    val g = game?.takeIf { Privacy.canShow(it) }
    val played = RunningGames.sessionSeconds(this)
    return when {
        g == null -> Tx.s(if (game == null) R.string.home_running_outside else R.string.home_running_running)
        played != null && played > 0 -> Tx.s(R.string.home_running_played, g.platform.shortName, formatPlayTime(played))
        else -> Tx.s(R.string.home_running_app, g.platform.shortName, appName)
    }
}

/**
 * A "press again to confirm" that expires after [WINDOW_MS]; closing an emulator loses unsaved progress. The
 * prompt (the toast passed to [press], and any "Again" label reading [armed]) lasts exactly as long as the window,
 * so a prompt on screen always means the next press confirms, and a press after it has gone starts over.
 */
class PressTwice {
    var armed by mutableStateOf<String?>(null)
        private set
    private var at = 0L
    private val expire = Runnable { armed = null }

    /** Forgets a first press, as if its time had run out. */
    fun cancel() { main.removeCallbacks(expire); armed = null }

    /** True when this is the confirming press; otherwise arms [id] and shows [prompt] for as long as it stays armed. */
    fun press(id: String, prompt: String? = null): Boolean {
        val now = System.currentTimeMillis()
        main.removeCallbacks(expire)
        if (armed == id && now - at < WINDOW_MS) { armed = null; return true }
        armed = id; at = now
        main.postDelayed(expire, WINDOW_MS)
        prompt?.let { Toasts.show(it, WINDOW_MS) }
        return false
    }

    companion object {
        const val WINDOW_MS = 4000L
        private val main = android.os.Handler(android.os.Looper.getMainLooper())
    }
}

private val switcherConfirm = PressTwice()
private var switcherGen by mutableIntStateOf(0)


/**
 * Closes [r]. The press is answered at once, on its own frame (a confirm and a strong click: [closeCue]), not when
 * the emulator has gone: Shizuku's force-stop takes half a second or more, and a sound played just as the game's audio
 * stream goes was often swallowed. [cued]: the press already made them (a hold that filled, HoldState).
 */
fun closeRunning(ctx: Context, r: RunningGame, cued: Boolean = false, onDone: () -> Unit = {}) {
    if (cued) Sounds.prime(3000) else closeCue()
    var ok = false
    inBackground({ ok = RunningGames.close(ctx, r.pkg) }) {
        // Done: said already by the press, so the toast doesn't pop again. Failed: that has its own sound.
        if (ok) Toasts.show(Tx.s(R.string.home_running_closed, r.shownTitle()), quiet = true)
        else { Sounds.error(); Toasts.show(Tx.s(R.string.home_running_close_failed)) }
        onDone()
    }
}

/** The confirming press that closes running games: its sound and feel, now. */
fun closeCue() {
    Sounds.closeGame()
    Feel.confirm()
}

/**
 * Close for a running game in its menus (the game menu, the icon grid's tile menu), under Resume: held to confirm,
 * since closing loses what isn't saved, as Y twice does on the Resume page. [done] puts the menu away first.
 */
fun closeGameAction(ctx: Context, r: RunningGame, done: () -> Unit): MenuAction =
    MenuAction("closegame", Tx.s(R.string.menus_game_close), Glyph.Close, Palette.Peach, hold = true, help = Tx.s(R.string.menus_game_close_help)) {
        done()
        closeRunning(ctx, r, cued = true) { Nav.focusTick++ }
    }

/** X in the switcher: close the highlighted game (press twice). */
fun switcherCloseFocused(ctx: Context) {
    val list = RunningGames.list
    val r = list.firstOrNull { it.pkg == Panels.focusedRunning } ?: return
    // The card itself asks (SwitcherCard), so no toast says it again.
    if (!switcherConfirm.press("one:${r.pkg}")) { Sounds.move(); return }
    // Land on the neighbour once this card is gone.
    val i = list.indexOf(r)
    val next = (list.getOrNull(i + 1) ?: list.getOrNull(i - 1))?.pkg
    closeRunning(ctx, r) {
        if (RunningGames.list.isEmpty()) {
            Panels.close()
        } else {
            next?.let { FocusMemory.remember("switcher:${switcherGen + 1}", it) }
            switcherGen++
        }
    }
}

/** Y in the switcher: close everything (press twice). */
fun switcherCloseAll(ctx: Context) {
    if (RunningGames.list.isEmpty()) return
    // Close all asks in its own button (CloseAllButton).
    if (!switcherConfirm.press("all")) { Sounds.move(); return }
    closeCue()
    var n = 0
    inBackground({ n = RunningGames.closeAll(ctx) }) {
        if (n > 0) Toasts.show(Tx.p(R.plurals.home_running_closed_all, n), quiet = true)
        else { Sounds.error(); Toasts.show(Tx.s(R.string.home_running_close_all_failed)) }
        if (RunningGames.list.isEmpty()) Panels.close()
    }
}

/** Long-press Select, Select + Start, or the top bar: every running game, to resume or close. */
@Composable
fun GameSwitcher() {
    val ctx = LocalContext.current
    LaunchedEffect(Panels.switcher) {
        if (Panels.switcher) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { RunningGames.refresh(ctx, maxAgeMs = 1500) }
    }
    OverlayPanel(Panels.switcher, onClose = { Panels.close() }) {
        val list = RunningGames.list
        val showing = RunningGames.canSee && list.isNotEmpty()
        val armed = switcherConfirm.armed
        // One game sits centred in a smaller panel; more get the room to scroll.
        val width = when { !showing -> 520.dp; list.size == 1 -> 600.dp; else -> 820.dp }
        PanelSurface(Modifier.width(width)) {
            Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                if (showing) { LiveDot(size = 10.dp); Spacer(Modifier.width(12.dp)) }
                Text(Tx.s(R.string.home_running_title), style = MaterialTheme.typography.headlineSmall, maxLines = 1)
                Spacer(Modifier.width(10.dp))
                if (showing) Pill(Tx.p(R.plurals.home_running_open, list.size), Palette.Mint)
                Spacer(Modifier.weight(1f))
                // Close all is an action of the panel, in its header, not a tile in the row of games. Up reaches it.
                if (showing) CloseAllButton(
                    armed == "all",
                    Modifier.takesFocus("switcher:$switcherGen", "closeall", false),
                ) { switcherCloseAll(ctx) }
            }
            Spacer(Modifier.height(6.dp))
            when {
                !RunningGames.canSee -> PipNote(
                    Tx.s(R.string.home_running_no_access),
                    Tx.s(R.string.home_running_no_access_detail),
                )
                list.isEmpty() -> PipNote(Tx.s(R.string.home_running_nothing), Tx.s(R.string.home_running_nothing_detail), mood = 2)
                else -> {
                    val gen = switcherGen
                    val routeKey = "switcher:$gen"
                    // Opens on a game, never on Close all: it is only in the list so a remembered focus is found.
                    val target = rememberFocusTarget(routeKey, list.map { it.pkg } + "closeall").takeIf { it != "closeall" } ?: list.first().pkg
                    val row = androidx.compose.foundation.lazy.rememberLazyListState()
                    LazyRow(
                        Modifier.fillMaxWidth().fadingEdges(row, horizontal = true).focusRow(),
                        state = row,
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        contentPadding = PaddingValues(horizontal = FocusRoomSide, vertical = FocusRoom),
                    ) {
                        items(list, key = { it.pkg }) { r ->
                            SwitcherCard(r, armed == "one:${r.pkg}", armed == "all", Modifier.takesFocus(routeKey, r.pkg, r.pkg == target))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    // On Close all, A closes them all and X has nothing to close.
                    if (showing && Panels.focusedRunning == null) ButtonHint("A", Tx.s(R.string.home_running_close_all), Palette.Peach)
                    else if (showing) {
                        ButtonHint("A", Tx.s(R.string.home_running_hint_resume), Palette.Mint)
                        ButtonHint("X", Tx.s(R.string.home_running_hint_close), Palette.Peach)
                    }
                    ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
                }
                Spacer(Modifier.width(18.dp))
                // While a close is asked, the reminder lights up in the colour of closing.
                if (showing) Text(
                    Tx.s(R.string.home_running_save_first),
                    Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                    color = if (armed != null) Palette.readable(Palette.Peach) else Palette.Muted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The switcher's running-game cards: one shape for every game, art first, wide like a console's suspended software. */
private val SwitcherCardWidth = 240.dp
private val SwitcherCardHeight = 150.dp

/**
 * How much of a press-twice window is left, 1 → 0, while [armed]: drawn as a line or a fill that runs out with the time
 * left to answer, so the question never outstays its window. Still under Reduce motion: the full bar until it expires.
 */
@Composable
private fun rememberTimeLeft(armed: Boolean): androidx.compose.runtime.State<Float> {
    val left = remember { androidx.compose.animation.core.Animatable(0f) }
    val still = Store.settings.reduceMotion
    LaunchedEffect(armed, still) {
        if (!armed) { left.snapTo(0f); return@LaunchedEffect }
        left.snapTo(1f)
        if (!still) left.animateTo(0f, androidx.compose.animation.core.tween(PressTwice.WINDOW_MS.toInt(), easing = androidx.compose.animation.core.LinearEasing))
    }
    return left.asState()
}

/** Close all, in the switcher's header: Y's own pill. Pressed once it turns peach and asks, with the time left in it. */
@Composable
private fun CloseAllButton(armed: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val peach = Palette.Peach
    val left by rememberTimeLeft(armed)
    val still = Store.settings.reduceMotion
    FocusCard(
        modifier.height(36.dp),
        glow = peach,
        shape = RoundedCornerShape(50),
        lifts = false,
        onFocus = { Panels.focusedRunning = null },
        onClick = onClick,
    ) {
        Row(
            Modifier.fillMaxHeight()
                .animateContentSize(if (still) androidx.compose.animation.core.snap() else androidx.compose.animation.core.spring(0.86f, 520f))
                .background(if (armed) androidx.compose.ui.graphics.lerp(peach, Color.Black, 0.32f) else peach.copy(alpha = 0.16f))
                .drawBehind {
                    // The time left: the bright peach burns down like a fuse, towards the start (the reading direction).
                    if (armed && left > 0f) {
                        val w = size.width * left
                        val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - w else 0f
                        drawRect(peach, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Size(w, size.height))
                    }
                }
                .padding(start = 8.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ButtonHint("Y", "", if (armed) Color.White else Palette.Butter, tappable = false)
            Spacer(Modifier.width(8.dp))
            Text(
                Tx.s(if (armed) R.string.home_running_close_all_armed else R.string.home_running_close_all),
                style = MaterialTheme.typography.titleSmall, maxLines = 1,
                color = if (armed) Palette.OnAccent else Palette.readable(peach),
            )
        }
    }
}

@Composable
private fun SwitcherCard(r: RunningGame, armed: Boolean, doomed: Boolean, modifier: Modifier) {
    val ctx = LocalContext.current
    val shown = r.game?.takeIf { Privacy.canShow(it) }
    val color = shown?.let { Palette.forName(it.platform.id) } ?: Palette.forName(r.pkg)
    val lib = shown?.let { Libraries.of(it) }
    val wide = shown?.let { lib?.hero(it) ?: lib?.screenshot(it) }
    val cover = shown?.let { lib?.box(it) }
    val peach = Palette.Peach
    val left by rememberTimeLeft(armed)
    FocusCard(
        modifier.width(SwitcherCardWidth).height(SwitcherCardHeight)
            .onFocusChanged { if (!it.isFocused && Panels.focusedRunning == r.pkg) Panels.focusedRunning = null },
        glow = if (armed) peach else color,
        onFocus = {
            Panels.focusedRunning = r.pkg
            Selection.current = if (shown != null) Selected.GameItem(shown) else Selected.Home
        },
        // By touch: a long press asks to close, as X does (twice).
        onLongPress = { Panels.focusedRunning = r.pkg; switcherCloseFocused(ctx) },
        onClick = { Panels.close(); RunningGames.resume(ctx, r) },
    ) { focused ->
        // The ground: the game's wide art; its cover blurred when it has none; the emulator's colour otherwise.
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(
            androidx.compose.ui.graphics.lerp(color, Color.Black, 0.3f), androidx.compose.ui.graphics.lerp(color, Color.Black, 0.72f),
        ))))
        when {
            wide != null -> AsyncImage(wide, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            cover != null -> AsyncImage(cover, null, Modifier.fillMaxSize().blur(14.dp).graphicsLayer { alpha = 0.7f }, contentScale = ContentScale.Crop)
            shown == null -> AppIcon(r.pkg, Modifier.align(Alignment.Center).padding(bottom = 26.dp).size(62.dp))
        }
        // Text sits on the art's own shadow, not a band.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.3f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.86f))))
        LiveBadge(r, Modifier.align(Alignment.TopStart).padding(8.dp))
        // What it runs in: the emulator's icon, unless the icon is the picture already.
        if (shown != null) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(26.dp).darkChip().padding(3.dp)) { AppIcon(r.pkg, Modifier.fillMaxSize()) }
        Row(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (shown != null) Box(Modifier.size(46.dp).shadow(6.dp, RoundedCornerShape(9.dp)).clip(RoundedCornerShape(9.dp))) { GameArt(shown) }
            Column(Modifier.weight(1f).padding(start = if (shown != null) 10.dp else 2.dp)) {
                Text(r.shownTitle(), style = MaterialTheme.typography.titleSmall.forNames(), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(r.where(), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // The highlighted game stands out: the others rest a little dimmer. With Close all asked, every card blushes peach.
        val dim by androidx.compose.animation.core.animateFloatAsState(if (focused || armed) 0f else 0.3f, label = "switcher-dim")
        Box(Modifier.fillMaxSize().drawBehind {
            if (dim > 0f) drawRect(Color.Black.copy(alpha = dim))
            if (doomed) drawRect(peach.copy(alpha = 0.26f))
        })
        // Asked to close (X once): the card turns to the question, in the peach of closing, its time running out below.
        AnimatedVisibility(armed, Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(listOf(
                        androidx.compose.ui.graphics.lerp(peach, Color.Black, 0.5f).copy(alpha = 0.93f),
                        androidx.compose.ui.graphics.lerp(peach, Color.Black, 0.75f).copy(alpha = 0.98f),
                    )))
                    .drawBehind {
                        val f = left
                        if (f > 0f) {
                            val h = 4.dp.toPx()
                            val w = size.width * f
                            val x = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) size.width - w else 0f
                            drawRect(peach, androidx.compose.ui.geometry.Offset(x, size.height - h), androidx.compose.ui.geometry.Size(w, h))
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(peach), contentAlignment = Alignment.Center) {
                        GlyphIcon(Glyph.Close, Palette.OnAccent, Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        Tx.s(R.string.home_running_close_armed).replace('\n', ' '), style = MaterialTheme.typography.titleSmall, color = Color.White,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2,
                    )
                    Text(
                        r.shownTitle(), style = MaterialTheme.typography.labelMedium.forNames(), color = Color.White.copy(alpha = 0.7f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 14.dp),
                    )
                }
            }
        }
    }
}


/** The card at the top of the home screen while a game runs in the background. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingCard(r: RunningGame) = NowPlayingCard(r, FocusMemory.get(Route.Home.key))

/** [target] is the home screen's focus target (see rememberFocusTarget). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingCard(r: RunningGame, target: String?) {
    val ctx = LocalContext.current
    val game = r.game ?: return
    val lib = Libraries.of(game)
    val color = Palette.forName(game.platform.id)
    val route = Route.Home.key
    val others = RunningGames.list.size - 1
    // The card usually appears a moment after Tandem comes back, above where the list is scrolled; show it.
    val reveal = remember { BringIntoViewRequester() }
    LaunchedEffect(r.pkg) { runCatching { reveal.bringIntoView() } }
    // Y on the card closes the game (twice), as on the icon grid's Resume card; a long press does the same by touch.
    var resumeFocused by remember { mutableStateOf(false) }
    InterceptButtons(resumeFocused) { b -> if (b == Button.Y) { resumePageClose(ctx, r); true } else false }
    Column(Modifier.bringIntoViewRequester(reveal).padding(horizontal = 22.dp)) {
        SectionTitle(Tx.s(R.string.home_now_title), Palette.Mint)
        Row(Modifier.fillMaxWidth().height(112.dp).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FocusCard(
                Modifier.weight(1f).fillMaxHeight().onFocusChanged { resumeFocused = it.hasFocus }.takesFocus(route, "now:resume", target == "now:resume"),
                glow = color,
                onFocus = { Selection.current = Selected.GameItem(game) },
                onLongPress = { resumePageClose(ctx, r) },
                onClick = { RunningGames.resume(ctx, r) },
            ) {
                val hero = lib?.hero(game) ?: lib?.screenshot(game)
                // The art fades out on the left, where the text sits, instead of sitting under a dark band.
                if (hero != null) AsyncImage(hero, null, Modifier.fillMaxSize().fadeMaskHorizontal(0f to 0.12f, 0.45f to 0.4f, 1f to 1f), contentScale = ContentScale.Crop)
                Row(Modifier.fillMaxSize().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.fillMaxHeight().aspectRatio(1f).shadow(6.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp))) { GameArt(game) }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(Tx.s(R.string.home_now_paused_in, r.appName).uppercase(Lang.locale), style = MaterialTheme.typography.labelMedium, color = Palette.Mint, maxLines = 1)
                        Text(game.title, style = MaterialTheme.typography.titleLarge.forNames(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(r.detail(), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ButtonHint("A", Tx.s(R.string.home_running_hint_resume), Palette.Mint)
                        CloseHint(r, Tx.s(R.string.home_running_hint_close))
                    }
                    Spacer(Modifier.width(6.dp))
                }
            }
            if (others > 0) {
                FocusCard(
                    Modifier.width(92.dp).fillMaxHeight().takesFocus(route, "now:more", target == "now:more"),
                    glow = Palette.Lavender,
                    onFocus = { Selection.current = Selected.Home },
                    onClick = { Panels.openSwitcher() },
                ) {
                    // The other running games as a small fanned stack, the switcher in miniature, and how many.
                    Column(Modifier.fillMaxSize().padding(vertical = 8.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        MiniStack(RunningGames.list.filter { it.pkg != r.pkg }.take(2))
                        Spacer(Modifier.height(6.dp))
                        Text("+$others " + Tx.s(R.string.home_now_more), style = MaterialTheme.typography.labelLarge, color = Palette.readable(Palette.Lavender), maxLines = 1)
                    }
                }
            }
        }
    }
}

/** The space around the now-playing banner. */
val NowPlayingBannerMargin = 12.dp

/** About how tall the now-playing banner is without its margin: two lines of text and 6 dp of padding each side. */
val NowPlayingBannerHeight = 48.dp

/** How far down the details screen the now-playing banner reaches, in pixels with its margin; 0 while it's hidden. */
object NowPlayingRoom {
    var height by mutableIntStateOf(0)
}

/**
 * Lays details out below the now-playing banner instead of under it: the content gets the height the banner leaves
 * and is centred in that, so nothing is pushed off the bottom edge. Read in the layout phase only, so the banner
 * coming, growing or going re-lays out the screen without recomposing it (like [clearOfScrapeCard]).
 */
fun Modifier.clearOfNowPlaying(): Modifier = layout { m, c ->
    val room = if (c.hasBoundedHeight) NowPlayingRoom.height.coerceIn(0, c.maxHeight) else 0
    val p = m.measure(c.copy(minHeight = (c.minHeight - room).coerceAtLeast(0), maxHeight = if (c.hasBoundedHeight) c.maxHeight - room else c.maxHeight))
    layout(p.width, p.height + room) { p.place(0, room) }
}

/** A slim banner on the bottom screen while a game runs in the background; tap to go back to it. */
@Composable
fun NowPlayingBanner(modifier: Modifier = Modifier) {
    val r = nowPlaying()
    val selected = (Selection.current as? Selected.GameItem)?.game
    // No banner when the running game is the one already shown in detail.
    val show = r != null && selected?.key != r.game?.key
    val last = rememberLatest(r)
    AnimatedVisibility(show, modifier, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
        val shown = last ?: return@AnimatedVisibility
        val game = shown.game ?: return@AnimatedVisibility
        Row(
            // The running game's own colour, deepened, not a dark band.
            Modifier.padding(NowPlayingBannerMargin).clip(RoundedCornerShape(50)).background(androidx.compose.ui.graphics.lerp(Palette.forName(game.platform.id), Palette.NightDeep, 0.78f).copy(alpha = 0.92f))
                .swallowTaps { Host.activity?.let { RunningGames.resume(it, shown) } }
                .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(50))) { GameArt(game) }
            Column(Modifier.padding(start = 9.dp).widthIn(max = 300.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LiveDot(size = 6.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(Tx.s(R.string.home_live_now), style = MaterialTheme.typography.labelSmall, color = Palette.Mint, maxLines = 1)
                }
                Text(game.title, style = MaterialTheme.typography.titleSmall.forNames(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Pill(Tx.s(R.string.home_now_tap), Palette.Mint)
        }
    }
}

/** The room the running-games chip needs written out ("2 open"); below it the chip folds to "▶ 2". */
val TopChipsRoom = 110.dp

/**
 * Tandem's chips in the top bar, fitted to [room]: beside the centred system bar (TopBar) the running-games chip
 * folds to its count when the full words don't fit, and the optional shortcuts give way first.
 */
@Composable
fun TopBarButtons(room: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Infinity) {
    val n = RunningGames.list.size
    androidx.compose.runtime.CompositionLocalProvider(LocalTopBar provides true) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        // The live pulse in front, as on every running game, instead of the ▶ the words carry for screen readers.
        if (n > 0) TopChip(if (room >= TopChipsRoom) Tx.p(R.plurals.home_top_open, n).replace("▶", "").trim() else "$n", Palette.Mint, live = true) { Panels.openSwitcher() }
        // On a system or collection opened as a page, how its games show: grid, list, carousel, shelf or case.
        // Not on This week: its board is its own, the view never applies there.
        if (Nav.route is Route.System || (Nav.route as? Route.Collection)?.id.let { it != null && it != io.github.zahakj.tandem.ThisWeek.ID }) {
            val view = Store.settings.look.openView
            TopChip(Tx.s(R.string.home_top_view, GameViews.firstOrNull { it.first == view }?.second ?: Tx.s(R.string.home_view_grid)), Palette.Sky) {
                Store.updateSettings { it.copy(look = it.look.withView(nextGameView(it.look.openView))) }
            }
        }
        // Stats and Quick only when asked for (Appearance › Top bar): Start and R2 already open them.
        if (Store.settings.look.topShortcuts && room >= TopChipsRoom + 170.dp) {
            if (Nav.route != Route.Stats) TopChip(Tx.s(R.string.home_top_stats), Palette.Butter) { Nav.go(Route.Stats) }
            TopChip(Tx.s(R.string.home_top_quick), Palette.Lavender) { Panels.toggleQuick() }
        }
    } }
}

@Composable
private fun TopChip(label: String, color: Color, live: Boolean = false, onClick: () -> Unit) {
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val view = androidx.compose.ui.platform.LocalView.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val mine = remember { booleanArrayOf(false) }
    val job = remember { arrayOfNulls<kotlinx.coroutines.Job>(1) }
    val chip = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.DisposableEffect(Unit) {
        TopBarFocus.chip(chip, true)
        onDispose { TopBarFocus.chip(chip, false); if (mine[0]) TopBarFocus.holders-- }
    }
    FocusCard(
        // Down always goes back to the page below, whatever the layout (TopBarFocus).
        Modifier.height(30.dp)
            .focusRequester(chip)
            .onFocusChanged { if (it.hasFocus != mine[0]) { mine[0] = it.hasFocus; TopBarFocus.holders += if (it.hasFocus) 1 else -1 } }
            .onPreviewKeyEvent { e ->
                if (e.key != Key.DirectionDown) return@onPreviewKeyEvent false
                // On the release, so the page that takes the focus never gets half a key press (Spotlight's rail
                // moved on the release it was handed); a press whose release never comes here still goes down.
                when (e.type) {
                    KeyEventType.KeyDown -> if (e.nativeKeyEvent.repeatCount == 0) { job[0]?.cancel(); job[0] = scope.launch { kotlinx.coroutines.delay(300); TopBarFocus.down(focus, view.rootView) } }
                    KeyEventType.KeyUp -> { job[0]?.cancel(); job[0] = null; scope.launch { TopBarFocus.down(focus, view.rootView) } }
                }
                true
            },
        glow = color,
        shape = RoundedCornerShape(50),
        // Held like a screen's item, so the page under it doesn't take the focus back when it changes (the games view
        // switched from here), until Down hands it back.
        onFocus = { Selection.current = Selected.Home; FocusMemory.hold(Nav.route.key, "topbar", true) },
        onClick = onClick,
    ) {
        Row(Modifier.fillMaxHeight().background(color.copy(alpha = 0.16f)).padding(start = if (live) 10.dp else 12.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (live) { LiveDot(size = 7.dp, color = color); Spacer(Modifier.width(7.dp)) }
            FitText(label, MaterialTheme.typography.labelLarge, color = color)
        }
    }
}

/** Up to two running games as small overlapping tiles, the front one upright and the one behind it tilted. */
@Composable
private fun MiniStack(games: List<RunningGame>) {
    Box(Modifier.width(62.dp).height(44.dp), contentAlignment = Alignment.Center) {
        games.asReversed().forEachIndexed { i, g ->
            val back = i == 0 && games.size > 1
            val shown = g.game?.takeIf { Privacy.canShow(it) }
            Box(
                Modifier.size(40.dp)
                    .graphicsLayer { rotationZ = if (back) -10f else 4f; translationX = (if (back) -9 else 7).dp.toPx() }
                    .shadow(4.dp, RoundedCornerShape(9.dp)).clip(RoundedCornerShape(9.dp))
                    .background(androidx.compose.ui.graphics.lerp(Palette.forName(g.pkg), Color.Black, 0.6f)),
                contentAlignment = Alignment.Center,
            ) {
                if (shown != null) GameArt(shown) else AppIcon(g.pkg, Modifier.size(28.dp))
            }
        }
    }
}
