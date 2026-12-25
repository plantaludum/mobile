package org.plantaludum.mobileapp.features.credits.presentation.`library-detail`

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.plantaludum.mobileapp.core.ui.components.ListLoading
import org.plantaludum.mobileapp.core.ui.components.ListMessage
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.domain.Library
import org.plantaludum.mobileapp.features.credits.presentation.components.CreditsScaffold
import org.plantaludum.mobileapp.features.credits.presentation.components.openInBrowser
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsEntry
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroup
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroupShape
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroupTitle
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.libraries_error
import plantaludum.shared.generated.resources.libraries_loading
import plantaludum.shared.generated.resources.library_licence
import plantaludum.shared.generated.resources.library_licence_text
import plantaludum.shared.generated.resources.library_missing
import plantaludum.shared.generated.resources.library_version
import plantaludum.shared.generated.resources.library_website
import plantaludum.shared.generated.resources.profile_retry

internal const val LIBRARY_VERSION_TAG = "library-version"
internal const val LIBRARY_LICENCE_TAG = "library-licence"
internal const val LIBRARY_WEBSITE_TAG = "library-website"
internal const val LIBRARY_LICENCE_TEXT_TAG = "library-licence-text"

/** Detail of one library of the installed app. The website opens in the browser, and the app stays on this page. */
@Composable
fun LibraryDetailScreenRoot(
    libraryId: String,
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    viewModel: LibraryDetailViewModel = koinViewModel(key = "library-$libraryId", parameters = { parametersOf(libraryId) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    LibraryDetailScreen(
        state = state,
        onAction = { action ->
            when (action) {
                LibraryDetailAction.OnBackClick -> onBack()
                is LibraryDetailAction.OnWebsiteClick -> uriHandler.openInBrowser(action.url)
                else -> viewModel.onAction(action)
            }
        },
        contentPadding = contentPadding,
    )
}

/** Detail of a library (Figma `1328:8880`). The names and the licence text are never translated. */
@Composable
fun LibraryDetailScreen(
    state: LibraryDetailState,
    onAction: (LibraryDetailAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    CreditsScaffold(
        title = state.library?.name.orEmpty(),
        onBack = { onAction(LibraryDetailAction.OnBackClick) },
        contentPadding = contentPadding,
    ) { innerPadding ->
        val modifier = Modifier.padding(innerPadding)
        val library = state.library
        when {
            state.isLoading -> ListLoading(stringResource(Res.string.libraries_loading), modifier)
            state.hasFailed -> ListMessage(
                message = stringResource(Res.string.libraries_error),
                modifier = modifier,
                actionLabel = stringResource(Res.string.profile_retry),
                onAction = { onAction(LibraryDetailAction.OnRetryClick) },
            )
            library == null -> ListMessage(stringResource(Res.string.library_missing), modifier)
            else -> LibraryContent(library, onAction, modifier)
        }
    }
}

@Composable
private fun LibraryContent(library: Library, onAction: (LibraryDetailAction) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (library.version != null || library.licenseName != null || library.website != null) {
            SettingsGroup {
                library.version?.let { version ->
                    SettingsEntry(
                        icon = null,
                        title = stringResource(Res.string.library_version),
                        line = version,
                        modifier = Modifier.testTag(LIBRARY_VERSION_TAG),
                    )
                }
                library.licenseName?.let { license ->
                    SettingsEntry(
                        icon = null,
                        title = stringResource(Res.string.library_licence),
                        line = license,
                        modifier = Modifier.testTag(LIBRARY_LICENCE_TAG),
                    )
                }
                library.website?.let { website ->
                    SettingsEntry(
                        icon = null,
                        title = stringResource(Res.string.library_website),
                        line = website.substringAfter("://").removeSuffix("/"),
                        onClick = { onAction(LibraryDetailAction.OnWebsiteClick(website)) },
                        trailingIcon = Lucide.ExternalLink,
                        modifier = Modifier.testTag(LIBRARY_WEBSITE_TAG),
                    )
                }
            }
        }
        library.licenseText?.let { text ->
            Column {
                SettingsGroupTitle(stringResource(Res.string.library_licence_text))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(SettingsGroupShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .testTag(LIBRARY_LICENCE_TEXT_TAG)
                        .padding(16.dp),
                )
            }
        }
    }
}

@Preview
@Composable
private fun LibraryDetailPreview() {
    PlantaludumTheme {
        LibraryDetailScreen(
            state = LibraryDetailState(
                isLoading = false,
                library = Library(
                    id = "swiftpm:AppAuth-iOS",
                    name = "AppAuth for iOS",
                    version = "3.0.0",
                    licenseName = "Apache License 2.0",
                    licenseText = "Apache License\nVersion 2.0, January 2004\nhttp://www.apache.org/licenses/",
                    website = "https://github.com/openid/AppAuth-iOS",
                ),
            ),
            onAction = {},
        )
    }
}

@Preview
@Composable
private fun LibraryDetailWithoutLicencePreview() {
    PlantaludumTheme {
        LibraryDetailScreen(
            state = LibraryDetailState(isLoading = false, library = Library("example:lib", "Example", "1.0.0", null, null, null)),
            onAction = {},
        )
    }
}
