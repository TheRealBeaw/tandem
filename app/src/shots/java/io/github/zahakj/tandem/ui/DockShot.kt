package io.github.zahakj.tandem.ui

import android.graphics.Bitmap
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.zahakj.tandem.pass.AvatarSpec
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/**
 * The Plaza's Dock (PlazaArt.kt) with a made-up crowd, at a few hours of the day and in each built-in theme, the whole
 * top screen with the places of the bar, the header and the roll call outlined; and the bottom screen's view below the
 * deck. Only with `-Ptandem.shots`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1920dp-h1080dp-land-mdpi")
class DockShot {
    private val dir get() = File(System.getProperty("tandem.shots") ?: "build/shots").apply { mkdirs() }

    private fun shoot(name: String, hour: Float, still: Boolean, theme: ThemeSpec = BuiltInThemes.PastelNight, chrome: Boolean = true) {
        val r = Random(4)
        val world = PlazaWorld(3L)
        val n = 9
        val owner = AvatarSpec(shape = 1, eyes = 0, hair = 9, headwear = 14, top = 5, topColor = 10, glasses = 14, theme = 5)
        world.sync(owner, List(n) { "v$it" }, List(n) { AvatarSpec.random(r) }, List(n) { it < 2 })
        world.focus("v3")
        if (still) world.arrange() else repeat(60 * 40) { world.step(1f / 60f) }
        val painter = PlazaPainter()
        painter.constellation(List(14) { "v$it" }, List(14) { Color(0xFFB8F5DC) }, "v3")
        val bmp = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
        val canvas = androidx.compose.ui.graphics.Canvas(bmp.asImageBitmap())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(1920f, 1080f)) {
            // A few frames first, so every Duo has its pictures (a frame makes only a couple).
            repeat(8) { painter.draw(this, world, 7.3f, hour, PlazaLook.of(theme), still = false, bumping = true) }
            painter.draw(this, world, 7.3f, hour, PlazaLook.of(theme), still = false, bumping = true)
            if (chrome) {
                // Where Tandem's chrome sits, to judge the composition: the bar's text, the header, the roll call.
                val c = Color.White.copy(alpha = 0.5f)
                val pen = Stroke(2f)
                drawRoundRect(c, Offset(50f, 30f), Size(420f, 60f), CornerRadius(30f), style = pen)
                drawRoundRect(c, Offset(1420f, 30f), Size(450f, 60f), CornerRadius(30f), style = pen)
                drawRoundRect(c, Offset(46f, 143f), Size(470f, 74f), CornerRadius(37f), style = pen)
                drawRoundRect(c, Offset(46f, 235f), Size(470f, 74f), CornerRadius(37f), style = pen)
                drawRoundRect(c, Offset(1450f, 143f), Size(420f, 74f), CornerRadius(37f), style = pen)
                for (i in 0 until 8) drawRoundRect(c, Offset(80f + i * 225f, 985f), Size(212f, 83f), CornerRadius(41f), style = pen)
            }
        }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun under(name: String, hour: Float, theme: ThemeSpec = BuiltInThemes.PastelNight) {
        val bmp = Bitmap.createBitmap(1240, 1080, Bitmap.Config.ARGB_8888)
        val canvas = androidx.compose.ui.graphics.Canvas(bmp.asImageBitmap())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(1240f, 1080f)) {
            PlazaUnderPainter().draw(this, 7.3f, hour, PlazaLook.of(theme), still = false)
        }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun dusk() = shoot("dock-dusk", 20.5f, still = false)
    @Test fun night() = shoot("dock-night", 2f, still = true)
    @Test fun day() = shoot("dock-day", 13f, still = false)
    @Test fun golden() = shoot("dock-golden", 18.3f, still = true)
    @Test fun dawn() = shoot("dock-dawn", 6.5f, still = true)
    @Test fun paper() = shoot("dock-paper-dusk", 20.5f, still = false, theme = BuiltInThemes.Paper)
    @Test fun oled() = shoot("dock-oled-night", 1f, still = false, theme = BuiltInThemes.Oled)
    @Test fun clean() = shoot("dock-dusk-clean", 20.5f, still = false, chrome = false)
    @Test fun bottom() {
        under("under-dusk", 20.5f)
        under("under-day", 13f)
        under("under-night", 2f)
        under("under-golden", 18.3f)
        under("under-dawn", 6.5f)
    }
}
