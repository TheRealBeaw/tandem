# Streaming desde la PC de casa

Algunos juegos de PC son demasiado para una consola portátil. Con [Sunshine](https://github.com/LizardByte/Sunshine) en tu PC y [Moonlight](https://moonlight-stream.org/) en la consola, la PC corre el juego y lo transmite por tu red de casa, y los controles de la consola le llegan de vuelta a la PC.

Esta página recorre una configuración que funciona bien: una PC con Arch Linux y Hyprland, tarjeta gráfica NVIDIA y un monitor ultrawide. Casi todo sirve para cualquier PC con Linux.

> [!NOTE]
> Tandem no transmite nada por sí mismo: eso lo hace Moonlight. Tandem le da a cada juego transmitido su propio ícono, con arte, junto a tus otros juegos de PC, y abre Moonlight directo en ese juego; mira [Un ícono para cada juego transmitido](#a-tile-for-each-streamed-game).

## Qué necesitas

- Una PC con una tarjeta gráfica reciente, **conectada por cable al router** si se puede (si no, mira [Cuando se traba](#when-it-stutters)). El Wi-Fi del lado de la consola está bien; 5 GHz es mucho mejor que 2,4 GHz.
- Sunshine en la PC (en Arch, el paquete `sunshine` del AUR o del repositorio propio de LizardByte).
- Moonlight en la consola (`com.limelight`, de la Play Store o de las versiones de Moonlight en GitHub).
- Steam en la PC, si ahí están tus juegos.

## Configura Sunshine

Pon a transmitir la PC. Sunshine corre como servicio de usuario, así que arranca junto con tu sesión de escritorio:

```sh
systemctl --user enable --now sunshine
```

Su página web está en `https://localhost:47990`, en la PC. La primera vez te pide elegir un usuario y una contraseña; el navegador te advierte sobre el certificado, que Sunshine se hizo a sí mismo.

Los ajustes viven en `~/.config/sunshine/sunshine.conf`. En una PC con Hyprland y tarjeta NVIDIA importan dos líneas:

```ini
# Encode on the graphics card (NVENC), which costs the game almost nothing.
encoder = nvenc
# Capture the screen through Wayland's wlroots protocol, which Hyprland supports.
capture = wlr
```

Reinicia Sunshine después de cambiar el archivo:

```sh
systemctl --user restart sunshine
```

<details>
<summary>Por qué no la captura KMS</summary>

La otra forma de capturar de Sunshine, KMS, lee la pantalla directo del driver de la tarjeta gráfica. Necesita permisos extra (`cap_sys_admin` en el binario de Sunshine) y, corriendo como servicio de usuario de systemd, en esta configuración no logró capturar nada. `capture = wlr` no necesita nada de eso.

</details>

## Transmite a 1920×1080 desde un ultrawide

Una pantalla ultrawide transmitida tal cual deja barras negras en la consola, o una imagen estirada. Sunshine puede correr un comando antes de que empiece una transmisión y otro cuando termina (un “prep command”), así que el monitor puede cambiar a 1920×1080 para la transmisión y volver después.

1. Busca el nombre de tu monitor y su modo habitual:

   ```sh
   hyprctl monitors
   ```

2. Agrega los prep commands a la app en `~/.config/sunshine/apps.json` (o en la página web, en **Applications**). Aquí el monitor es `DP-1` y su modo habitual es 3440×1440 a 144 Hz; usa los tuyos:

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
> Si el prep command no hace nada, es que `hyprctl` no encuentra el Hyprland en marcha, algo que hace a través del entorno de la sesión. Deja que el servicio de usuario vea ese entorno agregando esto a `hyprland.conf` y volviendo a iniciar sesión:
>
> ```ini
> exec-once = systemctl --user import-environment WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_RUNTIME_DIR
> ```

## Empareja Moonlight

Conecta la consola con la PC una vez. En la misma red, Moonlight suele encontrar la PC solo. Si no lo hace (una PC en otra subred, o una red que bloquea la detección), agrégala por dirección:

1. En la PC, busca su dirección en tu red de casa: `ip -4 addr`.
2. En Moonlight, toca **+** (agregar PC manualmente) y escribe esa dirección.
3. Toca la PC. Moonlight muestra un PIN de cuatro dígitos.
4. Escribe el PIN en la página web de Sunshine, en **PIN**, con un nombre para la consola.

Ya emparejada, Moonlight lista las apps de `apps.json`. En los ajustes de Moonlight, **1080p a 60 FPS y una tasa de bits de unos 20 a 40 Mbps** le van bien a una consola con buen Wi-Fi.

<details>
<summary>Emparejar desde la línea de comandos de la PC</summary>

Esto ayuda cuando estás en la consola y no tienes la pantalla de la PC a mano. Las versiones recientes de Sunshine piden, junto con el PIN, el id de la solicitud de emparejamiento que está esperando: primero pídelo y luego manda los dos (con tu usuario y contraseña de Sunshine, y el PIN que muestra Moonlight):

```sh
# What is waiting to be paired, with its pairing_id
curl -sk -u USER:PASSWORD https://localhost:47990/api/pin

# Answer it
curl -sk -u USER:PASSWORD -X POST https://localhost:47990/api/pin \
  -H 'Content-Type: application/json' \
  -d '{"pin": "1234", "name": "Handheld", "pairing_id": "ID-FROM-ABOVE"}'
```

Las versiones más viejas de Sunshine solo piden `pin` y `name`.

</details>

## Juegos de Windows en un disco de Linux

Si la PC también tiene Windows, sus juegos de Steam se pueden jugar en Linux con Proton sin volver a descargarlos. En muchas configuraciones, Linux monta un disco de Windows (NTFS) como solo lectura, y Steam no puede correr juegos desde una biblioteca en la que no puede escribir, así que mejor cópialos a una biblioteca de Steam en un disco de Linux.

> [!IMPORTANT]
> Copia con Steam cerrado, y deja el manifiesto y el nombre de la carpeta como estaban, porque el manifiesto nombra la carpeta.

1. En Steam para Linux, agrega una carpeta de biblioteca en un disco de Linux: **Steam › Settings › Storage › Add drive**. Digamos que es `~/Games/SteamLibrary`.
2. Copia la carpeta del juego desde `steamapps/common/` de la biblioteca de Windows a `steamapps/common/` de la biblioteca nueva:

   ```sh
   cp -a "/mnt/windows/Program Files (x86)/Steam/steamapps/common/Some Game" ~/Games/SteamLibrary/steamapps/common/
   ```

3. Copia también el manifiesto del juego. Es `steamapps/appmanifest_<app id>.acf` en la biblioteca de Windows, y le dice a Steam que el juego está instalado (el app id está en la dirección de la página del juego en la tienda):

   ```sh
   cp "/mnt/windows/Program Files (x86)/Steam/steamapps/appmanifest_123456.acf" ~/Games/SteamLibrary/steamapps/
   ```

4. Reinicia Steam. El juego aparece como instalado; Steam revisa los archivos y solo descarga lo que cambió. En **Properties › Compatibility** del juego, elige una versión de Proton si Steam no lo hace por su cuenta.

## Un ícono para cada juego transmitido

Dale a un juego transmitido su propio ícono en Tandem, para que un solo <kbd>A</kbd> te deje directo adentro.

Un juego transmitido es un pequeño archivo de texto en `ROMs/windows` (o `ROMs/pc`, `ROMs/steam`) con el nombre del juego y terminado en `.moonlight`. Aparece junto a tus otros juegos de PC, y al presionar <kbd>A</kbd> abre Moonlight directo en él, sin pasar por la lista de PC ni de apps:

```
[uuid] 01234567-89AB-CDEF-0123-456789ABCDEF
[appid] 1234567890
```

- **`[uuid]`** es el id de la PC en Moonlight. En la PC: `curl -s http://localhost:47989/serverinfo | grep -o '<uniqueid>[^<]*'`.
- **`[appid]`** es el número que Sunshine le da a la app (cómo sacarlo está más abajo). Con un id equivocado terminas en la lista de apps de la PC en Moonlight en vez de en el juego.
- **`[steam]`** (opcional) es el app id de Steam del juego, el número en su dirección de la tienda (`store.steampowered.com/app/620/…` es `620`). El `[appid]` de Sunshine no lo puede reemplazar, porque es un hash del nombre, así que solo esta línea le trae a su ícono los [logros de Steam](library.md#steam-achievements) del juego. Moonlight la ignora.

<details>
<summary>Cómo sacar el [appid]</summary>

Para una app sin imagen propia en `apps.json`, es el CRC32 del nombre de la app, como número de 32 bits con signo, sin el signo:

```sh
python3 -c "import zlib,ctypes,sys; print(abs(ctypes.c_int32(zlib.crc32(sys.argv[1].encode())).value))" "Some Game"
```

Con imagen, Sunshine suma el SHA-256 de la imagen a lo que calcula; sin imagen el id se queda simple, y el arte de todos modos lo pone Tandem.

</details>

Estos archivos siempre los abre Moonlight: GameNative, DroidDeck y Winlator nunca se ofrecen para ellos, sea cual sea el emulador del sistema. El arte funciona como en cualquier juego: escrapéalo, o copia imágenes con el mismo nombre que el archivo en `ROMs/downloaded_media/windows/` (mira [Juegos de Windows y Steam](library.md#windows-and-steam-games)).

**Escribir en la transmisión.** Mientras juegas algo transmitido, **Deck**, entre las herramientas del compañero, te da un teclado y un trackpad para él (con Shizuku): escribe una contraseña o una línea de chat, o mueve el puntero de la PC, sin el teclado en pantalla de Moonlight. Mira [el Deck](ayn-thor.md#the-deck). Si Moonlight está configurado para capturar el mouse, su puntero puede ignorar el del Deck; el modo de mouse normal sí funciona.

> [!TIP]
> **Salir y volver.** Activa **Picture-in-picture** en los ajustes de Moonlight. Así <kbd>Home</kbd> encoge la transmisión a una ventanita, todavía conectada, en vez de cortarla, y al presionar <kbd>A</kbd> sobre el juego en Tandem ([continuar](resume.md)) se vuelve a abrir al instante. Sin eso, <kbd>Home</kbd> corta la conexión y al volver se reconecta.

## Sesiones estilo consola

Haz que una transmisión se porte como una consola: eliges un juego, juegas, sales, y la PC se arregla sola.

Los prep commands de arriba solo cambian el modo del monitor: el escritorio sigue en el monitor, el juego hay que iniciarlo desde Steam dentro de la transmisión y nada lo cierra después. `tools/streaming/stream-session`, en este repositorio, lo resuelve en una PC con Hyprland:

| Cuándo | Qué pasa en la PC |
| --- | --- |
| Empieza una transmisión | Se crea una pantalla virtual (headless) de 1920×1080 y se apaga el monitor real, así que la transmisión muestra solo el juego y en el cuarto no se ve nada. El bloqueo por inactividad, la atenuación y el apagado de pantalla quedan en pausa durante la sesión. |
| Se pide el juego | Steam arranca en segundo plano si no está abierto, y se le pide el juego cada diez segundos hasta que aparece su proceso (Steam ignora la solicitud mientras sigue arrancando). |
| El juego se cierra, o eliges **Quit session** en Moonlight | El juego y Steam se cierran, el monitor vuelve a su modo habitual y se quita la pantalla virtual. |
| Moonlight se cierra y no vuelve en 90 segundos | El watchdog termina la sesión de la misma forma. |
| Sunshine se cae | El watchdog restaura la PC y vuelve a arrancar Sunshine. |

Para configurarlo:

1. Copia `stream-session` a `~/.local/bin/` y `stream-watch.service` a `~/.config/systemd/user/`.
2. Escribe `~/.config/stream-session.conf` con tu monitor (las primeras líneas del script listan todos los ajustes):

   ```sh
   MON=DP-1
   MON_MODE="3440x1440@144,0x0,1"
   SUNSHINE=sunshine.service
   WEB_USER=your-sunshine-username
   ```

   El watchdog cierra una sesión abandonada a través de la página web de Sunshine, así que pon la contraseña de esa página, sola, en `~/.config/sunshine/webui-password` (modo 600).
3. Dale a cada juego una entrada en `apps.json` que corra el script. Las dos palabras después de `game` son el app id de Steam y el nombre del `.exe` del juego sin la extensión (como lo muestra `pgrep -af '\.exe'` mientras el juego corre):

   ```json
   {
     "name": "Some Game",
     "cmd": "stream-session game 123456 SomeGame-Win64-Shipping",
     "auto-detach": "false",
     "prep-cmd": [{ "do": "stream-session start", "undo": "stream-session stop" }]
   }
   ```

   Sunshine necesita `~/.local/bin` en su path: `"env": { "PATH": "$(PATH):$(HOME)/.local/bin" }`.
4. Arranca todo con la sesión de escritorio, en `hyprland.conf`. La primera línea devuelve el monitor después de un crash o un reinicio a mitad de transmisión; la última es un atajo para terminar una sesión desde el teclado de la PC:

   ```ini
   exec-once = stream-session restore
   exec-once = systemctl --user import-environment DISPLAY WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_CURRENT_DESKTOP && systemctl --user restart sunshine.service stream-watch.service
   bind = SUPER CTRL, F12, exec, stream-session stop
   ```

Lo que hizo el script, y cuándo, queda en `~/.local/state/stream-session.log`.

<details>
<summary>Una PC bloqueada</summary>

Con el monitor apagado, una sesión bloqueada muestra su pantalla de bloqueo en la transmisión. Escribe la contraseña con el teclado en pantalla de Moonlight, o pon `UNLOCK=1` en `stream-session.conf`: así una transmisión desbloquea la sesión (hyprlock) y la vuelve a bloquear al terminar.

Eso deja entrar a la PC a cualquiera que tenga una consola emparejada, sin contraseña, así que viene apagado a menos que lo pidas. Después de un reinicio, alguien igual tiene que iniciar sesión una vez en la PC: Sunshine arranca con la sesión de escritorio.

</details>

> [!NOTE]
> Si lo inicias por SSH, Sunshine no tiene escritorio que capturar y se detiene con “Unable to find display or encoder”. Inícialo desde la sesión (la línea `exec-once` de arriba), o antes pásale al servicio de usuario el `WAYLAND_DISPLAY` y el `HYPRLAND_INSTANCE_SIGNATURE` de la sesión con `systemctl --user set-environment`.

## Cuando se traba

Revisa esto en orden; cada punto fue una causa real en la configuración que describe esta página.

1. **Los ajustes de Moonlight.** Moonlight empieza en 720p y con una tasa de bits baja, y eso se ve como gráficos en calidad baja. Pon 1080p, 60 FPS y de 20 a 40 Mbps.
2. **Los ajustes del juego en la PC.** Un juego copiado desde Windows empieza con lo que detecte Proton; revisa su menú de gráficos una vez.
3. **Algo más ocupando la tarjeta gráfica.** `nvidia-smi` lista qué usa su memoria. Aquí, un servidor de modelos de IA local que quedó abierto se comía 7 de 12 GB y le bajaba a la mitad los fps al juego.
4. **El Wi-Fi de la PC.** Un cable de la PC al router es el arreglo que siempre funciona. Si la PC tiene que ir por Wi-Fi, mide antes de adivinar: el “slow connection to PC” de Moonlight significa que los paquetes llegan tarde, no que se pierden.

### Una PC con Wi-Fi 6 detrás de un gateway que reparte los turnos de subida

¿La señal y la velocidad del enlace se ven perfectas, pero la transmisión se traba? Puede que sea esto.

Algunos gateways les dicen a los clientes Wi-Fi 6 que no envíen cuando quieran, sino que esperen a que el gateway les dé turno (una regla “MU EDCA” en el beacon del gateway, con `AIFSN 0`). Una tarjeta Wi-Fi 6 obedece; una Wi-Fi 5 ni se entera. Una PC que transmite casi solo envía, así que cada paquete de video espera su turno.

**El arreglo:** si la PC envía mucho peor de lo que recibe, conéctala como Wi-Fi 5. Con NetworkManager y wpa_supplicant (usa el nombre de tu interfaz, de `ip link`):

```sh
sudo wpa_cli -i wlan0 set_network 0 disable_he 1 && sudo wpa_cli -i wlan0 reassociate
iw dev wlan0 link    # "VHT-MCS" in the bitrate lines means Wi-Fi 5; "HE-MCS" is Wi-Fi 6
```

Eso dura hasta que el Wi-Fi se reconecta. `tools/streaming/50-wifi5-uplink` lo hace en cada conexión: pon `IFACE` en el archivo e instálalo como root en `/etc/NetworkManager/dispatcher.d/` con modo 755. El enlace sigue yendo a varios cientos de Mbit/s, mucho más de lo que necesita una transmisión.

<details>
<summary>Cómo comprobarlo, y lo que se midió aquí</summary>

Manda un flujo a ritmo constante entre la PC y otra computadora de la misma red con `tools/streaming/udpprobe.py`, en los dos sentidos:

```sh
# on the PC
python3 udpprobe.py serve 47555
# on the other computer: the PC sends 40 Mbit/s for 10 s, then this one sends
python3 udpprobe.py down PC-ADDRESS 47555 40 10
python3 udpprobe.py up   PC-ADDRESS 47555 40 10
```

Muestra qué tan tarde llegaron los paquetes, comparados con el más rápido. Medido aquí, en el gateway Wi-Fi 6 de un proveedor de internet, con una tarjeta MediaTek MT7922 en la PC, con la PC sin carga:

| Quién envía | Retraso típico | Paquetes con más de 16 ms de retraso | Cortes de más de 30 ms en 10 s | Peor caso |
| --- | --- | --- | --- | --- |
| La PC, conectada como Wi-Fi 6 | 8,5 a 9,5 ms | 18 a 23 % | 31 a 52 | 320 a 710 ms |
| La PC, conectada como Wi-Fi 5 | 2,6 a 3,0 ms | 2 a 4 % | 4 a 9 | 37 a 81 ms |
| Una laptop con tarjeta Wi-Fi 5 | 1,7 a 2,5 ms | 1 a 4 % | 2 a 11 | 36 a 90 ms |

</details>

<details>
<summary>Dos arreglos menores en la misma tarjeta, y canales saturados</summary>

- **Ahorro de energía de PCIe.** `options mt7921e disable_aspm=Y` en `/etc/modprobe.d/mt7921e.conf`, y luego reinicia. Antes, los pings al router promediaban de 70 a 110 ms con carga; después, de 15 a 18 ms.
- **Ahorro de energía del Wi-Fi.** `nmcli connection modify "<network>" 802-11-wireless.powersave 2`.

Un canal saturado (muchas redes de vecinos en el tuyo) agrega de 30 a 60 ms de jitter a todos los dispositivos, y la PC no puede arreglarlo; un cable la saca del problema.

</details>

### Otras cosas que vimos

- **La ventana de Steam parpadea o sus páginas nunca cargan durante una transmisión.** Con solo una pantalla virtual, el navegador integrado de Steam se reiniciaba cada diez segundos. Por eso `stream-session` arranca Steam con `-cef-disable-gpu`.
- **El juego se cierra cuando el mando se reconecta.** Un juego se caía cada vez que Moonlight se reconectaba. Con picture-in-picture activado, <kbd>Home</kbd> ya no desconecta, y así se evita.
- La página web de Sunshine tiene una página **Troubleshooting** con su registro; ahí se ve primero una captura o un codificador que falló.
