package io.github.zahakj.tandem.ui

import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.zahakj.tandem.AndroidApps
import io.github.zahakj.tandem.AppMemory
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.GameResume
import io.github.zahakj.tandem.Idle
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.MemInfo
import io.github.zahakj.tandem.MemoryHistory
import io.github.zahakj.tandem.MemoryMap
import io.github.zahakj.tandem.MemoryProbe
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.ProcState
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.RunningGame
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.RunningTasks
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/*
 * System › Memory: how much memory is free (MemAvailable, sampled about once a second while the page shows and
 * Tandem is in use, never once it has settled: IdleBudget.kt), a graph of the last minute, and every app that runs,
 * largest first, with the ones Tandem started or knows (games, emulators) linked to their game. A resumes an app
 * that has a window, Y closes it (press twice: a game loses what isn't saved), X closes every background app that
 * isn't a game. Android's own pieces, the keyboard, the Home app and Tandem show read-only (MemoryMap.guard).
 */

/** An app on the page, worked out off the main thread. */
class MemRow(
    val app: AppMemory,
    /** The app's own name (null for Android's own processes, said in the language when shown). */
    val label: String?,
    val game: Game?,
    val running: RunningGame?,
    val emulator: Boolean,
    val guard: MemoryMap.Guard,
    val canResume: Boolean,
) {
    val key: String get() = app.pkg
    val title: String get() = game?.title ?: label ?: Tx.s(R.string.system_mem_android)
}

object MemoryPage {
    const val ROUTE = "tool:system:memory"
    /** The highlight is about to land on a neighbour by itself (after a close): that landing makes no sound. */
    var landing = false

    /** Screenshots (app/src/shots): show what was set, look at nothing. */
    internal var still = false

    var info by mutableStateOf<MemInfo?>(null)
        internal set
    val history = MemoryHistory(60)
    /** Bumped with every sample, so the graph redraws. */
    var samples by mutableIntStateOf(0)
        internal set
    /** True while sampling waits for input (Tandem settled). */
    var paused by mutableStateOf(false)
        internal set
    var rows by mutableStateOf<List<MemRow>?>(null)
        internal set
    /** What Close background apps would close. */
    var bulk by mutableStateOf<List<MemRow>>(emptyList())
        internal set
    var privileged by mutableStateOf(true)
        internal set
    private var tasks: Map<String, List<RunningTasks.Activity>>? = null
    var focused by mutableStateOf<String?>(null)
    val pss = mutableStateMapOf<String, Long>()
    /** Bumped to look again at once (after a close). */
    var again by mutableIntStateOf(0)
    private val twice = PressTwice()

    fun sample() {
        val m = MemoryProbe.meminfo() ?: return
        info = m
        history.add(m.usedFraction)
        samples++
    }

    /** Looks at what runs and works the rows out. Blocking (Shizuku): a background thread. */
    fun load(ctx: Context) {
        val look = MemoryProbe.look(ctx)
        RunningGames.refresh(ctx, maxAgeMs = 6000)
        val self = ctx.packageName
        val inputs = MemoryProbe.inputs(ctx)
        val home = MemoryProbe.home(ctx)
        val emus = RunningGames.emulatorPackages()
        val running = RunningGames.list.associateBy { it.pkg }
        val androidGames = Libraries.byId(AndroidApps.PLATFORM_ID)?.games.orEmpty().associateBy { AndroidApps.packageOf(it) }
        val list = look.apps.map { a ->
            val r = running[a.pkg]
            val game = (r?.game ?: androidGames[a.pkg])?.takeIf { Privacy.canShow(it) }
            MemRow(
                a, if (a.pkg == MemoryMap.NATIVE) null else RunningGames.appLabel(ctx, a.pkg), game, r, a.pkg in emus,
                MemoryMap.guard(a, self, inputs, home),
                a.pkg != self && a.isApp && (look.tasks?.let { RunningTasks.hasTask(it, a.pkg) } ?: (r != null)),
            )
        }
        val games = emus + running.keys + androidGames.keys
        val closing = MemoryMap.bulkClose(look.apps, games, self, inputs, home).map { it.pkg }.toSet()
        tasks = look.tasks
        rows = list
        bulk = list.filter { it.key in closing }
        privileged = look.privileged
    }

    fun row(pkg: String?): MemRow? = rows?.firstOrNull { it.key == pkg }

