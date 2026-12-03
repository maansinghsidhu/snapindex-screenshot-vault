# SnapIndex: Screenshot Search

![SnapIndex Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="snapindex-screenshot-vault screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="snapindex-screenshot-vault screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="snapindex-screenshot-vault screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="snapindex-screenshot-vault screenshot 4" /> |
<!-- SCREENSHOTS:END -->

> **Instant offline OCR search, actionable smart chips & editorial recall for your screenshots — zero ads, zero LLM bloat, zero login wall.**

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![Product Page](https://img.shields.io/badge/Website-Northfield%20Software-0F172A?logo=googlechrome&logoColor=white)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/snapindex-screenshot-vault.html)
[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](LICENSE)

Learn more on the [SnapIndex product page](https://maansinghsidhu.github.io/northfield-software-ltd/apps/snapindex-screenshot-vault.html) or download signed FOSS APKs directly from [GitHub Releases](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases).

SnapIndex is a native Kotlin + Jetpack Compose Android app engineered around an **Editorial Index Card Deck** design identity (`io.appfactory.snapindex`). Built with warm Newsprint light and Press Room dark surfaces, Highlighter Mint and Electric Indigo entity pills, tactile swipe-to-archive physics, and bundled open-source typography (Instrument Serif, Newsreader, IBM Plex Sans, JetBrains Mono), it launches straight into your screenshot deck and search bar—isolating strictly to your Screenshots folder so your camera roll stays uncluttered.

---

## Key Capabilities: Free vs. On-Device Pro

SnapIndex indexes your screenshots locally in the free tier and includes a convenient runtime `Free <-> Pro Preview` switcher in **Settings** so every capability can be evaluated without paywalls.

| Capability | Free Tier | On-Device Pro Tier |
| :--- | :--- | :--- |
| **Incremental Offline OCR & QR Indexing** | Fast local indexer (Tesseract 5 + ZXing in `foss`; bundled ML Kit in `play`) | Included |
| **Full-Text Search & Auto-Buckets** | Room **FTS5** instant search across **Receipts**, **Codes & Tickets**, **Chats**, **Links**, **Memes** & **Other** | Included + **On-Device Semantic Search** (lightweight 128-dim concept/trigram cosine index with match reasons) |
| **Actionable Smart Entity Chips** | 1-tap copy OTP, promo & tracking numbers; join Wi-Fi QR; open URLs, phone, e-mail & dates | Included |
| **Deck Organization & Archive** | Tactile swipe-to-archive with accessible restore/delete controls (original images untouched) | **Auto-Expire Smart Purge Rules** (archives transient 2FA, tracking & parking entries after 7 or 30 days) |
| **Receipt & Expense Extraction** | Filtered `Receipts` bucket view | Structured **Merchant, Date, Tax, Total & Currency** parser + 1-tap **CSV** & **Markdown** export |
| **Sensitive Screenshot Protection** | Strictly on-device storage | **Biometric-Locked Private Vault** (hides vaulted cards from deck, search, widget & exports) |

---

## Privacy Guarantee & Flavor Isolation

SnapIndex enforces strict compile-time separation between its `foss` and `play` product flavors:

| Guarantee | `foss` Flavor (F-Droid / IzzyOnDroid / GitHub) | `play` Flavor (Google Play) |
| :--- | :--- | :--- |
| **Internet / Network Access** | Zero `INTERNET` or `ACCESS_NETWORK_STATE` permission in merged manifest; 100% offline | `INTERNET` merged transitively by Identity Platform Auth Tenant & isolated Named Firestore Database (`snapindex-screenshot-vault`) solely for optional Cloud Sync |
| **Analytics, Ads & Trackers** | Zero ads, zero analytics, zero telemetry | Zero ads, zero third-party ad SDKs |
| **Proprietary Binaries / GMS** | Zero Play Services, zero Firebase, zero ML Kit (uses Apache-2.0 Tesseract 5 + ZXing) | Bundled ML Kit Text Recognition v2, ML Kit Barcode Scanning, Credential Manager & Firebase Auth strictly under `src/play/` |
| **Backup & Restore** | Portable JSON backup & restore in both `foss` and `play` | Portable JSON backup & restore + optional encrypted cloud backup |

---

## Native Android Superpowers

- **Jetpack Glance Home-Screen Widget (`SnapIndexWidget`)**: Pins your active boarding pass, QR ticket, or coupon as an index card on your home screen with a 1-tap `Search screenshots…` bar.
- **Quick Settings Tile (`SnapIndexTileService`)**: Adds `Index & Pin Latest Screenshot` to your Android Quick Settings shade to index and pin your newest screenshot in one tap.
- **Android Share Target (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Share one or more `image/*` captures from any gallery, browser, or messaging app directly into SnapIndex to OCR, extract smart chips, and file immediately.
- **Static App Shortcut (`shortcuts.xml`)**: Long-press the launcher icon for `Search screenshots` to jump straight into instant search.

---

## Build from Source

Requires **JDK 17** and **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Build 100% open-source FOSS debug APK (zero Play Services / Firebase)
./gradlew assembleFossDebug

# Run local JVM & Robolectric/Compose unit tests
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

To run the full static analysis and test gate:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## License

SnapIndex is licensed under the [Apache License, Version 2.0](LICENSE).
