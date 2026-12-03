# SnapIndex: Ekran Görüntüsü Ara

> **Ekran görüntüleriniz için anında çevrimdışı OCR arama, etkileşimli akıllı çipler ve editoryal hatırlama — sıfır reklam, sıfır LLM şişkinliği, giriş duvarı yok.**

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

SnapIndex, **Editoryal Dizin Kart Destesi** tasarım kimliği (`io.appfactory.snapindex`) etrafında geliştirilmiş yerel bir Kotlin + Jetpack Compose Android uygulamasıdır. Sıcak Gazete Kağıdı (açık) ve Baskı Odası (koyu) yüzeyleri, Fosforlu Nane ve Elektrik Çivit çipleri, dokunsal kaydırarak arşivleme fiziği ve paketlenmiş açık kaynaklı tipografisi (Instrument Serif, Newsreader, IBM Plex Sans, JetBrains Mono) ile doğrudan ekran görüntüsü destenize ve arama çubuğunuza açılır — yalnızca Screenshots klasörünüze odaklanarak kamera rulonuzu düzenli tutar.

---

## Temel Yetenekler: Free vs. Cihaz İçi Pro

SnapIndex, ücretsiz planda ekran görüntülerinizi yerel olarak indeksler ve ödeme duvarları olmadan her yeteneğin değerlendirilebilmesi için **Ayarlar** içinde pratik bir çalışma zamanı `Free <-> Pro Preview` anahtarı içerir.

| Yetenek | Free Plan | Cihaz İçi Pro Plan |
| :--- | :--- | :--- |
| **Artımlı Çevrimdışı OCR ve QR İndeksleme** | Hızlı yerel indeksleyici (`foss` içinde Tesseract 5 + ZXing; `play` içinde paketlenmiş ML Kit) | Dahil |
| **Tam Metin Arama ve Otomatik Gruplar** | **Fişler**, **Kodlar ve Biletler**, **Sohbetler**, **Bağlantılar**, **Mizah** ve **Diğer** genelinde Room **FTS5** anında arama | Dahil + **Cihaz İçi Anlamsal Arama** (eşleşme gerekçeli hafif 128 boyutlu kavram/trigram kosinüs dizini) |
| **Etkileşimli Akıllı Çipler** | OTP, promosyon ve takip numaralarını 1 dokunuşla kopyalama; Wi-Fi QR katılma; URL, telefon, e-posta ve etkinlik açma | Dahil |
| **Deste Düzenleme ve Arşiv** | Erişilebilir geri yükleme/silme kontrolleriyle dokunsal kaydırarak arşivleme (orijinal görsellere dokunulmaz) | **Otomatik Süre Dolumu Akıllı Temizleme** (geçici 2FA, kargo takip ve otopark kayıtlarını 7 veya 30 gün sonra arşivler) |
| **Fiş ve Harcama Çıkarma** | Filtrelenmiş `Fişler` grubu görünümü | Yapılandırılmış **Satıcı, Tarih, Vergi, Toplam ve Para Birimi** ayrıştırıcı + 1 dokunuşla **CSV** ve **Markdown** dışa aktarma |
| **Hassas Ekran Görüntüsü Koruması** | Kesinlikle cihaz içi depolama | **Biyometrik Kilitli Özel Kasa** (kasadaki kartları deste, arama, widget ve dışa aktarmalardan gizler) |

---

## Gizlilik Garantisi ve Sürüm Yalıtımı

SnapIndex, `foss` ve `play` ürün sürümleri arasında katı bir derleme zamanı ayrımı uygular:

| Garanti | `foss` Sürümü (F-Droid / IzzyOnDroid / GitHub) | `play` Sürümü (Google Play) |
| :--- | :--- | :--- |
| **İnternet / Ağ Erişimi** | Birleştirilmiş manifestte sıfır `INTERNET` veya `ACCESS_NETWORK_STATE` izni; %100 çevrimdışı | `INTERNET`, yalnızca isteğe bağlı Bulut Eşitleme için Identity Platform Auth Tenant ve yalıtılmış Adlandırılmış Firestore Veritabanı (`snapindex-screenshot-vault`) tarafından geçişli olarak eklenir |
| **Analiz, Reklam ve İzleyiciler** | Sıfır reklam, sıfır analiz, sıfır telemetri | Sıfır reklam, sıfır üçüncü taraf reklam SDK'sı |
| **Özel İkili Dosyalar / GMS** | Sıfır Play Services, sıfır Firebase, sıfır ML Kit (Apache-2.0 Tesseract 5 + ZXing kullanır) | Paketlenmiş ML Kit Text Recognition v2, ML Kit Barcode Scanning, Credential Manager ve Firebase Auth kesinlikle `src/play/` altında |
| **Yedekleme ve Geri Yükleme** | Hem `foss` hem de `play` sürümlerinde taşınabilir JSON yedekleme ve geri yükleme | Taşınabilir JSON yedekleme ve geri yükleme + isteğe bağlı şifreli bulut yedeği |

---

## Yerel Android Süper Güçleri

- **Jetpack Glance Ana Ekran Widget'ı (`SnapIndexWidget`)**: Aktif biniş kartınızı, QR biletinizi veya kuponunuzu 1 dokunuşlu `Ekran görüntülerinde ara…` çubuğuyla ana ekranınıza bir dizin kartı olarak sabitler.
- **Hızlı Ayarlar Karesi (`SnapIndexTileService`)**: En yeni ekran görüntünüzü tek dokunuşla indeksleyip sabitlemek için Android Hızlı Ayarlar paneline `Son Ekran Görüntüsünü İndeksle ve Sabitle` ekler.
- **Android Paylaşım Hedefi (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Herhangi bir galeri, tarayıcı veya mesajlaşma uygulamasından bir veya daha fazla `image/*` görüntüyü anında OCR, akıllı çip çıkarma ve dosyalama için doğrudan SnapIndex'e paylaşın.
- **Statik Uygulama Kısayolu (`shortcuts.xml`)**: Doğrudan anında aramaya geçmek için başlatıcı simgesine uzun basarak `Ekran görüntülerinde ara` seçeneğini kullanın.

---

## Kaynak Koddan Derleme

**JDK 17** ve **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`) gerektirir.

```bash
# %100 açık kaynaklı FOSS hata ayıklama APK'sı derle (sıfır Play Services / Firebase)
./gradlew assembleFossDebug

# Yerel JVM ve Robolectric/Compose birim testlerini çalıştır
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

Tam statik analiz ve test kapısını çalıştırmak için:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Lisans

SnapIndex, [Apache License, Version 2.0](../../LICENSE) altında lisanslanmıştır.
