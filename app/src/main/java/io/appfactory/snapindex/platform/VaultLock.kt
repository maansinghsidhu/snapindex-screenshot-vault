package io.appfactory.snapindex.platform

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import io.appfactory.snapindex.R
import java.lang.ref.WeakReference

/** Biometric / device-credential gate for the Private Vault (Pro). */
interface VaultLock {
    fun isAvailable(): Boolean

    fun authenticate(onResult: (Boolean) -> Unit)
}

class BiometricVaultLock(private val context: Context) : VaultLock {
    private var activityRef: WeakReference<FragmentActivity>? = null

    fun attachActivity(activity: FragmentActivity) {
        activityRef = WeakReference(activity)
    }

    fun detachActivity(activity: FragmentActivity) {
        if (activityRef?.get() === activity) {
            activityRef = null
        }
    }

    private val modernAuthenticators =
        BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL

    override fun isAvailable(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        BiometricManager.from(context).canAuthenticate(modernAuthenticators) == BiometricManager.BIOMETRIC_SUCCESS
    } else {
        // Biometric 1.1.0 throws on combined BIOMETRIC_WEAK | DEVICE_CREDENTIAL on API < 30 (e.g. API 28-29).
        runCatching {
            val biometricReady =
                BiometricManager
                    .from(context)
                    .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                    BiometricManager.BIOMETRIC_SUCCESS
            val keyguardSecure = context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
            biometricReady || keyguardSecure
        }.getOrDefault(false)
    }

    override fun authenticate(onResult: (Boolean) -> Unit) {
        val host = activityRef?.get()
        if (!host.isUsable() || !isAvailable()) {
            onResult(false)
            return
        }
        val validHost = host!!
        val prompt =
            BiometricPrompt(
                validHost,
                ContextCompat.getMainExecutor(context),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) =
                        onResult(true)

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onResult(false)
                },
            )
        val builder =
            BiometricPrompt.PromptInfo
                .Builder()
                .setTitle(context.getString(R.string.vault_prompt_title))
                .setSubtitle(context.getString(R.string.vault_prompt_subtitle))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(modernAuthenticators)
        } else {
            // Biometric 1.1.0 throws on combined authenticators below API 30 (API 26-29).
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        runCatching {
            prompt.authenticate(builder.build())
        }.onFailure {
            onResult(false)
        }
    }
}

/** Deterministic lock for tests. */
class FakeVaultLock(var available: Boolean = true, var succeed: Boolean = true) : VaultLock {
    override fun isAvailable(): Boolean = available

    override fun authenticate(onResult: (Boolean) -> Unit) = onResult(available && succeed)
}

private fun FragmentActivity?.isUsable(): Boolean = this != null && !isFinishing && !isDestroyed
