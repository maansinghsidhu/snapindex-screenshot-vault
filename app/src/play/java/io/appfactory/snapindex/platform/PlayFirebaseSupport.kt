package io.appfactory.snapindex.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import io.appfactory.snapindex.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private val Context.playPreviewAccountStore: DataStore<Preferences> by preferencesDataStore(
    name = "snapindex_play_account_preview",
)

private val Context.playCloudSyncStore: DataStore<Preferences> by preferencesDataStore(
    name = "snapindex_play_cloud_sync",
)

internal object PlayFirebaseEnv {
    fun isRobolectricHost(): Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    fun configuredTenantId(): String = BuildConfig.FIREBASE_TENANT_ID.trim()

    fun configuredFirestoreDbId(): String =
        BuildConfig.FIRESTORE_DATABASE_ID.trim().ifEmpty { "snapindex-screenshot-vault" }

    fun ensureFirebaseInitialized(context: Context): Boolean = when {
        isRobolectricHost() -> false
        FirebaseApp.getApps(context).isNotEmpty() -> true
        else ->
            try {
                FirebaseApp.initializeApp(context) != null
            } catch (_: IllegalStateException) {
                false
            }
    }

    fun isFirebaseAuthReady(context: Context): Boolean =
        configuredTenantId().isNotEmpty() && ensureFirebaseInitialized(context)

    fun resolveWebClientId(context: Context): String {
        val buildClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        return if (buildClientId.isNotEmpty()) {
            buildClientId
        } else {
            val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
            if (resId != 0) context.getString(resId).trim() else ""
        }
    }

    tailrec fun unwrapActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> unwrapActivity(context.baseContext)
        else -> null
    }

    suspend fun <T> awaitTask(task: Task<T>): T = suspendCancellableCoroutine { cont ->
        task
            .addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
            .addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
            .addOnCanceledListener { if (cont.isActive) cont.cancel() }
    }
}

internal object PlayAuthErrorMapper {
    fun map(error: Throwable): String = when (error) {
        is GetCredentialCancellationException -> "Google Sign-In was canceled."
        is NoCredentialException ->
            "No Google account is available on this device. Try Email Sign-In or continue offline."
        is GetCredentialException ->
            "Unable to sign in with Google right now. Try Email Sign-In or continue offline."
        is FirebaseAuthWeakPasswordException ->
            "Choose a stronger password with at least 6 characters."
        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Try signing in instead."
        is FirebaseAuthInvalidUserException ->
            "No SnapIndex account was found for that email address."
        is FirebaseAuthInvalidCredentialsException ->
            "That email or password didn't match. Please double-check and try again."
        is FirebaseAuthRecentLoginRequiredException ->
            "For your security, please verify your sign-in again before completing this change."
        is FirebaseAuthException -> mapAuthCode(error.errorCode)
        is FirebaseNetworkException ->
            "You appear to be offline. Reconnect to the internet or continue offline."
        is FirebaseTooManyRequestsException ->
            "Too many attempts right now. Please wait a minute and try again."
        is FirebaseFirestoreException -> mapFirestoreCode(error.code)
        is FirebaseException ->
            "Unable to reach cloud services right now. Your local screenshots remain safe."
        is IllegalArgumentException -> error.message ?: "Please check the entered fields and try again."
        else -> "Something went wrong while connecting to your account. Please try again."
    }

    private fun mapAuthCode(code: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
        "ERROR_USER_DISABLED" -> "This account has been disabled."
        "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in option is currently unavailable."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
        else -> "Unable to complete authentication. Please check your connection and try again."
    }

    private fun mapFirestoreCode(code: FirebaseFirestoreException.Code): String = when (code) {
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud sync is temporarily offline. Your local screenshot index is safe."
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Please sign in again to sync your account."
        else -> "Cloud sync couldn't finish right now. Please try again shortly."
    }
}

internal class PlayKeyValueStore(
    private val context: Context,
    private val useSyncStore: Boolean,
) {
    private val robolectricMemory = ConcurrentHashMap<String, Any>()

    suspend fun readSnapshot(): Map<String, Any> = if (PlayFirebaseEnv.isRobolectricHost()) {
        robolectricMemory.toMap()
    } else {
        val store = if (useSyncStore) context.playCloudSyncStore else context.playPreviewAccountStore
        val prefs =
            store.data
                .catch { err -> if (err is IOException) emit(emptyPreferences()) else throw err }
                .first()
        prefs.asMap().entries.associate { (k, v) -> k.name to v }
    }

    suspend fun editValues(
        memoryUpdate: (MutableMap<String, Any>) -> Unit,
        prefsUpdate: (MutablePreferences) -> Unit,
    ) {
        if (PlayFirebaseEnv.isRobolectricHost()) {
            memoryUpdate(robolectricMemory)
            return
        }
        val store = if (useSyncStore) context.playCloudSyncStore else context.playPreviewAccountStore
        try {
            store.edit(prefsUpdate)
        } catch (err: CancellationException) {
            throw err
        } catch (_: IOException) {
            // Non-fatal DataStore disk error guard
        } catch (_: IllegalStateException) {
            // Non-fatal closed DataStore guard
        }
    }
}
