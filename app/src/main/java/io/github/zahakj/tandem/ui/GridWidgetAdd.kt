package io.github.zahakj.tandem.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.GridSlots
import io.github.zahakj.tandem.data.GridSpan
import io.github.zahakj.tandem.data.Widget
import io.github.zahakj.tandem.data.WidgetPlace

/*
 * Add › Widgets (issue #68): a gallery of every kind of widget Tandem has, each drawn live, with the focused one large
 * beside it on a sketch of the grid, in the size L1 / R1 picks. A adds it straight onto the icon grid.
 * Reached from Start › New › Widget…, X on Add to home, an empty spot's New › Widget… and a tile's Add a widget
 * here, so no widget row is needed first.
 */

/** Where a widget picked in the add panel goes: [spot] when it came from an empty spot, else the first place it fits from [from]. */
internal object WidgetAdd {
    /** The slot a widget of [span] goes in on the home grid: [spot]'s, else the first free place from [from]. */
    fun slotFor(slots: List<String>, lanes: Int, ext: Map<String, GridSlots.Extent>, present: Set<String>, page: Int, span: GridSpan, vertical: Boolean, spot: Int?, from: Int): Int =
        spot ?: GridSlots.firstFit(slots, lanes, ext, from, GridSlots.extent(span, vertical), present, page)

    /** The sizes a kind is offered in here: every grid size it comes in, or one cell in a folder. */
    fun sizes(kind: WidgetKind, inFolder: Boolean): List<GridSpan> =
        if (inFolder) listOf(GridSpan.ONE).takeIf { GridWidgets.fitsFolder(kind) }.orEmpty() else GridWidgets.spans(kind)

    /** The size after [current] in [sizes], [d] steps on (L1 / R1), staying at the ends. */
    fun step(sizes: List<GridSpan>, current: GridSpan, d: Int): GridSpan {
        if (sizes.isEmpty()) return current
        val at = sizes.indexOf(current).coerceAtLeast(0)
        return sizes[(at + d).coerceIn(0, sizes.lastIndex)]
    }

    /** The size a kind starts at here: its usual one when offered, else the first. */
    fun usual(kind: WidgetKind, sizes: List<GridSpan>): GridSpan =
        GridWidgets.spanFor(kind.defaultSize).takeIf { it in sizes } ?: sizes.firstOrNull() ?: GridSpan.ONE

    /** Adds [kind] at [span] where [target] says (or the first place it fits after [from]); its key, or null. */
    fun add(kind: WidgetKind, span: GridSpan, target: SlotTarget?, from: Int = 0): String? {
        val folder = target?.folder
        if (folder != null) {
            val s = IconGrid.folderShown?.takeIf { IconGrid.openFolder == folder } ?: return null
            return GridWidgets.addInFolder(kind, folder, s, target.index)
        }
        val h = homeShown()
        val at = slotFor(h.slots, h.lanes, h.ext, h.present, h.page, span, IconGrid.vertical, target?.index, from)
        return GridWidgets.add(kind, h, at, span)
    }
}


/** One grid cell in the add panel's sketches, and the gap between cells. */
private val HeroCell = 86.dp
private val HeroGap = 10.dp

/** How big [span] draws at [cell] and [gap]. */
private fun spanW(span: GridSpan, cell: Dp, gap: Dp): Dp = cell * span.w + gap * (span.w - 1)
private fun spanH(span: GridSpan, cell: Dp, gap: Dp): Dp = cell * span.h + gap * (span.h - 1)

/** A stand-in widget of [kind] to draw a live preview from. */
private fun previewOf(kind: WidgetKind, span: GridSpan): Widget =
    Widget("preview-${kind.id}", kind.id, GridWidgets.sizeFor(span), WidgetPlace.Grid)

/**
 * The widget gallery for the add panel: the focused widget large on the left, drawn live on a sketch of the grid in the
 * size it will take (L1 / R1, or a tap on a size), and every kind of widget as a live card on the right. A adds the
 * focused one. [close] shuts the panel once one is added.
 */
