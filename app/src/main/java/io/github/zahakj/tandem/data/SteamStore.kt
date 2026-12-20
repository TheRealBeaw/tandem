package io.github.zahakj.tandem.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.Executors

/** The user's Steam Web API key and account (SteamID64), with the public name and picture Steam gave for it. */
@Serializable
data class SteamAccount(
    val key: String = "",
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
) {
    /** Both halves are there: lookups may go out. */
    val signedIn: Boolean get() = key.isNotBlank() && id.isNotBlank()
}

/**
 * `steam.json` in the app's files folder, kept like `achievements.json` ([HomeStore.ra]): Compose state in memory,
 * written atomically on a background thread, out of Android's backups (it holds the key), and in Tandem's own
 * backups only with Account keys and logins.
 */
object SteamStore {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    private val writer = Executors.newSingleThreadExecutor()
    private var dir: File? = null
    /** The Web API key is kept sealed in steam.json ([SecretSeal]). */
    private val seal = SealedFields("steam.json", setOf("key"))

    var account by mutableStateOf(SteamAccount())
        private set

    fun init(ctx: Context) {
        if (dir != null) return
        initIn(ctx.applicationContext.filesDir)
    }

    /** [init] with a plain folder, for tests. */
    internal fun initIn(d: File) {
        dir = d
        reload()
    }

    /** Reads steam.json again (after a restore). Blocking. A key from before it was sealed is sealed now. */
    fun reload() {
        val d = dir ?: return
        val opened = runCatching { seal.open(File(d, "steam.json").readText()) }.getOrNull()
        val a = opened?.let { runCatching { json.decodeFromString<SteamAccount>(it.text) }.getOrNull() } ?: SteamAccount()
        synchronized(this) { account = a }
        if (opened?.migrate == true) save(d, a)
    }

    fun update(change: (SteamAccount) -> SteamAccount) {
        val snapshot = synchronized(this) { change(account).also { account = it } }
        save(dir ?: return, snapshot)
    }

    /** Waits until what was handed to the writer is on disk, for tests. */
    internal fun flush() { writer.submit {}.get() }

    private fun save(d: File, snapshot: SteamAccount) {
        writer.execute {
            val text = seal.seal(json.encodeToString(snapshot))
            val file = File(d, "steam.json")
            val tmp = File(d, "steam.json.tmp")
            tmp.writeText(text)
            tmp.renameTo(file)
        }
    }
}
