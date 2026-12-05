package io.appfactory.snapindex.ui.screens

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.snapindex.AppContainer
import io.appfactory.snapindex.R
import io.appfactory.snapindex.data.BackupEntityMapper
import io.appfactory.snapindex.data.IndexProgress
import io.appfactory.snapindex.data.ScreenshotEntity
import io.appfactory.snapindex.data.archive
import io.appfactory.snapindex.data.clearArchived
import io.appfactory.snapindex.data.delete
import io.appfactory.snapindex.data.pinExclusive
import io.appfactory.snapindex.data.previewPurgeCounts
import io.appfactory.snapindex.data.receipts
import io.appfactory.snapindex.data.restore
import io.appfactory.snapindex.data.runPurge
import io.appfactory.snapindex.data.searchSemanticDetailed
import io.appfactory.snapindex.data.setVaulted
import io.appfactory.snapindex.data.unpin
import io.appfactory.snapindex.domain.EntityType
import io.appfactory.snapindex.domain.ExportFormat
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.domain.ReceiptData
import io.appfactory.snapindex.domain.ReceiptExtractor
import io.appfactory.snapindex.domain.ScreenshotBucket
import io.appfactory.snapindex.domain.SmartEntity
import io.appfactory.snapindex.domain.SnapBackupCodec
import io.appfactory.snapindex.domain.ThemeMode
import io.appfactory.snapindex.platform.AccountState
import io.appfactory.snapindex.platform.AppTier
import io.appfactory.snapindex.platform.AuthCapabilities
import io.appfactory.snapindex.platform.AuthProvider
import io.appfactory.snapindex.platform.CloudSyncState
import io.appfactory.snapindex.platform.DeleteAccountResult
import io.appfactory.snapindex.ui.components.clearThumbnailCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets

enum class Tab { DECK, TOOLS, SETTINGS }

enum class AppOverlay {
    NONE,
    AUTH,
    REAUTH,
    SUBSCRIPTION,
    PRIVACY_POLICY,
    TERMS_OF_SERVICE,
    LICENSES,
}

data class ExportPayload(
    val format: String,
    val mime: String,
    val fileName: String,
    val text: String,
    @StringRes val formatRes: Int = R.string.export_format_csv,
)

data class SnackMessage(
    val text: String,
    val undoKey: String? = null,
    @StringRes val textRes: Int? = null,
    val formatArgs: List<Any> = emptyList(),
)

data class SnapUiState(
    val tab: Tab = Tab.DECK,
    val overlay: AppOverlay = AppOverlay.NONE,
    val query: String = "",
    val semanticMode: Boolean = false,
    val bucket: ScreenshotBucket? = null,
    val cards: List<ScreenshotEntity> = emptyList(),
    val matchReasons: Map<String, List<String>> = emptyMap(),
    val allActive: List<ScreenshotEntity> = emptyList(),
    val archived: List<ScreenshotEntity> = emptyList(),
    val vaulted: List<ScreenshotEntity> = emptyList(),
    val vaultUnlocked: Boolean = false,
    val selectedCard: ScreenshotEntity? = null,
    val tier: AppTier = AppTier.FREE,
    val isBillingLive: Boolean = false,
    val receipts: List<ReceiptData> = emptyList(),
    val export: ExportPayload? = null,
    val purgeRule: PurgeRule = PurgeRule.OFF,
    val purgePreviewCounts: Pair<Int, Int> = 0 to 0,
    val message: SnackMessage? = null,
    val indexing: IndexProgress = IndexProgress(),
    val hasPermission: Boolean = false,
    val account: AccountState = AccountState.SignedOut,
    val authCapabilities: AuthCapabilities = AuthCapabilities(isSignInSupported = false),
    val cloudSync: CloudSyncState = CloudSyncState(),
    val reauthEmail: String = "",
    val reauthProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    val isDeletingAccount: Boolean = false,
    val demoEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val paperTint: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val defaultExportFormat: ExportFormat = ExportFormat.CSV,
    val engineName: String = "",
) {
    val isPro: Boolean get() = tier == AppTier.PRO

    val bucketCounts: Map<ScreenshotBucket, Int>
        get() = allActive.groupingBy { it.bucketEnum }.eachCount()

    val pinnedCount: Int
        get() = allActive.count { it.pinned }
}

