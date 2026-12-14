package io.github.zahakj.tandem.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.ArtKind
import io.github.zahakj.tandem.data.ArtOption
import io.github.zahakj.tandem.data.ArtOrigin
import io.github.zahakj.tandem.data.ArtScreen
import io.github.zahakj.tandem.data.MediaKind
import io.github.zahakj.tandem.data.ScrapeConfig
import io.github.zahakj.tandem.data.ScrapeSource
import io.github.zahakj.tandem.data.ScreenArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/*
 * The pictures on the screens, in a game's edit screen (Art). One idea: a game has pictures (box art, hero, logo,
 * screenshots…) and each screen shows one of them. The Art section shows both screens as they will look, each with the
 * picture it shows and who chose it: Tandem (Pip: "Tandem's pick", the sharpest fit, ArtPick) or you (a pin: "Your
 * pick"). A on a screen opens its page: that screen big, "Let Tandem choose", then every picture the game has (kind,
 * size, where it came from); A on one shows it on that screen at once (Undo puts it back). Under them, the ways to get
 * more. Pages are GameEditor.page "screen:Top" and "screen:Bottom".
 */
object ScreenArtUi {
    /** The highlighted picture on a screen's page, previewed on that screen. */
    var hovered by mutableStateOf<ArtOption?>(null)
    /** Let Tandem choose is highlighted on a screen's page: the screen previews what Tandem would choose. */
    var tandemHovered by mutableStateOf(false)
    /** Bumped when a picture is added, so the list is read again. */
    var revision by mutableIntStateOf(0)

    private const val PREFIX = "screen:"

    /** The page (and the Art section's card) of [s]. */
    fun page(s: ArtScreen): String = PREFIX + s.name

    /** The screen whose page [page] is, or null. */
    fun screenOf(page: String?): ArtScreen? =
        page?.takeIf { it.startsWith(PREFIX) }?.let { p -> ArtScreen.entries.firstOrNull { it.name == p.removePrefix(PREFIX) } }

    /** Opens [s]'s page, its highlight on what that screen shows now. */
    fun openScreen(g: Game, s: ArtScreen) {
        val route = GameEditor.routeOf(g, GameEditSection.Art) + ":page:" + page(s)
        FocusMemory.forget(route)
        FocusMemory.remember(route, ScreenArt.pinOf(g.meta, s)?.let { "pic:$it" } ?: TANDEM)
        hovered = null; tandemHovered = false
        Sounds.hushLanding()
        GameEditor.page = page(s)
    }

    /** Shows [o] on [screen] (null: Tandem chooses again), at once, with Undo. */
    fun use(g: Game, screen: ArtScreen, o: ArtOption?) {
        val before = ScreenArt.pinOf(Libraries.byKey(g.key)?.meta ?: g.meta, screen)
        val path = o?.file?.path
        if (before == path) return
        ScreenArt.pin(g, setOf(screen), path)
        if (path != null) Sounds.confirm() else Sounds.toggle(false)
        val toast = if (path != null) Tx.s(R.string.library_screenart_used_toast, screenName(screen), o.let { artKindLabel(it.kind) })
            else Tx.s(R.string.library_screenart_tandem_toast, screenName(screen))
        Undo.offer(toast) { ScreenArt.pin(g, setOf(screen), before) }
    }

    fun screenName(s: ArtScreen): String = Tx.s(if (s == ArtScreen.Top) R.string.library_screenart_top else R.string.library_screenart_bottom)

    /**
     * The screen that shows a game's details while you browse (its picture with the logo): the bottom one, or the top
     * one with the screens swapped. Previews of it are named for it ("Bottom screen"), never "the other screen".
     */
    fun detailsScreen(): ArtScreen = if (ScreenRoles.libraryOnBottom) ArtScreen.Top else ArtScreen.Bottom

    /** The screens a game's art is chosen for: both with a second display, else the one screen there is. */
    fun screens(twoScreens: Boolean): List<ArtScreen> = if (twoScreens) ArtScreen.entries.toList() else listOf(ArtScreen.Top)
}

