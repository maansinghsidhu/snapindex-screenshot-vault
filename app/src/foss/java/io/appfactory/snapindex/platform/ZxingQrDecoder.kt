package io.appfactory.snapindex.platform

import android.graphics.Bitmap
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pure-Java ZXing core QR / barcode decoder (Apache-2.0, zero Google Play Services). */
class ZxingQrDecoder : QrDecoder {
    override suspend fun decode(bitmap: Bitmap): List<String> = withContext(Dispatchers.Default) {
        if (bitmap.isRecycled) return@withContext emptyList()
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0 || w.toLong() * h > MAX_QR_PIXELS) return@withContext emptyList()
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)
        val hints = mapOf(DecodeHintType.TRY_HARDER to true)
        val reader = MultiFormatReader().apply { setHints(hints) }
        val attempts = listOf(source, source.invert())
        attempts.mapNotNull { src ->
            try {
                reader.decodeWithState(BinaryBitmap(HybridBinarizer(src))).text
            } catch (_: ReaderException) {
                null
            } finally {
                reader.reset()
            }
        }.distinct()
    }

    private companion object {
        const val MAX_QR_PIXELS = 16_000_000L
    }
}
