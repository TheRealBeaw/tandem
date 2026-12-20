# Streaming de um PC de casa

Alguns jogos de PC são grandes demais para um portátil. Com o [Sunshine](https://github.com/LizardByte/Sunshine) no PC e o [Moonlight](https://moonlight-stream.org/) no portátil, o PC roda o jogo e o transmite pela rede de casa, e os controles do portátil voltam para o PC.

Esta página mostra uma configuração que funciona bem: um PC com Arch Linux rodando Hyprland, placa de vídeo NVIDIA e monitor ultrawide. A maior parte vale para qualquer PC com Linux.

> [!NOTE]
> O Tandem não transmite nada: quem faz isso é o Moonlight. O Tandem dá a cada jogo transmitido um bloco próprio, com arte, ao lado dos outros jogos de PC, e abre o Moonlight direto naquele jogo; veja [Um bloco para cada jogo transmitido](#a-tile-for-each-streamed-game).

## O que você precisa

- Um PC com placa de vídeo recente, **ligado ao roteador por cabo** se possível (veja [Quando engasga](#when-it-stutters) se não der). Wi-Fi do lado do portátil é suficiente; 5 GHz é muito melhor que 2,4 GHz.
- O Sunshine no PC (no Arch, o pacote `sunshine` do AUR ou do repositório da própria LizardByte).
- O Moonlight no portátil (`com.limelight`, pela Play Store ou pelos lançamentos do Moonlight no GitHub).
- A Steam no PC, se é lá que estão os seus jogos.

## Configurar o Sunshine

Faça o PC transmitir. O Sunshine roda como serviço de usuário, então inicia com a sua sessão:

```sh
systemctl --user enable --now sunshine
```

A página web dele fica em `https://localhost:47990` no PC. Na primeira visita você escolhe usuário e senha; o navegador avisa sobre o certificado, que o Sunshine gerou para si.

As configurações ficam em `~/.config/sunshine/sunshine.conf`. Duas linhas importam em um PC Hyprland com NVIDIA:

```ini
# Encode on the graphics card (NVENC), which costs the game almost nothing.
encoder = nvenc
# Capture the screen through Wayland's wlroots protocol, which Hyprland supports.
capture = wlr
```

Reinicie o Sunshine depois de mudar o arquivo:

```sh
systemctl --user restart sunshine
```

<details>
<summary>Por que não a captura KMS</summary>

A outra forma de captura do Sunshine, KMS, lê a tela direto do driver de vídeo. Ela exige direitos extras (`cap_sys_admin` no binário do Sunshine) e, rodando como serviço de usuário do systemd, não capturou nada nesta configuração. `capture = wlr` não precisa de nada disso.

</details>

## Transmitir em 1920×1080 de um ultrawide

Uma tela ultrawide transmitida como está deixa barras pretas no portátil, ou a imagem esticada. O Sunshine pode rodar um comando antes de a transmissão começar e outro quando termina ("prep command"), então o monitor muda para 1920×1080 durante a transmissão e volta depois.

1. Descubra o nome do monitor e o modo habitual:

   ```sh
   hyprctl monitors
   ```

2. Adicione os comandos ao app em `~/.config/sunshine/apps.json` (ou na página web, em **Applications**). Aqui o monitor é `DP-1` e o modo habitual é 3440×1440 a 144 Hz; use os seus:

   ```json
   {
     "env": {},
     "apps": [
       {
         "name": "Desktop",
         "prep-cmd": [
           {
             "do": "hyprctl keyword monitor DP-1,1920x1080@60,0x0,1",
             "undo": "hyprctl keyword monitor DP-1,3440x1440@144,0x0,1"
           }
         ]
       },
       {
         "name": "Steam Big Picture",
         "detached": ["setsid steam steam://open/bigpicture"],
         "prep-cmd": [
           {
             "do": "hyprctl keyword monitor DP-1,1920x1080@60,0x0,1",
             "undo": "hyprctl keyword monitor DP-1,3440x1440@144,0x0,1"
           }
         ]
       }
     ]
   }
   ```

> [!TIP]
> Se o comando não fizer nada, o `hyprctl` não está achando o Hyprland em execução, o que ele faz pelo ambiente da sessão. Deixe o serviço de usuário ver esse ambiente adicionando isto ao `hyprland.conf` e entrando de novo:
>
> ```ini
> exec-once = systemctl --user import-environment WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_RUNTIME_DIR
> ```

## Parear o Moonlight

Conecte o portátil ao PC uma vez. Na mesma rede, o Moonlight costuma achar o PC sozinho. Se não achar (PC em outra sub-rede, ou rede que bloqueia a descoberta), adicione pelo endereço:

1. No PC, descubra o endereço na rede de casa: `ip -4 addr`.
2. No Moonlight, toque em **+** (adicionar PC manualmente) e digite o endereço.
3. Toque no PC. O Moonlight mostra um PIN de quatro dígitos.
4. Digite o PIN na página web do Sunshine, em **PIN**, com um nome para o portátil.

Pareado, o Moonlight lista os apps do `apps.json`. Nas configurações do Moonlight, **1080p a 60 FPS e uma taxa de 20 a 40 Mbps** servem bem a um portátil em um Wi-Fi bom.

<details>
<summary>Parear pela linha de comando do PC</summary>

Ajuda quando você está com o portátil e o PC não tem uma tela à mão. Versões recentes do Sunshine querem o id do pedido de pareamento junto com o PIN: peça-o primeiro e depois envie os dois (use o seu usuário e senha do Sunshine e o PIN que o Moonlight mostra):

```sh
# What is waiting to be paired, with its pairing_id
curl -sk -u USER:PASSWORD https://localhost:47990/api/pin

# Answer it
curl -sk -u USER:PASSWORD -X POST https://localhost:47990/api/pin \
  -H 'Content-Type: application/json' \
  -d '{"pin": "1234", "name": "Handheld", "pairing_id": "ID-FROM-ABOVE"}'
```

Versões antigas do Sunshine aceitam só `pin` e `name`.

</details>

## Jogos do Windows em um disco Linux

Se o PC também tem Windows, os jogos da Steam dele podem rodar no Linux pelo Proton sem baixar de novo. O Linux monta um disco Windows (NTFS) somente leitura em muitas configurações, e a Steam não roda jogos de uma biblioteca em que não pode escrever; então copie-os para uma biblioteca Steam em um disco Linux.

> [!IMPORTANT]
> Copie com a Steam fechada e mantenha o manifesto e o nome da pasta como estavam, pois o manifesto cita a pasta.

1. Na Steam do Linux, adicione uma pasta de biblioteca em um disco Linux: **Steam › Settings › Storage › Add drive**. Digamos que seja `~/Games/SteamLibrary`.
2. Copie a pasta do jogo do `steamapps/common/` da biblioteca do Windows para o `steamapps/common/` da nova:

   ```sh
   cp -a "/mnt/windows/Program Files (x86)/Steam/steamapps/common/Some Game" ~/Games/SteamLibrary/steamapps/common/
   ```

3. Copie também o manifesto do jogo. É o `steamapps/appmanifest_<app id>.acf` da biblioteca do Windows, que diz à Steam que o jogo está instalado (o app id está no endereço da página do jogo na loja):

   ```sh
   cp "/mnt/windows/Program Files (x86)/Steam/steamapps/appmanifest_123456.acf" ~/Games/SteamLibrary/steamapps/
   ```

4. Reinicie a Steam. O jogo aparece como instalado; a Steam confere os arquivos e baixa só o que for diferente. Em **Properties › Compatibility** do jogo, escolha uma versão do Proton se a Steam não escolher sozinha.

## Um bloco para cada jogo transmitido

Dê a um jogo transmitido o próprio bloco no Tandem, para um toque em <kbd>A</kbd> levar você direto a ele.

Um jogo transmitido é um pequeno arquivo de texto em `ROMs/windows` (ou `ROMs/pc`, `ROMs/steam`) com o nome do jogo e terminado em `.moonlight`. Ele aparece com os outros jogos de PC, e <kbd>A</kbd> abre o Moonlight direto nele, sem lista de PCs ou de apps no meio:

```
[uuid] 01234567-89AB-CDEF-0123-456789ABCDEF
[appid] 1234567890
```

- **`[uuid]`** é o id do PC no Moonlight. No PC: `curl -s http://localhost:47989/serverinfo | grep -o '<uniqueid>[^<]*'`.
- **`[appid]`** é o número do Sunshine para o app (como calcular está abaixo). Um id errado cai na lista de apps do PC no Moonlight em vez de no jogo.
- **`[steam]`** (opcional) é o app id do jogo na Steam, o número no endereço da loja (`store.steampowered.com/app/620/…` é `620`). O `[appid]` do Sunshine não serve no lugar, pois é um hash do nome; só esta linha traz as [conquistas da Steam](library.md#steam-achievements) do jogo para o bloco. O Moonlight a ignora.

<details>
<summary>Como calcular o [appid]</summary>

Para um app sem imagem própria no `apps.json`, é o CRC32 do nome do app, como número de 32 bits com sinal, sem o sinal:

```sh
python3 -c "import zlib,ctypes,sys; print(abs(ctypes.c_int32(zlib.crc32(sys.argv[1].encode())).value))" "Some Game"
```

Com imagem, o Sunshine soma o SHA-256 da imagem ao que entra no hash; deixar a imagem de fora mantém o id simples, e a arte vem do Tandem de qualquer forma.

</details>

O Moonlight sempre abre esses arquivos: GameNative, DroidDeck e Winlator nunca são oferecidos para eles, qualquer que seja o emulador do sistema. A arte funciona como em qualquer jogo: busque, ou copie imagens com o nome do arquivo para `ROMs/downloaded_media/windows/` (veja [Jogos de Windows e Steam](library.md#windows-and-steam-games)).

**Digitar na transmissão.** Enquanto um jogo transmitido roda, o **Deck**, entre as ferramentas do companheiro, dá um teclado e um trackpad para ele (com o Shizuku): digite uma senha ou uma frase no chat, ou mova o ponteiro do PC, sem o teclado na tela do Moonlight. Veja [o Deck](ayn-thor.md#the-deck). Se o Moonlight estiver configurado para capturar o mouse, o ponteiro dele pode ignorar o do Deck; o modo de mouse comum funciona.

> [!TIP]
> **Sair e voltar.** Ative **Picture-in-picture** nas configurações do Moonlight. Assim o <kbd>Home</kbd> encolhe a transmissão para uma janela pequena, ainda conectada, em vez de derrubá-la, e <kbd>A</kbd> no jogo no Tandem ([retomar](resume.md)) a reabre na hora. Sem isso, o <kbd>Home</kbd> encerra a conexão, e voltar reconecta.

## Sessões no estilo console

Faça a transmissão se comportar como um console: escolha um jogo, jogue, saia, e o PC arruma tudo sozinho.

Os comandos de preparo acima só mudam o modo do monitor: a área de trabalho continua nele, o jogo precisa ser iniciado pela Steam dentro da transmissão, e nada o fecha depois. `tools/streaming/stream-session`, neste repositório, resolve isso em um PC com Hyprland:

| Quando | O que acontece no PC |
| --- | --- |
| A transmissão começa | Uma tela virtual de 1920×1080 é criada e o monitor real é desligado, então a transmissão mostra só o jogo e nada aparece no cômodo. O bloqueio por inatividade, o escurecimento e o desligamento da tela ficam suspensos na sessão. |
| O jogo é pedido | A Steam inicia em segundo plano se não estiver aberta, e o jogo é pedido a cada dez segundos até o processo aparecer (a Steam descarta o pedido enquanto ainda está iniciando). |
| O jogo fecha, ou você escolhe **Quit session** no Moonlight | O jogo e a Steam fecham, o monitor volta ao modo habitual, e a tela virtual é removida. |
| O Moonlight é fechado e fica fora por 90 segundos | O vigia encerra a sessão do mesmo jeito. |
| O Sunshine trava | O vigia restaura o PC e inicia o Sunshine de novo. |

Para configurar:

1. Copie `stream-session` para `~/.local/bin/` e `stream-watch.service` para `~/.config/systemd/user/`.
2. Escreva `~/.config/stream-session.conf` com o seu monitor (as primeiras linhas do script listam todas as opções):

   ```sh
   MON=DP-1
   MON_MODE="3440x1440@144,0x0,1"
   SUNSHINE=sunshine.service
   WEB_USER=your-sunshine-username
   ```

   O vigia fecha uma sessão abandonada pela página web do Sunshine, então coloque a senha da página, sozinha, em `~/.config/sunshine/webui-password` (modo 600).
3. Dê a cada jogo uma entrada no `apps.json` que rode o script. As duas palavras depois de `game` são o app id da Steam e o nome do `.exe` do jogo sem a extensão (como `pgrep -af '\.exe'` mostra com o jogo rodando):

   ```json
   {
     "name": "Some Game",
     "cmd": "stream-session game 123456 SomeGame-Win64-Shipping",
     "auto-detach": "false",
     "prep-cmd": [{ "do": "stream-session start", "undo": "stream-session stop" }]
   }
   ```

   O Sunshine precisa de `~/.local/bin` no caminho: `"env": { "PATH": "$(PATH):$(HOME)/.local/bin" }`.
4. Inicie tudo com a sessão, no `hyprland.conf`. A primeira linha traz o monitor de volta depois de uma falha ou reinício no meio da transmissão; a última é um atalho para encerrar a sessão pelo teclado do PC:

   ```ini
   exec-once = stream-session restore
   exec-once = systemctl --user import-environment DISPLAY WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_CURRENT_DESKTOP && systemctl --user restart sunshine.service stream-watch.service
   bind = SUPER CTRL, F12, exec, stream-session stop
   ```

O que o script fez, e quando, está em `~/.local/state/stream-session.log`.

<details>
<summary>Um PC bloqueado</summary>

Com o monitor desligado, uma sessão bloqueada mostra a tela de bloqueio na transmissão. Digite a senha com o teclado na tela do Moonlight, ou defina `UNLOCK=1` no `stream-session.conf`: a transmissão então desbloqueia a sessão (hyprlock) e bloqueia de novo ao terminar.

Isso deixa qualquer pessoa com um portátil pareado entrar no PC sem a senha, por isso fica desligado a menos que você peça. Depois de reiniciar, alguém ainda precisa fazer login no PC uma vez: o Sunshine inicia com a sessão.

</details>

> [!NOTE]
> Iniciado por SSH, o Sunshine não tem área de trabalho para capturar e para com "Unable to find display or encoder". Inicie-o pela sessão (a linha `exec-once` acima), ou antes dê ao serviço de usuário o `WAYLAND_DISPLAY` e o `HYPRLAND_INSTANCE_SIGNATURE` da sessão com `systemctl --user set-environment`.

## Quando engasga

Siga estes na ordem; cada um foi uma causa real na configuração desta página.

1. **As configurações do próprio Moonlight.** Ele começa em 720p com taxa baixa, o que parece gráfico no mínimo. Defina 1080p, 60 FPS e 20 a 40 Mbps.
2. **As configurações do jogo no PC.** Um jogo copiado do Windows começa com o que o Proton detectar; confira o menu gráfico uma vez.
3. **Outra coisa ocupando a placa de vídeo.** `nvidia-smi` lista quem usa a memória dela. Um servidor local de modelo de IA esquecido ocupava aqui 7 de 12 GB e cortava os quadros pela metade.
4. **O Wi-Fi do PC.** Um cabo do PC ao roteador é a solução que sempre funciona. Se o PC precisa ficar no Wi-Fi, meça antes de chutar: o aviso de conexão lenta com o PC no Moonlight significa que os pacotes chegam atrasados, não que se perdem.

### Um PC no Wi-Fi 6 atrás de um gateway que agenda o envio

O sinal e a velocidade parecem perfeitos e a transmissão engasga? Pode ser isto.

Alguns gateways mandam os clientes Wi-Fi 6 não enviarem quando quiserem e esperarem a vez dada pelo gateway (uma regra "MU EDCA" no beacon, com `AIFSN 0`). Uma placa Wi-Fi 6 obedece; uma Wi-Fi 5 nem fica sabendo. Um PC que transmite quase só envia, então todo pacote de vídeo espera a vez.

**A solução:** se o PC envia muito pior do que recebe, conecte como Wi-Fi 5. Com NetworkManager e wpa_supplicant (use o nome da sua interface, de `ip link`):

```sh
sudo wpa_cli -i wlan0 set_network 0 disable_he 1 && sudo wpa_cli -i wlan0 reassociate
iw dev wlan0 link    # "VHT-MCS" in the bitrate lines means Wi-Fi 5; "HE-MCS" is Wi-Fi 6
```

Isso dura até o Wi-Fi reconectar. `tools/streaming/50-wifi5-uplink` faz isso em toda conexão: defina `IFACE` nele e instale como root em `/etc/NetworkManager/dispatcher.d/` com modo 755. O link continua em várias centenas de Mbit/s, muito mais que uma transmissão precisa.

<details>
<summary>Como conferir e o que foi medido aqui</summary>

Envie um fluxo cadenciado entre o PC e outro computador na mesma rede com `tools/streaming/udpprobe.py`, nas duas direções:

```sh
# on the PC
python3 udpprobe.py serve 47555
# on the other computer: the PC sends 40 Mbit/s for 10 s, then this one sends
python3 udpprobe.py down PC-ADDRESS 47555 40 10
python3 udpprobe.py up   PC-ADDRESS 47555 40 10
```

Ele mostra o atraso dos pacotes em relação ao mais rápido. Medido aqui, no gateway Wi-Fi 6 de um provedor de internet, com uma placa MediaTek MT7922 no PC, com o PC ocioso:

| Quem envia | Atraso típico | Pacotes com mais de 16 ms | Paradas acima de 30 ms em 10 s | Pior |
| --- | --- | --- | --- | --- |
| O PC, como Wi-Fi 6 | 8,5 a 9,5 ms | 18 a 23% | 31 a 52 | 320 a 710 ms |
| O PC, como Wi-Fi 5 | 2,6 a 3,0 ms | 2 a 4% | 4 a 9 | 37 a 81 ms |
| Um notebook com placa Wi-Fi 5 | 1,7 a 2,5 ms | 1 a 4% | 2 a 11 | 36 a 90 ms |

</details>

<details>
<summary>Duas correções menores na mesma placa, e canais lotados</summary>

- **Economia de energia do PCIe.** `options mt7921e disable_aspm=Y` em `/etc/modprobe.d/mt7921e.conf` e depois reiniciar. Antes, os pings ao roteador ficavam em média de 70 a 110 ms sob carga; depois, de 15 a 18 ms.
- **Economia de energia do Wi-Fi.** `nmcli connection modify "<network>" 802-11-wireless.powersave 2`.

Um canal lotado (muitas redes vizinhas no seu) acrescenta de 30 a 60 ms de variação para todos os aparelhos, e o PC não tem como resolver; um cabo tira o PC dessa.

</details>

### Outras coisas vistas

- **A janela da Steam pisca ou as páginas não carregam durante a transmissão.** Só com a tela virtual, o navegador interno da Steam reiniciava a cada dez segundos. Por isso o `stream-session` inicia a Steam com `-cef-disable-gpu`.
- **O jogo fecha quando o controle reconecta.** Um jogo travava toda vez que o Moonlight reconectava. Com picture-in-picture ativado, o <kbd>Home</kbd> não desconecta mais, o que evita isso.
- A página web do Sunshine tem uma página **Troubleshooting** com o log; uma captura ou um codificador com falha aparece ali primeiro.
