package io.appfactory.snapindex.platform

import android.content.Context

object PlatformProviders {
    fun ocrEngine(context: Context): OcrEngine = FossOcrEngine(context)

    fun qrDecoder(context: Context): QrDecoder = ZxingQrDecoder()

    fun accountAuth(context: Context): AccountAuthRepository = PlatformAccountAuthRepository()
}
