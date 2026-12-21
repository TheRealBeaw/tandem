package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/*
 * The Y menus (game, view, icon grid tile, dock app): the highlighted thing lifts out of
 * where it sits and grows a little over a blurred, dimmed screen, its name under it, with a short floating list of
 * actions beside it (icon + label rows; the highlighted row glows with a gradient outline). Primary actions come
 * first; the rest sit under "More…", which scrolls on a short screen. B steps back (More → main → closed) and the
 * item settles back into its place.
 */

/** One action in a Y menu. */
class MenuAction(
    val id: String,
    val label: String,
    val glyph: Glyph? = null,
    val color: Color = Palette.Mint,
    /** A short value shown on the right ("On", "Bottom screen"). */
    val value: String? = null,
    /** Listed under More… instead of the main list. */
    val more: Boolean = false,
    val icon: TIcon? = null,
    /** A second, quieter line under the label ("System · 12 games"). */
    val sub: String? = null,
    /** A picture in place of the glyph (a cover, a system icon), clipped to the icon's rounded square. */
    val art: (@Composable () -> Unit)? = null,
    /** Called when the row is highlighted. */
    val onFocus: (() -> Unit)? = null,
    /** What [value] means, shown when the row is long-pressed (touch has no other way to ask). */
    val help: String? = null,
    /** Can't be undone: the row acts only when A (or a finger) is held until its ring fills (HoldConfirm.kt). */
    val hold: Boolean = false,
    /** A choice: Left and Right step back and forward through it (-1, 1), and its value shows ◂ ▸. */
    val step: ((Int) -> Unit)? = null,
    /**
     * Every option of a choice: A opens them as a page of the menu (the chosen one ticked) instead of running
     * [onClick], so the options are in sight rather than stepped through blind. Left and Right still [step].
     */
    val choices: List<MenuChoice>? = null,
    /**
     * A group (New ›, Sort › in a compact menu): A opens these as the menu's second level, sliding in where the list
     * is, instead of running [onClick].
     */
    val children: List<MenuAction>? = null,
    /**
     * A small picture of the value in place of [value]'s chip (the edit screen's Look rows: the artwork, a colour
     * swatch, the hero, the logo), drawn in the given height. Lists other than the lift's and the edit screen's show
     * [value] instead.
     */
    val preview: (@Composable (Dp) -> Unit)? = null,
    val onClick: () -> Unit,
) {
    /** The same action doing [click] on A. */
    fun withClick(click: () -> Unit) = MenuAction(id, label, glyph, color, value, more, icon, sub, art, onFocus, help, hold, step, choices, children, preview, click)
}

/** One option of a choice in a Y menu ([MenuAction.choices]): picking it runs [pick] and goes back to the list. */
class MenuChoice(
    val label: String,
    val selected: Boolean,
    val sub: String? = null,
    val glyph: Glyph? = null,
    val art: (@Composable () -> Unit)? = null,
    val pick: () -> Unit,
)

/** A page shown in place of the actions (picking a folder), with its own Back. */
class MenuPage(val title: String, val actions: List<MenuAction>, val onBack: () -> Unit)

/** What a Y menu shows. [art] draws the lifted item (it is clipped to a rounded shape). */
class MenuSpec(
    val routeKey: String,
    val title: String,
    val subtitle: String?,
    val color: Color,
    val actions: List<MenuAction>,
    val page: MenuPage? = null,
    /** The lifted item's shape: square tiles, tall boxes, wide cards. */
    val aspect: Float = 1f,
    /**
     * The icon grid's lift (LiftMenu.kt): the item grows where it sits, and a short card of a few actions (and groups
     * that open in place) floats beside it, with Pip sitting on it. False: the full list beside the item.
     */
    val compact: Boolean = false,
    /** How Pip shows on a compact menu: sitting on the card's top edge, smaller on an item, bigger on an empty spot. */
    val pip: PipPeek = PipPeek.Small,
    /** A line under a compact menu's first level, after the Options button's hint ("Hold to move"). */
    val footer: String? = null,
    /** A compact menu lifts the item and names it; false for an empty spot, where only the card (and Pip) shows. */
    val showItem: Boolean = true,
    val art: @Composable () -> Unit,
)

/** Pip on a compact menu. */
enum class PipPeek { None, Small, Big }

