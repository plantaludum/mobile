package org.plantaludum.mobileapp.features.`quiz-create`.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.features.`quiz-create`.domain.MIN_SPECIES
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_action_cancel
import plantaludum.shared.generated.resources.create_action_publish
import plantaludum.shared.generated.resources.create_error_auth
import plantaludum.shared.generated.resources.create_error_network
import plantaludum.shared.generated.resources.create_error_server
import plantaludum.shared.generated.resources.create_error_validation
import plantaludum.shared.generated.resources.create_name_label
import plantaludum.shared.generated.resources.create_publishing
import plantaludum.shared.generated.resources.create_screen_title
import plantaludum.shared.generated.resources.create_species_add
import plantaludum.shared.generated.resources.create_species_min_hint
import plantaludum.shared.generated.resources.create_species_title
import plantaludum.shared.generated.resources.create_visibility_private
import plantaludum.shared.generated.resources.create_visibility_private_desc
import plantaludum.shared.generated.resources.create_visibility_public
import plantaludum.shared.generated.resources.create_visibility_public_desc
import plantaludum.shared.generated.resources.create_visibility_title
import plantaludum.shared.generated.resources.detail_coming_soon
import plantaludum.shared.generated.resources.detail_species_count
import plantaludum.shared.generated.resources.favorites_cd_back

@Composable
fun CreateQuizScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onCreated: (quizId: String) -> Unit = {},
    viewModel: CreateQuizViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                CreateQuizEvent.ShowComingSoon -> snackbarHostState.showSnackbar(getString(Res.string.detail_coming_soon))
                is CreateQuizEvent.Created -> onCreated(event.quizId)
            }
        }
    }
    CreateQuizScreen(
        state = state,
        onAction = { action -> if (action == CreateQuizAction.OnBack) onBack() else viewModel.onAction(action) },
        snackbarHostState = snackbarHostState,
        contentPadding = contentPadding,
    )
}

/**
 * Quiz creation form (Figma `469:6116`). Deviations from the mockup are deliberate (spec
 * 007-creer-quiz): no "Friends" visibility, Private by default, no trailing close icon, and a
 * species summary instead of the species list until the species selection (PLANT-35) exists.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateQuizScreen(
    state: CreateQuizState,
    onAction: (CreateQuizAction) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    contentPadding: PaddingValues = PaddingValues(),
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().padding(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.create_screen_title)) },
                navigationIcon = {
                    IconButton(onClick = { onAction(CreateQuizAction.OnBack) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.favorites_cd_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = { onAction(CreateQuizAction.OnNameChange(it)) },
                    label = { Text(stringResource(Res.string.create_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                VisibilitySection(state.visibility) { onAction(CreateQuizAction.OnVisibilityChange(it)) }
                SpeciesSection(state.taxonIds.size) { onAction(CreateQuizAction.OnAddSpeciesClick) }
            }
            BottomActions(state, onAction)
        }
    }
}

@Composable
private fun SectionTitle(text: StringResource) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun VisibilitySection(selected: QuizVisibilityChoice, onSelect: (QuizVisibilityChoice) -> Unit) {
    Column {
        SectionTitle(Res.string.create_visibility_title)
        Column(Modifier.selectableGroup()) {
            QuizVisibilityChoice.entries.forEach { choice ->
                VisibilityRow(choice, selected = choice == selected, onClick = { onSelect(choice) })
            }
        }
    }
}

@Composable
private fun VisibilityRow(choice: QuizVisibilityChoice, selected: Boolean, onClick: () -> Unit) {
    val (label, description) = when (choice) {
        QuizVisibilityChoice.Public -> Res.string.create_visibility_public to Res.string.create_visibility_public_desc
        QuizVisibilityChoice.Private -> Res.string.create_visibility_private to Res.string.create_visibility_private_desc
    }
    // The whole row is the radio button, so that TalkBack reads the label, the description and
    // the selected state as one control.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SpeciesSection(count: Int, onAddSpecies: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(Res.string.create_species_title)
        Text(
            pluralStringResource(Res.plurals.detail_species_count, count, count),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = onAddSpecies) {
            Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.create_species_add))
        }
    }
}

@Composable
private fun BottomActions(state: CreateQuizState, onAction: (CreateQuizAction) -> Unit) {
    val hint = if (state.hasEnoughSpecies) null else stringResource(Res.string.create_species_min_hint, MIN_SPECIES)
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.error?.let { error ->
            Text(
                stringResource(error.message()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        hint?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(
            onClick = { onAction(CreateQuizAction.OnSubmit) },
            enabled = state.canSubmit,
            // A disabled button gives no reason by itself, so the hint is read with it.
            modifier = Modifier.fillMaxWidth().semantics { hint?.let { stateDescription = it } },
        ) {
            if (state.isSubmitting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.create_publishing))
            } else {
                Text(stringResource(Res.string.create_action_publish))
            }
        }
        // Leaving during the request would hide its outcome; the quiz could be created unseen.
        OutlinedButton(
            onClick = { onAction(CreateQuizAction.OnBack) },
            enabled = !state.isSubmitting,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(Res.string.create_action_cancel))
        }
        Spacer(Modifier.height(4.dp))
    }
}

private fun QuizCreateError.message(): StringResource = when (this) {
    QuizCreateError.Network -> Res.string.create_error_network
    QuizCreateError.Server, QuizCreateError.Unknown -> Res.string.create_error_server
    QuizCreateError.Validation -> Res.string.create_error_validation
    QuizCreateError.Auth -> Res.string.create_error_auth
}
