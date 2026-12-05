# SnapIndex — Deep QA, Button & 13-Language Visual Audit Report

- **App**: SnapIndex (`io.appfactory.snapindex` [FOSS] / `com.snapindex` [Play])
- **Repository**: `https://github.com/maansinghsidhu/snapindex-screenshot-vault`
- **Pull Request**: `#3` (`feat/deep-qa-button-i18n-audit` -> `main`)
- **Final 100% Green CI Run**: https://github.com/maansinghsidhu/snapindex-screenshot-vault/actions/runs/47567037889
- **Artifact Bundle Verified**: `ci-review-artifacts-47567037889` (`40` button screenshots + `26` locale screenshots + `buttons_contact_sheet.png` + `i18n_contact_sheet.png`)
- **Audit Date**: 2026-12-05

---

## 1. CI & Automated Gate Summary (100% Green)

| Gate | Stage | Outcome |
|---|---|---|
| `spotlessCheck` | Stage 1 | Passed |
| `detekt` | Stage 1 | Passed |
| `lintFossDebug` | Stage 1 | Passed |
| `testFossDebugUnitTest` (JVM + Robolectric UI suite) | Stage 1 | Passed |
| `testPlayDebugUnitTest` (JVM + Robolectric UI suite) | Stage 1 | Passed |
| `assembleFossRelease` & `assemblePlayRelease` (R8) | Stage 2 | Passed |
| FOSS Binary Purity Check (`fossRelease`) | Stage 2 | Passed |
| KVM API 33 Emulator Maestro E2E (`01-deck-and-detail-buttons`, `02-tools-pro-and-archive`, `03-settings-preferences-and-dialogs`) | Stage 2 | Passed |
| KVM API 33 Emulator Maestro Play Flow (`.maestro/play/01-play-auth-and-plans`) | Stage 2 | Passed |
| 13-Locale KVM Emulator Sweep (`en`..`ar`, 2 screens each) + `adb logcat` `FATAL EXCEPTION` check | Stage 2 | Passed (0 crashes) |

---

## 2. Button & Screen Verification (Real KVM Emulator Screenshots)

Every interactive screen, tab, dialog, bottom sheet, Pro gate, Play auth/subscription flow, and deck/tools action was executed against compiled `fossDebug` and `playDebug` APKs on an API 33 KVM emulator:

