package io.github.zahakj.tandem.data

import io.github.zahakj.tandem.AynRamWake
import java.io.File
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Rule
import org.junit.rules.TemporaryFolder

class AynRamSettingsTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun repeatLaunchesLeaveOneEmptyMarker() {
        val dir = folder.newFolder()
        AynRamWake.BASIC.signal(dir)
        val marker = File(dir, ".aynram-wake")
        assertTrue(marker.isFile && marker.length() == 0L)
        marker.writeText("previous")
        AynRamWake.BASIC.signal(dir)
        assertTrue(dir.listFiles()!!.single() == marker && marker.length() == 0L)
    }

    @Test fun unavailableStorageCannotBreakALaunch() {
        AynRamWake.PLUS.signal(folder.newFile())
    }

    @Test fun existingHomesStayOptedOut() {
        assertFalse(Json.decodeFromString<HomeSettings>("""{"askBeforeClosing":false}""").wakeAynRamBasic)
    }

    @Test fun optInSurvivesRestart() {
        val saved = Json.encodeToString(HomeSettings(wakeAynRamBasic = true))
        assertEquals(AynRamWake.BASIC, AynRamWake.selected(Json.decodeFromString<HomeSettings>(saved)))
    }

    @Test fun plusHasItsOwnEmptyMarkerAndOffIsSilent() {
        val dir = folder.newFolder()
        AynRamWake.OFF.signal(dir)
        assertTrue(dir.listFiles()!!.isEmpty())
        AynRamWake.PLUS.signal(dir)
        val marker = dir.listFiles()!!.single()
        assertEquals(".aynram-wake-plus", marker.name)
        assertEquals(0L, marker.length())
    }

    @Test fun switchingModesPersistsOnlyTheChosenMode() {
        var settings = HomeSettings(wakeAynRamBasic = true)
        for (mode in listOf(AynRamWake.PLUS, AynRamWake.BASIC, AynRamWake.OFF)) {
            settings = Json.decodeFromString<HomeSettings>(Json.encodeToString(mode.applyTo(settings)))
            assertEquals(mode, AynRamWake.selected(settings))
        }
    }

    @Test fun conflictingSettingsFailClosed() {
        assertEquals(AynRamWake.OFF, AynRamWake.selected(HomeSettings(wakeAynRamBasic = true, wakeAynRamPlus = true)))
    }
}
