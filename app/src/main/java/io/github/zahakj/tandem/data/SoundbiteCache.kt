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

internal object SoundbiteCache {
    fun file(context: Context, gameKey: String): File {
        val name = MessageDigest.getInstance("SHA-256").digest(gameKey.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return File(context.cacheDir, "iidb-soundbites/$name")
    }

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
