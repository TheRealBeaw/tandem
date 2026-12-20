package io.github.zahakj.tandem

import io.github.zahakj.tandem.AynRamPrepare.Result
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AynRamPrepareTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun onlyTheWatchlistIsImported() {
        assertEquals("dev.nxnative.android.peanuts", AynRamPrepare.apps("# APPS=com.example.other"))
        assertEquals("app.one,app.two", AynRamPrepare.apps("AUTOSTART=on\nAPPS = app.one, app.two,app.one # note"))
        for (invalid in listOf("APPS=", "APPS=bad name", "APPS=a.b;echo", "APPS=a.b\nAPPS=c.d")) {
            assertNull(AynRamPrepare.apps(invalid))
        }
    }

    @Test fun rejectsUnknownFilesBeforeWriting() {
        val source = temp.newFolder()
        val downloads = temp.newFolder()
        val body = File(source, "dropcache_body.sh")
        body.writeText("unknown")
        assertEquals(Result.UNSUPPORTED, AynRamPrepare.prepare(source, downloads, "app.test", ""))
        assertEquals("unknown", body.readText())
        assertTrue(downloads.listFiles()!!.isEmpty())
    }

    @Test fun repeatPreparationNeverOverwritesChanges() {
        val dest = File(temp.root, AynRamPrepare.OUTPUT)
        val files = mapOf("runtime/test" to byteArrayOf(1), "Basic.sh" to byteArrayOf(2))
        assertEquals(Result.READY, AynRamPrepare.publish(dest, files))
        assertEquals(Result.ALREADY_READY, AynRamPrepare.publish(dest, files))
        val changed = File(dest, "Basic.sh")
        changed.writeText("mine")
        assertEquals(Result.CONFLICT, AynRamPrepare.publish(dest, files))
        assertEquals("mine", changed.readText())
        assertEquals(listOf(dest), temp.root.listFiles()!!.toList())
    }
}
