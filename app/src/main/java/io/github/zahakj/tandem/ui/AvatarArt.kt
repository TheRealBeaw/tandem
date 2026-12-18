package io.github.zahakj.tandem.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.pass.AvatarColors
import io.github.zahakj.tandem.pass.AvatarPart
import io.github.zahakj.tandem.pass.AvatarSpec
import io.github.zahakj.tandem.pass.DuoParts
import io.github.zahakj.tandem.pass.DuoParts.Base
import io.github.zahakj.tandem.pass.DuoParts.Bezel
import io.github.zahakj.tandem.pass.DuoParts.Charm
import io.github.zahakj.tandem.pass.DuoParts.Crest
import io.github.zahakj.tandem.pass.DuoParts.Decal
import io.github.zahakj.tandem.pass.DuoParts.Emblem
import io.github.zahakj.tandem.pass.DuoParts.Eye
import io.github.zahakj.tandem.pass.DuoParts.Finish
import io.github.zahakj.tandem.pass.DuoParts.Motion
import io.github.zahakj.tandem.pass.DuoParts.Mouth
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Duos: Tandem Pass's characters, Pip's kin. Each is Tandem's logo come alive: two rounded screens stacked and joined
 * by a hinge. The Top has a dark glass face whose eyes and mouth glow; the Bottom a belly screen showing an emblem. No
 * arms or legs: a Duo hops, bobs and tilts, and waves by opening its hinge. Soft vinyl-toy shading, no outlines: each
 * shell is lit from above, rimmed in light and caught by a highlight, in the finish its owner chose. What a character's
 * numbers mean is pass/Avatar.kt's DuoParts; everything here is drawn in code, Tandem's own.
 *
 * A Duo is drawn in its own units ([DuoRig]): the ground at 0 (the Bottom floats just above it), the Top about 230 up,
 * 1 unit about 1 px on the Plaza's front row. Callers that place characters in the people's old 100 × 120 box
 * ([drawAvatar], [avatarTop]) get the Duo scaled into it: the ground at [DUO_GROUND], [DUO_UNIT] box units to a Duo
 * unit. Glows are radial gradients, never a blur. The Plaza draws each Duo from two pictures kept per look
 * ([DuoSprites]): the Bottom, and the Top that opens and tilts on its hinge.
 */

/**
 * One moment of a character's life: eyes, glance, a wave, a squash, a cheer, a turn, a hop along and a seat, each 0 at
 * rest. Its fields can change: the Plaza keeps one pose per Duo and fills it in every frame instead of making a new one
 * (never change [Rest]).
 */
@Stable
class AvatarPose(
    /** 0 open, 1 shut. */
    var blink: Float = 0f,
    /** Where the eyes look, -1..1 each way. */
    var lookX: Float = 0f,
    var lookY: Float = 0f,
    /** 0 closed, 1 the hinge opened in a wave; [waveSwing] rocks the Top from side to side. */
    var wave: Float = 0f,
    var waveSwing: Float = 0f,
    /** Positive squashes (landing), negative stretches (a hop). */
    var squash: Float = 0f,
    /** 0..1: a wider smile and brighter cheeks, for a change in the editor or someone new on the Plaza. */
    var cheer: Float = 0f,
    /** -1..1: the Top turned towards the left or the right of the screen; 0 faces us. */
    var turn: Float = 0f,
    /** 0..1: how much bounce is in the step (0 stands still); [phase] is where in the hop it is, in radians. */
    var walk: Float = 0f,
    var phase: Float = 0f,
    /** 0..1: settled down (on a bench). */
    var sit: Float = 0f,
    /** Seconds on a running clock, for a moving belly emblem (0 holds it still). */
    var t: Float = 0f,
) {
    companion object { val Rest = AvatarPose() }
}

internal fun Color.deep(f: Float) = lerp(this, Color(0xFF231C2E), f)
internal fun Color.light(f: Float) = lerp(this, Color.White, f)

/** The mockups' two mixes: towards white, and towards the deep ink of the night. */
private val Ink = Color(0xFF1A1035)
private fun Color.lite(t: Float) = lerp(this, Color.White, t)
private fun Color.dark(t: Float) = lerp(this, Ink, t)

private val Pupil = Color(0xFF0B0A12)
private val Blush = Color(0xFFFFB4A2)
private val Gold = Color(0xFFFFE49A)
private val Pink = Color(0xFFFF9DB0)
private val Mint = Color(0xFF8EECC8)
private val Sky = Color(0xFF8FD3FF)
private val Lilac = Color(0xFFB8A8FF)
private val Snow = Color(0xFFF6F3FF)

/** A character's own colour (its card's frame, its hinge, bezel light and decals). */
fun avatarTheme(spec: AvatarSpec): Color = Color(AvatarColors.theme[spec.theme.coerceIn(0, AvatarColors.theme.size - 1)])

/** A Duo's Top and Bottom shell colours. */
fun duoTop(spec: AvatarSpec): Color = Color(AvatarColors.shell[spec[AvatarPart.Skin]])
fun duoBottom(spec: AvatarSpec): Color = Color(AvatarColors.shell[spec[AvatarPart.TopColor]])

/** Box units (the people's old 100 × 120 box) to one Duo unit, and where the ground is in the box. */
const val DUO_UNIT = 0.44f
const val DUO_GROUND = 118f

/**
 * Draws [spec] in this scope, standing on its bottom edge and centred, as large as fits a 5:6 box. [shadow] draws the
 * soft spot it floats over. [box] is the room it has, from the scope's origin (the whole scope by default). [headroom]
 * is room kept above the character, in box units, for a tall crest ([avatarHeadroom]).
 */
fun DrawScope.drawAvatar(spec: AvatarSpec, pose: AvatarPose = AvatarPose.Rest, shadow: Boolean = true, box: Size = size, headroom: Float = 0f) {
    val u = min(box.width / 100f, box.height / (120f + headroom))
    val ox = (box.width - 100f * u) / 2f
    val oy = box.height - 120f * u
    val s = u * DUO_UNIT
    withTransform({
        translate(ox + 50f * u, oy + DUO_GROUND * u)
        scale(s, s, Offset.Zero)
    }) { drawDuo(DuoRig.of(spec), pose, shadow) }
}

/**
 * Draws [spec] at the Duo's own scale: its ground at the scope's origin, [px] pixels to a Duo unit. For the Plaza's
 * crowd and the bottom screen's stages, which place Duos themselves.
 */
fun DrawScope.drawDuoAt(spec: AvatarSpec, x: Float, y: Float, px: Float, pose: AvatarPose = AvatarPose.Rest, shadow: Boolean = false) {
    withTransform({ translate(x, y); scale(px, px, Offset.Zero) }) { drawDuo(DuoRig.of(spec), pose, shadow) }
}

/**
 * A portrait of [spec] filling this scope (a round frame): the Top with its crest, down to the top of the belly
 * screen. [zoom] above 1 comes closer.
 */
fun DrawScope.drawDuoBust(spec: AvatarSpec, zoom: Float = 1f, dy: Float = 0f) {
    val r = DuoRig.of(spec)
    val z = r.sz
    val top = max(r.top, (r.ht - 30f) * z)
    val bottom = (r.bt + 30f) * z
    val half = (max(r.w, r.bw) / 2f + 16f) * z
    val px = min(size.width / (half * 2f), size.height / (bottom - top)) * zoom
    val cx = size.width / 2f
    val cy = size.height / 2f - ((top + bottom) / 2f) * px + dy * size.height
    withTransform({ translate(cx, cy); scale(px, px, Offset.Zero) }) { drawDuo(r, AvatarPose.Rest, shadow = false) }
}

/** How high [spec] reaches in the 100 × 120 box (a Duo's Top is about 20; a tall crest goes above 0). */
fun avatarTop(spec: AvatarSpec): Float = DUO_GROUND + DuoRig.of(spec).top * DUO_UNIT

/** The room to leave above the 100 × 120 box so all of [spec] shows (0 for most). */
fun avatarHeadroom(spec: AvatarSpec): Float = max(0f, 1.5f - avatarTop(spec))

// --- The rig: a Duo's measures, colours and shapes, worked out once per look ---------------------------------------

/**
 * A Duo's measures (in its own units before [sz], the ground at 0, up is negative), colours and the brushes and shapes
 * that don't change with its pose. Made once per look and kept ([of]), so a frame makes nothing new. Main thread only.
 * [top] and [reach] are in drawn units (after [sz]).
 */
internal class DuoRig private constructor(val spec: AvatarSpec) {
    val shape = DuoParts.art(spec, AvatarPart.Shape)
    val base = DuoParts.baseOf(spec[AvatarPart.Top])
    val finish = DuoParts.art(spec, AvatarPart.Headwear)
    val bezel = DuoParts.art(spec, AvatarPart.Glasses)
    val decal = spec[AvatarPart.FaceExtra]
    val motion = spec[AvatarPart.Beard]
    /** The Duo's size: 0.88 to 1.12 of the classic. */
    val sz = 0.88f + 0.06f * spec[AvatarPart.Height]

    // The Top.
    val w: Float
    val h: Float
    val r: Float
    val ht: Float
    val x0: Float
    // The Bottom: its width, height and corner, and its top edge; [yb] is its foot, just off the ground.
    val bw: Float
    val bh: Float
    val br: Float
    val bt: Float
    val yb = -6f
    /** The hinge's top edge; the Top's foot sits on it and turns about it. */
    val hb: Float

    val c1 = duoTop(spec)
    val c2 = duoBottom(spec)
    val accent = avatarTheme(spec)
    val crestC = Color(AvatarColors.crest[spec[AvatarPart.HairColor]])
    val glowC = Color(AvatarColors.glow[spec[AvatarPart.EyeColor]])

    val crest = DuoParts.art(spec, AvatarPart.Hair)
    val charm = DuoParts.art(spec, AvatarPart.Earrings)
    val emblem = DuoParts.emblemOf(spec[AvatarPart.Top])
    val eyes = spec[AvatarPart.Eyes]
    val mouth = spec[AvatarPart.Mouth]
    val brows = spec[AvatarPart.Brows]
    val cheeks = spec[AvatarPart.Cheeks]
    val hinge = spec[AvatarPart.Nose]

