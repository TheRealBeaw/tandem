package io.github.zahakj.tandem.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.AndroidApps
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.OtherApps
import io.github.zahakj.tandem.Platform
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.data.SystemPrefs

/*
 * "Other app…": the user's own apps as a grid, for a game (from the emulator picker) or for a whole system (from
 * its page's Emulators), so it plays in a port or in an emulator Tandem doesn't list. OtherApps.kt holds the rules.
 */

object OtherAppPicker {
    internal const val ROUTE = "otherapp"

    /** What the app is picked for: one game, or every game of a system. */
    sealed interface For {
        data class OneGame(val game: Game) : For
        data class System(val platform: Platform) : For
    }

    var open by mutableStateOf<For?>(null)
        private set

    fun open(g: Game) { open = For.OneGame(g) }

    fun open(p: Platform) { open = For.System(p) }

    fun close() { open = null; Nav.focusTick++ }

    /** The app already chosen there, to tick. */
    fun current(f: For): String? = OtherApps.packageOf(
        when (f) {
            is For.OneGame -> f.game.meta.emulator
            is For.System -> SystemPrefs.config(f.platform.id).player
        },
    )

    /** Makes [app] what [f] plays in. */
    fun pick(f: For, app: AndroidApps.App) {
        OtherApps.know(app.packageName, app.label)
        val id = OtherApps.id(app.packageName)
        when (f) {
            is For.OneGame -> {
                Store.update(f.game.key) { it.copy(emulator = id) }
                Toasts.show(Tx.s(R.string.menus_emu_now, f.game.title, app.label))
            }
            is For.System -> {
                SystemPrefs.updateSystem(f.platform.id) { it.copy(player = id) }
                Toasts.show(Tx.s(R.string.library_system_now_plays, app.label, f.platform.shortName))
            }
        }
    }
}

/** Place once in the app root, over the emulator picker and the system page. */
@Composable
fun OtherAppPickerOverlay() {
    val open = OtherAppPicker.open
    val f = rememberLatest(open)
    PanelGuard(open != null)
    InterceptButtons(open != null) { true }
    OverlayPanel(open != null, onClose = { OtherAppPicker.close() }) {
        val target = f ?: return@OverlayPanel
        val color = Palette.Sky
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PanelSurface(Modifier.width(maxWidth.coerceAtMost(720.dp)).heightIn(max = maxHeight)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlyphChip(Glyph.Gamepad, color, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(Tx.s(R.string.menus_emu_other_title), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            when (target) { is OtherAppPicker.For.OneGame -> target.game.title; is OtherAppPicker.For.System -> target.platform.name },
                            style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(Tx.s(R.string.menus_emu_other_note), style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(12.dp))
                    ButtonHint("A", Tx.s(R.string.common_choose), color)
                    Spacer(Modifier.width(12.dp))
                    ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
                }
                Spacer(Modifier.height(6.dp))
                AppGrid(OtherAppPicker.ROUTE, OtherAppPicker.current(target), color, side = FocusRoomSide, maxHeight = 420.dp) { app ->
                    if (app.packageName != OtherAppPicker.current(target)) OtherAppPicker.pick(target, app)
                    Sounds.toggle()
                    OtherAppPicker.close()
                }
            }
        }
    }
}