| Screenshot | Flow / Controls Exercised | Observed Functional & Visual Verdict |
|---|---|---|
| `01_deck_initial.png` | Cold launch (`io.appfactory.snapindex`), `Masthead` (`11 CARDS`), `SearchHeader`, bucket filter row, demo deck cards | Pass — crisp Newsprint surface, zero clipping or status bar overlap |
| `02_subscription_free_foss.png` | `badge_plan` -> `SubscriptionScreen` (`SnapIndex Plans`, `Free vs. Pro`, `OPEN-SOURCE FOSS EDITION`) | Pass — Free tier table & FOSS disclosure rendered cleanly |
| `03_sub_privacy_sheet.png` | `link_sub_privacy` -> `LegalDocumentSheet` (`Privacy Policy`), `btn_sheet_done` | Pass — scrollable modal sheet with clear `Done` dismissal |
| `04_sub_terms_sheet.png` | `link_sub_terms` -> `LegalDocumentSheet` (`Terms of Service`), `btn_sheet_close` | Pass — clean typography and close control |
| `05_deck_search_nigiri.png` | `search_input` query `"nigiri"`, `btn_clear_search` | Pass — FTS5 search filtered deck to `Sakura Nigiri House` only |
| `06_deck_bucket_receipts.png` | `chip_bucket_receipts` (`Receipts 2`) | Pass — filtered deck to receipt cards (`Sakura Nigiri House`, `Blue Pegasus order`) |
| `07_deck_bucket_codes.png` | `chip_bucket_codes_tickets` (`Codes & Tickets 6`), reset via `chip_bucket_all` | Pass — filtered deck to codes/tickets only |
| `08_deck_pill_copied.png` | `pill-PROMO` (`SAVE25NOW`) inline copy | Pass — pill morphed to green `Copied` state with checkmark & updated `contentDescription` |
| `09_deck_card_pinned.png` | `btn_pin_demo:sushi` toggle + scroll to top | Pass — card promoted to index 0 with `PINNED · RECEIPTS · 2D AGO` and `11 CARDS · 1 pinned` in Masthead |
| `10_deck_archived_undo.png` | `btn_archive_demo:sushi`, `Filed to archive` snackbar, `Undo` restore | Pass — card removed (`10 CARDS`), snackbar `Undo` restored `Sakura Nigiri House` |
| `11_detail_sheet.png` | `card-demo:sushi` -> `CardDetailSheet` | Pass — OCR block, smart action pills, and 4 action buttons rendered cleanly |
| `12_detail_copy_all.png` | `btn_detail_copy_all` -> `Copied text`, `btn_detail_close` | Pass — inline confirmation shown and sheet dismissed back to Deck |
| `13_detail_pin.png` | `btn_detail_pin` toggle (`Pin widget` -> `Unpin`) & `btn_detail_archive` + `Undo` | Pass — real pin toggle inside detail sheet + archive/undo round-trip |
| `14_tools_free_locked.png` | `nav_tools` -> `ToolsScreen` Pro-locked cards (`Receipts`, `Auto-expire`, `Private vault`) | Pass — Pro locks displayed when `isPro == false` |
| `15_tools_archive_restored.png` | Tools archive row `btn_restore_*` -> card restored | Pass — archive emptied (`Nothing archived`) and deck restored |
| `16_settings_pro_enabled.png` | `nav_settings` -> `Developer & QA Preview` `switch_pro_preview` ON | Pass — Masthead badge switched to `PRO` |
| `17_deck_semantic_results.png` | `chip_semantic_search` + suggestion chip `blue sneakers` | Pass — semantic matches returned with `Match: Blue hue · Footwear · Visual: blue` |
| `18_deck_moved_to_vault.png` | `btn_vault_demo:sushi` -> moved to Private Vault | Pass — snackbar `Moved to Private Vault` shown and card removed from active deck |
| `19_tools_receipts_csv.png` | `btn_export_primary` (`Export CSV`), `receipt_row_*`, `btn_copy_export` | Pass — CSV preview generated (`snapindex-expenses.csv`) and copied |
| `20_tools_receipts_md.png` | `btn_export_alt` (`Export Markdown`) | Pass — Markdown receipt summary table generated |
| `21_tools_purge_preview.png` | `chip_purge_7` (`7 days`) | Pass — dry-run preview count updated dynamically |
| `22_tools_purge_executed.png` | `btn_run_purge` (`Run purge now`) | Pass — purge executed (`Archived 0 · cleared 0 index entries` snackbar) |
| `23_tools_vault_lock_notice.png` | `btn_unlock_vault` (`1 locked card(s)`) on emulator without PIN | Pass — clean device-credential guard snackbar (`Set a screen lock or biometric to use the vault`); unlock/lock tested under Robolectric |
| `24_tools_archive_cleared.png` | `btn_delete_*` & `btn_clear_archive` in Archive card | Pass — archived entry removed cleanly |
| `25_settings_top.png` | `nav_settings` -> Offline Privacy & Backup (`btn_foss_export_backup`, `btn_foss_restore_backup`) | Pass — top cards and FOSS actions laid out cleanly |
| `26_settings_dark_theme.png` | `chip_theme_dark` (`Press Room`), `switch_paper_tint`, `switch_haptics`, `chip_export_csv/md` | Pass — Press Room dark palette applied cleanly across chrome and cards |
| `27_settings_light_theme.png` | `chip_theme_light` (`Newsprint`) + `chip_theme_system` | Pass — Newsprint light palette restored |
| `28_settings_language_dialog.png` | `btn_language_picker` -> `LanguageDialog` | Pass — all 13 languages + `System Default` displayed with clean spacing |
| `29_deck_empty_state.png` | `switch_demo_deck` OFF -> Deck empty state + `btn_empty_action` (`Load demo deck`) | Pass — centered empty state card and one-tap demo reload verified |
| `30_settings_clear_cache_dialog.png` | `btn_clear_cache` -> `ClearCacheDialog` confirm/cancel | Pass — confirmation dialog opened and cleared cache cleanly |
| `31_settings_privacy_policy.png` | `btn_settings_privacy` -> `LegalDocumentSheet` | Pass — privacy policy sheet opened & dismissed |
| `32_settings_terms_service.png` | `btn_settings_terms` -> `LegalDocumentSheet` | Pass — terms sheet opened & dismissed |
| `33_settings_licenses.png` | `btn_settings_licenses` -> `OpenSourceLicensesSheet` | Pass — CameraX, ML Kit/Tesseract, Room, Compose, Maestro/MIT/Apache notices shown |
| `34_settings_feedback.png` | `btn_send_feedback` | Pass — fired Android `ACTION_SENDTO` intent and opened Gmail composer flow |
| `35_play_sub_monthly.png` | `com.snapindex` `badge_plan` -> `SubscriptionScreen` Monthly/Yearly/Lifetime tiers | Pass — Play tier pricing & `BEST VALUE · SAVE 44%` badge rendered |
| `36_play_sub_upgrade.png` | `btn_sub_upgrade`, `btn_sub_restore`, `btn_sub_manage` | Pass — Play preview billing notice shown (`Google Play checkout is opening soon...`) |
| `37_play_auth_signin.png` | `btn_auth_open` (`Sign In / Account`) | Pass — Google Sign-In, Email/Password, Forgot Password, and Offline Mode CTA rendered |
| `38_play_auth_create.png` | `auth_mode_signup` toggle (`Create Account`) | Pass — Name + Email + Password registration mode toggled cleanly |
| `39_play_settings_signed_in.png` | `btn_auth_google` (Play Local Preview fallback) | Pass — `Google Preview User` (`preview@snapindex.app`) signed-in card shown |
| `40_play_settings_synced.png` | `btn_cloud_sync_now` -> `Synced 11 local card(s)` -> `btn_log_out` -> `btn_delete_account` | Pass — real sync state timestamp update, log-out, and account deletion verified |

