package io.appfactory.snapindex.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.data.ScreenshotEntity
import io.appfactory.snapindex.domain.EntityType
import io.appfactory.snapindex.domain.SmartEntity
import io.appfactory.snapindex.domain.cleanScreenshotTitle
import io.appfactory.snapindex.ui.theme.CodeStyle
import io.appfactory.snapindex.ui.theme.DeepInk
import io.appfactory.snapindex.ui.theme.ElectricIndigo
import io.appfactory.snapindex.ui.theme.HighlighterMint
import io.appfactory.snapindex.ui.theme.MintDeep
import io.appfactory.snapindex.ui.theme.Newsreader
import io.appfactory.snapindex.ui.theme.StampMonoStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import kotlin.math.abs

private const val ARCHIVE_THRESHOLD = 0.38f
private const val RESISTANCE = 0.85f
private const val COPIED_HOLD_MS = 1500L
private const val MAX_PILLS = 6

val LocalSnapHapticsEnabled = compositionLocalOf { true }

/** Tactile swipe-to-archive: the card follows the finger, rubber-bands, snaps back or flies off with a haptic. */
@Composable
fun SwipeToArchive(onArchive: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val offset = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(1) }
    var crossedThreshold by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalSnapHapticsEnabled.current
    val view = LocalView.current

    Box(modifier = modifier.fillMaxWidth()) {
        if (abs(offset.value) > 1f) {
            ArchivePocket(offset = offset.value, width = width, modifier = Modifier.matchParentSize())
        }
        Box(
            modifier =
            Modifier
                .offset { IntOffset(offset.value.toInt(), 0) }
                .graphicsLayer { rotationZ = (offset.value / width) * 4f }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state =
                    rememberDraggableState { delta ->
                        val next = offset.value + delta * RESISTANCE
                        val nowCrossed = abs(next) > width * ARCHIVE_THRESHOLD
                        if (nowCrossed && !crossedThreshold) {
                            crossedThreshold = true
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        } else if (!nowCrossed && crossedThreshold) {
                            crossedThreshold = false
                        }
                        scope.launch { offset.snapTo(next) }
                    },
                    onDragStopped = {
                        crossedThreshold = false
                        if (abs(offset.value) > width * ARCHIVE_THRESHOLD) {
                            if (hapticsEnabled) {
                                val confirmConst =
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        HapticFeedbackConstants.CONFIRM
                                    } else {
                                        HapticFeedbackConstants.LONG_PRESS
                                    }
                                runCatching { view.performHapticFeedback(confirmConst) }
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            val target = if (offset.value > 0) width * 1.3f else -width * 1.3f
                            offset.animateTo(target, spring(stiffness = Spring.StiffnessLow))
                            onArchive()
                        } else {
                            val bounce =
                                spring<Float>(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow,
                                )
                            offset.animateTo(0f, bounce)
                        }
                    },
                ).onSizeChanged { width = it.width.coerceAtLeast(1) },
        ) { content() }
    }
}

@Composable
private fun ArchivePocket(offset: Float, width: Int, modifier: Modifier = Modifier) {
    val startSide = offset >= 0f
    val pastThreshold = abs(offset) > width * ARCHIVE_THRESHOLD
    Box(
        modifier =
        modifier
            .clip(MaterialTheme.shapes.large)
            .background(if (pastThreshold) HighlighterMint else HighlighterMint.copy(alpha = 0.88f)),
        contentAlignment = if (startSide) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Filled.Archive, contentDescription = null, tint = DeepInk, modifier = Modifier.size(24.dp))
            if (abs(offset) > width * 0.14f) {
                Text(
                    if (pastThreshold) "RELEASE TO FILE" else "ARCHIVE",
                    style = StampMonoStyle.copy(fontWeight = FontWeight.Bold),
                    color = DeepInk,
                )
            }
        }
    }
}

