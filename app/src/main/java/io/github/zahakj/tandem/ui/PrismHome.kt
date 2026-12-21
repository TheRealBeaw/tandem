package io.github.zahakj.tandem.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.imageLoader
import coil.request.ImageRequest
import coil.transform.Transformation
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Collections
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Launcher
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.MainActivity
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Store
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val PRISM = "prism"

internal val prismPageMs: Int get() = if (Motion.style == AnimationStyle.Minimal) 80 else 110

internal object PrismMemory {
    private fun itemRoute(category: String) = "home:prism:$category"
    val category: String? get() = FocusMemory.get("home:prism")
    fun item(category: String): String? = FocusMemory.get(itemRoute(category))
    fun remember(category: String, item: String?) {
        FocusMemory.remember("home:prism", category)
        if (item != null) FocusMemory.remember(itemRoute(category), item)
    }
}

private class PrismCategory(
    val key: String,
    val name: String,
    val glyph: Glyph,
    val entries: List<HomeEntry>,
) {
    fun index(key: String?): Int = when {
        key == null -> 0
        entries is PrismGames -> entries.index(key)
        else -> entries.indexOfFirst { it.key == key }.coerceAtLeast(0)
    }
}

// A system can hold thousands of ROMs. Only construct HomeEntries for the visible window.
private class PrismGames(
    private val system: HomeEntry, browse: String, private val context: Context,
) : AbstractList<HomeEntry>() {
    private val folder = system.copy(title = browse, subtitle = system.title)
    private val indices = HashMap<String, Int>(system.games.size).apply {
        system.games.forEachIndexed { i, game -> put(game.key, i) }
    }
    override val size get() = system.games.size + 1
    fun index(key: String) = if (key == folder.key) lastIndex else indices[key] ?: 0

    override fun get(index: Int): HomeEntry {
        if (index == lastIndex) return folder
        val game = system.games[index]
        return HomeEntry(
            game.key, game.title, game.platform.name, game.platform.shortName, system.color,
            emptyList(), null, Selected.GameItem(game), game,
        ) { Launcher.launch(context, game) }
    }
}

// A page keeps only the visible scroll state, not another navigation or focus owner.
private class PrismPage(
    val category: PrismCategory,
    val system: HomeEntry?,
    val itemIndex: Int,
    val railIndex: Int,
    val categoryPosition: State<Float>,
    val gamePosition: State<Float>,
    val categories: List<PrismCategory>,
    val systems: List<HomeEntry>,
)

// Retarget the same spring on repeats. Reading its position in layers keeps frames out of composition.
@Composable
private fun prismPosition(axis: Any, index: Int, still: Boolean): State<Float> = key(axis) {
    val stiffness = if (Motion.style == AnimationStyle.Minimal) 1100f else 340f
    animateFloatAsState(
        index.toFloat(), if (still) snap() else spring(0.96f, stiffness, 0.002f),
        visibilityThreshold = 0.002f, label = "prism-glide",
    )
}

private fun ease(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun prismThumbWidth(w: Dp, h: Dp) = minOf(w * 0.28f, h * 0.38f)

// Warm just the remembered game's local images in Tandem's existing cache. The effect
// is cancelled as soon as the highlight moves or the console opens.
@Composable
private fun PreparePrismEntry(entry: HomeEntry, w: Dp, h: Dp) {
    val library = (entry.selected as? Selected.System)?.library ?: return
    val context = LocalContext.current
    val slot = LocalScreenSlot.current
    val rtl = isRtl
    val thumbPx = tilePx(prismThumbWidth(w, h))
    val logoPx = tilePx(h * 0.72f).coerceAtMost(960)
    val size = prismBackdropSize(w, h)
    LaunchedEffect(entry, slot, rtl, thumbPx, logoPx, size) {
        val key = PrismMemory.item(entry.key)
        if (key == entry.key) return@LaunchedEffect // Browse library
        delay(180)
        val loader = context.imageLoader
        withContext(Dispatchers.IO) {
            val game = key?.let { entry.games.lastOrNull { it.key == key } }
                ?: entry.games.firstOrNull() ?: return@withContext
            val art = library.keyArt(game)
            (art ?: library.box(game))?.let { loader.execute(sizedRequest(context, it, thumbPx)) }
            library.logo(game)?.let {
                loader.execute(prismLogoRequest(context, it, logoPx, Images.stampOf(it.path)))
            }
            (library.pinned(game, bottom = slot == ScreenSlot.Bottom) ?: art)?.let {
                loader.execute(prismBackdropRequest(context, it, size, rtl, Images.stampOf(it.path)))
            }
        }
    }
}

/** Where Prism's lists sit: the start half (mirrored in right to left), below the rail's top. */
private val PrismListsStart = androidx.compose.ui.geometry.Rect(0f, 0.25f, 0.45f, 0.9f)

@Composable
internal fun PrismHome(entries: List<HomeEntry>) {
    // Keep navigation and rendering in one composition, including after the spring keys change.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        PrismContent(entries, maxWidth, maxHeight)
    }
}

