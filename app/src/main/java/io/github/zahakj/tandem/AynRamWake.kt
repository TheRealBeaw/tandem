package io.github.zahakj.tandem

import android.content.Context
import io.github.zahakj.tandem.data.HomeSettings
import io.github.zahakj.tandem.data.HomeStore
import java.io.File
import java.io.IOException

/** A successful launch can wake the matching external watcher. It owns the watchlist and thresholds.
 * The launcher is already on an IO thread. Never wait for a listener or send game metadata. */
internal enum class AynRamWake(val marker: String?) {
    OFF(null), BASIC(".aynram-wake"), PLUS(".aynram-wake-plus");

    companion object {
        fun selected(settings: HomeSettings): AynRamWake = when {
            settings.wakeAynRamBasic == settings.wakeAynRamPlus -> OFF
            settings.wakeAynRamBasic -> BASIC
            else -> PLUS
        }

        fun onLaunch(ctx: Context) {
            val mode = selected(HomeStore.settings)
            if (mode != OFF) mode.signal(ctx.filesDir)
        }
    }

    fun applyTo(settings: HomeSettings) = settings.copy(wakeAynRamBasic = this == BASIC, wakeAynRamPlus = this == PLUS)

    // IN_CLOSE_WRITE fires even if the file already exists. No permissions or root needed by Tandem.
    fun signal(dir: File) {
        val name = marker ?: return
        try {
            File(dir, name).outputStream().close()
        } catch (_: IOException) {
            // Storage unavailable. The watcher still has its usual idle check.
        } catch (_: SecurityException) {
            // A blocked marker must never turn an already launched game into a failed launch.
        }
    }
}
