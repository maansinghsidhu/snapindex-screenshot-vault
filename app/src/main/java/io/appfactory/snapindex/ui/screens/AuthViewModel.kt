package io.appfactory.snapindex.ui.screens

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import io.appfactory.snapindex.AppContainer
import io.appfactory.snapindex.platform.AccountState
import io.appfactory.snapindex.platform.AuthProvider
import io.appfactory.snapindex.platform.DeleteAccountResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode {
    SIGN_IN,
    CREATE_ACCOUNT,
    REAUTH,
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val reauthProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    val authCompleted: Boolean = false,
    val accountDeletedAfterReauth: Boolean = false,
)

@Suppress("TooManyFunctions")
class AuthViewModel(
    private val container: AppContainer,
    private val savedState: SavedStateHandle = SavedStateHandle(),
    initialMode: AuthMode = AuthMode.SIGN_IN,
    prefilledEmail: String = "",
    initialReauthProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            AuthUiState(
                mode =
                savedState
                    .get<String>(KEY_MODE)
                    ?.let { runCatching { AuthMode.valueOf(it) }.getOrNull() }
                    ?: initialMode,
                displayName = savedState.get<String>(KEY_NAME).orEmpty(),
                email = savedState.get<String>(KEY_EMAIL) ?: prefilledEmail,
                reauthProvider =
                savedState
                    .get<String>(KEY_REAUTH_PROVIDER)
                    ?.let { runCatching { AuthProvider.valueOf(it) }.getOrNull() }
                    ?: initialReauthProvider,
            ),
        )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun configureMode(
        mode: AuthMode,
        prefilledEmail: String = "",
        reauthProvider: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    ) {
        savedState[KEY_MODE] = mode.name
        savedState[KEY_REAUTH_PROVIDER] = reauthProvider.name
        if (prefilledEmail.isNotBlank()) savedState[KEY_EMAIL] = prefilledEmail
        _uiState.update { current ->
            current.copy(
                mode = mode,
                email = if (prefilledEmail.isNotBlank()) prefilledEmail else current.email,
                reauthProvider = reauthProvider,
                password = "",
                isPasswordVisible = false,
                errorMessage = null,
                infoMessage = null,
                authCompleted = false,
                accountDeletedAfterReauth = false,
            )
        }
    }

    fun resetSession() {
        savedState[KEY_MODE] = AuthMode.SIGN_IN.name
        savedState[KEY_NAME] = ""
        savedState[KEY_EMAIL] = ""
        savedState[KEY_REAUTH_PROVIDER] = AuthProvider.EMAIL_FIREBASE.name
        _uiState.value = AuthUiState()
    }

    fun switchSignInOrCreate(createAccount: Boolean) {
        val next = if (createAccount) AuthMode.CREATE_ACCOUNT else AuthMode.SIGN_IN
        savedState[KEY_MODE] = next.name
        _uiState.update {
            it.copy(
                mode = next,
                errorMessage = null,
                infoMessage = null,
            )
        }
    }

    fun updateDisplayName(value: String) {
        savedState[KEY_NAME] = value
        _uiState.update { it.copy(displayName = value, errorMessage = null) }
    }

    fun updateEmail(value: String) {
        savedState[KEY_EMAIL] = value
        _uiState.update { it.copy(email = value, errorMessage = null, infoMessage = null) }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun continueWithGoogle(activityContext: Context) {
        val current = _uiState.value
        if (current.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            if (current.mode == AuthMode.REAUTH) {
                val reauthRes = container.auth.reauthenticateWithGoogle(activityContext)
                handleReauthCompletion(reauthRes)
            } else {
                container.auth.signInWithGoogle(activityContext).fold(
                    onSuccess = { signedIn -> syncAfterSignIn(signedIn) },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = err.message ?: "Unable to complete Google Sign-In.",
                            )
                        }
                    },
                )
            }
        }
    }

    fun submitEmailForm() {
        val current = _uiState.value
        if (current.isLoading) return
        val validation = validateForm(current)
        if (validation != null) {
            _uiState.update { it.copy(errorMessage = validation) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            when (current.mode) {
                AuthMode.SIGN_IN -> runEmailSignIn(current.email.trim(), current.password)
                AuthMode.CREATE_ACCOUNT ->
                    runCreateAccount(current.displayName, current.email.trim(), current.password)
                AuthMode.REAUTH -> handleReauthCompletion(container.auth.reauthenticateWithEmail(current.password))
            }
        }
    }

    private fun validateForm(state: AuthUiState): String? {
        val cleanEmail = state.email.trim()
        return when {
            state.mode != AuthMode.REAUTH && !EMAIL_REGEX.matches(cleanEmail) ->
                "Please enter a valid email address."
            state.password.isBlank() -> "Please enter your password."
            state.mode == AuthMode.CREATE_ACCOUNT && state.password.length < MIN_PASSWORD_LEN ->
                "Password must be at least 6 characters."
            else -> null
        }
    }

    private suspend fun runEmailSignIn(email: String, password: String) {
        container.auth.signInWithEmail(email, password).fold(
            onSuccess = { signedIn -> syncAfterSignIn(signedIn) },
            onFailure = { err ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Unable to sign in with email.")
                }
            },
        )
    }

    private suspend fun runCreateAccount(displayName: String, email: String, password: String) {
        container.auth.createAccountWithEmail(displayName, email, password).fold(
            onSuccess = { signedIn -> syncAfterSignIn(signedIn) },
            onFailure = { err ->
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = err.message ?: "Unable to create account.")
                }
            },
        )
    }

    fun sendPasswordReset() {
        val current = _uiState.value
        if (current.isLoading) return
        val cleanEmail = current.email.trim()
        if (!EMAIL_REGEX.matches(cleanEmail)) {
            _uiState.update {
                it.copy(errorMessage = "Enter your email address above first so we can send a reset link.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            container.auth.sendPasswordReset(cleanEmail).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = "Password reset instructions sent to $cleanEmail.",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.message ?: "Unable to send password reset email.",
                        )
                    }
                },
            )
        }
    }

    fun consumeCompletion() {
        _uiState.update { it.copy(authCompleted = false, accountDeletedAfterReauth = false) }
    }

    private suspend fun syncAfterSignIn(signedIn: AccountState.SignedIn) {
        container.cloudSync.syncNow(signedIn.uid)
        _uiState.update {
            it.copy(
                isLoading = false,
                password = "",
                authCompleted = true,
            )
        }
    }

    private suspend fun handleReauthCompletion(reauthResult: Result<Unit>) {
        if (reauthResult.isFailure) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage =
                    reauthResult.exceptionOrNull()?.message
                        ?: "Verification failed. Please check your credentials and try again.",
                )
            }
            return
        }
        val deleteRes =
            container.auth.deleteAccount { uid ->
                container.cloudSync.deleteUserCloudData(uid)
            }
        when (deleteRes) {
            DeleteAccountResult.Success -> {
                container.cloudSync.resetLocalSyncMetadata()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        password = "",
                        accountDeletedAfterReauth = true,
                    )
                }
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                _uiState.update { it.copy(isLoading = false, errorMessage = deleteRes.message) }
            }
            is DeleteAccountResult.Failure -> {
                _uiState.update { it.copy(isLoading = false, errorMessage = deleteRes.message) }
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
            AuthViewModel(container, extras.createSavedStateHandle()) as T
    }

    private companion object {
        const val KEY_MODE = "auth.mode"
        const val KEY_NAME = "auth.name"
        const val KEY_EMAIL = "auth.email"
        const val KEY_REAUTH_PROVIDER = "auth.reauth_provider"
        const val MIN_PASSWORD_LEN = 6
        val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}
