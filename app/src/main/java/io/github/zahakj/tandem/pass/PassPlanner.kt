package io.github.zahakj.tandem.pass

/**
 * When Tandem Pass does what, kept small for the battery and plain for the tests (PassPlannerTest):
 *
 * - **Rotation.** The beacon token, and the advertisement with it, change every [ROTATE_MS] give or take
 *   [ROTATE_JITTER_MS] (a fixed rhythm would itself be a fingerprint).
 * - **Scanning** runs in short windows ([Duty]): a few seconds every half minute or so while Tandem is in front, much
 *   less while a game plays. Advertising, which costs little, stays on.
 * - **Swaps** are capped at [MAX_PER_HOUR] per rolling hour each way: swaps we start, and swaps others start with us.
 *   A swap is charged once a card has checked out. Attempts that prove nothing (a connection that never brings a good
 *   card, someone reading our nonce and leaving) have their own, separate budget of [MAX_UNPROVEN_PER_HOUR] each way,
 *   so a stranger making them can't use up the swaps of real Tandems, nor make us check signatures without end.
 * - **Who connects.** Both sides usually see each other; the one with the smaller token connects at once, the other
 *   waits [FALLBACK_MS] and connects only if nothing has come of it (the first may not have seen it at all). A token
 *   met once isn't connected to again, and a key swapped with lately isn't swapped with again under its next token.
 *
 * Nothing here is reset when passing pauses (the screen going off, a game): the hour is the hour.
 */
