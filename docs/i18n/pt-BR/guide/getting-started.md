# Primeiros passos

Instale o Tandem, aponte para os seus jogos e passe pelas duas telas de permissão da primeira abertura. Leva poucos minutos.

## O que você precisa

Quatro coisas, e só as três primeiras são obrigatórias.

- Um portátil Android com **Android 11 ou mais novo**. O Tandem foi pensado para aparelhos de duas telas, como o AYN Thor, e também funciona com uma tela só.
- Os seus jogos, em qualquer pasta do dispositivo ou de um cartão SD (veja [abaixo](#put-your-games-in-place)).
- Os emuladores que você quer usar, instalados e abertos uma vez. Os que o Tandem já conhece estão em [Sistemas e emuladores](platforms.md#what-comes-built-in).
- Opcional: o [Shizuku](https://shizuku.rikka.app/), se você quer [retomar](resume.md) os jogos de onde parou.

> [!NOTE]
> O Tandem não vem com jogos, arquivos de BIOS nem emuladores, e nunca baixa nenhum.

## Instalar o app

- **GitHub Releases.** Baixe no portátil o `tandem-<version>.apk` mais novo na [página de lançamentos](https://github.com/ZahakJ/tandem/releases/latest) e abra-o. O Android pergunta uma vez se o navegador ou o gerenciador de arquivos pode instalar apps; permita.
- **Obtainium.** O [Obtainium](https://obtainium.imranr.dev/) instala apps direto do GitHub e os mantém atualizados. Toque em **Adicionar app**, cole `https://github.com/ZahakJ/tandem` e toque em **Adicionar**. Depois ele avisa quando sair um lançamento novo.

Todo APK lançado é assinado com a mesma chave, então a atualização se instala por cima da versão antiga e mantém os seus dados.

### Atualizações do app

Instalado pelo GitHub Releases, o Tandem se mantém em dia, e **nada é instalado sem você mandar**.

Uma vez por dia, com o Tandem aberto, ele pergunta ao GitHub o número do último lançamento (nada mais é enviado). Quando há um mais novo:

- uma mensagem avisa uma vez (**O Tandem 0.6.1 chegou · abra o Start para atualizar**), nunca por cima de um jogo;
- uma linha discreta **O Tandem 0.6.1 chegou** fica no painel do Start até você atualizar.

![O painel do Start com a linha O Tandem 0.6.1 chegou, A para atualizar.](../../site/assets/screenshots/guide/update-start-row.webp "Uma versão nova no painel do Start")

Para atualizar:

1. Aperte <kbd>A</kbd> nessa linha para ver o que vem: o salto da sua versão para a nova, o tamanho do download, o dia do lançamento e as notas. Se o lançamento tiver imagens, elas aparecem ao lado das notas: <kbd>L1</kbd> e <kbd>R1</kbd> (ou deslizar) passam por elas. <kbd>▲</kbd> <kbd>▼</kbd> rolam as notas.
2. Escolha **Atualizar** (ou **Agora não**).
3. O Tandem baixa o APK, confere e instala. Com o [Shizuku](resume.md) rodando, instala na hora; senão, o Android pergunta uma vez se permite instalações pelo Tandem e depois pede confirmação.

O Tandem reinicia na versão nova com os seus dados como estavam.

![O aviso de atualização: O Tandem 0.6.1 chegou, as notas da versão e os botões Atualizar e Agora não.](../../site/assets/screenshots/guide/update-popup.webp "Uma versão nova, pronta para instalar")

**Verificar na mão.** Em **Configurações › Jogo e sistema › Atualizações**, <kbd>A</kbd> em **Atualizações** pergunta ao GitHub na hora e mostra a situação: *Atualizado*, *0.6.1 disponível* (<kbd>A</kbd> abre as notas e o Atualizar), o andamento do download ou o que deu errado.

![Configurações › Jogo e sistema › Atualizações: Guia, Atualizações (0.13.1 · Atualizado, destacada, com o que faz ao lado), Novidades da 0.13, Mostrar as novidades, Verificar automaticamente e Enviar um relatório de bug.](../../site/assets/screenshots/guide/about-updates.webp "Atualizações nas Configurações")

<details>
<summary>Como o download é conferido e como desligar a verificação automática</summary>

Antes de instalar, o Tandem confere o APK com o `SHA256SUMS` do lançamento e com a chave de assinatura do próprio Tandem, então só um lançamento verdadeiro é instalado.

Desative **Configurações › Jogo e sistema › Atualizações › Verificar automaticamente** e o Tandem nunca pergunta ao GitHub por conta própria: sem mensagem, sem linha no painel do Start, e ele só atualiza quando você aperta <kbd>A</kbd> em **Atualizações** e depois em **Atualizar**. O modo privado também pula a verificação automática.

Você também pode atualizar na mão: baixe o novo `tandem-<version>.apk` na [página de lançamentos](https://github.com/ZahakJ/tandem/releases/latest) e abra-o, ou deixe o [Obtainium](https://obtainium.imranr.dev/) fazer isso. Versões compiladas sem o atualizador não têm nada disso.

</details>

### Novidades depois de atualizar

Na primeira vez que você abre uma versão nova (0.12, 0.13, 0.14…), o Pip mostra o que ela trouxe: alguns slides na tela superior, cada um com a novidade rodando ao vivo em sistemas de exemplo e uma ou duas linhas sobre ela. A tela inferior lista os slides, com o atual aceso.

- <kbd>◀</kbd> <kbd>▶</kbd>, <kbd>L1</kbd> <kbd>R1</kbd> ou deslizar vão e voltam (em árabe, <kbd>◀</kbd> é o próximo slide); <kbd>A</kbd> é **Próximo** e, no último, **Bora jogar!**; <kbd>B</kbd> fecha. Um toque em um ponto ou em um nome na tela inferior vai direto até ele.
- Aparece uma vez por versão. Uma atualização só de correções (0.9.1, 0.9.2) não mostra nada novo; se você pular versões, vê só a que tem agora. Uma instalação nova não mostra (as boas-vindas são o seu passeio).
- **Configurações › Jogo e sistema › Atualizações › Novidades da …** (a sua versão) mostra de novo quando você quiser, e **Mostrar as novidades** (ao lado) desliga a exibição automática.
- Com **Reduzir animações** ativado, os slides trocam com um esmaecimento e as imagens ficam paradas.

## Coloque os seus jogos no lugar

Os seus jogos podem ficar onde estão. Você aponta o Tandem para a pasta durante a configuração, e ela pode ter qualquer nome e qualquer organização.

A organização comum é uma pasta por sistema, e os nomes são flexíveis (`n3ds`, `3DS`, `Nintendo 3DS` e `3DS ROMs` funcionam):

```text
Games/
├─ 3DS/           Nintendo 3DS
├─ nds/           Nintendo DS
├─ Switch/        Nintendo Switch
├─ GBA/           Game Boy Advance
└─ PlayStation 2/
```

Outras organizações também funcionam:

- **A pasta de um só sistema** (`Games/3DS`) sozinha.
- **Tudo misturado em uma pasta.** Um arquivo que só um sistema roda (`.3ds`, `.nsp`, `.gba`, `.sfc`…) é achado onde estiver. Imagens de disco e arquivos compactados (`.iso`, `.chd`, `.zip`…) precisam de uma pasta com o nome do sistema.
- **Subpastas** dentro da pasta de um sistema (por exemplo `3DS/RPG/`) aparecem no Tandem como pastas, até três níveis.

A lista completa de nomes e tipos de arquivo por sistema está em [Sistemas e emuladores](platforms.md#what-comes-built-in).

> [!TIP]
> Jogos em mais de um lugar, ou em um cartão SD? Adicione cada pasta em **Configurações › Biblioteca e arte › Pastas de jogos**. Os jogos entram nos mesmos sistemas. Veja [A sua pasta de jogos](library.md#your-own-games-folder).

<details>
<summary>A pasta ROMs e o que nunca é tratado como jogo</summary>

`ROMs`, na raiz do armazenamento interno (`/storage/emulated/0/ROMs`), é a pasta do próprio Tandem, onde ele guarda os dados. Ela também é sempre lida em busca de jogos, só na organização de uma pasta por sistema (`ROMs/3ds`, `ROMs/switch`…; arquivos soltos na própria `ROMs` não são jogos). Se você já usa o ES-DE ou o Cocoon, os seus jogos provavelmente já estão lá.

Pastas de atualizações, DLC, patches ou mods nunca são tratadas como jogos.

</details>

A arte é opcional. Se você já buscou arte com outro frontend, ela provavelmente está em `ROMs/downloaded_media/`, e o Tandem a usa como está; vindo do Cocoon, a primeira verificação também traz a arte para a qual as gamelists dele apontam. [Sua biblioteca](library.md#artwork) explica quais pastas são lidas, e [Buscar a arte](#get-artwork), abaixo, traz o resto.

## Primeira abertura

O Pip recebe você com dois passos. Os dois são necessários uma vez, e o Tandem se lembra deles.

1. **Ler os seus jogos.** Aperte <kbd>A</kbd> para abrir a tela **Acesso a todos os arquivos** do Android, ative o Tandem e aperte <kbd>B</kbd> para voltar. Isso deixa o Tandem ler rápido os jogos e a arte.
2. **Escolha a sua pasta de jogos.** Aperte <kbd>A</kbd> e o seletor de pastas do Android abre (em `ROMs`, se você tiver). Vá até a pasta dos jogos, toque em **Usar esta pasta** e depois em **Permitir**. Alguns emuladores (como Eden, Cemu e melonDS) só abrem jogos compartilhados assim, e não pelo caminho do arquivo.

Se o Shizuku estiver instalado e rodando, aparece um terceiro passo, opcional: **Retomar jogos**. Aperte <kbd>A</kbd> e permita o Tandem no aviso do Shizuku. Você também pode fazer isso depois; veja [Retomar e Shizuku](resume.md).

Então o Tandem verifica as pastas. Na primeira vez, ele também procura gamelists do ES-DE e backups do Cocoon e traz o que encontrar: títulos, descrições, gêneros, favoritos, tempo de jogo e caminhos de arte. Uma mensagem do Pip diz quantos jogos foram atualizados. [Importar](importing.md) tem os detalhes.

### As boas-vindas

Depois da primeira verificação, o Pip guia você por algumas escolhas. Todo passo pode ser pulado: <kbd>A</kbd> escolhe, <kbd>B</kbd> volta um passo (no primeiro, **Pular tudo**). Aparece uma vez, e tudo o que há nele está depois nas Configurações.

1. **Qual idioma você prefere?** English, العربية, 日本語, 简体中文, Français, Español ou Português (Brasil), cada cartão cumprimentando você na própria escrita. O inglês começa destacado. Escolher um troca as duas telas na hora, então o resto das boas-vindas segue nesse idioma; **Configurações › Aparência › Idioma** muda depois (e também oferece o padrão do sistema).
2. **Qual início tem a sua cara?** Quatro visuais iniciais, desenhados ao vivo:
   - **Prateleiras aconchegantes**: linhas de jogos recentes, sistemas e coleções.
   - **Órbita**: sistemas em uma órbita de ícones redondos.
   - **Aparência de grade de ícones**: uma grade densa de ícones como a do 3DS (vem primeiro quando há arquivos do Cocoon).
   - **Minimalista**: uma lista compacta, sem música.

   **Configurações › Início e layout** tem os oito layouts a qualquer hora, e **Start › Layout** os experimenta ao vivo no seu próprio início.
3. **Achei as suas coisas do Cocoon** (só quando há arquivos do Cocoon no dispositivo): **Trazer a minha configuração do Cocoon** copia o início, o dock e o tema do Cocoon do backup mais novo, ou **Vestir** o pacote de tema dele.
4. **Arte e detalhes**: as fontes de arte, primeiro as que não pedem conta. **Obter o LaunchBox (105 MB, Wi-Fi)** baixa o índice do LaunchBox para ter arte sem conta; <kbd>A</kbd> em uma fonte mostra como configurá-la. Pode pular: veja [Buscar a arte](#get-artwork).
5. **Continue de onde parou**: permita o Tandem no Shizuku para [retomar](resume.md), ou **Pular por ora**.
6. **Tornar o Tandem a sua tela inicial?** Assim o <kbd>Home</kbd> sempre traz você de volta ao Tandem. O Android pede confirmação.
7. **Tudo pronto. Vamos jogar!** Os quatro botões que vale conhecer: <kbd>Y</kbd> opções, <kbd>X</kbd> busca (ou troca as telas no início), <kbd>Start</kbd> o painel do Start (segure para as configurações rápidas), <kbd>Select</kbd> surpreenda-me (segure para o seletor de jogos).

![O passo do início nas boas-vindas: Qual início tem a sua cara?, com quatro inícios desenhados lado a lado.](../../site/assets/screenshots/guide/welcome-home.webp "As boas-vindas: escolher um início")
![O passo de Arte e detalhes nas boas-vindas: seis blocos de fontes, LaunchBox e libretro prontos sem conta, os outros pedindo uma chave ou desativados, e Próximo.](../../site/assets/screenshots/guide/welcome-art.webp "As boas-vindas: fontes de arte")

## Buscar a arte

Dá para conseguir a maioria das capas, logos e descrições sem conta.

> [!TIP]
> **Arte sem conta:**
>
> 1. **Configurações › Biblioteca e arte › Configurar fontes › LaunchBox › Baixar** (um download único do índice do LaunchBox, cerca de 105 MB).
> 2. **Configurações › Biblioteca e arte › Buscar arte e detalhes › Iniciar a busca**.
>
> É o mais próximo da busca sem configuração do Cocoon: sem conta, sem chave, e os jogos são procurados no próprio portátil.

Isso dá à maioria dos sistemas capas, logos, arte principal, capturas de tela e descrições. Para ter mais, chaves gratuitas suas para SteamGridDB (melhor para PC e Switch), IGDB e ScreenScraper são opcionais, assim como o iiDB, com uma conta do iiSU (é dele também que vem o som de **Trechos de áudio**). [Arte e busca de detalhes](scraping.md) tem todos os passos, um exemplo completo e o que fazer quando a busca não acha nada.

<details>
<summary>Por que o Tandem não vem com chaves embutidas</summary>

Cada serviço entrega chaves a uma pessoa, em termos que não permitem publicá-las, e tudo o que está embutido em um app de código aberto pode ser lido por qualquer um.

</details>

## Como se achar

Um passeio rápido pelas duas telas e pelos botões que você mais vai usar.

A tela superior é a sua biblioteca. A aparência do início depende do layout escolhido (veja [Layouts do início](themes.md#home-layouts)); o início em Prateleiras tem até três linhas:

- **Continuar jogando**, os jogos mais recentes (um jogo ainda aberto vem primeiro).
- **Sistemas**, um cartão por sistema com pelo menos um jogo.
- **Coleções**: primeiro [Esta semana](library.md#this-week), depois Jogando, Na fila, Zerado, Favoritos, Mais jogados, Adicionados recentemente, Nunca jogados e Gêneros. Uma coleção aparece quando tem algo dentro.

![A tela superior: o início do Tandem como grade de ícones de sistemas, com o Nintendo 3DS destacado, os botões redondos da barra do sistema no meio do alto e um dock de apps embaixo.](../../site/assets/screenshots/home-top.webp "Tela superior: o início, aqui no layout de grade de ícones")
![A tela inferior no mesmo momento: um ícone grande do Nintendo 3DS com o número de jogos e o tempo de jogo.](../../site/assets/screenshots/home-bottom-system.webp "Tela inferior: detalhes do que está destacado")

A tela inferior mostra detalhes do que estiver destacado. O básico:

| Botão | O que faz |
| --- | --- |
| Direcional ou analógico esquerdo | Mover o cursor |
| <kbd>A</kbd> | Abrir, ou jogar o jogo destacado |
| <kbd>B</kbd> | Voltar |
| <kbd>Y</kbd> | O menu do jogo destacado |
| <kbd>X</kbd> | Buscar |
| <kbd>Start</kbd> | O painel do Start, onde ficam as Configurações |

A [referência dos botões](controls.md) lista todos.

No alto da maioria das telas fica a **barra superior**: onde você está, um aviso **✦ Buscando…** enquanto uma busca roda, **● 2 abertos** enquanto há jogos abertos (o [seletor de jogos](controls.md#the-game-switcher)), o botão de visualização dentro de um sistema (e **★ Estatísticas** e **◐ Rápido**, se você ativar), a bateria e o relógio. Aperte <kbd>▲</kbd> para chegar até ela e <kbd>▼</kbd> para voltar à página. (A grade de ícones não tem barra superior: os ícones ficam com a tela inteira.) Na tela inicial, a **barra do sistema** fica no meio da barra superior, ou da faixa do título na grade de ícones: botões redondos para Plaza, Estatísticas, Troféus, Diário, Galeria e Próximos, com uma prévia do destacado na outra tela (veja [A barra superior](controls.md#the-top-bar)).

![O menu do Y em The Legend of Zelda: The Wind Waker HD: Jogar, Favoritar, Status, Adicionar aos Próximos, Notas, Editar jogo e Opções de exibição.](../../site/assets/screenshots/guide/game-menu.webp "Y em um jogo")

Para jogar, destaque um jogo e aperte <kbd>A</kbd>. O Tandem o inicia no emulador do sistema. Quando você volta ao Tandem (com o <kbd>Home</kbd> ou fechando o emulador), o seu lugar na biblioteca está como você deixou.

## Próximos passos

- Tem um AYN Thor? [Configurar no AYN Thor](ayn-thor.md) tem dicas específicas.
- O que cada configuração faz, com o padrão: [Todas as configurações](settings.md).
- Arte para os seus jogos: [Arte e busca de detalhes](scraping.md).
- Adicionar um sistema ou outro emulador: [Sistemas e emuladores](platforms.md).
- Jogos de Switch no Eden Duo e no Peanuts Native, com um só save: [Jogos de Switch](switch.md).
- Fazer os jogos voltarem de onde pararam: [Retomar e Shizuku](resume.md).
- Criar um personagem e encontrar outros Tandems ao esbarrar neles: [Esbarrão e a Plaza](plaza.md).
- Algo não funciona: [Perguntas e problemas](faq.md).
