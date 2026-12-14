package io.github.zahakj.tandem.monitor

import android.content.Context
import android.provider.Settings
import android.text.format.Formatter
import android.util.Log
import io.github.zahakj.tandem.AynDevice
import io.github.zahakj.tandem.GameResume
import io.github.zahakj.tandem.LaunchDisplay
import io.github.zahakj.tandem.MemoryMap
import io.github.zahakj.tandem.MemoryProbe
import io.github.zahakj.tandem.ProcState
import io.github.zahakj.tandem.RunningTasks
import io.github.zahakj.tandem.Shell
import io.github.zahakj.tandem.ui.SystemControls
import kotlin.math.roundToInt

/*
 * The panel's switches on the device (DeviceControls.kt has the plan). Everything here blocks: the monitor calls it on
 * its own worker thread, and only when the panel opens or a switch is pressed. Nothing polls.
 */
object DeviceLink {
    private fun int(ctx: Context, key: String): Int? =
        try { Settings.System.getInt(ctx.contentResolver, key) } catch (t: Throwable) { null }

    private fun string(ctx: Context, key: String): String? =
        runCatching { Settings.System.getString(ctx.contentResolver, key) }.getOrNull()

    /** The switches as they stand: one read of the settings, and one shell line for the LED when Shizuku answers. */
    fun read(ctx: Context): DeviceState {
        val shell = Shell.ready()
        val ayn = AynDevice(ctx)
        val perf = int(ctx, AynKeys.PERF)
        val led = if (perf == null) null
            else (if (shell) Shell.run("getprop", AynKeys.LED_SHOWN)?.trim()?.let { if (it.isEmpty()) null else it == "true" || it == "1" } else null)
                ?: DevicePlan.ledOn(string(ctx, AynKeys.LED))
        return DeviceState(
            perf = perf,
            fan = int(ctx, AynKeys.FAN),
            hz = ayn.hz(),
            rates = ayn.supportedHz(),
            focus = perf?.let { int(ctx, AynKeys.FOCUS) ?: 0 },
            style = perf?.let { int(ctx, AynKeys.STYLE) },
            bypass = perf?.let { (int(ctx, AynKeys.BYPASS) ?: 0) != 0 },
            vibrate = (int(ctx, AynKeys.VIBRATE) ?: 1) != 0,
            led = led,
            landscape = perf?.let { (int(ctx, AynKeys.LANDSCAPE) ?: 0) != 0 },
            screens = perf?.let { int(ctx, AynKeys.SCREENS) ?: 0 },
            wifi = SystemControls.wifiOn(ctx),
            bluetooth = SystemControls.bluetoothOn(ctx),
            brightness = SystemControls.brightnessLevel(ctx),
            volume = SystemControls.volume(ctx),
            maxVolume = SystemControls.maxVolume(ctx),
            canWrite = shell,
            bottomBrightness = if (shell) bottomBrightness(ctx) else null,
            bottomVolume = perf?.let { int(ctx, AynKeys.BOTTOM_VOLUME) ?: 7 },
        )
    }

    /** The bottom screen: a presentation display, else any that isn't the main one. */
    private fun bottomDisplay(ctx: Context): Int? {
        return LaunchDisplay.secondary(ctx)?.displayId
    }

    /**
     * The display manager, reached as the shell through Shizuku: it may set one display's brightness (AYN's panel does
     * it the same way, as the system). Its brightness calls are hidden from apps, so they are found by name.
     */
    private fun displayManager(): Any? = runCatching {
        val raw = rikka.shizuku.SystemServiceHelper.getSystemService("display") ?: return null
        val stub = Class.forName("android.hardware.display.IDisplayManager\$Stub")
        methods(stub).first { it.name == "asInterface" }.invoke(null, rikka.shizuku.ShizukuBinderWrapper(raw))
    }.getOrNull()

    private fun dmCall(name: String): java.lang.reflect.Method? =
        runCatching { methods(Class.forName("android.hardware.display.IDisplayManager")).firstOrNull { it.name == name } }.getOrNull()

    /** A class's methods, asked through reflection itself, so Android's hidden-API check sees the system ask (as Radios.kt does). */
    @Suppress("UNCHECKED_CAST")
    private fun methods(cls: Class<*>): List<java.lang.reflect.Method> =
        (Class::class.java.getMethod("getMethods").invoke(cls) as Array<java.lang.reflect.Method>).toList()

