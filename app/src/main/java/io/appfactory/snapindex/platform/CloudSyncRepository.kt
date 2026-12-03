package io.appfactory.snapindex.platform

import androidx.annotation.StringRes
import io.appfactory.snapindex.R
import kotlinx.coroutines.flow.StateFlow

enum class CloudSyncStatus(val label: String) {
    IDLE("Ready"),
    SYNCING("Syncing…"),
    SYNCED("Synced"),
    ERROR("Needs attention"),
    OFFLINE_ONLY("On-device only"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                IDLE -> R.string.sync_status_idle
                SYNCING -> R.string.sync_status_syncing
                SYNCED -> R.string.sync_status_synced
                ERROR -> R.string.sync_status_error
                OFFLINE_ONLY -> R.string.sync_status_offline_only
            }
}

data class CloudSyncState(
    val status: CloudSyncStatus = CloudSyncStatus.IDLE,
    val lastSyncedAtMs: Long? = null,
    val syncedCardCount: Int = 0,
    val message: String? = null,
)

/**
 * Flavor-isolated cloud backup and sync contract.
 * - `foss`: strictly offline-only no-op (zero network requests or Firebase references).
 * - `play`: backs up index cards and preferences to SnapIndex's isolated named Firestore database.
 */
interface CloudSyncRepository {
    val syncState: StateFlow<CloudSyncState>

    suspend fun syncNow(uid: String): Result<CloudSyncState>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>

    suspend fun resetLocalSyncMetadata()
}
