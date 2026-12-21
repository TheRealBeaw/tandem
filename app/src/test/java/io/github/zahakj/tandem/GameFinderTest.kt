package io.github.zahakj.tandem

import io.github.zahakj.tandem.data.ScanCache
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Finding games in a folder of any shape (GameFinder.kt): system names, kinds of file only one system has, and the walk. */
class GameFinderTest {
    @get:Rule val tmp = TemporaryFolder()

    /** Every system in Tandem's own platforms.json, read the way Platforms.parse reads it (folders, extensions, aliases). */
    private val platforms: List<Platform> by lazy {
        val root = Json.parseToJsonElement(File("src/main/assets/platforms.json").readText()).jsonObject
        root.getValue("platforms").jsonArray.map { it.jsonObject }.map { o ->
            fun list(key: String) = (o[key] as? JsonArray)?.map { it.jsonPrimitive.content }.orEmpty()
            val id = o.getValue("id").jsonPrimitive.content
            val name = o.getValue("name").jsonPrimitive.content
            Platform(
                id = id, title = name, shortName = (o["short"] ?: o.getValue("name")).jsonPrimitive.content,
                folders = list("folders").ifEmpty { listOf(id) }, extensions = list("extensions").map { it.lowercase() }.toSet(),
                skipDirs = list("skipDirs").map { it.lowercase() }.toSet(), artIds = listOf(id), allPlayers = emptyList(),
                aliases = list("aliases").map { it.lowercase() }.toSet(),
            )
        }
    }
    private val names by lazy { SystemNames(platforms) }

    private fun system(folder: String): String? = names.of(folder)?.id

    // --- Names -----------------------------------------------------------------------------------------------------

    @Test fun platformsJsonNamesAreFound() {
        assertEquals("n3ds", system("n3ds"))
        assertEquals("n3ds", system("3ds"))
        assertEquals("gc", system("gamecube"))
        assertEquals("psx", system("psx"))
        assertEquals("psx", system("ps1"))
    }

    @Test fun caseSpacesAndPunctuationDontCount() {
        for (n in listOf("3DS", "N3DS", "Nintendo 3DS", "nintendo-3ds", "Nintendo_3DS", "NINTENDO 3DS")) assertEquals(n, "n3ds", system(n))
        for (n in listOf("Switch", "Nintendo Switch", "SWITCH")) assertEquals(n, "switch", system(n))
        for (n in listOf("GBA", "Game Boy Advance", "gameboy advance")) assertEquals(n, "gba", system(n))
        for (n in listOf("PS2", "PlayStation 2", "playstation-2")) assertEquals(n, "ps2", system(n))
        for (n in listOf("PS1", "PlayStation", "psx", "PlayStation 1", "PSOne")) assertEquals(n, "psx", system(n))
        assertEquals("wiiu", system("Wii U"))
        assertEquals("snes", system("Super Nintendo"))
        assertEquals("snes", system("Super Famicom"))
        assertEquals("gameandwatch", system("Game & Watch"))
        assertEquals("pokemini", system("Pokémon Mini"))
    }

    @Test fun trailingRomsAndGamesAreLeftOff() {
        assertEquals("n3ds", system("3DS ROMs"))
        assertEquals("n3ds", system("3ds_roms"))
        assertEquals("gba", system("GBA Games"))
        assertEquals("ps2", system("PS2 ISOs"))
        assertEquals("snes", system("SNES roms games"))
    }

    @Test fun makersAndBracketedNotesAreLeftOff() {
        assertEquals("ps2", system("Sony - PlayStation 2"))
        assertEquals("gba", system("Nintendo - Game Boy Advance"))
        assertEquals("n3ds", system("Nintendo - Nintendo 3DS (Digital)"))
        assertEquals("genesis", system("Sega Mega Drive"))
        assertEquals("n64", system("Nintendo 64"))
    }

    @Test fun otherNamesMeanNoSystem() {
        for (n in listOf("ROMs", "roms", "Games", "My stuff", "Favourites", "Downloads", "", "Nintendo", "tandem")) assertNull(n, system(n))
    }

