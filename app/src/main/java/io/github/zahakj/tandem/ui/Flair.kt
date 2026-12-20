package io.github.zahakj.tandem.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import io.github.zahakj.tandem.MainActivity
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.ExtrasStore
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/*
 * Motion flair: logos, icons and titles float (a slow bob with a little breathing), rise in
 * with a spring when they change, and hero art drifts. Everything runs in graphics layers that read animation state
 * in the draw phase, so nothing recomposes per frame; it stops when the screen isn't resumed, and holds still with
 * Reduce motion, animations Off, battery saver, or Floating titles off.
 */

object Flair {
    /** Floating and drifting may run. */
    val floating: Boolean get() = ExtrasStore.settings.floating && !Store.settings.reduceMotion && !Themes.still

    /** Things may animate in when they change. */
    val entering: Boolean get() = !Store.settings.reduceMotion && Motion.style != AnimationStyle.Off

    /** How far and how much: subtle, normal, lively. */
    val amount: Float get() = when (ExtrasStore.settings.intensity) { 0 -> 0.5f; 2 -> 1.65f; else -> 1f }

    val intensityNames: List<String>
        get() = listOf(Tx.s(R.string.look_flair_subtle), Tx.s(R.string.look_flair_normal), Tx.s(R.string.look_flair_lively))
}

