# SnapIndex: Screenshot-Suche

> **Sofortige Offline-OCR-Suche, interaktive Smart-Chips & redaktionelle Ordnung für deine Screenshots — keine Werbung, kein LLM-Ballast, kein Login-Zwang.**

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

SnapIndex ist eine native Kotlin- + Jetpack-Compose-Android-App mit einer **Editorial Index Card Deck**-Designidentität (`io.appfactory.snapindex`). Mit warmen Zeitungspapier- (hell) und Druckerei-Oberflächen (dunkel), Highlighter-Mint- und Electric-Indigo-Chips, taktiler Wischphysik zum Archivieren sowie lokal gebündelter Open-Source-Typografie (Instrument Serif, Newsreader, IBM Plex Sans, JetBrains Mono) startet sie direkt in deinen Screenshot-Stapel und die Suchleiste — streng auf deinen Screenshots-Ordner begrenzt, damit deine Kameragalerie unberührt bleibt.

---

## Kernfunktionen: Free vs. Lokales Pro

SnapIndex indexiert deine Screenshots lokal im Free-Tarif und bietet in den **Einstellungen** einen praktischen `Free <-> Pro Preview`-Umschalter zur Laufzeit, damit jede Funktion ohne Paywall getestet werden kann.

| Funktion | Free-Tarif | Lokaler Pro-Tarif |
| :--- | :--- | :--- |
| **Inkrementelle Offline-OCR & QR-Indexierung** | Schneller lokaler Indexer (Tesseract 5 + ZXing in `foss`; gebündeltes ML Kit in `play`) | Enthalten |
| **Volltextsuche & Auto-Kategorien** | Room **FTS5**-Sofortsuche über **Belege**, **Codes & Tickets**, **Chats**, **Links**, **Memes** & **Sonstiges** | Enthalten + **Lokale semantische Suche** (schlanker 128-Dim-Konzept-/Trigramm-Kosinus-Index mit Trefferhinweisen) |
| **Interaktive Smart-Chips** | 1-Tipp-Kopie von OTP-, Rabatt- & Sendungsnummern; WLAN-QR verbinden; URLs, Telefon, E-Mail & Termine öffnen | Enthalten |
| **Stapel-Organisation & Archiv** | Taktiles Wischen zum Archivieren mit barrierefreier Wiederherstellen-/Löschen-Steuerung (Originalbilder unberührt) | **Automatische Ablauf-Bereinigung** (archiviert kurzlebige 2FA-, Sendungs- & Parkeinträge nach 7 oder 30 Tagen) |
| **Beleg- & Ausgaben-Extraktion** | Gefilterte Ansicht der Kategorie `Belege` | Strukturierter Parser für **Händler, Datum, Steuer, Gesamtbetrag & Währung** + 1-Tipp-Export als **CSV** & **Markdown** |
| **Schutz sensibler Screenshots** | Rein lokale Speicherung auf dem Gerät | **Biometrisch gesperrter Privater Tresor** (verbirgt geschützte Karten aus Stapel, Suche, Widget & Exporten) |

---

## Datenschutzgarantie & Flavor-Trennung

SnapIndex erzwingt eine strikte Trennung zur Compile-Zeit zwischen den Produkt-Flavors `foss` und `play`:

| Garantie | `foss`-Flavor (F-Droid / IzzyOnDroid / GitHub) | `play`-Flavor (Google Play) |
| :--- | :--- | :--- |
| **Internet- / Netzwerkzugriff** | Keine `INTERNET`- oder `ACCESS_NETWORK_STATE`-Berechtigung im finalen Manifest; 100 % offline | `INTERNET` wird transitiv durch Identity Platform Auth Tenant & isolierte benannte Firestore-Datenbank (`snapindex-screenshot-vault`) ausschließlich für optionalen Cloud-Sync eingebunden |
| **Analysen, Werbung & Tracker** | Keine Werbung, keine Analysen, keine Telemetrie | Keine Werbung, keine Werbe-SDKs von Drittanbietern |
| **Proprietäre Binaries / GMS** | Keine Play Services, kein Firebase, kein ML Kit (nutzt Apache-2.0 Tesseract 5 + ZXing) | Gebündeltes ML Kit Text Recognition v2, ML Kit Barcode Scanning, Credential Manager & Firebase Auth strikt unter `src/play/` |
| **Backup & Wiederherstellung** | Portables JSON-Backup & Wiederherstellung in `foss` und `play` | Portables JSON-Backup & Wiederherstellung + optionales Cloud-Backup |

---

## Native Android-Funktionen

- **Jetpack Glance-Startbildschirm-Widget (`SnapIndexWidget`)**: Heftet deine aktive Bordkarte, dein QR-Ticket oder deinen Gutschein als Karteikarte auf den Startbildschirm mit einer 1-Tipp-Suchleiste (`Screenshots durchsuchen…`).
- **Schnelleinstellungen-Kachel (`SnapIndexTileService`)**: Fügt `Neuesten Screenshot indexieren & anheften` zu den Android-Schnelleinstellungen hinzu, um deinen neuesten Screenshot sofort zu indexieren und anzuheften.
- **Android-Teilen-Ziel (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: Teile ein oder mehrere `image/*`-Bilder aus jeder Galerie, jedem Browser oder Messenger direkt in SnapIndex für sofortige OCR, Smart-Chips und Ablage.
- **Statischer App-Shortcut (`shortcuts.xml`)**: Halte das App-Symbol gedrückt, um über `Screenshots durchsuchen` direkt in die Sofortsuche zu springen.

---

## Aus dem Quellcode bauen

Erfordert **JDK 17** und **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# 100 % quelloffenes FOSS-Debug-APK bauen (ohne Play Services / Firebase)
./gradlew assembleFossDebug

# Lokale JVM- & Robolectric/Compose-Unit-Tests ausführen
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

Für die vollständige statische Analyse und Test-Prüfung:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Lizenz

SnapIndex steht unter der [Apache License, Version 2.0](../../LICENSE).
