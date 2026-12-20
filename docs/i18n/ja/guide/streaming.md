# 自宅のPCからストリーミング

携帯ゲーム機には重すぎるPCゲームもあります。PCに[Sunshine](https://github.com/LizardByte/Sunshine)、携帯ゲーム機に[Moonlight](https://moonlight-stream.org/)を入れれば、ゲームはPCで動き、映像が家のネットワーク経由で届いて、携帯ゲーム機での操作はPCへ送られます。

このページでは、うまく動いたセットアップを1つ例に説明します。NVIDIAのグラフィックカードとウルトラワイドモニターをつないだ、Hyprlandで動くArch LinuxのPCです。ほとんどの内容は、どのLinux PCにも当てはまります。

> [!NOTE]
> Tandem自身は何もストリーミングしません。それはMoonlightの仕事です。Tandemは、ストリーミングするゲームそれぞれにアートつきのタイルを用意してほかのPCゲームと並べ、Moonlightでそのゲームを直接開きます。[ストリーミングするゲームごとのタイル](#a-tile-for-each-streamed-game)をご覧ください。

## 必要なもの

- 最近のグラフィックカードを積んだPC。できれば**ルーターに有線でつなぎます**（無理なときは[カクつくとき](#when-it-stutters)をご覧ください）。携帯ゲーム機の側はWi-Fiでだいじょうぶです。2.4GHzより5GHzのほうがずっと快適です。
- PCにSunshine（Archなら、AURかLizardByte自身のリポジトリにある`sunshine`パッケージ）。
- 携帯ゲーム機にMoonlight（`com.limelight`。PlayストアかMoonlightのGitHub Releasesから）。
- ゲームがSteamにあるなら、PCにSteam。

## Sunshineを設定する

まずはPCからストリーミングできるようにします。Sunshineはユーザーサービスとして動くので、デスクトップのセッションと一緒に起動します。

```sh
systemctl --user enable --now sunshine
```

WebページはPCの`https://localhost:47990`にあります。最初にアクセスしたとき、ユーザー名とパスワードを決めます。ブラウザが証明書について警告しますが、これはSunshineが自分で作った証明書のためです。

設定は`~/.config/sunshine/sunshine.conf`にあります。NVIDIAカードを積んだHyprlandのPCで大事なのは、次の2行です。

```ini
# Encode on the graphics card (NVENC), which costs the game almost nothing.
encoder = nvenc
# Capture the screen through Wayland's wlroots protocol, which Hyprland supports.
capture = wlr
```

ファイルを変えたら、Sunshineを再起動します。

```sh
systemctl --user restart sunshine
```

<details>
<summary>KMSキャプチャを使わない理由</summary>

Sunshineのもう1つのキャプチャ方法であるKMSは、グラフィックドライバーから直接画面を読みます。これには追加の権限（Sunshineのバイナリに`cap_sys_admin`）が必要で、しかもsystemdのユーザーサービスとして動かすと、このセットアップではまったくキャプチャできませんでした。`capture = wlr`なら、そのどれも必要ありません。

</details>

## ウルトラワイドから1920×1080でストリーミングする

ウルトラワイドの画面をそのままストリーミングすると、携帯ゲーム機では黒い帯が出るか、引き伸ばされた映像になります。Sunshineはストリーミングの開始前と終了時にコマンドを実行できる（「prep command」）ので、ストリーミング中だけモニターを1920×1080に切り替えて、終わったら戻せます。

1. モニターの名前と、ふだんのモードを調べます。

   ```sh
   hyprctl monitors
   ```

2. `~/.config/sunshine/apps.json`のアプリに（またはWebページの**Applications**で）prep commandを追加します。この例ではモニターが`DP-1`で、ふだんのモードは3440×1440・144Hzです。自分の値に置きかえてください。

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
> prep commandが何もしないときは、`hyprctl`が動いているHyprlandを見つけられていません。`hyprctl`はセッションの環境変数を頼りに探すからです。次の行を`hyprland.conf`に追加してログインしなおし、ユーザーサービスからその環境変数が見えるようにしてください。
>
> ```ini
> exec-once = systemctl --user import-environment WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_RUNTIME_DIR
> ```

## Moonlightをペアリングする

携帯ゲーム機とPCを一度つなぎます。同じネットワークなら、たいていMoonlightが自分でPCを見つけます。見つからないとき（PCが別のサブネットにある、ネットワークが検出をブロックしているなど）は、アドレスで追加します。

1. PCで、家のネットワークでのアドレスを調べます：`ip -4 addr`。
2. Moonlightで、**+**（PCを手動で追加）をタップして、そのアドレスを入力します。
3. PCをタップすると、Moonlightに4桁のPINが出ます。
4. SunshineのWebページの**PIN**に、携帯ゲーム機の名前と一緒にそのPINを入力します。

ペアリングがすんだら、Moonlightに`apps.json`のアプリが並びます。Moonlightの設定は、Wi-Fiの状態がよければ**1080p・60FPS、ビットレート20〜40Mbpsくらい**が携帯ゲーム機にぴったりです。

<details>
<summary>PCのコマンドラインからペアリングする</summary>

携帯ゲーム機を手にしていて、PCの画面がすぐ見られないときに便利です。最近のSunshineは、PINと一緒に、待っているペアリング要求のidを求めます。先にidを聞いてから、両方を送ってください（Sunshineのユーザー名とパスワード、そしてMoonlightに出ているPINを使います）。

```sh
# What is waiting to be paired, with its pairing_id
curl -sk -u USER:PASSWORD https://localhost:47990/api/pin

# Answer it
curl -sk -u USER:PASSWORD -X POST https://localhost:47990/api/pin \
  -H 'Content-Type: application/json' \
  -d '{"pin": "1234", "name": "Handheld", "pairing_id": "ID-FROM-ABOVE"}'
```

古いSunshineは`pin`と`name`だけを受け付けます。

</details>

## LinuxのドライブでWindowsのゲームを

PCにWindowsも入っているなら、そのSteamのゲームを、ダウンロードしなおさずにProtonでLinuxから遊べます。多くの環境ではLinuxはWindows（NTFS）のドライブを読み取り専用でマウントし、Steamは書きこめないライブラリからはゲームを起動できません。そこで、LinuxのドライブにあるSteamのライブラリにコピーします。

> [!IMPORTANT]
> コピーはSteamを閉じた状態で行い、マニフェストとフォルダ名はそのままにしてください。マニフェストがフォルダ名を指しているからです。

1. LinuxのSteamで、Linuxのドライブにライブラリフォルダを追加します：**Steam › 設定 › ストレージ › ドライブを追加**。ここでは`~/Games/SteamLibrary`とします。
2. Windowsのライブラリの`steamapps/common/`から、新しいライブラリの`steamapps/common/`にゲームのフォルダをコピーします。

   ```sh
   cp -a "/mnt/windows/Program Files (x86)/Steam/steamapps/common/Some Game" ~/Games/SteamLibrary/steamapps/common/
   ```

3. ゲームのマニフェストもコピーします。Windowsのライブラリの`steamapps/appmanifest_<app id>.acf`で、Steamにゲームがインストール済みだと伝えるファイルです（app idはゲームのストアページのアドレスにあります）。

   ```sh
   cp "/mnt/windows/Program Files (x86)/Steam/steamapps/appmanifest_123456.acf" ~/Games/SteamLibrary/steamapps/
   ```

4. Steamを再起動します。ゲームはインストール済みと表示され、Steamがファイルを確認して違う部分だけダウンロードします。Steamが自分で選ばないときは、ゲームの**プロパティ › 互換性**でProtonのバージョンを選んでください。

## ストリーミングするゲームごとのタイル

ストリーミングするゲームにTandemのタイルを用意すれば、<kbd>A</kbd>を1回押すだけでそのゲームに飛びこめます。

ストリーミングするゲームは、`ROMs/windows`（または`ROMs/pc`、`ROMs/steam`）に置く小さなテキストファイルです。名前はゲーム名にして、最後を`.moonlight`にします。ほかのPCゲームと一緒に並び、<kbd>A</kbd>を押すと、PCやアプリの一覧をはさまずに、Moonlightでそのゲームが直接開きます。

```
[uuid] 01234567-89AB-CDEF-0123-456789ABCDEF
[appid] 1234567890
```

- **`[uuid]`**：MoonlightでのPCのidです。PCで：`curl -s http://localhost:47989/serverinfo | grep -o '<uniqueid>[^<]*'`。
- **`[appid]`**：Sunshineがアプリにつける番号です（調べ方は下にあります）。idがまちがっていると、ゲームではなくMoonlightのそのPCのアプリ一覧が開きます。
- **`[steam]`**（任意）：ゲームのSteamのapp idで、ストアのアドレスにある番号です（`store.steampowered.com/app/620/…`なら`620`）。Sunshineの`[appid]`は名前のハッシュなので代わりにはなりません。ゲームのタイルに[Steamの実績](library.md#steam-achievements)を出せるのはこの行だけです。Moonlightはこの行を無視します。

<details>
<summary>[appid]の調べ方</summary>

`apps.json`で専用の画像を設定していないアプリなら、アプリ名のCRC32を符号つき32ビットの数にして、符号を取ったものです。

```sh
python3 -c "import zlib,ctypes,sys; print(abs(ctypes.c_int32(zlib.crc32(sys.argv[1].encode())).value))" "Some Game"
```

画像があると、Sunshineは画像のSHA-256もハッシュに加えます。画像を設定しなければidはシンプルなままですし、どのみちアートはTandemが用意します。

</details>

これらのファイルはいつもMoonlightで開きます。機種のエミュレーターが何であっても、GameNative、DroidDeck、Winlatorが選ばれることはありません。アートはほかのゲームと同じです。情報を取得するか、ファイルと同じ名前の画像を`ROMs/downloaded_media/windows/`にコピーしてください（[WindowsとSteamのゲーム](library.md#windows-and-steam-games)をご覧ください）。

**ストリーミング中の文字入力。** ストリーミングでゲームを遊んでいる間は、おとも画面のツールにある**デッキ**で、キーボードとトラックパッドが使えます（Shizukuが必要）。Moonlightの画面キーボードを使わずに、パスワードやチャットを入力したり、PCのポインターを動かしたりできます。[デッキ](ayn-thor.md#the-deck)をご覧ください。Moonlightがマウスをキャプチャする設定になっていると、デッキのポインターが無視されることがあります。ふつうのマウスモードなら動きます。

> [!TIP]
> **離れて、また戻る。** Moonlightの設定で**ピクチャーインピクチャー**をオンにしましょう。すると<kbd>Home</kbd>を押しても接続は切れず、ストリーミングが小さなウィンドウになります。Tandemでそのゲームの上で<kbd>A</kbd>を押せば（[再開](resume.md)）、すぐに元どおり大きく開きます。オフのままだと、<kbd>Home</kbd>で接続が切れ、戻ってきたときにつなぎなおします。

## ゲーム機のようなセッション

ストリーミングをゲーム機のように。ゲームを選んで、遊んで、やめたら、PCが自分で後かたづけします。

上のprep commandが変えるのはモニターのモードだけです。デスクトップはモニターに映ったまま、ゲームはストリーミングの中でSteamから起動する必要があり、終わっても何も閉じてくれません。このリポジトリの`tools/streaming/stream-session`が、HyprlandのPCでそれを解決します。

| タイミング | PCで起きること |
| --- | --- |
| ストリーミングが始まる | 1920×1080の仮想（ヘッドレス）画面を作り、本物のモニターをオフにします。ストリーミングにはゲームだけが映り、部屋のモニターには何も映りません。セッション中は、アイドル時のロック、減光、画面オフを止めておきます。 |
| ゲームが要求される | Steamが動いていなければ裏で起動し、ゲームのプロセスが現れるまで10秒ごとにゲームを要求します（Steamは起動中に来た要求を捨ててしまうためです）。 |
| ゲームが終了する、またはMoonlightで**セッションを終了**を選ぶ | ゲームとSteamを閉じ、モニターをふだんのモードに戻して、仮想画面を消します。 |
| Moonlightが閉じられ、90秒たっても戻ってこない | 見張り役（watchdog）が同じようにセッションを終えます。 |
| Sunshineがクラッシュする | 見張り役がPCを元に戻し、Sunshineをもう一度起動します。 |

設定のしかた：

1. `stream-session`を`~/.local/bin/`に、`stream-watch.service`を`~/.config/systemd/user/`にコピーします。
2. `~/.config/stream-session.conf`にモニターの情報を書きます（設定できる項目は、スクリプトの最初の数行にすべて書いてあります）。

   ```sh
   MON=DP-1
   MON_MODE="3440x1440@144,0x0,1"
   SUNSHINE=sunshine.service
   WEB_USER=your-sunshine-username
   ```

   見張り役は放置されたセッションをSunshineのWebページから閉じるので、そのページのパスワードだけを`~/.config/sunshine/webui-password`（モード600）に書いておきます。
3. `apps.json`で、ゲームごとにスクリプトを実行する項目を作ります。`game`のあとの2つは、Steamのapp idと、ゲームの`.exe`の名前（拡張子なし）です（ゲーム中に`pgrep -af '\.exe'`で出る名前）。

   ```json
   {
     "name": "Some Game",
     "cmd": "stream-session game 123456 SomeGame-Win64-Shipping",
     "auto-detach": "false",
     "prep-cmd": [{ "do": "stream-session start", "undo": "stream-session stop" }]
   }
   ```

   Sunshineのパスに`~/.local/bin`を入れておく必要があります：`"env": { "PATH": "$(PATH):$(HOME)/.local/bin" }`。
4. `hyprland.conf`で、デスクトップのセッションと一緒に全部を起動します。最初の行は、ストリーミング中にクラッシュや再起動があったときにモニターを戻すためのもの、最後の行はPCのキーボードからセッションを終えるキーです。

   ```ini
   exec-once = stream-session restore
   exec-once = systemctl --user import-environment DISPLAY WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_CURRENT_DESKTOP && systemctl --user restart sunshine.service stream-watch.service
   bind = SUPER CTRL, F12, exec, stream-session stop
   ```

スクリプトがいつ何をしたかは、`~/.local/state/stream-session.log`に記録されます。

<details>
<summary>PCがロックされているとき</summary>

モニターがオフのとき、ロックされたセッションはストリーミングにロック画面を映します。Moonlightの画面キーボードでパスワードを入力するか、`stream-session.conf`で`UNLOCK=1`にしてください。するとストリーミングの開始時にセッションのロックを解除し（hyprlock）、終了時にまたロックします。

これだと、ペアリング済みの携帯ゲーム機を持っている人なら誰でもパスワードなしでPCに入れてしまうので、自分でオンにしない限りオフです。再起動したあとは、誰かがPCで一度ログインする必要があります。Sunshineはデスクトップのセッションと一緒に起動するからです。

</details>

> [!NOTE]
> SSHから起動すると、Sunshineにはキャプチャするデスクトップがないので、「Unable to find display or encoder」と出て止まります。セッションの中から起動するか（上の`exec-once`の行）、先に`systemctl --user set-environment`でユーザーサービスにセッションの`WAYLAND_DISPLAY`と`HYPRLAND_INSTANCE_SIGNATURE`を渡してください。

## カクつくとき

上から順に確認してください。どれも、このページのセットアップで実際に原因だったものです。

1. **Moonlight自体の設定。** 最初は720pで低いビットレートになっていて、グラフィック設定が低いように見えます。1080p、60FPS、20〜40Mbpsにしてください。
2. **PC側のゲームの設定。** Windowsからコピーしたゲームは、Protonが検出した設定で始まります。一度グラフィックのメニューを確認しましょう。
3. **ほかのものがグラフィックカードを使っている。** `nvidia-smi`で、メモリを何が使っているかわかります。この環境では、動かしっぱなしだったローカルのAIモデルサーバーが12GBのうち7GBを使っていて、ゲームのフレームレートが半分になっていました。
4. **PCのWi-Fi。** PCからルーターへのケーブルが、いつでも効く解決策です。PCをWi-Fiでつなぐしかないなら、当て推量で触る前にまず測りましょう。Moonlightの「PCへの接続が遅い」は、パケットが遅れて届いているという意味で、失われているわけではありません。

### アップリンクをスケジュールするゲートウェイにWi-Fi 6でつないだPC

電波も接続速度も完ぺきなのに、ストリーミングがカクつく？原因はこれかもしれません。

ゲートウェイによっては、Wi-Fi 6の端末に好きなときに送信させず、ゲートウェイが順番をくれるまで待たせます（ゲートウェイのビーコンにある`AIFSN 0`の「MU EDCA」ルール）。Wi-Fi 6のカードはこれに従いますが、Wi-Fi 5のカードはそもそも知りません。ストリーミングするPCはほとんど送信ばかりなので、映像のパケットが毎回順番待ちになります。

**解決策：** PCの送信が受信よりずっと悪いなら、Wi-Fi 5としてつなぎます。NetworkManagerとwpa_supplicantなら、次のとおりです（インターフェース名は`ip link`で調べたものを使います）。

```sh
sudo wpa_cli -i wlan0 set_network 0 disable_he 1 && sudo wpa_cli -i wlan0 reassociate
iw dev wlan0 link    # "VHT-MCS" in the bitrate lines means Wi-Fi 5; "HE-MCS" is Wi-Fi 6
```

これはWi-Fiがつなぎなおすまで有効です。`tools/streaming/50-wifi5-uplink`を使えば、接続のたびに同じことをします。中の`IFACE`を設定して、rootで`/etc/NetworkManager/dispatcher.d/`にモード755でインストールしてください。それでも接続は数百Mbit/sで動くので、ストリーミングには十分すぎるほどです。

<details>
<summary>確認のしかたと、この環境での測定結果</summary>

`tools/streaming/udpprobe.py`を使って、PCと同じネットワークのもう1台のコンピューターの間で、一定のペースのデータを両方向に送ります。

```sh
# on the PC
python3 udpprobe.py serve 47555
# on the other computer: the PC sends 40 Mbit/s for 10 s, then this one sends
python3 udpprobe.py down PC-ADDRESS 47555 40 10
python3 udpprobe.py up   PC-ADDRESS 47555 40 10
```

いちばん速かったパケットとくらべて、各パケットがどれだけ遅れて届いたかを表示します。この環境（プロバイダのWi-Fi 6ゲートウェイ、PCにMediaTek MT7922カード、PCはアイドル状態）での測定結果です。

| 送信側 | ふつうの遅れ | 16msより遅れたパケット | 10秒間の30ms超の停止 | 最悪 |
| --- | --- | --- | --- | --- |
| PC（Wi-Fi 6で接続） | 8.5〜9.5ms | 18〜23% | 31〜52回 | 320〜710ms |
| PC（Wi-Fi 5で接続） | 2.6〜3.0ms | 2〜4% | 4〜9回 | 37〜81ms |
| Wi-Fi 5カードのノートPC | 1.7〜2.5ms | 1〜4% | 2〜11回 | 36〜90ms |

</details>

<details>
<summary>同じカードでの小さな対策2つと、混み合ったチャンネル</summary>

- **PCIeの省電力。** `/etc/modprobe.d/mt7921e.conf`に`options mt7921e disable_aspm=Y`と書いて再起動します。対策前は負荷がかかるとルーターへのpingが平均70〜110msでしたが、対策後は15〜18msになりました。
- **Wi-Fiの省電力。** `nmcli connection modify "<network>" 802-11-wireless.powersave 2`。

混み合ったチャンネル（自分のチャンネルにご近所のネットワークがたくさんある）は、すべての端末に30〜60msの揺らぎを加えます。これはPC側では直せません。ケーブルでつなげば、PCはその影響から抜け出せます。

</details>

### ほかに見つかったこと

- **ストリーミング中にSteamのウィンドウがちらつく、またはページが読みこまれない。** 仮想画面しかないと、Steamの内蔵ブラウザが10秒ごとに再起動していました。そのため`stream-session`は`-cef-disable-gpu`をつけてSteamを起動します。
- **コントローラーが再接続されるとゲームが閉じる。** あるゲームは、Moonlightが再接続するたびにクラッシュしていました。ピクチャーインピクチャーをオンにすると<kbd>Home</kbd>で接続が切れなくなるので、これを避けられます。
- SunshineのWebページには、ログを見られる**Troubleshooting**ページがあります。キャプチャやエンコーダーの失敗は、まずここに出ます。
