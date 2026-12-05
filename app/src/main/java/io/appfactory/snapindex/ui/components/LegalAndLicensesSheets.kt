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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.R
import io.appfactory.snapindex.platform.DistributionInfo
import io.appfactory.snapindex.ui.theme.StampMonoStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentSheet(kind: LegalDocKind, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        val title =
            stringResource(
                when (kind) {
                    LegalDocKind.PRIVACY_POLICY -> R.string.settings_btn_privacy_policy
                    LegalDocKind.TERMS_OF_SERVICE -> R.string.settings_btn_terms_service
                },
            )
        val sections =
            when (kind) {
                LegalDocKind.PRIVACY_POLICY -> privacySections()
                LegalDocKind.TERMS_OF_SERVICE -> termsSections()
            }
        SheetBody(
            stamp = stringResource(R.string.legal_stamp_format, DistributionInfo.CHANNEL.uppercase()),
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
            stamp = stringResource(R.string.legal_licenses_stamp),
            title = stringResource(R.string.settings_btn_licenses),
            sections = licenseSections(),
            onDismiss = onDismiss,
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun SheetBody(stamp: String, title: String, sections: List<Pair<String, String>>, onDismiss: () -> Unit) {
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
            IconButton(onClick = onDismiss, modifier = Modifier.testTag("btn_sheet_close")) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet_format, title),
                )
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
        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("btn_sheet_done"),
        ) {
            Text(stringResource(R.string.action_done))
        }
    }
}

@Composable
private fun privacySections(): List<Pair<String, String>> {
    val channelLabel =
        stringResource(if (DistributionInfo.IS_FOSS) R.string.legal_channel_foss else R.string.legal_channel_play)
    val channelBody =
        stringResource(
            if (DistributionInfo.IS_FOSS) {
                R.string.legal_privacy_sec3_foss_body
            } else {
                R.string.legal_privacy_sec3_play_body
            },
        )
    return listOf(
        stringResource(R.string.legal_privacy_sec1_title) to stringResource(R.string.legal_privacy_sec1_body),
        stringResource(R.string.legal_privacy_sec2_title) to stringResource(R.string.legal_privacy_sec2_body),
        stringResource(R.string.legal_privacy_sec3_title_format, channelLabel) to channelBody,
        stringResource(R.string.legal_privacy_sec4_title) to stringResource(R.string.legal_privacy_sec4_body),
    )
}

@Composable
private fun termsSections(): List<Pair<String, String>> = listOf(
    stringResource(R.string.legal_terms_sec1_title) to stringResource(R.string.legal_terms_sec1_body),
    stringResource(R.string.legal_terms_sec2_title) to stringResource(R.string.legal_terms_sec2_body),
    stringResource(R.string.legal_terms_sec3_title) to stringResource(R.string.legal_terms_sec3_body),
    stringResource(R.string.legal_terms_sec4_title) to stringResource(R.string.legal_terms_sec4_body),
)

@Composable
private fun licenseSections(): List<Pair<String, String>> = listOf(
    stringResource(R.string.legal_licenses_sec1_title) to stringResource(R.string.legal_licenses_sec1_body),
    stringResource(R.string.legal_licenses_sec2_title) to
        stringResource(
            if (DistributionInfo.IS_FOSS) {
                R.string.legal_licenses_sec2_foss_body
            } else {
                R.string.legal_licenses_sec2_play_body
            },
        ),
    stringResource(R.string.legal_licenses_sec3_title) to stringResource(R.string.legal_licenses_sec3_body),
)
