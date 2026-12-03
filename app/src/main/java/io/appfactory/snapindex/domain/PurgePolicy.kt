package io.appfactory.snapindex.domain

import androidx.annotation.StringRes
import io.appfactory.snapindex.R
import java.util.concurrent.TimeUnit

/** Auto-Expire Smart Purge rules: transient 2FA / tracking / parking screenshots expire after 7 or 30 days. */
enum class PurgeRule(val label: String, val days: Int) {
    OFF("Off", 0),
    DAYS_7("7 days", 7),
    DAYS_30("30 days", 30),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                OFF -> R.string.purge_off
                DAYS_7 -> R.string.purge_7_days
                DAYS_30 -> R.string.purge_30_days
            }

    companion object {
        fun fromName(name: String?): PurgeRule = entries.firstOrNull { it.name == name } ?: OFF
    }
}

enum class PurgeAction { ARCHIVE, DELETE_INDEX_ENTRY, KEEP }

data class PurgeCandidate(
    val key: String,
    val takenAt: Long,
    val text: String,
    val entities: List<SmartEntity>,
    val pinned: Boolean,
    val vaulted: Boolean,
    val archived: Boolean,
    val archivedAt: Long,
)

object PurgePolicy {
    private val transientWords =
        listOf("parking", "valet", "expires in", "one-time", "do not share", "verification code")

    fun isTransient(text: String, entities: List<SmartEntity>): Boolean {
        val lower = text.lowercase()
        return entities.any { it.type == EntityType.OTP || it.type == EntityType.TRACKING } ||
            transientWords.any { lower.contains(it) }
    }

    /**
     * Transient items older than the rule are archived; items already archived for longer than the rule
     * lose their *index entry* (the original image file is never deleted).
     */
    fun decide(candidate: PurgeCandidate, rule: PurgeRule, now: Long): PurgeAction {
        val eligible =
            rule != PurgeRule.OFF &&
                !candidate.pinned &&
                !candidate.vaulted &&
                isTransient(candidate.text, candidate.entities)
        if (!eligible) return PurgeAction.KEEP
        val windowMs = TimeUnit.DAYS.toMillis(rule.days.toLong())
        return when {
            candidate.archived && candidate.archivedAt > 0 && now - candidate.archivedAt >= windowMs ->
                PurgeAction.DELETE_INDEX_ENTRY
            !candidate.archived && now - candidate.takenAt >= windowMs -> PurgeAction.ARCHIVE
            else -> PurgeAction.KEEP
        }
    }

    fun countActions(candidates: List<PurgeCandidate>, rule: PurgeRule, now: Long): Pair<Int, Int> {
        var toArchive = 0
        var toDelete = 0
        candidates.forEach { c ->
            when (decide(c, rule, now)) {
                PurgeAction.ARCHIVE -> toArchive++
                PurgeAction.DELETE_INDEX_ENTRY -> toDelete++
                PurgeAction.KEEP -> Unit
            }
        }
        return toArchive to toDelete
    }
}
