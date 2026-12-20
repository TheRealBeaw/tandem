# Privacy

Tandem keeps your library and play history on your device. There are no analytics, crash reports, ads or accounts of its own, and nothing phones home, apart from a daily look at GitHub for a new Tandem, which sends nothing about you and can be turned off.

**When it goes online.** Only for these, and each one sends only what it needs:

- **Scraping** artwork and details, only when you start it (for the whole library, a system, or one game), from the sources you leave switched on: LaunchBox, libretro thumbnails, ScreenScraper, IGDB, SteamGridDB, HowLongToBeat and iiDB. The last five are off until you add your own keys or switch them on.
- **RetroAchievements** and **Steam achievements,** only after you sign in with your own username or account and API key.
- **Discord status,** only after you connect your Discord account, and only while a game plays.
- **Get a look,** the community gallery, when you open it, and a shared look's file after you say yes.
- **The update check,** once a day while Tandem is open, and the download when you press Update. **Check automatically**, next to Updates in Settings › Play & system, turns the daily check off.
- **Steam's store pictures** for a Steam shortcut in your library that has no art yet: only the game's Steam app id is sent.

Private mode stops all of them.

**Bump,** off until you turn it on, never goes online: over Bluetooth LE it swaps a small signed card (a character, a name, a preset greeting, game titles only if you share them) with other Tandems in reach, under a random code that changes every 15 minutes. No location is asked for. The card is signed with a key that stays the same, so someone you have bumped into can tell it is you the next time; turn Bump off where you would rather not be recognised. See [Bump and the Plaza](docs/guide/plaza.md).

**Hidden games are never sent anywhere,** nor are games in hidden folders or systems. Android's cloud backup takes nothing of Tandem's, since its files name your games. Keys and logins stay in Tandem's private storage, sealed with a key held in the Android keystore, are kept out of Android's device transfers too, and go into one of Tandem's own backups only when you switch **Account keys and logins** on for it (the backup folder is readable by other apps).

**What it stores, all locally:**

- **About your games:** titles, descriptions, genres and other details, favorites, hidden games, your chosen emulator per game, artwork paths, and play history (play count, play time, sessions, last played). In Tandem's private storage.
- **Your settings,** journal notes, and the keys for the services you set up, next to it.
- **Downloaded artwork** in `ROMs/downloaded_media/`, where it stays yours (and other frontends can use it).

**Settings › Data & about › Back up Tandem** copies your library and settings as JSON to `ROMs/tandem/backup/` so you can read, keep or move them. Uninstalling Tandem deletes its private storage but not that backup.

The full version, with every service and exactly what it receives, is the [Privacy and scraping](docs/guide/privacy.md) page of the documentation, and the technical detail is in [docs/PRIVACY.md](docs/PRIVACY.md).
