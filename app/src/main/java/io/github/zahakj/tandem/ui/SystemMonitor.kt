package io.github.zahakj.tandem.ui

import android.app.Activity
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.Dates
import io.github.zahakj.tandem.DateKind
import io.github.zahakj.tandem.MemoryProbe
import io.github.zahakj.tandem.StorageProbe
import kotlin.math.roundToInt
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.monitor.MiddleMode
import io.github.zahakj.tandem.monitor.MonitorLink
import io.github.zahakj.tandem.monitor.MonitorPrefs
import io.github.zahakj.tandem.monitor.Sampler
import io.github.zahakj.tandem.monitor.Snapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Tandem Monitor inside Tandem's own process: System's Monitor tab (the top screen, timing Tandem's own frames and the
 * handheld's numbers while it is open) and the companion's face when the monitor can't have its own window (no
 * permission to draw over apps). Both sample only while they show, through the same Sampler the monitor's process uses.
 */

/** Made-up numbers for the screenshots (app/src/shots, MonitorShot): shown instead of sampling when set. */
internal object MonitorDemo {
    var snap: Snapshot? = null
    /** Free and total storage for the System bottom screen's glance. */
    var disk: Pair<Long, Long>? = null
}

/** A [Sampler] for as long as this is composed and [on]: its newest snapshot. */
@Composable
fun rememberMonitor(target: String?, on: Boolean): Snapshot {
    MonitorDemo.snap?.let { return it }
    val ctx = LocalContext.current
    // From the last sample of the same app, if there is a recent one: the page opens as it was, never on "no game".
    var snap by remember { mutableStateOf(Sampler.recentFor(target) ?: Snapshot(pkg = target)) }
    val sampler = remember { Sampler(ctx) { snap = it; Sampler.keep(it) } }
    DisposableEffect(on, target) {
        sampler.target = target
        if (on) sampler.start() else sampler.stop()
        onDispose { sampler.stop() }
    }
    DisposableEffect(Unit) { onDispose { sampler.shutdown() } }
    return snap
}

