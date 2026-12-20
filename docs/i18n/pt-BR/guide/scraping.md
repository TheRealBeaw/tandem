# Arte e busca de detalhes

O Tandem pode baixar capas, logos, arte principal, capturas de tela e detalhes dos jogos da sua biblioteca. É opcional, só começa quando você manda, e o jeito mais fácil não pede conta nenhuma.

> [!TIP]
> **Arte sem conta:** **Configurações › Biblioteca e arte › Configurar fontes › LaunchBox › Baixar** (um download único do índice de jogos do LaunchBox, cerca de 105 MB), depois **Configurações › Biblioteca e arte › Buscar arte e detalhes › Iniciar a busca**.

## Arte sem conta

Duas fontes funcionam sem cadastro nenhum, e juntas cobrem a maioria das bibliotecas.

- O **LaunchBox** é um grande banco de dados de jogos gratuito, com capas, logos, fanart, capturas de tela e detalhes, forte em sistemas modernos (Switch, Wii U, Vita, PC) e também nos clássicos. O Tandem baixa o índice dele uma vez e procura os seus jogos no próprio portátil, então **nada sobre os seus jogos é enviado a lugar nenhum**. Se você vem do Cocoon, cuja busca funciona sem configuração, este é o equivalente mais próximo no Tandem.
- As **miniaturas do libretro** estão sempre prontas. São ótimas para sistemas clássicos e não têm nada para jogos de Switch, Wii U ou PC.

![O aviso de configuração de arte e detalhes: seis blocos de fontes na ordem em que são consultadas, da esquerda para a direita (ScreenScraper, LaunchBox, IGDB, SteamGridDB, miniaturas do libretro e HowLongToBeat), cada um com ícone, o que pede, o que oferece e o estado.](../../site/assets/screenshots/guide/set-up-sources.webp "Configurações › Biblioteca e arte › Configurar fontes")

1. Abra **Configurações › Biblioteca e arte** (<kbd>Start</kbd> › **Configurações**) e aperte <kbd>A</kbd> em **Configurar fontes**. O aviso **Configuração de arte e detalhes** mostra cada fonte como um bloco, na ordem em que são consultadas (da esquerda para a direita), com o que ela pede e o estado.
2. Destaque o **LaunchBox** (o estado diz **Não baixado**) e aperte <kbd>A</kbd>. O cartão dele explica o que ele oferece.
3. Aperte <kbd>A</kbd> em **Baixar (105 MB)** e depois em **Baixar** na pergunta. Wi-Fi é melhor; em uma conexão limitada, a pergunta avisa. O Pip diz “LaunchBox pronto: … jogos ✨” quando termina. Só os seus sistemas são guardados.
4. Opcional: **Testar** procura um jogo conhecido no dispositivo e mostra ✓ com o que achou.
5. **Concluir** e depois <kbd>B</kbd> para fechar a lista. De volta em Biblioteca e arte, aperte <kbd>A</kbd> em **Buscar arte e detalhes** e, na tela de busca, aperte <kbd>A</kbd> em **Iniciar a busca**.

![O cartão do LaunchBox: Sem precisar de conta e as duas observações à esquerda; o que oferece, o que envia e quantos jogos há neste dispositivo à direita; e os botões Desativar, Baixar de novo, Testar e Concluir.](../../site/assets/screenshots/guide/launchbox-card.webp "O cartão do LaunchBox")

Você também pode pular o passo 3: quando você inicia uma busca e o LaunchBox não foi baixado, o Tandem pergunta **Baixar o banco de dados de jogos do LaunchBox?**, com **Baixar e buscar** (baixar e depois buscar) ou **Pular o LaunchBox** (buscar com as outras fontes).

<details>
<summary>Como a cópia do LaunchBox se mantém em dia</summary>

O índice do LaunchBox se atualiza sozinho quando tem um mês e você inicia uma busca no Wi-Fi. Depois que ele está no dispositivo, o Tandem também preenche descrições, gêneros, ano, desenvolvedora e jogadores que faltam após cada verificação da biblioteca, a partir da cópia no portátil, sem ficar online.

</details>

