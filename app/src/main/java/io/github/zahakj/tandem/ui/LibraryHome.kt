package io.github.zahakj.tandem.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Collections
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Launcher
import io.github.zahakj.tandem.Library
import io.github.zahakj.tandem.PlatformLibrary
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.SearchFilter
import io.github.zahakj.tandem.data.SortOrder
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/*
 * Library, the power view (the "list" layout): every game in one fast list with the tools to cut it down. The filter
 * chips over it (system, genre, decade, rating, status, played, favourites) are search's own, so a filter set here is
 * set there too; L1 / R1 change the order (name, recent, most played, year, rating, recently added, system) and the
 * value at each row's end follows it; L2 / R2 jump by letter; X types to find a game in what is shown and A on a
 * result lands on it here. The highlighted game's art, facts, story and play stats fill the pane beside the list.
 */

private const val LIB = "lib:"

/** The Library home. Composed by [HomeLayout] when there are games. */
@Composable
internal fun LibraryHome(libs: List<PlatformLibrary>) {
    val ctx = LocalContext.current
    val route = Route.Home.key
    val all = remember(libs, Store.meta, io.github.zahakj.tandem.Privacy.view) { Collections.visibleGames() }
    val views = remember(all) { val tidied = HashMap<String, String>(); all.map { it to Collections.filterView(it, tidied) } }
    val filter = SearchState.filter
    val sort = Store.settings.sort
    val kept = remember(views, filter) {
        // With no filter set, search shows nothing (it waits for letters); the Library shows everything.
        if (!filter.active) views.map { it.first }
        else SearchFilter.results(views, "", filter, Int.MAX_VALUE, { "" }, { it.second }).first.map { it.first }
    }
    val shown = remember(kept, sort) { Library.sorted(kept, sort) }
    val latestKept = rememberUpdatedState(kept)
    val keys = remember(shown) { shown.map { LIB + it.key } }
    // Read only where it is needed (the pane, the shoulders), so a step down the list recomposes neither the list nor its
    // header.
    val focusedKey = remember { mutableStateOf(FocusMemory.get(route)?.takeIf { it in keys } ?: keys.firstOrNull()) }
    fun focused(): Game? = shown.firstOrNull { LIB + it.key == focusedKey.value } ?: shown.firstOrNull()
    val state = rememberLazyListState()
    KeepInView(state, Nav.focusTick.let { keys.indexOf(FocusMemory.get(route)) })
    val latest = rememberUpdatedState(shown)
    // A new order shows from its top: the list kept its place on the highlighted game (lazy lists hold on to the
    // first item by key, and the highlight kept it in view), so after L1 / R1 the rows around it looked unchanged.
    val top = remember { booleanArrayOf(false) }
    LaunchedEffect(shown) { if (top[0]) { top[0] = false; state.scrollToItem(0) } }

    fun land(g: Game) { FocusMemory.remember(route, LIB + g.key); Nav.focusTick++ }
    InterceptButtons(true) { b ->
        val free = Nav.route == Route.Home && !Nav.overlayOpen && FolderPopup.route == null && Layers.top == null
        if (!free || !GroupPaging.free) return@InterceptButtons false
        val list = latest.value
        when (b) {
            // L1 / R1: the order before or after, shown from its top (LibrarySort).
            Button.L1, Button.R1 -> {
                val n = SortOrder.entries.size
                val next = SortOrder.entries[Math.floorMod(Store.settings.sort.ordinal + if (b == Button.R1) 1 else -1, n)]
                val order = Library.sorted(latestKept.value, next).map { it.key }
                Store.updateSettings { it.copy(sort = next) }
                Sounds.page()
                LibrarySort.landing(order, focused()?.key, LibrarySort.rowsShown(state.layoutInfo))?.let { k ->
                    top[0] = true
                    FocusMemory.remember(route, LIB + k); Nav.focusTick++
                }
                true
            }
            // L2 / R2: the letter before or after (by name), else a page.
            Button.L2, Button.R2 -> {
                if (list.isEmpty()) return@InterceptButtons false
                val at = list.indexOfFirst { LIB + it.key == FocusMemory.get(route) }.coerceAtLeast(0)
                val to = if (Store.settings.sort == SortOrder.Name) StageLayout.letterJump(list.map { it.title }, at, if (b == Button.R2) 1 else -1, page = 10)
                else (at + if (b == Button.R2) 10 else -10).coerceIn(0, list.lastIndex)
                list.getOrNull(to)?.let(::land)
                Sounds.move()
                true
            }
            // X: find a game among those shown; A on a result lands on it here.
            Button.X -> {
                if (Store.settings.look.xButton == "swap" || list.isEmpty()) return@InterceptButtons false
                SearchState.find(Tx.s(R.string.home_layout_list), list) { g -> land(g) }
                true
            }
            else -> false
        }
    }

    Row(Modifier.fillMaxSize().padding(start = 14.dp, end = 14.dp)) {
        Column(Modifier.weight(1.2f).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth().padding(start = FocusRoomSide, end = FocusRoomSide, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Tx.p(if (filter.active) R.plurals.home_library_count_of else R.plurals.home_library_count, all.size, all.size, shown.size, all.size),
                    Modifier.weight(1f), style = MaterialTheme.typography.titleSmall.overArt(), color = Palette.Text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                ButtonHint("L1", "", Palette.Lavender)
                Spacer(Modifier.width(4.dp))
                Text(sort.label, style = MaterialTheme.typography.labelLarge.overArt(), color = Palette.Text, maxLines = 1)
                Spacer(Modifier.width(4.dp))
                ButtonHint("R1", "", Palette.Lavender)
            }
            // Search's own filter chips: a filter set here is set in search too.
            // The chips take the highlight only once Up has reached them: the list has it first.
            SearchFilterRow(all, SearchState.inFilters)
            if (shown.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    EmptyNote(Tx.s(R.string.menus_search_filter_none), Tx.s(R.string.menus_search_filter_clear), Modifier.takesFocus(route, "lib:clear", true)) { SearchFilters.clear() }
                }
            } else LazyColumn(
                Modifier.fillMaxWidth().weight(1f).fadingEdges(state),
                state = state,
                contentPadding = PaddingValues(start = FocusRoomSide, end = FocusRoomSide, top = 10.dp, bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(shown, key = { _, g -> g.key }) { i, g ->
                    LibraryRow(
                        g, sort, Modifier.remembersFocus(route, LIB + g.key, i == 0),
                        onFocus = {
                            FocusMemory.remember(route, LIB + g.key); focusedKey.value = LIB + g.key
                            SearchState.inResults = true
                            Selection.follow { Selection.current = Selected.GameItem(g) }
                        },
                    ) { Launcher.launch(ctx, g) }
                }
                item("dock") { DockBar(inList = true) }
            }
        }
        Spacer(Modifier.width(14.dp))
        Box(Modifier.weight(1f).fillMaxHeight().padding(top = 8.dp, bottom = 18.dp)) {
            RestedPane(shown, focusedKey)
        }
    }
    // The chips' sheets, while search isn't open (it has its own).
    if (!Nav.search) SearchFilterSheet(views)
}