/** System's Monitor tab. */
@Composable
internal fun MonitorTab() {
    val ctx = LocalContext.current
    val resumed = rememberResumed()
    val snap = rememberMonitor(ctx.packageName, resumed)
    val settings = MonitorLink.settings
    Row(Modifier.fillMaxSize().padding(top = 8.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        SystemPanel(Modifier.weight(1f).fillMaxHeight(), Palette.Sky) {
            MonitorPanel(snap, settings.copy(debug = true), Modifier.fillMaxSize())
        }
        Column(Modifier.width(230.dp).fillMaxHeight().padding(vertical = FocusRoom), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val route = "system-monitor"
            val target = rememberFocusTarget(route, listOf("show", "size"))
            MonitorAction(Tx.s(R.string.monitor_show_bottom), Palette.Mint, Modifier.takesFocus(route, "show", target == "show")) { showOnBottom(ctx as Activity, null) }
            MonitorAction(Tx.s(R.string.monitor_size) + " · " + Tx.s(if (settings.fpsPill) R.string.common_on else R.string.common_off), Palette.Sky, Modifier.takesFocus(route, "size", target == "size")) {
                MonitorLink.update(ctx) { it.copy(fpsPill = !it.fpsPill) }
                Sounds.toggle(!settings.fpsPill)
            }
            MonitorFacts()
        }
    }
}

@Composable
private fun MonitorAction(text: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    FocusCard(modifier.fillMaxWidth().height(46.dp), glow = color, shape = RoundedCornerShape(50), lifts = false, onClick = onClick) {
        Box(Modifier.fillMaxSize().background(color.copy(alpha = 0.16f)).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
            Text(text, style = MaterialTheme.typography.labelLarge, color = Palette.readable(color), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The middle button's state and the monitor process's last crash. */
@Composable
private fun MonitorFacts() {
    val ctx = LocalContext.current
    val facts by produceState<Pair<String?, Int?>>(null to null) {
        value = withContext(Dispatchers.IO) { MonitorPrefs.lastCrash(ctx) to MonitorPrefs.learnedKey(ctx) }
    }
    val (crash, key) = facts
    val kind = remember { io.github.zahakj.tandem.monitor.MonitorDevice.kind(ctx) }
    val sc = io.github.zahakj.tandem.monitor.Shortcuts.resolve(MonitorLink.settings, kind)
    val mode = io.github.zahakj.tandem.monitor.Shortcuts.middle(MonitorLink.settings, kind)
    val waits = io.github.zahakj.tandem.monitor.Shortcuts.needsService(MonitorLink.settings, kind)
    // On its own card (Legible.kt): this column sits on the wallpaper, and a theme pack's can be bright and busy.
    LegibleSurface(Modifier.fillMaxWidth(), padding = 14.dp) { l ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(Tx.s(R.string.monitor_open_with), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(shortcutLabel(sc, middleLabel(mode)), style = MaterialTheme.typography.titleSmall, color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (waits) {
                Text(
                    Tx.s(if (MonitorLink.healthy()) R.string.monitor_process_ok else if (mode != MiddleMode.Ayn) R.string.monitor_process_down else R.string.monitor_process_down_key),
                    style = MaterialTheme.typography.labelMedium, color = l.accent(if (MonitorLink.healthy()) Palette.Mint else Palette.Peach), maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            if (mode != MiddleMode.Ayn) {
                Text(
                    if (key != null) Tx.s(R.string.monitor_key_learned, key) else Tx.s(R.string.monitor_key_unknown),
                    style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            val crashLine = crash?.let { c ->
                val at = c.lineSequence().firstOrNull()?.toLongOrNull()
                // The second line is the Throwable's toString(), "java.lang.IllegalStateException: Rect(0.0, 0.0 - 0.0, 0.0)":
                // its class's own name, never a piece of its message (whose dots would cut it anywhere).
                val what = crashName(c.lineSequence().drop(1).firstOrNull().orEmpty())
                Tx.s(R.string.monitor_last_crash, at?.let { Dates.main(it, DateKind.Added) } ?: "?", what)
            } ?: Tx.s(R.string.monitor_no_crash)
            Text(crashLine, style = MaterialTheme.typography.labelMedium, color = if (crash != null) l.accent(Palette.Butter) else l.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

internal fun middleLabel(m: MiddleMode): String = Tx.s(
    when (m) {
        MiddleMode.Monitor -> R.string.monitor_middle_monitor
        MiddleMode.Ayn -> R.string.monitor_middle_ayn
        MiddleMode.Split -> R.string.monitor_middle_split
    },
)

/**
 * Shows the monitor's own window on the bottom screen ([display], -1 for the second screen), timing [pkg]. Without the
 * permission to draw over apps it asks Shizuku for it; without Shizuku it says so and [fallback] runs instead.
 */
fun showOnBottom(activity: Activity, pkg: String?, display: Int = -1, fallback: (() -> Unit)? = null) {
    val app = activity.applicationContext
    Thread({
        val ok = MonitorLink.grantOverlay(app)
        activity.runOnUiThread {
            if (ok) MonitorLink.show(app, display, pkg)
            else if (fallback != null) fallback()
            else { Sounds.error(); Toasts.show(Tx.s(R.string.monitor_no_overlay)) }
        }
    }, "tandem-monitor-show").start()
}

/**
 * What the bottom screen shows while System's Monitor tab is open: a live glance at the rest of the handheld, memory
 * used and free, the apps holding the most, and free storage. What the monitor's numbers mean is in the guide
 * (docs/guide/monitor.md), not here.
 */
@Composable
internal fun MonitorBottom() {
    val ctx = LocalContext.current
    // The screenshots (MonitorDemo) keep their made-up figures.
    val demo = MonitorDemo.snap != null
    val mem by produceState(MemoryPage.info ?: MemoryProbe.meminfo()) {
        while (!demo) { kotlinx.coroutines.delay(2_000); value = withContext(Dispatchers.IO) { MemoryProbe.meminfo() } ?: value }
    }
    val disk by produceState(MonitorDemo.disk ?: (0L to 0L)) {
        while (!demo) { value = withContext(Dispatchers.IO) { StorageProbe.volume() }; kotlinx.coroutines.delay(10_000) }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (MemoryPage.rows == null && !MemoryPage.still) withContext(Dispatchers.IO) { runCatching { MemoryPage.load(ctx) } }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        mem?.let { m ->
            Glance(
                Glyph.Memory, Palette.Sky, Tx.s(R.string.system_tab_memory), Tx.s(R.string.monitor_free, size(m.available)), m.usedFraction,
                Tx.s(R.string.system_mem_share, Tx.s(R.string.common_percent, (m.usedFraction * 100).roundToInt()), size(m.total)),
            )
        }
        val top = MemoryPage.rows.orEmpty().filter { it.app.isApp }.sortedByDescending { it.app.rss }.take(4)
        if (top.isNotEmpty()) {
            LegibleSurface(Modifier.fillMaxWidth(), padding = 14.dp) { l ->
                Text(Tx.s(R.string.system_mem_part_apps), style = MaterialTheme.typography.labelLarge, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                for (r in top) {
                    Row(Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(r.title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(10.dp))
                        Text("⁨${size(r.app.rss)}⁩", style = MaterialTheme.typography.labelLarge, color = l.muted, maxLines = 1)
                    }
                }
            }
        }
        val (free, total) = disk
        if (total > 0) {
            Glance(
                Glyph.Drive, Palette.Mint, Tx.s(R.string.system_tab_storage), Tx.s(R.string.monitor_free, size(free)), (total - free).toFloat() / total,
                Tx.s(R.string.system_disk_used_of, size(total - free), size(total)),
            )
        }
    }
}

/** One live figure on the bottom screen: its name, the big value, how full, and one line under it. */
@Composable
private fun Glance(glyph: Glyph, color: Color, title: String, big: String, full: Float, line: String) {
    LegibleSurface(Modifier.fillMaxWidth(), padding = 14.dp) { l ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlyphChip(glyph, l.accent(color, Contrast.LARGE), 34.dp, round = true)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(big, style = MaterialTheme.typography.titleLarge, color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(8.dp))
        SegmentBar(listOf(Part("", (full.coerceIn(0f, 1f) * 1000).toLong(), fullness(full, color))), 1000, Modifier.fillMaxWidth().height(8.dp))
        Spacer(Modifier.height(4.dp))
        Text(line, style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The companion's Monitor view (GameCompanion.MONITOR): Tandem Monitor's panel, its numbers, chips, Controls and bar,
 * drawn in the companion and timing [pkg]. Its Companion button and B go back to the companion (CompanionActivity.monitorBack).
 */
@Composable
internal fun CompanionMonitorFace(info: io.github.zahakj.tandem.CompanionInfo, activity: io.github.zahakj.tandem.CompanionActivity, resumed: Boolean) {
    val snap = rememberMonitor(info.pkg, resumed)
    val hold = remember { io.github.zahakj.tandem.monitor.ReadoutHold() }
    val readout = remember(snap) { hold.next(snap) }
    val playing = remember(info.key) { io.github.zahakj.tandem.monitor.NowPlaying(info.title, info.box, info.pkg, info.start, info.earlier) }
    MonitorTheme { MonitorHub(activity.hub, snap, MonitorLink.settings, lastPress = null, modifier = Modifier.padding(top = 50.dp), playing = playing, readout = readout, ground = false) }
}

/**
 * The frame rate for the companion's tag (Settings › Tandem Monitor › Frame rate while playing) while [fps], and Pip's
 * held face (MoodHold, the Monitor's own) while [mood]: one small sampler timing [pkg] at the mini readout's pace (a
 * SurfaceFlinger read every two seconds, nothing per frame), running while either is wanted. Nulls while off, before a
 * first reading, and for Pip without a way to time frames (no Shizuku: it would only ever look sleepy).
 */
@Composable
internal fun rememberCompanionReadings(pkg: String?, fps: Boolean, mood: Boolean = false): CompanionReadings {
    MonitorDemo.snap?.let { s -> return remember(s, fps, mood) { CompanionReadings(io.github.zahakj.tandem.monitor.ReadoutHold().next(s).takeIf { fps }, s.face.takeIf { mood }) } }
    val ctx = LocalContext.current
    // What the companion last showed for this app, at once: a figure or a face never pops in from nothing (or from a
    // happy Pip to a sleepy one) as the screen opens; the first reading replaces it a moment later.
    var readout by remember { mutableStateOf(CompanionLast.readout.takeIf { CompanionLast.pkg == pkg }) }
    var face by remember { mutableStateOf(CompanionLast.face.takeIf { CompanionLast.pkg == pkg }) }
    val target = androidx.compose.runtime.rememberUpdatedState(pkg)
    val hold = remember { io.github.zahakj.tandem.monitor.ReadoutHold() }
    val sampler = remember { Sampler(ctx) { s ->
            readout = hold.next(s); face = s.face.takeIf { s.access }; Sampler.keep(s)
            CompanionLast.pkg = target.value; CompanionLast.readout = readout; CompanionLast.face = face
        }.apply { mini = true } }
    val on = fps || mood
    DisposableEffect(on, pkg) {
        sampler.target = pkg
        // Off, the last figure and face stay (hidden by the takeIfs below) for when it comes back on.
        if (on) sampler.start() else { sampler.stop(); hold.reset() }
        onDispose { sampler.stop() }
    }
    DisposableEffect(Unit) { onDispose { sampler.shutdown() } }
    return CompanionReadings(readout.takeIf { fps }, face.takeIf { mood }, readout, face)
}

/** The companion's last readings and the app they were for, kept while it is away (the middle button swaps it out). */
internal object CompanionLast {
    var pkg: String? = null
    var readout: io.github.zahakj.tandem.monitor.Readout? = null
    var face: io.github.zahakj.tandem.monitor.PipFace? = null
}

/**
 * What the companion's sampler read: the frame rate for its tag, Pip's held face, and the frame rate for the Monitor
 * tile ([tile]: whenever the sampler runs, the tag setting aside).
 */
internal data class CompanionReadings(
    val readout: io.github.zahakj.tandem.monitor.Readout?,
    val face: io.github.zahakj.tandem.monitor.PipFace?,
    val tile: io.github.zahakj.tandem.monitor.Readout? = null,
    /** Pip's face as last read, shown or not: what Pip keeps while the mood isn't being read (dimmed, covered). */
    val held: io.github.zahakj.tandem.monitor.PipFace? = null,
)

/**
 * The frame rate as a small tag in the companion's own chrome ("15 fps"), never a window over it: mint on pace, peach
 * under it, muted while the last reading is held. A tap opens the monitor.
 */
@Composable
internal fun FpsTag(r: io.github.zahakj.tandem.monitor.Readout, modifier: Modifier = Modifier, onTap: (() -> Unit)? = null) {
    val live = !r.stale
    val onPace = r.target?.let { r.fps >= it * 0.95f } ?: true
    val color = if (!live) Palette.Muted else if (onPace) Palette.Mint else Palette.Peach
    Row(
        modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.18f))
            .then(if (onTap != null) Modifier.clickable(onClick = onTap) else Modifier).padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        // The figure crossfades from one reading to the next instead of flipping.
        androidx.compose.animation.AnimatedContent(
            r.fps.roundToInt(), label = "fps-tag",
            transitionSpec = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)) },
        ) { n -> Text(n.toString() + " " + Tx.s(R.string.monitor_mini_display), style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1) }
    }
}

/** The exception's simple class name from a Throwable's toString() ("java.lang.IllegalStateException: why"). */
internal fun crashName(line: String): String = line.substringBefore(':').trim().substringAfterLast('.').take(60)
