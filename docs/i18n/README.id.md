# SnapIndex: Pencarian Tangkapan Layar

> **Pencarian OCR offline instan, chip pintar yang dapat ditindaklanjuti & pencarian editorial untuk tangkapan layar Anda — tanpa iklan, tanpa beban LLM, tanpa dinding login.**

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

SnapIndex adalah aplikasi Android asli berbasis Kotlin + Jetpack Compose yang dirancang dengan identitas desain **Editorial Index Card Deck** (`io.appfactory.snapindex`). Dibangun dengan permukaan terang Newsprint yang hangat dan gelap Press Room, pil entitas Highlighter Mint dan Electric Indigo, fisika geser-untuk-mengarsipkan yang taktil, serta tipografi sumber terbuka terbundel (Instrument Serif, Newsreader, IBM Plex Sans, JetBrains Mono), aplikasi ini langsung terbuka ke dek tangkapan layar dan bilah pencarian Anda — terisolasi ketat hanya pada folder Screenshots Anda agar galeri kamera Anda tetap rapi.

---

## Kemampuan Utama: Free vs. Pro di Perangkat

SnapIndex mengindeks tangkapan layar Anda secara lokal di tingkat Free dan menyertakan pengalih runtime `Free <-> Pro Preview` yang praktis di **Setelan** sehingga setiap kemampuan dapat dievaluasi tanpa paywall.

| Kemampuan | Tingkat Free | Tingkat Pro di Perangkat |
| :--- | :--- | :--- |
| **OCR Offline Bertahap & Pengindeksan QR** | Pengindeks lokal cepat (Tesseract 5 + ZXing di `foss`; ML Kit terbundel di `play`) | Termasuk |
| **Pencarian Teks Penuh & Kategori Otomatis** | Pencarian instan Room **FTS5** di seluruh **Struk**, **Kode & Tiket**, **Obrolan**, **Tautan**, **Meme** & **Lainnya** | Termasuk + **Pencarian Semantik di Perangkat** (indeks kosinus konsep/trigram 128-dim ringan dengan alasan kecocokan) |
| **Chip Entitas Pintar yang Dapat Ditindaklanjuti** | Salin 1-ketuk OTP, promo & nomor pelacakan; gabung Wi-Fi QR; buka URL, telepon, e-mail & tanggal | Termasuk |
| **Pengelolaan Dek & Arsip** | Geser-untuk-mengarsipkan taktil dengan kontrol pulihkan/hapus yang mudah diakses (gambar asli tidak tersentuh) | **Aturan Pembersihan Pintar Kedaluwarsa Otomatis** (mengarsipkan entri 2FA sementara, pelacakan & parkir setelah 7 atau 30 hari) |
| **Ekstraksi Struk & Pengeluaran** | Tampilan kategori `Receipts` terfilter | Pengurai terstruktur **Merchant, Tanggal, Pajak, Total & Mata Uang** + ekspor 1-ketuk **CSV** & **Markdown** |
| **Perlindungan Tangkapan Layar Sensitif** | Penyimpanan ketat di perangkat | **Brankas Pribadi Terkunci Biometrik** (menyembunyikan kartu di brankas dari dek, pencarian, widget & ekspor) |

---

## Jaminan Privasi & Isolasi Varian

SnapIndex menerapkan pemisahan waktu kompilasi yang ketat antara varian produk `foss` dan `play`:

| Jaminan | Varian `foss` (F-Droid / IzzyOnDroid / GitHub) | Varian `play` (Google Play) |
| :--- | :--- | :--- |
| **Akses Internet / Jaringan** | Tanpa izin `INTERNET` atau `ACCESS_NETWORK_STATE` di manifes gabungan; 100% offline | `INTERNET` digabungkan secara transitif oleh Identity Platform Auth Tenant & Named Firestore Database terisolasi (`snapindex-screenshot-vault`) khusus untuk Sinkronisasi Cloud opsional |
| **Analitik, Iklan & Pelacak** | Tanpa iklan, tanpa analitik, tanpa telemetri | Tanpa iklan, tanpa SDK iklan pihak ketiga |
| **Biner Berpemilik / GMS** | Tanpa Play Services, tanpa Firebase, tanpa ML Kit (menggunakan Apache-2.0 Tesseract 5 + ZXing) | ML Kit Text Recognition v2 terbundel, ML Kit Barcode Scanning, Credential Manager & Firebase Auth ketat di bawah `src/play/` |
| **Cadangan & Pemulihan** | Cadangan & pemulihan JSON portabel di `foss` maupun `play` | Cadangan & pemulihan JSON portabel + cadangan cloud terenkripsi opsional |

---

## Kekuatan Super Android Asli

- **Widget Layar Beranda Jetpack Glance (`SnapIndexWidget`)**: Menyematkan boarding pass aktif, tiket QR, atau kupon Anda sebagai kartu indeks di layar beranda dengan bilah `Cari tangkapan layar…` 1-ketuk.
- **Ubin Setelan Cepat (`SnapIndexTileService`)**: Menambahkan `Indeks & Sematkan Tangkapan Layar Terbaru` ke panel Setelan Cepat Android Anda untuk mengindeks dan menyematkan tangkapan layar terbaru Anda dalam satu ketukan.
- **Target Berbagi Android (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Bagikan satu atau beberapa tangkapan `image/*` dari galeri, browser, atau aplikasi perpesanan mana pun langsung ke SnapIndex untuk OCR, ekstraksi chip pintar, dan pengarsipan segera.
- **Pintasan Aplikasi Statis (`shortcuts.xml`)**: Tekan lama ikon peluncur untuk `Cari tangkapan layar` guna langsung masuk ke pencarian instan.

---

## Bangun dari Sumber

Memerlukan **JDK 17** dan **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Bangun APK debug FOSS 100% open-source (tanpa Play Services / Firebase)
./gradlew assembleFossDebug

# Jalankan uji unit JVM lokal & Robolectric/Compose
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

Untuk menjalankan gerbang analisis statis dan pengujian lengkap:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Lisensi

SnapIndex dilisensikan di bawah [Apache License, Version 2.0](../../LICENSE).
