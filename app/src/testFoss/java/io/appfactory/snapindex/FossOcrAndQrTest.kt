package io.appfactory.snapindex

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import io.appfactory.snapindex.platform.FossOcrEngine
import io.appfactory.snapindex.platform.ZxingQrDecoder
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FossOcrAndQrTest {
    @Test
    fun fossOcrEngine_skipsBlankBitmapAndFallsBackGracefullyOnInkedBitmap() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = FossOcrEngine(context)

        val blank = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        val blankResult = engine.recognize(blank)
        assertEquals("", blankResult.text)
        assertEquals(0f, blankResult.confidence)
        assertEquals(engine.displayName, blankResult.engineName)

        val inked = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        val canvas = Canvas(inked)
        val paint = Paint().apply { color = Color.BLACK }
        canvas.drawRect(8f, 8f, 56f, 24f, paint)
        val inkedResult = engine.recognize(inked)
        assertEquals(engine.displayName, inkedResult.engineName)
        assertEquals("", inkedResult.text)
        assertTrue(inkedResult.confidence in 0f..1f)
    }

    @Test
    fun zxingQrDecoder_returnsEmptyForBlankAndDecodesGeneratedQrBitmap() = runBlocking {
        val decoder = ZxingQrDecoder()
        val blank = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        assertEquals(emptyList<String>(), decoder.decode(blank))

        val payload = "WIFI:T:WPA;S:CafeMint;P:latte2026;;"
        val size = 256
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size)
        val pixels =
            IntArray(size * size) { i ->
                if (matrix[i % size, i / size]) Color.BLACK else Color.WHITE
            }
        val qrBitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        assertEquals(listOf(payload), decoder.decode(qrBitmap))
    }
}
