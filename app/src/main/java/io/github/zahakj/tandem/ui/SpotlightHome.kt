package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Dates
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.produceState
import androidx.compose.runtime.CompositionLocalProvider
import coil.compose.AsyncImage
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Collections
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Launcher
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.PlatformLibrary
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.data.playStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil

/*
 * Spotlight, a game-first home layout ("spotlight"; not the icon grid's other screen in Spotlight.kt). The
 * highlighted game's art fills the screen. A narrow rail of covers runs down one side with the highlight at its
 * middle, and the other side holds the game's logo, a line of facts, its story and how much you've played it. L1
 * and R1 step through the groups: each system with games, the collections, then the apps. X opens the whole story;
 * pushing away from the rail (or a tap on the art) hides everything but the art.
 *
 * The geometry lives in SpotlightHomeLayout.kt. The rail's scroll is one Animatable (the offset, in tiles) read
 * only in graphics layers, and only the tiles near it are composed, so a library of thousands costs a dozen tiles.
 * The art waits for the highlight to rest (Selection.follow, then a short settle), is decoded at the screen's size,
 * and fades into the theme's background under one mask, so a crossfade draws two pictures at most. The mask takes
 * most of the art away where the panel's words sit, so they read over any picture. A story longer than its clamp
 * scrolls itself slowly once the highlight rests (StoryDrift), moved in a layer, never recomposed per frame.
 */

object SpotlightMode {
    /** Spotlight is the home layout. */
    val enabled: Boolean get() = Store.settings.look.homeLayout == "spotlight"

    /** The focus route remembering the rail's group and game. */
    const val ROUTE = "home:spotlight"
    private const val ITEM = "home:spotlight:item"
    /** Focus keys on the home route: the rail, or the empty library's note. */
    const val STAGE = "spotlight"
    const val EMPTY = "spotlight:empty"

    val Rails: List<Pair<String, String>>
        get() = listOf("left" to Tx.s(R.string.home_spotlight_rail_left), "right" to Tx.s(R.string.home_spotlight_rail_right))
    val Backdrops: List<Pair<String, String>>
        get() = listOf(
            "art" to Tx.s(R.string.home_spotlight_backdrop_art), "blur" to Tx.s(R.string.home_spotlight_backdrop_blur),
            "dim" to Tx.s(R.string.home_spotlight_backdrop_dim),
        )

    internal fun rememberSpot(group: String, item: String) {
        FocusMemory.remember(ROUTE, group)
        FocusMemory.remember(ITEM, item)
    }

    internal val rememberedGroup: String? get() = FocusMemory.get(ROUTE)
    internal val rememberedItem: String? get() = FocusMemory.get(ITEM)

    /** X belongs to the layout (the whole story) unless the user gave X to swapping or search everywhere. */
    val ownsX: Boolean get() = Store.settings.look.xButton.let { it != "swap" && it != "search" }
}

/** One tile on the rail: a game, or an app or one of Tandem's apps (a [GridItem] from the catalog). */
private class RailEntry(val key: String, val title: String, val game: Game? = null, val item: GridItem? = null) {
    /** The package of an Android app, for its Y menu and the side panel. */
    val pkg: String? get() = item?.pkg?.takeIf { item.kind == TileKind.App }

    val selected: Selected get() = game?.let { Selected.GameItem(it) } ?: pkg?.let { Selected.App(it) } ?: item!!.selected
}

/** A group the rail shows: a system, a collection, or the apps. */
private class RailGroup(val key: String, val title: String, val color: Color, val entries: List<RailEntry>)

private const val RECENT = "col:continue"

/** Each system with games, then the collections (Recently played first), then the apps: Tandem's own and the dock's. */
private fun buildGroups(catalog: GridCatalog, pinned: List<String>): List<RailGroup> {
    val out = ArrayList<RailGroup>()
    fun games(item: GridItem) = item.games.map { RailEntry(it.key, it.title, game = it) }
    for (key in catalog.defaults) {
        if (!key.startsWith("s:")) continue
        val item = catalog.item(key)?.takeIf { it.games.isNotEmpty() } ?: continue
        val short = item.platformId?.let { Libraries.byId(it)?.platform?.shortName } ?: item.title
        out += RailGroup(key, short, item.color, games(item))
    }
    for (key in listOf(RECENT) + catalog.defaults.filter { it.startsWith("col:") }) {
        val item = catalog.item(key)?.takeIf { it.games.isNotEmpty() } ?: continue
        out += RailGroup(key, item.title, item.color, games(item))
    }
    val appKeys = catalog.defaults.filter { !it.startsWith("s:") && !it.startsWith("col:") && it != "genres" } + "allapps" + pinned.map { "app:$it" }
    val seen = HashSet<Any>()
    val apps = appKeys.mapNotNull { k ->
        val item = catalog.item(k) ?: return@mapNotNull null
        // A Tandem app pinned to the dock is the same app as its own tile.
        if (!seen.add(item.builtIn ?: item.pkg ?: k)) return@mapNotNull null
        RailEntry(k, item.title, item = item)
    }
    if (apps.isNotEmpty()) out += RailGroup("apps", Tx.s(R.string.home_spotlight_apps), Palette.Sky, apps)
    return out
}

/** The rail's live state: its group, its scroll, what the panel and the art show, and the clean and story modes. */
private class RailState(group: Int, index: Int, private val scope: CoroutineScope) {
    val offset: Animatable<Float, AnimationVector1D> = Animatable(index.toFloat())
    /** Where the rail is heading (the offset once the scroll settles). */
    var goal by mutableFloatStateOf(index.toFloat())
    var group by mutableIntStateOf(group)
    /** The entry the panel shows: the highlighted one once the highlight rests (see [Selection.follow]). */
    var spot by mutableStateOf<String?>(null)
    /** Where the panel's words begin, in px from the screen's top: the art fades into the ground from there. */
    val wordsTopState = androidx.compose.runtime.mutableFloatStateOf(-1f)
    var focused by mutableStateOf(false)
    /** Only the art: the rail and the panel faded out. */
    var clean by mutableStateOf(false)
    /** The whole story, scrolling, instead of its first lines. */
    var expanded by mutableStateOf(false)
    val story = ScrollState(0)
    /** Counts the buttons that move anything: each one stops the story's own scroll and starts its wait again. */
    var nudges by mutableIntStateOf(0)
    /** The rail's entry: 0 to 1 each time the group changes. */
    val railIn = Animatable(1f)
    // Set on every composition, read by the key, touch and button handlers.
    var groups: List<RailGroup> = emptyList()
    var rail: SpotlightRail? = null

