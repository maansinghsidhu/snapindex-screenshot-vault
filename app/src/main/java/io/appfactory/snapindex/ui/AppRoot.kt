package io.appfactory.snapindex.ui

import android.content.Context
import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.snapindex.AppContainer
import io.appfactory.snapindex.R
import io.appfactory.snapindex.ui.components.CardDetailSheet
import io.appfactory.snapindex.ui.components.LegalDocKind
import io.appfactory.snapindex.ui.components.LegalDocumentSheet
import io.appfactory.snapindex.ui.components.LocalSnapHapticsEnabled
import io.appfactory.snapindex.ui.components.OpenSourceLicensesSheet
import io.appfactory.snapindex.ui.components.ProBadge
import io.appfactory.snapindex.ui.screens.AppOverlay
import io.appfactory.snapindex.ui.screens.AuthMode
import io.appfactory.snapindex.ui.screens.AuthScreen
import io.appfactory.snapindex.ui.screens.AuthViewModel
import io.appfactory.snapindex.ui.screens.DeckScreen
import io.appfactory.snapindex.ui.screens.SettingsScreen
import io.appfactory.snapindex.ui.screens.SnackMessage
import io.appfactory.snapindex.ui.screens.SnapIndexViewModel
import io.appfactory.snapindex.ui.screens.SnapUiState
import io.appfactory.snapindex.ui.screens.SubscriptionScreen
import io.appfactory.snapindex.ui.screens.SubscriptionViewModel
import io.appfactory.snapindex.ui.screens.Tab
import io.appfactory.snapindex.ui.screens.ToolsScreen
import io.appfactory.snapindex.ui.theme.StampMonoStyle

private const val EXPANDED_WIDTH_DP = 600

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(
    viewModel: SnapIndexViewModel,
    container: AppContainer,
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

    CompositionLocalProvider(LocalSnapHapticsEnabled provides state.hapticsEnabled) {
        Scaffold(
            modifier = modifier.fillMaxSize().semantics { testTagsAsResourceId = true },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = { if (!expanded) SnapBottomBar(state.tab, viewModel::selectTab) },
        ) { inner ->
            Row(modifier = Modifier.fillMaxSize().padding(inner)) {
                if (expanded) SnapNavRail(state.tab, viewModel::selectTab)
                Column(modifier = Modifier.fillMaxSize()) {
                    Masthead(state, onBadge = { viewModel.openOverlay(AppOverlay.SUBSCRIPTION) })
                    val pad = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)
                    when (state.tab) {
                        Tab.DECK -> DeckScreen(state, viewModel, searchFocus, pad)
                        Tab.TOOLS -> ToolsScreen(state, viewModel, pad)
                        Tab.SETTINGS -> SettingsScreen(state, viewModel, pad)
                    }
                }
            }
        }

        AppModals(state = state, viewModel = viewModel, container = container)
    }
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
    val context = LocalContext.current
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
        val resolvedText = resolveSnackMessage(context, msg)
        val hasUndo = msg.undoKey != null
        val result =
            snackbar.showSnackbar(
                resolvedText,
                actionLabel = if (hasUndo) context.getString(R.string.action_undo) else null,
                duration = if (hasUndo) SnackbarDuration.Long else SnackbarDuration.Short,
            )
        if (result == SnackbarResult.ActionPerformed && msg.undoKey != null) viewModel.restore(msg.undoKey)
        viewModel.consumeMessage()
    }
}

private fun resolveSnackMessage(context: Context, msg: SnackMessage): String = msg.textRes?.let { res ->
    when (msg.formatArgs.size) {
        0 -> context.getString(res)
        1 -> context.getString(res, msg.formatArgs[0])
        2 -> context.getString(res, msg.formatArgs[0], msg.formatArgs[1])
        else -> msg.text
    }
} ?: msg.text

@Composable
private fun AppModals(state: SnapUiState, viewModel: SnapIndexViewModel, container: AppContainer) {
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

    when (state.overlay) {
        AppOverlay.AUTH, AppOverlay.REAUTH -> {
            AuthOverlayHost(state = state, viewModel = viewModel, container = container)
        }
        AppOverlay.SUBSCRIPTION -> {
            SubscriptionOverlayHost(viewModel = viewModel, container = container)
        }
        AppOverlay.PRIVACY_POLICY -> {
            LegalDocumentSheet(kind = LegalDocKind.PRIVACY_POLICY, onDismiss = viewModel::closeOverlay)
        }
        AppOverlay.TERMS_OF_SERVICE -> {
            LegalDocumentSheet(kind = LegalDocKind.TERMS_OF_SERVICE, onDismiss = viewModel::closeOverlay)
        }
        AppOverlay.LICENSES -> {
            OpenSourceLicensesSheet(onDismiss = viewModel::closeOverlay)
        }
        AppOverlay.NONE -> Unit
    }
}

