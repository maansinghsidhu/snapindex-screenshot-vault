package io.appfactory.snapindex.ui.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.R
import io.appfactory.snapindex.data.ScreenshotEntity
import io.appfactory.snapindex.domain.ReceiptData
import io.appfactory.snapindex.domain.ReceiptExtractor
import io.appfactory.snapindex.domain.SmartEntity
import io.appfactory.snapindex.domain.cleanScreenshotTitle
import io.appfactory.snapindex.ui.theme.CodeStyle
import io.appfactory.snapindex.ui.theme.HighlighterMint
import io.appfactory.snapindex.ui.theme.Newsreader
import io.appfactory.snapindex.ui.theme.StampMonoStyle
import kotlinx.coroutines.delay

private const val FULL_IMG_DIM = 1024
private const val COPY_RESET_MS = 12000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailSheet(
    entity: ScreenshotEntity,
    isPro: Boolean,
    onDismiss: () -> Unit,
    onEntity: (SmartEntity) -> Unit,
    onCopyAll: (String) -> Unit,
    onPin: () -> Unit,
    onVault: () -> Unit,
    onArchiveOrRestore: () -> Unit,
    onShareError: (String) -> Unit = {},
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        CardDetailContent(
            entity = entity,
            isPro = isPro,
            onDismiss = onDismiss,
            onEntity = onEntity,
            onCopyAll = onCopyAll,
            onPin = onPin,
            onVault = onVault,
            onArchiveOrRestore = onArchiveOrRestore,
            onShareError = onShareError,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun CardDetailContent(
    entity: ScreenshotEntity,
    isPro: Boolean,
    onDismiss: () -> Unit,
    onEntity: (SmartEntity) -> Unit,
    onCopyAll: (String) -> Unit,
    onPin: () -> Unit,
    onVault: () -> Unit,
    onArchiveOrRestore: () -> Unit,
    onShareError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scroll = rememberScrollState()
    val fullBitmap = rememberScreenshotBitmap(entity.uri, maxDim = FULL_IMG_DIM)
    val receipt =
        remember(entity.key, entity.ocrText, isPro) {
            if (isPro) ReceiptExtractor.extract(entity.key, entity.ocrText) else null
        }
    val allEntities = remember(entity.key, entity.entities) { entity.smartEntities }
    var copiedAll by remember(entity.key) { mutableStateOf(false) }
    LaunchedEffect(copiedAll) {
        if (copiedAll) {
            delay(COPY_RESET_MS)
            copiedAll = false
        }
    }

    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .semantics { testTagsAsResourceId = true }
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailHeader(entity = entity, onDismiss = onDismiss)
        DetailVisualPreview(entity = entity, fullBitmap = fullBitmap)
        if (allEntities.isNotEmpty()) {
            Text(
                stringResource(R.string.detail_smart_actions),
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                allEntities.forEach { e -> EntityPill(e, onClick = { onEntity(e) }) }
            }
        }
        if (receipt != null) {
            ReceiptBreakdownCard(receipt = receipt)
        }
        OcrTextSection(
            text = entity.ocrText,
            copiedAll = copiedAll,
            onCopyAll = {
                onCopyAll(entity.ocrText)
                copiedAll = true
            },
        )
        val tags = entity.tags.split(' ').filter { it.isNotBlank() }
        if (tags.isNotEmpty()) {
            Text(
                stringResource(R.string.detail_visual_concepts_format, tags.joinToString(" · ")),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        DetailActionsRow(
            entity = entity,
            isPro = isPro,
            onPin = onPin,
            onVault = onVault,
            onShare = { shareCardText(context, entity)?.let(onShareError) },
            onArchiveOrRestore = onArchiveOrRestore,
        )
    }
}

@Composable
private fun DetailVisualPreview(entity: ScreenshotEntity, fullBitmap: androidx.compose.ui.graphics.ImageBitmap?) {
    if (fullBitmap != null) {
        Image(
            bitmap = fullBitmap,
            contentDescription = stringResource(R.string.cd_full_screenshot_format, entity.name),
            contentScale = ContentScale.Fit,
            modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CardVisualBadge(entity = entity, sizeDp = 72)
            Text(
                stringResource(
                    if (entity.isDemo) R.string.detail_demo_card_hint else R.string.detail_local_card_hint,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DetailHeader(entity: ScreenshotEntity, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            val bucketLabel = stringResource(entity.bucketEnum.labelRes).uppercase()
            Text(
                stringResource(
                    if (entity.isDemo) R.string.detail_header_demo_format else R.string.detail_header_local_format,
                    bucketLabel,
                ),
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                cleanScreenshotTitle(entity.name),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.testTag("btn_detail_close")) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_close_card_details))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptBreakdownCard(receipt: ReceiptData) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        border = BorderStroke(1.dp, HighlighterMint.copy(alpha = 0.6f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.detail_receipt_badge),
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Text(
                receipt.merchant,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    stringResource(R.string.detail_receipt_date_format, receipt.date?.toString() ?: "—"),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    stringResource(R.string.detail_receipt_tax_format, receipt.tax?.toPlainString() ?: "—"),
                    style = CodeStyle,
                )
                Text(
                    stringResource(
                        R.string.detail_receipt_currency_total_format,
                        receipt.currency,
                        receipt.total.toPlainString(),
                    ),
                    style = CodeStyle,
                )
            }
        }
    }
}

@Composable
private fun OcrTextSection(text: String, copiedAll: Boolean, onCopyAll: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.detail_recognised_text),
            style = StampMonoStyle,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (text.isNotBlank()) {
            TextButton(onClick = onCopyAll, modifier = Modifier.heightIn(min = 48.dp).testTag("btn_detail_copy_all")) {
                Icon(
                    if (copiedAll) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 4.dp),
                )
                Text(stringResource(if (copiedAll) R.string.detail_copied_text else R.string.detail_copy_all))
            }
        }
    }
    Box(
        modifier =
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.background)
            .padding(12.dp),
    ) {
        SelectionContainer {
            Text(
                text.ifBlank { stringResource(R.string.detail_no_text_body) },
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = Newsreader),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun DetailActionsRow(
    entity: ScreenshotEntity,
    isPro: Boolean,
    onPin: () -> Unit,
    onVault: () -> Unit,
    onShare: () -> Unit,
    onArchiveOrRestore: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onPin,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_detail_pin"),
            ) {
                Icon(
                    if (entity.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp),
                )
                Text(
                    stringResource(if (entity.pinned) R.string.action_unpin else R.string.action_pin_widget),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onVault,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_detail_vault"),
            ) {
                Icon(
                    if (entity.vaulted) Icons.Filled.LockOpen else Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp),
                )
                Text(
                    stringResource(
                        when {
                            entity.vaulted -> R.string.action_unvault
                            isPro -> R.string.action_move_to_vault
                            else -> R.string.action_vault_pro
                        },
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_detail_share"),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                Text(stringResource(R.string.action_share_ocr), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onArchiveOrRestore,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("btn_detail_archive"),
            ) {
                Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                Text(
                    stringResource(if (entity.archived) R.string.action_restore else R.string.action_archive),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

private fun shareCardText(context: Context, entity: ScreenshotEntity): String? {
    val payload =
        buildString {
            appendLine(cleanScreenshotTitle(entity.name))
            if (entity.ocrText.isNotBlank()) {
                appendLine()
                append(entity.ocrText)
            }
        }.take(MAX_SHARE_CHARS)
    val send =
        Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, entity.name)
            .putExtra(Intent.EXTRA_TEXT, payload)
    return runCatching {
        context.startActivity(
            Intent
                .createChooser(send, context.getString(R.string.chooser_share_card_text))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        null
    }.getOrElse {
        context.getString(R.string.error_share_sheet)
    }
}

private const val MAX_SHARE_CHARS = 100_000
