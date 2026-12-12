package io.github.zahakj.tandem.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Test

class IidbTest {
    private fun parse(status: String) = IidbClient.parseArtwork(Json.parseToJsonElement("""
        {"match":{"status":"$status"},"artwork":{
            "boxart":[{"url":"file:///sdcard/local"},{"url":"https://assets.iisu.network/box.png"}],
            "background":[],"soundbite":[{"url":"https://assets.iisu.network/sound.mp3"}]
        }}
    """).jsonObject, IidbClient.supported)

    @Test fun onlyAcceptedMatchesSupplyArt() {
        assertTrue(parse("needs_choice").isEmpty())
        assertTrue(parse("not_found").isEmpty())
    }

    @Test fun mapsPartialResultsAndIgnoresOtherMedia() {
        val result = parse("matched")
        assertEquals(listOf("https://assets.iisu.network/box.png"), result[MediaKind.Box])
        assertTrue(result.getValue(MediaKind.Hero).isEmpty())
        assertTrue(result.getValue(MediaKind.Logo).isEmpty())
        assertEquals(1, result.values.flatten().size)
    }
    @Test fun keepsSoundbitesSeparateFromPictures() {
        val reply = Json.parseToJsonElement("""
            {"match":{"status":"matched"},"artwork":{"soundbite":[{"url":"https://assets.iisu.network/song.mp3"}]}}
        """).jsonObject
        assertEquals(listOf("https://assets.iisu.network/song.mp3"), IidbClient.assetUrls(reply, "soundbite"))
        assertTrue(IidbClient.parseArtwork(reply, IidbClient.supported).values.flatten().isEmpty())
    }
}
