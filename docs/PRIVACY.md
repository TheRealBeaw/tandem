# Privacy

Tandem has no analytics, no telemetry, no ads and no account of its own. It does not phone home, apart from a daily
look at GitHub for a new version of Tandem, which sends nothing about you and can be turned off (see below).

## When Tandem uses the network

Only when you ask it to look something up online:

- **Scraping** (Settings › Library & art › Scrape library, "Scrape these games" in a system's Y menu, or
  "Find art" on a game's edit screen).
- **Choose from results** on a game's edit screen, which asks every configured source for pictures of that one game.
- **Test** on a source's setup card, which looks up one well-known game ("Super Mario Odyssey"), never yours.
- **Fetch system art** (Settings › Look & feel › System icons, the Scrape library screen, or "From the web" in a
  system's artwork studio), which fetches photos, logos and backdrops of the systems themselves (`SystemArtFetch.kt`).
- **Downloading the LaunchBox database**, only after you agree to it (the LaunchBox card, the welcome, or the
  question when you start a scrape that needs it). A scrape you start refreshes a month-old copy, only on Wi-Fi.

**Steam shortcuts' art.** After every library scan, a Windows game that is a `.steam` shortcut (a file holding a
Steam app id) and has no box art, hero or logo yet gets the missing ones from Steam's public store CDN
(`cdn.cloudflare.steamstatic.com/steam/apps/<app id>/`: `library_600x900_2x.jpg`, `library_hero.jpg`, `logo.png`),
saved like scraped art (`data/SteamArt.kt`). It sends only the app id, needs no account or key, never runs for a
hidden game and is blocked in private mode. Apart from the update check below, this is the one lookup Tandem makes
without being asked; a failed one is tried again after the next scan.

**Update check.** Once a day while Tandem is open (and when you press A on **Updates** in Settings › Play & system › Updates), Tandem asks GitHub's API for its latest release (`api.github.com/repos/ZahakJ/tandem/releases/latest`). The
request carries nothing but Tandem's user agent; GitHub sees your IP address, as with any download. Only when you
press **Update** does it download that release's APK and `SHA256SUMS` from github.com (`Updates.kt`). Opening the
update popup (which only you do) also downloads the release's screenshots, the `whatsnew-*.webp|png` files attached to
it, from github.com to Tandem's cache, for the preview; they are deleted once the update is installed. Turn the daily check off
with **Check automatically** (next to Updates); it is blocked in private mode, and builds made with
`-PselfUpdate=false` (for F-Droid) have no update check at all.

**Get a look** (Settings › Look & feel) reads the community gallery when you open it: `index.json` from
`raw.githubusercontent.com/ZahakJ/tandem-gallery/main/` (asked again only when it changed, by its ETag), the preview
pictures of the looks it shows, and a look's `.tandem` file when you pick one (its SHA-256 and size are checked against
the index before anything is installed). **From a link**, and a `tandem://look?url=…` link Tandem is opened with, download
one https file, after you say yes, and never from this device, the local network or a reserved address (checked
for the address, every address its name resolves to and each redirect, `GalleryUrls.safeUrl` in `data/LookGallery.kt`). Nothing about you or your library is sent; GitHub sees your IP address. Sharing a
look to the gallery opens GitHub's form in your browser; Tandem itself uploads nothing. A `.tandem` file holds only
look settings and pictures, from an allow-list (`SharedLook` in `data/LookFile.kt`): never games, play data, hidden
games, the PIN, accounts, keys, folder paths or device ids, and its pictures are re-encoded, which drops their metadata.

RetroAchievements is contacted only after you sign in, to show your profile and progress, and when you open
**Find match** in a game's Edit details (never for a hidden game). A game's whole list (Y › Achievements, `ui/RaUi.kt`)
is asked for once when it opens, and the in-game page on the bottom screen (`ui/RaCompanion.kt`) asks only when nothing
was kept; each answer is kept in `ra/progress-<id>.json` and **Sign out** deletes them. An achievement's comments
(`API_GetComments`, players' hints) are asked for only when A or a tap opens that achievement (`RaList.Hints`), kept
in memory for the session, never fetched ahead or while a game plays. Disc games are matched by rcheevos' disc hashes
computed on the device (`RaDisc.kt`), compared with the cached game list; neither files nor hashes are sent.

Steam's Web API is contacted only after you enter your own Web API key and account (Settings › Library & art ›
Accounts): once to check them (and to resolve a profile name you typed), then for each Steam game in your library when
you sign in or choose **Look up achievements**, when the game is highlighted and its record is over ten minutes old,
and once right after you come back from playing it, so Pip can say what you unlocked (`SteamAchievements.kt`). Never
for a hidden game. Each game's record is kept in `steam/<app id>.json` in Tandem's private storage; **Sign out**
deletes them.