    @Test fun keysTryTheNameThenWithoutSuffixesThenWithoutTheMaker() {
        assertEquals(listOf("nintendo3dsroms", "nintendo3ds", "3dsroms", "3ds"), SystemNames.keys("Nintendo 3DS ROMs"))
        assertEquals(emptyList<String>(), SystemNames.keys("(Japan)"))
    }

    // --- Kinds of file ---------------------------------------------------------------------------------------------

    @Test fun anExtensionOnlyOneSystemListsIsThatSystems() {
        val loose = SystemNames.looseExtensions(platforms).mapValues { it.value.id }
        for (e in listOf("3ds", "cia", "cci")) assertEquals(e, "n3ds", loose[e])
        assertEquals("nds", loose["nds"])
        for (e in listOf("nsp", "xci")) assertEquals(e, "switch", loose[e])
        for (e in listOf("wua", "wux")) assertEquals(e, "wiiu", loose[e])
        for (e in listOf("smc", "sfc")) assertEquals(e, "snes", loose[e])
        for (e in listOf("n64", "z64", "v64")) assertEquals(e, "n64", loose[e])
        assertEquals("gba", loose["gba"])
        assertEquals("gbc", loose["gbc"])
        assertEquals("nes", loose["nes"])
    }

    @Test fun aSharedExtensionGoesToTheSystemNamedLikeIt() {
        val loose = SystemNames.looseExtensions(platforms).mapValues { it.value.id }
        // .gb is listed by Game Boy and Game Boy Color, .ngp by Neo Geo Pocket and Neo Geo Pocket Color.
        assertEquals("gb", loose["gb"])
        assertEquals("ngp", loose["ngp"])
        // .md is a Genesis game, and a text file too often to count anywhere but a Genesis folder.
        assertNull(loose["md"])
        // .pce is listed by PC Engine and SuperGrafx, neither named pce in platforms.json: nobody's.
        assertNull(loose["pce"])
    }

    @Test fun everydayKindsAreNeverLoose() {
        val loose = SystemNames.looseExtensions(platforms)
        for (e in listOf("iso", "bin", "cue", "chd", "zip", "7z", "png", "pdf", "mp4", "json", "exe", "elf", "app", "m3u")) assertNull(e, loose[e])
    }

    @Test fun aSystemWithItsOwnSourceIsLeftOut() {
        val apps = Platform("android", "Android", "Android", listOf("android"), setOf("apk2"), emptySet(), listOf("android"), emptyList(), source = { emptyList() })
        assertNull(SystemNames.looseExtensions(listOf(apps))["apk2"])
    }

    // --- The walk --------------------------------------------------------------------------------------------------

    private fun file(path: String) = File(tmp.root, path).apply { parentFile.mkdirs(); writeText("x") }

    /** Lists a folder the way the scan cache does, in name order so tests don't depend on the file system's. */
    private val finder by lazy {
        GameFinder(platforms) { d ->
            val all = d.listFiles().orEmpty().sortedBy { it.name }
            ScanCache.Listing(d.lastModified(), all.filter { it.isFile }.map { it.name }, all.filter { it.isDirectory }.map { it.name })
        }
    }

    private fun found(root: File, main: Boolean = false): Map<String, List<String>> =
        finder.find(root, if (main) null else root, main).games.mapValues { (_, gs) -> gs.map { it.file.relativeTo(root).path } }

    @Test fun aFolderOfSystemFoldersIsReadAsEver() {
        file("ROMs/n3ds/A.3ds"); file("ROMs/n3ds/Puzzle/B.cia"); file("ROMs/gba/C.gba"); file("ROMs/gba/D.zip")
        file("ROMs/n3ds/sdmc/Nintendo 3DS/save.3ds")
        val games = found(File(tmp.root, "ROMs"), main = true)
        assertEquals(listOf("n3ds/A.3ds", "n3ds/Puzzle/B.cia"), games["n3ds"])
        // A zip counts inside a system's folder.
        assertEquals(listOf("gba/C.gba", "gba/D.zip"), games["gba"])
    }

