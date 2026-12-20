package io.github.zahakj.tandem.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.nio.file.Files
import java.security.KeyStore
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Keys, passwords and tokens sealed where they are kept, with AES-256-GCM. A sealed value is
 * `tandem-sealed:1:` + base64(12-byte IV ‖ ciphertext ‖ 16-byte tag), and the file and field it belongs to
 * ("steam.json/key") are bound in as associated data, so a value moved to another field or file won't open.
 *
 * The values are sealed with a random 256-bit key made on this device, and that key is kept in `secrets.key` in the
 * no-backup folder sealed (AES-256-GCM) by a key that lives in the Android keystore and can't be taken out of it, as
 * [IidbKey] and the Plaza identity are. One keystore call opens it once per process, so starting Tandem isn't slowed by
 * one call per field. Should the keystore be unusable (some handhelds' firmware), the key is kept unwrapped in that
 * private folder, which only Tandem can read, and the file says so ([io.github.zahakj.tandem.pass.IdentityStore] does
 * the same). A value that was never sealed (from an older Tandem, or a backup with keys) reads as itself, so nothing is
 * lost on the way in, and is sealed when its store writes it.
 *
 * `secrets.key`: `"TSK1"` ‖ mode (1 sealed, 0 plain) ‖ [12-byte IV ‖ ciphertext with tag] or [32-byte key].
 */
object SecretSeal {
    const val PREFIX = "tandem-sealed:1:"
    private const val FILE = "secrets.key"
    private const val ALIAS = "tandem.secrets"
    private const val IV = 12
    private const val TAG_BITS = 128
    private val MAGIC = "TSK1".toByteArray(Charsets.US_ASCII)

    @Volatile private var folder: File? = null
    /** Where the sealing key comes from: [dataKey]; tests put a plain AES key here, or none for a broken device. */
    @Volatile internal var keySource: () -> SecretKey? = ::dataKey
    @Volatile private var cached: SecretKey? = null

    /** Where the key is kept. Cheap: nothing is read or made until a value is sealed or opened. */
    fun init(ctx: Context) {
        if (folder == null) folder = ctx.applicationContext.noBackupFilesDir
    }

    fun isSealed(v: String): Boolean = v.startsWith(PREFIX)

    /** Values can be sealed right now. */
    fun ready(): Boolean = runCatching { keySource() != null }.getOrDefault(false)

    /**
     * [plain] sealed for [label] (file/field), checked by opening it again; null when it can't be sealed here, and the
     * caller keeps it as it is. Empty stays empty.
     */
    fun seal(plain: String, label: String): String? {
        if (plain.isEmpty()) return ""
        return runCatching {
            val key = keySource() ?: return null
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            val iv = ByteArray(IV).also { SecureRandom().nextBytes(it) }
            c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            c.updateAAD(label.toByteArray(Charsets.UTF_8))
            val token = PREFIX + Base64.getEncoder().withoutPadding().encodeToString(iv + c.doFinal(plain.toByteArray(Charsets.UTF_8)))
            token.takeIf { open(it, label) == plain }
        }.getOrNull()
    }

    /** The value [stored] holds: itself when it isn't sealed, null when it is and can't be opened now. */
    fun open(stored: String, label: String): String? {
        if (!isSealed(stored)) return stored
        return runCatching {
            val bytes = Base64.getDecoder().decode(stored.substring(PREFIX.length))
            if (bytes.size < IV + TAG_BITS / 8) return null
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, keySource() ?: return null, GCMParameterSpec(TAG_BITS, bytes, 0, IV))
            c.updateAAD(label.toByteArray(Charsets.UTF_8))
            String(c.doFinal(bytes, IV, bytes.size - IV), Charsets.UTF_8)
        }.getOrNull()
    }

    /**
     * The key values are sealed with, made the first time. Null while an existing `secrets.key` can't be opened (a
     * keystore not ready yet after boot): it is kept as it is and tried again next time, never replaced, since the
     * values sealed with it would be lost.
     */
    @Synchronized private fun dataKey(): SecretKey? {
        cached?.let { return it }
        val dir = folder ?: return null
        val f = File(dir, FILE)
        if (!f.isFile) {
            val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
            val wrapped = runCatching { wrapper()?.let { w ->
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.ENCRYPT_MODE, w)
                MAGIC + byteArrayOf(1) + c.iv + c.doFinal(raw)
            } }.getOrNull()
            if (wrapped == null) android.util.Log.w("Tandem", "Keystore unavailable, the key for saved logins is kept in the private folder")
            dir.mkdirs()
            val tmp = File(dir, "$FILE.${android.os.Process.myPid()}.tmp")
            tmp.writeBytes(wrapped ?: (MAGIC + byteArrayOf(0) + raw))
            // link() never replaces: should another process have made one meanwhile, its key is the one kept.
            runCatching { Files.createLink(f.toPath(), tmp.toPath()) }
            tmp.delete()
        }
        val key = runCatching { unwrap(f.readBytes()) }
            .onFailure { android.util.Log.w("Tandem", "Saved logins' key unreadable for now: ${it.javaClass.simpleName}") }
            .getOrNull() ?: return null
        return SecretKeySpec(key, "AES").also { cached = it }
    }

    private fun unwrap(b: ByteArray): ByteArray? {
        if (b.size < 5 || !b.copyOfRange(0, 4).contentEquals(MAGIC)) return null
        return when (b[4].toInt()) {
            0 -> b.copyOfRange(5, b.size).takeIf { it.size == 32 }
            1 -> {
                val c = Cipher.getInstance("AES/GCM/NoPadding")
                c.init(Cipher.DECRYPT_MODE, wrapper() ?: return null, GCMParameterSpec(TAG_BITS, b, 5, IV))
                c.doFinal(b, 5 + IV, b.size - 5 - IV).takeIf { it.size == 32 }
            }
            else -> null
        }
    }

    /** The keystore key that seals [FILE]. */
    private fun wrapper(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey) ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
    }.getOrNull()
}

