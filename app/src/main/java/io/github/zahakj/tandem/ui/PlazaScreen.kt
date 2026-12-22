package io.github.zahakj.tandem.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.DateKind
import io.github.zahakj.tandem.Dates
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.PlazaStore
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.pass.AvatarSpec
import io.github.zahakj.tandem.pass.PassBook
import io.github.zahakj.tandem.pass.TandemPass
import io.github.zahakj.tandem.pass.Visitor
import kotlinx.coroutines.delay

/*
 * The Plaza (Route.Tool("plaza")): everyone you passed with Tandem Pass, strolling about a little square on the top
 * screen, with a strip of their cards along the bottom. The one highlighted gets a pool of light, waves, and a name
 * card floats over them; the bottom screen shows their whole card. L1 / R1 switch New and Everyone, A (or Y) on
 * someone opens Wave back, Hide and Block, X opens Me. Newcomers are greeted with the Passby jingle.
 */

/** What the bottom screen shows for Tandem Pass: someone's card on the Plaza, or yours while you make it. */
object PlazaBottom {
    var showPlaza by mutableStateOf(false)
    var showMe by mutableStateOf(false)
    var visitor by mutableStateOf<Visitor?>(null)

    val active: Boolean get() = (showPlaza || showMe) && !Privacy.enabled
}

object PlazaUi {
    const val ID = "plaza"

    /** The crumb of the Plaza's own screens that aren't built-in apps (Me). */
    fun crumb(id: String): String? = when (id) {
        MeEditor.ROUTE_ID -> Tx.s(R.string.plaza_me_title)
        else -> null
    }

    /** Opens the Plaza, or Me first while there is no Me yet. */
    fun open() {
        if (!PlazaStore.data.made) MeEditor.open(plazaAfter = true) else Nav.go(Route.Tool(ID))
    }
}

private const val ROUTE = "tool:plaza"

/** The most people strolling about at once (the newest); everyone is in the strip. */
private const val CROWD = 14

/**
 * The Dock's colours: the dark glass of its pills and cards and the light text on them, made from Tandem's theme so
 * the Plaza's chrome is the rest of the app's (its cards, its pastels), kept dark because it floats over a sky. A light
 * theme's glass is its lavender, deepened, and its pastels lightened to read on it.
 */
internal object DockInk {
    private val t get() = Themes.live
    private val Deep = Color(0xFF0E0B1E)
    private fun pastel(c: Color) = if (t.dark) c else lerp(c, Color.White, 0.45f)

    val Glass get() = if (t.dark) lerp(t.card, t.backgroundDeep, 0.35f) else lerp(t.lavender, Deep, 0.84f)
    val Ink get() = if (t.dark) lerp(t.card, t.backgroundDeep, 0.2f) else lerp(t.lavender, Deep, 0.8f)
    val CardTop get() = if (t.dark) t.cardHigh else lerp(t.lavender, Deep, 0.7f)
    val CardBottom get() = if (t.dark) lerp(t.card, t.backgroundDeep, 0.4f) else lerp(t.lavender, Deep, 0.86f)
    val Chip get() = if (t.dark) t.cardHigh else lerp(t.lavender, Deep, 0.72f)
    val Text get() = if (t.dark) t.text else Color(0xFFF6F3FF)
    val Muted get() = if (t.dark) t.muted else Color(0xFFC9C5DD)
    val Soft get() = lerp(Text, Muted, 0.3f)
    val Faint get() = lerp(Muted, Glass, 0.3f)
    val Snow get() = Text
    val Pink get() = pastel(lerp(t.peach, Color(0xFFFF9DB0), 0.6f))
    val PinkSoft get() = lerp(Pink, Color.White, 0.3f)
    val Mint get() = pastel(t.mint)
    val Butter get() = pastel(t.butter)
    val Peach get() = pastel(t.peach)
    val Sky get() = pastel(t.sky)
    val Lilac get() = pastel(t.lavender)

    /** A card's fine rim: pink at the top left, fading through white to mint at the bottom right. */
    val rim get() = Brush.linearGradient(listOf(PinkSoft.copy(alpha = 0.9f), Color.White.copy(alpha = 0.12f), Mint.copy(alpha = 0.5f)))
    val card get() = Brush.verticalGradient(listOf(CardTop.copy(alpha = 0.96f), CardBottom.copy(alpha = 0.96f)))
}

/**
 * The Dock's dark glass, for the pills and cards that float over it: deep ink, a little see-through, a fine light rim
 * and a soft shadow under it. [tint] and [alpha] change the ink.
 */
internal fun Modifier.plazaGlass(shape: Shape, tint: Color = DockInk.Glass, alpha: Float = 0.8f): Modifier = this
    .shadow(10.dp, shape, clip = false, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.4f))
    .background(tint.copy(alpha = alpha), shape)
    .border(1.dp, Color.White.copy(alpha = 0.14f), shape)

/** The light text the Dock's glass carries, as the default for what's inside. */
@Composable
internal fun OnDock(content: @Composable () -> Unit) =
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides DockInk.Text, content = content)

