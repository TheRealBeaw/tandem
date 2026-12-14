# Systèmes et émulateurs

Les systèmes que Tandem connaît, les émulateurs qu’il lance, et comment ajouter les tiens en modifiant `platforms.json` : pas de recompilation ni de mise à jour de l’appli, tu changes un fichier et tu réanalyses.

## Ce qui est inclus

Tandem connaît d’office 104 systèmes, et propose chaque émulateur installé qui convient. Les plus courants :

| Système | Noms de dossiers | Principaux types de fichiers | Émulateurs |
| --- | --- | --- | --- |
| Nintendo 3DS | `n3ds`, `3ds` | `.3ds` `.cia` `.cci` `.cxi` `.3dsx` `.zcci` | Azahar, RetroArch (Citra) |
| Nintendo DS | `nds` | `.nds` `.dsi` `.zip` `.7z` | melonDS Dual, melonDS, DraStic, RetroArch |
| Nintendo Switch | `switch` | `.nsp` `.xci` `.nca` `.nro`, et les paquets Peanuts `.nup` sans dump à côté | Eden Duo, Eden, Peanuts Native (les jeux qu’il a compilés), Asterwake (voir [Jeux Switch](switch.md)) |
| Nintendo Switch 2 | `switch2` | Paquets `.nup` de Banana Native et dumps décompressés | Banana Native, Asterwake (voir [Jeux Switch](switch.md)) |
| Nintendo Wii U | `wiiu` | `.wux` `.wud` `.wua` `.rpx` `.wuhb` | Cemu |
| Wii, GameCube | `wii`, `gc` | `.iso` `.rvz` `.wbfs` `.gcz` | Dolphin, RetroArch |
| Nintendo 64 | `n64` | `.n64` `.z64` `.v64` `.zip` | RetroArch (Mupen64Plus-Next, ParaLLEl), Mupen64Plus FZ |
| NES, SNES | `nes`, `snes` | `.nes` `.sfc` `.smc` `.zip` | RetroArch (FCEUmm, Nestopia, Mesen, Snes9x, bsnes) |
| Game Boy, Color, Advance | `gb`, `gbc`, `gba` | `.gb` `.gbc` `.gba` `.zip` `.7z` | RetroArch (Gambatte, SameBoy, mGBA, gpSP) |
| PlayStation | `psx`, `ps1` | `.cue` `.chd` `.pbp` `.m3u` `.iso` | DuckStation, RetroArch, ARMSX1 |
| PlayStation 2 | `ps2` | `.iso` `.chd` `.cso` | ARMSX2, NetherSX2 |
| PSP | `psp` | `.iso` `.cso` `.chd` `.pbp` | PPSSPP |
| PS Vita | `psvita`, `vita` | `.dpt` `.psvita` | Vita3K, et des portages natifs de jeux Vita pour les jeux qu’ils font tourner |
| PlayStation 4 | `ps4` | Raccourcis `.ps4` d’une ligne, voir [Jeux PS4](#ps4-games) | Bachata S4 |
| Genesis, Master System, Game Gear | `genesis`, `megadrive`, `mastersystem`, `gamegear` | `.md` `.gen` `.sms` `.gg` `.zip` | RetroArch (Genesis Plus GX, PicoDrive) |
| Saturn, Dreamcast | `saturn`, `dreamcast` | `.chd` `.cue` `.gdi` `.cdi` | Yaba Sanshiro, Flycast, Redream, RetroArch |
| Arcade, Neo Geo | `arcade`, `mame`, `fbneo`, `neogeo` | `.zip` `.7z` `.chd` | RetroArch (FinalBurn Neo, MAME), MAME4droid |
| Windows | `windows`, `pc`, `steam` | `.steam` `.epic` `.pcgame` `.desktop` et autres raccourcis ; `.moonlight` pour les [jeux streamés](streaming.md) ; les jeux installés dans DroidDeck ou GameNative arrivent tout seuls ([comment](library.md#games-installed-in-droiddeck-and-gamenative)) | GameNative, DroidDeck, Winlator, Moonlight (jeux streamés uniquement) |
| DOS, ScummVM | `dos`, `scummvm` | `.zip` `.dosz` `.exe` `.scummvm` | DOSBox Pure, ScummVM |

Un système n’apparaît que si son dossier contient au moins un jeu. Le [`platforms.json`](../../../../app/src/main/assets/platforms.json) intégré liste chaque système, nom de dossier et type de fichier. Les jeux PC sont des fichiers raccourcis ; [Jeux Windows et Steam](library.md#windows-and-steam-games) les explique.

### Jeux PS4

Les jeux PS4 restent installés dans l’appli qui les fait tourner ; Tandem reçoit un petit fichier texte par jeu dans `ROMs/ps4`, qui contient l’identifiant (title ID) du jeu :

```
[ps4_title_id] CUSA04943
```

Un fichier `.ps4` ouvre le jeu dans Bachata S4. Donne au fichier le nom du jeu (`The Last Guardian.ps4`) et ses visuels et infos (description, genres, année) sont trouvés comme pour n’importe quel autre jeu. ScreenScraper reconnaît aussi le title ID, donc un fichier qui s’appelle juste `CUSA04943.ps4` peut quand même y être trouvé. Si tu as téléchargé la base de LaunchBox avant d’ajouter des jeux PS4, Tandem la retélécharge avec la PS4 à la prochaine connexion Wi-Fi et complète leurs descriptions.

## L’écran Systèmes et émulateurs

C’est ici que tu choisis l’émulateur de chaque système, que tu actives ou désactives des systèmes et que tu ajoutes des dossiers, le tout sans toucher à un fichier.

**Paramètres › Bibliothèque et visuels › Systèmes et émulateurs** affiche tous les systèmes que Tandem connaît sous forme de grille de vignettes, chacune avec l’image du système (celle de ton pack d’icônes, comme sur l’accueil, ou le dessin de la console par Tandem), son nom et son nombre de jeux, avec l’icône de l’émulateur qui le fait tourner à côté du compteur. Dans son coin s’affiche **Sans émulateur**, **Désactivé** ou **En bas** quand c’est le cas.

- **Onglets.** Trois onglets en haut les répartissent, chacun avec son compteur : **Dans ta bibliothèque** (les systèmes avec des jeux), **Désactivés** et **Autres systèmes** (aucun de leurs jeux trouvé pour l’instant ; ajoute un dossier pour commencer). <kbd>L1</kbd> / <kbd>R1</kbd> passent d’un onglet à l’autre.
- **Ordre.** Les systèmes avec le plus de jeux passent en premier ; à égalité, ils sont rangés par fabricant, pour que les systèmes d’un même fabricant restent ensemble.
- **Recherche.** <kbd>X</kbd> (ou le champ de recherche) cherche par nom, nom court ou fabricant : « sega », « gba », « Sony ».

![Systèmes et émulateurs : un champ de recherche et les onglets Dans ta bibliothèque, Désactivés et Autres systèmes avec leurs compteurs, au-dessus d’une grille de vignettes de systèmes (3DS, DS, Switch, PC, Wii U, puis Game Boy, GBA, GBC et Vita), chacune avec son image, son nom, son nombre de jeux et l’icône de l’émulateur.](../../site/assets/screenshots/guide/systems-emulators.webp "Systèmes et émulateurs")

<kbd>A</kbd> sur un système ouvre sa page, avec son image par-dessus sa bannière :

| Élément | Ce qu’il fait |
| --- | --- |
| Afficher dans la bibliothèque | Un interrupteur : activé (par défaut) ou désactivé. Un système désactivé disparaît de la bibliothèque, jeux compris, et attend sous **Désactivés** que tu le réactives |
| Émulateurs | Tous les émulateurs capables de faire tourner le système, en cartes avec leurs icônes, les installés d’abord : **Par défaut** (coché) sur celui utilisé, **Installé** sur un autre (<kbd>A</kbd> en fait l’émulateur par défaut), **L’obtenir** sur un émulateur pas installé (ouvre Obtainium pour une version GitHub si tu l’as, sinon le Play Store) |
| Démarrer les jeux sur | **Écran du haut** (par défaut) ou **Écran du bas**, deux cartes avec un petit dessin des écrans, pour les jeux de ce système. Le réglage **Démarrer sur** d’un jeu (<kbd>Y</kbd> › **Modifier le jeu** › **Lancement**) passe avant |
| Écran du bas pendant le jeu | Ce qu’affiche l’écran du bas pendant que les jeux de ce système tournent, une carte par choix : Visuels du jeu, Acolyte Tandem, Écran éteint, Laisser à l’émulateur (et le Deck pour les jeux PC). Suit **Paramètres › Deux écrans › Pendant le jeu** tant que tu ne choisis pas ; la 3DS et la DS sont réglées par défaut sur Laisser à l’émulateur |
| Dossiers | Les dossiers du système qui existent, en cartes : **Intégré** pour les noms habituels, **Ajouté** sur un dossier que tu as ajouté (<kbd>A</kbd> le retire, avec Annuler). Les noms habituels pas encore présents se partagent une carte **Cherche aussi dans** |
| Ajouter un dossier… | Choisit un dossier de plus qui ne contient que les jeux de ce système, n’importe où sur l’appareil ou la carte SD |

<kbd>B</kbd> te ramène à la vignette que tu as ouverte (dans son nouvel onglet, si tu viens de désactiver le système). Avec un seul écran, Démarrer les jeux sur et Écran du bas pendant le jeu n’apparaissent pas.

Un jeu peut toujours utiliser un autre émulateur que celui de son système : <kbd>Y</kbd> dessus › **Modifier le jeu** › **Lancement** › **Émulateur**.

![La page de la Nintendo DS : l’image du système, son fabricant et son nombre de jeux avec l’interrupteur Afficher dans la bibliothèque, puis les émulateurs par quatre avec leurs icônes : melonDS Dual coché par défaut, d’autres marqués Installé, et melonDS et DraStic avec L’obtenir.](../../site/assets/screenshots/guide/system-page.webp "La page d’un système")

## Utiliser ton propre platforms.json

Pour tout ce que l’écran Systèmes et émulateurs ne sait pas faire (un nouveau système, un émulateur que Tandem ne connaît pas encore, d’autres types de fichiers), tu peux donner ta propre liste à Tandem. Pas besoin de recompiler ni de mettre à jour l’appli. La liste intégrée, c’est [`app/src/main/assets/platforms.json`](../../../../app/src/main/assets/platforms.json). Pour la modifier :

1. Copie ce fichier dans `ROMs/tandem/platforms.json` sur ton appareil.
2. Modifie-le : ajoute un système, un émulateur, change un nom de dossier.
3. Dans Tandem, **Paramètres › Bibliothèque et visuels › Réanalyser les jeux**.

> [!IMPORTANT]
> Quand `ROMs/tandem/platforms.json` existe, Tandem l’utilise à la place de la liste intégrée, entièrement. Pars d’une copie du fichier intégré, pour garder les systèmes que tu ne voulais pas toucher.

> [!TIP]
> Si Tandem n’affiche plus aucun système après une modification, le fichier a sûrement une erreur de syntaxe JSON, comme une virgule oubliée. Colle-le dans n’importe quel validateur JSON pour trouver la ligne.

## Le format

Le fichier est un objet avec une liste `platforms`. Chaque entrée est un système, avec les émulateurs qui le font tourner :

<details>
<summary>Un exemple d’entrée complet (la GBA avec RetroArch)</summary>

```json
{
  "platforms": [
    {
      "id": "gba",
      "name": "Game Boy Advance",
      "short": "GBA",
      "folders": ["gba"],
      "extensions": ["gba", "zip", "7z"],
      "skipDirs": [],
      "art": ["gba"],
      "players": [
        {
          "name": "RetroArch",
          "component": "com.retroarch.aarch64/com.retroarch.browser.retroactivity.RetroActivityFuture",
          "action": "android.intent.action.MAIN",
          "game": "extra-path:ROM",
          "extras": {
            "LIBRETRO": "/data/data/com.retroarch.aarch64/cores/mgba_libretro_android.so",
            "CONFIGFILE": "/storage/emulated/0/Android/data/com.retroarch.aarch64/files/retroarch.cfg"
          }
        }
      ]
    }
  ]
}
```

</details>

### Champs d’un système

| Champ | Obligatoire | Signification |
| --- | --- | --- |
| `id` | Oui | Un nom court, unique, en minuscules. Il fait partie de l’identité de chaque jeu (`gba/Some Game.gba`) : le changer plus tard fait oublier à Tandem les favoris et le temps de jeu de ce système. |
| `name` | Oui | Le nom complet, affiché sur les cartes de système et l’écran du bas. |
| `short` | Non | Quelques lettres pour les vignettes et les pastilles, comme `GBA`. Par défaut, `name`. |
| `folders` | Non | Les noms de dossiers qui désignent ce système dans n’importe quel dossier de jeux (comparés avec souplesse, voir [Comment les jeux sont trouvés](library.md#how-games-are-found)). Par défaut, l’`id`. Un chemin complet compte comme un dossier de plus à part entière. |
| `extensions` | Oui | Les extensions de fichiers qui comptent comme des jeux, sans le point. Majuscules et minuscules, peu importe. |
| `skipDirs` | Non | Les noms de sous-dossiers à ignorer, pour les données d’émulateur rangées à côté des jeux. |
| `art` | Non | Les noms de dossiers sous `ROMs/downloaded_media/` où prendre les visuels. Par défaut, l’`id`. Le scraping enregistre dans le premier. |
| `aliases` | Non | D’autres noms pour le système, utilisés pour faire correspondre les fichiers de plateforme de Cocoon et Daijisho et les visuels des packs de thèmes (`3ds` pour `n3ds`). |
| `players` | Oui | Les émulateurs capables de faire tourner ce système. Le premier est celui par défaut. |

### Champs d’un émulateur

Chaque entrée de `players` décrit comment lancer un émulateur.

| Champ | Obligatoire | Signification |
| --- | --- | --- |
| `name` | Non | Affiché dans le menu du jeu. Par défaut, le nom du paquet. |
| `component` | Oui | L’activité de l’émulateur, sous la forme `package/full.activity.Name`. |
| `action` | Non | L’action de l’intent. Par défaut, `android.intent.action.VIEW`. |
| `game` | Non | Comment le jeu est transmis ; voir plus bas. Par défaut, `data`. |
| `extras` | Non | Des valeurs supplémentaires à envoyer avec l’intent. Elles gardent leur type JSON : une chaîne, une liste (envoyée comme tableau de chaînes), `true`/`false` ou un nombre. Un nombre issu d’un modèle s’écrit `{"int": "{file.id}"}` (aussi `long`, `float`, `bool`, `uri`, `string`). Ajoute `"optional": true` à cet objet pour omettre l’extra quand un fichier n’a pas la ligne `[name]` que lit son `{tags.<name>}` (le `game_source` de DroidDeck). |
| `extensions` | Non | Les extensions de fichiers que cet émulateur ouvre. Les autres fichiers du système vont à ses autres émulateurs, et le menu du jeu ne le propose que pour celles-ci. DroidDeck liste `steam`, `steamappid` et celles de ses boutiques (`epic`, `gog`, `amazon`, `xbox`…). |
| `own` | Non | `true` : les fichiers de `extensions` sont à cet émulateur seul. Aucun autre émulateur du système n’est utilisé ni proposé pour eux, quel que soit l’émulateur par défaut du système. Moonlight possède `moonlight`. |
| `firstDisc` | Non | `true` : cet émulateur ne sait pas ouvrir la playlist `.m3u` d’un jeu sur plusieurs disques (transmise comme document partagé), alors Tandem lui donne le disque 1 et tu changes de disque depuis son propre menu. Dolphin, ARMSX2 et NetherSX2 l’ont. Voir [Jeux sur plusieurs disques](library.md#multi-disc-games). |
| `data`, `type` | Non | Des modèles pour les données et le type MIME de l’intent, pour les émulateurs qui veulent autre chose que le fichier du jeu (`gamenative://run?appid={file.id}`, par exemple). |
| `categories` | Non | Les catégories d’intent à ajouter. |
| `byExtension` | Non | Des changements pour un type de fichier : un objet par extension (ou `dir` pour les jeux qui sont des dossiers) avec ses propres `action`, `game`, `data` ou `extras`. GameNative s’en sert pour envoyer `game_source` selon l’extension. |
| `store` | Non | Où obtenir l’émulateur. Une page de versions GitHub s’ouvre dans Obtainium s’il est installé ; sinon, le Play Store. |
| `note` | Non | Une remarque pour qui modifie le fichier ; Tandem l’ignore. |

> [!TIP]
> `{"core": "mgba"}` est un raccourci pour RetroArch (`com.retroarch.aarch64`) avec ce core ; ajoute `"package"` pour une autre version de RetroArch. Un unique objet `"launch"` à la place de `players` est accepté aussi.

Le champ `game` prend l’une de ces formes :

| Valeur | Ce que reçoit l’émulateur |
| --- | --- |
| `data` | Un lien de contenu vers le jeu, comme données de l’intent. La plupart des émulateurs autonomes. |
| `extra-uri:<key>` | Le même lien de contenu, dans l’extra nommé `<key>`. |
| `extra-path:<key>` | Le simple chemin du fichier, dans l’extra nommé `<key>`. C’est comme ça que marche RetroArch. |
| `data-file` | Un lien `file://` comme données de l’intent. |
| `none` | Rien : le jeu passe plutôt par `extras` ou `data` via des modèles (Vita3K, GameNative, DroidDeck). |

<details>
<summary>Les modèles utilisables dans extras, data et type</summary>

`{file.path}`, `{file.uri}` (un lien partagé), `{file.fileuri}`, `{file.name}`, `{file.stem}`, `{file.ext}`, `{file.dir}`, `{file.mime}`, `{file.id}` (l’identifiant contenu dans un petit fichier raccourci, comme un `.dpt` Vita ou un `.steam` PC), `{file.text}` (sa première ligne), `{tags.<name>}` (une ligne `[name] value` dedans ; sans elle, l’identifiant du fichier : le `{tags.gamenative}` de GameNative et le `{tags.droiddeck}` de DroidDeck lisent les fichiers que Tandem crée pour leurs jeux, et l’identifiant de n’importe quel raccourci), `{storage}`, `{roms}` et `{package}`.

</details>

<details>
<summary>Pourquoi les liens de contenu ont besoin d’un dossier de jeux choisi</summary>

Un lien de contenu pointe dans le dossier de jeux que tu as choisi (au premier lancement, ou dans **Paramètres › Bibliothèque et visuels › Dossiers de jeux**), et Tandem donne à l’émulateur l’accès à ce seul fichier. C’est pour ça que la deuxième étape de configuration compte pour les émulateurs qui utilisent `data` ou `extra-uri`.

</details>

## Trouver le component et l’action d’un émulateur

La plupart des projets d’émulateurs expliquent comment les frontends doivent les lancer ; cherche « frontend », « intent » ou « ES-DE » dans leur doc. La configuration d’ES-DE (ses `es_find_rules.xml` et `es_systems.xml` pour Android) liste l’activité et l’action de nombreux émulateurs, et se transpose directement :

| Dans ES-DE | Dans `platforms.json` |
| --- | --- |
| L’entrée `package/activity` de l’émulateur dans `es_find_rules.xml` | `component` |
| `%ACTION%=…` | `action` |
| `%DATA%=%ROMSAF%` | `"game": "data"` |
| `%EXTRA_key%=%ROM%` (un chemin de fichier) | `"game": "extra-path:key"` |
| `%EXTRA_key%=%ROMSAF%` (un lien de contenu) | `"game": "extra-uri:key"` |
| Tout autre `%EXTRA_key%=value` | une entrée dans `extras` |

<details>
<summary>Lister les activités d’une appli depuis un ordinateur avec adb</summary>

```sh
adb shell cmd package resolve-activity --brief -a android.intent.action.VIEW <package>
adb shell dumpsys package <package> | grep -i activity
```

</details>

## Plusieurs émulateurs pour un système

Ajoute d’autres entrées à `players`. La première est celle par défaut, et n’importe quel jeu peut en utiliser une autre depuis son menu (<kbd>Y</kbd> › **Modifier le jeu** › **Lancement** › **Émulateur**). Par exemple, pour proposer un mGBA autonome à côté de RetroArch pour la GBA, ajoute-le comme deuxième émulateur.

## Partager ce qui marche

Si tu arrives à faire marcher un émulateur, partage-le, s’il te plaît : ouvre une [demande de nouvel émulateur](https://github.com/ZahakJ/tandem/issues/new?template=new_emulator.yml) avec ton entrée, ou une pull request qui l’ajoute au fichier intégré.