    /** The bottom screen's brightness as a 0..BRIGHT_STEPS level (the same curve as the top screen's). */
    fun bottomBrightness(ctx: Context): Int? = runCatching {
        val id = bottomDisplay(ctx) ?: return null.also { android.util.Log.w(MonitorPrefs.TAG, "Bottom screen brightness: no bottom display") }
        val dm = displayManager()
        val call = dm?.let { dmCall("getBrightness") }
        // Android 13 on the Thor has no per-display getBrightness: the bottom panel's backlight itself, through the shell.
        val f = (call?.invoke(dm, id) as? Float) ?: return panelBacklight()?.let { (b, max) -> if (b > 0) lastRaw = b; levelOf(b, max) }
            ?: null.also { android.util.Log.w(MonitorPrefs.TAG, "Bottom screen brightness: no getBrightness and no backlight to read") }
        (kotlin.math.sqrt(f.coerceIn(0f, 1f)) * SystemControls.BRIGHT_STEPS).roundToInt()
    }.onFailure { android.util.Log.w(MonitorPrefs.TAG, "Bottom screen brightness unread", it) }.getOrNull()

    fun setBottomBrightness(ctx: Context, level: Int): Boolean = runCatching {
        val id = bottomDisplay(ctx) ?: return false
        val l = level.coerceIn(0, SystemControls.BRIGHT_STEPS) / SystemControls.BRIGHT_STEPS.toFloat()
        val dm = displayManager()
        val set = dm?.let { dmCall("setBrightness") }
        if (set != null && dmCall("getBrightness") != null) { set.invoke(dm, id, (l * l).coerceAtLeast(0.004f)); return true }
        // As it is read: the panel's backlight, 0 (the hold's cover) really dark.
        val max = panelBacklight()?.second ?: return false
        // The level last read, put back exactly (the hold's cover going): a level is coarser than the backlight.
        val raw = if (level <= 0) 0 else lastRaw?.takeIf { levelOf(it, max) == level } ?: (l * l * max).roundToInt().coerceIn(1, max)
        Shell.run("sh", "-c", "echo $raw > $BOTTOM_BACKLIGHT/brightness") != null
    }.getOrDefault(false)

    /** The bottom panel's backlight as last read (not 0). */
    @Volatile private var lastRaw: Int? = null

    /** The bottom panel's backlight and its maximum, through the shell; null without one. */
    private fun panelBacklight(): Pair<Int, Int>? {
        val out = Shell.run("sh", "-c", "cat $BOTTOM_BACKLIGHT/brightness $BOTTOM_BACKLIGHT/max_brightness") ?: return null
        val n = out.lines().mapNotNull { it.trim().toIntOrNull() }
        return if (n.size == 2 && n[1] > 0) n[0] to n[1] else null
    }

    /** A backlight value as the slider's level (the same square-root curve as Android's). */
    internal fun levelOf(raw: Int, max: Int): Int =
        (kotlin.math.sqrt((raw.toFloat() / max).coerceIn(0f, 1f)) * SystemControls.BRIGHT_STEPS).roundToInt()

    /** The Thor's bottom panel (panel0 is the top one). */
    private const val BOTTOM_BACKLIGHT = "/sys/class/backlight/panel1-backlight"

    /** Writes [puts] in one trip through Shizuku. True when it ran. */
    fun put(puts: List<Put>): Boolean {
        if (puts.isEmpty()) return true
        return Shell.run("sh", "-c", DevicePlan.script(puts)) != null
    }

    /** The performance mode [to], with the fan moved when [fan] isn't offered there (as AYN's panel does). */
    fun setPerf(to: Int, fan: Int?) {
        put(listOfNotNull(AynKeys.PERF to to.toString(), DevicePlan.fanFor(to, fan)?.let { AynKeys.FAN to it.toString() }))
    }

    fun setFan(to: Int) = put(listOf(AynKeys.FAN to to.toString()))

    fun setHz(ctx: Context, to: Int) = AynDevice(ctx).setHz(to)

    fun setFocus(to: Int) = put(listOf(AynKeys.FOCUS to to.toString()))

    fun setStyle(to: Int) = put(DevicePlan.styleWrites(to))

    fun setFlag(key: String, on: Boolean) = put(listOf(key to if (on) "1" else "0"))

