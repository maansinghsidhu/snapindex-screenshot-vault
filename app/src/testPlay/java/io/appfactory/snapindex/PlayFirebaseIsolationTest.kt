package io.appfactory.snapindex

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.appfactory.snapindex.data.InMemorySettingsStore
import io.appfactory.snapindex.data.ScreenshotRepository
import io.appfactory.snapindex.data.SnapIndexDatabase
import io.appfactory.snapindex.domain.DemoDeck
import io.appfactory.snapindex.platform.AccountState
import io.appfactory.snapindex.platform.AuthProvider
import io.appfactory.snapindex.platform.CloudSyncStatus
import io.appfactory.snapindex.platform.DeleteAccountResult
import io.appfactory.snapindex.platform.DistributionInfo
import io.appfactory.snapindex.platform.PlatformAccountAuthRepository
import io.appfactory.snapindex.platform.PlatformCloudSyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlayFirebaseIsolationTest {
    private lateinit var context: Context
    private lateinit var db: SnapIndexDatabase
    private lateinit var repo: ScreenshotRepository
    private lateinit var testScope: CoroutineScope

    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = createInMemorySnapDatabase(context)
        repo = ScreenshotRepository(db.screenshotDao(), db)
        testScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        testScope.cancel()
        db.close()
    }

    @Test
    fun playBuildConfig_enforcesTenantAndNamedDatabaseIsolation() {
        assertFalse(DistributionInfo.IS_FOSS)
        assertEquals("Google Play", DistributionInfo.CHANNEL)
        assertEquals("snapindex-vault-9p9pv", BuildConfig.FIREBASE_TENANT_ID)
        assertEquals("snapindex-screenshot-vault", BuildConfig.FIRESTORE_DATABASE_ID)
    }

    @Test
    fun platformAccountAuth_usesSafePreviewFallbackInRobolectric() = runBlocking {
        val auth = PlatformAccountAuthRepository(context, testScope)
        val caps = auth.capabilities
        assertTrue(caps.isSignInSupported)
        assertTrue(caps.isEmailAuthSupported)
        assertTrue(caps.isCloudSyncSupported)
        assertFalse(caps.isLiveFirebaseConfigured)

        val googleRes = auth.signInWithGoogle(context)
        assertTrue(googleRes.isSuccess)
        val googleUser = googleRes.getOrThrow()
        assertTrue(googleUser.isPreviewSession)
        assertEquals(AuthProvider.LOCAL_PREVIEW, googleUser.provider)
        assertEquals(googleUser, auth.accountState.value)

        auth.signOut()
        assertEquals(AccountState.SignedOut, auth.accountState.value)

        assertTrue(auth.signInWithEmail("invalid-email", "secret12").isFailure)
        val emailRes = auth.signInWithEmail("reader@snapindex.app", "secret12")
        assertTrue(emailRes.isSuccess)
        val emailUser = emailRes.getOrThrow()
        assertEquals("reader@snapindex.app", emailUser.email)
        assertTrue(emailUser.isPreviewSession)

        assertTrue(auth.reauthenticateWithEmail("secret12").isSuccess)
        assertTrue(auth.sendPasswordReset("reader@snapindex.app").isSuccess)

        var deletedUid: String? = null
        val delRes =
            auth.deleteAccount { uid ->
                deletedUid = uid
                Result.success(Unit)
            }
        assertEquals(DeleteAccountResult.Success, delRes)
        assertEquals(emailUser.uid, deletedUid)
        assertEquals(AccountState.SignedOut, auth.accountState.value)
    }

    @Test
    fun platformCloudSync_performsPreviewSyncAndResetsMetadataOnDelete() = runBlocking {
        repo.seedDemoDeck()
        val expectedCount = DemoDeck.shots.size
        val cloudSync = PlatformCloudSyncRepository(context, repo, InMemorySettingsStore(), testScope)

        assertTrue(cloudSync.syncNow("").isFailure)

        val syncRes = cloudSync.syncNow("play-preview-user")
        assertTrue(syncRes.isSuccess)
        val synced = syncRes.getOrThrow()
        assertEquals(CloudSyncStatus.SYNCED, synced.status)
        assertEquals(expectedCount, synced.syncedCardCount)
        assertNotNull(synced.lastSyncedAtMs)
        assertEquals(synced, cloudSync.syncState.value)

        val deleteRes = cloudSync.deleteUserCloudData("play-preview-user")
        assertTrue(deleteRes.isSuccess)
        assertEquals(CloudSyncStatus.IDLE, cloudSync.syncState.value.status)
        assertNull(cloudSync.syncState.value.lastSyncedAtMs)
        assertEquals(0, cloudSync.syncState.value.syncedCardCount)

        assertTrue(cloudSync.syncNow("play-preview-user").isSuccess)
        assertEquals(CloudSyncStatus.SYNCED, cloudSync.syncState.value.status)
        cloudSync.resetLocalSyncMetadata()
        assertEquals(CloudSyncStatus.IDLE, cloudSync.syncState.value.status)
        assertNull(cloudSync.syncState.value.lastSyncedAtMs)
    }
}