    @Test fun systemFoldersMayHaveHumanNames() {
        file("Games/Nintendo 3DS/A.3ds"); file("Games/PlayStation 2/B.iso"); file("Games/SNES ROMs/C.sfc")
        val games = found(File(tmp.root, "Games"))
        assertEquals(listOf("Nintendo 3DS/A.3ds"), games["n3ds"])
        assertEquals(listOf("PlayStation 2/B.iso"), games["ps2"])
        assertEquals(listOf("SNES ROMs/C.sfc"), games["snes"])
    }

    @Test fun oneSystemsOwnFolderPickedDirectly() {
        file("3DS/A.3ds"); file("3DS/B.cci"); file("3DS/RPG/C.cia"); file("3DS/notes.txt")
        val found = finder.find(File(tmp.root, "3DS"), File(tmp.root, "3DS"), main = false)
        assertEquals(listOf("n3ds"), found.games.keys.toList())
        assertEquals(listOf("A.3ds", "B.cci", "RPG/C.cia"), found.games.getValue("n3ds").map { it.file.relativeTo(File(tmp.root, "3DS")).path })
        assertEquals(listOf("RPG"), found.games.getValue("n3ds").mapNotNull { it.group })
        assertEquals(listOf(File(tmp.root, "3DS")), found.folders["n3ds"])
    }

    @Test fun theRomsFolderIsNeverOneSystemsFolder() {
        file("GBA/A.zip")
        // Picked, a folder named GBA is the GBA's; as the main folder it is only walked for system folders.
        assertEquals(listOf("A.zip"), found(File(tmp.root, "GBA"))["gba"])
        assertEquals(emptyMap<String, List<String>>(), found(File(tmp.root, "GBA"), main = true))
    }

    @Test fun aMixedFolderSortsFilesByKind() {
        file("Mixed/A.3ds"); file("Mixed/B.nsp"); file("Mixed/C.gba"); file("Mixed/Old/D.sfc"); file("Mixed/E.iso"); file("Mixed/F.zip")
        file("Mixed/cover.png"); file("Mixed/Old/G.gb")
        val games = found(File(tmp.root, "Mixed"))
        assertEquals(listOf("A.3ds"), games["n3ds"])
        assertEquals(listOf("B.nsp"), games["switch"])
        assertEquals(listOf("C.gba"), games["gba"])
        assertEquals(listOf("Old/D.sfc"), games["snes"])
        assertEquals(listOf("Old/G.gb"), games["gb"])
        // Disc images, archives and pictures mean no system on their own.
        assertTrue(games.values.flatten().none { it.endsWith(".iso") || it.endsWith(".zip") || it.endsWith(".png") })
    }

    @Test fun aMixedFoldersSubfolderIsTheGamesFolder() {
        file("Mixed/A.3ds"); file("Mixed/Favourites/B.3ds")
        val games = finder.find(File(tmp.root, "Mixed"), File(tmp.root, "Mixed"), main = false).games.getValue("n3ds")
        assertEquals(listOf(null, "Favourites"), games.map { it.group })
    }

    @Test fun ambiguousFilesCountInsideASystemFolderDeeperDown() {
        file("Mixed/Sony/PS2/A.iso"); file("Mixed/Sony/B.iso")
        val games = found(File(tmp.root, "Mixed"))
        assertEquals(listOf("Sony/PS2/A.iso"), games["ps2"])
        assertTrue(games.values.flatten().none { it == "Sony/B.iso" })
    }

    @Test fun noFileIsFoundTwice() {
        // A .3ds in a 3DS folder is the folder's, not found again loose; one in the GBA folder is nobody's.
        file("Mixed/3DS/A.3ds"); file("Mixed/GBA/B.3ds"); file("Mixed/GBA/C.gba")
        val found = finder.find(File(tmp.root, "Mixed"), File(tmp.root, "Mixed"), main = false)
        assertEquals(listOf("A.3ds"), found.games["n3ds"]?.map { it.file.name })
        assertEquals(listOf("C.gba"), found.games["gba"]?.map { it.file.name })
        val all = found.games.values.flatten().map { it.file.path }
        assertEquals(all.distinct(), all)
    }

