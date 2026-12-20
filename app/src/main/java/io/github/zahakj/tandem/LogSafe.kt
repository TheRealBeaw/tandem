package io.github.zahakj.tandem

import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * What Tandem's own log lines say about a game or a file: never its name. Android keeps an app's log where adb and a
 * bug report can read it, and a game's key or file name tells which game it is. A game is written as a short tag
 * ("game 1a2b3c4d") that stays the same while Tandem runs, so a log still follows one game; the tag is salted with a
 * random value made when the process starts and never kept, so it can't be looked up in a list of game names.
 */
object LogSafe {
    private val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }

    /** [id] (a game's key, a title id, a path) as "game" and eight hex digits. */
    fun game(id: String): String {
        val d = MessageDigest.getInstance("SHA-256").apply { update(salt) }.digest(id.toByteArray())
        return "game " + d.take(4).joinToString("") { "%02x".format(it) }
    }

    /** A file by its kind only: "<name>.pdf". */
    fun file(f: File): String = "<name>" + f.extension.takeIf { it.isNotEmpty() && it.length <= 5 }?.let { ".${it.lowercase()}" }.orEmpty()
}
