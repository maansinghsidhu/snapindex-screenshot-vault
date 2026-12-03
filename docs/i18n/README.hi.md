# स्नैपइंडेक्स (SnapIndex): स्क्रीनशॉट खोज

> **आपके स्क्रीनशॉट के लिए त्वरित ऑफ़लाइन OCR खोज, क्रियाशील स्मार्ट चिप्स और एडिटोरियल रिकॉल — शून्य विज्ञापन, शून्य LLM बोझ, शून्य लॉगिन दीवार।**

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

SnapIndex एक नेटिव Kotlin + Jetpack Compose Android ऐप है जिसे **Editorial Index Card Deck** डिज़ाइन पहचान (`io.appfactory.snapindex`) के इर्द-गिर्द तैयार किया गया है। गर्म Newsprint लाइट और Press Room डार्क सतहों, Highlighter Mint और Electric Indigo एंटिटी पिल्स, टैक्टाइल स्वाइप-टू-आर्काइव फ़िज़िक्स और बंडल की गई ओपन-सोर्स टाइपोग्राफ़ी (Instrument Serif, Newsreader, IBM Plex Sans, JetBrains Mono) के साथ निर्मित, यह सीधे आपके स्क्रीनशॉट डेक और खोज बार में खुलता है — केवल आपके Screenshots फ़ोल्डर तक सीमित रहता है ताकि आपका कैमरा रोल अव्यवस्थित न हो।

---

## मुख्य क्षमताएं: Free बनाम ऑन-डिवाइस Pro

SnapIndex Free स्तर में आपके स्क्रीनशॉट को स्थानीय रूप से इंडेक्स करता है और **सेटिंग्स** में एक सुविधाजनक रनटाइम `Free <-> Pro Preview` स्विचर शामिल करता है ताकि हर क्षमता का मूल्यांकन बिना किसी पेवॉल के किया जा सके।

| क्षमता | Free स्तर | ऑन-डिवाइस Pro स्तर |
| :--- | :--- | :--- |
| **इंक्रीमेंटल ऑफ़लाइन OCR और QR इंडेक्सिंग** | तेज़ स्थानीय इंडेक्सर (`foss` में Tesseract 5 + ZXing; `play` में बंडल किया गया ML Kit) | शामिल |
| **पूर्ण-टेक्स्ट खोज और ऑटो-बकेट्स** | **रसीदें**, **कोड और टिकट**, **चैट**, **लिंक**, **मीम्स** और **अन्य** में Room **FTS5** त्वरित खोज | शामिल + **ऑन-डिवाइस सिमेंटिक खोज** (मिलान कारणों के साथ हल्का 128-dim कॉन्सेप्ट/ट्राइग्राम कोसाइन इंडेक्स) |
| **क्रियाशील स्मार्ट एंटिटी चिप्स** | OTP, प्रोमो और ट्रैकिंग नंबर 1-टैप कॉपी करें; Wi-Fi QR से जुड़ें; URL, फ़ोन, ई-मेल और दिनांक खोलें | शामिल |
| **डेक संगठन और संग्रह** | सुलभ पुनर्स्थापना/विलोपन नियंत्रणों के साथ टैक्टाइल स्वाइप-टू-आर्काइव (मूल छवियां अछूती) | **ऑटो-एक्सपायर स्मार्ट पर्ज नियम** (7 या 30 दिनों के बाद अस्थायी 2FA, ट्रैकिंग और पार्किंग प्रविष्टियों को संग्रहित करता है) |
| **रसीद और खर्च निष्कर्षण** | फ़िल्टर किया गया `Receipts` बकेट दृश्य | संरचित **व्यापारी, दिनांक, कर, कुल राशि और मुद्रा** पार्सर + 1-टैप **CSV** और **Markdown** एक्सपोर्ट |
| **संवेदनशील स्क्रीनशॉट सुरक्षा** | कड़ाई से ऑन-डिवाइस संग्रहण | **बायोमेट्रिक-लॉक निजी वॉल्ट** (वॉल्ट किए गए कार्ड को डेक, खोज, विजेट और एक्सपोर्ट से छिपाता है) |

