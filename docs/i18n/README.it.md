# SnapIndex: Cerca Screenshot

> **Ricerca OCR istantanea offline, chip intelligenti azionabili e memoria editoriale per i tuoi screenshot — zero pubblicità, zero LLM pesanti, nessun login obbligatorio.**

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

SnapIndex è un'app Android nativa in Kotlin + Jetpack Compose progettata attorno all'identità visiva **Editorial Index Card Deck** (`io.appfactory.snapindex`). Con superfici calde Carta da stampa (chiaro) e Sala stampa (scuro), pillole menta evidenziatore e indaco elettrico, fisica tattile di scorrimento per archiviare e tipografia open source inclusa (Instrument Serif, Newsreader, IBM Plex Sans, JetBrains Mono), si apre direttamente sul tuo archivio di screenshot e sulla barra di ricerca — limitandosi rigorosamente alla cartella Screenshot affinché il rullino resti ordinato.

---

## Funzionalità principali: Free vs. Pro sul dispositivo

SnapIndex indicizza localmente i tuoi screenshot nel piano gratuito e include nelle **Impostazioni** un comodo selettore runtime `Free <-> Pro Preview` per valutare ogni funzionalità senza paywall.

| Funzionalità | Piano Free | Piano Pro sul dispositivo |
| :--- | :--- | :--- |
| **OCR incrementale offline e indicizzazione QR** | Indicizzatore locale veloce (Tesseract 5 + ZXing in `foss`; ML Kit incluso in `play`) | Incluso |
| **Ricerca full-text e categorie automatiche** | Ricerca istantanea Room **FTS5** tra **Scontrini**, **Codici e biglietti**, **Chat**, **Link**, **Meme** e **Altro** | Incluso + **Ricerca semantica sul dispositivo** (indice coseno leggero a 128 dim per concetti/trigrammi con motivi di corrispondenza) |
| **Chip intelligenti azionabili** | Copia in 1 tocco di OTP, codici promo e spedizioni; connessione QR Wi-Fi; apertura URL, telefono, e-mail ed eventi | Incluso |
| **Organizzazione schede e archivio** | Scorrimento tattile per archiviare con controlli accessibili di ripristino/eliminazione (immagini originali intatte) | **Pulizia automatica intelligente** (archivia voci temporanee 2FA, spedizioni e parcheggio dopo 7 o 30 giorni) |
| **Estrazione scontrini e spese** | Vista filtrata della categoria `Scontrini` | Parser strutturato di **Esercente, Data, Imposte, Totale e Valuta** + esportazione in 1 tocco **CSV** e **Markdown** |
| **Protezione screenshot sensibili** | Archiviazione esclusivamente sul dispositivo | **Caveau privato con blocco biometrico** (nasconde le schede protette da archivio principale, ricerca, widget ed esportazioni) |

---

## Garanzia sulla privacy e isolamento delle varianti

SnapIndex applica una separazione rigorosa in fase di compilazione tra le varianti di prodotto `foss` e `play`:

| Garanzia | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Accesso Internet / Rete** | Zero permessi `INTERNET` o `ACCESS_NETWORK_STATE` nel manifest finale; 100% offline | `INTERNET` integrato transitivamente da Identity Platform Auth Tenant e database Firestore isolato (`snapindex-screenshot-vault`) solo per la sincronizzazione cloud facoltativa |
| **Analitica, annunci e tracker** | Zero pubblicità, zero analitica, zero telemetria | Zero pubblicità, zero SDK pubblicitari di terze parti |
| **Binari proprietari / GMS** | Zero Play Services, zero Firebase, zero ML Kit (usa Tesseract 5 Apache-2.0 + ZXing) | ML Kit Text Recognition v2, ML Kit Barcode Scanning, Credential Manager e Firebase Auth rigorosamente isolati sotto `src/play/` |
| **Backup e ripristino** | Backup e ripristino JSON portatile sia in `foss` che in `play` | Backup e ripristino JSON portatile + backup cloud crittografato facoltativo |

---

## Superpoteri nativi Android

- **Widget Home Jetpack Glance (`SnapIndexWidget`)**: fissa la tua carta d'imbarco attiva, biglietto QR o coupon come scheda sulla schermata Home con barra `Cerca negli screenshot…` in 1 tocco.
- **Riquadro Impostazioni rapide (`SnapIndexTileService`)**: aggiunge `Indicizza e fissa l'ultimo screenshot` al pannello delle Impostazioni rapide di Android per indicizzare e fissare subito l'ultima cattura.
- **Destinazione di condivisione Android (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)**: condividi una o più immagini `image/*` da qualsiasi galleria, browser o app di messaggistica direttamente in SnapIndex per OCR, estrazione chip e archiviazione immediata.
- **Scorciatoia statica app (`shortcuts.xml`)**: tieni premuta l'icona del launcher su `Cerca negli screenshot` per avviare subito la ricerca istantanea.

---

## Compilare dal codice sorgente

Richiede **JDK 17** e **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compila l'APK debug FOSS 100% open source (zero Play Services / Firebase)
./gradlew assembleFossDebug

# Esegui i test unitari locali JVM e Robolectric/Compose
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

Per eseguire l'analisi statica completa e la suite di test:

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Licenza

SnapIndex è distribuito sotto [Apache License, Version 2.0](../../LICENSE).
