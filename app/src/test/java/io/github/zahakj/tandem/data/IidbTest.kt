package io.github.zahakj.tandem.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.TimeUnit

class IidbTest {
    @get:Rule val temp = TemporaryFolder()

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

    @Test fun onlyConfirmedAbsenceCountsAsASoundbiteMiss() {
        fun missing(status: String, reason: String, entries: String = "[]"): Boolean {
            val result = Json.parseToJsonElement("""
                {"match":{"status":"$status"},"artwork":{"soundbite":$entries},"missing_artwork":{"soundbite":"$reason"}}
            """).jsonObject
            return IidbClient.soundbiteMissing(result)
        }
        assertTrue(missing("matched", "missing"))
        assertFalse(missing("needs_choice", "missing"))
        assertFalse(missing("not_found", "missing"))
        assertFalse(missing("matched", "filtered"))
        assertFalse(missing("matched", "ineligible"))
        assertFalse(missing("matched", "missing", "null"))
        assertFalse(missing("matched", "missing", """[{"url":"file:///invalid"}]"""))
        assertFalse(IidbClient.soundbiteMissing(Json.parseToJsonElement("""
            {"match":{"status":"matched"},"artwork":{"soundbite":[]}}
        """).jsonObject))
    }

    @Test fun soundbiteMissExpiresAndDoesNotBlockRefreshOrAnotherQuery() {
        val clip = File(temp.root, "game")
        val miss = SoundbiteCache.missFile(clip, "Game", "Nintendo DS", Region.US)
        assertTrue(SoundbiteCache.needsDownload(clip, miss, refresh = false))

        SoundbiteCache.rememberMiss(miss)
        assertFalse(SoundbiteCache.needsDownload(clip, miss, refresh = false))
        assertTrue(SoundbiteCache.needsDownload(clip, miss, refresh = true))

        val otherTitle = SoundbiteCache.missFile(clip, "Another game", "Nintendo DS", Region.US)
        val otherRegion = SoundbiteCache.missFile(clip, "Game", "Nintendo DS", Region.JP)
        assertTrue(SoundbiteCache.needsDownload(clip, otherTitle, refresh = false))
        assertTrue(SoundbiteCache.needsDownload(clip, otherRegion, refresh = false))
        assertTrue(miss.setLastModified(System.currentTimeMillis() - TimeUnit.DAYS.toMillis(8)))
        assertTrue(SoundbiteCache.needsDownload(clip, miss, refresh = false))

        clip.writeText("cache entry")
        assertFalse(SoundbiteCache.needsDownload(clip, miss, refresh = false))
    }
}