    // The glass and the face on it.
    val gx: Float
    val gy: Float
    val gw: Float
    val gh: Float
    val gr: Float
    val fy: Float
    val k: Float
    val gap: Float
    // The belly screen.
    val px: Float
    val py: Float
    val pw: Float
    val ph: Float
    val pr: Float

    /** The highest point (the crest), and how far out to the side anything reaches (wings, a charm), drawn units. */
    val top: Float
    val reach: Float

    // Brushes.
    val headBrush: Brush
    val bodyBrush: Brush
    val capBrush: Brush
    val footBrush: Brush
    val hingeBrush: Brush
    val glassBrush: Brush
    val padBrush: Brush
    val crestBrush: Brush
    val glowDot: Brush

    // Shapes.
    val headPath = Path()
    val bodyPath = Path()
    val glassPath = Path()
    val padPath = Path()

    /** A speckled finish's confetti: x and y as fractions of the shell, a radius, a colour (0 crest, 1 card, 2 white). */
    val speckles = FloatArray(4 * 16)

    init {
        val d = when (shape) {
            DuoParts.ROUND -> floatArrayOf(150f, 122f, 58f)
            DuoParts.TALL -> floatArrayOf(136f, 134f, 44f)
            DuoParts.SQUAT -> floatArrayOf(178f, 98f, 38f)
            DuoParts.SOFT -> floatArrayOf(158f, 116f, 50f)
            DuoParts.BOXY -> floatArrayOf(166f, 110f, 20f)
            else -> floatArrayOf(170f, 106f, 36f)
        }
        w = d[0]; h = d[1]; r = d[2]
        val b = when (base) {
            Base.WIDE -> floatArrayOf(160f, 80f, 30f)
            Base.PILL -> floatArrayOf(118f, 96f, 46f)
            Base.BOXY -> floatArrayOf(144f, 88f, 14f)
            else -> floatArrayOf(136f, 90f, 32f)
        }
        bw = b[0]; bh = b[1] + (spec[AvatarPart.Build] - 2) * 8f; br = min(b[2], bh / 2f)
        bt = yb - bh
        hb = bt - 10f
        ht = hb - h
        x0 = -w / 2f
        // The bezel: how far in the glass sits (sides, top, foot).
        val inset = when (bezel) {
            Bezel.SLIM -> floatArrayOf(11f, 11f, 12f)
            Bezel.CHUNKY -> floatArrayOf(19f, 18f, 19f)
            Bezel.TWIN -> floatArrayOf(16f, 15f, 16f)
            Bezel.VISOR -> floatArrayOf(6f, 22f, 24f)
            Bezel.LEDS -> floatArrayOf(14f, 13f, 24f)
            else -> floatArrayOf(14f, 13f, 15f)
        }
        gx = x0 + inset[0]; gy = ht + inset[1]; gw = w - inset[0] * 2f; gh = h - inset[1] - inset[2]
        gr = min(gh / 2f, max(12f, r - inset[0] + 1f))
        fy = gy + gh * 0.47f
        k = min(1.12f, gh / 76f) * (0.8f + 0.1f * spec[AvatarPart.EyeSize])
        gap = min(30f, gw * 0.235f) * (0.84f + 0.08f * spec[AvatarPart.EyeGap])
        headPath.addRoundRect(RoundRect(x0, ht, -x0, ht + h, CornerRadius(r)))
        bodyPath.addRoundRect(RoundRect(-bw / 2f, bt, bw / 2f, yb, CornerRadius(br)))
        glassPath.addRoundRect(RoundRect(gx, gy, gx + gw, gy + gh, CornerRadius(gr)))
        val pi = if (base == Base.PILL) 18f else 14f
        pw = bw - pi * 2f; ph = bh - 28f; px = -pw / 2f; py = bt + 14f
        pr = min(ph / 2f, max(10f, br - pi + 2f))
        padPath.addRoundRect(RoundRect(px, py, px + pw, py + ph, CornerRadius(pr)))
        headBrush = fill(c1, x0, ht, w, h)
        bodyBrush = fill(c2, -bw / 2f, bt, bw, bh)
        capBrush = grad(crestC, ht, ht + h * 0.34f, 0.25f, 0.05f)
        footBrush = grad(crestC, yb - bh * 0.34f, yb, 0.05f, 0.25f)
        hingeBrush = grad(accent, hb - 5f, hb + 15f, 0.15f, 0.3f)
        glassBrush = Brush.verticalGradient(listOf(Color(0xFF1E1B36), Color(0xFF08070E)), gy, gy + gh)
        padBrush = Brush.verticalGradient(listOf(Color(0xFF1B1930), Color(0xFF0B0A12)), py, py + ph)
        crestBrush = grad(crestC, ht - 60f, ht + 30f)
        glowDot = Brush.radialGradient(0f to glowC.copy(alpha = 0.34f), 0.55f to glowC.copy(alpha = 0.12f), 1f to glowC.copy(alpha = 0f), center = Offset.Zero, radius = 1f)
        val rnd = java.util.Random(spec.hashCode().toLong())
        for (i in 0 until 16) {
            speckles[i * 4] = 0.08f + rnd.nextFloat() * 0.84f
            speckles[i * 4 + 1] = 0.08f + rnd.nextFloat() * 0.84f
            speckles[i * 4 + 2] = 1.8f + rnd.nextFloat() * 2.2f
            speckles[i * 4 + 3] = (i % 3).toFloat()
        }
        var t = ht - 6f
        if (crest != Crest.NONE) t = min(t, ht - CREST_RISE.getOrElse(crest) { 30f })
        top = t * sz
        var re = max(w, bw) / 2f + 10f
        if (crest == Crest.WINGS) re = max(re, w / 2f + 40f)
        if (charm != Charm.NONE) re = max(re, bw / 2f + 40f)
        reach = re * sz
    }

    /** The shell's fill in this Duo's finish. */
    private fun fill(c: Color, x: Float, y: Float, w: Float, h: Float): Brush = when (finish) {
        Finish.MATTE -> grad(c, y, y + h, 0.1f, 0.14f)
        Finish.FROSTED -> Brush.verticalGradient(0f to c.lite(0.65f).copy(alpha = 0.78f), 0.5f to c.lite(0.4f).copy(alpha = 0.5f), 1f to c.copy(alpha = 0.62f), startY = y, endY = y + h)
        Finish.METAL -> Brush.linearGradient(
            0f to c.lite(0.55f), 0.3f to c.dark(0.12f), 0.52f to c.lite(0.35f), 0.75f to c.dark(0.3f), 1f to c.lite(0.05f),
            start = Offset(x, y), end = Offset(x + w * 0.7f, y + h),
        )
        else -> grad(c, y, y + h)
    }

    companion object {
        private val kept = LinkedHashMap<AvatarSpec, DuoRig>(32, 0.75f, true)

        fun of(spec: AvatarSpec): DuoRig = kept[spec] ?: DuoRig(spec).also {
            if (kept.size > 96) kept.remove(kept.keys.first())
            kept[spec] = it
        }

        /** How far above the Top's top edge each crest reaches. */
        private val CREST_RISE = FloatArray(Crest.COUNT).also {
            it[Crest.TUFT] = 32f; it[Crest.ANTENNA] = 42f; it[Crest.MOP] = 22f; it[Crest.SWOOP] = 31f; it[Crest.LEAF] = 44f; it[Crest.BUNS] = 22f
            it[Crest.FLUFF] = 34f; it[Crest.SPIKES] = 44f; it[Crest.TWIN] = 36f; it[Crest.BUNNY] = 70f; it[Crest.CAT] = 30f; it[Crest.STAR] = 48f
            it[Crest.BOW] = 12f; it[Crest.FIN] = 40f; it[Crest.FLAME] = 56f; it[Crest.SPRING] = 46f; it[Crest.SPROUT] = 38f; it[Crest.HORNS] = 30f
            it[Crest.DISH] = 44f; it[Crest.BEAR] = 18f; it[Crest.WINGS] = 10f; it[Crest.PROPELLER] = 34f; it[Crest.FLOWER] = 18f
        }

        /** The mockups' shell gradient: lit above, the colour itself in the middle, deepened below. */
        fun grad(c: Color, y0: Float, y1: Float, a: Float = 0.22f, b: Float = 0.24f): Brush =
            Brush.verticalGradient(0f to c.lite(a), 0.5f to c, 1f to c.dark(b), startY = y0, endY = y1)
    }
}

// --- Drawing ---------------------------------------------------------------------------------------------------------

/** Kept pens and a scratch path (main thread only), so a frame makes nothing new. */
private object Pens {
    private val made = arrayOfNulls<Stroke>(256)
    fun of(w: Float): Stroke {
        val i = (w * 10f).roundToInt().coerceIn(1, 255)
        return made[i] ?: Stroke(i / 10f, cap = StrokeCap.Round, join = StrokeJoin.Round).also { made[i] = it }
    }
    val path = Path()
    val path2 = Path()
}

private fun DrawScope.oval(c: Color, cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float = 1f) = drawOval(c, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), alpha)
private fun DrawScope.oval(b: Brush, cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float = 1f) = drawOval(b, Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), alpha)
private fun DrawScope.rrect(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float, alpha: Float = 1f) = drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r), alpha = alpha)
private fun DrawScope.rrect(b: Brush, x: Float, y: Float, w: Float, h: Float, r: Float, alpha: Float = 1f) = drawRoundRect(b, Offset(x, y), Size(w, h), CornerRadius(r), alpha = alpha)
private fun DrawScope.rline(c: Color, x: Float, y: Float, w: Float, h: Float, r: Float, pen: Float, alpha: Float = 1f) =
    drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r), alpha = alpha, style = Pens.of(pen))

/** A soft glow of [b] (a radial brush at the origin, radius 1) round [x], [y]. */
private fun DrawScope.glow(b: Brush, x: Float, y: Float, rx: Float, ry: Float = rx) {
    withTransform({ translate(x, y); scale(rx, ry, Offset.Zero) }) { drawCircle(b, 1f, Offset.Zero) }
}