/** One row: a small cover, the name, a line of facts, and at its end the value the order is by. */
@Composable
private fun LibraryRow(g: Game, sort: SortOrder, modifier: Modifier, onFocus: () -> Unit, onClick: () -> Unit) {
    val m = g.meta
    val color = Palette.forName(g.platform.id)
    FocusCard(modifier.fillMaxWidth().height(50.dp), glow = color, shape = RoundedCornerShape(14.dp), onFocus = onFocus, entry = true, onClick = onClick) {
        Row(Modifier.fillMaxSize().background(Palette.Card.copy(alpha = 0.55f)).padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))) { GameArt(g) }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(g.title + if (m.favorite) "  ♥" else "", style = MaterialTheme.typography.titleSmall.forNames(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(g.platform.shortName, m.year?.toString(), m.genres.firstOrNull()?.let(Collections::tidyGenre)).joinParts(),
                    style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            val value = when (sort) {
                SortOrder.Recent -> m.lastPlayed.takeIf { it > 0 }?.let { playedAgo(it) }
                SortOrder.MostPlayed -> m.playSeconds.takeIf { it >= 60 }?.let { formatPlayTime(it) }
                SortOrder.Year -> m.year?.toString()
                SortOrder.Rating -> m.rating?.takeIf { it > 0f }?.let { "★ ${"%.1f".format(it * 5)}" }
                SortOrder.System -> g.platform.shortName
                else -> m.playSeconds.takeIf { it >= 60 }?.let { formatPlayTime(it) }
            }
            // The value the order is by, as quiet words at the row's end (not a pill).
            if (value != null) Text(value, Modifier.padding(start = 8.dp, end = 6.dp), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1)
        }
    }
}

