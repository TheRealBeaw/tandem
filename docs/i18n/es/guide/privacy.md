# Privacidad y escrapeo

Tu biblioteca y tu historial de juego se quedan en tu consola. Tandem no tiene analíticas, telemetría, anuncios ni cuenta propia, y solo se conecta para funciones que tú inicias: escrapear arte y detalles, los logros de RetroAchievements o de Steam si inicias sesión, el estado de Discord si lo conectas y la galería de looks cuando la abres. Las dos excepciones son una revisión diaria de si hay una versión nueva de Tandem y el arte de los accesos directos de Steam, ambas explicadas abajo. [Bump](#bump), si lo activas, intercambia una tarjetita con los Tandem que estén al alcance del Bluetooth y nunca se conecta a internet.

## Cuándo usa Tandem la red

Estos son todos los momentos en que Tandem habla con internet. Casi todos empiezan con algo que haces tú; los dos últimos (marcados como excepciones) son los únicos que pasan solos.

- **Escrapear**: **Ajustes › Biblioteca y arte › Escrapear biblioteca**, <kbd>Y</kbd> › **Escrapear estos juegos** sobre un sistema, o **Buscar arte** en la pantalla de edición de un juego (<kbd>Y</kbd> › **Editar juego**). Un escrapeo que inicias sigue en segundo plano, con su progreso en la pantalla de abajo, hasta que termina o lo detienes.
- **Elegir de los resultados** en la pantalla de edición de un juego, que les pide a tus fuentes imágenes de ese juego en particular.
- **Descargar arte de sistemas** (**Ajustes › Aspecto › Íconos de sistemas**, la pantalla **Escrapear biblioteca**, o **Editar › Aspecto › Arte** de un sistema), que descarga fotos, logos y fondos de tus sistemas en sí, nunca nada sobre tus juegos. Mira [Arte de sistemas](scraping.md#system-art).
- **Probar** en la tarjeta de una fuente, que busca un juego muy conocido, nunca uno tuyo.
- **La base de datos de LaunchBox**, que se descarga solo si aceptas. Un escrapeo que inicias actualiza una copia de más de un mes, solo con Wi-Fi.
- **RetroAchievements**, solo después de que inicias sesión con tu usuario y tu clave de la API web: tu perfil y tus desbloqueos recientes en Estadísticas › Logros, el progreso de un juego cuando está resaltado (como mucho cada diez minutos), su lista completa cuando abres <kbd>Y</kbd> › **Logros** (o la página **Logros** dentro del juego, si no se guardó nada antes), y la página de coincidencia de **Logros** de un juego (su pantalla de edición › **Detalles**) cuando la abres. Los comentarios de un logro (pistas de otros jugadores) se descargan solo cuando presionas <kbd>A</kbd> o tocas ese logro, nunca antes. No se revisa nada mientras juegas, y nunca para un juego oculto.
- **Logros de Steam**, solo después de que ingresas tu propia clave de la Steam Web API y tu cuenta: al iniciar sesión, cuando eliges **Buscar logros**, cuando un juego de Steam está resaltado (como mucho cada diez minutos) y una vez al volver de jugar uno (nunca para un juego oculto).
- **Estado de Discord**, solo después de que conectas tu cuenta de Discord, y solo mientras se juega (mira [Estado de Discord](#discord-status)).
- **Conseguir un look** (**Ajustes › Aspecto › Conseguir un look**): al abrirlo, lee de GitHub la lista de la galería de la comunidad, luego las imágenes de vista previa de los looks que muestra, y el archivo de un look cuando eliges uno. **Desde un enlace**, o un enlace `tandem://look` de un código QR, descarga un archivo, después de que dices que sí. Sin cuenta, y no se envía nada sobre ti ni sobre tus juegos. Mira [Compartir looks](themes.md#sharing-looks).
- **La búsqueda de actualizaciones**, la primera excepción: una vez al día mientras Tandem está abierto (y cuando presionas <kbd>A</kbd> en **Ajustes › Juego y sistema › Actualizaciones › Actualizaciones**), Tandem le pregunta a GitHub el número de su última versión. No se envía nada tuyo más allá de lo que lleva cualquier descarga (tu dirección IP). Abrir la ventana de actualización también descarga las capturas de la versión, si tiene, para la vista previa. El APK nuevo solo se descarga cuando presionas **Actualizar**. **Buscar automáticamente** (en el mismo lugar) la desactiva, el modo privado se la salta, y las compilaciones hechas sin autoactualización no la tienen. Mira [Actualizaciones](getting-started.md#software-updates).
- **El arte de los accesos directos de Steam**, la segunda excepción: después de buscar juegos en la biblioteca, un juego de Windows que es un acceso directo `.steam` (o un juego de Steam instalado en DroidDeck o GameNative) y todavía no tiene portada, imagen destacada ni logo los toma de las imágenes públicas de la tienda de Steam, por su app id. Sin cuenta, sin clave, sin enviar nada más, nunca para un juego oculto y nunca en modo privado. Para evitarlo, pon tú mismo las imágenes en su lugar ([Arte de Windows y Steam](library.md#windows-and-steam-games)).

Tandem nunca escrapea por su cuenta ni con horario. Peanuts Native, la sincronización de partidas de Switch ([Juegos de Switch](switch.md)) y la lectura de los juegos instalados en DroidDeck y GameNative ([cómo](library.md#games-installed-in-droiddeck-and-gamenative)) funcionan solo en el dispositivo, con Shizuku, y nunca se conectan a internet: sus imágenes se copian de lo que esas apps ya tienen.

> [!TIP]
> En [modo privado](#private-mode) no pasa nada de esto: Tandem se queda sin conexión.

<details>
<summary>Los permisos detrás de todo esto</summary>

Tandem declara el permiso `INTERNET` de Android solo para escrapear, RetroAchievements, los logros de Steam, el estado de Discord, la galería de looks y su propia búsqueda de actualizaciones; no hay reportes de fallos. Mira el [manifiesto](../../../../app/src/main/AndroidManifest.xml) y el código. `ACCESS_NETWORK_STATE` solo sirve para avisarte antes de una descarga grande con datos móviles.

</details>

## Qué se envía y a quién

Esto es exactamente lo que recibe cada servicio. Cada fuente se puede desactivar en **Ajustes › Biblioteca y arte › Configurar fuentes**; una fuente desactivada nunca se contacta.

| Servicio | Cuándo | Qué recibe |
| --- | --- | --- |
| LaunchBox | Activado por defecto, sin cuenta | Nada sobre tus juegos: se descarga la base de datos completa y los juegos se emparejan en el dispositivo. Luego, las imágenes que obtienes se descargan por nombre. |
| Miniaturas de libretro | Activado por defecto, sin cuenta | La lista de la carpeta de un sistema, una vez por semana; luego, nombres de imágenes armados con el nombre de archivo o el título de tu juego. |
| ScreenScraper | Solo con tus propias credenciales | Tu usuario y tu ID de desarrollador y, por cada juego, su nombre de archivo, tamaño, sistema y checksum (para archivos de hasta 64 MB), o su título cuando no se reconoce el archivo. |
| IGDB | Solo con tu propio client ID y secret de Twitch | Tu client ID y tu secret (a Twitch, para un token de corta duración), y luego el título y el sistema del juego. |
| iiDB | Solo con tu propia clave de API | Título del juego, sistema y región preferida. La clave se envía solo a la API de iiDB y queda fuera de las copias de seguridad. |
| SteamGridDB | Solo con tu propia clave de API | Tu clave de API y el título del juego. |
| HowLongToBeat | Desactivado hasta que lo activas | El título del juego. |
| Arte de sistemas: Wikidata y Wikimedia Commons | Cuando descargas arte de sistemas; sin cuenta | Wikidata: los ids de Wikidata de tus sistemas, en una sola consulta. Commons: los nombres de archivo que devolvió Wikidata. Luego, las imágenes, por sus direcciones. |
| Arte de sistemas: íconos de RetroArch (en GitHub) | Cuando descargas arte de sistemas; sin cuenta | El nombre libretro de cada sistema (“Nintendo - Game Boy”), como parte de la dirección de su ícono. |
| Arte de sistemas: ScreenScraper e IGDB | Cuando descargas arte de sistemas, solo si están activados y configurados | ScreenScraper: tu usuario y tu ID de desarrollador, para leer su lista de todos los sistemas (no se envía cuáles tienes), y luego las imágenes. IGDB: tu client ID y tu secret (a Twitch), y luego los ids de IGDB de tus sistemas. |
| RetroAchievements | Solo con la sesión iniciada | Tu usuario y tu clave de la API web, la lista pública de juegos del sistema (guardada en caché una semana), el ID de un juego emparejado para obtener tu progreso y su lista, y el ID de un logro cuyas pistas abres. Los juegos se emparejan con un hash calculado en el dispositivo (también para juegos en disco: PlayStation, PlayStation 2, PSP, Sega CD, Saturn, PC Engine CD); el archivo y el hash nunca se envían, el hash solo se compara con la lista en el dispositivo. Las imágenes de las insignias vienen de media.retroachievements.org. |
| Imágenes de la tienda de Steam | Después de buscar juegos, para accesos directos `.steam` sin arte | El app id del acceso directo, como parte de la dirección de la imagen. |
| Steam Web API | Solo con tu propia clave y tu cuenta | Tu clave y tu SteamID64 (o el nombre de perfil que escribiste, una vez, para encontrarlo), y el app id de cada juego de Steam de tu biblioteca, para leer sus logros con sus nombres e íconos. El porcentaje de jugadores que tiene cada uno se pide solo con el app id. |
| Discord | Solo después de que conectas tu cuenta (las versiones de Tandem lo incluyen; una compilación desde el código fuente puede no tenerlo) | Mientras se juega: el título del juego, su portada y cuándo empezaste. La conexión con Discord solo se queda abierta mientras juegas y un minuto después. |
| La galería de looks (GitHub) | Cuando abres **Conseguir un look**, y cuando eliges un look o un enlace | Nada sobre ti: pedidos de la lista de la galería, sus imágenes de vista previa y el look que eliges. La lista solo se vuelve a pedir cuando cambió. |

> [!IMPORTANT]
> **Los juegos ocultos nunca se envían a ningún lado**, ni ningún juego de una carpeta o sistema oculto. Quedan fuera de todos los escrapeos y búsquedas de logros, **Buscar arte** y **Elegir de los resultados** no funcionan con ellos, y nunca aparecen como tu estado de Discord. La copia de seguridad en la nube de Android no se lleva nada de Tandem, porque sus archivos nombran tus juegos; solo una transferencia directa a tu propio dispositivo nuevo los copia.

Cada servicio tiene su propia política de privacidad, que se aplica a lo que le envías. [docs/PRIVACY.md](../../../PRIVACY.md) detalla cada dirección.

## Estado de Discord

Tandem puede mostrar lo que juegas como tu estado de Discord: “Jugando” y el título del juego, su portada y cuánto llevas jugando. Se borra cuando dejas de jugar. Está desactivado hasta que conectas tu cuenta en **Ajustes › Biblioteca y arte › Cuentas › Estado de Discord**: Discord (o tu navegador, si no tienes la app de Discord) te pide autorizar a Tandem, una sola vez. Tandem nunca te pide tu contraseña de Discord y nunca la ve.

- Los juegos ocultos, y los de carpetas o sistemas ocultos, nunca aparecen, y no se envía nada mientras el modo privado está activado (ni siquiera una búsqueda de portada).
- El botón **Estado de Discord** de los **Ajustes rápidos** (mantén <kbd>Start</kbd>) lo pausa y lo vuelve a activar sin desconectarte; al desactivarlo, tu estado se borra al instante.
- Tandem solo guarda el token que le da Discord, en su almacenamiento privado, fuera de los respaldos de Tandem y de Android. **Desconectar Discord** (la fila de abajo) borra tu estado, revoca el token con Discord y lo olvida. Quitar a Tandem de **Aplicaciones autorizadas** en los ajustes de Discord también funciona.
- El estado usa el Social SDK de Discord, que no es de código abierto. Las versiones de Tandem (y las actualizaciones que instala Tandem) lo incluyen, desactivado hasta que conectas; el repositorio del código fuente no lo trae, así que una compilación hecha desde el código sin él no tiene estado de Discord en absoluto y nunca contacta a Discord. Mira [Compilar desde el código fuente](building.md#discord-status).

## Bump

[Bump](plaza.md) intercambia una tarjetita con otros Tandem con los que te cruzas, por Bluetooth LE. Nunca se conecta a internet, y está desactivado hasta que lo activas en **Ajustes › Juego y sistema › Bump**.

- **Qué sale y hacia quién**: tu tarjeta, solo hacia los Tandem al alcance del Bluetooth, y solo mientras Bump está activado y en marcha: tu personaje, el nombre que le pusiste, un saludo predefinido (nunca texto libre), el título de tu juego favorito si elegiste uno, el título que jugaste por última vez solo si decides compartirlo, con cuántos Tandem te has cruzado y la clave pública que firma la tarjeta. **Lo que ven los demás** (en la misma página) muestra exactamente eso, a partir de tu tarjeta actual. Los juegos ocultos nunca aparecen ahí.
- **Qué nunca sale**: tu ubicación, tus cuentas, nada de lo que escribiste, tu biblioteca, tu tiempo de juego, tus archivos, y absolutamente nada por internet. Tandem no pide el permiso de ubicación; el permiso **Dispositivos cercanos** de Android está declarado “nunca para ubicación”.
- **Lo que va por el aire**: un anuncio con el servicio de Bump y un código aleatorio que cambia más o menos cada 15 minutos. Sin nombre, sin nombre de Bluetooth y sin número fijo, así que nadie que esté escuchando puede saber que es la misma consola de un cuarto de hora al siguiente. El intercambio en sí es una conexión Bluetooth corta; cada tarjeta se firma sobre un número aleatorio nuevo que manda el otro lado, así que no se puede falsificar ni grabar para reenviarla. No va cifrada: alguien escuchando cerca podría leer la tarjeta al pasar, que no es más de lo que ve en su Plaza cualquiera con quien te cruzas. Quien se conecta conoce tu clave de Bump y quien intercambia contigo recibe tu tarjeta, así que un aparato hecho para hablar Bump puede reconocer tu consola después de que cambie el código (también alguien a quien bloqueaste, con una clave nueva propia): el código que cambia solo impide rastrearte escuchando. Alguien con dos radios también podría retransmitir un intercambio entre dos Tandem que no están cerca.
- **Cuándo funciona**: solo mientras Tandem está al frente, a menos que actives **Bump al jugar**, que lo mantiene en marcha durante los juegos con una notificación. El modo privado lo pausa y cierra la Plaza.
- **La gente que conociste** se queda en tu consola (`plaza.json`). **Ocultar**, **Bloquear** (por clave: sus tarjetas se rechazan y nunca se responden) y **Vaciar la Plaza** están en la Plaza y en la página de ajustes.

## Juegos, carpetas y sistemas ocultos

Hay un solo lugar con todo lo que ocultaste, para que nada se pierda. <kbd>Start</kbd> › **Ocultos** muestra juegos, carpetas, sistemas y carpetas del inicio:

- <kbd>A</kbd> vuelve a mostrar uno.
- <kbd>Y</kbd> muestra solo ese hasta la próxima vez que se guarden los juegos ocultos.
- La fila de arriba los muestra o los guarda todos.

La fila de Start solo aparece cuando hay algo oculto. En modo privado, solo aparece mientras tu PIN tiene los juegos ocultos a la vista, así que nada en el menú Start da a entender que haya algo oculto. Mostrar algo no cambia lo que se envía: sigue quedando fuera del escrapeo y de los logros.

Ocultar no pregunta nada: el mensaje dice que se ocultó, y <kbd>Select</kbd> (o tocar el mensaje) lo deshace durante 6 segundos. Después, <kbd>Start</kbd> › **Ocultos** lo trae de vuelta.

## Modo privado

Sin el modo privado, cualquiera que tenga tu consola en las manos puede activar **Mostrar juegos ocultos**. El modo privado pone los juegos ocultos detrás de un PIN y mantiene a Tandem sin conexión. Actívalo en **Ajustes › Juego y sistema › Privacidad y ocultos › Modo privado**, o presiona <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd> en cualquier parte de Tandem.

- **El PIN.** La primera vez, Tandem te pide elegir un PIN de 4 a 6 dígitos, dos veces. Escríbelo con la cruceta y <kbd>A</kbd> en el teclado numérico, o tocando las teclas; <kbd>X</kbd> borra, <kbd>Start</kbd> es OK, <kbd>B</kbd> cancela. **Ajustes › Juego y sistema › Privacidad y ocultos › PIN del modo privado** lo cambia, después de pedirte el actual.
- **Mostrar los juegos ocultos** requiere el PIN: <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd>, **Ajustes › Juego y sistema › Privacidad y ocultos › Mostrar juegos ocultos** o un menú Vista, o la fila de arriba de <kbd>Start</kbd> › **Ocultos**. Guardarlos nunca pide nada: <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd> otra vez, **Guardar ocultos** o el salvapantallas, que los guarda solo.
- **Desactivar el modo privado** también requiere el PIN.
- **El atajo rápido.** Con el modo privado desactivado, <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd> lo activa al instante (y te pide elegir un PIN primero solo si todavía no hay uno), y los juegos ocultos que estuvieran a la vista desaparecen.
- **Intentos fallidos.** Después de tres PIN incorrectos seguidos, cada nuevo intento tiene que esperar: 30 segundos, luego 1 minuto, 2, 4 y así, hasta 30 minutos. La cuenta sobrevive a un reinicio.
- **¿Olvidaste tu PIN?** Presiona <kbd>Y</kbd> (o toca **Olvidé**) en el teclado del PIN y empieza la espera. Todo lo oculto sigue oculto. Después de 24 horas, el teclado del PIN te deja elegir uno nuevo, y antes se guarda todo lo que estuviera a la vista. Si ingresas el PIN correcto antes, la espera se cancela. Nada se salta un PIN olvidado más rápido, y esa es la idea: alguien que tenga tu consola un rato no puede usar Olvidé para ver tus juegos ocultos.
- **Modo privado de antes de los PIN.** Si el modo privado ya estaba activado cuando actualizaste Tandem (o lo activó un respaldo restaurado), todavía no hay PIN: la primera vez que algo lo pida, eliges uno.

> [!WARNING]
> El PIN mantiene los juegos ocultos fuera de Tandem. No es cifrado: los archivos de los juegos siguen en tus carpetas de juegos, donde un administrador de archivos o un emulador todavía los puede ver.

<details>
<summary>Cómo se guarda el PIN</summary>

El PIN en sí nunca se guarda, solo un hash con sal (PBKDF2), en `private-pin.json`, en el almacenamiento de Tandem que no se respalda. Nunca está en los respaldos de Tandem, ni en los de Android, ni en las transferencias entre dispositivos, así que restaurar un respaldo nunca trae de vuelta un PIN viejo. Borrar el almacenamiento de Tandem o desinstalarlo también elimina el PIN.

</details>

### Sin conexión

Mientras el modo privado está activado, Tandem no envía nada a internet:

- Nada de escrapeo, **Buscar arte**, **Elegir de los resultados**, pruebas de fuentes ni descarga de la base de datos de LaunchBox; te avisan que el modo privado mantiene a Tandem sin conexión. Un escrapeo en curso se detiene cuando se activa el modo privado.
- Nada de RetroAchievements: ni progreso, ni perfil, ni listas de juegos, ni pistas, ni inicio de sesión; la lista de un juego muestra lo que se guardó antes.
- Nada de logros de Steam: ni búsquedas ni inicio de sesión; lo que se descargó antes se sigue viendo.
- Nada de estado de Discord, ni búsquedas de portada para él.
- Nada de galería de looks ni descargas de looks; un archivo `.tandem` que elijas se sigue importando.
- Nada de imágenes de la web: solo se ven las que ya están en la caché de imágenes de Tandem.
- Nada de Bump: se pausa (no anuncia ni escucha nada) y la Plaza se queda cerrada.

No se guarda nada para enviarlo después. Desactivar el modo privado solo hace posible otra vez la próxima búsqueda que inicies.

**Ajustes › Juego y sistema › Privacidad y ocultos › Sin conexión para juegos ocultos** (desactivado por defecto, requiere [Shizuku](resume.md)) va más allá. Cuando un juego oculto empieza en modo privado (o sea, después de que tu PIN lo sacó a la vista), Tandem primero activa el modo avión de Android, y también apaga el Wi-Fi si Android lo deja encendido en modo avión. Así el emulador mismo, y cualquier otra app, se quedan sin conexión mientras corre el juego: sus propios logros, el juego en red, las búsquedas de actualizaciones o la presencia enriquecida.

<details>
<summary>Cómo Tandem se desconecta y vuelve</summary>

- Cuando termina la sesión del juego, Tandem deja el modo avión y el Wi-Fi como estaban: cuando vuelves a Tandem, cuando el juego se cierra o se cuelga (Tandem revisa cada pocos segundos mientras su pantalla de abajo muestra el juego), o cuando Tandem vuelve a arrancar después de haberse cerrado sin ningún juego abierto.
- El modo avión que ya estaba activado se queda activado: Tandem solo apaga lo que él encendió.
- Tandem anota lo que cambió en cuanto lo cambia (`offline.json`, en el mismo almacenamiento que no se respalda), así que puede restaurarlo incluso después de un reinicio.
- Si Tandem no puede confirmar que la consola está sin conexión (Shizuku no está en marcha, o Android se niega), el juego no arranca. Pip dice “No se pudo pasar a sin conexión, juego no iniciado”, sin nombrar el juego, y ofrece **Iniciar de todos modos**.
- **Hasta cerrarlo** (la primera opción después de Desactivado) mantiene el modo avión cuando vuelves a Tandem con el juego oculto todavía abierto detrás, donde todavía podría sincronizar. Tandem revisa cada 20 segundos y vuelve a encender las conexiones cuando la app del emulador se cerró. Volver a guardar los juegos ocultos (<kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd>) las restaura al instante. Con **Mientras se juega**, volver a Tandem termina la sesión y la consola vuelve a conectarse; continuar el juego la desconecta otra vez.

</details>

Lo que no cubre: lo que un emulador haya guardado sin conexión y envíe cuando la consola vuelva a conectarse, ni los juegos o apps que se inicien fuera de Tandem. Para cualquier cosa que nunca deba conectarse, desactiva también las funciones de red del emulador (RetroAchievements, juego en red, partidas en la nube) en sus ajustes.

## Qué guarda Tandem

Todo lo que sabe Tandem vive en tu dispositivo. Aquí está cada cosa, dónde está y para qué:

| Qué | Dónde | Para qué |
| --- | --- | --- |
| Detalles de cada juego: título, descripción, géneros, año, valoración, favorito, oculto, emulador elegido, rutas del arte | `library.json` en el almacenamiento privado de Tandem | Para mostrar tu biblioteca |
| Historial de juego: veces jugado, tiempo de juego total, última partida, primera vez visto | `library.json` | Seguir jugando, Más jugados, ordenar |
| Esta semana: si se muestra, los juegos que dijiste que no son para ti, lo que mostró el tablero en las últimas ocho semanas, los cambios de esta semana y un número aleatorio creado una vez en la consola | `week.json` en el almacenamiento privado de Tandem | Para que el tablero sea el mismo toda la semana y no se repita. Las sugerencias y tus gustos se calculan en la consola cada vez; no se envía nada a ningún lado, y los juegos ocultos nunca participan. Está en los respaldos de Tandem con los datos de juego, nunca en un look compartido. Mira [Esta semana](library.md#this-week) |
| Ajustes | `settings.json` en el almacenamiento privado de Tandem | Para recordar tus elecciones |
| Bump: sus interruptores, tu tarjeta (Yo), la gente con la que te cruzaste (su última tarjeta, cuántas veces y cuándo te cruzaste con ellos, saludos) y las claves que bloqueaste | `plaza.json` en el almacenamiento privado de Tandem | Para la Plaza. Está en los respaldos de Tandem con los datos de juego, nunca en un look compartido, y nunca en el respaldo en la nube de Android (tiene tarjetas de otras personas). Mira [Bump](plaza.md) |
| Tu clave de Bump (una semilla de 32 bytes) | `pass-identity.bin` en el almacenamiento privado de Tandem que no se respalda, sellado con una clave que se queda en el almacén de claves de Android | Para firmar tu tarjeta. Nunca está en los respaldos de Tandem ni en los de Android ni en una transferencia: una consola nueva crea una clave nueva |
| Notas del diario y sesiones de juego | Almacenamiento privado de Tandem | El diario y la pantalla de estadísticas |
| Notas, con sus capturas y dibujos | `ROMs/notes/<notebook>/` como archivos Markdown normales, las imágenes en `<note>.assets/` | Para que sean tuyas: se leen en cualquier app y se quedan aunque desinstales. Nunca se envían a ningún lado; cualquier app con acceso al almacenamiento puede leerlas. El cuaderno de un juego oculto queda fuera de las listas de Tandem mientras los juegos ocultos están guardados. Mira [Notas](notes.md) |
| Claves e inicios de sesión de escrapeo (ScreenScraper, IGDB, SteamGridDB), tu clave de RetroAchievements, y tu clave de la Steam Web API y tu cuenta | `scraping.json`, `achievements.json` y `steam.json` en el almacenamiento privado de Tandem | Para hablar con los servicios que configuraste. Quedan fuera de los respaldos de Tandem a menos que los incluyas, y nunca van en el respaldo en la nube de Android |
| Tu progreso de RetroAchievements en cada juego que abriste o resaltaste, tal como se descargó la última vez | `ra/progress-<game id>.json` en el almacenamiento privado de Tandem (junto a `ra/console-<id>.json`, la lista pública de juegos de cada sistema) | Para mostrar la lista de un juego al instante, y sin conexión. No está en ningún respaldo. **Cerrar sesión** los borra; las pistas de los jugadores solo se guardan en memoria hasta que Tandem se cierra |
| Los logros de tus juegos de Steam, tal como se descargaron la última vez | `steam/<app id>.json` en el almacenamiento privado de Tandem | Para mostrarlos al instante y saber qué hay de nuevo después de una sesión. No está en ningún respaldo; se vuelve a descargar en el dispositivo. **Cerrar sesión** en Steam los borra |
| Tu token de Discord, si conectaste Discord | `discord.json` en el almacenamiento privado de Tandem que no se respalda | Para mostrar tu estado. Nunca está en los respaldos de Tandem ni en los de Android; **Desconectar Discord** lo borra |
| Un hash con sal del PIN del modo privado, y la cuenta de intentos fallidos | `private-pin.json` en el almacenamiento privado de Tandem que no se respalda | Para comprobar el PIN. Nunca está en los respaldos de Tandem ni en los de Android |
| Lo que Tandem apagó para desconectarse por un juego oculto | `offline.json` en el almacenamiento privado de Tandem que no se respalda, solo mientras está sin conexión | Para volver a dejar el modo avión y el Wi-Fi como estaban, incluso después de un reinicio |
| Arte, logos y videos descargados | `ROMs/downloaded_media/<system>/…` | Para que sean tuyos, con la estructura que leen otros frontends. **Borrar medios descargados** elimina solo lo que descargó Tandem |
| El arte de sistemas que descargaste (fotos de consolas, logos, fondos) y quién hizo cada cosa | `ROMs/tandem/art/systems/<system>/`, con `credits.json`; los íconos e imágenes destacadas hechos a partir de él, en la caché de Tandem | Para vestir tus sistemas. Nunca va en un look compartido; **Borrar medios descargados** lo elimina. Mira [Arte de sistemas](scraping.md#system-art) |
| Partidas de Switch reemplazadas por la sincronización | `ROMs/tandem/save-sync/backups/<title ID>/<app>/` | Para poder recuperar una partida que se sobrescribió. Se guardan las 20 más recientes por juego y app. Mira [Juegos de Switch](switch.md#backups) |
| Manuales y guías de juegos, y la página en que quedó cada uno | `ROMs/manuals/<system>/` (tus archivos, y copias de los que elijas en la pantalla de edición de un juego); `manual-pages.json` en el almacenamiento privado de Tandem | Para leerlos en cualquiera de las dos pantallas. Nunca se envían a ningún lado, y Tandem nunca los borra. Mira [Manuales y guías](library.md#manuals-and-guides) |
| Looks que guardas y looks que consigues | `ROMs/tandem/looks/` (archivos que guardas con **Compartir mi look**); `ROMs/tandem/themes/<name>/` (cada look que usas, como paquete de tema); el nombre, el autor y la descripción que escribiste, en las preferencias de la app de Android; la lista y las vistas previas de la galería, en la caché de Tandem | Para compartir y usar looks. Un archivo de look solo tiene ajustes de aspecto e imágenes, nunca nada sobre tus juegos o tus cuentas |
| Reportes de error que creas | El almacenamiento privado de Tandem (`files/reports/`, los tres últimos) | Solo cuando eliges **Enviar un reporte de error**. Primero se censuran (claves, inicios de sesión, contraseñas, correos y direcciones IP, nombres de juegos, tus nombres de carpetas y archivos); ninguna otra app puede leerlos y no van a ningún lado a menos que compartas uno. Desinstalar Tandem los borra. Mira [Reportar un error](faq.md#reporting-a-bug) |
| Listas de reproducción para juegos de varios discos | Archivos `.m3u` junto a los discos, cada uno empieza con `# Made by Tandem` | Solo cuando eliges **Crear listas (.m3u)**. Mira [Juegos de varios discos](library.md#multi-disc-games) |
| La carpeta `ROMs`, si la elegiste | Preferencias de la app de Android | Para compartir los archivos de los juegos con los emuladores |
| El último juego iniciado en cada emulador, y cuándo empezó la sesión actual | Preferencias de la app de Android | Continuar y tiempo de juego |

<details>
<summary>Respaldos, y lo que puede incluir el respaldo propio de Android</summary>

Los archivos JSON son texto plano. **Ajustes › Juego y sistema › Tus datos › Respaldar** los copia a una carpeta con fecha en `ROMs/tandem/backup/`, donde los puedes leer; las claves e inicios de sesión solo van también si activas **Claves de cuentas e inicios de sesión**. Tandem también hace respaldos automáticos ahí antes de una restauración, una importación de Cocoon o un restablecimiento del aspecto, y guarda los últimos cinco. Un respaldo incluye los juegos y carpetas ocultos tal como están en Tandem, y otras apps con acceso al almacenamiento pueden leer esa carpeta. Desinstalar Tandem borra su almacenamiento privado, pero no esos respaldos ni tu arte descargado. Mira [Respaldar y restaurar](library.md#back-up-and-restore).

El respaldo propio de Android puede incluir el almacenamiento privado de Tandem si lo tienes activado, igual que con cualquier app, salvo los archivos con claves e inicios de sesión y la base de datos de LaunchBox. Ese respaldo va a donde lo manden los ajustes de respaldo de tu dispositivo.

</details>

## Permisos

Cada permiso que pide Tandem, y para qué sirve cada uno. Los opcionales quedan desactivados hasta que los permites.

| Permiso | Para qué |
| --- | --- |
| Acceso a todos los archivos | Leer la carpeta `ROMs` y su arte. Tandem solo escribe en `ROMs/tandem/` (respaldos, paquetes de tema importados, exportaciones de estadísticas de juego, respaldos de la sincronización de partidas de Switch, arte de sistemas que descargas), `ROMs/downloaded_media/` (arte que escrapeas), `ROMs/screenshots/` y `ROMs/clips/` (los botones Captura y Clip del compañero) y `ROMs/notes/` (tus notas). |
| Internet | Escrapear, RetroAchievements, logros de Steam, el estado de Discord y la galería de looks, solo cuando los inicias o los conectas, y la búsqueda diaria de actualizaciones (ver arriba). |
| Instalar y desinstalar apps | Instalar un Tandem nuevo cuando presionas **Actualizar**; abrir la pantalla de desinstalación de Android para **Desinstalar app…** en un juego de Android. |
| Acceso a No interrumpir | **Modo inmersión**: No interrumpir mientras se juega. |
| Control del compañero de Eden Duo | Mostrar la segunda pantalla propia de un juego de Switch a través de Eden Duo (**Pantalla del juego**). |
| Estado de la red | Avisarte antes de una descarga grande con datos móviles. |
| Estado del Wi-Fi, y Modificar la configuración del sistema (opcional) | El panel rápido (mantén <kbd>Start</kbd>): mostrar si el Wi-Fi está encendido y cambiar el brillo una vez que lo permites. |
| Acceso a las carpetas de juegos que elijas | Pasarles archivos de juegos sueltos a los emuladores que solo aceptan archivos compartidos. |
| Ver las apps instaladas | Encontrar tus emuladores y traer al frente uno que esté abierto. |
| Acceso a notificaciones (opcional, desactivado hasta que lo permites) | Mostrar tus notificaciones en el panel lateral (<kbd>R2</kbd> en el inicio), donde <kbd>A</kbd> abre una e <kbd>Y</kbd> la descarta. Solo se guardan en memoria, nunca se almacenan ni se envían; en modo privado solo se ven la app y la hora. Con Shizuku, Tandem puede activarlo por sí mismo cuando se lo pides. |
| Dispositivos cercanos: buscar, anunciarse y conectarse por Bluetooth (opcional, solo se pide cuando activas Bump o abres la lista de Bluetooth) | [Bump](plaza.md): encontrar otros Tandem cerca, dejarse encontrar con un código que cambia cada 15 minutos e intercambiar tarjetas. La lista de Bluetooth del panel rápido (mantén <kbd>A</kbd> sobre el botón): tus dispositivos vinculados, y los dispositivos cercanos en modo de vinculación mientras la lista está abierta. Una vez permitido, los indicadores de estado también muestran si un dispositivo vinculado está conectado (y su batería), a partir de los avisos de conexión de Android mientras Tandem está abierto; no se guarda nada. Declarado nunca para ubicación; Tandem no pide la ubicación en absoluto. Solo Android 12 y posteriores. |
| Mostrar sobre otras apps, y un servicio en primer plano de uso especial (opcional) | [Tandem Monitor](monitor.md): su ventana sobre la pantalla de abajo y, mientras el botón central (o un botón que elegiste) lo abre, una notificación discreta que lo mantiene listo. Con Shizuku, Tandem permite la ventana por sí mismo la primera vez que abres el monitor. Lee los números de la propia consola (tiempos de cuadro, frecuencias, temperaturas, consumo, memoria) y no guarda ninguno. |
| Servicio en primer plano de dispositivo conectado (opcional) | **Bump al jugar**: Bump sigue funcionando detrás de un juego, con su notificación. Solo mientras ese ajuste está activado. |
| Micrófono y captura de pantalla (opcional) | Los clips de 15 segundos del compañero: la pantalla y el sonido del juego, y tu voz a menos que **Voz en los clips** esté desactivado. Con Shizuku, Tandem se los concede a sí mismo para que un clip empiece sin preguntar. |
| Shizuku (opcional) | Comprobar si un emulador sigue abierto y cerrarlo antes de cambiar de juego, y las demás funciones de [Para qué se usa Shizuku](resume.md#what-shizuku-is-used-for). En modo privado, también activar el modo avión mientras se juega un juego oculto. Con root, también copiar partidas de Switch entre Eden Duo y Peanuts Native ([Juegos de Switch](switch.md#one-save-across-eden-duo-and-peanuts-native)). |
| Accesibilidad: “Tandem: botón Home del mando” (opcional, desactivado hasta que lo activas) | Hacer que el botón Home (guía) de un mando Bluetooth o USB funcione en otras apps. Solo filtra eventos de teclas: se queda con ese botón de los mandos externos y deja pasar todo lo demás. Si le das el botón central de la Thor a [Tandem Monitor](monitor.md#the-middle-button), también se queda con ese botón mientras el monitor responde; si [eliges un botón](monitor.md#opening-it-with-any-button) para abrir el monitor, solo se queda con las pulsaciones de ese botón que lo abren. Mientras el [compañero](monitor.md#the-middle-button) está abierto con el mando, le pasa los botones del mando al compañero en vez de al juego, hasta que el compañero se va. No puede leer la pantalla, no graba nada y no envía nada. Mira [Controles](controls.md#bluetooth-and-usb-controllers). |

**El portapapeles** no necesita permiso. Tandem solo lo lee cuando presionas **Pegar** (o <kbd>R1</kbd>) en el teclado en pantalla, y en la tarjeta de una fuente de arte a la que todavía le falta una clave o a la que vuelves desde **Conseguir una clave**, para ofrecerte una clave copiada. Nunca guarda, registra ni envía lo que leyó, y muestra como mucho los tres primeros caracteres de una clave. Android puede avisarlo con una nota breve.

## El sitio web

Este sitio web son páginas estáticas en GitHub Pages. No pone cookies, no usa analíticas y no carga nada de otros sitios; la tipografía se sirve desde aquí. GitHub, como alojamiento, ve los datos habituales de cada solicitud (como tu dirección IP), según se describe en la [declaración de privacidad de GitHub](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement).

## Preguntas

¿Algo aquí no está claro o está mal? Abre un [issue](https://github.com/ZahakJ/tandem/issues). Para cualquier cosa delicada, usa mejor un [reporte de seguridad privado](https://github.com/ZahakJ/tandem/security/advisories/new).
