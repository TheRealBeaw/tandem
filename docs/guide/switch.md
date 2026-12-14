# Switch games: Eden Duo and Peanuts Native

Switch games can play in four apps that Tandem knows: **Eden Duo** (Eden with game companions on the second screen), plain **Eden**, **Peanuts Native**, which rebuilds a game you own to run without an emulator, and **Asterwake**, a native app of the same family. This page covers how Tandem picks between them, building a game natively, and keeping one save for a game across Eden Duo and Peanuts Native.

> [!TIP]
> Everything here is optional. With only Eden installed, Switch games simply start in Eden.

## Which app a Switch game plays in

Tandem picks the app for each game on its own; you can override it per game.

| App | When Tandem uses it |
| --- | --- |
| [Eden Duo](https://github.com/igawa6/eden-duo) | The Switch's first emulator: the default for every Switch game while it is installed |
| Eden | When Eden Duo isn't installed, or when you pick it for a game |
| [Peanuts Native](https://github.com/igawa6/peanuts-native/releases) | By default only for games it has built ([below](#peanuts-native)); you can pick it for any Switch game |
| Peanuts Native (custom build) | A second build of Peanuts Native with more game profiles, installed beside the release under its own package. Tandem treats it like the release |
| [Asterwake](https://github.com/Link-248/asterwake/releases) | When you pick it for a game, or when nothing else can play it ([below](#asterwake)) |

For one game, Tandem decides like this:

1. **The emulator you picked for it plays it** (<kbd>Y</kbd> › **Edit game** › **Play** › **Emulator**; see [Choosing an emulator](library.md#choosing-an-emulator)). Peanuts Native and its custom build are in that list for every Switch game; for a game Tandem doesn't know Peanuts has prepared, the row says **Needs Prepare in Peanuts first**, and picking it opens Peanuts with the game's title ID when Tandem knows it. Asterwake is listed too; its row says **Starts natively, or opens the app to prepare it**.
2. Otherwise, **a game Peanuts Native has built plays there**. If both Peanuts apps have built it, it plays in the official Peanuts Native, the one kept up to date; a game only the custom build has built plays there.
3. Otherwise the system's emulator (Eden Duo, then Eden; **Settings › Library & art › Systems and emulators** changes the system's). A game Peanuts hasn't built never goes there unless you pick it.

**Switch 2 games** (title ID starting `04`, from Peanuts' library, a Peanuts package, or a `[04…]` in the file name) in the `switch` folder play only in the custom build or Asterwake. The custom build is their default while it is installed, else Asterwake; the emulator list says so.

**The `switch2` folder** is a system of its own, apart from the Switch. Its games play in [Banana Native](https://git.eden-emu.dev/moceure/BananaNative/releases), which opens a game at once when it has prepared it and otherwise opens its own screen to prepare it. Asterwake and the custom Peanuts Native build are listed beside it while installed; the custom build is the default for a game it has built. The folder takes `.nup` packages and unpacked dumps (`switch2/Some Game/base/exefs/main`), not `.nsp` or `.xci`.

**Updates and add-ons are no games.** A Switch game's update and DLC are dumps of their own, usually in the game's folder. Tandem leaves them out: a file whose name carries an update or DLC tag (`[UPD]`, `[UPD1.41]`, `[DLC …]`) or a title ID that isn't a base game's (an update's ends `800`, an add-on's `1xxx`), and any folder named for updates or DLC (`updates/`, `dlcs/`). A file whose name says neither is a game. A game's folder left with one game isn't shown as a folder: the game is listed directly, and a folder with several games stays a folder. A folder holding only updates or DLC shows nothing, as there is no game to play.

**Unpacked games.** A game kept as a folder of files instead of one `.nsp` or `.xci` (`switch/Some Game/base/exefs/main`, with `updates/` beside `base/`) shows as one game, named after its folder. Nothing inside it shows as a game or a folder. Only Peanuts Native and Asterwake play these: by default the Peanuts app that has built it.

**Games kept only as a Peanuts package.** A game Peanuts Native keeps as its own `.nup` package with no dump beside it (`switch/Some Game/Some Game.nup`, its `<title ID>-work/` build folder next to it) shows as one game, named after the package. Its build folder never shows as a game. When the dump is in your library too, only the dump shows. These play only in Peanuts, by title ID, or in Asterwake, by the package's path; a Switch 2 game (title ID starting `04`) plays in the custom build.

To go back to the automatic choice after picking an emulator, press <kbd>A</kbd> on **Emulator** and pick the one marked **Default**, the game's default (Peanuts Native for a built game, else the system's first emulator).

<details>
<summary>Package names</summary>

| App | Package |
| --- | --- |
| Eden Duo | `io.github.zahakj.edenduo` or `dev.igawa6.edenduo` (the first when both are installed) |
| Eden | `dev.eden.eden_emulator` |
| Peanuts Native | `dev.nxnative.android.peanuts` |
| Peanuts Native (custom build) | `dev.nxnative.android.peanuts.plus` |
| Banana Native | `dev.bananative.android` |
| Asterwake | `dev.asterwake.android` |

</details>

## Eden Duo's game screen

Some Switch games get their own second screen on the bottom display.

With Eden Duo, a game opens as usual on the top screen with Tandem below. When Eden Duo has a companion for that exact game version, a **Game screen** button on the bottom screen puts the game's own second screen there (a map, an inventory). **Hide**, top right, gives the screen back to Tandem.

Tandem gives itself Eden Duo's control permission through Shizuku the first time. See [While you play](ayn-thor.md#while-you-play).

## Peanuts Native

Peanuts Native builds a Switch game from your own copy of it, once, on the handheld (5 to 40 minutes on the Thor), and then plays it natively. Set it up in its own app first; Tandem only asks it what it has.

> [!IMPORTANT]
> **It needs [Shizuku](resume.md).** Tandem reads Peanuts' library and starts builds through Peanuts' control command, which only the shell may use. Without Shizuku, Tandem knows nothing about Peanuts and every Switch game plays in Eden Duo or Eden as before.

| What you see | Where | What it means |
| --- | --- | --- |
| **⚡ Native** badge | On the bottom screen with the game, and in Spotlight's panel | Peanuts has built it: <kbd>A</kbd> plays it natively |
| **Build native version** | <kbd>Y</kbd> › **Edit game** › **Play** | Peanuts has a profile for this game and version and can build it. <kbd>A</kbd> starts the build in the fullest Peanuts app that can. Pip says "Building … natively. This takes 5 to 40 minutes; you can keep playing meanwhile" |
| **Building natively** · `Importing · 31 %` | <kbd>Y</kbd> › **Edit game** › **Play**, while it builds | The build's step and how far along it is. <kbd>A</kbd> asks Peanuts again |
| "Peanuts Native can't build this copy: …" | A message after Build | Peanuts refused, and says why (usually a game version it has no profile for) |

No row shows for a game Peanuts has no profile for. Its progress also shows in Peanuts' own app.

![The bottom screen with a Switch game Peanuts Native has built highlighted: its art, logo and the ⚡ Native badge.](../../site/assets/screenshots/guide/peanuts-native-badge.webp "A game Peanuts Native has built")

**The bottom screen.** Peanuts Native draws a game's second screen itself when it ships a companion for that game, so Tandem leaves the bottom screen to it (the **Leave to emulator** style). For a built game without a companion, the bottom screen shows Tandem's Game art, as for any other game. <kbd>Y</kbd> › **Edit game** › **Play** › **Bottom screen while playing** changes it per game.

<details>
<summary>How Tandem keeps up with Peanuts</summary>

Tandem asks Peanuts what it has built when Tandem comes to the front (at most every 30 seconds), and at once when you press <kbd>A</kbd> on **Building natively**.

A game is matched to Peanuts' library by its file, by the folder Peanuts imported it into (`switch/Some Game.nsp` becomes `switch/Some Game/Some Game.nup`), by its own folder for an unpacked game, or by its name.

</details>

## Asterwake

[Asterwake](https://github.com/Link-248/asterwake) plays Switch 2 games and a growing set of Switch games natively. It comes from the same family as Peanuts Native and reads the same `.nup` packages. Set a game up in Asterwake first (**Add game**, then **Prepare**), with All files access on. Tandem can't see which games Asterwake has prepared, so it only picks Asterwake on its own when nothing else can play the game; for any other, pick it in the game's emulator list.

- **Starting a game.** Tandem hands Asterwake the game's path: the `.nup` Peanuts made of a dump (`switch/Some Game/Some Game.nup`) when there is one, else the game's own file or folder. A game Asterwake has prepared starts at once. Any other opens Asterwake with the game, to add or prepare it; then start it again from Tandem.
- **No Shizuku needed**, and no **⚡ Native** badge: the badge comes from Peanuts' library.
- **The bottom screen.** On the Thor, Asterwake fills the lower screen itself while a game plays (stats, the game's cover, a companion, or black: **Settings › Display › Lower screen** in Asterwake), so Tandem leaves the bottom screen to it (**Leave to emulator**). On other handhelds Asterwake leaves that screen alone and Tandem shows the game's art as usual. <kbd>Y</kbd> › **Edit game** › **Play** › **Bottom screen while playing** changes it per game.
- **Saves** stay in Asterwake: they don't follow a game to Eden Duo or Peanuts.

## One save across Eden Duo and Peanuts Native

Play a game in either app and carry on in the other.

A game built by Peanuts Native keeps a save of its own, apart from Eden Duo's. Tandem keeps the two in step: right before either app starts a game the other also has, it copies the **newer** save over the one about to be played. Play an hour in Eden Duo, start the game from Tandem in Peanuts, and you carry on from the Eden Duo save; go back to Eden Duo and you carry on from the native one.

The two Peanuts apps each keep their own save too. Starting a game in one first copies a newer save from the other, so moving a game between Peanuts Native and its custom build never loses play.

When it copies, Pip says **Carried on from your Eden Duo save** or **Carried on from your native save**. When the two saves are the same age, nothing is copied and nothing is said.

### What it needs

- **Eden Duo** (not plain Eden) and the Peanuts app that has built the game, both installed.
- **Shizuku, on a rooted handheld.** Without root, Pip says "Couldn't bring the save across: root isn't available. Both saves are as they were".
- **The game started from Tandem.** A game started from Eden Duo's or Peanuts' own menu is not synced; the next start from Tandem catches up.

> [!NOTE]
> A game that is still open is never synced (the save in memory is the real one): close it first, or it is just brought back as it is.

<details>
<summary>Why it needs root</summary>

Both saves are in other apps' private folders, and a save has to keep its owner and SELinux label or the game calls it damaged, so the copy runs as root (`su`) through Shizuku.

</details>

### Backups

Before overwriting a save, Tandem copies it whole, and keeps the newest 20 backups per game and app. Tandem never restores one by itself: to go back, copy a backup's files over the save with a root file manager, with neither app running.

<details>
<summary>Where the backups are</summary>

```text
ROMs/tandem/save-sync/backups/<title ID>/eden/<date-time>/       an Eden Duo save that was replaced
ROMs/tandem/save-sync/backups/<title ID>/peanuts/<date-time>/    a Peanuts save that was replaced
```

`<title ID>` is the game's 16-digit Switch title ID, and `<date-time>` reads like `20261116-213005`. Older backups past the newest 20 are deleted.

</details>

### Animal Crossing: New Horizons

Animal Crossing keeps the island owner's account inside its save, and Eden Duo and Peanuts Native have different accounts, so a plain copy would say the resident is "not linked to any user account". Tandem puts the other app's account into the copy as it goes.

<details>
<summary>How the account swap works</summary>

Tandem decrypts the save, swaps the account, fixes the save's checksums and encrypts it again. It only does this for version 3.0.x saves whose checksums are good and that hold the account exactly once; otherwise it copies nothing, both saves stay as they were, and Pip says why.

</details>

### When something goes wrong

A failed copy never leaves you with a broken save.

Every part of a save is prepared before anything is written, so a refusal changes nothing. The save being replaced is first copied to the [backups](#backups), and the new one is swapped in whole: the save is either the old one or the new one, never half of each. If a copy fails, Pip says "Couldn't bring the save across: …" with the reason, and both saves are as they were.
