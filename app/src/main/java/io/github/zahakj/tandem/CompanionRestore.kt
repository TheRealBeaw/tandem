package io.github.zahakj.tandem

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * What the bottom-screen companion showed, kept on disk while a game plays, so [GameCompanion.restore] can bring it
 * back after Tandem's process restarts mid-game. The checks are plain functions so they can be tested without Android.
 */
object CompanionRestore {
    private const val PREFS = "companion"
    /** How long to wait for Shizuku's binder in a process that has only just started. */
    const val SHIZUKU_WAIT_MS = 10_000L
    /** A companion older than this is stale (the same cap as a play session). */
    const val MAX_AGE_MS = 6 * 60 * 60 * 1000L

    /** Remembers [info] for a restart, or forgets the companion (null). Safe from any thread. */
    fun save(ctx: Context, info: CompanionInfo?) {
        val edit = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear()
        if (info != null) {
            edit.putString("key", info.key).putString("title", info.title).putString("system", info.system)
                .putString("systemId", info.systemId).putString("hero", info.hero).putString("box", info.box)
                .putString("logo", info.logo).putString("mode", info.mode).putString("pkg", info.pkg)
                .putLong("start", info.start).putLong("earlier", info.earlier).putString("manual", info.manual)
        }
        edit.apply()
    }

    fun load(ctx: Context): CompanionInfo? {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = p.getString("key", null) ?: return null
        return CompanionInfo(
            key, p.getString("title", null).orEmpty(), p.getString("system", null).orEmpty(), p.getString("systemId", null).orEmpty(),
            p.getString("hero", null), p.getString("box", null), p.getString("logo", null),
            p.getString("mode", null) ?: GameCompanion.ART, p.getString("pkg", null), p.getLong("start", 0L), p.getLong("earlier", 0L),
            p.getString("manual", null),
        )
    }

    /**
     * Whether the companion recorded as [info] should come back: the game it was opened for ([CompanionInfo.pkg])
     * is the app in front on the main display ([frontPkg]), no other game's play session is open ([sessionKey]; a
     * visit to Tandem's home closes the session while the game runs on), it isn't hidden, and there is a bottom screen.
     * [processStart]: when the game's app process started, if known; one that came up after the companion was opened is
     * a later visit to the app, maybe with another game in it.
     */
    fun shouldRestore(
        info: CompanionInfo?,
        frontPkg: String?,
        sessionKey: String?,
        hidden: Boolean,
        singleScreen: Boolean,
        hasSecondDisplay: Boolean,
        now: Long,
        processStart: Long? = null,
    ): Boolean {
        info ?: return false
        val pkg = info.pkg
        return info.mode != GameCompanion.OFF && !pkg.isNullOrEmpty() && frontPkg == pkg && (sessionKey == null || sessionKey == info.key) &&
            !hidden && !singleScreen && hasSecondDisplay && now - info.start in 0..MAX_AGE_MS &&
            !Processes.restartedSince(processStart, info.start)
    }

    private val record = Regex("""ActivityRecord\{\S+ u\d+ ([A-Za-z0-9_.]+)/""")
    /** "ResumedActivity: …", "mResumedActivity: …" or "topResumedActivity=…" (not mLastResumedActivity and the like). */
    private val resumed = Regex("""^(?:m|top)?ResumedActivity\s*[:=]""")

    /**
     * The package of the activity resumed on display [displayId], from `dumpsys activity activities`: the first
     * resumed activity listed in that display's section (tasks are listed top to bottom). Older layouts without
     * display sections fall back to the global `topResumedActivity`. Null when nothing is resumed there.
     */
    fun frontPackage(dump: String, displayId: Int = 0): String? = front(dump, displayId)?.pkg

    /** An app's activity resumed on a display, and the task it is in (-1 when the dump didn't say). */
    data class Front(val pkg: String, val task: Int)

    /** The record's task: "t212" at the end of "ActivityRecord{… t212}". */
    private val recordTask = Regex("""\st(\d+)\b""")

