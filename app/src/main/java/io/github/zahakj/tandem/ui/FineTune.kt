package io.github.zahakj.tandem.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Store

/*
 * Look & feel › Fine-tune: the small dials a theme otherwise decides (Look.highlightThickness, focusScale, corner) and
 * the dock's own (dockIconShape, dockCount, dockBackground), with the logo over a folder's art (heroFolderLogoScale).
 *
 * None is a bare slider: each row shows its options as small pictures of themselves on the row (a ring of each
 * thickness, a corner of each roundness, each shape), the side panel plays each one on a sketch of the home, and the
 * highlight, zoom and corners are live everywhere at once, the very row you are on included.
 */

/** Ring thicknesses on offer (dp); the highlight never draws thinner than 2 (Design.kt). */
private val Thicknesses = listOf(2f, 3f, 4f, 6f, 8f)

/** How far a highlighted card grows. */
private val Zooms = listOf(1f, 1.04f, 1.08f, 1.12f, 1.18f)

/** Card corner radii (dp), named as the icon grid's roundness is ([cornerName]'s words). */
private val Corners = listOf(2f, 8f, 12f, 18f, 26f, 34f)

/** The logo over a folder's art, as a share of it; 0 is Tandem's own size. */
private val FolderLogos = listOf(0f, 0.45f, 0.6f, 0.75f, 0.9f)

private fun nearest(list: List<Float>, v: Float) = list.minByOrNull { kotlin.math.abs(it - v) } ?: v

internal fun thicknessName(v: Float): String = Tx.s(
    when (nearest(Thicknesses, v)) {
        2f -> R.string.tune_thickness_hairline; 3f -> R.string.tune_thickness_thin; 4f -> R.string.tune_thickness_regular
        6f -> R.string.tune_thickness_bold; else -> R.string.tune_thickness_chunky
    },
)

private fun zoomName(v: Float): String = Tx.s(
    when (nearest(Zooms, v)) {
        1f -> R.string.tune_zoom_none; 1.04f -> R.string.tune_zoom_nudge; 1.08f -> R.string.tune_zoom_lift
        1.12f -> R.string.tune_zoom_pop; else -> R.string.tune_zoom_big
    },
)

internal fun cardCornerName(v: Float): String = Tx.s(
    when (nearest(Corners, v)) {
        2f -> R.string.look_grid_corner_sharp; 8f -> R.string.look_grid_corner_crisp; 12f -> R.string.look_grid_corner_soft
        18f -> R.string.look_grid_corner_rounded; 26f -> R.string.look_grid_corner_round; else -> R.string.look_grid_corner_pebble
    },
)

private fun folderLogoName(v: Float): String = Tx.s(
    when (nearest(FolderLogos, v)) {
        0f -> R.string.tune_folder_logo_auto; 0.45f -> R.string.tune_folder_logo_small; 0.6f -> R.string.tune_folder_logo_medium
        0.75f -> R.string.tune_folder_logo_large; else -> R.string.tune_folder_logo_huge
    },
)

/** A float option's id: "" for the theme's own, else the number. */
private fun idOf(v: Float?): String = v?.toString().orEmpty()

/** The shape the dock cuts its icons to, by id ("rounded", "circle", "square"). */
fun dockShapeOf(id: String): Shape = when (id) {
    "circle" -> CircleShape
    "square" -> RoundedCornerShape(4.dp)
    else -> RoundedCornerShape(14.dp)
}

/** What the Fine-tune row on Look & feel says it holds. */
internal fun fineTuneSummary(): String {
    val t = Themes.target
    return Tx.s(R.string.tune_summary, thicknessName(t.highlightThickness), cardCornerName(t.corner))
}

