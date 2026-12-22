# Tandem Monitor

**Tandem Monitor** tells you how a game really runs: the frame rate that reached the screen, how even it is, and what
holds it back. It shows on the bottom screen while you play, is what the Thor's middle button (or [any button you pick](#opening-it-with-any-button)) opens (with the
handheld's own switches beside it), and lives in **System › Monitor** too.

![Tandem Monitor on the bottom screen while Pokémon Emerald runs: its cover and title with Live and Cool chips and Pip in the corner; 59 of 60 display fps; the Refresh rate 60 Hz, Performance Standard and Fan Smart chips; Smooth and On pace over an even graph of frame times; eight cards for frame time, 1% low, GPU, CPU, heat, power, free memory and this run; and Companion, Both screens and Controls along the bottom.](../../site/assets/screenshots/guide/monitor-bottom.webp "Tandem Monitor on the bottom screen")

## Honest numbers

An emulator's own counter can count frames it handed over, or count a held frame twice. Tandem Monitor doesn't ask the
game how it's doing; it reads what Android's display really showed.

- **Display fps** is the number of frames that reached the screen each second, from SurfaceFlinger, Android's own
  display log. It's the same figure whatever the game or emulator says.
- **Game fps** is the number of *new* frames the game made. Only the game knows whether two frames on screen were the
  same picture, so this shows only when the game tells Tandem: [Peanuts Native](switch.md#peanuts-native) builds do.
  When both show, a display rate above the game rate means some frames were shown twice.
- **Repeated frames**: an emulator that presents each picture twice (Bachata running a 30 fps game at 60, say) shows
  twice its real rate in the display's count. While the Monitor is open on such a game, Tandem counts how often its
  picture really changes (a tiny capture of the screen as often as it refreshes, with Shizuku or root) and shows that as
  the game's fps when it is clearly lower than the presents. A still screen shows the display's count.

![The monitor in Arabic for a made-up Peanuts Native game, laid out right to left: the game's own frames, 26 of 30 a second, marked Behind, with the same chips, graph and cards.](../../site/assets/screenshots/guide/monitor-peanuts-ar.webp "Game fps from Peanuts Native, in Arabic (an illustration)")
- **Frame generation** (in the custom Peanuts Native build): the frames it makes up between the game's own never count as real. The big number
  stays the game's real frames, with an **FG** chip beside it; the made-up ones show apart (**+28 generated**, **56
  shown with frame generation**), and the target, 1% low, "On pace" and the verdict all judge the real frames.
- **of 60** after the big number is the rate the game aims at: its beat, not how fast it manages right now. A
  game made for 60 that falls to 25 reads **25 of 60**, behind, never "25 of 30". See [The target](#the-target).
- **1% low** is the rate of the slowest 1 % of frames over the last 20 seconds; **Worst** is the slowest frame time
  (99th percentile). These are the hitches you feel.

### Frame times and pacing

The graph shows the last three seconds, one bar per frame, as wide as the frame lasted and as tall as its time. It
scrolls smoothly in real time, a fraction of a second behind the game (about a quarter of a second with Peanuts
Native, under a second with other apps), and holds still, faded, only when the game stops making frames. With
Peanuts Native the bars are the game's own frames; with other apps, the frames the display showed. The panel on the
bottom screen and **System › Monitor** draw the same graph. The dashed line is the game's beat. **Peach bars** stayed
on screen a different number of refreshes than the rest (with Peanuts Native: took more than 15% longer than the
target): that is judder, the uneven feel a counter's average hides. **Judder** is how much frame times wander (in ms), with the share of
frames off the beat. The **Pacing** card counts held frames (shown longer than the beat) and stutters (more than twice
the usual time).

### The target

The target comes from the game, not from the frame rate of the moment:

1. **Said outright.** When the emulator reports the game's cap or present interval (the custom Peanuts Native build's
   `frames.json` fields `cap_fps` or `interval`: interval 1 is 60, 2 is 30), that is the target, at once.
2. **Otherwise held, and it rises easily but falls hard.** It starts at the screen's rate up to 60 (what Switch games
   and most Android games aim at). A game that runs faster than its target for 2 seconds proves a higher one: 52 fps
   means it aims at 60. The target falls only to a **lock**: real frames sitting on a lower rate, within 5 % of it on
   average, with 90 % of frame times within 10 % of its beat, without a break. A game that never ran faster (Fire
   Emblem at 30) locks in 3 seconds; one that did (a 60 fps game, or Mario Kart World switching to its 30 fps mode)
   needs 20 seconds of it. A struggling game wanders, 25 fps on a 60 Hz screen being frames of two and three
   refreshes, so it never locks and stays "of 60".
