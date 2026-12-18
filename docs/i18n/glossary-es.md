# Spanish glossary (Español)

The words Tandem uses in Spanish, chosen once and used everywhere. Read this before translating or reviewing any
`values-es/strings_*.xml`. When a choice changes, change it here first, then in every file.

Translated and maintained by **littlewild** ([@littlewild47](https://github.com/littlewild47)).

## Voice

- **Neutral Latin American Spanish**, readable from Mexico to Argentina and in Spain. The user is **tú**, everywhere,
  without exception: “Presiona Y”, “Tu biblioteca”, “Puedes…”. **Never voseo** (“presioná”, “podés”,
  “elegí”) and never **vosotros** (“pulsad”, “vuestra”).
- **Neutral words** where regions differ: *computadora* (not *ordenador*), *mando* (the controller), *audífonos*,
  *altavoz*, *pequeño* (not *chico*), *agregar* (not *añadir*), *video* (no accent), *ícono* (with accent), *celular*
  is avoided (*teléfono*).
- **A deliberate blend.** A few words are what Android and games say in Spain as much as in Latin America
  (*mando*, *Ajustes*); the rest is Latin American. That mix is on purpose: it is what a player sees on the
  device and on the box, so the neutral choice is the one they already know.
- **Register:** warm, plain and short, like a Nintendo menu in Latin America. Never corporate, never “usted”.
  Settings help text is conversational second person: “Elige…”, “Puedes…”.
- **Pip** says *yo*, talks to *tú*, short lines, the odd “¡…!”: “¡Hola, soy Pip!”.
  Playful, never childish, no regional slang.
- **Labels:** sentence case (“Editar cuadrícula”, never “Editar Cuadrícula”), infinitive for actions
  (“Ocultar este juego”, “Elegir arte”), as short as the English where they sit in chips, tiles, segmented
  options and button hints. Spanish runs 15–25 % longer: prefer the shorter natural word (“app” over
  “aplicación”, “info” in tight chips, “Desact.” only where nothing else fits).

## Typography

- Opening marks always: “¿…?” and “¡…!”.
- Quotation marks follow the English string: “…” where it has them, `"…"` where it has straight ones.
- The ellipsis is the one character `…`, glued to the word (“Nueva carpeta…”).
- The path arrow `›` and the dot `·` stay as in English, with a space each side.
- Numbers: “12 juegos”, “87%” (no space before %), “1,5 GB”. Android formats sizes itself.
- Plurals: `one` and `other` (`many` is allowed by the tests but not used). Spanish `one` is only 1, so
  “0 juegos” reads right in `other`.

## Never translated

Tandem, Pip, Shizuku, Cocoon, ES-DE, RetroAchievements, Steam, Discord, GitHub, LaunchBox, libretro, IGDB,
SteamGridDB, ScreenScraper, HowLongToBeat, Sunshine, Moonlight, Eden Duo, Peanuts Native, the emulators, game
titles, song titles and soundtrack names (Plaza, Lagoon, Terrace), Tandem Monitor, Bump, Spotlight, Deck, the
dock, look/looks, file paths and formats (ROMs/…, gamelist.xml, PNG, CSV), button letters (A, B, X, Y, L1, R1, L2,
R2, Start, Select, Home), Wi-Fi, Bluetooth, USB, PIN, root, hardcore. System names come from `platforms.json` and stay
as they are there.

## Android's own words (match the device)

| English | Spanish | Note |
| --- | --- | --- |
| Settings | Ajustes | Android ES |
| Quick settings | Ajustes rápidos | |
| Home app | App de inicio | Android ES |
| Battery saver | Ahorro de batería | Android ES |
| Notifications | Notificaciones | |
| Brightness / Volume / Muted | Brillo / Volumen / Silencio | |
| Screensaver | Salvapantallas | |
| Wallpaper | Fondo | |
| Back up / Restore | Respaldar / Restaurar | |
| Language / System default | Idioma / Predeterminado del sistema | |
| Auto-rotate | Rotación automática | |
| Refresh rate | Frecuencia de refresco | |
| Do Not Disturb | No interrumpir | Android ES |
| App / apps / All apps | App / apps / Todas las apps | Short, Google ES style |
| App info | Información de la app | |
| Uninstall | Desinstalar | |
| Permission / Allow | Permiso / Permitir | Allow Tandem (in Shizuku, Android): *dale permiso a Tandem*, *dame permiso* |
| Undo / Search | Deshacer / Buscar | |
| Back / Close / Cancel / Done / Choose / Clear | Atrás / Cerrar / Cancelar / Listo / Elegir / Borrar | |
| On / Off | Activado / Desactivado | |
| Storage / free | Almacenamiento / libre | “12 GB libres” |
| Internal storage / SD card | Almacenamiento interno / Tarjeta SD | |
| Download | Descargar | |
| Screenshot / Clip | Captura / Clip | |
| Recent apps / App drawer | Apps recientes / Cajón de apps | |

## Tandem's words

| English | Spanish | Why |
| --- | --- | --- |
| Home (Tandem's home) | Inicio | What Android ES says |
| Home layout | Diseño del inicio | |
| Layout / Layouts | Diseño / Diseños | |
| Library | Biblioteca | |
| System (a console or platform) | Sistema | What ES-DE and RetroArch say in Spanish |
| Game / Emulator | Juego / Emulador | |
| Android Games (the system of installed games) | Juegos Android | Tandem's own system, not from `platforms.json`; fr/ja/ar/zh translate it too |
| Handheld | Consola | “la consola” in Pip's text, “dispositivo” in technical help |
| Top screen / Bottom screen / Other screen | Pantalla de arriba / Pantalla de abajo / Otra pantalla | Tight labels: Arriba / Abajo |
| Two screens (page) | Dos pantallas | |
| Look & feel (page) | Aspecto | One word, fits the tile |
| Home & layout (page) | Inicio y diseño | |
| Sound & music (page) | Sonido y música | |
| Controls (page) | Controles | |
| Library & art (page) | Biblioteca y arte | |
| Play & system (page) | Juego y sistema | |
| For tinkerers | Para curiosos | |
| Your data | Tus datos | |
| Start panel / Side panel | Panel Start / Panel lateral | Named after its button |
| Theme / Theme pack | Tema / Paquete de tema | |
| Accent colour | Color de acento | |
| Highlight style | Estilo de resaltado | |
| Surface | Superficie | |
| Reduce motion / Motion | Reducir movimiento / Movimiento | |
| Tile | Ícono | What a launcher calls it in Spanish |
| Icon grid / System icons | Cuadrícula de íconos / Íconos de sistemas | |
| Pin / Unpin (home, dock) | Fijar / Dejar de fijar | |
| Folder / Smart folder | Carpeta / Carpeta inteligente | |
| Collection / Genre | Colección / Género | |
| Shelf / Shelves / Case | Estante / Estantes / Estuche | |
| Grid / List / Carousel | Cuadrícula / Lista / Carrusel | |
| Box art / cover | Portada | |
| Cover frame / Cover mosaic / Cover wall / Cover fan | Marco de portada / Mosaico de portadas / Muro de portadas / Abanico de portadas | |
| Hero (wide art) | Imagen destacada | Destacada in tiles, chips and kinds |
| Art / artwork / Moving art | Arte / Arte en movimiento | |
| Video snap | Video | |
| Physical box, front, spine | Caja física, frente, lomo | |
| Gameplay screenshot / Title screen | Captura de juego / Pantalla de título | |
| Scrape (verb) / a scrape | Escrapear / escrapeo | The word Spanish-speaking retro players use |
| Scrape library / Scrape this game | Escrapear biblioteca / Escrapear este juego | |
| Details / Edit details / Artwork & details | Detalles / Editar detalles / Arte y detalles | |
| Game folders / Rescan games | Carpetas de juegos / Volver a buscar juegos | |
| Resume (bring back a running game) | Continuar | The word on the card and its button |
| Continue playing / Now playing | Seguir jugando / Jugando ahora | |
| Running (a game still open) | Abierto | |
| Recently played | Jugados recientemente | |
| Game switcher / Switch games | Selector de juegos / Cambiar de juego | |
| Play (button hint) | Jugar | |
| Hidden games / Hide / Unhide | Juegos ocultos / Ocultar / Mostrar | |
| Tuck away (hidden games, private mode) | Esconder | Never *guardar*, which reads as saving |
| Private mode | Modo privado | |
| Favorites / Unfavorite | Favoritos / Quitar de favoritos | |
| Up next | A continuación | |
| Surprise me | Sorpréndeme | |
| Rebind buttons / Swap screens | Reasignar botones / Intercambiar pantallas | |
| Controller / Game controllers | Mando / Mandos | |
| Controller Home button | Botón Home del mando | |
| Chord / Hold (rebinding) | Combinación / Mantener | |
| Companion (bottom screen while playing) | Compañero | |
| Companion & captures (page) | Compañero y capturas | |
| Middle button (AYN Thor) | Botón central | |
| Companion app | App complementaria | |
| Achievement / Trophy | Logro / Trofeo | |
| Bronze / Silver / Gold / Platinum | Bronce / Plata / Oro / Platino | |
| Stats & trophies / Play stats / Play time | Estadísticas y trofeos / Estadísticas de juego / Tiempo de juego | |
| Status / No status | Estado / Sin estado | |
| Backlog / Playing / Finished / Completed / Shelved / Endless | Pendientes / Jugando / Terminados / Completados / Archivados / Sin fin | |
| Time to beat | Duración | HowLongToBeat |
| Performance mode | Modo de rendimiento | |
| Immersion mode | Modo inmersión | |
| Screen off | Pantalla apagada | |
| UI sounds / Music / My music / Soundtrack | Sonidos de interfaz / Música / Mi música / Banda sonora | |
| Pip's voice | Voz de Pip | |
| Notes / Journal / Gallery / Files | Notas / Diario / Galería / Archivos | |
| Needs Shizuku / Needs root | Requiere Shizuku / Requiere root | |
| Not set | Sin configurar | |
| Reset | Restablecer | |
| Keep | Conservar | |
| Calendar: Gregorian / Hijri / Chinese | Gregoriano / Hégira / Chino | |
| the Plaza / Me / greeting / wave back | La Plaza / Yo / Saludo / Devolver el saludo | |
| Bump into / bumped into (Bump) | Cruzarse con / te cruzaste con | Never *chocar*: “me choca” means “it annoys me” in Mexico |
| Duo (a Plaza character: a Top and a Bottom joined by a hinge) | Duo (el Duo) | Top → cabeza, Bottom → cuerpo, shell → casco, glow → brillo, crest → cresta, hinge → bisagra, belly screen → pantalla de la panza, the Dock → el muelle, finish → acabado, bezel → marco de la pantalla, decal → pegatina, charm → colgante, Bottom shape → forma del cuerpo |
| Tandem / Tandems (another handheld, counted) | Tandem / Tandems | The name takes a plural *s*, like *los iPhones* |
| Make yourself (Me) | Crea tu personaje | |
| Frame / frames / frame time | Frame / frames / tiempo de frame | What players say; never *cuadro* |
| Shader / Building shaders | Shader / Compilando shaders | |
| Handbook (the guide in the app) | Guía | Learn more: *Saber más* |
| Let Tandem choose / Tandem's pick / Your pick | Dejar que Tandem elija / Elección de Tandem / Tu elección | |

## Menu paths quoted elsewhere

Text that names a menu uses exactly the words of the menu items:

- Ajustes › Aspecto · Ajustes › Inicio y diseño · Ajustes › Dos pantallas · Ajustes › Sonido y música ·
  Ajustes › Controles · Ajustes › Biblioteca y arte · Ajustes › Juego y sistema
- Start › Estadísticas y trofeos · Y › Mover a carpeta · Y › Escrapear este juego · Inicio y diseño › Diseños
