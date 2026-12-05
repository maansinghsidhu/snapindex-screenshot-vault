package io.appfactory.snapindex.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.BuildConfig
import io.appfactory.snapindex.R
import io.appfactory.snapindex.domain.ExportFormat
import io.appfactory.snapindex.domain.ThemeMode
import io.appfactory.snapindex.platform.AccountState
import io.appfactory.snapindex.platform.AppTier
import io.appfactory.snapindex.platform.CloudSyncState
import io.appfactory.snapindex.platform.CloudSyncStatus
import io.appfactory.snapindex.platform.DistributionInfo
import io.appfactory.snapindex.ui.components.ClearCacheConfirmDialog
import io.appfactory.snapindex.ui.components.DeleteAccountStepOneDialog
import io.appfactory.snapindex.ui.components.DeleteAccountStepTwoDialog
import io.appfactory.snapindex.ui.components.LanguagePickerDialog
import io.appfactory.snapindex.ui.components.LanguageSectionCard
import io.appfactory.snapindex.ui.components.LogoutConfirmDialog
import io.appfactory.snapindex.ui.components.SettingsIntentActions
import io.appfactory.snapindex.ui.theme.StampMonoStyle
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    state: SnapUiState,
    vm: SnapIndexViewModel,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    var deleteStep by rememberSaveable { mutableStateOf(0) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            vm.refreshPermissionAndIndex()
        }
    val createBackupLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) vm.exportBackupToUri(context, uri)
        }
    val restoreBackupLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) vm.importBackupFromUri(context, uri)
        }

    SettingsGrid(
        state = state,
        vm = vm,
        context = context,
        contentPadding = contentPadding,
        onGrantMedia = { permission.launch(screenshotPermissionsList()) },
        onExportBackup = { createBackupLauncher.launch("snapindex-backup.json") },
        onRestoreBackup = { restoreBackupLauncher.launch(arrayOf("application/json", "text/plain")) },
        onOpenLanguagePicker = { showLanguageDialog = true },
        onRequestLogout = { showLogoutDialog = true },
        onRequestDelete = { deleteStep = 1 },
        onRequestClearCache = { showClearCacheDialog = true },
        modifier = modifier,
    )

    SettingsConfirmationDialogs(
        state = state,
        showLogoutDialog = showLogoutDialog,
        deleteStep = deleteStep,
        showClearCacheDialog = showClearCacheDialog,
        onDismissLogout = { showLogoutDialog = false },
        onConfirmLogout = {
            showLogoutDialog = false
            vm.signOut()
        },
        onAdvanceDelete = { deleteStep = 2 },
        onDismissDelete = { deleteStep = 0 },
        onConfirmDelete = {
            deleteStep = 0
            vm.deleteAccount()
        },
        onDismissClearCache = { showClearCacheDialog = false },
        onConfirmClearCache = {
            showClearCacheDialog = false
            vm.clearCache(context)
        },
    )
    if (showLanguageDialog) {
        LanguagePickerDialog(onDismiss = { showLanguageDialog = false })
    }
}

