package io.appfactory.snapindex.platform

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialException
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Play-flavor AccountAuthRepository with strict Identity Platform tenant isolation
 * (`BuildConfig.FIREBASE_TENANT_ID` = `"snapindex-vault-9p9pv"`), Credential Manager Google Sign-In,
 * Email/Password auth, safe re-authentication before deletion, and graceful Local Preview fallback
 * when `google-services.json` is absent in public CI.
 */
@Suppress("TooManyFunctions")
class PlatformAccountAuthRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
    private val appContext = context.applicationContext
    private val previewStore = PlayKeyValueStore(appContext, useSyncStore = false)
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)

    @Volatile
    private var lastVerifiedAuthElapsedMs: Long = -1L

    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override val capabilities: AuthCapabilities
        get() {
            val liveFirebase = PlayFirebaseEnv.isFirebaseAuthReady(appContext)
            return AuthCapabilities(
                isSignInSupported = true,
                isEmailAuthSupported = true,
                isCloudSyncSupported = true,
                isLiveFirebaseConfigured = liveFirebase,
                providerLabel = if (liveFirebase) "Google & Email Cloud Account" else "Cloud Account",
            )
        }

    init {
        scope.launch { restoreInitialState() }
    }

    private fun tenantAuth(): FirebaseAuth {
        val tenantId = PlayFirebaseEnv.configuredTenantId()
        check(tenantId.isNotEmpty()) { "FIREBASE_TENANT_ID must be configured for Play flavor." }
        return FirebaseAuth.getInstance().apply {
            if (this.tenantId != tenantId) {
                setTenantId(tenantId)
            }
        }
    }

    private fun isLiveFirebaseReady(): Boolean = PlayFirebaseEnv.isFirebaseAuthReady(appContext)

    private fun webClientId(): String = PlayFirebaseEnv.resolveWebClientId(appContext)

    private suspend fun restoreInitialState() {
        try {
            if (isLiveFirebaseReady()) {
                tenantAuth().currentUser?.let { user ->
                    _accountState.value = mapFirebaseUser(user)
                }
            } else {
                val values = previewStore.readSnapshot()
                if (values[PreviewKeys.SIGNED_IN.name] == true) {
                    _accountState.value = readPreviewAccount(values)
                }
            }
        } catch (err: CancellationException) {
            throw err
        } catch (_: IllegalStateException) {
            // Non-fatal Firebase initialization fallback
        } catch (_: SecurityException) {
            // Non-fatal security provider fallback
        }
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> {
        val activity = PlayFirebaseEnv.unwrapActivity(activityContext)
        val clientId = webClientId()
        return when {
            !isLiveFirebaseReady() ->
                activatePreviewSession(
                    displayName = "Google Preview User",
                    email = "preview@snapindex.app",
                    provider = AuthProvider.LOCAL_PREVIEW,
                )
            activity == null || clientId.isBlank() ->
                Result.failure(
                    IllegalStateException(
                        "Google Sign-In is unavailable on this screen. Use Email Sign-In or continue offline.",
                    ),
                )
            else -> runLiveGoogleSignIn(activity, clientId)
        }
    }

    override suspend fun signInWithEmail(
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val validationError = validateCredentials(cleanEmail, password, requireLength = false)
        return when {
            validationError != null -> Result.failure(IllegalArgumentException(validationError))
            !isLiveFirebaseReady() -> {
                val fallbackName = cleanEmail.substringBefore("@").ifBlank { "SnapIndex Reader" }
                activatePreviewSession(fallbackName, cleanEmail, AuthProvider.LOCAL_PREVIEW)
            }
            else ->
                executeAuth {
                    val authResult =
                        PlayFirebaseEnv.awaitTask(tenantAuth().signInWithEmailAndPassword(cleanEmail, password))
                    val user = authResult.user ?: throw IllegalStateException("Missing signed-in user")
                    val signedIn = mapFirebaseUser(user, AuthProvider.EMAIL_FIREBASE)
                    lastVerifiedAuthElapsedMs = SystemClock.elapsedRealtime()
                    _accountState.value = signedIn
                    signedIn
                }
        }
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().take(MAX_NAME_LEN)
        val validationError = validateCredentials(cleanEmail, password, requireLength = true)
        return when {
            validationError != null -> Result.failure(IllegalArgumentException(validationError))
            !isLiveFirebaseReady() -> {
                val fallbackName = cleanName.ifBlank { cleanEmail.substringBefore("@").ifBlank { "SnapIndex Reader" } }
                activatePreviewSession(fallbackName, cleanEmail, AuthProvider.LOCAL_PREVIEW)
            }
            else ->
                executeAuth {
                    val auth = tenantAuth()
                    val authResult =
                        PlayFirebaseEnv.awaitTask(auth.createUserWithEmailAndPassword(cleanEmail, password))
                    val user = authResult.user ?: throw IllegalStateException("Missing created user")
                    if (cleanName.isNotBlank()) {
                        val profileUpdate = UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()
                        runCatching { PlayFirebaseEnv.awaitTask(user.updateProfile(profileUpdate)) }
                    }
                    val signedIn = mapFirebaseUser(user, AuthProvider.EMAIL_FIREBASE, cleanName.ifBlank { null })
                    lastVerifiedAuthElapsedMs = SystemClock.elapsedRealtime()
                    _accountState.value = signedIn
                    signedIn
                }
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        return when {
            !EMAIL_PATTERN.matches(cleanEmail) ->
                Result.failure(IllegalArgumentException("Please enter a valid email address."))
            !isLiveFirebaseReady() -> Result.success(Unit)
            else ->
                executeAuth {
                    PlayFirebaseEnv.awaitTask(tenantAuth().sendPasswordResetEmail(cleanEmail))
                    Unit
                }
        }
    }

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> {
        val activity = PlayFirebaseEnv.unwrapActivity(activityContext)
        val clientId = webClientId()
        return when {
            !isLiveFirebaseReady() -> {
                val now = System.currentTimeMillis()
                previewStore.editValues(
                    memoryUpdate = { it[PreviewKeys.LAST_SIGN_IN_MS.name] = now },
                    prefsUpdate = { it[PreviewKeys.LAST_SIGN_IN_MS] = now },
                )
                Result.success(Unit)
            }
            activity == null || clientId.isBlank() ->
                Result.failure(
                    IllegalStateException("Google verification is unavailable right now. Please try again."),
                )
            else ->
                executeAuth {
                    val googleCred = requestGoogleTokenCredential(activity, clientId)
                    val user =
                        tenantAuth().currentUser
                            ?: throw IllegalStateException("Please sign in first before verifying your account.")
                    val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                    PlayFirebaseEnv.awaitTask(user.reauthenticate(firebaseCred))
                    lastVerifiedAuthElapsedMs = SystemClock.elapsedRealtime()
                    Unit
                }
        }
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> = when {
        password.isBlank() ->
            Result.failure(IllegalArgumentException("Please enter your password to confirm."))
        !isLiveFirebaseReady() -> {
            val now = System.currentTimeMillis()
            previewStore.editValues(
                memoryUpdate = { it[PreviewKeys.LAST_SIGN_IN_MS.name] = now },
                prefsUpdate = { it[PreviewKeys.LAST_SIGN_IN_MS] = now },
            )
            Result.success(Unit)
        }
        else ->
            executeAuth {
                val user =
                    tenantAuth().currentUser
                        ?: throw IllegalStateException("Please sign in first before verifying your account.")
                val email =
                    user.email?.takeIf { it.isNotBlank() }
                        ?: throw IllegalStateException("No email address associated with this account.")
                val credential = EmailAuthProvider.getCredential(email, password)
                PlayFirebaseEnv.awaitTask(user.reauthenticate(credential))
                lastVerifiedAuthElapsedMs = SystemClock.elapsedRealtime()
                Unit
            }
    }

    override suspend fun signOut() {
        if (isLiveFirebaseReady()) {
            runCatching { tenantAuth().signOut() }
            try {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            } catch (err: CancellationException) {
                throw err
            } catch (_: ClearCredentialException) {
                // Credential state already cleared or unavailable
            }
        }
        lastVerifiedAuthElapsedMs = -1L
        clearPreviewStore()
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        if (!isLiveFirebaseReady()) {
            return deletePreviewAccount(beforeAuthDelete)
        }
        val user = tenantAuth().currentUser
        return if (user == null) {
            DeleteAccountResult.Failure("No signed-in cloud account found.")
        } else {
            deleteLiveFirebaseUser(user, beforeAuthDelete)
        }
    }

    private suspend fun deleteLiveFirebaseUser(
        user: FirebaseUser,
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val provider = resolveProvider(user)
        val email = user.email.orEmpty()
        val lastSignInMs = user.metadata?.lastSignInTimestamp ?: 0L
        val verifiedMonotonic =
            lastVerifiedAuthElapsedMs > 0L &&
                (SystemClock.elapsedRealtime() - lastVerifiedAuthElapsedMs) <= RECENT_LOGIN_WINDOW_MS
        val verifiedWallClock =
            lastSignInMs > 0L && abs(System.currentTimeMillis() - lastSignInMs) <= RECENT_LOGIN_WINDOW_MS
        val isRecent = verifiedMonotonic || verifiedWallClock
        return if (!isRecent) {
            DeleteAccountResult.RequiresRecentLogin(
                provider = provider,
                email = email,
                message = "For your security, please verify your sign-in before deleting your account.",
            )
        } else {
            val cloudCleanup = beforeAuthDelete(user.uid)
            if (cloudCleanup.isFailure) {
                val msg =
                    cloudCleanup.exceptionOrNull()?.let { PlayAuthErrorMapper.map(it) }
                        ?: "Couldn't delete synced cloud data right now. Please try again."
                DeleteAccountResult.Failure(msg)
            } else {
                finishFirebaseUserDeletion(user, provider, email)
            }
        }
    }

    private suspend fun finishFirebaseUserDeletion(
        user: FirebaseUser,
        provider: AuthProvider,
        email: String,
    ): DeleteAccountResult = try {
        PlayFirebaseEnv.awaitTask(user.delete())
        signOut()
        DeleteAccountResult.Success
    } catch (err: CancellationException) {
        throw err
    } catch (_: FirebaseAuthRecentLoginRequiredException) {
        DeleteAccountResult.RequiresRecentLogin(
            provider = provider,
            email = email,
            message = "Please verify your sign-in again to permanently delete your account.",
        )
    } catch (err: FirebaseException) {
        DeleteAccountResult.Failure(PlayAuthErrorMapper.map(err))
    }

    private suspend fun deletePreviewAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current = _accountState.value as? AccountState.SignedIn
            ?: return DeleteAccountResult.Failure("No signed-in account found.")
        val cleanup = beforeAuthDelete(current.uid)
        return if (cleanup.isFailure) {
            DeleteAccountResult.Failure("Unable to clear preview cloud backup.")
        } else {
            clearPreviewStore()
            _accountState.value = AccountState.SignedOut
            DeleteAccountResult.Success
        }
    }

    private suspend fun runLiveGoogleSignIn(
        activity: Activity,
        clientId: String,
    ): Result<AccountState.SignedIn> = executeAuth {
        val googleCred = requestGoogleTokenCredential(activity, clientId)
        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
        val authResult = PlayFirebaseEnv.awaitTask(tenantAuth().signInWithCredential(firebaseCred))
        val user = authResult.user
        val signedIn =
            AccountState.SignedIn(
                uid = user?.uid ?: "firebase-user",
                displayName = user?.displayName ?: googleCred.displayName ?: "Google User",
                email = user?.email ?: googleCred.id,
                provider = AuthProvider.GOOGLE_FIREBASE,
                isPreviewSession = false,
            )
        lastVerifiedAuthElapsedMs = SystemClock.elapsedRealtime()
        _accountState.value = signedIn
        signedIn
    }

    private suspend fun requestGoogleTokenCredential(
        activity: Activity,
        clientId: String,
    ): GoogleIdTokenCredential {
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(clientId)
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val result = CredentialManager.create(activity).getCredential(activity, request)
        val credential = result.credential as? CustomCredential
        if (credential?.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw IllegalStateException("Unexpected credential returned by Credential Manager")
        }
        return GoogleIdTokenCredential.createFrom(credential.data)
    }

    private suspend fun <T> executeAuth(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (err: CancellationException) {
        throw err
    } catch (err: GetCredentialException) {
        Result.failure(IllegalStateException(PlayAuthErrorMapper.map(err), err))
    } catch (err: GoogleIdTokenParsingException) {
        Result.failure(IllegalStateException("Google credential response could not be verified.", err))
    } catch (err: FirebaseException) {
        Result.failure(IllegalStateException(PlayAuthErrorMapper.map(err), err))
    } catch (err: IllegalArgumentException) {
        Result.failure(err)
    } catch (err: IllegalStateException) {
        Result.failure(IllegalStateException(PlayAuthErrorMapper.map(err), err))
    } catch (err: SecurityException) {
        Result.failure(
            IllegalStateException(
                "Sign-in services are unavailable on this device. Try Email Sign-In or continue offline.",
                err,
            ),
        )
    }

    private suspend fun activatePreviewSession(
        displayName: String,
        email: String,
        provider: AuthProvider,
    ): Result<AccountState.SignedIn> {
        val now = System.currentTimeMillis()
        previewStore.editValues(
            memoryUpdate = { map ->
                map[PreviewKeys.SIGNED_IN.name] = true
                map[PreviewKeys.DISPLAY_NAME.name] = displayName
                map[PreviewKeys.EMAIL.name] = email
                map[PreviewKeys.PROVIDER.name] = provider.name
                map[PreviewKeys.LAST_SIGN_IN_MS.name] = now
            },
            prefsUpdate = { prefs ->
                prefs[PreviewKeys.SIGNED_IN] = true
                prefs[PreviewKeys.DISPLAY_NAME] = displayName
                prefs[PreviewKeys.EMAIL] = email
                prefs[PreviewKeys.PROVIDER] = provider.name
                prefs[PreviewKeys.LAST_SIGN_IN_MS] = now
            },
        )
        val state =
            AccountState.SignedIn(
                uid = "play-preview-user",
                displayName = displayName,
                email = email,
                provider = provider,
                isPreviewSession = true,
            )
        _accountState.value = state
        return Result.success(state)
    }

    private suspend fun clearPreviewStore() {
        previewStore.editValues(
            memoryUpdate = { it.clear() },
            prefsUpdate = { prefs ->
                prefs[PreviewKeys.SIGNED_IN] = false
                prefs.remove(PreviewKeys.DISPLAY_NAME)
                prefs.remove(PreviewKeys.EMAIL)
                prefs.remove(PreviewKeys.PROVIDER)
                prefs.remove(PreviewKeys.LAST_SIGN_IN_MS)
            },
        )
    }

    private fun readPreviewAccount(values: Map<String, Any>): AccountState.SignedIn {
        val name = (values[PreviewKeys.DISPLAY_NAME.name] as? String)?.ifBlank { null } ?: "SnapIndex Reader"
        val email = (values[PreviewKeys.EMAIL.name] as? String)?.ifBlank { null } ?: "preview@snapindex.app"
        val provider =
            (values[PreviewKeys.PROVIDER.name] as? String)?.let { raw ->
                runCatching { AuthProvider.valueOf(raw) }.getOrNull()
            } ?: AuthProvider.LOCAL_PREVIEW
        return AccountState.SignedIn(
            uid = "play-preview-user",
            displayName = name,
            email = email,
            provider = provider,
            isPreviewSession = true,
        )
    }

    private fun mapFirebaseUser(
        user: FirebaseUser,
        fallbackProvider: AuthProvider = AuthProvider.GOOGLE_FIREBASE,
        overrideName: String? = null,
    ): AccountState.SignedIn {
        val provider = resolveProvider(user, fallbackProvider)
        val fallbackLabel =
            overrideName
                ?: user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "SnapIndex Reader"
        return AccountState.SignedIn(
            uid = user.uid,
            displayName = fallbackLabel,
            email = user.email.orEmpty(),
            provider = provider,
            isPreviewSession = false,
        )
    }

    private fun resolveProvider(
        user: FirebaseUser,
        fallback: AuthProvider = AuthProvider.EMAIL_FIREBASE,
    ): AuthProvider = when {
        user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } -> AuthProvider.GOOGLE_FIREBASE
        user.providerData.any { it.providerId == EmailAuthProvider.PROVIDER_ID } -> AuthProvider.EMAIL_FIREBASE
        else -> fallback
    }

    private fun validateCredentials(
        email: String,
        password: String,
        requireLength: Boolean,
    ): String? = when {
        !EMAIL_PATTERN.matches(email) -> "Please enter a valid email address."
        password.isBlank() -> "Please enter your password."
        requireLength && password.length < MIN_PASSWORD_LENGTH -> "Password must be at least 6 characters."
        else -> null
    }

    private object PreviewKeys {
        val SIGNED_IN = booleanPreferencesKey("play_preview_signed_in")
        val DISPLAY_NAME = stringPreferencesKey("play_preview_name")
        val EMAIL = stringPreferencesKey("play_preview_email")
        val PROVIDER = stringPreferencesKey("play_preview_provider")
        val LAST_SIGN_IN_MS = longPreferencesKey("play_preview_last_sign_in_ms")
    }

    private companion object {
        const val RECENT_LOGIN_WINDOW_MS = 4 * 60 * 1000L
        const val MIN_PASSWORD_LENGTH = 6
        const val MAX_NAME_LEN = 64
        val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}
