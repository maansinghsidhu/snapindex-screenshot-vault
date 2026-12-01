package io.appfactory.snapindex.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Strictly offline-only cloud sync implementation for the FOSS / F-Droid flavor.
 */
class PlatformCloudSyncRepository : CloudSyncRepository {
    private val _syncState =
        MutableStateFlow(
            CloudSyncState(
                status = CloudSyncStatus.OFFLINE_ONLY,
                message = "100% offline local index",
            ),
        )
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override suspend fun syncNow(uid: String): Result<CloudSyncState> =
        Result.failure(UnsupportedOperationException("Cloud sync is unavailable in the offline FOSS edition."))

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)

    override suspend fun resetLocalSyncMetadata() = Unit
}