@Composable
fun PlazaScreen() {
    val ctx = LocalContext.current
    if (Privacy.enabled) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PipNote(Tx.s(R.string.plaza_private_title), Tx.s(R.string.plaza_private_detail), mood = 2)
        }
        return
    }
    val data = PlazaStore.data
    var onlyNew by remember { mutableStateOf(PassBook.newCount(PlazaStore.data) > 0) }
    val shown = remember(data.visitors, onlyNew) { PassBook.shown(data, onlyNew) }
    val keys = shown.map { it.key }
    val target = rememberFocusTarget(ROUTE, keys)
    var menuFor by remember { mutableStateOf<Visitor?>(null) }
    SideEffect { PlazaMenus.open = { menuFor = it } }
    val focused = PlazaBottom.visitor?.key?.takeIf { it in keys }

    DisposableEffect(Unit) {
        PlazaBottom.showPlaza = true
        onDispose {
            PlazaBottom.showPlaza = false
            PlazaBottom.visitor = null
            // The Duos' pictures (up to 40 MB) are only drawn here: made again the next time the Plaza opens.
            DuoSprites.clear()
            // Everyone shown has been seen: the New filter and the badge start again from here.
            PlazaStore.update { PassBook.seen(it) }
        }
    }
    // Newcomers are greeted: the Passby jingle once on arriving, and for anyone who turns up while you look.
    LaunchedEffect(Unit) { if (PassBook.newCount(PlazaStore.data) > 0) { delay(420); Sounds.goodNews() } }
    val arrivals = TandemPass.arrivals
    val seenArrivals = remember { intArrayOf(arrivals) }
    LaunchedEffect(arrivals) { if (arrivals != seenArrivals[0]) { seenArrivals[0] = arrivals; Sounds.goodNews() } }
    LaunchedEffect(shown.isEmpty()) { if (shown.isEmpty()) { PlazaBottom.visitor = null; Selection.current = Selected.Home } }

    InterceptButtons(Nav.route == Route.Tool(PlazaUi.ID) && !Nav.overlayOpen && Layers.top == null && menuFor == null) { b ->
        when (b) {
            Button.L1, Button.R1 -> { onlyNew = !onlyNew; FocusMemory.forget(ROUTE); Nav.focusTick++; Sounds.page(); true }
            Button.X -> { MeEditor.open(); true }
            Button.Y -> { shown.firstOrNull { it.key == focused }?.let { menuFor = it }; true }
            else -> false
        }
    }

    OnDock {
        Box(Modifier.fillMaxSize()) {
            PlazaScene(shown.take(CROWD), focused, data, Modifier.fillMaxSize().underTopBar())
            PlazaHeader(onlyNew, data.visitors.count { !it.hidden }, Modifier.align(Alignment.TopStart).padding(start = 20.dp, top = 10.dp)) { onlyNew = it; FocusMemory.forget(ROUTE); Nav.focusTick++ }
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(min = 80.dp)) {
                when {
                    shown.isNotEmpty() -> RollCall(shown, target) { wave(it) }
                    // No one met yet: just the empty square (X Edit Me is in the corner). With Tandem Pass off, the note
                    // that turns it on stays, as nothing can be met until it is.
                    data.visitors.none { !it.hidden } -> if (TandemPass.status == TandemPass.Status.Off) PlazaNote(
                        Tx.s(R.string.plaza_empty_off), Tx.s(R.string.plaza_empty_off_action),
                        Modifier.takesFocus(ROUTE, "empty", true), Modifier.align(Alignment.Center), mood = 2,
                    ) { PassSwitch.turnOn(ctx) }
                    else -> PlazaNote(
                        Tx.s(R.string.plaza_empty_new), Tx.s(R.string.plaza_empty_new_action),
                        Modifier.takesFocus(ROUTE, "empty", true), Modifier.align(Alignment.Center), mood = 0,
                    ) { onlyNew = false; Nav.focusTick++ }
                }
            }
            Row(
                Modifier.align(Alignment.TopEnd).padding(end = 20.dp, top = 10.dp).height(32.dp).plazaGlass(RoundedCornerShape(50)).padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                val bold = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                if (shown.isNotEmpty()) ButtonHint("Y", Tx.s(R.string.plaza_hint_options), DockInk.Peach, textColor = DockInk.Text, labelStyle = bold)
                ButtonHint("X", Tx.s(R.string.plaza_hint_me), DockInk.Butter, textColor = DockInk.Text, labelStyle = bold)
            }
        }
    }
    VisitorMenu(menuFor) { menuFor = null }
}

/** Waves at [v] (A on the Plaza), or takes the wave back. */
private fun wave(v: Visitor) {
    val live = PlazaStore.data.visitors.firstOrNull { it.key == v.key } ?: v
    val on = !live.waved
    PlazaStore.update { PassBook.setWave(it, live.key, on) }
    Sounds.toggle(on)
    Toasts.show(if (on) Tx.s(R.string.plaza_waved_done, displayName(live.name)) else Tx.s(R.string.plaza_unwaved_done))
}

// --- The header ----------------------------------------------------------------------------------------------------

@Composable
private fun PlazaHeader(onlyNew: Boolean, everyone: Int, modifier: Modifier, pick: (Boolean) -> Unit) {
    val status = TandemPass.status
    val (line, color) = statusLine(status)
    // On dark glass of their own, so they read clearly over the sky at any hour.
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.height(32.dp).plazaGlass(RoundedCornerShape(50)).padding(start = 10.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatusDot(color, live = status == TandemPass.Status.Passing)
            Text(line, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = DockInk.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.size(4.dp).clip(CircleShape).background(DockInk.Faint))
            Text(Tx.p(R.plurals.plaza_met_count, everyone, everyone), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DockInk.Muted, maxLines = 1)
        }
        val rtl = isRtl
        Row(
            Modifier.height(32.dp).plazaGlass(RoundedCornerShape(50)).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BumperKey(if (rtl) "R1" else "L1")
            SegmentToggle(listOf(Tx.s(R.string.plaza_filter_new), Tx.s(R.string.plaza_filter_all)), if (onlyNew) 0 else 1) { pick(it == 0); Sounds.page() }
            BumperKey(if (rtl) "L1" else "R1")
        }
    }
}

/** A shoulder button's name on a dim little pill, as the switch's ends. */
@Composable
private fun BumperKey(label: String) {
    Box(Modifier.height(22.dp).clip(RoundedCornerShape(50)).background(DockInk.Chip).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = DockInk.Muted, maxLines = 1) // tx-ok: a button's name
    }
}

/**
 * Two or more choices on one track, the chosen one on a white pill that slides across when it changes (it jumps with
 * Reduce motion). Every choice is as wide as the widest.
 */
@Composable
private fun SegmentToggle(labels: List<String>, selected: Int, pick: (Int) -> Unit) {
    val still = Themes.still || Store.settings.reduceMotion
    val at by androidx.compose.animation.core.animateFloatAsState(
        selected.toFloat(), if (still) tween(0) else spring(dampingRatio = 0.72f, stiffness = 520f), label = "segment",
    )
    val rtl = isRtl
    Row(
        Modifier.width(IntrinsicSize.Max).height(24.dp).drawBehind {
            val w = size.width / labels.size
            val i = if (rtl) labels.size - 1 - at else at
            drawRoundRect(DockInk.Snow, Offset(i * w, 0f), Size(w, size.height), CornerRadius(size.height / 2f))
        },
    ) {
        labels.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50))
                    .pointerInput(i) { detectTapGestures { pick(i) } }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { FitText(label, MaterialTheme.typography.labelLarge.copy(fontWeight = if (sel) FontWeight.Black else FontWeight.ExtraBold), color = if (sel) DockInk.Ink else DockInk.Muted) }
        }
    }
}

/** A status light; while Bump is listening a soft ring breathes out from it (still with Reduce motion). */
@Composable
private fun StatusDot(color: Color, live: Boolean) {
    val still = Themes.still || Store.settings.reduceMotion
    val loop = rememberIdleLoop(1800, still || !live, stillValue = 0f)
    Canvas(Modifier.size(16.dp)) {
        val r = size.minDimension / 2f
        drawCircle(color.copy(alpha = 0.4f), r * 0.92f, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        if (live) {
            val p = loop.value
            drawCircle(color.copy(alpha = 0.45f * (1f - p)), r * (0.5f + 0.42f * p))
        }
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.6f), Color.Transparent), center, r * 0.9f), r * 0.9f)
        drawCircle(color, r * 0.48f)
    }
}

