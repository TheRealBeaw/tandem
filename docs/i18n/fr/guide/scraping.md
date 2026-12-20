# Visuels et scraping

Tandem peut télécharger jaquettes, logos, bannières, captures et infos pour ta bibliothèque. C’est facultatif, ça ne se lance jamais sans toi, et la façon la plus simple ne demande même pas de compte.

> [!TIP]
> **Des visuels sans compte :** **Paramètres › Bibliothèque et visuels › Configurer les sources › LaunchBox › Télécharger** (un seul téléchargement de l’index des jeux de LaunchBox, environ 105 Mo), puis **Paramètres › Bibliothèque et visuels › Scraper la bibliothèque › Lancer le scraping**.

## Des visuels sans compte

Deux sources marchent sans la moindre inscription, et à elles deux elles couvrent la plupart des bibliothèques.

- **LaunchBox** est une grosse base de jeux gratuite avec jaquettes, logos, fanarts, captures et infos, aussi solide sur les systèmes récents (Switch, Wii U, Vita, PC) que sur les classiques. Tandem télécharge son index une fois et cherche tes jeux directement sur la console : **rien sur tes jeux n’est envoyé nulle part**. Si tu viens de Cocoon, dont le scraper marche sans rien configurer, c’est ce qui s’en rapproche le plus dans Tandem.
- **Miniatures libretro** est toujours prête. Parfaite pour les systèmes rétro, elle n’a rien pour les jeux Switch, Wii U ou PC.

![La fenêtre Configuration des visuels et infos : six vignettes de sources dans l’ordre où elles sont interrogées, de gauche à droite (ScreenScraper, LaunchBox, IGDB, SteamGridDB, Miniatures libretro et HowLongToBeat), chacune avec son icône, ce qu’il lui faut, ce qu’elle fournit et son état.](../../site/assets/screenshots/guide/set-up-sources.webp "Paramètres › Bibliothèque et visuels › Configurer les sources")

1. Ouvre **Paramètres › Bibliothèque et visuels** (<kbd>Start</kbd> › **Paramètres**) et appuie sur <kbd>A</kbd> sur **Configurer les sources**. La fenêtre **Configuration des visuels et infos** montre chaque source en vignette, dans l’ordre où elles sont interrogées (de gauche à droite), avec ce qu’il lui faut et son état.
2. Sélectionne **LaunchBox** (son état dit **Pas téléchargée**) et appuie sur <kbd>A</kbd>. Sa carte explique ce qu’elle fournit.
3. Appuie sur <kbd>A</kbd> sur **Télécharger (105 Mo)**, puis **Télécharger** dans la question. Le Wi-Fi, c’est mieux ; sur une connexion limitée, la question te prévient. Pip annonce « LaunchBox est prêt : … jeux ✨ » quand c’est fini. Seuls tes systèmes sont gardés.
4. Facultatif : **Tester** cherche un jeu très connu sur l’appareil et affiche ✓ avec ce qu’il a trouvé.
5. **OK**, puis <kbd>B</kbd> pour fermer la liste. De retour sur Bibliothèque et visuels, appuie sur <kbd>A</kbd> sur **Scraper la bibliothèque**, et sur l’écran de scraping, sur <kbd>A</kbd> sur **Lancer le scraping**.

![La carte de LaunchBox : Aucun compte requis et ses deux notes à gauche ; ce qu’elle fournit, ce qu’elle envoie et combien de jeux sont sur l’appareil à droite ; et les boutons Désactiver, Retélécharger, Tester et OK.](../../site/assets/screenshots/guide/launchbox-card.webp "La carte LaunchBox")

Tu peux aussi sauter l’étape 3 : si tu lances un scraping alors que LaunchBox n’est pas téléchargée, Tandem demande **Télécharger la base de jeux de LaunchBox ?** avec **Télécharger et scraper** (la télécharger, puis scraper) ou **Passer LaunchBox** (scraper avec les autres sources).

<details>
<summary>Comment la copie de LaunchBox reste à jour</summary>

L’index de LaunchBox se met à jour tout seul quand il a un mois et que tu lances un scraping en Wi-Fi. Une fois sur l’appareil, il sert aussi à Tandem pour compléter descriptions, genres, année, développeur et nombre de joueurs manquants après chaque analyse de la bibliothèque, à partir de la copie sur la console, sans aller en ligne.

</details>

