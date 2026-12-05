package io.appfactory.snapindex.platform

import android.content.Context
import android.graphics.Bitmap
import com.googlecode.tesseract.android.TessBaseAPI
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * 100% open-source, zero-GMS local OCR engine for F-Droid and GitHub Releases powered by
 * Apache-2.0 Tesseract 5 (`tesseract4android`).
 *
 * Uses a fast ink-density probe to skip blank images and falls back cleanly in headless JVM /
 * Robolectric environments where native `.so` binaries are unavailable.
 */
class FossOcrEngine(private val context: Context) : OcrEngine {
    override val displayName: String = "Tesseract 5 (FOSS offline)"

    private val initMutex = Mutex()
    private var tessApi: TessBaseAPI? = null
    private var nativeUnavailable: Boolean = false

    override suspend fun recognize(bitmap: Bitmap): OcrResult = withContext(Dispatchers.Default) {
        if (!hasInk(bitmap)) {
            return@withContext OcrResult(text = "", engineName = displayName, confidence = 0f)
        }
        val api = ensureTesseract()
            ?: return@withContext OcrResult(text = "", engineName = displayName, confidence = PARTIAL)
        runCatching {
            synchronized(api) {
                api.setImage(bitmap)
                val text = api.utF8Text.orEmpty().trim()
                val conf = if (text.isEmpty()) 0f else (api.meanConfidence() / PERCENT).coerceIn(MIN_CONF, 1f)
                OcrResult(text = text, engineName = displayName, confidence = conf)
            }
        }.getOrElse {
            OcrResult(text = "", engineName = displayName, confidence = PARTIAL)
        }
    }

    private suspend fun ensureTesseract(): TessBaseAPI? {
        tessApi?.let { return it }
        if (nativeUnavailable) return null
        return initMutex.withLock {
            tessApi?.let { return@withLock it }
            if (nativeUnavailable) return@withLock null
            tessApi =
                withContext(Dispatchers.IO) {
                    try {
                        val tessDir = File(context.filesDir, "tesseract")
                        val tessDataDir = File(tessDir, "tessdata").apply { mkdirs() }
                        val trainedFile = File(tessDataDir, "eng.traineddata")
                        if (!trainedFile.exists() || trainedFile.length() == 0L) {
                            val tmpFile = File(tessDataDir, "eng.traineddata.tmp")
                            context.assets.open("tessdata/eng.traineddata").use { input ->
                                FileOutputStream(tmpFile).use { output -> input.copyTo(output) }
                            }
                            if (!tmpFile.renameTo(trainedFile)) {
                                tmpFile.copyTo(trainedFile, overwrite = true)
                                tmpFile.delete()
                            }
                        }
                        TessBaseAPI().apply {
                            val ok = init(tessDir.absolutePath, "eng")
                            if (!ok) {
                                recycle()
                                return@withContext null
                            }
                            pageSegMode = TessBaseAPI.PageSegMode.PSM_AUTO
                        }
                    } catch (_: IOException) {
                        null
                    } catch (_: IllegalStateException) {
                        null
                    } catch (_: UnsatisfiedLinkError) {
                        nativeUnavailable = true
                        null
                    } catch (_: NoClassDefFoundError) {
                        nativeUnavailable = true
                        null
                    }
                }
            tessApi
        }
    }

    private fun hasInk(bitmap: Bitmap): Boolean = runCatching {
        if (bitmap.isRecycled) return@runCatching false
        val w = minOf(bitmap.width, PROBE)
        val h = minOf(bitmap.height, PROBE)
        if (w <= 0 || h <= 0) return@runCatching false
        val small = Bitmap.createScaledBitmap(bitmap, w, h, true)
        try {
            val px = IntArray(w * h)
            small.getPixels(px, 0, w, 0, 0, w, h)
            val first = px[0]
            px.any { it != first }
        } finally {
            if (small != bitmap) small.recycle()
        }
    }.getOrDefault(false)

    private companion object {
        const val PROBE = 32
        const val PARTIAL = 0.3f
        const val PERCENT = 100f
        const val MIN_CONF = 0.5f
    }
}
