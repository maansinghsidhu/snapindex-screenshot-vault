package io.appfactory.snapindex.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.R
import io.appfactory.snapindex.platform.AppTier
import io.appfactory.snapindex.platform.BillingPlan
import io.appfactory.snapindex.ui.theme.CardWhite
import io.appfactory.snapindex.ui.theme.CodeStyle
import io.appfactory.snapindex.ui.theme.DeepInk
import io.appfactory.snapindex.ui.theme.ElectricIndigo
import io.appfactory.snapindex.ui.theme.HighlighterMint
import io.appfactory.snapindex.ui.theme.StampMonoStyle

private data class PlanFeatureRow(
    @StringRes val featureRes: Int,
    val freeIncluded: Boolean,
    val proIncluded: Boolean = true,
)

private val snapIndexFeatures =
    listOf(
        PlanFeatureRow(R.string.sub_feature_ocr, freeIncluded = true),
        PlanFeatureRow(R.string.sub_feature_fts5, freeIncluded = true),
        PlanFeatureRow(R.string.sub_feature_chips, freeIncluded = true),
        PlanFeatureRow(R.string.sub_feature_semantic, freeIncluded = false),
        PlanFeatureRow(R.string.sub_feature_receipts, freeIncluded = false),
        PlanFeatureRow(R.string.sub_feature_purge, freeIncluded = false),
        PlanFeatureRow(R.string.sub_feature_vault, freeIncluded = false),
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
                val resolvedStatus =
                    uiState.statusMessageRes?.let { res ->
                        val planRes = uiState.statusPlanTitleRes
                        if (planRes != null) {
                            stringResource(res, stringResource(planRes))
                        } else {
                            stringResource(res)
                        }
                    } ?: status
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    border = BorderStroke(1.dp, HighlighterMint),
                ) {
                    Text(
                        resolvedStatus,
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
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_close_plans),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.sub_eyebrow),
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(R.string.sub_title),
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
                    stringResource(if (isPro) R.string.sub_banner_pro_tag else R.string.sub_banner_free_tag),
                    style = StampMonoStyle,
                    color = if (isPro) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(if (isPro) R.string.sub_banner_pro_name else R.string.sub_banner_free_name),
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(
                        when {
                            isPro -> R.string.sub_banner_pro_desc
                            isFoss -> R.string.sub_banner_foss_desc
                            else -> R.string.sub_banner_free_desc
                        },
                    ),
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
                Text(
                    stringResource(R.string.sub_compare_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.tier_free),
                    style = StampMonoStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(16.dp))
                Text(
                    stringResource(R.string.tier_pro),
                    style = StampMonoStyle,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            snapIndexFeatures.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        stringResource(item.featureRes),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        if (item.freeIncluded) Icons.Filled.Check else Icons.Filled.Remove,
                        contentDescription =
                        stringResource(
                            if (item.freeIncluded) R.string.cd_included_free else R.string.cd_not_in_free,
                        ),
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
                        contentDescription = stringResource(R.string.cd_included_pro),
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
            Text(
                stringResource(R.string.sub_foss_eyebrow),
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.tertiary,
            )
            Text(
                stringResource(R.string.sub_foss_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.sub_foss_body),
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
        Text(stringResource(R.string.sub_choose_plan), style = MaterialTheme.typography.titleLarge)
        BillingPlan.entries.forEach { plan ->
            val selected = plan == selectedPlan
            Card(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .selectable(selected = selected, role = Role.RadioButton) { onSelectPlan(plan) }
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
                            Text(stringResource(plan.titleRes), style = MaterialTheme.typography.titleMedium)
                            plan.badgeRes?.let { badgeRes ->
                                Text(
                                    stringResource(badgeRes),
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
                        Text(
                            stringResource(
                                R.string.sub_plan_price_cadence_format,
                                plan.price,
                                stringResource(plan.cadenceRes),
                            ),
                            style = CodeStyle,
                        )
                    }
                    Text(
                        stringResource(plan.summaryRes),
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
                    stringResource(R.string.sub_btn_switch_format, stringResource(uiState.selectedPlan.titleRes))
                } else {
                    stringResource(R.string.sub_btn_upgrade_format, uiState.selectedPlan.price)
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
                Text(
                    stringResource(R.string.sub_btn_restore),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = onManageSubscriptions,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_manage_subscription"),
            ) {
                Text(
                    stringResource(R.string.sub_btn_manage),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
            Text(stringResource(R.string.settings_btn_privacy_policy))
        }
        TextButton(
            onClick = onOpenTerms,
            modifier = Modifier.heightIn(min = 48.dp).testTag("link_sub_terms"),
        ) {
            Text(stringResource(R.string.settings_btn_terms_service))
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
        context.getString(R.string.sub_manage_fallback)
    }
}
