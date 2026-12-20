package io.github.zahakj.tandem

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Parcelable
import java.security.MessageDigest

/**
 * What a player may make Tandem do. Players can come from files anyone with storage access can write: Cocoon and
 * Daijisho platform files in `ROMs/platforms/` (CocoonPlatforms.kt) and the user's own `ROMs/tandem/platforms.json`
 * (Platforms.kt). Tandem starts them with its own rights, so:
 *
 * - only `Intent.FLAG_ACTIVITY_*` flags are taken from them ([ACTIVITY_FLAGS]): never a URI grant, a persistable or
 *   prefix grant, or anything else;
 * - no player may start Tandem itself, or be handed one of Tandem's own content links (its FileProviders) or a
 *   `tandem://` link ([refusal]);
 * - a player from such a file may be handed only the game's own link as content, the one Tandem made for it, since
 *   Tandem lets the player read (and write) what it is handed;
 * - one Tandem hasn't started before is started only after the user says yes, once ([PlayerTrust]).
 */
object LaunchGuard {
    /** Every Intent.FLAG_ACTIVITY_* flag; the low bits (URI grants, persistable and prefix grants, debug logging) are not. */
    const val ACTIVITY_FLAGS: Int =
        Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_MULTIPLE_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_FORWARD_RESULT or
            Intent.FLAG_ACTIVITY_PREVIOUS_IS_TOP or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT or
            Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY or Intent.FLAG_ACTIVITY_NEW_DOCUMENT or
            Intent.FLAG_ACTIVITY_NO_USER_ACTION or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION or
            Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_TASK_ON_HOME or Intent.FLAG_ACTIVITY_RETAIN_IN_RECENTS or
            Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MATCH_EXTERNAL or
            Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER or Intent.FLAG_ACTIVITY_REQUIRE_DEFAULT

    /** [flags] with only the activity flags left. */
    fun activityFlags(flags: Int): Int = flags and ACTIVITY_FLAGS

    /** A player from a file in ROMs/, or a game's own launch line (CustomLaunch.kt), rather than one Tandem ships. */
    fun fromFile(spec: LaunchSpec): Boolean =
        spec.origin == CocoonPlatforms.ORIGIN || spec.origin == PlayerChoices.YOURS || spec.origin == CustomLaunch.ORIGIN

    /**
     * Why [target] (a package, null when Android picks the app) may not be started with links [uris] (the data, the
     * clip and every link or content-looking text in the extras), or null when it may. [own] is Tandem's package,
     * [shared] the game's link Tandem made, [fromFile] whether the player came from a file in ROMs/.
     */
    fun refusal(target: String?, uris: List<String>, own: String, shared: String, fromFile: Boolean): String? {
        if (target == own) return "a player can't start Tandem itself"
        for (u in uris) {
            val scheme = u.substringBefore(':', "").lowercase()
            if (scheme == "tandem") return "a player can't be handed a tandem:// link"
            if (scheme != "content") continue
            val authority = u.removePrefix(u.substringBefore(':') + ":").removePrefix("//").substringBefore('/').substringAfter('@').substringBefore(':').lowercase()
            if (authority == own || authority.startsWith("$own.")) return "a player can't be handed Tandem's own files"
            if (fromFile && u != shared) return "a player from a platform file can only be handed the game itself"
        }
        return null
    }

    /** [refusal] for a built [intent]. */
    fun refusal(ctx: Context, spec: LaunchSpec, intent: Intent, shared: Uri): String? {
        // An intent that names no app (a custom launch's "-a … -d …") goes where Android sends it: never to Tandem.
        val target = intent.component?.packageName ?: intent.`package` ?: if (fromFile(spec)) {
            runCatching { ctx.packageManager.resolveActivity(intent, 0)?.activityInfo?.packageName }.getOrNull()
        } else null
        return refusal(target, linksIn(intent), ctx.packageName, shared.toString(), fromFile(spec))
    }

    /** The data, the clip's links, and every link or link-looking text in the extras. */
    private fun linksIn(intent: Intent): List<String> {
        val out = ArrayList<String>()
        intent.data?.let { out += it.toString() }
        intent.clipData?.let { c -> for (i in 0 until c.itemCount) c.getItemAt(i).uri?.let { out += it.toString() } }
        val extras = intent.extras ?: return out
        fun add(v: Any?) {
            when (v) {
                is Uri -> out += v.toString()
                is String -> if (v.contains(':')) out += v.trim()
                is Array<*> -> v.forEach(::add)
                is Iterable<*> -> v.forEach(::add)
                is Parcelable -> {}
            }
        }
        @Suppress("DEPRECATION")
        for (k in extras.keySet()) add(extras.get(k))
        return out
    }
}

/**
 * The players from files in ROMs/ the user has said yes to ([LaunchGuard.fromFile]). A player is known by its
 * component and how it is started (action, data, type, categories, flags, how the game is handed, extras), so a file
 * changed to start the same app differently asks again. Kept in Tandem's private preferences.
 */
object PlayerTrust {
    private const val PREFS = "player-trust"

    /** What the user says yes to: the component and a digest of how it is started. */
    fun id(spec: LaunchSpec): String {
        val shape = buildString {
            append(spec.component).append('\n').append(spec.action).append('\n').append(spec.data).append('\n').append(spec.type)
            append('\n').append(spec.categories.joinToString(",")).append('\n').append(LaunchGuard.activityFlags(spec.flags)).append('\n').append(spec.game)
            spec.extras.toSortedMap().forEach { (k, e) -> append('\n').append(k).append('=').append(e.type).append(':').append(e.values.joinToString("\u0000")).append(e.optional) }
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(shape.toByteArray()).joinToString("") { "%02x".format(it) }
        return "${spec.component}#${digest.take(32)}"
    }

    /** [spec] comes from a file in ROMs/ and the user hasn't said yes to it. */
    fun needsAsk(ctx: Context, spec: LaunchSpec): Boolean =
        LaunchGuard.fromFile(spec) && !ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(id(spec), false)

    fun allow(ctx: Context, spec: LaunchSpec) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(id(spec), true).apply()
    }
}
