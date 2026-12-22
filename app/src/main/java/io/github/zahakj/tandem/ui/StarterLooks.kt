package io.github.zahakj.tandem.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Look
import io.github.zahakj.tandem.data.Store

/*
 * Tandem's own looks: a few whole looks put together from what ships with Tandem (its three themes, its backdrops,
 * icon styles and art sets), so Get a look is never an empty page while the community gallery fills up. Nothing is
 * fetched and nothing third-party is bundled. Each is a try-on: A wears it, A on it again takes it off, as the
 * presets do.
 */

/** One of Tandem's own looks: what it changes on top of the look you have. */
class StarterLook(
    val id: String,
    @StringRes private val nameRes: Int,
    @StringRes private val blurbRes: Int,
    val change: (Look) -> Look,
) {
    val name: String get() = Tx.s(nameRes)
    val blurb: String get() = Tx.s(blurbRes)

    /** The look's theme as it would draw, its wallpaper included, for its card. */
    fun spec(now: Look): ThemeSpec {
        val l = change(now)
        val t = Themes.resolve(l)
        return t.copy(backdrop = BackdropStyle.of(l.wallTop) ?: t.backdrop, wallpaperTop = if (l.wallTop == "theme") t.wallpaperTop else null)
    }
}

object StarterLooks {
    private fun Look.wear(theme: String, accent: String?, wall: String, artSet: String?, iconStyle: String?, highlight: String?, material: String?) = copy(
        theme = theme, accent = accent, highlightColor = if (accent != null) "accent" else "item", wallTop = wall, wallBottom = wall,
        artSet = artSet, iconStyle = iconStyle, highlight = highlight, material = material,
    )

    val all: List<StarterLook> = listOf(
        StarterLook("candy", R.string.discover_starter_candy, R.string.discover_starter_candy_blurb) {
            it.wear("pastel-night", null, "blobs", ArtSet.Pastel.id, null, null, null)
        },
        StarterLook("neon", R.string.discover_starter_neon, R.string.discover_starter_neon_blurb) {
            it.wear("pastel-night", "#FF5DA2", "synthwave", ArtSet.Neon.id, "neon", "glow", null)
        },
        StarterLook("paper", R.string.discover_starter_paper, R.string.discover_starter_paper_blurb) {
            it.wear("paper", null, "theme", ArtSet.Paper.id, "flat", null, null)
        },
        StarterLook("mono", R.string.discover_starter_mono, R.string.discover_starter_mono_blurb) {
            it.wear("oled", "#F2F2F7", "theme", ArtSet.Mono.id, "flat", "outline", "outlined")
        },
        StarterLook("pixel", R.string.discover_starter_pixel, R.string.discover_starter_pixel_blurb) {
            it.wear("pastel-night", "#B8F25C", "pixels", null, "pixel", "pulse", null)
        },
        StarterLook("stars", R.string.discover_starter_stars, R.string.discover_starter_stars_blurb) {
            it.wear("pastel-night", "#8FD3FF", "starfield", null, "chrome", "glow", "frosted")
        },
    )

    /** The look worn last, while A on it can still take it off. */
    var wearing by mutableStateOf<String?>(null)
        private set
    private var before: Look? = null

    /** A on a look: wears it, or takes it off when it is the one just put on. */
    fun press(s: StarterLook) {
        if (wearing == s.id) { takeOff(); return }
        if (wearing == null) before = Store.allSettings.look
        Store.updateSettings { it.copy(look = s.change(it.look)) }
        SetArt.warmLibrary()
        wearing = s.id
        Sounds.confirm()
        Toasts.show(Tx.s(R.string.look_preset_on, s.name))
    }

    private fun takeOff() {
        val b = before ?: return
        Store.updateSettings { it.copy(look = b) }
        wearing = null
        before = null
        SetArt.warmLibrary()
        Sounds.undo()
        Toasts.show(Tx.s(R.string.look_preset_undone))
    }
}

