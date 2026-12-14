package io.github.zahakj.tandem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bringing the bottom-screen companion back after Tandem's process restarted mid-game (CompanionRestore.kt). */
class CompanionRestoreTest {

    /** Trimmed `dumpsys activity activities` from Android 13: the game on display 0, the stock launcher on 4. */
    private val dump = """
        ACTIVITY MANAGER ACTIVITIES (dumpsys activity activities)
        Display #0 (activities from top to bottom):
          * Task{8a1c2f #212 type=standard A=10187:org.example.emulator U=0 visible=true visibleRequested=true mode=fullscreen translucent=false sz=1}
            mLastPausedActivity: ActivityRecord{3e0b1d u0 io.github.zahakj.tandem/.MainActivity t5}
            isSleeping=false
            topResumedActivity=ActivityRecord{51f9a7 u0 org.example.emulator/.MainActivity t212}
            * Hist  #0: ActivityRecord{51f9a7 u0 org.example.emulator/.MainActivity t212}
          * Task{c41e09 #5 type=home A=10201:io.github.zahakj.tandem U=0 visible=false visibleRequested=false mode=fullscreen translucent=true sz=1}
            * Hist  #0: ActivityRecord{3e0b1d u0 io.github.zahakj.tandem/.MainActivity t5}

          Resumed activities in task display areas (from top to bottom):
            ResumedActivity: ActivityRecord{51f9a7 u0 org.example.emulator/.MainActivity t212}

        Display #4 (activities from top to bottom):
          * Task{77aa10 #3 type=home A=10094:com.android.launcher3 U=0 visible=true visibleRequested=true mode=fullscreen translucent=false sz=1}
            * Hist  #0: ActivityRecord{9b2c44 u0 com.android.launcher3/.secondarydisplay.SecondaryDisplayLauncher t3}

          Resumed activities in task display areas (from top to bottom):
            ResumedActivity: ActivityRecord{9b2c44 u0 com.android.launcher3/.secondarydisplay.SecondaryDisplayLauncher t3}

         topDisplayFocusedRootTask=Task{77aa10 #3 type=home A=10094:com.android.launcher3 U=0 visible=true visibleRequested=true mode=fullscreen translucent=false sz=1}
         mLastFocusedRootTask=Task{8a1c2f #212 type=standard A=10187:org.example.emulator U=0}
         topResumedActivity=ActivityRecord{9b2c44 u0 com.android.launcher3/.secondarydisplay.SecondaryDisplayLauncher t3}
    """.trimIndent()

    @Test fun findsTheAppInFrontOfEachDisplay() {
        // Not the global topResumedActivity (the stock launcher took that when the companion died).
        assertEquals("org.example.emulator", CompanionRestore.frontPackage(dump))
        assertEquals("com.android.launcher3", CompanionRestore.frontPackage(dump, displayId = 4))
        assertNull(CompanionRestore.frontPackage(dump, displayId = 2))
    }

    @Test fun findsTheTaskOfTheAppInFront() {
        assertEquals(CompanionRestore.Front("org.example.emulator", 212), CompanionRestore.front(dump))
        assertEquals(CompanionRestore.Front("com.android.launcher3", 3), CompanionRestore.front(dump, displayId = 4))
        assertEquals(-1, CompanionRestore.front("topResumedActivity=ActivityRecord{1 u0 a.b/.C}")?.task)
    }

    @Test fun pausedActivitiesDontCount() {
        val gameGone = dump.lineSequence().filterNot { "org.example.emulator/" in it && "Resumed" in it }.joinToString("\n")
        // Only Tandem's paused record and the game's history remain on display 0: nothing is resumed there.
        assertNull(CompanionRestore.frontPackage(gameGone))
    }

    @Test fun olderLayoutsFallBackToTheTopResumedActivity() {
        val old = """
            mFocusedActivity: ActivityRecord{1 u0 org.yuzu.yuzu_emu.ea/org.yuzu.yuzu_emu.activities.EmulationActivity t9}
            topResumedActivity=ActivityRecord{1 u0 org.yuzu.yuzu_emu.ea/org.yuzu.yuzu_emu.activities.EmulationActivity t9}
        """.trimIndent()
        assertEquals("org.yuzu.yuzu_emu.ea", CompanionRestore.frontPackage(old))
        assertNull(CompanionRestore.frontPackage(""))
    }

    private val now = 1_700_000_000_000L
    private val info = CompanionInfo(
        key = "switch/Hades II.nsp", title = "Hades II", system = "Switch", systemId = "switch",
        hero = null, box = null, logo = null, mode = GameCompanion.ART, pkg = "org.example.emulator", start = now - 120_000,
    )

