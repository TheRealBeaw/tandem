package io.github.zahakj.tandem.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import io.github.zahakj.tandem.Dates
import io.github.zahakj.tandem.DateKind
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.MainActivity
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.Updates
import io.github.zahakj.tandem.data.BarFacts
import io.github.zahakj.tandem.data.ExtrasStore
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.PlaySession
import io.github.zahakj.tandem.data.PlazaStore
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.data.TrophyList
import io.github.zahakj.tandem.data.TrophyTier
import io.github.zahakj.tandem.data.WidgetStore
import io.github.zahakj.tandem.pass.PassBook
import io.github.zahakj.tandem.pass.TandemPass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle

/*
 * The system bar: Tandem's own things (the Plaza, Stats, Trophies, Journal, Gallery, Up next, Settings) as small
 * drawn glyphs in the top bar, beside the clock, on the home screen of every layout, instead of app tiles among the
 * games. Up from the page reaches them, Down goes back. A glyph shows only whether something is new; highlighted it
 * opens out to its name and live line, and the other screen becomes a preview of it (SystemBarPreview). One already
 * pinned to the dock is not shown twice. Tandem's tools (Files, Notes, Controller test, Themes, the Handbook) are in
 * Start › Tools instead.
 */
object SystemBar {
    /** The buttons, in order: built-in app ids (BuiltInApps.kt). */
    val ids = listOf(PlazaUi.ID, "stats", "achievements", "journal", "gallery", "upnext", "settings")

    /** Tandem's tools: Start › Tools (StartPanel.kt), never the bar. */
    val tools = listOf("files", "notes", "pad", "themes", HandbookUi.ID)

    /** Each button's drawn glyph: one stroke, one 24-unit grid (Glyphs.kt). */
    fun glyph(id: String): Glyph = when (id) {
        PlazaUi.ID -> Glyph.Fountain
        "stats" -> Glyph.Chart
        "achievements" -> Glyph.Trophy
        "journal" -> Glyph.Journal
        "gallery" -> Glyph.Image
        "upnext" -> Glyph.UpNext
        else -> Glyph.Gear
    }

    /**
     * Each button's colour: its tile's own hue, tuned with the others into one family (alike in depth, apart in
     * hue, so the warm three, Trophies, Journal and Gallery, still tell apart and Plaza leans rose, not coral).
     */
    fun tone(id: String): Color = when (id) {
        PlazaUi.ID -> Color(0xFFD65A86)
        "stats" -> Color(0xFF1FA393)
        "achievements" -> Color(0xFFD69E1C)
        "journal" -> Color(0xFFDB7A2C)
        "gallery" -> Color(0xFFE0574A)
        "upnext" -> Color(0xFF3E7FE0)
        else -> Color(0xFF6E7FA3)
    }

    /** The glyph on its button: a very light shade of the button's own hue, softer than plain white. */
    fun ink(id: String): Color = androidx.compose.ui.graphics.lerp(tone(id), Color.White, 0.9f)

    /** On in Settings: every home layout has it, and Tandem's tiles leave the grid. */
    fun shownIn(@Suppress("UNUSED_PARAMETER") layout: String = Store.settings.look.homeLayout): Boolean = Store.settings.look.systemBar

    /** A built-in tile the bar (or Start › Tools) has taken off the icon grid. */
    fun takesTile(id: String, layout: String = Store.settings.look.homeLayout): Boolean = shownIn(layout) && (id in ids || id in tools)

    /** The buttons shown: one already on the dock (Settings, often) isn't shown twice. */
    fun shownIds(): List<String> {
        val home = HomeStore.settings
        // Only where this layout shows the dock: in Prism a pinned button would be gone from both.
        val docked = if (Dock.shownNow()) home.dock.orEmpty().toSet() else emptySet()
        return ids.filter { "tandem:$it" !in docked }
    }

    fun item(id: String): BuiltInApp? = BuiltInApps.byId(id)