@Composable
private fun SettingsGrid(
    state: SnapUiState,
    vm: SnapIndexViewModel,
    context: Context,
    contentPadding: PaddingValues,
    onGrantMedia: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onRequestLogout: () -> Unit,
    onRequestDelete: () -> Unit,
    onRequestClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 360.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMedium)
        }
        item {
            AccountAndSyncPanel(
                state,
                { vm.openOverlay(AppOverlay.AUTH) },
                vm::syncNow,
                onRequestLogout,
                onRequestDelete,
                onExportBackup,
                onRestoreBackup,
            )
        }
        item { PlanPanel(isPro = state.isPro, onOpenPlans = { vm.openOverlay(AppOverlay.SUBSCRIPTION) }) }
        item {
            PreferencesPanel(
                state,
                vm::setThemeMode,
                vm::setPaperTint,
                vm::setHapticsEnabled,
                vm::setDefaultExportFormat,
            )
        }
        item { LanguageSectionCard(onOpenLanguagePicker = onOpenLanguagePicker) }
        item { IndexingPanel(state, onGrantMedia, vm::refreshPermissionAndIndex, vm::setDemoDeck) }
        item {
            DataPrivacyPanel(
                onExportBackup,
                onRestoreBackup,
                onRequestClearCache,
                { vm.openOverlay(AppOverlay.PRIVACY_POLICY) },
                { vm.openOverlay(AppOverlay.TERMS_OF_SERVICE) },
            )
        }
        item {
            AboutGrowthPanel(
                onRate = { SettingsIntentActions.openStoreListing(context)?.let(vm::showMessage) },
                onShare = { SettingsIntentActions.shareSnapIndex(context)?.let(vm::showMessage) },
                onFeedback = { vm.showMessage(SettingsIntentActions.sendFeedback(context)) },
                onLicenses = { vm.openOverlay(AppOverlay.LICENSES) },
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) { DeveloperPreviewPanel(state.isPro, vm::setTier) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountAndSyncPanel(
    state: SnapUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
) {
    if (!state.authCapabilities.isSignInSupported) {
        Panel(
            title = stringResource(R.string.settings_foss_title),
            subtitle = stringResource(R.string.settings_foss_subtitle),
        ) {
            Text(
                stringResource(
                    R.string.settings_foss_stored_count_format,
                    state.allActive.size + state.archived.size + state.vaulted.size,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onExportBackup,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_foss_export_backup"),
                ) {
                    Text(
                        stringResource(R.string.settings_btn_export_json_backup),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                OutlinedButton(
                    onClick = onRestoreBackup,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_foss_restore_backup"),
                ) {
                    Text(
                        stringResource(R.string.settings_btn_restore_backup),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        return
    }

    Panel(
        title = stringResource(R.string.settings_account_title),
        subtitle = stringResource(R.string.settings_account_subtitle),
    ) {
        when (val account = state.account) {
            AccountState.SignedOut -> {
                Button(
                    onClick = onOpenAuth,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_auth"),
                ) {
                    Text(
                        stringResource(R.string.settings_btn_sign_in_create),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    stringResource(R.string.settings_account_backup_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            is AccountState.SignedIn -> {
                SignedInAccountDetails(
                    account = account,
                    syncState = state.cloudSync,
                    isDeleting = state.isDeletingAccount,
                    onSyncNow = onSyncNow,
                    onLogout = onLogout,
                    onDeleteAccount = onDeleteAccount,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SignedInAccountDetails(
    account: AccountState.SignedIn,
    syncState: CloudSyncState,
    isDeleting: Boolean,
    onSyncNow: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    SignedInAccountHeader(account = account, syncState = syncState)
    Text(
        syncSummaryLine(syncState),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onSyncNow,
            enabled = syncState.status != CloudSyncStatus.SYNCING && !isDeleting,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_sync_now"),
        ) {
            Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
            Text(
                stringResource(
                    if (syncState.status == CloudSyncStatus.SYNCING) {
                        R.string.settings_btn_syncing
                    } else {
                        R.string.settings_btn_sync_now
                    },
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onLogout,
            enabled = syncState.status != CloudSyncStatus.SYNCING && !isDeleting,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_logout"),
        ) {
            Text(stringResource(R.string.settings_btn_log_out), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
    TextButton(
        onClick = onDeleteAccount,
        enabled = !isDeleting,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier.heightIn(min = 48.dp).testTag("btn_delete_account"),
    ) {
        Text(
            stringResource(
                if (isDeleting) R.string.settings_btn_deleting_account else R.string.settings_btn_delete_account,
            ),
        )
    }
}

@Composable
private fun SignedInAccountHeader(account: AccountState.SignedIn, syncState: CloudSyncState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                initialsFor(account.displayName, account.email),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.email.isNotBlank()) {
                Text(
                    account.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                "${stringResource(account.provider.labelRes).uppercase()} · " +
                    stringResource(syncState.status.labelRes).uppercase(),
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlanPanel(isPro: Boolean, onOpenPlans: () -> Unit) {
    Panel(
        title = stringResource(R.string.settings_plan_title),
        subtitle =
        stringResource(
            if (isPro) R.string.settings_plan_pro_subtitle else R.string.settings_plan_free_subtitle,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(if (isPro) R.string.settings_tier_pro else R.string.settings_tier_free),
                style = StampMonoStyle,
                color = if (isPro) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
            )
            Icon(
                Icons.Filled.Star,
                contentDescription = null,
                tint = if (isPro) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(18.dp),
            )
        }
        OutlinedButton(
            onClick = onOpenPlans,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_open_subscription"),
        ) {
            Text(
                stringResource(R.string.settings_btn_compare_plans),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferencesPanel(
    state: SnapUiState,
    onThemeMode: (ThemeMode) -> Unit,
    onPaperTint: (Boolean) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onDefaultExport: (ExportFormat) -> Unit,
) {
    Panel(
        title = stringResource(R.string.settings_prefs_title),
        subtitle = stringResource(R.string.settings_prefs_subtitle),
    ) {
        Text(stringResource(R.string.settings_theme_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.themeMode == mode,
                    onClick = { onThemeMode(mode) },
                    label = { Text(stringResource(mode.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("chip_theme_${mode.name.lowercase()}"),
                )
            }
        }
        TogglePreferenceRow(
            stringResource(R.string.settings_toggle_paper_tint),
            state.paperTint,
            onPaperTint,
            Modifier.testTag("switch_paper_tint"),
        )
        TogglePreferenceRow(
            stringResource(R.string.settings_toggle_haptics),
            state.hapticsEnabled,
            onHaptics,
            Modifier.testTag("switch_haptics"),
        )
        Text(stringResource(R.string.settings_export_format_label), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExportFormat.entries.forEach { format ->
                FilterChip(
                    selected = state.defaultExportFormat == format,
                    onClick = { onDefaultExport(format) },
                    label = { Text(stringResource(format.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("chip_export_${format.name.lowercase()}"),
                )
            }
        }
    }
}

@Composable
private fun TogglePreferenceRow(
    label: String,
    checked: Boolean,
    onChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChanged),
    ) {
        Text(
            label,
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Switch(checked = checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IndexingPanel(state: SnapUiState, onGrant: () -> Unit, onReindex: () -> Unit, onDemo: (Boolean) -> Unit) {
    Panel(
        stringResource(R.string.settings_indexing_title),
        stringResource(R.string.settings_indexing_engine_format, state.engineName),
    ) {
        Text(
            stringResource(
                if (state.hasPermission) R.string.settings_indexing_granted else R.string.settings_indexing_not_granted,
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!state.hasPermission) {
                Button(
                    onClick = onGrant,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_grant_access"),
                ) {
                    Text(
                        stringResource(R.string.settings_btn_grant_access),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            OutlinedButton(
                onClick = onReindex,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_reindex_now"),
            ) {
                Text(
                    stringResource(R.string.settings_btn_reindex_now),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        TogglePreferenceRow(
            stringResource(R.string.settings_toggle_demo_deck),
            state.demoEnabled,
            onDemo,
            Modifier.testTag("switch_demo_deck"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataPrivacyPanel(
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearCache: () -> Unit,
    onPrivacy: () -> Unit,
    onTerms: () -> Unit,
) {
    Panel(
        title = stringResource(R.string.settings_data_privacy_title),
        subtitle = stringResource(R.string.settings_data_privacy_subtitle_format, DistributionInfo.CHANNEL),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onExportBackup,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_backup"),
            ) {
                Text(
                    stringResource(R.string.settings_btn_export_backup),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onRestoreBackup,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_import_backup"),
            ) {
                Text(
                    stringResource(R.string.settings_btn_restore_backup),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onClearCache,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_clear_cache"),
            ) {
                Text(
                    stringResource(R.string.settings_btn_clear_cache),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(
                onClick = onPrivacy,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_privacy_policy"),
            ) {
                Text(stringResource(R.string.settings_btn_privacy_policy))
            }
            TextButton(
                onClick = onTerms,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_terms_service"),
            ) {
                Text(stringResource(R.string.settings_btn_terms_service))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutGrowthPanel(onRate: () -> Unit, onShare: () -> Unit, onFeedback: () -> Unit, onLicenses: () -> Unit) {
    Panel(
        title = stringResource(R.string.settings_about_title),
        subtitle =
        stringResource(
            R.string.settings_about_subtitle_format,
            BuildConfig.VERSION_NAME,
            BuildConfig.VERSION_CODE,
        ),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onRate,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_rate_app"),
            ) {
                Text(stringResource(R.string.settings_btn_rate_app), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_share_app"),
            ) {
                Text(stringResource(R.string.settings_btn_share_app), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onFeedback,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_send_feedback"),
            ) {
                Text(
                    stringResource(R.string.settings_btn_send_feedback),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        TextButton(
            onClick = onLicenses,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_licenses"),
        ) {
            Text(stringResource(R.string.settings_btn_licenses))
        }
    }
}

@Composable
private fun DeveloperPreviewPanel(isPro: Boolean, onTier: (AppTier) -> Unit) {
    if (!BuildConfig.DEBUG && BuildConfig.FLAVOR != "foss") return
    var expanded by rememberSaveable { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button) { expanded = !expanded }
                    .testTag("section_dev_preview"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_dev_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.settings_dev_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription =
                    stringResource(
                        if (expanded) R.string.cd_collapse_preview else R.string.cd_expand_preview,
                    ),
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .toggleable(
                                value = isPro,
                                role = Role.Switch,
                                onValueChange = { next -> onTier(if (next) AppTier.PRO else AppTier.FREE) },
                            ).testTag("switch_pro_preview"),
                    ) {
                        Text(
                            stringResource(
                                if (isPro) R.string.settings_dev_tier_pro else R.string.settings_dev_tier_free,
                            ),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Switch(checked = isPro, onCheckedChange = null)
                    }
                    Text(
                        stringResource(R.string.settings_dev_distribution_format, DistributionInfo.CHANNEL),
                        style = StampMonoStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsConfirmationDialogs(
    state: SnapUiState,
    showLogoutDialog: Boolean,
    deleteStep: Int,
    showClearCacheDialog: Boolean,
    onDismissLogout: () -> Unit,
    onConfirmLogout: () -> Unit,
    onAdvanceDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissClearCache: () -> Unit,
    onConfirmClearCache: () -> Unit,
) {
    if (showLogoutDialog) {
        LogoutConfirmDialog(onConfirm = onConfirmLogout, onDismiss = onDismissLogout)
    }
    if (deleteStep == 1) {
        DeleteAccountStepOneDialog(onContinue = onAdvanceDelete, onDismiss = onDismissDelete)
    }
    if (deleteStep == 2) {
        val email = (state.account as? AccountState.SignedIn)?.email.orEmpty()
        DeleteAccountStepTwoDialog(email = email, onConfirmDelete = onConfirmDelete, onDismiss = onDismissDelete)
    }
    if (showClearCacheDialog) {
        ClearCacheConfirmDialog(onConfirm = onConfirmClearCache, onDismiss = onDismissClearCache)
    }
}

@Composable
private fun Panel(title: String, subtitle: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}

private fun screenshotPermissionsList(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

private fun initialsFor(displayName: String, email: String): String {
    val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 -> parts[0].take(2).uppercase()
        email.isNotBlank() -> email.take(2).uppercase()
        else -> "SI"
    }
}

@Composable
private fun syncSummaryLine(syncState: CloudSyncState): String {
    val lastMs = syncState.lastSyncedAtMs
    return if (lastMs == null || lastMs <= 0L) {
        syncState.message ?: stringResource(R.string.settings_sync_not_synced)
    } else {
        val stamp =
            DateFormat
                .getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
                .format(Date(lastMs))
        stringResource(R.string.settings_sync_last_synced_format, stamp, syncState.syncedCardCount)
    }
}
