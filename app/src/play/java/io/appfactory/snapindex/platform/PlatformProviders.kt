package io.appfactory.snapindex.platform

import android.content.Context

object PlatformProviders {
    fun ocrEngine(context: Context): OcrEngine = MlKitOcrEngine()

    fun qrDecoder(context: Context): QrDecoder = MlKitQrDecoder()

    fun accountAuth(context: Context): AccountAuthRepository = PlatformAccountAuthRepository(context)
}
