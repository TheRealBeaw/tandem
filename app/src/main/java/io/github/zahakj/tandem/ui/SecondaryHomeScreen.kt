package io.github.zahakj.tandem.ui

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import io.github.zahakj.tandem.GameCompanion
import io.github.zahakj.tandem.LibraryGuest
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.SecondaryHome
import io.github.zahakj.tandem.SecondaryHomeActivity
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.data.SystemPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import java.util.Date

/*
 * Tandem's bottom-screen Home (SecondaryHome.kt): what the bottom screen shows when nothing else is there.
 *
 * Calm and cheap, like the game companion: a still picture (the bottom wallpaper, never a playing video or a moving
 * backdrop), a clock that changes once a minute, the battery once a minute, and one line on what is going on, set straight on
 * the picture with no card. After a minute
 * without a touch it dims and only the minute clock and a burn-in drift of a pixel or two every 40 seconds remain; while dimmed,
 * the first touch only wakes it. Underneath Tandem's own bottom screen (a presentation, which covers it) it draws
 * nothing but the background.
 */

private const val DIM_AFTER_MS = 60_000L

@Composable
fun SecondaryHomeScreen(activity: SecondaryHomeActivity) {
    // Just started with Tandem's process (a boot or a cold start, when the library's own bottom screen comes a moment
    // later): only the bottom wallpaper, still, exactly what that screen opens on, so its arrival follows without a
    // flash of this screen's clock and buttons. After a few seconds the face shows if nothing covered it.
    val booting by produceState(StartFlow.processAgeMs() < BOOT_QUIET_MS) {
        if (!value) return@produceState
        delay((BOOT_QUIET_MS - StartFlow.processAgeMs()).coerceAtLeast(0))
        value = false
    }
    if (booting) {
        StillWallpaper(dimmed = false)
        return
    }
    // Tandem's own bottom screen is showing on top of this one: nothing to draw under it.
    if (GameCompanion.tandemBelow) {
        Box(Modifier.fillMaxSize().background(Palette.Night))
        return
    }
    // An app has the top screen: what was up there, Tandem's library, is down here (LibraryGuest.kt).
    val main = LibraryGuest.idleMain?.get()
    if (main != null && LibraryGuest.wanted(SecondaryHome.front, mainIdle = !main.isDestroyed, activity.defaultHome, SystemPrefs.data.singleScreen)) {
        GuestLibrary(activity, main)
        return
    }
    val resumed = rememberResumed()
    var wakeAt by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var dim by remember { mutableStateOf(false) }
    LaunchedEffect(wakeAt, resumed) {
        dim = false
        if (!resumed) return@LaunchedEffect
        delay(DIM_AFTER_MS)
        dim = true
    }
    val dimLevel = animateFloatAsState(if (dim) 0.3f else 1f, tween(if (dim) 2400 else 300), label = "bottom-home-dim")
    val shift = rememberBurnInShift(dim && resumed)
    Box(
        Modifier.fillMaxSize()
            .background(Palette.Night)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val wasDim = dim
                    wakeAt = SystemClock.uptimeMillis()
                    if (wasDim) {
                        // Dimmed: this touch only wakes the screen (and looks at what's in front again).
                        SecondaryHome.lookAtFront(activity)
                        down.consume()
                        do {
                            val e = awaitPointerEvent(PointerEventPass.Initial)
                            e.changes.forEach { it.consume() }
                        } while (e.changes.any { it.pressed })
                    }
                }
            },
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                alpha = dimLevel.value
                translationX = shift.value.x
                translationY = shift.value.y
            },
        ) {
            StillWallpaper()
            Face(activity, dim, resumed)
        }
    }
}

/** The bottom screen's wallpaper as a still picture: a video's still frame, a backdrop that doesn't move. */
@Composable
private fun StillWallpaper(dimmed: Boolean = true) {
    val look = Store.settings.look
    val theme = Themes.live
    val key = remember(look.wallBottom, theme) { wallpaperKey(ScreenSlot.Bottom, look.wallTop, look.wallBottom, theme) }
    Box(Modifier.fillMaxSize()) {
        when {
            key.startsWith("file:") && isVideoKey(key) -> WallpaperStill(File(key.removePrefix("file:")), soft = false)
            key.startsWith("file:") -> AsyncImage(File(key.removePrefix("file:")), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            // Undimmed (startup), the tint the library's bottom screen opens with.
            else -> Backdrop(BackdropStyle.of(key) ?: theme.backdrop, if (dimmed) Palette.Accent else Palette.Lavender, moving = false)
        }
        // Darkened so the clock and the buttons read on any picture: a still gradient, lightest behind the clock (the
        // picture shows through) and deepest at the foot under the buttons. Drawn once, never per frame.
        if (dimmed) {
            val a = (look.wallDim + 0.2f).coerceIn(0.25f, 0.8f)
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                0f to Color.Black.copy(alpha = a * 0.7f), 0.45f to Color.Black.copy(alpha = a * 0.55f), 1f to Color.Black.copy(alpha = (a + 0.25f).coerceAtMost(0.9f)),
            )))
        }
    }
}

/** How long after Tandem's process starts this screen shows only its wallpaper. */
private const val BOOT_QUIET_MS = 4_000L