/** A short line and a colour for what Tandem Pass is doing. */
@Composable
internal fun statusLine(s: TandemPass.Status): Pair<String, Color> = when (s) {
    TandemPass.Status.Passing -> Tx.s(if (TandemPass.findable) R.string.plaza_status_passing else R.string.plaza_status_find_only) to DockInk.Mint
    TandemPass.Status.Paused -> Tx.s(R.string.plaza_status_paused) to DockInk.Butter
    TandemPass.Status.Off -> Tx.s(R.string.plaza_status_off) to DockInk.Faint
    TandemPass.Status.NotMade -> Tx.s(R.string.plaza_status_not_made) to DockInk.Butter
    TandemPass.Status.NeedsPermission -> Tx.s(R.string.plaza_status_needs) to DockInk.Peach
    TandemPass.Status.BluetoothOff -> Tx.s(R.string.plaza_status_bt_off) to DockInk.Peach
    TandemPass.Status.Private -> Tx.s(R.string.plaza_status_private) to DockInk.Lilac
    TandemPass.Status.OldAndroid -> Tx.s(R.string.plaza_status_old) to DockInk.Faint
    TandemPass.Status.NoBluetooth -> Tx.s(R.string.plaza_status_no_bt) to DockInk.Faint
}

// --- The roll call -------------------------------------------------------------------------------------------------

/** Everyone shown, as a row of slim pills along the bottom: A waves at the one highlighted, holding it opens their menu. */
@Composable
private fun BoxScope.RollCall(shown: List<Visitor>, target: String?, wave: (Visitor) -> Unit) {
    val state = rememberLazyListState()
    val keys = shown.map { it.key }
    KeepInView(state, keys.indexOf(target ?: keys.firstOrNull()))
    LazyRow(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().fadingEdges(state, horizontal = true),
        state = state,
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = FocusRoom, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        itemsIndexed(shown, key = { _, v -> v.key }) { i, v ->
            val wanted = v.key == (target ?: keys.firstOrNull())
            VisitorChip(v, Modifier.takesFocus(ROUTE, v.key, wanted).riseIn(v.key, i.coerceAtMost(8), 14.dp)) { wave(v) }
        }
    }
}

/**
 * Someone in the roll call: their portrait in a little round window, their name, a mint dot when they are new and a
 * butter one when they waved at you. Highlighted, the pill turns white with a pink rim.
 */
@Composable
private fun VisitorChip(v: Visitor, modifier: Modifier, wave: () -> Unit) {
    val top = duoTop(v.avatar)
    val bottom = duoBottom(v.avatar)
    val menu = PlazaMenus.open
    FocusCard(
        modifier.width(92.dp).height(36.dp), glow = DockInk.Pink, shape = RoundedCornerShape(50), entry = true, lifts = false,
        onFocus = { PlazaBottom.visitor = v; Selection.current = Selected.Home },
        onLongPress = { menu(v) },
        onClick = wave,
    ) { focused ->
        Box(
            Modifier.fillMaxSize()
                .background(if (focused) DockInk.Snow else DockInk.Glass.copy(alpha = 0.86f), RoundedCornerShape(50))
                .border(if (focused) 1.5.dp else 1.dp, if (focused) DockInk.Pink else Color.White.copy(alpha = 0.14f), RoundedCornerShape(50)),
        ) {
            Row(Modifier.fillMaxSize().padding(start = 4.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                DuoPortrait(v.avatar, Modifier.size(28.dp), Brush.linearGradient(listOf(lerp(top, Color.White, 0.1f), lerp(bottom, Color(0xFF1A1035), 0.1f))))
                Spacer(Modifier.width(6.dp))
                Text(
                    displayName(v.name), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = if (focused) DockInk.Ink else DockInk.Text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val dot = when {
                    v.fresh -> DockInk.Mint
                    v.wavedAtMe -> DockInk.Butter
                    else -> null
                }
                if (dot != null) Box(Modifier.padding(start = 4.dp).size(6.dp).clip(CircleShape).background(dot))
            }
        }
    }
}

/** A Duo's head and shoulders in a round window lit by [backdrop]. */
@Composable
internal fun DuoPortrait(spec: AvatarSpec, modifier: Modifier, backdrop: Brush, zoom: Float = 1f) {
    Canvas(modifier.clip(CircleShape)) {
        drawRect(backdrop)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent), Offset(size.width * 0.35f, size.height * 0.3f), size.width * 0.6f))
        drawDuoBust(spec, zoom = 1.08f * zoom, dy = 0.04f)
    }
}

/** The Plaza's menu for someone, opened by a long press in the roll call (set by [PlazaScreen]). */
private object PlazaMenus {
    var open: (Visitor) -> Unit = {}
}

// --- The Dock ------------------------------------------------------------------------------------------------------

/**
 * The Dock itself (PlazaArt.kt) with the crowd living on it (PlazaWorld.kt), the highlighted Duo's name card floating
 * beside them and its star's name in the sky. One frame clock steps the world and redraws the canvas, about 60 times a
 * second however fast the screen refreshes; it rests while something covers the screen or nobody has used Tandem for
 * a while, and with Reduce motion everyone simply stands about, still.
 */
