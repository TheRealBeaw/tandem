package io.github.zahakj.tandem.pass

import com.google.crypto.tink.subtle.Ed25519Sign
import com.google.crypto.tink.subtle.Ed25519Verify
import java.math.BigInteger

/**
 * Ed25519 signatures (RFC 8032), by Google Tink: Android has them only from 13 on, and Tandem runs on 11. Tink's
 * implementation (a port of the reference ref10 code) handles the secret scalar in constant time, checks that a
 * signature's s is below the group order (no malleable signatures), and is checked against the RFC's test vectors and
 * the JDK's own Ed25519 in Ed25519Test.
 *
 * Keys are the RFC's: a 32-byte secret seed (Go's `ed25519.NewKeyFromSeed`, Concord's account seed), a 32-byte
 * public key and 64-byte signatures, the same bytes Tandem's earlier hand-written implementation used, so identities
 * and cards from before keep working.
 */
object Ed25519 {
    const val SEED_BYTES = 32
    const val PUBLIC_BYTES = 32
    const val SIGNATURE_BYTES = 64

    /** Signs with one seed; the expanded secret is worked out once. */
    class Signer(seed: ByteArray) {
        init { require(seed.size == SEED_BYTES) { "seed must be 32 bytes" } }

        private val tink = Ed25519Sign(seed)

        /** The 64-byte signature of [message] (deterministic, as the RFC says). */
        fun sign(message: ByteArray): ByteArray = tink.sign(message)
    }

    /** The public key of a 32-byte [seed]. */
    fun publicKey(seed: ByteArray): ByteArray {
        require(seed.size == SEED_BYTES) { "seed must be 32 bytes" }
        return Ed25519Sign.KeyPair.newKeyPairFromSeed(seed).publicKey
    }

    /** Signs [message] with [seed]: the 64-byte signature. */
    fun sign(seed: ByteArray, message: ByteArray): ByteArray = Signer(seed).sign(message)

    /**
     * True when [signature] is [publicKey]'s over [message]. Malformed keys or signatures are simply false, and so is any
     * key that isn't [acceptableKey]: Tink takes a non-canonical encoding (y = p + 1 reads as y = 1), and the identity
     * point 0100…00 with the signature 0100…00 ‖ 0 verifies every message.
     */
    fun verify(publicKey: ByteArray, message: ByteArray, signature: ByteArray): Boolean {
        if (publicKey.size != PUBLIC_BYTES || signature.size != SIGNATURE_BYTES || !acceptableKey(publicKey)) return false
        return try {
            Ed25519Verify(publicKey).verify(signature, message)
            true
        } catch (e: Exception) {
            // GeneralSecurityException for a bad signature; anything else a hostile key or signature might cause.
            false
        }
    }

    private val P: BigInteger = BigInteger.ONE.shiftLeft(255) - BigInteger.valueOf(19)

    /**
     * The y of every point of small order (1, 2, 4 and 8: the identity, -1, the two with y = 0, and four of order 8),
     * as libsodium refuses them; either sign of x.
     */
    private val SMALL_ORDER_Y: Set<BigInteger> = setOf(
        BigInteger.ZERO, BigInteger.ONE, P - BigInteger.ONE,
        y("c7176a703d4dd84fba3c0b760d10670f2a2053fa2c39ccc64ec7fd7792ac037a"),
        y("26e8958fc2b227b045c3f489f2ef98f0d5dfac05d3c63339b13802886d53fc05"),
    )

    /** The y a 32-byte encoding carries (little-endian, the sign bit of x cleared). */
    private fun y(hex: String): BigInteger = y(ByteArray(32) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() })

    private fun y(key: ByteArray): BigInteger {
        val be = key.reversedArray()
        be[0] = (be[0].toInt() and 0x7f).toByte()
        return BigInteger(1, be)
    }

    /** A public key that is a canonical encoding (y below p) of a point that isn't of small order. */
    fun acceptableKey(publicKey: ByteArray): Boolean {
        if (publicKey.size != PUBLIC_BYTES) return false
        val y = y(publicKey)
        return y < P && y !in SMALL_ORDER_Y
    }
}
