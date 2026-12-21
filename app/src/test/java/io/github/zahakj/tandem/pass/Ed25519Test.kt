package io.github.zahakj.tandem.pass

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.EdECPrivateKeySpec
import java.security.spec.NamedParameterSpec
import kotlin.random.Random

/** Tandem's Ed25519 (Ed25519.kt, Tink's) against RFC 8032's test vectors and the JDK's implementation. */
class Ed25519Test {
    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    private class Vector(val seed: String, val pub: String, val msg: String, val sig: String)

    // RFC 8032, section 7.1, tests 1 to 3.
    private val vectors = listOf(
        Vector(
            "9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60",
            "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a", "",
            "e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e065224901555fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b",
        ),
        Vector(
            "4ccd089b28ff96da9db6c346ec114e0f5b8a319f35aba624da8cf6ed4fb8a6fb",
            "3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c", "72",
            "92a009a9f0d4cab8720e820b5f642540a2b27b5416503f8fb3762223ebdb69da085ac1e43e15996e458f3613d0f11d8c387b2eaeb4302aeeb00d291612bb0c00",
        ),
        Vector(
            "c5aa8df43f9f837bedb7442f31dcb7b166d38535076f094b85ce3a2e0b4458f7",
            "fc51cd8e6218a1a38da47ed00230f0580816ed13ba3303ac5deb911548908025", "af82",
            "6291d657deec24024827e69c3abe01a30ce548a284743a445e3680d7db5ac3ac18ff9b538d16f290ae67f760984dc6594a7c15e9716ed28dc027beceea1ec40a",
        ),
    )

    @Test fun rfcVectors() {
        for (v in vectors) {
            assertArrayEquals(hex(v.pub), Ed25519.publicKey(hex(v.seed)))
            assertArrayEquals(hex(v.sig), Ed25519.sign(hex(v.seed), hex(v.msg)))
            assertTrue(Ed25519.verify(hex(v.pub), hex(v.msg), hex(v.sig)))
        }
    }

    @Test fun sameAsTheJdk() {
        val rnd = Random(7)
        val kf = KeyFactory.getInstance("Ed25519")
        repeat(6) {
            val seed = rnd.nextBytes(32)
            val msg = rnd.nextBytes(rnd.nextInt(0, 300))
            val priv = kf.generatePrivate(EdECPrivateKeySpec(NamedParameterSpec.ED25519, seed))
            val jdk = Signature.getInstance("Ed25519").apply { initSign(priv); update(msg) }.sign()
            assertArrayEquals(jdk, Ed25519.sign(seed, msg))
            assertTrue(Ed25519.verify(Ed25519.publicKey(seed), msg, jdk))
        }
    }

    @Test fun rejectsTampering() {
        val seed = Random(1).nextBytes(32)
        val pub = Ed25519.publicKey(seed)
        val msg = "hello plaza".toByteArray()
        val sig = Ed25519.sign(seed, msg)
        assertTrue(Ed25519.verify(pub, msg, sig))
        assertFalse(Ed25519.verify(pub, "hello plazb".toByteArray(), sig))
        val bent = sig.copyOf().also { it[10] = (it[10].toInt() xor 1).toByte() }
        assertFalse(Ed25519.verify(pub, msg, bent))
        val other = Ed25519.publicKey(Random(2).nextBytes(32))
        assertFalse(Ed25519.verify(other, msg, sig))
        // Wrong sizes are simply false, never a crash.
        assertFalse(Ed25519.verify(pub.copyOf(31), msg, sig))
        assertFalse(Ed25519.verify(pub, msg, sig.copyOf(63)))
        // s ≥ L (a malleable signature) is refused.
        val high = sig.copyOf().also { it[63] = 0xff.toByte() }
        assertFalse(Ed25519.verify(pub, msg, high))
        assertEquals(64, sig.size)
    }

    private val L = java.math.BigInteger.ONE.shiftLeft(252) + java.math.BigInteger("27742317777372353535851937790883648493")
    private val P = java.math.BigInteger.ONE.shiftLeft(255) - java.math.BigInteger.valueOf(19)
    private fun le(v: java.math.BigInteger): ByteArray { val be = v.toByteArray(); return ByteArray(32) { if (it < be.size) be[be.size - 1 - it] else 0 } }
    private fun leInt(b: ByteArray) = java.math.BigInteger(1, b.reversedArray())