> **System-Dialog & Permission Controls**: OS-managed pickers (`btn_grant_permission`, `btn_pick_photos`, `btn_foss_export_backup`, `btn_foss_restore_backup`, `btn_share_feedback` share chooser) and App Shortcuts / Glance Widget triggers were additionally verified in `AppRootUiTest.kt` and `RepositoryAndViewModelTest.kt` during Stage 1.

---

## 3. 13-Language Visual & RTL Audit (`en, es, pt-BR, fr, de, it, ja, ko, zh-CN, hi, id, tr, ar`)

Validated statically (`python scripts/validate_i18n.py snapindex-screenshot-vault` — `[PASS]`, 409/409 keys, valid format specifiers, zero untranslated leftovers, `android:supportsRtl="true"`) AND visually on API 33 KVM emulator across both Deck (`_01_home.png`) and Settings (`_02_settings.png`):

| Locale | Home Screenshot | Settings Screenshot | Visual, Script, Overflow & RTL Verdict |
|---|---|---|---|
| `en` | `i18n/en_01_home.png` | `i18n/en_02_settings.png` | Pass — baseline English serif/mono editorial hierarchy crisp |
| `es` | `i18n/es_01_home.png` | `i18n/es_02_settings.png` | Pass — long Spanish button labels (`Comparar planes y gestionar suscripción`, `GRATIS`) wrap cleanly without clipping |
| `pt-BR` | `i18n/pt-BR_01_home.png` | `i18n/pt-BR_02_settings.png` | Pass — `Configurações`, `Comparar planos e gerenciar assinatura`, and `GRÁTIS` fit cleanly |
| `fr` | `i18n/fr_01_home.png` | `i18n/fr_02_settings.png` | Pass — French guillemets/accents and multi-word buttons render without truncation |
| `de` | `i18n/de_01_home.png` | `i18n/de_02_settings.png` | Pass — compound German strings (`Einstellungen`, `Tarife vergleichen & Abo verwalten`, `Belege 2`) fit cleanly |
| `it` | `i18n/it_01_home.png` | `i18n/it_02_settings.png` | Pass — Italian UI chrome (`Impostazioni`, `Confronta piani e gestisci abbonamento`) clean |
| `ja` | `i18n/ja_01_home.png` | `i18n/ja_02_settings.png` | Pass — fixed Masthead single-line sizing renders `スナップインデックス` on 1 crisp line; zero clipping |
| `ko` | `i18n/ko_01_home.png` | `i18n/ko_02_settings.png` | Pass — Hangul (`스냅인덱스`, `설정`, `JSON 백업 내보내기`) sharp and properly spaced |
| `zh-CN` | `i18n/zh-CN_01_home.png` | `i18n/zh-CN_02_settings.png` | Pass — Simplified Chinese (`截屏索引`, `设置`, `全部 11`) clean with zero tofu glyphs |
| `hi` | `i18n/hi_01_home.png` | `i18n/hi_02_settings.png` | Pass — Devanagari (`स्नैपइंडेक्स`, `सेटिंग्स`, `रसीदें 2`) crisp without ascender/descender clipping |
| `id` | `i18n/id_01_home.png` | `i18n/id_02_settings.png` | Pass — Indonesian (`Setelan`, `Ekspor Cadangan JSON`) clean via `values-in` |
| `tr` | `i18n/tr_01_home.png` | `i18n/tr_02_settings.png` | Pass — Turkish diacritics (`Çevrimdışı Gizlilik`, `İ`, `ğ`, `ş`) render accurately |
| `ar` | `i18n/ar_01_home.png` | `i18n/ar_02_settings.png` | Pass (RTL) — full RTL mirroring verified: `سناب إندكس` anchored right, `FREE` badge left, bottom nav tab order reversed cleanly, directional alignment preserved |

