package io.appfactory.snapindex.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.snapindex.AppContainer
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
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.domain.ReceiptData
import io.appfactory.snapindex.domain.ReceiptExtractor
import io.appfactory.snapindex.domain.ScreenshotBucket
import io.appfactory.snapindex.domain.SmartEntity
import io.appfactory.snapindex.domain.ThemeMode
import io.appfactory.snapindex.platform.AccountState
import io.appfactory.snapindex.platform.AppTier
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

enum class Tab { DECK, TOOLS, SETTINGS }

data class ExportPayload(val format: String, val mime: String, val fileName: String, val text: String)

data class SnackMessage(val text: String, val undoKey: String? = null)

data class SnapUiState(
    val tab: Tab = Tab.DECK,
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
    val receipts: List<ReceiptData> = emptyList(),
    val export: ExportPayload? = null,
    val purgeRule: PurgeRule = PurgeRule.OFF,
    val purgePreviewCounts: Pair<Int, Int> = 0 to 0,
    val message: SnackMessage? = null,
    val indexing: IndexProgress = IndexProgress(),
    val hasPermission: Boolean = false,
    val account: AccountState = AccountState.SignedOut,
    val firebaseConfigured: Boolean = false,
    val showProSheet: Boolean = false,
    val demoEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val paperTint: Boolean = false,
    val engineName: String = "",
) {
    val isPro: Boolean get() = tier == AppTier.PRO

    val bucketCounts: Map<ScreenshotBucket, Int>
        get() = allActive.groupingBy { it.bucketEnum }.eachCount()

    val pinnedCount: Int
        get() = allActive.count { it.pinned }
}

