# Design Identity — SnapIndex

- **Archetype**: **Editorial Index Card Deck** — a newsroom library-card catalogue for your screenshots.
  Every screenshot becomes a physical, ruled index card that stacks, slides and files itself away.
- **Brand Mood**: calm, archival, quietly clever. Warm newsprint, deep ink, a highlighter in your hand.
  Never glossy, never "AI purple gradient"; the intelligence is shown as marginalia, not chrome.
- **Primary & Accent Palette (Light / Dark)**
  - Light ("Newsprint"): paper `#FAF8F4`, card `#FFFFFF` with `#E7E2D8` rule lines, ink `#18181B`, muted ink `#5B5B63`.
  - Dark ("Press Room"): paper `#121214`, card `#1C1C20`, ink `#F3F1EC`, rule `#2E2E34`.
  - **Highlighter Mint `#10B981`** — copy-style entity pills (OTP, promo, tracking, Wi-Fi).
  - **Electric Indigo `#4F46E5`** — navigate-style entity pills (URL, phone, date, e-mail) and Pro marks.
  - Dynamic color: off by default (identity first); pills always keep mint / indigo.
- **Typography Pairing** (all bundled OFL fonts in `res/font/`, zero runtime downloads)
  - Headlines / masthead: **Instrument Serif** (regular + italic).
  - Card body / OCR excerpts: **Newsreader**.
  - UI labels / buttons: **IBM Plex Sans** (Regular / Medium / SemiBold).
  - Codes, OTPs, amounts: **JetBrains Mono**.
- **Signature Micro-Interaction & Haptics**
  - Index-card stacking: cards are "dealt from the deck" with a staggered slide and a small tilt that settles flat.
  - **Tactile swipe-to-archive**: custom spring drag — the card follows the finger, rubber-bands, and either snaps back
    (`Spring.DampingRatioMediumBouncy`) or flies off with a `CONFIRM` haptic past the 38 % threshold.
  - Entity pills give `CONTEXT_CLICK` haptics; copy confirms with a snackbar-free "Copied" label morph.
- **Native Android Superpowers**
  - **Glance Home-Screen Widget**: pinned boarding pass / QR / coupon card + 1-tap search bar.
  - **Quick Settings Tile**: `Index & Pin Latest Screenshot`.
  - **Share Target**: share any image into SnapIndex to OCR + file it instantly.
  - App Shortcut: `Search screenshots`.
- **Accessibility & Layout**
  - Edge-to-edge with `WindowInsets`; every tap target >= 48 dp; adaptive 1-column (compact) / 2-column deck (>= 600 dp).
  - Contrast >= 4.5:1: ink text on mint pills, white text on indigo pills.
  - Every swipe action has a visible archive-button equivalent for TalkBack and switch access.
- **Zero login wall**: opens straight into the demo deck + search. Google sign-in lives only in Settings -> Sync (Play flavor).
