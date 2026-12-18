package io.github.zahakj.tandem.ui

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.zahakj.tandem.pass.AvatarPart
import io.github.zahakj.tandem.pass.AvatarSpec
import io.github.zahakj.tandem.pass.DuoParts
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** Contact sheets of Duos: the owner's own, a random crowd, and every choice of each part. Only with `-Ptandem.shots`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1920dp-h1080dp-land-mdpi")
class DuoShot {
    private val dir get() = File(System.getProperty("tandem.shots") ?: "build/shots").apply { mkdirs() }

    private fun sheet(name: String, specs: List<Pair<String, AvatarSpec>>, cell: Int = 260, cols: Int = 6, poses: List<AvatarPose> = emptyList()) {
        val rows = (specs.size + cols - 1) / cols
        val cw = cell; val ch = (cell * 1.2f).toInt() + 30
        val bmp = Bitmap.createBitmap(cols * cw, rows * ch, Bitmap.Config.ARGB_8888)
        val canvas = androidx.compose.ui.graphics.Canvas(bmp.asImageBitmap())
        val native = canvas.nativeCanvas
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(bmp.width.toFloat(), bmp.height.toFloat())) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF1D1647), Color(0xFF4A2C78), Color(0xFF2C2560))))
        }
        val text = android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = 20f; isAntiAlias = true }
        specs.forEachIndexed { i, (label, spec) ->
            val x = (i % cols) * cw; val y = (i / cols) * ch
            native.save(); native.translate(x.toFloat(), y.toFloat())
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, canvas, Size(cw.toFloat(), cw * 1.2f)) {
                val head = avatarHeadroom(spec)
                drawAvatar(spec, poses.getOrElse(i) { AvatarPose.Rest }, shadow = true, headroom = head)
            }
            native.restore()
            native.drawText(label, x + 10f, y + ch - 10f, text)
        }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val owner = AvatarSpec(shape = 1, eyes = 0, hair = 9, headwear = 14, top = 5, topColor = 10, glasses = 14, theme = 5)

    @Test fun crowd() {
        val rnd = Random(7)
        sheet("duos-crowd", listOf("avcna" to owner, "default" to AvatarSpec()) + (1..22).map { "r$it" to AvatarSpec.random(rnd) })
        val poses = listOf(AvatarPose(wave = 1f, waveSwing = 0.6f), AvatarPose(blink = 0.5f), AvatarPose(blink = 1f), AvatarPose(walk = 1f, phase = 1.57f), AvatarPose(turn = -1f), AvatarPose(turn = 1f, lookX = 1f), AvatarPose(sit = 1f), AvatarPose(cheer = 1f), AvatarPose(squash = 1f), AvatarPose(squash = -1f))
        sheet("duos-poses", poses.map { "pose" to owner }, poses = poses)
    }

    /** A dozen icon Duos showing the finishes, bezels, Bottom shapes, decals and charms. */
    @Test fun icons() {
        val e = DuoParts.Emblem
        val b = DuoParts.Base
        val specs = listOf(
            "avcna" to owner,
            "Pip" to AvatarSpec(),
            "gloss" to AvatarSpec(shape = 0, skin = 7, topColor = 4, hair = 2, hairColor = 1, eyes = 1, mouth = 2, top = DuoParts.topFor(e.HEART, b.ROUNDED), earrings = 6, theme = 7),
            "matte" to AvatarSpec(shape = 4, skin = 12, topColor = 12, hair = 17, hairColor = 6, eyes = 2, mouth = 0, headwear = 1, top = DuoParts.topFor(e.LEAF, b.PILL), faceExtra = 6, theme = 3, glasses = 1),
            "frosted" to AvatarSpec(shape = 2, skin = 9, topColor = 9, hair = 12, hairColor = 1, eyes = 7, mouth = 1, headwear = 5, top = DuoParts.topFor(e.STAR, b.ROUNDED), glasses = 7, theme = 4),
            "metal" to AvatarSpec(shape = 5, skin = 14, topColor = 15, hair = 19, hairColor = 13, eyes = 6, mouth = 3, headwear = 3, top = DuoParts.topFor(e.BARS, b.BOXY), glasses = 13, theme = 9, beard = 1),
            "two-tone" to AvatarSpec(shape = 3, skin = 6, topColor = 6, hair = 11, hairColor = 8, eyes = 8, mouth = 4, headwear = 2, top = DuoParts.topFor(e.NOTE, b.WIDE), earrings = 2, theme = 0),
            "speckle" to AvatarSpec(shape = 0, skin = 17, topColor = 3, hair = 23, hairColor = 0, eyes = 18, mouth = 6, headwear = 4, top = DuoParts.topFor(e.WAVE, b.PILL), faceExtra = 2, theme = 6, cheeks = 2),
            "visor" to AvatarSpec(shape = 1, skin = 1, topColor = 5, hair = 22, hairColor = 3, eyes = 12, mouth = 7, glasses = 3, top = DuoParts.topFor(e.BOLT, b.WIDE), faceExtra = 7, theme = 1, earrings = 9),
            "leds" to AvatarSpec(shape = 4, skin = 3, topColor = 8, hair = 10, hairColor = 6, eyes = 0, mouth = 0, glasses = 4, top = DuoParts.topFor(e.MOON, b.ROUNDED), faceExtra = 4, theme = 5, earrings = 7, height = 0),
            "chunky" to AvatarSpec(shape = 2, skin = 10, topColor = 2, hair = 16, hairColor = 11, eyes = 3, mouth = 5, glasses = 1, headwear = 1, top = DuoParts.topFor(e.PAD, b.BOXY), faceExtra = 3, theme = 2, height = 4),
            "twin" to AvatarSpec(shape = 5, skin = 4, topColor = 0, hair = 6, hairColor = 4, eyes = 4, mouth = 2, glasses = 2, top = DuoParts.topFor(e.HEART, b.WIDE), faceExtra = 1, theme = 8, earrings = 4, build = 4),
        )
        sheet("icon-sheet", specs, cell = 300, cols = 6)
    }

    @Test fun parts() {
        val base = AvatarSpec(shape = 0, skin = 2, topColor = 10, hair = 0, headwear = 0)
        for (part in listOf(AvatarPart.Shape, AvatarPart.Eyes, AvatarPart.Mouth, AvatarPart.Brows, AvatarPart.Cheeks, AvatarPart.Hair, AvatarPart.Headwear,
            AvatarPart.Top, AvatarPart.Glasses, AvatarPart.Earrings, AvatarPart.FaceExtra, AvatarPart.Beard, AvatarPart.Nose, AvatarPart.Skin,
            AvatarPart.EyeColor, AvatarPart.Height, AvatarPart.Build)) {
            val opts = DuoParts.options(part)
            sheet("duos-part-${part.name}", opts.map { "${part.name} $it" to base.with(part, it) }, cell = 220, cols = 8)
        }
    }
}
