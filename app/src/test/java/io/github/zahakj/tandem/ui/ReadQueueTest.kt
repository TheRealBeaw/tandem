package io.github.zahakj.tandem.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadQueueTest {
    private val batches = mutableListOf<List<String>>()
    private val dones = mutableListOf<() -> Unit>()
    private val q = ReadQueue<String, String> { batch, done -> batches += batch; dones += done }

    @Test fun firstAddStartsAtOnce() {
        q.add("a", "A")
        assertEquals(listOf(listOf("A")), batches)
        assertTrue(q.busy)
    }

    @Test fun addsWhileBusyWaitForOneBatch() {
        q.add("a", "A")
        // A scrape saving pictures faster than a pass reads them: never a second reader.
        repeat(1000) { i -> q.add("k${i % 50}", "v$i") }
        assertEquals(1, batches.size)
        assertEquals(50, q.size)
        dones.last()()
        assertEquals(2, batches.size)
        assertEquals(50, batches.last().size)
        // Each key once, with its latest item.
        assertEquals("v999", batches.last().last())
        assertTrue(q.busy)
        dones.last()()
        assertFalse(q.busy)
        assertEquals(2, batches.size)
    }

    @Test fun doneTwiceStartsNothingExtra() {
        q.add("a", "A")
        val first = dones.last()
        first()
        q.add("b", "B")
        first()
        q.add("c", "C")
        assertEquals(listOf(listOf("A"), listOf("B")), batches)
        assertEquals(1, q.size)
    }

    @Test fun synchronousStartDrainsEverything() {
        val seen = mutableListOf<String>()
        lateinit var sync: ReadQueue<String, String>
        sync = ReadQueue { batch, done -> seen += batch; done() }
        sync.add("a", "A")
        sync.add("b", "B")
        assertEquals(listOf("A", "B"), seen)
        assertFalse(sync.busy)
    }
}
