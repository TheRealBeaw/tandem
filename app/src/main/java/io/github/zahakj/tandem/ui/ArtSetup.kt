package io.github.zahakj.tandem.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Dates
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.IidbKey
import io.github.zahakj.tandem.data.KeyShapes
import io.github.zahakj.tandem.data.LaunchBoxDb
import io.github.zahakj.tandem.data.ScrapeConfig
import io.github.zahakj.tandem.data.ScrapeSettings
import io.github.zahakj.tandem.data.ScrapeSource
import io.github.zahakj.tandem.data.SourceTests
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * "Artwork & details setup": every scraping source explained in plain words (what it gives, whether it needs an
 * account, exactly where to get a key), with fields for the keys and a Test button that does one real lookup.
 * The list of sources is a popup of tiles in the order they are asked, opened from Settings › Library & art › Set up
 * sources; the welcome shows the same tiles. A on a source opens its card; L1 and R1 move the highlighted source
 * earlier or later, so the D-pad stays free to move around the grid. A card's Get a key opens the source's key page
 * in the browser; back in Tandem a key copied there is offered in one press (Use the copied key), and a key saved is
 * tested at once. Nothing here touches the network until the user saves a key or presses Test or Download.
 */

object ArtSetup {
    /** The list of sources is open. */
    var wizard by mutableStateOf(false)
    /** The source whose card is open, on top of whatever is showing. */
    var sheet by mutableStateOf<ScrapeSource?>(null)
    /** The source highlighted in the list: the one L1 and R1 move. */
    internal var highlighted: ScrapeSource? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun openWizard() { highlighted = null; wizard = true }
    fun open(s: ScrapeSource) { awaiting = null; sheet = s }
    fun close() { if (sheet != null) closeSheet() else wizard = false; Nav.focusTick++ }
    internal fun closeSheet() { sheet = null; awaiting = null }

    /** Moves the highlighted source one place earlier (-1) or later (1); at either end it stays put. */
    internal fun moveHighlighted(by: Int) {
        val s = highlighted ?: return
        val order = ScrapeConfig.settings.sourceOrder
        if (order.indexOf(s) + by !in order.indices) return
        ScrapeConfig.update { it.moved(s, by) }
        // The highlight follows the source to its new place.
        FocusMemory.remember(WIZARD, s.name)
        Nav.focusTick++
        Sounds.move()
    }

    /** The page where [s] hands out its key, which its card's Get a key opens; null for a source without one. */
    fun keyPage(s: ScrapeSource): String? = when (s) {
        ScrapeSource.Iidb -> "https://accounts.iisu.network"
        ScrapeSource.SteamGridDb -> "https://www.steamgriddb.com/profile/preferences/api"
        ScrapeSource.Igdb -> "https://dev.twitch.tv/console/apps"
        ScrapeSource.ScreenScraper -> "https://www.screenscraper.fr"
        else -> null
    }

    /** The source whose key page is open in the browser: back in Tandem, its card lands on the key (or the copied one). */
    internal var awaiting by mutableStateOf<ScrapeSource?>(null)

