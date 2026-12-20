package io.github.zahakj.tandem.data

/**
 * How an address is written in a trace. ScreenScraper's picture addresses end in the developer's and the player's
 * passwords (`?devid=...&devpassword=...`), so only the domain and the path are kept.
 */
object TraceUrl {
    fun of(url: String): String = url.substringBefore('?').substringBefore('#').substringAfter("://")
}
