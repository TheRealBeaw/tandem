package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.github.zahakj.tandem.GroupTarget
import io.github.zahakj.tandem.Collections
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Launcher
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.MainActivity
import io.github.zahakj.tandem.PlatformLibrary
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

/** Home layouts offered in Appearance (a getter: the names are in the language of the moment). */
val HomeLayouts: List<Pair<String, String>>
    get() = listOf(
        "shelves" to Tx.s(R.string.home_layout_shelves),
        "grid" to Tx.s(R.string.home_layout_grid),
        "carousel" to Tx.s(R.string.home_layout_carousel),
        "list" to Tx.s(R.string.home_layout_list),
        "console" to Tx.s(R.string.home_layout_console),
        "orbit" to Tx.s(R.string.home_layout_orbit),
        "spotlight" to Tx.s(R.string.home_layout_spotlight),
        "stage" to Tx.s(R.string.home_layout_stage),
        "prism" to Tx.s(R.string.home_layout_prism),
    )

/** How games show inside a system or collection. */
val GameViews: List<Pair<String, String>>
    get() = listOf(
        "grid" to Tx.s(R.string.home_view_grid), "list" to Tx.s(R.string.home_view_list), "carousel" to Tx.s(R.string.home_view_carousel),
        "shelf" to Tx.s(R.string.home_view_shelf), "case" to Tx.s(R.string.home_view_case),
    ) + if (Store.settings.look.homeLayout == "console") listOf("world" to Tx.s(R.string.home_view_world)) else emptyList()

/** The games view after [v], for the view button over a system or collection. */
fun nextGameView(v: String): String = GameViews[(GameViews.indexOfFirst { it.first == v } + 1).mod(GameViews.size)].first

// --- Folders as popups ------------------------------------------------------------------------------------

/** A folder or collection shown as a popup over the current screen; folders opened inside it stack, B goes back one. */
object FolderPopup {
    var route by mutableStateOf<Route?>(null)
    private val parents = ArrayList<Route>()

    fun open(r: Route) {
        route?.let { if (it != r) parents.add(it) }
        route = r
    }

    /** B or the back button: the folder it was opened from, or closed. */
    fun back() {
        route = parents.removeLastOrNull()
        if (route == null) Nav.focusTick++
    }

    fun close() {
        parents.clear()
        route = null
        Nav.focusTick++
    }
}

/** Opens a folder or collection: as a page, or as a popup when the user prefers that (the icon grid does by default). */
fun openFolder(route: Route) {
    val look = Store.settings.look
    // On the icon grid, from its home, both Folders open styles use the folder panel (FolderOpen: edge to edge for
    // Full page), as a system arranged as a folder does; Home & layout › Open folders never overrides it.
    val onGrid = look.homeLayout == "grid"
    val iconGridPopup = onGrid && (Nav.route == Route.Home || FolderPopup.route != null)
    val canPop = route is Route.System || route is Route.Collection || (iconGridPopup && route == Route.Genres)
    val pops = if (onGrid) iconGridPopup else FolderOpen.style() == FolderOpen.POPUP
    if (pops && canPop) FolderPopup.open(route) else Nav.go(route)
}

