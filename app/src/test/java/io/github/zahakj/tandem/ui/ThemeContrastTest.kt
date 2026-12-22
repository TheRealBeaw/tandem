package io.github.zahakj.tandem.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * WCAG contrast for every built-in theme, worked out from the colour tokens in Theme.kt:
 * - body text ([ThemeSpec.text]) and quieter detail text ([ThemeSpec.muted]) on every surface: AA, 4.5:1;
 * - accent colours used as text (pills, values, headings: bold, short) on cards: 3:1, AA for large or bold text;
 * - [ThemeSpec.onAccent] on the main accent (a selected chip, a bright tile): 4.5:1.
 */
class ThemeContrastTest {
    private fun channel(c: Float): Double = if (c <= 0.03928f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    private fun lum(c: Color): Double = 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    private fun contrast(a: Color, b: Color): Double {
        val x = lum(a); val y = lum(b)
        return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
    }

    private fun failures(t: ThemeSpec): List<String> {
        val out = ArrayList<String>()
        val surfaces = listOf("background" to t.background, "backgroundDeep" to t.backgroundDeep, "card" to t.card, "cardHigh" to t.cardHigh)
        for ((sn, s) in surfaces) {
            contrast(t.text, s).let { if (it < 4.5) out += "text on $sn %.2f".format(it) }
            contrast(t.muted, s).let { if (it < 4.5) out += "muted on $sn %.2f".format(it) }
        }
        val accents = listOf("mint" to t.mint, "peach" to t.peach, "lavender" to t.lavender, "sky" to t.sky, "butter" to t.butter, "accent" to t.accent)
        for ((an, a) in accents) for ((sn, s) in surfaces.filter { it.first.startsWith("card") }) {
            contrast(a, s).let { if (it < 3.0) out += "$an on $sn %.2f".format(it) }
        }
        contrast(t.onAccent, t.accent).let { if (it < 4.5) out += "onAccent on accent %.2f".format(it) }
        return out
    }

    @Test fun everyBuiltInThemeIsReadable() {
        assertTrue("expected 3 built-in themes, found ${BuiltInThemes.list.size}", BuiltInThemes.list.size == 3)
        val bad = BuiltInThemes.list.mapNotNull { t -> failures(t).takeIf { it.isNotEmpty() }?.let { "${t.id}: ${it.joinToString()}" } }
        assertTrue("Contrast below WCAG AA:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    /** Every look Tandem can put together from its own parts: each built-in theme, with its own accent or any swatch, and every starter look worn on top of each. */
    private fun everyLook(): List<Pair<String, ThemeSpec>> {
        val out = ArrayList<Pair<String, ThemeSpec>>()
        val accents = listOf<String?>(null) + AccentSwatches.map { it.second.toHex() }
        for (t in BuiltInThemes.list) for (a in accents) {
            val look = io.github.zahakj.tandem.data.Look(theme = t.id, accent = a)
            out += "${t.id}+${a ?: "own"}" to Themes.resolve(look, reduceMotion = false)
            for (s in StarterLooks.all) out += "${t.id}+${a ?: "own"}>${s.id}" to Themes.resolve(s.change(look), reduceMotion = false)
        }
        return out
    }

    @Test fun everyLookIsReadable() {
        val bad = everyLook().mapNotNull { (n, t) -> failures(t).takeIf { it.isNotEmpty() }?.let { "$n: ${it.joinToString()}" } }
        assertTrue("Contrast below WCAG AA:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    /** Get a look shows each look's accent as text on the card of the theme worn now (the owner's purple on Paper). */
    @Test fun aLooksAccentReadsOnTheThemeWornNow() {
        val bad = ArrayList<String>()
        for ((n, now) in everyLook()) for (s in StarterLooks.all) {
            val accent = Themes.resolve(s.change(io.github.zahakj.tandem.data.Look()), reduceMotion = false).accent
            for (surface in listOf(now.card, now.card.copy(alpha = 0.72f))) {
                val c = Contrast.readable(accent, surface, now.text)
                val w = Contrast.worst(c, surface)
                if (w < 4.5f) bad += "${s.id} on $n: %.2f".format(w)
            }
        }
        assertTrue(bad.take(20).joinToString("\n"), bad.isEmpty())
    }

    @Test fun aPackWithPaleTextIsNudged() {
        val pack = BuiltInThemes.Paper.copy(id = "pack:pale", text = Color(0xFFCCCCCC), muted = Color(0xFFDDDDDD), butter = Color(0xFFFFF59D), onAccent = Color.White, accent = Color(0xFFFFE49A))
        val g = Themes.guarded(pack)
        assertTrue(failures(g).joinToString(), failures(g).isEmpty())
        assertTrue(failures(Themes.guarded(BuiltInThemes.PastelNight)).isEmpty())
        assertTrue(Themes.guarded(BuiltInThemes.PastelNight) == BuiltInThemes.PastelNight)
    }
}
