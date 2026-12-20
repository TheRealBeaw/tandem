package io.github.zahakj.tandem.ui

import android.app.Activity
import android.app.ActivityOptions
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.SystemClock
import androidx.compose.animation.Crossfade
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.drawBehind
import io.github.zahakj.tandem.CompanionItem
import io.github.zahakj.tandem.CompanionNav
import io.github.zahakj.tandem.CompanionShelf
import io.github.zahakj.tandem.CompanionTool
import io.github.zahakj.tandem.Backdrop
import io.github.zahakj.tandem.CompanionActivity
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.CompanionInfo
import io.github.zahakj.tandem.DeckGames
import io.github.zahakj.tandem.GameClip
import io.github.zahakj.tandem.GameScreens
import io.github.zahakj.tandem.Performance
import io.github.zahakj.tandem.PerformancePlan
import io.github.zahakj.tandem.GameCompanion
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.ScreenOff
import io.github.zahakj.tandem.Shell
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Date
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The bottom screen while a game plays on the top one (GameCompanion.kt): the game's art, or Tandem's companion.
 *
 * It must cost next to nothing while the game runs. Nothing here uses an infinite transition: the entrance is one
 * short animation, and all the motion while bright (the art's slow pan and zoom, the logo's sway and shine, Pip's
 * groove and its notes) reads one [SteadyClock] in graphics-layer and draw lambdas (no recomposition), ticking at a
 * steady 30 fps. It is not the shared Ambient clock: that one calms down when nobody touches Tandem, and here the
 * player is busy with the game, so it froze and stuttered (docs/PERFORMANCE.md, "The in-game companion"). The timer
 * recomposes one Text once a second. After a minute without a touch the screen dims and the motion eases into its
 * rest pose over the fade, then stops: only the minute timer and a burn-in drift of a pixel or two every 40 seconds remain (well
 * under 1 fps). A touch wakes it all again (easing back in); while dimmed, the first touch only wakes.
 *
 * Dark (ScreenOff.kt: the Screen off mode, or the Off after timer running out) goes further: the faces fade out and
 * leave the composition, and what remains is one black box that never redraws. The panel is an OLED, so black pixels
 * are off pixels. A touch, or Home bringing the game back, lights it again; that first touch only wakes.
 */

/** How long the dim fades, and the motion eases to rest. */
private const val DIM_FADE_MS = 1_800

/** The longest the entrance waits for Tandem's bottom-screen window to go (it normally goes within a second). */
private const val COVERED_MAX_MS = 3_000L

@Composable
fun CompanionScreen(info: CompanionInfo, activity: CompanionActivity, held: Boolean = false) {
    // Arabic falls back to Android's own Arabic font, whose letters sit smaller than Nunito's at the same size: here,
    // where Latin game names stand beside Arabic words in every line, the Arabic is set a step larger so both read
    // at one size and weight.
    if (io.github.zahakj.tandem.Lang.locale.language == "ar") {
        val t = MaterialTheme.typography
        fun androidx.compose.ui.text.TextStyle.up() = copy(fontSize = fontSize * 1.08f)
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = t.copy(
                titleLarge = t.titleLarge.up(), titleMedium = t.titleMedium.up(), titleSmall = t.titleSmall.up(),
                labelLarge = t.labelLarge.up(), labelMedium = t.labelMedium.up(), labelSmall = t.labelSmall.up(),
                bodyLarge = t.bodyLarge.up(), bodyMedium = t.bodyMedium.up(),
            ),
        ) { CompanionScreenBody(info, activity, held) }
    } else CompanionScreenBody(info, activity, held)
}

@Composable
private fun CompanionScreenBody(info: CompanionInfo, activity: CompanionActivity, held: Boolean) {
    val resumed = rememberResumed()
    val motion = !Themes.still && !Store.settings.reduceMotion
    // Notes (CompanionNotes.kt) never dim: reading one, or typing on the keyboard, isn't a touch here. Another game
    // starts on its own face, not on the last game's notes.
    LaunchedEffect(info.key) { CompanionNotes.follow(info.key); CompanionManual.follow(info.key); CompanionAchievements.follow(info.key) }
    // A manual being read (ManualReader.kt) doesn't dim either: a page is read for minutes without a touch.
    val notes = CompanionNotes.open
    // Bright, dimmed or dark (ScreenOff.kt), from the mode, the Off after setting and when the panel was last touched
    // (the activity keeps that, since Home bringing the game back counts too). The next change is one delay away; a
    // dark panel has none coming, so nothing runs until it is touched. Starts in the right state: a Screen off panel
    // is black from its first frame, never the art fading out.
    val manual = CompanionManual.open
    // Nor does the Deck (DeckPanel.kt): a dimmed keyboard would swallow its first key to wake up.
    val deck = activity.face.value == GameCompanion.DECK
    // Nor the achievements page (RaCompanion.kt): a hint is read, not touched.
    val achievements = CompanionAchievements.open
    // Nor the monitor (SystemMonitor.kt): it is read, not touched.
    val monitor = activity.face.value == GameCompanion.MONITOR
    // Nor the app picker (CompanionAppPicker.kt), nor while it is held up with the controller (CompanionPanel): the
    // player is in it.
    val picker = activity.picker.mode != null
    val busy = notes || manual || deck || achievements || monitor || picker
    val reading = busy || held
    val darkMode = info.mode == GameCompanion.DARK
    val offAfterMs = HomeStore.settings.companionOffAfter * 60_000L
    val touched = activity.touchedAt.value
    var show by remember(info.key) { mutableStateOf(ScreenOff.show(darkMode, offAfterMs, null, 0L, reading)) }
    LaunchedEffect(info.key, touched, resumed, reading, darkMode, offAfterMs) {
        while (true) {
            val now = SystemClock.uptimeMillis()
            val sinceTouch = touched?.let { now - it }
            val sinceShown = now - activity.shownAt
            show = ScreenOff.show(darkMode, offAfterMs, sinceTouch, sinceShown, reading)
            // Stopped (the handheld asleep, an app over it): no timer; coming back counts as a touch (onStart).
            if (!resumed) return@LaunchedEffect
            delay(ScreenOff.nextChangeMs(darkMode, offAfterMs, sinceTouch, sinceShown, reading) ?: return@LaunchedEffect)
        }
    }
    val dim = show == ScreenOff.Show.Dim
    val dark = show == ScreenOff.Show.Dark
    val wake = { activity.wake() }
    // The companion opens underneath Tandem's own bottom-screen window (GameCompanion.tandemBelow): its entrance
    // waits until that window goes, so it plays where it can be seen instead of finishing unseen and popping in.
    var uncovered by remember(info.key) { mutableStateOf(!GameCompanion.tandemBelow) }
    LaunchedEffect(info.key) {
        withTimeoutOrNull(COVERED_MAX_MS) { snapshotFlow { GameCompanion.tandemBelow }.first { !it } }
        uncovered = true
    }
    // A soft fade in for Tandem's companion, again for each new game; the art has its own, staged entrance.
    val enter = remember(info.key) { Animatable(if (motion && !held) 0f else 1f) }
    LaunchedEffect(info.key, uncovered) { if (uncovered) enter.animateTo(1f, tween(1100)) }
    val dimLevel = animateFloatAsState(
        when (show) { ScreenOff.Show.Bright -> 1f; ScreenOff.Show.Dim -> 0.3f; ScreenOff.Show.Dark -> 0f },
        tween(if (show == ScreenOff.Show.Bright) 300 else DIM_FADE_MS), label = "companion-dim",
    )
    // Once the fade to black is over, the faces leave the composition: no clocks, no pictures, nothing drawn.
    // Tandem Monitor's own window covers the whole panel (monitor/MonitorService.kt): nothing is drawn under it either.
    val black = (dark && dimLevel.value <= 0.002f) || (!held && io.github.zahakj.tandem.monitor.MonitorLink.shown)
    val face = activity.face.value
    // The frame rate, when the player turned it on: a tag in this screen's own chrome (FpsTag), sampled only while it
    // shows; and Pip's mood on the companion (the Monitor's held face) while Pip is bright there.
    val pipShows = face == GameCompanion.TANDEM && !busy && resumed && !black && show == ScreenOff.Show.Bright
    val readings = rememberCompanionReadings(
        info.pkg, fps = io.github.zahakj.tandem.monitor.MonitorLink.settings.fpsPill && resumed && !black && !busy, mood = pipShows,
    )
    val fps = readings.readout
    val openMonitor = { activity.setMode(GameCompanion.MONITOR) }
    // The motion clock: steady while bright, whatever the input (held up with the controller too: Pip lives there); it
    // eases to rest with the dim and stops at once in the background, under a page being read, or when motion is off
    // (reduce motion, animations Off, battery saver).
    val steady = rememberSteadyClock(on = resumed && show == ScreenOff.Show.Bright && motion && !busy, ease = resumed && motion, easeOutMs = DIM_FADE_MS)
    val shift = rememberBurnInShift(dim && resumed)
    val tint = Palette.forName(info.systemId)
    Box(
        Modifier.fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val onlyWakes = ScreenOff.touchOnlyWakes(show)
                    wake()
                    if (onlyWakes) {
                        // Dimmed or dark: this touch only wakes the screen; it never presses a button by accident.
                        down.consume()
                        do {
                            val e = awaitPointerEvent(PointerEventPass.Initial)
                            e.changes.forEach { it.consume() }
                        } while (e.changes.any { it.pressed })
                    }
                }
            },
    ) {
        if (!black) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    alpha = (if (face != GameCompanion.ART) enter.value else 1f) * dimLevel.value
                    translationX = shift.value.x
                    translationY = shift.value.y
                }
                    .background(Palette.Night)
                    .background(Brush.radialGradient(listOf(tint.copy(alpha = 0.22f), Color.Transparent), radius = 900f)),
            ) {
                val which = when {
                    picker -> 7
                    monitor -> 6
                    achievements -> 5
                    notes -> 2
                    manual -> 3
                    deck -> 4
                    face == GameCompanion.TANDEM -> 1
                    else -> 0
                }
                Box(Modifier.fillMaxSize().clipToBounds()) {
                    Box(Modifier.fillMaxSize()) {
                // A view changing (the companion ⇄ the Monitor, a page): a short fade with a slight settle.
                androidx.compose.animation.AnimatedContent(
                    which, label = "companion-mode",
                    transitionSpec = {
                        if (motion) (androidx.compose.animation.fadeIn(tween(200, delayMillis = 60)) + androidx.compose.animation.scaleIn(tween(240), initialScale = 0.985f)) togetherWith
                            androidx.compose.animation.fadeOut(tween(140))
                        else androidx.compose.animation.fadeIn(tween(120)) togetherWith androidx.compose.animation.fadeOut(tween(120))
                    },
                ) { w ->
                    when (w) {
                        7 -> CompanionAppPicker(activity)
                        6 -> CompanionMonitorFace(info, activity, resumed)
                        5 -> CompanionAchievementsPanel(info)
                        4 -> DeckPanel(info, activity)
                        3 -> CompanionManualPanel(info)
                        2 -> CompanionNotesPanel(info, activity)
                        1 -> CompanionFace(info, activity, dim, resumed, motion, steady, wake, readings.tile ?: fps, openMonitor, readings.face ?: readings.held ?: restingFace(info))
                        else -> ArtFace(info, activity, dim, resumed, motion, uncovered, steady, fps, openMonitor)
                    }
                }
                    }
                    // Game ⇄ Companion, on both of their faces (never over the Monitor, notes, the manual or the Deck: they have
                    // their own way back). Hidden while dimmed, like every button on the art.
                    if ((which <= 1 || which == 6) && !dim) PlayTabs(activity, companion = which != 0, Modifier.align(Alignment.TopStart), monitor = which == 6)
                }
            }
        }
        // A controller offering itself, or a note about the one in use (PadLink.kt); above the dim, so it is seen.
        PadLinkCard(Modifier.align(Alignment.BottomCenter))
    }
}

