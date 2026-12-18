package io.github.zahakj.tandem.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.LaunchDisplay
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.HandbookMd
import io.github.zahakj.tandem.data.Handbook
import io.github.zahakj.tandem.data.HbBlock
import io.github.zahakj.tandem.data.HbImage
import io.github.zahakj.tandem.data.HbLink
import io.github.zahakj.tandem.data.HbPage
import io.github.zahakj.tandem.data.HbSearch
import io.github.zahakj.tandem.data.HbStyle
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.Inl
import io.github.zahakj.tandem.data.rowOf
import io.github.zahakj.tandem.data.settingAnchor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * The Handbook: Tandem's guide (docs/guide, the website's source) read natively on the handheld, a built-in app
 * (BuiltInApps.kt) that can sit in the dock or on the grid, and opened from Settings (its row, and Y "Learn more" on
 * any row). Home: the guide's sections as cards. A page: its Markdown drawn with Tandem's type and colours, keys as
 * real buttons, tables, pictures and folds. ▲▼ scroll, ◀▶ pick a link (or fold, or picture) in view and A follows it,
 * L1/R1 turn pages, Y the contents, X search, B back through where you have been. The bottom screen shows the
 * contents or the picture being read. Data: Handbook.kt and HandbookDoc.kt.
 */

object HandbookUi {
    const val ID = "handbook"

    /** The page shown; null for the Handbook's home. */
    var slug by mutableStateOf<String?>(null)
        private set
    var searching by mutableStateOf(false)
        private set
    var query by mutableStateOf("")
    /** The page's contents instead of the page (Y). */
    var contents by mutableStateOf(false)
    /** Where the page should go once shown: a heading id, "row:<block>:<row>", or null for where it was left. */
    var pending by mutableStateOf<String?>(null)
    /** A place to go back to (B after a link on the same page). */
    internal var pendingPlace by mutableStateOf<Handbook.Place?>(null)
    /** A picture shown whole, over everything (A or a tap on one). */
    var viewer by mutableStateOf<HbImage?>(null)

    // What the page shows now, for the bottom screen.
    var page by mutableStateOf<HbPage?>(null)
    var heading by mutableStateOf<String?>(null)
    var picture by mutableStateOf<HbImage?>(null)
    /** The bottom screen's face while reading: the contents, or the picture being read. */
    var bottomPicture by mutableStateOf(false)

    /** Where the page is scrolled to right now, so going elsewhere can come back to it. */
    internal var placeNow: () -> Handbook.Place? = { null }

    private class Back(val slug: String?, val searching: Boolean, val query: String, val place: Handbook.Place?)
    private val history = ArrayList<Back>()
    /** Opened on one page from elsewhere (Learn more): B with nothing to go back to in here leaves. */
    private var leaveOnBack by mutableStateOf(false)

    val route: Route get() = Route.Tool(ID)

    /** From the dock, the grid or Settings: the home, with the page left last a card away. */
    fun open() {
        history.clear()
        leaveOnBack = false
        slug = null; searching = false; contents = false; viewer = null
        if (Nav.route != route) Nav.go(route)
    }

    /** Straight to [link] (Learn more), B coming back to where it was opened from. */
    fun open(link: HbLink.Page) {
        history.clear()
        leaveOnBack = true
        slug = link.slug; searching = false; contents = false; viewer = null
        pending = link.anchor
        if (Nav.route != route) Nav.go(route)
    }

    /** Goes to [target] in the Handbook, B coming back here. */
    fun go(target: String, anchor: String?) {
        history += Back(slug, searching, query, if (slug != null && !searching) placeNow() else null)
        if (slug == target && !searching) { pending = anchor ?: ""; contents = false; return }
        slug = target; searching = false; contents = false
        pending = anchor
    }

    fun search(start: Boolean = true) {
        if (!searching) history += Back(slug, false, query, if (slug != null) placeNow() else null)
        searching = true; contents = false
        if (start) ask()
    }

    fun ask() {
        TextEntry.ask(Tx.s(R.string.handbook_search), query, onChange = { query = it }) { query = it.trim() }
    }

    /** The page before or after this one in the guide's order. */
    fun turn(by: Int): Boolean {
        val s = slug ?: return false
        val order = Handbook.order(Handbook.langFor(Lang.locale))
        val next = order.getOrNull(order.indexOf(s) + by) ?: return false
        slug = next; contents = false; pending = ""
        return true
    }

    val canGoBack: Boolean get() = viewer != null || contents || history.isNotEmpty() || (!leaveOnBack && (searching || slug != null))

    fun back(): Boolean {
        if (viewer != null) { viewer = null; return true }
        if (contents) { contents = false; return true }
        val b = history.removeLastOrNull()
        if (b == null) {
            if (leaveOnBack || (slug == null && !searching)) return false
            slug = null; searching = false
            return true
        }
        slug = b.slug; searching = b.searching; query = b.query
        pendingPlace = b.place; pending = null
        return true
    }

    /**
     * Learn more about the Settings row [en] (its English id) in [group] on page [pageId]: its row in Every setting,
     * found by that id among its page's rows, else a page of the guide about it, else the Settings page's own part.
     */
    fun learn(en: String, pageId: String?, group: String? = null) {
        Thread({
            // Found on the English page: a translation has the same blocks and rows in the same places.
            val page = Handbook.page("settings", "en")
            // The row by its id, among its own page's rows (a short page's under its label in Every setting).
            val sub = pageId?.let { SettingsPlan.sub(it) }
            val link = Topics[en] ?: HbLink.Page("settings", page?.settingAnchor(en, pageId?.let { SettingsCategories.titleEn(sub?.parent ?: it) }, sub?.title, group))
            android.os.Handler(android.os.Looper.getMainLooper()).post { open(link) }
        }, "tandem-handbook-learn").start()
    }

    /** Settings rows that Every setting doesn't list, and the page that explains them. */
    internal val Topics = mapOf(
        "Handbook" to HbLink.Page("handbook"),
        "What's new" to HbLink.Page("getting-started", "whats-new-after-an-update"),
    )
}

/** True while the bottom screen should follow the Handbook. */
object HandbookBottom {
    val active: Boolean get() = Nav.route == HandbookUi.route
}

/** The Handbook, on Tandem's screen. */
@Composable
fun HandbookScreen() {
    val ctx = LocalContext.current
    remember(ctx) { Handbook.init(ctx) }
    val lang = Handbook.langFor(Lang.locale)
    val active = toolActive(HandbookUi.ID) && TextEntry.request == null
    BackHandler(enabled = active && HandbookUi.canGoBack) { HandbookUi.back() }
    DisposableEffect(Unit) { onDispose { HandbookUi.page = null; HandbookUi.viewer = null } }
    val slug = HandbookUi.slug
    Box(Modifier.fillMaxSize()) {
        when {
            HandbookUi.searching -> SearchView(lang, active)
            slug == null -> HomeView(lang, active)
            else -> key(slug, lang) { PageView(slug, lang, active) }
        }
        HandbookUi.viewer?.let { PictureViewer(it) }
    }
}

// --- Colours and icons of the sections ---------------------------------------------------------------------------------

/** A section's colour and glyph, by its English title (the README's ## headings). */
private fun sectionTint(en: String?): Color = when (en) {
    "Start" -> Palette.Mint
    "Playing" -> Palette.Peach
    "Make it yours" -> Palette.Lavender
    "Library" -> Palette.Sky
    "Device" -> Palette.Butter
    else -> Palette.Lavender
}

private fun sectionGlyph(en: String?): Glyph = when (en) {
    "Start" -> Glyph.Sparkle
    "Playing" -> Glyph.Gamepad
    "Make it yours" -> Glyph.Theme
    "Library" -> Glyph.Folder
    "Device" -> Glyph.Handheld
    else -> Glyph.Handbook
}

