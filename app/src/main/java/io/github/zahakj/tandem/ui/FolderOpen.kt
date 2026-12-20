package io.github.zahakj.tandem.ui

import io.github.zahakj.tandem.data.Store

/**
 * How a folder opens, in one place (issue #67). On the icon grid, Icon grid › Folders open decides alone: Over the
 * grid is the rounded panel, Full page fills the whole screen edge to edge. Before, a system arranged as a folder
 * always opened the rounded panel and Home & layout's Open folders could override the grid's choice, so Full page
 * looked the same as Over the grid. Elsewhere Home & layout › Open folders decides (popup, fullscreen or a page).
 */
object FolderOpen {
    const val POPUP = "popup"
    const val FULLSCREEN = "fullscreen"
    const val PAGE = "page"

    /** The style now, from the settings. */
    fun style(): String = Store.settings.look.let { style(it.homeLayout, it.gridFolders, it.folderPopup, it.fullscreenFolders) }

    fun style(homeLayout: String, gridFolders: String, folderPopup: Boolean, fullscreenFolders: Boolean): String = when {
        homeLayout == "grid" -> if (gridFolders == FULLSCREEN) FULLSCREEN else POPUP
        folderPopup -> POPUP
        fullscreenFolders -> FULLSCREEN
        else -> PAGE
    }

    /** Whether folder panels fill the screen now: no margin, no rounded corners, no grid showing round them. */
    val fullscreen: Boolean get() = style() == FULLSCREEN
}
