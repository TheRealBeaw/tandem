package io.github.zahakj.tandem

import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Native Android ports of PS Vita games: apps rebuilt from one game (static recompilations and the like) that play
 * it without an emulator. Each is known here by the title IDs it plays, read from a game's .dpt/.psvita shortcut
 * ("[vita_game_id] PCSA00011"). Such a port is offered in the emulator picker only for its own games, and plays them
 * by default once installed; Vita3K stays in the list.
 *
 * A port takes no game from a frontend: it imports the user's dump into itself and starts from its own launcher
 * activity, which shows its own screen with a Play button (or goes straight to the game when the port is set to skip
 * that screen). A running game comes back by its task being moved to the front ([GameResume]), so its game
 * activities are told apart from that screen ([gameActivity]) for resume, the companion and the running list.
 *
 * Its players are added to the Vita system in code ([withPorts]), so they are there with the user's own
 * platforms.json too, and are left out of the system's own emulator list (a port is never a whole system's default).
 */
object VitaPorts {
    const val PLATFORM = "psvita"

    /**
     * One port: its package, its launcher activity, the title IDs it plays (only those its project says it supports),
     * and the simple names of the activities its game plays in (any other activity of it is its own screen).
     */
    data class Port(val pkg: String, val activity: String, val titles: Set<String>, val gameActivity: Regex)

    /** Each port with only the title IDs its own project says it plays (this one: PCSA00011, version 01.01). */
    val PORTS = listOf(
        Port(
            pkg = "com.gravityport.app.bootstrap",
            activity = "com.gravityport.app.LauncherActivity",
            titles = setOf("PCSA00011"),
            // Game30Activity, Game60Activity, Game120Activity (the frame rate chosen on its screen); LauncherActivity is the screen.
            gameActivity = Regex("""^Game\d+Activity$"""),
        ),
    )

    /** The name a port's player is kept under (a game's choice): never shown, [PlayerChoices.label] gives a generic one. */
    fun specName(port: Port): String = "native-port:${port.pkg}" // tx-ok: an id, never shown

    fun spec(port: Port): LaunchSpec = LaunchSpec(
        name = specName(port),
        component = "${port.pkg}/${port.activity}",
        action = "android.intent.action.MAIN",
        game = "none",
        extras = emptyMap(),
        categories = listOf("android.intent.category.LAUNCHER"),
    )

    fun port(pkg: String?): Port? = PORTS.firstOrNull { it.pkg == pkg }

    fun isPort(pkg: String?): Boolean = port(pkg) != null

    /** Whether the port in [pkg] plays the game with [titleId]. */
    fun plays(pkg: String?, titleId: String?): Boolean =
        titleId != null && port(pkg)?.titles?.contains(titleId.trim().uppercase()) == true

    /** [platform] with every port's player added when it is the Vita system (and the port isn't there already). */
    fun withPorts(platform: Platform): Platform {
        if (platform.id != PLATFORM) return platform
        val missing = PORTS.filter { p -> platform.allPlayers.none { it.packageName == p.pkg } }.map(::spec)
        return if (missing.isEmpty()) platform else platform.copy(allPlayers = platform.allPlayers + missing)
    }

    /** The players a Vita game with [titleId] may list, out of [all]: the ports only for their own games. */
    fun forTitle(all: List<LaunchSpec>, titleId: String?): List<LaunchSpec> =
        all.filter { !isPort(it.packageName) || plays(it.packageName, titleId) }

    /** Who a Vita game plays in when nobody chose, out of [ps] (from [forTitle]): its port, else the first. */
    fun default(ps: List<LaunchSpec>): LaunchSpec? = ps.firstOrNull { isPort(it.packageName) } ?: ps.firstOrNull()

    /**
     * Whether [cls] (an activity's full class name) is one a port's game plays in; null when it is no port's (the
     * package of a port's activities can differ from the app's, so this goes by the class's package).
     */
    fun gameActivity(cls: String): Boolean? {
        val owner = cls.substringBeforeLast('.', "")
        val port = PORTS.firstOrNull { it.activity.substringBeforeLast('.') == owner } ?: return null
        return port.gameActivity.matches(cls.substringAfterLast('.'))
    }

    private val ids = ConcurrentHashMap<String, Pair<Long, String?>>()

    /** The title ID in [file], a .dpt/.psvita shortcut; read once per change of the file. */
    fun titleId(file: File): String? {
        val stamp = file.lastModified()
        ids[file.path]?.let { (s, id) -> if (s == stamp) return id }
        val id = GameFiles.idIn(GameFiles.firstLine(file))?.uppercase()
        ids[file.path] = stamp to id
        return id
    }
}
