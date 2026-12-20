package io.github.zahakj.tandem.data

/** Where a scrape writes why it chose what it chose, one line at a time. See [LogcatScrapeTrace]. */
fun interface ScrapeTrace {
    fun line(text: String)
}