    /** A: bring the app back to the front, by its own task where one is known (never a new one). */
    fun resume(ctx: Context, r: MemRow) {
        val running = r.running
        when {
            r.guard == MemoryMap.Guard.Self -> Toasts.show(Tx.s(R.string.system_mem_this_is_tandem))
            running != null -> RunningGames.resume(ctx, running)
            !r.canResume -> Toasts.show(Tx.s(R.string.system_mem_no_window, r.title))
            else -> {
                val pkg = r.key
                val known = tasks
                io.github.zahakj.tandem.SecondaryHome.beforeLeave(ctx, pkg)
                val app = ctx.applicationContext
                val main = android.os.Handler(android.os.Looper.getMainLooper())
                Thread({
                    val target = GameResume.target(known, pkg) ?: known?.get(pkg)?.firstOrNull { !it.finishing && it.task >= 0 }
                        ?.let { GameResume.Target(it.task, it.display.coerceAtLeast(0)) }
                    if (target != null && GameResume.bringBack(app, target)) return@Thread
                    main.post { Dock.open(ctx, pkg) }
                }, "tandem-system-resume").start()
            }
        }
    }

    /** Y: close the highlighted app (press twice), or say why it stays. */
    fun close(ctx: Context, r: MemRow) {
        if (r.guard != MemoryMap.Guard.Ok) { Sounds.error(); Toasts.show(guardText(r.guard)); return }
        val prompt = if (r.running != null || r.game != null || r.emulator) Tx.s(R.string.system_mem_close_game_again, r.title)
        else Tx.s(R.string.system_mem_close_again, r.title)
        if (!twice.press("close:${r.key}", prompt)) return
        // Land on the neighbour once this row is gone.
        val list = rows.orEmpty()
        val i = list.indexOfFirst { it.key == r.key }
        (list.getOrNull(i + 1) ?: list.getOrNull(i - 1))?.let { FocusMemory.remember(ROUTE, it.key) }
        val title = r.title
        val running = RunningGames.list.firstOrNull { it.pkg == r.key }
        if (running != null) {
            closeRunning(ctx, running) { gone(r.key) }
            return
        }
        var ok = false
        inBackground({ ok = MemoryProbe.close(r.key) }) {
            if (ok) Sounds.confirm() else Sounds.error()
            Toasts.show(if (ok) Tx.s(R.string.system_mem_closed, title, size(r.app.rss)) else Tx.s(R.string.system_mem_close_failed, title))
            if (ok) gone(r.key)
        }
    }

    private fun gone(pkg: String) {
        rows = rows?.filter { it.key != pkg }
        bulk = bulk.filter { it.key != pkg }
        pss.remove(pkg)
        landing = true
        Nav.focusTick++
        again++
    }

    /** X: close every background app that isn't a game, after asking. */
    fun closeBackground(ctx: Context) {
        val list = bulk
        if (!privileged) { askShizuku(); return }
        if (list.isEmpty()) { Toasts.show(Tx.s(R.string.system_mem_bulk_none)); return }
        val bytes = list.sumOf { it.app.rss }
        Confirm.ask(
            Tx.p(R.plurals.system_mem_bulk_ask, list.size, list.size),
            Tx.s(R.string.system_mem_bulk_detail, size(bytes)),
            Tx.s(R.string.system_mem_bulk_yes),
        ) {
            var n = 0
            val before = info?.available ?: 0
            inBackground({ for (r in list) if (MemoryProbe.close(r.key)) n++; Thread.sleep(400); sample() }) {
                val freed = ((info?.available ?: 0) - before).coerceAtLeast(0)
                if (n > 0) Sounds.confirm() else Sounds.error()
                Toasts.show(if (n > 0) Tx.p(R.plurals.system_mem_bulk_done, n, n, size(freed)) else Tx.s(R.string.system_mem_bulk_failed))
                val closed = list.map { it.key }.toSet()
                rows = rows?.filter { it.key !in closed }
                bulk = emptyList()
                landing = true
                Nav.focusTick++
                again++
            }
        }
    }

    fun button(b: Button): Boolean {
        val ctx = Host.activity ?: return false
        val r = row(focused)
        return when (b) {
            Button.Y -> { r?.let { close(ctx, it) }; true }
            Button.X -> { closeBackground(ctx); true }
            Button.Select -> { again++; Toasts.show(Tx.s(R.string.system_mem_looking_again)); true }
            else -> false
        }
    }

