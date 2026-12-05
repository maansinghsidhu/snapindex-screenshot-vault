# SnapIndex — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.snapindex` (Google Play) · `io.appfactory.snapindex` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. On-Device Screenshot Processing
All OCR text extraction, QR decoding, semantic concept indexing, receipt parsing, and smart entity chip detection execute **100% locally on your device**. Your original screenshot image files are never uploaded.

## 2. Strictly Scoped Media Access
SnapIndex reads only your **Screenshots** collection (or images you explicitly share into the app). Your personal camera roll and unrelated folders are never scanned.

## 3. Zero Ads & Zero Trackers
SnapIndex contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 4. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) declares **zero `INTERNET` permission**. Indexed cards, OCR text, Private Vault state, and portable JSON backups stay exclusively in local device storage.

## 5. Optional Cloud Sync (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email/Password in the Google Play build and tap **Sync Now**, only your non-vaulted OCR index metadata, smart tags, pins, and preferences are backed up (protected in transit via TLS and encrypted at rest by Google Cloud Firestore) to your private, tenant-isolated Firestore database (`snapindex-screenshot-vault`). Private Vault items and original screenshot images never leave your device. SnapIndex contains **no advertising SDKs**, **no analytics**, and strips Advertising ID (`AD_ID`) and AdServices permissions. You can log out with one tap or permanently delete your cloud account and synced data anytime from **Settings** or via our [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#snapindex-screenshot-vault). See also the unified [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#snapindex-screenshot-vault).

## 6. Local Vault Security & Data Portability
- Screenshots placed in **Private Vault** require biometric or device-credential authentication to view and automatically enable Android screen capture protection (`FLAG_SECURE`) while unlocked.
- Export or restore your index anytime as portable JSON directly from **Settings**.
- Clear cached thumbnails with one tap without affecting original images or indexed text.
- Questions or privacy requests: `maanindersinghsidhu@gmail.com`.
