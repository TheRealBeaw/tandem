# Confidentialité et scraping

Ta bibliothèque et ton historique de jeu restent sur ta console. Tandem n’a ni statistiques d’usage, ni télémétrie, ni pubs, ni compte à lui, et ne va en ligne que pour les fonctions que tu lances toi-même : scraper des visuels et des infos, les succès RetroAchievements ou Steam si tu te connectes, le statut Discord si tu le relies, et la galerie de looks quand tu l’ouvres. Les deux exceptions sont une vérification quotidienne des nouvelles versions de Tandem et les visuels des raccourcis Steam, détaillées plus bas. [Bump](#bump), si tu l’actives, échange une petite carte avec les Tandem à portée de Bluetooth et ne va jamais en ligne.

## Quand Tandem utilise le réseau

Voici chaque moment où Tandem parle à Internet. Presque tous partent d’une action de ta part ; les deux derniers (marqués comme exceptions) sont les seuls qui se produisent tout seuls.

- **Le scraping** : **Paramètres › Bibliothèque et visuels › Scraper la bibliothèque**, <kbd>Y</kbd> › **Scraper ces jeux** sur un système, ou **Trouver des visuels** dans l’écran de modification d’un jeu (<kbd>Y</kbd> › **Modifier le jeu**). Un scraping que tu lances continue en arrière-plan, avec sa progression sur l’écran du bas, jusqu’à ce qu’il se termine ou que tu l’arrêtes.
- **Choisir parmi les résultats** dans l’écran de modification d’un jeu, qui demande à tes sources des images de ce seul jeu.
- **Récupérer les visuels des systèmes** (**Paramètres › Apparence › Icônes des systèmes**, l’écran **Scraper la bibliothèque**, ou **Modifier › Allure › Visuels** sur un système), qui récupère des photos, des logos et des fonds de tes systèmes eux-mêmes, jamais rien sur tes jeux. Voir [Visuels des systèmes](scraping.md#system-art).
- **Tester** sur la carte d’une source, qui cherche un jeu très connu, jamais l’un des tiens.
- **La base de données LaunchBox**, téléchargée seulement une fois que tu as donné ton accord. Un scraping que tu lances rafraîchit une copie vieille d’un mois, en Wi-Fi uniquement.
- **RetroAchievements**, seulement une fois connecté avec ton nom d’utilisateur et ta clé Web API : ton profil et tes derniers succès débloqués dans Stats › Succès, la progression d’un jeu quand il est sélectionné (au plus toutes les dix minutes), sa liste complète quand tu ouvres <kbd>Y</kbd> › **Succès** (ou la page **Succès** en jeu, quand rien n’a été gardé d’avant), et la page de correspondance **Succès** d’un jeu (son écran de modification › **Infos**) quand tu l’ouvres. Les commentaires d’un succès (les astuces des joueurs) ne sont récupérés que quand tu appuies sur <kbd>A</kbd> ou touches ce succès, jamais à l’avance. Rien n’est vérifié pendant que tu joues, et jamais pour un jeu masqué.
- **Les succès Steam**, seulement une fois que tu as saisi ta propre clé Steam Web API et ton compte : quand tu te connectes, quand tu choisis **Chercher les succès**, quand un jeu Steam est sélectionné (au plus toutes les dix minutes), et une fois quand tu reviens d’une partie (jamais pour un jeu masqué).
- **Le statut Discord**, seulement une fois ton compte Discord relié, et seulement pendant qu’un jeu tourne (voir [Statut Discord](#discord-status)).
- **Trouver un look** (**Paramètres › Apparence › Trouver un look**) : l’ouvrir lit la liste de la galerie de la communauté sur GitHub, puis les images d’aperçu des looks affichés, et le fichier d’un look quand tu en choisis un. **Depuis un lien**, ou un lien `tandem://look` venu d’un QR code, télécharge un seul fichier, après ton accord. Aucun compte, et rien sur toi ni sur tes jeux n’est envoyé. Voir [Partager des looks](themes.md#sharing-looks).
- **La vérification des mises à jour**, la première exception : une fois par jour quand Tandem est ouvert (et quand tu appuies sur <kbd>A</kbd> sur **Paramètres › Jeu et système › Mises à jour › Mises à jour**), Tandem demande à GitHub le numéro de sa dernière version. Rien sur toi n’est envoyé au-delà de ce que transporte n’importe quel téléchargement (ton adresse IP). Ouvrir la fenêtre de mise à jour télécharge aussi les captures d’écran de la version, s’il y en a, pour l’aperçu. Le nouvel APK n’est téléchargé que quand tu appuies sur **Mettre à jour**. **Vérifier automatiquement** (au même endroit) la désactive, le mode privé la saute, et les versions compilées sans mise à jour intégrée n’en ont pas. Voir [Mises à jour](getting-started.md#software-updates).
- **Les visuels des raccourcis Steam**, la seconde exception : après une analyse de la bibliothèque, un jeu Windows qui est un raccourci `.steam` (ou un jeu Steam installé dans DroidDeck ou GameNative) et qui n’a pas encore de jaquette, de bannière ou de logo les récupère depuis les images publiques de la boutique Steam, grâce à son app id. Aucun compte, aucune clé, rien d’autre n’est envoyé, jamais pour un jeu masqué, et jamais en mode privé. Pour l’éviter, mets les images en place toi-même ([Jeux Windows et Steam](library.md#windows-and-steam-games)).

Tandem ne scrape jamais de lui-même ni à heure fixe. Peanuts Native, la synchro des sauvegardes Switch ([Jeux Switch](switch.md)) et la lecture des jeux installés dans DroidDeck et GameNative ([comment](library.md#games-installed-in-droiddeck-and-gamenative)) fonctionnent uniquement sur l’appareil, via Shizuku, et ne vont jamais en ligne : leurs images sont copiées depuis ce que les applis ont déjà.

> [!TIP]
> En [mode privé](#private-mode), rien de tout ça n’arrive : Tandem reste hors ligne.

<details>
<summary>Les autorisations derrière tout ça</summary>

Tandem déclare l’autorisation Android `INTERNET` uniquement pour le scraping, RetroAchievements, les succès Steam, le statut Discord, la galerie de looks et sa propre vérification des mises à jour ; il n’y a aucun rapport de plantage. Voir le [manifeste](../../../../app/src/main/AndroidManifest.xml) et le code. `ACCESS_NETWORK_STATE` lui sert seulement à te prévenir avant un gros téléchargement en données mobiles.

</details>

## Ce qui est envoyé, et à qui

Voici exactement ce que reçoit chaque service. Chaque source peut être désactivée dans **Paramètres › Bibliothèque et visuels › Configurer les sources** ; une source désactivée n’est jamais contactée.

| Service | Quand | Ce qu’il reçoit |
| --- | --- | --- |
| LaunchBox | Activé par défaut, sans compte | Rien sur tes jeux : toute la base de données est téléchargée et les jeux sont associés sur l’appareil. Ensuite, les images que tu récupères sont téléchargées par leur nom. |
| Miniatures libretro | Activé par défaut, sans compte | La liste du dossier d’un système, une fois par semaine ; puis des noms d’images formés à partir du nom de fichier ou du titre de ton jeu. |
| ScreenScraper | Seulement avec tes propres identifiants | Ton identifiant et ton ID de développeur, et pour chaque jeu son nom de fichier, sa taille, son système et sa somme de contrôle (pour les fichiers jusqu’à 64 Mo), ou son titre quand le fichier n’est pas reconnu. |
| IGDB | Seulement avec ton propre client ID et secret Twitch | Ton client ID et ton secret (à Twitch, pour un jeton de courte durée), puis le titre et le système du jeu. |
| iiDB | Seulement avec ta propre clé API | Titre du jeu, système et région préférée. La clé est envoyée uniquement à l’API iiDB et reste hors des sauvegardes. |
| SteamGridDB | Seulement avec ta propre clé API | Ta clé API et le titre du jeu. |
| HowLongToBeat | Désactivé tant que tu ne l’actives pas | Le titre du jeu. |
| Visuels des systèmes : Wikidata et Wikimedia Commons | Quand tu récupères les visuels des systèmes ; sans compte | Wikidata : les identifiants Wikidata de tes systèmes, en une requête. Commons : les noms de fichiers renvoyés par Wikidata. Puis les images, par leur adresse. |
| Visuels des systèmes : icônes de RetroArch (sur GitHub) | Quand tu récupères les visuels des systèmes ; sans compte | Le nom libretro de chaque système (« Nintendo - Game Boy »), dans l’adresse de son icône. |
| Visuels des systèmes : ScreenScraper et IGDB | Quand tu récupères les visuels des systèmes, seulement s’ils sont activés et configurés | ScreenScraper : ton identifiant et ton ID de développeur, pour lire sa liste de tous les systèmes (sans dire lesquels tu as), puis les images. IGDB : ton client ID et ton secret (à Twitch), puis les identifiants IGDB de tes systèmes. |
| RetroAchievements | Seulement une fois connecté | Ton nom d’utilisateur et ta clé Web API, la liste publique des jeux du système (gardée en cache une semaine), l’ID d’un jeu associé pour obtenir ta progression et sa liste, et l’ID d’un succès dont tu ouvres les astuces. Les jeux sont associés grâce à un hash calculé sur l’appareil (y compris pour les jeux sur disque : PlayStation, PlayStation 2, PSP, Sega CD, Saturn, PC Engine CD) ; ni le fichier ni le hash ne sont envoyés, le hash est seulement comparé à la liste sur l’appareil. Les images des badges viennent de media.retroachievements.org. |
| Images de la boutique Steam | Après une analyse, pour les raccourcis `.steam` sans visuels | L’app id du raccourci, dans l’adresse de l’image. |
| Steam Web API | Seulement avec ta propre clé et ton compte | Ta clé et ton SteamID64 (ou le nom de profil que tu as tapé, une seule fois, pour le trouver), et l’app id de chaque jeu Steam de ta bibliothèque, pour lire ses succès, leurs noms et leurs icônes. La part des joueurs qui ont débloqué chacun est demandée avec l’app id seul. |
| Discord | Seulement une fois ton compte relié (les versions officielles de Tandem l’incluent ; une version compilée depuis les sources peut ne pas l’avoir) | Pendant qu’un jeu tourne : son titre, sa jaquette et l’heure à laquelle tu as commencé. La connexion à Discord ne reste ouverte que pendant que tu joues, et une minute après. |
| La galerie de looks (GitHub) | Quand tu ouvres **Trouver un look**, et quand tu choisis un look ou un lien | Rien sur toi : des requêtes pour la liste de la galerie, ses images d’aperçu et le look que tu choisis. La liste n’est redemandée que si elle a changé. |

> [!IMPORTANT]
> **Les jeux masqués ne sont jamais envoyés nulle part**, pas plus que les jeux d’un dossier ou d’un système masqué. Ils sont exclus de chaque scraping et de chaque recherche de succès, **Trouver des visuels** et **Choisir parmi les résultats** ne marchent pas pour eux, et ils n’apparaissent jamais dans ton statut Discord. La sauvegarde cloud d’Android ne prend rien de Tandem, puisque ses fichiers nomment tes jeux ; seul un transfert direct vers ton propre nouvel appareil les emporte.

Chaque service a sa propre politique de confidentialité, qui s’applique à ce que tu lui envoies. [docs/PRIVACY.md](../../../PRIVACY.md) liste chaque adresse en détail.

## Statut Discord

Tandem peut afficher ce à quoi tu joues dans ton statut Discord : « Joue à » et le titre du jeu, sa jaquette, et depuis combien de temps tu joues. Il s’efface quand tu arrêtes. Il reste désactivé tant que tu ne relies pas ton compte dans **Paramètres › Bibliothèque et visuels › Comptes › Statut Discord** : Discord (ou ton navigateur, sans l’appli Discord) te demande d’autoriser Tandem, une seule fois. Tandem ne demande jamais ton mot de passe Discord et ne le voit jamais.

- Les jeux masqués, et les jeux des dossiers ou systèmes masqués, n’apparaissent jamais, et rien n’est envoyé en mode privé (pas même une recherche de jaquette).
- La vignette **Statut Discord** des **Réglages rapides** (maintiens <kbd>Start</kbd>) le met en pause et le relance, en restant connecté ; le désactiver efface ton statut tout de suite.
- Tandem ne garde que le jeton que Discord lui donne, dans son stockage privé, hors des sauvegardes de Tandem et de celles d’Android. **Déconnecter Discord** (la ligne juste en dessous) efface ton statut, révoque le jeton auprès de Discord et l’oublie. Retirer Tandem des **Applis autorisées** dans les paramètres de Discord marche aussi.
- Le statut utilise le Social SDK de Discord, qui n’est pas open source. Les versions officielles de Tandem (et les mises à jour que Tandem installe) l’incluent, toujours désactivé tant que tu ne te connectes pas ; le dépôt des sources ne le contient pas, donc une version compilée depuis les sources sans lui n’a aucun statut Discord et ne contacte jamais Discord. Voir [Compiler depuis les sources](building.md#discord-status).

## Bump

[Bump](plaza.md) échange une petite carte avec les autres Tandem que tu croises, en Bluetooth LE. Il ne va jamais en ligne, et reste désactivé tant que tu ne l’actives pas dans **Paramètres › Jeu et système › Bump**.

- **Ce qui sort, et vers qui** : ta carte, uniquement vers les Tandem à portée de Bluetooth, uniquement quand Bump est activé et en marche : ton personnage, le nom que tu lui as donné, une salutation toute faite (jamais de texte libre), le titre de ton jeu préféré si tu en as choisi un, le titre de ta dernière partie seulement si tu le partages, le nombre de Tandem que tu as croisés, et la clé publique qui signe la carte. **Ce que les autres voient** (sur la même page) montre exactement ça, d’après ta carte actuelle. Les jeux masqués n’y figurent jamais.
- **Ce qui ne sort jamais** : ta position, tes comptes, tout ce que tu as tapé, ta bibliothèque, ton temps de jeu, tes fichiers, et absolument rien via Internet. Tandem ne demande pas l’autorisation de localisation ; l’autorisation Android **Appareils à proximité** est déclarée « jamais pour la localisation ».
- **Sur les ondes** : une annonce avec le service de Bump et un code aléatoire qui change environ toutes les 15 minutes. Pas de nom, pas de nom Bluetooth et pas de numéro fixe : personne ne peut savoir, en écoutant, que c’est la même console d’un quart d’heure à l’autre. L’échange lui-même est une courte connexion Bluetooth ; chaque carte est signée sur un nombre aléatoire tout frais venu de l’autre côté, donc elle ne peut être ni falsifiée, ni enregistrée puis rejouée. Il n’est pas chiffré : quelqu’un qui écoute tout près pourrait lire la carte au passage, soit rien de plus que ce que voit sur sa Place toute personne que tu croises. Qui se connecte apprend ta clé Bump et qui échange avec toi reçoit ta carte : un appareil fait pour parler Bump peut donc reconnaître ta console après un changement de code (même une personne que tu as bloquée, avec une nouvelle clé à elle) ; le code qui change empêche seulement de te suivre en écoutant. Quelqu’un muni de deux radios pourrait aussi relayer un échange entre deux Tandem qui ne sont pas proches.
- **Quand il tourne** : seulement quand Tandem est au premier plan, sauf si tu actives **Bump pendant le jeu**, qui le garde actif en jeu avec une notification. Le mode privé le met en pause et ferme la Place.
- **Les personnes que tu as croisées** restent sur ta console (`plaza.json`). **Masquer**, **Bloquer** (par clé : leurs cartes sont refusées et ne reçoivent jamais de réponse) et **Vider la Place** se trouvent sur la Place et sur la page des réglages.

## Jeux, dossiers et systèmes masqués

Un seul endroit liste tout ce que tu as masqué, pour que rien ne se perde. <kbd>Start</kbd> › **Masqués** montre les jeux, les dossiers, les systèmes et les dossiers de l’accueil :

- <kbd>A</kbd> en réaffiche un.
- <kbd>Y</kbd> affiche juste celui-là jusqu’à la prochaine fois que les jeux masqués sont rangés en douce.
- La ligne du haut les affiche ou les range tous.

La ligne du panneau Start n’apparaît que si quelque chose est masqué. En mode privé, elle n’apparaît que tant que ton code PIN a fait apparaître les jeux masqués : rien dans le menu Start ne laisse deviner que quelque chose est masqué. Afficher un élément ne change pas ce qui est envoyé : il reste exclu du scraping et des succès.

Masquer ne demande rien : le message dit que c’est masqué, et <kbd>Select</kbd> (ou un appui sur le message) l’annule pendant 6 secondes. Passé ce délai, <kbd>Start</kbd> › **Masqués** le fait revenir.

## Mode privé

Sans le mode privé, quiconque tient ta console peut activer **Afficher les jeux masqués**. Le mode privé met les jeux masqués derrière un code PIN et garde Tandem hors ligne. Active-le dans **Paramètres › Jeu et système › Confidentialité et masqués › Mode privé**, ou appuie sur <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd> n’importe où dans Tandem.

- **Le code PIN.** La première fois, Tandem te demande de choisir un code PIN de 4 à 6 chiffres, deux fois. Tape-le avec la croix et <kbd>A</kbd> sur le pavé, ou touche les chiffres ; <kbd>X</kbd> efface, <kbd>Start</kbd> valide, <kbd>B</kbd> annule. **Paramètres › Jeu et système › Confidentialité et masqués › Code PIN du mode privé** le change, après t’avoir demandé l’actuel.
- **Afficher les jeux masqués** demande le code PIN : <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd>, **Paramètres › Jeu et système › Confidentialité et masqués › Afficher les jeux masqués** ou un menu d’affichage, ou la ligne du haut de <kbd>Start</kbd> › **Masqués**. Les ranger ne demande jamais rien : <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd> à nouveau, **Ranger en douce**, ou l’économiseur d’écran, qui les range tout seul.
- **Désactiver le mode privé** demande aussi le code PIN.
- **L’interrupteur express.** Quand le mode privé est désactivé, <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd> l’active aussitôt (en te demandant d’abord de choisir un code PIN seulement s’il n’y en a pas encore), et les jeux masqués qui étaient affichés disparaissent.
- **Les erreurs.** Après trois mauvais codes PIN d’affilée, chaque nouvel essai doit attendre : 30 secondes, puis 1 minute, 2, 4 et ainsi de suite, jusqu’à 30 minutes. Le compteur survit à un redémarrage.
- **Code PIN oublié ?** Appuie sur <kbd>Y</kbd> (ou touche **Oublié**) sur le pavé du code PIN et lance l’attente. Tout ce qui est masqué le reste. Au bout de 24 heures, le pavé te laisse choisir un nouveau code PIN, et tout ce qui était affiché est d’abord rangé. Saisir le bon code PIN avant la fin annule l’attente. Rien ne contourne plus vite un code PIN oublié, et c’est voulu : quelqu’un qui a ta console un moment ne peut pas se servir de « code PIN oublié » pour voir tes jeux masqués.
- **Le mode privé d’avant les codes PIN.** Si le mode privé était déjà activé quand tu as mis Tandem à jour (ou qu’une sauvegarde restaurée l’a activé), il n’y a pas encore de code PIN : la première fois que quelque chose le demande, tu en choisis un.

> [!WARNING]
> Le code PIN garde les jeux masqués hors de Tandem. Ce n’est pas du chiffrement : les fichiers des jeux restent dans tes dossiers de jeux, où un gestionnaire de fichiers ou un émulateur peut toujours les voir.

<details>
<summary>Comment le code PIN est stocké</summary>

Le code PIN lui-même n’est jamais stocké, seulement un hash salé (PBKDF2), dans `private-pin.json`, dans le stockage de Tandem exclu des sauvegardes. Il n’est jamais dans les sauvegardes de Tandem, celles d’Android ni les transferts d’appareil : restaurer une sauvegarde ne ramène donc jamais un ancien code PIN. Effacer le stockage de Tandem ou le désinstaller supprime aussi le code PIN.

</details>

### Rester hors ligne

Tant que le mode privé est activé, Tandem lui-même n’envoie rien en ligne :

- Pas de scraping, de **Trouver des visuels**, de **Choisir parmi les résultats**, de tests de sources ni de téléchargement de la base LaunchBox ; ils signalent que le mode privé garde Tandem hors ligne. Un scraping en cours s’arrête quand le mode privé s’active.
- Pas de RetroAchievements : ni progression, ni profil, ni listes de jeux, ni astuces, ni connexion ; la liste d’un jeu montre ce qui a été gardé d’avant.
- Pas de succès Steam : ni recherche, ni connexion ; ce qui a été récupéré avant s’affiche toujours.
- Pas de statut Discord, ni de recherche de jaquette pour lui.
- Pas de galerie de looks ni de téléchargement de looks ; un fichier `.tandem` que tu choisis s’importe quand même.
- Pas d’images venues du web : seules celles déjà dans le cache d’images de Tandem s’affichent.
- Pas de Bump : il se met en pause (rien n’est annoncé ni écouté) et la Place reste fermée.

Rien n’est mis de côté pour être envoyé plus tard. Désactiver le mode privé rend juste possible la prochaine recherche que tu lances.

**Paramètres › Jeu et système › Confidentialité et masqués › Hors ligne pour les masqués** (désactivé par défaut, requiert [Shizuku](resume.md)) va plus loin. Quand un jeu masqué démarre en mode privé (donc après que ton code PIN l’a fait apparaître), Tandem active d’abord le mode Avion d’Android, et coupe aussi le Wi-Fi si Android le garde allumé en mode Avion. Ainsi l’émulateur lui-même, et toutes les autres applis, restent hors ligne pendant que le jeu tourne : ses propres succès, le jeu en réseau, les vérifications de mises à jour ou la présence enrichie.

<details>
<summary>Comment Tandem passe hors ligne, et revient</summary>

- Quand la session de jeu se termine, Tandem remet le mode Avion et le Wi-Fi comme ils étaient : quand tu reviens sur Tandem, quand le jeu se ferme ou plante (Tandem vérifie toutes les quelques secondes tant que son écran du bas montre le jeu), ou quand Tandem redémarre après avoir été fermé sans jeu resté ouvert.
- Un mode Avion déjà activé le reste : Tandem ne désactive que ce qu’il a activé.
- Tandem note ce qu’il a changé dès qu’il le change (`offline.json`, dans le même stockage exclu des sauvegardes), pour pouvoir le remettre même après un redémarrage.
- Si Tandem ne peut pas confirmer que la console est hors ligne (Shizuku ne tourne pas, ou Android refuse), le jeu ne démarre pas. Pip dit « Impossible de passer hors ligne, jeu non lancé », sans nommer le jeu, et propose **Lancer quand même**.
- **Jusqu’à la fermeture** (le premier choix après Désactivé) garde le mode Avion quand tu reviens sur Tandem avec le jeu masqué encore ouvert derrière, où il pourrait encore se synchroniser. Tandem vérifie toutes les 20 secondes et rallume les radios une fois l’appli de l’émulateur fermée. Ranger à nouveau les jeux masqués (<kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd>) les rallume tout de suite. Avec **Pendant la partie**, revenir sur Tandem termine la session et la console repasse en ligne ; reprendre le jeu la remet hors ligne.

</details>

Ce que ça ne couvre pas : ce qu’un émulateur a enregistré hors ligne et envoie une fois la console de retour en ligne, et les jeux ou applis lancés en dehors de Tandem. Pour tout ce qui ne doit jamais aller en ligne, coupe aussi les fonctions réseau de l’émulateur lui-même (RetroAchievements, jeu en réseau, sauvegardes dans le cloud) dans ses réglages.

## Ce que Tandem stocke

Tout ce que Tandem sait vit sur ton appareil. Voici chaque élément, où il se trouve et pourquoi :

| Quoi | Où | Pourquoi |
| --- | --- | --- |
| Infos par jeu : titre, description, genres, année, note, favori, masqué, émulateur choisi, chemins des visuels | `library.json` dans le stockage privé de Tandem | Pour afficher ta bibliothèque |
| Historique de jeu : nombre de parties, temps de jeu total, dernière partie, première apparition | `library.json` | Continuer à jouer, Les plus joués, le tri |
| Cette semaine : s’il s’affiche, les jeux dont tu as dit qu’ils ne sont pas pour toi, ce que le tableau a montré ces huit dernières semaines, les relances de cette semaine, et un nombre aléatoire tiré une fois sur la console | `week.json` dans le stockage privé de Tandem | Pour garder le même tableau toute la semaine sans se répéter. Les choix et tes goûts sont calculés sur la console à chaque fois ; rien n’est envoyé nulle part, et les jeux masqués n’y participent jamais. Dans les sauvegardes de Tandem avec les données de jeu, jamais dans un look partagé. Voir [Cette semaine](library.md#this-week) |
| Paramètres | `settings.json` dans le stockage privé de Tandem | Pour retenir tes choix |
| Bump : ses interrupteurs, ta carte (Moi), les personnes croisées (leur dernière carte, combien de fois et quand tu les as croisées, les coucous), et les clés que tu as bloquées | `plaza.json` dans le stockage privé de Tandem | Pour la Place. Dans les sauvegardes de Tandem avec les données de jeu, jamais dans un look partagé, et jamais dans la sauvegarde cloud d’Android (il contient les cartes d’autres personnes). Voir [Bump](plaza.md) |
| Ta clé Bump (une graine de 32 octets) | `pass-identity.bin` dans le stockage privé de Tandem exclu des sauvegardes, scellé avec une clé qui reste dans le keystore Android | Pour signer ta carte. Jamais dans les sauvegardes de Tandem, celles d’Android ni un transfert : une nouvelle console crée une nouvelle clé |
| Notes du journal et sessions de jeu | Stockage privé de Tandem | Le journal et l’écran des stats |
| Notes, avec leurs captures et leurs dessins | `ROMs/notes/<notebook>/` en simples fichiers Markdown, images dans `<note>.assets/` | Pour qu’elles soient à toi : lisibles dans n’importe quelle appli, gardées après la désinstallation. Jamais envoyées nulle part ; toute appli avec accès au stockage peut les lire. Le carnet d’un jeu masqué reste hors des listes de Tandem tant que les jeux masqués sont cachés. Voir [Notes](notes.md) |
| Clés et identifiants de scraping (ScreenScraper, IGDB, SteamGridDB), ta clé RetroAchievements, et ta clé Steam Web API et ton compte | `scraping.json`, `achievements.json` et `steam.json` dans le stockage privé de Tandem | Pour parler aux services que tu as configurés. Exclus des sauvegardes de Tandem sauf si tu les inclus, et jamais dans la sauvegarde cloud d’Android |
| Ta progression RetroAchievements dans chaque jeu ouvert ou sélectionné, telle que récupérée la dernière fois | `ra/progress-<game id>.json` dans le stockage privé de Tandem (à côté de `ra/console-<id>.json`, la liste publique des jeux de chaque système) | Pour afficher la liste d’un jeu tout de suite, et hors ligne. Dans aucune sauvegarde. **Se déconnecter** les supprime ; les astuces des joueurs ne sont gardées qu’en mémoire jusqu’à la fermeture de Tandem |
| Les succès de tes jeux Steam, tels que récupérés la dernière fois | `steam/<app id>.json` dans le stockage privé de Tandem | Pour les afficher tout de suite, et repérer les nouveautés après une session. Dans aucune sauvegarde ; récupérés à nouveau sur l’appareil. **Se déconnecter** de Steam les supprime |
| Ton jeton Discord, si tu as relié Discord | `discord.json` dans le stockage privé de Tandem exclu des sauvegardes | Pour afficher ton statut. Jamais dans les sauvegardes de Tandem ni celles d’Android ; **Déconnecter Discord** le supprime |
| Un hash salé du code PIN du mode privé, et le nombre de mauvais essais | `private-pin.json` dans le stockage privé de Tandem exclu des sauvegardes | Pour vérifier le code PIN. Jamais dans les sauvegardes de Tandem ni celles d’Android |
| Ce que Tandem a coupé pour passer hors ligne pour un jeu masqué | `offline.json` dans le stockage privé de Tandem exclu des sauvegardes, seulement tant qu’il est hors ligne | Pour remettre le mode Avion et le Wi-Fi, même après un redémarrage |
| Visuels, logos et aperçus vidéo téléchargés | `ROMs/downloaded_media/<system>/…` | Pour qu’ils soient à toi, rangés comme les lisent les autres frontends. **Effacer les médias téléchargés** ne supprime que ce que Tandem a téléchargé |
| Les visuels des systèmes que tu as récupérés (photos de consoles, logos, fonds), et qui a fait chacun | `ROMs/tandem/art/systems/<system>/`, avec `credits.json` ; les icônes et bannières qui en sont tirées dans le cache de Tandem | Pour habiller tes systèmes. Jamais mis dans un look partagé ; **Effacer les médias téléchargés** les supprime. Voir [Visuels des systèmes](scraping.md#system-art) |
| Les sauvegardes Switch remplacées par la synchro | `ROMs/tandem/save-sync/backups/<title ID>/<app>/` | Pour qu’une sauvegarde écrasée puisse être remise. Les 20 plus récentes par jeu et par appli sont gardées. Voir [Jeux Switch](switch.md#backups) |
| Notices et guides de jeux, et la page où chacun a été laissé | `ROMs/manuals/<system>/` (tes fichiers, et des copies de ceux que tu choisis dans l’écran de modification d’un jeu) ; `manual-pages.json` dans le stockage privé de Tandem | À lire sur l’un ou l’autre écran. Jamais envoyés nulle part, jamais supprimés par Tandem. Voir [Notices et guides](library.md#manuals-and-guides) |
| Les looks que tu enregistres, et ceux que tu récupères | `ROMs/tandem/looks/` (les fichiers que tu enregistres avec **Partager mon look**) ; `ROMs/tandem/themes/<name>/` (chaque look que tu utilises, en pack de thème) ; le nom, l’auteur et la description que tu as tapés, dans les préférences d’appli Android ; la liste de la galerie et les aperçus dans le cache de Tandem | Pour partager et utiliser des looks. Un fichier de look ne contient que des réglages d’apparence et des images, jamais rien sur tes jeux ou tes comptes |
| Les rapports de bug que tu crées | Le stockage privé de Tandem (`files/reports/`, les trois derniers) | Seulement quand tu choisis **Envoyer un rapport de bug**. Expurgés d’abord (clés, identifiants, mots de passe, adresses e-mail et IP, noms des jeux, noms de tes dossiers et fichiers) ; aucune autre appli ne peut les lire, et ils ne vont nulle part sauf si tu en partages un. Désinstaller Tandem les supprime. Voir [Signaler un bug](faq.md#reporting-a-bug) |
| Playlists des jeux sur plusieurs disques | Fichiers `.m3u` à côté des disques, commençant chacun par `# Made by Tandem` | Seulement quand tu choisis **Créer des playlists**. Voir [Jeux sur plusieurs disques](library.md#multi-disc-games) |
| Le dossier `ROMs`, si tu l’as choisi | Préférences d’appli Android | Pour partager les fichiers de jeux avec les émulateurs |
| Le dernier jeu lancé dans chaque émulateur, et l’heure de début de la session en cours | Préférences d’appli Android | Reprendre et le temps de jeu |

<details>
<summary>Les sauvegardes, et ce que peut contenir la sauvegarde d’Android</summary>

Les fichiers JSON sont en texte brut. **Paramètres › Jeu et système › Tes données › Sauvegarder** les copie dans un dossier daté dans `ROMs/tandem/backup/`, où tu peux les lire ; les clés et identifiants ne suivent que si tu actives **Clés de compte et identifiants**. Tandem y fait aussi des sauvegardes automatiques avant une restauration, un import Cocoon ou une réinitialisation du look, et garde les cinq dernières. Une sauvegarde contient les jeux et dossiers masqués tels qu’ils sont dans Tandem, et les autres applis qui ont accès au stockage peuvent lire ce dossier. Désinstaller Tandem supprime son stockage privé, mais pas ces sauvegardes ni tes visuels téléchargés. Voir [Sauvegarder et restaurer](library.md#back-up-and-restore).

La sauvegarde d’Android peut inclure le stockage privé de Tandem si tu l’as activée, comme pour n’importe quelle appli, sauf les fichiers qui contiennent des clés et identifiants et la base de données LaunchBox. Cette sauvegarde part là où les réglages de sauvegarde de ton appareil l’envoient.

</details>

## Autorisations

Chaque autorisation que Tandem demande, et la seule chose à laquelle elle sert. Les facultatives restent désactivées tant que tu ne les autorises pas.

| Autorisation | Sert à |
| --- | --- |
| Accès à tous les fichiers | Lire le dossier `ROMs` et ses visuels. Tandem n’écrit que dans `ROMs/tandem/` (sauvegardes, packs de thèmes importés, exports des stats de jeu, sauvegardes de la synchro Switch, visuels des systèmes récupérés), `ROMs/downloaded_media/` (visuels scrapés), `ROMs/screenshots/` et `ROMs/clips/` (les boutons Capture d’écran et Clip de l’acolyte) et `ROMs/notes/` (tes notes). |
| Internet | Le scraping, RetroAchievements, les succès Steam, le statut Discord et la galerie de looks, seulement quand tu les lances ou les relies, et la vérification quotidienne des mises à jour (voir plus haut). |
| Installer et désinstaller des applis | Installer un nouveau Tandem quand tu appuies sur **Mettre à jour** ; ouvrir l’écran de désinstallation d’Android pour **Désinstaller l’appli…** sur un jeu Android. |
| Accès à Ne pas déranger | **Mode immersion** : Ne pas déranger pendant qu’un jeu tourne. |
| Contrôle de l’acolyte d’Eden Duo | Afficher le second écran propre à un jeu Switch via Eden Duo (**Écran du jeu**). |
| État du réseau | Te prévenir avant un gros téléchargement en données mobiles. |
| État du Wi-Fi, et Modifier les paramètres système (facultatif) | Les réglages rapides (maintiens <kbd>Start</kbd>) : montrer si le Wi-Fi est activé, et changer la luminosité une fois que tu l’autorises. |
| Accès aux dossiers de jeux que tu choisis | Passer des fichiers de jeux un par un aux émulateurs qui n’acceptent que des fichiers partagés. |
| Voir les applis installées | Trouver tes émulateurs et ramener au premier plan celui qui tourne. |
| Accès aux notifications (facultatif, désactivé tant que tu ne l’autorises pas) | Afficher tes notifications dans le panneau latéral (<kbd>R2</kbd> sur l’accueil), où <kbd>A</kbd> en ouvre une et <kbd>Y</kbd> l’efface. Elles ne sont gardées qu’en mémoire, jamais stockées ni envoyées ; en mode privé, seuls l’appli et l’heure s’affichent. Avec Shizuku, Tandem peut l’activer lui-même quand tu le demandes. |
| Appareils à proximité : recherche, annonce et connexion Bluetooth (facultatif, demandé seulement quand tu actives Bump ou ouvres la liste Bluetooth) | [Bump](plaza.md) : trouver d’autres Tandem tout près, être trouvé grâce à un code qui change toutes les 15 minutes, et échanger les cartes. La liste Bluetooth des réglages rapides (maintiens <kbd>A</kbd> sur la vignette) : tes appareils associés, et les appareils en mode association à proximité tant que la liste est ouverte. Une fois autorisé, les pastilles d’état montrent aussi si un appareil associé est connecté (et sa batterie), d’après les annonces de connexion d’Android tant que Tandem est ouvert ; rien n’est gardé. Déclarée jamais pour la localisation ; Tandem ne demande pas du tout la localisation. Android 12 et plus récent uniquement. |
| Superposition à d’autres applis, et un service de premier plan à usage spécial (facultatif) | [Moniteur Tandem](monitor.md) : sa fenêtre par-dessus l’écran du bas, et, tant que le bouton central (ou un bouton que tu as choisi) l’ouvre, une notification discrète qui le garde prêt. Avec Shizuku, Tandem autorise la fenêtre lui-même la première fois que tu ouvres le Moniteur. Il lit les chiffres de la console elle-même (temps d’image, fréquences, températures, consommation, mémoire) et n’en garde aucun. |
| Service de premier plan pour appareil connecté (facultatif) | **Bump pendant le jeu** : Bump continue derrière un jeu, avec sa notification. Seulement tant que ce réglage est activé. |
| Micro et capture d’écran (facultatif) | Les clips de 15 secondes de l’acolyte : l’écran et le son du jeu, et ta voix sauf si **Ta voix dans les clips** est désactivé. Avec Shizuku, Tandem se les accorde lui-même pour qu’un clip démarre sans rien demander. |
| Shizuku (facultatif) | Vérifier si un émulateur tourne encore, le fermer avant de changer de jeu, et les autres fonctions listées dans [À quoi sert Shizuku](resume.md#what-shizuku-is-used-for). En mode privé, aussi activer le mode Avion pendant qu’un jeu masqué tourne. Avec le root, aussi copier les sauvegardes Switch entre Eden Duo et Peanuts Native ([Jeux Switch](switch.md#one-save-across-eden-duo-and-peanuts-native)). |
| Accessibilité : « Tandem : bouton Home des manettes » (facultatif, désactivé tant que tu ne l’actives pas) | Faire marcher le bouton Home (guide) d’une manette Bluetooth ou USB dans les autres applis. Il ne filtre que les appuis de touches : il garde ce seul bouton des manettes externes et laisse passer tout le reste. Si tu donnes le bouton central de la Thor au [Moniteur Tandem](monitor.md#the-middle-button), il garde aussi ce bouton, tant que le Moniteur répond ; si tu [choisis un bouton](monitor.md#opening-it-with-any-button) pour ouvrir le Moniteur, il ne garde que les appuis sur ce bouton qui l’ouvrent. Tant que l’[acolyte](monitor.md#the-middle-button) est affiché avec la manette, il donne les boutons de la manette à l’acolyte plutôt qu’au jeu, jusqu’à ce que l’acolyte s’en aille. Il ne peut pas lire l’écran, n’enregistre rien et n’envoie rien. Voir [Commandes](controls.md#bluetooth-and-usb-controllers). |

**Le presse-papiers** n’a besoin d’aucune autorisation. Tandem ne le lit que quand tu appuies sur **Coller** (ou <kbd>R1</kbd>) sur le clavier à l’écran, et sur la carte d’une source de visuels à laquelle il manque encore une clé ou sur laquelle tu reviens depuis **Obtenir une clé**, pour te proposer une clé copiée. Il n’enregistre, ne journalise et n’envoie jamais ce qu’il a lu, et montre au plus les trois premiers caractères d’une clé. Android peut le signaler par une petite note.

## Le site web

Ce site est fait de pages statiques sur GitHub Pages. Il ne dépose aucun cookie, ne fait aucune mesure d’audience et ne charge rien depuis d’autres sites ; la police est servie d’ici. GitHub, en tant qu’hébergeur, voit les détails habituels des requêtes (comme ton adresse IP), comme le décrit la [déclaration de confidentialité de GitHub](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement).

## Des questions ?

Quelque chose n’est pas clair ou est faux ici ? Ouvre une [issue](https://github.com/ZahakJ/tandem/issues). Pour tout ce qui est sensible, passe plutôt par un [signalement de sécurité privé](https://github.com/ZahakJ/tandem/security/advisories/new).