/** The Fine-tune rows (SettingsPlan places them on Look & feel › Fine-tune). */
@Composable
fun fineTuneSettings(): SettingSection {
    val look = Store.allSettings.look
    val base = Themes.withParts(Themes.byId(look.theme) ?: BuiltInThemes.PastelNight, look)
    // The theme's own value, by name: "Theme · Regular".
    fun themeOption(name: String) = "" to Tx.s(R.string.look_theme_decides, name)

    val thickness = choice(
        Tx.s(R.string.tune_thickness), Glyph.Highlight, Palette.Lavender, Tx.s(R.string.tune_thickness_help),
        listOf(themeOption(thicknessName(base.highlightThickness))) + Thicknesses.map { idOf(it) to thicknessName(it) },
        idOf(look.highlightThickness?.let { nearest(Thicknesses, it) }),
        look = { id -> ThicknessScene(id.toFloatOrNull() ?: base.highlightThickness) },
        art = { id, ink -> if (id.isEmpty()) AutoArt(ink) else RingArt(id.toFloat(), ink) },
        en = "Highlight thickness",
    ) { id -> updateLook { it.copy(highlightThickness = id.toFloatOrNull()) } }
        .copy(keywords = "highlight ring outline border cursor focus thick thin bold width stroke")

    val zoom = choice(
        Tx.s(R.string.tune_zoom), Glyph.Zoom, Palette.Lavender, Tx.s(R.string.tune_zoom_help),
        listOf(themeOption(zoomName(base.focusScale))) + Zooms.map { idOf(it) to zoomName(it) },
        idOf(look.focusScale?.let { nearest(Zooms, it) }),
        look = { id -> ZoomScene(id.toFloatOrNull() ?: base.focusScale) },
        art = { id, ink -> if (id.isEmpty()) AutoArt(ink) else ZoomArt(id.toFloat(), ink) },
        en = "Focus zoom",
    ) { id -> updateLook { it.copy(focusScale = id.toFloatOrNull()) } }
        .copy(keywords = "zoom grow scale bigger hover focus highlight pop size")

    val corners = choice(
        Tx.s(R.string.tune_corners), Glyph.Corners, Palette.Lavender, Tx.s(R.string.tune_corners_help),
        listOf(themeOption(cardCornerName(base.corner))) + Corners.map { idOf(it) to cardCornerName(it) },
        idOf(look.corner?.let { nearest(Corners, it) }),
        look = { id -> CornersScene(id.toFloatOrNull() ?: base.corner) },
        art = { id, ink -> if (id.isEmpty()) AutoArt(ink) else CornerArt(id.toFloat(), ink) },
        en = "Card corners",
    ) { id -> updateLook { it.copy(corner = id.toFloatOrNull()) } }
        .copy(keywords = "corners rounded radius round square sharp cards tiles panels")

    val dockShape = choice(
        Tx.s(R.string.tune_dock_shape), Glyph.Shapes, Palette.Mint, Tx.s(R.string.tune_dock_shape_help),
        listOf(
            "rounded" to Tx.s(R.string.home_card_shape_rounded), "circle" to Tx.s(R.string.home_card_shape_circle),
            "square" to Tx.s(R.string.home_card_shape_square),
        ),
        look.dockIconShape,
        look = { id -> DockPreview(id, look.dockCount, look.dockBackground) },
        art = { id, ink -> Box(Modifier.size(17.dp).clip(dockArtShape(id)).background(ink)) },
        en = "Dock icon shape",
    ) { id -> updateLook { it.copy(dockIconShape = id) } }
        .copy(keywords = "dock icons shape round circle square apps")

    val dockCount = choice(
        Tx.s(R.string.tune_dock_count), Glyph.Dots9, Palette.Mint, Tx.s(R.string.tune_dock_count_help),
        (3..8).map { "$it" to Tx.p(R.plurals.tune_dock_count_n, it) }, look.dockCount.coerceIn(3, 8).toString(),
        look = { id -> DockPreview(look.dockIconShape, id.toInt(), look.dockBackground) },
        art = { id, ink -> Text(Tx.numbers(id), style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1) },
        en = "Dock icons",
    ) { id -> updateLook { it.copy(dockCount = id.toInt()) } }
        .copy(keywords = "dock how many apps number count icons")

    val dockBackground = choice(
        Tx.s(R.string.tune_dock_background), Glyph.Dock, Palette.Mint, Tx.s(R.string.tune_dock_background_help),
        listOf("bar" to Tx.s(R.string.tune_dock_background_bar), "none" to Tx.s(R.string.tune_dock_background_none)),
        if (look.dockBackground) "bar" else "none",
        look = { id -> DockPreview(look.dockIconShape, look.dockCount, id == "bar") },
        art = { id, ink -> DockBackgroundArt(id == "bar", ink) },
        en = "Dock background",
    ) { id -> updateLook { it.copy(dockBackground = id == "bar") } }
        .copy(keywords = "dock background bar hide transparent floating behind")

    val folderLogo = choice(
        Tx.s(R.string.tune_folder_logo), Glyph.TextSize, Palette.Sky, Tx.s(R.string.tune_folder_logo_help),
        FolderLogos.map { idOf(it) to folderLogoName(it) }, idOf(nearest(FolderLogos, look.heroFolderLogoScale)),
        look = { id -> LogoScene(id.toFloat().takeIf { it > 0f } ?: 0.72f) },
        art = { id, ink -> if (id.toFloat() <= 0f) AutoArt(ink) else LogoArt(id.toFloat(), ink) },
        en = "Folder logo size",
    ) { id -> updateLook { it.copy(heroFolderLogoScale = id.toFloat()) } }
        .copy(keywords = "folder system logo size other screen hero big small")

    return SettingSection(Tx.s(R.string.tune_title), listOf(thickness, zoom, corners, dockShape, dockCount, dockBackground, folderLogo), en = "Fine-tune")
}

