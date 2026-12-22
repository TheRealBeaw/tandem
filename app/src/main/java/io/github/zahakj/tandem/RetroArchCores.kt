package io.github.zahakj.tandem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Which RetroArch cores are downloaded. RetroArch keeps them in its private folder, which only root can list: Shizuku
 * running as root does. Without that nothing is known and every core player counts as present, as before. A core
 * that isn't there makes RetroArch open to a black screen with no error, so its player is left out like an
 * emulator that isn't installed.
 */
object RetroArchCores {
    private const val CORE_EXTRA = "LIBRETRO"
    private const val PACKAGE = "{package}"
    /** Away from Tandem for less than this, nobody has downloaded a core in RetroArch. */
    private const val AWAY_MS = 5_000L

    /** The core files found in each cores folder; a folder that couldn't be read is not here. */
    private var listed by mutableStateOf<Map<String, Set<String>>>(emptyMap())

    /** True only when [spec]'s core is known to be absent from its cores folder. */
    fun missing(spec: LaunchSpec): Boolean {
        val core = core(spec) ?: return false
        return listed[core.dir]?.let { core.file !in it } ?: false
    }

    /** RetroArch is installed and only [spec]'s core is missing: what is left to get is the core, not the app. */
    fun needsDownload(spec: LaunchSpec): Boolean = Emulators.isInstalled(spec.packageName) && missing(spec)

    /** The core's own name in a player called "RetroArch · Genesis Plus GX": what follows the dot. */
    fun coreName(spec: LaunchSpec): String = spec.name.substringAfter("· ", spec.name).trim()

    // The last time Tandem went to the background and the last listing (elapsedRealtime, 0 = never), and RetroArch's
    // lastUpdateTime per package at that listing: an update can move or clear its cores.
    @Volatile private var leftAt = 0L
    private var listedAt = 0L
    private var updated = emptyMap<String, Long>()

    /** Tandem went to the background, where RetroArch may be opened to download a core. */
    fun left() { leftAt = android.os.SystemClock.elapsedRealtime() }

    /**
     * [refresh] on coming back, but only when the cores could have changed: RetroArch is installed, and this is the first
     * listing, Tandem was away long enough to download a core there, or RetroArch was updated. A dialog or a quick
     * swap back from a game doesn't ask root to list folders again. Blocking (package manager, Shizuku): off the main thread.
     */
    @Synchronized
    fun refreshIfStale(ctx: android.content.Context, specs: Collection<LaunchSpec>) {
        val pkgs = specs.filter { core(it) != null && Emulators.isInstalled(it.packageName) }.map { it.packageName }.toSet()
        if (pkgs.isEmpty()) return
        val now = android.os.SystemClock.elapsedRealtime()
        val stamps = pkgs.associateWith { runCatching { ctx.packageManager.getPackageInfo(it, 0).lastUpdateTime }.getOrDefault(0L) }
        val away = leftAt != 0L && now - leftAt >= AWAY_MS
        if (listedAt != 0L && !away && stamps == updated) return
        refresh(specs)
        // Nothing read (no root yet: Shizuku binds a moment after start) is tried again on the next resume.
        listedAt = if (listed.isEmpty()) 0L else now
        updated = stamps
        leftAt = 0L
    }

    /** Lists the cores folders of [specs] again. Blocking (Shizuku): call off the main thread. */
    fun refresh(specs: Collection<LaunchSpec>) {
        val dirs = specs.mapNotNull { core(it)?.dir }.toSet()
        if (dirs.isEmpty() || !Shell.root()) {
            listed = emptyMap()
            return
        }
        listed = dirs.mapNotNull { dir -> files(Shell.run("ls", dir))?.let { dir to it } }.toMap()
    }

    /** The file names in `ls` [output], or null when it printed nothing (no folder, no permission): then nothing is known. */
    fun files(output: String?): Set<String>? =
        output?.lineSequence()?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet()?.takeIf { it.isNotEmpty() }

    /** The cores folder and file [spec] loads, from its LIBRETRO path; null for a player that isn't a RetroArch core. */
    fun core(spec: LaunchSpec): Core? {
        val path = spec.extras[CORE_EXTRA]?.values?.singleOrNull()?.replace(PACKAGE, spec.packageName) ?: return null
        if (!path.startsWith("/") || !path.endsWith(".so")) return null
        return Core(path.substringBeforeLast('/'), path.substringAfterLast('/'))
    }

    data class Core(val dir: String, val file: String)
}
