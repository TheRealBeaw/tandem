package io.github.zahakj.tandem.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Look
import io.github.zahakj.tandem.data.PackParts
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Theme packs: every installed pack (Tandem's own and Cocoon ones) with a live preview, its author and what
 * it brings. A opens a pack: use it, lend its icons to another theme, switch its parts on and off, or remove it.
 * The first rows import a pack from a folder or a .zip with the system file picker.
 */
@Composable
fun ThemePacksScreen() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val route = Route.ThemePacks.key
    val look = Store.allSettings.look
    val packs = ThemePacks.packs
    var busy by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<String?>(null) }
    var focused by remember { mutableStateOf<String?>(FocusMemory.get(route)) }

    fun imported(result: PackImport.Result) {
        busy = false
        when (result) {
            is PackImport.Result.Done -> {
                scope.launch {
                    ThemePacks.refresh(force = true)
                    val id = "pack:${result.dir.name}"
                    FocusMemory.remember(route, id)
                    Nav.focusTick++
                    Toasts.show(Tx.s(R.string.look_packs_added, result.name))
                }
            }
            is PackImport.Result.Failed -> { Toasts.show(result.reason); Sounds.error() }
        }
    }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        Toasts.show(Tx.s(R.string.look_packs_importing))
        scope.launch { imported(withContext(Dispatchers.IO) { PackImport.fromTree(ctx, uri) }) }
    }
    val pickZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        Toasts.show(Tx.s(R.string.look_packs_importing))
        scope.launch { imported(withContext(Dispatchers.IO) { PackImport.fromZip(ctx, uri) }) }
    }

    val actions = listOf("import:folder", "import:zip", "reload")
    val keys = actions + packs.map { it.id }
    val target = rememberFocusTarget(route, keys)
    val grid = rememberLazyGridState()
    // The three ways to add packs share the first line of the grid; each pack has a place of its own after them.
    KeepInView(grid, keys.indexOf(target).let { if (it < actions.size) 0 else it - actions.size + 2 })
    LaunchedEffect(Unit) { ThemePacks.refresh() }

    Row(Modifier.fillMaxSize().padding(start = 14.dp, end = 22.dp)) {
        LazyVerticalGrid(
            GridCells.Fixed(2),
            Modifier.weight(1.3f).fillMaxHeight().fadingEdges(grid),
            state = grid,
            contentPadding = PaddingValues(start = FocusRoomSide, end = FocusRoomSide, top = FocusRoom, bottom = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "add", span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth().focusRow(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionTile(
                        Tx.s(R.string.look_packs_import_folder), Tx.s(R.string.look_packs_import_folder_detail), Glyph.Folder, Palette.Mint,
                        "import:folder", target, route, { focused = it },
                    ) {
                        if (!busy) runCatching { pickFolder.launch(null) }.onFailure { Toasts.show(Tx.s(R.string.look_packs_no_picker)) }
                    }
                    ActionTile(
                        Tx.s(R.string.look_packs_import_zip), Tx.s(R.string.look_packs_import_zip_detail), Glyph.Download, Palette.Sky,
                        "import:zip", target, route, { focused = it },
                    ) {
                        if (!busy) runCatching { pickZip.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }
                            .onFailure { Toasts.show(Tx.s(R.string.look_packs_no_picker)) }
                    }
                    ActionTile(
                        Tx.s(R.string.look_packs_reload), Tx.s(R.string.look_packs_reload_detail), Glyph.Refresh, Palette.Butter,
                        "reload", target, route, { focused = it },
                    ) {
                        scope.launch {
                            ThemePacks.refresh(force = true)
                            val n = ThemePacks.packs.size
                            Toasts.show(if (n == 0) Tx.s(R.string.look_packs_found_none) else Tx.p(R.plurals.look_packs_found, n))
                        }
                    }
                }
            }
            item(key = "h:installed", span = { GridItemSpan(maxLineSpan) }) {
                SettingsHeader(if (packs.isEmpty()) Tx.s(R.string.look_packs_none_yet) else Tx.p(R.plurals.look_packs_installed_heading, packs.size))
            }
            if (packs.isEmpty()) item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    Tx.s(R.string.look_packs_empty),
                    Modifier.padding(horizontal = 8.dp, vertical = 6.dp), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                )
            }
            items(packs, key = { it.id }) { p ->
                PackCard(p, look, Modifier.takesFocus(route, p.id, p.id == target), onFocus = {
                    FocusMemory.remember(route, p.id); focused = p.id
                    Selection.current = Selected.Setting(p.name, p.format.label, p.description.ifBlank { p.contents }, p.spec.accent)
                }) { open = p.id }
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.weight(0.8f).fillMaxHeight().padding(top = FocusRoom, bottom = 22.dp).clip(RoundedCornerShape(24.dp))
                .background(Palette.Card.copy(alpha = 0.72f)).padding(18.dp),
        ) {
            val p = ThemePacks.byId(focused)
            if (p != null) PackDetails(p, look) else PacksHelp()
        }
    }

    PackMenu(open?.let { ThemePacks.byId(it) }, onClose = { open = null; Nav.focusTick++ })
}

