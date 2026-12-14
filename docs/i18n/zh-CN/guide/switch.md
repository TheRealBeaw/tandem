# Switch 游戏：Eden Duo 和 Peanuts Native

Tandem 认识四个能玩 Switch 游戏的应用：**Eden Duo**（在第二块屏幕上加了游戏伴侣画面的 Eden）、普通的 **Eden**、**Peanuts Native**（它能把你拥有的游戏重新构建成不需要模拟器就能运行的版本），以及同一家族的原生应用 **Asterwake**。这一页讲 Tandem 怎么在它们之间选择、怎么原生构建游戏，以及怎么让一款游戏在 Eden Duo 和 Peanuts Native 之间共用一份存档。

> [!TIP]
> 这里的一切都是可选的。只装了 Eden 的话，Switch 游戏就直接在 Eden 里启动。

## Switch 游戏用哪个应用运行

Tandem 会自己为每款游戏挑选应用；你也可以按游戏单独指定。

| 应用 | Tandem 什么时候用它 |
| --- | --- |
| [Eden Duo](https://github.com/igawa6/eden-duo) | Switch 的首选模拟器：只要装了它，所有 Switch 游戏默认都用它 |
| Eden | 没装 Eden Duo 时，或者你为某款游戏指定了它 |
| [Peanuts Native](https://github.com/igawa6/peanuts-native/releases) | 默认只用于它已经构建好的游戏（[见下文](#peanuts-native)）；你也可以为任何 Switch 游戏指定它 |
| Peanuts Native+ | Peanuts Native 的另一个版本，游戏配置更多，以独立的包名和正式版并存安装。Tandem 把它和正式版一视同仁 |
| [Asterwake](https://github.com/Link-248/asterwake/releases) | 你为某款游戏指定了它，或者没有别的应用能玩这款游戏时（[见下文](#asterwake)） |

对于单款游戏，Tandem 是这样决定的：

1. **你为它指定的模拟器优先**（<kbd>Y</kbd> › **编辑游戏** › **游玩** › **模拟器**；见[选择模拟器](library.md#choosing-an-emulator)）。每款 Switch 游戏的列表里都有 Peanuts Native 和 Peanuts Native+；如果 Tandem 不知道 Peanuts 已经为某款游戏做好准备，那一行会显示**需先在 Peanuts 里点“Prepare”**，选它会打开 Peanuts，Tandem 知道游戏的 Title ID 时还会一并带过去。Asterwake 也在列表里，那一行显示**以原生方式启动，未准备好则打开应用准备**。
2. 否则，**Peanuts Native 已经构建好的游戏就在那里运行**。如果两个 Peanuts 应用都构建了，就在官方的 Peanuts Native 里运行，也就是一直保持更新的那个；只有 Peanuts Native+ 构建过的游戏就在 Peanuts Native+ 里运行。
3. 否则用平台的模拟器（先 Eden Duo，再 Eden；在**设置 › 游戏库与图片 › 平台和模拟器**里可以改平台的模拟器）。Peanuts 没构建过的游戏，除非你指定，否则永远不会交给它。

**Switch 2 游戏**（Title ID 以 `04` 开头，来自 Peanuts 的游戏库、Peanuts 包，或者文件名里的 `[04…]`）如果放在 `switch` 文件夹里，就只能在 Peanuts Native+ 或 Asterwake 里运行。装了 Peanuts Native+ 时默认用它，否则用 Asterwake；模拟器列表里也会注明。

**`switch2` 文件夹** 是一个独立的平台，和 Switch 分开。它的游戏在 [Banana Native](https://git.eden-emu.dev/moceure/BananaNative/releases) 里运行：已经准备好的游戏会直接打开，还没准备的则打开它自己的准备界面。装了 Asterwake 和 Peanuts Native+ 的话，它们也会列在旁边；Peanuts Native+ 是它已构建好的游戏的默认选项。这个文件夹只认 `.nup` 包和解包后的转储（`switch2/Some Game/base/exefs/main`），不认 `.nsp` 或 `.xci`。

**更新和追加内容不算游戏**。Switch 游戏的更新和 DLC 是单独的转储文件，通常放在游戏的文件夹里。Tandem 会把它们排除：文件名里带更新或 DLC 标记（`[UPD]`、`[UPD1.41]`、`[DLC …]`）的文件、Title ID 不属于本体游戏的文件（更新以 `800` 结尾，追加内容以 `1xxx` 结尾），以及以更新或 DLC 命名的文件夹（`updates/`、`dlcs/`）。文件名两样都没写的就算游戏。游戏文件夹里只剩一款游戏时不会显示成文件夹，而是直接列出这款游戏；有好几款游戏的文件夹仍然是文件夹。只装着更新或 DLC 的文件夹什么都不显示，因为里面没有能玩的游戏。

**解包的游戏**。以一整个文件夹的文件、而不是单个 `.nsp` 或 `.xci` 保存的游戏（`switch/Some Game/base/exefs/main`，`base/` 旁边是 `updates/`）会显示为一款游戏，以文件夹命名。里面的东西都不会显示为游戏或文件夹。这种游戏只能用 Peanuts Native 和 Asterwake 玩，默认在构建过它的那个 Peanuts 应用里运行。

**只以 Peanuts 包形式保存的游戏**。Peanuts Native 以自己的 `.nup` 包保存、旁边没有转储文件的游戏（`switch/Some Game/Some Game.nup`，旁边是它的 `<title ID>-work/` 构建文件夹）会显示为一款游戏，以包命名。它的构建文件夹永远不会显示为游戏。如果游戏库里也有转储文件，就只显示转储文件。这类游戏只能在 Peanuts 里按 Title ID 运行，或者在 Asterwake 里按包的路径运行；Switch 2 游戏（Title ID 以 `04` 开头）在 Peanuts Native+ 里运行。

指定模拟器后想回到自动选择，就在**模拟器**上按 <kbd>A</kbd>，选标着**默认**的那个，也就是这款游戏的默认模拟器（构建好的游戏是 Peanuts Native，否则是平台的首选模拟器）。

<details>
<summary>包名</summary>

| 应用 | 包名 |
| --- | --- |
| Eden Duo | `io.github.zahakj.edenduo` 或 `dev.igawa6.edenduo`（两个都装了时用前者） |
| Eden | `dev.eden.eden_emulator` |
| Peanuts Native | `dev.nxnative.android.peanuts` |
| Peanuts Native+ | `dev.nxnative.android.peanuts.plus` |
| Banana Native | `dev.bananative.android` |
| Asterwake | `dev.asterwake.android` |

</details>

## Eden Duo 的游戏画面

有些 Switch 游戏会在下屏获得属于自己的第二块屏幕。

用 Eden Duo 时，游戏照常在上屏打开，Tandem 在下面。如果 Eden Duo 有对应这款游戏这个版本的伴侣画面，下屏上会出现**游戏画面**按钮，把游戏自己的第二块屏幕（地图、道具栏）放到那里。右上角的**隐藏**会把屏幕还给 Tandem。

第一次用时，Tandem 会通过 Shizuku 给自己授予 Eden Duo 的控制权限。见[游戏时](ayn-thor.md#while-you-play)。

## Peanuts Native

Peanuts Native 会用你自己的游戏副本，在掌机上把 Switch 游戏构建一次（在 Thor 上要 5 到 40 分钟），之后就能原生运行。先在它自己的应用里设置好；Tandem 只是向它打听构建好了哪些游戏。

> [!IMPORTANT]
> **它需要 [Shizuku](resume.md)**。Tandem 通过 Peanuts 的控制命令读取它的游戏库、启动构建，而这个命令只有 shell 能用。没有 Shizuku 时，Tandem 对 Peanuts 一无所知，所有 Switch 游戏都像以前一样在 Eden Duo 或 Eden 里运行。

| 你看到的 | 在哪里 | 意思 |
| --- | --- | --- |
| **⚡ 原生**徽章 | 下屏上和游戏一起显示，聚光灯的面板里也有 | Peanuts 已经构建好了：按 <kbd>A</kbd> 就原生运行 |
| **构建原生版本** | <kbd>Y</kbd> › **编辑游戏** › **游玩** | Peanuts 有这款游戏这个版本的配置，可以构建。按 <kbd>A</kbd> 会在能构建它的、功能最全的 Peanuts 应用里开始构建。Pip 会说“正在原生构建 …。这需要 5 到 40 分钟；这期间你可以继续玩” |
| **正在原生构建** · `Importing · 31 %` | 构建期间的 <kbd>Y</kbd> › **编辑游戏** › **游玩** | 构建进行到哪一步、完成了多少。按 <kbd>A</kbd> 会再问一次 Peanuts |
| “Peanuts Native 无法构建这个版本：……” | 点构建之后的一条消息 | Peanuts 拒绝了，并说明原因（通常是它没有这个游戏版本的配置） |

Peanuts 没有配置的游戏不会显示这一行。构建进度在 Peanuts 自己的应用里也能看到。

![选中一款 Peanuts Native 已构建的 Switch 游戏时的下屏：它的图片、标志和 ⚡ 原生徽章。](../../site/assets/screenshots/guide/peanuts-native-badge.webp "Peanuts Native 已构建的游戏")

**下屏**。如果 Peanuts Native 为某款游戏带了伴侣画面，它会自己画游戏的第二块屏幕，所以 Tandem 把下屏让给它（**交给模拟器**样式）。没有伴侣画面的构建游戏，下屏和其他游戏一样显示 Tandem 的游戏图片。<kbd>Y</kbd> › **编辑游戏** › **游玩** › **游戏时的下屏**可以按游戏修改。

<details>
<summary>Tandem 怎么跟上 Peanuts 的进度</summary>

Tandem 回到前台时（最多每 30 秒一次）会问 Peanuts 构建好了哪些游戏；你在**正在原生构建**上按 <kbd>A</kbd> 时会立刻问。

游戏和 Peanuts 游戏库的对应，靠的是它的文件、Peanuts 把它导入进去的文件夹（`switch/Some Game.nsp` 会变成 `switch/Some Game/Some Game.nup`）、解包游戏自己的文件夹，或者它的名字。

</details>

## Asterwake

[Asterwake](https://github.com/Link-248/asterwake) 能原生运行 Switch 2 游戏，以及越来越多的 Switch 游戏。它和 Peanuts Native 同属一个家族，读的也是同样的 `.nup` 包。先在 Asterwake 里把游戏设置好（**Add game**，然后 **Prepare**），并打开**所有文件访问权限**。Tandem 看不到 Asterwake 准备好了哪些游戏，所以只有在没有别的应用能玩某款游戏时，才会自己选 Asterwake；其他游戏请在它的模拟器列表里指定。

- **启动游戏。** Tandem 把游戏的路径交给 Asterwake：有 Peanuts 用转储做好的 `.nup`（`switch/Some Game/Some Game.nup`）就用它，否则用游戏自己的文件或文件夹。Asterwake 已经准备好的游戏会立刻启动；其他游戏会带着这款游戏打开 Asterwake，让你添加或准备，之后再从 Tandem 启动一次。
- **不需要 Shizuku**，也没有 **⚡ 原生**徽章：徽章来自 Peanuts 的游戏库。
- **下屏**。在 Thor 上，游戏运行时 Asterwake 会自己占用下屏（性能数据、游戏封面、伴侣画面或黑屏，在 Asterwake 的 **Settings › Display › Lower screen** 里选），所以 Tandem 把下屏让给它（**交给模拟器**）。在其他掌机上 Asterwake 不碰这块屏幕，Tandem 照常显示游戏图片。<kbd>Y</kbd> › **编辑游戏** › **游玩** › **游戏时的下屏**可以按游戏修改。
- **存档**留在 Asterwake 里，不会跟着游戏去 Eden Duo 或 Peanuts。

## Eden Duo 和 Peanuts Native 共用一份存档

在一个应用里玩，换到另一个应用里接着玩。

Peanuts Native 构建的游戏有自己的存档，和 Eden Duo 的分开。Tandem 会让两边保持同步：任何一边要启动一款另一边也有的游戏之前，它会把**较新**的存档复制过去，覆盖即将要玩的那一份。在 Eden Duo 里玩一小时，再从 Tandem 用 Peanuts 启动，就会从 Eden Duo 的存档接着玩；回到 Eden Duo，又会从原生版的存档接着玩。

两个 Peanuts 应用也各有各的存档。在其中一个里启动游戏前，会先把另一个里较新的存档复制过来，所以在 Peanuts Native 和 Peanuts Native+ 之间换来换去也不会丢进度。

复制时，Pip 会说**已从你的 Eden Duo 存档接着玩**或**已从你的原生存档接着玩**。两边存档一样新时，什么都不复制，也什么都不说。

### 需要什么

- **Eden Duo**（不是普通的 Eden）和构建了这款游戏的 Peanuts 应用，两个都要装。
- **Shizuku，而且掌机已 root**。没有 root 时，Pip 会说“没能把存档带过去：没有 root 权限。两边的存档都保持原样”。
- **从 Tandem 启动游戏**。从 Eden Duo 或 Peanuts 自己的菜单启动的游戏不会同步；下次从 Tandem 启动时会补上。

> [!NOTE]
> 还开着的游戏永远不会同步（内存里的存档才是真正的那份）：先关掉它，否则只会原样把它叫回来。

<details>
<summary>为什么需要 root</summary>

两份存档都在其他应用的私有文件夹里，而且存档必须保留原来的所有者和 SELinux 标签，否则游戏会说存档损坏，所以复制要通过 Shizuku 以 root（`su`）身份进行。

</details>

### 备份

覆盖存档之前，Tandem 会把它完整复制一份，每款游戏、每个应用保留最新的 20 份备份。Tandem 从不自动恢复备份：想回退的话，在两个应用都没运行时，用 root 文件管理器把备份里的文件复制回存档的位置。

<details>
<summary>备份在哪里</summary>

```text
ROMs/tandem/save-sync/backups/<title ID>/eden/<date-time>/       an Eden Duo save that was replaced
ROMs/tandem/save-sync/backups/<title ID>/peanuts/<date-time>/    a Peanuts save that was replaced
```

`<title ID>` 是游戏的 16 位 Switch Title ID，`<date-time>` 形如 `20261116-213005`。超出最新 20 份的旧备份会被删除。

</details>

### Animal Crossing: New Horizons

Animal Crossing 把岛主的账号存在存档里，而 Eden Duo 和 Peanuts Native 用的是不同的账号，所以直接复制的话，游戏会说这位居民“没有关联任何用户账号”。Tandem 在复制时会顺手把账号换成另一个应用的。

<details>
<summary>账号是怎么换的</summary>

Tandem 会解密存档、替换账号、修正存档的校验和，再重新加密。它只对 3.0.x 版本、校验和正确、而且账号恰好只出现一次的存档这么做；否则什么都不复制，两边的存档保持原样，Pip 会告诉你原因。

</details>

### 出问题时

复制失败也绝不会弄坏你的存档。

写入任何东西之前，存档的每一部分都会先准备好，所以一旦被拒绝，什么都不会改变。被替换的存档会先复制到[备份](#backups)里，新存档则整个换进去：存档要么是旧的，要么是新的，绝不会一半旧一半新。如果复制失败，Pip 会说“没能把存档带过去：……”并附上原因，两边的存档都保持原样。