    /** A button's focus key on the home route. */
    fun key(id: String) = "bar:$id"

    /** The button [id] opens its screen, and what it called new is seen. */
    fun open(ctx: Context, id: String) {
        seen(id)
        item(id)?.open(ctx)
    }

    fun seen(id: String) {
        val now = System.currentTimeMillis()
        ExtrasStore.update { it.copy(barSeen = it.barSeen + (id to now)) }
    }
}

/** A cover or a screenshot a button shows instead of its glyph. */
sealed interface BarPicture {
    data class Cover(val game: Game) : BarPicture
    data class Shot(val file: File) : BarPicture
}

/** What a button says about itself now: a short line, a count of new things, a dot, a picture. Only what is true. */
class BarLive(
    val line: String? = null,
    val badge: Int = 0,
    val dot: Boolean = false,
    val picture: BarPicture? = null,
    /** Trophies: the metal of the one earned last, for the cup. */
    val tier: TrophyTier? = null,
)

/** The Gallery's newest pictures, looked up in the background now and then (the bar must never wait on storage). */
object BarGallery {
    var shots by mutableStateOf<List<Shot>>(emptyList())
        private set
    private var at = 0L
    private var running = false

    /** Looks again unless it did within [maxAgeMs]. */
    fun refresh(maxAgeMs: Long = 30_000) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (running || (at > 0 && now - at < maxAgeMs)) return
        running = true
        var found: List<Shot> = emptyList()
        inBackground({ found = runCatching { Gallery.scan().take(12) }.getOrDefault(emptyList()) }) {
            shots = found
            at = android.os.SystemClock.elapsedRealtime()
            running = false
        }
    }
}

/** Sessions that may be shown: hidden games' only while they are revealed. */
private fun shownSessions(): List<PlaySession> = HomeStore.sessions.filter { Privacy.canShowKey(it.k) }

