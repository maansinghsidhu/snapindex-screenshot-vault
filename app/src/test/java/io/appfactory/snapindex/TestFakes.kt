package io.appfactory.snapindex

import android.app.Activity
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

class StubAccountAuthRepository(override val isFirebaseConfigured: Boolean = false) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override suspend fun signIn(activity: Activity?): Result<AccountState.SignedIn> {
        val signedIn =
            AccountState.SignedIn(
                uid = "stub-uid",
                displayName = "Test Reader",
                email = "reader@example.org",
                provider = "Local Preview",
                isPreviewSession = true,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }
}