class PassPlanner(
    private val maxPerHour: Int = MAX_PER_HOUR,
    private val maxUnproven: Int = MAX_UNPROVEN_PER_HOUR,
) {
    companion object {
        const val ROTATE_MS = 15L * 60 * 1000
        const val ROTATE_JITTER_MS = 2L * 60 * 1000
        const val MAX_PER_HOUR = 12
        const val MAX_UNPROVEN_PER_HOUR = 24
        const val HOUR_MS = 60L * 60 * 1000
        const val FALLBACK_MS = 40_000L
        /** A token seen is remembered a little longer than it can live. */
        const val TOKEN_MEMORY_MS = ROTATE_MS + ROTATE_JITTER_MS + 5 * 60 * 1000
        /** A failed connection to a token is tried again after this. */
        const val RETRY_MS = 90_000L
        const val MAX_TRIES = 3
        /** Tokens remembered at most: a stranger making up a new token for every advertisement can't grow the list without end. */
        const val MAX_SEEN = 512

        /** When to rotate next, from [now] and a [random] number in 0..1. */
        fun nextRotation(now: Long, random: Double): Long =
            now + ROTATE_MS - ROTATE_JITTER_MS + (random.coerceIn(0.0, 1.0) * 2 * ROTATE_JITTER_MS).toLong()

        /** Unsigned, byte by byte: the side whose token is smaller connects first. */
        fun initiates(mine: ByteArray, theirs: ByteArray): Boolean {
            for (i in 0 until minOf(mine.size, theirs.size)) {
                val a = mine[i].toInt() and 0xff
                val b = theirs[i].toInt() and 0xff
                if (a != b) return a < b
            }
            return mine.size <= theirs.size
        }
    }

    /** How the scanner duty-cycles: [onMs] scanning, then [offMs] resting. */
    enum class Duty(val onMs: Long, val offMs: Long) {
        /** Tandem on screen. */
        Front(8_000, 22_000),
        /** A game in front, with Pass while playing on (the foreground notification shows). */
        Background(6_000, 84_000),
    }

    private class Seen(var firstAt: Long, var lastAt: Long, var tries: Int = 0, var lastTry: Long = 0, var done: Boolean = false)

    private val seen = HashMap<String, Seen>()
    /** Swaps whose card checked out, by who started them. */
    private val swapsOut = ArrayDeque<Long>()
    private val swapsIn = ArrayDeque<Long>()
    /** Attempts that proved nothing (yet): connections we made, nonce reads others made. */
    private val unprovenOut = ArrayDeque<Long>()
    private val unprovenIn = ArrayDeque<Long>()
    /** Keys swapped with lately (hex → when), so their next token isn't swapped with again. */
    private val metKeys = HashMap<String, Long>()

    /** Swaps (either way) in the hour before [now]. */
    fun recent(now: Long): Int { prune(now); return swapsOut.size + swapsIn.size }

    private fun prune(now: Long) {
        for (q in listOf(swapsOut, swapsIn, unprovenOut, unprovenIn)) while (q.isNotEmpty() && now - q.first() >= HOUR_MS) q.removeFirst()
        seen.entries.removeAll { now - it.value.lastAt > TOKEN_MEMORY_MS }
        metKeys.entries.removeAll { now - it.value > TOKEN_MEMORY_MS }
    }

    /** Takes back the latest charge in [q] (an attempt that turned out to be a real swap). */
    private fun refund(q: ArrayDeque<Long>) { if (q.isNotEmpty()) q.removeLast() }

    /**
     * A Tandem was heard with beacon [theirs] (hex; for an advertisement without a token, the address it came from).
     * True when we should connect to it now: not met under this token yet, both of our outgoing budgets have room,
     * our turn (or the other side has had its chance), and not tried too often.
     */
    fun shouldConnect(theirs: String, mine: ByteArray, theirToken: ByteArray?, now: Long): Boolean {
        prune(now)
        if (theirs !in seen && seen.size >= MAX_SEEN) evict()
        val s = seen.getOrPut(theirs) { Seen(now, now) }
        s.lastAt = now
        if (s.done || s.tries >= MAX_TRIES) return false
        if (s.tries > 0 && now - s.lastTry < RETRY_MS) return false
        if (swapsOut.size >= maxPerHour || unprovenOut.size >= maxUnproven) return false
        val first = theirToken == null || initiates(mine, theirToken)
        return first || now - s.firstAt >= FALLBACK_MS
    }

    /**
     * Makes room for one more token: the one heard longest ago among those not met yet (a stranger's made-up tokens
     * are these); only when every one is a token met is the oldest of those forgotten.
     */
    private fun evict() {
        val victim = seen.entries.filter { !it.value.done }.minByOrNull { it.value.lastAt }
            ?: seen.entries.minByOrNull { it.value.lastAt }
        victim?.let { seen.remove(it.key) }
    }

    /** A connection to [theirs] is starting: it counts as unproven until their card checks out ([finished]). */
    fun started(theirs: String, now: Long) {
        prune(now)
        val s = seen.getOrPut(theirs) { Seen(now, now) }
        s.tries++
        s.lastTry = now
        unprovenOut.addLast(now)
    }

    /**
     * The exchange with [theirs] that we started is over, with [key] (hex) the card that checked out, or null when
     * there was none but the token is still done with (the key behind it was blocked, or swapped with lately).
     */
    fun finished(theirs: String, now: Long, key: String? = null) {
        val s = seen.getOrPut(theirs) { Seen(now, now) }
        s.done = true
        s.lastAt = now
        if (key != null) {
            refund(unprovenOut)
            swapsOut.addLast(now)
            metKeys[key] = now
        }
    }

    /** Someone read our nonce: true when there is room for one more unproven answer this hour (it is charged). */
    fun answering(now: Long): Boolean {
        prune(now)
        if (unprovenIn.size >= maxUnproven) return false
        unprovenIn.addLast(now)
        return true
    }

    /** Whether a swap someone else started may go ahead: checked before their card's signature is. */
    fun canAnswer(now: Long): Boolean { prune(now); return swapsIn.size < maxPerHour }

    /** A swap someone else started checked out, with [key] (hex): charged as a swap rather than an unproven answer. */
    fun answered(now: Long, key: String) {
        prune(now)
        refund(unprovenIn)
        swapsIn.addLast(now)
        metKeys[key] = now
    }

    /** True when [key] (hex) swapped with us lately: their next token needn't be connected to. */
    fun metLately(key: String, now: Long): Boolean { prune(now); return key in metKeys }
}
