package io.github.zahakj.tandem

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * For checking Tandem on a handheld from a computer (the middle-button matrix, docs/guide/building.md): starts a game
 * by its library key exactly as Tandem's Play does, with its companion, so a script never has to steer the library
 * with the controller (where a misplaced press can start the wrong game). Only the shell can send it: the receiver
 * asks for DUMP, which apps don't get.
 *
 * With another game running it asks before closing it, as Play does: the log then says "Waiting to start", and the
 * answer is given on the handheld.
 *
 *     adb shell am broadcast -a io.github.zahakj.tandem.TEST_LAUNCH -n io.github.zahakj.tandem/.TestLaunch --es key 'switch/Splatoon Raiders'
 */
class TestLaunch : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val key = intent.getStringExtra("key") ?: return
        // By its key, else by its title (a key read from an older library file may have moved).
        val game = Libraries.byKey(key) ?: Libraries.games.firstOrNull { it.title.equals(key.substringAfterLast('/').substringBeforeLast('.'), ignoreCase = true) }
        if (game == null) { Log.w("Tandem", "Test launch: no game ${LogSafe.game(key)}"); resultCode = 1; return }
        Log.i("Tandem", "Test launch: ${LogSafe.game(key)}")
        Launcher.launch(ctx, game)
    }
}
