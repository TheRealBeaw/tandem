package io.github.zahakj.tandem.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.LaunchSpec
import io.github.zahakj.tandem.Launcher
import io.github.zahakj.tandem.PlayerTrust
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx

/**
 * A launch waiting for the user to say yes to a player Tandem hasn't started before, from a platform file in ROMs/
 * (LaunchGuard.kt): such a file can be written by any app with storage access. Yes starts the game and isn't asked
 * again for that player; B or Cancel starts nothing.
 */
class PlayerAsk(val ctx: Context, val game: Game, val bottom: Boolean?, val spec: LaunchSpec, val id: Int) {
    companion object {
        const val ROUTE = "playerask"
    }
}

/** Placed in [LaunchOverlay], so it shows wherever the library is drawn. */
@Composable
internal fun PlayerAskPanel() {
    val ask = LaunchFx.playerAsk
    val shown = rememberLatest(ask)
    val cancel: () -> Unit = { LaunchFx.endPlayerAsk() }
    PanelGuard(ask != null)
    OverlayPanel(ask != null, onClose = cancel) {
        val a = shown ?: return@OverlayPanel
        val target = rememberFocusTarget(PlayerAsk.ROUTE, listOf("cancel", "allow"))
        PanelSurface(Modifier.widthIn(min = 380.dp, max = 620.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pip(60.dp, mood = 3)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(Tx.s(R.string.play_player_kicker), style = MaterialTheme.typography.labelMedium, color = Palette.Peach, maxLines = 1)
                    Text(Tx.s(R.string.play_player_title, a.game.title, a.spec.name), style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.height(10.dp))
            val custom = a.spec.origin == io.github.zahakj.tandem.CustomLaunch.ORIGIN
            Text(if (custom) Tx.s(R.string.play_player_body_custom) else Tx.s(R.string.play_player_body, a.spec.name), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, maxLines = 4, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(a.spec.component, style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Cancel first: the safe choice has the focus.
                AskButton(Tx.s(R.string.play_close_cancel), Palette.Lavender, Modifier.takesFocus(PlayerAsk.ROUTE, "cancel", target == "cancel"), onClick = cancel)
                AskButton(Tx.s(R.string.play_player_allow), Palette.Mint, Modifier.takesFocus(PlayerAsk.ROUTE, "allow", target == "allow")) {
                    cancel()
                    PlayerTrust.allow(a.ctx, a.spec)
                    Launcher.launch(a.ctx, a.game, a.bottom)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ButtonHint("A", Tx.s(R.string.common_choose), Palette.Mint)
                ButtonHint("B", Tx.s(R.string.play_close_cancel), Palette.Lavender)
            }
        }
    }
}

@Composable
private fun AskButton(text: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    FocusCard(modifier.height(42.dp).widthIn(max = 300.dp), glow = color, shape = RoundedCornerShape(21.dp), onClick = onClick) {
        Box(Modifier.fillMaxHeight().background(color.copy(alpha = 0.22f)).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