    @Test fun platformsJsonFoldersComeFirstThenOtherNamesThenLooseFiles() {
        // Same file name three times: the first one found wins the key, as before (n3ds/ before 3ds/).
        file("Games/3ds/A.3ds"); file("Games/n3ds/A.3ds"); file("Games/Nintendo 3DS/A.3ds"); file("Games/Other/A.3ds")
        val games = found(File(tmp.root, "Games"), main = false).getValue("n3ds")
        assertEquals(listOf("n3ds/A.3ds", "3ds/A.3ds", "Nintendo 3DS/A.3ds", "Other/A.3ds"), games)
    }

    @Test fun theRomsFolderOnlyHasGamesInItsSystemFolders() {
        // Updates and DLC sit beside the system folders in ROMs; a loose file or another folder there is no game.
        file("ROMs/switch/A.nsp"); file("ROMs/switch-updates/A Update.nsp"); file("ROMs/Other/B.nsp"); file("ROMs/C.nsp")
        assertEquals(listOf("switch/A.nsp"), found(File(tmp.root, "ROMs"), main = true).getValue("switch"))
    }

    @Test fun tandemsOwnFoldersAreNeverWalkedForLooseFiles() {
        file("ROMs/tandem/backup/A.3ds"); file("ROMs/downloaded_media/n3ds/covers/A.png"); file("ROMs/manuals/gba/B.gba")
        assertEquals(emptyMap<String, List<String>>(), found(File(tmp.root, "ROMs"), main = true))
    }

    @Test fun aFolderTwoSystemsListIsBoths() {
        // An imported system can share a built-in one's folder; each takes its own kinds of file from it, as before.
        val a = Platform("arcade", "Arcade", "Arcade", listOf("arcade"), setOf("zip"), emptySet(), listOf("arcade"), emptyList())
        val b = Platform("arcade2", "Arcade Two", "Arc2", listOf("arcade"), setOf("chd"), emptySet(), listOf("arcade2"), emptyList())
        file("ROMs/arcade/A.zip"); file("ROMs/arcade/B.chd")
        val own = GameFinder(listOf(a, b)) { d ->
            val all = d.listFiles().orEmpty().sortedBy { it.name }
            ScanCache.Listing(d.lastModified(), all.filter { it.isFile }.map { it.name }, all.filter { it.isDirectory }.map { it.name })
        }
        val games = own.find(File(tmp.root, "ROMs"), null, main = true).games.mapValues { (_, gs) -> gs.map { it.file.name } }
        assertEquals(mapOf("arcade" to listOf("A.zip"), "arcade2" to listOf("B.chd")), games)
    }

    @Test fun aMissingFolderHasNoGames() {
        assertEquals(emptyMap<String, List<String>>(), found(File(tmp.root, "nowhere"), main = true))
    }

    @Test fun gameKeysStayTheSystemAndFileName() {
        file("Mixed/Deep/A (USA).3ds")
        val g = finder.find(File(tmp.root, "Mixed"), File(tmp.root, "Mixed"), main = false).games.getValue("n3ds").single()
        assertEquals("n3ds/A (USA).3ds", g.key)
        assertEquals("A", g.fileTitle)
        assertEquals(File(tmp.root, "Mixed"), g.root)
    }

    @Test fun noTwoSystemsShareAName() {
        // A clash would make one system unreachable by that name.
        val seen = HashMap<String, String>()
        for (p in platforms) for (n in (listOf(p.id, p.shortName, p.name) + p.folders + p.aliases + SystemNames.NICKNAMES[p.id].orEmpty()).map(SystemNames::squash).toSet()) {
            val other = seen.put(n, p.id)
            assertTrue("$n is ${p.id} and $other", other == null || other == p.id)
        }
    }