@Composable
private fun PrismContent(entries: List<HomeEntry>, w: Dp, h: Dp) {
    val context = LocalContext.current
    val apps = Tx.s(R.string.home_apps_title)
    val browse = Tx.s(R.string.home_prism_system_library)
    val appsColor = Palette.Sky
    val recent = Tx.s(R.string.home_shelves_continue)
    val library = Tx.s(R.string.home_shelves_systems)
    val collections = Tx.s(R.string.home_shelves_collections)
    val categories = remember(entries, recent, library, collections, apps, appsColor) {
        buildList {
            val continuing = entries.filter { it.game != null }
            val consoles = entries.filter { it.selected is Selected.System || it.selected is Selected.Setting }
            val groups = entries.filter { it.selected is Selected.Group }
            if (continuing.isNotEmpty()) add(PrismCategory("continue", recent, Glyph.History, continuing))
            if (consoles.isNotEmpty()) add(PrismCategory("systems", library, Glyph.Gamepad, consoles))
            if (groups.isNotEmpty()) add(PrismCategory("collections", collections, Glyph.Layers, groups))
            add(PrismCategory("apps", apps, Glyph.Dots9, listOf(
                HomeEntry("apps", apps, "", "", appsColor, emptyList(), null, Selected.Home) { Nav.go(Route.Apps) },
            )))
        }
    }
    val route = Route.Home.key
    val target = rememberFocusTarget(route, listOf(PRISM))
    var focused by remember { mutableStateOf(false) }
    var pickedCategory by remember { mutableStateOf(PrismMemory.category) }
    var pickedItem by remember { mutableStateOf(PrismMemory.item(pickedCategory.orEmpty())) }
    val system = entries.firstOrNull { it.key == pickedCategory && it.selected is Selected.System }
    val rootKey = if (system != null) "systems" else pickedCategory
    val categoryIndex = categories.indexOfFirst { it.key == rootKey }.takeIf { it >= 0 }
        ?: categories.indexOfFirst { it.key == "systems" }.coerceAtLeast(0)
    val root = categories[categoryIndex]
    val category = remember(system, root, browse, context) {
        if (system == null) root else PrismCategory(
            system.key, system.title, Glyph.Folder, PrismGames(system, browse, context),
        )
    }
    val itemIndex = category.index(pickedItem)
    val item = remember(category, itemIndex) { category.entries[itemIndex] }
    val still = Themes.still || Store.settings.reduceMotion
    val systems = remember(entries) { entries.filter { it.selected is Selected.System } }
    val systemIndex = systems.indexOfFirst { it.key == system?.key }
    val railIndex = if (system == null) categoryIndex else systemIndex
    val categoryPosition = prismPosition(system != null, railIndex, still)
    val gamePosition = prismPosition(category.key, itemIndex, still)
    val page = PrismPage(category, system, itemIndex, railIndex, categoryPosition, gamePosition, categories, systems)
    val games = system != null
    if (!games && item.selected is Selected.System && focused && Nav.route == Route.Home &&
        !Nav.overlayOpen && Layers.top == null && !TopBarFocus.held) {
        PreparePrismEntry(item, w, h)
    }
    val depth = remember { Animatable(if (games) 1f else 0f) }
    var outgoing by remember { mutableStateOf<PrismPage?>(null) }
    // Two inputs can arrive before the next frame. Never draw a second copy of the live list
    // if a pending navigation was superseded before it reached the screen.
    val previous = outgoing?.takeIf { (it.system != null) != games }
    LaunchedEffect(games, still, outgoing) {
        val end = if (games) 1f else 0f
        if (still || previous == null) {
            depth.snapTo(end)
        } else {
            // Each layer eases its own part of the motion. Keep the shared clock linear so
            // the fades don't bunch up, and retrace only the distance travelled on Back.
            val remaining = (prismPageMs * abs(end - depth.value)).roundToInt()
            depth.animateTo(end, tween(remaining, easing = LinearEasing))
        }
        outgoing = null
    }
    val direction = if (startSign > 0) 1 else -1
    val swipeStep = with(LocalDensity.current) { 34.dp.toPx() }

    fun select(group: PrismCategory, entry: HomeEntry) {
        pickedCategory = group.key
        pickedItem = entry.key
        PrismMemory.remember(group.key, entry.key)
    }
    fun enterSystem(entry: HomeEntry) {
        if (system == null && !still) outgoing = page
        PrismMemory.remember(root.key, entry.key)
        pickedCategory = entry.key
        pickedItem = PrismMemory.item(entry.key)
        PrismMemory.remember(entry.key, pickedItem)
    }
    fun openItem() {
        if (system == null && item.selected is Selected.System) {
            enterSystem(item)
            Sounds.select()
        } else item.open()
    }
    fun moveCategory(delta: Int) {
        if (system != null) {
            val current = systems.indexOfFirst { it.key == pickedCategory }
            if (current >= 0) systems.getOrNull(current + delta)?.let { enterSystem(it); Sounds.move() }
            return
        }
        val current = categories.indexOfFirst { it.key == pickedCategory }.takeIf { it >= 0 } ?: categoryIndex
        val next = categories.getOrNull(current + delta) ?: return
        val remembered = PrismMemory.item(next.key)
        select(next, next.entries[next.index(remembered)])
        Sounds.move()
    }
    val press = remember { TilePress() }
    fun leaveSystem(entry: HomeEntry) {
        press.pressed = false
        if (!still) outgoing = page
        select(root, entry)
        Sounds.back()
    }
    // With the library on the lower screen, Home can register its default Back handler later.
    val canLeave = system != null && GroupPaging.free && !TopBarFocus.held
    PriorityBack(canLeave) {
        if (system != null) leaveSystem(system)
    }
    // The activity owns controller Back even when Prism is displayed on the other screen.
    if (canLeave && focused) {
        val activity = LocalOnBackPressedDispatcherOwner.current as? MainActivity
        DisposableEffect(activity) {
            activity?.prismBackOnPress = true
            onDispose { activity?.prismBackOnPress = false }
        }
    }
    fun moveItem(delta: Int, repeat: Boolean = false) {
        // Several repeat events can arrive before the next composition.
        val next = category.entries.getOrNull(category.index(pickedItem) + delta)
        if (next != null) {
            select(category, next)
            Sounds.move()
        } else if (delta < 0 && !repeat) {
            TopBarFocus.enter()
        }
    }

    val swipeItem by rememberUpdatedState<(Int) -> Unit>({ moveItem(it) })
    val swipeCategory by rememberUpdatedState<(Int) -> Unit>({ moveCategory(it) })
    LaunchedEffect(focused, item.selected) {
        if (focused) Selection.follow { Selection.current = item.selected }
    }
    InterceptButtons(focused) { button ->
        if (!GroupPaging.free) return@InterceptButtons false
        when (button) {
            Button.L1, Button.R1 -> { moveCategory(if (button == Button.R1) 1 else -1); true }
            else -> false
        }
    }

    Box(
        Modifier.fillMaxSize()
            .takesFocus(route, PRISM, target == PRISM)
            .onFocusChanged {
                focused = it.isFocused
                if (focused) FocusMemory.remember(route, PRISM) else press.pressed = false
            }
            .onKeyEvent { event ->
                val down = event.type == KeyEventType.KeyDown
                when (event.key) {
                    Key.DirectionLeft, Key.DirectionRight -> {
                        if (down) moveCategory((if (event.key == Key.DirectionRight) 1 else -1) * direction)
                        true
                    }
                    Key.DirectionUp, Key.DirectionDown -> {
                        if (down) moveItem(if (event.key == Key.DirectionDown) 1 else -1, event.nativeKeyEvent.repeatCount > 0)
                        true
                    }
                    else -> {
                        val handled = tileKey(event, press, ::openItem, null)
                        // Enter a console on the first down. Disarm the shared tile press so
                        // repeats and the matching release cannot launch the highlighted game.
                        if (handled && down && event.nativeKeyEvent.repeatCount == 0 &&
                            system == null && item.selected is Selected.System) {
                            press.pressed = false
                            enterSystem(item)
                            Sounds.select()
                        }
                        handled
                    }
                }
            }
            .focusable()
    ) {
        val axis = w * 0.228f
        val railY = h * 0.355f
        val selectedY = h * 0.618f
        val accent = lerp(Palette.highlightFor(item.color), Color.White, 0.25f)
        Box(Modifier.fillMaxSize().clipToBounds()) {
            PrismAtmosphere(item, accent, still, focused, w, h, railY, axis, selectedY)
            // A soft dark band under the lists, deepest at the rail and gone by the far side, so the white names and
            // counts read on a bright wallpaper as well as a dark one.
            // Over bright art (measured, ArtSpot) a second band of the art's own dark colour joins it, as deep as the
            // art behind the lists needs; on dark art the band is as it was.
            val bandSpot = rememberArtSpot(PrismListsStart)
            Box(Modifier.fillMaxSize().placeArtSpot(bandSpot).then(remember(bandSpot, direction) { Modifier.drawWithCache {
                val band = listOf(Color.Black.copy(alpha = 0.5f), Color.Black.copy(alpha = 0.28f), Color.Transparent)
                val base = Brush.horizontalGradient(if (direction > 0) band else band.reversed())
                val ink = bandSpot.shade ?: Color.Black
                val more = listOf(ink.copy(alpha = 0.45f), ink.copy(alpha = 0.3f), ink.copy(alpha = 0f))
                val extra = Brush.horizontalGradient(if (direction > 0) more else more.reversed())
                onDrawBehind {
                    drawRect(base)
                    val a = bandSpot.need
                    if (a > 0.004f) drawRect(extra, alpha = a)
                }
            } }))
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(swipeStep, direction) {
                        var drag = 0f
                        detectHorizontalDragGestures(onDragStart = { drag = 0f }) { _, distance ->
                            drag += distance
                            if (abs(drag) >= swipeStep * 1.5f) {
                                swipeCategory((if (drag < 0f) 1 else -1) * direction)
                                drag = 0f
                            }
                        }
                    }
                    .pointerInput(swipeStep) {
                        var drag = 0f
                        detectVerticalDragGestures(onDragStart = { drag = 0f }) { _, distance ->
                            drag += distance
                            if (kotlin.math.abs(drag) >= swipeStep) {
                                swipeItem(if (drag < 0f) 1 else -1)
                                drag = 0f
                            }
                        }
                    },
            ) {
                // Keep both lists only for the duration of the handoff. Only the live one handles input.
                for (layer in listOfNotNull(previous, page)) {
                    key(layer.system != null) {
                        layer.Draw(w, h, axis, railY, selectedY, direction, accent, depth.asState(),
                            interactive = layer === page, still = still,
                            choose = { select(category, it) }, openItem = ::openItem,
                            back = ::leaveSystem, switch = ::moveCategory)
                    }
                }
            }
        }
    }
}