/** How often the dimmed picture drifts to its next spot, and how long one drift takes. */
private const val BURN_IN_EVERY_MS = 40_000L
private const val BURN_IN_DRIFT_MS = 6_000f

/** The dimmed picture's spots, in pixels: a slow loop around where it belongs, never more than 2 px away. */
private val BurnInPath = listOf(
    Offset(0f, 0f), Offset(1f, 0f), Offset(2f, 1f), Offset(1f, 2f), Offset(0f, 1f),
    Offset(-1f, 0f), Offset(-2f, -1f), Offset(-1f, -2f), Offset(0f, -1f),
)

/**
 * Burn-in care for a dimmed screen ([on]): the whole picture drifts by a pixel or two every [BURN_IN_EVERY_MS], too
 * little and too slowly to notice. Off, it sits still where it belongs. Read it in a graphics layer, in pixels.
 */
@Composable
fun rememberBurnInShift(on: Boolean): State<Offset> {
    val shift = remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(on) {
        if (!on) {
            shift.value = Offset.Zero
            return@LaunchedEffect
        }
        var step = 0
        while (true) {
            delay(BURN_IN_EVERY_MS)
            step = (step + 1) % BurnInPath.size
            driftTo(shift, BurnInPath[step])
        }
    }
    return shift
}

/** Eases [shift] to [to] over [BURN_IN_DRIFT_MS] at about 10 fps (the main thread sleeps in between). */
private suspend fun driftTo(shift: androidx.compose.runtime.MutableState<Offset>, to: Offset) {
    val from = shift.value
    val start = SystemClock.uptimeMillis()
    while (true) {
        delay(100)
        val p = ((SystemClock.uptimeMillis() - start) / BURN_IN_DRIFT_MS).coerceAtMost(1f)
        val e = FastOutSlowInEasing.transform(p)
        shift.value = Offset(from.x + (to.x - from.x) * e, from.y + (to.y - from.y) * e)
        if (p >= 1f) return
    }
}

/** Now, ticking once a second while bright and every 30 seconds while dimmed; still while the screen is off. */
@Composable
private fun rememberTick(dim: Boolean, resumed: Boolean): State<Long> =
    produceState(System.currentTimeMillis(), dim, resumed) {
        value = System.currentTimeMillis()
        if (!resumed) return@produceState
        while (true) {
            val now = System.currentTimeMillis()
            delay(if (dim) 30_000L else 1_000L - now % 1_000L)
            value = System.currentTimeMillis()
        }
    }

/** "0:12:34" while bright; "12 min" while dimmed, when it only changes once a minute. */
private fun sessionText(ms: Long, seconds: Boolean): String {
    val s = (ms / 1000).coerceAtLeast(0)
    if (!seconds) return formatPlayLong(s).let { if (s < 60) Tx.s(R.string.screens_comp_just_started) else it }
    // Latin figures, kept left to right, as every other figure on the companion (an Arabic line would turn them round).
    return ltr("%d:%02d:%02d".format(java.util.Locale.ROOT, s / 3600, (s / 60) % 60, s % 60))
}

private fun totalSeconds(info: CompanionInfo, now: Long): Long =
    (Store.meta[info.key]?.playSeconds ?: 0L) + ((now - info.start) / 1000).coerceAtLeast(0)

// ---- Game art ----

/*
 * The same title card as Spotlight's (Spotlight.kt), for every game whatever art it has: the best picture for this
 * screen ([ArtPick]: key art, else a title screen or gameplay shot, else the box) covering the whole screen, cropped
 * on its busy part and fading into the system's deepened colour towards the lower left; there the animated logo (or
 * the title) and the pills and play time, always the same lines.
 *
 * The entrance, once the screen is uncovered and the picture is in: the art fades up while it settles from a slight
 * zoom, the logo pops in with its shine, then the pills follow. After that, on the [SteadyClock], the art keeps panning
 * and zooming slowly, the logo sways and bobs gently and its shine passes now and then. The pan and the zoom are waves
 * of different lengths, so they never all turn at once and the picture never seems to stop; while dimmed the clock
 * stands still, so a dimmed screen costs nothing.
 */

