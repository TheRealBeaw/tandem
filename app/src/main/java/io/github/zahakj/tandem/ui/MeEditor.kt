package io.github.zahakj.tandem.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Collections
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.PlazaStore
import io.github.zahakj.tandem.pass.AvatarColors
import io.github.zahakj.tandem.pass.AvatarPart
import io.github.zahakj.tandem.pass.AvatarSpec
import io.github.zahakj.tandem.pass.CardCodec
import io.github.zahakj.tandem.pass.DuoParts
import io.github.zahakj.tandem.pass.Greetings
import io.github.zahakj.tandem.pass.MeCard
import io.github.zahakj.tandem.pass.TandemPass
import kotlinx.coroutines.launch

/*
 * Me: the Duo maker for Tandem Pass (Route.Tool("me")). A big live preview on the left, standing on a little deck at
 * dusk, that blinks, bobs and hops at every change; on the right the parts by tab (L1 / R1), each choice a small
 * drawing of your Duo with it. X makes a surprise Duo, Y undoes, B is done (every change is saved as it is made). The
 * Card tab holds the name, the greeting and the favourite game. The first time, Pip walks you through it in three short
 * steps.
 */

/**
 * One row of choices: [part]'s numbers in [options] (the Bottom's emblem and shape share the Top part, so their rows
 * are made from the look worn now). [id] names the row in focus keys.
 */
private class PartRow(val id: String, val part: AvatarPart, @StringRes val title: Int, val kind: Kind, val zoom: Zoom, @StringRes val hint: Int = 0) {
    enum class Kind { Card, Chip, Shell, Glow, Dot }

    /** The numbers offered, given the look worn now. */
    fun options(now: AvatarSpec): IntArray = when (id) {
        EMBLEM -> IntArray(DuoParts.Emblem.COUNT) { DuoParts.topFor(it, DuoParts.baseOf(now.top)) }
        BASE -> IntArray(DuoParts.Base.COUNT) { DuoParts.topFor(DuoParts.emblemOf(now.top), it) }
        else -> DuoParts.options(part)
    }

    /** What [value] is as a choice in this row (the same for every number that draws alike). */
    fun art(value: Int): Int = when (id) {
        EMBLEM -> DuoParts.emblemOf(value)
        BASE -> DuoParts.baseOf(value)
        else -> DuoParts.art(part, value)
    }

    fun key(value: Int) = "$id:${art(value)}"

    companion object {
        const val EMBLEM = "Emblem"
        const val BASE = "Base"
        fun of(part: AvatarPart, @StringRes title: Int, kind: Kind, zoom: Zoom, @StringRes hint: Int = 0) = PartRow(part.name, part, title, kind, zoom, hint)
    }
}

/** A tab of the maker and its rows. */
private enum class MeTab(@StringRes val title: Int, val rows: List<PartRow>) {
    Top(R.string.plaza_tab_top, listOf(
        PartRow.of(AvatarPart.Shape, R.string.plaza_part_shape, PartRow.Kind.Card, Zoom.Head),
        PartRow.of(AvatarPart.Skin, R.string.plaza_part_skin, PartRow.Kind.Shell, Zoom.Head, R.string.plaza_part_skin_hint),
        PartRow.of(AvatarPart.Glasses, R.string.plaza_part_glasses, PartRow.Kind.Chip, Zoom.Head),
        PartRow.of(AvatarPart.Headwear, R.string.plaza_part_headwear, PartRow.Kind.Chip, Zoom.Whole, R.string.plaza_part_finish_hint),
    )),
    Face(R.string.plaza_tab_face, listOf(
        PartRow.of(AvatarPart.Eyes, R.string.plaza_part_eyes, PartRow.Kind.Chip, Zoom.Face),
        PartRow.of(AvatarPart.EyeColor, R.string.plaza_part_eye_color, PartRow.Kind.Glow, Zoom.Face),
        PartRow.of(AvatarPart.Mouth, R.string.plaza_part_mouth, PartRow.Kind.Chip, Zoom.Face),
        PartRow.of(AvatarPart.Brows, R.string.plaza_part_brows, PartRow.Kind.Chip, Zoom.Face),
        PartRow.of(AvatarPart.Cheeks, R.string.plaza_part_cheeks, PartRow.Kind.Chip, Zoom.Face),
        PartRow.of(AvatarPart.EyeSize, R.string.plaza_part_eye_size, PartRow.Kind.Chip, Zoom.Face),
        PartRow.of(AvatarPart.EyeGap, R.string.plaza_part_eye_gap, PartRow.Kind.Chip, Zoom.Face),
    )),
    Crest(R.string.plaza_tab_crest, listOf(
        PartRow.of(AvatarPart.Hair, R.string.plaza_part_hair, PartRow.Kind.Chip, Zoom.Crest),
        PartRow.of(AvatarPart.HairColor, R.string.plaza_part_hair_color, PartRow.Kind.Dot, Zoom.Crest),
    )),
    Bottom(R.string.plaza_tab_bottom, listOf(
        PartRow.of(AvatarPart.TopColor, R.string.plaza_part_top_color, PartRow.Kind.Shell, Zoom.Body),
        PartRow(PartRow.BASE, AvatarPart.Top, R.string.plaza_part_neck, PartRow.Kind.Chip, Zoom.Body),
        PartRow(PartRow.EMBLEM, AvatarPart.Top, R.string.plaza_part_emblem, PartRow.Kind.Chip, Zoom.Body),
        PartRow.of(AvatarPart.Beard, R.string.plaza_part_beard, PartRow.Kind.Chip, Zoom.Body),
    )),
    Build(R.string.plaza_tab_build, listOf(
        PartRow.of(AvatarPart.Height, R.string.plaza_part_height, PartRow.Kind.Chip, Zoom.Steps),
        PartRow.of(AvatarPart.Build, R.string.plaza_part_build, PartRow.Kind.Chip, Zoom.Steps),
        PartRow.of(AvatarPart.Nose, R.string.plaza_part_nose, PartRow.Kind.Chip, Zoom.Hinge),
    )),
    Extras(R.string.plaza_tab_extras, listOf(
        PartRow.of(AvatarPart.FaceExtra, R.string.plaza_part_face_extra, PartRow.Kind.Chip, Zoom.Decal),
        PartRow.of(AvatarPart.Earrings, R.string.plaza_part_earrings, PartRow.Kind.Chip, Zoom.Charm),
    )),
    Colour(R.string.plaza_tab_colour, listOf(PartRow.of(AvatarPart.Theme, R.string.plaza_part_theme, PartRow.Kind.Dot, Zoom.Whole, R.string.plaza_part_theme_hint))),
    Card(R.string.plaza_tab_card, emptyList()),
}

