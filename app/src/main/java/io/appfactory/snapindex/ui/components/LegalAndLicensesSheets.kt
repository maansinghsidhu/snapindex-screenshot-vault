package io.appfactory.snapindex.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.platform.DistributionInfo
import io.appfactory.snapindex.ui.theme.StampMonoStyle

enum class LegalDocKind {
    PRIVACY_POLICY,
    TERMS_OF_SERVICE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentSheet(
    kind: LegalDocKind,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        val title =
            when (kind) {
                LegalDocKind.PRIVACY_POLICY -> "Privacy Policy"
                LegalDocKind.TERMS_OF_SERVICE -> "Terms of Service"
            }
        val sections =
            when (kind) {
                LegalDocKind.PRIVACY_POLICY -> privacySections()
                LegalDocKind.TERMS_OF_SERVICE -> termsSections()
            }
        SheetBody(
            stamp = "SNAPINDEX · ${DistributionInfo.CHANNEL.uppercase()}",
            title = title,
            sections = sections,
            onDismiss = onDismiss,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenSourceLicensesSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        SheetBody(
            stamp = "APACHE-2.0 & SIL OFL 1.1",
            title = "Open-Source Licenses",
            sections = licenseSections(),
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun SheetBody(
    stamp: String,
    title: String,
    sections: List<Pair<String, String>>,
    onDismiss: () -> Unit,
) {
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .semantics { testTagsAsResourceId = true }
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stamp, style = StampMonoStyle, color = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.headlineSmall)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Filled.Close, contentDescription = "Close $title")
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        sections.forEach { (heading, body) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(heading, style = MaterialTheme.typography.titleMedium)
                    Text(
                        body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("Done")
        }
    }
}

private fun privacySections(): List<Pair<String, String>> = listOf(
    "On-Device Screenshot Processing" to
        "All OCR text extraction, QR decoding, semantic concept indexing, receipt parsing, and smart chip " +
        "detection execute locally on your phone. Your original screenshot image files are never uploaded.",
    "Strictly Scoped Media Access" to
        "SnapIndex reads only your Screenshots collection (or images you explicitly share into the app). " +
        "Your personal camera roll and unrelated folders are never scanned.",
    "Account & Cloud Sync (${if (DistributionInfo.IS_FOSS) "FOSS Offline Edition" else "Google Play Edition"})" to
        if (DistributionInfo.IS_FOSS) {
            "The FOSS edition has zero internet permission, zero analytics, and zero third-party SDKs. " +
                "Backups happen exclusively via local JSON export files that you control."
        } else {
            "Sign-In is 100% optional. If you sign in with Google or Email/Password and tap Sync Now, only " +
                "your text index metadata and app preferences are stored in your private, tenant-isolated " +
                "Firestore user space. You can log out or permanently delete your cloud account at any time."
        },
    "Local Vault Security" to
        "Screenshots placed in Private Vault require biometric or device credential authentication to view " +
        "and automatically enable Android screen capture protection (FLAG_SECURE) while unlocked.",
)

private fun termsSections(): List<Pair<String, String>> = listOf(
    "License & Ownership" to
        "SnapIndex is open-source software licensed under the Apache License 2.0. You retain full ownership " +
        "and control of your screenshots, extracted text, exports, and backups.",
    "Local & Cloud Availability" to
        "Core offline indexing, search, and entity chips are provided free of charge without mandatory " +
        "registration. Optional Pro tools and cloud sync features are provided as-is without warranty.",
    "Account Termination & Deletion" to
        "You may stop using cloud sync or delete your account at any time from Settings → Account. " +
        "Deleting your account permanently removes your cloud index backups and authentication record while " +
        "preserving your local device files.",
    "Contact" to
        "Questions or privacy requests can be sent anytime to maanindersinghsidhu@gmail.com.",
)

private fun licenseSections(): List<Pair<String, String>> = listOf(
    "SnapIndex Core (Apache-2.0)" to
        "Kotlin, AndroidX Core/Activity/Lifecycle, Jetpack Compose & Material 3, Room SQLite + FTS5, " +
        "DataStore Preferences, Jetpack Glance, WorkManager, and AndroidX Biometric.",
    "OCR & Barcode Engines" to
        if (DistributionInfo.IS_FOSS) {
            "Tesseract4Android (Apache-2.0) and ZXing Core (Apache-2.0) for 100% offline open-source recognition."
        } else {
            "Google ML Kit Text Recognition v2, Barcode Scanning, Credential Manager, and Firebase SDKs " +
                "(isolated strictly to the Play build flavor)."
        },
    "Bundled Open-Source Typography (SIL OFL 1.1)" to
        "Instrument Serif, Newsreader, IBM Plex Sans, and JetBrains Mono — bundled locally with zero " +
        "runtime font downloads.",
)
