package io.github.zahakj.tandem

import io.github.zahakj.tandem.data.Packaging
import io.github.zahakj.tandem.ui.CartKind
import io.github.zahakj.tandem.ui.Device
import io.github.zahakj.tandem.ui.Devices
import io.github.zahakj.tandem.ui.SystemColors
import io.github.zahakj.tandem.ui.SystemMakers
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

/** Nintendo Switch 2 as a system of its own, with what each system has: a player, a look, a case. */
class Switch2SystemTest {
    private val switch2: JsonObject by lazy {
        Json.parseToJsonElement(File("src/main/assets/platforms.json").readText()).jsonObject
            .getValue("platforms").jsonArray.map { it.jsonObject }.single { it.getValue("id").jsonPrimitive.content == "switch2" }
    }

    @Test fun playsInBananaNativeByItsFilePathWithAsterwakeAndPeanutsNativePlusBeside() {
        val players = switch2.getValue("players").jsonArray.map { it.jsonObject }
        val banana = players.first()
        assertEquals("dev.bananative.android/dev.bananative.android.Launch", banana.getValue("component").jsonPrimitive.content)
        assertEquals("extra-path:game", banana.getValue("game").jsonPrimitive.content)
        assertEquals(
            listOf(BananaNative.ASTERWAKE, PeanutsNative.PLUS),
            players.drop(1).map { it.getValue("component").jsonPrimitive.content.substringBefore('/') },
        )
    }

    @Test fun onlyPeanutsNativePlusRowsForTheGamesOwnFileCount() {
        val path = "/storage/emulated/0/ROMs/switch2/Sky Relay.nup"
        val row = PeanutsNative.Entry("0400AA0011220000", "Sky Relay", "ready", false)
        val own = mapOf(path to row)
        val namesake = mapOf("/storage/emulated/0/ROMs/switch/Sky Relay.nsp" to row)
        assertEquals(row, PeanutsNative.switch2Row(mapOf(PeanutsNative.PLUS to own), PeanutsNative.PLUS, path, "Sky Relay"))
        assertNull(PeanutsNative.switch2Row(mapOf(PeanutsNative.PKG to own), PeanutsNative.PKG, path, "Sky Relay"))
        assertNull(PeanutsNative.switch2Row(mapOf(PeanutsNative.PLUS to namesake), PeanutsNative.PLUS, path, "Sky Relay"))
    }

    @Test fun itsArtAlsoGoesBySwitch() {
        // Like the 3DS's ["n3ds", "3ds"]: the scrapers' Switch ids and the art kept under Switch's name reach its games.
        assertEquals(listOf("switch2", "switch"), switch2.getValue("art").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test fun hasItsOwnLookApartFromSwitchs() {
        assertEquals(Device.Hybrid, Devices.of("switch2"))
        assertEquals(CartKind.Switch2Card, CartKind.of("switch2"))
        assertEquals(CartKind.SwitchCard, CartKind.of("switch"))
        assertNotEquals(SystemColors.of("switch"), SystemColors.of("switch2"))
        assertEquals("Nintendo", SystemMakers.of("switch2"))
        assertEquals("switch2", Packaging.of(listOf("switch2", "switch2", "switch"))!!.key)
    }
}
