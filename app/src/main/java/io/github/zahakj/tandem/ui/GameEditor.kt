package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.Privacy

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Buttons
import io.github.zahakj.tandem.FileChecks
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Candidate
import io.github.zahakj.tandem.data.Gallery
import io.github.zahakj.tandem.data.GameMeta
import io.github.zahakj.tandem.data.MediaKind
import io.github.zahakj.tandem.data.MetaField
import io.github.zahakj.tandem.data.Scraper
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * One game's edit screen (GameEdit.kt), its artwork chooser, and the "clear downloaded media" confirmation.
 */
object GameEditor {
    /** The game whose edit screen is open (Y › Edit…), or null. */
    var editing by mutableStateOf<Game?>(null)
        private set
    /** The home-grid tile it was opened from (Y › Edit on the icon grid), for the tile's own rows; null elsewhere. */
    var tile by mutableStateOf<TileMenuTarget?>(null)
        private set
    /** The section shown, L1 / R1 stepping between them. */
    var section by mutableStateOf(GameEditSection.Art)
    /** A page shown in place of the section's rows ("slot:Box", "status", "logofit", "manual", "ra", "app"), or null. */
    var page by mutableStateOf<String?>(null)
    /** The highlighted row's id, for X (lock) and Pip's face. */
    internal var focusedRow by mutableStateOf<String?>(null)

    var artFor by mutableStateOf<Game?>(null)
        private set
    /** The kind the artwork chooser opens on. */
    var artKind by mutableStateOf(MediaKind.Box)
        private set
    var clearing by mutableStateOf<Pair<Int, Long>?>(null)
        private set
    /** Bumped after media is cleared, so sizes shown elsewhere refresh. */
    var clearCount by mutableIntStateOf(0)

    val isOpen get() = editing != null || artFor != null || clearing != null

    fun routeOf(g: Game, s: GameEditSection) = "gedit:${g.key}:${s.name}"

    /**
     * Opens [g]'s edit screen, always on Art: Find art highlighted while it lacks box art, a hero or a logo (a game
     * just added), else its box art. [from] is the home-grid tile it was opened from.
     */
    fun edit(g: Game, from: TileMenuTarget? = null) {
        artFor = null; page = null; focusedRow = null
        ActionMenu.choosing = null
        IconGrid.choosingFolder = false; IconGrid.folderPage = null
        tile = from
        val present = quickArt(g)
        section = GameEditSection.Art
        for (s in GameEditSection.entries) FocusMemory.forget(routeOf(g, s) + ":section")
        FocusMemory.remember(routeOf(g, GameEditSection.Art) + ":section", GameEditPlan.artFocus(present, searching(g)))
        editing = g
    }

    /** The artwork chooser for [g], on [kind]; over the edit screen when that is open (B goes back to it). */
    fun chooseArt(g: Game, kind: MediaKind = MediaKind.Box) {
        if (Privacy.isHidden(g)) { Toasts.show(Tx.s(R.string.library_edit_hidden_art)); return }
        artKind = kind; artFor = g
    }

    fun confirmClear(size: Pair<Int, Long>?) { FocusMemory.forget("clearmedia"); clearing = size ?: (0 to 0L) }

    /** Closes the chooser, back to the edit screen if it was opened from there. */
    fun closeChooser() {
        if (editing == null) { close(); return }
        Sounds.hushLanding()
        artFor = null
        Nav.focusTick++
    }

    fun close() {
        if (!isOpen) return
        editing = null; tile = null; page = null; artFor = null; clearing = null
        ActionMenu.choosing = null
        IconGrid.choosingFolder = false; IconGrid.folderPage = null
        FileChecks.clear()
        Nav.focusTick++
    }

    /** True while a scrape of [g] alone is under way (Find art). */
    fun searching(g: Game): Boolean {
        val r = Scraper.run ?: return false
        return !r.finished && (r.scope as? io.github.zahakj.tandem.data.ScrapeScope.One)?.key == g.key
    }

    /** Which of box art, hero and logo [g] has, from what is already known (a quick look, no picture decoded). */
    private fun quickArt(g: Game): Set<MediaKind> {
        val lib = Libraries.of(g) ?: return emptySet()
        return buildSet {
            if (lib.box(g) != null) add(MediaKind.Box)
            if (lib.hero(g) != null) add(MediaKind.Hero)
            if (FileChecks.file(g.meta.logo) != null || lib.art.find(io.github.zahakj.tandem.ArtIndex.Kind.Logo, g) != null) add(MediaKind.Logo)
        }
    }
}

/** Rendered once in the app root, below the keyboard so text entry opens on top. */
@Composable
fun GameEditorOverlays() {
    GameEditHost()
    ArtChooserPanel()
    ClearMediaPanel()
}

