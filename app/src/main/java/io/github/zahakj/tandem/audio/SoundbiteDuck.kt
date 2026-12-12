package io.github.zahakj.tandem.audio

import kotlin.math.abs

/**
 * How far the menu music steps back while a game's soundbite plays (GameSoundbites): down quickly, so the clip's
 * first notes are clear, and back up gently once it ends, so the music swells back rather than jumping. One step
 * per 40 ms tick; pure, so it is unit tested.
 */
object SoundbiteDuck {
    /** The music's level under a soundbite. */
    const val LEVEL = 0.2f
    private const val DOWN = 0.2f // four ticks, 160 ms
    private const val UP = 0.04f // twenty ticks, 800 ms

    fun target(ducked: Boolean) = if (ducked) LEVEL else 1f

    /** The level one tick after [level], heading for [target]. */
    fun next(level: Float, ducked: Boolean): Float {
        val want = target(ducked)
        val stepped = if (level > want) level - DOWN else level + UP
        // Within a hair of the target (float steps never add up exactly): land on it.
        return if (abs(stepped - want) < 1e-4f || (level > want) != (stepped > want)) want else stepped
    }
}
