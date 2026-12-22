package io.github.zahakj.tandem.ui

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.github.zahakj.tandem.BuildConfig
import io.github.zahakj.tandem.Dates
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.Updates
import io.github.zahakj.tandem.data.BarFacts
import io.github.zahakj.tandem.data.ExtrasStore
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.PanelFacts
import io.github.zahakj.tandem.data.PlaySession
import io.github.zahakj.tandem.data.PlazaStore
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.data.TrophyList
import io.github.zahakj.tandem.data.TrophyTier
import io.github.zahakj.tandem.data.WidgetStore
import io.github.zahakj.tandem.pass.PassBook
import io.github.zahakj.tandem.pass.TandemPass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The bottom screen while a system bar button is highlighted (BottomScreen.kt): a live widget of what that tool holds,
 * one card in the theme's own colour leaning a little towards the tool's hue, with a soft glow drifting behind it and
 * the tool's glyph large in a corner. Its head is the tool (tap it to open the tool); its body is what the tool
 * knows now, drawn as rings, a chart, a day's ribbon, pictures and covers, each of which opens the tool on that very
 * thing when tapped. Motion is a gentle entrance (rings and bars fill, pictures drift) that holds still with Reduce
 * motion; the glow moves on the shared Ambient clock in its own layer, so nothing recomposes per frame.
 * The numbers come from PanelFacts and BarFacts (data/, unit-tested).
 */

/** The bottom screen's panel for bar button [id]. */
@Composable
fun SystemBarPreview(id: String) {
    val app = SystemBar.item(id) ?: return
    val live = rememberBarLive()[id] ?: BarLive()
    val tone = SystemBar.tone(id)
    val t = Themes.live
    // The theme's card, leaning towards the tool's hue, made opaque enough for the theme's text on any wallpaper.
    val l = remember(t.card, t.text, t.muted, tone) { Legible.of(t, base = lerp(t.card.copy(alpha = 1f), tone, 0.14f)) }
    val ctx = LocalContext.current
    val shape = RoundedCornerShape(26.dp)
    Column(Modifier.fillMaxSize().clearOfNowPlaying().padding(horizontal = 18.dp, vertical = 16.dp)) {
        CompositionLocalProvider(LocalLegible provides l) {
            Box(Modifier.fillMaxWidth().weight(1f).riseIn(id, 0, 16.dp).clip(shape).background(l.surface)) {
                PanelGlow(id, tone)
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    PanelHead(id, app.title, live.line ?: app.blurb, tone, l) { openTool(ctx, id) }
                    Spacer(Modifier.height(14.dp))
                    // The body picks its arrangement from the room it gets: side by side on a wide screen (the
                    // bottom screen held level, or the details on the top screen with the screens swapped), stacked
                    // on a tall one.
                    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).riseIn(id, 1, 10.dp, fromScale = 0.97f)) {
                        val wide = maxWidth > maxHeight * 1.25f
                        when (id) {
                            "stats" -> StatsPanel(l, ctx, wide)
                            "achievements" -> TrophiesPanel(l, ctx, wide)
                            "journal" -> JournalPanel(l, ctx)
                            "gallery" -> GalleryPanel(l, ctx, wide)
                            "upnext" -> UpNextPanel(l, ctx, wide)
                            PlazaUi.ID -> PlazaPanel(l, ctx)
                            else -> SettingsPanel(l, ctx, wide)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        // On a dark pill: the bottom screen's wallpaper can be bright just there.
        Row(
            Modifier.align(Alignment.CenterHorizontally).background(Palette.NightDeep.copy(alpha = 0.7f), RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            ButtonHint("A", Tx.s(R.string.screens_hint_open), tone)
            ButtonHint("Y", Tx.s(R.string.screens_hint_options), Palette.Butter)
        }
    }
}

// --- Opening -------------------------------------------------------------------------------------------------------

/** Opens tool [id] on the other screen, B coming back to its bar button, after [prepare] (where to land in it). */
private fun openTool(ctx: Context, id: String, prepare: () -> Unit = {}) {
    prepare()
    TopBarFocus.returnTo = id
    SystemBar.open(ctx, id)
}

/**
 * A tap target in a panel: it gives a little under the finger and opens on the tap, with the select sound (a panel
 * has no highlight of its own, so one tap is enough). Read in the layer, so a press never recomposes.
 */
@Composable
private fun Modifier.panelTap(onTap: () -> Unit): Modifier {
    val pressed = remember { mutableStateOf(false) }
    val sink by animateFloatAsState(if (pressed.value) 0.95f else 1f, spring(dampingRatio = 0.55f, stiffness = 700f), label = "panel-tap")
    val action by rememberUpdatedState(onTap)
    return graphicsLayer { scaleX = sink; scaleY = sink }.pointerInput(Unit) {
        detectTapGestures(
            onPress = { pressed.value = true; tryAwaitRelease(); pressed.value = false },
            onTap = { Sounds.select(); action() },
        )
    }
}

// --- The card ------------------------------------------------------------------------------------------------------

/**
 * Behind the card's content: two soft glows of the tool's hue that drift slowly (still with Reduce motion or
 * floating off), and the tool's glyph, large and faint, tipped into the far corner. Its own layer: the drift redraws
 * only this.
 */
@Composable
private fun BoxScope.PanelGlow(id: String, tone: Color) {
    val moving = rememberAmbient(Flair.floating)
    val second = lerp(tone, Palette.Accent, 0.45f)
    Spacer(
        Modifier.matchParentSize().graphicsLayer { }.drawBehind {
            val p = if (moving) Ambient.loop(16_000) * 2f * PI.toFloat() else 0.6f
            val r = size.minDimension
            drawCircle(
                Brush.radialGradient(listOf(tone.copy(alpha = 0.30f), Color.Transparent), Offset(r * (0.18f + 0.06f * sin(p)), r * (0.1f + 0.05f * cos(p))), r * 0.75f),
                radius = r * 0.75f, center = Offset(r * (0.18f + 0.06f * sin(p)), r * (0.1f + 0.05f * cos(p))),
            )
            val c2 = Offset(size.width - r * (0.2f + 0.07f * cos(p * 1.3f)), size.height - r * (0.18f + 0.05f * sin(p)))
            drawCircle(Brush.radialGradient(listOf(second.copy(alpha = 0.16f), Color.Transparent), c2, r * 0.7f), radius = r * 0.7f, center = c2)
        },
    )
    GlyphIcon(
        SystemBar.glyph(id), tone.copy(alpha = 0.09f),
        Modifier.align(Alignment.BottomEnd).offset(x = 46.dp, y = 40.dp).size(190.dp).floating(id.hashCode(), bob = 3.dp, periodMs = 7000, tilt = 2f)
            .graphicsLayer { rotationZ = -14f },
    )
}

/** The head: the bar's own button, the tool's name and what it says now, and an arrow that opens it. */
@Composable
private fun PanelHead(id: String, title: String, line: String, tone: Color, l: Legible, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().panelTap(open), verticalAlignment = Alignment.CenterVertically) {
        Box(contentAlignment = Alignment.Center) {
            // A soft halo of the tool's colour around its button.
            Spacer(Modifier.size(64.dp).background(Brush.radialGradient(listOf(tone.copy(alpha = 0.35f), Color.Transparent)), CircleShape))
            Box(Modifier.floating(id.hashCode() + 7, bob = 2.dp, periodMs = 4200, tilt = 0f)) { BarButton(id, 50.dp) }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(line, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = l.accent(tone), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.size(36.dp).background(tone.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) {
            GlyphIcon(Glyph.Forward, l.accent(tone, Contrast.LARGE), Modifier.size(18.dp).mirroredInRtl())
        }
    }
}

/** A rounded tile inside the card: a shade of the card's own text over it, so it reads in light and dark themes. */
@Composable
private fun Tile(l: Legible, modifier: Modifier = Modifier, padding: Dp = 12.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.background(l.text.copy(alpha = 0.06f), RoundedCornerShape(18.dp)).padding(padding), content = content)
}

/** A small heading inside a panel. */
@Composable
private fun Heading(text: String, l: Legible, color: Color, modifier: Modifier = Modifier) {
    Text(text.uppercase(Lang.locale), modifier, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = l.accent(color), maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** A small tag in a colour that reads on the card. */
@Composable
private fun Tag(text: String, color: Color, l: Legible) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.2f)).padding(horizontal = 9.dp, vertical = 3.dp)) {
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = l.accent(color), maxLines = 1)
    }
}

