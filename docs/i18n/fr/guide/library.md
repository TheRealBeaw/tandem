# Ta bibliothèque

Comment Tandem trouve tes jeux, où il va chercher leurs visuels, de quoi sont faites les collections, et où il range tout ce qu’il sait de chaque jeu.

## Ton propre dossier de jeux

Tes jeux peuvent rester là où ils sont déjà, sur la console ou sur une carte SD, dans des dossiers nommés comme tu veux. Indique un dossier à Tandem et ses jeux rejoignent ta bibliothèque.

1. Ouvre **Paramètres › Bibliothèque et visuels › Dossiers de jeux**.
2. Sélectionne **Choisir ton dossier de jeux…**. Le sélecteur de dossiers d’Android s’ouvre.
3. Va dans le dossier où sont tes jeux, sur la carte SD ou sur la console. Si la carte SD n’apparaît pas tout de suite, passe dessus avec le menu dans le coin du sélecteur.
4. Touche **Utiliser ce dossier**.
5. Touche **Autoriser** quand Android demande si Tandem peut s’en servir.

C’est tout : Tandem passe le dossier en revue et ses jeux rejoignent ta bibliothèque un instant plus tard. Un accueil vide, tout comme la configuration du premier lancement, propose aussi **Choisis ton dossier de jeux**.

