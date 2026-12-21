package io.github.zahakj.tandem.pass

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps Tandem Pass's identity seed (PassIdentity) on this device only.
 *
 * The seed is made with SecureRandom the first time it is needed and kept in `pass-identity.bin` in the no-backup
 * folder (never in Android's backups, Tandem's backups or a shared look), sealed with AES-GCM by a key that lives in
 * the Android keystore and can't be taken out of it. Android 11 can't keep an Ed25519 key in its keystore, and Concord
 * needs the seed itself (it derives its other keys from it), so the seed is what is kept, wrapped, rather than a
 * keystore key. Should the keystore be unusable (some handhelds' firmware), the seed is kept unwrapped in the same
 * private folder, which only Tandem can read, and the file says so; it is sealed the first time the keystore works
 * again, and only after the sealed copy was read back and found to match.
 *
 * Should a file that exists not open (a keystore not ready yet after boot, or one that lost its key), [get] gives null
 * and [unreadable] says so: the file is left as it is and tried again next time, never replaced on its own (everyone met
 * would see someone new), and Settings › Bump › Bump ID offers [reset] to start fresh.
 *
 * The seed is never logged. The byte arrays Tandem reads it into or writes it from are wiped once the identity holds
 * Tink's expanded key; copies the JVM or Tink make along the way are out of its reach.
 *
 * File: `"TPID" ‖ version 1 ‖ mode (1 sealed, 0 plain) ‖ [12-byte IV ‖ ciphertext with tag] or [32-byte seed]`.
 */
object IdentityStore {
    private const val FILE = "pass-identity.bin"
    private const val ALIAS = "tandem-pass-identity"
    private val MAGIC = byteArrayOf('T'.code.toByte(), 'P'.code.toByte(), 'I'.code.toByte(), 'D'.code.toByte())

    /** The sealing key ([create] one when there is none), or null when the keystore can't be used. Tests swap it. */
    @Volatile internal var keySource: (create: Boolean) -> SecretKey? = ::keystoreKey
    /** Deletes the sealing key (a fresh start). Tests swap it. */
    @Volatile internal var dropKey: () -> Unit = ::dropKeystoreKey
    /** Where warnings go; Android's log on the device. */
    @Volatile internal var warn: (String) -> Unit = { runCatching { android.util.Log.w("Tandem", it) } }

    @Volatile private var cached: PassIdentity? = null

    /** True while an identity file exists that can't be opened: Settings offers to start fresh. */
    @Volatile var unreadable: Boolean = false
        private set

    /** The identity, made on first use. Blocking (the keystore and the first signature): call it off the main thread. */
    fun get(ctx: Context): PassIdentity? = get(ctx.noBackupFilesDir)

    @Synchronized
    internal fun get(dir: File): PassIdentity? {
        cached?.let { return it }
        val f = File(dir, FILE)
        val seed = if (f.isFile) {
            val bytes = runCatching { f.readBytes() }.getOrNull() ?: return lost(null)
            try {
                val seed = runCatching { open(bytes) }.getOrElse { return lost(it) } ?: return lost(null)
                // Kept unwrapped by a keystore that was unusable then: sealed now, if it can be and reads back.
                if (bytes[5].toInt() == 0) reseal(f, seed)
                seed
            } finally {
                bytes.fill(0)
            }
        } else {
            val seed = ByteArray(Ed25519.SEED_BYTES).also { SecureRandom().nextBytes(it) }
            // An identity that couldn't be saved isn't used: everyone met would see someone new at every start.
            val ok = runCatching { replace(f, sealChecked(seed) ?: plain(seed)) }
                .onFailure { warn("Tandem Pass identity not saved: ${it.javaClass.simpleName}") }.isSuccess
            if (!ok) { seed.fill(0); return null }
            seed
        }
        unreadable = false
        return try { PassIdentity(seed).also { cached = it } } finally { seed.fill(0) }
    }

    private fun lost(t: Throwable?): PassIdentity? {
        unreadable = true
        warn("Tandem Pass identity unreadable (${t?.javaClass?.simpleName ?: "no key"}): kept; Settings › Bump › Bump ID can start fresh")
        return null
    }

    /**
     * Starts fresh: the identity file and its sealing key are deleted and a new identity is made. Everyone met sees a
     * new person from now on; only ever on the owner's say (the Bump ID row, after a hold to confirm).
     */
    fun reset(ctx: Context): PassIdentity? = reset(ctx.noBackupFilesDir)

    @Synchronized
    internal fun reset(dir: File): PassIdentity? {
        cached = null
        File(dir, FILE).delete()
        runCatching { dropKey() }
        unreadable = false
        warn("Tandem Pass identity reset by the owner")
        return get(dir)
    }

    /** Forgets the identity held in memory (tests). */
    @Synchronized
    internal fun forgetCached() { cached = null; unreadable = false }

    /** True once an identity exists on this device. */
    fun exists(ctx: Context): Boolean = File(ctx.noBackupFilesDir, FILE).isFile

    /** The seed in a file's [b], or null when it isn't one; throws when the sealed seed doesn't open. */
    private fun open(b: ByteArray): ByteArray? {
        if (b.size < 6 || !b.copyOfRange(0, 4).contentEquals(MAGIC) || b[4].toInt() != 1) return null
        return when (b[5].toInt()) {
            0 -> b.copyOfRange(6, b.size).takeIf { it.size == Ed25519.SEED_BYTES }
            1 -> {
                if (b.size < 18) return null
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.DECRYPT_MODE, keySource(false) ?: return null, GCMParameterSpec(128, b, 6, 12))
                c.doFinal(b, 18, b.size - 18).takeIf { it.size == Ed25519.SEED_BYTES }
            }
            else -> null
        }
    }

    /** A plain file's [seed] sealed in place, once the sealed copy reads back as the same seed; otherwise left as it is. */
    private fun reseal(f: File, seed: ByteArray) {
        val sealed = sealChecked(seed) ?: return
        runCatching { replace(f, sealed) }.onFailure { warn("Tandem Pass identity not resealed: ${it.javaClass.simpleName}") }
    }

    /** [seed] sealed by the keystore key and read back to match, or null when the keystore can't be trusted with it now. */
    private fun sealChecked(seed: ByteArray): ByteArray? {
        val sealed = runCatching {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, keySource(true) ?: error("no keystore"))
            MAGIC + byteArrayOf(1, 1) + c.iv + c.doFinal(seed)
        }.onFailure { warn("Keystore unavailable, Tandem Pass identity kept in the private folder") }.getOrNull() ?: return null
        val back = runCatching { open(sealed) }.getOrNull()
        val same = back != null && back.contentEquals(seed)
        back?.fill(0)
        if (!same) { warn("Keystore sealed the Tandem Pass identity but couldn't open it again: kept in the private folder"); sealed.fill(0); return null }
        return sealed
    }

    private fun plain(seed: ByteArray): ByteArray = MAGIC + byteArrayOf(1, 0) + seed

    /** Puts [bytes] in [f] whole or not at all: written beside it, synced to disk, then renamed over it. [bytes] is wiped. */
    private fun replace(f: File, bytes: ByteArray) {
        val tmp = File(f.parentFile, "$FILE.tmp")
        try {
            java.io.FileOutputStream(tmp).use { it.write(bytes); it.fd.sync() }
        } finally {
            bytes.fill(0)
        }
        if (!tmp.renameTo(f)) { tmp.delete(); throw java.io.IOException("rename") }
    }

    private fun keystoreKey(create: Boolean): SecretKey? = runCatching {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey) ?: if (!create) null else KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
    }.getOrNull()

    private fun dropKeystoreKey() {
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(ALIAS)
    }
}
