package io.appfactory.snapindex.data

import io.appfactory.snapindex.domain.ScreenshotBucket
import io.appfactory.snapindex.domain.SemanticEmbedder
import io.appfactory.snapindex.domain.SnapBackupCard

object BackupEntityMapper {
    private const val MAX_KEY_LEN = 128
    private const val MAX_NAME_LEN = 160
    private const val MAX_OCR_LEN = 32_000
    private const val MAX_ENTITIES_LEN = 16_000
    private const val MAX_TAGS_LEN = 2_000

    fun toBackupCard(entity: ScreenshotEntity): SnapBackupCard = SnapBackupCard(
        key = entity.key,
        uri = entity.uri,
        name = entity.name,
        takenAt = entity.takenAt,
        indexedAt = entity.indexedAt,
        ocrText = entity.ocrText,
        bucket = entity.bucket,
        entities = entity.entities,
        tags = entity.tags,
        pinned = entity.pinned,
        archived = entity.archived,
        archivedAt = entity.archivedAt,
        vaulted = entity.vaulted,
        isDemo = entity.isDemo,
    )

    fun toEntity(card: SnapBackupCard): ScreenshotEntity {
        val cleanOcr = card.ocrText.take(MAX_OCR_LEN)
        val cleanTags = card.tags.trim().take(MAX_TAGS_LEN)
        val tagList = cleanTags.split(' ').filter { it.isNotBlank() }
        val embedding = SemanticEmbedder.encode(SemanticEmbedder.embed(cleanOcr, tagList))
        return ScreenshotEntity(
            key = card.key.trim().take(MAX_KEY_LEN),
            uri = card.uri?.trim()?.take(512)?.ifBlank { null },
            name = card.name.trim().take(MAX_NAME_LEN).ifBlank { "Indexed Screenshot" },
            takenAt = card.takenAt.coerceAtLeast(0L),
            indexedAt = card.indexedAt.coerceAtLeast(0L),
            ocrText = cleanOcr,
            bucket = ScreenshotBucket.fromName(card.bucket).name,
            entities = card.entities.take(MAX_ENTITIES_LEN),
            tags = cleanTags,
            embedding = embedding,
            pinned = card.pinned && !card.archived && !card.vaulted,
            archived = card.archived,
            archivedAt = card.archivedAt.coerceAtLeast(0L),
            vaulted = card.vaulted,
            isDemo = card.isDemo,
        )
    }
}
