package io.github.zahakj.tandem.data

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Modifier

/**
 * The settings read field by field (LiveSettings.kt): every field is there, reads what is stored, and a reader hears
 * only of the fields it read, so a layout tried on (one field of the look) leaves the rest of the screen alone.
 */
class LiveSettingsTest {
    // Only settings shown, never saved (previewSettings): no files, so Store is left to the tests that give it a folder
    // (it takes the first one it is given for the whole run).

    /** The stored fields of [stored] that [live] has no property for. */
    private fun missing(stored: Class<*>, live: Class<*>): List<String> {
        val getters = live.methods.map { it.name }.toSet()
        return stored.declaredFields
            .filter { !Modifier.isStatic(it.modifiers) }
            .map { it.name }
            .filter { n -> "get" + n.replaceFirstChar(Char::uppercaseChar) !in getters && n !in getters }
    }

    @Test fun everyFieldIsThere() {
        assertEquals(emptyList<String>(), missing(Settings::class.java, LiveSettings::class.java))
        assertEquals(emptyList<String>(), missing(Look::class.java, LiveLook::class.java))
    }

    @Test fun readsWhatIsStored() {
        val before = Store.allSettings
        try {
            Store.previewSettings { it.copy(reduceMotion = true, look = it.look.copy(homeLayout = "console", wallDim = 0.5f, gameViews = mapOf("console" to "grid"))) }
            assertTrue(Store.settings.reduceMotion)
            assertEquals("console", Store.settings.look.homeLayout)
            assertEquals(0.5f, Store.settings.look.wallDim)
            assertEquals("grid", Store.settings.look.openView)
        } finally {
            Store.previewSettings { before }
        }
    }

    @Test fun aReaderHearsOnlyOfWhatItRead() {
        val before = Store.allSettings
        val observer = SnapshotStateObserver { it() }
        observer.start()
        var themeReader = 0
        var layoutReader = 0
        try {
            observer.observeReads("theme", { themeReader++ }) { Store.settings.look.theme; Store.settings.reduceMotion }
            observer.observeReads("layout", { layoutReader++ }) { Store.settings.look.homeLayout }
            Store.previewSettings { it.copy(look = it.look.copy(homeLayout = if (it.look.homeLayout == "grid") "console" else "grid")) }
            Snapshot.sendApplyNotifications()
            assertEquals(0, themeReader)
            assertEquals(1, layoutReader)
            Store.previewSettings { it.copy(look = it.look.copy(theme = "paper")) }
            Snapshot.sendApplyNotifications()
            assertEquals(1, themeReader)
        } finally {
            observer.stop()
            Store.previewSettings { before }
        }
    }
}