---

## गोपनीयता गारंटी और फ़्लेवर अलगाव

SnapIndex अपने `foss` और `play` उत्पाद फ़्लेवर के बीच सख्त संकलन-समय (compile-time) पृथक्करण लागू करता है:

| गारंटी | `foss` फ़्लेवर (F-Droid / IzzyOnDroid / GitHub) | `play` फ़्लेवर (Google Play) |
| :--- | :--- | :--- |
| **इंटरनेट / नेटवर्क एक्सेस** | मर्ज किए गए मैनिफ़ेस्ट में शून्य `INTERNET` या `ACCESS_NETWORK_STATE` अनुमति; 100% ऑफ़लाइन | केवल वैकल्पिक क्लाउड सिंक के लिए Identity Platform Auth Tenant और पृथक Named Firestore Database (`snapindex-screenshot-vault`) द्वारा ट्रांज़िटिव रूप से मर्ज किया गया `INTERNET` |
| **एनालिटिक्स, विज्ञापन और ट्रैकर** | शून्य विज्ञापन, शून्य एनालिटिक्स, शून्य टेलीमेट्री | शून्य विज्ञापन, शून्य तृतीय-पक्ष विज्ञापन SDK |
| **स्वामित्व वाली बाइनरी / GMS** | शून्य Play Services, शून्य Firebase, शून्य ML Kit (Apache-2.0 Tesseract 5 + ZXing का उपयोग करता है) | बंडल किया गया ML Kit Text Recognition v2, ML Kit Barcode Scanning, Credential Manager और Firebase Auth सख्ती से `src/play/` के अंतर्गत |
| **बैकअप और पुनर्स्थापना** | `foss` और `play` दोनों में पोर्टेबल JSON बैकअप और पुनर्स्थापना | पोर्टेबल JSON बैकअप और पुनर्स्थापना + वैकल्पिक एन्क्रिप्टेड क्लाउड बैकअप |

---

## नेटिव Android सुपरपावर

- **Jetpack Glance होम-स्क्रीन विजेट (`SnapIndexWidget`)**: 1-टैप `स्क्रीनशॉट खोजें…` बार के साथ आपकी होम स्क्रीन पर एक इंडेक्स कार्ड के रूप में आपके सक्रिय बोर्डिंग पास, QR टिकट या कूपन को पिन करता है।
- **क्विक सेटिंग्स टाइल (`SnapIndexTileService`)**: एक टैप में अपने नवीनतम स्क्रीनशॉट को इंडेक्स और पिन करने के लिए आपके Android क्विक सेटिंग्स शेड में `नवीनतम स्क्रीनशॉट इंडेक्स और पिन करें` जोड़ता है।
- **Android शेयर टारगेट (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: OCR करने, स्मार्ट चिप्स निकालने और तुरंत फ़ाइल करने के लिए किसी भी गैलरी, ब्राउज़र या मैसेजिंग ऐप से एक या अधिक `image/*` कैप्चर सीधे SnapIndex में साझा करें।
- **स्टैटिक ऐप शॉर्टकट (`shortcuts.xml`)**: त्वरित खोज में सीधे जाने के लिए लॉन्चर आइकन को देर तक दबाकर `स्क्रीनशॉट खोजें` चुनें।

---

## स्रोत से बिल्ड करें

**JDK 17** और **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`) की आवश्यकता है।

```bash
# 100% ओपन-सोर्स FOSS डीबग APK बिल्ड करें (शून्य Play Services / Firebase)
./gradlew assembleFossDebug

# स्थानीय JVM और Robolectric/Compose यूनिट टेस्ट चलाएं
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

पूर्ण स्टैटिक विश्लेषण और परीक्षण गेट चलाने के लिए:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## लाइसेंस

SnapIndex [Apache License, Version 2.0](../../LICENSE) के अंतर्गत लाइसेंस प्राप्त है।
