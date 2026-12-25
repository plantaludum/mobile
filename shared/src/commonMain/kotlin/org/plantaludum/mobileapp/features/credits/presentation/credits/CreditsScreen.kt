package org.plantaludum.mobileapp.features.credits.presentation.credits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.HeartHandshake
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Package
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.credits.presentation.components.CreditsScaffold
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsEntry
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroup
import org.plantaludum.mobileapp.features.settings.presentation.components.SettingsGroupShape
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.credits_acknowledgements
import plantaludum.shared.generated.resources.credits_acknowledgements_line
import plantaludum.shared.generated.resources.credits_libraries
import plantaludum.shared.generated.resources.credits_libraries_line
import plantaludum.shared.generated.resources.credits_photos
import plantaludum.shared.generated.resources.credits_photos_line
import plantaludum.shared.generated.resources.credits_statement
import plantaludum.shared.generated.resources.credits_title

internal const val CREDITS_STATEMENT_TAG = "credits-statement"
internal const val CREDITS_PHOTOS_TAG = "credits-photos"
internal const val CREDITS_LIBRARIES_TAG = "credits-libraries"
internal const val CREDITS_ACKNOWLEDGEMENTS_TAG = "credits-acknowledgements"

/**
 * Credits of the app, the same for a guest and for a signed-in user. The screen shows fixed
 * texts only, so it has neither a state nor a view model: every action is a navigation.
 */
@Composable
fun CreditsScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onOpenPhotoCredits: () -> Unit = {},
    onOpenLibraries: () -> Unit = {},
    onOpenAcknowledgements: () -> Unit = {},
) {
    CreditsScreen(
        onAction = { action ->
            when (action) {
                CreditsAction.OnBackClick -> onBack()
                CreditsAction.OnPhotoCreditsClick -> onOpenPhotoCredits()
                CreditsAction.OnLibrariesClick -> onOpenLibraries()
                CreditsAction.OnAcknowledgementsClick -> onOpenAcknowledgements()
            }
        },
        contentPadding = contentPadding,
    )
}

/** Credits screen (Figma `1328:7868`). */
@Composable
fun CreditsScreen(
    onAction: (CreditsAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    CreditsScaffold(
        title = stringResource(Res.string.credits_title),
        onBack = { onAction(CreditsAction.OnBackClick) },
        contentPadding = contentPadding,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Statement()
            SettingsGroup {
                SettingsEntry(
                    icon = Lucide.Image,
                    title = stringResource(Res.string.credits_photos),
                    line = stringResource(Res.string.credits_photos_line),
                    onClick = { onAction(CreditsAction.OnPhotoCreditsClick) },
                    trailingIcon = Lucide.ChevronRight,
                    modifier = Modifier.testTag(CREDITS_PHOTOS_TAG),
                )
                SettingsEntry(
                    icon = Lucide.Package,
                    title = stringResource(Res.string.credits_libraries),
                    line = stringResource(Res.string.credits_libraries_line),
                    onClick = { onAction(CreditsAction.OnLibrariesClick) },
                    trailingIcon = Lucide.ChevronRight,
                    modifier = Modifier.testTag(CREDITS_LIBRARIES_TAG),
                )
                SettingsEntry(
                    icon = Lucide.HeartHandshake,
                    title = stringResource(Res.string.credits_acknowledgements),
                    line = stringResource(Res.string.credits_acknowledgements_line),
                    onClick = { onAction(CreditsAction.OnAcknowledgementsClick) },
                    trailingIcon = Lucide.ChevronRight,
                    modifier = Modifier.testTag(CREDITS_ACKNOWLEDGEMENTS_TAG),
                )
            }
        }
    }
}

/** How the code was written. It is a text, not an entry: it has no click action. */
@Composable
private fun Statement() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(SettingsGroupShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .testTag(CREDITS_STATEMENT_TAG)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(Lucide.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        Text(
            text = stringResource(Res.string.credits_statement),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Preview
@Composable
private fun CreditsPreview() {
    PlantaludumTheme { CreditsScreen(onAction = {}) }
}

@Preview(locale = "fr")
@Composable
private fun CreditsFrenchPreview() = CreditsPreview()
