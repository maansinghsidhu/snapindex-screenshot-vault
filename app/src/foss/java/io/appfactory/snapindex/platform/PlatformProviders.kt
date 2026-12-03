package io.appfactory.snapindex.platform

import android.content.Context
import io.appfactory.snapindex.data.ScreenshotRepository
import io.appfactory.snapindex.data.SettingsStore

object PlatformProviders {
    fun ocrEngine(context: Context): OcrEngine = FossOcrEngine(context)

    fun qrDecoder(context: Context): QrDecoder = ZxingQrDecoder()

    fun accountAuth(@Suppress("UNUSED_PARAMETER") context: Context): AccountAuthRepository =
        PlatformAccountAuthRepository()

    fun cloudSync(
        @Suppress("UNUSED_PARAMETER") context: Context,
        @Suppress("UNUSED_PARAMETER") repository: ScreenshotRepository,
        @Suppress("UNUSED_PARAMETER") settings: SettingsStore,
    ): CloudSyncRepository = PlatformCloudSyncRepository()

    fun inAppReview(): InAppReviewHelper = PlatformInAppReviewHelper()
}
