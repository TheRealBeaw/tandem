package io.github.zahakj.tandem.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

/** Shared-look links (LookGallery.kt): https to the internet only, never this device or the local network. */
class LookLinkTest {
    @Test fun publicHttpsLinksPass() {
        assertEquals("https://example.com/my.tandem", GalleryUrls.safeUrl("https://example.com/my.tandem"))
        assertEquals("https://raw.githubusercontent.com/a/b/main/x.tandem", GalleryUrls.safeUrl("https://raw.githubusercontent.com/a/b/main/x.tandem"))
        assertEquals("https://8.8.8.8/x.tandem", GalleryUrls.safeUrl("https://8.8.8.8/x.tandem"))
    }

    @Test fun notHttpsOrWithALoginIsRefused() {
        assertNull(GalleryUrls.safeUrl("http://example.com/x.tandem"))
        assertNull(GalleryUrls.safeUrl("file:///sdcard/x.tandem"))
        assertNull(GalleryUrls.safeUrl("https://user:pw@example.com/x.tandem"))
    }

    @Test fun thisDeviceAndTheLocalNetworkAreRefused() {
        for (u in listOf(
            "https://localhost/x", "https://LOCALHOST./x", "https://foo.localhost/x", "https://router.local/x", "https://nas.lan/x",
            "https://printer.home.arpa/x", "https://intranet/x",
            "https://127.0.0.1/x", "https://127.1/x", "https://2130706433/x", "https://0x7f000001/x", "https://0177.0.0.1/x",
            "https://10.0.0.1/x", "https://172.16.5.4/x", "https://172.31.255.255/x", "https://192.168.1.1/x", "https://169.254.169.254/x",
            "https://100.64.0.1/x", "https://0.0.0.0/x", "https://224.0.0.1/x", "https://255.255.255.255/x",
            "https://[::1]/x", "https://[fe80::1]/x", "https://[fd12:3456::1]/x", "https://[::ffff:192.168.1.1]/x", "https://[::]/x",
            "https://[64:ff9b::a00:1]/x",
        )) assertNull(u, GalleryUrls.safeUrl(u))
    }

    @Test fun addressRangesAreJudgedByTheirBytes() {
        assertTrue(GalleryUrls.blockedAddress(InetAddress.getByName("192.168.0.10")))
        assertTrue(GalleryUrls.blockedAddress(InetAddress.getByName("fc00::5")))
        assertFalse(GalleryUrls.blockedAddress(InetAddress.getByName("172.32.0.1")))
        assertFalse(GalleryUrls.blockedAddress(InetAddress.getByName("100.128.0.1")))
        assertFalse(GalleryUrls.blockedAddress(InetAddress.getByName("2606:4700::1111")))
    }

    @Test fun aTandemLinkToTheLocalNetworkIsNotALink() {
        assertNull(GalleryUrls.parse("tandem://look?url=https%3A%2F%2F192.168.1.1%2Fx.tandem"))
        assertTrue(GalleryUrls.parse("tandem://look?url=https%3A%2F%2Fexample.com%2Fx.tandem") is GalleryUrls.Link.Web)
    }
}
