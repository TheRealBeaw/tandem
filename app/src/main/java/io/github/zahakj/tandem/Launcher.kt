package io.github.zahakj.tandem

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.DocumentsContract
import android.util.Log
import io.github.zahakj.tandem.data.SystemPrefs
import io.github.zahakj.tandem.ui.LaunchFx
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuRemoteProcess
import java.io.File

/**
 * Starts games, and brings a game back instead of restarting it when it is still running in its emulator.
 *
 * Android does not tell apps which other apps are running, so the resume check goes through Shizuku when it is
 * available. Without Shizuku every launch starts the game fresh, like other frontends do.
 */
object Launcher {
    private const val TAG = "Tandem"
    private const val PREFS = "last_played"
    private val scope = MainScope()

    /** Everything needed to start one game, worked out before the launch animation plays. */
    class Plan(val game: Game, val spec: LaunchSpec, val intent: Intent?, val uri: Uri?, val bottom: Boolean)

    /** True while [launch] asks Shizuku whether the launch would close a running game; further presses wait. */
    private var checking = false
    /** The "can't check for running games" note shows once per run of Tandem, not on every launch. */
    private var toldCantSee = false

    /**
     * Starts [game]: checks it can start, plays the launch animation (when the UI is showing and motion is on), then
     * opens the emulator. Problems are explained by Pip instead of a bare toast.
     *
     * Every launch in Tandem comes through here (grids, lists, search, collections, Up next, the switcher, the Start
     * panel, widgets). When starting [game] would close a game still running, Tandem asks first (ui/CloseAsk.kt);
     * the answer starts it with [proceed] or resumes the running one instead. The same game still running resumes
     * without asking, as does everything when Tandem can't see other apps (no Shizuku).
     */
    fun launch(ctx: Context, game: Game, bottom: Boolean? = null) {
        SystemPrefs.init(ctx)
        when (val prepared = prepare(ctx, game)) {
            is LaunchProblem -> { Log.i(TAG, "Not started ${LogSafe.game(game.key)}: ${prepared.javaClass.simpleName}"); LaunchFx.problem = prepared }
            is Plan -> {
                // [bottom]: this once on the bottom (true) or top screen, whatever the game's own choice.
                val p = if (bottom == null || bottom == prepared.bottom) prepared
                else Plan(prepared.game, prepared.spec, prepared.intent, prepared.uri, bottom)
                // Never silent: a launch that waits says why (a test launch from the shell sees only the log).
                if (LaunchFx.busy || LaunchFx.closeAsk != null || LaunchFx.playerAsk != null || checking) {
                    Log.i(TAG, "Not started ${LogSafe.game(game.key)}: another launch is under way or waiting for an answer")
                    return
                }
                // A player from a platform file in ROMs/ that hasn't started a game before: the user says yes first (once).
                if (!game.platform.isApps && PlayerTrust.needsAsk(ctx, p.spec)) { LaunchFx.askPlayer(ctx, game, bottom, p.spec); return }
                // Android apps never close anything (Tandem only brings them up), and asking may be switched off.
                // Already running: it comes back (Launcher.open resumes it, closing nothing), so there is nothing to ask and no
                // reason to wait for a check or the whole launch zoom.
                val resuming = RunningGames.list.any { it.game?.key == game.key }
                if (resuming || game.platform.isApps || !RunningGames.askBeforeClosingOn()) { proceed(ctx, p, quick = resuming); return }
                checking = true
                scope.launch {
                    val closing = try {
                        withContext(Dispatchers.IO) { RunningGames.wouldClose(ctx, p.spec.packageName, game.file.path, p.spec.component == LaunchSpec.ANY_APP) }
                    } finally {
                        checking = false
                    }
                    when {
                        closing == null -> {
                            if (!toldCantSee) { toldCantSee = true; io.github.zahakj.tandem.ui.Toasts.show(Tx.s(R.string.play_cant_see_running)) }
                            proceed(ctx, p)
                        }
                        closing.isEmpty() -> proceed(ctx, p)
                        else -> {
                            Log.i(TAG, "Waiting to start ${LogSafe.game(game.key)}: asking before closing ${closing.joinToString { it.pkg }}")
                            LaunchFx.askToClose(ctx, p, closing)
                        }
                    }
                }
            }
        }
    }

