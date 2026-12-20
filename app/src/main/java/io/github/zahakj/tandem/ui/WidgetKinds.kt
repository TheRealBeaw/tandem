package io.github.zahakj.tandem.ui

import android.content.Context
import android.os.SystemClock
import android.text.format.Formatter
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import io.github.zahakj.tandem.Collections
import io.github.zahakj.tandem.DateKind
import io.github.zahakj.tandem.Dates
import io.github.zahakj.tandem.DeviceInfo
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Launcher
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.MainActivity
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.RetroAchievements
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.StorageInfo
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.VolumeInfo
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.data.WidgetSize
import io.github.zahakj.tandem.data.WidgetSize.Medium
import io.github.zahakj.tandem.data.WidgetSize.Small
import io.github.zahakj.tandem.data.WidgetSize.Tall
import io.github.zahakj.tandem.data.WidgetSize.Wide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.cos
import kotlin.math.sin

/** Every built-in widget, in the order the gallery shows them. */
object WidgetKinds {
    private val ALL = listOf(Small, Medium, Wide, Tall)

    val all: List<WidgetKind> = listOf(
        WidgetKind(
            "storage", R.string.widgets_storage, R.string.widgets_storage_blurb, "◔", Palette.Mint,
            ALL, Medium,
            options = listOf(
                WidgetOption("list", R.string.widgets_opt_list, listOf("systems" to R.string.widgets_opt_list_systems, "folders" to R.string.widgets_opt_list_folders, "none" to R.string.widgets_opt_list_none), "systems") { it != Small },
                toggleOption("extras", R.string.widgets_opt_extras, true) { it != Small },
            ),
            actions = { listOf(WidgetAction(Tx.s(R.string.widgets_act_measure), color = Palette.Mint) { WidgetUi.rescan++; Toasts.show(Tx.s(R.string.widgets_measuring)) }) },
            content = { s, m -> StorageWidget(s, m) },
        ),
        WidgetKind(
            "battery", R.string.widgets_battery, R.string.widgets_battery_blurb, "⚡", Palette.Butter,
            listOf(Small, Medium, Tall), Small,
            options = listOf(toggleOption("temp", R.string.widgets_opt_temp, true), toggleOption("estimate", R.string.widgets_opt_estimate, true)),
            content = { s, m -> BatteryWidget(s, m) },
        ),
        WidgetKind(
            "clock", R.string.widgets_clock, R.string.widgets_clock_blurb, "◷", Palette.Lavender,
            ALL, Small,
            options = listOf(
                WidgetOption("style", R.string.widgets_opt_style, CLOCK_STYLES, "digital"),
                WidgetOption("hours", R.string.widgets_opt_hours, listOf("system" to R.string.widgets_opt_hours_system, "12" to R.string.widgets_opt_hours_12, "24" to R.string.widgets_opt_hours_24), "system"),
                toggleOption("seconds", R.string.widgets_opt_seconds, false),
                toggleOption("date", R.string.widgets_opt_date, true),
            ),
            content = { s, m -> ClockWidget(s, m) },
        ),
        WidgetKind(
            "nowplaying", R.string.widgets_nowplaying, R.string.widgets_nowplaying_blurb, "▶", Palette.Mint,
            listOf(Small, Medium, Wide, Tall), Medium,
            content = { s, m -> NowPlayingWidget(s, m) },
        ),
        WidgetKind(
            "continue", R.string.widgets_continue, R.string.widgets_continue_blurb, "↺", Palette.Mint,
            listOf(Medium, Wide, Tall), Wide,
            content = { s, m ->
                val list = rememberGames { Collections.continuePlaying() }
                GameStrip(s, m, Tx.s(R.string.widgets_continue), list.map { StripItem(it.key, it, it.title) }, Tx.s(R.string.widgets_continue_empty), Tx.s(R.string.widgets_continue_empty_detail))
            },
        ),
        WidgetKind(
            "favorites", R.string.widgets_favorites, R.string.widgets_favorites_blurb, "♥", Palette.Peach,
            listOf(Medium, Wide, Tall), Wide,
            options = listOf(WidgetOption("order", R.string.widgets_opt_order, listOf("name" to R.string.widgets_opt_order_name, "recent" to R.string.widgets_opt_order_recent, "most" to R.string.widgets_opt_order_most), "name")),
            content = { s, m ->
                val order = s.opt("order")
                val list = rememberGames(order) {
                    val f = Collections.favorites()
                    when (order) {
                        "recent" -> f.sortedByDescending { it.meta.lastPlayed }
                        "most" -> f.sortedByDescending { it.meta.playSeconds }
                        else -> f
                    }
                }
                GameStrip(s, m, Tx.s(R.string.widgets_favorites), list.map { StripItem(it.key, it, it.title) }, Tx.s(R.string.widgets_favorites_empty), Tx.s(R.string.widgets_favorites_empty_detail))
            },
        ),
        WidgetKind(
            "random", R.string.widgets_random, R.string.widgets_random_blurb, "🎲", Palette.Lavender,
            listOf(Small, Medium, Tall), Medium,
            options = listOf(WidgetOption("pool", R.string.widgets_opt_pool, listOf("unplayed" to R.string.widgets_opt_pool_unplayed, "any" to R.string.widgets_opt_pool_any, "favorites" to R.string.widgets_opt_pool_favorites), "unplayed")),
            actions = { w -> listOf(WidgetAction(Tx.s(R.string.widgets_act_pick_another), color = Palette.Lavender, closes = false) { Surprise.reroll(w.id, w.options["pool"] ?: "unplayed") }) },
            content = { s, m -> SurpriseWidget(s, m) },
        ),
        WidgetKind(
            "recent", R.string.widgets_recent, R.string.widgets_recent_blurb, "✦", Palette.Sky,
            listOf(Medium, Wide, Tall), Wide,
            content = { s, m ->
                val list = rememberGames { Collections.recentlyAdded() }
                val week = System.currentTimeMillis() - 7L * 24 * 3600_000
                GameStrip(s, m, Tx.s(R.string.widgets_recent), list.map { StripItem(it.key, it, it.title, badge = if (it.meta.firstSeen > week) Tx.s(R.string.widgets_recent_new) else null) }, Tx.s(R.string.widgets_no_games), Tx.s(R.string.widgets_recent_empty_detail))
            },
        ),
        WidgetKind(
            "stats", R.string.widgets_stats, R.string.widgets_stats_blurb, "★", Palette.Butter,
            ALL, Medium,
            content = { s, m -> StatsWidget(s, m) },
        ),
        WidgetKind(
            "achievements", R.string.widgets_achievements, R.string.widgets_achievements_blurb, "🏆", Palette.Butter,
            listOf(Medium, Wide, Tall), Medium,
            available = { HomeStore.ra.let { it.enabled && it.user.isNotBlank() && it.key.isNotBlank() } },
            needs = R.string.widgets_achievements_needs,
            actions = { listOf(WidgetAction(Tx.s(R.string.widgets_act_check_again), color = Palette.Butter) { RaRecent.at = 0; RaRecent.version++ }) },
            content = { s, m -> AchievementsWidget(s, m) },
        ),
        WidgetKind(
            "pip", R.string.widgets_pip, R.string.widgets_pip_blurb, "☺", Palette.Peach,
            listOf(Small, Medium, Tall), Small,
            options = listOf(
                toggleOption("talk", R.string.widgets_opt_talk, true),
                WidgetOption("mood", R.string.widgets_opt_mood, listOf("auto" to R.string.widgets_opt_mood_auto, "happy" to R.string.widgets_opt_mood_happy, "excited" to R.string.widgets_opt_mood_excited, "sleepy" to R.string.widgets_opt_mood_sleepy), "auto"),
            ),
            content = { s, m -> PipWidget(s, m) },
        ),
        WidgetKind(
            "upnext", R.string.widgets_upnext, R.string.widgets_upnext_blurb, "☰", Palette.Sky,
            listOf(Medium, Wide, Tall), Wide,
            options = listOf(WidgetOption("played", R.string.widgets_opt_played, listOf("show" to R.string.widgets_opt_played_show, "hide" to R.string.widgets_opt_played_hide), "show")),
            actions = { _ ->
                buildList {
                    add(WidgetAction(Tx.s(R.string.widgets_act_add_upnext), color = Palette.Sky) { UpNext.ask() })
                    val played = UpNext.shown().count { (e, g) -> UpNext.played(e, g) }
                    if (played > 0) add(WidgetAction(Tx.s(R.string.widgets_act_clear_played), "$played", Palette.Mint, closes = false, refocus = true) { Toasts.show(Tx.p(R.plurals.widgets_cleared_played, UpNext.clearPlayed())) })
                    for ((e, g) in UpNext.shown().take(12)) add(WidgetAction(Tx.s(R.string.widgets_act_remove, g?.title ?: e.note.orEmpty()), null, Palette.Peach, closes = false, refocus = true) { UpNext.remove(e) })
                }
            },
            content = { s, m -> UpNextWidget(s, m) },
        ),
        WidgetKind(
            "sysmon", R.string.widgets_sysmon, R.string.widgets_sysmon_blurb, "▤", Palette.Sky,
            listOf(Small, Medium, Tall), Medium,
            options = listOf(toggleOption("uptime", R.string.widgets_opt_uptime, true)),
            content = { s, m -> SysmonWidget(s, m) },
        ),
        WidgetKind(
            "apps", R.string.widgets_apps, R.string.widgets_apps_blurb, "⊞", Palette.Sky,
            listOf(Medium, Wide, Tall), Medium,
            actions = { listOf(WidgetAction(Tx.s(R.string.widgets_act_choose_dock), color = Palette.Sky) { Panels.openApps() }) },
            content = { s, m -> AppsWidget(s, m) },
        ),
        WidgetKind(
            "greeting", R.string.widgets_greeting, R.string.widgets_greeting_blurb, "✿", Palette.Lavender,
            listOf(Medium, Wide, Tall), Wide,
            content = { s, m -> GreetingWidget(s, m) },
        ),
        // Widgets from other apps, hosted (AppWidgets.kt).
        AppWidgetKind,
    )

    private val byId = all.associateBy { it.id }
    fun byId(id: String): WidgetKind? = byId[id]
}

// ---------------------------------------------------------------- shared pieces

private fun play(ctx: Context, g: Game) = Launcher.launch(Host.activity ?: ctx, g)

// Sizes in the app's language ("GB", "Go"), whatever [ctx] is.
@Suppress("UNUSED_PARAMETER")
private fun bytes(ctx: Context, b: Long): String = Formatter.formatShortFileSize(Tx.context, b)

/** Minutes as "45m" or "2h 5m". */
private fun hm(minutes: Long): String =
    if (minutes < 60) Tx.s(R.string.widgets_minutes, minutes) else Tx.s(R.string.widgets_hours_minutes, minutes / 60, minutes % 60)

/** Play time for widgets: "0m", "under 1m", "45m", "2h 5m". */
private fun shortPlay(seconds: Long): String = when {
    seconds <= 0 -> hm(0)
    seconds < 60 -> Tx.s(R.string.widgets_under_minute)
    else -> hm(seconds / 60)
}

