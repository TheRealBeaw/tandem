package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Saving a whole home as a setup and putting it back on (Setups.kt): what comes back, what stays, and the file. */
class SetupsTest {
    private val cozy = Settings(
        look = Look(
            theme = "paper", accent = "#FF5DA2", homeLayout = "grid", gridAcross = 6, wallTop = "starfield", wallBottom = "hero",
            dockIconShape = "circle", dockCount = 5, dockBackground = false, highlightThickness = 6f, corner = 26f,
            iconPack = "pack:mine", appIconPack = "com.example.icons", artSet = "neon",
            prompts = "xbox", swapAB = true, sounds = true, soundPack = "chip", music = true, musicVolume = 0.2f,
        ),
        bottomMode = "art", showTitles = true,
    )
    private val cozyHome = HomeSettings(dock = listOf("org.app.one", "org.app.two"), showDock = true, screensaverMinutes = 5)
    private val cozyWidgets = WidgetConfig(
        widgets = listOf(Widget("clock", "clock"), Widget("stats", "stats", WidgetSize.Wide)), homeEnabled = true, homeRows = 2,
        upNext = listOf(UpNextEntry(note = "Finish the dungeon")),
    )

    private val saved = SetupRules.capture("setup-1", "Cozy", 1234L, cozy, cozyHome, cozyWidgets)

    /** Everything changed since: another look, buttons, sounds, dock and widgets. */
    private val later = Settings(
        look = Look(
            theme = "oled", homeLayout = "orbit", wallTop = "theme", dockIconShape = "square", dockCount = 8, highlightThickness = null,
            prompts = "playstation", swapAB = false, sounds = false, soundPack = "modern", music = false, musicVolume = 0.9f, swapScreens = true,
        ),
        bottomMode = "details", sort = SortOrder.Name, favoritesFirst = true,
    )
    private val laterHome = HomeSettings(dock = listOf("org.other"), showDock = false, screensaverMinutes = 0, privateMode = true)
    private val laterWidgets = WidgetConfig(widgets = emptyList(), homeEnabled = false, upNext = listOf(UpNextEntry(note = "Beat the boss")))

    @Test fun captureKeepsTheWholeHome() {
        assertEquals("Cozy", saved.name)
        assertEquals(1234L, saved.saved)
        assertEquals(cozy.look, saved.look)
        assertEquals("art", saved.bottomMode)
        assertTrue(saved.showTitles)
        assertEquals(listOf("org.app.one", "org.app.two"), saved.dock)
        assertEquals(cozyWidgets.widgets, saved.widgets)
        assertEquals(2, saved.widgetRows)
    }

    @Test fun restoreBringsBackTheLookDockAndWidgets() {
        val (s, h, w) = SetupRules.restore(saved, later, laterHome, laterWidgets)
        assertEquals("paper", s.look.theme)
        assertEquals("#FF5DA2", s.look.accent)
        assertEquals("grid", s.look.homeLayout)
        assertEquals(6, s.look.gridAcross)
        assertEquals("starfield", s.look.wallTop)
        assertEquals("hero", s.look.wallBottom)
        assertEquals("circle", s.look.dockIconShape)
        assertEquals(5, s.look.dockCount)
        assertFalse(s.look.dockBackground)
        assertEquals(6f, s.look.highlightThickness)
        assertEquals(26f, s.look.corner)
        assertEquals("pack:mine", s.look.iconPack)
        assertEquals("com.example.icons", s.look.appIconPack)
        assertEquals("neon", s.look.artSet)
        assertEquals("art", s.bottomMode)
        assertTrue(s.showTitles)
        assertEquals(listOf("org.app.one", "org.app.two"), h.dock)
        assertTrue(h.showDock)
        assertEquals(cozyWidgets.widgets, w.widgets)
        assertTrue(w.homeEnabled)
        assertEquals(2, w.homeRows)
    }

    @Test fun restoreLeavesButtonsScreensSoundsAndTheRestAlone() {
        val (s, h, w) = SetupRules.restore(saved, later, laterHome, laterWidgets)
        assertEquals("playstation", s.look.prompts)
        assertFalse(s.look.swapAB)
        assertTrue(s.look.swapScreens)
        assertFalse(s.look.sounds)
        assertEquals("modern", s.look.soundPack)
        assertFalse(s.look.music)
        assertEquals(0.9f, s.look.musicVolume)
        assertTrue(s.favoritesFirst)
        // Not part of a setup: the screensaver, private mode, the Up next list.
        assertEquals(0, h.screensaverMinutes)
        assertTrue(h.privateMode)
        assertEquals(laterWidgets.upNext, w.upNext)
    }

    @Test fun aThemeDecidedValueComesBackAsTheThemes() {
        val plain = SetupRules.capture("setup-2", "Plain", 0L, later, laterHome, laterWidgets)
        val (s, _, _) = SetupRules.restore(plain, cozy, cozyHome, cozyWidgets)
        assertNull(s.look.highlightThickness)
        assertNull(s.look.corner)
        assertEquals(null, s.look.accent)
        assertEquals("square", s.look.dockIconShape)
    }

    @Test fun restoringTwiceChangesNothingMore() {
        val once = SetupRules.restore(saved, later, laterHome, laterWidgets)
        val twice = SetupRules.restore(saved, once.first, once.second, once.third)
        assertEquals(once, twice)
        assertTrue(SetupRules.matches(saved, once.first, once.second, once.third))
        assertFalse(SetupRules.matches(saved, later, laterHome, laterWidgets))
    }

    @Test fun theSavedFileReadsBack() {
        val list = listOf(saved, SetupRules.capture("setup-2", "Night", 99L, later, laterHome, laterWidgets))
        assertEquals(list, SetupRules.decode(SetupRules.encode(list)))
    }

    @Test fun aBrokenFileReadsAsNoSetups() {
        assertEquals(emptyList<SavedSetup>(), SetupRules.decode("{not json"))
        assertEquals(emptyList<SavedSetup>(), SetupRules.decode(""))
    }

    @Test fun aFileFromANewerTandemStillReads() {
        val text = """[{"id":"setup-9","name":"Future","look":{"theme":"paper","someNewThing":3},"alsoNew":true}]"""
        val read = SetupRules.decode(text)
        assertEquals(1, read.size)
        assertEquals("paper", read[0].look.theme)
    }

    @Test fun newNamesDontRepeat() {
        val numbered = { n: Int -> "My setup $n" }
        assertEquals("My setup", SetupRules.freeName("My setup", emptyList(), numbered))
        assertEquals("My setup 2", SetupRules.freeName("My setup", listOf("My setup"), numbered))
        assertEquals("My setup 4", SetupRules.freeName("My setup", listOf("My setup", "My setup 2", "My setup 3"), numbered))
    }
}
