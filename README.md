<p align="center">
  <img src="site/assets/brand/banner.png" alt="Tandem: games up top, Pip down below. A free, open-source game frontend for dual-screen Android handhelds." width="820">
</p>

<p align="center">
  <a href="https://github.com/ZahakJ/tandem/actions/workflows/ci.yml"><img src="https://github.com/ZahakJ/tandem/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://github.com/ZahakJ/tandem/releases/latest"><img src="https://img.shields.io/github/v/release/ZahakJ/tandem?color=8EECC8&label=release" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Android-11%2B-B8A8FF" alt="Android 11 and newer">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0--or--later-FFB4A2" alt="GPL-3.0-or-later"></a>
</p>

<p align="center">
  <img src="site/assets/screenshots/demo.webp" alt="A short tour of Tandem's home layouts on the AYN Thor's top screen: Console's tabs and the Nintendo 3DS's own world, Carousel turning a box round, Library changing its order, Spotlight's rail and Stage's pages." width="820">
</p>

**Tandem is a game frontend for Android handhelds with two screens, like the AYN Thor.** You pick a game on the top
screen and the bottom screen shows its art, details and play time. Press A and it opens in the right emulator. Press
Home mid-game, pick it again, and you're back where you were, not at the title screen. Free and open source.

**[Download](https://github.com/ZahakJ/tandem/releases/latest)** ·
**[Website](https://zahakj.github.io/tandem/)** ·
**[Docs](https://zahakj.github.io/tandem/docs/)** ·
**[Discussions](https://github.com/ZahakJ/tandem/discussions)** ·
**[Roadmap](ROADMAP.md)**

## What it does

- **Uses both screens.** Browse on top, details below. X swaps them. One screen works too.
- **D-pad first.** A opens, B goes back, Y has options for anything, Start opens the side panel. Touch works too.
- **Finds your emulators.** It knows 104 systems and offers the emulators you have installed for each. Add more in a
  JSON file, no rebuild. With Shizuku, a running game resumes instead of restarting.
- **Plays Switch ports natively.** Games that [Peanuts Native](docs/guide/switch.md) has rebuilt run as native apps
  (with Shizuku), and on a rooted handheld they share one save with Eden Duo.
- **Looks the way you like.** Eight home layouts you try on live, themes and theme packs, drawn system art or real
  console photos, nine sound packs and three original background grooves (Plaza, Lagoon, Terrace).
- **Tells you how a game really runs.** [Tandem Monitor](docs/guide/monitor.md) on the bottom screen counts the
  frames that reach the screen and says what holds a game back. During a game it is a view of the bottom
  screen's companion, beside the game's art, notes, captures and your few apps. On the Thor the middle button holds
  the companion up over the game, with the Monitor and the handheld's own switches (performance, fan, refresh rate,
  controller style…) a step inside, in place of AYN's. On any other handheld, a button you pick opens it over a game,
  with a press, a double press or a hold.
- **Meets other Tandems.** Make a character, turn on Bump, and swap a small card over Bluetooth with any Tandem you
  pass. Everyone you meet walks around your [Plaza](docs/guide/plaza.md). Off until you turn it on.
- **Private.** No ads, no account, no analytics. It goes online only for things you start ([details](#privacy)).

<table>
  <tr>
    <td width="61%"><img src="site/assets/screenshots/spotlight.webp" alt="The Spotlight home on the AYN Thor's top screen: Donkey Kong Bananza's art fills the screen, a rail of covers on the left, its logo, chips, story, details and play time on the art."></td>
    <td><img src="site/assets/screenshots/spotlight-bottom.webp" alt="The bottom screen at the same moment: the game's art and logo, with its chips, play time and description."></td>
  </tr>
  <tr>
    <td><img src="site/assets/screenshots/guide/system-bar.webp" alt="The system bar on Spotlight: six round coloured buttons in the middle of the top bar, Stats highlighted, the path reading Tandem › Stats."></td>
    <td><img src="site/assets/screenshots/guide/system-bar-bottom.webp" alt="The bottom screen at the same moment: the Stats preview, a bar for each day of the week, then today, the streak and the week's total."></td>
  </tr>
  <tr>
    <td><img src="site/assets/screenshots/orbit.webp" alt="The Orbit home: systems on a curved ring of round icons, the Nintendo 3DS in front with its games fanned out above."></td>
    <td><img src="site/assets/screenshots/ingame-art.webp" alt="The bottom screen while a game runs: its art and logo, session time, and the Game and Companion tabs."></td>
  </tr>
  <tr>
    <td><img src="site/assets/screenshots/shelf.webp" alt="A Nintendo DS folder in Shelf view: Pokémon Platinum turned out to show its cover, the other games as spines on a wooden shelf."></td>
    <td><img src="site/assets/screenshots/game-bottom.webp" alt="The bottom screen while a game still runs in the background: its art, Playing and the time, A Resume and Y Close."></td>
  </tr>
  <tr>
    <td><img src="site/assets/screenshots/plaza.webp" alt="The Plaza: a pastel town square with a fountain, benches and lamps, and your character by the fountain."></td>
    <td><img src="site/assets/screenshots/plaza-bottom.webp" alt="Your card in the Plaza on the bottom screen: your character, name, how many Tandems you have bumped into, and Bumping."></td>
  </tr>
</table>

<sub>Real screenshots from an AYN Thor: top screen on the left, bottom screen on the right.</sub>

## Coming from another frontend

Setup takes a few minutes: install, allow file access, pick your games folder, answer or skip a short welcome.
Tandem never changes another frontend's files, so your old one keeps working.

What Tandem picks up by itself:

- **Your games, where they are.** Any folder, on the device or an SD card. A folder per system (`n3ds`, `3DS`,
  `Nintendo 3DS` all work), the `ROMs/<system>` layout ES-DE and Cocoon use, or everything mixed together.
  Subfolders become folders.
- **Your emulators.** Installed ones are found and offered for each system. Cocoon and Daijisho platform files in
  `ROMs/platforms/` are read too, so what they could launch, Tandem can.
- **Your artwork.** Art in `ROMs/downloaded_media/` (ES-DE's layout) is used as it is.
- **Your details.** The first scan reads ES-DE `gamelist.xml` files and Cocoon backups: titles, descriptions,
  genres, favourites, play time and art paths. It only fills gaps.
- **Cocoon looks.** Cocoon theme packs show up in Settings, and **Import my Cocoon setup** brings over your home grid,
  folders and theme (you can undo it).
- **PC games.** Games installed in DroidDeck and GameNative join the Windows system, with their art (needs Shizuku
  with root).

No art yet? LaunchBox needs no account: one download and you can scrape. [Getting started](docs/guide/getting-started.md)
walks through it, and [Importing](docs/guide/importing.md) has the details.

## Features

**Playing**

- Resume a game that's still open. Hold **Select** for the game switcher: a card for each running game, to resume or
  close, and **Close all** (needs [Shizuku](https://shizuku.rikka.app/)).
  On Console the running game greets you live in the hero, with Resume and Close.
- While you play, the bottom screen shows the game's art and session time, a companion with Pip, quick controls
  and the few apps you choose (Discord, a browser, on the bottom screen), the manual, notes, or stays free for
  emulators that use it.
- Switch games in Eden Duo or natively in Peanuts Native, with one save across them (needs root). A game built in
  both Peanuts apps plays in the official one, and with root its save comes along. Unpacked game folders and games
  kept only as a Peanuts `.nup` package count as games too; a game you have both ways shows once.
- **Other app…** plays a game, or a whole system, in any installed app: a port, or an emulator Tandem doesn't know yet.
- Stream PC games with Moonlight; per-game performance and fan modes on AYN handhelds; Do Not Disturb while you play.

**Your library**

- **This week:** every Monday, a board of picks from your own library, each with the reason: a Pick of the week,
  Because you finished, Almost there and more. X re-rolls just the row you're on. Worked out on the handheld.
- **Surprise me** (Select) spins a reel of covers and stops on a game for you.
- Folders as a grid, list, bookshelf, cartridge case or carousel, each layout opening them its own way; smart folders with rules (rating, developer, play
  time…); collections, favourites and Up next. Multi-disc games are one tile.
- Search with filters by system, genre, year, rating, status and more.
- A story too long for its box scrolls by itself when you rest on a game; **R3** reads it whole, on every layout.
- Art and details from LaunchBox and libretro (no account), ScreenScraper, IGDB, SteamGridDB (your keys),
  [iiDB](https://iidb.iisu.network) by iiSU (your iiSU account) and HowLongToBeat, scraped in the background.
  **Get a key** opens the source's key page in the browser, and a key you copied there goes in with one press. Pictures come big enough to stay sharp on both screens.
- One edit screen per game: art, details, how it plays, where it lives. Its **Art** shows the top and bottom screens as they
  will look, each with its picture and who chose it: Tandem's pick, or yours from every picture the game has.
  **Find art** says what it found, and what to
  try next when it found nothing ([Editing a game](docs/guide/library.md#editing-a-game)).

**Progress**

- Play time, sessions and streaks in a stats screen, and a status for every game (backlog, playing, finished...).
- Tandem's own trophies on every system, RetroAchievements with full lists and players' hints, and Steam
  achievements.
- Notes per game as plain Markdown: checklists, sketches, and screenshots from the bottom screen.

**Make it yours**

- Eight home layouts, tried live from **Start › Layout**: Shelves, an icon grid, the Carousel cinema (one game at a
  time, X turns its box round), Library (every game in one list with filters and orders), the Console dashboard
  (tabs, and each system opens as its own world), Orbit, Spotlight and Stage. L1 and R1 always make the next bigger
  move: a tab, a reel, a page, an order.
- Covers drawn by one rule everywhere: the game's best picture for the spot, cropped to fill, never blown up.
- Built-in themes and theme packs (Cocoon's work too), animated or picture wallpapers, your own pictures and GIFs as
  tile art, 15 widgets.
- Real system art from the web, or Tandem's own drawn art sets.
- Three original background grooves (Plaza, Lagoon, Terrace), nine UI sound packs, or your own music. With iiDB,
  **Game soundbites** play a short clip of the game you rest on, and the music steps back under it.
- Share your look, or get one from the community gallery.
- English, العربية (every screen mirrors), 日本語, 简体中文, Français, Español and Português (Brasil); Gregorian, Hijri or Chinese calendars.

**Everyday**

- Home-screen mode with an apps drawer, a dock and a screensaver.
- **The system bar:** the Plaza, Stats, Trophies, Journal, Gallery and Up next as coloured buttons in the middle of the
  top bar, on every layout, and the other screen previews the one you highlight. Files, Notes and the other tools are
  in **Start › Tools** ([The top bar](docs/guide/controls.md#the-top-bar)).
- A **Gallery** of your screenshots and clips, sorted by game: share one, or select several and delete them at once.
- Quick settings (hold Start), a notifications panel, Bluetooth pads with a working Home button and Nintendo-style
  A/B per controller. Wi-Fi and Bluetooth show green when connected and grey when not, on the tiles and the status
  pill on both screens. Hold A on either tile for what's nearby, strongest first, with a search and Sort & filter;
  join a network or pair a device from the pad.
- **System** shows what's running and what fills your storage: close apps, browse folders, delete files
  ([System](docs/guide/system.md)).
- **Tandem Monitor** on the bottom screen: the frame rate that really reached the screen, judder, 1% lows and a
  one-line verdict (GPU-bound, thermal throttling, uneven pacing…), with Pip in the corner. On the Thor the middle
  button opens it over any game, with refresh rate, performance and fan on the page and AYN's other switches,
  brightness and volume one press away. In a game a press swaps the game's bottom screen and the companion, and a
  hold darkens the bottom screen. It reads every emulator, GameNative included. The frame rate can also show as a tag beside the play time on the
  game's bottom screen ([Tandem Monitor](docs/guide/monitor.md)).
- **The Handbook:** this whole guide, built into the app and read with the pad. Search, contents on the bottom screen,
  real button glyphs, and **Y › Learn more** on any setting opens its part ([The Handbook](docs/guide/handbook.md)).
- A tour of what's new after each update, updates in one press, and a bug report without adb.
- Settings on eight tiles with a search, and a small glyph for every row.
- Light when idle: half a minute after your last press, Tandem stops animating and draws almost nothing.

**Bump and the Plaza**

- Make a character of yourself in **Me**: face, eyes and eye colour, hairstyles, hats, outfits, glasses and more.
  L1 and R1 switch tabs; the Card tab holds your name, a greeting and a favourite game.
- Turn on Bump and carry your handheld around. When another Tandem with Bump on comes within Bluetooth range, a
  phone included, you swap a small card.
- Everyone you met walks around your Plaza, a little town square whose sky follows the clock. Wave back, hide or
  block anyone.
- Off until you turn it on; no internet, no account. Android 12 or newer. ([How it works](docs/guide/plaza.md))

## Privacy

No ads, no accounts, no analytics. Tandem goes online only for things you start: scraping art, fetching system art,
RetroAchievements or Steam if you sign in, the Discord status if you connect it, and the look gallery. Two exceptions
run by themselves: a daily check on GitHub for a new Tandem (you can turn it off), and Steam store pictures for Steam
shortcuts that have no art. Private mode keeps all of it offline. [What each service receives](docs/guide/privacy.md).

## Supported systems

Tandem detects the emulators you have installed and offers every one that fits. A few of the 104 systems it knows:

| System | Emulators |
| --- | --- |
| Nintendo 3DS · DS | Azahar · melonDS, DraStic, RetroArch |
| Switch · Wii U · Wii and GameCube | Eden Duo, Eden, Peanuts Native · Cemu · Dolphin |
| Game Boy, Color, Advance · NES · SNES · N64 | RetroArch cores (mGBA, Gambatte, Mesen, Snes9x, Mupen64Plus…) |
| PlayStation · PS2 · PSP · Vita · PS4 | DuckStation · NetherSX2, ARMSX2 · PPSSPP · Vita3K · Bachata S4 |
| Dreamcast · Saturn · Genesis, Master System, Game Gear | Flycast, Redream · Yaba Sanshiro · RetroArch |
| Arcade · Windows · DOS · ScummVM | FinalBurn Neo, MAME · GameNative, Winlator · DOSBox Pure · ScummVM |

Missing one? Add it to `platforms.json`, no rebuild needed: see [Systems and emulators](docs/guide/platforms.md).

## Install

- **[GitHub Releases](https://github.com/ZahakJ/tandem/releases/latest):** open `tandem-<version>.apk` on your
  handheld. Tandem then tells you about new versions and installs them when you press Update.
- **[Obtainium](https://obtainium.imranr.dev/):** add `https://github.com/ZahakJ/tandem`.

Android 11 or newer. Bring your own games: Tandem doesn't include games, BIOS files or emulators, and never downloads
them.

## Quick start

1. Put your games in any folder, one subfolder per system. `ROMs/` in internal storage is the default.
2. Open Tandem and allow **All files access**.
3. Pick your games folder when asked, so emulators that need it can open your games.
4. Optional: allow Tandem in Shizuku for resume.
5. Art with no account: **Settings › Library & art › Set up sources › LaunchBox › Download**, then **Scrape library**.

More in [Getting started](docs/guide/getting-started.md), and [Setting up on the AYN Thor](docs/guide/ayn-thor.md).
The same guide ships inside Tandem as the **Handbook**: it sits in the dock of a new install, and every setting has
**Y › Learn more**.

## Documentation

All of it is at **[zahakj.github.io/tandem/docs](https://zahakj.github.io/tandem/docs/)**, built from [`docs/`](docs/).
On the handheld, the same pages are in Tandem's **Handbook** (no internet needed).
The [guide index](docs/guide/README.md) lists every page. Good places to start:

| | |
| --- | --- |
| [Getting started](docs/guide/getting-started.md) | Install, your games, first launch, art with no account |
| [Every setting](docs/guide/settings.md) | Every row in Settings, with its default |
| [Controller reference](docs/guide/controls.md) | Every button on every screen |
| [Your library](docs/guide/library.md) | Folders, This week, collections, achievements, play time, backups |
| [Systems and emulators](docs/guide/platforms.md) | The `platforms.json` reference |
| [Switch games](docs/guide/switch.md) | Eden Duo, Peanuts Native and one save |
| [Themes](docs/guide/themes.md) | Layouts, packs, art sets, sounds and music |
| [Bump and the Plaza](docs/guide/plaza.md) | Your character, bumping into other Tandems, privacy |
| [System](docs/guide/system.md) | Memory and storage: closing apps, cleaning up, deleting files |
| [Tandem Monitor](docs/guide/monitor.md) | The real frame rate, judder and what holds a game back |
| [Privacy](docs/guide/privacy.md) · [FAQ](docs/guide/faq.md) | What goes where; common fixes |

## Building

Android Studio, or the Gradle wrapper on Linux, macOS or Windows, with JDK 17 and the Android SDK (platform 34,
build-tools 34.0.0):

```sh
git clone https://github.com/ZahakJ/tandem && cd tandem
./gradlew assembleDebug
```

In Android Studio, open the folder and press Run. Every pull request also gets a debug APK from CI.
[Building from source](docs/guide/building.md) has the details: the optional NDK and Discord SDK, release builds
(`-Ptandem.noDiscord` without Discord), tests, and Nix. To preview the website and docs:

```sh
node scripts/build-docs.mjs && python3 -m http.server -d site 8000
```

## Contributing

Bug reports, ideas, emulator entries, translations, themes and code all help. Small pull requests are easiest to
review. See [CONTRIBUTING.md](CONTRIBUTING.md). Questions, ideas and setups to show off go to
[Discussions](https://github.com/ZahakJ/tandem/discussions); bugs go to [Issues](https://github.com/ZahakJ/tandem/issues). Security problems go privately, as in [SECURITY.md](SECURITY.md).

## License

GPL-3.0-or-later. See [LICENSE](LICENSE), with an additional permission to ship Discord's Social SDK for Discord
status in [LICENSE-EXCEPTION.md](LICENSE-EXCEPTION.md). Tandem uses the Nunito typeface (SIL Open Font License). It is an
independent project, not affiliated with AYN or any emulator project. Game titles and artwork in the screenshots
belong to their owners.
