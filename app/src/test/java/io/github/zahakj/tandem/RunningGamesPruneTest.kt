package io.github.zahakj.tandem

import org.junit.Assert.assertEquals
import org.junit.Test

/** A game killed while Tandem wasn't in front leaves the homes' "Playing" at their next task look (Running.kt). */
class RunningGamesPruneTest {
    private val eden = "dev.eden.eden_emulator"
    private val peanuts = "dev.nxnative.android.peanuts.plus"
    private val running = listOf(RunningGame(eden, "Eden", null, 2), RunningGame(peanuts, "Peanuts+", null, 1))

    private fun act(cls: String, finishing: Boolean = false) = RunningTasks.Activity(cls, finishing)

    @Test fun aForceStoppedGameIsDropped() {
        val tasks = mapOf(eden to listOf(act("org.yuzu.yuzu_emu.activities.EmulationActivity")))
        assertEquals(listOf(eden), RunningGames.stillOpen(running, tasks).map { it.pkg })
    }

    @Test fun onlyTheMenuLeftIsNoGame() {
        val tasks = mapOf(
            eden to listOf(act("org.yuzu.yuzu_emu.activities.EmulationActivity", finishing = true), act("org.yuzu.yuzu_emu.ui.main.MainActivity")),
            peanuts to listOf(act("dev.nxnative.android.MainActivity")),
        )
        assertEquals(emptyList<String>(), RunningGames.stillOpen(running, tasks).map { it.pkg })
    }

    @Test fun aGameInTheBackgroundStays() {
        val tasks = mapOf(
            eden to listOf(act("org.yuzu.yuzu_emu.activities.EmulationActivity")),
            peanuts to listOf(act("dev.nxnative.android.GameActivity"), act("dev.nxnative.android.MainActivity")),
        )
        assertEquals(running, RunningGames.stillOpen(running, tasks))
    }

    @Test fun anUnreadableDumpDropsNothing() {
        assertEquals(running, RunningGames.stillOpen(running, null))
    }

    @Test fun asterwakeCountsOnlyItsGameActivity() {
        val aster = BananaNative.ASTERWAKE
        val list = listOf(RunningGame(aster, "Asterwake", null, 1))
        assertEquals(emptyList<RunningGame>(), RunningGames.stillOpen(list, mapOf(aster to listOf(act("$aster.MainActivity")))))
        assertEquals(list, RunningGames.stillOpen(list, mapOf(aster to listOf(act("$aster.GameActivity")))))
    }
}