/** Every button's live state, worked out once per change of what it reads. */
@Composable
fun rememberBarLive(): Map<String, BarLive> {
    val ctx = LocalContext.current
    val resumes = (ctx as? MainActivity)?.resumeCount?.intValue ?: 0
    LaunchedEffect(resumes, Gallery.version) { BarGallery.refresh(if (Gallery.version > 0) 0 else 30_000) }
    val minute by rememberMinute()
    val day = remember(minute) { LocalDate.now() }
    val sessions = HomeStore.sessions
    val trophies = ExtrasStore.trophies
    val seen = ExtrasStore.settings.barSeen
    val plaza = PlazaStore.data
    val upNext = WidgetStore.config.upNext
    val libs = Libraries.all
    val meta = Store.meta
    val shots = BarGallery.shots
    val update = Updates.found?.takeIf { Updates.enabled }
    val private = Privacy.enabled
    val view = Privacy.view
    val lang = Lang.revision.intValue
    return remember(day, sessions, trophies, seen, plaza, upNext, libs, meta, shots, update, private, view, lang) {
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val shown = shownSessions()
        buildMap {
            // The Plaza: people new there, else everyone met (nothing at all in private mode, or with Bump never used).
            put(PlazaUi.ID, run {
                if (private || !plaza.made) return@run BarLive()
                val fresh = PassBook.newCount(plaza)
                val met = plaza.visitors.count { !it.hidden }
                when {
                    fresh > 0 -> BarLive(Tx.p(R.plurals.bar_new, fresh), badge = fresh)
                    met > 0 -> BarLive(Tx.p(R.plurals.plaza_met_count, met))
                    else -> BarLive()
                }
            })
            // Stats: today's play, else the streak that's running.
            put("stats", run {
                val today = BarFacts.daySeconds(shown, day, zone)
                val streak = BarFacts.streak(shown, day, zone)
                when {
                    today >= 60 -> BarLive(Tx.s(R.string.bar_stats_today, formatPlayTime(today)))
                    streak >= 2 -> BarLive(Tx.p(R.plurals.bar_stats_streak, streak))
                    else -> BarLive()
                }
            })
            // Trophies: new since you last looked, else how many of all; the cup in the latest one's metal.
            put("achievements", run {
                val known = TrophyList.withMaster.associateBy { it.id }
                val unlocked = trophies.unlocked.filterKeys { it in known }
                val fresh = BarFacts.newSince(unlocked, seen["achievements"], now)
                val tier = BarFacts.latest(unlocked)?.let { known[it]?.tier }
                when {
                    fresh.isNotEmpty() -> BarLive(Tx.p(R.plurals.bar_new, fresh.size), badge = fresh.size, tier = tier)
                    unlocked.isNotEmpty() -> BarLive(Tx.s(R.string.bar_trophies_count, unlocked.size, known.size), tier = tier)
                    else -> BarLive()
                }
            })
            // Journal: today's sessions, else when you last played.
            put("journal", run {
                val today = BarFacts.daySessions(shown, day, zone).size
                val last = shown.maxOfOrNull { it.end }
                when {
                    today > 0 -> BarLive(Tx.p(R.plurals.bar_journal_today, today))
                    last != null -> BarLive(playedAgo(last))
                    else -> BarLive()
                }
            })
            // Gallery: the newest picture itself, and how many came since you last looked.
            put("gallery", run {
                val latest = shots.firstOrNull() ?: return@run BarLive()
                val since = seen["gallery"] ?: (now - BarFacts.FIRST_LOOK_MS)
                val fresh = shots.count { it.time > since }
                BarLive(if (fresh > 0) Tx.p(R.plurals.bar_new, fresh) else playedAgo(latest.time), badge = fresh, picture = BarPicture.Shot(latest.file))
            })
            // Up next: the next game's cover and name (a note's words when it is a note).
            put("upnext", run {
                val list = UpNext.shown()
                val next = list.firstOrNull { (e, g) -> !UpNext.played(e, g) } ?: list.firstOrNull() ?: return@run BarLive()
                val (e, g) = next
                BarLive(g?.title ?: e.note?.trim()?.ifEmpty { null }, picture = g?.let { BarPicture.Cover(it) })
            })
            // Settings: a new Tandem waiting.
            put("settings", if (update != null) BarLive(Tx.s(R.string.bar_settings_update), dot = true) else BarLive())
        }
    }
}

// --- The buttons ---------------------------------------------------------------------------------------------------

/** The bar's measures, on one 4 dp scale: a glyph, the square it sits in, and the step between two. */
private val BarDiscSize = 31.dp
private val BarItemSize = 38.dp
private val BarStep = 4.dp

/** The one marker colour: new things waiting. */
private val BarNew = Color(0xFFFF5A6E)

/**
 * What is new on a button, always in the same spot (the glyph's top corner): a dot, or a count when there is one.
 * Ringed in the night colour so it never runs into the glyph's strokes.
 */
@Composable
private fun BarMark(live: BarLive, modifier: Modifier = Modifier) {
    if (live.badge <= 0 && !live.dot) return
    if (live.badge <= 0) {
        Box(modifier.size(9.dp).border(2.dp, Palette.NightDeep, CircleShape).padding(2.dp).background(BarNew, CircleShape))
        return
    }
    Box(
        modifier.height(16.dp).widthIn(min = 16.dp).border(2.dp, Palette.NightDeep, RoundedCornerShape(50))
            .padding(2.dp).background(BarNew, RoundedCornerShape(50)).padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (live.badge > 9) Sides.ltr("9+") else "${live.badge}", color = Color.White, maxLines = 1,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold, fontSize = androidx.compose.ui.unit.TextUnit(8.5f, androidx.compose.ui.unit.TextUnitType.Sp),
                lineHeight = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp),
            ),
        )
    }
}

