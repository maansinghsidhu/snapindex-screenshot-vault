# SnapIndex — Complete Button, Feature & Screen Audit Matrix

**App**: SnapIndex (`com.snapindex` [Play] / `io.appfactory.snapindex` [FOSS])  
**Stack**: Native Kotlin + Jetpack Compose + Material 3 (`foss` & `play` dual flavors)  
**Audit Date**: 2026-12-05

---

## Summary of Code Audit & Fixes Applied

| # | Location | Issue Found | Fix Applied |
|---|---|---|---|
| 1 | `ui/components/SettingsDialogs.kt` (`SettingsIntentActions`) | Play Store URLs (`STORE_WEB_URL`, `market://details?id=...`) hardcoded `io.appfactory.snapindex` instead of the Play flavor package ID (`com.snapindex`). | Switched to `context.packageName` so Play builds point to `com.snapindex` while FOSS opens the GitHub repo. |
| 2 | `ui/screens/SnapIndexViewModel.kt` | Five catch blocks (`pin`, `archive`, `deleteEntry`, `clearArchived`, `runPurgeNow`) used hardcoded English fallback strings when `err.message == null`. | Added `msg_pin_error`, `msg_archive_error`, `msg_delete_error`, `msg_clear_archive_error`, `msg_purge_error` across all 13 `values*/strings.xml` locales and wired `showResMessage(...)`. |
| 3 | `ui/screens/SettingsScreen.kt` (`syncSummaryLine`) | Used fixed `"MMM d, h:mm a"` pattern instead of locale-aware date/time formatting. | Replaced with `DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())`. |
| 4 | `ui/screens/*.kt` & `ui/components/SettingsDialogs.kt` | Several button labels had `maxLines = 1` (risking truncation on `de`/`fr`/`es`/`pt-BR`/`tr`), `EmptyDeckCard` wrapped text left-aligned, and `LanguageSectionCard` lacked spacing between language name and "Change". | Updated wrap-prone buttons to `maxLines = 2`, centered `EmptyDeckCard` text, and added `Arrangement.spacedBy(12.dp)` in `LanguageSectionCard`. |
| 5 | `res/values-{de,in,it,ja,ko,tr}/strings.xml` | `sub_compare_title` still contained untranslated English `"Free vs. Pro"`. | Translated `sub_compare_title` natively in all 6 locales and verified 409/409 keys across all 13 locales via `validate_i18n.py`. |
| 6 | `ui/components/CardDetailSheet.kt`, `SettingsDialogs.kt`, `DeckScreen.kt`, `ToolsScreen.kt`, `SettingsScreen.kt`, `Cards.kt`, `AuthScreen.kt`, `LegalAndLicensesSheets.kt` | Missing `testTagsAsResourceId = true` on modal sheet/dialog roots and missing deterministic `testTag`s on several interactive controls. | Added `testTagsAsResourceId = true` on modal containers and deterministic `testTag`s across all interactive controls for full Maestro E2E coverage. |

---

## Complete Interactive Control Inventory

### 1. Global Chrome & Navigation (`AppRoot.kt`, `Cards.kt`)

| Control / Tag | Screen | Expected Real Function | Code Status |
|---|---|---|---|
| `nav_deck` | Bottom Bar / Nav Rail | Switch active tab to Deck; auto-lock Private Vault if leaving Tools. | Verified Working |
| `nav_tools` | Bottom Bar / Nav Rail | Switch active tab to Tools (Receipts, Purge, Vault, Archive). | Verified Working |
| `nav_settings` | Bottom Bar / Nav Rail | Switch active tab to Settings; auto-lock Private Vault if leaving Tools. | Verified Working |
| `badge_plan` (`FREE` / `PRO`) | Masthead | Open `AppOverlay.SUBSCRIPTION` (`SnapIndex Plans` screen). | Verified Working |
| Snackbar `Undo` (`action_undo`) | Global SnackbarHost | Restore the just-archived card back to active Deck. | Verified Working |

### 2. Deck Screen (`DeckScreen.kt`, `Cards.kt`)

