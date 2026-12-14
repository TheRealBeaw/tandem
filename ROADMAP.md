# Roadmap

A complete handheld frontend with nothing hidden: no telemetry, open formats, and data you can take with you.

## Milestone 1: a solid everyday library
- [x] Layout sized for handheld screens, on both the top and bottom screens
- [x] Library database: titles, descriptions, genres, developer, year and players, kept on device and exportable
- [x] Import existing metadata and artwork from Cocoon backups and ES-DE `gamelist.xml`, so switching costs nothing
- [x] Game menu (Y): favorite, hide, choose emulator, edit details
- [x] Search with a controller-friendly keyboard (games, apps and settings)
- [x] Sorting: name, recently played, most played, year, rating, recently added
- [x] Settings screen (controller-navigable, with search)
- [x] Games on the SD card and in more folders than `ROMs`, found by themselves when copied over (folder watching)

## Milestone 2: smarter collections and play tracking
- [x] Play time and play count per game, with a stats screen (sessions, streaks, CSV export) and a play journal
- [x] Automatic collections: Continue playing, Favorites, Recently added, Most played, Never played
- [ ] Virtual genre, developer and year folders from metadata, with no need to move files (genres done; developer and year to do)
- [x] Game switcher: see running games, jump between them, close them
- [x] System app: what runs and what fills your storage; close apps, clean up, delete files
- [x] Tandem Monitor: the real frame rate, judder, 1% lows and a verdict on what holds a game back; opened with any button
- [x] Android apps drawer, plus a dock
- [x] Optional Home-screen mode, and a controller Home button that works in every app

## Milestone 3: artwork and more systems
- [x] Scraping: LaunchBox and libretro thumbnails (no account), ScreenScraper, IGDB and SteamGridDB (your own keys), iiDB (an iiSU account), HowLongToBeat; runs in the background with progress on the bottom screen
- [x] Per-game art picker and manual art, and Find art on the edit screen for one game at a time
- [x] One cover rule for every view: the game's best picture for the spot, cropped to fill
- [x] A picker for each screen's background, with every picture's kind, size and source
- [x] Detect installed emulators automatically and offer every compatible one per system
- [x] PS Vita (Vita3K and native ports), PS4 (Bachata S4 and native ports) and Windows (GameNative, Winlator) support
- [x] Per-game emulator and core override

## Milestone 4: make it yours
- [x] Themes: 24 built-in themes, eight home layouts (Shelves, an icon grid with 1 to 5 rows, Carousel, Library, Console, Orbit, Spotlight and Stage), card styles, theme packs (see docs/THEMES.md)
- [x] Bottom-screen modes: details, art, animated art, clock, video snaps, widgets, and an in-game art or companion screen
- [x] Game manuals and guides (PDF, pictures, text) read page by page, on the bottom screen while playing too
- [x] Single-screen mode and swappable screens (X, animated)
- [x] Background music and UI sounds (three original grooves, nine sound packs), and game soundbites from iiDB
- [x] Bump and the Plaza: swap a small card with Tandems you pass, over Bluetooth, and meet them in a little square
- [x] Screensaver, also as Android's screensaver
- [x] Private mode for hidden games, folders and systems
- [ ] Backup and restore of everything to `ROMs/tandem/` (today: library and settings; home grid, widgets and journal to do)
- [x] RetroAchievements profile and progress

## Milestone 5: release
- [x] GitHub Actions builds and signed releases
- [x] F-Droid metadata
- [x] Translations (Arabic, Japanese, Chinese, French, Brazilian Portuguese, Spanish)
- [x] User guide and website, and the same guide inside the app (the Handbook)
