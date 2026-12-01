package io.appfactory.snapindex.data

import io.appfactory.snapindex.domain.PurgeAction
import io.appfactory.snapindex.domain.PurgeCandidate
import io.appfactory.snapindex.domain.PurgePolicy
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.domain.ReceiptData
import io.appfactory.snapindex.domain.ReceiptExtractor
import io.appfactory.snapindex.domain.SemanticEmbedder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

private const val EXACT_BOOST = 1f

/** Pro: on-device semantic visual+text search blended with exact full-text hits. */
suspend fun ScreenshotRepository.searchSemantic(query: String): List<ScreenshotEntity> =
    searchSemanticDetailed(query).map { it.entity }

suspend fun ScreenshotRepository.searchSemanticDetailed(query: String): List<SemanticHit> =
    withContext(Dispatchers.Default) {
        if (query.isBlank()) return@withContext emptyList()
        val q = SemanticEmbedder.embed(query)
        val exact = searchText(query).map { it.key }.toSet()
        dao
            .activeSnapshot()
            .mapNotNull { e ->
                val vec = SemanticEmbedder.decode(e.embedding) ?: return@mapNotNull null
                val score = SemanticEmbedder.cosine(q, vec)
                val boosted = score + if (e.key in exact) EXACT_BOOST else 0f
                if (score >= SemanticEmbedder.MATCH_THRESHOLD || e.key in exact) {
                    val tags = e.tags.split(' ').filter { it.isNotBlank() }
                    val reasons = SemanticEmbedder.explainMatch(query, "${e.name} ${e.ocrText}", tags)
                    SemanticHit(e, boosted, reasons)
                } else {
                    null
                }
            }.sortedByDescending { it.score }
    }

suspend fun ScreenshotRepository.archive(key: String) =
    withContext(Dispatchers.IO) { dao.setArchived(key, true, clock()) }

suspend fun ScreenshotRepository.restore(key: String) = withContext(Dispatchers.IO) { dao.setArchived(key, false, 0) }

suspend fun ScreenshotRepository.delete(key: String) = withContext(Dispatchers.IO) {
    val existing = dao.byKey(key)
    dao.delete(key)
    database?.deleteFts5Key(key)
    pruneOrphanedSharedFiles(listOf(existing?.uri))
}

suspend fun ScreenshotRepository.clearArchived() = withContext(Dispatchers.IO) {
    val candidates = dao.allSnapshot().filter { it.archived && !it.vaulted }.map { it.uri }
    dao.deleteArchived()
    database?.rebuildFts5(dao.allSnapshot())
    pruneOrphanedSharedFiles(candidates)
}

suspend fun ScreenshotRepository.pinExclusive(key: String) = withContext(Dispatchers.IO) {
    dao.clearPins()
    dao.setPinned(key, true)
}

suspend fun ScreenshotRepository.unpin(key: String) = withContext(Dispatchers.IO) { dao.setPinned(key, false) }

suspend fun ScreenshotRepository.pinned(): ScreenshotEntity? = withContext(Dispatchers.IO) { dao.pinnedOrNull() }

suspend fun ScreenshotRepository.setVaulted(key: String, vaulted: Boolean) =
    withContext(Dispatchers.IO) { dao.setVaulted(key, vaulted) }

suspend fun ScreenshotRepository.receipts(): List<ReceiptData> = withContext(Dispatchers.Default) {
    dao
        .activeSnapshot()
        .mapNotNull { ReceiptExtractor.extract(it.key, it.ocrText) }
        .sortedByDescending { it.date }
}

suspend fun ScreenshotRepository.previewPurgeCounts(rule: PurgeRule): Pair<Int, Int> =
    withContext(Dispatchers.Default) {
        if (rule == PurgeRule.OFF) return@withContext 0 to 0
        val candidates = dao.allSnapshot().map { it.toPurgeCandidate() }
        PurgePolicy.countActions(candidates, rule, clock())
    }

suspend fun ScreenshotRepository.runPurge(rule: PurgeRule): PurgeReport = withContext(Dispatchers.Default) {
    val now = clock()
    var archived = 0
    var deleted = 0
    val deletedUris = mutableListOf<String?>()
    dao.allSnapshot().forEach { e ->
        when (PurgePolicy.decide(e.toPurgeCandidate(), rule, now)) {
            PurgeAction.ARCHIVE -> {
                dao.setArchived(e.key, true, now)
                archived++
            }
            PurgeAction.DELETE_INDEX_ENTRY -> {
                dao.delete(e.key)
                deletedUris += e.uri
                withContext(Dispatchers.IO) { database?.deleteFts5Key(e.key) }
                deleted++
            }
            PurgeAction.KEEP -> Unit
        }
    }
    if (deletedUris.isNotEmpty()) {
        withContext(Dispatchers.IO) { pruneOrphanedSharedFiles(deletedUris) }
    }
    PurgeReport(archived, deleted)
}

private suspend fun ScreenshotRepository.pruneOrphanedSharedFiles(candidateUris: Iterable<String?>) {
    val dir = sharedShotsDir ?: return
    val root =
        runCatching { dir.canonicalPath }
            .getOrNull()
            ?.let { if (it.endsWith(File.separator)) it else it + File.separator }
            ?: return
    val referenced = dao.allSnapshot().mapNotNull { it.uri }.toSet()
    candidateUris
        .filterNotNull()
        .distinct()
        .filter { it !in referenced && it.startsWith("file:", ignoreCase = true) }
        .forEach { rawUri ->
            runCatching {
                val file = File(URI(rawUri))
                if (file.canonicalPath.startsWith(root) && file.exists() && file.isFile) {
                    file.delete()
                }
            }
        }
}

private fun ScreenshotEntity.toPurgeCandidate(): PurgeCandidate =
    PurgeCandidate(key, takenAt, ocrText, smartEntities, pinned, vaulted, archived, archivedAt)
