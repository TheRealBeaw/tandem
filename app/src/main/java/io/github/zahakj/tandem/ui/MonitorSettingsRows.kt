package io.github.zahakj.tandem.ui

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.ControllerHomeService
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.monitor.DeviceKind
import io.github.zahakj.tandem.monitor.Gesture
import io.github.zahakj.tandem.monitor.KeyCapture
import io.github.zahakj.tandem.monitor.KeyNames
import io.github.zahakj.tandem.monitor.MonitorDevice
import io.github.zahakj.tandem.monitor.MonitorLink
import io.github.zahakj.tandem.monitor.MonitorSettings
import io.github.zahakj.tandem.monitor.Shortcut
import io.github.zahakj.tandem.monitor.ShortcutPresets
import io.github.zahakj.tandem.monitor.ShortcutSource
import io.github.zahakj.tandem.monitor.Shortcuts

/**
 * Settings › Two screens › Tandem Monitor: what opens the monitor (the Thor's middle button, a button the player picks
 * with its gesture, or nothing; monitor/Shortcut.kt), what the middle button does, the monitor's size and which of its
 * cards show (monitor/MonitorPrefs.kt; the monitor's own process reads them each time it shows).
 */
@Composable
fun monitorSettings(): SettingSection {
    val ctx = LocalContext.current
    val s = MonitorLink.settings
    val kind = MonitorKeyPick.kind ?: remember { MonitorDevice.kind(ctx) }
    val sc = Shortcuts.resolve(s, kind)
    // Re-checked when coming back from Android's Accessibility settings.
    val resumes = settingsResumes()
    val access = MonitorKeyPick.access ?: remember(resumes) { ControllerHomeService.enabled(ctx) }
    // AYN's panel stored as off now: read again on each return and after Restore.
    var aynCheck by remember { mutableStateOf(0) }
    val aynOffNow = remember(resumes, aynCheck, s) { kind == DeviceKind.Thor && io.github.zahakj.tandem.monitor.AynPanel.enabled(ctx) == false }
    fun set(change: (MonitorSettings) -> MonitorSettings) {
        MonitorLink.update(ctx, change)
        // The button needs the monitor's process up from now on.
        if (Shortcuts.needsService(MonitorLink.settings, kind)) MonitorLink.connect(ctx)
    }
    fun card(label: Int, icon: Glyph, on: Boolean, keywords: String, en: String, change: (MonitorSettings, Boolean) -> MonitorSettings) =
        toggle(Tx.s(label), icon, Palette.Sky, Tx.s(R.string.monitor_card_help), on, en = en) { v -> set { change(it, v) } }.copy(keywords = keywords)

    val shortcutRows = buildList {
        // A Retroid's own monitor button, once its key is known (ShortcutPresets), is one of the choices itself.
        val preset = ShortcutPresets.suggestion(kind, MonitorKeyPick.presetKey ?: ShortcutPresets.RETROID_BOTTOM_LEFT_KEY)
        val sources = listOfNotNull(
            (ShortcutSource.Device.id to Tx.s(R.string.monitor_open_device)).takeIf { kind == DeviceKind.Thor },
            preset?.let { PRESET to Tx.s(R.string.monitor_preset_value) },
            ShortcutSource.Key.id to Tx.s(if (s.shortcutKey == null) R.string.monitor_open_pick else R.string.monitor_open_key),
            ShortcutSource.Off.id to Tx.s(R.string.common_off),
        )
        val current = if (preset != null && ShortcutPresets.inUse(sc, preset)) PRESET else sc.source.id
        add(
            choice(
                Tx.s(R.string.monitor_open_with), Glyph.Monitor, Palette.Sky, Tx.s(R.string.monitor_open_with_help),
                sources, current, details = preset?.let { mapOf(PRESET to Tx.s(R.string.monitor_preset_help)) }, en = "Open the Monitor with",
            ) { id ->
                when {
                    id == PRESET && preset != null -> set { it.copy(shortcut = ShortcutSource.Key.id, shortcutKey = preset.key, shortcutGesture = preset.gesture.id) }
                    // Your button without one yet: the next press picks it, and only then is it chosen.
                    id == ShortcutSource.Key.id && s.shortcutKey == null -> MonitorKeyPick.open { code -> set { it.copy(shortcut = id, shortcutKey = code) } }
                    else -> set { it.copy(shortcut = id) }
                }
            }.copy(keywords = "shortcut open monitor companion panel button key gesture double press hold middle retroid overlay hotkey"),
        )
        if (sc.source == ShortcutSource.Key) {
            val name = sc.key?.let(::keyLabel) ?: Tx.s(R.string.monitor_key_none)
            // Without Tandem's accessibility service the button does nothing in games, and without the permission to draw
            // over apps it can open nothing over one: the row says which and opens Android's screen for it.
            add(
                if (access && !android.provider.Settings.canDrawOverlays(ctx)) SettingRow(
                    Tx.s(R.string.monitor_key), Tx.s(R.string.monitor_overlay_off), Palette.Peach, Glyph.Key,
                    Tx.s(R.string.monitor_overlay_help), opens = true,
                    keywords = "pick choose button key shortcut monitor companion panel draw over apps overlay display over other apps permission", en = "Monitor button",
                ) { openOverlaySettings(ctx) }
                else if (access) SettingRow(
                    Tx.s(R.string.monitor_key), name, Palette.Sky, Glyph.Buttons,
                    Tx.s(R.string.monitor_key_help), action = Tx.s(R.string.monitor_key_pick),
                    keywords = "pick choose button key shortcut monitor capture accessibility", en = "Monitor button",
                ) { MonitorKeyPick.open { code -> set { it.copy(shortcut = ShortcutSource.Key.id, shortcutKey = code) } } }
                else SettingRow(
                    Tx.s(R.string.monitor_key), Tx.s(R.string.monitor_key_no_access, name), Palette.Peach, Glyph.Key,
                    Tx.s(R.string.monitor_access_help), opens = true,
                    keywords = "pick choose button key shortcut monitor capture accessibility service permission", en = "Monitor button",
                ) { openAccessibility(ctx) },
            )
            add(
                choice(
                    Tx.s(R.string.monitor_gesture), Glyph.HoldButton, Palette.Sky, Tx.s(R.string.monitor_gesture_help),
                    Gesture.entries.map { it.id to gestureLabel(it) }, sc.gesture.id, en = "Monitor gesture",
                ) { id -> set { it.copy(shortcutGesture = id) } }.copy(keywords = "press double tap hold long press gesture monitor button"),
            )
        }
        // What it opens during a game with a companion: the companion (the Monitor one step inside it) or the Monitor.
        if (sc.source != ShortcutSource.Off) {
            add(
                choice(
                    Tx.s(if (sc.source == ShortcutSource.Device) R.string.monitor_opens_middle else R.string.monitor_opens_key), Glyph.Pip, Palette.Sky,
                    Tx.s(R.string.monitor_opens_help),
                    listOf(MonitorSettings.OPENS_COMPANION to Tx.s(R.string.screens_tab_companion), MonitorSettings.OPENS_MONITOR to Tx.s(R.string.screens_panel_monitor)),
                    if (s.opensMonitor) MonitorSettings.OPENS_MONITOR else MonitorSettings.OPENS_COMPANION, en = "Middle button opens",
                ) { id -> set { it.copy(opens = id) } }.copy(keywords = "middle button opens companion monitor first default home"),
            )
        }
        if (sc.source == ShortcutSource.Device) {
            add(
                choice(
                    Tx.s(R.string.monitor_middle), Glyph.HomeButton, Palette.Sky, Tx.s(R.string.monitor_middle_help),
                    io.github.zahakj.tandem.monitor.MiddleMode.entries.map { it.id to middleLabel(it) }, s.middle, en = "Middle button",
                ) { id -> set { it.copy(middle = id) } }.copy(keywords = "middle button ayn panel assistant monitor fps performance overlay"),
            )
            // Away from Home the button stays AYN's unless the player keeps it for Tandem (issue #73).
            add(
                toggle(Tx.s(R.string.monitor_middle_away), Glyph.Lock, Palette.Sky, Tx.s(R.string.monitor_middle_away_help), s.middleAway, en = "Also when Tandem isn't Home") { v ->
                    set { it.copy(middleAway = v) }
                }.copy(keywords = "middle button ayn panel assistant launcher home default not home stock"),
            )
            // AYN's panel is switched off only with this (AynPanel.decide), its help the whole of what it does: it changes
            // AYN's app, which outlives Tandem, so turn it off before uninstalling.
            add(
                toggle(Tx.s(R.string.monitor_ayn_off), Glyph.EyeOff, Palette.Peach, Tx.s(R.string.monitor_ayn_off_help), s.aynOff, en = "Switch off AYN's panel") { v ->
                    set { it.copy(aynOff = v) }
                }.copy(keywords = "ayn panel assistant switch off disable hide flash flicker middle button uninstall"),
            )
        }
        // AYN's panel found switched off (by an older build, or with no Shizuku when it should have come back): one press
        // brings it back, and the agreement to keep it off goes with it.
        if (kind == DeviceKind.Thor && aynOffNow && !s.aynOff) {
            add(
                SettingRow(
                    Tx.s(R.string.monitor_ayn_restore), Tx.s(R.string.monitor_ayn_restore_value), Palette.Peach, Glyph.Restore,
                    Tx.s(R.string.monitor_ayn_restore_help), action = Tx.s(R.string.monitor_ayn_restore_action),
                    keywords = "ayn panel assistant restore enable back switch on middle button broken missing", en = "Restore AYN's panel",
                ) {
                    set { it.copy(aynOff = false) }
                    val a = ctx.applicationContext
                    Thread({ io.github.zahakj.tandem.monitor.AynPanel.set(a, true); Handler(Looper.getMainLooper()).post { aynCheck++ } }, "tandem-ayn-back").start()
                },
            )
        }
    }
    return SettingSection(Tx.s(R.string.monitor_title), en = "Tandem Monitor", rows = shortcutRows + listOf(
        toggle(Tx.s(R.string.monitor_size), Glyph.Gauge, Palette.Sky, Tx.s(R.string.monitor_size_help), s.fpsPill, en = "Frame rate while playing") { v -> set { it.copy(fpsPill = v) } }
            .copy(keywords = "monitor overlay mini small pill corner readout fps frame rate"),
        card(R.string.monitor_show_graph, Glyph.Chart, s.graph, "frame time graph judder stutter", en = "Frame-time graph") { m, v -> m.copy(graph = v) },
        card(R.string.monitor_show_gpu, Glyph.Gauge, s.gpu, "gpu busy clock mhz adreno", en = "GPU card") { m, v -> m.copy(gpu = v) },
        card(R.string.monitor_show_cpu, Glyph.Bolt, s.cpu, "cpu cores load clock ghz", en = "CPU card") { m, v -> m.copy(cpu = v) },
        card(R.string.monitor_show_temps, Glyph.Fan, s.temps, "temperature heat thermal throttling fan", en = "Heat card") { m, v -> m.copy(temps = v) },
        card(R.string.monitor_show_power, Glyph.Battery, s.power, "power watts battery drain", en = "Power card") { m, v -> m.copy(power = v) },
        card(R.string.monitor_show_memory, Glyph.Memory, s.memory, "memory ram swap pressure", en = "Memory card") { m, v -> m.copy(memory = v) },
        toggle(Tx.s(R.string.monitor_show_debug), Glyph.Bug, Palette.Sky, Tx.s(R.string.monitor_show_debug_help), s.debug, en = "Monitor's own cost") { v -> set { it.copy(debug = v) } }
            .copy(keywords = "debug cost cpu self check middle button broadcast"),
    ))
}

