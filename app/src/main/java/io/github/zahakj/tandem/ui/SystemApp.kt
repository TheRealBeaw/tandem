package io.github.zahakj.tandem.ui

import android.text.format.Formatter
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.StorageProbe
import io.github.zahakj.tandem.Tx

/*
 * System: a built-in app (BuiltInApps.kt, `tandem:system`) for what the handheld's memory and storage hold and how it
 * runs. Three tabs, L1 / R1 between them: Memory (SystemMemory.kt: every app that runs, Tandem's or not, with Resume
 * and Close), Storage (SystemStorage.kt: what fills the storage, a file browser, cleanup and Delete) and Monitor
 * (SystemMonitor.kt: Tandem Monitor, its middle button and its last crash). The bottom screen shows the
 * highlighted app or file and a breakdown (SystemBottomView, through BottomScreen.kt's Details). Opened from the
 * storage and system monitor widgets (A), Start and search. The pure rules are MemoryMap.kt and StorageMap.kt.
 */

object SystemUi {
    const val ID = "system"
    const val ROUTE = "tool:system"
    const val MEMORY = 0
    const val STORAGE = 1
    // Tandem Monitor (SystemMonitor.kt): frames, GPU, CPU, heat, power, memory.
    const val MONITOR = 2
    private const val TABS = 3

    var tab by mutableIntStateOf(MEMORY)

    /** Opens System on [tab]. */
    fun open(tab: Int) {
        this.tab = tab
        if (Nav.route != Route.Tool(ID)) Nav.go(Route.Tool(ID))
    }

    fun shift(by: Int) { tab = (tab + by + TABS) % TABS; Sounds.page(); Nav.focusTick++ }

    /** Start's line under System: free memory and free storage, read on the spot (both cheap). */
    fun startLine(): String? {
        val mem = io.github.zahakj.tandem.MemoryProbe.meminfo() ?: return null
        val (free, _) = StorageProbe.volume()
        return Tx.s(R.string.system_start_sub, size(mem.available), size(free))
    }

    /**
     * [startLine] as the Start panel shows it: read on a background thread each time the panel opens or is composed
     * ahead ([refreshStartLine]), never while composing (it reads /proc/meminfo and the storage volume).
     */
    var startLineShown by androidx.compose.runtime.mutableStateOf<String?>(null)
        private set

    suspend fun refreshStartLine() {
        val line = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { startLine() }.getOrNull() }
        if (line != startLineShown) startLineShown = line
    }
}

/** What the bottom screen shows while System is open. */
object SystemBottom {
    var active by mutableStateOf(false)
}

internal fun size(bytes: Long): String = Formatter.formatShortFileSize(Tx.context, bytes.coerceAtLeast(0))

/** The colour of a fullness: calm, then butter past three quarters, peach past nine tenths. */
internal fun fullness(f: Float, base: Color): Color = when {
    f >= 0.9f -> Palette.Peach
    f >= 0.75f -> Palette.Butter
    else -> base
}

@Composable
fun SystemScreen() {
    val app = BuiltInApps.byId(SystemUi.ID)!!
    DisposableEffect(Unit) {
        SystemBottom.active = true
        Selection.current = Selected.Home
        onDispose { SystemBottom.active = false }
    }
    InterceptButtons(toolActive(SystemUi.ID)) { b ->
        when (b) {
            Button.L1 -> { SystemUi.shift(-1); true }
            Button.R1 -> { SystemUi.shift(1); true }
            else -> when (SystemUi.tab) { SystemUi.MEMORY -> MemoryPage.button(b); SystemUi.STORAGE -> StoragePage.button(b); else -> false }
        }
    }
    Column(Modifier.fillMaxSize().padding(start = 18.dp, end = 14.dp, bottom = 4.dp)) {
        SystemHeader(app)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AnimatedContent(SystemUi.tab, label = "system-tab", transitionSpec = { fadeIn(Motion.fade(200)) togetherWith fadeOut(Motion.fade(140)) }) { t ->
                when (t) { SystemUi.MEMORY -> MemoryTab(); SystemUi.STORAGE -> StorageTab(); else -> MonitorTab() }
            }
        }
    }
}

@Composable
private fun SystemHeader(app: BuiltInApp) {
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        // The icon and name on one soft pill, so the name reads on any wallpaper (Legible.kt).
        val l = legible()
        Row(Modifier.background(l.surface, RoundedCornerShape(50)).padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(50))) { TandemIconTile(app.icon, app.color) }
            Spacer(Modifier.width(10.dp))
            Text(app.title, style = MaterialTheme.typography.titleLarge, color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(16.dp))
        val tabs = listOf(
            Triple(SystemUi.MEMORY, Tx.s(R.string.system_tab_memory), Glyph.Memory),
            Triple(SystemUi.STORAGE, Tx.s(R.string.system_tab_storage), Glyph.Drive),
            Triple(SystemUi.MONITOR, Tx.s(R.string.system_tab_monitor), Glyph.Chart),
        )
        for ((i, label, glyph) in tabs) {
            val on = SystemUi.tab == i
            // One colour for both, so the filled chip is the one you are on whatever the theme does to Sky and Mint.
            val color = Palette.Accent
            FocusCard(
                Modifier.height(32.dp).padding(end = 8.dp), glow = color, shape = RoundedCornerShape(50), lifts = false,
                onFocus = { Selection.current = Selected.Home },
                onClick = { if (!on) { SystemUi.tab = i; Sounds.page() } },
            ) {
                Row(
                    Modifier.fillMaxHeight().background(if (on) color.copy(alpha = 0.85f) else color.copy(alpha = 0.14f)).padding(start = 10.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(18.dp)) { GlyphIcon(glyph, if (on) Palette.NightDeep else color) }
                    Spacer(Modifier.width(6.dp))
                    FitText(label, MaterialTheme.typography.labelLarge, color = if (on) Palette.NightDeep else color)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        TabSwitchHint(Tx.s(R.string.system_hint_tabs))
    }
}

/** A soft panel the System pages are laid out on. */
@Composable
internal fun SystemPanel(modifier: Modifier, accent: Color, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(22.dp)).background(Palette.Card.copy(alpha = 0.92f))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.18f), Color.Transparent, accent.copy(alpha = 0.05f)))),
        content = content,
    )
}

