# البث من حاسوب المنزل

بعض ألعاب الحاسوب أكبر من أن يحملها جهاز محمول. مع [Sunshine](https://github.com/LizardByte/Sunshine) على حاسوبك و[Moonlight](https://moonlight-stream.org/) على الجهاز، يشغّل الحاسوب اللعبة ويبثّها عبر شبكة منزلك، وتُرسَل ضغطات أزرار الجهاز إلى الحاسوب.

تشرح هذه الصفحة إعدادًا واحدًا يعمل جيدًا: حاسوب بنظام Arch Linux يشغّل Hyprland، فيه بطاقة رسوميات NVIDIA، وشاشة عريضة جدًا (ultrawide). ومعظم ما فيها يصلح لأي حاسوب بنظام Linux.

> [!NOTE]
> Tandem لا يبثّ شيئًا بنفسه: Moonlight هو من يبثّ. أما Tandem فيعطي كل لعبة مبثوثة مربعًا خاصًا بها، بصورها، بجانب ألعاب الحاسوب الأخرى، ويفتح Moonlight مباشرة على تلك اللعبة؛ راجع [مربع لكل لعبة مبثوثة](#a-tile-for-each-streamed-game).

## ما تحتاجه

- حاسوب ببطاقة رسوميات حديثة، **موصول بالراوتر بكابل** إن استطعت (وإن لم تستطع، فراجع [حين يتقطّع البث](#when-it-stutters)). أما Wi-Fi من جهة الجهاز المحمول فلا بأس به؛ و5 GHz أفضل بكثير من 2.4 GHz.
- Sunshine على الحاسوب (على Arch: حزمة `sunshine` من AUR أو من مستودع LizardByte نفسه).
- Moonlight على الجهاز (`com.limelight`، من متجر Play أو من إصدارات Moonlight على GitHub).
- Steam على الحاسوب، إن كانت ألعابك هناك.

## إعداد Sunshine

اجعل الحاسوب جاهزًا للبث. يعمل Sunshine خدمةً للمستخدم، فيبدأ مع جلسة سطح المكتب:

```sh
systemctl --user enable --now sunshine
```

صفحة الويب الخاصة به على `https://localhost:47990` في الحاسوب. تطلب منك الزيارة الأولى اختيار اسم مستخدم وكلمة مرور؛ وسيحذّرك المتصفّح من الشهادة، لأن Sunshine صنعها لنفسه.

الإعدادات في `~/.config/sunshine/sunshine.conf`. وسطران هما المهمّان على حاسوب يعمل بـ Hyprland وفيه بطاقة NVIDIA:

```ini
# الترميز على بطاقة الرسوميات (NVENC)، وهو لا يكلّف اللعبة شيئًا يُذكر.
encoder = nvenc
# التقاط الشاشة عبر بروتوكول wlroots في Wayland، الذي يدعمه Hyprland.
capture = wlr
```

أعد تشغيل Sunshine بعد تعديل الملف:

```sh
systemctl --user restart sunshine
```

<details>
<summary>لماذا لا نلتقط عبر KMS</summary>

الطريقة الأخرى التي يلتقط بها Sunshine، وهي KMS، تقرأ الشاشة مباشرة من تعريف بطاقة الرسوميات. وتحتاج إلى صلاحيات إضافية (`cap_sys_admin` على ملف Sunshine التنفيذي)، وحين شُغّلت خدمةً للمستخدم في systemd فشلت في الالتقاط تمامًا في هذا الإعداد. أما `capture = wlr` فلا يحتاج إلى شيء من ذلك.

</details>

## البث بدقة 1920×1080 من شاشة عريضة

الشاشة العريضة جدًا إن بُثّت كما هي تترك أشرطة سوداء على الجهاز المحمول، أو صورة ممطوطة. ويستطيع Sunshine تشغيل أمر قبل أن يبدأ البث وآخر حين ينتهي («أمر التحضير»)، فتنتقل الشاشة إلى 1920×1080 من أجل البث ثم تعود بعده.

1. اعرف اسم شاشتك ووضعها المعتاد:

   ```sh
   hyprctl monitors
   ```

2. أضف أوامر التحضير إلى التطبيق في `~/.config/sunshine/apps.json` (أو من صفحة الويب، تحت **Applications**). الشاشة هنا `DP-1` ووضعها المعتاد 3440×1440 بتردّد 144 Hz؛ فاستخدم قيمك أنت:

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
> إن لم يفعل أمر التحضير شيئًا، فهذا يعني أن `hyprctl` لا يجد Hyprland العامل، وهو يجده عبر بيئة الجلسة. اجعل خدمة المستخدم ترى تلك البيئة بإضافة هذا السطر إلى `hyprland.conf` ثم سجّل الدخول من جديد:
>
> ```ini
> exec-once = systemctl --user import-environment WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_RUNTIME_DIR
> ```

## إقران Moonlight

اربط الجهاز بالحاسوب مرة واحدة. على الشبكة نفسها، يجد Moonlight الحاسوب وحده في الغالب. وإن لم يجده (حاسوب على شبكة فرعية أخرى، أو شبكة تمنع الاكتشاف)، فأضفه بعنوانه:

1. على الحاسوب، اعرف عنوانه في شبكة منزلك: `ip -4 addr`.
2. في Moonlight، المس **+** (Add PC manually) واكتب ذلك العنوان.
3. المس الحاسوب. سيعرض Moonlight رمز PIN من أربعة أرقام.
4. أدخل الرمز في صفحة الويب الخاصة بـ Sunshine، تحت **PIN**، مع اسم للجهاز المحمول.

بعد الإقران، يعرض Moonlight التطبيقات الموجودة في `apps.json`. وفي إعدادات Moonlight، تناسب **دقة 1080p بـ 60 FPS ومعدّل بيانات بين 20 و40 Mbps** جهازًا محمولًا على Wi-Fi جيد.

<details>
<summary>الإقران من سطر أوامر الحاسوب</summary>

يفيدك هذا حين تكون على الجهاز المحمول والحاسوب بلا شاشة في متناول يدك. إصدارات Sunshine الحديثة تريد معرّف طلب الإقران المنتظر مع رمز PIN: اطلبه أولًا، ثم أرسل الاثنين (باسم مستخدم Sunshine وكلمة مروره، ورمز PIN الذي يعرضه Moonlight):

```sh
# ما ينتظر الإقران، مع pairing_id الخاص به
curl -sk -u USER:PASSWORD https://localhost:47990/api/pin

# الرد عليه
curl -sk -u USER:PASSWORD -X POST https://localhost:47990/api/pin \
  -H 'Content-Type: application/json' \
  -d '{"pin": "1234", "name": "Handheld", "pairing_id": "ID-FROM-ABOVE"}'
```

أما إصدارات Sunshine الأقدم فلا تأخذ إلا `pin` و`name`.

</details>

## ألعاب Windows على قرص Linux

إن كان على الحاسوب Windows أيضًا، فيمكن لألعاب Steam التي عليه أن تعمل في Linux عبر Proton دون تنزيلها من جديد. لكن Linux يركّب قرص Windows (NTFS) للقراءة فقط في كثير من الإعدادات، وSteam لا يستطيع تشغيل الألعاب من مكتبة لا يستطيع الكتابة فيها، فانسخها بدلًا من ذلك إلى مكتبة Steam على قرص Linux.

> [!IMPORTANT]
> انسخ وSteam مغلق، وأبقِ ملف البيان (manifest) واسم المجلد كما كانا، لأن ملف البيان يذكر المجلد باسمه.

1. في Steam على Linux، أضف مجلد مكتبة على قرص Linux: **Steam › Settings › Storage › Add drive**. لنقل إنه `~/Games/SteamLibrary`.
2. انسخ مجلد اللعبة من `steamapps/common/` في مكتبة Windows إلى `steamapps/common/` في المكتبة الجديدة:

   ```sh
   cp -a "/mnt/windows/Program Files (x86)/Steam/steamapps/common/Some Game" ~/Games/SteamLibrary/steamapps/common/
   ```

3. انسخ ملف بيان اللعبة كذلك. إنه `steamapps/appmanifest_<app id>.acf` في مكتبة Windows، وهو ما يخبر Steam بأن اللعبة مثبّتة (ومعرّف التطبيق تجده في عنوان صفحة اللعبة في المتجر):

   ```sh
   cp "/mnt/windows/Program Files (x86)/Steam/steamapps/appmanifest_123456.acf" ~/Games/SteamLibrary/steamapps/
   ```

4. أعد تشغيل Steam. ستظهر اللعبة مثبّتة؛ ويتحقّق Steam من الملفات ولا ينزّل إلا ما يختلف. ومن **Properties › Compatibility** في اللعبة، اختر إصدارًا من Proton إن لم يختره Steam وحده.

## مربع لكل لعبة مبثوثة

أعطِ اللعبة المبثوثة مربعًا خاصًا بها في Tandem، فتنقلك ضغطة واحدة على <kbd>A</kbd> إليها مباشرة.

اللعبة المبثوثة ملف نصي صغير في `ROMs/windows` (أو `ROMs/pc` أو `ROMs/steam`) يحمل اسم اللعبة وينتهي بـ `.moonlight`. يظهر مع ألعاب الحاسوب الأخرى، والضغط على <kbd>A</kbd> يفتح Moonlight على اللعبة مباشرة، دون المرور بقائمة الحواسيب أو التطبيقات:

```
[uuid] 01234567-89AB-CDEF-0123-456789ABCDEF
[appid] 1234567890
```

- **`[uuid]`** معرّف الحاسوب في Moonlight. على الحاسوب: `curl -s http://localhost:47989/serverinfo | grep -o '<uniqueid>[^<]*'`.
- **`[appid]`** رقم التطبيق عند Sunshine (وطريقة حسابه أدناه). والمعرّف الخطأ يوصلك إلى قائمة تطبيقات الحاسوب في Moonlight بدل اللعبة.
- **`[steam]`** (اختياري) معرّف اللعبة في Steam، وهو الرقم في عنوانها في المتجر (`store.steampowered.com/app/620/…` معرّفها `620`). ولا يغني عنه `[appid]` الخاص بـ Sunshine، لأنه بصمة (hash) للاسم، فهذا السطر وحده يجلب [إنجازات Steam](library.md#steam-achievements) للعبة إلى مربعها. ويتجاهله Moonlight.

<details>
<summary>حساب [appid]</summary>

للتطبيق الذي ليس له صورة خاصة في `apps.json`، هو CRC32 لاسم التطبيق، كعدد صحيح بإشارة (signed) من 32 بت، بقيمته المطلقة:

```sh
python3 -c "import zlib,ctypes,sys; print(abs(ctypes.c_int32(zlib.crc32(sys.argv[1].encode())).value))" "Some Game"
```

وإن كانت له صورة، يضيف Sunshine بصمة SHA-256 للصورة إلى ما يحسبه؛ والاستغناء عن الصورة يُبقي المعرّف بسيطًا، والصور تأتي من Tandem على أي حال.

</details>

هذه الملفات يفتحها Moonlight دائمًا: لا يُعرض لها GameNative ولا DroidDeck ولا Winlator أبدًا، أيًّا كان محاكي المنصّة. والصور تعمل كما في أي لعبة: اجلبها، أو انسخ صورًا بالاسم نفسه الذي يحمله الملف إلى `ROMs/downloaded_media/windows/` (راجع [ألعاب Windows وSteam](library.md#windows-and-steam-games)).

**الكتابة في البث.** أثناء لعب لعبة مبثوثة، يعطيك زر **لوحة اللمس** بين أدوات الرفيق لوحة مفاتيح ولوحة تتبّع لها (مع Shizuku): اكتب كلمة مرور أو سطر محادثة، أو حرّك مؤشر الحاسوب، دون لوحة مفاتيح Moonlight التي على الشاشة. راجع [لوحة اللمس](ayn-thor.md#the-deck). وإن كان Moonlight مضبوطًا على التقاط الفأرة، فقد يتجاهل مؤشره مؤشر لوحة اللمس؛ أما وضع الفأرة العادي فيعمل.

> [!TIP]
> **الخروج والعودة.** فعّل **Picture-in-picture** (صورة داخل صورة) في إعدادات Moonlight. عندها يصغّر <kbd>Home</kbd> البث إلى نافذة صغيرة، ويبقى متصلًا بدل أن ينقطع، والضغط على <kbd>A</kbd> على اللعبة في Tandem ([الاستئناف](resume.md)) يعيد فتحها فورًا. ومن دونه، ينهي <kbd>Home</kbd> الاتصال، وعند عودتك يتصل من جديد.

## جلسات على طريقة أجهزة الكونسول

اجعل البث يتصرّف كجهاز كونسول: اختر لعبة، العب، اخرج، ويرتّب الحاسوب كل شيء بنفسه بعدها.

أوامر التحضير السابقة لا تغيّر إلا وضع الشاشة: يبقى سطح المكتب على الشاشة، ويجب تشغيل اللعبة من Steam داخل البث، ولا شيء يغلقها بعد ذلك. والسكربت `tools/streaming/stream-session` في هذا المستودع يحلّ ذلك على حاسوب يعمل بـ Hyprland:

| متى | ما يحدث على الحاسوب |
| --- | --- |
| يبدأ البث | تُنشأ شاشة افتراضية (headless) بدقة 1920×1080 وتُطفأ الشاشة الحقيقية، فلا يُظهر البث إلا اللعبة ولا يظهر شيء في الغرفة. ويُوقَف قفل الخمول والتعتيم وإطفاء الشاشة طوال الجلسة. |
| تُطلب اللعبة | يبدأ Steam في الخلفية إن لم يكن يعمل، ويُطلب منه تشغيل اللعبة كل عشر ثوانٍ إلى أن تظهر عملية اللعبة (فSteam يُسقط الطلب ما دام يبدأ). |
| تنتهي اللعبة، أو تختار **Quit session** في Moonlight | تُغلق اللعبة وSteam، وتعود الشاشة بوضعها المعتاد، وتُزال الشاشة الافتراضية. |
| يُغلق Moonlight ويغيب 90 ثانية | ينهي الحارس (watchdog) الجلسة بالطريقة نفسها. |
| يتعطّل Sunshine | يعيد الحارس الحاسوب إلى حاله ويشغّل Sunshine من جديد. |

الإعداد:

1. انسخ `stream-session` إلى `~/.local/bin/` و`stream-watch.service` إلى `~/.config/systemd/user/`.
2. اكتب `~/.config/stream-session.conf` بشاشتك (وأول أسطر السكربت تسرد كل الإعدادات):

   ```sh
   MON=DP-1
   MON_MODE="3440x1440@144,0x0,1"
   SUNSHINE=sunshine.service
   WEB_USER=your-sunshine-username
   ```

   يغلق الحارس الجلسة المتروكة عبر صفحة الويب الخاصة بـ Sunshine، فضع كلمة مرور تلك الصفحة، وحدها، في `~/.config/sunshine/webui-password` (بالأذونات 600).
3. أعطِ كل لعبة مدخلًا في `apps.json` يشغّل السكربت. الكلمتان بعد `game` هما معرّف اللعبة في Steam واسم ملف `.exe` الخاص بها بلا الامتداد (كما يعرضه `pgrep -af '\.exe'` واللعبة تعمل):

   ```json
   {
     "name": "Some Game",
     "cmd": "stream-session game 123456 SomeGame-Win64-Shipping",
     "auto-detach": "false",
     "prep-cmd": [{ "do": "stream-session start", "undo": "stream-session stop" }]
   }
   ```

   يحتاج Sunshine إلى `~/.local/bin` في مساره: `"env": { "PATH": "$(PATH):$(HOME)/.local/bin" }`.
4. شغّل كل شيء مع جلسة سطح المكتب، في `hyprland.conf`. السطر الأول يعيد الشاشة بعد تعطّل أو إعادة تشغيل في منتصف البث؛ والأخير اختصار لإنهاء الجلسة من لوحة مفاتيح الحاسوب:

   ```ini
   exec-once = stream-session restore
   exec-once = systemctl --user import-environment DISPLAY WAYLAND_DISPLAY HYPRLAND_INSTANCE_SIGNATURE XDG_CURRENT_DESKTOP && systemctl --user restart sunshine.service stream-watch.service
   bind = SUPER CTRL, F12, exec, stream-session stop
   ```

ما فعله السكربت، ومتى، تجده في `~/.local/state/stream-session.log`.

<details>
<summary>حاسوب مقفل</summary>

حين تكون الشاشة مطفأة، تُظهر الجلسة المقفلة شاشة القفل في البث. اكتب كلمة المرور بلوحة مفاتيح Moonlight التي على الشاشة، أو اضبط `UNLOCK=1` في `stream-session.conf`: فيفتح البث قفل الجلسة (hyprlock) ويقفلها من جديد حين ينتهي.

وهذا يُدخل أي شخص يحمل جهازًا مقترنًا إلى الحاسوب دون كلمة المرور، ولذلك يبقى معطّلًا ما لم تطلبه. وبعد إعادة التشغيل، لا بد أن يسجّل أحد الدخول على الحاسوب مرة واحدة: فSunshine يبدأ مع جلسة سطح المكتب.

</details>

> [!NOTE]
> إن شُغّل Sunshine عبر SSH، فلن يجد سطح مكتب يلتقطه، ويتوقّف برسالة «Unable to find display or encoder». شغّله من الجلسة (سطر `exec-once` أعلاه)، أو أعطِ خدمة المستخدم أولًا `WAYLAND_DISPLAY` و`HYPRLAND_INSTANCE_SIGNATURE` الخاصين بالجلسة عبر `systemctl --user set-environment`.

## حين يتقطّع البث

جرّب هذه بالترتيب؛ فكل واحد منها كان سببًا حقيقيًا في الإعداد الذي تصفه هذه الصفحة.

1. **إعدادات Moonlight نفسه.** يبدأ بدقة 720p ومعدّل بيانات منخفض، فيبدو كأن إعدادات الرسوم منخفضة. اضبطه على 1080p و60 FPS وبين 20 و40 Mbps.
2. **إعدادات اللعبة على الحاسوب.** اللعبة المنسوخة من Windows تبدأ بما يكتشفه Proton؛ فراجع قائمة الرسوميات فيها مرة واحدة.
3. **شيء آخر يحجز بطاقة الرسوميات.** `nvidia-smi` يسرد ما يستخدم ذاكرتها. خادم ذكاء اصطناعي محلي تُرك يعمل أخذ هنا 7 من 12 GB، فانخفض معدّل إطارات اللعبة إلى النصف.
4. **Wi-Fi الحاسوب.** كابل من الحاسوب إلى الراوتر هو الحل الذي ينجح دائمًا. وإن كان لا بد أن يبقى الحاسوب على Wi-Fi، فقِس قبل أن تخمّن: رسالة Moonlight عن «الاتصال البطيء بالحاسوب» تعني أن الحزم تصل متأخرة، لا أنها تضيع.

### حاسوب على Wi-Fi 6 خلف راوتر ينظّم دور الإرسال

الإشارة وسرعة الاتصال تبدوان مثاليتين والبث يتقطّع؟ قد يكون هذا هو السبب.

بعض أجهزة الراوتر تطلب من أجهزة Wi-Fi 6 ألّا ترسل متى شاءت، وأن تنتظر حتى يمنحها الراوتر دورها (قاعدة «MU EDCA» في إشارة الراوتر، مع `AIFSN 0`). بطاقة Wi-Fi 6 تطيع؛ وبطاقة Wi-Fi 5 لا تسمع بها أصلًا. والحاسوب الذي يبث يكاد لا يفعل شيئًا سوى الإرسال، فكل حزمة فيديو تنتظر دورها.

**الحل:** إن كان إرسال الحاسوب أسوأ بكثير من استقباله، فاجعله يتصل بنمط Wi-Fi 5. مع NetworkManager وwpa_supplicant (استخدم اسم واجهتك، من `ip link`):

```sh
sudo wpa_cli -i wlan0 set_network 0 disable_he 1 && sudo wpa_cli -i wlan0 reassociate
iw dev wlan0 link    # "VHT-MCS" in the bitrate lines means Wi-Fi 5; "HE-MCS" is Wi-Fi 6
```

يدوم ذلك حتى يعيد Wi-Fi الاتصال. أما `tools/streaming/50-wifi5-uplink` فيفعله مع كل اتصال: اضبط `IFACE` فيه وثبّته بصلاحيات الجذر في `/etc/NetworkManager/dispatcher.d/` بالأذونات 755. ويبقى الاتصال بسرعة مئات الميغابت في الثانية، أكثر بكثير مما يحتاجه البث.

<details>
<summary>كيف تتحقّق، وما قيس هنا</summary>

أرسل تدفّقًا منتظم الإيقاع بين الحاسوب وحاسوب آخر على الشبكة نفسها باستخدام `tools/streaming/udpprobe.py`، في الاتجاهين:

```sh
# على الحاسوب
python3 udpprobe.py serve 47555
# على الحاسوب الآخر: يرسل الحاسوب 40 Mbit/s لمدة 10 ثوانٍ، ثم يرسل هذا الحاسوب
python3 udpprobe.py down PC-ADDRESS 47555 40 10
python3 udpprobe.py up   PC-ADDRESS 47555 40 10
```

يطبع كم تأخّرت الحزم مقارنة بأسرعها. وهذا ما قيس هنا، على راوتر Wi-Fi 6 من مزوّد الإنترنت مع بطاقة MediaTek MT7922 في الحاسوب، والحاسوب في حالة خمول:

| المُرسِل | التأخير المعتاد | الحزم المتأخرة أكثر من 16 ms | التوقّفات فوق 30 ms خلال 10 ثوانٍ | الأسوأ |
| --- | --- | --- | --- | --- |
| الحاسوب متصلًا بنمط Wi-Fi 6 | من 8.5 إلى 9.5 ms | من 18 إلى 23 % | من 31 إلى 52 | من 320 إلى 710 ms |
| الحاسوب متصلًا بنمط Wi-Fi 5 | من 2.6 إلى 3.0 ms | من 2 إلى 4 % | من 4 إلى 9 | من 37 إلى 81 ms |
| حاسوب محمول ببطاقة Wi-Fi 5 | من 1.7 إلى 2.5 ms | من 1 إلى 4 % | من 2 إلى 11 | من 36 إلى 90 ms |

</details>

<details>
<summary>إصلاحان أصغر على البطاقة نفسها، والقنوات المزدحمة</summary>

- **توفير طاقة PCIe.** `options mt7921e disable_aspm=Y` في `/etc/modprobe.d/mt7921e.conf`، ثم إعادة تشغيل. قبله، كان متوسط زمن ping إلى الراوتر تحت الحمل بين 70 و110 ms؛ وبعده بين 15 و18 ms.
- **توفير طاقة Wi-Fi.** `nmcli connection modify "<network>" 802-11-wireless.powersave 2`.

القناة المزدحمة (شبكات جيران كثيرة على قناتك) تضيف ما بين 30 و60 ms من التذبذب لكل الأجهزة، وليس في يد الحاسوب إصلاحها؛ والكابل يُخرج الحاسوب منها.

</details>

### أمور أخرى صادفناها

- **نافذة Steam ترمش أو صفحاته لا تُحمَّل أبدًا أثناء البث.** حين لا تكون هناك إلا شاشة افتراضية، كان متصفّح Steam المدمج يُعاد تشغيله كل عشر ثوانٍ. ولهذا يشغّل `stream-session` برنامج Steam مع `-cef-disable-gpu`.
- **اللعبة تُغلق حين يعيد ذراع التحكّم الاتصال.** إحدى الألعاب كانت تتعطّل في كل مرة يعيد فيها Moonlight الاتصال. ومع تفعيل «صورة داخل صورة» لا يقطع <kbd>Home</kbd> الاتصال بعد الآن، فتتجنّب ذلك.
- في صفحة الويب الخاصة بـ Sunshine صفحة **Troubleshooting** فيها سجلّه؛ والالتقاط أو الترميز الفاشل يظهر هناك أولًا.
