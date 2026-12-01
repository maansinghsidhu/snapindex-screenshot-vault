package io.appfactory.snapindex

import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.snapindex.domain.DemoDeck
import io.appfactory.snapindex.domain.EntityType
import io.appfactory.snapindex.domain.SmartEntity
import io.appfactory.snapindex.platform.AndroidEntityActionHandler
import io.appfactory.snapindex.platform.MediaStoreScreenshotSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PlatformHandlersTest {
    @Test
    @Config(sdk = [Build.VERSION_CODES.TIRAMISU])
    fun actionHandler_otpSetsSensitiveFlagAndMalformedWifiFallsBackToClipboard() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val handler = AndroidEntityActionHandler(context)

        val otpResult = handler.perform(SmartEntity(EntityType.OTP, "482913"))
        assertEquals("Copied OTP 482913", otpResult)
        val otpExtras = clipboard.primaryClip?.description?.extras
        assertEquals(true, otpExtras?.getBoolean("android.content.extra.IS_SENSITIVE"))

        val shortPassWifi = SmartEntity(EntityType.WIFI, "WIFI:T:WPA;S:CafeMint;P:short;;")
        assertEquals(
            "Password for CafeMint copied — pick it in Wi-Fi settings",
            handler.perform(shortPassWifi),
        )
        assertEquals("short", clipboard.primaryClip?.getItemAt(0)?.text?.toString())

        val nonAsciiPassWifi = SmartEntity(EntityType.WIFI, "WIFI:T:WPA;S:CafeMint;P:café12345;;")
        assertEquals(
            "Password for CafeMint copied — pick it in Wi-Fi settings",
            handler.perform(nonAsciiPassWifi),
        )
        assertEquals("café12345", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        assertEquals("Unreadable Wi-Fi code", handler.perform(SmartEntity(EntityType.WIFI, "invalid")))
    }

    @Test
    fun actionHandler_missingActivityReturnsNoAppMessage() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val noActivityContext =
            object : ContextWrapper(base) {
                override fun startActivity(intent: Intent?): Unit = throw ActivityNotFoundException("No handler")
            }
        val handler = AndroidEntityActionHandler(noActivityContext)

        assertEquals(
            "No app can handle this action",
            handler.perform(SmartEntity(EntityType.URL, "https://example.org")),
        )
        assertEquals(
            "No app can handle this action",
            handler.perform(SmartEntity(EntityType.PHONE, "+14155550132")),
        )
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun mediaStoreScreenshotSource_describeGeneratesDeterministicSha256AndLoadRejectsEmptyStream() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = MediaStoreScreenshotSource(context)

        val uriA = Uri.parse("content://media/external/images/media/42")
        val uriB = Uri.parse("content://media/external/images/media/43")
        val refA1 = source.describe(uriA)
        val refA2 = source.describe(uriA)
        val refB = source.describe(uriB)

        assertEquals(refA1.key, refA2.key)
        assertTrue(refA1.key.startsWith("share:"))
        assertEquals("share:".length + 24, refA1.key.length)
        assertNotEquals(refA1.key, refB.key)

        val emptyFile = File.createTempFile("zero-byte", ".png", context.cacheDir)
        try {
            assertNull(source.load(Uri.fromFile(emptyFile), maxDim = 512))
        } finally {
            emptyFile.delete()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class MainActivityTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    @Test
    fun mainActivity_handlesSearchActionFocusKeyAndPreservesStateAcrossRecreate() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val launchIntent =
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_SEARCH
            }
        val controller = Robolectric.buildActivity(MainActivity::class.java, launchIntent).setup()
        try {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule
                    .onAllNodesWithText("${DemoDeck.shots.size} CARDS · OFFLINE INDEX")
                    .fetchSemanticsNodes()
                    .isNotEmpty()
            }

            composeRule.onNodeWithText("Tools").performClick()
            composeRule.onNodeWithText("Receipts & expenses").assertIsDisplayed()

            controller.newIntent(
                Intent(context, MainActivity::class.java).apply {
                    action = MainActivity.ACTION_SEARCH
                    putExtra(MainActivity.EXTRA_FOCUS_KEY, "demo:sushi")
                },
            )
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("RECOGNISED TEXT").fetchSemanticsNodes().isNotEmpty()
            }
            composeRule
                .onNodeWithContentDescription("Close card details")
                .performSemanticsAction(SemanticsActions.OnClick)

            composeRule.onNodeWithText("Search text inside screenshots").performTextInput("nigiri")
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Cafe Wi-Fi QR").fetchSemanticsNodes().isEmpty()
            }

            controller.recreate()
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                composeRule.onAllNodesWithText("Sakura Nigiri House").fetchSemanticsNodes().isNotEmpty()
            }
            assertEquals(0, composeRule.onAllNodesWithText("Cafe Wi-Fi QR").fetchSemanticsNodes().size)
            composeRule.onNodeWithText("nigiri").assertIsDisplayed()
        } finally {
            controller.pause().stop().destroy()
        }
    }
}
