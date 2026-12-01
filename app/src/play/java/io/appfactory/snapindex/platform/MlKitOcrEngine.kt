package io.appfactory.snapindex.platform

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

/** Bundled (no model download) Google ML Kit Text Recognition v2. */
class MlKitOcrEngine : OcrEngine {
    override val displayName: String = "ML Kit Text Recognition v2 (bundled)"

    override suspend fun recognize(bitmap: Bitmap): OcrResult {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            val text = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await().text.trim()
            OcrResult(text, displayName, if (text.isEmpty()) 0f else CONFIDENCE)
        } finally {
            recognizer.close()
        }
    }

    private companion object {
        const val CONFIDENCE = 0.94f
    }
}