/**
 * A JSON settings file ([file], e.g. "steam.json") whose top-level string [fields] are kept sealed by [SecretSeal].
 * The store reads through [open] and writes through [seal]; everything in memory, and so everything Tandem's own
 * backups take (only with Account keys and logins), is the plain value.
 *
 * A sealed value that can't be opened (the keystore not ready yet) reads as empty and is held: written back as it was
 * until the user enters a new one, so it is never overwritten with nothing.
 */
class SealedFields(private val file: String, private val fields: Set<String>) {
    private val json = Json { ignoreUnknownKeys = true }
    private val held = HashMap<String, String>()

    /** [text] with the fields opened; [migrate] when some were still plain and the keystore can seal them now. */
    class Opened(val text: String, val migrate: Boolean)

    private fun label(field: String) = "$file/$field"

    private fun parse(text: String): JsonObject? = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()

    private fun JsonObject.string(f: String): String? = (this[f] as? JsonPrimitive)?.takeIf { it.isString }?.content

    @Synchronized fun open(raw: String): Opened {
        val obj = parse(raw) ?: return Opened(raw, false)
        held.clear()
        var plain = false
        val out = LinkedHashMap<String, JsonElement>(obj)
        for (f in fields) {
            val v = obj.string(f)?.takeIf { it.isNotEmpty() } ?: continue
            if (!SecretSeal.isSealed(v)) { plain = true; continue }
            val opened = SecretSeal.open(v, label(f))
            if (opened == null) { held[f] = v; out.remove(f) } else out[f] = JsonPrimitive(opened)
        }
        return Opened(JsonObject(out).toString(), plain && SecretSeal.ready())
    }

    @Synchronized fun seal(text: String): String {
        val obj = parse(text) ?: return text
        val out = LinkedHashMap<String, JsonElement>(obj)
        for (f in fields) {
            val v = obj.string(f).orEmpty()
            if (v.isEmpty()) { held[f]?.let { out[f] = JsonPrimitive(it) }; continue }
            held.remove(f)
            out[f] = JsonPrimitive(SecretSeal.seal(v, label(f)) ?: v)
        }
        return JsonObject(out).toString()
    }
}