@Composable
private fun PlazaScene(crowd: List<Visitor>, focused: String?, data: io.github.zahakj.tandem.pass.PlazaData, modifier: Modifier) {
    val still = Themes.still || Store.settings.reduceMotion
    val on = rememberAmbient(!still)
    val world = remember { PlazaWorld(System.nanoTime()) }
    val painter = remember { PainterKeeper.take() }
    DisposableEffect(painter) { onDispose { PainterKeeper.give(painter) } }
    val theme = Themes.live
    val look = remember(theme) { PainterKeeper.look(theme) }
    val frame = remember { mutableLongStateOf(0L) }
    val time = remember { floatArrayOf(0f) }
    var hour by remember { mutableFloatStateOf(hourNow()) }
    val me = data.me.avatar
    // Every Duo met, oldest first: the constellation.
    val met = remember(data.visitors) { data.visitors.filter { !it.hidden }.sortedBy { it.firstMet } }
    val starKeys = remember(met) { met.map { it.key } }
    val starColors = remember(met) { met.map { lerp(duoTop(it.avatar), Color.White, 0.3f) } }
    val bumping = TandemPass.status == TandemPass.Status.Passing

    SideEffect {
        world.sync(me, crowd.map { it.key }, crowd.map { it.avatar }, crowd.map { it.fresh })
        world.focus(focused)
        if (still) world.arrange()
        painter.constellation(starKeys, starColors, focused)
        frame.longValue++
    }
    // The light follows the clock.
    LaunchedEffect(Unit) { while (true) { delay(30_000); hour = hourNow() } }
    LaunchedEffect(on, still) {
        if (!on || still) return@LaunchedEffect
        var last = 0L
        while (true) {
            val resting = Ambient.covered || Ambient.resting
            if (resting) { last = 0L; delay(200); continue }
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else (now - last) / 1e9f
                // On a 120 Hz screen every other vsync is enough: half the work, the same smooth motion.
                if (last != 0L && dt < 0.0135f) return@withFrameNanos
                last = now
                world.step(dt)
                time[0] += dt.coerceAtMost(0.05f)
                frame.longValue = now
            }
        }
    }
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val starName = met.firstOrNull { it.key == focused }?.let { displayName(it.name) }
    val label = remember(starName) {
        starName?.let {
            measurer.measure(
                it, androidx.compose.ui.text.TextStyle(color = DockInk.Text, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, shadow = androidx.compose.ui.graphics.Shadow(Color(0xCC05040A), Offset(0f, 2f), 6f)),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
    val starAt = remember { FloatArray(3) }
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            frame.longValue
            painter.draw(this, world, time[0], hour, look, still, bumping)
            // The highlighted Duo's star wears their name.
            if (label != null && painter.focusStar(size.width, size.height, starAt)) {
                val x = (starAt[0] - label.size.width / 2f).coerceIn(8f, size.width - label.size.width - 8f)
                drawText(label, topLeft = Offset(x, starAt[1] + starAt[2] * 2.6f))
            }
        }
        val v = crowd.firstOrNull { it.key == focused }
        if (v != null) androidx.compose.runtime.key(v.key) { NameCard(v, still, painter, world, frame) }
    }
}

/** "First bump", "2nd bump", "3rd bump", then "7 bumps". */
@Composable
internal fun bumpTag(times: Int): String = when {
    times <= 1 -> Tx.s(R.string.plaza_bump_first)
    times == 2 -> Tx.s(R.string.plaza_bump_second)
    times == 3 -> Tx.s(R.string.plaza_bump_third)
    else -> Tx.p(R.plurals.plaza_bump_many, times, times)
}

/**
 * The highlighted Duo's name card, beside their head: their portrait, name and how many times you bumped into each
 * other, their greeting, the game they love and what A does, on dark glass with a fine rim, its tail pointing at them.
 * It goes on the side with more room and moves with them (placed every frame from the world, so it never trails). It
 * pops in with a spring when the highlight moves (it simply shows with Reduce motion), and keeps clear of the header,
 * the roll call, your own Duo's face and the Beacon.
 */
@Composable
private fun NameCard(v: Visitor, still: Boolean, painter: PlazaPainter, world: PlazaWorld, frame: androidx.compose.runtime.MutableLongState) {
    val live = PlazaStore.data.visitors.firstOrNull { it.key == v.key } ?: v
    val pop = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { if (!still) pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 420f)) }
    val anchor = remember { FloatArray(4) }
    val me = remember { FloatArray(4) }
    val beacon = remember { FloatArray(4) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val gap = with(density) { 14.dp.toPx() }
    val edge = with(density) { 12.dp.toPx() }
    // The header's pills sit along the top (under the bar: the Dock reaches up behind it), the roll call along the
    // bottom: the card stays between them.
    val clearTop = with(density) { (TopBarHeight + 88.dp).toPx() }
    val clearBottom = with(density) { 84.dp.toPx() }
    val left = remember { booleanArrayOf(false) }
    val tail = with(density) { 16.dp.toPx() }
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .layout { m, c ->
                val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
                layout(c.maxWidth, c.maxHeight) {
                    frame.longValue // placed again every frame the Dock moves
                    if (!painter.focusAnchor(world, c.maxWidth.toFloat(), c.maxHeight.toFloat(), anchor)) return@layout
                    val half = anchor[3]
                    val maxX = (c.maxWidth - p.width - edge).coerceAtLeast(edge)
                    val bottom = c.maxHeight - clearBottom - p.height
                    // Beside the Top, on the side with more room; its foot level with the Top's glass.
                    val roomRight = c.maxWidth - (anchor[0] + half)
                    val roomLeft = anchor[0] - half
                    left[0] = roomRight < p.width + gap + edge && roomLeft > roomRight
                    fun xOn(l: Boolean) = (if (l) anchor[0] - half - gap - p.width else anchor[0] + half + gap).coerceIn(edge, maxX)
                    var x = xOn(left[0])
                    var y = (anchor[1] + anchor[2] * 0.42f - p.height).coerceIn(clearTop, bottom.coerceAtLeast(clearTop))
                    // Never over your own Duo's face: the other side if it fits there, else up above your Top.
                    val mine = painter.ownerAnchor(world, c.maxWidth.toFloat(), c.maxHeight.toFloat(), me)
                    fun covers(cx: Float, cy: Float) = mine && cx < me[0] + me[3] && cx + p.width > me[0] - me[3] && cy < me[1] + me[2] * 0.7f && cy + p.height > me[1]
                    if (covers(x, y)) {
                        val other = xOn(!left[0])
                        val fits = if (left[0]) roomRight >= p.width + gap + edge else roomLeft >= p.width + gap + edge
                        if (fits && !covers(other, y)) { left[0] = !left[0]; x = other }
                        else y = (me[1] - gap - p.height).coerceAtLeast(clearTop)
                    }
                    // Nor over the Beacon: slid off it, to the side the highlighted Duo is on, where that is clear.
                    painter.beaconBox(c.maxWidth.toFloat(), c.maxHeight.toFloat(), beacon)
                    if (x < beacon[2] && x + p.width > beacon[0] && y < beacon[3] && y + p.height > beacon[1]) {
                        val toLeft = beacon[0] - gap - p.width
                        val toRight = beacon[2] + gap
                        val first = if (anchor[0] < (beacon[0] + beacon[2]) / 2f) toLeft else toRight
                        val second = if (first == toLeft) toRight else toLeft
                        for (cand in floatArrayOf(first, second)) if (cand >= edge && cand <= maxX && !covers(cand, y)) { x = cand; break }
                    }
                    p.place(x.toInt(), y.toInt())
                }
            }
            .graphicsLayer {
                val s = 0.7f + 0.3f * pop.value
                scaleX = s; scaleY = s
                alpha = pop.value.coerceIn(0f, 1f)
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (left[0]) 1f else 0f, 1f)
            }
            .drawBehind {
                // The tail, from the card's foot towards the Duo.
                frame.longValue
                val sx = if (left[0]) -1f else 1f
                val x0 = if (left[0]) size.width - 3.dp.toPx() else 3.dp.toPx()
                val y0 = size.height * 0.72f
                val path = Path().apply {
                    moveTo(x0, y0)
                    lineTo(x0 - sx * tail * 1.3f, y0 + tail)
                    lineTo(x0 + sx * 2.dp.toPx(), y0 + tail * 0.88f)
                    close()
                }
                drawPath(path, DockInk.Ink.copy(alpha = 0.94f))
            }
            .widthIn(min = 200.dp, max = 270.dp)
            .shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.45f))
            .background(DockInk.card, shape)
            .border(1.dp, DockInk.rim, shape)
            .padding(start = 12.dp, end = 14.dp, top = 10.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape).padding(1.dp)) {
                DuoPortrait(live.avatar, Modifier.fillMaxSize(), Brush.linearGradient(listOf(lerp(duoTop(live.avatar), Color.White, 0.15f), lerp(duoBottom(live.avatar), Color.White, 0.15f))))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f, fill = false)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(displayName(live.name), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = DockInk.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.clip(RoundedCornerShape(50)).background(DockInk.Pink.copy(alpha = 0.18f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                        Text(if (live.fresh) Tx.s(R.string.plaza_new_badge) else bumpTag(live.times), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = DockInk.PinkSoft, maxLines = 1)
                    }
                }
                Text(Tx.s(greetingRes(live.greeting)), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = DockInk.Soft, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.padding(top = 8.dp, bottom = 6.dp).fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.09f)))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val fav = live.favorite
            if (fav != null) {
                Box(Modifier.size(width = 20.dp, height = 16.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF0B0A12)), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(9.dp)) { drawHeart(DockInk.Pink) }
                }
                Spacer(Modifier.width(6.dp))
                Text(Tx.s(R.string.plaza_loves), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = DockInk.Faint, maxLines = 1)
                Spacer(Modifier.width(4.dp))
                Text(fav, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = DockInk.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            } else Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            val bold = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
            ButtonHint("A", Tx.s(if (live.waved) R.string.plaza_hint_waved else R.string.plaza_hint_wave), DockInk.Mint, tappable = false, textColor = DockInk.Text, labelStyle = bold)
        }
    }
}

