package io.github.zahakj.tandem.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import io.github.zahakj.tandem.Button
import io.github.zahakj.tandem.Collections
import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Lang
import io.github.zahakj.tandem.Launcher
import io.github.zahakj.tandem.Libraries
import io.github.zahakj.tandem.PlatformLibrary
import io.github.zahakj.tandem.R
import io.github.zahakj.tandem.RunningGames
import io.github.zahakj.tandem.Selected
import io.github.zahakj.tandem.Selection
import io.github.zahakj.tandem.Tx
import io.github.zahakj.tandem.data.Store
import kotlinx.coroutines.launch

/*
 * Carousel, the cinema: one game at a time. Its key art fills the screen, its box stands in the middle of a turning
 * reel of boxes, its logo and facts under it. The reel is games, never folders: L1 / R1 spin it to the next reel
 * (Recent, All games, each system, each collection), named on the strip above. X turns the box round to its back:
 * the story, the facts, two screenshots and what you've played of it; X or B turns it back. A plays.
 */

object CarouselMode {
    /** The reel on show, by key; null for the first (Recent when there is one). */
    var reel by mutableStateOf<String?>(null)
    /** The box in the middle shows its back (X). */
    var turned by mutableStateOf(false)
}

/** One reel of games: what L1 / R1 spin between. */
private class Reel(val key: String, val label: String, val color: Color, val games: List<Game>)

private fun reels(libs: List<PlatformLibrary>): List<Reel> {
    val all = Collections.visibleGames()
    val recent = all.filter { it.meta.lastPlayed > 0 }.sortedByDescending { it.meta.lastPlayed }.take(30)
    return buildList {
        add(Reel("recent", Tx.s(R.string.home_world_recent), Palette.Mint, recent))
        add(Reel("all", Tx.s(R.string.home_world_all), Palette.Sky, all.sortedBy { it.title.lowercase() }))
        libs.forEach { lib ->
            val games = Collections.visible(lib.games).sortedBy { it.title.lowercase() }
            add(Reel("s:${lib.platform.id}", lib.platform.shortName, Palette.forName(lib.platform.id), games))
        }
        Collections.home().forEach { c -> add(Reel("col:${c.id}", c.title, c.color, c.games.filter { io.github.zahakj.tandem.Privacy.canShow(it) })) }
    }.filter { it.games.isNotEmpty() }
}

