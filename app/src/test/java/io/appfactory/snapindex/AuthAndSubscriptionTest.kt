package io.appfactory.snapindex

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import io.appfactory.snapindex.data.InMemorySettingsStore
import io.appfactory.snapindex.data.ScreenshotIndexer
import io.appfactory.snapindex.data.ScreenshotRepository
import io.appfactory.snapindex.data.SnapIndexDatabase
import io.appfactory.snapindex.platform.AccountState
import io.appfactory.snapindex.platform.AppTier
import io.appfactory.snapindex.platform.AuthProvider
import io.appfactory.snapindex.platform.BillingPlan
import io.appfactory.snapindex.platform.FakeVaultLock
import io.appfactory.snapindex.platform.NoOpPurgeScheduler
import io.appfactory.snapindex.platform.RecordingEntityActionHandler
import io.appfactory.snapindex.ui.components.LegalDocKind
import io.appfactory.snapindex.ui.components.LegalDocumentSheet
import io.appfactory.snapindex.ui.screens.AuthMode
import io.appfactory.snapindex.ui.screens.AuthScreen
import io.appfactory.snapindex.ui.screens.AuthUiState
import io.appfactory.snapindex.ui.screens.AuthViewModel
import io.appfactory.snapindex.ui.screens.SubscriptionScreen
import io.appfactory.snapindex.ui.screens.SubscriptionUiState
import io.appfactory.snapindex.ui.screens.SubscriptionViewModel
import io.appfactory.snapindex.ui.theme.SnapIndexTheme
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

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class AuthViewModelAndScreenTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: SnapIndexDatabase
    private lateinit var auth: StubAccountAuthRepository
    private lateinit var cloudSync: FakeCloudSyncRepository
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = createInMemorySnapDatabase(context)
        val repo = ScreenshotRepository(db.screenshotDao(), db)
        val source = FakeScreenshotSource()
        val indexer = ScreenshotIndexer(repo, source, StubOcrEngine(), StubQrDecoder())
        auth = StubAccountAuthRepository()
        cloudSync = FakeCloudSyncRepository()
        container =
            AppContainer(
                data = AppDataDeps(repo, indexer, source, InMemorySettingsStore()),
                platform =
                AppPlatformDeps(
                    entitlements = FakeEntitlementRepository(),
                    auth = auth,
                    cloudSync = cloudSync,
                    actions = RecordingEntityActionHandler(),
                    vaultLock = FakeVaultLock(),
                    purgeScheduler = NoOpPurgeScheduler(),
                ),
            )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun googleSignIn_andCreateAccount_triggerAutoSyncAndCompleteAuth() = runTest {
        val vm = AuthViewModel(container)
        vm.continueWithGoogle(context)

        assertTrue(vm.uiState.value.authCompleted)
        assertEquals(listOf("stub-google-uid"), cloudSync.syncCalls)
        assertTrue(auth.accountState.value is AccountState.SignedIn)
        vm.consumeCompletion()
        assertFalse(vm.uiState.value.authCompleted)

        vm.switchSignInOrCreate(createAccount = true)
        vm.updateDisplayName("Maya Lin")
        vm.updateEmail("maya@snapindex.app")
        vm.updatePassword("secret99")
        vm.submitEmailForm()

        val signedIn = auth.accountState.value as AccountState.SignedIn
        assertEquals("Maya Lin", signedIn.displayName)
        assertEquals("maya@snapindex.app", signedIn.email)
        assertEquals(listOf("stub-google-uid", "stub-created-uid"), cloudSync.syncCalls)
        assertTrue(vm.uiState.value.authCompleted)
        assertEquals("", vm.uiState.value.password)
    }

    @Test
    fun emailValidation_andPasswordReset_emitClearMessages() = runTest {
        val vm = AuthViewModel(container)

        vm.updateEmail("not-an-email")
        vm.updatePassword("secret12")
        vm.submitEmailForm()
        assertEquals("Please enter a valid email address.", vm.uiState.value.errorMessage)

        vm.updateEmail("reader@snapindex.app")
        vm.switchSignInOrCreate(createAccount = true)
        vm.updatePassword("123")
        vm.submitEmailForm()
        assertEquals("Password must be at least 6 characters.", vm.uiState.value.errorMessage)

        vm.switchSignInOrCreate(createAccount = false)
        vm.updateEmail("bad")
        vm.sendPasswordReset()
        assertTrue(vm.uiState.value.errorMessage?.contains("Enter your email address") == true)

        vm.updateEmail("reader@snapindex.app")
        vm.sendPasswordReset()
        assertEquals(listOf("reader@snapindex.app"), auth.passwordResetEmails)
        assertEquals("Password reset instructions sent to reader@snapindex.app.", vm.uiState.value.infoMessage)
    }

    @Test
    fun reauthFlow_runsReauthBeforeDeleteAndPreservesDataOnFailure() = runTest {
        auth.seedSignedIn(uid = "uid-reauth", email = "reauth@snapindex.app", provider = AuthProvider.EMAIL_FIREBASE)
        auth.requireRecentLoginForDelete = true
        auth.failReauth = "Incorrect password."

        val vm = AuthViewModel(container)
        vm.configureMode(AuthMode.REAUTH, "reauth@snapindex.app", AuthProvider.EMAIL_FIREBASE)
        vm.updatePassword("wrong-pass")
        vm.submitEmailForm()

        assertEquals(1, auth.reauthEmailCount)
        assertEquals("Incorrect password.", vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.accountDeletedAfterReauth)
        assertEquals(0, auth.beforeAuthDeleteCallCount)
        assertTrue(cloudSync.deletedUids.isEmpty())

        auth.failReauth = null
        vm.updatePassword("correct-pass")
        vm.submitEmailForm()

        assertEquals(2, auth.reauthEmailCount)
        assertEquals(1, auth.beforeAuthDeleteCallCount)
        assertEquals(listOf("uid-reauth"), cloudSync.deletedUids)
        assertTrue(cloudSync.resetCount > 0)
        assertTrue(vm.uiState.value.accountDeletedAfterReauth)
        assertEquals(AccountState.SignedOut, auth.accountState.value)
    }

    @Test
    fun authScreen_rendersHeroModeTogglePasswordToggleOfflineAndErrorBanner() {
        var offlineTapped = false
        composeRule.setContent {
            var uiState by remember {
                mutableStateOf(
                    AuthUiState(
                        errorMessage = "That email or password didn't match.",
                    ),
                )
            }
            SnapIndexTheme {
                AuthScreen(
                    uiState = uiState,
                    onContinueWithGoogle = {},
                    onSwitchMode = { create ->
                        uiState =
                            uiState.copy(
                                mode = if (create) AuthMode.CREATE_ACCOUNT else AuthMode.SIGN_IN,
                            )
                    },
                    onDisplayNameChange = { uiState = uiState.copy(displayName = it) },
                    onEmailChange = { uiState = uiState.copy(email = it) },
                    onPasswordChange = { uiState = uiState.copy(password = it) },
                    onTogglePasswordVisibility = {
                        uiState = uiState.copy(isPasswordVisible = !uiState.isPasswordVisible)
                    },
                    onSubmitEmail = {},
                    onForgotPassword = {},
                    onContinueOffline = { offlineTapped = true },
                )
            }
        }

        composeRule.onNodeWithText("Sync across your devices").assertIsDisplayed()
        composeRule.onNodeWithText("That email or password didn't match.").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("tab_auth_signup").performScrollTo().performClick()
        composeRule.onNodeWithTag("input_auth_name").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Back up your index deck").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("btn_toggle_password").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Hide password").assertIsDisplayed()

        composeRule.onNodeWithTag("btn_continue_offline").performScrollTo().performClick()
        assertTrue(offlineTapped)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class SubscriptionViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var db: SnapIndexDatabase
    private lateinit var entitlements: FakeEntitlementRepository
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = createInMemorySnapDatabase(context)
        val repo = ScreenshotRepository(db.screenshotDao(), db)
        val source = FakeScreenshotSource()
        val indexer = ScreenshotIndexer(repo, source, StubOcrEngine(), StubQrDecoder())
        entitlements = FakeEntitlementRepository()
        container =
            AppContainer(
                data = AppDataDeps(repo, indexer, source, InMemorySettingsStore()),
                platform =
                AppPlatformDeps(
                    entitlements = entitlements,
                    auth = StubAccountAuthRepository(),
                    cloudSync = FakeCloudSyncRepository(),
                    actions = RecordingEntityActionHandler(),
                    vaultLock = FakeVaultLock(),
                    purgeScheduler = NoOpPurgeScheduler(),
                ),
            )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun subscriptionViewModel_selectsPlansRestoresAndShowsTierCopy() = runTest {
        val vm = SubscriptionViewModel(container)
        assertEquals(BillingPlan.YEARLY, vm.uiState.value.selectedPlan)

        vm.selectPlan(BillingPlan.LIFETIME)
        assertEquals(BillingPlan.LIFETIME, vm.uiState.value.selectedPlan)

        vm.requestUpgrade()
        assertNotNull(vm.uiState.value.statusMessage)
        vm.clearStatus()
        assertNull(vm.uiState.value.statusMessage)

        vm.restorePurchases()
        assertEquals("Checked Google Play purchases — currently on Free Plan.", vm.uiState.value.statusMessage)

        entitlements.setPreviewTier(AppTier.PRO)
        vm.restorePurchases()
        assertEquals("SnapIndex Pro access restored.", vm.uiState.value.statusMessage)

        entitlements.failRestore = true
        vm.restorePurchases()
        assertTrue(vm.uiState.value.statusMessage?.contains("Unable to verify purchases") == true)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp", sdk = [Build.VERSION_CODES.S_V2])
class SubscriptionScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun subscriptionScreen_playMode_selectsPlansRestoresAndOpensLegalSheets() {
        var restoreClicks = 0
        composeRule.setContent {
            var uiState by remember {
                mutableStateOf(SubscriptionUiState(tier = AppTier.FREE, isFoss = false))
            }
            var legalDoc by remember { mutableStateOf<LegalDocKind?>(null) }
            SnapIndexTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    SubscriptionScreen(
                        uiState = uiState,
                        onSelectPlan = { uiState = uiState.copy(selectedPlan = it) },
                        onUpgrade = {
                            uiState = uiState.copy(statusMessage = "Selected ${uiState.selectedPlan.title}")
                        },
                        onRestorePurchases = {
                            restoreClicks++
                            uiState = uiState.copy(statusMessage = "Checked Google Play purchases")
                        },
                        onOpenPrivacy = { legalDoc = LegalDocKind.PRIVACY_POLICY },
                        onOpenTerms = { legalDoc = LegalDocKind.TERMS_OF_SERVICE },
                        onBack = {},
                        onMessage = {},
                    )
                    legalDoc?.let { kind ->
                        LegalDocumentSheet(kind = kind, onDismiss = { legalDoc = null })
                    }
                }
            }
        }

        composeRule.onNodeWithTag("plan_card_monthly").performScrollTo().performClick()
        composeRule.onNodeWithText("Upgrade to SnapIndex Pro · \$2.99").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("plan_card_lifetime").performScrollTo().performClick()
        composeRule.onNodeWithText("Upgrade to SnapIndex Pro · \$39.99").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("btn_restore_purchases").performScrollTo().performClick()
        assertEquals(1, restoreClicks)
        composeRule.onNodeWithText("Checked Google Play purchases").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("link_sub_privacy").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("On-Device Screenshot Processing").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNode(hasText("Done") and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("On-Device Screenshot Processing").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithTag("link_sub_terms").performScrollTo().performClick()
        composeRule.waitUntil(5_000) {
            composeRule.onAllNodesWithText("License & Ownership").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun subscriptionScreen_fossMode_showsFossEditionAndHidesPlayBilling() {
        composeRule.setContent {
            SnapIndexTheme {
                SubscriptionScreen(
                    uiState = SubscriptionUiState(tier = AppTier.FREE, isFoss = true),
                    onSelectPlan = {},
                    onUpgrade = {},
                    onRestorePurchases = {},
                    onOpenPrivacy = {},
                    onOpenTerms = {},
                    onBack = {},
                    onMessage = {},
                )
            }
        }

        composeRule.onNodeWithText("OPEN-SOURCE FOSS EDITION").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Zero Play Billing, zero trackers, 100% offline").assertIsDisplayed()
        composeRule.onAllNodesWithTag("plan_card_monthly").assertCountEquals(0)
        composeRule.onAllNodesWithTag("btn_restore_purchases").assertCountEquals(0)
    }
}