/**
 * Where a choice's drawing and the big preview zoom in (pivots in the 100 × 120 box a Duo stands in): the glass for the
 * face, the Top for its shape and bezel, a little higher for crests, the hinge, the Bottom for its belly, the charm at
 * the Bottom's shoulder. [stage] and [stageY] are the preview's: gentle, so nothing it zooms on leaves the stage.
 */
private enum class Zoom(val scale: Float, val x: Float, val y: Float, val stage: Float, val stageY: Float) {
    Face(1.9f, 50f, 45f, 1.25f, 0.4f), Head(1.3f, 50f, 46f, 1.08f, 0.4f), Crest(1.25f, 50f, 30f, 1.08f, 0.3f),
    Hinge(2f, 50f, 72f, 1.25f, 0.62f), Body(1.5f, 50f, 94f, 1.18f, 0.74f), Charm(1.45f, 64f, 88f, 1.12f, 0.7f),
    Decal(1.2f, 50f, 62f, 1f, 0.5f), Whole(1f, 50f, 60f, 1f, 0.5f), Steps(0.92f, 50f, 62f, 1f, 0.5f)
}

/** The Dock's dark editor colours (Me keeps them whatever the theme, like the Plaza). */
private val PanelTop = Color(0xFF231F45)
private val PanelBottom = Color(0xFF17142F)
private val ChipFill = Color(0xFF1E1A3C)
private val ChipOn = Color(0xFF34306E)
private val TabDot = Color(0xFF2A2552)

object MeEditor {
    const val ROUTE_ID = "me"

    /** The Pip guide's step while it shows (0..2), -1 when it doesn't. */
    var guide by mutableIntStateOf(-1)

    /** The zoom of the row whose choice is highlighted: the big preview moves in on it (null: the whole Duo). */
    internal var focusZoom by mutableStateOf<Any?>(null)

    /** Turn Tandem Pass on once Me is made (the switch was flipped before there was a Me). */
    var thenTurnOn = false

    /** B goes on to the Plaza instead of back (the Plaza was asked for before there was a Me). */
    var thenPlaza by mutableStateOf(false)

    fun open(turnOnAfter: Boolean = false, plazaAfter: Boolean = false) {
        thenTurnOn = turnOnAfter
        thenPlaza = plazaAfter
        guide = if (PlazaStore.data.made) -1 else 0
        Nav.go(Route.Tool(ROUTE_ID))
    }
}

private const val ROUTE = "tool:me"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeEditorScreen() {
    val ctx = LocalContext.current
    val me = PlazaStore.data.me
    var tab by remember { mutableIntStateOf(0) }
    val undo = remember { mutableStateListOf<MeCard>() }
    var edits by remember { mutableIntStateOf(0) }
    val current = MeTab.entries[tab]

    fun change(next: MeCard) {
        val before = PlazaStore.data.me
        if (next == before) return
        undo.add(before)
        if (undo.size > 40) undo.removeAt(0)
        PlazaStore.update { it.copy(me = next) }
        edits++
    }

    // The bottom screen shows the card as others will see it while you make it.
    DisposableEffect(Unit) {
        PlazaBottom.showMe = true
        onDispose { PlazaBottom.showMe = false; MeEditor.guide = -1; MeEditor.focusZoom = null; ChipPictures.clear() }
    }
    LaunchedEffect(Unit) { Selection.current = Selected.Home }
    // Done (B, or its hint): only here is Me made and what was asked for before it carried out, never when the screen
    // merely goes away (a restart behind a game, a route change from elsewhere).
    androidx.activity.compose.BackHandler(!Nav.overlayOpen && Layers.top == null) {
        if (!PlazaStore.data.made) PlazaStore.update { it.copy(made = true) }
        val turnOn = MeEditor.thenTurnOn
        val plaza = MeEditor.thenPlaza
        MeEditor.thenTurnOn = false
        MeEditor.thenPlaza = false
        // Made from the Plaza's door: Done walks on into the Plaza, and Back from there goes where you came from.
        if (plaza) Nav.replace(Route.Tool(PlazaUi.ID)) else Nav.back()
        if (turnOn) PassSwitch.turnOn(ctx) else TandemPass.refresh(ctx)
    }

    // A new tab's choices only exist once it has drawn: the highlight is handed to them then, not before (asked any
    // sooner, it fell on the first thing on screen, the top bar's chips).
    var tabsSeen by remember { mutableIntStateOf(0) }
    LaunchedEffect(tab) {
        if (MeTab.entries[tab] == MeTab.Card) MeEditor.focusZoom = null
        if (tabsSeen++ == 0) return@LaunchedEffect
        val row = MeTab.entries[tab].rows.firstOrNull()
        // A few frames: the new tab slides in, and its choices join the screen's focus list as they appear.
        repeat(6) {
            androidx.compose.runtime.withFrameNanos { }
            val ok = if (row != null) PageFocus.request(ROUTE, row.key(PlazaStore.data.me.avatar[row.part])) else false
            if (ok) return@LaunchedEffect
        }
        Nav.focusTick++
    }
    // Pip's guide never holds the buttons back: doing what a step says moves it on (L1/R1, then X or Y, then the Card tab).
    InterceptButtons(Nav.route == Route.Tool(MeEditor.ROUTE_ID) && !Nav.overlayOpen && Layers.top == null) { b ->
        when (b) {
            Button.L1, Button.R1 -> {
                // The shoulder on the side the next tab is: in Arabic the tabs run from the right.
                tab = (tab + Sides.step(left = b == Button.L1, rtl = rtlNow) + MeTab.entries.size) % MeTab.entries.size
                if (MeEditor.guide == 0) MeEditor.guide = 1
                if (MeEditor.guide == 2 && MeTab.entries[tab] == MeTab.entries.last()) MeEditor.guide = -1
                FocusMemory.forget(ROUTE)
                Sounds.page()
                true
            }
            Button.X -> { change(me.copy(avatar = AvatarSpec.random())); Sounds.confirm(); if (MeEditor.guide == 1) MeEditor.guide = 2; true }
            Button.Y -> {
                if (MeEditor.guide == 1) MeEditor.guide = 2
                val last = undo.removeLastOrNull()
                if (last == null) Toasts.show(Tx.s(R.string.plaza_undo_none)) else { PlazaStore.update { it.copy(me = last) }; edits++; Sounds.undo() }
                true
            }
            else -> false
        }
    }

    OnDock {
        Row(Modifier.fillMaxSize().padding(start = 18.dp, end = 14.dp, top = 8.dp, bottom = 10.dp)) {
            // The stage: your Duo, big, on a little deck at dusk, with your greeting and name; the camera moves in on
            // what you are choosing.
            Box(Modifier.width(280.dp).fillMaxHeight()) {
                MeStage(me, edits, (MeEditor.focusZoom as? Zoom) ?: Zoom.Whole, Modifier.fillMaxSize())
                if (MeEditor.guide >= 0) PipGuide(Modifier.align(Alignment.BottomCenter).padding(10.dp))
            }
            Spacer(Modifier.width(14.dp))
            // The choices, on a dark panel of their own.
            val panel = RoundedCornerShape(28.dp)
            Column(
                Modifier.weight(1f).fillMaxHeight()
                    .shadow(12.dp, panel, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.4f))
                    .background(Brush.verticalGradient(listOf(PanelTop, PanelBottom)), panel)
                    .border(1.dp, Color.White.copy(alpha = 0.1f), panel)
                    .padding(horizontal = 6.dp),
            ) {
                MeTabs(tab) { tab = it; FocusMemory.forget(ROUTE); Nav.focusTick++ }
                // Reads the card when picked, so the same lambda serves every look and the tabs' choices can skip.
                val pickPart = remember { { p: AvatarPart, v: Int -> val now = PlazaStore.data.me; change(now.copy(avatar = now.avatar.with(p, v))) } }
                TabStack(current, Modifier.weight(1f).fillMaxWidth()) { t, active ->
                    if (t == MeTab.Card) MeCardTab(me) { change(it) }
                    else {
                        // A hidden tab keeps the look it last showed and catches up when it shows again, so a change
                        // isn't composed eight times over behind the tab on screen.
                        val shown = remember { arrayOf(me.avatar) }
                        if (active) shown[0] = me.avatar
                        PartsTab(t, active, shown[0], pickPart)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp, start = 14.dp), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    val bold = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                    ButtonHint("X", Tx.s(R.string.plaza_hint_random), DockInk.Butter, textColor = DockInk.Text, labelStyle = bold)
                    ButtonHint("Y", Tx.s(R.string.plaza_hint_undo), DockInk.Peach, textColor = DockInk.Text, labelStyle = bold)
                    ButtonHint("B", Tx.s(R.string.plaza_hint_done), DockInk.Mint, textColor = DockInk.Text, labelStyle = bold)
                }
            }
        }
    }
}

