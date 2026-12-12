package io.github.zahakj.tandem.data

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

internal object SoundbiteCache {
    private val missLifetime = TimeUnit.DAYS.toMillis(7)

    fun file(context: Context, gameKey: String): File =
        File(context.cacheDir, "iidb-soundbites/${digest(gameKey)}")

    // A changed title, console, or preferred region can resolve differently for the same library entry.
    fun missFile(clip: File, title: String, console: String, region: Region): File {
        val query = listOf(title, console, region.tag).joinToString("\u0000")
        return File(clip.parentFile, "${clip.name}.${digest(query)}.missing")
    }

    fun needsDownload(clip: File, miss: File, refresh: Boolean): Boolean {
        if (refresh) return true
        if (clip.isFile) return false
        val age = System.currentTimeMillis() - miss.lastModified()
        return age !in 0 until missLifetime
    }

    fun rememberMiss(file: File) {
        // A cache write failure should leave the scrape usable.
        runCatching {
            file.parentFile?.mkdirs()
            file.createNewFile()
            file.setLastModified(System.currentTimeMillis())
        }
    }

    private fun digest(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    fun download(target: File, url: String): Int {
        val bytes = Net.bytes(url, maxBytes = 4 shl 20)
        val directory = requireNotNull(target.parentFile)
        directory.mkdirs()
        val temp = File.createTempFile("asset-", ".part", directory)
        try {
            temp.writeBytes(bytes)
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(temp.path)
                val audio = (0 until extractor.trackCount).any {
                    extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
                }
                if (!audio) throw IOException("iiDB asset contains no audio")
            } finally {
                extractor.release()
            }
            if (Thread.currentThread().isInterrupted) throw IOException("cancelled")
            Files.move(temp.toPath(), target.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
            return bytes.size
        } finally {
            temp.delete()
        }
    }
}
