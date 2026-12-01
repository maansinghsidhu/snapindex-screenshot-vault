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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
private const val COPY_RESET_MS = 1500L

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

@OptIn(ExperimentalLayoutApi::class)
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
            .verticalScroll(scroll)
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DetailHeader(entity = entity, onDismiss = onDismiss)
        DetailVisualPreview(entity = entity, fullBitmap = fullBitmap)
        if (allEntities.isNotEmpty()) {
            Text("SMART ACTIONS", style = StampMonoStyle, color = MaterialTheme.colorScheme.primary)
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
                "Visual concepts: ${tags.joinToString(" · ")}",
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
            contentDescription = "Full screenshot for ${entity.name}",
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
                if (entity.isDemo) {
                    "Interactive demo card — test actions, search and exports."
                } else {
                    "On-device indexed card"
                },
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
            Text(
                "${entity.bucketEnum.label.uppercase()} · ${if (entity.isDemo) "DEMO" else "LOCAL"}",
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
        IconButton(onClick = onDismiss) {
            Icon(Icons.Filled.Close, contentDescription = "Close card details")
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
            Text("EXTRACTED RECEIPT · PRO", style = StampMonoStyle, color = MaterialTheme.colorScheme.tertiary)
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
                Text("Date: ${receipt.date ?: "—"}", style = MaterialTheme.typography.bodySmall)
                Text("Tax: ${receipt.tax?.toPlainString() ?: "—"}", style = CodeStyle)
                Text("${receipt.currency} ${receipt.total.toPlainString()}", style = CodeStyle)
            }
        }
    }
}

@Composable
private fun OcrTextSection(text: String, copiedAll: Boolean, onCopyAll: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "RECOGNISED TEXT",
            style = StampMonoStyle,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (text.isNotBlank()) {
            TextButton(onClick = onCopyAll, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(
                    if (copiedAll) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 4.dp),
                )
                Text(if (copiedAll) "Copied text" else "Copy all")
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
                text.ifBlank { "No text recognised — indexed by visual concepts." },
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
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(
                    if (entity.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp),
                )
                Text(
                    if (entity.pinned) "Unpin" else "Pin widget",
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(
                onClick = onVault,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(
                    if (entity.vaulted) Icons.Filled.LockOpen else Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp),
                )
                Text(
                    when {
                        entity.vaulted -> "Unvault"
                        isPro -> "Move to vault"
                        else -> "Vault · Pro"
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onShare,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                Text("Share OCR", maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onArchiveOrRestore,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                Text(if (entity.archived) "Restore" else "Archive", maxLines = 2, overflow = TextOverflow.Ellipsis)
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
        context.startActivity(Intent.createChooser(send, "Share card text").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        null
    }.getOrElse {
        "Unable to open share sheet"
    }
}

private const val MAX_SHARE_CHARS = 100_000
