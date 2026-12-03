package io.appfactory.snapindex.platform

import android.content.Context
import io.appfactory.snapindex.data.ScreenshotRepository
import io.appfactory.snapindex.data.SettingsStore

object PlatformProviders {
    fun ocrEngine(@Suppress("UNUSED_PARAMETER") context: Context): OcrEngine = MlKitOcrEngine()

    fun qrDecoder(@Suppress("UNUSED_PARAMETER") context: Context): QrDecoder = MlKitQrDecoder()

    fun accountAuth(context: Context): AccountAuthRepository = PlatformAccountAuthRepository(context)

    fun cloudSync(context: Context, repository: ScreenshotRepository, settings: SettingsStore): CloudSyncRepository =
        PlatformCloudSyncRepository(context, repository, settings)

    fun inAppReview(): InAppReviewHelper = PlatformInAppReviewHelper()
}
