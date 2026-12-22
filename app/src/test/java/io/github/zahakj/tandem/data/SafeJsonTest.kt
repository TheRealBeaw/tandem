package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

/** One bad value in settings.json must never cost the rest of the setup, nor start Tandem over as a first run. */
class SafeJsonTest {
    private val good = """{"sort":"Recent","showTitles":true,"autoImportDone":true,"bottomMode":"art","welcomeDone":true,""" +
        """"cocoonSetupDone":true,"look":{"theme":"aurora","highlightTravel":false},"whatsNewSeen":"0.14.13"}"""

    private fun settings(text: String) = SafeJson.decode<Settings>(text, Store.json)

    private fun assertKept(s: Settings?) {
        s!!
        assertEquals(SortOrder.Recent, s.sort)
        assertTrue(s.showTitles)
        assertTrue(s.autoImportDone)
        assertTrue(s.welcomeDone)
        assertTrue(s.cocoonSetupDone)
        assertEquals("aurora", s.look.theme)
        assertFalse(s.look.highlightTravel)
    }

    @Test fun nullValueFallsBackToItsDefault() {
        val s = settings(good.replace(""""bottomMode":"art"""", """"bottomMode":null"""))
        assertKept(s)
        assertEquals("details", s!!.bottomMode)
    }

    @Test fun nullEnumFallsBackToItsDefault() {
        val s = settings(good.replace(""""sort":"Recent"""", """"sort":null""") + "")
        s!!
        assertEquals(SortOrder.Name, s.sort)
        assertTrue(s.welcomeDone && s.autoImportDone && s.cocoonSetupDone)
        assertEquals("aurora", s.look.theme)
    }

    @Test fun unknownEnumFallsBackToItsDefault() {
        val s = settings(good.replace(""""sort":"Recent"""", """"sort":"Shiny""""))
        s!!
        assertEquals(SortOrder.Name, s.sort)
        assertTrue(s.showTitles && s.welcomeDone)
    }

    @Test fun wrongTypeLosesOnlyThatValue() {
        val s = settings(good.replace(""""showTitles":true""", """"showTitles":true,"reduceMotion":"yes"""")
            .replace(""""highlightTravel":false""", """"highlightTravel":false,"highlightThickness":"thick""""))
        assertKept(s)
        assertFalse(s!!.reduceMotion)
        assertNull(s.look.highlightThickness)
    }

    @Test fun unknownKeysAreIgnored() = assertKept(settings(good.replace("{\"sort\"", "{\"fromTheFuture\":{\"x\":[1,2]},\"sort\"")))

    @Test fun truncatedFileKeepsEverythingBeforeTheCut() {
        val cut = good.substring(0, good.indexOf("\"whatsNewSeen\"") + 8)
        assertKept(settings(cut))
        val midLook = good.substring(0, good.indexOf("\"highlightTravel\"") + 5)
        val s = settings(midLook)!!
        assertEquals("aurora", s.look.theme)
        assertTrue(s.welcomeDone)
    }

    @Test fun badEntriesInListsAndMapsAreDroppedAlone() {
        val m = SafeJson.decode<Map<String, GameMeta>>("""{"gba/a.gba":{"playCount":3},"gba/b.gba":{"playCount":"lots"},"gba/c.gba":{"playCount":5}}""", Store.json)!!
        assertEquals(3, m["gba/a.gba"]!!.playCount)
        assertEquals(5, m["gba/c.gba"]!!.playCount)
        val s = settings("""{"welcomeDone":true,"hiddenFolders":[{"system":"gba"},{"folder":"x"},{"system":"snes","folder":"RPG"}]}""")!!
        assertEquals(listOf("gba", "snes"), s.hiddenFolders.map { it.system })
    }

    @Test fun unreadableFileIsKeptAndNeverAFirstRun() {
        val dir = Files.createTempDirectory("tandem-safejson").toFile()
        val f = java.io.File(dir, "settings.json").apply { writeText("\u0000garbage") }
        val loaded = SafeJson.load<Settings>(f, Store.json)
        assertNull(loaded.value)
        assertEquals(SafeJson.Outcome.Broken, loaded.outcome)
        assertTrue(dir.listFiles()!!.any { it.name.startsWith("settings.json.broken-") })
        val s = Store.fallbackSettings(dir, loaded.outcome)
        assertTrue(s.welcomeDone && s.autoImportDone && s.cocoonSetupDone)
        // A second read of the same broken file keeps no second copy.
        SafeJson.load<Settings>(f, Store.json)
        assertEquals(1, dir.listFiles()!!.count { it.name.startsWith("settings.json.broken-") })
    }

    @Test fun missingSettingsWithOtherDataIsNoFirstRun() {
        val dir = Files.createTempDirectory("tandem-safejson").toFile()
        assertFalse(Store.fallbackSettings(dir, SafeJson.Outcome.Missing).welcomeDone)
        java.io.File(dir, "icon-grid.json").writeText("{}")
        assertTrue(Store.fallbackSettings(dir, SafeJson.Outcome.Missing).welcomeDone)
    }

    @Test fun repairedFileKeepsACopy() {
        val dir = Files.createTempDirectory("tandem-safejson").toFile()
        val f = java.io.File(dir, "settings.json").apply { writeText(good.replace(""""bottomMode":"art"""", """"bottomMode":7""")) }
        val loaded = SafeJson.load<Settings>(f, Store.json)
        assertEquals(SafeJson.Outcome.Repaired, loaded.outcome)
        assertKept(loaded.value)
        assertTrue(dir.listFiles()!!.any { it.name.startsWith("settings.json.broken-") })
    }
}
