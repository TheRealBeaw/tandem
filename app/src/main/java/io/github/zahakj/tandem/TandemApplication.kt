package io.github.zahakj.tandem

import android.app.Application

/**
 * Tandem's process. Only what every part of it needs before anything shows: the language (Tx.kt) and the calendar
 * (Dates.kt), so a service, a receiver or the screensaver started on its own speaks it too. Everything else stays
 * in the activities. Tandem Monitor's own process (`:monitor`, monitor/MonitorService.kt) starts here too and needs
 * no more than that; Tandem's own process also links to it (MonitorLink).
 */
class TandemApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Lang.init(this)
        Dates.init(this)
        io.github.zahakj.tandem.data.SecretSeal.init(this)
        val main = getProcessName() == packageName
        // Shizuku's binder reaches the process holding its provider (this one); with this, that process passes it on
        // to `:monitor` as soon as it has it (ShizukuPeers covers the other way round).
        runCatching { rikka.shizuku.ShizukuProvider.enableMultiProcessSupport(main) }
        if (main) io.github.zahakj.tandem.monitor.MonitorLink.init(this)
        if (main) SelfCompile.schedule(this)
    }
}
