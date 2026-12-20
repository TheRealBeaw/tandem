package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Android's own backups (res/xml): the cloud gets nothing of Tandem's, since its files name games and hidden games are
 * never sent anywhere; a direct transfer to the user's own device never takes keys and logins.
 */
class BackupRulesTest {
    private val xml: File = listOf(File("src/main/res/xml"), File("app/src/main/res/xml")).first { it.isDirectory }
    private fun doc(name: String) = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File(xml, name)).documentElement
    private fun Element.children(tag: String): List<Element> =
        (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }.filter { it.tagName == tag }
    private val keys = listOf("achievements.json", "steam.json", "scraping.json")

    @Test fun theCloudGetsNothing() {
        val cloud = doc("data_extraction_rules.xml").children("cloud-backup").single()
        assertTrue(cloud.children("include").isEmpty())
        val excluded = cloud.children("exclude").map { it.getAttribute("domain") to it.getAttribute("path") }.toSet()
        for (d in listOf("root", "file", "database", "sharedpref", "external", "device_root")) assertTrue(d, (d to ".") in excluded)
    }

    @Test fun aDeviceTransferNeverTakesKeys() {
        val transfer = doc("data_extraction_rules.xml").children("device-transfer").single()
        val excluded = transfer.children("exclude").filter { it.getAttribute("domain") == "file" }.map { it.getAttribute("path") }
        assertTrue(excluded.containsAll(keys))
    }

    @Test fun androidElevenBacksUpOnlyForADirectTransfer() {
        val full = doc("backup_rules.xml")
        val includes = full.children("include")
        assertTrue(includes.isNotEmpty())
        includes.forEach { assertEquals("deviceToDeviceTransfer", it.getAttribute("requireFlags")) }
        assertTrue(full.children("exclude").map { it.getAttribute("path") }.containsAll(keys + "plaza.json"))
    }
}
