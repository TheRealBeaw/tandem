package io.github.zahakj.tandem.data

import io.github.zahakj.tandem.data.GridDrop.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * A rest on a folder on the owner's home grid puts the item in it: plain folders ("folder:cocoon-7") and systems
 * arranged as folders, which show as their system tile ("s:gb" opens the "Game Boy" folder). Only a plain tile makes a
 * new folder.
 */
class GridDropFolderTest {
    private val c = IconGridConfig(
        order = listOf("col:week", "tandem:settings", "s:gb", "s:gbc", "folder:cocoon-7", "folder:cocoon-11"),
        folders = listOf(
            HomeFolder("cocoon-7", "Emulators", listOf("app:org.azahar_emu.azahar")),
            HomeFolder("cocoon-11", "Apps", listOf("app:com.discord")),
            HomeFolder("mw0rkbe8318", "Game Boy", system = "gb"),
        ),
        lanes = 3, version = GridTree.SHORTCUTS,
    )

    /** What a rest of [held] on [key] arms, worked out as the grid does (GridDrag.targetOf). */
    private fun rest(held: String, key: String): Action? {
        val fid = GridTree.folderOfTile(c, key)
        val target = GridDrop.Target(
            key, folder = fid != null, folderTakes = fid != null && GridTree.canNest(c, held, fid), gridHoldsFolders = GridTree.canHoldFolder(c, null),
        )
        return GridDrop.dwellAction(GridDrop.Held(held, folder = GridTree.folderId(held) != null), target)
    }

    @Test
    fun aFolderTileIsAFolder() {
        assertEquals("cocoon-7", GridTree.folderOfTile(c, "folder:cocoon-7"))
        assertEquals("mw0rkbe8318", GridTree.folderOfTile(c, "s:gb"))
        // A system not arranged as a folder is a plain tile.
        assertNull(GridTree.folderOfTile(c, "s:gbc"))
        assertNull(GridTree.folderOfTile(c, "tandem:settings"))
    }

    @Test
    fun settingsRestedOnAFolderGoesIn() {
        assertEquals(Action.INTO_FOLDER, rest("tandem:settings", "folder:cocoon-7"))
        assertEquals(Action.INTO_FOLDER, rest("tandem:settings", "folder:cocoon-11"))
        assertEquals(Action.INTO_FOLDER, rest("tandem:settings", "s:gb"))
        assertEquals(Action.INTO_FOLDER, rest("folder:cocoon-11", "folder:cocoon-7"))
    }

    @Test
    fun onlyAPlainTileMakesANewFolder() {
        assertEquals(Action.NEW_FOLDER, rest("tandem:settings", "s:gbc"))
        assertEquals(Action.NEW_FOLDER, rest("tandem:settings", "col:week"))
    }
}
