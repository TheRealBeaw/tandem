# Sistemas y emuladores

Qué sistemas conoce Tandem, qué emuladores inicia y cómo agregar los tuyos editando `platforms.json`: sin recompilar ni actualizar la app, solo cambias un archivo y vuelves a buscar.

## Lo que viene incluido

Tandem conoce 104 sistemas de entrada, y te ofrece cada emulador instalado que les sirva. Los más comunes:

| Sistema | Nombres de carpeta | Tipos de archivo principales | Emuladores |
| --- | --- | --- | --- |
| Nintendo 3DS | `n3ds`, `3ds` | `.3ds` `.cia` `.cci` `.cxi` `.3dsx` `.zcci` | Azahar, RetroArch (Citra) |
| Nintendo DS | `nds` | `.nds` `.dsi` `.zip` `.7z` | melonDS Dual, melonDS, DraStic, RetroArch |
| Nintendo Switch | `switch` | `.nsp` `.xci` `.nca` `.nro`, y paquetes `.nup` de Peanuts sin un volcado al lado | Eden Duo, Eden, Peanuts Native (los juegos que ha compilado), Asterwake (mira [Juegos de Switch](switch.md)) |
| Nintendo Switch 2 | `switch2` | Paquetes `.nup` de Banana Native y volcados desempaquetados | Banana Native, Asterwake (mira [Juegos de Switch](switch.md)) |
| Nintendo Wii U | `wiiu` | `.wux` `.wud` `.wua` `.rpx` `.wuhb` | Cemu |
| Wii, GameCube | `wii`, `gc` | `.iso` `.rvz` `.wbfs` `.gcz` | Dolphin, RetroArch |
| Nintendo 64 | `n64` | `.n64` `.z64` `.v64` `.zip` | RetroArch (Mupen64Plus-Next, ParaLLEl), Mupen64Plus FZ |
| NES, SNES | `nes`, `snes` | `.nes` `.sfc` `.smc` `.zip` | RetroArch (FCEUmm, Nestopia, Mesen, Snes9x, bsnes) |
| Game Boy, Color, Advance | `gb`, `gbc`, `gba` | `.gb` `.gbc` `.gba` `.zip` `.7z` | RetroArch (Gambatte, SameBoy, mGBA, gpSP) |
| PlayStation | `psx`, `ps1` | `.cue` `.chd` `.pbp` `.m3u` `.iso` | DuckStation, RetroArch, ARMSX1 |
| PlayStation 2 | `ps2` | `.iso` `.chd` `.cso` | ARMSX2, NetherSX2 |
| PSP | `psp` | `.iso` `.cso` `.chd` `.pbp` | PPSSPP |
| PS Vita | `psvita`, `vita` | `.dpt` `.psvita` | Vita3K, y ports nativos de juegos de Vita cada uno para su juego |
| PlayStation 4 | `ps4` | Accesos directos `.ps4` de una línea, mira [Juegos de PS4](#ps4-games) | Bachata S4 |
| Genesis, Master System, Game Gear | `genesis`, `megadrive`, `mastersystem`, `gamegear` | `.md` `.gen` `.sms` `.gg` `.zip` | RetroArch (Genesis Plus GX, PicoDrive) |
| Saturn, Dreamcast | `saturn`, `dreamcast` | `.chd` `.cue` `.gdi` `.cdi` | Yaba Sanshiro, Flycast, Redream, RetroArch |
| Arcade, Neo Geo | `arcade`, `mame`, `fbneo`, `neogeo` | `.zip` `.7z` `.chd` | RetroArch (FinalBurn Neo, MAME), MAME4droid |
| Windows | `windows`, `pc`, `steam` | `.steam` `.epic` `.pcgame` `.desktop` y otros accesos directos; `.moonlight` para [juegos transmitidos](streaming.md); los juegos instalados en DroidDeck o GameNative se suman solos ([cómo](library.md#games-installed-in-droiddeck-and-gamenative)) | GameNative, DroidDeck, Winlator, Moonlight (solo juegos transmitidos) |
| DOS, ScummVM | `dos`, `scummvm` | `.zip` `.dosz` `.exe` `.scummvm` | DOSBox Pure, ScummVM |

Un sistema solo aparece cuando su carpeta tiene al menos un juego. El [`platforms.json`](../../../../app/src/main/assets/platforms.json) incluido lista todos los sistemas, nombres de carpeta y tipos de archivo. Los juegos de PC son archivos de acceso directo; [Juegos de Windows y Steam](library.md#windows-and-steam-games) los explica.

### Juegos de PS4

Los juegos de PS4 se quedan instalados en la app que los juega; Tandem recibe un pequeño archivo de texto por juego en `ROMs/ps4`, con el title ID del juego:

```
[ps4_title_id] CUSA04943
```

Un archivo `.ps4` abre el juego en Bachata S4. Ponle al archivo el nombre del juego (`The Last Guardian.ps4`) y su arte y detalles (descripción, géneros, año) se encuentran como los de cualquier otro juego. ScreenScraper también reconoce el title ID, así que un archivo llamado solo `CUSA04943.ps4` igual se puede encontrar ahí. Si descargaste la base de datos de LaunchBox antes de agregar juegos de PS4, Tandem la vuelve a bajar con PS4 incluida en la siguiente conexión Wi-Fi y completa sus descripciones.

## La pantalla Sistemas y emuladores

Aquí eliges el emulador de cada sistema, activas o desactivas sistemas y agregas carpetas, todo sin tocar un archivo.

**Ajustes › Biblioteca y arte › Sistemas y emuladores** muestra todos los sistemas que conoce Tandem como una cuadrícula de íconos, cada uno con la imagen del sistema (la de tu paquete de íconos, como en el inicio, o el dibujo del dispositivo que hace Tandem), su nombre y cuántos juegos tiene, con el ícono del emulador que lo juega junto al número. Su esquina dice **Sin emulador**, **Desact.** o **Abajo** cuando corresponde.

- **Pestañas.** Tres pestañas arriba los ordenan, cada una con su número: **En tu biblioteca** (sistemas con juegos), **Desactivados** y **Más sistemas** (todavía sin juegos encontrados; agrega una carpeta para empezar). <kbd>L1</kbd> / <kbd>R1</kbd> pasan de una pestaña a otra.
- **Orden.** Primero van los sistemas con más juegos; los empatados van por fabricante, así que los sistemas de un mismo fabricante quedan juntos.
- **Buscar.** <kbd>X</kbd> (o el campo de búsqueda) busca por nombre, nombre corto o fabricante: “sega”, “gba”, “Sony”.

![Sistemas y emuladores: un campo de búsqueda y las pestañas En tu biblioteca, Desactivados y Más sistemas con sus números, sobre una cuadrícula de íconos de sistemas (3DS, DS, Switch, PC, Wii U, luego Game Boy, GBA, GBC y Vita), cada uno con su imagen, nombre, número de juegos e ícono del emulador.](../../site/assets/screenshots/guide/systems-emulators.webp "Sistemas y emuladores")

<kbd>A</kbd> sobre un sistema abre su página, con su imagen encima de su imagen destacada:

| Parte | Qué hace |
| --- | --- |
| Mostrar en la biblioteca | Un interruptor: activado (lo predeterminado) o desactivado. Un sistema desactivado desaparece de la biblioteca, con todo y juegos, y espera en **Desactivados** hasta que lo vuelvas a activar |
| Emuladores | Todos los emuladores que pueden correr el sistema, como tarjetas con sus íconos, primero los instalados: **Predeterminado** (marcado) en el que está en uso, **Instalado** en otro (<kbd>A</kbd> lo hace predeterminado), **Conseguirlo** en uno que no está instalado (abre Obtainium para una versión de GitHub si lo tienes, si no, la Play Store) |
| Iniciar juegos en | **Pantalla de arriba** (lo predeterminado) o **Pantalla de abajo**, dos tarjetas con un pequeño dibujo de las pantallas, para los juegos de este sistema. Manda el **Iniciar en** propio de un juego (<kbd>Y</kbd> › **Editar juego** › **Juego**) |
| Pantalla de abajo al jugar | Lo que muestra la pantalla de abajo mientras se juegan los juegos de este sistema, una tarjeta por opción: Arte del juego, Compañero de Tandem, Pantalla apagada, Dejar al emulador (y el Deck para juegos de PC). Sigue **Ajustes › Dos pantallas › Al jugar** hasta que elijas; 3DS y DS vienen con Dejar al emulador |
| Carpetas | Las carpetas del sistema que existen, como tarjetas: **Integrada** para los nombres de siempre, **Agregada** en una que agregaste tú (<kbd>A</kbd> la quita, con Deshacer). Los nombres de siempre que todavía no existen comparten una tarjeta **También busca en** |
| Agregar una carpeta… | Elige una carpeta más que tenga solo juegos de este sistema, en cualquier parte del dispositivo o de la tarjeta SD |

<kbd>B</kbd> te regresa al ícono que abriste (en su nueva pestaña, si acabas de desactivar el sistema). Con una sola pantalla, Iniciar juegos en y Pantalla de abajo al jugar no aparecen.

Un juego igual puede usar un emulador distinto al de su sistema: <kbd>Y</kbd> sobre él › **Editar juego** › **Juego** › **Emulador**.

![La página de Nintendo DS: la imagen del sistema, el fabricante y el número de juegos con el interruptor Mostrar en la biblioteca, luego los emuladores de cuatro en cuatro con sus íconos: melonDS Dual marcado como predeterminado, otros marcados como Instalado, y melonDS y DraStic con Conseguirlo.](../../site/assets/screenshots/guide/system-page.webp "La página de un sistema")

## Usar tu propio platforms.json

Para lo que la pantalla Sistemas y emuladores no puede hacer (un sistema nuevo, un emulador que Tandem todavía no conoce, otros tipos de archivo), puedes darle a Tandem tu propia lista. No hace falta recompilar ni actualizar la app. La lista incluida es [`app/src/main/assets/platforms.json`](../../../../app/src/main/assets/platforms.json). Para cambiarla:

1. Copia ese archivo a `ROMs/tandem/platforms.json` en tu dispositivo.
2. Edítalo: agrega un sistema, agrega un emulador, cambia un nombre de carpeta.
3. En Tandem, **Ajustes › Biblioteca y arte › Volver a buscar juegos**.

> [!IMPORTANT]
> Cuando existe `ROMs/tandem/platforms.json`, Tandem lo usa en lugar de la lista incluida, por completo. Empieza desde una copia del archivo incluido, para conservar los sistemas que no querías cambiar.

> [!TIP]
> Si Tandem no muestra ningún sistema después de editar, lo más probable es que el archivo tenga un error de sintaxis JSON, como una coma que falta. Pégalo en cualquier validador de JSON para encontrar la línea.

## El formato

El archivo es un objeto con una lista `platforms`. Cada entrada es un sistema, con los emuladores que lo juegan:

<details>
<summary>Una entrada de ejemplo completa (la GBA con RetroArch)</summary>

```json
{
  "platforms": [
    {
      "id": "gba",
      "name": "Game Boy Advance",
      "short": "GBA",
      "folders": ["gba"],
      "extensions": ["gba", "zip", "7z"],
      "skipDirs": [],
      "art": ["gba"],
      "players": [
        {
          "name": "RetroArch",
          "component": "com.retroarch.aarch64/com.retroarch.browser.retroactivity.RetroActivityFuture",
          "action": "android.intent.action.MAIN",
          "game": "extra-path:ROM",
          "extras": {
            "LIBRETRO": "/data/data/com.retroarch.aarch64/cores/mgba_libretro_android.so",
            "CONFIGFILE": "/storage/emulated/0/Android/data/com.retroarch.aarch64/files/retroarch.cfg"
          }
        }
      ]
    }
  ]
}
```

</details>

### Campos del sistema

| Campo | Obligatorio | Significado |
| --- | --- | --- |
| `id` | Sí | Un nombre corto, único y en minúsculas. Es parte de la identidad de cada juego (`gba/Some Game.gba`), así que si lo cambias después, Tandem olvida los favoritos y el tiempo de juego de ese sistema. |
| `name` | Sí | El nombre completo, que se muestra en las tarjetas de sistema y en la pantalla de abajo. |
| `short` | No | Unas cuantas letras para íconos y píldoras, como `GBA`. Si falta, usa `name`. |
| `folders` | No | Nombres de carpeta que significan este sistema en cualquier carpeta de juegos (se comparan con flexibilidad, mira [Cómo se encuentran los juegos](library.md#how-games-are-found)). Si falta, usa el `id`. Una ruta completa es una carpeta más por sí sola. |
| `extensions` | Sí | Las extensiones de archivo que cuentan como juegos, sin el punto. Da igual si van en mayúsculas o minúsculas. |
| `skipDirs` | No | Nombres de subcarpetas que se ignoran, para datos de emuladores guardados junto a los juegos. |
| `art` | No | Nombres de carpeta dentro de `ROMs/downloaded_media/` de donde tomar el arte. Si falta, usa el `id`. Los escrapeos se guardan en la primera. |
| `aliases` | No | Otros nombres del sistema, para reconocer los archivos de plataforma de Cocoon y Daijisho y el arte de los paquetes de tema (`3ds` para `n3ds`). |
| `players` | Sí | Los emuladores que pueden correr este sistema. El primero es el predeterminado. |

### Campos del emulador

Cada entrada de `players` describe cómo iniciar un emulador.

| Campo | Obligatorio | Significado |
| --- | --- | --- |
| `name` | No | Se muestra en el menú del juego. Si falta, usa el nombre del paquete. |
| `component` | Sí | La actividad del emulador, como `package/full.activity.Name`. |
| `action` | No | La acción del intent. Si falta, usa `android.intent.action.VIEW`. |
| `game` | No | Cómo se entrega el juego; mira abajo. Si falta, usa `data`. |
| `extras` | No | Valores extra que se mandan con el intent. Conservan su tipo JSON: un texto, una lista (se manda como arreglo de textos), `true`/`false` o un número. Un número con plantilla se escribe `{"int": "{file.id}"}` (también `long`, `float`, `bool`, `uri`, `string`). Agrega `"optional": true` a ese objeto para no mandar el extra cuando el archivo no tiene la línea `[name]` que lee su `{tags.<name>}` (el `game_source` de DroidDeck). |
| `extensions` | No | Las extensiones de archivo que abre este emulador. Los demás archivos del sistema van a sus otros emuladores, y el menú del juego solo lo ofrece para estas. DroidDeck lista `steam`, `steamappid` y las de sus tiendas (`epic`, `gog`, `amazon`, `xbox`…). |
| `own` | No | `true`: los archivos de `extensions` son solo de este emulador. Ningún otro emulador del sistema se usa ni se ofrece para ellos, sea cual sea el predeterminado del sistema. Moonlight es dueño de `moonlight`. |
| `firstDisc` | No | `true`: este emulador no puede abrir la lista `.m3u` de un juego de varios discos (entregada como documento compartido), así que Tandem le da el disco 1 y los discos se cambian desde su propio menú. Dolphin, ARMSX2 y NetherSX2 lo tienen. Mira [Juegos de varios discos](library.md#multi-disc-games). |
| `data`, `type` | No | Plantillas para los datos y el tipo MIME del intent, para los emuladores que quieren algo distinto al archivo del juego (`gamenative://run?appid={file.id}`, por ejemplo). |
| `categories` | No | Categorías de intent que se agregan. |
| `byExtension` | No | Cambios para un tipo de archivo: un objeto por extensión (o `dir` para juegos que son carpetas) con su propio `action`, `game`, `data` o `extras`. GameNative lo usa para mandar `game_source` según la extensión. |
| `store` | No | Dónde conseguir el emulador. Una página de versiones de GitHub se abre en Obtainium si está instalado; si no, la Play Store. |
| `note` | No | Un comentario para quien edite el archivo; Tandem lo ignora. |

> [!TIP]
> `{"core": "mgba"}` es la forma corta de RetroArch (`com.retroarch.aarch64`) con ese núcleo; agrega `"package"` para otra versión de RetroArch. También se acepta un solo objeto `"launch"` en lugar de `players`.

El campo `game` toma una de estas formas:

| Valor | Qué recibe el emulador |
| --- | --- |
| `data` | Un enlace de contenido al juego como datos del intent. La mayoría de los emuladores independientes. |
| `extra-uri:<key>` | El mismo enlace de contenido, en el extra llamado `<key>`. |
| `extra-path:<key>` | La ruta de archivo tal cual, en el extra llamado `<key>`. RetroArch funciona así. |
| `data-file` | Un enlace `file://` como datos del intent. |
| `none` | Nada: el juego va en `extras` o `data` mediante plantillas (Vita3K, GameNative, DroidDeck). |

<details>
<summary>Plantillas que puedes usar en extras, data y type</summary>

`{file.path}`, `{file.uri}` (un enlace compartido), `{file.fileuri}`, `{file.name}`, `{file.stem}`, `{file.ext}`, `{file.dir}`, `{file.mime}`, `{file.id}` (el id dentro de un pequeño archivo de acceso directo, como un `.dpt` de Vita o un `.steam` de PC), `{file.text}` (su primera línea), `{tags.<name>}` (una línea `[name] value` dentro; si no la hay, el id del archivo: el `{tags.gamenative}` de GameNative y el `{tags.droiddeck}` de DroidDeck leen los archivos propios de Tandem para sus juegos, y el id de cualquier acceso directo), `{storage}`, `{roms}` y `{package}`.

</details>

<details>
<summary>Por qué los enlaces de contenido necesitan una carpeta de juegos elegida</summary>

Un enlace de contenido apunta dentro de la carpeta de juegos que elegiste (en el primer inicio, o en **Ajustes › Biblioteca y arte › Carpetas de juegos**), y Tandem le da al emulador acceso a ese único archivo. Por eso el segundo paso de la configuración importa para los emuladores que usan `data` o `extra-uri`.

</details>

## Cómo encontrar el component y la action de un emulador

La mayoría de los proyectos de emuladores documentan cómo deben iniciarlos los frontends; busca “frontend”, “intent” o “ES-DE” en su documentación. La propia configuración de ES-DE (sus `es_find_rules.xml` y `es_systems.xml` para Android) lista la actividad y la acción de muchos emuladores, y se traduce directo:

| En ES-DE | En `platforms.json` |
| --- | --- |
| La entrada `package/activity` del emulador en `es_find_rules.xml` | `component` |
| `%ACTION%=…` | `action` |
| `%DATA%=%ROMSAF%` | `"game": "data"` |
| `%EXTRA_key%=%ROM%` (una ruta de archivo) | `"game": "extra-path:key"` |
| `%EXTRA_key%=%ROMSAF%` (un enlace de contenido) | `"game": "extra-uri:key"` |
| Cualquier otro `%EXTRA_key%=value` | una entrada en `extras` |

<details>
<summary>Listar las actividades de una app desde una computadora con adb</summary>

```sh
adb shell cmd package resolve-activity --brief -a android.intent.action.VIEW <package>
adb shell dumpsys package <package> | grep -i activity
```

</details>

## Varios emuladores para un sistema

Agrega más entradas a `players`. La primera es la predeterminada, y cualquier juego puede usar otra desde su menú (<kbd>Y</kbd> › **Editar juego** › **Juego** › **Emulador**). Por ejemplo, para ofrecer mGBA independiente junto a RetroArch para la GBA, agrégalo como segundo emulador.

## Comparte lo que funciona

Si logras que un emulador funcione, compártelo, por favor: abre una [solicitud de emulador nuevo](https://github.com/ZahakJ/tandem/issues/new?template=new_emulator.yml) con tu entrada, o un pull request que lo agregue al archivo incluido.