- **N’importe quelle organisation marche.** Un dossier par système (`3DS`, `gba`, `PS2`…), le dossier d’un seul système, ou tous les jeux mélangés. Les détails sont dans [Comment les jeux sont trouvés](#how-games-are-found).
- **Ajoutes-en autant que tu veux.** Chaque dossier est une carte qui indique les systèmes trouvés dedans et combien de jeux il contient. Tes jeux rejoignent les mêmes systèmes, quel que soit le dossier d’où ils viennent.
- **Les nouveaux jeux arrivent tout seuls.** Tandem surveille tes dossiers tant qu’il est à l’écran : un jeu copié par USB apparaît quelques secondes plus tard, sans rien réanalyser.
- **<kbd>Y</kbd> retire un dossier** (ou un appui long dessus), avec **Annuler** pendant quelques secondes. <kbd>A</kbd> sur un dossier propose **Rechercher les jeux à nouveau** et **Le retirer**. Retirer un dossier ne fait que masquer ses jeux : favoris, infos et temps de jeu sont gardés pour son retour.
- **Une carte SD absente attend sagement.** Sa carte indique **Absent pour le moment**, ses jeux sont masqués, et ils reviennent d’eux-mêmes dès que la carte est remise. Rien n’est oublié.

> [!NOTE]
> `ROMs` sur le stockage interne est le dossier de données de Tandem (sauvegardes, visuels scrapés, notices). Il est toujours lu pour y chercher des jeux aussi, mais tes jeux n’ont pas besoin d’y être.

## Où vivent les jeux

Les jeux peuvent vivre n’importe où sur la console ou sur une carte SD : dans `ROMs`, dans des dossiers que tu choisis ([plus haut](#your-own-games-folder)), ou les deux. **Paramètres › Bibliothèque et visuels › Dossiers de jeux** montre tous les dossiers que Tandem lit.

- **`ROMs` est toujours de la partie.** C’est le dossier de Tandem sur le stockage interne, là où il range ses données, et il est toujours lu pour les jeux aussi. Pas besoin qu’il existe : Tandem le crée la première fois qu’il y enregistre quelque chose. `ROMs` garde l’organisation un dossier par système : seuls ses dossiers de systèmes (`ROMs/n3ds`, `ROMs/switch`…) contiennent des jeux, jamais les fichiers en vrac ni les autres dossiers qui s’y trouvent. Pour des jeux mélangés dans un même dossier, ajoute ce dossier dans Dossiers de jeux.
- **Les dossiers que tu ajoutes s’organisent comme tu veux.** Chacun est lu [de la même façon](#how-games-are-found) : dossiers nommés d’après des systèmes, dossier d’un seul système ou jeux mélangés, avec les sous-dossiers comme dossiers et les mêmes `skipDirs`. Le dossier lui-même peut s’appeler n’importe comment.
- **Tout ça ne fait qu’une bibliothèque.** Un jeu est identifié par son système et son nom de fichier : le même fichier dans deux dossiers ne compte qu’une fois (la copie de `ROMs` l’emporte), et déplacer un jeu sur la carte SD garde ses favoris, ses infos et son temps de jeu.
- **Les visuels** sont lus d’abord dans le `downloaded_media` du dossier du jeu, puis dans `ROMs/downloaded_media`. Les visuels scrapés atterrissent toujours dans `ROMs/downloaded_media`, donc ils marchent pour tous les dossiers.

**La surveillance des dossiers.** Tant que Tandem est à l’écran, il surveille tous les dossiers de jeux : ceux que tu as ajoutés, le dossier de chaque système et tout dossier qui contient un jeu. Un jeu copié par USB ou MTP, supprimé ou renommé apparaît ou disparaît quelques secondes après la fin de la copie, sans réanalyse ; même chose quand tu remets ou retires une carte SD. **Paramètres › Bibliothèque et visuels › Surveiller les dossiers de jeux** la désactive.

<details>
<summary>Accès des émulateurs, stockage cloud, sauvegardes et arrière-plan</summary>

- Les dossiers que tu choisis sont partagés avec les émulateurs comme l’est le dossier `ROMs` à la configuration : les émulateurs qui n’ouvrent que des liens partagés (Eden, Cemu, melonDS) peuvent donc aussi lancer les jeux qui s’y trouvent.
- Un dossier doit être sur la console ou sur une carte SD ; les stockages cloud ne se lisent pas comme des fichiers.
- L’autorisation donnée dans le sélecteur de dossiers et la liste des dossiers sont enregistrées dans `systems.json`, et partent dans les sauvegardes avec les systèmes et les émulateurs.
- Retirer un dossier garde ce que Tandem sait de ses jeux dans `library.json`, sous les mêmes clés : en rajoutant le dossier, tu ne perds rien.
- La surveillance ne tourne jamais quand Tandem est en arrière-plan ou qu’un jeu est lancé ; en revenant dans Tandem, les dossiers sont vérifiés comme avant.

</details>

## Comment les jeux sont trouvés

Tandem passe en revue chaque dossier de jeux et `ROMs` une fois chacun, au démarrage et chaque fois que tu choisis **Paramètres › Bibliothèque et visuels › Réanalyser les jeux**. Un dossier peut être organisé de trois façons, et un même dossier peut les mélanger :

- **Un dossier par système.** Un dossier nommé d’après un système contient les jeux de ce système : tous les fichiers qui ont une de ses extensions. Les noms sont tolérants : `n3ds`, `3DS`, `Nintendo 3DS`, `3DS ROMs` et `Nintendo - Nintendo 3DS` désignent tous la 3DS.
- **Le dossier d’un seul système.** Choisis `Games/3DS` lui-même, et tout ce qu’il contient est pour la 3DS.
- **Tout ensemble.** Un fichier qu’un seul système sait lire (`.3ds`, `.cia`, `.nsp`, `.xci`, `.gba`, `.sfc`, `.z64`…) appartient à ce système où qu’il soit dans un dossier que tu as ajouté (pas dans `ROMs` lui-même), jusqu’à trois niveaux de profondeur. Les formats partagés par plusieurs systèmes, et les plus courants (`.iso`, `.bin`, `.cue`, `.chd`, `.zip`, `.7z`…), ne comptent que dans un dossier nommé d’après un système.

**Les sous-dossiers deviennent des dossiers.** `ROMs/n3ds/RPG/Some Game.3ds` apparaît dans un dossier **RPG** sur l’écran de la 3DS, jusqu’à trois niveaux de profondeur. Sur la grille d’icônes, un système qui s’ouvre comme un dossier contient un dossier par sous-dossier, avec une allure de genre et un mur de jaquettes sur l’autre écran ; les jeux copiés plus tard dans un sous-dossier rejoignent son dossier.

**Les titres sont nettoyés.** `Mario Kart 7 (USA) (En,Fr,Es).3ds` s’affiche **Mario Kart 7** : les mentions de région et de version entre parenthèses disparaissent. Un titre importé d’un gamelist l’emporte.

> [!TIP]
> Un jeu est identifié par son système et son nom de fichier, comme `n3ds/Some Game.3ds`. Déplace-le d’un sous-dossier ou d’un dossier à l’autre, il garde ses favoris et son temps de jeu ; **renommer le fichier** le fait repartir de zéro.

<details>
<summary>Comment les noms des dossiers de systèmes sont reconnus, et ce qui est ignoré</summary>

- **Les noms de dossiers** sont comparés aux `folders` et alias du système dans [`platforms.json`](platforms.md), à son nom, à son nom court et à quelques surnoms, sans tenir compte de la casse, des espaces, de la ponctuation, d’un « roms » ou « games » à la fin ni d’un fabricant au début.
- **Les données des émulateurs sont ignorées.** Certains émulateurs rangent leurs propres dossiers à côté des jeux, comme `nand` et `sdmc` chez Azahar. Chaque système peut lister des dossiers à ignorer (`skipDirs`).
- **Les fichiers cachés sont ignorés :** tout ce qui commence par un point.
- **Les extensions ne sont jamais des jeux.** Hors du dossier propre d’un système, un dossier dont le nom indique qu’il contient des mises à jour, des DLC, des patchs, des mods ou des cheats (`Switch Updates`, `DLC`, `Patches (3DS)`) n’est jamais exploré, pas plus que les dossiers de données habituels (`tandem`, `downloaded_media`, `manuals`, `notes`, `bios`, `saves`, `states` et compagnie).

</details>

![L’écran de la Nintendo 3DS avec les dossiers de genres en premier : Action et aventure, Plateformes, Puzzle, RPG et stratégie, et d’autres, chacun avec un éventail de jaquettes et un nombre de jeux.](../../site/assets/screenshots/system-grid.webp "Un système, ses dossiers en premier")
![L’écran du bas pour un dossier sélectionné : un éventail de ses jaquettes au-dessus du nom du dossier, Action et aventure, et ses 25 jeux.](../../site/assets/screenshots/folder-bottom.webp "Un dossier sélectionné sur l’écran du bas")

### Jeux sur plusieurs disques

Un jeu sur plusieurs disques ne fait **qu’une vignette**, et l’écran du bas indique **3 disques** dans sa ligne d’infos.

- **Avec une playlist `.m3u`** dans le dossier, la playlist est le jeu, et les disques qu’elle liste (à côté ou dans un sous-dossier) ne sont pas des jeux à part.
- **Sans playlist**, les fichiers d’un même dossier dont les noms ne diffèrent que par une mention de disque forment un seul jeu : `Final Fantasy VII (USA) (Disc 1).chd`, `(Disc 2)`, `(Disc 3)`. `[CD 2]`, `(Disk 2 of 3)` et un ` CD2` final comptent aussi, pour des fichiers du même format. Le jeu, c’est le disque 1.

Au lancement, Tandem donne la playlist à l’émulateur, pour que DuckStation, RetroArch et les autres puissent changer de disque depuis leurs propres menus. **Dolphin, ARMSX2 et NetherSX2** ne savent pas ouvrir une playlist transmise par Android : ils reçoivent le disque 1, et tu changes de disque dans leur menu (`firstDisc` dans [`platforms.json`](platforms.md#using-your-own-platformsjson)). Un jeu regroupé d’après les noms démarre partout sur le disque 1.

**Créer des playlists (.m3u)**, dans **Paramètres › Bibliothèque et visuels › Tri et disques**, écrit une playlist à côté des disques de chaque jeu regroupé d’après les noms, pour les émulateurs qui ne changent de disque qu’avec elle. Il montre d’abord ce qu’il va écrire (« Metal Gear Solid : 2 disques → `Metal Gear Solid (USA).m3u` ») et ne déplace ni ne renomme rien. Son message propose **Annuler** ; plus tard, supprime les `.m3u` qu’il a créés (chacun commence par `# Made by Tandem`).

Le temps de jeu, les favoris et les infos restent avec le jeu : il garde la clé de la playlist, ou celle du disque 1. Ce que les autres disques avaient quand ils étaient des vignettes à part (temps de jeu, sessions, un favori) le rejoint une fois, à l’analyse suivante. Les visuels scrapés pour le disque 1 s’affichent aussi pour la playlist.

## Visuels

Tandem utilise les visuels que tu as déjà, rangés comme le font ES-DE et les frontends du même genre, et peut télécharger le reste pour toi.

```text
ROMs/downloaded_media/<system>/<kind>/<game file name>.png
```

Une image appartient à un jeu quand son nom est le nom de fichier du jeu sans l’extension : `Some Game.png` pour `Some Game.3ds`. Tout ce qui suit un double tiret bas est ignoré, donc `Some Game__2.png` correspond aussi.

| Sert pour | Dossiers lus, par ordre de préférence |
| --- | --- |
| Jaquette (vignettes de la grille) | `icon`, `covers`, `box2dfront`, `boxart` |
| Bannière (écran du bas) | `hero`, `fanart`, `screenshot_title`, `titlescreens`, `screenshot_gameplay`, `screenshots` |
| Logo (écran du bas) | `logo`, `marquees`, `wheel` |

**Télécharger des visuels.** Sans compte, via LaunchBox et libretro : **Paramètres › Bibliothèque et visuels › Scraper la bibliothèque**, **Scraper ces jeux** sur un système, ou **Trouver des visuels** dans l’écran de modification d’un jeu (<kbd>Y</kbd> › **Modifier le jeu**). [Visuels et scraping](scraping.md) t’explique tout, et [Confidentialité et scraping](privacy.md#what-is-sent-and-to-whom) dit ce que reçoit chaque source. Tandem ne modifie ni ne supprime jamais les visuels que tu as mis toi-même ; **Effacer les médias téléchargés** ne retire que ce qu’il a téléchargé.

**Choisir une image.** <kbd>Y</kbd> › **Modifier le jeu** › **Visuels** : <kbd>A</kbd> sur la vignette d’une image l’affiche en grand, avec **Choisir parmi les résultats** (ce que chaque source a pour le jeu, <kbd>L1</kbd> / <kbd>R1</kbd> passant de la jaquette à la bannière et au logo), **Choisir une image** (une des tiennes) et **Retirer**. Voir [Modifier un jeu](#editing-a-game).

<details>
<summary>Quelle image l’emporte, noms des dossiers de systèmes, sources et infos complétées</summary>

- **Les noms des dossiers de systèmes** viennent de la liste `art` de chaque système dans `platforms.json` ; pour la 3DS, c’est `n3ds` et `3ds`. Un système sans liste `art` utilise son identifiant : les jeux Windows lisent donc `ROMs/downloaded_media/windows/`, qu’ils soient rangés dans `windows`, `pc` ou `steam`.
- **Quelle image l’emporte.** Pour la jaquette, la bannière et le logo, Tandem affiche l’image indiquée par les infos du jeu, si le fichier est là : une que tu as choisie (**Choisir parmi les résultats** ou **Choisir une image**), un chemin venu d’un [import](importing.md), ou ce qu’un scraping ou les images de la boutique Steam ([plus bas](#windows-and-steam-games)) ont enregistré. Sinon, il prend la première correspondance dans les dossiers ci-dessus ; quand un dossier a plusieurs images pour un jeu, la plus récente gagne.
- **Un logo sans transparence** (un carton titre enregistré comme logo) est ignoré, et le titre s’affiche alors en texte. Les jeux Android se rabattent sur leur icône d’appli.
- **Les sources.** LaunchBox et les miniatures libretro ne demandent pas de compte ; ScreenScraper, IGDB et SteamGridDB utilisent tes propres clés, et iiDB celle de ton compte iiSU ; HowLongToBeat donne les durées de vie. Configure-les dans **Paramètres › Bibliothèque et visuels › Configurer les sources** ; elles sont interrogées dans l’ordre de leurs vignettes (<kbd>L1</kbd> / <kbd>R1</kbd> en déplacent une). Les images scrapées sont enregistrées dans les mêmes dossiers que ci-dessus.
- **Les infos complétées.** Une fois la base LaunchBox téléchargée (**Paramètres › Bibliothèque et visuels › Configurer les sources › LaunchBox**), Tandem complète après chaque analyse de la bibliothèque les descriptions, genres, années, développeurs et nombres de joueurs manquants, à partir de la copie sur la console. Il ne va jamais en ligne pour ça et ne touche jamais à un champ que tu as modifié ou verrouillé.

</details>

## Notices et guides

Garde la notice d’un jeu, sa carte ou sa soluce à côté de lui et lis-la page par page : sur l’écran de Tandem avec <kbd>Y</kbd> › **Notice**, ou sur l’écran du bas pendant la partie (le bouton **Notice** des styles d’acolyte Visuels du jeu et Acolyte Tandem). La dernière page lue est retenue pour chaque jeu.

Mets-les dans `ROMs/manuals/<system>/`, avec les mêmes noms de dossiers `<system>` que pour les visuels (`gb`, `n3ds`, `windows`…), nommés comme le fichier du jeu sans son extension :

```text
ROMs/manuals/gb/Pokemon Red.pdf        for ROMs/gb/Pokemon Red.gb
ROMs/manuals/snes/Chrono Trigger.cbz
ROMs/manuals/nes/Zelda/                 a folder of pictures, one per page
ROMs/manuals/psx/Final Fantasy VII.md
```

Une réanalyse (**Paramètres › Bibliothèque et visuels › Réanalyser les jeux**, ou un retour dans Tandem) repère les nouvelles notices ; la ligne indique combien ont été trouvées.

**La lecture.**

| Bouton | Ce qu’il fait |
| --- | --- |
| <kbd>◀</kbd> / <kbd>▶</kbd>, <kbd>L1</kbd> / <kbd>R1</kbd> | Tourner les pages |
| <kbd>▲</kbd> / <kbd>▼</kbd> | Faire défiler une page zoomée |
| <kbd>A</kbd> | Passer de la page entière à sa largeur (texte plus gros, dans un guide en texte) |
| <kbd>Start</kbd> | Aller à une page par son numéro |
| <kbd>B</kbd> | Revenir en arrière |

Au toucher, sur l’un ou l’autre écran : touche le tiers gauche ou droit de la page pour tourner, le milieu pour zoomer, et la fine barre sous la page pour sauter ; une page zoomée défile au doigt. Sur l’écran du bas, la manette reste au jeu, donc tout se fait au toucher.

**Une notice venue d’ailleurs.** <kbd>Y</kbd> › **Modifier le jeu** › **Infos** › **Notice** › **Choisir un fichier** la sélectionne avec le sélecteur de fichiers d’Android. Tandem la copie dans le dossier des notices du jeu, sous le nom du jeu, et la retient comme notice de ce jeu, même si un fichier au nom différent y apparaît plus tard. **Utiliser celle trouvée** revient à la correspondance par nom. Tandem ne supprime jamais une notice.

<details>
<summary>Formats, et quel fichier l’emporte</summary>

| Format | Ce que c’est | Pages |
| --- | --- | --- |
| `.pdf` | Une notice scannée ou numérique | Chaque page, dessinée à la taille de l’écran quand on y arrive |
| `.cbz`, `.zip` | Un zip d’images (les archives de BD sont des zips) | Une par image, dans l’ordre naturel (`page2` avant `page10`) |
| Un dossier | Des images dans un dossier nommé comme le jeu | Comme ci-dessus |
| `.png`, `.jpg`, `.webp`… | Une seule image : une carte, une fiche mémo | Une |
| `.txt`, `.md` | Un guide, une soluce, une FAQ | Une par chapitre (titres `#`, ou lignes soulignées de `===`/`---`) ; un long chapitre est coupé en parties. Titres, paragraphes, listes, citations et texte préformaté (indenté ou entre balises, pour que les cartes dessinées en texte gardent leurs colonnes) sont mis en page pour la lecture |

Quand plusieurs fichiers correspondent à un jeu, un PDF passe avant un zip, avant du texte, avant une image seule, avant un dossier. Tout ce qui suit un double tiret bas dans le nom est ignoré (`Pokemon Red__scan.pdf`), comme pour les visuels.

</details>

## Jeux Windows et Steam

Les jeux PC vivent dans `ROMs/windows` (ou `ROMs/pc`, `ROMs/steam`) sous forme de petits fichiers raccourcis, pas des jeux eux-mêmes. Les jeux restent installés dans l’appli qui les fait tourner.

| Raccourci | Ce que c’est |
| --- | --- |
| `.steam` | Un jeu Steam, par son app id : ce qu’écrit **Export for frontend** de GameNative pour un jeu Steam (`.steamappid` marche aussi) |
| `.epic` | Un jeu Epic, via **Export for frontend** (`.epicgame` marche aussi ; `.gog` et `.amazon` pour ces boutiques) |
| `.pcgame` | Un jeu perso de GameNative (un jeu ajouté à GameNative depuis un dossier), via **Export for frontend** (`.customgame` marche aussi) |
| `.desktop`, `.lnk` | Un raccourci Winlator |

GameNative est le premier émulateur du système. Pour les raccourcis Winlator, choisis Winlator jeu par jeu (<kbd>Y</kbd> › **Modifier le jeu** › **Lancement** › **Émulateur**) ou comme émulateur du système dans **Systèmes et émulateurs**.

- **Les jeux installés dans DroidDeck ou GameNative n’ont pas besoin de raccourci.** Ils apparaissent tout seuls, de toutes les boutiques : voir [Jeux installés dans DroidDeck et GameNative](#games-installed-in-droiddeck-and-gamenative).
- **DroidDeck comme lanceur.** [DroidDeck](https://github.com/Droid-Deck/DroidDeck/releases) 0.7 ou plus récent fait tourner un jeu Steam dans le vrai client Steam, ainsi que les jeux de ses autres boutiques. Pour un raccourci à toi (`.steam`, `.steamappid`, ou un fichier de boutique comme `.epic` exporté par DroidDeck), <kbd>Y</kbd> › **Modifier le jeu** › **Lancement** › **Émulateur** propose DroidDeck à côté de GameNative (et de Winlator, s’il est installé), pour ce jeu seulement. GameNative reste celui du système par défaut.
- **Les jeux streamés depuis ton PC.** Un fichier `.moonlight` dans le même dossier est un jeu qui tourne sur ton propre PC et se streame vers la console via Moonlight ; il se range avec les autres jeux PC et s’ouvre toujours dans Moonlight. Ce qu’on met dans le fichier est expliqué dans [Streamer depuis un PC à la maison](streaming.md#a-tile-for-each-streamed-game).
- **Des visuels pour les raccourcis Steam.** Après chaque analyse, un jeu `.steam` auquel il manque sa jaquette, sa bannière ou son logo les récupère dans les images publiques de la boutique Steam grâce à son app id, sans compte ni clé, et les enregistre dans `ROMs/downloaded_media/windows/` comme les visuels scrapés. Ça n’arrive jamais pour les jeux masqués ni en mode privé.
- **Les succès Steam.** Avec ta propre clé Web API Steam et ton compte, Tandem affiche les succès d’un jeu Steam et te dit ce que tu as débloqué quand tu reviens d’une partie. Voir [Succès Steam](#steam-achievements).

<details>
<summary>Ce que contient un raccourci, et comment chaque appli est lancée</summary>

La première ligne d’un raccourci contient l’identifiant dont l’appli a besoin : un simple nombre (`123456`), `app_id=123456` ou une ligne `[name] value`, tout marche. GameNative reçoit l’identifiant (un nombre, `app_id`) et la boutique que représente l’extension du fichier (`game_source` : `STEAM`, `EPIC`, `GOG`, `AMAZON`, `CUSTOM_GAME`). Winlator reçoit le chemin du raccourci. Tandem donne à DroidDeck l’identifiant en texte avec son intent `com.droiddeck.launcher.LAUNCH_GAME`, et `game_source` `STEAM` pour un jeu Steam ; dans `platforms.json`, DroidDeck est un lanceur avec une liste `extensions` (voir [Systèmes et émulateurs](platforms.md#emulator-fields)). Un fichier peut contenir un identifiant par appli, chacun sur sa ligne, `[gamenative] 202` et `[droiddeck] 10065604626084986880` : chaque lanceur lit sa ligne, et un fichier sans ces lignes donne aux deux l’identifiant de la première ligne.

</details>

<details>
<summary>Ajouter des images Steam à la main</summary>

En mode privé, par exemple, ou pour un jeu `.steamappid` ou `.epic` : télécharge-les sur n’importe quel ordinateur depuis le CDN de Steam et copie-les, nommées comme le raccourci.

| Image | Depuis `https://cdn.cloudflare.steamstatic.com/steam/apps/<app id>/` | Enregistrer sous |
| --- | --- | --- |
| Jaquette | `library_600x900_2x.jpg` (ou `library_600x900.jpg`) | `ROMs/downloaded_media/windows/icon/<shortcut name>.jpg` |
| Bannière | `library_hero.jpg` | `ROMs/downloaded_media/windows/hero/<shortcut name>.jpg` |
| Logo | `logo.png` | `ROMs/downloaded_media/windows/logo/<shortcut name>.png` |

Pour `ROMs/windows/Some Game.steam`, ça donne `icon/Some Game.jpg`, `hero/Some Game.jpg` et `logo/Some Game.png`. Puis **Paramètres › Bibliothèque et visuels › Réanalyser les jeux**. **Choisir une image** dans l’écran de modification du jeu marche aussi, une image à la fois.

</details>

### Jeux installés dans DroidDeck et GameNative

Les jeux que tu installes dans [DroidDeck](https://github.com/Droid-Deck/DroidDeck/releases) ou télécharges dans [GameNative](https://github.com/utkarshdalal/GameNative/releases) apparaissent tout seuls parmi tes jeux PC, de toutes les boutiques de l’appli, et se lancent directement dans cette appli. Pas de raccourci : rien n’est écrit dans tes dossiers de jeux.

| Appli | Boutiques |
| --- | --- |
| DroidDeck 0.7.1 ou plus récent | Steam, Epic, GOG, Amazon, Xbox, Ubisoft, EA, Rockstar, Battle.net, itch.io, Game Jolt, et les jeux ajoutés à la main dans DroidDeck |
| GameNative | Steam, Epic, GOG, Amazon (ses jeux perso, ajoutés depuis un dossier, ont toujours besoin d’un fichier `.pcgame` venu d’**Export for frontend**) |

- **Quand Tandem regarde.** Au démarrage, quand tu reviens dans Tandem, et avec **Réanalyser les jeux**. Ça ne coûte presque rien : si la bibliothèque d’aucune des deux applis n’a changé depuis la dernière fois, rien n’est relu.
- **Une vignette par jeu.** Un jeu présent dans les deux applis ne fait qu’une vignette, reconnu par l’identifiant de sa boutique (l’app id Steam, le nom d’appli Epic, l’identifiant produit GOG ou Amazon ; par le nom, dans la même boutique, seulement quand une appli ne le donne pas). Il se lance dans l’appli où tu y as joué en dernier, quelle qu’elle soit, sinon dans DroidDeck. <kbd>Y</kbd> › **Modifier le jeu** › **Lancement** › **Émulateur** passe à l’autre pour ce jeu, et ne propose que les applis qui l’ont (un jeu Steam peut aller dans n’importe laquelle).
- **Désinstallé dans l’appli, disparu de Tandem** au coup d’œil suivant. Son temps de jeu, son favori, son statut et sa dernière partie restent, et reviennent avec lui si tu le réinstalles. Un jeu présent dans les deux applis garde sa vignette, et tout ce qu’elle porte, tant que l’une des deux l’a encore.
- **Ton raccourci à toi l’emporte.** Si un fichier de tes dossiers correspond au même jeu (un fichier `.steam` ou `.steamappid` avec son app id, ou un fichier de boutique venu d’**Export for frontend**, comme `Some Game.epic`), tu n’as qu’une vignette, la tienne : son nom, ses visuels et ses données. S’il n’a ni jaquette, ni bannière, ni logo à lui, il prend les images des applis. Lancé dans une appli qui a le jeu, il reçoit l’identifiant propre à cette appli : un export GameNative pour Epic se lance donc aussi dans DroidDeck.
- **Pour jouer.** Continuer, reprendre, fermer et temps de jeu marchent comme pour n’importe quel jeu. Le menu du jeu n’a pas de **Supprimer** pour ceux-là : désinstalle le jeu dans son appli.
- **Paramètres › Bibliothèque et visuels › DroidDeck** et **› GameNative** disent combien de jeux Tandem y a trouvés (toutes boutiques confondues), ou pourquoi il n’en a trouvé aucun (« n’est pas installé », « Requiert le root »), et chacun a un interrupteur pour laisser de côté les jeux de cette appli. <kbd>A</kbd> sur l’état relance un coup d’œil.

**Le root.** Les deux applis rangent leur bibliothèque dans leur propre dossier privé, que les autres applis ne peuvent pas lire : DroidDeck dans `files/library-cache.json`, GameNative dans sa base de données (`databases/pluvia.db`). Tandem les lit en root, via Shizuku, comme le fait la [synchro des sauvegardes Switch](switch.md#one-save-across-eden-duo-and-peanuts-native). Un seul appel root regarde les fichiers des deux applis ; seule une bibliothèque qui a changé est relue. La base de GameNative est copiée dans le stockage de Tandem, lue là en lecture seule puis supprimée ; rien n’est jamais modifié dans l’une ou l’autre appli. Sans root, l’état indique **Requiert le root** et les jeux que tu avais déjà restent tels quels. Sur une console rootée, le gestionnaire de root peut afficher une petite notification à chaque fois ; revenir dans Tandem ne demande qu’une fois par minute au maximum.

**Quand DroidDeck partagera sa bibliothèque.** Un fournisseur de bibliothèque en lecture seule a été proposé en amont pour DroidDeck. Quand le DroidDeck installé l’aura, Tandem s’en servira à la place, sans root pour DroidDeck : l’aide de l’état dira « DroidDeck partage sa bibliothèque avec Tandem », et un changement dans DroidDeck apparaîtra dans Tandem pendant qu’il est ouvert. Le temps de jeu et tout le reste suivent, puisqu’un jeu garde le même identifiant dans les deux cas. GameNative n’a rien de tel, il lui faudra donc toujours le root.

**Des images, jamais depuis Internet.** Tandem copie les images que les applis ont déjà sur la console : celles de DroidDeck (ses visuels SteamGridDB pour les jeux Steam, sinon ceux de Steam ; pour un jeu d’une boutique, ceux du cache de visuels de DroidDeck ou du dossier du jeu), puis celles que GameNative garde dans son cache d’images (les jaquettes qu’il t’a montrées dans sa bibliothèque). Un jeu de boutique que GameNative n’a jamais affiché n’en a aucune tant que tu ne le scrapes pas, comme n’importe quel jeu. Un jeu Steam sans visuels reçoit les images de la boutique Steam comme n’importe quel raccourci `.steam` ([Des visuels pour les raccourcis Steam](#windows-and-steam-games)).

<details>
<summary>Où tout ça est rangé, et ce que reçoit chaque appli</summary>

| Quoi | Où |
| --- | --- |
| La copie par Tandem des listes des deux applis, et les images déjà copiées | `files/app-games/library.json` dans le stockage de Tandem (c’était `files/droiddeck/library.json` ; repris au premier démarrage) |
| Un petit fichier par jeu | `files/app-games/games/` dans le stockage de Tandem : `droiddeck-steam-<app id>.steam`, `droiddeck-<store>-<DroidDeck id>.<store>` (`.droiddeck` pour un jeu ajouté à la main), `gamenative-<store>-<GameNative id>.<store>` |
| Jaquette, bannière, logo | `ROMs/downloaded_media/windows/icon/`, `hero/`, `logo/`, nommés comme le fichier du jeu, comme les visuels scrapés (Effacer les médias téléchargés les retire ; ils reviennent à la réanalyse suivante) |
| Une copie de la base de GameNative, le temps de la lire | Le cache de Tandem (`cache/gamenative-db/`), supprimée juste après |
| Les interrupteurs | `droidDeck` et `gameNative` dans `systems.json` |

Le fichier d’un jeu Steam contient son app id, que les deux applis acceptent. Celui d’une autre boutique contient une ligne par appli, `[gamenative] <id>` et `[droiddeck] <id>`, et les lanceurs de `platforms.json` lisent chacun la leur (`{tags.gamenative}`, `{tags.droiddeck}`).

| Lancé dans | Intent | Extras |
| --- | --- | --- |
| DroidDeck | `com.droiddeck.launcher.LAUNCH_GAME` vers `com.droiddeck.launcher/.FrontEndActivity` | `app_id` (texte) : l’app id d’un jeu Steam, l’identifiant DroidDeck 64 bits de tout autre jeu, écrit non signé. `game_source` : `STEAM` pour un jeu Steam ; pour une autre boutique, son nom (`EPIC`, `GOG`…) seulement avec un DroidDeck plus récent que 0.7.1, qui refuse toute autre source et trouve le jeu par son seul identifiant |
| GameNative | `app.gamenative.LAUNCH_GAME` vers `app.gamenative/.MainActivity` | `app_id` (un nombre : l’app id Steam, l’identifiant produit GOG, ou le numéro propre à GameNative pour un jeu Epic ou Amazon), `game_source` (`STEAM`, `EPIC`, `GOG`, `AMAZON`) |

Le nom de fichier d’une vignette ne change pas tant que l’une des applis a le jeu : un jeu que GameNative avait en premier garde `gamenative-…` quand DroidDeck l’a aussi. Le temps de jeu et le reste sont gardés sous la clé du jeu, `windows/<file name>`. Une image n’est recopiée que si sa taille, sa date ou son chemin a changé, ou si la copie a disparu.

Si tu utilises ta propre copie de `platforms.json` (`ROMs/tandem/platforms.json`), recopie les lanceurs GameNative et DroidDeck depuis celle intégrée : ils lisent désormais `{tags.gamenative}` et `{tags.droiddeck}`, et DroidDeck accepte les extensions de toutes les boutiques.

</details>

![Les infos d’un jeu sélectionné sur l’écran du bas : son visuel remplit l’écran et se fond dans le logo, avec une ligne d’infos, le temps de jeu et son histoire, posée à même le visuel.](../../site/assets/screenshots/guide/game-details-bottom.webp "Les infos d’un jeu sur l’écran du bas")

## Collections

Les collections sont des listes que Tandem construit à partir de ce qu’il sait, sans déplacer aucun fichier. Elles vivent dans la rangée du bas de l’accueil et apparaissent dès qu’elles ont quelque chose dedans.

| Collection | Ce qu’elle contient |
| --- | --- |
| Continuer à jouer | Les 15 jeux auxquels tu as joué le plus récemment, du plus récent au plus ancien (un jeu compte comme joué dès que tu le lances). Affichée dans sa propre rangée en haut de l’accueil, avec en premier un jeu encore lancé. |
| Favoris | Les jeux marqués avec <kbd>Y</kbd> › **Ajouter aux favoris**. |
| Les plus joués | Les jeux qui ont du temps de jeu enregistré, du plus joué au moins joué. |
| Ajoutés récemment | Les 30 jeux les plus récents, selon le moment où Tandem les a vus pour la première fois. |
| Jamais joués | Les jeux que tu n’as jamais lancés depuis Tandem. |
| En cours, À jouer, Terminés | Les jeux selon leur [statut](#game-status), à mettre sur la grille d’icônes (<kbd>Y</kbd> sur une case vide › **Nouveau ›** › **Collection ou genre…**) ou dans un dossier intelligent. Terminés inclut les Complétés. |
| Genres | Un dossier par genre, construit à partir des métadonnées importées. Les jeux sans genre prennent le sous-dossier où ils sont : un dossier nommé `RPG` compte donc aussi comme un genre. Un genre demande au moins deux jeux. |

Les jeux masqués sont exclus de tout, sauf si **Afficher les jeux masqués** est activé.

## Cette semaine

![Le tableau Cette semaine en page : la bannière Le choix de la semaine, puis Reprends là où tu t’étais arrêté et Parce que tu as fini, The Legend of Zelda: Breath of the Wild sélectionné dans la première rangée.](../../site/assets/screenshots/guide/this-week.webp "Cette semaine")
![L’écran du bas pour un choix : le visuel et le logo de The Legend of Zelda: Breath of the Wild, ses puces, Cette semaine · Reprends-le, et la raison en gros : dernière partie il y a 2 semaines, avec 47 min de jeu jusqu’ici.](../../site/assets/screenshots/guide/this-week-bottom.webp "Un choix sur l’écran du bas")

**Cette semaine** est une collection que Tandem compose pour toi chaque lundi, d’après ta façon de jouer. Elle passe en tête des collections, avec sa propre icône calendrier et étoile, et apparaît donc partout où il y a des collections : une vignette sur la grille d’icônes, un orbe sur Orbite, un groupe sur Vedette, la page juste après Continuer sur Scène, une bobine sur Carrousel, et la rangée des collections sur Rayons et Console. Ouverte, c’est un tableau : une bannière **Le choix de la semaine** avec le visuel du jeu, puis une rangée par type de choix. Les jeux d’une rangée sont des cartes sur toute sa largeur, jusqu’à quatre (une rangée plus longue en montre trois et un bout de la suivante, et défile), chacune avec la boîte, la raison sur une puce et le nom du jeu ; une rangée d’un ou deux jeux a la place d’afficher la raison en entier.

| Rangée | Ce qu’on y trouve |
| --- | --- |
| Prochains jeux | Ta propre liste [Prochains jeux](apps.md), en premier, dans ton ordre. |
| Le choix de la semaine | Un jeu que tu n’as pas commencé, ton genre de jeu (les genres, studios et systèmes auxquels tu joues le plus) et bien noté. |
| Reprends là où tu t’étais arrêté | Un jeu en cours que tu as touché pour la dernière fois il y a entre trois jours et quatre mois. |
| Presque fini | Environ trois heures ou moins de l’histoire principale restantes selon HowLongToBeat, ou la plupart de ses succès gagnés. |
| Vite fait, ce soir | Pas commencé, avec une histoire principale de trois heures ou moins selon HowLongToBeat. |
| Parce que tu as fini … | D’autres jeux de la série ou du studio d’un jeu fini ces six derniers mois, puis des jeux bien notés du même genre pour compléter la rangée. |
| Chasse aux succès | Une série de succès RetroAchievements ou Steam entamée, sans être allé bien loin. |
| Pépites cachées | Parmi les jeux les mieux notés que tu possèdes, pas commencés, et hors des trois genres auxquels tu joues le plus. |
| Sortis du placard | En pause ou à jouer depuis deux mois, puis des jeux dans ta bibliothèque depuis six mois et jamais lancés. |
| Nouveaux dans ta bibliothèque | Ajoutés ces deux dernières semaines et pas encore joués (pas juste après la première analyse, quand tout est nouveau). |
| Encore plus de …, Pour changer | Ton genre préféré, et un genre auquel tu joues rarement. |

Une rangée n’apparaît que si quelque chose y correspond. L’écran du bas explique en une phrase pourquoi le jeu sélectionné est là (« Environ 2 h restantes selon HowLongToBeat. », « Même studio que Hades, que tu as fini : Supergiant Games. »), avec les faits derrière sous forme de puces (temps restant, succès, ton temps passé dans son genre, jusqu’à trois). Tant que le tableau est ouvert (en page, ou en fenêtre sur la grille d’icônes), la raison s’affiche en gros (sur la grille d’icônes, à la place de l’histoire du jeu) avec une puce **Cette semaine** et le nom de la rangée, et l’aide des boutons est celle du tableau : <kbd>X</kbd> Relancer, <kbd>Y</kbd> Options. En page comme en fenêtre, le tableau s’adapte à sa hauteur : la bannière et deux rangées entières sont toujours visibles, les cartes grandissent dans la place disponible, et la rangée sélectionnée s’affiche toujours en entier.

- **Il ne bouge pas de la semaine.** Les choix sont tirés à partir de la semaine (du lundi au dimanche) et d’un nombre créé une fois pour toutes sur ta console : le tableau est donc le même à chaque ouverture, et différent de celui de n’importe qui d’autre. Un jeu que tu lances quitte sa rangée (un autre prend sa place) ; une nouvelle semaine apporte un nouveau tableau. Les jeux montrés ces quatre dernières semaines restent à l’écart tant qu’il y a autre chose à montrer, et aucun système ni genre ne monopolise le tableau.
- <kbd>X</kbd> sur une rangée refait son tirage, un peu plus loin dans sa liste : autant de jeux qu’avant, tous différents, et aucun qu’elle vient de montrer tant qu’elle en a d’autres. Une fois qu’une rangée a tout montré cette semaine, elle se remplit à nouveau avec ceux qu’elle a montrés il y a le plus longtemps. Rien d’autre ne bouge sur le tableau : le curseur reste sur la même carte, qui affiche maintenant le nouveau jeu. <kbd>Y</kbd> sur un choix propose **D’autres choix pour cette rangée**, **Pas pour moi** (il ne sera plus jamais suggéré) et **J’y ai joué ailleurs** (il passe en Terminé sans session de jeu), chacun avec Annuler ; **Ajouter aux prochains jeux** le place en haut du tableau.
- <kbd>Select</kbd> (Surprends-moi) tombe d’abord sur un jeu du tableau de la semaine, chacun une fois, puis sur un jeu auquel tu n’as jamais joué.
- **Paramètres › Accueil et disposition › Affichage des jeux › Choix de la semaine** désactive la collection ; **Réinitialiser les suggestions** oublie les jeux que tu as écartés, ce que le tableau a montré récemment et les relances de la semaine.
- Tout est calculé sur la console à partir de ce que Tandem sait déjà : temps de jeu et sessions, statuts, favoris, genres, studios, notes, durées HowLongToBeat que tu as scrapées, succès déjà récupérés, et date d’ajout de chaque jeu. Rien n’est envoyé nulle part, et tes goûts sont recalculés à chaque fois, jamais stockés. Les jeux masqués ne participent jamais, même quand ils sont affichés. Ce qui est gardé (la liste des « pas pour moi », ce qui a été montré récemment, les relances de la semaine) est dans `week.json`, sauvegardé avec tes données de jeu et jamais dans un look partagé.

## Dossiers de l’accueil

Crée tes propres dossiers sur la grille d’icônes pour regrouper jeux, applis et systèmes comme tu veux : <kbd>Y</kbd> sur une vignette › **Modifier** › **Organiser** › **Déplacer vers un dossier…** › **Nouveau dossier…**, ou <kbd>Y</kbd> sur une case vide › **Nouveau ›** › **Nouveau dossier…**. Tout ce qui concerne un dossier (son nom, son allure, son contenu, sa façon de s’ouvrir, sa place, sa suppression) est sur son écran de modification : <kbd>Y</kbd> › **Modifier** (voir [Commandes](controls.md#the-edit-screen)).

- **Les dossiers contiennent des raccourcis.** Le même jeu, la même appli ou le même système peut être dans plusieurs dossiers et sur la grille de l’accueil à la fois. **Déplacer vers un dossier…** le prend là où il est ; **Ajouter aussi à un dossier…** le laisse aussi en place. Retirer un raccourci ne touche jamais au jeu.
- **Des dossiers dans des dossiers,** sur deux niveaux (Accueil › Jeux › RPG). L’en-tête montre le chemin du retour, et <kbd>B</kbd> remonte d’un niveau. Un dossier ne peut pas être mis dans lui-même ni dans un de ses propres dossiers.
- **Trier le contenu…** classe un dossier par Manuel (par défaut), A à Z, Joués récemment, Les plus joués, Ajoutés récemment ou Par système ; les dossiers qu’il contient passent en premier. Ton ordre manuel est gardé : revenir à Manuel le restaure. Déplacer des vignettes ne marche qu’en Manuel.
- **Supprimer le dossier…** demande d’abord confirmation. **Garder son contenu** remonte ce qu’il y avait dedans d’un niveau, à la place du dossier et dans les cases libres qui suivent ; **Le supprimer avec ses sous-dossiers** (maintiens <kbd>A</kbd> jusqu’à ce que l’anneau se remplisse) supprime le dossier, les dossiers qu’il contient et leurs raccourcis. Les jeux et les applis restent dans ta bibliothèque dans tous les cas, et Annuler ramène le dossier.
- **Masquer un dossier** masque tout ce qu’il contient, dossiers compris.

**Les vues.** Dans un dossier, <kbd>X</kbd> change la façon dont il affiche ses jeux (aussi via <kbd>Y</kbd> › **Afficher en…**). Déplacer et sélectionner des vignettes se fait toujours dans la grille. <kbd>L1</kbd> / <kbd>R1</kbd> zooment seulement dans la grille ; dans les autres vues, ils sautent (voir [L1 et R1 dans les dossiers](controls.md#l1-and-r1-in-folders)), et la rangée d’aide indique ce qu’ils font.

| Vue | À quoi elle ressemble |
| --- | --- |
| Grille | Des vignettes, comme sur la grille de l’accueil |
| Étagère | Des tranches sur des étagères, chacune de la couleur de sa jaquette avec le logo et le statut du jeu ; celle sélectionnée pivote pour montrer sa jaquette dans ses propres proportions. Les dossiers qu’il contient ont leurs propres étagères. **Paramètres › Accueil et disposition › Affichage des jeux › Style de l’étagère** choisit une bibliothèque en bois, mate ou ouverte |
| Boîtier | Chaque jeu tel qu’il est en vrai pour son système (une carte Switch, une carte Switch 2 rouge, une cartouche, un disque dans sa pochette) dans un boîtier garni de mousse, qui se soulève quand il est sélectionné |
| Carrousel | Une jaquette à la fois, les autres pivotant sur le côté, avec le nom, le statut et le temps de jeu en dessous |

<details>
<summary>Vrais boîtiers dans Étagère et Boîtier, et anciens dossiers</summary>

Étagère et Boîtier présentent chaque jeu dans le vrai boîtier de son système : un boîtier Switch rouge, un boîtier 3DS ou Wii blanc, un boîtier Wii U bleu, des boîtiers GameCube et PS2 noirs, chacun à sa vraie taille et sa vraie forme, avec le bandeau et la marque du système sur la tranche. La face est toujours le visuel du jeu lui-même à la forme du boîtier (un vrai scan de boîte tel qu’il est imprimé, sinon sa meilleure image recadrée) ; Tandem ne dessine jamais de bandeau, de logo ni de titre sur une jaquette. La tranche d’un jeu Switch 2 a un haut noir avec la marque au-dessus d’un **2**, et Boîtier lui donne une carte Switch 2 rouge. Seul un title ID qui commence par 04 fait d’un jeu un jeu Switch 2 (celui de son paquet Peanuts, un `[04…]` dans le nom du fichier, ou la liste de Peanuts) ; un `.nup` seul ne suffit pas, puisque Peanuts empaquette aussi les jeux Switch, et un dump sans ID est un jeu Switch. Les marques des tranches sont dessinées avec des formes et des mots ; aucun logo n’est copié. Avec une clé SteamGridDB, les jaquettes Switch et Switch 2 viennent d’abord de ses grandes jaquettes en 600 × 900, si bien que la plupart des jeux ont une vraie jaquette.

**Des jaquettes dans toutes les vues.** Une jaquette remplit toujours sa vignette, sa carte ou son boîtier bord à bord avec un vrai visuel, sur tous les systèmes. Tandem regarde toutes les images du jeu (un vrai scan de boîte, sa jaquette et son icône de boutique, sa bannière, son écran titre et ses captures) et affiche celle qui remplit le mieux la forme : un scan de boîte ou une grande jaquette en 600 × 900 dans une carte en portrait, l’icône carrée dans une vignette carrée, un key art dans une carte large. Une image n’est jamais trop agrandie au-delà de sa taille tant qu’il y en a une plus nette : une petite icône de 256 pixels enregistrée comme face de boîte cède la place à l’icône de 1024 pixels du jeu. Les boîtes sont recadrées par le haut, pour garder le bandeau imprimé et le titre ; un key art est recadré autour de sa partie la plus chargée. Un jeu qui n’a qu’une toute petite image l’affiche entière sur un flou d’elle-même plutôt qu’agrandie. Une boîte que tu as choisie toi-même dans **Modifier le jeu** passe en premier partout où elle va. Les jaquettes Switch et Switch 2 gardent la forme haute du vrai boîtier sur Vedette et sur Rayons. Un paquet Peanuts ou un dump décompressé trouve aussi les visuels nommés d’après son titre, ponctuation mise à part.

L’Étagère utilise d’abord les vrais scans de boîtes et de tranches quand tu en as : active **Boîte** dans les **Visuels** de l’écran de scraping (depuis libretro, ScreenScraper et LaunchBox). Ils sont enregistrés à part de tes jaquettes (`box2dfront`, `box2dside`), donc rien d’autre ne change.

Les dossiers créés avant l’arrivée des raccourcis gardent leur contenu hors de la grille de l’accueil, comme avant.

</details>

## Dossiers intelligents

Un dossier intelligent se remplit tout seul à partir de règles, comme « RPG 3DS jamais lancés » ou « Pokémon ». Son contenu se met à jour quand la bibliothèque, les infos d’un jeu ou son historique de jeu changent, et la vignette indique combien de jeux il contient.

1. Appuie sur <kbd>Start</kbd> › **Nouveau** › **Dossier intelligent…**.
2. Définis les règles. <kbd>A</kbd> sur un choix affiche toutes ses options en grille (<kbd>◀</kbd> / <kbd>▶</kbd> les font défiler aussi) ; **Systèmes** ouvre une grille de tes systèmes avec leurs icônes, et **Genres** une grille de puces de genres, cochées quand elles sont choisies. Chaque genre n’est proposé qu’une fois, quelle que soit l’orthographe de tes scrapers (« Platform » et « Platformers », « Role Playing Game » et « Role-Playing » ne font qu’une puce), et un jeu compte pour chaque partie d’un genre comme « RPG & Strategy » ; Cette semaine regroupe les genres de la même façon. L’autre écran montre les jeux qui correspondent au fur et à mesure.
3. <kbd>Start</kbd> ou **Créer le dossier** enregistre ; <kbd>B</kbd> sort sans enregistrer.

| Règle | Ce qu’elle fait |
| --- | --- |
| Correspondance | **Toutes les règles** (par défaut) : un jeu doit passer toutes les règles que tu as réglées. **Une seule règle** : une suffit, donc Favoris seulement avec Genres RPG donne tous les favoris et tous les RPG. Les règles laissées sur Tous ne comptent ni dans un sens ni dans l’autre. |
| Systèmes | Seulement les jeux des systèmes choisis. Aucun choisi : tous les systèmes. |
| Genres | Les jeux qui ont l’un des genres choisis. Les jeux sans genre prennent leur sous-dossier, comme pour Genres plus haut. |
| Titre contient | Les titres qui contiennent ce texte, majuscules ou pas. Avec **Lire comme** sur **Regex**, le texte est une expression régulière cherchée n’importe où dans le titre. Un motif invalide ne correspond à rien, et le formulaire le signale. |
| À partir de, Jusqu’à | Les années de sortie, bornes comprises. Les jeux sans année sont exclus dès que l’une est réglée. |
| Favoris seulement | Seulement les jeux marqués comme favoris. |
| Joués | **Joués** (un historique de jeu, quel qu’il soit), **Jamais lancés** ou **Tous**. |
| Statut | Les jeux qui ont l’un des [statuts](#game-status) choisis ; **Aucun** désigne les jeux sans statut, et Terminé prend aussi les jeux Complétés. |
| Combien | **Tous**, ou 5, 10, 20 ou 50 jeux tirés au hasard parmi les résultats. Le tirage reste le même jusqu’au prochain démarrage de Tandem. |
| Émulateur | Seulement les jeux qui se lancent avec cet émulateur, par leur propre choix ou par celui de leur système. |
| Note à partir de, Note jusqu’à | La note du jeu sur cinq étoiles, par demi-étoiles. Les jeux sans note sont exclus dès que l’une est réglée. |
| Développeur contient, Éditeur contient | Les développeurs ou éditeurs qui contiennent ce texte, majuscules ou pas (`Capcom`, `Square`). |
| Joué plus de, Joué moins de | Le temps de jeu, toutes sessions comprises, en heures (de 1 à 100). Moins de prend aussi les jeux jamais lancés. |
| Dernière partie | **Ces 1, 7, 30, 90 ou 365 derniers jours** ; **Pas depuis** 30, 90 ou 365 jours (jamais lancés compris) ; ou **Jamais**. |
| Trier | A à Z, Joués récemment, Les plus joués, Ajoutés récemment ou Par système. Le dossier garde cet ordre ; le **Trier par** général ne s’applique pas. |
| Ouvrir les jeux sur | **Haut**, **Bas** ou **Par défaut**. Les jeux ouverts depuis le dossier démarrent sur cet écran, sauf si le jeu a son propre réglage d’écran. |

Pour un coup d’œil rapide sans créer de dossier, les filtres de la [recherche](controls.md#search) utilisent les mêmes règles : Système, Genre, Année (par décennie), Note (au moins), Statut, Joué et Favoris, avec ou sans texte saisi.

<kbd>Y</kbd> sur un dossier intelligent propose **Modifier les règles…**, **Ouvrir les jeux sur** et, sous Plus, **Passer en dossier classique**, qui garde les jeux qu’il contient en ce moment dans un dossier ordinaire (sous forme de raccourcis, donc ils restent aussi partout ailleurs où ils sont). Sur un dossier classique, **En faire un dossier intelligent** ouvre le même formulaire, en partant des systèmes qu’il contient.

<details>
<summary>Plus sur les dossiers intelligents</summary>

- Quand un dossier classique devient intelligent, ce qu’il contenait et qui n’est pas encore sur la grille de l’accueil y retourne.
- Les dossiers intelligents ne contiennent pas de dossiers, et rien ne peut y être déplacé ou mis à la main.
- **Ouvrir les jeux sur** marche aussi pour les dossiers classiques.
- Les dossiers intelligents peuvent être relookés, renommés, masqués et supprimés comme n’importe quel dossier.
- Les jeux masqués n’y apparaissent que tant que les jeux masqués sont affichés, et masquer un dossier intelligent masque le dossier, pas ses jeux.
- Ils sont enregistrés dans `icon-grid.json` avec le reste de la grille. Les dossiers créés avant Correspondance et les nouvelles règles se lisent comme avant : toutes les règles, aucune des nouvelles.
- **Dernière partie** compte les jours depuis le dernier calcul du dossier (tout changement dans la bibliothèque ou les infos d’un jeu, ou un nouveau démarrage).

</details>

## Tri et affichage

<kbd>Y</kbd> sur l’écran d’un système ou d’une collection, quand un dossier est sélectionné, ouvre le menu **Affichage** (aussi dans **Paramètres › Bibliothèque et visuels › Tri et disques** et **Paramètres › Accueil et disposition › Affichage des jeux**).

- **Trier par** : Nom, Joués récemment, Les plus joués, Année de sortie, Note, Ajoutés récemment ou Système (par système, puis par nom : pour les collections qui mélangent les systèmes). Continuer à jouer, Les plus joués et Ajoutés récemment gardent leur propre ordre.
- **Les noms sautent l’article du début :** The Legend of Zelda se range à L, tout comme la lettre où sautent <kbd>L2</kbd> / <kbd>R2</kbd>. The, A et An en anglais, toujours ; Le, La, Les et L’ en français, Der, Die et Das en allemand, El, La, Los et Las en espagnol quand Tandem ou l’appareil parle cette langue ; ال au début d’un titre arabe. Le japonais et le chinois n’en ont pas. **Ignorer « Le » et « The »** dans **Paramètres › Bibliothèque et visuels › Tri et disques** le désactive.
- **Favoris en premier** (même page, ou <kbd>Start</kbd> › **Trier**) place tes favoris en haut de chaque liste triée, chaque partie dans l’ordre choisi. Un jeu que tu mets en favori pendant qu’une liste est ouverte bouge à sa prochaine ouverture.
- **Titres des jeux** : afficher le nom sous chaque vignette, ou seulement le visuel.
- **Jeux masqués** : les afficher ou les cacher.

## Modifier un jeu

Tout ce que tu peux changer sur un jeu tient sur un seul écran : <kbd>Y</kbd> sur le jeu › **Modifier le jeu** (sur la grille d’icônes, <kbd>Y</kbd> › **Modifier** sur sa vignette). La jaquette du jeu trône en grand à gauche avec Pip à côté, et en dessous une petite copie de l’écran du bas tel qu’il montre le jeu (son image avec le logo), qui suit chaque changement. À droite, cinq sections. <kbd>L1</kbd> / <kbd>R1</kbd> passent de l’une à l’autre, ou touche-en une.

![L’écran de modification d’un jeu encore sans visuel : la section Visuels ouverte, Trouver des visuels sélectionné qui indique qu’il manque la jaquette, la bannière et le logo, et six vignettes d’images vides en dessous.](../../site/assets/screenshots/guide/game-edit-no-art.webp "L’écran de modification d’un nouveau jeu (une illustration avec un jeu inventé)")

| Section | Ce qu’on y trouve |
| --- | --- |
| **Visuels** | **Trouver des visuels** ; **Sur les écrans** : les écrans du haut et du bas tels qu’ils seront, avec l’image que montre chacun et qui l’a choisie (voir [plus bas](#the-pictures-on-the-screens)) ; puis **Ses visuels** en vignettes : jaquette, bannière, logo, écran titre, capture et vidéo. En dessous, **Choisir parmi les résultats**, **Taille et place du logo** et, pour une vignette de la grille de l’accueil, sa **Forme** et ses **Coins** |
| **Infos** | Titre, année, genres, développeur, éditeur, joueurs, note et description ; **Tout déverrouiller** ; la **Notice** du jeu et sa correspondance **Succès** |
| **Lancement** | **Émulateur**, **Lancement perso**, **Créer la version native** (les jeux Switch que Peanuts Native sait compiler), **Démarrer sur**, **Écran du bas en jeu**, **Appli acolyte** et **La fermer avec le jeu**, et sur les consoles AYN **Mode performance**, **Mode du ventilateur** et **Fréquence d’actualisation** |
| **Ranger** | Favori, Statut, Prochains jeux, Notes, Épingler à l’accueil, Masquer ce jeu, Sessions de jeu…. Sur une vignette de la grille de l’accueil : Déplacer vers un dossier…, Ajouter aussi à un dossier…, Sortir du dossier, Trier ce dossier…, Retirer de l’accueil |
| **Effacer** | **Réinitialiser les infos**, **Effacer l’historique de jeu**, **Supprimer le jeu…** (Désinstaller l’appli… pour un jeu Android) |

<kbd>B</kbd> recule d’un niveau (un choix, la page d’une image, une liste de dossiers) et ferme l’écran depuis une section ; <kbd>Y</kbd> le ferme d’un coup. Un choix (Démarrer sur…) liste ses options avec <kbd>A</kbd>, celle en service cochée ; <kbd>◀</kbd> / <kbd>▶</kbd> les font aussi défiler. **Émulateur** ouvre plutôt le [sélecteur d’émulateur](#choosing-an-emulator). Un appui long sur une ligne explique ce qu’elle veut dire.

**Un jeu sans visuel.** L’écran s’ouvre sur **Visuels** avec **Trouver des visuels** sélectionné : <kbd>Y</kbd> › **Modifier le jeu** › <kbd>A</kbd> suffit. Tandem scrape ce seul jeu avec tes réglages de scraping, toujours pour sa jaquette, sa bannière et son logo, sans toucher aux images verrouillées. C’est la carte qui raconte comment ça se passe, et elle continue de le dire : quelle source elle interroge (une barre court en bas), puis ce qu’elle a trouvé (« Trouvé : Jaquette et Bannière », et les vignettes se remplissent) ou qu’elle n’a rien trouvé, et où elle a cherché (« Rien trouvé pour … dans LaunchBox »). Elle dit aussi quand elle n’a trouvé que les infos du jeu et aucune image, ou qu’aucune de tes sources ne cherche encore les jeux de ce système. Quand la base LaunchBox doit d’abord être préparée, elle montre où ça en est. Sur un tel jeu, **Modifier le jeu** dans le menu Y indique **Sans visuel**. Un jeu qui a ses visuels s’ouvre aussi sur **Visuels**, sa jaquette en surbrillance.

**Des visuels qui peuvent être plus nets.** Les images téléchargées par un ancien Tandem étaient gardées plus petites qu’aujourd’hui (jaquette en 640 pixels, bannière en 1280), ce qui peut paraître flou sur l’écran du bas. Sur un tel jeu, **Trouver des visuels** s’allume et dit lesquelles peuvent gagner en netteté (ici la jaquette et la bannière ; la pastille indique **Plus net**) ; <kbd>A</kbd> les récupère à nouveau aux tailles actuelles, pour ce jeu seulement. Les images que tu as choisies toi-même (marquées **À toi**) sont gardées. Les tailles sont dans [Des visuels plus nets](scraping.md#starting-a-scrape).

**Quand rien n’est trouvé.** Un jeu plus récent que les listes de tes sources, ou nommé autrement chez elles, a ses prochaines étapes juste sous la carte :

- **Autre nom…** relance la recherche avec un nom que tu tapes (le nom sur la boîte, sans sous-titre, ou le nom anglais). **Choisir parmi les résultats** utilise ensuite ce nom aussi.
- **Choisir parmi les résultats** et **Choisir une image**, comme sur la vignette d’une image.
- **Configurer SteamGridDB** (ou IGDB, ou ScreenScraper) quand une source en ligne n’est pas encore configurée. LaunchBox et libretro ne connaissent que les jeux plus anciens ; SteamGridDB (une clé gratuite) est en général le premier à avoir les visuels des nouveaux jeux PC et Switch. Une ligne sous les étapes nomme toutes les sources qui attendent encore une clé.

Hors ligne, la carte indique que seul ce qui est sur la console a été cherché. En mode privé, elle dit que Tandem reste hors ligne.

![Trouver des visuels après une recherche infructueuse : la carte indique Rien trouvé dans LaunchBox, avec Autre nom…, Choisir parmi les résultats, Choisir une image et Configurer SteamGridDB en dessous, et une ligne qui nomme les sources qui attendent encore une clé.](../../site/assets/screenshots/guide/game-edit-find-nothing.webp "Quand rien n’est trouvé (une illustration avec un jeu inventé)")

![L’écran de modification de Super Mario 3D Land sur Visuels : Trouver des visuels (Au complet), puis Sur les écrans : l’écran du haut et celui du bas montrent tous deux la bannière, choix de Tandem, et Ses visuels qui pointent en dessous.](../../site/assets/screenshots/guide/game-edit-art.webp "Visuels, avec toutes les images")

**Une image.** <kbd>A</kbd> sur une vignette l’affiche en grand, dit d’où elle vient (tu l’as choisie, un scraping l’a trouvée, ou elle vient du dossier de visuels du jeu) et quel écran la montre en ce moment (**À l’écran du haut en ce moment**), et propose :

- **Choisir parmi les résultats** (jaquette, bannière et logo) : ce que chaque source a pour ce jeu, en grille. <kbd>L1</kbd> / <kbd>R1</kbd> passent de la jaquette à la bannière et au logo. Celle que tu choisis est verrouillée, pour que les scrapings suivants la gardent.
- **Choisir une image** (**Choisir une vidéo** sur la vignette vidéo) : une des tiennes, via le sélecteur de fichiers d’Android. Verrouillée aussi.
- **Retirer** : oublie l’image indiquée par les infos du jeu, et l’image du dossier de visuels revient s’il y en a une. Annuler la remet. Tandem ne supprime jamais un fichier que tu as mis dans les dossiers de visuels.

### Choisir un émulateur

<kbd>A</kbd> sur la ligne **Émulateur** d’un jeu (sur sa carte <kbd>Y</kbd>, ou dans **Modifier le jeu** › **Lancement**) liste tous les émulateurs installés capables de le faire tourner. Chaque ligne a l’icône et le nom de l’appli, ce que fait ce choix (**Lance le jeu**, **Reprend une partie en cours**, **Ouvre le menu de l’émulateur**, ou pour Peanuts Native **À préparer d’abord dans Peanuts (Prepare)**, pour Asterwake **Lance le jeu en natif, ou ouvre l’appli pour le préparer**), une petite étiquette qui dit d’où il vient (**Intégré**, **Venu de Cocoon** ou **Ton platforms.json**), et **Par défaut** ou **Ce jeu** sur celui en service. Les profils d’une même appli sont regroupés sous son nom. <kbd>A</kbd> en choisit un pour ce jeu ; choisir celui marqué **Par défaut** rend le jeu à son système. L’émulateur par défaut du système se règle sur sa page dans **Systèmes et émulateurs**.

- **Les lanceurs venus de Cocoon.** Un fichier de plateformes Cocoon ou Daijisho dans `ROMs/platforms/` peut contenir plusieurs profils d’un même émulateur. Leurs noms perdent les ajouts entre crochets, et la ligne dit plutôt ce que fait chacun : « Eden (Resume) » de Cocoon passe par Thor Reaper, qui te ramène au jeu s’il tourne encore. Un profil qui ne fait que répéter un émulateur intégré n’apparaît pas deux fois, et un profil qui démarre via le lanceur propre à Cocoon (qui ne marche que dans Cocoon) n’apparaît pas. Un profil dont l’appli n’ouvre que son propre type de fichier, qu’aucun émulateur intégré du système ne lit, apporte ce type au système : ces fichiers deviennent des jeux et ne s’ouvrent que dans cette appli. Comme n’importe quelle appli ayant accès au stockage peut écrire ces fichiers, Tandem te demande avant de lancer un premier jeu avec l’un de leurs profils (et à nouveau si le fichier change la façon de le lancer), n’en retient que la manière d’ouvrir la fenêtre, et ne le laisse jamais atteindre Tandem lui-même ni d’autres fichiers que le jeu.
- **Les jeux Switch.** Peanuts Native et Peanuts Native+ sont proposés pour tous les jeux Switch tant qu’ils sont installés, et lancent le jeu par son title ID (tiré de la bibliothèque de Peanuts, ou d’un `[0100…]` dans le nom du fichier). Tandem ne sait si Peanuts a préparé un jeu que s’il peut lire la bibliothèque de Peanuts (avec Shizuku) ; d’ici là, la ligne indique **À préparer d’abord dans Peanuts (Prepare)**, et Peanuts n’est jamais l’émulateur par défaut pour ce jeu. Asterwake est proposé aussi : il reçoit le chemin du jeu, lance un jeu qu’il a préparé et sinon s’ouvre pour le préparer ; il n’est donc l’émulateur par défaut que si rien d’autre ne fait tourner le jeu. Un jeu Switch 2 tourne dans Peanuts Native+ ou Asterwake, Peanuts Native+ en premier. Le système `switch2`, lui, se lance dans Banana Native, avec Asterwake et Peanuts Native+ à côté ([Jeux Switch](switch.md)).
- **Les jeux Vita qui ont un portage natif.** Un portage Android natif d’un jeu Vita (le jeu entier reconstruit pour tourner sans émulateur) apparaît sous le nom **Portage natif** pour ce jeu seulement, reconnu grâce au title ID de son fichier `.dpt`, et devient son choix par défaut dès qu’il est installé ; Vita3K reste dans la liste. Il ouvre d’abord l’écran du portage, où tu lances le jeu (sauf si le portage est réglé pour le passer). Un jeu laissé ouvert là-bas reprend où tu l’as laissé, et l’écran du bas marche comme pour n’importe quel autre jeu.
- **N’importe quelle autre appli.** La liste se termine par **Autre appli…**, qui montre tes applis installées : n’importe laquelle peut lancer le jeu, un portage ou un émulateur que Tandem ne connaît pas. Si l’appli dit savoir ouvrir ce type de fichier, elle reçoit le jeu ; sinon, elle s’ouvre telle quelle, comme un portage qui apporte ses propres données. La liste d’un système, dans **Systèmes et émulateurs**, s’y termine aussi.
- **Une commande de lancement à toi.** **Modifier le jeu** › **Lancement** › **Lancement perso** prend une ligne `am start`, comme dans Pegasus, et lance le jeu avec elle à la place de son émulateur : `-n paquet/activité`, `-a`, `-d`, `-t`, `-c`, `-f` et des extras (`--es`, `--ez`, `--ei`, `--el`, `--ef`, `--eu`, `--esa`) ; un `adb shell am start` collé devant ne gêne pas. `{file.uri}`, `{file.path}` et les autres [modèles](platforms.md) y mettent le jeu. Un jeu qui n’est qu’une ligne comme ça, par exemple un titre 3DS installé dans Azahar une fois sa ROM partie, s’ajoute avec <kbd>Y</kbd> sur son système › **Plus** › **Ajouter un jeu par commande de lancement** : un nom et la ligne, enregistrés en `<name>.launch` dans le dossier du système (tu peux aussi écrire ce fichier toi-même). La ligne est lue, jamais exécutée dans un shell ; comme un profil Cocoon, elle ne donne que la façon d’ouvrir la fenêtre, n’atteint jamais Tandem lui-même ni d’autres fichiers que le jeu, et Tandem te demande une fois avant le premier lancement (et à nouveau si la ligne change). Vide la ligne pour revenir à l’émulateur.

### Les images sur les écrans

Un jeu a des images (jaquette, bannière, logo, captures…), et chaque écran en montre une derrière le jeu. **Sur les écrans**, dans la section **Visuels** (là où s’ouvre <kbd>Y</kbd> sur le jeu › **Modifier le jeu**), montre l’**Écran du haut** et l’**Écran du bas** tels qu’ils seront, chacun avec l’image qu’il montre et qui l’a choisie :

- **Choix de Tandem**, avec la marque de Pip : Tandem choisit l’image la plus nette qui convient à cet écran (voir plus bas). C’est le point de départ de tous les jeux.
- **Ton choix**, avec une punaise : c’est toi qui l’as choisie, et elle reste jusqu’à ce que tu en choisisses une autre.

<kbd>A</kbd> sur un écran ouvre sa page.

![La page de l’écran du haut pour Mario Kart 7 : l’écran en grand montre la bannière (choix de Tandem, 1920×1080 depuis LaunchBox), puis Tous les visuels : Laisser Tandem choisir coché et chaque image en vignette avec son type, sa taille et sa provenance.](../../site/assets/screenshots/guide/game-edit-screen-art.webp "La page d’un écran")

- En haut, cet écran en grand, recadré comme il l’est vraiment (celui du bas montre une image trop petite pour le remplir entière et plus petite, sur un flou d’elle-même). Il affiche l’image sélectionnée au fil de tes déplacements, avec **Aperçu** et ce que fera <kbd>A</kbd>.
- **Laisser Tandem choisir** vient en premier, avec l’image que Tandem choisirait. Elle est cochée tant que Tandem choisit ; <kbd>A</kbd> lui rend l’écran.
- Puis **Tous les visuels** : tout ce que le jeu a, dans ses infos et dans chaque dossier de visuels (plusieurs versions d’un même type aussi), chacun avec son type (Bannière, Bandeau, Fanart, Écran titre, Capture, Jaquette, Boîte réelle, Logo, Ton image), sa taille en pixels et sa provenance (SteamGridDB, ScreenScraper, LaunchBox, IGDB, libretro, Steam, **Ton fichier**, **Téléchargée** par un ancien Tandem, ou **Dossier d’images** pour les images que toi ou un autre frontend y avez mises). Celle à l’écran est cochée, avec **Choix de Tandem** ou **Ton choix** ; la marque de Pip est sur celle que Tandem choisirait. Une taille en orange est trop petite pour remplir l’écran du bas. Celles qui peuvent remplir un écran passent en premier, les plus grandes d’abord.
- <kbd>A</kbd> sur une image l’affiche tout de suite sur cet écran. Annuler remet ce qu’il y avait. Pour les deux écrans, choisis-la sur chacun.
- **Plus de visuels** : **Trouver des visuels** (comme plus haut), **Choisir parmi les sources** (ce qu’ont SteamGridDB, ScreenScraper, IGDB et LaunchBox, selon ta configuration), **Configurer SteamGridDB** tant qu’il n’a pas de clé (une clé gratuite apporte de grandes bannières, des logos et des jaquettes Switch en hauteur), et **Ajouter depuis un fichier** : une image de la console, gardée dans `ROMs/tandem/art/games/<system>/` et affichée sur cet écran. Tandem affiche aussi toute image que tu mets dans `ROMs/downloaded_media/<system>/fanart/` (nommée comme le fichier du jeu).

Changer une image sur sa propre page (une nouvelle bannière, par exemple) se voit tout de suite partout : les vignettes, les écrans ici, et l’accueil derrière.

**Comment Tandem choisit.** Sur l’écran du haut, le key art du jeu passe devant (une bannière ou un fanart), puis un écran titre, puis une capture, puis la boîte, chacun selon ce qu’en garde un recadrage en 16:9 et sa netteté une fois affiché. L’écran du bas est presque carré et tout près de tes yeux, il est donc plus exigeant sur la taille : une grande bannière (les 3840 × 1240 de SteamGridDB, gardées en 2560 × 827) y passe toujours devant, recadrée sur sa partie la plus chargée, mais une image qu’il faudrait agrandir au-delà de 1,5× serait affichée en petit, elle ne compte donc que pour la part de l’écran qu’elle remplit. Un petit bandeau de 1920 × 620 s’affiche comme une fine bande : une capture ou un écran titre qui remplit l’écran l’emporte ; entre images d’un même type, la plus grande gagne toujours. Ton choix passe outre tout ça.

**Infos.**

- <kbd>A</kbd> sur un champ permet de taper une nouvelle valeur et le **verrouille**, pour que le scraping n’y touche pas.
- <kbd>X</kbd> verrouille ou déverrouille un champ.
- Vider un champ le rend au scraping.
- La **Note** est sur 5 (4.5, par exemple).
- **Effacer › Réinitialiser les infos** (maintiens <kbd>A</kbd>) vide tous les champs remplis par toi ou par un scraping et les déverrouille, prêts pour un nouveau **Trouver des visuels**. Annuler les ramène.

Quelques réglages propres à chaque jeu vivent aussi dans leurs sections :

| Ligne | Ce qu’elle fait |
| --- | --- |
| Appli acolyte (**Lancement**) | Une appli Android (un guide, une carte, un lecteur de musique) lancée sur l’écran du bas avec le jeu, à la place de l’acolyte de Tandem. **La fermer avec le jeu** la ferme quand tu reviens dans Tandem (il faut Shizuku), sinon elle reste ouverte. |
| Succès (**Infos**) | Le jeu RetroAchievements associé à celui-ci. Sa page liste les jeux RetroAchievements les plus proches quand tu es connecté, **Saisir l’ID** prend le numéro dans l’adresse de la page du jeu, et **Pas de succès** les désactive pour ce jeu. **Automatique** revient à la correspondance de Tandem, par fichier et par titre. |
| Notice (**Infos**) | La notice ou le guide du jeu : celle trouvée par son nom dans `ROMs/manuals`, ou un fichier que tu choisis (**Choisir un fichier**), copié et retenu pour ce jeu. **Lire** l’ouvre. Voir [Notices et guides](#manuals-and-guides). |
| Taille et place du logo (**Visuels**) | La **Taille** du logo (50–150 %), sa **Place** (Auto, Gauche, Centre, Droite, Haut ou Bas) et un petit décalage dans chaque sens, chacun réglé avec <kbd>◀</kbd> / <kbd>▶</kbd>, par-dessus le visuel du jeu. L’autre écran et la petite copie à gauche montrent chaque changement au fur et à mesure. |

Une appli acolyte ne se lance qu’avec deux écrans, quand le jeu démarre sur l’écran du haut et que son système ne laisse pas l’écran du bas à l’émulateur. L’écran du bas affiche un petit badge pour un jeu qui en a une.

Tout ça est gardé dans les infos du jeu : ça le suit d’un sous-dossier à l’autre et fait partie de chaque sauvegarde.

## Statut d’un jeu

Note où tu en es avec chaque jeu. <kbd>Y</kbd> › **Statut** en donne un, et **Sans statut** l’efface :

| Statut | Signification |
| --- | --- |
| À jouer | Pour un jour |
| En cours | En train d’y jouer |
| Terminé | Générique vu |
| Complété | Tout fait, 100 % |
| En pause | Mis de côté pour l’instant |
| Sans fin | Pas de fin, joué pour le plaisir |

Un jeu à jouer, ou sans statut, passe tout seul **En cours** après une session de dix minutes ou plus ; rien d’autre ne change de lui-même. La première fois qu’un jeu est terminé reste en mémoire, même si tu repasses En cours pour une deuxième partie.

Le statut s’affiche sur l’autre écran avec le jeu, à côté de son temps de jeu face à l’estimation de HowLongToBeat (quand un scraping en a récupéré une) et de sa progression RetroAchievements. **En cours**, **À jouer** et **Terminés** sont des collections que tu peux mettre sur la grille d’icônes, et les dossiers intelligents peuvent trier par statut.

### Trophées

Tandem décerne ses propres trophées, gagnés grâce à tes parties et aux statuts de tes jeux sur tous les systèmes, jeux Switch et PC compris : 25 en bronze, argent et or (jouer une heure, finir cinq jeux, jouer sept jours d’affilée, lancer un jeu avant 7 h du matin…) et un trophée de platine, **Maître Tandem**, pour les avoir tous. Chacun est fêté au moment où tu le gagnes.

Ils sont recalculés à chaque fois à partir de ton historique de jeu, donc ils ne le contredisent jamais ; seul le jour où chacun a été gagné pour la première fois est gardé.

### RetroAchievements

Connecte-toi avec ton nom d’utilisateur RetroAchievements et ta clé Web API dans **Paramètres › Bibliothèque et visuels › Comptes › RetroAchievements** (sur retroachievements.org : **Settings › Keys**). Chaque jeu est associé à sa série de succès RetroAchievements la première fois que tu le sélectionnes :

- **Par le hash du fichier**, calculé sur la console comme le fait RetroAchievements : pour les cartouches et la DS, et pour les disques : PlayStation, PlayStation 2 et PSP (leurs fichiers de démarrage), Sega CD et Saturn (l’en-tête du disque) et PC Engine CD (son programme de démarrage), à partir d’images `.cue`/`.bin`, `.iso`, `.img` et `.cso`. Un jeu sur plusieurs disques est associé par son disque 1. Les images CHD, PBP et Dreamcast ne sont pas encore lues ; ces jeux sont associés par leur titre.
- **Sinon par son titre.** **Modifier le jeu › Infos › Succès** choisit une autre série à la main, ou aucune.

Ensuite :

- **L’écran du bas** affiche ta progression sous le temps de jeu du jeu sélectionné.
- **<kbd>Y</kbd> › Succès** sur le jeu liste toute la série : combien tu en as et tes points (et combien en hardcore et en softcore), puis chaque succès avec son badge (gris tant qu’il est verrouillé), sa description, ses points, sa rareté (la part des joueurs du jeu qui l’ont), quand tu l’as eu et dans quel mode, et une étiquette **Manquable** sur ceux que tu peux rater pour de bon. L’autre écran montre celui sélectionné avec toute sa description.

  | Bouton | Ce qu’il fait |
  | --- | --- |
  | <kbd>L1</kbd> / <kbd>R1</kbd> | Filtrer : Tous, Verrouillés, Débloqués, Manquables (avec le nombre de chacun) |
  | <kbd>Y</kbd> | Trier : ordre d’origine, plus rares d’abord, plus de points |
  | <kbd>A</kbd> | Indices : les commentaires des joueurs sur ce succès, depuis RetroAchievements |
  | <kbd>X</kbd> | Redemander à RetroAchievements |
  | <kbd>B</kbd> | Revenir des indices, puis fermer |

  Les indices sont récupérés quand tu appuies sur <kbd>A</kbd>, et seulement à ce moment-là. Ils peuvent divulgâcher le jeu, alors ils restent floutés jusqu’à ce que tu appuies à nouveau sur <kbd>A</kbd> (ou que tu en touches un) ; **Plus** (ou <kbd>X</kbd>) charge les suivants. Le filtre et le tri restent comme tu les as laissés jusqu’à la fermeture de Tandem.
- **Pendant que tu joues** (styles Visuels du jeu et Acolyte Tandem sur l’écran du bas), une puce **Succès** ouvre la série sous le jeu : ceux qu’il reste à avoir d’abord, avec **Verrouillés**, **Manquables** et **Tous** à toucher. Touche un succès pour ouvrir sa description et les indices des joueurs ; ce toucher est la seule chose qui les récupère, et ils sont floutés jusqu’à ce que tu les touches. La manette reste au jeu. La page montre ce qui a été gardé du dernier coup d’œil ; **Revérifier** redemande à RetroAchievements. Rien d’autre n’est vérifié pendant que tu joues.

La liste est gardée sur la console une fois récupérée, donc elle s’ouvre tout de suite, et en mode privé aussi ; **Se déconnecter** la supprime. Les jeux masqués ne sont jamais associés, listés ni recherchés. Ce que reçoit RetroAchievements est dans [Confidentialité](privacy.md#what-is-sent-and-to-whom).

### Succès Steam

Un jeu Steam (un raccourci `.steam`, voir [Jeux Windows et Steam](#windows-and-steam-games)) peut afficher ses succès Steam, comme les RetroAchievements s’affichent pour les jeux console. Configure-le dans **Paramètres › Bibliothèque et visuels › Comptes › Steam** :

1. **Clé Web API Steam** : ta propre clé, sur [steamcommunity.com/dev/apikey](https://steamcommunity.com/dev/apikey) (n’importe quel nom de domaine fait l’affaire). Elle est gardée sur cet appareil, hors des sauvegardes d’Android, et ne va qu’à Steam.
2. **Compte Steam** : ton SteamID64, l’adresse de ton profil (`steamcommunity.com/profiles/…` ou `…/id/name`) ou ton nom de profil, que Tandem résout via Steam. À la connexion, chaque jeu Steam est recherché une fois.
3. **Chercher les succès** redemande à Steam pour tous les jeux Steam. Sinon, un jeu est recherché quand tu le sélectionnes (au plus toutes les dix minutes) et quand tu reviens d’une partie (tout de suite, ou dès que deux minutes sont passées depuis la dernière recherche). **Se déconnecter** oublie la clé, le compte et tout ce qui a été récupéré avec.

> [!IMPORTANT]
> Tes **Détails des jeux** doivent être **Public** dans les paramètres de confidentialité de ton profil Steam, sinon Steam refuse de dire ce que tu as débloqué.

Ensuite :

- **L’écran du bas** affiche une pastille **Steam**, combien tu en as débloqué, et les derniers déblocages avec les prochains à obtenir en gris, sous le temps de jeu du jeu.
- **<kbd>Y</kbd> › Succès** sur le jeu les liste tous : son icône (grise tant qu’il est verrouillé), son nom, sa description (un succès caché le reste jusqu’à ce que tu le débloques), quand tu l’as débloqué, et sa rareté en part des joueurs qui l’ont. <kbd>A</kbd> affiche la description ; <kbd>X</kbd> redemande à Steam.
- **Stats › Succès** affiche ton compte Steam à côté de ton profil RetroAchievements, réunit les déblocages des deux services des 30 derniers jours dans une même liste (ceux de Steam avec une pastille **Steam**), et liste en dessous tous les jeux Steam qui ont des succès. <kbd>A</kbd> sur un jeu ouvre sa liste.
- **Quand tu reviens** d’un jeu Steam, Tandem le recherche en arrière-plan et Pip te dit ce que tu as débloqué : un message par succès, avec son icône et sa rareté, pour les trois premiers, puis un pour le reste. Rien n’est dit la première fois qu’un jeu est recherché : te connecter avec cent succès déjà gagnés ne fait donc pas de bruit.

Un jeu Steam streamé ([un fichier `.moonlight`](streaming.md#a-tile-for-each-streamed-game)) s’y joint dès que son fichier a une ligne `[steam] <app id>`. Les jeux masqués ne sont jamais recherchés, et rien n’est envoyé en mode privé. Ce que reçoit Steam est dans [Confidentialité](privacy.md#what-is-sent-and-to-whom).

## Temps de jeu

Tandem enregistre combien de temps tu joues à chaque jeu, du moment où il lance un jeu jusqu’à ce qu’il revienne à l’écran.

Pour chaque jeu, tu as le temps de jeu total, le nombre de lancements et la date de ta dernière partie. L’écran du bas les affiche, et les dossiers montrent le total de tout ce qu’ils contiennent. Pour effacer l’historique d’un jeu : <kbd>Y</kbd> › **Modifier le jeu** › **Effacer** › **Effacer l’historique de jeu**. Le **Journal** tient une frise de tes sessions avec tes propres notes.

> [!NOTE]
> Une session de moins de dix secondes est considérée comme un faux départ et n’est pas comptée (le jeu devient quand même ta dernière partie, et Continuer l’affiche), et une session compte six heures au maximum, au cas où la console se serait mise en veille avec un jeu ouvert.

### Stats

L’écran **Stats** s’ouvre depuis <kbd>Start</kbd> › **Outils** › **Stats**, l’appli **Stats** ou **Trophées** sur la grille d’icônes, ou la pastille **★ Stats** de la barre du haut quand elle est activée. <kbd>L1</kbd> / <kbd>R1</kbd> passent d’un onglet à l’autre :

| Onglet | Ce qu’il montre |
| --- | --- |
| Résumé | Temps de jeu total, sessions et séries, un graphique sur 30 jours, tes jeux les plus joués, et le temps de jeu par système en mosaïque (une case par système, à la taille de sa part). <kbd>A</kbd> sur un système liste les jeux auxquels tu as joué dessus, du plus joué au moins joué ; la case que se partagent les plus petits systèmes (« 6 autres ») liste les jeux joués sur chacun d’eux |
| Bibliothèque | Tes jeux joués par statut : En cours, À jouer, Terminés et complétés, En pause, Sans fin. **Trie tes jeux joués** passe en revue ceux qui n’ont pas de statut, un par un, du plus joué au moins joué |
| Trophées | La vitrine des jeux que tu as finis, et tous les trophées, ceux encore verrouillés avec un anneau qui montre où tu en es |
| Sessions | Toutes les sessions de jeu (voir plus bas) |
| Succès | Tes RetroAchievements, quand tu es connecté |

**Exporter les stats de jeu** (**Paramètres › Jeu et système › Tes données**) écrit le temps de jeu, le nombre de parties et la dernière partie de chaque jeu dans `ROMs/tandem/play-stats.csv`.

### Modifier les sessions

Corrige une session qui a trop duré ou fusionne les deux moitiés d’une même soirée. **Stats › Sessions** liste toutes les sessions, les plus récentes d’abord et regroupées par jour, avec la jaquette du jeu, son titre, l’heure de début et la durée. <kbd>Y</kbd> sur un jeu › **Modifier le jeu** › **Ranger** › **Sessions de jeu…** ouvre la même liste avec seulement les sessions de ce jeu ; **Tout voir** revient à toutes.

<kbd>Y</kbd> sur une session (ou un appui long) ouvre son menu :

| Option | Ce qu’elle fait |
| --- | --- |
| Modifier la durée | <kbd>◀</kbd> / <kbd>▶</kbd> la change d’une minute, <kbd>L1</kbd> / <kbd>R1</kbd> de dix minutes. D’une minute à 24 heures. |
| Changer la date et l’heure | <kbd>◀</kbd> / <kbd>▶</kbd> décale le jour d’un cran, ou l’heure d’une minute ; <kbd>L1</kbd> / <kbd>R1</kbd> d’une semaine ou d’une heure. Une session ne peut pas finir dans le futur. |
| Fusionner avec la suivante | Proposé quand la session suivante est du même jeu et commence moins de 10 minutes après la fin de celle-ci. Les deux ne font plus qu’une session, durées additionnées. |
| Seulement ce jeu | N’affiche que les sessions de ce jeu. |
| Supprimer | Retire la session. Maintiens <kbd>A</kbd> jusqu’à ce que l’anneau se remplisse. |

**Effacer toutes les sessions**, en haut de la liste, retire toutes les sessions affichées (seulement celles du jeu, quand la liste n’en montre qu’un) : maintiens **Effacer** dans la fenêtre jusqu’à ce que l’anneau se remplisse.

> [!WARNING]
> Supprimer et effacer des sessions est définitif.

Après chaque changement, le temps de jeu, le nombre de parties et la dernière partie du jeu sont recalculés à partir de ses sessions, et les totaux, séries et graphique de Stats suivent.

<details>
<summary>Temps de jeu importé, notes du Journal, jeux supprimés et masqués</summary>

- Le temps de jeu importé d’un autre frontend n’a pas de sessions : il ne peut pas être modifié ici et reste tel quel ; **Effacer l’historique de jeu** l’efface.
- Les notes du Journal suivent leur session, sont réunies quand deux sessions fusionnent, et partent quand une session est supprimée.
- Les sessions d’un jeu supprimé avec **Garder les stats de jeu** restent dans la liste sous son ancien titre, avec sa jaquette enregistrée s’il y en a une.
- Les sessions des jeux masqués n’apparaissent que tant que les jeux masqués sont affichés, et en mode privé seulement tant qu’ils sont dévoilés.

</details>

## Supprimer un jeu

Fais de la place sans quitter le canapé : <kbd>Y</kbd> sur un jeu › **Modifier le jeu** › **Effacer** › **Supprimer le jeu…** le retire de ton stockage et de Tandem. Avant que quoi que ce soit parte, une fenêtre liste exactement ce qui va être supprimé, avec les tailles :

- **Les fichiers du jeu,** avec toutes leurs parties (voir plus bas).
- **Ses visuels téléchargés** (activé par défaut) : chaque image et clip nommés d’après le jeu dans `ROMs/downloaded_media/<system>/<kind>/`. Si un autre jeu du même système a le même nom de fichier, il affiche les mêmes visuels : ils restent donc.
- **La fiche de Tandem** : ses infos, son favori, son entrée dans Prochains jeux, sa vignette sur la grille de l’accueil, ses collections et sa mémoire des dossiers masqués. **Garder les stats de jeu** (désactivé par défaut) garde son temps de jeu, ses sessions et ses notes du Journal pour l’appli Stats.
- **Les sauvegardes restent dans l’émulateur.** Tandem ne sait pas où chaque émulateur les range, donc il n’y touche jamais.

Maintiens **Supprimer** (<kbd>A</kbd>, ou du doigt) jusqu’à ce que l’anneau se remplisse ; lâcher avant annule. Un message indique combien de place a été libérée.

> [!CAUTION]
> Supprimer un jeu est définitif.

Certains jeux ne sont pas vraiment dans ton dossier de jeux :

- **Les jeux PC** (`.pcgame`, `.desktop`, `.steam` et raccourcis du même genre pour GameNative, Winlator ou Steam via DroidDeck), les fichiers `.dpt` **Vita** et les fichiers de title id `.ps3` **PS3** ne sont que des raccourcis. En supprimer un retire le raccourci ; le jeu lui-même reste installé dans son appli, alors désinstalle-le là-bas pour libérer la place.
- **Les jeux Android** affichent plutôt **Désinstaller l’appli…**, qui ouvre l’écran de désinstallation d’Android. Une fois l’appli partie, Tandem l’oublie.

<details>
<summary>Jeux en plusieurs fichiers, et ce que Tandem ne supprimera jamais</summary>

**Les jeux en plusieurs fichiers emportent leurs parties :** un `.cue` ses pistes `.bin`, un `.gdi` ses pistes, une playlist `.m3u` ses disques (et leurs pistes), un [jeu sur plusieurs disques](#multi-disc-games) sans playlist tous ses disques, un `.ccd` ses `.img` et `.sub`, un `.mds` son `.mdf`, et un jeu en dossier (un dossier PS3 `Game.ps3`, par exemple) tout ce qu’il contient. Une partie qu’une autre playlist ou un autre fichier cue du même dossier utilise encore reste, et la fenêtre le signale.

**Sécurité.** Tandem ne supprime jamais rien en dehors du dossier ROMs, des dossiers ajoutés dans Systèmes et de `downloaded_media`. Il vérifie où se trouve réellement chaque fichier, et refuse quand un fichier ou un lien dans un jeu pointe ailleurs. Il ne supprime jamais le dossier entier d’un système, ni un dossier qui contient d’autres jeux. Un jeu lancé doit d’abord être fermé (la fenêtre propose de le fermer). Un jeu masqué peut être supprimé tant que les jeux masqués sont affichés ; en mode privé, son nom n’apparaît jamais dans un message, et rien à son sujet n’est enregistré dans les journaux.

</details>

## Où sont tes données

Tandem garde tout ce qu’il sait dans de simples fichiers JSON, dans le stockage privé de l’appli.

> [!WARNING]
> Désinstaller Tandem supprime ces fichiers. [Sauvegarde](#back-up-and-restore) d’abord pour les garder.

<details>
<summary>Les fichiers, un par un</summary>

- `library.json` : ce qu’il sait de chaque jeu : titre, description, genres, développeur, éditeur, année, joueurs, note, favori, masqué, émulateur choisi, chemins des visuels et historique de jeu.
- `settings.json` : tes paramètres, y compris l’apparence, les dossiers masqués et la surveillance des dossiers.
- `icon-grid.json` (grille de l’accueil et dossiers), `home.json` (dock et réglages de l’accueil), `widgets.json`, `sessions.json` (sessions de jeu), `journal.json`, `extras.json`, `trophies.json` (le jour où chaque trophée a été gagné ; pas dans les sauvegardes, puisque les trophées sont recalculés à partir de tes parties), `systems.json` (choix d’émulateurs, dossiers des systèmes et dossiers de jeux que tu as ajoutés), `app-prefs.json` (tes choix pour les applis Android, voir [Applis Android](apps.md)), `controllers.json`, `scraping.json` et `manual-pages.json` (la page où chaque notice a été laissée).

</details>

## Sauvegarder et restaurer

Enregistre tes favoris, ton temps de jeu, ta disposition et tes paramètres dans un dossier que tu peux copier n’importe où, et remets-les plus tard.

**Sauvegarder.** **Paramètres › Jeu et système › Tes données › Sauvegarder** crée une nouvelle sauvegarde dans `ROMs/tandem/backup/<date_time>/` ; les anciennes restent. Tu choisis ce qu’elle contient, sous forme de quatre cartes que <kbd>A</kbd> coche ou décoche :

| Partie | Contient |
|---|---|
| Données de jeu | Favoris, infos, temps de jeu, sessions de jeu, journal, dossiers masqués, correspondances RetroAchievements |
| Apparence | Thème, couleurs, fonds d’écran, sons, animations |
| Disposition et dossiers | Grille d’icônes, dossiers, dock, widgets |
| Systèmes et émulateurs | Choix d’émulateurs, dossiers des systèmes, choix pour les applis (écran, nom, icône), manettes, réglages de scraping |

> [!NOTE]
> Les clés et identifiants de scraping et ta clé RetroAchievements sont laissés de côté, sauf si tu actives **Clés de compte et identifiants**. Le dossier de sauvegarde est sur le stockage partagé, où les autres applis qui ont accès au stockage peuvent le lire.

**Restaurer.** **Restaurer** liste les sauvegardes, les plus récentes d’abord, avec un résumé comme « 1 204 jeux · 38 vignettes · 6 dossiers · il y a 2 jours », et si chacune a été faite à la main ou automatiquement.

1. Choisis une sauvegarde.
2. Coche les parties à récupérer (une partie décochée garde ce qui est sur l’appareil en ce moment).
3. Confirme. Les écrans se mettent à jour tout de suite.

<kbd>X</kbd> supprime la sauvegarde sélectionnée.

<details>
<summary>Sauvegardes automatiques, contenu d’une sauvegarde, et anciennes sauvegardes</summary>

- **Les sauvegardes automatiques.** Tandem en enregistre une avant une restauration, avant **Importer ma config Cocoon** et avant **Réinitialiser le look**. Il garde les cinq dernières sauvegardes automatiques ; celles que tu fais toi-même restent jusqu’à ce que tu les supprimes.
- **Ce qu’il y a dedans.** Chaque sauvegarde est un dossier contenant les fichiers [ci-dessus](#where-your-data-lives) plus un `manifest.json` qui liste son contenu, les nombres (jeux, vignettes, dossiers, widgets, sessions) et la version de Tandem.
- **Chaque partie est restaurée à part :** si l’une ne peut pas être lue, les autres sont quand même récupérées, et le message dit laquelle. Restaurer ne désactive jamais le mode privé, et les clés déjà sur l’appareil restent quand la sauvegarde n’en a pas.
- **Les anciennes sauvegardes.** Une sauvegarde faite par un ancien Tandem (`library.json` et `settings.json` directement dans `ROMs/tandem/backup/`) apparaît en fin de liste comme **Ancienne sauvegarde**.

</details>