    /** [frontPackage] with the task of that activity, so it can be brought to the front by its id ([GameResume]). */
    fun front(dump: String, displayId: Int = 0): Front? {
        var sections = false
        var inside = false
        for (raw in dump.lineSequence()) {
            val line = raw.trim()
            if (line.startsWith("Display #")) {
                sections = true
                inside = line.removePrefix("Display #").takeWhile { it.isDigit() } == displayId.toString()
                continue
            }
            if (inside && resumed.containsMatchIn(line)) frontOf(line)?.let { return it }
        }
        if (sections) return null
        return dump.lineSequence().map { it.trim() }.firstOrNull { it.startsWith("topResumedActivity=") }?.let { frontOf(it) }
    }

    private fun frontOf(line: String): Front? {
        val m = record.find(line) ?: return null
        val task = recordTask.find(line, m.range.last)?.groupValues?.get(1)?.toIntOrNull() ?: -1
        return Front(m.groupValues[1], task)
    }
}

/**
 * Whether the library was in front, kept across processes: an update kills it without onStop, so a "true" left here
 * means it was on screen when the update came. And bringing the library back after an update.
 */
object UpdateReturn {
    private const val PREFS = "update-return"

    fun mark(ctx: Context, front: Boolean) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("front", front).apply()

    fun wasFront(ctx: Context): Boolean = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("front", false)

    /** Remembers whether Tandem is the default Home, for [healHome] after the next update. */
    fun markHome(ctx: Context, home: Boolean) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.contains("home") || p.getBoolean("home", false) != home) p.edit().putBoolean("home", home).apply()
    }

    private fun wasHome(ctx: Context): Boolean = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("home", false)

    /** Android's chooser ("Select a Home app"), which a Home intent resolves to when no default Home is set. */
    const val RESOLVER_PKG = "android"

    /**
     * Whether to make Tandem the default Home again after an update: it was ([wasHome]), it isn't now ([homeNow]), and
     * no other app took its place: Home resolves to Android's chooser ([resolvesTo], the package Home resolves to;
     * null when nothing does), or still to Tandem ([self]) with the Home role empty, as Android leaves it when the role
     * alone is dropped. Android sometimes drops the default Home while the Home app's package is replaced; a Home app
     * the user picked meanwhile is never overridden.
     */
    fun shouldReclaimHome(wasHome: Boolean, homeNow: Boolean, resolvesTo: String?, self: String): Boolean =
        wasHome && !homeNow && (resolvesTo == null || resolvesTo == RESOLVER_PKG || resolvesTo == self)

    /**
     * After an update: if Android lost the default Home while Tandem's package was replaced ([shouldReclaimHome]),
     * Tandem is set as the Home again through the shell (`pm set-home-activity`, which sets Android's Home role). Needs
     * Shizuku (or root); without it the chooser shows at the next Home press, as Android left it. Blocking.
     */
    fun healHome(ctx: Context) {
        val now = runCatching { io.github.zahakj.tandem.ui.HomeMode.isDefault(ctx) }.getOrDefault(false)
        val resolves = runCatching {
            ctx.packageManager.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
        }.getOrNull()
        val was = wasHome(ctx)
        if (now) { markHome(ctx, true); return }
        if (!shouldReclaimHome(was, now, resolves, ctx.packageName)) return
        val component = "${ctx.packageName}/${MainActivity::class.java.name}"
        val out = Shell.run("pm", "set-home-activity", component)
        val ok = runCatching { io.github.zahakj.tandem.ui.HomeMode.isDefault(ctx) }.getOrDefault(false)
        android.util.Log.i("Tandem", "After an update: Android had no default Home (it resolved to $resolves); " +
            if (ok) "Tandem is the Home again" else "couldn't set Tandem as the Home again (${out?.trim() ?: "no shell"})")
    }

    /**
     * Whether the library comes back by itself after an update, with no game's session open ([sessionOpen]): when it
     * was in front ([wasFront]), or when Tandem is the default Home ([defaultHome]) and the main display shows another
     * Home app or nothing at all ([frontPkg], when it could be [looked] at, through Shizuku; [homes] are the installed
     * Home apps). While Tandem's package is replaced
     * Android puts the next Home on the main display, on the Thor launcher3's Recents, and leaves it there.
     */
    fun shouldBringBack(
        wasFront: Boolean, sessionOpen: Boolean, defaultHome: Boolean, looked: Boolean, frontPkg: String?, ownPkg: String,
        homes: Set<String>,
    ): Boolean {
        if (sessionOpen || frontPkg == ownPkg) return false
        return wasFront || (defaultHome && looked && (frontPkg == null || frontPkg in homes))
    }

    /** The installed Home apps' packages. */
    fun homes(ctx: Context): Set<String> = runCatching {
        ctx.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)
            .mapNotNull { it.activityInfo?.packageName }.toSet()
    }.getOrDefault(emptySet())

    /**
     * Starts the library again with Android's Home intent on the main display, through Shizuku when it is there: the
     * shell may start it from the background, even with the screen off, and the Home intent lands it in the Home task
     * (an explicit start would make an ordinary task, and the next Home press a second library). The display is named:
     * left to itself Android picks the focused one, which after an update is often the bottom screen, and refuses the
     * library there ("Cannot launch home on display area"). The Home intent names Tandem's package: left open it put
     * up Android's "Select a Home app" whenever the default Home had been lost; when Tandem isn't the Home it is
     * started by name, as an ordinary app ([MainActivity.frontIntent] does the same). Blocking.
     */
    fun bringBack(ctx: Context) {
        if (Shell.waitReady(CompanionRestore.SHIZUKU_WAIT_MS)) {
            val home = runCatching { io.github.zahakj.tandem.ui.HomeMode.isDefault(ctx) }.getOrDefault(false)
            val what = if (home) arrayOf("-a", Intent.ACTION_MAIN, "-c", Intent.CATEGORY_HOME, "-p", ctx.packageName)
            else arrayOf("-n", "${ctx.packageName}/${MainActivity::class.java.name}")
            Shell.run("am", "start", "--display", "0", *what, "-f", "0x10000000")
            return
        }
        val options = android.app.ActivityOptions.makeBasic().setLaunchDisplayId(android.view.Display.DEFAULT_DISPLAY).toBundle()
        runCatching { ctx.startActivity(MainActivity.frontIntent(ctx), options) }
    }
}