    @Test fun sPlusLIsRefused() {
        val seed = Random(5).nextBytes(32)
        val pub = Ed25519.publicKey(seed)
        val msg = "malleable".toByteArray()
        val sig = Ed25519.sign(seed, msg)
        val s = leInt(sig.copyOfRange(32, 64))
        val bent = sig.copyOfRange(0, 32) + le(s + L)
        assertTrue(Ed25519.verify(pub, msg, sig))
        assertFalse(Ed25519.verify(pub, msg, bent))
    }

    @Test fun nonCanonicalROrKeyIsRefused() {
        val seed = Random(6).nextBytes(32)
        val pub = Ed25519.publicKey(seed)
        val msg = "canonical".toByteArray()
        val sig = Ed25519.sign(seed, msg)
        // R with y + p (only encodable when y < 19): the identity's y = 1 as p + 1, s = 0.
        val badR = le(P + java.math.BigInteger.ONE) + ByteArray(32)
        assertFalse(Ed25519.verify(pub, msg, badR))
        // R of the real signature with its y pushed past p is never the same signature.
        val r = leInt(sig.copyOfRange(0, 32).also { it[31] = (it[31].toInt() and 0x7f).toByte() })
        if (r + P < java.math.BigInteger.ONE.shiftLeft(255)) assertFalse(Ed25519.verify(pub, msg, le(r + P) + sig.copyOfRange(32, 64)))
        // The key y = p + 1 (the identity, non-canonically) with R = identity and s = 0: Tink alone would take it.
        val identityR = le(java.math.BigInteger.ONE) + ByteArray(32)
        assertFalse(Ed25519.verify(le(P + java.math.BigInteger.ONE), msg, identityR))
        assertFalse(Ed25519.acceptableKey(le(P + java.math.BigInteger.ONE)))
        assertFalse(Ed25519.acceptableKey(le(P)))
        assertTrue(Ed25519.acceptableKey(pub))
    }

    @Test fun smallOrderKeysVerifyNothing() {
        val msg = "anything at all".toByteArray()
        val identity = le(java.math.BigInteger.ONE)
        val anything = le(java.math.BigInteger.ONE) + ByteArray(32)
        // Tink by itself accepts this forgery for every message: Tandem must not.
        val tinkTakesIt = runCatching { com.google.crypto.tink.subtle.Ed25519Verify(identity).verify(anything, msg) }.isSuccess
        assertTrue("the forgery this guards against", tinkTakesIt)
        assertFalse(Ed25519.verify(identity, msg, anything))
        val small = listOf(
            "0100000000000000000000000000000000000000000000000000000000000000",
            "ecffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff7f",
            "0000000000000000000000000000000000000000000000000000000000000000",
            "0000000000000000000000000000000000000000000000000000000000000080",
            "c7176a703d4dd84fba3c0b760d10670f2a2053fa2c39ccc64ec7fd7792ac037a",
            "c7176a703d4dd84fba3c0b760d10670f2a2053fa2c39ccc64ec7fd7792ac03fa",
            "26e8958fc2b227b045c3f489f2ef98f0d5dfac05d3c63339b13802886d53fc05",
            "26e8958fc2b227b045c3f489f2ef98f0d5dfac05d3c63339b13802886d53fc85",
        )
        for (k in small) assertFalse(k, Ed25519.acceptableKey(hex(k)))
        // The list is right: each of these keys, with R = identity and s = 0, fools Tink for about one message in eight
        // (h·A is the identity whenever h is a multiple of its order), and never Tandem.
        for (k in small) {
            var fooled = 0
            for (i in 0 until 200) {
                val m = "m$i".toByteArray()
                if (runCatching { com.google.crypto.tink.subtle.Ed25519Verify(hex(k)).verify(anything, m) }.isSuccess) fooled++
                assertFalse(Ed25519.verify(hex(k), m, anything))
            }
            assertTrue("$k fooled Tink $fooled times", fooled > 0)
        }
        // Real keys pass.
        val rnd = Random(8)
        repeat(500) { assertTrue(Ed25519.acceptableKey(Ed25519.publicKey(rnd.nextBytes(32)))) }
    }
}