    /**
     * Opens [s]'s key page in the default browser, on the top screen where there is room to sign in (the bottom
     * one shows the browser's place, as for any app). Without a browser, says where to go instead.
     */
    fun openKeyPage(ctx: Context, s: ScrapeSource) {
        val url = keyPage(s) ?: return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val browser = runCatching { ctx.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY) }.getOrNull()
            ?.activityInfo?.packageName?.takeIf { it != "android" }
        if (browser != null) io.github.zahakj.tandem.SecondaryHome.beforeLeave(ctx, browser)
        val opened = runCatching { ctx.startActivity(intent, io.github.zahakj.tandem.LaunchDisplay.appOptions(ctx, bottom = false)) }.isSuccess
        if (opened) { awaiting = s; Sounds.select() }
        else { Sounds.error(); Toasts.show(Tx.s(R.string.scrape_card_no_browser, Uri.parse(url).host.orEmpty().removePrefix("www.")), 5000) }
    }

    /** Asks, then downloads the LaunchBox database in the background for every system the user has. */
    fun downloadLaunchBox(ctx: Context) {
        if (LaunchBoxDb.progress != null) { Toasts.show(Tx.s(R.string.scrape_lb_already)); return }
        val platforms = LaunchBoxDb.wantedPlatforms()
        if (platforms.isEmpty()) { Toasts.show(Tx.s(R.string.scrape_lb_none_of_yours)); return }
        val metered = LaunchBoxDb.metered(ctx)
        Confirm.ask(
            Tx.s(R.string.scrape_lb_download_title),
            Tx.p(
                if (metered) R.plurals.scrape_lb_download_text_metered else R.plurals.scrape_lb_download_text,
                platforms.size, LaunchBoxDb.APPROX_MB, platforms.size,
            ),
            Tx.s(R.string.scrape_lb_download),
        ) {
            Toasts.show(Tx.s(R.string.scrape_lb_downloading))
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching { LaunchBoxDb.download(platforms) }.onFailure { android.util.Log.w("Tandem", "LaunchBox", it) }.isSuccess
                }
                SourceTests.forget(ScrapeSource.LaunchBox)
                Toasts.show(
                    if (ok) Tx.s(R.string.scrape_lb_ready, String.format(Lang.locale, "%,d", LaunchBoxDb.info?.games ?: 0))
                    else Tx.s(R.string.scrape_lb_failed),
                )
            }
        }
    }
}

private const val WIZARD = "artsetup"
private const val SHEET = "artsetup:sheet"

/**
 * How to set a source up, in plain words. [numbered] steps are done in order; otherwise they are notes. [free]: it
 * needs no account.
 */
class SourceGuide(val account: String, val steps: List<String>, val sends: String, val numbered: Boolean = true, val free: Boolean = false)

fun guideFor(s: ScrapeSource): SourceGuide = when (s) {
    ScrapeSource.Iidb -> SourceGuide(
        Tx.s(R.string.scrape_iidb_account), listOf(Tx.s(R.string.scrape_iidb_setup)), Tx.s(R.string.scrape_iidb_sends),
    )
    ScrapeSource.LaunchBox -> SourceGuide(
        Tx.s(R.string.scrape_guide_no_account),
        listOf(
            Tx.s(R.string.scrape_guide_lb_1, LaunchBoxDb.APPROX_MB),
            Tx.s(R.string.scrape_guide_lb_2),
        ),
        Tx.s(R.string.scrape_guide_lb_sends),
        numbered = false, free = true,
    )
    ScrapeSource.ScreenScraper -> SourceGuide(
        Tx.s(R.string.scrape_guide_ss_account),
        listOf(
            Tx.s(R.string.scrape_guide_ss_1),
            Tx.s(R.string.scrape_guide_ss_2),
            Tx.s(R.string.scrape_guide_ss_3),
        ),
        Tx.s(R.string.scrape_guide_ss_sends),
    )
    ScrapeSource.Igdb -> SourceGuide(
        Tx.s(R.string.scrape_guide_igdb_account),
        listOf(
            Tx.s(R.string.scrape_guide_igdb_1),
            Tx.s(R.string.scrape_guide_igdb_2),
            Tx.s(R.string.scrape_guide_igdb_3),
        ),
        Tx.s(R.string.scrape_guide_igdb_sends),
    )
    ScrapeSource.SteamGridDb -> SourceGuide(
        Tx.s(R.string.scrape_guide_sgdb_account),
        listOf(
            Tx.s(R.string.scrape_guide_sgdb_1),
            Tx.s(R.string.scrape_guide_sgdb_2),
            Tx.s(R.string.scrape_guide_sgdb_3),
        ),
        Tx.s(R.string.scrape_guide_sgdb_sends),
    )
    ScrapeSource.Libretro -> SourceGuide(
        Tx.s(R.string.scrape_guide_no_account),
        listOf(Tx.s(R.string.scrape_guide_libretro_1)),
        Tx.s(R.string.scrape_guide_libretro_sends),
        numbered = false, free = true,
    )
    ScrapeSource.Hltb -> SourceGuide(
        Tx.s(R.string.scrape_guide_no_account),
        listOf(
            Tx.s(R.string.scrape_guide_hltb_1),
            Tx.s(R.string.scrape_guide_hltb_2),
        ),
        Tx.s(R.string.scrape_guide_hltb_sends),
        numbered = false, free = true,
    )
}

