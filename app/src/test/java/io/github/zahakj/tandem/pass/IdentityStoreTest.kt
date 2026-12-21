package io.github.zahakj.tandem.pass

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import kotlin.random.Random

/** Keeping the identity seed (IdentityStore.kt), with a plain AES key standing in for the Android keystore's. */
class IdentityStoreTest {
    private lateinit var dir: File
    private val file get() = File(dir, "pass-identity.bin")
    /** The keystore's key, or null while the keystore is unusable. */
    private var key: SecretKey? = SecretKeySpec(Random(1).nextBytes(32), "AES")
    private var usable = true

    @Before fun setUp() {
        dir = Files.createTempDirectory("tpid").toFile()
        IdentityStore.keySource = { if (usable) key else null }
        IdentityStore.dropKey = { key = SecretKeySpec(Random(99).nextBytes(32), "AES") }
        IdentityStore.warn = {}
        IdentityStore.forgetCached()
    }

    @After fun tearDown() {
        IdentityStore.forgetCached()
        dir.deleteRecursively()
    }

    private fun mode() = file.readBytes()[5].toInt()

    private fun restart() = IdentityStore.forgetCached()

    @Test fun madeSealedAndTheSameNextTime() {
        val id = IdentityStore.get(dir)!!
        assertEquals(1, mode())
        restart()
        assertArrayEquals(id.publicKey, IdentityStore.get(dir)!!.publicKey)
        assertFalse(IdentityStore.unreadable)
    }

    @Test fun aPlainSeedIsSealedOnceTheKeystoreWorks() {
        usable = false
        val id = IdentityStore.get(dir)!!
        assertEquals(0, mode())
        restart()
        usable = true
        assertArrayEquals(id.publicKey, IdentityStore.get(dir)!!.publicKey)
        assertEquals(1, mode())
        restart()
        assertArrayEquals(id.publicKey, IdentityStore.get(dir)!!.publicKey)
    }

    @Test fun aKeystoreThatSealsButCantOpenLeavesThePlainSeed() {
        usable = false
        val id = IdentityStore.get(dir)!!
        restart()
        // Seals with one key, then hands back another to open: the read-back fails, so nothing is replaced.
        usable = true
        var calls = 0
        IdentityStore.keySource = { create -> if (create) key else SecretKeySpec(Random(5 + calls++).nextBytes(32), "AES") }
        assertArrayEquals(id.publicKey, IdentityStore.get(dir)!!.publicKey)
        assertEquals(0, mode())
    }

    @Test fun aLostKeyIsReportedAndStartingFreshWorks() {
        val id = IdentityStore.get(dir)!!
        restart()
        // The keystore lost its key: the file is kept, nothing is made in its place, and it says so.
        key = SecretKeySpec(Random(2).nextBytes(32), "AES")
        val bytes = file.readBytes()
        assertNull(IdentityStore.get(dir))
        assertTrue(IdentityStore.unreadable)
        assertArrayEquals(bytes, file.readBytes())
        // A keystore not ready at all reads the same way.
        usable = false
        assertNull(IdentityStore.get(dir))
        assertTrue(IdentityStore.unreadable)
        // The owner starts fresh: a new identity, sealed, readable from then on.
        usable = true
        val fresh = IdentityStore.reset(dir)!!
        assertFalse(IdentityStore.unreadable)
        assertFalse(fresh.publicKey.contentEquals(id.publicKey))
        restart()
        assertArrayEquals(fresh.publicKey, IdentityStore.get(dir)!!.publicKey)
    }

    @Test fun anIdentityThatCantBeSavedIsntUsed() {
        // The folder is a file: nothing can be written there.
        val notADir = File(dir, "blocked").apply { writeText("x") }
        assertNull(IdentityStore.get(notADir))
        restart()
        assertNotNull(IdentityStore.get(dir))
    }

    @Test fun garbageFilesNeverThrow() {
        val rnd = Random(3)
        repeat(300) {
            restart()
            file.writeBytes(rnd.nextBytes(rnd.nextInt(0, 80)).also { b -> if (b.size > 5 && it % 2 == 0) { "TPID".toByteArray().copyInto(b); b[4] = 1; b[5] = (it % 3).toByte() } })
            IdentityStore.get(dir)
        }
    }
}