    /** Starts [p] without asking: the launch sound, then the animation (or straight away with motion off). */
    fun proceed(ctx: Context, p: Plan, quick: Boolean = false) {
        if (LaunchFx.busy) return
        io.github.zahakj.tandem.ui.GameSoundbites.stop()
        io.github.zahakj.tandem.ui.Sounds.launch()
        if (LaunchFx.canAnimate()) LaunchFx.play(ctx, p, quick)
        // No animation: still keep the Shizuku checks off the main thread.
        else scope.launch { withContext(Dispatchers.IO) { start(ctx, p) }?.let { LaunchFx.problem = it } }
    }

    /** A [Plan], or the [LaunchProblem] that stops [game] from starting. */
    fun prepare(ctx: Context, game: Game): Any {
        val bottom = LaunchDisplay.wantsBottom(game)
        if (game.platform.isApps) {
            val pkg = AndroidApps.packageOf(game)
            if (!AndroidApps.isLaunchable(ctx, pkg)) return LaunchProblem.AppMissing(game)
            return Plan(game, game.platform.allPlayers.first(), null, null, bottom)
        }
        // Peanuts' library not read yet (Tandem only just started): read it before deciding where a Switch game plays.
        if (game.platform.id in GameFinder.NATIVE && PeanutsNative.libraries.isEmpty() && android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            PeanutsNative.refreshNow()
        }
        // A launch line of the game's own that doesn't read stops here, rather than falling back to an emulator that
        // would be handed a .launch file (CustomLaunch.kt).
        (CustomLaunch.parsedFor(game, ctx.packageName) as? CustomLaunch.Parsed.Bad)?.let { bad ->
            return LaunchProblem.WontOpen(game, CustomLaunch.placeholder(), CustomLaunch.explain(bad))
        }
        val chosen = game.platform.playerFor(game)
            ?: return LaunchProblem.NoEmulator(game, game.platform.playersFor(game, game.platform.allPlayers).firstOrNull())
        if (!game.file.exists()) return LaunchProblem.FileMissing(game)
        // A shortcut of the user's for a DroidDeck or GameNative game starts from Tandem's file, which has every app's id.
        // A multi-disc game's playlist, or disc 1 for an emulator that can't open one (Discs.kt).
        val disc = Discs.launchFile(game, chosen)?.takeIf { it.exists() }
        // Asterwake and Banana Native read the .nup Peanuts made of a dump: they get that, not the dump.
        val file = AppLibraries.launchFile(game, chosen) ?: BananaNative.launchFile(game, chosen) ?: disc ?: game.file
        val spec = chosen.forFile(file)
        val shared = disc ?: game.file
        val uri = documentUri(ctx, shared) ?: Uri.fromFile(shared)
        val intent = try {
            if (OtherApps.isOther(spec)) OtherApps.intent(ctx, spec.packageName, uri, file) ?: return LaunchProblem.WontOpen(game, spec, null)
            else LaunchIntents.build(spec, game, uri, file)
        } catch (e: BadShortcutException) {
            return LaunchProblem.BadShortcut(game, e.message.orEmpty())
        } catch (e: IllegalArgumentException) {
            return LaunchProblem.WontOpen(game, spec, e.message)
        }
        intent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        // Never Tandem itself, its own files, or (for a player from a file in ROMs/) any content but the game.
        LaunchGuard.refusal(ctx, spec, intent, uri)?.let { why ->
            Log.w(TAG, "Not started with ${spec.component}: $why")
            return LaunchProblem.WontOpen(game, spec, why)
        }
        return Plan(game, spec, intent, uri, bottom)
    }

