package io.github.zahakj.tandem

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Back to Tandem when the game it started ends, not when the user switched apps; the companion closes once the game
 * is gone either way (GameExit.kt).
 */
class GameExitTest {
    private val own = "io.github.zahakj.tandem"
    private val cemu = "info.cemu.cemu"

    private fun tasks(vararg pkgs: String) = pkgs.associateWith { listOf(RunningTasks.Activity("$it.EmulationActivity", finishing = false)) }

    private fun step(seen: Boolean, tasks: Map<String, List<RunningTasks.Activity>>?, front: String?, frontIsGame: Boolean = false, had: Boolean = true, menu: Int = 0) =
        GameExit.step(seen, cemu, tasks, front, own, frontIsGame, had, menu)

    @Test fun theGameCrashesOntoAnotherApp() {
        // Playing: the game is in front.
        val playing = step(seen = false, tasks(cemu, own, "com.discord"), front = cemu, had = false)
        assertEquals(GameExit.Step(seen = true, back = false, had = true), playing)
        // It crashed: its task is gone and Discord, underneath, came up. Tandem comes back (and closes the companion).
        assertEquals(GameExit.Step(seen = false, back = true, had = true), step(playing.seen, tasks(own, "com.discord"), front = "com.discord"))
        // Android's own launcher, or nothing in front yet.
        assertEquals(true, step(true, tasks(own), front = "com.android.launcher3").back)
        assertEquals(true, step(true, tasks(own), front = null).back)
    }

    @Test fun aTaskThatIsOnlyFinishingCountsAsGone() {
        val closing = mapOf(cemu to listOf(RunningTasks.Activity("$cemu.EmulationActivity", finishing = true)))
        assertEquals(true, step(true, closing, front = "com.discord").back)
    }

    @Test fun tandemAlreadyBackClosesOnlyTheCompanion() {
        assertEquals(GameExit.Step(seen = false, back = false, had = true, close = true), step(true, tasks(own), front = own))
    }

    @Test fun theUserSwitchedAppsWhileTheGameRuns() {
        // Over to a browser on purpose, the game still running: no longer "in front".
        val away = step(seen = true, tasks(cemu, "org.mozilla.ironfox"), front = "org.mozilla.ironfox")
        assertEquals(GameExit.Step(seen = false, back = false, had = true), away)
        // Then the game is closed (from Recents, say): the user stays in the browser, and the companion goes.
        assertEquals(
            GameExit.Step(seen = false, back = false, had = true, close = true),
            step(away.seen, tasks("org.mozilla.ironfox"), front = "org.mozilla.ironfox"),
        )
    }

    @Test fun homePressedDuringTheGame() {
        // Tandem came forward with the game still running: never seen in front again, so its later end only closes
        // the companion.
        val home = step(seen = true, tasks(cemu, own), front = own)
        assertEquals(false, home.seen)
        val gone = step(home.seen, tasks(own), front = "com.discord")
        assertEquals(false, gone.back)
        assertEquals(true, gone.close)
    }

    @Test fun beforeTheGameShowsNothingHappens() {
        // The emulator is still starting: no task yet, never seen. The companion stays for it.
        assertEquals(GameExit.Step(seen = false, back = false), step(false, tasks(own, "com.discord"), front = "com.discord", had = false))
    }

    @Test fun aMomentWithNothingInFrontKeepsWhatWasSeen() {
        assertEquals(GameExit.Step(seen = true, back = false, had = true), step(true, tasks(cemu), front = null))
    }

    @Test fun anotherGameTakingOverIsNotAnEnd() {
        val r = step(true, tasks("org.example.other"), front = "org.example.other", frontIsGame = true)
        assertEquals(false, r.back)
        assertEquals(false, r.close)
    }

    @Test fun anUnreadableDumpChangesNothing() {
        assertEquals(GameExit.Step(seen = true, back = false, had = true), step(true, null, front = null))
        assertEquals(GameExit.Step(seen = false, back = false), step(false, null, front = "com.discord", had = false))
    }

    /** Cemu left on its own menu: a task, but no game activity in it. */
    private fun menuOnly() = mapOf(
        cemu to listOf(RunningTasks.Activity("$cemu.MainActivity", finishing = false)),
        own to listOf(RunningTasks.Activity("$own.MainActivity", finishing = false)),
    )

    @Test fun killedWhileNothingWatchedClosesAtTheFirstLook() {
        // The companion was stopped (screen off, covered) when the game was force-stopped or killed; the watch started
        // again on show still knows the game was seen playing, so the first look closes it.
        assertEquals(GameExit.Step(seen = false, back = false, had = true, close = true), step(false, tasks(own), front = own, had = true))
        // A fresh watch that never saw the game still waits for it (an emulator still starting).
        assertEquals(false, step(false, tasks(own), front = own, had = false).close)
    }

    @Test fun theGameEndingInsideItsEmulatorClosesTheCompanionAfterTwoLooks() {
        val first = step(false, menuOnly(), front = cemu)
        assertEquals(GameExit.Step(seen = false, back = false, had = true, close = false, menu = 1), first)
        // A moment between activities isn't an end: the game back at the next look resets the count.
        val back = step(false, tasks(cemu, own), front = cemu, menu = first.menu)
        assertEquals(GameExit.Step(seen = true, back = false, had = true), back)
        // Still only the menu at the second look in a row: the companion goes, the user stays in the emulator.
        val second = step(false, menuOnly(), front = cemu, menu = first.menu)
        assertEquals(GameExit.Step(seen = false, back = false, had = true, close = true, menu = 2), second)
    }

    @Test fun theMenuBeforeTheGameStartsIsNoEnd() {
        // Starting, or preparing the game on its own Home (Asterwake): the menu shows before any game.
        repeat(3) { assertEquals(GameExit.Step(seen = false, back = false), step(false, menuOnly(), front = cemu, had = false, menu = it)) }
    }

    @Test fun peanutsCountsOnlyItsGameActivity() {
        val peanuts = "dev.nxnative.android.peanuts.plus"
        val menu = mapOf(peanuts to listOf(RunningTasks.Activity("dev.nxnative.android.MainActivity", finishing = false)))
        val playing = mapOf(peanuts to listOf(RunningTasks.Activity("dev.nxnative.android.GameActivity", finishing = false)))
        assertEquals(true, GameExit.step(false, peanuts, playing, peanuts, own, true).had)
        assertEquals(1, GameExit.step(false, peanuts, menu, peanuts, own, true, had = true).menu)
        assertEquals(true, GameExit.step(false, peanuts, menu, peanuts, own, true, had = true, menu = 1).close)
    }
}
