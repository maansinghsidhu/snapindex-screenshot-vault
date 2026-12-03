# SnapIndex — Kebijakan Privasi

**Terakhir Diperbarui:** 2026-12-03 · **ID Paket:** `io.appfactory.snapindex`

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Pemrosesan Tangkapan Layar di Perangkat
Semua ekstraksi teks OCR, dekode QR, pengindeksan konsep semantik, penguraian struk, dan deteksi chip entitas pintar berjalan **100% secara lokal di perangkat Anda**. File gambar tangkapan layar asli Anda tidak pernah diunggah.

## 2. Akses Media Terbatas Ketat
SnapIndex hanya membaca koleksi **Screenshots** Anda (atau gambar yang Anda bagikan secara eksplisit ke dalam aplikasi). Galeri kamera pribadi dan folder yang tidak terkait tidak pernah dipindai.

## 3. Tanpa Iklan & Tanpa Pelacak
SnapIndex tidak mengandung **SDK periklanan**, **analitik perilaku**, dan **pustaka pelacakan pihak ketiga**.

## 4. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) menyatakan **nol izin `INTERNET`**. Kartu terindeks, teks OCR, status Brankas Pribadi, dan cadangan JSON portabel tetap berada secara eksklusif di penyimpanan perangkat lokal.

## 5. Sinkronisasi Cloud Opsional (Varian `play`)
Masuk akun bersifat sangat opsional. Jika Anda memilih masuk dengan Google atau Email/Kata Sandi di build Google Play dan mengetuk **Sinkronkan Sekarang**, hanya metadata indeks OCR, tag pintar, sematan, dan preferensi Anda yang disimpan di basis data Firestore pribadi Anda yang terisolasi per penyewa (`snapindex-screenshot-vault`). Anda dapat keluar dengan satu ketukan atau menghapus akun cloud dan data tersinkron Anda secara permanen kapan saja dari **Setelan**.

## 6. Keamanan Brankas Lokal & Portabilitas Data
- Tangkapan layar yang ditempatkan di **Brankas Pribadi** memerlukan autentikasi biometrik atau kredensial perangkat untuk dilihat dan secara otomatis mengaktifkan perlindungan tangkapan layar Android (`FLAG_SECURE`) saat tidak terkunci.
- Ekspor atau pulihkan indeks Anda kapan saja sebagai JSON portabel langsung dari **Setelan**.
- Hapus gambar mini yang di-cache dengan satu ketukan tanpa memengaruhi gambar asli atau teks terindeks.
- Pertanyaan atau permintaan privasi: `maanindersinghsidhu@gmail.com`.
