# سناب إندكس (SnapIndex): البحث في لقطات الشاشة

> **بحث OCR فوري دون اتصال، شرائح ذكية قابلة للتنفيذ واسترجاع منظم للقطات شاشتك — بلا إعلانات، بلا تضخم LLM، وبلا جدار تسجيل دخول.**

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

SnapIndex هو تطبيق Android أصلي بلغة Kotlin + Jetpack Compose مصمم بهوية **Editorial Index Card Deck** (`io.appfactory.snapindex`). بُني بأسطح فاتحة دافئة (ورق الصحف) وداكنة (غرفة الطباعة)، وشرائح كيانات بألوان النعناع والنيلي الكهربائي، وفيزياء سحب للأرشفة، وخطوط مفتوحة المصدر مدمجة (Instrument Serif وNewsreader وIBM Plex Sans وJetBrains Mono)، ويفتح مباشرة على مجموعة لقطات الشاشة وشريط البحث — معزولاً بدقة على مجلد Screenshots فقط لتبقى صور الكاميرا مرتبة.

---

## القدرات الرئيسية: Free مقابل Pro على الجهاز

يفهرس SnapIndex لقطات شاشتك محليًا في المستوى Free، ويتضمن مبدلاً عمليًا أثناء التشغيل `Free <-> Pro Preview` في **الإعدادات** لتتمكن من تقييم كل قدرة دون أي جدار دفع.

| القدرة | المستوى Free | المستوى Pro على الجهاز |
| :--- | :--- | :--- |
| **فهرسة OCR التراكمية دون اتصال وQR** | مفهرس محلي سريع (Tesseract 5 + ZXing في `foss`؛ ML Kit مدمج في `play`) | مشمول |
| **البحث في النصوص الكاملة والتصنيف التلقائي** | بحث فوري عبر Room **FTS5** في **الإيصالات**، **الرموز والتذاكر**، **المحادثات**، **الروابط**، **الميمز** و**أخرى** | مشمول + **البحث الدلالي على الجهاز** (فهرس جيب تمام خفيف بـ 128 بُعدًا للمفاهيم والثلاثيات مع أسباب المطابقة) |
| **شرائح الكيانات الذكية القابلة للتنفيذ** | نسخ بنقرة واحدة لرموز OTP والعروض وأرقام التتبع؛ الانضمام إلى Wi-Fi QR؛ فتح الروابط والهاتف والبريد والتواريخ | مشمول |
| **تنظيم المجموعة والأرشيف** | سحب لمسي للأرشفة مع عناصر تحكم سهلة للاستعادة والحذف (تبقى الصور الأصلية دون مساس) | **قواعد التنظيف الذكي التلقائي** (تؤرشف إدخالات 2FA المؤقتة والتتبع والركن بعد 7 أو 30 يومًا) |
| **استخراج الإيصالات والمصاريف** | عرض مصنف لفئة `Receipts` | محلل منظم لـ **التاجر والتاريخ والضريبة والإجمالي والعملة** + تصدير بنقرة واحدة إلى **CSV** و**Markdown** |
| **حماية لقطات الشاشة الحساسة** | تخزين صارم على الجهاز | **خزنة خاصة مقفلة بالبصمة** (تخفي البطاقات المحفوظة من المجموعة والبحث والأداة والتصدير) |

---

## ضمان الخصوصية وعزل النسخ

يفرض SnapIndex فصلاً صارمًا وقت الترجمة بين نسختي المنتج `foss` و`play`:

| الضمان | نسخة `foss` (F-Droid / IzzyOnDroid / GitHub) | نسخة `play` (Google Play) |
| :--- | :--- | :--- |
| **الوصول إلى الإنترنت / الشبكة** | لا يوجد إذن `INTERNET` أو `ACCESS_NETWORK_STATE` في ملف البيان المدمج؛ دون اتصال 100% | يتم دمج `INTERNET` تعديًا عبر Identity Platform Auth Tenant وقاعدة بيانات Firestore المسماة المعزولة (`snapindex-screenshot-vault`) للمزامنة السحابية الاختيارية فقط |
| **التحليلات والإعلانات والمتتبعات** | بلا إعلانات، بلا تحليلات، بلا قياس عن بُعد | بلا إعلانات، بلا حزم SDK إعلانية خارجية |
| **الثنائيات المملوكة / GMS** | بلا Play Services، بلا Firebase، بلا ML Kit (يستخدم Apache-2.0 Tesseract 5 + ZXing) | ML Kit Text Recognition v2 وML Kit Barcode Scanning وCredential Manager وFirebase Auth المدمجة حصريًا ضمن `src/play/` |
| **النسخ الاحتياطي والاستعادة** | نسخ احتياطي واستعادة JSON محمول في كل من `foss` و`play` | نسخ احتياطي واستعادة JSON محمول + نسخ احتياطي سحابي مشفر اختياري |

---

## قدرات Android الأصلية الفائقة

- **أداة الشاشة الرئيسية Jetpack Glance (`SnapIndexWidget`)**: تثبِّت بطاقة الصعود النشطة أو تذكرة QR أو القسيمة كبطاقة فهرسة على شاشتك الرئيسية مع شريط `البحث في لقطات الشاشة…` بنقرة واحدة.
- **مربع الإعدادات السريعة (`SnapIndexTileService`)**: يضيف `فهرسة وتثبيت أحدث لقطة شاشة` إلى لوحة الإعدادات السريعة في Android لفهرسة أحدث لقطة شاشة وتثبيتها بنقرة واحدة.
- **هدف المشاركة في Android (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: شارك لقطة `image/*` واحدة أو عدة لقطات من أي معرض أو متصفح أو تطبيق مراسلة مباشرة إلى SnapIndex لاستخراج النص والشرائح الذكية وتصنيفها فورًا.
- **اختصار التطبيق الثابت (`shortcuts.xml`)**: اضغط مطولاً على أيقونة المشغِّل لاختيار `البحث في لقطات الشاشة` والانتقال مباشرة إلى البحث الفوري.

---

## البناء من المصدر

يتطلب **JDK 17** و**Android SDK Platform 35** (`minSdk = 26`، `targetSdk = 35`).

```bash
# بناء ملف APK تجريبي FOSS مفتوح المصدر 100% (بلا Play Services / Firebase)
./gradlew assembleFossDebug

# تشغيل اختبارات الوحدة المحلية JVM وRobolectric/Compose
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

لتشغيل بوابة التحليل الثابت والاختبارات الكاملة:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## الترخيص

SnapIndex مرخص بموجب [Apache License, Version 2.0](../../LICENSE).
