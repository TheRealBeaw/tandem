# Temas

Cómo cambiar el aspecto de Tandem: temas, diseños del inicio, la cuadrícula de íconos, paquetes de tema, looks para compartir, fondos, sonidos y música. Todo está en la app **Temas** de la cuadrícula de inicio y en **Ajustes › Aspecto**, **Ajustes › Inicio y diseño** y **Ajustes › Sonido y música**. Cada cambio se aplica al instante, con un breve fundido.

## Temas incluidos

Tandem trae tres temas propios; todo lo demás llega con los [paquetes de tema](#theme-packs).

- **Noche Pastel**, el predeterminado
- **Papel**, un tema claro
- **Negro OLED**

Cualquier tema puede lucir los extras de Tandem: sus fondos animados (píxeles, una pantalla LCD, cubos, una marquesina, una carretera hacia el sol, una granja, antorchas y más) están todos como fondos, y sus estilos de íconos de sistema dibujados (píxel, neón, LCD, cromo, plástico, sticker, runa…) están en **Estilo de íconos**. Con un tema incluido, los íconos de sistema muestran los dibujos de Tandem, a menos que **Ajustes › Aspecto › Íconos desde** elija el arte de un paquete o que un [set de arte](#art-sets) vista a todos los sistemas.

**Ajustar un tema.** Todo lo que define un tema se puede cambiar encima en **Ajustes › Aspecto**:

- el **color de acento**, que también tiñe el brillo del resaltado
- el **estilo de resaltado**: brillo, contorno, elevación o pulso
- la **superficie**: sólida, de vidrio esmerilado o contorneada
- el **fondo** de cada pantalla
- el **estilo de íconos** de sistema y el **estilo de animación**

**Reducir movimiento** lo calma todo, y **Restablecer aspecto** deja el tema como venía, sin tocar tus botones, pantallas, sonidos ni música.

<details>
<summary>Por qué un acento pálido se sigue viendo en Papel</summary>

Si el acento que eliges se vería mal sobre el tema, Tandem lo acerca un poco al color del texto del tema, así que un acento pálido se sigue viendo en un tema claro como Papel.

</details>

## Sets de arte

No hace falta ningún paquete para tener sistemas bonitos: Tandem dibuja un **ícono**, una **imagen destacada** (la imagen grande de la otra pantalla) y un **logo** (el título sobre la imagen destacada) a juego para cada sistema que conoce, en uno de cuatro estilos. Elige uno en **Ajustes › Aspecto › Íconos de sistemas › Set de arte**; el selector muestra cada set con tus propios sistemas, la imagen destacada y el logo arriba, los íconos abajo.

<!-- Screenshot to add: site/assets/screenshots/guide/art-sets-picker.webp, the Art set picker with the four sets on the handheld's own systems. -->
<!-- Screenshot to add: site/assets/screenshots/guide/art-sets-bottom.webp, the bottom screen with a Neon Arcade hero and logo for a highlighted system. -->

| Set | Cómo se ve |
| --- | --- |
| **Pop Pastel** | Un bloque de color suave con confeti y el aparato como sticker blanco; el nombre, como un sticker gordito con contorno. Más suave en un tema claro, más intenso en uno oscuro |
| **Arcade Neón** | Una noche de arcade: líneas de escaneo, un atardecer a rayas sobre un piso de cuadrícula brillante, el aparato en tubos de luz y el nombre en neón |
| **Cartucho de Papel** | Un cartucho con etiqueta de papel en los colores del sistema; la imagen destacada es una caja impresa con rayas, semitonos y un sello de tinta, y el nombre va en una placa de papel |
| **Mono Mínimo** | Un contorno fino del aparato en tu color de acento sobre el fondo del tema, con el nombre en mayúsculas espaciadas. Sigue al tema y al acento |

Cada imagen es un dibujo de Tandem: la silueta del *tipo* de aparato (una consola de tapa, una de sobremesa, un disco, un mueble arcade…), colores de la familia del sistema y su nombre tal cual. No se copia ningún logo, portada ni foto de consola, así que los sets se pueden mostrar sin problema en las capturas que compartas.

- **Un sistema, otro set.** <kbd>Y</kbd> sobre un sistema › **Editar** › **Aspecto** › **Arte**: el estudio muestra los **Sets de Tandem** de ese sistema en sus páginas Ícono, Imagen destacada y Título. El set propio de un sistema le gana al de todos los sistemas, y **Arte del paquete** conserva el arte del paquete (o el ícono dibujado de Tandem) solo para ese sistema. **Tema** vuelve a seguir el set de todos los sistemas.
- **Tus imágenes van primero.** Una imagen que subas como ícono, imagen destacada o logo de un sistema se muestra en lugar de cualquier set, solo en esa parte.
- **En todos lados.** La cuadrícula, Spotlight, la pantalla de abajo, la página Sistemas, la búsqueda y los demás menús muestran el set.
- **O arte real.** Si prefieres fotos de consolas, logos y fondos reales en vez de dibujos, descárgalos con **Descargar arte de sistemas** y elige un estilo en **Ajustes › Aspecto › Íconos de sistemas › Arte real** (o una imagen por sistema en **De la web**, en su estudio). El arte real va antes que el set de todos los sistemas cuando un sistema tiene una imagen adecuada; el set propio de un sistema sigue ganando. Se queda en la consola y nunca viaja en un look compartido. Mira [Arte de sistemas](scraping.md#system-art).

<details>
<summary>Dónde se guarda y qué viaja</summary>

- El set de todos los sistemas es un ajuste de aspecto, así que está en **Respaldar › Aspecto** y en los looks compartidos. La elección propia de cada sistema y lo que subiste se guardan con la cuadrícula de íconos (**Respaldar › Diseño y carpetas**); las imágenes subidas viven en `ROMs/tandem/art/folders/`.
- Un look compartido solo lleva los nombres de los sets, el de todos los sistemas y los de los sistemas con set propio. Tus imágenes subidas nunca salen de la consola.
- Las imágenes se dibujan en la consola la primera vez que hacen falta (un momento por sistema) y se guardan en la caché de Tandem; se vuelven a dibujar si cambias de un tema claro a uno oscuro (y, para Mono Mínimo, si cambias el acento). Borrar la caché solo hace que se dibujen otra vez. Ni las nuevas búsquedas de juegos ni **Íconos desde** tocan nada de esto.

</details>

## Diseños del inicio

La galería de diseños, arriba en **Ajustes › Inicio y diseño**, elige cómo se ve tu pantalla de inicio. Pruébalos todos: volver atrás es un solo botón. Más rápido todavía: <kbd>Start</kbd> › **Diseño** prueba cada uno en vivo sobre tu inicio, con su tamaño al lado, y <kbd>B</kbd> devuelve el que tenías (mira [Cambiar de diseño](controls.md#switching-layouts)).

| Diseño | Qué es |
| --- | --- |
| **Estantes** | Seguir jugando, tus sistemas y tus colecciones en estantes, con los estuches en su forma real; <kbd>L1</kbd> / <kbd>R1</kbd> cambian de estante |
| **Biblioteca** | Todos los juegos en una lista rápida, con filtros, órdenes y Buscar, y los detalles al lado ([más](#library)) |
| **Carrusel** | El cine: un juego a la vez, su arte a toda pantalla y su caja girando para mostrar el reverso ([más](#carousel)) |
| **Consola** | Un tablero: pestañas Continuar, Sistemas y Colecciones, el juego resaltado en grande sobre su arte, una fila por pestaña ([más](#console)) |
| **Cuadrícula de íconos** | Sistemas, carpetas, apps de Android y las apps de Tandem como íconos grandes, con un dock abajo ([más](#the-icon-grid)) |
| **Órbita** | El inicio propio de Tandem: un anillo de íconos redondos con un abanico de juegos encima ([más](#orbit)) |
| **Spotlight** | El arte de un juego en toda la pantalla, con un riel de portadas ([más](#spotlight)) |
| **Escenario** | Una página por grupo, cada una con una fila de portadas y el arte del juego resaltado detrás; <kbd>L1</kbd> / <kbd>R1</kbd> deslizan las páginas ([más](#stage)) |
| **Prism** | Cambia de categoría en horizontal y recorre sus elementos en vertical ([más](#prism)) |

**Dentro de un sistema o colección**, los juegos se ven en cuadrícula, en lista, en carrusel, como lomos en un librero (**Estante**) o como cartuchos en un estuche (**Estuche**). Cada diseño del inicio los abre a su manera (Estantes en un estante, Carrusel en un carrusel, Biblioteca en una lista, Consola como el [mundo](#console) del sistema y los demás en cuadrícula) y recuerda lo que elijas para él con **Las carpetas abren como**; también puedes ir pasando de una vista a otra con el chip de vista de la barra superior (**▦ Cuadrícula**; junto a **Ordenar** en el encabezado cuando las carpetas abren como ventana emergente). También eliges el tamaño de la cuadrícula, la forma de las tarjetas (redondeada, cuadrada, círculo, portada alta o ancha) y si se ven los títulos.

### Prism

Elige un sistema y pulsa <kbd>A</kbd> para ver sus juegos. Sube o baja y pulsa <kbd>A</kbd> para jugar. Cambia de sistema con izquierda o derecha. Prism recuerda tu posición en cada uno.

Al resaltar un juego verás su imagen y su logotipo si están disponibles. Pulsa <kbd>B</kbd> para volver a los sistemas y al fondo del tema. La última opción de la lista abre la vista habitual de carpetas.

### La cuadrícula de íconos

La cuadrícula de íconos es el inicio que más se parece al menú de una consola: íconos grandes que acomodas tú.

![La cuadrícula de íconos con el tema predeterminado Noche Pastel: íconos de sistema redondeados en tres filas y un dock con las apps de Tandem.](../../site/assets/screenshots/home-top.webp "La cuadrícula de íconos en Noche Pastel, el tema predeterminado")
![La tarjeta de título de Super Mario 3D Land en la pantalla de abajo: el arte del juego a toda pantalla con su logo delante.](../../site/assets/screenshots/game-art-bottom.webp "La tarjeta de título de un juego resaltado en la otra pantalla")

- **Tamaño:** **Tamaño de íconos** (de 5 a 9 por fila), o **Filas de íconos** fijas de 1 a 5 (de 1 a 3 en la pantalla de abajo). <kbd>L1</kbd> / <kbd>R1</kbd> cambian el tamaño directo en la cuadrícula.
- **Desplazamiento** hacia los lados, por páginas o de arriba abajo; además, la redondez de los íconos (de Recto a Círculo, en vivo; un ícono puede tener la suya, mira [Esquinas](controls.md#corners)), el espacio entre íconos y los nombres debajo.
- **Carpetas** propias: <kbd>Y</kbd> sobre un ícono › **Editar** › **Organizar** › **Mover a carpeta…**. Las carpetas abren como ventana emergente o a página completa, y puedes [diseñar cada una](#folder-design). <kbd>Y</kbd> levanta un ícono en su lugar con **Abrir** y **Editar** al lado; si mantienes <kbd>Y</kbd>, lo agarras para moverlo (mira [el levantamiento](controls.md#y-on-the-icon-grid-the-lift)).
- **Los huecos** quedan después del último ícono y donde quitaste alguno. <kbd>A</kbd> o <kbd>Y</kbd> sobre uno abre una tarjetita con Pip (Nuevo ›, Ordenar ›, Buscar, Editar cuadrícula ›, Ajustes) para crear una carpeta o agregar algo justo ahí, y puedes soltar ahí los íconos que muevas. <kbd>Start</kbd> › **Ordenar** › **Inicio: cerrar huecos** (o <kbd>Y</kbd> sobre un hueco › **Ordenar ›** › **Ordenar huecos**) los cierra. Mira [Controles](controls.md#empty-spots).
- **La otra pantalla** muestra en grande el ícono resaltado (Spotlight) o los detalles clásicos. Un juego resaltado tiene su tarjeta de título, como los banners del menú de la 3DS.
- <kbd>X</kbd> **intercambia las pantallas** aquí y en Órbita (Spotlight, Carrusel, Escenario y Biblioteca lo usan para lo suyo, más abajo; en los demás inicios, busca). Para que <kbd>X</kbd> siempre busque, o siempre intercambie, ve a **Ajustes › Controles**.

<details>
<summary>Qué hay en la tarjeta de título de un juego</summary>

El arte del juego cubre toda la pantalla: su arte principal si tiene, si no una pantalla de título o una captura de juego, y si no la caja, recortada en la parte con más acción. Su logo aparece de golpe y se mece con un destello de vez en cuando, y una línea discreta de datos (sistema, año, género, valoración) y unas líneas de su descripción lo presentan abajo a la izquierda. Solo su estado de juego conserva una píldora.

</details>

### Órbita

Órbita es el inicio propio de Tandem: tus sistemas, luego tus colecciones y luego las apps de Tandem giran en un anillo de íconos redondos en la parte de abajo de la pantalla de arriba, como planetas vistos un poco desde arriba.

- **La órbita.** Los orbes giran sobre un anillo que brilla suave, visto en perspectiva. El orbe resaltado queda al frente, más abajo y más grande, con su nombre y una línea debajo (“132 juegos · 3 en juego”); los demás se ven más pequeños y oscuros a medida que se alejan hacia atrás, y el anillo toma el color del orbe resaltado. Si mantienes <kbd>◀</kbd> o <kbd>▶</kbd>, gira de corrido en un solo deslizamiento.
- **Las portadas.** Dentro del anillo, los juegos del sistema o la colección resaltada se paran en fila sobre un piso iluminado: el último que jugaste en el centro y más grande, luego los más recientes y los más jugados, más pequeños y algo girados. El nombre bajo la órbita sigue al resaltado, así que sobre una portada nombra ese juego. El orbe **Todas las apps** muestra las apps de tu dock, y las apps de Tandem (Galería, Diario…) muestran lo que son.
- **La tarjeta Continuar**, aparte, a la izquierda de las portadas, tiene el juego que está abierto ahora, con la etiqueta **Continuar** (cambia en cuanto un juego empieza o se cierra), o si no, el último juego que jugaste en cualquier lado.
- **El dock**, una fila discreta de íconos redondos de apps bajo la órbita, se ilumina cuando bajas a él; el ícono resaltado muestra su nombre.

| Botón | En la órbita | En las portadas, la tarjeta Continuar o el dock |
| --- | --- | --- |
| <kbd>◀</kbd> / <kbd>▶</kbd> (o el stick izquierdo) | Gira la órbita; mantén para recorrerla rápido | Avanza (<kbd>◀</kbd> desde la primera portada llega a la tarjeta Continuar) |
| <kbd>▲</kbd> / <kbd>▼</kbd> | <kbd>▲</kbd> a las portadas (o a la tarjeta Continuar), <kbd>▼</kbd> al dock | Vuelve a la órbita |
| <kbd>A</kbd> | Abre el sistema, la colección o la app | Juega (si el juego está abierto, vuelve donde estaba), abre la app |
| <kbd>B</kbd> | Vuelve al primer orbe | Vuelve a la órbita |
| <kbd>Y</kbd> | El menú de vista del sistema o la colección | El menú del juego, o las opciones de la app. En un juego abierto, presiónalo dos veces para cerrarlo (mantener presionada la tarjeta Continuar abre el menú del juego) |
| <kbd>L1</kbd> / <kbd>R1</kbd> | Gira el anillo un orbe | Lo mismo, y vuelve a la órbita |
| <kbd>L2</kbd> / <kbd>R2</kbd> | Salta al primer sistema, colección o app anterior o siguiente | <kbd>L2</kbd> sube una página, <kbd>R2</kbd> abre el panel lateral |
| <kbd>X</kbd> | Intercambia las dos pantallas (como en la cuadrícula de íconos; se cambia en **Ajustes › Controles › Botón X**) | |

<kbd>Start</kbd>, los ajustes rápidos (mantén <kbd>Start</kbd>) y el panel lateral (<kbd>R2</kbd> fuera del anillo) funcionan como en todos los inicios. La otra pantalla muestra el sistema, la colección o el juego resaltado como siempre (**Ajustes › Dos pantallas › Otra pantalla**).

**Ajustes de Órbita.** Dos filas en **Ajustes › Inicio y diseño › Inicio** le dan forma mientras usas Órbita: **La órbita contiene** (sistemas, colecciones y apps; sistemas y colecciones; o solo sistemas) y **Tarjeta Continuar**.

<details>
<summary>Táctil, juegos ocultos y Reducir movimiento</summary>

- **Con el táctil:** arrastra la órbita para girarla (un deslizón rápido la lleva más lejos), toca un orbe para traerlo al frente y toca el orbe del frente para abrirlo. Mantener presionado hace lo mismo que <kbd>Y</kbd>.
- **Los juegos y sistemas ocultos** no aparecen en la órbita ni en el abanico, salvo que estés mostrando los juegos ocultos.
- **Con Reducir movimiento**, la órbita salta directo a cada orbe sin girar.

</details>

### Spotlight

Spotlight es el inicio tranquilo, con el juego primero: el arte del juego resaltado llena la pantalla y un riel de portadas te deja elegir el siguiente.

- **El arte** es el arte principal del juego, si no una captura, si no su portada desenfocada. Se ve entero sobre los textos y se funde suavemente con el fondo del tema bajo el riel.
- **El riel** de portadas baja por un costado: el juego resaltado, un poco arriba del centro, es la mitad más grande que el resto y lleva un aro, con su nombre completo debajo (en dos líneas si es largo), los siguientes debajo, y encima el nombre de su grupo (un sistema, una colección o Apps). Todas las portadas de un grupo tienen la misma forma, así que el riel es una columna pareja.
- **El lado del juego** ocupa el resto de la pantalla. Su logo (o nombre) se para sobre el arte, con hasta tres capturas al lado. Debajo, los textos van directo sobre el arte, que se oscurece y se funde suavemente con el fondo del tema desde un poco antes de donde empiezan (en un tema claro, se aclara), para que se lean bien sobre cualquier imagen: una línea discreta de datos (sistema, año, valoración), su historia con sus **detalles** al lado (sus géneros, desarrollador, distribuidor, jugadores, cada uno completo) y lo que llevas jugado: tiempo, última partida, sesiones, estado y logros, los que haya. Los botones y el tiempo de juego siempre caben; una historia larga les cede líneas. Un juego sin historia te dice cómo conseguirla.
- **La pantalla de abajo** también es del juego: su arte la llena, con su logo, una línea de datos, tiempo de juego y descripción.

![Spotlight con Blue Prince, en el grupo PC: el riel de portadas a la izquierda con la resaltada en grande y con nombre, el arte detrás y, sobre el arte mismo, su logo, dos capturas, una línea de datos, historia, detalles y tiempo de juego.](../../site/assets/screenshots/guide/spotlight-layout.webp "Spotlight")

<kbd>L1</kbd> / <kbd>R1</kbd> recorren los grupos: cada sistema con juegos, luego las colecciones (Jugados recientemente, con el último juego que jugaste arriba, Favoritos, Más jugados y las tuyas) y luego Apps, las de Tandem y las de tu dock. Un juego que sigue abierto tiene un punto menta en su portada y dice Continuar.

| Botón | Hace |
| --- | --- |
| <kbd>▲</kbd> / <kbd>▼</kbd> | Avanza por el riel; mantén para ir rápido (acelera mientras más lo mantienes). Con la historia abierta, la desplaza |
| <kbd>A</kbd> | Juega el juego (o lo continúa), abre la app |
| <kbd>Y</kbd> | El menú del juego, o las opciones de la app |
| <kbd>X</kbd> | La historia completa, con desplazamiento; <kbd>X</kbd> otra vez (o <kbd>B</kbd>) la cierra |
| <kbd>R3</kbd> | La historia completa en un lector propio (mira [Historias largas](controls.md#long-stories)) |
| <kbd>▶</kbd> (<kbd>◀</kbd> con el riel a la derecha) | Solo el arte: el riel y el panel se desvanecen; cualquier botón los trae de vuelta |
| <kbd>L1</kbd> / <kbd>R1</kbd> | El grupo anterior o siguiente, desde el principio |
| <kbd>B</kbd> | Vuelve arriba del riel; desde arriba, a Jugados recientemente |

**Ajustes de Spotlight.** Tres filas en **Ajustes › Inicio y diseño › Inicio** le dan forma mientras usas Spotlight:

- **Riel de Spotlight:** a la izquierda o a la derecha; todo el diseño se refleja.
- **Fondo de Spotlight:** el arte, la portada desenfocada o solo el color del tema.
- **Movimiento de Spotlight:** el arte se desplaza y se acerca muy despacio (nunca con **Reducir movimiento**).

<details>
<summary>La historia que se desplaza, el táctil y el botón X</summary>

- **Una historia larga se desplaza sola:** quédate un par de segundos en el juego y se desliza despacio hasta el final, espera y vuelve arriba. Cualquier botón la detiene; con **Reducir movimiento** se queda quieta (<kbd>X</kbd> igual la abre completa).
- **Con el táctil:** toca una portada para resaltarla y tócala otra vez para jugar; arrastra el riel para desplazarlo (un deslizón lo lleva más lejos); mantener presionado hace lo mismo que <kbd>Y</kbd>. Toca el nombre o la historia del juego para abrir o cerrar la historia, y toca el arte para ver solo el arte.
- **El ajuste del botón X:** si pones **Ajustes › Controles › Botón X** en intercambiar en todos lados o en buscar, <kbd>X</kbd> hace eso también aquí, y la historia se abre con el táctil.

</details>

### Escenario

Escenario es horizontal en los dos sentidos: cada grupo es una página propia, y cada página es una fila de portadas.

- **Las páginas:** primero Continuar (el juego abierto ahora y los últimos que jugaste), luego cada sistema con juegos, cada colección y las apps. <kbd>L1</kbd> / <kbd>R1</kbd> deslizan la página entera hacia donde presionaste y traen la siguiente, cayendo en el juego en que estabas ahí (si no, en el último que jugaste; si no, en el primero).
- **La fila** de portadas va abajo: la resaltada es más grande y lleva un aro del color del resaltado, un juego abierto lleva un punto menta y, pasado un tercio de la fila, la fila se desplaza para que el resaltado se quede quieto. La fila de un sistema o una colección termina con **Ver todo**, que lo abre.
- **El juego** se adueña del fondo (su arte principal, moviéndose despacio si **Arte en movimiento** está activado, llegando hasta debajo de la barra superior), con su logo, una línea de datos, su historia y su tiempo de juego sobre la fila. Si falta espacio (portadas grandes), primero cede la historia y luego se achica el logo; el tiempo de juego siempre se ve. Una historia más larga que sus líneas se desplaza sola cuando te quedas en el juego, y <kbd>R3</kbd> o un toque sobre ella la muestra completa (mira [Historias largas](controls.md#long-stories)).
- **La franja** de nombres cortos de arriba te muestra en qué página estás; el nombre y el tamaño del grupo van abajo a la izquierda, y lo que hacen <kbd>A</kbd> y <kbd>Y</kbd>, abajo a la derecha.
- **La pantalla de abajo** muestra el juego como en todos los diseños; al cambiar de página, primero muestra un momento la tarjeta del grupo.

![Escenario en la página de Nintendo 3DS: la franja de grupos arriba, el logo y los datos de Captain Toad: Treasure Tracker sobre su arte, una fila de portadas de 3DS, y A Jugar, Y Opciones, X Buscar.](../../site/assets/screenshots/guide/stage.webp "Escenario")

![Buscar en la página de Nintendo 3DS de Escenario: “mar” escrito con el teclado de la cruceta, 16 juegos de Mario encontrados, A Ir ahí.](../../site/assets/screenshots/guide/stage-find.webp "X en Escenario: buscar en Nintendo 3DS")

| Botón | Hace |
| --- | --- |
| <kbd>◀</kbd> / <kbd>▶</kbd> | Avanza por la fila; mantén para ir rápido (más rápido mientras más lo mantienes). Se detiene en los extremos |
| <kbd>L1</kbd> / <kbd>R1</kbd> | La página anterior o siguiente, dando la vuelta, desde cualquier parte del inicio |
| <kbd>L2</kbd> / <kbd>R2</kbd> | La letra anterior o siguiente en la fila (en una fila corta, su primera o última portada) |
| <kbd>▲</kbd> | Sube a la franja: <kbd>◀</kbd> / <kbd>▶</kbd> pasan páginas ahí, <kbd>A</kbd> o <kbd>▼</kbd> te bajan de nuevo; <kbd>▲</kbd> otra vez llega a la barra superior |
| <kbd>▼</kbd> | El dock |
| <kbd>A</kbd> | Juega (o continúa), abre **Ver todo** o la app |
| <kbd>Y</kbd> | El menú del juego; en un juego abierto, presiónalo dos veces para cerrarlo |
| <kbd>B</kbd> | Vuelve a la primera portada; desde ahí, a Continuar |
| <kbd>Select</kbd> | Sorpréndeme: se desliza a la página del juego y cae en él |
| <kbd>X</kbd> | **Buscar** en esta página: el teclado de búsqueda y los filtros, solo con los juegos de esta página; <kbd>A</kbd> en un resultado te lleva a él aquí en vez de iniciarlo (con **Ajustes › Controles › Botón X** en **Intercambiar en todos lados**, intercambia las pantallas) |

**Ajustes de Escenario.** Tres filas en **Ajustes › Inicio y diseño › Inicio** le dan forma mientras usas Escenario: **El escenario contiene** (sistemas, colecciones y apps; sistemas y colecciones; o solo sistemas), **Tamaño de portadas** (pequeñas, medianas, grandes; <kbd>L2</kbd> / <kbd>R2</kbd> mientras pruebas diseños desde <kbd>Start</kbd>) y **Fondo del escenario** (el arte, la portada desenfocada o el color del tema). Con el táctil, arrastra hacia los lados para pasar de página, toca una portada para resaltarla y otra vez para jugar, y toca un nombre en la franja para ir ahí. Con **Reducir movimiento**, las páginas se funden en vez de deslizarse.

### Carrusel

Carrusel es el cine: un juego a la vez. Su arte principal llena la pantalla, su caja está en el centro de un carrete giratorio de cajas, y su logo y sus datos van debajo.

- **Carretes, no carpetas.** El carrete siempre es de juegos. <kbd>L1</kbd> / <kbd>R1</kbd> lo giran al siguiente carrete, nombrado en la franja de arriba: **Recientes** (los últimos que jugaste), **Todos los juegos**, cada sistema y luego cada colección. Un carrete nuevo empieza en su primer juego. Toca un nombre en la franja para ir ahí.
- **El reverso de la caja.** <kbd>X</kbd> le da la vuelta a la caja: su historia, año, creador, géneros y jugadores, dos capturas y lo que llevas jugado. <kbd>X</kbd> o <kbd>B</kbd> la voltean de nuevo, y pasar a otro juego también. Una historia larga se desplaza sola en el reverso, y <kbd>R3</kbd> o un toque sobre ella la muestra completa.
- <kbd>A</kbd> juega, <kbd>Y</kbd> abre las opciones del juego, <kbd>▼</kbd> llega al dock.

![Carrusel en el carrete Recientes: la caja de Mario Kart 8 en el centro, las cajas de los lados girando hacia atrás, su arte detrás, los carretes Recientes, Todos los juegos y los sistemas arriba, su logo y sus datos abajo.](../../site/assets/screenshots/guide/carousel.webp "Carrusel")

![Carrusel con la caja volteada: el nombre, los datos, la historia, una captura y el tiempo de juego en el reverso, y X Frente.](../../site/assets/screenshots/guide/carousel-back.webp "El reverso de la caja")

### Biblioteca

Biblioteca es la vista potente, para colecciones grandes: todos los juegos en una lista, filtrada y ordenada a tu gusto. (Este diseño del inicio antes se llamaba Lista; **Lista** sigue siendo una de las vistas dentro de un sistema o colección).

- **Filtros** arriba: sistema, género, década, valoración, estado, jugados y favoritos. <kbd>▲</kbd> desde el primer juego llega a ellos; <kbd>A</kbd> sobre uno muestra sus valores. Son los mismos filtros de la búsqueda, así que lo que pongas aquí queda puesto allá también.
- **Órdenes**: <kbd>L1</kbd> / <kbd>R1</kbd> pasan por nombre, jugados recientemente, más jugados, año, valoración, agregados recientemente y sistema. El valor al final de cada fila sigue el orden: tiempo de juego, cuándo jugaste por última vez, el año o la valoración.
- <kbd>L2</kbd> / <kbd>R2</kbd> saltan a la letra anterior o siguiente (por nombre; de diez en diez juegos en los otros órdenes). <kbd>X</kbd> te deja escribir para encontrar un juego entre los que se ven, y <kbd>A</kbd> en un resultado te lleva a él en la lista.
- **El panel** junto a la lista muestra el juego resaltado: su arte y logo, su sistema, año, creador, géneros y jugadores, su historia (que se desplaza sola si es larga; <kbd>R3</kbd> o un toque la muestra completa) y lo que llevas jugado.

![Biblioteca ordenada por Más jugados: 192 juegos, los chips de filtro, una lista de juegos que terminan con su tiempo de juego, y al lado el arte, los datos y la historia de Chants of Sennaar.](../../site/assets/screenshots/guide/library.webp "Biblioteca")

### Consola

Consola es un tablero. Las pestañas de arriba nombran las secciones del inicio: **Continuar**, **Sistemas** y **Colecciones**. El juego o sistema resaltado habla por sí mismo: su arte principal llena el fondo, el sistema de un juego va junto a las pestañas con un punto de su color (Super Nintendo), y su logo o nombre aparece en grande sobre una línea de datos. Aquí no hay historia: <kbd>R3</kbd> la lee, y con dos pantallas la cuentan los detalles de la otra.

- **Una fila por pestaña** va abajo. En Continuar, los últimos juegos que jugaste, del más reciente al más antiguo, todas las portadas del mismo tamaño (solo crece la resaltada); en Sistemas y Colecciones, cada uno es un ícono de su color con un abanico de sus portadas.
- <kbd>L1</kbd> / <kbd>R1</kbd> van a la pestaña anterior o siguiente, desde cualquier parte del inicio. <kbd>◀</kbd> / <kbd>▶</kbd> avanzan por la fila y, al llegar al final, siguen a la pestaña siguiente, así que con la cruceta sola llegas a todo.
- Toca una pestaña para ir ahí; un juego que sigue abierto tiene un punto menta.

**Un juego que sigue abierto** te recibe. Al volver a Tandem caes en su tarjeta, la primera de Continuar (o la primera de Recientes en el mundo de su sistema, si ese mundo está abierto), y se nota que está en vivo: un punto menta que late en la tarjeta y junto a la pestaña Continuar y, en lugar de los datos, **Jugando ahora** con el tiempo que lleva abierto, contando, y el emulador en el que corre. Debajo están sus dos botones: <kbd>A</kbd> **Continuar** lo trae de vuelta al instante, <kbd>Y</kbd> **Cerrar juego** lo cierra. Antes de cerrar te pregunta una vez, en el mismo botón: el primer <kbd>Y</kbd> lo convierte en **Otra vez para cerrar** con una línea que se agota en cuatro segundos, y la tarjeta dice **¿Cerrarlo?**; un segundo <kbd>Y</kbd> dentro de ese tiempo cierra el juego, y cualquier otra cosa lo deja tranquilo. Los dos botones también se pueden tocar. Mantener presionada la tarjeta abre las opciones del juego (con **Cerrar juego** bajo Continuar), nunca Cerrar. La pantalla de abajo muestra lo mismo: la imagen del juego con **Jugando** y el tiempo, y <kbd>Y</kbd> Cerrar, que pregunta igual.

![Consola con Pokémon Emerald todavía abierto: Jugando ahora, 4:53 en esta sesión en RetroArch, A Continuar e Y Cerrar juego en la imagen destacada, un punto junto a Continuar y ▶ 1 abierto en la barra superior.](../../site/assets/screenshots/guide/console-running.webp "Un juego que sigue abierto")

**Mundos de sistema.** <kbd>A</kbd> sobre un sistema convierte toda la Consola en el mundo de ese sistema: el piso toma el color del sistema, su arte llena el fondo, su logo (o nombre) encabeza la pantalla y las pestañas pasan a ser las suyas: **Recientes**, **Más jugados**, **Todos los juegos** y **Más** (sus carpetas, **Opciones del sistema** con el emulador y **Cada juego, como una página**). <kbd>L1</kbd> / <kbd>R1</kbd> pasan por ellas, <kbd>B</kbd> vuelve a Sistemas en el mismo sistema. Un mundo abre en **Recientes** en cuanto jugaste algo ahí; **Ajustes › Inicio y diseño › Cómo se ven los juegos › Los sistemas abren en** lo cambia a **Todos los juegos**, o a **Donde lo dejé** (la pestaña donde estabas la última vez). Continuar se queda en la Consola misma, con todos los sistemas. Para abrir los sistemas como página, pon **Las carpetas abren como** en otra vista mientras Consola sea tu diseño.

![El mundo de la Nintendo 3DS en Consola: su nombre arriba, sus pestañas Recientes, Más jugados, Todos los juegos y Más, el logo y los datos de Captain Toad: Treasure Tracker sobre su arte, una fila de portadas de 3DS, y B Sistemas.](../../site/assets/screenshots/guide/console-world.webp "El mundo de un sistema")

![Consola en Continuar: las pestañas arriba, el logo y los datos de Captain Toad: Treasure Tracker sobre su arte, una fila de juegos recientes de 3DS, Wii U, PC y DS, todas las portadas del mismo tamaño, y el dock.](../../site/assets/screenshots/guide/console.webp "Consola")

### Diseño de carpetas

Dale a cualquier carpeta, sistema, colección o género de la cuadrícula de íconos un aspecto propio: <kbd>Y</kbd> sobre él › **Editar** › **Aspecto**, y luego **Arte**, **Color**, **Imagen destacada** o **Logo**. Cada uno abre el estudio de arte directo en esa página; **Tarjeta del nombre**, **Forma**, **Esquinas** y **Marco de portada** se cambian ahí mismo, en la pantalla de edición (mira [Controles](controls.md#the-edit-screen)).

1. Las páginas del estudio (**Ícono**, **Color**, **Imagen destacada**, **Título**) están como pestañas arriba; <kbd>L1</kbd> / <kbd>R1</kbd> pasan de una a otra.
2. **Sube tu propia imagen** va primero, como una tarjeta a lo ancho con todos los tipos de imagen que acepta y de qué tamaño; luego, las opciones en grupos: lo que se arma con el contenido de la carpeta, portadas e íconos (o arte de juegos), los glifos de Tandem, emojis y tus imágenes.
3. Resalta una opción para verla junto a la cuadrícula y en la otra pantalla; <kbd>A</kbd> la conserva y te regresa a la pantalla de edición, <kbd>B</kbd> vuelve sin cambiar nada. Cada elección se guarda en cuanto la haces.

| Parte | Opciones |
| --- | --- |
| Ícono | **Tema** (el arte del paquete, si no el arte dibujado de Tandem), para un sistema uno de los [Sets de Tandem](#art-sets), una imagen descargada **De la web** ([Arte de sistemas](scraping.md#system-art)), la portada de un juego o el ícono de una app de adentro, un **Mosaico** de cuatro portadas, un **Abanico** de tres, un aspecto de **Género** (su glifo en una insignia sobre un abanico de portadas), uno de los glifos de Tandem o un emoji sobre el color de la carpeta, o una imagen |
| Color | **Tema**, **Del arte** (el color principal de la imagen del ícono) o una muestra de color. Colorea el ícono, su aro de resaltado y el barrido de la otra pantalla |
| Imagen destacada | **Tema** (la imagen destacada del paquete; una carpeta de juegos usa la de su juego favorito o más jugado), para un sistema la imagen destacada de un set de Tandem o un fondo o foto descargados, la imagen destacada de un juego, una imagen, un **Barrido de color** o un **Muro de portadas** (filas con las portadas de adentro pasando) |
| Título | **Tema** (el logo del paquete, si no el ícono), para un sistema el logo de un set de Tandem o un logo descargado, el nombre como texto en tres grosores y tres tamaños, el logo de un juego o una imagen |
| Forma | La de la cuadrícula, un cuadrado redondeado o un círculo |
| Esquinas | **Cuadrícula** (Redondez de íconos), o las propias de este ícono, de rectas a redondas. Mira [Esquinas](controls.md#corners) |
| Marco de portada | Si la portada de un juego usada como ícono lleva el marco de portada del tema (cuando el tema tiene marcos) |

**Restablecer aspecto** lo deja todo como estaba, y Deshacer en el mensaje revierte eso. Las apps, los juegos y las apps de Tandem también tienen **Forma** y **Esquinas**.

**Tus propias imágenes** salen de `ROMs/tandem/art/` (y de una carpeta más adentro), o bien **Sube tu propia imagen** abre el selector del sistema y copia la imagen a `ROMs/tandem/art/folders/`:

- PNG, JPEG, WebP y HEIC de hasta 24 MB. Se achican al entrar (768 píxeles en el lado más largo para un ícono o un logo, 1920 para una imagen destacada) y se guardan como PNG (íconos, logos) o JPEG (imágenes destacadas).
- **Los GIF y los WebP animados se mueven.** Hasta 8 MB y 1024 píxeles en el lado más largo, y se guardan tal cual. Se reproducen en el ícono solo mientras está en pantalla y Tandem está al frente, nunca mientras corre un juego ni con Reducir movimiento, y se quedan en un cuadro cuando nadie toca Tandem por medio minuto. **Ajustes › Inicio y diseño › Forma de la cuadrícula › Íconos animados**: **Siempre**, **Al resaltar** (solo el ícono resaltado) o **Desactivado**. Una imagen animada como imagen destacada o logo muestra su primer cuadro.

Las portadas, los mosaicos y las imágenes siempre se ven enteros dentro del ícono, sobre el color de la carpeta, y un círculo deja espacio para que no se corte nada.

<details>
<summary>Dónde se guarda un diseño, y las carpetas sin diseño</summary>

- El aspecto se guarda con la carpeta en los ajustes de la cuadrícula de íconos de Tandem, así que se queda aunque le cambies el nombre a la carpeta; borrar una carpeta borra su aspecto.
- Una carpeta nueva creada desde un juego empieza con la portada de ese juego (un favorito o el más jugado, si la creaste desde un sistema) y el color de la portada.
- Sin diseño, las carpetas siguen al tema. Cuando el paquete de tema no tiene arte para las carpetas incluidas (**Apps**, **Juegos Android**, **Emuladores** o cualquier carpeta que solo tenga apps), Tandem las dibuja con los colores del tema: un glifo sobre un ícono de dos tonos y, en la otra pantalla, un barrido de color con el glifo y la tarjeta del nombre. El arte del propio paquete para ellas siempre va primero, y cambiar de tema las repinta al instante.

</details>

## Paquetes de tema

Un paquete de tema es una carpeta con un `theme.json` y, si quiere, fondos y arte para cada sistema (ícono, imagen destacada y logo). Tandem lee los paquetes de `ROMs/tandem/themes/`, y también entiende los paquetes hechos para algunos otros launchers de Android, que lee en su lugar sin cambiarlos.

**Agregar paquetes.** **Administrar paquetes**, en la app Temas, muestra cada paquete como una tarjeta con vista previa en vivo y su autor, dos por línea. Tres botones encima agregan paquetes:

- **Importar una carpeta** o **Importar un .zip**: el paquete se copia en `ROMs/tandem/themes/<name>/`.
- **Buscar de nuevo**: vuelve a leer la carpeta de temas.

**Usar un paquete.** <kbd>A</kbd> sobre un paquete ofrece:

- **Usar este tema:** sus colores, fondos, íconos, imágenes destacadas y logos, y su música y sonidos si los trae.
- **Usar sus íconos con mi tema:** te quedas con tu tema y tomas prestado el arte del paquete.
- **Qué trae:** un chip por cada parte (sus **colores**, **fondo**, **íconos de sistemas**, **imágenes destacadas y logos**, **marcos de portada**, **música** y **sonidos**), marcado mientras está activado; <kbd>A</kbd> activa o desactiva cada uno.

Un tema de Cocoon trae los paquetes de música y sonidos que enlaza en `ROMs/assets/music` y `ROMs/assets/sounds` (sus `asset_refs`), así que también suenan con él.

> [!NOTE]
> Tandem no descarga nada para Administrar paquetes; solo [Conseguir un look](#sharing-looks) lee la galería de la comunidad. Los paquetes son de sus autores: respeta sus nombres y créditos, y compártelos como pida el autor.

¿Vas a hacer tu propio paquete? [El formato de temas](../../../THEMES.md) documenta cada clave de `theme.json` y la estructura de carpetas.

## Paquetes de íconos de apps

Tandem también se pone paquetes de íconos de Android: los gratis y los de pago hechos para Nova, Lawnchair y otros launchers, de Play Store, F-Droid o GitHub. Instala uno y elígelo en **Ajustes › Aspecto › Íconos de apps › Paquete de íconos**. Cambian todos los íconos de apps de Android: el dock, Todas las apps, la cuadrícula de íconos, Juegos Android y el Compañero.

- **Las apps que el paquete no cubre** se quedan con su ícono. Activa **Vestir al resto** y toman el fondo, la máscara y el marco del paquete, si los trae.
- **Tu imagen manda.** Un ícono que elegiste para una app (**Elegir ícono** en su menú) se ve en lugar del del paquete.
- **Los íconos de sistemas van aparte.** Los paquetes de tema e **Íconos desde** visten tus sistemas; un paquete de íconos solo viste apps de Android.
- **Ninguno** devuelve a cada app su ícono. Una app nueva, o una actualización del paquete, aparece sola.
- El paquete es un ajuste de esta consola: nunca va en un look que compartes.

## Mis configuraciones

Una configuración es tu inicio completo guardado con un nombre, para volver a él con un botón. La galería **Mis configuraciones** de **Ajustes › Aspecto** (bajo los paquetes de tema) tiene tres tipos de tarjeta, cada una una miniatura viva del inicio que trae, con su tema:

- **Guardar esta configuración** guarda el inicio tal como está: el diseño, el tema y todos los ajustes de aspecto, los fondos, los íconos (el arte de los sistemas y el paquete de íconos de apps), el estilo de la otra pantalla, el dock (sus apps y si se muestra) y los widgets. Ponle nombre o deja el que sugiere.
- **Tus configuraciones.** <kbd>A</kbd> te la pone; <kbd>A</kbd> otra vez vuelve a como estaba. Mantén <kbd>A</kbd> para guardar encima o eliminarla. Un punto marca la que estás usando.
- **Puntos de partida**: los cuatro inicios de la bienvenida, aquí cuando quieras. <kbd>A</kbd> te pone uno, <kbd>A</kbd> otra vez lo deshace.

Ponerte una configuración nunca toca tus juegos, botones, el papel de las pantallas, los sonidos ni la música. Tandem hace antes una copia de seguridad automática. Las configuraciones se quedan en la consola (`setups.json`) y no van en un look compartido. La búsqueda las encuentra por su nombre.

## Compartir looks

Tu look es todo lo anterior junto: el tema y sus colores, tu acento y tu resaltado, las imágenes de fondo, los íconos de sistemas y colecciones, el diseño del inicio, el movimiento y el paquete de sonidos. **Ajustes › Aspecto › Compartir** lo empaqueta en un solo archivo `.tandem` que cualquiera puede usar, y consigue los de otras personas.

**Compartir mi look.** Ponle un **Nombre** y, si quieres, **Hecho por** y una **Descripción**. Luego:

- **Guardar en mis looks** escribe `ROMs/tandem/looks/<name>.tandem`; **Guardar en otro lugar…** elige un lugar con el selector de archivos. Manda el archivo como quieras: funciona sin conexión.
- **Mostrar QR en la otra pantalla** pone un código QR en la pantalla de abajo. La cámara de un teléfono abre la página del look, que tiene **Open in Tandem**. Un código QR necesita un enlace, así que funciona con los looks de la galería; para tu propio look, primero compártelo en la galería.
- **Compartir en la galería** guarda el archivo y abre el formulario para compartir de la galería en el navegador, con el nombre ya puesto. Adjunta el archivo ahí. Solo para esto necesitas una cuenta de GitHub.

Lo que va adentro es solo cómo se ve Tandem. **Nunca** tus juegos ni sus nombres, tiempo de juego, partidas guardadas, juegos ocultos, tu PIN, cuentas y claves, ni rutas de carpetas. Las imágenes se vuelven a codificar, lo que borra sus datos ocultos (como dónde se tomó una foto). Los fondos de video se quedan en tu consola, igual que tu propia música y tus sonidos grabados.

**Conseguir un look.** Primero vienen tres opciones: **Desde un archivo** (un archivo `.tandem` que tengas), **Desde un enlace** (una dirección web) y **Buscar**. Debajo está la **Galería de la comunidad**: looks compartidos por otros jugadores, en tarjetas con etiquetas para filtrar. <kbd>A</kbd> sobre un look muestra una tarjeta de vista previa: su imagen, su nombre, quién lo hizo, sus colores y qué cambia. Nada cambia hasta que eliges **Usar este look**. Entonces:

- el look se instala como paquete de tema (aparece en **Administrar paquetes**) y se aplican sus ajustes; tus juegos, botones, cuentas y pantallas se quedan como están;
- el mensaje que lo avisa tiene **Deshacer** (<kbd>Select</kbd>), y **Volver a mi look anterior** se queda arriba en Conseguir un look hasta que Tandem se reinicie;
- Tandem hace antes un respaldo automático, así que **Ajustes › Juego y sistema › Tus datos › Restaurar** también puede traer de vuelta el look anterior.

Abrir **Conseguir un look** es la única vez que Tandem lee la galería, y el modo privado la deja sin conexión (un archivo que elijas sigue funcionando). Mira [Privacidad](privacy.md).

**Looks de Tandem.** «Conseguir un look» ahora es la primera tarjeta de **Ajustes › Aspecto**. Mientras la galería de la comunidad esté vacía (o Tandem sin conexión), la página muestra seis looks hechos por Tandem: **Noche de caramelo**, **Arcade neón**, **Tarde de papel**, **Medianoche mono**, **Pícnic de píxeles** y **Cristal estrellado**, cada uno en miniatura viva con sus colores. <kbd>A</kbd> te lo pone al instante en las dos pantallas (tema, acento, fondos, set de arte, estilo de íconos, resaltado y superficie); <kbd>A</kbd> otra vez te lo quita y vuelve lo que tenías. No se descarga nada.

<details>
<summary>La galería y las revisiones por las que pasa cada look</summary>

La galería es un repositorio público de GitHub, [ZahakJ/tandem-gallery](https://github.com/ZahakJ/tandem-gallery): no necesitas cuenta para explorarla ni para descargar. Cada look ahí lo revisó un bot y lo miró una persona del equipo: solo arte original o con la licencia correcta, nada de juegos comerciales, apto para toda la familia. Tandem compara cada descarga con el checksum de la galería antes de usarla.

Venga de donde venga, un archivo de look se revisa antes de mostrar su vista previa: 24 MB como máximo, solo los archivos que puede tener un look (nada de programas, nada que intente escribir fuera de su carpeta) e imágenes reales de un tamaño razonable. Un archivo hecho con un Tandem más nuevo te lo dice y te pide actualizar. Nada de un look se ejecuta jamás.

Un archivo `.tandem` es un zip de paquete de tema, así que **Administrar paquetes › Importar un .zip** también lo instala como un tema normal. El formato está en [el formato de temas](../../../THEMES.md#shared-looks-tandem).

</details>

## Fondos

Para usar tu propio fondo, copia imágenes o videos a `ROMs/tandem/wallpapers/`. Aparecen en **Ajustes › Aspecto › Fondo** para cualquiera de las dos pantallas, junto a los fondos animados y **Arte del juego (desenfocado)**.

Los videos se reproducen sin sonido y en bucle, y se detienen cuando Tandem no está en pantalla, así que nunca corren mientras juegas.

## Sonidos y música

**Ajustes › Sonido y música** define cómo suena Tandem: primero el audio propio del paquete de tema, luego los sonidos de interfaz y la música.

- **Paquete de tema:** cuando tu paquete de tema trae música o sonidos grabados propios (los temas de Cocoon enlazan los suyos desde `ROMs/assets/music` y `ROMs/assets/sounds`), **Música del paquete de tema** y **Sonidos del paquete de tema** los activan o desactivan. Los mismos interruptores están en el paquete, en **Administrar paquetes**. Mientras están activados, suenan en lugar de las opciones de abajo.
- **Sonidos:** **Sonidos de interfaz** puede estar en Desactivado, en uno de los nueve paquetes de Tandem (Moderno, Alegre, Chiptune, Burbujas, Mínimo, Estudio, Cristal, Aire y **Thock**: thocks de teclado graves y apagados, con un golpe sordo bajo cada sonido) o en **Personalizado**, que elige entre todos los paquetes grabados que tengas (los de Cocoon en `ROMs/assets/sounds`, o los propios de un paquete de tema). Los sonidos que no tenga un paquete grabado salen del paquete de Tandem. Con **Voz de Pip** activada (y los sonidos de interfaz también), Pip tararea unas notas suaves cuando tiene algo que contarte.
- **Música:** **Música** puede estar en Desactivado, en **Mi música** (tus propios archivos MP3, OGG, Opus, FLAC, M4A o WAV de `ROMs/tandem/music/`) o en una de las bandas sonoras de Tandem:
  - **Plaza** (la predeterminada): acordes suaves de marimba sobre una figura de dos compases con swing que hace “tuc tuc”, un bajo pulsado y escobillas, en si bemol a 104 BPM.
  - **Lagoon**: una kalimba que puntea los acordes sobre una figura de bossa lenta y soñadora, un bajo pulsado, un aro que marca la clave y un shaker, en mi bemol a 96 BPM.
  - **Terrace**: una guitarra de nylon tocada con los dedos que deja sonar cada acorde, un bajo redondo, un shaker y un aro suave, en sol a 100 BPM.

  Las tres son bases rítmicas, como la música de espera del menú de una consola: el mismo ritmito en cada compás sobre unos pocos acordes que cambian despacio, sin melodía, sin adornos y sin redobles, en un bucle sin costuras. La que elijas suena en todos lados: en la pantalla de inicio, en Ajustes y bajo el salvapantallas (más bajito ahí). **Passby**, un jingle corto, entra para las buenas noticias (juegos nuevos encontrados, un trofeo o logro nuevo) como mucho una vez por minuto, elijas la que elijas.

  **Volumen de música** y **Siguiente canción** están debajo. **Siguiente canción** pasa a la siguiente base por un rato; elegir de nuevo una banda sonora vuelve a ella. **Mi música en aleatorio** mezcla la tuya. La música se desvanece cuando empieza un juego y vuelve cuando regresas.

> [!TIP]
> Para ahorrar batería, **Ahorro de batería** en los Ajustes rápidos (mantén <kbd>Start</kbd>) aquieta las pantallas y apaga la música de una vez, y deja exactamente como estaba lo que cambió cuando lo desactivas.

<details>
<summary>Archivos de sonido y jingles</summary>

- Tandem crea sus nueve paquetes de sonido al arrancar, así que no hay archivos de sonido.
- Ya no hay jingles de sistema ni de juego: un juego empieza con el sonido de inicio del paquete de sonido que esté sonando.

</details>
