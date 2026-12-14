package io.github.zahakj.tandem.monitor

/*
 * The handheld's own switches on Tandem's panel: the same ones AYN's panel has, set the way AYN's panel sets them.
 * Pure (tested in DeviceControlsTest); DeviceLink.kt reads and writes them on the device.
 *
 * Read from AYN's dual-screen assistant (com.odin.dualscreen.assistant) and game assistant: every switch is a key in
 * Android's system settings (`Settings.System`), which AYN's framework services watch and apply the moment it changes.
 * Apps may not write vendor keys, so Tandem writes them through Shizuku's shell (`settings put system …`).
 *
 * | Tile | Key | Values |
 * | --- | --- | --- |
 * | Performance | `performance_mode` | 0 Standard, 1 Performance, 2 High performance |
 * | Fan | `fan_mode` | 0 Off, 1 Quiet, 4 Smart, 5 Sport, 6 Custom (`fan_speed`); which are offered depends on the performance mode |
 * | Refresh rate ("60 FPS mode") | `peak_refresh_rate`, `min_refresh_rate` | the display's own rates |
 * | Auto-lock (focus) | `screen_focus_lock` | 0 follows touch, 1 top screen, 2 bottom screen |
 * | Controller style | `temp_abxy_layout_mode` (+ `flip_button_layout`, `no_create_gamepad_button_layout`) | 0 Xbox, 1 Standard, 2 Off |
 * | Direct power supply | `is_charging_separation` | 0, 1 |
 * | Vibration | `vibrate_on` | 0, 1 |
 * | Ambient LED | the broadcast `com.ro.external.request.light.adj.action` with `isShow`; shown in `joystick_light_enabled` ("l,r") | |
 * | Force landscape (AYN's second page) | `force_landscape` | 0, 1 |
 * | Screens (AYN's Mode) | `dual_screen_display_mode` | 0 both, 1 top only, 2 bottom only |
 * | Bottom screen volume (AYN's Mode) | `secondary_screen_volume_level` | 0..15 |
 * | Bottom screen brightness (AYN's Mode) | the display manager's brightness for that display (not a setting) | 0..1 |
 *
 * Clean memory force-stops the apps in the background, as AYN's does, but keeps Tandem's rules (System › Memory): never
 * a game, an emulator, the keyboard or the Home app.
 */

object AynKeys {
    const val PERF = "performance_mode"
    const val FAN = "fan_mode"
    const val FOCUS = "screen_focus_lock"
    const val FOCUS_KEYS = "enable_system_key_focus_lock"
    const val STYLE = "temp_abxy_layout_mode"
    const val STYLE_FLIP = "flip_button_layout"
    const val STYLE_NONE = "no_create_gamepad_button_layout"
    const val BYPASS = "is_charging_separation"
    const val VIBRATE = "vibrate_on"
    const val LED = "joystick_light_enabled"
    const val LED_ACTION = "com.ro.external.request.light.adj.action"
    const val LED_SHOWN = "sys.light.curr.is.show"
    const val LANDSCAPE = "force_landscape"
    const val SCREENS = "dual_screen_display_mode"
    /** The bottom screen's speaker level, 0..15 (AYN's Mode page, "Bottom screen" volume). */
    const val BOTTOM_VOLUME = "secondary_screen_volume_level"
}

/** The switches as they stand. Null: not on this device (or not readable). */
data class DeviceState(
    val perf: Int? = null,
    val fan: Int? = null,
    val hz: Int? = null,
    val rates: List<Int> = emptyList(),
    val focus: Int? = null,
    val style: Int? = null,
    val bypass: Boolean? = null,
    val vibrate: Boolean? = null,
    val led: Boolean? = null,
    val landscape: Boolean? = null,
    val screens: Int? = null,
    val wifi: Boolean = false,
    val bluetooth: Boolean = false,
    val brightness: Int = 0,
    val volume: Int = 0,
    val maxVolume: Int = 15,
    /** The bottom screen's brightness (0..BRIGHT_STEPS) and speaker level (0..15); null where it can't be read. */
    val bottomBrightness: Int? = null,
    val bottomVolume: Int? = null,
    /** Shizuku answers: AYN's keys (and Wi-Fi, Bluetooth) can be changed. */
    val canWrite: Boolean = false,
) {
    /** An AYN handheld: its performance mode exists. */
    val ayn: Boolean get() = perf != null
}

/** One setting written: a system-settings key and its value as text. */
typealias Put = Pair<String, String>

object DevicePlan {
    const val PERF_STANDARD = 0
    const val FAN_OFF = 0
    const val FAN_QUIET = 1
    const val FAN_SMART = 4
    const val FAN_SPORT = 5
    const val FAN_CUSTOM = 6

    val perfModes = listOf(0, 1, 2)
    const val BOTTOM_VOLUME_MAX = 15

    /** The fan modes AYN offers in [perf] mode (it hides Off above Standard, and Quiet in High performance). */
    fun fans(perf: Int?): List<Int> = when (perf) {
        1 -> listOf(FAN_QUIET, FAN_SMART, FAN_SPORT)
        2 -> listOf(FAN_SMART, FAN_SPORT)
        else -> listOf(FAN_OFF, FAN_QUIET, FAN_SMART, FAN_SPORT)
    }

    /** The value after [now] in [values], round; the first when [now] isn't one of them. */
    fun <T> next(values: List<T>, now: T?): T? {
        if (values.isEmpty()) return null
        val i = values.indexOf(now)
        return values[(i + 1) % values.size]
    }

