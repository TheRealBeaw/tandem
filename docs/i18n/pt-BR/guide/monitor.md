# Tandem Monitor

O **Tandem Monitor** mostra como um jogo roda de verdade: a taxa de quadros que chegou à tela, o quanto ela é regular e o que
segura o jogo. Ele aparece na tela inferior enquanto você joga, é o que o botão do meio do Thor (ou [qualquer botão que você escolher](#opening-it-with-any-button)) abre (com
os controles do próprio portátil ao lado) e também fica em **Sistema › Monitor**.

![O Tandem Monitor na tela inferior com Pokémon Emerald rodando: a capa e o título, com as etiquetas Ao vivo e Frio e o Pip no canto; 59 de 60 FPS da tela; as etiquetas Taxa de atualização 60 Hz, Desempenho Padrão e Ventoinha Inteligente; Fluido e No ritmo sobre um gráfico regular de tempos de quadro; oito cartões para tempo de quadro, 1% piores, GPU, CPU, calor, energia, memória livre e esta partida; e Companheiro, Ambas as telas e Controles embaixo.](../../site/assets/screenshots/guide/monitor-bottom.webp "O Tandem Monitor na tela inferior")

## Números honestos

O contador do próprio emulador pode contar os quadros que ele entregou, ou contar duas vezes um quadro repetido. O Tandem Monitor não pergunta ao
jogo como ele está indo; ele lê o que a tela do Android realmente mostrou.

- **FPS da tela** é o número de quadros que chegaram à tela a cada segundo, vindo do SurfaceFlinger, o registro de tela do
  próprio Android. É o mesmo número, diga o jogo ou o emulador o que disser.
- **FPS do jogo** é o número de quadros *novos* que o jogo fez. Só o jogo sabe se dois quadros na tela eram a
  mesma imagem, então isto só aparece quando o jogo avisa o Tandem: as versões do [Peanuts Native](switch.md#peanuts-native) avisam.
  Quando os dois aparecem, uma taxa da tela acima da taxa do jogo significa que alguns quadros foram mostrados duas vezes.
- **Quadros repetidos**: um emulador que apresenta cada imagem duas vezes (o Bachata rodando a 60 um jogo de 30 fps, por exemplo) mostra
  o dobro da taxa real na contagem da tela. Enquanto o Monitor está aberto em um jogo assim, o Tandem conta quantas vezes a
  imagem realmente muda (uma captura minúscula da tela na frequência em que ela se atualiza, com Shizuku ou root) e mostra isso como
  o fps do jogo quando é claramente menor que as apresentações. Uma tela parada mostra a contagem da tela.

![O monitor em árabe para um jogo fictício do Peanuts Native, disposto da direita para a esquerda: os quadros do próprio jogo, 26 de 30 por segundo, marcado como Atrasado, com as mesmas etiquetas, gráfico e cartões.](../../site/assets/screenshots/guide/monitor-peanuts-ar.webp "FPS do jogo vindo do Peanuts Native, em árabe (uma ilustração)")
- **Geração de quadros** (na versão personalizada do Peanuts Native): os quadros que ela inventa entre os do próprio jogo nunca contam como reais. O número grande
  continua sendo os quadros reais do jogo, com uma etiqueta **FG** ao lado; os inventados aparecem à parte (**+28 gerados**, **56
  exibidos com geração de quadros**), e a meta, o 1% piores, “No ritmo” e o veredito julgam sempre os quadros reais.
- **de 60** depois do número grande é a taxa que o jogo busca: o ritmo dele, não a velocidade que ele consegue agora. Um
  jogo feito para 60 que cai para 25 aparece como **25 de 60**, atrasado, nunca “25 de 30”. Veja [A meta](#the-target).
- **1% piores** é a taxa do 1% de quadros mais lentos nos últimos 20 segundos; **Pior** é o tempo de quadro mais lento
  (percentil 99). São os engasgos que você sente.

### Tempos de quadro e ritmo

O gráfico mostra os últimos três segundos, uma barra por quadro, tão larga quanto o quadro durou e tão alta quanto o tempo dele. Ele
rola suavemente em tempo real, uma fração de segundo atrás do jogo (cerca de um quarto de segundo com o Peanuts
Native, menos de um segundo com outros apps), e fica parado, esmaecido, só quando o jogo para de fazer quadros. Com o
Peanuts Native as barras são os quadros do próprio jogo; com outros apps, os quadros que a tela mostrou. O painel na
tela inferior e **Sistema › Monitor** desenham o mesmo gráfico. A linha tracejada é o ritmo do jogo. As **barras cor de pêssego** ficaram
na tela um número de atualizações diferente das demais (com o Peanuts Native: demoraram mais de 15% além da
meta): isso é judder, a sensação irregular que a média de um contador esconde. **Judder** é o quanto os tempos de quadro oscilam (em ms), com a parcela de
quadros fora do ritmo. O cartão **Ritmo** conta quadros retidos (mostrados por mais tempo que o ritmo) e engasgos (mais que o dobro
do tempo habitual).

### A meta

A meta vem do jogo, não da taxa de quadros do momento:

1. **Dita com todas as letras.** Quando o emulador informa o limite do jogo ou o intervalo de apresentação (os campos `cap_fps` ou
   `interval` do `frames.json` da versão personalizada do Peanuts Native: intervalo 1 é 60, 2 é 30), essa é a meta, na hora.
2. **Senão, ela é mantida, sobe fácil e desce difícil.** Começa na taxa da tela até 60 (o que os jogos de Switch
   e a maioria dos jogos de Android buscam). Um jogo que roda acima da meta por 2 segundos prova que ela é maior: 52 fps
   significa que ele busca 60. A meta só cai para uma **trava**: quadros reais parados em uma taxa menor, a até 5% dela na
   média, com 90% dos tempos de quadro a até 10% do ritmo dela, sem interrupção. Um jogo que nunca rodou mais rápido (Fire
   Emblem a 30) trava em 3 segundos; um que já rodou (um jogo de 60 fps, ou Mario Kart World trocando para o modo de 30 fps)
   precisa de 20 segundos assim. Um jogo sofrendo oscila, já que 25 fps em uma tela de 60 Hz são quadros de duas e três
   atualizações, então ele nunca trava e continua “de 60”.
3. **A geração de quadros** não a muda: a meta é o que os quadros *reais* buscam, julgada pelos tempos de quadro do
   próprio jogo; os quadros inventados aparecem à parte.

Outro jogo, ou quadros parados por 20 segundos (o próximo jogo carregando no mesmo emulador), fazem a meta começar de novo.

### O veredito

Uma linha abaixo do número diz o que segura o jogo, verificado nesta ordem:

| Veredito | O que significa |
| --- | --- |
| **Limitação térmica** | O Android diz que o portátil está quente, ou os clocks máximos da GPU foram cortados pelo calor. Esfriar (ventoinha em Esportivo) ajuda mais que qualquer configuração. |
| **Pressão de memória** | Apps estão esperando memória, ou quase não há memória livre. Feche o que você deixou aberto (Sistema › Memória). |
| **Compilando shaders** | O emulador está compilando shaders. Passa. |
| **Limitado pela GPU a 680 MHz** | A GPU está ocupada 90% do tempo ou mais. Uma resolução ou efeitos menores no jogo ajudam. **Com o clock preso em…** significa que a GPU roda bem abaixo da velocidade máxima: tente um modo de desempenho mais rápido. |
| **Limitado pela CPU (uma thread), núcleo 7** | Um núcleo está cheio enquanto os outros ficam ociosos: a thread principal do jogo. |
| **Limitado pela CPU (todos os núcleos)** | Todos os núcleos estão ocupados. |
| **Atrasado, com GPU e CPU sobrando** | O jogo perde o ritmo mesmo sem nada cheio: ele está esperando algo (carregamento, sincronia, o ritmo do próprio emulador). |
| **Ritmo irregular** | A taxa está boa, a cadência não. |
| **Fluido** | No ritmo, de forma regular. |

## Na tela inferior

Enquanto um jogo roda, a tela inferior é o companheiro do Tandem. Ative **Taxa de quadros ao jogar** (Configurações › Duas telas
› Tandem Monitor) para ter a taxa de quadros no próprio companheiro: no cartão Monitor dele na face do Tandem, e como uma etiqueta pequena
com um ponto que indica como vai, entre as etiquetas do jogo sobre a arte dele. Ela faz parte da tela, nunca desenhada sobre o relógio ou os
botões. Toque nela para ver o monitor inteiro, que abre como a visão Monitor do companheiro ([abaixo](#the-middle-button)).

![A arte do jogo na tela inferior com Pokémon Emerald rodando, com GBA, Jogando há 0:02:06 e uma etiqueta de 59 fps em uma linha abaixo do logo.](../../site/assets/screenshots/guide/fps-pill.webp "Taxa de quadros ao jogar")

O monitor desenha sobre outros apps, então o Tandem precisa da permissão de “sobrepor a outros apps”. Com o
[Shizuku](resume.md) rodando, o Tandem a concede a si mesmo; sem ele, o companheiro mostra o monitor na própria janela.

## O botão do meio

No Thor, o botão do meio abre o **painel do Tandem** na tela inferior, sobre qualquer coisa: em um jogo, o
**companheiro** (com o Monitor um passo lá dentro); sem jogo rodando, o companheiro também, com o Monitor, os seus apps e os botões rápidos. Aperte de novo para fechar. Toques rápidos contam um a um: três toques o deixam aberto, quatro, fechado. Segure para apagar a tela inferior, como o próprio painel da AYN faz:
o Tandem a cobre de preto, recebe os toques dela e baixa a luz de fundo; aperte mais uma vez para trazê-la de volta.
Sem o Shizuku (ou root), o Tandem não consegue trocar o modo de tela da AYN nem a luz de fundo, então só cobre a tela de preto.

O Monitor fica com o controle enquanto está aberto: o direcional move, esquerda e direita mudam uma configuração, <kbd>A</kbd> abre
ou alterna, <kbd>B</kbd> volta (e fecha na primeira página), <kbd>L1</kbd> / <kbd>R1</kbd> vão entre o
monitor e Controles, e <kbd>Y</kbd> devolve o controle ao jogo com o painel ainda aberto. O toque também funciona.

Durante um jogo, a tela inferior tem dois lugares, com duas abas no alto:

- **Jogo**: a tela inferior do próprio jogo, quando o emulador desenha uma (a segunda tela da versão personalizada do Peanuts Native, um emulador de
  3DS ou DS); senão, a arte e os detalhes do jogo.
- **Companheiro**: o cabeçalho do próprio jogo (o Pip jogando junto, o nome do jogo, há quanto tempo você joga e **Fechar
  jogo**), **Este jogo** (o Monitor, Captura, Clipe, Notas, o manual e as conquistas quando o jogo os tem,
  o Deck, a tela do próprio jogo), os seus **Apps** e os botões rápidos no pé. Cada linha é preenchida de ponta a ponta
  com blocos iguais.

O botão do meio (ou [o botão que você escolheu](#opening-it-with-any-button)) traz o companheiro de qualquer lugar, com
o controle, mesmo por cima da tela inferior de um emulador ou de um app que você abriu ali. Um cursor passeia por ele: o
direcional (ou o analógico esquerdo) move, <kbd>A</kbd> aperta, <kbd>Y</kbd> abre as opções do item sob o cursor. O botão do
meio de novo (ou <kbd>B</kbd>, **Fechar**) deixa a tela inferior como estava e devolve o controle ao jogo;
<kbd>L1</kbd> / <kbd>R1</kbd>, dos dois lados das abas, alternam entre Jogo e Companheiro.

- **Fechar jogo** fica no cabeçalho do jogo: aperte (ou <kbd>Y</kbd> no cabeçalho) e ele pergunta, **Aperte de novo para fechar**,
  com uma linha se esgotando; aperte de novo em até quatro segundos e o jogo fecha (o Forçar parada do Android, com o
  [Shizuku](resume.md)).
- **O Monitor** é o primeiro bloco de Este jogo, com a taxa de quadros nele. Ele abre sob as mesmas abas; a barra dele tem
  **Companheiro** (voltar para cá, como o <kbd>B</kbd>), **Telas** e **Controles**.
- **A fileira de apps** guarda os poucos apps que você quer ao lado de um jogo, para começar o navegador e o Discord (quando instalados).
  Eles abrem na tela inferior, ao lado do jogo. **Escolher**, o último bloco da fileira (ou <kbd>Y</kbd> na fileira), define
  quais são: até três, primeiro os da fileira, <kbd>A</kbd> adiciona ou tira um. **Todos os apps**, ao lado, lista todos:
  <kbd>A</kbd> abre um na tela inferior, <kbd>Y</kbd> o coloca na fileira. **Configurações › Duas telas › Companheiro e capturas ›
  Apps do companheiro** também os escolhe.
- **Os botões rápidos** mostram brilho, volume e Wi-Fi, cada um com o seu valor, apagados quando desligados. Brilho ou volume
  abre os **Controles** do Monitor naquele nível (as duas telas, com controles deslizantes); Wi-Fi liga e desliga.
- **Capturas**: Captura e Clipe deixam por um instante um cartãozinho com uma miniatura e para onde foi: no
  companheiro, no lugar dos botões rápidos, então não cobre nada; sobre a tela do próprio emulador, no alto, nunca na
  tela do jogo. O Clipe diz **Começando…** assim que é apertado. Com o Shizuku, a captura é copiada sem o
  aviso de área de transferência do Android na tela do jogo. **Configurações › Duas telas › Companheiro e capturas › Aviso de
  captura** desliga o cartão; aí o bloco diz **Salvo** por um instante (uma captura que falha ainda diz o motivo).
- **As Notas** são digitadas com o teclado abaixo da nota (nunca um editor em tela cheia), criadas só quando você aperta Pronto
  e percorridas com o direcional e o <kbd>A</kbd>; <kbd>B</kbd> sobe um nível.
- **O Pip** mora ali: um balanço, uma respiração, uma piscada de vez em quando, notas musicais quando o jogo roda bem. A cara dele é a do
  Monitor ([O humor do Pip](#pips-mood)): concentrado, preocupado, trêmulo ou morno quando o jogo está assim. Ele custa algumas formas na
  tela inferior, descansa quando a tela escurece e fica parado com Reduzir animações.

![A aba Companheiro com Pokémon Emerald rodando: o Pip, o nome do jogo, o tempo e Fechar jogo, o cartão do Monitor; em Este jogo, Captura, Clipe, Notas e Conquistas; em Apps, Todos os apps e Escolher; e brilho, volume e Wi-Fi embaixo.](../../site/assets/screenshots/guide/companion-panel-game.webp "O companheiro")

**Configurações › Duas telas › Companheiro e capturas › O botão do meio abre** pode fazê-lo ir direto ao Monitor.

Sobre uma versão personalizada recente do Peanuts Native, o companheiro pode guardar a segunda tela do jogo enquanto um app que você abriu está na
tela inferior, e **Jogo** a traz de volta. Um app aberto pelo companheiro aparece na tela inferior enquanto o
jogo fica com o controle; toque no app para digitar nele. Sempre que o companheiro sai ou solta o controle, o jogo o recebe
de volta; deixado parado com o controle por 90 segundos, o companheiro o devolve sozinho.

Fora de um jogo, e em uma tela só, é a janela do próprio Tandem Monitor sobre o app em primeiro plano, como abaixo.

A primeira página é o monitor: a capa e o título do jogo com algumas etiquetas (ao vivo, e o quanto o portátil está quente), a
taxa de quadros real contra a meta e se ela mantém o ritmo, os tempos de quadro com a meta e o 1% piores, o
veredito e oito cartões: tempo de quadro, 1% piores, GPU, CPU, calor, energia, memória e há quanto tempo dura esta partida. Fora de um
jogo, ela mostra o portátil: a hora e a data, a bateria, o espaço livre e há quanto tempo está ligado. O Pip fica no
canto e mostra como vai o jogo ([O humor do Pip](#pips-mood)). Ele só se mexe quando a cara muda, e nem isso
com Reduzir animações.

### O humor do Pip

O Pip muda de cara poucas vezes, e só por um motivo. A cara dele é um de quatro humores, sobre como é jogar o jogo:

| Cara | Humor | Quando |
| --- | --- | --- |
| Feliz | **Fluido** | No ritmo (93% da meta ou mais) e regular |
| Concentrado | **OK** | Um pouco atrasado: abaixo de 93% da meta |
| Preocupado | **Sofrendo** | Bem atrasado: abaixo de 80% da meta |
| Trêmulo (olhos fechados, boca tremida) | **Engasgando** | Não muito atrasado, mas dando trancos (engasgos, ou uma cadência fora do ritmo) em metade dos últimos segundos ou mais |

E mais dois: **morno** e suando quando o portátil esquenta (80 °C, ou o Android diz que está limitando; ele esfria
abaixo de 76 °C), e **sonolento** sem jogo.

A regra que o mantém calmo:

- Ele julga os **últimos 6 segundos**: o ritmo mediano (fps real sobre a meta) e a parcela de segundos com trancos.
  Um segundo lento não move a mediana; uma queda de verdade a move na hora, direto para o humor certo.
- Cada humor tem uma **folga** antes do próximo: Sofrendo começa abaixo de 80% e termina acima de 85%, OK começa abaixo de 93% e
  termina em 96%, Engasgando começa quando metade dos segundos tem trancos e termina abaixo de um quarto. Um jogo oscilando em um limite
  mantém a cara.
- Um humor novo precisa **durar 4 segundos**, e uma cara fica **pelo menos 9 segundos** antes da próxima. Acordar quando um
  jogo começa só precisa dos 4 segundos.

Assim, um jogo que cai de 60 para 25 e fica lá muda a cara do Pip uma vez, alguns segundos depois; um que oscila
entre 54 e 58 nunca muda.

A taxa de quadros nunca some de repente: quando os quadros param por um instante (uma pausa, uma tela de carregamento, um menu parado), a última
leitura fica, acinzentada, marcada como *visto por último*, enquanto o jogo estiver em primeiro plano. Quando o emulador para de informar a
contagem do próprio jogo, o último número fica alguns segundos antes de a contagem da tela assumir.

Abaixo do cabeçalho, três etiquetas (cada uma contornada, com um símbolo de ciclo) mudam com um toque em <kbd>A</kbd> (ou um toque na tela): **Taxa de atualização** (60 ou 120 Hz, o “modo 60 FPS” da AYN), **Desempenho** (Padrão, Desempenho, Alto) e **Ventoinha** (Desligado, Silencioso, Inteligente, Esportivo, até onde o modo de desempenho permitir). Uma pequena linha de status no alto tem a hora, a velocidade da rede e a bateria.

A barra embaixo: **Companheiro** (em um jogo: voltar ao companheiro), **Telas** (ambas, só a inferior, só a superior:
cada toque avança) e **Controles**. Fechar o jogo é com o companheiro (no cabeçalho dele); <kbd>B</kbd> e o botão do
meio saem.

**Controles** tem o resto: botões redondos para Wi-Fi, Bluetooth, Vibração, Energia direta (funciona pelo carregador
sem carregar a bateria), Luzes dos analógicos e Limpar memória (fecha os apps em segundo plano, nunca um jogo, um
emulador, o teclado ou o app de tela inicial); brilho e volume da tela superior e da inferior; **Botões vão para**
(a tela que você tocou por último, ou sempre a superior ou a inferior), **Estilo do controle** (Padrão, Xbox, desativado) e
**Forçar paisagem**.

Os botões de volume mexem nos dois volumes de uma vez, então o jogo e a tela de baixo ficam mais altos ou mais baixos
juntos. Os dois controles de volume aqui separam as telas, e os botões mantêm essa diferença.

![Controles durante um jogo: botões redondos para Wi-Fi, Bluetooth, Vibração, Energia direta, Luzes dos analógicos e Limpar memória; o brilho da tela superior e o volume das duas telas; Botões vão para (Tela tocada), Estilo do controle (Padrão) e Forçar paisagem.](../../site/assets/screenshots/guide/monitor-controls.webp "Os Controles do painel")

Os controles são os da AYN, ajustados do jeito que o painel da AYN ajusta, então os apps da AYN veem os mesmos valores. Eles precisam do
[Shizuku](resume.md): o Android só deixa o shell mudar as configurações da AYN. Sem ele, não dá para mudá-los, e o monitor
continua funcionando.

**Configurações › Duas telas › Tandem Monitor › Botão do meio** pode devolver o botão:

- **Painel do Tandem** (o padrão).
- **Painel da AYN**: como sempre foi.
- **Apertar: Tandem, segurar: AYN**: um toque curto para o painel do Tandem, um toque longo para o da AYN.

### Painel da AYN → Tandem

Tudo o que o painel da AYN tem, e onde está no do Tandem: na página do monitor, ou a um toque dela.

| Painel da AYN | Painel do Tandem | Onde |
| --- | --- | --- |
| Modo 60 FPS (taxa de atualização) | Etiqueta Taxa de atualização | Página do monitor |
| FPS atual | A taxa de quadros, contra a meta | Página do monitor |
| High Performance (modo de desempenho) | Etiqueta Desempenho | Página do monitor |
| Smart Mode (modo da ventoinha) | Etiqueta Ventoinha | Página do monitor |
| Auto-lock (modo foco) | Botões vão para | Controles |
| Clean Memory | Limpar memória | Controles |
| Standard Style (estilo do controle) | Estilo do controle | Controles |
| Direct Power Supply | Energia direta | Controles |
| Vibration | Vibração | Controles |
| Ambient LED | Luzes dos analógicos | Controles |
| Force Landscape (página 2) | Forçar paisagem | Controles |
| Theme Mode (página 2, cores do painel da AYN) | O tema do Tandem, nas Configurações | Não está no painel |
| Mode: brilho das telas superior e inferior | Brilho, superior e inferior | Controles |
| Mode: volume e volume da tela inferior | Volume, superior e inferior | Controles |
| Mode: duas telas, só a superior, só a inferior | Botão Telas (e o botão do meio segurado) | Página do monitor |
| Task (apps recentes) | Fechar jogo, no cabeçalho do jogo | Companheiro |
| Settings (página principal da AYN) | A página do monitor | Página do monitor |
| TEMP | Calor, colorido conforme esquenta | Página do monitor |
| FAN % | Etiqueta Ventoinha (modo e %), e no cartão Calor | Página do monitor |
| CPU GHz | CPU | Página do monitor |
| GPU MHz | GPU, com o quanto está ocupada | Página do monitor |
| PWR W | Energia, com a bateria | Página do monitor |
| RAM GB | Memória livre | Página do monitor |
| Barra de status: hora, KB/s, Wi-Fi, bateria | Linha de status (Wi-Fi no botão dele) | Página do monitor, Controles |

### O painel da AYN

O sistema da AYN avisa o assistente dela a cada aperto, faça o Tandem o que fizer com o botão. Por isso, de fábrica,
o painel da AYN abre junto com o do Tandem e o Tandem o fecha na hora: ele pisca na tela, e nada da AYN é alterado.

Para acabar com essa piscada, ligue **Desligar o painel da AYN** (nas Configurações, ao lado de **Também quando o
Tandem não é a tela inicial**; precisa do Shizuku). O Tandem então desliga só o serviço do painel do assistente, e só
enquanto as três coisas valem: o Tandem é sua tela inicial, o painel dele está com o botão do meio e essa opção está
ligada. Assim que uma deixa de valer (você escolhe outra tela inicial, devolve o botão ou desliga a opção), o painel
da AYN volta; ele também volta sempre que o painel do Tandem não responde, então o botão nunca fica morto. Enquanto ele
está desligado, o degrau extra de volume da AYN além do máximo e do mínimo (o nível do segundo alto-falante) também
descansa.

O Android guarda essa mudança mesmo sem o Tandem, então desligue **Desligar o painel da AYN** antes de desinstalar o
Tandem ou apagar os dados dele. Se o painel da AYN estiver desligado quando não deveria (versões antigas do Tandem o
desligavam para todo mundo, issue #73), o Tandem religa sozinho: no próximo boot, depois de uma atualização, quando o
Shizuku inicia, ou na hora com **Restaurar o painel da AYN**. Se o Tandem foi removido antes, isto traz o painel da
AYN de volta (com adb); depois reinicie o Thor: `adb shell pm default-state com.odin.dualscreen.assistant/.services.TccServices`.

## Abrir com qualquer botão

**Configurações › Duas telas › Tandem Monitor › Abrir o Monitor com** decide o que abre o painel sobre um jogo:

- **Botão do meio** (só no Thor, e o padrão dele): o botão do meio, como acima.
- **Escolher um botão…**: aperte A e depois o botão que você quer; qualquer botão serve, inclusive uma tecla do sistema como Voltar. Depois escolha
  o **Gesto** dele:
  - **Um toque**: o botão passa a ser do Monitor; os jogos nunca o veem.
  - **Dois toques** (o padrão): o primeiro toque chega ao jogo na hora, exatamente como sempre; um segundo toque
    rápido abre o Monitor, e só esse segundo toque não chega ao jogo.
  - **Segurar**: o toque chega ao jogo; mantenha apertado um instante (0,6 s) e o Monitor abre.
- **Desativado**: nada o abre além do Tandem (Sistema › Monitor). Todo portátil menos o Thor começa assim.

Escolher um botão no Thor devolve o botão do meio ao painel da AYN.

![Configurações › Duas telas › Tandem Monitor no Thor, com o A em Abrir o Monitor com: três cartões, Botão do meio (marcado), Escolher um botão… e Desativado.](../../site/assets/screenshots/guide/monitor-open-with.webp "Abrir o Monitor com, no Thor")

![Configurações › Duas telas › Tandem Monitor em um Retroid Pocket: Abrir o Monitor com definido como Seu botão, Botão (Select, em pêssego: o acesso ainda precisa ser ativado) e Gesto (Um toque, Dois toques, Segurar) em Dois toques, com a ajuda ao lado.](../../site/assets/screenshots/guide/monitor-shortcut.webp "Abrir o Monitor com, em um Retroid Pocket (uma ilustração)")

**Por que os dois toques deixam o primeiro passar.** Durante um jogo, só um serviço de acessibilidade vê os botões,
e ele pode reter uma tecla ou deixá-la passar, mas não pode entregar depois uma tecla retida. Segurar todo toque para esperar um
segundo significaria enviá-lo de novo pelo shell: um terço de segundo atrasado, e como uma tecla de teclado vinda de nenhum
controle, que muitos emuladores ignoram. Por isso o Tandem nunca segura um toque. O preço: em dois toques, o jogo
vê antes um toque comum daquele botão. Escolha um botão que os seus jogos não se importem de receber uma vez (ou use
**Um toque** para um que eles nunca precisem).

**Acesso.** O botão escolhido precisa do serviço de acessibilidade do Tandem, **Tandem: Botão Home do controle** nas
configurações de Acessibilidade do Android. Enquanto ele não está ativado, a linha **Botão** avisa em pêssego, e o A ali as abre. Ele vê apenas apertos de tecla, nunca a tela
nem o que você digita, retém só o gesto do seu botão e deixa passar todos os outros toques. O botão do meio do Thor
não precisa dele.

**Em um Retroid Pocket**, o Tandem sabe que não há botão do meio, então começa em **Desativado** e espera você escolher um
botão; até lá, o processo do monitor não fica em segundo plano.

## No Sistema

**Sistema › Monitor** (<kbd>R1</kbd> a partir de Armazenamento) mostra o mesmo painel na tela superior enquanto Sistema está aberto, medindo
os quadros do próprio Tandem, com **Mostrar na tela inferior**, **Taxa de quadros ao jogar**, o que o botão do meio faz
e a última falha do monitor, se houve alguma. A tela inferior mostra um panorama ao vivo do resto do portátil:
memória livre, os apps que mais a ocupam e o armazenamento livre.

![A tela inferior com Sistema na aba Monitor: Memória com 12 GB livres (23% de 16 GB), os apps que mais a ocupam (Tandem, UI do sistema, Armazenamento de mídia, Google Play Services) e Armazenamento com 140 GB livres, cada um no seu cartão.](../../site/assets/screenshots/guide/system-monitor-bottom.webp "Sistema › Monitor, a tela inferior")

![Sistema na aba Monitor: o FPS da tela (58 de 60, Fluido), o gráfico de tempos de quadro, os cartões de GPU, CPU, ritmo, calor, energia e memória e, ao lado, Mostrar na tela inferior, Taxa de quadros ao jogar, o que abre o Monitor (Botão do meio · Painel do Tandem) e a última falha do monitor.](../../site/assets/screenshots/guide/system-monitor.webp "Sistema › Monitor")

## Configurações

**Configurações › Duas telas › Tandem Monitor**:

- **Abrir o Monitor com** ([acima](#opening-it-with-any-button)): o botão do meio, um botão que você escolhe com o
  gesto dele, ou desativado. Com um botão escolhido: **Botão** e **Gesto**.
- **Botão do meio** ([acima](#the-middle-button)), no Thor enquanto ele abre o Monitor.
- **Taxa de quadros ao jogar**: a taxa de quadros no companheiro durante os jogos. Desativado por padrão.
- **Gráfico de tempos de quadro**, **Cartão da GPU**, **Cartão da CPU**, **Cartão de calor**, **Cartão de energia**, **Cartão de memória**: cada um ativado por padrão;
  desligue o que você não olha.
- **Custo do próprio monitor**: uma linha pequena com o que o próprio monitor custa e o que o botão do meio enviou por último.

**Configurações › Duas telas › Companheiro e capturas › O botão do meio abre** (**O seu botão abre** com um botão escolhido):
**Companheiro** (o padrão) ou **Monitor**, em um jogo.

## Quanto ele custa

O monitor é feito para um jogo não senti-lo:

- Ele só lê enquanto aparece, e para com a tela apagada. Escondido, nada roda: nenhum temporizador, nenhuma thread.
  Para o botão do meio (ou um botão que você escolheu), ele fica carregado desde a inicialização, esperando em segundo plano com uma notificação silenciosa (senão o Android
  o fecharia). Esperar é de graça: ele só acorda quando o botão é apertado ou a tela liga ou desliga.
- Os controles são lidos quando o painel abre e depois que você muda um. Nada fica consultando.
- Um shell (pelo Shizuku, senão root) fica aberto enquanto ele aparece; a cada segundo ele lê todos os números de uma vez. Para medir os quadros,
  ele pede ao Android o registro dos últimos 127 quadros a cada um ou dois segundos, em vez de vigiar cada quadro.
- Para o gráfico, enquanto o painel inteiro aparece: o pequeno arquivo de quadros do Peanuts Native cinco vezes por segundo, lido com o
  `read` do próprio shell (sem processo novo), ou, para outros apps, o registro de quadros do Android a cada meio segundo. O Peanuts Native
  grava esse arquivo a partir de uma thread própria de baixa prioridade: menos de um milissegundo por gravação, uma fração de um por cento de um
  núcleo. A etiqueta de fps do companheiro não tem gráfico e não lê nada disso.
- Só o gráfico se mexe: ele redesenha as próprias barras 30 vezes por segundo enquanto chegam quadros, e para quando eles param. Os
  números mudam uma vez por segundo (a cada dois segundos na etiqueta de fps do companheiro). O painel se desloca um pixel de vez em quando para
  poupar o OLED.
- Ele roda em um processo próprio: se um dia falhar, o Tandem não falha, e ele volta sozinho.
- **Custo do próprio monitor** mostra os números medidos, cada um uma parcela de um núcleo da CPU no último minuto: só a
  amostragem, o processo inteiro do monitor com o desenho, e o shell. Na aba Monitor do Sistema, a amostragem roda dentro do
  Tandem, então o número do meio ali é o Tandem inteiro com a tela que ele desenha (medido no Thor: cerca de 23%, quase
  tudo desenho; a amostragem, cerca de 1%).

<details>
<summary>De onde vêm os números</summary>

| Número | Fonte |
| --- | --- |
| FPS da tela, tempos de quadro, judder | `dumpsys SurfaceFlinger --latency` da camada do jogo: o momento de apresentação de cada quadro. Qualquer app ou emulador serve: o Tandem lista as camadas do app (`dumpsys SurfaceFlinger --list`), despeja todas uma vez e fica com aquela cujos quadros continuam chegando (a camada BLAST de uma SurfaceView na maioria dos emuladores, a janela do próprio app em apps NativeActivity e TextureView), e procura de novo quando os quadros dela param ou surge uma superfície nova |
| Qual app | o jogo do companheiro quando ele está mesmo em primeiro plano em alguma tela; senão, o app em primeiro plano na tela superior (`dumpsys window displays`), verificado de novo sempre que nenhuma camada tem quadros |
| FPS do jogo | o `Android/data/<package>/files/ctl/frames.json` do Peanuts Native, quando ele grava um (campos `written`, `game_fps`, `display_fps`, `target_fps`, `judder_ms`, `off_cadence`, `one_low_fps`, `bottleneck`, e `cap_fps` ou `interval` para [a meta](#the-target) quando uma versão os grava; `target_fps` é o palpite do próprio emulador a partir dos tempos de quadro, então só vale quando não há tempos de quadro) |
| Gráfico, com o Peanuts Native | o esquema 2 do mesmo arquivo: `seq` (quadros contados), `last_ns` e `now_ns` (CLOCK_MONOTONIC), `frame_us` (os 120 tempos de quadro mais novos, µs); o esquema 1 ainda funciona, com os quadros da tela no gráfico |
| Ocupação e clock da GPU | `/sys/class/kgsl/kgsl-3d0/` `gpu_busy_percentage`, `gpuclk`, `max_gpuclk`, `thermal_pwrlevel` |
| Carga e clocks da CPU | `/proc/stat`, `cpu*/cpufreq/scaling_cur_freq` e `scaling_max_freq` |
| Calor | as zonas térmicas da CPU, da GPU, da carcaça e da bateria, e o status térmico do Android |
| Ventoinha % | a linha PWM da ventoinha do Thor, `/sys/class/gpio5_pwm2/` `duty` sobre `period` |
| Energia | `current_now` × `voltage_now` da bateria, ou o BatteryManager do Android quando esses arquivos não podem ser lidos; sem nenhum dos dois, o cartão mostra o nível da bateria |
| Memória | `/proc/meminfo` e `/proc/pressure/memory` |

Os quadros nunca dependem só do Shizuku. Uma versão personalizada recente do Peanuts Native entrega o mesmo texto direto ao Tandem pelo
serviço que ele vincula enquanto um jogo roda, com `gpu_ms` e `cpu_ms` (o tempo de GPU e de CPU por quadro) a mais, então os jogos dele são
medidos sem shell nenhum; o cartão da GPU então mostra o tempo de GPU por quadro. Qualquer outro app é medido por um shell:
o do Shizuku, senão root (`su`, pedido uma vez; uma recusa é lembrada por um dia). Sem nenhum dos dois, o painel diz claramente que
não há quadros para medir, e só aparecem memória, bateria, clocks e algumas temperaturas.

Para conferir qual camada ele mede, leia a tag de log `TandemMonitor`: `Monitor follows <package>` diz o app, e
`Monitor times <package> on layer <name>` a camada, com as camadas que ele descartou e por quê (sem quadros, ou o
último há muito tempo). Essas linhas saem uma vez por mudança; com **Custo do próprio monitor** ativado, cada olhada nas camadas é registrada.

</details>
