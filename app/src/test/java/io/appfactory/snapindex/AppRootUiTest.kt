package io.appfactory.snapindex

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import io.appfactory.snapindex.data.InMemorySettingsStore
import io.appfactory.snapindex.data.ScreenshotIndexer
import io.appfactory.snapindex.data.ScreenshotRepository
import io.appfactory.snapindex.data.SnapIndexDatabase
import io.appfactory.snapindex.domain.DemoDeck
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.platform.AccountState
import io.appfactory.snapindex.platform.DeleteAccountResult
import io.appfactory.snapindex.platform.DistributionInfo
import io.appfactory.snapindex.platform.FakeVaultLock
import io.appfactory.snapindex.platform.NoOpPurgeScheduler
import io.appfactory.snapindex.platform.PlatformProviders
import io.appfactory.snapindex.platform.RecordingEntityActionHandler
import io.appfactory.snapindex.ui.AppRoot
import io.appfactory.snapindex.ui.screens.SnapIndexViewModel
import io.appfactory.snapindex.ui.theme.SnapIndexTheme
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
@Suppress("TooManyFunctions")
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val verticalGrid = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var db: SnapIndexDatabase
    private lateinit var actions: RecordingEntityActionHandler
    private lateinit var vaultLock: FakeVaultLock
    private lateinit var purgeScheduler: NoOpPurgeScheduler
    private lateinit var entitlements: FakeEntitlementRepository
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
        actions = RecordingEntityActionHandler()
        vaultLock = FakeVaultLock()
        purgeScheduler = NoOpPurgeScheduler()
        entitlements = FakeEntitlementRepository()
        container =
            AppContainer(
                data = AppDataDeps(repository, indexer, source, settings),
                platform =
                AppPlatformDeps(
                    entitlements = entitlements,
                    auth = PlatformProviders.accountAuth(context),
                    cloudSync = PlatformProviders.cloudSync(context, repository, settings),
                    actions = actions,
                    vaultLock = vaultLock,
                    purgeScheduler = purgeScheduler,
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

    private fun launchApp(darkTheme: Boolean = false) {
        composeRule.setContent {
            SnapIndexTheme(darkTheme = darkTheme) {
                AppRoot(viewModel = viewModel, container = container)
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText("${DemoDeck.shots.size} CARDS · OFFLINE INDEX")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun initialRender_showsSnapIndexDemoDeckAndFreeBadge() {
        launchApp()

        composeRule.onNodeWithText("SnapIndex").assertIsDisplayed()
        composeRule.onNodeWithText("${DemoDeck.shots.size} CARDS · OFFLINE INDEX").assertIsDisplayed()
        composeRule.onNodeWithText("FREE").assertIsDisplayed()
        composeRule.onNodeWithTag("card-demo:sushi").assertIsDisplayed()
        composeRule.onNodeWithTag("card-demo:wifi").assertIsDisplayed()
        composeRule.onAllNodesWithText("Sign In / Create Account").assertCountEquals(0)

        composeRule.onNodeWithText("Tools").performClick()
        composeRule.onAllNodesWithText("Unlock with SnapIndex Pro").assertCountEquals(3)

        composeRule.onNodeWithText("Settings").performClick()
        if (DistributionInfo.IS_FOSS) {
            composeRule.onNode(verticalGrid).performScrollToNode(hasText("Offline Privacy & Local Backup"))
            composeRule.onNodeWithText("Offline Privacy & Local Backup").assertIsDisplayed()
            composeRule.onNodeWithText("100% open-source build", substring = true).assertIsDisplayed()
        } else {
            composeRule.onNode(verticalGrid).performScrollToNode(hasText("Account & Cloud Sync"))
            composeRule.onNodeWithText("Account & Cloud Sync").assertIsDisplayed()
            composeRule.onNodeWithText("SnapIndex works fully offline", substring = true).assertIsDisplayed()
            composeRule.onNodeWithText("Sign In / Create Account").assertIsDisplayed()
        }
    }

    @Test
    fun keywordSearch_filtersActiveCardsAndClearingRestores() {
        launchApp()

        composeRule.onNodeWithText("Search text inside screenshots").performTextInput("nigiri")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Cafe Wi-Fi QR").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("card-demo:sushi").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Cafe Wi-Fi QR").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Search text inside screenshots").performTextInput("482913")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Sakura Nigiri House").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("card-demo:otp").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Clear search").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Sakura Nigiri House").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun bucketChips_filterReceiptsCodesChatsLinksAndMemes() {
        launchApp()
        val bucketRow =
            SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange) and
                hasAnyDescendant(hasText("All ${DemoDeck.shots.size}"))

        composeRule.onNodeWithText("Receipts", substring = true).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Cafe Wi-Fi QR").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("card-demo:sushi").assertIsDisplayed()

        composeRule.onNodeWithText("Codes & Tickets", substring = true).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Sakura Nigiri House").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("card-demo:wifi").assertIsDisplayed()

        composeRule.onNode(bucketRow).performScrollToNode(hasText("Chats", substring = true))
        composeRule.onNodeWithText("Chats", substring = true).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Chat with Sam").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(bucketRow).performScrollToNode(hasText("Links", substring = true))
        composeRule.onNodeWithText("Links", substring = true).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Article link").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(bucketRow).performScrollToNode(hasText("Memes", substring = true))
        composeRule.onNodeWithText("Memes", substring = true).performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Monday meme").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun entityPillAndDetailSheet_morphCopiedWithoutSnackbarAndShowActions() {
        launchApp()

        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("card-demo:promo"))
        composeRule.onNodeWithTag("pill-PROMO", useUnmergedTree = true).performClick()
        assertEquals(1, actions.performed.size)
        assertEquals("SAVE25NOW", actions.performed.first().value)
        composeRule.onNodeWithText("Copied").assertIsDisplayed()
        composeRule.onAllNodesWithText("Copied Promo SAVE25NOW").assertCountEquals(0)

        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("card-demo:sushi"))
        composeRule.onNodeWithTag("card-demo:sushi").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("RECOGNISED TEXT").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Copy all").assertIsDisplayed()
        composeRule.onNode(hasText("Copy all") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        assertEquals(2, actions.performed.size)
        composeRule.onNodeWithText("Copied text").assertIsDisplayed()
        composeRule.onAllNodesWithText("2x Salmon Nigiri", substring = true).onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Visual concepts: warm · food · photo").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Pin widget").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Vault · Pro").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Archive").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close card details").performSemanticsAction(SemanticsActions.OnClick)
    }

    @Test
    fun proPreview_unlocksSemanticSearchReceiptsPurgeAndVault() {
        launchApp()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Developer & QA Preview"))
        composeRule.onNodeWithText("Developer & QA Preview").performClick()
        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("switch_pro_preview"))
        composeRule.onNodeWithTag("switch_pro_preview").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("PRO").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Deck").performClick()

        composeRule.onNodeWithText("Semantic search").performClick()
        composeRule.onNodeWithText("Describe it: “blue sneakers”, “sushi receipt”").performTextInput("blue sneakers")
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Sakura Nigiri House").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("card-demo:sneakers").assertIsDisplayed()
        composeRule.onNodeWithText("Match:", substring = true).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Move Blue Pegasus order.png to Private Vault").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Moved to Private Vault").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Tools").performClick()
        composeRule.onAllNodesWithText("Unlock with SnapIndex Pro").assertCountEquals(0)
        composeRule.onNodeWithText("Receipts & expenses").assertIsDisplayed()
        composeRule.onNodeWithText("Export CSV").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("CSV preview · snapindex-expenses.csv").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Export Markdown").performClick()
        composeRule.waitUntil(5_000) {
            composeRule
                .onAllNodesWithText("Markdown preview · snapindex-expenses.md")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNode(verticalGrid).performScrollToNode(hasText("7 days"))
        composeRule.onNodeWithText("7 days").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("ready to archive", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Run purge now"))
        composeRule.onNodeWithText("Run purge now").assertIsEnabled().performClick()
        composeRule.waitUntil(5_000) { purgeScheduler.lastRule == PurgeRule.DAYS_7 }

        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Unlock vault"))
        composeRule.onNodeWithText("1 locked card(s)").assertIsDisplayed()
        composeRule.onNodeWithText("Unlock vault").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Blue Pegasus order").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Remove from vault"))
        composeRule.onNodeWithText("Remove from vault").performClick()
        composeRule.waitUntil(5_000) {
            composeRule
                .onAllNodesWithText("Vault is empty. Use the lock button on any card.")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    @Test
    fun settingsTabAndDarkTheme_renderAllControlsCleanly() {
        launchApp(darkTheme = true)

        composeRule.onNodeWithText("SnapIndex").assertIsDisplayed()
        composeRule.onNodeWithTag("card-demo:sushi").assertIsDisplayed()

        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Subscription & Plan"))
        composeRule.onNodeWithText("Subscription & Plan").assertIsDisplayed()

        composeRule.onNode(verticalGrid).performScrollToNode(hasText("App Preferences"))
        composeRule.onNodeWithText("App Preferences").assertIsDisplayed()
        composeRule.onNodeWithText("System").assertIsDisplayed()
        composeRule.onNodeWithText("Newsprint").assertIsDisplayed()
        composeRule.onNodeWithText("Press Room").assertIsDisplayed()
        composeRule.onNodeWithText("Material You paper tint").assertIsDisplayed()

        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Data & Privacy"))
        composeRule.onNodeWithText("Data & Privacy").assertIsDisplayed()
        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("btn_privacy_policy"))
        composeRule.onNodeWithTag("btn_privacy_policy").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("On-Device Screenshot Processing").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Done") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("On-Device Screenshot Processing").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNode(verticalGrid).performScrollToNode(hasText("About & Growth"))
        composeRule.onNodeWithText("About & Growth").assertIsDisplayed()

        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Developer & QA Preview"))
        composeRule.onNodeWithText("Developer & QA Preview").assertIsDisplayed()
    }

    @Test
    fun auth_platformAccountAuthSignsInAndSignsOutWithoutFirebaseCrash() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val auth = PlatformProviders.accountAuth(context)
        assertEquals(AccountState.SignedOut, auth.accountState.value)

        if (DistributionInfo.IS_FOSS) {
            assertFalse(auth.capabilities.isSignInSupported)
            assertFalse(auth.capabilities.isCloudSyncSupported)
            assertTrue(auth.signInWithGoogle(context).isFailure)
            assertTrue(auth.signInWithEmail("reader@snapindex.app", "secret12").isFailure)
            assertEquals(AccountState.SignedOut, auth.accountState.value)
        } else {
            assertTrue(auth.capabilities.isSignInSupported)
            assertTrue(auth.signInWithGoogle(context).isSuccess)
            assertTrue(auth.accountState.value is AccountState.SignedIn)

            auth.signOut()
            assertEquals(AccountState.SignedOut, auth.accountState.value)

            assertTrue(auth.signInWithEmail("reader@snapindex.app", "secret12").isSuccess)
            val deleteResult = auth.deleteAccount { Result.success(Unit) }
            assertEquals(DeleteAccountResult.Success, deleteResult)
            assertEquals(AccountState.SignedOut, auth.accountState.value)
        }
    }

    @Test
    fun proBadge_opensProSheetTogglesProAndCloses() {
        launchApp()

        composeRule.onNodeWithContentDescription("Free plan, view SnapIndex Pro plans").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("SnapIndex Plans").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Free vs. Pro").assertIsDisplayed()
        composeRule.onNodeWithText("SnapIndex Free").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_sub_back").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("SnapIndex Plans").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithText("SnapIndex").assertIsDisplayed()
        composeRule.onNodeWithTag("card-demo:sushi").assertIsDisplayed()
    }

    @Test
    fun pinToggleAndArchiveFlow_pinsUnpinsArchivesRestoresDeletesAndClears() {
        launchApp()

        composeRule.onNodeWithContentDescription("Pin Cafe Wi-Fi QR.png to widget").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("1 pinned", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithContentDescription("Unpin Cafe Wi-Fi QR.png").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("1 pinned", substring = true).fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithContentDescription("Archive Cafe Wi-Fi QR.png").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Cafe Wi-Fi QR").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithText("Tools").performClick()
        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Clear archive"))
        composeRule.onNodeWithText("Cafe Wi-Fi QR").assertIsDisplayed()
        composeRule.onNodeWithText("Restore").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Nothing archived.").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Deck").performClick()
        composeRule.onNodeWithContentDescription("Archive Cafe Wi-Fi QR.png").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Cafe Wi-Fi QR").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithContentDescription("Archive Sakura Nigiri House.png").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Sakura Nigiri House").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithText("Tools").performClick()
        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Clear archive"))
        composeRule.onAllNodesWithText("Delete").onFirst().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Delete").fetchSemanticsNodes().size == 1
        }
        composeRule.onNodeWithText("Clear archive").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Nothing archived.").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun settingsControls_preferencesClearCacheDemoToggleAndSheetsWorkEndToEnd() {
        launchApp()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("chip_theme_light"))
        composeRule.onNodeWithTag("chip_theme_light").performClick()
        composeRule.onNodeWithTag("chip_theme_dark").performClick()
        composeRule.onNodeWithTag("switch_paper_tint").performClick()
        composeRule.onNodeWithTag("switch_haptics").performClick()
        composeRule.onNodeWithTag("chip_export_markdown").performClick()

        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("settings_language_card"))
        composeRule.onNodeWithTag("settings_language_card").performClick()
        composeRule.onNodeWithTag("dialog_language_picker").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_lang_cancel").performClick()

        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("switch_demo_deck"))
        composeRule.onNodeWithTag("switch_demo_deck").performClick()
        composeRule.onNodeWithTag("nav_deck").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Your index deck is clear").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_empty_action").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Sakura Nigiri House").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("btn_clear_cache"))
        composeRule.onNodeWithTag("btn_clear_cache").performClick()
        composeRule.onNodeWithText("Clear thumbnail cache?").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_dialog_confirm").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Thumbnail cache cleared").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("btn_licenses"))
        composeRule.onNodeWithTag("btn_terms_service").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("License & Ownership").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_sheet_done").performSemanticsAction(SemanticsActions.OnClick)

        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("section_dev_preview"))
        composeRule.onNodeWithTag("btn_licenses").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("SnapIndex Core (Apache-2.0)").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_sheet_close").performSemanticsAction(SemanticsActions.OnClick)
    }

    @Test
    fun detailSheetActions_snackbarUndoAndToolsReceiptRowAndVaultLockWork() {
        launchApp()

        composeRule.onNodeWithTag("card-demo:sushi").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("btn_detail_pin").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule
            .onNodeWithTag("btn_detail_pin")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Unpin").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule
            .onNodeWithTag("btn_detail_archive")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Undo").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Sakura Nigiri House").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("section_dev_preview"))
        composeRule.onNodeWithTag("section_dev_preview").performClick()
        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("switch_pro_preview"))
        composeRule.onNodeWithTag("switch_pro_preview").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("PRO").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("nav_tools").performClick()
        composeRule.onNodeWithTag("btn_export_primary").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("btn_copy_export").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_copy_export").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("Copied CSV").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("btn_unlock_vault"))
        composeRule.onNodeWithTag("btn_unlock_vault").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("btn_lock_vault").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_lock_vault").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithTag("btn_unlock_vault").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNode(verticalGrid).performScrollToNode(hasTestTag("receipt_row_demo:sushi"))
        composeRule.onNodeWithTag("receipt_row_demo:sushi").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("EXTRACTED RECEIPT · PRO").fetchSemanticsNodes().isNotEmpty()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp", fontScale = 1.5f)
class AppRootAccessibilityTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val verticalGrid = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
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
    fun largeFontScale_rendersDeckSettingsAndSubscriptionCleanly() {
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
        composeRule.onNodeWithText("SnapIndex").assertIsDisplayed()
        composeRule.onNodeWithTag("card-demo:sushi").assertIsDisplayed()

        composeRule.onNodeWithTag("badge_plan").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("SnapIndex Plans").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Free vs. Pro").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_sub_back").performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("SnapIndex Plans").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Data & Privacy"))
        composeRule.onNodeWithText("Data & Privacy").assertIsDisplayed()
        composeRule.onNode(verticalGrid).performScrollToNode(hasText("Developer & QA Preview"))
        composeRule.onNodeWithText("Developer & QA Preview").assertIsDisplayed()
    }
}
