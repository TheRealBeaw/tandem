package io.github.zahakj.tandem.ui

import android.content.Context
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.GridShown
import io.github.zahakj.tandem.data.GridSizes
import io.github.zahakj.tandem.data.GridSlots
import io.github.zahakj.tandem.data.GridSpan
import io.github.zahakj.tandem.data.IconGridStore
import io.github.zahakj.tandem.data.Widget
import io.github.zahakj.tandem.data.WidgetPlace
import io.github.zahakj.tandem.data.WidgetSize
import io.github.zahakj.tandem.data.WidgetStore

/*
 * Widgets on the icon grid. A widget is a grid item (`widget:<id>`) that covers 1×1, 2×1, 1×2 or 2×2 cells: its key
 * sits in its first (top left) cell and the cells it covers stay free in the slots, taken by it (GridSlots extents;
 * the size is IconGridConfig.spans). The widget itself is kept in WidgetStore with the place Grid, so its options and
 * actions work as they do anywhere else. This file: sizes, adding, resizing and removing, and the cell that draws one.
 */
object GridWidgets {
    private const val PREFIX = "widget:"

    fun key(id: String): String = PREFIX + id

    fun idOf(key: String): String? = if (key.startsWith(PREFIX)) key.substring(PREFIX.length) else null

    /** How a widget [span] cells big draws itself (the kinds lay themselves out by size). */
    fun sizeFor(span: GridSpan): WidgetSize = when {
        span.w >= 2 && span.h >= 2 -> WidgetSize.Wide
        span.w >= 2 -> WidgetSize.Medium
        span.h >= 2 -> WidgetSize.Tall
        else -> WidgetSize.Small
    }

    fun spanFor(size: WidgetSize): GridSpan = when (size) {
        WidgetSize.Small -> GridSpan(1, 1)
        WidgetSize.Medium -> GridSpan(2, 1)
        WidgetSize.Tall -> GridSpan(1, 2)
        WidgetSize.Wide -> GridSpan(2, 2)
    }

    /** The grid sizes [kind] supports, smallest first. */
    fun spans(kind: WidgetKind): List<GridSpan> = GridSpan.ALL.filter { sizeFor(it) in kind.sizes }.ifEmpty { listOf(GridSpan.ONE) }

    /** [key]'s size on the grid now. */
    fun span(key: String): GridSpan = IconGridStore.config.spans[key] ?: GridSpan.ONE

    /** New widgets go in grid cells (the default), or in the widget row (Settings › Home & layout › Dock & widgets › Widgets on the grid). */
    val inCells: Boolean get() = WidgetStore.config.gridPlace != "row"

    private fun ext(span: GridSpan) = GridSlots.extent(span, IconGrid.vertical)

    fun widget(key: String): Widget? = idOf(key)?.let { Widgets.byId(it) }

    /**
     * Adds a [kind] widget in slot [at] of folder [folder] as [shown]. A folder's spots are one cell each, so only
     * kinds that come in the small size go in. Returns its key, or null when it didn't go in.
     */
    fun addInFolder(kind: WidgetKind, folder: String, shown: GridShown, at: Int, options: Map<String, String> = emptyMap()): String? {
        if (!kind.available()) {
            Toasts.show(kind.needs ?: Tx.s(R.string.widgets_not_available))
            Sounds.error()
            return null
        }
        if (!fitsFolder(kind)) {
            Toasts.show(Tx.s(R.string.widgets_grid_too_big, kind.name))
            Sounds.error()
            return null
        }
        val id = WidgetStore.newId(kind.id)
        val key = key(id)
        val w = Widget(id, kind.id, WidgetSize.Small, WidgetPlace.Grid, options)
        WidgetStore.updateWidgets { it + w }
        IconGridStore.addToFolder(key, folder, at, shown)
        Sounds.confirm()
        Toasts.show(Tx.s(R.string.widgets_added, kind.label(w)))
        return key
    }

    /** Whether [kind] comes in the one-cell size a folder's spots have. */
    fun fitsFolder(kind: WidgetKind): Boolean = WidgetSize.Small in kind.sizes

