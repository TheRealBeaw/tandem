package io.github.zahakj.tandem.data

/**
 * A picture's address, how close its region is to the one asked for ([RegionChain.rankOf]) and how well its language
 * fits ([ScrapeLanguages.rankOf]); lower is better. [region] is the source's own name for the region, only to be
 * shown in a [ScrapeTrace].
 */
data class RankedUrl(val url: String, val rank: Int, val region: String = "", val languageRank: Int = 0)
