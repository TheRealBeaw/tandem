package io.github.zahakj.tandem.data

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING

/** Stock AynRamScript files are data only. Never source the config or execute a launcher. */
internal object AynRam {
    private const val LIMIT = 64 * 1024
    private val pkg = Regex("""[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+""")
    private val key = Regex("""(?m)^ *APPS *= *([^#\r\n]*)""")
    private val scripts = listOf("dropcache_ctl.sh", "dropcache_body.sh", "dropcache_tuning.sh")

    data class Config(val raw: String?, val apps: List<String>)
    enum class State { RUNNING, STOPPED, UNKNOWN }
    data class Report(val state: State = State.UNKNOWN, val time: String? = null, val mode: String? = null, val boot: Boolean? = null, val modified: Long = 0)
    data class Snapshot(val config: Config, val report: Report)
    enum class Save { OK, CHANGED, FAILED }

    // Stock falls back to DroidDeck without APPS. Only show explicitly selected apps in Tandem.
    fun selected(config: Config) = if (key.containsMatchIn(config.raw.orEmpty())) config.apps else emptyList()

    fun available(installed: Map<String, String>, draft: List<String>) =
        installed.filterKeys { it !in draft && pkg.matches(it) }.toList().sortedBy { it.second.lowercase() }

    fun add(draft: List<String>, name: String, self: String): List<String> {
        if (!pkg.matches(name) || name in draft) return draft
        // Stock checks in order. Keep Tandem after games when both screens are active.
        return draft.filterNot { it == self } + name + draft.filter { it == self }
    }

    fun parse(raw: String?): Config {
        val lines = key.findAll(raw.orEmpty()).toList()
        require(lines.size <= 1)
        val names = lines.firstOrNull()?.groupValues?.get(1) ?: "com.droiddeck.launcher"
        val apps = names.split(',', ' ').filter { it.isNotBlank() }.distinct()
        require(apps.isNotEmpty() && apps.all(pkg::matches))
        return Config(raw, apps)
    }

    private fun updated(raw: String, apps: List<String>): String {
        require(apps.isNotEmpty() && apps.all(pkg::matches))
        val names = apps.distinct().joinToString(",")
        val value = key.find(raw)?.groups?.get(1)
        if (value != null) return raw.replaceRange(value.range, names + value.value.takeLastWhile { it == ' ' })
        val end = if ("\r\n" in raw) "\r\n" else "\n"
        return raw + (if (raw.isEmpty() || raw.endsWith('\n')) "" else end) + "APPS=$names$end"
    }

    // Only the header describes the last action. The log below it can contain older sessions.
    fun report(text: String?): Report {
        val lines = text?.lineSequence()?.take(3)?.toList() ?: return Report()
        if (lines.firstOrNull() != "AYNRAMSCRIPT") return Report()
        val header = Regex("""(\d{4}-\d\d-\d\d \d\d:\d\d:\d\d) +(.+)""")
            .matchEntire(lines.getOrNull(1) ?: return Report()) ?: return Report()
        val message = header.groupValues[2]
        val run = Regex("""^(?:menu closed, nothing changed\. Still )?running \(pid \d+\)(?:, (basic|plus)\b)?""").find(message)
        val state = when {
            run != null -> State.RUNNING
            message == "stopped" || message == "not running" -> State.STOPPED
            else -> State.UNKNOWN
        }
        val boot = when (lines.getOrNull(2)) {
            "autostart: off" -> false
            "autostart: on" -> true
            else -> null
        }
        return Report(state, header.groupValues[1], run?.groups?.get(1)?.value, boot)
    }

    private fun read(file: File): String? {
        require(!Files.isSymbolicLink(file.toPath()))
        if (Files.notExists(file.toPath())) return null
        require(file.isFile && file.length() <= LIMIT)
        return file.inputStream().use { stream ->
            val bytes = ByteArray(LIMIT + 1)
            var count = 0
            while (count < bytes.size) {
                val n = stream.read(bytes, count, bytes.size - count)
                if (n < 0) break
                count += n
            }
            require(count <= LIMIT)
            bytes.decodeToString(0, count, throwOnInvalidSequence = true)
        }
    }

    fun installed(dir: File) = scripts.all { File(dir, it).isFile }

    /** The script's folder: the one chosen before, else the stock one, whichever holds the scripts; null when neither does. */
    fun locate(chosen: File?, stock: File): File? = listOfNotNull(chosen, stock).distinct().firstOrNull(::installed)

    fun load(dir: File, bootTime: Long = 0): Snapshot {
        require(installed(dir))
        val config = parse(read(File(dir, "dropcache.conf")))
        val file = File(dir, "dropcache_status.txt")
        val modified = file.lastModified()
        val last = report(runCatching { read(file) }.getOrNull()).copy(modified = modified)
        val state = if (modified < bootTime) last.copy(state = State.UNKNOWN, mode = null) else last
        return Snapshot(config, state)
    }

    // Stage beside the config. On a failed rename the original is still intact.
    fun save(dir: File, before: Config, apps: List<String>): Save = try {
        require(installed(dir))
        val file = File(dir, "dropcache.conf")
        val bytes = updated(before.raw.orEmpty(), apps).encodeToByteArray()
        require(bytes.size <= LIMIT)
        val temp = File.createTempFile(".watchlist-", ".tmp", dir)
        try {
            temp.writeBytes(bytes)
            if (read(file) != before.raw) Save.CHANGED else {
                Files.move(temp.toPath(), file.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
                Save.OK
            }
        } finally {
            temp.delete()
        }
    } catch (_: IOException) { Save.FAILED }
      catch (_: SecurityException) { Save.FAILED }
      catch (_: IllegalArgumentException) { Save.FAILED }
}
