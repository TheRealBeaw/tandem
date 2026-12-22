# Moniteur Tandem

Le **Moniteur Tandem** te dit comment un jeu tourne vraiment : les images qui ont réellement atteint l’écran, leur
régularité, et ce qui freine le jeu. Il s’affiche sur l’écran du bas pendant que tu joues, c’est lui qu’ouvre le bouton
central de la Thor (ou [le bouton de ton choix](#opening-it-with-any-button)), avec les réglages de la console juste à
côté, et il a aussi sa place dans **Système › Moniteur**.

![Le Moniteur Tandem sur l’écran du bas pendant une partie de Pokémon Émeraude : la jaquette et le titre avec les pastilles En direct et Frais, Pip dans le coin ; 59 sur 60 IPS à l’écran ; les pastilles Fréquence 60 Hz, Performances Standard et Ventilo Intelligent ; Fluide et Dans le rythme au-dessus d’un graphe de temps d’image bien régulier ; huit cartes pour le temps d’image, le 1 % bas, le GPU, le CPU, la chaleur, l’énergie, la mémoire libre et cette partie ; et Acolyte, Les deux et Réglages en bas.](../../site/assets/screenshots/guide/monitor-bottom.webp "Le Moniteur Tandem sur l’écran du bas")

## Des chiffres honnêtes

Le compteur d’un émulateur peut compter les images qu’il a envoyées, ou compter deux fois une image restée affichée.
Le Moniteur Tandem ne demande pas au jeu comment il va : il lit ce que l’écran d’Android a vraiment affiché.

- **IPS à l’écran**, c’est le nombre d’images qui ont atteint l’écran chaque seconde, d’après SurfaceFlinger, le
  journal d’affichage d’Android lui-même. Le chiffre est le même, quoi qu’en disent le jeu ou l’émulateur.
- **IPS du jeu**, c’est le nombre de *nouvelles* images produites par le jeu. Seul le jeu sait si deux images à l’écran
  étaient la même, donc ce chiffre n’apparaît que si le jeu le donne à Tandem : c’est le cas des jeux compilés par
  [Peanuts Native](switch.md#peanuts-native). Quand les deux s’affichent, un chiffre à l’écran plus haut que celui du
  jeu veut dire que certaines images ont été montrées deux fois.
- **Images répétées** : un émulateur qui présente chaque image deux fois (Bachata qui fait tourner un jeu à 30 IPS en
  60, par exemple) affiche le double de son vrai rythme dans le compte de l’écran. Tant que le Moniteur est ouvert sur
  un tel jeu, Tandem compte à quelle fréquence l’image change vraiment (une toute petite capture de l’écran à chaque
  rafraîchissement, avec Shizuku ou le root) et l’affiche comme IPS du jeu quand c’est nettement moins que les
  présentations. Sur un écran figé, c’est le compte de l’écran qui s’affiche.

![Le Moniteur en arabe pour un jeu Peanuts Native imaginaire, disposé de droite à gauche : les images du jeu lui-même, 26 sur 30 par seconde, marquées En retard, avec les mêmes pastilles, le même graphe et les mêmes cartes.](../../site/assets/screenshots/guide/monitor-peanuts-ar.webp "IPS du jeu venant de Peanuts Native, en arabe (une illustration)")
- **Génération d’images** (Peanuts+) : les images inventées entre celles du jeu ne comptent jamais comme de vraies
  images. Le grand chiffre reste celui des vraies images du jeu, avec une pastille **FG** à côté ; les images inventées
  s’affichent à part (**+28 générées**, **56 affichées avec la génération d’images**), et la cible, le 1 % bas,
  « Dans le rythme » et le verdict jugent tous les vraies images.
- **sur 60** après le grand chiffre, c’est le rythme que vise le jeu : sa cadence, pas sa vitesse du moment. Un jeu
  conçu pour 60 qui tombe à 25 affiche **25 sur 60**, en retard, jamais « 25 sur 30 ». Voir [La cible](#the-target).
- **1 % bas**, c’est le rythme des 1 % d’images les plus lentes sur les 20 dernières secondes ; **Pire**, c’est le
  temps d’image le plus long (99e centile). Ce sont les accrocs que tu sens.

### Temps d’image et rythme

Le graphe montre les trois dernières secondes, une barre par image, aussi large que la durée de l’image et aussi haute
que son temps. Il défile en douceur en temps réel, une fraction de seconde derrière le jeu (environ un quart de seconde
avec Peanuts Native, moins d’une seconde avec les autres applis), et ne se fige, estompé, que quand le jeu arrête de
produire des images. Avec Peanuts Native, les barres sont les images du jeu lui-même ; avec les autres applis, celles
que l’écran a affichées. Le panneau de l’écran du bas et **Système › Moniteur** dessinent le même graphe. La ligne en
pointillés, c’est la cadence du jeu. Les **barres pêche** sont restées à l’écran un nombre de rafraîchissements
différent des autres (avec Peanuts Native : elles ont pris plus de 15 % de temps en plus que la cible) : ce sont les
saccades, cette sensation irrégulière que la moyenne d’un compteur cache. **Saccades** indique de combien les temps
d’image s’écartent (en ms), avec la part d’images hors rythme. La carte **Rythme** compte les images prolongées
(affichées plus longtemps que la cadence) et les à-coups (plus de deux fois le temps habituel).

### La cible

La cible vient du jeu, pas du nombre d’images du moment :

1. **Annoncée clairement.** Quand l’émulateur indique le plafond du jeu ou son intervalle de présentation (les champs
   `cap_fps` ou `interval` du `frames.json` de Peanuts+ : intervalle 1 = 60, 2 = 30), c’est la cible, tout de suite.
2. **Sinon, tenue : elle monte facilement mais descend difficilement.** Elle démarre au rythme de l’écran, jusqu’à 60
   (ce que visent les jeux Switch et la plupart des jeux Android). Un jeu qui dépasse sa cible pendant 2 secondes prouve
   qu’il en vise une plus haute : à 52 IPS, il vise 60. La cible ne descend que sur un **verrouillage** : de vraies
   images calées sur un rythme plus bas, à 5 % près en moyenne, avec 90 % des temps d’image à 10 % près de sa cadence,
   sans interruption. Un jeu qui n’est jamais allé plus vite (Fire Emblem à 30) se verrouille en 3 secondes ; un jeu
   qui l’a fait (un jeu à 60 IPS, ou Mario Kart World qui passe à son mode 30 IPS) a besoin de 20 secondes. Un jeu qui
   rame est irrégulier, 25 IPS sur un écran à 60 Hz étant des images de deux et trois rafraîchissements : il ne se
   verrouille donc jamais et reste « sur 60 ».
3. **La génération d’images** n’y change rien : la cible, c’est ce que visent les *vraies* images, jugée sur les temps
   d’image du jeu lui-même ; les images inventées s’affichent à part.

Un autre jeu, ou des images arrêtées pendant 20 secondes (le jeu suivant qui charge dans le même émulateur), la remet à
zéro.

### Le verdict

Une ligne sous le chiffre dit ce qui freine le jeu, vérifié dans cet ordre :

| Verdict | Ce que ça veut dire |
| --- | --- |
| **Bridage thermique** | Android dit que la console chauffe, ou les fréquences maximales du GPU sont réduites à cause de la chaleur. La refroidir (ventilateur en Sport) aide plus que n’importe quel réglage. |
| **Mémoire sous pression** | Des applis attendent de la mémoire, ou il n’en reste presque plus. Ferme ce que tu as laissé ouvert (Système › Mémoire). |
| **Compilation des shaders** | Peanuts+ compile des shaders. Ça passe. |
| **Limité par le GPU, à 680 MHz** | Le GPU est occupé 90 % du temps ou plus. Baisser la résolution ou les effets dans le jeu aide. **Bloqué à…** veut dire que le GPU tourne bien en dessous de sa vitesse maximale : essaie un mode performance plus rapide. |
| **Limité par le CPU (un seul fil), cœur 7** | Un cœur est à fond pendant que les autres se tournent les pouces : c’est le fil principal du jeu. |
| **Limité par le CPU (tous les cœurs)** | Tous les cœurs sont occupés. |
| **En retard, GPU et CPU au repos** | Le jeu rate sa cadence alors que rien n’est à fond : il attend quelque chose (un chargement, une synchro, le rythme propre à l’émulateur). |
| **Rythme irrégulier** | Le nombre d’images est bon, la cadence non. |
| **Fluide** | Dans la cadence, bien régulier. |

## Sur l’écran du bas

Pendant une partie, l’écran du bas est l’acolyte de Tandem. Active **Fréquence d’images en jeu** (Paramètres › Deux
écrans › Moniteur Tandem) pour voir les images par seconde dans l’acolyte lui-même : sur sa carte Moniteur, côté
Tandem, et sous forme d’une petite étiquette avec un point qui dit comment ça se passe, parmi les étiquettes du jeu sur
ses visuels. Elle fait partie de l’écran et ne se dessine jamais par-dessus l’horloge ou les boutons. Touche-la pour le
Moniteur complet, qui s’ouvre dans la vue Moniteur de l’acolyte ([plus bas](#the-middle-button)).

![Les visuels du jeu sur l’écran du bas pendant une partie de Pokémon Émeraude, avec GBA, En jeu 0:02:06 et une étiquette 59 IPS alignés sous le logo.](../../site/assets/screenshots/guide/fps-pill.webp "Fréquence d’images en jeu")

Le Moniteur s’affiche par-dessus les autres applis, donc Tandem a besoin de l’autorisation « Afficher par-dessus les
autres applis ». Si [Shizuku](resume.md) tourne, Tandem se la donne lui-même ; sinon, l’acolyte affiche le Moniteur dans
sa propre fenêtre.

## Le bouton central

Sur la Thor, le bouton central ouvre le **panneau de Tandem** sur l’écran du bas, par-dessus n’importe quoi : en jeu,
l’**acolyte** (le Moniteur juste à l’intérieur) ; sans jeu lancé, l’acolyte aussi, avec le Moniteur, tes applis et les boutons rapides. Rappuie pour le fermer. Les appuis rapides comptent un par un : trois appuis le laissent ouvert, quatre le ferment. Maintiens-le pour éteindre l’écran du bas, comme le fait le panneau d’AYN :
Tandem le couvre de noir, prend ses touchers et baisse son rétroéclairage ; rappuie une fois pour le rallumer.
Sans Shizuku (ou le root), Tandem ne peut changer ni le mode d’écran d’AYN ni le rétroéclairage : il se contente de couvrir l’écran de noir.

Le Moniteur a la manette tant qu’il est ouvert : la croix se déplace, Gauche et Droite changent un réglage, <kbd>A</kbd>
ouvre ou bascule, <kbd>B</kbd> revient en arrière (et ferme depuis la première page), <kbd>L1</kbd> / <kbd>R1</kbd>
passent du Moniteur aux Réglages et <kbd>Y</kbd> rend la manette au jeu en laissant le panneau ouvert. Le tactile
marche aussi.

Pendant une partie, l’écran du bas a deux espaces, avec deux onglets en haut :

- **Jeu** : l’écran du bas du jeu lui-même quand l’émulateur en dessine un (le second écran de Peanuts+, un émulateur 3DS
  ou DS), sinon les visuels et les infos du jeu.
- **Acolyte** : l’en-tête du jeu (Pip qui joue avec toi, le nom du jeu, ton temps de jeu et **Fermer le jeu**), **Ce
  jeu** (le Moniteur, Capture, Clip, Notes, la notice et les succès quand le jeu en a, le Deck, l’écran du jeu), tes
  **Applis**, et les boutons rapides en bas. Chaque rangée est remplie d’un bord à l’autre de vignettes de même taille.

Le bouton central (ou [le bouton que tu as choisi](#opening-it-with-any-button)) fait apparaître l’acolyte depuis
n’importe où, avec la manette, même par-dessus l’écran du bas d’un émulateur ou une appli ouverte là. Un curseur se
déplace dessus : la croix (ou le stick gauche) le déplace, <kbd>A</kbd> appuie, <kbd>Y</kbd> donne les options de
l’élément sélectionné. Le bouton central à nouveau (ou <kbd>B</kbd>, **Fermer**) remet l’écran du bas comme il était et
rend la manette au jeu ; <kbd>L1</kbd> / <kbd>R1</kbd>, de part et d’autre des onglets, basculent entre Jeu et Acolyte.

- **Fermer le jeu** est dans l’en-tête du jeu : appuie dessus (ou <kbd>Y</kbd> sur l’en-tête) et il demande **Encore
  pour fermer**, avec une barre qui se vide ; rappuie dans les quatre secondes et le jeu se ferme (l’arrêt forcé
  d’Android, avec [Shizuku](resume.md)).
- **Le Moniteur** est la première vignette de Ce jeu, avec les images par seconde dessus. Il s’ouvre sous les mêmes
  onglets ; sa barre contient **Acolyte** (retour ici, comme <kbd>B</kbd>), **Écrans** et **Réglages**.
- **La rangée d’applis** contient les quelques applis que tu veux à côté d’un jeu, pour commencer le navigateur et
  Discord (s’ils sont installés). Elles s’ouvrent sur l’écran du bas, à côté du jeu. **Choisir**, la dernière vignette
  de la rangée (ou <kbd>Y</kbd> sur la rangée), les sélectionne : jusqu’à trois, en début de rangée, <kbd>A</kbd> en
  ajoute ou en retire une. **Toutes les applis**, juste à côté, les liste toutes : <kbd>A</kbd> en ouvre une sur l’écran
  du bas, <kbd>Y</kbd> la met dans la rangée. **Paramètres › Deux écrans › Acolyte et captures › Applis de l’acolyte**
  permet aussi de les choisir.
- **Les boutons rapides** affichent la luminosité, le volume et le Wi-Fi, chacun avec sa valeur, en sourdine quand
  c’est coupé. La luminosité ou le volume ouvre les **Réglages** du Moniteur sur ce niveau (les deux écrans, avec des
  curseurs) ; le Wi-Fi s’active ou se coupe.
- **Captures** : Capture et Clip laissent un instant une petite carte avec une miniature et l’endroit où le fichier
  est allé : sur l’acolyte à la place des boutons rapides, pour ne rien cacher ; par-dessus l’écran de l’émulateur, en
  haut, jamais sur l’écran du jeu. Clip affiche **Ça démarre…** dès qu’on appuie dessus. Avec Shizuku, la capture
  d’écran est copiée sans la fenêtre du presse-papiers d’Android sur l’écran du jeu. **Paramètres › Deux écrans ›
  Acolyte et captures › Avis de capture** désactive la carte ; la vignette affiche alors **Enregistré** un instant
  (une capture ratée dit toujours pourquoi).
- **Les notes** se tapent avec le clavier sous la note (jamais un éditeur plein écran), ne sont créées que quand tu
  appuies sur OK, et se parcourent avec la croix et <kbd>A</kbd> ; <kbd>B</kbd> remonte d’un niveau.
- **Pip** habite là : il se balance, respire, cligne des yeux de temps en temps, et sort des notes de musique quand le
  jeu tourne bien. Son visage est celui du Moniteur ([l’humeur de Pip](#pips-mood)) : concentré, inquiet, tremblant ou
  en sueur selon le jeu. Il ne coûte que quelques formes sur l’écran du bas, se repose quand l’écran s’assombrit et ne
  bouge plus avec Réduire les animations.

![L’onglet Acolyte pendant une partie de Pokémon Émeraude : Pip, le nom du jeu, son temps et Fermer le jeu, la carte Moniteur ; sous Ce jeu, Capture, Clip, Notes et Succès ; sous Applis, Toutes les applis et Choisir ; et la luminosité, le volume et le Wi-Fi en bas.](../../site/assets/screenshots/guide/companion-panel-game.webp "L’acolyte")

**Paramètres › Deux écrans › Acolyte et captures › Le bouton central ouvre** peut le faire arriver directement sur le
Moniteur.

Par-dessus Peanuts+ (plus158 et suivants), l’acolyte peut ranger le second écran du jeu pendant qu’une appli que tu as
ouverte occupe l’écran du bas, et **Jeu** le fait revenir. Une appli ouverte depuis l’acolyte s’affiche sur l’écran du
bas pendant que le jeu garde la manette ; touche l’appli pour y taper du texte. Dès que l’acolyte s’en va ou lâche la
main, le jeu récupère la manette ; laissé seul avec la manette pendant 90 secondes, l’acolyte la rend de lui-même.

Hors d’un jeu, et sur un seul écran, c’est la propre fenêtre du Moniteur Tandem, par-dessus l’appli au premier plan,
comme ci-dessous.

La première page, c’est le Moniteur : la jaquette et le titre du jeu avec quelques pastilles (en direct, et la
température de la console), les vraies images par seconde face à leur cible et si le jeu tient le rythme, les temps
d’image avec la cible et le 1 % bas, le verdict, et huit cartes : temps d’image, 1 % bas, GPU, CPU, chaleur, énergie,
mémoire et durée de cette partie. Hors d’un jeu, il montre plutôt la console : l’heure et la date, la batterie,
l’espace libre et depuis combien de temps elle est allumée. Pip est assis dans le coin et montre comment le jeu se
ressent ([l’humeur de Pip](#pips-mood)). Il ne bouge que quand son visage change, et plus du tout avec Réduire les
animations.

### L’humeur de Pip

Pip change rarement de tête, et jamais sans raison. Son visage reflète l’une de ces quatre humeurs, selon le ressenti
du jeu manette en main :

| Visage | Humeur | Quand |
| --- | --- | --- |
| Content | **Fluide** | Dans le rythme (93 % de la cible ou plus) et régulier |
| Concentré | **OK** | Un peu en retard : sous 93 % de la cible |
| Inquiet | **En difficulté** | Bien en retard : sous 80 % de la cible |
| Tremblant (yeux fermés, bouche qui tremble) | **Saccadé** | Pas vraiment en retard, mais ça accroche (des à-coups, ou un rythme hors cadence) pendant la moitié des dernières secondes ou plus |

Et deux de plus : **en sueur** quand la console chauffe (80 °C, ou quand Android signale un bridage ; il se calme
sous 76 °C), **endormi** quand il n’y a pas de jeu.

La règle qui le garde serein :

- Il juge les **6 dernières secondes** : le rythme médian (vraies IPS par rapport à la cible) et la part de secondes
  qui ont accroché. Une seconde lente ne fait pas bouger la médiane ; une vraie chute la fait bouger tout de suite,
  droit vers la bonne humeur.
- Chaque humeur a une **marge** avant la suivante : En difficulté commence sous 80 % et finit au-dessus de 85 %, OK
  commence sous 93 % et finit à 96 %, Saccadé commence quand la moitié des secondes accrochent et finit sous un quart.
  Un jeu qui oscille au bord d’un seuil garde sa tête.
- Une nouvelle humeur doit **tenir 4 secondes**, et un visage reste affiché **au moins 9 secondes** avant le suivant.
  Pour se réveiller quand un jeu démarre, les 4 secondes suffisent.

Donc un jeu qui passe de 60 à 25 et y reste change la tête de Pip une fois, quelques secondes plus tard ; un jeu qui
oscille entre 54 et 58 ne la change jamais.

Les images par seconde ne disparaissent jamais : quand les images s’arrêtent un moment (une pause, un écran de
chargement, un menu figé), la dernière mesure reste, grisée, marquée *dernière mesure*, tant que le jeu est au premier
plan. Quand Peanuts+ arrête de donner le compte du jeu lui-même, son dernier chiffre reste quelques secondes avant que
le compte de l’écran prenne le relais.

Sous l’en-tête, trois pastilles (chacune avec un contour et une marque de cycle) changent d’un appui sur <kbd>A</kbd> (ou d’une touche) : **Fréquence** (60 ou 120 Hz, le « 60 FPS mode » d’AYN), **Performances** (Standard, Performance, Élevé) et **Ventilo** (Arrêt, Silencieux, Intelligent, Sport, dans la limite du mode performance). Une petite ligne d’état en haut donne l’heure, le débit du réseau et la batterie.

La barre du bas : **Acolyte** (en jeu : retour à l’acolyte), **Écrans** (les deux, bas seul, haut seul : chaque appui
passe au suivant) et **Réglages**. Fermer le jeu, c’est le rôle de l’acolyte (son en-tête) ; <kbd>B</kbd> et le bouton
central font sortir.

**Réglages** contient le reste : des interrupteurs ronds pour le Wi-Fi, le Bluetooth, la Vibration, l’Alim. directe
(la console tourne sur le chargeur sans charger la batterie), les Lumières sticks et Vider la mémoire (ferme les applis
en arrière-plan, jamais un jeu, un émulateur, le clavier ou l’appli d’écran d’accueil) ; la luminosité et le volume de
l’écran du haut et de l’écran du bas ; **Boutons vers** (l’écran touché en dernier, ou toujours celui du haut ou du
bas), **Style de manette** (Standard, Xbox, désactivé) et **Forcer le paysage**.

Les touches de volume font bouger les deux volumes à la fois : le jeu et l’écran du bas montent ou baissent ensemble. Les
deux curseurs de volume ici règlent chaque écran à part, et les touches gardent l’écart.

![Les Réglages pendant une partie : des interrupteurs ronds pour Wi-Fi, Bluetooth, Vibration, Alim. directe, Lumières sticks et Vider la mémoire ; la luminosité de l’écran du haut et le volume des deux écrans ; Boutons vers (Écran touché), Style de manette (Standard) et Forcer le paysage.](../../site/assets/screenshots/guide/monitor-controls.webp "Les Réglages du panneau")

Ces réglages sont ceux d’AYN, modifiés comme le fait le panneau d’AYN, donc les applis d’AYN voient les mêmes valeurs.
Ils ont besoin de [Shizuku](resume.md) : Android ne laisse que le shell modifier les réglages d’AYN. Sans lui, ils ne
peuvent pas changer, mais le Moniteur fonctionne quand même.

**Paramètres › Deux écrans › Moniteur Tandem › Bouton central** permet de rendre le bouton :

- **Panneau de Tandem** (par défaut).
- **Panneau d’AYN** : comme avant.
- **Appui : Tandem, maintien : AYN** : un appui court pour le panneau de Tandem, un appui long pour celui d’AYN.

### Panneau d’AYN → Tandem

Tout ce qu’a le panneau d’AYN, et où le trouver dans celui de Tandem : sur la page du Moniteur, ou à un appui de là.

| Panneau d’AYN | Panneau de Tandem | Où |
| --- | --- | --- |
| 60 FPS mode (fréquence d’actualisation) | Pastille Fréquence | Page du Moniteur |
| Current FPS | Les images par seconde, face à leur cible | Page du Moniteur |
| High Performance (mode performance) | Pastille Performances | Page du Moniteur |
| Smart Mode (mode du ventilateur) | Pastille Ventilo | Page du Moniteur |
| Auto-lock (mode focus) | Boutons vers | Réglages |
| Clean Memory | Vider la mémoire | Réglages |
| Standard Style (style de manette) | Style de manette | Réglages |
| Direct Power Supply | Alim. directe | Réglages |
| Vibration | Vibration | Réglages |
| Ambient LED | Lumières sticks | Réglages |
| Force Landscape (page 2) | Forcer le paysage | Réglages |
| Theme Mode (page 2, les couleurs du panneau d’AYN) | Le thème de Tandem, dans les Paramètres | Pas sur le panneau |
| Mode : luminosité des écrans du haut et du bas | Luminosité, haut et bas | Réglages |
| Mode : volume et volume de l’écran du bas | Volume, haut et bas | Réglages |
| Mode : double écran, haut seul, bas seul | Bouton Écrans (et un appui long sur le bouton central) | Page du Moniteur |
| Task (applis récentes) | Fermer le jeu, dans l’en-tête du jeu | Acolyte |
| Settings (la page principale d’AYN) | La page du Moniteur | Page du Moniteur |
| TEMP | Chaleur, qui se colore en chauffant | Page du Moniteur |
| FAN % | Pastille Ventilo (mode et %), et sur la carte Chaleur | Page du Moniteur |
| CPU GHz | CPU | Page du Moniteur |
| GPU MHz | GPU, avec sa charge | Page du Moniteur |
| PWR W | Énergie, avec la batterie | Page du Moniteur |
| RAM GB | Mémoire libre | Page du Moniteur |
| Barre d’état : heure, KB/s, Wi-Fi, batterie | Ligne d’état (le Wi-Fi sur son interrupteur) | Page du Moniteur, Réglages |

### Le panneau d’AYN

Le système d’AYN prévient son assistant à chaque appui, quoi que Tandem fasse du bouton. D’origine, le panneau d’AYN
s’ouvre donc avec celui de Tandem, et Tandem le referme aussitôt : il passe en éclair, et rien d’AYN n’est modifié.

Pour supprimer cet éclair, active **Couper le panneau d’AYN** (dans les Réglages, à côté de **Même quand Tandem n’est
pas l’écran d’accueil** ; nécessite Shizuku). Tandem coupe alors uniquement le service du panneau de l’assistant, et
seulement tant que les trois conditions tiennent : Tandem est ton écran d’accueil, son panneau a le bouton central, et
ce réglage est activé. Dès que l’une tombe (tu choisis un autre écran d’accueil, tu rends le bouton ou tu désactives le
réglage), le panneau d’AYN revient ; il revient aussi dès que celui de Tandem ne répond plus, donc le bouton n’est
jamais mort. Tant qu’il est coupé, le cran de volume en plus d’AYN au-delà du haut et du bas (le niveau de son second
haut-parleur) se repose aussi.

Android garde ce changement même sans Tandem : désactive donc **Couper le panneau d’AYN** avant de désinstaller Tandem
ou d’effacer ses données. Si le panneau d’AYN est coupé alors qu’il ne devrait pas l’être (les anciennes versions de Tandem le
coupaient chez tout le monde, issue #73), Tandem le rallume tout seul : au démarrage suivant, après une mise à jour,
quand Shizuku démarre, ou tout de suite avec **Rétablir le panneau d’AYN**. Si Tandem a été désinstallé d’abord, ceci
rend le panneau d’AYN (avec adb), puis redémarre la Thor : `adb shell pm default-state com.odin.dualscreen.assistant/.services.TccServices`.

## L’ouvrir avec n’importe quel bouton

**Paramètres › Deux écrans › Moniteur Tandem › Ouvrir le moniteur avec** décide de ce qui ouvre le panneau par-dessus
un jeu :

- **Bouton central** (la Thor seulement, et son choix par défaut) : le bouton central, comme plus haut.
- **Choisir un bouton…** : appuie sur A, puis sur le bouton voulu ; n’importe lequel marche, même une touche système
  comme Retour. Choisis ensuite son **Geste** :
  - **Appui** : le bouton devient celui du Moniteur ; les jeux ne le voient jamais.
  - **Double appui** (par défaut) : le premier appui arrive au jeu tout de suite, exactement comme d’habitude ; un
    second appui rapide ouvre le Moniteur, et seul ce second appui est caché au jeu.
  - **Maintien** : l’appui arrive au jeu ; garde le bouton enfoncé un instant (0,6 s) et le Moniteur s’ouvre.
- **Désactivé** : rien ne l’ouvre à part Tandem (Système › Moniteur). Toutes les consoles sauf la Thor démarrent là.

Choisir un bouton sur la Thor rend le bouton central au panneau d’AYN.

![Paramètres › Deux écrans › Moniteur Tandem sur la Thor, avec A sur Ouvrir le moniteur avec : trois cartes, Bouton central (coché), Choisir un bouton… et Désactivé.](../../site/assets/screenshots/guide/monitor-open-with.webp "Ouvrir le moniteur avec, sur la Thor")

![Paramètres › Deux écrans › Moniteur Tandem sur une Retroid Pocket : Ouvrir le moniteur avec réglé sur Ton bouton, Bouton (Select, en pêche : accès encore à activer) et Geste (Appui, Double appui, Maintien) sur Double appui, l’aide à côté.](../../site/assets/screenshots/guide/monitor-shortcut.webp "Ouvrir le moniteur avec, sur une Retroid Pocket (une illustration)")

**Pourquoi un double appui laisse passer le premier.** Pendant une partie, seul un service d’accessibilité voit les
boutons, et il peut garder une touche ou la laisser passer, mais pas rendre plus tard une touche gardée. Retenir chaque
appui en attendant un éventuel second voudrait dire le renvoyer via le shell : avec un tiers de seconde de retard, et
comme une touche de clavier venue d’aucune manette, ce que beaucoup d’émulateurs ignorent. Tandem ne retient donc
jamais un appui. Le prix à payer : sur un double appui, le jeu voit d’abord un appui ordinaire sur ce bouton. Choisis un
bouton que tes jeux supportent de voir pressé une fois (ou prends **Appui** pour un bouton dont ils n’ont jamais
besoin).

**Accès.** Le bouton choisi a besoin du service d’accessibilité de Tandem, **Tandem : bouton Home des manettes** dans les
paramètres d’accessibilité d’Android. Tant qu’il n’est pas activé, la ligne **Bouton** le signale en pêche, et A à cet endroit les ouvre. Il ne voit que les appuis de touches, jamais l’écran
ni ce que tu tapes, ne garde que le geste de ton bouton et laisse passer tous les autres appuis. Le bouton central de
la Thor n’en a pas besoin.

**Sur une Retroid Pocket**, Tandem sait qu’il n’y a pas de bouton central : il démarre donc sur **Désactivé** et attend
que tu choisisses un bouton ; d’ici là, le processus du Moniteur ne reste pas en arrière-plan.

## Dans Système

**Système › Moniteur** (<kbd>R1</kbd> depuis Stockage) affiche le même panneau sur l’écran du haut tant que Système est
ouvert, en chronométrant les images de Tandem lui-même, avec **Afficher sur l’écran du bas**, **Fréquence d’images en
jeu**, ce que fait le bouton central, et le dernier plantage du Moniteur, s’il y en a eu un. L’écran du bas montre un
aperçu en direct du reste de la console : la mémoire libre, les applis qui en prennent le plus, et le stockage libre.

![L’écran du bas avec Système sur l’onglet Moniteur : Mémoire 12 Go libres (23 % de 16 Go), les applis qui en prennent le plus (Tandem, System UI, Media Storage, Services Google Play) et Stockage 140 Go libres, chacun sur sa carte.](../../site/assets/screenshots/guide/system-monitor-bottom.webp "Système › Moniteur, l’écran du bas")

![Système sur l’onglet Moniteur : les IPS à l’écran (58 sur 60, Fluide), le graphe des temps d’image, les cartes GPU, CPU, rythme, chaleur, énergie et mémoire, et à côté Afficher sur l’écran du bas, Fréquence d’images en jeu, ce qui ouvre le Moniteur (Bouton central · Panneau de Tandem) et le dernier plantage du Moniteur.](../../site/assets/screenshots/guide/system-monitor.webp "Système › Moniteur")

## Paramètres

**Paramètres › Deux écrans › Moniteur Tandem** :

- **Ouvrir le moniteur avec** ([plus haut](#opening-it-with-any-button)) : le bouton central, un bouton de ton choix
  avec son geste, ou désactivé. Avec un bouton choisi : **Bouton** et **Geste**.
- **Bouton central** ([plus haut](#the-middle-button)), sur la Thor quand il ouvre le Moniteur.
- **Fréquence d’images en jeu** : les images par seconde dans l’acolyte pendant les parties. Désactivé par défaut.
- **Graphe des temps d’image**, **Carte GPU**, **Carte CPU**, **Carte chaleur**, **Carte énergie**, **Carte
  mémoire** : toutes activées par défaut ; désactive celles que tu ne regardes pas.
- **Coût du moniteur** : une petite ligne avec ce que coûte le Moniteur lui-même, et ce que le bouton central a envoyé
  en dernier.

**Paramètres › Deux écrans › Acolyte et captures › Le bouton central ouvre** (**Ton bouton ouvre** avec un bouton
choisi) : **Acolyte** (par défaut) ou **Moniteur**, en jeu.

## Ce que ça coûte

Le Moniteur est conçu pour qu’un jeu ne le sente pas :

- Il ne lit que quand il est affiché, et s’arrête écran éteint. Caché, rien ne tourne du tout : ni minuteur, ni fil.
  Pour le bouton central (ou un bouton de ton choix), il reste chargé dès le démarrage et attend en arrière-plan avec une notification silencieuse (sinon Android
  le fermerait). Attendre ne coûte rien : il ne se réveille que quand on appuie sur le bouton ou que l’écran s’allume ou s’éteint.
- Les réglages sont lus à l’ouverture du panneau et après chaque changement. Rien ne les interroge en boucle.
- Un shell (via Shizuku, sinon le root) reste ouvert tant qu’il est affiché ; chaque seconde, il lit tous les chiffres d’un coup. Pour le temps
  des images, il demande à Android son relevé des 127 dernières images toutes les une ou deux secondes, au lieu de surveiller chaque image.
- Pour le graphe, tant que le panneau complet est affiché : le petit fichier d’images de Peanuts Native cinq fois par
  seconde, lu avec le `read` du shell lui-même (aucun nouveau processus), ou, pour les autres applis, le relevé
  d’images d’Android toutes les demi-secondes. Peanuts Native écrit ce fichier depuis un fil à lui, de faible priorité :
  moins d’une milliseconde par écriture, une fraction de pour cent d’un cœur. L’étiquette IPS de l’acolyte n’a pas de
  graphe et ne lit rien de tout ça.
- Seul le graphe bouge : il redessine ses propres barres 30 fois par seconde tant que les images arrivent, et s’arrête
  quand elles s’arrêtent. Les chiffres changent une fois par seconde (toutes les deux secondes pour l’étiquette IPS de l’acolyte). Le panneau se décale d’un pixel de temps
  en temps pour ménager l’OLED.
- Il tourne dans son propre processus : s’il plante un jour, Tandem ne plante pas, et il revient tout seul.
- **Coût du moniteur** affiche les chiffres mesurés, chacun en part d’un cœur de CPU sur la dernière minute : les
  relevés seuls, tout le processus du Moniteur avec son affichage, et le shell. Dans l’onglet Moniteur de Système, les
  relevés tournent dans Tandem, donc le chiffre du milieu y représente tout Tandem avec l’écran qu’il dessine (mesuré
  sur la Thor : environ 23 %, presque entièrement de l’affichage ; les relevés, environ 1 %).

<details>
<summary>D’où viennent les chiffres</summary>

| Chiffre | Source |
| --- | --- |
| IPS à l’écran, temps d’image, saccades | `dumpsys SurfaceFlinger --latency` pour la couche du jeu : l’heure de présentation de chaque image. N’importe quelle appli ou émulateur marche : Tandem liste les couches de l’appli (`dumpsys SurfaceFlinger --list`), les relève toutes une fois et garde celle dont les images continuent d’arriver (la couche BLAST d’une SurfaceView pour la plupart des émulateurs, la fenêtre de l’appli elle-même pour les applis NativeActivity et TextureView), et cherche à nouveau quand ses images s’arrêtent ou qu’une nouvelle surface apparaît |
| Quelle appli | le jeu de l’acolyte quand il est vraiment au premier plan sur un écran, sinon l’appli au premier plan sur l’écran du haut (`dumpsys window displays`), revérifié chaque fois qu’aucune couche n’a d’images |
| IPS du jeu | le `Android/data/<package>/files/ctl/frames.json` de Peanuts Native, quand il en écrit un (champs `written`, `game_fps`, `display_fps`, `target_fps`, `judder_ms`, `off_cadence`, `one_low_fps`, `bottleneck`, et `cap_fps` ou `interval` pour [la cible](#the-target) quand une version les écrit ; `target_fps` est l’estimation de Peanuts+ à partir des temps d’image, il ne sert donc que quand il n’y a pas de temps d’image) |
| Graphe, avec Peanuts Native | le schéma 2 du même fichier : `seq` (images comptées), `last_ns` et `now_ns` (CLOCK_MONOTONIC), `frame_us` (les 120 temps d’image les plus récents, en µs) ; le schéma 1 marche encore, avec les images de l’écran dans le graphe |
| Charge et fréquence du GPU | `/sys/class/kgsl/kgsl-3d0/` `gpu_busy_percentage`, `gpuclk`, `max_gpuclk`, `thermal_pwrlevel` |
| Charge et fréquences du CPU | `/proc/stat`, `cpu*/cpufreq/scaling_cur_freq` et `scaling_max_freq` |
| Chaleur | les zones thermiques du CPU, du GPU, de la coque et de la batterie, et l’état thermique d’Android |
| % du ventilateur | la ligne PWM du ventilateur de la Thor, `/sys/class/gpio5_pwm2/` `duty` divisé par `period` |
| Énergie | `current_now` × `voltage_now` de la batterie, ou le BatteryManager d’Android quand ces fichiers sont illisibles ; sans l’un ni l’autre, la carte affiche le niveau de batterie à la place |
| Mémoire | `/proc/meminfo` et `/proc/pressure/memory` |

Les images n’attendent jamais Shizuku seul. Peanuts Native+ (plus157 et suivants) envoie le même texte directement à
Tandem via le service qu’il lie pendant une partie, avec `gpu_ms` et `cpu_ms` (son temps GPU et CPU par image) en plus :
ses jeux sont donc chronométrés sans aucun shell, et la carte GPU affiche alors le temps GPU par image. Toute autre
appli est chronométrée via un shell : celui de Shizuku, sinon le root (`su`, demandé une fois ; un refus est retenu
pendant un jour). Sans l’un ni l’autre, le panneau dit clairement qu’il n’y a pas d’images à chronométrer, et seuls la
mémoire, la batterie, les fréquences et quelques températures s’affichent.

Pour vérifier quelle couche il chronomètre, lis le tag de log `TandemMonitor` : `Monitor follows <package>` donne
l’appli, et `Monitor times <package> on layer <name>` la couche, avec les couches écartées et pourquoi (pas d’images, ou
la dernière il y a longtemps). Ces lignes n’arrivent qu’une fois par changement ; avec **Coût du moniteur** activé,
chaque passage en revue des couches est consigné.

</details>
