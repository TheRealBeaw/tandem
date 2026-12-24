package io.github.zahakj.tandem.data

/** Retroid owns the root picker. Selecting a mode in Tandem never executes a script. */
internal object AynRamControl {
    enum class Action(val file: String) {
        BASIC("dropcache_run_basic.sh"), PLUS("dropcache_run_plus.sh"), STOP("dropcache_stop.sh")
    }

    fun confirmed(action: Action, report: AynRam.Report, requestedAt: Long): Boolean {
        if (report.modified <= requestedAt) return false
        return when (action) {
            Action.STOP -> report.state == AynRam.State.STOPPED
            else -> report.state == AynRam.State.RUNNING && report.mode == action.name.lowercase()
        }
    }
}
