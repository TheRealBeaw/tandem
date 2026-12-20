# Scraping artwork and game details

The reference for scraping: sources, matching, options and files. For step-by-step setup (art with no account,
getting keys) and what to do when a scrape finds nothing, see [Artwork and scraping](guide/scraping.md).

Start a scrape from **Settings › Library & art › Scrape library**, from Y on a system (**Scrape these games**), or
from Y › **Edit game** › **Find art** for one game. **Settings › Library & art › Set up sources** (also a step in the first-run
welcome) explains every source, takes its keys, and has a **Test** button that does one real lookup ("Super Mario
Odyssey") and shows ✓ or ✗ with the reason.

## Sources

LaunchBox and libretro work with no account. The others need a free key of your own; Tandem can't ship keys, since
they belong to whoever registers them.

| Source | Account | Gives you |
| --- | --- | --- |
| LaunchBox Games Database | None | Box art, clear logos, fanart, title screens, screenshots, some trailers, and details (name, description, genres, developer, publisher, year, players, rating). Strong for Switch, Wii U, Vita and PC. |
| ScreenScraper | Developer credentials required, user login recommended | Matches the file by checksum: box art, fanart, logos, screenshots, video snaps and details |
| IGDB (Twitch) | Free Twitch application (client ID + secret) | Covers, artwork, screenshots and details |
| [iiDB](https://iidb.iisu.network) (by iiSU) | Personal API key | Box art, backgrounds, logos and screenshots for matched games, and soundbites |
| SteamGridDB | Free API key | Community box grids, heroes and logos, matched by title |
| libretro thumbnails | None | Box art, title screens and screenshots for classic systems |
| HowLongToBeat | None (off until you turn it on) | Time to beat (main, main + extras, 100%), shown on the bottom screen |

### Order

Sources are asked in order, and each is asked only for what is still missing: if LaunchBox found the box art and
description but no logo, SteamGridDB is asked for the logo only. Change the order with L1 / R1 on a source in
**Set up sources** (or ◀▶ on its row in the scrape screen). The default is ScreenScraper, LaunchBox, IGDB,
SteamGridDB, libretro, HowLongToBeat, iiDB; a source without its keys is skipped. For heroes
and logos of PC, Switch and other modern systems, SteamGridDB goes first when it is on.

### LaunchBox

LaunchBox publishes its database as one file (`https://gamesdb.launchbox-app.com/Metadata.zip`, about 105 MB).
Tandem downloads it only when you agree (warning on metered connections), parses it while it downloads without
storing the zip, and keeps a small index of **only your systems** in its private storage (`launchbox/`). Games are
then looked up on the device; pictures come from `https://images.launchbox-app.com/<file>`. A scrape refreshes a
month-old index, on Wi-Fi only.

**Details without a scrape.** With the index on the device, Tandem fills in details for games that have no
description after every library scan, from the local index only. It fills only empty fields among those picked
under **Details**, never a field you edited or locked, and never the name. Each game is tried once per index
download (tracked in `details-tried.tsv`).

**Matching titles.** Games match by title on the same platform. Punctuation, accents, articles, bracketed tags and
dump leftovers (`v13.0.2`, `+ Update`, `+ 2 DLC`, `.nsp`) are ignored, and Roman numerals from II up count as
numbers ("Hades 2" finds "Hades II"). Failing an exact match, edition words ("Deluxe", "Definitive Edition", "HD"…)
are set aside, and last comes the closest title by shared words, if close enough.

**Switch 2 games.** A game in the `switch2` system, or in the Switch system with a title ID starting 04, is looked
up as what it is: on LaunchBox's Nintendo Switch 2 platform first, then Switch's; on IGDB on both platforms; and a
ScreenScraper answer on another system it knows (a new Star Fox matched to the 1993 SNES game) is turned down.

### ScreenScraper

1. **Developer ID and password.** ScreenScraper issues these to software developers, and publishing them in
   open-source code would break its rules, so you need your own: register at screenscraper.fr, then ask for API
   access in its forum ("Demande d'accès à l'API").
2. **Your user login** (optional, recommended): your account's daily quota and up to 4 parallel requests instead
   of the shared anonymous quota.

Tandem checks the login when a scrape starts, stops using ScreenScraper for the run if the quota runs out or the
service is overloaded, and paces its requests.

### IGDB

1. Sign in at https://dev.twitch.tv/console/apps (Twitch requires two-factor sign-in).
2. **Register Your Application**: any name, OAuth redirect URL `http://localhost`, category "Application
   Integration", client type "Confidential".
3. Copy the **Client ID**, press **New Secret**, copy the **Client Secret**, and enter both on the IGDB card.

The access token is kept in memory only. Requests stay under IGDB's limit of 4 a second.

### SteamGridDB

Sign in at steamgriddb.com, open https://www.steamgriddb.com/profile/preferences/api, generate a key and enter it
on the SteamGridDB card.

### iiDB

Sign in to iiSU, copy the iiDB key from your profile and enter it on the iiDB card. Ambiguous titles are skipped.
With **Game soundbites** on, a scrape also asks for a short clip. When iiDB confirms a matched game has none, Tandem
remembers the miss for a week, so normal scrapes stop asking; a new title, system or region asks again, and
**Redo everything** always does.

### HowLongToBeat

There is no official API; Tandem uses the search the website itself uses. If the site changes, Tandem looks for
the new address in the site's scripts once, and otherwise skips HowLongToBeat for that scrape with a note.

## Options

- **Mode.**
  - **Fill in what's missing** (the default): every game missing any of the art or details gets just what it lacks
    (art from ES-DE, Cocoon or earlier scrapes counts). Art and details are checked separately, and art an older
    Tandem saved smaller counts as missing, so it comes back sharper.
  - **Redo everything**: fetches it all again and replaces it.
- **What you picked stays.** Anything you choose or edit by hand (a game's Edit › Art, Edit details) is locked, and no
  scrape replaces it. X on a field in Edit details locks or unlocks it.
- **Artwork** and **Details**: box art, hero, logo and gameplay screenshot are always fetched, the same as a game's
  **Find art**. Title screens, video snaps and physical boxes are extras you switch on in the Artwork group of the scrape
  screen (**Settings › Library & art › Scrape library**). Every detail is on by default; switch any off under Details.
- **Counts.** The scrape screen counts the games that need art and the ones that need details, with the same rule a
  run uses, and the end of a run says what it got: "Art for 12 games · 2 found nothing".
- **Physical boxes and spines** (off by default): scans of the real retail box front and spine, for the Shelf view
  only, from libretro, ScreenScraper and LaunchBox. They go to their own folders (`box2dfront`, `box2dside`), so the
  box art the rest of Tandem shows is never replaced, and they are not kept in the game's details.
- **Region / Language**: which box art and description to prefer. The regions are the USA, Europe, Japan, Brazil and
  World. The device's country picks the region until you do. A picture comes from the chosen region when any source
  has one, whatever the sources' order, and the language only chooses between pictures of the same region. The
  language is the one picked here, then the app's language, then English. The full rules, source by source, are in
  [SCRAPING-SELECTION.md](SCRAPING-SELECTION.md).
- **Games**: all systems, one system or one folder.
- **Video snaps** (off by default, about 3 MB a game): from ScreenScraper, plus Steam trailers for some PC games in
  LaunchBox.
- **Find art** (a game's Edit screen) asks for the same things as Scrape library, but fetches them all again for that
  game, never replacing locked fields.

## Files

Media is saved as `ROMs/downloaded_media/<system>/<kind>/<rom file name without extension>.<ext>`, the ES-DE
layout, with kinds `icon` (box), `hero`, `logo`, `screenshot_title`, `screenshot_gameplay`, `videos`, and
`box2dfront` and `box2dside` for physical box scans. Pictures
are scaled down to the biggest place they are drawn (box 1024 px, hero 2560 px, logo 1200 px, screenshots 1920 px,
box scans 900 px; `MediaKind.maxPx`) and saved as JPEG, or PNG when they have transparency. Scraping pauses while a
game is in front.

**Sizes.** A screenshot fills the 1920 x 1080 top screen as it is. A hero is cropped to fill a screen: 2560 keeps a 3:1
banner (SteamGridDB's 3840 x 1240) within 1.3x of the top screen's height at about 8 MB decoded, half what the full
3840 would hold in the image cache for every hero on show. Grid tiles, rail tiles and edit-screen previews decode at
the size they are drawn (`sizedRequest`, Coil's own sizing), so bigger files cost no memory there. Where a source says
how big its pictures are, the bigger ones go first: SteamGridDB's grids ask for 1024 x 1024 before 512 x 512 and its
heroes and logos are ordered by size (`SteamGridDb.ranked`; sizes past what is kept count as equal, so its votes still
decide among those), and IGDB covers come at `t_1080p`.

**Art saved smaller by Tandem 0.11 and earlier** (box 640, hero 1280, logo 800, screenshots 960) isn't downloaded
again on its own. On a game's edit screen, **Find art** notices pictures whose longest side is exactly one of those
sizes (`MediaKind.shrunkBefore`), says they can be sharper and fetches them again for that game, title screen and
gameplay shot included; pictures you chose yourself (locked) stay. **Scrape library** does the same for many games at
once, in either mode.

**The bottom screen** (1240 x 1080) picks among a game's key art, title screen and gameplay shots the one that stays
sharp there (`ArtPick` with `strict`: a picture enlarged past 1.5x to cover the screen loses in proportion). When even
the best is that small, it is shown whole, enlarged at most 1.5x, over a blurred copy of itself (`ContainedArt`): at the
top in the details, centred in the art-only styles and the in-game companion. The top screen keeps cropping as before.

**Cover address.** Next to the box art's file, a game's details keep the public https address it was downloaded
from (`coverUrl`), for the Discord status's picture. Only credential-free addresses are kept: never ScreenScraper's
(its media addresses carry your login and the developer ID), never one with a key-like parameter, and other query
strings are dropped (`CoverUrl.safe` in `data/Covers.kt`). A box picked on the device, or reset, clears it. For a
game without one, the Discord status looks one up the first time it shows the game: LaunchBox box art from the index on the device, then a listed libretro thumbnail,
then SteamGridDB if you entered a key (only sources that are on). The answer, or a miss, is kept in
`discord-covers.json` in the cache folder; a miss is tried again after a week.

## System art

Art for the systems themselves (console photos, logos, backdrops), fetched only when the user asks
(`data/SystemArtFetch.kt`; for users: [System art](guide/scraping.md#system-art)):

| Source | Gives | How | Auth |
| --- | --- | --- | --- |
| Wikidata + Wikimedia Commons | Photo (P18), logo (P154, SVG rendered as see-through PNG) | One SPARQL query on `query.wikidata.org` with the systems' Wikidata ids (`ScrapeSystems.wikidata`), then Commons `imageinfo` (`iiurlwidth=1280`, licence and artist from `extmetadata`) | None |
| RetroArch assets | Icon (`xmb/systematic/png/<libretro name>.png`, CC BY 4.0) | By the libretro name | None |
| ScreenScraper | `wheel-hd`/`wheel`, `photo`, `illustration`, `controller`, `fanart`, `background`, `screenmarquee` | `systemesListe.php` once (every system, ~MBs), the user's region first | User's dev id (and login) |
| IGDB | Platform logo | `platforms` with `platform_logo.image_id`, `t_720p` | User's Twitch app |

LaunchBox's `Metadata.xml` lists platforms (`<Platform>`, with alternate names) but no platform pictures, and
libretro's thumbnails are per game, so neither is used. Pictures are saved as
`ROMs/tandem/art/systems/<id>/<source>-<kind>.<ext>` (`ss`, `wiki`, `igdb`, `ra`; at most 1920 px for fanart,
backgrounds and banners, 1280 px for the rest) through `Media.saveSystemArt`, so they are in the downloaded-media
manifest, with `credits.json` beside them. `ui/WebArt.kt` makes icons (384 px, fitted on the system colour; photos on
white lose the white by a flood fill from the edges) and heroes (1920×1080; backdrops fill it, other pictures sit in the
middle 1040 px so the bottom screen's 1240×1080 cut shows them whole) into the cache. Which picture shows is
`SystemArt.choose` and `ArtSets.pick`: uploads, then the system's own pick (`FolderStyle.webIcon/webHero/webLogo`) or
own set, then `Look.systemArt` (photos, logos, fanart), then the global set, the pack and the drawn art. Tests:
`SystemArtTest` (mapping, parsing made-up answers, precedence), `LookFileTest.fetchedSystemArtNeverTravels`.

## Code

`data/ScrapeConfig.kt` (settings, sources, modes), `data/Scraper.kt` (the run and per-game worker),
`data/ScrapeHits.kt` (`RunSources`), `data/ScrapeSources.kt` (network, saving media, libretro, ScreenScraper,
SteamGridDB), `data/ScrapeApis.kt` (IGDB, HowLongToBeat), `data/LaunchBox.kt` (streaming parser and index),
`data/LaunchBoxDb.kt` (download, refresh), `data/DetailsFill.kt`, `data/ScrapePlatforms.kt`,
`data/SourceTests.kt`, `ui/ArtSetup.kt`. Unit tests in `app/src/test` cover parsing, title matching, the Missing
modes and the platform table: `./gradlew testDebugUnitTest`.

See also [PRIVACY.md](PRIVACY.md).