/** A small heart filling this scope. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHeart(c: Color) {
    val w = size.width
    val h = size.height
    val p = Path().apply {
        moveTo(w / 2f, h * 0.95f)
        cubicTo(-w * 0.3f, h * 0.35f, w * 0.18f, -h * 0.25f, w / 2f, h * 0.25f)
        cubicTo(w * 0.82f, -h * 0.25f, w * 1.3f, h * 0.35f, w / 2f, h * 0.95f)
        close()
    }
    drawPath(p, c)
}

/**
 * The square's painter, kept a minute after the Plaza goes: the town it paints once (its pictures of the sky, the clouds and the deck,
 * drawn in software on the main thread) is ready again when you come back, from Me (X and B) or soon after. Then it goes,
 * with its pictures. Main thread only.
 */
private object PainterKeeper {
    private var kept: PlazaPainter? = null
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val drop = Runnable { kept = null }

    fun take(): PlazaPainter {
        main.removeCallbacks(drop)
        return kept?.also { kept = null } ?: PlazaPainter()
    }

    fun give(p: PlazaPainter) {
        kept = p
        main.removeCallbacks(drop)
        main.postDelayed(drop, 60_000)
    }

    private var look: PlazaLook? = null

    /** The look for [theme]: the same object while its colours stay, so the kept Dock isn't painted again. */
    fun look(theme: ThemeSpec): PlazaLook = PlazaLook.of(theme).let { l -> look?.takeIf { it.key == l.key } ?: l.also { look = it } }
}

/**
 * The hour of the day now, with its minutes (14.5 is half past two in the afternoon). For checking the light at other
 * hours, `adb shell setprop debug.tandem.plaza_hour 14.5` sets it (an empty value goes back to the clock).
 */
private fun hourNow(): Float {
    val forced = runCatching {
        Class.forName("android.os.SystemProperties").getMethod("get", String::class.java).invoke(null, "debug.tandem.plaza_hour") as String
    }.getOrNull()?.toFloatOrNull()
    return forced ?: java.time.LocalTime.now().let { it.hour + it.minute / 60f }
}

// --- Someone's menu ------------------------------------------------------------------------------------------------

@Composable
private fun VisitorMenu(v: Visitor?, close: () -> Unit) {
    val shown = rememberLatest(v)
    val route = "$ROUTE:menu"
    PanelGuard(v != null)
    OverlayPanel(v != null, onClose = close) {
        val s = shown ?: return@OverlayPanel
        val live = PlazaStore.data.visitors.firstOrNull { it.key == s.key } ?: s
        val target = rememberFocusTarget(route, listOf("wave", "hide", "block"))
        val name = displayName(live.name)
        PanelSurface(Modifier.width(420.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                DuoPortrait(live.avatar, Modifier.size(60.dp), Brush.linearGradient(listOf(lerp(duoTop(live.avatar), Color.White, 0.15f), lerp(duoBottom(live.avatar), Color.White, 0.15f))))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(Tx.s(greetingRes(live.greeting)), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuRow(
                    Tx.s(if (live.waved) R.string.plaza_menu_unwave else R.string.plaza_menu_wave), null, "wave", route, target, Palette.Butter, Glyph.Heart,
                ) {
                    val on = !live.waved
                    PlazaStore.update { PassBook.setWave(it, live.key, on) }
                    Sounds.toggle(on)
                    Toasts.show(if (on) Tx.s(R.string.plaza_waved_done, name) else Tx.s(R.string.plaza_unwaved_done))
                    close()
                }
                MenuRow(Tx.s(R.string.plaza_menu_hide), null, "hide", route, target, Palette.Lavender, Glyph.Eye) {
                    PlazaStore.update { PassBook.hide(it, live.key) }
                    Sounds.toggle(false)
                    close()
                    Undo.offer(Tx.s(R.string.plaza_hidden_done, name)) { PlazaStore.update { PassBook.unhide(it, live.key) } }
                    Nav.focusTick++
                }
                HoldMenuRow(Tx.s(R.string.plaza_menu_block), "block", route, target) {
                    val was = PlazaStore.data.visitors.firstOrNull { it.key == live.key }
                    PlazaStore.update { PassBook.block(it, live.key) }
                    close()
                    Undo.offer(Tx.s(R.string.plaza_blocked_done, name)) { PlazaStore.update { PassBook.unblock(it, live.key, was) } }
                    Nav.focusTick++
                }
            }
            Text(Tx.s(R.string.plaza_menu_note), style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp, start = 4.dp))
        }
    }
}