/** True while the activity hosting this screen is resumed (ambient motion stops otherwise). */
@Composable
fun rememberResumed(): Boolean {
    // The composition's owner: the activity, or a screen kept composed while hidden (KeptScreen), which holds it
    // below resumed so nothing floats behind the screen in front.
    val owner: LifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var resumed by remember(owner) { mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, _ -> resumed = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    return resumed
}

/**
 * A slow 0..1 phase that loops on the shared [Ambient] clock (read it in layer lambdas only), or null when floating
 * is off or the screen isn't showing.
 */
@Composable
private fun floatPhase(periodMs: Int, lively: Boolean = false): (() -> Float)? {
    if (!Flair.floating || !rememberAmbient(livelyOnly = lively)) return null
    return remember(periodMs, lively) { { Ambient.loop(periodMs, lively = lively) } }
}

/**
 * A gentle float: up and down by [bob] (scaled by the intensity) over [periodMs], a breath of scale and a hint of
 * tilt. [seed] offsets the phase so neighbours don't move in lockstep. [restsWhenIdle]: it holds still once Tandem is
 * idle (Ambient.livelyMs), for something inside a big layer that every tick would redraw whole (the home grid, under
 * its faded edges).
 */
@Composable
fun Modifier.floating(seed: Int = 0, bob: Dp = 6.dp, periodMs: Int = 3600, breathe: Float = 0.014f, tilt: Float = 0.7f, restsWhenIdle: Boolean = false): Modifier {
    val phase = floatPhase(periodMs, restsWhenIdle) ?: return this
    val amount = Flair.amount
    val px = with(LocalDensity.current) { bob.toPx() } * amount
    val offset = ((seed and 0x7fffffff) % 97) / 97f
    return graphicsLayer {
        val a = ((phase() + offset) % 1f) * 2f * PI.toFloat()
        // A soft, eased bob: sin is already eased at the turning points.
        translationY = sin(a) * px
        val s = 1f + sin(a * 2f + 0.8f) * breathe * amount
        scaleX = s; scaleY = s
        rotationZ = sin(a + 1.3f) * tilt * amount
    }
}

/**
 * Fades a layer that may hold a highlighted card to [a] without clipping it. A layer fading with the default
 * strategy is drawn through an offscreen buffer the size of its own bounds, which cuts off whatever reaches past
 * them: a highlighted FocusCard's growth, lift and glow. Modulating each drawing's alpha instead keeps it whole (pieces
 * that overlap inside the layer show through each other a little while it fades, which an entrance never shows).
 */
fun GraphicsLayerScope.fadeWhole(a: Float) {
    alpha = a
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

/** Dims something that holds or is a FocusCard to [a] without clipping its highlight (see [fadeWhole]). */
fun Modifier.dimWhole(a: Float): Modifier = if (a >= 1f) this else graphicsLayer { fadeWhole(a) }

/**
 * A row of covers dealt again (This week's re-roll): the old covers slide out together towards the start while they
 * fade, then the new ones arrive one after another from the end side, easing to a stop. Only sideways moves and
 * [fadeWhole], never a scale or an alpha layer: the covers, their chips and names and the highlight stay inside the
 * room the row leaves them (FocusRoom), nothing is drawn through a buffer that cuts them, and the row keeps its
 * height. One clock read while drawing, so nothing recomposes per frame. Only the row being dealt moves.
 */
@androidx.compose.runtime.Stable
class Redeal {
    /** The row being dealt again, or null. */
    var row by mutableStateOf<Any?>(null)
        private set
    /** Times a row was dealt again, and the last one: a row scrolls back to its start when its new covers go in. */
    var deals by androidx.compose.runtime.mutableIntStateOf(0)
        private set
    var dealt: Any? = null
        private set
    internal val clock = Animatable(DONE)

    /**
     * Deals [row] again: [swap] puts its new covers in once the old ones are out (at once when [still]). Pressed again
     * while it runs, the covers go out from where they are instead of jumping back.
     */
    suspend fun run(row: Any, still: Boolean, swap: () -> Unit) {
        if (still) { reset(); swapIn(row, swap); return }
        val t = clock.value
        val from = when {
            this.row != row || t >= DONE -> 0f
            t < OUT_MS -> t
            // Arriving: leave from as far as the first new cover had come.
            else -> OUT_MS * (1f - arrive(t, 0))
        }
        this.row = row
        clock.snapTo(from)
        clock.animateTo(OUT_MS, tween((OUT_MS - from).toInt().coerceAtLeast(1), easing = LinearEasing))
        swapIn(row, swap)
        clock.animateTo(DONE, tween((DONE - OUT_MS).toInt(), easing = LinearEasing))
        this.row = null
    }

    private fun swapIn(row: Any, swap: () -> Unit) {
        dealt = row
        swap()
        deals++
    }

    /** Stops any deal: every cover shows still. */
    fun reset() { row = null }

    internal fun leave(t: Float): Float = androidx.compose.animation.core.FastOutLinearInEasing.transform((t / OUT_MS).coerceIn(0f, 1f))

    internal fun arrive(t: Float, index: Int): Float {
        val x = ((t - OUT_MS - minOf(index, MAX_STAGGER) * STAGGER_MS) / IN_MS).coerceIn(0f, 1f)
        val c = 1f - x
        return 1f - c * c * c
    }

    companion object {
        const val OUT_MS = 110f
        const val IN_MS = 220f
        const val STAGGER_MS = 30f
        /** Covers after this many arrive with it: they are past the screen's edge anyway. */
        const val MAX_STAGGER = 6
        const val DONE = OUT_MS + IN_MS + STAGGER_MS * MAX_STAGGER
    }
}

/** The cover at [index] of [row] while [redeal] deals it again (see [Redeal]); still otherwise. */
@Composable
fun Modifier.redealt(redeal: Redeal, row: Any, index: Int, reach: Dp = 28.dp): Modifier {
    val dir = if (androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl) -1f else 1f
    // The move and the fade are separate layers, the fade inside the move: were the fade ever drawn through a buffer
    // (a software canvas does), the buffer moves with the cover rather than cutting it at the place it left.
    return graphicsLayer {
        if (redeal.row != row) return@graphicsLayer
        val t = redeal.clock.value
        translationX = if (t < Redeal.OUT_MS) -dir * redeal.leave(t) * reach.toPx() * 0.3f else dir * (1f - redeal.arrive(t, index)) * reach.toPx()
    }.graphicsLayer {
        if (redeal.row != row) return@graphicsLayer
        val t = redeal.clock.value
        fadeWhole(if (t < Redeal.OUT_MS) 1f - redeal.leave(t) else redeal.arrive(t, index))
    }
}

/**
 * Rises in with a spring and a fade whenever [key] changes; [index] staggers several pieces (logo first, then the
 * card under it). [distance] is how far below it starts. [delayMs] replaces the stagger's wait (for long lists).
 */
@Composable
fun Modifier.riseIn(key: Any?, index: Int = 0, distance: Dp = 22.dp, fromScale: Float = 0.9f, delayMs: Long? = null): Modifier {
    if (!Flair.entering) return this
    // Composed during a screen swap: the swap's own choreography brings it in (SwapFx.kt), so no second entrance.
    val p = remember(key) { Animatable(if (SwapFx.busy) 1f else 0f) }
    LaunchedEffect(key) {
        delay(delayMs ?: (index * 75L))
        p.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 240f))
    }
    val px = with(LocalDensity.current) { distance.toPx() } * Flair.amount.coerceAtMost(1.3f)
    return graphicsLayer {
        val v = p.value
        fadeWhole(v.coerceIn(0f, 1f))
        translationY = (1f - v) * px
        val s = fromScale + (1f - fromScale) * v
        scaleX = s; scaleY = s
    }
}