/**
 * Tandem was just updated (`adb install -r`, the updater, a store update). The update killed Tandem's process, and with
 * it the companion under a game that may still be playing ([GameCompanion.restore]), or the library, which Android
 * replaced with another Home app on the main display ([UpdateReturn]): bring back whichever was there.
 */
class PackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending = goAsync()
        val app = context.applicationContext
        GameCompanion.restore(context) {
            val playing = Sessions.openKey(app) != null
            Thread({
                try {
                    // The default Home, if Android dropped it while the package was replaced (a game playing or not).
                    if (Shell.waitReady(CompanionRestore.SHIZUKU_WAIT_MS)) UpdateReturn.healHome(app)
                    if (playing) return@Thread
                    val home = runCatching { io.github.zahakj.tandem.ui.HomeMode.isDefault(app) }.getOrDefault(false)
                    val dump = if (Shell.waitReady(CompanionRestore.SHIZUKU_WAIT_MS)) Shell.run("dumpsys", "activity", "activities") else null
                    val front = dump?.let { CompanionRestore.frontPackage(it) }
                    val back = UpdateReturn.shouldBringBack(UpdateReturn.wasFront(app), false, home, dump != null, front, app.packageName, UpdateReturn.homes(app))
                    android.util.Log.i("Tandem", "After an update: ${if (back) "bringing the library back" else "staying out"} (in front: $front, was in front: ${UpdateReturn.wasFront(app)}, default Home: $home)")
                    if (back) UpdateReturn.bringBack(app)
                } finally {
                    runCatching { pending.finish() }
                }
            }, "tandem-update-return").start()
        }
    }
}