Discord is contacted when you connect your Discord account, then only while a game plays (the Discord
status) and once to revoke the link when you disconnect. Tandem's release APKs include Discord's SDK (still off until
you connect); a build from source without it never contacts Discord. For a
game whose cover address isn't known yet, the Discord status looks one up once (LaunchBox's index on this device first, then libretro's folder listing, then
SteamGridDB if you entered a key; only sources that are on, never for a hidden game or in private mode).

While private mode is on, none of the above happens: every request Tandem makes stops before it leaves the device
(`NetGate` in `Offline.kt`: scraping and its downloads, the LaunchBox database, RetroAchievements, cover lookups, the
look gallery and remote pictures, which then come only from the picture cache), a scrape under way is stopped, and nothing is kept to
send later. With **Offline for hidden games** (off by default, needs Shizuku), starting a hidden game also
turns on airplane mode (and Wi-Fi off, if Android keeps it on in airplane mode) until the game's session ends; airplane
mode the user turned on is never turned off. Emulators' own network features are outside Tandem's control except
through airplane mode. See [Private mode](guide/privacy.md#private-mode).

Tandem never starts a scrape on its own or on a schedule (a scrape you start does keep running in the background until it finishes); the Steam shortcut art and the update check above are the only exceptions. The `INTERNET` permission exists only
for these features; `ACCESS_NETWORK_STATE` only lets Tandem warn you before a big download on mobile data.

## What is sent, and to whom

Each source can be turned off in Settings › Library & art › Set up sources; a source that is off is never contacted.

| Service | When | What it receives |
| --- | --- | --- |
| LaunchBox (gamesdb.launchbox-app.com, images.launchbox-app.com) | On by default, no account | Nothing about your games: the whole database is downloaded and games are looked up on the device. Then the chosen pictures are downloaded by their LaunchBox file names. |
| thumbnails.libretro.com | On by default, no account | The system's folder listing is downloaded once a week; then picture names derived from your game's file name or title. |
| ScreenScraper (api.screenscraper.fr) | Only if you entered developer credentials | Your ScreenScraper login (if set), the developer ID, and for each game: the file name, file size, system, and CRC32/MD5 of the file (only for files up to 64 MB). If the file isn't recognised, the game's title. |
| IGDB (id.twitch.tv, api.igdb.com, images.igdb.com) | Only if you entered a Twitch client ID and secret | Your client ID and secret (to Twitch, for an access token kept in memory), then the game's title and system. |
| SteamGridDB (steamgriddb.com) | Only if you entered an API key | Your API key and the game's title (also for the Discord status's cover lookup, when connected). |
| HowLongToBeat (howlongtobeat.com) | Off until you turn it on, no account | The game's title. |
| Wikidata (query.wikidata.org) and Wikimedia Commons (commons.wikimedia.org, upload.wikimedia.org) | When you fetch system art, no account | Wikidata: one SPARQL query naming your systems' Wikidata ids (only well-formed `Q` ids). Commons: the file names Wikidata gave (photo P18, logo P154), for their picture addresses, licence and author; then those pictures. Nothing about your games. |
| RetroArch assets (raw.githubusercontent.com/libretro/retroarch-assets) | When you fetch system art, no account | Each system's libretro name, as the icon's file name. |
| ScreenScraper and IGDB, for system art | When you fetch system art, only if set up and switched on | ScreenScraper: your login and developer ID for `systemesListe` (every system it knows; which ones you have isn't sent), then the chosen pictures. IGDB: your client ID and secret (to Twitch), then your systems' IGDB platform ids, then their logos from images.igdb.com. |
| Steam's video servers | Only for video snaps from LaunchBox | The trailer's address. |
| Steam's store CDN (cdn.cloudflare.steamstatic.com) | After a library scan, for `.steam` shortcuts missing art | The app id in the shortcut, as part of the picture's address. |
| RetroAchievements (retroachievements.org, media.retroachievements.org) | Only after you sign in (Settings › Library & art › Accounts) | Your username and web API key; the console's public game list with hashes (cached for a week); the ID of a matched game, for your progress in it and its list; the ID of an achievement whose comments (hints) you open; badge pictures. Games are matched by a hash computed on the device (disc games too, `RaDisc.kt`); neither the file nor the hash is sent. **Find match** in Edit details uses the same cached game list and sends nothing about the game; an ID you type or "No achievements" stays on the device. |
| Discord (discord.com, through Discord's Social SDK) | Only after you connect your account (Settings › Library & art › Accounts); every release includes the SDK, a build from source may not | Account linking through Discord's OAuth2 (PKCE, public client; Tandem never sees a password). While a game plays: its title, when the session started and the public address of its cover picture (thumbnails.libretro.com, cdn2.steamgriddb.com and similar, images.launchbox-app.com or images.igdb.com, which Discord's servers then fetch), or of the Tandem icon on the project site when no cover address is known. An address with a login or key in it is never sent: ScreenScraper's never, other addresses only without their query. Never for hidden games or while private mode is on. The connection opens when a game starts and closes a minute after it stops. |

**Hidden games are never sent anywhere**, and neither is any game in a hidden folder or hidden system (or inside a
hidden icon-grid folder). They are left out of every scrape, Tandem checks again right before
each lookup in case you hid a game mid-scrape, and "Choose from results" refuses to run for them. Android's cloud
backup takes nothing of Tandem's (`res/xml/data_extraction_rules.xml`, and `backup_rules.xml` for Android 11 takes files
only for a direct transfer), since its files name your games; a direct transfer to your own new device carries them, but
never account keys and logins or the no-backup folder.

Pictures you pick from the device stay on the device.

## Screenshots, clips and sharing

The game companion's **Screenshot** and **Clip** save to `ROMs/screenshots/` and `ROMs/clips/` on the device and
send nothing. A clip records the game's screen and sound, and your voice from the microphone (Settings › Two screens › While playing › Voice in
clips, on by default), only for the clip's 15 seconds or until you stop it; Android shows a "Recording a clip"
notification meanwhile. With Shizuku, Tandem gives itself Android's screen-capture grant and the microphone
permission so a clip starts without asking. **Share** in the Gallery hands a copy of one picture or clip to the app
you pick in Android's share sheet, and only that app can read it.

## Bump (Bluetooth LE, no network)

Bump (code: `pass/`, off by default) contacts no address. Over Bluetooth LE it advertises Bump's service
UUID with an 8-byte random token in the scan response (fresh every 13 to 17 minutes, never derived from the identity;
no device name, no transmit power), scans for that UUID in short windows, and swaps cards over GATT with another
Tandem: the finder reads a 16-byte nonce and the other side's public key (and stops there if it has that key blocked), writes its card signed (Ed25519) over that nonce, reads the other card
signed over its own nonce, and writes a wave byte. A card carries the character (16 bytes), the name (cleaned, ≤ 12
characters), a preset greeting number, the bump count, the public key, the signing time, and only if the owner
chose them a favourite game's title and the last-played title (never a hidden game's). The exchange is signed, not
encrypted. Scanning is declared `neverForLocation`, and Tandem doesn't ask for location. Nothing runs in private mode,
and behind a game only with Bump while playing on (a connected-device foreground service with a notification).
`plaza.json` (people met, blocks, your card) is in Tandem's backups but never in Android's cloud backup; the
identity seed (`pass-identity.bin`, sealed with an AES key held in the Android keystore) is in the no-backup folder.
User-facing detail: [Bump and the Plaza](guide/plaza.md).

