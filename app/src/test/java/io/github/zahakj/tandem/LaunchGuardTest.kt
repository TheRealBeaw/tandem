package io.github.zahakj.tandem

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Players from platform files in ROMs/ (LaunchGuard.kt): any app with storage access can write those files, and
 * Tandem starts what they say with its own rights.
 */
class LaunchGuardTest {
    private val own = "io.github.zahakj.tandem"
    private val shared = "content://com.android.externalstorage.documents/tree/primary%3AROMs/document/primary%3AROMs%2Fgba%2FGame.gba"

    @Test fun onlyActivityFlagsComeFromAPlatformFile() {
        val grants = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
            Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION
        val spec = CocoonPlatforms.parseAmStart("Evil", "-n com.evil/.Main -f 0x${Integer.toHexString(Intent.FLAG_ACTIVITY_NEW_TASK or grants)} --activity-clear-top")!!
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP, spec.flags)
        assertEquals(0, LaunchGuard.activityFlags(grants or Intent.FLAG_DEBUG_LOG_RESOLUTION or Intent.FLAG_INCLUDE_STOPPED_PACKAGES))
        assertEquals(Intent.FLAG_ACTIVITY_CLEAR_TASK, LaunchGuard.activityFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    @Test fun neverTandemItselfOrItsOwnFiles() {
        assertNotNull(LaunchGuard.refusal(own, listOf(shared), own, shared, fromFile = false))
        assertNotNull(LaunchGuard.refusal("com.evil", listOf("content://$own.shots/shots/latest.png"), own, shared, fromFile = false))
        assertNotNull(LaunchGuard.refusal("com.evil", listOf("CONTENT://IO.GITHUB.ZAHAKJ.TANDEM.SHOTS/x"), own, shared, fromFile = false))
        assertNotNull(LaunchGuard.refusal("com.evil", listOf("content://user@$own.shizuku:1/x"), own, shared, fromFile = false))
        assertNotNull(LaunchGuard.refusal("com.evil", listOf("tandem://look?url=https://example.com/a.tandem"), own, shared, fromFile = false))
        // Built-in players: the game's link, other apps' content and plain paths are fine.
        assertNull(LaunchGuard.refusal("com.retroarch.aarch64", listOf(shared, "/storage/emulated/0/ROMs/gba/Game.gba", "content://media/external/x"), own, shared, fromFile = false))
        assertNull(LaunchGuard.refusal(null, listOf(shared), own, shared, fromFile = false))
    }

    @Test fun aPlayerFromAFileIsHandedOnlyTheGame() {
        assertNull(LaunchGuard.refusal("com.emu", listOf(shared, "file:///storage/emulated/0/ROMs/gba/Game.gba"), own, shared, fromFile = true))
        assertNotNull(LaunchGuard.refusal("com.emu", listOf("content://com.android.externalstorage.documents/tree/primary%3A/document/primary%3ADCIM"), own, shared, fromFile = true))
    }

    @Test fun aChangedPlayerIsAskedAboutAgain() {
        val a = CocoonPlatforms.parseAmStart("Emu", "-n com.emu/.Main -a android.intent.action.VIEW -d {file.uri}")!!
        val same = CocoonPlatforms.parseAmStart("Emu renamed", "-n com.emu/.Main -a android.intent.action.VIEW -d {file.uri}")!!
        val extra = CocoonPlatforms.parseAmStart("Emu", "-n com.emu/.Main -a android.intent.action.VIEW -d {file.uri} --es core /sdcard/x.so")!!
        assertEquals(PlayerTrust.id(a), PlayerTrust.id(same))
        assertNotEquals(PlayerTrust.id(a), PlayerTrust.id(extra))
        assertEquals("com.emu/com.emu.Main", PlayerTrust.id(a).substringBefore('#'))
        assertEquals(true, LaunchGuard.fromFile(a))
        assertEquals(false, LaunchGuard.fromFile(Platforms.retroArch("RA", "mgba")))
    }
}
