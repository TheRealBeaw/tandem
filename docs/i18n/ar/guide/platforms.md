# المنصّات والمحاكيات

أي المنصّات يعرفها Tandem، وأي المحاكيات يشغّلها، وكيف تضيف ما تريد بتعديل `platforms.json`: بلا إعادة بناء ولا تحديث للتطبيق، عدّل ملفًا وأعد البحث فقط.

## ما يأتي جاهزًا

يعرف Tandem منذ البداية 104 منصّات، ويعرض لكل منها ما يناسبها من المحاكيات المثبّتة. وهذه أشهرها:

| المنصّة | أسماء المجلدات | أهم أنواع الملفات | المحاكيات |
| --- | --- | --- | --- |
| Nintendo 3DS | `n3ds`، `3ds` | `.3ds` `.cia` `.cci` `.cxi` `.3dsx` `.zcci` | Azahar، RetroArch (Citra) |
| Nintendo DS | `nds` | `.nds` `.dsi` `.zip` `.7z` | melonDS Dual، melonDS، DraStic، RetroArch |
| Nintendo Switch | `switch` | `.nsp` `.xci` `.nca` `.nro`، وحزم Peanuts بصيغة `.nup` التي ليس بجانبها ملف اللعبة المستخرج (dump) | Eden Duo، Eden، Peanuts Native (الألعاب التي بناها)، Asterwake (انظر [ألعاب Switch](switch.md)) |
| Nintendo Switch 2 | `switch2` | حزم Banana Native بصيغة `.nup` والنسخ المستخرجة غير المحزومة | Banana Native، Asterwake (انظر [ألعاب Switch](switch.md)) |
| Nintendo Wii U | `wiiu` | `.wux` `.wud` `.wua` `.rpx` `.wuhb` | Cemu |
| Wii، GameCube | `wii`، `gc` | `.iso` `.rvz` `.wbfs` `.gcz` | Dolphin، RetroArch |
| Nintendo 64 | `n64` | `.n64` `.z64` `.v64` `.zip` | RetroArch (Mupen64Plus-Next، ParaLLEl)، Mupen64Plus FZ |
| NES، SNES | `nes`، `snes` | `.nes` `.sfc` `.smc` `.zip` | RetroArch (FCEUmm، Nestopia، Mesen، Snes9x، bsnes) |
| Game Boy، Color، Advance | `gb`، `gbc`، `gba` | `.gb` `.gbc` `.gba` `.zip` `.7z` | RetroArch (Gambatte، SameBoy، mGBA، gpSP) |
| PlayStation | `psx`، `ps1` | `.cue` `.chd` `.pbp` `.m3u` `.iso` | DuckStation، RetroArch، ARMSX1 |
| PlayStation 2 | `ps2` | `.iso` `.chd` `.cso` | ARMSX2، NetherSX2 |
| PSP | `psp` | `.iso` `.cso` `.chd` `.pbp` | PPSSPP |
| PS Vita | `psvita`، `vita` | `.dpt` `.psvita` | Vita3K، ونسخ أندرويد أصلية من ألعاب Vita للألعاب التي تشغّلها |
| PlayStation 4 | `ps4` | ملفات اختصار `.ps4` من سطر واحد، انظر [ألعاب PS4](#ps4-games) | Bachata S4 |
| Genesis، Master System، Game Gear | `genesis`، `megadrive`، `mastersystem`، `gamegear` | `.md` `.gen` `.sms` `.gg` `.zip` | RetroArch (Genesis Plus GX، PicoDrive) |
| Saturn، Dreamcast | `saturn`، `dreamcast` | `.chd` `.cue` `.gdi` `.cdi` | Yaba Sanshiro، Flycast، Redream، RetroArch |
| Arcade، Neo Geo | `arcade`، `mame`، `fbneo`، `neogeo` | `.zip` `.7z` `.chd` | RetroArch (FinalBurn Neo، MAME)، MAME4droid |
| Windows | `windows`، `pc`، `steam` | `.steam` `.epic` `.pcgame` `.desktop` وغيرها من الاختصارات؛ و`.moonlight` لـ[الألعاب المبثوثة](streaming.md)؛ والألعاب المثبّتة في DroidDeck أو GameNative تنضمّ وحدها ([كيف](library.md#games-installed-in-droiddeck-and-gamenative)) | GameNative، DroidDeck، Winlator، Moonlight (للألعاب المبثوثة فقط) |
| DOS، ScummVM | `dos`، `scummvm` | `.zip` `.dosz` `.exe` `.scummvm` | DOSBox Pure، ScummVM |

لا تظهر المنصّة إلا إن كان في مجلدها لعبة واحدة على الأقل. وملف [`platforms.json`](../../../../app/src/main/assets/platforms.json) المدمج يذكر كل منصّة وكل اسم مجلد وكل نوع ملف. وألعاب الحاسوب ملفات اختصار؛ تشرحها [ألعاب Windows وSteam](library.md#windows-and-steam-games).

### ألعاب PS4

تبقى ألعاب PS4 مثبّتة في التطبيق الذي يشغّلها؛ ويكفي Tandem ملف نصي صغير لكل لعبة في `ROMs/ps4`، فيه معرّف اللعبة (title ID):

```
[ps4_title_id] CUSA04943
```

ملف `.ps4` يفتح اللعبة في Bachata S4. سمِّ الملف باسم اللعبة (`The Last Guardian.ps4`) فتُجلب صورها وتفاصيلها (الوصف والأنواع والسنة) كأي لعبة أخرى. ويطابق ScreenScraper المعرّف أيضًا، فحتى ملف اسمه `CUSA04943.ps4` فقط قد يُعثر عليه هناك. وإن نزّلت قاعدة بيانات LaunchBox قبل إضافة ألعاب PS4، يعيد Tandem تنزيلها وفيها بيانات PS4 عند أول اتصال بـ Wi-Fi، ويكمل أوصافها.

## شاشة المنصّات والمحاكيات

هنا تختار محاكي كل منصّة، وتفعّل المنصّات أو تعطّلها، وتضيف المجلدات، دون أن تلمس أي ملف.

**الإعدادات › المكتبة والصور › المنصّات والمحاكيات** تعرض كل منصّة يعرفها Tandem في شبكة من المربعات، في كل منها صورة المنصّة (من حزمة أيقوناتك، كما في الرئيسية، أو رسم Tandem للجهاز)، واسمها، وعدد ألعابها، وبجانب العدد أيقونة المحاكي الذي يشغّلها. وفي زاوية المربع **بلا محاكي** أو **معطّلة** أو **السفلية** حين ينطبق ذلك.

- **التبويبات.** ثلاثة تبويبات في الأعلى تفرزها، ولكل منها عدد: **في مكتبتك** (المنصّات التي فيها ألعاب)، و**المعطّلة**، و**منصّات أخرى** (لم تُكتشف لها ألعاب بعد؛ أضف مجلدًا لتبدأ). و<kbd>L1</kbd> / <kbd>R1</kbd> ينقلانك بين التبويبات.
- **الترتيب.** المنصّات الأكثر ألعابًا أولًا؛ وما تساوى منها يُرتّب حسب الشركة المصنّعة، فتجتمع منصّات الشركة الواحدة معًا.
- **البحث.** <kbd>X</kbd> (أو خانة البحث) يبحث بالاسم أو الاسم المختصر أو الشركة: «sega»، «gba»، «Sony».

![المنصّات والمحاكيات: خانة بحث وتبويبات «في مكتبتك» و«المعطّلة» و«منصّات أخرى» بأعدادها، فوق شبكة من مربعات المنصّات (3DS وDS وSwitch والحاسوب وWii U، ثم Game Boy وGBA وGBC وVita)، لكل منها صورتها واسمها وعدد ألعابها وأيقونة محاكيها.](../../site/assets/screenshots/guide/systems-emulators.webp "المنصّات والمحاكيات")

<kbd>A</kbd> على منصّة يفتح صفحتها، وصورتها فوق صورتها البارزة:

| الجزء | ما يفعله |
| --- | --- |
| إظهار في المكتبة | مفتاح: مفعّل (الافتراضي) أو معطّل. المنصّة المعطّلة تختفي من المكتبة بألعابها كلها، وتنتظر تحت **المعطّلة** حتى تعيد تفعيلها |
| المحاكيات | كل محاكي يستطيع تشغيل المنصّة، في بطاقات بأيقونات تطبيقاتها، والمثبّتة أولًا: **الافتراضي** (عليه علامة) على المحاكي قيد الاستخدام، و**مثبّت** على غيره (<kbd>A</kbd> يجعله الافتراضي)، و**احصل عليه** على غير المثبّت (يفتح Obtainium لإصدار على GitHub إن كان عندك، وإلا فمتجر Play) |
| تبدأ الألعاب على | **الشاشة العلوية** (الافتراضي) أو **الشاشة السفلية**، بطاقتان برسم صغير للشاشتين، لألعاب هذه المنصّة. وخيار **تبدأ على** الخاص باللعبة (<kbd>Y</kbd> › **تعديل اللعبة** › **التشغيل**) هو الذي يُعتمد |
| الشاشة السفلية أثناء اللعب | ما تعرضه الشاشة السفلية وألعاب هذه المنصّة تعمل، بطاقة لكل خيار: صورة اللعبة، رفيق Tandem، شاشة مطفأة، اتركها للمحاكي (ولوحة اللمس لألعاب الحاسوب). تتبع **الإعدادات › الشاشتان › أثناء اللعب** حتى تختار؛ وافتراضي 3DS وDS هو «اتركها للمحاكي» |
| المجلدات | مجلدات المنصّة الموجودة، في بطاقات: **مدمج** للأسماء المعتادة، و**مُضاف** على مجلد أضفته (<kbd>A</kbd> يُخرجه، مع إمكانية التراجع). والأسماء المعتادة غير الموجودة بعد تجتمع في بطاقة واحدة: **يبحث أيضًا في** |
| أضف مجلدًا… | يختار مجلدًا آخر لا يحوي إلا ألعاب هذه المنصّة، في أي مكان على الجهاز أو بطاقة SD |

<kbd>B</kbd> يعيدك إلى المربع الذي فتحته (في تبويبه الجديد، إن كنت قد عطّلت المنصّة للتو). ومع شاشة واحدة فقط، يختفي «تبدأ الألعاب على» و«الشاشة السفلية أثناء اللعب».

ويمكن للعبة أن تستخدم محاكيًا غير محاكي منصّتها: <kbd>Y</kbd> عليها › **تعديل اللعبة** › **التشغيل** › **المحاكي**.

![صفحة Nintendo DS: صورة المنصّة وشركتها وعدد ألعابها مع مفتاح «إظهار في المكتبة»، ثم المحاكيات أربعة في كل صف بأيقونات تطبيقاتها: melonDS Dual عليه علامة الافتراضي، وغيره عليه «مثبّت»، وmelonDS وDraStic عليهما «احصل عليه».](../../site/assets/screenshots/guide/system-page.webp "صفحة منصّة")

## استخدام platforms.json الخاص بك

لكل ما لا تستطيعه شاشة المنصّات والمحاكيات (منصّة جديدة، أو محاكي لا يعرفه Tandem بعد، أو أنواع ملفات أخرى)، يمكنك أن تعطي Tandem قائمتك الخاصة. بلا إعادة بناء ولا تحديث للتطبيق. القائمة المدمجة هي [`app/src/main/assets/platforms.json`](../../../../app/src/main/assets/platforms.json). ولتغييرها:

1. انسخ ذلك الملف إلى `ROMs/tandem/platforms.json` على جهازك.
2. عدّله: أضف منصّة، أو أضف محاكيًا، أو غيّر اسم مجلد.
3. في Tandem: **الإعدادات › المكتبة والصور › إعادة البحث عن الألعاب**.

> [!IMPORTANT]
> متى وُجد `ROMs/tandem/platforms.json` استخدمه Tandem بدل القائمة المدمجة، كليًّا. ابدأ من نسخة من الملف المدمج، فتحتفظ بالمنصّات التي لم تقصد تغييرها.

> [!TIP]
> إن لم يعرض Tandem أي منصّة بعد تعديل، ففي الملف على الأرجح خطأ في صياغة JSON، كفاصلة ناقصة. الصقه في أي أداة تحقّق من JSON لتجد السطر.

## الصيغة

الملف كائن واحد فيه قائمة `platforms`. كل مدخل منصّة، مع المحاكيات التي تشغّلها:

<details>
<summary>مثال كامل لمدخل (GBA مع RetroArch)</summary>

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

### حقول المنصّة

| الحقل | إلزامي | المعنى |
| --- | --- | --- |
| `id` | نعم | اسم قصير فريد بأحرف صغيرة. هو جزء من هوية كل لعبة (`gba/Some Game.gba`)، فتغييره لاحقًا يُنسي Tandem المفضّلة ووقت اللعب لتلك المنصّة. |
| `name` | نعم | الاسم الكامل، يظهر على بطاقات المنصّات والشاشة السفلية. |
| `short` | لا | بضعة أحرف للمربعات والشارات، مثل `GBA`. افتراضيًا هو `name`. |
| `folders` | لا | أسماء المجلدات التي تعني هذه المنصّة في أي مجلد ألعاب (تُطابَق بمرونة، انظر [كيف تُكتشف الألعاب](library.md#how-games-are-found)). افتراضيًا هو `id`. والمسار الكامل يُعدّ مجلدًا إضافيًا قائمًا بذاته. |
| `extensions` | نعم | امتدادات الملفات التي تُعدّ ألعابًا، دون النقطة. لا فرق بين الأحرف الكبيرة والصغيرة. |
| `skipDirs` | لا | أسماء مجلدات فرعية تُتجاهل، لبيانات المحاكي المحفوظة بجانب الألعاب. |
| `art` | لا | أسماء المجلدات تحت `ROMs/downloaded_media/` التي تؤخذ منها الصور. افتراضيًا هو `id`. والجلب يحفظ في أولها. |
| `aliases` | لا | أسماء أخرى للمنصّة، لمطابقة ملفات منصّات Cocoon وDaijisho وصور حزم السمات (`3ds` لـ `n3ds`). |
| `players` | نعم | المحاكيات التي تستطيع تشغيل هذه المنصّة. أولها هو الافتراضي. |

### حقول المحاكي

كل مدخل في `players` يصف كيف يُشغَّل محاكي واحد.

| الحقل | إلزامي | المعنى |
| --- | --- | --- |
| `name` | لا | يظهر في قائمة اللعبة. افتراضيًا هو اسم الحزمة. |
| `component` | نعم | نشاط (activity) المحاكي، بصيغة `package/full.activity.Name`. |
| `action` | لا | إجراء الـintent. افتراضيًا هو `android.intent.action.VIEW`. |
| `game` | لا | كيف تُسلَّم اللعبة؛ انظر أدناه. افتراضيًا هو `data`. |
| `extras` | لا | قيم إضافية تُرسل مع الـintent. تحتفظ بنوعها في JSON: نص، أو قائمة (تُرسل مصفوفة نصوص)، أو `true`/`false`، أو رقم. والرقم المأخوذ من قالب يُكتب `{"int": "{file.id}"}` (وكذلك `long` و`float` و`bool` و`uri` و`string`). أضف `"optional": true` إلى ذلك الكائن ليُحذف هذا الحقل الإضافي حين يخلو الملف من سطر `[name]` الذي يقرؤه `{tags.<name>}` (مثل `game_source` في DroidDeck). |
| `extensions` | لا | امتدادات الملفات التي يفتحها هذا المحاكي. ملفات المنصّة الأخرى تذهب إلى محاكياتها الأخرى، ولا تعرضه قائمة اللعبة إلا لهذه. DroidDeck يذكر `steam` و`steamappid` وامتدادات متاجره (`epic` و`gog` و`amazon` و`xbox`…). |
| `own` | لا | `true`: الملفات في `extensions` لهذا المحاكي وحده. لا يُستخدم لها أي محاكي آخر للمنصّة ولا يُعرض، أيًّا كان الافتراضي. Moonlight يملك `moonlight`. |
| `firstDisc` | لا | `true`: هذا المحاكي لا يستطيع فتح قائمة `.m3u` للعبة متعددة الأقراص (التي تصله مستندًا مشاركًا)، فيعطيه Tandem القرص 1 وتبدّل الأقراص من قائمته هو. Dolphin وARMSX2 وNetherSX2 فيها هذا الحقل. انظر [الألعاب متعددة الأقراص](library.md#multi-disc-games). |
| `data`، `type` | لا | قوالب لبيانات الـintent ونوع MIME، للمحاكيات التي تريد شيئًا غير ملف اللعبة (`gamenative://run?appid={file.id}` مثلًا). |
| `categories` | لا | فئات intent تُضاف. |
| `byExtension` | لا | تغييرات لنوع واحد من الملفات: كائن لكل امتداد (أو `dir` للألعاب التي هي مجلدات) فيه `action` أو `game` أو `data` أو `extras` الخاصة به. يستخدمه GameNative ليرسل `game_source` حسب الامتداد. |
| `store` | لا | من أين تحصل على المحاكي. صفحة إصدارات على GitHub تُفتح في Obtainium إن كان مثبّتًا؛ وإلا ففي متجر Play. |
| `note` | لا | ملاحظة لمن يعدّل الملف؛ يتجاهلها Tandem. |

> [!TIP]
> `{"core": "mgba"}` اختصار لـ RetroArch (`com.retroarch.aarch64`) مع تلك النواة؛ وأضف `"package"` لنسخة أخرى من RetroArch. ويُقبل أيضًا كائن `"launch"` واحد بدل `players`.

يأخذ حقل `game` إحدى هذه الصيغ:

| القيمة | ما يستلمه المحاكي |
| --- | --- |
| `data` | رابط محتوى إلى اللعبة بوصفه بيانات الـintent. معظم المحاكيات المستقلة. |
| `extra-uri:<key>` | رابط المحتوى نفسه، في الحقل الإضافي (extra) المسمّى `<key>`. |
| `extra-path:<key>` | مسار الملف العادي، في الحقل الإضافي المسمّى `<key>`. هكذا يعمل RetroArch. |
| `data-file` | رابط `file://` بوصفه بيانات الـintent. |
| `none` | لا شيء: تذهب اللعبة بدلًا من ذلك في `extras` أو `data` عبر القوالب (Vita3K وGameNative وDroidDeck). |

<details>
<summary>القوالب التي تستخدمها في extras وdata وtype</summary>

`{file.path}`، و`{file.uri}` (رابط مشارك)، و`{file.fileuri}`، و`{file.name}`، و`{file.stem}`، و`{file.ext}`، و`{file.dir}`، و`{file.mime}`، و`{file.id}` (المعرّف داخل ملف اختصار صغير، مثل `.dpt` لـ Vita أو `.steam` للحاسوب)، و`{file.text}` (سطره الأول)، و`{tags.<name>}` (سطر `[name] value` فيه؛ وإن لم يوجد، فمعرّف الملف: `{tags.gamenative}` في GameNative و`{tags.droiddeck}` في DroidDeck يقرآن ملفات Tandem الخاصة بألعابهما، ومعرّف أي اختصار)، و`{storage}` و`{roms}` و`{package}`.

</details>

<details>
<summary>لماذا تحتاج روابط المحتوى مجلد ألعاب مختارًا</summary>

يشير رابط المحتوى إلى داخل مجلد الألعاب الذي اخترته (في أول تشغيل، أو في **الإعدادات › المكتبة والصور › مجلدات الألعاب**)، ويمنح Tandem المحاكي إذن الوصول إلى ذلك الملف وحده. لهذا تهمّ خطوة الإعداد الثانية للمحاكيات التي تستخدم `data` أو `extra-uri`.

</details>

## العثور على component وaction لمحاكي

معظم مشاريع المحاكيات توثّق كيف تشغّلها الواجهات؛ ابحث في وثائقها عن «frontend» أو «intent» أو «ES-DE». وإعدادات ES-DE نفسها (ملفا `es_find_rules.xml` و`es_systems.xml` لـ Android) تذكر النشاط والإجراء لكثير من المحاكيات، وتُنقل مباشرة:

| في ES-DE | في `platforms.json` |
| --- | --- |
| مدخل `package/activity` الخاص بالمحاكي في `es_find_rules.xml` | `component` |
| `%ACTION%=…` | `action` |
| `%DATA%=%ROMSAF%` | `"game": "data"` |
| `%EXTRA_key%=%ROM%` (مسار ملف) | `"game": "extra-path:key"` |
| `%EXTRA_key%=%ROMSAF%` (رابط محتوى) | `"game": "extra-uri:key"` |
| أي `%EXTRA_key%=value` آخر | مدخل في `extras` |

<details>
<summary>عرض أنشطة تطبيق من حاسوب عبر adb</summary>

```sh
adb shell cmd package resolve-activity --brief -a android.intent.action.VIEW <package>
adb shell dumpsys package <package> | grep -i activity
```

</details>

## عدة محاكيات لمنصّة واحدة

أضف مدخلات أخرى إلى `players`. أولها هو الافتراضي، وأي لعبة تستطيع استخدام غيره من قائمتها (<kbd>Y</kbd> › **تعديل اللعبة** › **التشغيل** › **المحاكي**). مثلًا، لتعرض mGBA المستقل إلى جانب RetroArch لـ GBA، أضفه محاكيًا ثانيًا.

## شارك ما نجح معك

إن نجحت في تشغيل محاكٍ، فشارك ما فعلته من فضلك: افتح [طلب محاكي جديد](https://github.com/ZahakJ/tandem/issues/new?template=new_emulator.yml) فيه مدخلك، أو طلب دمج (pull request) يضيفه إلى الملف المدمج.
