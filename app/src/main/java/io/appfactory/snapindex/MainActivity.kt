package io.appfactory.snapindex

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import io.appfactory.snapindex.domain.ThemeMode
import io.appfactory.snapindex.platform.AppLocaleManager
import io.appfactory.snapindex.platform.BiometricVaultLock
import io.appfactory.snapindex.ui.AppRoot
import io.appfactory.snapindex.ui.screens.SnapIndexViewModel
import io.appfactory.snapindex.ui.theme.SnapIndexTheme

class MainActivity : FragmentActivity() {
    private val viewModel: SnapIndexViewModel by viewModels {
        SnapIndexViewModel.Factory((application as SnapIndexApp).container)
    }
    private var searchSignal by mutableIntStateOf(0)
    private var focusSignal by mutableIntStateOf(0)
    private var focusKey by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ((application as SnapIndexApp).container.vaultLock as? BiometricVaultLock)?.attachActivity(this)
        if (savedInstanceState == null) {
            handleIntent(intent)
        }
        setContent {
            val state by viewModel.state.collectAsState()
            val darkTheme =
                when (state.themeMode) {
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
            DisposableEffect(darkTheme) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            DisposableEffect(state.vaultUnlocked) {
                if (state.vaultUnlocked) {
                    window.setFlags(
                        WindowManager.LayoutParams.FLAG_SECURE,
                        WindowManager.LayoutParams.FLAG_SECURE,
                    )
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            val container = (application as SnapIndexApp).container
            SnapIndexTheme(darkTheme = darkTheme, paperTint = state.paperTint) {
                AppRoot(
                    viewModel = viewModel,
                    container = container,
                    focusSearchSignal = searchSignal,
                    focusCardSignal = focusSignal,
                    focusCardKey = focusKey,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionAndIndex()
    }

    override fun onStop() {
        val vaultLock = (application as SnapIndexApp).container.vaultLock
        if (!isChangingConfigurations && !vaultLock.isAuthenticating) {
            viewModel.lockVault()
        }
        super.onStop()
    }

    override fun onDestroy() {
        ((application as SnapIndexApp).container.vaultLock as? BiometricVaultLock)?.detachActivity(this)
        super.onDestroy()
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        if (intent.getBooleanExtra(EXTRA_OPEN_SEARCH, false) || intent.action == ACTION_SEARCH) {
            searchSignal++
        }
        val key = intent.getStringExtra(EXTRA_FOCUS_KEY)
        if (!key.isNullOrBlank()) {
            focusKey = key
            focusSignal++
        }
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true) {
            sharedUri(intent)?.let(viewModel::importShared)
        } else if (intent.action == Intent.ACTION_SEND_MULTIPLE && intent.type?.startsWith("image/") == true) {
            val uris = sharedUris(intent)
            if (uris.isNotEmpty()) viewModel.importSharedBatch(uris)
        }
    }

    @Suppress("DEPRECATION")
    private fun sharedUri(intent: Intent): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        intent.getParcelableExtra(Intent.EXTRA_STREAM)
    }

    @Suppress("DEPRECATION")
    private fun sharedUris(intent: Intent): List<Uri> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
    } else {
        intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
    }

    companion object {
        const val EXTRA_OPEN_SEARCH = "snapindex.open_search"
        const val EXTRA_FOCUS_KEY = "snapindex.focus_key"
        const val ACTION_SEARCH = "io.appfactory.snapindex.action.SEARCH"
        const val ACTION_FOCUS = "io.appfactory.snapindex.action.FOCUS"
    }
}
