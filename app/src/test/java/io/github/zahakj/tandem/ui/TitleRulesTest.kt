package io.github.zahakj.tandem.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Names under tiles and cards follow Game titles and Icon names everywhere (issue #66): the rules themselves, and a
 * look at the source so no layout decides on its own again (the icon grid's folders passed `label = true`).
 */
class TitleRulesTest {
    private fun p(titles: Boolean, names: String) = Titles.Prefs(titles, names)

    @Test fun gameTitlesOffHidesNamesOnTheIconGridAndInItsFolders() {
        // The reporter's settings after the Cocoon import: Game titles off, Icon names off.
        val off = p(false, Titles.OFF)
        for (spot in listOf(TitleSpot.GameList, TitleSpot.IconGridHome, TitleSpot.IconGridFolder, TitleSpot.HomeRow)) {
            assertFalse("$spot", Titles.under(spot, off))
        }
        // Highlighted shows the name beside Pip, never under a tile, at home or in a folder.
        assertFalse(Titles.under(TitleSpot.IconGridFolder, p(false, Titles.FOCUS)))
        assertFalse(Titles.under(TitleSpot.IconGridHome, p(false, Titles.FOCUS)))
    }

    @Test fun alwaysWritesNamesOnTheGridAndInFolders() {
        val on = p(true, Titles.ALWAYS)
        assertTrue(Titles.under(TitleSpot.GameList, on))
        assertTrue(Titles.under(TitleSpot.IconGridHome, on))
        assertTrue(Titles.under(TitleSpot.IconGridFolder, on))
        // Pickers are always named; home rows never (the name is in the details beside them).
        assertTrue(Titles.under(TitleSpot.Picker, p(false, Titles.OFF)))
        assertFalse(Titles.under(TitleSpot.HomeRow, on))
    }

    @Test fun theSwitchNeverSaysOffWhileNamesShowOnTheGrid() {
        // Icon names Always, Game titles still off from before: on the icon grid the switch reads On.
        assertTrue(Titles.gameTitlesShown(iconGrid = true, p = p(false, Titles.ALWAYS)))
        assertFalse(Titles.gameTitlesShown(iconGrid = false, p = p(false, Titles.ALWAYS)))
        // Switching it turns both settings, so one switch hides names everywhere.
        assertEquals(false to false, Titles.switchGameTitles(false))
        assertEquals(true to true, Titles.switchGameTitles(true))
        assertTrue(Titles.gameTitlesFor(Titles.ALWAYS))
        assertFalse(Titles.gameTitlesFor(Titles.OFF))
        assertFalse(Titles.gameTitlesFor(Titles.FOCUS))
    }

    private val src: File = listOf("src/main/java/io/github/zahakj/tandem", "app/src/main/java/io/github/zahakj/tandem").map(::File).first { it.isDirectory }

    /** Where the settings themselves are read: the rules, the settings rows and their previews. */
    private val readers = setOf("ui/TitleRules.kt", "ui/Appearance.kt", "ui/Flair.kt", "ui/Overlays.kt", "ui/LayoutPrefs.kt")

    @Test fun noLayoutDecidesNamesOnItsOwn() {
        val bad = src.walkTopDown().filter { it.isFile && it.extension == "kt" }.flatMap { f ->
            val rel = f.relativeTo(src).path
            f.readLines().withIndex().filter { (_, l) ->
                // A name forced on or off by hand, or a layout reading the settings instead of asking Titles.
                Regex("""\b(label|showTitle)\s*=\s*(true|false)\b""").containsMatchIn(l) ||
                    (rel !in readers && rel.startsWith("ui/") && Regex("""settings\.showTitles|look\.gridLabels|\.focusLabels\b""").containsMatchIn(l) && "titles-ok" !in l)
            }.map { (i, l) -> "$rel:${i + 1}: ${l.trim()}" }
        }.toList()
        assertTrue("Ask Titles.under(TitleSpot…) instead:\n" + bad.joinToString("\n"), bad.isEmpty())
    }
}