    /**
     * Adds a [kind] widget in slot [at] of the home grid as [shown], at its [usual] size (the kind's default) when
     * there is room there, else the biggest size that fits. With widgets set to show as a row, it joins the row
     * instead. [options] are the widget's own settings to start with. Returns its key on the grid.
     */
    fun add(kind: WidgetKind, shown: GridShown, at: Int, usual: GridSpan = spanFor(kind.defaultSize), options: Map<String, String> = emptyMap()): String? {
        if (!kind.available()) {
            Toasts.show(kind.needs ?: Tx.s(R.string.widgets_not_available))
            Sounds.error()
            return null
        }
        if (!inCells) {
            val w = Widgets.add(kind, WidgetArea.Top, options = options)
            Sounds.confirm()
            Toasts.show(Tx.s(R.string.widgets_added_row, kind.label(w)))
            return null
        }
        val id = WidgetStore.newId(kind.id)
        val key = key(id)
        val choices = listOf(usual) + spans(kind).filter { it != usual }.sortedByDescending { it.w * it.h }
        val span = choices.firstOrNull { s ->
            GridSlots.fits(shown.slots, shown.lanes, shown.ext + (key to ext(s)), key, at, shown.present, shown.page)
        } ?: GridSpan.ONE
        val w = Widget(id, kind.id, sizeFor(span), WidgetPlace.Grid, options)
        WidgetStore.updateWidgets { it + w }
        IconGridStore.addWidgetAt(key, span, ext(span), shown, at)
        Sounds.confirm()
        val name = kind.label(w)
        Toasts.show(if (span == usual) Tx.s(R.string.widgets_added, name) else Tx.s(R.string.widgets_added_at, name, span.label))
        return key
    }

    /**
     * The next size of [kinds] after [now] that [fits], going round; null when no other size fits. [fits] gives the
     * slots with that size, or null.
     */
    private fun next(kinds: List<GridSpan>, now: GridSpan, fits: (GridSpan) -> List<String>?) = GridSizes.next(kinds, now, fits)

    /** The sizes [key] comes in on the grid: a widget's kind's, every size for a console or another sizable tile, else one. */
    fun sizesOf(key: String): List<GridSpan> {
        widget(key)?.let { w -> return Widgets.kind(w)?.let { spans(it) } ?: listOf(GridSpan.ONE) }
        return if (GridSizes.sizable(key)) GridSizes.TILE else listOf(GridSpan.ONE)
    }

    /** A tile's name for the size toasts: a widget's kind, a console's name. */
    private fun nameOf(key: String): String =
        widget(key)?.let { w -> Widgets.kind(w)?.name } ?: IconGrid.menuData?.first?.item(key)?.title ?: Tx.s(R.string.widgets_a_widget)

    /**
     * Resize on the grid (Y › Resize): the next size that fits where it sits, or exactly [to] (a size picked in the
     * widget's menu) when it fits; saved at once.
     */
    fun resize(key: String, to: GridSpan? = null) {
        val w = widget(key)
        if (w == null && !GridSizes.sizable(key)) return
        val kinds = sizesOf(key)
        val name = nameOf(key)
        val shown = homeShown()
        val now = span(key)
        if (to == now) return
        fun fits(s: GridSpan) = GridSlots.resize(shown.slots, shown.lanes, shown.ext, key, ext(s), shown.page)
        val found = if (to != null) fits(to)?.let { to to it } else next(kinds, now, ::fits)
        if (found == null) {
            Sounds.error()
            Toasts.show(
                when {
                    kinds.size <= 1 -> Tx.s(R.string.widgets_one_size, name)
                    to != null -> Tx.s(R.string.widgets_no_room_for, to.label)
                    else -> Tx.s(R.string.widgets_no_room)
                },
            )
            return
        }
        GridUndoUi.run(Tx.s(R.string.widgets_resized, name, found.first.label)) {
            IconGridStore.setSpan(key, found.first, found.second, shown.lanes)
            if (w != null) Widgets.setSize(w.id, sizeFor(found.first))
        }
        Sounds.toggle()
    }

    /** Y while moving a widget: the next size that fits where it is now; saved when it is dropped. */
    fun resizeMoving(mv: MovingTile) {
        if (widget(mv.key) == null && !GridSizes.sizable(mv.key)) return
        val kinds = sizesOf(mv.key)
        val name = nameOf(mv.key)
        val shown = IconGrid.home ?: return
        val now = mv.span ?: span(mv.key)
        val slots = mv.order.toList()
        val others = shown.ext - mv.key
        val found = next(kinds, now) { s -> GridSlots.resize(slots, shown.lanes, others + (mv.key to ext(now)), mv.key, ext(s), shown.page) }
        if (found == null) {
            Sounds.error()
            Toasts.show(if (kinds.size <= 1) Tx.s(R.string.widgets_one_size, name) else Tx.s(R.string.widgets_no_room))
            return
        }
        mv.span = found.first
        mv.order.clear()
        mv.order.addAll(found.second)
        mv.base = found.second
        mv.cursor = -1
        Sounds.toggle()
        Toasts.show(Tx.s(R.string.widgets_sized, name, found.first.label))
    }