// --- Cards: the bottom screen ----------------------------------------------------------------------------------

/** The bottom screen while the Plaza or Me is open (BottomScreen.kt asks [PlazaBottom.active] first). */
@Composable
fun PlazaBottomView() {
    val v = PlazaBottom.visitor?.let { f -> PlazaStore.data.visitors.firstOrNull { it.key == f.key } ?: f }
    Box(Modifier.fillMaxSize()) {
        // The same world goes on below: the deck's underside and the cloud sea, the cards standing in it.
        PlazaUnder(Modifier.fillMaxSize())
        CompositionLocalProvider(LocalInDock provides true) {
            AnimatedContent(
                if (PlazaBottom.showMe) "me" else v?.key ?: "none", label = "plaza-bottom",
                transitionSpec = { (fadeIn(Motion.fade(220)) + scaleIn(tween(260), initialScale = 0.96f)) togetherWith fadeOut(Motion.fade(160)) },
            ) { which ->
                Box(Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
                    when (which) {
                        "me" -> MyCard(Modifier.fillMaxSize())
                        "none" -> PlazaIdle(Modifier.fillMaxSize())
                        else -> v?.let { VisitorCard(it, Modifier.fillMaxSize()) }
                    }
                }
            }
        }
    }
}

/** True on the bottom screen's Plaza, where a card stands in the Dock's world ([PlazaUnder]) instead of on a stage of its own. */
private val LocalInDock = androidx.compose.runtime.staticCompositionLocalOf { false }

/** The view below the Dock (PlazaArt.kt's [PlazaUnderPainter]), in the hour's light and the theme's colours. */
@Composable
private fun PlazaUnder(modifier: Modifier) {
    val still = Themes.still || Store.settings.reduceMotion
    rememberAmbient(!still)
    val painter = remember { PlazaUnderPainter() }
    val theme = Themes.live
    val look = remember(theme) { PainterKeeper.look(theme) }
    var hour by remember { mutableFloatStateOf(hourNow()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); hour = hourNow() } }
    Canvas(modifier) { painter.draw(this, if (still) 0f else Ambient.ms / 1000f, hour, look, still) }
}

/** The bottom screen on the Plaza with nobody highlighted: you, waving, with your passes and what Bump is doing. */
@Composable
private fun PlazaIdle(modifier: Modifier) {
    val d = PlazaStore.data
    val (line, color) = statusLine(TandemPass.status)
    CardShell(avatarTheme(d.me.avatar), modifier) { compact ->
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AvatarView(d.me.avatar, Modifier.fillMaxSize().padding(top = 8.dp), waving = true, headroom = avatarHeadroom(d.me.avatar))
        }
        NameLine(displayName(d.me.name), avatarTheme(d.me.avatar))
        Spacer(Modifier.height(8.dp))
        FactRow(listOf(Fact(line, color), Fact(Tx.p(R.plurals.plaza_your_passes, d.passes, d.passes), Palette.Sky)), compact)
    }
}

/** Your own card, as people you pass will see it. */
@Composable
fun MyCard(modifier: Modifier = Modifier) {
    val d = PlazaStore.data
    val (fav, recent) = remember(d.me, Libraries.all, Store.meta) { TandemPass.previewTitles() }
    PassCardView(d.me.avatar, d.me.name, d.me.greeting, fav, recent, modifier, lines = listOf(Tx.p(R.plurals.plaza_their_passes, d.passes, d.passes)), header = Tx.s(R.string.plaza_card_preview_header))
}

@Composable
private fun VisitorCard(v: Visitor, modifier: Modifier) {
    val times = Tx.p(R.plurals.plaza_passed_times, v.times, v.times)
    val last = lastLine(v.lastMet)
    val lines = buildList {
        add(listOf(times, last).joinParts())
        add(Tx.p(R.plurals.plaza_their_passes, v.theirPasses, v.theirPasses))
        add(Tx.s(R.string.plaza_first_met, Dates.text(v.firstMet, DateKind.Added)))
    }
    val badge = when {
        v.wavedAtMe -> Tx.s(R.string.plaza_waved_at_you)
        v.waved && v.waveSent -> Tx.s(R.string.plaza_wave_sent)
        v.waved -> Tx.s(R.string.plaza_you_waved)
        else -> null
    }
    PassCardView(v.avatar, v.name, v.greeting, v.favorite, v.recent, modifier, lines = lines, badge = badge, react = v.lastMet)
}

/** "last at 18:40" today, "last 21 Nov" before. */
private fun lastLine(ms: Long): String {
    val day = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    return if (day == java.time.LocalDate.now()) Tx.s(R.string.plaza_last_at, Tx.time(java.util.Date(ms)))
    else Tx.s(R.string.plaza_last_on, Dates.text(ms, DateKind.DayMonth))
}

/**
 * A card's shell, in the Dock's look. On the bottom screen's Plaza ([LocalInDock]) the card stands in the world itself:
 * no box, the Duo on a little floating platform, the name lit like the scene's text. Elsewhere (Settings' preview) it
 * is dark glass with a fine rim, its top a little stage at dusk (a sky with a few stars, a deck with a ring of light).
 * [content] gets whether the card is small (Settings' 300 dp preview), to drop what doesn't fit; its text is light by
 * default.
 */
@Composable
private fun CardShell(theme: Color, modifier: Modifier, content: @Composable ColumnScope.(compact: Boolean) -> Unit) {
    val inDock = LocalInDock.current
    BoxWithConstraints(modifier) {
        val compact = maxHeight < 380.dp
        val shape = RoundedCornerShape(if (compact) 22.dp else 30.dp)
        Column(
            if (inDock) Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)
            else Modifier.fillMaxSize()
                .shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.4f))
                .clip(shape)
                .background(Brush.verticalGradient(listOf(DockInk.CardTop, DockInk.CardBottom)))
                .drawBehind { cardStage(theme, compact) }
                .border(1.5.dp, DockInk.rim, shape)
                .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 10.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { OnDock { content(compact) } }
    }
}