## Notifications

The side panel (R2 on home) shows the device's notifications once you allow Tandem in Android's **Notification
access** (with Shizuku, Tandem can allow itself when you ask). They are read by `NoteListener` (`Notes.kt`) and kept
in memory only while the listener is connected: never written to a file, logged or sent. A opens one and Y clears
it, as Android would. In private mode the cards show only the app and the time.

## Where things are stored

- Downloaded pictures and clips: `ROMs/downloaded_media/<system>/<icon|hero|logo|screenshot_title|screenshot_gameplay|videos>/`.
  Tandem keeps a list of files it downloaded (in its private storage) so "Clear downloaded media" deletes only
  those, never art from other apps or pictures you chose by hand.
- System art you fetch: `ROMs/tandem/art/systems/<system>/<source>-<kind>.<ext>` with `credits.json` (source, licence,
  author, page, as the source gives them), listed with the other downloads so "Clear downloaded media" removes it; the
  icons and heroes made from it in the cache (`web-art/`). Which picture each system wears is in `icon-grid.json`
  (`webIcon`, `webHero`, `webLogo`), the choice for every system in `settings.json` (`Look.systemArt`). None of it is
  ever written into a shared look (`LookFile.localOnly`, and no `SharedLook` field for it).
- Notes (the Notes app and the companion's Notes): plain Markdown files in `ROMs/notes/<notebook>/<name>.md`, their
  pictures in `<name>.assets/` beside them (screenshots, drawings with their `.strokes.json`, pictures copied from the
  Gallery), and a `.game` file in each game's notebook naming the game. Nothing in them is sent anywhere; there is no
  sharing. A screenshot for a note is read from the game's screen on the device through Shizuku (`screencap`) and
  saved only in the note's folder: not in `ROMs/screenshots`, not on the clipboard, not added to Android's media
  library. The files are on shared storage, so any app with storage access can read them, and they stay after Tandem
  is uninstalled; they are not in Tandem's backups. A hidden game's notebook is left out of Tandem's lists while
  hidden games are hidden, but its files stay where they are.
- Game details: Tandem's private `library.json`.
- This week (`data/WeekBoard.kt`, `WeekPicks.kt`): worked out on the device from the library's details, play history,
  statuses, HowLongToBeat times already scraped and achievements already cached; it makes no network call of its own,
  and the taste profile is counted each time, never stored. Hidden games never take part, revealed or not. Its state
  (the switch, a salt made once on the device, not-for-me keys, what showed in the last eight weeks, this week's
  re-rolls) is Tandem's private `week.json`: in Tandem's backups under game data, never in a shared look.
- Account details (ScreenScraper login and developer credentials, IGDB client ID and secret, SteamGridDB key):
  Tandem's private `scraping.json`; the RetroAchievements key in `achievements.json` and the Steam Web API key in
  `steam.json` next to it. Passwords, keys and secrets are sealed there (`data/SecretSeal.kt`): AES-256-GCM, bound to
  their file and field, under a random key that is itself sealed by a key held in the Android keystore (`secrets.key`
  in the no-backup storage). Only user names stay readable. Where a handheld's keystore doesn't work, that random key is
  kept unwrapped in the no-backup storage, which other apps cannot read. Values from an older Tandem or a backup with
  keys are sealed the first time they are read. They are left out of the backups Tandem writes to `ROMs/tandem/backup`, because that folder is on shared storage,
  unless the user switches on **Account keys and logins** when backing up. They are never in Android's cloud backup
  (which takes nothing of Tandem's) or a device transfer.
- A cache of libretro folder listings in Tandem's cache folder (safe to clear at any time).
- Cover addresses for the Discord status: the box art's public address in `library.json` (`coverUrl`, set by a
  scrape), and the ones looked up for the Discord status in `discord-covers.json` in the cache folder.
- The Discord refresh token (only after connecting Discord, in builds with Discord's SDK), sealed the same way:
  `discord.json` in Tandem's no-backup storage (`noBackupFilesDir`), so it is never in Tandem's backups, Android's backups or
  device transfers. Disconnect deletes it and revokes it with Discord.
- The private mode PIN as a salted PBKDF2 hash, with the count of wrong tries (`private-pin.json`), and what Tandem
  changed to go offline for a hidden game (`offline.json`, only while it is offline): both in the no-backup storage,
  never in any backup.
- The LaunchBox index (only your systems) in Tandem's private `launchbox/` folder. "Download again" on the
  LaunchBox card rebuilds it.
