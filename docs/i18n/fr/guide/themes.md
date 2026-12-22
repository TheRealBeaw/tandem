# Thèmes

Comment changer l’allure de Tandem : thèmes, dispositions de l’accueil, grille d’icônes, packs de thèmes, looks à partager, fonds d’écran, sons et musique. Tout se trouve dans l’appli **Thèmes** sur la grille de l’accueil, et dans **Paramètres › Apparence**, **Paramètres › Accueil et disposition** et **Paramètres › Son et musique**. Chaque changement s’applique tout de suite, avec un petit fondu.

## Thèmes intégrés

Tandem a trois thèmes bien à lui ; tout le reste vient des [packs de thèmes](#theme-packs).

- **Nuit pastel**, le thème par défaut
- **Papier**, un thème clair
- **Noir OLED**

N’importe quel thème peut profiter des bonus de Tandem : ses fonds animés (des pixels, un écran LCD, des cubes, un chapiteau lumineux, une route vers le soleil, une ferme, des torches et plus encore) sont tous disponibles comme fonds d’écran, et ses styles d’icônes de systèmes dessinées (pixel, néon, LCD, chrome, plastique, autocollant, gravé…) t’attendent dans **Style des icônes**. Avec un thème intégré, les vignettes des systèmes montrent les icônes dessinées par Tandem, sauf si **Paramètres › Apparence › Icônes de** choisit les visuels d’un pack, ou si une [collection de visuels](#art-sets) habille tous les systèmes.

**Retoucher un thème.** Tout ce qu’un thème règle peut être changé par-dessus dans **Paramètres › Apparence** :

- la **couleur d’accent**, dans laquelle le curseur brille aussi
- le **style du curseur** : lueur, contour, relief ou pulsation
- la **matière** : plein, verre dépoli ou contours
- le **fond d’écran** de chaque écran
- le **style des icônes** des systèmes et le **style d’animation**

**Réduire les animations** calme tout ça, et **Réinitialiser le look** revient au thème d’origine, en gardant tes boutons, tes écrans, tes sons et ta musique.

<details>
<summary>Pourquoi un accent pâle se voit quand même sur Papier</summary>

Quand l’accent que tu choisis serait difficile à voir sur le thème, Tandem le tire vers la couleur du texte du thème : un accent pâle reste donc visible sur un thème clair comme Papier.

</details>

## Collections de visuels

Pas besoin de pack pour avoir de beaux systèmes : Tandem dessine une **icône**, une **bannière** (la grande image sur l’autre écran) et un **logo** (le titre posé sur la bannière) assortis pour chaque système qu’il connaît, dans l’un de quatre styles. Choisis-en un dans **Paramètres › Apparence › Icônes des systèmes › Collection de visuels** ; le sélecteur montre chaque collection sur tes propres systèmes, bannière et logo en haut, icônes en bas.

<!-- Screenshot to add: site/assets/screenshots/guide/art-sets-picker.webp, the Art set picker with the four sets on the handheld's own systems. -->
<!-- Screenshot to add: site/assets/screenshots/guide/art-sets-bottom.webp, the bottom screen with a Neon Arcade hero and logo for a highlighted system. -->

| Collection | À quoi ça ressemble |
| --- | --- |
| **Pastel bonbon** | Un aplat de couleur douce avec des confettis et la console en autocollant blanc ; le nom en gros autocollant détouré. Plus doux sur un thème clair, plus profond sur un sombre |
| **Néon d’arcade** | Une nuit à la salle d’arcade : lignes de balayage, coucher de soleil rayé sur un sol quadrillé lumineux, la console en tubes de lumière et le nom en néon |
| **Cartouche en papier** | Une cartouche avec une étiquette en papier aux couleurs du système ; la bannière est une boîte imprimée avec des rayures, une trame et un coup de tampon, le nom sur une plaque de papier |
| **Mono tout en finesse** | Le contour fin de la console dans ta couleur d’accent, sur le fond du thème, le nom en capitales espacées. Suit le thème et l’accent |

Chaque image est dessinée par Tandem : la silhouette du *genre* d’appareil (une console à clapet, une console de salon, un disque, une borne…), les couleurs de la famille du système et son nom tout simple. Aucun logo, aucune jaquette, aucune photo de console n’est copié : tu peux partager tes captures d’écran sans crainte.

- **Un système, une autre collection.** <kbd>Y</kbd> sur un système › **Modifier** › **Allure** › **Visuels** : le studio propose les **Collections Tandem** pour ce système dans ses pages Icône, Bannière et Titre. La collection d’un système passe avant celle de tous les systèmes, et **Visuels du pack** garde les visuels du pack (ou l’icône dessinée par Tandem) pour ce système seulement. **Thème** le remet sur la collection de tous les systèmes.
- **Tes images d’abord.** Une image que tu importes comme icône, bannière ou logo d’un système s’affiche à la place de n’importe quelle collection, pour cette partie seulement.
- **Partout.** La grille, Vedette, l’écran du bas, la page Systèmes, la recherche et les autres menus affichent tous la collection.
- **Ou de vrais visuels.** Pour de vraies photos de consoles, des logos et des fonds plutôt que des dessins, récupère-les avec **Récupérer les visuels des systèmes** et choisis un style dans **Paramètres › Apparence › Icônes des systèmes › Vrais visuels** (ou une image par système sous **Depuis le web** dans son studio). Les vrais visuels passent avant la collection de tous les systèmes dès qu’un système a une image qui convient ; la collection propre à un système garde toujours le dernier mot. Ils restent sur la console et ne partent jamais dans un look partagé. Voir [Visuels des systèmes](scraping.md#system-art).

<details>
<summary>Où c’est rangé, et ce qui voyage</summary>

- La collection de tous les systèmes est un réglage d’apparence : elle est donc dans **Sauvegarde › Apparence** et dans un look partagé. Le choix propre à chaque système et tes images importées sont gardés avec la grille d’icônes (**Sauvegarde › Disposition et dossiers**) ; les images elles-mêmes vivent dans `ROMs/tandem/art/folders/`.
- Un look partagé n’emporte que les noms des collections, pour tous les systèmes et pour ceux qui ont la leur. Tes images importées ne quittent jamais la console.
- Les images sont dessinées sur la console la première fois qu’on en a besoin (un instant par système) et gardées dans le cache de Tandem, puis redessinées quand le thème passe du clair au sombre (et pour Mono tout en finesse, quand l’accent change). Vider le cache, c’est juste les faire redessiner. Les réanalyses et **Icônes de** n’y touchent pas.

</details>

## Dispositions de l’accueil

La galerie de dispositions, en haut de **Paramètres › Accueil et disposition**, choisit l’allure de ton écran d’accueil. Essaie-les toutes : revenir en arrière ne prend qu’un appui. Encore plus rapide : <kbd>Start</kbd> › **Disposition** essaie chacune en direct sur ton accueil, avec sa taille à côté, et <kbd>B</kbd> remet celle que tu avais (voir [Changer de disposition](controls.md#switching-layouts)).

| Disposition | Ce que c’est |
| --- | --- |
| **Rayons** | Continuer à jouer, tes systèmes et tes collections sur des rayons, les boîtiers à leur vraie forme ; <kbd>L1</kbd> / <kbd>R1</kbd> pour changer de rayon |
| **Bibliothèque** | Tous tes jeux dans une seule liste rapide, avec filtres, ordres et Trouver, la fiche à côté ([en savoir plus](#library)) |
| **Carrousel** | Le cinéma : un jeu à la fois, son visuel sur tout l’écran et sa boîte qui se retourne pour montrer son dos ([en savoir plus](#carousel)) |
| **Console** | Un tableau de bord : des onglets Continuer, Systèmes et Collections, le jeu sélectionné en grand sur son visuel, une rangée par onglet ([en savoir plus](#console)) |
| **Grille d’icônes** | Systèmes, dossiers, applis Android et applis de Tandem en grandes vignettes, avec un dock en bas ([en savoir plus](#the-icon-grid)) |
| **Orbite** | L’accueil maison de Tandem : un anneau d’icônes rondes surmonté d’un éventail de jeux ([en savoir plus](#orbit)) |
| **Vedette** | Le visuel d’un jeu sur tout l’écran, avec un bandeau de jaquettes ([en savoir plus](#spotlight)) |
| **Scène** | Une page par groupe, une rangée de jaquettes sur chacune, le visuel du jeu sélectionné derrière ; <kbd>L1</kbd> / <kbd>R1</kbd> font glisser les pages ([en savoir plus](#stage)) |
| **Prism** | Parcourez les catégories à l’horizontale et leur contenu à la verticale ([en savoir plus](#prism)) |

**Dans un système ou une collection**, les jeux s’affichent en grille, en liste, en carrousel, en tranches sur une bibliothèque (**Étagère**) ou en cartouches dans un boîtier (**Boîtier**). Chaque disposition de l’accueil les ouvre à sa façon (Rayons sur une étagère, Carrousel en carrousel, Bibliothèque en liste, Console dans le [monde](#console) du système, les autres en grille) et retient ce que tu choisis pour elle avec **Les dossiers s’ouvrent en** ; tu peux aussi passer de l’un à l’autre avec la pastille de vue dans la barre du haut (**▦ Grille** ; à côté de **Trier** dans l’en-tête quand les dossiers s’ouvrent en pop-up). Tu choisis aussi la taille de la grille, la forme des cartes (arrondie, carrée, ronde, jaquette haute ou large) et l’affichage des titres.

### Prism

Choisissez un système et appuyez sur <kbd>A</kbd> pour voir ses jeux. Montez ou descendez puis appuyez sur <kbd>A</kbd> pour jouer. Passez d’un système à l’autre avec gauche ou droite. Prism garde votre position dans chacun.

Si disponibles, l’image et le logo du jeu sélectionné s’affichent. Appuyez sur <kbd>B</kbd> pour retrouver les systèmes et le fond du thème. La dernière option de la liste ouvre la vue habituelle des dossiers.

### La grille d’icônes

La grille d’icônes, c’est l’accueil qui ressemble le plus au menu d’une console : de grandes vignettes que tu ranges toi-même.

![La grille d’icônes dans le thème par défaut Nuit pastel : des icônes de systèmes arrondies sur trois rangées et un dock avec les applis de Tandem.](../../site/assets/screenshots/home-top.webp "La grille d’icônes en Nuit pastel, le thème par défaut")
![La carte titre de Super Mario 3D Land sur l’écran du bas : le visuel du jeu sur tout l’écran, son logo devant.](../../site/assets/screenshots/game-art-bottom.webp "La carte titre du jeu sélectionné sur l’autre écran")

- **Taille :** **Taille des icônes** (de 5 à 9 par ligne), ou **Rangées d’icônes** fixé de 1 à 5 (de 1 à 3 sur l’écran du bas). <kbd>L1</kbd> / <kbd>R1</kbd> changent la taille directement sur la grille.
- **Défilement** horizontal, par pages, ou vertical ; plus l’arrondi des icônes (de Net à Cercle, en direct ; une vignette peut garder le sien, voir [Coins](controls.md#corners)), l’espace entre les icônes et les noms sous les icônes.
- **Des dossiers** à toi : <kbd>Y</kbd> sur une vignette › **Modifier** › **Organiser** › **Déplacer vers un dossier…**. Les dossiers s’ouvrent en pop-up ou en page entière, et tu peux [relooker chacun d’eux](#folder-design). <kbd>Y</kbd> soulève une vignette sur place avec **Ouvrir** et **Modifier** à côté ; maintenir <kbd>Y</kbd> l’attrape pour la déplacer (voir [le soulèvement](controls.md#y-on-the-icon-grid-the-lift)).
- **Les cases vides** se trouvent après la dernière icône et partout où une icône a été retirée. <kbd>A</kbd> ou <kbd>Y</kbd> sur l’une d’elles ouvre une petite carte avec Pip (Nouveau ›, Trier ›, Rechercher, Modifier la grille ›, Paramètres) pour créer un dossier ou ajouter quelque chose juste là, et tu peux y poser les icônes que tu déplaces. <kbd>Start</kbd> › **Trier** › **Accueil : boucher les trous** (ou <kbd>Y</kbd> sur une case vide › **Trier ›** › **Ranger**) les fait disparaître. Voir [Commandes](controls.md#empty-spots).
- **L’autre écran** met en vedette la vignette sélectionnée, ou affiche les infos classiques. Un jeu sélectionné a droit à sa carte titre, comme les bannières du menu de la 3DS.
- <kbd>X</kbd> **inverse les écrans** ici et sur Orbite (Vedette, Carrousel, Scène et Bibliothèque s’en servent pour autre chose, voir plus bas ; les autres accueils lancent la recherche). Pour que <kbd>X</kbd> recherche toujours, ou inverse toujours, passe par **Paramètres › Commandes**.

<details>
<summary>Ce qu’il y a sur la carte titre d’un jeu</summary>

Le visuel du jeu couvre tout l’écran : son visuel principal s’il en a un, sinon un écran titre ou une capture de jeu, sinon la boîte, recadrée sur la partie la plus riche de l’image. Son logo apparaît d’un coup et se balance avec un reflet de temps en temps, et une ligne d’infos discrète (système, année, genre, note) et quelques lignes de sa description le présentent en bas à gauche. Seul son statut de jeu garde une pastille.

</details>

### Orbite

Orbite, c’est l’accueil maison de Tandem : tes systèmes, puis tes collections, puis les applis de Tandem tournent sur un anneau d’icônes rondes dans le bas de l’écran du haut, comme des planètes vues d’un peu au-dessus.

- **L’orbite.** Les orbes glissent sur un anneau doucement lumineux vu en perspective. L’orbe sélectionné est devant, le plus bas et le plus gros, avec son nom et une ligne d’infos dessous (« 132 jeux · 3 en cours ») ; les autres rapetissent et s’assombrissent en partant vers l’arrière, et l’anneau prend la couleur de l’orbe sélectionné. Maintenir <kbd>◀</kbd> ou <kbd>▶</kbd> le fait tourner d’un seul glissement fluide.
- **Les jaquettes.** À l’intérieur de l’anneau, les jeux du système ou de la collection sélectionnés se dressent en rangée de jaquettes sur un sol éclairé : celui auquel tu as joué en dernier au milieu, en plus grand, puis les plus récents et les plus joués, plus petits et légèrement tournés. Le nom sous l’orbite suit le curseur : sur une jaquette, il donne le nom du jeu. L’orbe **Toutes les applis** montre les applis de ton dock, et les applis de Tandem (Galerie, Journal…) montrent ce qu’elles sont.
- **La carte Continuer**, à l’écart à gauche des jaquettes, contient le jeu lancé en ce moment, marqué **Reprendre** (elle change dès qu’un jeu démarre ou se ferme), sinon le dernier jeu auquel tu as joué, où que ce soit.
- **Le dock**, une rangée discrète d’icônes d’applis rondes sous l’orbite, s’allume quand tu descends dessus ; l’icône sélectionnée affiche son nom.

| Touche | Sur l’orbite | Sur les jaquettes, la carte Continuer ou le dock |
| --- | --- | --- |
| <kbd>◀</kbd> / <kbd>▶</kbd> (ou le stick gauche) | Fait tourner l’orbite ; maintiens pour la parcourir à toute vitesse | Se déplace (<kbd>◀</kbd> depuis la jaquette la plus à gauche rejoint la carte Continuer) |
| <kbd>▲</kbd> / <kbd>▼</kbd> | <kbd>▲</kbd> vers les jaquettes (ou la carte Continuer), <kbd>▼</kbd> vers le dock | Retour à l’orbite |
| <kbd>A</kbd> | Ouvre le système, la collection ou l’appli | Lance le jeu (un jeu déjà lancé revient là où il en était), ouvre l’appli |
| <kbd>B</kbd> | Revient au premier orbe | Retour à l’orbite |
| <kbd>Y</kbd> | Le menu d’affichage du système ou de la collection | Le menu du jeu, ou les options de l’appli. Sur un jeu encore lancé, appuie deux fois pour le fermer (un appui long sur la carte Continuer ouvre le menu du jeu) |
| <kbd>L1</kbd> / <kbd>R1</kbd> | Tourne l’anneau d’un orbe | Pareil, et retour à l’orbite |
| <kbd>L2</kbd> / <kbd>R2</kbd> | Saute au premier système, à la première collection ou appli d’avant ou d’après | <kbd>L2</kbd> une page plus haut, <kbd>R2</kbd> le panneau latéral |
| <kbd>X</kbd> | Inverse les deux écrans (comme sur la grille d’icônes ; **Paramètres › Commandes › Bouton X** le change) | |

<kbd>Start</kbd>, les réglages rapides (maintiens <kbd>Start</kbd>) et le panneau latéral (<kbd>R2</kbd> hors de l’anneau) marchent comme sur tous les accueils. L’autre écran montre le système, la collection ou le jeu sélectionné comme d’habitude (**Paramètres › Deux écrans › Autre écran**).

**Réglages d’Orbite.** Deux lignes de **Paramètres › Accueil et disposition › Écran d’accueil** la façonnent quand Orbite est active : **Sur l’orbite** (systèmes, collections et applis ; systèmes et collections ; ou systèmes seulement) et **Carte Continuer**.

<details>
<summary>Tactile, jeux masqués et Réduire les animations</summary>

- **Au doigt :** fais glisser l’orbite pour la faire tourner (un petit coup sec l’envoie plus loin), touche un orbe pour l’amener devant, et touche l’orbe de devant pour l’ouvrir. Un appui long fait la même chose que <kbd>Y</kbd>.
- **Les jeux et systèmes masqués** restent hors de l’orbite et de l’éventail, sauf si les jeux masqués sont affichés.
- **Avec Réduire les animations**, l’orbite va droit à chaque orbe sans tourner.

</details>

### Vedette

Vedette, c’est l’accueil calme, où le jeu passe avant tout : le visuel du jeu sélectionné remplit l’écran, et un bandeau de jaquettes te laisse choisir le suivant.

- **Le visuel**, c’est l’illustration principale du jeu, sinon une capture, sinon sa jaquette floutée. Il s’affiche en entier au-dessus du texte et se fond doucement dans le fond du thème sous le bandeau.
- **Le bandeau** de jaquettes descend sur un côté, le jeu sélectionné un peu au-dessus du milieu, moitié plus grand que les autres et cerclé, son nom en entier dessous (sur deux lignes s’il est long), les suivants en dessous, et le nom de son groupe au-dessus (un système, une collection, ou Applis). Toutes les jaquettes d’un groupe ont la même forme : le bandeau forme une colonne bien régulière.
- **Le côté du jeu** occupe le reste de l’écran. Son logo (ou son nom) se dresse sur le visuel, avec jusqu’à trois de ses captures à côté. En dessous, le texte est posé à même le visuel, qui s’assombrit et se fond doucement dans le fond du thème un peu au-dessus du début du texte (sur un thème clair, il pâlit) : tout reste lisible, quelle que soit l’image. On y trouve une ligne d’infos discrète (système, année, note), son histoire avec ses **infos** à côté (ses genres, développeur, éditeur, joueurs, chacun en entier), et ce que tu y as joué : temps, dernière partie, sessions, statut et succès, selon ce qu’il y a. Les boutons et le temps de jeu tiennent toujours ; une longue histoire leur cède des lignes. Un jeu sans histoire explique comment en obtenir une.
- **L’écran du bas** appartient aussi au jeu : son visuel remplit l’écran, avec son logo, une ligne d’infos, son temps de jeu et sa description.

![Vedette sur Blue Prince, dans le groupe PC : le bandeau de jaquettes à gauche avec celle sélectionnée en grand et nommée, le visuel derrière, et sur le visuel lui-même son logo, deux captures, une ligne d’infos, l’histoire, les infos et le temps de jeu.](../../site/assets/screenshots/guide/spotlight-layout.webp "Vedette")

<kbd>L1</kbd> / <kbd>R1</kbd> passent d’un groupe à l’autre : chaque système qui a des jeux, puis les collections (Joués récemment, avec ton dernier jeu en haut, Favoris, Les plus joués et les tiennes), puis Applis, celles de Tandem et de ton dock. Un jeu encore ouvert a un point menthe sur sa jaquette et affiche Reprendre.

| Touche | Action |
| --- | --- |
| <kbd>▲</kbd> / <kbd>▼</kbd> | Se déplace dans le bandeau ; maintiens pour défiler vite (ça accélère au fil de l’appui). Avec l’histoire ouverte, la fait défiler |
| <kbd>A</kbd> | Lance le jeu (ou le reprend), ouvre l’appli |
| <kbd>Y</kbd> | Le menu du jeu, ou les options de l’appli |
| <kbd>X</kbd> | Toute l’histoire, qui défile ; <kbd>X</kbd> à nouveau (ou <kbd>B</kbd>) la ferme |
| <kbd>R3</kbd> | Toute l’histoire dans une liseuse rien qu’à elle (voir [Longues histoires](controls.md#long-stories)) |
| <kbd>▶</kbd> (<kbd>◀</kbd> avec le bandeau à droite) | Rien que le visuel : le bandeau et le panneau s’effacent ; n’importe quel bouton les fait revenir |
| <kbd>L1</kbd> / <kbd>R1</kbd> | Le groupe d’avant ou d’après, depuis son début |
| <kbd>B</kbd> | Retour en haut du bandeau ; depuis le haut, retour à Joués récemment |

**Réglages de Vedette.** Trois lignes de **Paramètres › Accueil et disposition › Écran d’accueil** la façonnent quand Vedette est active :

- **Bandeau de jaquettes :** à gauche ou à droite ; toute la disposition passe en miroir.
- **Fond de la vedette :** le visuel, la jaquette floutée, ou juste la couleur du thème.
- **Mouvement de la vedette :** le visuel dérive et zoome tout doucement (jamais avec **Réduire les animations**).

<details>
<summary>L’histoire qui défile, le tactile et le bouton X</summary>

- **Une longue histoire défile toute seule :** reste quelques secondes sur le jeu et elle glisse lentement jusqu’à la fin, attend, puis remonte en haut. N’importe quel bouton l’arrête ; avec **Réduire les animations**, elle ne bouge pas (<kbd>X</kbd> l’ouvre toujours en entier).
- **Au doigt :** touche une jaquette pour la sélectionner et touche-la encore pour jouer ; fais glisser le bandeau pour le faire défiler (un petit coup sec l’envoie plus loin) ; un appui long fait la même chose que <kbd>Y</kbd>. Touche le nom du jeu ou son histoire pour ouvrir ou fermer l’histoire, et touche le visuel pour ne voir que lui.
- **Le réglage du bouton X :** si tu règles **Paramètres › Commandes › Bouton X** pour inverser partout ou pour rechercher, <kbd>X</kbd> fait pareil ici aussi, et l’histoire s’ouvre au doigt.

</details>

### Scène

Scène est horizontale dans les deux sens : chaque groupe est une page à part, et chaque page est une rangée de jaquettes.

- **Les pages :** Continuer (le jeu lancé en ce moment et tes dernières parties) d’abord, puis chaque système qui a des jeux, chaque collection, et les applis. <kbd>L1</kbd> / <kbd>R1</kbd> font sortir toute la page du côté où tu as appuyé et entrer la suivante, en atterrissant sur le dernier jeu où tu étais (sinon ta dernière partie, sinon le premier).
- **La rangée** de jaquettes court en bas : la jaquette sélectionnée est plus grande et cerclée de la couleur du curseur, un jeu lancé porte un point menthe, et une fois passé le premier tiers, la rangée défile pour que le curseur reste en place. La rangée d’un système ou d’une collection se termine par **Tout voir**, qui l’ouvre.
- **Le jeu** prend tout le fond (son visuel principal, qui bouge doucement si **Visuels animés** est activé, et monte jusque sous la barre du haut), avec son logo, une ligne de faits, son histoire et son temps de jeu au-dessus de la rangée. Quand la place manque (grandes jaquettes), l’histoire s’efface d’abord, puis le logo rétrécit ; le temps de jeu reste toujours. Une histoire plus longue que ses lignes défile toute seule quand tu restes sur le jeu, et <kbd>R3</kbd> ou un appui dessus la lit en entier (voir [Longues histoires](controls.md#long-stories)).
- **Le bandeau** de noms courts en haut montre où tu en es parmi les pages ; le nom du groupe et sa taille sont en bas à gauche, ce que font <kbd>A</kbd> et <kbd>Y</kbd> en bas à droite.
- **L’écran du bas** montre le jeu comme sur toutes les dispositions ; quand tu tournes la page, il affiche d’abord un instant la carte du groupe.

![Scène sur la page Nintendo 3DS : le bandeau des groupes en haut, le logo et les infos de Captain Toad: Treasure Tracker sur son visuel, une rangée de jaquettes 3DS, et A Jouer, Y Options, X Trouver.](../../site/assets/screenshots/guide/stage.webp "Scène")

![Trouver sur la page Nintendo 3DS de Scène : « mar » tapé sur le clavier de la croix directionnelle, 16 jeux Mario trouvés, A J’y vais.](../../site/assets/screenshots/guide/stage-find.webp "X sur Scène : Trouver dans Nintendo 3DS")

| Touche | Action |
| --- | --- |
| <kbd>◀</kbd> / <kbd>▶</kbd> | Se déplace dans la rangée ; maintiens pour défiler vite (de plus en plus vite). S’arrête aux bouts |
| <kbd>L1</kbd> / <kbd>R1</kbd> | La page d’avant ou d’après, en boucle, depuis n’importe où sur l’accueil |
| <kbd>L2</kbd> / <kbd>R2</kbd> | La lettre d’avant ou d’après dans la rangée (dans une rangée courte, sa première ou sa dernière jaquette) |
| <kbd>▲</kbd> | Monte sur le bandeau : <kbd>◀</kbd> / <kbd>▶</kbd> y tournent les pages, <kbd>A</kbd> ou <kbd>▼</kbd> redescend ; <kbd>▲</kbd> encore rejoint la barre du haut |
| <kbd>▼</kbd> | Le dock |
| <kbd>A</kbd> | Joue (ou reprend), ouvre **Tout voir** ou l’appli |
| <kbd>Y</kbd> | Le menu du jeu ; sur un jeu lancé, appuie deux fois pour le fermer |
| <kbd>B</kbd> | Retour à la première jaquette ; de là, à Continuer |
| <kbd>Select</kbd> | Surprends-moi : glisse jusqu’à la page du jeu et atterrit dessus |
| <kbd>X</kbd> | **Trouver** sur cette page : le clavier de recherche et les filtres, sur les jeux de cette page seulement ; <kbd>A</kbd> sur un résultat t’y emmène ici au lieu de le lancer (avec **Paramètres › Commandes › Bouton X** sur **Inverser partout**, il inverse les écrans) |

**Réglages de Scène.** Trois lignes de **Paramètres › Accueil et disposition › Écran d’accueil** la façonnent quand Scène est active : **Pages de la Scène** (systèmes, collections et applis ; systèmes et collections ; ou systèmes seulement), **Taille des jaquettes** (petite, moyenne, grande ; <kbd>L2</kbd> / <kbd>R2</kbd> quand tu essaies les dispositions depuis <kbd>Start</kbd>) et **Fond de la Scène** (le visuel, la jaquette floutée, ou la couleur du thème). Au doigt, glisse sur le côté pour tourner la page, touche une jaquette pour la sélectionner et encore pour jouer, touche un nom dans le bandeau pour y aller. Avec **Réduire les animations**, les pages passent en fondu au lieu de glisser.

### Carrousel

Carrousel, c’est le cinéma : un jeu à la fois. Son visuel principal remplit l’écran, sa boîte trône au milieu d’une bobine de boîtes qui tourne, et son logo et ses infos sont posés dessous.

- **Des bobines, pas des dossiers.** La bobine, c’est toujours des jeux. <kbd>L1</kbd> / <kbd>R1</kbd> la font passer à la bobine suivante, dont le nom s’affiche dans le bandeau au-dessus : **Récents** (tes dernières parties), **Tous les jeux**, chaque système, puis chaque collection. Une nouvelle bobine commence sur son premier jeu. Touche un nom dans le bandeau pour y aller.
- **Le dos de la boîte.** <kbd>X</kbd> retourne la boîte : son histoire, son année, son créateur, ses genres et ses joueurs, deux captures et ce que tu y as joué. <kbd>X</kbd> ou <kbd>B</kbd> la remet à l’endroit ; passer à un autre jeu aussi. Une longue histoire défile toute seule au dos, et <kbd>R3</kbd> ou un appui dessus la lit en entier.
- <kbd>A</kbd> lance le jeu, <kbd>Y</kbd> ouvre ses options, <kbd>▼</kbd> rejoint le dock.

![Carrousel sur la bobine Récents : la boîte de Mario Kart 8 au milieu, les boîtes de chaque côté qui se détournent, son visuel derrière, les bobines Récents, Tous les jeux et les systèmes au-dessus, son logo et ses infos en dessous.](../../site/assets/screenshots/guide/carousel.webp "Carrousel")

![Carrousel avec la boîte retournée : le nom, les infos, l’histoire, une capture et le temps de jeu au dos, et X Face avant.](../../site/assets/screenshots/guide/carousel-back.webp "Le dos de la boîte")

### Bibliothèque

Bibliothèque, c’est la vue des pros, pour les grosses collections : tous tes jeux dans une seule liste, filtrée et triée à ta façon. (Cette disposition s’appelait autrefois Liste ; **Liste** reste l’une des vues dans un système ou une collection.)

- **Les filtres** en haut : système, genre, décennie, note, statut, joués et favoris. <kbd>▲</kbd> depuis le premier jeu les atteint ; <kbd>A</kbd> sur l’un d’eux liste ses valeurs. Ce sont les filtres de la recherche : ce que tu règles ici est réglé là-bas aussi.
- **Les ordres** : <kbd>L1</kbd> / <kbd>R1</kbd> passent par nom, joués récemment, les plus joués, année, note, ajoutés récemment et système. La valeur au bout de chaque ligne suit l’ordre : temps de jeu, date de dernière partie, année ou note.
- <kbd>L2</kbd> / <kbd>R2</kbd> sautent à la lettre d’avant ou d’après (par nom ; par dix jeux dans les autres ordres). <kbd>X</kbd> te laisse taper pour trouver un jeu parmi ceux affichés, et <kbd>A</kbd> sur un résultat t’y emmène dans la liste.
- **Le panneau** à côté de la liste montre le jeu sélectionné : son visuel et son logo, son système, son année, son créateur, ses genres et ses joueurs, son histoire (qui défile toute seule quand elle est longue ; <kbd>R3</kbd> ou un appui la lit en entier) et ce que tu y as joué.

![Bibliothèque triée par Les plus joués : 192 jeux, les puces de filtre, une liste de jeux qui finissent chacun par leur temps de jeu, et le visuel, les infos et l’histoire de Chants of Sennaar à côté.](../../site/assets/screenshots/guide/library.webp "Bibliothèque")

### Console

Console est un tableau de bord. Des onglets en haut nomment les sections de l’accueil : **Continuer**, **Systèmes** et **Collections**. Le jeu ou le système sélectionné parle pour lui-même : son visuel principal remplit l’écran derrière, le système d’un jeu s’affiche à côté des onglets avec un point à sa couleur (Super Nintendo), et son logo ou son nom s’affiche en grand au-dessus d’une ligne d’infos. Pas d’histoire ici : <kbd>R3</kbd> la lit, et sur deux écrans, les infos de l’autre la racontent.

- **Une rangée par onglet** court en bas. Sur Continuer, tes dernières parties, de la plus récente à la plus ancienne, toutes les jaquettes de la même taille (seule celle sélectionnée grandit) ; sur Systèmes et Collections, chacun est une vignette à sa couleur avec un éventail de ses jaquettes.
- <kbd>L1</kbd> / <kbd>R1</kbd> passent à l’onglet d’avant ou d’après, depuis n’importe où sur l’accueil. <kbd>◀</kbd> / <kbd>▶</kbd> se déplacent dans la rangée et continuent dans l’onglet suivant une fois au bout : la croix seule suffit pour tout atteindre.
- Touche un onglet pour y aller ; un jeu encore ouvert a un point menthe.

**Un jeu encore lancé** t’accueille. Quand tu reviens sur Tandem, tu atterris sur sa carte, la première de Continuer (ou la première de Récents dans le monde de son système, quand ce monde est ouvert), et elle montre qu’il tourne : un point menthe qui pulse sur la carte et à côté de l’onglet Continuer, et à la place des infos, **En pleine partie** avec le temps depuis lequel il est ouvert, qui défile, et l’émulateur qui le fait tourner. Dessous, ses deux boutons : <kbd>A</kbd> **Reprendre** le ramène tout de suite, <kbd>Y</kbd> **Fermer le jeu** le ferme. La fermeture demande confirmation une fois, dans le bouton lui-même : le premier <kbd>Y</kbd> le change en **Encore pour fermer** avec une ligne qui se vide en quatre secondes, et la carte affiche **On ferme ?** ; un second <kbd>Y</kbd> dans ce délai ferme le jeu, tout le reste le laisse tranquille. Les deux boutons se touchent aussi au doigt. Un appui long sur la carte ouvre les options du jeu (avec **Fermer le jeu** sous Reprendre), jamais Fermer. L’écran du bas montre la même chose : l’image du jeu avec **En jeu** et le temps, et <kbd>Y</kbd> Fermer, qui demande de la même façon.

![Console avec Pokémon Émeraude encore lancé : En pleine partie, 4:53 de jeu dans RetroArch, A Reprendre et Y Fermer le jeu dans la bannière, un point à côté de Continuer et ▶ 1 ouvert dans la barre du haut.](../../site/assets/screenshots/guide/console-running.webp "Un jeu encore lancé")

**Les mondes des systèmes.** <kbd>A</kbd> sur un système transforme toute la Console en monde de ce système : le sol prend la couleur du système, son visuel remplit le fond, son logo (ou son nom) trône en haut de l’écran, et les onglets deviennent les siens : **Récents**, **Les plus joués**, **Tous les jeux** et **Plus** (ses dossiers, **Options du système** avec l’émulateur, et **Tous les jeux, en page**). <kbd>L1</kbd> / <kbd>R1</kbd> passent de l’un à l’autre, <kbd>B</kbd> revient à Systèmes sur le même système. Un monde s’ouvre sur **Récents** dès que tu y as joué ; **Paramètres › Accueil et disposition › Affichage des jeux › Les systèmes s’ouvrent sur** le fait ouvrir sur **Tous les jeux**, ou **Là où je m’étais arrêté** (l’onglet où tu étais la dernière fois). Continuer reste sur la Console elle-même, tous systèmes confondus. Pour ouvrir plutôt les systèmes en page, règle **Les dossiers s’ouvrent en** sur une autre vue quand Console est ta disposition.

![Le monde de la Nintendo 3DS sur Console : son nom en haut, ses onglets Récents, Les plus joués, Tous les jeux et Plus, le logo et les infos de Captain Toad: Treasure Tracker sur son visuel, une rangée de jaquettes 3DS, et B Systèmes.](../../site/assets/screenshots/guide/console-world.webp "Le monde d’un système")

![Console sur Continuer : les onglets en haut, le logo et les infos de Captain Toad: Treasure Tracker sur son visuel, une rangée de jeux récents sur 3DS, Wii U, PC et DS, toutes les jaquettes de la même taille, et le dock.](../../site/assets/screenshots/guide/console.webp "Console")

### Relooking des dossiers

Donne à n’importe quel dossier, système, collection ou genre de la grille d’icônes une allure bien à lui : <kbd>Y</kbd> dessus › **Modifier** › **Allure**, puis **Visuels**, **Couleur**, **Bannière** ou **Logo**. Chacun ouvre le studio de visuels directement sur la bonne page ; **Carte du nom**, **Forme**, **Coins** et **Cadre de jaquette** se changent sur place, dans l’écran de modification (voir [Commandes](controls.md#the-edit-screen)).

1. Les pages du studio (**Icône**, **Couleur**, **Bannière**, **Titre**) sont des onglets en haut ; <kbd>L1</kbd> / <kbd>R1</kbd> passent de l’une à l’autre.
2. **Importer ton image** vient en premier, une carte en travers de la page qui indique chaque type d’image accepté et sa taille ; puis les choix, par groupes : ce qui est fait à partir du contenu du dossier, jaquettes et icônes (ou visuels de jeux), les pictogrammes de Tandem, les emoji et tes images.
3. Sélectionne un choix pour le prévisualiser à côté de la grille et sur l’autre écran ; <kbd>A</kbd> le garde et te ramène à l’écran de modification, <kbd>B</kbd> revient sans rien changer. Chaque choix est enregistré dès que tu le fais.

| Partie | Choix |
| --- | --- |
| Icône | **Thème** (les visuels du pack, sinon ceux dessinés par Tandem), pour un système l’une des [Collections Tandem](#art-sets), une image récupérée **Depuis le web** ([Visuels des systèmes](scraping.md#system-art)), la jaquette d’un jeu ou l’icône d’une appli qu’il contient, une **Mosaïque** de quatre jaquettes, un **Éventail** de trois, un look **Genre** (son pictogramme sur un badge par-dessus un éventail de jaquettes), un pictogramme de Tandem ou un emoji sur la couleur du dossier, ou une image |
| Couleur | **Thème**, **D’après les visuels** (la couleur principale de l’image de l’icône), ou une pastille. Elle colore la vignette, son anneau de sélection et le dégradé sur l’autre écran |
| Bannière | **Thème** (la bannière du pack ; un dossier de jeux prend celle de son jeu favori ou le plus joué), pour un système la bannière d’une collection Tandem ou un fond ou une photo récupérés, la bannière d’un jeu, une image, un **Dégradé**, ou un **Mur de jaquettes** (des rangées de ses jaquettes qui défilent) |
| Titre | **Thème** (le logo du pack, sinon l’icône), pour un système le logo d’une collection Tandem ou un logo récupéré, le nom en texte en trois graisses et trois tailles, le logo d’un jeu, ou une image |
| Forme | Celle de la grille, un carré arrondi ou un cercle |
| Coins | **Grille** (Arrondi des icônes), ou ceux de cette vignette, du carré au rond. Voir [Coins](controls.md#corners) |
| Cadre de jaquette | Si une jaquette de jeu utilisée comme icône porte le cadre de jaquette du thème (quand le thème en a) |

**Réinitialiser le look** remet tout comme avant, et Annuler dans le message revient là-dessus. Les applis, les jeux et les applis de Tandem ont aussi droit à **Forme** et **Coins**.

**Tes propres images** viennent de `ROMs/tandem/art/` (et d’un dossier en dessous), ou alors **Importer ton image** ouvre le sélecteur du système et copie l’image dans `ROMs/tandem/art/folders/` :

- PNG, JPEG, WebP et HEIC jusqu’à 24 Mo. Elles sont réduites à l’import (768 pixels sur le plus grand côté pour une icône ou un logo, 1920 pour une bannière) et enregistrées en PNG (icônes, logos) ou en JPEG (bannières).
- **Les GIF et WebP animés bougent.** Jusqu’à 8 Mo et 1024 pixels sur le plus grand côté, gardés tels quels. Ils ne s’animent sur la vignette que quand elle est à l’écran et que Tandem est au premier plan, jamais pendant qu’un jeu tourne, jamais avec Réduire les animations, et se figent quand personne n’a touché à Tandem depuis une demi-minute. **Paramètres › Accueil et disposition › Forme de la grille › Icônes animées** : **Toujours**, **Sous le curseur** (seulement la vignette sélectionnée) ou **Désactivé**. Une image animée utilisée comme bannière ou logo affiche sa première image.

Les jaquettes, mosaïques et images s’affichent toujours en entier dans la vignette, sur la couleur du dossier, et un cercle laisse assez de marge pour que rien ne soit coupé.

<details>
<summary>Où un relooking est gardé, et les dossiers qui n’en ont pas</summary>

- Le look est gardé avec le dossier dans les réglages de la grille d’icônes de Tandem : il reste si tu renommes le dossier ; supprimer un dossier supprime son look.
- Un nouveau dossier créé à partir d’un jeu commence avec la jaquette de ce jeu (un favori ou le plus joué, si tu l’as créé à partir d’un système) et la couleur de la jaquette.
- Sans relooking, les dossiers suivent le thème. Quand le pack de thème n’a pas de visuels pour les dossiers intégrés (**Applis**, **Jeux Android**, **Émulateurs**, ou tout dossier qui ne contient que des applis), Tandem les dessine lui-même aux couleurs du thème : un pictogramme sur une vignette bicolore, et sur l’autre écran un dégradé avec le pictogramme et la carte du nom. Les visuels d’un pack pour ces dossiers passent toujours en premier, et changer de thème les repeint aussitôt.

</details>

## Packs de thèmes

Un pack de thème, c’est un dossier avec un `theme.json` et, s’il le souhaite, des fonds d’écran et des visuels pour chaque système (icône, bannière et logo). Tandem lit les packs dans `ROMs/tandem/themes/`, et comprend aussi les packs faits pour certains autres lanceurs Android, qu’il lit sur place sans les modifier.

**Ajouter des packs.** **Gérer les packs**, dans l’appli Thèmes, montre chaque pack sous forme de carte avec un aperçu en direct et son auteur, deux par ligne. Trois boutons au-dessus ajoutent des packs :

- **Importer un dossier** ou **Importer un .zip** : le pack est copié dans `ROMs/tandem/themes/<name>/`.
- **Actualiser** : relit le dossier des thèmes.

**Utiliser un pack.** <kbd>A</kbd> sur un pack propose :

- **Utiliser ce thème :** ses couleurs, fonds d’écran, icônes, bannières et logos, et sa musique et ses sons s’il en a.
- **Ses icônes avec mon thème :** garde ton thème et emprunte les visuels du pack.
- **Ce qu’il apporte :** une puce par partie (ses **couleurs**, **fond d’écran**, **icônes** des systèmes, **bannières et logos**, **cadres** de jaquettes, **musique** et **sons**), cochée quand elle est active ; <kbd>A</kbd> en active ou désactive une.

Un thème Cocoon apporte les packs de musique et de sons auxquels il renvoie dans `ROMs/assets/music` et `ROMs/assets/sounds` (ses `asset_refs`) : ils jouent donc avec lui.

> [!NOTE]
> Tandem ne télécharge rien pour Gérer les packs ; seul [Trouver un look](#sharing-looks) lit la galerie de la communauté. Les packs appartiennent à leurs auteurs : garde leurs noms et leurs crédits, et partage-les comme l’auteur le demande.

Tu fais ton propre pack ? [Le format des thèmes](../../../THEMES.md) décrit chaque clé de `theme.json` et l’organisation du dossier.

## Packs d’icônes d’applis

Tandem enfile aussi les packs d’icônes Android : les gratuits et les payants faits pour Nova, Lawnchair et les autres lanceurs, du Play Store, de F-Droid ou de GitHub. Installe-en un, puis choisis-le dans **Paramètres › Apparence › Icônes des applis › Pack d’icônes**. Toutes les icônes d’applis Android changent : le dock, Toutes les applis, la grille d’icônes, les Jeux Android et l’Acolyte.

- **Les applis que le pack ne couvre pas** gardent leur icône. Active **Habiller les autres** et elles prennent le fond, le masque et le cadre du pack, s’il en a.
- **Ton image d’abord.** Une icône que tu as choisie pour une appli (**Choisir l’icône** dans son menu) s’affiche à la place de celle du pack.
- **Les icônes des systèmes, c’est à part.** Les packs de thèmes et **Icônes de** habillent tes systèmes ; un pack d’icônes n’habille que les applis Android.
- **Aucun** rend à chaque appli son icône. Une nouvelle appli, ou une mise à jour du pack, apparaît toute seule.
- Le pack est un réglage de cette console : il ne part jamais dans un look partagé.

## Mes configs

Une config, c’est ton accueil entier enregistré sous un nom, pour y revenir en une pression. La galerie **Mes configs** de **Paramètres › Apparence** (sous les packs de thèmes) a trois sortes de cartes, chacune une miniature vivante de l’accueil qu’elle apporte, dans son thème :

- **Enregistrer cette config** garde l’accueil tel qu’il est : la disposition, le thème et tous les réglages d’apparence, les fonds d’écran, les icônes (visuels des systèmes et pack d’icônes d’applis), le style de l’autre écran, le dock (ses applis, et s’il s’affiche) et les widgets. Donne-lui un nom ou garde celui proposé.
- **Tes configs.** <kbd>A</kbd> l’enfile ; <kbd>A</kbd> encore revient comme avant. Maintiens <kbd>A</kbd> pour enregistrer par-dessus ou la supprimer. Un point marque celle en cours.
- **Points de départ** : les quatre accueils de l’écran de bienvenue, disponibles à tout moment. <kbd>A</kbd> en enfile un, <kbd>A</kbd> encore annule.

Enfiler une config ne touche jamais à tes jeux, tes boutons, le rôle des écrans, les sons ni la musique. Tandem fait d’abord une sauvegarde automatique. Les configs restent sur la console (`setups.json`) et ne partent pas dans un look partagé. La recherche les trouve par leur nom.

## Partager des looks

Ton look, c’est tout ce qui précède réuni : le thème et ses couleurs, ton accent et ton curseur, les images de fond d’écran, les icônes des systèmes et des collections, la disposition de l’accueil, les animations et le pack de sons. **Paramètres › Apparence › Partager** emballe tout ça dans un seul fichier `.tandem` que n’importe qui peut utiliser, et récupère ceux des autres.

**Partager mon look.** Donne-lui un **Nom** et, si tu veux, un **Créé par** et une **Description**. Ensuite :

- **Enregistrer dans mes looks** écrit `ROMs/tandem/looks/<name>.tandem` ; **Enregistrer ailleurs…** choisit un endroit avec le sélecteur de fichiers. Envoie le fichier comme tu veux : il marche hors ligne.
- **Afficher un QR sur l’autre écran** affiche un QR code sur l’écran du bas. L’appareil photo d’un téléphone ouvre la page du look, qui propose **Ouvrir dans Tandem**. Un QR code a besoin d’un lien : il marche donc pour les looks de la galerie ; pour ton propre look, partage-le d’abord dans la galerie.
- **Partager dans la galerie** enregistre le fichier et ouvre le formulaire de partage de la galerie dans le navigateur, avec le nom déjà rempli. Joins-y le fichier. Il te faut un compte GitHub, mais seulement pour ça.

Ce qui part, c’est uniquement l’allure de Tandem. **Jamais** tes jeux ni leurs noms, ton temps de jeu, tes sauvegardes, tes jeux masqués, ton code PIN, tes comptes et clés, ni les chemins de tes dossiers. Les images sont réencodées, ce qui efface leurs détails cachés (comme l’endroit où une photo a été prise). Les fonds d’écran vidéo restent sur ta console, tout comme ta propre musique et tes sons enregistrés.

**Trouver un look.** Trois vignettes viennent d’abord : **Depuis un fichier** (un fichier `.tandem` que tu as), **Depuis un lien** (une adresse web) et **Rechercher**. En dessous, la **Galerie de la communauté** : des looks partagés par d’autres joueurs, sous forme de cartes avec des tags pour filtrer. <kbd>A</kbd> sur un look affiche une carte d’aperçu : son image, son nom, qui l’a fait, ses couleurs et ce qu’il change. Rien ne change avant **Adopter ce look**. Ensuite :

- le look s’installe comme pack de thème (il apparaît dans **Gérer les packs**) et ses réglages s’appliquent ; tes jeux, tes boutons, tes comptes et tes écrans restent comme ils sont ;
- le message qui le confirme propose **Annuler** (<kbd>Select</kbd>), et **Remettre mon ancien look** reste en haut de Trouver un look jusqu’au redémarrage de Tandem ;
- Tandem fait d’abord une sauvegarde automatique : **Paramètres › Jeu et système › Tes données › Restaurer** peut donc aussi ramener le look d’avant.

Ouvrir **Trouver un look** est le seul moment où Tandem lit la galerie, et le mode privé la garde hors ligne (un fichier que tu choisis marche quand même). Voir [Confidentialité](privacy.md).

**Les looks de Tandem.** « Trouver un look » est maintenant la première carte de **Paramètres › Apparence**. Tant que la galerie de la communauté est vide (ou que Tandem est hors ligne), la page propose six looks signés Tandem : **Nuit bonbon**, **Arcade néon**, **Après-midi papier**, **Minuit mono**, **Pique-nique pixel** et **Verre étoilé**, chacun en miniature vivante dans ses couleurs. <kbd>A</kbd> l’enfile tout de suite sur les deux écrans (thème, accent, fonds d’écran, set de visuels, style d’icônes, curseur et matière) ; <kbd>A</kbd> encore l’enlève et remet ce que tu avais. Rien n’est téléchargé.

<details>
<summary>La galerie, et les vérifications que passe chaque look</summary>

La galerie est un dépôt GitHub public, [ZahakJ/tandem-gallery](https://github.com/ZahakJ/tandem-gallery) : pas besoin de compte pour la parcourir ou télécharger. Chaque look qui s’y trouve a été vérifié par un bot et regardé par un mainteneur : uniquement des visuels originaux ou sous licence en règle, rien qui vienne de jeux commerciaux, et tout public. Tandem vérifie chaque téléchargement avec la somme de contrôle de la galerie avant de l’utiliser.

Quelle que soit sa source, un fichier de look est vérifié avant que son aperçu s’affiche : 24 Mo au plus, uniquement les fichiers qu’un look peut contenir (pas de programmes, rien qui tente d’écrire hors de son dossier), et de vraies images d’une taille raisonnable. Un fichier créé par un Tandem plus récent le signale et te demande de mettre à jour. Rien dans un look n’est jamais exécuté.

Un fichier `.tandem` est un zip de pack de thème : **Gérer les packs › Importer un .zip** l’installe donc aussi comme simple thème. Le format est décrit dans [le format des thèmes](../../../THEMES.md#shared-looks-tandem).

</details>

## Fonds d’écran

Pour utiliser ton propre fond d’écran, copie des images ou des vidéos dans `ROMs/tandem/wallpapers/`. Elles apparaissent dans **Paramètres › Apparence › Fond d’écran** pour l’un ou l’autre écran, à côté des fonds animés et de **Visuel du jeu (flouté)**.

Les vidéos tournent en boucle, sans le son, et s’arrêtent dès que Tandem n’est plus à l’écran : elles ne tournent donc jamais pendant que tu joues.

## Sons et musique

**Paramètres › Son et musique** règle ce que Tandem fait entendre : d’abord l’audio du pack de thème, puis les sons de l’interface et la musique.

- **Pack de thème :** quand ton pack de thème apporte sa propre musique ou ses propres sons enregistrés (les thèmes Cocoon renvoient aux leurs dans `ROMs/assets/music` et `ROMs/assets/sounds`), **Musique du pack de thème** et **Sons du pack de thème** les activent ou les coupent. Les mêmes interrupteurs se trouvent sur le pack dans **Gérer les packs**. Tant qu’ils sont activés, ils jouent à la place des choix ci-dessous.
- **Sons :** **Sons de l’interface** vaut Désactivé, l’un des neuf packs de Tandem (Moderne, Ludique, Chiptune, Pétillant, Minimal, Studio, Cristal, Brise, et **Thock** : des « thock » de clavier graves et feutrés, avec un petit choc sourd sous chaque son), ou **Perso**, qui pioche parmi tous les packs enregistrés que tu as (ceux de Cocoon dans `ROMs/assets/sounds`, ou ceux d’un pack de thème). Les sons qui manquent à un pack enregistré viennent du pack de Tandem. Avec **Voix de Pip** activée (et les sons de l’interface aussi), Pip fredonne quelques notes douces quand il a quelque chose à te dire.
- **Musique :** **Musique** vaut Désactivé, **Ma musique** (tes propres fichiers MP3, OGG, Opus, FLAC, M4A ou WAV depuis `ROMs/tandem/music/`), ou l’une des bandes-son de Tandem :
  - **Plaza** (par défaut) : de doux accords de marimba sur un motif chaloupé de deux mesures qui fait « tok tok », une basse pincée et des balais, en si bémol à 104 BPM.
  - **Lagoon** : un kalimba qui égrène les accords sur un rythme de bossa lent et rêveur, une basse pincée, un rim qui claque une clave et un shaker, en mi bémol à 96 BPM.
  - **Terrace** : une guitare classique jouée aux doigts qui laisse sonner chaque accord, une basse ronde, un shaker et un rim tout doux, en sol à 100 BPM.

  Toutes trois sont des nappes rythmiques, comme la musique d’attente d’un menu de console : le même petit rythme à chaque mesure sur quelques accords qui changent lentement, sans mélodie, sans ornements ni breaks, en boucle sans raccord. Celle que tu choisis joue partout : sur l’accueil, dans les Paramètres et sous l’économiseur d’écran (en plus discret). **Passby**, un petit jingle, s’invite pour les bonnes nouvelles (nouveaux jeux trouvés, nouveau trophée ou succès) au plus une fois par minute, quelle que soit ta bande-son.

  **Volume de la musique** et **Morceau suivant** sont juste en dessous. **Morceau suivant** passe un moment au groove suivant ; choisir de nouveau une bande-son y revient. **Ma musique en aléatoire** mélange ta propre musique. La musique s’efface quand un jeu démarre et revient avec toi.

> [!TIP]
> Pour économiser la batterie, **Économiseur de batterie** dans les réglages rapides (maintiens <kbd>Start</kbd>) calme les écrans et coupe la musique d’un coup, puis remet exactement ce qu’il a changé quand tu le désactives.

<details>
<summary>Fichiers de sons et jingles</summary>

- Les neuf packs de sons de Tandem sont fabriqués par Tandem au démarrage : il n’y a donc aucun fichier de son.
- Il n’y a plus de jingles de système ou de jeu : un jeu démarre avec le son de lancement du pack de sons en cours.

</details>
