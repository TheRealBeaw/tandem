package io.github.zahakj.tandem.ui

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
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

/** The Plaza's Dock (PlazaArt.kt) with a made-up crowd, at a few hours of the day. Only with `-Ptandem.shots`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1920dp-h1080dp-land-mdpi")
class DockShot {
    private val dir get() = File(System.getProperty("tandem.shots") ?: "build/shots").apply { mkdirs() }

    private fun shoot(name: String, hour: Float, still: Boolean) {
        val r = Random(4)
        val world = PlazaWorld(3L)
        val n = 9
        val owner = AvatarSpec(shape = 1, eyes = 0, hair = 9, headwear = 14, top = 5, topColor = 10, glasses = 14, theme = 5)
        world.sync(owner, List(n) { "v$it" }, List(n) { AvatarSpec.random(r) }, List(n) { it < 2 })
        world.focus("v3")
        if (still) world.arrange() else repeat(60 * 40) { world.step(1f / 60f) }
        val painter = PlazaPainter()
        painter.constellation(List(14) { "v$it" }, List(14) { Color(0xFFB8F5DC) }, "v3")
        val bmp = Bitmap.createBitmap(1920, 960, Bitmap.Config.ARGB_8888)
        val canvas = androidx.compose.ui.graphics.Canvas(bmp.asImageBitmap())
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(1920f, 960f)) {
            painter.draw(this, world, 3f, hour, PlazaLook(emptyList()), still = false, bumping = true)
        }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun dusk() = shoot("dock-dusk", 20.5f, still = false)
    @Test fun night() = shoot("dock-night", 2f, still = true)
    @Test fun day() = shoot("dock-day", 13f, still = false)
    @Test fun golden() = shoot("dock-golden", 18.3f, still = true)
    @Test fun dawn() = shoot("dock-dawn", 6.5f, still = true)
}