@Composable
private fun ArtFace(
    info: CompanionInfo, activity: CompanionActivity, dim: Boolean, resumed: Boolean, motion: Boolean, uncovered: Boolean,
    steady: SteadyClock, fps: io.github.zahakj.tandem.monitor.Readout? = null, openMonitor: () -> Unit = {},
) {
    val seed = info.key.hashCode() and 0x7fffffff
    val turn = (seed % 1000) / 1000f
    val dirX = if (seed % 2 == 0) 1f else -1f
    val dirY = if ((seed / 2) % 2 == 0) 1f else -1f
    val game = remember(info.key) { Libraries.byKey(info.key) }
    // The game's pictures from the library; the ones in the intent if the library isn't loaded in this process yet.
    val cands = remember(info.key) {
        game?.let { g -> Libraries.of(g)?.screenBackdrops(g, bottom = true) }?.takeIf { it.isNotEmpty() }
            ?: listOfNotNull(info.hero?.let { Backdrop(File(it), Backdrop.Kind.Key) }, info.box?.let { Backdrop(File(it), Backdrop.Kind.Box) })
    }
    val tint = Palette.forName(info.systemId)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth
        val hPx = constraints.maxHeight
        val wide = maxWidth > maxHeight * 1.3f
        val logoW = minOf(maxWidth * 0.7f, 380.dp)
        // Strict: the sharpest fit for this screen, and a picture too small to cover it shown whole (ContainedArt).
        val choice = rememberArtChoice(cands, wPx, hPx, strict = true)
        var artReady by remember(info.key) { mutableStateOf(cands.isEmpty()) }
        var logoIn by remember(info.key) { mutableStateOf(!motion) }
        val intro = remember(info.key) { Animatable(if (motion) 0f else 1f) }
        LaunchedEffect(info.key, uncovered) {
            if (!uncovered) return@LaunchedEffect
            // The pictures are local files and load at once; a slow one doesn't hold the entrance for long.
            withTimeoutOrNull(700) { snapshotFlow { artReady }.first { it } }
            launch { delay(380); logoIn = true }
            intro.animateTo(1f, tween(1700, easing = LinearEasing))
        }
        // What the art fades into: the system's colour, deepened.
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.lerp(tint, Palette.Night, 0.84f)))
        if (choice != null && choice.soft(wPx, hPx)) {
            // Whole and still (the pan and zoom would blow it up again), fading in like any other.
            Box(Modifier.fillMaxSize().companionFade(wide).graphicsLayer { alpha = stage(intro.value, 0f, 0.45f) }) {
                ContainedArt(choice, wPx, hPx, tint, moving = false, place = Alignment.TopCenter, onShown = { artReady = true })
            }
        } else if (choice != null) {
            AsyncImage(
                rememberSizedRequest(choice.file, maxOf(wPx, hPx)), null,
                Modifier.fillMaxSize().companionFade(wide).graphicsLayer {
                    alpha = stage(intro.value, 0f, 0.45f)
                    // Settles from a slight zoom as it fades in, then the slow pan and zoom. The pan never goes further
                    // than the zoom leaves room for, so no edge ever shows.
                    val s = (1.08f + 0.04f * steady.wave(61_000, turn)) * (1f + 0.06f * (1f - stage(intro.value, 0f, 0.75f)))
                    scaleX = s; scaleY = s
                    val room = (s - 1f) / 2f * 0.8f
                    translationX = room * size.width * steady.wave(50_000, turn + 0.3f) * dirX
                    translationY = room * size.height * steady.wave(37_000, turn + 0.6f) * dirY * 0.5f
                },
                alignment = choice.align, contentScale = ContentScale.Crop,
                onSuccess = { artReady = true }, onError = { artReady = true },
            )
        } else if (cands.isNotEmpty()) {
            LaunchedEffect(Unit) { delay(500); artReady = true }
        }
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.heightIn(min = 60.dp), contentAlignment = Alignment.BottomStart) {
                if (logoIn && game != null) {
                    AnimatedLogo(game, maxWidth = logoW, maxHeight = 110.dp, entranceDelayMs = 0, steady = steady)
                } else if (logoIn) {
                    Text(
                        info.title, style = MaterialTheme.typography.displaySmall.onArt(), color = Color.White,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.logoLife(info.key, 0, steady = steady),
                    )
                }
            }
            Column(
                Modifier.padding(top = 6.dp).graphicsLayer {
                    val s = stage(intro.value, 0.5f, 1f)
                    alpha = s
                    translationY = (1f - s) * 10f * density
                },
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val now by rememberTick(dim, resumed)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (info.system.isNotEmpty()) Pill(info.system, androidx.compose.ui.graphics.lerp(tint, Color.White, 0.35f), Modifier.darkChip())
                    Pill(Tx.s(R.string.screens_comp_playing, sessionText(now - info.start + info.earlier, seconds = !dim)), Palette.Mint, Modifier.darkChip())
                    fps?.let { FpsTag(it, Modifier.darkChip(), onTap = openMonitor) }
                }
                // Always a line here, so every game's screen has the same shape.
                val total = totalSeconds(info, now)
                Text(
                    if (total >= 60) Tx.s(R.string.screens_comp_in_total, formatPlayLong(total)) else Tx.s(R.string.screens_comp_first_time),
                    style = MaterialTheme.typography.labelLarge.onArt(), color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                // The AYN modes this game plays with (Performance.kt), when a profile set any.
                PerformancePlan.label(Performance.active)?.let {
                    Text(it, style = MaterialTheme.typography.labelLarge.onArt(), color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** The Deck (DeckPanel.kt), for PC games and streams: a keyboard and trackpad for the game. */
@Composable
private fun DeckChip(info: CompanionInfo, activity: CompanionActivity) {
    if (!DeckGames.suits(info.systemId, info.pkg)) return
    SmallChip(Tx.s(R.string.controls_deck), Palette.Sky) { activity.setMode(GameCompanion.DECK) }
}

/** The art fading into the deepened colour behind it towards the lower left (wide screens) or the bottom. */
private fun Modifier.companionFade(wide: Boolean): Modifier =
    graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val brush = if (wide) {
            Brush.radialGradient(
                0f to Color.Black.copy(alpha = 0.3f), 0.45f to Color.Black.copy(alpha = 0.55f), 0.8f to Color.Black.copy(alpha = 0.92f), 1f to Color.Black,
                center = Offset(0f, size.height), radius = maxOf(size.width * 0.82f, size.height * 1.2f),
            )
        } else {
            Brush.verticalGradient(0f to Color.Black, 0.4f to Color.Black, 0.78f to Color.Black.copy(alpha = 0.5f), 1f to Color.Black.copy(alpha = 0.32f))
        }
        drawRect(brush, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
    }

/** [t]'s progress through the part of the entrance from [from] to [to], eased. */
private fun stage(t: Float, from: Float, to: Float): Float = FastOutSlowInEasing.transform(((t - from) / (to - from)).coerceIn(0f, 1f))

@Composable
private fun SmallChip(text: String, color: Color, onTap: () -> Unit) {
    Box(Modifier.darkChip().clickable(onClick = onTap).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
    }
}

/** Records a clip of the game; while one records, it counts down and a tap stops it. */
@Composable
private fun GameScreenChip(activity: CompanionActivity, modifier: Modifier = Modifier) {
    // The game's own second screen (GameScreens.kt): offered while it is ready and not already up.
    if (!GameScreens.available || GameScreens.shown) return
    Box(modifier) { SmallChip(Tx.s(R.string.screens_comp_game_screen), Palette.Mint) { GameScreens.show(activity) } }
}

/** The game's manual (Manuals.kt), read here on the bottom screen; offered only when the game has one. */
@Composable
private fun ManualChip(info: CompanionInfo, modifier: Modifier = Modifier) {
    val has = remember(info.key, info.manual) { info.manual != null || io.github.zahakj.tandem.Manuals.forKey(info.key) != null }
    if (!has) return
    Box(modifier) { SmallChip(Tx.s(R.string.screens_comp_manual), Palette.Butter) { CompanionManual.show(info.key) } }
}

@Composable
private fun ClipChip(activity: CompanionActivity) {
    val ends = GameClip.endsAt
    val left by produceState(0L, ends) {
        while (ends != 0L) {
            value = ((ends - android.os.SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0)
            delay(250)
        }
        value = 0
    }
    if (ends == 0L) SmallChip(Tx.s(R.string.screens_comp_clip), Palette.Peach) { activity.clip() }
    else SmallChip(Tx.s(R.string.screens_comp_stop_clip, left.toInt()), Palette.Peach) { activity.clip() }
}

// ---- Tandem companion ----

/** Session milestones Pip cheers for, in minutes, with what it says. */
private fun milestoneLine(minutes: Long): String? = when {
    minutes >= 240 -> (minutes / 60).toInt().let { Tx.p(R.plurals.screens_comp_legendary, it) }
    minutes >= 120 -> (minutes / 60).toInt().let { Tx.p(R.plurals.screens_comp_stretch, it) }
    minutes >= 60 -> Tx.s(R.string.screens_comp_hour)
    minutes >= 30 -> Tx.s(R.string.screens_comp_half_hour)
    else -> null
}

private fun milestoneOf(minutes: Long): Int = when {
    minutes >= 60 -> (minutes / 60).toInt() + 1
    minutes >= 30 -> 1
    else -> 0
}

/** Room the play tabs (PlayTabs) take at the top of the faces they float over. */
private val TabsRoom = 56.dp

/*
 * The companion's grid: one column count ([CompanionNav.TOOLS_PER_ROW]) for the tools and the app row, every tile the
 * same width (the row's width shared out), the same height and the same insides, so both rows line up edge to edge
 * under the header. Spacing from LAYOUTS.md's steps: 10 between tiles and inside them, 14 between blocks and at the
 * screen's edges.
 */
private val TileH = 82.dp
/** The foot's height: the quick buttons, or a capture's notice in their place. */
private val SlotH = 56.dp
private val TileGap = 10.dp
private val Edge = 14.dp

/** The companion's highlight (with the controller): a soft fill and a thin ring in the accent, as the Monitor's. */
internal fun Modifier.companionLit(on: Boolean, shape: androidx.compose.ui.graphics.Shape): Modifier =
    if (on) border(2.5.dp, Palette.Accent, shape).background(Palette.Text.copy(alpha = 0.10f), shape) else this

/**
 * Tandem's companion: the game's own header (Pip playing along, its name, how long, and Close game), the Monitor one
 * press away, the tools for the game (captures, notes, the manual and achievements, the Deck, the game's own screen),
 * the app row (the few apps the player chose, CompanionShelf.kt, then All apps; they open here, on the bottom screen),
 * and brightness, volume and Wi-Fi at the foot. With the controller (held up by the middle button) a highlight moves
 * over it all (CompanionNav.kt): A presses, Y is the highlighted thing's options (Close game on the header, Choose apps
 * on the app row).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun CompanionFace(
    info: CompanionInfo, activity: CompanionActivity, dim: Boolean, resumed: Boolean, motion: Boolean, steady: SteadyClock,
    wake: () -> Unit, fps: io.github.zahakj.tandem.monitor.Readout? = null, openMonitor: () -> Unit = {},
    mood: io.github.zahakj.tandem.monitor.PipFace? = null,
) {
    val now by rememberTick(dim, resumed)
    val minutes = (now - info.start + info.earlier) / 60_000
    // Pip lives on the steady clock (a bob, a breath, a blink now and then) and cheers (with a hop and sparkles) at
    // each milestone, waking the screen for it.
    val cheer = remember { Animatable(0f) }
    val milestone = milestoneOf(minutes)
    val firstMilestone = remember(info.key) { milestone }
    LaunchedEffect(milestone) {
        if (milestone == firstMilestone || milestone == 0) return@LaunchedEffect
        wake()
        if (!motion) return@LaunchedEffect
        cheer.snapTo(0f); cheer.animateTo(1f, tween(2600, easing = LinearEasing)); cheer.snapTo(0f)
    }
    val scope = rememberCoroutineScope()
    val nav = activity.nav
    val keys = activity.panel.keys
    // The app row as last read (kept by the activity), so coming back from a picker the rows never flicker without it
    // and the highlight stays on its app.
    val shelf by produceState(activity.shelf, HomeStore.settings.companionApps) {
        value = withContext(Dispatchers.IO) { runCatching { CompanionShelf.apps(activity) }.getOrDefault(emptyList()) }.also { activity.shelf = it }
    }
    val apps = shelf.orEmpty()
    val manual = remember(info.key, info.manual) { info.manual != null || io.github.zahakj.tandem.Manuals.forKey(info.key) != null }
    val achievements = remember(info.key, io.github.zahakj.tandem.RetroAchievements.enabled) { CompanionAchievements.offered(info) }
    val shellReady by produceState(activity.closeable, info.pkg) { value = info.pkg != null && withContext(Dispatchers.IO) { RunningGames.canClose() }.also { activity.closeable = it } }
    val canClose = shellReady || (activity.closeDemo && info.pkg != null)
    // No game: the Monitor alone in the first row (nothing to capture or take notes for).
    val tools = if (info.noGame) emptyList() else buildList {
        add(CompanionTool.Screenshot); add(CompanionTool.Clip); add(CompanionTool.Notes)
        if (manual) add(CompanionTool.Manual)
        if (achievements) add(CompanionTool.Achievements)
        if (DeckGames.suits(info.systemId, info.pkg)) add(CompanionTool.Deck)
        if (GameScreens.available && !GameScreens.shown) add(CompanionTool.GameScreen)
    }
    val levels = activity.levels
    LaunchedEffect(Unit) { levels.read(activity) }
    val rows = CompanionNav.rows(canClose, tools, apps)
    // Only once the app row is known: rows without it would move the highlight off an app.
    androidx.compose.runtime.SideEffect { if (shelf != null) nav.show(rows) }
    // What A (or a tap) does on each item; Y on the header and the app row.
    fun press(i: CompanionItem) {
        activity.panel.touched()
        when (i) {
            CompanionItem.CloseGame -> {
                val pkg = info.pkg ?: return
                if (!activity.closeAsk.press(pkg)) { Sounds.move(); return }
                scope.launch {
                    withContext(Dispatchers.IO) { RunningGames.close(activity, pkg) }
                    GameCompanion.backToTandem(activity)
                }
            }
            CompanionItem.Monitor -> openMonitor()
            is CompanionItem.Tool -> when (i.tool) {
                CompanionTool.Screenshot -> activity.screenshot()
                CompanionTool.Clip -> activity.clip()
                CompanionTool.Notes -> CompanionNotes.show(info.key)
                CompanionTool.Manual -> CompanionManual.show(info.key)
                CompanionTool.Achievements -> CompanionAchievements.show(info.key)
                CompanionTool.Deck -> activity.setMode(GameCompanion.DECK)
                CompanionTool.GameScreen -> GameScreens.show(activity)
            }
            is CompanionItem.App -> activity.openOnBottom(i.pkg)
            CompanionItem.AllApps -> activity.picker.open(CompanionPicker.Mode.Open)
            CompanionItem.EditApps -> activity.picker.open(CompanionPicker.Mode.Edit)
            // Brightness and volume, both screens' and with sliders: the Monitor's Controls, one step in.
            is CompanionItem.Level -> activity.showControls(volume = i.what == 1)
            CompanionItem.Wifi -> scope.launch { levels.toggleWifi(activity) }
        }
    }
    // The controller's A and Y (CompanionActivity.panelKey), with this composition's rows and state.
    androidx.compose.runtime.SideEffect {
        activity.companionPress = { i, y ->
            when {
                !y -> press(i)
                i == CompanionItem.CloseGame && canClose -> press(CompanionItem.CloseGame)
                i.onAppRow -> { Sounds.select(); activity.picker.open(CompanionPicker.Mode.Edit) }
            }
        }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { activity.companionPress = null } }
    fun lit(i: CompanionItem) = keys && nav.at() == i
    fun tap(i: CompanionItem) { nav.put(i); press(i) }
    val onHeader = keys && nav.spot.row == 0
    val onApps = keys && nav.at()?.onAppRow == true
    val notice = activity.notice.value
    Column(Modifier.fillMaxSize().padding(start = Edge, end = Edge, top = TabsRoom, bottom = Edge)) {
        // The game's own header, one line of things: Pip, its name and time, and Close game at the end.
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            PipCompanion(60.dp, steady, cheer = { cheer.value }, face = mood)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(info.title, style = MaterialTheme.typography.titleLarge.forNames(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                val total = totalSeconds(info, now).takeIf { it >= 60 }?.let { Tx.s(R.string.screens_comp_in_total, formatPlayLong(it)) }
                val milestone = milestoneLine(minutes)
                if (info.noGame) Text(Tx.s(R.string.screens_comp_no_game), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                else Text(
                    listOfNotNull(info.system.takeIf { it.isNotEmpty() }, Tx.s(R.string.screens_comp_playing, sessionText(now - info.start + info.earlier, seconds = !dim)), milestone ?: total).joinParts(),
                    style = MaterialTheme.typography.labelLarge, color = if (milestone != null) Palette.Butter else Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (canClose) {
                Spacer(Modifier.width(12.dp))
                CompanionCloseHint(armed = activity.closeAsk.armed == info.pkg, lit = lit(CompanionItem.CloseGame), yHint = onHeader) { tap(CompanionItem.CloseGame) }
            }
        }
        Spacer(Modifier.height(12.dp))
        // This game: the Monitor first, then the tools; every row filled edge to edge with equal tiles.
        SectionLabel(if (info.noGame) Tx.s(R.string.screens_panel_monitor) else Tx.s(R.string.screens_comp_tools))
        for (line in CompanionNav.toolLines(tools)) {
            GridRow(line.map { item ->
                val cell: @Composable (Modifier) -> Unit = { m ->
                    if (item == CompanionItem.Monitor) MonitorTile(fps, lit(item), m) { tap(item) }
                    else {
                        val t = (item as CompanionItem.Tool).tool
                        val (label, color, glyph) = toolLook(t, activity.clipStarting.value)
                        Tile(label, color, glyph, lit = lit(item), saved = activity.flash.value?.takeIf { it.first == t } != null, modifier = m) { tap(item) }
                    }
                }
                cell
            })
            Spacer(Modifier.height(TileGap))
        }
        Spacer(Modifier.height(2.dp))
        // The app row: the few apps chosen, All apps, and Choose (Y on the row does the same).
        SectionLabel(Tx.s(R.string.screens_comp_apps), hint = if (onApps) Tx.s(R.string.screens_comp_choose_apps) else null)
        GridRow(
            apps.map { pkg ->
                val item = CompanionItem.App(pkg)
                val cell: @Composable (Modifier) -> Unit = { m ->
                    val label by produceState(activity.labels[pkg] ?: "", pkg) {
                        value = withContext(Dispatchers.IO) { RunningGames.appLabel(activity, pkg) }.also { activity.labels[pkg] = it }
                    }
                    Tile(label, Palette.Text, app = pkg, lit = lit(item), modifier = m) { tap(item) }
                }
                cell
            } + listOf<@Composable (Modifier) -> Unit>(
                { m -> Tile(Tx.s(R.string.home_dock_all_apps), Palette.Sky, Glyph.Grid, lit = lit(CompanionItem.AllApps), modifier = m) { tap(CompanionItem.AllApps) } },
                { m -> Tile(Tx.s(R.string.screens_comp_choose), Palette.Muted, Glyph.Pencil, lit = lit(CompanionItem.EditApps), quiet = true, modifier = m) { tap(CompanionItem.EditApps) } },
            ),
        )
        Spacer(Modifier.weight(1f))
        // The foot: the quick buttons, or for a moment a capture's notice in their place (it never covers anything).
        Box(Modifier.fillMaxWidth().height(SlotH)) {
            androidx.compose.animation.AnimatedContent(
                notice, label = "companion-notice",
                transitionSpec = {
                    if (motion) (androidx.compose.animation.fadeIn(tween(220)) + androidx.compose.animation.slideInVertically(tween(260)) { it / 2 }) togetherWith
                        (androidx.compose.animation.fadeOut(tween(160)) + androidx.compose.animation.slideOutVertically(tween(200)) { -it / 3 })
                    else androidx.compose.animation.fadeIn(tween(150)) togetherWith androidx.compose.animation.fadeOut(tween(150))
                },
            ) { n ->
                if (n != null) io.github.zahakj.tandem.NoticeCard(n, Modifier.fillMaxSize())
                else QuickStrip(levels, ::lit, ::tap)
            }
        }
    }
}

/** A block's quiet name over it, with what Y does there while the highlight is in it. */
@Composable
private fun SectionLabel(text: String, hint: String? = null) {
    Row(Modifier.fillMaxWidth().height(20.dp).padding(start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, modifier = Modifier.weight(1f))
        hint?.let { ButtonHint("Y", it, Palette.Muted, tappable = false) }
    }
    Spacer(Modifier.height(6.dp))
}

/** [cells] on one line of the companion's grid: equal tiles filling the line edge to edge, never a hole. */
@Composable
private fun GridRow(cells: List<@Composable (Modifier) -> Unit>) {
    Row(Modifier.fillMaxWidth().height(TileH), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
        for (cell in cells) cell(Modifier.weight(1f).fillMaxHeight())
    }
}

/**
 * Pip's face before any reading: with no game nothing is timed, so it rests (sleepy, as the first reading would say)
 * from the first frame instead of starting happy and nodding off a moment later; with a game, happy until read.
 */
internal fun restingFace(info: CompanionInfo): io.github.zahakj.tandem.monitor.PipFace? =
    if (info.noGame) io.github.zahakj.tandem.monitor.PipFace.Sleepy else null

/** The Monitor as the first of this game's tiles: its chart, its name, and the frame rate on it when it is timed. */
@Composable
private fun MonitorTile(fps: io.github.zahakj.tandem.monitor.Readout?, lit: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val target = fps?.let { r -> if (r.stale) Palette.Muted else if (r.target?.let { r.fps >= it * 0.95f } != false) Palette.Mint else Palette.Peach } ?: Palette.Sky
    // The figure eases in and its colour and digits fade from one reading to the next: no pop when the first reading
    // lands, none at each change (FigureText).
    val color by androidx.compose.animation.animateColorAsState(target, tween(300), label = "monitor-tile-colour")
    // The last figure, kept while the pill fades out.
    val last = remember { IntArray(1) }
    fps?.let { last[0] = it.fps.roundToInt() }
    Box(modifier) {
        Tile(Tx.s(R.string.screens_panel_monitor), Palette.Sky, Glyph.Chart, lit = lit, modifier = Modifier.fillMaxSize(), onTap = onTap)
        androidx.compose.animation.AnimatedVisibility(
            fps != null, Modifier.align(Alignment.TopEnd),
            enter = androidx.compose.animation.fadeIn(tween(250)), exit = androidx.compose.animation.fadeOut(tween(200)),
        ) {
            Box(Modifier.padding(8.dp).clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.16f)).padding(horizontal = 7.dp, vertical = 1.dp)) {
                FigureText(last[0], color)
            }
        }
    }
}

/** A whole figure that crossfades to its next value in place (the old one out as the new one comes in). */
@Composable
internal fun FigureText(n: Int, color: Color, modifier: Modifier = Modifier) {
    androidx.compose.animation.AnimatedContent(
        n, modifier, label = "figure",
        transitionSpec = { androidx.compose.animation.fadeIn(tween(220)) togetherWith androidx.compose.animation.fadeOut(tween(160)) using androidx.compose.animation.SizeTransform(clip = false) },
        contentAlignment = Alignment.Center,
    ) { v -> Text(ltr(v.toString()), style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1) }
}

/** A tool's name, colour and glyph. */
private fun toolLook(t: CompanionTool, clipStarting: Boolean = false): Triple<String, Color, Glyph> = when (t) {
    CompanionTool.Screenshot -> Triple(Tx.s(R.string.screens_comp_screenshot), Palette.Butter, Glyph.Image)
    CompanionTool.Clip -> Triple(
        when {
            GameClip.endsAt != 0L -> Tx.s(R.string.screens_comp_stop_clip, ((GameClip.endsAt - SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0).toInt())
            clipStarting -> Tx.s(R.string.play_capture_clip_starting)
            else -> Tx.s(R.string.screens_comp_clip)
        },
        Palette.Peach, Glyph.Video,
    )
    CompanionTool.Notes -> Triple(Tx.s(R.string.screens_comp_notes), Palette.Sky, Glyph.Pencil)
    CompanionTool.Manual -> Triple(Tx.s(R.string.screens_comp_manual), Palette.Butter, Glyph.Text)
    CompanionTool.Achievements -> Triple(Tx.s(R.string.screens_comp_achievements), RaColor, Glyph.Trophy)
    CompanionTool.Deck -> Triple(Tx.s(R.string.controls_deck), Palette.Sky, Glyph.Keyboard)
    CompanionTool.GameScreen -> Triple(Tx.s(R.string.screens_comp_game_screen), Palette.Mint, Glyph.BottomScreen)
}

/**
 * Close game, in the game's header: Tandem's two-press close (as the Console's hero and the Resume page have it). Once
 * pressed it asks, "Again to close", on the peach of closing, with a line running out with the time left to answer.
 * With the controller on the header it shows Y, the button that does it.
 */
@Composable
private fun CompanionCloseHint(armed: Boolean, lit: Boolean, yHint: Boolean, onTap: () -> Unit) {
    val left = remember { Animatable(0f) }
    LaunchedEffect(armed) {
        if (armed) { left.snapTo(1f); left.animateTo(0f, tween(PressTwice.WINDOW_MS.toInt(), easing = LinearEasing)) } else left.snapTo(0f)
    }
    val peach = Palette.Peach
    val shape = RoundedCornerShape(50)
    val label = Tx.s(if (armed) R.string.home_live_close_armed else R.string.screens_comp_close_game)
    Row(
        Modifier.height(32.dp).clip(shape)
            .background(if (armed) androidx.compose.ui.graphics.lerp(peach, Palette.NightDeep, 0.72f) else peach.copy(alpha = 0.1f))
            .then(if (armed) Modifier.border(1.5.dp, peach.copy(alpha = 0.9f), shape) else Modifier)
            .companionLit(lit && !armed, shape)
            .drawBehind {
                val f = left.value
                if (f > 0f) {
                    val inset = size.height / 2f
                    val y = size.height - 3.dp.toPx()
                    drawLine(peach, Offset(inset, y), Offset(inset + (size.width - inset * 2) * f, y), 2.dp.toPx(), StrokeCap.Round)
                }
            }
            // Room for the longer words of "again to close" (Arabic, French) and its countdown line under them.
            .clickable(onClick = onTap).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (yHint) ButtonHint("Y", label, peach, tappable = false)
        else {
            Box(Modifier.size(14.dp)) { GlyphIcon(Glyph.CloseWindow, peach) }
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = peach, maxLines = 1)
        }
    }
}

/** One tile: a glyph (or an app's icon) over its name, with room all round. [quiet]: an action on the row (Choose), outlined. */
@Composable
private fun Tile(
    label: String, color: Color, glyph: Glyph? = null, app: String? = null, lit: Boolean = false, quiet: Boolean = false,
    saved: Boolean = false, modifier: Modifier = Modifier, onTap: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.clip(shape)
            .then(if (quiet) Modifier.border(1.dp, Palette.Text.copy(alpha = 0.12f), shape) else Modifier.background(Palette.Card))
            .companionLit(lit, shape).clickable(onClick = onTap)
            .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (app != null) AppIcon(app, Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)))
        else if (saved) Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Palette.Mint.copy(alpha = 0.22f)).padding(9.dp)) { TickMark(Palette.Mint) }
        else Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(color.copy(alpha = if (quiet) 0.1f else 0.18f)).padding(8.dp)) { GlyphIcon(glyph ?: Glyph.More, color) }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ShrinkText(
                if (saved) Tx.s(R.string.play_capture_saved_short) else label, MaterialTheme.typography.labelMedium, maxLines = 1, minScale = 0.8f,
                color = if (saved) Palette.Mint else if (quiet) Palette.Muted else Palette.Text, textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * The two places of the bottom screen during play, always at its top: **Game** (the emulator's own bottom screen where
 * it draws one, else the game's art and details) and **Companion** (Pip and the tools, with the Monitor inside). L1 /
 * R1 switch them while the companion has the controller, B goes to the game.
 */
@Composable
private fun PlayTabs(activity: CompanionActivity, companion: Boolean, modifier: Modifier = Modifier, monitor: Boolean = false) {
    val keys = activity.panel.keys
    // The tabs between their shoulders (L1 Game, R1 Companion), as Tandem's tabs are everywhere; B, closing the panel,
    // on the other side. With touch alone, the tabs.
    Row(modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        // Laid out left to right in every language: L1 is the left shoulder and picks the left tab, R1 the right one.
        val noGame = activity.info.value?.noGame == true
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
            Row(Modifier.darkChip().padding(3.dp), verticalAlignment = Alignment.CenterVertically) {
                if (keys) { Box(Modifier.padding(horizontal = 6.dp)) { ButtonHint("L1", "", Palette.Muted, tappable = false) } }
                // No game: the left tab is Tandem's own bottom screen.
                if (noGame) PlayTab("Tandem", Glyph.Grid, !companion) { activity.showGame() }
                else PlayTab(Tx.s(R.string.screens_panel_game), Glyph.Gamepad, !companion) { activity.showGame() }
                PlayTab(Tx.s(R.string.screens_tab_companion), Glyph.Pip, companion) { activity.showCompanion() }
                if (keys) { Box(Modifier.padding(horizontal = 6.dp)) { ButtonHint("R1", "", Palette.Muted, tappable = false) } }
            }
        }
        Spacer(Modifier.weight(1f))
        if (keys) Box(Modifier.darkChip().padding(horizontal = 12.dp, vertical = 6.dp)) {
            // On the Monitor, B goes back to the companion; on the companion it closes the panel.
            if (monitor) ButtonHint("B", Tx.s(R.string.common_back), Palette.Text, onClick = { activity.monitorBack() })
            else ButtonHint("B", Tx.s(R.string.common_close), Palette.Text, onClick = { activity.putBack() })
        }
    }
}

@Composable
private fun PlayTab(text: String, glyph: Glyph, on: Boolean, onTap: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(if (on) Palette.Mint.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onTap).padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(16.dp)) { GlyphIcon(glyph, if (on) Palette.Mint else Palette.Muted) }
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (on) Palette.Mint else Palette.Muted, maxLines = 1)
    }
}

