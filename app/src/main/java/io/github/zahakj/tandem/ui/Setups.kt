package io.github.zahakj.tandem.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.zahakj.tandem.MainActivity
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.HomeSettings
import io.github.zahakj.tandem.data.HomeStore
import io.github.zahakj.tandem.data.SavedSetup
import io.github.zahakj.tandem.data.SetupRules
import io.github.zahakj.tandem.data.SetupStore
import io.github.zahakj.tandem.data.Settings
import io.github.zahakj.tandem.data.Store
import io.github.zahakj.tandem.data.WidgetConfig
import io.github.zahakj.tandem.data.WidgetStore

/*
 * Setups: whole homes to switch between, as a gallery on Look & feel. First a card that saves the home as it is now,
 * then your saved setups, then the four starting points of the first-run welcome (Presets.kt), which used to show
 * only there. Each card is a live miniature of the home it brings, in its own theme. A puts one on, A on it again
 * goes back (Presets do the same); holding A on a saved one saves over it or removes it.
 */

object Setups {
    private class Snapshot(val settings: Settings, val home: HomeSettings, val widgets: WidgetConfig)

    /** The saved setup put on last, while A on it can still take it off. */
    var wearing by mutableStateOf<String?>(null)
        private set
    private var before: Snapshot? = null

    const val NEW_KEY = "setup:new"
    fun key(s: SavedSetup) = "setup:${s.id}"
    fun presetKey(p: LookPreset) = "preset:${p.id}"

    /** The gallery's focus keys, in order. */
    fun keys(): List<String> = listOf(NEW_KEY) + SetupStore.setups.map(::key) + Presets.all.map(::presetKey)

    private fun refresh(ctx: Context) {
        (ctx as? MainActivity)?.applyScreenRoles()
        Music.refresh()
        Sounds.refreshFiles()
        SetArt.warmLibrary()
    }

    /** A on a saved setup: puts it on, or goes back when it is the one just put on. */
    fun press(ctx: Context, s: SavedSetup) {
        if (wearing == s.id) { undo(ctx); return }
        // One undo at a time: a starting point put on before this one is no longer the thing A takes back.
        Presets.forgetUndo()
        if (wearing == null) before = Snapshot(Store.allSettings, HomeStore.settings, WidgetStore.config)
        io.github.zahakj.tandem.data.Backups.auto(ctx, "Setup") // tx-ok: the reason is saved with the backup
        val (settings, home, widgets) = SetupRules.restore(s, Store.allSettings, HomeStore.settings, WidgetStore.config)
        Store.updateSettings { settings }
        HomeStore.updateSettings { home }
        WidgetStore.update { widgets }
        wearing = s.id
        refresh(ctx)
        Sounds.confirm()
        Toasts.show(Tx.s(R.string.look_preset_on, s.name))
    }

    private fun undo(ctx: Context) {
        val b = before ?: return
        Store.updateSettings { b.settings }
        HomeStore.updateSettings { b.home }
        WidgetStore.update { b.widgets }
        wearing = null
        before = null
        refresh(ctx)
        Sounds.undo()
        Toasts.show(Tx.s(R.string.look_preset_undone))
    }

    /** Forgets the undo (a starting point was put on since). */
    fun forgetUndo() { wearing = null; before = null }

    /** Asks for a name, then saves the home as it is now under it. */
    fun saveNew() {
        val taken = SetupStore.setups.map { it.name }
        val suggested = SetupRules.freeName(Tx.s(R.string.setups_default_name), taken) { Tx.s(R.string.setups_default_numbered, it) }
        TextEntry.ask(Tx.s(R.string.setups_name_ask), suggested) { text ->
            val name = text.trim().ifEmpty { suggested }
            val s = SetupRules.capture(SetupStore.newId(), name, System.currentTimeMillis(), Store.allSettings, HomeStore.settings, WidgetStore.config)
            SetupStore.update { it + s }
            FocusMemory.remember(Route.Appearance.key, key(s))
            Nav.focusTick++
            Sounds.confirm()
            Toasts.show(Tx.s(R.string.setups_saved, name))
        }
    }

    /** Hold A on a saved setup: save the home as it is now over it, or remove it. */
    fun manage(s: SavedSetup) {
        Confirm.ask(
            s.name, Tx.s(R.string.setups_manage_detail), Tx.s(R.string.setups_manage_save),
            alt = Tx.s(R.string.setups_manage_remove),
            altAction = {
                SetupStore.update { list -> list.filter { it.id != s.id } }
                if (wearing == s.id) { wearing = null; before = null }
                Toasts.show(Tx.s(R.string.setups_removed, s.name))
            },
        ) {
            val now = SetupRules.capture(s.id, s.name, System.currentTimeMillis(), Store.allSettings, HomeStore.settings, WidgetStore.config)
            SetupStore.update { list -> list.map { if (it.id == s.id) now else it } }
            Toasts.show(Tx.s(R.string.setups_saved_over, s.name))
        }
    }

    /** True when the home looks as [s] does right now. */
    fun inUse(s: SavedSetup): Boolean = SetupRules.matches(s, Store.allSettings, HomeStore.settings, WidgetStore.config)

    /** What a setup brings, in a few words: "Icon grid · Paper · 6 dock apps · 3 widgets". */
    fun holds(s: SavedSetup): String = listOfNotNull(
        HomeLayouts.firstOrNull { it.first == s.look.homeLayout }?.second?.substringBefore(" ("),
        Themes.byId(s.look.theme)?.name,
        if (!s.showDock) Tx.s(R.string.setups_no_dock) else s.dock?.size?.let { Tx.p(R.plurals.setups_dock_apps, it) },
        (s.widgets ?: WidgetStore.DEFAULT_WIDGETS).size.takeIf { s.widgetsOnHome }?.let { Tx.p(R.plurals.setups_widgets, it) },
    ).joinParts()
}