/**
 * One button: a small round button in the tool's own colour with its glyph in a light tint of that colour, all
 * the same size on one line. Highlighted it takes Tandem's usual ring and glow in the same colour and grows a
 * little around its centre (no lift: the screen's top edge is that close), so its neighbours never move; its name
 * and live line show in the top bar's path beside the title ([barCrumb]), and the other screen shows the rest. Y on
 * it is the app's menu (pin it to the dock or the grid, where the layout has one), as on the dock; with neither, Y
 * does nothing (hasAppMenu).
 */
@Composable
private fun BarItem(
    id: String, live: BarLive, requester: FocusRequester, modifier: Modifier = Modifier,
    onFocused: (String) -> Unit = {},
) {
    val ctx = LocalContext.current
    if (SystemBar.item(id) == null) return
    val tone = SystemBar.tone(id)
    FocusCard(
        modifier.size(BarItemSize).focusRequester(requester)
            .onFocusChanged { if (!it.isFocused && Panels.focusedApp == "tandem:$id") Panels.focusedApp = null },
        glow = tone, shape = CircleShape, entry = true, lifts = false, bare = true,
        onFocus = {
            Panels.focusedApp = "tandem:$id"
            Selection.current = Selected.Bar(id)
            onFocused(id)
        },
        // B back from the app lands on this button again (HeaderItem).
        onClick = { TopBarFocus.returnTo = id; SystemBar.open(ctx, id) },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            BarButton(id, BarDiscSize)
            BarMark(live, Modifier.align(Alignment.TopEnd).offset(x = (-1).dp, y = 1.dp))
        }
    }
}

/** The round button itself, at any size: the tool's colour, lit a touch from above, the glyph in a light tint. */
@Composable
internal fun BarButton(id: String, size: androidx.compose.ui.unit.Dp) {
    // Bar buttons: muted puts every button in one quiet tone with a light glyph; colourful (the default) gives each its own.
    val muted = Store.settings.look.barButtons == "muted"
    val tone = if (muted) androidx.compose.ui.graphics.lerp(Palette.Card, Palette.Text, 0.16f) else SystemBar.tone(id)
    Box(
        Modifier.size(size)
            .shadow(size * 0.12f, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(tone, Color.White, 0.12f), tone)), CircleShape)
            .border(1.dp, Color.Black.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // The chart's bars stand on a baseline low in its square: lifted so its middle lines up with the others'.
        val nudge = if (id == "stats") -(size * 0.03f) else 0.dp
        GlyphIcon(SystemBar.glyph(id), if (muted) Palette.Text.copy(alpha = 0.9f) else SystemBar.ink(id), Modifier.offset(y = nudge).size(size * 0.58f))
    }
}

/** The highlighted bar button's name and live line, for the top bar's path ("Tandem › Stats · 15m today"). */
@Composable
fun barCrumb(): String? {
    val id = (Selection.current as? Selected.Bar)?.id ?: return null
    if (!TopBarFocus.held) return null
    val app = SystemBar.item(id) ?: return null
    val line = rememberBarLive()[id]?.line
    return if (line != null) "${app.title}  ·  $line" else app.title
}

/**
 * The bar in the top bar, on the home screen of every layout: centred on the screen, whatever the title and the
 * status icons beside it take. Up from the top of the page reaches it, Down goes back to the page
 * (TopBarFocus), Left and Right step along it.
 */
/**
 * True inside the top bar while it is hidden (the icon grid has none): it stays composed there but isn't placed, and
 * a second, invisible system bar in it took the highlight back after B from a bar app. Its button held the focus
 * unseen (no ring, Left and Right dead, the bar's name still showing), and the grid's own bar never got it.
 */
val LocalBarAway = androidx.compose.runtime.compositionLocalOf { false }

