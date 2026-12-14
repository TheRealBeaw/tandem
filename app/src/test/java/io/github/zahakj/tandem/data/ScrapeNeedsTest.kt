package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which games a library scrape goes after, and what it fetches for them: the same as Find art. */
class ScrapeNeedsTest {
    private fun options(s: ScrapeSettings = ScrapeSettings(), mode: ScrapeMode? = null, also: Set<MediaKind> = emptySet()) =
        ScrapeOptions.from(s, mode, also, sources = ScrapeSource.entries.toList())

    @Test fun everyScrapeAsksForTheCoreArtWhateverIsPicked() {
        val o = options(ScrapeSettings(kinds = setOf(MediaKind.Box)))
        assertTrue(o.kinds.containsAll(setOf(MediaKind.Box, MediaKind.Hero, MediaKind.Logo, MediaKind.Gameplay)))
        // Extras picked on the scrape screen come along too.
        assertTrue(MediaKind.Video in options(ScrapeSettings(kinds = setOf(MediaKind.Video))).kinds)
    }

    @Test fun findArtAndLibraryScrapeAskForTheSameThings() {
        val s = ScrapeSettings(kinds = setOf(MediaKind.Title), details = setOf(MetaType.Description, MetaType.Year))
        val library = options(s)
        val findArt = options(s, ScrapeMode.Refresh)
        assertEquals(library.kinds, findArt.kinds)
        assertEquals(library.types, findArt.types)
    }

    @Test fun aGameWithBoxAndDescriptionStillGetsHeroAndLogo() {
        // The owner's report: a new Switch game had box art and a description, so "Missing basics" skipped it.
        val m = GameMeta(title = "Moon Hop", description = "x", genres = listOf("Platform"), developer = "d", year = 2024, players = "1", rating = 0.8f)
        val has = { k: MediaKind -> k == MediaKind.Box }
        val (kinds, _) = options(ScrapeSettings(details = MetaType.entries.toSet() - MetaType.TimeToBeat)).needs(m, has)
        assertEquals(listOf(MediaKind.Hero, MediaKind.Logo, MediaKind.Gameplay), MediaKind.entries.filter { it in kinds })
    }

    @Test fun aCompleteGameIsLeftAlone() {
        val m = GameMeta(title = "Moon Hop", description = "x", genres = listOf("Platform"), developer = "d", year = 2024, players = "1", rating = 0.8f, timeToBeat = TimeToBeat(1))
        val (kinds, types) = options().needs(m) { true }
        assertTrue(kinds.isEmpty() && types.isEmpty())
    }

    @Test fun detailsAreOnlyAskedOfSourcesThatHaveThem() {
        // Time to beat picked with HowLongToBeat off counted every game as missing details, every run.
        val s = ScrapeSettings(details = setOf(MetaType.Description, MetaType.TimeToBeat))
        val m = GameMeta(title = "Moon Hop", description = "x")
        assertTrue(ScrapeOptions.from(s, sources = listOf(ScrapeSource.SteamGridDb)).needs(m) { true }.second.isEmpty())
        assertEquals(listOf(MetaType.TimeToBeat), ScrapeOptions.from(s, sources = listOf(ScrapeSource.Hltb)).needs(m) { true }.second)
    }

    @Test fun artNoSourceHadIsLeftUntilRedo() {
        val missed = { k: MediaKind -> k == MediaKind.Logo }
        val (kinds, _) = options().needs(GameMeta(), missed) { it == MediaKind.Box }
        assertFalse(MediaKind.Logo in kinds)
        assertTrue(MediaKind.Hero in kinds)
        assertTrue(MediaKind.Logo in options(mode = ScrapeMode.Refresh).needs(GameMeta(), missed) { true }.first)
    }

    @Test fun artTheUserPickedIsNeverReplaced() {
        val m = GameMeta(lockedFields = setOf(MediaKind.Hero.field, MetaField.DESCRIPTION))
        for (mode in ScrapeMode.entries) {
            val (kinds, types) = options(mode = mode).needs(m) { false }
            assertFalse("$mode replaced a picked hero", MediaKind.Hero in kinds)
            assertFalse("$mode replaced an edited description", MetaType.Description in types)
            assertTrue(MediaKind.Logo in kinds)
        }
    }

    @Test fun redoEverythingFetchesWhatIsThere() {
        val (kinds, types) = options(mode = ScrapeMode.Refresh).needs(GameMeta(description = "x")) { true }
        assertTrue(kinds.containsAll(ScrapeOptions.CORE_KINDS))
        assertTrue(MetaType.Description in types)
    }

    @Test fun olderSettingsReadAsFillInWhatIsMissing() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; coerceInputValues = true }
        val s = json.decodeFromString(ScrapeSettings.serializer(), """{"mode":"Basics","replaceLocked":true}""")
        assertEquals(ScrapeMode.Missing, s.mode)
        assertEquals(ScrapeMode.Refresh, json.decodeFromString(ScrapeSettings.serializer(), """{"mode":"Refresh"}""").mode)
    }

    @Test fun detailsOffMeansArtOnly() {
        val (_, types) = options(ScrapeSettings(metadata = false)).needs(GameMeta()) { false }
        assertTrue(types.isEmpty())
    }
}
