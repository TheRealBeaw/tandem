package io.github.zahakj.tandem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which RetroArch core a player loads, and reading the cores folder (RetroArchCores.kt). */
class RetroArchCoresTest {
    private val genesis = Platforms.retroArch("RetroArch · Genesis Plus GX", "genesis_plus_gx")

    @Test fun readsTheFolderAndFileOfTheCore() {
        assertEquals(
            RetroArchCores.Core("/data/data/com.retroarch.aarch64/cores", "genesis_plus_gx_libretro_android.so"),
            RetroArchCores.core(genesis),
        )
    }

    @Test fun aPlayerThatIsNotACoreHasNone() {
        val other = genesis.copy(extras = emptyMap())
        assertNull(RetroArchCores.core(other))
    }

    @Test fun anotherRetroArchBuildUsesItsOwnFolder() {
        val spec = Platforms.retroArch("RetroArch · mGBA", "mgba", pkg = "com.retroarch")
        assertEquals("/data/data/com.retroarch/cores", RetroArchCores.core(spec)?.dir)
    }

    @Test fun theCoreNameIsWhatFollowsTheDot() {
        assertEquals("Genesis Plus GX", RetroArchCores.coreName(genesis))
        assertEquals("Mupen64Plus", RetroArchCores.coreName(genesis.copy(name = "Mupen64Plus")))
    }

    @Test fun listingKeepsTheFileNames() {
        val files = RetroArchCores.files("bsnes_libretro_android.so\ngenesis_plus_gx_wide_libretro_android.so\n")
        assertEquals(setOf("bsnes_libretro_android.so", "genesis_plus_gx_wide_libretro_android.so"), files)
    }

    @Test fun anEmptyListingMeansNothingIsKnown() {
        assertNull(RetroArchCores.files(""))
        assertNull(RetroArchCores.files("\n  \n"))
        assertNull(RetroArchCores.files(null))
    }

    @Test fun theWideCoreIsNotTheNormalOne() {
        val files = RetroArchCores.files("genesis_plus_gx_wide_libretro_android.so")!!
        assertFalse(RetroArchCores.core(genesis)!!.file in files)
        assertTrue("genesis_plus_gx_wide_libretro_android.so" in files)
    }
}