@Composable
fun HeaderSystemBar(modifier: Modifier = Modifier) {
    // The hidden top bar's copy: nothing at all, not even the returnTo check below (the shown bar does that).
    if (LocalBarAway.current) return
    val home = Nav.route == Route.Home
    val ids = if (home && SystemBar.shownIn()) SystemBar.shownIds() else emptyList()
    // Back on the home with that button gone (the bar switched off meanwhile): the page takes the focus as usual.
    if (home && TopBarFocus.returnTo.let { it != null && it !in ids }) androidx.compose.runtime.SideEffect { TopBarFocus.returnTo = null }
    if (ids.isEmpty()) return
    val live = rememberBarLive()
    androidx.compose.runtime.CompositionLocalProvider(LocalTopBar provides true) {
        Row(modifier.awayWhileTrying(), horizontalArrangement = Arrangement.spacedBy(BarStep), verticalAlignment = Alignment.CenterVertically) {
            for (id in ids) androidx.compose.runtime.key(id) { HeaderItem(id, live[id] ?: BarLive()) }
        }
    }
}

/** How wide the bar is now (nothing when it isn't shown), so the top bar can keep its path clear of it. */
@Composable
fun headerSystemBarWidth(): androidx.compose.ui.unit.Dp {
    if (Nav.route != Route.Home || !SystemBar.shownIn()) return 0.dp
    val n = SystemBar.shownIds().size
    return if (n == 0) 0.dp else BarItemSize * n + BarStep * (n - 1)
}

/** How many times (50 ms apart) a bar button asks for the highlight back after B from its app: about a second. */
private const val RETURN_TRIES = 20

/** A top-bar button: registered with [TopBarFocus] like Stats and Quick, Down handing the focus back to the page. */
@Composable
private fun HeaderItem(id: String, live: BarLive) {
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val view = androidx.compose.ui.platform.LocalView.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val mine = remember { booleanArrayOf(false) }
    val requester = remember { FocusRequester() }
    androidx.compose.runtime.DisposableEffect(Unit) {
        TopBarFocus.chip(requester, true)
        onDispose { TopBarFocus.chip(requester, false); mine[0] = false; TopBarFocus.hold(mine, false) }
    }
    // Back here, not to the page (which waits, see takesFocus): B back from the app this button opened (composed
    // again when the home shows), or a popup that opened over it (its Y menu, Start) closing.
    LaunchedEffect(Unit) {
        androidx.compose.runtime.snapshotFlow { TopBarFocus.returnTo == id && layerActive(null) }.collectLatest { back ->
            if (!back) return@collectLatest
            // For as long as the home takes to slide back in (a second at most): six tries in 250 ms often ended before the
            // button could take it, and the page, told to wait for it, was left without a highlight too.
            repeat(RETURN_TRIES) { i ->
                if (i == 0) androidx.compose.runtime.withFrameNanos { } else kotlinx.coroutines.delay(50)
                if (mine[0]) { TopBarFocus.returnTo = null; return@collectLatest }
                if (layerActive(null)) TopBarFocus.ask { runCatching { requester.requestFocus() } }
            }
            // It never took it: the page gets its remembered item instead, so something is always highlighted.
            if (TopBarFocus.returnTo == id) { TopBarFocus.returnTo = null; Nav.focusTick++ }
        }
    }
    BarItem(
        id, live, requester,
        modifier = Modifier
            .onFocusChanged {
                if (it.hasFocus == mine[0]) return@onFocusChanged
                mine[0] = it.hasFocus
                TopBarFocus.hold(mine, it.hasFocus)
                // Lost to a popup opening over the page: it comes back here when that closes.
                if (!it.hasFocus) TopBarFocus.returnTo = TopBarGate.returnAfterLosing(id, covered = !layerActive(null), was = TopBarFocus.returnTo)
            }
            .onPreviewKeyEvent { e ->
                if (e.key != Key.DirectionDown) return@onPreviewKeyEvent false
                if (e.type == KeyEventType.KeyUp) scope.launch { TopBarFocus.down(focus, view.rootView) }
                true
            },
        onFocused = { FocusMemory.hold(Nav.route.key, "topbar", true) },
    )
}

// The other screen's panel for the highlighted button (SystemBarPreview) is in ToolPanels.kt.
