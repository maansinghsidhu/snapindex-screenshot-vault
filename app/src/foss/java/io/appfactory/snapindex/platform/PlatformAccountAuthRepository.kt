package io.appfactory.snapindex.platform

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% FOSS offline account repository for F-Droid and GitHub Releases.
 * Never imports Play Services or Firebase and makes zero network requests.
 */
class PlatformAccountAuthRepository : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = false,
            isEmailAuthSupported = false,
            isCloudSyncSupported = false,
            isLiveFirebaseConfigured = false,
            providerLabel = "On-Device Storage Only",
        )

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException(FOSS_DISABLED_MSG))

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = Result.failure(UnsupportedOperationException(FOSS_DISABLED_MSG))

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> = Result.failure(UnsupportedOperationException(FOSS_DISABLED_MSG))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException(FOSS_DISABLED_MSG))

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> =
        Result.failure(UnsupportedOperationException(FOSS_DISABLED_MSG))

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> =
        Result.failure(UnsupportedOperationException(FOSS_DISABLED_MSG))

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        _accountState.value = AccountState.SignedOut
        return DeleteAccountResult.Success
    }

    private companion object {
        const val FOSS_DISABLED_MSG = "Cloud accounts are unavailable in the offline FOSS edition."
    }
}