object ActionMenu {
    /** Where the highlighted item is on screen (set by cards and tiles as they take focus). */
    var origin: LayoutCoordinates? = null
    /** The highlighted item's corner radius as a share of its width, for the lift. */
    var originRound: Float = 0.16f

    /** How blurred the screen behind a Y menu is (0..1). Each source owns its own value; [menuBackdrop] uses the largest. */
    val depth = mutableFloatStateOf(0f)
    /** The Start panel's share of the blur, kept apart so one closing popup can never leave the other's blur behind. */
    val panelDepth = mutableFloatStateOf(0f)

    /** What [menuBackdrop] recorded of the app's screens (Android 12 and up), drawn again over the Start panel drawn ahead. */
    var screens: androidx.compose.ui.graphics.layer.GraphicsLayer? = null

    /**
     * Each screen's wallpaper as last drawn ([recordWallpaper]), drawn under [screens] over the Start panel drawn ahead:
     * the screens alone are see-through wherever a layout draws straight on the wallpaper (the icon grid between its
     * tiles), and the panel showed there.
     */
    val wallpapers = mutableMapOf<ScreenSlot, androidx.compose.ui.graphics.layer.GraphicsLayer>()

    /** The choice whose options the open Y menu shows ([MenuAction.choices]), by action id; null on its lists. */
    var choosing by mutableStateOf<String?>(null)

    /** The group open in a compact menu ([MenuAction.children]), by action id; null on its first level. */
    var group by mutableStateOf<String?>(null)

    /** Closes every Y menu (Home pressed, a launch). */
    fun dismiss() {
        Nav.menuFor = null; Nav.groupMenu = false; choosing = null; group = null
        IconGrid.menu = null; IconGrid.choosingFolder = false
        Panels.appMenu = null
    }

    /** Remembers [coords] as the place a Y menu lifts the item from. */
    fun focusAt(coords: LayoutCoordinates?, round: Float = 0.16f) {
        if (coords != null) { origin = coords; originRound = round }
    }
}

/**
 * True inside what [menuBackdrop] blurs (the screens in App.kt, popups that blur behind menus). A Y menu composed
 * there blurs along with it: the dim shows and the menu is a smear. [ActionMenuHost] refuses it.
 */
val LocalBehindMenus = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * For screen content behind Y menus: blurs it (Android 12+) while a menu or the Start panel is open. Provide
 * [LocalBehindMenus] inside.
 *
 * The blur is made at a quarter of the size and drawn back enlarged, over the sharp picture fading out: the content is
 * recorded into a layer of its own once, a small copy of it is blurred once (the GPU keeps the result until the content
 * changes, and nothing behind a menu moves), and opening or closing only changes two alphas. Growing a full-size blur's
 * radius blurred the whole screen again on every frame of the slide (about 20 ms of GPU a frame on the Thor).
 */
@Composable
fun Modifier.menuBackdrop(enabled: Boolean = true, root: Boolean = false): Modifier {
    if (!enabled || Build.VERSION.SDK_INT < 31) return this
    val content = androidx.compose.ui.graphics.rememberGraphicsLayer()
    // The app's screens (App.kt), for the Start panel drawn ahead (StartMenu.prime), which covers itself with them.
    if (root) androidx.compose.runtime.DisposableEffect(content) {
        ActionMenu.screens = content
        onDispose { if (ActionMenu.screens === content) ActionMenu.screens = null }
    }
    val small = androidx.compose.ui.graphics.rememberGraphicsLayer()
    return drawWithCache {
        val w = (size.width / BlurScale).toInt().coerceAtLeast(1)
        val h = (size.height / BlurScale).toInt().coerceAtLeast(1)
        val r = 18f * density / BlurScale
        small.renderEffect = BlurEffect(r, r, TileMode.Decal)
        small.record(size = androidx.compose.ui.unit.IntSize(w, h)) {
            scale(1f / BlurScale, 1f / BlurScale, pivot = androidx.compose.ui.geometry.Offset.Zero) { drawLayer(content) }
        }
        onDrawWithContent {
            drawContent()
            val d = backdropDepth()
            if (d > 0.02f) {
                small.alpha = d
                scale(BlurScale, BlurScale, pivot = androidx.compose.ui.geometry.Offset.Zero) { drawLayer(small) }
            }
        }
    }.graphicsLayer {
        // The sharp picture fades out under the blurred one (kept as a layer while it fades: nothing behind moves).
        val d = backdropDepth()
        alpha = if (d > 0.98f) 0f else 1f - (if (d > 0.02f) d else 0f)
    }.drawWithContent {
        content.record { this@drawWithContent.drawContent() }
        drawLayer(content)
    }
}