    /**
     * Opens the emulator for [plan]. Returns a problem if it couldn't. Blocking (asks Shizuku): call off the main
     * thread. A hidden game in private mode may first take the handheld offline (Offline.kt).
     */
    fun start(ctx: Context, plan: Plan): LaunchProblem? {
        onMain { io.github.zahakj.tandem.ui.GameSoundbites.stop() }
        val pkg = if (plan.game.platform.isApps) AndroidApps.packageOf(plan.game) else plan.spec.packageName
        if (!Offline.beforeLaunch(ctx, plan.game, pkg)) { Offline.launchFailed(ctx); return LaunchProblem.NotOffline(plan.game, plan) }
        // A Switch game in both Eden Duo and Peanuts Native carries on from whichever save is newer.
        SaveSync.beforeLaunch(ctx, plan.game, pkg)?.let { said -> onMain { io.github.zahakj.tandem.ui.Toasts.show(said) } }
        val problem = try { open(ctx, plan) } catch (e: Exception) { Offline.launchFailed(ctx); throw e }
        if (problem != null) Offline.launchFailed(ctx)
        return problem
    }

    private fun open(ctx: Context, plan: Plan): LaunchProblem? {
        val game = plan.game
        val options = LaunchDisplay.optionsFor(ctx, plan.bottom)
        // The bottom screen's details panel would sit on top of a game started down there.
        if (options != null) (ctx as? MainActivity)?.let { a -> a.runOnUiThread { a.hideBottomScreen() } }
        // A game left running on the other screen never sent Tandem to the background, so close its session here.
        onMain { Sessions.finish(ctx) }

        if (game.platform.isApps) {
            val pkg = AndroidApps.packageOf(game)
            val wasRunning = Processes.open(pkg, maxAgeMs = 1500) == true
            // Tandem's bottom-screen home first (when none is alive), so the companion and the game land above it.
            SecondaryHome.beforeLeave(ctx, pkg, game = true)
            // The bottom screen while it plays (GameCompanion.kt), opened first so the app, started last, keeps the controller.
            GameCompanion.show(ctx, game, pkg, bottom = options != null)
            CompanionApps.startFor(ctx, game, pkg, bottom = options != null)
            if (!AndroidApps.open(ctx, pkg, options)) { GameCompanion.dismiss(); CompanionApps.release(); return LaunchProblem.AppMissing(game) }
            if (!wasRunning) AynRamWake.onLaunch(ctx)
            onMain { Sessions.start(ctx, game, newPlay = !wasRunning) }
            return null
        }

        val spec = plan.spec
        if (PlayerTrust.needsAsk(ctx, spec)) return LaunchProblem.WontOpen(game, spec, "not allowed yet")
        val intent = plan.intent ?: return LaunchProblem.WontOpen(game, spec, null)
        val pkg = spec.packageName
        val key = "$pkg|${game.file.path}"
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val anyApp = spec.component == LaunchSpec.ANY_APP
        // Tandem's bottom-screen home first (when none is alive), so the companion and the game land above it.
        SecondaryHome.beforeLeave(ctx, if (anyApp) null else pkg, game = true)
        val snap = Processes.snapshot(maxAgeMs = 1500)
        // Alive: the emulator's process exists, maybe only cached (its task gone, or back at its menu). Enough to close
        // it before starting; only a game still open in it is resumed.
        val running = if (anyApp) false else snap?.alive(pkg)
        val playing = !anyApp && snap?.playing(pkg) == true

        if (playing && prefs.getString(pkg, null) == key && RunningGames.stillOurs(ctx, pkg, snap)) {
            // The game's own task, moved to the front where it is (GameResume.kt); the launcher activity only when no
            // task is known, since starting it can open a new task and lose the game.
            val target = GameResume.target(snap?.tasks, pkg)
            val front = if (target == null) GameResume.launcherIntent(ctx, pkg) else null
            if (target != null || front != null) {
                // Where the game is, not where it would start: the companion goes on the other screen.
                val bottom = target?.let { GameResume.onBottom(it) } ?: (options != null)
                if (bottom && options == null) (ctx as? MainActivity)?.let { a -> a.runOnUiThread { a.hideBottomScreen() } }
                try {
                    // Brought back, not started: the companion's "Playing" carries on from this session's time.
                    val earlier = RunningGames.list.firstOrNull { it.pkg == pkg }?.let { RunningGames.sessionSeconds(it) } ?: 0L
                    GameCompanion.show(ctx, game, pkg, bottom = bottom, earlierMs = earlier * 1000)
                    CompanionApps.startFor(ctx, game, pkg, bottom = bottom)
                    if (target == null || !GameResume.bringBack(ctx, target)) {
                        val intent = front ?: GameResume.launcherIntent(ctx, pkg) ?: throw ActivityNotFoundException(pkg)
                        ctx.startActivity(intent, options ?: io.github.zahakj.tandem.ui.ScreenRoles.gameLaunchOptions(ctx))
                    }
                    onMain { Sessions.start(ctx, game, newPlay = false) }
                    Log.i(TAG, "Resumed ${LogSafe.game(game.key)} in $pkg" + (target?.let { " (task ${it.task} on display ${it.display})" } ?: ""))
                    return null
                } catch (e: Exception) {
                    Log.w(TAG, "Resume failed for ${LogSafe.game(game.key)} in $pkg, starting fresh", e)
                }
            }
        }
        // Only one game at a time, if that setting is on (no need for helper apps that close the previous game).
        if (running != null && RunningGames.closePreviousOn()) RunningGames.closeOthers(ctx, keep = pkg)
        // A different game is open in this emulator; some (Eden) ignore a new game while one is running.
        if (running == true) Shell.run("am", "force-stop", pkg)

        val uri = plan.uri
        if (uri?.scheme == "content" && !anyApp) {
            try {
                ctx.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            } catch (e: SecurityException) {
                Log.w(TAG, "Could not share ${LogSafe.game(game.key)} with $pkg", e)
            }
        }
        // The bottom screen while the game plays (GameCompanion.kt). Opened before the game, so the game, started last,
        // is the one with the controller.
        GameCompanion.show(ctx, game, if (anyApp) null else pkg, bottom = options != null)
        CompanionApps.startFor(ctx, game, if (anyApp) null else pkg, bottom = options != null)
        return try {
            ctx.startActivity(intent, options ?: io.github.zahakj.tandem.ui.ScreenRoles.gameLaunchOptions(ctx))
            if (!anyApp) {
                AynRamWake.onLaunch(ctx)
                prefs.edit().putString(pkg, key).apply()
                RunningGames.onStarted(ctx, pkg)
            }
            onMain { Sessions.start(ctx, game, newPlay = true) }
            Log.i(TAG, "Started ${LogSafe.game(game.key)} with ${spec.name} on ${if (options != null) "bottom" else "main"} screen")
            null
        } catch (e: ActivityNotFoundException) {
            GameCompanion.dismiss()
            CompanionApps.release()
            Log.e(TAG, "No activity for ${spec.component}", e)
            if (Emulators.isInstalled(pkg)) LaunchProblem.WontOpen(game, spec, null) else LaunchProblem.NoEmulator(game, spec)
        } catch (e: SecurityException) {
            GameCompanion.dismiss()
            CompanionApps.release()
            Log.e(TAG, "Launch failed for ${LogSafe.game(game.key)} in $pkg", e)
            LaunchProblem.WontOpen(game, spec, e.message)
        } catch (e: IllegalArgumentException) {
            // Thrown for an unusable launch display, among others.
            GameCompanion.dismiss()
            CompanionApps.release()
            Log.e(TAG, "Launch failed for ${LogSafe.game(game.key)} in $pkg", e)
            LaunchProblem.WontOpen(game, spec, e.message)
        }
    }

