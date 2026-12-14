package io.github.zahakj.tandem

import java.io.File

/**
 * Asterwake (github.com/Link-248/asterwake) and Banana Native: native Switch and Switch 2 apps of Peanuts Native's
 * family that take a game from a frontend by its path. Their `<package>.Launch` alias (Asterwake's FrontendLaunch,
 * android/FRONTENDS.md) reads the extra `game`: a game it has prepared starts at once, anything else opens its Home
 * with the game to prepare it. They keep their library to themselves, so Tandem never knows which games are ready,
 * and never makes them a Switch game's default unless nothing else plays it.
 */
object BananaNative {
    const val ASTERWAKE = "dev.asterwake.android"
    const val BANANA = "dev.bananative.android"
    val PACKAGES = listOf(ASTERWAKE, BANANA)

    fun isBanana(pkg: String?): Boolean = pkg in PACKAGES

    /** Any app that plays Switch games natively: Peanuts Native's builds or these. */
    fun isNative(pkg: String?): Boolean = PeanutsNative.isPeanuts(pkg) || isBanana(pkg)

    /**
     * Whether [pkg] fills the bottom screen itself while a game plays: Asterwake does on the Thor alone (its
     * ThorLowerScreen: stats, the cover, a companion, or black), and leaves that screen alone on any other handheld.
     */
    fun fillsLowerScreen(pkg: String?, model: String? = deviceModel): Boolean = pkg == ASTERWAKE && model == THOR

    private const val THOR = "AYN Thor"
    private val deviceModel: String? by lazy { runCatching { android.os.Build.MODEL }.getOrNull() }

    /** The file to hand [spec] for [game] when it is one of these: its .nup when Peanuts imported the dump into one. */
    fun launchFile(game: Game, spec: LaunchSpec): File? =
        if (isBanana(spec.packageName) && !game.unpacked) packageFor(game.file) else null

    /**
     * The `.nup` package a dump was imported into, which these apps read as it is: `switch/Some Game.nsp` becomes
     * `switch/Some Game/Some Game.nup` (as Peanuts imports it), or one beside it under the same name. Null for a
     * package itself, or a dump with none.
     */
    internal fun packageFor(dump: File, exists: (File) -> Boolean = File::isFile): File? {
        if (NupFiles.isNup(dump.name)) return null
        val stem = dump.nameWithoutExtension
        val dir = dump.parentFile ?: return null
        return listOf(File(File(dir, stem), "$stem.${NupFiles.EXT}"), File(dir, "$stem.${NupFiles.EXT}")).firstOrNull(exists)
    }
}
