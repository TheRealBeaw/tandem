package io.github.zahakj.tandem.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Idle
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/*
 * A game's story wherever it is shown in a box too small for it (Console's hero, Stage, Spotlight, Carousel's box
 * back, Library's pane, the details on the other screen, a system's list): never cut off with "…". [ClippedStory]
 * shows what fits, whole lines, and the rest under a fade; once the highlight rests it scrolls itself slowly through
 * to the end and back ([StoryDrift]), and a hint beside it (the Read button, R3 unless rebound) or a tap on it opens
 * [StoryReader], the whole story in a popup the D-pad scrolls.
 */

/** The story as one paragraph, for a box that shows a few lines of it: paragraph breaks would waste them. */
internal fun storyLine(description: String?): String? = description?.replace(Spaces, " ")?.trim()?.takeIf { it.isNotEmpty() }

/** The story as written, for the reader: its paragraphs kept, runs of blank lines and stray spaces tidied. */
internal fun storyParagraphs(description: String?): String? =
    description?.lines()?.joinToString("\n") { it.trim() }?.replace(BlankRuns, "\n\n")?.trim()?.takeIf { it.isNotEmpty() }

private val Spaces = Regex("""\s+""")
private val BlankRuns = Regex("""\n{3,}""")

/** The whole of a game's story, in a popup over the screen the library is on. */
object StoryReader {
    var game by mutableStateOf<Game?>(null)
        private set

    const val ROUTE = "story-reader"

    fun open(g: Game) {
        if (storyParagraphs(g.meta.description) == null) { Sounds.error(); return }
        game = g
        Sounds.select()
    }

    /** The Read button: the highlighted game's story, wherever it is shown. */
    fun openSelected() {
        val g = (Selection.current as? Selected.GameItem)?.game
        if (g == null) Sounds.error() else open(g)
    }

    fun close() { game = null }
}

/** Placed with the library's popups (App.kt), so it opens over any screen of it. */
@Composable
fun StoryReaderHost() {
    val g = StoryReader.game
    val shown = rememberLatest(g)
    PanelGuard(g != null)
    // The Read button again closes it; nothing else reaches the screen underneath.
    InterceptButtons(g != null && TextEntry.request == null) { b ->
        if (b == Button.Story) StoryReader.close()
        true
    }
    OverlayPanel(g != null, onClose = { StoryReader.close() }) {
        val game = shown ?: return@OverlayPanel
        ReaderPanel(game)
    }
}

/**
 * The reader: the game's name and a line of facts, the whole story in comfortable type, and how to scroll and close.
 * The story holds the focus: Up and Down (or the stick) scroll it, A or B closes it; a finger scrolls it too.
 */
@Composable
private fun ReaderPanel(game: Game) {
    val m = game.meta
    val text = remember(m.description) { storyParagraphs(m.description).orEmpty() }
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val stepPx = with(LocalDensity.current) { 110.dp.toPx() }
    PanelSurface(Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
        Text(
            game.title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, textDirection = TextDirection.Content),
            color = Palette.Text, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        val facts = listOfNotNull(game.platform.shortName, m.year?.toString(), m.developer?.trim()?.ifEmpty { null })
        Text(facts.joinParts(), style = MaterialTheme.typography.labelLarge, color = Palette.forName(game.platform.id).let(Palette::readable), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.fillMaxWidth().weight(1f, fill = false)
                .onPreviewKeyEvent { e ->
                    val down = e.type == KeyEventType.KeyDown
                    when (e.key) {
                        Key.DirectionUp -> { if (down) scope.launch { scroll.step(-stepPx) }; true }
                        Key.DirectionDown -> { if (down) scope.launch { scroll.step(stepPx) }; true }
                        Key.DirectionLeft, Key.DirectionRight -> true
                        // A, as it is let go (as everywhere): done reading.
                        Key.ButtonA, Key.Enter, Key.NumPadEnter, Key.DirectionCenter -> { if (e.type == KeyEventType.KeyUp) StoryReader.close(); true }
                        else -> false
                    }
                }
                .takesFocus(StoryReader.ROUTE, "story", true).focusable()
                .fadingEdges(scroll).verticalScroll(scroll),
        ) {
            Text(
                text, Modifier.padding(vertical = 4.dp),
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp, textDirection = TextDirection.Content),
                color = Palette.Text,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (scroll.maxValue > 0) ButtonHint("▲▼", Tx.s(R.string.home_story_scroll), Palette.Sky)
            ButtonHint("B", Tx.s(R.string.common_close), Palette.Lavender)
        }
    }
}