    @Test fun anUnpackedSwitchGameIsOneGameNamedForItsFolder() {
        file("ROMs/switch/Splatoon Raiders/base/exefs/main"); file("ROMs/switch/Splatoon Raiders/base/exefs/main.npdm")
        file("ROMs/switch/Splatoon Raiders/base/exefs/rtld"); file("ROMs/switch/Splatoon Raiders/base/romfs/Pack/a.nso")
        file("ROMs/switch/Splatoon Raiders/updates/65536/exefs/main"); file("ROMs/switch/Splatoon Raiders/updates/65536/romfs/b.nsp")
        // One version's folder with the whole code at its top; a mod's exefs/ (no sdk) is no game.
        file("ROMs/switch/Party/Loose Dump/exefs/main"); file("ROMs/switch/Party/Loose Dump/exefs/main.npdm"); file("ROMs/switch/Party/Loose Dump/exefs/sdk")
        file("ROMs/switch/A Mod/exefs/main"); file("ROMs/switch/A Mod/exefs/main.npdm")
        file("ROMs/switch/B.nsp")
        val games = finder.find(File(tmp.root, "ROMs"), null, main = true).games.getValue("switch")
        assertEquals(listOf("switch/B.nsp", "switch/Party/Loose Dump", "switch/Splatoon Raiders"), games.map { it.file.relativeTo(File(tmp.root, "ROMs")).path }.sorted())
        val raiders = games.single { it.file.name == "Splatoon Raiders" }
        assertTrue(raiders.unpacked)
        assertEquals("Splatoon Raiders", raiders.fileTitle)
        assertEquals("Splatoon Raiders", raiders.stem)
        assertEquals("switch/Splatoon Raiders", raiders.key)
        assertNull(raiders.group)
        // A folder left with one game is that game, so "Party" isn't shown as a folder.
        assertNull(games.single { it.file.name == "Loose Dump" }.group)
        // Nothing inside the folder is a game or a folder of games.
        assertTrue(games.none { it.group == "Splatoon Raiders" || it.group == "base" || it.group == "updates" })
        assertFalse(games.single { it.file.name == "B.nsp" }.unpacked)
    }

    @Test fun anUnpackedSwitchGameIsFoundInAMixedFolder() {
        file("Mixed/Raiders v1.0/base/exefs/main")
        val g = finder.find(File(tmp.root, "Mixed"), File(tmp.root, "Mixed"), main = false).games.getValue("switch").single()
        assertTrue(g.unpacked)
        assertEquals("Raiders v1.0", g.stem)
        assertEquals("Raiders v1.0", g.fileTitle)
    }

    @Test fun aPeanutsPackageWithNoDumpIsOneGame() {
        // Kept only as a package, its build folder beside it: one game named for it, at the folder's own level.
        file("ROMs/switch/Comet Racers/Comet Racers.nup")
        file("ROMs/switch/Comet Racers/04001234ABCD0000-work/exefs/main.nso")
        file("ROMs/switch/Comet Racers/04001234ABCD0000-work/exefs/main"); file("ROMs/switch/Comet Racers/04001234ABCD0000-work/exefs/main.npdm")
        file("ROMs/switch/Comet Racers/04001234ABCD0000-work/exefs/sdk")
        // A package beside its dump (Peanuts imported switch/Moss Valley.nsp), and one in the dump's own folder: the dump only.
        file("ROMs/switch/Moss Valley.nsp"); file("ROMs/switch/Moss Valley/Moss Valley.nup"); file("ROMs/switch/Moss Valley/0100AAAA00000000-work/a.nso")
        file("ROMs/switch/Party/Tide Pool/Tide Pool.xci"); file("ROMs/switch/Party/Tide Pool/Tide Pool.nup")
        // A dump that names its title ID, the package elsewhere with the same one: the dump only.
        file("ROMs/switch/Lantern [0100BBBB11110000][v0].nsp"); file("ROMs/switch/Packages/Lantern Two/Lantern Two.nup")
        file("ROMs/switch/Packages/Lantern Two/0100BBBB11110000-work/x")
        val games = finder.find(File(tmp.root, "ROMs"), null, main = true).games.getValue("switch")
        assertEquals(
            listOf("switch/Comet Racers/Comet Racers.nup", "switch/Lantern [0100BBBB11110000][v0].nsp", "switch/Moss Valley.nsp", "switch/Party/Tide Pool/Tide Pool.xci"),
            games.map { it.file.relativeTo(File(tmp.root, "ROMs")).path }.sorted(),
        )
        val comet = games.single { it.nup }
        assertEquals("Comet Racers", comet.fileTitle)
        assertEquals("Comet Racers", comet.stem)
        assertEquals("switch/Comet Racers.nup", comet.key)
        assertEquals("04001234ABCD0000", comet.titleId)
        assertNull(comet.group)
        assertFalse(comet.unpacked)
    }