/** A section's name in Tandem's language, for the README's English titles. */
private fun sectionName(en: String, shown: String): String = when (en) {
    "Start" -> Tx.s(R.string.handbook_section_start)
    "Playing" -> Tx.s(R.string.handbook_section_playing)
    "Make it yours" -> Tx.s(R.string.handbook_section_yours)
    "Library" -> Tx.s(R.string.handbook_section_library)
    "Device" -> Tx.s(R.string.handbook_section_device)
    "" -> Tx.s(R.string.handbook_section_more)
    else -> shown
}.let { if (shown != en) shown else it }

private class HbIndex(val sections: List<HandbookMd.Section>, val en: List<HandbookMd.Section>) {
    val pages: Int get() = sections.sumOf { it.entries.size }
    fun sectionEn(slug: String): String? = en.firstOrNull { s -> s.entries.any { it.slug == slug } }?.title
}

@Composable
private fun rememberIndex(lang: String): HbIndex? = produceState<HbIndex?>(null, lang) {
    value = withContext(Dispatchers.IO) { HbIndex(Handbook.index(lang), Handbook.index("en")) }
}.value

// --- Home ------------------------------------------------------------------------------------------------------------

private const val HOME = "hb:home"

@Composable
private fun HomeView(lang: String, active: Boolean) {
    val ctx = LocalContext.current
    val app = BuiltInApps.byId(HandbookUi.ID)!!
    val index = rememberIndex(lang)
    val docked = remember(HomeStore.settings.dock) { Dock.pinned(ctx).contains(app.key) }
    LaunchedEffect(Unit) { HandbookUi.page = null }
    InterceptButtons(active) { b ->
        when (b) {
            Button.X -> { HandbookUi.search(); true }
            // Pinning only where this layout has a dock (none in Prism).
            Button.Y -> { if (Dock.shownNow()) Dock.togglePin(ctx, app.key); true }
            Button.L1, Button.R1 -> { Sounds.error(); true }
            else -> false
        }
    }
    ToolScaffold(app, index?.let { Tx.p(R.plurals.handbook_pages, it.pages, it.pages) }, hints = {
        HintStack {
            ButtonHint("A", Tx.s(R.string.handbook_read), Palette.Mint)
            ButtonHint("X", Tx.s(R.string.handbook_search_hint), Palette.Sky)
            if (Dock.shownNow()) ButtonHint("Y", Tx.s(if (docked) R.string.handbook_dock_remove else R.string.handbook_dock_add), Palette.Butter)
            ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
        }
    }) {
        if (index == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Pip(56.dp, mood = 1) }
            return@ToolScaffold
        }
        val last = Handbook.Places.last?.takeIf { s -> index.sections.any { sec -> sec.entries.any { it.slug == s } } }
        val lastEntry = last?.let { s -> index.sections.firstNotNullOfOrNull { sec -> sec.entries.firstOrNull { it.slug == s } } }
        // One list item per row of cards, three across.
        class HomeRow(val key: String, val section: HandbookMd.Section?, val sectionEn: String?, val cards: List<HandbookMd.Entry>)
        val rows = remember(index, last) {
            val out = ArrayList<HomeRow>()
            out += HomeRow("search", null, null, emptyList())
            if (lastEntry != null) out += HomeRow("continue", null, null, listOf(lastEntry))
            index.sections.forEachIndexed { i, s ->
                val en = index.en.getOrNull(i)?.title ?: s.title
                s.entries.chunked(3).forEachIndexed { k, chunk -> out += HomeRow("sec:$i:$k", if (k == 0) s else null, en, chunk) }
            }
            out
        }
        val keys = rows.flatMap { r -> if (r.cards.isEmpty() || r.key == "continue") listOf(r.key) else r.cards.map { "page:${it.slug}" } }
        val target = rememberFocusTarget(HOME, keys)
        val state = rememberRouteListState(HOME)
        KeepInView(state, rows.indexOfFirst { r -> r.key == target || r.cards.any { "page:${it.slug}" == target && r.key != "continue" } })
        LazyColumn(
            Modifier.fillMaxSize().fadingEdges(state), state = state,
            contentPadding = PaddingValues(horizontal = FocusRoomSide, vertical = FocusRoom), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(rows, key = { _, r -> r.key }) { _, r ->
                when {
                    r.key == "search" -> SearchBar(Modifier.takesFocus(HOME, "search", target == "search"), "") { HandbookUi.search() }
                    r.key == "continue" -> ContinueCard(r.cards[0], index.sectionEn(r.cards[0].slug), Modifier.takesFocus(HOME, "continue", target == "continue"))
                    else -> Column {
                        if (r.section != null) SectionHeader(sectionName(r.sectionEn ?: "", r.section.title), r.sectionEn)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (e in r.cards) PageCard(e, r.sectionEn, Modifier.weight(1f).takesFocus(HOME, "page:${e.slug}", target == "page:${e.slug}"))
                            repeat(3 - r.cards.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, en: String?) {
    val tint = sectionTint(en)
    Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp, start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        GlyphChip(sectionGlyph(en), tint, 26.dp)
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = Palette.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(tint.copy(alpha = 0.35f)))
    }
}

@Composable
private fun SearchBar(modifier: Modifier, query: String, onClick: () -> Unit) {
    FocusCard(modifier.fillMaxWidth().height(46.dp), glow = Palette.Sky, shape = RoundedCornerShape(23.dp), onFocus = { Selection.current = Selected.Home }, onClick = onClick) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(20.dp)) { GlyphIcon(Glyph.Search, Palette.Sky) }
            Spacer(Modifier.width(10.dp))
            Text(
                query.ifEmpty { Tx.s(R.string.handbook_search) }, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
                color = if (query.isEmpty()) Palette.Muted else Palette.Text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            ButtonHint("X", "", Palette.Sky, tappable = false)
        }
    }
}

@Composable
private fun ContinueCard(e: HandbookMd.Entry, sectionEn: String?, modifier: Modifier) {
    val tint = sectionTint(sectionEn)
    FocusCard(modifier.fillMaxWidth().height(70.dp), glow = tint, shape = RoundedCornerShape(18.dp), entry = true, onClick = { HandbookUi.go(e.slug, null) }) {
        Row(Modifier.fillMaxSize().background(tint.copy(alpha = 0.14f)).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))) { TandemIconTile(TIcon.Handbook, tint) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(Tx.s(R.string.handbook_continue), style = MaterialTheme.typography.labelLarge, color = Palette.readable(tint), maxLines = 1)
                Text(e.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("›", style = MaterialTheme.typography.headlineSmall, color = Palette.Muted) // tx-ok: an arrow
        }
    }
}