| Control / Tag | Screen | Expected Real Function | Code Status |
|---|---|---|---|
| `search_input` | Deck | Live keyword search (SQLite FTS5 BM25) or Pro semantic vector search. | Verified Working |
| `btn_clear_search` | Deck | Clear search query and restore full active list. | Verified Working |
| `chip_semantic_search` | Deck | Free: open Subscription + show Pro notice snackbar. Pro: toggle semantic visual+text search mode. | Verified Working |
| Semantic suggestion `AssistChip`s (`blue sneakers`, `sushi receipt`, `boarding gate`) | Deck (Pro + Semantic) | Populate query with suggestion and run semantic search with match reason tags. | Verified Working |
| `chip_bucket_all` | Deck | Clear bucket filter and show all active cards. | Verified Working |
| `chip_bucket_receipts` / `codes_tickets` / `chats` / `links` / `memes` | Deck | Toggle bucket filter on active/search results. | Verified Working |
| `btn_grant_permission` (`Index my screenshots`) | Deck (Permission Banner) | Request `READ_MEDIA_IMAGES` / `READ_MEDIA_VISUAL_USER_SELECTED` / `READ_EXTERNAL_STORAGE` and index new screenshots. | Verified Working |
| `btn_pick_photos` (`Pick via Photo Picker`) | Deck (Permission Banner) | Launch Android Photo Picker (`PickMultipleVisualMedia`) and OCR/QR-index selected images. | Verified Working |
| `btn_empty_action` | Deck (Empty State) | Context-aware: `Clear filters`, `Load demo deck`, `Index my screenshots`, `Open Tools & Archive`, or `Re-index screenshots`. | Verified Working |
| `SwipeToArchive` gesture | Deck (Card) | Horizontal drag with rubber-band spring + haptic feedback -> archive card + show Undo snackbar. | Verified Working |
| `card-<key>` | Deck / Vault | Open `CardDetailSheet` for selected screenshot entity. | Verified Working |
| `pill-OTP` / `pill-PROMO` / `pill-TRACKING` | Card / Detail Sheet | Copy value to clipboard (with `IS_SENSITIVE` flag for OTP on API 33+) and morph pill inline to `Copied`. | Verified Working |
| `pill-WIFI` / `pill-URL` / `pill-PHONE` / `pill-EMAIL` / `pill-DATE` | Card / Detail Sheet | Launch Wi-Fi suggestion/copy, browser URL, dialer, email composer, or calendar insert intent. | Verified Working |
| `btn_pin_<key>` | Card Action Bar | Exclusively pin/unpin card to home-screen Glance widget and refresh widget. | Verified Working |
| `btn_vault_<key>` | Card Action Bar | Free: open Subscription screen. Pro: move card to Private Vault (`vaulted = true`) and hide from Deck/search/widget. | Verified Working |
| `btn_archive_<key>` | Card Action Bar | Move card to Archive (`archived = true`) and show Undo snackbar. | Verified Working |

### 3. Card Detail Bottom Sheet (`CardDetailSheet.kt`)

| Control / Tag | Screen | Expected Real Function | Code Status |
|---|---|---|---|
| `btn_detail_close` | Card Detail Sheet | Dismiss modal bottom sheet. | Verified Working |
| `EntityPill`s (`SMART ACTIONS`) | Card Detail Sheet | Execute all extracted smart entity actions for the card. | Verified Working |
| `btn_detail_copy_all` | Card Detail Sheet | Copy full recognised OCR text to clipboard and morph button to `Copied text`. | Verified Working |
| `SelectionContainer` | Card Detail Sheet | Native text selection / copy handles on recognised OCR text. | Verified Working |
| `btn_detail_pin` | Card Detail Sheet | Pin/unpin card to Glance widget; updates button label in-place. | Verified Working |
| `btn_detail_vault` | Card Detail Sheet | Free: open Subscription. Pro: move to or remove from Private Vault. | Verified Working |
| `btn_detail_share` | Card Detail Sheet | Open system `ACTION_SEND` chooser with card title and OCR text. | Verified Working |
| `btn_detail_archive` | Card Detail Sheet | Archive active card (closing sheet + showing Undo snackbar) or restore archived card. | Verified Working |

### 4. Tools Screen (`ToolsScreen.kt`)