/** A kind's name ("Hero", "Banner", "Screenshot"). */
internal fun artKindLabel(k: ArtKind): String = Tx.s(k.label)

/** Where a picture came from, as the picker says it ("SteamGridDB", "Your file", "Art folder"). */
internal fun artOriginLabel(o: ArtOrigin): String = when (o) {
    is ArtOrigin.Source -> ScreenArt.sourceName(o.name)
    ArtOrigin.Yours -> Tx.s(R.string.library_art_origin_yours)
    ArtOrigin.Download -> Tx.s(R.string.library_art_origin_download)
    ArtOrigin.Folder -> Tx.s(R.string.library_art_origin_folder)
}

/** The screens' shapes and sizes, in px, as ArtPick sees them. */
private const val TOP_W = 1920
private const val TOP_H = 1080
private const val BOTTOM_W = 1240
private const val BOTTOM_H = 1080

private fun widthOf(s: ArtScreen) = if (s == ArtScreen.Top) TOP_W else BOTTOM_W
private fun heightOf(s: ArtScreen) = if (s == ArtScreen.Top) TOP_H else BOTTOM_H
/** The bottom screen is picky: a picture too small to fill it sharply shows whole (ArtPick's strict choice). */
private fun strictOf(s: ArtScreen) = s == ArtScreen.Bottom
internal fun aspectOf(s: ArtScreen) = widthOf(s).toFloat() / heightOf(s)

/** A picture and its size in px. */
internal class Shown(val file: File, val width: Int, val height: Int)

/**
 * What each screen shows for a game, and what Tandem would choose for it: the top screen's key art as the layouts draw
 * it (PlatformLibrary.keyArt: its hero, else a screenshot, else ArtPick's best), the bottom screen's ArtPick's strict
 * choice; a picture chosen for a screen in its place.
 */
internal class Showing(private val auto: Map<ArtScreen, Shown?>, private val pins: Map<ArtScreen, Shown?>) {
    fun auto(s: ArtScreen): Shown? = auto[s]
    fun pin(s: ArtScreen): Shown? = pins[s]
    fun of(s: ArtScreen): Shown? = pin(s) ?: auto(s)
    fun pinned(s: ArtScreen): Boolean = pins[s] != null
    /** The screens [file] is on now. */
    fun screensOf(file: File): List<ArtScreen> = ArtScreen.entries.filter { of(it)?.file == file }

    companion object { val NONE = Showing(emptyMap(), emptyMap()) }
}

private fun sized(f: File?): Shown? {
    f ?: return null
    val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { android.graphics.BitmapFactory.decodeFile(f.path, o) }
    return Shown(f, o.outWidth.coerceAtLeast(0), o.outHeight.coerceAtLeast(0))
}

/** Works out [Showing] for [g]. Reads the disk: off the main thread. */
internal fun showingOf(g: Game): Showing {
    val lib = Libraries.of(g) ?: return Showing.NONE
    val all = lib.backdrops(g)
    val top = sized(lib.hero(g) ?: lib.screenshot(g))
        ?: ArtPick.choose(all, TOP_W, TOP_H, strict = false)?.let { Shown(it.file, it.width, it.height) }
    val bottom = ArtPick.choose(all, BOTTOM_W, BOTTOM_H, strict = true)?.let { Shown(it.file, it.width, it.height) }
    return Showing(
        mapOf(ArtScreen.Top to top, ArtScreen.Bottom to bottom),
        mapOf(ArtScreen.Top to sized(lib.pinned(g, bottom = false)), ArtScreen.Bottom to sized(lib.pinned(g, bottom = true))),
    )
}

/** [g]'s [Showing], worked out again when its details or its pictures change. */
@Composable
internal fun rememberShowing(g: Game): Showing {
    val meta = g.meta
    val state by produceState(Showing.NONE, g.key, meta, Libraries.all, FindArt.results[g.key], ScreenArtUi.revision) {
        value = withContext(Dispatchers.IO) { showingOf(g) }
    }
    return state
}

