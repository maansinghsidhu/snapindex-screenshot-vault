package io.appfactory.snapindex

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import io.appfactory.snapindex.data.InMemorySettingsStore
import io.appfactory.snapindex.data.ScreenshotDraft
import io.appfactory.snapindex.data.ScreenshotIndexer
import io.appfactory.snapindex.data.ScreenshotRepository
import io.appfactory.snapindex.data.SnapIndexDatabase
import io.appfactory.snapindex.data.archive
import io.appfactory.snapindex.data.clearArchived
import io.appfactory.snapindex.data.delete
import io.appfactory.snapindex.data.pinExclusive
import io.appfactory.snapindex.data.pinned
import io.appfactory.snapindex.data.receipts
import io.appfactory.snapindex.data.restore
import io.appfactory.snapindex.data.runPurge
import io.appfactory.snapindex.data.searchSemanticDetailed
import io.appfactory.snapindex.data.setVaulted
import io.appfactory.snapindex.domain.DemoDeck
import io.appfactory.snapindex.domain.EntityType
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.domain.ScreenshotBucket
import io.appfactory.snapindex.domain.SmartEntity
import io.appfactory.snapindex.platform.AppTier
import io.appfactory.snapindex.platform.EntitlementSource
import io.appfactory.snapindex.platform.FakeVaultLock
import io.appfactory.snapindex.platform.LocalPreviewEntitlementRepository
import io.appfactory.snapindex.platform.NoOpPurgeScheduler
import io.appfactory.snapindex.platform.RecordingEntityActionHandler
import io.appfactory.snapindex.platform.ScreenshotRef
import io.appfactory.snapindex.ui.screens.SnapIndexViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
class ScreenshotRepositoryTest {
    private lateinit var db: SnapIndexDatabase
    private lateinit var repo: ScreenshotRepository
    private var nowMs: Long = TimeUnit.DAYS.toMillis(100)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = createInMemorySnapDatabase(context)
        repo = ScreenshotRepository(db.screenshotDao(), db) { nowMs }
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seedDemoDeck_andSearchText_supportsPrefixAndMultiTerm() = runBlocking {
        assertEquals(DemoDeck.shots.size, repo.seedDemoDeck())
        assertEquals(0, repo.seedDemoDeck())

        val prefixHits = repo.searchText("nigi")
        assertEquals(listOf("demo:sushi"), prefixHits.map { it.key })

        val multiHits = repo.searchText("sakura salmon")
        assertEquals(listOf("demo:sushi"), multiHits.map { it.key })

        val otpHits = repo.searchText("4829")
        assertEquals(listOf("demo:otp"), otpHits.map { it.key })
    }

    @Test
    fun semanticSearch_pinArchiveRestoreAndClearArchived() = runBlocking {
        repo.seedDemoDeck()

        val semanticHits = repo.searchSemanticDetailed("blue sneakers")
        assertEquals("demo:sneakers", semanticHits.first().entity.key)
        assertTrue(semanticHits.first().reasons.contains("Footwear"))
        assertTrue(semanticHits.first().reasons.contains("Blue hue"))

        repo.pinExclusive("demo:sushi")
        assertEquals("demo:sushi", repo.pinned()?.key)
        repo.pinExclusive("demo:wifi")
        assertEquals("demo:wifi", repo.pinned()?.key)

        repo.archive("demo:wifi")
        assertNull(repo.pinned())
        assertFalse(repo.observeActive().first().any { it.key == "demo:wifi" })
        assertTrue(repo.observeArchived().first().any { it.key == "demo:wifi" })

        repo.restore("demo:wifi")
        assertTrue(repo.observeActive().first().any { it.key == "demo:wifi" })

        repo.archive("demo:meme")
        repo.clearArchived()
        assertTrue(repo.observeArchived().first().isEmpty())
        assertNull(repo.byKey("demo:meme"))
    }

    @Test
    fun setVaulted_hidesFromDeckSearchAndReceipts_andRunPurgeArchivesThenDeletes() = runBlocking {
        repo.seedDemoDeck()

        repo.setVaulted("demo:sneakers", true)
        assertFalse(repo.observeActive().first().any { it.key == "demo:sneakers" })
        assertTrue(repo.searchText("Pegasus").none { it.key == "demo:sneakers" })
        assertTrue(repo.searchSemanticDetailed("blue sneakers").none { it.entity.key == "demo:sneakers" })
        assertTrue(repo.receipts().none { it.sourceKey == "demo:sneakers" })
        assertEquals(listOf("demo:sneakers"), repo.observeVaulted().first().map { it.key })

        val firstReport = repo.runPurge(PurgeRule.DAYS_7)
        assertEquals(3, firstReport.archived)
        assertEquals(0, firstReport.deletedEntries)

        nowMs += TimeUnit.DAYS.toMillis(8)
        val secondReport = repo.runPurge(PurgeRule.DAYS_7)
        assertEquals(0, secondReport.archived)
        assertEquals(3, secondReport.deletedEntries)
        assertNull(repo.byKey("demo:otp"))
    }

