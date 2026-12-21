package io.github.zahakj.tandem.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Collections
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.GroupTarget
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Launcher
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.PlatformLibrary
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy

/*
 * Console's system worlds: A on a system (with Folders open as on System world, Console's own way) turns the whole
 * Console into that system's home. The ground takes the system's colour, its own art fills the back until a game is
 * highlighted, its logo (or name) heads the screen, and the tabs are the system's: Recent, Most played, All games, and
 * More (its folders, its options with the emulator, and the plain games page). L1 / R1 step through them, B goes back
 * to the Systems tab on the same system. Continue stays the way in across systems, on the Console itself.
 */

object ConsoleWorld {
    /** The system whose world the Console shows, or null for the Console itself. */
    var system by mutableStateOf<String?>(null)
        private set

    fun enter(platformId: String) {
        system = platformId
        FocusMemory.forget(Route.Home.key)
        Sounds.select()
        Nav.focusTick++
    }

    /** Back to the Console, on the system's tile in Systems. */
    fun leave() {
        val id = system ?: return
        system = null
        FocusMemory.remember(Route.Home.key, "s:$id")
        GroupPaging.last = "s:$id"
        Nav.focusTick++
    }

    /** The return (MainActivity.returnCount) ConsoleLanding last landed for. */
    var landedFor = -1

    /** Out without a sound or a place to land (another layout, a second Home press). */
    fun reset() { system = null }

    /** Opens a system from the Console: as its world when that is how Console opens folders, else as a page. */
    fun open(platformId: String) {
        val look = Store.settings.look
        if (look.homeLayout == "console" && look.openView == "world") enter(platformId) else Nav.go(Route.System(platformId))
    }

    /** The tab each system's world was last on, for "last" in [WorldStart] (this run only). */
    internal val lastTab = mutableMapOf<String, String>()

    internal const val RECENT = "wr:"
    internal const val TOP = "wt:"
    internal const val ALL = "wa:"
    internal const val MORE = "wm:"
}

/** Which tab a world opens on ([io.github.zahakj.tandem.data.Look.worldStart]). */
internal object WorldStart {
    const val RECENT = "recent"
    const val ALL = "all"
    const val LAST = "last"

    /** The index in [ids] (the world's tabs, empty ones left out) to open on for [start], [last] being the tab it was left on. */
    fun tab(ids: List<String>, start: String, last: String?): Int {
        val want = when (start) {
            ALL -> ALL
            LAST -> last
            else -> null
        }
        return want?.let { ids.indexOf(it) }?.takeIf { it >= 0 } ?: 0
    }
}

/** One of a world's tabs: its strip entry and its row. */
private class WorldTab(val id: String, val strip: StripGroup, val entries: List<HomeEntry>)

/** The world's tabs for [lib]: only those with something in them, so a system never played opens on All games. */
private fun worldTabs(ctx: android.content.Context, lib: PlatformLibrary, color: Color): List<WorldTab> {
    val games = Collections.visible(lib.games)
    fun entry(prefix: String, g: Game, line: String) = HomeEntry(
        prefix + g.key, g.title, line, "▶", color, listOf(g), Libraries.of(g)?.keyArt(g), Selected.GameItem(g), game = g,
    ) { Launcher.launch(ctx, g) }
    // A game of this system running now leads Recent, whenever it was last counted as played.
    val running = nowPlaying()?.game?.key?.let { k -> games.firstOrNull { it.key == k } }
    val recent = (listOfNotNull(running) + games.filter { it.meta.lastPlayed > 0 }.sortedByDescending { it.meta.lastPlayed }).distinctBy { it.key }.take(12)
        .map { entry(ConsoleWorld.RECENT, it, playedAgo(it.meta.lastPlayed)) }
    val top = games.filter { it.meta.playSeconds >= 60 }.sortedByDescending { it.meta.playSeconds }.take(12)
        .map { entry(ConsoleWorld.TOP, it, formatPlayTime(it.meta.playSeconds)) }
    val all = games.sortedBy { it.title.lowercase() }.map { entry(ConsoleWorld.ALL, it, lib.platform.name) }
    val id = lib.platform.id
    val more = buildList {
        lib.groups.forEach { folder ->
            val inside = Collections.visible(lib.gamesIn(folder))
            if (inside.isNotEmpty()) add(
                HomeEntry(
                    "${ConsoleWorld.MORE}f:$folder", folder, Tx.p(R.plurals.home_games_count, inside.size), folder.take(1), color, inside, heroOf(inside),
                    Selected.Group(folder, lib.platform.name, inside, color, GroupTarget.System(id, folder)),
                ) { openFolder(Route.System(id, folder)) },
            )
        }
        add(
            HomeEntry(
                "${ConsoleWorld.MORE}options", Tx.s(R.string.home_world_options), Tx.s(R.string.home_world_options_line), "⚙", color, emptyList(), null,
                Selected.System(lib),
            ) { Nav.openGroupMenu(GroupTarget.System(id)) },
        )
        add(
            HomeEntry(
                "${ConsoleWorld.MORE}page", Tx.s(R.string.home_world_page), Tx.p(R.plurals.home_games_count, games.size), "▦", color, games, null,
                Selected.System(lib),
            ) { Nav.go(Route.System(id)) },
        )
    }
    return listOf(
        WorldTab(WorldStart.RECENT, StripGroup(recent.firstOrNull()?.key ?: "", Tx.s(R.string.home_world_recent), Palette.Mint), recent),
        WorldTab("top", StripGroup(top.firstOrNull()?.key ?: "", Tx.s(R.string.home_world_top), Palette.Butter), top),
        WorldTab(WorldStart.ALL, StripGroup(all.firstOrNull()?.key ?: "", Tx.s(R.string.home_world_all), color), all),
        WorldTab("more", StripGroup(more.first().key, Tx.s(R.string.home_world_more), Palette.Lavender), more),
    ).filter { it.entries.isNotEmpty() }
}