/**
 * The big preview: a little deck at dusk (a violet sky with stars and a string of lights, clouds below, a mint ring on
 * the deck), your Duo on it with its reflection, your greeting in a bubble and your name on a white pill. The camera
 * glides in on what the highlighted choice changes and back out for the whole Duo; with Reduce motion it cuts.
 */
@Composable
private fun MeStage(me: MeCard, edits: Int, zoom: Zoom, modifier: Modifier) {
    val theme = avatarTheme(me.avatar)
    val still = Themes.still || io.github.zahakj.tandem.data.Store.settings.reduceMotion
    val glide = if (still) androidx.compose.animation.core.tween<Float>(0) else androidx.compose.animation.core.spring<Float>(dampingRatio = 0.85f, stiffness = 170f)
    val cam by androidx.compose.animation.core.animateFloatAsState(zoom.stage, glide, label = "me-cam")
    val camY by androidx.compose.animation.core.animateFloatAsState(zoom.stageY, glide, label = "me-cam-y")
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .shadow(12.dp, shape, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.4f))
            .clip(shape)
            .drawBehind { meBackdrop() }
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape),
    ) {
        AvatarView(
            me.avatar,
            Modifier.fillMaxSize().padding(top = 104.dp, bottom = 84.dp, start = 30.dp, end = 30.dp).graphicsLayer {
                scaleX = cam; scaleY = cam
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, camY)
            },
            react = edits, waving = edits == 0, lookX = if (MeEditor.focusZoom != null) 0.45f else 0f, headroom = avatarHeadroom(me.avatar),
        )
        // The greeting steps aside while the camera is close.
        SpeechBubble(
            Tx.s(greetingRes(me.greeting)), theme,
            Modifier.align(Alignment.TopStart).padding(top = 74.dp, start = 18.dp, end = 18.dp).graphicsLayer { alpha = (1f - (cam - 1f) * 2.2f).coerceIn(0f, 1f) },
        )
        NameTag(displayName(me.name), theme, Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp))
    }
}

/** The stage's dusk: sky, stars, a string of lights, a bank of clouds, the deck and its mint ring. */
private fun DrawScope.meBackdrop() {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(0f to Color(0xFF0C0A20), 0.35f to Color(0xFF1D1647), 0.62f to Color(0xFF4A2C78), 0.8f to Color(0xFFB85A8C), 1f to Color(0xFFFF9F8A), endY = h * 0.85f))
    for (i in 0 until 40) {
        val x = ((i * 0.618034f + 0.13f) % 1f) * w
        val y = ((i * 0.414213f + 0.05f) % 1f) * h * 0.55f
        drawCircle(Color.White, 0.6f + (i % 3) * 0.5f, Offset(x, y), alpha = 0.3f + 0.5f * ((i * 7) % 5) / 4f)
    }
    // A string of lights across the top, sagging.
    val sy = h * 0.035f
    val sag = h * 0.055f
    val wire = Path().apply { moveTo(-w * 0.05f, sy); quadraticTo(w * 0.5f, sy + sag * 2f, w * 1.05f, sy) }
    drawPath(wire, Color(0xFF0E0B20), alpha = 0.8f, style = Stroke(1.5.dp.toPx()))
    val bulbs = longArrayOf(0xFFFFE49A, 0xFFFFB4A2, 0xFF8FD3FF, 0xFFB8A8FF, 0xFFFF9DB0, 0xFF8EECC8)
    for (i in 1 until 9) {
        val t = i / 9f
        val x = (1 - t) * (1 - t) * (-w * 0.05f) + 2 * (1 - t) * t * w * 0.5f + t * t * w * 1.05f
        val y = (1 - t) * (1 - t) * sy + 2 * (1 - t) * t * (sy + sag * 2f) + t * t * sy
        val c = Color(bulbs[i % bulbs.size])
        val r = 5.dp.toPx()
        drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.55f), Color.Transparent), Offset(x, y + r * 1.3f), r * 3f), r * 3f, Offset(x, y + r * 1.3f))
        drawRoundRect(c, Offset(x - r * 0.6f, y + r * 0.4f), Size(r * 1.2f, r * 1.7f), CornerRadius(r * 0.6f))
    }
    // Clouds below.
    val cy = h * 0.7f
    val clouds = Path()
    val rnd = java.util.Random(5)
    for (i in 0 until 7) {
        val x = -w * 0.1f + i * w * 0.2f
        val r = w * (0.1f + rnd.nextFloat() * 0.08f)
        clouds.addOval(androidx.compose.ui.geometry.Rect(Offset(x, cy + rnd.nextFloat() * h * 0.02f), r))
    }
    clouds.addRect(androidx.compose.ui.geometry.Rect(0f, cy, w, h))
    drawPath(clouds, Brush.verticalGradient(listOf(Color(0xFFFFD3B0), Color(0xFFE58AA0), Color(0xFFA2578F)), cy - w * 0.18f, h))
    // The deck, its rim and the ring of light.
    val dy = h * 0.83f
    val deck = androidx.compose.ui.geometry.Rect(-w * 0.35f, dy - h * 0.07f, w * 1.35f, dy + h * 0.5f)
    drawOval(Brush.verticalGradient(listOf(Color(0xFF4A3F8F), Color(0xFF2C2560), Color(0xFF161230)), deck.top, deck.bottom), deck.topLeft, deck.size)
    drawOval(Brush.horizontalGradient(listOf(Color(0xFFFFB0C0), Color(0xFFB8A8FF).copy(alpha = 0.5f), Color(0x00B8A8FF))), deck.topLeft, deck.size, style = Stroke(1.5.dp.toPx()))
    val ring = Offset(w / 2f, h * 0.855f)
    drawOval(Brush.radialGradient(listOf(DockInk.Mint.copy(alpha = 0.45f), Color.Transparent), ring, w * 0.4f), Offset(ring.x - w * 0.42f, ring.y - h * 0.045f), Size(w * 0.84f, h * 0.09f))
    drawOval(DockInk.Mint, Offset(ring.x - w * 0.3f, ring.y - h * 0.026f), Size(w * 0.6f, h * 0.052f), style = Stroke(2.dp.toPx()), alpha = 0.9f)
    drawOval(Color.White, Offset(ring.x - w * 0.4f, ring.y - h * 0.04f), Size(w * 0.8f, h * 0.08f), style = Stroke(1.dp.toPx()), alpha = 0.2f)
}