    val currentGroup: RailGroup? get() = groups.getOrNull(group)
    val entries: List<RailEntry> get() = currentGroup?.entries.orEmpty()
    val count: Int get() = entries.size
    val index: Int get() = SpotlightRail.index(goal, count)
    val current: RailEntry? get() = entries.getOrNull(index)
    val spotEntry: RailEntry? get() = spot?.let { k -> entries.firstOrNull { it.key == k } } ?: current
    private val still: Boolean get() = Motion.style == AnimationStyle.Off

    /** Tells the rest of Tandem what is highlighted: the other screen, Y's menu, the side panel. */
    fun select(e: RailEntry) {
        Panels.focusedApp = e.pkg
        Selection.current = e.selected
    }

    /** A button moved something: the story's own scroll goes back to the top and waits for the highlight to rest. */
    fun nudge() { nudges++ }

    /** The highlight reached [current]: remember it, and once it rests the panel, the art and the other screen follow. */
    private fun arrived() {
        nudge()
        val g = currentGroup ?: return
        val e = current ?: return
        SpotlightMode.rememberSpot(g.key, e.key)
        Selection.follow {
            if (spot != e.key) { expanded = false; scope.launch { story.scrollTo(0) } }
            spot = e.key
            if (focused) select(e)
        }
    }

    /** Scrolls the rail so it settles at [to]; [velocity] (tiles a second) carries a finger's flick into the spring. */
    fun goTo(to: Float, velocity: Float = 0f) {
        val before = index
        goal = to
        if (index != before) Sounds.move()
        arrived()
        scope.launch { if (still) offset.snapTo(to) else offset.animateTo(to, Motion.move(), initialVelocity = velocity) }
    }

    fun step(by: Int) = goTo(SpotlightRail.stepped(goal, by, count))

    fun show(i: Int) { if (i in 0 until count) goTo(i.toFloat()) }

    /** Group [g], from its top. */
    fun showGroup(g: Int) {
        if (g !in groups.indices) return
        if (g != group) Sounds.move()
        group = g
        goal = 0f
        scope.launch {
            offset.snapTo(0f)
            if (still) railIn.snapTo(1f) else { railIn.snapTo(0f); railIn.animateTo(1f, Motion.move()) }
        }
        arrived()
    }

    fun dragBy(by: Float) { scope.launch { offset.snapTo(SpotlightRail.dragged(offset.value, by, count)) } }

    fun stop() { scope.launch { offset.stop() } }

    fun fling(velocity: Float) = goTo(SpotlightRail.settle(offset.value, velocity, count, still), if (still) 0f else velocity)

    fun open(ctx: android.content.Context) {
        val e = current ?: return
        if (e.game != null) Launcher.launch(ctx, e.game) else e.item?.open?.invoke()
    }

    /** X: the whole story, or back to its first lines. Only a game with one has a story to open. */
    fun toggleStory() {
        val e = spotEntry ?: return
        if (!expanded && e.game?.meta?.description.isNullOrBlank()) return
        nudge()
        expanded = !expanded
        if (!expanded) scope.launch { story.scrollTo(0) }
        Sounds.move()
    }

    /** Up / Down with the story open scroll it instead of the rail. */
    fun scrollStory(by: Float) { scope.launch { story.animateScrollBy(by) } }
}

