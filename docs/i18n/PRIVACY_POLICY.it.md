# SnapIndex — Informativa sulla privacy

**Ultimo aggiornamento:** 2026-12-03 · **ID pacchetto:** `io.appfactory.snapindex`

> **Lingue:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | **Italiano** | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Elaborazione degli screenshot sul dispositivo
Tutta l'estrazione OCR del testo, la decodifica QR, l'indicizzazione semantica dei concetti, l'analisi degli scontrini e il rilevamento dei chip intelligenti vengono eseguiti **al 100% localmente sul tuo dispositivo**. I file immagine originali dei tuoi screenshot non vengono mai caricati.

## 2. Accesso ai media strettamente limitato
SnapIndex legge solo la tua raccolta **Screenshot** (o le immagini condivise esplicitamente nell'app). Il tuo rullino fotografico personale e le altre cartelle non vengono mai scansionati.

## 3. Zero pubblicità e zero tracker
SnapIndex non contiene **alcun SDK pubblicitario**, **alcuna analitica comportamentale** e **alcuna libreria di tracciamento di terze parti**.

## 4. Modalità offline open source (Variante `foss`)
La build open source `foss` (distribuita su F-Droid, IzzyOnDroid e GitHub Releases) dichiara **zero permessi `INTERNET`**. Le schede indicizzate, il testo OCR, lo stato del Caveau privato e i backup JSON portatili rimangono esclusivamente nella memoria locale del dispositivo.

## 5. Sincronizzazione cloud facoltativa (Variante `play`)
L'accesso con account è strettamente facoltativo. Se scegli di accedere con Google o E-mail/Password nella build Google Play e tocchi **Sincronizza ora**, solo i metadati dell'indice OCR, i tag intelligenti, le schede fissate e le preferenze vengono salvati nel tuo database Firestore privato e isolato per tenant (`snapindex-screenshot-vault`). Puoi disconnetterti con un tocco o eliminare definitivamente il tuo account cloud e i dati sincronizzati in qualsiasi momento dalle **Impostazioni**.

## 6. Sicurezza del caveau locale e portabilità dei dati
- Gli screenshot inseriti nel **Caveau privato** richiedono l'autenticazione biometrica o con credenziali del dispositivo per essere visualizzati e attivano automaticamente la protezione cattura schermo Android (`FLAG_SECURE`) quando sbloccati.
- Esporta o ripristina il tuo indice in qualsiasi momento in formato JSON portatile direttamente dalle **Impostazioni**.
- Svuota le miniature memorizzate nella cache con un tocco senza intaccare le immagini originali o il testo indicizzato.
- Domande o richieste sulla privacy: `maanindersinghsidhu@gmail.com`.