> [!NOTE]
> **Tu as déjà des visuels ?** Tandem se sert de ce qui est déjà dans `ROMs/downloaded_media/` (les dossiers qu’écrivent ES-DE et les frontends du genre), et la première analyse récupère les visuels et infos de tes gamelists ES-DE et de ta sauvegarde Cocoon la plus récente : voir [Importer](importing.md). Un scraping en mode **Compléter ce qui manque** (par défaut) compte ces visuels et ne va chercher que ce qui manque encore.

### Exemple : des jaquettes pour une bibliothèque Switch, sans compte

Voici une session complète, du début à la fin. Tu as 40 jeux Switch, certains sans jaquette, et tu n’as jamais configuré la moindre source.

1. **Paramètres › Bibliothèque et visuels › Configurer les sources**, <kbd>A</kbd> sur **LaunchBox**, <kbd>A</kbd> sur **Télécharger (105 Mo)**, **Télécharger**. Attends « LaunchBox est prêt ».
2. **OK**, <kbd>B</kbd>, puis <kbd>A</kbd> sur **Scraper la bibliothèque**.
3. Sur l’écran de scraping, **Jeux** indique **Tous les systèmes** : appuie sur <kbd>◀</kbd> / <kbd>▶</kbd> jusqu’à **Nintendo Switch**. La partie droite affiche quelque chose comme « 40 jeux à vérifier · 12 encore sans jaquette », et en dessous les sources qui seront interrogées (sans clé, `LaunchBox › libretro`).
4. Laisse **Mode** sur **Compléter ce qui manque** et appuie sur <kbd>A</kbd> sur **Lancer le scraping**. Avec deux écrans, Tandem revient à la bibliothèque et la carte de progression s’affiche sur l’écran du bas (« Scraping en arrière-plan ») ; la barre du haut indique **✦ Scraping 5/40**. Tu peux continuer à naviguer ; le scraping se met en pause pendant que tu joues. La carte compte les jeux **trouvés**, ceux **avec infos**, les **manquants** et ceux déjà **complets**, avec **Pause**, **Annuler** et **Fermer** à toucher.
5. Une fois fini, la carte fait le bilan (« Nouveaux visuels pour 12 jeux · infos pour 30 ») pendant une demi-minute. **Scraper la bibliothèque** montre ensuite la session terminée : **Et voilà, c’est fini !**, les nouvelles jaquettes, et **Ratés**, les jeux qu’aucune source ne connaissait, pour leur choisir des visuels à la main (<kbd>Y</kbd> › **Modifier le jeu** › **Visuels**).

![La carte de scraping sur l’écran du bas pendant un scraping : Je cherche des visuels…, 196 sur 198, la source interrogée et le temps restant, avec Pause et Annuler.](../../site/assets/screenshots/guide/scrape-running.webp "Un scraping en cours")
![La carte de scraping en bas de l’écran du bas après un scraping : Nouveaux visuels pour 5 jeux · infos pour 173, avec les compteurs trouvés, avec infos, manquants, échecs et complets.](../../site/assets/screenshots/guide/scrape-done.webp "Un scraping terminé, sur l’écran du bas")

## Meilleure couverture avec des clés gratuites (facultatif)

Trois sources demandent une clé gratuite à ton nom. Aucune n’est obligatoire ; chacune ajoute des visuels que les autres n’ont peut-être pas. LaunchBox, Miniatures libretro et HowLongToBeat n’en ont pas besoin.

<details>
<summary>Pourquoi Tandem ne peut pas avoir de clés intégrées</summary>

Ces services donnent des clés à une personne ou à un projet, et leurs conditions interdisent de les publier. Tandem est open source : une clé intégrée serait lisible par n’importe qui, partagée par tous les utilisateurs (un seul quota pour tout le monde) et vite révoquée. Alors chacun enregistre sa propre clé gratuite, ce qui lui donne aussi son propre quota.

</details>

### iiDB (clé API personnelle)

Ouvre **Paramètres › Bibliothèque et visuels › Configurer les sources › iiDB**, puis <kbd>A</kbd> sur **Obtenir une clé**. Connecte-toi à iiSU, copie la clé iiDB de ton profil et colle-la dans **Clé API**. Tandem vérifie l’accès et garde la clé chiffrée sur cet appareil. Pour la retirer, enregistre le champ vide.

