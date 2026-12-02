package io.appfactory.snapindex.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.BuildConfig
import io.appfactory.snapindex.platform.DistributionInfo

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LogoutConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text("Log out of cloud sync?") },
        text = {
            Text(
                "Your local screenshots, OCR index, and Private Vault remain safely on this device. " +
                    "Cloud sync will pause until you sign in again.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Log Out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountStepOneDialog(onContinue: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text("Delete cloud account?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "This permanently deletes your SnapIndex cloud account and any synced cloud backups " +
                        "stored under your user profile.",
                )
                Text(
                    "Your local device screenshots and on-device index are never deleted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onContinue,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Keep Account")
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DeleteAccountStepTwoDialog(email: String, onConfirmDelete: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text("Confirm permanent deletion") },
        text = {
            Text(
                "Cloud data and sign-in credentials for ${email.ifBlank { "this account" }} will be " +
                    "permanently erased and cannot be recovered. You may be asked to verify your sign-in " +
                    "before deletion completes.",
            )
        },
        confirmButton = {
            OutlinedButton(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Delete Forever")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ClearCacheConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text("Clear thumbnail cache?") },
        text = {
            Text(
                "Frees temporary decoded thumbnail cache files. Your indexed screenshots, OCR text, and " +
                    "original image files are never affected.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Clear Cache")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel")
            }
        },
    )
}

internal object SettingsIntentActions {
    private const val FEEDBACK_EMAIL = "maanindersinghsidhu@gmail.com"
    private const val STORE_WEB_URL = "https://play.google.com/store/apps/details?id=io.appfactory.snapindex"
    private const val GITHUB_REPO_URL = "https://github.com/maansinghsidhu/snapindex-screenshot-vault"

    fun openStoreListing(context: Context): String? {
        val primaryUri =
            if (DistributionInfo.IS_FOSS) {
                Uri.parse(GITHUB_REPO_URL)
            } else {
                Uri.parse("market://details?id=io.appfactory.snapindex")
            }
        val intent = Intent(Intent.ACTION_VIEW, primaryUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            null
        }.getOrElse {
            runCatching {
                val fallback =
                    Intent(Intent.ACTION_VIEW, Uri.parse(STORE_WEB_URL))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                null
            }.getOrElse { "Unable to open browser or store on this device." }
        }
    }

    fun shareSnapIndex(context: Context): String? {
        val url = if (DistributionInfo.IS_FOSS) GITHUB_REPO_URL else STORE_WEB_URL
        val text = "Find receipts, 2FA codes & boarding passes in your screenshots offline with SnapIndex: $url"
        val send =
            Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "SnapIndex: Screenshot Search")
                .putExtra(Intent.EXTRA_TEXT, text)
        return runCatching {
            val chooser = Intent.createChooser(send, "Share SnapIndex").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            null
        }.getOrElse { "Unable to open share sheet on this device." }
    }

    fun sendFeedback(context: Context): String {
        val subject = Uri.encode("SnapIndex ${BuildConfig.VERSION_NAME} Feedback (${DistributionInfo.CHANNEL})")
        val mail =
            Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$FEEDBACK_EMAIL?subject=$subject"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(mail)
            "Opening email composer for feedback"
        }.getOrElse {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Support Email", FEEDBACK_EMAIL))
            "Feedback email copied: $FEEDBACK_EMAIL"
        }
    }
}