    /** The performance mode after [now], and the fan mode it needs when the current one isn't offered there. */
    fun nextPerf(now: Int?, fan: Int?): Pair<Int, Int?> {
        val p = next(perfModes, now) ?: PERF_STANDARD
        return p to fanFor(p, fan)
    }

    /** The fan mode [perf] needs when [fan] isn't offered there (null: [fan] can stay; a custom speed always stays). */
    fun fanFor(perf: Int, fan: Int?): Int? {
        val allowed = fans(perf)
        return if (fan == null || fan == FAN_CUSTOM || fan in allowed) null else allowed.first()
    }

    /** The value [by] steps from [now] in [values], stopping at the ends; the first when [now] isn't one of them. */
    fun <T> step(values: List<T>, now: T?, by: Int): T? {
        if (values.isEmpty()) return null
        val i = values.indexOf(now)
        if (i < 0) return values.first()
        return values[(i + by).coerceIn(0, values.lastIndex)]
    }

    /** AYN's three controller styles, each with the two keys AYN sets beside the style itself. */
    fun styleWrites(style: Int): List<Put> = when (style) {
        0 -> listOf(AynKeys.STYLE to "0", AynKeys.STYLE_FLIP to "1", AynKeys.STYLE_NONE to "0")
        1 -> listOf(AynKeys.STYLE to "1", AynKeys.STYLE_FLIP to "0", AynKeys.STYLE_NONE to "0")
        else -> listOf(AynKeys.STYLE to "2", AynKeys.STYLE_NONE to "1", AynKeys.STYLE_FLIP to "0")
    }

    /** The ambient LED is on when either stick's light is ("l,r", as AYN's panel reads it). */
    fun ledOn(setting: String?): Boolean? {
        val parts = setting?.split(',')?.mapNotNull { it.trim().toIntOrNull() } ?: return null
        if (parts.isEmpty()) return null
        return parts.take(2).any { it == 1 }
    }

    /** The focus lock and the system keys' lock, kept while one screen is off so both come back after. */
    data class SavedFocus(val focus: Int, val keys: Int)

    /**
     * The writes that take the screens from [from] to [to] (0 both, 1 top only, 2 bottom only), as AYN's Mode panel
     * makes them: leaving "both" keeps the focus settings ([focus], [keys]) and locks the keys to the screen still on;
     * coming back to "both" puts back what was kept ([saved]). Returns the writes and what is kept from now on.
     *
     * AYN's settings app answers every write of the focus lock, even of the value it already has, with its own routine,
     * which ends in `input keyevent 60`: a right Shift to the focused window, and Gboard shows itself over a game with a
     * text field open (Eden Duo's emulation view; com.odin.settings, trigger D on screen_focus_lock). So the lock is
     * written only when it changes, and not at all when the screen left on already has the keys ([keysThere]) and no
     * lock points elsewhere: then
     * nothing is kept, and coming back to "both" writes only the screens.
     */
    fun screens(from: Int, to: Int, focus: Int, keys: Int, saved: SavedFocus?, keysThere: Boolean = false): Pair<List<Put>, SavedFocus?> {
        if (from == to) return emptyList<Put>() to saved
        val plan: List<Put>
        val keep: SavedFocus?
        when {
            to == 0 -> {
                plan = listOf(AynKeys.SCREENS to "0") + (saved?.let { listOf(AynKeys.FOCUS to it.focus.toString(), AynKeys.FOCUS_KEYS to it.keys.toString()) } ?: emptyList())
                keep = null
            }
            from == 0 && keysThere && (focus == 0 || focus == to) -> { plan = listOf(AynKeys.SCREENS to to.toString()); keep = null }
            else -> {
                // From one screen to the other with the lock untouched so far: what it is now is what comes back.
                keep = if (from == 0) SavedFocus(focus, keys) else saved ?: SavedFocus(focus, keys)
                plan = listOf(AynKeys.SCREENS to to.toString(), AynKeys.FOCUS to to.toString(), AynKeys.FOCUS_KEYS to "1")
            }
        }
        val writes = plan.filter { (k, v) ->
            when (k) {
                AynKeys.FOCUS -> v != focus.toString()
                AynKeys.FOCUS_KEYS -> v != keys.toString()
                else -> true
            }
        }
        return writes to keep
    }

    /** The Screens button's next: both, then bottom only, then top only (which hides the panel with the bottom screen). */
    fun nextScreens(now: Int): Int = when (now) { 0 -> 2; 2 -> 1; else -> 0 }

    /** The refresh rate after [now] among the display's [rates] (lowest first): AYN's chip goes 60 ↔ the highest. */
    fun nextHz(rates: List<Int>, now: Int?): Int? = next(rates.distinct().sorted(), now)

    /** One shell line that writes every [puts] (each a `settings put system`), for one trip through Shizuku. */
    fun script(puts: List<Put>): String = puts.joinToString("; ") { (k, v) -> "settings put system ${quote(k)} ${quote(v)}" }

    private fun quote(s: String): String = "'" + s.replace("'", "'\\''") + "'"
}

/**
 * The packages that play games, from Tandem's systems file (`assets/platforms.json`): every player's component and
 * package, and RetroArch's builds for cores. Clean memory never closes these.
 */
object KnownPlayers {
    private val component = Regex(""""component"\s*:\s*"([A-Za-z0-9_.]+)/""")
    private val pkg = Regex(""""package"\s*:\s*"([A-Za-z0-9_.]+)"""")
    val RETROARCH = setOf("com.retroarch", "com.retroarch.aarch64", "com.retroarch.ra32")

    fun packages(platformsJson: String): Set<String> =
        (component.findAll(platformsJson).map { it.groupValues[1] } + pkg.findAll(platformsJson).map { it.groupValues[1] }).toSet() + RETROARCH
}
