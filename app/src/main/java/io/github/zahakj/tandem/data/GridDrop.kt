package io.github.zahakj.tandem.data

/**
 * What letting go of a held item over another does, by touch or with the D-pad (the owner's rules): a swap by default;
 * rested there for [DWELL_MS] it goes into the folder under it, or makes a new folder of the two. A widget is only
 * ever swapped or refused. Plain values in, so it is tested without Android (GridDropTest).
 */
object GridDrop {
    /** How long the held item rests on another before a folder is armed (the ring fills over this time). */
    const val DWELL_MS = 900L

    enum class Action { NOTHING, SWAP, INTO_FOLDER, NEW_FOLDER, REFUSED }

    /** What a rest on [target] would arm: [Action.INTO_FOLDER], [Action.NEW_FOLDER], or null (nothing: it stays a swap). */
    fun dwellAction(held: Held, target: Target): Action? = when {
        held.widget || target.key == held.key || target.empty || target.widget -> null
        target.folderTakes -> Action.INTO_FOLDER
        // A tile on a tile; a folder isn't put in a new one with a tile (it can go into a folder instead).
        target.folder || held.folder || !target.gridHoldsFolders -> null
        else -> Action.NEW_FOLDER
    }

    /** What a drop does. [dwelled]: it rested on [target] for [DWELL_MS]; [swapFits]: the swap leaves no overlap. */
    fun decide(held: Held, target: Target?, dwelled: Boolean, swapFits: Boolean): Action {
        if (target == null || target.key == held.key) return Action.NOTHING
        if (dwelled) dwellAction(held, target)?.let { return it }
        return if (swapFits) Action.SWAP else Action.REFUSED
    }

    /** The item held: a widget, a folder or a tile. */
    data class Held(val key: String, val widget: Boolean = false, val folder: Boolean = false)

    /**
     * What is under it: an [empty] spot, a [widget], a [folder] ([folderTakes]: the held item may go in it), or a
     * tile. [gridHoldsFolders]: a new folder may be made on this grid (not past the deepest level).
     */
    data class Target(
        val key: String, val empty: Boolean = false, val widget: Boolean = false, val folder: Boolean = false,
        val folderTakes: Boolean = false, val gridHoldsFolders: Boolean = true,
    )
}
