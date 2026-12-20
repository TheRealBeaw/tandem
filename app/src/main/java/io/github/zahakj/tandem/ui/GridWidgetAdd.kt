package io.github.zahakj.tandem.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.GridSlots
import io.github.zahakj.tandem.data.GridSpan

/*
 * Add › Widgets (issue #68): every kind of widget Tandem has, each with the sizes it comes in, added straight onto the
 * icon grid. Reached from Start › New › Widget…, X on Add to home, an empty spot's New › Widget… and a tile's
 * Add a widget here, so no widget row is needed first.
 */

/** Where a widget picked in the add panel goes: [spot] when it came from an empty spot, else the first place it fits from [from]. */
internal object WidgetAdd {
    /** The slot a widget of [span] goes in on the home grid: [spot]'s, else the first free place from [from]. */
    fun slotFor(slots: List<String>, lanes: Int, ext: Map<String, GridSlots.Extent>, present: Set<String>, page: Int, span: GridSpan, vertical: Boolean, spot: Int?, from: Int): Int =
        spot ?: GridSlots.firstFit(slots, lanes, ext, from, GridSlots.extent(span, vertical), present, page)

    /** The sizes a kind is offered in here: every grid size it comes in, or one cell in a folder. */
    fun sizes(kind: WidgetKind, inFolder: Boolean): List<GridSpan> =
        if (inFolder) listOf(GridSpan.ONE).takeIf { GridWidgets.fitsFolder(kind) }.orEmpty() else GridWidgets.spans(kind)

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

/** The list of widget kinds with their sizes, for the add panel. [close] shuts the panel once one is added. */
@Composable
internal fun WidgetAddList(target: SlotTarget?, from: Int, close: () -> Unit) {
    val route = IconGrid.ADD_ROUTE + ":widgets"
    val inFolder = target?.folder != null
    val kinds = WidgetKinds.all
    val keys = remember(kinds, inFolder) {
        kinds.flatMap { k -> if (k === AppWidgetKind) listOf("w:${k.id}:pick") else WidgetAdd.sizes(k, inFolder).map { "w:${k.id}:${it.label}" } }
    }
    val wanted = remember(kinds, inFolder) {
        kinds.firstOrNull { it.available() && WidgetAdd.sizes(it, inFolder).isNotEmpty() }?.let { k -> "w:${k.id}:${GridWidgets.spanFor(k.defaultSize).takeIf { s -> s in WidgetAdd.sizes(k, inFolder) }?.label ?: "1×1"}" }
    }
    val target0 = rememberFocusTarget(route, keys) ?: wanted
    val state = rememberLazyListState()
    LazyColumn(
        Modifier.fillMaxSize().fadingEdges(state),
        state = state,
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = FocusRoom),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(kinds, key = { it.id }) { kind ->
            val ok = kind.available()
            val sizes = WidgetAdd.sizes(kind, inFolder)
            val android = kind === AppWidgetKind
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Palette.CardHigh.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 10.dp).graphicsLayer { alpha = if (ok) 1f else 0.55f },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(kind.accent.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
                    Text(kind.icon, style = MaterialTheme.typography.titleMedium, color = kind.accent, maxLines = 1)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(kind.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = when {
                        !ok -> kind.needs ?: Tx.s(R.string.grid_spot_widget_unavailable)
                        sizes.isEmpty() && !android -> Tx.s(R.string.grid_spot_widget_too_big)
                        else -> kind.blurb
                    }
                    Text(sub, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(10.dp))
                if (ok && android) {
                    val key = "w:${kind.id}:pick"
                    SizeChip("▸", key == target0, route, key) { // tx-ok: an arrow
                        close()
                        val routeHome = if (target?.folder == null) Route.Home.key else IconGrid.folderRoute(target.folder)
                        val h = homeShown()
                        AppWidgetUi.pick(
                            if (target?.folder == null) AppWidgetTarget.GridAt(routeHome, target?.index ?: h.firstFree(from))
                            else AppWidgetTarget.FolderAt(routeHome, target.folder, IconGrid.folderShown ?: return@SizeChip, target.index),
                        )
                    }
                } else if (ok) for (s in sizes) {
                    val key = "w:${kind.id}:${s.label}"
                    Spacer(Modifier.width(6.dp))
                    SizeChip(s.label, key == target0, route, key, usual = s == GridWidgets.spanFor(kind.defaultSize)) {
                        val made = WidgetAdd.add(kind, s, target, from)
                        if (made != null) {
                            FocusMemory.remember(if (target?.folder == null) Route.Home.key else IconGrid.folderRoute(target.folder), made)
                            close()
                        }
                    }
                }
            }
        }
    }
}

/** One size to add a widget at ("2×1"); the kind's usual size is drawn a little brighter. */
@Composable
private fun SizeChip(label: String, wanted: Boolean, route: String, key: String, usual: Boolean = false, onClick: () -> Unit) {
    FocusCard(
        Modifier.height(36.dp).takesFocus(route, key, wanted), glow = Palette.Mint, shape = RoundedCornerShape(50), lifts = false,
        onFocus = { FocusMemory.remember(route, key) }, onClick = onClick,
    ) {
        Text(
            label, Modifier.align(Alignment.Center).padding(horizontal = 14.dp),
            style = MaterialTheme.typography.labelLarge, color = if (usual) Palette.Mint else Palette.Text, maxLines = 1,
        )
    }
}
