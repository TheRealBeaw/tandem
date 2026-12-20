package io.github.zahakj.tandem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What reaches a root shell from another app's files is read as plain text, or not taken at all. */
class ShellLineTest {
    @Test fun everyArgumentIsOneQuotedWord() {
        assertEquals("'sh' '/data/x.sh' 'users' 'a b'", shellLine(listOf("sh", "/data/x.sh", "users", "a b")))
    }

    @Test fun aQuoteInsideCantCloseTheWord() {
        // Unescaped, this would end the quote and run /sdcard/x as root.
        assertEquals("""'sh' '0'\'';sh /sdcard/x;'\''0'""", shellLine(listOf("sh", "0';sh /sdcard/x;'0")))
        assertEquals("""'$(id)' '`id`' 'a\'""", shellLine(listOf("$(id)", "`id`", "a\\")))
    }

    @Test fun titleIdsAndUserFoldersAreHexOnly() {
        assertTrue(SaveSync.hex("01006F8002326000", 16))
        assertTrue(SaveSync.hex("0123456789abcdef0123456789ABCDEF", 32))
        assertFalse(SaveSync.hex("';sh /sdcard/x;'", 16))
        assertFalse(SaveSync.hex("../../../../../x", 16))
        assertFalse(SaveSync.hex("01006F800232600", 16))
    }

    @Test fun aDroidDeckSourceIsAPlainWord() {
        assertEquals("steam", DroidDeckLibrary.normalSource(null))
        assertEquals("epic", DroidDeckLibrary.normalSource(" Epic "))
        assertNull(DroidDeckLibrary.normalSource("../../x"))
        assertNull(DroidDeckLibrary.normalSource("a'b"))
        val text = """{"games":[{"appId":5,"gameId":6,"library":"added","source":"../x","name":"Bad"},{"appId":7,"gameId":8,"library":"added","source":"gog","name":"Good"}]}"""
        assertEquals(listOf("gog"), DroidDeckLibrary.parseOrNull(text)?.map { it.source })
    }
}
