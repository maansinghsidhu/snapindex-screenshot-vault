package io.appfactory.snapindex

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.appfactory.snapindex.data.InMemorySettingsStore
import io.appfactory.snapindex.data.ScreenshotIndexer
import io.appfactory.snapindex.data.ScreenshotRepository
import io.appfactory.snapindex.data.SnapIndexDatabase
import io.appfactory.snapindex.domain.DemoDeck
import io.appfactory.snapindex.platform.FakeVaultLock
import io.appfactory.snapindex.platform.NoOpPurgeScheduler
import io.appfactory.snapindex.platform.PlatformProviders
import io.appfactory.snapindex.platform.RecordingEntityActionHandler
import io.appfactory.snapindex.ui.AppRoot
import io.appfactory.snapindex.ui.screens.SnapIndexViewModel
import io.appfactory.snapindex.ui.theme.SnapIndexTheme
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h1024dp")
class ExpandedLayoutUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var viewModelStore: ViewModelStore
    private lateinit var db: SnapIndexDatabase
    private lateinit var container: AppContainer
    private lateinit var viewModel: SnapIndexViewModel

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        viewModelStore = ViewModelStore()
        db = createInMemorySnapDatabase(context)
        val repository = ScreenshotRepository(db.screenshotDao(), db)
        val source = FakeScreenshotSource()
        val settings = InMemorySettingsStore()
        val indexer = ScreenshotIndexer(repository, source, StubOcrEngine(), StubQrDecoder())
        container =
            AppContainer(
                data = AppDataDeps(repository, indexer, source, settings),
                platform =
                AppPlatformDeps(
                    entitlements = FakeEntitlementRepository(),
                    auth = PlatformProviders.accountAuth(context),
                    cloudSync = PlatformProviders.cloudSync(context, repository, settings),
                    actions = RecordingEntityActionHandler(),
                    vaultLock = FakeVaultLock(),
                    purgeScheduler = NoOpPurgeScheduler(),
                ),
            )
        val testFactory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = SnapIndexViewModel(container) as T
            }
        viewModel = ViewModelProvider(viewModelStore, testFactory)[SnapIndexViewModel::class.java]
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        db.close()
    }

    @Test
    fun expandedTabletWidth_rendersNavigationRailOnLeftAndNavigatesCleanly() {
        composeRule.setContent {
            SnapIndexTheme {
                AppRoot(viewModel = viewModel, container = container)
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText("${DemoDeck.shots.size} CARDS · OFFLINE INDEX")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        val deckNavBounds = composeRule.onNodeWithText("Deck").getUnclippedBoundsInRoot()
        val mastheadBounds = composeRule.onNodeWithText("SnapIndex").getUnclippedBoundsInRoot()
        assertTrue(
            "Expected NavigationRail item left (${deckNavBounds.left}) < masthead left (${mastheadBounds.left})",
            deckNavBounds.left < mastheadBounds.left,
        )

        composeRule.onNodeWithText("Tools").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Receipts & expenses").assertIsDisplayed()

        composeRule.onNodeWithText("Settings").assertIsDisplayed().performClick()
        val verticalGrid = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Data & Privacy"))
        composeRule.onNodeWithText("Data & Privacy").assertIsDisplayed()
        composeRule.onNode(verticalGrid).performScrollToNode(hasText("About & Growth"))
        composeRule.onNodeWithText("About & Growth").assertIsDisplayed()
    }
}