/** A name as it shows: the one given, or "Friend". */
fun displayName(name: String): String = CardCodec.cleanName(name).ifEmpty { Tx.s(R.string.plaza_unnamed) }

/** A name on a white pill. */
@Composable
internal fun NameTag(name: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.shadow(8.dp, RoundedCornerShape(50), ambientColor = Color.Black.copy(alpha = 0.3f), spotColor = Color.Black.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(50)).background(DockInk.Snow)
            .widthIn(min = 120.dp)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        FitText(name, MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = DockInk.Ink)
    }
}

/**
 * The tabs: a round glyph for each, the chosen one opened into a white pill with its name. L1 and R1 at the ends, where
 * the shoulders are.
 */
@Composable
private fun MeTabs(tab: Int, pick: (Int) -> Unit) {
    // The shoulders sit where they are on the handheld, whichever way the tabs run.
    val rtl = isRtl
    val still = Themes.still || io.github.zahakj.tandem.data.Store.settings.reduceMotion
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp, start = 10.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        ShoulderKey(if (rtl) "R1" else "L1")
        Row(Modifier.weight(1f).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            MeTab.entries.forEachIndexed { i, t ->
                val on = i == tab
                Row(
                    Modifier.height(32.dp)
                        .then(if (still) Modifier else Modifier.animateContentSize(androidx.compose.animation.core.spring(dampingRatio = 0.8f, stiffness = 600f)))
                        .clip(RoundedCornerShape(50))
                        .background(if (on) DockInk.Snow else TabDot)
                        .pointerInput(i) { detectTapGestures { pick(i); Sounds.page() } }
                        .padding(horizontal = if (on) 10.dp else 0.dp)
                        .semantics { contentDescription = Tx.s(t.title) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Canvas(Modifier.size(32.dp).padding(7.dp)) { tabGlyph(t, on) }
                    if (on) FitText(
                        Tx.s(t.title), MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        Modifier.widthIn(max = 96.dp).padding(start = 2.dp, end = 4.dp), color = DockInk.Ink,
                    )
                }
            }
        }
        ShoulderKey(if (rtl) "L1" else "R1")
    }
}

@Composable
private fun ShoulderKey(label: String) {
    Box(Modifier.height(24.dp).clip(RoundedCornerShape(8.dp)).background(TabDot).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = DockInk.Muted, maxLines = 1) // tx-ok: a button's name
    }
}