/** Keeps what the wallpaper draws as a layer (Android 12 and up), for [ActionMenu.wallpapers]. */
@Composable
fun Modifier.recordWallpaper(slot: ScreenSlot): Modifier {
    if (Build.VERSION.SDK_INT < 31) return this
    val layer = androidx.compose.ui.graphics.rememberGraphicsLayer()
    androidx.compose.runtime.DisposableEffect(slot, layer) {
        ActionMenu.wallpapers[slot] = layer
        onDispose { if (ActionMenu.wallpapers[slot] === layer) ActionMenu.wallpapers.remove(slot) }
    }
    return drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    }
}

/** How much smaller the blur behind menus is made than the screen (see [menuBackdrop]). */
private const val BlurScale = 4f

private fun backdropDepth(): Float = maxOf(ActionMenu.depth.floatValue, ActionMenu.panelDepth.floatValue)

/**
 * Records this item's place on screen while it has focus, so a Y menu can lift it from there. Cheap: only a field
 * write per layout, nothing recomposes.
 */
fun Modifier.liftOrigin(round: Float = 0.16f): Modifier {
    val holder = arrayOfNulls<LayoutCoordinates>(1)
    var focused = false
    return onGloballyPositioned { holder[0] = it; if (focused) ActionMenu.focusAt(it, round) }
        .onFocusChanged { focused = it.isFocused || it.hasFocus; if (focused) ActionMenu.focusAt(holder[0], round) }
}

/**
 * A Y menu. While [visible] it is the top focus layer; [spec] is read every composition (keep its data with
 * [rememberLatest] so it can animate away). [onClose] runs for B on the main page and taps outside.
 */
@Composable
fun ActionMenuHost(visible: Boolean, onClose: () -> Unit, spec: @Composable () -> MenuSpec?) {
    // Inside the blurred screen the menu would blur with it (Storage's Y did): compose it in the app root, App.kt.
    if (LocalBehindMenus.current) {
        val why = "ActionMenuHost inside the blurred screen: compose it in the app root (App.kt)"
        if (io.github.zahakj.tandem.BuildConfig.DEBUG) error(why) else android.util.Log.e("Tandem", why)
    }
    val layer = rememberLayer(visible)
    val open by rememberUpdatedState(visible)
    var more by remember { mutableStateOf(false) }
    val s = spec()?.let { SmartFolders.extendMenu(it) }
    LaunchedEffect(visible) { if (visible) { more = false; ActionMenu.choosing = null; ActionMenu.group = null } }
    // The screen behind blurs in as the menu opens and clears as it closes.
    val depth = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        depth.animateTo(if (visible) 1f else 0f, if (Motion.style == AnimationStyle.Off) tween(0) else tween(if (visible) 260 else 200))
    }
    LaunchedEffect(Unit) { snapshotDepth(depth) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { ActionMenu.depth.floatValue = 0f } }
    if (visible) BackHandler {
        when {
            ActionMenu.choosing != null -> ActionMenu.choosing = null
            s?.page != null -> s.page.onBack()
            ActionMenu.group != null -> ActionMenu.group = null
            more ->{ more = false; FocusMemory.forget(s?.routeKey + ":more") }
            else -> onClose()
        }
    }
    AnimatedVisibility(visible, enter = fadeIn(Motion.timed(160)), exit = fadeOut(Motion.timed(200))) {
        Box(Modifier.fillMaxSize().background(Palette.NightDeep.copy(alpha = if (Build.VERSION.SDK_INT >= 31) 0.42f else 0.66f)).clickable(onClick = onClose))
    }
    AnimatedVisibility(visible, enter = fadeIn(Motion.timed(1)), exit = fadeOut(Motion.timed(260))) {
        // Reduce motion (or animations off): the item and its card are simply there, nothing springs up.
        val still = Motion.style == AnimationStyle.Off || io.github.zahakj.tandem.data.Store.settings.reduceMotion
        val lift = transition.animateFloat(
            { if (still) tween(0) else if (targetState == EnterExitState.Visible) spring(0.72f, Spring.StiffnessMediumLow) else tween(240) },
            label = "lift",
        ) { if (it == EnterExitState.Visible) 1f else 0f }
        val m = s ?: return@AnimatedVisibility
        ProvideLayer(layer) {
            Box(
                Modifier.fillMaxSize()
                    .onFocusChanged { Layers.focusIn(layer, it.hasFocus) }
                    .onPreviewKeyEvent { !open && it.isNavKey() }
                    .trapFocus()
                    // A tap outside the item and the list closes the menu, like the dim behind it.
                    .swallowTaps(onClose),
            ) { if (m.compact) LiftLayout(m, lift::value) else MenuLayout(m, more, { more = it }, lift::value) }
        }
    }
}