/** Radial glows in the few colours a Duo's lights come in, made once each. */
private object Glows {
    private val made = HashMap<Color, Brush>()
    fun of(c: Color): Brush = made.getOrPut(c) {
        Brush.radialGradient(0f to c.copy(alpha = 0.5f), 0.45f to c.copy(alpha = 0.16f), 1f to c.copy(alpha = 0f), center = Offset.Zero, radius = 1f)
    }
}

private fun Path.star(cx: Float, cy: Float, outer: Float, inner: Float, n: Int = 5, rot: Float = -90f) {
    for (i in 0 until n * 2) {
        val a = (rot + i * 180f / n) * PI.toFloat() / 180f
        val q = if (i % 2 == 1) inner else outer
        val x = cx + q * cos(a)
        val y = cy + q * sin(a)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private fun Path.heart(cx: Float, cy: Float, s: Float) {
    moveTo(cx, cy + s * 0.9f)
    cubicTo(cx - s * 1.6f, cy - s * 0.2f, cx - s * 0.7f, cy - s * 1.3f, cx, cy - s * 0.4f)
    cubicTo(cx + s * 0.7f, cy - s * 1.3f, cx + s * 1.6f, cy - s * 0.2f, cx, cy + s * 0.9f)
    close()
}

private fun Path.bolt(cx: Float, cy: Float, s: Float) {
    moveTo(cx + 0.25f * s, cy - s); lineTo(cx - 0.62f * s, cy + 0.12f * s); lineTo(cx, cy + 0.12f * s); lineTo(cx - 0.25f * s, cy + s)
    lineTo(cx + 0.68f * s, cy - 0.25f * s); lineTo(cx + 0.06f * s, cy - 0.25f * s); close()
}

private inline fun DrawScope.shape(fill: Color, alpha: Float = 1f, build: Path.() -> Unit) {
    val p = Pens.path
    p.reset(); p.build(); drawPath(p, fill, alpha)
}

private inline fun DrawScope.shape(fill: Brush, alpha: Float = 1f, build: Path.() -> Unit) {
    val p = Pens.path
    p.reset(); p.build(); drawPath(p, fill, alpha)
}

private inline fun DrawScope.line(c: Color, w: Float, alpha: Float = 1f, build: Path.() -> Unit) {
    val p = Pens.path
    p.reset(); p.build(); drawPath(p, c, alpha, Pens.of(w))
}

/** A die-cut sticker: [build]'s shape with a white margin round it, then in [fill]. */
private inline fun DrawScope.sticker(fill: Color, margin: Float = 3.2f, build: Path.() -> Unit) {
    val p = Pens.path
    p.reset(); p.build()
    drawPath(p, Color.Black, 0.12f, Pens.of(margin * 2f + 1.6f))
    drawPath(p, Snow, 1f, Pens.of(margin * 2f))
    drawPath(p, fill)
}

private val SIDES = floatArrayOf(-1f, 1f)

/** How far the hinge is open (units) and how far the Top leans (degrees) in [pose]. */
private fun openOf(pose: AvatarPose) = 11f * pose.wave.coerceIn(0f, 1f) + 5f * pose.cheer.coerceIn(0f, 1f)
private fun leanOf(pose: AvatarPose) = pose.turn * 5f + pose.wave.coerceIn(0f, 1f) * pose.waveSwing * 9f

/**
 * Draws a Duo at the origin (the ground under it), in its own units: the hop of its step, its squash, its seat, then
 * the Bottom and the Top on its hinge.
 */
internal fun DrawScope.drawDuo(r: DuoRig, pose: AvatarPose, shadow: Boolean) {
    if (shadow) {
        withTransform({ translate(0f, 2f); scale(r.bw * 0.46f * r.sz, 10f * r.sz, Offset.Zero) }) { drawCircle(ShadowBrush, 1f, Offset.Zero) }
    }
    carried(r, pose) {
        withTransform({ scale(r.sz, r.sz, Offset.Zero) }) {
            duoBottom(r, pose)
            val open = openOf(pose)
            val lean = leanOf(pose)
            withTransform({
                if (open != 0f) translate(0f, -open)
                if (lean != 0f) rotate(lean, Offset(0f, r.hb))
            }) { duoTop(r, pose) }
        }
    }
}

/** The hop along, the squash and the seat that move a whole Duo. */
private inline fun DrawScope.carried(r: DuoRig, pose: AvatarPose, crossinline draw: DrawScope.() -> Unit) {
    val step = abs(sin(pose.phase))
    val hop = pose.walk * step * 9f * r.sz
    val sq = (pose.squash + pose.walk * (0.3f - step) * 0.8f).coerceIn(-1f, 1f)
    val sit = pose.sit.coerceIn(0f, 1f)
    val lean = pose.walk * sin(pose.phase) * 4f
    withTransform({
        if (sit > 0f) translate(0f, 5f * sit)
        if (hop != 0f) translate(0f, -hop)
        scale(1f + 0.07f * sq + 0.03f * sit, 1f - 0.07f * sq - 0.05f * sit, Offset.Zero)
        if (lean != 0f) rotate(lean, Offset(0f, r.yb * r.sz))
    }) { draw() }
}

/**
 * [drawDuo] from [sprite] (a [DuoSprites] pair of pictures): the same hop, squash and seat, the Top's picture opened
 * and leaned on its hinge live.
 */
internal fun DrawScope.drawDuoSprite(r: DuoRig, pose: AvatarPose, sprite: DuoSprites.Sprite, alpha: Float = 1f, filter: androidx.compose.ui.graphics.ColorFilter? = null) {
    carried(r, pose) {
        val k = 1f / sprite.px
        val open = openOf(pose) * r.sz
        val lean = leanOf(pose)
        withTransform({ scale(k, k, Offset.Zero) }) {
            picture(sprite.bottom, sprite.left, sprite.bottomTop, sprite.px, alpha, filter)
            withTransform({
                if (open != 0f) translate(0f, -open * sprite.px)
                if (lean != 0f) rotate(lean, Offset(0f, r.hb * r.sz * sprite.px))
            }) { picture(sprite.top, sprite.left, sprite.topTop, sprite.px, alpha, filter) }
        }
    }
}

private fun DrawScope.picture(img: ImageBitmap, left: Float, top: Float, px: Float, alpha: Float, filter: androidx.compose.ui.graphics.ColorFilter? = null) {
    drawImage(
        img, IntOffset.Zero, IntSize(img.width, img.height),
        IntOffset((left * px).roundToInt(), (top * px).roundToInt()), IntSize(img.width, img.height),
        alpha = alpha, colorFilter = filter, filterQuality = FilterQuality.Low,
    )
}

private val ShadowBrush = Brush.radialGradient(0f to Color(0xFF05040A).copy(alpha = 0.42f), 0.6f to Color(0xFF05040A).copy(alpha = 0.2f), 1f to Color.Transparent, center = Offset.Zero, radius = 1f)

// --- Shells ----------------------------------------------------------------------------------------------------------

/**
 * One shell ([path], the rounded rect at [x], [y], [w] × [h] with corner [rad]) in the Duo's finish: the fill, what the
 * finish adds (a second tone, confetti, the works seen through frosting, a sheen), then vinyl's light: a rim, a soft
 * highlight on the shoulder and a glint.
 */
private fun DrawScope.shell(r: DuoRig, path: Path, fill: Brush, x: Float, y: Float, w: Float, h: Float, rad: Float, c: Color, upper: Boolean) {
    drawPath(path, fill)
    when (r.finish) {
        Finish.TWO_TONE -> clipPath(path) {
            if (upper) {
                drawRect(r.capBrush, Offset(x, y), Size(w, h * 0.34f))
                drawRect(Color.White, Offset(x, y + h * 0.34f - 1.2f), Size(w, 2.4f), alpha = 0.45f)
            } else {
                drawRect(r.footBrush, Offset(x, y + h * 0.66f), Size(w, h * 0.34f))
                drawRect(Color.White, Offset(x, y + h * 0.66f - 1.2f), Size(w, 2.4f), alpha = 0.45f)
            }
        }
        Finish.SPECKLE -> clipPath(path) {
            val sp = r.speckles
            for (i in 0 until 16) {
                val col = when (sp[i * 4 + 3].toInt()) { 0 -> r.crestC; 1 -> r.accent; else -> Snow }
                drawCircle(col, sp[i * 4 + 2], Offset(x + sp[i * 4] * w, y + sp[i * 4 + 1] * h), alpha = 0.9f)
            }
        }
        Finish.FROSTED -> clipPath(path) {
            // The works inside, softly seen: a board, a chip and its traces.
            val ink = c.dark(0.45f)
            rrect(ink, x + w * 0.1f, y + h * 0.12f, w * 0.8f, h * 0.76f, 10f, 0.22f)
            rrect(Gold, x + w * 0.8f, y + h * 0.08f, w * 0.1f, h * 0.1f, 2f, 0.55f)
            line(ink, 2.2f, 0.45f) {
                moveTo(x + w * 0.2f, y + h * 0.72f); lineTo(x + w * 0.42f, y + h * 0.72f); lineTo(x + w * 0.5f, y + h * 0.6f); lineTo(x + w * 0.66f, y + h * 0.6f)
                moveTo(x + w * 0.26f, y + h * 0.3f); lineTo(x + w * 0.26f, y + h * 0.5f); lineTo(x + w * 0.36f, y + h * 0.56f)
            }
            rline(Color.White, x + 3f, y + 3f, w - 6f, h - 6f, max(2f, rad - 3f), 3.4f, 0.5f)
        }
        Finish.METAL -> clipPath(path) {
            drawRect(Color.White, Offset(x, y + h * 0.2f), Size(w, h * 0.06f), alpha = 0.22f)
            for (i in 1 until 9) drawRect(Color.White, Offset(x, y + h * i / 9f), Size(w, 0.8f), alpha = 0.05f)
        }
    }
    // The light: a rim, the shoulder's soft highlight and a glint, all but gone on matte.
    val matte = r.finish == Finish.MATTE
    rline(Color.White, x + 0.8f, y + 0.8f, w - 1.6f, h - 1.6f, max(1f, rad - 0.8f), 1.6f, if (matte) 0.12f else 0.28f)
    if (!matte) {
        line(Color.White, 5f, if (r.finish == Finish.METAL) 0.7f else 0.5f) {
            moveTo(x + max(rad * 0.6f, 14f), y + 7f); quadraticTo(x + 8f, y + 9f, x + 7f, y + max(rad * 0.85f, 18f))
        }
        oval(Color.White, x + w * 0.78f, y + 8f, w * 0.06f, 2.6f, 0.35f)
    } else {
        line(Color.White, 6f, 0.14f) { moveTo(x + max(rad * 0.6f, 14f), y + 7f); quadraticTo(x + 8f, y + 9f, x + 7f, y + max(rad * 0.85f, 18f)) }
    }
}

// --- The Bottom ------------------------------------------------------------------------------------------------------

/** The Bottom: its shell, its decal, the belly screen and emblem, the hinge on top and a charm hanging from it. */
internal fun DrawScope.duoBottom(r: DuoRig, pose: AvatarPose) {
    val bw = r.bw
    val bt = r.bt
    if (r.charm != Charm.NONE) charmCord(r, pose)
    shell(r, r.bodyPath, r.bodyBrush, -bw / 2f, bt, bw, r.bh, r.br, r.c2, upper = false)
    if (r.decal == Decal.STRIPES) clipPath(r.bodyPath) {
        for (i in 0 until 2) shape(r.accent, 0.85f) {
            val x = bw / 2f - 30f + i * 12f
            moveTo(x, bt); lineTo(x + 7f, bt); lineTo(x + 19f, r.yb); lineTo(x + 12f, r.yb); close()
        }
    }
    // Its belly screen and emblem.
    drawPath(r.padPath, r.padBrush)
    rline(Color.White, r.px + 0.7f, r.py + 0.7f, r.pw - 1.4f, r.ph - 1.4f, r.pr - 0.7f, 1.4f, 0.1f)
    clipPath(r.padPath) { belly(r, pose.t) }
    when (r.decal) {
        Decal.HEART -> { val x = -bw / 2f + 18f; val y = r.yb - 17f; sticker(Pink) { heart(x, y, 10f) } }
        Decal.BOLT -> { val x = -bw / 2f + 18f; val y = r.yb - 19f; sticker(Gold) { bolt(x, y, 13f) } }
    }
    hinge(r)
    if (r.charm != Charm.NONE) charm(r, pose)
}

private val EmblemColors = arrayOf(Lilac, Pink, Gold, Gold, Gold, Mint, Sky, Mint, Mint)

/** The belly screen's emblem, moving as its owner chose ([t] in seconds; 0 holds it where it rests). */
private fun DrawScope.belly(r: DuoRig, t: Float) {
    val es = min(1f, min(r.pw / 64f, r.ph / 42f))
    val cy = r.py + r.ph / 2f
    var dx = 0f
    var s = es
    when (r.motion) {
        Motion.PULSE -> s = es * (1f + 0.1f * sin(t * 4f))
        Motion.BLINK -> if (t % 1.6f > 1.38f) return
        Motion.SCROLL -> { val span = r.pw + 60f; dx = -(((t * 30f + span / 2f) % span) - span / 2f) }
    }
    withTransform({ translate(dx, cy); scale(s, s, Offset.Zero) }) { emblem(r) }
    if (r.motion == Motion.SHINE) {
        val f = ((t * 0.55f) % 1.6f) - 0.3f
        val x = r.px + f * r.pw
        shape(Color.White, 0.16f) { moveTo(x, r.py); lineTo(x + 16f, r.py); lineTo(x - 4f, r.py + r.ph); lineTo(x - 20f, r.py + r.ph); close() }
    }
}

private fun DrawScope.emblem(r: DuoRig) {
    val e = r.emblem
    val a = r.accent
    val c = if (e == Emblem.PAD) a else EmblemColors[e]
    glow(Glows.of(c), 0f, 0f, 30f, 22f)
    when (e) {
        Emblem.PAD -> {
            rrect(a, -22f, -3.6f, 19f, 7.2f, 2.4f)
            rrect(a, -16.1f, -9.5f, 7.2f, 19f, 2.4f)
            drawCircle(Color(0xFFFFB4A2), 5f, Offset(11f, -4f))
            drawCircle(Gold, 5f, Offset(20.5f, 4f))
        }
        Emblem.HEART -> shape(Pink) { heart(0f, -1f, 11f) }
        Emblem.STAR -> { shape(Gold) { star(0f, 1f, 14f, 6.4f) }; line(Gold, 3f) { star(0f, 1f, 14f, 6.4f) } }
        Emblem.BOLT -> {
            shape(Gold) { moveTo(4f, -16f); lineTo(-10f, 2f); lineTo(0f, 2f); lineTo(-4f, 16f); lineTo(11f, -4f); lineTo(1f, -4f); close() }
            line(Gold, 2.5f) { moveTo(4f, -16f); lineTo(-10f, 2f); lineTo(0f, 2f); lineTo(-4f, 16f); lineTo(11f, -4f); lineTo(1f, -4f); close() }
        }
        Emblem.BARS -> {
            val hs = floatArrayOf(10f, 18f, 13f, 22f, 8f)
            val cs = arrayOf(a, Mint, Gold, Color(0xFFFFB4A2), Sky)
            for (i in 0 until 5) rrect(cs[i], -22f + i * 9.6f, 10f - hs[i], 6f, hs[i], 3f)
        }
        Emblem.MOON -> {
            shape(Gold) { moveTo(5f, -14f); arcTo(androidx.compose.ui.geometry.Rect(-17f, -14f, 11f, 14f), -78f, -250f, false); quadraticTo(-2f, 2f, 5f, -14f); close() }
            drawCircle(Color.White, 2f, Offset(-13f, -8f))
        }
        Emblem.LEAF -> {
            shape(Mint) { moveTo(-12f, 11f); quadraticTo(-14f, -12f, 13f, -13f); quadraticTo(14f, 12f, -12f, 11f); close() }
            line(Color(0xFF0B0A12), 2.4f, 0.45f) { moveTo(-10f, 9f); lineTo(7f, -7f) }
        }
        Emblem.NOTE -> {
            line(Sky, 4f) { moveTo(-5f, 8f); lineTo(-5f, -12f); lineTo(12f, -15f); lineTo(12f, 4f) }
            oval(Sky, -9.5f, 8.5f, 6f, 4.6f)
            oval(Sky, 7.5f, 4.5f, 6f, 4.6f)
        }
        else -> line(Mint, 4.5f) {
            moveTo(-22f, 0f)
            for (i in 0 until 4) { relativeQuadraticTo(2.75f, if (i % 2 == 0) -14f else 14f, 5.5f, 0f); relativeQuadraticTo(2.75f, if (i % 2 == 0) 14f else -14f, 5.5f, 0f) }
        }
    }
}

// --- The hinge and its charm -----------------------------------------------------------------------------------------

private fun DrawScope.hinge(r: DuoRig) {
    val y = r.hb - 5f
    val a = r.accent
    // The soft shade it casts on the Bottom.
    oval(Color.Black, 0f, r.bt + 3f, 34f, 5f, 0.12f)
    when (r.hinge) {
        1 -> { rrect(r.hingeBrush, -25f, y - 1f, 50f, 10f, 5f); rrect(r.hingeBrush, -25f, y + 11f, 50f, 10f, 5f) }
        4 -> for (i in 0 until 4) {
            oval(a.dark(0.25f), 0f, y + 3f + i * 5f, 22f, 4.6f)
            oval(a.lite(0.1f), 0f, y + 2f + i * 5f, 21f, 3.6f)
        }
        5 -> {
            rrect(a.dark(0.2f), -18f, y, 36f, 20f, 8f)
            drawCircle(DuoRig.grad(a, y - 4f, y + 24f, 0.3f, 0.2f), 13f, Offset(0f, y + 10f))
            drawCircle(Color.White.copy(alpha = 0.45f), 3.4f, Offset(-4f, y + 5f))
        }
        6 -> rrect(r.hingeBrush, -14f, y, 28f, 20f, 8f)
        else -> rrect(r.hingeBrush, -26f, y, 52f, 20f, 9f)
    }
    when (r.hinge) {
        2 -> for (sx in SIDES) {
            drawCircle(a.dark(0.35f), 4.2f, Offset(sx * 16f, y + 10f))
            drawCircle(a.lite(0.5f), 1.6f, Offset(sx * 16f - 1f, y + 9f))
        }
        3 -> for (i in -1..1) rrect(a.dark(0.22f), i * 13f - 2.5f, y + 2f, 5f, 16f, 2.5f)
        7 -> {
            glow(Glows.of(Snow), 0f, y + 10f, 14f)
            shape(Snow) { moveTo(0f, y + 2f); lineTo(7f, y + 10f); lineTo(0f, y + 18f); lineTo(-7f, y + 10f); close() }
            shape(Color.White, 0.8f) { moveTo(0f, y + 4f); lineTo(3.5f, y + 9f); lineTo(0f, y + 9f); close() }
        }
    }
    // A soft line of light along its top.
    if (r.hinge != 4 && r.hinge != 5) line(Color.White, 2f, 0.28f) { moveTo(-16f, y + 3.5f); lineTo(12f, y + 3.5f) }
}

/** Where the charm's cord leaves the Bottom's shoulder, and where the charm hangs (swinging a little with [pose]). */
private fun charmAt(r: DuoRig, pose: AvatarPose, out: FloatArray) {
    val ax = r.bw / 2f - min(10f, r.br * 0.4f)
    val ay = r.bt + 4f
    val sway = (pose.wave * pose.waveSwing * 0.5f + pose.walk * sin(pose.phase) * 0.35f - pose.turn * 0.15f).coerceIn(-0.8f, 0.8f)
    val len = 36f
    out[0] = ax; out[1] = ay
    out[2] = ax + 16f + sin(sway) * len * 0.5f
    out[3] = ay + len * cos(sway * 0.5f)
}

private val CharmPts = FloatArray(4)

private fun DrawScope.charmCord(r: DuoRig, pose: AvatarPose) {
    charmAt(r, pose, CharmPts)
    val ax = CharmPts[0]; val ay = CharmPts[1]
    val cx = CharmPts[2]; val cy = CharmPts[3]
    line(r.accent.dark(0.15f), 2.8f) { moveTo(ax, ay); quadraticTo(ax + 16f, ay - 2f, cx, cy - 11f) }
}

private fun DrawScope.charm(r: DuoRig, pose: AvatarPose) {
    charmAt(r, pose, CharmPts)
    val ax = CharmPts[0]; val ay = CharmPts[1]
    // The little loop it's tied to on the shoulder.
    drawCircle(r.accent.dark(0.15f), 4f, Offset(ax, ay), style = Pens.of(2.6f))
    withTransform({ translate(CharmPts[2], CharmPts[3]); scale(1.5f, 1.5f, Offset.Zero) }) { charmItself(r) }
}

private fun DrawScope.charmItself(r: DuoRig) {
    val x = 0f
    val y = 0f
    when (r.charm) {
        Charm.BELL -> {
            shape(DuoRig.grad(Gold, y - 8f, y + 8f)) { moveTo(x - 8f, y + 6f); quadraticTo(x - 7f, y - 9f, x, y - 9f); quadraticTo(x + 7f, y - 9f, x + 8f, y + 6f); close() }
            drawCircle(Gold.dark(0.3f), 2.4f, Offset(x, y + 7f))
            drawCircle(Color.White, 1.8f, Offset(x - 3f, y - 4f), alpha = 0.7f)
        }
        Charm.LANTERN -> {
            glow(Glows.of(r.crestC), x, y, 16f)
            rrect(r.accent.dark(0.3f), x - 4f, y - 10f, 8f, 3f, 1.5f)
            drawCircle(r.crestC, 6.5f, Offset(x, y))
            drawCircle(Color.White, 2.2f, Offset(x - 2f, y - 2f), alpha = 0.8f)
        }
        Charm.RING -> drawCircle(Gold, 7f, Offset(x, y), style = Pens.of(3f))
        Charm.HEART -> { shape(Pink) { heart(x, y, 7f) }; drawCircle(Color.White, 1.6f, Offset(x - 3f, y - 3f), alpha = 0.7f) }
        Charm.PEARL -> { drawCircle(Snow, 6.6f, Offset(x, y)); drawCircle(Color.White, 2f, Offset(x - 2f, y - 2.2f)) }
        Charm.STAR -> shape(Gold) { star(x, y + 1f, 9f, 3.8f) }
        Charm.MOON -> { drawCircle(Gold, 8f, Offset(x, y)); drawCircle(r.c2, 6.6f, Offset(x + 4f, y - 1.6f)) }
        else -> {
            shape(Color(0xFF8FD3FF)) { moveTo(x, y - 7f); lineTo(x + 6.5f, y + 1f); lineTo(x, y + 10f); lineTo(x - 6.5f, y + 1f); close() }
            shape(Color.White, 0.6f) { moveTo(x, y - 4f); lineTo(x + 3f, y); lineTo(x, y); close() }
        }
    }
}

// --- The Top ---------------------------------------------------------------------------------------------------------

/** The Top: its crest, its shell, the glass with the face, the bezel and a decal. */
internal fun DrawScope.duoTop(r: DuoRig, pose: AvatarPose) {
    val crest = r.crest
    if (crest != Crest.NONE) backCrest(r, crest)
    shell(r, r.headPath, r.headBrush, r.x0, r.ht, r.w, r.h, r.r, r.c1, upper = true)
    bezelUnder(r)
    // The glass: dark, with two soft bands of reflected light and the face's glow pooling at its foot.
    drawPath(r.glassPath, r.glassBrush)
    clipPath(r.glassPath) {
        val gx = r.gx; val gy = r.gy; val gw = r.gw; val gh = r.gh
        shape(Color.White, 0.05f) { moveTo(gx + gw * 0.52f, gy); lineTo(gx + gw * 0.78f, gy); lineTo(gx + gw * 0.46f, gy + gh); lineTo(gx + gw * 0.2f, gy + gh); close() }
        shape(Color.White, 0.035f) { moveTo(gx + gw * 0.84f, gy); lineTo(gx + gw * 0.92f, gy); lineTo(gx + gw * 0.6f, gy + gh); lineTo(gx + gw * 0.52f, gy + gh); close() }
        oval(r.glowC, gx + gw / 2f, gy + gh + 14f, gw * 0.5f, 26f, 0.06f)
        val shift = (pose.lookX * 3f + pose.turn * 7f).coerceIn(-9f, 9f)
        withTransform({ translate(shift, r.fy - 2f) }) { face(r, pose) }
    }
    rline(Color.Black, r.gx + 0.8f, r.gy + 0.8f, r.gw - 1.6f, r.gh - 1.6f, r.gr - 0.8f, 1.6f, 0.35f)
    bezelOver(r)
    topDecal(r)
    if (crest != Crest.NONE) frontCrest(r, crest)
}

/** What a bezel puts round the glass before it is drawn: a deeper frame, a second line. */
private fun DrawScope.bezelUnder(r: DuoRig) {
    when (r.bezel) {
        Bezel.CHUNKY -> rrect(r.c1.dark(0.45f), r.gx - 7f, r.gy - 7f, r.gw + 14f, r.gh + 14f, r.gr + 7f)
        Bezel.TWIN -> rline(r.c1.lite(0.6f), r.gx - 6f, r.gy - 6f, r.gw + 12f, r.gh + 12f, r.gr + 6f, 2.2f, 0.85f)
        Bezel.GLOW -> {
            rline(r.accent, r.gx - 3f, r.gy - 3f, r.gw + 6f, r.gh + 6f, r.gr + 3f, 7f, 0.25f)
            rline(r.accent.lite(0.3f), r.gx - 2f, r.gy - 2f, r.gw + 4f, r.gh + 4f, r.gr + 2f, 2.6f)
        }
    }
}

/** What a bezel puts on top: LEDs, bolts, a camera lens. */
private fun DrawScope.bezelOver(r: DuoRig) {
    when (r.bezel) {
        Bezel.LEDS -> {
            val y = r.gy + r.gh + 6f
            val cols = arrayOf(r.accent, r.glowC, Mint)
            for (i in 0 until 3) {
                val x = -10f + i * 10f
                glow(Glows.of(cols[i]), x, y, 7f)
                drawCircle(cols[i], 2.6f, Offset(x, y))
            }
        }
        Bezel.BOLTS -> {
            val m = max(8f, r.r * 0.32f)
            for (sx in SIDES) for (sy in SIDES) {
                val x = sx * (r.w / 2f - m)
                val y = r.ht + r.h / 2f + sy * (r.h / 2f - m)
                drawCircle(r.c1.dark(0.4f), 3.6f, Offset(x, y))
                drawCircle(r.c1.lite(0.55f), 3.6f, Offset(x - 0.6f, y - 0.6f), style = Pens.of(1f))
                line(r.c1.dark(0.6f), 1.2f) { moveTo(x - 2f, y - 2f); lineTo(x + 2f, y + 2f) }
            }
        }
        Bezel.LENS -> {
            // A little camera lens on the frame's top corner (the people's monocle, now a Duo's).
            val x = -r.x0 - max(15f, r.r * 0.42f)
            val y = r.ht + max(14f, r.r * 0.36f)
            drawCircle(r.accent.dark(0.15f), 9.5f, Offset(x, y))
            drawCircle(DuoRig.grad(r.accent, y - 10f, y + 10f, 0.35f, 0.1f), 8f, Offset(x, y))
            drawCircle(Color(0xFF0B0A12), 5f, Offset(x, y))
            drawCircle(Color(0xFF3A3570), 2.6f, Offset(x + 0.8f, y + 0.8f))
            drawCircle(Color.White, 1.6f, Offset(x - 1.6f, y - 1.6f), alpha = 0.9f)
        }
    }
}

/** A decal on the Top's frame (the Bottom has its own, [duoBottom]). */
private fun DrawScope.topDecal(r: DuoRig) {
    val cx = -r.x0 - max(14f, r.r * 0.38f)
    val cy = r.ht + max(14f, r.r * 0.36f)
    when (r.decal) {
        Decal.STAR -> sticker(Gold) { star(cx, cy, 13f, 5.6f) }
        Decal.FLOWER -> {
            val x = r.x0 + max(15f, r.r * 0.4f)
            val p = Pens.path2
            p.reset()
            for (i in 0 until 5) {
                val a = (i * 72f - 90f) * PI.toFloat() / 180f
                p.addOval(androidx.compose.ui.geometry.Rect(x + cos(a) * 6.8f - 5.6f, cy + sin(a) * 6.8f - 5.6f, x + cos(a) * 6.8f + 5.6f, cy + sin(a) * 6.8f + 5.6f))
            }
            drawPath(p, Color.Black, 0.12f, Pens.of(7.6f))
            drawPath(p, Snow, 1f, Pens.of(6f))
            drawPath(p, r.accent.lite(0.35f))
            drawCircle(Gold, 4.4f, Offset(x, cy))
        }
        Decal.SPOTS -> for (i in 0 until 3) drawCircle(r.accent.lite(0.2f), 4.2f - i * 0.7f, Offset(r.x0 + 6.5f, r.ht + r.h * (0.38f + i * 0.15f)))
        Decal.PLASTER -> withTransform({ translate(cx - 2f, cy); rotate(40f, Offset.Zero); scale(1.3f, 1.3f, Offset.Zero) }) {
            rrect(Color(0xFFF3D2B0), -15f, -6f, 30f, 12f, 6f)
            rrect(Color(0xFFE6B994), -5f, -4f, 10f, 8f, 2f)
            for (i in -1..1) drawCircle(Color(0xFFD9A57E), 0.9f, Offset(i * 3f, 0f))
        }
    }
}

// --- The face ------------------------------------------------------------------------------------------------------

/** The face at the eye line's middle: eyes, brows, cheeks and mouth, glowing in the Duo's colour. */
private fun DrawScope.face(r: DuoRig, pose: AvatarPose) {
    val k = r.k
    val gap = r.gap
    val col = r.glowC
    val look = (pose.lookX * 0.8f).coerceIn(-1f, 1f)
    val cheer = pose.cheer > 0.5f
    val blink = when {
        Eye.closed(r.eyes) -> 0
        pose.blink > 0.75f -> 2
        pose.blink > 0.3f -> 1
        else -> 0
    }
    // The glow: soft pools behind the eyes and the mouth.
    for (sx in SIDES) glow(r.glowDot, sx * gap, 0f, 22f * k, 20f * k)
    glow(r.glowDot, 0f, 19f * k, 16f * k, 11f * k)
    // Cheeks.
    val cheekA = if (cheer) 1f else 0.8f
    for (sx in SIDES) {
        val cx = sx * (gap + 15f * k)
        when (r.cheeks) {
            1 -> oval(Blush, cx, 11f * k, 7.5f * k, 5.2f * k, cheekA)
            2 -> drawCircle(Pink, 6.6f * k, Offset(cx, 10f * k), alpha = 0.8f * cheekA)
            3 -> for (i in -1..1) line(Blush, 2f * k, cheekA) { moveTo(cx + i * 4.5f * k - 1.5f * k, 14f * k); lineTo(cx + i * 4.5f * k + 1.5f * k, 8f * k) }
        }
    }
    // Eyes.
    for (sx in SIDES) {
        val x = sx * gap
        if (blink == 2) {
            line(col, 4.6f * k) { moveTo(x - 9f * k, 0f); quadraticTo(x, 6f * k, x + 9f * k, 0f) }
        } else if (blink == 1) {
            withTransform({ scale(1f, 0.4f, Offset(x, 0f)) }) { eye(r, sx, x, k, col, look) }
        } else eye(r, sx, x, k, col, look)
    }
    brows(r, k, gap, col, cheer)
    mouth(r, k, col, cheer)
}

private fun DrawScope.eye(r: DuoRig, sx: Float, x: Float, k: Float, col: Color, look: Float) {
    val sw = 4.6f * k
    val style = if (r.eyes == Eye.WINK) (if (sx < 0) Eye.HAPPY else Eye.ROUND) else r.eyes
    when (style) {
        Eye.ROUND -> {
            oval(col, x, 0f, 10.5f * k, 10.5f * k)
            drawCircle(Pupil, 5f * k, Offset(x + (2.2f + look * 2.5f) * k, -1.6f * k))
            drawCircle(col, 2.3f * k, Offset(x + (4.4f + look * 2.5f) * k, -4.2f * k))
        }
        Eye.SPARKLE -> {
            oval(col, x, 0f, 12.5f * k, 13.5f * k)
            oval(Pupil, x + look * 2f * k, k, 8f * k, 9.5f * k)
            drawCircle(col, 3.6f * k, Offset(x + (3.5f + look * 2f) * k, -4f * k))
            drawCircle(col, 1.8f * k, Offset(x + (-3f + look * 2f) * k, 4.5f * k))
        }
        Eye.HAPPY -> line(col, sw) { moveTo(x - 10f * k, 4f * k); quadraticTo(x, -11f * k, x + 10f * k, 4f * k) }
        Eye.SLEEPY -> line(col, sw) { moveTo(x - 10f * k, -2f * k); quadraticTo(x, 9f * k, x + 10f * k, -2f * k) }
        Eye.OVAL -> oval(col, x + look * 1.5f * k, 0f, 6.6f * k, 11f * k)
        Eye.DOT -> drawCircle(col, 6.4f * k, Offset(x + look * 2f * k, 0f))
        Eye.PIXEL -> rrect(col, x - 7f * k + look * 2f * k, -9f * k, 14f * k, 18f * k, 4f * k)
        Eye.STAR -> { shape(col) { star(x, 0f, 12.5f * k, 5.2f * k, 4) }; line(col, 2f * k) { star(x, 0f, 12.5f * k, 5.2f * k, 4) } }
        Eye.HEART -> shape(col) { heart(x, -k, 9f * k) }
        Eye.HALF -> {
            shape(col) { moveTo(x - 11f * k, -k); arcTo(androidx.compose.ui.geometry.Rect(x - 11f * k, -12f * k, x + 11f * k, 10f * k), 180f, -180f, false); close() }
            line(col, sw * 0.8f) { moveTo(x - 12f * k, -2f * k); lineTo(x + 12f * k, -2f * k) }
            drawCircle(Pupil, 4f * k, Offset(x + look * 2f * k, 2.5f * k))
        }
        Eye.LASH -> {
            oval(col, x, 0f, 9.5f * k, 10.5f * k)
            drawCircle(Pupil, 5.2f * k, Offset(x + (1.5f + look * 2f) * k, 0f))
            drawCircle(col, 2.2f * k, Offset(x + 3.6f * k, -3.4f * k))
            line(col, 2.6f * k) {
                moveTo(x + sx * 8f * k, -8f * k); relativeLineTo(sx * 6f * k, -5f * k)
                moveTo(x + sx * 10.5f * k, -3f * k); relativeLineTo(sx * 6.5f * k, -1.5f * k)
            }
        }
        Eye.LINE -> line(col, sw) { moveTo(x - 9f * k, 0f); lineTo(x + 9f * k, 0f) }
        Eye.SQUINT -> line(col, sw) { moveTo(x - sx * 8f * k, -7f * k); lineTo(x + sx * 6f * k, 0f); lineTo(x - sx * 8f * k, 7f * k) }
        Eye.DIAMOND -> {
            shape(col) { moveTo(x, -12f * k); lineTo(x + 8.5f * k, 0f); lineTo(x, 12f * k); lineTo(x - 8.5f * k, 0f); close() }
            shape(Pupil, 0.85f) { moveTo(x + look * 2f * k, -5f * k); lineTo(x + (3.6f + look * 2f) * k, 0f); lineTo(x + look * 2f * k, 5f * k); lineTo(x + (-3.6f + look * 2f) * k, 0f); close() }
        }
        Eye.RING -> {
            drawCircle(col, 8.5f * k, Offset(x, 0f), style = Pens.of(3.8f * k))
            drawCircle(col, 2.6f * k, Offset(x + look * 2.5f * k, 0f))
        }
        Eye.PLUS -> {
            rrect(col, x - 9f * k, -3f * k, 18f * k, 6f * k, 3f * k)
            rrect(col, x - 3f * k, -9f * k, 6f * k, 18f * k, 3f * k)
        }
        Eye.MOON -> {
            drawCircle(col, 10f * k, Offset(x, 0f))
            drawCircle(Pupil, 8.6f * k, Offset(x + sx * 4.6f * k, -3.8f * k))
        }
        Eye.GLOSSY -> {
            oval(col, x, 0f, 11f * k, 12.5f * k)
            oval(Pupil, x + look * 2f * k, 1.5f * k, 7.5f * k, 9f * k)
            drawCircle(col, 3.4f * k, Offset(x + (3f + look * 2f) * k, -3.5f * k))
            drawCircle(col, 1.6f * k, Offset(x + (-3.5f + look * 2f) * k, 3.8f * k))
            drawCircle(col, 1f * k, Offset(x + (3.6f + look * 2f) * k, 4.4f * k))
        }
        else -> {
            drawCircle(col, 9f * k, Offset(x, 0f))
            drawCircle(Pupil, 6.4f * k, Offset(x + look * 2.4f * k, 0.6f * k))
            drawCircle(col, 2.2f * k, Offset(x + (2.6f + look * 2.4f) * k, -2.4f * k))
        }
    }
}

private fun DrawScope.brows(r: DuoRig, k: Float, gap: Float, col: Color, cheer: Boolean) {
    val style = r.brows
    if (style == DuoParts.BROWS_NONE) return
    val by = -19f * k - (if (cheer) 2f * k else 0f)
    for (sx in SIDES) {
        val x = sx * gap
        line(col, 3.4f * k, 0.92f) {
            when (style) {
                0 -> { moveTo(x - 8f * k, by + 2f * k); quadraticTo(x, by - 3f * k, x + 8f * k, by + 2f * k) }
                2 -> { moveTo(x - 8f * k, by); lineTo(x + 8f * k, by) }
                3 -> { moveTo(x - 8f * k, by - 2f * k); quadraticTo(x, by - 8f * k, x + 8f * k, by - 2f * k) }
                4 -> { moveTo(x + sx * 8f * k, by - 3f * k); lineTo(x - sx * 8f * k, by + 3f * k) }
                else -> { moveTo(x + sx * 8f * k, by + 2f * k); lineTo(x - sx * 8f * k, by - 4f * k) }
            }
        }
    }
}

private fun DrawScope.mouth(r: DuoRig, k: Float, col: Color, cheer: Boolean) {
    val my = 18f * k
    val sw = 4.6f * k * 0.82f
    var style = r.mouth
    if (cheer && (style == Mouth.SMILE || style == Mouth.CAT || style == Mouth.FLAT || style == Mouth.SMIRK || style == Mouth.O)) style = Mouth.BIG
    when (style) {
        Mouth.SMILE -> line(col, sw) { moveTo(-8f * k, my - 2f * k); quadraticTo(0f, my + 7f * k, 8f * k, my - 2f * k) }
        Mouth.BIG -> line(col, sw) { moveTo(-11f * k, my - 3f * k); quadraticTo(0f, my + 11f * k, 11f * k, my - 3f * k) }
        Mouth.OPEN -> {
            shape(col) { moveTo(-9f * k, my - 3f * k); lineTo(9f * k, my - 3f * k); quadraticTo(8f * k, my + 10f * k, 0f, my + 10f * k); quadraticTo(-8f * k, my + 10f * k, -9f * k, my - 3f * k); close() }
            oval(Blush, 0f, my + 6.5f * k, 4.5f * k, 2.8f * k)
        }
        Mouth.CAT -> line(col, sw) { moveTo(-9f * k, my - 2f * k); quadraticTo(-4.5f * k, my + 5f * k, 0f, my - k); quadraticTo(4.5f * k, my + 5f * k, 9f * k, my - 2f * k) }
        Mouth.O -> drawOval(col, Offset(-4.2f * k, my - 3f * k), Size(8.4f * k, 10f * k), style = Pens.of(sw))
        Mouth.FLAT -> line(col, sw) { moveTo(-6f * k, my + k); lineTo(6f * k, my + k) }
        Mouth.SMIRK -> line(col, sw) { moveTo(-6f * k, my + k); quadraticTo(2f * k, my + 5f * k, 9f * k, my - 3f * k) }
        else -> {
            line(col, sw) { moveTo(-8f * k, my - 2f * k); quadraticTo(0f, my + 6f * k, 8f * k, my - 2f * k) }
            shape(Blush) {
                moveTo(0f, my + 2f * k); lineTo(6.5f * k, my + 2f * k); lineTo(6.5f * k, my + 5f * k)
                arcTo(androidx.compose.ui.geometry.Rect(0f, my + 1.75f * k, 6.5f * k, my + 8.25f * k), 0f, 180f, false); close()
            }
        }
    }
}

// --- Crests --------------------------------------------------------------------------------------------------------

private fun DrawScope.backCrest(r: DuoRig, crest: Int) {
    val ht = r.ht
    val w = r.w
    val cc = r.crestC
    val g = r.crestBrush
    when (crest) {
        Crest.CAT -> for (sx in SIDES) withTransform({ translate(sx * (w / 2f - 34f), ht + 12f); scale(sx, 1f, Offset.Zero) }) {
            shape(g) { moveTo(-26f, 6f); quadraticTo(-24f, -34f, -6f, -40f); quadraticTo(4f, -42f, 12f, -30f); lineTo(30f, 2f); close() }
            shape(cc.lite(0.45f), 0.8f) { moveTo(-14f, 0f); quadraticTo(-13f, -22f, -4f, -27f); quadraticTo(2f, -27f, 7f, -20f); lineTo(16f, 0f); close() }
        }
        Crest.BEAR -> for (sx in SIDES) {
            drawCircle(g, 24f, Offset(sx * (w / 2f - 24f), ht + 8f))
            drawCircle(cc.lite(0.4f), 12f, Offset(sx * (w / 2f - 24f), ht + 8f), alpha = 0.8f)
        }
        Crest.BUNNY -> for (sx in SIDES) withTransform({ translate(sx * 28f, ht + 14f); rotate(if (sx < 0) -12f else 16f, Offset.Zero) }) {
            oval(g, 0f, -34f, 15f, 44f)
            oval(cc.lite(0.45f), 0f, -32f, 7f, 30f, 0.8f)
        }
        Crest.BUNS -> for (sx in SIDES) {
            drawCircle(g, 26f, Offset(sx * (w / 2f - 22f), ht + 6f))
            line(Color.White, 4f, 0.4f) {
                val cx = sx * (w / 2f - 22f)
                moveTo(cx - 12f, ht - 4f); quadraticTo(cx - 4f, ht - 16f, cx + 8f, ht - 13f)
            }
        }
        Crest.HORNS -> for (sx in SIDES) shape(g) {
            moveTo(sx * (-w / 2f + 26f), ht + 14f); relativeQuadraticTo(-sx * 10f, -34f, sx * 12f, -42f); relativeQuadraticTo(sx * 2f, 22f, sx * 18f, 34f); close()
        }
        Crest.WINGS -> for (sx in SIDES) shape(g) {
            moveTo(sx * (w / 2f - 8f), ht + 44f); relativeQuadraticTo(sx * 44f, -14f, sx * 40f, -52f); relativeQuadraticTo(-sx * 22f, 4f, -sx * 30f, 22f)
            relativeQuadraticTo(sx * 2f, -20f, -sx * 18f, -26f); close()
        }
    }
}

private fun DrawScope.frontCrest(r: DuoRig, crest: Int) {
    val ht = r.ht
    val x0 = r.x0
    val w = r.w
    val cc = r.crestC
    val g = r.crestBrush
    val stem = r.c1.dark(0.35f)
    when (crest) {
        Crest.ANTENNA -> {
            line(stem, 6f) { moveTo(0f, ht + 2f); lineTo(0f, ht - 24f) }
            bulb(cc, 0f, ht - 30f, 10.5f)
        }
        Crest.TWIN -> {
            line(stem, 5.5f) { moveTo(-24f, ht + 3f); lineTo(-36f, ht - 22f); moveTo(24f, ht + 3f); lineTo(36f, ht - 22f) }
            bulb(cc, -37.5f, ht - 26f, 8.5f)
            bulb(cc, 37.5f, ht - 26f, 8.5f)
        }
        Crest.STAR -> {
            line(stem, 5.5f) { moveTo(0f, ht + 2f); lineTo(0f, ht - 26f) }
            glow(Glows.of(cc), 0f, ht - 34f, 26f)
            shape(cc) { star(0f, ht - 34f, 14f, 6f) }
            line(cc, 3f) { star(0f, ht - 34f, 14f, 6f) }
        }
        Crest.SPRING -> {
            line(stem, 4f) {
                moveTo(0f, ht + 2f)
                for (i in 0 until 5) { lineTo(if (i % 2 == 0) 7f else -7f, ht - 3f - i * 5.5f) }
                lineTo(0f, ht - 30f)
            }
            bulb(cc, 0f, ht - 35f, 10f)
        }
        Crest.DISH -> {
            line(stem, 5f) { moveTo(0f, ht + 2f); lineTo(4f, ht - 16f) }
            withTransform({ translate(6f, ht - 24f); rotate(-24f, Offset.Zero) }) {
                shape(DuoRig.grad(Color(0xFFE8E4F6), -16f, 4f)) { moveTo(-18f, -6f); quadraticTo(0f, 18f, 18f, -6f); close() }
                line(Color(0xFFB9B3DC), 2.4f) { moveTo(0f, 2f); lineTo(0f, -14f) }
            }
            bulb(cc, 0f, ht - 40f, 5f)
        }
        Crest.PROPELLER -> {
            line(stem, 5f) { moveTo(0f, ht + 2f); lineTo(0f, ht - 18f) }
            oval(DuoRig.grad(cc, ht - 30f, ht - 18f), -17f, ht - 24f, 17f, 5.5f)
            oval(DuoRig.grad(cc.lite(0.15f), ht - 30f, ht - 18f), 17f, ht - 24f, 17f, 5.5f)
            drawCircle(Gold, 5f, Offset(0f, ht - 24f))
        }
        Crest.LEAF -> {
            line(cc.dark(0.3f), 5.5f) { moveTo(0f, ht + 3f); lineTo(0f, ht - 16f) }
            shape(DuoRig.grad(cc, ht - 42f, ht - 8f, 0.25f, 0.2f)) { moveTo(0f, ht - 14f); quadraticTo(-8f, ht - 42f, -40f, ht - 36f); quadraticTo(-36f, ht - 8f, 0f, ht - 14f); close() }
            shape(DuoRig.grad(cc.lite(0.12f), ht - 36f, ht - 10f, 0.25f, 0.2f)) { moveTo(0f, ht - 14f); quadraticTo(4f, ht - 36f, 30f, ht - 34f); quadraticTo(30f, ht - 12f, 0f, ht - 14f); close() }
        }
        Crest.SPROUT -> {
            line(cc.dark(0.3f), 5f) { moveTo(0f, ht + 3f); lineTo(0f, ht - 10f) }
            for (a in floatArrayOf(-38f, 0f, 38f)) withTransform({ translate(0f, ht - 8f); rotate(a, Offset.Zero) }) {
                oval(DuoRig.grad(cc, -35f, -1f, 0.25f, 0.15f), 0f, -18f, 9f, 17f)
            }
        }
        Crest.FLOWER -> withTransform({ translate(-w / 2f + 34f, ht + 4f) }) {
            for (i in 0 until 5) withTransform({ rotate(i * 72f, Offset.Zero) }) { oval(cc, 0f, -11f, 8f, 10f) }
            drawCircle(Gold, 7f, Offset.Zero)
        }
        Crest.TUFT -> shape(g) {
            moveTo(-30f, ht + 6f); quadraticTo(-34f, ht - 22f, -6f, ht - 30f); quadraticTo(-16f, ht - 14f, -2f, ht - 12f)
            quadraticTo(4f, ht - 34f, 34f, ht - 30f); quadraticTo(16f, ht - 20f, 22f, ht + 6f); close()
        }
        Crest.SPIKES -> shape(g) {
            moveTo(-44f, ht + 8f); quadraticTo(-46f, ht - 20f, -28f, ht - 26f); quadraticTo(-22f, ht - 14f, -18f, ht - 6f)
            quadraticTo(-18f, ht - 34f, 0f, ht - 42f); quadraticTo(16f, ht - 34f, 18f, ht - 6f); quadraticTo(22f, ht - 14f, 28f, ht - 26f)
            quadraticTo(46f, ht - 20f, 44f, ht + 8f); close()
        }
        Crest.FLAME -> {
            glow(Glows.of(cc), 0f, ht - 18f, 40f)
            shape(g) {
                moveTo(-20f, ht + 6f); quadraticTo(-30f, ht - 20f, -6f, ht - 30f); quadraticTo(-8f, ht - 46f, 8f, ht - 54f)
                quadraticTo(4f, ht - 34f, 22f, ht - 22f); quadraticTo(30f, ht - 8f, 18f, ht + 6f); close()
            }
            shape(cc.lite(0.45f)) { moveTo(-8f, ht + 5f); quadraticTo(-12f, ht - 12f, 2f, ht - 22f); quadraticTo(2f, ht - 12f, 10f, ht - 6f); quadraticTo(12f, ht, 8f, ht + 5f); close() }
        }
        Crest.FIN -> {
            shape(g) { moveTo(-30f, ht + 6f); quadraticTo(-24f, ht - 34f, 4f, ht - 38f); quadraticTo(24f, ht - 34f, 30f, ht + 6f); close() }
            line(Color.White, 4f, 0.35f) { moveTo(-16f, ht - 10f); quadraticTo(-12f, ht - 28f, 2f, ht - 31f) }
        }
        Crest.FLUFF -> {
            drawCircle(g, 18f, Offset(-24f, ht - 4f))
            drawCircle(g, 22f, Offset(0f, ht - 12f))
            drawCircle(g, 17f, Offset(25f, ht - 3f))
            drawCircle(Color.White, 7f, Offset(-6f, ht - 22f), alpha = 0.3f)
        }
        Crest.MOP -> {
            shape(g) {
                moveTo(x0 - 4f, ht + 34f); quadraticTo(x0 - 8f, ht - 14f, -20f, ht - 20f); quadraticTo(-x0 + 10f, ht - 22f, -x0 + 4f, ht + 34f)
                quadraticTo(-x0 - 6f, ht + 18f, -x0 - 18f, ht + 16f); quadraticTo(-x0 - 34f, ht + 30f, -x0 - 48f, ht + 14f)
                quadraticTo(-x0 - 66f, ht + 30f, -x0 - 84f, ht + 14f); quadraticTo(x0 + 40f, ht + 30f, x0 + 20f, ht + 14f)
                quadraticTo(x0 + 8f, ht + 18f, x0 - 4f, ht + 34f); close()
            }
            line(Color.White, 5f, 0.4f) { moveTo(x0 + 20f, ht + 2f); quadraticTo(x0 + 40f, ht - 12f, x0 + 70f, ht - 12f) }
        }
        Crest.SWOOP -> {
            shape(g) {
                moveTo(x0 - 2f, ht + 30f); quadraticTo(x0 - 6f, ht - 10f, -10f, ht - 22f); quadraticTo(-x0 - 4f, ht - 30f, -x0 + 6f, ht + 4f)
                quadraticTo(-x0 - 20f, ht - 4f, -x0 - 50f, ht + 20f); quadraticTo(x0 + 36f, ht + 20f, x0 - 2f, ht + 30f); close()
            }
            line(Color.White, 5f, 0.4f) { moveTo(x0 + 26f, ht); quadraticTo(x0 + 50f, ht - 12f, x0 + 86f, ht - 10f) }
        }
        Crest.BOW -> withTransform({ translate(w / 2f - 34f, ht + 4f); rotate(14f, Offset.Zero) }) {
            shape(DuoRig.grad(cc, -15f, 15f)) { moveTo(0f, 0f); lineTo(-26f, -15f); lineTo(-26f, 15f); close(); moveTo(0f, 0f); lineTo(26f, -15f); lineTo(26f, 15f); close() }
            drawCircle(cc.lite(0.3f), 8f, Offset.Zero)
        }
    }
}

/** A glowing bulb: a crest's light. */
private fun DrawScope.bulb(c: Color, x: Float, y: Float, rad: Float) {
    glow(Glows.of(c), x, y, rad * 2.6f)
    drawCircle(c, rad, Offset(x, y))
    drawCircle(Color.White, rad * 0.29f, Offset(x - rad * 0.29f, y - rad * 0.33f), alpha = 0.8f)
}

// --- The Plaza's pictures of Duos ------------------------------------------------------------------------------------

/**
 * Each Duo on the Plaza drawn once into two pictures per look (its blink, where its face points, a cheer) and kept:
 * the Bottom, and the Top, which a frame opens and leans on its hinge. A frame draws the pictures and its reflection
 * from the same pictures. A pair is made the first time its look shows, at most [PER_FRAME] a frame (the rest draw from
 * vectors for that frame); about 40 MB of them are kept. Main thread only.
 */
internal object DuoSprites {
    private const val PER_FRAME = 2

    private data class Key(val spec: AvatarSpec, val blink: Int, val face: Int, val cheer: Boolean, val px: Int)

    /** The pictures at [px] pixels to a drawn unit: both [left] wide; the Top's from [topTop], the Bottom's from [bottomTop]. */
    class Sprite(val top: ImageBitmap, val bottom: ImageBitmap, val left: Float, val topTop: Float, val bottomTop: Float, val px: Float)

    private val made = object : android.util.LruCache<Key, Sprite>(40 * 1024 * 1024) {
        override fun sizeOf(key: Key, value: Sprite) = (value.top.width * value.top.height + value.bottom.width * value.bottom.height) * 4
    }
    private val scope = CanvasDrawScope()
    private val density = androidx.compose.ui.unit.Density(1f)
    private var frame = 0L
    private var madeThisFrame = 0
    private val still = AvatarPose()

    /** The look a pose is drawn in: its blink in three steps, where the face points in five. */
    fun blinkOf(p: AvatarPose) = when { p.blink > 0.75f -> 2; p.blink > 0.3f -> 1; else -> 0 }
    fun faceOf(p: AvatarPose) = ((p.lookX * 0.4f + p.turn) * 2f).roundToInt().coerceIn(-2, 2)

    /**
     * The pictures of [spec] in [pose] at [px] pixels to a unit (rounded to a few sizes), or null when none is ready
     * and this frame has made its share ([now] is the frame's time, to count them).
     */
    fun of(spec: AvatarSpec, pose: AvatarPose, px: Float, now: Long): Sprite? {
        if (now != frame) { frame = now; madeThisFrame = 0 }
        val bucket = (px * 8f).roundToInt().coerceAtLeast(2)
        val key = Key(spec, blinkOf(pose), faceOf(pose), pose.cheer > 0.5f, bucket)
        made.get(key)?.let { return it }
        if (madeThisFrame >= PER_FRAME) return null
        madeThisFrame++
        val r = DuoRig.of(spec)
        val scale = bucket / 8f
        val z = r.sz
        val left = -r.reach
        val iw = ((r.reach * 2f) * scale).toInt().coerceAtLeast(1)
        // The Top from above its crest to a little below the hinge's top; the Bottom from just above the hinge down.
        val topTop = r.top - 8f
        val topFoot = (r.hb + 6f) * z
        val bottomTop = (r.hb - 8f) * z
        still.blink = if (key.blink == 2) 1f else if (key.blink == 1) 0.5f else 0f
        still.lookX = 0f
        still.turn = key.face * 0.5f
        still.cheer = if (key.cheer) 1f else 0f
        val top = paint(iw, ((topFoot - topTop) * scale).toInt().coerceAtLeast(1), scale, left, topTop, z) { duoTop(r, still) }
        val bottom = paint(iw, ((2f - bottomTop) * scale).toInt().coerceAtLeast(1), scale, left, bottomTop, z) { duoBottom(r, still) }
        return Sprite(top, bottom, left, topTop, bottomTop, scale).also { made.put(key, it) }
    }

    private inline fun paint(iw: Int, ih: Int, scale: Float, left: Float, top: Float, z: Float, crossinline draw: DrawScope.() -> Unit): ImageBitmap {
        val img = ImageBitmap(iw, ih)
        scope.draw(density, LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(img), Size(iw.toFloat(), ih.toFloat())) {
            withTransform({ scale(scale, scale, Offset.Zero); translate(-left, -top); scale(z, z, Offset.Zero) }) { draw() }
        }
        return img
    }

    fun clear() = made.evictAll()
}

// --- Living characters -------------------------------------------------------------------------------------------

/**
 * A Duo that lives: it floats and bobs on the ambient clock with a little tilt, blinks now and then, glances about,
 * its belly emblem moves if its owner chose, and when [react] changes (a part picked in the editor, a newcomer) it
 * hops and cheers. [waving] keeps a wave going: the hinge opens and the Top rocks. With Reduce motion, or animations
 * off, it simply stands still with its eyes open. [headroom] keeps room above it for a tall crest ([avatarHeadroom]).
 */
@Composable
fun AvatarView(
    spec: AvatarSpec,
    modifier: Modifier = Modifier,
    react: Any? = null,
    waving: Boolean = false,
    lookX: Float = 0f,
    shadow: Boolean = true,
    seed: Int = 0,
    headroom: Float = 0f,
) {
    val still = Themes.still || Store.settings.reduceMotion
    val ambient = rememberAmbient(!still)
    val blink = remember { Animatable(0f) }
    val hop = remember { Animatable(0f) }
    val cheer = remember { Animatable(0f) }
    val wave = remember { Animatable(if (waving) 1f else 0f) }
    val look = remember { Animatable(0f) }
    LaunchedEffect(still) {
        if (still) { blink.snapTo(0f); return@LaunchedEffect }
        val rnd = java.util.Random(seed.toLong() xor System.nanoTime())
        delay(600L + rnd.nextInt(2400))
        while (isActive) {
            // Rests with its eyes open once Tandem has settled, until the next input.
            Ambient.awaitAwake()
            kotlinx.coroutines.withContext(AmbientFrames) {
                blink.animateTo(1f, tween(70))
                blink.animateTo(0f, tween(110))
                if (rnd.nextInt(5) == 0) { delay(90); blink.animateTo(1f, tween(60)); blink.animateTo(0f, tween(100)) }
            }
            delay(2200L + rnd.nextInt(2600))
            if (rnd.nextInt(3) == 0) kotlinx.coroutines.withContext(AmbientFrames) { look.animateTo((rnd.nextFloat() - 0.5f) * 1.6f, spring(0.7f, 300f)) }
        }
    }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(react) {
        if (first[0]) { first[0] = false; return@LaunchedEffect }
        if (still) return@LaunchedEffect
        cheer.snapTo(1f)
        hop.snapTo(0f)
        hop.animateTo(-1f, tween(120))
        hop.animateTo(0.6f, tween(150))
        hop.animateTo(0f, spring(0.4f, 380f))
        cheer.animateTo(0f, tween(700))
    }
    LaunchedEffect(waving, still) { wave.animateTo(if (waving) 1f else 0f, if (still) tween(0) else spring(0.6f, 260f)) }
    val bobbing = ambient && !still
    val pose = remember { AvatarPose() }
    Canvas(
        modifier.graphicsLayer {
            // The gentle float and tilt, and the hop of a reaction, in the layer only.
            val bob = if (bobbing) Ambient.pingPong(1300 + (seed and 0xff) * 2, lively = true) else 0f
            val sway = if (bobbing) Ambient.pingPong(2300 + (seed and 0xff) * 3, lively = true) - 0.5f else 0f
            val lift = if (hop.value < 0f) -hop.value else 0f
            translationY = -(bob * 0.025f + lift * 0.1f) * size.height
            rotationZ = sway * 3f
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.95f)
        },
    ) {
        // A soft, unhurried rock while waving (about one a second and a quarter).
        val swing = if (ambient) sin(Ambient.ms / 200.0).toFloat() else 0f
        pose.blink = blink.value
        pose.lookX = lookX + look.value
        pose.wave = wave.value
        pose.waveSwing = if (wave.value > 0.5f) swing else 0f
        pose.squash = hop.value
        pose.cheer = cheer.value
        pose.t = if (bobbing && DuoRig.of(spec).motion != Motion.STILL) (Ambient.ms % 3_600_000L) / 1000f else 0f
        drawAvatar(spec, pose, shadow = shadow, headroom = headroom)
    }
}
