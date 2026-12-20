package io.github.zahakj.tandem.data

import java.io.File

/**
 * Finds one kind of picture for a game across the sources, in their order. A picture from the region the player asked
 * for ([RankedUrl.rank] 0) is taken as it is found, and the sources after it are not asked. Otherwise every source is
 * asked and the picture closest to that region wins, the earlier source on a tie, so a source that has the region
 * beats one that doesn't whatever their order. A source put first because it covers this kind best ([preferred])
 * keeps that place: its picture is taken as it is found too, whatever its region.
 */
internal class ArtSearch(
    private val sources: List<ScrapeSource>,
    private val offer: suspend (ScrapeSource) -> List<RankedUrl>,
    private val fetch: suspend (ScrapeSource, RankedUrl) -> File?,
    private val trace: ScrapeTrace = NoScrapeTrace,
    /** What is being searched, for the trace ("Box \"Game\""). */
    private val label: String = "",
    /** The source asked first because it covers this kind best ([RunSources.promoted]), or null. */
    private val preferred: ScrapeSource? = null,
) {
    class Found(val source: ScrapeSource, val art: RankedUrl, val file: File)

    /** True once any source listed a picture, saved or not. */
    var offered = false
        private set

    suspend fun run(): Found? {
        val tried = HashSet<String>()
        val listed = ArrayList<Pair<ScrapeSource, RankedUrl>>()
        suspend fun save(s: ScrapeSource, art: RankedUrl): Found? {
            if (!tried.add(art.url)) return null
            val file = fetch(s, art)
            if (file == null) trace.line("$label: ${s.name} ${describe(art)} did not download")
            return file?.let { Found(s, art, it) }
        }
        for (s in sources) {
            val arts = offer(s).take(PER_SOURCE)
            if (arts.isNotEmpty()) offered = true
            trace.line("$label: asked ${s.name}, " + if (arts.isEmpty()) "it offered nothing" else "it offered ${arts.joinToString { describe(it) }}")
            listed += arts.map { s to it }
            arts.filter { it.rank == 0 || s == preferred }.firstNotNullOfOrNull { save(s, it) }?.let {
                trace.line("$label: chose ${s.name} ${describe(it.art)}: ${if (it.art.rank == 0) "the asked region" else "the source preferred for this kind"}, the sources after it are not asked")
                return it
            }
        }
        val found = Ranking<Pair<ScrapeSource, RankedUrl>>({ it.second.rank }, { it.second.languageRank }).order(listed).firstNotNullOfOrNull { (s, art) -> save(s, art) }
        trace.line(
            if (found == null) "$label: nothing saved" else {
                val others = listed.filter { it.first != found.source && it.second.rank > found.art.rank }
                "$label: chose ${found.source.name} ${describe(found.art)}: no source had the asked region, the closest" +
                    if (others.isEmpty()) "" else ", ahead of " + others.joinToString { "${it.first.name} ${describe(it.second)}" }
            },
        )
        return found
    }

    private fun describe(art: RankedUrl): String = "${art.region.ifEmpty { "no region" }}(${art.rank}) ${TraceUrl.of(art.url)}"

    private companion object {
        /** A source's first two pictures are tried, as before. */
        const val PER_SOURCE = 2
    }
}
