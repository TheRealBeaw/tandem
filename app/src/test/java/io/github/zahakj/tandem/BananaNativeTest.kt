package io.github.zahakj.tandem

import io.github.zahakj.tandem.PlayerChoices.Does
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Asterwake (and Banana Native): picked for a Switch or Switch 2 game, started by the game's path. */
class BananaNativeTest {
    private val duo = LaunchSpec(
        "Eden Duo", "io.github.zahakj.edenduo/org.yuzu.yuzu_emu.activities.EmulationActivity", "android.nfc.action.TECH_DISCOVERED", "data", emptyMap(),
    )
    private val peanuts = LaunchSpec("Peanuts Native", "${PeanutsNative.PKG}/dev.peanuts.launch.LaunchActivity", null, "none", emptyMap())
    private val plus = peanuts.copy(name = "Peanuts Native+", component = "${PeanutsNative.PLUS}/dev.peanuts.launch.LaunchActivity")
    private val aster = LaunchSpec("Asterwake", "dev.asterwake.android/dev.asterwake.android.Launch", null, "extra-path:game", emptyMap())

    private fun players(id: String): List<JsonObject> =
        Json.parseToJsonElement(File("src/main/assets/platforms.json").readText()).jsonObject
            .getValue("platforms").jsonArray.map { it.jsonObject }.single { it.getValue("id").jsonPrimitive.content == id }
            .getValue("players").jsonArray.map { it.jsonObject }

    @Test fun startsThroughItsFrontendAliasWithTheGamesPath() {
        // Asterwake's FrontendLaunch (android/FRONTENDS.md): the exported alias <package>.Launch, no action, extra "game".
        for (system in listOf("switch", "switch2")) {
            val row = players(system).single { it.getValue("name").jsonPrimitive.content == "Asterwake" }
            assertEquals("dev.asterwake.android/dev.asterwake.android.Launch", row.getValue("component").jsonPrimitive.content)
            assertEquals("", row.getValue("action").jsonPrimitive.content)
            assertEquals("extra-path:game", row.getValue("game").jsonPrimitive.content)
        }
        assertEquals(BananaNative.ASTERWAKE, aster.packageName)
        assertTrue(BananaNative.isBanana(aster.packageName))
        assertTrue(BananaNative.isNative(plus.packageName))
        assertFalse(BananaNative.isNative(duo.packageName))
    }

    @Test fun comesAfterTheOthersSoNoDefaultChanges() {
        assertEquals("Asterwake", players("switch").last().getValue("name").jsonPrimitive.content)
        assertEquals(listOf("Banana Native", "Asterwake", "Peanuts Native+"), players("switch2").map { it.getValue("name").jsonPrimitive.content })
    }

    @Test fun getsThePackagePeanutsMadeOfADump() {
        val dump = File("/storage/emulated/0/ROMs/switch/Moss Valley.nsp")
        val inFolder = File("/storage/emulated/0/ROMs/switch/Moss Valley/Moss Valley.nup")
        val beside = File("/storage/emulated/0/ROMs/switch/Moss Valley.nup")
        assertEquals(inFolder, BananaNative.packageFor(dump) { it == inFolder || it == beside })
        assertEquals(beside, BananaNative.packageFor(dump) { it == beside })
        assertNull(BananaNative.packageFor(dump) { false })
        // A package is handed over as it is.
        assertNull(BananaNative.packageFor(inFolder) { true })
    }

