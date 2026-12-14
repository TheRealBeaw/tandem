# Switchのゲーム：Eden DuoとPeanuts Native

Switchのゲームは、Tandemが知っている4つのアプリで遊べます。**Eden Duo**（2つめの画面にゲームごとのおとも画面が出るEden）、ふつうの**Eden**、持っているゲームをエミュレーターなしで動くように作りなおす**Peanuts Native**、そして同じ系統のネイティブアプリ**Asterwake**です。このページでは、Tandemがどうやってアプリを選ぶか、ゲームをネイティブ版にビルドする方法、そしてEden DuoとPeanuts Nativeで1つのセーブを共有するしくみを説明します。

> [!TIP]
> ここにあるものは、どれも使わなくてかまいません。Edenだけを入れていれば、SwitchのゲームはそのままEdenで始まります。

## Switchのゲームがどのアプリで動くか

Tandemはゲームごとに自動でアプリを選びます。ゲームごとに変えることもできます。

| アプリ | Tandemが使うとき |
| --- | --- |
| [Eden Duo](https://github.com/igawa6/eden-duo) | Switchでいちばん優先されるエミュレーター。インストールされていれば、すべてのSwitchのゲームの標準です |
| Eden | Eden Duoがインストールされていないとき、またはゲームに選んだとき |
| [Peanuts Native](https://github.com/igawa6/peanuts-native/releases) | 標準では、自分でビルドしたゲームだけ（[下](#peanuts-native)をご覧ください）。どのSwitchのゲームにも選べます |
| Peanuts Native+ | ゲームのプロファイルが多い、Peanuts Nativeのもう1つのビルド。別のパッケージとして正式版のとなりにインストールします。Tandemは正式版と同じように扱います |
| [Asterwake](https://github.com/Link-248/asterwake/releases) | ゲームに選んだとき、またはほかに遊べるアプリがないとき（[下](#asterwake)をご覧ください） |

1本のゲームについて、Tandemは次のように決めます。

1. **そのゲームに選んだエミュレーターで動きます**（<kbd>Y</kbd> › **ゲームを編集** › **プレイ** › **エミュレーター**。[エミュレーターを選ぶ](library.md#choosing-an-emulator)をご覧ください）。Peanuts NativeとPeanuts Native+は、どのSwitchのゲームでもこの一覧に並びます。Peanutsが準備済みだとTandemが知らないゲームでは、その項目に**先にPeanutsで「Prepare」が必要**と出ます。選ぶとPeanutsが開き、TandemがタイトルIDを知っていればそれも渡します。Asterwakeも並び、その項目には**ネイティブで起動、未準備ならアプリで準備**と出ます。
2. そうでなければ、**Peanuts Nativeがビルドしたゲームはそちらで動きます**。両方のPeanutsアプリでビルドしてあれば、こまめにアップデートしている正式版のPeanuts Nativeで動きます。Peanuts Native+だけでビルドしたゲームは、Peanuts Native+で動きます。
3. それ以外は機種のエミュレーターです（Eden Duo、なければEden。機種のエミュレーターは**設定 › ライブラリとアート › 機種とエミュレーター**で変えられます）。Peanutsでビルドしていないゲームが、選んでもいないのにPeanutsで動くことはありません。

**Switch 2のゲーム**（タイトルIDが`04`で始まるもの。Peanutsのライブラリ、Peanutsのパッケージ、ファイル名の`[04…]`でわかります）は、`switch`フォルダにある場合Peanuts Native+かAsterwakeでしか動きません。Peanuts Native+がインストールされていればそれが標準で、なければAsterwakeです。エミュレーターの一覧にもそう出ます。

**`switch2`フォルダ**は、Switchとは別の独立した機種です。ゲームは[Banana Native](https://git.eden-emu.dev/moceure/BananaNative/releases)で動きます。Banana Nativeは、準備済みのゲームならすぐに開き、まだなら準備のための自分の画面を開きます。AsterwakeとPeanuts Native+がインストールされていれば横に並び、Peanuts Native+でビルド済みのゲームではPeanuts Native+が標準になります。このフォルダに置けるのは`.nup`パッケージと展開済みのダンプ（`switch2/Some Game/base/exefs/main`）で、`.nsp`や`.xci`は使えません。

**アップデートや追加コンテンツはゲームではありません。** Switchのゲームのアップデートや追加コンテンツ（DLC）は、それぞれ別のダンプで、たいていゲームのフォルダに入っています。Tandemはこれらを並べません。名前にアップデートやDLCのタグ（`[UPD]`、`[UPD1.41]`、`[DLC …]`）があるファイル、本編のものではないタイトルID（アップデートは`800`、追加コンテンツは`1xxx`で終わります）のファイル、そしてアップデートやDLC用の名前のフォルダ（`updates/`、`dlcs/`）です。どちらとも書いていないファイルはゲームとして扱います。ゲームが1本だけ残ったフォルダはフォルダとしては出ず、ゲームがそのまま並びます。ゲームが何本もあるフォルダはフォルダのままです。アップデートやDLCしかないフォルダは、遊べるゲームがないので何も出ません。

**展開済みのゲーム。** 1つの`.nsp`や`.xci`ではなく、ファイルの入ったフォルダとして置いてあるゲーム（`switch/Some Game/base/exefs/main`、`base/`のとなりに`updates/`）は、フォルダ名で1本のゲームとして出ます。中身がゲームやフォルダとして出ることはありません。遊べるのはPeanuts NativeとAsterwakeだけで、標準ではビルドしたほうのPeanutsアプリで動きます。

**Peanutsのパッケージとしてだけ置いてあるゲーム。** Peanuts Nativeが自分の`.nup`パッケージとして持っていて、となりにダンプがないゲーム（`switch/Some Game/Some Game.nup`、そのとなりにビルド用の`<title ID>-work/`フォルダ）は、パッケージの名前で1本のゲームとして出ます。ビルド用のフォルダがゲームとして出ることはありません。ダンプもライブラリにあるときは、ダンプだけが出ます。これらはタイトルIDを使ってPeanutsで、またはパッケージのパスを使ってAsterwakeでしか遊べず、Switch 2のゲーム（タイトルIDが`04`で始まるもの）はPeanuts Native+で動きます。

エミュレーターを選んだあとで自動の選択に戻すには、**エミュレーター**の上で<kbd>A</kbd>を押し、**標準**と書かれたもの（そのゲームの標準：ビルド済みならPeanuts Native、それ以外は機種のいちばん上のエミュレーター）を選びます。

<details>
<summary>パッケージ名</summary>

| アプリ | パッケージ |
| --- | --- |
| Eden Duo | `io.github.zahakj.edenduo`または`dev.igawa6.edenduo`（両方あるときは前者） |
| Eden | `dev.eden.eden_emulator` |
| Peanuts Native | `dev.nxnative.android.peanuts` |
| Peanuts Native+ | `dev.nxnative.android.peanuts.plus` |
| Banana Native | `dev.bananative.android` |
| Asterwake | `dev.asterwake.android` |

</details>

## Eden Duoのゲーム画面

Switchのゲームの中には、下の画面に専用の2つめの画面が出るものがあります。

Eden Duoでは、ゲームはいつもどおり上画面に開き、下にはTandemが出ます。Eden Duoにそのゲームのそのバージョン用のおとも画面があれば、下画面の**ゲーム画面**ボタンで、ゲーム専用の2つめの画面（地図や持ち物など）をそこに出せます。右上の**隠す**で、画面がTandemに戻ります。

最初の一度だけ、TandemはShizukuを通してEden Duoを操作する権限を自分に与えます。[プレイ中](ayn-thor.md#while-you-play)をご覧ください。

## Peanuts Native

Peanuts Nativeは、手持ちのSwitchのゲームから、携帯ゲーム機の上で一度だけビルドして（Thorで5〜40分）、そのあとはネイティブで動かします。先にPeanuts Native自身のアプリで設定しておいてください。Tandemは、何があるかを聞くだけです。

> [!IMPORTANT]
> **[Shizuku](resume.md)が必要です。** TandemはPeanutsの操作コマンドを使ってライブラリを読んだりビルドを始めたりしますが、このコマンドはシェルからしか使えません。Shizukuがなければ、TandemはPeanutsのことを何も知らず、SwitchのゲームはこれまでどおりすべてEden DuoかEdenで動きます。

| 表示 | 場所 | 意味 |
| --- | --- | --- |
| **⚡ ネイティブ**のバッジ | 下画面のゲームの情報と、スポットライトのパネル | Peanutsでビルド済み。<kbd>A</kbd>でネイティブで遊べます |
| **ネイティブ版をビルド** | <kbd>Y</kbd> › **ゲームを編集** › **プレイ** | Peanutsにこのゲームとバージョンのプロファイルがあり、ビルドできます。<kbd>A</kbd>を押すと、ビルドできる中でいちばん機能の多いPeanutsアプリでビルドが始まります。ピップが「『…』のネイティブ版をビルド中です。5〜40分かかりますが、その間も遊べます」と言います |
| **ネイティブ版をビルド中** · `Importing · 31 %` | ビルド中の<kbd>Y</kbd> › **ゲームを編集** › **プレイ** | ビルドの段階と進み具合です。<kbd>A</kbd>でPeanutsにもう一度聞きます |
| 「Peanuts Nativeはこのコピーをビルドできません：…」 | ビルドのあとのメッセージ | Peanutsがビルドをことわりました。理由も出ます（たいていは、プロファイルのないバージョンのゲームです） |

Peanutsにプロファイルのないゲームには、項目が出ません。進み具合はPeanuts自身のアプリでも見られます。

![Peanuts Nativeでビルドしたゲームを選んでいるときの下画面：アート、ロゴ、⚡ ネイティブのバッジ。](../../site/assets/screenshots/guide/peanuts-native-badge.webp "Peanuts Nativeでビルドしたゲーム")

**下画面。** Peanuts Nativeは、そのゲーム用のおとも画面を用意しているときは2つめの画面を自分で描くので、Tandemは下画面をまかせます（**エミュレーターまかせ**のスタイル）。おとも画面のないビルド済みのゲームでは、ほかのゲームと同じく、下画面にTandemのゲームのアートが出ます。<kbd>Y</kbd> › **ゲームを編集** › **プレイ** › **プレイ中の下画面**で、ゲームごとに変えられます。

<details>
<summary>TandemがPeanutsの状態を知るしくみ</summary>

Tandemは、前面に出たとき（多くても30秒に1回）と、**ネイティブ版をビルド中**の上で<kbd>A</kbd>を押したときすぐに、Peanutsに何をビルド済みかを聞きます。

ゲームとPeanutsのライブラリは、ファイル、Peanutsが取りこんだ先のフォルダ（`switch/Some Game.nsp`なら`switch/Some Game/Some Game.nup`）、展開済みのゲームならそのフォルダ、または名前で結びつけます。

</details>

## Asterwake

[Asterwake](https://github.com/Link-248/asterwake)は、Switch 2のゲームと、少しずつ増えているSwitchのゲームをネイティブで動かします。Peanuts Nativeと同じ系統のアプリで、同じ`.nup`パッケージを読みます。先にAsterwakeでゲームを用意し（**Add game**、続いて**Prepare**）、**すべてのファイルへのアクセス**もオンにしておいてください。TandemにはAsterwakeがどのゲームを準備済みかわからないので、Asterwakeを自動で選ぶのは、ほかに遊べるアプリがないときだけです。それ以外のゲームでは、ゲームのエミュレーターの一覧で選んでください。

- **ゲームの起動。** TandemはAsterwakeにゲームのパスを渡します。Peanutsがダンプから作った`.nup`（`switch/Some Game/Some Game.nup`）があればそれを、なければゲーム自身のファイルかフォルダです。Asterwakeで準備済みのゲームはすぐに始まります。それ以外は、追加や準備のためにそのゲームでAsterwakeが開くので、終わったらもう一度Tandemから起動してください。
- **Shizukuはいりません。** **⚡ ネイティブ**のバッジも出ません。バッジはPeanutsのライブラリをもとにしているからです。
- **下画面。** Thorでは、ゲーム中はAsterwakeが自分で下画面を使うので（統計情報、ゲームのパッケージ、おとも画面、または黒。Asterwakeの**Settings › Display › Lower screen**で選びます）、Tandemは下画面をまかせます（**エミュレーターまかせ**）。ほかの携帯機ではAsterwakeは下画面に手を出さず、Tandemがいつもどおりゲームのアートを出します。<kbd>Y</kbd> › **ゲームを編集** › **プレイ** › **プレイ中の下画面**で、ゲームごとに変えられます。
- **セーブ**はAsterwakeの中にとどまり、Eden DuoやPeanutsには引き継がれません。

## Eden DuoとPeanuts Nativeで1つのセーブ

どちらのアプリで遊んでも、もう一方で続きから遊べます。

Peanuts Nativeでビルドしたゲームは、Eden Duoとは別に自分のセーブを持っています。Tandemはこの2つをそろえます。どちらかのアプリが、もう一方にもあるゲームを起動する直前に、**新しいほう**のセーブを、これから遊ぶほうのセーブに上書きコピーします。Eden Duoで1時間遊んでから、TandemでそのゲームをPeanutsで起動すれば、Eden Duoのセーブから続きを遊べます。Eden Duoに戻れば、ネイティブ版のセーブから続きです。

2つのPeanutsアプリも、それぞれ自分のセーブを持っています。片方でゲームを起動すると、まずもう片方の新しいセーブをコピーするので、Peanuts NativeとPeanuts Native+の間でゲームを移しても、遊んだ分が消えることはありません。

コピーすると、ピップが**Eden Duoのセーブから続けました**か**ネイティブ版のセーブから続けました**と言います。2つのセーブが同じ時点のものなら、何もコピーせず、何も言いません。

### 必要なもの

- **Eden Duo**（ふつうのEdenではなく）と、そのゲームをビルドしたPeanutsアプリ。両方ともインストールされていること。
- **root化した携帯ゲーム機で動くShizuku。** rootがないと、ピップが「セーブデータを引き継げませんでした：rootが使えません。どちらのセーブもそのままです」と言います。
- **Tandemから起動したゲーム。** Eden DuoやPeanuts自身のメニューから起動したゲームは同期しません。次にTandemから起動したときに追いつきます。

> [!NOTE]
> まだ開いているゲームは同期しません（メモリの中のセーブが本物だからです）。先に閉じてください。閉じないと、ゲームがそのまま呼び戻されるだけです。

<details>
<summary>rootが必要な理由</summary>

どちらのセーブもほかのアプリの非公開フォルダにあり、セーブは持ち主とSELinuxのラベルをそのまま保たないと、ゲームが「壊れている」と判断してしまいます。そのため、コピーはShizukuを通してroot（`su`）で行います。

</details>

### バックアップ

セーブを上書きする前に、Tandemはそのセーブをまるごとコピーして、ゲームとアプリごとに新しいものから20個までバックアップを残します。Tandemが勝手にバックアップを復元することはありません。元に戻したいときは、どちらのアプリも動いていない状態で、rootのファイルマネージャーを使ってバックアップのファイルをセーブに上書きコピーしてください。

<details>
<summary>バックアップの場所</summary>

```text
ROMs/tandem/save-sync/backups/<title ID>/eden/<date-time>/       an Eden Duo save that was replaced
ROMs/tandem/save-sync/backups/<title ID>/peanuts/<date-time>/    a Peanuts save that was replaced
```

`<title ID>`はゲームの16桁のSwitchのタイトルID、`<date-time>`は`20261116-213005`のような形です。新しい20個より古いバックアップは削除されます。

</details>

### Animal Crossing: New Horizons

Animal Crossingは、島の持ち主のアカウントをセーブの中に持っています。Eden DuoとPeanuts Nativeはアカウントが違うので、そのままコピーすると、住民が「どのユーザーアカウントにもひもづいていない」と表示されてしまいます。そこでTandemは、コピーするときに相手のアプリのアカウントを入れておきます。

<details>
<summary>アカウントの入れかえのしくみ</summary>

Tandemはセーブを復号し、アカウントを入れかえ、セーブのチェックサムを直して、もう一度暗号化します。これを行うのは、バージョン3.0.xのセーブで、チェックサムが正しく、アカウントがちょうど1回だけ入っているときだけです。それ以外は何もコピーせず、どちらのセーブもそのままで、ピップが理由を教えてくれます。

</details>

### うまくいかなかったとき

コピーに失敗しても、セーブが壊れることはありません。

セーブのすべての部分を、何かを書きこむ前に準備するので、途中でことわられても何も変わりません。置きかえられるセーブは先に[バックアップ](#backups)へコピーし、新しいセーブはまるごと入れかえます。セーブは古いものか新しいもののどちらかで、半分ずつ混ざることはありません。コピーに失敗すると、ピップが「セーブデータを引き継げませんでした：…」と理由を言い、どちらのセーブもそのままです。
