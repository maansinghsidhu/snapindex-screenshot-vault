package io.appfactory.snapindex.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.R
import io.appfactory.snapindex.domain.ScreenshotBucket
import io.appfactory.snapindex.ui.components.IndexCard
import io.appfactory.snapindex.ui.components.SwipeToArchive
import io.appfactory.snapindex.ui.theme.ElectricIndigo
import io.appfactory.snapindex.ui.theme.HighlighterMint
import io.appfactory.snapindex.ui.theme.StampMonoStyle

@Composable
fun DeckScreen(
    state: SnapUiState,
    vm: SnapIndexViewModel,
    searchFocus: FocusRequester,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            vm.refreshPermissionAndIndex()
        }
    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
            if (uris.isNotEmpty()) vm.importSharedBatch(uris)
        }
    val launchPhotoPicker = {
        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    val imagePermissions = screenshotPermissions()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            SearchHeader(state, vm, searchFocus)
        }
        if (!state.hasPermission) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                PermissionBanner(
                    demoEnabled = state.demoEnabled,
                    onGrant = { permission.launch(imagePermissions) },
                    onPickPhotos = launchPhotoPicker,
                )
            }
        }
        if (state.indexing.running) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                IndexingBanner(done = state.indexing.done, total = state.indexing.total)
            }
        }
        if (state.cards.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyDeckCard(
                    state = state,
                    onClearFilters = vm::clearFilters,
                    onEnableDemo = { vm.setDemoDeck(true) },
                    onGrant = { permission.launch(imagePermissions) },
                    onReindex = vm::refreshPermissionAndIndex,
                    onOpenTools = { vm.selectTab(Tab.TOOLS) },
                )
            }
        }
        itemsIndexed(state.cards, key = { _, e -> e.key }) { index, entity ->
            SwipeToArchive(onArchive = { vm.archive(entity.key) }) {
                IndexCard(
                    entity = entity,
                    index = index,
                    isPro = state.isPro,
                    semanticReasons = state.matchReasons[entity.key].orEmpty(),
                    onOpen = { vm.openCard(entity) },
                    onEntity = vm::onEntity,
                    onPin = { vm.pin(entity.key, !entity.pinned) },
                    onArchive = { vm.archive(entity.key) },
                    onVault = { vm.moveToVault(entity.key, true) },
                )
            }
        }
    }
}

private fun screenshotPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

@Composable
private fun SearchHeader(state: SnapUiState, vm: SnapIndexViewModel, searchFocus: FocusRequester) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.query,
            onValueChange = vm::setQuery,
            modifier = Modifier.fillMaxWidth().focusRequester(searchFocus).testTag("search_input"),
            singleLine = true,
            placeholder = {
                Text(
                    stringResource(
                        if (state.semanticMode) {
                            R.string.search_placeholder_semantic
                        } else {
                            R.string.search_placeholder_default
                        },
                    ),
                )
            },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { vm.setQuery("") }, modifier = Modifier.testTag("btn_clear_search")) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_clear_search))
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = MaterialTheme.shapes.extraLarge,
        )
        SemanticFilterRow(state = state, vm = vm)
        BucketFilterRow(state = state, vm = vm)
    }
}

@Composable
private fun SemanticFilterRow(state: SnapUiState, vm: SnapIndexViewModel) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterChip(
                selected = state.semanticMode && state.isPro,
                onClick = vm::toggleSemantic,
                modifier = Modifier.testTag("chip_semantic_search"),
                label = {
                    Text(
                        stringResource(
                            if (state.isPro) R.string.chip_semantic_search else R.string.chip_semantic_search_pro,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
            )
        }
        if (state.semanticMode && state.isPro && state.query.isBlank()) {
            val suggestions =
                listOf(
                    R.string.semantic_suggestion_sneakers,
                    R.string.semantic_suggestion_sushi,
                    R.string.semantic_suggestion_gate,
                )
            itemsIndexed(suggestions) { idx, suggestionRes ->
                val suggestion = stringResource(suggestionRes)
                AssistChip(
                    onClick = { vm.setQuery(suggestion) },
                    label = { Text(suggestion) },
                    modifier = Modifier.testTag("chip_semantic_$idx"),
                )
            }
        }
    }
}

@Composable
private fun BucketFilterRow(state: SnapUiState, vm: SnapIndexViewModel) {
    LazyRow(
        modifier = Modifier.edgeToEdgeBleed(16.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = state.bucket == null,
                onClick = { vm.selectBucket(null) },
                modifier = Modifier.testTag("chip_bucket_all"),
                label = { Text(stringResource(R.string.filter_all_count_format, state.allActive.size)) },
            )
        }
        items(ScreenshotBucket.entries.filter { it != ScreenshotBucket.OTHER }) { bucket ->
            FilterChip(
                selected = state.bucket == bucket,
                onClick = { vm.selectBucket(if (state.bucket == bucket) null else bucket) },
                modifier = Modifier.testTag("chip_bucket_${bucket.name.lowercase()}"),
                label = {
                    Text(
                        stringResource(
                            R.string.filter_bucket_count_format,
                            stringResource(bucket.labelRes),
                            state.bucketCounts[bucket] ?: 0,
                        ),
                    )
                },
            )
        }
    }
}

