package io.appfactory.snapindex.data

import android.database.sqlite.SQLiteException
import io.appfactory.snapindex.domain.BucketClassifier
import io.appfactory.snapindex.domain.DemoDeck
import io.appfactory.snapindex.domain.EntityExtractor
import io.appfactory.snapindex.domain.SemanticEmbedder
import io.appfactory.snapindex.domain.SmartEntity
import io.appfactory.snapindex.domain.SnapBackupCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

data class ScreenshotDraft(
    val key: String,
    val uri: String?,
    val name: String,
    val takenAt: Long,
    val text: String,
    val visualTags: List<String>,
    val isDemo: Boolean = false,
)

data class SemanticHit(val entity: ScreenshotEntity, val score: Float, val reasons: List<String>)

data class PurgeReport(val archived: Int, val deletedEntries: Int)

@Suppress("TooManyFunctions")
class ScreenshotRepository(
    internal val dao: ScreenshotDao,
    internal val database: SnapIndexDatabase? = null,
    internal val sharedShotsDir: File? = null,
    internal val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeActive(): Flow<List<ScreenshotEntity>> = dao.observeActive()

    fun observeArchived(): Flow<List<ScreenshotEntity>> = dao.observeArchived()

    fun observeVaulted(): Flow<List<ScreenshotEntity>> = dao.observeVaulted()

    /** Builds the full index record (entities, bucket, embedding) from raw OCR text. */
    fun buildEntity(draft: ScreenshotDraft): ScreenshotEntity {
        val entities = EntityExtractor.extract(draft.text)
        return ScreenshotEntity(
            key = draft.key,
            uri = draft.uri,
            name = draft.name,
            takenAt = draft.takenAt,
            indexedAt = clock(),
            ocrText = draft.text,
            bucket = BucketClassifier.classify(draft.text, entities).name,
            entities = SmartEntity.encode(entities),
            tags = draft.visualTags.joinToString(" "),
            embedding = SemanticEmbedder.encode(SemanticEmbedder.embed(draft.text, draft.visualTags)),
            isDemo = draft.isDemo,
        )
    }

    suspend fun add(entity: ScreenshotEntity): Boolean = withContext(Dispatchers.IO) {
        val inserted = dao.insert(entity) != -1L
        if (inserted) {
            database?.upsertFts5(entity)
        }
        inserted
    }

    suspend fun indexedKeys(): Set<String> = withContext(Dispatchers.IO) { dao.allKeys().toSet() }

    suspend fun allCardsSnapshot(): List<ScreenshotEntity> = withContext(Dispatchers.IO) { dao.allSnapshot() }

    suspend fun importBackupCards(cards: List<SnapBackupCard>): Int =
        withContext(Dispatchers.IO) {
            var imported = 0
            cards.forEach { card ->
                if (card.key.isNotBlank()) {
                    val entity = BackupEntityMapper.toEntity(card)
                    if (dao.insert(entity) != -1L) {
                        imported++
                    }
                }
            }
            if (imported > 0) {
                database?.rebuildFts5(dao.allSnapshot())
            }
            imported
        }

    suspend fun byKey(key: String): ScreenshotEntity? = withContext(Dispatchers.IO) { dao.byKey(key) }

    suspend fun seedDemoDeck(): Int = withContext(Dispatchers.Default) {
        val now = clock()
        var inserted = 0
        DemoDeck.shots.forEach { shot ->
            val entity =
                buildEntity(
                    ScreenshotDraft(
                        key = shot.key,
                        uri = null,
                        name = shot.name,
                        takenAt = DemoDeck.takenAt(shot, now),
                        text = shot.text,
                        visualTags = shot.visualTags,
                        isDemo = true,
                    ),
                )
            if (add(entity)) inserted++
        }
        inserted
    }

    suspend fun removeDemoDeck() = withContext(Dispatchers.IO) {
        dao.deleteDemo()
        database?.rebuildFts5(dao.allSnapshot())
    }

    /** Exact full-text search: uses SQLite FTS5 BM25 when supported and falls back to Room FTS4. */
    suspend fun searchText(query: String): List<ScreenshotEntity> = withContext(Dispatchers.IO) {
        val match = toFtsMatch(query) ?: return@withContext emptyList()
        val fts5Hits = database?.queryFts5(match)
        if (fts5Hits != null) {
            fts5Hits
        } else {
            try {
                dao.search(match)
            } catch (_: SQLiteException) {
                emptyList()
            }
        }
    }

    companion object {
        private const val MAX_FTS_TERMS = 16

        fun toFtsMatch(query: String): String? {
            val terms =
                query
                    .lowercase()
                    .split(Regex("""[^\p{L}\p{N}]+"""))
                    .filter { it.isNotBlank() }
                    .take(MAX_FTS_TERMS)
            if (terms.isEmpty()) return null
            return terms.joinToString(" ") { "$it*" }
        }
    }
}
