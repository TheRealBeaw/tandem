package io.github.zahakj.tandem.data

import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * What earlier scrapes learned about a game's pictures, so Fill in what's missing doesn't ask again every run:
 * a kind no source had ([missed], for a while: sources gain art), and a picture already fetched again at today's
 * sizes ([checked]: one that comes back the same size isn't asked for again). Redo everything ignores both.
 * One empty file per game and kind; the file's time is when it was learned.
 */
internal object ScrapeMarks {
    private val missLifetime = TimeUnit.DAYS.toMillis(14)
    @Volatile private var dir: File? = null

    fun init(filesDir: File) { dir = File(filesDir, "scrape-marks") }

    private fun file(gameKey: String, kind: MediaKind, what: String): File? = dir?.let { File(it, "${digest(gameKey)}.${kind.name}.$what") }

    /** No source had [kind] for [gameKey] lately. */
    fun missed(gameKey: String, kind: MediaKind): Boolean {
        val f = file(gameKey, kind, "miss") ?: return false
        val age = System.currentTimeMillis() - f.lastModified()
        return f.isFile && age in 0 until missLifetime
    }

    fun miss(gameKey: String, kind: MediaKind) = touch(file(gameKey, kind, "miss"))

    fun found(gameKey: String, kind: MediaKind) { file(gameKey, kind, "miss")?.delete() }

    /** [picture] (the game's [kind]) was fetched again since it was saved: it's as sharp as the sources have it. */
    fun checked(gameKey: String, kind: MediaKind, picture: File): Boolean {
        val f = file(gameKey, kind, "sharp") ?: return false
        return f.isFile && f.lastModified() >= picture.lastModified()
    }

    fun check(gameKey: String, kind: MediaKind) = touch(file(gameKey, kind, "sharp"))

    private fun touch(f: File?) {
        if (f == null) return
        // A failed write only means asking again next time.
        runCatching {
            f.parentFile?.mkdirs()
            f.createNewFile()
            f.setLastModified(System.currentTimeMillis())
        }
    }

    private fun digest(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}
