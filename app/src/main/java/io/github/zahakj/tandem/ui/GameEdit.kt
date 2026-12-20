package io.github.zahakj.tandem.ui

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.drawBehind
import io.github.zahakj.tandem.data.ScrapeSource
import io.github.zahakj.tandem.data.systemIds
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.github.zahakj.tandem.ArtIndex
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.FileChecks
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.LaunchDisplay
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Launcher
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.HiddenFolders
import io.github.zahakj.tandem.Manuals
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.RetroAchievements
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.IconGridStore
import io.github.zahakj.tandem.data.LogoFit
import io.github.zahakj.tandem.data.MediaKind
import io.github.zahakj.tandem.data.MetaField
import io.github.zahakj.tandem.data.Scraper
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.data.SystemPrefs
import io.github.zahakj.tandem.data.playStatus
import io.github.zahakj.tandem.everPlayed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/*
 * A game's edit screen (Y › Edit…, and Edit on a game's home-grid tile): everything about one game in one place.
 * The game big on the left with Pip beside it and a small copy of the other screen under it; on the right, five
 * sections L1 / R1 step through: Art · Details · Play · Organize · Reset & delete (GameEditPlan). Art leads with
 * Find art (a scrape of this game alone, highlighted while a picture is missing) and the game's pictures as tiles,
 * each opening its own page: choose from what the sources have, pick one from the device, remove it. Every other
 * row is a lift row (LiftMenu.kt): a choice opens its options in place, a page slides in, B steps back one level.
 * Nothing here reads the disk while composing: the pictures are looked up off the main thread (gameArtFiles).
 */

/** The game's pictures as they are now: the file for each kind, which came from its details, and which are its own. */
internal class GameArtFiles(
    val files: Map<MediaKind, File>, val fromMeta: Set<MediaKind>, val locked: Set<MediaKind>,
    /** Downloads an older Tandem shrank to its smaller sizes (MediaKind.shrunkBefore), not your own: Find art gets them sharper. */
    val shrunk: Set<MediaKind> = emptySet(),
    /** What each screen shows for the game, and who chose it (ScreenArtPage.kt). */
    val showing: Showing = Showing.NONE,
) {
    val present: Set<MediaKind> get() = files.keys

    companion object {
        val EMPTY = GameArtFiles(emptyMap(), emptySet(), emptySet())
    }
}

/** Looks up [g]'s pictures. Reads the disk (and a logo's corners): call off the main thread. */
internal fun gameArtFiles(g: Game): GameArtFiles {
    val lib = Libraries.of(g)
    val m = g.meta
    val files = LinkedHashMap<MediaKind, File>()
    lib?.box(g)?.let { files[MediaKind.Box] = it }
    lib?.hero(g)?.let { files[MediaKind.Hero] = it }
    // The logo as it is, even one that isn't cut out (the other screen shows the name instead of such a logo).
    (FileChecks.file(m.logo) ?: lib?.art?.find(ArtIndex.Kind.Logo, g))?.let { files[MediaKind.Logo] = it }
    FileChecks.file(m.titleScreen)?.let { files[MediaKind.Title] = it }
    FileChecks.file(m.screenshot)?.let { files[MediaKind.Gameplay] = it }
    FileChecks.file(m.video)?.let { files[MediaKind.Video] = it }
    val fromMeta = GameEditPlan.SLOTS.filter { FileChecks.file(it.get(m)) != null }.toSet()
    val locked = GameEditPlan.SLOTS.filter { it.field in m.lockedFields }.toSet()
    val shrunk = (fromMeta - locked).filter { io.github.zahakj.tandem.data.Media.shrunk(g, it) }.toSet()
    return GameArtFiles(files, fromMeta, locked, shrunk, showingOf(g))
}

/** The rows of the home grid's tile edit screen that a game tile keeps here (tileMenuSpec), all in Organize. */
private val TILE_ROWS = setOf("folder", "also", "out", "remove", "sortfolder")

/** The detail fields Reset details clears (art, plays, favourites and status stay). */
private val DETAIL_FIELDS = setOf(
    MetaField.TITLE, MetaField.DESCRIPTION, MetaField.GENRES, MetaField.DEVELOPER, MetaField.PUBLISHER, MetaField.YEAR,
    MetaField.PLAYERS, MetaField.RATING,
)

/** A kind's name on its tile and page: short ("Hero", "Screenshot"). */
private fun slotLabel(k: MediaKind): String = Tx.s(
    when (k) {
        MediaKind.Box -> R.string.scrape_kind_box
        MediaKind.Hero -> R.string.scrape_tile_hero
        MediaKind.Logo -> R.string.scrape_kind_logo
        MediaKind.Title -> R.string.scrape_kind_title
        MediaKind.Gameplay -> R.string.library_gedit_kind_shot
        else -> R.string.library_gedit_kind_video
    },
)

private fun slotGlyph(k: MediaKind): Glyph = when (k) {
    MediaKind.Box -> Glyph.Box
    MediaKind.Hero -> Glyph.Layers
    MediaKind.Logo -> Glyph.Text
    MediaKind.Video -> Glyph.Play
    else -> Glyph.Image
}

private fun sectionColor(s: GameEditSection): Color = when (s) {
    GameEditSection.Art -> Palette.Mint
    GameEditSection.Details -> Palette.Sky
    GameEditSection.Play -> Palette.Lavender
    GameEditSection.Organize -> Palette.Butter
    GameEditSection.Danger -> Palette.Peach
}

private fun fieldGlyph(id: String): Glyph = when (id) {
    MetaField.TITLE -> Glyph.Pencil
    MetaField.YEAR -> Glyph.Calendar
    MetaField.GENRES -> Glyph.Tag
    MetaField.DEVELOPER -> Glyph.Person
    MetaField.PUBLISHER -> Glyph.Cartridge
    MetaField.PLAYERS -> Glyph.Gamepad
    MetaField.RATING -> Glyph.Star
    else -> Glyph.Text
}

/** Steps back one level: a choice's options, a page, the grid's folder page; from a section, closes the screen. */
private fun stepBack(gridPage: MenuPage?) {
    when {
        ActionMenu.choosing != null -> ActionMenu.choosing = null
        GameEditor.page != null -> { Sounds.hushLanding(); GameEditor.page = null; ScreenArtUi.hovered = null; ScreenArtUi.tandemHovered = false; Nav.focusTick++ }
        IconGrid.choosingFolder -> gridPage?.onBack?.invoke() ?: run { IconGrid.choosingFolder = false; IconGrid.folderPage = null }
        else -> GameEditor.close()
    }
}