/** The folder popup. Composed in the app root, under the game menu so Y still works inside it. */
@Composable
fun FolderPopupHost() {
    // Going to another page (Start for settings, say) closes the popup.
    androidx.compose.runtime.LaunchedEffect(Nav.route) { if (FolderPopup.route != null) FolderPopup.close() }
    val current = FolderPopup.route
    val shown = rememberLatest(current)
    // Opened from a tile on the icon grid: the popup grows out of that tile and shrinks back into it.
    val morph = rememberMorph(current != null) {
        val r = current ?: return@rememberMorph null
        val key = (SmartFolders.tileKey(r) ?: homeTileKey(r))?.takeIf { it == IconGrid.openedFrom && IconGrid.enabled }
        val item = key?.let { IconGrid.menuData?.first?.item(it) }
        item?.let { tileMorph(key, it.art, it.color) }
    }
    // A folder of games you come back to, like the same folder opened as a page: it keeps its highlight.
    val full = FolderOpen.fullscreen
    OverlayPanel(current != null, onClose = { FolderPopup.back() }, morph = morph, blursBehindMenus = true, fullscreen = full) {
        val r = shown ?: return@OverlayPanel
        val (title, color) = when (r) {
            is Route.System -> listOfNotNull(Libraries.byId(r.platformId)?.platform?.name, r.folder).joinToString("  ›  ") to SystemColors.of(r.platformId)
            is Route.Collection -> (Collections.byId(r.id)?.title.orEmpty()) to (Collections.byId(r.id)?.color ?: Palette.Lavender)
            Route.Genres -> Tx.s(R.string.home_genres) to Palette.Sky
            else -> "" to Palette.Lavender
        }
        val look = Store.settings.look
        val header = rememberHeaderFocus()
        val smart = SmartFolders.folderOf(r)
        // This week's board has no sort or view: its week and its buttons (X Re-roll, Y Options) take their place,
        // and the board below gets the whole height.
        val week = r is Route.Collection && r.id == io.github.zahakj.tandem.ThisWeek.ID && io.github.zahakj.tandem.ThisWeek.enabled
        FolderSheet(title, if (week) weekOfText() else null, color, onBack = { FolderPopup.back() }, art = SmartFolders.art(r) ?: folderArtFor(r), header = if (week) null else header, fullscreen = full, actions = {
            // Sort and view, reachable with Up from the first row (or a tap): Up lands on the one above (Focus.kt).
            // A smart folder keeps its own sort (Y › Edit rules…).
            if (week) {
                WeekBoardHints()
            } else if (r != Route.Genres) {
                if (smart == null) FocusCard(
                    Modifier.height(36.dp).headerControl(header, "sort"), glow = Palette.Sky, shape = RoundedCornerShape(50),
                    onClick = { Store.updateSettings { it.copy(sort = io.github.zahakj.tandem.data.SortOrder.entries[(it.sort.ordinal + 1) % io.github.zahakj.tandem.data.SortOrder.entries.size]) } },
                ) {
                    Row(Modifier.padding(horizontal = 12.dp).align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                        GlyphIcon(Glyph.Sort, Palette.Text, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(Store.settings.sort.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
                if (smart == null) Spacer(Modifier.width(8.dp))
                FocusCard(
                    Modifier.height(36.dp).headerControl(header, "view"), glow = Palette.Sky, shape = RoundedCornerShape(50),
                    onClick = { Store.updateSettings { it.copy(look = it.look.withView(nextGameView(it.look.openView))) } },
                ) {
                    Row(Modifier.padding(horizontal = 12.dp).align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                        GlyphIcon(if (look.openView == "list") Glyph.Sort else Glyph.Grid, Palette.Text, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(GameViews.firstOrNull { it.first == look.openView }?.second ?: Tx.s(R.string.home_view_grid), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }) {
            when (r) {
                is Route.System -> SystemScreen(r)
                is Route.Collection -> CollectionScreen(r, popup = true)
                Route.Genres -> GenresScreen()
                else -> {}
            }
        }
    }
}

// --- What the home layouts show -----------------------------------------------------------------------------

/** One thing on the home screen: a system, a collection, the genres, or the game you were last playing. */
data class HomeEntry(
    val key: String,
    val title: String,
    val subtitle: String,
    val short: String,
    val color: Color,
    val games: List<Game>,
    val hero: File?,
    val selected: Selected,
    val game: Game? = null,
    val open: () -> Unit,
) {
    // Hashed from its key and words only: AnimatedContent keeps its entries in a hash map and hashed every game of an
    // entry (and each game's system) on every recomposition, about a sixth of the main thread coming back to the home.
    // Equal entries still hash the same.
    override fun hashCode(): Int = (key.hashCode() * 31 + title.hashCode()) * 31 + subtitle.hashCode()
}

/** The Continue entry's key, whichever game it holds. */
private const val CONTINUE_ENTRY = "c:continue"

internal fun heroOf(games: List<Game>): File? {
    // Prefer the most recently played game's art, then any game with a hero or screenshot.
    val ordered = games.sortedByDescending { it.meta.lastPlayed }
    for (g in ordered.take(40)) {
        val lib = Libraries.of(g) ?: continue
        (lib.hero(g) ?: lib.screenshot(g))?.let { return it }
    }
    return null
}

@Composable
private fun homeEntries(libs: List<PlatformLibrary>): List<HomeEntry> {
    val ctx = LocalContext.current
    val look = Store.settings.look
    // The game running now (Resume) when there is one, else the last played: it follows games starting and closing.
    val continuing = continueGame()
    val running = runningOf(continuing) != null
    val collections = Collections.home()
    val genres = Collections.genres()
    // For the empty library's entry. The picker it opens stays the same across recompositions.
    val pick = rememberGameFolderPicker()
    // Hiding or unhiding a game changes counts, art and which systems show, so those are keys too.
    // The language is a key too: the entries carry their words.
    return remember(libs, continuing, running, collections, genres.size, look.homeSections, Store.meta, io.github.zahakj.tandem.Privacy.view, LibraryScan.scanning, Lang.revision.intValue) {
        buildList {
            for (section in look.homeSections.ifEmpty { listOf("systems") }) when (section) {
                "continue" -> continuing?.let { g ->
                    val lib = Libraries.of(g)
                    add(
                        HomeEntry(
                            // One key whichever game it holds, so the highlight stays on it when the game changes.
                            CONTINUE_ENTRY, g.title, Tx.s(if (running) R.string.home_entry_resume else R.string.home_entry_continue, g.platform.name), "▶", Palette.Mint, listOf(g),
                            lib?.keyArt(g), Selected.GameItem(g), game = g,
                        ) { Launcher.launch(ctx, g) },
                    )
                }
                "systems" -> libs.forEach { lib ->
                    val games = Collections.visible(lib.games)
                    // Systems whose games are all hidden stay out of sight, as on Shelves.
                    if (games.isEmpty()) return@forEach
                    add(
                        HomeEntry(
                            "s:${lib.platform.id}", lib.platform.name, Tx.p(R.plurals.home_games_count, games.size), lib.platform.shortName,
                            Palette.forName(lib.platform.id), games, heroOf(games), Selected.System(lib),
                        ) { ConsoleWorld.open(lib.platform.id) },
                    )
                }
                "collections" -> {
                    collections.forEach { c ->
                        add(
                            HomeEntry(
                                "col:${c.id}", c.title, Tx.p(R.plurals.home_games_count, c.games.size), c.title.take(1), c.color, c.games, heroOf(c.games),
                                Selected.Group(c.title, Tx.p(R.plurals.home_games_count, c.games.size), c.games, c.color, GroupTarget.Collection(c.id)),
                            ) { openFolder(Route.Collection(c.id)) },
                        )
                    }
                    if (genres.isNotEmpty()) {
                        val all = genres.values.flatten().distinct()
                        add(
                            HomeEntry(
                                "genres", Tx.s(R.string.home_genres), Tx.p(R.plurals.home_genres_count, genres.size), Tx.s(R.string.home_genres).take(1), Palette.Sky, all, heroOf(all),
                                Selected.Group(Tx.s(R.string.home_genres), Tx.p(R.plurals.home_genres_count, genres.size), all, Palette.Sky, GroupTarget.Genres),
                            ) { Nav.go(Route.Genres) },
                        )
                    }
                }
            }
            // Nothing to show: one entry that says what to do, so the layout always has something to highlight.
            if (isEmpty()) {
                val hidden = libs.any { it.games.isNotEmpty() }
                val title = Tx.s(if (hidden) R.string.home_empty_hidden else R.string.home_empty_none)
                val detail = Tx.s(if (hidden) R.string.home_empty_hidden_detail else R.string.home_empty_none_detail)
                add(
                    HomeEntry(
                        "empty:rescan", title, detail, "?", Palette.Peach, emptyList(), null,
                        Selected.Setting(
                            title, Tx.s(if (hidden) R.string.home_empty_hidden_kind else R.string.home_empty_none_kind), detail, Palette.Peach,
                            Tx.s(if (hidden) R.string.home_empty_hidden_action else R.string.home_empty_none_action),
                        ),
                    ) { if (hidden) openSetting("play/privacy", ShowHiddenKey) else pick() },
                )
            }
        }
    }
}

/** Every home layout except Shelves (which lives in Screens.kt). */
@Composable
fun HomeLayout(libs: List<PlatformLibrary>, layout: String = Store.settings.look.homeLayout) {
    // The icon grid lives in IconGrid.kt, Orbit in Orbit.kt, Spotlight in SpotlightHome.kt, Stage in StageHome.kt.
    // A system's world is the Console's alone: any other layout leaves it.
    // (Not from a layout composed ahead while layouts are tried: LayoutSwitch does it when that one is put on.)
    val asleepAhead = LocalSlotAsleep.current
    if (layout != "console" && ConsoleWorld.system != null) androidx.compose.runtime.SideEffect { if (!asleepAhead()) ConsoleWorld.reset() }
    // Coming back to Tandem while a game runs lands on its card (ConsoleWorld.kt).
    if (layout == "console") ConsoleLanding(libs)
    if (layout == "grid") return IconGridHome(libs)
    if (layout == "orbit") return OrbitHome(libs)
    if (layout == "spotlight") return SpotlightHome(libs)
    if (layout == "stage") return StageHome(libs)
    // Carousel, the cinema of games (CarouselHome.kt); with no games yet, the entries below say what to do.
    if (layout == "carousel" && Collections.visibleGames().isNotEmpty()) return CarouselHome(libs)
    // Library, the power view of every game (LibraryHome.kt); with no games yet, the entries below say what to do.
    if (layout == "list" && Collections.visibleGames().isNotEmpty()) return LibraryHome(libs)
    // A system's world on the Console (ConsoleWorld.kt); any other layout leaves it.
    val world = ConsoleWorld.system
    if (world != null && layout == "console") {
        val lib = libs.firstOrNull { it.platform.id == world }
        if (lib != null) return ConsoleWorldHome(lib)
    }
    val base = homeEntries(libs)
    if (layout == "prism") return PrismHome(base)
    val entries = if (layout == "console") consoleEntries(base) else base
    // The Continue entry can keep the highlight while its game changes (the running one closed, say), and its card only
    // says what it holds when the highlight arrives: say the new game, so the other screen and Y act on it.
    val continuing = entries.firstOrNull { it.key == CONTINUE_ENTRY }
    LaunchedEffect(continuing?.game?.key) {
        if (!asleepAhead() && continuing != null && FocusMemory.get(Route.Home.key) == CONTINUE_ENTRY && Nav.route == Route.Home && !Nav.overlayOpen &&
            io.github.zahakj.tandem.Selection.current is Selected.GameItem
        ) io.github.zahakj.tandem.Selection.current = continuing.selected
    }
    // L1 / R1: the section before or after (Continue, the systems, the collections), wrapping round, from anywhere on
    // the home. Each card or row is one group and the D-pad already steps one, so the shoulders make the bigger jump.
    val latest = androidx.compose.runtime.rememberUpdatedState(entries)
    InterceptButtons(true) { b ->
        if ((b != io.github.zahakj.tandem.Button.L1 && b != io.github.zahakj.tandem.Button.R1) || !GroupPaging.free) return@InterceptButtons false
        val keys = latest.value.map { it.key }
        val route = Route.Home.key
        val now = FocusMemory.get(route)?.takeIf { it in keys } ?: GroupPaging.last.takeIf { it in keys }
        val to = GroupPaging.sectionJump(keys, now, if (b == io.github.zahakj.tandem.Button.R1) 1 else -1) ?: return@InterceptButtons true
        FocusMemory.remember(route, to)
        Nav.focusTick++
        true
    }
    when (layout) {
        "carousel" -> HomeCarousel(entries)
        "list" -> HomeList(entries)
        else -> HomeConsole(entries)
    }
}

private fun covers(games: List<Game>, n: Int = 3): List<File> = games.asSequence().mapNotNull { g -> Libraries.of(g)?.box(g) }.take(n).toList()

/** A home tile: a game tile for "continue", a folder-style tile for everything else. */
@Composable
private fun EntryTile(e: HomeEntry, modifier: Modifier, onFocus: () -> Unit) {
    val g = e.game
    if (g != null) {
        GameCard(g, modifier, onFocus = onFocus, onClick = e.open, titles = TitleSpot.HomeRow)
    } else {
        GroupCard(e.title, e.games, e.color, modifier, onFocus = onFocus, onClick = e.open)
    }
}

// --- Carousel -----------------------------------------------------------------------------------------------

/** One card in a coverflow. */
data class FlowItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val color: Color,
    val selected: Selected,
    val game: Game? = null,
    val games: List<Game> = emptyList(),
    val open: () -> Unit,
)

/**
 * A coverflow: the highlighted card sits big in the middle, its neighbours turn away and shrink to the sides.
 * All the 3D work happens in graphics layers that read the scroll position, so moving costs no recomposition.
 */
@Composable
fun Coverflow(
    routeKey: String, items: List<FlowItem>, cardWidth: Dp, cardHeight: Dp, modifier: Modifier = Modifier,
    /** 0..1: the centred card turning away about its upright axis, for a box turned round to its back (Carousel). */
    turn: androidx.compose.runtime.State<Float>? = null,
) {
    val start = remember(routeKey) { items.indexOfFirst { it.key == FocusMemory.get(routeKey) }.coerceAtLeast(0) }
    val state = rememberLazyListState(initialFirstVisibleItemIndex = start)
    val scope = rememberCoroutineScope()
    val night = Palette.Night.copy(alpha = 1f)
    val still = Motion.style == AnimationStyle.Off
    // A jump (L2 / R2, Surprise me) moves the remembered item; bring it to the middle so it can take the focus.
    androidx.compose.runtime.LaunchedEffect(Nav.focusTick) {
        val i = items.indexOfFirst { it.key == FocusMemory.get(routeKey) }
        if (i >= 0 && state.layoutInfo.visibleItemsInfo.none { it.index == i }) state.scrollToItem(i)
    }
    BoxWithConstraints(modifier) {
        val side = ((maxWidth - cardWidth) / 2).coerceAtLeast(0.dp)
        // Offsets in the list run from its start: in right to left that is the right, so the turn and pull flip.
        val sign = startSign
        LazyRow(
            Modifier.fillMaxSize().fadingEdges(state, horizontal = true, length = 48.dp).focusRow(),
            state = state,
            contentPadding = PaddingValues(horizontal = side, vertical = FocusRoom),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(items, key = { _, it -> it.key }) { i, item ->
                // Keep cover proportions: the card is its cover's shape (as wide as it can be in the slot), not the slot's.
                val ctx = LocalContext.current
                val kept = if (Store.settings.keepCoverRatio) item.game?.let { g -> CoverArts.of(ctx, g)?.let { CoverArts.shapeOf(it) } } else null
                val (itemWidth, itemHeight) = kept?.fit(cardWidth, cardHeight)?.let { it.width to it.height } ?: (cardWidth to cardHeight)
                val layer = Modifier.graphicsLayer {
                    val info = state.layoutInfo
                    val me = info.visibleItemsInfo.firstOrNull { it.index == i } ?: return@graphicsLayer
                    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                    val d = ((me.offset + me.size / 2f - center) / me.size).coerceIn(-3f, 3f)
                    val a = abs(d)
                    rotationY = (-d * 38f).coerceIn(-55f, 55f) * sign
                    val s = (1f - 0.14f * a).coerceAtLeast(0.66f)
                    scaleX = s; scaleY = s
                    translationX = -d * size.width * 0.14f * sign
                    // Opaque until the far edge: the cards beside the middle step back under a veil (below), never by
                    // letting the wallpaper through.
                    alpha = (1f - (a - 2f).coerceAtLeast(0f)).coerceIn(0f, 1f)
                    cameraDistance = 14f * density
                    // The centred card turns edge-on as its back turns in (drawn over it by the caller).
                    val t = turn?.value ?: 0f
                    if (t > 0f && a < 0.5f) {
                        rotationY += -180f * t.coerceAtMost(0.5f) * sign
                        if (t >= 0.5f) alpha = 0f
                    } else if (t > 0f && a < 1.6f) alpha *= 1f - t

                }
                val veil = Modifier.drawWithContent {
                    drawContent()
                    val info = state.layoutInfo
                    val me = info.visibleItemsInfo.firstOrNull { it.index == i } ?: return@drawWithContent
                    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                    val a = abs((me.offset + me.size / 2f - center) / me.size).coerceIn(0f, 3f)
                    if (a > 0.05f) drawRoundRect(
                        night, alpha = (a * 0.22f).coerceAtMost(0.5f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(Themes.live.corner.dp.toPx()),
                        topLeft = androidx.compose.ui.geometry.Offset((size.width - itemWidth.toPx()) / 2f, (size.height - itemHeight.toPx()) / 2f),
                        size = androidx.compose.ui.geometry.Size(itemWidth.toPx(), itemHeight.toPx()),
                    )
                }
                Box(layer.then(veil)) {
                    val focusMe = Modifier.size(itemWidth, itemHeight).remembersFocus(routeKey, item.key, i == start)
                    val onFocus = {
                        FocusMemory.remember(routeKey, item.key)
                        if (routeKey == Route.Home.key) GroupPaging.last = item.key
                        io.github.zahakj.tandem.Selection.current = item.selected
                        scope.launch { if (still) state.scrollToItem(i) else state.animateScrollToItem(i) }
                        Unit
                    }
                    val g = item.game
                    if (g != null) GameCard(g, focusMe, onFocus = onFocus, onClick = item.open, titles = TitleSpot.HomeRow, fill = true)
                    else GroupCard(item.title, item.games, item.color, focusMe, onFocus = onFocus, onClick = item.open)
                }
            }
        }
    }
}

/** The name and details of the centred card, under a coverflow. */
@Composable
internal fun FlowCaption(title: String, subtitle: String, color: Color) {
    AnimatedContent(title to subtitle, transitionSpec = { fadeIn(Motion.fade(200)) togetherWith fadeOut(Motion.fade(120)) }, label = "caption") { (t, s) ->
        Column(Modifier.fillMaxWidth().riseIn(t, 0, 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(t, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(s, style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1)
        }
    }
}

/**
 * The shoulders' strip over the home: its sections (Continue, Systems, Collections) with the one the highlight is in
 * lit (GroupStrip.kt); a tap on one goes to its first card.
 */
@Composable
private fun HomeStrip(entries: List<HomeEntry>, current: String?, modifier: Modifier) {
    val sections = remember(entries, Lang.revision.intValue) { homeSections(entries) }
    val at = current?.let { GroupPaging.section(it) }
    GroupStrip(sections, sections.firstOrNull { GroupPaging.section(it.key) == at }?.key, modifier, chips = 4) { key ->
        FocusMemory.remember(Route.Home.key, key)
        Nav.focusTick++
    }
}

@Composable
private fun HomeCarousel(entries: List<HomeEntry>) {
    val items = entries.map { e -> FlowItem(e.key, e.title, e.subtitle, e.color, e.selected, e.game, e.games, e.open) }
    val current = entries.firstOrNull { it.key == FocusMemory.get(Route.Home.key) } ?: entries.firstOrNull()
    val now = if (Store.settings.look.nowPlaying) nowPlaying() else null
    Column(Modifier.fillMaxSize()) {
        if (Store.settings.look.dockTop) DockBar()
        if (now != null) NowPlayingCard(now)
        Coverflow(Route.Home.key, items, 190.dp, 190.dp, Modifier.fillMaxWidth().weight(1f))
        // Read Selection so the caption follows focus.
        val sel = io.github.zahakj.tandem.Selection.current
        val shown = entries.firstOrNull { it.selected == sel } ?: current
        if (shown != null) FlowCaption(shown.title, shown.subtitle, shown.color)
        // The shoulders' strip: the sections under the cards (it steps aside for the Now playing card, which needs the room).
        if (now == null) HomeStrip(
            entries, entries.firstOrNull { it.selected == sel }?.key ?: GroupPaging.last ?: shown?.key,
            Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
        )
        Spacer(Modifier.height(10.dp))
        if (!Store.settings.look.dockTop) DockBar() else Spacer(Modifier.height(18.dp))
    }
}

// --- List ---------------------------------------------------------------------------------------------------

/** One row in a list layout: small art, a name, a line of details and a value on the right. */
@Composable
private fun ListRow(
    title: String, detail: String, value: String?, color: Color, modifier: Modifier,
    art: @Composable () -> Unit, onFocus: () -> Unit, onClick: () -> Unit,
) {
    FocusCard(modifier.fillMaxWidth().height(58.dp), glow = color, shape = RoundedCornerShape(16.dp), onFocus = onFocus, entry = true, onClick = onClick) {
        Row(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))) { art() }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(detail, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (value != null) Pill(value, color)
        }
    }
}

@Composable
private fun EntryArt(e: HomeEntry) {
    val g = e.game
    if (g != null) { GameArt(g); return }
    val cover = remember(e.key) { covers(e.games, 1).firstOrNull() }
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(e.color, e.color.copy(alpha = 0.4f)))), contentAlignment = Alignment.Center) {
        if (cover != null) AsyncImage(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(e.short.take(3), style = MaterialTheme.typography.labelLarge, color = Palette.OnAccent)
    }
}

@Composable
private fun HomeList(entries: List<HomeEntry>) {
    val route = Route.Home.key
    var focusedKey by remember { mutableStateOf(FocusMemory.get(route) ?: entries.firstOrNull()?.key) }
    val focused = entries.firstOrNull { it.key == focusedKey } ?: entries.firstOrNull()
    val listState = rememberLazyListState()
    // L1 / R1 move the remembered row (maybe one scrolled away): bring it into view so it can take the focus.
    val nowRow = if (Store.settings.look.nowPlaying && nowPlaying() != null) 1 else 0
    KeepInView(listState, Nav.focusTick.let { entries.indexOfFirst { it.key == FocusMemory.get(route) }.let { i -> if (i < 0) -1 else i + nowRow } })
    Row(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        LazyColumn(
            Modifier.weight(1.1f).fillMaxHeight().fadingEdges(listState),
            state = listState,
            contentPadding = PaddingValues(start = FocusRoomSide, end = FocusRoomSide, top = FocusRoom, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (Store.settings.look.nowPlaying) nowPlaying()?.let { r -> item("now") { NowPlayingCard(r) } }
            itemsIndexed(entries, key = { _, e -> e.key }) { i, e ->
                ListRow(
                    e.title, e.subtitle, e.short.takeIf { e.game == null && e.short.length > 1 }, e.color,
                    Modifier.remembersFocus(route, e.key, i == 0), art = { EntryArt(e) },
                    onFocus = { FocusMemory.remember(route, e.key); GroupPaging.last = e.key; focusedKey = e.key; io.github.zahakj.tandem.Selection.current = e.selected },
                    onClick = e.open,
                )
            }
            item("dock") { DockBar(inList = true) }
        }
        Spacer(Modifier.width(16.dp))
        Box(Modifier.weight(0.9f).fillMaxHeight().padding(top = FocusRoom, bottom = 22.dp, end = 8.dp).clip(RoundedCornerShape(24.dp))) {
            if (focused != null) EntryPreview(focused)
            // Where L1 and R1 go, over the preview of the row they move from.
            HomeStrip(entries, focused?.key, Modifier.align(Alignment.TopCenter).padding(top = 12.dp, start = 12.dp, end = 12.dp).darkChip().padding(horizontal = 6.dp, vertical = 4.dp))
        }
    }
}

/** A big preview of a home entry: its art, a fan of covers and its name. */
@Composable
private fun EntryPreview(e: HomeEntry) {
    AnimatedContent(e, transitionSpec = { fadeIn(Motion.fade(260)) togetherWith fadeOut(Motion.fade(160)) }, label = "preview") { entry ->
        Box(Modifier.fillMaxSize().background(Palette.Card.copy(alpha = 0.7f))) {
            if (entry.hero != null) KenBurns(entry.hero, Modifier.fillMaxSize().fadeMask(0.25f to 1f, 1f to 0f), moving = Store.settings.look.kenBurns)
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(18.dp)) {
                if (entry.game == null) CoverFan(remember(entry.key) { covers(entry.games) }, spread = 1.2f, modifier = Modifier.fillMaxWidth().height(110.dp).riseIn(entry.key).floating(entry.key.hashCode(), bob = 4.dp))
                Spacer(Modifier.height(10.dp))
                Text(entry.title, Modifier.riseIn(entry.key, 1, 14.dp), style = MaterialTheme.typography.headlineSmall.forNames(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(entry.subtitle, style = MaterialTheme.typography.titleSmall, color = entry.color, maxLines = 1)
            }
        }
    }
}

// --- Console ------------------------------------------------------------------------------------------------

/**
 * Console home: a dashboard with one strong focal point. Tabs along the top name the home's sections (Continue,
 * Systems, Collections; L1 / R1 step through them, as tabs do). Under them the highlighted thing speaks: its key art
 * fills the screen behind, its name (or the game's logo) stands large over a line of facts, its story in a card beside them (its own
 * line, Continue · its system, rides beside the tabs). Along the bottom runs one row, the current section's, every tile the same size (only the
 * highlighted one grows): on Continue the last games played, then the systems and the collections. Left / Right
 * past either end of a row carry on into the next section, so the D-pad alone reaches everything.
 *
 * Cheap: the row is one LazyRow, the backdrop one picture cross-fading once the highlight rests, the words a cross-fade.
 */
@Composable
private fun HomeConsole(entries: List<HomeEntry>) {
    val route = Route.Home.key
    var focusedKey by remember { mutableStateOf(FocusMemory.get(route)?.takeIf { k -> entries.any { it.key == k } } ?: entries.firstOrNull()?.key) }
    // L1 / R1 (HomeLayout) and a tab tap move the remembered entry and tick: follow it to its section. Moving along a
    // row stays in its section, so the section is derived: the home recomposes when it changes, not on every step.
    val remembered = Nav.focusTick.let { FocusMemory.get(route) }
    val section by remember(entries, remembered) {
        androidx.compose.runtime.derivedStateOf { GroupPaging.section(entries.firstOrNull { it.key == remembered }?.key ?: focusedKey ?: "") }
    }
    val sections = remember(entries, Lang.revision.intValue) { homeSections(entries) }
    val row = remember(entries, section) { entries.filter { GroupPaging.section(it.key) == section && !it.key.startsWith("empty:") }.ifEmpty { entries } }
    // What the words and the backdrop show: the highlight once it rests, so skimming the row loads no art. Watched in
    // an effect, so a step along the row recomposes none of this.
    var rested by remember { mutableStateOf(entries.firstOrNull { it.key == focusedKey } ?: entries.firstOrNull()) }
    LaunchedEffect(entries) {
        androidx.compose.runtime.snapshotFlow { entries.firstOrNull { it.key == focusedKey } ?: entries.firstOrNull() }
            .distinctUntilChangedBy { it?.key to it?.hero }
            .collectLatest { f -> if (rested != null && (rested?.key != f?.key || rested?.hero != f?.hero)) delay(140); rested = f }
    }
    // The rested entry as the entries have it now: a language change rebuilds their words (Continue · its system).
    val shown = rested?.let { r -> entries.firstOrNull { it.key == r.key && it.hero == r.hero } ?: r }

    Box(Modifier.fillMaxSize()) {
        shown?.let { ConsoleBackdrop(it) }
        Column(Modifier.fillMaxSize()) {
            if (Store.settings.look.dockTop) DockBar()
            ConsoleTabs(
                sections, sections.firstOrNull { GroupPaging.section(it.key) == section }?.key, Modifier.padding(start = 26.dp, end = 26.dp, top = 6.dp),
                // The highlighted game's system rides on the tabs' line, leaving its room to the logo: its system alone,
                // since the tab beside it already says Continue (and the hero says Playing now for a running game).
                shown?.let { e -> e.game?.let { g -> g.platform.name to e.color } },
                live = liveTab(sections, entries),
                kickerLive = runningOf(shown?.game) != null,
            )
            // The focal words take the room between the tabs and the row, sized to it: the row and the dock always fit.
            ConsoleWordsRoom(Modifier.weight(1f)) { room -> shown?.let { ConsoleWords(it, Modifier.fillMaxWidth(), room) } }
            val sign = startSign.toInt()
            AnimatedContent(
                section, label = "console-row",
                transitionSpec = {
                    val dir = (if (targetState > initialState) 1 else -1) * sign
                    if (Motion.style == AnimationStyle.Off || Store.settings.reduceMotion) fadeIn(Motion.fade(120)) togetherWith fadeOut(Motion.fade(90))
                    else (androidx.compose.animation.slideInHorizontally(Motion.move()) { it / 4 * dir } + fadeIn(Motion.fade(200))) togetherWith
                        (androidx.compose.animation.slideOutHorizontally(Motion.move()) { -it / 4 * dir } + fadeOut(Motion.fade(120)))
                },
            ) { s ->
                val items = if (s == section) row else entries.filter { GroupPaging.section(it.key) == s }
                ConsoleRow(items, entries, route) { e ->
                    FocusMemory.remember(route, e.key); GroupPaging.last = e.key; focusedKey = e.key
                    // The other screen's details follow once a held D-pad rests (Selection.follow), as on every layout.
                    io.github.zahakj.tandem.Selection.follow { io.github.zahakj.tandem.Selection.current = e.selected }
                }
            }
            if (!Store.settings.look.dockTop) DockBar() else Spacer(Modifier.height(20.dp))
        }
    }
}

/**
 * The tabs: the home's sections, the current one lit in its colour and underlined, L1 and R1 either side. [live]: the
 * tab whose row leads with a game running now, which carries its pulse (seen from any tab); [kickerLive]: the kicker is
 * that game's, so its dot pulses too.
 */
@Composable
internal fun ConsoleTabs(sections: List<StripGroup>, current: String?, modifier: Modifier, kicker: Pair<String, Color>? = null, live: String? = null, kickerLive: Boolean = false) {
    if (sections.size < 2 && kicker == null) { Spacer(modifier.height(30.dp)); return }
    // Over bright art a band from the top edge deepens behind the tabs and the kicker (ArtSpot), and their shadows grow.
    val spot = rememberArtSpot()
    Row(modifier.height(34.dp).artScrim(spot, ArtScrim.Top), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      ProvideArtNeed(spot) {
        Box(Modifier.awayWhileTrying()) { ButtonHint("L1", "", Palette.Lavender) }
        for (s in sections) {
            val on = s.key == current
            val lit by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, Motion.soft(), label = "console-tab")
            Column(
                Modifier.swallowTaps { FocusMemory.remember(Route.Home.key, s.key); Nav.focusTick++ },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        s.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (on) androidx.compose.ui.text.font.FontWeight.ExtraBold else androidx.compose.ui.text.font.FontWeight.SemiBold).overArt(),
                        color = androidx.compose.ui.graphics.lerp(Palette.Text.copy(alpha = 0.62f), Palette.Text, lit), maxLines = 1,
                    )
                    if (s.key == live) {
                        Spacer(Modifier.width(7.dp))
                        LiveDot(size = 8.dp)
                    }
                }
                Box(Modifier.padding(top = 3.dp).height(3.dp).width(28.dp).graphicsLayer { scaleX = lit; alpha = lit }.clip(CircleShape).background(s.color))
            }
        }
        Box(Modifier.awayWhileTrying()) { ButtonHint("R1", "", Palette.Lavender) }
        // In the theme's text colour on a dot of the game's: a coloured word vanished on bright key art (seen on a Duo).
        if (kicker != null) {
            if (kickerLive) LiveDot(Modifier.padding(start = 10.dp), size = 8.dp) else Box(Modifier.padding(start = 10.dp).size(8.dp).clip(CircleShape).background(kicker.second))
            Text(
                kicker.first, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge.overArt(),
                color = Palette.Text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
      }
    }
}

/** The highlighted thing's key art behind everything, up under the top bar, quiet where the words sit and at the bottom. */
@Composable
internal fun ConsoleBackdrop(e: HomeEntry) {
    // Quietest where the words sit: the start side (the right in right to left).
    val rtl = isRtl
    val under = Modifier.fillMaxSize().layout { m, c ->
        val extra = TopBarHeight.roundToPx()
        val p = m.measure(androidx.compose.ui.unit.Constraints.fixed(c.maxWidth, c.maxHeight + extra))
        layout(c.maxWidth, c.maxHeight) { p.place(0, -extra) }
    }
    AnimatedContent(e, under, contentKey = { it.key to it.hero }, transitionSpec = { fadeIn(Motion.fade(450)) togetherWith fadeOut(Motion.fade(300)) }, label = "console-bg") { entry ->
        val hero = entry.hero
        // The art takes the whole screen on the theme's night, opaque: it never mixes with the wallpaper, and it fades
        // into the night towards the words and the row (no band, the night is the art's own ground). A thing with no
        // art leaves the wallpaper be.
        Box(Modifier.fillMaxSize().then(if (hero != null) Modifier.background(Palette.Night.copy(alpha = 1f)) else Modifier)) {
            if (hero != null) Box(Modifier.fillMaxSize().fadeMask(listOf(0f to 0.7f, 0.14f to 1f, 0.5f to 0.92f, 0.8f to 0.4f, 1f to 0.18f), if (rtl) listOf(0f to 1f, 0.45f to 1f, 1f to 0.5f) else listOf(0f to 0.5f, 0.55f to 1f))) {
                KenBurns(hero, Modifier.fillMaxSize(), moving = Store.settings.look.kenBurns)
            }
        }
    }
}

/**
 * The room for [ConsoleWords] between the tabs and the row: over bright art a soft scrim of the art's own dark colour
 * gathers behind the logo and facts (the start side, low), as deep as the art there needs (ArtSpot).
 */
@Composable
internal fun ConsoleWordsRoom(modifier: Modifier, content: @Composable (Dp) -> Unit) {
    val spot = rememberArtSpot(ConsoleWordsRegion)
    BoxWithConstraints(modifier.fillMaxWidth().padding(start = 30.dp, end = 30.dp).artScrim(spot, ArtScrim.Soft), contentAlignment = Alignment.BottomStart) {
        val room = maxHeight
        ProvideArtNeed(spot) { content(room) }
    }
}

/** Where the logo and facts sit in [ConsoleWordsRoom]: the start 62 %, the lower part. */
private val ConsoleWordsRegion = androidx.compose.ui.geometry.Rect(0f, 0.3f, 0.62f, 1f)

/**
 * The focal words: the logo or the name and a line of facts (the game's own line rides on the tabs). No story: Console
 * stays clean, the games, the dock and the name, and the details screen or the Read button tells it.
 */
@Composable
internal fun ConsoleWords(e: HomeEntry, modifier: Modifier, room: Dp) {
    // The facts line and the gaps take about 32 dp; the logo gets the rest (36 to 120 dp).
    val logoMax = (room.value - 32f).toInt().coerceIn(36, 120)
    AnimatedContent(e, modifier, contentKey = { it.key }, transitionSpec = { fadeIn(Motion.fade(220)) togetherWith fadeOut(Motion.fade(120)) }, label = "console-words") { entry ->
        val g = entry.game
        val live = runningOf(g)
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.fillMaxWidth(0.62f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (g != null && live != null) {
                    // A game running now: its live line and what A and Y do take the facts' and the story's room.
                    HeroLogo(g, Modifier.riseIn(entry.key, 1, 14.dp).widthIn(max = 440.dp), maxHeight = (room.value - 92f).toInt().coerceIn(36, 120), textColor = Palette.Text, start = true)
                    LiveLine(live, Modifier.riseIn(entry.key, 2, 12.dp))
                    Spacer(Modifier.height(2.dp))
                    LiveActions(live, Modifier.riseIn(entry.key, 3, 12.dp))
                } else if (g != null) {
                    HeroLogo(g, Modifier.riseIn(entry.key, 1, 14.dp).widthIn(max = 440.dp), maxHeight = logoMax, textColor = Palette.Text, start = true)
                    val m = g.meta
                    val facts = listOfNotNull(m.year?.toString(), m.developer?.trim()?.ifEmpty { null }, m.genres.firstOrNull()?.let { io.github.zahakj.tandem.Collections.tidyGenre(it) })
                        .plus(listOfNotNull(m.playSeconds.takeIf { it >= 60 }?.let { formatPlayTime(it) }, m.lastPlayed.takeIf { it > 0 }?.let { playedAgo(it) }))
                    if (facts.isNotEmpty()) Text(facts.joinParts(), Modifier.riseIn(entry.key, 2, 12.dp), style = MaterialTheme.typography.titleSmall.overArt(), color = Palette.Text.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                } else {
                    Text(entry.title, Modifier.riseIn(entry.key, 1, 14.dp), style = MaterialTheme.typography.displaySmall.forNames().overArt(), color = Palette.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(entry.subtitle, Modifier.riseIn(entry.key, 2, 12.dp), style = MaterialTheme.typography.titleSmall.overArt(), color = Palette.Text.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

/** "● PLAYING NOW · 42:13 this session · Peanuts+" over the art: the dot pulses, the time counts. */
@Composable
private fun LiveLine(r: io.github.zahakj.tandem.RunningGame, modifier: Modifier) {
    val clock = rememberRunClock(r)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        LiveDot(size = 10.dp)
        Spacer(Modifier.width(9.dp))
        // In the theme's text colour beside the mint dot: a coloured word can vanish on bright key art.
        Text(
            Tx.s(R.string.home_live_now).uppercase(Lang.locale), style = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold).overArt(),
            color = Palette.Text, maxLines = 1,
        )
        val rest = listOfNotNull(clock?.let { Tx.s(R.string.home_resume_session, it) }, r.appName)
        Text(
            " · " + rest.joinParts(), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleSmall.overArt(),
            color = Palette.Text.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * What A and Y do for the game running now, in the hero rather than on a card of their own: A resumes it, Y closes it
 * (asked in the hint itself, CloseHint). On a dark chip like the Resume page's; each hint taps as its button.
 */
@Composable
private fun LiveActions(r: io.github.zahakj.tandem.RunningGame, modifier: Modifier) {
    Row(
        modifier.darkChip().padding(start = 14.dp, end = 6.dp, top = 3.dp, bottom = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        ButtonHint("A", Tx.s(R.string.home_resume_hint_resume), Palette.Mint)
        CloseHint(r)
    }
}

/**
 * One section's row. Every tile is the same
 * square (covers fill it by the cover rule), so the row is even. Left / Right past an end go on to the next section.
 */
@Composable
internal fun ConsoleRow(items: List<HomeEntry>, all: List<HomeEntry>, route: String, onFocus: (HomeEntry) -> Unit) {
    val state = rememberLazyListState()
    val start = items.indexOfFirst { it.key == FocusMemory.get(route) }.coerceAtLeast(0)
    LaunchedEffect(items.firstOrNull()?.key) { if (start > 0) state.scrollToItem(start) }
    KeepInView(state, Nav.focusTick.let { items.indexOfFirst { it.key == FocusMemory.get(route) } })
    val keys = all.map { it.key }
    LazyRow(
        Modifier.fillMaxWidth().fadingEdges(state, horizontal = true).focusRow()
            .onPreviewKeyEvent { k ->
                if (k.type != androidx.compose.ui.input.key.KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val step = k.sideStep()
                val at = items.indexOfFirst { it.key == FocusMemory.get(route) }
                if (step == 0 || at < 0) return@onPreviewKeyEvent false
                if ((step > 0 && at == items.lastIndex) || (step < 0 && at == 0)) {
                    val to = GroupPaging.sectionJump(keys, items[at].key, step) ?: return@onPreviewKeyEvent false
                    // Going back lands on the end of the section before, going on on the start of the next.
                    val target = if (step < 0) all.lastOrNull { GroupPaging.section(it.key) == GroupPaging.section(to) }?.key ?: to else to
                    FocusMemory.remember(route, target); Nav.focusTick++
                    true
                } else false
            },
        state = state,
        contentPadding = PaddingValues(start = 30.dp, end = 30.dp, top = FocusRoom, bottom = FocusRoom - 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        itemsIndexed(items, key = { _, e -> e.key }) { i, e ->
            val focusMe = Modifier.remembersFocus(route, e.key, i == 0)
            val g = e.game
            // Every tile the same size: only the highlighted one grows (FocusCard). No lift of its own on top: a card
            // standing higher than its neighbours made them "below" it, so Down slid along the row instead of reaching
            // the dock.
            val live = runningOf(g)
            // A game running now says so on its card; its long press opens its options, since Y there closes it.
            if (g != null && live != null) GameCard(
                g, focusMe.size(116.dp), onFocus = { onFocus(e) }, onClick = e.open, titles = TitleSpot.HomeRow,
                onLongPress = { Nav.openMenu(g) },
                badge = { LiveBadge(live, Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp), compact = true) },
            )
            else if (g != null) GameCard(g, focusMe.size(116.dp), onFocus = { onFocus(e) }, onClick = e.open, titles = TitleSpot.HomeRow)
            else GroupCard(e.title, e.games, e.color, focusMe.size(116.dp), onFocus = { onFocus(e) }, onClick = e.open, subtitle = e.subtitle)
        }
    }
}

// --- Game views ---------------------------------------------------------------------------------------------

/** A system or collection as a list: compact rows on the left, the highlighted game's art and story on the right. */
@Composable
fun GameListView(routeKey: String, folders: List<GroupItem>, games: List<Game>) {
    val ctx = LocalContext.current
    var focusedGame by remember { mutableStateOf<Game?>(games.firstOrNull { it.key == FocusMemory.get(routeKey) } ?: games.firstOrNull()) }
    val start = remember(routeKey) { (folders.map { it.key } + games.map { it.key }).indexOf(FocusMemory.get(routeKey)).coerceAtLeast(0) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = start)
    // A jump (L2 / R2, Surprise me) moves the remembered item; bring it into view so it can take the focus.
    val jumpKeys = remember(folders, games) { folders.map { it.key } + games.map { it.key } }
    KeepInView(listState, Nav.focusTick.let { jumpKeys.indexOf(FocusMemory.get(routeKey)) })
    Row(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        LazyColumn(
            Modifier.weight(1.15f).fillMaxHeight().fadingEdges(listState),
            state = listState,
            contentPadding = PaddingValues(start = FocusRoomSide, end = FocusRoomSide, top = FocusRoom, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(folders, key = { _, f -> f.key }, contentType = { _, _ -> "folder" }) { i, f ->
                val cover = remember(f.key) { covers(f.games, 1).firstOrNull() }
                ListRow(
                    f.title, f.subtitle, "${f.games.size}", f.color, Modifier.remembersFocus(routeKey, f.key, i == 0),
                    art = {
                        Box(Modifier.fillMaxSize().background(f.color.copy(alpha = 0.6f))) {
                            if (cover != null) AsyncImage(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    },
                    onFocus = { FocusMemory.remember(routeKey, f.key); focusedGame = null; io.github.zahakj.tandem.Selection.current = Selected.Group(f.title, f.subtitle, f.games, f.color, f.target) },
                    onClick = { openFolder(f.route) },
                )
            }
            itemsIndexed(games, key = { _, g -> g.key }, contentType = { _, _ -> "game" }) { i, g ->
                val m = g.meta
                val detail = listOfNotNull(g.platform.shortName, m.year?.toString(), m.genres.firstOrNull(), m.developer).joinParts()
                ListRow(
                    g.title + if (m.favorite) "  ♥" else "", detail,
                    if (m.playSeconds > 0) formatPlayTime(m.playSeconds) else null, Palette.forName(g.platform.id),
                    Modifier.remembersFocus(routeKey, g.key, folders.isEmpty() && i == 0),
                    art = { GameArt(g) },
                    onFocus = { FocusMemory.remember(routeKey, g.key); focusedGame = g; io.github.zahakj.tandem.Selection.current = Selected.GameItem(g) },
                    onClick = { Launcher.launch(ctx, g) },
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Box(Modifier.weight(0.85f).fillMaxHeight().padding(top = FocusRoom, bottom = 22.dp, end = 8.dp).clip(RoundedCornerShape(24.dp)).background(Palette.Card.copy(alpha = 0.7f))) {
            val g = focusedGame
            if (g != null) {
                AnimatedContent(g, transitionSpec = { fadeIn(Motion.fade(240)) togetherWith fadeOut(Motion.fade(140)) }, label = "list-preview") { game ->
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxWidth().weight(0.55f)) {
                            HeroArt(game, Modifier.fillMaxSize().heroFade())
                        }
                        Column(Modifier.fillMaxWidth().weight(0.45f).padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Text(game.title, style = MaterialTheme.typography.titleLarge.forNames(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            storyLine(game.meta.description)?.let {
                                Spacer(Modifier.height(4.dp))
                                ClippedStory(
                                    it, MaterialTheme.typography.bodyMedium.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content), Palette.Muted,
                                    Modifier.weight(1f, fill = false), game = game, lines = 4,
                                )
                            }
                        }
                    }
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Pip(90.dp) }
            }
        }
    }
}

/** A system or collection as a coverflow of box art. */
@Composable
fun GameCarouselView(routeKey: String, folders: List<GroupItem>, games: List<Game>) {
    val ctx = LocalContext.current
    val items = remember(folders, games, Lang.revision.intValue) {
        folders.map { f ->
            FlowItem(f.key, f.title, Tx.p(if (f.hidden) R.plurals.home_games_count_hidden else R.plurals.home_games_count, f.games.size), f.color, Selected.Group(f.title, f.subtitle, f.games, f.color, f.target), games = f.games) { openFolder(f.route) }
        } + games.map { g ->
            val m = g.meta
            FlowItem(
                g.key, g.title, listOfNotNull(g.platform.shortName, m.year?.toString(), m.genres.firstOrNull()).joinParts(),
                Palette.forName(g.platform.id), Selected.GameItem(g), game = g,
            ) { Launcher.launch(ctx, g) }
        }
    }
    val portrait = Store.settings.look.cardShape == "portrait"
    Column(Modifier.fillMaxSize()) {
        Coverflow(routeKey, items, if (portrait) 150.dp else 200.dp, if (portrait) 214.dp else 200.dp, Modifier.fillMaxWidth().weight(1f))
        val sel = io.github.zahakj.tandem.Selection.current
        val shown = items.firstOrNull { it.selected == sel } ?: items.firstOrNull()
        if (shown != null) FlowCaption(shown.title, shown.subtitle, shown.color)
        Spacer(Modifier.height(24.dp))
    }
}

// --- Dock ---------------------------------------------------------------------------------------------------

/** The dock's icon shape from Appearance. */
val dockIconShape: Shape
    get() = dockShapeOf(Store.settings.look.dockIconShape)

val DockStyles: List<Pair<String, String>>
    get() = listOf(
        "bar" to Tx.s(R.string.home_dock_style_bar), "shelf" to Tx.s(R.string.home_dock_style_shelf), "minimal" to Tx.s(R.string.home_dock_style_minimal),
    )

/** The room between the dock's ground and its apps' boxes, all round. */
private val DockInset = 8.dp

/**
 * The apps dock for the grid, carousel, list and console layouts. Styled from Appearance: a floating bar, a
 * full-width shelf, or bare icons; with or without a background; and optionally hidden until you move into it.
 */
@Composable
fun DockBar(inList: Boolean = false) {
    val ctx = LocalContext.current
    if (!HomeStore.settings.showDock) return
    val look = Store.settings.look
    val resumes = (ctx as? MainActivity)?.resumeCount?.intValue ?: 0
    // Eight apps plus All apps fill the top screen; more would run off its edge.
    val dock = remember(HomeStore.settings.dock, resumes, look.dockCount) { Dock.pinned(ctx).take(look.dockCount.coerceIn(1, 8)) }
    PrefetchAppLooks(dock)
    val route = Route.Home.key
    var inside by remember { mutableStateOf(false) }
    val hidden = look.dockAutoHide && !inside && !inList
    val iconSize by animateDpAsState(if (hidden) 22.dp else 44.dp, Motion.move(), label = "dock-size")
    val labels = look.dockStyle != "minimal" && !hidden
    val background = look.dockBackground && look.dockStyle != "minimal"
    // Concentric with the apps' own tinted boxes (16 dp corners, DockInset in from the edge): a pill's round ends cut
    // through the first and last app's box.
    val shape = RoundedCornerShape(16.dp + DockInset)
    Box(
        Modifier.fillMaxWidth().padding(horizontal = if (inList) 0.dp else 22.dp, vertical = 8.dp),
        contentAlignment = if (look.dockStyle == "shelf" || inList) Alignment.CenterStart else Alignment.Center,
    ) {
        Row(
            Modifier
                .then(if (look.dockStyle == "shelf" || inList) Modifier.fillMaxWidth() else Modifier)
                // A background in the dock's shape, not a clip: a highlighted app grows, lifts and glows past the
                // bar's edge, and a clip would cut that off.
                .then(if (background) Modifier.background(Palette.Card.copy(alpha = if (look.material == "outlined") 0.35f else 0.72f), shape) else Modifier)
                .onFocusChanged { inside = it.hasFocus }
                .focusRow()
                .graphicsLayer { alpha = if (hidden) 0.55f else 1f }
                .padding(DockInset),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            dock.forEach { pkg ->
                FocusCard(
                    Modifier.remembersFocus(route, "app:$pkg", false).onFocusChanged { if (!it.isFocused && Panels.focusedApp == pkg) Panels.focusedApp = null },
                    glow = Palette.Sky, shape = RoundedCornerShape(16.dp),
                    onFocus = { FocusMemory.remember(route, "app:$pkg"); Panels.focusedApp = pkg; io.github.zahakj.tandem.Selection.current = Selected.App(pkg) },
                    entry = true,
                    onClick = { Dock.open(ctx, pkg) },
                ) {
                    Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        AppIcon(pkg, Modifier.size(iconSize).clip(dockIconShape))
                        AnimatedVisibility(labels) {
                            Text(
                                io.github.zahakj.tandem.RunningGames.appLabel(ctx, pkg), Modifier.width(60.dp).padding(top = 3.dp),
                                style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
            FocusCard(
                Modifier.remembersFocus(route, "app:*", false), glow = Palette.Sky, shape = RoundedCornerShape(16.dp),
                onFocus = { FocusMemory.remember(route, "app:*"); Panels.focusedApp = null; io.github.zahakj.tandem.Selection.current = Selected.App(Dock.ALL_APPS) },
                onClick = { Panels.openApps() },
            ) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(iconSize).clip(dockIconShape).background(Palette.Sky.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                        GlyphIcon(Glyph.Grid, Palette.Sky, Modifier.padding(iconSize * 0.2f))
                    }
                    AnimatedVisibility(labels) {
                        Text(Tx.s(R.string.home_dock_all_apps), Modifier.width(60.dp).padding(top = 3.dp), style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** The sections of a home made of [entries], in their order, each keyed by its first entry (for [GroupStrip]). */
internal fun homeSections(entries: List<HomeEntry>): List<StripGroup> = entries.filter { !it.key.startsWith("empty:") }
    .distinctBy { GroupPaging.section(it.key) }
    .map { StripGroup(it.key, sectionName(GroupPaging.section(it.key)), sectionColor(GroupPaging.section(it.key))) }

internal fun sectionName(section: Int): String = Tx.s(
    when (section) {
        GroupPaging.CONTINUE -> R.string.look_home_rows_continue
        GroupPaging.SYSTEMS -> R.string.look_home_rows_systems
        GroupPaging.COLLECTIONS -> R.string.look_home_rows_collections
        else -> R.string.home_spotlight_apps
    },
)

internal fun sectionColor(section: Int): Color = when (section) {
    GroupPaging.CONTINUE -> Palette.Mint
    GroupPaging.SYSTEMS -> Palette.Lavender
    GroupPaging.COLLECTIONS -> Palette.Peach
    else -> Palette.Sky
}

/**
 * The Console's entries: the home's, with its one Continue card opened out into the library as a console home has it
 * (the one running first, then by last played, never-played games after; Look.consoleRecent caps it, all by default),
 * so the Continue tab is a row of games to pick up, led by the latest. The row is lazy: only the cards on screen compose.
 */
@Composable
private fun consoleEntries(base: List<HomeEntry>): List<HomeEntry> {
    val ctx = LocalContext.current
    val lead = base.firstOrNull { it.key == CONTINUE_ENTRY } ?: return base
    val recent = io.github.zahakj.tandem.Collections.byLastPlayed()
    val limit = Store.settings.look.consoleRecent
    return remember(base, recent, limit, Lang.revision.intValue) {
        val first = lead.game
        val games = (listOfNotNull(first) + recent).distinctBy { it.key }.filter { io.github.zahakj.tandem.Privacy.canShow(it) }
            .let { if (limit > 0) it.take(limit) else it }
        val opened = games.mapIndexed { i, g ->
            val lib = Libraries.of(g)
            if (i == 0) lead.copy(key = "c:${g.key}")
            else HomeEntry(
                "c:${g.key}", g.title, g.platform.name, "▶", Palette.Mint, listOf(g), lib?.keyArt(g),
                Selected.GameItem(g), game = g,
            ) { Launcher.launch(ctx, g) }
        }
        base.flatMap { if (it.key == CONTINUE_ENTRY) opened else listOf(it) }
    }
}