// ---------------------------------------------------------------------------------------------------------------
// Edit details

/** A field to edit. Its words are resource ids, read when shown (FIELDS lives as long as the app). */
internal class Field(
    val id: String,
    @androidx.annotation.StringRes private val labelRes: Int,
    val show: (GameMeta, Game) -> String?,
    @androidx.annotation.StringRes private val promptRes: Int,
    val initial: (GameMeta, Game) -> String,
    /** Applies typed text; null text means "cleared". Returns null when the text isn't valid. */
    val apply: (GameMeta, String?) -> GameMeta?,
) {
    val label: String get() = Tx.s(labelRes)
    val prompt: String get() = Tx.s(promptRes)
}

internal val FIELDS = listOf(
    Field(MetaField.TITLE, R.string.library_edit_title_field, { m, g -> m.title ?: g.fileTitle }, R.string.library_edit_title_field, { _, g -> g.title }, { m, v -> m.copy(title = v) }),
    Field(MetaField.YEAR, R.string.library_edit_year, { m, _ -> m.year?.toString() }, R.string.library_edit_year_ask, { m, _ -> m.year?.toString().orEmpty() }) { m, v ->
        if (v == null) m.copy(year = null) else v.toIntOrNull()?.takeIf { it in 1950..2100 }?.let { m.copy(year = it) }
    },
    Field(MetaField.GENRES, R.string.library_edit_genres, { m, _ -> Tx.list(m.genres).ifEmpty { null } }, R.string.library_edit_genres_ask, { m, _ -> m.genres.joinToString(", ") }) { m, v ->
        m.copy(genres = v?.split(',', ';')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty())
    },
    Field(MetaField.DEVELOPER, R.string.library_edit_developer, { m, _ -> m.developer }, R.string.library_edit_developer, { m, _ -> m.developer.orEmpty() }, { m, v -> m.copy(developer = v) }),
    Field(MetaField.PUBLISHER, R.string.library_edit_publisher, { m, _ -> m.publisher }, R.string.library_edit_publisher, { m, _ -> m.publisher.orEmpty() }, { m, v -> m.copy(publisher = v) }),
    Field(MetaField.PLAYERS, R.string.library_edit_players, { m, _ -> m.players }, R.string.library_edit_players_ask, { m, _ -> m.players.orEmpty() }, { m, v -> m.copy(players = v) }),
    Field(MetaField.RATING, R.string.library_gedit_rating, { m, _ -> m.rating?.let { "★ " + String.format(Lang.locale, "%.1f", it * 5) } }, R.string.library_gedit_rating_ask,
        { m, _ -> m.rating?.let { String.format(java.util.Locale.ROOT, "%.1f", it * 5) }.orEmpty() }) { m, v ->
        if (v == null) m.copy(rating = null)
        else v.replace(',', '.').removeSuffix("/5").trim().toFloatOrNull()?.takeIf { it in 0f..5f }?.let { m.copy(rating = it / 5f) }
    },
    Field(MetaField.DESCRIPTION, R.string.library_edit_description, { m, _ -> m.description }, R.string.library_edit_description, { m, _ -> m.description.orEmpty() }, { m, v -> m.copy(description = v) }),
)

/** A kind of art on the chooser's tabs, short ("Hero", not "Hero / fanart"). */
private fun chooserLabel(k: MediaKind): String = if (k == MediaKind.Hero) Tx.s(R.string.scrape_tile_hero) else k.label

// ---------------------------------------------------------------------------------------------------------------
// Choose artwork

private val CHOOSER_KINDS = listOf(MediaKind.Box, MediaKind.Hero, MediaKind.Logo)

/** Box art is shown whole, not cropped to the tile, when the player keeps cover proportions. */
private fun wholeBox(kind: MediaKind) = kind == MediaKind.Box && Store.settings.keepCoverRatio

private fun aspect(kind: MediaKind) = when (kind) { MediaKind.Hero -> 16f / 9f; MediaKind.Logo -> 2f; else -> 1f }