/** A way to add packs: an icon over two short lines, a third of the grid's width. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.ActionTile(
    label: String, detail: String, icon: Glyph, color: androidx.compose.ui.graphics.Color, key: String, target: String?, route: String,
    onFocus: (String?) -> Unit, onClick: () -> Unit,
) {
    FocusCard(
        Modifier.weight(1f).height(68.dp).takesFocus(route, key, key == target), glow = color, shape = RoundedCornerShape(16.dp),
        onFocus = { FocusMemory.remember(route, key); onFocus(null) }, onClick = onClick,
    ) {
        Row(Modifier.fillMaxSize().background(color.copy(alpha = 0.08f)).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            GlyphChip(icon, color, size = 36.dp, round = true)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                ShrinkText(label, MaterialTheme.typography.titleSmall, Modifier.fillMaxWidth(), maxLines = 1, minScale = 0.75f)
                Text(detail, style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 2)
            }
        }
    }
}

/** A pack as a card: its live miniature on top, then its name and who made it; the pack in use is marked on the picture. */
@Composable
private fun PackCard(p: ThemePack, look: Look, focus: Modifier, onFocus: () -> Unit, onClick: () -> Unit) {
    val spec = Themes.withParts(p.spec, look)
    FocusCard(Modifier.fillMaxWidth().then(focus), glow = spec.accent, shape = RoundedCornerShape(18.dp), onFocus = onFocus, onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(8.dp)) {
            Box {
                ThemeMiniature(spec, p, Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)), tile = 26.dp)
                val mark = when {
                    look.theme == p.id -> Tx.s(R.string.look_in_use)
                    look.iconPack == p.id -> Tx.s(R.string.look_packs_its_icons)
                    else -> null
                }
                if (mark != null) Pill(mark, spec.accent, Modifier.align(Alignment.TopEnd).padding(6.dp).darkChip())
            }
            Spacer(Modifier.height(8.dp))
            // Two lines kept for the name on every card, so the cards of a line stay the same height.
            Text(p.name, Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.titleSmall, minLines = 2, maxLines = 2)
            ShrinkText(
                listOfNotNull(p.author.ifBlank { null }?.let { Tx.s(R.string.look_packs_by, it) }, p.format.label).joinParts(),
                MaterialTheme.typography.labelMedium, Modifier.fillMaxWidth().padding(horizontal = 4.dp), maxLines = 1, minScale = 0.75f, color = Palette.Muted,
            )
        }
    }
}