    @Test fun onlyItGetsThePackageAndNeverForAnUnpackedGame() {
        val sw = Platform("switch", "Nintendo Switch", "Switch", listOf("switch"), setOf("nsp"), emptySet(), listOf("switch"), listOf(duo, aster))
        val dir = kotlin.io.path.createTempDirectory("tandem-aster").toFile()
        try {
            val dump = File(dir, "Moss Valley.nsp").apply { writeText("") }
            val nup = File(dir, "Moss Valley/Moss Valley.nup").apply { parentFile!!.mkdirs(); writeText("") }
            val game = Game(sw, dump, "Moss Valley", null)
            assertEquals(nup, BananaNative.launchFile(game, aster))
            assertNull(BananaNative.launchFile(game, duo))
            assertNull(BananaNative.launchFile(game.copy(file = File(dir, "Moss Valley"), unpacked = true), aster))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test fun sayItStartsOrOpensToPrepare() {
        assertEquals(Does.NativeOrPrepare, PlayerChoices.does(aster))
        assertEquals(Does.NativeOrPrepare, PlayerChoices.does(aster, plays = true))
    }

    @Test fun aSwitchGameListsItButNeverDefaultsToItWhileAnythingElsePlays() {
        val all = listOf(duo, peanuts, plus, aster)
        assertEquals(all, PlayerChoices.forSwitch(all, switch2 = false, peanutsOnly = false, app = null))
        assertEquals(duo, PlayerChoices.switchDefault(all, false) { false })
        assertEquals(plus, PlayerChoices.switchDefault(listOf(peanuts, plus, aster), false) { it == plus })
        // Nothing else can play it (only native apps installed, none of Peanuts has built it): Asterwake.
        assertEquals(aster, PlayerChoices.switchDefault(listOf(peanuts, aster), false) { false })
    }

    @Test fun aSwitch2GamePlaysInPeanutsNativePlusOrIt() {
        val all = listOf(duo, peanuts, plus, aster)
        assertEquals(listOf(plus, aster), PlayerChoices.forSwitch(all, switch2 = true, peanutsOnly = false, app = null))
        assertEquals(plus, PlayerChoices.switchDefault(listOf(plus, aster), true) { false })
        assertEquals(aster, PlayerChoices.switchDefault(listOf(aster), true) { false })
    }

    @Test fun aPackageOrUnpackedGameListsItAfterPeanuts() {
        val all = listOf(duo, aster, peanuts, plus)
        assertEquals(listOf(plus, peanuts, aster), PlayerChoices.forSwitch(all, switch2 = false, peanutsOnly = true, app = PeanutsNative.PLUS))
        assertEquals(listOf(aster), PlayerChoices.forSwitch(listOf(duo, aster), switch2 = false, peanutsOnly = true, app = null))
    }

    @Test fun onlyItsGameScreenIsAGame() {
        // Its Home (MainActivity) left open after a game is no game to bring back.
        assertTrue(RunningTasks.isGameActivity("dev.nxnative.android.GameActivity"))
        assertFalse(RunningTasks.isGameActivity("dev.nxnative.android.MainActivity"))
        assertFalse(RunningTasks.isGameActivity("dev.nxnative.android.ThorLowerScreen"))
    }

    @Test fun leavesTheBottomScreenToTandemOffTheThor() {
        // Asterwake draws on the lower screen only on the Thor (its ThorLowerScreen); elsewhere Tandem keeps it.
        assertTrue(BananaNative.fillsLowerScreen(BananaNative.ASTERWAKE, "AYN Thor"))
        assertFalse(BananaNative.fillsLowerScreen(BananaNative.ASTERWAKE, "Odin3"))
        assertFalse(BananaNative.fillsLowerScreen(BananaNative.BANANA, "AYN Thor"))
    }

    @Test fun aBuildBesideAsterwakePlaysTheSameWayRightAfterIt() {
        val switch2 = Platform(
            id = "switch2", title = "Nintendo Switch 2", shortName = "Switch 2", folders = listOf("switch2"), extensions = emptySet(),
            skipDirs = emptySet(), artIds = listOf("switch2"), allPlayers = listOf(aster, plus),
        )
        val with = BananaNative.withVariants(switch2)
        val awk = with.allPlayers[1]
        assertEquals(listOf(aster, awk, plus), with.allPlayers)
        assertEquals("dev.nxnative.android.awk/dev.nxnative.android.awk.Launch", awk.component)
        assertEquals(aster.game, awk.game)
        assertEquals(aster.action, awk.action)
        assertTrue(BananaNative.isBanana(awk.packageName))
        assertTrue(BananaNative.isAsterwake(awk.packageName))
        assertEquals(Does.NativeOrPrepare, PlayerChoices.does(awk))
        // Once is enough, and a system without Asterwake is left alone.
        assertEquals(with, BananaNative.withVariants(with))
        val psp = switch2.copy(id = "psp", allPlayers = listOf(plus))
        assertEquals(psp, BananaNative.withVariants(psp))
    }
}
