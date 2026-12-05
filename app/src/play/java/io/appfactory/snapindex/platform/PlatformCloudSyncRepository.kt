package io.appfactory.snapindex.platform

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.snapindex.data.BackupEntityMapper
import io.appfactory.snapindex.data.ScreenshotRepository
import io.appfactory.snapindex.data.SettingsStore
import io.appfactory.snapindex.domain.ExportFormat
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.domain.SnapBackupCodec
import io.appfactory.snapindex.domain.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException

/**
 * Play-flavor CloudSyncRepository strictly isolated to SnapIndex's named Firestore database
 * (`BuildConfig.FIRESTORE_DATABASE_ID` = `"snapindex-screenshot-vault"`).
 */
@Suppress("TooManyFunctions")
class PlatformCloudSyncRepository(
    context: Context,
    private val repository: ScreenshotRepository,
    private val settingsStore: SettingsStore,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : CloudSyncRepository {
    private val appContext = context.applicationContext
    private val syncStore = PlayKeyValueStore(appContext, useSyncStore = true)
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    @Volatile
    private var syncEpoch: Long = 0L

    init {
        scope.launch { restoreSyncMetadata() }
    }

    private fun namedFirestore(): FirebaseFirestore {
        val dbId = PlayFirebaseEnv.configuredFirestoreDbId()
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    private suspend fun restoreSyncMetadata() {
        val values = syncStore.readSnapshot()
        val lastMs = (values[SyncKeys.LAST_SYNCED_MS.name] as? Number)?.toLong()
        val count = (values[SyncKeys.SYNCED_COUNT.name] as? Number)?.toInt() ?: 0
        if (lastMs != null && lastMs > 0L) {
            _syncState.value =
                CloudSyncState(
                    status = CloudSyncStatus.SYNCED,
                    lastSyncedAtMs = lastMs,
                    syncedCardCount = count,
                )
        }
    }

    override suspend fun syncNow(uid: String): Result<CloudSyncState> = withContext(Dispatchers.IO) {
        when {
            uid.isBlank() -> Result.failure(IllegalArgumentException("Sign in to sync your index."))
            !PlayFirebaseEnv.isFirebaseAuthReady(appContext) -> {
                _syncState.value = _syncState.value.copy(status = CloudSyncStatus.SYNCING, message = null)
                runLocalPreviewSync()
            }
            else -> {
                _syncState.value = _syncState.value.copy(status = CloudSyncStatus.SYNCING, message = null)
                syncWithNamedFirestore(uid)
            }
        }
    }

    private suspend fun syncWithNamedFirestore(uid: String): Result<CloudSyncState> {
        val startEpoch = syncEpoch
        return try {
            val db = namedFirestore()
            val backupDocRef = db.collection("users").document(uid).collection("backups").document(BACKUP_DOC_ID)
            val prefDocRef = db.collection("users").document(uid).collection("preferences").document(PREFS_DOC_ID)

            val remoteBackup = PlayFirebaseEnv.awaitTask(backupDocRef.get())
            val remotePrefs = PlayFirebaseEnv.awaitTask(prefDocRef.get())

            val restoredCount = mergeRemoteCardsIfPresent(remoteBackup.getString("payloadJson"))
            applyRemotePrefsIfNewer(remotePrefs.data)

            val localCards = repository.allCardsSnapshot().filterNot { it.vaulted }
            val nowMs = System.currentTimeMillis()
            val boundedJson =
                SnapBackupCodec.encodeBounded(
                    cards = localCards.map(BackupEntityMapper::toBackupCard),
                    exportedAtMs = nowMs,
                    maxBytes = MAX_FIRESTORE_PAYLOAD_BYTES,
                    source = "SnapIndex Cloud",
                )
            val backupPayload =
                mapOf(
                    "updatedAtMs" to nowMs,
                    "payloadJson" to boundedJson,
                    "itemCount" to localCards.size.coerceIn(0, MAX_ITEM_COUNT),
                )
            PlayFirebaseEnv.awaitTask(backupDocRef.set(backupPayload))
            PlayFirebaseEnv.awaitTask(prefDocRef.set(buildPreferencesMap(nowMs)))

            if (syncEpoch != startEpoch) {
                return Result.success(_syncState.value)
            }
            saveSyncMetadata(nowMs, localCards.size)
            val msg =
                if (restoredCount > 0) {
                    "Synced ${localCards.size} card(s) ($restoredCount restored)"
                } else {
                    "Synced ${localCards.size} card(s) to cloud"
                }
            val nextState =
                CloudSyncState(
                    status = CloudSyncStatus.SYNCED,
                    lastSyncedAtMs = nowMs,
                    syncedCardCount = localCards.size,
                    message = msg,
                )
            _syncState.value = nextState
            Result.success(nextState)
        } catch (err: CancellationException) {
            throw err
        } catch (err: FirebaseException) {
            failSync(PlayAuthErrorMapper.map(err), err)
        } catch (err: SQLiteException) {
            failSync("Unable to read local index cards for sync.", err)
        } catch (err: SerializationException) {
            failSync("Unable to format index cards for cloud sync.", err)
        } catch (err: SecurityException) {
            failSync("Cloud sync is unavailable on this device right now.", err)
        }
    }

    private fun failSync(message: String, cause: Throwable): Result<CloudSyncState> {
        _syncState.value = _syncState.value.copy(status = CloudSyncStatus.ERROR, message = message)
        return Result.failure(IllegalStateException(message, cause))
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (uid.isBlank() || !PlayFirebaseEnv.isFirebaseAuthReady(appContext)) {
            resetLocalSyncMetadata()
            return@withContext Result.success(Unit)
        }
        try {
            val db = namedFirestore()
            val userRef = db.collection("users").document(uid)
            for (subcollection in listOf("backups", "preferences")) {
                val snapshot = PlayFirebaseEnv.awaitTask(userRef.collection(subcollection).get())
                for (doc in snapshot.documents) {
                    PlayFirebaseEnv.awaitTask(doc.reference.delete())
                }
            }
            resetLocalSyncMetadata()
            Result.success(Unit)
        } catch (err: CancellationException) {
            throw err
        } catch (err: FirebaseException) {
            Result.failure(IllegalStateException(PlayAuthErrorMapper.map(err), err))
        } catch (err: SecurityException) {
            Result.failure(IllegalStateException("Unable to reach cloud storage on this device.", err))
        }
    }

    override suspend fun resetLocalSyncMetadata() {
        syncEpoch++
        syncStore.editValues(
            memoryUpdate = { it.clear() },
            prefsUpdate = { prefs ->
                prefs.remove(SyncKeys.LAST_SYNCED_MS)
                prefs.remove(SyncKeys.SYNCED_COUNT)
            },
        )
        _syncState.value = CloudSyncState(status = CloudSyncStatus.IDLE)
    }

    private suspend fun runLocalPreviewSync(): Result<CloudSyncState> {
        val startEpoch = syncEpoch
        val count = runCatching { repository.allCardsSnapshot().size }.getOrDefault(0)
        val nowMs = System.currentTimeMillis()
        return if (syncEpoch != startEpoch) {
            Result.success(_syncState.value)
        } else {
            saveSyncMetadata(nowMs, count)
            val next =
                CloudSyncState(
                    status = CloudSyncStatus.SYNCED,
                    lastSyncedAtMs = nowMs,
                    syncedCardCount = count,
                    message = "Synced $count local card(s)",
                )
            _syncState.value = next
            Result.success(next)
        }
    }

    private suspend fun mergeRemoteCardsIfPresent(payloadJson: String?): Int {
        val parsed =
            if (payloadJson.isNullOrBlank()) {
                null
            } else {
                runCatching { SnapBackupCodec.decode(payloadJson) }.getOrNull()
            }
        return if (parsed == null) 0 else repository.importBackupCards(parsed.cards)
    }

    private suspend fun applyRemotePrefsIfNewer(data: Map<String, Any>?) {
        if (data == null) return
        val remoteUpdated = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
        val localLastSync = _syncState.value.lastSyncedAtMs ?: 0L
        if (remoteUpdated <= localLastSync) return
        (data["themeMode"] as? String)?.let { settingsStore.setThemeMode(ThemeMode.fromName(it)) }
        (data["paperTint"] as? Boolean)?.let { settingsStore.setPaperTint(it) }
        (data["hapticsEnabled"] as? Boolean)?.let { settingsStore.setHapticsEnabled(it) }
        (data["demoDeckEnabled"] as? Boolean)?.let { settingsStore.setDemoDeckEnabled(it) }
        (data["defaultExportFormat"] as? String)?.let {
            settingsStore.setDefaultExportFormat(ExportFormat.fromName(it))
        }
        (data["purgeRule"] as? String)?.let { settingsStore.setPurgeRule(PurgeRule.fromName(it)) }
    }

    private suspend fun buildPreferencesMap(updatedAtMs: Long): Map<String, Any> = mapOf(
        "themeMode" to settingsStore.themeMode.first().name,
        "paperTint" to settingsStore.paperTint.first(),
        "hapticsEnabled" to settingsStore.hapticsEnabled.first(),
        "demoDeckEnabled" to settingsStore.demoDeckEnabled.first(),
        "defaultExportFormat" to settingsStore.defaultExportFormat.first().name,
        "purgeRule" to settingsStore.purgeRule.first().name,
        "updatedAtMs" to updatedAtMs,
    )

    private suspend fun saveSyncMetadata(lastSyncedMs: Long, count: Int) {
        syncStore.editValues(
            memoryUpdate = { map ->
                map[SyncKeys.LAST_SYNCED_MS.name] = lastSyncedMs
                map[SyncKeys.SYNCED_COUNT.name] = count
            },
            prefsUpdate = { prefs ->
                prefs[SyncKeys.LAST_SYNCED_MS] = lastSyncedMs
                prefs[SyncKeys.SYNCED_COUNT] = count
            },
        )
    }

    private object SyncKeys {
        val LAST_SYNCED_MS = longPreferencesKey("last_synced_ms")
        val SYNCED_COUNT = intPreferencesKey("synced_count")
    }

    private companion object {
        const val BACKUP_DOC_ID = "latest_index"
        const val PREFS_DOC_ID = "user_settings"
        const val MAX_FIRESTORE_PAYLOAD_BYTES = 480_000
        const val MAX_ITEM_COUNT = 100_000
    }
}
