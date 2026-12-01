package io.appfactory.snapindex.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.domain.ThemeMode
import io.appfactory.snapindex.platform.AccountState
import io.appfactory.snapindex.platform.AppTier
import io.appfactory.snapindex.platform.DistributionInfo

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun SettingsScreen(
    state: SnapUiState,
    vm: SnapIndexViewModel,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current.findActivity()
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            vm.refreshPermissionAndIndex()
        }
    val imagePermissions =
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
                arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 360.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }
        item { PlanPanel(state = state, onTier = vm::setTier) }
        item {
            AppearancePanel(
                themeMode = state.themeMode,
                paperTint = state.paperTint,
                onThemeMode = vm::setThemeMode,
                onPaperTint = vm::setPaperTint,
            )
        }
        item {
            AccountPanel(
                account = state.account,
                firebaseConfigured = state.firebaseConfigured,
                onSignIn = { vm.signIn(activity) },
                onSignOut = vm::signOut,
            )
        }
        item {
            IndexingPanel(
                state = state,
                onGrant = { permission.launch(imagePermissions) },
                onReindex = vm::refreshPermissionAndIndex,
                onDemo = vm::setDemoDeck,
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Panel("Privacy & distribution", "Channel: ${DistributionInfo.CHANNEL}") {
                val privacyCopy =
                    if (DistributionInfo.IS_FOSS) {
                        "No INTERNET permission. Screenshots, OCR text and embeddings never leave this device. " +
                            "Only the Screenshots folder is ever read."
                    } else {
                        "Core OCR, search and smart chips run offline on-device. Network permission is only present " +
                            "for optional Google Sign-In / Firebase Auth and Play Services when you choose Sync."
                    }
                Text(privacyCopy, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun PlanPanel(state: SnapUiState, onTier: (AppTier) -> Unit) {
    val sub = "Try every Pro feature locally right now — billing is not active in preview builds."
    Panel("Plan", sub) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.tier == AppTier.FREE,
                onClick = { onTier(AppTier.FREE) },
                label = { Text("Free") },
            )
            FilterChip(
                selected = state.tier == AppTier.PRO,
                onClick = { onTier(AppTier.PRO) },
                label = { Text("Pro Preview") },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearancePanel(
    themeMode: ThemeMode,
    paperTint: Boolean,
    onThemeMode: (ThemeMode) -> Unit,
    onPaperTint: (Boolean) -> Unit,
) {
    val sub =
        "Editorial Newsprint light & Press Room dark surfaces. Mint & indigo action pills always stay true."
    Panel("Appearance", sub) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = themeMode == mode,
                    onClick = { onThemeMode(mode) },
                    label = { Text(mode.label) },
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = paperTint, role = Role.Switch, onValueChange = onPaperTint),
        ) {
            Text("Material You paper tint", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Switch(checked = paperTint, onCheckedChange = null)
        }
    }
}

@Composable
private fun AccountPanel(
    account: AccountState,
    firebaseConfigured: Boolean,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    Panel("Sync & account (optional)", "SnapIndex works fully offline. Signing in is never required.") {
        when (account) {
            AccountState.SignedOut -> {
                Button(onClick = onSignIn, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Sign in with Google")
                }
                if (!DistributionInfo.IS_FOSS && !firebaseConfigured) {
                    Text(
                        "Local preview mode — Firebase is not provisioned in this build.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (DistributionInfo.IS_FOSS) {
                    Text(
                        "FOSS build: creates a local-only profile, no Google services.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            is AccountState.SignedIn -> {
                Text(
                    "Signed in as ${account.displayName} (${account.provider})",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedButton(onClick = onSignOut, modifier = Modifier.heightIn(min = 48.dp)) { Text("Sign out") }
            }
        }
    }
}

@Composable
private fun IndexingPanel(state: SnapUiState, onGrant: () -> Unit, onReindex: () -> Unit, onDemo: (Boolean) -> Unit) {
    Panel("Indexing", "OCR engine: ${state.engineName}") {
        Text(
            if (state.hasPermission) {
                "Screenshots folder access granted."
            } else {
                "Screenshots folder access not granted — using demo deck."
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!state.hasPermission) {
                Button(onClick = onGrant, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Grant access")
                }
            }
            OutlinedButton(onClick = onReindex, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Re-index now")
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(value = state.demoEnabled, role = Role.Switch, onValueChange = onDemo),
        ) {
            Text("Demo screenshot deck", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Switch(checked = state.demoEnabled, onCheckedChange = null)
        }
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