/** Slides in sideways (for captions under a carousel): from the side the user moved towards. */
@Composable
fun Modifier.slideInFrom(key: Any?, fromRight: Boolean = true, distance: Dp = 26.dp): Modifier {
    if (!Flair.entering) return this
    val p = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { p.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 300f)) }
    val px = with(LocalDensity.current) { distance.toPx() } * if (fromRight) 1f else -1f
    return graphicsLayer {
        val v = p.value
        fadeWhole(v.coerceIn(0f, 1f))
        translationX = (1f - v) * px
    }
}

/**
 * A slow sideways drift for a background layer (parallax behind a floating logo). The layer is zoomed just enough
 * that its edges never come into view while it moves, so a full-screen background stays full-bleed.
 */
@Composable
fun Modifier.drift(seed: Int = 0, distance: Dp = 10.dp, periodMs: Int = 9000): Modifier {
    val phase = floatPhase(periodMs) ?: return this
    val px = with(LocalDensity.current) { distance.toPx() } * Flair.amount
    val offset = ((seed and 0x7fffffff) % 89) / 89f
    return graphicsLayer {
        val a = ((phase() + offset) % 1f) * 2f * PI.toFloat()
        translationX = sin(a) * px
        translationY = sin(a * 0.5f + 0.7f) * px * 0.4f
        val short = minOf(size.width, size.height)
        if (short > 0f) {
            val s = 1f + (2f * px + 2f) / short
            scaleX = s; scaleY = s
        }
    }
}

/** Recently played strip's options (ids are saved). */
private val RECENT_MODES = listOf("button", "always", "off")

private fun recentModes() = listOf(
    "button" to Tx.s(R.string.look_flair_recent_button), "always" to Tx.s(R.string.look_flair_recent_always), "off" to Tx.s(R.string.common_off),
)

