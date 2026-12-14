package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.data.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEditPlanTest {
    private val none = emptySet<MediaKind>()
    private val all = GameEditPlan.SLOTS.toSet()

    @Test fun aGameWithoutArtOpensOnArtWithFindArtHighlighted() {
        assertEquals(GameEditPlan.FIND, GameEditPlan.artFocus(none, searching = false))
    }

    @Test fun aGameMissingOnePictureStillLeadsWithFindArt() {
        val noLogo = setOf(MediaKind.Box, MediaKind.Hero)
        assertEquals(GameEditPlan.FIND, GameEditPlan.artFocus(noLogo, searching = false))
    }

    @Test fun aGameWithItsArtOpensOnTheBoxTile() {
        assertEquals(GameEditPlan.slotId(MediaKind.Box), GameEditPlan.artFocus(all, searching = false))
    }

    @Test fun aSearchUnderWayKeepsTheHighlightOnFindArt() {
        assertEquals(GameEditPlan.FIND, GameEditPlan.artFocus(all, searching = true))
    }

    @Test fun onlyBoxHeroAndLogoHaveResults() {
        assertTrue(GameEditPlan.CORE.all(GameEditPlan::hasResults))
        assertTrue(listOf(MediaKind.Title, MediaKind.Gameplay, MediaKind.Video).none(GameEditPlan::hasResults))
    }

    /** Every action the game's Y menu, its More… page, Edit details and a game tile's edit screen had, by row id. */
    private val before = listOf(
        // Y menu, first page
        "play", "closegame", "fav", "status", "upnext", "week-reroll", "week-not", "week-elsewhere", "home", "native",
        "native-progress", "notes", "manual", "steam", "ra", "edit",
        // Y menu › More…
        "emu", "screen", "companion", "perfmode", "perffan", "perfhz", "art", "scrape", "hide", "sessions", "reset", "delete", "view",
        // Edit details: the fields, Unlock everything and the extras
        "f:title", "f:year", "f:genres", "f:developer", "f:publisher", "f:players", "f:description", "unlock",
        "companion-app", "ra-match", "manual-file", "logo",
        // A game tile's edit screen (TileEditor): its own rows, the rest were the game menu's
        "folder", "also", "out", "remove", "sortfolder", "shape", "corners", "resetlook", "options",
    )

    /** Old ids that are now a different row (or part of the Art section itself), and what took their place. */
    private val became = mapOf(
        "art" to "results", "week-elsewhere" to "status", "scrape" to "find", "companion-app" to "app", "ra-match" to "ramatch", "manual-file" to "manualfile",
        "logo" to "logofit", "options" to "edit",
    )

    @Test fun everyOldActionHasAHome() {
        for (id in before) {
            val now = became[id] ?: id
            val placed = now in GameEditPlan.MENU || GameEditPlan.of(now) != null || now == GameEditPlan.FIND
            assertTrue("$id has nowhere to go", placed)
        }
    }

    @Test fun theYMenuStaysShort() {
        // Play, Favorite, Status, Up next, Notes, Edit and View, plus rows that only show when they apply.
        val always = listOf("play", "fav", "status", "upnext", "notes", "edit", "view")
        assertTrue(GameEditPlan.MENU.containsAll(always))
        // Art lives in Edit game (its Art section), and Played it elsewhere is Status › Finished.
        assertTrue("art" !in GameEditPlan.MENU && "week-elsewhere" !in GameEditPlan.MENU)
        for (moved in listOf("emu", "screen", "companion", "hide", "delete", "reset", "sessions", "home", "native")) {
            assertTrue("$moved belongs in the edit screen", moved !in GameEditPlan.MENU)
            assertNotNull(GameEditPlan.of(moved))
        }
    }

    @Test fun rowsSortIntoSectionsInOrder() {
        val rows = listOf("delete", "f:year", "fav", "emu", "results", "f:title", "resetdetails", "hide", "status", "nonsense")
        val s = GameEditPlan.arrange(rows) { it }
        assertEquals(GameEditSection.entries.toList(), s.keys.toList())
        assertEquals(listOf("results"), s[GameEditSection.Art])
        assertEquals(listOf("f:title", "f:year"), s[GameEditSection.Details])
        assertEquals(listOf("emu"), s[GameEditSection.Play])
        assertEquals(listOf("fav", "status", "hide"), s[GameEditSection.Organize])
        assertEquals(listOf("resetdetails", "delete"), s[GameEditSection.Danger])
    }

    @Test fun artIsAlwaysThereAndEmptySectionsAreLeftOut() {
        val s = GameEditPlan.arrange(listOf("fav")) { it }
        assertEquals(listOf(GameEditSection.Art, GameEditSection.Organize), s.keys.toList())
    }
}
