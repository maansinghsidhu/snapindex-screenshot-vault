package io.appfactory.snapindex.platform

import android.graphics.Bitmap
import android.net.Uri

data class OcrResult(val text: String, val engineName: String, val confidence: Float)

/** Flavor-specific on-device OCR (`foss`: open-source local engine, `play`: bundled ML Kit Text Recognition v2). */
interface OcrEngine {
    val displayName: String

    suspend fun recognize(bitmap: Bitmap): OcrResult
}

/** Flavor-specific QR / barcode decoding (`foss`: ZXing core, `play`: bundled ML Kit Barcode Scanning). */
interface QrDecoder {
    suspend fun decode(bitmap: Bitmap): List<String>
}

data class ScreenshotRef(val key: String, val uri: Uri, val name: String, val takenAt: Long)

/** Reads strictly the device Screenshots collection (never the camera roll). */
interface ScreenshotSource {
    fun hasPermission(): Boolean

    suspend fun list(limit: Int): List<ScreenshotRef>

    suspend fun load(uri: Uri, maxDim: Int): Bitmap?

    /** Display name and timestamp for a shared image uri. */
    suspend fun describe(uri: Uri): ScreenshotRef

    /** Copies a transient shared bitmap into internal app storage so thumbnails survive URI grant expiry. */
    suspend fun persistSharedCopy(key: String, bitmap: Bitmap): Uri? = null
}
