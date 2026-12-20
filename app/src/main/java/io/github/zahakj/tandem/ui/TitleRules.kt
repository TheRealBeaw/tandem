package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.data.ExtrasStore
import io.github.zahakj.tandem.data.Store

/**
 * Every kind of place a name can sit under a tile or a card. A layout never decides on its own whether names show:
 * it names its spot and asks [Titles] (issue #66: the icon grid's folders wrote names under every tile whatever
 * the settings said, because they always asked for the label themselves). TitleRulesTest keeps it that way.
 */
enum class TitleSpot {
    /** A game's card in a game list: the Grid view of a system, collection or folder, as a page or popup. Game titles. */
    GameList,
    /** A tile on the icon grid's home, any size (a big tile's name over its art too). Icon names › Always. */
    IconGridHome,
    /** A tile in a folder opened on the icon grid (a system arranged as a folder too), popup or fullscreen. Icon names › Always. */
    IconGridFolder,
    /** A fixed-size card in a home row (Shelves, Console, stats): the name is in the details beside it, never under. */
    HomeRow,
    /** A picker (Add to home, search results, choosing games): always named, to tell things apart while choosing. */
    Picker,
}

object Titles {
    /** Icon names: under every tile, beside Pip for the highlighted one, or none. */
    const val ALWAYS = "always"
    const val FOCUS = "focus"
    const val OFF = "off"

    /** The two settings names follow: Game titles (Home & layout) and Icon names (Icon grid). */
    data class Prefs(val gameTitles: Boolean, val iconNames: String)

    fun iconNames(gridLabels: Boolean, focusLabels: Boolean): String = if (gridLabels) ALWAYS else if (focusLabels) FOCUS else OFF

    /** The settings now. */
    fun prefs(): Prefs = Prefs(Store.settings.showTitles, iconNames(Store.settings.look.gridLabels, ExtrasStore.settings.focusLabels))

    /** Whether a tile at [spot] shows its name under it (or, a big tile, over its art). */
    fun under(spot: TitleSpot, p: Prefs = prefs()): Boolean = when (spot) {
        TitleSpot.GameList -> p.gameTitles
        TitleSpot.IconGridHome, TitleSpot.IconGridFolder -> p.iconNames == ALWAYS
        TitleSpot.HomeRow -> false
        TitleSpot.Picker -> true
    }

    /**
     * What the Game titles switch shows: on the icon grid, whether names show there (so it never says Off while
     * names show, as in issue #66); elsewhere the setting itself.
     */
    fun gameTitlesShown(iconGrid: Boolean, p: Prefs = prefs()): Boolean = if (iconGrid) under(TitleSpot.IconGridHome, p) else p.gameTitles

    /**
     * Game titles switched [on]: names under game cards, and on the icon grid too (Icon names › Always, or Off), so
     * one switch turns names off everywhere. Returns the new (showTitles, gridLabels); the highlighted name beside Pip
     * (Icon names › Highlighted) is not under a tile and stays as it was.
     */
    fun switchGameTitles(on: Boolean): Pair<Boolean, Boolean> = on to on

    /** Icon names chosen [names]: Game titles follows (on with Always), so the two never disagree. */
    fun gameTitlesFor(names: String): Boolean = names == ALWAYS

    /** Switches Game titles [on] or off everywhere (game lists and the icon grid). */
    fun setGameTitles(on: Boolean) {
        val (titles, labels) = switchGameTitles(on)
        Store.updateSettings { it.copy(showTitles = titles, look = it.look.copy(gridLabels = labels)) }
    }
}