/** One part of a [Donut] or a [SegmentBar]. */
class Part(val label: String, val bytes: Long, val color: Color)

/** A ring split into [parts] with small gaps, sweeping in; [center] in its middle. */
@Composable
internal fun Donut(parts: List<Part>, modifier: Modifier, stroke: Dp = 22.dp, center: @Composable BoxScope.() -> Unit = {}) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessVeryLow)) }
    val total = parts.sumOf { it.bytes }.coerceAtLeast(1)
    val track = Palette.NightDeep.copy(alpha = 0.7f)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val s = stroke.toPx()
            val d = size.minDimension - s
            val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(s))
            var start = -90f
            val shown = parts.filter { it.bytes > 0 }
            val gap = if (shown.size > 1) 2.2f else 0f
            for (p in shown) {
                val sweep = 360f * p.bytes / total * grow.value
                if (sweep - gap > 0.4f) drawArc(p.color, start + gap / 2, sweep - gap, false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Butt))
                start += sweep
            }
        }
        center()
    }
}

/** A rounded bar split into [parts] (of [total]), from the start side. */
@Composable
internal fun SegmentBar(parts: List<Part>, total: Long, modifier: Modifier) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessVeryLow)) }
    val track = Palette.NightDeep.copy(alpha = 0.75f)
    Canvas(modifier.mirroredInRtl().clip(RoundedCornerShape(50))) {
        drawRect(track)
        var x = 0f
        val t = total.coerceAtLeast(1).toFloat()
        for (p in parts) {
            if (p.bytes <= 0) continue
            val w = size.width * (p.bytes / t) * grow.value
            drawRect(p.color, Offset(x, 0f), Size(w, size.height))
            x += w
            // A hairline between parts, in the track's colour.
            if (w > 3f) drawRect(track, Offset(x - 1.dp.toPx(), 0f), Size(1.dp.toPx(), size.height))
        }
    }
}

/** A dot and a label with its value, for a donut's legend. */
@Composable
internal fun LegendLine(p: Part, total: Long, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(p.color))
        Spacer(Modifier.width(8.dp))
        Text(p.label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val pct = if (total > 0) (p.bytes * 100 / total).toInt() else 0
        Text(Tx.s(R.string.common_percent, pct), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1)
        Spacer(Modifier.width(10.dp))
        Text(size(p.bytes), style = MaterialTheme.typography.labelLarge, color = Palette.readable(p.color), maxLines = 1)
    }
}

/** The bottom screen while System is open: the highlighted app or file, or a breakdown of the tab's whole. */
@Composable
fun SystemBottomView() {
    AnimatedContent(SystemUi.tab, label = "system-bottom", transitionSpec = { fadeIn(Motion.fade(220)) togetherWith fadeOut(Motion.fade(160)) }) { t ->
        Box(Modifier.fillMaxSize().clearOfNowPlaying().clearOfScrapeCard().padding(18.dp)) {
            when (t) {
                // On one card that reads on any wallpaper (Legible.kt); the Monitor tab's glance brings its own cards.
                SystemUi.MEMORY -> LegibleSurface(Modifier.fillMaxSize(), RoundedCornerShape(22.dp), padding = 14.dp) { MemoryBottom() }
                SystemUi.STORAGE -> LegibleSurface(Modifier.fillMaxSize(), RoundedCornerShape(22.dp), padding = 14.dp) { StorageBottom() }
                else -> MonitorBottom()
            }
        }
    }
}

/** A small "label value" pair stacked, for detail cards. */
@Composable
internal fun Fact(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.titleMedium, color = Palette.readable(color), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * How long the bottom screen waits before following the highlight to something new: a moment for a new item, so a
 * highlight passing over (a folder opening, the list landing) changes it once; longer for nothing highlighted, so a
 * highlight between two items never flashes the overview. Null: nothing to wait for. Pure, tested.
 */
object DetailPace {
    const val MOVE_MS = 120L
    const val CLEAR_MS = 400L

    fun waitMs(shown: String?, next: String?): Long? = when {
        next == shown -> null
        next == null -> CLEAR_MS
        else -> MOVE_MS
    }
}

/**
 * [value] once it has stayed put for [DetailPace]'s wait, by its [key]; the same item updated (sizes filling in, a
 * refresh) follows at once, without a new transition.
 */
@Composable
internal fun <T : Any> rememberSettled(value: T?, key: (T) -> String): T? {
    var shown by remember { mutableStateOf(value) }
    val latest by androidx.compose.runtime.rememberUpdatedState(value)
    val k = value?.let(key)
    val sk = shown?.let(key)
    LaunchedEffect(k) {
        val wait = DetailPace.waitMs(sk, k)
        if (wait != null) kotlinx.coroutines.delay(wait)
        shown = latest
    }
    return if (k == sk) value else shown
}
