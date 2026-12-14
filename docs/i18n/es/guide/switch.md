# Juegos de Switch: Eden Duo y Peanuts Native

Los juegos de Switch se pueden jugar en cuatro apps que Tandem conoce: **Eden Duo** (Eden con compañeros de juego en la segunda pantalla), **Eden** a secas, **Peanuts Native**, que recompila un juego tuyo para que corra sin emulador, y **Asterwake**, una app nativa de la misma familia. Esta página explica cómo elige Tandem entre ellas, cómo compilar un juego de forma nativa y cómo tener una sola partida guardada de un juego entre Eden Duo y Peanuts Native.

> [!TIP]
> Todo esto es opcional. Si solo tienes Eden instalado, los juegos de Switch simplemente inician en Eden.

## En qué app se juega cada juego de Switch

Tandem elige la app de cada juego por su cuenta; tú puedes cambiarla juego por juego.

| App | Cuándo la usa Tandem |
| --- | --- |
| [Eden Duo](https://github.com/igawa6/eden-duo) | El primer emulador de Switch: el predeterminado para todos los juegos de Switch mientras esté instalado |
| Eden | Cuando Eden Duo no está instalado, o cuando lo eliges para un juego |
| [Peanuts Native](https://github.com/igawa6/peanuts-native/releases) | De forma predeterminada, solo para los juegos que ha compilado ([más abajo](#peanuts-native)); puedes elegirlo para cualquier juego de Switch |
| Peanuts Native+ | Otra versión de Peanuts Native con más perfiles de juegos, instalada junto a la oficial con su propio paquete. Tandem la trata igual que a la oficial |
| [Asterwake](https://github.com/Link-248/asterwake/releases) | Cuando lo eliges para un juego, o cuando ninguna otra app puede jugarlo ([más abajo](#asterwake)) |

Para un juego, Tandem decide así:

1. **Lo juega el emulador que elegiste para él** (<kbd>Y</kbd> › **Editar juego** › **Juego** › **Emulador**; mira [Elegir un emulador](library.md#choosing-an-emulator)). Peanuts Native y Peanuts Native+ están en esa lista para todos los juegos de Switch; si es un juego que Tandem no sabe que Peanuts ya preparó, la fila dice **Primero necesita Prepare en Peanuts**, y al elegirla se abre Peanuts con el title ID del juego, si Tandem lo conoce. Asterwake también aparece; su fila dice **Inicia el juego en nativo o abre la app para prepararlo**.
2. Si no, **un juego que Peanuts Native ya compiló se juega ahí**. Si las dos apps de Peanuts lo compilaron, se juega en el Peanuts Native oficial, el que se mantiene al día; un juego que solo compiló Peanuts Native+ se juega ahí.
3. Si no, el emulador del sistema (Eden Duo, luego Eden; **Ajustes › Biblioteca y arte › Sistemas y emuladores** cambia el del sistema). Un juego que Peanuts no ha compilado nunca va ahí, a menos que tú lo elijas.

**Los juegos de Switch 2** (title ID que empieza con `04`, sacado de la biblioteca de Peanuts, de un paquete de Peanuts o de un `[04…]` en el nombre del archivo) dentro de la carpeta `switch` solo se juegan en Peanuts Native+ o en Asterwake. Su predeterminado es Peanuts Native+ mientras esté instalado; si no, Asterwake. La lista de emuladores lo indica.

**La carpeta `switch2`** es un sistema propio, aparte del de Switch. Sus juegos se juegan en [Banana Native](https://git.eden-emu.dev/moceure/BananaNative/releases), que abre el juego de inmediato si ya lo preparó y, si no, abre su propia pantalla para prepararlo. Asterwake y Peanuts Native+ aparecen a su lado mientras están instalados; Peanuts Native+ es el predeterminado para un juego que ya compiló. La carpeta acepta paquetes `.nup` y volcados desempaquetados (`switch2/Some Game/base/exefs/main`), no `.nsp` ni `.xci`.

**Las actualizaciones y los complementos no son juegos.** La actualización y los DLC de un juego de Switch son volcados aparte, casi siempre en la carpeta del juego. Tandem los deja fuera: un archivo cuyo nombre lleva una etiqueta de actualización o DLC (`[UPD]`, `[UPD1.41]`, `[DLC …]`) o un title ID que no es de un juego base (el de una actualización termina en `800`, el de un complemento en `1xxx`), y cualquier carpeta con nombre de actualizaciones o DLC (`updates/`, `dlcs/`). Un archivo cuyo nombre no dice ninguna de las dos cosas es un juego. La carpeta de un juego que se queda con un solo juego no se muestra como carpeta: el juego aparece directo, y una carpeta con varios juegos sigue siendo carpeta. Una carpeta que solo tiene actualizaciones o DLC no muestra nada, porque no hay juego que jugar.

**Juegos desempaquetados.** Un juego guardado como una carpeta de archivos en vez de un solo `.nsp` o `.xci` (`switch/Some Game/base/exefs/main`, con `updates/` junto a `base/`) aparece como un solo juego, con el nombre de su carpeta. Nada de lo que hay dentro aparece como juego ni como carpeta. Solo Peanuts Native y Asterwake los juegan: de forma predeterminada, la app de Peanuts que lo haya compilado.

**Juegos guardados solo como paquete de Peanuts.** Un juego que Peanuts Native guarda como su propio paquete `.nup` sin un volcado al lado (`switch/Some Game/Some Game.nup`, con su carpeta de compilación `<title ID>-work/` junto a él) aparece como un solo juego, con el nombre del paquete. Su carpeta de compilación nunca aparece como juego. Si el volcado también está en tu biblioteca, solo aparece el volcado. Estos solo se juegan en Peanuts, por title ID, o en Asterwake, por la ruta del paquete; un juego de Switch 2 (title ID que empieza con `04`) se juega en Peanuts Native+.

Para volver a la elección automática después de elegir un emulador, presiona <kbd>A</kbd> en **Emulador** y elige el que dice **Predeterminado**, el predeterminado del juego (Peanuts Native si es un juego compilado; si no, el primer emulador del sistema).

<details>
<summary>Nombres de paquete</summary>

| App | Paquete |
| --- | --- |
| Eden Duo | `io.github.zahakj.edenduo` o `dev.igawa6.edenduo` (el primero si están los dos) |
| Eden | `dev.eden.eden_emulator` |
| Peanuts Native | `dev.nxnative.android.peanuts` |
| Peanuts Native+ | `dev.nxnative.android.peanuts.plus` |
| Banana Native | `dev.bananative.android` |
| Asterwake | `dev.asterwake.android` |

</details>

## La pantalla del juego de Eden Duo

Algunos juegos de Switch tienen su propia segunda pantalla en la pantalla de abajo.

Con Eden Duo, un juego se abre como siempre en la pantalla de arriba, con Tandem abajo. Cuando Eden Duo tiene un compañero para esa versión exacta del juego, un botón **Pantalla del juego** en la pantalla de abajo pone ahí la segunda pantalla del propio juego (un mapa, un inventario). **Hide**, arriba a la derecha, le devuelve la pantalla a Tandem.

La primera vez, Tandem se da a sí mismo el permiso de control de Eden Duo a través de Shizuku. Mira [Mientras juegas](ayn-thor.md#while-you-play).

## Peanuts Native

Peanuts Native compila un juego de Switch a partir de tu propia copia, una sola vez, en la consola (de 5 a 40 minutos en la Thor), y desde ahí lo juega de forma nativa. Configúralo primero en su propia app; Tandem solo le pregunta qué tiene.

> [!IMPORTANT]
> **Necesita [Shizuku](resume.md).** Tandem lee la biblioteca de Peanuts e inicia compilaciones con el comando de control de Peanuts, que solo puede usar el shell. Sin Shizuku, Tandem no sabe nada de Peanuts y todos los juegos de Switch se juegan en Eden Duo o Eden como antes.

| Lo que ves | Dónde | Qué significa |
| --- | --- | --- |
| Insignia **⚡ Nativo** | En la pantalla de abajo junto al juego, y en el panel de Spotlight | Peanuts ya lo compiló: <kbd>A</kbd> lo juega de forma nativa |
| **Compilar versión nativa** | <kbd>Y</kbd> › **Editar juego** › **Juego** | Peanuts tiene un perfil para este juego y esta versión, y puede compilarlo. <kbd>A</kbd> inicia la compilación en la app de Peanuts más completa que pueda hacerla. Pip dice “Compilando … de forma nativa. Tarda de 5 a 40 minutos; mientras tanto puedes seguir jugando” |
| **Compilando de forma nativa** · `Importing · 31 %` | <kbd>Y</kbd> › **Editar juego** › **Juego**, mientras compila | El paso de la compilación y cuánto lleva. <kbd>A</kbd> le vuelve a preguntar a Peanuts |
| “Peanuts Native no puede compilar esta copia: …” | Un mensaje después de Compilar | Peanuts se negó, y dice por qué (casi siempre, una versión del juego para la que no tiene perfil) |

Si Peanuts no tiene perfil para un juego, no aparece ninguna fila. El progreso también se ve en la propia app de Peanuts.

![La pantalla de abajo con un juego de Switch que Peanuts Native ya compiló resaltado: su arte, su logo y la insignia ⚡ Nativo.](../../site/assets/screenshots/guide/peanuts-native-badge.webp "Un juego que Peanuts Native ya compiló")

**La pantalla de abajo.** Peanuts Native dibuja él mismo la segunda pantalla de un juego cuando trae un compañero para ese juego, así que Tandem le deja la pantalla de abajo (el estilo **Dejar al emulador**). Para un juego compilado sin compañero, la pantalla de abajo muestra el Arte del juego de Tandem, como con cualquier otro juego. <kbd>Y</kbd> › **Editar juego** › **Juego** › **Pantalla de abajo al jugar** lo cambia juego por juego.

<details>
<summary>Cómo se mantiene Tandem al día con Peanuts</summary>

Tandem le pregunta a Peanuts qué ha compilado cuando Tandem pasa al frente (como mucho cada 30 segundos), y al instante cuando presionas <kbd>A</kbd> en **Compilando de forma nativa**.

Un juego se empareja con la biblioteca de Peanuts por su archivo, por la carpeta a la que Peanuts lo importó (`switch/Some Game.nsp` se vuelve `switch/Some Game/Some Game.nup`), por su propia carpeta si es un juego desempaquetado, o por su nombre.

</details>

## Asterwake

[Asterwake](https://github.com/Link-248/asterwake) juega de forma nativa juegos de Switch 2 y cada vez más juegos de Switch. Es de la misma familia que Peanuts Native y lee los mismos paquetes `.nup`. Primero prepara el juego en Asterwake (**Add game** y luego **Prepare**), con el acceso a todos los archivos activado. Tandem no puede ver qué juegos preparó Asterwake, así que solo lo elige por su cuenta cuando ninguna otra app puede jugar el juego; para cualquier otro, elígelo en la lista de emuladores del juego.

- **Iniciar un juego.** Tandem le pasa a Asterwake la ruta del juego: el `.nup` que Peanuts hizo a partir de un volcado (`switch/Some Game/Some Game.nup`) si existe; si no, el propio archivo o carpeta del juego. Un juego que Asterwake ya preparó inicia de inmediato. Cualquier otro abre Asterwake con el juego, para agregarlo o prepararlo; después vuelve a iniciarlo desde Tandem.
- **No necesita Shizuku**, ni hay insignia **⚡ Nativo**: la insignia sale de la biblioteca de Peanuts.
- **La pantalla de abajo.** En la Thor, Asterwake llena él mismo la pantalla de abajo mientras juegas (estadísticas, la portada del juego, un compañero o negro: **Settings › Display › Lower screen** en Asterwake), así que Tandem se la deja (**Dejar al emulador**). En otras consolas, Asterwake no toca esa pantalla y Tandem muestra el arte del juego como siempre. <kbd>Y</kbd> › **Editar juego** › **Juego** › **Pantalla de abajo al jugar** lo cambia juego por juego.
- **Las partidas guardadas** se quedan en Asterwake: no siguen al juego a Eden Duo ni a Peanuts.

## Una sola partida entre Eden Duo y Peanuts Native

Juega en una app y sigue en la otra.

Un juego compilado por Peanuts Native tiene su propia partida guardada, aparte de la de Eden Duo. Tandem mantiene las dos sincronizadas: justo antes de que una app inicie un juego que la otra también tiene, copia la partida **más reciente** encima de la que se va a jugar. Juega una hora en Eden Duo, inicia el juego desde Tandem en Peanuts y sigues desde la partida de Eden Duo; vuelve a Eden Duo y sigues desde la nativa.

Las dos apps de Peanuts también tienen cada una su propia partida. Al iniciar un juego en una, primero se copia una partida más reciente desde la otra, así que mover un juego entre Peanuts Native y Peanuts Native+ nunca te hace perder avance.

Cuando copia, Pip dice **Continuado desde tu partida de Eden Duo** o **Continuado desde tu partida nativa**. Si las dos partidas son igual de recientes, no se copia nada y Pip no dice nada.

### Qué necesita

- **Eden Duo** (no Eden a secas) y la app de Peanuts que compiló el juego, las dos instaladas.
- **Shizuku, en una consola con root.** Sin root, Pip dice “No se pudo pasar la partida guardada: root no está disponible. Ambas partidas quedan como estaban”.
- **Que el juego se inicie desde Tandem.** Un juego iniciado desde el menú de Eden Duo o de Peanuts no se sincroniza; el siguiente inicio desde Tandem se pone al día.

> [!NOTE]
> Un juego que sigue abierto nunca se sincroniza (la partida en memoria es la que vale): ciérralo primero, o simplemente vuelve tal como está.

<details>
<summary>Por qué necesita root</summary>

Las dos partidas están en las carpetas privadas de otras apps, y una partida tiene que conservar su dueño y su etiqueta SELinux o el juego dice que está dañada, así que la copia corre como root (`su`) a través de Shizuku.

</details>

### Respaldos

Antes de sobrescribir una partida, Tandem la copia completa, y guarda los 20 respaldos más recientes por juego y por app. Tandem nunca restaura uno por su cuenta: para volver atrás, copia los archivos de un respaldo encima de la partida con un administrador de archivos con root, sin ninguna de las dos apps abierta.

<details>
<summary>Dónde están los respaldos</summary>

```text
ROMs/tandem/save-sync/backups/<title ID>/eden/<date-time>/       an Eden Duo save that was replaced
ROMs/tandem/save-sync/backups/<title ID>/peanuts/<date-time>/    a Peanuts save that was replaced
```

`<title ID>` es el title ID de Switch del juego, de 16 dígitos, y `<date-time>` se ve así: `20261116-213005`. Los respaldos más viejos que pasan de los 20 más recientes se borran.

</details>

### Animal Crossing: New Horizons

Animal Crossing guarda la cuenta del dueño de la isla dentro de su partida, y Eden Duo y Peanuts Native tienen cuentas distintas, así que una copia normal diría que el habitante “no está vinculado a ninguna cuenta de usuario”. Tandem mete la cuenta de la otra app en la copia sobre la marcha.

<details>
<summary>Cómo funciona el cambio de cuenta</summary>

Tandem descifra la partida, cambia la cuenta, corrige las sumas de verificación y la vuelve a cifrar. Solo lo hace con partidas de la versión 3.0.x cuyas sumas de verificación están bien y que tienen la cuenta exactamente una vez; si no, no copia nada, las dos partidas quedan como estaban y Pip dice por qué.

</details>

### Cuando algo sale mal

Una copia fallida nunca te deja con una partida rota.

Cada parte de la partida se prepara antes de escribir nada, así que una negativa no cambia nada. La partida que se va a reemplazar primero se copia a los [respaldos](#backups), y la nueva entra completa de un solo golpe: la partida es la vieja o la nueva, nunca mitad y mitad. Si una copia falla, Pip dice “No se pudo pasar la partida guardada: …” con el motivo, y las dos partidas quedan como estaban.