private suspend fun snapshotDepth(depth: Animatable<Float, *>) {
    androidx.compose.runtime.snapshotFlow { depth.value }.collect { ActionMenu.depth.floatValue = it }
}

@Composable
private fun MenuLayout(s: MenuSpec, more: Boolean, setMore: (Boolean) -> Unit, lift: () -> Float) {
    val density = LocalDensity.current
    var self by remember { mutableStateOf(Offset.Zero) }
    // Everything here is placed in the window's own coordinates (where the item sat), so with absoluteOffset, never
    // mirrored; only the list's rows follow the language.
    val rtl = isRtl
    // Where the item sits now (captured once per opening, relative to this layer).
    val from: Rect? = remember(s.routeKey) {
        ActionMenu.origin?.takeIf { it.isAttached }?.boundsInRoot()?.takeIf { it.width > 4f && it.height > 4f }
    }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { self = it.positionInRoot() }, contentAlignment = AbsoluteAlignment.TopLeft) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val margin = with(density) { PanelMargin.toPx() }
        val listW = with(density) { 290.dp.toPx() }
        val gap = with(density) { 22.dp.toPx() }
        val nameH = with(density) { 78.dp.toPx() } // two lines of name and the subtitle
        // The item: where it was, or a sensible spot when it isn't known.
        val src = from?.translate(-self.x, -self.y) ?: run {
            val side = with(density) { 150.dp.toPx() }
            Rect(Offset(wPx * (if (rtl) 0.72f else 0.28f) - side / 2, hPx / 2 - side / 2), Size(side, side / s.aspect))
        }
        // It grows a little, but never past the room left beside the list.
        val maxW = (wPx - listW - gap - margin * 3).coerceAtLeast(80f).coerceAtMost(with(density) { 260.dp.toPx() })
        val maxH = (hPx - nameH - margin * 2).coerceAtLeast(80f)
        val grow = minOf(1.22f, maxW / src.width, maxH / src.height).coerceAtLeast(0.45f)
        val tw = src.width * grow
        val th = src.height * grow
        // The list goes on whichever side has more room; the item slides over just enough to make space for
        // itself and for its name, which may be wider than it (up to [nameWant]) and stays centred under it.
        val listRight = src.center.x < wPx / 2
        val edge = with(density) { 10.dp.toPx() } // the name may run closer to the screen's edge than the item does
        val nameWant = minOf(with(density) { 300.dp.toPx() }, (wPx - listW - gap - edge * 2).coerceAtLeast(tw))
        val wide = maxOf(tw, nameWant)
        var cx = src.center.x
        val minCx = if (listRight) maxOf(margin + tw / 2, edge + wide / 2) else maxOf(margin + listW + gap + tw / 2, listW + gap + wide / 2)
        val maxCx = if (listRight) minOf(wPx - margin - tw / 2 - gap - listW, wPx - wide / 2 - gap - listW) else minOf(wPx - margin - tw / 2, wPx - edge - wide / 2)
        cx = cx.coerceIn(minCx, maxCx.coerceAtLeast(minCx))
        val cy = src.center.y.coerceIn(margin + th / 2, (hPx - margin - nameH - th / 2).coerceAtLeast(margin + th / 2))
        val target = Rect(Offset(cx - tw / 2, cy - th / 2), Size(tw, th))
        val round = ActionMenu.originRound
        // The lifted item: drawn at its own size and moved and scaled in a layer, so nothing re-lays out per frame.
        Box(
            Modifier.absoluteOffset { IntOffset(src.left.roundToInt(), src.top.roundToInt()) }
                .size(with(density) { src.width.toDp() }, with(density) { src.height.toDp() })
                .graphicsLayer {
                    val p = lift()
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                    translationX = (target.left - src.left) * p
                    translationY = (target.top - src.top) * p
                    val sc = 1f + (grow - 1f) * p
                    scaleX = sc; scaleY = sc
                    shape = RoundedCornerShape(percent = (round * 100).roundToInt().coerceIn(4, 50))
                    clip = true
                    shadowElevation = 26f * this.density * p
                    spotShadowColor = s.color
                    ambientShadowColor = s.color
                },
        ) { s.art() }
        // The actions, floating beside it.
        val listX = if (listRight) maxOf(target.right, cx + wide / 2) + gap else minOf(target.left, cx - wide / 2) - gap - listW
        // Its name under it, kept on the item's side of the list and on the screen (an item at the edge would push a
        // centred name off it); a long name wraps to two lines and shrinks a little before it ellipsizes.
        val sideL = if (listRight) edge else listX + listW + gap / 2
        val sideR = if (listRight) listX - gap / 2 else wPx - edge
        // No wider than can stay centred under the item on its side of the list (never narrower than the item).
        val centred = 2f * minOf(target.center.x - sideL, sideR - target.center.x)
        val nameW = minOf(nameWant, centred).coerceAtLeast(tw)
        val nameX = (target.center.x - nameW / 2).coerceIn(sideL, (sideR - nameW).coerceAtLeast(sideL))
        Column(
            Modifier.absoluteOffset { IntOffset(nameX.roundToInt(), (target.bottom + with(density) { 10.dp.toPx() }).roundToInt()) }
                .width(with(density) { nameW.toDp() }).graphicsLayer { alpha = lift().coerceIn(0f, 1f); translationY = (1f - lift()) * 16f * this.density },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ShrinkText(s.title, MaterialTheme.typography.titleLarge.onArt(), maxLines = 2, textAlign = TextAlign.Center)
            if (!s.subtitle.isNullOrBlank()) Text(s.subtitle, style = MaterialTheme.typography.labelLarge, color = lerp(s.color, Palette.Text, 0.4f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val listMaxH = hPx - margin * 2
        Box(
            Modifier.absoluteOffset { IntOffset(listX.roundToInt(), 0) }.width(with(density) { listW.toDp() }).fillMaxSize()
                .padding(vertical = PanelMargin),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier.graphicsLayer {
                    val p = lift().coerceIn(0f, 1f)
                    alpha = p
                    translationX = (1f - p) * (if (listRight) -40f else 40f) * this.density
                    // Line the list's middle up with the item, as far as the screen allows.
                    val wanted = cy - hPx / 2
                    val room = (listMaxH - size.height) / 2f
                    translationY = wanted.coerceIn(-room.coerceAtLeast(0f), room.coerceAtLeast(0f))
                },
            ) { ActionList(s, more, setMore) }
        }
    }
}

