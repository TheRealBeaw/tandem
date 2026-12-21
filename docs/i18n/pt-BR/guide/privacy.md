# Privacidade e busca de arte

Sua biblioteca e seu histórico de jogo ficam no seu portátil. O Tandem não tem análise de uso, telemetria, anúncios nem conta própria, e só fica online para recursos que você inicia: buscar arte e detalhes, conquistas do RetroAchievements ou da Steam se você entrar na conta, o status do Discord se você conectar e a galeria de visuais quando você a abre. As duas exceções são uma verificação diária de nova versão do Tandem e a arte dos atalhos da Steam, ambas explicadas abaixo. O [Esbarrão](#bump), se você ativar, troca um pequeno cartão com os Tandems ao alcance do Bluetooth e nunca fica online.

## Quando o Tandem usa a rede

Aqui está cada momento em que o Tandem fala com a internet. Quase todos começam com algo que você faz; os dois últimos (marcados como exceções) são os únicos que acontecem sozinhos.

- **Busca de arte e detalhes**: **Configurações › Biblioteca e arte › Buscar arte e detalhes**, <kbd>Y</kbd> › **Buscar arte e detalhes** em um sistema, ou **Buscar arte** na tela de edição de um jogo (<kbd>Y</kbd> › **Editar jogo**). Uma busca que você inicia continua em segundo plano, com o progresso na tela inferior, até terminar ou você pará-la.
- **Escolher entre os resultados** na tela de edição de um jogo, que pede às suas fontes imagens só daquele jogo.
- **Buscar arte dos sistemas** (**Configurações › Aparência › Ícones de sistemas**, a tela **Buscar arte e detalhes**, ou **Editar › Aparência › Arte** de um sistema), que busca fotos, logos e fundos dos próprios sistemas, nunca nada sobre os seus jogos. Veja [Arte dos sistemas](scraping.md#system-art).
- **Testar** no cartão de uma fonte, que pesquisa um jogo bem conhecido, nunca um dos seus.
- **O banco de dados do LaunchBox**, baixado só depois que você concorda. Uma busca que você inicia atualiza uma cópia com mais de um mês, apenas no Wi-Fi.
- **RetroAchievements**, só depois que você entra com seu nome de usuário e sua chave da API web: seu perfil e desbloqueios recentes em Estatísticas › Conquistas, o progresso de um jogo quando ele está destacado (no máximo a cada dez minutos), a lista inteira quando você abre <kbd>Y</kbd> › **Conquistas** (ou a página **Conquistas** durante o jogo, quando nada foi guardado antes), e a página de correspondência **Conquistas** de um jogo (tela de edição › **Detalhes**) quando você a abre. Os comentários de uma conquista (dicas de jogadores) só são buscados quando você aperta <kbd>A</kbd> ou toca nela, nunca antes. Nada é verificado enquanto você joga, e nunca para um jogo oculto.
- **Conquistas da Steam**, só depois que você informa sua própria chave da Steam Web API e sua conta: quando você entra, quando escolhe **Buscar conquistas**, quando um jogo da Steam está destacado (no máximo a cada dez minutos) e uma vez quando você volta de jogar um (nunca para um jogo oculto).
- **Status do Discord**, só depois que você conecta sua conta do Discord, e apenas enquanto um jogo roda (veja [Status do Discord](#discord-status)).
- **Obter um visual** (**Configurações › Aparência › Obter um visual**): ao abrir, lê no GitHub a lista da galeria da comunidade, depois as imagens de prévia dos visuais mostrados, e o arquivo de um visual quando você o escolhe. **De um link**, ou um link `tandem://look` de um código QR, baixa um arquivo, depois que você diz sim. Sem conta, e nada sobre você ou seus jogos é enviado. Veja [Como compartilhar visuais](themes.md#sharing-looks).
- **A verificação de atualização**, a primeira exceção: uma vez por dia enquanto o Tandem está aberto (e quando você aperta <kbd>A</kbd> em **Configurações › Jogo e sistema › Atualizações › Atualizações**), o Tandem pergunta ao GitHub o número da versão mais recente. Nada sobre você é enviado além do que qualquer download leva (seu endereço IP). Abrir a janela de atualização também baixa as capturas de tela da versão, quando houver, para a prévia. O novo APK só é baixado quando você aperta **Atualizar**. **Verificar automaticamente** (no mesmo lugar) desativa a verificação, o modo privado a pula, e versões compiladas sem atualização automática não a têm. Veja [Atualizações do app](getting-started.md#software-updates).
- **Arte dos atalhos da Steam**, a segunda exceção: depois de uma verificação da biblioteca, um jogo de Windows que é um atalho `.steam` (ou um jogo da Steam instalado no DroidDeck ou no GameNative) e ainda não tem capa, arte principal ou logo as recebe das imagens públicas da loja da Steam, pelo app id. Sem conta, sem chave, nada mais é enviado, nunca para um jogo oculto e nunca no modo privado. Para evitar isso, coloque as imagens você mesmo ([Arte do Windows e da Steam](library.md#windows-and-steam-games)).

O Tandem nunca busca arte por conta própria nem de forma agendada. O Peanuts Native, a sincronização de saves do Switch ([Jogos de Switch](switch.md)) e a leitura dos jogos instalados no DroidDeck e no GameNative ([como](library.md#games-installed-in-droiddeck-and-gamenative)) funcionam só no aparelho, pelo Shizuku, e nunca ficam online: as imagens deles são copiadas do que os apps já têm.

> [!TIP]
> No [modo privado](#private-mode) nada disso acontece: o Tandem fica offline.

<details>
<summary>As permissões por trás disso</summary>

O Tandem declara a permissão `INTERNET` do Android apenas para a busca de arte, o RetroAchievements, as conquistas da Steam, o status do Discord, a galeria de visuais e a própria verificação de atualização; não há relatórios de falhas. Veja o [manifesto](../../../../app/src/main/AndroidManifest.xml) e o código. A `ACCESS_NETWORK_STATE` serve só para avisar você antes de um download grande usando dados móveis.

</details>

## O que é enviado, e para quem

É exatamente isto que cada serviço recebe. Cada fonte pode ser desativada em **Configurações › Biblioteca e arte › Configurar fontes**; uma fonte desativada nunca é contatada.

| Serviço | Quando | O que recebe |
| --- | --- | --- |
| LaunchBox | Ativado por padrão, sem conta | Nada sobre os seus jogos: o banco de dados inteiro é baixado e os jogos são identificados no aparelho. Depois, as imagens que você recebe são baixadas pelo nome. |
| Miniaturas do libretro | Ativado por padrão, sem conta | A listagem da pasta de um sistema, uma vez por semana; depois, nomes de imagens montados a partir do nome do arquivo ou do título do jogo. |
| ScreenScraper | Só com suas próprias credenciais | Seu login e ID de desenvolvedor e, para cada jogo, nome do arquivo, tamanho, sistema e checksum (para arquivos de até 64 MB), ou o título quando o arquivo não é reconhecido. |
| IGDB | Só com seu próprio client ID e secret da Twitch | Seu client ID e secret (para a Twitch, em troca de um token de curta duração), depois o título e o sistema do jogo. |
| iiDB | Só com sua própria chave de API | Título do jogo, sistema e região preferida. A chave só é enviada à API do iiDB e fica fora dos backups. |
| SteamGridDB | Só com sua própria chave de API | Sua chave de API e o título do jogo. |
| HowLongToBeat | Desativado até você ativar | O título do jogo. |
| Arte dos sistemas: Wikidata e Wikimedia Commons | Quando você busca arte dos sistemas; sem conta | Wikidata: os ids do Wikidata dos seus sistemas, em uma consulta. Commons: os nomes de arquivo que o Wikidata devolveu. Depois, as imagens, pelos endereços. |
| Arte dos sistemas: ícones do RetroArch (no GitHub) | Quando você busca arte dos sistemas; sem conta | O nome libretro de cada sistema (“Nintendo - Game Boy”), como parte do endereço do ícone. |
| Arte dos sistemas: ScreenScraper e IGDB | Quando você busca arte dos sistemas, só se ativados e configurados | ScreenScraper: seu login e ID de desenvolvedor, para ler a lista de todos os sistemas (quais deles você tem não é enviado), depois as imagens. IGDB: seu client ID e secret (para a Twitch), depois os ids do IGDB dos seus sistemas. |
| RetroAchievements | Só com a conta conectada | Seu nome de usuário e chave da API web, a lista pública de jogos do sistema (guardada por uma semana), o ID de um jogo identificado para obter seu progresso e a lista dele, e o ID de uma conquista cujas dicas você abre. Os jogos são identificados por um hash calculado no aparelho (também para jogos em disco: PlayStation, PlayStation 2, PSP, Sega CD, Saturn, PC Engine CD); o arquivo e o hash nunca são enviados, o hash só é comparado com a lista no aparelho. As imagens dos emblemas vêm de media.retroachievements.org. |
| Imagens da loja da Steam | Depois de uma verificação, para atalhos `.steam` sem arte | O app id do atalho, como parte do endereço da imagem. |
| Steam Web API | Só com sua própria chave e conta | Sua chave e seu SteamID64 (ou o nome de perfil que você digitou, uma vez, para encontrá-lo), e o app id de cada jogo da Steam na biblioteca, para ler as conquistas com nomes e ícones. A porcentagem de jogadores que têm cada uma é pedida só com o app id. |
| Discord | Só depois que você conecta sua conta (as versões oficiais do Tandem incluem o recurso; uma compilada do código pode não incluir) | Enquanto um jogo roda: o título, a capa e quando você começou. A conexão com o Discord fica aberta só enquanto você joga e por um minuto depois. |
| A galeria de visuais (GitHub) | Quando você abre **Obter um visual**, e quando escolhe um visual ou um link | Nada sobre você: pedidos da lista da galeria, das imagens de prévia e do visual escolhido. A lista só é pedida de novo quando muda. |

> [!IMPORTANT]
> **Jogos ocultos nunca são enviados a lugar nenhum**, e nenhum jogo de uma pasta ou sistema oculto também. Eles ficam fora de toda busca de arte e de conquistas, **Buscar arte** e **Escolher entre os resultados** não funcionam para eles, e eles nunca aparecem no seu status do Discord. O backup na nuvem do Android não leva nada do Tandem, já que os arquivos dele citam seus jogos; só uma transferência direta para o seu próprio aparelho novo os copia.

Cada serviço tem a própria política de privacidade, que vale para o que você envia a ele. [docs/PRIVACY.md](../../../PRIVACY.md) lista cada endereço em detalhes.

## Status do Discord

O Tandem pode mostrar o que você joga no seu status do Discord: “Jogando” e o título do jogo, a capa e há quanto tempo você está jogando. O status some quando você para. Fica desativado até você conectar sua conta em **Configurações › Biblioteca e arte › Contas › Status do Discord**: o Discord (ou o navegador, sem o app do Discord) pede que você autorize o Tandem, uma vez. O Tandem nunca pede sua senha do Discord e nunca a vê.

- Jogos ocultos, e jogos em pastas ou sistemas ocultos, nunca aparecem, e nada é enviado com o modo privado ativado (nem uma busca de capa).
- O bloco **Status do Discord** nas **Configurações rápidas** (segure <kbd>Start</kbd>) pausa e reativa o status, sem desconectar; desativar limpa seu status na hora.
- O Tandem guarda só o token que o Discord fornece, no armazenamento privado, fora dos backups do Tandem e do Android. **Desconectar o Discord** (a linha logo abaixo) limpa seu status, revoga o token no Discord e o esquece. Remover o Tandem em **Aplicativos autorizados** nas configurações do Discord também funciona.
- O status usa o Social SDK do próprio Discord, que não é de código aberto. As versões do Tandem (e as atualizações que o Tandem instala) o incluem, ainda desativado até você conectar; o repositório de código não o traz, então uma versão compilada sem ele não tem status do Discord e nunca contata o Discord. Veja [Como compilar o código](building.md#discord-status).

## Esbarrão

O [Esbarrão](plaza.md) troca um pequeno cartão com outros Tandems em que você esbarra, por Bluetooth LE. Ele nunca fica online e
fica desativado até você ativar em **Configurações › Jogo e sistema › Esbarrão**.

- **O que sai, e para quem**: seu cartão, só para Tandems ao alcance do Bluetooth, só enquanto o Esbarrão está ativado e
  rodando: seu personagem, o nome que você deu a ele, uma saudação pronta (nunca texto livre), o título do seu jogo favorito se
  você escolheu um, o título do último que jogou só se você compartilhar, em quantos Tandems você já esbarrou e a chave pública
  que assina o cartão. **O que os outros veem** (na mesma página) mostra exatamente isso, a partir do seu cartão atual. Jogos ocultos
  nunca aparecem nele.
- **O que nunca sai**: sua localização, contas, qualquer coisa que você digitou, sua biblioteca, tempo de jogo, arquivos e nada
  pela internet. O Tandem não pede a permissão de localização; a permissão **Dispositivos por perto** do Android é
  declarada como “nunca para localização”.
- **No ar**: um anúncio com o serviço do Esbarrão e um código aleatório que muda a cada 15 minutos, mais ou menos.
  Sem nome, sem nome Bluetooth e sem número fixo, então ninguém consegue saber, só escutando, que é o mesmo portátil de um quarto de hora
  para o outro. A troca em si é uma conexão Bluetooth curta; cada cartão é assinado sobre um número aleatório novo
  do outro lado, então não pode ser forjado nem gravado e repetido. Ele não é criptografado: alguém escutando
  por perto poderia ler o cartão enquanto ele passa, o que não é mais do que qualquer pessoa em quem você esbarra vê na Plaza dela.
  Quem se conecta fica sabendo a sua chave do Esbarrão e quem troca com você recebe o seu cartão, então um aparelho feito
  para falar Esbarrão consegue reconhecer o seu portátil depois que o código muda (até alguém que você bloqueou, com uma
  chave nova dele): o código que muda só impede o rastreamento por escuta. Alguém com dois rádios também poderia
  retransmitir uma troca entre dois Tandem que não estão perto.
- **Quando roda**: só enquanto o Tandem está na frente, a menos que você ative **Esbarrão ao jogar**, que o mantém funcionando
  nos jogos, com uma notificação. O modo privado o pausa e fecha a Plaza.
- **As pessoas que você encontrou** ficam no seu portátil (`plaza.json`). **Ocultar**, **Bloquear** (pela chave: os cartões delas são recusados e
  nunca respondidos) e **Limpar a Plaza** estão na Plaza e na página de configurações.

## Jogos, pastas e sistemas ocultos

Um só lugar lista tudo o que você ocultou, para nada se perder. <kbd>Start</kbd> › **Ocultos** mostra jogos, pastas, sistemas e pastas do Início:

- <kbd>A</kbd> reexibe um item.
- <kbd>Y</kbd> mostra só aquele até os jogos ocultos serem guardados de novo.
- A linha de cima mostra ou guarda todos.

A linha no Start só aparece quando há algo oculto. No modo privado, ela só aparece enquanto o seu PIN mantém os jogos ocultos à mostra, assim nada no menu Start sugere que existe algo oculto. Mostrar algo não muda o que é enviado: continua fora da busca de arte e das conquistas.

Ocultar não pergunta nada: a mensagem diz que foi ocultado, e <kbd>Select</kbd> (ou um toque na mensagem) desfaz por 6 segundos. Depois disso, <kbd>Start</kbd> › **Ocultos** traz de volta.

## Modo privado

Sem o modo privado, qualquer pessoa com o seu portátil na mão pode ativar **Mostrar jogos ocultos**. O modo privado coloca os jogos ocultos atrás de um PIN e mantém o Tandem offline. Ative em **Configurações › Jogo e sistema › Privacidade e ocultos › Modo privado**, ou aperte <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd> em qualquer lugar do Tandem.

- **O PIN.** Na primeira vez, o Tandem pede que você escolha um PIN de 4 a 6 dígitos, duas vezes. Digite com o direcional e <kbd>A</kbd> no teclado numérico, ou toque nas teclas; <kbd>X</kbd> apaga, <kbd>Start</kbd> é OK, <kbd>B</kbd> cancela. **Configurações › Jogo e sistema › Privacidade e ocultos › PIN do modo privado** troca o PIN, depois de pedir o atual.
- **Mostrar jogos ocultos** pede o PIN: <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd>, **Configurações › Jogo e sistema › Privacidade e ocultos › Mostrar jogos ocultos** ou um menu Exibir, ou a linha de cima de <kbd>Start</kbd> › **Ocultos**. Guardar nunca pede: <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd> de novo, **Guardar**, ou o protetor de tela, que guarda sozinho.
- **Desativar o modo privado** também pede o PIN.
- **O atalho rápido.** Com o modo privado desativado, <kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd> o ativa na hora (pedindo para escolher um PIN antes só se ainda não houver um), e os jogos ocultos que estavam à mostra saem de vista.
- **Tentativas erradas.** Depois de três PINs errados seguidos, cada nova tentativa precisa esperar: 30 segundos, depois 1 minuto, 2, 4 e assim por diante, até 30 minutos. A contagem sobrevive a um reinício.
- **Esqueceu o PIN?** Aperte <kbd>Y</kbd> (ou toque em **Esqueci**) no teclado do PIN e inicie a espera. Tudo o que está oculto continua oculto. Depois de 24 horas, o teclado deixa você escolher um novo PIN, e antes disso tudo o que estava à mostra é guardado. Digitar o PIN certo antes do prazo cancela a espera. Nada contorna um PIN esquecido mais rápido, e a ideia é essa: quem fica com o seu portátil por um tempo não consegue usar o PIN esquecido para ver seus jogos ocultos.
- **Modo privado de antes do PIN.** Se o modo privado já estava ativado quando você atualizou o Tandem (ou um backup restaurado o ativou), ainda não há PIN: na primeira vez que algo pedir, você escolhe um.

> [!WARNING]
> O PIN mantém os jogos ocultos fora do Tandem. Não é criptografia: os arquivos dos jogos continuam nas suas pastas de jogos, onde um gerenciador de arquivos ou um emulador ainda pode vê-los.

<details>
<summary>Como o PIN é guardado</summary>

O PIN em si nunca é guardado, só um hash com salt dele (PBKDF2), em `private-pin.json` no armazenamento sem backup do Tandem. Ele nunca entra nos backups do Tandem, nos backups do Android nem em transferências entre aparelhos, então restaurar um backup nunca traz de volta um PIN antigo. Limpar o armazenamento do Tandem ou desinstalá-lo também remove o PIN.

</details>

### Como ficar offline

Com o modo privado ativado, o próprio Tandem não envia nada para a internet:

- Nada de busca de arte, **Buscar arte**, **Escolher entre os resultados**, testes de fontes ou download do banco do LaunchBox; eles avisam que o modo privado mantém o Tandem offline. Uma busca em andamento para quando o modo privado é ativado.
- Nada de RetroAchievements: sem progresso, perfil, listas de jogos, dicas ou login; a lista de um jogo mostra o que foi guardado antes.
- Nada de conquistas da Steam: sem consultas, sem login; o que foi buscado antes continua aparecendo.
- Nada de status do Discord, nem busca de capas para ele.
- Nada de galeria de visuais nem download de visuais; um arquivo `.tandem` que você escolher ainda é importado.
- Nada de imagens da web: só aparecem as que já estão no cache de imagens do Tandem.
- Nada de Esbarrão: ele pausa (nada é anunciado nem escutado) e a Plaza fica fechada.

Nada é guardado para enviar depois. Desativar o modo privado só volta a permitir a próxima consulta que você iniciar.

**Configurações › Jogo e sistema › Privacidade e ocultos › Offline para jogos ocultos** (desativado por padrão, precisa do [Shizuku](resume.md)) vai além. Quando um jogo oculto começa no modo privado (ou seja, depois que o seu PIN o trouxe à mostra), o Tandem ativa primeiro o modo avião do Android e desliga também o Wi-Fi se o Android o mantiver ligado no modo avião. Isso mantém o próprio emulador, e todos os outros apps, offline enquanto o jogo roda: as conquistas dele, netplay, verificações de atualização ou rich presence.

<details>
<summary>Como o Tandem fica offline e volta</summary>

- Quando a sessão do jogo termina, o Tandem devolve o modo avião e o Wi-Fi como estavam: quando você volta ao Tandem, quando o jogo fecha ou trava (o Tandem verifica a cada poucos segundos enquanto a tela inferior mostra o jogo), ou quando o Tandem inicia de novo depois de ser fechado sem nenhum jogo aberto.
- Um modo avião que já estava ativado continua ativado: o Tandem só desativa o que ele mesmo ativou.
- O Tandem anota o que mudou assim que muda (`offline.json`, no mesmo armazenamento sem backup), para poder desfazer mesmo depois de um reinício.
- Se o Tandem não consegue confirmar que o portátil está offline (o Shizuku não está rodando, ou o Android recusa), o jogo não inicia. O Pip diz “Não foi possível ficar offline, o jogo não foi iniciado”, sem citar o nome do jogo, e oferece **Iniciar mesmo assim**.
- **Até fechar** (a primeira opção depois de Desativado) mantém o modo avião quando você volta ao Tandem com o jogo oculto ainda aberto por trás, onde ele ainda poderia sincronizar. O Tandem verifica a cada 20 segundos e religa as conexões quando o app do emulador fecha. Guardar os jogos ocultos de novo (<kbd>L1</kbd> + <kbd>R1</kbd> + <kbd>Select</kbd>) religa na hora. Com **Enquanto joga**, voltar ao Tandem encerra a sessão e o portátil fica online de novo; retomar o jogo o deixa offline outra vez.

</details>

O que isso não cobre: o que um emulador salvou offline e envia quando o portátil volta a ficar online, e jogos ou apps iniciados fora do Tandem. Para qualquer coisa que nunca pode ficar online, desative também os recursos de rede do próprio emulador (RetroAchievements, netplay, saves na nuvem) nas configurações dele.

## O que o Tandem guarda

Tudo o que o Tandem sabe fica no seu aparelho. Aqui está cada item, onde ele fica e por quê:

| O quê | Onde | Por quê |
| --- | --- | --- |
| Detalhes de cada jogo: título, descrição, gêneros, ano, nota, favorito, oculto, emulador escolhido, caminhos das artes | `library.json` no armazenamento privado do Tandem | Para mostrar sua biblioteca |
| Histórico de jogo: número de partidas, tempo total, última vez jogado, primeira vez visto | `library.json` | Continuar jogando, Mais jogados, ordenação |
| Esta semana: se aparece, os jogos que você disse que não são para você, o que o quadro mostrou nas últimas oito semanas, os novos sorteios desta semana e um número aleatório criado uma vez no portátil | `week.json` no armazenamento privado do Tandem | Para manter o mesmo quadro a semana toda e não se repetir. As escolhas e o seu gosto são calculados no portátil a cada vez; nada é enviado a lugar nenhum, e jogos ocultos nunca participam. Entra nos backups do Tandem junto com os dados dos jogos, nunca em um visual compartilhado. Veja [Esta semana](library.md#this-week) |
| Configurações | `settings.json` no armazenamento privado do Tandem | Para lembrar suas escolhas |
| Esbarrão: as opções dele, seu cartão (Eu), as pessoas em quem você esbarrou (o cartão mais recente, quantas vezes e quando, acenos) e as chaves que você bloqueou | `plaza.json` no armazenamento privado do Tandem | Para a Plaza. Entra nos backups do Tandem junto com os dados dos jogos, nunca em um visual compartilhado e nunca no backup na nuvem do Android (guarda cartões de outras pessoas). Veja [Esbarrão](plaza.md) |
| Sua chave do Esbarrão (uma semente de 32 bytes) | `pass-identity.bin` no armazenamento privado sem backup do Tandem, selada com uma chave que fica no keystore do Android | Para assinar seu cartão. Nunca entra nos backups do Tandem, nos do Android nem em transferências: um portátil novo cria uma chave nova |
| Notas do diário e sessões de jogo | Armazenamento privado do Tandem | O diário e a tela de estatísticas |
| Notas, com capturas de tela e desenhos | `ROMs/notes/<notebook>/` como arquivos Markdown simples, imagens em `<note>.assets/` | Para serem suas: legíveis em qualquer app e mantidas depois de desinstalar. Nunca são enviadas a lugar nenhum; qualquer app com acesso ao armazenamento pode lê-las. O caderno de um jogo oculto fica fora das listas do Tandem enquanto os jogos ocultos estão guardados. Veja [Notas](notes.md) |
| Chaves e logins de busca de arte (ScreenScraper, IGDB, SteamGridDB), sua chave do RetroAchievements e sua chave da Steam Web API e conta | `scraping.json`, `achievements.json` e `steam.json` no armazenamento privado do Tandem | Para falar com os serviços que você configurou. Ficam fora dos backups do Tandem a menos que você os inclua, e nunca entram no backup na nuvem do Android |
| Seu progresso do RetroAchievements em cada jogo que você abriu ou destacou, como foi buscado por último | `ra/progress-<game id>.json` no armazenamento privado do Tandem (ao lado de `ra/console-<id>.json`, a lista pública de jogos de cada sistema) | Para mostrar a lista de um jogo na hora, e offline. Não entra em nenhum backup. **Sair** apaga esses arquivos; as dicas de jogadores ficam só na memória até o Tandem fechar |
| As conquistas dos seus jogos da Steam, como foram buscadas por último | `steam/<app id>.json` no armazenamento privado do Tandem | Para mostrá-las na hora e saber o que é novo depois de uma sessão. Não entra em nenhum backup; é buscado de novo no aparelho. **Sair** da Steam apaga esses arquivos |
| Seu token do Discord, se você conectou o Discord | `discord.json` no armazenamento privado sem backup do Tandem | Para mostrar seu status. Nunca entra nos backups do Tandem nem do Android; **Desconectar o Discord** o apaga |
| Um hash com salt do seu PIN do modo privado e a contagem de tentativas erradas | `private-pin.json` no armazenamento privado sem backup do Tandem | Para conferir o PIN. Nunca entra nos backups do Tandem nem do Android |
| O que o Tandem desativou para ficar offline por um jogo oculto | `offline.json` no armazenamento privado sem backup do Tandem, só enquanto está offline | Para devolver o modo avião e o Wi-Fi, mesmo depois de um reinício |
| Artes, logos e vídeos curtos baixados | `ROMs/downloaded_media/<system>/…` | Para ficarem com você, na organização que outros frontends leem. **Limpar mídia baixada** remove só o que o Tandem baixou |
| Arte dos sistemas que você buscou (fotos dos consoles, logos, fundos) e quem fez cada uma | `ROMs/tandem/art/systems/<system>/`, com `credits.json`; os ícones e artes principais feitos a partir delas no cache do Tandem | Para vestir seus sistemas. Nunca entra em um visual compartilhado; **Limpar mídia baixada** a remove. Veja [Arte dos sistemas](scraping.md#system-art) |
| Saves do Switch substituídos pela sincronização de saves | `ROMs/tandem/save-sync/backups/<title ID>/<app>/` | Para um save sobrescrito poder voltar. Os 20 mais novos por jogo e app são mantidos. Veja [Jogos de Switch](switch.md#backups) |
| Manuais e guias de jogos, e a página em que cada um parou | `ROMs/manuals/<system>/` (seus arquivos e cópias dos que você escolhe na tela de edição de um jogo); `manual-pages.json` no armazenamento privado do Tandem | Para ler em qualquer uma das telas. Nunca são enviados a lugar nenhum nem apagados pelo Tandem. Veja [Manuais e guias](library.md#manuals-and-guides) |
| Visuais que você salva e que você obtém | `ROMs/tandem/looks/` (arquivos que você salva com **Compartilhar meu visual**); `ROMs/tandem/themes/<name>/` (cada visual que você usa, como pacote de tema); o nome, autor e descrição que você digitou, nas preferências de app do Android; a lista e as prévias da galeria no cache do Tandem | Para compartilhar e usar visuais. Um arquivo de visual tem só configurações de aparência e imagens, nunca nada sobre seus jogos ou contas |
| Relatórios de bug que você cria | O armazenamento privado do Tandem (`files/reports/`, os três últimos) | Só quando você escolhe **Enviar um relatório de bug**. Antes são censurados (chaves, logins, senhas, endereços de e-mail e IP, nomes de jogos, nomes das suas pastas e arquivos); nenhum outro app consegue lê-los, e não vão a lugar nenhum a menos que você compartilhe um. Desinstalar o Tandem os apaga. Veja [Como relatar um bug](faq.md#reporting-a-bug) |
| Playlists de jogos com vários discos | Arquivos `.m3u` ao lado dos discos, cada um começando com `# Made by Tandem` | Só quando você escolhe **Criar playlists**. Veja [Jogos com vários discos](library.md#multi-disc-games) |
| A pasta `ROMs`, se você a escolheu | Preferências de app do Android | Para compartilhar arquivos de jogos com os emuladores |
| O último jogo iniciado em cada emulador e quando a sessão atual começou | Preferências de app do Android | Retomar e tempo de jogo |

<details>
<summary>Backups, e o que o backup do próprio Android pode incluir</summary>

Os arquivos JSON são texto simples. **Configurações › Jogo e sistema › Seus dados › Fazer backup** copia esses arquivos para uma pasta com data em `ROMs/tandem/backup/`, onde você pode lê-los; chaves e logins só vão junto se você ativar **Chaves de contas e logins**. O Tandem também faz backups automáticos ali antes de uma restauração, de uma importação do Cocoon ou de uma redefinição da aparência, e mantém os cinco últimos. Um backup guarda jogos e pastas ocultos como estão no Tandem, e outros apps com acesso ao armazenamento podem ler essa pasta. Desinstalar o Tandem apaga o armazenamento privado, mas não esses backups nem as artes baixadas. Veja [Backup e restauração](library.md#back-up-and-restore).

O backup do próprio Android pode incluir o armazenamento privado do Tandem se você o tiver ativado, como para qualquer app, exceto os arquivos com chaves e logins e o banco de dados do LaunchBox. Esse backup vai para onde as configurações de backup do aparelho mandarem.

</details>

## Permissões

Todas as permissões que o Tandem pede, e para que serve cada uma. As opcionais ficam desativadas até você permitir.

| Permissão | Usada para |
| --- | --- |
| Acesso a todos os arquivos | Ler a pasta `ROMs` e as artes dela. O Tandem grava só em `ROMs/tandem/` (backups, pacotes de tema importados, exportações de estatísticas, backups da sincronização de saves do Switch, arte dos sistemas que você busca), `ROMs/downloaded_media/` (artes que você busca), `ROMs/screenshots/` e `ROMs/clips/` (os botões Captura e Clipe do companheiro) e `ROMs/notes/` (suas notas). |
| Internet | Busca de arte, RetroAchievements, conquistas da Steam, status do Discord e galeria de visuais, só quando você os inicia ou conecta, e a verificação diária de atualização (veja acima). |
| Instalar e desinstalar apps | Instalar um novo Tandem quando você aperta **Atualizar**; abrir a tela de desinstalação do Android em **Desinstalar app…** num jogo Android. |
| Acesso ao Não perturbe | **Modo imersão**: Não perturbe enquanto um jogo roda. |
| Controle do companheiro do Eden Duo | Mostrar a segunda tela do próprio jogo de Switch pelo Eden Duo (**Tela do jogo**). |
| Estado da rede | Avisar antes de um download grande usando dados móveis. |
| Estado do Wi-Fi e Modificar configurações do sistema (opcional) | O painel rápido (segure <kbd>Start</kbd>): mostrar se o Wi-Fi está ligado e mudar o brilho, depois que você permitir. |
| Acesso às pastas de jogos que você escolhe | Entregar arquivos de jogo individuais a emuladores que só aceitam arquivos compartilhados. |
| Ver apps instalados | Encontrar seus emuladores e trazer um que está rodando de volta para a frente. |
| Acesso a notificações (opcional, desativado até você permitir) | Mostrar suas notificações no painel lateral (<kbd>R2</kbd> no Início), onde <kbd>A</kbd> abre uma e <kbd>Y</kbd> a limpa. Elas ficam só na memória, nunca são guardadas nem enviadas; no modo privado só aparecem o app e a hora. Com o Shizuku, o Tandem pode ativar isso sozinho quando você pede. |
| Dispositivos por perto: buscar, anunciar e conectar por Bluetooth (opcional, pedida só quando você ativa o Esbarrão ou abre a lista de Bluetooth) | [Esbarrão](plaza.md): encontrar outros Tandems por perto, ser encontrado com um código que muda a cada 15 minutos e trocar cartões. A lista de Bluetooth do painel rápido (segure <kbd>A</kbd> no bloco): seus dispositivos pareados e os que estão em modo de pareamento por perto enquanto a lista está aberta. Depois de permitida, as pílulas de status também mostram se um dispositivo pareado está conectado (e a bateria), pelos avisos de conexão do Android enquanto o Tandem está aberto; nada é guardado. Declarada como nunca para localização; o Tandem não pede localização de jeito nenhum. Só no Android 12 ou mais novo. |
| Sobrepor a outros apps e um serviço em primeiro plano de uso especial (opcional) | [Tandem Monitor](monitor.md): a janela dele sobre a tela inferior e, enquanto o botão do meio (ou um botão que você escolheu) o abre, uma notificação silenciosa que o mantém pronto. Com o Shizuku, o Tandem permite a janela sozinho na primeira vez que você abre o monitor. Ele lê os números do próprio portátil (tempos de quadro, clocks, temperaturas, energia, memória) e não guarda nenhum. |
| Serviço em primeiro plano de dispositivo conectado (opcional) | **Esbarrão ao jogar**: o Esbarrão continua por trás de um jogo, com a notificação dele. Só enquanto essa opção está ativada. |
| Microfone e captura de tela (opcional) | Os clipes de 15 segundos do companheiro: a tela e o som do jogo, e a sua voz, a menos que **Voz nos clipes** esteja desativada. Com o Shizuku, o Tandem concede essas permissões a si mesmo para o clipe começar sem perguntar. |
| Shizuku (opcional) | Verificar se um emulador ainda está rodando e fechá-lo antes de trocar de jogo, além dos outros recursos listados em [Para que o Shizuku é usado](resume.md#what-shizuku-is-used-for). No modo privado, também ativar o modo avião enquanto um jogo oculto roda. Com root, também copiar saves do Switch entre o Eden Duo e o Peanuts Native ([Jogos de Switch](switch.md#one-save-across-eden-duo-and-peanuts-native)). |
| Acessibilidade: “Tandem: Botão Home do controle” (opcional, desativada até você ativar) | Fazer o botão Home (guia) de um controle Bluetooth ou USB funcionar em outros apps. Filtra só eventos de teclas: segura esse único botão dos controles externos e deixa passar todo o resto. Se você der o botão do meio do Thor ao [Tandem Monitor](monitor.md#the-middle-button), ele segura esse botão também, enquanto o monitor responde; se você [escolher um botão](monitor.md#opening-it-with-any-button) para abrir o monitor, ele segura só os apertos desse botão que o abrem. Enquanto o [companheiro](monitor.md#the-middle-button) está aberto com o controle, os botões do controle vão para o companheiro em vez do jogo, até o companheiro sair. Não consegue ler a tela, não grava nada e não envia nada. Veja [Controles](controls.md#bluetooth-and-usb-controllers). |

**A área de transferência** não precisa de permissão. O Tandem só a lê quando você aperta **Colar** (ou <kbd>R1</kbd>) no teclado na tela, e no cartão de uma fonte de arte que ainda está sem chave ou para o qual você volta vindo de **Obter chave**, para oferecer uma chave copiada. Ele nunca salva, registra nem envia o que leu, e mostra no máximo os três primeiros caracteres de uma chave. O Android pode avisar isso com uma mensagem curta.

## O site

Este site são páginas estáticas no GitHub Pages. Ele não cria cookies, não faz análise de acesso e não carrega nada de outros sites; a fonte tipográfica é servida daqui mesmo. O GitHub, como hospedagem, vê os dados habituais de uma requisição (como seu endereço IP), conforme a [declaração de privacidade do GitHub](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement).

## Dúvidas

Algo aqui está confuso ou errado? Abra uma [issue](https://github.com/ZahakJ/tandem/issues). Para assuntos delicados, use um [relatório de segurança privado](https://github.com/ZahakJ/tandem/security/advisories/new).
