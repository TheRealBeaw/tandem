package io.github.zahakj.tandem.ui

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import io.github.zahakj.tandem.PlatformLibrary
import io.github.zahakj.tandem.data.Store

/*
 * Home layouts composed ahead while layouts are tried (Start › Layout). Putting a layout on used to compose, measure and
 * draw all of it in one frame (55 to 185 ms on the Thor). While the try-on rests, the layouts either side of the one on
 * (and the one it opened on, for B) are composed and measured in the kept home, one per quiet moment, but never placed:
 * not drawn, out of focus's reach, their lifecycle held at CREATED, their buttons and Back asleep. Putting one on
 * places what is already there. They are let go once the try-on ends.
 */

/** True inside a home layout composed ahead and not put on yet. Read it when something happens, not while composing. */
val LocalSlotAsleep = staticCompositionLocalOf<() -> Boolean> { { false } }

object LayoutWarm {
    /** Layouts composed ahead, besides the one on. */
    var ids by mutableStateOf<List<String>>(emptyList())
        private set

    /** Keeps [id] composed (the one going off as another is put on, so putting it on again is as quick). */
    fun keep(id: String) {
        if (id !in ids) ids = ids + id
    }

    /** Composes [id] ahead as well, leaving those not in [keepOnly] (and not [id]) go. */
    fun warm(id: String, keepOnly: Set<String>) {
        ids = (ids.filter { it in keepOnly } + id).distinct()
    }

    fun clear() {
        if (ids.isNotEmpty()) ids = emptyList()
    }
}

/** The order home layouts are kept in among themselves, so one put on never moves in the composition. */
private val SlotOrder = listOf("shelves", "grid", "carousel", "list", "console", "orbit", "spotlight", "stage", "prism")

/** The room a layout leaves for the top bar: none on the icon grid and Prism. */
private fun topRoom(id: String) = if (id == "grid" || id == "prism") 0.dp else TopBarHeight

/** The library for the slots, compared by identity so a slot skips when nothing it shows changed. */
@androidx.compose.runtime.Stable
private class SlotLibs(val list: List<PlatformLibrary>)

/** The home: the layout on, and while layouts are tried the ones composed ahead (hidden). */
@Composable
fun HomeSlots(libs: List<PlatformLibrary>) {
    val active = Store.settings.look.homeLayout
    val warm = LayoutWarm.ids
    val order = remember(active, warm) { (warm + active).distinct().sortedBy { SlotOrder.indexOf(it) } }
    val shown = remember(libs) { SlotLibs(libs) }
    Layout(
        content = { for (id in order) key(id) { HomeSlot(id, shown) } },
        modifier = Modifier.fillMaxSize(),
    ) { measurables, c ->
        // Every slot is measured (a hidden one only once it is ready, see HomeSlot); only the one on is placed.
        val placeables = measurables.map { it.layoutId to it.measure(c) }
        layout(c.maxWidth, c.maxHeight) { placeables.forEach { (id, p) -> if (id == active) p.place(0, 0) } }
    }
}

/**
 * One home layout. Its parameters are stable, so a layout composed ahead coming or going doesn't recompose the others,
 * and putting one on recomposes only this wrapper ([SlotContent], the layout itself, is skipped).
 */
@Composable
private fun HomeSlot(id: String, libs: SlotLibs) {
    val active = Store.settings.look.homeLayout == id
    val parentLayer = LocalLayer.current as? KeptLayer
    val parentOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val parentBack = LocalOnBackPressedDispatcherOwner.current
    val layer = remember { KeptLayer(parentLayer).apply { dormant = !active } }
    val awake = rememberUpdatedState(active)
    val asleep = remember { { !awake.value } }
    val owner = remember(parentOwner) { CappedLifecycleOwner(parentOwner).apply { cap = if (active) Lifecycle.State.RESUMED else Lifecycle.State.CREATED } }
    DisposableEffect(owner) { owner.attach(); onDispose { owner.detach() } }
    SideEffect {
        owner.cap = if (active) Lifecycle.State.RESUMED else Lifecycle.State.CREATED
        // Put on: its remembered item (LayoutSwitch put it there) takes the highlight, as a kept screen's does.
        if (layer.dormant && active && parentLayer?.dormant != true) Nav.focusTick++
        layer.dormant = !active
    }
    // Composed in one frame, measured from the next, so the two never add up in one frame. Read only while measuring.
    val ready = remember { mutableStateOf(active) }
    if (!ready.value) LaunchedEffect(Unit) { androidx.compose.runtime.withFrameNanos { }; ready.value = true }
    val asleepBack = remember(owner) { AsleepBack(owner.lifecycle) }
    val back = if (active) parentBack ?: asleepBack else asleepBack
    val frame = remember(id) {
        Modifier.layoutId(id).fillMaxSize().layout { m, c ->
            if (!ready.value && !awake.value) layout(c.maxWidth, c.maxHeight) {} else {
                val p = m.measure(c)
                layout(p.width, p.height) { p.place(0, 0) }
            }
        }
            // A layer of its own: another slot coming or going re-places it without drawing all of it again.
            .graphicsLayer()
            .padding(top = topRoom(id))
    }
    // Its first composition, ahead: it starts where it will be put on (LayoutFocus), and the home's remembered item
    // is put back afterwards for the layout on.
    val first = remember { booleanArrayOf(true) }
    val restore = if (first[0] && !active) LayoutSwitch.aimAhead(id) else null
    @Suppress("DEPRECATION")
    CompositionLocalProvider(
        LocalLayer provides layer,
        androidx.lifecycle.compose.LocalLifecycleOwner provides owner,
        androidx.compose.ui.platform.LocalLifecycleOwner provides owner,
        LocalSlotAsleep provides asleep,
        LocalOnBackPressedDispatcherOwner provides back,
    ) {
        Box(frame) { SlotContent(id, libs) }
    }
    if (first[0]) {
        first[0] = false
        restore?.invoke()
    }
}

@Composable
private fun SlotContent(id: String, libs: SlotLibs) = HomeScreen(libs.list, id)

/** Back for a layout composed ahead: its handlers wait here, out of the way, until it is put on. */
private class AsleepBack(override val lifecycle: Lifecycle) : OnBackPressedDispatcherOwner {
    override val onBackPressedDispatcher = OnBackPressedDispatcher()
}