/** The Spotlight home. Composed by [HomeLayout]. */
@Composable
fun SpotlightHome(libs: List<PlatformLibrary>) {
    IconPacksDriver()
    val ctx = LocalContext.current
    val look = Store.settings.look
    val route = Route.Home.key
    val catalog = rememberCatalog(libs)
    // Package changes, not every return: each check asks the package manager about every pinned app.
    val packages = io.github.zahakj.tandem.Emulators.changes
    val pinned = remember(HomeStore.settings.dock, packages) { Dock.pinned(ctx) }
    PrefetchAppLooks(pinned)
    val groups = remember(catalog, pinned, Lang.revision.intValue) { buildGroups(catalog, pinned) }
    val noGames = Collections.visibleGames().isEmpty()
    // B comes back here from the top of any other group: Recently played (the last game first), else the first system.
    val home = groups.indexOfFirst { it.key == RECENT }.coerceAtLeast(0)

    val scope = rememberCoroutineScope()
    val st = remember {
        val g = groups.indexOfFirst { it.key == SpotlightMode.rememberedGroup }.takeIf { it >= 0 } ?: home
        val i = groups.getOrNull(g)?.entries?.indexOfFirst { it.key == SpotlightMode.rememberedItem }?.coerceAtLeast(0) ?: 0
        RailState(g, i, scope).also { it.groups = groups; it.spot = it.current?.key }
    }
    st.groups = groups
    // The groups changed (a rescan, a play session's new times, a hidden system): keep the same group and game where
    // they still are, without a scroll.
    LaunchedEffect(groups) {
        val g = groups.indexOfFirst { it.key == SpotlightMode.rememberedGroup }.takeIf { it >= 0 } ?: st.group.coerceIn(0, (groups.size - 1).coerceAtLeast(0))
        st.group = g
        val i = st.entries.indexOfFirst { it.key == SpotlightMode.rememberedItem }.takeIf { it >= 0 } ?: st.index
        if (st.goal != i.toFloat() || st.offset.value != i.toFloat() && !st.offset.isRunning) {
            st.goal = i.toFloat()
            st.offset.snapTo(i.toFloat())
        }
        if (st.entries.none { it.key == st.spot }) st.spot = st.current?.key
    }

    val keys = if (noGames || groups.isEmpty()) listOf(SpotlightMode.EMPTY) else listOf(SpotlightMode.STAGE)
    // Coming from another layout, the home's remembered item (a grid tile, a shelf card) means nothing here.
    remember(keys) {
        if (FocusMemory.get(route).let { it == null || it !in keys }) FocusMemory.remember(route, keys.first())
        0
    }
    val target = rememberFocusTarget(route, keys)
    val stageReq = remember { FocusRequester() }

    fun focusStage() {
        if (groups.isEmpty()) return
        FocusMemory.remember(route, SpotlightMode.STAGE)
        if (runCatching { stageReq.requestFocus() }.isFailure) Nav.focusTick++
    }

    // L1 / R1: the group before or after, from its top. X: the whole story (or out of clean mode).
    InterceptButtons(true) { b ->
        val free = Nav.route == Route.Home && !Nav.overlayOpen && Layers.top == null && FolderPopup.route == null
        if (!free || st.groups.isEmpty() || noGames) return@InterceptButtons false
        when (b) {
            Button.L1, Button.R1 -> {
                st.clean = false
                st.showGroup(SpotlightSteps.cycle(st.group, if (b == Button.R1) 1 else -1, st.groups.size))
                if (!st.focused) focusStage()
                true
            }
            Button.X -> {
                if (!SpotlightMode.ownsX) return@InterceptButtons false
                if (st.clean) st.clean = false else st.toggleStory()
                true
            }
            else -> false
        }
    }
    // B, one thing at a time: out of clean mode, the story closed, the rail's top, then the home group. Home never
    // leaves Tandem, as on the other layouts.
    BackHandler(enabled = Nav.route == Route.Home && !Nav.overlayOpen && FolderPopup.route == null && groups.isNotEmpty() && !noGames) {
        st.nudge()
        when (SpotlightSteps.back(st.clean, st.expanded, st.index, st.group, home)) {
            SpotlightBack.Clean -> st.clean = false
            SpotlightBack.Description -> st.toggleStory()
            SpotlightBack.Top -> st.show(0)
            SpotlightBack.Home -> st.showGroup(home)
            SpotlightBack.Nothing -> if (!st.focused) focusStage()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
        val w = maxWidth
        val h = maxHeight
        val density = LocalDensity.current
        val railLeft = look.spotlightRail != "right"
        val frame = remember(w, h, railLeft) { SpotlightFrame(w.value, h.value, railLeft, if (w >= 600.dp) 28f else 16f) }
        val chrome = animateFloatAsState(if (st.clean) 0f else 1f, Motion.fade(260), label = "spotlight-chrome")

        SpotBackdrop(st, frame, chrome, look.spotlightBackdrop, look.spotlightMotion)
        // A tap on the art: only the art (a catcher on top brings everything back, below).
        Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { st.clean = true } })

        if (noGames || groups.isEmpty()) {
            val hidden = libs.any { it.games.isNotEmpty() }
            val pick = rememberGameFolderPicker()
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyNote(
                    Tx.s(if (hidden) R.string.home_spotlight_hidden else R.string.home_spotlight_none),
                    Tx.s(if (hidden) R.string.home_spotlight_show_hidden else R.string.home_spotlight_pick),
                    Modifier.takesFocus(route, SpotlightMode.EMPTY, target == SpotlightMode.EMPTY),
                ) { if (hidden) openSetting("play/privacy", ShowHiddenKey) else pick() }
            }
            return@BoxWithConstraints
        }

        val headerH = 46.dp
        val viewH = h - headerH - 10.dp
        val railW = frame.railW.dp
        // Room either side for the bigger highlighted tile and its ring.
        val boxW = railW - 40.dp
        // Big covers: the highlighted one half as big again as the rest, its neighbours whole above and below it (the
        // owner found a column of small ones too small to tell apart). Only the highlighted one carries its name, whole on up to two lines in the room the
        // rail leaves round it; a tile fades at the edges by its cover alone, so a hidden name never pushes its
        // neighbours out of sight.
        // 0.19 of the rail: on the Thor (360 dp) the highlight is about 100 dp tall and a whole cover still shows above
        // it and below it (at 0.21 the one above fell off the top, seen on the device).
        val boxH = min(boxW * 0.8f, viewH * 0.19f)
        val labelH = 38.dp
        val tileH = boxH + 12.dp + labelH
        val pitch = boxH + 14.dp
        val rail = with(density) {
            remember(viewH, pitch, tileH) { SpotlightRail(viewH.toPx(), pitch.toPx(), (boxH * (SpotlightRail.FOCUS - 1f) / 2f + labelH * 0.6f).toPx(), (boxH + 8.dp).toPx()) }
        }
        st.rail = rail
        val ring = animateFloatAsState(if (st.focused && !st.clean) 1f else 0f, Motion.soft(), label = "spotlight-ring")

        Column(
            // The rail's side is the setting's Left or Right as seen, in every language (the backdrop's fade and the
            // D-pad's "away" follow the same side), so the frame is placed from the left edge, never mirrored.
            Modifier.absoluteOffset(x = frame.railX.dp).width(railW).fillMaxHeight()
                .graphicsLayer { alpha = chrome.value }
                .focusRequester(stageReq)
                .takesFocus(route, SpotlightMode.STAGE, target == SpotlightMode.STAGE)
                .railKeys(st, railLeft, ctx)
                .focusable(interactionSource = remember { MutableInteractionSource() }),
        ) {
            Spacer(Modifier.height(headerH))
            RailView(st, rail, boxW, boxH, tileH, ring, Modifier.fillMaxWidth().height(viewH))
        }

        // The group's name over the rail, reaching out over the art beside it, so a long name (Recently played) is whole.
        val headerW = min(railW + 180.dp, w * 0.5f)
        RailHeader(
            st, railLeft = railLeft, modifier =
            Modifier.absoluteOffset(x = if (railLeft) 0.dp else w - headerW).width(headerW).height(headerH).padding(horizontal = 14.dp)
                .graphicsLayer { alpha = chrome.value },
        )

        // The panel fills everything beside the rail, its words at the bottom: the art shows whole above them.
        Box(
            Modifier.absoluteOffset(x = frame.panelX.dp).width(frame.panelW.dp).fillMaxHeight().padding(top = headerH, bottom = 16.dp)
                // Its own buffer, kept while it doesn't change: a held D-pad moves only the rail, and the panel's words, shadows
                // and chips were drawn again on every frame of the scroll (the top screen's render thread took 11 ms a frame).
                .graphicsLayer { alpha = chrome.value; compositingStrategy = CompositingStrategy.Offscreen },
            contentAlignment = Alignment.BottomStart,
        ) {
            SpotPanel(st, h - headerH - 16.dp)
        }
        // Clean mode: the rail and the panel are faded out but still there; any tap brings them back instead.
        if (st.clean) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { st.clean = false } })
    }
}

/**
 * The rail's buttons: Up and Down move it (faster the longer they are held), or scroll the story while it is open;
 * pushing away from the rail leaves only the art; A plays or opens. In clean mode any of them brings everything back.
 */
