<div dir="rtl">

# أنا فين؟ — موقعك بالـGPS على لوحة الأوتوكاد

تطبيق أندرويد محلي ومجاني ومفتوح المصدر يساعدك تعرف مكانك على لوحة مشروع (أوتوكاد) وانت واقف في الموقع: تفتح اللوحة من ملفات موبايلك جوّه التطبيق — اللوحة تُعالج على الجهاز ولا تُرفع لأي مكان أبدًا — وتدوس «مكاني»، فتظهر نقطة موقعك بالـGPS على اللوحة نفسها، مع دائرة توضح دقة الـGPS، وتتحرك معاك وانت ماشي.

<p>
  <img src="docs/screenshots/main-ar.png" width="240" alt="الشاشة الرئيسية">
  <img src="docs/screenshots/layers-ar.png" width="240" alt="لوحة الطبقات">
  <img src="docs/screenshots/compass-ar.png" width="240" alt="وضع البوصلة">
</p>

اللقطات من محاكي ولوحة عينة اصطناعية، مش من مشروع حقيقي.

## التثبيت والتحديث

- نزّل أحدث ملف APK من صفحة [Releases](https://github.com/ahmedgamalfawzyabdelaziz/site-drawing-gps/releases) وثبّته (أندرويد 8 أو أحدث). التثبيت من خارج المتجر هيطلب سماح بالتثبيت من المتصفح أو مدير الملفات مرة واحدة.
- كل إصدار معاه ملف `.sha256` للتحقق من بصمة الملف قبل التثبيت.
- التطبيق بيتحقق من التحديثات عند الفتح ويعرض شريط جوه التطبيق لو في نسخة أحدث، وبيتحقق إجباريًا من بصمة SHA-256 ومن تطابق شهادة التوقيع قبل التثبيت. التثبيت فوق النسخة القديمة بيحافظ على المعايرة والإعدادات.
- إذن الموقع الدقيق مطلوب عشان نقطة الـGPS؛ بيتطلب مرة واحدة بس.

</div>

A local Android app that shows where you are on a project (AutoCAD) drawing while you are on site: open the drawing from your phone files inside the app — it is processed on-device and never uploaded — tap "Locate me", and your GPS position appears on the drawing itself, with an accuracy circle, moving as you walk.

## الفكرة — How it works

اللوحة لوحدها غالبًا مش مربوطة بالـGPS؛ إحداثياتها داخل المشروع. فبنربطها بالأرض مرة واحدة بالمعايرة:

1. افتح اللوحة DWG أو DXF أو PDF أو صورة (PNG/JPG/WebP) من منتقي ملفات الجهاز. الـDWG يتحول داخل التطبيق نفسه بمحرك LibreDWG المدمج، من غير إنترنت؛ لو فشل، صدّره DXF من الأوتوكاد بـ`SAVEAS`.
2. عايرها بـ3 نقط معروفة: تقف عند كل نقطة وتسجل موقعك بالـGPS، أو تكتب إحداثياتها من خرائط جوجل. الأداة تحسب اتجاه الشمال ومقياس الرسم والتحويل بين GPS واللوحة.
3. لو اللوحة مرسومة أصلًا على إحداثيات مساحية حقيقية (زي شبكة محلية مربوطة بنظام إحداثيات معروف)، المعايرة ممكن تُشتق من نظام الإحداثيات نفسه، ونقطة تحقق واحدة معروفة على الأرض تكفي للتأكد من الانطباق.
4. بعد كده زر «حدّد مكاني» يعرض نقطتك على اللوحة، مع مطابقة بصرية بطبقة قمر صناعي وزر يفتح نفس الإحداثي في Google Maps.

The drawing alone is usually not tied to GPS; its coordinates are local to the project. So it is georeferenced once, by calibration:

1. Open a DWG, DXF, PDF, or image (PNG/JPG/WebP) drawing from the device file picker. DWG is converted inside the app by the bundled LibreDWG engine, with no internet; if that fails, export DXF from AutoCAD with `SAVEAS`.
2. Calibrate with 3 known points: stand at each point and record your GPS position, or type its coordinates from Google Maps. The tool computes north direction, drawing scale, and the GPS-to-drawing transform.
3. If the drawing is already drawn on real survey coordinates (for example a local grid tied to a known coordinate system), the calibration can be derived from that coordinate system itself, and one known ground check point is enough to confirm the fit.
4. After that, "Locate me" shows your point on the drawing, with a satellite-layer visual match and a button that opens the same coordinate in Google Maps.

## حدود الدقة — Accuracy limits

- دقة GPS الموبايل عادة **3 إلى 10 أمتار** في الأماكن المفتوحة، وأضعف داخل المباني أو جنب مباني عالية.
- الأداة تعرّفك انت عند أي مبنى أو جزء من الموقع، وهي **مش بديل عن جهاز مساحة أو GPS احترافي RTK**، ولا تُستخدم وحدها في توقيع نقاط الحفر أو الشغل اللي محتاج دقة سنتيمترات.
- قبل الاعتماد على أي لوحة، اتحقق بنقطة معروفة واحدة على الأقل (ركن مبنى واضح أو مركز دوار)، ونقطتين متباعدتين أحسن للتحقق من الإزاحة والدوران والمقياس معًا.

- Phone GPS accuracy is typically **3 to 10 metres** in the open, and weaker indoors or next to tall buildings.
- The tool tells you which building or part of the site you are at; it is **not a replacement for a total station or RTK GPS**, and must not be used alone for setting out excavation or works that need centimetre accuracy.
- Before relying on any drawing, verify with at least one known ground point (a clear building corner or roundabout centre); two distant points are better, to check shift, rotation, and scale together.

## الخصوصية — Privacy

اللوحات والمعايرة وموقعك بيفضلوا على جهازك؛ التطبيق لا يرفع
لوحات ولا يسجل إحداثياتك. الحاجة الوحيدة اللي بتستخدم الإنترنت
باختيارك: صور القمر الصناعي (المزوّد بيشوف منطقة الصور المطلوبة
تقريبيًا) وفحص التحديثات من GitHub. مشروع مستقل، مش تابع لأي
شركة خرائط أو برامج كاد ولا معتمد منها.

Drawings, calibration, and your location stay on your device. The
app never uploads drawings and does not record your coordinates.
The only network use, both at your choice, is satellite imagery
(the provider sees the approximate area requested) and the GitHub
update check. An independent project, not affiliated with or
endorsed by any mapping or CAD company.

## الإمكانيات — Features

- عارض لوحات: تحريك/زوم باللمس، طبقات تشغيل/إطفاء وبحث، نصوص وبلوكات.
- قياس مسافة ومساحة مع التقاط أركان ومراكز، وقراءة إحداثيات أي نقطة
  (لوحة + حزام أحمر + خط عرض/طول)، واستخراج نقاط وتصديرها CSV.
- GPS حي فقط (مش آخر موقع معروف) مع دقة وعمر تحديث ظاهرين دايمًا،
  تتبع أثناء المشي، وسهم اتجاه لو موقعك بره الشاشة أو بره حدود
  اللوحة. وضع بوصلة اختياري يلف اللوحة مع اتجاهك (الافتراضي شمال
  ثابت؛ بوصلة الموبايل بتغلط قرب الحديد والتسليح).
- قمر صناعي Esri اختياري بمنزلق شفافية: بيحتاج إنترنت أول مرة
  تشوف حتة، والصور اللي شفتها بتتحفظ على الجهاز فتتفتح بعد كده
  من غير نت. وزر يفتح نفس الإحداثي في خرائط خارجية.
- ربط بمعايرة 3 نقط أو بشبكة الحزام الأحمر المصري EPSG:22992 مع
  تحويل datum رسمي، ونقطة تحقق ميدانية محفوظة.
- الملفات تفضل على جهازك؛ لا رفع لأي خادم.

بناء التطبيق: `./gradlew assembleRelease` (يحتاج Android SDK وJDK 17؛ أول بناء ينزّل محرك LibreDWG المثبّت ويتحقق من بصمته). اختبارات الوحدة: `./gradlew testDebugUnitTest`. تقييم المكتبات والتراخيص في
[docs/libraries.md](docs/libraries.md)، ومراجعة الكود في
[docs/review-v0.1.0.md](docs/review-v0.1.0.md)، والمعمارية في
[docs/architecture.md](docs/architecture.md).

An on-site Android app: CAD viewer with layers, measuring
with snapping, coordinate readout/extraction to CSV, live GPS with
accuracy circle, optional satellite matching, 3-point calibration or
Egyptian Red Belt (EPSG:22992) grid tying with official datum shift,
and field check points. Drawings are opened from device storage and
never uploaded. Build with `./gradlew assembleRelease` (Android SDK +
JDK 17; first build downloads the pinned LibreDWG engine and verifies
its checksum). 

## الترخيص — License

المشروع مرخّص تحت **GPL-3.0-or-later** (انظر [LICENSE](LICENSE) و[NOTICE](NOTICE))، لأن محرك قراءة DWG المدمج (LibreDWG) نفسه GPL-3.0.

Licensed under **GPL-3.0-or-later** (see [LICENSE](LICENSE) and
[NOTICE](NOTICE)), because the bundled DWG engine (LibreDWG) is
GPL-3.0.