    fun guardText(g: MemoryMap.Guard): String = Tx.s(
        when (g) {
            MemoryMap.Guard.Self -> R.string.system_mem_guard_self
            MemoryMap.Guard.Input -> R.string.system_mem_guard_input
            MemoryMap.Guard.Home -> R.string.system_mem_guard_home
            MemoryMap.Guard.Persistent -> R.string.system_mem_guard_persistent
            else -> R.string.system_mem_guard_core
        },
    )

    fun stateLabel(s: ProcState): String = Tx.s(
        when (s) {
            ProcState.Front -> R.string.system_mem_state_front
            ProcState.Active -> R.string.system_mem_state_active
            ProcState.Background -> R.string.system_mem_state_background
            ProcState.Cached -> R.string.system_mem_state_cached
            ProcState.System -> R.string.system_mem_state_system
        },
    )

    fun stateColor(s: ProcState): Color = when (s) {
        ProcState.Front -> Palette.Mint
        ProcState.Active -> Palette.Sky
        ProcState.Background -> Palette.Lavender
        ProcState.Cached -> Palette.Muted
        ProcState.System -> Palette.Butter
    }

    /** Sampling while the page shows: once a second while Tandem is in use, nothing once it settles. */
    suspend fun sampling() {
        if (still) return
        while (true) {
            val period = MemoryMap.samplePeriodMs(IdleBudget.stage(SystemClock.elapsedRealtime() - Idle.last))
            if (period == null) {
                paused = true
                if (!Ambient.awaitAwake()) delay(1000)
                continue
            }
            paused = false
            if (Selection.held) androidx.compose.runtime.snapshotFlow { Selection.held }.first { !it }
            withContext(Dispatchers.IO) { sample() }
            delay(period)
        }
    }

    /** The app list while the page shows: every few seconds in use, never once settled. */
    suspend fun listing(ctx: Context) {
        if (still) return
        while (true) {
            // Never while the D-pad is held: a fresh list recomposed every row in view mid-glide.
            if (Selection.held) androidx.compose.runtime.snapshotFlow { Selection.held }.first { !it }
            withContext(Dispatchers.IO) { runCatching { load(ctx) } }
            var period = MemoryMap.listPeriodMs(IdleBudget.stage(SystemClock.elapsedRealtime() - Idle.last))
            while (period == null) {
                if (!Ambient.awaitAwake()) delay(1000)
                period = MemoryMap.listPeriodMs(IdleBudget.stage(SystemClock.elapsedRealtime() - Idle.last))
            }
            delay(period)
        }
    }
}

@Composable
internal fun MemoryTab() {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) { owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { MemoryPage.sampling() } }
    LaunchedEffect(owner, MemoryPage.again) {
        if (MemoryPage.still) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            withContext(Dispatchers.IO) { MemoryPage.sample() }
            MemoryPage.listing(ctx)
        }
    }
    Row(Modifier.fillMaxSize().padding(top = 4.dp)) {
        Column(Modifier.width(300.dp).fillMaxHeight()) {
            MemoryOverview(Modifier.fillMaxWidth().weight(1f).padding(bottom = 10.dp))
        }
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f).fillMaxHeight()) { MemoryList() }
    }
}

@Composable
private fun MemoryOverview(modifier: Modifier) {
    val m = MemoryPage.info
    val color = fullness(m?.usedFraction ?: 0f, Palette.Sky)
    SystemPanel(modifier, color) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Ring(m?.usedFraction ?: 0f, color, Modifier.size(84.dp), stroke = 10.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (m == null) "–" else Tx.s(R.string.common_percent, (m.usedFraction * 100).toInt()), style = MaterialTheme.typography.titleLarge, maxLines = 1)
                        Text(Tx.s(R.string.system_mem_in_use), style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1)
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(Tx.s(R.string.system_mem_free_now), style = MaterialTheme.typography.labelLarge, color = Palette.readable(color), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    ShrinkToFit(alignment = Alignment.CenterStart) {
                        Text(m?.let { size(it.available) } ?: "–", style = MaterialTheme.typography.headlineMedium, maxLines = 1)
                    }
                    Text(m?.let { Tx.s(R.string.system_mem_of_total, size(it.total)) } ?: Tx.s(R.string.system_mem_reading), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Tx.s(R.string.system_mem_last_minute), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (MemoryPage.paused) Pill(Tx.s(R.string.system_mem_paused), Palette.Muted)
            }
            Spacer(Modifier.height(4.dp))
            MemoryGraph(color, Modifier.fillMaxWidth().weight(1f))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Fact(Tx.s(R.string.system_mem_used), m?.let { size(it.used) } ?: "–", color, Modifier.weight(1f))
                Fact(Tx.s(R.string.system_mem_cache), m?.let { size(it.reclaimable) } ?: "–", Palette.Lavender, Modifier.weight(1f))
                Fact(Tx.s(R.string.system_mem_swap), m?.let { if (it.swapTotal > 0) size(it.swapUsed) else Tx.s(R.string.system_mem_swap_none) } ?: "–", Palette.Butter, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            MemoryShortcuts()
        }
    }
}

