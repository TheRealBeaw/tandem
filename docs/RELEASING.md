# Releasing

How a Tandem release is cut: setting up the release workflow, the signing key, the environment secrets it needs, the guards around it, the steps for each version, and the F-Droid listing. This is the maintainer's runbook.

## Setting up the release workflow

Once this is set up, pushing a version tag (for example `v0.15.0`) makes GitHub build the APK, sign it and leave the release as a draft for you to check and publish. You do it once, and it takes about 30 minutes.

In the commands below, replace `REPO` with your repository (for example `ZahakJ/tandem`) and `SDK_REPO` with the private repository for Discord's SDK that you create in step 3 (for example `ZahakJ/discord-sdk`).

Every secret and variable goes into the repository's `release` environment (`--env release`), never into the repository's own secrets: only the release jobs name that environment, only from a `v*` tag, and only after you approve them (see [The guards](#the-guards), which also says how to create the environment if it isn't there yet).

**Before you start, check that you have:**

1. **The signing key (a `.jks` file).** It is the key you sign every release with, and it has to be the same one every time, or Android refuses the update. If you don't remember where it is, search with `find ~ -name '*.jks' 2>/dev/null`. If you can't find it, stop here and don't create another one (see [The signing key](#the-signing-key)).
2. **The key's password**, the one you typed when you created it (the file and the key share it). Check it, and see the **alias**, with `keytool -list -keystore path/to/file.jks`: it asks for the password and lists the alias. If it lists, the password is right; note the alias.
3. **Your Discord application's ID**, a number made only of digits. Open the [Discord Developer Portal](https://discord.com/developers/applications), open Tandem's application and copy its **Application ID**.
4. **Discord's SDK file (`discord_partner_sdk.aar`).** If you already build with Discord, it is the file you put in `third_party/discord/`. If you don't have it, download the C++ package from the Developer Portal (in the application, the Social SDK page under **Games**) and take `lib/release/discord_partner_sdk.aar` from inside the zip. Its version shows with `unzip -p discord_partner_sdk.aar jni/arm64-v8a/libdiscord_partner_sdk.so | strings | grep "Slayer SDK"`: the line ends in `version X.Y.Z`.
5. **A terminal** open in your clone of the repository.

### Step 1. Install `gh` and sign in

`gh` is GitHub's command-line program. It stores the secrets and variables below. Install it with GitHub's own guide for your system: <https://github.com/cli/cli#installation>. Then:

```sh
gh auth login
```

Choose **GitHub.com**, **HTTPS** and **Login with a web browser**, copy the code it shows and paste it on the page that opens. To check, `gh auth status` says `Logged in to github.com`.

### Step 2. Store the signing key

A *secret* is a value kept in the `release` environment's settings: the release jobs can use it, but nobody can read it afterwards. Run the commands below. The last three ask for the value; paste it (the text doesn't show) and press Enter.

```sh
base64 < path/to/file.jks | gh secret set TANDEM_KEYSTORE_BASE64 --env release -R REPO
gh secret set TANDEM_KEYSTORE_PASSWORD --env release -R REPO   # paste the password
gh secret set TANDEM_KEY_PASSWORD --env release -R REPO        # paste the same password
gh secret set TANDEM_KEY_ALIAS --env release -R REPO           # paste the alias
```

The first line turns the file into text, so it fits in a secret. Each command answers `✓ Set Actions secret ...`. To see them, run `gh secret list --env release -R REPO`, or open the repository on GitHub › **Settings** › **Environments** › **release**: the four names are there.

### Step 3. Keep Discord's SDK in a private repository

The SDK is proprietary and can't be in a public repository, so the workflow downloads it from a **private** repository of yours. Replace `X.Y.Z` with the version from step 4 of "Before you start"; it has to be the one in `.github/discord-sdk.env`.

```sh
gh repo create SDK_REPO --private
gh api -X PUT repos/SDK_REPO/contents/README.md -f message="docs: describe the repository" \
  -f content="$(printf 'Private copy of the Discord Social SDK, used by CI. Do not make this repository public.\n' | base64)"
cp path/to/discord_partner_sdk.aar discord_partner_sdk-X.Y.Z.aar
gh release create sdk --repo SDK_REPO --title "Discord Social SDK" \
  --notes "Private copy for CI" discord_partner_sdk-X.Y.Z.aar
```

The second command adds a README because GitHub doesn't accept a release in an empty repository. The last one prints the release's address.

### Step 4. Give the workflow a read-only key to that repository

The simplest is a deploy key: an SSH key that can only **read** that repository, and never expires. It reads the repository's files, not its releases, so the SDK goes in as a file too (`X.Y.Z` as in step 3):

```sh
ssh-keygen -q -t ed25519 -N '' -C tandem-release-ci -f sdk-key
gh api repos/SDK_REPO/keys -f title=tandem-release-ci -F read_only=true -f key="$(cat sdk-key.pub)"
gh secret set DISCORD_SDK_DEPLOY_KEY --env release -R REPO < sdk-key
rm sdk-key sdk-key.pub
gh repo clone SDK_REPO sdk && cp path/to/discord_partner_sdk.aar sdk/discord_partner_sdk-X.Y.Z.aar
git -C sdk add . && git -C sdk commit -m "sdk: discord partner sdk X.Y.Z" && git -C sdk push && rm -rf sdk
```

Or a token: a password that only lets someone **read** that repository, and that expires. On GitHub, click your picture (top right) › **Settings** › **Developer settings** (the last item in the left menu) › **Personal access tokens** › **Fine-grained tokens** › **Generate new token**. Fill in:

- **Token name**: `tandem-sdk-read`.
- **Expiration**: the validity you prefer.
- **Resource owner**: the account that owns the repository.
- **Repository access**: **Only select repositories**, and choose the SDK repository.
- Under **Select repository permissions**, set **Contents** to **Read-only**.

Click **Generate token** and **copy the token right away**, because it is shown only once. Then:

```sh
gh secret set DISCORD_SDK_TOKEN --env release -R REPO   # paste the token
```

When the token expires, the release stops at the step "Fetch Discord's SDK". Make a new one and run this command again.

### Step 5. Say which repository and which application

```sh
gh variable set DISCORD_SDK_REPO --env release -R REPO --body SDK_REPO
gh variable set DISCORD_APP_ID --env release -R REPO --body THE_APPLICATION_ID
shasum -a 256 discord_partner_sdk-X.Y.Z.aar
```

Compare the last command's output with `DISCORD_SDK_SHA256` in `.github/discord-sdk.env`. If they differ, change the value in the file and commit. If your SDK's version is another one, change `DISCORD_SDK_ASSET` too.

### Step 6. Publish a version

Follow [Cutting a release](#cutting-a-release). At the end, push the tag:

```sh
git tag vX.Y.Z && git push origin main vX.Y.Z
```

### Step 7. Check the result

In the repository, open the **Actions** tab and click the `release` run. It waits for you twice, at **Build** and then at **Sign**: click **Review deployments**, tick **release** and **Approve and deploy**. In about 10 minutes after that it turns green, and its summary lists what was built. The release waits under **Releases** as a draft, with the APK and `SHA256SUMS`: put the notes in and click **Publish release**. If a step turns red, click it: the message says what is missing (a secret, a variable, or a hash that doesn't match).

## The signing key

Every release APK must be signed with the same key, or Android refuses to install it over the previous version. Create it once, keep it safe, and never commit it (`*.keystore` and `*.jks` are ignored by git for that reason).

```sh
keytool -genkeypair -v \
  -keystore tandem-release.jks -storetype PKCS12 \
  -alias tandem -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Tandem, O=ZahakJ"
```

`keytool` asks for a password. With PKCS12 keystores the key password is the same as the keystore password; use it for both secrets below.

Back the `.jks` file and its password up somewhere other than your computer, such as a password manager. If the key is lost, existing users have to uninstall (losing their data unless they backed it up) to move to a build signed with a new one.

## Environment secrets

In the repository, **Settings › Environments › release › Add environment secret** (or `gh secret set NAME --env release`, as in [setting it up](#setting-up-the-release-workflow)):

| Secret | Value |
| --- | --- |
| `TANDEM_KEYSTORE_BASE64` | The keystore, base64-encoded: `base64 -w0 tandem-release.jks` (on macOS, `base64 -i tandem-release.jks`) |
| `TANDEM_KEYSTORE_PASSWORD` | The keystore password |
| `TANDEM_KEY_ALIAS` | `tandem`, or whatever alias you chose |
| `TANDEM_KEY_PASSWORD` | The key password (the same as the keystore password for PKCS12) |

The release workflow stops with a clear error if any of them is missing. Being environment secrets, they reach only the jobs that name the `release` environment (Build and Sign in `release.yml`), from a `v*` tag, once the owner approves; never a pull request's run, from a fork or not.

### Discord's SDK

Release APKs carry Discord status, and its SDK is proprietary, so it can't be in the repository or in a public release. The workflow fetches it from a private repository that holds the `.aar` as a file or a release asset ([setting it up](#setting-up-the-release-workflow)). The secret `DISCORD_SDK_DEPLOY_KEY` (or `DISCORD_SDK_TOKEN`) and the variables `DISCORD_SDK_REPO` and `DISCORD_APP_ID`, all in the `release` environment, belong to whoever owns the repository.

Which SDK it is lives in [.github/discord-sdk.env](../.github/discord-sdk.env), in the repository, so changing it is a commit that shows in the history: the asset's file name (`DISCORD_SDK_ASSET`) and its SHA-256 (`DISCORD_SDK_SHA256`, from `shasum -a 256`), which the workflow checks before building. To move to a new SDK version, upload the `.aar` to the private repository's release and change the file name and the SHA-256 in one commit.

A fork that has no SDK sets the variable `NO_DISCORD` to `true`, and the workflow builds without Discord. This only works in a fork: in the original repository the variable is ignored, and a build without the SDK stops.

### The guards

What keeps the key and the SDK out of reach of anything but a release the owner started:

- **The `release` environment.** It holds every secret and variable above. The owner is its required reviewer, so each job that uses it waits for an approval, and it only opens to `v*` tags (deployment branches and tags: Selected, tag `v*`). A workflow that doesn't name it, like `ci.yml` for pull requests, gets none of it.
- **A tag ruleset.** Only the repository's admin can create, move or delete a `v*` tag, so nobody else can start a release.
- **CODEOWNERS.** `.github/` belongs to the owner, and `main` requires the code owner's review, so a change to a workflow can't come in without it.
- **Pinned actions.** Every action in `.github/workflows/` is pinned to a full commit SHA, with its version in a comment; Dependabot moves both.

To make the environment again on a new repository (the owner's id from `gh api users/OWNER --jq .id`):

```sh
gh api -X PUT repos/REPO/environments/release --input - <<'JSON'
{"reviewers": [{"type": "User", "id": OWNER_ID}],
 "deployment_branch_policy": {"protected_branches": false, "custom_branch_policies": true}}
JSON
gh api -X POST repos/REPO/environments/release/deployment-branch-policies -f name='v*' -f type=tag
```

## Cutting a release

1. Update `versionCode` (add one) and `versionName` in `app/build.gradle.kts`.
2. **A new minor version (x.Y.0) needs a What's new deck** (see [What's new](#whats-new) below). The unit tests
   fail until it has one (`WhatsNewTest`). A patch (x.Y.z) needs nothing: it shows its minor's deck.
3. Add a changelog for F-Droid: `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`, a few plain lines, under 500 characters.
4. Tick off what shipped in `ROADMAP.md`.
5. For any new feature or UI/UX change, update `README.md`, the landing page (`site/index.html`), the guide
   (`docs/guide/`) and the screenshots and videos in `site/assets/screenshots/` (retake any that no longer match, on
   the handheld, in [the public look](#whats-new); see its `README.md`). Drop what was removed or renamed. Move
   features that were marked "coming in" into the main list. Bump the version on the landing page's top line
   (`<span class="kicker">` in `site/index.html`) and the one named in the guide's What's new lines
   (`getting-started.md`, `settings.md`).
6. Run the checks: `./gradlew testDebugUnitTest assembleDebug lintDebug`.
7. Write the release notes (see [The notes](#the-notes)) and take the `whatsnew-*.webp` pictures for the popup.
8. [Test it the way players get it](#before-publishing-test-it-the-way-players-get-it).
9. Commit, tag and publish: [with the workflow](#publishing-with-the-workflow) or
   [by hand](#publishing-by-hand). Either way the release carries `tandem-<version>.apk`, `SHA256SUMS`, the notes
   and the `whatsnew-*.webp` pictures.

### The notes

Say what changed for players, in plain words: short sentences, what it does and where to find it, no hype. Write
them as **bold part titles** (or `##` headings) with `-` points under each, the biggest change first and a
**Smaller things** part last: the update popup turns every part into a card of its own. Keep a copy beside the
release (`release-notes-<version>.md`) so the same text goes to GitHub and the F-Droid changelog is cut from it.

### Publishing with the workflow

Tag and push:

```sh
git tag v0.3.0
git push origin main v0.3.0
```

The [release workflow](../.github/workflows/release.yml) runs in three jobs. The first checks that the tag matches
`versionName` and builds the release APK, with no access to the signing key. The second signs it and is the only job
that sees the key. The third records a [build provenance attestation](#checking-a-release) for the files, creates
a draft GitHub Release with `tandem-<version>.apk`, a `SHA256SUMS` file, the certificate fingerprint and generated notes,
and writes the file names and SHA-256 sums into the run's summary. Then check the APK, paste the notes over the generated ones,
attach the `whatsnew-*.webp` pictures and publish the draft.

The workflow never replaces files on an existing release: if the release already exists, it stops. To rebuild one
(for example after fixing a secret), delete the release and the tag, then push the tag again. Settings › General › Releases can
also turn on release immutability; the `whatsnew-*.webp` pictures are attached after publishing, so leave it off
unless they are attached some other way.

### Publishing by hand

Without the four secrets the workflow stops at "Check the signing secrets", so the release is built and signed
locally instead. Tandem's own releases are made this way.

1. Commit and tag (`git tag v0.3.0`), and push the commit and the tag.
2. Put a `keystore.properties` in the project root for the build only (it is ignored by git; delete it after):

   ```properties
   storeFile=/path/to/tandem-release.jks
   storePassword=…
   keyAlias=tandem
   keyPassword=…
   ```

3. Link Discord's SDK into the checkout. Release APKs always carry Discord status, so an in-app update never takes
   it away from someone who connected it. The SDK and the application ID are never in git; link them from the tree
   that has them (here `~/tandem`) into the clean checkout you build from (here `~/tandem-public`):

   ```sh
   cd ~/tandem-public
   mkdir -p third_party
   ln -sfn ~/tandem/third_party/discord third_party/discord
   ln -sfn ~/tandem/local.properties local.properties
   ```

   Without them a release build stops and says what is missing (`-Ptandem.noDiscord` builds one anyway, for
   people building from source; never for a Tandem release).
4. Build from a clean checkout of the tag: `./gradlew clean assembleRelease` (on Nix,
   `nix-shell --run './gradlew clean assembleRelease'`). Check the signature before anything else:
   `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk` must print the fingerprint under
   [Checking a release](#checking-a-release). Then check Discord is in it: `unzip -l
   app/build/outputs/apk/release/app-release.apk | grep -ci discord` must print a number above 0.
5. Name it and sum it:

   ```sh
   cp app/build/outputs/apk/release/app-release.apk tandem-0.3.0.apk
   sha256sum tandem-0.3.0.apk > SHA256SUMS
   ```

6. Create the release with the notes and the files:

   ```sh
   gh release create v0.3.0 --title "Tandem 0.3.0" --notes-file release-notes-0.3.0.md \
     tandem-0.3.0.apk SHA256SUMS whatsnew-*.webp
   ```

7. Check the release page: the APK installs over the previous one, `sha256sum -c SHA256SUMS` passes, and Settings ›
   Play & system › Updates on a handheld running the previous version shows the update with its cards and pictures.

## What's new

Players see a release twice: **before** updating, in the update popup's preview (the release notes as cards, plus
the release's screenshots), and **after**, in the What's new deck on the first start of the new version.

**Every minor version (x.Y.0) has a deck** (`app/src/main/java/.../ui/whatsnew/`). `WhatsNewTest` reads `versionName`
from `app/build.gradle.kts` and fails the build when its minor version has none, so a version bump without a deck
can't ship. Bug-fix versions (x.Y.z) need nothing: they show their minor's deck, and only to someone who hasn't seen
it. To write one:

1. Pick the 6 to 8 things players will love most; group small ones. One slide each, a punchy title and one or two
   lines.
2. Give each slide a picture: preferably a live piece of Tandem drawn by its own composables with sample data (the
   0.9 deck in `Visuals09.kt` uses the art sets, the layout sketches, the L1/R1 strip, the try-on popup, a QR code,
   Pip; the 0.10 deck in `Visuals010.kt` reuses its sample covers and draws This week's reasons, the Settings tiles,
   Pip), laid out at the design size (360 × 232 dp) from the start side so it mirrors in Arabic, its parts
   arriving one after another (`Modifier.arrive(i)`) and then looping (`rememberLoop`), holding a telling still
   frame with Reduce motion. A drawing in a `Canvas` comes next; a picture file is the last resort.
3. Put its strings in `res/values/strings_whatsnew.xml` (`whatsnew_<version>_<slide>_title`, `_body`, `_short`) and
   translate them into all six other languages (`values-ar`, `values-ja`, `values-zh-rCN`, `values-fr`, `values-es`, `values-pt-rBR`, per
   [TRANSLATING.md](TRANSLATING.md) and the glossaries): the test checks every language has every string.
4. Add the `Deck` to `Decks.all` in `ui/whatsnew/Decks.kt`, after the older ones.

To see it on the handheld: Settings › Play & system › **What's new in x.Y** (and search finds "what's new"), or make it
open by itself again by taking `"whatsNewSeen"` out of Tandem's `files/settings.json`.

**Screenshots for the preview (optional).** Attach pictures named `whatsnew-*.webp` (or `.png`) to the GitHub release,
for example `whatsnew-1-lift.webp`, `whatsnew-2-stage.webp`; the popup shows up to eight, in name order, big, beside
the notes. Take them on the handheld in **the public look**, never your own setup:

- the **Pastel Night** theme, with **Tandem's drawn icons** (no icon pack or art set from elsewhere);
- **only Tandem's own apps** in the dock;
- **no personal information**: no account names, notes, photos, play history you'd rather keep, or file paths with
  your name;
- **family-friendly games** only.

WebP at about 1600 px wide keeps each one well under the popup's 6 MB limit.

## Checking a release

Every release is signed with the same certificate. Its SHA-256 fingerprint is

```
97:38:30:09:C1:82:4F:40:52:DD:04:BA:2B:81:5D:CC:78:51:27:1E:1C:B0:43:36:D5:DA:C3:E6:8F:B6:98:27
```

(`CN=Tandem, O=ZahakJ`). It never changes as long as the key doesn't, so users and tools like Obtainium and
AppVerifier can confirm an APK is genuine. The workflow prints it in its notes too. To check one locally:

```sh
apksigner verify --print-certs tandem-0.3.0.apk
sha256sum -c SHA256SUMS
```

An APK built by the workflow also has an attestation: a record, signed by GitHub and kept in a public log, of the
workflow, the tag and the commit that produced the file. A file built anywhere else has none. To check it:

```sh
gh attestation verify tandem-0.3.0.apk -R ZahakJ/tandem \
  --signer-workflow ZahakJ/tandem/.github/workflows/release.yml \
  --source-ref refs/tags/v0.3.0 --deny-self-hosted-runners
```

The attestation says where the file was built, and the commit it names can be read in the repository. It doesn't
vouch for the code itself. The release notes repeat the command, but notes can be edited after publishing, so this
page is the reference.

To see how a release looks to players (the Start panel row, the popup, Settings › Play & system › Updates), build a Tandem that thinks it is
older: `./gradlew assembleDebug -PupdateFrom=0.6.0`. It checks for updates as if it were 0.6.0, so the latest release
shows up as new; a debug build can't install it (the signing keys differ), so Update stops with a message.

### Before publishing: test it the way players get it

Players update from the last release, with their own settings. A bug that only shows with one theme or one highlight
style can leave them unable to reach Settings, and so unable to update. Before publishing:

1. **Upgrade from the last release, signed.** Install the previous release's APK from GitHub on a test profile, then
   install the new release-signed APK over it (`adb install -r`). Never put a newer build's data under an older
   build: an older Tandem can't always read it.
2. **Common setups.** On the upgraded copy, try each built-in theme (OLED included: it uses the Pulse highlight),
   each highlight style, a theme pack and Arabic. On each: the home grid to the dock and back, Start and its rows,
   Settings and a page or two, a Y menu, search.
3. **A fresh install.** The welcome, then the same walk.
4. **The update check.** With `-PupdateFrom` set to the last release, the Start panel row and the update preview
   appear, and on a release build `Updates.daily` writes `checked_at` in `shared_prefs/updates.xml`.
5. **A release that can lock players out** (focus lost, Settings unreachable) gets a fix release at once. The update
   must stay reachable without the broken screen: the update toast and the Start panel's Update row.

## F-Droid

The store listing lives in `fastlane/metadata/android/en-US/`, in the layout F-Droid reads: title, short and full description, changelogs and images. F-Droid builds apps from source itself; to submit Tandem, open a merge request on [fdroiddata](https://gitlab.com/fdroid/fdroiddata) with a build recipe pointing at this repository and the release tags. F-Droid can also publish our own signed APK when its build reproduces it byte for byte, which keeps one signature for every install source.

Two things F-Droid reviewers will ask about, with the answers:

- **All files access** (`MANAGE_EXTERNAL_STORAGE`): needed to read the `ROMs` folder and artwork that other apps (emulators, scrapers) also use.
- **See all installed apps** (`QUERY_ALL_PACKAGES`): needed to find emulators, which can be any app.

Neither involves the network. Tandem also declares `INTERNET`, used only for scraping the user starts and for RetroAchievements after signing in; [docs/PRIVACY.md](PRIVACY.md) lists every service and what it receives. All of them are optional third-party services, so expect reviewers to weigh the NonFreeNet anti-feature.

## The website

The [pages workflow](../.github/workflows/pages.yml) publishes `site/` and the documentation whenever they change on `main`, once Pages is switched on (see the comment at the top of that file). Nothing needs doing per release, except adding screenshots to `site/assets/screenshots/` when the look changes.