/** A tab's glyph, drawn: a little Top, a face, a crest, height arrows, a belly pad, a hat, glasses, three colours, a card. */
private fun DrawScope.tabGlyph(t: MeTab, on: Boolean) {
    val c = if (on) DockInk.Ink else Color(0xFFD9D4F2)
    val w = size.width
    val h = size.height
    val pen = Stroke(w * 0.13f, cap = StrokeCap.Round)
    when (t) {
        MeTab.Top -> {
            drawRoundRect(if (on) DockInk.Mint else c, Offset(0f, h * 0.14f), Size(w, h * 0.72f), CornerRadius(w * 0.24f))
            drawRoundRect(Color(0xFF0B0A12), Offset(w * 0.15f, h * 0.27f), Size(w * 0.7f, h * 0.46f), CornerRadius(w * 0.14f))
        }
        MeTab.Face -> {
            drawCircle(c, w * 0.14f, Offset(w * 0.28f, h * 0.36f))
            drawCircle(c, w * 0.14f, Offset(w * 0.72f, h * 0.36f))
            drawArc(c, 20f, 140f, false, Offset(w * 0.3f, h * 0.38f), Size(w * 0.4f, h * 0.36f), style = pen)
        }
        MeTab.Crest -> {
            drawLine(c, Offset(w / 2f, h * 0.42f), Offset(w / 2f, h), w * 0.14f, StrokeCap.Round)
            drawCircle(c, w * 0.26f, Offset(w / 2f, h * 0.3f))
        }
        MeTab.Build -> {
            drawLine(c, Offset(w / 2f, h * 0.06f), Offset(w / 2f, h * 0.94f), w * 0.13f, StrokeCap.Round)
            val p = Path().apply {
                moveTo(w * 0.26f, h * 0.3f); lineTo(w / 2f, h * 0.06f); lineTo(w * 0.74f, h * 0.3f)
                moveTo(w * 0.26f, h * 0.7f); lineTo(w / 2f, h * 0.94f); lineTo(w * 0.74f, h * 0.7f)
            }
            drawPath(p, c, style = pen)
        }
        MeTab.Bottom -> {
            drawRoundRect(c, Offset(0f, h * 0.12f), Size(w, h * 0.76f), CornerRadius(w * 0.24f))
            val ink = if (on) DockInk.Snow else TabDot
            drawRoundRect(ink, Offset(w * 0.24f, h * 0.44f), Size(w * 0.52f, h * 0.12f), CornerRadius(w * 0.05f))
            drawRoundRect(ink, Offset(w * 0.44f, h * 0.24f), Size(w * 0.12f, h * 0.52f), CornerRadius(w * 0.05f))
        }
        MeTab.Extras -> {
            // A little star sticker.
            val p = Path()
            for (i in 0 until 10) {
                val ang = (-90f + i * 36f) * kotlin.math.PI.toFloat() / 180f
                val q = if (i % 2 == 0) w * 0.5f else w * 0.22f
                val x = w / 2f + q * kotlin.math.cos(ang)
                val y = h * 0.54f + q * kotlin.math.sin(ang)
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            drawPath(p, c, style = Stroke(w * 0.11f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        MeTab.Colour -> {
            drawCircle(Color(0xFFFF9DB0), w * 0.24f, Offset(w * 0.3f, h * 0.36f))
            drawCircle(Color(0xFF8EECC8), w * 0.24f, Offset(w * 0.7f, h * 0.36f))
            drawCircle(Color(0xFFB8A8FF), w * 0.24f, Offset(w / 2f, h * 0.68f))
        }
        MeTab.Card -> {
            drawRoundRect(c, Offset(0f, h * 0.14f), Size(w, h * 0.72f), CornerRadius(w * 0.16f), style = pen)
            drawLine(c, Offset(w * 0.22f, h * 0.42f), Offset(w * 0.58f, h * 0.42f), w * 0.12f, StrokeCap.Round)
            drawLine(c, Offset(w * 0.22f, h * 0.62f), Offset(w * 0.78f, h * 0.62f), w * 0.12f, StrokeCap.Round)
        }
    }
}

/** A tab's place in [TabStack]: its focus layer, its fade and slide, and whether it may be measured while hidden. */
private class TabSlot(shown: Boolean) {
    val layer = KeptLayer().apply { dormant = !shown }
    val alpha = androidx.compose.animation.core.Animatable(if (shown) 1f else 0f)
    val slide = androidx.compose.animation.core.Animatable(0f)
    var ready by mutableStateOf(shown)
}

/**
 * The tabs, each kept composed once made, the one on screen placed and the rest hidden, as [KeptScreen] keeps a screen:
 * not placed (so neither drawn nor reached by focus search), measured ahead, their items in a [KeptLayer] that takes
 * no focus while dormant. A tab switch was a whole new tab (some forty choice cards) composed and measured in the
 * frame the slide starts, on every visit; now it shows a tab that is already there, and the choices that don't change
 * skip. The tabs not seen yet are made ahead, nearest first, one every few frames at a quiet moment after Me opens.
 * Same look as before: the new tab fades in over 200 ms rising from a fourteenth of its height (the spring of
 * slideInVertically), the old one fades out over 120 ms.
 */
@Composable
private fun TabStack(current: MeTab, modifier: Modifier, content: @Composable (tab: MeTab, active: Boolean) -> Unit) {
    val slots = remember { HashMap<MeTab, TabSlot>() }
    // Whether the stack has drawn: the tab Me opens on shows at once, like AnimatedContent's first content.
    val opened = remember { booleanArrayOf(false) }
    androidx.compose.runtime.SideEffect { opened[0] = true }
    val ahead = remember { mutableStateListOf<MeTab>() }
    if (current !in slots) slots[current] = TabSlot(shown = !opened[0])
    for (t in ahead) if (t !in slots) slots[t] = TabSlot(shown = false)
    val now by androidx.compose.runtime.rememberUpdatedState(current)
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(350)
        val all = MeTab.entries
        while (true) {
            // Only while the buttons rest: a made tab costs a long frame, which must not land on a highlight moving.
            while (android.os.SystemClock.elapsedRealtime() - io.github.zahakj.tandem.Idle.last < 200) kotlinx.coroutines.delay(100)
            val from = now.ordinal
            val next = all.filter { it !in slots && it !in ahead }
                .minByOrNull { t -> minOf((t.ordinal - from + all.size) % all.size, (from - t.ordinal + all.size) % all.size) } ?: break
            ahead += next
            repeat(3) { androidx.compose.runtime.withFrameNanos { } }
        }
    }
    androidx.compose.ui.layout.Layout(
        content = {
            for (t in MeTab.entries) {
                val slot = slots[t] ?: continue
                androidx.compose.runtime.key(t) {
                    val shown = t == current
                    androidx.compose.runtime.SideEffect { slot.layer.dormant = !shown }
                    if (!slot.ready) LaunchedEffect(Unit) { androidx.compose.runtime.withFrameNanos { }; slot.ready = true }
                    LaunchedEffect(shown) {
                        if (shown) {
                            if (slot.alpha.value >= 1f) return@LaunchedEffect
                            launch {
                                slot.slide.snapTo(1f / 14f)
                                slot.slide.animateTo(0f, androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow, visibilityThreshold = 0.0005f))
                            }
                            slot.alpha.animateTo(1f, Motion.fade(200))
                        } else {
                            slot.alpha.animateTo(0f, Motion.fade(120))
                            slot.slide.snapTo(0f)
                        }
                    }
                    Box(
                        Modifier.layoutId(t).fillMaxSize().graphicsLayer {
                            alpha = slot.alpha.value
                            translationY = slot.slide.value * size.height
                        },
                    ) {
                        androidx.compose.runtime.CompositionLocalProvider(LocalLayer provides slot.layer) { content(t, shown) }
                    }
                }
            }
        },
        modifier = modifier,
    ) { measurables, c ->
        val placeables = measurables.map { m ->
            val t = m.layoutId as MeTab
            val slot = slots.getValue(t)
            // Hidden, it is measured from the frame after it is made, so making and measuring land in different frames.
            if (t == current || slot.ready) t to m.measure(c) else null
        }
        layout(c.maxWidth, c.maxHeight) {
            for (p in placeables) {
                if (p == null) continue
                val (t, placeable) = p
                // Placed while on screen or fading out; read here, so the fade re-places rather than recomposes.
                if (t == current || slots.getValue(t).alpha.value > 0f) placeable.place(0, 0, if (t == current) 1f else 0f)
            }
        }
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartsTab(tab: MeTab, active: Boolean, avatar: AvatarSpec, pick: (AvatarPart, Int) -> Unit) {
    // Each row's choices and focus keys (the Bottom's rows follow what you wear).
    val options = tab.rows.map { r -> r.options(avatar) }
    val keysByRow = tab.rows.mapIndexed { i, r -> options[i].map { r.key(it) } }
    val keys = keysByRow.flatten()
    // The highlight starts on what you wear now. Only the tab on screen has a target: a hidden one (kept composed by
    // TabStack) must not touch the screen's remembered item, which every tab shares.
    val worn = tab.rows.firstOrNull()?.let { it.key(avatar[it.part]) }
    if (active && worn != null && FocusMemory.get(ROUTE) !in keys) FocusMemory.remember(ROUTE, worn)
    val target = if (active) rememberFocusTarget(ROUTE, keys) else null
    val state = rememberRouteListState("$ROUTE:${tab.name}")
    val section = tab.rows.indexOfFirst { r -> target?.startsWith(r.id + ":") == true }
    KeepInView(state, if (active) section.coerceAtLeast(0) else -1)
    LazyColumn(
        Modifier.fillMaxSize().fadingEdges(state), state = state,
        contentPadding = PaddingValues(start = FocusRoomSide, end = FocusRoomSide, top = 8.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(tab.rows, key = { _, r -> r.id }) { i, r ->
            val opts = options[i]
            val wornArt = r.art(avatar[r.part])
            Column {
                val at = opts.indexOfFirst { r.art(it) == wornArt }
                SectionHead(Tx.s(r.title), if (r.hint != 0) Tx.s(r.hint) else if (r.kind == PartRow.Kind.Card) Tx.s(R.string.plaza_option_of, at + 1, opts.size) else null)
                FlowRow(
                    Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    val rowKeys = keysByRow[i]
                    for ((j, v) in opts.withIndex()) {
                        val key = rowKeys[j]
                        PartChip(r, v, avatar, r.art(v) == wornArt, key, key == target, pick)
                    }
                }
            }
        }
        if (tab == MeTab.Top) item(key = "tip") { PipTip(Modifier.padding(top = 6.dp)) }
    }
}

/** A row's title: a mint dot, the title, and a quiet note at the far end (which of how many, or a tip). */
@Composable
private fun SectionHead(title: String, note: String?) {
    Row(Modifier.fillMaxWidth().padding(start = 2.dp, end = 4.dp, top = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(DockInk.Mint))
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = DockInk.Text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        Spacer(Modifier.weight(1f))
        if (note != null) Text(note, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = DockInk.Faint, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
    }
}

/** Pip's note under the Top's choices: every Duo is a pair. */
@Composable
private fun PipTip(modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF15122C)).border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pip(36.dp, mood = 1)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(Tx.s(R.string.plaza_me_tip_title), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black), color = DockInk.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(Tx.s(R.string.plaza_me_tip), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = DockInk.Faint, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** One choice: a little Top or Bottom in a shell colour, a glow, a colour bead, or a small drawing of your Duo with it. */
@Composable
// Plain values only (the focus modifier is made inside), so a card whose choice, look and target are unchanged skips.
private fun PartChip(row: PartRow, value: Int, avatar: AvatarSpec, on: Boolean, key: String, wanted: Boolean, pick: (AvatarPart, Int) -> Unit) {
    val part = row.part
    val size = when (row.kind) {
        PartRow.Kind.Card -> Size(70f, 76f)
        PartRow.Kind.Shell -> Size(44f, 32f)
        PartRow.Kind.Glow -> Size(44f, 32f)
        PartRow.Kind.Dot -> Size(40f, 40f)
        PartRow.Kind.Chip -> Size(60f, 60f)
    }
    val shape = when (row.kind) {
        PartRow.Kind.Dot -> CircleShape
        PartRow.Kind.Shell, PartRow.Kind.Glow -> RoundedCornerShape(13.dp)
        else -> ChipShape
    }
    val opts = DuoParts.options(part)
    val label = Tx.s(R.string.plaza_option_n, opts.indexOfFirst { DuoParts.same(part, it, value) }.coerceAtLeast(0) + 1, opts.size)
    FocusCard(
        Modifier.takesFocus(ROUTE, key, wanted).width(size.width.dp).height(size.height.dp).semantics { contentDescription = label },
        glow = DockInk.Mint, shape = shape, lifts = false,
        onFocus = { Selection.current = Selected.Home; MeEditor.focusZoom = row.zoom },
        onClick = { pick(part, value) },
    ) {
        when (row.kind) {
            PartRow.Kind.Shell -> Canvas(Modifier.fillMaxSize()) { miniShell(Color(AvatarColors.of(part, value) ?: 0xFFFFFFFF), on, if (part == AvatarPart.Skin) duoGlow(avatar) else DockInk.Snow) }
            PartRow.Kind.Glow -> Canvas(Modifier.fillMaxSize()) { miniGlow(Color(AvatarColors.of(part, value) ?: 0xFFFFFFFF), on) }
            PartRow.Kind.Dot -> {
                val color = Color(AvatarColors.of(part, value) ?: 0xFFFFFFFF)
                Box(
                    Modifier.fillMaxSize().padding(if (on) 2.dp else 4.dp)
                        .then(if (on) Modifier.border(2.dp, DockInk.Snow, CircleShape).padding(4.dp) else Modifier)
                        .clip(CircleShape).background(color)
                        .drawBehind {
                            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent), Offset(size.width * 0.35f, size.height * 0.3f), size.width * 0.45f))
                            drawCircle(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f))))
                        },
                )
            }
            else -> {
                val shown = avatar.with(part, value)
                Box(
                    Modifier.fillMaxSize()
                        .background(if (on) Brush.verticalGradient(listOf(ChipOn, Color(0xFF26225A))) else Brush.verticalGradient(listOf(ChipFill, Color(0xFF191633))))
                        .border(if (on) 2.dp else 1.dp, if (on) DockInk.Mint else Color.White.copy(alpha = 0.07f), ChipShape),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        ChipPictures.ready // read here, so the chip draws again when its texture is made
                        when (val made = ChipPictures.of(shown, row.zoom, this)) {
                            is android.graphics.Bitmap -> drawIntoCanvas { it.nativeCanvas.drawBitmap(made, 0f, 0f, null) }
                            is android.graphics.Picture -> drawIntoCanvas { it.nativeCanvas.drawPicture(made) }
                        }
                    }
                }
                if (on) TickBadge(true, DockInk.Mint, Modifier.align(Alignment.TopEnd).padding(3.dp), size = 16.dp)
            }
        }
    }
}

