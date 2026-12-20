package io.github.zahakj.tandem.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.MemInfo
import io.github.zahakj.tandem.data.PlazaStore
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.monitor.CoreNow
import io.github.zahakj.tandem.monitor.FrameMath
import io.github.zahakj.tandem.monitor.Power
import io.github.zahakj.tandem.monitor.Pressure
import io.github.zahakj.tandem.monitor.Snapshot
import io.github.zahakj.tandem.monitor.VerdictIn
import io.github.zahakj.tandem.monitor.Verdicts
import io.github.zahakj.tandem.monitor.ZoneKind
import io.github.zahakj.tandem.pass.AvatarSpec
import io.github.zahakj.tandem.pass.MeCard
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/**
 * Two of the guide's pictures (site/assets/screenshots/guide), drawn on made-up data so they show nobody: Me (the Duo
 * editor, MeEditor.kt) on its Top tab with the made-up name "Sam", and System's Monitor tab on a smooth game with no
 * monitor crash. The top screen with its top bar, in English and Arabic. Only with `-Ptandem.shots[=folder]`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1920dp-h1080dp-land-mdpi")
class GuidePrivacyShot {
    init { System.setProperty("robolectric.pixelCopyRenderMode", "hardware") }

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val dir by lazy { File(System.getProperty("tandem.shots") ?: "build/shots").apply { mkdirs() } }
    private val mb = 1024L * 1024

    @After fun reset() { MonitorDemo.snap = null; Nav.route = Route.Home }

    private fun content(screen: @androidx.compose.runtime.Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(369f / 160f, 1f)) {
                TandemTheme { Box(Modifier.fillMaxSize().background(Palette.Night)) { screen() } }
            }
        }
        repeat(12) {
            rule.mainClock.advanceTimeBy(250)
            rule.waitForIdle()
            Thread.sleep(40)
        }
    }

    private fun shoot(name: String) {
        // A hardware copy of the window: a software Canvas can't draw the cards' shadow layers.
        val view = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val done = java.util.concurrent.CountDownLatch(1)
        android.view.PixelCopy.request(rule.activity.window, bmp, { done.countDown() }, android.os.Handler(android.os.Looper.getMainLooper()))
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        done.await(5, java.util.concurrent.TimeUnit.SECONDS)
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun setUp(tag: String) {
        val app = ApplicationProvider.getApplicationContext<android.content.Context>()
        Store.init(app)
        Lang.choose(tag)
        org.robolectric.Shadows.shadowOf(app.getSystemService(android.os.BatteryManager::class.java))
            .setIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY, 100)
        @Suppress("DEPRECATION") app.getSystemService(android.net.wifi.WifiManager::class.java).isWifiEnabled = true
    }

    /** Me on its first tab, for a made-up "Sam" (in memory only: PlazaStore isn't given a folder here). */
    private fun me(tag: String, name: String) {
        setUp(tag)
        PlazaStore.update { it.copy(made = true, me = MeCard(AvatarSpec(shape = 1, topColor = 13, theme = 2), name = "Sam")) }
        Nav.route = Route.Tool(MeEditor.ROUTE_ID)
        content {
            Box(Modifier.fillMaxSize().padding(top = TopBarHeight)) { MeEditorScreen() }
            TopBar()
        }
        shoot(name)
    }

    @Test fun meEditor() = me("en", "guide-me-editor-en")
    @Test fun meEditorArabic() = me("ar", "guide-me-editor-ar")

    /** A game held at 58 of 60, a few frames late, on Tandem's own frames; the monitor answers and has never crashed. */
    private fun smooth(pkg: String): Snapshot {
        val r = Random(11)
        val ms = FloatArray(120) { if (r.nextFloat() < 0.04f) 33.333f else 16.6667f }
        val stats = FrameMath.stats(ms, 16.6667f)!!
        val cores = listOf(0.32f, 0.21f, 0.18f, 0.27f, 0.25f, 0.19f, 0.22f, 0.12f).mapIndexed { i, l ->
            CoreNow(i, l, if (i < 3) 1_555_200 else if (i < 7) 2_496_000 else 3_187_200, null, null)
        }
        val v = Verdicts.judge(VerdictIn(true, stats, gpuBusy = 14, gpuMhz = 401, gpuMaxMhz = 680, cores = cores))
        return Snapshot(
            at = 0, access = true, pkg = pkg, frames = stats, low1 = 41f, graph = ms, refreshHz = 60f,
            gpuBusy = 14, gpuMhz = 401, gpuMaxMhz = 680, gpuThermal = 0, cores = cores,
            temps = mapOf(ZoneKind.Cpu to 50.2f, ZoneKind.Gpu to 47.1f, ZoneKind.Skin to 36.4f, ZoneKind.Battery to 31.8f),
            power = Power(1.9f, true), battery = 100, mem = MemInfo(16_000 * mb, 12_300 * mb, 900 * mb, swapTotal = 4_096 * mb, swapFree = 3_400 * mb),
            pressure = Pressure(0f, 0f), thermalStatus = 0, verdict = v, selfPct = 0.12f, samplerPct = 0.02f, shellPct = 0.03f, inApp = true,
        )
    }

    private fun monitor(tag: String, name: String) {
        setUp(tag)
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        MonitorDemo.snap = smooth(ctx.packageName)
        io.github.zahakj.tandem.monitor.MonitorLink::class.java.getDeclaredField("binder").apply { isAccessible = true }
            .set(io.github.zahakj.tandem.monitor.MonitorLink, android.os.Binder())
        io.github.zahakj.tandem.monitor.MonitorPrefs.learnKey(ctx, 290)
        Nav.route = Route.Tool(SystemUi.ID)
        SystemUi.tab = SystemUi.MONITOR
        content {
            Box(Modifier.fillMaxSize().padding(top = TopBarHeight)) { SystemScreen() }
            TopBar()
        }
        shoot(name)
    }

    @Test fun systemMonitor() = monitor("en", "guide-system-monitor-en")
    @Test fun systemMonitorArabic() = monitor("ar", "guide-system-monitor-ar")
}
