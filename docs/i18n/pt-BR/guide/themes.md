# Temas

Como mudar a cara do Tandem: temas, layouts do início, a grade de ícones, pacotes de tema, compartilhamento de visuais, papéis de parede, e sons e música. Está tudo no app **Temas** na grade do início e em **Configurações › Aparência**, **Configurações › Início e layout** e **Configurações › Som e música**. Toda mudança vale na hora, com uma transição suave e curta.

## Temas embutidos

O Tandem vem com três temas próprios; todo o resto vem de [pacotes de tema](#theme-packs).

- **Noite Pastel**, o padrão
- **Papel**, um tema claro
- **Preto OLED**

Qualquer tema pode vestir os extras do Tandem: os fundos animados (pixels, um LCD, cubos, um letreiro, uma estrada rumo ao sol, uma fazenda, luz de tochas e mais) estão todos lá como papéis de parede, e os estilos desenhados de ícones de sistemas (pixel, neon, LCD, cromado, plástico, adesivo, runa…) ficam em **Estilo de ícone**. Com um tema embutido, os blocos de sistemas mostram os ícones desenhados pelo próprio Tandem, a não ser que **Configurações › Aparência › Ícones de** escolha a arte de um pacote, ou que um [conjunto de arte](#art-sets) vista todos os sistemas.

**Como ajustar um tema.** Tudo o que um tema define pode ser mudado por cima dele em **Configurações › Aparência**:

- a **Cor de destaque**, na qual o cursor também brilha
- o **Estilo do cursor**: brilho, contorno, elevação ou pulso
- a **Superfície**: sólida, vidro fosco ou com contorno
- o **Papel de parede** de cada tela
- o **Estilo de ícone** dos sistemas e o **Estilo de animação**

**Reduzir animações** acalma tudo, e **Redefinir aparência** volta ao tema como ele veio, mantendo os seus botões, telas, sons e música.

<details>
<summary>Por que uma cor de destaque clara ainda aparece no Papel</summary>

Quando a cor de destaque que você escolhe ficaria difícil de ver no tema, o Tandem a puxa um pouco para a cor do texto do tema, para que uma cor clara ainda apareça em um tema claro como o Papel.

</details>

## Conjuntos de arte

Não é preciso pacote para ter sistemas bonitos: o Tandem desenha um **ícone**, uma **arte principal** (a imagem grande na outra tela) e um **logo** (o título sobre a arte principal) combinando para cada sistema que conhece, em um de quatro estilos. Escolha um em **Configurações › Aparência › Ícones de sistemas › Conjunto de arte**; o seletor mostra cada conjunto nos seus próprios sistemas, com a arte principal e o logo em cima e os ícones embaixo.

<!-- Screenshot to add: site/assets/screenshots/guide/art-sets-picker.webp, the Art set picker with the four sets on the handheld's own systems. -->
<!-- Screenshot to add: site/assets/screenshots/guide/art-sets-bottom.webp, the bottom screen with a Neon Arcade hero and logo for a highlighted system. -->

| Conjunto | Como é |
| --- | --- |
| **Pastel Pop** | Um bloco de cor suave com confete e o aparelho como um adesivo branco; o nome como um adesivo gordinho com contorno. Mais suave em um tema claro, mais profundo em um escuro |
| **Neon de Fliperama** | Uma noite de fliperama: linhas de varredura, um pôr do sol listrado sobre um chão de grade luminosa, o aparelho em tubos de luz e o nome em neon |
| **Cartucho de Papel** | Um cartucho com um rótulo de papel nas cores do sistema; a arte principal é uma caixa impressa com listras, retícula e um carimbo, com o nome em uma placa de papel |
| **Mono Minimalista** | Um contorno fino do aparelho na sua cor de destaque sobre o fundo do próprio tema, o nome em maiúsculas espaçadas. Ele segue o tema e a cor de destaque |

Toda imagem é desenho do próprio Tandem: uma silhueta do *tipo* de aparelho (um modelo dobrável, um console, um disco, um gabinete…), cores da família do sistema e o nome simples dele. Nenhum logo, capa ou foto de console é copiado, então os conjuntos são seguros nas capturas de tela que você compartilha.

- **Um sistema, outro conjunto.** <kbd>Y</kbd> em um sistema › **Editar** › **Aparência** › **Arte**: o estúdio lista os **Conjuntos do Tandem** para aquele sistema nas páginas Ícone, Arte principal e Título. O conjunto próprio de um sistema vale mais que o de todos os sistemas, e **Arte do pacote** mantém a arte do pacote (ou o ícone desenhado do Tandem) só para aquele sistema. **Tema** volta a seguir o conjunto de todos os sistemas.
- **As suas imagens vêm primeiro.** Uma imagem que você envia como ícone, arte principal ou logo de um sistema aparece no lugar de qualquer conjunto, só naquela parte.
- **Em todo lugar.** A grade, o Destaque, a tela inferior, a página Sistemas, a busca e os outros menus mostram o conjunto.
- **Ou arte real.** Para ter fotos de consoles, logos e fundos de verdade em vez de desenhos, baixe-os com **Buscar arte dos sistemas** e escolha um estilo em **Configurações › Aparência › Ícones de sistemas › Arte real** (ou uma imagem por sistema em **Da web** no estúdio dele). A arte real vem antes do conjunto de todos os sistemas quando o sistema tem uma imagem adequada; o conjunto próprio de um sistema ainda vence. Ela fica no portátil e nunca vai em um visual compartilhado. Veja [Arte dos sistemas](scraping.md#system-art).

<details>
<summary>Onde fica guardado, e o que viaja junto</summary>

- O conjunto de todos os sistemas é uma configuração de aparência, então está em **Backup › Aparência** e em um visual compartilhado. A escolha própria de cada sistema e as suas imagens enviadas ficam guardadas com a grade de ícones (**Backup › Layout e pastas**); as imagens enviadas em si ficam em `ROMs/tandem/art/folders/`.
- Um visual compartilhado leva só os nomes dos conjuntos, o de todos os sistemas e os dos sistemas com conjunto próprio. As imagens que você enviou nunca saem do portátil.
- As imagens são desenhadas no portátil na primeira vez que são necessárias (um instante por sistema) e guardadas no cache do Tandem, sendo redesenhadas quando o tema muda de claro para escuro (e, no Mono Minimalista, quando a cor de destaque muda). Limpar o cache só faz com que sejam desenhadas de novo. Verificar de novo e **Ícones de** não mexem em nada disso.

</details>

## Layouts iniciais

A galeria de layouts no topo de **Configurações › Início e layout** escolhe a cara da sua tela inicial. Experimente todos: voltar é um toque só. Mais rápido ainda, <kbd>Start</kbd> › **Layout** testa cada um ao vivo sobre o seu início, com o tamanho ao lado, e <kbd>B</kbd> recoloca o que você tinha (veja [Como trocar de layout](controls.md#switching-layouts)).

| Layout | O que é |
| --- | --- |
| **Prateleiras** | Continuar jogando, seus sistemas e coleções em prateleiras, com as caixas no formato real; <kbd>L1</kbd> / <kbd>R1</kbd> mudam de prateleira |
| **Biblioteca** | Todos os jogos em uma lista rápida, com filtros, ordens e Buscar, e os detalhes ao lado ([mais](#library)) |
| **Carrossel** | O cinema: um jogo por vez, a arte dele pela tela e a caixa que gira para mostrar o verso ([mais](#carousel)) |
| **Console** | Um painel: abas para Continuar, Sistemas e Coleções, o jogo selecionado grande sobre a arte dele, uma fileira por aba ([mais](#console)) |
| **Grade de ícones** | Sistemas, pastas, apps Android e os apps do próprio Tandem como blocos grandes, com um dock na parte de baixo ([mais](#the-icon-grid)) |
| **Órbita** | O início próprio do Tandem: um anel de ícones redondos com um leque de jogos em cima ([mais](#orbit)) |
| **Destaque** | A arte de um jogo pela tela inteira, com um trilho de capas ([mais](#spotlight)) |
| **Palco** | Uma página para cada grupo, uma fileira de capas em cada, a arte do jogo selecionado atrás; <kbd>L1</kbd> / <kbd>R1</kbd> deslizam as páginas ([mais](#stage)) |
| **Prism** | Mude de categoria na horizontal e percorra os itens na vertical ([mais](#prism)) |

**Dentro de um sistema ou coleção**, os jogos aparecem como grade, lista, carrossel, lombadas em uma estante (**Estante**) ou cartuchos em um estojo (**Estojo**). Cada layout do início os abre do seu jeito (Prateleiras em uma estante, Carrossel em um carrossel, Biblioteca em uma lista, Console como o [mundo](#console) do sistema, os outros como grade) e lembra o que você escolher para ele em **Pastas abrem como**, ou passe por eles com o botão de exibição na barra superior (**▦ Grade**; ao lado de **Ordenar** no cabeçalho quando as pastas abrem como pop-ups). Você também escolhe o tamanho da grade, o formato do cartão (arredondado, quadrado, círculo, capa alta ou largo) e se os títulos aparecem.

### Prism

Escolha um sistema e pressione <kbd>A</kbd> para ver os jogos. Use cima ou baixo para escolher um jogo e pressione <kbd>A</kbd> para jogar. Troque de sistema com esquerda ou direita. O Prism lembra sua posição em cada um.

A arte e o logotipo do jogo em destaque aparecem quando disponíveis. Pressione <kbd>B</kbd> para voltar aos sistemas e ao papel de parede do tema. A última opção da lista abre a visualização habitual de pastas.

### Grade de ícones

A grade de ícones é o início mais parecido com o menu de um console: blocos grandes que você mesmo arruma.

![A grade de ícones no tema padrão Noite Pastel: ícones arredondados de sistemas em três fileiras e um dock com os apps do Tandem.](../../site/assets/screenshots/home-top.webp "A grade de ícones no Noite Pastel, o tema padrão")
![O cartão de título de Super Mario 3D Land na tela inferior: a arte do jogo pela tela com o logo na frente.](../../site/assets/screenshots/game-art-bottom.webp "O cartão de título de um jogo selecionado na outra tela")

- **Tamanho:** **Tamanho dos ícones** (de 5 a 9 na largura), ou **Linhas de ícones** fixas de 1 a 5 (1 a 3 na tela inferior). <kbd>L1</kbd> / <kbd>R1</kbd> mudam o tamanho na própria grade.
- **Rolagem** para o lado, por páginas, ou para cima e para baixo; além do arredondamento dos ícones (de Anguloso a Círculo, mostrado ao vivo; um bloco pode ter o próprio, veja [Cantos](controls.md#corners)), o espaço entre os ícones e os nomes sob eles.
- **Pastas** suas: <kbd>Y</kbd> em um bloco › **Editar** › **Organizar** › **Mover para a pasta…**. As pastas abrem como pop-up ou página inteira, e você pode [personalizar cada uma](#folder-design). <kbd>Y</kbd> levanta um bloco onde ele está, com **Abrir** e **Editar** ao lado; segurar <kbd>Y</kbd> o pega para mover (veja [o levantar](controls.md#y-on-the-icon-grid-the-lift)).
- **Espaços vazios** ficam depois do último ícone e onde algum foi tirado. <kbd>A</kbd> ou <kbd>Y</kbd> em um deles abre um cartãozinho com o Pip (Novo ›, Ordenar ›, Buscar, Editar grade ›, Configurações) para criar uma pasta ou adicionar algo ali mesmo, e ícones movidos podem ser soltos neles. <kbd>Start</kbd> › **Ordenar** › **Início: fechar os vazios** (ou <kbd>Y</kbd> em um espaço vazio › **Ordenar ›** › **Arrumar**) os fecha. Veja [Controles](controls.md#empty-spots).
- **A outra tela** mostra um destaque do bloco selecionado, ou os detalhes clássicos. Um jogo selecionado ganha um cartão de título, como os banners do menu do 3DS.
- <kbd>X</kbd> **troca as telas** aqui e na Órbita (Destaque, Carrossel, Palco e Biblioteca o usam para outra coisa, abaixo; os outros inícios fazem busca). Para o <kbd>X</kbd> sempre buscar, ou sempre trocar, use **Configurações › Controles**.

<details>
<summary>O que há no cartão de título de um jogo</summary>

A arte do jogo cobre a tela inteira: a arte principal, se houver, senão uma tela de título ou captura da jogabilidade, senão a capa, recortada na parte mais movimentada da imagem. O logo surge e balança com um brilho de vez em quando, e uma linha discreta de informações (sistema, ano, gênero, nota) e algumas linhas da descrição apresentam o jogo no canto inferior esquerdo. Só o status de jogo continua com um selo.

</details>

### Órbita

A Órbita é o início próprio do Tandem: seus sistemas, depois suas coleções, depois os apps do Tandem andam em um anel de ícones redondos na parte de baixo da tela superior, como planetas vistos um pouco de cima.

- **A órbita.** As esferas andam em um anel de brilho suave visto em perspectiva. A esfera selecionada fica na frente, mais baixa e maior, com o nome e uma linha sobre ela embaixo (“132 jogos · 3 jogando”); as outras ficam menores e mais escuras conforme vão para o fundo, e o anel ganha a cor da esfera selecionada. Segurar <kbd>◀</kbd> ou <kbd>▶</kbd> gira tudo em um deslizar contínuo.
- **As capas.** Dentro do anel, os jogos do sistema ou da coleção selecionada ficam em uma fileira de capas sobre um chão iluminado: o que você jogou por último no meio e maior, depois os mais recentes e mais jogados, menores e um pouco virados. O nome sob a órbita acompanha o cursor, então em uma capa ele nomeia aquele jogo. A esfera **Todos os apps** mostra os apps do seu dock, e os apps do próprio Tandem (Galeria, Diário…) mostram o que são.
- **O cartão Continuar**, separado à esquerda das capas, guarda o jogo em execução agora, com o rótulo **Retomar** (ele muda assim que um jogo abre ou fecha), ou senão o último jogo que você jogou em qualquer lugar.
- **O dock**, uma fileira discreta de ícones redondos de apps sob a órbita, acende quando você desce até ele; o ícone selecionado mostra o nome.

| Aperte | Na órbita | Nas capas, no cartão Continuar ou no dock |
| --- | --- | --- |
| <kbd>◀</kbd> / <kbd>▶</kbd> (ou o analógico esquerdo) | Girar a órbita; segure para passar rápido | Andar (<kbd>◀</kbd> a partir da capa mais à esquerda chega ao cartão Continuar) |
| <kbd>▲</kbd> / <kbd>▼</kbd> | <kbd>▲</kbd> para as capas (ou o cartão Continuar), <kbd>▼</kbd> para o dock | Voltar à órbita |
| <kbd>A</kbd> | Abrir o sistema, a coleção ou o app | Jogar o jogo (um em execução volta de onde está), abrir o app |
| <kbd>B</kbd> | Voltar à primeira esfera | Voltar à órbita |
| <kbd>Y</kbd> | O menu de exibição do sistema ou da coleção | O menu do jogo, ou as opções do app. Em um jogo ainda em execução, aperte duas vezes para fechá-lo (um toque longo no cartão Continuar abre o menu do jogo) |
| <kbd>L1</kbd> / <kbd>R1</kbd> | Girar o anel uma esfera | O mesmo, e voltar à órbita |
| <kbd>L2</kbd> / <kbd>R2</kbd> | Pular para o primeiro sistema, coleção ou app anterior ou seguinte | <kbd>L2</kbd> uma página acima, <kbd>R2</kbd> o painel lateral |
| <kbd>X</kbd> | Trocar as duas telas (como na grade de ícones; **Configurações › Controles › Botão X** muda isso) | |

<kbd>Start</kbd>, o painel rápido (segure <kbd>Start</kbd>) e o painel lateral (<kbd>R2</kbd> fora do anel) funcionam como em todo início. A outra tela mostra o sistema, a coleção ou o jogo selecionado como de costume (**Configurações › Duas telas › Outra tela**).

**Configurações da Órbita.** Duas linhas em **Configurações › Início e layout › Tela inicial** a moldam enquanto a Órbita está em uso: **O que a órbita leva** (sistemas, coleções e apps; sistemas e coleções; ou só sistemas) e **Cartão Continuar**.

<details>
<summary>Toque, jogos ocultos e Reduzir animações</summary>

- **Pelo toque:** arraste a órbita para girá-la (um peteleco rápido a leva mais longe), toque em uma esfera para trazê-la à frente e toque na da frente para abrir. Um toque longo faz o que o <kbd>Y</kbd> faz.
- **Jogos e sistemas ocultos** ficam fora da órbita e do leque, a menos que os jogos ocultos estejam sendo mostrados.
- **Com Reduzir animações** a órbita vai direto a cada esfera, sem girar.

</details>

### Destaque

O Destaque é o início tranquilo, com o jogo em primeiro lugar: a arte do jogo selecionado enche a tela, e um trilho de capas permite escolher o próximo.

- **A arte** é a arte principal do jogo, senão uma captura de tela, senão a capa desfocada. Ela aparece inteira acima do texto e se dissolve suavemente no fundo do tema sob o trilho.
- **O trilho** de capas desce por um lado, com o jogo selecionado um pouco acima do meio, uma vez e meia maior que os outros e contornado, o nome inteiro embaixo (em duas linhas quando é longo), os próximos abaixo dele e o nome do grupo acima (um sistema, uma coleção ou Apps). Todas as capas de um grupo têm o mesmo formato, então o trilho é uma coluna uniforme.
- **O lado do jogo** ocupa o resto da tela. O logo (ou o nome) fica sobre a arte com até três capturas de tela ao lado. Embaixo, o texto fica direto sobre a arte, que escurece e se dissolve suavemente no fundo do tema a partir de um pouco acima de onde ele começa (em um tema claro, ela clareia), para continuar fácil de ler sobre qualquer imagem: uma linha discreta de informações (sistema, ano, nota), a história com os **detalhes** ao lado (os gêneros, desenvolvedora, distribuidora, jogadores, cada um por extenso) e o que você jogou dele: tempo, última vez, sessões, status e conquistas, o que houver. Os botões e o tempo de jogo sempre cabem; uma história longa cede linhas a eles. Um jogo sem história diz como conseguir uma.
- **A tela inferior** também é do jogo: a arte dele enche a tela, com o logo, uma linha de informações, o tempo de jogo e a descrição.

![O Destaque em Blue Prince, no grupo PC: o trilho de capas à esquerda com a selecionada grande e nomeada, a arte atrás e, sobre a própria arte, o logo, duas capturas de tela, uma linha de informações, história, detalhes e tempo de jogo.](../../site/assets/screenshots/guide/spotlight-layout.webp "Destaque")

<kbd>L1</kbd> / <kbd>R1</kbd> passam pelos grupos: cada sistema com jogos, depois as coleções (Jogados recentemente, com o último jogo que você jogou no topo, Favoritos, Mais jogados e as suas), depois Apps, os do Tandem e os do seu dock. Um jogo ainda aberto tem um ponto verde-menta na capa e diz Retomar.

| Aperte | O que faz |
| --- | --- |
| <kbd>▲</kbd> / <kbd>▼</kbd> | Andar pelo trilho; segure para passar rápido (acelera quanto mais você segura). Com a história aberta, rola a história |
| <kbd>A</kbd> | Jogar o jogo (ou Retomar), abrir o app |
| <kbd>Y</kbd> | O menu do jogo, ou as opções do app |
| <kbd>X</kbd> | A história inteira, com rolagem; <kbd>X</kbd> de novo (ou <kbd>B</kbd>) a fecha |
| <kbd>R3</kbd> | A história inteira em um leitor próprio (veja [Histórias longas](controls.md#long-stories)) |
| <kbd>▶</kbd> (<kbd>◀</kbd> com o trilho à direita) | Só a arte: o trilho e o painel somem; qualquer botão os traz de volta |
| <kbd>L1</kbd> / <kbd>R1</kbd> | O grupo anterior ou seguinte, a partir do topo |
| <kbd>B</kbd> | Voltar ao topo do trilho; do topo, voltar a Jogados recentemente |

**Configurações do Destaque.** Três linhas em **Configurações › Início e layout › Tela inicial** o moldam enquanto o Destaque está em uso:

- **Trilho do Destaque:** esquerda ou direita; o layout inteiro se espelha.
- **Fundo do Destaque:** a arte, a capa desfocada, ou só a cor do tema.
- **Movimento do Destaque:** a arte flutua e se aproxima bem devagar (nunca com **Reduzir animações**).

<details>
<summary>A história que rola, o toque e o botão X</summary>

- **Uma história longa rola sozinha:** pare no jogo por uns dois segundos e ela desliza devagar até o fim, espera e volta ao topo. Qualquer botão a interrompe; com **Reduzir animações** ela fica parada (o <kbd>X</kbd> ainda abre tudo).
- **Pelo toque:** toque em uma capa para selecioná-la e toque de novo para jogar; arraste o trilho para rolar (um peteleco o leva mais longe); um toque longo faz o que o <kbd>Y</kbd> faz. Toque no nome ou na história do jogo para abrir ou fechar a história, e toque na arte para ver só a arte.
- **A configuração do botão X:** se você definir **Configurações › Controles › Botão X** para trocar em todo lugar ou para buscar, o <kbd>X</kbd> faz isso aqui também, e a história se abre pelo toque.

</details>

### Palco

O Palco é horizontal nos dois sentidos: cada grupo é uma página própria, e cada página é uma fileira de capas.

- **As páginas:** Continuar (o jogo em execução agora e os últimos que você jogou) primeiro, depois cada sistema com jogos, cada coleção e os apps. <kbd>L1</kbd> / <kbd>R1</kbd> deslizam a página inteira para fora no sentido que você apertou e trazem a seguinte, parando no jogo em que você estava ali por último (senão no último que jogou, senão no primeiro).
- **A fileira** de capas corre pela base: a selecionada é maior e contornada na cor do cursor, um jogo em execução leva um ponto verde-menta e, depois de um terço do caminho, a fileira rola para o cursor ficar parado. A fileira de um sistema ou coleção termina com **Ver tudo**, que o abre.
- **O jogo** toma conta do fundo (a arte principal, em movimento lento se **Arte em movimento** estiver ativada, subindo até debaixo da barra superior), com o logo, uma linha de informações, a história e o tempo de jogo acima da fileira. Quando o espaço é curto (capas grandes), a história cede primeiro e depois o logo encolhe; o tempo de jogo sempre aparece. Uma história maior que suas linhas rola sozinha quando você para no jogo, e <kbd>R3</kbd> ou um toque nela mostra tudo (veja [Histórias longas](controls.md#long-stories)).
- **A faixa** de nomes curtos no topo mostra onde você está entre as páginas; o nome e o tamanho do grupo ficam embaixo à esquerda, e o que <kbd>A</kbd> e <kbd>Y</kbd> fazem, embaixo à direita.
- **A tela inferior** mostra o jogo como em todo layout; ao virar a página, ela mostra antes, por um instante, o cartão do grupo.

![O Palco na página do Nintendo 3DS: a faixa de grupos no topo, o logo e as informações de Captain Toad: Treasure Tracker sobre a arte, uma fileira de capas de 3DS, e A Jogar, Y Opções, X Buscar.](../../site/assets/screenshots/guide/stage.webp "Palco")

![Buscar na página do Nintendo 3DS no Palco: “mar” digitado no teclado do direcional, 16 jogos do Mario encontrados, A Ir até ele.](../../site/assets/screenshots/guide/stage-find.webp "X no Palco: Buscar em Nintendo 3DS")

| Aperte | O que faz |
| --- | --- |
| <kbd>◀</kbd> / <kbd>▶</kbd> | Andar pela fileira; segure para passar rápido (mais rápido quanto mais você segura). Para nas pontas |
| <kbd>L1</kbd> / <kbd>R1</kbd> | A página anterior ou seguinte, dando a volta, de qualquer lugar do início |
| <kbd>L2</kbd> / <kbd>R2</kbd> | A letra anterior ou seguinte na fileira (em uma fileira curta, a primeira ou a última capa) |
| <kbd>▲</kbd> | Para a faixa: <kbd>◀</kbd> / <kbd>▶</kbd> viram as páginas ali, <kbd>A</kbd> ou <kbd>▼</kbd> volta para baixo; <kbd>▲</kbd> de novo chega à barra superior |
| <kbd>▼</kbd> | O dock |
| <kbd>A</kbd> | Jogar (ou Retomar), abrir **Ver tudo** ou o app |
| <kbd>Y</kbd> | O menu do jogo; em um jogo em execução, aperte duas vezes para fechá-lo |
| <kbd>B</kbd> | Voltar à primeira capa; dali, para Continuar |
| <kbd>Select</kbd> | Surpreenda-me: desliza até a página do jogo e para nele |
| <kbd>X</kbd> | **Buscar** nesta página: o teclado de busca e os filtros só sobre os jogos desta página; <kbd>A</kbd> em um resultado vai até ele aqui em vez de iniciá-lo (com **Configurações › Controles › Botão X** em **Trocar em todo lugar**, ele troca as telas) |

**Configurações do Palco.** Três linhas em **Configurações › Início e layout › Tela inicial** o moldam enquanto o Palco está em uso: **O que o Palco leva** (sistemas, coleções e apps; sistemas e coleções; ou só sistemas), **Tamanho das capas** (pequeno, médio, grande; <kbd>L2</kbd> / <kbd>R2</kbd> enquanto experimenta layouts pelo <kbd>Start</kbd>) e **Fundo do Palco** (a arte, a capa desfocada, ou a cor do tema). Pelo toque, arraste para o lado para virar a página, toque em uma capa para selecioná-la e de novo para jogar, e toque em um nome da faixa para ir até lá. Com **Reduzir animações** as páginas se dissolvem uma na outra em vez de deslizar.

### Carrossel

O Carrossel é o cinema: um jogo por vez. A arte principal enche a tela, a caixa fica no meio de um rolo giratório de caixas, e o logo e as informações ficam embaixo.

- **Rolos, não pastas.** O rolo é sempre de jogos. <kbd>L1</kbd> / <kbd>R1</kbd> o giram para o próximo rolo, nomeado na faixa acima: **Recentes** (os jogos que você jogou por último), **Todos os jogos**, cada sistema e depois cada coleção. Um rolo novo começa no primeiro jogo. Toque em um nome da faixa para ir até lá.
- **O verso da caixa.** <kbd>X</kbd> vira a caixa: a história, o ano, o criador, os gêneros e os jogadores, duas capturas de tela e o que você jogou dele. <kbd>X</kbd> ou <kbd>B</kbd> a desvira; passar para outro jogo também. Uma história longa rola sozinha no verso, e <kbd>R3</kbd> ou um toque nela mostra tudo.
- <kbd>A</kbd> joga, <kbd>Y</kbd> abre as opções do jogo, <kbd>▼</kbd> chega ao dock.

![O Carrossel no rolo Recentes: a caixa de Mario Kart 8 no meio, as caixas dos lados se virando para trás, a arte atrás, os rolos Recentes, Todos os jogos e os sistemas em cima, o logo e as informações embaixo.](../../site/assets/screenshots/guide/carousel.webp "Carrossel")

![O Carrossel com a caixa virada: o nome, as informações, a história, uma captura de tela e o tempo de jogo no verso, e X Frente.](../../site/assets/screenshots/guide/carousel-back.webp "O verso da caixa")

### Biblioteca

A Biblioteca é a exibição avançada, para coleções grandes: todos os jogos em uma lista, filtrada e ordenada do seu jeito. (Este layout do início já se chamou Lista; **Lista** continua sendo uma das exibições dentro de um sistema ou coleção.)

- **Filtros** no topo: sistema, gênero, década, nota, status, jogados e favoritos. <kbd>▲</kbd> a partir do primeiro jogo chega a eles; <kbd>A</kbd> em um deles lista os valores. São os mesmos filtros da busca, então o que você define aqui fica definido lá também.
- **Ordens**: <kbd>L1</kbd> / <kbd>R1</kbd> passam por nome, jogados recentemente, mais jogados, ano, nota, adicionados recentemente e sistema. O valor no fim de cada linha acompanha a ordem: tempo de jogo, quando você jogou por último, o ano ou a nota.
- <kbd>L2</kbd> / <kbd>R2</kbd> pulam para a letra anterior ou seguinte (por nome; de dez em dez jogos nas outras ordens). <kbd>X</kbd> digita para achar um jogo entre os mostrados, e <kbd>A</kbd> em um resultado vai até ele na lista.
- **O painel** ao lado da lista mostra o jogo selecionado: a arte e o logo, o sistema, o ano, o criador, os gêneros e os jogadores, a história (rolando sozinha quando é longa; <kbd>R3</kbd> ou um toque mostra tudo) e o que você jogou dele.

![A Biblioteca na ordem de mais jogados: 192 jogos, os filtros, uma lista de jogos em que cada um termina com o tempo de jogo, e a arte, as informações e a história de Chants of Sennaar ao lado.](../../site/assets/screenshots/guide/library.webp "Biblioteca")

### Console

O Console é um painel. Abas no topo nomeiam as seções do início: **Continuar**, **Sistemas** e **Coleções**. O jogo ou sistema selecionado fala por si: a arte principal enche a tela atrás, o sistema de um jogo fica ao lado das abas com um ponto na cor dele (Super Nintendo), e o logo ou o nome aparece grande sobre uma linha de informações. Aqui não tem história: <kbd>R3</kbd> mostra tudo, e com duas telas ela aparece nos detalhes da outra.

- **Uma fileira por aba** corre pela base. Em Continuar, os últimos jogos que você jogou, do mais novo ao mais antigo, todas as capas do mesmo tamanho (só a selecionada cresce); em Sistemas e Coleções, cada um é um bloco na sua cor com um leque das capas.
- <kbd>L1</kbd> / <kbd>R1</kbd> vão para a aba anterior ou seguinte, de qualquer lugar do início. <kbd>◀</kbd> / <kbd>▶</kbd> andam pela fileira e seguem para a próxima aba depois do fim, então só o direcional alcança tudo.
- Toque em uma aba para ir até ela; um jogo ainda aberto tem um ponto verde-menta.

**Um jogo ainda em execução** recebe você. Voltar ao Tandem cai no cartão dele, o primeiro em Continuar (ou o primeiro em Recentes no mundo do sistema dele, quando esse mundo está aberto), e ele mostra que está vivo: um ponto verde-menta pulsando no cartão e ao lado da aba Continuar e, no lugar das informações, **Jogando agora** com o tempo desde que foi aberto, contando, e o emulador em que roda. Embaixo ficam os dois botões: <kbd>A</kbd> **Retomar** o traz de volta direto, <kbd>Y</kbd> **Fechar jogo** o fecha. Fechar pergunta uma vez, no próprio botão: o primeiro <kbd>Y</kbd> o transforma em **De novo para fechar** com uma linha que se esgota em quatro segundos, e o cartão diz **Fechar?**; um segundo <kbd>Y</kbd> nesse tempo fecha o jogo, qualquer outra coisa o deixa como está. Os dois botões podem ser tocados. Um toque longo no cartão abre as opções do jogo (com **Fechar jogo** abaixo de Retomar), nunca fecha. A tela inferior mostra o mesmo: a imagem do jogo com **Jogando** e o tempo, e <kbd>Y</kbd> Fechar, que pergunta do mesmo jeito.

![O Console com Pokémon Emerald ainda em execução: Jogando agora, 4:53 nesta sessão no RetroArch, A Retomar e Y Fechar jogo na área principal, um ponto ao lado de Continuar e ▶ 1 aberto na barra superior.](../../site/assets/screenshots/guide/console-running.webp "Um jogo ainda em execução")

**Mundos dos sistemas.** <kbd>A</kbd> em um sistema transforma o Console inteiro no mundo daquele sistema: o chão ganha a cor do sistema, a arte enche o fundo, o logo (ou o nome) encabeça a tela, e as abas passam a ser as dele: **Recentes**, **Mais jogados**, **Todos os jogos** e **Mais** (as pastas dele, **Opções do sistema** com o emulador, e **Todos os jogos, como uma página**). <kbd>L1</kbd> / <kbd>R1</kbd> passam por elas, <kbd>B</kbd> volta a Sistemas no mesmo sistema. Um mundo abre em **Recentes** assim que você jogou algo ali; **Configurações › Início e layout › Como os jogos aparecem › Sistemas abrem em** troca para **Todos os jogos**, ou **Onde parei** (a aba onde você estava da última vez). Continuar fica no próprio Console, com todos os sistemas. Para abrir os sistemas como página, defina **Pastas abrem como** com outra exibição enquanto o Console for o seu layout.

![O mundo do Nintendo 3DS no Console: o nome no topo, as abas Recentes, Mais jogados, Todos os jogos e Mais, o logo e as informações de Captain Toad: Treasure Tracker sobre a arte, uma fileira de capas de 3DS, e B Sistemas.](../../site/assets/screenshots/guide/console-world.webp "O mundo de um sistema")

![O Console em Continuar: as abas no topo, o logo e as informações de Captain Toad: Treasure Tracker sobre a arte, uma fileira de jogos recentes do 3DS, Wii U, PC e DS, todas as capas do mesmo tamanho, e o dock.](../../site/assets/screenshots/guide/console.webp "Console")

### Design de pasta

Dê a qualquer pasta, sistema, coleção ou gênero da grade de ícones um visual próprio: <kbd>Y</kbd> nele › **Editar** › **Aparência**, depois **Arte**, **Cor**, **Arte principal** ou **Logo**. Cada um abre o estúdio de arte direto naquela página; **Cartão do nome**, **Formato**, **Cantos** e **Moldura da capa** mudam ali mesmo na tela de edição (veja [Controles](controls.md#the-edit-screen)).

1. As páginas do estúdio (**Ícone**, **Cor**, **Arte principal**, **Título**) ficam como abas no topo; <kbd>L1</kbd> / <kbd>R1</kbd> deslizam de uma para a outra.
2. **Enviar a sua própria** vem primeiro, um cartão na largura da página com todos os tipos de imagem aceitos e os tamanhos; depois as escolhas em grupos: o que é feito com o conteúdo da própria pasta, capas e ícones (ou arte de jogo), símbolos do Tandem, emoji e as suas imagens.
3. Selecione uma escolha para vê-la ao lado da grade e na outra tela; <kbd>A</kbd> a mantém e leva você de volta à tela de edição, <kbd>B</kbd> volta sem mudar nada. Cada escolha é salva assim que é feita.

| Parte | Escolhas |
| --- | --- |
| Ícone | **Tema** (a arte do pacote, senão a arte desenhada do Tandem), para um sistema um dos [conjuntos do Tandem](#art-sets), uma imagem baixada **Da web** ([Arte dos sistemas](scraping.md#system-art)), a capa de um jogo ou o ícone de um app de dentro, um **Mosaico** de quatro capas, um **Leque** de três, um visual de **Gênero** (o símbolo dele em um selo sobre um leque de capas), um dos símbolos do Tandem ou um emoji sobre a cor da pasta, ou uma imagem |
| Cor | **Tema**, **Da arte** (a cor principal da imagem do ícone), ou uma amostra. Ela colore o bloco, o anel do cursor e a varredura na outra tela |
| Arte principal | **Tema** (a arte principal do pacote; uma pasta de jogos usa a do jogo favorito ou mais jogado), para um sistema a arte principal de um conjunto do Tandem ou um fundo ou foto baixados, a arte principal de um jogo, uma imagem, uma **Varredura de cores**, ou uma **Parede de capas** (fileiras das capas de dentro passando devagar) |
| Título | **Tema** (o logo do pacote, senão o ícone), para um sistema o logo de um conjunto do Tandem ou um logo baixado, o nome como texto em três pesos e três tamanhos, o logo de um jogo, ou uma imagem |
| Formato | O da grade, um quadrado arredondado ou um círculo |
| Cantos | **Grade** (arredondamento dos ícones), ou o próprio deste bloco, de quadrado a redondo. Veja [Cantos](controls.md#corners) |
| Moldura da capa | Se a capa de um jogo usada como ícone veste a moldura de capa do tema (quando o tema tem molduras) |

**Redefinir aparência** recoloca tudo, e Desfazer na mensagem reverte isso. Apps, jogos e os apps do próprio Tandem também têm **Formato** e **Cantos**.

**As suas imagens** vêm de `ROMs/tandem/art/` (e de uma pasta abaixo), ou **Enviar a sua própria** abre o seletor do sistema e copia a imagem para `ROMs/tandem/art/folders/`:

- PNG, JPEG, WebP e HEIC de até 24 MB. Elas são reduzidas ao entrar (768 pixels no lado maior para um ícone ou logo, 1920 para uma arte principal) e salvas como PNG (ícones, logos) ou JPEG (artes principais).
- **GIF e WebP animado se mexem.** Até 8 MB e 1024 pixels no lado maior, mantidos como são. Eles tocam no bloco só enquanto ele está na tela e o Tandem está na frente, nunca enquanto um jogo roda, nunca com Reduzir animações, e param no quadro atual quando ninguém toca no Tandem há meio minuto. **Configurações › Início e layout › Formato da grade › Ícones animados**: **Sempre**, **Enquanto selecionado** (só o bloco em que o cursor está) ou **Desativado**. Uma imagem animada como arte principal ou logo mostra o primeiro quadro.

Capas, mosaicos e imagens sempre aparecem inteiros dentro do bloco, sobre a cor da pasta, e um círculo deixa folga para nada ser cortado.

<details>
<summary>Onde um visual de pasta fica guardado, e as pastas sem um</summary>

- O visual fica guardado com a pasta nas configurações da grade de ícones do Tandem, então continua quando você renomeia a pasta; excluir uma pasta exclui o visual dela.
- Uma pasta nova criada a partir de um jogo começa com a capa dele (um favorito ou o mais jogado, se você a criou a partir de um sistema) e a cor da capa.
- Sem um visual próprio, as pastas seguem o tema. Quando o pacote de tema não tem arte para as pastas embutidas (**Apps**, **Jogos Android**, **Emuladores**, ou qualquer pasta só com apps), o próprio Tandem as desenha nas cores do tema: um símbolo em um bloco de dois tons e, na outra tela, uma varredura de cores com o símbolo e o cartão do nome. A arte do pacote para elas sempre vem primeiro, e trocar de tema as repinta na hora.

</details>

## Pacotes de tema

Um pacote de tema é uma pasta com um `theme.json` e, se quiser, papéis de parede e arte para cada sistema (ícone, arte principal e logo). O Tandem lê pacotes de `ROMs/tandem/themes/`, e também entende os pacotes feitos para alguns outros launchers de Android, lendo-os no lugar sem alterá-los.

**Como adicionar pacotes.** **Gerenciar pacotes** no app Temas mostra cada pacote como um cartão com uma prévia ao vivo e o autor, dois por linha. Três botões acima deles adicionam pacotes:

- **Importar uma pasta** ou **Importar um .zip**: o pacote é copiado para `ROMs/tandem/themes/<name>/`.
- **Procurar de novo**: lê a pasta de temas outra vez.

**Como usar um pacote.** <kbd>A</kbd> em um pacote oferece:

- **Usar este tema:** as cores, os papéis de parede, os ícones, as artes principais e os logos dele, e a música e os sons, se houver.
- **Usar os ícones dele com o meu tema:** mantenha o seu tema e pegue emprestada a arte do pacote.
- **O que ele traz:** um selo para cada parte (**Cores**, **Papel de parede**, **Ícones de sistemas**, **Banners e logos**, **Molduras de capa**, **Música** e **Sons**), marcado enquanto está ativado; <kbd>A</kbd> alterna um deles.

Um tema do Cocoon traz os pacotes de música e de sons para os quais aponta em `ROMs/assets/music` e `ROMs/assets/sounds` (os `asset_refs` dele), então eles tocam junto também.

> [!NOTE]
> O Tandem não baixa nada para Gerenciar pacotes; só [Obter um visual](#sharing-looks) lê a galeria da comunidade. Os pacotes pertencem aos autores: mantenha os nomes e os créditos deles, e compartilhe do jeito que o autor pedir.

Vai fazer o seu próprio pacote? [O formato de tema](../../../THEMES.md) documenta cada chave do `theme.json` e a estrutura de pastas.

## Pacotes de ícones de apps

O Tandem também veste pacotes de ícones do Android: os grátis e os pagos feitos para Nova, Lawnchair e outros launchers, da Play Store, do F-Droid ou do GitHub. Instale um e escolha em **Configurações › Aparência › Ícones de apps › Pacote de ícones**. Todos os ícones de apps do Android mudam: o dock, Todos os apps, a grade de ícones, Jogos Android e o Companheiro.

- **Os apps que o pacote não cobre** ficam com o próprio ícone. Ligue **Vestir os outros apps** e eles ganham o fundo, a máscara e a moldura do pacote, se ele tiver.
- **A sua imagem vem primeiro.** Um ícone que você escolheu para um app (**Escolher ícone** no menu dele) aparece no lugar do ícone do pacote.
- **Ícones de sistemas são outra coisa.** Os pacotes de tema e **Ícones de** vestem os seus sistemas; um pacote de ícones só veste apps do Android.
- **Nenhum** devolve a cada app o ícone de sempre. Um app novo, ou uma atualização do pacote, aparece sozinho.
- O pacote é uma configuração deste portátil: nunca entra num visual que você compartilha.

## Meus setups

Um setup é a sua tela inicial inteira salva com um nome, para voltar a ela com um botão. A galeria **Meus setups** em **Configurações › Aparência** (abaixo dos pacotes de tema) tem três tipos de card, cada um uma miniatura viva da tela inicial que ele traz, no tema dela:

- **Salvar este setup** guarda a tela inicial do jeito que está: o layout, o tema e todas as configurações de aparência, os papéis de parede, os ícones (arte dos sistemas e pacote de ícones de apps), o estilo da outra tela, o dock (os apps e se aparece) e os widgets. Dê um nome ou fique com o sugerido.
- **Seus setups.** O <kbd>A</kbd> veste; o <kbd>A</kbd> de novo volta a como era. Segure o <kbd>A</kbd> para salvar por cima ou remover. Um pontinho marca o que está em uso.
- **Pontos de partida**: as quatro telas iniciais da boas-vindas, aqui quando quiser. O <kbd>A</kbd> veste um, o <kbd>A</kbd> de novo desfaz.

Vestir um setup nunca mexe nos seus jogos, botões, no papel das telas, nos sons nem na música. O Tandem faz antes um backup automático. Os setups ficam no portátil (`setups.json`) e não vão num visual compartilhado. A busca encontra cada um pelo nome.

## Compartilhar visuais

O seu visual é tudo o que está acima junto: o tema e as cores dele, a sua cor de destaque e o cursor, as imagens de
papel de parede, os ícones de sistemas e coleções, o layout do início, as animações e o pacote de sons.
**Configurações › Aparência › Compartilhar** junta tudo em um arquivo `.tandem` que qualquer pessoa pode usar, e
pega os de outras pessoas.

**Compartilhar meu visual.** Dê um **Nome** e, se quiser, **Criado por** e uma **Descrição**. Depois:

- **Salvar em meus visuais** grava `ROMs/tandem/looks/<name>.tandem`; **Salvar em outro lugar…** escolhe um local com o
  seletor de arquivos. Envie o arquivo como quiser: funciona offline.
- **Mostrar QR na outra tela** põe um QR code na tela inferior. A câmera de um celular abre a página do visual, que tem
  **Open in Tandem**. Um QR code precisa de um link, então funciona para visuais da galeria; para o seu, compartilhe-o
  na galeria primeiro.
- **Compartilhar na galeria** salva o arquivo e abre no navegador o formulário de envio da galeria, com o nome
  preenchido. Anexe o arquivo ali. Você só precisa de uma conta do GitHub para isso.

O que entra é só a aparência do Tandem. **Nunca** os seus jogos ou os nomes deles, tempo de jogo, saves, jogos ocultos,
seu PIN, contas e chaves, ou caminhos de pastas. As imagens são recodificadas, o que descarta os detalhes escondidos
nelas (como onde uma foto foi tirada). Papéis de parede em vídeo ficam no seu portátil, assim como as suas músicas e os
sons gravados.

**Obter um visual.** Três blocos vêm primeiro: **De um arquivo** (um arquivo `.tandem` que você tem), **De um link** (um
endereço na web) e **Buscar**. Abaixo fica a **Galeria da comunidade**: visuais compartilhados por outros jogadores,
como cartões com etiquetas para filtrar. <kbd>A</kbd> em um visual mostra um cartão de prévia: a imagem, o nome, quem
fez, as cores e o que ele muda. Nada muda até **Usar este visual**. Depois:

- o visual é instalado como um pacote de tema (aparece em **Gerenciar pacotes**) e as configurações dele entram em
  vigor; os seus jogos, botões, contas e telas ficam como estão;
- a mensagem que avisa isso tem **Desfazer** (<kbd>Select</kbd>), e **Recolocar meu visual antigo** fica no topo de
  Obter um visual até o Tandem reiniciar;
- o Tandem faz antes um backup automático, então **Configurações › Jogo e sistema › Seus dados › Restaurar** também
  pode trazer de volta o visual anterior.

Abrir **Obter um visual** é o único momento em que o Tandem lê a galeria, e o modo privado a mantém offline (um arquivo
que você escolhe ainda funciona). Veja [Privacidade](privacy.md).

**Visuais do Tandem.** «Obter um visual» agora é o primeiro card de **Configurações › Aparência**. Enquanto a galeria da comunidade estiver vazia (ou o Tandem offline), a página mostra seis visuais feitos pelo próprio Tandem: **Noite de bala**, **Fliperama neon**, **Tarde de papel**, **Meia-noite mono**, **Piquenique de pixels** e **Vidro estrelado**, cada um em miniatura viva com as cores dele. O <kbd>A</kbd> veste na hora nas duas telas (tema, destaque, papéis de parede, conjunto de arte, estilo de ícones, cursor e superfície); o <kbd>A</kbd> de novo tira e devolve o que você tinha. Nada é baixado.

<details>
<summary>A galeria, e as verificações pelas quais todo visual passa</summary>

A galeria é um repositório público no GitHub, [ZahakJ/tandem-gallery](https://github.com/ZahakJ/tandem-gallery): não é
preciso conta para navegar ou baixar. Todo visual ali foi verificado por um robô e olhado por um mantenedor: só arte
original ou devidamente licenciada, nada de jogos comerciais, próprio para toda a família. O Tandem confere cada
download com a soma de verificação da galeria antes de usá-lo.

Seja qual for a origem, um arquivo de visual é verificado antes de a prévia aparecer: no máximo 24 MB, só os arquivos
que um visual pode ter (nenhum programa, nada que tente gravar fora da própria pasta) e imagens de verdade com um
tamanho razoável. Um arquivo feito por um Tandem mais novo avisa isso e pede que você atualize. Nada em um visual é
executado.

Um arquivo `.tandem` é um zip de pacote de tema, então **Gerenciar pacotes › Importar um .zip** também instala um como
um tema comum. O formato está em [o formato de tema](../../../THEMES.md#shared-looks-tandem).

</details>

## Papéis de parede

Para usar o seu próprio papel de parede, copie imagens ou vídeos para `ROMs/tandem/wallpapers/`. Eles aparecem em **Configurações › Aparência › Papel de parede** para qualquer das telas, ao lado dos fundos animados e de **Arte do jogo (desfocada)**.

Os vídeos tocam sem som e em repetição, e param sempre que o Tandem não está na tela, então nunca rodam enquanto você joga.

## Som e música

**Configurações › Som e música** define como o Tandem soa: primeiro o áudio do próprio pacote de tema, depois os sons da interface e a música.

- **Pacote de tema:** quando o seu pacote de tema traz música ou sons gravados próprios (os temas do Cocoon apontam para os deles em `ROMs/assets/music` e `ROMs/assets/sounds`), **Música do pacote de tema** e **Sons do pacote de tema** os ativam ou desativam. Os mesmos botões estão no pacote em **Gerenciar pacotes**. Enquanto estão ativados, eles tocam no lugar das escolhas abaixo.
- **Sons:** **Sons da interface** é Desativado, um dos nove pacotes do Tandem (Moderno, Divertido, Chiptune, Borbulhante, Minimalista, Estúdio, Vidro, Ar e **Thock**: thocks de teclado graves e abafados, com um baque sob cada som), ou **Personalizado**, que escolhe entre todos os pacotes gravados que você tem (os do Cocoon em `ROMs/assets/sounds`, ou o do próprio pacote de tema). Os sons que um pacote gravado não tem vêm do pacote do Tandem. Com a **Voz do Pip** ativada (e os sons da interface também), o Pip cantarola umas notas suaves quando tem algo a contar.
- **Música:** **Música** é Desativado, **Minhas músicas** (os seus arquivos MP3, OGG, Opus, FLAC, M4A ou WAV de `ROMs/tandem/music/`), ou uma das trilhas do próprio Tandem:
  - **Plaza** (o padrão): acordes suaves de marimba em uma figura balançada de dois compassos, um “tuc tuc”, um baixo dedilhado e vassourinhas, em si bemol a 104 BPM.
  - **Lagoon**: uma kalimba tocando os acordes em uma figura de bossa lenta e sonhadora, um baixo dedilhado, um aro marcando a clave e um chocalho, em mi bemol a 96 BPM.
  - **Terrace**: um violão de náilon dedilhado deixando cada acorde soar, um baixo redondo, um chocalho e um aro suave, em sol a 100 BPM.

  As três são bases rítmicas, como a música de espera do menu de um console: o mesmo ritmo curto em todo compasso sobre poucos acordes que mudam devagar, sem melodia, sem ornamentos e sem viradas, em repetição sem emenda. A que você escolher toca em todo lugar: na tela inicial, nas Configurações e no protetor de tela (mais baixa ali). **Passby**, um jingle curto, entra nas boas notícias (novos jogos encontrados, um novo troféu ou conquista) no máximo uma vez por minuto, seja qual for a sua escolha.

  **Volume da música** e **Próxima música** ficam logo abaixo. **Próxima música** passa para a próxima faixa por um tempo; escolher uma trilha de novo volta a ela. **Embaralhar minhas músicas** mistura as suas. A música some aos poucos quando um jogo começa e volta quando você retorna.

> [!TIP]
> Para poupar bateria, **Economia de bateria** nas Configurações rápidas (segure <kbd>Start</kbd>) para os movimentos das telas e desliga a música de uma vez só, e recoloca exatamente o que mudou quando você a desativa.

<details>
<summary>Arquivos de som e jingles</summary>

- Os nove pacotes de sons do Tandem são gerados por ele ao iniciar, então não há arquivos de som.
- Não há jingles de sistemas nem de jogos: um jogo começa com o som de início do pacote de sons que está tocando.

</details>
