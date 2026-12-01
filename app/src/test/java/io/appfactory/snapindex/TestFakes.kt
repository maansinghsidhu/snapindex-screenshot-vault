// Houses test doubles for six platform interfaces in one shared test helper file.
@file:Suppress("TooManyFunctions")

package io.appfactory.snapindex

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import io.appfactory.snapindex.data.SnapIndexDatabase
import io.appfactory.snapindex.platform.AccountAuthRepository
import io.appfactory.snapindex.platform.AccountState
import io.appfactory.snapindex.platform.AppTier
import io.appfactory.snapindex.platform.AuthCapabilities
import io.appfactory.snapindex.platform.AuthProvider
import io.appfactory.snapindex.platform.CloudSyncRepository
import io.appfactory.snapindex.platform.CloudSyncState
import io.appfactory.snapindex.platform.CloudSyncStatus
import io.appfactory.snapindex.platform.DeleteAccountResult
import io.appfactory.snapindex.platform.EntitlementRepository
import io.appfactory.snapindex.platform.EntitlementSource
import io.appfactory.snapindex.platform.OcrEngine
import io.appfactory.snapindex.platform.OcrResult
import io.appfactory.snapindex.platform.QrDecoder
import io.appfactory.snapindex.platform.ScreenshotRef
import io.appfactory.snapindex.platform.ScreenshotSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

fun createInMemorySnapDatabase(context: Context): SnapIndexDatabase = Room
    .inMemoryDatabaseBuilder(context, SnapIndexDatabase::class.java)
    .allowMainThreadQueries()
    .setQueryExecutor { it.run() }
    .setTransactionExecutor { it.run() }
    .addCallback(
        object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                runCatching { SnapIndexDatabase.ensureFts5Table(db) }
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                runCatching { SnapIndexDatabase.ensureFts5Table(db) }
            }
        },
    ).build()

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

class FakeEntitlementRepository : EntitlementRepository {
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)
    var failRestore: Boolean = false

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val isBillingLive: Boolean = false

    override suspend fun setPreviewTier(tier: AppTier) {
        _tier.value = tier
        _source.value =
            if (tier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }

    override suspend fun refreshEntitlements() = Unit

    override suspend fun restorePurchases(): Result<AppTier> = if (failRestore) {
        Result.failure(IllegalStateException("Restore failed"))
    } else {
        Result.success(_tier.value)
    }
}

class FakeScreenshotSource(
    var permissionGranted: Boolean = false,
    val refs: MutableList<ScreenshotRef> = mutableListOf(),
    val bitmaps: MutableMap<Uri, Bitmap> = mutableMapOf(),
    val described: MutableMap<Uri, ScreenshotRef> = mutableMapOf(),
) : ScreenshotSource {
    override fun hasPermission(): Boolean = permissionGranted

    override suspend fun list(limit: Int): List<ScreenshotRef> = refs.take(limit)

    override suspend fun load(uri: Uri, maxDim: Int): Bitmap? =
        bitmaps[uri]?.let { bmp -> if (bmp.isRecycled) null else bmp.copy(Bitmap.Config.ARGB_8888, false) }

    override suspend fun describe(uri: Uri): ScreenshotRef =
        described[uri] ?: ScreenshotRef("share:${uri.lastPathSegment ?: "img"}", uri, "shared.png", 1_000L)
}

class StubOcrEngine(
    override val displayName: String = "Test Stub OCR",
    private val onRecognize: (Bitmap) -> String = { "" },
) : OcrEngine {
    var callCount: Int = 0
        private set

    override suspend fun recognize(bitmap: Bitmap): OcrResult {
        callCount++
        return OcrResult(onRecognize(bitmap), displayName, 0.95f)
    }
}

class StubQrDecoder(private val onDecode: (Bitmap) -> List<String> = { emptyList() }) : QrDecoder {
    override suspend fun decode(bitmap: Bitmap): List<String> = onDecode(bitmap)
}