/** A look of Tandem's own as a card in Get a look: its live miniature, its name, and a dot while it is worn. */
@Composable
fun StarterCard(s: StarterLook, focus: Modifier, onFocus: () -> Unit) {
    val spec = s.spec(Store.allSettings.look)
    val worn = StarterLooks.wearing == s.id
    FocusCard(Modifier.fillMaxWidth().then(focus), glow = spec.accent, shape = RoundedCornerShape(18.dp), onFocus = onFocus, onClick = { StarterLooks.press(s) }) { focused ->
        Column(Modifier.fillMaxWidth().padding(8.dp)) {
            ThemeMiniature(spec, null, Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)), moving = focused, tile = 34.dp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(s.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (worn) Box(Modifier.size(9.dp).clip(CircleShape).background(spec.accent))
            }
            Text(
                Tx.s(if (worn) R.string.discover_starter_worn else R.string.discover_starter_kind),
                Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.labelMedium, color = if (worn) Palette.textOn(spec.accent) else Palette.Muted, maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The side of Get a look for one of Tandem's own looks: it large, what it is, and what A does. */
@Composable
fun StarterDetails(s: StarterLook) {
    val spec = s.spec(Store.allSettings.look)
    Column(Modifier.fillMaxSize()) {
        ThemeMiniature(spec, null, Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)), moving = true, tile = 52.dp)
        Spacer(Modifier.height(12.dp))
        Text(s.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(Tx.s(R.string.discover_starter_kind), style = MaterialTheme.typography.titleSmall, color = Palette.textOn(spec.accent, Palette.Card.copy(alpha = 0.72f)), maxLines = 1)
        Spacer(Modifier.height(8.dp))
        Text(s.blurb, style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
        Spacer(Modifier.height(8.dp))
        Text(Tx.s(R.string.discover_starter_try), style = MaterialTheme.typography.bodySmall, color = Palette.Muted)
    }
}

/**
 * The front door to Get a look, first on Look & feel: a wide card with a fan of looks at its end, so the way to new
 * looks is the first thing the page shows. A opens Get a look.
 */
@Composable
fun DiscoverBanner(routeKey: String, target: String?, onFocusKey: (String) -> Unit) {
    val key = DISCOVER_KEY
    val now = Store.allSettings.look
    FocusCard(
        Modifier.fillMaxWidth().height(BannerHeight).takesFocus(routeKey, key, key == target),
        glow = Palette.Sky, shape = RoundedCornerShape(22.dp),
        onFocus = { onFocusKey(key) }, onClick = { Nav.go(Route.GetLook) },
    ) { focused ->
        Row(Modifier.fillMaxSize().background(Palette.Sky.copy(alpha = 0.08f)).padding(start = 16.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            GlyphChip(Glyph.Download, Palette.Sky, 48.dp, round = true)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(Tx.s(R.string.share_get_title), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(Tx.s(R.string.discover_banner_detail), style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            // Three looks fanned out like cards in a hand; they spread a little more while the banner is highlighted.
            Box(Modifier.width(156.dp).height(84.dp), contentAlignment = Alignment.Center) {
                val fan = listOf(StarterLooks.all[1], StarterLooks.all[2], StarterLooks.all[5])
                fan.forEachIndexed { i, s ->
                    val spread = if (focused) 1.25f else 1f
                    val tilt = (i - 1) * 9f * spread
                    Box(
                        Modifier.offset(x = ((i - 1) * 40 * spread).dp, y = (if (i == 1) -4 else 4).dp).rotate(tilt)
                            .width(80.dp).aspectRatio(16f / 10f).clip(RoundedCornerShape(10.dp)).background(Color.Black),
                    ) { ThemeMiniature(s.spec(now), null, Modifier.fillMaxSize(), moving = focused && i == 1, tile = 18.dp) }
                }
            }
        }
    }
}

/** The focus key of [DiscoverBanner] on Look & feel. */
const val DISCOVER_KEY = "discover"

/** How tall the banner's list item is, with the room above it: what a theme gallery below brings into view. */
private val BannerHeight = 104.dp

val DiscoverBannerRoom = BannerHeight + FocusRoom * 3

/** The banner's side panel: what Get a look holds. */
fun discoverRow(): SettingRow = SettingRow(
    Tx.s(R.string.share_get_title), "", Palette.Sky, Glyph.Download, Tx.s(R.string.share_get_row_help),
    opens = true, keywords = "import download gallery community themes browse link qr file discover store catalogue",
    en = "Get a look",
    preview = {
        val now = Store.allSettings.look
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StarterLooks.all.chunked(3).take(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { s ->
                        ThemeMiniature(s.spec(now), null, Modifier.weight(1f).aspectRatio(16f / 10f).clip(RoundedCornerShape(10.dp)), tile = 20.dp)
                    }
                }
            }
        }
    },
) { Nav.go(Route.GetLook) }