/** The floating card of action rows: the main page, More…, or the caller's own page. */
@Composable
private fun ActionList(s: MenuSpec, more: Boolean, setMore: (Boolean) -> Unit) {
    val page = s.page
    val mainActions = s.actions.filter { !it.more }
    val moreActions = s.actions.filter { it.more }
    // A choice's options, over whichever list it is on.
    val choosing = ActionMenu.choosing?.let { id -> s.actions.firstOrNull { it.id == id && it.choices != null } }
    val pageKey = when { choosing != null -> "choose:${choosing.id}"; page != null -> "page:${page.title}"; more -> "more"; else -> "main" }
    /** A on a choice opens its options, with the chosen one highlighted. */
    fun opening(a: MenuAction): MenuAction = if (a.choices == null) a else a.withClick {
        val at = a.choices.indexOfFirst { it.selected }
        if (at >= 0) FocusMemory.remember("${s.routeKey}:choose:${a.id}", "ch:$at") else FocusMemory.forget("${s.routeKey}:choose:${a.id}")
        ActionMenu.choosing = a.id
    }
    Column(
        Modifier.widthIn(max = 290.dp).fillMaxWidth()
            .graphicsLayer { shape = RoundedCornerShape(24.dp); clip = true; shadowElevation = 22f * density }
            .background(Palette.Card.copy(alpha = 0.97f)).swallowTaps().padding(vertical = 10.dp),
    ) {
        Row(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Pip(18.dp, bounce = false)
            Spacer(Modifier.width(8.dp))
            Text(
                when { choosing != null -> choosing.label; page != null -> page.title; more -> Tx.s(R.string.menus_action_more_title); else -> Tx.s(R.string.menus_action_options) },
                style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            ButtonHint("B", Tx.s(if (choosing != null || page != null || more) R.string.common_back else R.string.common_close), Palette.Lavender)
        }
        // A deeper page comes in from the end side (the left in right to left).
        val toEnd = if (isRtl) -1 else 1
        AnimatedContent(
            pageKey,
            // Takes what's left of the card, so a long page scrolls instead of running off a short screen.
            Modifier.weight(1f, fill = false),
            transitionSpec = {
                fun depth(k: String) = when { k == "main" -> 0; k.startsWith("choose:") -> 2; else -> 1 }
                val forward = depth(targetState) > depth(initialState)
                if (Motion.style == AnimationStyle.Off) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                else (slideInHorizontally(Motion.timed(220)) { (if (forward) it / 3 else -it / 3) * toEnd } + fadeIn(Motion.timed(180)))
                    .togetherWith(slideOutHorizontally(Motion.timed(160)) { (if (forward) -it / 4 else it / 4) * toEnd } + fadeOut(Motion.timed(120)))
            },
            label = "menu-page",
        ) { key ->
            val routeKey = s.routeKey + ":" + key
            val chosen = if (key.startsWith("choose:")) s.actions.firstOrNull { "choose:${it.id}" == key } else null
            val rows: List<MenuAction> = when {
                key.startsWith("choose:") -> chosen?.choices.orEmpty().mapIndexed { i, c ->
                    MenuAction("ch:$i", c.label, c.glyph ?: chosen?.glyph, chosen?.color ?: Palette.Mint, value = if (c.selected) "✓" else null, sub = c.sub, art = c.art) {
                        c.pick()
                        ActionMenu.choosing = null
                    }
                }
                key.startsWith("page:") && page != null -> page.actions
                key == "more" -> listOf(MenuAction("back", Tx.s(R.string.common_back), Glyph.Back, Palette.Lavender) { setMore(false) }) + moreActions.map(::opening)
                else -> mainActions.map(::opening) + listOfNotNull(
                    MenuAction("more", Tx.s(R.string.menus_action_more), Glyph.More, Palette.Sky, value = "${moreActions.size}") { FocusMemory.forget(s.routeKey + ":more"); setMore(true) }
                        .takeIf { moreActions.isNotEmpty() },
                )
            }
            val target = rememberFocusTarget(routeKey, rows.map { it.id })
            // Room inside the page (AnimatedContent clips) for the focused row's halo and growth, first and last rows too.
            // Scrolls when the page is taller than the screen allows; the focused row is brought into view.
            // The padding is the room scrolling keeps around the highlighted row (PaddedScrolling), so the last row's
            // halo is never cut off at the bottom.
            PaddedScrolling(8.dp) {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 9.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    rows.forEachIndexed { i, a -> ActionRow(a, routeKey, a.id == target, i) }
                }
            }
        }
    }
}