/** A D-pad step through the reader: eased, or at once with animations off. */
private suspend fun ScrollState.step(by: Float) {
    if (Themes.still || Store.settings.reduceMotion) scrollBy(by) else animateScrollBy(by)
}

/**
 * The clipped story's measures and scroll: its laid-out text (written while it is measured, read by the box's own
 * layout, never observed), what the box hides ([overflow], px) and how far it has scrolled ([drift], px).
 */
private class StoryClip {
    var text: TextLayoutResult? = null
    var overflow by mutableFloatStateOf(0f)
    var drift by mutableFloatStateOf(0f)
    /** The Read hint's size (px) while it shows over the last line's end; the text under it is faded away. */
    var hintW by mutableFloatStateOf(0f)
    var hintH by mutableFloatStateOf(0f)
    /** How much the Read hint shows (0 to 1): it steps aside while the story moves, so it never sits over a passing line. */
    var hintShown: androidx.compose.runtime.State<Float>? = null

    /** How far (px) the Read hint hangs below the box, so it is centred on the last line rather than sitting on its bottom. */
    fun hintDrop(): Float {
        val t = text ?: return 0f
        if (t.lineCount == 0) return 0f
        val line = t.getLineBottom(0) - t.getLineTop(0)
        return ((hintH - line) / 2f).coerceAtLeast(0f)
    }
}

/** The room kept under the story's end for the Read hint, so the last line never sits under it. */
private val HintRoom = 28.dp

/** The room round the Read hint's glyph inside its pill. */
private val HintInset = 3.dp

/**
 * [story] in a box of at most [lines] lines and at most the height it is given, in whole lines; what doesn't fit lies
 * under a fade. When there is more, it waits for the highlight to rest ([StoryDrift.WAIT_MS]), scrolls slowly through
 * to the end, holds, and goes back to the top, over and over; any button, stick or touch puts it back at the top to
 * wait again, so it never moves while you are moving around ([rest] restarts it too). It holds still with Reduce
 * motion, animations off or Battery saver, and while [paused].
 *
 * With a [game] there is a way to the rest: the Read hint in the box's end corner (the Read button, R3 unless
 * rebound), shown only when something is hidden, and a tap anywhere on the story; both open [StoryReader].
 *
 * [quiet] (the details screen's story, plain on the art): the Read hint sits inline at the last line's end as a plain
 * button hint, like the hints in the corner, with no pill of its own, and only the last line fades; with [white] its words are white, as on a hero's art.
 *
 * Cheap on purpose: the text is laid out once, whole, and moved in its own graphics layer; a frame of the scroll
 * changes one float, read only in that layer and in the fade's draw, so nothing is composed or measured again.
 */