@Composable
internal fun WidgetAddList(target: SlotTarget?, from: Int, close: () -> Unit) {
    val route = IconGrid.ADD_ROUTE + ":widgets"
    val inFolder = target?.folder != null
    val kinds = WidgetKinds.all
    val keys = remember(kinds) { kinds.map { "w:${it.id}" } }
    val wanted = remember(kinds, inFolder) {
        kinds.firstOrNull { it.available() && WidgetAdd.sizes(it, inFolder).isNotEmpty() }?.let { "w:${it.id}" }
    }
    val target0 = rememberFocusTarget(route, keys) ?: wanted
    var focusedId by remember { mutableStateOf(target0?.removePrefix("w:")) }
    val chosen = remember { mutableStateMapOf<String, GridSpan>() }
    fun sizesOf(k: WidgetKind) = WidgetAdd.sizes(k, inFolder)
    fun spanOf(k: WidgetKind) = chosen[k.id]?.takeIf { it in sizesOf(k) } ?: WidgetAdd.usual(k, sizesOf(k))
    val focused = kinds.firstOrNull { it.id == focusedId }

    // L1 / R1: the focused widget's size, smaller or bigger.
    InterceptButtons(true, front = true) { b ->
        if (b != Button.L1 && b != Button.R1) return@InterceptButtons false
        val k = focused ?: return@InterceptButtons true
        val sizes = sizesOf(k)
        val next = WidgetAdd.step(sizes, spanOf(k), if (b == Button.R1) 1 else -1)
        if (next != spanOf(k)) { chosen[k.id] = next; Sounds.select() }
        true
    }

    fun add(k: WidgetKind) {
        if (!k.available()) { Sounds.error(); return }
        if (k === AppWidgetKind) {
            close()
            val routeHome = if (target?.folder == null) Route.Home.key else IconGrid.folderRoute(target.folder)
            val h = homeShown()
            AppWidgetUi.pick(
                if (target?.folder == null) AppWidgetTarget.GridAt(routeHome, target?.index ?: h.firstFree(from))
                else AppWidgetTarget.FolderAt(routeHome, target.folder, IconGrid.folderShown ?: return, target.index),
            )
            return
        }
        if (sizesOf(k).isEmpty()) { Toasts.show(Tx.s(R.string.grid_spot_widget_too_big)); Sounds.error(); return }
        val made = WidgetAdd.add(k, spanOf(k), target, from)
        if (made != null) {
            FocusMemory.remember(if (target?.folder == null) Route.Home.key else IconGrid.folderRoute(target.folder), made)
            close()
        }
    }

    Row(Modifier.fillMaxSize().padding(start = 22.dp, end = 8.dp)) {
        WidgetHero(focused, focused?.let { spanOf(it) } ?: GridSpan.ONE, focused?.let { sizesOf(it) }.orEmpty(), Modifier.width(300.dp).fillMaxHeight()) { s ->
            focused?.let { chosen[it.id] = s; Sounds.select() }
        }
        Spacer(Modifier.width(14.dp))
        val state = rememberLazyGridState()
        LazyVerticalGrid(
            GridCells.Fixed(3),
            Modifier.weight(1f).fillMaxHeight().fadingEdges(state),
            state = state,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = FocusRoom),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(kinds, key = { it.id }) { kind ->
                val key = "w:${kind.id}"
                WidgetCard(
                    kind, spanOf(kind), ok = kind.available() && (kind === AppWidgetKind || sizesOf(kind).isNotEmpty()),
                    Modifier.takesFocus(route, key, key == target0),
                    onFocus = { focusedId = kind.id; FocusMemory.remember(route, key) },
                    onClick = { add(kind) },
                )
            }
        }
    }
}