/** A source's state in two or three words, and its colour. */
fun sourceStatus(s: ScrapeSource, cfg: ScrapeSettings = ScrapeConfig.settings): Pair<String, Color> {
    val test = SourceTests.results[s]
    return when {
        SourceTests.running[s] == true -> Tx.s(R.string.scrape_status_testing) to Palette.Sky
        s == ScrapeSource.LaunchBox && LaunchBoxDb.progress != null -> Tx.s(R.string.scrape_status_downloading, ((LaunchBoxDb.progress ?: 0f) * 100).toInt()) to Palette.Sky
        !cfg.isOn(s) -> Tx.s(R.string.scrape_status_off) to Palette.Muted
        !cfg.configured(s) -> Tx.s(R.string.scrape_status_needs_key) to Palette.Peach
        s == ScrapeSource.LaunchBox && LaunchBoxDb.info == null -> Tx.s(R.string.scrape_status_not_downloaded) to Palette.Butter
        test != null && !test.ok -> Tx.s(R.string.scrape_status_failed) to Palette.Peach
        test != null -> Tx.s(R.string.scrape_status_works) to Palette.Mint
        else -> Tx.s(R.string.scrape_status_ready) to Palette.Mint
    }
}

/** "Free key", "No account": what a source needs, shortest form. */
private fun needs(s: ScrapeSource) = Tx.s(
    when (s) {
        ScrapeSource.LaunchBox, ScrapeSource.Libretro, ScrapeSource.Hltb -> R.string.scrape_needs_none
        ScrapeSource.ScreenScraper -> R.string.scrape_needs_ss
        ScrapeSource.Igdb -> R.string.scrape_needs_igdb
        ScrapeSource.Iidb -> R.string.scrape_needs_iidb
        ScrapeSource.SteamGridDb -> R.string.scrape_needs_key
    },
)

/** What a source gives, short enough for two lines of a tile (the whole of it is on its card). */
private fun tagline(s: ScrapeSource) = Tx.s(
    when (s) {
        ScrapeSource.ScreenScraper -> R.string.scrape_tagline_ss
        ScrapeSource.LaunchBox -> R.string.scrape_tagline_lb
        ScrapeSource.Igdb -> R.string.scrape_tagline_igdb
        ScrapeSource.Iidb -> R.string.scrape_iidb_gives
        ScrapeSource.SteamGridDb -> R.string.scrape_tagline_sgdb
        ScrapeSource.Libretro -> R.string.scrape_tagline_libretro
        ScrapeSource.Hltb -> R.string.scrape_tagline_hltb
    },
)

/** Each source's icon, the same on its tile and its card. */
private fun sourceGlyph(s: ScrapeSource) = when (s) {
    ScrapeSource.ScreenScraper -> Glyph.Cartridge
    ScrapeSource.LaunchBox -> Glyph.Layers
    ScrapeSource.Igdb -> Glyph.Gamepad
    ScrapeSource.Iidb -> Glyph.Screens
    ScrapeSource.SteamGridDb -> Glyph.Grid
    ScrapeSource.Libretro -> Glyph.Image
    ScrapeSource.Hltb -> Glyph.Clock
}

/** Each source's own colour, for its icon. */
private fun sourceColor(s: ScrapeSource): Color = when (s) {
    ScrapeSource.ScreenScraper -> Palette.Sky
    ScrapeSource.LaunchBox -> Palette.Butter
    ScrapeSource.Igdb -> Palette.Lavender
    ScrapeSource.Iidb -> lerp(Palette.Peach, Palette.Lavender, 0.5f)
    ScrapeSource.SteamGridDb -> Palette.Mint
    ScrapeSource.Libretro -> Palette.Peach
    ScrapeSource.Hltb -> Palette.Accent
}

