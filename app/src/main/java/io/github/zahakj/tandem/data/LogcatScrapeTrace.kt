package io.github.zahakj.tandem.data

import android.util.Log

/** The trace of a debug build: Tandem's log, read with `adb logcat -s Tandem:I`. */
object LogcatScrapeTrace : ScrapeTrace {
    override fun line(text: String) { Log.i("Tandem", "scrape: $text") }
}