/** Nothing to show yet: Pip and one line, the tool still a tap away. */
@Composable
private fun PanelEmpty(text: String, l: Legible) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Pip(84.dp, mood = 1)
        Spacer(Modifier.height(12.dp))
        Text(text, Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyLarge, color = l.muted, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** 0 to 1 once, with a soft spring, as a panel comes in (straight to 1 with Reduce motion). Read it while drawing. */
@Composable
private fun rememberGrow(key: Any?): Animatable<Float, *> {
    val g = remember(key) { Animatable(if (Flair.entering) 0f else 1f) }
    LaunchedEffect(key) { g.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 90f)) }
    return g
}

/**
 * A progress ring: a quiet track and an arc of [colors] filling clockwise from the top (anticlockwise in right to
 * left) to [share], growing in. [content] sits in the middle.
 */
@Composable
private fun Ring(share: Float, colors: List<Color>, l: Legible, size: Dp, stroke: Dp = 12.dp, key: Any? = share, content: @Composable BoxScope.() -> Unit) {
    val grow = rememberGrow(key)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        val track = l.text.copy(alpha = 0.09f)
        Canvas(Modifier.fillMaxSize().mirroredInRtl()) {
            val w = stroke.toPx()
            val inset = w / 2f
            val arcSize = Size(this.size.width - w, this.size.height - w)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
            val sweep = 360f * share * grow.value
            if (sweep > 0.5f) rotate(-90f) {
                drawArc(Brush.sweepGradient(colors + colors.first()), 0f, sweep, false, Offset(inset, inset), arcSize, style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

/** A value with its glyph and what it is, for the column beside a ring. */
@Composable
private fun StatLine(glyph: Glyph, value: String, label: String, color: Color, l: Legible) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        GlyphChip(glyph, l.accent(color, Contrast.LARGE), 32.dp, round = true)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(label, style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Sessions that may be shown: hidden games' only while they are revealed. */
private fun visibleSessions(): List<PlaySession> = HomeStore.sessions.filter { Privacy.canShowKey(it.k) }

// --- Stats ---------------------------------------------------------------------------------------------------------

/** What the Stats panel shows, worked out once per change of the sessions. */
private class StatsWeek(val days: LongArray, val streak: Int, val usual: Long?, val change: Int?, val top: Pair<Game, Long>?)

/**
 * Stats: today as a ring against a usual day, the streak, the week and how it compares with the last; the week as
 * bars with a usual day's line across them; the game played most this week (tap: its sessions).
 */
@Composable
private fun StatsPanel(l: Legible, ctx: Context, wide: Boolean) {
    val sessions = HomeStore.sessions
    val view = Privacy.view
    val day = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val byKey = remember(Libraries.all) { Libraries.games.associateBy { it.key } }
    val w = remember(sessions, view, day, byKey) {
        val shown = visibleSessions()
        StatsWeek(
            BarFacts.lastDays(shown, day, zone), BarFacts.streak(shown, day, zone), PanelFacts.usualDay(shown, day, zone), PanelFacts.weekChange(shown, day, zone),
            PanelFacts.topGame(shown, day, zone) { k -> byKey[k]?.let { Privacy.canShow(it) } == true }?.let { (k, s) -> byKey[k]?.let { it to s } },
        )
    }
    if (w.days.all { it == 0L } && w.streak == 0 && w.usual == null) { PanelEmpty(Tx.s(R.string.bar_journal_none), l); return }
    if (wide) Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(168.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            TodayRing(w, l, 112.dp)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { StatsLines(w, l) }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) {
            WeekTile(w, day, l, Modifier.fillMaxWidth().weight(1f))
            w.top?.let { Spacer(Modifier.height(10.dp)); TopGame(it, l, ctx) }
        }
    } else Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TodayRing(w, l, 124.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { StatsLines(w, l) }
        }
        Spacer(Modifier.height(12.dp))
        WeekTile(w, day, l, Modifier.fillMaxWidth().weight(1f))
        w.top?.let { Spacer(Modifier.height(10.dp)); TopGame(it, l, ctx) }
    }
}

/** Today's play in a ring that fills towards a usual day. */
@Composable
private fun TodayRing(w: StatsWeek, l: Legible, size: Dp) {
    val today = w.days[6]
    Ring(PanelFacts.ringShare(today, w.usual), listOf(Palette.Mint, Palette.Sky, Palette.Mint), l, size, key = "stats") {
        Column(Modifier.padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ShrinkToFit { Text(formatPlayTime(today), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1) }
            Text(Tx.s(R.string.stats_today), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The streak, the week's total, and the week against the last (or a usual day, with no last week to weigh). */
@Composable
private fun StatsLines(w: StatsWeek, l: Legible) {
    StatLine(Glyph.Bolt, if (w.streak == 0) "–" else Tx.p(R.plurals.stats_tile_streak_days, w.streak), Tx.s(R.string.stats_tile_streak), Palette.Butter, l)
    StatLine(Glyph.Calendar, formatPlayTime(w.days.sum()), Tx.s(R.string.bar_stats_week_total), Palette.Sky, l)
    val ch = w.change
    if (ch != null) {
        val value = when { ch > 0 -> "▲ " + Tx.s(R.string.common_percent, ch); ch < 0 -> "▼ " + Tx.s(R.string.common_percent, -ch); else -> "=" }
        StatLine(Glyph.Chart, value, Tx.s(R.string.bar_stats_vs_last), Palette.Peach, l)
    } else if (w.usual != null) StatLine(Glyph.Clock, formatPlayTime(w.usual), Tx.s(R.string.bar_stats_usual), Palette.Peach, l)
}

/** The week's bars on a tile, the days under them. */
@Composable
private fun WeekTile(w: StatsWeek, day: LocalDate, l: Legible, modifier: Modifier) {
    Tile(l, modifier, padding = 10.dp) {
        Heading(Tx.s(R.string.bar_stats_week), l, Palette.Mint)
        Spacer(Modifier.height(8.dp))
        WeekBars(w.days, w.usual, l, Modifier.fillMaxWidth().weight(1f))
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            for (i in 0 until 7) {
                val date = day.minusDays((6 - i).toLong())
                Text(
                    date.dayOfWeek.getDisplayName(TextStyle.SHORT, Lang.locale), Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (i == 6) FontWeight.Bold else FontWeight.Normal),
                    color = if (i == 6) l.accent(Palette.Peach) else l.muted, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

/** The game played most this week: tap it for its sessions in Stats. */
@Composable
private fun TopGame(top: Pair<Game, Long>, l: Legible, ctx: Context) {
    val (g, secs) = top
    Row(
        Modifier.fillMaxWidth().panelTap {
            openTool(ctx, "stats") { PlaySessions.only = g.key }
            StatsTabs.tab = StatsTabs.SESSIONS
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))) { GameArt(g) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(Tx.s(R.string.bar_stats_top), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(g.title, style = MaterialTheme.typography.titleSmall.forNames().copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        Tag(formatPlayTime(secs), Palette.Mint, l)
    }
}

/**
 * The week as seven rounded bars, oldest at the start (the right in right to left), today lit warm; a dashed line
 * at a usual day's height. One canvas: the bars grow in as one.
 */
@Composable
private fun WeekBars(days: LongArray, usual: Long?, l: Legible, modifier: Modifier) {
    val grow = rememberGrow("week")
    val max = maxOf(days.maxOrNull() ?: 0L, usual ?: 0L, 30 * 60L).toFloat()
    val dot = l.muted.copy(alpha = 0.5f)
    val line = l.text.copy(alpha = 0.35f)
    Canvas(modifier.mirroredInRtl()) {
        val col = size.width / 7f
        val bw = minOf(col * 0.46f, 26.dp.toPx())
        val h = size.height
        for (i in 0 until 7) {
            val cx = col * i + col / 2f
            val v = days[i]
            if (v == 0L) {
                drawCircle(dot, 3.dp.toPx(), Offset(cx, h - 3.dp.toPx()))
                continue
            }
            val bh = (h * (v / max).coerceIn(0.05f, 1f) * grow.value).coerceAtLeast(bw)
            val today = i == 6
            drawRoundRect(
                Brush.verticalGradient(listOf(if (today) Palette.Butter else Palette.Mint, if (today) Palette.Peach else Palette.Sky.copy(alpha = 0.85f)), startY = h - bh, endY = h),
                Offset(cx - bw / 2f, h - bh), Size(bw, bh), CornerRadius(bw / 2f),
            )
        }
        if (usual != null && usual > 0) {
            val y = h - h * (usual / max) * grow.value
            drawLine(line, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
        }
    }
}

// --- Trophies ------------------------------------------------------------------------------------------------------

/** Trophies: earned of all as a ring with the count by metal, the latest three as cards, and the closest one to earn. */
@Composable
private fun TrophiesPanel(l: Legible, ctx: Context, wide: Boolean) {
    val record = ExtrasStore.trophies
    val known = remember { TrophyList.withMaster.associateBy { it.id } }
    val unlocked = remember(record) { record.unlocked.filterKeys { it in known } }
    val latest = remember(unlocked) { unlocked.entries.sortedByDescending { it.value }.take(3) }
    val facts by produceState<io.github.zahakj.tandem.data.TrophyFacts?>(null, HomeStore.sessions, Store.meta, Libraries.all, Privacy.view) {
        value = withContext(Dispatchers.Default) { runCatching { Trophies.facts() }.getOrNull() }
    }
    val f = facts
    val next = remember(f) { f?.let { ff -> TrophyList.withMaster.filter { !it.earned(ff) }.maxByOrNull { it.progress(ff) } } }
    if (latest.isEmpty() && next == null) { PanelEmpty(Tx.s(R.string.bar_trophies_none), l); return }
    val seen = ExtrasStore.settings.barSeen["achievements"]
    val fresh = remember(unlocked, seen) { BarFacts.newSince(unlocked, seen, System.currentTimeMillis()).toSet() }
    val open: (String?) -> Unit = { tid -> openTool(ctx, "achievements") { if (tid != null) FocusMemory.remember("stats:trophies", "t:$tid") } }

    @Composable
    fun Earned(size: Dp) = Ring(PanelFacts.share(unlocked.size, known.size), listOf(Palette.Butter, Palette.Peach, Palette.Butter), l, size, key = "trophies") {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${unlocked.size}", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1)
            Text(Tx.s(R.string.bar_trophies_of, known.size), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1)
        }
    }

    @Composable
    fun Metals(modifier: Modifier) = Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (pair in TrophyTier.entries.chunked(2)) Row {
            for (tier in pair) {
                val n = unlocked.keys.count { known[it]?.tier == tier }
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    TrophyCup(tier, n > 0, 26.dp)
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text("$n", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = if (n > 0) l.text else l.muted, maxLines = 1)
                        Text(tier.label, style = MaterialTheme.typography.labelSmall, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    @Composable
    fun ColumnScope.Latest() {
        if (latest.isEmpty()) { Spacer(Modifier.weight(1f)); return }
        Heading(Tx.s(R.string.bar_trophies_latest), l, Palette.Butter)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, e) in latest.withIndex()) {
                val t = known[e.key] ?: continue
                Tile(l, Modifier.weight(1f).fillMaxHeight().riseIn(e.key, i + 2, 12.dp).panelTap { open(t.id) }, padding = 8.dp) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        TrophyCup(t.tier, true, 40.dp, Modifier.floating(i * 31 + 5, bob = 2.dp, periodMs = 3800 + i * 400, tilt = 1.5f))
                        if (t.id in fresh) Box(Modifier.align(Alignment.TopEnd)) { Tag(Tx.s(R.string.plaza_new_badge), Palette.Peach, l) }
                    }
                    Text(t.title, Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = l.text, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(playedAgo(e.value), Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelSmall, color = l.muted, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            repeat(3 - latest.size) { Spacer(Modifier.weight(1f)) }
        }
    }

    @Composable
    fun Next() {
        if (next == null || f == null) return
        Spacer(Modifier.height(10.dp))
        val p = next.progress(f)
        val grow = rememberGrow(next.id)
        Tile(l, Modifier.fillMaxWidth().panelTap { open(next.id) }, padding = 10.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TrophyCup(next.tier, false, 30.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Heading(Tx.s(R.string.bar_trophies_next), l, Palette.Sky)
                    Text(next.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(5.dp))
                    val track = l.text.copy(alpha = 0.1f)
                    Canvas(Modifier.fillMaxWidth().height(7.dp).mirroredInRtl()) {
                        val r = CornerRadius(size.height / 2f)
                        drawRoundRect(track, cornerRadius = r)
                        val wv = (size.width * p * grow.value).coerceAtLeast(size.height)
                        drawRoundRect(Brush.horizontalGradient(listOf(Palette.Sky, Palette.Mint), endX = wv), size = Size(wv, size.height), cornerRadius = r)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(Tx.s(R.string.common_percent, (p * 100).toInt()), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = l.accent(Palette.Sky), maxLines = 1)
            }
        }
    }

    if (wide) Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(164.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            Earned(116.dp)
            Spacer(Modifier.height(12.dp))
            Metals(Modifier.fillMaxWidth())
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) { Latest(); Next() }
    } else Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Earned(112.dp)
            Spacer(Modifier.width(14.dp))
            Metals(Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Latest()
        Next()
    }
}

// --- Journal -------------------------------------------------------------------------------------------------------

/** The day the Journal panel shows: today, or the last day played. */
private class JournalDay(val today: Boolean, val rows: List<PlaySession>, val spans: List<ClosedFloatingPointRange<Float>>)

/**
 * The Journal: the day's ribbon (when you played, midnight to midnight, with now marked) and its sessions on a
 * timeline with their notes, as many as there is room for; the last day played when there is nothing today. Tap a
 * session: the Journal on it.
 */
@Composable
private fun JournalPanel(l: Legible, ctx: Context) {
    val sessions = HomeStore.sessions
    val view = Privacy.view
    val notes = ExtrasStore.notes
    val day = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val byKey = remember(Libraries.all) { Libraries.games.associateBy { it.key } }
    val d = remember(sessions, view, byKey, day) {
        val shown = visibleSessions().filter { byKey[it.k]?.let { g -> Privacy.canShow(g) } == true }
        val todays = BarFacts.daySessions(shown, day, zone)
        val date = if (todays.isNotEmpty()) day else shown.maxByOrNull { it.s }?.let { java.time.Instant.ofEpochMilli(it.s).atZone(zone).toLocalDate() }
        if (date == null) JournalDay(false, emptyList(), emptyList())
        else JournalDay(todays.isNotEmpty(), BarFacts.daySessions(shown, date, zone).sortedByDescending { it.s }, PanelFacts.daySpans(shown, date, zone))
    }
    if (d.rows.isEmpty()) { PanelEmpty(Tx.s(R.string.bar_journal_none), l); return }
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Heading(if (d.today) Tx.s(R.string.apps_journal_today) else Dates.relative(d.rows.first().s), l, Palette.Butter)
                if (!d.today) Text(Tx.s(R.string.bar_journal_none_today), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Tag(formatPlayTime(d.rows.sumOf { it.d }), Palette.Butter, l)
        }
        Spacer(Modifier.height(10.dp))
        DayRibbon(d.spans, if (d.today) nowShare(zone) else null, l)
        Spacer(Modifier.height(10.dp))
        val rail = l.text.copy(alpha = 0.14f)
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val rowHeight = 56.dp
            val rows = d.rows.take((maxHeight / rowHeight).toInt().coerceAtLeast(1))
            Column(Modifier.fillMaxWidth()) {
                for ((i, s) in rows.withIndex()) {
                    val g = byKey[s.k] ?: continue
                    val note = notes.sessions["${s.k}@${s.s}"]?.trim()?.ifEmpty { null }
                    Row(
                        Modifier.fillMaxWidth().height(rowHeight).riseIn(s.s, i + 2, 10.dp).panelTap {
                            openTool(ctx, "journal") { FocusMemory.remember("${Route.Tool("journal").key}:timeline", "${s.k}@${s.s}") }
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // The timeline: a line through every session's dot, the newest dot lit.
                        Box(Modifier.width(16.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            val first = i == 0
                            val last = i == rows.size - 1
                            Canvas(Modifier.fillMaxSize()) {
                                val cx = size.width / 2f
                                if (!first) drawLine(rail, Offset(cx, 0f), Offset(cx, size.height / 2f), 2.dp.toPx())
                                if (!last) drawLine(rail, Offset(cx, size.height / 2f), Offset(cx, size.height), 2.dp.toPx())
                            }
                            Box(Modifier.size(if (first) 11.dp else 8.dp).background(if (first) Palette.Butter else l.muted, CircleShape))
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))) { GameArt(g) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(g.title, style = MaterialTheme.typography.titleSmall.forNames().copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                note?.let { "“$it”" } ?: listOf(Clock.always(java.util.Date(s.s)), formatPlayTime(s.d)).joinParts(),
                                style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Content),
                                color = if (note != null) l.text.copy(alpha = 0.85f) else l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (note != null) { Spacer(Modifier.width(8.dp)); Tag(formatPlayTime(s.d), Palette.Butter, l) }
                    }
                }
            }
        }
    }
}

/** Where now is in today, 0 (midnight) to 1. */
private fun nowShare(zone: ZoneId): Float = java.time.LocalTime.now(zone).toSecondOfDay() / 86_400f

/**
 * A day as a ribbon from midnight to midnight: a moon at each end, quarter marks, the times played as warm spans
 * that grow in, and now as a small mark. Mirrored in right to left, as time reads there.
 */
@Composable
private fun DayRibbon(spans: List<ClosedFloatingPointRange<Float>>, now: Float?, l: Legible) {
    val grow = rememberGrow(spans)
    val track = l.text.copy(alpha = 0.09f)
    val tick = l.text.copy(alpha = 0.22f)
    val mark = l.text
    Row(verticalAlignment = Alignment.CenterVertically) {
        GlyphIcon(Glyph.Moon, l.muted, Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Canvas(Modifier.weight(1f).height(18.dp).mirroredInRtl()) {
            val h = size.height
            val bar = h * 0.62f
            val top = (h - bar) / 2f
            val r = CornerRadius(bar / 2f)
            drawRoundRect(track, Offset(0f, top), Size(size.width, bar), r)
            for (q in 1..3) {
                val x = size.width * q / 4f
                drawLine(tick, Offset(x, top + bar * 0.25f), Offset(x, top + bar * 0.75f), 1.dp.toPx())
            }
            for (s in spans) {
                val a = size.width * s.start
                val w = (size.width * (s.endInclusive - s.start) * grow.value).coerceAtLeast(bar * 0.5f)
                drawRoundRect(Brush.horizontalGradient(listOf(Palette.Butter, Palette.Peach), startX = a, endX = a + w), Offset(a, top), Size(w, bar), r)
            }
            if (now != null) {
                val x = size.width * now
                drawLine(mark, Offset(x, 0f), Offset(x, h), 2.dp.toPx(), StrokeCap.Round)
            }
        }
        Spacer(Modifier.width(6.dp))
        GlyphIcon(Glyph.Moon, l.muted, Modifier.size(16.dp))
    }
}

// --- Gallery -------------------------------------------------------------------------------------------------------

/**
 * The Gallery: the newest picture big and drifting, the next ones in a mosaic beside it (and under it on a tall
 * screen), the last one counting the rest. Tap one: that picture, in the Gallery.
 */
@Composable
private fun GalleryPanel(l: Legible, ctx: Context, wide: Boolean) {
    val shots = BarGallery.shots
    if (shots.isEmpty()) { PanelEmpty(Tx.s(R.string.bar_gallery_none), l); return }
    val seen = ExtrasStore.settings.barSeen["gallery"] ?: (System.currentTimeMillis() - BarFacts.FIRST_LOOK_MS)
    val open: (Shot) -> Unit = { s -> openTool(ctx, "gallery") { GalleryUi.landOn = s.file.path; FocusMemory.remember(Route.Tool("gallery").key, s.file.path) } }

    @Composable
    fun Thumb(s: Shot, modifier: Modifier, index: Int, more: Int = 0) {
        Box(modifier.riseIn(s.file.path, index + 2, 10.dp, fromScale = 0.94f).panelTap { open(s) }.clip(RoundedCornerShape(12.dp)).background(Palette.NightDeep)) {
            AsyncImage(s.file, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            if (more > 0) Text("+$more", Modifier.align(Alignment.Center).darkChip().padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1)
            else if (s.video) Box(Modifier.align(Alignment.Center).size(28.dp).darkChip(), contentAlignment = Alignment.Center) { GlyphIcon(Glyph.Play, Color.White, Modifier.size(14.dp)) }
            if (s.time > seen && more == 0) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(10.dp).background(Palette.Peach, CircleShape))
        }
    }

    @Composable
    fun Column2(list: List<Shot>, from: Int, modifier: Modifier, last: Boolean) = Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((i, s) in list.withIndex()) Thumb(s, Modifier.fillMaxWidth().weight(1f), from + i, more = if (last && i == list.size - 1) (shots.size - from - list.size).coerceAtLeast(0) else 0)
        repeat(2 - list.size) { Spacer(Modifier.weight(1f)) }
    }

    val first = shots.first()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(2f).fillMaxHeight().riseIn(first.file.path, 1, 10.dp, fromScale = 0.96f).panelTap { open(first) }.clip(RoundedCornerShape(16.dp)).background(Palette.NightDeep)) {
                AsyncImage(first.file, null, Modifier.fillMaxSize().drift(first.file.path.hashCode(), 8.dp, 14_000), contentScale = ContentScale.Crop)
                // The caption on a small chip, never a dark band across the picture.
                Column(Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(12.dp)).background(Palette.NightDeep.copy(alpha = 0.78f)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Text(first.game?.title ?: first.source, style = MaterialTheme.typography.labelLarge.forNames().copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(playedAgo(first.time), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
                }
                if (first.video) Box(Modifier.align(Alignment.Center).size(40.dp).darkChip(), contentAlignment = Alignment.Center) { GlyphIcon(Glyph.Play, Color.White, Modifier.size(18.dp)) }
                if (first.time > seen) Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { Tag(Tx.s(R.string.plaza_new_badge), Palette.Peach, l) }
            }
            val side = shots.drop(1).take(2)
            if (side.isNotEmpty()) Column2(side, 1, Modifier.weight(1f).fillMaxHeight(), last = shots.size <= 3)
            if (wide && shots.size > 3) Column2(shots.drop(3).take(2), 3, Modifier.weight(1f).fillMaxHeight(), last = true)
        }
        val under = if (wide) emptyList() else shots.drop(3).take(4)
        if (under.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth().height(72.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val extra = (shots.size - 7).coerceAtLeast(0)
                for ((i, s) in under.withIndex()) Thumb(s, Modifier.weight(1f).fillMaxHeight(), i + 3, more = if (i == under.size - 1) extra else 0)
                repeat(4 - under.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// --- Up next -------------------------------------------------------------------------------------------------------

/** Up next: the next game big over its own art, how far down the list you are, and the queue after it. */
@Composable
private fun UpNextPanel(l: Legible, ctx: Context, wide: Boolean) {
    val entries = remember(WidgetStore.config, Libraries.all, Privacy.view) { UpNext.shown() }
    if (entries.isEmpty()) { PanelEmpty(Tx.s(R.string.apps_upnext_empty), l); return }
    val played = entries.map { (e, g) -> UpNext.played(e, g) }
    val (done, all) = PanelFacts.progress(played)
    val nextAt = played.indexOfFirst { !it }.takeIf { it >= 0 } ?: 0
    val open: (Int) -> Unit = { i ->
        val e = entries[i].first
        openTool(ctx, "upnext") { FocusMemory.remember(Route.Tool("upnext").key, "${e.added}:${e.key ?: e.note}") }
    }
    val (ne, ng) = entries[nextAt]
    val after = entries.indices.filter { it != nextAt }

    @Composable
    fun Hero(modifier: Modifier) = Box(modifier.panelTap { open(nextAt) }.clip(RoundedCornerShape(18.dp)).background(l.text.copy(alpha = 0.06f))) {
        // Its own wide art, fading in from the far side, behind the cover and the words.
        val hero = ng?.let { g -> Libraries.of(g)?.let { it.hero(g) ?: it.screenshot(g) } }
        if (hero != null) AsyncImage(
            hero, null,
            Modifier.fillMaxSize().drift(hero.path.hashCode(), 6.dp, 16_000).graphicsLayer { alpha = 0.75f }
                .fadeMaskHorizontal(*(if (isRtl) arrayOf(0f to 1f, 0.7f to 0f) else arrayOf(0.3f to 0f, 1f to 1f))),
            contentScale = ContentScale.Crop,
        )
        Row(Modifier.fillMaxSize().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.fillMaxHeight().aspectRatio(0.72f, matchHeightConstraintsFirst = true).clip(RoundedCornerShape(12.dp)).floating(ne.added.hashCode(), bob = 2.dp, periodMs = 4600, tilt = 0.5f)) {
                if (ng != null) GameArt(ng) else TandemIconTile(TIcon.Note, Palette.Butter)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Tag(Tx.s(R.string.bar_upnext_next), Palette.Sky, l)
                Spacer(Modifier.height(6.dp))
                Text(ng?.title ?: ne.note.orEmpty(), style = MaterialTheme.typography.titleLarge.forNames().copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = if (wide) 3 else 2, overflow = TextOverflow.Ellipsis)
                Text(ng?.platform?.name ?: Tx.s(R.string.apps_upnext_note), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    @Composable
    fun Progress() = Row(verticalAlignment = Alignment.CenterVertically) {
        Text(Tx.s(R.string.bar_upnext_played, done, all), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1)
        Spacer(Modifier.width(10.dp))
        // One segment per entry (the first twenty), the played ones filled, the next one lit.
        Row(Modifier.weight(1f).height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for ((i, p) in played.take(20).withIndex()) {
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(50)).background(when { p -> Palette.Mint; i == nextAt -> Palette.Sky; else -> l.text.copy(alpha = 0.12f) }))
            }
        }
    }

    if (wide) Row(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1.15f).fillMaxHeight()) {
            Hero(Modifier.fillMaxWidth().weight(1f))
            Spacer(Modifier.height(10.dp))
            Progress()
        }
        Spacer(Modifier.width(12.dp))
        // After it, as a short list, as many as fit.
        Column(Modifier.weight(1f).fillMaxHeight()) {
            if (after.isNotEmpty()) {
                Heading(Tx.s(R.string.bar_upnext_after), l, Palette.Lavender)
                Spacer(Modifier.height(6.dp))
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val rowHeight = 54.dp
                    val fit = (maxHeight / rowHeight).toInt().coerceAtLeast(1)
                    Column {
                        for ((k, i) in after.take(fit).withIndex()) {
                            val (e, g) = entries[i]
                            Row(
                                Modifier.fillMaxWidth().height(rowHeight).riseIn(e.added, k + 2, 10.dp).panelTap { open(i) }.graphicsLayer { alpha = if (played[i]) 0.5f else 1f },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.size(42.dp).clip(RoundedCornerShape(10.dp))) { if (g != null) GameArt(g) else TandemIconTile(TIcon.Note, Palette.Butter) }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(g?.title ?: e.note.orEmpty(), style = MaterialTheme.typography.titleSmall.forNames().copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(g?.platform?.name ?: Tx.s(R.string.apps_upnext_note), style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(Modifier.width(6.dp))
                                Tag(if (played[i]) Tx.s(R.string.apps_upnext_played) else "${i + 1}", Palette.Lavender, l)
                            }
                        }
                    }
                }
            } else PanelEmpty(Tx.s(R.string.bar_upnext_last), l)
        }
    } else Column(Modifier.fillMaxSize()) {
        Hero(Modifier.fillMaxWidth().height(156.dp))
        Spacer(Modifier.height(12.dp))
        Progress()
        Spacer(Modifier.height(12.dp))
        if (after.isNotEmpty()) {
            Heading(Tx.s(R.string.bar_upnext_after), l, Palette.Lavender)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val four = after.take(4)
                for ((k, i) in four.withIndex()) {
                    val (e, g) = entries[i]
                    Column(Modifier.weight(1f).fillMaxHeight().riseIn(e.added, k + 2, 10.dp).panelTap { open(i) }.graphicsLayer { alpha = if (played[i]) 0.5f else 1f }) {
                        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(10.dp))) {
                            if (g != null) GameArt(g) else TandemIconTile(TIcon.Note, Palette.Butter)
                            Text(
                                "${i + 1}", Modifier.align(Alignment.TopStart).padding(4.dp).darkChip().padding(horizontal = 7.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(g?.title ?: e.note.orEmpty(), style = MaterialTheme.typography.labelSmall.forNames(), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                repeat(4 - four.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

// --- The Plaza -----------------------------------------------------------------------------------------------------

/** The Plaza: Bump's state, the counts as tiles, and you among the latest people met on a little stage. */
@Composable
private fun PlazaPanel(l: Legible, ctx: Context) {
    val d = PlazaStore.data
    if (Privacy.enabled) { PanelEmpty(Tx.s(R.string.plaza_status_private), l); return }
    if (!d.made) { PanelEmpty(Tx.s(R.string.plaza_status_not_made), l); return }
    val (status, color) = statusLine(TandemPass.status)
    val people = remember(d) { d.visitors.filter { !it.hidden }.sortedByDescending { it.lastMet }.take(4) }
    val met = d.visitors.count { !it.hidden }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f, fill = false).clip(RoundedCornerShape(50)).background(color.copy(alpha = 0.16f)).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (TandemPass.status == TandemPass.Status.Passing) LiveDot(size = 9.dp) else Box(Modifier.size(9.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(8.dp))
                Text(status, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = l.accent(color), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            @Composable
            fun Count(value: Int, label: String, c: Color) = Tile(l, Modifier.weight(1f), padding = 10.dp) {
                Text("$value", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = l.accent(c, Contrast.LARGE), maxLines = 1)
                Text(label, style = MaterialTheme.typography.labelMedium, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Count(PassBook.newCount(d), Tx.s(R.string.plaza_new_badge), Palette.Peach)
            Count(met, Tx.p(R.plurals.bar_plaza_met_label, met), Palette.Mint)
            Count(d.passes, Tx.p(R.plurals.bar_plaza_passes_label, d.passes), Palette.Sky)
        }
        Spacer(Modifier.height(8.dp))
        // The stage: a corner of the Dock at dusk, you first, waving, and the Duos you met last. Tap one: the Plaza on them.
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).drawBehind { dockCorner() }.border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))) {
            Row(Modifier.fillMaxSize().padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom) {
                val crowd = listOf(Triple(d.me.avatar, displayName(d.me.name), null as String?)) + people.map { Triple(it.avatar, displayName(it.name), it.key) }
                for ((i, p) in crowd.withIndex()) {
                    Column(
                        Modifier.weight(1f, fill = false).widthIn(max = 96.dp).fillMaxHeight().panelTap { openTool(ctx, PlazaUi.ID) { p.third?.let { FocusMemory.remember(Route.Tool(PlazaUi.ID).key, it) } } },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom,
                    ) {
                        AvatarView(p.first, Modifier.fillMaxWidth().weight(1f, fill = false).height(if (i == 0) 110.dp else 96.dp), seed = i, waving = i == 0)
                        Text(
                            p.second, Modifier.clip(RoundedCornerShape(50)).background(if (i == 0) Color(0xFFF6F3FF) else Color(0xFF141130).copy(alpha = 0.8f)).padding(horizontal = 8.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelMedium.forNames().copy(fontWeight = FontWeight.Black), color = if (i == 0) Color(0xFF1A1636) else Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// --- Settings ------------------------------------------------------------------------------------------------------

/** Settings' pages as tiles under Tandem's version (and a new one when it is out), each page a tap away. */
private val SettingsTiles = listOf(
    Triple("look", Glyph.Theme, Palette.Accent), Triple("home", Glyph.Home, Palette.Butter), Triple("screens", Glyph.Screens, Palette.Sky),
    Triple("sound", Glyph.Music, Palette.Peach), Triple("controls", Glyph.Gamepad, Palette.Lavender), Triple("library", Glyph.Cartridge, Palette.Mint),
)

@Composable
private fun SettingsPanel(l: Legible, ctx: Context, wide: Boolean) {
    val rel = Updates.found?.takeIf { Updates.enabled }
    Column(Modifier.fillMaxSize()) {
        Tile(l, Modifier.fillMaxWidth().panelTap { openTool(ctx, "settings") }, padding = 10.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pip(50.dp, mood = 0)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(Tx.s(R.string.bar_settings_version, BuildConfig.VERSION_NAME), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (rel != null) { Spacer(Modifier.width(8.dp)); Tag(Tx.s(R.string.panels_start_update, rel.version), Palette.Mint, l) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Heading(Tx.s(R.string.bar_settings_jump), l, Palette.Lavender)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val perRow = if (wide) 3 else 2
            for ((r, row) in SettingsTiles.chunked(perRow).withIndex()) Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((c, tile) in row.withIndex()) {
                    val (page, glyph, color) = tile
                    Row(
                        Modifier.weight(1f).fillMaxHeight().riseIn(page, r * perRow + c + 2, 10.dp)
                            .panelTap { TopBarFocus.returnTo = "settings"; SystemBar.seen("settings"); Nav.go(SettingsCategories.route(page)) }
                            .background(color.copy(alpha = 0.14f), RoundedCornerShape(16.dp)).padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlyphChip(glyph, l.accent(color, Contrast.LARGE), 34.dp, round = true)
                        Spacer(Modifier.width(10.dp))
                        Text(SettingsCategories.title(page), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