/** The Carousel home (see the top of this file). Composed by [HomeLayout] when there are games. */
@Composable
internal fun CarouselHome(libs: List<PlatformLibrary>) {
    val ctx = LocalContext.current
    val route = Route.Home.key
    val reels = remember(libs, Store.meta, io.github.zahakj.tandem.Privacy.view, Lang.revision.intValue) { reels(libs) }
    val reel = reels.firstOrNull { it.key == CarouselMode.reel } ?: reels.firstOrNull() ?: return
    val items = remember(reel) {
        reel.games.map { g ->
            val m = g.meta
            FlowItem(
                "g:${g.key}", g.title, listOfNotNull(g.platform.shortName, m.year?.toString(), m.genres.firstOrNull()?.let(Collections::tidyGenre)).joinParts(),
                Palette.forName(g.platform.id), Selected.GameItem(g), game = g,
            ) { Launcher.launch(ctx, g) }
        }
    }
    // The box in the middle: the one the reel's highlight is on.
    val sel = Selection.current
    val current = (sel as? Selected.GameItem)?.game?.takeIf { g -> reel.games.any { it.key == g.key } }
        ?: reel.games.firstOrNull { "g:${it.key}" == FocusMemory.get(route) } ?: reel.games.first()
    var turned by CarouselMode::turned
    val turn = animateFloatAsState(if (turned) 1f else 0f, tween(if (Motion.style == AnimationStyle.Off) 0 else 420), label = "box-turn")
    val firstKey = remember { current.key }
    LaunchedEffect(current.key) { if (current.key != firstKey) turned = false }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    /** Onto [to]'s first game. The old reel's boxes leave with the highlight on one of them, and the window hands it to
     * the dock meanwhile (seen on the Thor): ask again once the new reel is laid out. */
    fun land(to: Reel) {
        val first = "g:${to.games.first().key}"
        FocusMemory.remember(route, first)
        Nav.focusTick++
        scope.launch {
            repeat(3) {
                kotlinx.coroutines.delay(90)
                FocusMemory.remember(route, first)
                Nav.focusTick++
            }
        }
    }
    fun spin(by: Int) {
        val i = reels.indexOfFirst { it.key == reel.key }
        val to = reels[Math.floorMod(i + by, reels.size)]
        CarouselMode.reel = to.key
        turned = false
        Sounds.page()
        land(to)
    }
    InterceptButtons(true) { b ->
        val free = Nav.route == Route.Home && !Nav.overlayOpen && FolderPopup.route == null && Layers.top == null
        if (!free || !GroupPaging.free) return@InterceptButtons false
        when (b) {
            Button.L1, Button.R1 -> { spin(if (b == Button.R1) 1 else -1); true }
            Button.X -> {
                if (Store.settings.look.xButton == "swap") return@InterceptButtons false
                turned = !turned
                Sounds.page()
                true
            }
            else -> false
        }
    }
    BackHandler(enabled = turned && Nav.route == Route.Home && !Nav.overlayOpen) { turned = false }

    Box(Modifier.fillMaxSize()) {
        CarouselBackdrop(current)
        Column(Modifier.fillMaxSize()) {
            if (Store.settings.look.dockTop) DockBar()
            val now = if (Store.settings.look.nowPlaying) nowPlaying() else null
            if (now != null) NowPlayingCard(now)
            GroupStrip(
                reels.map { StripGroup(it.key, it.label, it.color) }, reel.key, Modifier.align(Alignment.CenterHorizontally).padding(top = 2.dp), chips = 6,
            ) { key ->
                CarouselMode.reel = key
                turned = false
                reels.firstOrNull { it.key == key }?.let(::land)
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                // Boxes as tall as the room leaves, at a box's shape; the back opens out wider than the front.
                val cardH = (maxHeight - FocusRoom * 2).coerceIn(120.dp, 250.dp)
                val cardW = cardH * 0.72f
                androidx.compose.runtime.key(reel.key) {
                    Coverflow(route, items, cardW, cardH, Modifier.fillMaxSize(), turn = turn)
                }
                val sign = startSign
                if (turn.value > 0.5f) {
                    BoxBack(
                        current,
                        Modifier.align(Alignment.Center).size((cardH * 2f).coerceIn(360.dp, maxWidth - 40.dp), (maxHeight - 8.dp).coerceAtLeast(cardH)).graphicsLayer {
                            // Turns in from edge-on as the front turns away.
                            rotationY = 180f * (1f - turn.value) * sign
                            cameraDistance = 14f * density
                        },
                    )
                }
            }
            CarouselCaption(current, turned)
            if (!Store.settings.look.dockTop) DockBar() else Spacer(Modifier.height(18.dp))
        }
    }
}

/** The highlighted game's key art across the whole screen, up under the top bar, fading into the night at the bottom. */
@Composable
private fun CarouselBackdrop(game: Game) {
    val hero = remember(game.key, Store.meta) { Libraries.of(game)?.keyArt(game) }
    AnimatedContent(
        hero, Modifier.fillMaxSize().underTopBar(), transitionSpec = { fadeIn(Motion.fade(420)) togetherWith fadeOut(Motion.fade(300)) }, label = "carousel-bg",
    ) { art ->
        if (art != null) Box(Modifier.fillMaxSize().background(Palette.Night.copy(alpha = 1f))) {
            Box(Modifier.fillMaxSize().fadeMask(0f to 0.75f, 0.2f to 0.95f, 0.55f to 0.7f, 0.85f to 0.3f, 1f to 0.15f)) {
                KenBurns(art, Modifier.fillMaxSize(), moving = Store.settings.look.kenBurns)
            }
        }
    }
}

/** The logo and facts in the caption: its middle, above the buttons. */
private val CaptionRegion = androidx.compose.ui.geometry.Rect(0.2f, 0f, 0.8f, 0.72f)