    /** Play tracking and focus memory belong to the UI thread; [start] runs in the background. */
    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else Handler(Looper.getMainLooper()).post(block)
    }

    /** True when [game] is the last one started in its emulator and that emulator is still running. */
    fun canResume(ctx: Context, game: Game): Boolean {
        if (game.platform.isApps) return Processes.open(AndroidApps.packageOf(game)) == true
        val pkg = game.platform.playerFor(game)?.packageName ?: return false
        val last = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(pkg, null)
        // A few seconds' old answer is fine here, and keeps browsing from asking Shizuku on every game.
        return last == "$pkg|${game.file.path}" && Processes.playing(pkg) == true &&
            RunningGames.stillOurs(ctx, pkg, Processes.snapshot())
    }

    /** The file of the game Tandem last started in emulator [pkg], if any. */
    fun lastGamePath(ctx: Context, pkg: String): String? =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(pkg, null)?.substringAfter('|', "")?.ifEmpty { null }

    /**
     * Emulators that only open shared links (Eden, Cemu, melonDS) get a document link inside a folder the user gave
     * Tandem access to (the ROMs folder, or one added in Systems); access to that can be passed on, unlike a plain
     * file path.
     */
    internal fun documentUri(ctx: Context, file: File): Uri? {
        // Folders added with the folder picker come with their own access.
        for ((path, tree) in SystemPrefs.data.trees) {
            if (!file.path.startsWith("$path/")) continue
            val treeUri = Uri.parse(tree)
            val base = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: continue
            return DocumentsContract.buildDocumentUriUsingTree(treeUri, base.trimEnd('/') + "/" + file.path.removePrefix("$path/"))
        }
        val root = Environment.getExternalStorageDirectory().path
        val romsTree = Prefs.romsTree(ctx) ?: return null
        if (!file.path.startsWith("$root/")) return null
        return DocumentsContract.buildDocumentUriUsingTree(romsTree, "primary:" + file.path.removePrefix("$root/"))
    }
}


