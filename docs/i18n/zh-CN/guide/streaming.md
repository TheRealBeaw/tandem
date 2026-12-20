# 从家里的 PC 串流

有些 PC 游戏太吃配置，掌机跑不动。在 PC 上装 [Sunshine](https://github.com/LizardByte/Sunshine)、在掌机上装 [Moonlight](https://moonlight-stream.org/)，游戏就在 PC 上运行，通过家里的网络串流过来，掌机的操作再传回 PC。

这一页以一套实测好用的配置为例：一台运行 Hyprland 的 Arch Linux PC，配 NVIDIA 显卡和一台带鱼屏显示器。大部分内容适用于任何 Linux PC。

> [!NOTE]
> Tandem 自己不串流任何东西：串流是 Moonlight 的事。Tandem 会给每款串流游戏一个带图片的图块，和你的其他 PC 游戏放在一起，并直接打开 Moonlight 进入那款游戏；见[每款串流游戏一个图块](#a-tile-for-each-streamed-game)。

## 需要准备什么

- 一台显卡较新的 PC，能的话**用网线连到路由器**（实在不行，见[卡顿时](#when-it-stutters)）。掌机这边用 Wi-Fi 没问题；5 GHz 比 2.4 GHz 好得多。
- PC 上的 Sunshine（Arch 上用 AUR 或 LizardByte 自己仓库里的 `sunshine` 包）。
- 掌机上的 Moonlight（`com.limelight`，从 Play 商店或 Moonlight 的 GitHub Releases 获取）。
- 如果游戏在 Steam 上，PC 上还要装 Steam。

## 设置 Sunshine

先让 PC 能串流。Sunshine 作为用户服务运行，所以会随桌面会话一起启动：

```sh
systemctl --user enable --now sunshine
```

它的网页在 PC 上的 `https://localhost:47990`。第一次访问时会让你设置用户名和密码；浏览器会对证书发出警告，因为那是 Sunshine 自己签发的。

设置保存在 `~/.config/sunshine/sunshine.conf` 里。在用 NVIDIA 显卡的 Hyprland PC 上，有两行很关键：

```ini
# Encode on the graphics card (NVENC), which costs the game almost nothing.
encoder = nvenc
# Capture the screen through Wayland's wlroots protocol, which Hyprland supports.
capture = wlr
```

改完文件后重启 Sunshine：

```sh
systemctl --user restart sunshine
```

<details>
<summary>为什么不用 KMS 捕获</summary>

Sunshine 的另一种捕获方式 KMS 直接从显卡驱动读取屏幕。它需要额外的权限（给 Sunshine 程序加 `cap_sys_admin`），而且在这套配置里以 systemd 用户服务运行时完全捕获不到画面。`capture = wlr` 这些都不需要。

</details>

## 从带鱼屏以 1920×1080 串流

带鱼屏原样串流的话，掌机上会有黑边，或者画面被拉伸。Sunshine 可以在串流开始前运行一条命令、结束时再运行另一条（叫作“prep command”），这样显示器就能在串流时切到 1920×1080，结束后再切回来。

1. 找出显示器的名字和它平时的模式：

   ```sh
   hyprctl monitors
   ```

2. 在 `~/.config/sunshine/apps.json` 里给应用加上 prep command（也可以在网页的 **Applications** 下添加）。这里的显示器是 `DP-1`，平时的模式是 3440×1440、144 Hz；换成你自己的：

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
> 如果 prep command 没反应，那是 `hyprctl` 找不到正在运行的 Hyprland，它是靠会话的环境变量找的。在 `hyprland.conf` 里加上这一行再重新登录，让用户服务能看到这些环境变量：
>
> ```ini
> exec-once = systemctl --user import-environment WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_RUNTIME_DIR
> ```

## 配对 Moonlight

先把掌机和 PC 连接一次。在同一个网络里，Moonlight 通常会自己找到 PC。如果找不到（PC 在另一个子网，或者网络屏蔽了设备发现），就按地址添加：

1. 在 PC 上查出它在家庭网络里的地址：`ip -4 addr`。
2. 在 Moonlight 里点 **+**（Add PC manually），输入这个地址。
3. 点这台 PC。Moonlight 会显示一个四位数的 PIN。
4. 在 Sunshine 网页的 **PIN** 下输入这个 PIN，再给掌机起个名字。

配对后，Moonlight 会列出 `apps.json` 里的应用。Wi-Fi 信号好的话，在 Moonlight 的设置里选 **1080p、60 FPS，码率 20 到 40 Mbps 左右**，很适合掌机。

<details>
<summary>在 PC 的命令行里配对</summary>

你拿着掌机、PC 那边又没有屏幕可用时，这个办法很方便。新版 Sunshine 除了 PIN，还要等待中的配对请求的 id：先查出来，再一起发过去（用你的 Sunshine 用户名和密码，以及 Moonlight 显示的 PIN）：

```sh
# What is waiting to be paired, with its pairing_id
curl -sk -u USER:PASSWORD https://localhost:47990/api/pin

# Answer it
curl -sk -u USER:PASSWORD -X POST https://localhost:47990/api/pin \
  -H 'Content-Type: application/json' \
  -d '{"pin": "1234", "name": "Handheld", "pairing_id": "ID-FROM-ABOVE"}'
```

旧版 Sunshine 只需要 `pin` 和 `name`。

</details>

## 把 Windows 游戏放到 Linux 硬盘上

如果 PC 上还装了 Windows，它的 Steam 游戏不用重新下载，就能在 Linux 上通过 Proton 玩。很多配置下 Linux 会以只读方式挂载 Windows（NTFS）硬盘，而 Steam 无法从不能写入的游戏库运行游戏，所以要把游戏复制到 Linux 硬盘上的 Steam 游戏库里。

> [!IMPORTANT]
> 复制时要关掉 Steam，并保持清单文件和文件夹名不变，因为清单里写着文件夹的名字。

1. 在 Linux 上的 Steam 里，在 Linux 硬盘上添加一个库文件夹：**Steam › Settings › Storage › Add drive**。假设是 `~/Games/SteamLibrary`。
2. 把游戏文件夹从 Windows 游戏库的 `steamapps/common/` 复制到新游戏库的 `steamapps/common/`：

   ```sh
   cp -a "/mnt/windows/Program Files (x86)/Steam/steamapps/common/Some Game" ~/Games/SteamLibrary/steamapps/common/
   ```

3. 把游戏的清单文件也复制过去。它是 Windows 游戏库里的 `steamapps/appmanifest_<app id>.acf`，用来告诉 Steam 游戏已经安装（app id 就在游戏商店页面的地址里）：

   ```sh
   cp "/mnt/windows/Program Files (x86)/Steam/steamapps/appmanifest_123456.acf" ~/Games/SteamLibrary/steamapps/
   ```

4. 重启 Steam。游戏会显示为已安装；Steam 会校验文件，只下载有差异的部分。如果 Steam 没有自动选，就在游戏的 **Properties › Compatibility** 里选一个 Proton 版本。

## 每款串流游戏一个图块

在 Tandem 里给串流游戏一个专属图块，按一下 <kbd>A</kbd> 就直接进入游戏。

串流游戏就是 `ROMs/windows`（或 `ROMs/pc`、`ROMs/steam`）里的一个小文本文件，以游戏命名，扩展名是 `.moonlight`。它会和你的其他 PC 游戏一起出现，按 <kbd>A</kbd> 就直接打开 Moonlight 进入游戏，中间不经过 PC 列表或应用列表：

```
[uuid] 01234567-89AB-CDEF-0123-456789ABCDEF
[appid] 1234567890
```

- **`[uuid]`** 是 PC 在 Moonlight 里的 id。在 PC 上运行：`curl -s http://localhost:47989/serverinfo | grep -o '<uniqueid>[^<]*'`。
- **`[appid]`** 是 Sunshine 给这个应用的编号（算法见下文）。id 不对的话，会停在 Moonlight 里这台 PC 的应用列表上，而不是进入游戏。
- **`[steam]`**（可选）是游戏的 Steam app id，也就是商店地址里的数字（`store.steampowered.com/app/620/…` 就是 `620`）。Sunshine 的 `[appid]` 代替不了它，因为那只是名字的哈希值，所以只有这一行能把游戏的 [Steam 成就](library.md#steam-achievements)带到它的图块上。Moonlight 会忽略这一行。

<details>
<summary>算出 [appid]</summary>

如果 `apps.json` 里的应用没有设置自己的图片，它就是应用名的 CRC32，按有符号 32 位整数取绝对值：

```sh
python3 -c "import zlib,ctypes,sys; print(abs(ctypes.c_int32(zlib.crc32(sys.argv[1].encode())).value))" "Some Game"
```

设置了图片的话，Sunshine 会把图片的 SHA-256 也一起算进哈希；不设图片 id 就简单得多，反正图片也是由 Tandem 提供的。

</details>

这些文件总是用 Moonlight 打开：不管平台的模拟器是哪个，都不会拿 GameNative、DroidDeck 或 Winlator 来打开它们。图片和其他游戏一样：刮削，或者把和文件同名的图片复制到 `ROMs/downloaded_media/windows/`（见 [Windows 和 Steam 游戏](library.md#windows-and-steam-games)）。

**在串流里打字**。串流游戏运行时，游戏助手工具里的 **Deck** 会给你一套键盘和触控板（需要 Shizuku）：输入密码、发一句聊天，或者移动 PC 的指针，都不用 Moonlight 自带的屏幕键盘。见 [Deck](ayn-thor.md#the-deck)。如果 Moonlight 设成了捕获鼠标，它的指针可能不理 Deck；用普通鼠标模式就行。

> [!TIP]
> **离开再回来**。在 Moonlight 的设置里打开 **Picture-in-picture**（画中画）。这样按 <kbd>Home</kbd> 时，串流会缩成一个小窗口并保持连接，而不是直接断开；在 Tandem 里的这款游戏上按 <kbd>A</kbd>（[继续游戏](resume.md)）就能立刻把它放大回来。不开的话，<kbd>Home</kbd> 会断开连接，回来时要重新连接。

## 像游戏机一样的串流会话

让串流用起来像游戏机：选游戏、玩、退出，PC 自己收拾好一切。

上面的 prep command 只会改显示器的模式：桌面还在显示器上，游戏得在串流里从 Steam 启动，结束后也没有任何东西去关掉它。这个仓库里的 `tools/streaming/stream-session` 能在 Hyprland PC 上解决这些问题：

| 时机 | PC 上会发生什么 |
| --- | --- |
| 串流开始 | 创建一块 1920×1080 的无头虚拟屏幕，并关掉真正的显示器，这样串流里只有游戏，房间里的显示器上什么都不显示。会话期间，闲置锁屏、调暗和熄屏都会被暂缓。 |
| 请求启动游戏 | 如果 Steam 没在运行，就在后台启动它，并每十秒请求一次游戏，直到游戏进程出现（Steam 还在启动时会忽略请求）。 |
| 游戏退出，或者你在 Moonlight 里选了 **Quit session** | 游戏和 Steam 关闭，显示器以平时的模式恢复，无头屏幕被移除。 |
| Moonlight 被关闭，并且 90 秒都没回来 | 看门狗用同样的方式结束会话。 |
| Sunshine 崩溃 | 看门狗恢复 PC，并重新启动 Sunshine。 |

设置方法：

1. 把 `stream-session` 复制到 `~/.local/bin/`，把 `stream-watch.service` 复制到 `~/.config/systemd/user/`。
2. 写好 `~/.config/stream-session.conf`，填上你的显示器（脚本开头几行列出了所有设置项）：

   ```sh
   MON=DP-1
   MON_MODE="3440x1440@144,0x0,1"
   SUNSHINE=sunshine.service
   WEB_USER=your-sunshine-username
   ```

   看门狗要通过 Sunshine 的网页关闭被丢下的会话，所以把那个网页的密码单独写进 `~/.config/sunshine/webui-password`（权限 600）。
3. 在 `apps.json` 里给每款游戏加一个运行这个脚本的条目。`game` 后面的两个词是 Steam app id 和游戏 `.exe` 去掉扩展名后的名字（游戏运行时 `pgrep -af '\.exe'` 显示的那个）：

   ```json
   {
     "name": "Some Game",
     "cmd": "stream-session game 123456 SomeGame-Win64-Shipping",
     "auto-detach": "false",
     "prep-cmd": [{ "do": "stream-session start", "undo": "stream-session stop" }]
   }
   ```

   Sunshine 的 PATH 里需要有 `~/.local/bin`：`"env": { "PATH": "$(PATH):$(HOME)/.local/bin" }`。
4. 在 `hyprland.conf` 里让这一切随桌面会话启动。第一行会在串流中途崩溃或重启后恢复显示器；最后一行是在 PC 键盘上结束会话的快捷键：

   ```ini
   exec-once = stream-session restore
   exec-once = systemctl --user import-environment DISPLAY WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_CURRENT_DESKTOP && systemctl --user restart sunshine.service stream-watch.service
   bind = SUPER CTRL, F12, exec, stream-session stop
   ```

脚本做了什么、什么时候做的，都记在 `~/.local/state/stream-session.log` 里。

<details>
<summary>PC 锁屏了</summary>

显示器关着时，锁定的会话会在串流里显示锁屏画面。用 Moonlight 的屏幕键盘输入密码，或者在 `stream-session.conf` 里设置 `UNLOCK=1`：这样串流开始时会解锁会话（hyprlock），结束时再锁上。

这样一来，任何拿着已配对掌机的人都能不输密码进入 PC，所以除非你主动要求，它默认是关闭的。重启后仍然得有人在 PC 前登录一次：Sunshine 是随桌面会话启动的。

</details>

> [!NOTE]
> 通过 SSH 启动的 Sunshine 没有桌面可以捕获，会报“Unable to find display or encoder”然后停止。从会话里启动它（就是上面那行 `exec-once`），或者先用 `systemctl --user set-environment` 把会话的 `WAYLAND_DISPLAY` 和 `HYPRLAND_INSTANCE_SIGNATURE` 交给用户服务。

## 卡顿时

按顺序检查下面这些；每一条都是本页这套配置里真实遇到过的原因。

1. **Moonlight 自己的设置**。它默认是 720p 和低码率，看起来就像画质开得很低。设成 1080p、60 FPS 和 20 到 40 Mbps。
2. **PC 上游戏的设置**。从 Windows 复制过来的游戏会沿用 Proton 检测到的设置；去它的画面设置里看一眼。
3. **有别的东西占着显卡**。`nvidia-smi` 会列出谁在用显存。在这台机器上，一个忘了关的本地 AI 模型服务占了 12 GB 里的 7 GB，游戏帧率直接减半。
4. **PC 的 Wi-Fi**。从 PC 拉一根网线到路由器，永远管用。如果 PC 只能用 Wi-Fi，先测量再下结论：Moonlight 提示“slow connection to PC”，意思是数据包到得晚，而不是丢了。

### PC 用 Wi-Fi 6 连接，网关却在调度上行

信号和连接速率看着都很完美，串流却还是卡？原因可能就在这里。

有些网关会告诉 Wi-Fi 6 客户端不要想发就发，而是等网关安排发送的时机（网关信标里的“MU EDCA”规则，带 `AIFSN 0`）。Wi-Fi 6 网卡会照办；Wi-Fi 5 网卡根本不知道有这回事。串流的 PC 几乎一直在发送，所以每个视频数据包都得排队等轮到自己。

**解决办法**：如果 PC 发送比接收差很多，就以 Wi-Fi 5 方式连接。用 NetworkManager 和 wpa_supplicant 的话（换成你自己的网卡名，用 `ip link` 查）：

```sh
sudo wpa_cli -i wlan0 set_network 0 disable_he 1 && sudo wpa_cli -i wlan0 reassociate
iw dev wlan0 link    # "VHT-MCS" in the bitrate lines means Wi-Fi 5; "HE-MCS" is Wi-Fi 6
```

这个设置在 Wi-Fi 重新连接前一直有效。`tools/streaming/50-wifi5-uplink` 会在每次连接时自动这么做：在里面设好 `IFACE`，再以 root 身份装到 `/etc/NetworkManager/dispatcher.d/`，权限 755。连接速率仍然有几百 Mbit/s，远超串流所需。

<details>
<summary>怎么检查，以及这里的实测结果</summary>

用 `tools/streaming/udpprobe.py` 在 PC 和同一网络里的另一台电脑之间双向发送匀速数据流：

```sh
# on the PC
python3 udpprobe.py serve 47555
# on the other computer: the PC sends 40 Mbit/s for 10 s, then this one sends
python3 udpprobe.py down PC-ADDRESS 47555 40 10
python3 udpprobe.py up   PC-ADDRESS 47555 40 10
```

它会打印出数据包比最快的那个晚到了多少。这里的实测环境是宽带运营商提供的 Wi-Fi 6 网关，PC 用 MediaTek MT7922 网卡，PC 处于空闲状态：

| 发送方 | 典型延迟 | 晚于 16 ms 的数据包 | 10 秒内超过 30 ms 的停顿 | 最差 |
| --- | --- | --- | --- | --- |
| PC，以 Wi-Fi 6 连接 | 8.5 到 9.5 ms | 18% 到 23% | 31 到 52 次 | 320 到 710 ms |
| PC，以 Wi-Fi 5 连接 | 2.6 到 3.0 ms | 2% 到 4% | 4 到 9 次 | 37 到 81 ms |
| 一台用 Wi-Fi 5 网卡的笔记本电脑 | 1.7 到 2.5 ms | 1% 到 4% | 2 到 11 次 | 36 到 90 ms |

</details>

<details>
<summary>同一张网卡上的两个小修复，以及拥挤的信道</summary>

- **PCIe 节能**。在 `/etc/modprobe.d/mt7921e.conf` 里写上 `options mt7921e disable_aspm=Y`，然后重启。改之前，负载下 ping 路由器平均 70 到 110 ms；改之后是 15 到 18 ms。
- **Wi-Fi 节能**。`nmcli connection modify "<network>" 802-11-wireless.powersave 2`。

信道拥挤（很多邻居的网络和你挤在同一个信道上）会给每台设备都增加 30 到 60 ms 的抖动，这不是 PC 能解决的；插上网线，PC 就不受它影响了。

</details>

### 其他遇到过的问题

- **串流时 Steam 窗口闪烁，或者页面一直加载不出来**。只有无头屏幕时，Steam 的内置浏览器每十秒就重启一次。所以 `stream-session` 会用 `-cef-disable-gpu` 启动 Steam。
- **手柄重新连接时游戏关闭**。有一款游戏每次 Moonlight 重连都会崩溃。打开画中画后，按 <kbd>Home</kbd> 不再断开连接，也就避免了这个问题。
- Sunshine 的网页上有一个带日志的 **Troubleshooting** 页面；捕获或编码器出问题时，最先会在那里显示。