    /** The widgets in the home screen's widget row (shown on the top screen, maybe on the bottom one too). */
    fun rowWidgets(): List<Widget> = WidgetStore.widgets.filter { it.place == WidgetPlace.Home || it.place == WidgetPlace.Both }

    /**
     * Moves the widget row onto the grid: each of its widgets becomes a widget in cells, at its size where there is
     * room (else a smaller one), after the tiles already placed. A widget shown on both screens stays on the bottom
     * one and a copy goes on the grid. Returns how many moved.
     */
    fun rowToCells(): Int {
        val row = rowWidgets()
        if (row.isEmpty()) return 0
        val shown = homeShown()
        val lanes = shown.lanes.takeIf { it > 0 } ?: IconGrid.autoRows.coerceAtLeast(1)
        val vertical = IconGrid.vertical
        val moved = row.map { w ->
            if (w.place == WidgetPlace.Both) w.copy(id = WidgetStore.newId(w.type), place = WidgetPlace.Grid) else w.copy(place = WidgetPlace.Grid)
        }
        val wants = moved.map { w -> key(w.id) to (Widgets.kind(w)?.let { k -> spanFor(w.size).takeIf { it in spans(k) } ?: spans(k).last() } ?: GridSpan.ONE) }
        val config = IconGridStore.config
        // From the next column (row, up and down) after the last tile, so nothing the user placed moves.
        val used = GridSlots.trim(shown.slots).size
        val from = (used + lanes - 1) / lanes * lanes
        val placed = GridSizes.placeAll(shown.slots, lanes, config.spans.filterKeys { it in shown.present }, wants, vertical, from = from, page = shown.page)
        val ids = row.map { it.id }.toSet()
        // No Undo step: Undo brings back the grid and its own widgets, not the row these came from.
        run {
            WidgetStore.updateWidgets { list ->
                val kept = list.flatMap { w ->
                    if (w.id !in ids) listOf(w)
                    else if (w.place == WidgetPlace.Both) listOf(w.copy(place = WidgetPlace.Bottom))
                    else emptyList()
                }
                kept + moved.map { m -> m.copy(size = sizeFor(placed.spans[key(m.id)] ?: GridSpan.ONE)) }
            }
            IconGridStore.update { c ->
                val keys = wants.map { it.first }
                c.copy(order = placed.slots, lanes = lanes, added = c.added + keys.filter { it !in c.added }, spans = c.spans + placed.spans.filterKeys { it in keys })
            }
        }
        Sounds.confirm()
        IconGridStore.dropUndo()
        Toasts.show(Tx.p(R.plurals.widgets_row_moved, moved.size, moved.size))
        return moved.size
    }

    /** Takes the widget off the grid and forgets it. */
    fun remove(key: String) {
        val name = widget(key)?.let { w -> Widgets.kind(w)?.label?.invoke(w) } ?: Tx.s(R.string.widgets_a_widget)
        // Undo brings it back with its size and options (IconGridStore keeps the grid's widgets with each step).
        GridUndoUi.run(Tx.s(R.string.widgets_removed, name)) {
            IconGridStore.remove(key, default = false)
            idOf(key)?.let { Widgets.remove(it) }
        }
    }
}

/**
 * A widget on the grid, for its edit screen (TileEditor.kt): its options, Resize, its own actions and Remove. Moving
 * it is holding Y; the grid as a whole (Tidy up, Undo, Search) is on an empty spot's Y.
 */