class StubAccountAuthRepository(
    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = true,
            isEmailAuthSupported = true,
            isCloudSyncSupported = true,
            isLiveFirebaseConfigured = false,
            providerLabel = "Test Cloud Account",
        ),
) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    var requireRecentLoginForDelete: Boolean = false
    var failGoogleSignIn: String? = null
    var failEmailSignIn: String? = null
    var failCreateAccount: String? = null
    var failPasswordReset: String? = null
    var failReauth: String? = null
    var failAuthDelete: String? = null
    var beforeAuthDeleteCallCount: Int = 0
    var reauthGoogleCount: Int = 0
    var reauthEmailCount: Int = 0
    val passwordResetEmails = mutableListOf<String>()

    fun seedSignedIn(
        uid: String = "stub-uid",
        displayName: String = "Test Reader",
        email: String = "reader@example.org",
        provider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    ) {
        _accountState.value =
            AccountState.SignedIn(
                uid = uid,
                displayName = displayName,
                email = email,
                provider = provider,
                isPreviewSession = true,
            )
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> {
        val err = failGoogleSignIn
        return if (err != null) {
            Result.failure(IllegalStateException(err))
        } else {
            val signedIn =
                AccountState.SignedIn(
                    uid = "stub-google-uid",
                    displayName = "Google Test Reader",
                    email = "google.reader@example.org",
                    provider = AuthProvider.GOOGLE_FIREBASE,
                    isPreviewSession = true,
                )
            _accountState.value = signedIn
            Result.success(signedIn)
        }
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val err = failEmailSignIn
        return if (err != null) {
            Result.failure(IllegalStateException(err))
        } else {
            val cleanEmail = email.trim()
            val signedIn =
                AccountState.SignedIn(
                    uid = "stub-email-uid",
                    displayName = cleanEmail.substringBefore("@").ifBlank { "Reader" },
                    email = cleanEmail,
                    provider = AuthProvider.EMAIL_FIREBASE,
                    isPreviewSession = true,
                )
            _accountState.value = signedIn
            Result.success(signedIn)
        }
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val err = failCreateAccount
        return if (err != null) {
            Result.failure(IllegalStateException(err))
        } else {
            val cleanEmail = email.trim()
            val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }
            val signedIn =
                AccountState.SignedIn(
                    uid = "stub-created-uid",
                    displayName = cleanName,
                    email = cleanEmail,
                    provider = AuthProvider.EMAIL_FIREBASE,
                    isPreviewSession = true,
                )
            _accountState.value = signedIn
            Result.success(signedIn)
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val err = failPasswordReset
        return if (err != null) {
            Result.failure(IllegalStateException(err))
        } else {
            passwordResetEmails += email.trim()
            Result.success(Unit)
        }
    }

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> {
        reauthGoogleCount++
        val err = failReauth
        return if (err != null) {
            Result.failure(IllegalStateException(err))
        } else {
            requireRecentLoginForDelete = false
            Result.success(Unit)
        }
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        reauthEmailCount++
        val err = failReauth
        return if (err != null) {
            Result.failure(IllegalStateException(err))
        } else {
            requireRecentLoginForDelete = false
            Result.success(Unit)
        }
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
        return when {
            current == null -> DeleteAccountResult.Failure("No signed-in account.")
            requireRecentLoginForDelete ->
                DeleteAccountResult.RequiresRecentLogin(
                    provider = current.provider,
                    email = current.email,
                    message = "Please verify your sign-in before deleting your account.",
                )
            else -> {
                beforeAuthDeleteCallCount++
                val cleanup = beforeAuthDelete(current.uid)
                val authErr = failAuthDelete
                when {
                    cleanup.isFailure ->
                        DeleteAccountResult.Failure(cleanup.exceptionOrNull()?.message ?: "Cloud cleanup failed.")
                    authErr != null -> DeleteAccountResult.Failure(authErr)
                    else -> {
                        _accountState.value = AccountState.SignedOut
                        DeleteAccountResult.Success
                    }
                }
            }
        }
    }
}

class FakeCloudSyncRepository : CloudSyncRepository {
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    val syncCalls = mutableListOf<String>()
    val deletedUids = mutableListOf<String>()
    var resetCount: Int = 0
    var failSync: String? = null
    var failDelete: String? = null
    var cardCountToReport: Int = 4

    override suspend fun syncNow(uid: String): Result<CloudSyncState> {
        syncCalls += uid
        val err = failSync
        return if (err != null) {
            _syncState.value = _syncState.value.copy(status = CloudSyncStatus.ERROR, message = err)
            Result.failure(IllegalStateException(err))
        } else {
            val next =
                CloudSyncState(
                    status = CloudSyncStatus.SYNCED,
                    lastSyncedAtMs = System.currentTimeMillis(),
                    syncedCardCount = cardCountToReport,
                    message = "Synced $cardCountToReport card(s) to cloud",
                )
            _syncState.value = next
            Result.success(next)
        }
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        deletedUids += uid
        val err = failDelete
        return if (err != null) {
            Result.failure(IllegalStateException(err))
        } else {
            resetLocalSyncMetadata()
            Result.success(Unit)
        }
    }

    override suspend fun resetLocalSyncMetadata() {
        resetCount++
        _syncState.value = CloudSyncState(status = CloudSyncStatus.IDLE)
    }
}