iiDB récupère jaquettes, fonds, logos et captures pour les jeux reconnus ; les titres ambigus sont ignorés. Pour préférer ses visuels, remonte iiDB dans l’ordre des sources. Les modes de récupération et les visuels verrouillés fonctionnent comme d’habitude.

iiDB est la base de visuels de jeux d’iiSU : [iidb.iisu.network](https://iidb.iisu.network).

### SteamGridDB (clé gratuite, idéal pour PC et Switch)

Des jaquettes, bannières et logos faits par la communauté, associés par titre. Top pour les jeux PC et Switch : pour Switch et Switch 2, il demande d’abord ses jaquettes hautes en 600 × 900, pour que la boîte ressemble au vrai boîtier.

1. **Paramètres › Bibliothèque et visuels › Configurer les sources**, <kbd>A</kbd> sur **SteamGridDB**, puis <kbd>A</kbd> sur **Obtenir une clé**. Le navigateur ouvre [steamgriddb.com/profile/preferences/api](https://www.steamgriddb.com/profile/preferences/api) sur l’écran du haut. Connecte-toi avec un compte Steam.
2. Génère une clé API et copie-la (appui long dessus, **Copier**).
3. Reviens dans Tandem : quitte le navigateur avec Retour, ou choisis Tandem dans les applis récentes. La carte arrive sur **Utiliser la clé copiée (b63…)** : appuie sur <kbd>A</kbd>. Seuls les trois premiers caractères de la clé s’affichent, jamais plus.
4. Tandem teste la clé aussitôt : la carte doit dire « Trouvé : Super Mario Odyssey avec … bannières ».

Pas de navigateur sur la console ? Récupère la clé sur un ordi ou un téléphone, puis <kbd>A</kbd> sur **Clé API** et tape-la sur le clavier à l’écran. Si tu l’as copiée autrement, <kbd>R1</kbd> sur le clavier la colle.

![La carte de SteamGridDB : Compte gratuit et les trois étapes pour obtenir une clé à gauche, ce qu’elle fournit et envoie à droite, le champ Clé API sur Non défini, et Désactiver, Tester et OK.](../../site/assets/screenshots/guide/steamgriddb-card.webp "La carte SteamGridDB")

### ScreenScraper (facultatif, identifiants développeur requis)

ScreenScraper reconnaît le fichier du jeu lui-même par sa somme de contrôle, et a jaquettes, fanarts, logos, captures, aperçus vidéo et infos pour presque tous les systèmes. C’est la seule source qui demande plus qu’une simple clé :

1. **Obtenir une clé** sur sa carte ouvre [screenscraper.fr](https://www.screenscraper.fr) : crée-toi un compte gratuit.
2. Demande l’accès à l’API sur son forum (« Demande d’accès à l’API ») pour obtenir un **identifiant et un mot de passe développeur**. ScreenScraper les donne aux développeurs de logiciels, et les publier dans du code open source enfreindrait ses règles : Tandem ne peut donc pas en fournir.
3. Sur la carte ScreenScraper, remplis **ID développeur** et **Mot de passe dév** (sur le clavier, <kbd>R1</kbd> colle ce que tu as copié). Si tu veux, ajoute aussi **Ton identifiant** et **Ton mot de passe** (ton propre compte) : tu profites alors du quota quotidien de ton compte et de 4 requêtes en même temps au lieu du quota anonyme partagé.
4. Une fois les deux remplis, Tandem les teste tout seul ; **Tester** relance le test.

### IGDB (application Twitch gratuite)

La base de jeux de Twitch : jaquettes, illustrations, captures et infos, bien pour les jeux récents.

1. **Obtenir une clé** sur la carte IGDB ouvre [dev.twitch.tv/console/apps](https://dev.twitch.tv/console/apps) dans le navigateur. Connecte-toi (Twitch demande une connexion à deux facteurs).
2. **Register Your Application** : n’importe quel nom, URL de redirection OAuth `http://localhost`, catégorie « Application Integration », type de client « Confidential ».
3. Copie le **Client ID** et reviens dans Tandem : **Utiliser la clé copiée (gp7…) comme ID client** le remplit.
4. **Obtenir une clé** à nouveau, appuie sur **New Secret**, copie le **Client Secret**, reviens : **Utiliser la clé copiée (41v…) comme Secret client**. Tandem teste la paire aussitôt.

### HowLongToBeat (sans compte, désactivé tant que tu ne l’actives pas)

Le temps qu’il faut pour finir un jeu : histoire, histoire + extras et 100 %, affiché sur l’écran du bas à côté de ton temps de jeu. Il passe par la recherche du site lui-même plutôt que par une API officielle, donc il reste désactivé tant que tu n’appuies pas sur **Activer** sur sa carte ; si le site change, les scrapings le sautent simplement avec une note.

## Configurer les sources

Une seule fenêtre réunit toutes les sources : les activer et les désactiver, ajouter des clés, les tester et choisir l’ordre dans lequel elles sont interrogées.

**Paramètres › Bibliothèque et visuels › Configurer les sources** ouvre la fenêtre **Configuration des visuels et infos** (l’accueil du premier lancement a les mêmes sources à son étape Visuels et infos). Ces mêmes sources se retrouvent aussi sur l’écran de scraping, sous **Sources**.

| Dans la liste | Ce que ça fait |
| --- | --- |
| La croix | Passe d’une vignette à l’autre |
| <kbd>A</kbd> sur une source | Ouvre sa carte : ce qu’elle fournit, s’il faut un compte, où exactement obtenir une clé, et ce qu’elle envoie |
| <kbd>L1</kbd> / <kbd>R1</kbd> sur une source | L’interroge plus tôt ou plus tard : la vignette se déplace d’une place, et le curseur avec |
| <kbd>B</kbd> | OK |

**L’ordre.** Un scraping demande tout à la première source, puis à chaque suivante seulement ce qui manque encore. L’ordre par défaut est ScreenScraper, LaunchBox, IGDB, SteamGridDB, Miniatures libretro, HowLongToBeat, iiDB ; une source sans ses clés est tout simplement sautée, donc sans clé l’ordre revient en fait à LaunchBox, puis libretro.

<details>
<summary>Ce que montrent l’état et la carte d’une source</summary>

L’état d’une source : **Prête**, **Clé requise** (elle sera sautée), **Pas téléchargée** (LaunchBox), **✓ Ça marche** ou **✗ Test raté** après un test, **Téléchargement … %**, ou **Désactivée**.

Sur une carte : les étapes, ce qu’elle fournit et envoie, les champs de clé (chacun indique **Non défini**, **Facultatif** ou **Enregistré ✓**, ou montre ce que tu as tapé ; <kbd>A</kbd> le modifie), puis **Désactiver** / **Activer**, **Télécharger** (LaunchBox), **Obtenir une clé** (SteamGridDB, IGDB, ScreenScraper, iiDB), **Tester** et **OK**. Le bouton rempli, c’est l’étape suivante évidente : **Activer**, **Télécharger**, **Obtenir une clé** tant qu’une clé manque, ou **Tester** une fois les clés en place.

**Obtenir une clé** ouvre la page qui délivre la clé dans le navigateur par défaut, sur l’écran du haut. À ton retour, la carte est là où tu l’as laissée, sur la clé. Si ce que tu as copié ressemble à une clé de cette source (SteamGridDB : 32 caractères, 0–9 et a–f ; Twitch : 30 lettres et chiffres), **Utiliser la clé copiée (b63…)** s’affiche au-dessus des champs, sélectionné, et un seul appui l’enregistre. Il montre les trois premiers caractères de la clé, jamais plus, et un champ secret reste sur **Enregistré ✓**. Android peut signaler que Tandem a lu le presse-papiers : il ne le lit que sur une carte à laquelle il manque encore une clé, et au retour d’**Obtenir une clé**.

Une clé enregistrée est testée aussitôt, tapée ou copiée. **Tester** fait une vraie recherche d’un jeu très connu (jamais un des tiens) et affiche ✓ avec ce qu’il a trouvé, ou ✗ avec la raison : « Il faut une clé API », « Injoignable. Vérifie le Wi-Fi et réessaie », « Elle a répondu par une erreur (401) », etc.

</details>

## Lancer un scraping

Tu peux scraper toute la bibliothèque, un système ou un dossier, ou un seul jeu :

| Depuis | Scrape |
| --- | --- |
| **Paramètres › Bibliothèque et visuels › Scraper la bibliothèque** | L’écran de scraping, pour tous les systèmes ou un seul (<kbd>A</kbd> sur **Jeux** ouvre une grille de tes systèmes) |
| <kbd>Y</kbd> sur un système ou un de ses dossiers › **Scraper ces jeux** | L’écran de scraping, pour ce système ou ce dossier |
| <kbd>Y</kbd> › **Modifier le jeu** › **Trouver des visuels** | Ce jeu seul, tout de suite, avec tes réglages en mode Tout refaire (sans jamais remplacer les champs verrouillés). Toujours pour la jaquette, la bannière et le logo. Sélectionné sur un jeu auquel il en manque un ; la carte dit quelle source elle interroge, puis ce qu’elle a trouvé ou où elle a cherché en vain, avec **Autre nom…**, **Choisir parmi les résultats**, **Choisir une image** et **Configurer …** dessous quand rien n’est sorti (voir [Modifier un jeu](library.md#editing-a-game)) |
| <kbd>Y</kbd> › **Modifier le jeu** › **Visuels** › **Choisir parmi les résultats** | Montre ce que chaque source a pour ce jeu ; <kbd>L1</kbd> / <kbd>R1</kbd> passent de la jaquette à la bannière et au logo ; **Depuis cet appareil** ouvre le navigateur d’images de Tandem pour prendre une image à toi : ROMs, Visuels Tandem, Images, Téléchargements ou n’importe quel dossier, à la croix, avec **Appli Fichiers** et **Photos** à portée de bouton |

**Des visuels plus nets.** Tandem garde des images assez grandes pour la place qu’elles occupent : jaquettes jusqu’à 1024 pixels, bannières 2560, logos 1200, écrans titres et captures 1920 (tout l’écran du haut). Chez SteamGridDB, il prend d’abord les plus grandes grilles et bannières. Les visuels téléchargés par Tandem 0.11 ou avant étaient gardés plus petits (jaquette 640, bannière 1280) et ne sont pas re-téléchargés tout seuls : sur un tel jeu, **Trouver des visuels** dit quelles images peuvent maintenant être plus nettes (la pastille indique **Plus net**) et <kbd>A</kbd> les récupère à nouveau pour ce jeu. Les images que tu as choisies toi-même restent telles quelles. Pour beaucoup de jeux d’un coup, scrape-les en mode **Tout refaire**.

**Sur l’écran du bas**, une grande bannière passe en premier (recadrée sur sa partie la plus chargée), puis ce qui remplit l’écran avec netteté : une capture ou un écran titre en 16:9 l’emporte sur un petit bandeau de 1920 × 620, qui s’afficherait en fine bande, et entre images d’un même type, la plus grande gagne. Quand la meilleure reste trop petite pour remplir l’écran sans devenir floue, elle s’affiche en entier sur une copie floutée d’elle-même au lieu d’être agrandie. Pour choisir toi-même, prends une image pour chaque écran dans [Modifier le jeu › Visuels](library.md#the-pictures-on-the-screens).

![L’écran de scraping : Jeux sur Tous les systèmes, Compléter ce qui manque ou Tout refaire, puis les types de visuels en vignettes avec une vraie image tirée de tes jeux, cochées quand elles sont actives (Jaquette, Bannière, Logo), avec Écran titre désactivé ; à droite, 172 jeux à vérifier, dont 1 qui a besoin de visuels et 34 d’infos, une note sur le mode et Lancer le scraping.](../../site/assets/screenshots/guide/scrape-library.webp "Paramètres › Bibliothèque et visuels › Scraper la bibliothèque")

Les options de l’écran de scraping :

| Option | Par défaut | Ce que ça fait |
| --- | --- | --- |
| Jeux, Dossier | Tous les systèmes | Quels jeux : <kbd>A</kbd> ouvre une grille de tes systèmes avec leurs icônes, puis des dossiers de ce système |
| Mode | Compléter ce qui manque | Les deux côte à côte ; <kbd>◀</kbd> / <kbd>▶</kbd> passent de l’un à l’autre. **Compléter ce qui manque** : chaque jeu à qui il manque des visuels ou des infos reçoit juste ça. **Tout refaire** : récupère tout à nouveau et remplace. Dans les deux cas, ce que tu as choisi ou modifié à la main reste. À droite, le nombre de jeux qui ont besoin de visuels et d’infos |
| Visuels | Jaquette, Bannière, Logo, Capture de jeu | Une vignette par type, qui le montre sur un de tes jeux. Jaquette, Bannière, Logo et Capture de jeu sont toujours récupérés (leur vignette dit **Toujours récupéré**), comme avec **Trouver des visuels** ; <kbd>A</kbd> active ou désactive les extras : Écran titre, Vidéo (environ 3 Mo par jeu) et **Boîte physique** (scans de la vraie boîte et de sa tranche pour la vue Étagère, à part de ta jaquette) |
| Infos du jeu | Activé | Un interrupteur, puis une pastille pour chacune : Nom, Description, Genres, Développeur et éditeur, Année de sortie, Joueurs, Note et Durée de vie (HowLongToBeat) |
| Région et langue | celles de ton appareil | Quelles jaquette et description privilégier : les quatre régions côte à côte, les langues en grille |
| Sources | | Les sources dans l’ordre où elles sont interrogées, avec l’état de chacune. <kbd>A</kbd> ouvre **Configurer les sources**, le seul endroit pour les configurer et changer leur ordre |

<details>
<summary>Quel type de visuel s’affiche où</summary>

Sélectionne une vignette de visuel et la note à côté de **Lancer le scraping** dit ce qu’est ce type et où Tandem l’affiche :

| Type | Où il s’affiche |
| --- | --- |
| Jaquette | La couverture sur chaque carte de jeu, sur les rayons et avec les infos d’un jeu. La seule image que toutes les dispositions utilisent |
| Bannière | L’illustration large : derrière les infos d’un jeu sur l’écran du bas, le fond de Vedette et le visuel derrière un jeu sélectionné |
| Logo | Le nom du jeu dessiné, par-dessus la bannière sur l’écran du bas et dans Vedette, à la place du texte brut |
| Écran titre | Derrière un jeu sans bannière, et une des images parmi lesquelles l’écran du bas choisit |
| Gameplay | Une image figée de la partie : derrière un jeu sans bannière ni écran titre, et une des images parmi lesquelles l’écran du bas choisit. Elle ne bouge pas |
| Vidéo | Un court clip qui se lance sur la bannière peu après que tu sélectionnes un jeu, seulement si **Paramètres › Deux écrans › Visuels et vidéo › Aperçus vidéo** est activé |
| Boîte | De vrais scans de la face et de la tranche de la boîte, pour la vue Étagère et les jaquettes en forme de boîte |

</details>

**Lancer le scraping** le fait tourner en arrière-plan : avec deux écrans, la carte de progression est sur l’autre écran et tu peux continuer à naviguer ; la barre du haut affiche **✦ Scraping 12/40** où que tu sois. Un scraping se met en pause quand un jeu est au premier plan et reprend à ton retour. Sur l’écran de progression : **Arrêter**, **Pause** / **Reprendre**, **Continuer à naviguer** ; à la fin, **OK**, **Nouveau scraping** et **Ratés**.

<details>
<summary>Où sont enregistrées les images scrapées</summary>

Les images scrapées sont enregistrées dans `ROMs/downloaded_media/<system>/<kind>/`, nommées comme le fichier du jeu, la structure que lit ES-DE, et **Effacer les médias téléchargés** ne supprime que ce que Tandem a téléchargé. Plus de détails sur les fichiers, l’association et chaque source dans la [référence du scraping](../../../SCRAPING.md) ; ce que reçoit chaque source est dans [Confidentialité](privacy.md#what-is-sent-and-to-whom).

</details>

## Visuels des systèmes

Le scraping récupère des visuels pour tes **jeux**. Les **visuels des systèmes**, ce sont ceux des **systèmes eux-mêmes** : une photo de la console, son logo, un bandeau, un fanart ou un fond, une manette, le genre d’images que d’autres frontends montrent sur leurs écrans de systèmes. Comme le scraping, ils ne sont récupérés que quand tu le demandes.

> [!TIP]
> **De vrais visuels pour tous les systèmes :** **Paramètres › Apparence › Icônes des systèmes › Récupérer les visuels des systèmes**, puis **Vrais visuels** › **Photos de consoles**, **Logos** ou **Fonds en fanart**.

**Récupérer les visuels des systèmes** se trouve à trois endroits, et récupère pour tous les systèmes de ta bibliothèque ou pour un seul :

- **Paramètres › Apparence › Icônes des systèmes › Récupérer les visuels des systèmes** : tous les systèmes. Appuie à nouveau sur <kbd>A</kbd> pendant que ça tourne pour l’arrêter.
- **Paramètres › Bibliothèque et visuels › Scraper la bibliothèque**, tout en bas : **Visuels des systèmes › Récupérer les visuels des systèmes**, tous les systèmes.
- <kbd>Y</kbd> sur un système › **Modifier** › **Allure** › **Visuels** : **Depuis le web › Récupérer depuis le web** sur la page Icône, Bannière ou Titre, pour ce système seulement.

La ligne indique où ça en est (**12/40**), puis combien de systèmes ont des visuels ; un message signale le début et la fin. En données mobiles, il demande d’abord ; en mode privé, il ne se lance pas.

D’où ils viennent, dans l’ordre que préfère Tandem quand deux sources donnent le même type d’image :

| Source | Ce qu’elle donne à un système | Compte |
| --- | --- | --- |
| **ScreenScraper** | Wheel (logo), photo, illustration, manette, fanart, fond et marquee (bandeau) | Seulement si tu l’as configuré pour le scraping |
| **Wikimedia Commons** (via Wikidata) | Une photo de la console (la plupart sont les photos d’Evan-Amos, dans le domaine public) et son logo, détouré | Aucun |
| **IGDB** | Le logo de la plateforme | Seulement si tu l’as configuré pour le scraping |
| **RetroArch** | L’icône de système en couleur de RetroArch (CC BY 4.0, par libretro) | Aucun |

ScreenScraper et IGDB ne sont interrogés que s’ils sont activés et configurés dans **Configurer les sources**. L’index des jeux de LaunchBox n’a pas d’images des systèmes, et les miniatures libretro ne concernent que les jeux : aucun des deux n’est interrogé.

### Choisir

- **Pour tous les systèmes d’un coup :** **Paramètres › Apparence › Icônes des systèmes › Vrais visuels**. **Photos de consoles** met la photo de chaque console sur son icône (posée sur la couleur du système, jamais coupée ; une photo prise sur fond blanc perd le blanc autour) et sur sa bannière ; **Logos** met le logo sur l’icône et le fanart ou la photo sur la bannière ; **Fonds en fanart** met un fanart (sinon un fond, puis la photo) sur la bannière. Chacun utilise aussi le logo comme titre sur la bannière. Une photo de console n’est jamais masquée : là où le logo et la carte du nom se poseraient sur une bannière, l’autre écran les dispose plutôt autour de la console (le logo petit en haut, la console au milieu, la carte du nom dessous ; sur un écran large, la console d’un côté, le logo et le nom de l’autre), et la bannière au-dessus de la grille d’icônes place la console à l’opposé du nom. Les fonds continuent de remplir l’écran. Un système sans rien qui convienne garde ce qu’il avait. Un message propose **Annuler**, et **Désactivé** remet ce qu’il y avait avant : ta collection de visuels, les visuels du pack ou les icônes dessinées par Tandem, tous intacts.
- **Pour un seul système :** <kbd>Y</kbd> › **Modifier** › **Allure** › **Visuels**. Les pages Icône, Bannière et Titre ont un groupe **Depuis le web** avec chaque image récupérée pour ce système qui convient à la page, chacune montrée telle qu’elle s’affichera, et nommée selon ce qu’elle est et d’où elle vient (**Photo de la console · Wikimedia Commons**). La page Titre ne liste que les images qui peuvent flotter sur la bannière (logos et icônes). **Thème** revient au choix commun à tous les systèmes ; **Visuels du pack** tient ce système à l’écart.

L’ordre, du plus fort au plus faible : une image que tu as importée, puis le choix propre d’un système (une image du web, une collection de visuels ou **Visuels du pack**), puis **Vrais visuels** pour tous les systèmes, puis la [collection de visuels](themes.md#art-sets) pour tous les systèmes, puis les visuels du pack, puis l’icône dessinée par Tandem.

Les icônes sont rendues carrées sur la couleur du système, avec de la marge autour de l’image ; les bannières remplissent du 16:9 pour l’écran du haut avec la console gardée au centre, pour que l’écran du bas (qui montre le centre d’une bannière) l’ait en entier lui aussi ; les grandes images sont réduites (1920 pixels de large au plus pour les fonds, 1280 pour le reste).

<details>
<summary>Où sont enregistrés les visuels des systèmes, et ce qui voyage</summary>

- Les images sont enregistrées dans `ROMs/tandem/art/systems/<system>/`, nommées par source et par type (`wiki-photo.jpg`, `ss-logo.png`, `ra-icon.png`), avec à côté un `credits.json` qui dit d’où vient chacune, qui l’a faite et sous quelle licence, selon la source. ES-DE et Cocoon ne gardent les visuels des systèmes que dans leurs thèmes, il n’y a donc pas de structure commune à suivre. Ils sont listés avec tes autres téléchargements : **Effacer les médias téléchargés** les supprime aussi, et les systèmes reprennent alors ce qu’ils affichaient avant.
- L’icône et la bannière qui en sont tirées sont gardées dans le cache de Tandem et refaites au besoin.
- **Vrais visuels** est un réglage d’apparence (**Sauvegarde › Apparence**) ; le choix propre de chaque système est gardé avec la grille d’icônes (**Sauvegarde › Disposition et dossiers**). Ni les réanalyses ni **Icônes de** ne les changent. Une sauvegarde enregistre les choix, pas les images : après une restauration sur une autre console, récupère les visuels des systèmes là-bas.
- **Ils restent sur la console.** Les visuels des systèmes sont le travail d’autres personnes et les marques des fabricants : ils ne vont jamais dans un look partagé (ni les images, ni les choix), et Tandem n’en fournit aucun.

</details>

## Quand un scraping ne trouve rien

Trouve ce que tu vois dans la colonne de gauche ; celle de droite dit pourquoi et quoi faire.

| Ce que tu vois | Pourquoi, et quoi faire |
| --- | --- |
| « Le mode privé garde Tandem hors ligne : pas de scraping ni de recherche de visuels » | Le mode privé est activé, et il garde Tandem hors ligne. Désactive-le dans **Paramètres › Jeu et système › Confidentialité et masqués › Mode privé** (il demande ton code PIN), scrape, puis réactive-le |
| **Lancer le scraping** grisé, « Active au moins une source dans Sources » | Toutes les sources sont désactivées ou il leur manque leur clé. Active LaunchBox ou libretro, ou ajoute une clé |
| Les jeux Switch, Wii U ou PC ne reçoivent rien | Sans clé, seules LaunchBox et libretro sont interrogées, et libretro n’a rien pour ces systèmes. Si tu as choisi **Passer LaunchBox**, ou si son téléchargement a échoué, il ne restait personne à interroger : télécharge LaunchBox (plus haut) et relance un scraping, ou ajoute une clé SteamGridDB |
| Une source ne semble jamais interrogée | Elle n’a pas de clé (**Clé requise**), donc elle est sautée. Ajoute la clé sur sa carte et **Tester** |
| « LaunchBox a besoin de sa base » | Tu as sauté le téléchargement. **Paramètres › Bibliothèque et visuels › Configurer les sources › LaunchBox › Télécharger** |
| « Certains systèmes ne sont pas encore dans la base LaunchBox téléchargée ; retélécharge-la pour les ajouter » | Tu as ajouté un système après le téléchargement. Appuie sur **Retélécharger** sur la carte de LaunchBox |
| « Le quota quotidien de ton compte ScreenScraper est épuisé » ou « ScreenScraper a mis les recherches en pause » | Le quota de ScreenScraper. Le scraping continue avec les autres sources ; réessaie ScreenScraper demain, ou ajoute ton propre identifiant pour un plus gros quota |
| « … injoignable, je passe aux autres sources », « Pas de connexion Internet » | Pas de réseau, ou le service est en panne. Vérifie le Wi-Fi et relance |
| « Pour les infos, active LaunchBox, ScreenScraper ou IGDB » | libretro, SteamGridDB et HowLongToBeat ne donnent pas de descriptions |
| « Rien de neuf cette fois » | Avec **Compléter ce qui manque**, un jeu qui a déjà ses visuels et ses infos est sauté. Utilise **Tout refaire**, ou **Trouver des visuels** pour un seul jeu |
| Un jeu que tu as modifié garde ses anciens visuels ou son ancien nom | Tu l’as verrouillé en le modifiant, et un scraping ne remplace jamais ce que tu as choisi. Utilise <kbd>X</kbd> sur le champ dans **Modifier le jeu › Infos** pour le déverrouiller |
| Des jeux sont sautés | Les jeux masqués ne sont jamais envoyés nulle part. Réaffiche le jeu pour le scraper |
| **Introuvable** pour un jeu | Aucune source ne connaissait le titre. Renomme-le dans **Modifier le jeu › Infos** avec son vrai nom et **Trouver des visuels**, ou **Choisir une image** sur sa vignette de jaquette |
