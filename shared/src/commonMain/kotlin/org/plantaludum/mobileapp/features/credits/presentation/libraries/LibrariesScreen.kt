package org.plantaludum.mobileapp.features.credits.presentation.libraries

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.ui.components.ListLoading
import org.plantaludum.mobileapp.core.ui.components.ListMessage
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.domain.Library
import org.plantaludum.mobileapp.features.credits.presentation.components.CreditsScaffold
import org.plantaludum.mobileapp.features.credits.presentation.components.groupedEntryShape
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsEntry
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.credits_libraries
import plantaludum.shared.generated.resources.libraries_empty
import plantaludum.shared.generated.resources.libraries_error
import plantaludum.shared.generated.resources.libraries_loading
import plantaludum.shared.generated.resources.profile_retry

internal const val LIBRARIES_LIST_TAG = "libraries-list"

/** The tag of the entry of a library, by its identifier. */
internal fun libraryEntryTag(id: String) = "library-$id"

/** Libraries of the installed app, read from the list bundled with it: the page needs no network. */
@Composable
fun LibrariesScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onOpenLibrary: (id: String) -> Unit = {},
    viewModel: LibrariesViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LibrariesScreen(
        state = state,
        onAction = { action ->
            when (action) {
                LibrariesAction.OnBackClick -> onBack()
                is LibrariesAction.OnLibraryClick -> onOpenLibrary(action.id)
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
}

/**
 * Libraries page (Figma `1328:8552`). [listState] is saved with the destination, so the list is
 * shown again at the position it was left at when the detail of a library is closed.
 */
@Composable
fun LibrariesScreen(
    state: LibrariesState,
    onAction: (LibrariesAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    listState: LazyListState = rememberLazyListState(),
) {
    CreditsScaffold(
        title = stringResource(Res.string.credits_libraries),
        onBack = { onAction(LibrariesAction.OnBackClick) },
        contentPadding = contentPadding,
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        when {
            state.isLoading -> ListLoading(stringResource(Res.string.libraries_loading), modifier)
            state.hasFailed -> ListMessage(
                message = stringResource(Res.string.libraries_error),
                modifier = modifier,
                actionLabel = stringResource(Res.string.profile_retry),
                onAction = { onAction(LibrariesAction.OnRetryClick) },
            )
            state.libraries.isEmpty() -> ListMessage(stringResource(Res.string.libraries_empty), modifier)
            else -> LazyColumn(
                state = listState,
                modifier = modifier.fillMaxSize().testTag(LIBRARIES_LIST_TAG),
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                itemsIndexed(state.libraries, key = { _, library -> library.id }) { index, library ->
                    SettingsEntry(
                        icon = null,
                        title = library.name,
                        line = library.versionAndLicense(),
                        onClick = { onAction(LibrariesAction.OnLibraryClick(library.id)) },
                        trailingIcon = Lucide.ChevronRight,
                        modifier = Modifier.clip(groupedEntryShape(index, state.libraries.size)).testTag(libraryEntryTag(library.id)),
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun LibrariesPreview() {
    PlantaludumTheme {
        LibrariesScreen(
            state = LibrariesState(
                isLoading = false,
                libraries = listOf(
                    Library("net.openid:appauth", "AppAuth for Android", "0.11.1", "Apache License 2.0", null, null),
                    Library("io.ktor:ktor-client-core", "Ktor", "3.5.0", "Apache License 2.0", null, null),
                    Library("example:unlicensed", "No licence", "1.0.0", null, null, null),
                ),
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun LibrariesErrorPreview() {
    PlantaludumTheme { LibrariesScreen(state = LibrariesState(isLoading = false, hasFailed = true), onAction = {}) }
}