    private fun should(
        info: CompanionInfo? = this.info,
        front: String? = "org.example.emulator",
        session: String? = this.info.key,
        hidden: Boolean = false,
        singleScreen: Boolean = false,
        second: Boolean = true,
        at: Long = now,
        processStart: Long? = null,
    ) = CompanionRestore.shouldRestore(info, front, session, hidden, singleScreen, second, at, processStart)

    @Test fun notForAnAppOpenedAgainSince() {
        // Started before the companion (or with it): still the same visit.
        assertTrue(should(processStart = info.start - 600_000))
        assertTrue(should(processStart = info.start + 5_000))
        // Came up a minute after: reopened outside Tandem, maybe with another game.
        assertFalse(should(processStart = info.start + 60_000))
    }

    @Test fun restoresWhenTheGameIsStillInFront() {
        assertTrue(should())
        assertTrue(should(info = info.copy(mode = GameCompanion.TANDEM)))
    }

    @Test fun neverWhenTheGameIsntInFront() {
        assertFalse(should(front = "io.github.zahakj.tandem"))
        assertFalse(should(front = "com.android.launcher3"))
        // Shizuku couldn't tell.
        assertFalse(should(front = null))
        // Started through "any app": no package to check.
        assertFalse(should(info = info.copy(pkg = null), front = null))
    }

    @Test fun neverForHiddenGamesOrAnotherGamesSession() {
        assertFalse(should(hidden = true))
        // Another game's session is open. A closed one (a visit to Tandem's home) is fine while the game is in front.
        assertTrue(should(session = null))
        assertFalse(should(session = "snes/Other.sfc"))
        assertFalse(should(info = null))
    }

    @Test fun neverWithoutABottomScreenOrWhenStale() {
        assertFalse(should(singleScreen = true))
        assertFalse(should(second = false))
        assertFalse(should(info = info.copy(mode = GameCompanion.OFF)))
        assertFalse(should(at = info.start + CompanionRestore.MAX_AGE_MS + 1))
        assertFalse(should(at = info.start - 1))
    }

    /** After an update: the library comes back over the stock launcher Android left on the main display. */
    @Test fun libraryComesBackAfterAnUpdate() {
        val own = "io.github.zahakj.tandem"
        val homes = setOf(own, "com.android.launcher3")
        fun back(was: Boolean = false, session: Boolean = false, home: Boolean = true, looked: Boolean = true, front: String? = "com.android.launcher3") =
            UpdateReturn.shouldBringBack(was, session, home, looked, front, own, homes)
        // The Thor after `adb install -r`: launcher3's Recents on top, Tandem the default Home.
        assertTrue(back())
        assertTrue(back(front = null))
        assertTrue(back(was = true, home = false, looked = false, front = null))
        // A game's session is open, the library is already there, or another app is in front.
        assertFalse(back(session = true, was = true))
        assertFalse(back(front = own, was = true))
        assertFalse(back(front = "org.example.browser"))
        // Not the default Home, or nothing seen without Shizuku: only when it was in front.
        assertFalse(back(home = false))
        assertFalse(back(looked = false, front = null))
    }

    private val T = "io.github.zahakj.tandem"

    @Test fun reclaimsHomeOnlyWhenAndroidLostIt() {
        // Android dropped the default Home while the package was replaced: Home resolves to its chooser.
        assertTrue(UpdateReturn.shouldReclaimHome(wasHome = true, homeNow = false, resolvesTo = UpdateReturn.RESOLVER_PKG, self = T))
        assertTrue(UpdateReturn.shouldReclaimHome(wasHome = true, homeNow = false, resolvesTo = null, self = T))
        // Only the role was dropped: Home still resolves to Tandem, but Tandem doesn't hold the role.
        assertTrue(UpdateReturn.shouldReclaimHome(wasHome = true, homeNow = false, resolvesTo = T, self = T))
        // Still the Home, never was, or the user picked another Home app.
        assertFalse(UpdateReturn.shouldReclaimHome(wasHome = true, homeNow = true, resolvesTo = T, self = T))
        assertFalse(UpdateReturn.shouldReclaimHome(wasHome = false, homeNow = false, resolvesTo = UpdateReturn.RESOLVER_PKG, self = T))
        assertFalse(UpdateReturn.shouldReclaimHome(wasHome = true, homeNow = false, resolvesTo = "com.android.launcher3", self = T))
    }
}
