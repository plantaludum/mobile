package org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.CloudOff
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.core.ui.components.LIST_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.components.ListLoading
import org.plantaludum.mobileapp.core.ui.components.NextPageFooter
import org.plantaludum.mobileapp.core.ui.components.OnNearEndOfList
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.domain.PhotoSource
import org.plantaludum.mobileapp.features.credits.presentation.components.CreditsScaffold
import org.plantaludum.mobileapp.features.credits.presentation.components.groupedEntryShape
import org.plantaludum.mobileapp.features.credits.presentation.components.openInBrowser
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsEntry
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroupShape
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.credits_photos
import plantaludum.shared.generated.resources.photo_credits_empty
import plantaludum.shared.generated.resources.photo_credits_error_connection
import plantaludum.shared.generated.resources.photo_credits_error_other
import plantaludum.shared.generated.resources.photo_credits_error_title
import plantaludum.shared.generated.resources.photo_credits_explanation_attribution
import plantaludum.shared.generated.resources.photo_credits_explanation_gbif
import plantaludum.shared.generated.resources.photo_credits_explanation_licences
import plantaludum.shared.generated.resources.photo_credits_gbif_line
import plantaludum.shared.generated.resources.photo_credits_loading
import plantaludum.shared.generated.resources.photo_credits_sources
import plantaludum.shared.generated.resources.photo_credits_untitled_source
import plantaludum.shared.generated.resources.profile_retry

internal const val GBIF_URL = "https://www.gbif.org"
internal const val GBIF_NAME = "GBIF.org"

internal const val PHOTO_CREDITS_LIST_TAG = "photo-credits-list"
internal const val PHOTO_CREDITS_EXPLANATION_TAG = "photo-credits-explanation"
internal const val PHOTO_CREDITS_GBIF_TAG = "photo-credits-gbif"
internal const val PHOTO_CREDITS_ERROR_TAG = "photo-credits-error"
internal const val PHOTO_CREDITS_EMPTY_TAG = "photo-credits-empty"

/** The tag of the entry of a source, by the key of its dataset. */
internal fun photoSourceTag(datasetKey: String) = "photo-source-$datasetKey"

