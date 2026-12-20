package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What every region declares, so a new row can't leave the rest of the scraper with a hole. */
class RegionDataTest {
    @Test fun everyDeclaredRegionCodeNamesARegion() {
        for (r in Region.entries) {
            assertNotNull("$r nearby", r.nearby)
            r.neutralBefore
        }
    }

    @Test fun nearbyListsNameEachRegionOnce() {
        for (r in Region.entries) assertEquals("$r", r.nearby.size, r.nearby.toSet().size)
    }

    @Test fun aRegionPlacingNeutralPicturesBeforeAnotherListsIt() {
        for (r in Region.entries) r.neutralBefore?.let { assertTrue("$r", it in RegionChain.of(r).steps) }
    }

    @Test fun eachCountryBelongsToOneRegionAndIsWrittenInCapitals() {
        val all = Region.entries.flatMap { it.countries }
        assertEquals(all.size, all.toSet().size)
        assertTrue(all.all { it.length == 2 && it == it.uppercase() })
    }

    @Test fun aCountryPicksItsRegion() {
        assertEquals(Region.BR, Region.fromCountry("BR"))
        assertEquals(Region.BR, Region.fromCountry("br"))
        for (c in listOf("US", "CA", "MX")) assertEquals(c, Region.US, Region.fromCountry(c))
        assertEquals(Region.JP, Region.fromCountry("JP"))
    }

    @Test fun aCountryNoRegionClaimsGetsEuropeAndNoCountryGetsTheUsa() {
        for (c in listOf("PT", "FR", "AR", "AU")) assertEquals(c, Region.EU, Region.fromCountry(c))
        assertEquals(Region.US, Region.fromCountry(""))
    }

    @Test fun iidbIsAskedWithTheNearestRegionItAccepts() {
        assertEquals(Region.US, IidbClient.requestRegion(Region.BR))
        for (r in listOf(Region.US, Region.EU, Region.JP, Region.World)) assertEquals("$r", r, IidbClient.requestRegion(r))
    }
}
