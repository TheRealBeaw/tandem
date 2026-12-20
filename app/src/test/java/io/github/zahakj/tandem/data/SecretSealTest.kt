package io.github.zahakj.tandem.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.SecureRandom
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/**
 * Saved keys and logins sealed at rest (SecretSeal.kt): a plain AES key stands in for the keystore's, and "none" for a
 * handheld whose keystore doesn't work. Nothing may ever be lost: not on the way in from an older Tandem or a backup,
 * not while the key can't be had, and a backup with keys still gets them in the clear.
 */
class SecretSealTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun newKey(): SecretKey = SecretKeySpec(ByteArray(32).also { SecureRandom().nextBytes(it) }, "AES")
    private var key: SecretKey? = newKey()
    private val default = SecretSeal.keySource

    @Before fun useTestKey() { SecretSeal.keySource = { key } }
    @After fun restore() { SecretSeal.keySource = default }

    private fun field(text: String, name: String): String? = Json.parseToJsonElement(text).jsonObject[name]?.jsonPrimitive?.content

    @Test fun sealedValueOpensOnlyForItsFieldAndKey() {
        val token = SecretSeal.seal("hunter2", "steam.json/key")!!
        assertTrue(SecretSeal.isSealed(token))
        assertFalse("hunter2" in token)
        assertEquals("hunter2", SecretSeal.open(token, "steam.json/key"))
        assertNotEquals(token, SecretSeal.seal("hunter2", "steam.json/key"))
        // Moved to another field or file, tampered with, or under another key: it won't open.
        assertNull(SecretSeal.open(token, "achievements.json/key"))
        val flipped = token.dropLast(2) + (if (token.last() == 'A') "BB" else "AA")
        assertNull(SecretSeal.open(flipped, "steam.json/key"))
        key = newKey()
        assertNull(SecretSeal.open(token, "steam.json/key"))
    }

    @Test fun plainValuesReadAsThemselvesAndEmptyStaysEmpty() {
        assertEquals("old-key", SecretSeal.open("old-key", "steam.json/key"))
        assertEquals("", SecretSeal.seal("", "steam.json/key"))
    }

    @Test fun brokenKeystoreKeepsValuesAsTheyAre() {
        key = null
        assertNull(SecretSeal.seal("hunter2", "steam.json/key"))
        val fields = SealedFields("steam.json", setOf("key"))
        val opened = fields.open("""{"key":"plain","id":"7656"}""")
        assertFalse(opened.migrate)
        assertEquals("plain", field(opened.text, "key"))
        assertEquals("plain", field(fields.seal(opened.text), "key"))
    }

    @Test fun plainFileIsSealedOnFirstReadWithoutLosingTheKey() {
        val dir = tmp.newFolder()
        File(dir, "steam.json").writeText("""{"key":"STEAMKEY123","id":"76561198000000000","name":"Sam"}""")
        SteamStore.initIn(dir)
        assertEquals("STEAMKEY123", SteamStore.account.key)
        SteamStore.flush()
        val onDisk = File(dir, "steam.json").readText()
        assertFalse("STEAMKEY123" in onDisk)
        assertTrue(SecretSeal.isSealed(field(onDisk, "key")!!))
        assertEquals("76561198000000000", field(onDisk, "id"))
        // Read again (the next start): the same key, and nothing written plain again.
        SteamStore.reload()
        assertEquals("STEAMKEY123", SteamStore.account.key)
        assertTrue(SteamStore.account.signedIn)
    }

    @Test fun keyThatCantBeOpenedNowIsHeldNotOverwritten() {
        val dir = tmp.newFolder()
        File(dir, "steam.json").writeText("""{"key":"STEAMKEY123","id":"1"}""")
        SteamStore.initIn(dir)
        SteamStore.flush()
        val sealed = field(File(dir, "steam.json").readText(), "key")
        // The keystore isn't ready (after a boot): the key reads empty, and a change to something else keeps it.
        val real = key
        key = null
        SteamStore.reload()
        assertEquals("", SteamStore.account.key)
        SteamStore.update { it.copy(name = "Sam") }
        SteamStore.flush()
        assertEquals(sealed, field(File(dir, "steam.json").readText(), "key"))
        key = real
        SteamStore.reload()
        assertEquals("STEAMKEY123", SteamStore.account.key)
        assertEquals("Sam", SteamStore.account.name)
        // A new key the user types replaces it.
        SteamStore.update { it.copy(key = "NEWKEY") }
        SteamStore.flush()
        SteamStore.reload()
        assertEquals("NEWKEY", SteamStore.account.key)
    }

    @Test fun backupWithKeysHoldsThemPlainAndWithoutKeysNotAtAll() {
        val fields = SealedFields("scraping.json", setOf("ssPassword", "sgdbKey"))
        val onDisk = fields.seal("""{"ssUser":"sam","ssPassword":"pw","sgdbKey":"grid","region":"eu"}""")
        assertFalse("\"pw\"" in onDisk || "grid" in onDisk)
        // A backup takes what the store holds in memory: the opened text.
        val inMemory = fields.open(onDisk).text
        val root = tmp.newFolder("backup")
        val src = mapOf<String, () -> String?>("scraping.json" to { inMemory })
        val with = BackupFiles.write(root, src, setOf(BackupCategory.Systems), automatic = false, withKeys = true, now = 1000)
        val without = BackupFiles.write(root, src, setOf(BackupCategory.Systems), automatic = false, withKeys = false, now = 2000)
        val w = File(with.dir, "scraping.json").readText()
        assertEquals("pw", field(w, "ssPassword"))
        assertEquals("grid", field(w, "sgdbKey"))
        assertFalse(SecretSeal.PREFIX in w)
        val wo = File(without.dir, "scraping.json").readText()
        assertNull(field(wo, "ssPassword"))
        assertNull(field(wo, "sgdbKey"))
        assertFalse(SecretSeal.PREFIX in wo)
        assertEquals("eu", field(wo, "region"))
    }

    @Test fun restoringABackupWithKeysSealsThemAndWithoutKeysKeepsTheDevicesSealed() {
        val files = tmp.newFolder("files")
        val root = tmp.newFolder("backup")
        // A backup with keys, from another device or an older Tandem: plain.
        val with = BackupFiles.write(root, mapOf("steam.json" to { """{"key":"FROMBACKUP","id":"1"}""" }), setOf(BackupCategory.Games), automatic = false, withKeys = true, now = 1000)
        BackupFiles.restore(with, files, setOf(BackupCategory.Games))
        SteamStore.initIn(files)
        SteamStore.flush()
        assertEquals("FROMBACKUP", SteamStore.account.key)
        assertFalse("FROMBACKUP" in File(files, "steam.json").readText())
        // A backup without keys keeps the device's (sealed) key.
        val without = BackupFiles.write(root, mapOf("steam.json" to { """{"key":"OTHER","id":"2"}""" }), setOf(BackupCategory.Games), automatic = false, withKeys = false, now = 2000)
        BackupFiles.restore(without, files, setOf(BackupCategory.Games))
        SteamStore.reload()
        assertEquals("FROMBACKUP", SteamStore.account.key)
        assertEquals("2", SteamStore.account.id)
    }
}
