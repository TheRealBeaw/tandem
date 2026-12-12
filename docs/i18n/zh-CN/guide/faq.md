# 常见问题与故障排除

常见问题的解答，以及出问题时该检查什么。如果这里没有你遇到的问题，可以在 [Discussions](https://github.com/ZahakJ/tandem/discussions) 里提问，或者提交一个 [issue](https://github.com/ZahakJ/tandem/issues/new/choose)，Pip 会去看看的。

## 问题

### Tandem 自带游戏、BIOS 文件或模拟器吗？

不带。Tandem 只是展示你已经有的游戏，并用你自己安装的模拟器启动它们。它从不下载游戏或系统文件；它只会在你刮削时获取图片和资料，以及在你登录后获取 RetroAchievements 进度。

### 哪些设备能用？

任何 Android 11 或更新版本的设备都行。Tandem 是围绕 AYN Thor 的双屏设计的，任何带第二块屏幕的设备它都会用上。只有一块屏幕时，一切照常，只是没有资料面板。

### 免费吗？以后还会免费吗？

免费。Tandem 是自由软件，采用 GNU GPL 第 3 版或更新版本授权。没有广告，没有付费版，也不需要账号；许可证还保证别人发布的任何版本也必须保持开源。

### 游戏能放在 SD 卡上，或者我自己的文件夹里吗？

能。游戏不一定要放在 `ROMs` 里：本机或 SD 卡上的任意文件夹都行，想加几个就加几个，入口在**设置 › 游戏库与图片 › 游戏文件夹 › 选择你的游戏文件夹…**。见[你自己的游戏文件夹](library.md#your-own-games-folder)。

### 能把它设为主屏幕吗？

能。**设置 › 游玩与系统 › 把 Tandem 设为主屏幕**会请 Android 把 Tandem 设为主屏幕应用。之后按 <kbd>Home</kbd> 键就会回到 Tandem（如果还有游戏在运行，会回到“继续游戏”卡片），你的 Android 应用都在应用抽屉和程序坞里。见[按键一览](controls.md#the-home-button)。

### 还能继续用 ES-DE 或 Cocoon 吗？

能。Tandem 不会改动它们的文件，读取的也是同样的文件夹和图片。你可以随意来回切换。想把它们的数据搬过来，见[导入](importing.md)。

### Tandem 支持 Android 应用和 PC 游戏吗？

支持。装好的 Android 游戏会单独作为一个平台出现，其他应用都在应用抽屉里，你还可以把应用固定到程序坞。PS Vita（Vita3K）和 Windows 游戏（GameNative、DroidDeck、Winlator）和其他平台一样都在 [`platforms.json`](platforms.md) 里；PC 游戏是一个个小小的快捷方式文件，见 [Windows 和 Steam 游戏](library.md#windows-and-steam-games)；不过在 DroidDeck 或 GameNative 里安装的游戏会自己出现（[在 DroidDeck 和 GameNative 里安装的游戏](library.md#games-installed-in-droiddeck-and-gamenative)）。想玩从自己 PC 串流过来的游戏，见[从家里的 PC 串流](streaming.md)。

### 首次启动时我跳过了图片来源。之后怎么设置、怎么拿到图片？

跳过不会丢任何东西；欢迎流程里的一切都能在设置里找到。不需要账号的路线是第 1、2、8 步；其余都是可选的。

1. **设置 › 游戏库与图片 › 配置来源**（<kbd>Start</kbd> › **设置**）。弹出的**图片与资料来源设置**窗口会按询问顺序列出各个来源，以及每个来源的状态。
2. **LaunchBox（无需账号）**：在 **LaunchBox** 上按 <kbd>A</kbd>，然后依次点**下载（105 MB）**、**下载**。等到出现“LaunchBox 已就绪”。不需要账号的路线只要下载这一次就够了；libretro 缩略图也一直是就绪的。
3. **SteamGridDB（可选，免费密钥，PC 和 Switch 游戏最合适）**：在 **SteamGridDB** 上按 <kbd>A</kbd>，然后点**获取密钥**：浏览器会打开它的 API 页面。复制密钥，回来点**使用复制的密钥**。
4. **ScreenScraper（可选）**：需要你自己的**开发者 ID 和密码**（在 screenscraper.fr 的论坛上申请 API 权限），在它的卡片上填写；**你的用户名**和**你的密码**是可选的，填了就能用你自己那份更大的每日配额。
5. **IGDB（可选）**：一个免费 Twitch 应用的 **Client ID** 和 **Client Secret**（dev.twitch.tv/console/apps）。**HowLongToBeat** 不需要密钥，但在它的卡片上点**开启**之前是关闭的。
6. **iiDB（可选）**：需要 iiSU 账号。在 **iiDB** 上按 <kbd>A</kbd>，点**获取密钥**，登录 iiSU，把个人资料里的 iiDB 密钥复制到 **API 密钥**。**设置 › 声音与音乐 › 游戏试听片段** 的声音也来自它。
7. 每个密钥一保存就会立刻测试（点**测试**可以再测一次）：✓ 表示可用，✗ 会告诉你原因。
8. 获取图片：**设置 › 游戏库与图片 › 刮削游戏库 › 开始刮削**会刮削全部游戏；也可以在平台上按 <kbd>Y</kbd> › **刮削这些游戏**，或者在单款游戏上按 <kbd>Y</kbd> › **编辑游戏** › **找图片**。

[图片与刮削](scraping.md)里有完整示例和所有选项。如果刮削什么都没找到，见下面的[刮削拿不到图片](#a-scrape-gets-no-art)。

### 为什么 Tandem 不自带 ScreenScraper、SteamGridDB、IGDB 或 iiDB 的密钥？

这些服务把密钥发给个人或项目，条款不允许公开；而开源应用里内置的任何东西，谁都能读出来。共用一个密钥还意味着所有用户分一份配额，而且迟早会被吊销。所以每个人都用自己的密钥。LaunchBox 和 libretro 缩略图不需要密钥，两者加起来就能覆盖大部分平台。

### 我是从 Cocoon 过来的。图片会丢吗？

不会。Tandem 读的是同一套 `ROMs/downloaded_media` 图片，第一次扫描时还会把你最新的 Cocoon 备份里 gamelist 指向的东西带过来：标题、简介、收藏、游玩时长和图片。**设置 › 游玩与系统 › 我的数据 › 导入我的 Cocoon 配置**还会带上你的主页网格、文件夹和主题。见[导入](importing.md)。Cocoon 没有图片的那些游戏，用 LaunchBox（见上文）最接近 Cocoon 那种免设置的刮削。

### 某个设置在哪儿？

在设置里按 <kbd>X</kbd>，可以按名称或功能搜索所有设置项。[设置大全](settings.md)按页面列出了全部设置及其默认值。

### 我需要 Shizuku 吗？

不需要。没有它，Tandem 作为前端一样功能完整；只是每次游戏都从头开始。Shizuku 能加上继续游戏、关闭游戏、在下屏截图、Deck、性能配置、Peanuts Native 等功能：完整列表见 [Shizuku 的用途](resume.md#what-shizuku-is-used-for)。

### 怎么更新 Tandem，或者关掉更新提醒？

从 GitHub Releases 安装的 Tandem 每天检查一次，有新版本时会告诉你：弹出一次提示，并在 Start 面板里显示一行“**Tandem 0.6.1 已发布**”。在上面按 <kbd>A</kbd>，再点**更新**；在那之前什么都不会安装。在**设置 › 游玩与系统 › 更新 › 更新**上按 <kbd>A</kbd> 会立刻检查。

想停掉每日检查、那条提示和 Start 面板里那一行，就关掉**设置 › 游玩与系统 › 更新 › 自动检查**。之后想更新时手动来：在**更新**上按 <kbd>A</kbd>，再点**更新**；或者从[发布页面](https://github.com/ZahakJ/tandem/releases/latest)下载 APK。见[软件更新](getting-started.md#software-updates)。

### Switch 游戏用哪个应用运行？

Eden Duo（或 Eden），除非 Peanuts Native 已经构建了它：那样就会原生运行，并带有 **⚡ 原生**徽章。同时装了 Eden Duo 和 Peanuts Native 时，较新的存档会跟着游戏走。见 [Switch 游戏](switch.md)。

### Tandem 停在主页上时耗电吗？

很少。你在用的时候，一切都照常动起来。你最后一次按键、推摇杆或触摸十秒后，漂移的图片、光效和 Pip 都会安静下来；半分钟后 Tandem 进入静止状态：所有动画停在原地，视频和动态图标暂停，只有时钟每分钟变一次。这样静下来后，Tandem 在 AYN Thor 上只占大约 1% 的 CPU。下一次按键会让一切马上恢复。被游戏盖住、熄屏或者屏保运行时，Tandem 什么都不画，音乐也会停。广场上的人群会再溜达三分钟，然后也歇下来。

### Tandem 和 AYN 有关系吗？

没有。Tandem 是一个独立的社区项目。它和 AYN 以及任何模拟器项目都没有关联，产品名称归各自的所有者。

## 故障排除

### Tandem 一直停在初始设置画面

两个初始设置步骤都必须完成：

- 必须在 Android 设置里为 Tandem 打开**所有文件访问权限**（大多数设备上在**设置 › 应用 › 特殊应用权限 › 所有文件访问权限**）。
- 必须在文件夹选择器里选好**一个游戏文件夹**，并点**使用此文件夹**：选你放游戏的文件夹，或者 `ROMs`。不能选 `ROMs` 里面的文件夹，因为 `ROMs` 本来就一直会被读取；直接选 `ROMs` 本身。

### 少了某个平台或游戏

按顺序检查下面这些；前几条就能解决大多数情况。

- **文件夹加进来了吗？** **设置 › 游戏库与图片 › 游戏文件夹**列出了 Tandem 读取的所有文件夹；想再加一个，就用**选择你的游戏文件夹…**。
- **检查文件夹名**：它必须是平台名，比如 `n3ds`、`3DS` 或 `Nintendo 3DS`。Tandem 认识的名字见[平台与模拟器](platforms.md#what-comes-built-in)。只有一个平台能玩的文件（`.3ds`、`.nsp`、`.gba`…）放在哪个文件夹都能找到，但光盘镜像和压缩包（`.iso`、`.chd`、`.zip`…）必须放在以平台命名的文件夹里。
- 对照该平台支持的列表，**检查文件扩展名**。
- **游戏被隐藏了吗？** 打开**设置 › 游玩与系统 › 隐私与隐藏 › 显示隐藏的游戏**，或者去 <kbd>Start</kbd> › **已隐藏**里找。
- **游戏在 SD 卡上？** 在**设置 › 游戏库与图片 › 游戏文件夹**里加上卡上的游戏文件夹。见[你自己的游戏文件夹](library.md#your-own-games-folder)。
- **是在 Tandem 打开时放进文件的吗？** Tandem 在屏幕上时，几秒内它们就会自己出现（**监视游戏文件夹**）；否则用**设置 › 游戏库与图片 › 重新扫描游戏**。

<details>
<summary>还是找不到？一些不太常见的原因</summary>

- 超过三层文件夹了？Tandem 只往平台文件夹下面找三层。
- 游戏文件直接散放在 `ROMs` 里，或者放在 `ROMs` 里一个不是平台名的文件夹里？`ROMs` 要求“一个平台一个文件夹”的结构：把它们移进对应平台的文件夹，或者在**游戏文件夹**里加上它们所在的文件夹。
- 放在叫 `Updates`、`DLC`、`Patches` 或 `Mods` 之类的文件夹里？这些（在平台自己的文件夹之外）永远不会被当成游戏。
- 整个平台被关掉了？**设置 › 游戏库与图片 › 平台和模拟器**会把它列在**已关闭**下面；在上面按 <kbd>A</kbd> › **在游戏库中显示**。

</details>

### 按 A 没反应，或者提示模拟器没安装

- 确认模拟器已经安装，并单独打开它一次，让它完成首次运行的设置。
- 如果你用的是模拟器的其他版本（分支版本，或者包名不同的版本），Tandem 内置的条目就找不到它。在你自己的 [`platforms.json`](platforms.md#using-your-own-platformsjson) 里修改 `component`。

### 模拟器打开了，但没加载游戏

- 接收共享文件的模拟器，需要游戏所在的文件夹已经被选过：在设置时选，或者在**设置 › 游戏库与图片 › 游戏文件夹**里选。`ROMs` 里的游戏需要选 `ROMs` 本身；在那里重新选一次可以刷新授权。
- 用 RetroArch 的话，检查 `platforms.json` 里写的核心装了没有（**RetroArch › Online Updater › Core Downloader**），以及 `CONFIGFILE` 路径是否存在。
- 有些模拟器要先完成自己的设置才能加载游戏：Azahar 要系统文件，Eden 要密钥和固件，Cemu 要游戏路径。

### 游戏总是从头开始

没有 [Shizuku](resume.md) 时就是这样的。如果已经设置好了 Shizuku，见[继续游戏的故障排除](resume.md#troubleshooting)。

### 不显示图片

- 还没有图片？让 Tandem 去获取，不需要账号：**设置 › 游戏库与图片 › 配置来源 › LaunchBox › 下载**，然后点**刮削游戏库**。见[获取图片](getting-started.md#get-artwork)。
- 图片必须放在 `ROMs/downloaded_media/<system>/<kind>/` 里，文件名和游戏文件一样。文件夹名称见[你的游戏库](library.md#artwork)。
- 如果图片是导入来的，gamelist 里的路径必须指向这台设备上真实存在的文件。

### 刮削拿不到图片

- **开着隐私模式**。它让 Tandem 保持离线：Pip 会说“隐私模式让 Tandem 保持离线：不会刮削，也不会查找图片”。关掉它（**设置 › 游玩与系统 › 隐私与隐藏 › 隐私模式**，需要输入 PIN），刮削完再打开。
- **没有来源能回答**。没有密钥的来源会被跳过，而且 libretro 没有 Switch、Wii U 和 PC 游戏的图片。下载 LaunchBox 的索引（**配置来源 › LaunchBox › 下载**），或者加一个 SteamGridDB 密钥。
- **LaunchBox 的索引没下载**，或者被**跳过 LaunchBox** 跳过了：刮削会提示“LaunchBox 需要它的数据库”。下载之后再刮削一次。后来新加的平台需要点**重新下载**。
- **ScreenScraper 当天的配额用完了**：刮削会告诉你，并继续用其他来源。
- **本来就不缺**。在“缺失”类模式下，已经有你所选图片的游戏会被跳过。用**全部重刮**，或者 <kbd>Y</kbd> › **编辑游戏** › **找图片**。
- **游戏被隐藏了**。隐藏的游戏绝不会被发送到任何地方。
- **没有来源认识这款游戏**。刮削结束后，**没找到**里会列出它们；在 <kbd>Y</kbd> › **编辑游戏** › **资料**里改一下名字，或者用你自己的图片：<kbd>Y</kbd> › **编辑游戏** › 在封面图块上按 <kbd>A</kbd> › **挑一张图片**。

所有提示信息的完整列表见[刮削什么都没找到时](scraping.md#when-a-scrape-finds-nothing)。

### Switch 存档没在 Eden Duo 和 Peanuts Native 之间同步

存档同步需要以下全部条件：

- Eden Duo（不是普通的 Eden），
- 在 Peanuts Native 里构建好的游戏，
- 在已 root 的掌机上运行的 Shizuku，
- 以及从 Tandem 启动游戏，而且游戏当时没有开着。

复制成功时，Pip 会说“已从你的 … 存档接着玩”；做不到时会说明原因，两边的存档都保持原样。被替换的存档会保存在 `ROMs/tandem/save-sync/backups/` 里。见 [Switch 游戏](switch.md#one-save-across-eden-duo-and-peanuts-native)。

### Switch 游戏上没有“构建原生版本”

只有装了 Peanuts Native、Shizuku 正在运行并已授权 Tandem，而且 Peanuts 有这款游戏这个版本的配置时才会显示。已经构建好的游戏会改为显示 **⚡ 原生**徽章。见 [Switch 游戏](switch.md#peanuts-native)。

### 下屏一片空白或显示不对

按 <kbd>Home</kbd> 离开 Tandem 再回来；它每次回到前台都会重新接管第二块屏幕。在 Thor 上，确认下屏是开着的。见[下屏](ayn-thor.md#the-bottom-screen)。

### 玩着玩着游戏自己关了

吃配置的游戏（尤其是 Switch 游戏）会让 Android 内存不够，这时它会关掉后台的应用（包括 Tandem）再重新启动它们。0.13 之前，Tandem 可能会重新出现在上屏、把游戏挤到后面，然后 Android 连游戏也关掉了。现在 Tandem 重启时会让游戏留在前台。模拟器还可以在游戏运行时绑定 Tandem 的 **GameKeepAlive** 服务，让 Tandem 根本不会被关掉（Peanuts Native+ 就这么做；开发者请看 [ARCHITECTURE.md](../../../ARCHITECTURE.md)）。如果游戏还是会关，先腾出内存：**系统 › 内存**会显示还有什么在运行。

### 游玩时长好像不对

少于十秒的游玩不计入（不过这款游戏仍然会成为你最近玩的），而且单次最多只算六小时。只有从 Tandem 启动的游戏才会记录游玩时长。想让一款游戏的记录从头开始：<kbd>Y</kbd> › **编辑游戏** › **重置与删除** › **重置游玩记录**。

### 报告问题

问题一出现，马上选择**设置 › 游玩与系统 › 更新 › 发送错误报告**。Tandem 会在 `ROMs/tandem/reports/` 里保存一个 zip，里面有它的版本、你的设备和 Android 版本、相关设置以及它自己的日志；账号密钥、密码、邮箱和 IP 地址、隐藏游戏的名字，以及你的文件夹和文件名都会被去掉。什么都不会自动发送：从弹窗里分享它，或者用 USB 拷出来。

然后提交一个 [bug 报告](https://github.com/ZahakJ/tandem/issues/new?template=bug_report.yml)，附上 zip，说明用的是哪个模拟器，以及重现问题的步骤。（有电脑的话，在问题发生时运行 `adb logcat -s Tandem` 也行。）