> Note: Inside demo screenshot cards, sample OCR payloads (`Cafe Wi-Fi QR`, `Sakura Nigiri House`, URLs, tracking codes) are intentionally realistic English demo screenshot text, whereas all app chrome, bucket pills, timestamps (`منذ ١ يوم`, `vor 1 T.`, `1日前`), badges, buttons, and Settings sections are 100% localized.

---

## 4. Defects Found & Fixed During the Audit

1. **Wrong Play Store URL package ID (`SettingsDialogs.kt`)**: `SettingsIntentActions` hardcoded `io.appfactory.snapindex` for Google Play URLs instead of `context.packageName`, which would send Play Store users (`com.snapindex`) to the FOSS ID. Updated to `context.packageName`.
2. **Hardcoded English error fallback strings (`SnapIndexViewModel.kt`)**: Five catch blocks (`pin`, `archive`, `deleteEntry`, `clearArchived`, `runPurgeNow`) emitted English fallback strings on exceptions with null messages. Added `msg_pin_error`, `msg_archive_error`, `msg_delete_error`, `msg_clear_archive_error`, and `msg_purge_error` across all 13 locales via `showResMessage`.
3. **Untranslated `sub_compare_title` across 6 locales**: `values-{de,in,it,ja,ko,tr}/strings.xml` still had English `"Free vs. Pro"`. Translated natively in all 6 locales.
4. **Locale-unaware cloud sync timestamp (`SettingsScreen.kt`)**: Replaced hardcoded `"MMM d, h:mm a"` pattern in `syncSummaryLine` with `DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())`.
5. **Japanese Masthead title 2-line wrap (`AppRoot.kt`)**: `スナップインデックス` wrapped onto 2 lines at `headlineLarge`; scaled long titles (`appTitle.length > 9`) to `headlineMedium` with `maxLines = 1` (verified single-line in `ja_01_home.png`).
6. **Narrow-screen & long-locale wrapping guards (`SettingsScreen.kt`, `ToolsScreen.kt`, `DeckScreen.kt`, `SettingsDialogs.kt`, `SubscriptionScreen.kt`)**: Raised wrap-prone button labels from `maxLines = 1` to `maxLines = 2`, centered `EmptyDeckCard` text, and added `12.dp` spacing between language label and `Change` action.
7. **Accessibility & E2E timing/testability gaps**:
   - Exposed `"Copied"` accessibility semantics on `EntityPill` (`Cards.kt`), extended inline copy confirmation hold (`COPIED_HOLD_MS` / `COPY_HOLD_MS` / `COPY_RESET_MS`) to `12000L` and Undo snackbar duration to `SnackbarDuration.Long` so TalkBack users and Maestro flows reliably see confirmation past Android 13 clipboard overlays.
   - Added `testTagsAsResourceId = true` on modal sheet/dialog roots (`CardDetailSheet.kt`, `SettingsDialogs.kt`) and deterministic `testTag`s across interactive controls.
   - Fixed a non-deterministic Turbine `StateFlow` emission race in `RepositoryAndViewModelTest.kt`, fixed pointer overlap in `AppRootUiTest.kt`, and added 2 comprehensive Robolectric UI tests covering settings/dialogs/sheets/tools/vault flows.
