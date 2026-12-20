package io.github.zahakj.tandem.data

/**
 * Orders items by criteria, the first criterion deciding and each later one breaking the ties the ones before it left;
 * a criterion gives an item a number, and a lower number is better. Items that tie on every criterion keep the order
 * they came in. What a criterion means (a region's place in a chain, a language's, a size) is the caller's to say.
 */
class Ranking<T>(private vararg val criteria: (T) -> Int) {
    private val comparator = Comparator<T> { a, b ->
        criteria.asSequence().map { it(a).compareTo(it(b)) }.firstOrNull { it != 0 } ?: 0
    }

    fun order(items: List<T>): List<T> = items.sortedWith(comparator)

    /** The first of the best items, or null for none. */
    fun best(items: List<T>): T? = items.minWithOrNull(comparator)

    companion object {
        /** A criterion that puts an item at the place its key has in [order]; a key not in it comes after all that are. */
        fun <T, K> positionIn(order: List<K>, keyOf: (T) -> K): (T) -> Int =
            { item -> order.indexOf(keyOf(item)).let { if (it < 0) order.size else it } }
    }
}