@Composable
fun ClippedStory(
    story: String, style: TextStyle, color: Color, modifier: Modifier = Modifier,
    game: Game? = null, lines: Int = Int.MAX_VALUE, rest: Any? = null, paused: Boolean = false, hint: Boolean = game != null,
    quiet: Boolean = false, white: Boolean = false,
) {
    val clip = remember(story, lines) { StoryClip() }
    val density = LocalDensity.current
    val speed = with(density) { StoryDrift.SPEED_DP.dp.toPx() }
    val room = if (hint && game != null) with(density) { HintRoom.toPx() } else 0f
    val overflow = clip.overflow
    val still = Themes.still || Store.settings.reduceMotion
    LaunchedEffect(clip, overflow, rest, paused, still) {
        clip.drift = 0f
        if (overflow < 1f || paused || still) return@LaunchedEffect
        // The rest is timed from the later of the story showing up and the last input, as it happened: a press is only
        // noticed between waits, and counting from then would start the drift late, or at uneven times.
        val shown = android.os.SystemClock.elapsedRealtime()
        var input = Idle.last
        fun restedFor() = (android.os.SystemClock.elapsedRealtime() - maxOf(shown, input)).coerceAtLeast(0L)
        var start = withFrameMillis { it } - restedFor()
        while (true) {
            // Holds while Tandem has settled (no input for a while); the input that wakes it starts it over anyway.
            Ambient.awaitAwake()
            val frame = withFrameMillis { it }
            if (Idle.last != input) { input = Idle.last; start = frame - restedFor() }
            val now = frame - start
            clip.drift = StoryDrift.position(now, overflow, speed)
            val wait = StoryDrift.stillFor(now, overflow, speed)
            // A wait is slept in short steps, so a press during it starts the wait over.
            if (wait > 0L) delay(wait.coerceAtMost(StoryDrift.INPUT_CHECK_MS))
        }
    }
    // Flips twice a round (moving or not), never per frame of the scroll.
    val moving by remember(clip) { androidx.compose.runtime.derivedStateOf { clip.drift > 0.5f && clip.drift < clip.overflow - 0.5f } }
    val hintShown = androidx.compose.animation.core.animateFloatAsState(if (moving) 0f else 1f, Motion.fade(if (moving) 120 else 260), label = "story-hint")
    clip.hintShown = hintShown
    val tap = if (game != null) Modifier.pointerInput(game.key) { detectTapGestures { StoryReader.open(game) } } else Modifier
    Box(modifier.then(tap)) {
        Box(Modifier.fillMaxWidth()) {
            Box(
                Modifier.fillMaxWidth().storyFade(clip, lastLine = quiet).clipToBounds().layout { m, c ->
                    val p = m.measure(c.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                    val h = clipHeight(p.height, clip.text, lines, if (c.hasBoundedHeight) c.maxHeight else Int.MAX_VALUE)
                    val hidden = if (p.height > h) p.height - h + room else 0f
                    if (clip.overflow != hidden) clip.overflow = hidden
                    layout(p.width, h) { p.place(0, 0) }
                },
            ) {
                Text(
                    story, Modifier.fillMaxWidth().graphicsLayer { translationY = -clip.drift },
                    style = style, color = color, onTextLayout = { clip.text = it },
                )
            }
            if (game != null && hint && overflow >= 1f) {
                // Over the last line's end and centred on it, never adding to the box's height (a one-line story keeps
                // its line): the pill is a little taller than a line, so it reaches as far above it as below.
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.BottomEnd) {
                    Box(
                        Modifier.wrapContentHeight(Alignment.Bottom, unbounded = true)
                            .graphicsLayer { alpha = hintShown.value }
                            .offset { IntOffset(0, clip.hintDrop().roundToInt()) }
                            .onSizeChanged { clip.hintW = it.width.toFloat(); clip.hintH = it.height.toFloat() }
                            // The glyph with the same room all round, so it sits concentric in the pill's rounded end and
                            // its press glow stays inside; the label gets a little more at the far end. Quiet: no pill,
                            // only a little room before it, where the line fades out.
                            .then(if (quiet) Modifier.padding(start = 8.dp) else Modifier.darkChip().padding(start = HintInset, top = HintInset, bottom = HintInset, end = 10.dp)),
                    ) {
                        ButtonHint(
                            "Story", Tx.s(R.string.home_story_read), Palette.Sky, onClick = { StoryReader.open(game) },
                            labelStyle = if (!quiet) null else if (white) MaterialTheme.typography.labelLarge.artText() else MaterialTheme.typography.labelLarge.overArt(),
                            textColor = if (quiet && white) Color.White else Color.Unspecified,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Whether the bottom screen is telling the highlighted game's story right now: Tandem's details are up on it (shown,
 * not a single-screen device, details or art-and-details). The hero layouts (Console, Stage) then leave the story to
 * it and give the top screen's room to the logo and the art; with nothing below, they show it themselves.
 */
val storyBelow: Boolean
    get() = !io.github.zahakj.tandem.data.SystemPrefs.data.singleScreen && ScreenRoles.bottomShowing &&
        Store.settings.bottomMode.let { it == "details" || it == "both" }

/**
 * A game's story plain on the art, never in a pane of its own (beside Stage's words; under the facts in the details on
 * the other screen): behind it only a soft shade of the art's own dark colour, as deep as the art there needs (none on
 * dark art), and the words' glow (Legible.kt). As many whole lines as the room gives it (at most [lines]), the last
 * one fading, the rest drifting through slowly once the highlight rests, and the Read hint inline at its end. [white]:
 * white words whatever the theme (on a hero's art), else the theme's text colour.
 */
@Composable
fun PlainStory(story: String, game: Game, modifier: Modifier = Modifier, lines: Int = Int.MAX_VALUE, white: Boolean = false) {
    val spot = rememberArtSpot(white = white)
    Box(modifier.artScrim(spot, ArtScrim.Soft)) {
        ProvideArtNeed(spot) {
            val base = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp, textDirection = TextDirection.Content)
            ClippedStory(
                story, if (white) base.artText() else base.overArt(), if (white) Color.White.copy(alpha = 0.9f) else Palette.Text.copy(alpha = 0.9f),
                Modifier.fillMaxWidth(), game = game, lines = lines, quiet = true, white = white,
            )
        }
    }
}

/** How tall the clipped box is for [full] px of text laid out as [t]: whole lines, at most [lines] and [max] px. */
private fun clipHeight(full: Int, t: TextLayoutResult?, lines: Int, max: Int): Int {
    if (t == null || t.lineCount == 0) return full.coerceAtMost(max)
    return StoryDrift.wholeLines(t.lineCount, { t.getLineBottom(it) }, lines, max) ?: full.coerceAtMost(max)
}

/**
 * The story box's edges fade where there is more of it above or below: the top once it has scrolled, the bottom until
 * its end (the last three tenths of the box, or with [lastLine] only its last line).
 */
private fun Modifier.storyFade(clip: StoryClip, lastLine: Boolean = false): Modifier =
    // Offscreen (for the fade's cut-out) only while something is hidden: a story that fits draws as plain text.
    graphicsLayer { compositingStrategy = if (clip.overflow >= 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto }.drawWithCache {
        // The last line's share of the box: the text is laid out before the box is drawn, so it is known here.
        val line = clip.text?.takeIf { lastLine && it.lineCount > 0 }?.let { it.getLineBottom(0) - it.getLineTop(0) }
        // The top fades over a tenth and a half of the box; with [lastLine] over half a line only, so the line under it reads.
        val topEnd = if (line != null && size.height > 0f) (line * 0.5f / size.height).coerceIn(0.04f, 0.18f) else 0.18f
        val top = Brush.verticalGradient(0f to Color.Black, topEnd to Color.Transparent)
        val from = if (line != null && size.height > 0f) (1f - line / size.height).coerceIn(0.5f, 0.92f) else 0.7f
        val bottom = Brush.verticalGradient(from to Color.Transparent, 1f to Color.Black.copy(alpha = if (line != null) 0.8f else 1f))
        val reach = size.height * 0.18f
        val soft = 32.dp.toPx()
        val rtl = layoutDirection == LayoutDirection.Rtl
        onDrawWithContent {
            drawContent()
            val over = clip.overflow
            if (over < 1f) return@onDrawWithContent
            val d = clip.drift
            val a = (d / reach).coerceIn(0f, 1f)
            val b = ((over - d) / reach).coerceIn(0f, 1f)
            if (a > 0.001f) drawRect(top, alpha = a, blendMode = BlendMode.DstOut)
            if (b > 0.001f) drawRect(bottom, alpha = b, blendMode = BlendMode.DstOut)
            // Under the Read hint the last line fades out sideways, so the hint reads as where the text goes on.
            val w = clip.hintW
            val shown = clip.hintShown?.value ?: 1f
            if (w > 0f && shown > 0.001f) {
                val y = (size.height - clip.hintH + clip.hintDrop()).coerceAtLeast(0f)
                val h = size.height - y
                if (rtl) drawRect(Brush.horizontalGradient(0f to Color.Black, 1f to Color.Transparent, startX = w, endX = w + soft), Offset(0f, y), Size(w + soft, h), alpha = shown, blendMode = BlendMode.DstOut)
                else drawRect(Brush.horizontalGradient(0f to Color.Transparent, 1f to Color.Black, startX = size.width - w - soft, endX = size.width - w), Offset(size.width - w - soft, y), Size(w + soft, h), alpha = shown, blendMode = BlendMode.DstOut)
            }
        }
    }