/** A game list from the library, recomputed only when the library, its details or privacy change. */
@Composable
private fun rememberGames(vararg keys: Any?, compute: () -> List<Game>): List<Game> {
    val meta = Store.meta
    val libs = Libraries.all
    val hidden = Privacy.view
    return remember(meta, libs, hidden, *keys) { compute() }
}

/**
 * Widgets are drawn at many sizes: a row cell (136 by 108 dp), a bottom screen card, and icon grid cells from about
 * 53 dp (five rows) to 165 dp (one row). Each one picks its layout from the room it really gets, drops its
 * secondary lines first when room is short, and shows its lines through [FitLine] (or [ShrinkToFit]), so a line
 * that is still too long shrinks a little instead of being cut or losing its main value to an ellipsis.
 */

/** Padding inside a widget [w] by [h]: 12 dp, down to 6 dp in the smallest grid cells. */
private fun widgetPad(w: Dp, h: Dp): Dp = (min(w, h) * 0.12f).coerceIn(6.dp, 12.dp)

/** Line heights of the type styles widgets use, at the user's font size. */
private class LineHeights(scale: Float) {
    /** labelSmall, labelMedium. */
    val small = (16 * scale).dp
    /** labelLarge, titleSmall. */
    val title = (20 * scale).dp
    /** titleLarge. */
    val large = (28 * scale).dp
    /** headlineSmall. */
    val head = (32 * scale).dp
}

@Composable
private fun lineHeights() = LineHeights(androidx.compose.ui.platform.LocalDensity.current.fontScale)

/**
 * Which of the lines [heights] (most important first) fit in [room] while leaving [keep] for the rest of the
 * widget (a ring, Pip, a chart). Returns the indexes kept.
 */
private fun fitting(heights: List<Dp>, room: Dp, keep: Dp = 0.dp): Set<Int> {
    var left = room
    val out = HashSet<Int>()
    for ((i, h) in heights.withIndex()) if (left - h >= keep) { left -= h; out += i }
    return out
}

/** One line of text that shrinks to the width it gets instead of being cut or ellipsized. */
@Composable
private fun FitLine(text: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified, alignment: Alignment = Alignment.CenterStart) {
    ShrinkToFit(modifier, alignment) { Text(text, style = style, color = color, maxLines = 1, softWrap = false) }
}

/** The first of [texts] (longest first) that fits the width on one line; the last one shrinks if even it doesn't. */
@Composable
private fun FirstFit(texts: List<String>, style: TextStyle, modifier: Modifier = Modifier, color: Color = Color.Unspecified, alignment: Alignment = Alignment.CenterStart) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val maxW = constraints.maxWidth
        val text = remember(texts, style, maxW) {
            texts.firstOrNull { maxW == androidx.compose.ui.unit.Constraints.Infinity || measurer.measure(it, style, maxLines = 1, softWrap = false).size.width <= maxW } ?: texts.last()
        }
        FitLine(text, style, Modifier.fillMaxWidth(), color, alignment)
    }
}

/** A ring's stroke for a ring [size] across. */
private fun ringStroke(size: Dp): Dp = (size * 0.11f).coerceIn(4.dp, 8.dp)

/** What sits inside a [Ring] [size] across: shrunk to fit inside the ring, never over its stroke. */
@Composable
private fun RingLabel(size: Dp, content: @Composable () -> Unit) {
    val inner = size - ringStroke(size) * 2
    ShrinkToFit(Modifier.size(inner * 0.84f, inner * 0.64f), content = content)
}

@Composable
private fun Header(icon: String, title: String, color: Color, modifier: Modifier = Modifier, trailing: String? = null) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Too narrow for the title: the icon (and the count) say what it is.
        val titled = maxWidth >= 96.dp
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1)
            Spacer(Modifier.width(5.dp))
            if (titled) Text(title, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
            else Spacer(Modifier.weight(1f))
            if (trailing != null) Text(trailing, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, softWrap = false)
        }
    }
}

/** A ring that sweeps to [fraction] when it appears or changes. */
@Composable
fun Ring(fraction: Float, color: Color, modifier: Modifier, stroke: Dp = 7.dp, content: @Composable BoxScope.() -> Unit = {}) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(fraction) { anim.animateTo(fraction.coerceIn(0f, 1f), spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessVeryLow)) }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val s = stroke.toPx()
            val d = size.minDimension - s
            val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
            drawArc(Palette.NightDeep.copy(alpha = 0.75f), 0f, 360f, false, tl, Size(d, d), style = Stroke(s))
            val sweep = 360f * anim.value
            if (sweep > 0.5f) drawArc(color, -90f, sweep, false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
        }
        content()
    }
}

/** A thin rounded bar that grows to [fraction]. */
@Composable
private fun Bar(fraction: Float, color: Color, modifier: Modifier) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(fraction) { anim.animateTo(fraction.coerceIn(0f, 1f), spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessVeryLow)) }
    // Fills from the start side (from the right in right to left).
    Canvas(modifier.mirroredInRtl()) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(Palette.NightDeep.copy(alpha = 0.75f), cornerRadius = r)
        val w = size.width * anim.value
        if (w > 0.5f) drawRoundRect(Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), color), endX = w), size = Size(w.coerceAtLeast(size.height), size.height), cornerRadius = r)
    }
}

/** A short centered message for empty widgets. */
@Composable
private fun EmptyNote(icon: String, title: String, detail: String?, color: Color, compact: Boolean, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Too small for words (they would break mid-word): the icon says it. A short cell keeps the title; the
        // detail and the icon go first. Words shrink a little rather than break or lose their end.
        if (maxWidth < 64.dp || maxHeight < 36.dp) {
            ShrinkToFit(Modifier.fillMaxSize()) { Text(icon, style = MaterialTheme.typography.headlineSmall, color = color, maxLines = 1) }
            return@BoxWithConstraints
        }
        val short = maxHeight < 64.dp
        Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            if (!compact && !short) {
                Text(icon, style = MaterialTheme.typography.headlineSmall, color = color, maxLines = 1)
                Spacer(Modifier.height(2.dp))
            }
            ShrinkText(title, MaterialTheme.typography.titleSmall, maxLines = 2, minScale = 0.7f, textAlign = TextAlign.Center)
            if (detail != null && !short) ShrinkText(detail, MaterialTheme.typography.labelMedium, maxLines = 2, minScale = 0.8f, color = Palette.Muted, textAlign = TextAlign.Center)
        }
    }
}

/** A small rounded action chip inside a widget, highlighted while it is the selected part. */
@Composable
private fun Chip(text: String, color: Color, selected: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(50))
            .background(if (selected) color else color.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelMedium, color = if (selected) Palette.NightDeep else color, maxLines = 1) }
}

/** Highlight for the selected item inside a widget: a soft ring and a little pop. */
private fun Modifier.picked(on: Boolean, color: Color, shape: RoundedCornerShape): Modifier =
    graphicsLayer { val s = if (on) 1.07f else 1f; scaleX = s; scaleY = s }
        .then(if (on) Modifier.border(2.5.dp, color, shape) else Modifier)

// ---------------------------------------------------------------- storage

private fun fullnessColor(f: Float, base: Color) = when {
    f >= 0.9f -> Palette.Peach
    f >= 0.75f -> Palette.Butter
    else -> base
}