/** The stage behind a card's Duo: a dusk sky fading into the card, a few stars, the deck and a ring of light. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.cardStage(theme: Color, compact: Boolean) {
    val stage = size.height * (if (compact) 0.7f else 0.62f)
    drawRect(
        Brush.verticalGradient(
            0f to Color(0xFF1D1647), 0.45f to Color(0xFF4A2C78), 0.78f to Color(0xFF9A5288).copy(alpha = 0.85f), 1f to Color(0x002A2452),
            startY = 0f, endY = stage,
        ),
        size = Size(size.width, stage),
    )
    // A few stars, the same every time.
    val u = size.minDimension
    for (i in 0 until 14) {
        val x = ((i * 0.618f + 0.11f) % 1f) * size.width
        val y = ((i * 0.377f + 0.07f) % 1f) * stage * 0.5f
        drawCircle(Color.White.copy(alpha = 0.35f + 0.4f * ((i * 7) % 5) / 4f), u * (0.0035f + 0.003f * (i % 3)), Offset(x, y))
    }
    // The deck: a wide oval rising into the stage, polished, with the Duo's ring of light.
    val deckY = stage * 0.92f
    drawOval(
        Brush.verticalGradient(listOf(Color(0xFF4A3F8F), Color(0xFF2C2560), Color(0x00161230)), deckY - u * 0.1f, deckY + u * 0.3f),
        Offset(-size.width * 0.3f, deckY - u * 0.1f), Size(size.width * 1.6f, u * 0.5f),
    )
    drawOval(
        Brush.horizontalGradient(listOf(Color(0x00FFB0C0), Color(0xFFFFB0C0).copy(alpha = 0.6f), Color(0x00B8A8FF))),
        Offset(-size.width * 0.3f, deckY - u * 0.1f), Size(size.width * 1.6f, u * 0.5f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()),
    )
}

/**
 * What a card's Duo stands on, at the foot of this scope (the Duo's box): a ring of light on the card's stage, or on
 * the Dock itself a little floating platform, lit round its rim, glowing underneath.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.duoRing(inDock: Boolean) {
    val u = size.height * 0.5f
    val ring = Offset(size.width / 2f, size.height - 5.dp.toPx())
    if (inDock) {
        val rx = u * 0.55f
        val ry = u * 0.12f
        val cy = ring.y - ry * 0.5f
        val glow = DockInk.Mint
        drawOval(Brush.radialGradient(listOf(glow.copy(alpha = 0.4f), Color.Transparent), Offset(ring.x, cy + ry), rx * 1.2f), Offset(ring.x - rx * 1.2f, cy - ry * 0.5f), Size(rx * 2.4f, ry * 2.6f))
        drawOval(Brush.verticalGradient(listOf(lerp(DockInk.Lilac, DockInk.CardBottom, 0.55f), DockInk.CardBottom), cy, cy + ry * 1.5f), Offset(ring.x - rx, cy - ry + ry * 0.45f), Size(rx * 2f, ry * 2f))
        drawOval(Brush.verticalGradient(listOf(lerp(DockInk.Lilac, Color.White, 0.35f), lerp(DockInk.Lilac, DockInk.CardTop, 0.45f)), cy - ry, cy + ry), Offset(ring.x - rx, cy - ry), Size(rx * 2f, ry * 2f))
        drawOval(glow, Offset(ring.x - rx * 0.86f, cy - ry * 0.86f), Size(rx * 1.72f, ry * 1.72f), alpha = 0.85f, style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
        return
    }
    drawOval(Brush.radialGradient(listOf(DockInk.Mint.copy(alpha = 0.35f), Color.Transparent), ring, u * 0.5f), Offset(ring.x - u * 0.5f, ring.y - u * 0.11f), Size(u, u * 0.22f))
    drawOval(DockInk.Mint.copy(alpha = 0.8f), Offset(ring.x - u * 0.36f, ring.y - u * 0.07f), Size(u * 0.72f, u * 0.14f), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
}

/** A name in black type with a short bar of the person's colour under it. */
@Composable
private fun NameLine(name: String, theme: Color, compact: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(name, style = (if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall).copy(fontWeight = FontWeight.Black).onArt(), color = DockInk.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.padding(top = 3.dp).width(36.dp).height(4.dp).clip(RoundedCornerShape(50)).background(lerp(theme, Color.White, 0.2f)))
    }
}

private class Fact(val text: String, val color: Color)

/** Small facts as dark chips with a glowing dot, wrapping onto a second line when they must. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FactRow(facts: List<Fact>, compact: Boolean) {
    FlowRow(
        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp), maxLines = if (compact) 1 else 3,
    ) {
        for (f in facts) Row(
            Modifier.clip(RoundedCornerShape(50)).background(DockInk.Chip).border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50))
                .padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(f.color))
            Spacer(Modifier.width(6.dp))
            Text(f.text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = DockInk.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * A Tandem Pass card, big: the Duo waving on a little stage at dusk, the greeting in a speech bubble, the name, a few
 * facts about the bumps as chips, and the games (with their art when the game is in your library too).
 */
@Composable
fun PassCardView(
    avatar: AvatarSpec, name: String, greeting: Int, favorite: String?, recent: String?, modifier: Modifier = Modifier,
    lines: List<String> = emptyList(), badge: String? = null, header: String? = null, react: Any? = null,
) {
    val theme = avatarTheme(avatar)
    CardShell(theme, modifier) { compact ->
        if (header != null) Text(
            header.uppercase(Lang.locale), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, letterSpacing = 1.2.sp),
            color = DockInk.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        SpeechBubble(Tx.s(greetingRes(greeting)), theme, Modifier.padding(top = 4.dp))
        val inDock = LocalInDock.current
        Box(Modifier.weight(1f).fillMaxWidth().drawBehind { duoRing(inDock) }) {
            AvatarView(avatar, Modifier.fillMaxSize().padding(vertical = 2.dp), react = react, waving = true, headroom = avatarHeadroom(avatar))
            if (badge != null) Box(
                Modifier.align(Alignment.TopEnd).shadow(4.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50))
                    .background(DockInk.Butter).padding(horizontal = 10.dp, vertical = 3.dp),
            ) { FitText(badge, MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = DockInk.Ink) }
        }
        NameLine(displayName(name), theme, compact)
        if (lines.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            val dots = listOf(DockInk.Mint, DockInk.Sky, DockInk.Lilac)
            FactRow(lines.mapIndexed { i, l -> Fact(l, dots[i % dots.size]) }, compact)
        }
        if (!compact && (favorite != null || recent != null)) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (favorite != null) GameLine(Tx.s(R.string.plaza_fav_label), favorite, DockInk.Pink, Modifier.weight(1f))
                if (recent != null) GameLine(Tx.s(R.string.plaza_recent_label), recent, DockInk.Sky, Modifier.weight(1f))
            }
        }
    }
}

