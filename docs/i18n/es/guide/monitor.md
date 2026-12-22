# Tandem Monitor

**Tandem Monitor** te dice cómo corre de verdad un juego: los frames que llegaron a la pantalla, qué tan parejos son
y qué lo está frenando. Aparece en la pantalla de abajo mientras juegas, es lo que abre el botón central de la Thor (o
[el botón que tú elijas](#opening-it-with-any-button)), con los interruptores de la propia consola al lado, y también
vive en **Sistema › Monitor**.

![Tandem Monitor en la pantalla de abajo mientras corre Pokémon Emerald: su portada y su título con los chips En vivo y Fresco y Pip en la esquina; 59 de 60 fps en pantalla; los chips Frecuencia de refresco 60 Hz, Rendimiento Estándar y Ventilador Inteligente; Fluido y A ritmo sobre un gráfico parejo de tiempos de frame; ocho tarjetas de tiempo de frame, 1% bajo, GPU, CPU, temperatura, energía, memoria libre y esta sesión; y Compañero, Ambas pantallas y Controles abajo.](../../site/assets/screenshots/guide/monitor-bottom.webp "Tandem Monitor en la pantalla de abajo")

## Números honestos

El contador de un emulador puede contar los frames que entregó, o contar dos veces un frame repetido. Tandem Monitor
no le pregunta al juego cómo le va: lee lo que de verdad mostró la pantalla de Android.

- **FPS en pantalla** es la cantidad de frames que llegaron a la pantalla cada segundo, según SurfaceFlinger, el
  registro de pantalla del propio Android. Es la misma cifra diga lo que diga el juego o el emulador.
- **FPS del juego** es la cantidad de frames *nuevos* que hizo el juego. Solo el juego sabe si dos frames en
  pantalla eran la misma imagen, así que solo aparece cuando el juego se lo dice a Tandem: las versiones de
  [Peanuts Native](switch.md#peanuts-native) lo hacen. Si se ven los dos, unos fps en pantalla más altos que los del
  juego significan que algunos frames se mostraron dos veces.
- **Frames repetidos**: un emulador que presenta cada imagen dos veces (Bachata corriendo un juego de 30 fps a 60,
  por ejemplo) muestra el doble de su ritmo real en la cuenta de la pantalla. Mientras el Monitor está abierto en un
  juego así, Tandem cuenta cada cuánto cambia de verdad la imagen (una captura diminuta de la pantalla tan seguido como
  se refresca, con Shizuku o root) y la muestra como fps del juego cuando queda claramente por debajo de lo presentado.
  Una pantalla quieta muestra la cuenta de la pantalla.

![El monitor en árabe con un juego inventado de Peanuts Native, de derecha a izquierda: los frames propios del juego, 26 de 30 por segundo, marcado Atrasado, con los mismos chips, gráfico y tarjetas.](../../site/assets/screenshots/guide/monitor-peanuts-ar.webp "FPS del juego desde Peanuts Native, en árabe (una ilustración)")
- **Generación de frames** (Peanuts+): los frames que se inventa entre los del juego nunca cuentan como reales. El
  número grande sigue siendo los frames reales del juego, con un chip **FG** al lado; los inventados van aparte
  (**+28 generados**, **56 mostrados con generación de frames**), y el objetivo, el 1% bajo, “A ritmo” y el
  veredicto juzgan solo los frames reales.
- **de 60**, después del número grande, es el ritmo al que apunta el juego: su compás, no lo rápido que va ahora mismo.
  Un juego hecho para 60 que cae a 25 dice **25 de 60**, atrasado, nunca “25 de 30”. Mira [El objetivo](#the-target).
- **1% bajo** es el ritmo del 1% de frames más lentos en los últimos 20 segundos; **Peor** es el tiempo de frame más
  lento (percentil 99). Esos son los tirones que sientes.

### Tiempos de frame y ritmo

El gráfico muestra los últimos tres segundos, una barra por frame, tan ancha como lo que duró el frame y tan alta
como su tiempo. Se desliza suave en tiempo real, una fracción de segundo detrás del juego (cerca de un cuarto de
segundo con Peanuts Native, menos de un segundo con otras apps), y solo se queda quieto, atenuado, cuando el juego deja
de hacer frames. Con Peanuts Native las barras son los frames del propio juego; con otras apps, los frames que
mostró la pantalla. El panel de la pantalla de abajo y **Sistema › Monitor** dibujan el mismo gráfico. La línea
punteada es el compás del juego. Las **barras color durazno** se quedaron en pantalla un número de refrescos distinto
al resto (con Peanuts Native: tardaron más de un 15% sobre el objetivo): eso es el temblor, esa sensación dispareja
que el promedio de un contador esconde. El **Temblor** es cuánto se desvían los tiempos de frame (en ms), con la
proporción de frames fuera de ritmo. La tarjeta **Ritmo** cuenta los frames retenidos (mostrados más tiempo que el
compás) y los tirones (más del doble del tiempo normal).

### El objetivo

El objetivo sale del juego, no de los fps del momento:

1. **Dicho claramente.** Cuando el emulador informa el límite del juego o su intervalo de presentación (los campos
   `cap_fps` o `interval` del `frames.json` de Peanuts+: intervalo 1 es 60, 2 es 30), ese es el objetivo, de
   inmediato.
2. **Si no, se mantiene: sube fácil pero baja difícil.** Empieza en el ritmo de la pantalla, hasta 60 (a lo que
   apuntan los juegos de Switch y la mayoría de los de Android). Un juego que va más rápido que su objetivo durante 2
   segundos demuestra uno más alto: 52 fps quiere decir que apunta a 60. El objetivo solo baja ante un **bloqueo**:
   frames reales asentados en un ritmo más bajo, a menos de un 5% de él en promedio, con el 90% de los tiempos de
   frame a menos de un 10% de su compás, sin cortes. Un juego que nunca fue más rápido (Fire Emblem a 30) se bloquea
   en 3 segundos; uno que sí (un juego de 60 fps, o Mario Kart World pasando a su modo de 30 fps) necesita 20 segundos
   así. Un juego en apuros va dando tumbos (25 fps en una pantalla de 60 Hz son frames de dos y de tres refrescos),
   así que nunca se bloquea y se queda en “de 60”.
3. **La generación de frames** no lo cambia: el objetivo es a lo que apuntan los frames *reales*, juzgado con los
   tiempos de frame del propio juego; los inventados van aparte.

Otro juego, o 20 segundos sin frames (el siguiente juego cargando en el mismo emulador), lo hace empezar de nuevo.

### El veredicto

Una línea bajo el número dice qué está frenando al juego, revisado en este orden:

| Veredicto | Qué significa |
| --- | --- |
| **Limitación térmica** | Android dice que la consola está caliente, o las frecuencias máximas de la GPU se recortaron por calor. Enfriarla (ventilador en Deportivo) ayuda más que cualquier ajuste. |
| **Memoria al límite** | Hay apps esperando memoria, o casi no queda libre. Cierra lo que dejaste abierto (Sistema › Memoria). |
| **Compilando sombreadores** | Peanuts+ está compilando sombreadores. Ya pasará. |
| **Limitado por la GPU a 680 MHz** | La GPU está ocupada el 90% del tiempo o más. Bajar la resolución o los efectos del juego ayuda. **Con su reloj fijo en…** quiere decir que la GPU va muy por debajo de su velocidad máxima: prueba un modo de rendimiento más rápido. |
| **Limitado por la CPU (un hilo), núcleo 7** | Un núcleo va lleno mientras los demás descansan: es el hilo principal del juego. |
| **Limitado por la CPU (todos los núcleos)** | Todos los núcleos están ocupados. |
| **Atrasado, con GPU y CPU de sobra** | El juego no llega a su compás aunque nada va lleno: está esperando algo (una carga, una sincronización, el propio ritmo del emulador). |
| **Ritmo irregular** | La velocidad está bien, el ritmo no. |
| **Fluido** | A su compás y parejo. |

## En la pantalla de abajo

Mientras juegas, la pantalla de abajo es el compañero de Tandem. Activa **Frames por segundo al jugar** (Ajustes › Dos
pantallas › Tandem Monitor) para ver los fps en el propio compañero: en su tarjeta del Monitor, en la cara de Tandem, y
como una etiquetita con un punto que dice cómo va, entre las etiquetas del juego sobre su arte. Es parte de la pantalla
y nunca se dibuja encima del reloj ni de los botones. Tócala para ver el monitor completo, que se abre como la vista
Monitor del compañero ([más abajo](#the-middle-button)).

![El arte del juego en la pantalla de abajo mientras corre Pokémon Emerald, con GBA, Jugando 0:02:06 y una etiqueta de 59 fps en fila bajo el logo.](../../site/assets/screenshots/guide/fps-pill.webp "Frames por segundo al jugar")

El monitor se dibuja sobre otras apps, así que Tandem necesita el permiso para “mostrar sobre otras apps”. Con
[Shizuku](resume.md) en marcha, Tandem se lo da solo; sin él, el compañero muestra el monitor en su propia ventana.

## El botón central

En la Thor, el botón central abre el **panel de Tandem** en la pantalla de abajo, encima de lo que sea: en un juego, el
**compañero** (con el Monitor a un paso dentro); sin ningún juego abierto, también el compañero, con el Monitor, tus
apps y los botones rápidos. Presiónalo otra vez para cerrarlo. Las pulsaciones rápidas cuentan una por una: tres lo
dejan abierto, cuatro lo cierran. Mantenlo presionado para apagar la pantalla de abajo, como hace el panel de AYN:
Tandem la cubre de negro, se queda con sus toques y le baja la luz de fondo; presiónalo una vez más para traerla de
vuelta. Sin Shizuku (o root), Tandem no puede cambiar el modo de pantalla de AYN ni la luz de fondo, así que solo la
cubre de negro.

El Monitor tiene el mando mientras está abierto: la cruceta te mueve, Izquierda y Derecha cambian un ajuste,
<kbd>A</kbd> abre o cambia, <kbd>B</kbd> vuelve (y cierra desde la primera página), <kbd>L1</kbd> / <kbd>R1</kbd> pasan
entre el monitor y Controles, y <kbd>Y</kbd> le devuelve el mando al juego sin cerrar el panel. El táctil también
funciona.

Durante un juego, la pantalla de abajo tiene dos lugares, con dos pestañas arriba:

- **Juego**: la pantalla de abajo del propio juego, si el emulador dibuja una (la segunda pantalla de Peanuts+, un
  emulador de 3DS o DS); si no, el arte y los detalles del juego.
- **Compañero**: la cabecera del juego (Pip jugando contigo, el nombre del juego, cuánto llevas jugando y **Cerrar
  juego**), **Este juego** (el Monitor, Captura, Clip, Notas, el manual y los logros cuando el juego los tiene, el
  Deck, la pantalla del propio juego), tus **Apps** y los botones rápidos al pie. Cada fila se llena de borde a borde
  con íconos iguales.

El botón central (o [el botón que elegiste](#opening-it-with-any-button)) trae el compañero desde donde sea, con el
mando, incluso encima de la pantalla de abajo de un emulador o de una app que abriste ahí. Un resaltado se mueve por
él: la cruceta (o el stick izquierdo) lo mueve, <kbd>A</kbd> presiona, <kbd>Y</kbd> muestra las opciones de lo
resaltado. El botón central otra vez (o <kbd>B</kbd>, **Cerrar**) deja la pantalla de abajo como estaba y le devuelve el
mando al juego; <kbd>L1</kbd> / <kbd>R1</kbd>, a cada lado de las pestañas, cambian entre Juego y Compañero.

- **Cerrar juego** está en la cabecera del juego: presiónalo (o <kbd>Y</kbd> en la cabecera) y te pregunta, **Otra vez
  para cerrar**, con una línea que se va agotando; presiona de nuevo antes de cuatro segundos y el juego se cierra
  (el Forzar detención de Android, con [Shizuku](resume.md)).
- **El Monitor** es el primer ícono de Este juego, con los fps encima. Se abre bajo las mismas pestañas; su barra tiene
  **Compañero** (de vuelta aquí, como <kbd>B</kbd>), **Pantallas** y **Controles**.
- **La fila de apps** guarda las pocas apps que quieres junto a un juego; de entrada, el navegador y Discord (si están
  instalados). Se abren en la pantalla de abajo, junto al juego. **Elegir**, el último ícono de la fila (o <kbd>Y</kbd>
  en la fila), las escoge: hasta tres, las primeras de la fila; <kbd>A</kbd> agrega o quita una. **Todas las apps**,
  al lado, lista todas: <kbd>A</kbd> abre una en la pantalla de abajo, <kbd>Y</kbd> la pone en la fila. **Ajustes › Dos
  pantallas › Compañero y capturas › Apps del compañero** también las elige.
- **Los botones rápidos** muestran brillo, volumen y Wi-Fi, cada uno con su valor, atenuados cuando están apagados.
  Brillo o volumen abren los **Controles** del Monitor en ese nivel (ambas pantallas, con deslizadores); Wi-Fi lo
  activa o lo desactiva.
- **Capturas**: Captura y Clip dejan por un momento una tarjetita con una miniatura y adónde fue a parar: en el
  compañero, en lugar de los botones rápidos, para no tapar nada; arriba, sobre la pantalla del emulador, nunca en la
  pantalla del juego. Clip dice **Iniciando…** en cuanto lo presionas. Con Shizuku, la captura se copia sin el aviso del
  portapapeles de Android en la pantalla del juego. **Ajustes › Dos pantallas › Compañero y capturas › Aviso de
  captura** desactiva la tarjeta; entonces el ícono dice **Guardado** por un momento (una captura que falla igual dice
  por qué).
- **Las notas** se escriben con el teclado bajo la nota (nunca en un editor a pantalla completa), se crean solo al
  presionar Listo y se recorren con la cruceta y <kbd>A</kbd>; <kbd>B</kbd> sube un nivel.
- **Pip** vive ahí: se balancea, respira, parpadea de vez en cuando y suelta notas musicales cuando el juego va bien.
  Su cara es la del Monitor ([El ánimo de Pip](#pips-mood)): concentrado, preocupado, tembloroso o acalorado cuando el
  juego lo está. Cuesta unas pocas formas en la pantalla de abajo, descansa cuando la pantalla se atenúa y se queda
  quieto con Reducir movimiento.

![La pestaña Compañero mientras corre Pokémon Emerald: Pip, el nombre del juego, su tiempo y Cerrar juego, la tarjeta del Monitor; en Este juego, Captura, Clip, Notas y Logros; en Apps, Todas las apps y Elegir; y brillo, volumen y Wi-Fi abajo.](../../site/assets/screenshots/guide/companion-panel-game.webp "El compañero")

**Ajustes › Dos pantallas › Compañero y capturas › El botón central abre** puede hacer que caiga directo en el Monitor.

Sobre Peanuts+ (plus158 en adelante), el compañero puede guardar la segunda pantalla del juego mientras una app que
abriste está en la pantalla de abajo, y **Juego** la trae de vuelta. Una app abierta desde el compañero se muestra en
la pantalla de abajo mientras el juego conserva el mando; toca la app para escribir en ella. Cada vez que el compañero
se va o suelta el mando, el juego lo recupera; si lo dejas solo con el mando 90 segundos, el compañero lo devuelve por
su cuenta.

Fuera de un juego, y con una sola pantalla, es la propia ventana de Tandem Monitor sobre la app que esté al frente,
como se ve abajo.

La primera página es el monitor: la portada y el título del juego con unos chips (en vivo, y qué tan caliente está la
consola), los fps reales contra su objetivo y si lleva el ritmo, los tiempos de frame con el objetivo y el 1% bajo,
el veredicto y ocho tarjetas: tiempo de frame, 1% bajo, GPU, CPU, temperatura, energía, memoria y cuánto lleva esta
sesión. Fuera de un juego muestra la consola: la hora y la fecha, la batería, el espacio libre y cuánto lleva
encendida. Pip se sienta en la esquina y muestra cómo se siente el juego ([El ánimo de Pip](#pips-mood)). Solo se mueve
cuando cambia de cara, y nada con Reducir movimiento.

### El ánimo de Pip

Pip cambia de cara pocas veces, y siempre por algo. Su cara es uno de cuatro ánimos, según cómo se siente jugar:

| Cara | Ánimo | Cuándo |
| --- | --- | --- |
| Feliz | **Fluido** | A ritmo (93% del objetivo o más) y parejo |
| Concentrado | **OK** | Un poco atrasado: bajo el 93% del objetivo |
| Preocupado | **En apuros** | Muy atrasado: bajo el 80% del objetivo |
| Tembloroso (ojos cerrados, boca temblorosa) | **A tirones** | No muy atrasado, pero con tirones (saltos, o un ritmo fuera de compás) en la mitad de los últimos segundos o más |

Y dos más: **acalorado** y sudando cuando la consola se calienta (80 °C, o Android dice que limita el rendimiento; se
le pasa bajo 76 °C) y **con sueño** cuando no hay juego.

La regla que lo mantiene tranquilo:

- Juzga los **últimos 6 segundos**: el ritmo mediano (fps reales sobre el objetivo) y la proporción de segundos con
  tirones. Un segundo lento no mueve la mediana; una caída real la mueve al instante, directo al ánimo que toca.
- Cada ánimo tiene un **margen** antes del siguiente: En apuros empieza bajo el 80% y termina sobre el 85%, OK empieza
  bajo el 93% y termina en el 96%, A tirones empieza cuando la mitad de los segundos tienen tirones y termina bajo un
  cuarto. Un juego que ronda un borde conserva su cara.
- Un ánimo nuevo tiene que **mantenerse 4 segundos**, y una cara se queda **al menos 9 segundos** antes de la
  siguiente. Despertar cuando empieza un juego solo pide los 4 segundos.

Así, un juego que cae de 60 a 25 y se queda ahí le cambia la cara a Pip una vez, unos segundos después; uno que oscila
entre 54 y 58 no se la cambia nunca.

Los fps nunca desaparecen: cuando los frames se detienen un momento (una pausa, una pantalla de carga, un menú quieto),
la última lectura se queda, en gris, marcada *visto por última vez*, mientras el juego siga al frente. Cuando Peanuts+
deja de informar la cuenta propia del juego, su última cifra se queda unos segundos antes de que tome el relevo la
cuenta de la pantalla.

Bajo la cabecera, tres chips (cada uno con contorno y una marca de ciclo) cambian al presionar <kbd>A</kbd> (o al
tocarlos): **Frecuencia de refresco** (60 o 120 Hz, el “60 FPS mode” de AYN), **Rendimiento** (Estándar, Rendimiento,
Alto) y **Ventilador** (Apagado, Silencioso, Inteligente, Deportivo, hasta donde lo permita el modo de rendimiento).
Una pequeña línea de estado arriba muestra la hora, la velocidad de la red y la batería.

La barra de abajo: **Compañero** (en un juego: de vuelta al compañero), **Pantallas** (ambas, solo abajo, solo arriba:
cada pulsación avanza un paso) y **Controles**. Cerrar el juego le toca al compañero (en su cabecera); <kbd>B</kbd> y el
botón central salen.

**Controles** tiene el resto: interruptores redondos para Wi-Fi, Bluetooth, Vibración, Energía directa (funciona con
el cargador sin cargar la batería), Luces de los sticks y Liberar memoria (cierra las apps en segundo plano, nunca un
juego, un emulador, el teclado ni la app de inicio); brillo y volumen de la pantalla de arriba y la de abajo; **Los
botones van a** (la pantalla que tocaste por última vez, o siempre la de arriba o la de abajo), **Estilo de mando**
(Estándar, Xbox, desactivado) y **Forzar horizontal**.

Los botones de volumen mueven los dos volúmenes a la vez, así que el juego y la pantalla de abajo suben o bajan juntos. Los
dos controles de volumen de aquí separan las pantallas, y los botones mantienen esa diferencia.

![Controles durante un juego: interruptores redondos para Wi-Fi, Bluetooth, Vibración, Energía directa, Luces de los sticks y Liberar memoria; el brillo de la pantalla de arriba y el volumen de ambas pantallas; Los botones van a (Pantalla tocada), Estilo de mando (Estándar) y Forzar horizontal.](../../site/assets/screenshots/guide/monitor-controls.webp "Los Controles del panel")

Los interruptores son los de AYN, puestos tal como los pone el panel de AYN, así que las apps de AYN ven los mismos
valores. Necesitan [Shizuku](resume.md): Android solo deja que el shell cambie los ajustes de AYN. Sin él no se pueden
cambiar, y el monitor igual funciona.

**Ajustes › Dos pantallas › Tandem Monitor › Botón central** puede devolver el botón:

- **Panel de Tandem** (el predeterminado).
- **Panel de AYN**: como siempre fue.
- **Pulsar: Tandem, mantener: AYN**: una pulsación corta para el panel de Tandem, una larga para el de AYN.

### Panel de AYN → Tandem

Todo lo que tiene el panel de AYN y dónde está en el de Tandem: en la página del monitor, o a una pulsación de ella.

| Panel de AYN | Panel de Tandem | Dónde |
| --- | --- | --- |
| 60 FPS mode (frecuencia de refresco) | Chip Frecuencia de refresco | Página del monitor |
| Current FPS | Los fps, contra su objetivo | Página del monitor |
| High Performance (modo de rendimiento) | Chip Rendimiento | Página del monitor |
| Smart Mode (modo del ventilador) | Chip Ventilador | Página del monitor |
| Auto-lock (modo de enfoque) | Los botones van a | Controles |
| Clean Memory | Liberar memoria | Controles |
| Standard Style (estilo de mando) | Estilo de mando | Controles |
| Direct Power Supply | Energía directa | Controles |
| Vibration | Vibración | Controles |
| Ambient LED | Luces de los sticks | Controles |
| Force Landscape (página 2) | Forzar horizontal | Controles |
| Theme Mode (página 2, los colores del panel de AYN) | El tema de Tandem, en Ajustes | No está en el panel |
| Mode: brillo de la pantalla de arriba y de abajo | Brillo, arriba y abajo | Controles |
| Mode: volumen y volumen de la pantalla de abajo | Volumen, arriba y abajo | Controles |
| Mode: dos pantallas, solo arriba, solo abajo | Botón Pantallas (y el botón central mantenido) | Página del monitor |
| Task (apps recientes) | Cerrar juego, en la cabecera del juego | Compañero |
| Settings (la página principal de AYN) | La página del monitor | Página del monitor |
| TEMP | Temperatura, con color según se calienta | Página del monitor |
| FAN % | Chip Ventilador (modo y %), y en la tarjeta de temperatura | Página del monitor |
| CPU GHz | CPU | Página del monitor |
| GPU MHz | GPU, con qué tan ocupada está | Página del monitor |
| PWR W | Energía, con la batería | Página del monitor |
| RAM GB | Memoria libre | Página del monitor |
| Barra de estado: hora, KB/s, Wi-Fi, batería | Línea de estado (el Wi-Fi en su interruptor) | Página del monitor, Controles |

### El panel de AYN

El sistema de AYN avisa a su asistente de cada pulsación, haga lo que haga Tandem con el botón. Así que, de entrada, el
panel de AYN se abre con el de Tandem y Tandem lo cierra al instante: aparece de golpe y nada de AYN se toca.

Para quitar ese destello, activa **Desactivar el panel de AYN** (en Ajustes, junto a **También si Tandem no es la
pantalla de inicio**; necesita Shizuku). Tandem desactiva entonces solo el servicio del panel del asistente, y solo
mientras se cumplan las tres cosas: Tandem es tu pantalla de inicio, su panel tiene el botón central y esa opción está
activada. En cuanto falla una (eliges otra pantalla de inicio, devuelves el botón o apagas la opción), el panel de AYN
vuelve; también vuelve si el panel de Tandem deja de responder, así el botón nunca queda muerto. Mientras está
desactivado, el paso extra de volumen de AYN más allá del máximo y el mínimo (el nivel de su segundo altavoz) también
descansa.

Android guarda ese cambio aunque Tandem ya no esté, así que apaga **Desactivar el panel de AYN** antes de desinstalar
Tandem o borrar sus datos. Si el panel de AYN aparece desactivado cuando no debería (las versiones anteriores de Tandem lo
desactivaban a todo el mundo, issue #73), Tandem lo reactiva solo: en el siguiente arranque, tras una actualización,
cuando arranca Shizuku, o al momento con **Recuperar el panel de AYN**. Si quitaste Tandem primero, esto devuelve el
panel de AYN (con adb); luego reinicia el Thor: `adb shell pm default-state com.odin.dualscreen.assistant/.services.TccServices`.

## Abrirlo con cualquier botón

**Ajustes › Dos pantallas › Tandem Monitor › Abrir el Monitor con** decide qué abre el panel sobre un juego:

- **Botón central** (solo en la Thor, y es su predeterminado): el botón central, como arriba.
- **Elegir un botón…**: presiona A y luego el botón que quieras; cualquiera sirve, incluso una tecla del sistema como
  Atrás. Después elige su **Gesto**:
  - **Pulsar**: el botón pasa a ser del Monitor; los juegos nunca lo ven.
  - **Doble pulsación** (el predeterminado): la primera pulsación llega al juego al instante, igual que siempre; una
    segunda pulsación rápida abre el Monitor, y solo esa segunda se le oculta al juego.
  - **Mantener**: la pulsación llega al juego; déjalo presionado un momento (0,6 s) y se abre el Monitor.
- **Desactivado**: nada lo abre salvo Tandem (Sistema › Monitor). Todas las consolas menos la Thor empiezan aquí.

Elegir un botón en la Thor le devuelve el botón central al panel de AYN.

![Ajustes › Dos pantallas › Tandem Monitor en la Thor, con A sobre Abrir el Monitor con: tres tarjetas, Botón central (marcada), Elegir un botón… y Desactivado.](../../site/assets/screenshots/guide/monitor-open-with.webp "Abrir el Monitor con, en la Thor")

![Ajustes › Dos pantallas › Tandem Monitor en una Retroid Pocket: Abrir el Monitor con en Tu botón, Botón (Select, en color durazno: falta activar el acceso) y Gesto (Pulsar, Doble pulsación, Mantener) en Doble pulsación, con la ayuda al lado.](../../site/assets/screenshots/guide/monitor-shortcut.webp "Abrir el Monitor con, en una Retroid Pocket (una ilustración)")

**Por qué la doble pulsación deja pasar la primera.** Durante un juego, solo un servicio de accesibilidad ve los
botones, y puede quedarse con una tecla o dejarla pasar, pero no puede entregar más tarde una tecla que retuvo.
Retener cada pulsación para esperar una segunda obligaría a enviarla de nuevo por el shell: un tercio de segundo
tarde, y como una tecla de teclado que no viene de ningún mando, algo que muchos emuladores ignoran. Así que Tandem
nunca retiene una pulsación. El precio: con la doble pulsación, el juego ve primero una pulsación normal de ese botón.
Elige un botón al que a tus juegos no les moleste una pulsación suelta (o usa **Pulsar** con uno que nunca necesiten).

**Acceso.** El botón elegido necesita el servicio de accesibilidad de Tandem, **Tandem: botón Home del mando** en los
ajustes de Accesibilidad de Android. Mientras no esté activado, la fila **Botón** lo dice en color durazno, y A ahí te
lleva a esos ajustes. Solo ve las pulsaciones de teclas, nunca la pantalla ni lo que escribes, se queda solo con el
gesto de tu botón y deja pasar todas las demás pulsaciones. El botón central de la Thor no lo necesita.

**En una Retroid Pocket**, Tandem sabe que no hay botón central, así que empieza en **Desactivado** y espera a que
elijas un botón; hasta entonces, el proceso del monitor no se queda en segundo plano.

## En Sistema

**Sistema › Monitor** (<kbd>R1</kbd> desde Almacenamiento) muestra el mismo panel en la pantalla de arriba mientras
Sistema está abierto, midiendo los frames del propio Tandem, con **Mostrar en la pantalla de abajo**, **Frames por
segundo al jugar**, lo que hace el botón central y el último cierre inesperado del monitor, si alguna vez tuvo uno. La
pantalla de abajo muestra un vistazo en vivo al resto de la consola: la memoria libre, las apps que más ocupan y el
almacenamiento libre.

![La pantalla de abajo con Sistema en la pestaña Monitor: Memoria 12 GB libres (23% de 16 GB), las apps que más ocupan (Tandem, System UI, Media Storage, Google Play services) y Almacenamiento 140 GB libres, cada uno en su propia tarjeta.](../../site/assets/screenshots/guide/system-monitor-bottom.webp "Sistema › Monitor, la pantalla de abajo")

![Sistema en la pestaña Monitor: los fps en pantalla (58 de 60, Fluido), el gráfico de tiempos de frame, las tarjetas de GPU, CPU, ritmo, temperatura, energía y memoria, y al lado Mostrar en la pantalla de abajo, Frames por segundo al jugar, qué abre el Monitor (Botón central · Panel de Tandem) y el último cierre inesperado del monitor.](../../site/assets/screenshots/guide/system-monitor.webp "Sistema › Monitor")

## Ajustes

**Ajustes › Dos pantallas › Tandem Monitor**:

- **Abrir el Monitor con** ([arriba](#opening-it-with-any-button)): el botón central, un botón que eliges con su
  gesto, o desactivado. Con un botón elegido: **Botón** y **Gesto**.
- **Botón central** ([arriba](#the-middle-button)), en la Thor, mientras abre el Monitor.
- **Frames por segundo al jugar**: los fps en el compañero durante los juegos. Desactivado de forma predeterminada.
- **Gráfico de tiempos de frame**, **Tarjeta de GPU**, **Tarjeta de CPU**, **Tarjeta de temperatura**, **Tarjeta de
  energía**, **Tarjeta de memoria**: todas activadas de forma predeterminada; apaga las que no mires.
- **Costo del propio monitor**: una línea pequeña con lo que cuesta el propio monitor y lo último que envió el botón
  central.

**Ajustes › Dos pantallas › Compañero y capturas › El botón central abre** (**Tu botón abre** con un botón elegido):
**Compañero** (el predeterminado) o **Monitor**, en un juego.

## Lo que cuesta

El monitor está hecho para que el juego no lo note:

- Solo lee mientras se muestra, y se detiene con la pantalla apagada. Oculto, no corre nada de nada: ni temporizador,
  ni hilo. Para el botón central (o un botón que elegiste) se queda cargado desde el arranque, esperando en segundo
  plano con una notificación silenciosa (si no, Android lo cerraría). Esperar no cuesta nada: solo despierta cuando
  presionas el botón o la pantalla se enciende o se apaga.
- Los interruptores se leen al abrir el panel y después de que cambias uno. Nada los consulta una y otra vez.
- Un shell (por Shizuku, si no por root) queda abierto mientras se muestra; cada segundo lee todos los números de una
  vez. Para medir los frames, le pide a Android su registro de los últimos 127 frames cada uno o dos segundos, en
  vez de vigilar cada frame.
- Para el gráfico, mientras se ve el panel completo: el pequeño archivo de frames de Peanuts Native cinco veces por
  segundo, leído con el propio `read` del shell (sin procesos nuevos), o, para otras apps, el registro de frames de
  Android cada medio segundo. Peanuts Native escribe ese archivo desde un hilo propio de baja prioridad: menos de un
  milisegundo por escritura, una fracción de un por ciento de un núcleo. La etiqueta de fps del compañero no tiene
  gráfico y no lee nada de eso.
- Solo el gráfico se mueve: redibuja sus barras 30 veces por segundo mientras llegan frames, y se detiene cuando
  paran. Los números cambian una vez por segundo (cada dos segundos en la etiqueta de fps del compañero). El panel se
  corre un píxel de vez en cuando para cuidar la OLED.
- Corre en un proceso propio: si alguna vez se cierra inesperadamente, Tandem no, y vuelve solo.
- **Costo del propio monitor** muestra las cifras medidas, cada una como parte de un núcleo de CPU durante el último
  minuto: solo el muestreo, el proceso completo del monitor con su dibujo, y el shell. En la pestaña Monitor de Sistema
  el muestreo corre dentro de Tandem, así que la cifra del medio ahí es todo Tandem con la pantalla que dibuja (medido
  en la Thor: cerca del 23%, casi todo dibujo; el muestreo, cerca del 1%).

<details>
<summary>De dónde salen los números</summary>

| Número | Fuente |
| --- | --- |
| FPS en pantalla, tiempos de frame, temblor | `dumpsys SurfaceFlinger --latency` para la capa del juego: el momento en que se presenta cada frame. Sirve cualquier app o emulador: Tandem lista las capas de la app (`dumpsys SurfaceFlinger --list`), las vuelca todas una vez y se queda con la que sigue recibiendo frames (la capa BLAST de un SurfaceView en la mayoría de los emuladores, la ventana propia de la app en apps NativeActivity y TextureView), y vuelve a buscar cuando sus frames se detienen o aparece una superficie nueva |
| Qué app | el juego del compañero cuando de verdad está al frente en alguna pantalla; si no, la app al frente en la pantalla de arriba (`dumpsys window displays`), revisado de nuevo cada vez que ninguna capa tiene frames |
| FPS del juego | el `Android/data/<package>/files/ctl/frames.json` de Peanuts Native, cuando escribe uno (campos `written`, `game_fps`, `display_fps`, `target_fps`, `judder_ms`, `off_cadence`, `one_low_fps`, `bottleneck`, y `cap_fps` o `interval` para [el objetivo](#the-target) cuando una versión los escribe; `target_fps` es la propia estimación de Peanuts+ a partir de los tiempos de frame, así que solo lo reemplaza cuando no hay tiempos de frame) |
| Gráfico, con Peanuts Native | el esquema 2 del mismo archivo: `seq` (frames contados), `last_ns` y `now_ns` (CLOCK_MONOTONIC), `frame_us` (los 120 tiempos de frame más recientes, en µs); el esquema 1 sigue funcionando, con los frames de la pantalla en el gráfico |
| Carga y frecuencia de la GPU | `/sys/class/kgsl/kgsl-3d0/` `gpu_busy_percentage`, `gpuclk`, `max_gpuclk`, `thermal_pwrlevel` |
| Carga y frecuencias de la CPU | `/proc/stat`, `cpu*/cpufreq/scaling_cur_freq` y `scaling_max_freq` |
| Temperatura | las zonas térmicas de la CPU, la GPU, la carcasa y la batería, y el estado térmico de Android |
| % del ventilador | la línea PWM del ventilador de la Thor, `/sys/class/gpio5_pwm2/` `duty` sobre `period` |
| Energía | `current_now` × `voltage_now` de la batería, o el BatteryManager de Android cuando esos archivos no se pueden leer; sin ninguno, la tarjeta muestra el nivel de batería |
| Memoria | `/proc/meminfo` y `/proc/pressure/memory` |

Los frames nunca dependen solo de Shizuku. Peanuts Native+ (plus157 en adelante) le pasa ese mismo texto directo a
Tandem por el servicio al que se conecta mientras corre un juego, con `gpu_ms` y `cpu_ms` (su tiempo de GPU y de CPU
por frame) agregados, así que sus juegos se miden sin ningún shell; la tarjeta de GPU muestra entonces el tiempo de
GPU por frame. Cualquier otra app se mide por un shell: el de Shizuku o, si no, root (`su`, que se pide una sola vez;
un rechazo se recuerda por un día). Sin ninguno de los dos, el panel dice claramente que no hay frames que medir, y
solo se muestran la memoria, la batería, las frecuencias y algunas temperaturas.

Para ver qué capa está midiendo, lee la etiqueta de registro `TandemMonitor`: `Monitor follows <package>` dice la app, y
`Monitor times <package> on layer <name>` la capa, con las capas que descartó y por qué (sin frames, o el último hace
mucho). Estas líneas salen una vez por cambio; con **Costo del propio monitor** activado, se registra cada revisión de
las capas.

</details>