/** A system's world on the Console (see the top of this file). Composed by [HomeLayout] while [ConsoleWorld.system] is set. */
@Composable
internal fun ConsoleWorldHome(lib: PlatformLibrary) {
    val ctx = LocalContext.current
    val route = Route.Home.key
    val id = lib.platform.id
    val color = Palette.forName(id)
    val tabs = remember(lib, Store.meta, io.github.zahakj.tandem.Privacy.view, Lang.revision.intValue, io.github.zahakj.tandem.RunningGames.list) { worldTabs(ctx, lib, color) }
    val keys = remember(tabs) { tabs.flatMap { t -> t.entries.map { it.key } } }
    // The remembered entry (L1 / R1 and a tab tap move it, then tick) says which tab is open.
    val remembered = Nav.focusTick.let { FocusMemory.get(route) }?.takeIf { it in keys }
    // Where the world opens: Settings › Home & layout › Systems open on (Recent, All games or the tab it was left on).
    var focusedKey by remember(id) {
        val start = WorldStart.tab(tabs.map { it.id }, Store.settings.look.worldStart, ConsoleWorld.lastTab[id])
        mutableStateOf(remembered ?: tabs.getOrNull(start)?.entries?.firstOrNull()?.key)
    }
    // Moving along a row stays in its tab: derived, so the world recomposes when the tab changes, not on every step.
    val tab by remember(tabs, remembered) {
        androidx.compose.runtime.derivedStateOf { val anchor = remembered ?: focusedKey; tabs.indexOfFirst { t -> t.entries.any { it.key == anchor } }.coerceAtLeast(0) }
    }
    val row = tabs.getOrNull(tab)?.entries.orEmpty()
    LaunchedEffect(id, tab) { tabs.getOrNull(tab)?.let { ConsoleWorld.lastTab[id] = it.id } }
    val systemHero = remember(id, Store.meta) { ThemePacks.systemHero(id) ?: heroOf(Collections.visible(lib.games)) }
    val systemLogo = remember(id) { ThemePacks.systemLogo(id) }
    // The highlight's art once it rests; the system's own while nothing with art is highlighted. Watched in an effect, so
    // a step along the row recomposes none of this.
    var shown by remember(id) { mutableStateOf(row.firstOrNull { it.key == focusedKey } ?: row.firstOrNull()) }
    LaunchedEffect(row) {
        androidx.compose.runtime.snapshotFlow { row.firstOrNull { it.key == focusedKey } ?: row.firstOrNull() }
            .distinctUntilChangedBy { it?.key }
            .collectLatest { f -> if (shown != null && shown?.key != f?.key) delay(140); shown = f }
    }
    val back = shown?.takeIf { it.hero != null } ?: HomeEntry("world:$id", lib.platform.name, "", "", color, emptyList(), systemHero, Selected.System(lib)) {}

    // L1 / R1: the tab before or after, wrapping round. B: back to the Console.
    InterceptButtons(true) { b ->
        if ((b != Button.L1 && b != Button.R1) || !GroupPaging.free || tabs.size < 2) return@InterceptButtons false
        val to = tabs[Math.floorMod(tab + if (b == Button.R1) 1 else -1, tabs.size)]
        FocusMemory.remember(route, to.entries.first().key)
        Sounds.page()
        Nav.focusTick++
        true
    }
    BackHandler(enabled = Nav.route == Route.Home && !Nav.overlayOpen && FolderPopup.route == null && Layers.top == null) { ConsoleWorld.leave() }

    Box(Modifier.fillMaxSize()) {
        // The world's ground: the system's colour deepened into the theme's night, opaque, up under the top bar.
        Box(
            Modifier.fillMaxSize().underTopBar().background(
                Brush.verticalGradient(listOf(lerp(color, Palette.Night.copy(alpha = 1f), 0.5f), lerp(color, Palette.Night.copy(alpha = 1f), 0.86f))),
            ),
        )
        ConsoleBackdrop(back)
        Column(Modifier.fillMaxSize()) {
            WorldHeader(lib.platform.name, systemLogo, color, Modifier.padding(start = 26.dp, end = 26.dp, top = 4.dp))
            ConsoleTabs(
                tabs.map { it.strip }, tabs.getOrNull(tab)?.strip?.key, Modifier.padding(start = 26.dp, end = 26.dp),
                Tx.p(R.plurals.home_games_count, Collections.visible(lib.games).size) to color,
                live = liveTab(tabs.map { it.strip }, tabs.flatMap { it.entries }),
            )
            ConsoleWordsRoom(Modifier.weight(1f)) { room -> shown?.let { ConsoleWords(it, Modifier.fillMaxWidth(), room) } }
            AnimatedContent(tab, label = "world-row", transitionSpec = { fadeIn(Motion.fade(200)) togetherWith fadeOut(Motion.fade(120)) }) { t ->
                val items = tabs.getOrNull(t)?.entries.orEmpty()
                ConsoleRow(items, items, route) { e ->
                    FocusMemory.remember(route, e.key); focusedKey = e.key
                    Selection.follow { Selection.current = e.selected }
                }
            }
            Row(Modifier.padding(start = 30.dp, bottom = 14.dp, top = 2.dp).awayWhileTrying(), verticalAlignment = Alignment.CenterVertically) {
                // L1 and R1 are on the tabs already.
                ButtonHint("B", Tx.s(R.string.look_home_rows_systems), Palette.Lavender)
            }
        }
    }
}