/** Beside the list: the highlighted game's art, its name, facts, story and play stats, on a card that reads over anything. */
@Composable
private fun LibraryPane(g: Game) {
    val t = Themes.live
    val l = remember(t.card, t.text, t.muted) { Legible.of(t, floor = 0.86f) }
    AnimatedContent(g, transitionSpec = { fadeIn(Motion.fade(220)) togetherWith fadeOut(Motion.fade(120)) }, label = "library-pane") { game ->
        val m = game.meta
        CompositionLocalProvider(LocalLegible provides l) {
            Column(Modifier.fillMaxSize().clip(RoundedCornerShape(Radius.XL)).background(l.surface)) {
                // The art takes a little more of the card and the words the rest, so a short story leaves no gap.
                Box(Modifier.fillMaxWidth().weight(0.55f)) {
                    HeroArt(game, Modifier.fillMaxSize().heroFade())
                    HeroLogo(game, Modifier.align(Alignment.BottomStart).padding(12.dp).fillMaxWidth(0.75f), maxHeight = 56, start = true, textFallback = false)
                }
                Column(Modifier.fillMaxWidth().weight(0.45f).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(game.title, style = MaterialTheme.typography.titleMedium.forNames().copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val facts = listOfNotNull(
                        game.platform.shortName, m.year?.toString(), m.developer?.trim()?.ifEmpty { null },
                        m.genres.map(Collections::tidyGenre).distinct().take(2).joinToString(", ").ifEmpty { null },
                        m.players?.trim()?.ifEmpty { null }?.let(::playersLine),
                    )
                    Text(facts.joinParts(), style = MaterialTheme.typography.labelMedium, color = l.accent(Palette.forName(game.platform.id)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    val story = storyLine(m.description)
                    val body = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content)
                    // Whole lines; the rest scrolls by itself once the highlight rests, and R3 or a tap reads it all.
                    if (story != null) ClippedStory(story, body, l.text, Modifier.weight(1f), game = game)
                    else Text(Tx.s(R.string.home_spotlight_no_story), Modifier.weight(1f), style = body, color = l.text)
                    val played = listOfNotNull(
                        m.playSeconds.takeIf { it >= 60 }?.let { formatPlayTime(it) },
                        m.lastPlayed.takeIf { it > 0 }?.let { playedAgo(it) },
                    ).ifEmpty { listOf(Tx.s(R.string.home_spotlight_not_played)) }
                    Text(played.joinParts(), style = MaterialTheme.typography.labelLarge, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * Where the highlight goes when L1 / R1 change the Library's order (pure, LibrarySortTest). The list shows the new
 * order from its top, so the highlighted game keeps the highlight only when it is among the [rows] that show there;
 * otherwise the first game takes it.
 */
internal object LibrarySort {
    fun landing(order: List<String>, focused: String?, rows: Int): String? =
        focused?.takeIf { it in order.take(rows.coerceAtLeast(1)) } ?: order.firstOrNull()

    /** How many rows the list shows whole now (the dock at its end isn't one). */
    fun rowsShown(info: androidx.compose.foundation.lazy.LazyListLayoutInfo): Int = info.visibleItemsInfo.count {
        it.key != "dock" && it.offset >= info.viewportStartOffset && it.offset + it.size <= info.viewportEndOffset
    }
}

/**
 * The pane follows the highlight once it rests (as Console's words do), so a held D-pad down the list starts no
 * cross-fade, story or art for every row passed; a single step shows at once.
 */
@Composable
private fun RestedPane(shown: List<Game>, focusedKey: androidx.compose.runtime.State<String?>) {
    fun now(): Game? = shown.firstOrNull { LIB + it.key == focusedKey.value } ?: shown.firstOrNull()
    var rested by remember { mutableStateOf(now()) }
    LaunchedEffect(shown) {
        androidx.compose.runtime.snapshotFlow { now() }.collectLatest { g ->
            if (rested != null && rested?.key != g?.key && Selection.held) delay(Selection.SETTLE_MS)
            rested = g
        }
    }
    rested?.let { LibraryPane(it) }
}
