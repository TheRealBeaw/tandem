package io.github.zahakj.tandem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What PadLink hands root from `dumpsys input` (PadArgs in PadMap.kt), and how `su -c` gets it. */
class PadArgsTest {
    @Test fun onlyInputNodesGoToTheHelper() {
        assertTrue(PadArgs.node("/dev/input/event5"))
        assertTrue(PadArgs.node("/dev/input/event12"))
        assertFalse(PadArgs.node("/dev/input/event5; reboot"))
        assertFalse(PadArgs.node("/dev/input/event5 /data/x"))
        assertFalse(PadArgs.node("/dev/input/../block/sda"))
        assertFalse(PadArgs.node("\$(reboot)"))
        assertFalse(PadArgs.node(""))
    }

    @Test fun onlyPlainKeyLayoutPathsAreRead() {
        assertTrue(PadArgs.layout("/system/usr/keylayout/Generic.kl"))
        assertTrue(PadArgs.layout("/vendor/usr/keylayout/Vendor_045e_Product_0b13.kl"))
        assertTrue(PadArgs.layout("/odm/usr/keylayout/Vendor_2dc8_Product_6001_Version_0001.kl"))
        assertFalse(PadArgs.layout("/system/usr/keylayout/../../../data/system/x.kl"))
        assertFalse(PadArgs.layout("/system/usr/keylayout/Generic.kl; reboot"))
        assertFalse(PadArgs.layout("/system/usr/keylayout/My Pad'\$(reboot)'.kl"))
        assertFalse(PadArgs.layout("/data/system/users/0/settings.xml"))
        assertFalse(PadArgs.layout("relative.kl"))
    }

    @Test fun aPadsNameStaysOutOfTheNodeItNames() {
        // A Bluetooth pad picks its own name; the node's path and layout come from their own lines.
        val dump = """
            Event Hub State:
              Devices:
                7: Evil Pad'; reboot; '
                  Classes: KEYBOARD | GAMEPAD
                  Path: /dev/input/event9
                  Descriptor: abc123
                  KeyLayoutFile: /system/usr/keylayout/Generic.kl
            Input Reader State:
        """.trimIndent()
        val n = InputNodes.parse(dump).single()
        assertEquals("/dev/input/event9", n.path)
        assertTrue(PadArgs.node(n.path))
        assertEquals("'/x' 'a'\\''b'", shellLine(listOf("/x", "a'b")))
    }
}
