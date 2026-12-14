# 平台与模拟器

Tandem 认识哪些平台、会启动哪些模拟器，以及如何通过编辑 `platforms.json` 添加你自己的：不用重新构建，也不用更新应用，改个文件再重新扫描就行。

## 内置支持

Tandem 开箱就能识别 104 个平台，装好的模拟器只要合适，都会列出来供你选。常见的有：

| 平台 | 文件夹名 | 主要文件类型 | 模拟器 |
| --- | --- | --- | --- |
| Nintendo 3DS | `n3ds`、`3ds` | `.3ds` `.cia` `.cci` `.cxi` `.3dsx` `.zcci` | Azahar、RetroArch (Citra) |
| Nintendo DS | `nds` | `.nds` `.dsi` `.zip` `.7z` | melonDS Dual、melonDS、DraStic、RetroArch |
| Nintendo Switch | `switch` | `.nsp` `.xci` `.nca` `.nro`，以及旁边没有游戏镜像的 Peanuts `.nup` 包 | Eden Duo、Eden、Peanuts Native（它已构建好的游戏）、Asterwake（见 [Switch 游戏](switch.md)） |
| Nintendo Switch 2 | `switch2` | Banana Native 的 `.nup` 包和解包后的转储 | Banana Native、Asterwake（见 [Switch 游戏](switch.md)） |
| Nintendo Wii U | `wiiu` | `.wux` `.wud` `.wua` `.rpx` `.wuhb` | Cemu |
| Wii、GameCube | `wii`、`gc` | `.iso` `.rvz` `.wbfs` `.gcz` | Dolphin、RetroArch |
| Nintendo 64 | `n64` | `.n64` `.z64` `.v64` `.zip` | RetroArch (Mupen64Plus-Next, ParaLLEl)、Mupen64Plus FZ |
| NES、SNES | `nes`、`snes` | `.nes` `.sfc` `.smc` `.zip` | RetroArch (FCEUmm, Nestopia, Mesen, Snes9x, bsnes) |
| Game Boy、Color、Advance | `gb`、`gbc`、`gba` | `.gb` `.gbc` `.gba` `.zip` `.7z` | RetroArch (Gambatte, SameBoy, mGBA, gpSP) |
| PlayStation | `psx`、`ps1` | `.cue` `.chd` `.pbp` `.m3u` `.iso` | DuckStation、RetroArch、ARMSX1 |
| PlayStation 2 | `ps2` | `.iso` `.chd` `.cso` | ARMSX2、NetherSX2 |
| PSP | `psp` | `.iso` `.cso` `.chd` `.pbp` | PPSSPP |
| PS Vita | `psvita`、`vita` | `.dpt` `.psvita` | Vita3K，以及 Vita 游戏的原生移植版（只用于各自对应的游戏） |
| PlayStation 4 | `ps4` | `.ps4` 单行快捷方式文件，见 [PS4 游戏](#ps4-games) | Bachata S4 |
| Genesis、Master System、Game Gear | `genesis`、`megadrive`、`mastersystem`、`gamegear` | `.md` `.gen` `.sms` `.gg` `.zip` | RetroArch (Genesis Plus GX, PicoDrive) |
| Saturn、Dreamcast | `saturn`、`dreamcast` | `.chd` `.cue` `.gdi` `.cdi` | Yaba Sanshiro、Flycast、Redream、RetroArch |
| 街机、Neo Geo | `arcade`、`mame`、`fbneo`、`neogeo` | `.zip` `.7z` `.chd` | RetroArch (FinalBurn Neo, MAME)、MAME4droid |
| Windows | `windows`、`pc`、`steam` | `.steam` `.epic` `.pcgame` `.desktop` 等快捷方式；[串流游戏](streaming.md)用 `.moonlight`；装在 DroidDeck 或 GameNative 里的游戏会自动加入（[方法](library.md#games-installed-in-droiddeck-and-gamenative)） | GameNative、DroidDeck、Winlator、Moonlight（仅限串流游戏） |
| DOS、ScummVM | `dos`、`scummvm` | `.zip` `.dosz` `.exe` `.scummvm` | DOSBox Pure、ScummVM |

平台只有在它的文件夹里至少有一款游戏时才会出现。内置的 [`platforms.json`](../../../../app/src/main/assets/platforms.json) 列出了每个平台、文件夹名和文件类型。PC 游戏是快捷方式文件；[Windows 和 Steam 游戏](library.md#windows-and-steam-games)里有详细说明。

### PS4 游戏

PS4 游戏一直装在运行它的应用里；Tandem 在 `ROMs/ps4` 里为每款游戏放一个小文本文件，里面写着游戏的 Title ID：

```
[ps4_title_id] CUSA04943
```

`.ps4` 文件会在 Bachata S4 里打开游戏。用游戏名给文件命名（`The Last Guardian.ps4`），它的图片和资料（简介、类型、年份）就能像其他游戏一样找到。ScreenScraper 也能按 Title ID 匹配，所以只叫 `CUSA04943.ps4` 的文件在那里照样能找到。如果你是在添加 PS4 游戏之前下载的 LaunchBox 数据库，Tandem 会在下次连上 Wi-Fi 时重新下载一次（这次包含 PS4），并补上这些游戏的简介。

## “平台和模拟器”页面

在这里为每个平台选模拟器、开启或关闭平台、添加文件夹，全程不用碰任何文件。

**设置 › 游戏库与图片 › 平台和模拟器** 会把 Tandem 认识的每个平台显示成网格图块，每块都有平台的图片（和主页一样来自你的图标包，或者是 Tandem 画的主机）、名称和游戏数量，数量旁边是负责运行它的模拟器的应用图标。需要时，图块角上会显示 **无模拟器**、**已关闭** 或 **下屏**。

- **标签页。** 顶部的三个标签页给它们分类，每个都带数量：**已在游戏库**（有游戏的平台）、**已关闭**，以及 **更多平台**（还没找到它们的游戏；添加一个文件夹就能开始）。<kbd>L1</kbd> / <kbd>R1</kbd> 在标签页之间切换。
- **顺序。** 游戏最多的平台排在前面；数量相同的按厂商排，同一家厂商的平台会排在一起。
- **搜索。** <kbd>X</kbd>（或搜索框）可以按名称、简称或厂商搜索：“sega”“gba”“Sony”。

![平台和模拟器：搜索框，以及带数量的“已在游戏库”“已关闭”“更多平台”标签页，下面是平台图块网格（3DS、DS、Switch、PC、Wii U，然后是 Game Boy、GBA、GBC 和 Vita），每块都有图片、名称、游戏数量和模拟器图标。](../../site/assets/screenshots/guide/systems-emulators.webp "平台和模拟器")

在平台上按 <kbd>A</kbd> 会打开它的页面，平台图片叠在它的主视觉图上：

| 部分 | 作用 |
| --- | --- |
| 在游戏库中显示 | 一个开关：开（默认）或关。关闭的平台会连同游戏一起从游戏库里消失，在 **已关闭** 下面等你重新打开 |
| 模拟器 | 能运行这个平台的每个模拟器，显示为带应用图标的卡片，已安装的排在前面：正在用的那个显示 **默认**（打勾），其他已安装的显示 **已安装**（按 <kbd>A</kbd> 设为默认），没安装的显示 **去获取**（GitHub 发布的版本在你装了 Obtainium 时用它打开，否则打开 Play 商店） |
| 游戏启动屏幕 | **上屏**（默认）或 **下屏**，两张卡片上画着小小的屏幕示意，作用于这个平台的游戏。单款游戏自己的 **启动屏幕**（<kbd>Y</kbd> › **编辑游戏** › **游玩**）优先 |
| 游戏时的下屏 | 这个平台的游戏运行时，下屏显示什么，每个选项一张卡片：游戏图片、Tandem 游戏助手、熄屏、交给模拟器（PC 游戏还有 Deck）。在你选择之前跟随 **设置 › 双屏 › 游戏时**；3DS 和 DS 默认交给模拟器 |
| 文件夹 | 这个平台已存在的文件夹，显示为卡片：常用名称显示 **内置**，你添加的显示 **已添加**（按 <kbd>A</kbd> 移除，可以撤销）。还不存在的常用名称合用一张 **也会查找** 卡片 |
| 添加文件夹… | 再选一个只放这个平台游戏的文件夹，设备或 SD 卡上任何位置都行 |

<kbd>B</kbd> 回到你打开的那个图块（如果你刚把平台关掉，就回到它所在的新标签页）。只有一块屏幕时，“游戏启动屏幕”和“游戏时的下屏”不会显示。

单款游戏仍然可以用和平台不同的模拟器：在它上面按 <kbd>Y</kbd> › **编辑游戏** › **游玩** › **模拟器**。

![Nintendo DS 的页面：平台图片、厂商和游戏数量，以及“在游戏库中显示”开关；下面是每行四个、带应用图标的模拟器：melonDS Dual 作为默认打了勾，其他标着“已安装”，melonDS 和 DraStic 显示“去获取”。](../../site/assets/screenshots/guide/system-page.webp "平台的页面")

## 使用你自己的 platforms.json

“平台和模拟器”页面做不到的事（新平台、Tandem 还不认识的模拟器、其他文件类型），可以给 Tandem 一份你自己的列表。不用重新构建，也不用更新应用。内置列表是 [`app/src/main/assets/platforms.json`](../../../../app/src/main/assets/platforms.json)。修改方法：

1. 把这个文件复制到设备上的 `ROMs/tandem/platforms.json`。
2. 编辑它：添加平台、添加模拟器、修改文件夹名。
3. 在 Tandem 里选 **设置 › 游戏库与图片 › 重新扫描游戏**。

> [!IMPORTANT]
> 只要 `ROMs/tandem/platforms.json` 存在，Tandem 就会完全用它代替内置列表。请从内置文件的副本开始改，这样你不打算动的平台都还在。

> [!TIP]
> 如果改完之后 Tandem 一个平台都不显示，多半是文件有 JSON 语法错误，比如少了个逗号。把它贴进任意一个 JSON 校验工具，就能找到出错的那一行。

## 文件格式

文件是一个带 `platforms` 列表的对象。每一项是一个平台，以及运行它的模拟器：

<details>
<summary>一个完整的示例条目（用 RetroArch 运行 GBA）</summary>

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

### 平台字段

| 字段 | 必填 | 含义 |
| --- | --- | --- |
| `id` | 是 | 一个简短、唯一的小写名称。它是每款游戏身份的一部分（`gba/Some Game.gba`），所以以后改了它，Tandem 就会忘掉这个平台的收藏和游玩时长。 |
| `name` | 是 | 完整名称，显示在平台卡片和下屏上。 |
| `short` | 否 | 用在图块和胶囊上的几个字母，比如 `GBA`。默认等于 `name`。 |
| `folders` | 否 | 在任何游戏文件夹里代表这个平台的文件夹名（宽松匹配，见[游戏是怎么找到的](library.md#how-games-are-found)）。默认等于 `id`。写完整路径则单独算作一个文件夹。 |
| `extensions` | 是 | 算作游戏的文件扩展名，不带点。不区分大小写。 |
| `skipDirs` | 否 | 要忽略的子文件夹名，用于放在游戏旁边的模拟器数据。 |
| `art` | 否 | 从 `ROMs/downloaded_media/` 下哪些文件夹取图片。默认等于 `id`。刮削时存进第一个。 |
| `aliases` | 否 | 这个平台的其他名称，用来匹配 Cocoon 和 Daijisho 的平台文件，以及主题包的图片（比如 `n3ds` 的别名 `3ds`）。 |
| `players` | 是 | 能运行这个平台的模拟器。第一个是默认。 |

### 模拟器字段

`players` 里的每一项描述如何启动一个模拟器。

| 字段 | 必填 | 含义 |
| --- | --- | --- |
| `name` | 否 | 显示在游戏菜单里。默认是包名。 |
| `component` | 是 | 模拟器的 Activity，写成 `package/full.activity.Name`。 |
| `action` | 否 | Intent 的 action。默认是 `android.intent.action.VIEW`。 |
| `game` | 否 | 游戏怎么交过去；见下文。默认是 `data`。 |
| `extras` | 否 | 随 Intent 发送的额外值。它们保留 JSON 类型：字符串、列表（作为字符串数组发送）、`true`/`false` 或数字。模板化的数字写成 `{"int": "{file.id}"}`（还有 `long`、`float`、`bool`、`uri`、`string`）。在这个对象里加上 `"optional": true`，文件里如果没有 `{tags.<name>}` 要读的那行 `[name]`，就不发送这个 extra（DroidDeck 的 `game_source`）。 |
| `extensions` | 否 | 这个模拟器能打开的文件扩展名。这个平台的其他文件交给它的其他模拟器，游戏菜单也只对这些文件提供它。DroidDeck 列出了 `steam`、`steamappid` 以及它支持的各个商店（`epic`、`gog`、`amazon`、`xbox`…）。 |
| `own` | 否 | `true`：`extensions` 里的文件只归这个模拟器。这些文件既不会交给该平台的其他模拟器，菜单里也不会提供它们，不管平台的默认模拟器是哪个。Moonlight 独占 `moonlight`。 |
| `firstDisc` | 否 | `true`：这个模拟器打不开多光盘游戏的 `.m3u` 播放列表（以共享文档形式交过去），所以 Tandem 给它第 1 张光盘，换盘在模拟器自己的菜单里操作。Dolphin、ARMSX2 和 NetherSX2 有这一项。见[多光盘游戏](library.md#multi-disc-games)。 |
| `data`、`type` | 否 | Intent 的 data 和 MIME 类型的模板，适用于需要传游戏文件以外内容的模拟器（比如 `gamenative://run?appid={file.id}`）。 |
| `categories` | 否 | 要添加的 Intent category。 |
| `byExtension` | 否 | 针对某一类文件的改动：每个扩展名一个对象（文件夹形式的游戏用 `dir`），带上它自己的 `action`、`game`、`data` 或 `extras`。GameNative 用它按扩展名发送 `game_source`。 |
| `store` | 否 | 去哪里获取这个模拟器。装了 Obtainium 时，GitHub 发布页会在 Obtainium 里打开；没装就打开 Play 商店。 |
| `note` | 否 | 写给编辑文件的人看的备注；Tandem 会忽略它。 |

> [!TIP]
> `{"core": "mgba"}` 是“RetroArch（`com.retroarch.aarch64`）加这个核心”的简写；其他 RetroArch 版本再加上 `"package"`。用单个 `"launch"` 对象代替 `players` 也可以。

`game` 字段可以取以下几种值：

| 值 | 模拟器收到什么 |
| --- | --- |
| `data` | 指向游戏的 content 链接，作为 Intent 的 data。大多数独立模拟器都这样。 |
| `extra-uri:<key>` | 同样的 content 链接，放在名为 `<key>` 的 extra 里。 |
| `extra-path:<key>` | 普通文件路径，放在名为 `<key>` 的 extra 里。RetroArch 就是这样。 |
| `data-file` | 一个 `file://` 链接，作为 Intent 的 data。 |
| `none` | 什么都不传：游戏改为通过模板放进 `extras` 或 `data`（Vita3K、GameNative、DroidDeck）。 |

<details>
<summary>可以在 extras、data 和 type 里用的模板</summary>

`{file.path}`、`{file.uri}`（共享链接）、`{file.fileuri}`、`{file.name}`、`{file.stem}`、`{file.ext}`、`{file.dir}`、`{file.mime}`、`{file.id}`（小快捷方式文件里的 ID，比如 Vita 的 `.dpt` 或 PC 的 `.steam`）、`{file.text}`（它的第一行）、`{tags.<name>}`（其中的一行 `[name] value`；没有的话就是文件的 ID：GameNative 的 `{tags.gamenative}` 和 DroidDeck 的 `{tags.droiddeck}` 读取 Tandem 为它们的游戏生成的文件，以及任何快捷方式的 ID）、`{storage}`、`{roms}` 和 `{package}`。

</details>

<details>
<summary>为什么 content 链接需要先选好游戏文件夹</summary>

content 链接指向你选好的游戏文件夹（首次启动时选的，或者在 **设置 › 游戏库与图片 › 游戏文件夹** 里选的），Tandem 会给模拟器授予访问那一个文件的权限。所以对于使用 `data` 或 `extra-uri` 的模拟器，第二个设置步骤很重要。

</details>

## 查找模拟器的 component 和 action

大多数模拟器项目都写了前端该怎么启动它们；在它们的文档里搜“frontend”“intent”或“ES-DE”。ES-DE 自己的配置（Android 版的 `es_find_rules.xml` 和 `es_systems.xml`）列出了许多模拟器的 Activity 和 action，可以直接对应过来：

| ES-DE 里 | `platforms.json` 里 |
| --- | --- |
| `es_find_rules.xml` 里模拟器的 `package/activity` 条目 | `component` |
| `%ACTION%=…` | `action` |
| `%DATA%=%ROMSAF%` | `"game": "data"` |
| `%EXTRA_key%=%ROM%`（文件路径） | `"game": "extra-path:key"` |
| `%EXTRA_key%=%ROMSAF%`（content 链接） | `"game": "extra-uri:key"` |
| 其他任何 `%EXTRA_key%=value` | `extras` 里的一项 |

<details>
<summary>在电脑上用 adb 列出应用的 Activity</summary>

```sh
adb shell cmd package resolve-activity --brief -a android.intent.action.VIEW <package>
adb shell dumpsys package <package> | grep -i activity
```

</details>

## 一个平台配多个模拟器

在 `players` 里多加几项。第一个是默认，任何游戏都可以在游戏菜单里改用别的（<kbd>Y</kbd> › **编辑游戏** › **游玩** › **模拟器**）。比如想在 GBA 上除了 RetroArch 再提供独立版 mGBA，就把它加成第二个模拟器。

## 分享你的成果

如果你让某个模拟器跑起来了，欢迎分享：提一个[新模拟器请求](https://github.com/ZahakJ/tandem/issues/new?template=new_emulator.yml)附上你的条目，或者提一个把它加进内置文件的 pull request。
