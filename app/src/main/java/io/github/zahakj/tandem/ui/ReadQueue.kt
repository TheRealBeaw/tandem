package io.github.zahakj.tandem.ui

/**
 * Work waiting to be read in the background, one batch at a time. [add] while a batch is out only queues it (the
 * same [K] twice keeps the latest); when the batch is [start]ed's `done`, the next starts with everything that came
 * in meanwhile. However often it is asked, at most one batch runs and the waiting list holds each key once.
 *
 * Not thread-safe: [add] and `done` run on one thread (CoverArts: the main thread).
 */
internal class ReadQueue<K, T>(private val start: (batch: List<T>, done: () -> Unit) -> Unit) {
    private val waiting = LinkedHashMap<K, T>()
    private var running = false

    /** Items waiting for the next batch. */
    val size: Int get() = waiting.size

    /** True while a batch is being read. */
    val busy: Boolean get() = running

    fun add(key: K, item: T) {
        waiting.remove(key)
        waiting[key] = item
        pump()
    }

    private fun pump() {
        if (running || waiting.isEmpty()) return
        running = true
        val batch = waiting.values.toList()
        waiting.clear()
        var finished = false
        start(batch) {
            if (!finished) {
                finished = true
                running = false
                pump()
            }
        }
    }
}
