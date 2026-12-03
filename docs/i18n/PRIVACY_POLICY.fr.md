# SnapIndex — Politique de Confidentialité

**Dernière mise à jour :** 2026-12-03 · **ID de paquet :** `io.appfactory.snapindex`

> **Langues :** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | **Français** | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Traitement des captures sur l'appareil
Toute extraction de texte OCR, décodage QR, indexation sémantique par concepts, analyse de reçus et détection de puces intelligentes s'exécutent **100 % localement sur votre appareil**. Vos fichiers image d'origine ne sont jamais envoyés.

## 2. Accès aux médias strictement limité
SnapIndex lit uniquement votre collection **Captures** (ou les images que vous partagez explicitement vers l'application). Votre pellicule personnelle et les dossiers non liés ne sont jamais analysés.

## 3. Zéro publicité et zéro traceur
SnapIndex ne contient **aucun SDK publicitaire**, **aucune analyse comportementale** et **aucune bibliothèque de suivi tierce**.

## 4. Mode hors ligne open source (Variante `foss`)
La version open source `foss` (distribuée sur F-Droid, IzzyOnDroid et GitHub Releases) ne déclare **aucune permission `INTERNET`**. Les cartes indexées, le texte OCR, l'état du Coffre privé et les sauvegardes JSON portables restent exclusivement dans le stockage local de l'appareil.

## 5. Synchronisation cloud facultative (Variante `play`)
La connexion à un compte est strictement facultative. Si vous choisissez de vous connecter avec Google ou E-mail/Mot de passe dans la version Google Play et touchez **Synchroniser**, seules les métadonnées d'index OCR, les étiquettes intelligentes, les épingles et vos préférences sont enregistrées dans votre base Firestore privée et isolée (`snapindex-screenshot-vault`). Vous pouvez vous déconnecter en un geste ou supprimer définitivement votre compte cloud et vos données synchronisées à tout moment depuis **Paramètres**.

## 6. Sécurité du Coffre local et portabilité des données
- Les captures placées dans le **Coffre privé** exigent une authentification biométrique ou par code de l'appareil pour être consultées et activent automatiquement la protection Android contre les captures d'écran (`FLAG_SECURE`) lorsqu'elles sont déverrouillées.
- Exportez ou restaurez votre index à tout moment en JSON portable directement depuis **Paramètres**.
- Videz les miniatures en cache en un geste sans affecter les images d'origine ni le texte indexé.
- Questions ou demandes liées à la confidentialité : `maanindersinghsidhu@gmail.com`.