@Composable
private fun Modifier.railKeys(st: RailState, railLeft: Boolean, ctx: android.content.Context): Modifier {
    val press = remember { TilePress() }
    val storyStep = with(LocalDensity.current) { 120.dp.toPx() }
    return onFocusChanged {
        val was = st.focused
        st.focused = it.isFocused
        if (it.isFocused && !was) st.current?.let { e -> st.select(e) }
        else if (!it.isFocused) { press.pressed = false; if (Panels.focusedApp == st.current?.pkg) Panels.focusedApp = null }
    }.onKeyEvent { e ->
        val down = e.type == KeyEventType.KeyDown
        val nav = e.key == Key.DirectionUp || e.key == Key.DirectionDown || e.key == Key.DirectionLeft || e.key == Key.DirectionRight
        if (st.clean && (nav || e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.ButtonA)) {
            if (down && e.nativeKeyEvent.repeatCount == 0) st.clean = false
            return@onKeyEvent true
        }
        when (e.key) {
            Key.DirectionUp, Key.DirectionDown -> {
                if (down) {
                    val dir = if (e.key == Key.DirectionUp) -1 else 1
                    // Up from the first cover goes to the top bar (Stats, Quick), which nothing else leads to here.
                    if (dir < 0 && !st.expanded && st.index == 0 && e.nativeKeyEvent.repeatCount == 0 && TopBarFocus.enter()) return@onKeyEvent true
                    if (st.expanded) st.scrollStory(dir * storyStep)
                    else st.step(dir * SpotlightRail.holdStep(e.nativeKeyEvent.eventTime - e.nativeKeyEvent.downTime))
                }
                true
            }
            Key.DirectionLeft, Key.DirectionRight -> {
                val away = (e.key == Key.DirectionRight) == railLeft
                if (down && away && e.nativeKeyEvent.repeatCount == 0) { st.clean = true; Sounds.move() }
                true
            }
            else -> tileKey(e, press, { st.open(ctx) }, null)
        }
    }
}

/** The group's name over the rail, on a dot of its colour, and where in it the highlight is. */
@Composable
private fun RailHeader(st: RailState, modifier: Modifier, railLeft: Boolean = true) {
    val g = st.currentGroup ?: return
    // L1 and R1 either side of the group's name: they turn to the group before and after (GroupStrip.kt).
    Row(
        modifier, verticalAlignment = Alignment.CenterVertically,
        // Kept over the rail's side, in the reading order (R1, the next group, on the left in right to left).
        horizontalArrangement = if (railLeft != isRtl) Arrangement.Start else Arrangement.End,
    ) {
        if (st.groups.size > 1) { Box(Modifier.awayWhileTrying()) { ButtonHint("L1", "", Palette.Lavender) }; Spacer(Modifier.width(6.dp)) }
        Box(Modifier.size(10.dp).clip(CircleShape).background(g.color))
        Spacer(Modifier.width(8.dp))
        Text(
            g.title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleSmall.overArt(),
            color = Palette.Text, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(6.dp))
        Text("${st.index + 1}/${st.count}", style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1)
        if (st.groups.size > 1) { Spacer(Modifier.width(6.dp)); Box(Modifier.awayWhileTrying()) { ButtonHint("R1", "", Palette.Lavender) } }
    }
}

/**
 * The tiles near the highlight, each placed in its own graphics layer from the scroll offset, so a scroll moves
 * layers and composes only the tiles coming into view. Takes taps and drags for the whole rail.
 */
@Composable
private fun RailView(st: RailState, rail: SpotlightRail, boxW: Dp, boxH: Dp, tileH: Dp, ring: State<Float>, modifier: Modifier) {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val group = st.group
    val entries = st.entries
    val range by remember(rail, entries) { derivedStateOf { rail.visible(st.offset.value, entries.size) } }
    // Each cover's place on screen, so a Y menu lifts the highlighted cover from where it is, in its own shape.
    val covers = remember(entries) { HashMap<Int, Pair<LayoutCoordinates, Float>>() }
    LaunchedEffect(st.index, st.focused, entries) { covers[st.index]?.let { (c, round) -> ActionMenu.focusAt(c, round) } }
    // Every cover's shape ahead of the scroll, so a tile is never composed in the wrong box.
    LaunchedEffect(entries) { CoverShapes.warm(ctx, entries.mapNotNull { it.game }) }
    // One shape for the whole group's covers (SpotlightSteps.groupShape): an even column, never a jumpy mix.
    val shape by remember(entries) {
        derivedStateOf { SpotlightSteps.groupShape(entries.asSequence().mapNotNull { it.game }.take(48).map { CoverShapes.of(ctx, it) }.toList()) }
    }
    val g = st.currentGroup
    val glow = Palette.highlightFor(g?.color ?: Palette.Mint)
    val theme = Themes.live
    val ringColor = if (contrast(glow, theme.background) < 2.2f) lerp(glow, theme.text, 0.65f) else glow
    Box(
        modifier.clipToBounds()
            .graphicsLayer { alpha = st.railIn.value; translationY = (1f - st.railIn.value) * 18f * density }
            .pointerInput(rail, group) {
                detectTapGestures(
                    onTap = { pos -> tapRail(st, pos.y, ctx, scope) },
                    onLongPress = { pos ->
                        val i = rail.hit(pos.y, st.offset.value, st.count)
                        if (i >= 0 && !st.clean) {
                            Touch.buzz(haptic)
                            st.show(i)
                            st.current?.let { st.select(it) }
                            scope.launch { Touch.holdForY({ st.focused }) { st.focusFromTouch(scope) } }
                        }
                    },
                )
            }
            .pointerInput(rail, group) {
                val tracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { tracker.resetTracking(); st.stop() },
                    onDragEnd = { st.fling(-tracker.calculateVelocity().y / rail.pitch); if (!st.focused) st.focusFromTouch(scope) },
                    onDragCancel = { st.fling(0f) },
                ) { change, dy ->
                    change.consume()
                    tracker.addPosition(change.uptimeMillis, change.position)
                    st.dragBy(-dy / rail.pitch)
                }
            },
    ) {
        for (i in range) {
            val e = entries.getOrNull(i) ?: continue
            key(e.key) { RailTile(e, i, st, rail, boxW, boxH, tileH, ring, ringColor, covers, shape) }
        }
    }
}

/** The rail takes the highlight after a touch moved it, so the D-pad carries on from there. */
private fun RailState.focusFromTouch(scope: CoroutineScope) {
    scope.launch { FocusMemory.remember(Route.Home.key, SpotlightMode.STAGE); Nav.focusTick++ }
}

/** A tap: the highlighted tile opens when the rail has the highlight; any other comes to the middle first. */
private fun tapRail(st: RailState, y: Float, ctx: android.content.Context, scope: CoroutineScope) {
    if (st.clean) { st.clean = false; return }
    val rail = st.rail ?: return
    val i = rail.hit(y, st.offset.value, st.count)
    if (i < 0) return
    if (i == st.index && st.focused && !st.offset.isRunning) { st.open(ctx); Sounds.select(); return }
    st.show(i)
    if (!st.focused) st.focusFromTouch(scope)
}

