package io.github.zahakj.tandem.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.BananaNative
import io.github.zahakj.tandem.Emulators
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.LaunchSpec
import io.github.zahakj.tandem.NupFiles
import io.github.zahakj.tandem.OtherApps
import io.github.zahakj.tandem.PeanutsNative
import io.github.zahakj.tandem.PlayerChoices
import io.github.zahakj.tandem.PlayerChoices.Does
import io.github.zahakj.tandem.PlayerChoices.Source
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx

/*
 * The emulator picker: A on a game's Emulator row (its Y card, or Edit › Play) opens every player that can run the
 * game as a list, instead of a value stepped through blind with Left and Right. Each row says what the player is,
 * what choosing it does, where it came from, and whether it is the default or this game's own choice; rows of one
 * app (Eden, and Eden through a resume helper) sit together. PlayerChoices.kt holds the rules.
 */

object EmulatorPicker {
    internal const val ROUTE = "emulatorpicker"

    var game by mutableStateOf<Game?>(null)
        private set

    fun open(g: Game) {
        FocusMemory.forget(ROUTE)
        game = g
    }

    fun close() { game = null; Nav.focusTick++ }

    /** The picker's rows for [g]. */
    fun options(g: Game): List<PlayerChoices.Option> {
        val ps = g.platform.playersFor(g)
        return PlayerChoices.options(ps, g.platform.defaultPlayerFor(g, ps), g.meta.emulator) {
            if (OtherApps.isOther(it)) OtherApps.takesFile(it.packageName, g) else PeanutsNative.plays(g, it.packageName)
        }
    }

    /** What [o] does, in words. */
    fun describe(o: PlayerChoices.Option, g: Game): String = Tx.s(when (o.does) {
        // "The only player" while no Banana-family app is there to play Switch 2 games too.
        Does.Native -> if (NupFiles.isSwitch2(g) && BananaNative.PACKAGES.none(Emulators::isInstalled)) R.string.menus_emu_does_switch2
            else R.string.menus_emu_does_native
        Does.NeedsPrepare -> R.string.menus_emu_does_prepare
        Does.NativeOrPrepare -> R.string.menus_emu_does_native_app
        Does.NativePort -> R.string.menus_emu_does_port
        Does.Resume -> R.string.menus_emu_does_resume
        Does.OwnMenu -> R.string.menus_emu_does_menu
        Does.OwnApp -> R.string.menus_emu_does_app
        Does.Start, Does.CocoonOnly -> R.string.menus_emu_does_start
    })

    fun sourceLabel(s: Source): String = Tx.s(when (s) {
        Source.BuiltIn -> R.string.menus_emu_src_builtin
        Source.Cocoon -> R.string.menus_emu_src_cocoon
        Source.Yours -> R.string.menus_emu_src_yours
        Source.Other -> R.string.menus_emu_src_other
    })

    /** Makes [o] [g]'s emulator; the default one clears the game's own choice, so it follows the system again. */
    fun pick(g: Game, o: PlayerChoices.Option) {
        io.github.zahakj.tandem.data.Store.update(g.key) { it.copy(emulator = if (o.isDefault) null else o.spec.name) }
        Toasts.show(Tx.s(R.string.menus_emu_now, g.title, o.name))
    }
}

