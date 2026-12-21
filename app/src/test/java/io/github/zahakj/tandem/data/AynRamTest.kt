package io.github.zahakj.tandem.data

import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AynRamTest {
    @get:Rule val temp = TemporaryFolder()

    private fun install(): File = temp.newFolder().also { dir ->
        for (name in listOf("body", "ctl", "tuning")) File(dir, "dropcache_$name.sh").createNewFile()
    }

    @Test fun locatePrefersTheChosenFolderThenTheStockOneElseNothing() {
        val chosen = install()
        val stock = install()
        val empty = temp.newFolder()
        assertEquals(chosen, AynRam.locate(chosen, stock))
        assertEquals(stock, AynRam.locate(empty, stock))
        assertEquals(stock, AynRam.locate(null, stock))
        assertEquals(chosen, AynRam.locate(chosen, File(empty, "AYNRAMSCRIPT")))
        assertNull(AynRam.locate(null, File(empty, "AYNRAMSCRIPT")))
        assertNull(AynRam.locate(File(empty, "gone"), empty))
    }

    @Test fun savePreservesCommentsOtherSettingsAndLineEndings() {
        val dir = install()
        val conf = File(dir, "dropcache.conf")
        val old = "#APPS=a.b\r\n APPS = org.game,x.app  # custom\r\nAUTOSTART=off\r\nNOTIFY=off"
        conf.writeText(old)
        val config = AynRam.load(dir).config
        assertEquals(listOf("org.game", "x.app"), config.apps)
        assertEquals(AynRam.Save.OK, AynRam.save(dir, config, config.apps + "com.frontend"))
        assertEquals(old.replace("x.app", "x.app,com.frontend"), conf.readText())
    }

    @Test fun missingConfigUsesStockDefaultAndDoesNotWriteOnRead() {
        val dir = install()
        val config = AynRam.load(dir).config
        assertEquals(listOf("com.droiddeck.launcher"), config.apps)
        assertFalse(File(dir, "dropcache.conf").exists())
        assertEquals(AynRam.Save.OK, AynRam.save(dir, config, listOf("a.b", "a.b")))
        assertEquals("APPS=a.b\n", File(dir, "dropcache.conf").readText())
    }

    @Test fun staleEditDoesNotOverwriteAChangeByTheScript() {
        val dir = install()
        val config = AynRam.load(dir).config
        val file = File(dir, "dropcache.conf")
        file.writeText("APPS=a.b")
        assertEquals(AynRam.Save.CHANGED, AynRam.save(dir, config, listOf("x.y")))
        assertEquals("APPS=a.b", file.readText())
        assertEquals(4, dir.listFiles()!!.size)
    }

    @Test fun invalidNamesAndEmptyListsAreRejected() {
        val dir = install()
        val config = AynRam.load(dir).config
        for (apps in listOf(emptyList(), listOf("bad.name\nAUTOSTART=on"), listOf("a.b;echo"))) {
            assertEquals(AynRam.Save.FAILED, AynRam.save(dir, config, apps))
        }
        assertFalse(File(dir, "dropcache.conf").exists())
        for (raw in listOf("APPS=x.y\nAPPS=a.b", "APPS=../bad", "APPS=,,")) {
            assertTrue(runCatching { AynRam.parse(raw) }.isFailure)
        }
    }

    @Test fun noWritesOutsideAnInstallation() {
        assertEquals(AynRam.Save.FAILED, AynRam.save(temp.root, AynRam.parse(null), listOf("x.y")))
    }

    @Test fun onlyCurrentHeaderCounts() {
        val header = "AYNRAMSCRIPT\r\n2026-12-20 13:15:13  "
        val report = AynRam.report(header + "stopped\r\nautostart: off\r\nrunning (pid 5), plus")
        assertEquals(AynRam.State.STOPPED, report.state)
        assertEquals(false, report.boot)
        assertEquals("2026-12-20 13:15:13", report.time)
        for (mode in listOf("basic", "plus")) {
            val active = AynRam.report(header + "running (pid 42), $mode. Watching a.b\nautostart: on")
            assertEquals(AynRam.State.RUNNING, active.state)
            assertEquals(mode, active.mode)
            assertEquals(true, active.boot)
        }
        assertEquals(AynRam.State.UNKNOWN, AynRam.report(null).state)
        assertEquals(AynRam.State.UNKNOWN, AynRam.report(header + "start failed\nrunning (pid 5)").state)
    }
}
