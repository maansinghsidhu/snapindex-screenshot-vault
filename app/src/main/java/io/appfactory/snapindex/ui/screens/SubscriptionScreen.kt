package io.appfactory.snapindex.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.platform.AppTier
import io.appfactory.snapindex.platform.BillingPlan
import io.appfactory.snapindex.ui.theme.CardWhite
import io.appfactory.snapindex.ui.theme.CodeStyle
import io.appfactory.snapindex.ui.theme.DeepInk
import io.appfactory.snapindex.ui.theme.ElectricIndigo
import io.appfactory.snapindex.ui.theme.HighlighterMint
import io.appfactory.snapindex.ui.theme.StampMonoStyle

private data class PlanFeatureRow(val feature: String, val freeIncluded: Boolean, val proIncluded: Boolean = true)

private val snapIndexFeatures =
    listOf(
        PlanFeatureRow("Incremental Offline OCR & QR Scanning", freeIncluded = true),
        PlanFeatureRow("SQLite FTS5 Search & Auto-Buckets", freeIncluded = true),
        PlanFeatureRow("1-Tap Smart Entity Chips (OTP, Wi-Fi, Tracking)", freeIncluded = true),
        PlanFeatureRow("Semantic Visual + Text Search (“blue sneakers”)", freeIncluded = false),
        PlanFeatureRow("Receipt Extractor + CSV & Markdown Export", freeIncluded = false),
        PlanFeatureRow("Auto-Expire Smart Purge Rules (7 / 30 days)", freeIncluded = false),
        PlanFeatureRow("Biometric Private Vault + FLAG_SECURE Shield", freeIncluded = false),
    )

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SubscriptionScreen(
    uiState: SubscriptionUiState,
    onSelectPlan: (BillingPlan) -> Unit,
    onUpgrade: () -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onBack: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    Surface(
        modifier =
        modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true }
            .testTag("screen_subscription"),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SubscriptionTopBar(onBack = onBack)
            CurrentPlanBannerCard(tier = uiState.tier, isFoss = uiState.isFoss)
            FeatureComparisonCard()
            if (uiState.isFoss) {
                FossEditionCard()
            } else {
                PlanSelectorSection(
                    selectedPlan = uiState.selectedPlan,
                    onSelectPlan = onSelectPlan,
                )
                PlayPurchaseActions(
                    uiState = uiState,
                    onUpgrade = onUpgrade,
                    onRestorePurchases = onRestorePurchases,
                    onManageSubscriptions = {
                        openPlaySubscriptions(context)?.let(onMessage)
                    },
                )
            }
            uiState.statusMessage?.let { status ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.dp, HighlighterMint),
                ) {
                    Text(
                        status,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
            LegalFooterLinks(onOpenPrivacy = onOpenPrivacy, onOpenTerms = onOpenTerms)
        }
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("btn_sub_back")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close Plans")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "ON-DEVICE PRO ARCHIVE · ZERO ADS",
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                "SnapIndex Plans",
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CurrentPlanBannerCard(tier: AppTier, isFoss: Boolean) {
    val isPro = tier == AppTier.PRO
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, if (isPro) ElectricIndigo else MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(14.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(if (isPro) HighlighterMint else ElectricIndigo))
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProEmblemIllustration(modifier = Modifier.size(60.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (isPro) "ACTIVE PLAN · PRO" else "CURRENT PLAN · FREE",
                    style = StampMonoStyle,
                    color = if (isPro) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (isPro) "SnapIndex Pro" else "SnapIndex Free",
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when {
                        isPro -> "All semantic search, receipt export, purge & vault tools are unlocked."
                        isFoss -> "Core offline OCR & FTS5 search are unlocked with zero ads."
                        else -> "Upgrade anytime for semantic recall, expense exports & biometric vault."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProEmblemIllustration(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    val rule = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = ElectricIndigo.copy(alpha = 0.2f),
            topLeft = Offset(w * 0.16f, h * 0.08f),
            size = Size(w * 0.72f, h * 0.72f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawRoundRect(
            color = bg,
            topLeft = Offset(w * 0.08f, h * 0.2f),
            size = Size(w * 0.76f, h * 0.72f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawRect(
            color = ElectricIndigo,
            topLeft = Offset(w * 0.08f, h * 0.2f),
            size = Size(w * 0.76f, h * 0.1f),
        )
        drawLine(rule, Offset(w * 0.18f, h * 0.48f), Offset(w * 0.72f, h * 0.48f), strokeWidth = 3f)
        drawLine(rule, Offset(w * 0.18f, h * 0.64f), Offset(w * 0.58f, h * 0.64f), strokeWidth = 3f)
        drawCircle(HighlighterMint, radius = w * 0.14f, center = Offset(w * 0.74f, h * 0.76f))
    }
}

@Composable
private fun FeatureComparisonCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Free vs. Pro", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text("FREE", style = StampMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.size(16.dp))
                Text("PRO", style = StampMonoStyle, color = MaterialTheme.colorScheme.primary)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            snapIndexFeatures.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        item.feature,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        if (item.freeIncluded) Icons.Filled.Check else Icons.Filled.Remove,
                        contentDescription = if (item.freeIncluded) "Included in Free" else "Not in Free",
                        tint =
                        if (item.freeIncluded) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(12.dp))
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "Included in Pro",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FossEditionCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, HighlighterMint),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("OPEN-SOURCE FOSS EDITION", style = StampMonoStyle, color = MaterialTheme.colorScheme.tertiary)
            Text(
                "Zero Play Billing, zero trackers, 100% offline",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "This open-source build contains zero proprietary billing libraries. You can explore every " +
                    "Pro workflow tool locally from Settings → Developer & QA Preview.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanSelectorSection(selectedPlan: BillingPlan, onSelectPlan: (BillingPlan) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Choose a Plan", style = MaterialTheme.typography.titleLarge)
        BillingPlan.entries.forEach { plan ->
            val selected = plan == selectedPlan
            Card(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.RadioButton) { onSelectPlan(plan) }
                    .testTag("plan_card_${plan.name.lowercase()}"),
                colors =
                CardDefaults.cardColors(
                    containerColor =
                    if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                ),
                border =
                BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(plan.title, style = MaterialTheme.typography.titleMedium)
                            plan.badge?.let { badge ->
                                Text(
                                    badge,
                                    style = StampMonoStyle,
                                    color = DeepInk,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier =
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(HighlighterMint)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text("${plan.price} · ${plan.cadence}", style = CodeStyle)
                    }
                    Text(
                        plan.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayPurchaseActions(
    uiState: SubscriptionUiState,
    onUpgrade: () -> Unit,
    onRestorePurchases: () -> Unit,
    onManageSubscriptions: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onUpgrade,
            enabled = !uiState.isProcessing,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo, contentColor = CardWhite),
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("btn_upgrade_pro"),
        ) {
            Text(
                if (uiState.tier == AppTier.PRO) {
                    "Switch / Upgrade Plan (${uiState.selectedPlan.title})"
                } else {
                    "Upgrade to SnapIndex Pro · ${uiState.selectedPlan.price}"
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OutlinedButton(
                onClick = onRestorePurchases,
                enabled = !uiState.isProcessing,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_restore_purchases"),
            ) {
                Text("Restore Purchases", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(
                onClick = onManageSubscriptions,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_manage_subscription"),
            ) {
                Text("Manage Subscription", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegalFooterLinks(onOpenPrivacy: () -> Unit, onOpenTerms: () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(
            onClick = onOpenPrivacy,
            modifier = Modifier.heightIn(min = 48.dp).testTag("link_sub_privacy"),
        ) {
            Text("Privacy Policy")
        }
        TextButton(
            onClick = onOpenTerms,
            modifier = Modifier.heightIn(min = 48.dp).testTag("link_sub_terms"),
        ) {
            Text("Terms of Service")
        }
    }
}

private fun openPlaySubscriptions(context: Context): String? {
    val intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/account/subscriptions"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(intent)
        null
    }.getOrElse {
        "Open Google Play → Payments & subscriptions to manage subscriptions."
    }
}