/** Brightness, volume and Wi-Fi as the quick strip shows them: read once, and again after Wi-Fi changes. */
internal class CompanionLevels {
    var bright by mutableStateOf(-1)
    var volume by mutableStateOf(-1)
    var maxVolume by mutableStateOf(15)
    var wifi by mutableStateOf(false)

    suspend fun read(a: Activity) {
        val r = withContext(Dispatchers.IO) {
            runCatching {
                listOf(
                    if (SystemControls.canSetBrightness(a)) SystemControls.brightnessLevel(a) else -1, SystemControls.volume(a),
                    a.getSystemService(android.media.AudioManager::class.java).getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC),
                ) to SystemControls.wifiOn(a)
            }.getOrNull()
        } ?: return
        bright = r.first[0]; volume = r.first[1]; maxVolume = r.first[2].coerceAtLeast(1); wifi = r.second
    }

    suspend fun toggleWifi(a: Activity) {
        val want = !wifi
        val set = withContext(Dispatchers.IO) {
            runCatching {
                if (SystemControls.setWifi(want)) true else {
                    val intent = Intent(android.provider.Settings.Panel.ACTION_WIFI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    val d = a.display?.displayId
                    a.runOnUiThread { runCatching { a.startActivity(intent, d?.let { ActivityOptions.makeBasic().setLaunchDisplayId(it).toBundle() }) } }
                    false
                }
            }.getOrDefault(false)
        }
        // Android takes a moment to switch: the chip says the new state at once, and is read again once it has.
        if (set) wifi = want
        delay(1_500)
        read(a)
    }
}