/** One tile: the cover at its group's shape (an app's icon square), the ring when highlighted, the name under it. */
@Composable
private fun RailTile(
    e: RailEntry, i: Int, st: RailState, rail: SpotlightRail, boxW: Dp, boxH: Dp, tileH: Dp, ring: State<Float>, ringColor: Color,
    covers: HashMap<Int, Pair<LayoutCoordinates, Float>>, shape: Float?,
) {
    val density = LocalDensity.current
    // The cover is centred on its place on the rail; the name hangs under it.
    val coverHpx = with(density) { boxH.toPx() }
    val game = e.game
    val aspect = if (game != null) shape else null
    val (cw, ch) = if (game != null) SpotlightSteps.coverSize(aspect, boxW.value, boxH.value) else min(boxW, boxH).value.let { it to it }
    val corner = if (game != null) 8.dp else (ch * 0.22f).dp
    val ringW = with(density) { Themes.live.highlightThickness.coerceIn(2f, 5f).dp.toPx() }
    val running = game != null && RunningGames.list.any { it.game?.key == game.key }
    Column(
        Modifier.fillMaxWidth().height(tileH).graphicsLayer {
            val d = i - st.offset.value
            translationY = rail.y(d) - coverHpx / 2f
            alpha = rail.alpha(d)
            // Applied to each draw, not through an offscreen buffer: a buffer is the tile's own size and would cut
            // the cover where it has grown past the tile, which showed as a flat top while the highlight moved.
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Only the cover grows at the highlight, up from its bottom edge; the title keeps the rail's width.
        Box(
            Modifier.fillMaxWidth().height(boxH).graphicsLayer {
                val s = rail.scale(i - st.offset.value)
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0.5f, 1f)
            },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                Modifier.size(cw.dp, ch.dp)
                    .onGloballyPositioned { c ->
                        covers[i] = c to corner.value / minOf(cw, ch)
                        if (i == st.index && st.focused) ActionMenu.focusAt(c, corner.value / minOf(cw, ch))
                    }
                    .drawWithCache {
                        val o = ringW * 1.6f
                        val topLeft = Offset(-o, -o)
                        val ringSize = Size(size.width + o * 2f, size.height + o * 2f)
                        val radius = CornerRadius(corner.toPx() + o)
                        val stroke = Stroke(ringW)
                        onDrawWithContent {
                            drawContent()
                            val f = ring.value * (1f - abs(i - st.offset.value)).coerceIn(0f, 1f)
                            if (f > 0.01f) drawRoundRect(ringColor, topLeft, ringSize, radius, alpha = f, style = stroke)
                        }
                    }
                    .clip(RoundedCornerShape(corner)),
            ) {
                // Decoded for the highlighted size, so the tile stays sharp when it grows.
                val decode = (maxOf(cw, ch) * SpotlightRail.FOCUS).dp
                // Until the cover's shape is known it is fitted, never cropped, so no cartridge loses its top for a frame.
                if (game != null) GameBoxArt(game, decode, if (aspect == null) ContentScale.Fit else ContentScale.Crop)
                else e.item?.let { TileArtView(it.art, decode) }
                if (running) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(9.dp).clip(CircleShape).background(Palette.Mint))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            e.title, Modifier.padding(horizontal = 4.dp).graphicsLayer { alpha = (1f - abs(i - st.offset.value) * 2f).coerceIn(0f, 1f) },
            // Whole on two lines (Advance Wars 1+2: Re-Boot Camp), never cut to an ellipsis after a few letters.
            style = MaterialTheme.typography.labelLarge.overArt().copy(lineHeight = 17.sp),
            color = Palette.Text, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
}

/**
 * Everything behind the rail and the panel, reaching up under the top bar: the highlighted game's key art (else a
 * screenshot, else its cover blurred), or an app's icon blurred, fading into the theme's background towards the
 * rail and the bottom so the words on it read on dark and light themes alike. It changes only once the highlight
 * has rested a moment, cross-fading.
 */
@Composable
private fun SpotBackdrop(st: RailState, frame: SpotlightFrame, chrome: State<Float>, mode: String, motion: Boolean) {
    val slot = LocalScreenSlot.current
    WallpaperCover.Cover(slot, true)
    val wanted = st.spotEntry
    var shown by remember { mutableStateOf<RailEntry?>(null) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(wanted?.key, mode) {
        delay(SpotlightSteps.artDelay(first[0]))
        first[0] = false
        shown = wanted
    }
    val night = Palette.Night
    Box(
        Modifier.fillMaxSize()
            .layout { m, c ->
                // The art goes on under the top bar, which lies over the screen.
                val extra = TopBarHeight.roundToPx()
                val p = m.measure(Constraints.fixed(c.maxWidth, c.maxHeight + extra))
                layout(c.maxWidth, c.maxHeight) { p.place(0, -extra) }
            }
            .background(night),
    ) {
        if (mode != "dim") Crossfade(
            shown, Modifier.fillMaxSize().spotlightFade(frame, chrome, st.wordsTopState), animationSpec = Motion.fade(420), label = "spotlight-art",
        ) { e -> if (e != null) BackdropArt(e, mode, motion) }
    }
}

/** One picture behind everything, decoded no bigger than the screen. */
@Composable
private fun BackdropArt(e: RailEntry, mode: String, motion: Boolean) {
    Box(Modifier.fillMaxSize()) {
        val game = e.game
        if (game != null) {
            SpotlightArt(game, mode, motion)
        } else e.item?.let { item ->
            Box(Modifier.fillMaxSize().background(lerp(item.color, Palette.Night, 0.55f)))
            Box(Modifier.fillMaxSize().blur(48.dp, BlurredEdgeTreatment.Rectangle).graphicsLayer { alpha = 0.6f }) {
                TileArtView(item.art, 96.dp)
            }
        }
    }
}

/**
 * A game's picture filling its space, decoded no bigger than that: its key art, else a screenshot ([mode] "art"),
 * else (or with [mode] "blur") its cover blurred over the system's colour. Shared with the other screen.
 *
 * On the bottom screen the picture is ArtPick's strict choice among the key art, title screen and gameplay shots (the
 * one that stays sharp at this size, cropped on its busy part), and one that is still too small to cover the screen
 * without going soft is shown whole at [place] over a blurred copy of itself (ContainedArt).
 */
@Composable
internal fun SpotlightArt(game: Game, mode: String, motion: Boolean, place: Alignment = Alignment.Center) {
    val strict = LocalScreenSlot.current == ScreenSlot.Bottom
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val px = maxOf(w, h)
        val lib = Libraries.of(game)
        val picks = if (mode == "art" && strict) rememberBackdrops(game, bottom = true).filter { it.kind != io.github.zahakj.tandem.Backdrop.Kind.Box } else emptyList()
        val choice = if (picks.isNotEmpty()) rememberArtChoice(picks, w, h, strict = true) else null
        // On the top screen: the picture pinned there in the game's edit screen, else its hero or a screenshot.
        val art = if (mode == "art" && !strict) remember(game.key, game.meta.hero, game.meta.screenshot, game.meta.topArt) {
            lib?.pinned(game, bottom = false) ?: lib?.hero(game) ?: lib?.screenshot(game)
        } else null
        if (choice != null) {
            if (choice.soft(w, h)) ContainedArt(choice, w, h, SystemColors.of(game.platform.id), motion, place)
            else KenBurns(rememberSizedRequest(choice.file, px), Modifier.fillMaxSize(), moving = motion, alignment = choice.align)
        } else if (picks.isNotEmpty()) {
            // The choice is read from the files' headers in a moment: nothing until then, rather than the cover's blur.
        } else if (art != null) {
            KenBurns(rememberSizedRequest(art, px), Modifier.fillMaxSize(), moving = motion)
        } else {
            val box = remember(game.key, game.meta.box) { lib?.box(game) }
            val c = SystemColors.of(game.platform.id)
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(c.copy(alpha = 0.5f), c.copy(alpha = 0.12f)))))
            // A small decode, blurred: the cover's colours without its detail. Before Android 12 the blur is
            // left out and the small picture stretched soft does the work alone.
            if (box != null) AsyncImage(
                rememberSizedRequest(box, 160), null,
                Modifier.fillMaxSize().blur(36.dp, BlurredEdgeTreatment.Rectangle).graphicsLayer { alpha = 0.75f },
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/**
 * The art's fade into the background: a little under the rail, and one smooth fade down the full width from the
 * middle of the screen into the background under the panel's words, so they read over any art while the top half
 * shows the art whole. No block and no edge. All in one offscreen
 * layer. In clean mode ([chrome] 0) the fade lifts and the art shows whole. The masks are drawn as their inverse
 * (DstOut) at the chrome's alpha, so nothing is built while it animates.
 */
private fun Modifier.spotlightFade(frame: SpotlightFrame, chrome: State<Float>, wordsTop: State<Float>): Modifier =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithCache {
        val rail = frame.railShare.coerceIn(0.05f, 0.9f)
        // How much of the art shows across the screen, with the rail on the left; mirrored for a right rail.
        // The panel starts right by the rail, so across the art is a little quieter under the rail and whole beyond it;
        // the words get the fade below.
        val stops = if (frame.wide) listOf(
            0f to 0.5f, rail to 0.62f, (rail + 0.1f).coerceAtMost(0.98f) to 1f, 1f to 1f,
        ) else listOf(0f to 0.22f, rail to 0.4f, (rail + 0.12f).coerceAtMost(0.99f) to 0.42f, 1f to 0.5f)
        val across = (if (frame.railLeft) stops else stops.map { (x, a) -> 1f - x to a }.reversed())
            .map { (x, a) -> x to Color.Black.copy(alpha = 1f - a) }.toTypedArray()
        val horizontal = Brush.horizontalGradient(*across)
        val soft = 150.dp.toPx()
        // The ink the band darkens with: black under the light words of a dark theme, white under a light theme's.
        val ink = if (Themes.live.dark) Color.Black else Color.White
        val near = 36.dp.toPx()
        onDrawWithContent {
            drawContent()
            val c = chrome.value
            if (c > 0.001f) {
                drawRect(horizontal, alpha = c, blendMode = BlendMode.DstOut)
                // The art itself darkens (or, on a light theme, pales) into the theme's ground where the words begin:
                // a long soft fall from well above them, nearly the ground by their first line, so the story and
                // facts read on any picture. It follows the words (their top, measured), not a fixed band.
                val h = size.height
                val top = wordsTop.value.takeIf { it > 0f } ?: (h * 0.55f)
                val a = ((top - soft) / h).coerceIn(0.13f, 0.96f)
                val b = ((top - near) / h).coerceIn(a + 0.01f, 0.97f)
                val d = ((top + near) / h).coerceIn(b + 0.01f, 0.98f)
                val vertical = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.2f), 0.12f to Color.Transparent,
                    a to Color.Transparent, b to Color.Black.copy(alpha = 0.55f),
                    d to Color.Black.copy(alpha = 0.84f), 1f to Color.Black.copy(alpha = 0.9f),
                )
                drawRect(vertical, alpha = c, blendMode = BlendMode.DstOut)
                // Then the art left there darkens (pales, on a light theme) the same way: on the device a bright
                // picture (Super Mario 3D Land's white sky, Star Fox's orange) still showed through the fade alone.
                val scrim = Brush.verticalGradient(
                    a to Color.Transparent, b to ink.copy(alpha = 0.42f), d to ink.copy(alpha = 0.7f), 1f to ink.copy(alpha = 0.78f),
                )
                drawRect(scrim, alpha = c)
            }
        }
    }