/** The Setups gallery: save this one, yours, then the starting points. */
@Composable
fun SetupsRow(routeKey: String, target: String?, onFocusKey: (String) -> Unit) {
    val ctx = LocalContext.current
    val saved = SetupStore.setups
    GalleryRow("setups", Setups.keys(), target) {
        item(key = Setups.NEW_KEY) {
            val key = Setups.NEW_KEY
            FocusCard(
                Modifier.width(SetupCardWidth).height(SetupCardHeight).galleryItem(key).takesFocus(routeKey, key, key == target),
                glow = Palette.Mint, shape = RoundedCornerShape(18.dp),
                onFocus = { onFocusKey(key) }, onClick = { Setups.saveNew() },
            ) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                        // The home as it is now, under a big plus: this is what gets saved.
                        LayoutPreview(Store.allSettings.look.homeLayout, Modifier.fillMaxSize(), rounded = false)
                        Box(Modifier.fillMaxSize().background(Palette.Night.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                            GlyphChip(Glyph.Plus, Palette.Mint, 40.dp, round = true)
                        }
                    }
                    CardFoot(Tx.s(R.string.setups_save), Tx.s(R.string.setups_save_detail), Palette.Mint, Palette.Card, false)
                }
            }
        }
        items(saved, key = { it.id }) { s ->
            val key = Setups.key(s)
            val spec = Themes.resolve(s.look)
            FocusCard(
                Modifier.width(SetupCardWidth).height(SetupCardHeight).galleryItem(key).takesFocus(routeKey, key, key == target),
                glow = spec.accent, shape = RoundedCornerShape(18.dp),
                onFocus = { onFocusKey(key) }, onLongPress = { Setups.manage(s) }, onClick = { Setups.press(ctx, s) },
            ) {
                Column(Modifier.fillMaxSize()) {
                    LayoutPreview(s.look.homeLayout, Modifier.fillMaxWidth().weight(1f), rounded = false, look = s.look, theme = spec)
                    CardFoot(s.name, Tx.s(R.string.setups_mine), spec.accent, spec.card, Setups.wearing == s.id || Setups.inUse(s), ink = spec.text)
                }
            }
        }
        items(Presets.all, key = { "preset:" + it.id }) { p ->
            val key = Setups.presetKey(p)
            FocusCard(
                Modifier.width(SetupCardWidth).height(SetupCardHeight).galleryItem(key).takesFocus(routeKey, key, key == target),
                glow = p.color, shape = RoundedCornerShape(18.dp),
                onFocus = { onFocusKey(key) }, onClick = { Setups.forgetUndo(); Presets.press(ctx, p) },
            ) {
                Column(Modifier.fillMaxSize()) {
                    LayoutPreview(p.layout, Modifier.fillMaxWidth().weight(1f), rounded = false, sketch = true)
                    CardFoot(p.title, Tx.s(R.string.setups_starter), p.color, lerp(p.color, Palette.Night, 0.8f), p.matches(Store.allSettings.look, Store.allSettings))
                }
            }
        }
    }
}

private val SetupCardWidth = 176.dp
private val SetupCardHeight = 138.dp

/** A setup card's foot: its name, what kind it is, and a dot while it is the one in use. */
@Composable
private fun CardFoot(name: String, kind: String, color: Color, ground: Color, on: Boolean, ink: Color = Palette.Text) {
    Row(Modifier.fillMaxWidth().background(ground).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(kind, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (on) Box(Modifier.size(9.dp).clip(CircleShape).background(color))
    }
}

/** The side panel for a card in the Setups gallery. */
fun setupGalleryRow(key: String): SettingRow? {
    if (key == Setups.NEW_KEY) return SettingRow(
        Tx.s(R.string.setups_save), Tx.s(R.string.setups_save_detail), Palette.Mint, Glyph.Save, Tx.s(R.string.setups_save_help),
        opens = true, keywords = "save setup preset profile home layout snapshot", en = "Save this setup",
        preview = { LayoutPreview(Store.allSettings.look.homeLayout, Modifier.fillMaxWidth().aspectRatio(1.6f)) },
    ) { Setups.saveNew() }
    if (key.startsWith("preset:")) {
        val p = Presets.byId(key.removePrefix("preset:")) ?: return null
        return SettingRow(
            p.title, Tx.s(if (p.matches(Store.allSettings.look, Store.allSettings)) R.string.look_in_use else R.string.setups_starter), p.color, p.icon,
            (listOf(p.blurb) + p.changes + Tx.s(R.string.setups_preset_hint)).joinToString("\n"),
            preview = { LayoutPreview(p.layout, Modifier.fillMaxWidth().aspectRatio(1.6f), sketch = true) },
        ) {}
    }
    if (!key.startsWith("setup:")) return null
    val s = SetupStore.setups.firstOrNull { Setups.key(it) == key } ?: return null
    val spec = Themes.resolve(s.look)
    return SettingRow(
        s.name, if (Setups.inUse(s)) Tx.s(R.string.look_in_use) else Tx.s(R.string.setups_mine), spec.accent, Glyph.Home,
        Setups.holds(s) + "\n" + Tx.s(R.string.setups_card_help),
        preview = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                LayoutPreview(s.look.homeLayout, Modifier.fillMaxWidth().aspectRatio(1.6f), look = s.look, theme = spec)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    spec.accents.take(6).forEach { c -> Box(Modifier.size(14.dp).clip(CircleShape).background(c)) }
                }
            }
        },
    ) {}
}
