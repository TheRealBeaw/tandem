package io.github.zahakj.tandem.audio

import android.view.KeyEvent

/**
 * The volume keys on a handheld with two volumes. AYN's Thor has Android's media volume, and its own bottom-screen
 * level (`secondary_screen_volume_level`, 0..15) for every app GameAssistant plays at the bottom screen's volume
 * ([FocusHold]): Tandem's companion and Monitor while a game runs on top, and whatever app sits down there. Android
 * moves only the media volume, so the keys turned the game up and left Tandem where it was. [Follower] moves the
 * bottom level by the same share of its range with each press, so the keys turn everything up or down, and the two
 * volume sliders in the Monitor's Controls still set the screens apart. Pure, so it is unit tested.
 */
object DualVolume {
    /** +1 for volume up, -1 for down, 0 for any other key (mute too: it isn't a step). */
    fun direction(keyCode: Int): Int = when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP -> 1
        KeyEvent.KEYCODE_VOLUME_DOWN -> -1
        else -> 0
    }

    /**
     * Whether the bottom level went from [before] to [now] by someone else's hand: AYN's own assistant, which may
     * already move it for a key, or the player in AYN's panel. Tandem's own last write ([wrote]) doesn't count.
     */
    fun movedByOthers(before: Int, now: Int, wrote: Int?): Boolean = now != before && now != wrote

    /**
     * How many steps the bottom follows for a run of [presses]: as far as Android's media volume really moved, from
     * [mediaBefore] to [mediaNow]. A press can move it not at all (AYN's first press only shows its volume panel, and
     * one at either end has nowhere to go): then the bottom stays too. The presses only when the volume can't be read.
     */
    fun steps(presses: Int, mediaBefore: Int?, mediaNow: Int?): Int =
        if (mediaBefore == null || mediaNow == null) presses else mediaNow - mediaBefore

    /**
     * One press seen once. The same press reaches Tandem's key service and then Tandem's window when it has the
     * focus (a copy, with the same key, down time and repeat count): only the first counts.
     */
    class Once {
        private val recent = ArrayDeque<Triple<Int, Long, Int>>()

        @Synchronized
        fun first(keyCode: Int, downTime: Long, repeatCount: Int): Boolean {
            val k = Triple(keyCode, downTime, repeatCount)
            if (k in recent) return false
            recent.addLast(k)
            if (recent.size > 8) recent.removeFirst()
            return true
        }
    }

    /**
     * The bottom level after a run of key presses. A press moves the top volume one step of [topMax]; the bottom
     * moves the same share of [bottomMax], and what doesn't make a whole step is kept for the next press in the same
     * direction (a top range of 25 moves the bottom 3 steps every 5 presses).
     */
    class Follower(private val bottomMax: Int) {
        /** What is kept, in parts of a step: presses × [bottomMax], counted against the top range. */
        private var carry = 0
        private var lastDir = 0

        /** The level after [steps] presses (positive up, negative down) from [bottom]. */
        fun next(bottom: Int, steps: Int, topMax: Int): Int {
            if (steps == 0 || topMax <= 0 || bottomMax <= 0) return bottom
            val dir = if (steps > 0) 1 else -1
            if (dir != lastDir) { carry = 0; lastDir = dir }
            carry += steps * bottomMax
            val whole = carry / topMax
            carry -= whole * topMax
            val to = bottom + whole
            // Pushed against the end it moves to: nothing more to keep.
            if ((dir > 0 && to >= bottomMax) || (dir < 0 && to <= 0)) carry = 0
            return to.coerceIn(0, bottomMax)
        }
    }
}
