package io.appfactory.snapindex.platform

import android.graphics.Bitmap
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pure-Java ZXing core QR / barcode decoder (Apache-2.0, zero Google Play Services). */
class ZxingQrDecoder : QrDecoder {
    override suspend fun decode(bitmap: Bitmap): List<String> = withContext(Dispatchers.Default) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)
        val hints = mapOf(DecodeHintType.TRY_HARDER to true)
        val reader = MultiFormatReader().apply { setHints(hints) }
        val attempts = listOf(source, source.invert())
        attempts.mapNotNull { src ->
            try {
                reader.decodeWithState(BinaryBitmap(HybridBinarizer(src))).text
            } catch (_: NotFoundException) {
                null
            } finally {
                reader.reset()
            }
        }.distinct()
    }
}