private val ChipShape = RoundedCornerShape(16.dp)

/** The glow colour [spec]'s face shines in. */
private fun duoGlow(spec: AvatarSpec) = Color(AvatarColors.glow[spec[AvatarPart.EyeColor]])

/** A little Top in shell colour [c]: its rim lit, its glass dark, a face glowing on it when it's the one worn. */
private fun DrawScope.miniShell(c: Color, on: Boolean, glow: Color) {
    val w = size.width
    val h = size.height
    if (on) drawRoundRect(DockInk.Snow, Offset.Zero, size, CornerRadius(h * 0.4f), style = Stroke(2.dp.toPx()))
    val i = if (on) 4.dp.toPx() else 1.dp.toPx()
    drawRoundRect(Brush.verticalGradient(listOf(lerp(c, Color.White, 0.22f), c, lerp(c, Color(0xFF1A1035), 0.24f)), i, h - i), Offset(i, i), Size(w - i * 2, h - i * 2), CornerRadius(h * 0.32f))
    val g = i + 5.dp.toPx() * (h / 34.dp.toPx()).coerceIn(0.6f, 1.2f)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF1E1B36), Color(0xFF08070E)), g, h - g), Offset(g, g), Size(w - g * 2, h - g * 2), CornerRadius(h * 0.18f))
    if (on) {
        val cy = h / 2f - 1.dp.toPx()
        val r = h * 0.07f
        drawCircle(glow, r, Offset(w / 2f - w * 0.12f, cy))
        drawCircle(glow, r, Offset(w / 2f + w * 0.12f, cy))
        drawArc(glow, 20f, 140f, false, Offset(w / 2f - w * 0.07f, cy - h * 0.02f), Size(w * 0.14f, h * 0.16f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
    } else drawLine(Color.White, Offset(i + 4.dp.toPx(), i + 3.dp.toPx()), Offset(i + 2.5.dp.toPx(), i + 8.dp.toPx()), 1.5.dp.toPx(), StrokeCap.Round, alpha = 0.5f)
}

/** A dark glass with two eyes glowing in [c]. */
private fun DrawScope.miniGlow(c: Color, on: Boolean) {
    val w = size.width
    val h = size.height
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF1E1B36), Color(0xFF08070E))), Offset.Zero, size, CornerRadius(h * 0.38f))
    drawRoundRect(if (on) DockInk.Snow else Color.White.copy(alpha = 0.12f), Offset.Zero, size, CornerRadius(h * 0.38f), style = Stroke(if (on) 2.dp.toPx() else 1.dp.toPx()))
    for (sx in floatArrayOf(-1f, 1f)) {
        val p = Offset(w / 2f + sx * w * 0.17f, h * 0.48f)
        drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.55f), Color.Transparent), p, h * 0.32f), h * 0.32f, p)
        drawCircle(c, h * 0.13f, p)
    }
}