/** Now, once a minute (on the minute), still while the screen isn't showing. */
@Composable
private fun rememberMinute(resumed: Boolean) = produceState(System.currentTimeMillis(), resumed) {
    value = System.currentTimeMillis()
    if (!resumed) return@produceState
    while (true) {
        delay(60_000L - System.currentTimeMillis() % 60_000L + 50)
        value = System.currentTimeMillis()
    }
}

@Composable
private fun Face(activity: SecondaryHomeActivity, dim: Boolean, resumed: Boolean) {
    val now by rememberMinute(resumed)
    val battery by produceState(-1 to false, resumed) {
        if (!resumed) return@produceState
        while (true) {
            value = withContext(Dispatchers.IO) { runCatching { SystemControls.battery(activity) }.getOrDefault(-1 to false) }
            delay(60_000)
        }
    }
    val app = (SecondaryHome.front as? SecondaryHome.Front.App)?.pkg
    val label = remember(app) { app?.let { RunningGames.appLabel(activity, it) } }
    var moving by remember(app) { mutableStateOf(false) }
    // Straight on the wallpaper, no card: the clock, the date and battery, and one line saying what is going on.
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp)) {
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                Clock.always(Date(now)), color = Color.White,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, lineHeight = 76.sp, fontWeight = FontWeight.Light).overArt(),
                maxLines = 1,
            )
            val (date, date2) = io.github.zahakj.tandem.Dates.lines(now, io.github.zahakj.tandem.DateKind.Today)
            val (level, charging) = battery
            val power = if (level >= 0) Tx.s(if (charging) R.string.screens_comp_charging else R.string.common_percent, level) else null
            Text(
                listOfNotNull(date, power).joinParts(), style = MaterialTheme.typography.titleSmall.overArt(),
                color = if (level in 0..20 && !charging) Palette.Peach else Color.White.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (date2 != null) Text(date2, style = MaterialTheme.typography.labelMedium.overArt(), color = Color.White.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(22.dp))
            // The one useful line: the app on the top screen, else a hello for the time of day.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (app != null) AppIcon(app, Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)))
                Text(
                    if (app != null) listOfNotNull(label, Tx.s(R.string.screens_home_open_on_top)).joinParts() else hello(now),
                    style = MaterialTheme.typography.titleMedium.overArt(), color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.weight(1.3f))
        // Hidden while dimmed, so a touch to wake never lands on one.
        Row(Modifier.fillMaxWidth().graphicsLayer { alpha = if (dim) 0f else 1f }, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Never closes the app on top: it moves down here (Shizuku) or stays open behind Tandem.
            Chip(Tx.s(R.string.screens_comp_back), Palette.Mint, enabled = !dim) {
                Thread({ io.github.zahakj.tandem.AppMove.tandemOnTop(activity, app) }, "tandem-back").start()
            }
            // Moves the app down here (Shizuku), and it opens here from then on.
            if (app != null) Chip(if (moving) Tx.s(R.string.screens_home_moving) else Tx.s(R.string.screens_home_move_here, label ?: ""), Palette.Butter, enabled = !dim && !moving) {
                moving = true
                Thread({ io.github.zahakj.tandem.AppMove.moveToBottom(activity, app); activity.runOnUiThread { moving = false } }, "tandem-move-app").start()
            }
            val stock = remember { SecondaryHome.stockBottom(activity) != null }
            if (stock) Chip(Tx.s(R.string.screens_home_android_apps), Palette.Sky, enabled = !dim) { SecondaryHome.openStockBottom(activity) }
        }
    }
}

/** A hello for the hour of [now]. */
private fun hello(now: Long): String {
    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    return Tx.s(when (hour) { in 5..11 -> R.string.screens_good_morning; in 12..17 -> R.string.screens_good_afternoon; in 18..22 -> R.string.screens_good_evening; else -> R.string.screens_up_late })
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Chip(text: String, color: Color, enabled: Boolean, onTap: () -> Unit) {
    // A dark glass pill, so it reads on any wallpaper.
    Box(
        Modifier.weight(1f).widthIn(min = 120.dp).height(52.dp).clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.38f)).background(color.copy(alpha = 0.16f)).clickable(enabled = enabled, onClick = onTap),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = Contrast.readable(color, Color.Black, Color.White), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 8.dp))
    }
}

/**
 * Tandem's library, borrowed from the stopped library activity [main] while an app has the top screen
 * (LibraryGuest.kt): the same screens and state, with [main] as their context (so starting things, menus and the
 * buttons work as on the top screen) and this screen's lifecycle (so it stops moving while covered or off). Back
 * goes to this activity's own dispatcher, where the library's handlers register here.
 */
@Composable
private fun GuestLibrary(activity: SecondaryHomeActivity, main: io.github.zahakj.tandem.MainActivity) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.DisposableEffect(activity) {
        // This composition's frame clock: button presses go only to collectors running on it (Buttons.events).
        LibraryGuest.attach(activity, scope.coroutineContext[androidx.compose.runtime.MonotonicFrameClock])
        onDispose { LibraryGuest.detach(activity) }
    }
    LaunchedEffect(Unit) {
        // Already holding the controller (the user touched down here first): the library takes the focus now.
        if (activity.hasWindowFocus()) activity.takeLibraryFocus()
    }
    SwapStage(ScreenSlot.Bottom) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalContext provides main,
            LocalLibraryGuest provides true,
        ) { LibraryRoot(main) }
    }
}