/**
 * The page's shortcuts, at the foot of the overview: X closes every background app (after asking; a toast says how
 * much it freed), or without Shizuku asks for it. One press from anywhere on the page; a tap works too.
 */
@Composable
private fun MemoryShortcuts() {
    val ctx = LocalContext.current
    val bulk = MemoryPage.bulk
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        when {
            !MemoryPage.privileged -> ButtonHint("X", Tx.s(R.string.system_mem_shizuku_button), Palette.Sky, onClick = { askShizuku() })
            bulk.isEmpty() -> Text(Tx.s(R.string.system_mem_bulk_button_none), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            else -> ButtonHint("X", Tx.p(R.plurals.system_mem_bulk_button, bulk.size, bulk.size), Palette.Peach, onClick = { MemoryPage.closeBackground(ctx) })
        }
    }
}

/** Used memory over the last minute: a soft area under a line, newest on the end side. */
@Composable
private fun MemoryGraph(color: Color, modifier: Modifier) {
    val grid = Palette.Muted.copy(alpha = 0.18f)
    Canvas(modifier.mirroredInRtl()) {
        // Read in the draw phase: a new sample only redraws this canvas.
        MemoryPage.samples
        val h = MemoryPage.history
        val r = CornerRadius(12.dp.toPx())
        drawRoundRect(Color.Black.copy(alpha = 0.12f), cornerRadius = r)
        for (k in 1..3) {
            val y = size.height * k / 4f
            drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        val n = h.size
        if (n < 2) return@Canvas
        val step = size.width / (h.capacity - 1)
        val x0 = size.width - step * (n - 1)
        val line = Path()
        val area = Path()
        for (i in 0 until n) {
            val x = x0 + step * i
            val y = (size.height * (1f - h[i])).coerceIn(2f, size.height - 2f)
            if (i == 0) { line.moveTo(x, y); area.moveTo(x, size.height); area.lineTo(x, y) } else { line.lineTo(x, y); area.lineTo(x, y) }
        }
        area.lineTo(size.width, size.height)
        area.close()
        drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.45f), color.copy(alpha = 0.04f))))
        drawPath(line, color, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val last = h[n - 1]
        drawCircle(color, 4.dp.toPx(), Offset(size.width - 1f, (size.height * (1f - last)).coerceIn(4f, size.height - 4f)))
    }
}

/** Room kept past the highlighted row of the Memory and Storage lists: a whole row, so the next shows before it is reached. */
internal val RowScrollRoom = 80.dp

@Composable
private fun MemoryList() {
    val ctx = LocalContext.current
    val rows = MemoryPage.rows
    val route = MemoryPage.ROUTE
    if (rows == null) {
        PipNote(Tx.s(R.string.system_mem_looking), Tx.s(R.string.system_mem_looking_detail), mood = 1, modifier = Modifier.fillMaxSize())
        return
    }
    val keys = rows.map { it.key }
    val target = rememberFocusTarget(route, keys)
    val state = rememberRouteListState(route)
    KeepInView(state, keys.indexOf(target))
    val biggest = rows.maxOfOrNull { it.app.rss }?.coerceAtLeast(1) ?: 1
    // ListScrolling: one bring-into-view scroll follows a held D-pad and glides, as in Settings (LazyDpad.kt).
    ListScrolling(state, RowScrollRoom) { LazyColumn(
        Modifier.fillMaxSize().fadingEdges(state), state = state,
        contentPadding = PaddingValues(horizontal = FocusRoomSide, vertical = FocusRoom), verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (!MemoryPage.privileged) item("hint") { ShizukuNote(Tx.s(R.string.system_mem_only_tandem)) }
        items(rows, key = { it.key }) { r ->
            MemoryRow(r, r.app.rss.toFloat() / biggest, Modifier.takesFocus(route, r.key, r.key == target)) { MemoryPage.resume(ctx, r) }
        }
    } }
}