> [!NOTE]
> **Já tem arte?** O Tandem usa o que já está em `ROMs/downloaded_media/` (as pastas que o ES-DE e frontends parecidos gravam), e a primeira verificação traz a arte e os detalhes das suas gamelists do ES-DE e do backup mais novo do Cocoon: veja [Importar](importing.md). Uma busca no modo **Completar o que falta** (o padrão) conta essa arte e só baixa o que ainda falta.

### Exemplo: capas para uma biblioteca de Switch, sem conta

Aqui está uma busca do começo ao fim. Você tem 40 jogos de Switch, alguns sem capa, e nunca configurou nenhuma fonte.

1. **Configurações › Biblioteca e arte › Configurar fontes**, <kbd>A</kbd> em **LaunchBox**, <kbd>A</kbd> em **Baixar (105 MB)**, **Baixar**. Espere o “LaunchBox pronto”.
2. **Concluir**, <kbd>B</kbd> e depois <kbd>A</kbd> em **Buscar arte e detalhes**.
3. Na tela de busca, **Jogos** diz **Todos os sistemas**: aperte <kbd>◀</kbd> / <kbd>▶</kbd> até dizer **Nintendo Switch**. O lado direito diz algo como “40 jogos para verificar · 12 ainda sem capa” e, abaixo, as fontes que serão consultadas (sem chaves, `LaunchBox › libretro`).
4. Deixe o **Modo** em **Completar o que falta** e aperte <kbd>A</kbd> em **Iniciar a busca**. Com duas telas, o Tandem volta à biblioteca e o cartão de progresso aparece na tela inferior (“Buscando em segundo plano”); a barra superior mostra **✦ Buscando 5/40**. Você pode continuar navegando; a busca pausa enquanto um jogo roda. O cartão conta os jogos **encontrados**, **com detalhes**, **faltando** e já **completos**, com **Pausar**, **Cancelar** e **Fechar** para tocar.
5. Quando termina, o cartão resume (“Arte nova para 12 jogos · detalhes para 30”) por meio minuto. **Buscar arte e detalhes** de novo mostra a busca concluída: **Tudo pronto!**, as capas novas e **Não achados**, os jogos que nenhuma fonte conhecia, para escolher a arte à mão (<kbd>Y</kbd> › **Editar jogo** › **Arte**).

![O cartão de busca na tela inferior durante uma busca: Buscando arte…, 196 de 198, a fonte consultada e o tempo restante, com Pausar e Cancelar.](../../site/assets/screenshots/guide/scrape-running.webp "Uma busca em andamento")
![O cartão de busca no pé da tela inferior depois de uma busca: arte nova para 5 jogos · detalhes para 173, com as contagens de encontrados, com detalhes, faltando, falhas e completos.](../../site/assets/screenshots/guide/scrape-done.webp "Uma busca concluída na tela inferior")

## Mais cobertura com chaves gratuitas (opcional)

Três fontes pedem uma chave gratuita sua. Nenhuma é necessária; cada uma traz arte que as outras talvez não tenham. LaunchBox, miniaturas do libretro e HowLongToBeat não pedem nenhuma.

<details>
<summary>Por que o Tandem não pode vir com chaves embutidas</summary>

Esses serviços entregam chaves a uma pessoa ou a um projeto, e os termos deles não permitem publicá-las. O Tandem é de código aberto, então uma chave embutida poderia ser lida por qualquer um, seria dividida entre todos os usuários (uma cota só para todos) e logo revogada. Por isso cada pessoa registra a própria chave gratuita, o que também lhe dá a própria cota.

</details>

### iiDB (chave de API pessoal)

Abra **Configurações › Biblioteca e arte › Configurar fontes › iiDB** e aperte <kbd>A</kbd> em **Obter chave**. Entre no iiSU, copie a chave do iiDB no seu perfil e cole em **Chave de API**. O Tandem confere o acesso e guarda a chave criptografada neste aparelho. Para removê-la, salve o campo vazio.

O iiDB traz capas, fundos, logos e capturas de tela dos jogos que reconhece; títulos ambíguos são pulados. Para preferir a arte dele, suba o iiDB na ordem das fontes. Os modos de busca e as travas de arte funcionam como sempre.