/** The "Motion & home" settings: floating titles, how lively they are, Recently played, icon names. */
@Composable
fun flairSettings(): SettingSection {
    val x = ExtrasStore.settings
    val look = Store.allSettings.look
    return SettingSection(Tx.s(R.string.look_flair_group), en = "Motion & home", icon = Glyph.Motion, rows = listOf(
        toggle(
            Tx.s(R.string.look_flair_floating), Glyph.Motion, Palette.Lavender, Tx.s(R.string.look_flair_floating_help),
            x.floating, look = { on -> FloatScene(on, x.intensity) },
            en = "Floating titles",
        ) { on -> ExtrasStore.update { it.copy(floating = on) } },
        choice(
            Tx.s(R.string.look_flair_intensity), Glyph.Sparkle, Palette.Lavender, Tx.s(R.string.look_flair_intensity_help),
            Flair.intensityNames.mapIndexed { i, name -> i.toString() to name }, x.intensity.coerceIn(0, 2).toString(),
            look = { v -> FloatScene(true, v.toInt()) },
            en = "Motion intensity",
        ) { v -> ExtrasStore.update { it.copy(intensity = v.toInt()) } },
        choice(
            Tx.s(R.string.look_flair_recent), Glyph.Clock, Palette.Mint, Tx.s(R.string.look_flair_recent_help),
            recentModes(), x.recentStrip.takeIf { it in RECENT_MODES } ?: "button", // tx-ok: an option id
            look = { v ->
                LayoutPreview("grid", Modifier.fillMaxSize(), rounded = false, strip = when (v) { "always" -> 1f; "button" -> 0.4f; else -> 0f })
            },
            en = "Recently played strip",
        ) { v -> ExtrasStore.update { it.copy(recentStrip = v) } },
        choice(
            Tx.s(R.string.look_flair_icon_names), Glyph.Text, Palette.Sky, Tx.s(R.string.look_flair_icon_names_help),
            listOf(
                "always" to Tx.s(R.string.look_flair_icon_names_always), "focus" to Tx.s(R.string.look_flair_icon_names_focus),
                "off" to Tx.s(R.string.common_off),
            ),
            if (look.gridLabels) "always" else if (x.focusLabels) "focus" else "off", // tx-ok: option ids
            look = { v ->
                LayoutPreview("grid", Modifier.fillMaxSize(), rounded = false, look = look.copy(gridLabels = v == "always"), focusLabel = v == "focus")
            },
            en = "Icon names",
        ) { v ->
            // Game titles follows, so the two switches never disagree (issue #66).
            Store.updateSettings { it.copy(showTitles = Titles.gameTitlesFor(v), look = it.look.copy(gridLabels = v == "always")) }
            if (v != "always") ExtrasStore.update { it.copy(focusLabels = v == "focus") }
        },
    ))
}

/** What Pip is reacting to: a glance the way the D-pad moved (it settles back after a moment) and launch cheers. */
object PipMind {
    var lookX by mutableStateOf(0f)
        private set
    var lookY by mutableStateOf(0f)
        private set
    var cheers by mutableStateOf(0)
        private set
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val settle = Runnable { lookX = 0f; lookY = 0f }

    fun look(dx: Int, dy: Int) {
        if (Store.settings.reduceMotion) return
        lookX = dx.toFloat(); lookY = dy.toFloat()
        lastNudge = android.os.SystemClock.uptimeMillis()
        handler.removeCallbacks(settle)
        handler.postDelayed(settle, 650)
    }

    fun cheer() { cheers++ }

    /*
     * When nothing is happening, Pip looks around on its own: a glance to a random spot every few seconds, a
     * curious double-take now and then, and back to the middle. Runs only while Tandem is on screen (start/stop
     * from the activity), so it costs nothing while a game is playing.
     */
    private var idle = false
    private var lastNudge = 0L
    private val random = java.util.Random()
    private val wander: Runnable = object : Runnable {
        override fun run() {
            if (!idle) return
            val quiet = android.os.SystemClock.uptimeMillis() - lastNudge > 1500
            if (quiet && !Store.settings.reduceMotion && !Ambient.settled) {
                when (random.nextInt(6)) {
                    0, 1, 2 -> { lookX = random.nextInt(3) - 1f; lookY = random.nextInt(3) - 1f }
                    3 -> { lookX = -1f; lookY = 0f; handler.postDelayed({ if (idle) { lookX = 1f } }, 420) }
                    else -> { lookX = 0f; lookY = 0f }
                }
                handler.removeCallbacks(settle)
                handler.postDelayed(settle, 1300L + random.nextInt(1200))
            }
            // Once idle, rarer: each glance redraws the screens it is on for half a second.
            handler.postDelayed(this, if (Ambient.idleNow()) 5000L + random.nextInt(4000) else 1600L + random.nextInt(2000))
        }
    }

    fun startIdle() {
        if (idle) return
        idle = true
        handler.postDelayed(wander, 2000)
    }

    fun stopIdle() {
        idle = false
        handler.removeCallbacks(wander)
        lookX = 0f; lookY = 0f
    }
}
