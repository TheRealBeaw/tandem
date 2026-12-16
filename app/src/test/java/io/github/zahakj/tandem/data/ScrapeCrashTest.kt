package io.github.zahakj.tandem.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

/** Issue #45: the app crashed during scrapes, more so with something else going on. */
class ScrapeCrashTest {
    @Test fun oneBadGameNeverEndsTheRun() = runBlocking(Dispatchers.Default) {
        val games = (1..40).map { "g$it" }
        val done = Collections.synchronizedList(mutableListOf<String>())
        val failed = Collections.synchronizedMap(mutableMapOf<String, Throwable>())
        val after = AtomicInteger()
        eachGame(games, 4, failed = { g, e -> failed[g] = e }, after = { after.incrementAndGet() }) { g ->
            when (g) {
                "g3" -> throw OutOfMemoryError("a 9000 px hero")
                "g7" -> throw IOException("HTTP 502")
                "g11" -> throw SerializationException("odd JSON")
                "g13" -> throw IllegalStateException("source said nonsense")
                "g17" -> throw StackOverflowError()
                else -> done += g
            }
        }
        assertEquals(setOf("g3", "g7", "g11", "g13", "g17"), failed.keys)
        assertEquals(35, done.size)
        assertEquals(40, after.get())
    }

    @Test fun aFailureReportThatFailsIsIgnoredToo() = runBlocking(Dispatchers.Default) {
        val done = AtomicInteger()
        eachGame(listOf(1, 2, 3), 2, failed = { _, _ -> error("logging broke") }) { if (it == 2) error("bad") else done.incrementAndGet() }
        assertEquals(2, done.get())
    }

    @Test fun cancellingStillStopsTheRun() = runBlocking(Dispatchers.Default) {
        val started = AtomicInteger()
        val job = launch {
            eachGame((1..1000).toList(), 4, failed = { _, _ -> }) { started.incrementAndGet(); delay(50) }
        }
        delay(120)
        job.cancel()
        withTimeout(2_000) { job.join() }
        assertTrue("stopped early: ${started.get()}", started.get() < 100)
    }

    @Test fun aGameCancellingItselfIsNotAFailure() = runBlocking(Dispatchers.Default) {
        var failures = 0
        runCatching { eachGame(listOf(1, 2), 1, failed = { _, _ -> failures++ }) { if (it == 1) throw CancellationException("stop") } }
        assertEquals(0, failures)
    }

    @Test fun hugePicturesAreDecodedSmall() {
        // Every picture decodes within the budget, whatever its size, kind or cut.
        val sizes = listOf(16000 to 16000, 12000 to 3000, 3840 to 1240, 8000 to 8000, 30000 to 200, 200 to 30000, 5119 to 5119)
        for ((w, h) in sizes) for (k in MediaKind.entries.filter { it.maxPx > 0 } + listOf<MediaKind?>(null)) {
            val max = k?.maxPx ?: 3840
            val s = Media.sampleFor(w, h, max)
            assertTrue("$w x $h for $k: sample $s", (w.toLong() / s) * (h / s) <= Media.MAX_DECODE_PIXELS)
        }
        // A spine cut from a very wide wraparound: the whole width is decoded.
        val s = Media.sampleFor(400, 6000, 900, wholeW = 20000)
        assertTrue((20000L / s) * (6000 / s) <= Media.MAX_DECODE_PIXELS)
    }

    @Test fun ordinaryPicturesKeepTheirSharpness() {
        // SteamGridDB's 3840 x 1240 hero, a 4K screenshot, a 1080p one: no smaller than they were before.
        assertEquals(1, Media.sampleFor(3840, 1240, MediaKind.Hero.maxPx))
        assertEquals(2, Media.sampleFor(3840, 2160, MediaKind.Gameplay.maxPx))
        assertEquals(1, Media.sampleFor(1920, 1080, MediaKind.Gameplay.maxPx))
        assertEquals(1, Media.sampleFor(2000, 2000, MediaKind.Box.maxPx))
        assertEquals(2, Media.sampleFor(2048, 2048, MediaKind.Box.maxPx))
    }

    @Test fun redoEverythingKeepsWhatTheUserPicked() {
        val mine = GameMeta(
            title = "My Title", description = "mine", box = "/mine/box.png", hero = "/mine/hero.jpg", logo = "/old/logo.png",
            lockedFields = setOf(MetaField.TITLE, MetaField.DESCRIPTION, MediaKind.Box.field, MediaKind.Hero.field),
        )
        val scraped = mapOf(MediaKind.Box to "/new/box.jpg", MediaKind.Hero to "/new/hero.jpg", MediaKind.Logo to "/new/logo.png")
        val d = Details(name = "Their Title", description = "theirs", year = 1999)
        val out = Scraper.apply(mine, scraped, d, MetaType.entries.toSet(), force = true, boxUrl = "https://example.com/box.jpg")
        assertEquals("/mine/box.png", out.box)
        assertEquals("/mine/hero.jpg", out.hero)
        assertEquals("/new/logo.png", out.logo)
        assertEquals("My Title", out.title)
        assertEquals("mine", out.description)
        assertEquals(1999, out.year)
        // And Redo everything doesn't even ask for them.
        val o = ScrapeOptions.from(ScrapeSettings(), ScrapeMode.Refresh, sources = ScrapeSource.entries.toList())
        val (kinds, _) = o.needs(mine) { true }
        assertTrue(MediaKind.Box !in kinds && MediaKind.Hero !in kinds && MediaKind.Logo in kinds)
    }

    @Test fun aTwinNeverOverwritesTheOtherCopysLockedArt() {
        // On the owner's Thor: "Super Mario Galaxy 2.xci" (hero locked) and "Super Mario Galaxy 2.nup" share a file
        // stem; Redo everything for the .nup saved over the .xci's locked hero.
        val dir = java.nio.file.Files.createTempDirectory("tandem-hero").toFile()
        val locked = File(dir, "Super Mario Galaxy 2.png").apply { writeText("mine") }
        val meta = mapOf(
            "switch/Super Mario Galaxy 2.xci" to GameMeta(hero = locked.path, lockedFields = setOf(MediaKind.Hero.field)),
            "switch/Super Mario Galaxy 2.nup" to GameMeta(),
            "switch/Pinned.nup" to GameMeta(topArt = "/x/top.jpg", bottomArt = "/x/bottom.jpg"),
        )
        val forNup = Media.keptByOthers("switch/Super Mario Galaxy 2.nup", meta)
        assertEquals(setOf(locked.path, "/x/top.jpg", "/x/bottom.jpg"), forNup)
        assertEquals("Super Mario Galaxy 2__nup", Media.stemFor(dir, "Super Mario Galaxy 2", "nup", forNup))
        // The game that locked it saves over its own (Find art), and a game alone keeps its plain name.
        val forXci = Media.keptByOthers("switch/Super Mario Galaxy 2.xci", meta)
        assertEquals("Super Mario Galaxy 2", Media.stemFor(dir, "Super Mario Galaxy 2", "xci", forXci))
        assertEquals("Bayonetta", Media.stemFor(dir, "Bayonetta", "nup", forNup))
    }
}