/** One action: an icon chip, the label and maybe a value. Highlighted, it glows with a gradient outline. */
@Composable
internal fun ActionRow(a: MenuAction, routeKey: String, wanted: Boolean, index: Int, modifier: Modifier = Modifier, rise: Boolean = true) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    var pressed by remember { mutableStateOf(false) }
    val glow = remember { Animatable(0f) }
    LaunchedEffect(focused) { glow.animateTo(if (focused) 1f else 0f, if (Motion.style == AnimationStyle.Off) tween(0) else tween(160)) }
    val color = a.color
    val density = LocalDensity.current
    val stroke = with(density) { 2.dp.toPx() }
    val click = {
        a.onClick()
        Sounds.select()
    }
    val requester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    // A row that can't be undone acts only when held; its icon gets the ring and the row fills as it goes.
    val hold = if (a.hold) rememberHold(holdHint(a.label.lowercase().removeSuffix("…"))) { a.onClick() } else null
    Row(
        modifier.fillMaxWidth().height(42.dp).then(if (rise) Modifier.riseIn(routeKey, index, 10.dp, 0.96f) else Modifier)
            .takesFocus(routeKey, a.id, wanted)
            .focusRequester(requester)
            .then(if (hold != null) Modifier.holdToConfirm(hold, requester).holdFill(hold, color, 21.dp) else Modifier)
            .sideSteps(a.step)
            .onFocusChanged { if (it.isFocused) { Sounds.move(); a.onFocus?.invoke() } else pressed = false }
            .graphicsLayer {
                val g = glow.value
                val sc = if (pressed) 0.97f else 1f + 0.02f * g
                scaleX = sc; scaleY = sc
            }
            .drawWithCache {
                val r = CornerRadius(size.height / 2f)
                // Brightest at the icon end, the start side.
                val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
                val fill = startGradient(listOf(color.copy(alpha = 0.26f), color.copy(alpha = 0.08f)), rtl)
                val ring = Brush.linearGradient(listOf(lerp(color, Color.White, 0.55f), color, lerp(color, Color.White, 0.3f)), Offset.Zero, Offset(size.width, size.height))
                val halo = startGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent), rtl)
                onDrawBehind {
                    val g = glow.value
                    if (g > 0.01f) {
                        drawRoundRect(halo, Offset(-stroke * 2, -stroke * 2), Size(size.width + stroke * 4, size.height + stroke * 4), CornerRadius(r.x + stroke * 2), alpha = g * 0.8f)
                        drawRoundRect(fill, cornerRadius = r, alpha = g)
                        drawRoundRect(ring, Offset(stroke / 2, stroke / 2), Size(size.width - stroke, size.height - stroke), r, style = Stroke(stroke), alpha = g)
                    }
                }
            }
            .focusable(interactionSource = interaction)
            .onKeyEvent { e ->
                val select = e.key == Key.DirectionCenter || e.key == Key.Enter || e.key == Key.NumPadEnter || e.key == Key.ButtonA
                if (!select) return@onKeyEvent false
                val was = pressed
                pressed = e.type == KeyEventType.KeyDown
                if (e.type == KeyEventType.KeyUp && was) click()
                true
            }
            .pointerInput(a) {
                detectTapGestures(
                    onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                    // A row is a control: the first tap acts, and the highlight follows the finger.
                    onTap = { runCatching { requester.requestFocus() }; click() },
                    // A long press explains the row's value, when it has an explanation; otherwise nothing happens.
                    onLongPress = if (a.help == null) null else { _: Offset ->
                        Touch.buzz(haptic)
                        runCatching { requester.requestFocus() }
                        Toasts.show(a.help, 5000)
                    },
                )
            }
            .padding(start = rowIconInset, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(30.dp).graphicsLayer { shape = RoundedCornerShape(if (a.art != null) 9.dp else 15.dp); clip = true }
                .background(color.copy(alpha = 0.2f)).then(if (hold != null) Modifier.holdArc(hold, color) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            when {
                a.art != null -> a.art.invoke()
                a.icon != null -> Box(Modifier.size(22.dp)) { TIconGlyph(a.icon, color) }
                a.glyph != null -> Box(Modifier.size(20.dp)) { GlyphIcon(a.glyph, color) }
            }
        }
        Spacer(Modifier.width(10.dp))
        if (a.sub == null) {
            // A long label (beside a value) takes a second line rather than losing its end.
            ShrinkText(a.label, MaterialTheme.typography.titleSmall, Modifier.weight(1f), maxLines = 2)
        } else {
            Column(Modifier.weight(1f)) {
                ShrinkText(a.label, MaterialTheme.typography.titleSmall, Modifier.fillMaxWidth(), maxLines = 1, minScale = 0.7f)
                ShrinkText(a.sub, MaterialTheme.typography.labelSmall, Modifier.fillMaxWidth(), maxLines = 1, minScale = 0.8f, color = Palette.Muted)
            }
        }
        if (a.value != null) {
            Spacer(Modifier.width(6.dp))
            ValueChip(a.value, color, cycles = a.step != null && a.choices == null, maxWidth = 120.dp)
        }
        // A choice that opens its options: the grid mark says A shows them all.
        if (a.choices != null) {
            Spacer(Modifier.width(6.dp))
            GlyphIcon(Glyph.Grid, color.copy(alpha = 0.75f), Modifier.size(13.dp))
        }
    }
}

/** The lifted picture for a menu about a game. */
@Composable
fun MenuGameArt(game: io.github.zahakj.tandem.Game) = GameArt(game)

