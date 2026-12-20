package io.github.zahakj.tandem.data

import io.github.zahakj.tandem.Privacy

import io.github.zahakj.tandem.Game
import io.github.zahakj.tandem.Library
import kotlinx.coroutines.delay
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap

/** Game details from one source; anything may be missing. */
data class Details(
    val name: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val developer: String? = null,
    val publisher: String? = null,
    val year: Int? = null,
    val players: String? = null,
    val rating: Float? = null,
    val time: TimeToBeat? = null,
) {
    fun has(t: MetaType): Boolean = when (t) {
        MetaType.Name -> name != null
        MetaType.Description -> !description.isNullOrBlank()
        MetaType.Genres -> genres.isNotEmpty()
        MetaType.Credits -> developer != null || publisher != null
        MetaType.Year -> year != null
        MetaType.Players -> players != null
        MetaType.Rating -> rating != null
        MetaType.TimeToBeat -> time?.any == true
    }

    /** These details with [t] taken from [other]. */
    fun with(t: MetaType, other: Details): Details = when (t) {
        MetaType.Name -> copy(name = other.name)
        MetaType.Description -> copy(description = other.description)
        MetaType.Genres -> copy(genres = other.genres)
        MetaType.Credits -> copy(developer = other.developer, publisher = other.publisher)
        MetaType.Year -> copy(year = other.year)
        MetaType.Players -> copy(players = other.players)
        MetaType.Rating -> copy(rating = other.rating)
        MetaType.TimeToBeat -> copy(time = other.time)
    }
}

/** What one source found for one game: its details, and picture/clip addresses per kind (best first). */
class Hit(
    val details: Details,
    val soundbites: List<String> = emptyList(),
    val soundbiteMissing: Boolean = false,
    val media: suspend (MediaKind) -> List<RankedUrl>,
)

fun SsGame.toDetails() = Details(name, description, genres, developer, publisher, year, players, rating)

fun LbGame.toDetails() = Details(name, overview, genres.take(3), developer, publisher, year, players, rating)

fun IgdbGame.toDetails() = Details(name, summary, genres, developer, publisher, year, players, rating)

/** LaunchBox pictures for a kind, best first, each with how close its region is to [region]. */
fun LbGame.ranked(k: MediaKind, region: Region): List<RankedUrl> = when (k) {
    MediaKind.Box -> LbIndex.ranked(this, listOf(LbArt.BoxFront, LbArt.BoxRebuilt, LbArt.BoxFanart), region)
    MediaKind.Hero -> LbIndex.ranked(this, listOf(LbArt.Background), region)
    MediaKind.Logo -> LbIndex.ranked(this, listOf(LbArt.Logo), region)
    MediaKind.Title -> LbIndex.ranked(this, listOf(LbArt.Title), region)
    MediaKind.Gameplay -> LbIndex.ranked(this, listOf(LbArt.Gameplay), region)
    MediaKind.Video -> emptyList()
    // Only scans of the real box ("Box - Front"), not rebuilt or fan-made fronts, and its spine.
    MediaKind.Front -> LbIndex.ranked(this, listOf(LbArt.BoxFront), region)
    MediaKind.Spine -> LbIndex.ranked(this, listOf(LbArt.BoxSpine), region)
}.map { (img, rank) -> RankedUrl(img.url, rank, img.region) } +
    if (k == MediaKind.Video) listOfNotNull(video?.replace("movie_max.", "movie480.")?.let { RankedUrl(it, RegionChain.of(region).neutral, "video") }) else emptyList()

/** LaunchBox picture addresses for a kind, best first. */
fun LbGame.urls(k: MediaKind, region: Region): List<String> = ranked(k, region).map { it.url }

fun IgdbGame.urls(k: MediaKind): List<String> = when (k) {
    MediaKind.Box -> listOfNotNull(cover?.let { IgdbGame.image(it, IgdbGame.COVER) })
    MediaKind.Hero -> artworks.take(3).map { IgdbGame.image(it, "1080p") }
    MediaKind.Gameplay -> screenshots.take(3).map { IgdbGame.image(it, "1080p") }
    else -> emptyList()
}

/**
 * The sources of one scrape run, each with its own pace, and switched off for the rest of the run when it says
 * so ([SourceDown]). [note] tells the user why.
 */