/** The edit screen, composed in the app root with the artwork chooser over it (GameEditorOverlays). */
@Composable
fun GameEditHost() {
    val ctx = LocalContext.current
    val game = GameEditor.editing
    val shown = rememberLatest(game)
    val visible = game != null
    PanelGuard(visible)
    // The other screen keeps moving with the changes, as on a tile's edit screen.
    DisposableEffect(visible) {
        if (visible) Ambient.livePreview = true
        onDispose { if (visible) Ambient.livePreview = false }
    }
    val g = shown
    val meta = g?.meta
    // Also after Find art: a picture saved over one at the same path leaves the details as they were.
    val art by produceState(GameArtFiles.EMPTY, g?.key, meta, g?.let { FindArt.results[it.key] }, Libraries.all, ScreenArtUi.revision) {
        val gg = g ?: return@produceState
        value = withContext(Dispatchers.IO) { gameArtFiles(gg) }
    }
    val manualFound by produceState<File?>(null, g?.key, Manuals.version) {
        val gg = g ?: return@produceState
        value = withContext(Dispatchers.IO) { Manuals.foundFor(gg) }
    }
    val appLabel by produceState<String?>(null, meta?.companionApp) {
        value = meta?.companionApp?.let { p -> withContext(Dispatchers.IO) { RunningGames.appLabel(ctx, p) } }
    }
    // Gone (deleted, or its file moved away on a rescan): the screen closes on its own.
    LaunchedEffect(visible, g?.key, Libraries.all) { if (visible && g != null && Libraries.all != null && Libraries.byKey(g.key) == null) GameEditor.close() }

    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf(MediaKind.Box) }
    val pickArt = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val gg = GameEditor.editing ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        val k = pending
        saving = true
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openInputStream(uri)?.use { input ->
                        val bytes = input.readBytes()
                        bytes.size <= (if (k == MediaKind.Video) 200 shl 20 else 40 shl 20) && Scraper.useLocal(gg, k, bytes)
                    } ?: false
                }.getOrDefault(false)
            }
            saving = false
            Toasts.show(if (ok) Tx.s(R.string.library_art_from_picture, slotLabel(k)) else Tx.s(R.string.library_art_bad_picture))
        }
    }
    val pickManual = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val gg = GameEditor.editing ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        saving = true
        scope.launch {
            val file = withContext(Dispatchers.IO) { Manuals.adopt(ctx, gg, uri) }
            saving = false
            Toasts.show(if (file != null) Tx.s(R.string.library_manual_now, file.name, gg.title) else Tx.s(R.string.library_manual_bad_file))
        }
    }
    // A picture for a screen (its page's Add from a file): kept in Tandem's own folder, then shown on that screen.
    val pickYours = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val gg = GameEditor.editing ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        saving = true
        scope.launch {
            val option = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openInputStream(uri)?.use { input ->
                        val bytes = input.readBytes()
                        if (bytes.size > 40 shl 20) null else io.github.zahakj.tandem.data.Media.saveYours(gg, bytes)
                    }
                }.getOrNull()?.let { f -> io.github.zahakj.tandem.data.ScreenArt.options(gg).firstOrNull { it.file == f } }
            }
            saving = false
            ScreenArtUi.revision++
            val screen = ScreenArtUi.screenOf(GameEditor.page) ?: io.github.zahakj.tandem.data.ArtScreen.Top
            if (option == null) Toasts.show(Tx.s(R.string.library_art_bad_picture)) else {
                ScreenArtUi.use(gg, screen, option)
                // The highlight on the new picture, ticked on the screen.
                FocusMemory.remember(GameEditor.routeOf(gg, GameEditSection.Art) + ":page:" + ScreenArtUi.page(screen), "pic:" + option.file.path)
                Nav.focusTick++
            }
        }
    }
    val tools = remember {
        EditTools(
            pickArt = { k -> if (!saving) { pending = k; runCatching { pickArt.launch(if (k == MediaKind.Video) "video/*" else "image/*") } } },
            pickManual = { if (!saving) runCatching { pickManual.launch(Manuals.pickerTypes) }.onFailure { Toasts.show(Tx.s(R.string.library_manual_no_picker)) } },
            pickYours = { if (!saving) runCatching { pickYours.launch("image/*") } },
        )
    }

    // The home-grid tile it came from: its place in folders, its shape (tileMenuSpec and the tile edit screen's Look rows).
    val tile = GameEditor.tile
    val catalog = IconGrid.menuData?.first
    val item = tile?.let { catalog?.item(it.key) }
    val tileSpec = remember(tile, item, IconGridStore.config, IconGrid.choosingFolder, IconGrid.folderPage, Lang.revision.intValue) {
        if (tile == null || item == null || catalog == null) null else tileMenuSpec(tile, item, catalog, ctx)?.let { SmartFolders.extendMenu(it) }
    }
    val dual = remember { LaunchDisplay.secondary(ctx) != null } && !SystemPrefs.data.singleScreen
    val rows = if (g == null) emptyList() else editRows(ctx, g, art, tileSpec, item, dual, manualFound, appLabel)
    val sections = GameEditPlan.arrange(rows) { it.id }
    val gridPage = tileSpec?.page?.takeIf { IconGrid.choosingFolder }

    InterceptButtons(visible && GameEditor.artFor == null && EmulatorPicker.game == null && TextEntry.request == null && Confirm.request == null && DeleteGame.request == null && ArtSetup.sheet == null && !ArtSetup.wizard) { b ->
        when (b) {
            Button.L1, Button.R1 -> {
                val keys = sections.keys.toList()
                if (keys.size > 1) {
                    ActionMenu.choosing = null; GameEditor.page = null
                    if (IconGrid.choosingFolder) { IconGrid.choosingFolder = false; IconGrid.folderPage = null }
                    val by = if (b == Button.R1) 1 else -1
                    GameEditor.section = keys[Math.floorMod(keys.indexOf(GameEditor.section).coerceAtLeast(0) + by, keys.size)]
                    PipMind.look(by, 0)
                    Sounds.page()
                }
                true
            }
            // X on a field locks it (scrapes and imports leave it alone) or unlocks it.
            Button.X -> {
                val id = GameEditor.focusedRow?.takeIf { it.startsWith("f:") && GameEditor.section == GameEditSection.Details && GameEditor.page == null && ActionMenu.choosing == null }
                val gg = g
                if (id != null && gg != null) {
                    val f = id.removePrefix("f:")
                    val locked = f in gg.meta.lockedFields
                    Store.update(gg.key) { it.copy(lockedFields = if (locked) it.lockedFields - f else it.lockedFields + f) }
                    Sounds.toggle(!locked)
                    Toasts.show(Tx.s(if (locked) R.string.library_edit_unlocked else R.string.library_edit_locked))
                }
                true
            }
            Button.Y -> { GameEditor.close(); true }
            else -> false
        }
    }
    OverlayPanel(visible, onClose = { stepBack(gridPage) }) {
        val gg = shown ?: return@OverlayPanel
        Column(Modifier.fillMaxSize().background(Palette.Card, RoundedCornerShape(26.dp)).padding(top = 14.dp)) {
            EditHeader(gg, sections.keys.toList(), saving)
            Row(Modifier.fillMaxWidth().weight(1f).padding(start = 18.dp, end = 10.dp, bottom = 12.dp)) {
                EditPreview(gg, art, Modifier.width(216.dp).fillMaxHeight())
                Spacer(Modifier.width(14.dp))
                Box(Modifier.weight(1f).fillMaxHeight()) { SectionPane(gg, art, sections, gridPage, tools) }
            }
        }
    }
}

/**
 * The emulator row: the one [g] plays in and what it does there; A opens the emulator picker (EmulatorPicker.kt),
 * every player that can run it in a list. Null for an Android game. Shared with a game tile's Y card (IconGrid.kt),
 * which passes [quick] to show it only when there is a choice to make or something to say (a Switch 2 game).
 */
internal fun emulatorAction(g: Game, quick: Boolean = false): MenuAction? {
    if (g.platform.isApps) return null
    val options = EmulatorPicker.options(g)
    val switch2 = io.github.zahakj.tandem.NupFiles.isSwitch2(g)
    if (quick && options.size < 2 && !switch2) return null
    // A launch line of the game's own starts it instead (CustomLaunch.kt): the row says so.
    val custom = io.github.zahakj.tandem.CustomLaunch.specFor(g) != null
    val current = options.firstOrNull { it.chosen } ?: options.firstOrNull { it.isDefault }
    return MenuAction("emu", Tx.s(R.string.menus_game_emulator), Glyph.Gamepad, Palette.Sky,
        value = if (custom) Tx.s(R.string.menus_game_launch) else current?.name ?: Tx.s(R.string.menus_game_emulator_none),
        sub = if (custom) null else current?.let { EmulatorPicker.describe(it, g) },
        help = Tx.s(R.string.menus_game_emulator_help),
        art = if (custom) null else current?.app?.let { pkg -> { AppTileIcon(pkg, 30.dp) } },
    ) {
        // Opens even with no emulator installed: its last row, Other app…, plays the game in any app.
        EmulatorPicker.open(g)
    }
}

/**
 * The custom launch row (CustomLaunch.kt): Off, or the app the game's own am start line starts. A asks for the line
 * (the one there to edit); it is checked as it is saved, and an empty one plays in the emulator again. Null for an
 * Android game.
 */
internal fun customLaunchAction(g: Game): MenuAction? {
    if (g.platform.isApps) return null
    val line = g.meta.launch?.takeIf { it.isNotBlank() }
    val spec = io.github.zahakj.tandem.CustomLaunch.specFor(g)
    return MenuAction(
        "launch", Tx.s(R.string.menus_game_launch), Glyph.Link, Palette.Peach,
        value = if (line == null) onOff(false) else null,
        sub = line?.let { spec?.component ?: it },
        help = Tx.s(R.string.menus_game_launch_help),
        art = spec?.packageName?.takeIf { it != io.github.zahakj.tandem.LaunchSpec.ANY_APP }?.let { pkg -> { AppTileIcon(pkg, 30.dp) } },
    ) {
        TextEntry.ask(Tx.s(R.string.menus_game_launch_ask), line.orEmpty()) { typed ->
            val text = typed.trim()
            if (text.isEmpty()) {
                if (line != null) {
                    Store.update(g.key) { it.copy(launch = null) }
                    Toasts.show(Tx.s(R.string.menus_game_launch_cleared))
                }
                return@ask
            }
            when (val p = io.github.zahakj.tandem.CustomLaunch.parse(text, io.github.zahakj.tandem.BuildConfig.APPLICATION_ID)) {
                is io.github.zahakj.tandem.CustomLaunch.Parsed.Bad -> { Toasts.show(io.github.zahakj.tandem.CustomLaunch.explain(p)); Sounds.error() }
                is io.github.zahakj.tandem.CustomLaunch.Parsed.Ok -> {
                    Store.update(g.key) { it.copy(launch = text) }
                    Toasts.show(Tx.s(R.string.menus_game_launch_saved))
                }
            }
        }
    }
}

