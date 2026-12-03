package io.appfactory.snapindex.platform

import android.content.Context
import androidx.annotation.StringRes
import io.appfactory.snapindex.R
import kotlinx.coroutines.flow.StateFlow

enum class AuthProvider(val label: String) {
    NONE("Offline"),
    LOCAL_PREVIEW("Offline Preview"),
    GOOGLE_FIREBASE("Google"),
    EMAIL_FIREBASE("Email"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                NONE -> R.string.auth_provider_none
                LOCAL_PREVIEW -> R.string.auth_provider_local_preview
                GOOGLE_FIREBASE -> R.string.auth_provider_google
                EMAIL_FIREBASE -> R.string.auth_provider_email
            }
}

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: AuthProvider,
        val isPreviewSession: Boolean = false,
    ) : AccountState
}

data class AuthCapabilities(
    val isSignInSupported: Boolean,
    val isEmailAuthSupported: Boolean = false,
    val isCloudSyncSupported: Boolean = false,
    val isLiveFirebaseConfigured: Boolean = false,
    val providerLabel: String = "On-Device Storage",
)

sealed interface DeleteAccountResult {
    data object Success : DeleteAccountResult

    data class RequiresRecentLogin(val provider: AuthProvider, val email: String, val message: String) :
        DeleteAccountResult

    data class Failure(val message: String) : DeleteAccountResult
}

/**
 * Optional account authentication contract.
 * Core offline screenshot indexing, OCR, search, and smart actions never require sign-in.
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val capabilities: AuthCapabilities

    suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn>

    suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit>

    suspend fun reauthenticateWithEmail(password: String): Result<Unit>

    suspend fun signOut()

    /**
     * Safely deletes the user account:
     * 1. Verifies recent authentication (returning [DeleteAccountResult.RequiresRecentLogin] BEFORE
     *    modifying cloud data if re-authentication is needed).
     * 2. Executes [beforeAuthDelete] to wipe isolated cloud documents for `uid`.
     * 3. Deletes the remote auth account and clears local session state.
     */
    suspend fun deleteAccount(beforeAuthDelete: suspend (uid: String) -> Result<Unit>): DeleteAccountResult
}
