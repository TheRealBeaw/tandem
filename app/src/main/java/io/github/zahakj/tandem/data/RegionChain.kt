package io.github.zahakj.tandem.data

/**
 * The regions to take a picture from, best first: the one the player prefers, then the ones [Region.nearby] lists, each
 * once. A picture's rank is its place here, 0 being the region the player asked for. A picture that says nothing about
 * its region has a place of its own when [Region.neutralBefore] asks for one, else it ranks with the World.
 */
class RegionChain private constructor(val steps: List<Region>, neutralBefore: Region?) {
    /** The index in [steps] that the region-less pictures sit just before, or null when they rank with the World. */
    val neutralIndex: Int? = neutralBefore?.let { steps.indexOf(it) }?.takeIf { it >= 0 }

    private val shift: Int get() = if (neutralIndex == null) 0 else 1

    /** The rank of a picture whose region the chain doesn't list: after every listed one. */
    val unlisted: Int get() = steps.size + shift

    /** The rank of a picture that says nothing about its region (a source that has no regions). */
    val neutral: Int get() = neutralIndex ?: rankOf(Region.World)

    val codes: List<String> get() = steps.map { it.code }

    fun rankOf(region: Region): Int {
        val at = steps.indexOf(region)
        return if (at < 0) unlisted else if (neutralIndex != null && at >= neutralIndex) at + 1 else at
    }

    /** A code naming no region at all ("") is a picture that says nothing about its region: [neutral]. */
    fun rankOfCode(code: String): Int =
        if (code.isEmpty()) neutral else Region.entries.firstOrNull { it.code == code }?.let(::rankOf) ?: unlisted

    /** The best rank among the region tags of a release name, e.g. "(USA, Europe)" or "(Milmar)(BR)". */
    fun rankOfTags(tags: List<String>): Int =
        tags.flatMap { tag -> Region.entries.filter { it.named(tag) } }.minOfOrNull(::rankOf) ?: unlisted

    companion object {
        fun of(preferred: Region) = RegionChain((listOf(preferred) + preferred.nearby).distinct(), preferred.neutralBefore)
    }
}