@Suppress("UNUSED_PARAMETER")
internal fun widgetMenuSpec(item: GridItem, slots: List<String>, ctx: Context): MenuSpec? {
    val w = item.widgetId?.let { Widgets.byId(it) } ?: return null
    val kind = Widgets.kind(w) ?: return null
    val key = item.key
    val span = GridWidgets.span(key)
    val actions = buildList {
        add(MenuAction("options", Tx.s(R.string.widgets_menu_options), Glyph.Pencil, kind.accent, sub = kind.blurb) {
            IconGrid.closeMenu()
            WidgetUi.openMenu(w.id, WidgetArea.Top, inEditor = false)
        })
        // Every size, the one it has ticked; a size with no room says so when picked.
        if (GridWidgets.spans(kind).size > 1) add(MenuAction("resize", Tx.s(R.string.widgets_menu_resize), Glyph.Corners, Palette.Butter, value = span.label,
            choices = GridWidgets.spans(kind).map { s -> MenuChoice(s.label, s == span) { GridWidgets.resize(key, s) } }) { GridWidgets.resize(key) })
        kind.actions(w).forEachIndexed { i, a ->
            add(MenuAction("act:$i", a.label, Glyph.Sparkle, a.color, value = a.value) {
                a.run()
                if (a.closes) IconGrid.closeMenu()
            })
        }
        add(MenuAction("remove", Tx.s(R.string.widgets_menu_remove), Glyph.Trash, Palette.Peach, more = true) {
            IconGrid.closeMenu()
            GridWidgets.remove(key)
        })
    }
    return MenuSpec(IconGrid.MENU_ROUTE + ":" + key, kind.label(w), Tx.s(R.string.widgets_menu_kind, span.label), kind.accent, actions, aspect = span.w.toFloat() / span.h) {
        WidgetView(w, GridWidgets.sizeFor(span), Modifier.fillMaxSize(), WidgetArea.Top, interactive = false, grid = true)
    }
}

/**
 * Lays its content out [bigW] by [bigH] (moved by [dx], [dy]) but takes only [w] by [h] itself: a widget draws over
 * the cells it covers while the lazy grid sees one cell, so rows and columns never change size.
 */
internal fun Modifier.spill(w: Dp, h: Dp, bigW: Dp, bigH: Dp, dx: Dp = 0.dp, dy: Dp = 0.dp): Modifier = layout { m, _ ->
    val p = m.measure(Constraints.fixed(bigW.roundToPx().coerceAtLeast(0), bigH.roundToPx().coerceAtLeast(0)))
    // Relative: in right to left the grid runs from the right, so a widget spills over the cells to its left.
    layout(w.roundToPx(), h.roundToPx()) { p.placeRelative(dx.roundToPx(), dy.roundToPx()) }
}

/**
 * A widget on the grid, drawn [span] cells big from its first cell. [cell] is one cell (a tile and its label room),
 * [gap] the space between cells, [label] the label room left free under the bottom row. [focus] carries the focus
 * hooks; a moving widget wobbles like a tile.
 */
@Composable
internal fun GridWidgetCell(widget: Widget, span: GridSpan, tile: Dp, cell: Dp, gap: Dp, label: Dp, focus: Modifier, moving: Boolean, onFocus: () -> Unit, drag: Modifier = Modifier) {
    val w = tile * span.w + gap * (span.w - 1)
    val h = cell * span.h + gap * (span.h - 1) - label
    // Being moved, it rises a little off the grid and glides from cell to cell.
    val raise = androidx.compose.animation.core.animateFloatAsState(if (moving) 1f else 0f, Motion.move(), label = "widget-raise")
    Box(
        Modifier.spill(tile, cell, w, h).then(drag).graphicsLayer {
            val r = raise.value
            scaleX = 1f + 0.04f * r; scaleY = 1f + 0.04f * r
            translationY = -6f * density * r
        },
    ) {
        WidgetView(widget, GridWidgets.sizeFor(span), focus.size(w, h), WidgetArea.Top, grid = true, onFocused = onFocus)
    }
}

/**
 * The second column (or row) of a two-cell-long widget whose first cell has scrolled out of the lazy grid: it draws
 * the widget from here, shifted back by one cell ([dx], [dy]), so its visible half never disappears at the edge.
 */
@Composable
internal fun GridWidgetStandIn(widget: Widget, span: GridSpan, tile: Dp, cell: Dp, gap: Dp, label: Dp, dx: Dp, dy: Dp) {
    val w = tile * span.w + gap * (span.w - 1)
    val h = cell * span.h + gap * (span.h - 1) - label
    Box(Modifier.spill(tile, cell, w, h, -dx, -dy)) {
        WidgetView(widget, GridWidgets.sizeFor(span), Modifier.size(w, h), WidgetArea.Top, interactive = false, grid = true)
    }
}
