package io.github.zahakj.tandem.monitor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AynPanelTest {
    // `dumpsys window windows | grep 'Window #'`, shortened, as Android 13 prints it.
    private val closed = """
          Window #0 Window{4e1c2a1 u0 primaryScreenTopLayout}:
          Window #1 Window{9a0b5c3 u0 Tandem Monitor}:
          Window #2 Window{1f2e3d4 u0 io.github.zahakj.tandem/io.github.zahakj.tandem.CompanionActivity}:
          Window #3 Window{7c6b5a4 u0 org.yuzu.yuzu_emu/org.yuzu.yuzu_emu.activities.EmulationActivity}:
    """.trimIndent()

    private val open = """
          Window #0 Window{2b3c4d5 u0 com.odin.dualscreen.assistant}:
          Window #1 Window{9a0b5c3 u0 Tandem Monitor}:
          Window #2 Window{7c6b5a4 u0 org.yuzu.yuzu_emu/org.yuzu.yuzu_emu.activities.EmulationActivity}:
    """.trimIndent()

    @Test fun seesAynsPanelByItsUntitledWindow() {
        assertTrue(AynPanel.open(open))
        assertFalse(AynPanel.open(closed))
        assertFalse(AynPanel.open(null))
        assertFalse(AynPanel.open(""))
    }

    @Test fun anActivityOfAynsIsNotThePanel() {
        // AYN's settings activity, or a titled cover window, isn't the panel.
        assertFalse(AynPanel.open("  Window #4 Window{1 u0 com.odin.dualscreen.assistant/com.odin.dualscreen.assistant.activities.MainActivity}:"))
        assertFalse(AynPanel.open("  Window #4 Window{1 u0 com.odin.dualscreen.assistant.something}:"))
    }

    @Test fun aynHasTheButtonOnlyWhenItShould() {
        assertFalse(AynPanel.aynWanted(MiddleMode.Monitor, tandemAnswers = true))
        assertFalse(AynPanel.aynWanted(MiddleMode.Split, tandemAnswers = true))
        assertTrue(AynPanel.aynWanted(MiddleMode.Ayn, tandemAnswers = true))
        assertTrue(AynPanel.aynWanted(MiddleMode.Monitor, tandemAnswers = false))
    }

    @Test fun theRootLinesStoreOnlyThePanelService() {
        val off = AynPanel.script(false)
        assertTrue(off.startsWith("pm disable com.odin.dualscreen.assistant/com.odin.dualscreen.assistant.services.TccServices"))
        assertFalse("kill" in off)
        val on = AynPanel.script(true)
        assertTrue(on.startsWith("pm default-state com.odin.dualscreen.assistant/com.odin.dualscreen.assistant.services.TccServices"))
        assertTrue("pm enable" in on)
        assertTrue("kill" in AynPanel.RESTART && "pidof com.odin.dualscreen.assistant" in AynPanel.RESTART)
    }

    @Test fun whatRunsIsReadFromTheServiceList() {
        // A TccServices bound before it was disabled keeps running: the stale state behind both panels opening.
        val bound = """
            ACTIVITY MANAGER SERVICES (dumpsys activity services)
              User 0 active services:
              * ServiceRecord{8a1b2c3 u0 com.odin.dualscreen.assistant/.services.TccServices}
                intent={cmp=com.odin.dualscreen.assistant/.services.TccServices}
        """.trimIndent()
        assertEquals(true, AynPanel.running(bound))
        assertEquals(false, AynPanel.running("ACTIVITY MANAGER SERVICES (dumpsys activity services)\n  (nothing)"))
        assertNull(AynPanel.running(null))
        assertNull(AynPanel.running(""))
    }

    // ---- AynPanel.decide: AYN's panel switched off only with all three, given back whenever it isn't so ----

    private fun d(home: Boolean, on: Boolean, consent: Boolean, off: Boolean?) = AynPanel.decide(home, on, consent, off)

    @Test fun switchedOffOnlyWhenHomeFeatureAndConsentAllHold() {
        assertEquals(AynAction.Disable, d(home = true, on = true, consent = true, off = false))
        // Already off: kept off (set() still checks that it doesn't run).
        assertEquals(AynAction.Disable, d(home = true, on = true, consent = true, off = true))
        for (home in listOf(true, false)) for (on in listOf(true, false)) for (consent in listOf(true, false)) {
            if (home && on && consent) continue
            assertEquals("home=$home on=$on consent=$consent", AynAction.Leave, d(home, on, consent, off = false))
        }
    }

    @Test fun givenBackWheneverAnyOfThemIsMissing() {
        // Another launcher is Home (issue #73), the button given back, or the player never agreed (every older build).
        assertEquals(AynAction.Restore, d(home = false, on = true, consent = true, off = true))
        assertEquals(AynAction.Restore, d(home = true, on = false, consent = true, off = true))
        assertEquals(AynAction.Restore, d(home = true, on = true, consent = false, off = true))
        assertEquals(AynAction.Restore, d(home = false, on = false, consent = false, off = true))
    }

    @Test fun aFreshInstallNeverTouchesAyn() {
        // Defaults: not Home, no consent; AYN's panel on as AYN shipped it.
        val fresh = MonitorSettings(home = false)
        val featureOn = !AynPanel.aynWanted(Shortcuts.middle(fresh, DeviceKind.Thor), tandemAnswers = true)
        assertEquals(AynAction.Leave, d(fresh.home, featureOn, fresh.aynOff, off = false))
        assertFalse(fresh.aynOff)
        // Nor does Tandem as Home with its own panel on the button, until the player agrees.
        val home = MonitorSettings(home = true)
        assertEquals(AynAction.Leave, d(home.home, !AynPanel.aynWanted(Shortcuts.middle(home, DeviceKind.Thor), true), home.aynOff, off = false))
    }

    @Test fun notAnAynHandheldIsNeverTouched() {
        assertEquals(AynAction.Leave, d(home = true, on = true, consent = true, off = null))
        assertEquals(AynAction.Leave, d(home = false, on = false, consent = false, off = null))
    }

    @Test fun noServiceForAPlayerWhoKeepsAnotherLauncher() {
        val away = MonitorSettings(home = false)
        assertEquals(MiddleMode.Ayn, Shortcuts.middle(away, DeviceKind.Thor))
        assertFalse(Shortcuts.needsService(away, DeviceKind.Thor))
        // Unless they asked for it: the button kept away from Home, or a button they picked.
        assertTrue(Shortcuts.needsService(away.copy(middleAway = true), DeviceKind.Thor))
        assertTrue(Shortcuts.needsService(away.copy(shortcut = "key", shortcutKey = 109), DeviceKind.Thor))
    }

    @Test fun theConsentIsStoredAndOffByDefault() {
        assertEquals("{}", MonitorPrefs.encode(MonitorSettings()))
        assertTrue(MonitorPrefs.decode(MonitorPrefs.encode(MonitorSettings(aynOff = true))).aynOff)
    }

    private fun m(s: MonitorSettings, home: Boolean?, off: Boolean?, settling: Boolean = false, upgraded: Boolean = true, kind: DeviceKind = DeviceKind.Thor) =
        AynPanel.migrate(s, kind, home, settling, upgraded, off)

    @Test fun olderHomePlayersKeepAynOffOnce() {
        // The owner's case: prefs.json is `{}` (every default: the middle button is Tandem's), Tandem is Home.
        val empty = MonitorPrefs.decode("{}")
        val kept = m(empty, home = true, off = true)!!
        assertTrue(kept.aynOff)
        assertTrue(kept.aynChecked)
        assertEquals(AynAction.Disable, d(kept.home, !AynPanel.aynWanted(Shortcuts.middle(kept, DeviceKind.Thor), true), kept.aynOff, off = true))
        // An older build switched AYN's panel back on as it was replaced: still an update of a Home player.
        assertTrue(m(empty, home = true, off = false, upgraded = true)!!.aynOff)
        // A fresh install as Home, AYN's panel on: the default.
        assertFalse(m(empty, home = true, off = false, upgraded = false)!!.aynOff)
    }

    @Test fun everyoneElseKeepsTheDefault() {
        val empty = MonitorPrefs.decode("{}")
        // Not Home (issue #73), told for sure.
        assertFalse(m(empty, home = false, off = true)!!.aynOff)
        // The button given to AYN, or another source.
        assertFalse(m(empty.copy(middle = MiddleMode.Ayn.id), home = true, off = true)!!.aynOff)
        assertFalse(m(empty.copy(shortcut = "off"), home = true, off = true)!!.aynOff)
        // Not an AYN handheld: checked, nothing kept.
        assertFalse(m(empty, home = true, off = null, kind = DeviceKind.Other)!!.aynOff)
        // A choice already made stays.
        assertTrue(m(empty.copy(aynOff = true), home = false, off = true)!!.aynOff)
    }

    @Test fun anUncertainHomeIsAskedAgainLater() {
        val empty = MonitorPrefs.decode("{}")
        // No answer from Android, or "not Home" right after an update: nothing stored, AYN's panel left alone.
        assertNull(m(empty, home = null, off = true))
        assertNull(m(empty, home = false, off = true, settling = true))
        // "Home" is trusted at once.
        assertTrue(m(empty, home = true, off = true, settling = true)!!.aynOff)
        // Unchecked settings never touch AYN's panel (AynPanel.action reads aynChecked first).
        assertFalse(empty.aynChecked)
    }
}
