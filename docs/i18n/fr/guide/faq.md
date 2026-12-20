# FAQ et dépannage

Les réponses aux questions fréquentes, et quoi vérifier quand quelque chose ne marche pas. Si ton problème n’est pas ici, pose ta question dans les [Discussions](https://github.com/ZahakJ/tandem/discussions) ou ouvre une [issue](https://github.com/ZahakJ/tandem/issues/new/choose), et Pip ira jeter un œil.

## Questions

### Tandem est-il fourni avec des jeux, des BIOS ou des émulateurs ?

Non. Tandem affiche les jeux que tu as déjà et les lance dans des émulateurs que tu installes toi-même. Il ne télécharge jamais de jeux ni de fichiers système ; les seules choses qu’il récupère, ce sont les visuels et les infos quand tu scrapes, et ta progression RetroAchievements si tu te connectes.

### Sur quels appareils marche-t-il ?

Sur n’importe quel appareil sous Android 11 ou plus récent. Tandem est pensé pour les deux écrans de l’AYN Thor et se sert d’un second écran sur tout appareil qui en a un. Sur un seul écran, tout marche pareil, sans le panneau d’infos.

### C’est gratuit ? Ça le restera ?

Oui. Tandem est un logiciel libre sous GNU GPL, version 3 ou ultérieure. Pas de pubs, pas de version payante, pas de compte, et la licence garantit que toute version publiée par quelqu’un d’autre reste libre elle aussi.

### Je peux garder mes jeux sur une carte SD, ou dans mon propre dossier ?

Oui. Tes jeux n’ont pas besoin d’être dans `ROMs` : choisis n’importe quel dossier, sur l’appareil ou une carte SD, dans **Paramètres › Bibliothèque et visuels › Dossiers de jeux › Choisir ton dossier de jeux…**, et ajoutes-en autant que tu veux. Voir [Ton propre dossier de jeux](library.md#your-own-games-folder).

### Je peux m’en servir comme écran d’accueil ?

Oui. **Paramètres › Jeu et système › Tandem comme écran d’accueil** demande à Android de faire de Tandem ton appli d’écran d’accueil. Le bouton <kbd>Home</kbd> te ramène alors dans Tandem (sur la carte Reprendre si un jeu tourne encore), et tes applis Android sont dans le tiroir d’applis et le dock. Voir [Commandes](controls.md#the-home-button).

### Je peux continuer à utiliser ES-DE ou Cocoon ?

Oui. Tandem ne touche pas à leurs fichiers, et il lit les mêmes dossiers et les mêmes visuels. Tu peux passer de l’un à l’autre librement. Voir [Importer](importing.md) pour récupérer leurs données.

### Tandem gère-t-il les applis Android et les jeux PC ?

Oui. Tes jeux Android installés apparaissent comme un système à part entière, toutes les autres applis sont dans le tiroir d’applis, et tu peux épingler des applis au dock. Les jeux PS Vita (Vita3K) et Windows (GameNative, DroidDeck, Winlator) sont dans [`platforms.json`](platforms.md) comme n’importe quel autre système ; les jeux PC sont de petits fichiers raccourcis, voir [Jeux Windows et Steam](library.md#windows-and-steam-games), sauf les jeux installés dans DroidDeck ou GameNative, qui apparaissent tout seuls ([Jeux installés dans DroidDeck et GameNative](library.md#games-installed-in-droiddeck-and-gamenative)). Pour jouer à des jeux streamés depuis ton propre PC, voir [Streamer depuis un PC à la maison](streaming.md).

### J’ai sauté les sources de visuels au premier lancement. Comment les configurer plus tard et récupérer des visuels ?

Rien n’est perdu en sautant cette étape : tout ce que propose la bienvenue se retrouve dans les Paramètres. Le chemin sans compte, ce sont les étapes 1, 2 et 8 ; le reste, ce sont des bonus facultatifs.

1. **Paramètres › Bibliothèque et visuels › Configurer les sources** (<kbd>Start</kbd> › **Paramètres**). La fenêtre **Configuration des visuels et infos** liste les sources dans l’ordre où elles sont interrogées, chacune avec son état.
2. **LaunchBox (sans compte) :** <kbd>A</kbd> sur **LaunchBox**, puis **Télécharger (105 Mo)** et **Télécharger**. Attends « LaunchBox est prêt ». Ce seul téléchargement suffit au chemin sans compte ; les miniatures libretro sont toujours prêtes, elles aussi.
3. **SteamGridDB (facultatif, clé gratuite, idéal pour le PC et la Switch) :** <kbd>A</kbd> sur **SteamGridDB**, puis **Obtenir une clé** : le navigateur ouvre sa page d’API. Copie la clé, reviens, et appuie sur **Utiliser la clé copiée**.
4. **ScreenScraper (facultatif) :** il lui faut ton propre **ID développeur et mot de passe** (demande un accès API sur le forum de screenscraper.fr), à saisir sur sa carte ; **Ton identifiant** et **Ton mot de passe** sont facultatifs et te donnent ton propre quota quotidien, plus gros.
5. **IGDB (facultatif) :** le **Client ID** et le **Client secret** d’une application Twitch gratuite (dev.twitch.tv/console/apps). **HowLongToBeat** ne demande pas de clé, mais reste désactivé tant que tu n’appuies pas sur **Activer** sur sa carte.
6. **iiDB (facultatif) :** il faut un compte iiSU. <kbd>A</kbd> sur **iiDB**, puis **Obtenir une clé** : connecte-toi à iiSU, copie la clé iiDB de ton profil et colle-la dans **Clé API**. C’est aussi lui qui fournit les sons de **Paramètres › Son et musique › Extraits sonores**.
7. Chaque clé est testée dès que tu l’enregistres (**Tester** la relance) : ✓ veut dire qu’elle marche, ✗ dit pourquoi.
8. Récupère les visuels : **Paramètres › Bibliothèque et visuels › Scraper la bibliothèque › Lancer le scraping** pour tout, ou <kbd>Y</kbd> sur un système › **Scraper ces jeux**, ou <kbd>Y</kbd> sur un jeu › **Modifier le jeu** › **Trouver des visuels** pour un seul.

[Visuels et scraping](scraping.md) propose un exemple complet et toutes les options. Si un scraping ne trouve rien, voir [Un scraping ne trouve aucun visuel](#a-scrape-gets-no-art) plus bas.

### Pourquoi Tandem n’est-il pas fourni avec des clés pour ScreenScraper, SteamGridDB, IGDB ou iiDB ?

Ces services donnent des clés à une personne ou à un projet, avec des conditions qui interdisent de les publier, et tout ce qui est intégré à une appli open source peut être lu par n’importe qui. Une clé partagée partagerait aussi un seul quota entre tous les utilisateurs, et finirait révoquée. Chacun utilise donc sa propre clé. LaunchBox et les miniatures libretro n’en demandent aucune, et à eux deux couvrent la plupart des systèmes.

### Je viens de Cocoon. Je perds mes visuels ?

Non. Tandem lit les mêmes visuels dans `ROMs/downloaded_media`, et la première analyse récupère ce que pointent les gamelists de ta sauvegarde Cocoon la plus récente : titres, descriptions, favoris, temps de jeu et visuels. **Paramètres › Jeu et système › Tes données › Importer ma config Cocoon** récupère aussi ta grille d’accueil, tes dossiers et ton thème. Voir [Importer](importing.md). Pour les jeux qui n’avaient pas de visuels dans Cocoon, LaunchBox (plus haut) est ce qui se rapproche le plus du scraper sans configuration de Cocoon.

### Où est tel paramètre ?

<kbd>X</kbd> dans les Paramètres cherche dans toutes les lignes, par nom ou par ce qu’elles font. [Tous les paramètres](settings.md) les liste tous, page par page, avec leurs valeurs par défaut.

### Est-ce que j’ai besoin de Shizuku ?

Non. Sans lui, Tandem marche parfaitement comme frontend ; les jeux redémarrent simplement de zéro à chaque fois. Shizuku ajoute la reprise, la fermeture des jeux, les captures d’écran depuis l’écran du bas, le Deck, les profils de performance, Peanuts Native et plus encore : la liste complète est dans [À quoi sert Shizuku](resume.md#what-shizuku-is-used-for).

### Comment mettre à jour Tandem, ou couper les notifications de mise à jour ?

Installé depuis GitHub Releases, Tandem vérifie une fois par jour et te prévient quand une nouvelle version sort : un message une seule fois, et une ligne **Tandem 0.6.1 est sorti** dans le panneau Start. Appuie sur <kbd>A</kbd> dessus, puis sur **Mettre à jour** ; rien ne s’installe avant ça. <kbd>A</kbd> sur **Paramètres › Jeu et système › Mises à jour › Mises à jour** vérifie tout de suite.

Pour arrêter la vérification quotidienne, son message et la ligne du panneau Start, désactive **Paramètres › Jeu et système › Mises à jour › Vérifier automatiquement**. Tu fais alors la mise à jour à la main quand tu veux : <kbd>A</kbd> sur **Mises à jour**, puis **Mettre à jour**, ou télécharge l’APK depuis la [page des versions](https://github.com/ZahakJ/tandem/releases/latest). Voir [Mises à jour](getting-started.md#software-updates).

### Dans quelle appli se lance un jeu Switch ?

Eden Duo (ou Eden), sauf si Peanuts Native l’a compilé : il tourne alors en natif, avec un badge **⚡ Natif**. Avec Eden Duo et Peanuts Native installés tous les deux, la sauvegarde la plus récente suit le jeu de l’un à l’autre. Voir [Jeux Switch](switch.md).

### Tandem consomme-t-il de la batterie quand il reste sur l’écran d’accueil ?

Très peu. Pendant que tu t’en sers, tout bouge comme prévu. Dix secondes après ton dernier appui, mouvement de stick ou toucher, les visuels qui dérivent, les lueurs et Pip se calment, et au bout d’une demi-minute Tandem se pose : chaque animation se fige là où elle en est, les vidéos et les icônes animées se mettent en pause, et seule l’horloge change, une fois par minute. Posé comme ça, Tandem utilise environ 1 % du CPU de l’AYN Thor. L’appui suivant ramène tout d’un coup. Derrière un jeu, écran éteint ou sous l’économiseur d’écran, Tandem ne dessine rien et sa musique s’arrête. La foule de la Place continue de flâner trois minutes avant de se reposer elle aussi.

### Tandem est-il affilié à AYN ?

Non. Tandem est un projet communautaire indépendant. Il n’est affilié ni à AYN ni à aucun projet d’émulateur, et les noms de produits appartiennent à leurs propriétaires.

## Dépannage

### Tandem affiche sans arrêt l’écran de configuration

Les deux étapes de configuration doivent être faites :

- **L’accès à tous les fichiers** doit être activé pour Tandem dans les paramètres d’Android (**Paramètres › Applications › Accès spécifiques des applications › Accès à tous les fichiers** sur la plupart des appareils).
- **Un dossier de jeux** doit être choisi dans le sélecteur de dossiers, avec **Utiliser ce dossier** : le dossier où sont tes jeux, ou `ROMs`. Choisir un dossier à l’intérieur de `ROMs` est refusé, puisque `ROMs` est toujours lu ; choisis `ROMs` lui-même.

### Un système ou un jeu manque à l’appel

Passe ces points dans l’ordre ; les premiers règlent la plupart des cas.

- **Le dossier est-il ajouté ?** **Paramètres › Bibliothèque et visuels › Dossiers de jeux** liste tous les dossiers que Tandem lit ; **Choisir ton dossier de jeux…** en ajoute un.
- **Vérifie le nom du dossier :** il doit nommer le système, par exemple `n3ds`, `3DS` ou `Nintendo 3DS`. Les noms que Tandem connaît sont dans [Systèmes et émulateurs](platforms.md#what-comes-built-in). Les fichiers qu’un seul système lit (`.3ds`, `.nsp`, `.gba`…) sont trouvés dans n’importe quel dossier, mais les images disque et les archives (`.iso`, `.chd`, `.zip`…) ont besoin d’un dossier au nom de leur système.
- **Vérifie l’extension du fichier** dans la liste du système.
- **Le jeu est-il masqué ?** Active **Paramètres › Jeu et système › Confidentialité et masqués › Afficher les jeux masqués**, ou regarde dans <kbd>Start</kbd> › **Masqués**.
- **Les jeux sont-ils sur une carte SD ?** Ajoute le dossier de jeux de la carte dans **Paramètres › Bibliothèque et visuels › Dossiers de jeux**. Voir [Ton propre dossier de jeux](library.md#your-own-games-folder).
- **As-tu ajouté les fichiers pendant que Tandem était ouvert ?** Ils devraient apparaître tout seuls en quelques secondes tant que Tandem est à l’écran (**Surveiller les dossiers de jeux**) ; sinon, **Paramètres › Bibliothèque et visuels › Réanalyser les jeux**.

<details>
<summary>Toujours pas là ? Les causes plus rares</summary>

- À plus de trois dossiers de profondeur ? Tandem s’arrête à trois niveaux sous le dossier du système.
- Des fichiers de jeu en vrac directement dans `ROMs`, ou dans un dossier de `ROMs` qui ne porte pas le nom d’un système ? `ROMs` garde l’organisation un dossier par système : déplace-les dans le dossier du système, ou ajoute leur dossier dans **Dossiers de jeux**.
- Dans un dossier nommé `Updates`, `DLC`, `Patches` ou `Mods`, par exemple ? Ceux-là ne sont jamais pris pour des jeux (en dehors du dossier propre d’un système).
- Le système entier est-il désactivé ? **Paramètres › Bibliothèque et visuels › Systèmes et émulateurs** le liste sous **Désactivés** ; <kbd>A</kbd> dessus › **Afficher dans la bibliothèque**.

</details>

### Appuyer sur A ne fait rien, ou dit que l’émulateur n’est pas installé

- Vérifie que l’émulateur est installé, et ouvre-le une fois tout seul pour qu’il termine sa configuration de premier lancement.
- Si tu utilises une autre variante de l’émulateur (un fork, ou une version avec un autre nom de paquet), l’entrée intégrée de Tandem ne la trouvera pas. Modifie le `component` dans ton propre [`platforms.json`](platforms.md#using-your-own-platformsjson).

### L’émulateur s’ouvre mais ne charge pas le jeu

- Les émulateurs qui reçoivent un fichier partagé ont besoin que le dossier du jeu ait été choisi : pendant la configuration, ou dans **Paramètres › Bibliothèque et visuels › Dossiers de jeux**. Les jeux dans `ROMs` ont besoin que `ROMs` lui-même soit choisi ; le choisir à nouveau à cet endroit renouvelle le lien.
- Pour RetroArch, vérifie que le core indiqué dans `platforms.json` est installé (**RetroArch › Online Updater › Core Downloader**) et que le chemin `CONFIGFILE` existe.
- Certains émulateurs ont besoin de leur propre configuration avant de charger un jeu : les fichiers système pour Azahar, les clés et le firmware pour Eden, les chemins de jeux pour Cemu.

### Les jeux repartent toujours du début

C’est le comportement normal sans [Shizuku](resume.md). Si Shizuku est configuré, voir [le dépannage de la reprise](resume.md#troubleshooting).

### Aucun visuel ne s’affiche

- Pas encore de visuels ? Laisse Tandem les récupérer, sans compte : **Paramètres › Bibliothèque et visuels › Configurer les sources › LaunchBox › Télécharger**, puis **Scraper la bibliothèque**. Voir [Récupérer des visuels](getting-started.md#get-artwork).
- Les visuels doivent être dans `ROMs/downloaded_media/<system>/<kind>/`, avec le même nom que le fichier du jeu. [Ta bibliothèque](library.md#artwork) liste les noms de dossiers.
- Si les visuels viennent d’un import, les chemins de la gamelist doivent pointer vers des fichiers qui existent sur cet appareil.

### Un scraping ne trouve aucun visuel

- **Le mode privé est activé.** Il garde Tandem hors ligne : Pip dit « Le mode privé garde Tandem hors ligne : pas de scraping ni de recherche de visuels ». Désactive-le (**Paramètres › Jeu et système › Confidentialité et masqués › Mode privé**, avec ton code PIN), scrape, puis réactive-le.
- **Aucune source ne peut répondre.** Une source sans sa clé est ignorée, et libretro n’a rien pour les jeux Switch, Wii U ou PC. Télécharge l’index de LaunchBox (**Configurer les sources › LaunchBox › Télécharger**), ou ajoute une clé SteamGridDB.
- **L’index de LaunchBox n’est pas téléchargé,** ou a été sauté avec **Passer LaunchBox** : le scraping note « LaunchBox a besoin de sa base ». Télécharge-le, puis relance le scraping. Un système ajouté plus tard demande **Retélécharger**.
- **Le quota de ScreenScraper est épuisé** pour la journée : le scraping le dit et continue avec les autres sources.
- **Il ne manquait rien.** Avec **Compléter ce qui manque**, les jeux qui ont déjà leurs visuels et leurs infos sont ignorés. Utilise **Tout refaire**, ou <kbd>Y</kbd> › **Modifier le jeu** › **Trouver des visuels**.
- **Le jeu est masqué.** Les jeux masqués ne sont jamais envoyés nulle part.
- **Aucune source ne connaissait le jeu.** **Ratés**, à la fin du scraping, les liste ; corrige le nom dans <kbd>Y</kbd> › **Modifier le jeu** › **Infos**, ou utilise une image à toi : <kbd>Y</kbd> › **Modifier le jeu** › <kbd>A</kbd> sur la vignette de la jaquette › **Choisir une image**.

La liste complète des messages est dans [Quand un scraping ne trouve rien](scraping.md#when-a-scrape-finds-nothing).

### La sauvegarde Switch n’a pas suivi entre Eden Duo et Peanuts Native

La synchro des sauvegardes a besoin de tout ça :

- Eden Duo (pas Eden tout court),
- le jeu compilé dans Peanuts Native,
- Shizuku qui tourne sur une console rootée,
- et le jeu lancé depuis Tandem alors qu’il n’est pas déjà ouvert.

Quand la copie se fait, Pip dit « Reprise depuis ta sauvegarde … » ; quand elle ne peut pas se faire, il dit pourquoi, et les deux sauvegardes restent telles quelles. Les sauvegardes remplacées sont gardées dans `ROMs/tandem/save-sync/backups/`. Voir [Jeux Switch](switch.md#one-save-across-eden-duo-and-peanuts-native).

### Créer la version native n’apparaît pas pour un jeu Switch

L’option n’apparaît que si Peanuts Native est installé, si Shizuku tourne avec Tandem autorisé, et si Peanuts a un profil pour ce jeu et cette version. Un jeu déjà compilé affiche plutôt le badge **⚡ Natif**. Voir [Jeux Switch](switch.md#peanuts-native).

### L’écran du bas est vide ou affiche autre chose

Quitte Tandem avec <kbd>Home</kbd> et reviens ; il reprend le second écran chaque fois qu’il repasse au premier plan. Sur la Thor, vérifie que l’écran du bas est bien allumé. Voir [L’écran du bas](ayn-thor.md#the-bottom-screen).

### Un jeu s’est fermé tout seul pendant que je jouais

Les jeux gourmands (les jeux Switch surtout) peuvent laisser Android à court de mémoire : il ferme alors des applis en arrière-plan, Tandem compris, puis les relance. Avant la 0.13, Tandem pouvait revenir sur l’écran du haut et pousser le jeu derrière lui, et Android fermait alors le jeu aussi. Désormais, Tandem laisse le jeu au premier plan quand il redémarre. Un émulateur peut aussi empêcher complètement la fermeture de Tandem en liant son service **GameKeepAlive** pendant une partie (c’est le cas de Peanuts Native+ ; développeurs, voir [ARCHITECTURE.md](../../../ARCHITECTURE.md)). Si un jeu se ferme encore, libère d’abord de la mémoire : **Système › Mémoire** montre ce qui tourne d’autre.

### Mon temps de jeu a l’air faux

Les sessions de moins de dix secondes ne comptent pas (le jeu devient quand même ton dernier joué), et une session compte pour six heures au maximum. Le temps de jeu n’est enregistré que pour les jeux lancés depuis Tandem. Pour remettre à zéro l’historique d’un jeu, <kbd>Y</kbd> › **Modifier le jeu** › **Effacer** › **Effacer l’historique de jeu**.

### Signaler un bug

Juste après le problème, choisis **Paramètres › Jeu et système › Mises à jour › Envoyer un rapport de bug**. Tandem crée un zip avec sa version, ton appareil et ta version d’Android, les paramètres qui comptent et son propre journal, sans les clés de compte, mots de passe, adresses e-mail et IP, noms des jeux ni noms de tes dossiers et fichiers. Il reste dans le stockage privé de Tandem, qu’aucune autre appli ne peut lire, et rien n’est envoyé : partage-le depuis la fenêtre.

Ouvre ensuite un [rapport de bug](https://github.com/ZahakJ/tandem/issues/new?template=bug_report.yml), joins le zip, et indique quel émulateur était en jeu et les étapes qui mènent au problème. (Avec un ordinateur, `adb logcat -s Tandem` pendant que ça se produit marche aussi.)
