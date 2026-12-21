@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.zahakj.tandem.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Library
import io.github.zahakj.tandem.Manuals
import io.github.zahakj.tandem.Privacy
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.RetroAchievements
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.LogoFit
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.launch
import java.io.File

/*
 * Pickers for a game's extras, opened from its edit screen (GameEdit.kt): a companion app for the other screen and the
 * RetroAchievements match. All of it lives in the game's GameMeta, so backups carry it.
 */

object GameExtras {
    fun setFit(g: Game, change: (LogoFit) -> LogoFit) {
        Store.update(g.key) { m -> m.copy(logoFit = change(m.logoFit ?: LogoFit()).tidy().takeUnless { it.isDefault }) }
    }

    fun setRa(g: Game, id: Int?) {
        Store.update(g.key) { it.copy(raId = id) }
        RetroAchievements.invalidate()
    }
}

/** Small badges for the details screen: the game has a companion app. */
@Composable
fun GameExtrasBadges(game: Game, chip: Modifier = Modifier) {
    if (game.meta.companionApp != null) Pill(Tx.s(R.string.library_extras_companion_badge), Palette.Sky, chip)
    // Built by Peanuts Native: Play starts it natively.
    if (io.github.zahakj.tandem.PeanutsNative.ready(game)) Pill(Tx.s(R.string.library_extras_native_badge), Palette.Mint, chip)
}

/** The same extras as words, for a line of facts ([gameFactsLine]). */
fun gameExtrasWords(game: Game): List<String> = listOfNotNull(
    game.meta.companionApp?.let { Tx.s(R.string.library_extras_companion_badge) },
    Tx.s(R.string.library_extras_native_badge).takeIf { io.github.zahakj.tandem.PeanutsNative.ready(game) },
)

// --- Companion app -------------------------------------------------------------------------------------------------

/** Installed apps to start with the game on the other screen. */
@Composable
fun CompanionAppPage(g: Game, routeKey: String, modifier: Modifier, done: () -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            Tx.s(R.string.library_extras_app_note),
            Modifier.padding(horizontal = 34.dp), style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        AppGrid("$routeKey:apps", g.meta.companionApp, Palette.Mint, side = 34.dp, maxHeight = 300.dp) { app ->
            Store.update(g.key) { it.copy(companionApp = app.packageName) }
            Toasts.show(Tx.s(R.string.library_extras_app_starts, app.label, g.title))
            done()
        }
    }
}

// --- RetroAchievements ---------------------------------------------------------------------------------------------

private fun askRaId(g: Game) {
    TextEntry.ask(Tx.s(R.string.library_ra_ask), g.meta.raId?.takeIf { it > 0 }?.toString().orEmpty()) { typed ->
        val t = typed.trim()
        if (t.isEmpty()) return@ask
        val n = t.toIntOrNull()?.takeIf { it > 0 }
        if (n == null) Toasts.show(Tx.s(R.string.library_ra_not_id))
        else { GameExtras.setRa(g, n); Toasts.show(Tx.s(R.string.library_ra_matched_id, n)) }
    }
}

/**
 * Candidates for the match. The only part of Edit details that may go online, and only once it is opened: the
 * console's public game list (cached for a week) when signed in, never for a hidden game.
 */
@Composable
fun AchievementsPage(g: Game, routeKey: String, modifier: Modifier, done: () -> Unit) {
    val hidden = Privacy.isHidden(g)
    val signedIn = RetroAchievements.enabled
    val supported = RetroAchievements.consoleId(g.platform.id) != null
    val found by produceState<List<RetroAchievements.Candidate>?>(null, g.key) {
        value = if (hidden || !signedIn || !supported) emptyList() else RetroAchievements.candidates(g) ?: emptyList()
    }
    val current = g.meta.raId ?: HomeStore.ra.matches[g.key]
    val currentTitle by produceState<String?>(null, g.key, current) {
        value = if (hidden || !signedIn || current == null || current <= 0) null else RetroAchievements.titleOf(g, current)
    }
    val key = "$routeKey:ra"
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val note = when {
            hidden -> Tx.s(R.string.library_ra_hidden)
            !signedIn -> Tx.s(R.string.library_ra_signed_out)
            !supported -> Tx.s(R.string.library_ra_unsupported, g.platform.name)
            current == null -> Tx.s(R.string.library_ra_not_matched)
            current == 0 -> Tx.s(R.string.library_ra_currently_none)
            else -> Tx.s(R.string.library_ra_currently, currentTitle ?: Tx.s(R.string.library_ra_game), current)
        }
        Text(note, Modifier.padding(horizontal = 34.dp), style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val list = found
        val state = rememberLazyListState()
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 300.dp).fadingEdges(state), state = state,
            contentPadding = PaddingValues(horizontal = 34.dp, vertical = FocusRoom), verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // The choices that need nothing from the network come first, and hold the focus while candidates load.
            item("type") { ActionRow(Tx.s(R.string.library_ra_type_long), Palette.Sky, key, "type", true) { askRaId(g); done() } }
            item("none") { ActionRow(Tx.s(R.string.library_ra_no), Palette.Peach, key, "none", false) { GameExtras.setRa(g, 0); done() } }
            item("auto") {
                ActionRow(Tx.s(R.string.library_ra_automatic), Palette.Lavender, key, "auto", false) {
                    GameExtras.setRa(g, null)
                    Toasts.show(Tx.s(R.string.library_ra_auto_from_now))
                    done()
                }
            }
            if (list == null) item("wait") {
                Text(Tx.s(R.string.library_ra_looking), Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
            } else if (list.isEmpty() && signedIn && supported && !hidden) item("empty") {
                Text(Tx.s(R.string.library_ra_no_close), Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
            }
            items(list.orEmpty(), key = { "c${it.id}" }) { c ->
                FocusCard(
                    Modifier.fillMaxWidth().takesFocus(key, "c${c.id}", false),
                    glow = Palette.Mint, shape = RoundedCornerShape(14.dp),
                    onClick = { GameExtras.setRa(g, c.id); Toasts.show(Tx.s(R.string.library_ra_matched, c.title)); done() },
                ) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(c.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall.forNames(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (c.byHash) { Pill(Tx.s(R.string.library_ra_same_file), Palette.Mint); Spacer(Modifier.width(6.dp)) }
                        if (c.id == current) { Pill(Tx.s(R.string.library_ra_current), Palette.Butter); Spacer(Modifier.width(6.dp)) }
                        Text("#${c.id}", style = MaterialTheme.typography.labelMedium, color = Palette.Muted, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(text: String, color: Color, key: String, id: String, first: Boolean, onClick: () -> Unit) {
    FocusCard(Modifier.fillMaxWidth().takesFocus(key, id, first), glow = color, shape = RoundedCornerShape(14.dp), onClick = onClick) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 9.dp), style = MaterialTheme.typography.titleSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