3. **Frame generation** doesn't change it: the target is what the *real* frames aim at, judged on the game's own
   frame times; the made-up frames show apart.

Another game, or frames stopped for 20 seconds (the next game loading in the same emulator), starts it again.

### The verdict

One line under the number says what holds the game back, checked in this order:

| Verdict | What it means |
| --- | --- |
| **Thermal throttling** | Android says the handheld is hot, or the GPU's top clocks are cut for heat. Cooling it down (fan to Sport) helps more than any setting. |
| **Memory pressure** | Apps are waiting for memory, or almost none is free. Close what you left open (System › Memory). |
| **Building shaders** | The emulator is compiling shaders. It passes. |
| **GPU-bound at 680 MHz** | The GPU is busy 90 % of the time or more. A lower resolution or effects in the game help. **Its clock held at…** means the GPU runs well below its top speed: try a faster performance mode. |
| **CPU-bound (one thread), core 7** | One core is full while the rest idle: the game's main thread. |
| **CPU-bound (all cores)** | Every core is busy. |
| **Behind, with GPU and CPU to spare** | The game misses its beat although nothing is full: it waits on something (loading, sync, the emulator's own pacing). |
| **Uneven pacing** | The rate is fine, the rhythm isn't. |
| **Smooth** | On its beat, evenly. |

## On the bottom screen

While a game plays the bottom screen is Tandem's companion. Turn on **Frame rate while playing** (Settings › Two screens
› Tandem Monitor) for the frame rate in the companion itself: on its Monitor card on Tandem's face, and as a small tag
with a dot for how it goes among the game's tags on its art. It is part of the screen, never drawn over the clock or the
buttons. Tap it for the whole monitor, which opens as the companion's Monitor view ([below](#the-middle-button)).

![The game's art on the bottom screen while Pokémon Emerald runs, with GBA, Playing 0:02:06 and a 59 fps tag in a row under the logo.](../../site/assets/screenshots/guide/fps-pill.webp "Frame rate while playing")

The monitor draws over other apps, so Tandem needs the permission to "display over other apps". With
[Shizuku](resume.md) running Tandem gives it to itself; without it, the companion shows the monitor in its own window
instead.

## The middle button

On the Thor, the middle button opens **Tandem's panel** on the bottom screen, over anything: in a game the
**companion** (the Monitor one step inside it); with no game playing, the companion too, with the Monitor, your apps and the quick buttons. Press it again to close it. Quick presses count one by one: three presses leave it open, four closed. Hold it to turn the bottom screen off, as AYN's own panel does:
Tandem covers it in black, takes its touches and turns its backlight down; press it once more to bring it back.
Without Shizuku (or root) Tandem can't switch AYN's screen mode or the backlight, so it only covers the screen in black.

The Monitor has the controller while it's open: the D-pad moves, Left and Right change a setting, <kbd>A</kbd> opens
or switches, <kbd>B</kbd> goes back (and closes from the first page), <kbd>L1</kbd> / <kbd>R1</kbd> go between the
monitor and Controls and <kbd>Y</kbd> hands the controller back to the game while the panel stays up. Touch works too.

During a game the bottom screen has two places, with two tabs at its top:

- **Game**: the game's own bottom screen where the emulator draws one (the custom Peanuts Native build's second screen, a 3DS or DS
  emulator), else the game's art and details.