/** "Photo credits and licences" page: a fixed explanation, then the sources that the server lists. */
@Composable
fun PhotoCreditsScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    viewModel: PhotoCreditsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    PhotoCreditsScreen(
        state = state,
        onAction = { action ->
            when (action) {
                PhotoCreditsAction.OnBackClick -> onBack()
                PhotoCreditsAction.OnGbifClick -> uriHandler.openInBrowser(GBIF_URL)
                is PhotoCreditsAction.OnSourceClick -> uriHandler.openInBrowser(action.url)
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
}

/**
 * Photo credits page (Figma `1328:8083`, and `1328:8371` when the sources cannot be loaded). The
 * explanation and the GBIF entry depend on no request: they are shown while the sources load and
 * when they fail.
 */
@Composable
fun PhotoCreditsScreen(
    state: PhotoCreditsState,
    onAction: (PhotoCreditsAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val listState = rememberLazyListState()
    OnNearEndOfList(listState) { onAction(PhotoCreditsAction.OnNearEnd) }

    CreditsScaffold(
        title = stringResource(Res.string.credits_photos),
        onBack = { onAction(PhotoCreditsAction.OnBackClick) },
        contentPadding = contentPadding,
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag(PHOTO_CREDITS_LIST_TAG),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
        ) {
            item(key = "explanation") { Explanation() }
            item(key = "gbif") {
                SettingsEntry(
                    icon = Lucide.Globe,
                    title = GBIF_NAME,
                    line = stringResource(Res.string.photo_credits_gbif_line),
                    onClick = { onAction(PhotoCreditsAction.OnGbifClick) },
                    trailingIcon = Lucide.ExternalLink,
                    modifier = Modifier.padding(top = 16.dp).clip(SettingsGroupShape).testTag(PHOTO_CREDITS_GBIF_TAG),
                )
            }
            item(key = "sources-title") {
                Text(
                    text = stringResource(Res.string.photo_credits_sources),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 8.dp, top = 20.dp, end = 8.dp, bottom = 12.dp),
                )
            }
            when {
                state.isLoading -> item(key = "loading") { ListLoading(stringResource(Res.string.photo_credits_loading)) }
                state.failure != null -> item(key = "error") {
                    SourcesError(state.failure, onRetry = { onAction(PhotoCreditsAction.OnRetryClick) })
                }
                state.hasNoSource -> item(key = "empty") {
                    Text(
                        text = stringResource(Res.string.photo_credits_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SettingsGroupShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 16.dp, vertical = 24.dp)
                            .testTag(PHOTO_CREDITS_EMPTY_TAG),
                    )
                }
                else -> {
                    itemsIndexed(state.sources, key = { _, source -> source.datasetKey }) { index, source ->
                        if (index > 0) Spacer(Modifier.height(2.dp))
                        SettingsEntry(
                            icon = null,
                            title = source.title ?: stringResource(Res.string.photo_credits_untitled_source, source.datasetKey),
                            line = source.publisherAndLicence(),
                            onClick = { onAction(PhotoCreditsAction.OnSourceClick(source.url)) },
                            trailingIcon = Lucide.ExternalLink,
                            modifier = Modifier.clip(groupedEntryShape(index, state.sources.size)).testTag(photoSourceTag(source.datasetKey)),
                        )
                    }
                    item(key = "next-page") {
                        NextPageFooter(
                            isLoading = state.isLoadingNextPage,
                            hasFailed = state.hasNextPageFailed,
                            onRetry = { onAction(PhotoCreditsAction.OnRetryNextPageClick) },
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Where the photos come from. It is a text, not an entry: it has no click action. */
@Composable
private fun Explanation() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SettingsGroupShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .testTag(PHOTO_CREDITS_EXPLANATION_TAG)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            Res.string.photo_credits_explanation_gbif,
            Res.string.photo_credits_explanation_licences,
            Res.string.photo_credits_explanation_attribution,
        ).forEach { paragraph ->
            Text(
                text = stringResource(paragraph),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** In place of the list when the first page cannot be loaded. */
@Composable
private fun SourcesError(failure: LoadFailure, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SettingsGroupShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .testTag(PHOTO_CREDITS_ERROR_TAG)
            .padding(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Lucide.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
        Text(
            text = stringResource(Res.string.photo_credits_error_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(
                when (failure) {
                    LoadFailure.NO_CONNECTION -> Res.string.photo_credits_error_connection
                    LoadFailure.OTHER -> Res.string.photo_credits_error_other
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(onClick = onRetry, modifier = Modifier.testTag(LIST_RETRY_TAG)) {
            Text(stringResource(Res.string.profile_retry))
        }
    }
}

@Preview
@Composable
private fun PhotoCreditsPreview() {
    PlantaludumTheme {
        PhotoCreditsScreen(
            state = PhotoCreditsState(
                isLoading = false,
                sources = listOf(
                    PhotoSource("50c9509d", "iNaturalist Research-grade Observations", "iNaturalist.org", "CC_BY_NC", "https://doi.org/10.15468/ab3s5x"),
                    PhotoSource("7a3679ef", "Pl@ntNet observations", "Pl@ntNet", "CC_BY", "https://doi.org/10.15468/gtebaa"),
                    PhotoSource("0096dfc0-9925-47ef-9700-9b77814295f1", null, null, null, "https://www.gbif.org/dataset/0096dfc0"),
                ),
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun PhotoCreditsOfflinePreview() {
    PlantaludumTheme {
        PhotoCreditsScreen(state = PhotoCreditsState(isLoading = false, failure = LoadFailure.NO_CONNECTION), onAction = {})
    }
}