/** Android's "Display over other apps" screen for Tandem, else Android's app settings. */
private fun openOverlaySettings(ctx: Context) {
    val tries = listOf(io.github.zahakj.tandem.monitor.MonitorLink.overlaySettings(ctx), Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    for (i in tries) if (runCatching { ctx.startActivity(i) }.isSuccess) break
}

/** Android's Accessibility settings, where Tandem's key service is switched on. */
private fun openAccessibility(ctx: Context) {
    io.github.zahakj.tandem.A11yHeal.openingSettings(ctx)
    val tries = listOf(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    for (i in tries) if (runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) break
}

internal fun gestureLabel(g: Gesture): String = Tx.s(
    when (g) {
        Gesture.Press -> R.string.monitor_gesture_press
        Gesture.Double -> R.string.monitor_gesture_double
        Gesture.Hold -> R.string.monitor_gesture_hold
    },
)

/** A key's name as the player knows it: the letter printed on the button, a word for the system keys, else "Key F12". */
internal fun keyLabel(code: Int): String = KeyNames.printed(code) ?: when (code) {
    KeyEvent.KEYCODE_BACK -> Tx.s(R.string.monitor_key_back)
    KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_BUTTON_MODE -> "Home" // tx-ok: a button name, the same in every language
    KeyEvent.KEYCODE_MENU -> Tx.s(R.string.monitor_key_menu)
    KeyEvent.KEYCODE_VOLUME_UP -> Tx.s(R.string.monitor_key_volume_up)
    KeyEvent.KEYCODE_VOLUME_DOWN -> Tx.s(R.string.monitor_key_volume_down)
    else -> Tx.s(R.string.monitor_key_code, KeyNames.raw(runCatching { KeyEvent.keyCodeToString(code) }.getOrNull(), code))
}

/** What opens the monitor, in a few words (System › Monitor). */
internal fun shortcutLabel(sc: Shortcut, middle: String): String = when (sc.source) {
    ShortcutSource.Device -> Tx.s(R.string.monitor_open_key_summary, Tx.s(R.string.monitor_open_device), middle)
    ShortcutSource.Key -> sc.key?.let { Tx.s(R.string.monitor_open_key_summary, keyLabel(it), gestureLabel(sc.gesture)) } ?: Tx.s(R.string.monitor_key_none)
    ShortcutSource.Off -> Tx.s(R.string.common_off)
}

/**
 * Pick a button…: a popup that waits for the next key (monitor/KeyCapture, fed by the accessibility service and the
 * activity), so any button can be chosen, A and B included. Every button is caught while it waits, so it closes by
 * touch (Cancel, or outside it) or by itself after [WAIT_MS].
 */
object MonitorKeyPick {
    var showing by mutableStateOf(false)
        private set

    /** For the screenshots: the device and the accessibility switch as if on a handheld (null: the real ones). */
    internal var kind: DeviceKind? = null
    internal var access: Boolean? = null
    internal var presetKey: Int? = null

    private val main = Handler(Looper.getMainLooper())

    fun open(picked: (Int) -> Unit) {
        showing = true
        KeyCapture.start { code ->
            main.post {
                showing = false
                picked(code)
                Sounds.select()
                Toasts.show(Tx.s(R.string.monitor_pick_done, keyLabel(code)))
            }
        }
    }

    fun close() {
        KeyCapture.stop()
        showing = false
        Nav.focusTick++
    }

    const val WAIT_MS = 15_000L
}

/** The choice for a Retroid's own monitor button (ShortcutPresets), beside the sources. */
private const val PRESET = "preset"

@Composable
fun MonitorKeyPickOverlay() {
    val open = MonitorKeyPick.showing
    // Every key goes to the capture while it waits; nothing behind moves.
    InterceptButtons(open) { true }
    LaunchedEffect(open) {
        if (open) { kotlinx.coroutines.delay(MonitorKeyPick.WAIT_MS); MonitorKeyPick.close() }
    }
    OverlayPanel(open, onClose = { MonitorKeyPick.close() }) {
        PanelSurface(Modifier.width(500.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pip(60.dp, mood = 1)
                Text(Tx.s(R.string.monitor_pick_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    Tx.s(R.string.monitor_pick_detail), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted,
                    textAlign = TextAlign.Center, maxLines = 5, overflow = TextOverflow.Ellipsis,
                )
                Row(Modifier.padding(top = 8.dp)) {
                    PillButton(Tx.s(R.string.monitor_pick_cancel), Palette.Mint, Modifier) { MonitorKeyPick.close() }
                }
            }
        }
    }
}
