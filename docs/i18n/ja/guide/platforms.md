# 機種とエミュレーター

Tandemが対応している機種と起動できるエミュレーター、そして`platforms.json`を編集して自分で追加する方法です。ビルドし直しもアプリのアップデートも要りません。ファイルを書き換えて再スキャンするだけです。

## 最初から入っているもの

Tandemは最初から104機種に対応していて、それぞれに合うエミュレーターがインストールされていれば選択肢に出します。おもな機種は次のとおりです。

| 機種 | フォルダ名 | おもなファイル形式 | エミュレーター |
| --- | --- | --- | --- |
| Nintendo 3DS | `n3ds`、`3ds` | `.3ds` `.cia` `.cci` `.cxi` `.3dsx` `.zcci` | Azahar、RetroArch（Citra） |
| Nintendo DS | `nds` | `.nds` `.dsi` `.zip` `.7z` | melonDS Dual、melonDS、DraStic、RetroArch |
| Nintendo Switch | `switch` | `.nsp` `.xci` `.nca` `.nro`、隣にダンプがないPeanutsの`.nup`パッケージ | Eden Duo、Eden、Peanuts Native（Peanuts Nativeでビルドしたゲーム）、Asterwake（[Switchのゲーム](switch.md)を参照） |
| Nintendo Switch 2 | `switch2` | Banana Nativeの`.nup`パッケージと展開済みのダンプ | Banana Native、Asterwake（[Switchのゲーム](switch.md)を参照） |
| Nintendo Wii U | `wiiu` | `.wux` `.wud` `.wua` `.rpx` `.wuhb` | Cemu |
| Wii、GameCube | `wii`、`gc` | `.iso` `.rvz` `.wbfs` `.gcz` | Dolphin、RetroArch |
| Nintendo 64 | `n64` | `.n64` `.z64` `.v64` `.zip` | RetroArch（Mupen64Plus-Next、ParaLLEl）、Mupen64Plus FZ |
| NES、SNES | `nes`、`snes` | `.nes` `.sfc` `.smc` `.zip` | RetroArch（FCEUmm、Nestopia、Mesen、Snes9x、bsnes） |
| Game Boy、Color、Advance | `gb`、`gbc`、`gba` | `.gb` `.gbc` `.gba` `.zip` `.7z` | RetroArch（Gambatte、SameBoy、mGBA、gpSP） |
| PlayStation | `psx`、`ps1` | `.cue` `.chd` `.pbp` `.m3u` `.iso` | DuckStation、RetroArch、ARMSX1 |
| PlayStation 2 | `ps2` | `.iso` `.chd` `.cso` | ARMSX2、NetherSX2 |
| PSP | `psp` | `.iso` `.cso` `.chd` `.pbp` | PPSSPP |
| PS Vita | `psvita`、`vita` | `.dpt` `.psvita` | Vita3K、Vitaのゲームのネイティブ移植版（対応するゲームのみ） |
| PlayStation 4 | `ps4` | 1行だけのショートカットファイル`.ps4`（[PS4のゲーム](#ps4-games)を参照） | Bachata S4 |
| Genesis、Master System、Game Gear | `genesis`、`megadrive`、`mastersystem`、`gamegear` | `.md` `.gen` `.sms` `.gg` `.zip` | RetroArch（Genesis Plus GX、PicoDrive） |
| Saturn、Dreamcast | `saturn`、`dreamcast` | `.chd` `.cue` `.gdi` `.cdi` | Yaba Sanshiro、Flycast、Redream、RetroArch |
| Arcade、Neo Geo | `arcade`、`mame`、`fbneo`、`neogeo` | `.zip` `.7z` `.chd` | RetroArch（FinalBurn Neo、MAME）、MAME4droid |
| Windows | `windows`、`pc`、`steam` | `.steam` `.epic` `.pcgame` `.desktop`などのショートカット。[ストリーミングするゲーム](streaming.md)には`.moonlight`。DroidDeckやGameNativeにインストールしたゲームは自動で加わります（[やり方](library.md#games-installed-in-droiddeck-and-gamenative)） | GameNative、DroidDeck、Winlator、Moonlight（ストリーミングするゲームのみ） |
| DOS、ScummVM | `dos`、`scummvm` | `.zip` `.dosz` `.exe` `.scummvm` | DOSBox Pure、ScummVM |

機種が表示されるのは、そのフォルダにゲームが1本以上あるときだけです。すべての機種、フォルダ名、ファイル形式は、内蔵の[`platforms.json`](../../../../app/src/main/assets/platforms.json)に載っています。PCのゲームはショートカットファイルです。くわしくは[WindowsとSteamのゲーム](library.md#windows-and-steam-games)で説明しています。

### PS4のゲーム

PS4のゲームは、それを動かすアプリにインストールしたままにします。Tandem側には、ゲームごとに小さなテキストファイルを`ROMs/ps4`に置き、そこにゲームのタイトルIDを書きます。

```
[ps4_title_id] CUSA04943
```

`.ps4`ファイルを開くと、Bachata S4でゲームが起動します。ファイル名をゲームの名前にすると（`The Last Guardian.ps4`）、アートやゲーム情報（説明、ジャンル、発売年）がほかのゲームと同じように見つかります。ScreenScraperはタイトルIDでも照合するので、`CUSA04943.ps4`という名前だけのファイルでも見つかることがあります。PS4のゲームを追加する前にLaunchBoxのデータベースをダウンロードしていた場合は、次にWi-Fiにつないだとき、TandemがPS4の分も含めてダウンロードし直し、説明を埋めます。

## 「機種とエミュレーター」画面

機種ごとのエミュレーターを選んだり、機種をオン・オフしたり、フォルダを追加したりする場所です。ファイルを直接いじる必要はありません。

**設定 › ライブラリとアート › 機種とエミュレーター**には、Tandemが知っているすべての機種がタイルのグリッドで並びます。タイルには機種の画像（ホーム画面と同じアイコンパックのもの、またはTandemが描いた本体のイラスト）、名前、ゲームの本数が出て、本数の横にはその機種を動かすエミュレーターのアプリアイコンが表示されます。当てはまるときは、すみに**エミュなし**、**オフ**、**下画面**と出ます。

- **タブ。** 上にある3つのタブで分けられ、それぞれに数が出ます。**ライブラリにある機種**（ゲームのある機種）、**オフにした機種**、**ほかの機種**（ゲームがまだ見つかっていない機種。フォルダを追加すれば使えるようになります）です。<kbd>L1</kbd> / <kbd>R1</kbd>でタブを切り替えます。
- **並び順。** ゲームの多い機種が先に並びます。本数が同じならメーカー順なので、同じメーカーの機種がまとまります。
- **検索。** <kbd>X</kbd>（または検索欄）で、名前、略称、メーカーで探せます。「sega」「gba」「Sony」など。

![機種とエミュレーター：検索欄と、数のついた「ライブラリにある機種」「オフにした機種」「ほかの機種」のタブ。その下に機種のタイル（3DS、DS、Switch、PC、Wii U、続いてGame Boy、GBA、GBC、Vita）がグリッドで並び、それぞれに画像、名前、ゲームの本数、エミュレーターのアイコンがあります。](../../site/assets/screenshots/guide/systems-emulators.webp "機種とエミュレーター")

機種で<kbd>A</kbd>を押すと、その機種のページが開きます。キービジュアルの上に機種の画像が重なります。

| 項目 | できること |
| --- | --- |
| ライブラリに表示 | オン（デフォルト）とオフを切り替えるスイッチ。オフにした機種はゲームごとライブラリから消え、オンに戻すまで**オフにした機種**で待っています |
| エミュレーター | その機種を動かせるすべてのエミュレーターが、アプリアイコンつきのカードで並びます（インストール済みのものが先）。使っているものには**デフォルト**（チェックつき）、ほかのインストール済みのものには**インストール済み**（<kbd>A</kbd>でデフォルトにします）、インストールしていないものには**入手する**と出ます（ObtainiumがあればGitHubのリリースをObtainiumで、なければPlayストアを開きます） |
| ゲームを起動する画面 | この機種のゲームを**上画面**（デフォルト）と**下画面**のどちらで起動するか。画面の小さなイラストつきのカード2枚から選びます。ゲームごとの**起動する画面**（<kbd>Y</kbd> › **ゲームを編集** › **プレイ**）のほうが優先されます |
| プレイ中の下画面 | この機種のゲーム中に下画面に何を出すか。選択肢ごとにカードがあります。ゲームのアート、おとも画面、画面オフ、エミュレーターまかせ（PCのゲームではデッキも）。選ぶまでは**設定 › 2画面 › プレイ中**に従います。3DSとDSの最初の設定は「エミュレーターまかせ」です |
| フォルダ | その機種のフォルダのうち、実際にあるものがカードで並びます。よくある名前のものは**内蔵**、自分で追加したものは**追加済み**（<kbd>A</kbd>で外せます。「元に戻す」で取り消しも可能）。よくある名前でまだないフォルダは、1枚の**ここも探す**カードにまとめて表示します |
| フォルダを追加… | この機種のゲームだけが入ったフォルダを、端末やSDカードのどこからでも1つ追加します |

<kbd>B</kbd>で、開いたタイルに戻ります（機種をオフにしたばかりなら、移った先のタブで）。画面が1つだけのときは、「ゲームを起動する画面」と「プレイ中の下画面」は出ません。

ゲームごとに、機種の設定とは別のエミュレーターを使うこともできます。そのゲームで<kbd>Y</kbd> › **ゲームを編集** › **プレイ** › **エミュレーター**を選びます。

![Nintendo DSのページ：機種の画像、メーカー、ゲームの本数と「ライブラリに表示」のスイッチ。その下にエミュレーターがアプリアイコンつきで1列に4つずつ並び、melonDS Dualにデフォルトのチェック、ほかは「インストール済み」、melonDSとDraSticには「入手する」。](../../site/assets/screenshots/guide/system-page.webp "機種のページ")

## 自分のplatforms.jsonを使う

「機種とエミュレーター」画面でできないこと（新しい機種、Tandemがまだ知らないエミュレーター、ほかのファイル形式）は、自分で用意した一覧をTandemに読みこませれば実現できます。ビルドし直しもアプリのアップデートも要りません。内蔵の一覧は[`app/src/main/assets/platforms.json`](../../../../app/src/main/assets/platforms.json)です。変更するには：

1. そのファイルを、端末の`ROMs/tandem/platforms.json`にコピーします。
2. 編集します。機種を追加したり、エミュレーターを追加したり、フォルダ名を変えたりします。
3. Tandemで**設定 › ライブラリとアート › ゲームを再スキャン**を選びます。

> [!IMPORTANT]
> `ROMs/tandem/platforms.json`があると、Tandemは内蔵の一覧の代わりに、まるごとそちらを使います。変えるつもりのない機種が消えないように、内蔵ファイルのコピーから始めてください。

> [!TIP]
> 編集したあとに機種が1つも出なくなったら、JSONの文法ミス（カンマの抜けなど）があるのかもしれません。JSONバリデーターに貼り付けると、どの行か確かめられます。

## 書きかた

ファイルは、`platforms`リストを持つ1つのオブジェクトです。リストの各項目が1つの機種で、その中に、その機種を動かすエミュレーターを書きます。

<details>
<summary>項目の完全な例（RetroArchで動かすGBA）</summary>

```json
{
  "platforms": [
    {
      "id": "gba",
      "name": "Game Boy Advance",
      "short": "GBA",
      "folders": ["gba"],
      "extensions": ["gba", "zip", "7z"],
      "skipDirs": [],
      "art": ["gba"],
      "players": [
        {
          "name": "RetroArch",
          "component": "com.retroarch.aarch64/com.retroarch.browser.retroactivity.RetroActivityFuture",
          "action": "android.intent.action.MAIN",
          "game": "extra-path:ROM",
          "extras": {
            "LIBRETRO": "/data/data/com.retroarch.aarch64/cores/mgba_libretro_android.so",
            "CONFIGFILE": "/storage/emulated/0/Android/data/com.retroarch.aarch64/files/retroarch.cfg"
          }
        }
      ]
    }
  ]
}
```

</details>

### 機種のフィールド

| フィールド | 必須 | 意味 |
| --- | --- | --- |
| `id` | はい | ほかと重ならない、短い小文字の名前。各ゲームを見分ける情報の一部（`gba/Some Game.gba`）なので、あとで変えると、その機種のお気に入りやプレイ時間をTandemが忘れてしまいます。 |
| `name` | はい | 正式名称。機種のカードや下画面に表示します。 |
| `short` | いいえ | タイルやピルに使う、`GBA`のような数文字の略称。省略すると`name`。 |
| `folders` | いいえ | どのゲームフォルダでもこの機種を表すフォルダ名（ゆるやかに照合します。[ゲームの見つけかた](library.md#how-games-are-found)を参照）。省略すると`id`。フルパスを書くと、それ自体が追加のフォルダになります。 |
| `extensions` | はい | ゲームとして数えるファイルの拡張子。ドットはつけません。大文字・小文字は区別しません。 |
| `skipDirs` | いいえ | 無視するサブフォルダの名前。ゲームの隣に置かれたエミュレーターのデータ用です。 |
| `art` | いいえ | アートワークを読む、`ROMs/downloaded_media/`の下のフォルダ名。省略すると`id`。取得したアートは最初のフォルダに保存します。 |
| `aliases` | いいえ | 機種の別名。CocoonやDaijishoのプラットフォームファイル、テーマパックのアートとの照合に使います（`n3ds`に対する`3ds`）。 |
| `players` | はい | この機種を動かせるエミュレーター。最初のものがデフォルトです。 |

### エミュレーターのフィールド

`players`の各項目は、1つのエミュレーターの起動のしかたを表します。

| フィールド | 必須 | 意味 |
| --- | --- | --- |
| `name` | いいえ | ゲームのメニューに表示する名前。省略するとパッケージ名。 |
| `component` | はい | エミュレーターのアクティビティ。`package/full.activity.Name`の形で書きます。 |
| `action` | いいえ | インテントのアクション。省略すると`android.intent.action.VIEW`。 |
| `game` | いいえ | ゲームの渡しかた。下を参照。省略すると`data`。 |
| `extras` | いいえ | インテントと一緒に送る追加の値。JSONの型はそのまま保たれます：文字列、リスト（文字列の配列として送ります）、`true`/`false`、数値。テンプレートを使った数値は`{"int": "{file.id}"}`と書きます（`long`、`float`、`bool`、`uri`、`string`も同様）。そのオブジェクトに`"optional": true`を加えると、`{tags.<name>}`が読む`[name]`の行がないファイルでは、そのextraを送りません（DroidDeckの`game_source`）。 |
| `extensions` | いいえ | このプレイヤーが開くファイルの拡張子。その機種のほかのファイルはほかのプレイヤーに回り、ゲームのメニューでも、このプレイヤーはこれらのファイルにだけ出てきます。DroidDeckは`steam`、`steamappid`と、各ストアのもの（`epic`、`gog`、`amazon`、`xbox`…）を挙げています。 |
| `own` | いいえ | `true`：`extensions`のファイルはこのプレイヤー専用になります。機種のデフォルトがどれであっても、これらのファイルにはほかのプレイヤーを使わず、選択肢にも出しません。Moonlightは`moonlight`を専用にしています。 |
| `firstDisc` | いいえ | `true`：このプレイヤーは複数ディスクのゲームの`.m3u`プレイリスト（共有ドキュメントとして渡すもの）を開けないので、Tandemはディスク1を渡し、ディスクの交換はプレイヤー自身のメニューで行います。Dolphin、ARMSX2、NetherSX2に設定してあります。[複数ディスクのゲーム](library.md#multi-disc-games)をご覧ください。 |
| `data`、`type` | いいえ | インテントのデータとMIMEタイプのテンプレート。ゲームファイル以外のもの（たとえば`gamenative://run?appid={file.id}`）を求めるプレイヤー用です。 |
| `categories` | いいえ | 追加するインテントのカテゴリ。 |
| `byExtension` | いいえ | ファイルの種類ごとの変更。拡張子ごと（フォルダ形式のゲームなら`dir`）のオブジェクトに、それぞれの`action`、`game`、`data`、`extras`を書きます。GameNativeは、拡張子に応じて`game_source`を送るのに使っています。 |
| `store` | いいえ | エミュレーターの入手先。GitHubのリリースページは、Obtainiumがインストールされていればそちらで開き、なければPlayストアを開きます。 |
| `note` | いいえ | ファイルを編集する人へのメモ。Tandemは無視します。 |

> [!TIP]
> `{"core": "mgba"}`は、そのコアを使うRetroArch（`com.retroarch.aarch64`）の短縮形です。別のRetroArchのビルドなら`"package"`を加えます。`players`の代わりに`"launch"`オブジェクトを1つだけ書いてもかまいません。

`game`フィールドは、次のどれかの形をとります。

| 値 | エミュレーターが受け取るもの |
| --- | --- |
| `data` | インテントのデータとして、ゲームへのコンテンツリンク。ほとんどの単体エミュレーター。 |
| `extra-uri:<key>` | 同じコンテンツリンクを、`<key>`という名前のextraで。 |
| `extra-path:<key>` | ふつうのファイルパスを、`<key>`という名前のextraで。RetroArchはこの方式です。 |
| `data-file` | インテントのデータとして、`file://`リンク。 |
| `none` | 何も渡しません。代わりに、テンプレートを使って`extras`か`data`にゲームを入れます（Vita3K、GameNative、DroidDeck）。 |

<details>
<summary>extras、data、typeで使えるテンプレート</summary>

`{file.path}`、`{file.uri}`（共有リンク）、`{file.fileuri}`、`{file.name}`、`{file.stem}`、`{file.ext}`、`{file.dir}`、`{file.mime}`、`{file.id}`（Vitaの`.dpt`やPCの`.steam`のような小さなショートカットファイルの中のID）、`{file.text}`（その1行目）、`{tags.<name>}`（中にある`[name] value`の行。なければファイルのID。GameNativeの`{tags.gamenative}`とDroidDeckの`{tags.droiddeck}`は、それぞれのゲーム用にTandemが作ったファイルと、どのショートカットのIDも読みます）、`{storage}`、`{roms}`、`{package}`。

</details>

<details>
<summary>コンテンツリンクに、選んだゲームフォルダが必要な理由</summary>

コンテンツリンクは、選んだゲームフォルダ（最初の起動時、または**設定 › ライブラリとアート › ゲームフォルダ**で選んだもの）の中を指し、Tandemはエミュレーターにそのファイル1つへのアクセスを許可します。だから、`data`や`extra-uri`を使うエミュレーターでは、セットアップの2つめの手順が大切なのです。

</details>

## エミュレーターのcomponentとactionを調べる

たいていのエミュレーターのプロジェクトは、フロントエンドからの起動のしかたを説明しています。ドキュメントで「frontend」「intent」「ES-DE」を探してみてください。ES-DE自身の設定（Android用の`es_find_rules.xml`と`es_systems.xml`）には、多くのエミュレーターのアクティビティとアクションが載っていて、そのまま書き換えて使えます。

| ES-DEでは | `platforms.json`では |
| --- | --- |
| `es_find_rules.xml`にあるエミュレーターの`package/activity` | `component` |
| `%ACTION%=…` | `action` |
| `%DATA%=%ROMSAF%` | `"game": "data"` |
| `%EXTRA_key%=%ROM%`（ファイルパス） | `"game": "extra-path:key"` |
| `%EXTRA_key%=%ROMSAF%`（コンテンツリンク） | `"game": "extra-uri:key"` |
| そのほかの`%EXTRA_key%=value` | `extras`の項目 |

<details>
<summary>パソコンからadbでアプリのアクティビティを一覧する</summary>

```sh
adb shell cmd package resolve-activity --brief -a android.intent.action.VIEW <package>
adb shell dumpsys package <package> | grep -i activity
```

</details>

## 1つの機種に複数のエミュレーター

`players`に項目を追加します。最初のものがデフォルトで、ゲームのメニューからゲームごとに別のものを選べます（<kbd>Y</kbd> › **ゲームを編集** › **プレイ** › **エミュレーター**）。たとえば、GBAでRetroArchのほかに単体のmGBAも選べるようにするなら、2つめのプレイヤーとして追加します。

## うまくいったらシェアを

エミュレーターが動くようになったら、ぜひシェアしてください。その項目を添えて[新しいエミュレーターのリクエスト](https://github.com/ZahakJ/tandem/issues/new?template=new_emulator.yml)を立てるか、内蔵ファイルに追加するプルリクエストを送ってください。