internal class RunSources(
    val order: List<ScrapeSource>,
    private val options: ScrapeOptions,
    private val libretro: Libretro,
    ss: ScreenScraper?,
    ssThreads: Int,
    private val launchBox: Map<String, LbGame>,
    private val iidb: IidbClient?,
    igdb: Igdb?,
    sgdb: SteamGridDb?,
    hltb: Hltb?,
    private val note: (String) -> Unit,
) {
    @Volatile private var ss = ss
    @Volatile private var igdb = igdb
    @Volatile private var sgdb = sgdb
    @Volatile private var hltb = hltb
    private val iidbGate = Semaphore(1)
    private val ssGate = Semaphore(ssThreads.coerceAtLeast(1))
    private val igdbGate = Semaphore(2)
    private val sgdbGate = Semaphore(2)
    private val hltbGate = Semaphore(1)
    private val down = ConcurrentHashMap.newKeySet<ScrapeSource>()

    /** Sources to try for [kind] on [game]: SteamGridDB first for PC and Switch heroes and logos. */
    fun orderFor(kind: MediaKind, game: Game): List<ScrapeSource> {
        val list = order.filter { kind in it.kinds }
        val first = promoted(kind, game) ?: return list
        return listOf(first) + (list - first)
    }

    /**
     * The source [orderFor] puts first for [kind] whatever the user's order, because it covers that kind best for the
     * game's system; null when the user's order stands. Its picture is taken as found ([ArtSearch]).
     */
    fun promoted(kind: MediaKind, game: Game): ScrapeSource? = ScrapeSource.SteamGridDb.takeIf {
        (kind == MediaKind.Hero || kind == MediaKind.Logo) && it in order && kind in it.kinds && ScrapeSystems.prefersSteamGridDb(game.systemIds)
    }

    private suspend fun <T> guarded(src: ScrapeSource, gate: Semaphore?, pause: Long, block: () -> T): T? {
        if (src in down) return null
        return try {
            if (gate == null) runInterruptible { block() } else gate.withPermit { runInterruptible { block() }.also { if (pause > 0) delay(pause) } }
        } catch (e: SourceDown) {
            if (down.add(src)) note(e.message ?: "${src.label} stopped answering")
            null
        } catch (e: Exception) {
            rethrowCancel(e)
            // One failed lookup isn't worth stopping for; the other sources still get a try.
            null
        }
    }

    /** The name to search [game] by: the one typed for this run (Search by another name…), else its title. */
    fun nameOf(game: Game): String = options.searchName?.takeIf { it.isNotBlank() } ?: game.title

    /**
     * True when [src] is really asked about [game] in this run: it is set up and covers the game's system. Libretro
     * and LaunchBox only know the systems they list; the others search by name.
     */
    fun covers(src: ScrapeSource, game: Game): Boolean = when (src) {
        ScrapeSource.ScreenScraper -> ss != null && ScrapeSystems.screenScraper(game) != null
        ScrapeSource.LaunchBox -> ScrapeSystems.launchBox(game) != null && LaunchBoxDb.info != null
        ScrapeSource.Iidb -> iidb != null
        ScrapeSource.Igdb -> igdb != null
        ScrapeSource.SteamGridDb -> sgdb != null
        ScrapeSource.Libretro -> ScrapeSystems.libretro(game) != null
        ScrapeSource.Hltb -> hltb != null
    }

    /** Looks [game] up in [src]. Null when the source isn't there or doesn't know the game. */
    suspend fun lookup(src: ScrapeSource, game: Game, kinds: List<MediaKind>, soundbite: Boolean): Hit? {
        if (Privacy.isHidden(game)) return null
        val region = options.region
        val chain = RegionChain.of(region)
        /* Sources that say nothing about a picture's region rank it as World's. */
        fun neutral(urls: List<String>) = urls.map { RankedUrl(it, chain.neutral, "") }
        return when (src) {
            ScrapeSource.Iidb -> {
                val client = iidb ?: return null
                val slots = IidbClient.supported.filterKeys { it in kinds }
                val requested = slots.values + if (soundbite) listOf(IidbClient.SOUNDBITE_SLOT) else emptyList()
                val result = guarded(src, iidbGate, 0) {
                    client.resolve(nameOf(game), game.platform.title, IidbClient.requestRegion(region), requested)
                } ?: return null
                val art = IidbClient.parseArtwork(result, slots)
                val clips = if (soundbite) IidbClient.assetUrls(result, IidbClient.SOUNDBITE_SLOT) else emptyList()
                val missingClip = soundbite && IidbClient.soundbiteMissing(result)
                if (art.values.none { it.isNotEmpty() } && clips.isEmpty() && !missingClip) return null
                Hit(Details(), clips, missingClip) { kind -> neutral(art[kind].orEmpty()) }
            }
            ScrapeSource.ScreenScraper -> {
                val s = ss ?: return null
                val info = guarded(src, ssGate, 300) {
                    // Stay polite: ScreenScraper is run by volunteers.
                    s.lookup(game, if (ScrapeSystems.screenScraper(game) != null) Hashes.of(game.file) else null, options.languages, region, nameOf(game))
                } ?: return null
                Hit(info.toDetails()) { k -> listOfNotNull(ScreenScraper.pick(info, k, region)?.let { RankedUrl(it.url, ScreenScraper.rankOf(it.region, chain), it.region) }) }
            }
            ScrapeSource.LaunchBox -> launchBox[game.key]?.let { lb -> Hit(lb.toDetails()) { k -> lb.ranked(k, region) } }
            ScrapeSource.Igdb -> {
                val i = igdb ?: return null
                val g = guarded(src, igdbGate, 260) { i.search(nameOf(game), i.platformsFor(game)) } ?: return null
                Hit(g.toDetails()) { k -> neutral(g.urls(k)) }
            }
            ScrapeSource.SteamGridDb -> {
                val s = sgdb ?: return null
                val id = guarded(src, sgdbGate, 0) { s.find(nameOf(game))?.first } ?: return null
                Hit(Details()) { k ->
                    guarded(src, sgdbGate, 0) { s.candidates(id, k, options.languages, ScrapeSystems.portraitBox(game.systemIds)) }.orEmpty()
                        .map { RankedUrl(it.url, chain.neutral, "", it.languageRank) }
                }
            }
            ScrapeSource.Libretro -> Hit(Details()) { k ->
                if (!libretro.supports(k)) emptyList()
                else listOfNotNull(guarded(src, null, 0) { libretro.findRanked(game, k, region) })
            }
            ScrapeSource.Hltb -> {
                val h = hltb ?: return null
                val g = guarded(src, hltbGate, 700) { h.search(nameOf(game)) } ?: return null
                Hit(Details(time = g.time)) { emptyList() }
            }
        }
    }

    companion object {
        /** LaunchBox queries for [games]: [name] when one was typed, their titles, file titles and cleaned file names. */
        fun launchBoxQueries(games: List<Game>, name: String? = null): List<LbQuery> = games.filter { !Privacy.isHidden(it) }.mapNotNull { g ->
            lbQuery(g, (listOfNotNull(name?.takeIf { it.isNotBlank() }) + listOf(g.title, g.fileTitle, Library.cleanTitle(g.stem))).distinct())
        }
    }
}