/**
 * Play time: a session starts when a game is launched and ends when Tandem is shown again. Sessions longer than
 * [MAX_SESSION_MS] are capped, in case the device slept with the game open.
 */
object Sessions {
    private const val PREFS = "session"
    private const val MAX_SESSION_MS = 6 * 60 * 60 * 1000L
    /** Shorter is a failed start or an accidental tap, not play: no play time, count or session. */
    const val MIN_PLAY_MS = 10_000L

    /**
     * Notes that [game] started. From now on it is the last game played ([opened]): Continue and "last played" follow
     * the launch itself. They used to wait for the return to Tandem and its 10 seconds, so a game opened and closed
     * quickly, or one whose return never came through the library (Tandem restarted while it ran, Home handing the
     * game back), left Continue on the game before. Play time, the play count and the session still wait until it
     * lasted a little while, see [finish]. Which game is open in which emulator, for resuming, is kept separately by
     * the launcher.
     */
    fun start(ctx: Context, game: Game, newPlay: Boolean) {
        val now = System.currentTimeMillis()
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("key", game.key).putLong("start", now).putBoolean("new", newPlay).apply()
        io.github.zahakj.tandem.data.Store.update(game.key) { opened(it, now) }
        Offline.started()
        Immersion.started(ctx)
        Performance.started(ctx, game)
        DiscordPresence.playing(ctx, game, now)
        PadLink.gameStarted()
    }

    /** Called when Tandem comes back to the front. */
    fun finish(ctx: Context) { take(ctx)?.invoke() }

    /** The key of the game whose session is still open (started, and Tandem hasn't come back since), if any. */
    fun openKey(ctx: Context): String? = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("key", null)

    /**
     * Ends the session now (so a game started right after starts a new one) and returns the recording of it, to run
     * when convenient: recording changes the game's details, which recomposes the screens showing them, so coming
     * back to Tandem runs it after the first frames. Null when there is nothing to record.
     */
    fun take(ctx: Context): (() -> Unit)? {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = prefs.getString("key", null) ?: return null
        DiscordPresence.stopped()
        Offline.gameEnded(ctx)
        Immersion.gameEnded(ctx)
        Performance.gameEnded(ctx)
        val start = prefs.getLong("start", 0)
        val newPlay = prefs.getBoolean("new", true)
        val now = System.currentTimeMillis()
        val elapsed = (now - start).coerceIn(0, MAX_SESSION_MS)
        prefs.edit().clear().apply()
        // A failed start or an accidental tap: no play time, count or session ("last played" came with the launch).
        if (elapsed < MIN_PLAY_MS) return null
        // A Steam game may have unlocked something: looked up in the background, announced when it has.
        SteamAchievements.afterSession(key)
        return {
            io.github.zahakj.tandem.data.Store.update(key) {
                val played = it.copy(playSeconds = it.playSeconds + elapsed / 1000, lastPlayed = now, playCount = it.playCount + if (newPlay) 1 else 0)
                // A real session moves a game out of the backlog (or out of having no status) into Playing.
                io.github.zahakj.tandem.data.GameStatus.afterSession(played, elapsed / 1000, now)
            }
            io.github.zahakj.tandem.data.HomeStore.addSession(key, start, elapsed / 1000)
            io.github.zahakj.tandem.ui.Trophies.check()
        }
    }