@Composable
private fun PageCard(e: HandbookMd.Entry, sectionEn: String?, modifier: Modifier) {
    val tint = sectionTint(sectionEn)
    FocusCard(modifier.height(98.dp), glow = tint, shape = RoundedCornerShape(18.dp), entry = true, onClick = { HandbookUi.go(e.slug, null) }) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(5.dp).background(tint.copy(alpha = 0.85f)))
            Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(e.title, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, lineHeight = 18.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(e.summary, style = MaterialTheme.typography.bodySmall.copy(lineHeight = 14.sp), color = Palette.Muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// --- Search ----------------------------------------------------------------------------------------------------------

private const val SEARCH = "hb:search"

@Composable
private fun SearchView(lang: String, active: Boolean) {
    val app = BuiltInApps.byId(HandbookUi.ID)!!
    val query = HandbookUi.query
    val search by produceState<HbSearch?>(null, lang) { value = withContext(Dispatchers.IO) { Handbook.search(lang) } }
    val index = rememberIndex(lang)
    val hits = remember(search, query) { search?.find(query).orEmpty() }
    LaunchedEffect(Unit) { HandbookUi.page = null }
    InterceptButtons(active) { b ->
        when (b) {
            Button.X -> { HandbookUi.ask(); true }
            Button.L1, Button.R1, Button.Y -> { Sounds.error(); true }
            else -> false
        }
    }
    ToolScaffold(app, if (query.isBlank()) null else Tx.p(R.plurals.handbook_hits, hits.size, hits.size), hints = {
        HintStack {
            ButtonHint("A", Tx.s(R.string.handbook_read), Palette.Mint)
            ButtonHint("X", Tx.s(R.string.handbook_search_type), Palette.Sky)
            ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
        }
    }) {
        val keys = listOf("field") + hits.indices.map { "hit:$it:${hits[it].entry.page.slug}:${hits[it].entry.anchor}" }
        val target = rememberFocusTarget(SEARCH, keys)
        val state = rememberRouteListState(SEARCH)
        KeepInView(state, keys.indexOf(target))
        LazyColumn(
            Modifier.fillMaxSize().fadingEdges(state), state = state,
            contentPadding = PaddingValues(horizontal = FocusRoomSide, vertical = FocusRoom), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item("field") { SearchBar(Modifier.takesFocus(SEARCH, "field", target == "field"), query) { HandbookUi.ask() } }
            if (search == null && query.isNotBlank()) item("wait") { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { Pip(44.dp, mood = 1) } }
            else if (query.isNotBlank() && hits.isEmpty()) item("none") {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Pip(56.dp, mood = 3)
                    Spacer(Modifier.height(8.dp))
                    Text(Tx.s(R.string.handbook_search_none, query), style = MaterialTheme.typography.bodyLarge, color = Palette.Muted, textAlign = TextAlign.Center)
                }
            }
            itemsIndexed(hits, key = { i, _ -> keys[i + 1] }) { i, h ->
                SearchHit(h, index?.sectionEn(h.entry.page.slug), Modifier.takesFocus(SEARCH, keys[i + 1], target == keys[i + 1]))
            }
        }
    }
}

@Composable
private fun SearchHit(h: HbSearch.Hit, sectionEn: String?, modifier: Modifier) {
    val tint = sectionTint(sectionEn)
    val accent = Palette.readable(tint)
    val snippet = remember(h) {
        buildAnnotatedString {
            append(h.snippet)
            for (m in h.marks) if (m.last < h.snippet.length) addStyle(SpanStyle(color = accent, fontWeight = FontWeight.ExtraBold), m.first, m.last + 1)
        }
    }
    FocusCard(
        modifier.fillMaxWidth(), glow = tint, shape = RoundedCornerShape(16.dp), entry = true,
        onClick = { HandbookUi.go(h.entry.page.slug, h.entry.anchor) },
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
            GlyphChip(sectionGlyph(sectionEn), tint, 30.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    listOf(h.entry.page.title, h.entry.heading).filter { it.isNotBlank() }.joinToString("  ›  "),
                    style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(snippet, style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// --- A page ----------------------------------------------------------------------------------------------------------

/** What the reader lists: the page's blocks, with each table split into its rows so a row can be jumped to. */
private sealed interface HbPart {
    data object Hero : HbPart
    data class Block(val block: HbBlock, val index: Int) : HbPart
    data class Head(val table: HbBlock.Table, val weights: List<Float>) : HbPart
    data class TableRow(val table: HbBlock.Table, val row: Int, val weights: List<Float>, val block: Int) : HbPart
}

/** Something on the page ◀▶ can pick and A opens: a link, a fold or a picture, in the item it is drawn in. */
private data class HbTarget(val item: Int, val link: Int = -1, val fold: Int = -1, val image: HbImage? = null)

private class HbReader(val page: HbPage) {
    val parts: List<HbPart>
    /** Heading id → item. */
    val anchors = HashMap<String, Int>()
    /** Fold → the heading ids inside it. */
    val foldIds = HashMap<Int, Set<String>>()
    /** Top-level block → its first item. */
    private val blockItem = HashMap<Int, Int>()

    init {
        val out = ArrayList<HbPart>()
        out += HbPart.Hero
        page.blocks.forEachIndexed { i, b ->
            blockItem[i] = out.size
            when (b) {
                is HbBlock.Table -> {
                    val w = weights(b)
                    out += HbPart.Head(b, w)
                    b.rows.indices.forEach { r -> out += HbPart.TableRow(b, r, w, i) }
                }
                else -> {
                    if (b is HbBlock.Heading) anchors[b.id] = out.size
                    if (b is HbBlock.Fold) {
                        val ids = HashSet<String>()
                        collectIds(b.blocks, ids)
                        foldIds[b.id] = ids
                        for (id in ids) anchors.putIfAbsent(id, out.size)
                    }
                    out += HbPart.Block(b, i)
                }
            }
        }
        parts = out
    }

    private fun collectIds(blocks: List<HbBlock>, into: MutableSet<String>) {
        for (b in blocks) when (b) {
            is HbBlock.Heading -> into += b.id
            is HbBlock.Fold -> collectIds(b.blocks, into)
            is HbBlock.Items -> b.items.forEach { collectIds(it.blocks, into) }
            is HbBlock.Quote -> collectIds(b.blocks, into)
            is HbBlock.Callout -> collectIds(b.blocks, into)
            else -> Unit
        }
    }

    /** The item [anchor] (a heading id or "row:<block>:<row>") is drawn in. */
    fun item(anchor: String): Int? {
        if (anchor.startsWith("row:")) return page.rowOf(anchor)?.let { (b, r) -> blockItem[b]?.plus(1 + r) }
        return anchors[anchor]
    }

    /** The fold holding [anchor], to open it. */
    fun foldOf(anchor: String): Int? = foldIds.entries.firstOrNull { anchor in it.value }?.key

    /** Every target in reading order, with [open] folds' insides. */
    fun targets(open: Set<Int>): List<HbTarget> {
        val out = ArrayList<HbTarget>()
        parts.forEachIndexed { i, p ->
            when (p) {
                HbPart.Hero -> inlineTargets(page.lede, i, out)
                is HbPart.Block -> blockTargets(p.block, i, open, out)
                is HbPart.Head -> p.table.head.forEach { inlineTargets(it, i, out) }
                is HbPart.TableRow -> p.table.rows[p.row].forEach { inlineTargets(it, i, out) }
            }
        }
        return out
    }

    private fun inlineTargets(inls: List<Inl>, item: Int, out: MutableList<HbTarget>) {
        for (x in inls) {
            val l = (x as? Inl.Text)?.link ?: (x as? Inl.Key)?.link ?: -1
            if (l >= 0 && out.none { it.item == item && it.link == l }) out += HbTarget(item, link = l)
        }
    }

    private fun blockTargets(b: HbBlock, item: Int, open: Set<Int>, out: MutableList<HbTarget>) {
        when (b) {
            is HbBlock.Heading -> inlineTargets(b.text, item, out)
            is HbBlock.Para -> inlineTargets(b.text, item, out)
            is HbBlock.Items -> b.items.forEach { it.blocks.forEach { x -> blockTargets(x, item, open, out) } }
            is HbBlock.Quote -> b.blocks.forEach { blockTargets(it, item, open, out) }
            is HbBlock.Callout -> b.blocks.forEach { blockTargets(it, item, open, out) }
            is HbBlock.Table -> { b.head.forEach { inlineTargets(it, item, out) }; b.rows.forEach { r -> r.forEach { inlineTargets(it, item, out) } } }
            is HbBlock.Shots -> b.images.forEach { if (it.asset != null) out += HbTarget(item, image = it) }
            is HbBlock.Fold -> {
                out += HbTarget(item, fold = b.id)
                if (b.id in open) b.blocks.forEach { blockTargets(it, item, open, out) }
            }
            else -> Unit
        }
    }

    /** The heading the reader is under at [item]. */
    fun headingAt(item: Int): String? {
        var best: String? = null
        var bestAt = -1
        for (h in page.headings) {
            val at = anchors[h.id] ?: continue
            if (at <= item && at > bestAt) { best = h.id; bestAt = at }
        }
        return best
    }

    /** The picture nearest [item] going back, or the first one after it. */
    fun pictureAt(first: Int, last: Int): HbImage? {
        for (i in first..last) ((parts.getOrNull(i) as? HbPart.Block)?.block as? HbBlock.Shots)?.images?.firstOrNull { it.asset != null }?.let { return it }
        for (i in first downTo 0) ((parts.getOrNull(i) as? HbPart.Block)?.block as? HbBlock.Shots)?.images?.firstOrNull { it.asset != null }?.let { return it }
        return null
    }

    companion object {
        /** Column widths from how much each column says: the long "What it does" column gets the most. */
        fun weights(t: HbBlock.Table): List<Float> = t.head.indices.map { k ->
            val longest = (t.rows.map { HandbookMd.plain(it.getOrNull(k).orEmpty()).length } + HandbookMd.plain(t.head[k]).length).maxOrNull() ?: 1
            kotlin.math.sqrt(longest.toFloat()).coerceIn(3f, 22f)
        }
    }
}

private const val PAGE = "hb:page"

@Composable
private fun PageView(slug: String, lang: String, active: Boolean) {
    val ctx = LocalContext.current
    val loaded by produceState<Pair<HbReader, Map<String, Float>>?>(null, slug, lang) {
        value = withContext(Dispatchers.IO) {
            val p = Handbook.page(slug, lang) ?: return@withContext null
            val aspects = HashMap<String, Float>()
            fun walk(bs: List<HbBlock>) {
                for (b in bs) when (b) {
                    is HbBlock.Shots -> b.images.forEach { im -> im.asset?.let { a -> Handbook.aspect(a)?.let { aspects[a] = it } } }
                    is HbBlock.Fold -> walk(b.blocks)
                    is HbBlock.Items -> b.items.forEach { walk(it.blocks) }
                    is HbBlock.Callout -> walk(b.blocks)
                    is HbBlock.Quote -> walk(b.blocks)
                    else -> Unit
                }
            }
            walk(p.blocks)
            HbReader(p) to aspects
        }
    }
    val index = rememberIndex(lang)
    val pair = loaded
    if (pair == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Pip(56.dp, mood = 1) }
        return
    }
    val (reader, aspects) = pair
    val page = reader.page
    val sectionEn = index?.sectionEn(slug) ?: Handbook.sectionOf(slug)
    val tint = sectionTint(sectionEn)
    // Where to start: a jump asked for, the place this page was left at, or its top.
    val saved = remember(slug) { HandbookUi.pendingPlace ?: Handbook.Places.of(slug).takeIf { HandbookUi.pending == null } }
    val state = rememberLazyListState(saved?.item ?: 0, saved?.offset ?: 0)
    val scope = rememberCoroutineScope()
    var open by remember(slug) { mutableStateOf(emptySet<Int>()) }
    var cursor by remember(slug) { mutableStateOf<HbTarget?>(null) }
    var flash by remember(slug) { mutableStateOf(-1) }
    val targets = remember(reader, open) { reader.targets(open) }
    val room = with(LocalDensity.current) { 18.dp.toPx() }

    DisposableEffect(reader) {
        HandbookUi.page = page
        HandbookUi.placeNow = { Handbook.Place(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset) }
        onDispose {
            Handbook.Places.set(slug, Handbook.Place(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset))
            HandbookUi.placeNow = { null }
        }
    }
    // Jumps: a heading, a setting's row, or (empty) the top; a place to come back to.
    LaunchedEffect(reader) {
        // Links name headings by their English ids, so a translated page looks them up in the English one.
        val english = if (page.lang == "en") null else withContext(Dispatchers.IO) { Handbook.page(slug, "en") }
        snapshotFlow { HandbookUi.pending }.collect { asked ->
            if (asked == null) return@collect
            val anchor = english?.let { page.localAnchor(asked, it) } ?: asked
            HandbookUi.pending = null
            HandbookUi.pendingPlace = null
            val at = if (anchor.isEmpty()) 0 else reader.item(anchor)
            if (at == null) { state.scrollToItem(0); return@collect }
            reader.foldOf(anchor)?.let { open = open + it }
            state.scrollToItem(at)
            if (at > 0) state.scrollBy(-room)
            flash = at
            cursor = null
            scope.launch { kotlinx.coroutines.delay(2200); if (flash == at) flash = -1 }
        }
    }
    HandbookUi.pendingPlace?.let { p -> LaunchedEffect(p) { HandbookUi.pendingPlace = null; state.scrollToItem(p.item, p.offset) } }
    // What the bottom screen follows, the place kept as you read, and a pick that scrolls away is let go.
    LaunchedEffect(reader) {
        snapshotFlow { state.firstVisibleItemIndex to (state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) }.collectLatest { (first, last) ->
            HandbookUi.heading = reader.headingAt(first + 1)
            HandbookUi.picture = reader.pictureAt(first, last)
            val c = cursor
            if (c != null && (c.item < first || c.item > last)) cursor = null
            kotlinx.coroutines.delay(600)
            Handbook.Places.set(slug, Handbook.Place(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset))
        }
    }

    fun follow(link: HbLink) {
        when (link) {
            is HbLink.Page -> if (link.slug in Handbook.slugs()) HandbookUi.go(link.slug, link.anchor) else { Sounds.error(); Toasts.show(Tx.s(R.string.handbook_missing)) }
            is HbLink.Web -> openWeb(ctx, link.url)
        }
    }

    fun activate(t: HbTarget) {
        when {
            t.link >= 0 -> page.links.getOrNull(t.link)?.let { follow(it) }
            t.fold >= 0 -> { open = if (t.fold in open) open - t.fold else open + t.fold; Sounds.toggle() }
            t.image != null -> { HandbookUi.viewer = t.image; HandbookUi.bottomPicture = true }
        }
    }

    fun pick(by: Int) {
        val info = state.layoutInfo
        val first = info.visibleItemsInfo.firstOrNull()?.index ?: return
        val last = info.visibleItemsInfo.lastOrNull()?.index ?: return
        val inView = targets.filter { it.item in first..last }
        if (inView.isEmpty()) { cursor = null; Sounds.error(); return }
        val at = cursor?.let { inView.indexOf(it) } ?: -1
        val next = when {
            at < 0 -> if (by > 0) inView.first() else inView.last()
            else -> inView.getOrNull(at + by)
        }
        if (next == null) { Sounds.error(); return }
        cursor = next
        Sounds.move()
        // A pick half off the screen comes into view.
        val shown = info.visibleItemsInfo.firstOrNull { it.index == next.item }
        if (shown != null && (shown.offset < 0 || shown.offset + shown.size > info.viewportEndOffset)) scope.launch { state.animateScrollToItem(next.item) }
    }

    fun scroll(by: Float) = scope.launch { if (Motion.style == AnimationStyle.Off) state.scrollBy(by) else state.animateScrollBy(by) }

    InterceptButtons(active && HandbookUi.viewer == null) { b ->
        when (b) {
            Button.L1, Button.R1 -> { if (HandbookUi.turn(if (b == Button.R1) 1 else -1)) Sounds.page() else Sounds.error(); true }
            Button.L2 -> { scroll(-state.layoutInfo.viewportSize.height * 0.85f); true }
            Button.R2 -> { scroll(state.layoutInfo.viewportSize.height * 0.85f); true }
            // Start, as in the manual reader (Go to): where to go on this page, and the buttons the side leaves out.
            // Y does the same, as it always has.
            Button.Start, Button.Y -> { HandbookUi.contents = !HandbookUi.contents; Sounds.select(); true }
            Button.X -> { HandbookUi.search(); true }
            Button.Select -> { HandbookUi.bottomPicture = !HandbookUi.bottomPicture; Sounds.toggle(); true }
            else -> false
        }
    }

    val pageDirection = if (page.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    Row(Modifier.fillMaxSize().padding(start = 22.dp, end = 10.dp, bottom = 6.dp)) {
        PageSide(page, sectionEn, tint, state, reader, cursor, Modifier.width(178.dp).fillMaxHeight())
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).fillMaxHeight().padding(top = 6.dp).clip(RoundedCornerShape(22.dp)).background(Palette.Card.copy(alpha = 0.78f))) {
            if (HandbookUi.contents) {
                ContentsList(page, reader, tint, active) { id ->
                    HandbookUi.contents = false
                    HandbookUi.pending = id
                }
                return@Box
            }
            CompositionLocalProvider(LocalLayoutDirection provides pageDirection) {
                val reading = Modifier.fillMaxSize().takesFocus(PAGE, slug, true).onPreviewKeyEvent { e ->
                    val k = e.key
                    val select = k == Key.DirectionCenter || k == Key.Enter || k == Key.NumPadEnter || k == Key.ButtonA
                    // A picture shown big takes the buttons: A puts it away, the rest wait.
                    if (HandbookUi.viewer != null) { if (select && e.type == KeyEventType.KeyUp) HandbookUi.viewer = null; return@onPreviewKeyEvent true }
                    val nav = k == Key.DirectionUp || k == Key.DirectionDown || k == Key.DirectionLeft || k == Key.DirectionRight
                    if (!select && !nav) return@onPreviewKeyEvent false
                    if (k == Key.DirectionUp && !state.canScrollBackward) return@onPreviewKeyEvent false
                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent true
                    when (k) {
                        Key.DirectionUp -> scroll(-state.layoutInfo.viewportSize.height * 0.4f)
                        Key.DirectionDown -> if (state.canScrollForward) scroll(state.layoutInfo.viewportSize.height * 0.4f) else Sounds.error()
                        Key.DirectionLeft, Key.DirectionRight -> pick(e.sideStep())
                        else -> cursor?.let { activate(it) } ?: Sounds.error()
                    }
                    true
                }.focusable()
                LazyColumn(
                    reading.fadingEdges(state), state = state,
                    contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 48.dp),
                ) {
                    itemsIndexed(reader.parts, key = { i, _ -> i }) { i, p ->
                        val look = HbLook(tint, cursor?.takeIf { it.item == i }, open, aspects, ::follow) { activate(it) }
                        Flashing(flash == i, tint) {
                            when (p) {
                                HbPart.Hero -> Hero(page, sectionEn, tint, look)
                                is HbPart.Block -> Box(Modifier.padding(vertical = blockGap(p.block))) { BlockView(p.block, look, i) }
                                is HbPart.Head -> TableHead(p.table, p.weights, tint, look)
                                is HbPart.TableRow -> TableRowView(p.table, p.row, p.weights, tint, look, last = p.row == p.table.rows.lastIndex)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** How a part is drawn: the page's colour, the pick in it (if any), the open folds and the pictures' shapes. */
private class HbLook(
    val tint: Color,
    val cursor: HbTarget?,
    val open: Set<Int>,
    val aspects: Map<String, Float>,
    val follow: (HbLink) -> Unit,
    val activate: (HbTarget) -> Unit,
)

private fun blockGap(b: HbBlock): Dp = when (b) {
    is HbBlock.Heading -> 0.dp
    is HbBlock.Shots -> 10.dp
    else -> 6.dp
}

/** A jump's landing: the part glows in the page's colour for a moment. */
@Composable
private fun Flashing(on: Boolean, tint: Color, content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(on) {
        if (!on) return@LaunchedEffect
        a.snapTo(0f); a.animateTo(1f, tween(220)); kotlinx.coroutines.delay(900); a.animateTo(0f, tween(700))
    }
    Box(Modifier.fillMaxWidth().background(tint.copy(alpha = 0.22f * a.value), RoundedCornerShape(10.dp))) { content() }
}

/** A side card's hints, one per line, 10 dp apart so neither the chips nor their touch targets meet. */
@Composable
private fun HintStack(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

/** Two buttons that do the same thing either way (L1 R1, L2 R2), each pressed by its own chip, then the label. */
@Composable
private fun PairHint(a: String, b: String, label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ButtonHint(a, "", color)
        Spacer(Modifier.width(6.dp))
        ButtonHint(b, label, color)
    }
}

/** The buttons the side leaves out, under the contents: found where Start already took you. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreButtons(modifier: Modifier = Modifier) {
    val dual = LaunchDisplay.dualScreen(LocalContext.current)
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ButtonHint("▲▼", Tx.s(R.string.handbook_scroll), Palette.Sky)
        PairHint("L2", "R2", Tx.s(R.string.handbook_screen_jump), Palette.Butter)
        ButtonHint("X", Tx.s(R.string.handbook_search_hint), Palette.Sky)
        if (dual) ButtonHint("Select", Tx.s(if (HandbookUi.bottomPicture) R.string.handbook_bottom_contents else R.string.handbook_bottom_picture), Palette.Lavender)
    }
}

@Composable
private fun PageSide(page: HbPage, sectionEn: String?, tint: Color, state: LazyListState, reader: HbReader, cursor: HbTarget?, modifier: Modifier) {
    Column(modifier.padding(top = 10.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(64.dp).floating(7, bob = 3.dp).clip(RoundedCornerShape(17.dp))) { TandemIconTile(TIcon.Handbook, tint) }
        Spacer(Modifier.height(2.dp))
        LegibleSurface(Modifier.fillMaxWidth(), padding = 10.dp) { l ->
            if (sectionEn != null) Text(sectionName(sectionEn, sectionEn), style = MaterialTheme.typography.labelLarge, color = l.accent(tint), maxLines = 1)
            val heading = HandbookUi.heading?.let { page.heading(it)?.text } ?: page.title
            Text(heading, style = MaterialTheme.typography.titleSmall, color = l.text, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            // How far through: kept while the contents cover the page (the list is away then).
            val kept = remember(reader) { androidx.compose.runtime.mutableFloatStateOf(0f) }
            val live = if (state.layoutInfo.totalItemsCount == 0) null else {
                val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                if (!state.canScrollForward) 1f else (last / reader.parts.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            }
            androidx.compose.runtime.SideEffect { if (live != null) kept.floatValue = live }
            val progress = live ?: kept.floatValue
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Palette.Muted.copy(alpha = 0.25f))) {
                Box(Modifier.fillMaxWidth(progress).height(4.dp).background(tint))
            }
            Spacer(Modifier.height(4.dp))
            Text(Tx.p(R.plurals.handbook_minutes, page.minutes, page.minutes), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1)
        }
        Spacer(Modifier.weight(1f))
        // Four hints: picking (or what A does with the pick), turning, the contents, back. The rest wait under the contents.
        LegibleSurface(Modifier.fillMaxWidth(), padding = 12.dp) {
            HintStack {
                if (cursor == null) ButtonHint("◀▶", Tx.s(R.string.handbook_pick), Palette.Sky)
                else ButtonHint(
                    "A", Tx.s(
                        when {
                            cursor.fold >= 0 -> R.string.handbook_fold
                            cursor.image != null -> R.string.handbook_show_picture
                            else -> R.string.handbook_follow
                        },
                    ), Palette.Mint,
                )
                PairHint("L1", "R1", Tx.s(R.string.handbook_turn), Palette.Butter)
                ButtonHint("Start", Tx.s(R.string.handbook_contents), Palette.Peach)
                ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
            }
        }
    }
}

@Composable
private fun Hero(page: HbPage, sectionEn: String?, tint: Color, look: HbLook) {
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clip(RoundedCornerShape(50)).background(tint.copy(alpha = 0.2f)).padding(horizontal = 10.dp, vertical = 3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp)) { GlyphIcon(sectionGlyph(sectionEn), Palette.readable(tint)) }
                    if (sectionEn != null) {
                        Spacer(Modifier.width(6.dp))
                        Text(sectionName(sectionEn, sectionEn), style = MaterialTheme.typography.labelMedium, color = Palette.readable(tint), maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(page.title, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 26.sp, lineHeight = 32.sp, textAlign = TextAlign.Start), color = Palette.Text)
        if (page.lede.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            RichText(page.lede, Reading.copy(fontSize = 16.sp, lineHeight = 24.sp, color = Palette.Muted), look)
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(tint.copy(alpha = 0.5f)))
    }
}

private val Reading: TextStyle
    @Composable get() = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 23.sp, textAlign = TextAlign.Start, color = Palette.Text)

@Composable
private fun BlockView(b: HbBlock, look: HbLook, item: Int) {
    val body = Reading
    when (b) {
        is HbBlock.Heading -> {
            val style = when (b.level) {
                1, 2 -> MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp, lineHeight = 27.sp)
                3 -> MaterialTheme.typography.titleLarge.copy(fontSize = 17.sp, lineHeight = 23.sp)
                else -> MaterialTheme.typography.titleMedium
            }.copy(textAlign = TextAlign.Start, color = if (b.level <= 2) Palette.Text else Palette.readable(look.tint))
            Row(Modifier.padding(top = if (b.level <= 2) 18.dp else 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (b.level <= 2) { Box(Modifier.width(4.dp).height(22.dp).clip(RoundedCornerShape(2.dp)).background(look.tint)); Spacer(Modifier.width(10.dp)) }
                RichText(b.text, style, look)
            }
        }
        is HbBlock.Para -> RichText(b.text, body, look)
        is HbBlock.Items -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            b.items.forEachIndexed { n, it ->
                Row {
                    val mark = when {
                        it.task == true -> "☑"
                        it.task == false -> "☐"
                        b.ordered -> "${b.start + n}."
                        else -> "•"
                    }
                    Text(mark, Modifier.widthIn(min = 22.dp).padding(end = 4.dp), style = body.copy(color = Palette.readable(look.tint), fontWeight = FontWeight.ExtraBold))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) { it.blocks.forEach { x -> BlockView(x, look, item) } }
                }
            }
        }
        is HbBlock.Quote -> Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(3.dp).fillMaxHeight().background(Palette.Lavender, RoundedCornerShape(2.dp)))
            Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { b.blocks.forEach { BlockView(it, look, item) } }
        }
        is HbBlock.Callout -> Callout(b, look, item)
        is HbBlock.Code -> {
            val side = rememberScrollState()
            Text(
                b.text,
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Palette.NightDeep.copy(alpha = 0.6f)).padding(horizontal = 12.dp, vertical = 10.dp)
                    .horizontalScroll(side),
                style = body.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 18.sp), softWrap = false,
            )
        }
        is HbBlock.Table -> Column {
            val w = HbReader.weights(b)
            TableHead(b, w, look.tint, look)
            b.rows.indices.forEach { TableRowView(b, it, w, look.tint, look, it == b.rows.lastIndex) }
        }
        is HbBlock.Shots -> Shots(b, look, item)
        is HbBlock.Fold -> Fold(b, look, item)
        HbBlock.Rule -> Box(Modifier.padding(vertical = 8.dp).fillMaxWidth().height(1.dp).background(Palette.Muted.copy(alpha = 0.3f)))
    }
}

@Composable
private fun Callout(b: HbBlock.Callout, look: HbLook, item: Int) {
    val (color, glyph, label) = when (b.kind) {
        "tip" -> Triple(Palette.Mint, Glyph.Sparkle, R.string.handbook_tip)
        "important" -> Triple(Palette.Lavender, Glyph.Star, R.string.handbook_important)
        "warning" -> Triple(Palette.Butter, Glyph.Bell, R.string.handbook_warning)
        "caution" -> Triple(Palette.Peach, Glyph.Shield, R.string.handbook_caution)
        else -> Triple(Palette.Sky, Glyph.Info, R.string.handbook_note)
    }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(color.copy(alpha = 0.13f)).height(IntrinsicSize.Min)) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(color))
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(16.dp)) { GlyphIcon(glyph, Palette.readable(color)) }
                Spacer(Modifier.width(6.dp))
                Text(Tx.s(label), style = MaterialTheme.typography.labelLarge, color = Palette.readable(color), maxLines = 1)
            }
            b.blocks.forEach { BlockView(it, look, item) }
        }
    }
}

@Composable
private fun Fold(b: HbBlock.Fold, look: HbLook, item: Int) {
    val open = b.id in look.open
    val picked = look.cursor?.fold == b.id
    val ring = if (picked) Palette.readable(look.tint) else Palette.Muted.copy(alpha = 0.3f)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(if (picked) 2.dp else 1.dp, ring, RoundedCornerShape(14.dp)).background(Palette.NightDeep.copy(alpha = 0.18f))) {
        Row(
            Modifier.fillMaxWidth().clickable { look.activate(HbTarget(item, fold = b.id)) }.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(if (open) "▾" else "▸", style = MaterialTheme.typography.titleMedium, color = Palette.readable(look.tint)) // tx-ok: arrows
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) { RichText(b.summary, Reading.copy(fontWeight = FontWeight.Bold), look) }
        }
        if (open) Column(Modifier.padding(start = 14.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            b.blocks.forEach { BlockView(it, look, item) }
        }
    }
}

// --- Tables ------------------------------------------------------------------------------------------------------------

@Composable
private fun TableHead(t: HbBlock.Table, weights: List<Float>, tint: Color, look: HbLook) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)).background(tint.copy(alpha = 0.22f))
            .padding(horizontal = 6.dp, vertical = 7.dp),
    ) {
        t.head.forEachIndexed { k, cell ->
            Box(Modifier.weight(weights[k]).padding(horizontal = 6.dp)) {
                RichText(cell, MaterialTheme.typography.labelLarge.copy(textAlign = cellAlign(t.align.getOrNull(k)), color = Palette.Text), look)
            }
        }
    }
}

@Composable
private fun TableRowView(t: HbBlock.Table, r: Int, weights: List<Float>, tint: Color, look: HbLook, last: Boolean) {
    val shape = if (last) RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp) else RoundedCornerShape(0.dp)
    Row(
        Modifier.fillMaxWidth().padding(bottom = if (last) 8.dp else 0.dp).clip(shape)
            .background(if (r % 2 == 0) Palette.NightDeep.copy(alpha = 0.22f) else Palette.NightDeep.copy(alpha = 0.1f))
            .padding(horizontal = 6.dp, vertical = 7.dp),
    ) {
        t.rows[r].forEachIndexed { k, cell ->
            Box(Modifier.weight(weights[k]).padding(horizontal = 6.dp)) {
                // The setting's name reads as a name; the rest as text.
                val style = Reading.copy(fontSize = 13.sp, lineHeight = 19.sp, textAlign = cellAlign(t.align.getOrNull(k)))
                val name = if (t.head.size >= 4) 1 else 0
                RichText(cell, when (k) { name -> style.copy(fontWeight = FontWeight.Bold); 0 -> style.copy(color = Palette.Muted); else -> style }, look)
            }
        }
    }
}

private fun cellAlign(a: Int?): TextAlign = when (a) {
    1 -> TextAlign.Center
    2 -> TextAlign.End
    else -> TextAlign.Start
}

// --- Pictures ----------------------------------------------------------------------------------------------------------

@Composable
private fun Shots(b: HbBlock.Shots, look: HbLook, item: Int) {
    val shown = b.images
    val aspects = shown.map { im -> im.asset?.let { look.aspects[it] } ?: (16f / 9f) }
    // A lone bottom-screen picture (taller than wide-screen) doesn't fill the width: it would tower over the page.
    val lone = shown.size == 1 && aspects[0] < 1.4f
    Row(
        Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
    ) {
        shown.forEachIndexed { k, im ->
            Column(if (lone) Modifier.fillMaxWidth(0.55f) else Modifier.weight(aspects[k]), horizontalAlignment = Alignment.CenterHorizontally) {
                Picture(im, aspects[k], look.cursor?.image == im) { look.activate(HbTarget(item, image = im)) }
                im.caption?.let {
                    Spacer(Modifier.height(5.dp))
                    Text(it, style = MaterialTheme.typography.labelMedium.copy(textAlign = TextAlign.Center), color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun Picture(im: HbImage, aspect: Float, picked: Boolean, modifier: Modifier = Modifier, onTap: () -> Unit) {
    BoxWithConstraints(
        modifier.fillMaxWidth().aspectRatio(aspect).clip(RoundedCornerShape(12.dp))
            .border(if (picked) 3.dp else 1.dp, if (picked) Palette.Text else Palette.Muted.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .background(Palette.NightDeep.copy(alpha = 0.5f)).clickable(onClick = onTap),
        contentAlignment = Alignment.Center,
    ) {
        val px = constraints.maxWidth
        val bmp by produceState<ImageBitmap?>(null, im.asset, px) {
            value = im.asset?.let { a -> withContext(Dispatchers.IO) { Handbook.picture(a, px.coerceAtLeast(64))?.asImageBitmap() } }
        }
        val b = bmp
        if (b != null) Image(b, im.alt, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        else if (im.asset == null) Text(im.alt, Modifier.padding(10.dp), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 4)
    }
}

/** A picture whole, over the screen; B, A or a tap puts it away. */
@Composable
private fun PictureViewer(im: HbImage) {
    InterceptButtons(true, front = true) { true }
    Box(
        Modifier.fillMaxSize().background(Palette.NightDeep.copy(alpha = 0.94f)).clickable { HandbookUi.viewer = null },
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val px = constraints.maxWidth
                val bmp by produceState<ImageBitmap?>(null, im.asset, px) {
                    value = im.asset?.let { a -> withContext(Dispatchers.IO) { Handbook.picture(a, px.coerceAtLeast(64))?.asImageBitmap() } }
                }
                bmp?.let { Image(it, im.alt, Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit) }
            }
            Spacer(Modifier.height(8.dp))
            Text(im.caption ?: im.alt, style = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center), color = Palette.Text, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
        }
    }
}

// --- Contents ----------------------------------------------------------------------------------------------------------

@Composable
private fun ContentsList(page: HbPage, reader: HbReader, tint: Color, active: Boolean, onPick: (String) -> Unit) {
    val route = "hb:contents:${page.slug}"
    val keys = page.headings.map { it.id }
    remember(page.slug) { FocusMemory.remember(route, HandbookUi.heading ?: keys.firstOrNull() ?: "") }
    val target = rememberFocusTarget(route, keys)
    val state = rememberLazyListState()
    KeepInView(state, keys.indexOf(target))
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(18.dp)) { GlyphIcon(Glyph.Rows, Palette.readable(tint)) }
            Spacer(Modifier.width(8.dp))
            Text(Tx.s(R.string.handbook_contents), style = MaterialTheme.typography.titleLarge, maxLines = 1)
            Spacer(Modifier.width(10.dp))
            Text(page.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (keys.isEmpty()) {
            Text(Tx.s(R.string.handbook_no_contents), Modifier.padding(20.dp).weight(1f), style = MaterialTheme.typography.bodyLarge, color = Palette.Muted)
        } else LazyColumn(
            Modifier.fillMaxWidth().weight(1f).fadingEdges(state), state = state,
            contentPadding = PaddingValues(horizontal = FocusRoomSide, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(page.headings, key = { _, h -> h.id }) { _, h ->
                FocusCard(
                    Modifier.fillMaxWidth().padding(start = if (h.level > 2) 22.dp else 0.dp).takesFocus(route, h.id, target == h.id),
                    glow = tint, shape = RoundedCornerShape(12.dp), onClick = { onPick(h.id) },
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (h.id == HandbookUi.heading) Box(Modifier.size(8.dp).clip(CircleShape).background(tint)) else Spacer(Modifier.width(8.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            h.text, style = if (h.level <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                            color = if (h.level <= 2) Palette.Text else Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        // The rest of the reader's buttons, under a hairline, clear of the list's fade.
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(Palette.Muted.copy(alpha = 0.18f)))
        MoreButtons(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 14.dp))
    }
}

// --- Text --------------------------------------------------------------------------------------------------------------

/** A line of the guide: styles, links (tapped, or picked with ◀▶ and opened with A) and keys drawn as buttons. */
@Composable
private fun RichText(inls: List<Inl>, style: TextStyle, look: HbLook, modifier: Modifier = Modifier) {
    val link = Palette.readable(Palette.Sky)
    val picked = look.cursor?.link ?: -1
    val codeBg = Palette.NightDeep.copy(alpha = 0.55f)
    val keys = remember(inls) { inls.filterIsInstance<Inl.Key>().map { it.name }.distinct() }
    val text = remember(inls, picked, link, codeBg) {
        buildAnnotatedString {
            for (x in inls) when (x) {
                is Inl.Text -> {
                    var span = SpanStyle()
                    if (x.style and HbStyle.BOLD != 0) span = span.merge(SpanStyle(fontWeight = FontWeight.ExtraBold))
                    if (x.style and HbStyle.ITALIC != 0) span = span.merge(SpanStyle(fontStyle = FontStyle.Italic))
                    if (x.style and HbStyle.STRIKE != 0) span = span.merge(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    if (x.style and HbStyle.CODE != 0) span = span.merge(SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 0.9.em, background = codeBg))
                    if (x.link >= 0) {
                        val on = x.link == picked
                        val ls = SpanStyle(color = link, textDecoration = TextDecoration.Underline, background = if (on) link.copy(alpha = 0.28f) else Color.Unspecified)
                        withLink(LinkAnnotation.Clickable("l${x.link}", TextLinkStyles(span.merge(ls))) { linkTap(look, x.link) }) { append(x.text) }
                    } else withStyle(span) { append(x.text) }
                }
                is Inl.Key -> appendInlineContent("k:${x.name}", x.name)
                Inl.Break -> append('\n')
                is Inl.Pic -> Unit
            }
        }
    }
    val inline = keys.associate { name ->
        "k:$name" to InlineTextContent(Placeholder(keyWidth(name).em, 1.32.em, PlaceholderVerticalAlign.TextCenter)) { KeyCap(name) }
    }
    Text(text, modifier, style = style, inlineContent = inline)
}

private fun linkTap(look: HbLook, link: Int) {
    look.cursor?.let { if (it.link == link) { look.activate(it); return } }
    look.activate(HbTarget(-1, link = link))
}

/** A key's width in ems: round for a letter or an arrow, a pill for a name. */
private fun keyWidth(name: String): Float = if (name.length <= 1) 1.36f else 0.62f * name.length + 0.95f

/** A key as the controller's button: A B X Y in the prompt style's colours, the D-pad as a cross, the rest as pills. */
@Composable
private fun KeyCap(name: String) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 1.dp, vertical = 1.dp), contentAlignment = Alignment.Center) {
        val h = maxHeight
        val dir = when (name) { "◀" -> 0; "▶" -> 1; "▲" -> 2; "▼" -> 3; else -> -1 }
        if (dir >= 0) {
            DpadKey(dir, Modifier.size(h))
            return@BoxWithConstraints
        }
        val p = Prompts.of(name)
        val face = name in setOf("A", "B", "X", "Y")
        val bg = p.color ?: when (name) {
            "A" -> Palette.Mint
            "B" -> Palette.Peach
            "X" -> Palette.Sky
            "Y" -> Palette.Butter
            else -> Palette.Lavender
        }
        val ink = p.onColor ?: Palette.OnAccent
        val fontSize = with(LocalDensity.current) { (h * 0.56f).toSp() }
        Box(
            Modifier.height(h).let { if (face) it.width(h) else it.fillMaxWidth() }.clip(if (face && !p.square) CircleShape else RoundedCornerShape(h / 2)).background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Text(p.glyph, style = TextStyle(fontSize = fontSize, fontWeight = FontWeight.ExtraBold, color = ink, fontFamily = Nunito), maxLines = 1, softWrap = false)
        }
    }
}

/** A D-pad with one arm lit, for <kbd>◀</kbd> and friends. [dir]: 0 left, 1 right, 2 up, 3 down. */
@Composable
private fun DpadKey(dir: Int, modifier: Modifier) {
    val lit = Palette.readable(Palette.Sky)
    val dim = Palette.Muted.copy(alpha = 0.45f)
    androidx.compose.foundation.Canvas(modifier) {
        val u = size.minDimension
        val arm = u * 0.34f
        val c = Offset(u / 2, u / 2)
        val r = CornerRadius(arm * 0.3f)
        drawRoundRect(dim, Offset(0f, c.y - arm / 2), Size(u, arm), r)
        drawRoundRect(dim, Offset(c.x - arm / 2, 0f), Size(arm, u), r)
        when (dir) {
            0 -> drawRoundRect(lit, Offset(0f, c.y - arm / 2), Size(u / 2, arm), r)
            1 -> drawRoundRect(lit, Offset(u / 2, c.y - arm / 2), Size(u / 2, arm), r)
            2 -> drawRoundRect(lit, Offset(c.x - arm / 2, 0f), Size(arm, u / 2), r)
            else -> drawRoundRect(lit, Offset(c.x - arm / 2, u / 2), Size(arm, u / 2), r)
        }
    }
}

/** Opens [url] in the browser, on the top screen. */
private fun openWeb(ctx: android.content.Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val host = Uri.parse(url).host.orEmpty().removePrefix("www.")
    val opened = runCatching { ctx.startActivity(intent, LaunchDisplay.appOptions(ctx, bottom = false)) }.isSuccess
    if (opened) Sounds.select() else { Sounds.error(); Toasts.show(Tx.s(R.string.handbook_no_browser, host)) }
}

// --- The bottom screen ---------------------------------------------------------------------------------------------------

/**
 * The bottom screen while the Handbook is open: on a page, its contents (the heading being read lit, a tap jumps)
 * or the picture being read, Select or a tap on the chips switching; elsewhere, Pip reading.
 */
@Composable
fun HandbookBottomView() {
    val page = HandbookUi.page
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (page == null) {
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(132.dp).floating(3, bob = 5.dp).clip(RoundedCornerShape(34.dp))) { TandemIconTile(TIcon.Handbook, Palette.Lavender) }
            }
            LegibleSurface(Modifier.fillMaxWidth(), padding = 14.dp) { l ->
                Text(Tx.s(R.string.handbook_title), style = MaterialTheme.typography.headlineSmall, color = l.text, maxLines = 1)
                Text(Tx.s(R.string.handbook_bottom_idle), style = MaterialTheme.typography.bodyMedium, color = l.muted)
            }
            Spacer(Modifier.weight(1f))
            return@Column
        }
        val picture = HandbookUi.viewer ?: HandbookUi.picture
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(page.title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BottomChip(Tx.s(R.string.handbook_contents), !HandbookUi.bottomPicture, Palette.Peach) { HandbookUi.bottomPicture = false }
            BottomChip(Tx.s(R.string.handbook_picture), HandbookUi.bottomPicture, Palette.Sky) { HandbookUi.bottomPicture = true }
        }
        val pageDirection = if (page.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(18.dp)).background(Palette.Card.copy(alpha = 0.78f))) {
            CompositionLocalProvider(LocalLayoutDirection provides pageDirection) {
                if (HandbookUi.bottomPicture) BottomPicture(picture) else BottomContents(page)
            }
        }
    }
}

@Composable
private fun BottomChip(text: String, on: Boolean, color: Color, onTap: () -> Unit) {
    Box(
        Modifier.height(36.dp).clip(RoundedCornerShape(50)).background(if (on) color.copy(alpha = 0.32f) else color.copy(alpha = 0.1f)).clickable(onClick = onTap)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelLarge, color = if (on) Palette.Text else Palette.readable(color), maxLines = 1) }
}

@Composable
private fun BottomContents(page: HbPage) {
    val state = rememberLazyListState()
    val now = HandbookUi.heading
    LaunchedEffect(now) { page.headings.indexOfFirst { it.id == now }.takeIf { it >= 0 }?.let { state.animateScrollToItem((it - 2).coerceAtLeast(0)) } }
    if (page.headings.isEmpty()) {
        Text(Tx.s(R.string.handbook_no_contents), Modifier.padding(18.dp), style = MaterialTheme.typography.bodyLarge, color = Palette.Muted)
        return
    }
    LazyColumn(Modifier.fillMaxSize().fadingEdges(state), state = state, contentPadding = PaddingValues(vertical = 10.dp)) {
        itemsIndexed(page.headings, key = { _, h -> h.id }) { _, h ->
            val on = h.id == now
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable { HandbookUi.contents = false; HandbookUi.pending = h.id }
                    .background(if (on) Palette.Lavender.copy(alpha = 0.18f) else Color.Transparent)
                    .padding(start = if (h.level > 2) 34.dp else 16.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(width = 4.dp, height = 22.dp).clip(RoundedCornerShape(2.dp)).background(if (on) Palette.Lavender else Color.Transparent))
                Spacer(Modifier.width(10.dp))
                Text(
                    h.text, style = (if (h.level <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge).copy(textAlign = TextAlign.Start),
                    color = if (on || h.level <= 2) Palette.Text else Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BottomPicture(im: HbImage?) {
    if (im?.asset == null) {
        Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Pip(64.dp, mood = 2)
            Spacer(Modifier.height(8.dp))
            Text(Tx.s(R.string.handbook_no_picture), style = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center), color = Palette.Muted)
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val px = constraints.maxWidth
            val bmp by produceState<ImageBitmap?>(null, im.asset, px) {
                value = withContext(Dispatchers.IO) { Handbook.picture(im.asset, px.coerceAtLeast(64))?.asImageBitmap() }
            }
            bmp?.let { Image(it, im.alt, Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit) }
        }
        Spacer(Modifier.height(8.dp))
        Text(im.caption ?: im.alt, style = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center), color = Palette.Text, maxLines = 4, overflow = TextOverflow.Ellipsis)
    }
}