private fun Modifier.edgeToEdgeBleed(horizontalPadding: Dp): Modifier = layout { measurable, constraints ->
    val bleedPx = horizontalPadding.roundToPx()
    val widenedWidth =
        if (constraints.hasBoundedWidth) constraints.maxWidth + bleedPx * 2 else constraints.maxWidth
    val placeable = measurable.measure(constraints.copy(maxWidth = widenedWidth))
    layout(constraints.maxWidth, placeable.height) {
        placeable.placeRelative(-bleedPx, 0)
    }
}

@Composable
private fun IndexingBanner(done: Int, total: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.indexing_progress_format, done, total),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        if (total > 0) {
            LinearProgressIndicator(
                progress = { (done.toFloat() / total).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PermissionBanner(demoEnabled: Boolean, onGrant: () -> Unit, onPickPhotos: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(
                    if (demoEnabled) R.string.banner_demo_active else R.string.banner_access_needed,
                ),
                style = StampMonoStyle,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(R.string.banner_permission_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onGrant, modifier = Modifier.heightIn(min = 48.dp).testTag("btn_grant_permission")) {
                    Text(stringResource(R.string.action_index_screenshots))
                }
                OutlinedButton(
                    onClick = onPickPhotos,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("btn_pick_photos"),
                ) {
                    Text(stringResource(R.string.action_pick_screenshots))
                }
            }
        }
    }
}

@Composable
private fun EmptyDeckCard(
    state: SnapUiState,
    onClearFilters: () -> Unit,
    onEnableDemo: () -> Unit,
    onGrant: () -> Unit,
    onReindex: () -> Unit,
    onOpenTools: () -> Unit,
) {
    val hasFilter = state.query.isNotBlank() || state.bucket != null
    val hasHiddenCards = state.archived.isNotEmpty() || state.vaulted.isNotEmpty()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EmptyDeckIllustration(modifier = Modifier.size(64.dp))
            Text(
                stringResource(
                    if (hasFilter) R.string.empty_deck_title_filtered else R.string.empty_deck_title_clear,
                ),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                emptyDeckBody(state, hasHiddenCards),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            EmptyDeckAction(
                state = state,
                hasFilter = hasFilter,
                hasHiddenCards = hasHiddenCards,
                onClearFilters = onClearFilters,
                onEnableDemo = onEnableDemo,
                onGrant = onGrant,
                onReindex = onReindex,
                onOpenTools = onOpenTools,
            )
        }
    }
}

@Composable
private fun emptyDeckBody(state: SnapUiState, hasHiddenCards: Boolean): String = when {
    state.query.isNotBlank() -> stringResource(R.string.empty_deck_no_query_match_format, state.query)
    state.bucket != null ->
        stringResource(R.string.empty_deck_no_bucket_format, stringResource(state.bucket.labelRes))
    state.hasPermission && hasHiddenCards -> stringResource(R.string.empty_deck_all_hidden)
    state.hasPermission -> stringResource(R.string.empty_deck_no_screenshots)
    else -> stringResource(R.string.empty_deck_onboarding)
}

@Composable
private fun EmptyDeckAction(
    state: SnapUiState,
    hasFilter: Boolean,
    hasHiddenCards: Boolean,
    onClearFilters: () -> Unit,
    onEnableDemo: () -> Unit,
    onGrant: () -> Unit,
    onReindex: () -> Unit,
    onOpenTools: () -> Unit,
) {
    when {
        hasFilter ->
            OutlinedButton(
                onClick = onClearFilters,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_empty_action"),
            ) {
                Text(stringResource(R.string.action_clear_filters))
            }
        !state.demoEnabled ->
            Button(
                onClick = onEnableDemo,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_empty_action"),
            ) {
                Text(stringResource(R.string.action_load_demo_deck))
            }
        !state.hasPermission ->
            Button(
                onClick = onGrant,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_empty_action"),
            ) {
                Text(stringResource(R.string.action_index_screenshots))
            }
        hasHiddenCards ->
            OutlinedButton(
                onClick = onOpenTools,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_empty_action"),
            ) {
                Text(stringResource(R.string.action_open_tools_archive))
            }
        else ->
            OutlinedButton(
                onClick = onReindex,
                modifier = Modifier.heightIn(min = 48.dp).testTag("btn_empty_action"),
            ) {
                Text(stringResource(R.string.action_reindex_screenshots))
            }
    }
}

@Composable
private fun EmptyDeckIllustration(modifier: Modifier = Modifier) {
    val rule = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        drawRoundRect(
            color = ElectricIndigo.copy(alpha = 0.16f),
            topLeft = Offset(size.width * 0.14f, size.height * 0.08f),
            size = Size(size.width * 0.72f, size.height * 0.72f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawRoundRect(
            color = HighlighterMint.copy(alpha = 0.25f),
            topLeft = Offset(size.width * 0.08f, size.height * 0.2f),
            size = Size(size.width * 0.72f, size.height * 0.72f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawLine(
            color = rule,
            start = Offset(size.width * 0.2f, size.height * 0.45f),
            end = Offset(size.width * 0.68f, size.height * 0.45f),
            strokeWidth = 4f,
        )
        drawLine(
            color = rule,
            start = Offset(size.width * 0.2f, size.height * 0.62f),
            end = Offset(size.width * 0.56f, size.height * 0.62f),
            strokeWidth = 4f,
        )
    }
}