    @Test
    fun deleteAndClearArchived_cleanUpOrphanedSharedShotFiles() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sharedDir = java.io.File(context.cacheDir, "shared_shots_test_${System.nanoTime()}").apply { mkdirs() }
        val localRepo = ScreenshotRepository(db.screenshotDao(), db, sharedDir) { nowMs }
        try {
            val fileDelete = java.io.File(sharedDir, "share_one.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val fileArchive = java.io.File(sharedDir, "share_two.jpg").apply { writeBytes(byteArrayOf(4, 5, 6)) }
            val uriDelete = android.net.Uri.fromFile(fileDelete).toString()
            val uriArchive = android.net.Uri.fromFile(fileArchive).toString()
            val entityDelete =
                localRepo.buildEntity(
                    ScreenshotDraft("share:one", uriDelete, "One", nowMs, "receipt 1", emptyList()),
                )
            val entityArchive =
                localRepo.buildEntity(
                    ScreenshotDraft("share:two", uriArchive, "Two", nowMs, "receipt 2", emptyList()),
                )
            assertTrue(localRepo.add(entityDelete))
            assertTrue(localRepo.add(entityArchive))

            localRepo.delete("share:one")
            assertFalse(fileDelete.exists())
            assertTrue(fileArchive.exists())

            localRepo.archive("share:two")
            localRepo.clearArchived()
            assertFalse(fileArchive.exists())
        } finally {
            sharedDir.deleteRecursively()
        }
    }

    @Test
    @Config(sdk = [28, 29])
    fun biometricVaultLock_doesNotThrowOnApi28And29() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val lock = io.appfactory.snapindex.platform.BiometricVaultLock(context)
        lock.isAvailable()
        var callbackInvoked = false
        lock.authenticate { callbackInvoked = true }
        assertTrue(callbackInvoked)
    }
}