@Composable
internal fun ShizukuNote(text: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Palette.Sky.copy(alpha = 0.14f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlyphChip(Glyph.Shield, Palette.Sky, 30.dp)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = Palette.Text, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MemoryRow(r: MemRow, share: Float, modifier: Modifier, onClick: () -> Unit) {
    val color = MemoryPage.stateColor(r.app.state)
    val glow = if (r.game != null || r.emulator) Palette.Mint else color
    FocusCard(
        modifier.fillMaxWidth().height(58.dp), glow = glow, shape = RoundedCornerShape(16.dp), entry = true,
        onFocus = {
            if (MemoryPage.landing) { MemoryPage.landing = false; Sounds.hush(60) }
            // While the D-pad is held the bottom screen waits for the highlight to rest (Selection.follow), as in Settings.
            Selection.follow { MemoryPage.focused = r.key; Selection.current = Selected.Home }
        },
        onClick = onClick,
    ) {
        Row(Modifier.fillMaxSize().padding(start = rowIconInset, end = 9.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(11.dp))) { MemoryArt(r) }
            Column(Modifier.weight(1f).padding(start = 11.dp, end = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(r.title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (r.guard != MemoryMap.Guard.Ok) {
                        Spacer(Modifier.width(5.dp))
                        Box(Modifier.size(14.dp)) { GlyphIcon(Glyph.Lock, Palette.Muted) }
                    }
                }
                Text(memorySub(r), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Pill(MemoryPage.stateLabel(r.app.state), color)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.width(74.dp), horizontalAlignment = Alignment.End) {
                Text(size(r.app.rss), style = MaterialTheme.typography.titleSmall, color = Palette.Text, maxLines = 1)
                Spacer(Modifier.height(4.dp))
                Canvas(Modifier.fillMaxWidth().height(5.dp).mirroredInRtl()) {
                    val rr = CornerRadius(size.height / 2)
                    drawRoundRect(Palette.NightDeep.copy(alpha = 0.7f), cornerRadius = rr)
                    drawRoundRect(glow, size = Size((size.width * share).coerceAtLeast(size.height), size.height), cornerRadius = rr)
                }
            }
        }
    }
}

private fun memorySub(r: MemRow): String {
    val kind = when {
        r.running?.game != null && r.game != null -> Tx.s(R.string.system_mem_kind_game_in, r.running.appName)
        r.game != null -> Tx.s(R.string.system_mem_kind_game)
        r.emulator -> Tx.s(R.string.system_mem_kind_emulator)
        r.app.pkg == MemoryMap.NATIVE -> Tx.s(R.string.system_mem_kind_native)
        else -> null
    }
    val procs = r.app.processes.size.takeIf { it > 1 }?.let { Tx.p(R.plurals.system_mem_processes, it, it) }
    val pkg = r.app.pkg.takeIf { r.label != null && r.game == null && kind == null }
    return listOfNotNull(kind, procs, pkg).joinParts()
}

@Composable
private fun MemoryArt(r: MemRow) {
    val g = r.game
    when {
        g != null -> GameArt(g, Modifier.fillMaxSize())
        r.app.pkg == MemoryMap.NATIVE -> GlyphChip(Glyph.Memory, Palette.Butter, 42.dp)
        else -> AppIcon(r.app.pkg, Modifier.fillMaxSize())
    }
}

// --- The bottom screen ---------------------------------------------------------------------------------------------

@Composable
internal fun MemoryBottom() {
    val r = rememberSettled(MemoryPage.row(MemoryPage.focused)) { it.key }
    if (r == null) MemoryBreakdown() else MemoryDetails(r)
}

@Composable
private fun MemoryBreakdown() {
    val m = MemoryPage.info
    if (m == null) {
        PipNote(Tx.s(R.string.system_mem_reading), Tx.s(R.string.system_mem_looking_detail), mood = 1, modifier = Modifier.fillMaxSize())
        return
    }
    val apps = MemoryPage.rows.orEmpty().filter { it.app.isApp }.sumOf { it.app.rss }.coerceAtMost(m.used)
    val parts = listOf(
        Part(Tx.s(R.string.system_mem_part_apps), apps, Palette.Sky),
        Part(Tx.s(R.string.system_mem_part_android), m.used - apps, Palette.Butter),
        Part(Tx.s(R.string.system_mem_part_cache), m.reclaimable, Palette.Lavender),
        Part(Tx.s(R.string.system_mem_part_free), m.free, Palette.Mint),
    )
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(Tx.s(R.string.system_mem_breakdown), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(12.dp))
        Donut(parts, Modifier.size(230.dp), stroke = 26.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(size(m.available), style = MaterialTheme.typography.headlineMedium, maxLines = 1)
                Text(Tx.s(R.string.system_mem_free_short), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1)
            }
        }
        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) { for (p in parts) LegendLine(p, m.total) }
        Spacer(Modifier.weight(1f))
        // One line of help at most, on its own surface (Legible.kt).
        HelpLine(Tx.s(R.string.system_mem_breakdown_note), Modifier.fillMaxWidth())
    }
}