/** The world's name: the system's logo when its art has one, else its name in big type, on a dot of its colour. */
@Composable
private fun WorldHeader(name: String, logo: java.io.File?, color: Color, modifier: Modifier) {
    val spot = rememberArtSpot()
    Row(modifier.heightIn(min = 44.dp).artScrim(spot, ArtScrim.None), verticalAlignment = Alignment.CenterVertically) {
      ProvideArtNeed(spot) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(12.dp))
        if (logo != null) {
            AsyncImage(logo, name, Modifier.height(40.dp).widthIn(max = 280.dp), contentScale = ContentScale.Fit, alignment = Alignment.CenterStart)
        } else {
            Text(
                name, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold).overArt(),
                color = Palette.Text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
      }
    }
}

/** Reaches up under the top bar, as the Console's art does, so the world's ground has no edge under the clock. */
internal fun Modifier.underTopBar(): Modifier = layout { m, c ->
    val extra = TopBarHeight.roundToPx()
    val p = m.measure(Constraints.fixed(c.maxWidth, c.maxHeight + extra))
    layout(c.maxWidth, c.maxHeight) { p.place(0, -extra) }
}

/** The tab whose row leads with a game running now, for its pulse (ConsoleTabs); null while none runs. */
internal fun liveTab(sections: List<StripGroup>, entries: List<HomeEntry>): String? {
    if (io.github.zahakj.tandem.RunningGames.list.isEmpty()) return null
    return sections.firstOrNull { s -> runningOf(entries.firstOrNull { it.key == s.key }?.game) != null }?.key
}

/**
 * Coming back to Tandem while a game runs lands on that game, once per return (MainActivity.returnCount), as the icon
 * grid lands on its Resume page and with the same setting (Resume page: Opens first): in its system's world when that
 * world is open (Recent leads with it), else on the Console's Continue, whose first card it is, leaving any other world.
 */
@Composable
internal fun ConsoleLanding(libs: List<PlatformLibrary>) {
    val ctx = LocalContext.current
    val asleep = LocalSlotAsleep.current
    val returns = (ctx as? io.github.zahakj.tandem.MainActivity)?.returnCount?.intValue ?: 0
    val game = nowPlaying()?.game
    LaunchedEffect(returns, game?.key) {
        if (game == null || returns < 1 || ConsoleWorld.landedFor == returns || asleep()) return@LaunchedEffect
        if (!Store.settings.look.nowPlaying || !io.github.zahakj.tandem.data.ExtrasStore.settings.resumeLanding) return@LaunchedEffect
        ConsoleWorld.landedFor = returns
        if (Nav.route != Route.Home || Nav.overlayOpen || FolderPopup.route != null) return@LaunchedEffect
        val world = ConsoleWorld.system
        val key = if (world != null && world == game.platform.id && libs.any { it.platform.id == world }) ConsoleWorld.RECENT + game.key
        else { if (world != null) ConsoleWorld.reset(); "c:" + game.key }
        FocusMemory.remember(Route.Home.key, key)
        GroupPaging.last = key
        Nav.focusTick++
    }
}