/** A greeting in a speech bubble of dark glass, its tail pointing down at whoever says it. */
@Composable
internal fun SpeechBubble(text: String, color: Color, modifier: Modifier = Modifier) {
    val fill = DockInk.Ink
    val rim = lerp(color, Color.White, 0.35f).copy(alpha = 0.7f)
    Box(
        modifier
            .drawBehind {
                val t = 7.dp.toPx()
                val path = Path().apply {
                    moveTo(size.width / 2f - t, size.height - 1f)
                    lineTo(size.width / 2f, size.height + t)
                    lineTo(size.width / 2f + t, size.height - 1f)
                    close()
                }
                drawPath(path, fill)
                drawPath(path, rim, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            }
            .widthIn(max = 280.dp)
            .shadow(8.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.4f))
            .clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(listOf(DockInk.CardTop, fill)))
            .border(1.dp, rim, RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 7.dp),
    ) { Text(text, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = DockInk.Soft, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) }
}

/** A game on a card: its art when you have it, its title, and what it is to them. */
@Composable
private fun GameLine(label: String, title: String, color: Color, modifier: Modifier) {
    val game = remember(title, Libraries.all) { PlazaGames.find(title) }
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(DockInk.Chip).border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(16.dp)).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).shadow(3.dp, RoundedCornerShape(11.dp)).clip(RoundedCornerShape(11.dp)).background(Color(0xFF0B0A12))) {
            if (game != null) GameArt(game) else TandemIconTile(TIcon.Controller, color)
        }
        Column(Modifier.padding(start = 9.dp).weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DockInk.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A card's game title in your own library, matched loosely (case, punctuation and region tags aside); never a hidden one. */
object PlazaGames {
    private var cache: Pair<Any?, Map<String, Game>>? = null

    fun key(title: String): String = title.lowercase().replace(Regex("""[(\[].*?[)\]]"""), "").filter { it.isLetterOrDigit() }

    fun find(title: String): Game? {
        val libs = Libraries.all
        val map = cache?.takeIf { it.first === libs }?.second ?: Libraries.games.filter { !Privacy.isHidden(it) }
            .groupBy { key(it.title) }.mapValues { it.value.first() }.also { cache = libs to it }
        return map[key(title)]
    }
}

/** The Plaza tile's badge: how many people are new there (nothing in private mode or when there are none). */
@Composable
fun PlazaBadge(size: androidx.compose.ui.unit.Dp, modifier: Modifier) {
    if (Privacy.enabled) return
    val n = PassBook.newCount(PlazaStore.data)
    if (n == 0) return
    val d = (size.value * 0.3f).coerceIn(16f, 30f).dp
    val sp = with(androidx.compose.ui.platform.LocalDensity.current) { (d * 0.56f).toSp() }
    Box(
        modifier.padding(size * 0.05f).size(d).clip(CircleShape).background(Color(0xFFFF5A6E)).border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (n > 9) "9+" else "$n", color = Color.White, maxLines = 1,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = sp, lineHeight = sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black),
        )
    }
}

// --- Arrivals anywhere ---------------------------------------------------------------------------------------------

/**
 * Someone new passed while Tandem is in front but not on the Plaza: the Passby jingle and a toast that opens the
 * Plaza. Composed once at the root of the library.
 */
@Composable
fun PlazaArrivals() {
    // Private mode coming on pauses passing at once (and going off lets it pass again).
    val ctx = LocalContext.current
    val private = Privacy.enabled
    LaunchedEffect(private) { TandemPass.refresh(ctx) }
    val arrivals = TandemPass.arrivals
    val seen = remember { intArrayOf(arrivals) }
    LaunchedEffect(arrivals) {
        if (arrivals == seen[0]) return@LaunchedEffect
        seen[0] = arrivals
        if (Nav.route == Route.Tool(PlazaUi.ID) || Privacy.enabled) return@LaunchedEffect
        Sounds.goodNews()
        val name = TandemPass.lastArrival?.let { displayName(it) } ?: return@LaunchedEffect
        Toasts.show(Tx.s(R.string.plaza_arrival, name), Toasts.DEFAULT_MS + 1500, Toasts.Action(Tx.s(R.string.plaza_arrival_open)) { PlazaUi.open() })
    }
}

/**
 * The Plaza's empty note, under the square: Pip beside the line and its button, so it fits the strip the visitors
 * use (136 dp). [EmptyNote]'s Pip above the words overflowed it, and only Pip showed.
 */
@Composable
private fun PlazaNote(line: String, action: String, focus: Modifier, modifier: Modifier, mood: Int, onAction: () -> Unit) {
    // A dark glass card on one line: Pip, the note, and what to do about it.
    Box(modifier.padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier.widthIn(max = 640.dp).shadow(14.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).background(DockInk.card)
                .border(1.dp, DockInk.rim, RoundedCornerShape(22.dp)).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Pip(44.dp, mood = mood)
            Spacer(Modifier.width(12.dp))
            Text(line, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DockInk.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(14.dp))
            PillButton(action, DockInk.Mint, focus, onClick = onAction)
        }
    }
}

/**
 * A corner of the Dock at dusk, filling this scope: the sky with a few stars, the cloud sea's glow, and the deck with its
 * rim of light along the bottom. For small stages of Duos (the Plaza's panel).
 */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.dockCorner() {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(0f to Color(0xFF0C0A20), 0.4f to Color(0xFF1D1647), 0.7f to Color(0xFF4A2C78), 0.86f to Color(0xFFB85A8C), 1f to Color(0xFFFF9F8A), endY = h * 0.78f))
    for (i in 0 until 18) {
        val x = ((i * 0.618034f + 0.21f) % 1f) * w
        val y = ((i * 0.414213f + 0.09f) % 1f) * h * 0.45f
        drawCircle(Color.White, 0.8f + (i % 3) * 0.5f, Offset(x, y), alpha = 0.3f + 0.5f * ((i * 7) % 5) / 4f)
    }
    val deckTop = h * 0.72f
    drawOval(
        Brush.verticalGradient(listOf(Color(0xFF4A3F8F), Color(0xFF2C2560), Color(0xFF161230)), deckTop, h * 1.4f),
        Offset(-w * 0.3f, deckTop), Size(w * 1.6f, h * 0.9f),
    )
    drawOval(
        Brush.horizontalGradient(listOf(Color(0xFFFFB0C0), Color(0xFFB8A8FF).copy(alpha = 0.5f), Color(0x00B8A8FF))),
        Offset(-w * 0.3f, deckTop), Size(w * 1.6f, h * 0.9f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()),
    )
}
