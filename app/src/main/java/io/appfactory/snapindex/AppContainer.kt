package io.appfactory.snapindex

import android.app.Activity
import android.content.Context
import androidx.glance.appwidget.updateAll
import io.appfactory.snapindex.data.DataStoreSettingsStore
import io.appfactory.snapindex.data.ScreenshotIndexer
import io.appfactory.snapindex.data.ScreenshotRepository
import io.appfactory.snapindex.data.SettingsStore
import io.appfactory.snapindex.data.SnapIndexDatabase
import io.appfactory.snapindex.platform.AccountAuthRepository
import io.appfactory.snapindex.platform.AndroidEntityActionHandler
import io.appfactory.snapindex.platform.BiometricVaultLock
import io.appfactory.snapindex.platform.CloudSyncRepository
import io.appfactory.snapindex.platform.EntitlementRepository
import io.appfactory.snapindex.platform.EntityActionHandler
import io.appfactory.snapindex.platform.InAppReviewHelper
import io.appfactory.snapindex.platform.LocalPreviewEntitlementRepository
import io.appfactory.snapindex.platform.MediaStoreScreenshotSource
import io.appfactory.snapindex.platform.PlatformProviders
import io.appfactory.snapindex.platform.PurgeScheduler
import io.appfactory.snapindex.platform.ScreenshotSource
import io.appfactory.snapindex.platform.SnapIndexWidget
import io.appfactory.snapindex.platform.VaultLock
import io.appfactory.snapindex.platform.WorkManagerPurgeScheduler
import java.io.File

data class AppDataDeps(
    val repository: ScreenshotRepository,
    val indexer: ScreenshotIndexer,
    val source: ScreenshotSource,
    val settings: SettingsStore,
)

data class AppPlatformDeps(
    val entitlements: EntitlementRepository,
    val auth: AccountAuthRepository,
    val cloudSync: CloudSyncRepository,
    val actions: EntityActionHandler,
    val vaultLock: VaultLock,
    val purgeScheduler: PurgeScheduler,
    val refreshWidget: suspend () -> Unit = {},
    val inAppReview: InAppReviewHelper = NoOpInAppReviewHelper,
)

private object NoOpInAppReviewHelper : InAppReviewHelper {
    override fun requestReviewIfEligible(activity: Activity) = Unit
}

/** Lightweight manual DI container (fast builds, zero annotation bloat). Tests construct it with fakes. */
class AppContainer(private val data: AppDataDeps, private val platform: AppPlatformDeps) {
    val repository: ScreenshotRepository get() = data.repository
    val indexer: ScreenshotIndexer get() = data.indexer
    val source: ScreenshotSource get() = data.source
    val settings: SettingsStore get() = data.settings
    val entitlements: EntitlementRepository get() = platform.entitlements
    val auth: AccountAuthRepository get() = platform.auth
    val cloudSync: CloudSyncRepository get() = platform.cloudSync
    val actions: EntityActionHandler get() = platform.actions
    val vaultLock: VaultLock get() = platform.vaultLock
    val purgeScheduler: PurgeScheduler get() = platform.purgeScheduler
    val refreshWidget: suspend () -> Unit get() = platform.refreshWidget
    val inAppReview: InAppReviewHelper get() = platform.inAppReview

    companion object {
        fun create(context: Context): AppContainer {
            val app = context.applicationContext
            val db = SnapIndexDatabase.build(app)
            val sharedDir = File(app.filesDir, "shared_shots")
            val repository = ScreenshotRepository(db.screenshotDao(), db, sharedShotsDir = sharedDir)
            val source = MediaStoreScreenshotSource(app)
            val settings = DataStoreSettingsStore(app)
            return AppContainer(
                data =
                AppDataDeps(
                    repository = repository,
                    indexer =
                    ScreenshotIndexer(
                        repository,
                        source,
                        PlatformProviders.ocrEngine(app),
                        PlatformProviders.qrDecoder(app),
                    ),
                    source = source,
                    settings = settings,
                ),
                platform =
                AppPlatformDeps(
                    entitlements = LocalPreviewEntitlementRepository(app),
                    auth = PlatformProviders.accountAuth(app),
                    cloudSync = PlatformProviders.cloudSync(app, repository, settings),
                    actions = AndroidEntityActionHandler(app),
                    vaultLock = BiometricVaultLock(app),
                    purgeScheduler = WorkManagerPurgeScheduler(app),
                    refreshWidget = { runCatching { SnapIndexWidget().updateAll(app) } },
                    inAppReview = PlatformProviders.inAppReview(),
                ),
            )
        }
    }
}
