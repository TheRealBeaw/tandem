# Jeux Switch : Eden Duo et Peanuts Native

Les jeux Switch peuvent tourner dans quatre applis que Tandem connaît : **Eden Duo** (Eden avec des compagnons de jeu sur le second écran), **Eden** tout court, **Peanuts Native**, qui reconstruit un jeu que tu possèdes pour le faire tourner sans émulateur, et **Asterwake**, une appli native de la même famille. Cette page explique comment Tandem choisit entre elles, comment compiler un jeu en natif, et comment garder une seule sauvegarde pour un jeu entre Eden Duo et Peanuts Native.

> [!TIP]
> Tout ici est facultatif. Avec seulement Eden installé, les jeux Switch se lancent tout simplement dans Eden.

## Dans quelle appli tourne un jeu Switch

Tandem choisit l’appli de chaque jeu tout seul ; tu peux passer outre jeu par jeu.

| Appli | Quand Tandem l’utilise |
| --- | --- |
| [Eden Duo](https://github.com/igawa6/eden-duo) | Le premier émulateur de la Switch : celui par défaut pour tous les jeux Switch tant qu’il est installé |
| Eden | Quand Eden Duo n’est pas installé, ou quand tu le choisis pour un jeu |
| [Peanuts Native](https://github.com/igawa6/peanuts-native/releases) | Par défaut, seulement pour les jeux qu’il a compilés ([plus bas](#peanuts-native)) ; tu peux le choisir pour n’importe quel jeu Switch |
| Peanuts Native+ | Une seconde version de Peanuts Native avec plus de profils de jeux, installée à côté de la version officielle sous son propre paquet. Tandem la traite comme la version officielle |
| [Asterwake](https://github.com/Link-248/asterwake/releases) | Quand tu le choisis pour un jeu, ou quand aucune autre appli ne peut le faire tourner ([plus bas](#asterwake)) |

Pour un jeu donné, Tandem décide comme ceci :

1. **L’émulateur que tu lui as choisi le fait tourner** (<kbd>Y</kbd> › **Modifier le jeu** › **Lancement** › **Émulateur** ; voir [Choisir un émulateur](library.md#choosing-an-emulator)). Peanuts Native et Peanuts Native+ figurent dans cette liste pour tous les jeux Switch ; pour un jeu dont Tandem ne sait pas si Peanuts l’a préparé, la ligne indique **À préparer d’abord dans Peanuts (Prepare)**, et le choisir ouvre Peanuts avec le title ID du jeu quand Tandem le connaît. Asterwake y figure aussi ; sa ligne indique **Lance le jeu en natif, ou ouvre l’appli pour le préparer**.
2. Sinon, **un jeu que Peanuts Native a compilé tourne dedans**. Si les deux applis Peanuts l’ont compilé, il tourne dans le Peanuts Native officiel, celui qui est tenu à jour ; un jeu compilé seulement par Peanuts Native+ tourne dans celui-ci.
3. Sinon, l’émulateur du système (Eden Duo, puis Eden ; **Paramètres › Bibliothèque et visuels › Systèmes et émulateurs** change celui du système). Un jeu que Peanuts n’a pas compilé n’y va jamais, sauf si tu le choisis.

**Les jeux Switch 2** (title ID commençant par `04`, venant de la bibliothèque de Peanuts, d’un paquet Peanuts, ou avec un `[04…]` dans le nom du fichier) rangés dans le dossier `switch` ne tournent que dans Peanuts Native+ ou Asterwake. Leur émulateur par défaut est Peanuts Native+ tant qu’il est installé, sinon Asterwake ; la liste des émulateurs le précise.

**Le dossier `switch2`** est un système à part entière, distinct de la Switch. Ses jeux se lancent dans [Banana Native](https://git.eden-emu.dev/moceure/BananaNative/releases), qui ouvre directement un jeu qu’il a déjà préparé, et sinon son propre écran pour le préparer. Asterwake et Peanuts Native+ sont proposés à côté tant qu’ils sont installés ; Peanuts Native+ est l’émulateur par défaut d’un jeu qu’il a compilé. Le dossier accepte les paquets `.nup` et les dumps décompressés (`switch2/Some Game/base/exefs/main`), pas les `.nsp` ni les `.xci`.

**Les mises à jour et extensions ne sont pas des jeux.** La mise à jour et les DLC d’un jeu Switch sont des dumps à part, en général dans le dossier du jeu. Tandem les écarte : un fichier dont le nom porte une étiquette de mise à jour ou de DLC (`[UPD]`, `[UPD1.41]`, `[DLC …]`) ou un title ID qui n’est pas celui d’un jeu de base (celui d’une mise à jour finit par `800`, celui d’une extension par `1xxx`), et tout dossier nommé pour des mises à jour ou des DLC (`updates/`, `dlcs/`). Un fichier dont le nom n’indique ni l’un ni l’autre est un jeu. Le dossier d’un jeu qui ne contient plus qu’un jeu ne s’affiche pas comme un dossier : le jeu est listé directement, et un dossier avec plusieurs jeux reste un dossier. Un dossier qui ne contient que des mises à jour ou des DLC n’affiche rien, puisqu’il n’y a aucun jeu à lancer.

**Les jeux décompressés.** Un jeu gardé sous forme de dossier de fichiers plutôt que d’un seul `.nsp` ou `.xci` (`switch/Some Game/base/exefs/main`, avec `updates/` à côté de `base/`) s’affiche comme un seul jeu, au nom de son dossier. Rien à l’intérieur ne s’affiche comme jeu ou comme dossier. Seuls Peanuts Native et Asterwake font tourner ces jeux : par défaut, l’appli Peanuts qui l’a compilé.

**Les jeux gardés seulement en paquet Peanuts.** Un jeu que Peanuts Native garde sous forme de son propre paquet `.nup`, sans dump à côté (`switch/Some Game/Some Game.nup`, avec son dossier de compilation `<title ID>-work/` juste à côté), s’affiche comme un seul jeu, au nom du paquet. Son dossier de compilation ne s’affiche jamais comme un jeu. Quand le dump est aussi dans ta bibliothèque, seul le dump s’affiche. Ces jeux ne tournent que dans Peanuts, par title ID, ou dans Asterwake, par le chemin du paquet ; un jeu Switch 2 (title ID commençant par `04`) tourne dans Peanuts Native+.

Pour revenir au choix automatique après avoir choisi un émulateur, appuie sur <kbd>A</kbd> sur **Émulateur** et choisis celui marqué **Par défaut**, l’émulateur par défaut du jeu (Peanuts Native pour un jeu compilé, sinon le premier émulateur du système).

<details>
<summary>Noms des paquets</summary>

| Appli | Paquet |
| --- | --- |
| Eden Duo | `io.github.zahakj.edenduo` ou `dev.igawa6.edenduo` (le premier quand les deux sont installés) |
| Eden | `dev.eden.eden_emulator` |
| Peanuts Native | `dev.nxnative.android.peanuts` |
| Peanuts Native+ | `dev.nxnative.android.peanuts.plus` |
| Banana Native | `dev.bananative.android` |
| Asterwake | `dev.asterwake.android` |

</details>

## L’écran du jeu d’Eden Duo

Certains jeux Switch ont droit à leur propre second écran, en bas.

Avec Eden Duo, un jeu s’ouvre normalement sur l’écran du haut, avec Tandem en dessous. Quand Eden Duo a un compagnon pour cette version précise du jeu, un bouton **Écran du jeu** sur l’écran du bas y affiche le second écran du jeu lui-même (une carte, un inventaire). **Hide**, en haut à droite, rend l’écran à Tandem.

Tandem se donne l’autorisation de piloter Eden Duo via Shizuku la première fois. Voir [Pendant que tu joues](ayn-thor.md#while-you-play).

## Peanuts Native

Peanuts Native compile un jeu Switch à partir de ta propre copie, une seule fois, sur la console (5 à 40 minutes sur la Thor), puis le fait tourner en natif. Configure-le d’abord dans sa propre appli ; Tandem se contente de lui demander ce qu’il a.

> [!IMPORTANT]
> **Il faut [Shizuku](resume.md).** Tandem lit la bibliothèque de Peanuts et lance les jeux compilés via la commande de contrôle de Peanuts, que seul le shell peut utiliser. Sans Shizuku, Tandem ne sait rien de Peanuts, et tous les jeux Switch tournent dans Eden Duo ou Eden comme avant.

| Ce que tu vois | Où | Ce que ça veut dire |
| --- | --- | --- |
| Badge **⚡ Natif** | Sur l’écran du bas avec le jeu, et dans le panneau de Vedette | Peanuts l’a compilé : <kbd>A</kbd> le lance en natif |
| **Créer la version native** | <kbd>Y</kbd> › **Modifier le jeu** › **Lancement** | Peanuts a un profil pour ce jeu et cette version, et peut le compiler. <kbd>A</kbd> lance la compilation dans l’appli Peanuts la plus complète qui en est capable. Pip dit « Compilation native de … en cours. Compte 5 à 40 minutes ; tu peux continuer à jouer en attendant » |
| **Version native en cours** · `Importing · 31 %` | <kbd>Y</kbd> › **Modifier le jeu** › **Lancement**, pendant la compilation | L’étape de la compilation et où elle en est. <kbd>A</kbd> redemande à Peanuts |
| « Peanuts Native ne peut pas compiler cette copie : … » | Un message après la compilation | Peanuts a refusé, et dit pourquoi (en général, une version du jeu pour laquelle il n’a pas de profil) |

Aucune ligne ne s’affiche pour un jeu dont Peanuts n’a pas de profil. La progression s’affiche aussi dans l’appli Peanuts elle-même.

![L’écran du bas avec un jeu Switch compilé par Peanuts Native sélectionné : ses visuels, son logo et le badge ⚡ Natif.](../../site/assets/screenshots/guide/peanuts-native-badge.webp "Un jeu compilé par Peanuts Native")

**L’écran du bas.** Peanuts Native dessine lui-même le second écran d’un jeu quand il fournit un compagnon pour ce jeu : Tandem lui laisse donc l’écran du bas (le style **Laisser à l’émulateur**). Pour un jeu compilé sans compagnon, l’écran du bas affiche les Visuels du jeu de Tandem, comme pour n’importe quel autre jeu. <kbd>Y</kbd> › **Modifier le jeu** › **Lancement** › **Écran du bas en jeu** le change jeu par jeu.

<details>
<summary>Comment Tandem suit Peanuts</summary>

Tandem demande à Peanuts ce qu’il a compilé quand Tandem repasse au premier plan (au plus toutes les 30 secondes), et tout de suite quand tu appuies sur <kbd>A</kbd> sur **Version native en cours**.

Un jeu est rattaché à la bibliothèque de Peanuts par son fichier, par le dossier dans lequel Peanuts l’a importé (`switch/Some Game.nsp` devient `switch/Some Game/Some Game.nup`), par son propre dossier pour un jeu décompressé, ou par son nom.

</details>

## Asterwake

[Asterwake](https://github.com/Link-248/asterwake) fait tourner en natif des jeux Switch 2 et de plus en plus de jeux Switch. Il est de la même famille que Peanuts Native et lit les mêmes paquets `.nup`. Prépare d’abord le jeu dans Asterwake (**Add game**, puis **Prepare**), avec l’accès à tous les fichiers activé. Tandem ne voit pas quels jeux Asterwake a préparés : il ne choisit donc Asterwake tout seul que si aucune autre appli ne peut faire tourner le jeu ; pour les autres, choisis-le dans la liste des émulateurs du jeu.

- **Lancer un jeu.** Tandem passe à Asterwake le chemin du jeu : le `.nup` que Peanuts a tiré d’un dump (`switch/Some Game/Some Game.nup`) s’il existe, sinon le fichier ou le dossier du jeu lui-même. Un jeu qu’Asterwake a préparé se lance tout de suite. Sinon, Asterwake s’ouvre avec le jeu pour l’ajouter ou le préparer ; relance-le ensuite depuis Tandem.
- **Pas besoin de Shizuku**, et pas de badge **⚡ Natif** : le badge vient de la bibliothèque de Peanuts.
- **L’écran du bas.** Sur la Thor, Asterwake remplit lui-même l’écran du bas pendant le jeu (stats, jaquette du jeu, un compagnon ou du noir : **Settings › Display › Lower screen** dans Asterwake) : Tandem lui laisse donc cet écran (**Laisser à l’émulateur**). Sur les autres consoles, Asterwake ne touche pas à cet écran et Tandem affiche les visuels du jeu comme d’habitude. <kbd>Y</kbd> › **Modifier le jeu** › **Lancement** › **Écran du bas en jeu** le change jeu par jeu.
- **Les sauvegardes** restent dans Asterwake : elles ne suivent pas le jeu dans Eden Duo ni dans Peanuts.

## Une seule sauvegarde entre Eden Duo et Peanuts Native

Joue à un jeu dans une appli et continue dans l’autre.

Un jeu compilé par Peanuts Native garde sa propre sauvegarde, séparée de celle d’Eden Duo. Tandem synchronise les deux : juste avant que l’une des applis lance un jeu que l’autre a aussi, il copie la sauvegarde **la plus récente** par-dessus celle qui va servir. Joue une heure dans Eden Duo, lance le jeu dans Peanuts depuis Tandem, et tu reprends depuis la sauvegarde Eden Duo ; reviens dans Eden Duo et tu reprends depuis la sauvegarde native.

Les deux applis Peanuts gardent aussi chacune leur sauvegarde. Lancer un jeu dans l’une copie d’abord une sauvegarde plus récente depuis l’autre : passer un jeu de Peanuts Native à Peanuts Native+ ne fait jamais perdre de progression.

Quand il copie, Pip dit **Reprise depuis ta sauvegarde Eden Duo** ou **Reprise depuis ta sauvegarde native**. Quand les deux sauvegardes ont le même âge, rien n’est copié et Pip ne dit rien.

### Ce qu’il faut

- **Eden Duo** (pas Eden tout court) et l’appli Peanuts qui a compilé le jeu, installés tous les deux.
- **Shizuku, sur une console rootée.** Sans root, Pip dit « Impossible de transférer la sauvegarde : le root n’est pas disponible. Les deux sauvegardes sont intactes ».
- **Le jeu lancé depuis Tandem.** Un jeu lancé depuis le menu d’Eden Duo ou de Peanuts n’est pas synchronisé ; le prochain lancement depuis Tandem rattrape le retard.

> [!NOTE]
> Un jeu encore ouvert n’est jamais synchronisé (la vraie sauvegarde, c’est celle en mémoire) : ferme-le d’abord, sinon il est juste ramené tel quel.

<details>
<summary>Pourquoi il faut le root</summary>

Les deux sauvegardes sont dans les dossiers privés d’autres applis, et une sauvegarde doit garder son propriétaire et son étiquette SELinux, sinon le jeu la déclare endommagée : la copie se fait donc en root (`su`) via Shizuku.

</details>

### Sauvegardes de secours

Avant d’écraser une sauvegarde, Tandem la copie en entier, et garde les 20 copies les plus récentes par jeu et par appli. Tandem n’en restaure jamais une de lui-même : pour revenir en arrière, copie les fichiers d’une copie par-dessus la sauvegarde avec un gestionnaire de fichiers root, sans qu’aucune des deux applis ne tourne.

<details>
<summary>Où sont les copies</summary>

```text
ROMs/tandem/save-sync/backups/<title ID>/eden/<date-time>/       an Eden Duo save that was replaced
ROMs/tandem/save-sync/backups/<title ID>/peanuts/<date-time>/    a Peanuts save that was replaced
```

`<title ID>` est le title ID Switch du jeu, sur 16 caractères, et `<date-time>` ressemble à `20261116-213005`. Au-delà des 20 plus récentes, les anciennes copies sont supprimées.

</details>

### Animal Crossing: New Horizons

Animal Crossing garde le compte du propriétaire de l’île dans sa sauvegarde, et Eden Duo et Peanuts Native ont des comptes différents : une simple copie dirait que l’habitant n’est « associé à aucun compte utilisateur ». Tandem met le compte de l’autre appli dans la copie au passage.

<details>
<summary>Comment marche l’échange de compte</summary>

Tandem déchiffre la sauvegarde, échange le compte, corrige les sommes de contrôle de la sauvegarde et la rechiffre. Il ne le fait que pour les sauvegardes en version 3.0.x dont les sommes de contrôle sont bonnes et qui contiennent le compte exactement une fois ; sinon il ne copie rien, les deux sauvegardes restent intactes, et Pip explique pourquoi.

</details>

### Quand quelque chose se passe mal

Une copie ratée ne te laisse jamais avec une sauvegarde cassée.

Chaque morceau d’une sauvegarde est préparé avant que quoi que ce soit soit écrit : un refus ne change donc rien. La sauvegarde remplacée est d’abord copiée dans les [sauvegardes de secours](#backups), et la nouvelle est mise en place d’un bloc : la sauvegarde est soit l’ancienne, soit la nouvelle, jamais moitié l’une, moitié l’autre. Si une copie échoue, Pip dit « Impossible de transférer la sauvegarde : … » avec la raison, et les deux sauvegardes restent intactes.
