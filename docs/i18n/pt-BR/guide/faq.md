# Perguntas e problemas

Respostas a perguntas comuns e o que conferir quando algo não funciona. Se o seu problema não está aqui, pergunte nas [Discussions](https://github.com/ZahakJ/tandem/discussions) ou abra uma [issue](https://github.com/ZahakJ/tandem/issues/new/choose), e o Pip vai dar uma olhada.

## Perguntas

### O Tandem vem com jogos, arquivos de BIOS ou emuladores?

Não. O Tandem mostra os jogos que você já tem e os inicia em emuladores que você mesmo instala. Ele nunca baixa jogos nem arquivos de sistema; só busca arte e detalhes quando você pede, e o seu progresso do RetroAchievements se você fizer login.

### Em quais aparelhos ele funciona?

Em qualquer aparelho com Android 11 ou mais novo. O Tandem foi pensado para as duas telas de portáteis como o AYN Thor, e usa uma segunda tela em qualquer aparelho que a tenha. Com uma tela só, tudo funciona igual, sem o painel de detalhes.

### É de graça? Vai continuar de graça?

Sim. O Tandem é software livre sob a GNU GPL, versão 3 ou posterior. Não há anúncios, plano pago nem conta, e a licença garante que qualquer versão publicada por outra pessoa também continue aberta.

### Posso guardar os jogos em um cartão SD, ou na minha própria pasta?

Sim. Os jogos não precisam estar em `ROMs`: escolha qualquer pasta, no aparelho ou em um cartão SD, em **Configurações › Biblioteca e arte › Pastas de jogos › Escolha a sua pasta de jogos…**, e adicione quantas quiser. Veja [A sua pasta de jogos](library.md#your-own-games-folder).

### Posso usá-lo como tela inicial?

Sim. **Configurações › Jogo e sistema › Usar o Tandem como tela inicial** pede ao Android que o Tandem seja o seu app de início. Então o botão <kbd>Home</kbd> traz você de volta ao Tandem (ao cartão de Retomar se um jogo ainda estiver aberto), e os apps do Android ficam na gaveta e no dock. Veja [Controles](controls.md#the-home-button).

### Posso continuar usando o ES-DE ou o Cocoon?

Sim. O Tandem não muda os arquivos deles e lê as mesmas pastas e a mesma arte. Você pode alternar à vontade. Veja [Importar](importing.md) para trazer os dados.

### O Tandem aceita apps Android e jogos de PC?

Sim. Os jogos Android instalados aparecem como um sistema próprio, os outros apps ficam na gaveta, e você pode fixar apps no dock. PS Vita (Vita3K) e jogos de Windows (GameNative, DroidDeck, Winlator) estão no [`platforms.json`](platforms.md) como qualquer sistema; jogos de PC são pequenos arquivos de atalho, veja [Jogos de Windows e Steam](library.md#windows-and-steam-games), exceto os instalados no DroidDeck ou no GameNative, que aparecem sozinhos ([Jogos instalados no DroidDeck e no GameNative](library.md#games-installed-in-droiddeck-and-gamenative)). Para jogar transmitindo do seu PC, veja [Streaming de um PC de casa](streaming.md).

### Pulei as fontes de arte na primeira abertura. Como configuro depois e busco a arte?

Nada se perde ao pular; tudo das boas-vindas está nas Configurações. O caminho sem conta são os passos 1, 2 e 8; o resto é opcional.

1. **Configurações › Biblioteca e arte › Configurar fontes** (<kbd>Start</kbd> › **Configurações**). A janela **Configuração de arte e detalhes** lista as fontes na ordem em que são consultadas, cada uma com o estado.
2. **LaunchBox (sem conta):** <kbd>A</kbd> em **LaunchBox**, depois **Baixar (105 MB)** e **Baixar**. Espere o "LaunchBox pronto". Esse único download é tudo o que o caminho sem conta precisa; as miniaturas do libretro também estão sempre prontas.
3. **SteamGridDB (opcional, chave gratuita, melhor para PC e Switch):** <kbd>A</kbd> em **SteamGridDB**, depois **Obter chave**: o navegador abre a página da API. Copie a chave, volte e aperte **Usar a chave copiada**.
4. **ScreenScraper (opcional):** precisa do seu próprio **ID e senha de desenvolvedor** (peça acesso à API no fórum do screenscraper.fr), digitados no cartão dele; **Seu login** e **Sua senha** são opcionais e dão a sua própria cota diária, maior.
5. **IGDB (opcional):** o **Client ID** e o **Client secret** de um aplicativo gratuito da Twitch (dev.twitch.tv/console/apps). O **HowLongToBeat** não precisa de chave, mas fica desligado até você apertar **Ativar** no cartão dele.
6. **iiDB (opcional):** precisa de uma conta do iiSU. <kbd>A</kbd> em **iiDB**, depois **Obter chave**: entre no iiSU, copie a chave do iiDB no seu perfil e cole em **Chave de API**. É dele também que vem o som de **Configurações › Som e música › Trechos de áudio**.
7. Cada chave é testada assim que salva (**Testar** repete): ✓ quer dizer que funciona, ✗ diz o motivo.
8. Busque a arte: **Configurações › Biblioteca e arte › Buscar arte e detalhes › Iniciar a busca** para tudo, ou <kbd>Y</kbd> em um sistema › **Buscar arte e detalhes**, ou <kbd>Y</kbd> em um jogo › **Editar jogo** › **Buscar arte** para um só.

[Arte e busca de detalhes](scraping.md) tem um exemplo completo e todas as opções. Se a busca não achar nada, veja [A busca não traz arte](#a-scrape-gets-no-art), abaixo.

### Por que o Tandem não vem com chaves do ScreenScraper, SteamGridDB, IGDB ou iiDB?

Esses serviços entregam chaves a uma pessoa ou a um projeto, em termos que não permitem publicá-las, e tudo o que está embutido em um app de código aberto pode ser lido por qualquer um. Uma chave compartilhada também dividiria uma só cota entre todos e seria revogada. Por isso cada pessoa usa a própria chave. LaunchBox e miniaturas do libretro não precisam de nenhuma e, juntos, cobrem a maioria dos sistemas.

### Estou vindo do Cocoon. Vou perder a minha arte?

Não. O Tandem lê a mesma arte de `ROMs/downloaded_media`, e a primeira verificação traz o que as gamelists do backup mais novo do Cocoon apontam: títulos, descrições, favoritos, tempo de jogo e arte. **Configurações › Jogo e sistema › Seus dados › Importar a minha configuração do Cocoon** também traz a grade do início, as pastas e o tema. Veja [Importar](importing.md). Para os jogos que o Cocoon não tinha arte, o LaunchBox (acima) é o mais próximo da busca sem configuração do Cocoon.

### Onde está uma configuração?

<kbd>X</kbd> nas Configurações busca todas as linhas pelo nome ou pelo que fazem. [Todas as configurações](settings.md) lista tudo, página por página, com os padrões.

### Preciso do Shizuku?

Não. Sem ele o Tandem funciona por completo como frontend; os jogos começam do zero. O Shizuku acrescenta retomar, fechar jogos, capturas pela tela inferior, o Deck, perfis de desempenho, Peanuts Native e mais: a lista está em [Para que o Shizuku é usado](resume.md#what-shizuku-is-used-for).

### Como atualizo o Tandem, ou desligo os avisos de atualização?

Instalado pelo GitHub Releases, o Tandem verifica uma vez por dia e avisa quando há versão nova: uma mensagem uma vez e uma linha **O Tandem 0.6.1 chegou** no painel do Start. Aperte <kbd>A</kbd> nela e depois **Atualizar**; nada é instalado antes disso. <kbd>A</kbd> em **Configurações › Jogo e sistema › Atualizações › Atualizações** verifica na hora.

Para parar a verificação diária, a mensagem e a linha, desative **Configurações › Jogo e sistema › Atualizações › Verificar automaticamente**. Depois atualize na mão quando quiser: <kbd>A</kbd> em **Atualizações** e **Atualizar**, ou baixe o APK na [página de lançamentos](https://github.com/ZahakJ/tandem/releases/latest). Veja [Atualizações do app](getting-started.md#software-updates).

### Em qual app um jogo de Switch roda?

No Eden Duo (ou Eden), a menos que o Peanuts Native o tenha compilado: aí roda de forma nativa, com o selo **⚡ Nativo**. Com Eden Duo e Peanuts Native, o save mais novo acompanha o jogo. Veja [Jogos de Switch](switch.md).

### O Tandem gasta bateria parado no início?

Muito pouco. Enquanto você usa, tudo se move como foi desenhado. Dez segundos depois do último toque, a arte flutuante, os brilhos e o Pip se acalmam, e depois de meio minuto o Tandem sossega: toda animação para onde está, vídeos e ícones animados pausam, e só o relógio muda, uma vez por minuto. Assim, o Tandem usa cerca de 1% da CPU no AYN Thor. O próximo toque traz tudo de volta. Atrás de um jogo, com a tela apagada ou sob o protetor de tela, o Tandem não desenha nada e a música para. A multidão da Plaza continua andando por três minutos antes de descansar também.

### O Tandem é afiliado à AYN?

Não. O Tandem é um projeto independente da comunidade. Não é afiliado à AYN nem a nenhum projeto de emulador, e os nomes de produtos pertencem aos donos.

## Solução de problemas

### O Tandem continua mostrando a tela de configuração

Os dois passos precisam ser feitos:

- **Acesso a todos os arquivos** precisa estar ativado para o Tandem nas configurações do Android (**Configurações › Apps › Acesso especial a apps › Acesso a todos os arquivos** na maioria dos aparelhos).
- **Uma pasta de jogos** precisa ser escolhida no seletor, com **Usar esta pasta**: a pasta dos seus jogos, ou `ROMs`. Escolher uma pasta dentro de `ROMs` é recusado, pois `ROMs` é sempre lida; escolha a própria `ROMs`.

### Um sistema ou jogo não aparece

Siga na ordem; os primeiros resolvem a maioria dos casos.

- **A pasta está incluída?** **Configurações › Biblioteca e arte › Pastas de jogos** lista todas as pastas lidas; **Escolha a sua pasta de jogos…** adiciona uma.
- **Confira o nome da pasta:** ele precisa dizer o sistema, por exemplo `n3ds`, `3DS` ou `Nintendo 3DS`. Os nomes conhecidos estão em [Sistemas e emuladores](platforms.md#what-comes-built-in). Arquivos que só um sistema roda (`.3ds`, `.nsp`, `.gba`…) são achados em qualquer pasta, mas imagens de disco e compactados (`.iso`, `.chd`, `.zip`…) precisam de uma pasta com o nome do sistema.
- **Confira a extensão do arquivo** na lista do sistema.
- **O jogo está oculto?** Ative **Configurações › Jogo e sistema › Privacidade e ocultos › Mostrar jogos ocultos**, ou olhe em <kbd>Start</kbd> › **Ocultos**.
- **Os jogos estão em um cartão SD?** Adicione a pasta de jogos do cartão em **Configurações › Biblioteca e arte › Pastas de jogos**. Veja [A sua pasta de jogos](library.md#your-own-games-folder).
- **Você adicionou arquivos com o Tandem aberto?** Eles aparecem sozinhos em alguns segundos com o Tandem na tela (**Vigiar as pastas de jogos**); senão, **Configurações › Biblioteca e arte › Verificar jogos de novo**.

<details>
<summary>Ainda não aparece? Causas menos comuns</summary>

- Mais de três pastas de profundidade? O Tandem para em três níveis abaixo da pasta do sistema.
- Arquivos de jogo soltos em `ROMs`, ou em uma pasta de `ROMs` sem nome de sistema? `ROMs` mantém a organização de uma pasta por sistema: mova-os para a pasta do sistema, ou adicione a pasta deles em **Pastas de jogos**.
- Em uma pasta chamada `Updates`, `DLC`, `Patches` ou `Mods`? Essas nunca são tratadas como jogos (fora da pasta do próprio sistema).
- O sistema inteiro está desligado? **Configurações › Biblioteca e arte › Sistemas e emuladores** o lista em **Desativados**; <kbd>A</kbd> nele › **Mostrar na biblioteca**.

</details>

### Apertar A não faz nada, ou diz que o emulador não está instalado

- Confira se o emulador está instalado e abra-o uma vez sozinho para terminar a configuração inicial.
- Se você usa outra versão do emulador (um fork, ou um pacote com outro nome), a entrada embutida não vai achá-lo. Atualize o `component` no seu próprio [`platforms.json`](platforms.md#using-your-own-platformsjson).

### O emulador abre, mas não carrega o jogo

- Emuladores que recebem um arquivo compartilhado precisam que a pasta do jogo tenha sido escolhida: na configuração inicial ou em **Configurações › Biblioteca e arte › Pastas de jogos**. Jogos em `ROMs` precisam da própria `ROMs` escolhida; escolhê-la de novo ali renova o link.
- No RetroArch, confira se o núcleo citado no `platforms.json` está instalado (**RetroArch › Online Updater › Core Downloader**) e se o caminho `CONFIGFILE` existe.
- Alguns emuladores precisam de configuração própria antes de carregar qualquer jogo: arquivos de sistema no Azahar, chaves e firmware no Eden, caminhos de jogos no Cemu.

### Os jogos sempre começam do início

É o comportamento normal sem o [Shizuku](resume.md). Se o Shizuku está configurado, veja a [solução de problemas do Retomar](resume.md#troubleshooting).

### Nenhuma arte aparece

- Ainda não há arte? Deixe o Tandem buscar, sem conta: **Configurações › Biblioteca e arte › Configurar fontes › LaunchBox › Baixar** e depois **Buscar arte e detalhes**. Veja [Buscar a arte](getting-started.md#get-artwork).
- A arte precisa estar em `ROMs/downloaded_media/<system>/<kind>/`, com o nome do arquivo do jogo. [Sua biblioteca](library.md#artwork) lista os nomes das pastas.
- Se a arte veio de uma importação, os caminhos na gamelist precisam apontar para arquivos que existem neste aparelho.

### A busca não traz arte

- **O modo privado está ativado.** Ele mantém o Tandem offline, e o Pip diz "O modo privado mantém o Tandem offline: sem busca de arte". Desative-o (**Configurações › Jogo e sistema › Privacidade e ocultos › Modo privado**, com o seu PIN), busque e ative de novo.
- **Nenhuma fonte pode responder.** Uma fonte sem chave é pulada, e o libretro não tem nada de Switch, Wii U ou PC. Baixe o índice do LaunchBox (**Configurar fontes › LaunchBox › Baixar**) ou adicione uma chave do SteamGridDB.
- **O índice do LaunchBox não foi baixado,** ou foi pulado com **Pular o LaunchBox**: a busca anota "O LaunchBox precisa do banco de dados dele". Baixe e busque de novo. Um sistema adicionado depois precisa de **Baixar de novo**.
- **A cota do ScreenScraper acabou** no dia: a busca avisa e segue com as outras fontes.
- **Não faltava nada.** Nos modos que só preenchem o que falta, jogos que já têm o que você escolheu são pulados. Use **Refazer tudo**, ou <kbd>Y</kbd> › **Editar jogo** › **Buscar arte**.
- **O jogo está oculto.** Jogos ocultos nunca são enviados a lugar nenhum.
- **Nenhuma fonte conhecia o jogo.** **Não achados**, no fim da busca, lista esses jogos; corrija o nome em <kbd>Y</kbd> › **Editar jogo** › **Detalhes**, ou use uma imagem sua: <kbd>Y</kbd> › **Editar jogo** › <kbd>A</kbd> no bloco da capa › **Escolher uma imagem**.

A lista completa de mensagens está em [Quando a busca não acha nada](scraping.md#when-a-scrape-finds-nothing).

### O save do Switch não passou entre Eden Duo e Peanuts Native

A sincronização precisa de tudo isto:

- Eden Duo (não o Eden comum),
- o jogo compilado no Peanuts Native,
- Shizuku rodando em um portátil com root,
- e o jogo iniciado pelo Tandem sem já estar aberto.

Quando copia, o Pip diz "Continuado a partir do seu save …"; quando não consegue, diz o motivo, e os dois saves ficam como estavam. Os saves substituídos ficam em `ROMs/tandem/save-sync/backups/`. Veja [Jogos de Switch](switch.md#one-save-across-eden-duo-and-peanuts-native).

### Compilar versão nativa não aparece em um jogo de Switch

Só aparece com o Peanuts Native instalado, o Shizuku rodando com o Tandem autorizado e um perfil no Peanuts para aquele jogo e versão. Um jogo que ele já compilou mostra o selo **⚡ Nativo** no lugar. Veja [Jogos de Switch](switch.md#peanuts-native).

### A tela inferior está vazia ou mostra a coisa errada

Saia do Tandem com <kbd>Home</kbd> e volte; ele assume a segunda tela toda vez que vem para a frente. No Thor, confira se a tela inferior está ligada. Veja [A tela inferior](ayn-thor.md#the-bottom-screen).

### Um jogo fechou sozinho enquanto eu jogava

Jogos pesados (sobretudo de Switch) podem deixar o Android sem memória, e ele fecha apps em segundo plano, o Tandem entre eles, e os reinicia. Antes da 0.13, o Tandem podia voltar na tela superior e empurrar o jogo para trás, e o Android então fechava o jogo também. Agora o Tandem deixa o jogo na frente ao reiniciar. Um emulador também pode impedir que o Tandem seja fechado ligando-se ao serviço **GameKeepAlive** enquanto um jogo roda (a versão personalizada do Peanuts Native faz isso; desenvolvedores, vejam [ARCHITECTURE.md](../../../ARCHITECTURE.md)). Se um jogo ainda fechar, libere memória antes: **Sistema › Memória** mostra o que mais está rodando.

### Meu tempo de jogo parece errado

Sessões com menos de dez segundos não contam (o jogo ainda vira o último jogado), e uma sessão conta no máximo seis horas. O tempo só é registrado em jogos iniciados pelo Tandem. Para recomeçar o histórico de um jogo, <kbd>Y</kbd> › **Editar jogo** › **Redefinir e excluir** › **Redefinir histórico de jogo**.

### Relatar um bug

Logo depois do problema, escolha **Configurações › Jogo e sistema › Atualizações › Enviar um relatório de bug**. O Tandem cria um zip com a versão, o aparelho e o Android, as configurações relevantes e o próprio log, sem chaves de conta, senhas, e-mails, endereços IP, nomes de jogos e nomes de pastas e arquivos. Ele fica no armazenamento privado do Tandem, que nenhum outro app consegue ler, e nada é enviado: compartilhe pela janela.

Depois abra um [relatório de bug](https://github.com/ZahakJ/tandem/issues/new?template=bug_report.yml), anexe o zip e diga qual emulador estava envolvido e os passos até o problema. (Com um computador, `adb logcat -s Tandem` enquanto acontece também serve.)
