# 快速上手

安装 Tandem，告诉它游戏在哪，再在第一次启动时过两个权限页面。几分钟就搞定。

## 你需要准备什么

四样东西，只有前三样是必需的。

- 一台运行 **Android 11 或更新版本** 的 Android 掌机。Tandem 是围绕 AYN Thor 这类双屏设备设计的，单屏设备也能用。
- 你的游戏，放在设备或 SD 卡上的任意文件夹里（见 [下文](#put-your-games-in-place)）。
- 你想用的模拟器，装好并且打开过一次。Tandem 开箱就认识的模拟器列在 [平台与模拟器](platforms.md#what-comes-built-in) 里。
- 可选：[Shizuku](https://shizuku.rikka.app/)，想让游戏从你离开的地方 [继续](resume.md) 的话就需要它。

> [!NOTE]
> Tandem 不附带游戏、BIOS 文件或模拟器，也从不下载它们。

## 安装应用

- **GitHub Releases。** 在掌机上从 [发布页面](https://github.com/ZahakJ/tandem/releases/latest) 下载最新的 `tandem-<version>.apk`，然后打开它。Android 会问一次是否允许你的浏览器或文件管理器安装应用；允许即可。
- **Obtainium。** [Obtainium](https://obtainium.imranr.dev/) 能直接从 GitHub 安装应用，并帮你保持更新。点 **Add app**，粘贴 `https://github.com/ZahakJ/tandem`，再点 **Add**。之后有新版本发布时它会通知你。

每个正式版 APK 都用同一把密钥签名，所以更新会直接覆盖安装旧版本，数据也都保留。

### 软件更新

从 GitHub Releases 安装的 Tandem 会自动保持最新，而且 **你点头之前什么都不会安装**。

Tandem 开着时，每天会向 GitHub 询问一次最新版本的版本号（除此之外什么都不发送）。有新版本时：

- 会提醒你一次（**Tandem 0.6.1 已发布 · 打开 Start 面板即可更新**），绝不会盖在游戏上；
- Start 面板里会安安静静地多出一行 **Tandem 0.6.1 已发布**，一直等到你更新。

![Start 面板里的“Tandem 0.6.1 已发布”一行，按 A 更新。](../../site/assets/screenshots/guide/update-start-row.webp "Start 面板里的新版本")

更新步骤：

1. 在那一行上按 <kbd>A</kbd>，看看新版本有什么：从你的版本升到哪个版本、下载有多大、哪天发布的，以及更新说明。如果这次发布带了图片，它们会显示在说明旁边：<kbd>L1</kbd> 和 <kbd>R1</kbd>（或者滑动）逐张浏览。<kbd>▲</kbd> <kbd>▼</kbd> 滚动说明。
2. 选择 **更新**（或 **以后再说**）。
3. Tandem 会下载 APK、校验，然后安装。[Shizuku](resume.md) 在运行的话会直接安装；否则 Android 会先问一次是否允许 Tandem 安装应用，再请你确认。

Tandem 会以新版本重新启动，你的数据原封不动。

![更新弹窗：Tandem 0.6.1 已发布、它的更新说明，以及“更新”和“以后再说”按钮。](../../site/assets/screenshots/guide/update-popup.webp "新版本，随时可以安装")

**手动检查。** 在 **设置 › 游玩与系统 › 更新** 里，在 **更新** 上按 <kbd>A</kbd>，会立刻去问 GitHub，并显示当前状态：*已是最新*、*0.6.1 可更新*（按 <kbd>A</kbd> 打开说明和“更新”按钮）、下载进度，或者出了什么问题。

![设置 › 游玩与系统 › 更新：玩家手册、更新（0.13.1 · 已是最新，选中，旁边写着它的作用）、0.13 版新内容、显示新内容、自动检查和发送错误报告。](../../site/assets/screenshots/guide/about-updates.webp "设置里的更新")

<details>
<summary>下载的文件是怎么校验的，以及怎么关掉自动检查</summary>

安装之前，Tandem 会用发布附带的 `SHA256SUMS` 和 Tandem 自己的签名密钥校验 APK，确保装上的只会是官方发布的版本。

把 **设置 › 游玩与系统 › 更新 › 自动检查** 关掉，Tandem 就再也不会自己去问 GitHub：没有提醒，Start 面板里也没有那一行，只有你在 **更新** 上按 <kbd>A</kbd>、再选 **更新** 时才会更新。隐私模式下也会跳过自动检查。

你也可以手动更新：从 [发布页面](https://github.com/ZahakJ/tandem/releases/latest) 下载新的 `tandem-<version>.apk` 并打开，或者交给 [Obtainium](https://obtainium.imranr.dev/)。不含更新器的构建版本则完全没有这个功能。

</details>

### 更新后的新内容

第一次打开新版本（0.12、0.13、0.14…）时，Pip 会给你看看这次带来了什么：上屏放几页幻灯片，每页都在示例平台上实时演示新功能，再配上一两句介绍。下屏列出所有幻灯片，当前这页会高亮。

- <kbd>◀</kbd> <kbd>▶</kbd>、<kbd>L1</kbd> <kbd>R1</kbd> 或滑动来回翻页（阿拉伯语下，<kbd>◀</kbd> 是下一页）；<kbd>A</kbd> 是 **下一页**，最后一页上则是 **开玩吧！**；<kbd>B</kbd> 关闭。点一下下屏上的小圆点或名称，直接跳到那一页。
- 每个版本只显示一次。修 bug 的小更新（0.9.1、0.9.2）不显示新内容；如果你跳过了几个版本，只会看到你现在这个版本的。全新安装会跳过它（欢迎向导就是你的导览）。
- **设置 › 游玩与系统 › 更新 › …版新内容**（你当前的版本）随时可以再看一遍，旁边的 **显示新内容** 可以关掉自动弹出。
- 开启 **减弱动态效果** 时，幻灯片会以淡入淡出切换，图片也保持静止。

## 把游戏放好

你的游戏可以待在原地不动。设置时告诉 Tandem 文件夹在哪就行，文件夹叫什么、里面怎么摆都可以。

常见的摆法是每个平台一个文件夹，文件夹名也不挑（`n3ds`、`3DS`、`Nintendo 3DS` 和 `3DS ROMs` 都行）：

```text
Games/
├─ 3DS/           Nintendo 3DS
├─ nds/           Nintendo DS
├─ Switch/        Nintendo Switch
├─ GBA/           Game Boy Advance
└─ PlayStation 2/
```

其他摆法也行：

- **单独一个平台的文件夹**（`Games/3DS`）。
- **所有游戏混在一个文件夹里。** 只有一个平台能玩的文件（`.3ds`、`.nsp`、`.gba`、`.sfc`…）放在哪都能找到。光盘镜像和压缩包（`.iso`、`.chd`、`.zip`…）则需要放在以平台命名的文件夹里。
- 平台文件夹里的 **子文件夹**（比如 `3DS/RPG/`）在 Tandem 里会显示为文件夹，最多三层。

每个平台能用的文件夹名称和文件类型，完整列表在 [平台与模拟器](platforms.md#what-comes-built-in) 里。

> [!TIP]
> 游戏分散在好几个地方，或者在 SD 卡上？在 **设置 › 游戏库与图片 › 游戏文件夹** 里把每个文件夹都加进去。里面的游戏会归入相同的平台。详见 [你自己的游戏文件夹](library.md#your-own-games-folder)。

<details>
<summary>ROMs 文件夹，以及哪些东西绝不会被当成游戏</summary>

内部存储根目录下的 `ROMs`（`/storage/emulated/0/ROMs`）是 Tandem 自己的文件夹，它的数据就放在这里。Tandem 也总会在这里找游戏，但只认每个平台一个文件夹的摆法（`ROMs/3ds`、`ROMs/switch`…；直接散放在 `ROMs` 里的文件不算游戏）。如果你已经在用 ES-DE 或 Cocoon，游戏多半已经在这里了。

放更新、DLC、补丁或 mod 的文件夹，绝不会被当成游戏。

</details>

图片是可选的。如果你以前用别的前端刮削过图片，它们多半在 `ROMs/downloaded_media/` 里，Tandem 会直接拿来用；从 Cocoon 过来的话，第一次扫描还会把它的 gamelist 指向的图片一起搬过来。[你的游戏库](library.md#artwork) 说明了它会读取哪些文件夹，下面的 [获取图片](#get-artwork) 则负责补齐剩下的。

## 第一次启动

Pip 会带你走两步。两步都只需要做一次，Tandem 会记住。

1. **读取你的游戏。** 按 <kbd>A</kbd> 打开 Android 的 **所有文件访问权限** 页面，给 Tandem 打开开关，再按 <kbd>B</kbd> 回来。这样 Tandem 就能快速读取你的游戏和它们的图片。
2. **选择你的游戏文件夹。** 按 <kbd>A</kbd>，Android 的文件夹选择器就会打开（有 `ROMs` 的话会停在那里）。进到你放游戏的文件夹，点 **使用此文件夹**，再点 **允许**。有些模拟器（比如 Eden、Cemu 和 melonDS）只能打开用这种方式共享给它们的游戏，而不认文件路径。

如果 Shizuku 已经安装并在运行，还会多出可选的第三步：**继续游戏**。按 <kbd>A</kbd>，在 Shizuku 的提示里允许 Tandem。也可以以后再做；详见 [继续游戏与 Shizuku](resume.md)。

然后 Tandem 会扫描你的文件夹。第一次扫描时，它还会去找 ES-DE 的 gamelist 和 Cocoon 备份，把找到的东西都搬过来：标题、简介、类型、收藏、游玩时长和图片路径。Pip 会告诉你更新了多少款游戏。详情请看 [导入](importing.md)。

### 欢迎向导

第一次扫描之后，Pip 会带你做几个选择。每一步都能跳过：<kbd>A</kbd> 选择，<kbd>B</kbd> 回到上一步（第一步上则是 **全部跳过**）。它只出现一次，里面的所有东西之后都能在设置里找到。

1. **你想用哪种语言？** English、العربية、日本語、简体中文、Français、Español 或 Português (Brasil)，每张卡片都用自己的文字跟你打招呼。一开始选中的是 English。选好后两块屏幕会同时切换，接下来的欢迎向导就用这种语言；之后可以在 **设置 › 外观与风格 › 语言** 里更改（那里还多一个“跟随系统”）。
2. **哪个主页最合你心意？** 四种起步风格，实时画出来给你看：
   - **温馨陈列架**：一排排最近玩的游戏、平台和合集。
   - **轨道**：平台排在一圈圆形图标组成的轨道上。
   - **图标网格风**：像 3DS 那样密密排列的图标网格（发现 Cocoon 文件时排第一个）。
   - **极简**：紧凑的列表，没有音乐。

   **设置 › 主页与布局** 随时都有全部八种布局，**Start › 布局** 还能直接在你自己的主页上实时试穿。
3. **我找到了你的 Cocoon 家当**（只在设备上有 Cocoon 文件时出现）：**把我的 Cocoon 配置搬过来** 会从最新的备份复制你的 Cocoon 主页、程序坞和主题，或者选 **换上** 它的主题包。
4. **图片与资料**：各个图片来源，不需要账号的排在前面。**获取 LaunchBox（105 MB，建议 Wi-Fi）** 会下载 LaunchBox 的索引，不用账号就能拿到图片；在某个来源上按 <kbd>A</kbd> 会告诉你怎么配置它。跳过也没关系：见 [获取图片](#get-artwork)。
5. **从你离开的地方接着玩**：在 Shizuku 里授权 Tandem，就能 [继续游戏](resume.md)；或者选 **暂时跳过**。
6. **把 Tandem 设为主屏幕？** 设好后，按 <kbd>Home</kbd> 总会回到 Tandem。Android 会请你确认。
7. **一切就绪，开玩吧！** 最值得记住的四个按键：<kbd>Y</kbd> 选项，<kbd>X</kbd> 搜索（在主页上是交换屏幕），<kbd>Start</kbd> 打开 Start 面板（长按是快速设置），<kbd>Select</kbd> 随机来一款（长按是游戏切换器）。

![欢迎向导的主页一步：“哪个主页最合你心意？”，四种主页并排画出来。](../../site/assets/screenshots/guide/welcome-home.webp "欢迎向导：挑一个主页")
![欢迎向导的“图片与资料”一步：六个来源图块，LaunchBox 和 libretro 无需账号就已就绪，其他的需要密钥或已关闭，还有“下一步”。](../../site/assets/screenshots/guide/welcome-art.webp "欢迎向导：图片来源")

## 获取图片

大部分封面、标志和简介，不用账号就能拿到。

> [!TIP]
> **无需账号的图片：**
>
> 1. **设置 › 游戏库与图片 › 配置来源 › LaunchBox › 下载**（一次性下载 LaunchBox 的索引，大约 105 MB）。
> 2. **设置 › 游戏库与图片 › 刮削游戏库 › 开始刮削**。
>
> 这是最接近 Cocoon 那种零配置刮削的方式：不用账号，不用密钥，游戏在掌机本地查找。

这样大多数平台就有了封面、标志、主视觉图、截图和简介。想要更多的话，可以自己申请 SteamGridDB（PC 和 Switch 游戏效果最好）、IGDB 和 ScreenScraper 的免费密钥，这些都是可选的。有 iiSU 账号的话，还可以加上 iiDB（**游戏试听片段** 的声音也来自它）。[图片与刮削](scraping.md) 里有每一步的说明、一个完整示例，以及刮削什么都没找到时该怎么办。

<details>
<summary>为什么 Tandem 不能内置密钥</summary>

每个服务发给个人的密钥，条款都不允许公开发布；而开源应用里内置的任何东西，谁都能读出来。

</details>

## 四处看看

快速认识一下两块屏幕和最常用的按键。

上屏是你的游戏库。主页长什么样，取决于你选的布局（见 [主页布局](themes.md#home-layouts)）；陈列架主页最多有三排：

- **继续游玩**，你最近玩过的游戏（还在运行的游戏排第一）。
- **平台**，每个有游戏的平台各占一张卡片。
- **合集**：先是 [本周推荐](library.md#this-week)，然后是在玩、待玩、已通关、收藏、最常玩、最近添加、从没玩过和类型。合集里有东西之后才会出现。

![上屏：Tandem 的主页，以图标网格排列各个平台，Nintendo 3DS 被选中，顶部正中是系统栏的圆形按钮，底部是一排应用组成的程序坞。](../../site/assets/screenshots/home-top.webp "上屏：主页，这里用的是图标网格布局")
![同一时刻的下屏：一个大大的 Nintendo 3DS 图标，附带游戏数量和游玩时长。](../../site/assets/screenshots/home-bottom-system.webp "下屏：选中项的资料")

下屏显示选中项的资料。基本操作：

| 按键 | 作用 |
| --- | --- |
| 十字键或左摇杆 | 移动选中框 |
| <kbd>A</kbd> | 打开，或开始玩选中的游戏 |
| <kbd>B</kbd> | 返回 |
| <kbd>Y</kbd> | 选中游戏的菜单 |
| <kbd>X</kbd> | 搜索 |
| <kbd>Start</kbd> | Start 面板，设置就在里面 |

[按键一览](controls.md) 列出了所有按键。

大多数界面顶部都有一条 **顶栏**：当前位置、刮削时的 **✦ 正在刮削** 小标签、游戏在运行时的 **● 2 个运行中**（[游戏切换器](controls.md#the-game-switcher)）、平台里的视图小标签（打开后还有 **★ 统计** 和 **◐ 快捷**）、电量和时钟。按 <kbd>▲</kbd> 上到顶栏，按 <kbd>▼</kbd> 回到页面。（图标网格没有顶栏：整个屏幕都留给了图标。） 在主页上，顶栏（图标网格上是标题条）的正中是 **系统栏**：广场、统计、奖杯、日记、相册和接下来玩的圆形按钮，选中的那个会在另一块屏幕上显示预览（见 [顶栏](controls.md#the-top-bar)）。

![The Legend of Zelda: The Wind Waker HD 上的 Y 菜单：开玩、收藏、状态、加入“接下来玩”、笔记、编辑游戏和显示选项。](../../site/assets/screenshots/guide/game-menu.webp "在游戏上按 Y")

想玩的话，选中一款游戏按 <kbd>A</kbd>。Tandem 会用该平台的模拟器启动它。回到 Tandem 时（按 <kbd>Home</kbd>，或者退出模拟器），游戏库会停在你离开时的位置。

## 接下来

- 用的是 AYN Thor？[在 AYN Thor 上设置](ayn-thor.md) 有这台设备专属的小技巧。
- 每项设置的作用和默认值：[设置大全](settings.md)。
- 给游戏配图片：[图片与刮削](scraping.md)。
- 添加平台或换个模拟器：[平台与模拟器](platforms.md)。
- 在 Eden Duo 和 Peanuts Native 里玩 Switch 游戏，共用一份存档：[Switch 游戏](switch.md)。
- 让游戏从你离开的地方继续：[继续游戏与 Shizuku](resume.md)。
- 捏一个形象，在偶遇中认识其他 Tandem：[偶遇和广场](plaza.md)。
- 有东西不对劲：[常见问题与故障排除](faq.md)。
