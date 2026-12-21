# Tu biblioteca

Cómo encuentra Tandem tus juegos, de dónde saca su arte, de qué están hechas las colecciones y dónde guarda lo que sabe de cada juego.

## Tu propia carpeta de juegos

Tus juegos pueden quedarse donde ya están, en la consola o en una tarjeta SD, en carpetas con el nombre que quieras. Señálale una carpeta a Tandem y sus juegos se suman a tu biblioteca.

1. Abre **Ajustes › Biblioteca y arte › Carpetas de juegos**.
2. Selecciona **Elige tu carpeta de juegos…**. Se abre el selector de carpetas de Android.
3. Ve a la carpeta donde están tus juegos, en la tarjeta SD o en la consola. Si no aparece la tarjeta SD de entrada, cámbiate a ella con el menú de la esquina del selector.
4. Toca **Usar esta carpeta**.
5. Toca **Permitir** cuando Android pregunte si Tandem puede usarla.

¡Listo! Tandem revisa la carpeta y, un momento después, sus juegos ya están en tu biblioteca. Un inicio vacío y la configuración del primer arranque ofrecen el mismo botón **Elige tu carpeta de juegos…**.

- **Cualquier organización sirve.** Una carpeta por sistema (`3DS`, `gba`, `PS2`…), la carpeta de un solo sistema o todo tipo de juegos revueltos. En [Cómo se encuentran los juegos](#how-games-are-found) está el detalle.
- **Agrega todas las que quieras.** Cada carpeta es una tarjeta con los sistemas que hay en ella y cuántos juegos tiene. Tus juegos se suman a los mismos sistemas, vengan de la carpeta que vengan.
- **Los juegos nuevos aparecen solos.** Tandem vigila tus carpetas mientras está en pantalla, así que un juego copiado por USB aparece a los pocos segundos, sin volver a buscar.
- **<kbd>Y</kbd> quita una carpeta** (o mantenla presionada), con **Deshacer** durante unos segundos. <kbd>A</kbd> sobre una carpeta te da **Buscar juegos de nuevo** y **Quitarla**. Quitar una carpeta solo oculta sus juegos: sus favoritos, detalles y tiempo de juego se guardan para cuando vuelva.
- **Una tarjeta SD que no está, simplemente espera.** Su tarjeta dice **No está ahora**, sus juegos se ocultan y vuelven solos cuando la vuelves a meter. No se olvida nada.

> [!NOTE]
> `ROMs` en el almacenamiento interno es la carpeta de datos de Tandem (respaldos, arte escrapeado, manuales). Siempre se lee también en busca de juegos, pero tus juegos no tienen que estar ahí.

## Dónde viven los juegos

Los juegos pueden vivir en cualquier parte de la consola o de una tarjeta SD: en `ROMs`, en carpetas que elijas ([arriba](#your-own-games-folder)) o en ambas. **Ajustes › Biblioteca y arte › Carpetas de juegos** muestra todas las carpetas que lee Tandem.

- **`ROMs` siempre cuenta.** Es la carpeta de Tandem en el almacenamiento interno, donde guarda sus datos, y siempre se lee también en busca de juegos. No tiene que existir: Tandem la crea la primera vez que guarda algo ahí. `ROMs` mantiene el esquema de una carpeta por sistema: solo sus carpetas de sistema (`ROMs/n3ds`, `ROMs/switch`…) tienen juegos, nunca archivos sueltos ni otras carpetas dentro. Para juegos revueltos en una carpeta, agrega esa carpeta en Carpetas de juegos.
- **Las carpetas que agregas pueden estar organizadas como sea.** Cada una se lee [igual](#how-games-are-found): carpetas con nombre de sistema, la carpeta de un sistema o juegos revueltos, con las subcarpetas como carpetas y los mismos `skipDirs`. La carpeta en sí puede llamarse como quieras.
- **Todo es una sola biblioteca.** Un juego se identifica por su sistema y su nombre de archivo, así que el mismo archivo en dos carpetas cuenta una vez (gana la copia de `ROMs`), y mover un juego a la tarjeta SD conserva sus favoritos, detalles y tiempo de juego.
- **El arte** se lee primero de `downloaded_media` en la carpeta del propio juego y luego de `ROMs/downloaded_media`. El arte escrapeado siempre va a `ROMs/downloaded_media`, así que funciona para cualquier carpeta.

**Vigilar las carpetas.** Mientras Tandem está en pantalla vigila todas las carpetas de juegos: las que agregaste, la carpeta de cada sistema y cada carpeta que tenga un juego. Un juego copiado por USB o MTP, borrado o renombrado aparece o desaparece unos segundos después de terminar la copia, sin volver a buscar; lo mismo pasa al meter o sacar una tarjeta SD. **Ajustes › Biblioteca y arte › Vigilar carpetas de juegos** lo apaga.

<details>
<summary>Acceso de los emuladores, nubes, respaldos y segundo plano</summary>

- Las carpetas que eliges se comparten con los emuladores igual que la carpeta `ROMs` en la configuración, así que los emuladores que solo abren enlaces compartidos (Eden, Cemu, melonDS) también pueden iniciar juegos desde ellas.
- Una carpeta tiene que estar en la consola o en una tarjeta SD; las nubes no se pueden leer como archivos.
- El permiso del selector de carpetas y la lista de carpetas se guardan en `systems.json`, y entran en los respaldos con los sistemas y emuladores.
- Al quitar una carpeta, lo que Tandem sabe de sus juegos se queda en `library.json` con las mismas claves, así que volver a agregarla no pierde nada.
- La vigilancia de carpetas nunca corre con Tandem en segundo plano o con un juego abierto; al volver a Tandem, revisa las carpetas como siempre.

</details>

## Cómo se encuentran los juegos

Tandem revisa cada carpeta de juegos y `ROMs` una vez, al arrancar y cada vez que eliges **Ajustes › Biblioteca y arte › Volver a buscar juegos**. Una carpeta se puede organizar de tres maneras, y una misma carpeta puede mezclarlas:

- **Una carpeta por sistema.** Una carpeta con nombre de sistema tiene los juegos de ese sistema: cada archivo con una de sus extensiones. Los nombres son tolerantes: `n3ds`, `3DS`, `Nintendo 3DS`, `3DS ROMs` y `Nintendo - Nintendo 3DS` son todos la 3DS.
- **La carpeta de un sistema.** Elige la propia `Games/3DS` y todo lo que haya dentro es de la 3DS.
- **Todo junto.** Un archivo que solo juega un sistema (`.3ds`, `.cia`, `.nsp`, `.xci`, `.gba`, `.sfc`, `.z64`…) es de ese sistema dondequiera que esté dentro de una carpeta que agregaste (no en `ROMs` mismo), hasta tres carpetas de profundidad. Los tipos que comparten varios sistemas, y los de uso común (`.iso`, `.bin`, `.cue`, `.chd`, `.zip`, `.7z`…), solo cuentan dentro de una carpeta con nombre de sistema.

**Las subcarpetas se vuelven carpetas.** `ROMs/n3ds/RPG/Some Game.3ds` aparece dentro de una carpeta **RPG** en la pantalla de la 3DS, hasta tres carpetas de profundidad. En la cuadrícula de íconos, un sistema que se abre como carpeta tiene dentro una carpeta por cada subcarpeta, con aspecto de género y un muro de portadas en la otra pantalla; los juegos que copies después a una subcarpeta se suman a su carpeta ahí.

**Los títulos se ponen en orden.** `Mario Kart 7 (USA) (En,Fr,Es).3ds` se ve como **Mario Kart 7**: se quitan las etiquetas de región y versión entre paréntesis. Un título importado de un gamelist manda.

> [!TIP]
> Un juego se identifica por su sistema y su nombre de archivo, como `n3ds/Some Game.3ds`. Muévelo entre subcarpetas o carpetas y conserva sus favoritos y su tiempo de juego; **renombrar el archivo** lo deja como nuevo.

<details>
<summary>Cómo se reconocen los nombres de carpeta de sistema, y qué se salta</summary>

- **Los nombres de carpeta** coinciden con los `folders` y alias del sistema en [`platforms.json`](platforms.md), su nombre y nombre corto, y algunos apodos, sin importar mayúsculas, espacios, puntuación, un “roms” o “games” al final ni el fabricante al principio.
- **Los datos de emuladores se saltan.** Algunos emuladores guardan sus propias carpetas junto a los juegos, como `nand` y `sdmc` de Azahar. Cada sistema puede listar carpetas que ignorar (`skipDirs`).
- **Los archivos ocultos se saltan:** todo lo que empieza con un punto.
- **Los complementos nunca son juegos.** Fuera de la carpeta propia de un sistema, nunca se revisa una carpeta cuyo nombre diga que tiene actualizaciones, DLC, parches, mods o trucos (`Switch Updates`, `DLC`, `Patches (3DS)`), ni las carpetas de datos de siempre (`tandem`, `downloaded_media`, `manuals`, `notes`, `bios`, `saves`, `states` y similares).

</details>

![La pantalla de la Nintendo 3DS con las carpetas de género primero: Action and Adventure, Platformers, Puzzle, RPG and Strategy y más, cada una con un abanico de portadas y su número de juegos.](../../site/assets/screenshots/system-grid.webp "Un sistema con sus carpetas primero")
![La pantalla de abajo con una carpeta resaltada: un abanico de sus portadas sobre el nombre de la carpeta, Action and Adventure, y sus 25 juegos.](../../site/assets/screenshots/folder-bottom.webp "Una carpeta resaltada en la pantalla de abajo")

### Juegos de varios discos

Un juego de varios discos es **un solo ícono**, y la pantalla de abajo dice **3 discos** en su línea de datos.

- **Con una lista `.m3u`** en la carpeta, la lista es el juego, y los discos que nombra (al lado o en una subcarpeta) no son juegos aparte.
- **Sin ella**, los archivos de la misma carpeta cuyos nombres solo cambian en la marca de disco son un solo juego: `Final Fantasy VII (USA) (Disc 1).chd`, `(Disc 2)`, `(Disc 3)`. `[CD 2]`, `(Disk 2 of 3)` y un ` CD2` al final también cuentan, en archivos del mismo tipo. El juego es el disco 1.

Al iniciarlo, Tandem le pasa la lista al emulador, así que DuckStation, RetroArch y los demás pueden cambiar de disco desde sus propios menús. **Dolphin, ARMSX2 y NetherSX2** no pueden abrir una lista que les pasa Android, así que reciben el disco 1 y cambias de disco en su menú (`firstDisc` en [`platforms.json`](platforms.md#using-your-own-platformsjson)). Un juego agrupado por nombres empieza en el disco 1 en todos lados.

**Crear listas (.m3u)** en **Ajustes › Biblioteca y arte › Orden y discos** escribe una lista junto a los discos de cada juego agrupado por nombres, para los emuladores que solo cambian de disco con una. Primero muestra lo que va a escribir (“Metal Gear Solid: 2 discos → `Metal Gear Solid (USA).m3u`”) y no mueve ni renombra nada. Su aviso tiene **Deshacer**; más adelante, borra el `.m3u` que creó (cada uno empieza con `# Made by Tandem`).

El tiempo de juego, los favoritos y los detalles se quedan con el juego: conserva la clave de la lista, o la del disco 1. Lo que los otros discos tenían antes como íconos propios (tiempo de juego, sesiones, un favorito) se le suma una vez, en la siguiente búsqueda. El arte escrapeado para el disco 1 también se ve en la lista.

## Arte

Tandem usa el arte que ya tienes, organizado como lo hacen ES-DE y frontends parecidos, y puede descargarte el resto.

```text
ROMs/downloaded_media/<system>/<kind>/<game file name>.png
```

Una imagen pertenece a un juego cuando su nombre es el nombre de archivo del juego sin la extensión: `Some Game.png` para `Some Game.3ds`. Lo que vaya después de un doble guion bajo se ignora, así que `Some Game__2.png` también coincide.

| Para qué se usa | Carpetas que lee, en orden de preferencia |
| --- | --- |
| Portada (íconos de la cuadrícula) | `icon`, `covers`, `box2dfront`, `boxart` |
| Imagen destacada (pantalla de abajo) | `hero`, `fanart`, `screenshot_title`, `titlescreens`, `screenshot_gameplay`, `screenshots` |
| Logo (pantalla de abajo) | `logo`, `marquees`, `wheel` |

**Descargar arte.** Sin cuenta, con LaunchBox y libretro: **Ajustes › Biblioteca y arte › Escrapear biblioteca**, **Escrapear estos juegos** en un sistema o **Buscar arte** en la pantalla de edición de un juego (<kbd>Y</kbd> › **Editar juego**). [Arte y escrapeo](scraping.md) te lo explica paso a paso, y [Privacidad y escrapeo](privacy.md#what-is-sent-and-to-whom) dice qué recibe cada fuente. Tandem nunca cambia ni borra el arte que pusiste tú; **Borrar medios descargados** solo quita lo que descargó.

**Elegir una imagen.** <kbd>Y</kbd> › **Editar juego** › **Arte**: <kbd>A</kbd> sobre el ícono de una imagen la muestra en grande, con **Elegir de los resultados** (lo que tiene cada fuente para el juego; <kbd>L1</kbd> / <kbd>R1</kbd> cambian entre portada, imagen destacada y logo), **Elegir una imagen** (una tuya) y **Quitar**. Mira [Editar un juego](#editing-a-game).

<details>
<summary>Qué imagen gana, nombres de carpeta de sistema, fuentes y detalles completados</summary>

- **Los nombres de carpeta de sistema** salen de la lista `art` de cada sistema en `platforms.json`; para la 3DS son `n3ds` y `3ds`. Un sistema sin lista `art` usa su id, así que los juegos de Windows leen `ROMs/downloaded_media/windows/` estén en `windows`, `pc` o `steam`.
- **Qué imagen gana.** Para la portada, la imagen destacada y el logo, Tandem muestra la imagen a la que apuntan los detalles del juego, si el archivo está: una que elegiste (**Elegir de los resultados** o **Elegir una imagen**), una ruta de una [importación](importing.md), o lo que guardó un escrapeo o las imágenes de la tienda de Steam ([abajo](#windows-and-steam-games)). Si no, toma la primera coincidencia en las carpetas de arriba; cuando una carpeta tiene varias imágenes para un juego, gana la más nueva.
- **Un logo que no es transparente** (una tarjeta de título guardada como logo) se salta, y el título se muestra como texto. Los juegos Android usan su ícono de app como respaldo.
- **Fuentes.** Las miniaturas de LaunchBox y libretro no piden cuenta; ScreenScraper, IGDB y SteamGridDB usan tus propias claves, e iiDB la de tu cuenta de iiSU; HowLongToBeat da los tiempos de juego. Configúralas en **Ajustes › Biblioteca y arte › Configurar fuentes**; se consultan en el orden en que aparecen sus íconos ahí (<kbd>L1</kbd> / <kbd>R1</kbd> mueven uno). Las imágenes escrapeadas se guardan en las mismas carpetas de arriba.
- **Detalles completados.** Una vez descargada la base de datos de LaunchBox (**Ajustes › Biblioteca y arte › Configurar fuentes › LaunchBox**), Tandem completa descripciones, géneros, año, desarrollador y jugadores que falten después de cada búsqueda de la biblioteca, con la copia que hay en la consola. Para esto nunca se conecta a internet y nunca cambia un campo que editaste o bloqueaste.

</details>

## Manuales y guías

Guarda el manual, el mapa o la guía de un juego a su lado y léelo página por página: en la pantalla de Tandem con <kbd>Y</kbd> › **Manual**, o en la pantalla de abajo mientras juegas (el botón **Manual** de los estilos Arte del juego y Compañero de Tandem). Se recuerda la última página en la que estabas, juego por juego.

Ponlos en `ROMs/manuals/<system>/`, con los mismos nombres de carpeta `<system>` que el arte (`gb`, `n3ds`, `windows`…), y con el nombre del archivo del juego sin la extensión:

```text
ROMs/manuals/gb/Pokemon Red.pdf        for ROMs/gb/Pokemon Red.gb
ROMs/manuals/snes/Chrono Trigger.cbz
ROMs/manuals/nes/Zelda/                 a folder of pictures, one per page
ROMs/manuals/psx/Final Fantasy VII.md
```

Una nueva búsqueda (**Ajustes › Biblioteca y arte › Volver a buscar juegos**, o volver a Tandem) encuentra los manuales nuevos; la fila dice cuántos encontró.

**Leer.**

| Botón | Qué hace |
| --- | --- |
| <kbd>◀</kbd> / <kbd>▶</kbd>, <kbd>L1</kbd> / <kbd>R1</kbd> | Pasar página |
| <kbd>▲</kbd> / <kbd>▼</kbd> | Desplazar una página con zoom |
| <kbd>A</kbd> | Cambiar entre la página completa y su ancho (letra más grande, en una guía de texto) |
| <kbd>Start</kbd> | Ir a una página por número |
| <kbd>B</kbd> | Volver |

Con el dedo, en cualquiera de las dos pantallas: toca el tercio izquierdo o derecho de la página para pasar, el centro para hacer zoom y la barrita bajo la página para saltar; una página con zoom se desplaza con el dedo. En la pantalla de abajo el mando sigue con el juego, así que ahí todo es táctil.

**Un manual de cualquier otro lado.** <kbd>Y</kbd> › **Editar juego** › **Detalles** › **Manual** › **Elegir archivo** lo elige con el selector de archivos de Android. Tandem lo copia a la carpeta de manuales del juego, con el nombre del juego, y lo recuerda como el manual de ese juego aunque después aparezca ahí un archivo con otro nombre. **Usar el encontrado** vuelve a buscar por nombre. Tandem nunca borra un manual.

<details>
<summary>Formatos, y qué archivo gana</summary>

| Formato | Qué es | Páginas |
| --- | --- | --- |
| `.pdf` | Un manual escaneado o digital | Cada página, dibujada al tamaño de la pantalla al llegar a ella |
| `.cbz`, `.zip` | Un zip de imágenes (los archivos de cómic son zips) | Una por imagen, en orden natural (`page2` antes que `page10`) |
| Una carpeta | Imágenes en una carpeta con el nombre del juego | Igual que arriba |
| `.png`, `.jpg`, `.webp`… | Una sola imagen: un mapa, una tarjeta de referencia | Una |
| `.txt`, `.md` | Una guía, un walkthrough, unas preguntas frecuentes | Una por capítulo (encabezados `#`, o líneas subrayadas con `===`/`---`); un capítulo largo se corta en partes. Encabezados, párrafos, listas, citas y texto preformateado (con sangría o entre cercas, para que los mapas dibujados en texto conserven sus columnas) se acomodan para leer |

Cuando varios archivos coinciden con un juego, se lee un PDF antes que un zip, antes que texto, antes que una sola imagen, antes que una carpeta. Lo que vaya después de un doble guion bajo en el nombre se ignora (`Pokemon Red__scan.pdf`), igual que con el arte.

</details>

## Juegos de Windows y Steam

Los juegos de PC viven en `ROMs/windows` (o `ROMs/pc`, `ROMs/steam`) como pequeños archivos de acceso directo, no como los juegos en sí. Los juegos siguen instalados en la app que los ejecuta.

| Acceso directo | Qué es |
| --- | --- |
| `.steam` | Un juego de Steam, por su app id: lo que escribe **Export for frontend** de GameNative para un juego de Steam (`.steamappid` también funciona) |
| `.epic` | Un juego de Epic, de **Export for frontend** (`.epicgame` también funciona; `.gog` y `.amazon` para esas tiendas) |
| `.pcgame` | Un juego personalizado de GameNative (uno que agregaste a GameNative desde una carpeta), de **Export for frontend** (`.customgame` también funciona) |
| `.desktop`, `.lnk` | Un acceso directo de Winlator |

GameNative es el primer emulador del sistema. Para los accesos directos de Winlator, elige Winlator por juego (<kbd>Y</kbd> › **Editar juego** › **Jugar** › **Emulador**) o como emulador del sistema en **Sistemas y emuladores**.

- **Los juegos que instalaste en DroidDeck o GameNative no necesitan acceso directo.** Aparecen solos, de todas las tiendas: mira [Juegos instalados en DroidDeck y GameNative](#games-installed-in-droiddeck-and-gamenative).
- **DroidDeck como emulador.** [DroidDeck](https://github.com/Droid-Deck/DroidDeck/releases) 0.7 o posterior ejecuta un juego de Steam en el cliente real de Steam, y juegos de sus otras tiendas. Para un acceso directo tuyo (`.steam`, `.steamappid` o el archivo de una tienda, como `.epic`, que exportó DroidDeck), <kbd>Y</kbd> › **Editar juego** › **Jugar** › **Emulador** ofrece DroidDeck junto a GameNative (y Winlator, si está instalado), solo para ese juego. GameNative sigue siendo el predeterminado del sistema.
- **Juegos transmitidos desde tu PC.** Un archivo `.moonlight` en la misma carpeta es un juego que corre en tu propia PC y se transmite a la consola con Moonlight; está junto a los otros juegos de PC y siempre se abre en Moonlight. Mira [Streaming desde la PC de casa](streaming.md#a-tile-for-each-streamed-game) para saber qué va en el archivo.
- **Arte para accesos directos de Steam.** Después de cada búsqueda, a un juego `.steam` al que le falte portada, imagen destacada o logo se le ponen las imágenes públicas de la tienda de Steam según su app id, sin cuenta ni clave, guardadas en `ROMs/downloaded_media/windows/` como el arte escrapeado. Eso nunca pasa con juegos ocultos ni en modo privado.
- **Logros de Steam.** Con tu propia clave Web API de Steam y tu cuenta, Tandem muestra los logros de un juego de Steam y te dice qué desbloqueaste cuando vuelves de jugar. Mira [Logros de Steam](#steam-achievements).

<details>
<summary>Qué tiene un acceso directo, y cómo se inicia cada app</summary>

La primera línea de un acceso directo tiene el id que necesita la app: un número solo (`123456`), `app_id=123456` o una línea `[name] value`, todo funciona. A GameNative se le pasa el id (un número, `app_id`) y la tienda que representa la extensión del archivo (`game_source`: `STEAM`, `EPIC`, `GOG`, `AMAZON`, `CUSTOM_GAME`). Winlator recibe la ruta del acceso directo. Tandem le pasa a DroidDeck el id como texto con su intent `com.droiddeck.launcher.LAUNCH_GAME`, y `game_source` `STEAM` para un juego de Steam; en `platforms.json` DroidDeck es un emulador con una lista `extensions` (mira [Sistemas y emuladores](platforms.md#emulator-fields)). Un archivo puede tener un id por app en líneas propias, `[gamenative] 202` y `[droiddeck] 10065604626084986880`: cada app lee su línea, y un archivo sin ellas les da a ambos el id de la primera línea.

</details>

<details>
<summary>Agregar las imágenes de Steam a mano</summary>

En modo privado, por ejemplo, o para un juego `.steamappid` o `.epic`: descárgalas en cualquier computadora desde el CDN de Steam y cópialas, con el nombre del acceso directo.

| Imagen | De `https://cdn.cloudflare.steamstatic.com/steam/apps/<app id>/` | Guardar como |
| --- | --- | --- |
| Portada | `library_600x900_2x.jpg` (o `library_600x900.jpg`) | `ROMs/downloaded_media/windows/icon/<shortcut name>.jpg` |
| Imagen destacada | `library_hero.jpg` | `ROMs/downloaded_media/windows/hero/<shortcut name>.jpg` |
| Logo | `logo.png` | `ROMs/downloaded_media/windows/logo/<shortcut name>.png` |

Para `ROMs/windows/Some Game.steam`, eso es `icon/Some Game.jpg`, `hero/Some Game.jpg` y `logo/Some Game.png`. Luego **Ajustes › Biblioteca y arte › Volver a buscar juegos**. **Elegir una imagen** en la pantalla de edición del juego también sirve, una imagen a la vez.

</details>

### Juegos instalados en DroidDeck y GameNative

Los juegos que instalas en [DroidDeck](https://github.com/Droid-Deck/DroidDeck/releases) o descargas en [GameNative](https://github.com/utkarshdalal/GameNative/releases) aparecen solos entre tus juegos de PC, de todas las tiendas que tenga la app, y se inician directo en esa app. Sin accesos directos: no se escribe nada en tus carpetas de juegos.

| App | Tiendas |
| --- | --- |
| DroidDeck 0.7.1 o posterior | Steam, Epic, GOG, Amazon, Xbox, Ubisoft, EA, Rockstar, Battle.net, itch.io, Game Jolt y los juegos que agregaste a DroidDeck a mano |
| GameNative | Steam, Epic, GOG, Amazon (sus juegos personalizados, agregados desde una carpeta, todavía necesitan un archivo `.pcgame` de **Export for frontend**) |

- **Cuándo mira Tandem.** Al arrancar, cuando vuelves a él y con **Volver a buscar juegos**. Es ligero: si la biblioteca de ninguna de las dos apps cambió desde la última vez, no se vuelve a leer nada.
- **Un ícono por juego.** Un juego que tienen ambas apps es un solo ícono, emparejado por el id de la propia tienda (el app id de Steam, el app name de Epic, el product id de GOG o Amazon; por nombre, dentro de la misma tienda, solo cuando una app no lo dice). Se inicia en la app en la que lo jugaste por última vez, en cualquiera de las dos, y si no, en DroidDeck. <kbd>Y</kbd> › **Editar juego** › **Jugar** › **Emulador** lo cambia a la otra para ese juego, y solo ofrece las apps que lo tienen (un juego de Steam puede ir a cualquiera).
- **Desinstalado en la app, fuera de Tandem** en la siguiente revisión. Su tiempo de juego, favorito, estado y última partida se quedan, y vuelven con él si lo instalas de nuevo. Un juego que está en ambas apps conserva su ícono, y todo lo que tiene, mientras alguna de las dos lo tenga.
- **Tu propio acceso directo manda.** Si un archivo de tus carpetas es del mismo juego (un `.steam` o `.steamappid` con su app id, o el archivo de una tienda de **Export for frontend**, como `Some Game.epic`), tienes un solo ícono, el tuyo: su nombre, arte y registros. Si no tiene portada, imagen destacada o logo propios, recibe las imágenes de las apps. Iniciado en una app que tiene el juego, recibe el id propio de esa app, así que una exportación de GameNative para Epic también se inicia en DroidDeck.
- **Jugar.** Continuar, retomar, cerrar y el tiempo de juego funcionan como con cualquier juego. El menú del juego no tiene **Borrar** para estos: desinstala el juego en su app.
- **Ajustes › Biblioteca y arte › DroidDeck** y **› GameNative** dicen cuántos juegos encontró Tandem ahí (contando todas las tiendas), o por qué no encontró ninguno (“no está instalado”, “Requiere root”), y cada uno tiene un interruptor para dejar fuera los juegos de esa app. <kbd>A</kbd> sobre el estado vuelve a mirar.

**Root.** Las dos apps guardan su biblioteca en su propia carpeta privada, que otras apps no pueden leer: DroidDeck en `files/library-cache.json`, GameNative en su base de datos (`databases/pluvia.db`). Tandem las lee con root, a través de Shizuku, igual que la [sincronización de partidas de Switch](switch.md#one-save-across-eden-duo-and-peanuts-native). Una sola llamada root revisa los archivos de ambas apps; solo se vuelve a leer una biblioteca que cambió. La base de datos de GameNative se copia al almacenamiento propio de Tandem, se lee ahí en solo lectura y se borra; nunca se cambia nada de ninguna de las dos apps. Sin root, el estado dice **Requiere root** y los juegos que ya tenías se quedan como estaban. En una consola con root, el gestor de root puede mostrar un avisito cada vez; volver a Tandem pregunta como mucho una vez por minuto.

**Cuando DroidDeck comparta su biblioteca.** Se le propuso al proyecto DroidDeck un proveedor de biblioteca de solo lectura. Cuando un DroidDeck instalado lo tenga, Tandem lo usará en su lugar, sin necesidad de root para DroidDeck: la ayuda del estado dirá que DroidDeck comparte su biblioteca con Tandem, y un cambio en DroidDeck aparecerá en Tandem mientras esté abierto. El tiempo de juego y todo lo demás se conservan, porque un juego mantiene el mismo id de las dos formas. GameNative no tiene nada parecido, así que siempre necesita root.

**Imágenes, nunca de internet.** Tandem copia las imágenes que las apps ya tienen en la consola: las de DroidDeck (su arte de SteamGridDB para juegos de Steam, o si no el de Steam; el de un juego de otra tienda, de la caché de arte de DroidDeck o de la carpeta del juego), y luego las que GameNative guarda en su caché de imágenes (las portadas que te mostró en su biblioteca). Un juego de tienda que GameNative nunca mostró no tiene ninguna hasta que lo escrapees, como cualquier juego. A un juego de Steam sin arte se le ponen las imágenes de la tienda de Steam como a cualquier acceso directo `.steam` ([Arte para accesos directos de Steam](#windows-and-steam-games)).

<details>
<summary>Dónde va todo, y qué se le envía a cada app</summary>

| Qué | Dónde |
| --- | --- |
| La copia de Tandem de las listas de ambas apps, y qué imágenes se copiaron | `files/app-games/library.json` en el almacenamiento propio de Tandem (antes era `files/droiddeck/library.json`; se migra en el primer arranque) |
| Un archivito por juego | `files/app-games/games/` en el almacenamiento propio de Tandem: `droiddeck-steam-<app id>.steam`, `droiddeck-<store>-<DroidDeck id>.<store>` (`.droiddeck` para un juego agregado a mano), `gamenative-<store>-<GameNative id>.<store>` |
| Portada, imagen destacada, logo | `ROMs/downloaded_media/windows/icon/`, `hero/`, `logo/` con el nombre del archivo del juego, como el arte escrapeado (Borrar medios descargados los quita; vuelven en la siguiente búsqueda) |
| Una copia de la base de datos de GameNative, mientras se lee | La caché de Tandem (`cache/gamenative-db/`), borrada justo después |
| Los interruptores | `droidDeck` y `gameNative` en `systems.json` |

El archivo de un juego de Steam tiene su app id, que aceptan ambas apps. El de otra tienda tiene una línea por app, `[gamenative] <id>` y `[droiddeck] <id>`, y los emuladores de `platforms.json` leen la suya (`{tags.gamenative}`, `{tags.droiddeck}`).

| Se inicia en | Intent | Extras |
| --- | --- | --- |
| DroidDeck | `com.droiddeck.launcher.LAUNCH_GAME` a `com.droiddeck.launcher/.FrontEndActivity` | `app_id` (texto): el app id de un juego de Steam; para cualquier otro juego, su id de DroidDeck de 64 bits escrito sin signo. `game_source`: `STEAM` para un juego de Steam; para otra tienda, su nombre (`EPIC`, `GOG`…) solo con un DroidDeck posterior a 0.7.1, que rechaza cualquier otra fuente y encuentra el juego solo por su id |
| GameNative | `app.gamenative.LAUNCH_GAME` a `app.gamenative/.MainActivity` | `app_id` (un número: el app id de Steam, el product id de GOG o el número propio de GameNative para un juego de Epic o Amazon), `game_source` (`STEAM`, `EPIC`, `GOG`, `AMAZON`) |

El nombre de archivo de un ícono no cambia mientras alguna de las apps tenga el juego: un juego que GameNative tuvo primero conserva `gamenative-…` cuando DroidDeck también lo recibe. El tiempo de juego y lo demás se guardan bajo la clave del juego, `windows/<file name>`. Una imagen se vuelve a copiar solo cuando cambió su tamaño, fecha o ruta, o si la copia ya no está.

Si usas tu propia copia de `platforms.json` (`ROMs/tandem/platforms.json`), vuelve a copiar las entradas de GameNative y DroidDeck del archivo incluido: ahora leen `{tags.gamenative}` y `{tags.droiddeck}`, y DroidDeck acepta la extensión de todas las tiendas.

</details>

![Los detalles de un juego resaltado en la pantalla de abajo: su arte llenando la pantalla y fundiéndose con el logo, una línea de datos, tiempo de juego y su historia, directamente sobre el arte.](../../site/assets/screenshots/guide/game-details-bottom.webp "Los detalles de un juego en la pantalla de abajo")

## Colecciones

Las colecciones son listas que Tandem arma con lo que sabe, sin mover ningún archivo. Viven en la fila de abajo del inicio y aparecen en cuanto tienen algo.

| Colección | Qué tiene |
| --- | --- |
| Seguir jugando | Los 15 juegos que jugaste más recientemente, del más nuevo al más viejo (un juego cuenta como jugado en cuanto lo inicias). Se muestra como su propia fila arriba del inicio, con un juego todavía abierto primero. |
| Favoritos | Los juegos que marcaste con <kbd>Y</kbd> › **Favorito**. |
| Más jugados | Juegos con tiempo de juego registrado, de más a menos. |
| Agregados recientemente | Los 30 juegos más nuevos, según cuándo los vio Tandem por primera vez. |
| Nunca jugados | Juegos que nunca iniciaste desde Tandem. |
| Jugando, Pendientes, Terminados | Juegos por [estado](#game-status), para poner en la cuadrícula de íconos (<kbd>Y</kbd> en un espacio vacío › **Nuevo ›** › **Colección o género…**) o en una carpeta inteligente. Terminados incluye los Completados. |
| Géneros | Una carpeta por género, armada con los metadatos importados. Los juegos sin géneros usan la subcarpeta en la que están, así que una carpeta llamada `RPG` también cuenta como género. Un género necesita al menos dos juegos. |

Los juegos ocultos quedan fuera de todo a menos que **Mostrar juegos ocultos** esté activado.

## Esta semana

![El tablero Esta semana como página: el banner Elección de la semana, luego Sigue donde lo dejaste y Porque terminaste, con The Legend of Zelda: Breath of the Wild resaltado en la primera fila.](../../site/assets/screenshots/guide/this-week.webp "Esta semana")
![La pantalla de abajo para una elección: el arte y el logo de The Legend of Zelda: Breath of the Wild, sus etiquetas, Esta semana · Retómalo y el motivo en letra grande: jugado por última vez hace 2 semanas, con 47 min hasta ahora.](../../site/assets/screenshots/guide/this-week-bottom.webp "Una elección en la pantalla de abajo")

**Esta semana** es una colección que Tandem elige para ti cada lunes, según cómo juegas. Va primero entre las colecciones, con su propio ícono de calendario y estrella, así que aparece donde aparezcan las colecciones: un ícono en la cuadrícula, un orbe en Órbita, un grupo en Spotlight, la página justo después de Continuar en Escenario, un carrete en Carrusel y la fila de colecciones en Estantes y Consola. Al abrirla es un tablero: un banner **Elección de la semana** con el arte del juego, y luego una fila por cada tipo de elección. Los juegos de una fila son tarjetas a todo su ancho, hasta cuatro (una fila más larga muestra tres y un pedazo de la siguiente, y se desplaza), cada una con la caja, el motivo en una etiqueta y el nombre del juego; una fila de uno o dos tiene espacio para el motivo completo.

| Fila | Qué va en ella |
| --- | --- |
| A continuación | Tu propia lista [A continuación](apps.md), primero, en tu orden. |
| Elección de la semana | Un juego que no has empezado, de tu estilo (los géneros, estudios y sistemas que más juegas) y bien valorado. |
| Sigue donde lo dejaste | Un juego que estás jugando y que tocaste por última vez hace entre tres días y cuatro meses. |
| Casi listo | Unas tres horas o menos para terminar la historia principal según HowLongToBeat, o la mayoría de sus logros conseguidos. |
| Corto para esta noche | Sin empezar, y con una historia principal de tres horas o menos según HowLongToBeat. |
| Porque terminaste … | Más de la saga o del estudio de un juego que terminaste en los últimos seis meses, y luego juegos bien valorados de su género para llenar la fila. |
| A por logros | Un set de RetroAchievements o de Steam que empezaste y en el que no has avanzado mucho. |
| Joyas ocultas | Entre los juegos mejor valorados que tienes, sin empezar y fuera de los tres géneros que más juegas. |
| Del estante | Archivados o pendientes desde hace dos meses, y luego juegos que llevan medio año en tu biblioteca sin empezar. |
| Nuevo en tu biblioteca | Agregados en las últimas dos semanas y aún sin jugar (no justo después de la primera búsqueda, cuando todo es nuevo). |
| Más … para ti, Algo diferente | Tu género favorito, y un género que casi no juegas. |

Una fila solo aparece cuando algo encaja en ella. La pantalla de abajo dice en una frase por qué está ahí el juego resaltado (“Según HowLongToBeat, faltan unas 2 h.”, “Del mismo estudio que Hades, que terminaste: Supergiant Games.”), con los datos detrás como etiquetas (tiempo restante, logros, tu tiempo en su género, hasta tres). Con el tablero abierto (una página, o una ventana emergente en la cuadrícula de íconos) el motivo se ve en letra grande (en la cuadrícula, en lugar de la historia del juego) con una etiqueta **Esta semana** y el nombre de la fila, y las indicaciones de botones son las del tablero: <kbd>X</kbd> Volver a sortear, <kbd>Y</kbd> Opciones. Como página o ventana emergente, el tablero se ajusta a su altura: el banner y dos filas completas siempre se ven, las tarjetas crecen hasta ocupar el espacio que haya y la fila resaltada siempre se ve completa.

- **Se queda igual toda la semana.** Las elecciones se sortean con la semana (de lunes a domingo) y un número creado una sola vez en tu consola, así que el tablero es el mismo cada vez que lo abres, y distinto al de cualquier otra persona. Un juego que empiezas sale de su fila (otro toma su lugar); una semana nueva trae un tablero nuevo. Los juegos mostrados en las últimas cuatro semanas quedan fuera mientras haya otra cosa que mostrar, y ningún sistema ni género llena el tablero.
- <kbd>X</kbd> sobre una fila la vuelve a sortear, un poco más abajo en su lista: tantos juegos como tenía, todos distintos, y ninguno de los que acaba de mostrar mientras tenga otros. Cuando una fila ya mostró todo lo que tiene esta semana, se vuelve a llenar con los que mostró hace más tiempo. Nada más se mueve en el tablero: el resaltado se queda en la misma tarjeta, ahora con el juego nuevo. <kbd>Y</kbd> sobre una elección tiene **Otras elecciones para esta fila**, y **No sugerir este** (nunca se vuelve a sugerir, hasta **Ajustes › Restablecer sugerencias**), cada una con Deshacer. ¿Lo jugaste en otro lado? **Estado › Terminado** lo marca sin sesión de juego y el tablero sigue; **Agregar a A continuación** lo pone hasta arriba del tablero.
- <kbd>Select</kbd> (Sorpréndeme) cae primero en un juego del tablero de esta semana, cada uno una vez, y luego en un juego que nunca has jugado.
- **Ajustes › Inicio y diseño › Cómo se ven los juegos › Elecciones semanales** apaga la colección; **Restablecer sugerencias** olvida los juegos que dijiste que no son para ti, lo que el tablero mostró últimamente y los sorteos de esta semana.
- Todo se calcula en la consola con lo que Tandem ya sabe: tiempo de juego y sesiones, estados, favoritos, géneros, estudios, valoraciones, tiempos de HowLongToBeat que escrapeaste, logros ya consultados y cuándo se agregó cada juego. No se envía nada a ningún lado, y tus gustos se calculan desde cero cada vez, nunca se guardan. Los juegos ocultos nunca participan, ni siquiera mientras se están mostrando. Lo que sí guarda (la lista de “no es para mí”, lo que mostró últimamente, los sorteos de esta semana) está en `week.json`, se respalda con tus datos de juegos y nunca va en un look compartido.

## Carpetas del inicio

Crea tus propias carpetas en la cuadrícula de íconos para agrupar juegos, apps y sistemas como quieras: <kbd>Y</kbd> sobre un ícono › **Editar** › **Organizar** › **Mover a carpeta…** › **Nueva carpeta…**, o <kbd>Y</kbd> en un espacio vacío › **Nuevo ›** › **Nueva carpeta…**. Todo lo de una carpeta (su nombre, aspecto, contenido, cómo se abre, dónde vive, borrarla) está en su pantalla de edición: <kbd>Y</kbd> › **Editar** (mira [Controles](controls.md#the-edit-screen)).

- **Las carpetas guardan accesos directos.** El mismo juego, app o sistema puede estar en varias carpetas y en la cuadrícula del inicio a la vez. **Mover a carpeta…** lo saca de donde está; **Agregar también a carpeta…** lo deja ahí también. Quitar un acceso directo nunca toca el juego.
- **Carpetas dentro de carpetas,** hasta dos niveles (Inicio › Juegos › RPG). El encabezado muestra el camino de vuelta, y <kbd>B</kbd> sube un nivel. Una carpeta no se puede meter dentro de sí misma ni de una de sus carpetas.
- **Ordenar contenido…** ordena una carpeta por Manual (lo predeterminado), A–Z, Jugados recientemente, Más jugados, Fecha de adición o Sistema; las carpetas de adentro van primero. Tu orden manual se guarda, así que volver a Manual lo recupera. Mover íconos solo funciona en Manual.
- **Borrar carpeta…** pregunta primero. **Conservar su contenido** sube lo que había dentro un nivel, al lugar de la carpeta y a los espacios libres que siguen; **Borrarla con sus subcarpetas** (mantén <kbd>A</kbd> hasta que se llene el anillo) quita la carpeta, las carpetas de adentro y sus accesos directos. Los juegos y apps se quedan en tu biblioteca de todas formas, y Deshacer recupera la carpeta.
- **Ocultar una carpeta** oculta todo lo que tiene dentro, incluidas sus carpetas.

**Vistas.** Dentro de una carpeta, <kbd>X</kbd> cambia cómo muestra sus juegos (también <kbd>Y</kbd> › **Ver como…**). Mover y seleccionar íconos siempre pasa en la cuadrícula. <kbd>L1</kbd> / <kbd>R1</kbd> hacen zoom solo en la cuadrícula; en las otras vistas saltan (mira [L1 y R1 en las carpetas](controls.md#l1-and-r1-in-folders)), y la fila de indicaciones dice qué hacen.

| Vista | Cómo se ve |
| --- | --- |
| Cuadrícula | Íconos, como en la cuadrícula del inicio |
| Estante | Lomos en estantes, cada uno del color de su portada con el logo y el estado del juego; el resaltado gira para mostrar su portada en sus propias proporciones. Las carpetas de adentro tienen estantes propios. **Ajustes › Inicio y diseño › Cómo se ven los juegos › Aspecto del estante** elige un librero de madera, mate o abierto |
| Estuche | Cada juego como la cosa real de su sistema (una tarjeta de Switch, una tarjeta roja de Switch 2, un cartucho, un disco en su funda) en un estuche forrado de espuma, que se levanta al resaltarlo |
| Carrusel | Una portada a la vez, las demás girando hacia atrás, con el nombre, el estado y el tiempo de juego debajo |

<details>
<summary>Empaques reales en Estante y Estuche, y carpetas antiguas</summary>

Estante y Estuche ponen cada juego en el empaque real de su sistema: una caja roja de Switch, una blanca de 3DS o Wii, una azul de Wii U, cajas negras de GameCube y PS2, cada una a su tamaño y forma reales, con la franja y la marca del sistema en el lomo. El frente siempre es el arte propio del juego a la forma de la caja (un escaneo real de la caja tal como se imprimió, o si no su mejor imagen recortada a esa forma); Tandem nunca dibuja una franja, un logo ni un título sobre una portada. El lomo de un juego de Switch 2 lleva una cabecera negra con la marca sobre un **2**, y Estuche le da una tarjeta roja de Switch 2. Solo un title ID que empieza con 04 hace que un juego sea de Switch 2 (el de su paquete de Peanuts, un `[04…]` en el nombre del archivo o la propia lista de Peanuts); un `.nup` por sí solo no, porque Peanuts también empaqueta juegos de Switch, y un volcado sin ID es un juego de Switch. Las marcas de los lomos se dibujan con formas y palabras; no se copia ningún logo. Con una clave de SteamGridDB, la portada de los juegos de Switch y Switch 2 sale primero de sus portadas altas de 600 × 900, así que la mayoría de los juegos tienen una portada real.

**Portadas en todas las vistas.** Una portada siempre llena su ícono, tarjeta o estuche de orilla a orilla con arte real, en cualquier sistema. Tandem revisa todas las imágenes que tiene el juego (un escaneo real de la caja, su portada y el ícono de la tienda, su imagen destacada, la pantalla de título y las capturas) y muestra la que mejor llena esa forma: un escaneo de caja o una portada alta de 600 × 900 en una tarjeta vertical, el ícono cuadrado en un ícono cuadrado, el arte principal en una tarjeta ancha. Una imagen nunca se agranda mucho más allá de su tamaño si hay una más nítida, así que un ícono diminuto de 256 píxeles guardado como frente de caja le cede el lugar al ícono de 1024 píxeles del juego. Las cajas se recortan desde arriba, para que la franja impresa y el título se queden; el arte principal se recorta alrededor de su parte con más acción. Un juego con solo una imagen diminuta la muestra completa sobre un desenfoque de sí misma, en vez de agrandarla. Una caja que elegiste tú en **Editar juego** va primero dondequiera que quepa. Las portadas de Switch y Switch 2 se ven con la forma alta de la caja real en Spotlight y en Estantes. Un paquete de Peanuts o un volcado desempaquetado también encuentra arte con el nombre de su título, sin importar la puntuación.

El Estante usa primero escaneos reales de cajas y lomos cuando los tienes: activa **Caja física** en el Arte de la pantalla de escrapeo (de libretro, ScreenScraper y LaunchBox). Se guardan aparte de tus portadas (`box2dfront`, `box2dside`), así que nada más cambia.

Las carpetas creadas antes de que existieran los accesos directos mantienen su contenido fuera de la cuadrícula del inicio, como estaban.

</details>

## Carpetas inteligentes

Una carpeta inteligente se llena sola a partir de reglas, como “RPG de 3DS sin jugar” o “Pokémon”. Su contenido se actualiza cuando cambian la biblioteca, los detalles de un juego o su historial de juego, y el ícono muestra cuántos juegos tiene.

1. Presiona <kbd>Start</kbd> › **Nuevo** › **Carpeta inteligente…**.
2. Define las reglas. <kbd>A</kbd> sobre una opción muestra todas sus alternativas en una cuadrícula (<kbd>◀</kbd> / <kbd>▶</kbd> también las recorren); **Sistemas** abre una cuadrícula de tus sistemas con sus íconos y **Géneros** una de etiquetas de género, marcadas mientras están elegidas. Los géneros aparecen una sola vez, como sea que los escriban tus fuentes de escrapeo (“Platform” y “Platformers”, “Role Playing Game” y “Role-Playing” son una sola etiqueta), y un juego cuenta para cada parte de un género como “RPG & Strategy”; Esta semana agrupa los géneros igual. La otra pantalla muestra los juegos que coinciden mientras avanzas.
3. <kbd>Start</kbd> o **Crear la carpeta** guarda; <kbd>B</kbd> sale sin guardar.

| Regla | Qué hace |
| --- | --- |
| Coincidir | **Todas las reglas** (lo predeterminado): un juego tiene que cumplir todas las reglas que pongas. **Cualquier regla**: con una basta, así que Solo favoritos con Géneros RPG da todos los favoritos y todos los RPG. Las reglas que quedan en Cualquiera no cuentan ni a favor ni en contra. |
| Sistemas | Solo juegos de los sistemas que elijas. Sin elegir ninguno: todos los sistemas. |
| Géneros | Juegos con cualquiera de los géneros que elijas. Los juegos sin géneros usan su subcarpeta, como en Géneros arriba. |
| El título contiene | Títulos que contienen este texto, sin importar mayúsculas. Con **Coincidir como** en **Regex**, el texto es una expresión regular que se busca en cualquier parte del título. Un patrón no válido no coincide con nada, y el formulario lo dice. |
| Desde el año, Hasta el año | Años de lanzamiento, ambos incluidos. Los juegos sin año quedan fuera en cuanto pones cualquiera de los dos. |
| Solo favoritos | Solo los juegos que marcaste como favoritos. |
| Jugados | **Jugados** (con cualquier historial de juego), **Sin jugar** o **Cualquiera**. |
| Estado | Juegos con cualquiera de los [estados](#game-status) que elijas; **Ninguno** son los juegos sin estado, y Terminados incluye también los Completados. |
| Cuántos | **Todos**, o 5, 10, 20 o 50 al azar de los que coinciden. La selección se mantiene hasta el siguiente arranque de Tandem. |
| Emulador | Solo juegos que se inician con este emulador, por elección propia o por el predeterminado de su sistema. |
| Valoración desde, Valoración hasta | La valoración del juego de cinco estrellas, en medias estrellas. Los juegos sin valoración quedan fuera en cuanto pones cualquiera de las dos. |
| El desarrollador contiene, El editor contiene | Desarrolladores o editores que contienen este texto, sin importar mayúsculas (`Capcom`, `Square`). |
| Jugado más de, Jugado menos de | Tiempo de juego, sumando todas las sesiones, en horas (de 1 a 100). Menos de incluye también los juegos nunca jugados. |
| Última vez jugado | **En los últimos** 1, 7, 30, 90 o 365 días; **No en** 30, 90 o 365 días (incluidos los nunca jugados); o **Nunca**. |
| Orden | A–Z, Jugados recientemente, Más jugados, Fecha de adición o Sistema. La carpeta mantiene este orden; el **Ordenar por** general no aplica. |
| Abrir juegos en | **Arriba**, **Abajo** o **Predeterminado**. Los juegos que abras desde la carpeta se inician en esa pantalla, a menos que el juego tenga su propio ajuste de pantalla. |

Para echar un vistazo rápido sin crear una carpeta, los filtros de la [búsqueda](controls.md#search) usan las mismas reglas: Sistema, Género, Año (por década), Valoración (como mínimo), Estado, Jugados y Favoritos, con o sin texto escrito.

<kbd>Y</kbd> sobre una carpeta inteligente tiene **Editar reglas…**, **Abrir juegos en** y, en Más, **Convertir en carpeta manual**, que guarda los juegos que tiene ahora como una carpeta normal (como accesos directos, así que siguen también donde ya estaban). En una carpeta normal, **Hacerla carpeta inteligente** abre el mismo formulario, empezando con los sistemas que tiene dentro.

<details>
<summary>Más sobre las carpetas inteligentes</summary>

- Cuando una carpeta normal se vuelve inteligente, lo que tenía dentro y todavía no está en la cuadrícula del inicio regresa ahí.
- Las carpetas inteligentes no tienen carpetas, y no se puede mover ni meter nada en ellas a mano.
- **Abrir juegos en** también funciona en las carpetas normales.
- Las carpetas inteligentes se pueden diseñar, renombrar, ocultar y borrar como cualquier carpeta.
- Los juegos ocultos aparecen en ellas solo mientras se muestran los juegos ocultos, y ocultar una carpeta inteligente oculta la carpeta, no sus juegos.
- Se guardan en `icon-grid.json` con el resto de la cuadrícula. Las carpetas creadas antes de que existieran Coincidir y las reglas más nuevas se leen como antes: todas las reglas, ninguna de las nuevas.
- **Última vez jugado** cuenta los días desde la última vez que se calculó la carpeta (cualquier cambio en la biblioteca o en los detalles de un juego, o un nuevo arranque).

</details>

## Orden y visualización

<kbd>Y</kbd> en la pantalla de un sistema o colección, con una carpeta resaltada, abre el menú **Vista** (también en **Ajustes › Biblioteca y arte › Orden y discos** y **Ajustes › Inicio y diseño › Cómo se ven los juegos**).

- **Ordenar por**: Nombre, Jugados recientemente, Más jugados, Año de lanzamiento, Valoración, Agregados recientemente o Sistema (por sistema y luego por nombre: para colecciones que mezclan sistemas). Seguir jugando, Más jugados y Agregados recientemente mantienen su propio orden.
- **Los nombres se saltan el artículo inicial:** The Legend of Zelda va en la L, igual que la letra a la que saltan <kbd>L2</kbd> / <kbd>R2</kbd>. The, A y An del inglés siempre; Le, La, Les y L' en francés, Der, Die y Das en alemán, El, La, Los y Las en español cuando Tandem o la consola hablan ese idioma; ال al principio de un título en árabe. El japonés y el chino no tienen. **Ignorar “The” y “A”** en **Ajustes › Biblioteca y arte › Orden y discos** lo desactiva.
- **Favoritos primero** (en la misma página, o <kbd>Start</kbd> › **Ordenar**) pone tus favoritos al principio de cada lista ordenada, cada parte en el orden elegido. Un juego que marcas como favorito con una lista abierta se mueve la próxima vez que la abras.
- **Títulos de juegos**: muestra el nombre bajo cada ícono, o solo el arte.
- **Juegos ocultos**: los muestra u oculta.

## Editar un juego

Todo lo que puedes cambiar de un juego está en una sola pantalla: <kbd>Y</kbd> sobre el juego › **Editar juego** (en la cuadrícula de íconos, <kbd>Y</kbd> › **Editar** sobre su ícono). La portada del juego se ve en grande a la izquierda con Pip al lado, y debajo una copia pequeña de la pantalla de abajo tal como muestra el juego (su imagen con el logo), que sigue cada cambio. A la derecha hay cinco secciones. <kbd>L1</kbd> / <kbd>R1</kbd> pasan de una a otra, o toca una.

![La pantalla de edición de un juego que todavía no tiene arte: la sección Arte abierta, Buscar arte resaltado diciendo que faltan Portada, Imagen destacada y Logo, y seis íconos de imagen vacíos debajo.](../../site/assets/screenshots/guide/game-edit-no-art.webp "La pantalla de edición de un juego nuevo (una ilustración con un juego inventado)")

| Sección | Qué tiene |
| --- | --- |
| **Arte** | **Buscar arte**; **En las pantallas**: las pantallas de arriba y de abajo tal como se verán, con la imagen que muestra cada una y quién la eligió (mira [abajo](#the-pictures-on-the-screens)); luego **Su arte** como íconos: portada, imagen destacada, logo, pantalla de título, captura y video. Debajo, **Elegir de los resultados**, **Tamaño y posición del logo** y, en un ícono de la cuadrícula del inicio, su **Forma** y sus **Esquinas** |
| **Detalles** | Título, año, géneros, desarrollador, editor, jugadores, valoración y descripción; **Desbloquear todo**; el **Manual** del juego y su coincidencia de **Logros** |
| **Jugar** | **Emulador**, **Inicio personalizado**, **Compilar versión nativa** (juegos de Switch que Peanuts Native puede compilar), **Iniciar en**, **Pantalla de abajo al jugar**, **App complementaria** y **Cerrarla con el juego**, y en consolas AYN **Modo de rendimiento**, **Modo del ventilador** y **Frecuencia de refresco** |
| **Organizar** | Favorito, Estado, A continuación, Notas, Fijar en el inicio, Ocultar este juego, Sesiones de juego…. En un ícono de la cuadrícula del inicio: Mover a carpeta…, Agregar también a carpeta…, Sacar de la carpeta, Ordenar esta carpeta…, Quitar del inicio |
| **Restablecer y borrar** | **Restablecer detalles**, **Borrar historial de juego**, **Borrar juego…** (Desinstalar app… para un juego Android) |

<kbd>B</kbd> retrocede un nivel (una opción, la página de una imagen, una lista de carpetas) y, desde una sección, cierra la pantalla; <kbd>Y</kbd> la cierra de una vez. Una opción (Iniciar en…) lista sus alternativas con <kbd>A</kbd>, con la que está en uso marcada; <kbd>◀</kbd> / <kbd>▶</kbd> también las recorren. **Emulador** abre en cambio el [selector de emulador](#choosing-an-emulator). Una pulsación larga en una fila explica qué significa.

**Un juego sin arte.** La pantalla se abre en **Arte** con **Buscar arte** resaltado, así que basta con <kbd>Y</kbd> › **Editar juego** › <kbd>A</kbd>. Tandem escrapea ese juego con tus ajustes de escrapeo, siempre en busca de su portada, imagen destacada y logo, sin tocar las imágenes bloqueadas. La tarjeta te va contando cómo va, y no deja de contarte: a qué fuente le está preguntando (una barra corre por su borde de abajo), y luego lo que encontró (“Se encontró Portada e Imagen destacada”, y los íconos se llenan) o que no encontró nada, y dónde buscó (“No se encontró nada para … en LaunchBox”). También avisa cuando solo encontró los detalles del juego y ninguna imagen, o que ninguna de tus fuentes busca todavía juegos de ese sistema. Cuando primero hay que preparar la base de datos de LaunchBox, muestra cuánto falta. En un juego así, **Editar juego** en el menú Y dice **Sin arte**. Un juego que ya tiene su arte también se abre en **Arte**, con la carátula seleccionada.

**Arte que puede verse más nítido.** Las imágenes que descargó un Tandem anterior se guardaban más pequeñas que las de hoy (portada de 640 píxeles, imagen destacada de 1280), lo que puede verse borroso en la pantalla de abajo. En un juego así, **Buscar arte** se ilumina y dice cuáles (“Portada e Imagen destacada ahora pueden verse más nítidas”, la etiqueta dice **Más nítido**); <kbd>A</kbd> las vuelve a descargar a los tamaños de hoy, solo para ese juego. Las imágenes que elegiste tú (marcadas como **Tuyo**) se conservan. Mira [Arte más nítido](scraping.md#starting-a-scrape) para los tamaños.

**Cuando no se encuentra nada.** Un juego más nuevo que las listas de tus fuentes, o uno que ahí se llama distinto, tiene sus siguientes pasos justo debajo de la tarjeta:

- **Otro nombre…** vuelve a buscar con un nombre que escribas (el nombre de la caja, sin subtítulo, o el de inglés). **Elegir de los resultados** también usa ese nombre después.
- **Elegir de los resultados** y **Elegir una imagen**, igual que en el ícono de una imagen.
- **Configurar SteamGridDB** (o IGDB, o ScreenScraper) cuando una fuente en línea todavía no está configurada. LaunchBox y libretro solo conocen juegos más viejos; SteamGridDB (con una clave gratis) es donde suele aparecer primero el arte de los juegos nuevos de PC y Switch. Una línea bajo los pasos nombra cada fuente que sigue esperando una clave.

Sin conexión, la tarjeta dice que solo se buscó en lo que hay en la consola. En modo privado, dice que Tandem se mantiene sin conexión.

![Buscar arte después de una búsqueda sin resultados: la tarjeta dice No se encontró nada en LaunchBox, con Otro nombre…, Elegir de los resultados, Elegir una imagen y Configurar SteamGridDB debajo, y una línea que nombra las fuentes que siguen esperando una clave.](../../site/assets/screenshots/guide/game-edit-find-nothing.webp "Cuando no se encuentra nada (una ilustración con un juego inventado)")

![La pantalla de edición de Super Mario 3D Land en Arte: Buscar arte (Completo), luego En las pantallas: la de arriba y la de abajo, las dos con la imagen destacada, como Elección de Tandem, y Su arte asomando abajo.](../../site/assets/screenshots/guide/game-edit-art.webp "Arte, con todas las imágenes")

**Una imagen.** <kbd>A</kbd> sobre un ícono la muestra en grande, dice de dónde salió (la elegiste tú, la encontró un escrapeo o es de la carpeta de arte del juego) y qué pantalla la muestra ahora (**Ahora en la pantalla de arriba**), y ofrece:

- **Elegir de los resultados** (portada, imagen destacada y logo): lo que tiene cada fuente para este juego, en una cuadrícula. <kbd>L1</kbd> / <kbd>R1</kbd> cambian entre portada, imagen destacada y logo. La que elijas queda bloqueada, así que los escrapeos posteriores la respetan.
- **Elegir una imagen** (**Elegir un video** en el ícono del video): una tuya, con el selector de archivos de Android. También queda bloqueada.
- **Quitar**: olvida la imagen a la que apuntan los detalles del juego, y vuelve a verse la imagen propia de la carpeta de arte si la hay. Deshacer la devuelve. Tandem nunca borra un archivo que pusiste en las carpetas de arte.

### Elegir un emulador

<kbd>A</kbd> en la fila **Emulador** de un juego (en su tarjeta <kbd>Y</kbd>, o en **Editar juego** › **Jugar**) lista todos los emuladores instalados que pueden ejecutarlo. Cada fila tiene el ícono y el nombre de la app, lo que hace elegirla (**Inicia el juego**, **Continúa un juego abierto**, **Abre el menú propio del emulador** o, para Peanuts Native, **Primero necesita Prepare en Peanuts**, y para Asterwake, **Inicia el juego en nativo o abre la app para prepararlo**), una etiquetita que dice de dónde salió (**Integrado**, **De Cocoon** o **Tu platforms.json**), y **Predeterminado** o **Este juego** en el que está en uso. Los perfiles de una misma app van juntos bajo su nombre. <kbd>A</kbd> elige uno para este juego; elegir el **Predeterminado** le devuelve el juego a su sistema. El predeterminado del sistema se define en su página dentro de **Sistemas y emuladores**.

- **Perfiles de Cocoon.** Un archivo de plataformas de Cocoon o Daijisho en `ROMs/platforms/` puede tener varios perfiles de un emulador. Sus nombres pierden los extras entre corchetes, y la fila dice en cambio qué hace cada uno: el “Eden (Resume)” de Cocoon pasa por Thor Reaper, que te regresa al juego si todavía está abierto. Un perfil que solo repite un emulador integrado no aparece dos veces, y uno que se inicia con el propio lanzador de Cocoon (que solo funciona dentro de Cocoon) no aparece. Un perfil cuya app solo abre su propio tipo de archivo, uno que ningún emulador integrado del sistema lee, le trae ese tipo al sistema: esos archivos se vuelven juegos y se abren solo en esa app. Como cualquier app con acceso al almacenamiento puede escribir estos archivos, Tandem te pregunta antes de abrir el primer juego con uno de sus perfiles (y otra vez si el archivo cambia cómo se abre), solo toma de él cómo se abre la ventana y nunca le deja llegar a Tandem ni a otros archivos que no sean el juego.
- **Juegos de Switch.** Peanuts Native y Peanuts Native+ aparecen para todos los juegos de Switch mientras están instalados, e inician el juego por su title ID (de la biblioteca de Peanuts, o un `[0100…]` en el nombre del archivo). Tandem solo sabe si Peanuts ya preparó un juego cuando puede leer la biblioteca de Peanuts (con Shizuku); hasta entonces la fila dice **Primero necesita Prepare en Peanuts**, y Peanuts nunca es el predeterminado para ese juego. Asterwake también aparece: recibe la ruta del juego, inicia un juego que ya preparó y, si no, se abre para prepararlo, así que solo es el predeterminado cuando nada más puede jugar ese juego. Un juego de Switch 2 se juega en Peanuts Native+ o en Asterwake, primero Peanuts Native+. El sistema `switch2` se juega en Banana Native, con Asterwake y Peanuts Native+ al lado ([Juegos de Switch](switch.md)).
- **Juegos de Vita con port nativo.** Un port nativo de Android de un juego de Vita (el juego entero reconstruido para funcionar sin emulador) aparece como **Port nativo** solo para ese juego, reconocido por el title ID de su archivo `.dpt`, y pasa a ser su predeterminado en cuanto lo instalas; Vita3K sigue en la lista. Primero abre la pantalla propia del port, donde inicias el juego (salvo que el port esté configurado para saltársela). Un juego que dejaste abierto ahí vuelve donde lo dejaste, y la pantalla de abajo funciona como con cualquier otro juego.
- **Cualquier otra app.** La lista termina en **Otra app…**, que muestra tus apps instaladas: cualquiera puede abrir el juego, sea un port o un emulador que Tandem no conoce. Si la app dice que abre ese tipo de archivo, recibe el juego; si no, solo se abre, como un port que trae sus propios datos. La lista de un sistema en **Sistemas y emuladores** también termina en ella.
- **Un comando de inicio tuyo.** **Editar juego** › **Jugar** › **Inicio personalizado** acepta una línea `am start`, como en Pegasus, y abre el juego con ella en lugar de su emulador: `-n paquete/actividad`, `-a`, `-d`, `-t`, `-c`, `-f` y extras (`--es`, `--ez`, `--ei`, `--el`, `--ef`, `--eu`, `--esa`); si la pegas con `adb shell am start` delante, no pasa nada. `{file.uri}`, `{file.path}` y las demás [plantillas](platforms.md) ponen el juego. Un juego que es solo una línea así, por ejemplo un título de 3DS instalado dentro de Azahar cuando ya no tienes la ROM, se agrega con <kbd>Y</kbd> sobre su sistema › **Más** › **Agregar un juego con un comando de inicio**: un nombre y la línea, guardados como `<name>.launch` en la carpeta del sistema (también puedes escribir ese archivo tú). La línea se lee, nunca se ejecuta en una shell; como un perfil de Cocoon, solo aporta cómo se abre la ventana, nunca llega al propio Tandem ni a otros archivos que no sean el juego, y Tandem te pregunta una vez antes del primer inicio (y otra vez si la línea cambia). Vacía la línea para volver al emulador.

### Las imágenes de las pantallas

Un juego tiene imágenes (portada, imagen destacada, logo, capturas…), y cada pantalla muestra una de ellas detrás del juego. **En las pantallas**, en la sección **Arte** (donde se abre <kbd>Y</kbd> sobre el juego › **Editar juego**), muestra la **Pantalla de arriba** y la **Pantalla de abajo** tal como se verán, cada una con la imagen que muestra y quién la eligió:

- **Lo elige Tandem**, con la marca de Pip: Tandem elige la imagen más nítida que encaja en esa pantalla (mira abajo). Así empiezan todos los juegos.
- **Lo eliges tú**, con un pin: la elegiste tú, y se queda hasta que elijas otra.

<kbd>A</kbd> sobre una pantalla abre su página.

![La página de la pantalla de arriba de Mario Kart 7: la pantalla en grande mostrando la imagen destacada (elección de Tandem, 1920×1080 de LaunchBox), y luego Todo el arte: Que elija Tandem marcado y cada imagen como un ícono con su tipo, tamaño y procedencia.](../../site/assets/screenshots/guide/game-edit-screen-art.webp "La página de una pantalla")

- Arriba, esa pantalla en grande, recortada como se ve de verdad (la de abajo muestra una imagen demasiado pequeña para llenarla, completa y más pequeña, sobre un desenfoque de sí misma). Muestra la imagen resaltada mientras te mueves, con **Vista previa** y lo que hará <kbd>A</kbd>.
- **Que elija Tandem** va primero, mostrando la imagen que elegiría Tandem. Está marcada mientras Tandem elige; <kbd>A</kbd> le devuelve la pantalla.
- Luego **Todo el arte**: todo lo que tiene el juego, de sus detalles y de cada carpeta de arte (también varias versiones de un mismo tipo), cada una con su tipo (Imagen destacada, Banner, Fanart, Pantalla de título, Captura, Portada, Escaneo de caja, Logo, Tu imagen), su tamaño en píxeles y de dónde salió (SteamGridDB, ScreenScraper, LaunchBox, IGDB, libretro, Steam, **Tu archivo**, **Descargada** por un Tandem anterior, o **Carpeta de arte** para imágenes que pusiste tú u otro frontend). La que está en pantalla va marcada, con **Lo elige Tandem** o **Lo eliges tú**; la marca de Pip está en la que elegiría Tandem. Un tamaño en naranja es demasiado pequeño para llenar la pantalla de abajo. Las que pueden llenar una pantalla van primero, de la más grande a la más pequeña.
- <kbd>A</kbd> sobre una imagen la muestra en esta pantalla al instante. Deshacer devuelve lo que había. Para las dos pantallas, elígela en cada una.
- **Conseguir más arte**: **Buscar arte** (como arriba), **Elegir de las fuentes** (lo que tienen SteamGridDB, ScreenScraper, IGDB y LaunchBox, según las tengas configuradas), **Configurar SteamGridDB** mientras no tenga clave (una clave gratis trae imágenes destacadas grandes, logos y portadas altas de Switch) y **Agregar desde un archivo**: una imagen de la consola, guardada en `ROMs/tandem/art/games/<system>/` y mostrada en esta pantalla. Tandem también muestra cualquier imagen que pongas en `ROMs/downloaded_media/<system>/fanart/` (con el nombre del archivo del juego).

Cambiar una imagen en su propia página (una imagen destacada nueva, por ejemplo) se ve al instante en todas partes: los íconos, las pantallas de aquí y el inicio de atrás.

**Cómo elige Tandem.** En la pantalla de arriba manda el arte principal del juego (una imagen destacada o un fanart), luego una pantalla de título, luego una captura y luego la caja, cada una según cuánto de ella conserva un recorte a 16:9 y qué tan nítida se ve. La pantalla de abajo es casi cuadrada y está cerca de tus ojos, así que es más exigente con el tamaño: una imagen destacada grande (la de 3840 × 1240 de SteamGridDB, guardada a 2560 × 827) sigue mandando ahí, recortada en su parte con más acción, pero una imagen que habría que agrandar más de 1,5× se mostraría pequeña, así que solo cuenta por cuánto de la pantalla llena. Un banner pequeño de 1920 × 620 se ve como una franja delgada, así que gana una captura o una pantalla de título que llene la pantalla; entre imágenes del mismo tipo, siempre gana la más grande. Tu elección se salta todo esto.

**Detalles.**

- <kbd>A</kbd> sobre un campo escribe un valor nuevo y lo **bloquea**, para que el escrapeo no lo toque.
- <kbd>X</kbd> bloquea o desbloquea un campo.
- Vaciar un campo se lo devuelve al escrapeo.
- La **Valoración** es de 5 (4,5, por ejemplo).
- **Restablecer y borrar › Restablecer detalles** (mantén <kbd>A</kbd>) vacía todos los campos que llenaste tú o un escrapeo y los desbloquea, listos para un **Buscar arte** desde cero. Deshacer los recupera.

Algunas cosas por juego también viven en sus secciones:

| Fila | Qué hace |
| --- | --- |
| App complementaria (**Jugar**) | Una app de Android (una guía, un mapa, un reproductor de música) que se inicia en la pantalla de abajo con el juego, en lugar del compañero de Tandem. **Cerrarla con el juego** la cierra cuando vuelves a Tandem (esto requiere Shizuku), o la deja abierta. |
| Logros (**Detalles**) | El juego de RetroAchievements con el que está emparejado este. Su página lista los juegos más parecidos de RetroAchievements si iniciaste sesión, **Escribir ID** toma el número de la dirección de la página del juego y **Sin logros** los apaga para este juego. **Automático** vuelve al emparejamiento propio de Tandem por archivo y título. |
| Manual (**Detalles**) | El manual o la guía del juego: el que se encontró por nombre en `ROMs/manuals`, o un archivo que elijas (**Elegir archivo**), que se copia y se recuerda para este juego. **Leer** lo abre. Mira [Manuales y guías](#manuals-and-guides). |
| Tamaño y posición del logo (**Arte**) | El **Tamaño** del logo (50–150 %), su **Posición** (Automático, Izquierda, Centro, Derecha, Arriba o Abajo) y un empujoncito hacia cada lado, cada uno con <kbd>◀</kbd> / <kbd>▶</kbd>, sobre el arte del juego. La otra pantalla y la copia pequeña de la izquierda muestran cada cambio al momento. |

Una app complementaria solo se inicia con dos pantallas, cuando el juego empieza en la pantalla de arriba y su sistema no le deja la pantalla de abajo al emulador. La pantalla de abajo muestra una insignia pequeña en un juego que tiene una.

Todo esto se guarda en los detalles del juego, así que viaja con él entre subcarpetas y va en cada respaldo.

## Estado del juego

Lleva la cuenta de cómo vas con cada juego. <kbd>Y</kbd> › **Estado** le pone uno, y **Sin estado** lo quita:

| Estado | Significa |
| --- | --- |
| Pendiente | Para jugar algún día |
| Jugando | En curso |
| Terminado | Viste los créditos |
| Completado | Todo hecho, al 100% |
| Archivado | Apartado por ahora |
| Sin fin | Sin final, se juega por diversión |

Un juego pendiente, o sin estado, pasa solo a **Jugando** después de una sesión de diez minutos o más; nada más cambia por su cuenta. La primera vez que terminas un juego queda registrada, aunque vuelvas a Jugando para una segunda vuelta.

El estado aparece en la otra pantalla con el juego, junto a su tiempo de juego frente a la estimación de HowLongToBeat (cuando un escrapeo la trajo) y su progreso en RetroAchievements. **Jugando**, **Pendientes** y **Terminados** son colecciones que puedes poner en la cuadrícula de íconos, y las carpetas inteligentes pueden filtrar por estado.

### Trofeos

Tandem da sus propios trofeos, ganados con tus partidas y los estados de tus juegos en todos los sistemas, incluidos los de Switch y PC: 25 de bronce, plata y oro (juega una hora, termina cinco juegos, juega siete días seguidos, empieza un juego antes de las 7 de la mañana…) y uno de platino, **Maestro de Tandem**, por ganar todos los demás. Cada uno se celebra al ganarlo.

Se calculan cada vez a partir de tu historial de juego, así que nunca lo contradicen; solo se guarda el día en que se ganó cada uno por primera vez.

### RetroAchievements

Inicia sesión con tu usuario y tu clave Web API de RetroAchievements en **Ajustes › Biblioteca y arte › Cuentas › RetroAchievements** (en retroachievements.org: **Settings › Keys**). Cada juego se empareja con su set de RetroAchievements la primera vez que lo resaltas:

- **Por el hash del archivo**, calculado en la consola como lo hace RetroAchievements: para cartuchos y DS, y para discos: PlayStation, PlayStation 2 y PSP (sus archivos de arranque), Sega CD y Saturn (la cabecera del disco) y PC Engine CD (su programa de arranque), a partir de imágenes `.cue`/`.bin`, `.iso`, `.img` y `.cso`. Un juego de varios discos se empareja por el disco 1. Las imágenes CHD, PBP y de Dreamcast todavía no se leen; esos juegos se emparejan por título.
- **Si no, por su título.** **Editar juego › Detalles › Logros** elige otro set a mano, o ninguno.

Luego:

- **La pantalla de abajo** muestra tu progreso bajo el tiempo de juego del juego resaltado.
- **<kbd>Y</kbd> › Logros** sobre el juego lista el set completo: cuántos tienes y tus puntos (y cuántos en hardcore y en softcore), y luego cada logro con su insignia (gris mientras está bloqueado), descripción, puntos, qué tan raro es (el porcentaje de jugadores del juego que lo tienen), cuándo lo conseguiste y en qué modo, y una etiqueta **Perdible** en los que puedes perder para siempre. La otra pantalla muestra el resaltado con su descripción completa.

  | Botón | Qué hace |
  | --- | --- |
  | <kbd>L1</kbd> / <kbd>R1</kbd> | Filtro: Todos, Bloqueados, Desbloqueados, Perdibles (con cuántos hay de cada uno) |
  | <kbd>Y</kbd> | Orden: el del set, los más raros primero, los de más puntos primero |
  | <kbd>A</kbd> | Pistas: comentarios de jugadores sobre este logro, de RetroAchievements |
  | <kbd>X</kbd> | Volver a preguntar a RetroAchievements |
  | <kbd>B</kbd> | Salir de las pistas, y luego cerrar |

  Las pistas se descargan cuando presionas <kbd>A</kbd>, y solo entonces. Pueden arruinarte la sorpresa, así que se quedan borrosas hasta que vuelves a presionar <kbd>A</kbd> (o tocas una); **Más** (o <kbd>X</kbd>) carga las siguientes. El filtro y el orden se quedan como los dejaste hasta que se cierra Tandem.
- **Mientras juegas** (estilos Arte del juego y Compañero de Tandem en la pantalla de abajo), una etiqueta **Logros** abre el set debajo del juego: primero los que faltan, con **Bloqueados**, **Perdibles** y **Todos** para tocar. Toca un logro para abrir su descripción y las pistas de los jugadores; ese toque es lo único que las descarga, y están borrosas hasta que las tocas. El mando sigue con el juego. La página muestra lo que se guardó de la última consulta; **Consultar de nuevo** le vuelve a preguntar a RetroAchievements. Fuera de eso, no se consulta nada mientras juegas.

La lista se guarda en la consola después de descargarla, así que se abre al instante y en modo privado; **Cerrar sesión** la borra. Los juegos ocultos nunca se emparejan, listan ni consultan. Lo que recibe RetroAchievements está en [Privacidad](privacy.md#what-is-sent-and-to-whom).

### Logros de Steam

Un juego de Steam (un acceso directo `.steam`, mira [Juegos de Windows y Steam](#windows-and-steam-games)) puede mostrar sus logros de Steam, igual que se muestran los de RetroAchievements en los juegos de consola. Configúralo en **Ajustes › Biblioteca y arte › Cuentas › Steam**:

1. **Clave Web API de Steam**: tu propia clave de [steamcommunity.com/dev/apikey](https://steamcommunity.com/dev/apikey) (cualquier nombre de dominio sirve). Se guarda en este dispositivo, fuera de los respaldos de Android, y solo va a Steam.
2. **Cuenta de Steam**: tu SteamID64, la dirección de tu perfil (`steamcommunity.com/profiles/…` o `…/id/name`) o tu nombre de perfil, que Tandem resuelve a través de Steam. Al iniciar sesión se consultan todos los juegos de Steam una vez.
3. **Buscar logros** le vuelve a preguntar a Steam por todos los juegos de Steam. Si no, un juego se consulta cuando lo resaltas (como mucho cada diez minutos) y cuando vuelves de jugarlo (enseguida, o cuando hayan pasado dos minutos desde la última consulta). **Cerrar sesión** olvida la clave, la cuenta y todo lo descargado para ellas.

> [!IMPORTANT]
> Tus **Detalles del juego** tienen que ser **Públicos** en la configuración de privacidad del perfil de Steam, o Steam se niega a decir qué desbloqueaste.

Luego:

- **La pantalla de abajo** muestra una etiqueta **Steam**, cuántos has desbloqueado y los últimos desbloqueos, con los siguientes por conseguir en gris, bajo el tiempo de juego del juego.
- **<kbd>Y</kbd> › Logros** sobre el juego los lista todos: su ícono (gris mientras está bloqueado), nombre, descripción (uno oculto lo dice hasta que lo desbloqueas), cuándo lo desbloqueaste y qué tan raro es, como porcentaje de jugadores que lo tienen. <kbd>A</kbd> lee la descripción; <kbd>X</kbd> le vuelve a preguntar a Steam.
- **Estadísticas › Logros** tiene tu cuenta de Steam junto a tu perfil de RetroAchievements, junta en una sola lista los desbloqueos de ambos servicios de los últimos 30 días (los de Steam con una etiqueta **Steam**) y lista debajo todos los juegos de Steam con logros. <kbd>A</kbd> sobre un juego abre su lista.
- **Cuando vuelves** de un juego de Steam, Tandem lo consulta en segundo plano y Pip te cuenta qué desbloqueaste: un mensaje por logro, con su ícono y qué tan raro es, para los tres primeros, y luego uno para el resto. No se dice nada la primera vez que se consulta un juego, así que iniciar sesión con cien logros ya conseguidos no hace ruido.

Un juego de Steam transmitido ([un archivo `.moonlight`](streaming.md#a-tile-for-each-streamed-game)) se suma en cuanto su archivo tiene una línea `[steam] <app id>`. Los juegos ocultos nunca se consultan, y en modo privado no se envía nada. Lo que recibe Steam está en [Privacidad](privacy.md#what-is-sent-and-to-whom).

## Tiempo de juego

Tandem registra cuánto juegas cada juego, desde que lo inicia hasta que vuelve a estar en pantalla.

Para cada juego tienes el tiempo total jugado, cuántas veces lo iniciaste y cuándo jugaste por última vez. La pantalla de abajo los muestra, y las carpetas muestran el total de todo lo que tienen dentro. Para borrar el historial de un juego, <kbd>Y</kbd> › **Editar juego** › **Restablecer y borrar** › **Borrar historial de juego**. El **Diario** guarda una línea de tiempo de sesiones con tus propias notas.

> [!NOTE]
> Una sesión de menos de diez segundos se toma como un arranque fallido y no cuenta (el juego igual pasa a ser el último jugado, así que Continuar lo muestra), y una sola sesión cuenta como mucho seis horas, por si la consola se durmió con un juego abierto.

### Estadísticas

La pantalla **Estadísticas** se abre desde <kbd>Start</kbd> › **Herramientas** › **Estadísticas**, la app **Estadísticas** o **Trofeos** de la cuadrícula de íconos, o la etiqueta **★ Estadísticas** de la barra superior cuando está activada. <kbd>L1</kbd> / <kbd>R1</kbd> cambian de pestaña:

| Pestaña | Qué muestra |
| --- | --- |
| Resumen | Tiempo de juego total, sesiones y rachas, una gráfica de 30 días, tus juegos más jugados y el tiempo de juego por sistema como mosaico (un cuadro por sistema, del tamaño de su parte). <kbd>A</kbd> sobre un sistema lista los juegos que has jugado en él, los más jugados primero; el cuadro que comparten los sistemas más pequeños (“6 más”) lista los juegos jugados en todos ellos |
| Biblioteca | Tus juegos jugados por estado: Jugando, Pendientes, Terminados y completados, Archivados, Sin fin. **Ordena tus juegos jugados** recorre uno por uno los que no tienen estado, los más jugados primero |
| Trofeos | La vitrina de los juegos que terminaste, y cada trofeo, con los que aún están bloqueados mostrando un anillo de cuánto te falta |
| Sesiones | Cada sesión de juego (abajo) |
| Logros | Tus RetroAchievements, si iniciaste sesión |

**Exportar estadísticas de juego** (**Ajustes › Juego y sistema › Tus datos**) escribe el tiempo de juego, las veces jugado y la última partida de cada juego en `ROMs/tandem/play-stats.csv`.

### Editar sesiones

Corrige una sesión que se alargó de más o une dos mitades de una misma noche. **Estadísticas › Sesiones** lista cada sesión, de la más nueva a la más vieja y agrupadas por día, con la portada del juego, el título, la hora de inicio y la duración. <kbd>Y</kbd> sobre un juego › **Editar juego** › **Organizar** › **Sesiones de juego…** abre la misma lista solo con las sesiones de ese juego; **Mostrar todo** vuelve a todas.

<kbd>Y</kbd> sobre una sesión (o una pulsación larga) abre su menú:

| Opción | Qué hace |
| --- | --- |
| Editar duración | <kbd>◀</kbd> / <kbd>▶</kbd> la cambia minuto a minuto, <kbd>L1</kbd> / <kbd>R1</kbd> de diez en diez minutos. De un minuto a 24 horas. |
| Cambiar fecha y hora | <kbd>◀</kbd> / <kbd>▶</kbd> mueve el día de uno en uno, o la hora minuto a minuto; <kbd>L1</kbd> / <kbd>R1</kbd>, una semana o una hora a la vez. Una sesión no puede terminar en el futuro. |
| Unir con la siguiente | Aparece cuando la siguiente sesión es del mismo juego y empieza menos de 10 minutos después de que terminó esta. Las dos se vuelven una sola sesión con las duraciones sumadas. |
| Solo este juego | Muestra solo las sesiones de este juego. |
| Borrar | Quita la sesión. Mantén <kbd>A</kbd> hasta que se llene el anillo. |

**Borrar todas las sesiones**, arriba de la lista, quita todas las sesiones que se ven (solo las del juego, cuando la lista muestra un juego): mantén **Borrar** en la ventana emergente hasta que se llene el anillo.

> [!WARNING]
> Borrar sesiones no se puede deshacer.

Después de cualquier cambio, el tiempo de juego, las veces jugado y la última partida del juego se vuelven a calcular a partir de sus sesiones, y los totales, rachas y gráfica de Estadísticas se actualizan.

<details>
<summary>Tiempo de juego importado, notas del Diario, juegos borrados y ocultos</summary>

- El tiempo de juego importado de otro frontend no tiene sesiones, así que no se puede editar aquí y se queda como estaba; **Borrar historial de juego** lo borra.
- Las notas del Diario se mueven con su sesión, se juntan cuando se unen dos sesiones y se van cuando se borra una sesión.
- Las sesiones de un juego que borraste con **Conservar estadísticas de juego** se quedan en la lista con su título anterior, con su portada guardada si la hay.
- Las sesiones de juegos ocultos solo aparecen mientras se muestran los juegos ocultos, y en modo privado solo mientras están a la vista.

</details>

## Borrar un juego

Libera espacio sin levantarte del sillón: <kbd>Y</kbd> sobre un juego › **Editar juego** › **Restablecer y borrar** › **Borrar juego…** lo quita de tu almacenamiento y de Tandem. Antes de borrar nada, una ventana emergente lista exactamente lo que se va a quitar, con tamaños:

- **Los archivos del juego,** con todas sus partes (abajo).
- **Su arte descargado** (activado por defecto): cada imagen y clip con el nombre del juego en `ROMs/downloaded_media/<system>/<kind>/`. Si otro juego del mismo sistema tiene el mismo nombre de archivo, muestra el mismo arte, así que el arte se queda.
- **El registro propio de Tandem**: sus detalles, favorito, entrada en A continuación, ícono de la cuadrícula del inicio, colecciones y memoria de carpetas ocultas. **Conservar estadísticas de juego** (desactivado por defecto) guarda su tiempo de juego, sesiones y notas del Diario para la app Estadísticas.
- **Las partidas guardadas se quedan en el emulador.** Tandem no sabe dónde las guarda cada emulador, así que nunca las toca.

Mantén **Borrar** (<kbd>A</kbd>, o con el dedo) hasta que se llene el anillo; si sueltas antes, se cancela. Un aviso dice cuánto espacio se liberó.

> [!CAUTION]
> Borrar un juego no se puede deshacer.

Algunos juegos en realidad no están en tu carpeta de juegos:

- **Los juegos de PC** (`.pcgame`, `.desktop`, `.steam` y accesos directos parecidos para GameNative, Winlator o Steam vía DroidDeck), los archivos `.dpt` de **Vita** y los archivos de title id `.ps3` de **PS3** son solo accesos directos. Borrar uno quita el acceso directo; el juego en sí sigue instalado en su app, así que desinstálalo ahí para liberar el espacio.
- **Los juegos Android** muestran en cambio **Desinstalar app…**, que abre la pantalla de desinstalación de Android. Cuando la app ya no está, Tandem la olvida.

<details>
<summary>Juegos de varios archivos, y lo que Tandem nunca borrará</summary>

**Los juegos de varios archivos se llevan sus partes:** un `.cue` sus pistas `.bin`, un `.gdi` sus pistas, una lista `.m3u` sus discos (y sus pistas), un [juego de varios discos](#multi-disc-games) sin lista todos sus discos, un `.ccd` su `.img` y su `.sub`, un `.mds` su `.mdf`, y un juego en carpeta (una carpeta `Game.ps3` de PS3, por ejemplo) todo lo que tiene dentro. Una parte que todavía usa otra lista o hoja cue de la misma carpeta se queda, y la ventana emergente lo dice.

**Seguridad.** Tandem solo borra dentro de la carpeta ROMs, las carpetas que agregaste en Sistemas y `downloaded_media`. Revisa dónde está de verdad cada archivo, y se niega cuando un archivo o un enlace dentro de un juego apunta a otro lado. Nunca borra la carpeta completa de un sistema, ni una carpeta que tenga otros juegos. Un juego abierto hay que cerrarlo primero (la ventana emergente ofrece cerrarlo). Un juego oculto se puede borrar mientras se muestran los juegos ocultos; en modo privado su nombre nunca aparece en un aviso, y no se registra nada sobre él.

</details>

## Dónde viven tus datos

Tandem guarda todo lo que sabe como archivos JSON sencillos en el almacenamiento privado de la app.

> [!WARNING]
> Desinstalar Tandem borra estos archivos. [Respáldalos](#back-up-and-restore) primero para conservarlos.

<details>
<summary>Los archivos, uno por uno</summary>

- `library.json`: lo que sabe de cada juego: título, descripción, géneros, desarrollador, editor, año, jugadores, valoración, favorito, oculto, emulador elegido, rutas del arte e historial de juego.
- `settings.json`: tus ajustes, incluidos el aspecto, las carpetas ocultas y la vigilancia de carpetas.
- `icon-grid.json` (cuadrícula del inicio y carpetas), `home.json` (dock y ajustes del inicio), `widgets.json`, `sessions.json` (sesiones de juego), `journal.json`, `extras.json`, `trophies.json` (el día en que se ganó cada trofeo; no va en los respaldos, porque los trofeos se recalculan a partir de tus partidas), `systems.json` (emuladores elegidos, carpetas de sistema y las carpetas de juegos que agregaste), `app-prefs.json` (tus elecciones para las apps de Android, mira [Apps de Android](apps.md)), `controllers.json`, `scraping.json` y `manual-pages.json` (la página en la que se quedó cada manual).

</details>

## Respaldar y restaurar

Guarda tus favoritos, tiempo de juego, diseño y ajustes en una carpeta que puedes copiar a donde sea, y recupéralos después.

**Respaldar.** **Ajustes › Juego y sistema › Tus datos › Respaldar** guarda un respaldo nuevo en `ROMs/tandem/backup/<date_time>/`; los respaldos anteriores se quedan. Tú eliges qué entra, con cuatro tarjetas que <kbd>A</kbd> marca o desmarca:

| Parte | Contiene |
|---|---|
| Datos de juegos | Favoritos, detalles, tiempo de juego, sesiones de juego, diario, carpetas ocultas, emparejamientos de RetroAchievements |
| Aspecto | Tema, colores, fondos, sonidos, movimiento |
| Diseño y carpetas | Cuadrícula de íconos, carpetas, dock, widgets |
| Sistemas y emuladores | Emuladores elegidos, carpetas de sistema, elecciones de apps (pantalla, nombre, ícono), mandos, ajustes de escrapeo |

> [!NOTE]
> Las claves e inicios de sesión de escrapeo y tu clave de RetroAchievements quedan fuera a menos que actives **Claves de cuentas e inicios de sesión**. La carpeta de respaldos está en el almacenamiento compartido, donde otras apps con acceso al almacenamiento pueden leerla.

**Restaurar.** **Restaurar** lista los respaldos, del más nuevo al más viejo, con un resumen como “1204 juegos · 38 íconos · 6 carpetas · hace 2 días”, y si cada uno se hizo a mano o automáticamente.

1. Elige un respaldo.
2. Marca las partes que quieres recuperar (una parte sin marcar conserva lo que hay ahora en la consola).
3. Confirma. Las pantallas se actualizan al instante.

<kbd>X</kbd> borra el respaldo resaltado.

<details>
<summary>Respaldos automáticos, qué tiene un respaldo y respaldos antiguos</summary>

- **Respaldos automáticos.** Tandem guarda uno antes de restaurar, antes de **Importar mi configuración de Cocoon** y antes de **Restablecer aspecto**. Conserva los últimos cinco respaldos automáticos; los que haces tú se quedan hasta que los borres.
- **Qué tiene dentro.** Cada respaldo es una carpeta con los archivos de [arriba](#where-your-data-lives) más un `manifest.json` que lista lo que tiene, los conteos (juegos, íconos, carpetas, widgets, sesiones) y la versión de Tandem.
- **Cada parte se restaura por separado:** si una no se puede leer, las demás se recuperan igual, y el mensaje dice cuál falló. Restaurar nunca desactiva el modo privado, y las claves que ya están en la consola se quedan cuando el respaldo no tiene ninguna.
- **Respaldos antiguos.** Un respaldo hecho por un Tandem anterior (`library.json` y `settings.json` directamente en `ROMs/tandem/backup/`) aparece al final de la lista como **Copia anterior**.

</details>