    /** The ambient LED, the way AYN's panel switches it: a broadcast its LED service hears. */
    fun setLed(on: Boolean) {
        Shell.run("am", "broadcast", "-a", AynKeys.LED_ACTION, "-f", "0x01000000", "--ez", "isShow", on.toString())
    }

    /** The screens: [to] 0 both, 1 top only, 2 bottom only, keeping and putting back the focus lock as AYN does. */
    fun setScreens(ctx: Context, to: Int): Boolean {
        val from = int(ctx, AynKeys.SCREENS) ?: 0
        val s = MonitorPrefs.load(ctx)
        val saved = s.savedFocus?.let { DevicePlan.SavedFocus(it, s.savedFocusKeys ?: 0) }
        // The screen staying on has the keys already: no lock is written, so AYN sends no Shift (DevicePlan.screens).
        val keysThere = from == 0 && to != 0 && io.github.zahakj.tandem.FocusGuard.parse(Shell.run("sh", "-c", io.github.zahakj.tandem.FocusGuard.COMMAND))?.top
            ?.let { if (to == 1) it == android.view.Display.DEFAULT_DISPLAY else it != android.view.Display.DEFAULT_DISPLAY } == true
        val (puts, keep) = DevicePlan.screens(from, to, int(ctx, AynKeys.FOCUS) ?: 0, int(ctx, AynKeys.FOCUS_KEYS) ?: 0, saved, keysThere)
        if (!put(puts)) return false
        MonitorPrefs.save(ctx, MonitorPrefs.load(ctx).copy(savedFocus = keep?.focus, savedFocusKeys = keep?.keys))
        Log.i(MonitorPrefs.TAG, "Screens: $from → $to" + if (puts.size == 1) " (focus lock left)" else "")
        return true
    }

    /** What Clean memory did: how many apps it closed and the memory free after. */
    data class Cleaned(val closed: Int, val free: String?)

    /**
     * Closes the apps in the background, as AYN's Clean memory does, by Tandem's rules: never the app in front, a
     * running one (music, a download), a game or emulator, the keyboard, the Home app or Android's own.
     */
    fun clean(ctx: Context): Cleaned {
        val look = MemoryProbe.look(ctx)
        if (!look.privileged) return Cleaned(0, null)
        val players = runCatching { ctx.assets.open("platforms.json").bufferedReader().use { it.readText() } }.getOrNull()?.let(KnownPlayers::packages).orEmpty()
        val close = MemoryMap.bulkClose(look.apps, players, ctx.packageName, MemoryProbe.inputs(ctx), MemoryProbe.home(ctx))
        val done = close.count { MemoryProbe.close(it.pkg) }
        val free = MemoryProbe.meminfo()?.available?.let { io.github.zahakj.tandem.Tx.numbers(Formatter.formatShortFileSize(ctx, it)) }
        return Cleaned(done, free)
    }

    /** An app with a window open, for the Apps page: its task (to bring it back), and whether it is in front. */
    data class App(val pkg: String, val label: String, val task: Int, val display: Int, val front: Boolean, val game: Boolean)

    /** The apps with a window open now, the one in front first. Empty without Shizuku. */
    fun apps(ctx: Context): List<App> {
        val look = MemoryProbe.look(ctx)
        val tasks = look.tasks ?: return emptyList()
        val home = MemoryProbe.home(ctx)
        val state = look.apps.associate { it.pkg to it.state }
        val skip = setOf(ctx.packageName, home, "com.android.systemui", AynPanel.PACKAGE, "com.odin.gameassistant", "com.android.launcher3")
        val pm = ctx.packageManager
        return tasks.mapNotNull { (pkg, list) ->
            if (pkg in skip) return@mapNotNull null
            val a = list.firstOrNull { !it.finishing && it.task >= 0 } ?: return@mapNotNull null
            val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg.substringAfterLast('.'))
            App(pkg, label, a.task, a.display, state[pkg] == ProcState.Front, RunningTasks.inGame(tasks, pkg))
        }.sortedWith(compareByDescending<App> { it.front }.thenByDescending { it.game }.thenBy { it.label.lowercase() })
    }

    /** Brings [app]'s window back to the front of its screen. */
    fun switchTo(ctx: Context, app: App): Boolean = GameResume.bringBack(ctx, GameResume.Target(app.task, app.display))

    /** Force-stops [app] (Android's own Force stop). */
    fun close(app: App): Boolean = MemoryProbe.close(app.pkg)
}
