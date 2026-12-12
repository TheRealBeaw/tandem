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
        val docked = if (home.showDock) home.dock.orEmpty().toSet() else emptySet()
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
 * it is the app's menu (pin it to the dock or the grid), as on the dock.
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
    val tone = SystemBar.tone(id)
    Box(
        Modifier.size(size)
            .shadow(size * 0.12f, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.lerp(tone, Color.White, 0.12f), tone)), CircleShape)
            .border(1.dp, Color.Black.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // The chart's bars stand on a baseline low in its square: lifted so its middle lines up with the others'.
        val nudge = if (id == "stats") -(size * 0.03f) else 0.dp
        GlyphIcon(SystemBar.glyph(id), SystemBar.ink(id), Modifier.offset(y = nudge).size(size * 0.58f))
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
@Composable
fun HeaderSystemBar(modifier: Modifier = Modifier) {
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
        onDispose { TopBarFocus.chip(requester, false); if (mine[0]) TopBarFocus.holders-- }
    }
    // B back from the app this button opened: the highlight comes back here, not to the page (which waits, see
    // takesFocus). Composed again when the home shows, so this runs then.
    LaunchedEffect(Unit) {
        if (TopBarFocus.returnTo != id) return@LaunchedEffect
        repeat(6) { i ->
            if (i == 0) androidx.compose.runtime.withFrameNanos { } else kotlinx.coroutines.delay(50)
            if (mine[0]) { TopBarFocus.returnTo = null; return@LaunchedEffect }
            if (layerActive(null)) TopBarFocus.ask { runCatching { requester.requestFocus() } }
        }
        if (TopBarFocus.returnTo == id) TopBarFocus.returnTo = null
    }
    BarItem(
        id, live, requester,
        modifier = Modifier
            .onFocusChanged { if (it.hasFocus != mine[0]) { mine[0] = it.hasFocus; TopBarFocus.holders += if (it.hasFocus) 1 else -1 } }
            .onPreviewKeyEvent { e ->
                if (e.key != Key.DirectionDown) return@onPreviewKeyEvent false
                if (e.type == KeyEventType.KeyUp) scope.launch { TopBarFocus.down(focus, view.rootView) }
                true
            },
        onFocused = { FocusMemory.hold(Nav.route.key, "topbar", true) },
    )
}

// --- The other screen ----------------------------------------------------------------------------------------------

/**
 * The bottom screen while a bar button is highlighted: a richer look into it than the top screen has room for (this
 * week's play, the latest trophies, today's Journal, the newest screenshots, what is up next, the Plaza's crowd).
 */
