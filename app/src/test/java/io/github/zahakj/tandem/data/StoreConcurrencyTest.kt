package io.github.zahakj.tandem.data

import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Issue #45: a scrape saves what it found while the screens read the library and the user edits games. Nothing may
 * be lost, nothing may throw, and a failed save must never take the app down.
 */
class StoreConcurrencyTest {
    private companion object {
        // Store is one for the whole app (and test run): every test here shares its folder.
        val dir: File = Files.createTempDirectory("tandem-store").toFile().also { Store.initIn(it) }
    }

    init { dir }

    @Test fun scrapeFlushesUserEditsAndReadersAtOnce() {
        val errors = Collections.synchronizedList(mutableListOf<Throwable>())
        val pool = Executors.newFixedThreadPool(8)
        val start = CountDownLatch(1)
        val rounds = 300
        // The scrape's batches: art for many games at once.
        repeat(2) { w ->
            pool.execute {
                start.await()
                runCatching {
                    for (i in 0 until rounds) Store.updateAll((0 until 20).associate { j -> "scrape$w/${i * 20 + j}" to { m: GameMeta -> m.copy(box = "/b/$i/$j.jpg") } })
                }.onFailure { errors += it }
            }
        }
        // The user favouriting and renaming games, one at a time, some the same games the scrape is filling.
        repeat(3) { u ->
            pool.execute {
                start.await()
                runCatching {
                    for (i in 0 until rounds) Store.update("user$u/$i") { it.copy(favorite = true, playCount = it.playCount + 1) }
                    for (i in 0 until rounds) Store.update("scrape0/$i") { it.copy(title = "mine $i", lockedFields = it.lockedFields + MetaField.TITLE) }
                }.onFailure { errors += it }
            }
        }
        // Screens reading and walking the library the whole time.
        repeat(3) {
            pool.execute {
                start.await()
                runCatching {
                    repeat(rounds * 4) {
                        Store.meta.values.count { it.favorite }
                        Store.meta.entries.sumOf { it.value.playCount }
                        Store.get("scrape0/1").box
                    }
                }.onFailure { errors += it }
            }
        }
        start.countDown()
        pool.shutdown()
        assertTrue(pool.awaitTermination(60, TimeUnit.SECONDS))
        assertEquals(emptyList<Throwable>(), errors)

        for (u in 0 until 3) for (i in 0 until rounds) assertEquals(1, Store.get("user$u/$i").playCount)
        for (i in 0 until rounds) {
            val m = Store.get("scrape0/$i")
            assertEquals("mine $i", m.title)
            assertTrue(m.box != null)
        }
        // What reached the disk is whole and readable.
        val file = File(dir, "library.json")
        val deadline = System.currentTimeMillis() + 10_000
        while (System.currentTimeMillis() < deadline) {
            val onDisk = runCatching { Store.json.decodeFromString<Map<String, GameMeta>>(file.readText()) }.getOrNull()
            if (onDisk != null && onDisk.size == Store.meta.size) return
            Thread.sleep(50)
        }
        error("library.json never caught up")
    }

    @Test fun aSaveThatFailsNeverCrashes() {
        val crashed = Collections.synchronizedList(mutableListOf<Throwable>())
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> crashed += e }
        try {
            // A full card, or anything else the write trips on: here the temporary file's place is a folder.
            File(dir, "library.json.tmp").mkdirs()
            File(dir, "library.json.tmp/x").writeText("x")
            repeat(5) { Store.update("full/$it") { m -> m.copy(favorite = true) }; Thread.sleep(30) }
            Thread.sleep(300)
            assertEquals(emptyList<Throwable>(), crashed)
            assertTrue(Store.get("full/4").favorite)
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(before)
            File(dir, "library.json.tmp").deleteRecursively()
        }
    }
}