@OptIn(ExperimentalCoroutinesApi::class)
// UDF ViewModel coordinates Deck, Tools, Settings, Account, and Plan overlays from one reactive StateFlow.
@Suppress("TooManyFunctions")
class SnapIndexViewModel(
    private val container: AppContainer,
    private val savedState: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val _state =
        MutableStateFlow(
            SnapUiState(
                tab = savedState.get<String>(KEY_TAB)?.let { runCatching { Tab.valueOf(it) }.getOrNull() } ?: Tab.DECK,
                overlay =
                savedState
                    .get<String>(KEY_OVERLAY)
                    ?.let { runCatching { AppOverlay.valueOf(it) }.getOrNull() }
                    ?: AppOverlay.NONE,
                query = savedState.get<String>(KEY_QUERY).orEmpty(),
                semanticMode = savedState.get<Boolean>(KEY_SEMANTIC) ?: false,
                bucket = savedState.get<String>(KEY_BUCKET)?.let { ScreenshotBucket.fromName(it) },
                isBillingLive = container.entitlements.isBillingLive,
                authCapabilities = container.auth.capabilities,
                reauthEmail = savedState.get<String>(KEY_REAUTH_EMAIL).orEmpty(),
                reauthProvider =
                savedState
                    .get<String>(KEY_REAUTH_PROVIDER)
                    ?.let { runCatching { AuthProvider.valueOf(it) }.getOrNull() }
                    ?: AuthProvider.EMAIL_FIREBASE,
                engineName = container.indexer.engineName,
            ),
        )
    val state: StateFlow<SnapUiState> = _state.asStateFlow()

    private val repo = container.repository

    init {
        viewModelScope.launch {
            runCatching {
                if (container.settings.demoDeckEnabled.first()) repo.seedDemoDeck()
                savedState.get<String>(KEY_SELECTED_KEY)?.let { openCardByKey(it, switchToDeck = false) }
                refreshPermissionAndIndex()
            }
        }
        collect(repo.observeActive()) { s, v -> s.copy(allActive = v) }
        collect(repo.observeArchived()) { s, v -> s.copy(archived = v) }
        collect(repo.observeVaulted()) { s, v -> s.copy(vaulted = v) }
        collect(container.entitlements.tier) { s, v ->
            val unlocked = s.vaultUnlocked && v == AppTier.PRO
            val clearSelected = !unlocked && s.selectedCard?.vaulted == true
            if (clearSelected) savedState[KEY_SELECTED_KEY] = null
            s.copy(
                tier = v,
                vaultUnlocked = unlocked,
                selectedCard = if (clearSelected) null else s.selectedCard,
            )
        }
        collect(container.settings.purgeRule) { s, v -> s.copy(purgeRule = v) }
        collect(container.settings.demoDeckEnabled) { s, v -> s.copy(demoEnabled = v) }
        collect(container.settings.themeMode) { s, v -> s.copy(themeMode = v) }
        collect(container.settings.paperTint) { s, v -> s.copy(paperTint = v) }
        collect(container.settings.hapticsEnabled) { s, v -> s.copy(hapticsEnabled = v) }
        collect(container.settings.defaultExportFormat) { s, v -> s.copy(defaultExportFormat = v) }
        collect(container.auth.accountState) { s, v ->
            s.copy(account = v, authCapabilities = container.auth.capabilities)
        }
        collect(container.cloudSync.syncState) { s, v -> s.copy(cloudSync = v) }
        collect(container.indexer.progress) { s, v -> s.copy(indexing = v) }
        observeSearchPipeline()
        observePurgePreview()
    }

    private fun observeSearchPipeline() {
        viewModelScope.launch {
            _state
                .map { s -> SearchInputs(s.query, s.semanticMode, s.bucket, s.isPro, s.allActive) }
                .distinctUntilChanged()
                .mapLatest { inputs -> runSearch(inputs) }
                .collect { (cards, reasons) ->
                    _state.update { it.copy(cards = cards, matchReasons = reasons) }
                }
        }
    }

    private fun observePurgePreview() {
        viewModelScope.launch {
            _state
                .map { s -> Triple(s.purgeRule, s.allActive, s.archived) }
                .distinctUntilChanged()
                .mapLatest { (rule, _, _) -> runCatching { repo.previewPurgeCounts(rule) }.getOrDefault(0 to 0) }
                .collect { counts -> _state.update { it.copy(purgePreviewCounts = counts) } }
        }
    }

    private data class SearchInputs(
        val query: String,
        val semantic: Boolean,
        val bucket: ScreenshotBucket?,
        val pro: Boolean,
        val active: List<ScreenshotEntity>,
    )

    private suspend fun runSearch(i: SearchInputs): Pair<List<ScreenshotEntity>, Map<String, List<String>>> {
        if (i.query.isBlank()) {
            val filtered = if (i.bucket == null) i.active else i.active.filter { it.bucketEnum == i.bucket }
            return filtered to emptyMap()
        }
        return if (i.semantic && i.pro) {
            val hits = repo.searchSemanticDetailed(i.query)
            val filtered = if (i.bucket == null) hits else hits.filter { it.entity.bucketEnum == i.bucket }
            val entities = filtered.map { it.entity }
            val reasons = filtered.associate { it.entity.key to it.reasons }
            entities to reasons
        } else {
            val hits = repo.searchText(i.query)
            val filtered = if (i.bucket == null) hits else hits.filter { it.bucketEnum == i.bucket }
            filtered to emptyMap()
        }
    }

    private fun <T> collect(flow: Flow<T>, reducer: (SnapUiState, T) -> SnapUiState) {
        viewModelScope.launch { flow.collect { v -> _state.update { reducer(it, v) } } }
    }

    // Navigation & overlays

    fun selectTab(tab: Tab) {
        savedState[KEY_TAB] = tab.name
        _state.update { s ->
            val unlocked = if (tab == Tab.TOOLS) s.vaultUnlocked else false
            val clearSelected = !unlocked && s.selectedCard?.vaulted == true
            if (clearSelected) savedState[KEY_SELECTED_KEY] = null
            s.copy(
                tab = tab,
                vaultUnlocked = unlocked,
                selectedCard = if (clearSelected) null else s.selectedCard,
            )
        }
    }

    fun openOverlay(overlay: AppOverlay) {
        if (overlay == AppOverlay.AUTH && !container.auth.capabilities.isSignInSupported) return
        savedState[KEY_OVERLAY] = overlay.name
        _state.update { it.copy(overlay = overlay) }
    }

    fun closeOverlay() {
        savedState[KEY_OVERLAY] = AppOverlay.NONE.name
        _state.update { it.copy(overlay = AppOverlay.NONE) }
    }

    fun setQuery(q: String) {
        val bounded = q.take(MAX_SAVED_QUERY_LEN)
        savedState[KEY_QUERY] = bounded
        _state.update { it.copy(query = q) }
    }

    fun selectBucket(bucket: ScreenshotBucket?) {
        savedState[KEY_BUCKET] = bucket?.name
        _state.update { it.copy(bucket = bucket) }
    }

    fun clearFilters() {
        savedState[KEY_QUERY] = ""
        savedState[KEY_BUCKET] = null
        _state.update { it.copy(query = "", bucket = null) }
    }

    fun openSearch() = selectTab(Tab.DECK)

    fun toggleSemantic() {
        val s = _state.value
        if (!s.isPro) {
            openOverlay(AppOverlay.SUBSCRIPTION)
            showResMessage(R.string.msg_semantic_pro_required, "Semantic search is included with SnapIndex Pro")
        } else {
            val next = !s.semanticMode
            savedState[KEY_SEMANTIC] = next
            _state.update { it.copy(semanticMode = next) }
        }
    }

    fun openCard(entity: ScreenshotEntity) {
        if (entity.vaulted && !_state.value.vaultUnlocked) return
        savedState[KEY_SELECTED_KEY] = entity.key
        _state.update { it.copy(selectedCard = entity) }
    }

    fun openCardByKey(key: String, switchToDeck: Boolean = true) {
        viewModelScope.launch {
            val card = runCatching { repo.byKey(key) }.getOrNull() ?: return@launch
            if (card.vaulted && !_state.value.vaultUnlocked) return@launch
            if (switchToDeck) savedState[KEY_TAB] = Tab.DECK.name
            savedState[KEY_SELECTED_KEY] = card.key
            _state.update {
                it.copy(
                    tab = if (switchToDeck) Tab.DECK else it.tab,
                    selectedCard = card,
                )
            }
        }
    }

    fun closeCard() {
        savedState[KEY_SELECTED_KEY] = null
        _state.update { it.copy(selectedCard = null) }
    }

    // Smart entity actions, pin, archive

    fun onEntity(entity: SmartEntity) {
        val outcome = container.actions.perform(entity)
        val inlineCopyOnly = entity.type in setOf(EntityType.OTP, EntityType.PROMO, EntityType.TRACKING)
        if (!inlineCopyOnly) {
            _state.update { it.copy(message = SnackMessage(outcome)) }
        }
    }

    fun copyRawText(text: String) {
        container.actions.perform(SmartEntity(EntityType.PROMO, text))
    }

    fun showMessage(text: String) {
        _state.update { it.copy(message = SnackMessage(text)) }
    }

    fun showResMessage(@StringRes resId: Int, fallback: String, vararg args: Any) {
        _state.update {
            it.copy(message = SnackMessage(text = fallback, textRes = resId, formatArgs = args.toList()))
        }
    }

    fun pin(key: String, pinned: Boolean) {
        viewModelScope.launch {
            runCatching {
                if (pinned) repo.pinExclusive(key) else repo.unpin(key)
                container.refreshWidget()
                val refreshed =
                    if (_state.value.selectedCard?.key == key) repo.byKey(key) else _state.value.selectedCard
                val msg =
                    if (pinned) {
                        SnackMessage("Pinned to home-screen widget", textRes = R.string.msg_pinned_widget)
                    } else {
                        SnackMessage("Unpinned", textRes = R.string.msg_unpinned)
                    }
                _state.update { it.copy(selectedCard = refreshed, message = msg) }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                val msg = err.message
                if (msg != null) {
                    showMessage(msg)
                } else {
                    showResMessage(R.string.msg_pin_error, "Unable to update pin state")
                }
            }
        }
    }

    fun archive(key: String) {
        viewModelScope.launch {
            runCatching {
                repo.archive(key)
                container.refreshWidget()
                if (_state.value.selectedCard?.key == key) savedState[KEY_SELECTED_KEY] = null
                _state.update { s ->
                    s.copy(
                        selectedCard = if (s.selectedCard?.key == key) null else s.selectedCard,
                        message = SnackMessage("Filed to archive", undoKey = key, textRes = R.string.msg_filed_archive),
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                val msg = err.message
                if (msg != null) {
                    showMessage(msg)
                } else {
                    showResMessage(R.string.msg_archive_error, "Unable to archive screenshot")
                }
            }
        }
    }

    fun restore(key: String) {
        viewModelScope.launch { runCatching { repo.restore(key) } }
    }

    fun deleteEntry(key: String) {
        viewModelScope.launch {
            runCatching {
                repo.delete(key)
                container.refreshWidget()
                if (_state.value.selectedCard?.key == key) savedState[KEY_SELECTED_KEY] = null
                _state.update { s ->
                    s.copy(selectedCard = if (s.selectedCard?.key == key) null else s.selectedCard)
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                val msg = err.message
                if (msg != null) {
                    showMessage(msg)
                } else {
                    showResMessage(R.string.msg_delete_error, "Unable to delete entry")
                }
            }
        }
    }

    fun clearArchived() {
        viewModelScope.launch {
            runCatching {
                repo.clearArchived()
                showResMessage(R.string.msg_cleared_archive, "Cleared archived entries")
            }.onFailure { err ->
                if (err is CancellationException) throw err
                val msg = err.message
                if (msg != null) {
                    showMessage(msg)
                } else {
                    showResMessage(R.string.msg_clear_archive_error, "Unable to clear archive")
                }
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    // Indexing, share target & preferences

    fun refreshPermissionAndIndex() {
        val granted = container.source.hasPermission()
        _state.update { it.copy(hasPermission = granted) }
        if (granted) {
            viewModelScope.launch {
                val n = container.indexer.indexNew()
                if (n > 0) showResMessage(R.string.msg_indexed_new_format, "Indexed $n new screenshots", n)
            }
        }
    }

    fun importShared(uri: Uri) = importSharedBatch(listOf(uri))

    fun importSharedBatch(uris: List<Uri>) {
        viewModelScope.launch {
            var count = 0
            var lastKey: String? = null
            uris.forEach { uri ->
                val key = container.indexer.indexUri(uri)
                if (key != null) {
                    count++
                    lastKey = key
                }
            }
            val card = lastKey?.let { repo.byKey(it) }
            if (card != null) savedState[KEY_SELECTED_KEY] = card.key
            savedState[KEY_TAB] = Tab.DECK.name
            val msg =
                when {
                    count == 1 -> SnackMessage("Shared image indexed", textRes = R.string.msg_shared_one)
                    count > 1 ->
                        SnackMessage(
                            "Indexed $count shared images",
                            textRes = R.string.msg_shared_many_format,
                            formatArgs = listOf(count),
                        )
                    else -> SnackMessage("Could not read image", textRes = R.string.msg_shared_unreadable)
                }
            _state.update { it.copy(tab = Tab.DECK, selectedCard = card ?: it.selectedCard, message = msg) }
        }
    }

    fun setDemoDeck(enabled: Boolean) {
        viewModelScope.launch {
            container.settings.setDemoDeckEnabled(enabled)
            if (enabled) {
                repo.seedDemoDeck()
            } else {
                repo.removeDemoDeck()
                if (_state.value.selectedCard?.isDemo == true) {
                    savedState[KEY_SELECTED_KEY] = null
                    _state.update { it.copy(selectedCard = null) }
                }
                container.refreshWidget()
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.settings.setThemeMode(mode) }
    }

    fun setPaperTint(enabled: Boolean) {
        viewModelScope.launch { container.settings.setPaperTint(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { container.settings.setHapticsEnabled(enabled) }
    }

    fun setDefaultExportFormat(format: ExportFormat) {
        viewModelScope.launch { container.settings.setDefaultExportFormat(format) }
    }

    // Local backup & cache management

    fun exportBackupToUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val cards = repo.allCardsSnapshot().map(BackupEntityMapper::toBackupCard)
                val json = SnapBackupCodec.encode(cards, System.currentTimeMillis(), source = "SnapIndex Backup")
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(StandardCharsets.UTF_8))
                } ?: throw IOException("Unable to open backup destination")
                showResMessage(
                    R.string.msg_backup_exported_format,
                    "Exported ${cards.size} card(s) to JSON backup",
                    cards.size,
                )
            } catch (err: CancellationException) {
                throw err
            } catch (_: IOException) {
                showResMessage(R.string.msg_backup_save_io_error, "Storage error while saving backup file")
            } catch (_: SecurityException) {
                showResMessage(R.string.msg_backup_save_perm_error, "Permission denied while saving backup file")
            }
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val raw =
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        readBoundedUtf8(input, MAX_BACKUP_READ_BYTES)
                    } ?: throw IOException("Unable to open backup file")
                val payload = SnapBackupCodec.decode(raw)
                val imported = repo.importBackupCards(payload.cards)
                container.refreshWidget()
                if (imported > 0) {
                    showResMessage(
                        R.string.msg_backup_restored_format,
                        "Restored $imported new card(s) from backup",
                        imported,
                    )
                } else {
                    showResMessage(
                        R.string.msg_backup_already_in_deck_format,
                        "All ${payload.cards.size} backup card(s) are already in your deck",
                        payload.cards.size,
                    )
                }
            } catch (err: CancellationException) {
                throw err
            } catch (_: IOException) {
                showResMessage(R.string.msg_backup_read_error, "Unable to read selected backup file")
            } catch (_: SecurityException) {
                showResMessage(R.string.msg_backup_access_denied, "Access denied for selected backup file")
            } catch (_: SerializationException) {
                showResMessage(R.string.msg_backup_invalid_format, "Invalid SnapIndex JSON backup format")
            } catch (err: IllegalArgumentException) {
                val msg = err.message
                if (msg != null) {
                    showMessage(msg)
                } else {
                    showResMessage(R.string.msg_backup_unsupported, "Unsupported or corrupted backup file")
                }
            }
        }
    }

    fun clearCache(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            val freedBytes = deleteDirectoryContents(context.cacheDir)
            withContext(Dispatchers.Main) { clearThumbnailCache() }
            val kb = (freedBytes / BYTES_PER_KB).coerceAtLeast(0L)
            if (kb > 0) {
                showResMessage(R.string.msg_cache_cleared_kb_format, "Cleared $kb KB of cached thumbnails", kb)
            } else {
                showResMessage(R.string.msg_cache_cleared, "Thumbnail cache cleared")
            }
        }
    }

    // Tier & Plan

    fun setTier(tier: AppTier) {
        viewModelScope.launch {
            container.entitlements.setPreviewTier(tier)
            if (tier == AppTier.PRO) {
                loadReceipts()
            } else {
                savedState[KEY_SEMANTIC] = false
                _state.update { it.copy(semanticMode = false, export = null) }
            }
        }
    }

    // Pro tools: receipts, purge, vault

    fun loadReceipts() {
        viewModelScope.launch { _state.update { it.copy(receipts = repo.receipts()) } }
    }

    fun export(markdown: Boolean) {
        val s = _state.value
        if (!s.isPro) return
        viewModelScope.launch {
            val receipts = repo.receipts()
            val payload =
                if (markdown) {
                    ExportPayload(
                        "Markdown",
                        "text/markdown",
                        "snapindex-expenses.md",
                        ReceiptExtractor.toMarkdown(receipts),
                        R.string.export_format_markdown,
                    )
                } else {
                    ExportPayload(
                        "CSV",
                        "text/csv",
                        "snapindex-expenses.csv",
                        ReceiptExtractor.toCsv(receipts),
                        R.string.export_format_csv,
                    )
                }
            _state.update { it.copy(receipts = receipts, export = payload) }
        }
    }

    fun setPurgeRule(rule: PurgeRule) {
        if (!_state.value.isPro) return
        viewModelScope.launch {
            runCatching {
                container.settings.setPurgeRule(rule)
                container.purgeScheduler.apply(rule)
            }
        }
    }

    fun runPurgeNow() {
        if (!_state.value.isPro) return
        viewModelScope.launch {
            runCatching {
                val report = repo.runPurge(_state.value.purgeRule)
                container.refreshWidget()
                val msg = "Archived ${report.archived} · cleaned ${report.deletedEntries} index entries"
                showResMessage(R.string.msg_purge_report_format, msg, report.archived, report.deletedEntries)
            }.onFailure { err ->
                if (err is CancellationException) throw err
                val msg = err.message
                if (msg != null) {
                    showMessage(msg)
                } else {
                    showResMessage(R.string.msg_purge_error, "Unable to run smart purge")
                }
            }
        }
    }

    fun unlockVault() {
        if (!_state.value.isPro) return
        if (!container.vaultLock.isAvailable()) {
            showResMessage(R.string.msg_vault_no_lock, "Set a screen lock or biometric to use the vault")
            return
        }
        container.vaultLock.authenticate { ok ->
            _state.update {
                val lockedMsg = SnackMessage("Vault stayed locked", textRes = R.string.msg_vault_stayed_locked)
                it.copy(vaultUnlocked = ok, message = if (ok) null else lockedMsg)
            }
        }
    }

    fun lockVault() {
        _state.update { s ->
            val clearSelected = s.selectedCard?.vaulted == true
            if (clearSelected) savedState[KEY_SELECTED_KEY] = null
            s.copy(vaultUnlocked = false, selectedCard = if (clearSelected) null else s.selectedCard)
        }
    }

    fun moveToVault(key: String, vaulted: Boolean) {
        if (!_state.value.isPro) {
            openOverlay(AppOverlay.SUBSCRIPTION)
            return
        }
        viewModelScope.launch {
            repo.setVaulted(key, vaulted)
            container.refreshWidget()
            if (vaulted && _state.value.selectedCard?.key == key) savedState[KEY_SELECTED_KEY] = null
            _state.update { s ->
                s.copy(
                    selectedCard = if (s.selectedCard?.key == key && vaulted) null else s.selectedCard,
                    message =
                    SnackMessage(
                        if (vaulted) "Moved to Private Vault" else "Removed from vault",
                        textRes = if (vaulted) R.string.msg_vault_moved else R.string.msg_vault_removed,
                    ),
                )
            }
        }
    }

    // Optional account & cloud sync

    fun syncNow() {
        val current = _state.value.account as? AccountState.SignedIn ?: return
        viewModelScope.launch {
            container.cloudSync.syncNow(current.uid).fold(
                onSuccess = { syncState -> syncState.message?.let { showMessage(it) } },
                onFailure = { err ->
                    val msg = err.message
                    if (msg != null) {
                        showMessage(msg)
                    } else {
                        showResMessage(R.string.msg_sync_failed, "Cloud sync couldn't finish right now.")
                    }
                },
            )
        }
    }

    fun signOut() {
        viewModelScope.launch {
            container.auth.signOut()
            container.cloudSync.resetLocalSyncMetadata()
            showResMessage(R.string.msg_signed_out, "Signed out. Your on-device screenshots and index stay safe.")
        }
    }

    fun deleteAccount() {
        if (_state.value.isDeletingAccount) return
        viewModelScope.launch {
            _state.update { it.copy(isDeletingAccount = true) }
            when (val result = container.auth.deleteAccount { uid -> container.cloudSync.deleteUserCloudData(uid) }) {
                DeleteAccountResult.Success -> {
                    container.cloudSync.resetLocalSyncMetadata()
                    _state.update { it.copy(isDeletingAccount = false) }
                    showResMessage(
                        R.string.msg_account_deleted,
                        "Account permanently deleted. Continuing in offline mode.",
                    )
                }
                is DeleteAccountResult.RequiresRecentLogin -> {
                    savedState[KEY_OVERLAY] = AppOverlay.REAUTH.name
                    savedState[KEY_REAUTH_EMAIL] = result.email
                    savedState[KEY_REAUTH_PROVIDER] = result.provider.name
                    _state.update {
                        it.copy(
                            isDeletingAccount = false,
                            reauthEmail = result.email,
                            reauthProvider = result.provider,
                            overlay = AppOverlay.REAUTH,
                            message = SnackMessage(result.message),
                        )
                    }
                }
                is DeleteAccountResult.Failure -> {
                    _state.update { it.copy(isDeletingAccount = false) }
                    showMessage(result.message)
                }
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
            SnapIndexViewModel(container, extras.createSavedStateHandle()) as T
    }

    private companion object {
        const val KEY_TAB = "snap.tab"
        const val KEY_OVERLAY = "snap.overlay"
        const val KEY_QUERY = "snap.query"
        const val KEY_SEMANTIC = "snap.semantic"
        const val KEY_BUCKET = "snap.bucket"
        const val KEY_SELECTED_KEY = "snap.selected_key"
        const val KEY_REAUTH_EMAIL = "snap.reauth_email"
        const val KEY_REAUTH_PROVIDER = "snap.reauth_provider"
        const val MAX_BACKUP_READ_BYTES = 2_000_000
        const val MAX_SAVED_QUERY_LEN = 256
        const val BYTES_PER_KB = 1024L
    }
}

private const val IO_BUFFER_BYTES = 8192

private fun readBoundedUtf8(input: InputStream, maxBytes: Int): String {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(IO_BUFFER_BYTES)
    var total = 0
    while (true) {
        val read = input.read(buf)
        if (read == -1) break
        total += read
        require(total <= maxBytes) { "Backup file exceeds maximum 2 MB limit." }
        out.write(buf, 0, read)
    }
    return String(out.toByteArray(), StandardCharsets.UTF_8)
}

private fun deleteDirectoryContents(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var freed = 0L
    dir.listFiles()?.forEach { child ->
        freed +=
            if (child.isDirectory) {
                val size = deleteDirectoryContents(child)
                child.delete()
                size
            } else {
                val len = child.length()
                if (child.delete()) len else 0L
            }
    }
    return freed
}
