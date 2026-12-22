package io.github.zahakj.tandem.data

import kotlinx.serialization.Serializable

/**
 * Everything about how Tandem looks, sounds and responds to buttons. Stored inside [Settings.look].
 *
 * Fields that are `null` follow the chosen theme; setting them overrides the theme. Every default here matches the
 * original Tandem look, so a fresh install (or "Reset appearance") looks exactly like Pastel Night.
 */
@Serializable
data class Look(
    /** A built-in theme id ("pastel-night"), or "pack:<folder>" / "cocoon:<folder>" for an imported theme pack. */
    val theme: String = "pastel-night",
    /** "#RRGGBB" to replace the theme's accent, or null for the theme's own. */
    val accent: String? = null,
    /** "item" = each system/collection glows in its own colour; "accent" = everything glows in the accent colour. */
    val highlightColor: String = "item",

    // Overrides of the theme (null = theme decides).
    val highlight: String? = null,
    val highlightThickness: Float? = null,
    /** On the icon grid one ring travels from tile to tile on a spring instead of jumping (ui/TravelRing.kt). */
    val highlightTravel: Boolean = true,
    val focusScale: Float? = null,
    val corner: Float? = null,
    val material: String? = null,
    val motion: String? = null,

    /** Game card shape: "rounded", "square", "circle", "portrait" (box art), "landscape". */
    val cardShape: String = "rounded",
    /** The Shelf view's bookcase: "wood", "matte" (the theme's colours) or "open" (no bookcase, a thin shelf line on the wallpaper). */
    val shelfLook: String = "wood",
    /** "small", "medium", "large", "huge", or "cols:<n>" for a fixed number of columns. */
    val gridSize: String = "medium",
    /** System tiles on the home screen: "pastel", "solid", "glass", "mono". */
    val systemTiles: String = "pastel",

    /** Wallpaper per screen: "theme", a backdrop style id ("blobs", "starfield"...), "hero", or "file:<path>". */
    val wallTop: String = "theme",
    val wallBottom: String = "theme",
    /** How much a picture or video wallpaper is darkened, so text stays readable. */
    val wallDim: Float = 0.35f,

    /** Home screen layout: "shelves" (rows), "grid", "carousel", "list", "console", "orbit", "spotlight", "stage" or "prism". */
    val homeLayout: String = "shelves",
    /** The Spotlight home's rail of covers: "left" or "right" (the whole layout mirrored). */
    val spotlightRail: String = "left",
    /** What fills the Spotlight home behind the rail and the panel: "art" (key art), "blur" (the cover, blurred) or "dim" (the theme's colour). */
    val spotlightBackdrop: String = "art",
    /** The Spotlight home's art zooms in very slowly. */
    val spotlightMotion: Boolean = true,
    /** What the Orbit home's orbs are: "all" (systems, collections, apps), "games" (systems and collections) or "systems". */
    val orbitGroups: String = "all",
    /** The Orbit home's Continue card (the last game played) beside the spotlight's covers. */
    val orbitContinue: Boolean = true,
    /** What the Stage home's pages are: "all" (systems, collections, apps), "games" (systems and collections) or "systems". */
    val stageGroups: String = "all",
    /** The Stage home's covers: "s", "m" or "l". */
    val stageCovers: String = "m",
    /** What fills the Stage home behind its words and covers: "art", "blur" or "dim", as on Spotlight. */
    val stageBackdrop: String = "art",
    /** Before 0.13 one view for every layout; now [gameViews] per layout ([openView]). Kept so old settings still read. */
    val gameView: String = "grid",
    /**
     * How a system or collection opens, per home layout: "grid", "list", "carousel", "shelf" or "case". A layout not
     * listed opens folders its own way ([defaultGameView]): Shelves on a shelf, Carousel in a carousel, and so on.
     */
    val gameViews: Map<String, String> = emptyMap(),
    /** Open folders and collections as a popup over the current screen instead of a new page. */
    val folderPopup: Boolean = false,
    /** Share of the screen for the hero banner above the grid home layout; 0 = no split (the default). */
    val gridHeroSplit: Float = 0f,
    /** Icon grid home: how many icons fit across the screen (5 = large icons, 9 = small ones). */
    val gridAcross: Int = 7,
    /** Icon grid rows (sideways and paged scrolling): 0 works them out from the icon size; 1-5 fixes them (1 = one row of big icons with details above) and sizes the icons to fill the height. */
    val gridRows: Int = 0,
    /** Icon grid scrolling: "horizontal" (sideways), "paged" (a page at a time, like the 3DS) or "vertical". */
    val gridScroll: String = "horizontal",
    /** Icon corner roundness, as a share of the icon size (0 = square, 0.5 = circle). */
    val gridRoundness: Float = 0.2f,
    /** Space between icons, as a share of the icon size. */
    val gridGap: Float = 0.26f,
    /** Names under the icons. */
    val gridLabels: Boolean = false,
    /** The other screen in icon grid mode: "spotlight" (big icon, art and name) or "classic" (Tandem's details). */
    val gridDetails: String = "spotlight",
    /** Folders opened from the icon grid: "popup" (a big panel over the grid) or "fullscreen" (a page). */
    val gridFolders: String = "popup",
    /** Which tab a system's world on the Console opens on: "recent" (Recent, when anything was played), "all" (All games) or "last" (the tab it was left on). */
    val worldStart: String = "recent",
    /** How many games the Console's Continue row holds, by last played then never played: 0 for every game. */
    val consoleRecent: Int = 0,
    /** What X does: "swap-grid" (swaps screens on the icon grid, searches elsewhere), "swap" (always swaps) or "search". */
    val xButton: String = "swap-grid",
    /** How the screens trade places on X ([SwapFx]): "scatter", "push", "flip", "depth", "fade" or "instant". */
    val swapStyle: String = "scatter",
    /**
     * Where system and collection art comes from: "auto" (the theme pack's own art, else the first Cocoon smart-folder
     * pack in ROMs/assets/smart_folders), "none" (drawn by Tandem), a theme pack id ("pack:x", "cocoon:x"), or a
     * smart-folder pack's folder name. See ThemePacks.artSource.
     */
    val iconPack: String = "auto",
    /**
     * One of Tandem's own art sets for every system's icon, hero and logo ([ArtSets]: "pastel", "neon", "paper",
     * "mono"), drawn on the handheld; null follows [iconPack]. A system's own choice (FolderStyle.artSet) and pictures
     * the user uploaded come first.
     */
    val artSet: String? = null,
    /**
     * Real art fetched from the web for every system ([SystemArt.styles]: "photos", "logos", "fanart"); null for none.
     * Comes before [artSet] where a system has a fitting picture, after a system's own choice. Stays on the handheld:
     * never in a shared look.
     */
    val systemArt: String? = null,
    /** Show the "Now playing" card on the home screen while a game runs in the background. */
    val nowPlaying: Boolean = true,
    /** How long to rest on a game before its video snap starts, in ms. */
    val videoDelayMs: Int = 650,
    /**
     * Tandem's own things (Plaza, Stats, Trophies, Journal, Gallery, Up next, Settings) in the system bar each layout
     * places its own way (ui/SystemBar.kt), instead of as tiles on the icon grid. Off: the tiles, as before.
     */
    val systemBar: Boolean = true,
    /** The system bar's round buttons: "colourful" (each its own colour) or "muted" (one quiet tone). */
    val barButtons: String = "colourful",

    // The apps dock.
    /** "bar" (floating bar), "shelf" (a row like the others) or "minimal" (icons only). */
    val dockStyle: String = "bar",
    val dockTop: Boolean = false,
    val dockAutoHide: Boolean = false,
    val dockBackground: Boolean = true,
    val dockCount: Int = 8,
    /** "rounded", "circle" or "square". */
    val dockIconShape: String = "rounded",
    /**
     * An installed Android icon pack (its package) for Android app icons everywhere; null for the apps' own. Stays on
     * the handheld: never in a shared look. See ui/AppIconPacks.kt.
     */
    val appIconPack: String? = null,
    /** Apps the icon pack doesn't draw get its back, mask and overlay, so they match the rest. */
    val appIconMask: Boolean = false,

    /** Home rows in order; a row that isn't listed is hidden. */
    val homeSections: List<String> = listOf("continue", "systems", "collections"),
    val fullscreenFolders: Boolean = false,
    val cornerHints: Boolean = false,

    // Bottom screen hero.
    /** Height of the hero banner in the details view, as a share of the screen. */
    val heroSplit: Float = 0.475f,
    /** Logo width as a share of the screen width. */
    val heroLogoScale: Float = 0.7f,
    /** Logo width over a system or folder's art on the other screen, as a share of it; 0 = Tandem's own size. */
    val heroFolderLogoScale: Float = 0f,
    /** The name card (name, kind and count) under a system or folder's logo on the other screen; a tile can say otherwise. */
    val nameCard: Boolean = true,
    /** "fade", "strong", "vignette", "none". */
    val heroGradient: String = "fade",
    /** Play video snaps from ROMs/downloaded_media/<system>/videos/ when a game is highlighted. */
    val videoSnaps: Boolean = true,
    /** Slow pan and zoom on hero art. */
    val kenBurns: Boolean = true,

    val battery: Boolean = true,
    /** The Stats and Quick buttons in the top bar (Start and R2 already open them, so off unless asked for). */
    val topShortcuts: Boolean = false,
    /** "system", "12", "24", "off". */
    val clock: String = "system",

    /** Button prompt style: "tandem", "xbox", "playstation", "nintendo". */
    val prompts: String = "tandem",
    /** How the everyday hints (search, swap, menu, zoom) say what a button does: "icons" or "words". */
    val hintStyle: String = "icons",
    val swapAB: Boolean = false,
    val swapXY: Boolean = false,

    val singleScreen: Boolean = false,
    /** Library on the bottom screen, details on the top (X on the icon grid swaps them). */
    val swapScreens: Boolean = false,

    val sounds: Boolean = true,
    val soundVolume: Float = 0.5f,
    /** UI sound pack: "modern", "playful" (the original marimba set; "soft" before), "chip", "bubbly", "minimal". */
    val soundPack: String = "modern",
    /**
     * Recorded UI sounds over [soundPack]'s when the theme pack brings none (or its sounds are off, [PackParts.sounds]):
     * "none", or the folder name of a Cocoon sound pack in ROMs/assets/sounds. Sounds a pack lacks come from [soundPack].
     * The old "theme" value reads as "none": the theme pack's sounds are its own part now.
     */
    val soundFiles: String = "none",
    val music: Boolean = true,
    val musicVolume: Float = 0.4f,
    val gameSoundbites: Boolean = false,
    val gameSoundbiteVolume: Float = 0.35f,
    val gameSoundbiteDelayMs: Int = 600,
    /**
     * The music when the theme pack brings none (or its music is off, [PackParts.music]): the files in
     * ROMs/tandem/music when there are any (true), else Tandem's built-in soundtrack.
     */
    val myMusic: Boolean = true,
    /**
     * The built-in soundtrack (audio/Tracks.kt): "plaza", "lagoon" or "terrace". Null until chosen, which reads as
     * Plaza, the default ([soundtrackId]). The soundtracks before these ("calm", "meadow" for Meadow Tales) are gone:
     * a setup that still names one is forgotten on load and follows the default to Plaza (Store.keepSoundtrack), and
     * [soundtrackId] reads any id it doesn't know as Plaza too.
     */
    val soundtrack: String? = null,
    /** [soundtrack] was chosen on purpose (in Sound & music, or with a look), so a new default leaves it alone. */
    val soundtrackPicked: Boolean = false,
    /** Shuffle the files in ROMs/tandem/music. */
    val musicShuffle: Boolean = true,
    /** Pip babbles when it shows a message. */
    val pipVoice: Boolean = true,

    val splash: Boolean = true,

    /** Per theme pack (by id): which parts of it are used. Missing = everything on. */
    val packParts: Map<String, PackParts> = emptyMap(),
    /** System icon style for drawn icons ("neon", "pixel"...), or null for the theme's own. */
    val iconStyle: String? = null,
) {
    /** How a system or collection opens on the home layout in use (see [gameViews]). */
    val openView: String get() = gameViews[homeLayout] ?: defaultGameView(homeLayout)

    /** This look with folders opening as [view] on the home layout in use. */
    fun withView(view: String): Look = copy(gameViews = gameViews + (homeLayout to view))

    val soundtrackId: String get() = soundtrack?.takeIf { it in io.github.zahakj.tandem.audio.Tracks.ids } ?: io.github.zahakj.tandem.audio.Tracks.DEFAULT
}

/**
 * How a system or collection opens on each home layout until the player picks another: each layout in its own manner
 * (Shelves on a shelf, Carousel in a carousel, List in a list), the rest as a grid of covers.
 */
fun defaultGameView(layout: String): String = when (layout) {
    "shelves" -> "shelf"
    "carousel" -> "carousel"
    "list" -> "list"
    "console" -> "world"
    else -> "grid"
}

/** Which parts of a theme pack are used. Each can be switched off on its own in Theme packs. */
@Serializable
data class PackParts(
    val colors: Boolean = true,
    val wallpaper: Boolean = true,
    /** System and collection icons. */
    val icons: Boolean = true,
    /** System heroes and logos. */
    val heroes: Boolean = true,
    /** Frames over game covers (a pack's icon overlays). Off until turned on: not every pack's frames suit every cover. */
    val frames: Boolean = false,
    /** The pack's own music, played while it is the theme in place of the music below it in Sound & music. */
    val music: Boolean = true,
    /** The pack's own UI sounds (a recorded sound pack), played while it is the theme. */
    val sounds: Boolean = true,
)