// --- On the row: each option as a small picture --------------------------------------------------------------

/**
 * "The theme decides" (or Tandem's own size): Pip, who picks for you wherever you can pick instead. Its name is the
 * side panel's caption and the row's value ("Theme · Regular"); on the row the mark alone keeps every option in sight.
 */
@Composable
private fun AutoArt(ink: Color) = GlyphIcon(Glyph.Pip, ink, Modifier.size(18.dp))

/** A ring as thick as the highlight would draw it, scaled to the row. */
@Composable
private fun RingArt(v: Float, ink: Color) = Canvas(Modifier.size(width = 22.dp, height = 17.dp)) {
    val w = v * 0.5f * density
    drawRoundRect(ink, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(5.dp.toPx()), style = Stroke(w))
}

/** A card inside the dashed outline of its resting size, grown by [v] (the growth made easy to see). */
@Composable
private fun ZoomArt(v: Float, ink: Color) = Canvas(Modifier.size(20.dp)) {
    val rest = size.width * 0.44f
    val grown = rest * (1f + (v - 1f) * 7f)
    val c = Offset(size.width / 2, size.height / 2)
    drawRoundRect(ink.copy(alpha = 0.45f), c - Offset(rest / 2, rest / 2), Size(rest, rest), CornerRadius(2.dp.toPx()), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx()))))
    drawRoundRect(ink, c - Offset(grown / 2, grown / 2), Size(grown, grown), CornerRadius(3.dp.toPx()))
}

/** A card's corner at roundness [v] (dp on a full card), in a square of its own. */
@Composable
private fun CornerArt(v: Float, ink: Color) = Canvas(Modifier.size(18.dp)) {
    val r = size.width * (v / 34f) * 0.5f
    drawRoundRect(ink, Offset.Zero, size, CornerRadius(r))
}

/** The dock's three shapes as the row draws them (the real ones are cut at 44 dp). */
private fun dockArtShape(id: String): Shape = when (id) {
    "circle" -> CircleShape
    "square" -> RoundedCornerShape(1.5.dp)
    else -> RoundedCornerShape(5.5.dp)
}

/** Three dots on a soft bar, or floating bare. */
@Composable
private fun DockBackgroundArt(bar: Boolean, ink: Color) = Canvas(Modifier.size(width = 28.dp, height = 14.dp)) {
    if (bar) drawRoundRect(ink.copy(alpha = 0.4f), Offset.Zero, size, CornerRadius(size.height / 2))
    for (i in 0 until 3) drawCircle(ink, size.height * 0.24f, Offset(size.width * (0.25f + i * 0.25f), size.height / 2))
}

/** A logo as wide as [v] of the art it sits on. */
@Composable
private fun LogoArt(v: Float, ink: Color) = Canvas(Modifier.size(width = 24.dp, height = 16.dp)) {
    drawRoundRect(ink.copy(alpha = 0.4f), Offset.Zero, size, CornerRadius(3.dp.toPx()), style = Stroke(1.dp.toPx()))
    val w = size.width * v
    val h = size.height * 0.34f
    drawRoundRect(ink, Offset((size.width - w) / 2, (size.height - h) / 2), Size(w, h), CornerRadius(h / 2))
}

// --- In the side panel: each option on a sketch of the home ---------------------------------------------------

