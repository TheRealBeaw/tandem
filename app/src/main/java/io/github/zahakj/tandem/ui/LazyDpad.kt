package io.github.zahakj.tandem.ui

import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.onFocusedBoundsChanged
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.launch

/**
 * One item of a lazy list or grid as laid out now, in the container's own pixels: [start] to [end] down the list,
 * [crossStart] to [crossEnd] across it (a grid's column; a full-width header spans them all).
 */
internal class LaidItem(val start: Float, val end: Float, val crossStart: Float = Float.NEGATIVE_INFINITY, val crossEnd: Float = Float.POSITIVE_INFINITY)

/**
 * How far the list must scroll before Up or Down can step from [from] to the next line (pure, LazyDpadTest); null
 * when Compose's own focus search can make the step as things are. The next line is the nearest laid out item that
 * way under [from]'s column. Wholly on screen ([viewport] long): nothing to do. Partly: scroll until it is. Not laid
 * out at all while the list can scroll that way ([canScroll]): one [line] towards it, then look again.
 */
internal fun lazyScrollFor(down: Boolean, from: LaidItem, laid: List<LaidItem>, viewport: Float, line: Float, canScroll: Boolean, follows: Boolean = false): Float? {
    val next = laid
        .filter { it !== from && it.crossStart < from.crossEnd && it.crossEnd > from.crossStart }
        .filter { if (down) it.start >= from.end - 0.5f else it.end <= from.start + 0.5f }
        .minByOrNull { if (down) it.start else -it.end }
        ?: return if (canScroll) (if (down) line else -line) else null
    // A list that brings the highlight into view itself (ListScrolling) steps onto any line laid out, even one that
    // only peeks in: its own scroll then moves on without stopping, where a scroll here first came to rest each step.
    if (follows) return null
    val shown = (next.start >= 0f && next.end <= viewport) || next.end - next.start >= viewport
    return when {
        shown -> null
        down -> next.end - viewport
        else -> next.start
    }
}

/**
 * Up and Down in a lazy list or grid one line at a time, even onto a line that isn't laid out yet or only peeks in at
 * the edge: that line is scrolled wholly on screen first, then the focus search makes the step (as the icon grid does
 * for its own slots, IconGrid.slotKey). A step the focus search can make as things are is left to it, and so is one
 * inside the focused item (a row of chips). Only vertical lists and grids; added for every one with [fadingEdges].
 *
 * In a list under [ListScrolling] the highlight is brought into view by one scroll that retargets as the D-pad steps
 * on, keeping its speed. Scrolling here as well cancelled it each step: a held D-pad moved the list in stops and
 * starts. There this only scrolls onto a line not laid out yet while the list is at rest.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.lazyDpad(state: ScrollableState): Modifier {
    if (state !is LazyListState && state !is LazyGridState) return this
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val box = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val focused = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val busy = remember { booleanArrayOf(false) }
    // Presses (a held key's repeats) that came during a step, made one after another once it is done: [0] Down, [1] Up.
    val queued = remember { IntArray(2) }
    val follows = LocalBringIntoViewSpec.current.let { it is ListBringIntoView && it.state === state }
    return this
        .onGloballyPositioned { box[0] = it }
        .onFocusedBoundsChanged { focused[0] = it }
        .onPreviewKeyEvent { e ->
            val down = when (e.key) { Key.DirectionDown -> true; Key.DirectionUp -> false; else -> return@onPreviewKeyEvent false }
            if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent busy[0]
            if (busy[0]) {
                // At most a few ahead, so letting go stops it almost at once.
                val i = if (down) 0 else 1
                if (queued[i] < 3) queued[i]++
                queued[1 - i] = 0
                return@onPreviewKeyEvent true
            }
            // Its own scroll is still bringing the highlight along: step on and let it retarget (see above).
            if (follows && state.isScrollInProgress) return@onPreviewKeyEvent false
            val first = scrollNeeded(state, down, box[0], focused[0], follows) ?: return@onPreviewKeyEvent false
            busy[0] = true
            scope.launch {
                try {
                    var by: Float? = first
                    var dir = down
                    while (true) {
                        for (i in 0 until 6) {
                            state.animateScrollBy(by ?: break, tween(90))
                            by = scrollNeeded(state, dir, box[0], focused[0], follows)
                        }
                        focus.moveFocus(if (dir) FocusDirection.Down else FocusDirection.Up)
                        dir = when {
                            queued[0] > 0 -> { queued[0]--; true }
                            queued[1] > 0 -> { queued[1]--; false }
                            else -> break
                        }
                        // The focus has moved: look again from where it is now.
                        androidx.compose.runtime.withFrameNanos { }
                        by = scrollNeeded(state, dir, box[0], focused[0], follows)
                    }
                } finally {
                    busy[0] = false
                    queued.fill(0)
                }
            }
            true
        }
}

/** [lazyScrollFor] for the list as it is now; null too when the focus isn't on one of its items, or moves inside it. */
private fun scrollNeeded(state: ScrollableState, down: Boolean, box: LayoutCoordinates?, focused: LayoutCoordinates?, follows: Boolean = false): Float? {
    if (box == null || focused == null || !box.isAttached || !focused.isAttached) return null
    val info = laidOut(state) ?: return null
    val top = runCatching { box.localPositionOf(focused, Offset(focused.size.width / 2f, 0f)) }.getOrNull() ?: return null
    val bottom = top.y + focused.size.height
    val middle = top.y + focused.size.height / 2f
    val from = info.items.firstOrNull { top.x >= it.crossStart && top.x <= it.crossEnd && middle >= it.start && middle <= it.end } ?: return null
    // The focused card sits well inside its item that way: the step is to another card of the same item.
    val room = (from.end - from.start) / 4f
    if (if (down) from.end - bottom > room else top.y - from.start > room) return null
    val line = (from.end - from.start) + info.spacing
    return lazyScrollFor(down, from, info.items, info.viewport, line, if (down) state.canScrollForward else state.canScrollBackward, follows)
}

private class Laid(val items: List<LaidItem>, val viewport: Float, val spacing: Float)

/** The vertical list's or grid's items laid out now, in its own pixels; null for a horizontal one. */
private fun laidOut(state: ScrollableState): Laid? = when (state) {
    is LazyListState -> state.layoutInfo.takeIf { it.orientation == Orientation.Vertical }?.let { info ->
        val shift = -info.viewportStartOffset.toFloat()
        Laid(
            info.visibleItemsInfo.map { LaidItem(it.offset + shift, it.offset + it.size + shift) },
            info.viewportSize.height.toFloat(), info.mainAxisItemSpacing.toFloat(),
        )
    }
    is LazyGridState -> state.layoutInfo.takeIf { it.orientation == Orientation.Vertical }?.let { info ->
        val shift = -info.viewportStartOffset.toFloat()
        Laid(
            info.visibleItemsInfo.map {
                LaidItem(it.offset.y + shift, it.offset.y + it.size.height + shift, it.offset.x.toFloat(), (it.offset.x + it.size.width).toFloat())
            },
            info.viewportSize.height.toFloat(), info.mainAxisItemSpacing.toFloat(),
        )
    }
    else -> null
}