/** Under the reel: the game's logo (or name), its facts, and the buttons. */
@Composable
private fun CarouselCaption(game: Game, turned: Boolean) {
    val running = RunningGames.list.any { it.game?.key == game.key }
    // Over bright art a soft scrim of the art's own dark colour gathers behind the logo and facts (ArtSpot).
    val spot = rememberArtSpot(CaptionRegion)
    Column(Modifier.fillMaxWidth().padding(horizontal = 30.dp).artScrim(spot, ArtScrim.Soft), horizontalAlignment = Alignment.CenterHorizontally) {
      ProvideArtNeed(spot) {
        // Each caption draws its own game, so the one fading out keeps showing the game it was for.
        AnimatedContent(
            game, transitionSpec = { fadeIn(Motion.fade(200)) togetherWith fadeOut(Motion.fade(120)) }, label = "carousel-caption", contentKey = { it.key },
        ) { g ->
            val m = g.meta
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HeroLogo(g, Modifier.widthIn(max = 360.dp), maxHeight = 46, textColor = Palette.Text)
                val facts = listOfNotNull(
                    g.platform.shortName, m.year?.toString(), m.developer?.trim()?.ifEmpty { null },
                    m.playSeconds.takeIf { it >= 60 }?.let { formatPlayTime(it) },
                )
                Text(
                    facts.joinParts(), style = MaterialTheme.typography.titleSmall.overArt(), color = Palette.Text.copy(alpha = 0.9f),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.awayWhileTrying(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ButtonHint("A", Tx.s(if (running) R.string.home_resume_hint_resume else R.string.screens_hint_play), Palette.Mint)
            if (Store.settings.look.xButton != "swap") ButtonHint("X", Tx.s(if (turned) R.string.home_carousel_front else R.string.home_carousel_back), Palette.Sky)
            ButtonHint("Y", Tx.s(R.string.screens_hint_options), Palette.Butter)
        }
      }
    }
}

/**
 * The back of the box: the story, the facts, up to two screenshots and the play stats, on a card of the theme's own
 * colour made just opaque enough to read over any art (Legible.kt).
 */
@Composable
private fun BoxBack(game: Game, modifier: Modifier) {
    val m = game.meta
    val shots by produceState(emptyList<java.io.File>(), game.key, Store.meta) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { gameShots(game).take(2) }
    }
    val t = Themes.live
    val l = remember(t.card, t.text, t.muted) { Legible.of(t, floor = 0.95f) }
    CompositionLocalProvider(LocalLegible provides l) {
        Row(modifier.clip(RoundedCornerShape(18.dp)).background(l.surface).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Text(game.title, style = MaterialTheme.typography.titleMedium.forNames().copy(fontWeight = FontWeight.Bold), color = l.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val facts = listOfNotNull(
                    m.year?.toString(), m.developer?.trim()?.ifEmpty { null },
                    m.genres.map(Collections::tidyGenre).distinct().take(2).joinToString(", ").ifEmpty { null },
                    m.players?.trim()?.ifEmpty { null }?.let(::playersLine),
                )
                if (facts.isNotEmpty()) Text(facts.joinParts(), style = MaterialTheme.typography.labelMedium, color = l.accent(Palette.forName(game.platform.id)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                val story = storyLine(m.description)
                val body = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content)
                // Whole lines; the rest scrolls by itself while the back is up, and R3 or a tap reads it all.
                if (story != null) ClippedStory(story, body, l.text, Modifier.weight(1f), game = game)
                else Text(Tx.s(R.string.home_spotlight_no_story), Modifier.weight(1f), style = body, color = l.text)
                Spacer(Modifier.height(6.dp))
                val played = listOfNotNull(
                    m.playSeconds.takeIf { it >= 60 }?.let { formatPlayTime(it) },
                    m.playCount.takeIf { it > 0 }?.let { Tx.p(R.plurals.home_spotlight_sessions, it).let { s -> "$it ${s.lowercase(Lang.locale)}" } },
                    m.lastPlayed.takeIf { it > 0 }?.let { playedAgo(it) },
                ).ifEmpty { listOf(Tx.s(R.string.home_spotlight_not_played)) }
                Text(played.joinParts(), style = MaterialTheme.typography.labelLarge, color = l.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (shots.isNotEmpty()) Column(Modifier.width(150.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (f in shots) Box(Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(10.dp)).background(Palette.NightDeep)) {
                    AsyncImage(f, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
        }
    }
}

/** "1 player", "1–4 players": how many play, for a line of facts. */
internal fun playersLine(players: String): String =
    if (players == "1") Tx.s(R.string.home_carousel_one_player) else Tx.s(R.string.home_carousel_players, players.replace('-', '–'))