@Composable
fun SystemBarPreview(id: String) {
    val app = SystemBar.item(id) ?: return
    val live = rememberBarLive()[id] ?: BarLive()
    Column(Modifier.fillMaxSize().clearOfNowPlaying().padding(horizontal = 22.dp, vertical = 18.dp)) {
        // One panel, head and all, so nothing sits straight on a bright wallpaper.
        LegibleSurface(Modifier.fillMaxWidth().weight(1f).riseIn(id, 0, 16.dp), RoundedCornerShape(22.dp), padding = 16.dp) { l ->
            // The head: the bar's own button, the name and what it says now.
            Row(verticalAlignment = Alignment.CenterVertically) {
                BarButton(id, 48.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(live.line ?: app.blurb, style = MaterialTheme.typography.bodyMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(l.text.copy(alpha = 0.1f)))
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().weight(1f)) {
                when (id) {
                    "stats" -> StatsPreview(l)
                    "achievements" -> TrophiesPreview(l)
                    "journal" -> JournalPreview(l)
                    "gallery" -> GalleryPreview(l)
                    "upnext" -> UpNextPreview(l)
                    PlazaUi.ID -> PlazaPreview(l)
                    else -> SettingsPreview(l)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // On a dark pill: the bottom screen's wallpaper can be bright just there.
        Row(
            Modifier.align(Alignment.CenterHorizontally).background(Palette.NightDeep.copy(alpha = 0.7f), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            ButtonHint("A", Tx.s(R.string.screens_hint_open), SystemBar.tone(id))
            ButtonHint("Y", Tx.s(R.string.screens_hint_options), Palette.Butter)
        }
    }
}

/** A small heading inside a preview. */
@Composable
private fun PreviewHeading(text: String, l: Legible, color: Color) {
    Text(text.uppercase(Lang.locale), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = l.accent(color), maxLines = 1)
}

/** A quiet line when there is nothing to show yet: Pip and the words. */
@Composable
private fun PreviewEmpty(text: String, l: Legible) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Pip(84.dp, mood = 1)
        Spacer(Modifier.height(12.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = l.muted, textAlign = TextAlign.Center)
    }
}

/** A value and what it is, side by side with others. */
@Composable
private fun Fact(value: String, label: String, l: Legible, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = l.accent(color), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(label, style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Stats: the last seven days as bars (today lit), today, the streak and the week's total. */
@Composable
private fun StatsPreview(l: Legible) {
    val sessions = HomeStore.sessions
    val view = Privacy.view
    val day = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val week = remember(sessions, view, day) { BarFacts.lastDays(shownSessions(), day, zone) }
    val streak = remember(sessions, view, day) { BarFacts.streak(shownSessions(), day, zone) }
    val total = week.sum()
    val grow = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, androidx.compose.animation.core.spring(0.6f, 120f)) }
    Column(Modifier.fillMaxSize()) {
        PreviewHeading(Tx.s(R.string.bar_stats_week), l, Palette.Mint)
        Spacer(Modifier.height(10.dp))
        val max = maxOf(week.max(), 30 * 60L).toFloat()
        // Oldest first: the start side, as dates are read (the right in right to left).
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            for (i in 0 until 7) {
                val v = week[i]
                val today = i == 6
                val date = day.minusDays((6 - i).toLong())
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (v >= 60) formatPlayTime(v) else "", style = MaterialTheme.typography.labelSmall, color = if (today) l.accent(Palette.Peach) else l.muted, maxLines = 1)
                    Spacer(Modifier.height(3.dp))
                    val share = if (v == 0L) 0f else (v / max).coerceIn(0.06f, 1f)
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) {
                        if (v == 0L) Box(Modifier.size(6.dp).clip(CircleShape).background(l.muted.copy(alpha = 0.5f)))
                        else Box(
                            Modifier.fillMaxWidth(0.62f).fillMaxHeight((share * grow.value).coerceIn(0.02f, 1f)).clip(RoundedCornerShape(50)).background(
                                if (today) Brush.verticalGradient(listOf(Palette.Butter, Palette.Peach)) else Brush.verticalGradient(listOf(Palette.Mint, Palette.Sky.copy(alpha = 0.8f))),
                            ),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, Lang.locale), style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (today) FontWeight.Bold else FontWeight.Normal),
                        color = if (today) l.text else l.muted, maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            Fact(formatPlayTime(week[6]), Tx.s(R.string.stats_today), l, Palette.Peach, Modifier.weight(1f))
            Fact(if (streak == 0) "–" else Tx.p(R.plurals.stats_tile_streak_days, streak), Tx.s(R.string.stats_tile_streak), l, Palette.Butter, Modifier.weight(1f))
            Fact(formatPlayTime(total), Tx.s(R.string.bar_stats_week_total), l, Palette.Mint, Modifier.weight(1f))
        }
    }
}

/** Trophies: how many of all, the latest three with when, and the closest one still to earn. */
@Composable
private fun TrophiesPreview(l: Legible) {
    val record = ExtrasStore.trophies
    val known = remember { TrophyList.withMaster.associateBy { it.id } }
    val latest = remember(record) { record.unlocked.filterKeys { it in known }.entries.sortedByDescending { it.value }.take(3) }
    val facts by produceState<io.github.zahakj.tandem.data.TrophyFacts?>(null, HomeStore.sessions, Store.meta, Libraries.all, Privacy.view) {
        value = withContext(Dispatchers.Default) { runCatching { Trophies.facts() }.getOrNull() }
    }
    val f = facts
    val next = remember(f) { f?.let { ff -> TrophyList.withMaster.filter { !it.earned(ff) }.maxByOrNull { it.progress(ff) } } }
    if (latest.isEmpty() && next == null) { PreviewEmpty(Tx.s(R.string.bar_trophies_none), l); return }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                Tx.p(R.plurals.stats_trophies_earned, known.size, record.unlocked.count { it.key in known }, known.size), Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium, color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            for (tier in TrophyTier.entries) {
                val n = record.unlocked.keys.count { known[it]?.tier == tier }
                if (n == 0) continue
                Spacer(Modifier.width(8.dp))
                TrophyCup(tier, true, 16.dp)
                Text("$n", style = MaterialTheme.typography.labelLarge, color = l.muted)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (latest.isNotEmpty()) {
            PreviewHeading(Tx.s(R.string.bar_trophies_latest), l, Palette.Butter)
            Spacer(Modifier.height(6.dp))
            val fresh = BarFacts.newSince(record.unlocked, ExtrasStore.settings.barSeen["achievements"], System.currentTimeMillis()).toSet()
            for ((tid, at) in latest) {
                val t = known[tid] ?: continue
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TrophyCup(t.tier, true, 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOf(t.tier.label, playedAgo(at)).joinParts(), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (tid in fresh) Pill(Tx.s(R.string.plaza_new_badge), Palette.Peach)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (next != null && f != null) {
            PreviewHeading(Tx.s(R.string.bar_trophies_next), l, Palette.Sky)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrophyCup(next.tier, false, 30.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(next.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(next.detail, style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(5.dp))
                    val p = next.progress(f)
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(l.muted.copy(alpha = 0.2f))) {
                        Box(Modifier.fillMaxWidth(p.coerceAtLeast(0.02f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(Palette.Sky, Palette.Mint))))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(Tx.s(R.string.common_percent, (next.progress(f) * 100).toInt()), style = MaterialTheme.typography.labelLarge, color = l.accent(Palette.Sky))
            }
        }
    }
}

/** Journal: today's sessions with their notes, or the last day played when today has none yet. */
@Composable
private fun JournalPreview(l: Legible) {
    val sessions = HomeStore.sessions
    val view = Privacy.view
    val notes = ExtrasStore.notes
    val libs = Libraries.all
    val day = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val byKey = remember(libs) { Libraries.games.associateBy { it.key } }
    val (today, rows) = remember(sessions, view, byKey, day) {
        val shown = shownSessions().filter { byKey[it.k]?.let { g -> Privacy.canShow(g) } == true }
        val todays = BarFacts.daySessions(shown, day, zone)
        if (todays.isNotEmpty()) true to todays.sortedByDescending { it.s } else {
            val last = shown.maxByOrNull { it.s }
            val lastDay = last?.let { java.time.Instant.ofEpochMilli(it.s).atZone(zone).toLocalDate() }
            false to (if (lastDay == null) emptyList() else BarFacts.daySessions(shown, lastDay, zone).sortedByDescending { it.s })
        }
    }
    if (rows.isEmpty()) { PreviewEmpty(Tx.s(R.string.bar_journal_none), l); return }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PreviewHeading(if (today) Tx.s(R.string.apps_journal_today) else Dates.relative(rows.first().s), l, Palette.Butter)
            Spacer(Modifier.weight(1f))
            Text(formatPlayTime(rows.sumOf { it.d }), style = MaterialTheme.typography.labelLarge, color = l.muted)
        }
        if (!today) Text(Tx.s(R.string.bar_journal_none_today), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1)
        Spacer(Modifier.height(8.dp))
        for (s in rows.take(4)) {
            val g = byKey[s.k] ?: continue
            val note = notes.sessions["${s.k}@${s.s}"]?.trim()?.ifEmpty { null }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))) { GameArt(g) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(g.title, style = MaterialTheme.typography.titleSmall.forNames().copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        note ?: listOf(Clock.always(java.util.Date(s.s)), formatPlayTime(s.d)).joinParts(),
                        style = MaterialTheme.typography.labelMedium.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
                        color = if (note != null) l.text.copy(alpha = 0.85f) else l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (note != null) Pill(formatPlayTime(s.d), Palette.Butter)
            }
        }
    }
}

/** Gallery: the newest picture big, with its game and when, and the next few beside it. */
@Composable
private fun GalleryPreview(l: Legible) {
    val shots = BarGallery.shots
    if (shots.isEmpty()) { PreviewEmpty(Tx.s(R.string.bar_gallery_none), l); return }
    val first = shots.first()
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(16.dp)).background(Palette.NightDeep)) {
            AsyncImage(first.file, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))).padding(12.dp)) {
                Text(first.game?.title ?: first.source, style = MaterialTheme.typography.titleSmall.forNames().copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(playedAgo(first.time), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
            }
        }
        if (shots.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in shots.drop(1).take(4)) {
                    AsyncImage(s.file, null, Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                }
                repeat((4 - (shots.size - 1)).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Up next: the list's first few, the next one marked. */
@Composable
private fun UpNextPreview(l: Legible) {
    val entries = remember(WidgetStore.config, Libraries.all, Privacy.view) { UpNext.shown() }
    if (entries.isEmpty()) { PreviewEmpty(Tx.s(R.string.apps_upnext_empty), l); return }
    val nextAt = entries.indexOfFirst { (e, g) -> !UpNext.played(e, g) }
    Column(Modifier.fillMaxSize()) {
        for ((i, pair) in entries.take(5).withIndex()) {
            val (e, g) = pair
            val played = UpNext.played(e, g)
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).graphicsLayer { alpha = if (played) 0.55f else 1f }, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(if (i == nextAt) 52.dp else 40.dp).clip(RoundedCornerShape(10.dp))) {
                    if (g != null) GameArt(g) else TandemIconTile(TIcon.Note, Palette.Butter)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        g?.title ?: e.note.orEmpty(), style = (if (i == nextAt) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall).forNames().copy(fontWeight = FontWeight.Bold),
                        color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(g?.platform?.name ?: Tx.s(R.string.apps_upnext_note), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Pill(if (played) Tx.s(R.string.apps_upnext_played) else "#${i + 1}", if (i == nextAt) Palette.Sky else Palette.Lavender)
            }
        }
    }
}

/** The Plaza: Bump's state, the counts, and the latest few people met. */
@Composable
private fun PlazaPreview(l: Legible) {
    val d = PlazaStore.data
    if (Privacy.enabled) { PreviewEmpty(Tx.s(R.string.plaza_status_private), l); return }
    if (!d.made) { PreviewEmpty(Tx.s(R.string.plaza_status_not_made), l); return }
    val (status, color) = statusLine(TandemPass.status)
    val people = remember(d) { d.visitors.filter { !it.hidden }.sortedByDescending { it.lastMet }.take(4) }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (TandemPass.status == TandemPass.Status.Passing) LiveDot(size = 9.dp) else Box(Modifier.size(9.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(8.dp))
            Text(status, style = MaterialTheme.typography.titleSmall, color = l.accent(color), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            Fact("${PassBook.newCount(d)}", Tx.s(R.string.plaza_new_badge), l, Palette.Peach, Modifier.weight(1f))
            Fact("${d.visitors.count { !it.hidden }}", Tx.p(R.plurals.bar_plaza_met_label, d.visitors.count { !it.hidden }), l, Palette.Mint, Modifier.weight(1f))
            Fact("${d.passes}", Tx.p(R.plurals.bar_plaza_passes_label, d.passes), l, Palette.Sky, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            // You among the latest people met.
            val crowd = listOf(d.me.avatar to displayName(d.me.name)) + people.map { it.avatar to displayName(it.name) }
            for ((i, p) in crowd.withIndex()) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    AvatarView(p.first, Modifier.fillMaxWidth().height(92.dp), seed = i, waving = i == 0)
                    Text(p.second, style = MaterialTheme.typography.labelMedium.forNames(), color = if (i == 0) l.accent(Palette.Mint) else l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            repeat((5 - crowd.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Settings: what it is, and a new Tandem when one is out. */
@Composable
private fun SettingsPreview(l: Legible) {
    val rel = Updates.found?.takeIf { Updates.enabled }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Pip(96.dp, mood = 0)
        Spacer(Modifier.height(12.dp))
        Text(Tx.s(R.string.apps_settings_blurb), style = MaterialTheme.typography.titleMedium, color = l.text, textAlign = TextAlign.Center)
        if (rel != null) {
            Spacer(Modifier.height(10.dp))
            Pill(Tx.s(R.string.panels_start_update, rel.version), Palette.Mint)
        }
    }
}
