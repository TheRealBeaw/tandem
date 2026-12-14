package io.github.zahakj.tandem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Close game for the apps whose game activity's class lives in another package than the app (Peanuts Native+, Eden
 * Duo, the Vita port): seen as running under the app's own package, and closed by it, every task of it included.
 * Dumps in the Thor's own format (Android 13), both ways it writes the record.
 */
class CloseTargetsTest {
    private val plus = "dev.nxnative.android.peanuts.plus"
    private val duo = "io.github.zahakj.edenduo"
    private val port = "com.gravityport.app.bootstrap"

    private val dump = """
        Display #0 (activities from top to bottom):
          * Task{a1 #16619 type=standard A=10160:dev.nxnative.android.peanuts.plus.game U=0 visible=false mode=fullscreen}
            * Hist  #0: ActivityRecord{6e6da57 u0 $plus/dev.nxnative.android.GameActivity} t16619}
          * Task{a2 #16964 type=standard A=10152:$duo U=0 visible=false mode=fullscreen}
            * Hist  #0: ActivityRecord{69034ed u0 $duo/org.yuzu.yuzu_emu.activities.EmulationActivity t16964}
          * Task{a3 #301 type=standard A=10171:$port U=0 visible=false mode=fullscreen}
            * Hist  #1: ActivityRecord{51f9a7 u0 $port/com.gravityport.app.Game60Activity t301}
            * Hist  #0: ActivityRecord{77c0e1 u0 $port/com.gravityport.app.LauncherActivity t301}
          * Task{a4 #16944 type=standard A=10155:io.github.zahakj.tandem U=0 visible=true mode=fullscreen}
            * Hist  #0: ActivityRecord{8721faa u0 io.github.zahakj.tandem/.MainActivity t16944}
        Display #4 (activities from top to bottom):
          * Task{b1 #16620 type=standard A=10160:dev.peanuts.companion U=0 visible=true mode=fullscreen}
            * Hist  #0: ActivityRecord{c0ffee1 u0 $plus/dev.peanuts.CompanionScreen t16620}
          * Task{b2 #16942 type=standard A=10155:io.github.zahakj.tandem U=0 visible=true mode=fullscreen}
            * Hist  #0: ActivityRecord{da478ea u0 io.github.zahakj.tandem/.SecondaryHomeActivity t16942}
    """.trimIndent()

    private val tasks = RunningTasks.parse(dump)!!

    @Test fun eachIsSeenPlayingUnderItsOwnPackage() {
        val names = setOf(plus, "$plus:game", duo, port, "io.github.zahakj.tandem")
        val snap = Processes.Snapshot(names, tasks)
        for (pkg in listOf(plus, duo, port)) assertTrue(pkg, snap.playing(pkg))
        // Only the game process left (the launcher's process gone): still running, still closable.
        assertTrue(Processes.Snapshot(setOf("$plus:game"), tasks).playing(plus))
    }

    @Test fun closeRemovesEveryTaskOfTheApp() {
        // Peanuts' companion on the second screen is a task of its own, under the same package.
        assertEquals(listOf(16619, 16620), RunningGames.closeTasks(tasks, plus))
        assertEquals(listOf(16964), RunningGames.closeTasks(tasks, duo))
        assertEquals(listOf(301), RunningGames.closeTasks(tasks, port))
    }

    @Test fun neverTandemsOwnOrAnotherAppsTasks() {
        assertEquals(emptyList<Int>(), RunningGames.closeTasks(tasks, "dev.nxnative.android.peanuts"))
        assertEquals(emptyList<Int>(), RunningGames.closeTasks(tasks, "org.yuzu.yuzu_emu"))
        assertEquals(emptyList<Int>(), RunningGames.closeTasks(null, plus))
    }

    @Test fun theRunningListKeepsThemUntilClosed() {
        val running = listOf(plus, duo, port).map { RunningGame(it, it, null, 1) }
        assertEquals(running, RunningGames.stillOpen(running, tasks))
    }
}
