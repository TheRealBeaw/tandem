# Streamer depuis un PC à la maison

Certains jeux PC sont trop gros pour une console portable. Avec [Sunshine](https://github.com/LizardByte/Sunshine) sur ton PC et [Moonlight](https://moonlight-stream.org/) sur la console, le PC fait tourner le jeu et le streame sur ton réseau local, pendant que les commandes de la console repartent vers le PC.

Cette page suit une configuration qui marche bien : un PC sous Arch Linux avec Hyprland, une carte graphique NVIDIA et un écran ultra-large. L’essentiel vaut pour n’importe quel PC sous Linux.

> [!NOTE]
> Tandem ne streame rien lui-même : c’est le boulot de Moonlight. Tandem donne à chaque jeu streamé sa propre vignette, avec ses visuels, à côté de tes autres jeux PC, et ouvre Moonlight directement sur ce jeu ; voir [Une vignette pour chaque jeu streamé](#a-tile-for-each-streamed-game).

## Ce qu’il te faut

- Un PC avec une carte graphique récente, **relié à ta box par câble** si possible (voir [Quand ça saccade](#when-it-stutters) sinon). Côté console, le Wi-Fi suffit ; le 5 GHz est bien meilleur que le 2,4 GHz.
- Sunshine sur le PC (sous Arch, le paquet `sunshine` de l’AUR ou du dépôt de LizardByte).
- Moonlight sur la console (`com.limelight`, depuis le Play Store ou les versions GitHub de Moonlight).
- Steam sur le PC, si c’est là que sont tes jeux.

## Installer Sunshine

D’abord, faire streamer le PC. Sunshine tourne comme service utilisateur, il démarre donc avec ta session de bureau :

```sh
systemctl --user enable --now sunshine
```

Sa page web est à l’adresse `https://localhost:47990` sur le PC. À la première visite, tu choisis un nom d’utilisateur et un mot de passe ; le navigateur râle à propos du certificat, que Sunshine a fabriqué lui-même.

Les réglages sont dans `~/.config/sunshine/sunshine.conf`. Deux lignes comptent sur un PC Hyprland avec une carte NVIDIA :

```ini
# Encode on the graphics card (NVENC), which costs the game almost nothing.
encoder = nvenc
# Capture the screen through Wayland's wlroots protocol, which Hyprland supports.
capture = wlr
```

Redémarre Sunshine après avoir modifié le fichier :

```sh
systemctl --user restart sunshine
```

<details>
<summary>Pourquoi pas la capture KMS</summary>

L’autre méthode de capture de Sunshine, KMS, lit l’écran directement depuis le pilote graphique. Elle demande des droits en plus (`cap_sys_admin` sur le binaire de Sunshine), et lancée comme service utilisateur systemd, elle n’a rien capturé du tout dans cette configuration. `capture = wlr` n’a besoin de rien de tout ça.

</details>

## Streamer en 1920×1080 depuis un écran ultra-large

Un écran ultra-large streamé tel quel laisse des bandes noires sur la console, ou une image étirée. Sunshine peut lancer une commande avant le début d’un stream et une autre à la fin (une « prep command »), pour que l’écran passe en 1920×1080 le temps du stream, puis revienne comme avant.

1. Trouve le nom de ton écran et son mode habituel :

   ```sh
   hyprctl monitors
   ```

2. Ajoute les prep commands à l’appli dans `~/.config/sunshine/apps.json` (ou dans la page web, sous **Applications**). Ici, l’écran s’appelle `DP-1` et son mode habituel est 3440×1440 à 144 Hz ; mets les tiens :

   ```json
   {
     "env": {},
     "apps": [
       {
         "name": "Desktop",
         "prep-cmd": [
           {
             "do": "hyprctl keyword monitor DP-1,1920x1080@60,0x0,1",
             "undo": "hyprctl keyword monitor DP-1,3440x1440@144,0x0,1"
           }
         ]
       },
       {
         "name": "Steam Big Picture",
         "detached": ["setsid steam steam://open/bigpicture"],
         "prep-cmd": [
           {
             "do": "hyprctl keyword monitor DP-1,1920x1080@60,0x0,1",
             "undo": "hyprctl keyword monitor DP-1,3440x1440@144,0x0,1"
           }
         ]
       }
     ]
   }
   ```

> [!TIP]
> Si la prep command ne fait rien, c’est que `hyprctl` ne trouve pas le Hyprland en cours, qu’il repère grâce à l’environnement de la session. Donne cet environnement au service utilisateur en ajoutant ceci à `hyprland.conf`, puis reconnecte-toi :
>
> ```ini
> exec-once = systemctl --user import-environment WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_RUNTIME_DIR
> ```

## Appairer Moonlight

Relie la console au PC une bonne fois pour toutes. Sur le même réseau, Moonlight trouve généralement le PC tout seul. Sinon (un PC sur un autre sous-réseau, ou un réseau qui bloque la découverte), ajoute-le par son adresse :

1. Sur le PC, trouve son adresse sur ton réseau local : `ip -4 addr`.
2. Dans Moonlight, touche **+** (ajouter un PC manuellement) et saisis cette adresse.
3. Touche le PC. Moonlight affiche un code PIN à quatre chiffres.
4. Saisis ce code dans la page web de Sunshine, sous **PIN**, avec un nom pour la console.

Une fois l’appairage fait, Moonlight liste les applis de `apps.json`. Dans les réglages de Moonlight, **1080p à 60 FPS et un débit d’environ 20 à 40 Mbit/s** conviennent bien à une console sur un bon Wi-Fi.

<details>
<summary>Appairer depuis la ligne de commande du PC</summary>

Pratique quand tu es sur la console et que l’écran du PC n’est pas sous la main. Les versions récentes de Sunshine veulent l’identifiant de la demande d’appairage en attente en plus du code PIN : demande-le d’abord, puis envoie les deux (avec ton nom d’utilisateur et ton mot de passe Sunshine, et le code PIN affiché par Moonlight) :

```sh
# What is waiting to be paired, with its pairing_id
curl -sk -u USER:PASSWORD https://localhost:47990/api/pin

# Answer it
curl -sk -u USER:PASSWORD -X POST https://localhost:47990/api/pin \
  -H 'Content-Type: application/json' \
  -d '{"pin": "1234", "name": "Handheld", "pairing_id": "ID-FROM-ABOVE"}'
```

Les anciennes versions de Sunshine ne prennent que `pin` et `name`.

</details>

## Des jeux Windows sur un disque Linux

Si le PC a aussi Windows, ses jeux Steam peuvent tourner sous Linux grâce à Proton, sans les retélécharger. Dans beaucoup de configurations, Linux monte un disque Windows (NTFS) en lecture seule, et Steam ne lance pas de jeux depuis une bibliothèque où il ne peut pas écrire : copie-les plutôt dans une bibliothèque Steam sur un disque Linux.

> [!IMPORTANT]
> Copie avec Steam fermé, et garde le manifeste et le nom du dossier tels quels, puisque le manifeste nomme le dossier.

1. Dans Steam sous Linux, ajoute un dossier de bibliothèque sur un disque Linux : **Steam › Paramètres › Stockage › Ajouter un disque**. Disons `~/Games/SteamLibrary`.
2. Copie le dossier du jeu depuis le `steamapps/common/` de la bibliothèque Windows vers le `steamapps/common/` de la nouvelle bibliothèque :

   ```sh
   cp -a "/mnt/windows/Program Files (x86)/Steam/steamapps/common/Some Game" ~/Games/SteamLibrary/steamapps/common/
   ```

3. Copie aussi le manifeste du jeu. C’est `steamapps/appmanifest_<app id>.acf` dans la bibliothèque Windows, et c’est lui qui dit à Steam que le jeu est installé (l’app id est dans l’adresse de la page du jeu sur la boutique Steam) :

   ```sh
   cp "/mnt/windows/Program Files (x86)/Steam/steamapps/appmanifest_123456.acf" ~/Games/SteamLibrary/steamapps/
   ```

4. Redémarre Steam. Le jeu apparaît comme installé ; Steam vérifie les fichiers et ne télécharge que ce qui diffère. Dans **Propriétés › Compatibilité** du jeu, choisis une version de Proton si Steam ne le fait pas tout seul.

## Une vignette pour chaque jeu streamé

Donne à un jeu streamé sa propre vignette dans Tandem : une pression sur <kbd>A</kbd> et tu es directement dedans.

Un jeu streamé, c’est un petit fichier texte dans `ROMs/windows` (ou `ROMs/pc`, `ROMs/steam`), au nom du jeu et terminé par `.moonlight`. Il apparaît avec tes autres jeux PC, et <kbd>A</kbd> ouvre Moonlight directement dessus, sans passer par la liste des PC ou des applis :

```
[uuid] 01234567-89AB-CDEF-0123-456789ABCDEF
[appid] 1234567890
```

- **`[uuid]`**, c’est l’identifiant du PC dans Moonlight. Sur le PC : `curl -s http://localhost:47989/serverinfo | grep -o '<uniqueid>[^<]*'`.
- **`[appid]`**, c’est le numéro que Sunshine donne à l’appli (comment le calculer, c’est plus bas). Avec un mauvais numéro, tu atterris sur la liste des applis du PC dans Moonlight au lieu du jeu.
- **`[steam]`** (facultatif), c’est l’app id Steam du jeu, le numéro dans l’adresse de sa page sur la boutique (`store.steampowered.com/app/620/…` donne `620`). Le `[appid]` de Sunshine ne peut pas le remplacer, puisque c’est un hachage du nom : seule cette ligne amène les [succès Steam](library.md#steam-achievements) du jeu sur sa vignette. Moonlight l’ignore.

<details>
<summary>Calculer le [appid]</summary>

Pour une appli sans image à elle dans `apps.json`, c’est le CRC32 du nom de l’appli, vu comme un entier signé sur 32 bits, sans son signe :

```sh
python3 -c "import zlib,ctypes,sys; print(abs(ctypes.c_int32(zlib.crc32(sys.argv[1].encode())).value))" "Some Game"
```

Avec une image, Sunshine ajoute le SHA-256 de l’image à ce qu’il hache ; laisser l’image de côté garde un identifiant simple, et de toute façon les visuels viennent de Tandem.

</details>

Ces fichiers s’ouvrent toujours dans Moonlight : GameNative, DroidDeck et Winlator ne sont jamais proposés pour eux, quel que soit l’émulateur du système. Les visuels marchent comme pour n’importe quel jeu : scrape-les, ou copie des images au même nom que le fichier dans `ROMs/downloaded_media/windows/` (voir [Jeux Windows et Steam](library.md#windows-and-steam-games)).

**Taper dans le stream.** Pendant qu’un jeu streamé tourne, **Deck**, parmi les outils de l’acolyte, te donne un clavier et un pavé tactile pour lui (avec Shizuku) : tape un mot de passe ou un message de chat, ou déplace le pointeur du PC, sans passer par le clavier à l’écran de Moonlight. Voir [le Deck](ayn-thor.md#the-deck). Si Moonlight est réglé pour capturer la souris, son pointeur peut ignorer celui du Deck ; le mode souris simple, lui, marche.

> [!TIP]
> **Partir et revenir.** Active **Picture-in-picture** dans les réglages de Moonlight. <kbd>Home</kbd> réduit alors le stream à une petite fenêtre, toujours connectée, au lieu de le couper, et <kbd>A</kbd> sur le jeu dans Tandem ([reprise](resume.md)) le rouvre aussitôt. Sans ça, <kbd>Home</kbd> coupe la connexion et revenir relance la connexion.

## Des sessions façon console

Fais qu’un stream se comporte comme une console : choisir un jeu, jouer, quitter, et le PC range derrière lui.

Les prep commands plus haut ne changent que le mode de l’écran : le bureau reste affiché sur l’écran, il faut lancer le jeu depuis Steam dans le stream, et rien ne le ferme ensuite. `tools/streaming/stream-session`, dans ce dépôt, règle tout ça sur un PC Hyprland :

| Quand | Ce qui se passe sur le PC |
| --- | --- |
| Un stream commence | Un écran virtuel 1920×1080 est créé et le vrai écran s’éteint : le stream ne montre que le jeu, et rien ne s’affiche dans la pièce. Le verrouillage automatique, l’assombrissement et la mise en veille de l’écran sont suspendus le temps de la session. |
| Le jeu est demandé | Steam démarre en arrière-plan s’il n’est pas lancé, et on lui demande le jeu toutes les dix secondes jusqu’à ce que le processus du jeu apparaisse (Steam ignore la demande tant qu’il démarre encore). |
| Le jeu se ferme, ou tu choisis **Quitter la session** dans Moonlight | Le jeu et Steam se ferment, l’écran revient dans son mode habituel et l’écran virtuel est supprimé. |
| Moonlight est fermé et ne revient pas pendant 90 secondes | Le chien de garde termine la session de la même façon. |
| Sunshine plante | Le chien de garde remet le PC en état et relance Sunshine. |

Pour l’installer :

1. Copie `stream-session` dans `~/.local/bin/` et `stream-watch.service` dans `~/.config/systemd/user/`.
2. Écris `~/.config/stream-session.conf` avec ton écran (les premières lignes du script listent tous les réglages) :

   ```sh
   MON=DP-1
   MON_MODE="3440x1440@144,0x0,1"
   SUNSHINE=sunshine.service
   WEB_USER=your-sunshine-username
   ```

   Le chien de garde ferme une session abandonnée via la page web de Sunshine : mets donc le mot de passe de cette page, tout seul, dans `~/.config/sunshine/webui-password` (mode 600).
3. Donne à chaque jeu une entrée dans `apps.json` qui lance le script. Les deux mots après `game` sont l’app id Steam et le nom du `.exe` du jeu sans l’extension (tel que `pgrep -af '\.exe'` l’affiche pendant que le jeu tourne) :

   ```json
   {
     "name": "Some Game",
     "cmd": "stream-session game 123456 SomeGame-Win64-Shipping",
     "auto-detach": "false",
     "prep-cmd": [{ "do": "stream-session start", "undo": "stream-session stop" }]
   }
   ```

   Sunshine a besoin de `~/.local/bin` dans son chemin : `"env": { "PATH": "$(PATH):$(HOME)/.local/bin" }`.
4. Lance le tout avec la session de bureau, dans `hyprland.conf`. La première ligne rallume l’écran après un plantage ou un redémarrage en plein stream ; la dernière ajoute un raccourci pour terminer une session depuis le clavier du PC :

   ```ini
   exec-once = stream-session restore
   exec-once = systemctl --user import-environment DISPLAY WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_CURRENT_DESKTOP && systemctl --user restart sunshine.service stream-watch.service
   bind = SUPER CTRL, F12, exec, stream-session stop
   ```

Ce que le script a fait, et quand, est noté dans `~/.local/state/stream-session.log`.

<details>
<summary>Un PC verrouillé</summary>

Écran éteint, une session verrouillée affiche son écran de verrouillage dans le stream. Tape le mot de passe avec le clavier à l’écran de Moonlight, ou mets `UNLOCK=1` dans `stream-session.conf` : un stream déverrouille alors la session (hyprlock) et la reverrouille à la fin.

Du coup, n’importe qui avec une console appairée entre dans le PC sans mot de passe : c’est donc désactivé sauf si tu le demandes. Après un redémarrage, il faut quand même que quelqu’un se connecte une fois sur le PC : Sunshine démarre avec la session de bureau.

</details>

> [!NOTE]
> Lancé via SSH, Sunshine n’a aucun bureau à capturer et s’arrête sur « Unable to find display or encoder ». Lance-le depuis la session (la ligne `exec-once` plus haut), ou donne d’abord au service utilisateur les `WAYLAND_DISPLAY` et `HYPRLAND_INSTANCE_SIGNATURE` de la session avec `systemctl --user set-environment`.

## Quand ça saccade

Passe ces points dans l’ordre ; chacun a été une vraie cause dans la configuration décrite ici.

1. **Les réglages de Moonlight.** Il démarre en 720p avec un débit bas, ce qui ressemble à des graphismes au rabais. Mets 1080p, 60 FPS et 20 à 40 Mbit/s.
2. **Les réglages du jeu sur le PC.** Un jeu copié depuis Windows démarre avec ce que Proton détecte ; jette un œil une fois à son menu graphique.
3. **Autre chose qui accapare la carte graphique.** `nvidia-smi` liste ce qui occupe sa mémoire. Ici, un serveur de modèle d’IA local resté lancé prenait 7 Go sur 12 et divisait par deux la fréquence d’images du jeu.
4. **Le Wi-Fi du PC.** Un câble entre le PC et la box, c’est la solution qui marche à tous les coups. Si le PC doit rester en Wi-Fi, mesure avant de deviner : le « slow connection to PC » de Moonlight veut dire que les paquets arrivent en retard, pas qu’ils se perdent.

### Un PC en Wi-Fi 6 derrière une box qui planifie l’envoi

Le signal et le débit du lien sont parfaits, mais le stream saccade ? C’est peut-être pour ça.

Certaines box demandent aux clients Wi-Fi 6 de ne pas émettre quand bon leur semble, mais d’attendre que la box leur donne leur tour (une règle « MU EDCA » dans la balise de la box, avec `AIFSN 0`). Une carte Wi-Fi 6 obéit ; une carte Wi-Fi 5 n’en entend jamais parler. Un PC qui streame ne fait presque qu’émettre, alors chaque paquet vidéo attend son tour.

**La solution :** si le PC émet bien moins bien qu’il ne reçoit, connecte-le en Wi-Fi 5. Avec NetworkManager et wpa_supplicant (mets le nom de ton interface, donné par `ip link`) :

```sh
sudo wpa_cli -i wlan0 set_network 0 disable_he 1 && sudo wpa_cli -i wlan0 reassociate
iw dev wlan0 link    # "VHT-MCS" in the bitrate lines means Wi-Fi 5; "HE-MCS" is Wi-Fi 6
```

Ça tient jusqu’à la prochaine reconnexion du Wi-Fi. `tools/streaming/50-wifi5-uplink` le refait à chaque connexion : règle `IFACE` dedans et installe-le en root dans `/etc/NetworkManager/dispatcher.d/` avec le mode 755. Le lien tourne encore à plusieurs centaines de Mbit/s, bien plus qu’il n’en faut pour un stream.

<details>
<summary>Comment vérifier, et ce que ça a donné ici</summary>

Envoie un flux cadencé entre le PC et un autre ordinateur du même réseau avec `tools/streaming/udpprobe.py`, dans les deux sens :

```sh
# on the PC
python3 udpprobe.py serve 47555
# on the other computer: the PC sends 40 Mbit/s for 10 s, then this one sends
python3 udpprobe.py down PC-ADDRESS 47555 40 10
python3 udpprobe.py up   PC-ADDRESS 47555 40 10
```

Il affiche le retard des paquets par rapport au plus rapide. Mesuré ici, sur la box Wi-Fi 6 d’un fournisseur d’accès, avec une carte MediaTek MT7922 dans le PC, PC au repos :

| Émetteur | Retard typique | Paquets en retard de plus de 16 ms | Blocages de plus de 30 ms en 10 s | Pire cas |
| --- | --- | --- | --- | --- |
| Le PC, connecté en Wi-Fi 6 | 8,5 à 9,5 ms | 18 à 23 % | 31 à 52 | 320 à 710 ms |
| Le PC, connecté en Wi-Fi 5 | 2,6 à 3,0 ms | 2 à 4 % | 4 à 9 | 37 à 81 ms |
| Un portable avec une carte Wi-Fi 5 | 1,7 à 2,5 ms | 1 à 4 % | 2 à 11 | 36 à 90 ms |

</details>

<details>
<summary>Deux petits correctifs pour la même carte, et les canaux encombrés</summary>

- **Économie d’énergie PCIe.** `options mt7921e disable_aspm=Y` dans `/etc/modprobe.d/mt7921e.conf`, puis un redémarrage. Avant, les pings vers la box faisaient en moyenne 70 à 110 ms sous charge ; après, 15 à 18 ms.
- **Économie d’énergie Wi-Fi.** `nmcli connection modify "<network>" 802-11-wireless.powersave 2`.

Un canal encombré (plein de réseaux voisins sur le tien) ajoute 30 à 60 ms de gigue à tous les appareils, et le PC n’y peut rien ; un câble le sort de là.

</details>

### Autres soucis rencontrés

- **La fenêtre de Steam clignote, ou ses pages ne chargent jamais pendant un stream.** Avec seulement un écran virtuel, le navigateur intégré de Steam redémarrait toutes les dix secondes. C’est pour ça que `stream-session` lance Steam avec `-cef-disable-gpu`.
- **Le jeu se ferme quand la manette se reconnecte.** Un jeu plantait à chaque reconnexion de Moonlight. Avec le Picture-in-picture activé, <kbd>Home</kbd> ne déconnecte plus, ce qui règle le problème.
- La page web de Sunshine a une page **Troubleshooting** avec son journal ; une capture ou un encodeur en échec s’y voit en premier.