/** A source's round icon chip, grey while it is off. */
@Composable
internal fun SourceChip(s: ScrapeSource, size: Dp, on: Boolean) =
    GlyphChip(sourceGlyph(s), if (on) sourceColor(s) else Palette.Muted, size = size, round = true)

private val TileGap = 12.dp

/**
 * One source as a tile, tinted by its state: its icon, name, what it needs, two lines on what it gives (left out when [compact]), and its state. A opens its setup card.
 */
@Composable
fun SourceTile(s: ScrapeSource, modifier: Modifier, compact: Boolean = false, onFocus: () -> Unit = {}) {
    val (status, color) = sourceStatus(s)
    val on = ScrapeConfig.settings.isOn(s)
    FocusCard(modifier, glow = color, shape = RoundedCornerShape(18.dp), onFocus = onFocus, onClick = { ArtSetup.open(s) }) {
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.2f), color.copy(alpha = 0.04f))))
                .padding(12.dp)
                .graphicsLayer { alpha = if (on) 1f else 0.7f },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SourceChip(s, 38.dp, on)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    // The whole name, always: a long one shrinks a little instead of being cut.
                    ShrinkToFit(Modifier.fillMaxWidth(), alignment = Alignment.CenterStart) {
                        Text(s.label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    }
                    Text(needs(s), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!compact) {
                Spacer(Modifier.height(8.dp))
                Text(
                    tagline(s), style = MaterialTheme.typography.bodyMedium, color = Palette.Text.copy(alpha = 0.85f),
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(1f))
            Pill(status, color)
        }
    }
}

/**
 * [sources] as a grid of [SourceTile]s, in their order, [columns] across, each [tileHeight] tall. [onFocus] hears
 * which one is highlighted.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SourceGrid(
    sources: List<ScrapeSource>, columns: Int, tileHeight: Dp, route: String, target: String?,
    compact: Boolean = false, onFocus: (ScrapeSource) -> Unit = {},
) {
    // Tiles by place, not by source: keyed tiles kept their old places in the FlowRow when the order changed. A moved
    // source takes the highlight to its new place through [target] instead.
    FlowRow(
        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TileGap),
        verticalArrangement = Arrangement.spacedBy(TileGap), maxItemsInEachRow = columns,
    ) {
        sources.forEach { s ->
            SourceTile(
                s, Modifier.weight(1f).height(tileHeight).takesFocus(route, s.name, target == s.name),
                compact, onFocus = { onFocus(s) },
            )
        }
        // A short last row keeps its tiles the size of the others.
        repeat((columns - sources.size % columns) % columns) { Spacer(Modifier.weight(1f).height(tileHeight)) }
    }
}

/** What the list needs besides its tiles: the panel's padding, the header, the hints and the gaps between them. */
private val ListChrome = 140.dp