/** The side panel for the highlighted pack: a big live preview, who made it and what it brings. */
@Composable
private fun PackDetails(p: ThemePack, look: Look) {
    val spec = Themes.withParts(p.spec, look)
    Column(Modifier.fillMaxSize()) {
        ThemeMiniature(spec, p, Modifier.fillMaxWidth().aspectRatio(1.7f).clip(RoundedCornerShape(16.dp)), moving = true, tile = 52.dp)
        Spacer(Modifier.height(12.dp))
        Text(p.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (p.author.isNotBlank()) Text(
            if (p.version.isNotBlank()) Tx.s(R.string.look_packs_by_version, p.author, p.version) else Tx.s(R.string.look_packs_by, p.author),
            style = MaterialTheme.typography.titleSmall, color = spec.accent, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        val scroll = rememberScrollState()
        Column(Modifier.weight(1f).fadingEdges(scroll).verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (p.description.isNotBlank()) Text(p.description.replace("\r", ""), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
            Text(p.contents.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium)
            if (p.credits.isNotEmpty()) Text(Tx.s(R.string.look_pack_art, Tx.list(p.creditLines())), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
            Text(
                if (p.removable) Tx.s(R.string.look_packs_stored, p.dir.name) else Tx.s(R.string.look_packs_stored_cocoon, p.dir.name),
                style = MaterialTheme.typography.labelMedium, color = Palette.Muted,
            )
        }
    }
}

@Composable
private fun PacksHelp() {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Pip(72.dp, mood = 1)
        Spacer(Modifier.height(12.dp))
        Text(Tx.s(R.string.look_gallery_packs), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            Tx.s(R.string.look_packs_help),
            style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
        )
    }
}

private fun editLook(change: (Look) -> Look) = Store.updateSettings { it.copy(look = change(it.look)) }

private fun setPart(id: String, change: (PackParts) -> PackParts) = editLook { l ->
    val now = change(l.packParts[id] ?: PackParts())
    l.copy(packParts = if (now == PackParts()) l.packParts - id else l.packParts + (id to now))
}

/** A on a pack: use it, lend its icons, choose its parts, remove it. */
@Composable
private fun PackMenu(pack: ThemePack?, onClose: () -> Unit) {
    val shown = rememberLatest(pack)
    OverlayPanel(pack != null, onClose = onClose) {
        val p = shown ?: return@OverlayPanel
        val look = Store.settings.look
        val parts = ThemePacks.parts(p.id)
        val routeKey = "packmenu"
        val inUse = look.theme == p.id
        val hasArt = !p.art.isEmpty
        val keys = listOfNotNull(
            "use", "icons".takeIf { hasArt && !inUse }, "colors", "wallpaper".takeIf { p.hasWallpaper },
            "icon".takeIf { p.art.iconCount > 0 || p.art.collectionCount > 0 }, "heroes".takeIf { p.art.heroCount > 0 },
            "frames".takeIf { p.art.overlayCount > 0 }, "music".takeIf { p.music.isNotEmpty() }, "sounds".takeIf { p.sounds != null },
            "remove".takeIf { p.removable },
        )
        val target = rememberFocusTarget(routeKey, keys)
        val scroll = rememberScrollState()
        Column(
            Modifier.width(440.dp).background(Palette.Card, RoundedCornerShape(24.dp)).padding(18.dp),
        ) {
            Text(p.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(p.author.ifBlank { null }?.let { Tx.s(R.string.look_packs_by, it) }, p.format.label).joinParts(),
                style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.weight(1f, fill = false).heightIn(max = 360.dp).fadingEdges(scroll).verticalScroll(scroll).padding(vertical = 10.dp, horizontal = FocusRoomSide),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MenuRow(Tx.s(if (inUse) R.string.look_in_use else R.string.look_packs_use), null, "use", routeKey, target, Palette.Mint) {
                    if (!inUse) {
                        applyTheme(p.id)
                        Toasts.show(if (p.author.isNotBlank()) Tx.s(R.string.look_pack_credit, p.name, p.author) else p.name)
                    }
                    onClose()
                }
                if ("icons" in keys) {
                    val lent = look.iconPack == p.id
                    MenuRow(Tx.s(if (lent) R.string.look_packs_icons_stop else R.string.look_packs_icons_lend), null, "icons", routeKey, target, Palette.Sky) {
                        editLook { it.copy(iconPack = if (lent) "auto" else p.id) }
                        onClose()
                    }
                }
                // What the pack brings, each part a chip with a tick: all of them in sight, two to a line.
                Text(Tx.s(R.string.look_packs_brings), Modifier.padding(start = 6.dp, top = 4.dp), style = MaterialTheme.typography.labelLarge, color = Palette.Muted)
                val chips = listOfNotNull(
                    Triple("colors", Tx.s(R.string.look_packs_part_colours), parts.colors) to { setPart(p.id) { it.copy(colors = !it.colors) } },
                    (Triple("wallpaper", Tx.s(R.string.look_packs_part_wallpaper), parts.wallpaper) to { setPart(p.id) { it.copy(wallpaper = !it.wallpaper) } }).takeIf { "wallpaper" in keys },
                    (Triple("icon", Tx.s(R.string.look_packs_part_icons), parts.icons) to { setPart(p.id) { it.copy(icons = !it.icons) } }).takeIf { "icon" in keys },
                    (Triple("heroes", Tx.s(R.string.look_packs_part_heroes), parts.heroes) to { setPart(p.id) { it.copy(heroes = !it.heroes) } }).takeIf { "heroes" in keys },
                    (Triple("frames", Tx.s(R.string.look_packs_part_frames), parts.frames) to { setPart(p.id) { it.copy(frames = !it.frames) } }).takeIf { "frames" in keys },
                    (Triple("music", Tx.p(R.plurals.look_packs_part_music, p.music.size), parts.music) to { setPart(p.id) { it.copy(music = !it.music) }; Music.refresh() }).takeIf { "music" in keys },
                    (Triple("sounds", Tx.s(R.string.look_packs_part_sounds), parts.sounds) to { setPart(p.id) { it.copy(sounds = !it.sounds) }; Sounds.refreshFiles(); Sounds.select() }).takeIf { "sounds" in keys },
                )
                chips.chunked(2).forEach { line ->
                    Row(Modifier.fillMaxWidth().focusRow(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        line.forEach { (c, toggle) ->
                            val (k, label, on) = c
                            TickChip(label, on, Palette.Lavender, Modifier.weight(1f).takesFocus(routeKey, k, target == k)) { toggle() }
                        }
                        if (line.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if ("remove" in keys) MenuRow(Tx.s(R.string.look_packs_remove), null, "remove", routeKey, target, Palette.Peach) {
                    onClose()
                    Confirm.hold(Tx.s(R.string.look_packs_remove_ask, p.name), Tx.s(R.string.look_packs_remove_ask_body, p.dir.name), Tx.s(R.string.look_packs_remove_do)) {
                        if (PackImport.remove(p)) {
                            editLook { l ->
                                l.copy(
                                    theme = if (l.theme == p.id) "pastel-night" else l.theme,
                                    iconPack = if (l.iconPack == p.id) "auto" else l.iconPack,
                                    packParts = l.packParts - p.id,
                                )
                            }
                            ThemePacks.reload()
                            Toasts.show(Tx.s(R.string.look_packs_removed, p.name))
                        } else Toasts.show(Tx.s(R.string.look_packs_remove_failed))
                    }
                }
            }
        }
    }
}
