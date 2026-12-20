package io.github.zahakj.tandem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioListsTest {
    // As Android 13 prints it: names in quotes, levels with each radio chain's, ages and flags.
    private val scan13 = """
            BSSID              Frequency      RSSI           Age(sec)     SSID                                 Flags
          02:00:5e:10:20:a4       5180    -52(0:-54)(1:-53)     2.512    "Birchwood"                           [RSN-PSK-CCMP][ESS]
          02:00:5e:10:20:a5       2437    -61(0:-63)(1:-62)     2.512    "Birchwood"                           [RSN-PSK-CCMP][ESS]
          9c:53:22:01:02:03       2412          -80                 3.100    "Cafe Wifi [5G]"                    [ESS]
          aa:bb:cc:dd:ee:ff       5745          -70                 1.000    ""                                  [RSN-PSK-CCMP][ESS]
          10:20:30:40:50:60       5955          -66                 0.400    "Six"                               [RSN-SAE-CCMP][ESS]
          10:20:30:40:50:61       5200          -74                 0.400    "Office"                            [RSN-EAP/SHA256-CCMP][ESS]
          10:20:30:40:50:62       2462          -90                 9.000    "Neighbour"                         [WPA2-PSK+SAE-CCMP][ESS][WPS]
    """.trimIndent()

    // An older build: no quotes, a plain level, an unknown age.
    private val scan11 = """
            BSSID              Frequency      RSSI           Age(sec)     SSID                                 Flags
          00:11:22:33:44:55       2412            -45             ___?    Home Net                            [WPA2-PSK-CCMP][ESS]
          00:11:22:33:44:56       5180            -58          >1000.0    Home Net                            [WPA2-PSK-CCMP][ESS]
    """.trimIndent()

    @Test fun readsAndroid13ScanResults() {
        val r = WifiText.scanResults(scan13)
        assertEquals(7, r.size)
        assertEquals(WifiScan("02:00:5e:10:20:a4", "Birchwood", 5180, -52, "[RSN-PSK-CCMP][ESS]", 2.512), r[0])
        assertEquals("Cafe Wifi [5G]", r[2].ssid)
        assertEquals("[ESS]", r[2].flags)
        assertEquals("", r[3].ssid)
        assertEquals(-90, r[6].rssi)
    }

    @Test fun readsOlderScanResults() {
        val r = WifiText.scanResults(scan11)
        assertEquals(listOf("Home Net", "Home Net"), r.map { it.ssid })
        assertEquals(listOf(-45, -58), r.map { it.rssi })
    }

    /** The AYN Thor (Android 13) puts both antennas in one bracket: -40(0:-50/1:-41). */
    @Test fun readsPerAntennaSignal() {
        val thor = """
            BSSID              Frequency      RSSI           Age(sec)     SSID                                 Flags
          00:11:22:33:44:55       2437    -40(0:-50/1:-41)    52.506                                      [WPA2-EAP/SHA1-CCMP][ESS]
          00:11:22:33:44:56       5200    -31(0:-67/1:-31)    42.276    Home Net                          [WPA2-PSK-CCMP][RSN-PSK+SAE-CCMP][ESS][MFPC]
        """.trimIndent()
        val r = WifiText.scanResults(thor)
        assertEquals(listOf("", "Home Net"), r.map { it.ssid })
        assertEquals(listOf(-40, -31), r.map { it.rssi })
        assertEquals(42.276, r[1].age)
    }

    @Test fun noResultsIsEmpty() {
        assertTrue(WifiText.scanResults("No scan results\n").isEmpty())
        assertTrue(WifiText.scanResults("").isEmpty())
    }

    @Test fun mapsSecurity() {
        assertEquals(WifiSecurity.Open, WifiText.security("[ESS]"))
        assertEquals(WifiSecurity.Wpa2, WifiText.security("[WPA2-PSK-CCMP][RSN-PSK-CCMP][ESS]"))
        assertEquals(WifiSecurity.Wpa2, WifiText.security("[RSN-PSK+SAE-CCMP][ESS]"))
        assertEquals(WifiSecurity.Wpa3, WifiText.security("[RSN-SAE-CCMP][ESS][MFPR]"))
        assertEquals(WifiSecurity.Owe, WifiText.security("[RSN-OWE-CCMP][ESS]"))
        assertEquals(WifiSecurity.Wep, WifiText.security("[WEP][ESS]"))
        assertEquals(WifiSecurity.Enterprise, WifiText.security("[RSN-EAP/SHA256-CCMP][ESS]"))
        assertEquals(WifiSecurity.Enterprise, WifiText.security("[RSN-SUITE_B_192-GCMP-256][ESS]"))
        assertEquals("wpa2", WifiSecurity.Wpa2.shellArg)
        assertEquals("open", WifiSecurity.Open.shellArg)
        assertNull(WifiSecurity.Enterprise.shellArg)
        assertNull(WifiSecurity.Wep.shellArg)
        assertTrue(WifiSecurity.Wpa3.needsPassword)
        assertFalse(WifiSecurity.Owe.needsPassword)
    }

    @Test fun readsSavedNetworks() {
        val out = """
            Network Id      SSID                         Security type
            0            Birchwood                          wpa2-psk
            3            Cafe Wifi [5G]                   open
            7            Six                              sae
            9            Work                             wpa2-psk/sae^
        """.trimIndent()
        val s = WifiText.savedNetworks(out)
        assertEquals(listOf(0, 3, 7, 9), s.map { it.id })
        assertEquals("Cafe Wifi [5G]", s[1].ssid)
        assertEquals(listOf(WifiSecurity.Wpa2, WifiSecurity.Open, WifiSecurity.Wpa3, WifiSecurity.Wpa2), s.map { it.security })
        assertTrue(WifiText.savedNetworks("No networks\n").isEmpty())
    }

    @Test fun readsStatus() {
        val on = """
            Wifi is enabled
            Wifi scanning is always available
            ==== Primary ClientModeManager instance ====
            Wifi is connected to "Birchwood"
            WifiInfo: SSID: "Birchwood", BSSID: 02:00:5e:10:20:a4, MAC: 02:00:00:00:00:00, IP: /192.168.1.23, Security type: 2, Supplicant state: COMPLETED, Wi-Fi standard: 11ax, RSSI: -52, Link speed: 866Mbps, Tx Link speed: 866Mbps, Max Supported Tx Link speed: 1201Mbps, Rx Link speed: 720Mbps, Max Supported Rx Link speed: 1201Mbps, Frequency: 5180MHz, Net ID: 0, Metered hint: false, score: 60
        """.trimIndent()
        val s = WifiText.status(on)!!
        assertTrue(s.enabled)
        assertEquals(WifiLink("Birchwood", -52, 5180, "192.168.1.23", 0, 866), s.link)

        val idle = "Wifi is enabled\nWifi scanning is always available\n==== Primary ClientModeManager instance ====\nWifi is not connected\n"
        assertEquals(WifiStatus(true, null), WifiText.status(idle))
        assertEquals(WifiStatus(false, null), WifiText.status("Wifi is disabled\nWifi scanning is only available when wifi is enabled\n"))
        assertNull(WifiText.status(""))
    }

    @Test fun foldsNetworksByNameStrongestFirst() {
        val scans = WifiText.scanResults(scan13)
        val saved = listOf(WifiSaved(0, "Birchwood", WifiSecurity.Wpa2), WifiSaved(5, "Six", WifiSecurity.Wpa2))
        val nets = WifiText.nearby(scans, saved, connected = null)
        // One Birchwood (its 5 GHz access point, the stronger), no hidden network, saved ones first, then strongest
        // first; Neighbour (-90, not saved) is too faint to join and left out.
        assertEquals(listOf("Birchwood", "Six", "Office", "Cafe Wifi [5G]"), nets.map { it.ssid })
        assertEquals(5180, nets[0].freq)
        assertEquals(0, nets[0].saved?.id)
        // Both of Birchwood's access points count, and both bands show, low to high.
        assertEquals(2, nets[0].aps)
        assertEquals(listOf(WifiBand.Ghz24, WifiBand.Ghz5), nets[0].bands)
        assertEquals(listOf(WifiBand.Ghz6), nets[1].bands)
        // A saved network matches a WPA3 one: both take a password.
        assertEquals(5, nets[1].saved?.id)
        assertNull(nets[2].saved)
        // The one Wi-Fi is on is shown at the top on its own, not again in the list.
        assertEquals(listOf("Six", "Office", "Cafe Wifi [5G]"), WifiText.nearby(scans, saved, "Birchwood").map { it.ssid })
    }

    @Test fun savedFirstEvenWhenWeaker() {
        val scans = listOf(
            WifiScan("00:00:00:00:00:01", "Strong", 5180, -40, "[RSN-PSK-CCMP][ESS]"),
            WifiScan("00:00:00:00:00:02", "Home", 2412, -80, "[RSN-PSK-CCMP][ESS]"),
            WifiScan("00:00:00:00:00:03", "Cottage", 2412, -70, "[RSN-PSK-CCMP][ESS]"),
            // Saved and faint: still listed (you may want to walk towards it), but out of range, so not at the top:
            // it goes with the rest, by its signal, last.
            WifiScan("00:00:00:00:00:04", "Garden", 2412, -93, "[RSN-PSK-CCMP][ESS]"),
            WifiScan("00:00:00:00:00:05", "Faraway", 2412, -95, "[RSN-PSK-CCMP][ESS]"),
        )
        val saved = listOf("Home", "Cottage", "Garden").mapIndexed { i, s -> WifiSaved(i, s, WifiSecurity.Wpa2) }
        val nets = WifiText.nearby(scans, saved, null)
        assertEquals(listOf("Cottage", "Home", "Strong", "Garden"), nets.map { it.ssid })
        val prefs = RadioListPrefs()
        assertEquals(listOf(RadioSection.Saved, RadioSection.Saved, RadioSection.Nearby, RadioSection.Nearby), nets.map { WifiText.section(it, prefs) })
    }

    /** What the Thor really prints: dozens of rows, mesh networks on every band, hidden and Passpoint ones. */
    private val thorScan = """
            BSSID              Frequency      RSSI           Age(sec)     SSID                                 Flags
          a0:00:00:00:00:01       2437    -71(0:-75/1:-71)    3.506    Birchwood                           [WPA2-PSK-CCMP][RSN-PSK+SAE-CCMP][ESS]
          a0:00:00:00:00:02       5200    -44(0:-47/1:-44)    3.276    Birchwood                           [WPA2-PSK-CCMP][RSN-PSK+SAE-CCMP][ESS]
          a0:00:00:00:00:03       5955    -52(0:-55/1:-52)    3.276    Birchwood                           [RSN-SAE-CCMP][ESS][MFPR]
          a0:00:00:00:00:04       5200    -45(0:-49/1:-45)    3.276                                      [WPA2-EAP/SHA1-CCMP][RSN-EAP/SHA1-CCMP][ESS][PASSPOINT]
          a0:00:00:00:00:05       2437    -88(0:-90/1:-88)    9.276                                      [WPA2-PSK-CCMP][ESS]
          b0:00:00:00:00:01       2412    -83(0:-85/1:-83)    3.276    TOWN-WIFI                         [WPA2-EAP/SHA1-CCMP][RSN-EAP/SHA1-CCMP][ESS][PASSPOINT]
          b0:00:00:00:00:02       5745    -79(0:-80/1:-79)    3.276    TOWN-WIFI                         [WPA2-EAP/SHA1-CCMP][RSN-EAP/SHA1-CCMP][ESS][PASSPOINT]
          c0:00:00:00:00:01       2462    -91(0:-93/1:-91)    3.276    Faint One                         [WPA2-PSK-CCMP][ESS]
          d0:00:00:00:00:01       2412    -66(0:-66/1:-70)    3.276    Café Lumière                      [ESS]
          e0:00:00:00:00:01       2412    -60(0:-61/1:-60)    3.276    DIRECT-roku-123                   [WPA2-PSK-CCMP][ESS][WPS]
          f0:00:00:00:00:01       5180    -93(0:-95/1:-93)    3.276    Grandma                           [WPA2-PSK-CCMP][ESS]
    """.trimIndent()

    @Test fun thorScanFoldsAndOrdersStrongestFirst() {
        val scans = WifiText.scanResults(thorScan)
        assertEquals(11, scans.size)
        val saved = listOf(WifiSaved(0, "Grandma", WifiSecurity.Wpa2), WifiSaved(1, "Café Lumière", WifiSecurity.Open))
        val nets = WifiText.nearby(scans, saved, connected = null)
        // Saved and in range first; then strongest first; the faint unsaved one left out; the saved one out of range
        // last. Never weakest first.
        assertEquals(listOf("Café Lumière", "Birchwood", "DIRECT-roku-123", "TOWN-WIFI", "Grandma"), nets.map { it.ssid })
        val birchwood = nets[1]
        assertEquals(-44, birchwood.rssi)
        assertEquals(3, birchwood.aps)
        assertEquals(listOf(WifiBand.Ghz24, WifiBand.Ghz5, WifiBand.Ghz6), birchwood.bands)
        assertEquals(WifiSecurity.Enterprise, nets[3].security)
        assertEquals(listOf(WifiBand.Ghz24, WifiBand.Ghz5), nets[3].bands)
        // Two hidden access points nearby, one Passpoint: both said on the one Hidden network row.
        assertEquals(2, WifiText.hiddenNearby(scans))
        // The one Wi-Fi is on has its own card, and is not listed again.
        assertEquals(listOf("Café Lumière", "DIRECT-roku-123", "TOWN-WIFI", "Grandma"), WifiText.nearby(scans, saved, "Birchwood").map { it.ssid })
    }

    @Test fun sortsByNameOrSignalWithOrWithoutSavedFirst() {
        val scans = WifiText.scanResults(thorScan)
        val saved = listOf(WifiSaved(1, "Café Lumière", WifiSecurity.Open))
        val all = WifiText.networks(scans, saved, null)
        assertEquals(
            listOf("Birchwood", "DIRECT-roku-123", "Café Lumière", "TOWN-WIFI"),
            WifiText.arrange(all, RadioListPrefs(savedFirst = false)).map { it.ssid },
        )
        assertEquals(
            listOf("Birchwood", "Café Lumière", "DIRECT-roku-123", "TOWN-WIFI"),
            WifiText.arrange(all, RadioListPrefs(sort = RadioSort.Name, savedFirst = false)).map { it.ssid },
        )
        assertEquals(
            listOf("Café Lumière", "Birchwood", "DIRECT-roku-123", "TOWN-WIFI"),
            WifiText.arrange(all, RadioListPrefs(sort = RadioSort.Name)).map { it.ssid },
        )
        // Hide weak: one bar (TOWN-WIFI at -79) goes.
        assertEquals(listOf("Café Lumière", "Birchwood", "DIRECT-roku-123"), WifiText.arrange(all, RadioListPrefs(hideWeak = true)).map { it.ssid })
    }

    @Test fun searchFoldsCaseAndAccents() {
        assertTrue(RadioFind.matches("Café Lumière", "cafe"))
        assertTrue(RadioFind.matches("Café Lumière", "LUMIERE caf"))
        assertFalse(RadioFind.matches("Café Lumière", "cafe bar"))
        assertTrue(RadioFind.matches("anything", "  "))
        assertTrue(RadioFind.matches("ＢＩＲＣＨＷＯＯＤ 5G", "birchwood"))
        val all = WifiText.networks(WifiText.scanResults(thorScan), emptyList(), null)
        assertEquals(listOf("Birchwood"), WifiText.arrange(all, query = "birc").map { it.ssid })
        assertEquals(listOf("DIRECT-roku-123"), WifiText.arrange(all, query = "roku").map { it.ssid })
        assertTrue(WifiText.arrange(all, query = "nothing like it").isEmpty())
    }

    @Test fun listHoldsStillUnderTheHighlight() {
        val shown = listOf("a", "b", "c", "d")
        // Nothing highlighted in the list (or nothing shown yet): simply sorted.
        assertEquals(listOf("d", "c", "b", "a"), RadioFind.settle(shown, listOf("d", "c", "b", "a"), null))
        assertEquals(listOf("d", "c"), RadioFind.settle(emptyList(), listOf("d", "c"), "c"))
        // The signals changed (sorted is now d c b a): the rows keep their places, so c stays third.
        assertEquals(shown, RadioFind.settle(shown, listOf("d", "c", "b", "a"), "c"))
        // A new, strongest network: it never lands above the highlighted row, but right below it.
        assertEquals(listOf("a", "b", "c", "n", "d"), RadioFind.settle(shown, listOf("n", "a", "b", "c", "d"), "c"))
        // A new, weak one goes where it sorts below the highlight.
        assertEquals(listOf("a", "b", "c", "d", "w"), RadioFind.settle(shown, listOf("a", "b", "c", "d", "w"), "c"))
        assertEquals(listOf("a", "b", "c", "x", "d"), RadioFind.settle(shown, listOf("a", "b", "c", "x", "d"), "c"))
        // A row gone drops out; the highlighted one keeps its key.
        assertEquals(listOf("a", "c", "d"), RadioFind.settle(shown, listOf("a", "c", "d"), "c"))
        // The highlighted row itself gone: sorted afresh (focus goes to its neighbour, FocusMemory.resolve).
        assertEquals(listOf("a", "b", "d"), RadioFind.settle(shown, listOf("a", "b", "d"), "c"))
        // Applied again with the same rows, nothing moves.
        val once = RadioFind.settle(shown, listOf("n", "d", "c", "b", "a"), "b")
        assertEquals(once, RadioFind.settle(once, listOf("n", "d", "c", "b", "a"), "b"))
    }

    @Test fun pageJumps() {
        val keys = (1..12).map { "k$it" }
        assertEquals("k6", RadioFind.page(keys, "k1", 1, 5))
        assertEquals("k12", RadioFind.page(keys, "k10", 1, 5))
        assertEquals("k1", RadioFind.page(keys, "k3", -1, 5))
        assertEquals("k1", RadioFind.page(keys, null, 1, 5))
        assertEquals("k2", RadioFind.page(keys, "k1", 1, 0))
        assertNull(RadioFind.page(emptyList(), null, 1, 5))
    }

    @Test fun duplicatesCollapseToTheStrongest() {
        val scans = listOf(
            WifiScan("00:00:00:00:00:01", "Mesh", 2412, -75, "[RSN-PSK-CCMP][ESS]"),
            WifiScan("00:00:00:00:00:02", "Mesh", 5180, -55, "[RSN-PSK-CCMP][ESS]"),
            WifiScan("00:00:00:00:00:03", "Mesh", 5955, -66, "[RSN-SAE-CCMP][ESS]"),
            // The same access point heard twice (two radio chains): one access point.
            WifiScan("00:00:00:00:00:02", "Mesh", 5180, -57, "[RSN-PSK-CCMP][ESS]"),
            WifiScan("00:00:00:00:00:09", " ", 2412, -30, "[ESS]"),
            WifiScan("00:00:00:00:00:0a", "", 2412, -30, "[ESS]"),
        )
        val nets = WifiText.nearby(scans, emptyList(), null)
        val mesh = nets.single()
        assertEquals("Mesh", mesh.ssid)
        assertEquals(-55, mesh.rssi)
        assertEquals(5180, mesh.freq)
        assertEquals(WifiSecurity.Wpa2, mesh.security)
        assertEquals(3, mesh.aps)
        assertEquals(listOf(WifiBand.Ghz24, WifiBand.Ghz5, WifiBand.Ghz6), mesh.bands)
    }

    @Test fun readsScanAges() {
        assertEquals(2.512, WifiText.ageOf("2.512")!!, 0.0001)
        assertEquals(1000.0, WifiText.ageOf(">1000.0")!!, 0.0001)
        assertNull(WifiText.ageOf("___?"))
        val ages = WifiText.scanResults(scan13).map { it.age }
        assertEquals(0.4, WifiText.newestAge(WifiText.scanResults(scan13))!!, 0.0001)
        assertEquals(9.0, ages.last()!!, 0.0001)
        assertNull(WifiText.scanResults(scan11).first().age)
        assertNull(WifiText.newestAge(listOf(WifiScan("aa", "x", 2412, -50, "[ESS]"))))
    }

    @Test fun freshness() {
        // Nothing read, nothing asked: unknown; asked: scanning.
        assertEquals(WifiFreshness.Unknown, WifiText.freshness(false, null, null))
        assertEquals(WifiFreshness.Scanning, WifiText.freshness(false, 1.0, null))
        // Cached results before any ask are fine to show.
        assertEquals(WifiFreshness.Fresh, WifiText.freshness(true, null, 12.0))
        // Old, but no scan was asked for (resting): nothing to explain.
        assertEquals(WifiFreshness.Fresh, WifiText.freshness(true, null, 300.0))
        // Asked 2 s ago, newest heard 1 s ago: the scan came.
        assertEquals(WifiFreshness.Fresh, WifiText.freshness(true, 2.0, 1.0))
        // Asked 2 s ago, nothing newer yet: still scanning.
        assertEquals(WifiFreshness.Scanning, WifiText.freshness(true, 2.0, 30.0))
        // Asked 10 s ago and still nothing newer, and the list is old: Android skipped the scan.
        assertEquals(WifiFreshness.Stale, WifiText.freshness(true, 10.0, 95.0))
        // Skipped, but the list is only a little older than the ask: not worth a word.
        assertEquals(WifiFreshness.Fresh, WifiText.freshness(true, 10.0, 20.0))
        // A build that prints no ages: fresh once the scan has had its time.
        assertEquals(WifiFreshness.Scanning, WifiText.freshness(true, 2.0, null))
        assertEquals(WifiFreshness.Fresh, WifiText.freshness(true, 8.0, null))
    }

    @Test fun signalQuality() {
        assertEquals(0, WifiText.quality(null))
        assertEquals(0, WifiText.quality(-105))
        assertEquals(50, WifiText.quality(-75))
        assertEquals(100, WifiText.quality(-50))
        assertEquals(100, WifiText.quality(-30))
    }

    @Test fun glance() {
        assertEquals(RadioGlance.State.Off, RadioGlance.wifi(on = false, linked = true))
        assertEquals(RadioGlance.State.Idle, RadioGlance.wifi(on = true, linked = false))
        assertEquals(RadioGlance.State.Linked, RadioGlance.wifi(on = true, linked = true))
        val pad = BtLink("aa", "Pad", BtKind.Controller, 64)
        val buds = BtLink("bb", "Buds", BtKind.Headphones, 18)
        val keys = BtLink("cc", "Keys", BtKind.Keyboard, 5)
        assertEquals(RadioGlance.State.Off, RadioGlance.bt(false, listOf(pad)))
        assertEquals(RadioGlance.State.Idle, RadioGlance.bt(true, emptyList()))
        assertEquals(RadioGlance.State.Linked, RadioGlance.bt(true, listOf(pad)))
        // The lowest of the controllers' and headphones' (a keyboard's doesn't count).
        assertEquals(18, RadioGlance.btBattery(listOf(pad, buds, keys)))
        assertEquals(64, RadioGlance.btBattery(listOf(pad, keys)))
        assertNull(RadioGlance.btBattery(listOf(keys, BtLink("dd", "Pad 2", BtKind.Controller, null))))
    }

    @Test fun savedNeedsTheSameKindOfSecurity() {
        val scans = listOf(WifiScan("00:00:00:00:00:01", "Lobby", 2412, -60, "[ESS]"))
        assertNull(WifiText.nearby(scans, listOf(WifiSaved(1, "Lobby", WifiSecurity.Wpa2)), null).single().saved)
        assertEquals(1, WifiText.nearby(scans, listOf(WifiSaved(1, "Lobby", WifiSecurity.Open)), null).single().saved?.id)
    }

    @Test fun equalSignalsPutSavedFirstThenByName() {
        val scans = listOf(
            WifiScan("00:00:00:00:00:01", "b", 2412, -60, "[ESS]"),
            WifiScan("00:00:00:00:00:02", "a", 2412, -60, "[ESS]"),
            WifiScan("00:00:00:00:00:03", "c", 2412, -60, "[ESS]"),
        )
        assertEquals(listOf("c", "a", "b"), WifiText.nearby(scans, listOf(WifiSaved(1, "c", WifiSecurity.Open)), null).map { it.ssid })
    }

    @Test fun signalBars() {
        assertEquals(0, WifiText.bars(null))
        assertEquals(4, WifiText.bars(-40))
        assertEquals(4, WifiText.bars(-58))
        assertEquals(3, WifiText.bars(-59))
        assertEquals(3, WifiText.bars(-68))
        assertEquals(2, WifiText.bars(-75))
        assertEquals(1, WifiText.bars(-79))
        assertEquals(1, WifiText.bars(-100))
    }

    @Test fun bandsAndChannels() {
        assertEquals(WifiBand.Ghz24, WifiBand.of(2437))
        assertEquals(WifiBand.Ghz5, WifiBand.of(5180))
        assertEquals(WifiBand.Ghz6, WifiBand.of(5955))
        assertNull(WifiBand.of(null))
        assertEquals(6, WifiText.channel(2437))
        assertEquals(14, WifiText.channel(2484))
        assertEquals(36, WifiText.channel(5180))
        assertEquals(149, WifiText.channel(5745))
        assertEquals(1, WifiText.channel(5955))
        assertNull(WifiText.channel(60000))
    }

    @Test fun passwordLengths() {
        assertFalse(WifiText.passwordFits(WifiSecurity.Wpa2, "short"))
        assertTrue(WifiText.passwordFits(WifiSecurity.Wpa2, "eightchr"))
        assertTrue(WifiText.passwordFits(WifiSecurity.Wpa3, "x".repeat(63)))
        assertFalse(WifiText.passwordFits(WifiSecurity.Wpa2, "x".repeat(64)))
        assertTrue(WifiText.passwordFits(WifiSecurity.Wpa2, "0123456789abcdef".repeat(4)))
        assertTrue(WifiText.passwordFits(WifiSecurity.Wep, "abcde"))
        assertTrue(WifiText.passwordFits(WifiSecurity.Wep, "0123456789"))
        assertFalse(WifiText.passwordFits(WifiSecurity.Wep, "abcdef"))
        assertTrue(WifiText.passwordFits(WifiSecurity.Open, ""))
    }

    @Test fun deviceKinds() {
        // Classes as BluetoothClass gives them: major, then the full device class.
        assertEquals(BtKind.Headphones, BtKinds.of(0x0400, 0x0418, "WH-1000XM4"))
        assertEquals(BtKind.Headphones, BtKinds.of(0x0400, 0x0404, null))
        assertEquals(BtKind.Speaker, BtKinds.of(0x0400, 0x0414, "Living room"))
        assertEquals(BtKind.Controller, BtKinds.of(0x0500, 0x0508, "Wireless Controller"))
        assertEquals(BtKind.Keyboard, BtKinds.of(0x0500, 0x0540, null))
        assertEquals(BtKind.Mouse, BtKinds.of(0x0500, 0x0580, null))
        assertEquals(BtKind.Phone, BtKinds.of(0x0200, 0x020C, "Otter Phone"))
        assertEquals(BtKind.Computer, BtKinds.of(0x0100, 0x010C, "desktop"))
        assertEquals(BtKind.Watch, BtKinds.of(0x0700, 0x0704, null))
        // No class (many Bluetooth LE devices): the name decides.
        assertEquals(BtKind.Controller, BtKinds.of(0x1F00, 0x1F00, "Xbox Wireless Controller"))
        assertEquals(BtKind.Controller, BtKinds.of(0x1F00, 0x1F00, "DualSense Wireless Controller"))
        assertEquals(BtKind.Headphones, BtKinds.of(0x1F00, 0x1F00, "Galaxy Buds2 Pro"))
        assertEquals(BtKind.Other, BtKinds.of(0x1F00, 0x1F00, "Mystery"))
        assertEquals(BtKind.Other, BtKinds.of(0x1F00, 0x1F00, null))
    }

    @Test fun devicesInOrder() {
        val items = listOf(
            BtItem("aa", "zelda pad", BtKind.Controller, bonded = true, connected = false),
            BtItem("bb", "Buds", BtKind.Headphones, bonded = true, connected = true, battery = 80),
            BtItem("cc", "8BitDo", BtKind.Controller, bonded = true, connected = true),
            BtItem("dd", "Speaker", BtKind.Speaker, bonded = false, connected = false, rssi = -80),
            BtItem("ee", "Keyboard", BtKind.Keyboard, bonded = false, connected = false, rssi = -50),
            BtItem("ff", "Alpha", BtKind.Other, bonded = true, connected = false),
            BtItem("gg", "Quiet", BtKind.Other, bonded = false, connected = false),
        )
        val s = BtOrder.sections(items)
        assertEquals(listOf("8BitDo", "Buds"), s.connected.map { it.name })
        assertEquals(listOf("Alpha", "zelda pad"), s.paired.map { it.name })
        assertEquals(listOf("Keyboard", "Speaker", "Quiet"), s.nearby.map { it.name })
        // By name, nearby ones too; Hide weak leaves out those with one bar or no signal heard.
        assertEquals(listOf("Keyboard", "Quiet", "Speaker"), BtOrder.sections(items, RadioListPrefs(sort = RadioSort.Name)).nearby.map { it.name })
        assertEquals(listOf("Keyboard", "Speaker"), BtOrder.sections(items, RadioListPrefs(hideWeak = true)).nearby.map { it.name })
        // The search narrows every section.
        val pads = BtOrder.sections(items, query = "PAD")
        assertEquals(listOf("zelda pad"), pads.paired.map { it.name })
        assertTrue(pads.connected.isEmpty() && pads.nearby.isEmpty())
    }

    @Test fun devicesOncePerAddress() {
        val items = listOf(
            BtItem("AA:BB:CC:00:00:01", "Pad", BtKind.Controller, bonded = false, connected = false, rssi = -50),
            BtItem("aa:bb:cc:00:00:01", "Pad", BtKind.Controller, bonded = true, connected = false),
            BtItem("AA:BB:CC:00:00:02", "Buds", BtKind.Headphones, bonded = false, connected = false, rssi = -70),
            BtItem("AA:BB:CC:00:00:02", "Buds", BtKind.Headphones, bonded = false, connected = false, rssi = -60),
        )
        val s = BtOrder.sections(items)
        assertEquals(listOf("Pad"), s.paired.map { it.name })
        assertEquals(listOf(-60), s.nearby.map { it.rssi })
    }
}