@Composable
private fun StorageWidget(s: WidgetScope, m: Modifier) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) {
        if (StorageInfo.volumes.isEmpty()) withContext(Dispatchers.IO) { StorageInfo.load(ctx); StorageInfo.readVolumes(ctx) }
    }
    val vols = StorageInfo.volumes
    val sizes = StorageInfo.sizes
    val listMode = s.opt("list")
    val libs = Libraries.all
    val rows: List<Pair<String, Long>> = remember(sizes, libs, listMode) {
        when (listMode) {
            "systems" -> StorageInfo.systemSizes().map { it.first.shortName to it.second }
            "folders" -> sizes?.biggest.orEmpty().map { it.name to it.bytes }
            else -> emptyList()
        }
    }
    val extras = s.on("extras") && sizes != null
    val lh = lineHeights()
    // A opens System on its Storage tab (SystemApp.kt); Measure again stays in the widget's options.
    WidgetCard(s, m, onClick = { SystemUi.open(SystemUi.STORAGE) }) { _, _ ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val pad = widgetPad(maxWidth, maxHeight)
            val w = maxWidth - pad * 2
            val h = maxHeight - pad * 2
            Box(Modifier.fillMaxSize().padding(pad)) {
                val showList = listMode != "none" && s.size != Small
                // How many lines fit beside a ring: label, free space, "free".
                val chipLines = when {
                    h >= lh.small * 2 + lh.title -> 3
                    h >= lh.small + lh.title -> 2
                    else -> 1
                }
                when {
                    vols.isEmpty() -> EmptyNote("◔", Tx.s(R.string.widgets_storage_checking), null, Palette.Mint, compact = true)
                    // A narrow cell: the rings one above the other, each with its free space under it when there's room.
                    w < 120.dp -> {
                        val n = if (vols.size > 1 && h >= w * 2f + 10.dp) 2 else 1
                        val slot = (h - 6.dp * (n - 1)) / n
                        val withText = slot - lh.small >= min(w, 34.dp)
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
                            for (v in vols.take(n)) {
                                val ring = min(w, if (withText) slot - lh.small else slot).coerceAtMost(84.dp)
                                VolumeRing(v, ring)
                                if (withText) FitLine(Tx.s(R.string.widgets_free, bytes(ctx, v.free)), MaterialTheme.typography.labelSmall, Modifier.width(w), Palette.Muted, Alignment.Center)
                            }
                        }
                    }
                    h < 106.dp -> {
                        // One row: rings, then the list or the extras if there's room.
                        val ring = min(h, 54.dp)
                        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val maxRings = if (w > 230.dp) 2 else 1
                            for (v in vols.take(maxRings)) VolumeChip(v, ring, ctx, chipLines, Modifier.weight(1f, fill = false))
                            if (w > 330.dp && showList) StorageList(rows, sizes, Modifier.weight(1f), ctx, h)
                            else if (w > 230.dp && vols.size < 2 && extras && h >= lh.small * 3) Extras(sizes!!, ctx, Modifier.weight(1f))
                        }
                    }
                    else -> Column(Modifier.fillMaxSize()) {
                        Header("◔", Tx.s(R.string.widgets_storage), Palette.Mint, trailing = if (StorageInfo.scanning) Tx.s(R.string.widgets_storage_measuring) else null)
                        Spacer(Modifier.height(6.dp))
                        if (w < 200.dp) {
                            val v = vols.first()
                            VolumeChip(v, 52.dp, ctx, 3)
                            vols.getOrNull(1)?.let { sd ->
                                Spacer(Modifier.height(4.dp))
                                Text(Tx.s(R.string.widgets_volume_free, sd.label, bytes(ctx, sd.free)), style = MaterialTheme.typography.labelSmall, color = fullnessColor(sd.fraction, Palette.Sky), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                for (v in vols.take(2)) VolumeChip(v, if (h > 220.dp) 64.dp else 52.dp, ctx, 3, Modifier.weight(1f, fill = false))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (showList) StorageList(rows, sizes, Modifier.weight(1f).fillMaxWidth(), ctx, null, narrow = w < 200.dp)
                        else Spacer(Modifier.weight(1f))
                        if (extras) {
                            val sz = sizes!!
                            PartsText(Tx.s(R.string.widgets_art_cache, bytes(ctx, sz.mediaBytes), bytes(ctx, sz.cacheBytes)), MaterialTheme.typography.labelSmall, color = Palette.Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VolumeRing(v: VolumeInfo, ring: Dp) {
    val color = fullnessColor(v.fraction, if (v.removable) Palette.Sky else Palette.Mint)
    Ring(v.fraction, color, Modifier.size(ring), stroke = ringStroke(ring)) {
        RingLabel(ring) { Text("${(v.fraction * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false) }
    }
}

/** A volume's ring with up to three [lines] beside it: its name, the free space and "free". */
@Composable
private fun VolumeChip(v: VolumeInfo, ring: Dp, ctx: Context, lines: Int, modifier: Modifier = Modifier) {
    val color = fullnessColor(v.fraction, if (v.removable) Palette.Sky else Palette.Mint)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        VolumeRing(v, ring)
        Spacer(Modifier.width(7.dp))
        Column(Modifier.weight(1f, fill = false)) {
            if (lines >= 2) FitLine(v.label, MaterialTheme.typography.labelMedium, color = Palette.Muted)
            FitLine(if (lines == 3) bytes(ctx, v.free) else Tx.s(R.string.widgets_free, bytes(ctx, v.free)), MaterialTheme.typography.titleSmall, color = color)
            if (lines >= 3) FitLine(Tx.s(R.string.widgets_free_word), MaterialTheme.typography.labelSmall, color = Palette.Muted)
        }
    }
}

@Composable
private fun Extras(sz: io.github.zahakj.tandem.FolderSizes, ctx: Context, modifier: Modifier) {
    val games = sz.roms.filterKeys { it != "downloaded_media" && it != "tandem" }.values.sum()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        ExtraLine(Tx.s(R.string.widgets_extra_games), bytes(ctx, games), Palette.Mint)
        ExtraLine(Tx.s(R.string.widgets_extra_art), bytes(ctx, sz.mediaBytes), Palette.Lavender)
        ExtraLine(Tx.s(R.string.widgets_extra_cache), bytes(ctx, sz.cacheBytes), Palette.Sky)
    }
}

@Composable
private fun ExtraLine(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1)
        Text(value, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
    }
}

/** The biggest systems or folders as bars. [fixedHeight] limits the rows for one-row widgets. */
@Composable
private fun StorageList(rows: List<Pair<String, Long>>, sizes: io.github.zahakj.tandem.FolderSizes?, modifier: Modifier, ctx: Context, fixedHeight: Dp?, narrow: Boolean = false) {
    BoxWithConstraints(modifier) {
        if (rows.isEmpty()) {
            Text(
                if (StorageInfo.scanning || sizes == null) Tx.s(R.string.widgets_measuring_folders) else Tx.s(R.string.widgets_nothing_to_measure),
                Modifier.align(Alignment.CenterStart), style = MaterialTheme.typography.labelMedium, color = Palette.Muted,
            )
            return@BoxWithConstraints
        }
        val rowH = if (narrow) 26.dp else 19.dp
        val n = (((fixedHeight ?: maxHeight) + 3.dp) / (rowH + 3.dp)).toInt().coerceIn(1, 8)
        val max = rows.first().second.coerceAtLeast(1)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for ((name, b) in rows.take(n)) {
                val color = Palette.forName(name)
                if (narrow) {
                    Column(Modifier.height(rowH)) {
                        Row {
                            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(bytes(ctx, b), style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
                        }
                        Bar(b / max.toFloat(), color, Modifier.fillMaxWidth().height(4.dp))
                    }
                } else {
                    Row(Modifier.height(rowH), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.width(62.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Bar(b / max.toFloat(), color, Modifier.weight(1f).height(7.dp))
                        Text(bytes(ctx, b), Modifier.width(58.dp).padding(start = 6.dp), style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1, textAlign = TextAlign.End)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- battery

@Composable
private fun BatteryWidget(s: WidgetScope, m: Modifier) {
    val ctx = LocalContext.current
    val b = rememberPolled(30_000) { DeviceInfo.battery(ctx) }
    WidgetCard(s, m, onClick = { Panels.toggleQuick() }) { _, _ ->
        if (b == null || b.level < 0) {
            EmptyNote("⚡", Tx.s(R.string.widgets_battery), Tx.s(R.string.widgets_checking), Palette.Butter, compact = true)
            return@WidgetCard
        }
        val color = when {
            b.charging || b.full -> Palette.Mint
            b.level <= 15 -> Palette.Peach
            b.level <= 35 -> Palette.Butter
            else -> Palette.Mint
        }
        val status = when {
            b.full -> Tx.s(R.string.widgets_battery_full)
            b.charging -> Tx.s(R.string.widgets_battery_charging)
            b.plugged -> Tx.s(R.string.widgets_battery_plugged)
            b.level <= 15 -> Tx.s(R.string.widgets_battery_low)
            else -> Tx.s(R.string.widgets_battery_on)
        }
        // A short word for narrow cells, where "Fully charged" would have to shrink too far.
        val shortStatus = when {
            b.full -> Tx.s(R.string.widgets_battery_charged_short)
            b.charging -> Tx.s(R.string.widgets_battery_charging)
            b.plugged -> Tx.s(R.string.widgets_battery_plugged)
            b.level <= 15 -> Tx.s(R.string.widgets_battery_low_short)
            else -> Tx.s(R.string.widgets_battery_on)
        }
        val estimate = b.minutesLeft?.takeIf { s.on("estimate") }?.let { if (b.charging) Tx.s(R.string.widgets_battery_full_in, hm(it)) else Tx.s(R.string.widgets_battery_left, hm(it)) }
        // The degrees alone for small cells, with "warm" beside them where there's room.
        val tempShort = b.tempC?.takeIf { s.on("temp") }?.let { "${"%.0f".format(Lang.locale, it)}°C" }
        val temp = tempShort?.let { t -> if ((b.tempC ?: 0f) >= 42f) Tx.s(R.string.widgets_battery_warm, t) else t }
        val lh = lineHeights()
        val ring = @Composable { size: Dp ->
            // Charging pulses on the shared ambient clock, read only in the layer (no recomposition per frame).
            val pulsing = rememberAmbient(b.charging && !Store.settings.reduceMotion)
            Ring(
                b.level / 100f, color,
                Modifier.size(size).graphicsLayer { alpha = if (pulsing) 0.55f + 0.45f * Ambient.pingPong(1100) else 1f },
                stroke = ringStroke(size),
            ) {
                RingLabel(size) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (b.charging && size >= 50.dp) Text("⚡", style = MaterialTheme.typography.labelSmall, color = Palette.Butter, maxLines = 1)
                        Text("${b.level}%", style = if (size > 60.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // A small cell keeps the ring big: 8 dp around it, as before.
            val pad = widgetPad(maxWidth, maxHeight).coerceAtMost(if (maxWidth < 100.dp) 8.dp else 12.dp)
            val w = maxWidth - pad * 2
            val h = maxHeight - pad * 2
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                if (w >= h * 1.5f && w >= 140.dp) {
                    // Wide: the ring beside its lines, the less important lines dropped when they don't fit.
                    val heights = listOf(lh.title, lh.small, lh.small, lh.small) // status, estimate, temperature, "Battery"
                    val wanted = listOf(true, estimate != null, temp != null, true)
                    val kept = fitting(heights.mapIndexed { i, d -> if (wanted[i]) d else 9999.dp }, h)
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        ring(min(h, 62.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                            if (3 in kept) FitLine(Tx.s(R.string.widgets_battery), MaterialTheme.typography.labelMedium, color = Palette.Butter)
                            FitLine(status, MaterialTheme.typography.titleSmall, color = color)
                            if (1 in kept) estimate?.let { FitLine(it, MaterialTheme.typography.labelMedium, color = Palette.Muted) }
                            if (2 in kept) temp?.let { FitLine(it, MaterialTheme.typography.labelMedium, color = Palette.Muted) }
                        }
                    }
                } else {
                    // Stacked: the ring takes what the lines leave, and keeps at least about half the cell.
                    val big = s.high && w >= 110.dp
                    val statusLine = if (big) lh.title else lh.small
                    val heights = listOf(statusLine + 3.dp, lh.small, lh.small, lh.title + 6.dp) // status, temperature, estimate, header
                    val wanted = listOf(true, temp != null, estimate != null && big, s.high && w >= 110.dp)
                    val kept = fitting(heights.mapIndexed { i, d -> if (wanted[i]) d else 9999.dp }, h, keep = max(h * 0.45f, 28.dp))
                    val used = kept.sumOf { heights[it].value.toDouble() }.dp
                    val ringSize = min(min(w, h - used), if (big) 84.dp else 64.dp)
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        if (3 in kept) {
                            Header("⚡", Tx.s(R.string.widgets_battery), Palette.Butter)
                            Spacer(Modifier.height(6.dp))
                        }
                        ring(ringSize)
                        if (0 in kept) {
                            Spacer(Modifier.height(3.dp))
                            if (big) FitLine(status, MaterialTheme.typography.titleSmall, Modifier.fillMaxWidth(), color, Alignment.Center)
                            else FitLine(if (w < 64.dp) shortStatus else status, MaterialTheme.typography.labelSmall, Modifier.fillMaxWidth(), Palette.Muted, Alignment.Center)
                        }
                        if (2 in kept) estimate?.let { FitLine(it, MaterialTheme.typography.labelMedium, Modifier.fillMaxWidth(), Palette.Muted, Alignment.Center) }
                        if (1 in kept) temp?.let { FitLine(if (big) it else tempShort.orEmpty(), if (big) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall, Modifier.fillMaxWidth(), Palette.Muted, Alignment.Center) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- clock

private val CLOCK_STYLES = listOf("digital" to R.string.widgets_opt_style_digital, "analog" to R.string.widgets_opt_style_analog, "big" to R.string.widgets_opt_style_big)

@Composable
private fun ClockWidget(s: WidgetScope, m: Modifier) {
    val ctx = LocalContext.current
    val seconds = s.on("seconds")
    val nowMs = rememberNow(if (seconds) 1000 else 60_000)
    val now = LocalDateTime.ofInstant(Instant.ofEpochMilli(nowMs), ZoneId.systemDefault())
    val is24 = when (s.opt("hours")) { "12" -> false; "24" -> true; else -> android.text.format.DateFormat.is24HourFormat(ctx) }
    val time = now.format(DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm", Lang.locale))
    val ampm = if (is24) null else now.format(DateTimeFormatter.ofPattern("a", Lang.locale))
    val secs = if (seconds) now.format(DateTimeFormatter.ofPattern(":ss", Lang.locale)) else null
    val showDate = s.on("date")
    // With two calendars the second date goes on a smaller line of its own, when there is room for it.
    val (date, date2) = Dates.lines(nowMs, DateKind.WidgetDay)
    val style = s.opt("style")
    WidgetCard(s, m, onClick = {
        val i = CLOCK_STYLES.indexOfFirst { it.first == style }
        val next = CLOCK_STYLES[(i + 1) % CLOCK_STYLES.size]
        Widgets.setOption(s.widget.id, "style", next.first)
        Toasts.show(Tx.s(R.string.widgets_clock_style, Tx.s(next.second)))
    }) { _, _ ->
        val lh = lineHeights()
        BoxWithConstraints(Modifier.fillMaxSize()) {
          val pad = widgetPad(maxWidth, maxHeight).coerceAtMost(10.dp)
          val w = maxWidth - pad * 2
          val h = maxHeight - pad * 2
          // Whatever the style, the clock shrinks to fit whole rather than being cut.
          ShrinkToFit(Modifier.fillMaxSize().padding(pad)) {
            when (style) {
                "analog" -> {
                    val timeLine = time + (ampm?.let { " $it" } ?: "")
                    if (s.small || (w < 200.dp && h < 130.dp)) {
                        AnalogFace(now, seconds, Modifier.size(min(w, h)))
                    } else if (h > w * 1.2f || (h > 150.dp && w < 220.dp)) {
                        // The face over the time and date, each line only when the face keeps most of the room.
                        val kept = fitting(listOfNotNull(lh.title + 10.dp, lh.title, lh.small.takeIf { date2 != null }), h, keep = min(w, h * 0.55f)).let { k -> if (showDate) k else k - 1 - 2 }
                        val faceH = h - (if (0 in kept) lh.title + 10.dp else 0.dp) - (if (1 in kept) lh.title else 0.dp) - (if (2 in kept && date2 != null) lh.small else 0.dp)
                        Column(Modifier.width(w), horizontalAlignment = Alignment.CenterHorizontally) {
                            AnalogFace(now, seconds, Modifier.size(min(w, faceH)))
                            if (0 in kept) {
                                Spacer(Modifier.height(6.dp))
                                FitLine(timeLine, MaterialTheme.typography.titleMedium, Modifier.width(w), alignment = Alignment.Center)
                            }
                            if (1 in kept) FitLine(date, MaterialTheme.typography.labelLarge, Modifier.width(w), Palette.Lavender, Alignment.Center)
                            if (1 in kept && 2 in kept && date2 != null) FitLine(date2, MaterialTheme.typography.labelSmall, Modifier.width(w), Palette.Muted, Alignment.Center)
                        }
                    } else {
                        val face = min(h, w / 2)
                        val textW = w - face - 14.dp
                        // The day, the date and the time beside the face, dropping the date, then the time, when low.
                        val (dayMonth, dayMonth2) = Dates.lines(nowMs, DateKind.WidgetDayMonth)
                        // The second calendar's date last, under the time.
                        val kept = fitting(listOfNotNull(lh.large, lh.title, lh.title, lh.small.takeIf { dayMonth2 != null }), h).let { k -> if (showDate) k else k - 1 - 3 }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnalogFace(now, seconds, Modifier.size(face))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.width(textW)) {
                                FitLine(now.format(DateTimeFormatter.ofPattern("EEEE", Lang.locale)), MaterialTheme.typography.titleLarge, Modifier.width(textW))
                                if (1 in kept) FitLine(dayMonth, MaterialTheme.typography.titleSmall, Modifier.width(textW), Palette.Lavender)
                                if (2 in kept) FitLine(timeLine, MaterialTheme.typography.labelLarge, Modifier.width(textW), Palette.Muted)
                                if (3 in kept && dayMonth2 != null) FitLine(dayMonth2, MaterialTheme.typography.labelSmall, Modifier.width(textW), Palette.Muted)
                            }
                        }
                    }
                }
                "big" -> {
                    val brush = Brush.linearGradient(listOf(Palette.Butter, Palette.Peach, Palette.Lavender))
                    val stacked = h > w * 1.1f
                    if (stacked) {
                        val hours = now.format(DateTimeFormatter.ofPattern(if (is24) "HH" else "h", Lang.locale))
                        val mins = now.format(DateTimeFormatter.ofPattern("mm", Lang.locale))
                        val pill = showDate && h * 0.32f >= 26.dp
                        val big = (min(w * 0.62f, h * (if (pill) 0.34f else 0.44f)).value).sp
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(hours, style = MaterialTheme.typography.displaySmall.copy(brush = brush, fontSize = big, lineHeight = big, fontWeight = FontWeight.Black), maxLines = 1, softWrap = false)
                            Text(mins, style = MaterialTheme.typography.displaySmall.copy(brush = brush, fontSize = big, lineHeight = big, fontWeight = FontWeight.Black), maxLines = 1, softWrap = false)
                            if (pill) Pill(now.format(DateTimeFormatter.ofPattern(if (w < 90.dp) "EEE" else "EEEE", Lang.locale)), Palette.Lavender)
                        }
                    } else {
                        val dated = showDate && h >= lh.title + 34.dp
                        val big = (min((h - if (dated) lh.title else 0.dp) * 0.92f, w / (time.length * 0.62f + 0.5f)).value).sp
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(time, style = MaterialTheme.typography.displaySmall.copy(brush = brush, fontSize = big, lineHeight = big, fontWeight = FontWeight.Black), maxLines = 1, softWrap = false)
                            if (dated) FitLine(
                                now.format(DateTimeFormatter.ofPattern("EEEE", Lang.locale)) + (ampm?.let { " · $it" } ?: ""),
                                MaterialTheme.typography.labelLarge, Modifier.widthIn(max = w), Palette.Lavender, Alignment.Center,
                            )
                        }
                    }
                }
                else -> {
                    val wanted = when {
                        s.small -> 30f
                        h > 180.dp -> 54f
                        w > 380.dp -> 48f
                        else -> 40f
                    }
                    // The date goes first, then the seconds and AM / PM, when the time would otherwise get small.
                    val dated = showDate && h >= lh.title + 26.dp
                    // The second calendar only where the time keeps most of the height.
                    val dated2 = dated && date2 != null && h >= lh.title + lh.small + 40.dp
                    val roomy = w >= 96.dp
                    val tail = if (roomy) listOfNotNull(secs, ampm?.let { " $it" }).joinToString("") else ""
                    // Never wider than the card: Nunito digits are about 0.6 em wide.
                    val tailEm = if (tail.isEmpty()) 0f else (if (secs != null) 1.2f else 0f) + (if (ampm != null) 1.1f else 0f)
                    val main = minOf(wanted, w.value / (time.length * 0.6f + tailEm + 0.3f), (h - (if (dated) lh.title else 0.dp) - (if (dated2) lh.small else 0.dp)).value * 0.95f).sp
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(time, style = MaterialTheme.typography.displaySmall.copy(fontSize = main, lineHeight = main), maxLines = 1, softWrap = false)
                            if (tail.isNotEmpty()) Text(tail, Modifier.padding(bottom = 4.dp, start = 2.dp), style = MaterialTheme.typography.titleSmall, color = Palette.Muted, maxLines = 1, softWrap = false)
                        }
                        if (dated) FitLine(date, MaterialTheme.typography.labelLarge, Modifier.widthIn(max = w), Palette.Lavender, Alignment.Center)
                        if (dated2 && date2 != null) FitLine(date2, MaterialTheme.typography.labelSmall, Modifier.widthIn(max = w), Palette.Muted, Alignment.Center)
                    }
                }
            }
          }
        }
    }
}

@Composable
private fun AnalogFace(now: LocalDateTime, seconds: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2
        val c = center
        drawCircle(Palette.NightDeep.copy(alpha = 0.55f), r)
        drawCircle(Palette.Lavender.copy(alpha = 0.35f), r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0)
            val p = c + Offset(sin(a).toFloat(), -cos(a).toFloat()) * (r * 0.8f)
            drawCircle(if (i % 3 == 0) Palette.Text else Palette.Muted.copy(alpha = 0.7f), if (i % 3 == 0) r * 0.05f else r * 0.03f, p)
        }
        fun hand(deg: Double, len: Float, color: Color, width: Float) {
            val a = Math.toRadians(deg)
            drawLine(color, c, c + Offset(sin(a).toFloat(), -cos(a).toFloat()) * len, strokeWidth = width, cap = StrokeCap.Round)
        }
        val min = now.minute + now.second / 60.0
        hand((now.hour % 12 + min / 60.0) * 30, r * 0.48f, Palette.Lavender, r * 0.09f)
        hand(min * 6, r * 0.7f, Palette.Mint, r * 0.06f)
        if (seconds) hand(now.second * 6.0, r * 0.76f, Palette.Peach, r * 0.025f)
        drawCircle(Palette.Butter, r * 0.07f, c)
    }
}

// ---------------------------------------------------------------- now playing

@Composable
private fun NowPlayingWidget(s: WidgetScope, m: Modifier) {
    val ctx = LocalContext.current
    val r = nowPlaying()
    val others = (RunningGames.list.size - 1).coerceAtLeast(0)
    val game = r?.game
    val color = game?.let { Palette.forName(it.platform.id) } ?: Palette.Mint
    val lh = lineHeights()
    BoxWithConstraints(m) {
        val pad = widgetPad(maxWidth, maxHeight)
        val w = maxWidth - pad * 2
        val h = maxHeight - pad * 2
        // The layout comes from the room: a tile (the art with the name on it), stacked (art over the name) or a row.
        // The Resume and "+N" chips need room of their own; without them A resumes, and there is no second stop.
        val tile = s.small || w < 110.dp || h < 40.dp
        val stacked = !tile && (s.high || h > w * 1.1f)
        val chips = when {
            tile -> false
            stacked -> h >= 170.dp && w >= 100.dp
            else -> w >= 240.dp
        }
        val twoParts = r != null && others > 0 && chips && (stacked || h >= 60.dp)
        WidgetCard(s, Modifier.fillMaxSize(), accent = color, cursorCount = if (twoParts) 2 else 0, onClick = { i ->
            when {
                r == null -> Toasts.show(if (RunningGames.canSee) Tx.s(R.string.widgets_np_start) else Tx.s(R.string.widgets_np_shizuku))
                i == 1 && twoParts -> Panels.openSwitcher()
                else -> RunningGames.resume(Host.activity ?: ctx, r)
            }
        }) { focused, cursor ->
            if (r == null || game == null) {
                Row(Modifier.fillMaxSize().padding(pad), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    if (!s.small && w >= 150.dp && h >= 40.dp) { Pip(min(h, 48.dp), mood = 2); Spacer(Modifier.width(8.dp)) }
                    EmptyNote(
                        "▶", if (RunningGames.canSee) Tx.s(R.string.widgets_np_nothing) else Tx.s(R.string.widgets_np_cant_see),
                        if (RunningGames.canSee) Tx.s(R.string.widgets_np_wait) else Tx.s(R.string.widgets_np_needs), Palette.Mint, compact = true,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                return@WidgetCard
            }
            val lib = Libraries.of(game)
            val hero = lib?.hero(game) ?: lib?.screenshot(game)
            if (tile) {
                // The art fades into the card's own tint where the name sits (a mask, not a dark band), and the name
                // carries a soft shadow.
                Box(Modifier.fillMaxSize().fadeMask(0f to 1f, 0.45f to 1f, 1f to 0.3f)) { GameArt(game) }
                if (w >= 96.dp) Pill(Tx.s(R.string.widgets_np_running), Palette.Mint, Modifier.align(Alignment.TopStart).padding(6.dp).darkChip())
                // The name only where it fits whole words; on the smallest cells the art says it.
                if (w >= 64.dp && h >= 44.dp) ShrinkText(game.title, MaterialTheme.typography.labelLarge.forNames().onArt(), Modifier.align(Alignment.BottomStart).padding(pad), maxLines = 2, minScale = 0.8f)
                return@WidgetCard
            }
            // The art fades out on the left, where the text sits, into the card's own tint: no dark band over it.
            if (hero != null) AsyncImage(hero, null, Modifier.fillMaxSize().fadeMaskHorizontal(0f to 0.1f, 0.5f to 0.4f, 1f to 1f), contentScale = ContentScale.Crop)
            val played = RunningGames.sessionSeconds(r)
            val detail = if (played != null && played > 60) Tx.s(R.string.widgets_np_this_time, game.platform.shortName, shortPlay(played)) else Tx.s(R.string.widgets_np_in_app, game.platform.shortName, r.appName)
            if (stacked) {
                Column(Modifier.fillMaxSize().padding(pad)) {
                    if (h >= 120.dp) {
                        FitLine(Tx.s(R.string.widgets_np_now_playing), MaterialTheme.typography.labelMedium, Modifier.fillMaxWidth(), Palette.Mint)
                        Spacer(Modifier.height(6.dp))
                    }
                    Box(Modifier.weight(1f).aspectRatio(1f, matchHeightConstraintsFirst = true).align(Alignment.CenterHorizontally).clip(RoundedCornerShape(14.dp))) { GameArt(game) }
                    Spacer(Modifier.height(6.dp))
                    Text(game.title, style = MaterialTheme.typography.titleSmall.forNames(), maxLines = if (h >= 140.dp) 2 else 1, overflow = TextOverflow.Ellipsis)
                    if (h >= 140.dp) Text(detail, style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (chips) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                        Chip(Tx.s(R.string.widgets_np_resume), Palette.Mint, focused && cursor == 0)
                        if (twoParts) Chip("+$others", Palette.Lavender, focused && cursor == 1)
                    }
                }
            } else {
                // Beside the art: the name first, then where it's paused, then the detail, as the height allows.
                val kept = fitting(listOf(lh.title, lh.small, lh.small, lh.title), h) // name, label, detail, a second name line
                Row(Modifier.fillMaxSize().padding(pad), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.fillMaxHeight().aspectRatio(1f).clip(RoundedCornerShape(12.dp))) { GameArt(game) }
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        if (1 in kept) Text(Tx.s(R.string.widgets_np_paused_in, r.appName.uppercase(Lang.locale)), style = MaterialTheme.typography.labelSmall, color = Palette.Mint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(game.title, style = MaterialTheme.typography.titleSmall.forNames(), maxLines = if (3 in kept) 2 else 1, overflow = TextOverflow.Ellipsis)
                        if (2 in kept) Text(detail, style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (chips) Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip(Tx.s(R.string.widgets_np_resume), Palette.Mint, focused && cursor == 0)
                        if (twoParts) Chip(Tx.s(R.string.widgets_np_more, others), Palette.Lavender, focused && cursor == 1)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- game strips

/** One entry in a strip: a game, or a note (Up next) when [game] is null. */
private data class StripItem(val key: String, val game: Game?, val label: String, val done: Boolean = false, val badge: String? = null)

/**
 * A row (or, for tall widgets, a list) of games. The D-pad moves along it; A runs [onItem] (plays the game by
 * default). [addSlot] adds a "+" tile at the end.
 */
@Composable
private fun GameStrip(
    s: WidgetScope,
    m: Modifier,
    title: String,
    items: List<StripItem>,
    emptyTitle: String,
    emptyDetail: String,
    addSlot: (() -> Unit)? = null,
    onItem: ((StripItem) -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val accent = s.kind.accent
    val act: (StripItem) -> Unit = onItem ?: { it.game?.let { g -> play(ctx, g) } }
    BoxWithConstraints(m) {
        val pad = widgetPad(maxWidth, maxHeight).coerceAtMost(10.dp)
        // The header only when it leaves the games room of their own (it names the highlighted game, so it stays
        // whenever it can).
        val header = if (maxHeight - pad * 2 >= 20.dp + 40.dp) 20.dp else 0.dp
        val gap = if (maxHeight < 100.dp) 6.dp else 8.dp
        val innerW = maxWidth - pad * 2
        val innerH = maxHeight - pad * 2 - header - 2.dp
        // A list (art and name) needs width for the names; a narrow card shows the art alone, one under the other.
        val list = (s.size == Tall || (s.high && maxWidth < 220.dp)) && innerW >= 150.dp
        val capacity: Int
        val tile: Dp
        val perRow: Int
        if (list) {
            tile = 36.dp
            perRow = 1
            capacity = ((innerH + 6.dp) / (tile + 6.dp)).toInt().coerceAtLeast(1)
        } else {
            var lines = ((innerH + gap) / (76.dp + gap)).toInt().coerceIn(1, 3)
            var t = ((innerH - gap * (lines - 1)) / lines).coerceAtMost(120.dp)
            if (t > innerW) {
                t = innerW
                lines = ((innerH + gap) / (t + gap)).toInt().coerceAtLeast(1)
            }
            tile = t
            perRow = ((innerW + gap) / (tile + gap)).toInt().coerceAtLeast(1)
            capacity = perRow * lines
        }
        val shown = items.take(if (addSlot != null) capacity - 1 else capacity)
        val count = shown.size + if (addSlot != null) 1 else 0
        WidgetCard(s, Modifier.fillMaxSize(), cursorCount = count, vertical = list, onClick = { i ->
            if (i < shown.size) act(shown[i]) else addSlot?.invoke()
        }) { focused, cursor ->
            Column(Modifier.fillMaxSize().padding(pad)) {
                val label = when {
                    !focused || count == 0 -> title
                    cursor < shown.size -> shown[cursor].label
                    else -> Tx.s(R.string.widgets_strip_add_upnext)
                }
                if (header > 0.dp) Header(s.kind.icon, label, accent, Modifier.height(header), trailing = if (items.isNotEmpty() && !focused) "${items.size}" else null)
                if (shown.isEmpty() && addSlot == null) {
                    EmptyNote(s.kind.icon, emptyTitle, emptyDetail, accent, compact = true)
                    return@Column
                }
                if (list) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        shown.forEachIndexed { i, it ->
                            val on = focused && cursor == i
                            Row(
                                Modifier.fillMaxWidth().height(tile).clip(RoundedCornerShape(10.dp))
                                    .background(if (on) accent.copy(alpha = 0.22f) else Color.Transparent)
                                    .widgetTap(s) { act(it) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(tile).clip(RoundedCornerShape(9.dp))) { StripArt(it) }
                                Text(it.label, Modifier.weight(1f).padding(horizontal = 8.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (it.done) Palette.Muted else Palette.Text)
                                if (it.done) Text("✓", Modifier.padding(end = 6.dp), color = Palette.Mint, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        if (addSlot != null) {
                            val on = focused && cursor == shown.size
                            Row(
                                Modifier.fillMaxWidth().height(tile).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = if (on) 0.3f else 0.1f)).widgetTap(s) { addSlot() },
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
                            ) { Text(if (shown.isEmpty()) Tx.s(R.string.widgets_strip_add_first) else Tx.s(R.string.widgets_strip_add), style = MaterialTheme.typography.labelLarge, color = accent) }
                        }
                    }
                } else {
                    Spacer(Modifier.height(2.dp))
                    val all = shown.size + if (addSlot != null) 1 else 0
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        for (rowStart in 0 until all step perRow) {
                            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                                for (i in rowStart until minOf(all, rowStart + perRow)) {
                                    val on = focused && cursor == i
                                    val shape = RoundedCornerShape(12.dp)
                                    if (i < shown.size) {
                                        val it = shown[i]
                                        Box(Modifier.size(tile).picked(on, Palette.Butter, shape).clip(shape).widgetTap(s) { act(it) }) {
                                            StripArt(it)
                                            if (it.done) Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.lerp(Palette.Mint, Palette.NightDeep, 0.7f).copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                                                Text("✓", style = MaterialTheme.typography.headlineSmall, color = Palette.Mint)
                                            }
                                            if (tile >= 60.dp) it.badge?.let { b -> Pill(b, Palette.Sky, Modifier.align(Alignment.BottomStart).padding(3.dp).darkChip()) }
                                        }
                                    } else {
                                        Box(
                                            Modifier.size(tile).picked(on, Palette.Butter, shape).clip(shape).background(accent.copy(alpha = 0.16f)).widgetTap(s) { addSlot?.invoke() },
                                            contentAlignment = Alignment.Center,
                                        ) { Text("+", style = MaterialTheme.typography.headlineSmall, color = accent) }
                                    }
                                }
                            }
                        }
                    }
                    if (shown.isEmpty() && innerH - tile >= 24.dp) {
                        Spacer(Modifier.height(4.dp))
                        Text(emptyDetail, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun StripArt(it: StripItem) {
    val g = it.game
    if (g != null) GameArt(g)
    else Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Palette.Sky.copy(alpha = 0.45f), Palette.CardHigh))), contentAlignment = Alignment.Center) {
        Text(it.label, Modifier.padding(4.dp), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun UpNextWidget(s: WidgetScope, m: Modifier) {
    val ctx = LocalContext.current
    val hidePlayed = s.opt("played") == "hide"
    val entries = io.github.zahakj.tandem.data.WidgetStore.config.upNext
    val items = remember(entries, Store.meta, Libraries.all, Privacy.view, hidePlayed) {
        UpNext.shown().map { (e, g) -> StripItem("${e.key}|${e.note}|${e.added}", g, g?.title ?: e.note.orEmpty(), UpNext.played(e, g)) }
            .filter { !(hidePlayed && it.done) }
    }
    GameStrip(
        s, m, Tx.s(R.string.widgets_upnext), items, Tx.s(R.string.widgets_upnext_empty), Tx.s(R.string.widgets_upnext_empty_detail),
        addSlot = { UpNext.ask() },
        onItem = { item ->
            val g = item.game
            if (g != null) play(ctx, g)
            else UpNext.entries().firstOrNull { "${it.key}|${it.note}|${it.added}" == item.key }?.let { UpNext.editNote(it) }
        },
    )
}

// ---------------------------------------------------------------- surprise me

/** The current random pick of each Surprise widget (kept while Tandem runs). */
object Surprise {
    private val picks = mutableStateMapOf<String, String>()
    private val spinCount = mutableStateMapOf<String, Int>()
    fun spins(id: String): Int = spinCount[id] ?: 0

    private fun pool(kind: String): List<Game> {
        val all = Collections.visibleGames()
        return when (kind) {
            "favorites" -> all.filter { it.meta.favorite }
            "any" -> all
            else -> all.filter { it.meta.playCount == 0 }.ifEmpty { all }
        }
    }

    fun current(id: String, kind: String): Game? {
        val pool = pool(kind)
        val key = picks[id]
        return pool.firstOrNull { it.key == key }
    }

    fun ensure(id: String, kind: String) {
        if (current(id, kind) == null) pool(kind).randomOrNull()?.let { picks[id] = it.key }
    }

    fun reroll(id: String, kind: String) {
        val pool = pool(kind)
        val old = picks[id]
        (pool.filter { it.key != old }.ifEmpty { pool }).randomOrNull()?.let { picks[id] = it.key }
        spinCount[id] = spins(id) + 1
    }
}

@Composable
private fun SurpriseWidget(s: WidgetScope, m: Modifier) {
    val ctx = LocalContext.current
    val kind = s.opt("pool")
    val id = s.widget.id
    val libs = Libraries.all
    LaunchedEffect(id, kind, libs) { Surprise.ensure(id, kind) }
    val game = Surprise.current(id, kind)
    val spin by animateFloatAsState(Surprise.spins(id) * 360f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow), label = "dice")
    val lh = lineHeights()
    WidgetCard(s, m, accent = Palette.Lavender, cursorCount = if (game != null) 2 else 0, onClick = { i ->
        if (game == null) Toasts.show(Tx.s(R.string.widgets_random_none))
        else if (i == 1) Surprise.reroll(id, kind) else play(ctx, game)
    }) { focused, cursor ->
        if (game == null) {
            EmptyNote("🎲", if (kind == "favorites") Tx.s(R.string.widgets_favorites_empty) else Tx.s(R.string.widgets_no_games), Tx.s(R.string.widgets_random_nothing), Palette.Lavender, compact = s.small)
            return@WidgetCard
        }
        val dice = @Composable { mod: Modifier, size: Dp ->
            Box(
                mod.size(size).clip(CircleShape).background(if (focused && cursor == 1) Palette.Lavender else Palette.NightDeep.copy(alpha = 0.8f))
                    .widgetTap(s) { Surprise.reroll(id, kind) },
                contentAlignment = Alignment.Center,
            ) { Text("🎲", Modifier.graphicsLayer { rotationZ = spin }, fontSize = (size.value * 0.5f).sp, maxLines = 1) }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val pad = widgetPad(maxWidth, maxHeight).coerceAtMost(10.dp)
            val w = maxWidth - pad * 2
            val h = maxHeight - pad * 2
            val diceSize = (min(maxWidth, maxHeight) * 0.3f).coerceIn(20.dp, 30.dp)
            // A tile (the art with the name on it), stacked (art over the name) or a row, from the room there is.
            // A row needs about 80 dp for the name beside the art and the dice.
            val tile = s.small || w < 110.dp || h < 40.dp || (!s.high && h <= w * 1.1f && w - h - 10.dp - diceSize < 80.dp)
            val stacked = !tile && (s.high || h > w * 1.1f)
            Crossfade(game, label = "pick") { g ->
                when {
                    tile -> Box(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxSize().fadeMask(0f to 1f, 0.45f to 1f, 1f to 0.3f)) { GameArt(g) }
                        if (w >= 64.dp && h >= 44.dp) ShrinkText(g.title, MaterialTheme.typography.labelLarge.forNames().onArt(), Modifier.align(Alignment.BottomStart).padding(pad).fillMaxWidth(0.8f), maxLines = 2, minScale = 0.8f)
                    }
                    stacked -> Column(Modifier.fillMaxSize().padding(pad)) {
                        if (w >= 110.dp && h >= 150.dp) {
                            Header("🎲", Tx.s(R.string.widgets_random), Palette.Lavender, Modifier.padding(end = diceSize))
                            Spacer(Modifier.height(6.dp))
                        }
                        Box(Modifier.weight(1f).aspectRatio(1f, matchHeightConstraintsFirst = true).align(Alignment.CenterHorizontally).picked(focused && cursor == 0, Palette.Butter, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp))) { GameArt(g) }
                        Spacer(Modifier.height(6.dp))
                        Text(g.title, style = MaterialTheme.typography.titleSmall.forNames(), maxLines = if (h >= 140.dp) 2 else 1, overflow = TextOverflow.Ellipsis)
                        if (h >= 150.dp) Text(g.platform.name, style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    else -> Row(Modifier.fillMaxSize().padding(pad), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.fillMaxHeight().aspectRatio(1f).picked(focused && cursor == 0, Palette.Butter, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp))) { GameArt(g) }
                        // The name first, then the prompt and the system as the height allows.
                        val kept = fitting(listOf(lh.title, lh.small, lh.small, lh.title), h) // name, prompt, system, a second name line
                        Column(Modifier.weight(1f).padding(start = 10.dp, end = diceSize)) {
                            if (1 in kept) Text(Tx.s(R.string.widgets_random_how_about), style = MaterialTheme.typography.labelMedium, color = Palette.Lavender, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(g.title, style = MaterialTheme.typography.titleSmall.forNames(), maxLines = if (3 in kept) 2 else 1, overflow = TextOverflow.Ellipsis)
                            if (2 in kept) Text(g.platform.shortName, style = MaterialTheme.typography.labelSmall, color = Palette.forName(g.platform.id), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            dice(Modifier.align(Alignment.TopEnd).padding(if (tile) 4.dp else 6.dp), diceSize)
        }
    }
}

// ---------------------------------------------------------------- play stats

/** Today, the last 7 days and the streak, from the play history (hidden games only while revealed). */
class MiniStats(val today: Long, val week: Long, val days: LongArray, val streak: Int, val playedToday: Boolean)

@Composable
fun rememberMiniStats(): MiniStats {
    val sessions = HomeStore.sessions
    val hidden = Privacy.showHidden
    val view = Privacy.view
    val meta = Store.meta
    // Re-read every few minutes so "today" moves on at midnight.
    val day = rememberNow(5 * 60_000).let { LocalDate.now().toEpochDay() }
    return remember(sessions, view, meta, day) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val days = LongArray(7)
        val playDays = HashSet<LocalDate>()
        for (s in sessions) {
            if (!hidden && !Privacy.canShowKey(s.k)) continue
            val d = Instant.ofEpochMilli(s.s).atZone(zone).toLocalDate()
            playDays += d
            val ago = ChronoUnit.DAYS.between(d, today)
            if (ago in 0..6) days[(6 - ago).toInt()] += s.d
        }
        var d = if (today in playDays) today else today.minusDays(1)
        var streak = 0
        while (d in playDays) { streak++; d = d.minusDays(1) }
        MiniStats(days[6], days.sum(), days, streak, today in playDays)
    }
}

@Composable
private fun StatsWidget(s: WidgetScope, m: Modifier) {
    val st = rememberMiniStats()
    val streak = if (st.streak == 0) Tx.s(R.string.widgets_stats_no_streak) else Tx.p(R.plurals.widgets_stats_streak, st.streak)
    val streakColor = if (st.streak > 0) Palette.Peach else Palette.Muted
    val week = Tx.s(R.string.widgets_stats_week, shortPlay(st.week))
    val lh = lineHeights()
    WidgetCard(s, m, onClick = { StatsTabs.tab = StatsTabs.OVERVIEW; if (Nav.route != Route.Stats) Nav.go(Route.Stats) }) { _, _ ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val pad = widgetPad(maxWidth, maxHeight)
            val w = maxWidth - pad * 2
            val h = maxHeight - pad * 2
            Box(Modifier.fillMaxSize().padding(pad)) {
                if (!s.small && w >= 170.dp && h < w * 0.75f) {
                    // The numbers beside the week's bars; the lines after today's time go first when it's low.
                    val kept = fitting(listOf(lh.large, lh.title, lh.small, lh.small), h) // today, label, week, streak
                    val colW = (w * 0.45f).coerceIn(84.dp, 130.dp)
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.width(colW)) {
                            if (1 in kept) FitLine(Tx.s(R.string.widgets_stats_today_star), MaterialTheme.typography.labelLarge, Modifier.fillMaxWidth(), Palette.Butter)
                            FitLine(shortPlay(st.today), MaterialTheme.typography.titleLarge, Modifier.fillMaxWidth())
                            if (2 in kept) FitLine(week, MaterialTheme.typography.labelMedium, Modifier.fillMaxWidth(), Palette.Mint)
                            if (3 in kept) FitLine(streak, MaterialTheme.typography.labelMedium, Modifier.fillMaxWidth(), streakColor)
                        }
                        Spacer(Modifier.width(12.dp))
                        WeekBars(st.days, Modifier.weight(1f).fillMaxHeight(), labels = s.size == Wide && h >= 60.dp)
                    }
                } else {
                    // Stacked: today's time first, then its label, the streak, the week and the header; the bars take
                    // what's left when that's enough to read them.
                    val headed = s.high && w >= 110.dp
                    val heights = listOf(lh.head, lh.title, lh.title, lh.title, lh.title + 6.dp) // today, label, streak, week, header
                    val wanted = listOf(true, true, true, s.high, headed)
                    val kept = fitting(heights.mapIndexed { i, d -> if (wanted[i]) d else 9999.dp }, h)
                    val left = h - kept.sumOf { heights[it].value.toDouble() }.dp
                    val bars = s.high && left >= 44.dp
                    Column(Modifier.fillMaxSize(), verticalArrangement = if (bars) Arrangement.Top else Arrangement.Center) {
                        if (4 in kept) {
                            Header("★", Tx.s(R.string.widgets_stats_play_time), Palette.Butter)
                            Spacer(Modifier.height(6.dp))
                        }
                        if (1 in kept) FitLine(if (s.high) Tx.s(R.string.widgets_stats_today) else Tx.s(R.string.widgets_stats_today_star), if (s.high) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge, Modifier.fillMaxWidth(), if (s.high) Palette.Muted else Palette.Butter)
                        FitLine(shortPlay(st.today), MaterialTheme.typography.headlineSmall, Modifier.fillMaxWidth())
                        if (3 in kept) FitLine(week, MaterialTheme.typography.labelLarge, Modifier.fillMaxWidth(), Palette.Mint)
                        if (2 in kept) FitLine(streak, if (s.high) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium, Modifier.fillMaxWidth(), streakColor)
                        if (bars) {
                            Spacer(Modifier.height(8.dp))
                            WeekBars(st.days, Modifier.fillMaxWidth().weight(1f), labels = left >= 64.dp)
                        }
                    }
                }
            }
        }
    }
}

private val DAY_LETTERS get() = DateTimeFormatter.ofPattern(Tx.s(R.string.widgets_date_day_letter), Lang.locale)

/** The last 7 days as soft bars that grow in; today is the warm one at the end (the right, or the left in right to left). */
@Composable
private fun WeekBars(days: LongArray, modifier: Modifier, labels: Boolean) {
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessVeryLow)) }
    val today = LocalDate.now()
    Column(modifier) {
        // Today at the end, like the day letters under it: mirrored in right to left.
        Canvas(Modifier.fillMaxWidth().weight(1f).mirroredInRtl()) {
            val max = maxOf(days.max(), 20 * 60L).toFloat()
            val slot = size.width / 7f
            val barW = slot * 0.56f
            val base = size.height - 2.dp.toPx()
            for (i in 0 until 7) {
                val cx = slot * i + slot / 2
                val v = days[i]
                if (v == 0L) {
                    drawCircle(Palette.Muted.copy(alpha = 0.4f), 2.5.dp.toPx(), Offset(cx, base - 2.5.dp.toPx()))
                    continue
                }
                val h = ((base - 4.dp.toPx()) * (v / max) * grow.value).coerceAtLeast(5.dp.toPx())
                val brush = if (i == 6) Brush.verticalGradient(listOf(Palette.Butter, Palette.Peach), startY = base - h, endY = base)
                else Brush.verticalGradient(listOf(Palette.Mint, Palette.Sky.copy(alpha = 0.7f)), startY = base - h, endY = base)
                drawRoundRect(brush, Offset(cx - barW / 2, base - h), Size(barW, h), CornerRadius(barW / 2))
            }
        }
        if (labels) {
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    Text(
                        today.minusDays((6 - i).toLong()).format(DAY_LETTERS), Modifier.weight(1f), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall, color = if (i == 6) Palette.Peach else Palette.Muted,
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- achievements

/**
 * Recent RetroAchievements unlocks, fetched at most every 10 minutes and only while a widget shows them. The widget
 * adds Steam's from what SteamAchievements already has, so it never asks Steam itself.
 */
object RaRecent {
    var list by mutableStateOf<List<RetroAchievements.Earned>?>(null)
        private set
    var at = 0L
    var version by mutableIntStateOf(0)

    suspend fun refresh() {
        if (!RetroAchievements.enabled) return
        if (list != null && System.currentTimeMillis() - at < 10 * 60_000L) return
        at = System.currentTimeMillis()
        list = RetroAchievements.recent()
    }
}

@Composable
private fun AchievementsWidget(s: WidgetScope, m: Modifier) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner, RaRecent.version) { owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { RaRecent.refresh() } }
    // RetroAchievements' unlocks and Steam's cached ones, newest first, in one list (Steam's with a Steam pill on the tab).
    val ra = RetroAchievements.enabled
    val raList = if (ra) RaRecent.list else emptyList()
    val steamRecords = io.github.zahakj.tandem.SteamAchievements.games.values.toList()
    val list: List<RecentUnlock>? = remember(raList, steamRecords, Libraries.all, Privacy.view) {
        raList?.let { r -> mergedRecent(r, steamRecentUnlocks(steamGameEntries())) }
    }
    val lh = lineHeights()
    WidgetCard(s, m, onClick = { StatsTabs.tab = StatsTabs.ACHIEVEMENTS; if (Nav.route != Route.Stats) Nav.go(Route.Stats) }) { _, _ ->
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val pad = widgetPad(maxWidth, maxHeight)
            val w = maxWidth - pad * 2
            val h = maxHeight - pad * 2
            Column(Modifier.fillMaxSize().padding(pad)) {
                if (list == null || list.isEmpty()) {
                    if (h >= 80.dp) Header("🏆", Tx.s(R.string.widgets_achievements), Palette.Butter)
                    EmptyNote("🏆", if (list == null) Tx.s(R.string.widgets_checking) else Tx.s(R.string.widgets_ach_none), if (list == null) null else Tx.s(R.string.widgets_ach_next), Palette.Butter, compact = true)
                    return@Column
                }
                val first = list.first()
                if (s.high || h > w * 1.1f) {
                    if (h >= 100.dp) {
                        Header("🏆", Tx.s(R.string.widgets_ach_latest_all), Palette.Butter)
                        Spacer(Modifier.height(6.dp))
                    }
                    // Badges with their names when there's width for them, else the badges alone.
                    val named = w >= 120.dp
                    val badge = min(40.dp, w)
                    BoxWithConstraints(Modifier.weight(1f)) {
                        val n = ((maxHeight + 6.dp) / (badge + 6.dp)).toInt().coerceAtLeast(1)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (a in list.take(n)) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.height(badge)) {
                                AsyncImage(a.badge, null, Modifier.size(badge).clip(RoundedCornerShape(8.dp)))
                                if (named) Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                    Text(a.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${a.game} · ${a.line}", style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                } else {
                    // The newest badge beside its name, then the label and the game as the height allows.
                    val kept = fitting(listOf(lh.title, lh.small, lh.small, lh.small), h) // title, label, game, game's second line
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(first.badge, null, Modifier.size(min(h, 58.dp)).clip(RoundedCornerShape(12.dp)))
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            if (1 in kept) Text(Tx.s(R.string.widgets_ach_latest), style = MaterialTheme.typography.labelMedium, color = Palette.Butter, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(first.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (2 in kept) Text("${first.game} · ${first.line}", style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = if (3 in kept) 2 else 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (s.size == Wide && w >= 300.dp) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (a in list.drop(1).take(3)) AsyncImage(a.badge, null, Modifier.size(min(h, 38.dp)).clip(RoundedCornerShape(8.dp)))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Pip

@Composable
private fun PipWidget(s: WidgetScope, m: Modifier) {
    val st = rememberMiniStats()
    val now = rememberNow(60_000)
    val hour = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), ZoneId.systemDefault()).hour
    val unplayed = rememberGames { Collections.neverPlayed() }.size
    val mood = when (s.opt("mood")) {
        "happy" -> 0
        "excited" -> 1
        "sleepy" -> 2
        else -> when {
            hour < 6 -> 2
            st.streak >= 3 || st.playedToday -> 1
            else -> 0
        }
    }
    val lines = remember(hour / 3, st.streak, st.playedToday, unplayed, Lang.revision.intValue) { pipLines(hour, st, unplayed) }
    var line by remember { mutableIntStateOf(0) }
    val hop = remember { Animatable(0f) }
    var hops by remember { mutableIntStateOf(0) }
    LaunchedEffect(hops) {
        if (hops == 0) return@LaunchedEffect
        hop.snapTo(0f)
        hop.animateTo(1f, tween(140)); hop.animateTo(0f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
    }
    val talk = s.on("talk")
    val text = lines[line % lines.size]
    WidgetCard(s, m, accent = Palette.Peach, onClick = { line++; hops++ }) { _, _ ->
        val pip = @Composable { size: Dp -> Pip(size, Modifier.graphicsLayer { translationY = -hop.value * size.toPx() * 0.18f }, mood = mood) }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val pad = widgetPad(maxWidth, maxHeight)
            val w = maxWidth - pad * 2
            val h = maxHeight - pad * 2
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                if (w >= h * 1.4f && w >= 150.dp) {
                    // Pip beside the bubble, when the bubble gets room to say something.
                    val size = min(h, 72.dp)
                    val bubble = talk && w - size - 10.dp >= 90.dp
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        pip(size)
                        Spacer(Modifier.width(10.dp))
                        if (bubble) Bubble(text, Modifier.weight(1f), small = h < 64.dp)
                        else FitLine(Tx.s(R.string.widgets_pip), MaterialTheme.typography.titleLarge, Modifier.weight(1f), Palette.Peach)
                    }
                } else {
                    // Pip over its words, which go first when they would leave Pip too small.
                    val big = s.high && w >= 110.dp
                    val words = if (big) 74.dp else (32 * androidx.compose.ui.platform.LocalDensity.current.fontScale).dp
                    // Its longest word must fit a line, or the words would break mid-word ("Afterno / on"): Pip alone then.
                    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
                    val wordStyle = MaterialTheme.typography.labelSmall
                    val longest = remember(text, wordStyle) {
                        text.split(' ').maxOfOrNull { measurer.measure(it, wordStyle, softWrap = false).size.width } ?: 0
                    }
                    val fits = with(androidx.compose.ui.platform.LocalDensity.current) { longest <= w.roundToPx() }
                    val said = talk && fits && h - words - 6.dp >= max(min(w, h) * 0.5f, 40.dp)
                    val size = min(min(w, h - if (said) words + 6.dp else 0.dp), if (big) 96.dp else if (said) 52.dp else 72.dp)
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        pip(size)
                        if (said) {
                            Spacer(Modifier.height(6.dp))
                            if (big) Bubble(text, Modifier.fillMaxWidth().heightIn(max = words))
                            else ShrinkToFit(Modifier.fillMaxWidth().heightIn(max = words), wrap = true) {
                                Text(text, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Pip's speech bubble: the words wrap, and shrink rather than lose their end when the bubble is short. */
@Composable
private fun Bubble(text: String, modifier: Modifier, small: Boolean = false) {
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(Palette.CardHigh).padding(horizontal = 10.dp, vertical = if (small) 4.dp else 7.dp)) {
        ShrinkToFit(wrap = true) {
            Text(text, style = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun pipLines(hour: Int, st: MiniStats, unplayed: Int): List<String> = buildList {
    when (hour) {
        in 0..5 -> { add(Tx.s(R.string.widgets_pip_late)); add(Tx.s(R.string.widgets_pip_bed)) }
        in 6..11 -> add(Tx.s(R.string.widgets_pip_morning))
        in 12..17 -> add(Tx.s(R.string.widgets_pip_afternoon))
        else -> add(Tx.s(R.string.widgets_pip_evening))
    }
    when {
        st.streak >= 2 && st.playedToday -> add(Tx.p(R.plurals.widgets_pip_streak, st.streak))
        st.streak >= 1 && !st.playedToday -> add(Tx.p(R.plurals.widgets_pip_keep_streak, st.streak))
        st.playedToday -> add(Tx.s(R.string.widgets_pip_today, shortPlay(st.today)))
        else -> add(Tx.s(R.string.widgets_pip_missed))
    }
    if (unplayed > 0) add(Tx.p(R.plurals.widgets_pip_untried, unplayed))
    add(Tx.s(R.string.widgets_pip_surprise, Prompts.words(io.github.zahakj.tandem.Command.Surprise)))
    add(Tx.s(R.string.widgets_pip_switcher, Prompts.words(io.github.zahakj.tandem.Command.Switcher)))
    add(Tx.s(R.string.widgets_pip_here))
}

// ---------------------------------------------------------------- system monitor

@Composable
private fun SysmonWidget(s: WidgetScope, m: Modifier) {
    val ctx = LocalContext.current
    val mem = rememberPolled(5_000) { DeviceInfo.memory(ctx) }
    val temp = rememberPolled(10_000) { DeviceInfo.cpuTempC() }
    val now = rememberNow(60_000)
    val uptime = if (s.on("uptime")) now.let { Tx.s(R.string.widgets_sys_uptime, hm(SystemClock.elapsedRealtime() / 60_000)) } else null
    val lh = lineHeights()
    // A opens System on its Memory tab: what is using the memory, to resume or close (SystemApp.kt).
    WidgetCard(s, m, accent = Palette.Sky, onClick = { SystemUi.open(SystemUi.MEMORY) }) { _, _ ->
        if (mem == null) {
            EmptyNote("▤", Tx.s(R.string.widgets_sys_title), Tx.s(R.string.widgets_checking), Palette.Sky, compact = true)
            return@WidgetCard
        }
        val color = fullnessColor(mem.usedFraction, Palette.Sky)
        val ring = @Composable { size: Dp ->
            Ring(mem.usedFraction, color, Modifier.size(size), stroke = ringStroke(size)) {
                RingLabel(size) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (size >= 50.dp) Text(Tx.s(R.string.widgets_sys_ram), style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1)
                        Text("${(mem.usedFraction * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
        val tempText = temp?.let { Tx.s(R.string.widgets_sys_cpu, "${"%.0f".format(Lang.locale, it)}°C") }
        val tempColor = temp?.let { if (it >= 70) Palette.Peach else if (it >= 55) Palette.Butter else Palette.Mint } ?: Palette.Muted
        val free = Tx.s(R.string.widgets_free, bytes(ctx, mem.free))
        val total = Tx.s(R.string.widgets_sys_of, bytes(ctx, mem.total))
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val pad = widgetPad(maxWidth, maxHeight)
            val w = maxWidth - pad * 2
            val h = maxHeight - pad * 2
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                if (w >= h * 1.5f && w >= 140.dp) {
                    // The ring beside the lines: the free memory first, then the CPU, the label, the total and the uptime.
                    val heights = listOf(lh.title, lh.small, lh.small, lh.small, lh.small) // free, CPU, label, total, uptime
                    val wanted = listOf(true, tempText != null, true, true, uptime != null)
                    val kept = fitting(heights.mapIndexed { i, d -> if (wanted[i]) d else 9999.dp }, h)
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        ring(min(h, 62.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                            if (2 in kept) FitLine(Tx.s(R.string.widgets_sys_memory), MaterialTheme.typography.labelMedium, color = Palette.Sky)
                            FitLine(free, MaterialTheme.typography.titleSmall)
                            if (3 in kept) FitLine(total, MaterialTheme.typography.labelSmall, color = Palette.Muted)
                            if (1 in kept) FitLine(tempText!!, MaterialTheme.typography.labelMedium, color = tempColor)
                            if (4 in kept) FitLine(uptime!!, MaterialTheme.typography.labelMedium, color = Palette.Muted)
                        }
                    }
                } else {
                    // Stacked: the ring keeps at least about half the cell; the lines that don't fit under it go.
                    val big = s.high && w >= 110.dp
                    val heights = listOf(if (big) lh.title else lh.small, lh.small, lh.small, lh.small, lh.small) // free, CPU, label, total, uptime
                    val wanted = listOf(true, tempText != null, big, big, big && uptime != null)
                    val kept = fitting(heights.mapIndexed { i, d -> if (wanted[i]) d else 9999.dp }, h - 3.dp, keep = max(h * 0.5f, 30.dp))
                    val used = kept.sumOf { heights[it].value.toDouble() }.dp
                    val ringSize = min(min(w, h - used - if (kept.isEmpty()) 0.dp else 3.dp), if (big) 84.dp else 56.dp)
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        ring(ringSize)
                        if (kept.isNotEmpty()) Spacer(Modifier.height(3.dp))
                        val line = Modifier.fillMaxWidth()
                        if (2 in kept) FitLine(Tx.s(R.string.widgets_sys_memory), MaterialTheme.typography.labelMedium, line, Palette.Sky, Alignment.Center)
                        if (0 in kept) FitLine(free, if (big) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelSmall, line, if (big) Palette.Text else Palette.Muted, Alignment.Center)
                        if (3 in kept) FitLine(total, MaterialTheme.typography.labelSmall, line, Palette.Muted, Alignment.Center)
                        if (1 in kept) FitLine(tempText!!, if (big) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall, line, tempColor, Alignment.Center)
                        if (4 in kept) FitLine(uptime!!, MaterialTheme.typography.labelMedium, line, Palette.Muted, Alignment.Center)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- app shortcuts

@Composable
private fun AppsWidget(s: WidgetScope, m: Modifier) {
    val ctx = LocalContext.current
    val resumes = (Host.activity as? MainActivity)?.resumeCount?.intValue ?: 0
    val apps = remember(HomeStore.settings.dock, resumes) { Dock.pinned(ctx) }
    val lh = lineHeights()
    BoxWithConstraints(m) {
        val vertical = s.size == Tall
        val pad = widgetPad(maxWidth, maxHeight).coerceAtMost(if (vertical) 10.dp else 8.dp)
        val innerW = maxWidth - pad * 2
        val innerH = maxHeight - pad * 2
        // Names beside (in a column) or under (in a row) the icons only when there is room for them.
        val named = if (vertical) innerW >= 110.dp else innerH >= 40.dp + lh.small + 8.dp
        val headed = vertical && innerW >= 90.dp && innerH >= 120.dp
        val rowH = if (vertical) (if (named) 36.dp else min(innerW, 44.dp)) else 0.dp
        val icon = if (vertical) rowH - 8.dp else (innerH - 8.dp - if (named) lh.small else 0.dp).coerceIn(16.dp, 40.dp)
        val tileW = if (vertical) innerW else if (named) 58.dp else icon + 8.dp
        val fit = if (vertical) ((innerH - (if (headed) lh.title + 4.dp else 0.dp) + 4.dp) / (rowH + 4.dp)).toInt().coerceAtLeast(1)
        else ((innerW + 4.dp) / (tileW + 4.dp)).toInt().coerceAtLeast(1)
        val shown = apps.take(fit - 1)
        val count = shown.size + 1
        WidgetCard(s, Modifier.fillMaxSize(), cursorCount = count, vertical = vertical, onClick = { i ->
            if (i < shown.size) Dock.open(Host.activity ?: ctx, shown[i]) else Panels.openApps()
        }) { focused, cursor ->
            val tile = @Composable { i: Int, mod: Modifier ->
                val on = focused && cursor == i
                val pkg = shown.getOrNull(i)
                val label = if (pkg != null) RunningGames.appLabel(ctx, pkg) else Tx.s(R.string.widgets_apps_all)
                val glyph = @Composable {
                    if (pkg != null) AppIcon(pkg, Modifier.size(icon))
                    else Box(Modifier.size(icon).clip(RoundedCornerShape(12.dp)).background(Palette.Sky.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        Text("⊞", color = Palette.Sky, style = MaterialTheme.typography.titleLarge.copy(fontSize = (icon.value * 0.5f).coerceAtMost(18f).sp), maxLines = 1)
                    }
                }
                if (vertical) {
                    Row(
                        mod.fillMaxWidth().height(rowH).clip(RoundedCornerShape(10.dp)).background(if (on) Palette.Sky.copy(alpha = 0.22f) else Color.Transparent)
                            .widgetTap(s) { if (pkg != null) Dock.open(Host.activity ?: ctx, pkg) else Panels.openApps() },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (named) Arrangement.Start else Arrangement.Center,
                    ) {
                        Box(Modifier.padding(4.dp)) { glyph() }
                        if (named) Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Column(
                        mod.width(tileW).picked(on, Palette.Sky, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp))
                            .widgetTap(s) { if (pkg != null) Dock.open(Host.activity ?: ctx, pkg) else Panels.openApps() }.padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        glyph()
                        if (named) Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    }
                }
            }
            if (vertical) Column(Modifier.fillMaxSize().padding(pad), verticalArrangement = Arrangement.spacedBy(4.dp, if (headed) Alignment.Top else Alignment.CenterVertically)) {
                if (headed) Header("⊞", Tx.s(R.string.widgets_apps_title), Palette.Sky)
                for (i in 0 until count) tile(i, Modifier)
            } else Row(Modifier.fillMaxSize().padding(pad), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                for (i in 0 until count) tile(i, Modifier)
            }
        }
    }
}

// ---------------------------------------------------------------- greeting

@Composable
private fun GreetingWidget(s: WidgetScope, m: Modifier) {
    val ctx = LocalContext.current
    val now = rememberNow(60_000)
    val date = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), ZoneId.systemDefault())
    val hour = date.hour
    val hello = Tx.s(when (hour) { in 5..11 -> R.string.widgets_hello_morning; in 12..17 -> R.string.widgets_hello_afternoon; in 18..22 -> R.string.widgets_hello_evening; else -> R.string.widgets_pip_late })
    val total = rememberGames { Collections.visibleGames() }.size
    val last = rememberGames { Collections.continuePlaying().take(1) }.firstOrNull()
    val time = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, Lang.locale).format(java.util.Date(now))
    val games = if (total == 0) listOf(Tx.s(R.string.widgets_no_games)) else listOf(Tx.p(R.plurals.widgets_greeting_ready, total), Tx.p(R.plurals.widgets_greeting_games, total))
    val lh = lineHeights()
    val fs = androidx.compose.ui.platform.LocalDensity.current.fontScale
    WidgetCard(s, m, accent = Palette.Lavender, onClick = { if (last != null) play(ctx, last) else Toasts.show(hello) }) { _, _ ->
        val lastCard = @Composable { mod: Modifier ->
            if (last != null) Row(
                mod.clip(RoundedCornerShape(14.dp)).background(Palette.Lavender.copy(alpha = 0.14f)).widgetTap(s) { play(ctx, last) }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))) { GameArt(last) }
                Column(Modifier.weight(1f, fill = false).padding(start = 9.dp)) {
                    Text(Tx.s(R.string.widgets_last_played), style = MaterialTheme.typography.labelSmall, color = Palette.Mint, maxLines = 1)
                    Text(last.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val pad = widgetPad(maxWidth, maxHeight).coerceAtMost(if (s.high) 14.dp else 10.dp)
            val w = maxWidth - pad * 2
            val h = maxHeight - pad * 2
            Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.Center) {
                if (s.high || h > w * 1.1f) {
                    // Pip over the time, the hello and the game count; the count, then the hello go first when it's
                    // low or narrow, and Pip takes what's left.
                    val roomy = w > 200.dp && h > 260.dp && last != null
                    val heights = listOf((44 * fs).dp, lh.large, (18 * fs).dp) // time, hello, games
                    val wanted = listOf(true, w >= 100.dp, w >= 100.dp)
                    val room = h - 10.dp - if (roomy) 72.dp else 0.dp
                    val kept = fitting(heights.mapIndexed { i, d -> if (wanted[i]) d else 9999.dp }, room, keep = min(w, h * 0.3f))
                    val used = kept.sumOf { heights[it].value.toDouble() }.dp
                    val pip = minOf(h * 0.38f, 130.dp, room - used, w)
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Pip(pip, mood = if (hour in 0..5) 2 else 1)
                        Spacer(Modifier.height(10.dp))
                        if (0 in kept) FitLine(time, MaterialTheme.typography.displaySmall, Modifier.widthIn(max = w), alignment = Alignment.Center)
                        if (1 in kept) FitLine(hello, MaterialTheme.typography.titleLarge, Modifier.widthIn(max = w), Palette.Peach, Alignment.Center)
                        if (2 in kept) FirstFit(games, MaterialTheme.typography.bodyMedium, Modifier.widthIn(max = w), Palette.Muted, Alignment.Center)
                        if (roomy) {
                            Spacer(Modifier.height(12.dp))
                            lastCard(Modifier.widthIn(max = min(w, 320.dp)))
                        }
                    }
                } else {
                    // Pip beside the time, the hello and the game count, dropping the count, then the hello, when low.
                    val kept = fitting(listOf(lh.head, lh.title, lh.small), h) // time, hello, games
                    val card = s.size == Wide && last != null && w >= 330.dp && h >= 60.dp
                    Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Pip(min(h, 64.dp), mood = if (hour in 0..5) 2 else 1)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            FitLine(time, MaterialTheme.typography.headlineSmall, Modifier.fillMaxWidth())
                            if (1 in kept) FitLine(hello, MaterialTheme.typography.titleSmall, Modifier.fillMaxWidth(), Palette.Peach)
                            if (2 in kept) FirstFit(games, MaterialTheme.typography.labelMedium, Modifier.fillMaxWidth(), Palette.Muted)
                        }
                        if (card) lastCard(Modifier.widthIn(max = 190.dp))
                    }
                }
            }
        }
    }
}
