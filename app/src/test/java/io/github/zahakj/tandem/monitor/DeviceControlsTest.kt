package io.github.zahakj.tandem.monitor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceControlsTest {
    @Test fun fanModesFollowThePerformanceMode() {
        // As AYN's panel offers them: no Off above Standard, no Quiet in High performance.
        assertEquals(listOf(0, 1, 4, 5), DevicePlan.fans(0))
        assertEquals(listOf(1, 4, 5), DevicePlan.fans(1))
        assertEquals(listOf(4, 5), DevicePlan.fans(2))
        assertEquals(listOf(0, 1, 4, 5), DevicePlan.fans(null))
    }

    @Test fun cyclesRound() {
        assertEquals(4, DevicePlan.next(DevicePlan.fans(0), 1))
        assertEquals(0, DevicePlan.next(DevicePlan.fans(0), 5))
        // A value that isn't offered (Custom) goes to the first that is.
        assertEquals(4, DevicePlan.next(DevicePlan.fans(2), DevicePlan.FAN_CUSTOM))
        assertNull(DevicePlan.next(emptyList<Int>(), 1))
    }

    @Test fun aPerformanceModeMovesAFanItHides() {
        // Standard → Performance with the fan off: Off isn't offered there, so the fan goes to Quiet.
        assertEquals(1 to 1, DevicePlan.nextPerf(0, 0))
        // Performance → High with Quiet: the fan goes to Smart.
        assertEquals(2 to 4, DevicePlan.nextPerf(1, 1))
        // High → Standard: every fan mode is fine; a custom speed is never touched.
        assertEquals(0 to null, DevicePlan.nextPerf(2, 5))
        assertEquals(1 to null, DevicePlan.nextPerf(0, DevicePlan.FAN_CUSTOM))
    }

    @Test fun stepsStopAtTheEnds() {
        assertEquals(4, DevicePlan.step(DevicePlan.fans(0), 1, 1))
        assertEquals(5, DevicePlan.step(DevicePlan.fans(0), 5, 1))
        assertEquals(0, DevicePlan.step(DevicePlan.fans(0), 0, -1))
        // Custom (not a choice) steps onto the first choice.
        assertEquals(4, DevicePlan.step(DevicePlan.fans(2), DevicePlan.FAN_CUSTOM, 1))
        assertNull(DevicePlan.step(emptyList<Int>(), 1, 1))
        // Straight to High performance with the fan off: the fan goes to the first it offers.
        assertEquals(4, DevicePlan.fanFor(2, 0))
        assertNull(DevicePlan.fanFor(2, 5))
    }

    @Test fun controllerStylesSetAynsThreeKeys() {
        assertEquals(listOf("temp_abxy_layout_mode" to "0", "flip_button_layout" to "1", "no_create_gamepad_button_layout" to "0"), DevicePlan.styleWrites(0))
        assertEquals(listOf("temp_abxy_layout_mode" to "1", "flip_button_layout" to "0", "no_create_gamepad_button_layout" to "0"), DevicePlan.styleWrites(1))
        assertEquals(listOf("temp_abxy_layout_mode" to "2", "no_create_gamepad_button_layout" to "1", "flip_button_layout" to "0"), DevicePlan.styleWrites(2))
    }

    @Test fun readsTheStickLights() {
        assertEquals(true, DevicePlan.ledOn("1,0"))
        assertEquals(true, DevicePlan.ledOn("0, 1"))
        assertEquals(false, DevicePlan.ledOn("0,0"))
        assertNull(DevicePlan.ledOn(null))
        assertNull(DevicePlan.ledOn(""))
    }

    @Test fun oneScreenOffKeepsTheFocusLockToPutBack() {
        // Both → top only: the focus settings are kept, the keys locked to the top screen.
        val (off, kept) = DevicePlan.screens(0, 1, focus = 0, keys = 0, saved = null)
        assertEquals(listOf("dual_screen_display_mode" to "1", "screen_focus_lock" to "1", "enable_system_key_focus_lock" to "1"), off)
        assertEquals(DevicePlan.SavedFocus(0, 0), kept)
        // Top only → bottom only: what was kept stays kept; the keys' lock, already on, isn't written again.
        val (swap, still) = DevicePlan.screens(1, 2, focus = 1, keys = 1, saved = kept)
        assertEquals(listOf("dual_screen_display_mode" to "2", "screen_focus_lock" to "2"), swap)
        assertEquals(kept, still)
        // Back to both: what was kept comes back.
        val (on, none) = DevicePlan.screens(2, 0, focus = 2, keys = 1, saved = DevicePlan.SavedFocus(1, 0))
        assertEquals(listOf("dual_screen_display_mode" to "0", "screen_focus_lock" to "1", "enable_system_key_focus_lock" to "0"), on)
        assertNull(none)
        // Nothing to do.
        assertTrue(DevicePlan.screens(1, 1, 1, 1, kept).first.isEmpty())
    }

    @Test fun focusLockLeftWhenTheScreenLeftOnHasTheKeys() {
        // A game on top has the keys: only the screens are written, nothing kept, so AYN sends no Shift.
        val (off, kept) = DevicePlan.screens(0, 1, focus = 0, keys = 0, saved = null, keysThere = true)
        assertEquals(listOf("dual_screen_display_mode" to "1"), off)
        assertNull(kept)
        // Back to both: the screens only.
        val (on, none) = DevicePlan.screens(1, 0, focus = 0, keys = 0, saved = null)
        assertEquals(listOf("dual_screen_display_mode" to "0"), on)
        assertNull(none)
        // A lock the player set to the other screen still moves to the one left on.
        val (moved, keptLock) = DevicePlan.screens(0, 1, focus = 2, keys = 1, saved = null, keysThere = true)
        assertEquals(listOf("dual_screen_display_mode" to "1", "screen_focus_lock" to "1"), moved)
        assertEquals(DevicePlan.SavedFocus(2, 1), keptLock)
        // Top only, lock untouched, then bottom only: the lock moves, and what it was comes back after.
        val (swap, keep) = DevicePlan.screens(1, 2, focus = 0, keys = 0, saved = null)
        assertEquals(listOf("dual_screen_display_mode" to "2", "screen_focus_lock" to "2", "enable_system_key_focus_lock" to "1"), swap)
        assertEquals(DevicePlan.SavedFocus(0, 0), keep)
    }

    @Test fun focusLockNeverRewrittenWithTheSameValue() {
        // Already locked to the top screen: only what changes is written (each write is a Shift from AYN).
        val (off, kept) = DevicePlan.screens(0, 1, focus = 1, keys = 1, saved = null)
        assertEquals(listOf("dual_screen_display_mode" to "1"), off)
        assertEquals(DevicePlan.SavedFocus(1, 1), kept)
        val (on, _) = DevicePlan.screens(1, 0, focus = 1, keys = 1, saved = kept)
        assertEquals(listOf("dual_screen_display_mode" to "0"), on)
    }

    @Test fun refreshRateGoesRound() {
        assertEquals(120, DevicePlan.nextHz(listOf(60, 120), 60))
        assertEquals(60, DevicePlan.nextHz(listOf(120, 60, 60), 120))
        assertNull(DevicePlan.nextHz(emptyList(), 60))
    }

    @Test fun oneShellLineForManyWrites() {
        assertEquals(
            "settings put system 'performance_mode' '2'; settings put system 'fan_mode' '4'",
            DevicePlan.script(listOf("performance_mode" to "2", "fan_mode" to "4")),
        )
        assertEquals("settings put system 'k' 'it'\\''s'", DevicePlan.script(listOf("k" to "it's")))
    }

    @Test fun knownPlayersFromTheSystemsFile() {
        val json = """{"systems":[{"players":[{"component":"org.azahar_emu.azahar/org.citra.citra_emu.activities.EmulationActivity"},{"core":"mgba","package":"com.retroarch.plus"}]}]}"""
        val p = KnownPlayers.packages(json)
        assertTrue("org.azahar_emu.azahar" in p)
        assertTrue("com.retroarch.plus" in p)
        assertTrue("com.retroarch.aarch64" in p)
        assertFalse("org.citra.citra_emu.activities.EmulationActivity" in p)
    }

    @Test fun anAynHandheldHasAPerformanceMode() {
        assertTrue(DeviceState(perf = 0).ayn)
        assertFalse(DeviceState().ayn)
    }
}