/** Place once in the app root, over the game menus and the edit screen. */
@Composable
fun EmulatorPickerOverlay() {
    val open = EmulatorPicker.game
    val g = rememberLatest(open)
    PanelGuard(open != null)
    // Shoulder buttons, Y and the rest stay with the picker, not the menu or the edit screen under it.
    InterceptButtons(open != null) { true }
    OverlayPanel(open != null, onClose = { EmulatorPicker.close() }) {
        val game = g ?: return@OverlayPanel
        val rows = remember(game, game.meta.emulator, io.github.zahakj.tandem.Lang.revision.intValue) { EmulatorPicker.options(game) }
        val current = rows.firstOrNull { it.chosen } ?: rows.firstOrNull { it.isDefault }
        val keys = rows.indices.map { "e:$it" } + OTHER
        remember(open) {
            val at = rows.indexOf(current)
            if (open != null && at >= 0) FocusMemory.remember(EmulatorPicker.ROUTE, "e:$at")
        }
        val target = rememberFocusTarget(EmulatorPicker.ROUTE, keys)
        val color = Palette.Sky
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PanelSurface(Modifier.width(maxWidth.coerceAtMost(620.dp)).heightIn(max = maxHeight)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlyphChip(Glyph.Gamepad, color, 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(Tx.s(R.string.menus_game_emulator), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(game.title, style = MaterialTheme.typography.titleSmall.forNames(), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (NupFiles.isSwitch2(game)) Tx.s(R.string.menus_emu_note_switch2) else Tx.s(R.string.menus_emu_note_default, game.platform.name),
                            style = MaterialTheme.typography.bodySmall, color = Palette.Muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    ButtonHint("A", Tx.s(R.string.common_choose), color)
                    Spacer(Modifier.width(12.dp))
                    ButtonHint("B", Tx.s(R.string.common_back), Palette.Lavender)
                }
                Spacer(Modifier.height(6.dp))
                val list = rememberLazyListState()
                KeepInView(list, keys.indexOf(target))
                LazyColumn(
                    Modifier.weight(1f, fill = false).fadingEdges(list), state = list,
                    contentPadding = PaddingValues(horizontal = FocusRoomSide, vertical = FocusRoom),
                ) {
                    rows.forEachIndexed { i, o ->
                        val first = i == 0 || rows[i - 1].app != o.app
                        val group = rows.count { it.app == o.app } > 1
                        // A new app gets a little more room above it; an app with several profiles gets its name over them.
                        if (first && group) item(key = "h:$i") {
                            Text(
                                PlayerChoices.displayName(o.spec), Modifier.padding(start = 6.dp, top = if (i == 0) 0.dp else 10.dp, bottom = 4.dp),
                                style = MaterialTheme.typography.labelLarge, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        item(key = "e:$i") {
                            Box(Modifier.padding(top = if (first && !group && i > 0) 10.dp else 4.dp)) {
                                EmulatorRow(
                                    o, EmulatorPicker.describe(o, game), on = o == current, color,
                                    Modifier.takesFocus(EmulatorPicker.ROUTE, "e:$i", target == "e:$i"),
                                ) {
                                    if (o != current) EmulatorPicker.pick(game, o)
                                    Sounds.toggle()
                                    EmulatorPicker.close()
                                }
                            }
                        }
                    }
                    // Any app of the user's, for a port or an emulator this list doesn't have (OtherAppPicker.kt).
                    item(key = OTHER) {
                        Box(Modifier.padding(top = 10.dp)) {
                            OtherAppRow(color, Modifier.takesFocus(EmulatorPicker.ROUTE, OTHER, target == OTHER)) {
                                Sounds.toggle()
                                EmulatorPicker.close()
                                OtherAppPicker.open(game)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One player: its app's icon, its name and what it does, where it came from, and Default or This game. */
@Composable
private fun EmulatorRow(o: PlayerChoices.Option, does: String, on: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val warn = o.does == Does.NeedsPrepare
    FocusCard(modifier.fillMaxWidth().height(62.dp), glow = color, shape = RoundedCornerShape(16.dp), lifts = false, onClick = onClick) {
        Row(
            Modifier.fillMaxSize()
                .background(startGradient(listOf(color.copy(alpha = if (on) 0.28f else 0.08f), color.copy(alpha = if (on) 0.08f else 0.02f)), isRtl))
                .padding(start = rowIconInset, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                if (o.spec.component != LaunchSpec.ANY_APP) AppIcon(o.app, Modifier.size(40.dp)) else GlyphChip(Glyph.Gamepad, color, 40.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        o.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleSmall, color = if (on) color else Palette.Text,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    SourceTag(EmulatorPicker.sourceLabel(o.source))
                }
                Text(
                    does, style = MaterialTheme.typography.labelMedium, color = if (warn) Palette.Peach else Palette.Muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                o.chosen -> { Spacer(Modifier.width(8.dp)); ValueChip(Tx.s(R.string.menus_emu_chosen), Palette.Butter, maxWidth = 120.dp) }
                o.isDefault -> { Spacer(Modifier.width(8.dp)); ValueChip(Tx.s(R.string.menus_emu_default), Palette.Mint, maxWidth = 120.dp) }
            }
            if (on) { Spacer(Modifier.width(8.dp)); TickBadge(true, color, size = 20.dp) }
        }
    }
}

private const val OTHER = "e:other"

/** The last row: opens the user's apps, to play the game in one this list doesn't have. */
@Composable
private fun OtherAppRow(color: Color, modifier: Modifier, onClick: () -> Unit) {
    FocusCard(modifier.fillMaxWidth().height(62.dp), glow = color, shape = RoundedCornerShape(16.dp), lifts = false, onClick = onClick) {
        Row(
            Modifier.fillMaxSize().background(startGradient(listOf(color.copy(alpha = 0.08f), color.copy(alpha = 0.02f)), isRtl))
                .padding(start = rowIconInset, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphChip(Glyph.Plus, color, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(Tx.s(R.string.menus_emu_other), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    Tx.s(R.string.menus_emu_other_does), style = MaterialTheme.typography.labelMedium, color = Palette.Muted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Where a player came from, as a small quiet tag beside its name. */
@Composable
private fun SourceTag(text: String) {
    Text(
        text, Modifier.widthIn(max = 150.dp).background(Palette.Muted.copy(alpha = 0.14f), RoundedCornerShape(50)).padding(horizontal = 7.dp, vertical = 1.dp),
        style = MaterialTheme.typography.labelSmall, color = Palette.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}
