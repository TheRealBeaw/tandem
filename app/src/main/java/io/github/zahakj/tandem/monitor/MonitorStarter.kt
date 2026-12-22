package io.github.zahakj.tandem.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.util.Log
import io.github.zahakj.tandem.Shell
import rikka.shizuku.ShizukuProvider

/**
 * At boot and after Tandem is updated, in the monitor's own process (the manifest says so; Tandem's process isn't
 * started for it):
 *
 * - AYN's panel, when it was left switched off and Tandem may not keep it so (AynPanel.decide: not Home, the button
 *   not Tandem's, or the player never agreed; an older build switched it off for everyone, issue #73), is switched back
 *   on here, without the monitor's service.
 * - Tandem's panel service starts only when Tandem answers a button (Shortcuts.needsService), so the middle button
 *   works before Tandem is opened. Otherwise nothing runs.
 *
 * Boot: LOCKED_BOOT_COMPLETED comes before the first unlock, when Tandem's files can't be read (the player's choices
 * would read as the defaults); everything waits for BOOT_COMPLETED, which follows the unlock (at once on a handheld
 * without a screen lock).
 */
class MonitorStarter : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_LOCKED_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> Unit
            else -> return
        }
        if (ctx.getSystemService(UserManager::class.java)?.isUserUnlocked == false) return
        val first = MonitorPrefs.load(ctx)
        MonitorService.start(ctx)
        if (MonitorDevice.kind(ctx) != DeviceKind.Thor) return
        if (first.aynChecked && AynPanel.action(ctx, first) != AynAction.Restore) return
        settle(ctx, first.aynChecked)
    }

    /**
     * Off the main thread: when Home couldn't be told for sure yet (just updated, MonitorPrefs.load), it is asked again
     * once things have settled, and the service started then if it turns out to be needed; then AYN's panel is
     * switched back on if it should be, stored and running. Shizuku's binder reaches this process a moment after it
     * starts.
     */
    private fun settle(ctx: Context, checked: Boolean) {
        val app = ctx.applicationContext
        val pending = goAsync()
        Thread({
            try {
                if (!checked) {
                    Thread.sleep(MonitorPrefs.SETTLE_MS + 1_000)
                    MonitorService.start(app)
                }
                val s = MonitorPrefs.load(app)
                if (AynPanel.action(app, s) != AynAction.Restore) return@Thread
                runCatching { ShizukuProvider.requestBinderForNonProviderProcess(app) }
                if (Shell.waitReady(WAIT_MS)) AynPanel.restore(app)
                // No Shizuku yet (it is started by hand after each boot without root): Tandem's process does it once
                // Shizuku's binder reaches it (TandemApplication), or when Tandem is opened (MonitorLink.recheck).
                else Log.w(MonitorPrefs.TAG, "AYN's panel is off but no Shizuku yet: switched back on once it is up")
            } finally {
                pending.finish()
            }
        }, "tandem-ayn-back").start()
    }

    private companion object {
        /** Well inside a background broadcast's time limit. */
        const val WAIT_MS = 20_000L
    }
}