@Composable
private fun MemoryDetails(r: MemRow) {
    val ctx = LocalContext.current
    val total = MemoryPage.info?.total ?: 0
    LaunchedEffect(r.key) {
        delay(450)
        if (MemoryPage.still) return@LaunchedEffect
        if (r.key == MemoryMap.NATIVE) return@LaunchedEffect
        withContext(Dispatchers.IO) { MemoryProbe.pss(ctx, r.key) }?.let { MemoryPage.pss[r.key] = it }
    }
    val color = MemoryPage.stateColor(r.app.state)
    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(92.dp).clip(RoundedCornerShape(22.dp))) { MemoryArt(r) }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(r.title, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (r.app.pkg != MemoryMap.NATIVE) Text(r.app.pkg, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(MemoryPage.stateLabel(r.app.state), color)
                    when {
                        r.game != null -> Pill(Tx.s(R.string.system_mem_kind_game), Palette.Mint)
                        r.emulator -> Pill(Tx.s(R.string.system_mem_kind_emulator), Palette.Mint)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        SystemPanel(Modifier.fillMaxWidth(), color) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(Tx.s(R.string.system_mem_rss), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(size(r.app.rss), style = MaterialTheme.typography.headlineLarge, maxLines = 1)
                    }
                    val pss = MemoryPage.pss[r.key]
                    Fact(Tx.s(R.string.system_mem_pss), pss?.let { size(it) } ?: if (r.key == MemoryMap.NATIVE) "–" else Tx.s(R.string.system_mem_measuring), Palette.Lavender)
                }
                Spacer(Modifier.height(10.dp))
                SegmentBar(listOf(Part("", r.app.rss, color)), total, Modifier.fillMaxWidth().height(10.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    if (total > 0) Tx.s(R.string.system_mem_share, Tx.s(R.string.common_percent, (r.app.rss * 100 / total).toInt()), size(total)) else "",
                    style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(Tx.p(R.plurals.system_mem_processes, r.app.processes.size, r.app.processes.size), style = MaterialTheme.typography.titleSmall, color = Palette.Muted, maxLines = 1)
        Spacer(Modifier.height(4.dp))
        for (p in r.app.processes.take(5)) {
            Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                val name = if (r.app.pkg != MemoryMap.NATIVE && p.name.startsWith(r.app.pkg + ":")) ":" + p.name.substringAfter(':') else p.name.substringAfterLast('/')
                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(size(p.rss), style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1)
            }
        }
        if (r.app.processes.size > 5) Text(Tx.p(R.plurals.system_mem_more_processes, r.app.processes.size - 5, r.app.processes.size - 5), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1)
        Spacer(Modifier.weight(1f))
        if (r.guard != MemoryMap.Guard.Ok) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Palette.Butter.copy(alpha = 0.14f)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(20.dp)) { GlyphIcon(Glyph.Lock, Palette.Butter) }
                Spacer(Modifier.width(10.dp))
                Text(MemoryPage.guardText(r.guard), style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                if (r.canResume || r.running != null) ButtonHint("A", Tx.s(R.string.system_mem_resume), Palette.Mint, tappable = false)
                ButtonHint("Y", Tx.s(R.string.system_mem_close), Palette.Peach, tappable = false)
                if (r.running != null || r.game != null) Text(Tx.s(R.string.system_mem_unsaved), style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