| Control / Tag | Screen | Expected Real Function | Code Status |
|---|---|---|---|
| `btn_pro_lock_receipts` / `btn_pro_lock_purge` / `btn_pro_lock_vault` | Tools (Free) | Open `SubscriptionScreen` when tapped on Free tier. | Verified Working |
| `receipt_row_<key>` | Tools -> Receipts (Pro) | Open `CardDetailSheet` for the tapped receipt screenshot. | Verified Working |
| `btn_export_primary` / `btn_export_alt` | Tools -> Receipts (Pro) | Generate CSV or Markdown expense table and show live preview block. | Verified Working |
| `btn_copy_export` | Tools -> Receipts (Pro) | Copy generated CSV/Markdown payload to clipboard and morph to `Copied <Format>`. | Verified Working |
| `btn_share_export` | Tools -> Receipts (Pro) | Open Android share chooser with CSV/Markdown payload. | Verified Working |
| `chip_purge_off` / `chip_purge_days_7` / `chip_purge_days_30` | Tools -> Smart Purge (Pro) | Persist purge rule to DataStore, schedule/cancel `WorkManager` periodic job, and recompute preview counts. | Verified Working |
| `btn_run_purge` | Tools -> Smart Purge (Pro) | Execute immediate purge of eligible transient screenshots and show count report snackbar. | Verified Working |
| `btn_unlock_vault` | Tools -> Private Vault (Pro, Locked) | Trigger `BiometricVaultLock` authentication (or show localized lock-required notice if no screen lock is configured). | Verified Working |
| `btn_unvault_<key>` | Tools -> Private Vault (Pro, Unlocked) | Remove card from vault back to active Deck. | Verified Working |
| `btn_lock_vault` | Tools -> Private Vault (Pro, Unlocked) | Re-lock Private Vault and clear `FLAG_SECURE` window flag. | Verified Working |
| Archived row tap | Tools -> Archive | Open `CardDetailSheet` for archived item. | Verified Working |
| `btn_restore_<key>` | Tools -> Archive | Restore archived card back to active Deck. | Verified Working |
| `btn_delete_<key>` | Tools -> Archive | Permanently delete index entry and any orphaned shared image file. | Verified Working |
| `btn_clear_archive` | Tools -> Archive | Permanently delete all archived entries and show confirmation snackbar. | Verified Working |

### 5. Settings Screen, Dialogs & Legal Sheets (`SettingsScreen.kt`, `SettingsDialogs.kt`, `LegalAndLicensesSheets.kt`)

| Control / Tag | Screen | Expected Real Function | Code Status |
|---|---|---|---|
| `btn_foss_export_backup` / `btn_foss_restore_backup` | Settings -> Offline Privacy (FOSS) | Launch SAF `CreateDocument` / `OpenDocument` to export or restore JSON backup. | Verified Working |
| `btn_open_auth` | Settings -> Account (Play, Signed Out) | Open `AuthScreen`. | Verified Working |
| `btn_sync_now` | Settings -> Account (Play, Signed In) | Sync non-vaulted cards & prefs to Firestore / Preview store. | Verified Working |
| `btn_logout` | Settings -> Account (Play, Signed In) | Open `LogoutConfirmDialog` -> Sign out & reset local sync metadata. | Verified Working |
| `btn_delete_account` | Settings -> Account (Play, Signed In) | Open 2-step deletion confirmation dialogs -> reauth if required -> wipe cloud data & delete account. | Verified Working |
| `btn_open_subscription` | Settings -> Plan | Open `SubscriptionScreen`. | Verified Working |
| `chip_theme_system` / `chip_theme_light` / `chip_theme_dark` | Settings -> Preferences | Update and persist `ThemeMode` (`System`, `Newsprint`, `Press Room`) live. | Verified Working |
| `switch_paper_tint` | Settings -> Preferences | Toggle and persist Material You paper tint live. | Verified Working |
| `switch_haptics` | Settings -> Preferences | Toggle and persist tactile swipe/pill haptic feedback. | Verified Working |
| `chip_export_csv` / `chip_export_markdown` | Settings -> Preferences | Update and persist default receipt export format (`CSV` / `Markdown`). | Verified Working |
| `settings_language_card` | Settings -> Language | Open `LanguagePickerDialog` (`System Default` + all 13 locales). | Verified Working |
| `lang_option_<tag>` / `btn_lang_cancel` | Language Picker Dialog | Apply per-app locale via `LocaleManager` (API 33+) or `recreate()` (API < 33), or cancel. | Verified Working |
| `btn_grant_access` | Settings -> Indexing | Request media permissions when not granted. | Verified Working |
| `btn_reindex_now` | Settings -> Indexing | Check media permission and run incremental OCR/QR indexer. | Verified Working |
| `switch_demo_deck` | Settings -> Indexing | Toggle Demo screenshot deck ON/OFF (seeds or removes demo cards & refreshes widget). | Verified Working |
| `btn_export_backup` / `btn_import_backup` | Settings -> Data & Privacy | Launch SAF JSON backup export / import. | Verified Working |
| `btn_clear_cache` | Settings -> Data & Privacy | Open `ClearCacheConfirmDialog` -> delete `cacheDir` & evict thumbnail LRU cache -> show freed KB snackbar. | Verified Working |
| `btn_privacy_policy` | Settings -> Data & Privacy | Open `LegalDocumentSheet(PRIVACY_POLICY)`. | Verified Working |
| `btn_terms_service` | Settings -> Data & Privacy | Open `LegalDocumentSheet(TERMS_OF_SERVICE)`. | Verified Working |
| `btn_rate_app` | Settings -> About & Growth | FOSS: open GitHub repo. Play: open `market://details?id=com.snapindex` (with Play web fallback). | Fixed & Verified |
| `btn_share_app` | Settings -> About & Growth | Open Android share chooser with repo / Play Store link (`com.snapindex`). | Fixed & Verified |
| `btn_send_feedback` | Settings -> About & Growth | Open `mailto:` email composer, or copy email to clipboard with snackbar confirmation if no mail app exists. | Verified Working |
| `btn_licenses` | Settings -> About & Growth | Open `OpenSourceLicensesSheet`. | Verified Working |
| `btn_sheet_close` / `btn_sheet_done` | Legal / Licenses Sheet | Dismiss bottom sheet. | Verified Working |
| `section_dev_preview` | Settings -> Developer & QA Preview | Expand/collapse runtime Free/Pro preview controls (Debug & FOSS builds). | Verified Working |
| `switch_pro_preview` | Settings -> Developer & QA Preview | Toggle runtime `AppTier.FREE` ↔ `AppTier.PRO` via `EntitlementRepository`. | Verified Working |