/**
 * The quick buttons at the foot: brightness, volume and Wi-Fi, three equal buttons, each its icon and its value, muted
 * when off (Wi-Fi off, the sound at nothing). Brightness and volume open the Monitor's Controls on that level (both
 * screens, with sliders); Wi-Fi switches.
 */
@Composable
private fun QuickStrip(levels: CompanionLevels, lit: (CompanionItem) -> Boolean, tap: (CompanionItem) -> Unit) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
        val b = levels.bright
        QuickButton(Glyph.Dim, Palette.Butter, if (b >= 0) pct(b * 100 / SystemControls.BRIGHT_STEPS) else "–", on = b > 0, lit(CompanionItem.Level(0)), Modifier.weight(1f)) { tap(CompanionItem.Level(0)) }
        val v = levels.volume
        QuickButton(Glyph.Volume, Palette.Sky, if (v >= 0) pct(v * 100 / levels.maxVolume) else "–", on = v > 0, lit(CompanionItem.Level(1)), Modifier.weight(1f)) { tap(CompanionItem.Level(1)) }
        QuickButton(Glyph.Wifi, Palette.Mint, Tx.s(if (levels.wifi) R.string.common_on else R.string.common_off), on = levels.wifi, lit(CompanionItem.Wifi), Modifier.weight(1f)) { tap(CompanionItem.Wifi) }
    }
}