/** Three cards, the middle one ringed as the live highlight style rings it, at [thickness] (dp). */
@Composable
internal fun ThicknessScene(thickness: Float) {
    val style = Themes.live.highlight
    MiniScreen { t, u ->
        val n = 3
        val gap = 10 * u
        val w = minOf((size.width - 24 * u - gap * (n - 1)) / n, 46 * u)
        val left = (size.width - (w * n + gap * (n - 1))) / 2
        val y = (size.height - w) / 2
        val r = 6 * u
        for (i in 0 until n) {
            val x = left + i * (w + gap)
            miniTile(t, x, y, w, w, i, r, alpha = if (i == 1) 1f else 0.7f)
            if (i != 1) continue
            val sw = thickness.coerceAtLeast(2f) * 0.55f * u
            val o = sw / 2 + 1.2f * u
            if (style == HighlightStyle.Glow) {
                val c = Offset(x + w / 2, y + w / 2)
                drawCircle(Brush.radialGradient(listOf(t.glow.copy(alpha = 0.45f), Color.Transparent), c, w), w, c)
            }
            drawRoundRect(t.glow, Offset(x - o, y - o), Size(w + 2 * o, w + 2 * o), CornerRadius(r + o), style = Stroke(sw))
        }
    }
}

/** A row of cards, the middle one grown by [zoom] (the real growth) and ringed. */
@Composable
internal fun ZoomScene(zoom: Float) {
    MiniScreen { t, u ->
        val n = 3
        val gap = 12 * u
        val w = minOf((size.width - 30 * u - gap * (n - 1)) / n, 44 * u)
        val left = (size.width - (w * n + gap * (n - 1))) / 2
        val y = (size.height - w) / 2
        val r = 6 * u
        for (i in 0 until n) {
            val x = left + i * (w + gap)
            if (i != 1) { miniTile(t, x, y, w, w, i, r, alpha = 0.7f); continue }
            val c = Offset(x + w / 2, y + w / 2)
            drawRoundRect(t.muted.copy(alpha = 0.5f), Offset(x, y), Size(w, w), CornerRadius(r), style = Stroke(0.8f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2 * u, 2 * u))))
            scale(zoom, c) {
                miniTile(t, x, y, w, w, i, r)
                miniRing(t, x, y, w, w, r, u)
            }
        }
    }
}

/** A system tile and two game cards with corners of [corner] dp, as a card on the home has them. */
@Composable
internal fun CornersScene(corner: Float) {
    MiniScreen { t, u ->
        miniTopBar(t, u)
        val r = corner * 0.3f * u
        val top = 22 * u
        val h = 52 * u
        val tileW = size.width * 0.38f
        drawRoundRect(Brush.linearGradient(listOf(t.peach, t.peach.copy(alpha = 0.35f), t.card), Offset(6 * u, top), Offset(6 * u + tileW, top + h)), Offset(6 * u, top), Size(tileW, h), CornerRadius(r))
        val cw = (size.width - tileW - 24 * u) / 2
        for (i in 0 until 2) {
            val x = 12 * u + tileW + i * (cw + 6 * u)
            miniTile(t, x, top, cw, h, i + 1, r)
            if (i == 1) miniRing(t, x, top, cw, h, r, u)
        }
        miniBar(6 * u, 82 * u, size.width * 0.42f, 4 * u, t.text, 0.85f)
    }
}

/**
 * The real dock, small: your own pinned apps cut to [shape], [count] of them, on its bar or floating, over a sketch
 * of the home.
 */
@Composable
internal fun DockPreview(shape: String, count: Int, background: Boolean) {
    val ctx = LocalContext.current
    val apps = remember(io.github.zahakj.tandem.data.HomeStore.settings.dock) { Dock.pinned(ctx) }
    Box(Modifier.fillMaxSize()) {
        MiniScreen { t, u ->
            miniTopBar(t, u)
            miniTiles(t, u, 18 * u, 30 * u, n = 5)
            miniTiles(t, u, 52 * u, 18 * u, n = 6, focus = -1)
        }
        val n = count.coerceIn(1, 8)
        Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                .then(if (background) Modifier.background(Palette.Card.copy(alpha = 0.78f), RoundedCornerShape(14.dp)) else Modifier)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            val shown = apps.take(n)
            shown.forEach { pkg -> AppIcon(pkg, Modifier.size(22.dp).clip(dockPreviewShape(shape))) }
            // Fewer apps pinned than the dock holds: the empty places as soft blanks, so the count still reads.
            repeat(n - shown.size) { Box(Modifier.size(22.dp).clip(dockPreviewShape(shape)).background(Palette.Text.copy(alpha = 0.18f))) }
            Box(Modifier.size(22.dp).clip(dockPreviewShape(shape)).background(Palette.Sky.copy(alpha = 0.22f)))
        }
    }
}

/** [dockShapeOf] at the preview's 22 dp (the real icons are 44 dp). */
private fun dockPreviewShape(id: String): Shape = when (id) {
    "circle" -> CircleShape
    "square" -> RoundedCornerShape(2.dp)
    else -> RoundedCornerShape(7.dp)
}
