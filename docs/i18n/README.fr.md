# SnapIndex : Recherche de captures

> **Recherche OCR instantanée hors ligne, puces intelligentes actionnables et mémoire éditoriale pour vos captures d'écran — zéro pub, zéro LLM lourd, zéro mur de connexion.**

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-SnapIndex-4F46E5?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=io.appfactory.snapindex)
[![F-Droid](https://img.shields.io/badge/F--Droid-SnapIndex-1976D2?logo=fdroid&logoColor=white)](https://f-droid.org/packages/io.appfactory.snapindex/)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-SnapIndex-10B981?logo=android&logoColor=white)](https://apt.izzysoft.de/fdroid/index/apk/io.appfactory.snapindex)
[![GitHub Releases](https://img.shields.io/badge/GitHub%20Releases-FOSS%20APK-18181B?logo=github&logoColor=white)](https://github.com/maansinghsidhu/snapindex-screenshot-vault/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-10B981.svg)](../../LICENSE)

SnapIndex est une application Android native en Kotlin + Jetpack Compose conçue autour d'une identité visuelle de **Fichier Éditorial** (`io.appfactory.snapindex`). Dotée de surfaces chaleureuses Papier journal clair et Salle de presse sombre, de pastilles d'entités Menthe surligneur et Indigo électrique, d'une physique tactile de glisser pour archiver et d'une typographie open source intégrée (Instrument Serif, Newsreader, IBM Plex Sans, JetBrains Mono), elle s'ouvre directement sur votre fichier de captures et votre barre de recherche — en se limitant strictement à votre dossier Captures pour garder votre pellicule ordonnée.

---

## Capacités clés : Gratuit vs. Pro sur l'appareil

SnapIndex indexe vos captures localement dans l'offre gratuite et inclut un sélecteur pratique à l'exécution `Free <-> Pro Preview` dans **Paramètres** pour évaluer chaque fonctionnalité sans mur payant.

| Capacité | Offre Gratuite | Offre Pro sur l'appareil |
| :--- | :--- | :--- |
| **OCR incrémental hors ligne et indexation QR** | Indexeur local rapide (Tesseract 5 + ZXing en `foss` ; ML Kit intégré en `play`) | Inclus |
| **Recherche plein texte et dossiers automatiques** | Recherche instantanée Room **FTS5** dans **Reçus**, **Codes et billets**, **Discussions**, **Liens**, **Mèmes** et **Autres** | Inclus + **Recherche sémantique sur l'appareil** (index cosinus léger de 128 dimensions par concepts/trigrammes avec motifs de correspondance) |
| **Puces intelligentes actionnables** | Copie en 1 geste des OTP, promos et suivis ; rejoindre Wi-Fi QR ; ouvrir URL, téléphone, e-mail et événements | Inclus |
| **Organisation du fichier et archives** | Glisser tactile pour archiver avec contrôles accessibles de restauration/suppression (images d'origine intactes) | **Règles de purge automatique par expiration** (archive les entrées temporaires 2FA, suivi et parking après 7 ou 30 jours) |
| **Extraction de reçus et dépenses** | Vue filtrée du dossier `Reçus` | Analyseur structuré de **Commerçant, Date, Taxe, Total et Devise** + export en 1 geste vers **CSV** et **Markdown** |
| **Protection des captures sensibles** | Stockage strictement sur l'appareil | **Coffre privé biométrique** (masque les cartes au coffre du fichier, de la recherche, du widget et des exports) |

---

## Garantie de confidentialité et isolation des variantes

SnapIndex impose une séparation stricte à la compilation entre ses variantes de produit `foss` et `play` :

| Garantie | Variante `foss` (F-Droid / IzzyOnDroid / GitHub) | Variante `play` (Google Play) |
| :--- | :--- | :--- |
| **Accès Internet / Réseau** | Zéro permission `INTERNET` ou `ACCESS_NETWORK_STATE` dans le manifeste fusionné ; 100 % hors ligne | `INTERNET` fusionné transitivement par Identity Platform Auth Tenant et base Firestore isolée (`snapindex-screenshot-vault`) uniquement pour la synchro cloud facultative |
| **Analyses, publicités et traceurs** | Zéro pub, zéro statistique, zéro télémétrie | Zéro pub, zéro SDK publicitaire tiers |
| **Binaires propriétaires / GMS** | Zéro Play Services, zéro Firebase, zéro ML Kit (utilise Tesseract 5 + ZXing sous Apache-2.0) | ML Kit Text Recognition v2 intégré, ML Kit Barcode Scanning, Credential Manager et Firebase Auth strictement dans `src/play/` |
| **Sauvegarde et restauration** | Sauvegarde et restauration JSON portables dans `foss` et `play` | Sauvegarde et restauration JSON portables + sauvegarde cloud chiffrée facultative |

---

## Atouts natifs Android

- **Widget d'accueil Jetpack Glance (`SnapIndexWidget`)** : Épinglez votre carte d'embarquement, billet QR ou coupon actif sous forme de fiche sur votre écran d'accueil avec une barre `Rechercher des captures…` en 1 geste.
- **Tuile des Paramètres rapides (`SnapIndexTileService`)** : Ajoute `Indexer et épingler la dernière capture` au volet des Paramètres rapides d'Android pour indexer et épingler votre dernière capture en un geste.
- **Cible de partage Android (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`)** : Partagez une ou plusieurs captures `image/*` depuis n'importe quelle galerie, navigateur ou messagerie directement dans SnapIndex pour appliquer l'OCR, extraire les puces intelligentes et classer aussitôt.
- **Raccourci statique d'application (`shortcuts.xml`)** : Appuyez longuement sur l'icône du lanceur pour `Rechercher des captures` et accéder directement à la recherche instantanée.

---

## Compiler depuis les sources

Nécessite **JDK 17** et **Android SDK Platform 35** (`minSdk = 26`, `targetSdk = 35`).

```bash
# Compiler l'APK debug FOSS 100 % open source (zéro Play Services / Firebase)
./gradlew assembleFossDebug

# Exécuter les tests unitaires locaux JVM et Robolectric/Compose
./gradlew testFossDebugUnitTest
./gradlew testPlayDebugUnitTest
```

Pour exécuter la suite complète d'analyse statique et de tests :

```bash
./gradlew spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossDebug
```

---

## Licence

SnapIndex est distribué sous la [Licence Apache, Version 2.0](../../LICENSE).
