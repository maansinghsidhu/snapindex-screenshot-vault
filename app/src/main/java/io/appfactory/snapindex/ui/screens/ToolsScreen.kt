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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.R
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.domain.cleanScreenshotTitle
import io.appfactory.snapindex.ui.components.IndexCard
import io.appfactory.snapindex.ui.theme.CodeStyle
import io.appfactory.snapindex.ui.theme.StampMonoStyle
import kotlinx.coroutines.delay
import java.math.BigDecimal

private const val COPY_HOLD_MS = 12000L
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
            Text(stringResource(R.string.nav_tools), style = MaterialTheme.typography.headlineMedium)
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
                if (pro) {
                    Text(
                        stringResource(R.string.tier_pro),
                        style = StampMonoStyle,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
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
private fun ProLock(testTag: String, onOpen: () -> Unit) {
    OutlinedButton(onClick = onOpen, modifier = Modifier.heightIn(min = 48.dp).testTag(testTag)) {
        Text(
            stringResource(R.string.tools_unlock_pro),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptsCard(state: SnapUiState, vm: SnapIndexViewModel) {
    SectionCard(
        stringResource(R.string.tools_receipts_title),
        stringResource(R.string.tools_receipts_subtitle),
        pro = true,
    ) {
        if (!state.isPro) {
            ProLock("btn_pro_lock_receipts") { vm.openOverlay(AppOverlay.SUBSCRIPTION) }
            return@SectionCard
        }
        if (state.receipts.isEmpty()) {
            Text(stringResource(R.string.tools_receipts_empty), style = MaterialTheme.typography.bodyMedium)
        } else {
            ReceiptsSummaryList(receipts = state.receipts, onOpenCard = vm::openCardByKey)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.export(markdown = state.defaultExportFormat.isMarkdown) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_primary"),
            ) {
                Text(
                    stringResource(R.string.tools_export_format, stringResource(state.defaultExportFormat.labelRes)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            val altMarkdown = !state.defaultExportFormat.isMarkdown
            OutlinedButton(
                onClick = { vm.export(markdown = altMarkdown) },
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_export_alt"),
            ) {
                Text(
                    stringResource(
                        if (altMarkdown) R.string.tools_export_markdown else R.string.tools_export_csv,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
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
private fun ReceiptsSummaryList(
    receipts: List<io.appfactory.snapindex.domain.ReceiptData>,
    onOpenCard: (String) -> Unit,
) {
    val totals =
        receipts.groupBy { it.currency }.mapValues { (_, list) ->
            list.fold(BigDecimal.ZERO) { acc, r -> acc + r.total }
        }
    val totalsText = totals.entries.joinToString(" · ") { "${it.key} ${it.value.toPlainString()}" }
    Text(
        stringResource(R.string.tools_receipts_across_format, totalsText, receipts.size),
        style = CodeStyle,
        color = MaterialTheme.colorScheme.tertiary,
    )
    receipts.forEach { r ->
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onOpenCard(r.sourceKey) }
                .padding(vertical = 4.dp)
                .testTag("receipt_row_${r.sourceKey}"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(r.merchant, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(
                        R.string.tools_receipt_meta_format,
                        r.date?.toString() ?: stringResource(R.string.tools_receipt_no_date),
                        r.tax?.toPlainString() ?: "—",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("${r.currency} ${r.total.toPlainString()}", style = CodeStyle)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
    val formatLabel = stringResource(payload.formatRes)
    Text(
        stringResource(R.string.tools_export_preview_format, formatLabel, payload.fileName),
        style = MaterialTheme.typography.labelLarge,
    )
    Text(payload.text, style = CodeStyle, modifier = Modifier.horizontalScroll(rememberScrollState()))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(
            onClick = {
                onCopy()
                copied = true
            },
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_copy_export"),
        ) {
            Text(
                stringResource(
                    if (copied) R.string.tools_copied_format else R.string.tools_copy_format,
                    formatLabel,
                ),
            )
        }
        TextButton(
            onClick = { shareText(context, payload, formatLabel)?.let(onShareError) },
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_share_export"),
        ) {
            Text(stringResource(R.string.tools_share_format, formatLabel))
        }
    }
}

private fun shareText(context: Context, payload: ExportPayload, formatLabel: String): String? {
    val send =
        Intent(Intent.ACTION_SEND)
            .setType(payload.mime)
            .putExtra(Intent.EXTRA_SUBJECT, payload.fileName)
            .putExtra(Intent.EXTRA_TEXT, payload.text.take(MAX_SHARE_CHARS))
    return runCatching {
        val chooser =
            Intent
                .createChooser(send, context.getString(R.string.tools_share_format, formatLabel))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
        null
    }.getOrElse {
        context.getString(R.string.tools_share_error_format, formatLabel)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PurgeCard(state: SnapUiState, vm: SnapIndexViewModel) {
    SectionCard(
        stringResource(R.string.tools_purge_title),
        stringResource(R.string.tools_purge_subtitle),
        pro = true,
    ) {
        if (!state.isPro) {
            ProLock("btn_pro_lock_purge") { vm.openOverlay(AppOverlay.SUBSCRIPTION) }
            return@SectionCard
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PurgeRule.entries.forEach { rule ->
                FilterChip(
                    selected = state.purgeRule == rule,
                    onClick = { vm.setPurgeRule(rule) },
                    label = { Text(stringResource(rule.labelRes)) },
                    modifier = Modifier.testTag("chip_purge_${rule.name.lowercase()}"),
                )
            }
        }
        if (state.purgeRule != PurgeRule.OFF) {
            val (toArchive, toClean) = state.purgePreviewCounts
            Text(
                stringResource(R.string.tools_purge_preview_format, toArchive, toClean),
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Button(
            onClick = vm::runPurgeNow,
            enabled = state.purgeRule != PurgeRule.OFF,
            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_run_purge"),
        ) {
            Text(stringResource(R.string.tools_run_purge_now))
        }
    }
}

@Composable
private fun VaultCard(state: SnapUiState, vm: SnapIndexViewModel) {
    SectionCard(
        stringResource(R.string.tools_vault_title),
        stringResource(R.string.tools_vault_subtitle),
        pro = true,
    ) {
        when {
            !state.isPro -> ProLock("btn_pro_lock_vault") { vm.openOverlay(AppOverlay.SUBSCRIPTION) }
            !state.vaultUnlocked -> {
                Text(
                    stringResource(R.string.tools_vault_locked_count_format, state.vaulted.size),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = vm::unlockVault,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_unlock_vault"),
                ) {
                    Text(stringResource(R.string.tools_unlock_vault))
                }
            }
            else -> {
                if (state.vaulted.isEmpty()) {
                    Text(
                        stringResource(R.string.tools_vault_empty),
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
                            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_unvault_${e.key}"),
                        ) {
                            Text(stringResource(R.string.tools_remove_from_vault))
                        }
                    }
                }
                OutlinedButton(
                    onClick = vm::lockVault,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_lock_vault"),
                ) {
                    Text(stringResource(R.string.tools_lock_vault))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArchiveCard(state: SnapUiState, vm: SnapIndexViewModel) {
    SectionCard(
        stringResource(R.string.tools_archive_title),
        stringResource(R.string.tools_archive_subtitle),
        pro = false,
    ) {
        if (state.archived.isEmpty()) {
            Text(stringResource(R.string.tools_archive_empty), style = MaterialTheme.typography.bodyMedium)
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
                        stringResource(e.bucketEnum.labelRes).uppercase(),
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
                        TextButton(
                            onClick = { vm.restore(e.key) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_restore_${e.key}"),
                        ) {
                            Text(stringResource(R.string.action_restore))
                        }
                        TextButton(
                            onClick = { vm.deleteEntry(e.key) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("btn_delete_${e.key}"),
                        ) {
                            Text(stringResource(R.string.action_delete))
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            OutlinedButton(
                onClick = vm::clearArchived,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_clear_archive"),
            ) {
                Text(stringResource(R.string.tools_clear_archive))
            }
        }
    }
}