    /** [m] once its game was opened at [now]: the last played, never moved back (a clock set back). Plain, for tests. */
    fun opened(m: io.github.zahakj.tandem.data.GameMeta, now: Long): io.github.zahakj.tandem.data.GameMeta =
        if (m.lastPlayed >= now) m else m.copy(lastPlayed = now)
}

object Shell {
    fun ready(): Boolean {
        val ok = try {
            Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (t: Throwable) {
            false
        }
        // Shizuku may be running with its binder in Tandem's other process only: ask that one (ShizukuPeers).
        if (!ok) ShizukuPeers.nudge()
        return ok
    }

    /** Shizuku is [ready] and runs as root (some things, like pausing other apps' processes, need that). */
    fun root(): Boolean = ready() && runCatching { Shizuku.getUid() == 0 }.getOrDefault(false)

    /**
     * Waits up to [timeoutMs] for Shizuku in a process that has only just started (its binder arrives a moment
     * after). Blocking: call off the main thread.
     */
    fun waitReady(timeoutMs: Long): Boolean {
        val end = android.os.SystemClock.elapsedRealtime() + timeoutMs
        while (true) {
            if (ready()) return true
            if (android.os.SystemClock.elapsedRealtime() >= end) return false
            Thread.sleep(250)
        }
    }

    /** Runs one shell command through Shizuku and returns its output, or null when Shizuku isn't available. */
    fun run(vararg cmd: String): String? = exec(cmd, cmd.size)

    /**
     * [run] for a command that carries a secret (a Wi-Fi password) after its first [shown] arguments: a failure is
     * logged with those only, so the secret never reaches the log. Each argument goes to the process as it is, on
     * its own: no shell reads them.
     */
    fun runSecret(shown: Int, vararg cmd: String): String? = exec(cmd, shown)

    private fun exec(cmd: Array<out String>, shown: Int): String? {
        // No Shizuku (its link down after Tandem was killed, say): root, on a handheld whose root Tandem may use.
        if (!ready()) return rootExec(cmd, shown)
        return try {
            // newProcess is private in Shizuku 13, but still the simplest way to run a single command.
            val m = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
            m.isAccessible = true
            val p = m.invoke(null, arrayOf(*cmd), null, null) as Process
            try {
                val out = p.inputStream.bufferedReader().readText()
                p.waitFor()
                out
            } finally {
                release(p)
            }
        } catch (t: Throwable) {
            Log.w("Tandem", "Shizuku command failed: ${cmd.take(shown).joinToString(" ")}${if (shown < cmd.size) " …" else ""}", t)
            null
        }
    }

    /** [exec] through `su`, when root may be asked (io.github.zahakj.tandem.monitor.RootShell); null otherwise. Blocking. */
    private fun rootExec(cmd: Array<out String>, shown: Int): String? = runCatching {
        if (!io.github.zahakj.tandem.monitor.RootShell.worthTrying()) return null
        // One line for `su -c`: each argument quoted, so nothing in it is read by the shell.
        val line = shellLine(cmd.asList())
        val p = ProcessBuilder("su", "-c", line).redirectErrorStream(false).start()
        val out = p.inputStream.bufferedReader().readText()
        if (!p.waitFor(30, java.util.concurrent.TimeUnit.SECONDS)) { p.destroy(); return null }
        if (p.exitValue() != 0 && out.isEmpty()) null else out
    }.onFailure { Log.w("Tandem", "Root command failed: ${cmd.take(shown).joinToString(" ")}") }.getOrNull()

    /** Starts [cmd] through Shizuku and hands back the running process (its stdin, stdout), or null. */
    fun spawn(cmd: List<String>): Process? {
        if (!ready()) return null
        return try {
            val m = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
            m.isAccessible = true
            m.invoke(null, cmd.toTypedArray(), null, null) as Process
        } catch (t: Throwable) {
            Log.w("Tandem", "Shizuku couldn't start ${cmd.firstOrNull()}", t)
            null
        }
    }

    /**
     * Shizuku keeps every process it starts in a static set until the process's binder dies, which only happens
     * when Shizuku itself goes away. Each command would otherwise stay referenced for as long as Tandem runs,
     * along with a binder and a death link (about two a minute while Tandem watches what is open).
     */
    private val cache: MutableSet<*>? by lazy {
        runCatching {
            ShizukuRemoteProcess::class.java.getDeclaredField("CACHE").apply { isAccessible = true }.get(null) as MutableSet<*>
        }.getOrNull()
    }

    /**
     * Runs the shell script at [script] (see [script]) as root: `su` through Shizuku, each argument quoted. Its
     * output, or null when Shizuku isn't available. Without `su` the output is empty, so scripts print a word of
     * their own to say they ran. Blocking: call off the main thread.
     */
    fun su(script: String, vararg args: String): String? =
        run("su", "-c", shellLine(listOf("sh", script) + args))

    /** Asset [name] copied out of the APK where root can read it (again whenever the app is updated): its path. */
    fun script(ctx: Context, name: String): String {
        val f = File(ctx.filesDir, name)
        val wanted = ctx.assets.open(name).use { it.readBytes() }
        if (!f.isFile || !f.readBytes().contentEquals(wanted)) f.writeBytes(wanted)
        return f.path
    }

    /** Lets go of a finished process: closes its output, ends it on Shizuku's side and drops Shizuku's reference. */
    fun release(p: Process) {
        runCatching { p.inputStream.close() }
        runCatching { p.destroy() }
        runCatching { cache?.remove(p) }
    }
}

object Prefs {
    private const val NAME = "settings"

