# Jogos de Switch: Eden Duo e Peanuts Native

Jogos de Switch podem rodar em quatro apps que o Tandem conhece: o **Eden Duo** (Eden com companheiros de jogo na segunda tela), o **Eden** comum, o **Peanuts Native**, que reconstrói um jogo seu para rodar sem emulador, e o **Asterwake**, um app nativo da mesma família. Esta página mostra como o Tandem escolhe entre eles, como compilar a versão nativa de um jogo e como manter um só save entre o Eden Duo e o Peanuts Native.

> [!TIP]
> Tudo aqui é opcional. Só com o Eden instalado, os jogos de Switch simplesmente abrem no Eden.

## Em qual app um jogo de Switch roda

O Tandem escolhe o app de cada jogo sozinho; você pode mudar por jogo.

| App | Quando o Tandem o usa |
| --- | --- |
| [Eden Duo](https://github.com/igawa6/eden-duo) | O primeiro emulador do Switch: o padrão de todo jogo de Switch enquanto estiver instalado |
| Eden | Quando o Eden Duo não está instalado, ou quando você o escolhe para um jogo |
| [Peanuts Native](https://github.com/igawa6/peanuts-native/releases) | Por padrão só nos jogos que ele compilou ([abaixo](#peanuts-native)); você pode escolhê-lo para qualquer jogo de Switch |
| Peanuts Native (versão personalizada) | Uma segunda versão do Peanuts Native com mais perfis de jogo, instalada ao lado da oficial com pacote próprio. O Tandem a trata como a oficial |
| [Asterwake](https://github.com/Link-248/asterwake/releases) | Quando você o escolhe para um jogo, ou quando nenhum outro app consegue rodá-lo ([abaixo](#asterwake)) |

Para um jogo, o Tandem decide assim:

1. **O emulador que você escolheu para ele é o usado** (<kbd>Y</kbd> › **Editar jogo** › **Jogar** › **Emulador**; veja [Escolher um emulador](library.md#choosing-an-emulator)). Peanuts Native e a versão personalizada dele estão nessa lista para todo jogo de Switch; para um jogo que o Tandem não sabe se o Peanuts preparou, a linha diz **Antes, precisa de Prepare no Peanuts**, e escolhê-la abre o Peanuts com o ID de título do jogo, quando o Tandem o conhece. O Asterwake também aparece; a linha dele diz **Inicia o jogo de forma nativa ou abre o app para prepará-lo**.
2. Senão, **um jogo que o Peanuts Native compilou roda nele**. Se os dois apps Peanuts o compilaram, roda no Peanuts Native oficial, o que é mantido em dia; um jogo que só a versão personalizada compilou roda nela.
3. Senão, o emulador do sistema (Eden Duo, depois Eden; **Configurações › Biblioteca e arte › Sistemas e emuladores** muda o do sistema). Um jogo que o Peanuts não compilou nunca vai para ele sem você escolher.

**Jogos de Switch 2** (ID de título começando em `04`, vindo da biblioteca do Peanuts, de um pacote Peanuts ou de um `[04…]` no nome do arquivo) na pasta `switch` rodam só na versão personalizada do Peanuts Native ou no Asterwake. O padrão deles é a versão personalizada enquanto estiver instalada, senão o Asterwake; a lista de emuladores avisa.

**A pasta `switch2`** é um sistema próprio, separado do Switch. Os jogos dela rodam no [Banana Native](https://git.eden-emu.dev/moceure/BananaNative/releases), que abre um jogo na hora quando já o preparou e, se não, abre a própria tela para prepará-lo. O Asterwake e a versão personalizada do Peanuts Native aparecem ao lado dele enquanto instalados; a versão personalizada é o padrão para um jogo que ela compilou. A pasta aceita pacotes `.nup` e dumps descompactados (`switch2/Some Game/base/exefs/main`), não `.nsp` nem `.xci`.

**Atualizações e extras não são jogos.** A atualização e o DLC de um jogo de Switch são dumps próprios, em geral na pasta do jogo. O Tandem os deixa de fora: um arquivo cujo nome tem marca de atualização ou DLC (`[UPD]`, `[UPD1.41]`, `[DLC …]`) ou um ID de título que não é o do jogo base (o de uma atualização termina em `800`, o de um extra em `1xxx`), e qualquer pasta com nome de atualizações ou DLC (`updates/`, `dlcs/`). Um arquivo cujo nome não diz nem uma coisa nem outra é um jogo. A pasta de um jogo que fica com um só jogo não aparece como pasta: o jogo é listado direto, e uma pasta com vários continua pasta. Uma pasta só com atualizações ou DLC não mostra nada, pois não há jogo para jogar.

**Jogos descompactados.** Um jogo guardado como pasta de arquivos em vez de um `.nsp` ou `.xci` (`switch/Some Game/base/exefs/main`, com `updates/` ao lado de `base/`) aparece como um jogo, com o nome da pasta. Nada de dentro aparece como jogo ou pasta. Só o Peanuts Native e o Asterwake rodam esses: por padrão, o app Peanuts que o compilou.

**Jogos guardados só como pacote Peanuts.** Um jogo que o Peanuts Native guarda como pacote `.nup` próprio, sem dump ao lado (`switch/Some Game/Some Game.nup`, com a pasta de trabalho `<title ID>-work/` junto), aparece como um jogo, com o nome do pacote. A pasta de trabalho nunca aparece como jogo. Quando o dump também está na biblioteca, só ele aparece. Esses rodam só no Peanuts, pelo ID de título, ou no Asterwake, pelo caminho do pacote; um jogo de Switch 2 (ID começando em `04`) roda na versão personalizada.

Para voltar à escolha automática depois de escolher um emulador, aperte <kbd>A</kbd> em **Emulador** e escolha o marcado como **Padrão**, o padrão do jogo (Peanuts Native para um jogo compilado, senão o primeiro emulador do sistema).

<details>
<summary>Nomes de pacote</summary>

| App | Pacote |
| --- | --- |
| Eden Duo | `io.github.zahakj.edenduo` ou `dev.igawa6.edenduo` (o primeiro quando os dois estão instalados) |
| Eden | `dev.eden.eden_emulator` |
| Peanuts Native | `dev.nxnative.android.peanuts` |
| Peanuts Native (versão personalizada) | `dev.nxnative.android.peanuts.plus` |
| Banana Native | `dev.bananative.android` |
| Asterwake | `dev.asterwake.android` |

</details>

## A tela do jogo no Eden Duo

Alguns jogos de Switch ganham uma segunda tela própria no display inferior.

Com o Eden Duo, o jogo abre como de costume na tela superior, com o Tandem embaixo. Quando o Eden Duo tem um companheiro para aquela versão exata do jogo, um botão **Tela do jogo** na tela inferior coloca ali a segunda tela do próprio jogo (um mapa, um inventário). **Ocultar**, no alto à direita, devolve a tela ao Tandem.

Na primeira vez, o Tandem dá a si mesmo a permissão de controle do Eden Duo pelo Shizuku. Veja [Durante o jogo](ayn-thor.md#while-you-play).

## Peanuts Native

O Peanuts Native constrói um jogo de Switch a partir da sua cópia, uma vez, no próprio portátil (de 5 a 40 minutos no Thor), e depois o roda de forma nativa. Configure-o primeiro no app dele; o Tandem só pergunta o que ele tem.

> [!IMPORTANT]
> **Precisa do [Shizuku](resume.md).** O Tandem lê a biblioteca do Peanuts e inicia compilações pelo comando de controle dele, que só o shell pode usar. Sem o Shizuku, o Tandem não sabe nada do Peanuts, e todo jogo de Switch roda no Eden Duo ou no Eden como antes.

| O que você vê | Onde | O que significa |
| --- | --- | --- |
| Selo **⚡ Nativo** | Na tela inferior com o jogo, e no painel do Destaque | O Peanuts o compilou: <kbd>A</kbd> joga de forma nativa |
| **Compilar versão nativa** | <kbd>Y</kbd> › **Editar jogo** › **Jogar** | O Peanuts tem um perfil para este jogo e versão e consegue compilá-lo. <kbd>A</kbd> inicia a compilação no app Peanuts mais completo que puder. O Pip diz "Compilando … de forma nativa. Leva de 5 a 40 minutos; você pode continuar jogando enquanto isso" |
| **Compilando de forma nativa** · `Importing · 31 %` | <kbd>Y</kbd> › **Editar jogo** › **Jogar**, durante a compilação | A etapa e o andamento da compilação. <kbd>A</kbd> pergunta de novo ao Peanuts |
| "O Peanuts Native não consegue compilar esta cópia: …" | Uma mensagem depois de pedir a compilação | O Peanuts recusou e diz o motivo (em geral uma versão sem perfil) |

Nenhuma linha aparece para um jogo sem perfil no Peanuts. O andamento também aparece no app do Peanuts.

![A tela inferior com um jogo de Switch compilado pelo Peanuts Native em destaque: a arte, o logo e o selo ⚡ Nativo.](../../site/assets/screenshots/guide/peanuts-native-badge.webp "Um jogo que o Peanuts Native compilou")

**A tela inferior.** O Peanuts Native desenha ele mesmo a segunda tela do jogo quando traz um companheiro para ele, então o Tandem deixa a tela inferior para ele (o estilo **Deixar com o emulador**). Em um jogo compilado sem companheiro, a tela inferior mostra a Arte do jogo do Tandem, como em qualquer outro. <kbd>Y</kbd> › **Editar jogo** › **Jogar** › **Tela inferior ao jogar** muda isso por jogo.

<details>
<summary>Como o Tandem acompanha o Peanuts</summary>

O Tandem pergunta ao Peanuts o que ele compilou quando o Tandem vem para a frente (no máximo a cada 30 segundos), e na hora quando você aperta <kbd>A</kbd> em **Compilando de forma nativa**.

Um jogo é associado à biblioteca do Peanuts pelo arquivo, pela pasta para onde o Peanuts o importou (`switch/Some Game.nsp` vira `switch/Some Game/Some Game.nup`), pela própria pasta no caso de jogo descompactado, ou pelo nome.

</details>

## Asterwake

O [Asterwake](https://github.com/Link-248/asterwake) roda de forma nativa jogos de Switch 2 e cada vez mais jogos de Switch. Ele é da mesma família do Peanuts Native e lê os mesmos pacotes `.nup`. Prepare o jogo primeiro no Asterwake (**Add game**, depois **Prepare**), com o acesso a todos os arquivos ativado. O Tandem não consegue ver quais jogos o Asterwake preparou, então só escolhe o Asterwake sozinho quando nenhum outro app consegue rodar o jogo; para os demais, escolha-o na lista de emuladores do jogo.

- **Iniciar um jogo.** O Tandem passa ao Asterwake o caminho do jogo: o `.nup` que o Peanuts fez a partir de um dump (`switch/Some Game/Some Game.nup`), quando existe, senão o próprio arquivo ou pasta do jogo. Um jogo que o Asterwake já preparou abre na hora. Qualquer outro abre o Asterwake com o jogo, para adicioná-lo ou prepará-lo; depois é só iniciá-lo de novo pelo Tandem.
- **Não precisa do Shizuku**, e não há selo **⚡ Nativo**: o selo vem da biblioteca do Peanuts.
- **A tela inferior.** No Thor, o próprio Asterwake preenche a tela inferior durante o jogo (estatísticas, a capa do jogo, um companheiro ou preto: **Settings › Display › Lower screen** no Asterwake), então o Tandem deixa a tela inferior para ele (**Deixar com o emulador**). Em outros portáteis o Asterwake não mexe nessa tela, e o Tandem mostra a arte do jogo como sempre. <kbd>Y</kbd> › **Editar jogo** › **Jogar** › **Tela inferior ao jogar** muda isso por jogo.
- **Os saves** ficam no Asterwake: não acompanham o jogo para o Eden Duo nem para o Peanuts.

## Um só save entre Eden Duo e Peanuts Native

Jogue em um dos apps e continue no outro.

Um jogo compilado pelo Peanuts Native tem um save próprio, separado do do Eden Duo. O Tandem mantém os dois em dia: logo antes de um app iniciar um jogo que o outro também tem, ele copia o save **mais novo** por cima do que vai ser jogado. Jogue uma hora no Eden Duo, inicie o jogo pelo Tandem no Peanuts e você continua do save do Eden Duo; volte ao Eden Duo e continua do nativo.

Os dois apps Peanuts também guardam cada um o seu save. Iniciar um jogo em um deles copia antes o save mais novo do outro, então mudar um jogo entre o Peanuts Native e a versão personalizada dele nunca perde progresso.

Quando copia, o Pip diz **Continuado a partir do seu save do Eden Duo** ou **Continuado a partir do seu save nativo**. Quando os dois têm a mesma idade, nada é copiado e nada é dito.

### O que é preciso

- **Eden Duo** (não o Eden comum) e o app Peanuts que compilou o jogo, os dois instalados.
- **Shizuku, em um portátil com root.** Sem root, o Pip diz "Não foi possível passar o save: o root não está disponível. Os dois saves continuam como estavam".
- **O jogo iniciado pelo Tandem.** Um jogo iniciado pelo menu do Eden Duo ou do Peanuts não é sincronizado; o próximo início pelo Tandem acerta tudo.

> [!NOTE]
> Um jogo ainda aberto nunca é sincronizado (o save que vale é o da memória): feche-o antes, ou ele só será trazido de volta como está.

<details>
<summary>Por que precisa de root</summary>

Os dois saves ficam em pastas privadas de outros apps, e um save precisa manter o dono e o rótulo SELinux, senão o jogo o considera corrompido; por isso a cópia roda como root (`su`) pelo Shizuku.

</details>

### Backups

Antes de sobrescrever um save, o Tandem o copia inteiro e mantém os 20 backups mais novos por jogo e app. O Tandem nunca restaura um sozinho: para voltar, copie os arquivos de um backup por cima do save com um gerenciador de arquivos com root, com nenhum dos dois apps rodando.

<details>
<summary>Onde ficam os backups</summary>

```text
ROMs/tandem/save-sync/backups/<title ID>/eden/<date-time>/       an Eden Duo save that was replaced
ROMs/tandem/save-sync/backups/<title ID>/peanuts/<date-time>/    a Peanuts save that was replaced
```

`<title ID>` é o ID de título de 16 dígitos do jogo, e `<date-time>` é como `20261116-213005`. Backups além dos 20 mais novos são apagados.

</details>

### Animal Crossing: New Horizons

O Animal Crossing guarda a conta do dono da ilha dentro do save, e o Eden Duo e o Peanuts Native têm contas diferentes, então uma cópia simples faria o morador parecer não vinculado a nenhuma conta. O Tandem coloca a conta do outro app na cópia no caminho.

<details>
<summary>Como funciona a troca de conta</summary>

O Tandem descriptografa o save, troca a conta, corrige as somas de verificação e criptografa de novo. Só faz isso em saves da versão 3.0.x com somas corretas e que tenham a conta exatamente uma vez; senão não copia nada, os dois saves ficam como estavam, e o Pip diz o motivo.

</details>

### Quando algo dá errado

Uma cópia que falha nunca deixa você com um save quebrado.

Cada parte de um save é preparada antes de qualquer escrita, então uma recusa não muda nada. O save que vai ser substituído é antes copiado para os [backups](#backups), e o novo entra inteiro: o save é o antigo ou o novo, nunca metade de cada. Se a cópia falhar, o Pip avisa com o motivo, e os dois saves ficam como estavam.