/** A widget as it will look: drawn live at [span] in a box of that many cells, then shrunk to fit [box]. */
@Composable
private fun LivePreview(kind: WidgetKind, span: GridSpan, w: Dp, h: Dp) {
    if (kind === AppWidgetKind) {
        // An Android widget is chosen from the system's own list next; its mark stands in here.
        Box(Modifier.size(w, h).clip(RoundedCornerShape(18.dp)).background(kind.accent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Text(kind.icon, style = MaterialTheme.typography.displaySmall, color = kind.accent, maxLines = 1)
        }
        return
    }
    val rw = spanW(span, HeroCell, HeroGap)
    val rh = spanH(span, HeroCell, HeroGap)
    val scale = minOf(w / rw, h / rh)
    val widget = remember(kind.id, span) { previewOf(kind, span) }
    Box(Modifier.size(w, h), contentAlignment = Alignment.Center) {
        Box(Modifier.requiredSize(rw, rh).graphicsLayer { scaleX = scale; scaleY = scale }) {
            WidgetView(widget, widget.size, Modifier.fillMaxSize(), interactive = false, grid = true)
        }
    }
}

/**
 * The focused widget, large: a sketch of three by two grid cells with the widget drawn live where it will land, growing
 * and shrinking as its size changes, its sizes as little cell outlines under it (tap one, or L1 / R1), and what it does.
 */
@Composable
private fun WidgetHero(kind: WidgetKind?, span: GridSpan, sizes: List<GridSpan>, modifier: Modifier, pick: (GridSpan) -> Unit) {
    Column(modifier.padding(top = FocusRoom), horizontalAlignment = Alignment.CenterHorizontally) {
        if (kind == null) return@Column
        val cols = 3
        val rows = 2
        val gridW = spanW(GridSpan(cols, rows), HeroCell, HeroGap)
        val gridH = spanH(GridSpan(cols, rows), HeroCell, HeroGap)
        val w by animateDpAsState(spanW(span, HeroCell, HeroGap), spring(dampingRatio = 0.78f, stiffness = 420f), label = "hero-w")
        val h by animateDpAsState(spanH(span, HeroCell, HeroGap), spring(dampingRatio = 0.78f, stiffness = 420f), label = "hero-h")
        val muted = Palette.Muted
        Box(Modifier.size(gridW, gridH)) {
            // The grid's cells, dashed in, so the size reads as cells taken.
            Canvas(Modifier.fillMaxSize()) {
                val c = HeroCell.toPx()
                val g = HeroGap.toPx()
                for (x in 0 until cols) for (y in 0 until rows) {
                    drawRoundRect(
                        muted.copy(alpha = 0.28f), Offset(x * (c + g), y * (c + g)), Size(c, c), CornerRadius(14.dp.toPx()),
                        style = Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 7f))),
                    )
                }
            }
            Box(Modifier.size(w, h)) { LivePreview(kind, span, w, h) }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
            if (sizes.size > 1) ButtonHint("L1", "", Palette.Muted)
            for (s in sizes) SizeShape(s, s == span) { pick(s) }
            if (sizes.size > 1) ButtonHint("R1", "", Palette.Muted)
        }
        Spacer(Modifier.height(12.dp))
        Text(kind.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            if (!kind.available()) kind.needs ?: Tx.s(R.string.grid_spot_widget_unavailable) else kind.blurb,
            style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
    }
}

/** One size as a little shape of cells drawn to scale; the one chosen filled with the accent. */
@Composable
private fun SizeShape(span: GridSpan, on: Boolean, onClick: () -> Unit) {
    val cell = 13.dp
    val gap = 3.dp
    val accent = Palette.Mint
    val muted = Palette.Muted
    Box(
        Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick)
            .background(if (on) accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
            .border(1.5.dp, if (on) accent else muted.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(cell * 2 + gap, cell * 2 + gap)) {
            val c = cell.toPx()
            val g = gap.toPx()
            val sw = c * span.w + g * (span.w - 1)
            val sh = c * span.h + g * (span.h - 1)
            val ox = (size.width - sw) / 2f
            val oy = (size.height - sh) / 2f
            drawRoundRect(if (on) accent else muted.copy(alpha = 0.6f), Offset(ox, oy), Size(sw, sh), CornerRadius(4.dp.toPx()))
        }
    }
}

/** A widget in the gallery: drawn live at the size it would be added in, its name under it. */
@Composable
private fun WidgetCard(kind: WidgetKind, span: GridSpan, ok: Boolean, modifier: Modifier, onFocus: () -> Unit, onClick: () -> Unit) {
    FocusCard(modifier.height(150.dp).fillMaxWidth(), glow = Palette.Mint, shape = RoundedCornerShape(20.dp), onFocus = onFocus, onClick = onClick) { _ ->
        Column(Modifier.fillMaxSize().padding(10.dp).graphicsLayer { alpha = if (ok) 1f else 0.5f }, horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                LivePreview(kind, span, maxWidth, maxHeight)
            }
            Spacer(Modifier.height(6.dp))
            Text(kind.name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