/** What the rows ask the host for: the system's pickers, which only a composable can start. */
private class EditTools(val pickArt: (MediaKind) -> Unit, val pickManual: () -> Unit, val pickYours: () -> Unit)

/**
 * Every row of the screen, unsorted (GameEditPlan.arrange sorts them): built while composing, from what is known,
 * reading nothing from the disk that isn't already looked up.
 */
private fun editRows(
    ctx: Context, g: Game, art: GameArtFiles, tileSpec: MenuSpec?, item: GridItem?, dual: Boolean,
    manualFound: File?, appLabel: String?,
): List<MenuAction> = buildList {
    val meta = g.meta
    val pageRoute = { p: String -> GameEditor.routeOf(g, GameEditor.section) + ":page:" + p }
    fun open(p: String) { FocusMemory.forget(pageRoute(p)); GameEditor.page = p }

    // --- Art (the Find art card and the tiles are drawn by the section itself)
    add(MenuAction(
        "results", Tx.s(R.string.library_gedit_results), Glyph.Search, Palette.Sky, sub = Tx.s(R.string.library_gedit_results_sub),
    ) { GameEditor.chooseArt(g) })
    val fit = (meta.logoFit ?: LogoFit()).tidy()
    if (MediaKind.Logo in art.present) add(MenuAction(
        "logofit", Tx.s(R.string.library_gedit_logo_fit), Glyph.Resize, Palette.Butter, sub = Tx.s(R.string.library_gedit_logo_fit_sub),
        value = if (fit.isDefault) null else Tx.s(R.string.common_percent, fit.scale),
    ) { open("logofit") })
    if (item != null) addAll(lookRows(item))

    // --- Details
    for (f in FIELDS) {
        val value = f.show(meta, g)
        val locked = f.id in meta.lockedFields
        add(MenuAction(
            "f:${f.id}", f.label, fieldGlyph(f.id), if (locked) Palette.Butter else Palette.Sky,
            value = if (locked) Tx.s(R.string.library_edit_locked_pill) else null,
            sub = value?.replace('\n', ' ') ?: Tx.s(R.string.library_edit_not_set),
            help = Tx.s(R.string.library_gedit_field_help),
        ) {
            TextEntry.ask(f.prompt, f.initial(meta, g)) { typed ->
                val text = typed.trim().ifEmpty { null }
                val updated = f.apply(Store.get(g.key), text)
                if (updated == null) {
                    Toasts.show(Tx.s(R.string.library_edit_invalid, f.label.lowercase(Lang.locale)))
                } else {
                    // Typing something locks it; clearing it hands the field back to scraping.
                    Store.update(g.key) { cur ->
                        (f.apply(cur, text) ?: cur).copy(lockedFields = if (text == null) cur.lockedFields - f.id else cur.lockedFields + f.id)
                    }
                    Toasts.show(Tx.s(if (text == null) R.string.library_edit_cleared else R.string.library_edit_saved, f.label))
                }
            }
        })
    }
    if (meta.lockedFields.isNotEmpty()) add(MenuAction(
        "unlock", Tx.s(R.string.library_edit_unlock_all), Glyph.Key, Palette.Lavender, value = Tx.p(R.plurals.library_edit_locked_count, meta.lockedFields.size),
    ) {
        Store.update(g.key) { it.copy(lockedFields = emptySet()) }
        Toasts.show(Tx.s(R.string.library_edit_everything_unlocked))
    })
    val chosenManual = FileChecks.file(meta.manual)
    add(MenuAction(
        "manualfile", Tx.s(R.string.library_manual_row), icon = TIcon.Book, color = Palette.Butter,
        sub = when {
            chosenManual != null -> Tx.s(R.string.library_manual_yours, Manuals.describe(chosenManual))
            meta.manual != null -> manualFound?.let { Tx.s(R.string.library_manual_gone_using, it.name) } ?: Tx.s(R.string.library_manual_gone)
            manualFound != null -> Tx.s(R.string.library_manual_found, Manuals.describe(manualFound))
            else -> Tx.s(R.string.library_manual_none, Manuals.shortPath(Manuals.folderFor(g.platform)))
        },
    ) { open("manual") })
    if (!g.platform.isApps) {
        val chosen = meta.raId
        val auto = HomeStore.ra.matches[g.key]
        val title = RetroAchievements.cachedProgress(g)?.title?.takeIf { it.isNotBlank() }
        add(MenuAction(
            "ramatch", Tx.s(R.string.library_ra_row), Glyph.Trophy, Palette.Butter,
            sub = when {
                chosen == 0 -> Tx.s(R.string.library_ra_none_chosen)
                chosen != null -> title?.let { Tx.s(R.string.library_ra_chosen_title, it, chosen) } ?: Tx.s(R.string.library_ra_chosen, chosen)
                auto == null -> Tx.s(R.string.library_ra_auto_unknown)
                auto == 0 -> Tx.s(R.string.library_ra_auto_none)
                else -> title?.let { Tx.s(R.string.library_ra_auto_title, it, auto) } ?: Tx.s(R.string.library_ra_auto, auto)
            },
        ) { open("ra") })
    }

    // --- Play
    val pn = io.github.zahakj.tandem.PeanutsNative
    emulatorAction(g)?.let(::add)
    customLaunchAction(g)?.let(::add)
    // Peanuts Native can build this Switch game to run natively (once, 5 to 40 minutes on the device).
    if (pn.buildable(g)) add(MenuAction("native", Tx.s(R.string.menus_game_native), Glyph.Bolt, Palette.Mint, help = Tx.s(R.string.menus_game_native_help)) {
        GameEditor.close(); pn.build(ctx, g)
    })
    pn.building?.takeIf { (name, _) -> name.equals(pn.of(g)?.name, ignoreCase = true) }?.let { (_, how) ->
        add(MenuAction("native-progress", Tx.s(R.string.menus_game_native_building), Glyph.Bolt, Palette.Mint, value = how) { pn.refresh(0) })
    }
    if (dual) {
        val bottom = LaunchDisplay.wantsBottom(g)
        val systemBottom = SystemPrefs.config(g.platform.id).bottomScreen
        fun setScreen(want: Boolean) = Store.update(g.key) { it.copy(screen = if (want == systemBottom) null else if (want) "bottom" else "top") }
        val systems = Tx.s(R.string.menus_game_screen_system)
        add(MenuAction("screen", Tx.s(R.string.menus_game_screen), Glyph.Screens, Palette.Butter, value = Tx.s(if (bottom) R.string.menus_game_screen_bottom else R.string.menus_game_screen_top),
            help = Tx.s(R.string.menus_game_screen_help), step = { setScreen(!bottom) },
            choices = listOf(
                MenuChoice(Tx.s(R.string.menus_game_screen_top), !bottom, sub = systems.takeIf { !systemBottom }, glyph = Glyph.TopScreen) { setScreen(false) },
                MenuChoice(Tx.s(R.string.menus_game_screen_bottom), bottom, sub = systems.takeIf { systemBottom }, glyph = Glyph.BottomScreen) { setScreen(true) },
            )) { setScreen(!bottom) })
        // What the bottom screen shows while it plays on the top one (GameCompanion.kt).
        val companion = io.github.zahakj.tandem.GameCompanion.modeFor(g)
        // PC games and streams also get the Deck, a keyboard and trackpad for the game.
        val deck = io.github.zahakj.tandem.DeckGames.suits(g.platform.id, g.platform.playerFor(g)?.packageName)
        val inherited = io.github.zahakj.tandem.GameCompanion.systemMode(g.platform)
        fun setCompanion(next: String) = Store.update(g.key) { it.copy(companion = if (next == inherited) null else next) }
        add(MenuAction("companion", Tx.s(R.string.menus_game_companion), Glyph.BottomScreen, Palette.Lavender, value = io.github.zahakj.tandem.GameCompanion.label(companion),
            help = Tx.s(if (deck) R.string.menus_game_companion_help_deck else R.string.menus_game_companion_help),
            step = { by -> setCompanion(io.github.zahakj.tandem.GameCompanion.next(companion, deck, by)) },
            choices = io.github.zahakj.tandem.GameCompanion.choices(deck).map { (id, label) ->
                MenuChoice(label, id == companion, sub = Tx.s(R.string.menus_game_companion_system).takeIf { id == inherited }) { setCompanion(id) }
            }) { setCompanion(io.github.zahakj.tandem.GameCompanion.next(companion, deck, 1)) })
    }
    // An app that starts on the other screen with the game (GameExtrasEditor.kt's picker).
    val pkg = meta.companionApp
    add(MenuAction(
        "app", Tx.s(R.string.library_extras_app), Glyph.Swap, Palette.Mint,
        sub = if (pkg == null) Tx.s(R.string.library_gedit_app_none) else Tx.s(if (meta.companionAppClose) R.string.library_extras_app_closes else R.string.library_extras_app_keeps, appLabel ?: pkg),
        art = pkg?.let { p -> { AppTileIcon(p, 30.dp) } },
    ) { open("app") })
    if (pkg != null) add(MenuAction(
        "appclose", Tx.s(R.string.library_gedit_app_close), Glyph.Close, Palette.Butter, value = onOff(meta.companionAppClose),
    ) { Store.update(g.key) { it.copy(companionAppClose = !it.companionAppClose) } })
    // The game's own performance, fan and refresh-rate modes, on an AYN device (Performance.kt).
    addAll(performanceActions(ctx, g))

    // --- Organize
    add(MenuAction("fav", Tx.s(if (meta.favorite) R.string.menus_game_unfavorite else R.string.menus_game_favorite), Glyph.Heart, Palette.Peach, value = if (meta.favorite) "♥" else null) { toggleFavorite(g) })
    add(StatusUi.action(g) {
        FocusMemory.forget(pageRoute("status"))
        FocusMemory.remember(pageRoute("status"), "st:" + (g.meta.playStatus?.id ?: "none"))
        GameEditor.page = "status"
    })
    val queued = UpNext.contains(g)
    add(MenuAction("upnext", Tx.s(if (queued) R.string.menus_game_upnext_remove else R.string.menus_game_upnext_add), icon = TIcon.UpNext, color = Palette.Sky, value = if (queued) "✓" else null) { UpNext.toggle(g) })
    add(MenuAction("notes", Tx.s(R.string.menus_game_notes), icon = TIcon.Notes, color = Palette.Mint, help = Tx.s(R.string.menus_game_notes_help)) {
        GameEditor.close(); Nav.closeOverlays(); NotesUi.openFor(g)
    })
    if (IconGrid.enabled && tileSpec == null) {
        val pinned = isPinnedToHome(g)
        add(MenuAction("home", Tx.s(if (pinned) R.string.menus_game_unpin_home else R.string.menus_game_pin_home), Glyph.Star, Palette.Butter, value = if (pinned) "★" else null) { togglePinToHome(g) })
    }
    // The tile's own places: into a folder, also into another, out of this one, off the grid (IconGrid.kt).
    tileSpec?.actions?.filter { it.id in TILE_ROWS }?.forEach { a ->
        add(if (a.choices != null || a.hold) a else a.withClick {
            a.onClick()
            if (!IconGrid.choosingFolder) GameEditor.close()
        })
    }
    // A game in a hidden folder stays hidden with it, whatever its own switch says.
    val byFolder = HiddenFolders.hides(g)
    add(MenuAction("hide", Tx.s(if (meta.hidden) R.string.menus_game_unhide else R.string.menus_game_hide), Glyph.Eye, Palette.Lavender,
        value = if (byFolder) Tx.s(R.string.menus_game_folder_hidden) else if (meta.hidden) "✓" else null,
        help = if (byFolder) Tx.s(R.string.menus_game_folder_hidden_help) else null) {
        val hiding = !meta.hidden
        Store.update(g.key) { it.copy(hidden = hiding) }
        Sounds.toggle(!hiding)
        Undo.offer(if (hiding) hiddenToast() else Tx.s(R.string.menus_hidden_back)) { Store.update(g.key) { it.copy(hidden = !hiding) } }
    })
    if (meta.everPlayed) add(MenuAction("sessions", Tx.s(R.string.menus_game_sessions), Glyph.Clock, Palette.Sky) { GameEditor.close(); PlaySessions.openFor(g) })

    // --- Reset & delete
    val own = DETAIL_FIELDS.any { it in meta.lockedFields } || meta.title != null || meta.description != null || meta.genres.isNotEmpty() ||
        meta.developer != null || meta.publisher != null || meta.year != null || meta.players != null || meta.rating != null
    if (own) add(MenuAction(
        "resetdetails", Tx.s(R.string.library_gedit_reset_details), Glyph.Restore, Palette.Peach, sub = Tx.s(R.string.library_gedit_reset_details_sub), hold = true,
    ) {
        val before = Store.get(g.key)
        val name = g.title
        Store.update(g.key) {
            it.copy(title = null, description = null, genres = emptyList(), developer = null, publisher = null, year = null, players = null, rating = null,
                lockedFields = it.lockedFields - DETAIL_FIELDS)
        }
        Undo.offer(Tx.s(R.string.library_gedit_reset_details_done, name)) {
            Store.update(g.key) { cur ->
                cur.copy(title = before.title, description = before.description, genres = before.genres, developer = before.developer, publisher = before.publisher,
                    year = before.year, players = before.players, rating = before.rating, lockedFields = cur.lockedFields + (before.lockedFields intersect DETAIL_FIELDS))
            }
        }
    })
    if (meta.everPlayed) add(MenuAction("reset", Tx.s(R.string.menus_game_reset), Glyph.Refresh, Palette.Peach, value = if (meta.playSeconds >= 60) formatPlayTime(meta.playSeconds) else null,
        help = Tx.s(R.string.menus_game_reset_help)) {
        Confirm.hold(Tx.s(R.string.menus_game_reset_title), Tx.s(R.string.menus_game_reset_detail, g.title), Tx.s(R.string.menus_game_reset_yes)) {
            Store.update(g.key) { it.copy(playSeconds = 0, playCount = 0, lastPlayed = 0) }
            HomeStore.forgetGame(g.key)
            Toasts.show(Tx.s(R.string.menus_game_reset_done))
        }
    })
    // Files, art and Tandem's record, after a popup that lists them (DeleteGame.kt). Not for a game of DroidDeck's or
    // GameNative's library: it goes when it is uninstalled there.
    if (!io.github.zahakj.tandem.AppLibraries.owns(g)) {
        val running = runningOf(g) != null
        add(MenuAction("delete", Tx.s(if (g.platform.isApps) R.string.menus_game_uninstall else R.string.menus_game_delete), Glyph.Trash, Palette.Peach,
            value = if (running) Tx.s(R.string.menus_game_running) else null, sub = Tx.s(R.string.library_gedit_delete_sub),
            help = if (running) Tx.s(R.string.menus_game_running_help) else null) { DeleteGame.ask(ctx, g) })
    }

}

