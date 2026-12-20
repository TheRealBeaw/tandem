package io.github.zahakj.tandem.data

/** The trace of a release build: writes nothing, so a bug report never carries the titles of the player's games. */
object NoScrapeTrace : ScrapeTrace {
    override fun line(text: String) = Unit
}
