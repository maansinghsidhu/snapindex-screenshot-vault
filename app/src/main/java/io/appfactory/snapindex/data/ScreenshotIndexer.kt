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
            if (indexRef(ref, persistShared = true)) ref.key else null
        }
    }

    suspend fun indexLatest(): String? = withContext(Dispatchers.Default) {
        indexMutex.withLock {
            if (!source.hasPermission()) return@withLock null
            val latest = source.list(1).firstOrNull() ?: return@withLock null
            if (latest.key !in repository.indexedKeys()) indexRef(latest, persistShared = false)
            latest.key
        }
    }

    private suspend fun indexRef(ref: ScreenshotRef, persistShared: Boolean): Boolean {
        val bitmap = source.load(ref.uri, MAX_DIM) ?: return false
        return try {
            val ocrText = runCatching { ocr.recognize(bitmap).text }.getOrDefault("")
            val qrTexts = runCatching { qr.decode(bitmap) }.getOrDefault(emptyList())
            val text = (listOf(ocrText) + qrTexts).filter { it.isNotBlank() }.joinToString("\n")
            val pixels = IntArray(GRID * GRID)
            val small = Bitmap.createScaledBitmap(bitmap, GRID, GRID, true)
            try {
                small.getPixels(pixels, 0, GRID, 0, 0, GRID, GRID)
            } finally {
                if (small != bitmap) small.recycle()
            }
            val tags = VisualConcepts.fromPixels(pixels) + if (qrTexts.isNotEmpty()) listOf("qr code") else emptyList()
            val storedUri =
                if (persistShared) {
                    source.persistSharedCopy(ref.key, bitmap) ?: ref.uri
                } else {
                    ref.uri
                }
            val draft = ScreenshotDraft(ref.key, storedUri.toString(), ref.name, ref.takenAt, text, tags)
            repository.add(repository.buildEntity(draft))
        } finally {
            bitmap.recycle()
        }
    }

    companion object {
        const val DEFAULT_LIMIT = 2000
        private const val MAX_DIM = 1280
        private const val GRID = 16
    }
}