@Composable
private fun AuthOverlayHost(state: SnapUiState, viewModel: SnapIndexViewModel, container: AppContainer) {
    val context = LocalContext.current
    val authVm: AuthViewModel = viewModel(factory = AuthViewModel.Factory(container))
    val authState by authVm.uiState.collectAsState()

    LaunchedEffect(state.overlay, state.reauthEmail, state.reauthProvider) {
        if (state.overlay == AppOverlay.REAUTH) {
            authVm.configureMode(AuthMode.REAUTH, state.reauthEmail, state.reauthProvider)
        } else if (authState.mode == AuthMode.REAUTH) {
            authVm.configureMode(AuthMode.SIGN_IN)
        }
    }
    LaunchedEffect(authState.authCompleted) {
        if (authState.authCompleted) {
            authVm.consumeCompletion()
            authVm.resetSession()
            viewModel.closeOverlay()
            viewModel.showResMessage(
                R.string.msg_signed_in_synced,
                "Signed in & synced your screenshot index.",
            )
        }
    }
    LaunchedEffect(authState.accountDeletedAfterReauth) {
        if (authState.accountDeletedAfterReauth) {
            authVm.consumeCompletion()
            authVm.resetSession()
            viewModel.closeOverlay()
            viewModel.showResMessage(
                R.string.msg_account_deleted,
                "Account permanently deleted. Continuing in offline mode.",
            )
        }
    }

    AuthScreen(
        uiState = authState,
        onContinueWithGoogle = { authVm.continueWithGoogle(context) },
        onSwitchMode = authVm::switchSignInOrCreate,
        onDisplayNameChange = authVm::updateDisplayName,
        onEmailChange = authVm::updateEmail,
        onPasswordChange = authVm::updatePassword,
        onTogglePasswordVisibility = authVm::togglePasswordVisibility,
        onSubmitEmail = authVm::submitEmailForm,
        onForgotPassword = authVm::sendPasswordReset,
        onContinueOffline = {
            authVm.resetSession()
            viewModel.closeOverlay()
        },
    )
}

@Composable
private fun SubscriptionOverlayHost(viewModel: SnapIndexViewModel, container: AppContainer) {
    val subVm: SubscriptionViewModel = viewModel(factory = SubscriptionViewModel.Factory(container))
    val subState by subVm.uiState.collectAsState()
    var legalSheet by rememberSaveable { mutableStateOf<LegalDocKind?>(null) }

    SubscriptionScreen(
        uiState = subState,
        onSelectPlan = subVm::selectPlan,
        onUpgrade = subVm::requestUpgrade,
        onRestorePurchases = subVm::restorePurchases,
        onOpenPrivacy = { legalSheet = LegalDocKind.PRIVACY_POLICY },
        onOpenTerms = { legalSheet = LegalDocKind.TERMS_OF_SERVICE },
        onBack = {
            subVm.clearStatus()
            viewModel.closeOverlay()
        },
        onMessage = viewModel::showMessage,
    )

    legalSheet?.let { kind ->
        LegalDocumentSheet(kind = kind, onDismiss = { legalSheet = null })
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
                label = { Text(stringResource(tab.titleRes()), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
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
                label = { Text(stringResource(tab.titleRes()), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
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
                val appTitle = stringResource(R.string.app_name)
                Text(
                    appTitle,
                    style =
                    if (appTitle.length > 9) {
                        MaterialTheme.typography.headlineMedium
                    } else {
                        MaterialTheme.typography.headlineLarge
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val summary =
                    if (state.pinnedCount > 0) {
                        stringResource(
                            R.string.masthead_summary_pinned_format,
                            state.allActive.size,
                            state.pinnedCount,
                        )
                    } else {
                        stringResource(R.string.masthead_summary_format, state.allActive.size)
                    }
                Text(
                    summary,
                    style = StampMonoStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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

@StringRes
private fun Tab.titleRes(): Int = when (this) {
    Tab.DECK -> R.string.nav_deck
    Tab.TOOLS -> R.string.nav_tools
    Tab.SETTINGS -> R.string.nav_settings
}

private fun Tab.icon() = when (this) {
    Tab.DECK -> Icons.Filled.Style
    Tab.TOOLS -> Icons.Filled.Build
    Tab.SETTINGS -> Icons.Filled.Settings
}
