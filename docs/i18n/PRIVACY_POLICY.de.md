# SnapIndex — Datenschutzerklärung

**Zuletzt aktualisiert:** 2026-12-03 · **Paket-ID:** `io.appfactory.snapindex`

> **Sprachen:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | **Deutsch** | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Screenshot-Verarbeitung auf dem Gerät
Sämtliche OCR-Textextraktion, QR-Decodierung, semantische Konzeptindexierung, Beleg-Analyse und Smart-Chip-Erkennung laufen **zu 100 % lokal auf deinem Gerät**. Deine Original-Screenshot-Dateien werden niemals hochgeladen.

## 2. Streng begrenzter Medienzugriff
SnapIndex liest ausschließlich deine **Screenshots**-Sammlung (oder Bilder, die du explizit in die App teilst). Deine persönliche Kameragalerie und andere Ordner werden niemals gescannt.

## 3. Keine Werbung & keine Tracker
SnapIndex enthält **keine Werbe-SDKs**, **keine Verhaltensanalysen** und **keine Tracking-Bibliotheken von Drittanbietern**.

## 4. Quelloffener Offline-Modus (`foss`-Flavor)
Der quelloffene `foss`-Build (verteilt über F-Droid, IzzyOnDroid und GitHub Releases) deklariert **keine `INTERNET`-Berechtigung**. Indexierte Karten, OCR-Text, der Status des Privaten Tresors und portable JSON-Backups verbleiben ausschließlich im lokalen Gerätespeicher.

## 5. Optionaler Cloud-Sync (`play`-Flavor)
Die Kontoanmeldung ist strikt optional. Wenn du dich im Google Play-Build mit Google oder E-Mail/Passwort anmeldest und auf **Jetzt synchronisieren** tippst, werden ausschließlich deine OCR-Index-Metadaten, Smart-Tags, angehefteten Karten und Einstellungen in deiner privaten, mandantenisolierten Firestore-Datenbank (`snapindex-screenshot-vault`) gespeichert. Du kannst dich jederzeit mit einem Tipp abmelden oder dein Cloud-Konto samt synchronisierter Daten in den **Einstellungen** dauerhaft löschen.

## 6. Sicherheit des lokalen Tresors & Datenportabilität
- Screenshots im **Privaten Tresor** erfordern zur Ansicht eine Authentifizierung per Biometrie oder Gerätesperre und aktivieren im entsperrten Zustand automatisch den Android-Aufnahmeschutz (`FLAG_SECURE`).
- Exportiere oder stelle deinen Index jederzeit als portables JSON direkt über die **Einstellungen** wieder her.
- Leere zwischengespeicherte Vorschaubilder mit einem Tipp, ohne Originalbilder oder indexierten Text zu beeinflussen.
- Fragen oder Datenschutzanfragen: `maanindersinghsidhu@gmail.com`.