@Composable
fun EntityPill(entity: SmartEntity, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val hapticsEnabled = LocalSnapHapticsEnabled.current
    val view = LocalView.current
    val copyStyle = entity.type.copyStyle
    val inlineCopyMorph = entity.type in setOf(EntityType.OTP, EntityType.PROMO, EntityType.TRACKING)
    var copied by remember(entity) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_HOLD_MS)
            copied = false
        }
    }

    val container =
        when {
            copied -> MintDeep
            copyStyle -> HighlighterMint
            else -> ElectricIndigo
        }
    val content =
        when {
            copied -> Color.White
            copyStyle -> DeepInk
            else -> Color.White
        }
    val action = entityActionDescription(entity)

    Box(
        modifier =
        modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .semantics(mergeDescendants = true) { contentDescription = action }
            .clickable(role = Role.Button) {
                if (hapticsEnabled) {
                    runCatching { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK) }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                if (inlineCopyMorph) copied = true
                onClick()
            }.testTag("pill-${entity.type.name}"),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier =
            Modifier
                .clip(CircleShape)
                .background(container)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AnimatedContent(
                targetState = copied,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "entity-pill-morph",
            ) { isCopied ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        if (isCopied) Icons.Filled.Check else iconFor(entity.type),
                        contentDescription = null,
                        tint = content,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        if (isCopied) "Copied" else entity.display,
                        style = if (copyStyle) CodeStyle else MaterialTheme.typography.labelLarge,
                        color = content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun entityActionDescription(entity: SmartEntity): String = when (entity.type) {
    EntityType.OTP, EntityType.PROMO, EntityType.TRACKING -> "Copy ${entity.type.label} ${entity.value}"
    EntityType.WIFI -> "Join Wi-Fi ${entity.display}"
    EntityType.URL -> "Open link ${entity.value}"
    EntityType.PHONE -> "Dial ${entity.value}"
    EntityType.EMAIL -> "E-mail ${entity.value}"
    EntityType.DATE -> "Add ${entity.value} to calendar"
}

private fun iconFor(type: EntityType): ImageVector = when (type) {
    EntityType.OTP, EntityType.PROMO, EntityType.TRACKING -> Icons.Filled.ContentCopy
    EntityType.WIFI -> Icons.Filled.Wifi
    EntityType.URL -> Icons.Filled.Link
    EntityType.PHONE -> Icons.Filled.Phone
    EntityType.EMAIL -> Icons.Filled.Email
    EntityType.DATE -> Icons.Filled.CalendarMonth
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IndexCard(
    entity: ScreenshotEntity,
    index: Int,
    isPro: Boolean,
    onOpen: () -> Unit,
    onEntity: (SmartEntity) -> Unit,
    onPin: () -> Unit,
    onArchive: () -> Unit,
    onVault: () -> Unit,
    modifier: Modifier = Modifier,
    semanticReasons: List<String> = emptyList(),
) {
    var hasDealt by rememberSaveable(entity.key) { mutableStateOf(false) }
    val appear = remember(entity.key) { Animatable(if (hasDealt) 1f else 0f) }
    LaunchedEffect(entity.key) {
        if (!hasDealt) {
            delay((index.coerceAtMost(8) * 35).toLong())
            appear.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
            )
            hasDealt = true
        }
    }
    val ruleColor = MaterialTheme.colorScheme.outlineVariant
    val topBarColor = if (entity.pinned) MaterialTheme.colorScheme.tertiary else ElectricIndigo
    val entities = remember(entity.key, entity.entities) { entity.smartEntities }

    Column(
        modifier =
        modifier.graphicsLayer {
            val p = appear.value
            translationY = (1f - p) * 48.dp.toPx()
            rotationZ = (1f - p) * 1.5f
            alpha = p.coerceIn(0f, 1f)
        },
    ) {
        Card(
            modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Open card details", onClick = onOpen)
                .testTag("card-${entity.key}"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, ruleColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(topBarColor))
            Column(modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 4.dp)) {
                CardHeader(entity = entity, ruleColor = ruleColor)
                RuledExcerpt(text = entity.ocrText, ruleColor = ruleColor)
                if (semanticReasons.isNotEmpty()) {
                    Text(
                        "Match: ${semanticReasons.joinToString(" · ")}",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                if (entities.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        entities.take(MAX_PILLS).forEach { e -> EntityPill(e, onClick = { onEntity(e) }) }
                    }
                }
                CardActionBar(entity = entity, isPro = isPro, onPin = onPin, onVault = onVault, onArchive = onArchive)
            }
        }
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
                .background(ruleColor.copy(alpha = 0.7f)),
        )
    }
}

@Composable
private fun CardHeader(entity: ScreenshotEntity, ruleColor: Color) {
    val pinAccent = MaterialTheme.colorScheme.tertiary
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val pinTag = if (entity.pinned) "PINNED · " else ""
                Text(
                    "$pinTag${entity.bucketEnum.label.uppercase()} · ${relativeAge(entity.takenAt)}",
                    style = StampMonoStyle,
                    color = if (entity.pinned) pinAccent else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (entity.pinned) {
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = null,
                        tint = pinAccent,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Text(
                cleanScreenshotTitle(entity.name),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            HorizontalRule(ruleColor)
        }
        CardVisualBadge(entity = entity)
    }
}

@Composable
private fun RuledExcerpt(text: String, ruleColor: Color) {
    val faintRule = ruleColor.copy(alpha = 0.45f)
    val excerptStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = Newsreader)
    val stepPx = with(LocalDensity.current) { excerptStyle.lineHeight.toPx() }
    Text(
        excerpt(text),
        style = excerptStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
        modifier =
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, end = 4.dp)
            .drawBehind {
                var y = stepPx
                while (y < size.height) {
                    drawLine(faintRule, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    y += stepPx
                }
            },
    )
}

@Composable
private fun CardActionBar(
    entity: ScreenshotEntity,
    isPro: Boolean,
    onPin: () -> Unit,
    onVault: () -> Unit,
    onArchive: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onPin) {
            Icon(
                if (entity.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                contentDescription = if (entity.pinned) "Unpin ${entity.name}" else "Pin ${entity.name} to widget",
                tint =
                if (entity.pinned) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        IconButton(onClick = onVault) {
            Icon(
                Icons.Filled.Lock,
                contentDescription = "Move ${entity.name} to Private Vault",
                tint = if (isPro) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
            )
        }
        IconButton(onClick = onArchive) {
            Icon(Icons.Filled.Archive, contentDescription = "Archive ${entity.name}")
        }
    }
}

@Composable
private fun HorizontalRule(color: Color) {
    Spacer(Modifier.height(4.dp))
    Box(Modifier.fillMaxWidth().height(1.dp).background(color))
}

private fun excerpt(text: String): String = text
    .lines()
    .filter { it.isNotBlank() }
    .joinToString("  ·  ")
    .ifBlank { "No text recognised — indexed by visual concepts" }

private fun relativeAge(takenAt: Long): String {
    val diffMs = (System.currentTimeMillis() - takenAt).coerceAtLeast(0L)
    val days = TimeUnit.MILLISECONDS.toDays(diffMs)
    val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
    return when {
        days >= 1 -> "${days}D AGO"
        hours >= 1 -> "${hours}H AGO"
        else -> "TODAY"
    }
}

@Composable
fun ProBadge(isPro: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = if (isPro) "SnapIndex Pro active, manage plan" else "Free plan, view SnapIndex Pro plans"
    Box(
        modifier =
        modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .semantics(mergeDescendants = true) { contentDescription = label }
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("badge_plan"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (isPro) "PRO" else "FREE",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (isPro) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
            Modifier
                .clip(CircleShape)
                .background(if (isPro) ElectricIndigo else MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