/** A choice's drawing: your Duo in [shown], zoomed on the part ([z]), in this scope. */
private fun DrawScope.chipDrawing(shown: AvatarSpec, z: Zoom) {
    val u = kotlin.math.min(size.width / 100f, size.height / 120f)
    val ox = (size.width - 100f * u) / 2f
    val oy = size.height - 120f * u
    val pivot = Offset(ox + z.x * u, oy + z.y * u)
    withTransform({
        translate(size.width / 2f - pivot.x, size.height / 2f - pivot.y)
        scale(z.scale, z.scale, pivot)
    }) { drawAvatar(shown, shadow = z == Zoom.Whole || z == Zoom.Steps) }
}

/**
 * The choices' drawings, made once each and kept while Me is open. A tab shows up to forty of them, each a whole
 * character of a few hundred shapes. Recorded, then turned into a picture on the GPU (a hardware bitmap), so a frame
 * draws forty textures: replaying the recordings cost the render thread 8 to 16 ms a frame while a tab slid in.
 */
private object ChipPictures {
    private data class Key(val spec: AvatarSpec, val z: Zoom, val w: Float, val h: Float, val density: Float, val dir: LayoutDirection)

    /** About 48 MB of them: every choice of every tab, with room to spare (a new look draws them again). */
    private val made = object : android.util.LruCache<Key, android.graphics.Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: Key, value: android.graphics.Bitmap) = value.allocationByteCount
    }
    private val scope = CanvasDrawScope()
    /** Recordings whose texture is being made, drawn as they are until it is. */
    private val pending = HashMap<Key, android.graphics.Picture>()
    private val maker = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    /** Bumped when a texture is ready, so the chips showing its recording draw it instead. */
    var ready by androidx.compose.runtime.mutableIntStateOf(0)
        private set

    /**
     * The texture, or the recording for now: making forty textures in the frame a tab first slides in held that frame
     * for over 100 ms, so they are made on another thread and the recording stands in until then.
     */
    fun of(shown: AvatarSpec, z: Zoom, on: DrawScope): Any {
        val key = Key(shown, z, on.size.width, on.size.height, on.density, on.layoutDirection)
        made.get(key)?.let { return it }
        pending[key]?.let { return it }
        val picture = android.graphics.Picture()
        val canvas = picture.beginRecording(kotlin.math.ceil(on.size.width).toInt().coerceAtLeast(1), kotlin.math.ceil(on.size.height).toInt().coerceAtLeast(1))
        scope.draw(on, on.layoutDirection, androidx.compose.ui.graphics.Canvas(canvas), on.size) { chipDrawing(shown, z) }
        picture.endRecording()
        pending[key] = picture
        maker.execute {
            val bitmap = runCatching { android.graphics.Bitmap.createBitmap(picture) }.getOrNull()
            main.post {
                if (pending.remove(key) != null && bitmap != null) { made.put(key, bitmap); ready++ }
            }
        }
        return picture
    }

    fun clear() { made.evictAll(); pending.clear() }
}

// --- The card tab ------------------------------------------------------------------------------------------------