### 6. Subscription & Auth Overlays (`SubscriptionScreen.kt`, `AuthScreen.kt`)

| Control / Tag | Screen | Expected Real Function | Code Status |
|---|---|---|---|
| `btn_sub_back` | Subscription | Close overlay and clear transient status banner. | Verified Working |
| `plan_card_monthly` / `yearly` / `lifetime` | Subscription (Play) | Select `BillingPlan` and update CTA price. | Verified Working |
| `btn_upgrade_pro` / `btn_restore_purchases` / `btn_manage_subscription` | Subscription (Play) | Show billing status / restore purchases / open Play subscriptions page. | Verified Working |
| `link_sub_privacy` / `link_sub_terms` | Subscription | Open Privacy Policy / Terms of Service sheet directly over Subscription screen. | Verified Working |
| `btn_auth_back` / `btn_continue_offline` | Auth (Play) | Dismiss Auth overlay and continue in offline mode. | Verified Working |
| `tab_auth_signin` / `tab_auth_signup` | Auth (Play) | Toggle between Sign In and Create Account form modes. | Verified Working |
| `btn_google_signin` | Auth (Play) | Sign in or reauthenticate via Credential Manager / Firebase (or Local Preview fallback). | Verified Working |
| `input_auth_name` / `input_auth_email` / `input_auth_password` / `btn_toggle_password` | Auth (Play) | Form inputs + password visibility toggle. | Verified Working |
| `btn_forgot_password` / `btn_auth_submit` | Auth (Play) | Validate email / credentials and submit sign-in, account creation, password reset, or reauth delete. | Verified Working |

### 7. Native Android Superpowers

| Feature | Entry Point | Expected Real Function | Code Status |
|---|---|---|---|
| Glance Home-Screen Widget | `SnapIndexWidget` / `SnapIndexWidgetReceiver` | Render pinned card + smart chip + 1-tap `ACTION_SEARCH` bar. | Verified Working |
| Quick Settings Tile | `SnapIndexTileService` | Index & exclusively pin latest screenshot from notification shade and update widget. | Verified Working |
| Share Target | `MainActivity` (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`) | OCR/QR-index shared image(s) into Deck and open card detail. | Verified Working |
| App Shortcut | `shortcuts.xml` (`Search screenshots`) | Launch `MainActivity` with `ACTION_SEARCH` focusing the search input. | Verified Working |