@RunWith(RobolectricTestRunner::class)
class IndexerAndEntitlementTest {
    private lateinit var context: Context
    private lateinit var db: SnapIndexDatabase
    private lateinit var repo: ScreenshotRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = createInMemorySnapDatabase(context)
        repo = ScreenshotRepository(db.screenshotDao(), db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun screenshotIndexer_skipsKnownKeys_indexesQr_andHandlesUriAndLatest() = runBlocking {
        val knownUri = Uri.parse("content://shots/1")
        val newUri = Uri.parse("content://shots/2")
        val sharedUri = Uri.parse("content://shots/shared")
        val latestUri = Uri.parse("content://shots/3")
        val missingUri = Uri.parse("content://shots/missing")

        repo.add(
            repo.buildEntity(
                ScreenshotDraft("ms:1", knownUri.toString(), "old.png", 100L, "Already indexed", emptyList()),
            ),
        )

        val source = FakeScreenshotSource(permissionGranted = true)
        val bmp = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        source.refs += ScreenshotRef("ms:2", newUri, "cafe.png", 200L)
        source.refs += ScreenshotRef("ms:1", knownUri, "old.png", 100L)
        source.bitmaps[newUri] = bmp
        source.bitmaps[sharedUri] = bmp
        source.bitmaps[latestUri] = bmp
        source.described[sharedUri] = ScreenshotRef("share:custom", sharedUri, "shared.png", 300L)

        val ocr = StubOcrEngine { "Cafe receipt Total $12.00" }
        val qr = StubQrDecoder { listOf("WIFI:T:WPA;S:TestNet;P:pass123;;") }
        val indexer = ScreenshotIndexer(repo, source, ocr, qr)

        val indexedCount = indexer.indexNew()
        assertEquals(1, indexedCount)
        assertEquals(1, ocr.callCount)
        val stored = repo.byKey("ms:2")
        assertNotNull(stored)
        assertTrue(stored!!.ocrText.contains("WIFI:T:WPA;S:TestNet;P:pass123;;"))
        assertTrue(stored.tags.contains("qr code"))
        assertEquals(1, indexer.progress.value.lastIndexedCount)

        assertEquals("share:custom", indexer.indexUri(sharedUri))
        assertNull(indexer.indexUri(missingUri))

        assertEquals("ms:2", indexer.indexLatest())
        assertEquals(2, ocr.callCount)

        source.refs.add(0, ScreenshotRef("ms:3", latestUri, "newest.png", 400L))
        assertEquals("ms:3", indexer.indexLatest())
        assertEquals(3, ocr.callCount)
    }

    @Test
    fun localPreviewEntitlementRepository_defaultsFreeAndTogglesRuntime() = runBlocking {
        @OptIn(ExperimentalCoroutinesApi::class)
        val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val entitlements = LocalPreviewEntitlementRepository(context, repoScope)
            assertFalse(entitlements.isBillingLive)
            assertEquals(AppTier.FREE, entitlements.tier.value)
            assertEquals(EntitlementSource.DEFAULT_FREE, entitlements.source.value)

            entitlements.tier.test {
                assertEquals(AppTier.FREE, awaitItem())
                entitlements.setPreviewTier(AppTier.PRO)
                assertEquals(AppTier.PRO, awaitItem())
                assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, entitlements.source.value)

                entitlements.setPreviewTier(AppTier.FREE)
                assertEquals(AppTier.FREE, awaitItem())
                assertEquals(EntitlementSource.DEFAULT_FREE, entitlements.source.value)
            }
        } finally {
            repoScope.cancel()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
class SnapIndexViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var db: SnapIndexDatabase
    private lateinit var actions: RecordingEntityActionHandler
    private lateinit var purgeScheduler: NoOpPurgeScheduler
    private lateinit var vaultLock: FakeVaultLock
    private lateinit var viewModel: SnapIndexViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = createInMemorySnapDatabase(context)
        val repo = ScreenshotRepository(db.screenshotDao(), db)
        val source = FakeScreenshotSource()
        val indexer = ScreenshotIndexer(repo, source, StubOcrEngine(), StubQrDecoder())
        actions = RecordingEntityActionHandler()
        purgeScheduler = NoOpPurgeScheduler()
        vaultLock = FakeVaultLock()
        val container =
            AppContainer(
                data = AppDataDeps(repo, indexer, source, InMemorySettingsStore()),
                platform =
                AppPlatformDeps(
                    entitlements = FakeEntitlementRepository(),
                    auth = StubAccountAuthRepository(),
                    actions = actions,
                    vaultLock = vaultLock,
                    purgeScheduler = purgeScheduler,
                ),
            )
        viewModel = SnapIndexViewModel(container)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun stateFlows_seedDemoDeckAndFilterQueryAndBucket() = runTest {
        val seeded =
            viewModel.state.first {
                it.allActive.size == DemoDeck.shots.size && it.cards.size == DemoDeck.shots.size
            }
        assertEquals(DemoDeck.shots.size, seeded.cards.size)

        viewModel.setQuery("nigiri")
        val queryState = viewModel.state.first { it.cards.map { c -> c.key } == listOf("demo:sushi") }
        assertEquals("nigiri", queryState.query)

        viewModel.setQuery("")
        viewModel.selectBucket(ScreenshotBucket.CHATS)
        val bucketState = viewModel.state.first { it.cards.map { c -> c.key } == listOf("demo:chat") }
        assertEquals(ScreenshotBucket.CHATS, bucketState.bucket)
    }

    @Test
    fun entityActions_andProFlows_emitExpectedStateWithTurbine() = runTest {
        viewModel.state.first { it.allActive.size == DemoDeck.shots.size }

        viewModel.onEntity(SmartEntity(EntityType.OTP, "482913"))
        assertEquals(1, actions.performed.size)
        assertNull(viewModel.state.value.message)

        viewModel.onEntity(SmartEntity(EntityType.URL, "https://example.org"))
        assertNotNull(viewModel.state.value.message)
        viewModel.consumeMessage()

        viewModel.toggleSemantic()
        assertTrue(viewModel.state.value.showProSheet)
        viewModel.consumeMessage()

        viewModel.state.test {
            awaitItem()
            viewModel.setTier(AppTier.PRO)
            val proState = expectMostRecentItem()
            assertTrue(proState.isPro || viewModel.state.first { it.isPro }.isPro)
        }

        viewModel.toggleSemantic()
        viewModel.setQuery("blue sneakers")
        val semState =
            viewModel.state.first { it.cards.isNotEmpty() && it.matchReasons.containsKey("demo:sneakers") }
        assertEquals("demo:sneakers", semState.cards.first().key)

        viewModel.export(markdown = false)
        val csvState = viewModel.state.first { it.export?.format == "CSV" }
        assertTrue(csvState.export!!.text.contains("Sakura Nigiri House"))

        viewModel.setPurgeRule(PurgeRule.DAYS_7)
        viewModel.state.first { it.purgeRule == PurgeRule.DAYS_7 && it.purgePreviewCounts.first > 0 }
        assertEquals(PurgeRule.DAYS_7, purgeScheduler.lastRule)

        viewModel.unlockVault()
        assertTrue(viewModel.state.value.vaultUnlocked)

        viewModel.setTier(AppTier.FREE)
        val reset =
            viewModel.state.first {
                !it.isPro && !it.vaultUnlocked && !it.semanticMode && it.export == null
            }
        assertFalse(reset.isPro)
    }
}
