package io.appfactory.snapindex.data

import android.graphics.Bitmap
import android.net.Uri
import io.appfactory.snapindex.domain.VisualConcepts
import io.appfactory.snapindex.platform.OcrEngine
import io.appfactory.snapindex.platform.QrDecoder
import io.appfactory.snapindex.platform.ScreenshotRef
import io.appfactory.snapindex.platform.ScreenshotSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class IndexProgress(
    val running: Boolean = false,
    val done: Int = 0,
    val total: Int = 0,
    val lastIndexedCount: Int = 0,
)

/**
 * Incremental OCR indexer scoped strictly to the Screenshots collection: only unseen screenshot keys are OCR'd,
 * so re-runs after the first pass cost a single cheap ID query.
 */
class ScreenshotIndexer(
    private val repository: ScreenshotRepository,
    private val source: ScreenshotSource,
    private val ocr: OcrEngine,
    private val qr: QrDecoder,
) {
    private val indexMutex = Mutex()
    private val _progress = MutableStateFlow(IndexProgress())
    val progress: StateFlow<IndexProgress> = _progress.asStateFlow()

    val engineName: String get() = ocr.displayName

    suspend fun indexNew(limit: Int = DEFAULT_LIMIT): Int = withContext(Dispatchers.Default) {
        indexMutex.withLock {
            if (!source.hasPermission()) return@withLock 0
            val known = repository.indexedKeys()
            val fresh = source.list(limit).filter { it.key !in known }
            _progress.value = IndexProgress(running = true, total = fresh.size)
            var done = 0
            fresh.forEach { ref ->
                indexRef(ref, persistShared = false)
                done++
                _progress.value = IndexProgress(running = true, done = done, total = fresh.size)
            }
            _progress.value =
                IndexProgress(
                    running = false,
                    done = done,
                    total = fresh.size,
                    lastIndexedCount = done,
                )
            done
        }
    }

    /** Indexes one image (Share Target, Quick Settings Tile). Returns the stored key or null if unreadable. */
    suspend fun indexUri(uri: Uri): String? = withContext(Dispatchers.Default) {
        indexMutex.withLock {
            val ref = source.describe(uri)
            indexRef(ref, persistShared = true)
        }
    }

    suspend fun indexLatest(): String? = withContext(Dispatchers.Default) {
        indexMutex.withLock {
            if (!source.hasPermission()) return@withLock null
            val latest = source.list(1).firstOrNull() ?: return@withLock null
            if (latest.key !in repository.indexedKeys()) {
                indexRef(latest, persistShared = false)
            }
            latest.key
        }
    }

    private suspend fun indexRef(ref: ScreenshotRef, persistShared: Boolean): String? {
        val bitmap = source.load(ref.uri, MAX_DIM) ?: return null
        return try {
            val pixels = sampleGridPixels(bitmap)
            if (pixels == null) {
                null
            } else {
                val resolvedKey =
                    if (persistShared) {
                        "share:${fingerprintPixels(bitmap.width, bitmap.height, pixels)}"
                    } else {
                        ref.key
                    }
                if (persistShared && repository.byKey(resolvedKey) != null) {
                    resolvedKey
                } else {
                    persistIndexedRef(ref, bitmap, pixels, resolvedKey, persistShared)
                }
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun sampleGridPixels(bitmap: Bitmap): IntArray? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        val pixels = IntArray(GRID * GRID)
        val ok =
            runCatching {
                val small = Bitmap.createScaledBitmap(bitmap, GRID, GRID, true)
                try {
                    small.getPixels(pixels, 0, GRID, 0, 0, GRID, GRID)
                } finally {
                    if (small != bitmap) small.recycle()
                }
                true
            }.getOrDefault(false)
        return if (ok) pixels else null
    }

    private suspend fun persistIndexedRef(
        ref: ScreenshotRef,
        bitmap: Bitmap,
        pixels: IntArray,
        resolvedKey: String,
        persistShared: Boolean,
    ): String? {
        val ocrText = runCatching { ocr.recognize(bitmap).text }.getOrDefault("")
        val qrTexts = runCatching { qr.decode(bitmap) }.getOrDefault(emptyList())
        val text = (listOf(ocrText) + qrTexts).filter { it.isNotBlank() }.joinToString("\n")
        val tags = VisualConcepts.fromPixels(pixels) + if (qrTexts.isNotEmpty()) listOf("qr code") else emptyList()
        val storedUri =
            if (persistShared) {
                source.persistSharedCopy(resolvedKey, bitmap) ?: ref.uri
            } else {
                ref.uri
            }
        val safeName = ref.name.ifBlank { "Shared image" }
        val draft = ScreenshotDraft(resolvedKey, storedUri.toString(), safeName, ref.takenAt, text, tags)
        return if (repository.add(repository.buildEntity(draft))) resolvedKey else null
    }

    private fun fingerprintPixels(width: Int, height: Int, pixels: IntArray): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        digest.update("${width}x$height:".toByteArray())
        val buf = java.nio.ByteBuffer.allocate(pixels.size * 4)
        pixels.forEach { buf.putInt(it) }
        digest.update(buf.array())
        return digest.digest().take(12).joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val DEFAULT_LIMIT = 2000
        private const val MAX_DIM = 1280
        private const val GRID = 16
    }
}
