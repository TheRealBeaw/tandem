package io.github.zahakj.tandem

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A game's own am start line (CustomLaunch.kt, issue 64): read safely, never run, and held to LaunchGuard's rules. */
class CustomLaunchTest {
    private val own = "io.github.zahakj.tandem"

    private fun ok(line: String): LaunchSpec = (CustomLaunch.parse(line, own) as CustomLaunch.Parsed.Ok).spec
    private fun bad(line: String): CustomLaunch.Parsed.Bad = CustomLaunch.parse(line, own) as CustomLaunch.Parsed.Bad

    @Test fun aPegasusStyleLineReads() {
        val s = ok(
            """am start -n org.azahar_emu.azahar/org.citra.citra_emu.activities.EmulationActivity -a android.intent.action.VIEW """ +
                """-d "{file.uri}" --es "title id" "00040000001B5000" --ez fullscreen true --ei slot 2 --activity-clear-task""",
        )
        assertEquals("org.azahar_emu.azahar/org.citra.citra_emu.activities.EmulationActivity", s.component)
        assertEquals("android.intent.action.VIEW", s.action)
        assertEquals("{file.uri}", s.data)
        assertEquals(listOf("00040000001B5000"), s.extras["title id"]?.values)
        assertEquals("bool", s.extras["fullscreen"]?.type)
        assertEquals(listOf("true"), s.extras["fullscreen"]?.values)
        assertEquals("int", s.extras["slot"]?.type)
        assertEquals(Intent.FLAG_ACTIVITY_CLEAR_TASK, s.flags)
        assertEquals(CustomLaunch.ORIGIN, s.origin)
        assertEquals("none", s.game)
    }

    @Test fun whatAPastedLineStartsWithIsDropped() {
        for (line in listOf("adb shell am start -W -n com.emu/.Main", "am start-activity --user 0 -n com.emu/.Main", "-n com.emu/.Main", "cmd activity start-activity -S -n com.emu/.Main")) {
            assertEquals(line, "com.emu/com.emu.Main", ok(line).component)
        }
    }

    @Test fun noComponentNeedsAnActionAndData() {
        val s = ok("-a android.intent.action.VIEW -d https://example.com/play")
        assertEquals(LaunchSpec.ANY_APP, s.component)
        assertEquals(CustomLaunch.Why.NoTarget, bad("-a android.intent.action.MAIN").why)
        assertEquals(CustomLaunch.Why.NoTarget, bad("-n com.emu").why)
        assertEquals(CustomLaunch.Why.NoTarget, bad("-n com.emu/").why)
    }

    @Test fun nothingShellGetsThrough() {
        assertEquals(CustomLaunch.Why.Shell, bad("am start -n com.emu/.Main ; rm -rf /sdcard").why)
        assertEquals(CustomLaunch.Why.Shell, bad("am start -n com.emu/.Main && reboot").why)
        assertEquals(CustomLaunch.Why.Shell, bad("am start -n com.emu/.Main | sh").why)
        assertEquals(CustomLaunch.Why.Shell, bad("am start -n com.emu/.Main -d `id`").why)
        assertEquals(CustomLaunch.Why.Shell, bad("am start -n com.emu/.Main -d \$(id)").why)
        // Unknown words are refused rather than skipped, so what is saved is what starts.
        val unknown = bad("am start -n com.emu/.Main --receiver-foreground")
        assertEquals(CustomLaunch.Why.Unknown, unknown.why)
        assertEquals("--receiver-foreground", unknown.word)
        assertEquals(CustomLaunch.Why.Unknown, bad("am start -n com.emu/.Main -d").why)
        assertEquals(CustomLaunch.Why.Unknown, bad("sh -c 'am start -n com.emu/.Main'").why)
        assertEquals(CustomLaunch.Why.Empty, bad("   ").why)
        assertEquals(CustomLaunch.Why.TooLong, bad("-n com.emu/.Main --es k " + "x".repeat(5000)).why)
    }

    @Test fun neverTandemItself() {
        assertEquals(CustomLaunch.Why.Tandem, bad("-n $own/.MainActivity").why)
        // Whatever the line, the guard still refuses Tandem, its files and tandem:// links at launch.
        assertNotNull(LaunchGuard.refusal(own, emptyList(), own, "", fromFile = true))
        assertNotNull(LaunchGuard.refusal("com.emu", listOf("content://$own.shots/x"), own, "", fromFile = true))
        assertNotNull(LaunchGuard.refusal(null, listOf("tandem://look?url=x"), own, "", fromFile = true))
    }

    @Test fun onlyActivityFlagsAndAskedFirst() {
        val grants = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
        val s = ok("-n com.emu/.Main -f 0x${Integer.toHexString(Intent.FLAG_ACTIVITY_NO_HISTORY or grants)}")
        assertEquals(Intent.FLAG_ACTIVITY_NO_HISTORY, s.flags)
        // Counted as from a file: only the game's own link as content, and asked about once.
        assertTrue(LaunchGuard.fromFile(s))
        val shared = "content://com.android.externalstorage.documents/document/primary%3AROMs%2Fn3ds%2FGame.launch"
        assertNull(LaunchGuard.refusal("com.emu", listOf(shared), own, shared, LaunchGuard.fromFile(s)))
        assertNotNull(LaunchGuard.refusal("com.emu", listOf("content://com.android.externalstorage.documents/document/primary%3ADCIM"), own, shared, LaunchGuard.fromFile(s)))
        // A changed line is a new player, asked about again.
        assertTrue(PlayerTrust.id(s) != PlayerTrust.id(ok("-n com.emu/.Main -d {file.uri}")))
    }

    @Test fun fileNamesAreSafe() {
        assertEquals("Pokemon Y.launch", CustomLaunch.fileName("  Pokemon   Y "))
        assertEquals("a b.launch", CustomLaunch.fileName("../a/b"))
        assertEquals("x.launch", CustomLaunch.fileName("...x"))
        assertNull(CustomLaunch.fileName(" / "))
        assertEquals(80 + ".launch".length, CustomLaunch.fileName("y".repeat(200))!!.length)
    }
}
