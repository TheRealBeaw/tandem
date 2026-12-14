package io.github.zahakj.tandem

import io.github.zahakj.tandem.PlayerChoices.Does
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Native ports of Vita games: offered and chosen for their own games only, opened from their launcher (VitaPorts.kt). */
class VitaPortsTest {
    @get:Rule val tmp = TemporaryFolder()

    private val pkg = "com.gravityport.app.bootstrap"
    private val vita3k = LaunchSpec(
        "Vita3K", "org.vita3k.emulator/org.vita3k.emulator.Emulator", "android.intent.action.MAIN", "none",
        mapOf("AppStartParameters" to Extra("strings", listOf("-r", "{file.id}"))),
    )
    private val port = VitaPorts.spec(VitaPorts.port(pkg)!!)

    private fun vita(players: List<LaunchSpec>) = Platform(
        id = "psvita", title = "PlayStation Vita", shortName = "Vita", folders = listOf("psvita"), extensions = setOf("dpt", "psvita"),
        skipDirs = emptySet(), artIds = listOf("psvita"), allPlayers = players,
    )

    @Test fun opensThePortsLauncherActivityWithNoGame() {
        // The port exports only its launcher activity, and reads no extra that would start the game (only show_settings).
        assertEquals("$pkg/com.gravityport.app.LauncherActivity", port.component)
        assertEquals("android.intent.action.MAIN", port.action)
        assertEquals("none", port.game)
        assertTrue(port.extras.isEmpty())
        assertEquals(Does.NativePort, PlayerChoices.does(port))
        assertEquals(Does.NativePort, PlayerChoices.does(port, plays = true))
    }

    @Test fun isNamedGenericallyWhereverItShows() {
        assertEquals("Native port", PlayerChoices.label(port))
        assertEquals("Native port", PlayerChoices.displayName(port))
    }

    @Test fun joinsTheVitaSystemOnceAndNoOther() {
        val withPort = VitaPorts.withPorts(vita(listOf(vita3k)))
        assertEquals(listOf(vita3k, port), withPort.allPlayers)
        // Vita3K stays first: still the one to get when nothing is installed.
        assertEquals(withPort, VitaPorts.withPorts(withPort))
        val psp = vita(listOf(vita3k)).copy(id = "psp")
        assertEquals(psp, VitaPorts.withPorts(psp))
    }

    @Test fun listedAndDefaultOnlyForTheTitlesItPlays() {
        val both = listOf(vita3k, port)
        assertEquals(both, VitaPorts.forTitle(both, "PCSA00011"))
        assertEquals(both, VitaPorts.forTitle(both, "pcsa00011"))
        assertEquals(listOf(vita3k), VitaPorts.forTitle(both, "PCSE00000"))
        assertEquals(listOf(vita3k), VitaPorts.forTitle(both, null))
        assertEquals(port, VitaPorts.default(VitaPorts.forTitle(both, "PCSA00011")))
        assertEquals(vita3k, VitaPorts.default(VitaPorts.forTitle(both, "PCSE00000")))
        assertEquals(vita3k, VitaPorts.default(listOf(vita3k)))
        assertNull(VitaPorts.default(emptyList()))
    }

    @Test fun pickerShowsBothWithThePortAsDefaultAndVita3kStillThere() {
        val ps = VitaPorts.forTitle(listOf(vita3k, port), "PCSA00011")
        val rows = PlayerChoices.options(ps, VitaPorts.default(ps), chosen = null) { false }
        assertEquals(listOf("Vita3K", "Native port"), rows.map { it.name })
        assertEquals(listOf(false, true), rows.map { it.isDefault })
        assertEquals(Does.NativePort, rows[1].does)
        // Choosing Vita3K for the game is kept by its name.
        val chosen = PlayerChoices.options(ps, VitaPorts.default(ps), chosen = "Vita3K") { false }
        assertTrue(chosen[0].chosen)
    }

    @Test fun readsTheTitleIdFromTheShortcut() {
        val dpt = tmp.newFile("Sky Drift.dpt").apply { writeText("[vita_game_id] PCSA00011\n") }
        assertEquals("PCSA00011", VitaPorts.titleId(dpt))
        val plain = tmp.newFile("Other.psvita").apply { writeText("pcse00120") }
        assertEquals("PCSE00120", VitaPorts.titleId(plain))
    }

    @Test fun itsGameActivitiesCountAsPlayingAndItsScreenDoesNot() {
        val dump = """
            Display #0 (activities from top to bottom):
              * Task{8a1c2f #301 type=standard A=10250:$pkg U=0 visible=false visibleRequested=false mode=fullscreen translucent=false sz=2}
                * Hist  #1: ActivityRecord{51f9a7 u0 $pkg/com.gravityport.app.Game60Activity t301}
                * Hist  #0: ActivityRecord{77c0e1 u0 $pkg/com.gravityport.app.LauncherActivity t301}
        """.trimIndent()
        val tasks = RunningTasks.parse(dump)!!
        assertTrue(RunningTasks.inGame(tasks, pkg))
        assertEquals("com.gravityport.app.Game60Activity", RunningTasks.game(tasks, pkg)!!.cls)
        assertEquals(301, GameResume.target(tasks, pkg)!!.task)

        val menu = RunningTasks.parse(
            """
            Display #0 (activities from top to bottom):
              * Task{8a1c2f #302 type=standard A=10250:$pkg U=0 visible=true visibleRequested=true mode=fullscreen translucent=false sz=1}
                * Hist  #0: ActivityRecord{77c0e1 u0 $pkg/com.gravityport.app.LauncherActivity t302}
            """.trimIndent(),
        )!!
        assertTrue(RunningTasks.hasTask(menu, pkg))
        assertFalse(RunningTasks.inGame(menu, pkg))
        for (fps in listOf(30, 60, 120)) assertTrue(RunningTasks.isGameActivity("com.gravityport.app.Game${fps}Activity"))
        assertNull(VitaPorts.gameActivity("org.vita3k.emulator.Emulator"))
    }
}