/** The popups: the list of sources (from Settings) and one source's card (from anywhere). */
@Composable
fun ArtSetupOverlay() {
    InterceptButtons(ArtSetup.wizard || ArtSetup.sheet != null) { b ->
        // L1 and R1 move the highlighted source in the list; the D-pad moves around the grid.
        if (ArtSetup.sheet == null && (b == Button.L1 || b == Button.R1)) ArtSetup.moveHighlighted(if (b == Button.R1) 1 else -1)
        true
    }
    OverlayPanel(ArtSetup.wizard, onClose = { ArtSetup.wizard = false; Nav.focusTick++ }) {
        BoxWithConstraints(contentAlignment = Alignment.Center) {
            val order = ScrapeConfig.settings.sourceOrder
            val target = rememberFocusTarget(WIZARD, order.map { it.name })
            // Three across on the top screen, two on a narrow one; the tiles share the height that is left, and drop
            // their two lines on what a source gives when it is too little.
            val columns = if (maxWidth >= 600.dp) 3 else 2
            val rows = (order.size + columns - 1) / columns
            val tileHeight = ((maxHeight - ListChrome - TileGap * (rows - 1)) / rows).coerceIn(92.dp, 140.dp)
            PanelSurface(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pip(44.dp, mood = 1)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(Tx.s(R.string.scrape_setup_title), style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        Text(
                            Tx.s(R.string.scrape_setup_intro),
                            style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                // The padding is room for the highlighted tile to grow, which the scroll would clip.
                Box(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                    SourceGrid(order, columns, tileHeight, WIZARD, target, compact = tileHeight < 124.dp) { ArtSetup.highlighted = it }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    ButtonHint("A", Tx.s(R.string.scrape_setup_hint_set_up), Palette.Mint)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        ButtonHint("L1", "", Palette.Lavender)
                        ButtonHint("R1", Tx.s(R.string.scrape_setup_hint_order), Palette.Lavender)
                    }
                    ButtonHint("B", Tx.s(R.string.scrape_setup_hint_done), Palette.Lavender)
                }
            }
        }
    }
    val sheet = ArtSetup.sheet
    val shown = rememberLatest(sheet)
    OverlayPanel(sheet != null, onClose = { ArtSetup.closeSheet(); Nav.focusTick++ }) {
        val s = shown ?: return@OverlayPanel
        BoxWithConstraints(contentAlignment = Alignment.Center) { SourceSheet(s, maxWidth, maxHeight) }
    }
}

/** A button on a source card. */
private data class SheetButton(val key: String, val label: String, val color: Color, val onClick: () -> Unit)

@Composable
internal fun SourceSheet(s: ScrapeSource, maxWidth: Dp, maxHeight: Dp) {
    val ctx = LocalContext.current
    val cfg = ScrapeConfig.settings
    val g = guideFor(s)
    val (status, color) = sourceStatus(s)
    val test = SourceTests.results[s]

    // A key just put in is tried at once (one real lookup), so the card says whether it works.
    fun keyChanged() {
        SourceTests.forget(s)
        if (ScrapeConfig.settings.configured(s)) SourceTests.run(ctx, s)
    }
    fun field(key: String, label: String, ask: String, value: String, secret: Boolean = false, optional: Boolean = false, set: (ScrapeSettings, String) -> ScrapeSettings) =
        KeyField(key, label, value, secret, optional, set = { v -> ScrapeConfig.update { set(it, v) }; keyChanged() }) {
            // A secret's keyboard opens empty: what is saved never shows, even as dots.
            TextEntry.ask(ask, if (secret) "" else value, secret = secret) { v -> ScrapeConfig.update { set(it, v) }; keyChanged() }
        }
    val keys: List<KeyField> = when (s) {
        ScrapeSource.Iidb -> {
            val save: (String) -> Unit = { value ->
                runCatching { IidbKey.save(value) }.onSuccess { keyChanged() }
                    .onFailure { Toasts.show(Tx.s(R.string.scrape_iidb_key_error)) }
            }
            listOf(KeyField("key", Tx.s(R.string.scrape_key_api), if (IidbKey.present) "saved" else "", secret = true, set = save) {
                TextEntry.ask(Tx.s(R.string.scrape_iidb_key_ask), secret = true, onDone = save)
            })
        }
        ScrapeSource.ScreenScraper -> listOf(
            field("devid", Tx.s(R.string.scrape_key_dev_id), Tx.s(R.string.scrape_key_dev_id_ask), cfg.ssDevId) { c, v -> c.copy(ssDevId = v.trim()) },
            field("devpw", Tx.s(R.string.scrape_key_dev_pw), Tx.s(R.string.scrape_key_dev_pw_ask), cfg.ssDevPassword, secret = true) { c, v -> c.copy(ssDevPassword = v) },
            field("user", Tx.s(R.string.scrape_key_login), Tx.s(R.string.scrape_key_login_ask), cfg.ssUser, optional = true) { c, v -> c.copy(ssUser = v.trim(), ssVerifiedUser = "") },
            field("pw", Tx.s(R.string.scrape_key_pw), Tx.s(R.string.scrape_key_pw_ask), cfg.ssPassword, secret = true, optional = true) { c, v -> c.copy(ssPassword = v, ssVerifiedUser = "") },
        )
        ScrapeSource.Igdb -> listOf(
            field("id", Tx.s(R.string.scrape_key_client_id), Tx.s(R.string.scrape_key_client_id_ask), cfg.igdbClientId) { c, v -> c.copy(igdbClientId = v.trim()) },
            field("secret", Tx.s(R.string.scrape_key_secret), Tx.s(R.string.scrape_key_secret_ask), cfg.igdbSecret, secret = true) { c, v -> c.copy(igdbSecret = v.trim()) },
        )
        ScrapeSource.SteamGridDb -> listOf(
            field("key", Tx.s(R.string.scrape_key_api), Tx.s(R.string.scrape_key_api_ask), cfg.sgdbKey, secret = true) { c, v -> c.copy(sgdbKey = v.trim()) },
        )
        else -> emptyList()
    }

    // A key copied in the browser (32 hex digits for SteamGridDB, Twitch's 30 letters and digits) is offered in one
    // press. The clipboard is read when the card opens while a key is missing, and again on coming back from the key
    // page; only the first three characters ever show.
    val returns = (ctx as? io.github.zahakj.tandem.MainActivity)?.returnCount?.intValue ?: 0
    var copied by remember(s) { mutableStateOf<String?>(null) }
    val saved = keys.associate { it.key to it.value }
    LaunchedEffect(s, returns) {
        if (s == ScrapeSource.Iidb) {
            ArtSetup.awaiting = null
            return@LaunchedEffect
        }
        val back = ArtSetup.awaiting == s
        if (keys.isEmpty() || (!back && ScrapeConfig.settings.configured(s))) return@LaunchedEffect
        copied = KeyShapes.keyText(ClipText.read(ctx))
        if (back) ArtSetup.awaiting = null
        // On the copied key if it fits; back from the browser without one, on the first key still to fill.
        val fits = KeyShapes.fieldFor(s, copied, saved) != null
        if (fits || back) {
            // After the card's own first focus has landed (it would note its item over this one).
            var waited = 0
            while (FocusMemory.holder(SHEET) == null && waited++ < 20) kotlinx.coroutines.delay(50)
            FocusMemory.remember(SHEET, if (fits) "clip" else keys.firstOrNull { it.value.isBlank() && !it.optional }?.key ?: keys.first().key)
            Nav.focusTick++
        }
    }
    val offerField = keys.firstOrNull { it.key == KeyShapes.fieldFor(s, copied, saved) }
    val offer = copied?.takeIf { offerField != null }

    val on = cfg.isOn(s)
    val notDownloaded = s == ScrapeSource.LaunchBox && LaunchBoxDb.info == null && LaunchBoxDb.progress == null
    val page = ArtSetup.keyPage(s)
    val actions = buildList {
        add(SheetButton("toggle", Tx.s(if (on) R.string.scrape_card_turn_off else R.string.scrape_card_turn_on), if (on) Palette.Lavender else Palette.Mint) {
            ScrapeConfig.update { it.copy(off = if (on) it.off + s else it.off - s) }
            Sounds.toggle(!on)
        })
        if (s == ScrapeSource.LaunchBox) {
            add(SheetButton("download", if (LaunchBoxDb.info == null) Tx.s(R.string.scrape_card_download, LaunchBoxDb.APPROX_MB) else Tx.s(R.string.scrape_card_download_again), Palette.Butter) {
                ArtSetup.downloadLaunchBox(ctx)
            })
        }
        if (page != null) add(SheetButton("page", Tx.s(R.string.scrape_card_get_key), Palette.Butter) { ArtSetup.openKeyPage(ctx, s) })
        add(SheetButton("test", Tx.s(if (SourceTests.running[s] == true) R.string.scrape_status_testing else R.string.scrape_card_test), Palette.Sky) { SourceTests.run(ctx, s) })
        add(SheetButton("done", Tx.s(R.string.scrape_setup_hint_done), Palette.Lavender) { ArtSetup.closeSheet(); Nav.focusTick++ })
    }
    // The button that does the obvious next thing, filled: Turn on for a source that is off, Download for LaunchBox
    // before its database is here, Test once the keys are in, Get a key while they aren't (none while the copied key
    // is offered: that is the next thing).
    val primary = when {
        !on -> "toggle"
        notDownloaded -> "download"
        offer != null -> "clip"
        cfg.configured(s) -> "test"
        page != null -> "page"
        else -> "done"
    }
    val keysKeys = keys.map { it.key }
    val actionKeys = actions.map { it.key }
    // A copied key comes first; a source that still needs its keys opens on the first key; otherwise on the filled
    // button.
    val target = rememberFocusTarget(
        SHEET,
        listOfNotNull("clip".takeIf { offer != null }) +
            (if (!cfg.configured(s)) keysKeys + actionKeys else listOf(primary) + actionKeys.filter { it != primary } + keysKeys).filter { it != "clip" },
    )
    val wide = maxWidth >= 600.dp

    PanelSurface(Modifier.fillMaxWidth().heightIn(max = maxHeight)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SourceChip(s, 50.dp, on)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.label, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.width(10.dp))
                    Pill(status, color)
                }
                Text(tagline(s), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(14.dp))
        // How to set it up beside what it gives and sends; scrolls if a small screen can't fit it, while the fields
        // and buttons below always show.
        val scroll = rememberScrollState()
        Column(Modifier.weight(1f, fill = false).fadingEdges(scroll).verticalScroll(scroll)) {
            if (wide) {
                Row {
                    HowTo(g, Modifier.weight(1.3f))
                    Spacer(Modifier.width(16.dp))
                    Facts(s, g, Modifier.weight(1f))
                }
            } else {
                HowTo(g, Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                Facts(s, g, Modifier.fillMaxWidth())
            }
        }
        if (SourceTests.running[s] == true) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth().background(Palette.Sky.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Pip(26.dp, mood = 0, bounce = false)
                Spacer(Modifier.width(10.dp))
                Text(Tx.s(R.string.scrape_card_testing_now), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = Palette.Sky, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        } else if (test != null) {
            Spacer(Modifier.height(10.dp))
            val tone = if (test.ok) Palette.Mint else Palette.Peach
            Row(
                Modifier.fillMaxWidth().background(tone.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Pip(26.dp, mood = if (test.ok) 1 else 3, bounce = false)
                Spacer(Modifier.width(10.dp))
                Text(
                    (if (test.ok) "✓ " else "✗ ") + test.message, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                    color = tone, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        // A key copied in the browser, one press away (only its first three characters show), then the keys as
        // labelled fields across the card, then the buttons sharing one row in equal widths.
        if (offer != null && offerField != null) {
            val preview = KeyShapes.preview(offer)
            PillButton(
                if (keys.size > 1) Tx.s(R.string.scrape_card_use_copied_as, preview, offerField.label) else Tx.s(R.string.scrape_card_use_copied, preview),
                Palette.Mint, Modifier.fillMaxWidth().takesFocus(SHEET, "clip", target == "clip"), fill = true, filled = true,
            ) {
                copied = null
                Sounds.confirm()
                offerField.set(offer)
                // On to the next empty key (Twitch's secret after its id), or the Test that is already running.
                val next = keys.firstOrNull { it.key != offerField.key && it.value.isBlank() && !it.optional }?.key ?: "test"
                FocusMemory.remember(SHEET, next)
                Nav.focusTick++
            }
            Spacer(Modifier.height(SheetGap))
        }
        if (keys.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().focusRow(), horizontalArrangement = Arrangement.spacedBy(SheetGap)) {
                keys.forEach { k -> KeyFieldCard(k, Modifier.weight(1f).takesFocus(SHEET, k.key, target == k.key)) }
            }
            Spacer(Modifier.height(SheetGap))
        }
        Row(Modifier.fillMaxWidth().focusRow(), horizontalArrangement = Arrangement.spacedBy(SheetGap)) {
            actions.forEach { b ->
                PillButton(
                    b.label, b.color, Modifier.weight(1f).takesFocus(SHEET, b.key, target == b.key),
                    fill = true, filled = b.key == primary, onClick = b.onClick,
                )
            }
        }
    }
}

private val SheetGap = 10.dp

/** Whether it needs an account, as a coloured tag, then the steps in number bubbles (or the notes, with dots). */
@Composable
private fun HowTo(g: SourceGuide, modifier: Modifier) {
    val free = g.free
    val tone = if (free) Palette.Mint else Palette.Butter
    Column(modifier) {
        Row(
            Modifier.background(tone.copy(alpha = 0.16f), RoundedCornerShape(50)).padding(start = 9.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphIcon(if (free) Glyph.Sparkle else Glyph.Key, tone, Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(g.account, style = MaterialTheme.typography.labelLarge, color = tone, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            g.steps.forEachIndexed { i, step ->
                Row {
                    Box(Modifier.size(20.dp).background(tone.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
                        if (g.numbered) Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = tone, maxLines = 1)
                        else Box(Modifier.size(6.dp).background(tone, CircleShape))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(step, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** What a source gives and sends (and, for LaunchBox, what is on the device) as small labelled boxes. */
@Composable
private fun Facts(s: ScrapeSource, g: SourceGuide, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val gives = Tx.s(R.string.scrape_card_gives_text, s.gives)
        // iiDB's terms ask apps to credit it, linked to its site.
        InfoBox(
            Tx.s(R.string.scrape_card_gives), if (s == ScrapeSource.Iidb) Tx.s(R.string.scrape_iidb_credit, gives) else gives,
            Glyph.Image, Palette.Mint,
        )
        InfoBox(Tx.s(R.string.scrape_card_sends), g.sends, Glyph.Eye, Palette.Lavender)
        if (s == ScrapeSource.LaunchBox) {
            val info = LaunchBoxDb.info
            InfoBox(
                Tx.s(R.string.scrape_card_on_device),
                when {
                    LaunchBoxDb.progress != null -> Tx.s(R.string.scrape_card_downloading, ((LaunchBoxDb.progress ?: 0f) * 100).toInt())
                    info == null -> Tx.s(R.string.scrape_card_not_downloaded)
                    else -> Tx.p(
                        R.plurals.scrape_card_lb_info, info.platforms.size, String.format(Lang.locale, "%,d", info.games), info.platforms.size,
                        Dates.relative(info.built).lowercase(Lang.locale),
                    )
                },
                Glyph.Save, Palette.Sky,
            )
        }
    }
}

@Composable
private fun InfoBox(label: String, text: String, glyph: Glyph, color: Color) {
    Column(Modifier.fillMaxWidth().background(color.copy(alpha = 0.1f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphIcon(glyph, color, Modifier.size(13.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
        }
        Spacer(Modifier.height(2.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = Palette.Text, maxLines = 4, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * A key or login a source needs: A opens the keyboard for it, [set] saves a value (a copied key). Secrets show only
 * that they are saved.
 */
private class KeyField(
    val key: String, val label: String, val value: String, val secret: Boolean = false, val optional: Boolean = false,
    val set: (String) -> Unit, val onClick: () -> Unit,
) {
    val color: Color get() = when {
        value.isNotBlank() -> Palette.Mint
        optional -> Palette.Lavender
        else -> Palette.Peach
    }
    val shown: String get() = when {
        value.isBlank() -> Tx.s(if (optional) R.string.scrape_key_optional else R.string.scrape_key_not_set)
        secret -> Tx.s(R.string.scrape_key_saved)
        else -> value
    }
}

/** A key as an input field: a key chip, its label over its value or state, and a pencil to say A edits it. */
@Composable
private fun KeyFieldCard(k: KeyField, modifier: Modifier) {
    val shape = RoundedCornerShape(14.dp)
    FocusCard(modifier.height(54.dp), glow = k.color, shape = shape, lifts = false, onClick = k.onClick) {
        Row(
            Modifier.fillMaxSize().background(Palette.NightDeep.copy(alpha = 0.4f)).border(1.5.dp, k.color.copy(alpha = 0.4f), shape)
                .padding(start = rowIconInset, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphChip(Glyph.Key, k.color, size = 30.dp, round = true)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(k.label, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    k.shown, style = MaterialTheme.typography.titleSmall,
                    color = if (k.value.isBlank() || k.secret) k.color else Palette.Text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(6.dp))
            GlyphIcon(Glyph.Pencil, Palette.Muted, Modifier.size(15.dp))
        }
    }
}