@Composable
private fun ArtChooserPanel() {
    val game = GameEditor.artFor
    val shown = rememberLatest(game)
    var kind by remember(game) { mutableStateOf(GameEditor.artKind.takeIf { it in CHOOSER_KINDS } ?: MediaKind.Box) }
    var gallery by remember(game) { mutableStateOf<Gallery?>(null) }
    var saving by remember(game) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current

    // Network only now: the user asked for art for this game.
    LaunchedEffect(game) { if (game != null) gallery = Scraper.gallery(game, FindArt.names[game.key]) }
    LaunchedEffect(game) {
        if (game == null) return@LaunchedEffect
        Buttons.events.collect { b ->
            val i = CHOOSER_KINDS.indexOf(kind)
            when (b) {
                Button.L1 -> kind = CHOOSER_KINDS[(i + CHOOSER_KINDS.size - 1) % CHOOSER_KINDS.size]
                Button.R1 -> kind = CHOOSER_KINDS[(i + 1) % CHOOSER_KINDS.size]
                else -> Unit
            }
        }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val g = GameEditor.artFor ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        val k = kind
        saving = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openInputStream(uri)?.use { input ->
                        val bytes = input.readBytes()
                        bytes.size <= 40 shl 20 && Scraper.useLocal(g, k, bytes)
                    } ?: false
                }.getOrDefault(false)
            }
            saving = false
            Toasts.show(if (ok) Tx.s(R.string.library_art_from_picture, k.label) else Tx.s(R.string.library_art_bad_picture))
        }
    }

    OverlayPanel(game != null, onClose = { GameEditor.closeChooser() }) {
        val g = shown ?: return@OverlayPanel
        val routeKey = "art:${g.key}:${kind.name}"
        val lib = Libraries.of(g)
        val current: File? = when (kind) {
            MediaKind.Box -> lib?.box(g)
            MediaKind.Hero -> lib?.hero(g)
            else -> lib?.logo(g)
        }
        val locked = kind.field in g.meta.lockedFields
        Column(Modifier.fillMaxSize().background(Palette.Card, RoundedCornerShape(26.dp)).padding(top = 14.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.height(52.dp).aspectRatio(aspect(kind)).clip(RoundedCornerShape(10.dp)).background(Palette.NightDeep),
                    contentAlignment = Alignment.Center,
                ) {
                    if (current != null) AsyncImage(Images.fresh(current), null, Modifier.fillMaxSize(), contentScale = if (kind == MediaKind.Logo || wholeBox(kind)) ContentScale.Fit else ContentScale.Crop)
                    else Text(Tx.s(R.string.library_art_none), style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(Tx.s(R.string.library_art_title), style = MaterialTheme.typography.titleLarge)
                    Text(if (locked) Tx.s(R.string.library_art_locked, g.title) else g.title, style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (saving) Pill(Tx.s(R.string.library_art_saving), Palette.Butter, Modifier.padding(end = 10.dp))
                ButtonHint("L1", "", Palette.Lavender)
                Spacer(Modifier.width(6.dp))
                CHOOSER_KINDS.forEach { k ->
                    val on = k == kind
                    FocusCard(
                        Modifier.padding(horizontal = 4.dp).height(34.dp), glow = Palette.Lavender, shape = RoundedCornerShape(17.dp),
                        onClick = { kind = k },
                    ) {
                        Box(Modifier.fillMaxHeight().background(if (on) Palette.Lavender else Palette.CardHigh).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text(chooserLabel(k), style = MaterialTheme.typography.titleSmall, color = if (on) Palette.NightDeep else Palette.Text)
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                ButtonHint("R1", "", Palette.Lavender)
            }
            val gal = gallery
            val candidates = gal?.byKind?.get(kind).orEmpty()
            val minSize = when (kind) { MediaKind.Hero -> 200.dp; MediaKind.Logo -> 170.dp; else -> 112.dp }
            val tiles = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
            LazyVerticalGrid(
                GridCells.Adaptive(minSize),
                Modifier.weight(1f).fillMaxWidth().fadingEdges(tiles),
                state = tiles,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = FocusRoom),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "device:${kind.name}") {
                    ActionTile("＋", Tx.s(R.string.library_art_from_device), kind, Palette.Mint, Modifier.remembersFocus(routeKey, "device", true)) {
                        if (!saving) pick.launch("image/*")
                    }
                }
                if (locked) item(key = "auto:${kind.name}") {
                    // Tandem chooses again (Pip's mark, as wherever Tandem picks for you).
                    ActionTile("", Tx.s(R.string.library_art_automatic), kind, Palette.Mint, Modifier.remembersFocus(routeKey, "auto", false), glyph = Glyph.Pip) {
                        Scraper.resetArt(g, kind)
                        Toasts.show(Tx.s(R.string.library_art_automatic_again, kind.label))
                    }
                }
                items(candidates, key = { "${kind.name}:${it.url}" }) { c ->
                    // Every tile is on the route, so the device tile scrolling back in leaves the focus where it is
                    // (FocusMemory.movedOn).
                    CandidateTile(c, Modifier.remembersFocus(routeKey, c.url, false)) {
                        if (saving) return@CandidateTile
                        saving = true
                        scope.launch {
                            val ok = Scraper.use(g, c)
                            saving = false
                            Toasts.show(if (ok) Tx.s(R.string.library_art_updated, c.kind.label) else Tx.s(R.string.library_art_download_failed))
                        }
                    }
                }
            }
            // Loading, empty and error states sit under the grid's action tiles.
            Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)) {
                when {
                    gal == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Pip(30.dp, mood = 1)
                        Spacer(Modifier.width(8.dp))
                        Text(Tx.s(R.string.library_art_looking), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
                    }
                    candidates.isEmpty() -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Pip(30.dp, mood = 2)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            gal.notes.firstOrNull()?.let { Tx.s(R.string.library_art_nothing_note, it) } ?: Tx.s(R.string.library_art_nothing),
                            style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, maxLines = 2,
                        )
                    }
                    else -> Text(
                        Tx.s(R.string.library_art_found_line, Tx.p(R.plurals.library_art_found, candidates.size) + (gal.notes.takeIf { it.isNotEmpty() }?.joinToString(prefix = " · ") ?: "")),
                        style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionTile(symbol: String, label: String, kind: MediaKind, color: androidx.compose.ui.graphics.Color, modifier: Modifier, glyph: Glyph? = null, onClick: () -> Unit) {
    FocusCard(modifier.aspectRatio(aspect(kind)), glow = color, shape = RoundedCornerShape(16.dp), onClick = onClick) {
        Column(
            Modifier.fillMaxSize().background(Brush.linearGradient(listOf(color.copy(alpha = 0.35f), Palette.CardHigh))).padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
        ) {
            if (glyph != null) GlyphIcon(glyph, color, Modifier.size(28.dp)) else Text(symbol, style = MaterialTheme.typography.headlineSmall, color = color)
            Text(label, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

@Composable
private fun CandidateTile(c: Candidate, modifier: Modifier, onClick: () -> Unit) {
    FocusCard(modifier.aspectRatio(aspect(c.kind)), glow = Palette.Sky, shape = RoundedCornerShape(16.dp), onClick = onClick) {
        Box(Modifier.fillMaxSize().background(Palette.NightDeep)) {
            AsyncImage(
                c.thumb, null, Modifier.fillMaxSize().padding(if (c.kind == MediaKind.Logo) 8.dp else 0.dp),
                contentScale = if ((c.kind == MediaKind.Box && !wholeBox(c.kind)) || c.kind == MediaKind.Hero) ContentScale.Crop else ContentScale.Fit,
            )
            // A fade into black behind the text, which a shadow alone can't keep readable over a bright, busy cover.
            val label = MaterialTheme.typography.labelSmall
            Text(
                listOf(c.source, c.note).filter { it.isNotBlank() }.joinParts(),
                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.85f))))
                    .padding(start = 7.dp, end = 7.dp, top = 16.dp, bottom = 5.dp),
                style = label.copy(
                    lineHeight = label.lineHeight * 0.75f,
                    shadow = androidx.compose.ui.graphics.Shadow(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.geometry.Offset(0f, 1.5f), 6f),
                ),
                color = androidx.compose.ui.graphics.Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------
// Clear downloaded media

@Composable
private fun ClearMediaPanel() {
    val info = GameEditor.clearing
    val shown = rememberLatest(info)
    var busy by remember(info) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    OverlayPanel(info != null, onClose = { if (!busy) GameEditor.close() }) {
        val (n, bytes) = shown ?: return@OverlayPanel
        Column(
            Modifier.width(470.dp).background(Palette.Card, RoundedCornerShape(26.dp)).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Pip(64.dp, mood = 2)
            Text(Tx.s(R.string.library_clear_title), style = MaterialTheme.typography.titleLarge)
            Text(
                Tx.p(R.plurals.library_clear_text, n, n, String.format(Lang.locale, "%.1f", bytes / 1048576.0)),
                style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PillButton(Tx.s(R.string.library_clear_keep), Palette.Mint, Modifier.remembersFocus("clearmedia", "keep", true)) { if (!busy) GameEditor.close() }
                HoldButton(Tx.s(if (busy) R.string.library_clear_clearing else R.string.library_clear_clear), Palette.Peach, Modifier.remembersFocus("clearmedia", "clear", false), hint = holdHint(Tx.s(R.string.library_clear_hold))) {
                    if (busy) return@HoldButton
                    busy = true
                    scope.launch {
                        val (count, freed) = withContext(Dispatchers.IO) { Scraper.clearDownloaded() }
                        busy = false
                        GameEditor.clearCount++
                        GameEditor.close()
                        Toasts.show(Tx.p(R.plurals.library_clear_done, count, count, String.format(Lang.locale, "%.1f", freed / 1048576.0)))
                    }
                }
            }
        }
    }
}
