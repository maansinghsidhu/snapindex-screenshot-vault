package io.appfactory.snapindex.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.platform.AppTier
import io.appfactory.snapindex.ui.components.CardDetailSheet
import io.appfactory.snapindex.ui.components.ProBadge
import io.appfactory.snapindex.ui.screens.DeckScreen
import io.appfactory.snapindex.ui.screens.SettingsScreen
import io.appfactory.snapindex.ui.screens.SnackMessage
import io.appfactory.snapindex.ui.screens.SnapIndexViewModel
import io.appfactory.snapindex.ui.screens.SnapUiState
import io.appfactory.snapindex.ui.screens.Tab
import io.appfactory.snapindex.ui.screens.ToolsScreen
import io.appfactory.snapindex.ui.theme.StampMonoStyle

private const val EXPANDED_WIDTH_DP = 600

@Composable
fun AppRoot(
    viewModel: SnapIndexViewModel,
    modifier: Modifier = Modifier,
    focusSearchSignal: Int = 0,
    focusCardSignal: Int = 0,
    focusCardKey: String? = null,
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val searchFocus = remember { FocusRequester() }
    val expanded = LocalConfiguration.current.screenWidthDp >= EXPANDED_WIDTH_DP

    AppRootEffects(
        viewModel = viewModel,
        snackbar = snackbar,
        searchFocus = searchFocus,
        focusSearchSignal = focusSearchSignal,
        focusCardSignal = focusCardSignal,
        focusCardKey = focusCardKey,
        message = state.message,
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { if (!expanded) SnapBottomBar(state.tab, viewModel::selectTab) },
    ) { inner ->
        Row(modifier = Modifier.fillMaxSize().padding(inner)) {
            if (expanded) SnapNavRail(state.tab, viewModel::selectTab)
            Column(modifier = Modifier.fillMaxSize()) {
                Masthead(state, onBadge = { viewModel.showProSheet(true) })
                val pad = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)
                when (state.tab) {
                    Tab.DECK -> DeckScreen(state, viewModel, searchFocus, pad)
                    Tab.TOOLS -> ToolsScreen(state, viewModel, pad)
                    Tab.SETTINGS -> SettingsScreen(state, viewModel, pad)
                }
            }
        }
    }

    AppModals(state = state, viewModel = viewModel)
}

@Composable
private fun AppRootEffects(
    viewModel: SnapIndexViewModel,
    snackbar: SnackbarHostState,
    searchFocus: FocusRequester,
    focusSearchSignal: Int,
    focusCardSignal: Int,
    focusCardKey: String?,
    message: SnackMessage?,
) {
    LaunchedEffect(focusSearchSignal) {
        if (focusSearchSignal > 0) {
            viewModel.openSearch()
            runCatching { searchFocus.requestFocus() }
        }
    }
    LaunchedEffect(focusCardSignal, focusCardKey) {
        if (focusCardSignal > 0 && !focusCardKey.isNullOrBlank()) {
            viewModel.openCardByKey(focusCardKey)
        }
    }
    LaunchedEffect(message) {
        val msg = message ?: return@LaunchedEffect
        val result =
            snackbar.showSnackbar(
                msg.text,
                actionLabel = if (msg.undoKey != null) "Undo" else null,
                duration = SnackbarDuration.Short,
            )
        if (result == SnackbarResult.ActionPerformed && msg.undoKey != null) viewModel.restore(msg.undoKey)
        viewModel.consumeMessage()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppModals(state: SnapUiState, viewModel: SnapIndexViewModel) {
    state.selectedCard?.let { card ->
        CardDetailSheet(
            entity = card,
            isPro = state.isPro,
            onDismiss = viewModel::closeCard,
            onEntity = viewModel::onEntity,
            onCopyAll = viewModel::copyRawText,
            onPin = { viewModel.pin(card.key, !card.pinned) },
            onVault = { viewModel.moveToVault(card.key, !card.vaulted) },
            onArchiveOrRestore = {
                if (card.archived) {
                    viewModel.restore(card.key)
                    viewModel.closeCard()
                } else {
                    viewModel.archive(card.key)
                }
            },
            onShareError = viewModel::showMessage,
        )
    }

    if (state.showProSheet) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { viewModel.showProSheet(false) }, sheetState = sheet) {
            ProSheetContent(state, viewModel)
        }
    }
}

@Composable
private fun SnapBottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Tab.entries.forEach { tab ->
            NavigationBarItem(
                selected = current == tab,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon(), contentDescription = null) },
                label = { Text(tab.title()) },
            )
        }
    }
}

@Composable
private fun SnapNavRail(current: Tab, onSelect: (Tab) -> Unit) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        Tab.entries.forEach { tab ->
            NavigationRailItem(
                selected = current == tab,
                onClick = { onSelect(tab) },
                icon = { Icon(tab.icon(), contentDescription = null) },
                label = { Text(tab.title()) },
            )
        }
    }
}

@Composable
private fun Masthead(state: SnapUiState, onBadge: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("SnapIndex", style = MaterialTheme.typography.headlineLarge)
                val pinSummary = if (state.pinnedCount > 0) " · ${state.pinnedCount} pinned" else ""
                Text(
                    "${state.allActive.size} CARDS$pinSummary · OFFLINE INDEX",
                    style = StampMonoStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ProBadge(isPro = state.isPro, onClick = onBadge)
        }
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
    }
}

@Composable
private fun ProSheetContent(state: SnapUiState, vm: SnapIndexViewModel) {
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("SnapIndex Pro preview", style = MaterialTheme.typography.headlineMedium)
        Text("Free ↔ Pro Preview — flip it any time, nothing is charged.", style = MaterialTheme.typography.bodyMedium)
        listOf(
            "Semantic visual + text search (“blue sneakers”, “sushi receipt”)",
            "Structured receipt & expense extractor → CSV / Markdown",
            "Auto-expire smart purge (7 or 30 days)",
            "Biometric-locked private vault",
        ).forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }
        if (state.isPro) {
            OutlinedButton(
                onClick = { vm.setTier(AppTier.FREE) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Switch back to Free")
            }
        } else {
            Button(
                onClick = { vm.setTier(AppTier.PRO) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Try Pro preview")
            }
        }
        OutlinedButton(
            onClick = { vm.showProSheet(false) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text("Close")
        }
    }
}

private fun Tab.title(): String = when (this) {
    Tab.DECK -> "Deck"
    Tab.TOOLS -> "Tools"
    Tab.SETTINGS -> "Settings"
}

private fun Tab.icon() = when (this) {
    Tab.DECK -> Icons.Filled.Style
    Tab.TOOLS -> Icons.Filled.Build
    Tab.SETTINGS -> Icons.Filled.Settings
}