- **Companion**: the game's own header (Pip playing along, the game's name, how long you've played and **Close
  game**), **This game** (the Monitor, Screenshot, Clip, Notes, the manual and achievements when the game has them,
  the Deck, the game's own screen), your **Apps**, and the quick buttons at the foot. Every row is filled edge to edge
  with equal tiles.

The middle button (or [the button you picked](#opening-it-with-any-button)) holds the companion up from anywhere, with
the controller, even over an emulator's own bottom screen or an app you opened there. A highlight moves over it: the
D-pad (or the left stick) moves, <kbd>A</kbd> presses, <kbd>Y</kbd> is the highlighted thing's options. The middle
button again (or <kbd>B</kbd>, **Close**) puts the bottom screen back as it was and gives the game the controller;
<kbd>L1</kbd> / <kbd>R1</kbd>, either side of the tabs, switch Game and Companion.

- **Close game** sits in the game's header: press it (or <kbd>Y</kbd> on the header) and it asks, **Again to close**,
  with a line running out; press again within four seconds and the game closes (Android's Force stop, with
  [Shizuku](resume.md)).
- **The Monitor** is the first tile of This game, with the frame rate on it. It opens under the same tabs; its bar has
  **Companion** (back here, as <kbd>B</kbd> does), **Screens** and **Controls**.
- **The app row** holds the few apps you want beside a game, the browser and Discord to start with (when installed).
  They open on the bottom screen, beside the game. **Choose**, the row's last tile (or <kbd>Y</kbd> on the row), picks
  them: up to three, the row's first, <kbd>A</kbd> adds or takes one off. **All apps**, beside it, lists every app:
  <kbd>A</kbd> opens one on the bottom screen, <kbd>Y</kbd> puts it on the row. **Settings › Two screens › Companion & captures ›
  Companion apps** chooses them too.
- **The quick buttons** show brightness, volume and Wi-Fi, each with its value, muted when off. Brightness or volume
  opens the Monitor's **Controls** on that level (both screens, with sliders); Wi-Fi switches.
- **Captures**: Screenshot and Clip leave a small card with a thumbnail and where it went, for a moment: on the
  companion in place of the quick buttons, so it covers nothing; over the emulator's own screen at its top, never on
  the game's screen. Clip says **Starting…** the moment it is pressed. With Shizuku the screenshot is copied without
  Android's own clipboard popup on the game's screen. **Settings › Two screens › Companion & captures › Capture
  notice** turns the card off; the tile then says **Saved** for a moment (a capture that fails still says why).
- **Notes** are typed with the keyboard under the note (never a full-screen editor), made only when you press Done,
  and walked with the D-pad and <kbd>A</kbd>; <kbd>B</kbd> goes up one level.
- **Pip** lives there: a bob, a breath, a blink now and then, music notes when the game runs well. Its face is the
  Monitor's ([Pip's mood](#pips-mood)): focused, worried, shaky or warm when the game is. It costs a few shapes on the
  bottom screen, rests when the screen dims, and stands still with Reduce motion.

![The Companion tab while Pokémon Emerald runs: Pip, the game's name, its time and Close game, the Monitor card; under This game, Screenshot, Clip, Notes and Achievements; under Apps, All apps and Choose; and brightness, volume and Wi-Fi along the bottom.](../../site/assets/screenshots/guide/companion-panel-game.webp "The companion")

**Settings › Two screens › Companion & captures › Middle button opens** can make it land on the Monitor instead.

Over a recent custom Peanuts Native build the companion can put the game's second screen away while an app you opened is on
the bottom screen, and **Game** brings it back. An app opened from the companion shows on the bottom screen while the
game keeps the controller; touch the app to type in it. Whenever the companion goes or lets go, the game gets the
controller back; left alone with the controller for 90 seconds, the companion hands it back by itself.

Out of a game, and on a single screen, it is Tandem Monitor's own window over the app in front, as below.

The first page is the monitor: the game's cover and title with a few chips (live, and how warm the handheld is), the
real frame rate against its target and whether it keeps pace, the frame times with the target and the 1 % low, the
verdict, and eight cards: frame time, 1 % low, GPU, CPU, heat, power, memory and how long this run has gone. Out of a
game it shows the handheld instead: the time and date, battery, free space and how long it has been on. Pip sits in
the corner and shows how the game feels ([Pip's mood](#pips-mood)). It moves only when its face changes, and not at
all with Reduce motion.

### Pip's mood

Pip changes its face seldom, and only for a reason. Its face is one of four moods, about how the game feels to play:

| Face | Mood | When |
| --- | --- | --- |
| Happy | **Smooth** | On pace (93 % of the target or more) and even |
| Focused | **OK** | A little behind: under 93 % of the target |
| Worried | **Struggling** | Well behind: under 80 % of the target |
| Shaky (eyes shut, wobbly mouth) | **Stuttering** | Not well behind, but hitching (stutters, or a rhythm off the beat) in half the last seconds or more |

And two more: **warm** and sweating when the handheld runs hot (80 °C, or Android says it throttles; it cools off
below 76 °C), **sleepy** with no game.

The rule that keeps it calm:

- It judges the **last 6 seconds**: the median pace (real fps over the target) and the share of seconds that hitched.
  One slow second doesn't move the median; a real drop moves it at once, straight to the right mood.
- Each mood has a **gap** before the next: Struggling starts under 80 % and ends above 85 %, OK starts under 93 % and
  ends at 96 %, Stuttering starts when half the seconds hitch and ends under a quarter. A game hovering at an edge
  keeps its face.
- A new mood must **hold for 4 seconds**, and a face shows for **at least 9 seconds** before the next. Waking up when a
  game starts needs only the 4 seconds.

So a game that drops from 60 to 25 and stays there changes Pip's face once, a few seconds later; one that wobbles
between 54 and 58 never does.

The frame rate never blinks out: when frames stop for a moment (a pause, a loading screen, a still menu) the last
reading stays, greyed, marked *last seen*, for as long as the game is in front. When the emulator stops reporting the
game's own count, its last figure stays a few seconds before the display's count takes over.

Under the header, three chips (each outlined, with a cycle mark) change at a press of <kbd>A</kbd> (or a tap): **Refresh rate** (60 or 120 Hz, AYN's "60 FPS mode"), **Performance** (Standard, Performance, High) and **Fan** (Off, Quiet, Smart, Sport, as far as the performance mode allows). A small status line on top has the time, the network's speed and the battery.

The bar at the bottom: **Companion** (in a game: back to the companion), **Screens** (both, bottom only, top only:
each press steps it) and **Controls**. Closing the game is the companion's (its header); <kbd>B</kbd> and the middle
button leave.

**Controls** has the rest: round toggles for Wi-Fi, Bluetooth, Vibration, Direct power (runs from the charger
without charging the battery), Stick lights and Clean memory (closes the apps in the background, never a game, an
emulator, the keyboard or the Home app); brightness and volume for the top and the bottom screen; **Buttons go to**
(the screen you touched last, or always the top or bottom one), **Controller style** (Standard, Xbox, off) and
**Force landscape**.

The volume keys move both volumes at once, so the game and the bottom screen get louder or quieter together. The two
volume sliders here set the screens apart, and the keys keep that gap.

![Controls during a game: round toggles for Wi-Fi, Bluetooth, Vibration, Direct power, Stick lights and Clean memory; the top screen's brightness and both screens' volume; Buttons go to (Touched screen), Controller style (Standard) and Force landscape.](../../site/assets/screenshots/guide/monitor-controls.webp "The panel's Controls")

The switches are AYN's, set the way AYN's panel sets them, so AYN's apps see the same values. They need
[Shizuku](resume.md): Android lets only the shell change AYN's settings. Without it they can't change, and the monitor
still works.

**Settings › Two screens › Tandem Monitor › Middle button** can give the button back:

- **Tandem's panel** (the default).
- **AYN's panel**: as it always was.
- **Press: Tandem, hold: AYN**: a short press for Tandem's panel, a long press for AYN's.

### AYN panel → Tandem

Everything AYN's own panel has, and where it is in Tandem's: on the monitor page, or one press from it.

| AYN's panel | Tandem's panel | Where |
| --- | --- | --- |
| 60 FPS mode (refresh rate) | Refresh rate chip | Monitor page |
| Current FPS | The frame rate, against its target | Monitor page |
| High Performance (performance mode) | Performance chip | Monitor page |
| Smart Mode (fan mode) | Fan chip | Monitor page |
| Auto-lock (focus mode) | Buttons go to | Controls |
| Clean Memory | Clean memory | Controls |
| Standard Style (controller style) | Controller style | Controls |
| Direct Power Supply | Direct power | Controls |
| Vibration | Vibration | Controls |
| Ambient LED | Stick lights | Controls |
| Force Landscape (page 2) | Force landscape | Controls |
| Theme Mode (page 2, AYN's panel colours) | Tandem's theme, in Settings | Not on the panel |
| Mode: top and bottom screen brightness | Brightness, top and bottom | Controls |
| Mode: volume and bottom screen volume | Volume, top and bottom | Controls |
| Mode: dual screen, top only, bottom only | Screens button (and a held middle button) | Monitor page |
| Task (recent apps) | Close game, in the game's header | Companion |
| Settings (AYN's main page) | The monitor page | Monitor page |
| TEMP | Heat, coloured as it warms | Monitor page |
| FAN % | Fan chip (mode and %), and on the Heat card | Monitor page |
| CPU GHz | CPU | Monitor page |
| GPU MHz | GPU, with how busy it is | Monitor page |
| PWR W | Power, with the battery | Monitor page |
| RAM GB | Free memory | Monitor page |
| Status bar: time, KB/s, Wi-Fi, battery | Status line (Wi-Fi on its toggle) | Monitor page, Controls |

### AYN's panel

AYN's framework tells AYN's assistant about every press, whatever Tandem does with the key. So out of the box AYN's
panel opens with Tandem's and Tandem closes it again at once: it flashes by, and nothing of AYN's is changed.

To stop the flash, turn on **Switch off AYN's panel** (in Settings beside **Also when Tandem isn't Home**; needs
Shizuku). Tandem then switches off just the assistant's panel service, and only while all three hold: Tandem is your
Home screen, its panel has the middle button, and that switch is on. The moment one stops holding (you pick another
Home screen, give the button back, or turn the switch off), AYN's panel comes back; it also comes back whenever
Tandem's panel isn't answering, so the button is never dead. While it's off, AYN's extra volume step past the top and
bottom (its second speaker level) rests too.

Android keeps that change even after Tandem is gone, so turn **Switch off AYN's panel** off before you uninstall
Tandem or clear its data. If AYN's panel is found off when it shouldn't be (older Tandem releases switched it off for
everyone, issue #73), Tandem switches it back on by itself: at the next boot, after an update, when Shizuku starts, or
at once with **Restore AYN's panel**. If Tandem was removed first, this brings AYN's panel back (with adb), then
restart the Thor: `adb shell pm default-state com.odin.dualscreen.assistant/.services.TccServices`.

## Opening it with any button

**Settings › Two screens › Tandem Monitor › Open the Monitor with** decides what opens the panel over a game:

- **Middle button** (the Thor only, and its default): the middle button, as above.
- **Pick a button…**: press A, then the button you want; any button works, a system key such as Back too. Then pick
  its **Gesture**:
  - **Press**: the button becomes the Monitor's; games never see it.
  - **Double press** (the default): the first press reaches the game at once, exactly as it always would; a quick
    second press opens the Monitor, and only that second press is kept from the game.
  - **Hold**: the press reaches the game; keep it down a moment (0.6 s) and the Monitor opens.
- **Off**: nothing opens it but Tandem (System › Monitor). Every handheld but the Thor starts here.

Picking a button on the Thor gives the middle button back to AYN's panel.

![Settings › Two screens › Tandem Monitor on the Thor, with A on Open the Monitor with: three cards, Middle button (ticked), Pick a button… and Off.](../../site/assets/screenshots/guide/monitor-open-with.webp "Open the Monitor with, on the Thor")

![Settings › Two screens › Tandem Monitor on a Retroid Pocket: Open the Monitor with set to Your button, Button (Select, in peach: access still to switch on) and Gesture (Press, Double press, Hold) on Double press, the help beside them.](../../site/assets/screenshots/guide/monitor-shortcut.webp "Open the Monitor with, on a Retroid Pocket (an illustration)")

**Why a double press lets the first press through.** During a game only an accessibility service sees the buttons,
and it can keep a key or let it go, but can't hand a kept key on later. Holding every press back to wait for a
second one would mean sending it again through the shell: a third of a second late, and as a keyboard key from no
controller, which many emulators ignore. So Tandem never holds a press back. The cost: on a double press the game
sees one ordinary press of that button first. Pick a button your games don't mind being pressed once (or use
**Press** for one they never need).

**Access.** The picked button needs Tandem's accessibility service, **Tandem: Controller Home button** in
Android's Accessibility settings. Until it is on, the **Button** row says so in peach, and A there opens them. It sees key presses only, never the screen
or what you type, keeps just your button's gesture and lets every other press through. The Thor's middle button
doesn't need it.

**On a Retroid Pocket** Tandem knows there is no middle button, so it starts on **Off** and waits for a button you
pick; until then the monitor's process doesn't sit in the background.

## In System

**System › Monitor** (<kbd>R1</kbd> from Storage) shows the same panel on the top screen while System is open, timing
Tandem's own frames, with **Show on the bottom screen**, **Frame rate while playing**, what the middle button does,
and the monitor's last crash, if it ever had one. The bottom screen shows a live glance at the rest of the handheld:
free memory, the apps holding the most, and free storage.

![The bottom screen with System on the Monitor tab: Memory 12 GB free (23% of 16 GB), the apps holding the most (Tandem, System UI, Media Storage, Google Play services) and Storage 140 GB free, each on its own card.](../../site/assets/screenshots/guide/system-monitor-bottom.webp "System › Monitor, the bottom screen")

![System on the Monitor tab: the display fps (58 of 60, Smooth), the frame-time graph, GPU, CPU, pacing, heat, power and memory cards, and beside them Show on the bottom screen, Frame rate while playing, what opens the Monitor (Middle button · Tandem's panel) and the monitor's last crash.](../../site/assets/screenshots/guide/system-monitor.webp "System › Monitor")

## Settings

**Settings › Two screens › Tandem Monitor**:

- **Open the Monitor with** ([above](#opening-it-with-any-button)): the middle button, a button you pick with its
  gesture, or off. With a picked button: **Button** and **Gesture**.
- **Middle button** ([above](#the-middle-button)), on the Thor while it opens the Monitor.
- **Frame rate while playing**: the frame rate in the companion during games. Off by default.
- **Frame-time graph**, **GPU card**, **CPU card**, **Heat card**, **Power card**, **Memory card**: each on by default;
  switch off what you don't look at.
- **Monitor's own cost**: a small line with what the monitor itself costs, and what the middle button last sent.

**Settings › Two screens › Companion & captures › Middle button opens** (**Your button opens** with a picked button):
**Companion** (the default) or **Monitor**, in a game.

## What it costs

The monitor is built so a game can't feel it:

- It reads only while it shows, and stops with the screen off. Hidden, nothing runs at all: no timer, no thread.
  For the middle button (or a button you picked) it stays loaded from boot, waiting in the background with a silent notification (Android
  would close it otherwise). Waiting is free: it wakes only when the button is pressed or the screen goes on or off.
- The switches are read when the panel opens and after you change one. Nothing polls them.
- One shell (through Shizuku, else root) stays open while it shows; each second it reads every number in one go. Frame timing
  asks Android for its record of the last 127 frames every second or two, instead of watching each frame.
- For the graph, while the whole panel shows: Peanuts Native's small frames file five times a second, read with the
  shell's own `read` (no new process), or, for other apps, Android's frame record every half second. Peanuts Native
  writes that file from a low-priority thread of its own: under a millisecond a write, a fraction of a percent of one
  core. The companion's fps tag has no graph and reads none of it.
- Only the graph moves: it redraws its own bars 30 times a second while frames come, and stops when they stop. The
  numbers change once a second (every two seconds for the companion's fps tag). The panel shifts by a pixel now and then to
  spare the OLED.
- It runs in a process of its own: if it ever crashes, Tandem doesn't, and it comes back by itself.
- **Monitor's own cost** shows the measured figures, each a share of one CPU core over the last minute: the sampling
  alone, the monitor's whole process with its drawing, and the shell. In System's Monitor tab the sampling runs inside
  Tandem, so the middle figure there is all of Tandem with the screen it draws (measured on the Thor: about 23 %, nearly
  all of it drawing; the sampling about 1 %).

<details>
<summary>Where the numbers come from</summary>

| Number | Source |
| --- | --- |
| Display fps, frame times, judder | `dumpsys SurfaceFlinger --latency` for the game's layer: the present time of each frame. Any app or emulator works: Tandem lists the app's layers (`dumpsys SurfaceFlinger --list`), dumps them all once and keeps the one whose frames keep coming (a SurfaceView's BLAST layer for most emulators, the app's own window for NativeActivity and TextureView apps), and looks again when its frames stop or a new surface appears |
| Which app | the companion's game when it is really in front on some screen, else the app in front on the top screen (`dumpsys window displays`), checked again whenever no layer has frames |
| Game fps | Peanuts Native's `Android/data/<package>/files/ctl/frames.json`, when it writes one (fields `written`, `game_fps`, `display_fps`, `target_fps`, `judder_ms`, `off_cadence`, `one_low_fps`, `bottleneck`, and `cap_fps` or `interval` for [the target](#the-target) when a build writes them; `target_fps` is the emulator's own guess from the frame times, so it only stands in when there are no frame times) |
| Graph, with Peanuts Native | the same file's schema 2: `seq` (frames counted), `last_ns` and `now_ns` (CLOCK_MONOTONIC), `frame_us` (the newest 120 frame times, µs); schema 1 still works, with the display's frames in the graph |
| GPU busy and clock | `/sys/class/kgsl/kgsl-3d0/` `gpu_busy_percentage`, `gpuclk`, `max_gpuclk`, `thermal_pwrlevel` |
| CPU load and clocks | `/proc/stat`, `cpu*/cpufreq/scaling_cur_freq` and `scaling_max_freq` |
| Heat | the CPU, GPU, skin and battery thermal zones, and Android's thermal status |
| Fan % | the Thor's fan PWM line, `/sys/class/gpio5_pwm2/` `duty` over `period` |
| Power | the battery's `current_now` × `voltage_now`, or Android's BatteryManager where those files can't be read; with neither, the card shows the battery level instead |
| Memory | `/proc/meminfo` and `/proc/pressure/memory` |

Frames never wait on Shizuku alone. A recent custom Peanuts Native build hands the same text straight to Tandem over the
service it binds while a game runs, with `gpu_ms` and `cpu_ms` (its GPU and CPU time a frame) added, so its games are
timed with no shell at all; the GPU card then shows the GPU's time a frame. Any other app is timed through a shell:
Shizuku's, else root (`su`, asked for once; a refusal is kept for a day). With neither, the panel says plainly that
there are no frames to time, and only memory, the battery, the clocks and some temperatures show.

To check which layer it times, read the log tag `TandemMonitor`: `Monitor follows <package>` names the app, and
`Monitor times <package> on layer <name>` the layer, with the layers it passed over and why (no frames, or the last
one long ago). These lines come once per change; with **Monitor's own cost** on, every look at the layers is logged.

</details>
