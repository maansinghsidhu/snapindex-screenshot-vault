package io.appfactory.snapindex.platform

import kotlinx.coroutines.flow.StateFlow

enum class AppTier {
    FREE,
    PRO,
}

enum class EntitlementSource {
    DEFAULT_FREE,
    LOCAL_PREVIEW_UNLOCK,
    PLAY_BILLING,
}

enum class BillingPlan(
    val title: String,
    val price: String,
    val cadence: String,
    val summary: String,
    val badge: String? = null,
) {
    MONTHLY(
        title = "Monthly",
        price = "$2.99",
        cadence = "per month",
        summary = "Flexible monthly access to semantic search, receipt export & vault.",
    ),
    YEARLY(
        title = "Yearly",
        price = "$19.99",
        cadence = "per year",
        summary = "Save 44% — full Pro toolkit for an entire year of organized recall.",
        badge = "BEST VALUE · SAVE 44%",
    ),
    LIFETIME(
        title = "Lifetime",
        price = "$39.99",
        cadence = "one-time",
        summary = "Pay once and keep every on-device Pro workflow tool forever.",
    ),
}

/**
 * Single source of truth for Free vs Pro entitlements across the app.
 * UI & ViewModels read [tier] only, allowing full Free/Pro testing before
 * Google Play Billing is connected in `src/play/`.
 */
interface EntitlementRepository {
    val tier: StateFlow<AppTier>
    val source: StateFlow<EntitlementSource>
    val isBillingLive: Boolean

    suspend fun setPreviewTier(tier: AppTier)

    suspend fun refreshEntitlements()

    suspend fun restorePurchases(): Result<AppTier>
}
