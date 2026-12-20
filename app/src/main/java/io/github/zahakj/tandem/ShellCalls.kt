package io.github.zahakj.tandem

import android.content.ClipData
import android.util.Log

/**
 * Calls to Android's services that only the shell may make, and that Android hides from apps altogether (reflection
 * can't reach IActivityTaskManager from an app on Android 13): made by a tiny program from Tandem's own APK that the
 * shell runs ([ShellTool]), through Shizuku, else root. Each returns false when it couldn't, and the caller falls back.
 * Blocking (a short program start, a few hundred milliseconds): call off the main thread.
 */
object ShellCalls {
    const val SHELL = "com.android.shell"

    /** SystemUI leaves its clipboard popup out for a clip the shell put there with this extra (Android 13). */
    const val SUPPRESS_CLIPBOARD_OVERLAY = "com.android.systemui.SUPPRESS_CLIPBOARD_OVERLAY"

    private fun tool(vararg args: String): Boolean {
        val apk = runCatching { Tx.context.applicationInfo.sourceDir }.getOrNull() ?: return false
        val line = "CLASSPATH='$apk' app_process / ${ShellTool::class.java.name} " + args.joinToString(" ") { "'" + it.replace("'", "") + "'" }
        val out = Shell.run("sh", "-c", line) ?: rootRun(line) ?: return false
        if (!out.trim().endsWith("ok")) Log.i("Tandem", "Shell tool ${args.firstOrNull()}: ${out.trim().takeLast(200)}")
        return out.trim().endsWith("ok")
    }

    private fun rootRun(line: String): String? = runCatching {
        if (!io.github.zahakj.tandem.monitor.RootShell.worthTrying()) return null
        val p = ProcessBuilder("su", "-c", line).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        out
    }.getOrNull()

    /**
     * Makes [taskId]'s screen the one keys go to, and that task the focused one on it (as a touch there would, without
     * touching anything): the game's, to give it the controller back; the companion's, for its window.
     */
    fun focusTask(taskId: Int): Boolean = taskId >= 0 && tool("focus", taskId.toString())

    /** Removes these tasks (the closed game's, so Recents and Android's task list don't keep it). */
    fun removeTasks(ids: Collection<Int>): Boolean = ids.isNotEmpty() && tool("remove", *ids.map { it.toString() }.toTypedArray())

    /**
     * Puts [clip]'s first item on the clipboard as the shell, marked so SystemUI shows no popup for it (its clipboard
     * popup lands on the top screen, over the game). Its URI must already be granted to the shell.
     */
    fun setClipQuietly(clip: ClipData): Boolean {
        val uri = clip.getItemAt(0)?.uri ?: return false
        val mime = clip.description.getMimeType(0) ?: "image/png"
        return tool("clip", clip.description.label?.toString() ?: "Screenshot", uri.toString(), mime)
    }
}

/**
 * [args] as one line for `sh -c` or `su -c`: each in single quotes, a quote inside written as `'\''`, so the shell
 * reads every argument as plain text whatever it holds (a title id or a folder name from another app's files).
 */
internal fun shellLine(args: List<String>): String = args.joinToString(" ") { "'" + it.replace("'", "'\\''") + "'" }