// --- Header and preview --------------------------------------------------------------------------------------------

@Composable
private fun EditHeader(g: Game, sections: List<GameEditSection>, saving: Boolean) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        GlyphChip(Glyph.Pencil, Palette.Butter, 30.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(Tx.s(R.string.library_gedit_heading), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(g.title, style = MaterialTheme.typography.titleLarge.forNames(), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (saving) { Pill(Tx.s(R.string.library_art_saving), Palette.Butter); Spacer(Modifier.width(10.dp)) }
        if (sections.size > 1) {
            ButtonHint("L1", "", Palette.Muted)
            Spacer(Modifier.width(6.dp))
            Tabs(sections)
            Spacer(Modifier.width(6.dp))
            ButtonHint("R1", "", Palette.Muted)
            Spacer(Modifier.width(14.dp))
        }
        ButtonHint("B", Tx.s(R.string.grid_edit_done), Palette.Lavender, onClick = { GameEditor.close() })
    }
}

/** The sections as small pills, the one shown filled with its colour; a tap shows another. */
@Composable
private fun Tabs(sections: List<GameEditSection>) {
    Row(
        Modifier.background(Palette.CardHigh, RoundedCornerShape(50)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        for (s in sections) {
            val on = s == GameEditor.section
            val fill by animateColorAsState(if (on) sectionColor(s).copy(alpha = 0.32f) else Color.Transparent, Motion.fade(160), label = "tab")
            Box(
                Modifier.widthIn(max = 116.dp).background(fill, RoundedCornerShape(50))
                    .swallowTaps { ActionMenu.choosing = null; GameEditor.page = null; GameEditor.section = s; Sounds.page() }
                    .padding(horizontal = 11.dp, vertical = 4.dp),
            ) {
                FitText(Tx.s(s.label), MaterialTheme.typography.labelMedium, color = if (on) Palette.Text else Palette.Muted)
            }
        }
    }
}

/** The bottom screen's shape: 1240 by 1080, a little wider than tall. */
private val OtherScreenAspect = aspectOf(io.github.zahakj.tandem.data.ArtScreen.Bottom)

/**
 * The game as it is now: its box art big with Pip beside it (worried over a row that takes something away, excited
 * on Art), its name and system, and a small copy of the bottom screen as it shows the game (its picture with the logo). It
 * all shrinks together to fit the panel's height.
 */
@Composable
private fun EditPreview(g: Game, art: GameArtFiles, modifier: Modifier) {
    val color = SystemColors.of(g.platform.id)
    val mood = when {
        PipMoods.worried(GameEditor.focusedRow) || GameEditor.section == GameEditSection.Danger -> PipMoods.WORRIED
        GameEditor.section == GameEditSection.Art -> PipMoods.EXCITED
        else -> PipMoods.HAPPY
    }
    val grid = Store.settings.look.gridRoundness.coerceIn(0f, 0.5f)
    BoxWithConstraints(modifier) {
        val fixed = 8.dp + 10.dp + 50.dp + 14.dp + 22.dp
        val tileFull = 132.dp
        val screenFull = minOf(200.dp, maxWidth)
        val scale = ((maxHeight - fixed) / (tileFull + screenFull / OtherScreenAspect)).coerceIn(0.4f, 1f)
        val tile = tileFull * scale
        Column(Modifier.fillMaxSize().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(tile)) {
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        shape = RoundedCornerShape(tile * grid.coerceAtLeast(0.12f)); clip = true
                        shadowElevation = 18f * density; spotShadowColor = color; ambientShadowColor = color
                    },
                ) { GameArt(g) }
                // Pip stands at the art's end side, leaning on it, in front of it: whole, never over the name.
                val pip = (tile * 0.5f).coerceAtLeast(46.dp)
                val rtl = isRtl
                Pip(pip, mood = mood, modifier = Modifier.align(Alignment.BottomEnd).offset(x = pip * 0.8f, y = pip * 0.02f).graphicsLayer { rotationZ = if (rtl) 6f else -6f })
            }
            Spacer(Modifier.height(10.dp))
            Text(g.title, Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.titleMedium.forNames().onArt(), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(
                listOfNotNull(g.platform.name, g.meta.year?.toString()).joinParts(), style = MaterialTheme.typography.labelMedium,
                color = lerp(color, Palette.Text, 0.45f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f).heightIn(min = 14.dp))
            OtherScreen(g, art, color, Modifier.width(screenFull * scale))
            Text(
                ScreenArtUi.screenName(ScreenArtUi.detailsScreen()), Modifier.padding(top = 5.dp), style = MaterialTheme.typography.labelSmall,
                color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * A small copy of the bottom screen for the game: the picture it shows there (ScreenArtPage.kt's Showing, the same one
 * the Art section's Bottom screen card shows, cropped the same way) or its system's colour, with the logo, or the name,
 * low on the start side.
 */
@Composable
private fun OtherScreen(g: Game, art: GameArtFiles, color: Color, modifier: Modifier) {
    val details = ScreenArtUi.detailsScreen()
    val shown = art.showing.of(details)
    val logo = art.files[MediaKind.Logo]
    val bezel = RoundedCornerShape(12.dp)
    Box(modifier.aspectRatio(OtherScreenAspect).background(Palette.NightDeep, bezel).border(1.5.dp, Palette.Text.copy(alpha = 0.18f), bezel).padding(5.dp)) {
        BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))) {
            val side = minOf(maxWidth, maxHeight)
            if (shown != null) ScreenPicture(shown.file, shown.width, shown.height, 1240, 1080, strict = details == io.github.zahakj.tandem.data.ArtScreen.Bottom)
            else ColorSweep(color, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.BottomStart) {
                if (logo != null) LogoFitted(g, logo, Modifier.fillMaxWidth(0.6f).heightIn(max = side * 0.34f))
                else Text(g.title, style = MaterialTheme.typography.labelLarge.forNames().onArt(), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** The logo at the game's own size (LogoFit's scale): the Logo size and place rows show at once. */
@Composable
private fun LogoFitted(g: Game, logo: File, modifier: Modifier) {
    val s = ((g.meta.logoFit ?: LogoFit()).tidy().scale / 100f)
    AsyncImage(
        rememberSizedRequest(logo, 320), g.title, modifier.graphicsLayer { scaleX = s; scaleY = s; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 1f) },
        contentScale = ContentScale.Fit, alignment = Alignment.BottomStart,
    )
}

// --- The section pane ----------------------------------------------------------------------------------------------

/**
 * The section shown, or what one of its rows opened in its place: a choice's options, a page (one picture, the
 * status, the logo, the manual, the achievements match, the companion app), or the grid's folder page. Sections
 * slide the way L1 / R1 went; a page comes in from the end side.
 */
@Composable
private fun SectionPane(g: Game, art: GameArtFiles, sections: Map<GameEditSection, List<MenuAction>>, gridPage: MenuPage?, tools: EditTools) {
    val section = GameEditor.section.takeIf { it in sections } ?: sections.keys.first()
    val rows = sections[section].orEmpty()
    val choosing = ActionMenu.choosing?.let { id -> rows.firstOrNull { it.id == id && it.choices != null } }
    val page = GameEditor.page
    val level = when {
        choosing != null -> "choose:${choosing.id}"
        page != null -> "page:$page"
        gridPage != null -> "grid:${gridPage.title}"
        else -> "section:${section.name}"
    }
    val still = Motion.style == AnimationStyle.Off || Store.settings.reduceMotion
    val toEnd = if (isRtl) -1 else 1
    val order = remember(sections.keys) { sections.keys.toList() }
    AnimatedContent(
        level, Modifier.fillMaxSize(),
        transitionSpec = {
            val from = order.indexOfFirst { initialState == "section:${it.name}" }
            val to = order.indexOfFirst { targetState == "section:${it.name}" }
            val dir = when {
                from >= 0 && to >= 0 -> if (to > from) 1 else -1
                targetState.startsWith("section:") -> -1
                else -> 1
            } * toEnd
            if (still) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            else (slideInHorizontally(tween(240, easing = Motion.EmphasizedDecelerate)) { dir * it / 4 } + fadeIn(tween(200)))
                .togetherWith(slideOutHorizontally(tween(160)) { -dir * it / 6 } + fadeOut(tween(120)))
        },
        label = "gedit-section",
    ) { key ->
        val base = GameEditor.routeOf(g, section)
        val onFocus: (MenuAction) -> Unit = { GameEditor.focusedRow = it.id }
        val back: () -> Unit = { stepBack(gridPage) }
        when {
            key.startsWith("choose:") && choosing != null -> Scrolling(choosing.label, sectionColor(section), null, onBack = back) {
                LiftRows("$base:choose", choosing.choices.orEmpty().mapIndexed { i, c ->
                    MenuAction("ch:$i", c.label, c.glyph ?: choosing.glyph, choosing.color, value = if (c.selected) "✓" else null, sub = c.sub, art = c.art) {
                        c.pick()
                        ActionMenu.choosing = null
                    }
                }, onFocus)
            }
            key.startsWith("page:") && page != null -> EditPage(g, art, page, "$base:page:$page", sectionColor(section), tools)
            key.startsWith("grid:") && gridPage != null -> Scrolling(gridPage.title, sectionColor(section), null, onBack = back) {
                LiftRows("$base:grid", gridPage.actions.map { a ->
                    if (a.choices != null || a.hold) a else a.withClick { a.onClick(); if (!IconGrid.choosingFolder) GameEditor.close() }
                }, onFocus)
            }
            section == GameEditSection.Art -> ArtSection(g, art, rows, "$base:section", onFocus, tools)
            else -> Scrolling(Tx.s(section.label), sectionColor(section), Tx.s(section.blurb)) {
                LiftRows("$base:section", rows, onFocus)
            }
        }
    }
}

/** A titled, scrolling column: the section's (or page's) name in its colour, a line about it, then [content]. */
@Composable
private fun Scrolling(title: String, color: Color, blurb: String?, onBack: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val state = rememberScrollState()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (onBack != null) ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender, onClick = onBack)
        }
        if (blurb != null) Text(blurb, Modifier.padding(start = 14.dp, end = 8.dp), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.fillMaxWidth().weight(1f).fadingEdges(state).verticalScroll(state)) { content() }
    }
}

// --- Art -----------------------------------------------------------------------------------------------------------

/**
 * Find art on top, then the game's six pictures as tiles (three to a row), then the art rows (Choose from results,
 * Logo size and place, a home-grid tile's shape). One focus memory for all of it, so the highlight opens on Find art
 * for a game missing pictures and comes back where it was otherwise.
 */
@Composable
private fun ArtSection(g: Game, art: GameArtFiles, rows: List<MenuAction>, route: String, onFocus: (MenuAction) -> Unit, tools: EditTools) {
    val find = rememberFindState(g, art)
    val steps = findSteps(g, find, tools)
    // A handheld with one display has no bottom screen to choose art for.
    val ctx = LocalContext.current
    val screens = remember { ScreenArtUi.screens(LaunchDisplay.secondary(ctx) != null) }
    val ids = remember(rows.map { it.id }, steps.map { it.id }) {
        listOf(GameEditPlan.FIND) + steps.map { it.id } + screens.map(ScreenArtUi::page) + GameEditPlan.SLOTS.map(GameEditPlan::slotId) + rows.map { it.id }
    }
    val target = rememberFocusTarget(route, ids)
    Scrolling(Tx.s(GameEditSection.Art.label), sectionColor(GameEditSection.Art), Tx.s(GameEditSection.Art.blurb)) {
        Column {
            Column(Modifier.padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FindArtCard(g, find, Modifier.takesFocus(route, GameEditPlan.FIND, target == GameEditPlan.FIND))
                if (steps.isNotEmpty()) FindSteps(steps, find.setupNote, route, target)
                // Each screen as it will look, with the picture it shows and who chose it; A picks for that screen.
                SectionTitle(Tx.s(R.string.library_gedit_on_screens), Palette.Mint, Modifier.padding(top = 2.dp))
                ScreensRow(g, art.showing, route, target, screens) { id -> GameEditor.focusedRow = id }
                // Then the game's pictures themselves, each with its page.
                SectionTitle(Tx.s(R.string.library_gedit_its_pictures), Palette.Sky, Modifier.padding(top = 2.dp))
                for (line in GameEditPlan.SLOTS.chunked(3)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (k in line) {
                            val id = GameEditPlan.slotId(k)
                            SlotTile(k, art, Modifier.weight(1f).takesFocus(route, id, target == id)) {
                                FocusMemory.forget(GameEditor.routeOf(g, GameEditSection.Art) + ":page:" + id)
                                Sounds.hushLanding(); GameEditor.page = id
                            }
                        }
                    }
                }
            }
            LiftRows(route, rows, onFocus, target)
        }
    }
}

/**
 * What came of Find art for each game this session, kept here because a one-game scrape's run is put away as soon
 * as it ends (ScrapeHost): the card shows it for as long as you look, not just for a toast's few seconds.
 */
object FindArt {
    /** How one search went: the sources really asked, the pictures saved, details found, the run's notes. */
    class Result(
        val asked: List<String>, val got: Set<MediaKind>, val details: Boolean, val notes: List<String>,
        val name: String, val offline: Boolean, val cancelled: Boolean,
    )

    val results = mutableStateMapOf<String, Result>()

    /** The name each game was last searched by (Search by another name…), which Choose from results uses too. */
    val names = mutableStateMapOf<String, String>()

    /**
     * Starts a search of [g], by [name] when one was typed, also asking for the kinds in [also] (pictures an older
     * Tandem kept smaller, GameArtFiles.shrunk); the card shows it from now on.
     */
    fun search(g: Game, name: String? = null, also: Set<MediaKind> = emptySet()) {
        val n = name?.trim()?.takeIf { it.isNotEmpty() && it != g.title }
        if (n != null) names[g.key] = n else if (name != null) names.remove(g.key)
        if (ScrapeUi.scrapeOne(g, names[g.key], also)) results.remove(g.key)
    }

    /** Called as a one-game run ends (ScrapeHost), before the run is put away. */
    fun record(key: String, r: io.github.zahakj.tandem.data.ScrapeRun, title: String) {
        results[key] = Result(
            r.asked, r.gotKinds, r.withDetails > 0, r.notes, r.options.searchName ?: title,
            offline = !online(), cancelled = r.state == io.github.zahakj.tandem.data.RunState.Cancelled,
        )
    }

    /** True when Android says there is a network that reaches the internet. */
    private fun online(): Boolean = runCatching {
        val cm = Tx.context.getSystemService(android.net.ConnectivityManager::class.java)
        cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }.getOrDefault(true)
}

/** Everything the Find art card says, worked out once per change. */
private class FindState(
    val busy: Boolean, val line: String, val note: String?, val pill: String, val pillColor: Color, val lit: Boolean,
    /** A search ended with nothing: the next steps show under the card. */
    val stuck: Boolean,
    /** Online sources that aren't set up, the best one for this game first. */
    val unset: List<ScrapeSource>,
    val setupNote: String?,
    val progress: Float?,
    /** Pictures an older Tandem kept smaller: Find art asks for them again. */
    val shrunk: Set<MediaKind>,
)

@Composable
private fun rememberFindState(g: Game, art: GameArtFiles): FindState {
    val missing = GameEditPlan.CORE.filter { it !in art.present }
    val run = Scraper.run
    val busy = run != null && !run.finished && (run.scope as? io.github.zahakj.tandem.data.ScrapeScope.One)?.key == g.key
    val result = FindArt.results[g.key]
    val cfg = io.github.zahakj.tandem.data.ScrapeConfig.settings
    val unset = listOf(ScrapeSource.SteamGridDb, ScrapeSource.Igdb, ScrapeSource.ScreenScraper, ScrapeSource.Iidb).filter { !cfg.configured(it) }
    val hidden = Privacy.isHidden(g)
    val privateMode = io.github.zahakj.tandem.NetGate.closed
    val name = FindArt.names[g.key] ?: g.title
    val nothing = result != null && result.got.isEmpty() && !result.cancelled
    val line = when {
        busy -> run?.prep?.let { Tx.s(R.string.library_gedit_find_preparing, (it * 100).toInt()) }
            ?: run?.source?.takeIf { it.isNotBlank() }?.let { Tx.s(R.string.library_gedit_find_asking, it) }
            ?: Tx.s(R.string.library_gedit_find_looking)
        hidden -> Tx.s(R.string.library_edit_hidden_art)
        privateMode -> io.github.zahakj.tandem.data.OFFLINE_NOTE
        result != null && result.got.isNotEmpty() -> Tx.s(R.string.library_gedit_find_got, Tx.list(GameEditPlan.SLOTS.filter { it in result.got }.map(::slotLabel)))
        result != null && result.cancelled -> Tx.s(R.string.library_gedit_find_stopped)
        nothing && result!!.offline -> Tx.s(R.string.library_gedit_find_offline)
        nothing && result!!.asked.isEmpty() -> Tx.s(R.string.library_gedit_find_no_source, g.platform.name)
        nothing && result!!.details -> Tx.s(R.string.library_gedit_find_details_only, Tx.list(result.asked))
        nothing -> Tx.s(R.string.library_gedit_find_none, result!!.name, Tx.list(result.asked))
        missing.isNotEmpty() -> Tx.s(R.string.library_gedit_find_missing, Tx.list(missing.map(::slotLabel)))
        art.shrunk.isNotEmpty() -> Tx.s(R.string.library_gedit_find_sharper, Tx.list(GameEditPlan.SLOTS.filter { it in art.shrunk }.map(::slotLabel)))
        else -> Tx.s(R.string.library_gedit_find_sub)
    }
    // A source that said why it stopped (a daily limit, a sign-in that failed) has the last word under the line.
    val note = result?.notes?.firstOrNull()?.takeIf { !busy && nothing }
    val (pill, pillColor) = when {
        busy -> Tx.s(R.string.library_gedit_find_busy_pill) to Palette.Mint
        nothing -> Tx.s(R.string.library_gedit_find_none_pill) to Palette.Peach
        missing.isNotEmpty() -> Tx.p(R.plurals.library_gedit_missing, missing.size) to Palette.Peach
        art.shrunk.isNotEmpty() && result == null -> Tx.s(R.string.library_gedit_find_sharper_pill) to Palette.Butter
        else -> Tx.s(R.string.library_gedit_find_all_pill) to Palette.Mint
    }
    val stuck = !busy && !hidden && (nothing || privateMode)
    val best = if (io.github.zahakj.tandem.data.ScrapeSystems.prefersSteamGridDb(g.systemIds)) unset else unset.sortedBy { if (it == ScrapeSource.SteamGridDb) 1 else 0 }
    val setupNote = if (stuck && !privateMode && best.isNotEmpty()) Tx.s(R.string.library_gedit_find_not_set_up, Tx.list(best.map { it.label })) else null
    val lit = missing.isNotEmpty() || busy || nothing || (art.shrunk.isNotEmpty() && result == null)
    return FindState(busy, line, note, pill, pillColor, lit, stuck, best, setupNote, run?.prep?.takeIf { busy }, art.shrunk)
}

/**
 * The next steps after a search found nothing, right under the card: search by another name, choose from what
 * the sources have, pick a picture, or set up an online source that would know a newer game.
 */
private fun findSteps(g: Game, s: FindState, tools: EditTools): List<MenuAction> {
    if (!s.stuck) return emptyList()
    return buildList {
        if (!io.github.zahakj.tandem.NetGate.closed) add(MenuAction("find-name", Tx.s(R.string.library_gedit_find_rename), Glyph.Pencil, Palette.Sky) {
            TextEntry.ask(Tx.s(R.string.library_gedit_find_rename_ask), FindArt.names[g.key] ?: g.title) { typed -> FindArt.search(g, typed, s.shrunk) }
        })
        if (!io.github.zahakj.tandem.NetGate.closed) add(MenuAction("find-results", Tx.s(R.string.library_gedit_results), Glyph.Search, Palette.Sky) { GameEditor.chooseArt(g) })
        add(MenuAction("find-pick", Tx.s(R.string.library_gedit_pick), Glyph.Image, Palette.Mint) { tools.pickArt(MediaKind.Box) })
        s.unset.firstOrNull()?.takeIf { !io.github.zahakj.tandem.NetGate.closed }?.let { src ->
            add(MenuAction("find-setup", Tx.s(R.string.library_gedit_find_setup, src.label), Glyph.Key, Palette.Butter) { ArtSetup.open(src) })
        }
    }
}

/** The next steps as a row of pills under the card, with a line naming the sources that aren't set up. */
@Composable
private fun FindSteps(steps: List<MenuAction>, setupNote: String?, route: String, target: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Two to a row, so every label shows whole.
        for (pair in steps.chunked(2)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (a in pair) {
                FocusCard(
                    Modifier.weight(1f).height(40.dp).takesFocus(route, a.id, target == a.id), glow = a.color, shape = RoundedCornerShape(20.dp),
                    onFocus = { GameEditor.focusedRow = a.id }, onClick = a.onClick,
                ) {
                    Row(
                        Modifier.fillMaxSize().background(a.color.copy(alpha = 0.14f)).padding(start = rowIconInset, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        a.glyph?.let { GlyphIcon(it, a.color, Modifier.size(16.dp)) }
                        Spacer(Modifier.width(7.dp))
                        FitText(a.label, MaterialTheme.typography.labelLarge, Modifier.weight(1f))
                    }
                }
            }
        }
        if (setupNote != null) Text(
            setupNote, Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.labelMedium, color = Palette.Muted,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Find art: a scrape of this game alone with the scrape settings (FindArt.search). The card is where it says how
 * that goes: what is missing, which source it is asking, then what it found or that it found nothing, and where.
 */
@Composable
private fun FindArtCard(g: Game, s: FindState, modifier: Modifier) {
    FocusCard(
        modifier.fillMaxWidth().heightIn(min = 74.dp), glow = Palette.Mint, shape = RoundedCornerShape(20.dp),
        onFocus = { GameEditor.focusedRow = GameEditPlan.FIND },
        onClick = { if (s.busy) Toasts.show(Tx.s(R.string.library_gedit_find_looking)) else FindArt.search(g, also = s.shrunk) },
    ) {
        Column(
            Modifier.fillMaxWidth()
                .background(if (s.lit) Brush.horizontalGradient(listOf(Palette.Mint.copy(alpha = 0.34f), Palette.CardHigh)) else Brush.horizontalGradient(listOf(Palette.CardHigh, Palette.CardHigh))),
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 74.dp).padding(start = rowIconInset, end = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    if (s.busy) Pip(38.dp, mood = PipMoods.EXCITED) else GlyphChip(Glyph.FetchArt, Palette.Mint, 38.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(Tx.s(R.string.library_gedit_find), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    ShrinkText(s.line, MaterialTheme.typography.bodySmall, Modifier.fillMaxWidth(), maxLines = 2, minScale = 0.8f, color = Palette.Text.copy(alpha = 0.78f))
                    if (s.note != null) Text(s.note, style = MaterialTheme.typography.labelSmall, color = Palette.Peach, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.width(8.dp))
                Pill(s.pill, s.pillColor)
            }
            // While it looks: a bar along the card's foot, filling when there is a measure (the LaunchBox download).
            if (s.busy) FindBar(s.progress, Modifier.fillMaxWidth().height(3.dp))
        }
    }
}

/** A thin bar: filled to [progress], or a short band sliding along while there is no measure. */
@Composable
private fun FindBar(progress: Float?, modifier: Modifier) {
    val still = Motion.style == AnimationStyle.Off || Store.settings.reduceMotion
    val t = if (progress == null && !still) {
        val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "find-bar")
        inf.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(1100), androidx.compose.animation.core.RepeatMode.Restart), label = "find-bar-t")
    } else null
    Box(
        modifier.background(Palette.Mint.copy(alpha = 0.16f)).drawBehind {
            val w = size.width
            if (progress != null) drawRect(Palette.Mint, size = androidx.compose.ui.geometry.Size(w * progress.coerceIn(0f, 1f), size.height))
            else {
                val x = (t?.value ?: 0.35f) * (w * 1.3f) - w * 0.3f
                drawRect(Palette.Mint, topLeft = androidx.compose.ui.geometry.Offset(x, 0f), size = androidx.compose.ui.geometry.Size(w * 0.3f, size.height))
            }
        },
    )
}

/** One picture: what it is now (or its kind's mark, dim, when there is none), its name, and whether it is your own. */
@Composable
private fun SlotTile(k: MediaKind, art: GameArtFiles, modifier: Modifier, onClick: () -> Unit) {
    val file = art.files[k]
    val color = if (file == null && k in GameEditPlan.CORE) Palette.Peach else Palette.Sky
    FocusCard(modifier.height(96.dp), glow = color, shape = RoundedCornerShape(16.dp), onFocus = { GameEditor.focusedRow = GameEditPlan.slotId(k) }, onClick = onClick) {
        Column(Modifier.fillMaxSize().background(Palette.CardHigh)) {
            Box(Modifier.fillMaxWidth().weight(1f).background(Palette.NightDeep), contentAlignment = Alignment.Center) {
                SlotPicture(k, file, Modifier.fillMaxSize())
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                GlyphIcon(slotGlyph(k), color, Modifier.size(12.dp))
                Spacer(Modifier.width(5.dp))
                FitText(slotLabel(k), MaterialTheme.typography.labelMedium, Modifier.weight(1f))
                when {
                    k in art.locked && file != null -> SmallTag(Tx.s(R.string.library_gedit_slot_yours), Palette.Butter)
                    file == null && k in GameEditPlan.CORE -> SmallTag(Tx.s(R.string.library_gedit_slot_missing), Palette.Peach)
                }
            }
        }
    }
}

@Composable
private fun SmallTag(text: String, color: Color) {
    Box(Modifier.background(color.copy(alpha = 0.2f), RoundedCornerShape(50)).padding(horizontal = 6.dp, vertical = 1.dp)) {
        FitText(text, MaterialTheme.typography.labelSmall, color = color)
    }
}

/**
 * The picture of [k] as it would show, decoded off the main thread at the size it is drawn; a video as its first
 * frame (Coil's video frame decoder) under a play mark, a gradient until the frame comes.
 */
@Composable
private fun SlotPicture(k: MediaKind, file: File?, modifier: Modifier, saysNone: Boolean = false) {
    when {
        file == null -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            GlyphIcon(slotGlyph(k), Palette.Muted.copy(alpha = 0.55f), Modifier.size(22.dp))
            if (saysNone) Spacer(Modifier.height(3.dp))
            if (saysNone) Text(Tx.s(R.string.library_art_none), style = MaterialTheme.typography.labelSmall, color = Palette.Muted.copy(alpha = 0.8f), maxLines = 1)
        }
        k == MediaKind.Video -> Box(modifier.background(Brush.linearGradient(listOf(Palette.Lavender.copy(alpha = 0.4f), Palette.NightDeep))), contentAlignment = Alignment.Center) {
            AsyncImage(file, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.size(34.dp).background(Color.White.copy(alpha = 0.18f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                GlyphIcon(Glyph.Play, Color.White, Modifier.size(16.dp))
            }
        }
        else -> AsyncImage(
            Images.fresh(file), null, modifier.padding(if (k == MediaKind.Logo || k == MediaKind.Box) 5.dp else 0.dp),
            contentScale = if (k == MediaKind.Logo || k == MediaKind.Box) ContentScale.Fit else ContentScale.Crop,
        )
    }
}

// --- Pages ---------------------------------------------------------------------------------------------------------

/** What a row opened in place of its section. B (or the Back row) comes back. */
@Composable
private fun EditPage(g: Game, art: GameArtFiles, page: String, route: String, color: Color, tools: EditTools) {
    val onFocus: (MenuAction) -> Unit = { GameEditor.focusedRow = it.id }
    val close: () -> Unit = { Sounds.hushLanding(); GameEditor.page = null; Nav.focusTick++ }
    when {
        ScreenArtUi.screenOf(page) != null -> ScreenPage(g, ScreenArtUi.screenOf(page)!!, route, color, onBack = close, addFromFile = tools.pickYours)
        page.startsWith("slot:") -> {
            val k = MediaKind.entries.firstOrNull { it.name == page.removePrefix("slot:") } ?: return
            SlotPage(g, art, k, route, tools)
        }
        page == "status" -> Scrolling(Tx.s(R.string.screens_status), color, null, onBack = close) {
            LiftRows(route, StatusUi.page(g, onBack = close, done = close).actions, onFocus)
        }
        page == "logofit" -> Scrolling(Tx.s(R.string.library_gedit_logo_fit), color, Tx.s(R.string.library_gedit_logo_fit_sub), onBack = close) {
            LiftRows(route, logoRows(g), onFocus)
        }
        page == "manual" -> Scrolling(Tx.s(R.string.library_manual_row), color, null, onBack = close) {
            LiftRows(route, manualRows(g, tools), onFocus)
        }
        // The pickers of the old Edit details, as they were (GameExtrasEditor.kt): their own lists and focus.
        page == "ra" -> Column(Modifier.fillMaxSize()) {
            PageTitle(Tx.s(R.string.library_edit_heading_ra), color, close)
            AchievementsPage(g, route, Modifier.weight(1f), done = close)
        }
        page == "app" -> Column(Modifier.fillMaxSize()) {
            PageTitle(Tx.s(R.string.library_extras_app), color, close)
            CompanionAppPage(g, route, Modifier.weight(1f), done = close)
            if (g.meta.companionApp != null) Row(Modifier.padding(start = 14.dp, top = 6.dp)) {
                PillButton(Tx.s(R.string.library_gedit_app_remove), Palette.Peach, Modifier) {
                    Store.update(g.key) { it.copy(companionApp = null) }
                    close()
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun PageTitle(title: String, color: Color, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 2.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender, onClick = onBack)
    }
}

/**
 * One picture's page: the picture big, where it came from, and what can be done with it: choose from what the
 * sources have (box art, hero and logo), pick one from the device, remove it (back to the art folder's, if any).
 */
@Composable
private fun SlotPage(g: Game, art: GameArtFiles, k: MediaKind, route: String, tools: EditTools) {
    val file = art.files[k]
    val color = if (file == null && k in GameEditPlan.CORE) Palette.Peach else Palette.Sky
    val close: () -> Unit = { Sounds.hushLanding(); GameEditor.page = null; Nav.focusTick++ }
    val rows = buildList {
        // Nothing there yet: Find art first, as on the section.
        if (file == null && GameEditPlan.hasResults(k)) add(MenuAction("find", Tx.s(R.string.library_gedit_find), Glyph.FetchArt, Palette.Mint, sub = Tx.s(R.string.library_gedit_find_sub)) {
            if (!GameEditor.searching(g)) FindArt.search(g)
        })
        if (GameEditPlan.hasResults(k)) add(MenuAction("results", Tx.s(R.string.library_gedit_results), Glyph.Search, Palette.Sky, sub = Tx.s(R.string.library_gedit_results_slot_sub)) {
            GameEditor.chooseArt(g, k)
        })
        add(MenuAction(
            "pick", Tx.s(if (k == MediaKind.Video) R.string.library_gedit_pick_video else R.string.library_gedit_pick), Glyph.Image, Palette.Mint,
            sub = Tx.s(R.string.library_art_from_device),
        ) { tools.pickArt(k) })
        if (k in art.fromMeta) add(MenuAction("remove", Tx.s(R.string.library_gedit_remove), Glyph.Trash, Palette.Peach, sub = Tx.s(R.string.library_gedit_remove_sub)) {
            val before = Store.get(g.key)
            Scraper.resetArt(g, k)
            Sounds.toggle(false)
            Undo.offer(Tx.s(R.string.library_gedit_removed, slotLabel(k))) {
                Store.update(g.key) { cur ->
                    k.set(cur, k.get(before)).copy(
                        lockedFields = if (k.field in before.lockedFields) cur.lockedFields + k.field else cur.lockedFields,
                        coverUrl = if (k == MediaKind.Box) before.coverUrl else cur.coverUrl,
                    )
                }
            }
        })
    }
    Scrolling(slotLabel(k), color, null, onBack = close) {
        Column {
            Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                val wide = k != MediaKind.Box
                Box(
                    Modifier.height(112.dp).aspectRatio(if (wide) 16f / 9f else 1f).clip(RoundedCornerShape(14.dp)).background(Palette.NightDeep)
                        .border(1.dp, Palette.Text.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) { SlotPicture(k, file, Modifier.fillMaxSize(), saysNone = true) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        Tx.s(when {
                            file == null -> R.string.library_gedit_from_none
                            k in art.locked -> R.string.library_gedit_from_yours
                            k in art.fromMeta -> R.string.library_gedit_from_scrape
                            else -> R.string.library_gedit_from_folder
                        }),
                        style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    )
                    if (file != null) Text(
                        Sides.ltr(file.name), Modifier.padding(top = 3.dp), style = MaterialTheme.typography.labelSmall, color = Palette.Muted,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    // Where this picture shows now, so a hero changed here is plainly the one on a screen.
                    val on = file?.let { art.showing.screensOf(it) }.orEmpty()
                    if (on.isNotEmpty()) Row(Modifier.padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        GlyphIcon(Glyph.Screens, Palette.Mint, Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            Tx.s(when {
                                on.size == 2 -> R.string.library_gedit_on_both
                                on.first() == io.github.zahakj.tandem.data.ArtScreen.Top -> R.string.library_gedit_on_top
                                else -> R.string.library_gedit_on_bottom
                            }),
                            style = MaterialTheme.typography.labelMedium, color = Palette.Mint, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            LiftRows(route, rows, { GameEditor.focusedRow = it.id })
        }
    }
}

/** The logo's size, its place and a nudge each way, stepped with Left and Right and shown at once on the preview. */
private fun logoRows(g: Game): List<MenuAction> {
    val fit = (g.meta.logoFit ?: LogoFit()).tidy()
    fun set(change: (LogoFit) -> LogoFit) = GameExtras.setFit(g, change)
    val anchors = LogoFit.ANCHORS.map { it.first }
    fun stepAnchor(by: Int) = set { it.copy(anchor = anchors[Math.floorMod(anchors.indexOf(it.anchor).coerceAtLeast(0) + by, anchors.size)]) }
    return listOfNotNull(
        MenuAction("size", Tx.s(R.string.library_gedit_logo_size), Glyph.Resize, Palette.Sky, value = Tx.s(R.string.common_percent, fit.scale),
            step = { by -> set { it.copy(scale = it.scale + by * LogoFit.STEP) } }) { set { it.copy(scale = if (it.scale >= LogoFit.MAX) LogoFit.MIN else it.scale + LogoFit.STEP) } },
        MenuAction("place", Tx.s(R.string.library_gedit_logo_place), Glyph.Move, Palette.Butter, value = LogoFit.label(fit.anchor), step = ::stepAnchor) { stepAnchor(1) },
        MenuAction("dx", Tx.s(R.string.library_gedit_logo_sideways), Glyph.Swap, Palette.Lavender, value = fit.dx.toString(),
            step = { by -> set { it.copy(dx = it.dx + by) } }) { set { it.copy(dx = 0) } },
        MenuAction("dy", Tx.s(R.string.library_gedit_logo_updown), Glyph.Rows, Palette.Lavender, value = fit.dy.toString(),
            step = { by -> set { it.copy(dy = it.dy + by) } }) { set { it.copy(dy = 0) } },
        MenuAction("reset", Tx.s(R.string.library_logo_reset), Glyph.Restore, Palette.Peach) { set { LogoFit() } }.takeIf { !fit.isDefault },
    )
}

/** The game's manual: pick a file (copied into its manuals folder), read it, or go back to the one found by name. */
private fun manualRows(g: Game, tools: EditTools): List<MenuAction> {
    val meta = g.meta
    val chosen = FileChecks.file(meta.manual)
    val found = Manuals.foundFor(g)
    return buildList {
        add(MenuAction("pick", Tx.s(if (chosen != null) R.string.library_manual_change else R.string.library_manual_choose), Glyph.Folder, Palette.Mint) { tools.pickManual() })
        if (chosen != null || found != null) add(MenuAction("read", Tx.s(R.string.library_manual_read), icon = TIcon.Book, color = Palette.Sky) {
            GameEditor.close(); ManualUi.open(g)
        })
        if (meta.manual != null) add(MenuAction("auto", Tx.s(if (found != null) R.string.library_manual_use_found else R.string.library_manual_forget), Glyph.Restore, Palette.Peach) {
            // The file itself stays in ROMs/manuals: it is the user's, and a rescan may well match it by name.
            Store.update(g.key) { it.copy(manual = null) }
            Toasts.show(if (found != null) Tx.s(R.string.library_manual_reading_again, found.name) else Tx.s(R.string.library_manual_forgotten))
        })
    }
}