/**
 * Text over the art: a soft dark shadow under light words on dark themes, a soft halo of the background around dark
 * words on light ones, so either reads where a bright or busy patch of art comes through the fade.
 */
@Composable
internal fun TextStyle.overArt(): TextStyle =
    if (Themes.live.dark) onArt() else copy(shadow = Shadow(Palette.Night.copy(alpha = 0.9f), Offset.Zero, 10f))

/** The panel: the game's or app's own, cross-fading when the highlight rests on another. */
@Composable
private fun SpotPanel(st: RailState, maxH: Dp) {
    val entry = st.spotEntry ?: return
    AnimatedContent(
        entry, Modifier.fillMaxWidth(), contentKey = { it.key },
        transitionSpec = { fadeIn(Motion.fade(200)) togetherWith fadeOut(Motion.fade(120)) },
        contentAlignment = Alignment.BottomStart, label = "spotlight-panel",
    ) { e ->
        if (e.game != null) GamePanel(st, e.game, maxH) else e.item?.let { AppPanel(it) }
    }
}

private val Spaces = Regex("""\s+""")

/**
 * A game's panel, at the bottom beside the rail. Its logo (or name) stands on the art with up to three of its
 * screenshots beside it; under it the words sit straight on the art, which darkens (or pales, on a light theme) into
 * the theme's ground where they begin ([spotlightFade]): chips, the story beside the details (genres, who made and
 * released it, the players), what you've played of it, and the buttons. The buttons and the play stats keep their
 * room first; the story and details give up lines to them, so nothing is ever cut at the bottom. X opens the whole
 * story, scrolling; tapping the words does too.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GamePanel(st: RailState, game: Game, maxH: Dp) {
    val meta = game.meta
    val running = RunningGames.list.any { it.game?.key == game.key }
    val logo = remember(game.key, Store.meta) { Libraries.of(game)?.logo(game) }
    val story = remember(meta.description) { meta.description?.replace(Spaces, " ")?.trim()?.takeIf { it.isNotEmpty() } }
    val details = gameDetails(game)
    val expanded = st.expanded
    val shots by produceState(emptyList<java.io.File>(), game.key, Store.meta) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { gameShots(game) }
    }
    val l = spotLegible()
    BoxWithConstraints(Modifier.fillMaxWidth().heightIn(max = maxH)) {
        val width = maxWidth
        val logoH = if (expanded) 48.dp else (maxH * 0.24f).coerceIn(48.dp, 110.dp)
        // The details beside the story on a wide panel, under it on a narrow one (the bottom screen).
        val side = width >= 420.dp && details.isNotEmpty()
        val shotCount = if (expanded) 0 else if (width >= 640.dp) 3 else if (width >= 420.dp) 2 else 0
        CompositionLocalProvider(LocalLegible provides l) {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    Box(Modifier.weight(1f).pointerInput(game.key) { detectTapGestures { st.toggleStory() } }, contentAlignment = Alignment.BottomStart) {
                        if (logo != null) {
                            AnimatedLogo(game, maxWidth = if (shotCount > 0) width * 0.48f else width * 0.6f, maxHeight = logoH, sway = false)
                        } else {
                            Text(
                                game.title, style = (if (expanded) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displaySmall).overArt(),
                                color = Palette.Text, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    ShotStrip(shots.take(shotCount))
                }
                Spacer(Modifier.height(12.dp))
                // Where the words begin: the art falls into the ground from a little above here.
                Box(Modifier.onGloballyPositioned { st.wordsTopState.floatValue = it.positionInRoot().y }) { FactChips(game, running) }
                Spacer(Modifier.height(10.dp))
                // The story and details take what the stats and buttons below leave, and drop lines to fit it.
                BoxWithConstraints(
                    Modifier.fillMaxWidth().weight(1f, fill = false).pointerInput(game.key) { detectTapGestures { st.toggleStory() } },
                ) {
                    val room = if (maxHeight == Dp.Infinity) 220.dp else maxHeight
                    val lines = ((room - 4.dp) / 24.dp).toInt().coerceIn(1, 5)
                    val fits = ((room + 7.dp) / 47.dp).toInt().coerceAtLeast(1)
                    Column(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth()) {
                            if (story != null) Box(Modifier.weight(1.65f)) {
                                val body = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content, lineHeight = 24.sp, fontWeight = FontWeight.Medium).overArt()
                                if (expanded) {
                                    Box(Modifier.fillMaxWidth().heightIn(max = room).fadingEdges(st.story).verticalScroll(st.story)) {
                                        Text(story, style = body, color = l.text)
                                    }
                                } else {
                                    // Its first lines; the rest scrolls by itself once the highlight rests (X or a tap opens it here).
                                    ClippedStory(story, body, l.text, lines = lines, rest = st.nudges, paused = st.clean)
                                }
                            } else if (!side) {
                                Text(Tx.s(R.string.home_spotlight_no_story), style = MaterialTheme.typography.bodyMedium.overArt(), color = l.muted, maxLines = 1)
                            } else {
                                Box(Modifier.weight(1.65f)) {
                                    Text(Tx.s(R.string.home_spotlight_no_story), style = MaterialTheme.typography.bodyMedium.overArt(), color = l.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (side) {
                                Spacer(Modifier.width(22.dp))
                                DetailList(details.take(fits), Modifier.weight(1f))
                            }
                        }
                        if (!side && details.isNotEmpty() && !expanded) {
                            Spacer(Modifier.height(10.dp))
                            DetailList(details.take((fits - lines / 2).coerceAtLeast(0)), Modifier.fillMaxWidth())
                        }
                    }
                }
                if (!expanded) {
                    Spacer(Modifier.height(12.dp))
                    PlayStats(game)
                }
                Spacer(Modifier.height(12.dp))
                PanelHints(Tx.s(if (running) R.string.home_spotlight_hint_resume else R.string.home_spotlight_hint_play), menu = true, story = story != null, expanded = expanded, closes = running)
            }
        }
    }
}


/**
 * The colours of Spotlight's words: measured against the theme's own ground, which the art fades into under them
 * ([spotlightFade]), so a coloured fact stays readable on dark and light themes alike.
 */
