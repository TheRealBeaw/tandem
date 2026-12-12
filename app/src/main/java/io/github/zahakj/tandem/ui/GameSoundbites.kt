package io.github.zahakj.tandem.ui

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import io.github.zahakj.tandem.MainActivity
import io.github.zahakj.tandem.Screensaver
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.data.SoundbiteCache
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import java.io.File

private fun blocked(): Boolean {
    val topLayer = Layers.top
    val inFolder = topLayer != null && topLayer === GameSoundbites.folderLayer
    // HomeFolderPanel uses one PanelGuard while its own game tiles have focus.
    val folderGuard = if (inFolder && IconGrid.openFolder != null) 1 else 0
    return Selection.held || Nav.hasOverlay(ignoredPanels = folderGuard) ||
        Screensaver.active || (topLayer != null && !inFolder)
}

@Composable
internal fun GameSoundbiteEffect(activity: MainActivity) {
    val look = Store.settings.look
    if (!look.gameSoundbites || look.gameSoundbiteVolume <= 0f) return
    LaunchedEffect(activity, look.gameSoundbiteDelayMs, look.gameSoundbiteVolume) {
        activity.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                snapshotFlow {
                    if (blocked()) null
                    else (Selection.current as? Selected.GameItem)?.game?.key
                }.collectLatest { key ->
                    GameSoundbites.stop()
                    if (key == null) return@collectLatest
                    val ticket = GameSoundbites.generation
                    delay(look.gameSoundbiteDelayMs.coerceIn(0, 2000).toLong())
                    val file = withContext(Dispatchers.IO) {
                        SoundbiteCache.file(activity.applicationContext, key).takeIf(File::isFile)
                    } ?: return@collectLatest
                    if (ticket == GameSoundbites.generation &&
                        (Selection.current as? Selected.GameItem)?.game?.key == key &&
                        !blocked()) {
                        GameSoundbites.play(file, look.gameSoundbiteVolume)
                        delay(30_000)
                        if (ticket == GameSoundbites.generation) GameSoundbites.stop()
                    }
                }
            } finally {
                GameSoundbites.stop()
            }
        }
    }
}

/** One asynchronous local player for the library, released between previews and on launch. */
internal object GameSoundbites {
    var folderLayer by androidx.compose.runtime.mutableStateOf<Any?>(null)
    private var player: MediaPlayer? = null
    var generation = 0L
        private set

    fun stop() {
        generation++
        val old = player
        player = null
        old?.release()
        Music.soundbite(false)
    }

    fun play(file: File, volume: Float) {
        player?.release() // never two at once, whoever forgot to stop the last
        val next = MediaPlayer()
        player = next
        try {
            next.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            next.setDataSource(file.path)
            next.setOnPreparedListener {
                if (player === it) {
                    val gain = volume.coerceIn(0f, 1f)
                    it.setVolume(gain, gain)
                    it.start()
                    Music.soundbite(true)
                }
            }
            next.setOnCompletionListener { if (player === it) stop() }
            next.setOnErrorListener { failed, _, _ ->
                if (player === failed) stop()
                true
            }
            next.prepareAsync()
        } catch (_: Exception) {
            if (player === next) stop()
        }
    }
}
