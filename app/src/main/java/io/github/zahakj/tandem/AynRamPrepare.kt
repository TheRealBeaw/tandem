package io.github.zahakj.tandem

import java.io.File
import java.security.MessageDigest

/** Local-only preparation. Hash the same bytes we use, never trust the selected folder's manifest.
 * The 9.3 packages share a worker and controller but ship different tuning files. */
internal object AynRamPrepare {
    const val OUTPUT = "Tandem-AynRam"
    enum class Result { READY, ALREADY_READY, CONFLICT, UNSUPPORTED, BAD_CONFIG, IO_ERROR }

    private const val BODY = "0f3f83593edc63152faacdb3106dab31305562214a643e2a1381bd1a49c34d30"
    private const val CONTROL = "0229001b13dd7a115b293bc15c22470fe3efbed1278d5ea7b84a8cb0df9aba31"
    private val tuning = setOf(
        "8cf651c9f2ba9386951ca7dacdaa48c04fd99ff742786dc118ef804e5c64efb6", // 8 GB
        "782c0054c75dcb9ac2cc56180c4665a9c1c82921da8e768642f5bd61c69ff6e3", // 12 GB
        "989cbfe47fea40b1c3ff1c66a0354a5f7eae4e5550b7d86bc9a7e0b3d40081ae", // 16 GB
        "ee60071204124093e0088ea3bc6af75d75ed09775ef0832e6c632b3660a378b4", // auto
    )

    private fun ByteArray.sha() = MessageDigest.getInstance("SHA-256").digest(this)
        .joinToString("") { "%02x".format(it) }

    private fun File.smallFile(): ByteArray? {
        if (!isFile || length() > 128 * 1024) return null
        return inputStream().use { stream ->
            val bytes = ByteArray(128 * 1024 + 1)
            var n = 0
            while (n < bytes.size) {
                val read = stream.read(bytes, n, bytes.size - n)
                if (read < 0) return@use bytes.copyOf(n)
                n += read
            }
            null
        }
    }

    // Copy only the app list. Never import boot, tuning or interactive settings.
    internal fun apps(config: String): String? {
        val lines = config.lineSequence().map { it.substringBefore('#').trim() }
            .filter { it.substringBefore('=').trim() == "APPS" }.toList()
        if (lines.isEmpty()) return "dev.nxnative.android.peanuts"
        val list = lines.singleOrNull()?.substringAfter('=', "")?.split(',')?.map { it.trim() } ?: return null
        if (list.size > 128 || list.any { it.length > 255 || !it.matches(Regex("[A-Za-z0-9_]+(?:[.][A-Za-z0-9_]+)+")) }) return null
        return list.distinct().joinToString(",")
    }

    private fun String.insertOnce(key: String, text: String): String {
        check(indexOf(key) >= 0 && indexOf(key) == lastIndexOf(key))
        return replace(key, text)
    }

    private fun worker(source: String, hook: String): String = source
        .insertOnce("main() {\n", "\n$hook\n\nmain() {\n")
        .insertOnce("  trap : INT TERM HUP\n", "  trap : INT TERM HUP\n  tandem_stop\n")
        .insertOnce("  count_offline_blocks\n  log \"start", "  count_offline_blocks\n  tandem_start\n  log \"start")
        .insertOnce("    if [ -z \"\$app_pid\" ]; then\n      if [ -n \"\$seen_pid\" ]; then",
            "    if [ -z \"\$app_pid\" ]; then\n      tandem_pending && continue\n      if [ -n \"\$seen_pid\" ]; then")
        .insertOnce("      nap \$IDLE_POLL\n      continue\n    fi\n",
            "      tandem_idle\n      continue\n    fi\n    tandem_due=0\n")

    // The stock launcher searches all of storage for dropcache_ctl.sh. Give this copy a
    // different name and use only the fixed, verified runtime next to these launchers.
    private fun launcher(command: String, runtime: Map<String, ByteArray>) = buildString {
        appendLine("#!/system/bin/sh")
        appendLine("cd /sdcard/Download/$OUTPUT/runtime || exit 1")
        appendLine("sha256sum -c - <<'CHECKS' || exit 1")
        for ((name, bytes) in runtime) {
            if (command != "stop" || name == "tandem_ctl.sh") appendLine("${bytes.sha()}  $name")
        }
        appendLine("CHECKS")
        appendLine("AYNRAM_NEWEST=1 sh /sdcard/Download/$OUTPUT/runtime/tandem_ctl.sh $command >/dev/null 2>&1 &")
    }.toByteArray()

    fun prepare(source: File, downloads: File, appId: String, hook: String): Result {
        val body = File(source, "dropcache_body.sh").smallFile()
        val ctl = File(source, "dropcache_ctl.sh").smallFile()
        val tune = File(source, "dropcache_tuning.sh").smallFile()
        if (body == null || body.sha() != BODY || ctl == null || ctl.sha() != CONTROL ||
            tune == null || tune.sha() !in tuning) return Result.UNSUPPORTED
        val conf = File(source, "dropcache.conf")
        val names = if (conf.exists()) conf.smallFile()?.decodeToString() ?: return Result.BAD_CONFIG else ""
        val packages = apps(names) ?: return Result.BAD_CONFIG
        require(appId.matches(Regex("[A-Za-z0-9_.]+")))
        val receiver = hook.replace("\r\n", "\n").trim().insertOnce("@APPLICATION_ID@", appId)
        // The prepared copy never edits the device's boot script.
        val controller = ctl.decodeToString()
        val boot = controller.indexOf("  case \$(conf_value AUTOSTART) in")
        val end = controller.indexOf("  esac\n", boot)
        check(boot >= 0 && end > boot)
        val runtime = mapOf(
            "dropcache_body.sh" to worker(body.decodeToString(), receiver).toByteArray(),
            "tandem_ctl.sh" to controller.removeRange(boot, end + "  esac\n".length).toByteArray(),
            "dropcache_tuning.sh" to tune,
            "dropcache.conf" to "APPS=$packages\nWINDOW=off\nNOTIFY=off\n".toByteArray(),
        )
        val files = runtime.mapKeys { "runtime/${it.key}" } + mapOf(
            "Basic.sh" to launcher("start nowindow", runtime),
            "Plus.sh" to launcher("start plus nowindow", runtime),
            "Stop.sh" to launcher("stop", runtime),
        )
        return publish(File(downloads, OUTPUT), files)
    }

    @Synchronized internal fun publish(output: File, files: Map<String, ByteArray>): Result {
        fun matches(dir: File) = files.all { (name, bytes) -> File(dir, name).smallFile()?.contentEquals(bytes) == true }
        if (output.exists()) return if (matches(output)) Result.ALREADY_READY else Result.CONFLICT
        val staging = File(output.parentFile, ".tandem-prepare-${java.util.UUID.randomUUID()}")
        if (!staging.mkdir()) return Result.IO_ERROR
        try {
            if (!File(staging, "runtime").mkdir()) return Result.IO_ERROR
            for ((name, bytes) in files) File(staging, name).writeBytes(bytes)
            if (!matches(staging)) return Result.IO_ERROR
            if (output.exists()) return Result.CONFLICT
            if (!staging.renameTo(output)) return Result.IO_ERROR
            return Result.READY
        } finally {
            // Only remove files from this attempt, never an existing or user-selected folder.
            for (name in files.keys) File(staging, name).delete()
            File(staging, "runtime").delete()
            staging.delete()
        }
    }
}
