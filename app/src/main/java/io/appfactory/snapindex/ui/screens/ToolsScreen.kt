package io.appfactory.snapindex.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.domain.cleanScreenshotTitle
import io.appfactory.snapindex.ui.components.IndexCard
import io.appfactory.snapindex.ui.theme.CodeStyle
import io.appfactory.snapindex.ui.theme.StampMonoStyle
import kotlinx.coroutines.delay
import java.math.BigDecimal

private const val COPY_HOLD_MS = 1400L
private const val MAX_SHARE_CHARS = 100_000

@Composable
fun ToolsScreen(
    state: SnapUiState,
    vm: SnapIndexViewModel,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(state.isPro, state.allActive) { if (state.isPro) vm.loadReceipts() }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 360.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Tools", style = MaterialTheme.typography.headlineMedium)
        }
        item { ReceiptsCard(state, vm) }
        item { PurgeCard(state, vm) }
        item { VaultCard(state, vm) }
        item { ArchiveCard(state, vm) }
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String, pro: Boolean, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (pro) Text("PRO", style = StampMonoStyle, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}

@Composable
private fun ProLock(onOpen: () -> Unit) {
    OutlinedButton(onClick = onOpen, modifier = Modifier.heightIn(min = 48.dp)) {
        Text("Unlock with SnapIndex Pro", maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptsCard(state: SnapUiState, vm: SnapIndexViewModel) {
    SectionCard(
        "Receipts & expenses",
        "Merchant, date, tax and total pulled from your receipt screenshots — tap any row to inspect or export.",
        pro = true,
    ) {
        if (!state.isPro) {
            ProLock { vm.openOverlay(AppOverlay.SUBSCRIPTION) }
            return@SectionCard
        }
        if (state.receipts.isEmpty()) {
            Text("No receipts found yet.", style = MaterialTheme.typography.bodyMedium)
        } else {
            val totals =
                state.receipts.groupBy { it.currency }.mapValues { (_, list) ->
                    list.fold(BigDecimal.ZERO) { acc, r -> acc + r.total }
                }
            Text(
                totals.entries.joinToString(" · ") { "${it.key} ${it.value.toPlainString()}" } +
                    " across ${state.receipts.size} receipt(s)",
                style = CodeStyle,
                color = MaterialTheme.colorScheme.tertiary,
            )
            state.receipts.forEach { r ->
                Row(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { vm.openCardByKey(r.sourceKey) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r.merchant, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${r.date ?: "no date"} · tax ${r.tax?.toPlainString() ?: "—"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("${r.currency} ${r.total.toPlainString()}", style = CodeStyle)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.export(markdown = state.defaultExportFormat.isMarkdown) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Export ${state.defaultExportFormat.label}", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val altMarkdown = !state.defaultExportFormat.isMarkdown
            OutlinedButton(
                onClick = { vm.export(markdown = altMarkdown) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    if (altMarkdown) "Export Markdown" else "Export CSV",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        state.export?.let { payload ->
            ExportPreviewBlock(
                payload = payload,
                onCopy = { vm.copyRawText(payload.text) },
                onShareError = vm::showMessage,
            )
        }
    }
}

@Composable
private fun ExportPreviewBlock(payload: ExportPayload, onCopy: () -> Unit, onShareError: (String) -> Unit) {
    val context = LocalContext.current
    var copied by remember(payload) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPY_HOLD_MS)
            copied = false
        }
    }
    Text("${payload.format} preview · ${payload.fileName}", style = MaterialTheme.typography.labelLarge)
    Text(payload.text, style = CodeStyle, modifier = Modifier.horizontalScroll(rememberScrollState()))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(
            onClick = {
                onCopy()
                copied = true
            },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(if (copied) "Copied ${payload.format}" else "Copy ${payload.format}")
        }
        TextButton(
            onClick = { shareText(context, payload)?.let(onShareError) },
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text("Share ${payload.format}")
        }
    }
}

private fun shareText(context: Context, payload: ExportPayload): String? {
    val send =
        Intent(Intent.ACTION_SEND)
            .setType(payload.mime)
            .putExtra(Intent.EXTRA_SUBJECT, payload.fileName)
            .putExtra(Intent.EXTRA_TEXT, payload.text.take(MAX_SHARE_CHARS))
    return runCatching {
        val chooser = Intent.createChooser(send, "Share ${payload.format}").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        null
    }.getOrElse {
        "Unable to share ${payload.format} — use Copy instead"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PurgeCard(state: SnapUiState, vm: SnapIndexViewModel) {
    val sub =
        "Transient 2FA codes, tracking numbers and parking tickets are archived after 7 or 30 days. " +
            "Your original images are never deleted."
    SectionCard(
        "Auto-expire smart purge",
        sub,
        pro = true,
    ) {
        if (!state.isPro) {
            ProLock { vm.openOverlay(AppOverlay.SUBSCRIPTION) }
            return@SectionCard
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PurgeRule.entries.forEach { rule ->
                FilterChip(
                    selected = state.purgeRule == rule,
                    onClick = { vm.setPurgeRule(rule) },
                    label = { Text(rule.label) },
                )
            }
        }
        if (state.purgeRule != PurgeRule.OFF) {
            val (toArchive, toClean) = state.purgePreviewCounts
            Text(
                "$toArchive ready to archive · $toClean expired archive entry(s) to clean",
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Button(
            onClick = vm::runPurgeNow,
            enabled = state.purgeRule != PurgeRule.OFF,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text("Run purge now")
        }
    }
}

@Composable
private fun VaultCard(state: SnapUiState, vm: SnapIndexViewModel) {
    SectionCard(
        "Private vault",
        "Biometric-locked. Vaulted screenshots disappear from the deck, search, widget and exports until you unlock.",
        pro = true,
    ) {
        when {
            !state.isPro -> ProLock { vm.openOverlay(AppOverlay.SUBSCRIPTION) }
            !state.vaultUnlocked -> {
                Text("${state.vaulted.size} locked card(s)", style = MaterialTheme.typography.bodyMedium)
                Button(onClick = vm::unlockVault, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Unlock vault")
                }
            }
            else -> {
                if (state.vaulted.isEmpty()) {
                    Text(
                        "Vault is empty. Use the lock button on any card.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                state.vaulted.forEachIndexed { idx, e ->
                    IndexCard(
                        entity = e,
                        index = idx,
                        isPro = state.isPro,
                        onOpen = { vm.openCard(e) },
                        onEntity = vm::onEntity,
                        onPin = { vm.pin(e.key, !e.pinned) },
                        onArchive = { vm.archive(e.key) },
                        onVault = { vm.moveToVault(e.key, false) },
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = { vm.moveToVault(e.key, false) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Remove from vault")
                        }
                    }
                }
                OutlinedButton(onClick = vm::lockVault, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Lock vault")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchiveCard(state: SnapUiState, vm: SnapIndexViewModel) {
    SectionCard("Archive", "Swiped-away cards wait here. Restore them any time.", pro = false) {
        if (state.archived.isEmpty()) {
            Text("Nothing archived.", style = MaterialTheme.typography.bodyMedium)
        } else {
            state.archived.forEach { e ->
                Column(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { vm.openCard(e) }
                        .padding(vertical = 4.dp),
                ) {
                    Text(
                        e.bucketEnum.label.uppercase(),
                        style = StampMonoStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        cleanScreenshotTitle(e.name),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { vm.restore(e.key) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Restore")
                        }
                        TextButton(onClick = { vm.deleteEntry(e.key) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Delete")
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            OutlinedButton(onClick = vm::clearArchived, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Clear archive")
            }
        }
    }
}