    @Test fun updatesAndAddOnsAreNoGames() {
        for (name in listOf(
            "Moss Valley [0100AAAA00000800][v1310720][UPD1.41][US].nsp", "Moss Valley [DLC Extra Pack] [0100AAAA00001001][v0].nsp",
            "Lantern Road [UPD] [v1.4.1].nsp", "Tide.Pool.0100BBBB11110800.v917504[UPD].US.nsp",
            "Tide Pool [0100BBBB11110800][v1048576][US].nsp", "Sky Relay [0400AA0011221000][v0].nsp",
        )) assertTrue(name, NupFiles.isAddOn(name))
        for (name in listOf(
            "Moss Valley [0100AAAA00000000][v0][US].nsp", "Tide Pool [0100BBBB11110000][v0].nsp",
            "Lantern Road [0100FFFF55550000][v0].nsp", "Puddle Patrol Deluxe Edition.xci",
            "Sky Relay [0400AA0011220000].nsp", "Update Now.nsp",
        )) assertFalse(name, NupFiles.isAddOn(name))
    }

    @Test fun aSwitchGamesFolderIsTheGameNotAFolder() {
        // One folder per game, as dump tools and Switch Library Manager leave them: the game, its update and its add-on.
        file("ROMs/switch/Moss Valley/Moss Valley [0100AAAA00000000][v0][US].nsp")
        file("ROMs/switch/Moss Valley/Moss Valley [0100AAAA00000800][v1310720][UPD1.41][US].nsp")
        file("ROMs/switch/Moss Valley/Moss Valley [DLC Extra Pack] [0100AAAA00001001][v0].nsp")
        file("ROMs/switch/Puddle Patrol/Puddle Patrol Deluxe.xci")
        // Only add-ons in a folder of their own: no game, so no folder either.
        file("ROMs/switch/Comet Racers/dlcs/Comet Racers [Pack 1][0100CCCC22227001][v0].nsp")
        file("ROMs/switch/Comet Racers/dlcs/Comet Racers [Pack 2][0100CCCC22227002][v0].nsp")
        val games = finder.find(File(tmp.root, "ROMs"), null, main = true).games.getValue("switch")
        assertEquals(
            listOf("switch/Moss Valley/Moss Valley [0100AAAA00000000][v0][US].nsp", "switch/Puddle Patrol/Puddle Patrol Deluxe.xci"),
            games.map { it.file.relativeTo(File(tmp.root, "ROMs")).path }.sorted(),
        )
        assertTrue(games.all { it.group == null })
        assertEquals("Moss Valley", games.first { it.fileTitle.startsWith("Moss") }.fileTitle)
    }

    @Test fun aSwitchFolderOfSeveralGamesStaysAFolder() {
        file("ROMs/switch/Party/A [0100AAAA00000000][v0].nsp"); file("ROMs/switch/Party/A [0100AAAA00000800][v1].nsp")
        file("ROMs/switch/Party/B [0100BBBB00000000][v0].nsp")
        file("ROMs/switch/Solo/C [0100CCCC00000000][v0].nsp"); file("ROMs/switch/Solo/Updates/C [0100CCCC00000800][v1].nsp")
        val games = finder.find(File(tmp.root, "ROMs"), null, main = true).games.getValue("switch").associateBy { it.stem }
        assertEquals("Party", games.getValue("A [0100AAAA00000000][v0]").group)
        assertEquals("Party", games.getValue("B [0100BBBB00000000][v0]").group)
        assertNull(games.getValue("C [0100CCCC00000000][v0]").group)
        assertEquals(3, games.size)
    }

    @Test fun otherSystemsKeepTheirFoldersAndFiles() {
        file("ROMs/n3ds/Puddle Patrol 3D/Puddle Patrol 3D.3ds")
        file("ROMs/n3ds/Puddle Patrol 3D/Puddle Patrol 3D [UPD].3ds")
        val games = finder.find(File(tmp.root, "ROMs"), null, main = true).games.getValue("n3ds")
        assertEquals(2, games.size)
        assertTrue(games.all { it.group == "Puddle Patrol 3D" })
    }