@Composable
private fun PrismPage.Draw(
    w: Dp, h: Dp, axis: Dp, railY: Dp, selectedY: Dp, direction: Int, accent: Color,
    depth: State<Float>, interactive: Boolean, still: Boolean,
    choose: (HomeEntry) -> Unit, openItem: () -> Unit, back: (HomeEntry) -> Unit, switch: (Int) -> Unit,
) {
    fun Modifier.pageClick(action: () -> Unit) = if (interactive) clickable(onClick = action) else this
    val thumbnails = system != null || category.key == "continue"
    val gameWindow by remember(gamePosition, category) {
        derivedStateOf { prismWindow(gamePosition.value, category.entries.lastIndex, before = 3, after = 4) }
    }
    val games = system != null
    val pitch = w * if (games) 0.146f else 0.18f
    val homeIconSize = minOf(w * 0.18f * 0.86f, h * 0.16f)
    val iconSize = if (games) minOf(pitch * 0.86f, h * 0.134f) else homeIconSize
    // Raise the selected console first, then reveal its game stack and caption.
    fun reveal(lag: Float) = if (!games) 1f else ease((depth.value - lag) / (1f - lag))
    val step = h * if (thumbnails) 0.132f else 0.112f
    val previousY = h * if (thumbnails) 0.196f else 0.182f
    val nextY = h * 0.808f
    // Keep the same speed on both sides of every slot, including the wider gap at the rail.
    fun rowY(d: Float) = selectedY + step * d +
        (nextY - selectedY - step) * ease(d) - (selectedY - previousY - step) * ease(-d)
    val textX = w * 0.35f
    val textSize = with(LocalDensity.current) { (h * 0.042f).toSp() }
    val label = MaterialTheme.typography.bodyMedium.copy(
        fontSize = textSize, lineHeight = textSize * 1.15f,
        shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 1.5f), 10f),
    )
    val railCount = if (games) systems.size else categories.size
    val headerStart = w - headerSystemBarWidth() - 24.dp
    val railWindow by remember(categoryPosition, railCount) {
        derivedStateOf { prismWindow(categoryPosition.value, railCount - 1, 4, 8) }
    }
    if (thumbnails) {
        val thumbWidth = prismThumbWidth(w, h)
        val thumbHeight = thumbWidth / 1.86f
        val thumbLeft = axis - thumbWidth / 2
        val titleX = axis + thumbWidth / 2 + w * 0.028f
        for (index in gameWindow) {
            val entry = remember(category, index) { category.entries[index] }
            key(category.key, entry.key) {
                val active = index == itemIndex
                PrismThumbnail(entry, thumbWidth, { 1f - ease(abs(index - gamePosition.value)) },
                    Modifier.size(thumbWidth, thumbHeight)
                    .graphicsLayer {
                        val d = index - gamePosition.value
                        val page = (railIndex - categoryPosition.value).coerceIn(-1f, 1f)
                        val distance = ease(abs(d))
                        translationX = direction * (thumbLeft + pitch * page * 0.55f).toPx()
                        val show = reveal(0.04f * abs(d).coerceAtMost(3f))
                        translationY = (rowY(d) - thumbHeight / 2 + h * 0.055f * (1f - show)).toPx()
                        scaleX = (1f - 0.39f * distance) * (0.88f + 0.12f * show)
                        scaleY = scaleX
                        alpha = show * (1f - 0.25f * ease(-d)) * (1f - 0.55f * abs(page))
                    }.focusProperties { canFocus = false }
                    .pageClick {
                        if (active) openItem() else choose(entry)
                    })
            }
        }
        val front by remember(category, gamePosition) {
            derivedStateOf { gamePosition.value.roundToInt().coerceIn(category.entries.indices) }
        }
        val caption = remember(category, front) { category.entries[front] }
        PrismGameCaption(caption, label, accent, h, still, Modifier
            .offset(x = titleX, y = selectedY - h * 0.138f)
            .width(w - titleX).height(h * 0.276f)
            .graphicsLayer {
                val d = (front - gamePosition.value).coerceIn(-0.5f, 0.5f)
                val show = reveal(0f)
                alpha = show * (1f - ease(abs(d) * 2f) * 0.68f)
                translationX = direction * (w * 0.04f * (1f - show)).toPx()
                translationY = (h * 0.069f * d).toPx()
            }.focusProperties { canFocus = false }.pageClick { openItem() })
        if (system != null) {
            GlyphIcon(Glyph.Back, Color.White, Modifier
                .offset(x = (thumbLeft - step) / 2, y = selectedY - step / 2)
                .size(step).graphicsLayer { alpha = reveal(0.35f) }
                .focusProperties { canFocus = false }.pageClick { back(system) }
                .padding(step * 0.24f))
        }
    } else {
        val left = axis - iconSize / 2
        val right = w * 0.925f
        for (index in gameWindow) {
            val entry = remember(category, index) { category.entries[index] }
            key(category.key, entry.key) {
                val end = if (index < itemIndex) {
                    val limit = if (index == itemIndex - 1) w * 0.62f else headerStart
                    minOf(right, limit).coerceAtLeast(textX)
                } else right
                Row(
                    Modifier.width(end - left).height(iconSize).graphicsLayer {
                        val d = index - gamePosition.value
                        val page = (railIndex - categoryPosition.value).coerceIn(-1f, 1f)
                        val hide = ease(depth.value / 0.55f)
                        translationX = direction * (left + pitch * page * 0.55f - w * 0.036f * hide).toPx()
                        translationY = (rowY(d) - iconSize / 2).toPx()
                        val dim = if (d < 0) 0.48f else 0.65f
                        alpha = (1f - hide) * (1f - (1f - dim) * ease(abs(d))) * (1f - 0.55f * abs(page))
                    }.focusProperties { canFocus = false }
                        .padding(vertical = if (index == itemIndex) 0.dp else ((iconSize - step) / 2).coerceAtLeast(0.dp))
                        .pageClick {
                            if (index == itemIndex) openItem() else choose(entry)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(textX - left), contentAlignment = Alignment.CenterStart) {
                        val icon = Modifier.requiredSize(iconSize).graphicsLayer {
                            val distance = ease(abs(index - gamePosition.value))
                            scaleX = 1f - distance * 0.39f
                            scaleY = scaleX
                            if (index == itemIndex) alpha = 1f - ease(depth.value / 0.10f)
                        }
                        when (val selected = entry.selected) {
                            is Selected.System -> SystemIcon(selected.library.platform, iconSize, icon)
                            is Selected.Group -> CollectionIcon(entry.key.removePrefix("col:"), entry.title, entry.color, iconSize, icon)
                            else -> GlyphIcon(category.glyph, Color.White, icon)
                        }
                    }
                    val distance = { ease(abs(index - gamePosition.value)) }
                    val showCounts = end == right && entry.games.isNotEmpty()
                    Box(Modifier.weight(1f)) {
                        Text(if (entry.selected is Selected.System) entry.short else entry.title,
                            Modifier.graphicsLayer { alpha = distance() }, color = Color.White, style = label,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Column(Modifier.graphicsLayer { alpha = 1f - distance() }) {
                            Text(entry.title, color = Color.White, style = label.copy(
                                fontSize = textSize * 1.26f, lineHeight = textSize * 1.38f,
                                fontWeight = FontWeight.SemiBold).forNames(),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (entry.subtitle.isNotBlank()) {
                                Text(entry.subtitle, color = lerp(entry.color, Color.White, 0.45f),
                                    style = label.copy(fontSize = textSize * 0.82f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (end == right) {
                        if (showCounts) Text(entry.games.size.toString(), Modifier.graphicsLayer {
                            alpha = distance()
                        }, color = Color.White, style = label)
                        Text("  " + if (direction > 0) "\u203a" else "\u2039", color = Color.White, style = label)
                    }
                }
            }
        }
    }
    for (index in railWindow) {
        key(games, index) {
            Column(
                Modifier.width(pitch).graphicsLayer {
                    val travel = ease(depth.value)
                    val spread = if (games) 0.76f + 0.24f * travel else 1f + 0.20f * travel
                    translationX = direction * (axis + pitch * (index - categoryPosition.value) * spread - pitch / 2).toPx()
                    translationY = (railY - iconSize / 2).toPx()
                    if (!games) alpha = 1f - ease(depth.value / 0.54f)
                }.focusProperties { canFocus = false }
                    .pageClick { switch(index - railIndex) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val icon = Modifier.size(iconSize).graphicsLayer {
                    val distance = ease(abs(index - categoryPosition.value))
                    val carry = games && index == railIndex
                    val lift = if (carry) 1f - ease(depth.value) else 0f
                    translationY = ((selectedY - railY) * lift).toPx()
                    scaleX = (1f - 0.25f * distance) * (1f + (homeIconSize / iconSize - 1f) * lift)
                    scaleY = scaleX
                    alpha = (1f - 0.38f * distance) * if (carry) 1f else reveal(0.18f)
                }
                if (games) {
                    val console = systems[index].selected as Selected.System
                    SystemIcon(console.library.platform, iconSize, icon)
                } else GlyphIcon(categories[index].glyph, Color.White, icon)
                Text(if (games) systems[index].short else categories[index].name, Modifier.graphicsLayer {
                    alpha = reveal(0.55f) * (1f - ease(1.45f * abs(index - categoryPosition.value)))
                }, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = label.copy(fontSize = textSize * 0.78f))
            }
        }
    }
    if (system != null && itemIndex < system.games.size) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomEnd) {
            PrismIndex(itemIndex, system.games.size, gamePosition, accent, label,
                Modifier.padding(end = w * 0.045f, bottom = h * 0.045f).graphicsLayer { alpha = reveal(0.35f) })
        }
    }
}

@Composable
private fun PrismThumbnail(entry: HomeEntry, width: Dp, emphasis: () -> Float, modifier: Modifier) {
    val shape = RoundedCornerShape(13)
    val game = entry.game
    val art = remember(game, game?.meta, Libraries.all) {
        game?.let { Libraries.of(it)?.run { keyArt(it) ?: box(it) } }
    }
    Box(modifier.clip(shape).background(lerp(Palette.NightDeep, entry.color, 0.26f)), contentAlignment = Alignment.Center) {
        when {
            art != null -> AsyncImage(rememberSizedRequest(art, tilePx(width)), null,
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            game != null -> PlainGameArt(game, Modifier.fillMaxSize())
            else -> {
                entry.hero?.let {
                    AsyncImage(rememberSizedRequest(it, tilePx(width)), null, Modifier.fillMaxSize(),
                        alpha = 0.28f, contentScale = ContentScale.Crop)
                }
                GlyphIcon(Glyph.FolderOpen, Color.White, Modifier.fillMaxHeight(0.56f).aspectRatio(1f))
            }
        }
        // The outline travels with the image. It never jumps ahead of the animated highlight.
        Spacer(Modifier.matchParentSize().graphicsLayer { alpha = 0.14f + 0.86f * emphasis() }
            .border(2.dp, Brush.verticalGradient(listOf(Color.White, lerp(entry.color, Color.White, 0.52f))), shape))
    }
}

// Some logo files are a small wordmark on a full-size transparent canvas. Crop just the
// bounded display copy on Coil's worker and cache it separately from the original art.
private class PrismLogoTrim(stamp: Int) : Transformation {
    override val cacheKey = "prism-logo:$stamp"

    override suspend fun transform(input: Bitmap, size: coil.size.Size): Bitmap {
        val bounds = checkNotNull(WebArt.opaqueBounds(input)) { "Empty logo" }
        return Bitmap.createBitmap(input, bounds.left, bounds.top, bounds.width(), bounds.height()).onGpu()
    }
}

private fun prismLogoRequest(context: Context, file: File, px: Int, stamp: Int) =
    ImageRequest.Builder(context).data(file).size(px).scale(coil.size.Scale.FIT)
        .allowHardware(false).transformations(PrismLogoTrim(stamp)).build()

@Composable
private fun PrismGameTitle(entry: HomeEntry, label: TextStyle, h: Dp, still: Boolean) {
    val game = entry.game
    val library = game?.let { Libraries.of(it) }
    var logo by remember(library) { mutableStateOf<File?>(null) }
    var checked by remember(library) { mutableStateOf(game == null || library == null) }
    LaunchedEffect(library) {
        if (game != null && library != null) {
            // The cutout check can read an image header and decode a small bitmap.
            logo = withContext(Dispatchers.IO) { library.logo(game) }
            checked = true
        }
    }
    val state = logo?.let { file ->
        val context = LocalContext.current
        val px = tilePx(h * 0.72f).coerceAtMost(960)
        val stamp = Images.stampOf(file.path)
        val request = remember(context, file, px, stamp) {
            prismLogoRequest(context, file, px, stamp)
        }
        rememberAsyncImagePainter(request).state
    }
    // Reserve the title slot while resolving local art so text doesn't flash before every logo.
    val fallback = checked && (state == null || state is AsyncImagePainter.State.Error)
    val visible = animateFloatAsState(if (fallback || state is AsyncImagePainter.State.Success) 1f else 0f,
        if (still) snap() else tween(100), label = "prism-logo")
    Box(Modifier.padding(end = 12.dp).fillMaxWidth().height(h * 0.135f).graphicsLayer { alpha = visible.value },
        contentAlignment = Alignment.CenterStart) {
        if (state is AsyncImagePainter.State.Success) {
            Image(state.painter, entry.title, Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit, alignment = Alignment.CenterStart)
        } else if (fallback) {
            Text(entry.title, color = Color.White, style = label.copy(fontSize = label.fontSize * 1.26f,
                    lineHeight = label.fontSize * 1.36f, fontWeight = FontWeight.SemiBold).forNames(),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PrismGameCaption(entry: HomeEntry, label: TextStyle, accent: Color, h: Dp, still: Boolean, modifier: Modifier) {
    val meta = entry.game?.meta
    val small = label.copy(fontSize = label.fontSize * 0.82f, lineHeight = label.fontSize)
    val facts = listOfNotNull(meta?.year?.toString(), meta?.genres?.firstOrNull()?.let { Collections.tidyGenre(it) },
        meta?.developer?.trim()?.ifEmpty { null }).joinParts()
    Column(modifier, verticalArrangement = Arrangement.Center) {
        if (facts.isNotBlank()) {
            Text(facts, Modifier.padding(end = 12.dp, bottom = h * 0.008f),
                color = accent, style = small.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        key(entry.game?.key, entry.game?.meta?.logo) { PrismGameTitle(entry, label, h, still) }
        Spacer(Modifier.fillMaxWidth().padding(vertical = h * 0.014f).height(1.dp).mirroredInRtl()
            .background(Brush.horizontalGradient(listOf(Color.White, accent, accent.copy(alpha = 0f)))))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(h * 0.014f)) {
            if (meta != null) {
                GlyphIcon(Glyph.Clock, accent, Modifier.size(h * 0.037f))
                val time = if (meta.playSeconds > 0) formatPlayTime(meta.playSeconds) else Tx.p(R.plurals.menus_time_short_minutes, 0)
                Text(Tx.s(R.string.home_prism_play_time, Tx.s(R.string.screens_fact_play_time), time),
                    color = Color.White, style = small, maxLines = 1, overflow = TextOverflow.Ellipsis)
                meta.rating?.let {
                    Spacer(Modifier.width(h * 0.01f))
                    GlyphIcon(Glyph.Star, Palette.Butter, Modifier.size(h * 0.036f))
                    Text("%.1f".format(Lang.locale, it * 5), color = Color.White, style = small, maxLines = 1)
                }
                if (meta.favorite) GlyphIcon(Glyph.Heart, Palette.Peach, Modifier.size(h * 0.037f))
            } else {
                Text(entry.subtitle, color = Color.White, style = small, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PrismIndex(index: Int, count: Int, position: State<Float>, accent: Color, label: TextStyle, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.width(78.dp).height(10.dp).mirroredInRtl()) {
            val y = center.y
            val x = size.width * (position.value.coerceIn(0f, (count - 1).toFloat()) + 0.5f) / count
            drawLine(Color.White.copy(alpha = 0.28f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            drawLine(accent, Offset(0f, y), Offset(x, y), 1.dp.toPx())
            drawCircle(accent.copy(alpha = 0.3f), 5.dp.toPx(), Offset(x, y))
            drawCircle(Color.White, 2.5.dp.toPx(), Offset(x, y))
        }
        Text("${index + 1} / $count", color = Color.White, style = label.copy(fontSize = label.fontSize * 0.80f))
    }
}

private fun prismWindow(position: Float, last: Int, before: Int, after: Int): IntRange {
    val center = position.roundToInt()
    return (center - before).coerceAtLeast(0)..(center + after).coerceAtMost(last)
}