@Composable
private fun QuickButton(glyph: Glyph, color: Color, value: String, on: Boolean, lit: Boolean, modifier: Modifier, onTap: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier.fillMaxHeight().clip(shape).background(if (on) color.copy(alpha = 0.14f) else Palette.Card).companionLit(lit, shape).clickable(onClick = onTap),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(20.dp)) { GlyphIcon(glyph, if (on) color else Palette.Muted) }
        Spacer(Modifier.width(10.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, color = if (on) Palette.Text else Palette.Muted, maxLines = 1)
    }
}

/** A tick, drawn: saved. */
@Composable
internal fun TickMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val path = androidx.compose.ui.graphics.Path().apply { moveTo(w * 0.12f, w * 0.52f); lineTo(w * 0.4f, w * 0.8f); lineTo(w * 0.9f, w * 0.22f) }
        drawPath(path, color, style = Stroke(w * 0.16f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** [s] kept left to right inside a right-to-left line (a time, a figure): never reordered by the words around it. */
internal fun ltr(s: String): String = "\u2066$s\u2069"

/** A percentage as Tandem writes it everywhere, the figure kept whole in any direction. */
internal fun pct(n: Int): String = ltr(Tx.s(R.string.common_percent, n))

// ---- Pip, on the companion ----

/**
 * Pip on the companion, alive beside the game: a tiny controller in its hands, a gentle bob and breath, a blink now and
 * then, and its face the Monitor's held mood ([face], MoodHold: happy on pace, focused a little behind, worried well
 * behind, shaky when it hitches, warm and sweating when hot; null before a reading, happy). Happy, music notes float up
 * around it; worried or warm, a drop of sweat; Sleepy (the game paused), a slow "z". All of it reads [steady] in the
 * graphics layer and the draw (no recomposition, a few shapes 30 times a second on the bottom screen), eases to a
 * still picture with the dim, and stands still with Reduce motion. [cheer] (0..1) hops three times with sparkles, for
 * session milestones.
 */
@Composable
fun PipCompanion(size: Dp, steady: SteadyClock, cheer: () -> Float, modifier: Modifier = Modifier, face: io.github.zahakj.tandem.monitor.PipFace? = null) {
    val f = face ?: io.github.zahakj.tandem.monitor.PipFace.Happy
    // A new mood fades in over the old one (the face and what floats round it), never a cut from one frame to the next.
    val faces = remember { PipFaceFade(f) }
    LaunchedEffect(f) { faces.to(f) }
    Canvas(
        modifier.size(size).graphicsLayer {
            val e = steady.energy; val c = cheer()
            val calm = faces.now == io.github.zahakj.tandem.monitor.PipFace.Sleepy
            val bob = (0.5f + 0.5f * steady.wave(if (calm) 3_200 else 1_400)) * e
            translationY = -abs(sin(c * PI.toFloat() * 3f)) * this.size.height * 0.14f - bob * this.size.height * 0.025f
            // A slow breath, from the feet.
            val breath = steady.wave(3_600, 0.1f) * 0.018f * e
            scaleY = 1f + breath; scaleX = 1f - breath * 0.5f
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
            rotationZ = steady.wave(2_800, 0.25f) * 3f * e +
                (if (faces.now == io.github.zahakj.tandem.monitor.PipFace.Shaky) steady.wave(160) * 1.6f * e * faces.t.value else 0f)
        },
    ) { drawPipCompanion(steady, cheer(), faces.was, faces.now, faces.t.value) }
}

/** The face Pip shows ([now]) and the one fading out under it ([was]), [t] 0..1 of the way. */
private class PipFaceFade(start: io.github.zahakj.tandem.monitor.PipFace) {
    var was by mutableStateOf(start)
    var now by mutableStateOf(start)
    val t = Animatable(1f)

    suspend fun to(f: io.github.zahakj.tandem.monitor.PipFace) {
        if (f == now) return
        // Mid-fade, the one more visible is the one that leaves.
        was = if (t.value >= 0.5f) now else was
        now = f
        t.snapTo(0f)
        t.animateTo(1f, tween(PIP_FADE_MS, easing = FastOutSlowInEasing))
    }
}

private const val PIP_FADE_MS = 420

private fun DrawScope.drawPipCompanion(
    steady: SteadyClock, c: Float, was: io.github.zahakj.tandem.monitor.PipFace, face: io.github.zahakj.tandem.monitor.PipFace, t: Float,
) {
    val e = steady.energy
    val w = size.width
    val h = size.height
    val dark = Themes.live.dark
    val screen = if (dark) Palette.NightDeep else Palette.Text
    val screen2 = if (dark) Palette.Night else Palette.Text.copy(alpha = 0.85f)
    val ink = if (dark) Palette.Text else Palette.Night
    val r = CornerRadius(w * 0.14f)
    val top = Size(w * 0.76f, h * 0.42f)
    val bottom = Size(w * 0.66f, h * 0.34f)
    val topAt = Offset((w - top.width) / 2, h * 0.08f)
    val bottomAt = Offset((w - bottom.width) / 2, h * 0.56f)
    // Body, as the everyday Pip.
    drawRoundRect(Palette.Lavender.copy(alpha = 0.7f), Offset(w * 0.32f, h * 0.48f), Size(w * 0.36f, h * 0.1f), CornerRadius(w * 0.05f))
    drawRoundRect(Palette.Mint, topAt, top, r)
    drawRoundRect(Palette.Sky, bottomAt, bottom, r)
    val inset = w * 0.065f
    drawRoundRect(screen, topAt + Offset(inset, inset), Size(top.width - 2 * inset, top.height - 2 * inset), CornerRadius(w * 0.08f))
    drawRoundRect(screen2, bottomAt + Offset(inset, inset * 0.8f), Size(bottom.width - 2 * inset, bottom.height - 1.6f * inset), CornerRadius(w * 0.07f))
    // The face: a blink every few seconds (a quick close and open), only while moving.
    val p = steady.loop(4_300, 0.37f)
    val blink = if (p > 0.955f) sin((p - 0.955f) / 0.045f * PI.toFloat()) * e else 0f
    val screenAt = topAt + Offset(inset, inset)
    val screenSize = Size(top.width - 2 * inset, top.height - 2 * inset)
    if (t >= 1f) drawPipFace(face, topAt, top, inset, ink, screen, blink)
    else {
        drawPipFace(was, topAt, top, inset, ink, screen, blink)
        // The new face on a fresh screen, faded in over the old one.
        faded(t) {
            drawRoundRect(screen, screenAt, screenSize, CornerRadius(w * 0.08f))
            drawPipFace(face, topAt, top, inset, ink, screen, blink)
        }
    }
    // The tiny controller, held in front of the lower half; it tilts to the beat.
    val pad = Size(w * 0.62f, h * 0.17f)
    val padAt = Offset((w - pad.width) / 2, h * 0.7f)
    val padC = padAt + Offset(pad.width / 2, pad.height / 2)
    rotate(steady.wave(1_400, 0.5f) * 5f * e, padC) {
        val grip = pad.height * 0.62f
        drawCircle(Palette.Lavender, grip, Offset(padAt.x + grip * 0.7f, padC.y + pad.height * 0.12f))
        drawCircle(Palette.Lavender, grip, Offset(padAt.x + pad.width - grip * 0.7f, padC.y + pad.height * 0.12f))
        drawRoundRect(Palette.Lavender, padAt, pad, CornerRadius(pad.height * 0.5f))
        val arm = pad.height * 0.16f
        val dp = Offset(padAt.x + pad.width * 0.27f, padC.y)
        drawRoundRect(screen, dp - Offset(arm * 1.5f, arm / 2), Size(arm * 3, arm), CornerRadius(arm / 3))
        drawRoundRect(screen, dp - Offset(arm / 2, arm * 1.5f), Size(arm, arm * 3), CornerRadius(arm / 3))
        drawCircle(Palette.Peach, arm * 0.75f, Offset(padAt.x + pad.width * 0.7f, padC.y + arm * 0.6f))
        drawCircle(Palette.Butter, arm * 0.75f, Offset(padAt.x + pad.width * 0.8f, padC.y - arm * 0.6f))
        drawCircle(Palette.Mint, grip * 0.5f, Offset(padAt.x + grip * 0.4f, padC.y + pad.height * 0.05f))
        drawCircle(Palette.Mint, grip * 0.5f, Offset(padAt.x + pad.width - grip * 0.4f, padC.y + pad.height * 0.05f))
    }
    if (t >= 1f) drawPipExtras(steady, face)
    else {
        if (was != face) faded(1f - t) { drawPipExtras(steady, was) }
        faded(t) { drawPipExtras(steady, face) }
    }
    // Milestone sparkles.
    if (c > 0f) {
        val a = sin(c * PI.toFloat()).coerceIn(0f, 1f)
        for ((i, at) in listOf(Offset(w * 0.12f, h * 0.06f), Offset(w * 0.88f, h * 0.08f), Offset(w * 0.04f, h * 0.55f), Offset(w * 0.5f, h * 0.0f)).withIndex()) {
            val s = w * (0.035f + 0.02f * sin((c * 6f + i) * PI.toFloat()).coerceAtLeast(0f))
            drawSparkle(at, s, Palette.Butter.copy(alpha = a))
        }
    }
}

/** [block] drawn at [alpha] as one layer (overlapping strokes don't add up). */
private inline fun DrawScope.faded(alpha: Float, block: DrawScope.() -> Unit) {
    if (alpha <= 0f) return
    val paint = androidx.compose.ui.graphics.Paint().apply { this.alpha = alpha.coerceAtMost(1f) }
    drawContext.canvas.saveLayer(androidx.compose.ui.geometry.Rect(Offset.Zero, size), paint)
    block()
    drawContext.canvas.restore()
}

/** What floats round Pip for [face]: notes, a drop of sweat, a "z". */
private fun DrawScope.drawPipExtras(steady: SteadyClock, face: io.github.zahakj.tandem.monitor.PipFace) {
    val e = steady.energy
    val w = size.width
    val h = size.height
    fun lift(q: Float) = Offset(sin(q * PI.toFloat() * 2f) * w * 0.02f, -q * h * 0.22f + h * 0.06f)
    val rest = lift(0.3f)
    when (face) {
        io.github.zahakj.tandem.monitor.PipFace.Happy -> {
            // Music notes: floating up and fading in and out in turn; at rest they sit beside Pip.
            val notes = listOf(
                Triple(Offset(w * 0.9f, h * 0.3f), Palette.Butter, 0f),
                Triple(Offset(w * 0.08f, h * 0.22f), Palette.Peach, 0.33f),
                Triple(Offset(w * 0.94f, h * 0.62f), Palette.Sky, 0.66f),
            )
            for ((at, color, lag) in notes) {
                val q = steady.loop(3_600, lag)
                val alpha = 0.9f + (sin(q * PI.toFloat()) * 0.95f - 0.9f) * e
                drawNote(at + rest + (lift(q) - rest) * e, w * 0.05f, color.copy(alpha = alpha.coerceIn(0f, 1f)))
            }
        }
        io.github.zahakj.tandem.monitor.PipFace.Sleepy -> {
            // A slow "z" drifting up from the corner.
            val q = steady.loop(4_000)
            val at = Offset(w * 0.88f, h * 0.24f) + (lift(q) - rest) * e
            val s = w * 0.07f
            val alpha = (0.85f + (sin(q * PI.toFloat()) - 0.85f) * e).coerceIn(0f, 1f)
            val z = androidx.compose.ui.graphics.Path().apply { moveTo(at.x - s, at.y - s); lineTo(at.x + s, at.y - s); lineTo(at.x - s, at.y + s); lineTo(at.x + s, at.y + s) }
            drawPath(z, Palette.Sky.copy(alpha = alpha), style = Stroke(w * 0.025f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        else -> Unit
    }
}

private fun DrawScope.drawNote(at: Offset, r: Float, color: Color) {
    drawOval(color, at - Offset(r, r * 0.75f), Size(r * 2, r * 1.5f))
    val stemX = at.x + r * 0.9f
    drawLine(color, Offset(stemX, at.y), Offset(stemX, at.y - r * 3.2f), strokeWidth = r * 0.38f, cap = StrokeCap.Round)
    drawLine(color, Offset(stemX, at.y - r * 3.2f), Offset(stemX + r * 1.3f, at.y - r * 2.2f), strokeWidth = r * 0.38f, cap = StrokeCap.Round)
}

private fun DrawScope.drawSparkle(at: Offset, s: Float, color: Color) {
    drawLine(color, at - Offset(s, 0f), at + Offset(s, 0f), strokeWidth = s * 0.35f, cap = StrokeCap.Round)
    drawLine(color, at - Offset(0f, s), at + Offset(0f, s), strokeWidth = s * 0.35f, cap = StrokeCap.Round)
}

/**
 * The companion activity behind [this] context, or null: never a cast that can fail. The held-up companion
 * (CompanionPanel) draws in an overlay whose own context is a WindowContext; a plain cast there crashed Tandem twice
 * on 2026-12-05 (09:00 and 09:18, tapping the art's second face), which the owner saw as the panel freezing.
 */
internal fun android.content.Context.companion(): CompanionActivity? {
    var c: android.content.Context? = this
    while (c != null) {
        if (c is CompanionActivity) return c
        c = (c as? android.content.ContextWrapper)?.baseContext
    }
    return GameCompanion.current()
}