    @Test fun aPeanutsPackageIsFoundInAMixedFolder() {
        file("Mixed/Comet Racers/Comet Racers.nup"); file("Mixed/Comet Racers/04001234ABCD0000-work/a.nso")
        val g = finder.find(File(tmp.root, "Mixed"), File(tmp.root, "Mixed"), main = false).games.getValue("switch").single()
        assertTrue(g.nup)
        assertEquals("Comet Racers", g.fileTitle)
        assertEquals("04001234ABCD0000", g.titleId)
    }

    @Test fun aPackageWithoutABuildFolderTakesItsHeadersId() {
        file("ROMs/switch/Sky Relay/Sky Relay.nup")
        file("ROMs/switch/LANTERN ROAD/LANTERN ROAD.nup")
        val headers = mapOf("Sky Relay.nup" to "0400AA0011220000", "LANTERN ROAD.nup" to "0100FFFF55550000")
        val own = GameFinder(platforms, readId = { headers[it.name] }) { d ->
            val all = d.listFiles().orEmpty().sortedBy { it.name }
            ScanCache.Listing(d.lastModified(), all.filter { it.isFile }.map { it.name }, all.filter { it.isDirectory }.map { it.name })
        }
        val games = own.find(File(tmp.root, "ROMs"), null, main = true).games.getValue("switch").associateBy { it.stem }
        assertEquals("0400AA0011220000", games.getValue("Sky Relay").titleId)
        assertEquals("0100FFFF55550000", games.getValue("LANTERN ROAD").titleId)
        assertTrue(NupFiles.switch2(games.getValue("Sky Relay").titleId))
        assertFalse(NupFiles.switch2(games.getValue("LANTERN ROAD").titleId))
    }

    // --- Switch and Switch 2 ----------------------------------------------------------------------------------------

    private fun relative(games: List<Game>?) = games.orEmpty().map { it.file.relativeTo(File(tmp.root, "ROMs")).path }.sorted()

    @Test fun aSwitch2FolderIsItsOwnSystem() {
        // Banana Native's layout: packages beside their <title ID>-work folders, which are no games.
        file("ROMs/switch2/Sky Relay.nup"); file("ROMs/switch2/0400AA0011220000-work/ondevice/job.json")
        file("ROMs/switch2/Party/Comet Rally.nup")
        file("ROMs/switch2/Dumps/Kite Raiders/base/exefs/main")
        file("ROMs/switch/B.nsp")
        val games = finder.find(File(tmp.root, "ROMs"), null, main = true).games
        assertEquals(listOf("switch2/Dumps/Kite Raiders", "switch2/Party/Comet Rally.nup", "switch2/Sky Relay.nup"), relative(games["switch2"]))
        assertEquals(listOf("switch/B.nsp"), relative(games["switch"]))
        val star = games.getValue("switch2").single { it.stem == "Sky Relay" }
        assertEquals("switch2/Sky Relay.nup", star.key)
        assertEquals("Sky Relay", star.fileTitle)
        assertTrue(star.nup)
        assertTrue(games.getValue("switch2").single { it.stem == "Kite Raiders" }.unpacked)
    }

    @Test fun aSwitch2FolderIsPickedDirectly() {
        file("Games/switch2/Sky Relay.nup")
        val root = File(tmp.root, "Games/switch2")
        val games = finder.find(root, root, main = false).games
        assertEquals(listOf("Sky Relay.nup"), games.getValue("switch2").map { it.file.name })
        assertNull(games["switch"])
    }

    @Test fun theFolderDecidesBetweenSwitchAndSwitch2() {
        // As with every system that shares kinds of file (.iso, .chd), the folder says which system a game is.
        file("ROMs/switch/Comet Racers/Comet Racers.nup"); file("ROMs/switch/Comet Racers/04001234ABCD0000-work/x")
        file("ROMs/switch2/Moss Valley/Moss Valley.nup"); file("ROMs/switch2/Moss Valley/0100AAAA00000000-work/x")
        val games = finder.find(File(tmp.root, "ROMs"), null, main = true).games
        assertEquals(listOf("switch/Comet Racers/Comet Racers.nup"), relative(games["switch"]))
        assertEquals(listOf("switch2/Moss Valley/Moss Valley.nup"), relative(games["switch2"]))
    }

