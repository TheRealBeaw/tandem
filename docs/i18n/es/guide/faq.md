# Preguntas frecuentes y solución de problemas

Respuestas a las dudas más comunes, y qué revisar cuando algo no funciona. Si tu problema no está aquí, pregunta en [Discussions](https://github.com/ZahakJ/tandem/discussions) o abre un [issue](https://github.com/ZahakJ/tandem/issues/new/choose), y Pip le echará un ojo.

## Preguntas

### ¿Tandem trae juegos, archivos BIOS o emuladores?

No. Tandem muestra los juegos que ya tienes y los inicia en emuladores que instalas tú. Nunca descarga juegos ni archivos de sistema; lo único que busca es arte y detalles cuando escrapeas, y tu progreso de RetroAchievements si inicias sesión.

### ¿En qué dispositivos funciona?

En cualquier dispositivo con Android 11 o más reciente. Tandem está pensado para las dos pantallas de la AYN Thor y usa una segunda pantalla en cualquier dispositivo que la tenga. Con una sola pantalla todo funciona igual, sin el panel de detalles.

### ¿Es gratis? ¿Va a seguir siéndolo?

Sí. Tandem es software libre bajo la GNU GPL, versión 3 o posterior. No tiene anuncios, ni versión de pago, ni cuentas, y la licencia se asegura de que cualquier versión que publique otra persona también siga siendo abierta.

### ¿Puedo tener mis juegos en una tarjeta SD, o en mi propia carpeta?

Sí. Tus juegos no tienen que estar en `ROMs`: elige cualquier carpeta, en el dispositivo o en una tarjeta SD, en **Ajustes › Biblioteca y arte › Carpetas de juegos › Elige tu carpeta de juegos…**, y agrega todas las que quieras. Mira [Tu propia carpeta de juegos](library.md#your-own-games-folder).

### ¿Puedo usarlo como pantalla de inicio?

Sí. **Ajustes › Juego y sistema › Usar Tandem como app de inicio** le pide a Android que haga de Tandem tu app de inicio. Desde entonces, el botón <kbd>Home</kbd> te devuelve a Tandem (a la tarjeta Continuar si un juego sigue abierto), y tus apps de Android están en el cajón de apps y en el dock. Mira [Controles](controls.md#the-home-button).

### ¿Puedo seguir usando ES-DE o Cocoon?

Sí. Tandem no cambia sus archivos y lee las mismas carpetas y el mismo arte. Puedes pasar de uno a otro cuando quieras. Mira [Importar](importing.md) para traer sus datos.

### ¿Tandem es compatible con apps de Android y juegos de PC?

Sí. Tus juegos de Android instalados aparecen como su propio sistema, todas las demás apps están en el cajón de apps, y puedes fijar apps en el dock. Los juegos de PS Vita (Vita3K) y de Windows (GameNative, DroidDeck, Winlator) están en [`platforms.json`](platforms.md) como cualquier otro sistema; los juegos de PC son pequeños archivos de acceso directo, mira [Juegos de Windows y Steam](library.md#windows-and-steam-games), salvo los juegos instalados en DroidDeck o GameNative, que aparecen solos ([Juegos instalados en DroidDeck y GameNative](library.md#games-installed-in-droiddeck-and-gamenative)). Para jugar juegos transmitidos desde tu propia PC, mira [Streaming desde la PC de casa](streaming.md).

### Me salté las fuentes de arte en el primer inicio. ¿Cómo las configuro después para tener arte?

No pierdes nada por saltártelas; todo lo de la bienvenida está en Ajustes. El camino sin cuenta son los pasos 1, 2 y 8; los demás son extras opcionales.

1. **Ajustes › Biblioteca y arte › Configurar fuentes** (<kbd>Start</kbd> › **Ajustes**). La ventana **Configuración de arte y detalles** lista las fuentes en el orden en que se consultan, cada una con su estado.
2. **LaunchBox (sin cuenta):** <kbd>A</kbd> sobre **LaunchBox**, luego **Descargar (105 MB)** y **Descargar**. Espera a que diga “LaunchBox está listo”. Esta única descarga es todo lo que necesita el camino sin cuenta; las miniaturas de libretro también están siempre listas.
3. **SteamGridDB (opcional, clave gratis, ideal para PC y Switch):** <kbd>A</kbd> sobre **SteamGridDB**, luego **Conseguir una clave**: el navegador abre su página de API. Copia la clave, vuelve y presiona **Usar la clave copiada**.
4. **ScreenScraper (opcional):** necesita tu propio **ID y contraseña de desarrollador** (pide acceso a la API en el foro de screenscraper.fr), que se ingresan en su tarjeta; **Tu usuario** y **Tu contraseña** son opcionales y te dan tu propia cuota diaria, más grande.
5. **IGDB (opcional):** el **Client ID** y el **Client secret** de una aplicación gratis de Twitch (dev.twitch.tv/console/apps). **HowLongToBeat** no necesita clave, pero está desactivado hasta que presionas **Activar** en su tarjeta.
6. **iiDB (opcional):** necesita una cuenta de iiSU. <kbd>A</kbd> sobre **iiDB**, luego **Conseguir una clave**: inicia sesión en iiSU, copia la clave de iiDB de tu perfil y pégala en **Clave de API**. De ahí salen también los clips de **Ajustes › Sonido y música › Fragmentos de sonido**.
7. Cada clave se prueba en cuanto la guardas (**Probar** la vuelve a probar): ✓ quiere decir que funciona, ✗ dice por qué no.
8. Consigue el arte: **Ajustes › Biblioteca y arte › Escrapear biblioteca › Empezar a escrapear** para todo, o <kbd>Y</kbd> sobre un sistema › **Escrapear estos juegos**, o <kbd>Y</kbd> sobre un juego › **Editar juego** › **Buscar arte** para uno solo.

[Arte y escrapeo](scraping.md) tiene un ejemplo paso a paso y todas las opciones. Si un escrapeo no encuentra nada, mira [Un escrapeo no trae arte](#a-scrape-gets-no-art) más abajo.

### ¿Por qué Tandem no trae claves de ScreenScraper, SteamGridDB, IGDB o iiDB?

Esos servicios dan claves a una persona o a un proyecto, con condiciones que no permiten publicarlas, y cualquier cosa incluida en una app de código abierto la puede leer cualquiera. Una clave compartida también repartiría una sola cuota entre todos los usuarios, y terminarían revocándola. Por eso cada quien usa su propia clave. LaunchBox y las miniaturas de libretro no necesitan ninguna, y entre las dos cubren la mayoría de los sistemas.

### Vengo de Cocoon. ¿Pierdo mi arte?

No. Tandem lee el mismo arte de `ROMs/downloaded_media`, y el primer escaneo trae lo que apuntan los gamelists de tu respaldo de Cocoon más reciente: títulos, descripciones, favoritos, tiempo de juego y arte. **Ajustes › Juego y sistema › Tus datos › Importar mi configuración de Cocoon** también trae tu cuadrícula de inicio, tus carpetas y tu tema. Mira [Importar](importing.md). Para los juegos que no tenían arte en Cocoon, LaunchBox (arriba) es lo más parecido al escrapeador sin configuración de Cocoon.

### ¿Dónde está un ajuste?

<kbd>X</kbd> en Ajustes busca en todas las filas por nombre o por lo que hacen. [Todos los ajustes](settings.md) los lista todos, página por página, con sus valores predeterminados.

### ¿Necesito Shizuku?

No. Sin él, Tandem funciona completo como frontend; los juegos empiezan de cero cada vez. Shizuku agrega continuar, cerrar juegos, capturas desde la pantalla de abajo, el Deck, los perfiles de rendimiento, Peanuts Native y más: la lista completa está en [Para qué se usa Shizuku](resume.md#what-shizuku-is-used-for).

### ¿Cómo actualizo Tandem, o apago los avisos de actualización?

Si lo instalaste desde GitHub Releases, Tandem revisa una vez al día y te avisa cuando sale una versión nueva: un mensaje, una sola vez, y una fila **Ya salió Tandem 0.6.1** en el panel Start. Presiona <kbd>A</kbd> sobre ella y luego **Actualizar**; nada se instala antes de eso. <kbd>A</kbd> sobre **Ajustes › Juego y sistema › Actualizaciones › Actualizaciones** revisa al instante.

Para quitar la revisión diaria, su mensaje y la fila del panel Start, desactiva **Ajustes › Juego y sistema › Actualizaciones › Buscar automáticamente**. Después actualiza a mano cuando quieras: <kbd>A</kbd> sobre **Actualizaciones** y luego **Actualizar**, o descarga el APK desde la [página de versiones](https://github.com/ZahakJ/tandem/releases/latest). Mira [Actualizaciones de software](getting-started.md#software-updates).

### ¿En qué app se juega un juego de Switch?

En Eden Duo (o Eden), a menos que Peanuts Native lo haya compilado: entonces se juega de forma nativa, con la insignia **⚡ Nativo**. Con Eden Duo y Peanuts Native, la partida más reciente acompaña al juego de un lado al otro. Mira [Juegos de Switch](switch.md).

### ¿Tandem gasta batería mientras está en la pantalla de inicio?

Muy poca. Mientras lo usas, todo se mueve como debe. Diez segundos después de la última vez que presionas, mueves o tocas algo, el arte flotante, los brillos y Pip se calman, y al medio minuto Tandem se acomoda: todas las animaciones se quedan quietas donde están, los videos y los íconos animados se pausan, y solo cambia el reloj, una vez por minuto. Así de quieto, Tandem usa cerca del 1% de la CPU en la AYN Thor. La siguiente pulsación lo trae todo de vuelta al instante. Detrás de un juego, con la pantalla apagada o bajo el salvapantallas, Tandem no dibuja nada y su música se detiene. La gente de la Plaza sigue dando vueltas tres minutos antes de descansar también.

### ¿Tandem tiene relación con AYN?

No. Tandem es un proyecto independiente de la comunidad. No tiene relación con AYN ni con ningún proyecto de emuladores, y los nombres de productos pertenecen a sus dueños.

## Solución de problemas

### Tandem sigue mostrando la pantalla de configuración

Tienes que completar los dos pasos de configuración:

- **Acceso a todos los archivos** tiene que estar activado para Tandem en los ajustes de Android (**Ajustes › Aplicaciones › Acceso especial de apps › Acceso a todos los archivos** en la mayoría de los dispositivos).
- **Una carpeta de juegos** tiene que estar elegida en el selector de carpetas, con **Usar esta carpeta**: la carpeta donde están tus juegos, o `ROMs`. Elegir una carpeta dentro de `ROMs` no se acepta, porque `ROMs` siempre se lee; elige `ROMs` directamente.

### Falta un sistema o un juego

Revisa esto en orden; lo primero resuelve la mayoría de los casos.

- **¿Está la carpeta?** **Ajustes › Biblioteca y arte › Carpetas de juegos** lista todas las carpetas que lee Tandem; **Elige tu carpeta de juegos…** agrega una.
- **Revisa el nombre de la carpeta:** tiene que nombrar el sistema, por ejemplo `n3ds`, `3DS` o `Nintendo 3DS`. Los nombres que conoce Tandem están en [Sistemas y emuladores](platforms.md#what-comes-built-in). Los archivos que juega un solo sistema (`.3ds`, `.nsp`, `.gba`…) se encuentran en cualquier carpeta, pero las imágenes de disco y los archivos comprimidos (`.iso`, `.chd`, `.zip`…) necesitan una carpeta con el nombre de su sistema.
- **Revisa la extensión del archivo** contra la lista del sistema.
- **¿Está oculto el juego?** Activa **Ajustes › Juego y sistema › Privacidad y ocultos › Mostrar juegos ocultos**, o busca en <kbd>Start</kbd> › **Ocultos**.
- **¿Los juegos están en una tarjeta SD?** Agrega la carpeta de juegos de la tarjeta en **Ajustes › Biblioteca y arte › Carpetas de juegos**. Mira [Tu propia carpeta de juegos](library.md#your-own-games-folder).
- **¿Agregaste los archivos con Tandem abierto?** Deberían aparecer solos en unos segundos mientras Tandem está en pantalla (**Vigilar carpetas de juegos**); si no, **Ajustes › Biblioteca y arte › Volver a buscar juegos**.

<details>
<summary>¿Sigue sin aparecer? Las causas menos comunes</summary>

- ¿Más de tres carpetas de profundidad? Tandem se detiene tres niveles por debajo de la carpeta del sistema.
- ¿Archivos de juegos sueltos directamente en `ROMs`, o en una carpeta de `ROMs` que no tiene nombre de sistema? `ROMs` mantiene una carpeta por sistema: muévelos a la carpeta del sistema, o agrega su carpeta en **Carpetas de juegos**.
- ¿En una carpeta llamada algo como `Updates`, `DLC`, `Patches` o `Mods`? Esas nunca se toman por juegos (fuera de la carpeta del propio sistema).
- ¿Está desactivado el sistema entero? **Ajustes › Biblioteca y arte › Sistemas y emuladores** lo lista en **Desactivados**; <kbd>A</kbd> sobre él › **Mostrar en la biblioteca**.

</details>

### Presionar A no hace nada, o dice que el emulador no está instalado

- Asegúrate de que el emulador esté instalado, y ábrelo una vez por su cuenta para que termine su configuración inicial.
- Si usas otra versión del emulador (un fork, o una versión con otro nombre de paquete), la entrada incluida en Tandem no la va a encontrar. Actualiza el `component` en tu propio [`platforms.json`](platforms.md#using-your-own-platformsjson).

### El emulador se abre pero no carga el juego

- Los emuladores que reciben un archivo compartido necesitan que la carpeta del juego se haya elegido: durante la configuración, o en **Ajustes › Biblioteca y arte › Carpetas de juegos**. Los juegos en `ROMs` necesitan que se haya elegido `ROMs` mismo; volver a elegirlo ahí renueva el vínculo.
- En RetroArch, revisa que el núcleo indicado en `platforms.json` esté instalado (**RetroArch › Online Updater › Core Downloader**) y que exista la ruta de `CONFIGFILE`.
- Algunos emuladores necesitan su propia configuración antes de cargar cualquier juego: archivos de sistema para Azahar, las claves (keys) y el firmware para Eden, rutas de juegos para Cemu.

### Los juegos siempre empiezan desde el principio

Es lo normal sin [Shizuku](resume.md). Si ya configuraste Shizuku, mira [la solución de problemas de Continuar](resume.md#troubleshooting).

### No aparece el arte

- ¿Todavía no hay arte? Deja que Tandem lo busque, sin cuenta: **Ajustes › Biblioteca y arte › Configurar fuentes › LaunchBox › Descargar**, luego **Escrapear biblioteca**. Mira [Consigue arte](getting-started.md#get-artwork).
- El arte tiene que estar en `ROMs/downloaded_media/<system>/<kind>/`, con el mismo nombre que el archivo del juego. [Tu biblioteca](library.md#artwork) lista los nombres de las carpetas.
- Si el arte vino de una importación, las rutas del gamelist tienen que apuntar a archivos que existan en este dispositivo.

### Un escrapeo no trae arte

- **El modo privado está activado.** Mantiene a Tandem sin conexión: Pip dice “El modo privado mantiene a Tandem sin conexión: sin escrapeo ni búsqueda de arte”. Desactívalo (**Ajustes › Juego y sistema › Privacidad y ocultos › Modo privado**, con tu PIN), escrapea y vuelve a activarlo.
- **Ninguna fuente puede responder.** Una fuente sin su clave se salta, y libretro no tiene nada para juegos de Switch, Wii U o PC. Descarga el índice de LaunchBox (**Configurar fuentes › LaunchBox › Descargar**) o agrega una clave de SteamGridDB.
- **El índice de LaunchBox no está descargado,** o lo saltaste con **Omitir LaunchBox**: el escrapeo avisa “LaunchBox necesita su base de datos”. Descárgalo y vuelve a escrapear. Un sistema que agregaste después necesita **Descargar de nuevo**.
- **Se acabó la cuota de ScreenScraper** del día: el escrapeo lo dice y sigue con las otras fuentes.
- **No faltaba nada.** En los modos de lo que falta, los juegos que ya tienen lo que elegiste se saltan. Usa **Rehacer todo**, o <kbd>Y</kbd> › **Editar juego** › **Buscar arte**.
- **El juego está oculto.** Los juegos ocultos nunca se envían a ningún lado.
- **Ninguna fuente conocía el juego.** **Sin encontrar**, al terminar el escrapeo, los lista; corrige el nombre en <kbd>Y</kbd> › **Editar juego** › **Detalles**, o usa una imagen tuya: <kbd>Y</kbd> › **Editar juego** › <kbd>A</kbd> sobre el ícono de la portada › **Elegir una imagen**.

La lista completa de mensajes está en [Cuando un escrapeo no encuentra nada](scraping.md#when-a-scrape-finds-nothing).

### La partida de Switch no pasó entre Eden Duo y Peanuts Native

La sincronización de partidas necesita todo esto:

- Eden Duo (no Eden a secas),
- el juego compilado en Peanuts Native,
- Shizuku corriendo en una consola con root,
- y el juego iniciado desde Tandem cuando no está abierto ya.

Cuando la copia, Pip dice “Continuado desde tu partida …”; cuando no puede, dice por qué, y las dos partidas quedan como estaban. Las partidas reemplazadas se guardan en `ROMs/tandem/save-sync/backups/`. Mira [Juegos de Switch](switch.md#one-save-across-eden-duo-and-peanuts-native).

### No aparece Compilar versión nativa en un juego de Switch

Solo aparece cuando Peanuts Native está instalado, Shizuku está en marcha con Tandem permitido, y Peanuts tiene un perfil para ese juego y esa versión. Un juego que ya compiló muestra en cambio la insignia **⚡ Nativo**. Mira [Juegos de Switch](switch.md#peanuts-native).

### La pantalla de abajo está en blanco o muestra otra cosa

Sal de Tandem con <kbd>Home</kbd> y vuelve; se queda con la segunda pantalla cada vez que pasa al frente. En la Thor, asegúrate de que la pantalla de abajo esté encendida. Mira [La pantalla de abajo](ayn-thor.md#the-bottom-screen).

### Un juego se cerró solo mientras jugabas

Los juegos pesados (sobre todo los de Switch) pueden dejar a Android corto de memoria, y entonces cierra apps en segundo plano, Tandem entre ellas, y las vuelve a iniciar. Antes de la 0.13, Tandem podía volver en la pantalla de arriba y mandar el juego detrás, y entonces Android cerraba también el juego. Ahora Tandem deja el juego al frente cuando se reinicia. Un emulador también puede evitar que Tandem se cierre del todo conectándose a su servicio **GameKeepAlive** mientras corre un juego (Peanuts Native+ lo hace; si desarrollas, mira [ARCHITECTURE.md](../../../ARCHITECTURE.md)). Si un juego igual se cierra, libera memoria primero: **Sistema › Memoria** muestra qué más está corriendo.

### Mi tiempo de juego se ve mal

Las sesiones de menos de diez segundos no cuentan (aunque el juego sí pasa a ser el último que jugaste), y una sesión cuenta como máximo seis horas. El tiempo de juego solo se registra para los juegos iniciados desde Tandem. Para que el historial de un juego empiece de cero, <kbd>Y</kbd> › **Editar juego** › **Restablecer y borrar** › **Borrar historial de juego**.

### Reportar un error

Justo después de que pase el problema, elige **Ajustes › Juego y sistema › Actualizaciones › Enviar un reporte de error**. Tandem crea un zip con su versión, tu dispositivo y tu versión de Android, los ajustes que importan y su propio registro, sin claves de cuentas, contraseñas, correos ni direcciones IP, nombres de juegos, ni los nombres de tus carpetas y archivos. Se queda en el almacenamiento privado de Tandem, donde ninguna otra app puede leerlo, y no se envía nada: compártelo desde la ventana emergente.

Luego abre un [reporte de error](https://github.com/ZahakJ/tandem/issues/new?template=bug_report.yml), adjunta el zip y di qué emulador estaba involucrado y los pasos que llevan al problema. (Con una computadora, `adb logcat -s Tandem` mientras pasa también sirve.)
