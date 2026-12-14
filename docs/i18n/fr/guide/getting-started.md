# Bien démarrer

Installe Tandem, montre-lui où sont tes jeux et passe les deux écrans d’autorisation du premier lancement. Quelques minutes, pas plus.

## Ce qu’il te faut

Quatre choses, dont seules les trois premières sont obligatoires.

- Une console portable Android sous **Android 11 ou plus récent**. Tandem est pensé pour les appareils à deux écrans comme l’AYN Thor, mais marche aussi très bien sur un seul.
- Tes jeux, dans n’importe quel dossier de l’appareil ou d’une carte SD (voir [plus bas](#put-your-games-in-place)).
- Les émulateurs que tu veux utiliser, installés et ouverts une fois. Ceux que Tandem connaît d’office sont listés dans [Systèmes et émulateurs](platforms.md#what-comes-built-in).
- En option : [Shizuku](https://shizuku.rikka.app/), si tu veux [reprendre](resume.md) tes jeux là où tu les as laissés.

> [!NOTE]
> Tandem ne fournit ni jeux, ni fichiers BIOS, ni émulateurs, et n’en télécharge jamais.

## Installer l’appli

- **GitHub Releases.** Télécharge le dernier `tandem-<version>.apk` depuis la [page des versions](https://github.com/ZahakJ/tandem/releases/latest) sur ta console et ouvre-le. Android demande une fois si ton navigateur ou ton gestionnaire de fichiers a le droit d’installer des applis : autorise-le.
- **Obtainium.** [Obtainium](https://obtainium.imranr.dev/) installe les applis directement depuis GitHub et les tient à jour. Touche **Ajouter une application**, colle `https://github.com/ZahakJ/tandem` et touche **Ajouter**. Il te prévient ensuite à chaque nouvelle version.

Chaque APK publié est signé avec la même clé : les mises à jour s’installent par-dessus l’ancienne version et gardent tes données.

### Mises à jour

Installé depuis GitHub Releases, Tandem se tient à jour tout seul, et **rien ne s’installe sans ton feu vert**.

Une fois par jour, quand Tandem est ouvert, il demande à GitHub le numéro de sa dernière version (rien d’autre ne part). Quand une plus récente est sortie :

- un message te prévient une fois (**Tandem 0.6.1 est sorti · ouvre Start pour le mettre à jour**), jamais par-dessus un jeu ;
- une ligne discrète, **Tandem 0.6.1 est sorti**, t’attend dans le panneau Start jusqu’à la mise à jour.

![Le panneau Start avec la ligne Tandem 0.6.1 est sorti, A pour mettre à jour.](../../site/assets/screenshots/guide/update-start-row.webp "Une nouvelle version dans le panneau Start")

Pour mettre à jour :

1. Appuie sur <kbd>A</kbd> sur cette ligne pour voir ce qui arrive : le passage de ta version à la nouvelle, la taille du téléchargement, la date de sortie et les notes de version. Si la version a des images, elles s’affichent à côté des notes : <kbd>L1</kbd> et <kbd>R1</kbd> (ou un glissement) les font défiler. <kbd>▲</kbd> <kbd>▼</kbd> font défiler les notes.
2. Choisis **Mettre à jour** (ou **Plus tard**).
3. Tandem télécharge l’APK, le vérifie et l’installe. Avec [Shizuku](resume.md) lancé, l’installation se fait d’un coup ; sinon Android te demande une fois d’autoriser les installations depuis Tandem, puis de confirmer.

Tandem redémarre sur la nouvelle version, avec tes données telles quelles.

![La fenêtre de mise à jour : Tandem 0.6.1 est sorti, ses notes de version, et les boutons Mettre à jour et Plus tard.](../../site/assets/screenshots/guide/update-popup.webp "Une nouvelle version, prête à installer")

**Vérifier à la main.** Dans **Paramètres › Jeu et système › Mises à jour**, <kbd>A</kbd> sur **Mises à jour** interroge GitHub tout de suite et te dit où on en est : *À jour*, *0.6.1 disponible* (<kbd>A</kbd> ouvre les notes et Mettre à jour), la progression du téléchargement, ou ce qui a coincé.

![Paramètres › Jeu et système › Mises à jour : Guide, Mises à jour (0.13.1 · À jour, sélectionné, avec son explication à côté), Nouveautés de la 0.13, Afficher les nouveautés, Vérifier automatiquement et Envoyer un rapport de bug.](../../site/assets/screenshots/guide/about-updates.webp "Les mises à jour dans les Paramètres")

<details>
<summary>Comment le téléchargement est vérifié, et couper la vérification automatique</summary>

Avant d’installer, Tandem compare l’APK au fichier `SHA256SUMS` de la version et à la clé de signature de Tandem : seule une version authentique passe.

Désactive **Paramètres › Jeu et système › Mises à jour › Vérifier automatiquement** et Tandem ne contacte plus jamais GitHub de lui-même : pas de message, pas de ligne dans le panneau Start, et il ne se met à jour que quand tu appuies sur <kbd>A</kbd> sur **Mises à jour**, puis sur **Mettre à jour**. Le mode privé saute aussi la vérification automatique.

Tu peux aussi mettre à jour à la main : télécharge le nouveau `tandem-<version>.apk` depuis la [page des versions](https://github.com/ZahakJ/tandem/releases/latest) et ouvre-le, ou laisse [Obtainium](https://obtainium.imranr.dev/) s’en charger. Les versions compilées sans le module de mise à jour n’en ont pas du tout.

</details>

### Les nouveautés après une mise à jour

La première fois que tu ouvres une nouvelle version (0.12, 0.13, 0.14…), Pip te montre ce qu’elle apporte : quelques diapos sur l’écran du haut, chacune avec la nouveauté en action sur des systèmes d’exemple et une ligne ou deux d’explication. L’écran du bas liste les diapos et met en avant celle qui est affichée.

- <kbd>◀</kbd> <kbd>▶</kbd>, <kbd>L1</kbd> <kbd>R1</kbd> ou un glissement font avancer et reculer (en arabe, <kbd>◀</kbd> passe à la diapo suivante) ; <kbd>A</kbd> fait **Suivant**, puis **À toi de jouer !** sur la dernière ; <kbd>B</kbd> ferme. Touche un point ou un nom sur l’écran du bas pour y sauter directement.
- Ça s’affiche une fois par version. Une mise à jour corrective (0.9.1, 0.9.2) ne montre rien ; si tu sautes des versions, tu ne vois que celle que tu as maintenant. Une nouvelle installation n’en montre pas (la bienvenue te fait déjà visiter).
- **Paramètres › Jeu et système › Mises à jour › Nouveautés de la …** (ta version) les remontre quand tu veux, et **Afficher les nouveautés** (juste à côté) coupe l’affichage automatique.
- Avec **Réduire les animations** activé, les diapos se succèdent en fondu et les images restent immobiles.

## Ranger tes jeux

Tes jeux peuvent rester où ils sont. Tu indiques le dossier à Tandem pendant la configuration, et il peut porter n’importe quel nom et être organisé comme tu veux.

L’organisation classique, c’est un dossier par système, et Tandem est arrangeant sur les noms (`n3ds`, `3DS`, `Nintendo 3DS` et `3DS ROMs` marchent tous) :

```text
Games/
├─ 3DS/           Nintendo 3DS
├─ nds/           Nintendo DS
├─ Switch/        Nintendo Switch
├─ GBA/           Game Boy Advance
└─ PlayStation 2/
```

D’autres organisations marchent aussi :

- **Le dossier d’un seul système** (`Games/3DS`), tout seul.
- **Tout mélangé dans un seul dossier.** Un fichier qu’un seul système lit (`.3ds`, `.nsp`, `.gba`, `.sfc`…) est trouvé où qu’il soit. Les images disque et les archives (`.iso`, `.chd`, `.zip`…) ont besoin d’un dossier au nom de leur système.
- **Des sous-dossiers** dans un dossier de système (par exemple `3DS/RPG/`) apparaissent dans Tandem comme des dossiers, jusqu’à trois niveaux de profondeur.

La liste complète des noms et des types de fichiers par système est dans [Systèmes et émulateurs](platforms.md#what-comes-built-in).

> [!TIP]
> Des jeux à plusieurs endroits, ou sur une carte SD ? Ajoute chaque dossier dans **Paramètres › Bibliothèque et visuels › Dossiers de jeux**. Leurs jeux rejoignent les mêmes systèmes. Voir [Ton propre dossier de jeux](library.md#your-own-games-folder).

<details>
<summary>Le dossier ROMs, et ce qui n’est jamais pris pour un jeu</summary>

`ROMs`, à la racine du stockage interne (`/storage/emulated/0/ROMs`), est le dossier de Tandem, où il range ses données. Il y cherche toujours des jeux aussi, mais seulement avec un dossier par système (`ROMs/3ds`, `ROMs/switch`… ; les fichiers posés directement dans `ROMs` ne sont pas des jeux). Si tu utilises déjà ES-DE ou Cocoon, tes jeux y sont sûrement déjà.

Les dossiers de mises à jour, DLC, patchs ou mods ne sont jamais pris pour des jeux.

</details>

Les visuels sont facultatifs. Si tu as déjà scrapé avec un autre frontend, ils sont très probablement dans `ROMs/downloaded_media/`, et Tandem les utilise tels quels ; si tu viens de Cocoon, la première analyse récupère aussi les visuels vers lesquels pointent ses gamelists. [Ta bibliothèque](library.md#artwork) explique quels dossiers il lit, et [Récupérer des visuels](#get-artwork), plus bas, va chercher le reste.

## Premier lancement

Pip t’accueille avec deux étapes. Les deux sont à faire une seule fois, Tandem s’en souvient.

1. **Lire tes jeux.** Appuie sur <kbd>A</kbd> pour ouvrir l’écran Android **Accès à tous les fichiers**, active Tandem et appuie sur <kbd>B</kbd> pour revenir. Tandem peut alors lire tes jeux et leurs visuels rapidement.
2. **Choisis ton dossier de jeux.** Appuie sur <kbd>A</kbd> : le sélecteur de dossiers d’Android s’ouvre (sur `ROMs`, si tu en as un). Va dans le dossier où sont tes jeux, touche **Utiliser ce dossier**, puis **Autoriser**. Certains émulateurs (dont Eden, Cemu et melonDS) n’ouvrent que les jeux qu’on leur partage de cette façon, pas par chemin de fichier.

Si Shizuku est installé et lancé, une troisième étape, facultative, apparaît : **Reprendre les jeux**. Appuie sur <kbd>A</kbd> et autorise Tandem dans la fenêtre de Shizuku. Tu peux aussi le faire plus tard ; voir [Reprendre et Shizuku](resume.md).

Ensuite, Tandem analyse tes dossiers. La première fois, il cherche aussi les gamelists ES-DE et les sauvegardes Cocoon, et récupère ce qu’il trouve : titres, descriptions, genres, favoris, temps de jeu et chemins des visuels. Un message de Pip te dit combien de jeux il a mis à jour. [Importer](importing.md) donne tous les détails.

### La bienvenue

Après la première analyse, Pip te guide à travers quelques choix. Chaque étape peut être passée : <kbd>A</kbd> choisit, <kbd>B</kbd> revient d’une étape (sur la première, **Tout passer**). Elle ne s’affiche qu’une fois, et tout ce qu’elle propose se retrouve ensuite dans les Paramètres.

1. **Quelle langue préfères-tu ?** English, العربية, 日本語, 简体中文, Français, Español ou Português (Brasil), chaque carte te saluant dans sa propre écriture. English est sélectionné au départ. En choisir une change les deux écrans d’un coup, donc la suite de la bienvenue est dans cette langue ; **Paramètres › Apparence › Langue** la change plus tard (et propose aussi Langue du système).
2. **Quel accueil te ressemble ?** Quatre looks de départ, dessinés en direct :
   - **Rayons douillets** : des rangées de jeux récents, de systèmes et de collections.
   - **Orbite** : les systèmes sur une orbite d’icônes rondes.
   - **Façon grille d’icônes** : une grille d’icônes serrée comme sur 3DS (en premier quand des fichiers Cocoon sont trouvés).
   - **Minimal** : une liste compacte, sans musique.

   **Paramètres › Accueil et disposition** propose les huit dispositions quand tu veux, et **Start › Disposition** les essaie en direct sur ton propre accueil.
3. **J’ai trouvé tes affaires Cocoon** (seulement si des fichiers Cocoon sont sur l’appareil) : **Récupérer ma config Cocoon** copie ton accueil, ton dock et ton thème Cocoon depuis sa sauvegarde la plus récente, ou **Enfiler** son pack de thème.
4. **Visuels et infos** : les sources de visuels, celles sans compte en premier. **Télécharger LaunchBox (105 Mo, Wi-Fi)** télécharge l’index de LaunchBox pour avoir des visuels sans compte ; <kbd>A</kbd> sur une source montre comment la configurer. Tu peux passer sans souci : voir [Récupérer des visuels](#get-artwork).
5. **Reprends pile là où tu en étais** : autorise Tandem dans Shizuku pour la [reprise](resume.md), ou **Passer pour l’instant**.
6. **Faire de Tandem ton écran d’accueil ?** <kbd>Home</kbd> te ramène alors toujours à Tandem. Android te demande de confirmer.
7. **C’est prêt. À toi de jouer !** Les quatre boutons à connaître : <kbd>Y</kbd> les options, <kbd>X</kbd> la recherche (ou inverser les écrans sur l’accueil), <kbd>Start</kbd> le panneau Start (maintiens-le pour les réglages rapides), <kbd>Select</kbd> Surprends-moi (maintiens-le pour le sélecteur de jeux).

![L’étape de l’accueil dans la bienvenue : Quel accueil te ressemble ?, avec quatre accueils dessinés côte à côte.](../../site/assets/screenshots/guide/welcome-home.webp "La bienvenue : choisir un accueil")
![L’étape Visuels et infos de la bienvenue : six vignettes de sources, LaunchBox et libretro prêtes sans compte, les autres demandant une clé ou désactivées, et Suivant.](../../site/assets/screenshots/guide/welcome-art.webp "La bienvenue : les sources de visuels")

## Récupérer des visuels

Tu peux obtenir la plupart des jaquettes, logos et descriptions sans aucun compte.

> [!TIP]
> **Des visuels sans compte :**
>
> 1. **Paramètres › Bibliothèque et visuels › Configurer les sources › LaunchBox › Télécharger** (un téléchargement unique de l’index de LaunchBox, environ 105 Mo).
> 2. **Paramètres › Bibliothèque et visuels › Scraper la bibliothèque › Lancer le scraping**.
>
> C’est ce qui se rapproche le plus du scraper sans configuration de Cocoon : pas de compte, pas de clé, et les jeux sont recherchés directement sur la console.

Ça donne à la plupart des systèmes jaquettes, logos, bannières, captures et descriptions. Pour aller plus loin, des clés gratuites à ton nom pour SteamGridDB (idéal pour le PC et la Switch), IGDB et ScreenScraper sont en option, tout comme iiDB avec un compte iiSU (c’est lui qui fournit aussi les sons d’**Extraits sonores**). [Visuels et scraping](scraping.md) détaille chaque étape, avec un exemple complet et quoi faire quand un scraping ne trouve rien.

<details>
<summary>Pourquoi Tandem ne peut pas fournir de clés intégrées</summary>

Chaque service confie ses clés à une personne, avec des conditions qui interdisent de les publier, et tout ce qui est intégré à une appli open source peut être lu par n’importe qui.

</details>

## Trouver ses repères

Petit tour des deux écrans et des boutons dont tu te serviras le plus.

L’écran du haut, c’est ta bibliothèque. L’allure de l’accueil dépend de la disposition choisie (voir [Dispositions de l’accueil](themes.md#home-layouts)) ; l’accueil Rayons a jusqu’à trois rangées :

- **Continuer à jouer**, les jeux auxquels tu as joué le plus récemment (un jeu encore lancé passe en premier).
- **Systèmes**, une carte par système qui a au moins un jeu.
- **Collections** : [Cette semaine](library.md#this-week) d’abord, puis En cours, À jouer, Terminés, Favoris, Les plus joués, Ajoutés récemment, Jamais joués et Genres. Une collection apparaît dès qu’elle contient quelque chose.

![L’écran du haut : l’accueil de Tandem en grille d’icônes des systèmes, la Nintendo 3DS sélectionnée, les boutons ronds de la barre système au milieu en haut et un dock d’applis en bas.](../../site/assets/screenshots/home-top.webp "Écran du haut : l’accueil, ici en disposition grille d’icônes")
![L’écran du bas au même moment : une grande icône Nintendo 3DS avec son nombre de jeux et son temps de jeu.](../../site/assets/screenshots/home-bottom-system.webp "Écran du bas : les infos de ce qui est sélectionné")

L’écran du bas affiche les infos de ce qui est sélectionné. L’essentiel :

| Bouton | Ce qu’il fait |
| --- | --- |
| Croix directionnelle ou stick gauche | Déplacer le curseur |
| <kbd>A</kbd> | Ouvrir, ou lancer le jeu sélectionné |
| <kbd>B</kbd> | Revenir en arrière |
| <kbd>Y</kbd> | Le menu du jeu sélectionné |
| <kbd>X</kbd> | Rechercher |
| <kbd>Start</kbd> | Le panneau Start, où se trouvent les Paramètres |

La [référence des commandes](controls.md) liste tous les boutons.

En haut de la plupart des écrans court la **barre du haut** : où tu es, une pastille **✦ Scraping** pendant un scraping, **● 2 ouverts** quand des jeux tournent (le [sélecteur de jeux](controls.md#the-game-switcher)), la pastille de vue des jeux dans un système (plus **★ Stats** et **◐ Réglages** si tu les actives), la batterie et l’heure. Appuie sur <kbd>▲</kbd> pour l’atteindre et sur <kbd>▼</kbd> pour revenir à la page. (La grille d’icônes n’a pas de barre du haut : elle laisse tout l’écran à ses icônes.) Sur l’accueil, la **barre système** se place au milieu de la barre du haut, ou du bandeau de titre de la grille d’icônes : des boutons ronds pour la Place, les Stats, les Trophées, le Journal, la Galerie et les Prochains jeux, avec l’aperçu de celui en surbrillance sur l’autre écran (voir [La barre du haut](controls.md#the-top-bar)).

![Le menu Y sur The Legend of Zelda: The Wind Waker HD : Jouer, Ajouter aux favoris, Statut, Ajouter aux prochains jeux, Notes, Modifier le jeu et Options d’affichage.](../../site/assets/screenshots/guide/game-menu.webp "Y sur un jeu")

Pour jouer, sélectionne un jeu et appuie sur <kbd>A</kbd>. Tandem le lance dans l’émulateur du système. Quand tu reviens dans Tandem (avec <kbd>Home</kbd>, ou en quittant l’émulateur), tu retrouves ta bibliothèque exactement là où tu l’avais laissée.

## Et ensuite ?

- Sur AYN Thor ? [Installer Tandem sur l’AYN Thor](ayn-thor.md) regorge d’astuces propres à la console.
- Ce que fait chaque réglage, avec sa valeur par défaut : [Tous les paramètres](settings.md).
- Des visuels pour tes jeux : [Visuels et scraping](scraping.md).
- Ajouter un système ou un autre émulateur : [Systèmes et émulateurs](platforms.md).
- Les jeux Switch dans Eden Duo et Peanuts Native, avec une seule sauvegarde : [Jeux Switch](switch.md).
- Retrouver tes jeux là où tu les as laissés : [Reprendre et Shizuku](resume.md).
- Créer ton personnage et rencontrer d’autres Tandem en les croisant : [Bump et la Place](plaza.md).
- Quelque chose ne marche pas : [FAQ et dépannage](faq.md).