    @Test fun looseSwitchFilesStayTheSwitchsWithSwitch2Known() {
        for (e in listOf("nsp", "xci")) assertEquals(e, "switch", SystemNames.looseExtensions(platforms.filter { it.source == null })[e]?.id)
    }

    @Test fun loosePackagesSurviveUnrelatedDumpsInTheSameFolder() {
        file("ROMs/switch/Moss Valley.nup")
        file("ROMs/switch/0100AAAA00000000-work/ondevice/job.json")
        file("ROMs/switch/Fern [0100BBBB00000000][v0].nsp")
        file("ROMs/switch/Sky Relay.xci")
        val games = finder.find(File(tmp.root, "ROMs"), null, main = true).games.getValue("switch")
        assertEquals(3, games.size)
        assertEquals("0100AAAA00000000", games.single { it.nup }.titleId)
    }

    @Test fun loosePackagesStillMatchDumpsByNameOrTitleId() {
        file("ROMs/switch/Fern [0100BBBB00000000][v0].nsp")
        file("ROMs/switch/FERN.nup")
        file("ROMs/switch/Other Name.nup")
        file("ROMs/switch/Switch.xci")
        file("ROMs/switch/Moss Valley.nup")
        val games = finder.find(File(tmp.root, "ROMs"), null, main = true).games.getValue("switch")
        assertEquals(setOf("Other Name", "Moss Valley"), games.filter { it.nup }.map { it.stem }.toSet())
        val tagged = games.map { if (it.stem == "Other Name") it.copy(titleId = "0100BBBB00000000") else it }
        assertEquals("Moss Valley", GameFinder.withoutPackedTwins(tagged).single { it.nup }.stem)
    }

    @Test fun aPackageIsTheTwinOfADumpInAnotherRoot() {
        val sw = platforms.single { it.id == "switch" }
        val dump = Game(sw, File("/a/switch/Moss Valley.nsp"), "Moss Valley", null)
        val twin = Game(sw, File("/b/switch/Moss Valley/Moss Valley.nup"), "Moss Valley", null)
        val tagged = Game(sw, File("/a/switch/Fern [0400CCCC22220000].nsp"), "Fern", null)
        val byId = Game(sw, File("/b/switch/Fern/Fern.nup"), "Fern", null, titleId = "0400CCCC22220000")
        val alone = Game(sw, File("/b/switch/Comet/Comet.nup"), "Comet", null, titleId = "0400DDDD33330000")
        assertEquals(listOf(dump, tagged, alone), GameFinder.withoutPackedTwins(listOf(dump, twin, tagged, alone)))
        assertEquals(listOf(dump, tagged, alone), GameFinder.withoutPackedTwins(listOf(dump, tagged, byId, alone)))
        assertEquals(listOf(alone), GameFinder.withoutPackedTwins(listOf(alone)))
    }

    @Test fun aPackageInCapitalsIsStillTheTwinOfItsDump() {
        val sw = platforms.single { it.id == "switch" }
        val dump = Game(sw, File("/a/switch/Lantern Road II.nsp"), "Lantern Road II", null)
        val twin = Game(sw, File("/a/switch/LANTERN ROAD II/LANTERN ROAD II.nup"), "LANTERN ROAD II", null, titleId = "0100EEEE44440000")
        val other = Game(sw, File("/a/switch/LANTERN ROAD/LANTERN ROAD.nup"), "LANTERN ROAD", null, titleId = "0100FFFF55550000")
        assertEquals(listOf(dump, other), GameFinder.withoutPackedTwins(listOf(dump, twin, other)))
    }

    @Test fun updateAndDlcFoldersAreNeverGames() {
        assertTrue(GameFinder.notGames("switch-updates"))
        assertTrue(GameFinder.notGames("DLC"))
        assertTrue(GameFinder.notGames("Patches (3DS)"))
        assertFalse(GameFinder.notGames("Switch"))
        assertFalse(GameFinder.notGames("Puzzle games"))
    }
}