    fun romsTree(ctx: Context): Uri? =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).getString("roms_tree", null)?.let(Uri::parse)

    fun setRomsTree(ctx: Context, uri: Uri) =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putString("roms_tree", uri.toString()).apply()

    /**
     * Whether first-run setup has a games folder: the ROMs folder's link (or all of internal storage's), or a games
     * folder picked anywhere else, which comes with its own link (SystemPrefs.trees).
     */
    fun hasGamesFolder(ctx: Context): Boolean =
        romsTree(ctx) != null || SystemPrefs.also { it.init(ctx) }.data.roots.isNotEmpty()
}

/**
 * Shizuku's binder, shared between Tandem's two processes (Tandem's own and Tandem Monitor's `:monitor`).
 *
 * Shizuku hands its binder only to a process that starts while no other process of the app runs. When Tandem's process
 * was restarted while `:monitor` lived on (a crash, Android reclaiming memory), Shizuku never sent it again: Tandem said
 * "Shizuku is off" while Shizuku ran (2026-12-05). And `:monitor`, which asks Tandem's process for it, got nothing when
 * it asked before Tandem's had it. So each process passes the binder to the other through Tandem Monitor's link
 * (MonitorLink, MonitorService): when they connect, and whenever one finds Shizuku missing ([nudge], at most every few
 * seconds). A binder taken from the other process is Shizuku's own; Shizuku still checks Tandem's permission itself.
 */
object ShizukuPeers {
    /** Asks the other process for the binder; set by whichever link this process has. */
    @Volatile var ask: (() -> Unit)? = null
    @Volatile private var askedAt = 0L

    fun nudge() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - askedAt < ASK_EVERY_MS) return
        askedAt = now
        runCatching { ask?.invoke() }
    }

    /** This process's living Shizuku binder, to hand over. */
    fun own(): android.os.IBinder? = runCatching { Shizuku.getBinder()?.takeIf { Shizuku.pingBinder() } }.getOrNull()

    /** A binder from the other process: taken when this process has none that lives. */
    fun take(b: android.os.IBinder?, pkg: String) {
        if (b == null || !b.pingBinder()) return
        if (runCatching { Shizuku.pingBinder() }.getOrDefault(false)) return
        runCatching { Shizuku.onBinderReceived(b, pkg) }
            .onSuccess { Log.i("Tandem", "Shizuku's binder came from Tandem's other process") }
            .onFailure { Log.w("Tandem", "Shizuku's binder from the other process refused", it) }
    }

    private const val ASK_EVERY_MS = 5_000L
    const val X_BINDER = "shizuku"
}