O iiDB é o banco de dados de arte de jogos do iiSU: [iidb.iisu.network](https://iidb.iisu.network).

### SteamGridDB (chave gratuita, melhor para PC e Switch)

Capas, arte principal e logos feitos pela comunidade, encontrados pelo título. Ótimo para jogos de PC e Switch: para Switch e Switch 2, ele pede primeiro as capas altas de 600 × 900, para a caixa parecer o estojo de verdade.

1. **Configurações › Biblioteca e arte › Configurar fontes**, <kbd>A</kbd> em **SteamGridDB** e depois <kbd>A</kbd> em **Obter chave**. O navegador abre [steamgriddb.com/profile/preferences/api](https://www.steamgriddb.com/profile/preferences/api) na tela superior. Entre com uma conta Steam.
2. Gere uma chave de API e copie-a (toque e segure, **Copiar**).
3. Volte ao Tandem: saia do navegador pelo Voltar, ou escolha o Tandem nos Recentes. O cartão para em **Usar a chave copiada (b63…)**: aperte <kbd>A</kbd>. Só os três primeiros caracteres da chave aparecem.
4. O Tandem testa a chave na hora: o cartão deve dizer “Super Mario Odyssey encontrado com … banners”.

Sem navegador no portátil? Obtenha a chave em um computador ou celular, aperte <kbd>A</kbd> em **Chave de API** e digite no teclado na tela. Se você a copiou de outro jeito, <kbd>R1</kbd> no teclado cola.

![O cartão do SteamGridDB: Conta grátis e os três passos para obter uma chave à esquerda, o que oferece e envia à direita, o campo Chave de API mostrando Não definida, e Desativar, Testar e Concluir.](../../site/assets/screenshots/guide/steamgriddb-card.webp "O cartão do SteamGridDB")

### ScreenScraper (opcional, pede credenciais de desenvolvedor)

O ScreenScraper identifica o próprio arquivo do jogo pela soma de verificação, e tem capas, fanart, logos, capturas de tela, vídeos curtos e detalhes para quase todos os sistemas. É a única fonte que pede mais que uma chave rápida:

1. **Obter chave** no cartão dele abre [screenscraper.fr](https://www.screenscraper.fr): crie lá uma conta gratuita.
2. Peça acesso à API no fórum (“Demande d'accès à l'API”) para receber um **ID e uma senha de desenvolvedor**. O ScreenScraper os dá a desenvolvedores de software, e publicá-los em código aberto quebraria as regras dele, então o Tandem não pode trazer um.
3. No cartão do ScreenScraper, informe **ID de desenvolvedor** e **Senha de dev** (no teclado, <kbd>R1</kbd> cola o que você copiou). Opcionalmente, também **Seu login** e **Sua senha** (a sua própria conta): isso dá a você a cota diária da sua conta e até 4 pedidos ao mesmo tempo, em vez da cota anônima compartilhada.
4. Com os dois preenchidos, o Tandem os testa sozinho; **Testar** repete o teste.

### IGDB (aplicativo gratuito da Twitch)

O banco de dados de jogos da Twitch: capas, artes, capturas de tela e detalhes, bom para jogos mais novos.

1. **Obter chave** no cartão do IGDB abre [dev.twitch.tv/console/apps](https://dev.twitch.tv/console/apps) no navegador. Entre (a Twitch pede login em duas etapas).
2. **Register Your Application**: qualquer nome, OAuth redirect URL `http://localhost`, categoria “Application Integration”, tipo de cliente “Confidential”.
3. Copie o **Client ID** e volte ao Tandem: **Usar a chave copiada (gp7…) como Client ID** o preenche.
4. **Obter chave** de novo, aperte **New Secret**, copie o **Client Secret** e volte: **Usar a chave copiada (41v…) como Client secret**. O Tandem testa o par na hora.

### HowLongToBeat (sem conta, desativado até você ativar)

Quanto tempo um jogo leva: história principal, principal + extras e 100%, mostrado na tela inferior ao lado do seu tempo de jogo. Ele usa a busca do próprio site em vez de uma API oficial, então fica desativado até você apertar **Ativar** no cartão dele; se o site mudar, as buscas só o pulam com um aviso.

## Configurar as fontes

Um só aviso reúne todas as fontes: ative e desative, adicione chaves, teste e escolha a ordem em que são consultadas.

**Configurações › Biblioteca e arte › Configurar fontes** abre o aviso **Configuração de arte e detalhes** (as boas-vindas da primeira abertura têm as mesmas fontes no passo Arte e detalhes). As mesmas fontes também estão na tela de busca, em **Fontes**.

| Na lista | O que faz |
| --- | --- |
| O direcional | Move entre os blocos |
| <kbd>A</kbd> em uma fonte | Abre o cartão dela: o que oferece, se pede conta, onde exatamente obter uma chave e o que envia |
| <kbd>L1</kbd> / <kbd>R1</kbd> em uma fonte | Consulta antes ou depois: o bloco anda uma posição, e o cursor vai junto |
| <kbd>B</kbd> | Concluir |

**A ordem.** Uma busca pede tudo à primeira fonte, e depois a cada uma das seguintes só o que ainda falta. A ordem padrão é ScreenScraper, LaunchBox, IGDB, SteamGridDB, miniaturas do libretro, HowLongToBeat, iiDB; uma fonte sem as chaves é simplesmente pulada, então, sem chaves, a ordem na prática é LaunchBox e depois libretro.

<details>
<summary>O que o estado e o cartão de uma fonte mostram</summary>

O estado de uma fonte: **Pronta**, **Requer chave** (ela será pulada), **Não baixado** (LaunchBox), **✓ Funciona** ou **✗ Teste falhou** depois de um teste, **Baixando …%** ou **Desativada**.

Em um cartão: os passos, o que oferece e envia, os campos de chave (cada um diz **Não definida**, **Opcional** ou **Salva ✓**, ou mostra o que você digitou; <kbd>A</kbd> edita), depois **Desativar** / **Ativar**, **Baixar** (LaunchBox), **Obter chave** (SteamGridDB, IGDB, ScreenScraper, iiDB), **Testar** e **Concluir**. O botão preenchido é o próximo passo óbvio: **Ativar**, **Baixar**, **Obter chave** enquanto falta uma chave, ou **Testar** com as chaves preenchidas.

**Obter chave** abre no navegador padrão, na tela superior, a página que entrega a chave. Quando você volta, o cartão está onde você o deixou, na chave. Se o que você copiou parece a chave daquela fonte (SteamGridDB: 32 caracteres, 0–9 e a–f; Twitch: 30 letras e dígitos), **Usar a chave copiada (b63…)** aparece sobre os campos de chave, destacado, e um toque a salva. Ele mostra os três primeiros caracteres da chave, nunca mais que isso, e um campo secreto continua **Salva ✓**. O Android pode avisar que o Tandem leu a área de transferência: ele só a lê em um cartão em que ainda falta uma chave, e ao voltar de **Obter chave**.

Uma chave que você salva é testada na hora, digitada ou copiada. **Testar** faz uma busca de verdade de um jogo conhecido (nunca um dos seus) e mostra ✓ com o que achou, ou ✗ com o motivo: “Requer uma chave de API”, “Não foi possível acessá-lo. Confira o Wi-Fi e tente de novo”, “Respondeu com um erro (401)” e assim por diante.

</details>

## Iniciar uma busca

Você pode buscar para a biblioteca inteira, um sistema ou pasta, ou um único jogo:

| De onde | Busca para |
| --- | --- |
| **Configurações › Biblioteca e arte › Buscar arte e detalhes** | A tela de busca, para todos os sistemas ou um (<kbd>A</kbd> em **Jogos** abre uma grade dos seus sistemas) |
| <kbd>Y</kbd> em um sistema ou em uma das pastas dele › **Buscar arte e detalhes** | A tela de busca, para aquele sistema ou pasta |
| <kbd>Y</kbd> › **Editar jogo** › **Buscar arte** | Só aquele jogo, na hora, pede o mesmo que Buscar na biblioteca, mas busca tudo de novo (sem nunca substituir campos travados): capa, arte principal, logo e captura, mais os extras e detalhes que você escolheu. Fica destacado em um jogo ao qual falta uma delas; o cartão diz qual fonte está consultando, depois o que achou ou onde procurou em vão, com **Outro nome…**, **Escolher entre os resultados**, **Escolher uma imagem** e **Configurar …** abaixo quando não apareceu nada (veja [Editar um jogo](library.md#editing-a-game)) |
| <kbd>Y</kbd> › **Editar jogo** › **Arte** › **Escolher entre os resultados** | Mostra o que cada fonte tem para aquele jogo; <kbd>L1</kbd> / <kbd>R1</kbd> alternam entre capa, arte principal e logo; **Deste dispositivo** abre o navegador de imagens do Tandem para escolher uma sua: ROMs, Arte do Tandem, Imagens, Downloads ou qualquer pasta, pelo direcional, com **App Arquivos** e **Fotos** a um botÃ£o |

**Arte mais nítida.** O Tandem guarda imagens grandes o bastante para o lugar que preenchem: capas de até 1024 pixels, arte principal 2560, logos 1200, telas de título e capturas 1920 (uma tela superior inteira). Do SteamGridDB, ele pega primeiro as maiores grades e artes principais. A arte baixada pelo Tandem 0.11 ou anterior foi guardada menor (capa 640, arte principal 1280) e não é baixada de novo sozinha: em um jogo assim, **Buscar arte** diz quais imagens podem ficar mais nítidas agora (a etiqueta diz **Mais nítida**) e <kbd>A</kbd> as baixa de novo para aquele jogo. As imagens que você mesmo escolheu ficam como estão. Para fazer vários jogos de uma vez, busque no modo **Refazer tudo**.

**Na tela inferior**, uma arte principal grande vem na frente (cortada na parte mais cheia de detalhes), depois o que preencher a tela com nitidez: uma captura ou tela de título 16:9 ganha de um banner pequeno de 1920 × 620, que apareceria como uma faixa fina, e entre imagens do mesmo tipo ganha a maior. Quando a melhor ainda é pequena demais para preencher a tela sem ficar borrada, ela é mostrada inteira sobre uma cópia desfocada dela mesma, em vez de ampliada. Para escolher você mesmo, defina uma imagem para cada tela em [Editar jogo › Arte](library.md#the-pictures-on-the-screens).

![A tela de busca: Jogos em Todos os sistemas, Completar o que falta ou Refazer tudo, depois os tipos de arte como blocos com uma imagem real dos seus jogos, marcados quando ativados (Capa, Arte principal, Logo), com Tela de título desativada; à direita, 172 jogos para verificar, 1 jogo precisa de arte e 34 precisam de detalhes, uma nota sobre o modo e Iniciar a busca.](../../site/assets/screenshots/guide/scrape-library.webp "Configurações › Biblioteca e arte › Buscar arte e detalhes")

As opções da tela de busca:

| Opção | Padrão | O que faz |
| --- | --- | --- |
| Jogos, Pasta | Todos os sistemas | Quais jogos: <kbd>A</kbd> abre uma grade dos seus sistemas com os ícones, depois das pastas daquele sistema |
| Modo | Completar o que falta | Os dois lado a lado; <kbd>◀</kbd> / <kbd>▶</kbd> passa entre eles. **Completar o que falta**: todo jogo sem alguma arte ou detalhe recebe só isso. **Refazer tudo**: busca tudo de novo e substitui. Nos dois, o que você escolheu ou editou à mão fica. À direita, quantos jogos precisam de arte e de detalhes |
| Arte | Capa, Arte principal, Logo, Captura de tela do jogo | Um bloco para cada tipo, mostrando um exemplo de um dos seus jogos. Capa, Arte principal, Logo e Captura de tela do jogo são sempre buscados (o bloco diz **Sempre buscado**), igual a **Buscar arte**; <kbd>A</kbd> alterna os extras: Tela de título, Vídeo (uns 3 MB por jogo) e **Caixa física** (fotos da caixa e da lombada reais para a vista Estante, separadas da sua capa) |
| Detalhes do jogo | Ativado | Uma chave geral e depois uma etiqueta para cada: Nome, Descrição, Gêneros, Desenvolvedora e distribuidora, Ano de lançamento, Jogadores, Nota e Tempo para zerar (HowLongToBeat) |
| Região e idioma | do seu dispositivo | Qual capa e descrição preferir: as quatro regiões lado a lado, os idiomas em uma grade |
| Fontes | | As fontes na ordem em que são consultadas, com o estado de cada uma. <kbd>A</kbd> abre **Configurar fontes**, o único lugar para configurá-las e mudar a ordem |

<details>
<summary>Qual tipo de arte aparece onde</summary>

Destaque um bloco de arte e a nota ao lado de **Iniciar a busca** diz o que é aquele tipo e onde o Tandem o mostra:

| Tipo | Onde aparece |
| --- | --- |
| Capa | A capa em todo cartão de jogo, nas estantes e junto dos detalhes de um jogo. A única imagem que todo layout usa |
| Arte principal | A arte larga: atrás dos detalhes de um jogo na tela inferior, no fundo do Destaque e atrás de um jogo sob o cursor |
| Logo | O nome do jogo desenhado como arte, sobre a arte principal na tela inferior e no Destaque, no lugar do texto simples |
| Tela de título | Atrás de um jogo sem arte principal, e uma das imagens entre as quais a tela inferior escolhe |
| Jogo | Uma imagem parada da jogatina: atrás de um jogo sem arte principal nem tela de título, e uma das imagens entre as quais a tela inferior escolhe. Ela não se mexe |
| Vídeo | Um clipe curto que toca sobre a arte principal um instante depois de você destacar um jogo, só enquanto **Configurações › Duas telas › Arte e vídeo › Vídeos** está ativado |
| Caixa física | Digitalizações reais da frente e da lombada da caixa, para a visão Estante e capas em formato de caixa |

</details>

**Iniciar a busca** roda em segundo plano: com duas telas, o cartão de progresso fica na outra tela e você pode continuar navegando; a barra superior mostra **✦ Buscando 12/40** onde você estiver. Uma busca pausa enquanto um jogo está em primeiro plano e continua quando você volta. Na tela de progresso: **Parar**, **Pausar** / **Retomar**, **Continuar navegando**; no fim, **Concluir**, **Nova busca** e **Não achados**.

<details>
<summary>Onde as imagens baixadas são salvas</summary>

As imagens baixadas são salvas em `ROMs/downloaded_media/<system>/<kind>/`, com o mesmo nome do arquivo do jogo, a organização que o ES-DE lê, e **Limpar mídia baixada** remove só o que o Tandem baixou. Mais detalhes sobre arquivos, identificação e cada fonte estão na [referência da busca](../../../SCRAPING.md); o que cada fonte recebe está em [Privacidade](privacy.md#what-is-sent-and-to-whom).

</details>

## Arte dos sistemas

A busca traz arte para os seus **jogos**. A **arte dos sistemas** é arte para os **próprios sistemas**: uma foto do console, o logo, um banner, fanart ou um fundo, um controle, o tipo de imagem que outros frontends mostram nas telas de sistema. Como a busca, ela só é baixada quando você pede.

> [!TIP]
> **Arte de verdade para todos os sistemas:** **Configurações › Aparência › Ícones de sistemas › Buscar arte dos sistemas**, depois **Arte real** › **Fotos de consoles**, **Logos** ou **Fundos de fanart**.

**Buscar arte dos sistemas** está em três lugares, e busca para todos os sistemas da sua biblioteca ou só para um:

- **Configurações › Aparência › Ícones de sistemas › Buscar arte dos sistemas**: todos os sistemas. Aperte <kbd>A</kbd> de novo durante a busca para pará-la.
- **Configurações › Biblioteca e arte › Buscar arte e detalhes**, embaixo: **Arte dos sistemas › Buscar arte dos sistemas**, todos os sistemas.
- <kbd>Y</kbd> em um sistema › **Editar** › **Aparência** › **Arte**: **Da web › Buscar na web** na página Ícone, Arte principal ou Título, só para aquele sistema.

A linha mostra o andamento (**12/40**) e depois quantos sistemas têm arte; uma mensagem avisa quando começa e quando termina. Em dados móveis, ele pergunta antes; no modo privado, não roda.

De onde ela vem, na ordem que o Tandem prefere quando duas fontes dão o mesmo tipo de imagem:

| Fonte | O que dá a um sistema | Conta |
| --- | --- | --- |
| **ScreenScraper** | Wheel (logo), foto, ilustração, controle, fanart, fundo e marquee (banner) | Só quando você já o configurou para a busca |
| **Wikimedia Commons** (pelo Wikidata) | Uma foto do console (a maioria são as fotos de domínio público de Evan-Amos) e o logo, com transparência | Nenhuma |
| **IGDB** | O logo da plataforma | Só quando você já o configurou para a busca |
| **RetroArch** | O ícone colorido de sistema do próprio RetroArch (CC BY 4.0, do libretro) | Nenhuma |

O ScreenScraper e o IGDB só são consultados quando estão ativados e configurados em **Configurar fontes**. O índice de jogos do LaunchBox não tem imagens dos sistemas, e as miniaturas do libretro são só de jogos, então nenhum dos dois é consultado.

### Como escolher

- **Para todos os sistemas de uma vez:** **Configurações › Aparência › Ícones de sistemas › Arte real**. **Fotos de consoles** põe a foto de cada console no ícone (ajustada sobre a cor do sistema, nunca cortada; uma foto feita sobre branco perde o branco em volta) e na arte principal; **Logos** põe o logo no ícone e a fanart ou a foto na arte principal; **Fundos de fanart** põe a fanart (senão um fundo, depois a foto) na arte principal. Cada opção também usa o logo como título sobre a arte principal. Uma foto de console nunca é coberta: onde o logo e o cartão do nome ficariam sobre a arte principal, a outra tela os arruma em volta do console (o logo pequeno no alto, o console no meio, o cartão do nome abaixo; em uma tela larga, o console de um lado, o logo e o nome do outro), e o banner da grade de ícones põe o console no lado oposto ao nome. Os fundos continuam preenchendo a tela. Um sistema sem nada que sirva mantém o que tinha. Uma mensagem oferece **Desfazer**, e **Desativado** recoloca o que havia antes: o seu conjunto de arte, a arte do pacote ou os ícones desenhados do Tandem, todos intactos.
- **Para um sistema:** <kbd>Y</kbd> › **Editar** › **Aparência** › **Arte**. As páginas Ícone, Arte principal e Título têm um grupo **Da web** com todas as imagens baixadas para aquele sistema que servem à página, cada uma mostrada como vai ficar e nomeada pelo que é e de onde veio (**Foto do console · Wikimedia Commons**). A página Título só lista imagens que podem flutuar sobre a arte principal (logos e ícones). **Tema** volta a seguir a escolha de todos os sistemas; **Arte do pacote** deixa este sistema de fora.

A ordem, da mais forte para a mais fraca: uma imagem que você enviou, depois a escolha do próprio sistema (uma imagem da web, um conjunto de arte ou **Arte do pacote**), depois **Arte real** para todos os sistemas, depois o [conjunto de arte](themes.md#art-sets) para todos os sistemas, depois a arte do pacote, depois o ícone desenhado do Tandem.

Os ícones são feitos quadrados sobre a cor do sistema, com espaço em volta da imagem; as artes principais preenchem 16:9 para a tela superior com o console mantido no meio, para a tela inferior (que mostra o meio da arte principal) também tê-lo inteiro; imagens grandes são reduzidas (no máximo 1920 pixels de largura para fundos, 1280 para o resto).

<details>
<summary>Onde a arte dos sistemas é salva, e o que viaja junto</summary>

- As imagens são salvas em `ROMs/tandem/art/systems/<system>/`, nomeadas por fonte e tipo (`wiki-photo.jpg`, `ss-logo.png`, `ra-icon.png`), com um `credits.json` ao lado dizendo de onde cada uma veio, quem a fez e sob qual licença, conforme a fonte informa. O ES-DE e o Cocoon guardam arte de sistemas só dentro de temas, então não há uma organização compartilhada a seguir. Elas são listadas com os seus outros downloads: **Limpar mídia baixada** também as remove, e os sistemas voltam ao que mostravam antes.
- O ícone e a arte principal feitos a partir delas ficam no cache do Tandem e são refeitos quando preciso.
- **Arte real** é uma configuração de aparência (**Backup › Aparência**); a escolha de cada sistema é guardada com a grade de ícones (**Backup › Layout e pastas**). Novas verificações e **Ícones de** não mudam nenhuma das duas. Um backup registra as escolhas, não as imagens: depois de restaurar em outro portátil, busque a arte dos sistemas lá.
- **Ela fica no portátil.** A arte dos sistemas é obra de outras pessoas e marca dos fabricantes: ela nunca entra em um visual compartilhado (nem as imagens nem as escolhas), e o Tandem não traz nenhuma.

</details>

## Quando uma busca não acha nada

Ache na coluna da esquerda o que você está vendo; a da direita diz o motivo e o que fazer.

| O que você vê | Por quê, e o que fazer |
| --- | --- |
| “O modo privado mantém o Tandem offline: sem busca de arte” | O modo privado está ativado, e ele mantém o Tandem offline. Desative em **Configurações › Jogo e sistema › Privacidade e ocultos › Modo privado** (ele pede o seu PIN), faça a busca e ative de novo |
| **Iniciar a busca** esmaecido, “Ative pelo menos uma fonte em Fontes” | Toda fonte está desativada ou sem a chave. Ative o LaunchBox ou o libretro, ou adicione uma chave |
| Jogos de Switch, Wii U ou PC não recebem nada | Sem chaves, só o LaunchBox e o libretro são consultados, e o libretro não tem nada para esses sistemas. Se você escolheu **Pular o LaunchBox**, ou o download dele falhou, não sobrou a quem perguntar: baixe o LaunchBox (acima) e busque de novo, ou adicione uma chave do SteamGridDB |
| Uma fonte parece nunca ser consultada | Ela está sem chave (**Requer chave**), então é pulada. Adicione a chave no cartão dela e aperte **Testar** |
| “O LaunchBox precisa do banco de dados dele” | Você pulou o download. **Configurações › Biblioteca e arte › Configurar fontes › LaunchBox › Baixar** |
| “Alguns sistemas ainda não estão no download do LaunchBox; baixe de novo para adicioná-los” | Você adicionou um sistema depois de baixar. Aperte **Baixar de novo** no cartão do LaunchBox |
| “O limite diário do ScreenScraper para a sua conta acabou” ou “O ScreenScraper pausou as buscas” | A cota do ScreenScraper. A busca continua com as outras fontes; tente o ScreenScraper de novo amanhã, ou adicione o seu próprio login para ter uma cota maior |
| “Não foi possível acessar …, usando as outras fontes”, “Sem conexão com a internet” | Sem rede, ou o serviço está fora do ar. Confira o Wi-Fi e comece de novo |
| “Os detalhes precisam do LaunchBox, do ScreenScraper ou do IGDB ativado” | libretro, SteamGridDB e HowLongToBeat não dão descrições |
| “Nada de novo desta vez” | Nos modos de preencher o que falta, um jogo que já tem o que você escolheu é pulado. Use **Refazer tudo**, ou **Buscar arte** para um só |
| Um jogo que você editou mantém a arte ou o nome antigo | Você o travou ao editá-lo, e uma busca nunca substitui o que você escolheu. Use <kbd>X</kbd> no campo em **Editar jogo › Detalhes** para destravar |
| Alguns jogos são pulados | Jogos ocultos nunca são enviados a lugar nenhum. Reexiba o jogo para buscar |
| **Não encontrado** em um jogo | Nenhuma fonte conhecia o título. Renomeie em **Editar jogo › Detalhes** para o nome certo e use **Buscar arte**, ou **Escolher uma imagem** no bloco da capa |