@OptIn(ExperimentalCoroutinesApi::class)
// UDF ViewModel coordinates Deck, Tools, Settings, and Detail Sheet actions from one reactive StateFlow.
@Suppress("TooManyFunctions")
class SnapIndexViewModel(
    private val container: AppContainer,
    private val savedState: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val _state =
        MutableStateFlow(
            SnapUiState(
                tab = savedState.get<String>(KEY_TAB)?.let { runCatching { Tab.valueOf(it) }.getOrNull() } ?: Tab.DECK,
                query = savedState.get<String>(KEY_QUERY).orEmpty(),
                semanticMode = savedState.get<Boolean>(KEY_SEMANTIC) ?: false,
                bucket = savedState.get<String>(KEY_BUCKET)?.let { ScreenshotBucket.fromName(it) },
                showProSheet = savedState.get<Boolean>(KEY_PRO_SHEET) ?: false,
                engineName = container.indexer.engineName,
            ),
        )
    val state: StateFlow<SnapUiState> = _state.asStateFlow()

    private val repo = container.repository

    init {
        viewModelScope.launch {
            if (container.settings.demoDeckEnabled.first()) repo.seedDemoDeck()
            savedState.get<String>(KEY_SELECTED_KEY)?.let { openCardByKey(it) }
            refreshPermissionAndIndex()
        }
        collect(repo.observeActive()) { s, v -> s.copy(allActive = v) }
        collect(repo.observeArchived()) { s, v -> s.copy(archived = v) }
        collect(repo.observeVaulted()) { s, v -> s.copy(vaulted = v) }
        collect(container.entitlements.tier) { s, v ->
            s.copy(tier = v, vaultUnlocked = s.vaultUnlocked && v == AppTier.PRO)
        }
        collect(container.settings.purgeRule) { s, v -> s.copy(purgeRule = v) }
        collect(container.settings.demoDeckEnabled) { s, v -> s.copy(demoEnabled = v) }
        collect(container.settings.themeMode) { s, v -> s.copy(themeMode = v) }
        collect(container.settings.paperTint) { s, v -> s.copy(paperTint = v) }
        collect(container.auth.accountState) { s, v ->
            s.copy(account = v, firebaseConfigured = container.auth.isFirebaseConfigured)
        }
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
                .map { s -> Triple(s.purgeRule, s.allActive.size, s.archived.size) }
                .distinctUntilChanged()
                .mapLatest { (rule, _, _) -> repo.previewPurgeCounts(rule) }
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

    // Navigation & search

    fun selectTab(tab: Tab) {
        savedState[KEY_TAB] = tab.name
        _state.update { it.copy(tab = tab, vaultUnlocked = if (tab == Tab.TOOLS) it.vaultUnlocked else false) }
    }

    fun setQuery(q: String) {
        savedState[KEY_QUERY] = q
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
            savedState[KEY_PRO_SHEET] = true
            _state.update { it.copy(showProSheet = true, message = SnackMessage("Semantic search is a Pro feature")) }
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

    fun openCardByKey(key: String) {
        viewModelScope.launch {
            val card = repo.byKey(key) ?: return@launch
            if (card.vaulted && !_state.value.vaultUnlocked) return@launch
            savedState[KEY_TAB] = Tab.DECK.name
            savedState[KEY_SELECTED_KEY] = card.key
            _state.update { it.copy(tab = Tab.DECK, selectedCard = card) }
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

    fun pin(key: String, pinned: Boolean) {
        viewModelScope.launch {
            if (pinned) repo.pinExclusive(key) else repo.unpin(key)
            container.refreshWidget()
            val refreshed = if (_state.value.selectedCard?.key == key) repo.byKey(key) else _state.value.selectedCard
            _state.update {
                it.copy(
                    selectedCard = refreshed,
                    message = SnackMessage(if (pinned) "Pinned to home-screen widget" else "Unpinned"),
                )
            }
        }
    }

    fun archive(key: String) {
        viewModelScope.launch {
            repo.archive(key)
            container.refreshWidget()
            if (_state.value.selectedCard?.key == key) savedState[KEY_SELECTED_KEY] = null
            _state.update { s ->
                s.copy(
                    selectedCard = if (s.selectedCard?.key == key) null else s.selectedCard,
                    message = SnackMessage("Filed to archive", undoKey = key),
                )
            }
        }
    }

    fun restore(key: String) {
        viewModelScope.launch { repo.restore(key) }
    }

    fun deleteEntry(key: String) {
        viewModelScope.launch {
            repo.delete(key)
            container.refreshWidget()
            if (_state.value.selectedCard?.key == key) savedState[KEY_SELECTED_KEY] = null
            _state.update { s ->
                s.copy(selectedCard = if (s.selectedCard?.key == key) null else s.selectedCard)
            }
        }
    }

    fun clearArchived() {
        viewModelScope.launch {
            repo.clearArchived()
            _state.update { it.copy(message = SnackMessage("Cleared archived entries")) }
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
                if (n > 0) _state.update { it.copy(message = SnackMessage("Indexed $n new screenshots")) }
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
            _state.update {
                it.copy(
                    tab = Tab.DECK,
                    selectedCard = card ?: it.selectedCard,
                    message =
                    SnackMessage(
                        when {
                            count == 1 -> "Shared image indexed"
                            count > 1 -> "Indexed $count shared images"
                            else -> "Could not read image"
                        },
                    ),
                )
            }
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

    // Tier & Pro sheet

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

    fun showProSheet(show: Boolean) {
        savedState[KEY_PRO_SHEET] = show
        _state.update { it.copy(showProSheet = show) }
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
                    )
                } else {
                    ExportPayload("CSV", "text/csv", "snapindex-expenses.csv", ReceiptExtractor.toCsv(receipts))
                }
            _state.update { it.copy(receipts = receipts, export = payload) }
        }
    }

    fun setPurgeRule(rule: PurgeRule) {
        if (!_state.value.isPro) return
        viewModelScope.launch {
            container.settings.setPurgeRule(rule)
            container.purgeScheduler.apply(rule)
        }
    }

    fun runPurgeNow() {
        if (!_state.value.isPro) return
        viewModelScope.launch {
            val report = repo.runPurge(_state.value.purgeRule)
            container.refreshWidget()
            _state.update {
                val msg = "Archived ${report.archived} · cleaned ${report.deletedEntries} index entries"
                it.copy(message = SnackMessage(msg))
            }
        }
    }

    fun unlockVault() {
        if (!_state.value.isPro) return
        if (!container.vaultLock.isAvailable()) {
            _state.update { it.copy(message = SnackMessage("Set a screen lock or biometric to use the vault")) }
            return
        }
        container.vaultLock.authenticate { ok ->
            _state.update {
                it.copy(
                    vaultUnlocked = ok,
                    message = if (ok) null else SnackMessage("Vault stayed locked"),
                )
            }
        }
    }

    fun lockVault() = _state.update { it.copy(vaultUnlocked = false) }

    fun moveToVault(key: String, vaulted: Boolean) {
        if (!_state.value.isPro) {
            showProSheet(true)
            return
        }
        viewModelScope.launch {
            repo.setVaulted(key, vaulted)
            container.refreshWidget()
            if (vaulted && _state.value.selectedCard?.key == key) savedState[KEY_SELECTED_KEY] = null
            _state.update { s ->
                s.copy(
                    selectedCard = if (s.selectedCard?.key == key && vaulted) null else s.selectedCard,
                    message = SnackMessage(if (vaulted) "Moved to Private Vault" else "Removed from vault"),
                )
            }
        }
    }

    // Optional account

    fun signIn(activity: Activity?) {
        viewModelScope.launch {
            container.auth
                .signIn(activity)
                .onFailure { e -> _state.update { it.copy(message = SnackMessage("Sign-in failed: ${e.message}")) } }
        }
    }

    fun signOut() {
        viewModelScope.launch { container.auth.signOut() }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
            SnapIndexViewModel(container, extras.createSavedStateHandle()) as T
    }

    private companion object {
        const val KEY_TAB = "snap.tab"
        const val KEY_QUERY = "snap.query"
        const val KEY_SEMANTIC = "snap.semantic"
        const val KEY_BUCKET = "snap.bucket"
        const val KEY_SELECTED_KEY = "snap.selected_key"
        const val KEY_PRO_SHEET = "snap.pro_sheet"
    }
}