/** Who chose what a screen shows: Pip for Tandem, a pin for you, as a small chip. */
@Composable
internal fun ChooserChip(pinned: Boolean, modifier: Modifier = Modifier, onArt: Boolean = false) {
    val color = if (pinned) Palette.Butter else Palette.Mint
    Row(
        (if (onArt) modifier.darkChip() else modifier).background(color.copy(alpha = if (onArt) 0.3f else 0.16f), RoundedCornerShape(50))
            .padding(start = 5.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphIcon(if (pinned) Glyph.Pin else Glyph.Pip, color, Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        FitText(Tx.s(if (pinned) R.string.library_screenart_yours else R.string.library_screenart_tandem), MaterialTheme.typography.labelSmall, color = color)
    }
}

/**
 * The two screens in the Art section: each as it will look, its name, and who chose its picture. A opens its page.
 * The top screen is the wider one, side by side as they sit on the handheld's two halves.
 */
@Composable
internal fun ScreensRow(
    g: Game, showing: Showing, route: String, target: String?, screens: List<ArtScreen> = ArtScreen.entries, onFocus: (String) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for (s in screens) {
            val id = ScreenArtUi.page(s)
            ScreenCard(
                g, s, showing, Modifier.weight(if (s == ArtScreen.Top) 1.4f else 1f).takesFocus(route, id, target == id),
                onFocus = { onFocus(id) },
            ) { ScreenArtUi.openScreen(g, s) }
        }
    }
}

@Composable
private fun ScreenCard(g: Game, s: ArtScreen, showing: Showing, modifier: Modifier, onFocus: () -> Unit, onClick: () -> Unit) {
    val shown = showing.of(s)
    val pinned = showing.pinned(s)
    val kind = shown?.let { sh -> kindOf(g, sh.file, sh.height.takeIf { it > 0 }?.let { sh.width.toFloat() / it }) }
    FocusCard(modifier.height(112.dp), glow = if (pinned) Palette.Butter else Palette.Mint, shape = RoundedCornerShape(18.dp), onFocus = onFocus, onClick = onClick) {
        Row(Modifier.fillMaxSize().background(Palette.CardHigh).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ScreenFrame(s, shown, Modifier.fillMaxHeight())
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                FitText(ScreenArtUi.screenName(s), MaterialTheme.typography.titleSmall)
                ChooserChip(pinned)
                if (kind != null) Text(kind, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** What kind of picture [file] is for [g], from where it sits ("Hero", "Screenshot"), for the screen cards. */
private fun kindOf(g: Game, file: File, aspect: Float?): String {
    val m = g.meta
    val k = when (file.path) {
        m.hero -> ArtKind.Hero
        m.titleScreen -> ArtKind.Title
        m.screenshot -> ArtKind.Shot
        m.box -> ArtKind.Box
        else -> ScreenArt.kindOf(file.parentFile?.name.orEmpty(), aspect, yours = file.parentFile?.path == ScreenArt.userDir(g).path)
    }
    return artKindLabel(k)
}

/** One screen, small: a bezel round [shown] as that screen would draw it; the screen's shape, at the height it gets. */
@Composable
private fun ScreenFrame(s: ArtScreen, shown: Shown?, modifier: Modifier) {
    Box(
        modifier.aspectRatio(aspectOf(s)).clip(RoundedCornerShape(10.dp)).background(Palette.NightDeep)
            .border(1.dp, Palette.Text.copy(alpha = 0.16f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (shown == null) GlyphIcon(Glyph.Image, Palette.Muted.copy(alpha = 0.5f), Modifier.size(22.dp))
        else ScreenPicture(shown.file, shown.width, shown.height, widthOf(s), heightOf(s), strictOf(s))
    }
}

/** A picture as a screen of [w] x [h] px would draw it: cropped on its busy part, or (bottom) whole when it would go soft. */
@Composable
internal fun BoxScope.ScreenPicture(file: File, pw: Int, ph: Int, w: Int, h: Int, strict: Boolean) {
    val align by produceState(Alignment.Center as Alignment, file, w, h) {
        value = withContext(Dispatchers.IO) { ArtPick.cropAlignment(file, w.toFloat() / h) }
    }
    val small = strict && ArtFit.coverZoom(pw, ph, w, h) > ArtFit.SOFT
    if (!small) {
        AsyncImage(rememberSizedRequest(file, 480), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = align)
        return
    }
    // Whole and small, over a dim copy of itself (ContainedArt's look), at the size the screen would draw it.
    val (cw, ch) = ArtFit.containSize(pw, ph, w, h)
    AsyncImage(rememberSizedRequest(file, 160), null, Modifier.fillMaxSize().graphicsLayer { alpha = 0.3f }, contentScale = ContentScale.Crop)
    Box(Modifier.fillMaxWidth(cw.toFloat() / w).fillMaxHeight(ch.toFloat() / h).align(Alignment.TopCenter)) {
        AsyncImage(rememberSizedRequest(file, 480), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
    }
}

/** The first tile on a screen's page: Let Tandem choose. */
private const val TANDEM = "tandem"

/**
 * A screen's page: the screen big with the highlighted picture on it, Let Tandem choose, every picture the game has,
 * and the ways to get more. A shows a picture there at once; the screen and the tiles say which is on it.
 */
@Composable
internal fun ScreenPage(g: Game, s: ArtScreen, route: String, color: Color, onBack: () -> Unit, addFromFile: () -> Unit) {
    val options by produceState<List<ArtOption>?>(null, g.key, g.meta, ScreenArtUi.revision, FindArt.results[g.key]) {
        value = withContext(Dispatchers.IO) { ScreenArt.options(g) }
    }
    val showing = rememberShowing(g)
    val list = options.orEmpty()
    val pinned = showing.pinned(s)
    val current = showing.of(s)?.file
    val auto = showing.auto(s)
    val more = moreRows(g, addFromFile)
    // Nothing to highlight until the pictures are read: the highlight then opens on what the screen shows now
    // (ScreenArtUi.openScreen), which an empty list would have handed to its first row.
    val ids = if (options == null) emptyList() else listOf(TANDEM) + list.map { "pic:" + it.file.path } + more.map { it.id }
    val target = rememberFocusTarget(route, ids)
    val hovered = ScreenArtUi.hovered?.takeIf { h -> list.any { it.file == h.file } }
    val onTandem = ScreenArtUi.tandemHovered && hovered == null
    // On the big screen: the highlighted picture, what Tandem would choose while Let Tandem choose is highlighted, or
    // what the screen shows now.
    val preview = hovered?.let { Shown(it.file, it.width, it.height) } ?: if (onTandem) auto else showing.of(s)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 2.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(if (s == ArtScreen.Top) Glyph.TopScreen else Glyph.BottomScreen, color, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(ScreenArtUi.screenName(s), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender, onClick = onBack)
        }
        Row(Modifier.fillMaxWidth().height(112.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            ScreenFrame(s, preview, Modifier.fillMaxHeight())
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                when {
                    onTandem -> ChooserChip(pinned = false)
                    hovered == null || hovered.file == current -> ChooserChip(pinned)
                    else -> Text(Tx.s(R.string.library_screenart_preview), style = MaterialTheme.typography.labelLarge, color = Palette.Sky, maxLines = 1)
                }
                val o = hovered ?: list.firstOrNull { it.file == preview?.file }
                if (o != null) Text(
                    listOfNotNull(artKindLabel(o.kind), ScreenArt.sizeLabel(o)?.let { Sides.ltr(it) }, artOriginLabel(o.origin)).joinParts(),
                    style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val small = s == ArtScreen.Bottom && preview != null && preview.width > 0 && ArtFit.coverZoom(preview.width, preview.height, BOTTOM_W, BOTTOM_H) > ArtFit.SOFT
                if (small) Text(Tx.s(R.string.library_screenart_small), style = MaterialTheme.typography.labelSmall, color = Palette.Peach, maxLines = 2, overflow = TextOverflow.Ellipsis)
                // A says what it will do: show this picture here (also one Tandem chose, to keep it), or hand back.
                if (hovered != null && (hovered.file != current || !pinned)) ButtonHint("A", Tx.s(R.string.library_screenart_use_here), Palette.Mint, tappable = false)
                if (onTandem && pinned) ButtonHint("A", Tx.s(R.string.library_screenart_let_tandem), Palette.Mint, tappable = false)
            }
        }
        val state = rememberScrollState()
        Box(Modifier.fillMaxWidth().weight(1f).padding(top = 4.dp).fadingEdges(state).verticalScroll(state)) {
            Column(Modifier.padding(start = 10.dp, end = 10.dp, top = FocusRoom / 2, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(if (options == null) Tx.s(R.string.library_screenart_all_loading) else Tx.s(R.string.library_screenart_all, list.size), Palette.Mint)
                val tiles: List<ArtOption?> = if (options == null) emptyList() else listOf(null) + list
                for (line in tiles.chunked(4)) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (o in line) {
                        if (o == null) TandemTile(
                            auto, s, chosen = !pinned, Modifier.weight(1f).takesFocus(route, TANDEM, target == TANDEM),
                            onFocus = { ScreenArtUi.hovered = null; ScreenArtUi.tandemHovered = true; GameEditor.focusedRow = TANDEM },
                        ) { ScreenArtUi.use(g, s, null) }
                        else {
                            val id = "pic:" + o.file.path
                            OptionTile(
                                o, s, onScreen = o.file == current, pinned = pinned, tandems = !pinned && o.file == auto?.file,
                                modifier = Modifier.weight(1f).takesFocus(route, id, target == id),
                                onFocus = { ScreenArtUi.hovered = o; ScreenArtUi.tandemHovered = false; GameEditor.focusedRow = id },
                            ) { ScreenArtUi.hovered = null; ScreenArtUi.use(g, s, o) }
                        }
                    }
                    repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
                }
                if (options != null && list.isEmpty()) Text(
                    Tx.s(R.string.library_screenart_none), Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                SectionTitle(Tx.s(R.string.library_screenart_more), Palette.Sky, Modifier.padding(top = 6.dp))
                Text(
                    Tx.s(R.string.library_screenart_folder_note, Sides.ltr("ROMs/downloaded_media/${g.platform.artIds.firstOrNull() ?: g.platform.id}/fanart")),
                    Modifier.padding(horizontal = 6.dp), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                if (options != null) LiftRows(route, more, { a -> ScreenArtUi.hovered = null; ScreenArtUi.tandemHovered = false; GameEditor.focusedRow = a.id }, target)
            }
        }
    }
}

/** Find art, the sources' results (named, with a way to set up SteamGridDB when it has no key), and a picture from a file. */
private fun moreRows(g: Game, addFromFile: () -> Unit): List<MenuAction> = buildList {
    val offline = io.github.zahakj.tandem.NetGate.closed
    if (!offline) add(MenuAction("more-find", Tx.s(R.string.library_gedit_find), Glyph.FetchArt, Palette.Mint, sub = Tx.s(R.string.library_gedit_find_sub)) {
        if (!GameEditor.searching(g)) FindArt.search(g)
    })
    val cfg = ScrapeConfig.settings
    val asked = cfg.active.filter { MediaKind.Hero in it.kinds }
    if (!offline) add(MenuAction(
        "more-results", Tx.s(R.string.library_screenart_search), Glyph.Search, Palette.Sky,
        sub = if (asked.isEmpty()) Tx.s(R.string.library_screenart_search_none) else Tx.s(R.string.library_screenart_search_sub, Tx.list(asked.map { it.label })),
    ) { GameEditor.chooseArt(g, MediaKind.Hero) })
    if (!offline && !cfg.hasSteamGridDb) add(MenuAction(
        "more-sgdb", Tx.s(R.string.library_gedit_find_setup, ScrapeSource.SteamGridDb.label), Glyph.Key, Palette.Butter, sub = Tx.s(R.string.library_screenart_sgdb_sub),
    ) { ArtSetup.open(ScrapeSource.SteamGridDb) })
    add(MenuAction("more-file", Tx.s(R.string.library_screenart_file), Glyph.Image, Palette.Mint, sub = Tx.s(R.string.library_screenart_file_sub)) { addFromFile() })
}

/**
 * Let Tandem choose: the picture Tandem would put on this screen, dimmed under Pip's mark, ticked while it is the one
 * choosing. A hands the screen back to it.
 */
@Composable
private fun TandemTile(auto: Shown?, s: ArtScreen, chosen: Boolean, modifier: Modifier, onFocus: () -> Unit, onClick: () -> Unit) {
    FocusCard(modifier.height(104.dp), glow = Palette.Mint, shape = RoundedCornerShape(14.dp), onFocus = onFocus, onClick = onClick) {
        Column(Modifier.fillMaxSize().background(Palette.CardHigh)) {
            Box(Modifier.fillMaxWidth().weight(1f).background(Palette.Mint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                if (auto != null) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 0.38f }) {
                    ScreenPicture(auto.file, auto.width, auto.height, widthOf(s), heightOf(s), strictOf(s))
                }
                Box(Modifier.size(34.dp).background(Palette.NightDeep.copy(alpha = 0.72f), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
                    GlyphIcon(Glyph.Pip, Palette.Mint, Modifier.size(22.dp))
                }
                if (chosen) Tick(Palette.Mint, Modifier.align(Alignment.TopEnd))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 3.dp)) {
                FitText(Tx.s(R.string.library_screenart_let_tandem), MaterialTheme.typography.labelMedium)
                Text(Tx.s(R.string.library_screenart_let_tandem_sub), style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A tick in a tile's corner: this is what the screen shows. */
@Composable
private fun Tick(color: Color, modifier: Modifier) {
    Box(modifier.padding(5.dp).size(20.dp).background(color, RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
        Text("✓", style = MaterialTheme.typography.labelSmall, color = Palette.NightDeep, maxLines = 1)
    }
}

/**
 * One picture: the thumbnail, its kind and size, where it came from; ticked when it is on this screen, with who chose it
 * ([pinned]: you), or Pip's mark when it is the one Tandem would choose ([tandems]).
 */
@Composable
private fun OptionTile(
    o: ArtOption, s: ArtScreen, onScreen: Boolean, pinned: Boolean, tandems: Boolean,
    modifier: Modifier, onFocus: () -> Unit, onClick: () -> Unit,
) {
    val small = s == ArtScreen.Bottom && o.readable && ArtFit.coverZoom(o.width, o.height, BOTTOM_W, BOTTOM_H) > ArtFit.SOFT
    val glow = if (onScreen && pinned) Palette.Butter else Palette.Sky
    FocusCard(modifier.height(104.dp), glow = glow, shape = RoundedCornerShape(14.dp), onFocus = onFocus, onClick = onClick) {
        Column(Modifier.fillMaxSize().background(Palette.CardHigh)) {
            Box(Modifier.fillMaxWidth().weight(1f).background(Palette.NightDeep), contentAlignment = Alignment.Center) {
                val boxy = o.kind == ArtKind.Box || o.kind == ArtKind.Front
                val fit = o.kind == ArtKind.Logo || boxy || o.kind == ArtKind.Spine
                AsyncImage(
                    rememberSizedRequest(o.file, 240), null, Modifier.fillMaxSize().padding(if (fit) 4.dp else 0.dp),
                    contentScale = if (fit) ContentScale.Fit else ContentScale.Crop,
                )
                if (onScreen) {
                    ChooserChip(pinned, Modifier.align(Alignment.TopStart).padding(4.dp), onArt = true)
                } else if (tandems) Box(Modifier.align(Alignment.TopStart).padding(4.dp).darkChip().padding(3.dp)) {
                    GlyphIcon(Glyph.Pip, Palette.Mint, Modifier.size(14.dp))
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FitText(artKindLabel(o.kind), MaterialTheme.typography.labelMedium, Modifier.weight(1f))
                    ScreenArt.sizeLabel(o)?.let { sz ->
                        Text(Sides.ltr(sz), style = MaterialTheme.typography.labelSmall, color = if (small) Palette.Peach else Palette.Muted, maxLines = 1)
                    }
                }
                Text(artOriginLabel(o.origin), style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