@Composable
private fun MeCardTab(me: MeCard, change: (MeCard) -> Unit) {
    val keys = listOf("name", "greeting", "favorite", "recent")
    val target = rememberFocusTarget("$ROUTE:card", keys)
    var picking by remember { mutableStateOf<String?>(null) }
    val fav = me.favorite?.let { Libraries.byKey(it) }?.takeIf { !Privacy.isHidden(it) }
    Column(
        Modifier.fillMaxSize().padding(horizontal = FocusRoomSide, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MenuRow(
            Tx.s(R.string.plaza_card_name), displayName(me.name).takeIf { me.name.isNotBlank() } ?: Tx.s(R.string.plaza_card_name_empty),
            "name", "$ROUTE:card", target, Palette.Peach, Glyph.Text,
        ) {
            TextEntry.ask(Tx.s(R.string.plaza_card_name_ask), me.name) { typed -> change(me.copy(name = CardCodec.cleanName(typed))) }
        }
        MenuRow(Tx.s(R.string.plaza_card_greeting), Tx.s(greetingRes(me.greeting)), "greeting", "$ROUTE:card", target, Palette.Sky, Glyph.Bell) { picking = "greeting" }
        MenuRow(
            Tx.s(R.string.plaza_card_favorite), fav?.title ?: Tx.s(R.string.plaza_card_favorite_none),
            "favorite", "$ROUTE:card", target, Palette.Lavender, Glyph.Heart,
        ) { picking = "favorite" }
        MenuRow(
            Tx.s(R.string.plaza_card_recent), onOff(me.shareRecent), "recent", "$ROUTE:card", target, Palette.Mint, Glyph.Clock,
        ) { change(me.copy(shareRecent = !me.shareRecent)); Sounds.toggle(!me.shareRecent) }
        Text(Tx.s(R.string.plaza_card_note), style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 6.dp))
    }
    GreetingPicker(picking == "greeting", me.greeting, { picking = null }) { change(me.copy(greeting = it)) }
    FavoritePicker(picking == "favorite", me.favorite, { picking = null }) { change(me.copy(favorite = it)) }
}

@StringRes
fun greetingRes(id: Int): Int = GreetingStrings[Greetings.known(id) - 1]

private val GreetingStrings = listOf(
    R.string.plaza_greeting_1, R.string.plaza_greeting_2, R.string.plaza_greeting_3, R.string.plaza_greeting_4,
    R.string.plaza_greeting_5, R.string.plaza_greeting_6, R.string.plaza_greeting_7, R.string.plaza_greeting_8,
    R.string.plaza_greeting_9, R.string.plaza_greeting_10, R.string.plaza_greeting_11, R.string.plaza_greeting_12,
    R.string.plaza_greeting_13, R.string.plaza_greeting_14, R.string.plaza_greeting_15, R.string.plaza_greeting_16,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GreetingPicker(open: Boolean, current: Int, close: () -> Unit, pick: (Int) -> Unit) {
    val route = "$ROUTE:greetings"
    PanelGuard(open)
    OverlayPanel(open, onClose = close) {
        val keys = Greetings.ids.map { "g$it" }
        val target = rememberFocusTarget(route, keys) ?: "g$current"
        PanelSurface(Modifier.width(620.dp)) {
            Text(Tx.s(R.string.plaza_card_greeting_pick), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 6.dp, bottom = 6.dp))
            FlowRow(
                Modifier.fillMaxWidth().padding(FocusRoomSide / 2),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 4,
            ) {
                for (id in Greetings.ids) {
                    val on = id == current
                    FocusCard(
                        Modifier.weight(1f).height(56.dp).takesFocus(route, "g$id", "g$id" == target),
                        glow = Palette.Sky, shape = RoundedCornerShape(16.dp), lifts = false,
                        onClick = { pick(id); close() },
                    ) {
                        Box(
                            Modifier.fillMaxSize().background(if (on) Palette.Sky.copy(alpha = 0.3f) else Color.Transparent).padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) { ShrinkText(Tx.s(greetingRes(id)), MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }
                    }
                }
            }
        }
    }
}

/** Your favourites first, then what you play most and what you added lately: never a hidden game. */
private fun favoriteChoices(): List<Game> =
    (Collections.favorites() + Collections.mostPlayed().take(30) + Collections.recentlyAdded())
        .filter { !Privacy.isHidden(it) }.distinctBy { it.key }.take(80)

@Composable
private fun FavoritePicker(open: Boolean, current: String?, close: () -> Unit, pick: (String?) -> Unit) {
    val route = "$ROUTE:favorite"
    PanelGuard(open)
    OverlayPanel(open, onClose = close) {
        val games = remember(Libraries.all, io.github.zahakj.tandem.data.Store.meta) { favoriteChoices() }
        val keys = listOf("none") + games.map { it.key }
        val target = rememberFocusTarget(route, keys) ?: (current?.takeIf { c -> games.any { it.key == c } } ?: "none")
        PanelSurface(Modifier.width(520.dp).heightIn(max = 420.dp)) {
            Text(Tx.s(R.string.plaza_card_favorite_pick), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 6.dp, bottom = 4.dp))
            val state = rememberRouteListState(route)
            KeepInView(state, keys.indexOf(target))
            LazyColumn(
                Modifier.weight(1f, fill = false).fadingEdges(state), state = state,
                contentPadding = PaddingValues(horizontal = FocusRoomSide, vertical = FocusRoom), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(keys, key = { _, k -> k }) { i, k ->
                    val g = games.getOrNull(i - 1)
                    ToolRow(
                        g?.title ?: Tx.s(R.string.plaza_card_favorite_clear), g?.platform?.name, if (k == current || (g == null && current == null)) Palette.Accent else Palette.Lavender,
                        Modifier.takesFocus(route, k, k == target), tag = if (k == current || (g == null && current == null)) "✓" else null, height = 56.dp,
                        onClick = { pick(g?.key); close() },
                    ) { if (g != null) GameArt(g) else TandemIconTile(TIcon.Heart, Palette.Lavender) }
                }
            }
        }
    }
}

// --- Pip's three steps -------------------------------------------------------------------------------------------

@Composable
private fun PipGuide(modifier: Modifier) {
    val step = MeEditor.guide
    val lines = listOf(R.string.plaza_guide_1, R.string.plaza_guide_2, R.string.plaza_guide_3)
    AnimatedVisibility(step >= 0, modifier, enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut() + slideOutVertically { it / 3 }) {
        val s = step.coerceIn(0, 2)
        Column(
            Modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).background(DockInk.card).border(1.dp, DockInk.rim, RoundedCornerShape(22.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pip(40.dp, mood = 1)
                Spacer(Modifier.width(8.dp))
                Text(Tx.s(lines[s]), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = DockInk.Soft, maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Tx.s(R.string.plaza_guide_step, s + 1, 3), style = MaterialTheme.typography.labelMedium, color = DockInk.Faint, modifier = Modifier.weight(1f))
                PillButton(
                    Tx.s(if (s < 2) R.string.plaza_guide_next else R.string.plaza_guide_go), Palette.Accent,
                    Modifier.takesFocus("$ROUTE:guide", "next", true), filled = true,
                ) {
                    if (s < 2) MeEditor.guide = s + 1 else { MeEditor.guide = -1; Nav.focusTick++ }
                }
            }
        }
    }
}

/** The little "you" used where a face of the owner shows (Settings' preview, the Plaza's own spot). */
@Composable
fun MeFace(modifier: Modifier = Modifier, size: Dp = 48.dp) {
    Canvas(modifier.size(size)) { drawAvatar(PlazaStore.data.me.avatar, shadow = false) }
}
