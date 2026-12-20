package io.github.zahakj.tandem.ui

import androidx.annotation.StringRes
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.data.MediaKind

/*
 * The sections of a game's edit screen (GameEdit.kt), which of its rows goes in which, and where the screen opens.
 * Plain Kotlin, so it is unit tested (GameEditPlanTest): every action the game's Y menu, its More… page, the old
 * Edit details popup and a game tile's edit screen had must still be somewhere, on the short Y menu or in a section.
 */

/** One section of the game's edit screen, in the order L1 / R1 step through them. */
enum class GameEditSection(@StringRes val label: Int, @StringRes val blurb: Int) {
    /** Its pictures: Find art, the two screens and the picture each shows, the box art, hero, logo, screenshots and video, the logo's size and place, the tile's shape. */
    Art(R.string.library_gedit_art, R.string.library_gedit_art_blurb),
    /** What it is: name, year, genres, credits, players, rating, description, its manual and achievements match. */
    Details(R.string.library_gedit_details, R.string.library_gedit_details_blurb),
    /** How it starts: the emulator, the screen, the other screen while it plays, performance. */
    Play(R.string.library_gedit_play, R.string.library_gedit_play_blurb),
    /** Where it lives and how it counts: favourite, status, Up next, the home grid and its folders, hiding, notes. */
    Organize(R.string.library_gedit_organize, R.string.library_gedit_organize_blurb),
    /** What can't be taken back (or only by Undo): reset details, reset play history, delete. */
    Danger(R.string.library_gedit_danger, R.string.library_gedit_danger_blurb),
}

object GameEditPlan {
    /** The art the Art section shows as tiles, in order. */
    val SLOTS: List<MediaKind> = listOf(MediaKind.Box, MediaKind.Hero, MediaKind.Logo, MediaKind.Title, MediaKind.Gameplay, MediaKind.Video)

    /** The pictures every game wants, and the only kinds the artwork search has results for. */
    val CORE: List<MediaKind> = listOf(MediaKind.Box, MediaKind.Hero, MediaKind.Logo)

    /** Focus key of the Find art card. */
    const val FIND = "find"

    fun slotId(k: MediaKind) = "slot:${k.name}"

    /** True when a search can offer pictures of this kind ("Choose from results"). */
    fun hasResults(k: MediaKind) = k in CORE

    /** True while the game lacks any of box art, hero or logo: Find art is the thing to do. */
    fun needsArt(present: Set<MediaKind>) = CORE.any { it !in present }

    /**
     * Where the Art section's highlight starts: on Find art while a picture is missing or a search for this game
     * is under way, otherwise on the box art tile.
     */
    fun artFocus(present: Set<MediaKind>, searching: Boolean): String =
        if (searching || needsArt(present)) FIND else slotId(MediaKind.Box)

    /** Stays on the game's Y menu (Overlays.kt GameMenu): what you do to a game, not what you change about it. */
    val MENU: Set<String> = setOf(
        "play", "closegame", "fav", "status", "upnext", "week-reroll", "week-not",
        "notes", "manual", "steam", "ra", "edit", "view",
    )

    private val ART = setOf("results", "logofit", "shape", "corners", "resetlook")
    private val DETAILS = setOf("unlock", "manualfile", "ramatch")
    private val PLAY = setOf("emu", "launch", "screen", "companion", "app", "appclose", "perfmode", "perffan", "perfhz", "native", "native-progress")
    private val ORGANIZE = setOf("fav", "status", "upnext", "home", "hide", "notes", "sessions", "folder", "also", "out", "remove", "sortfolder")
    private val DANGER = setOf("resetdetails", "reset", "delete")

    /** The section a row (by [MenuAction.id]) belongs in; a field ("f:title") is a detail. Null: not a row of this screen. */
    fun of(id: String): GameEditSection? = when {
        id.startsWith("f:") || id in DETAILS -> GameEditSection.Details
        id in ART -> GameEditSection.Art
        id in PLAY -> GameEditSection.Play
        id in ORGANIZE -> GameEditSection.Organize
        id in DANGER -> GameEditSection.Danger
        else -> null
    }

    /**
     * Rows sorted into their sections, in section order and in [ORDER] inside each. Art is always there (it has the
     * Find art card and the tiles even with no rows); every other section only when it has rows.
     */
    fun <T> arrange(rows: List<T>, id: (T) -> String): Map<GameEditSection, List<T>> {
        val by = LinkedHashMap<GameEditSection, MutableList<T>>()
        for (s in GameEditSection.entries) by[s] = ArrayList()
        for (r in rows) by.getValue(of(id(r)) ?: continue).add(r)
        val out = LinkedHashMap<GameEditSection, List<T>>()
        for ((s, list) in by) if (s == GameEditSection.Art || list.isNotEmpty()) out[s] = list.sortedBy { rank(id(it)) }
        return out
    }

    /** Where a row sorts within its section: what you change most first, what takes something away last. */
    fun rank(id: String): Int {
        val i = ORDER.indexOf(id)
        return if (i < 0) ORDER.size else i
    }

    private val ORDER = listOf(
        // Art
        "results", "logofit", "shape", "corners", "resetlook",
        // Details: the fields as Edit details had them, then the extras
        "f:title", "f:year", "f:genres", "f:developer", "f:publisher", "f:players", "f:rating", "f:description", "unlock",
        "manualfile", "ramatch",
        // Play
        "emu", "launch", "native", "native-progress", "screen", "companion", "app", "appclose", "perfmode", "perffan", "perfhz",
        // Organize
        "fav", "status", "upnext", "notes", "home", "folder", "also", "out", "sortfolder", "hide", "sessions", "remove",
        // Danger
        "resetdetails", "reset", "delete",
    )
}
