package io.appfactory.snapindex.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets

@Serializable
data class SnapBackupCard(
    val key: String,
    val uri: String? = null,
    val name: String,
    val takenAt: Long,
    val indexedAt: Long,
    val ocrText: String,
    val bucket: String,
    val entities: String = "",
    val tags: String = "",
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val archivedAt: Long = 0L,
    val vaulted: Boolean = false,
    val isDemo: Boolean = false,
)

@Serializable
data class SnapBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtMs: Long,
    val source: String = "SnapIndex",
    val cards: List<SnapBackupCard> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

/** Pure-Kotlin JSON backup encoder/decoder shared by local backup export/restore and cloud sync. */
object SnapBackupCodec {
    private const val MAX_CARDS_IN_BACKUP = 1_500
    private const val MAX_FIRESTORE_BYTES = 480_000
    private const val MAX_JSON_INPUT_CHARS = 2_000_000
    private const val MAX_CLOUD_CARD_OCR_CHARS = 8_000

    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            isLenient = false
        }

    fun encode(cards: List<SnapBackupCard>, exportedAtMs: Long, source: String = "SnapIndex"): String {
        val bounded = prioritizeCards(cards).take(MAX_CARDS_IN_BACKUP)
        return json.encodeToString(
            SnapBackupPayload(
                schemaVersion = SnapBackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtMs = exportedAtMs.coerceAtLeast(0L),
                source = source.take(64),
                cards = bounded,
            ),
        )
    }

    fun encodeBounded(
        cards: List<SnapBackupCard>,
        exportedAtMs: Long,
        maxBytes: Int = MAX_FIRESTORE_BYTES,
        source: String = "SnapIndex Cloud",
    ): String {
        val sanitized =
            prioritizeCards(cards)
                .take(MAX_CARDS_IN_BACKUP)
                .map { card ->
                    if (card.ocrText.length > MAX_CLOUD_CARD_OCR_CHARS) {
                        card.copy(ocrText = card.ocrText.take(MAX_CLOUD_CARD_OCR_CHARS))
                    } else {
                        card
                    }
                }
        var count = sanitized.size
        while (count >= 0) {
            val candidate = encode(sanitized.take(count), exportedAtMs, source)
            if (candidate.toByteArray(StandardCharsets.UTF_8).size <= maxBytes || count == 0) {
                return candidate
            }
            count = (count * 3) / 4
        }
        return encode(emptyList(), exportedAtMs, source)
    }

    fun decode(rawJson: String): SnapBackupPayload {
        require(rawJson.isNotBlank()) { "Backup file is empty." }
        require(rawJson.length <= MAX_JSON_INPUT_CHARS) { "Backup file exceeds maximum supported size." }
        val payload = json.decodeFromString<SnapBackupPayload>(rawJson)
        require(payload.schemaVersion in 1..SnapBackupPayload.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version: ${payload.schemaVersion}"
        }
        val cleanCards =
            payload.cards
                .asSequence()
                .filter { it.key.isNotBlank() && it.name.isNotBlank() }
                .take(MAX_CARDS_IN_BACKUP)
                .toList()
        return payload.copy(cards = cleanCards)
    }

    private fun prioritizeCards(cards: List<SnapBackupCard>): List<SnapBackupCard> = cards.sortedWith(
        compareBy<SnapBackupCard> { it.isDemo }
            .thenByDescending { it.pinned }
            .thenByDescending { it.takenAt },
    )
}
