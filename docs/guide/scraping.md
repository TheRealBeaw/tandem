# Artwork and scraping

Tandem can download box art, logos, hero art, screenshots and game details for your library. It's optional, it's only ever started by you, and the easiest way needs no account at all.

> [!TIP]
> **Art with no account:** **Settings › Library & art › Set up sources › LaunchBox › Download** (a one-time download of LaunchBox's games index, about 105 MB), then **Settings › Library & art › Scrape library › Start scraping**.

## Art with no account

Two sources work with no sign-up at all, and between them they cover most libraries.

- **LaunchBox** is a big free games database with box art, logos, fanart, screenshots and details, strong for modern systems (Switch, Wii U, Vita, PC) as well as classic ones. Tandem downloads its index once and looks your games up on the handheld itself, so **nothing about your games is sent anywhere**. If you come from Cocoon, whose scraper works with no setup, this is Tandem's closest equivalent.
- **libretro thumbnails** is always ready. It is great for classic systems and has nothing for Switch, Wii U or PC games.

![The Artwork & details setup popup: six source tiles in the order they are asked, left to right (ScreenScraper, LaunchBox, IGDB, SteamGridDB, libretro thumbnails and HowLongToBeat), each with its icon, what it needs, what it gives and its state.](../../site/assets/screenshots/guide/set-up-sources.webp "Settings › Library & art › Set up sources")

1. Open **Settings › Library & art** (<kbd>Start</kbd> › **Settings**) and press <kbd>A</kbd> on **Set up sources**. The **Artwork & details setup** popup shows every source as a tile, in the order they are asked (left to right), with what it needs and its state.
2. Highlight **LaunchBox** (its state says **Not downloaded**) and press <kbd>A</kbd>. Its card explains what it gives.
3. Press <kbd>A</kbd> on **Download (105 MB)**, then **Download** in the question. Wi-Fi is better; on a metered connection the question says so. Pip says "LaunchBox is ready: … games ✨" when it's done. Only your systems are kept.
4. Optional: **Test** looks up one well-known game on the device and shows ✓ with what it found.
5. **Done**, then <kbd>B</kbd> to close the list. Back on Library & art, press <kbd>A</kbd> on **Scrape library**, and on the scrape screen press <kbd>A</kbd> on **Start scraping**.

![LaunchBox's card: No account needed with its two notes on the left; what it gives, what it sends and how many games are on this device on the right; and the Turn off, Download again, Test and Done buttons.](../../site/assets/screenshots/guide/launchbox-card.webp "The LaunchBox card")

You can also skip step 3: when you start a scrape and LaunchBox hasn't been downloaded, Tandem asks **Download LaunchBox's games database?** with **Download & scrape** (download it, then scrape) or **Skip LaunchBox** (scrape with the other sources).

<details>
<summary>How the LaunchBox copy stays fresh</summary>

LaunchBox's index refreshes by itself when it is a month old and you start a scrape on Wi-Fi. Once it is on the device, Tandem also fills in missing descriptions, genres, year, developer and players after every library scan, from the copy on the handheld, without going online.

</details>

> [!NOTE]
> **Already have art?** Tandem uses what is already in `ROMs/downloaded_media/` (the folders ES-DE and similar frontends write), and the first scan brings over the art and details in your ES-DE gamelists and newest Cocoon backup: see [Importing](importing.md). A scrape in **Fill in what's missing** mode (the default) counts that art and only fetches what is still missing.

### Example: box art for a Switch library, no account

Here is a whole run from start to finish. You have 40 Switch games, some with no box art, and you never set up any source.

1. **Settings › Library & art › Set up sources**, <kbd>A</kbd> on **LaunchBox**, <kbd>A</kbd> on **Download (105 MB)**, **Download**. Wait for "LaunchBox is ready".
2. **Done**, <kbd>B</kbd>, then <kbd>A</kbd> on **Scrape library**.
3. On the scrape screen, **Games** says **All systems**: press <kbd>◀</kbd> / <kbd>▶</kbd> until it says **Nintendo Switch**. The right side says something like "40 games to check · 12 without box art yet", and under it the sources that will be asked (with no keys, `LaunchBox › libretro`).
4. Leave **Mode** on **Fill in what's missing** and press <kbd>A</kbd> on **Start scraping**. With two screens, Tandem goes back to the library and the progress card shows on the bottom screen ("Scraping in the background"); the top bar shows **✦ Scraping 5/40**. You can keep browsing; the scrape pauses while a game plays. The card counts games **found**, given **details**, **not found** and already **complete**, with **Pause**, **Cancel** and **Close** to tap.
5. When it's done the card sums it up ("New art for 12 games · details for 30") for half a minute. **Scrape library** again shows the finished run: **All done!**, the new covers, and **Missed**, the games no source knew, to pick art for by hand (<kbd>Y</kbd> › **Edit game** › **Art**).

![The scrape card on the bottom screen while a scrape runs: Finding art…, 196 of 198, the source being asked and the time left, with Pause and Cancel.](../../site/assets/screenshots/guide/scrape-running.webp "A scrape under way")
![The scrape card at the foot of the bottom screen after a scrape: New art for 5 games · details for 173, with the found, details, missing, failed and complete counts.](../../site/assets/screenshots/guide/scrape-done.webp "A finished scrape on the bottom screen")

## Better coverage with free keys (optional)

Four sources use personal credentials. None is needed; each adds art the others may not have. LaunchBox, libretro thumbnails and HowLongToBeat need none.

<details>
<summary>Why Tandem can't come with keys built in</summary>

These services hand out keys to a person or a project, and their terms don't allow publishing them. Tandem is open source, so a key built into it would be readable by anyone, shared by every user (one quota for all of them) and soon revoked. So each person registers their own free key, which also gives them their own quota.

</details>

### iiDB (personal API key)

Open **Settings › Library & art › Set up sources › iiDB**. Choose **Get a key**, sign in to iiSU and copy the iiDB key from your profile. Paste it in **API key**. Tandem checks access and stores the key encrypted on this device. To remove it, save the field empty.

A scrape can fetch box art, backgrounds, logos and screenshots for matched games. Ambiguous titles are skipped. Move iiDB earlier in the source list to prefer its art. The usual scrape modes and artwork locks apply.

iiDB is the game art database of iiSU: [iidb.iisu.network](https://iidb.iisu.network).

### SteamGridDB (free key, best for PC and Switch)

Community-made covers, hero art and logos, matched by title. Great for PC and Switch games: for Switch and Switch 2 it asks for its tall 600 × 900 covers first, so the box looks like the real case.

1. **Settings › Library & art › Set up sources**, <kbd>A</kbd> on **SteamGridDB**, then <kbd>A</kbd> on **Get a key**. The browser opens [steamgriddb.com/profile/preferences/api](https://www.steamgriddb.com/profile/preferences/api) on the top screen. Sign in with a Steam account.
2. Generate an API key and copy it (touch and hold it, **Copy**).
3. Come back to Tandem: back out of the browser, or pick Tandem in Recents. The card lands on **Use the copied key (b63…)**: press <kbd>A</kbd>. Only the key's first three characters ever show.
4. Tandem tests the key at once: the card should say "Found Super Mario Odyssey with … heroes".

No browser on the handheld? Get the key on a computer or phone, then <kbd>A</kbd> on **API key** and type it on the on-screen keyboard. If you copied it some other way, <kbd>R1</kbd> on the keyboard pastes it.

![SteamGridDB's card: Free account and the three steps to get a key on the left, what it gives and sends on the right, the API key field showing Not set, and Turn off, Test and Done.](../../site/assets/screenshots/guide/steamgriddb-card.webp "The SteamGridDB card")

### ScreenScraper (optional, needs developer credentials)

ScreenScraper matches the game file itself by checksum, and has box art, fanart, logos, screenshots, video snaps and details for almost every system. It is the one source that needs more than a quick key:

1. **Get a key** on its card opens [screenscraper.fr](https://www.screenscraper.fr): make a free account there.
2. Ask for API access in its forum ("Demande d'accès à l'API") to get a **developer ID and password**. ScreenScraper gives these to software developers, and publishing them in open-source code would break its rules, so Tandem can't ship one.
3. On the ScreenScraper card, enter **Developer ID** and **Dev password** (on the keyboard, <kbd>R1</kbd> pastes what you copied). Optionally also **Your login** and **Your password** (your own account): that gives you your account's daily quota and up to 4 requests at once instead of the shared anonymous quota.
4. Once both are in, Tandem tests them by itself; **Test** runs it again.

### IGDB (free Twitch application)

Twitch's games database: covers, artwork, screenshots and details, good for newer games.

1. **Get a key** on the IGDB card opens [dev.twitch.tv/console/apps](https://dev.twitch.tv/console/apps) in the browser. Sign in (Twitch asks for two-factor sign-in).
2. **Register Your Application**: any name, OAuth redirect URL `http://localhost`, category "Application Integration", client type "Confidential".
3. Copy the **Client ID** and come back to Tandem: **Use the copied key (gp7…) as Client ID** puts it in.
4. **Get a key** again, press **New Secret**, copy the **Client Secret**, come back: **Use the copied key (41v…) as Client secret**. Tandem tests the pair at once.

### HowLongToBeat (no account, off until you turn it on)

How long a game takes: main story, main + extras and 100 %, shown on the bottom screen beside your play time. It uses the website's own search rather than an official API, so it is off until you press **Turn on** on its card; if the site changes, scrapes just skip it with a note.

## Setting up sources

One popup holds every source: turn them on and off, add keys, test them and choose the order they're asked in.

**Settings › Library & art › Set up sources** opens the **Artwork & details setup** popup (the first-run welcome has the same sources as its Artwork & details step). The same sources are also in the scrape screen, under **Sources**.

| In the list | What it does |
| --- | --- |
| The D-pad | Moves between the tiles |
| <kbd>A</kbd> on a source | Opens its card: what it gives, whether it needs an account, exactly where to get a key, and what it sends |
| <kbd>L1</kbd> / <kbd>R1</kbd> on a source | Asks it earlier or later: the tile moves one place, and the highlight with it |
| <kbd>B</kbd> | Done |

**The order.** A scrape asks the first source for everything, then each next one only for what is still missing. The default order is ScreenScraper, LaunchBox, IGDB, SteamGridDB, libretro thumbnails, HowLongToBeat, iiDB; a source without its keys is simply skipped, so with no keys the order is in effect LaunchBox, then libretro. For pictures the order only breaks ties: a source that has one from your region beats an earlier source that has it from another, and the sources after one that has it are not asked.

<details>
<summary>What a source's state and card show</summary>

A source's state: **Ready**, **Needs a key** (it will be skipped), **Not downloaded** (LaunchBox), **✓ Works** or **✗ Test failed** after a Test, **Downloading …%**, or **Off**.

On a card: the steps, what it gives and sends, the key fields (each says **Not set**, **Optional** or **Saved ✓**, or shows what you typed; <kbd>A</kbd> edits it), then **Turn off** / **Turn on**, **Download** (LaunchBox), **Get a key** (SteamGridDB, IGDB, ScreenScraper, iiDB), **Test** and **Done**. The filled button is the obvious next step: **Turn on**, **Download**, **Get a key** while a key is missing, or **Test** once the keys are in.

**Get a key** opens the page that hands out the key in the default browser, on the top screen. When you come back, the card is where you left it, on the key. If what you copied looks like that source's key (SteamGridDB: 32 characters, 0–9 and a–f; Twitch: 30 letters and digits), **Use the copied key (b63…)** sits over the key fields, highlighted, and one press saves it. It shows the key's first three characters, never more, and a secret field stays **Saved ✓**. Android may say Tandem read the clipboard: it reads it only on a card still missing a key, and on coming back from **Get a key**.

A key you save is tested at once, typed or copied. **Test** does one real lookup of a well-known game (never one of yours) and shows ✓ with what it found, or ✗ with the reason: "Needs an API key", "Couldn't reach it. Check the Wi-Fi and try again", "It answered with an error (401)" and so on.

</details>

## Starting a scrape

You can scrape the whole library, one system or folder, or a single game:

| From | Scrapes |
| --- | --- |
| **Settings › Library & art › Scrape library** | The scrape screen, for all systems or one (<kbd>A</kbd> on **Games** opens a grid of your systems) |
| <kbd>Y</kbd> on a system or one of its folders › **Scrape these games** | The scrape screen, for that system or folder |
| <kbd>Y</kbd> › **Edit game** › **Find art** | That game alone, at once, asking for the same as Scrape library but fetching it all again (never replacing locked fields): box art, hero, logo and screenshot, plus the extras and details you picked. Highlighted on a game missing one; the card says which source it is asking, then what it found or where it looked in vain, with **Another name…**, **Choose from results**, **Pick a picture** and **Set up …** under it when nothing turned up (see [Editing a game](library.md#editing-a-game)) |
| <kbd>Y</kbd> › **Edit game** › **Art** › **Choose from results** | Shows what every source has for that game; <kbd>L1</kbd> / <kbd>R1</kbd> switch between box art, hero and logo; **From this device** opens Tandem's picture browser for a picture of your own: ROMs, Tandem art, Pictures, Downloads or any folder, by D-pad, with **Files app** and **Photos** a press away |

**Sharper art.** Tandem keeps pictures big enough for the place they fill: box art up to 1024 pixels, heroes 2560, logos 1200, title screens and screenshots 1920 (a full top screen). From SteamGridDB it takes the biggest grids and heroes first. Art downloaded by Tandem 0.11 or earlier was kept smaller (box 640, hero 1280) and isn't fetched again by itself: on such a game, **Find art** says which pictures can be sharper now (the pill says **Sharper**) and <kbd>A</kbd> fetches them again for that game. Pictures you chose yourself stay as they are. To do many games at once, use **Scrape library**: either mode fetches them again.

**On the bottom screen** a big hero leads (cropped to its busiest part), then whatever fills the screen sharply: a 16:9 screenshot or title screen beats a small 1920 × 620 banner, which would show as a thin band, and among pictures of one kind the biggest wins. When the best one is still too small to fill it without going soft, it is shown whole over a blurred copy of itself instead of blown up. To choose yourself, pick a picture for each screen in [Edit game › Art](library.md#the-pictures-on-the-screens).

![The scrape screen: Games on All systems, Fill in what's missing or Redo everything, then the art kinds as tiles with a real picture from your games, ticked when on (Box art, Hero, Logo), Title screen off; on the right 172 games to check, 1 game needs art and 34 need details, a note on the mode and Start scraping.](../../site/assets/screenshots/guide/scrape-library.webp "Settings › Library & art › Scrape library")

The scrape screen's options:

| Option | Default | What it does |
| --- | --- | --- |
| Games, Folder | All systems | Which games: <kbd>A</kbd> opens a grid of your systems with their icons, then of that system's folders |
| Mode | Fill in what's missing | Two side by side; <kbd>◀</kbd> / <kbd>▶</kbd> moves between them. **Fill in what's missing**: every game missing any art or details gets just that. **Redo everything**: fetch it all again and replace it. Either way, art and details you picked or edited by hand stay. The right side counts the games that need art and details |
| Artwork | Box art, Hero, Logo, Gameplay screenshot | A tile for each kind, showing it from one of your games. Box art, Hero, Logo and Gameplay screenshot are always fetched (their tiles say **Always fetched**), the same as **Find art**; <kbd>A</kbd> switches the extras: Title screen, Video snap (about 3 MB a game), and **Physical box** (real box and spine scans for the Shelf view, kept apart from your box art) |
| Game details | On | A switch, then a chip for each: Name, Description, Genres, Developer & publisher, Release year, Players, Rating and Time to beat (HowLongToBeat) |
| Region & language | from your device | Which box art, pictures with text and description to prefer: the five regions (USA, Europe, Japan, Brazil, World) side by side, the languages in a grid |
| Sources | | The sources in the order they are asked, with each one's state. <kbd>A</kbd> opens **Set up sources**, the one place to set them up and change their order |

<details>
<summary>Which kind of art shows where</summary>

Highlight an art tile and the note beside **Start scraping** says what that kind is and where Tandem shows it:

| Kind | Where it shows |
| --- | --- |
| Box art | The cover on every game card, on the shelves and with a game's details. The one picture every layout uses |
| Hero | Wide key art: behind a game's details on the bottom screen, the Spotlight backdrop and the art behind a highlighted game |
| Logo | The game's name drawn as art, over the hero on the bottom screen and in Spotlight instead of plain text |
| Title screen | Behind a game that has no hero, and one of the pictures the bottom screen picks from |
| Gameplay | A still from play: behind a game with no hero or title screen, and one of the pictures the bottom screen picks from. It doesn't move |
| Video | A short clip that plays over the hero a moment after you highlight a game, only while **Settings › Two screens › Art & video › Video snaps** is on |
| Physical box | Real scans of the box's front and spine, for the Shelf view and box-shaped covers |

</details>

**Start scraping** runs it in the background: with two screens the progress card is on the other screen and you can keep browsing; the top bar shows **✦ Scraping 12/40** wherever you are. A scrape pauses while a game is in front and carries on when you're back. On the progress screen: **Stop**, **Pause** / **Resume**, **Keep browsing**; at the end **Done**, **New scrape** and **Missed**.

<details>
<summary>Where scraped pictures are saved</summary>

Scraped pictures are saved in `ROMs/downloaded_media/<system>/<kind>/`, named like the game file, the layout ES-DE reads, and **Clear downloaded media** removes only what Tandem downloaded. More detail on files, matching and each source is in the [scraping reference](../SCRAPING.md); what each source receives is in [Privacy](privacy.md#what-is-sent-and-to-whom).

</details>

## System art

Scraping fetches art for your **games**. **System art** is art for the **systems themselves**: a photo of the console, its logo, a banner, fanart or a background, a controller, the kind of pictures other frontends show on their system screens. Like scraping, it is only fetched when you ask.

> [!TIP]
> **Real art for every system:** **Settings › Look & feel › System icons › Fetch system art**, then **Real art** › **Console photos**, **Logos** or **Fanart backdrops**.

**Fetch system art** is in three places, and fetches for every system in your library or just one:

- **Settings › Look & feel › System icons › Fetch system art**: every system. Press <kbd>A</kbd> again while it runs to stop it.
- **Settings › Library & art › Scrape library**, at the bottom: **System art › Fetch system art**, every system.
- <kbd>Y</kbd> on a system › **Edit** › **Look** › **Artwork**: **From the web › Fetch from the web** on the Icon, Hero or Title page, that system only.

The row shows how far it is (**12/40**), then how many systems have art; a toast says when it starts and when it is done. On mobile data it asks first; in private mode it doesn't run.

Where it comes from, in the order Tandem prefers them when two give the same kind of picture:

| Source | What it gives a system | Account |
| --- | --- | --- |
| **ScreenScraper** | Wheel (logo), photo, illustration, controller, fanart, background and marquee (banner) | Only when you've set it up for scraping |
| **Wikimedia Commons** (through Wikidata) | A photo of the console (most are Evan-Amos's public-domain photos) and its logo, see-through | None |
| **IGDB** | The platform's logo | Only when you've set it up for scraping |
| **RetroArch** | RetroArch's own coloured system icon (CC BY 4.0, by libretro) | None |

ScreenScraper and IGDB are asked only when they are switched on and set up in **Set up sources**. LaunchBox's games index has no pictures of the systems, and libretro's thumbnails are for games only, so neither is asked.

### Choosing it

- **For every system at once:** **Settings › Look & feel › System icons › Real art**. **Console photos** puts each console's photo on its icon (fitted on the system's colour, never cut; a photo shot on white loses the white around it) and on its hero; **Logos** puts the logo on the icon and fanart or the photo on the hero; **Fanart backdrops** puts fanart (else a background, then the photo) on the hero. Each also uses the logo as the title over the hero. A console photo is never covered: where the logo and the name card would sit on a hero, the other screen lays them out round the console instead (the logo small at the top, the console in the middle, the name card below it; on a wide screen the console on one side, the logo and the name on the other), and the icon grid's hero banner puts the console at the far side from the name. Backdrops keep filling the screen. A system with nothing that fits keeps what it had. A toast offers **Undo**, and **Off** puts back what was there before: your art set, the pack's art or Tandem's drawn icons, all untouched.
- **For one system:** <kbd>Y</kbd> › **Edit** › **Look** › **Artwork**. The Icon, Hero and Title pages have a **From the web** group with every picture fetched for that system that suits the page, each shown as it will look, and named by what it is and where it came from (**Console photo · Wikimedia Commons**). The Title page only lists pictures that can float over the hero (logos and icons). **Theme** goes back to following the choice for every system; **Pack art** keeps this system out of it.

The order, strongest first: a picture you uploaded, then a system's own choice (a web picture, an art set or **Pack art**), then **Real art** for every system, then the [art set](themes.md#art-sets) for every system, then the pack's art, then Tandem's drawn icon.

Icons are made square on the system's colour with room around the picture; heroes fill 16:9 for the top screen with the console kept in the middle, so the bottom screen (which shows the middle of a hero) has all of it too; big pictures are scaled down (at most 1920 pixels wide for backdrops, 1280 for the rest).

<details>
<summary>Where system art is saved, and what travels</summary>

- The pictures are saved in `ROMs/tandem/art/systems/<system>/`, named by source and kind (`wiki-photo.jpg`, `ss-logo.png`, `ra-icon.png`), with `credits.json` beside them saying where each came from, who made it and under which licence, as the source says. ES-DE and Cocoon keep system art only inside themes, so there is no shared layout to follow. They are listed with your other downloads: **Clear downloaded media** removes them too, and systems then go back to what they showed before.
- The icon and hero made from them are kept in Tandem's cache and made again when needed.
- **Real art** is a look setting (**Backup › Look**); each system's own choice is kept with the icon grid (**Backup › Layout & folders**). Rescans and **Icons from** don't change either. A backup records the choices, not the pictures: after restoring on another handheld, fetch system art there.
- **It stays on the handheld.** System art is other people's work and the makers' trademarks: it is never put in a shared look (neither the pictures nor the choices), and Tandem ships none of it.

</details>

## When a scrape finds nothing

Find what you're seeing in the left column; the right one says why and what to do.

| What you see | Why, and what to do |
| --- | --- |
| "Private mode keeps Tandem offline: no scraping or art lookups" | Private mode is on, and it keeps Tandem offline. Turn it off in **Settings › Play & system › Privacy & hidden › Private mode** (it asks for your PIN), scrape, and turn it back on |
| **Start scraping** greyed, "Turn on at least one source under Sources" | Every source is off or missing its key. Turn on LaunchBox or libretro, or add a key |
| Switch, Wii U or PC games get nothing | With no keys, only LaunchBox and libretro are asked, and libretro has nothing for those systems. If you chose **Skip LaunchBox**, or its download failed, nothing was left to ask: download LaunchBox (above) and scrape again, or add a SteamGridDB key |
| A source never seems to be asked | It has no key (**Needs a key**), so it is skipped. Add the key on its card and **Test** |
| "LaunchBox needs its database" | You skipped the download. **Settings › Library & art › Set up sources › LaunchBox › Download** |
| "Some systems aren't in the LaunchBox download yet; download it again to add them" | You added a system after downloading. Press **Download again** on LaunchBox's card |
| "ScreenScraper's daily limit for your account is used up" or "ScreenScraper paused lookups" | ScreenScraper's quota. The scrape carries on with the other sources; try ScreenScraper again tomorrow, or add your own login for a bigger quota |
| "Couldn't reach …, using the other sources", "No internet connection" | No network, or the service is down. Check Wi-Fi and start again |
| "Details need LaunchBox, ScreenScraper or IGDB turned on" | libretro, SteamGridDB and HowLongToBeat give no descriptions |
| "Nothing new this time" | In **Fill in what's missing** a game that already has its art and details is skipped. Use **Redo everything**, or **Find art** for one |
| A game you edited keeps its old art or name | You locked it by editing it, and scrapes never replace what you picked. Use <kbd>X</kbd> on the field in **Edit game › Details** to unlock it |
| Some games are skipped | Hidden games are never sent anywhere. Unhide the game to scrape it |
| **Not found** for a game | No source knew the title. Rename it in **Edit game › Details** to its proper name and **Find art**, or **Pick a picture** on its box art tile |