@Composable
private fun spotLegible(): Legible {
    val t = Themes.live
    return remember(t.background, t.text, t.muted) {
        val ground = t.background.copy(alpha = 1f)
        Legible(ground, Contrast.readable(t.text, ground, t.text), Contrast.readable(t.muted, ground, t.text), t.text)
    }
}

/** Up to three of the game's screenshots and title screens, the pictures that say what playing it looks like. */
internal fun gameShots(game: Game): List<java.io.File> =
    Libraries.of(game)?.backdrops(game).orEmpty()
        .filter { it.kind == io.github.zahakj.tandem.Backdrop.Kind.Play || it.kind == io.github.zahakj.tandem.Backdrop.Kind.Title }
        .map { it.file }.distinct().take(3)

/** A short film strip of [shots] beside the logo, each a 16 : 9 frame on its own dark ground. */
@Composable
private fun ShotStrip(shots: List<java.io.File>) {
    if (shots.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (f in shots) {
            Box(Modifier.size(116.dp, 65.dp).clip(RoundedCornerShape(10.dp)).background(Palette.NightDeep)) {
                AsyncImage(f, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
    }
}

/** A game's details as label and value: every genre, who made and released it, the year, the players. */
private fun gameDetails(game: Game): List<Pair<String, String>> {
    val m = game.meta
    return buildList {
        m.genres.map(Collections::tidyGenre).distinctBy { it.lowercase() }.takeIf { it.isNotEmpty() }?.let {
            add(Tx.s(R.string.library_edit_genres) to it.joinToString(", "))
        }
        m.developer?.trim()?.takeIf { it.isNotEmpty() }?.let { add(Tx.s(R.string.library_edit_developer) to it) }
        m.publisher?.trim()?.takeIf { it.isNotEmpty() && !it.equals(m.developer?.trim(), ignoreCase = true) }?.let {
            add(Tx.s(R.string.library_edit_publisher) to it)
        }
        m.players?.trim()?.replace('-', '–')?.takeIf { it.isNotEmpty() }?.let {
            // Kept left to right in an Arabic line: "1–2" has no letters to say which way it reads, and turned to "2–1".
            add(Tx.s(R.string.library_edit_players) to "\u2066$it\u2069")
        }
    }
}

/** Label over value, each value up to two lines so long genre lists and studio names show whole. */
@Composable
private fun DetailList(details: List<Pair<String, String>>, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        for ((label, value) in details) Column {
            Text(label, style = MaterialTheme.typography.labelSmall.overArt(), color = legible().muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                value, style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Content, fontWeight = FontWeight.SemiBold).overArt(), color = legible().text,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The short facts on chips: running, the system, the year, the rating, a favourite. The longer ones (genres, names,
 * players) are in the details beside the story, where they show whole. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FactChips(game: Game, running: Boolean) {
    val meta = game.meta
    val l = legible()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        @Composable
        fun chip(text: String, color: Color) = Pill(text, Palette.readable(color), Modifier.darkChip())
        if (running) chip(Tx.s(R.string.home_spotlight_running), Palette.Mint)
        chip(game.platform.shortName, SystemColors.of(game.platform.id))
        meta.year?.let { chip("$it", Palette.Butter) }
        meta.rating?.takeIf { it > 0f }?.let { chip("★ ${"%.1f".format(it * 5)}", Palette.Peach) }
        if (meta.favorite) chip("♥", Palette.Peach)
        // The first two genres as chips too: the details beside the story list them all.
        meta.genres.map(Collections::tidyGenre).distinctBy { it.lowercase() }.take(2).forEach { chip(it, Palette.Sky) }
    }
}

/** Play time, when it was last played, how many sessions, its status and achievements: the ones there are. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayStats(game: Game) {
    val meta = game.meta
    val stats = buildList {
        playProgress(meta)?.let { add(it to Tx.s(R.string.home_spotlight_played)) }
        if (meta.lastPlayed > 0) add(ago(meta.lastPlayed) to Tx.s(R.string.home_spotlight_last_played))
        if (meta.playCount > 0) add("${meta.playCount}" to Tx.p(R.plurals.home_spotlight_sessions, meta.playCount))
        meta.playStatus?.let { add(it.label to Tx.s(R.string.home_spotlight_status)) }
        trophyChip(game)?.removePrefix("🏆 ")?.let { add(it to Tx.s(R.string.home_spotlight_achievements)) }
    }
    if (stats.isEmpty()) {
        Text(Tx.s(R.string.home_spotlight_not_played), style = MaterialTheme.typography.titleSmall.overArt(), color = legible().muted, maxLines = 1)
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        stats.forEach { (value, label) ->
            Column {
                Text(value, style = MaterialTheme.typography.titleMedium.overArt(), color = legible().text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(label, style = MaterialTheme.typography.labelSmall.overArt(), color = legible().muted, maxLines = 1)
            }
        }
    }
}

/** When a game was last played, for the other layouts' words: the same as Spotlight's. */
internal fun playedAgo(time: Long): String = ago(time)

/** "3 minutes ago", "Yesterday", or "Just now". */
private fun ago(time: Long): String {
    val now = System.currentTimeMillis()
    return if (now - time < 60_000) Tx.s(R.string.home_spotlight_just_now) else Dates.relative(time, now)
}

/** An app's panel: its name, what it is, and A to open it. */
@Composable
private fun AppPanel(item: GridItem) {
    Column(Modifier.fillMaxWidth()) {
        Text(item.title, style = MaterialTheme.typography.displaySmall.forNames().overArt(), color = Palette.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(12.dp))
        val l = spotLegible()
        CompositionLocalProvider(LocalLegible provides l) {
            Column(Modifier.fillMaxWidth()) {
                val line = item.blurb.ifEmpty { item.type }
                if (line.isNotEmpty()) {
                    Text(line, style = MaterialTheme.typography.titleMedium.overArt(), color = l.muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(12.dp))
                }
                PanelHints(Tx.s(R.string.home_spotlight_hint_open), menu = item.kind == TileKind.App, story = false, expanded = false)
            }
        }
    }
}

/** The button line under the panel. Each hint can be tapped. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PanelHints(a: String, menu: Boolean, story: Boolean, expanded: Boolean, closes: Boolean = false) {
    // Trying layouts, every one of these buttons means something else (the try-on pill says what).
    FlowRow(Modifier.awayWhileTrying(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ButtonHint("A", a, Palette.Mint)
        // A game still running: Y closes it (press twice), as everywhere on the home screen.
        if (closes) ButtonHint("Y", Tx.s(R.string.home_running_hint_close), Palette.Peach)
        else if (menu) ButtonHint("Y", Tx.s(R.string.home_spotlight_hint_menu), Palette.Butter)
        if (story && SpotlightMode.ownsX) ButtonHint("X", Tx.s(if (expanded) R.string.home_spotlight_hint_less else R.string.home_spotlight_hint_more), Palette.Sky)
    }
}

/** Spotlight's rows in Home & layout › Home screen (shown while Spotlight is the layout). */
@Composable
fun spotlightHomeSettings(): SettingSection {
    val look = Store.allSettings.look
    return SettingSection(Tx.s(R.string.home_spotlight_settings), en = "Spotlight",
        rows = listOf(
            choice(
                Tx.s(R.string.home_spotlight_rail), Glyph.Home, Palette.Lavender,
                Tx.s(R.string.home_spotlight_rail_help),
                SpotlightMode.Rails, look.spotlightRail, en = "Spotlight rail",
                look = { v -> LayoutPreview("spotlight", Modifier.fillMaxSize(), rounded = false, look = look.copy(spotlightRail = v)) },
            ) { v -> updateLook { it.copy(spotlightRail = v) } }.copy(keywords = "spotlight rail side left right mirror covers"),
            choice(
                Tx.s(R.string.home_spotlight_backdrop), Glyph.Image, Palette.Peach,
                Tx.s(R.string.home_spotlight_backdrop_help),
                SpotlightMode.Backdrops, look.spotlightBackdrop, en = "Spotlight backdrop",
                look = { v -> LayoutPreview("spotlight", Modifier.fillMaxSize(), rounded = false, look = look.copy(spotlightBackdrop = v)) },
            ) { v -> updateLook { it.copy(spotlightBackdrop = v) } }.copy(keywords = "spotlight backdrop background art hero blur cover dim wallpaper"),
            toggle(
                Tx.s(R.string.home_spotlight_motion), Glyph.Sparkle, Palette.Mint,
                Tx.s(R.string.home_spotlight_motion_help),
                look.spotlightMotion, en = "Spotlight motion",
                look = { on -> SpotlightMotionScene(on) },
            ) { v -> updateLook { it.copy(spotlightMotion = v) } }.copy(keywords = "spotlight motion zoom ken burns drift animation"),
        ),
    )
}
