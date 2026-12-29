package org.plantaludum.mobileapp.features.`quiz-create`.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Trash2
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.domain.PlantNames
import org.plantaludum.mobileapp.core.domain.plantNames
import org.plantaludum.mobileapp.core.ui.SystemBackHandler
import org.plantaludum.mobileapp.core.ui.components.LocalPlantNameDisplay
import org.plantaludum.mobileapp.core.ui.components.PLANT_SCIENTIFIC_NAME_TAG
import org.plantaludum.mobileapp.core.ui.components.PLANT_VERNACULAR_NAME_TAG
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.core.ui.components.SectionTitleDefaults
import org.plantaludum.mobileapp.core.ui.components.TonalTextField
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.explore.presentation.feed.ErrorState
import org.plantaludum.mobileapp.features.explore.presentation.feed.LoadingState
import org.plantaludum.mobileapp.features.explore.presentation.feed.MessageState
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.domain.EditableQuiz
import org.plantaludum.mobileapp.features.`quiz-create`.domain.MAX_SPECIES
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
import plantaludum.shared.generated.resources.create_species_max_reached
import plantaludum.shared.generated.resources.create_species_min_hint
import plantaludum.shared.generated.resources.create_species_remove
import plantaludum.shared.generated.resources.create_species_remove_confirm
import plantaludum.shared.generated.resources.create_species_remove_message
import plantaludum.shared.generated.resources.create_species_remove_title
import plantaludum.shared.generated.resources.create_species_title
import plantaludum.shared.generated.resources.create_visibility_private
import plantaludum.shared.generated.resources.create_visibility_private_desc
import plantaludum.shared.generated.resources.create_visibility_public
import plantaludum.shared.generated.resources.create_visibility_public_desc
import plantaludum.shared.generated.resources.create_visibility_title
import plantaludum.shared.generated.resources.detail_species_count
import plantaludum.shared.generated.resources.edit_action_save
import plantaludum.shared.generated.resources.edit_discard_confirm
import plantaludum.shared.generated.resources.edit_discard_dismiss
import plantaludum.shared.generated.resources.edit_discard_message
import plantaludum.shared.generated.resources.edit_discard_title
import plantaludum.shared.generated.resources.edit_error_auth
import plantaludum.shared.generated.resources.edit_error_not_found
import plantaludum.shared.generated.resources.edit_error_server
import plantaludum.shared.generated.resources.edit_load_error
import plantaludum.shared.generated.resources.edit_saving
import plantaludum.shared.generated.resources.edit_screen_title
import plantaludum.shared.generated.resources.detail_not_found
import plantaludum.shared.generated.resources.feed_error_network
import plantaludum.shared.generated.resources.favorites_cd_back

@Composable
fun CreateQuizScreenRoot(
    contentPadding: PaddingValues = PaddingValues(),
    onBack: () -> Unit = {},
    onCreated: (quizId: String) -> Unit = {},
    onSaved: () -> Unit = {},
    onAddSpecies: (excludedTaxonIds: List<String>, remainingSlots: Int) -> Unit = { _, _ -> },
    /** Saved state of this screen's navigation entry, where the species screen leaves its selection. */
    speciesResult: SavedStateHandle? = null,
    viewModel: CreateQuizViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CreateQuizEvent.OpenSpeciesSelect -> onAddSpecies(event.excludedTaxonIds, event.remainingSlots)
                is CreateQuizEvent.Created -> onCreated(event.quizId)
                CreateQuizEvent.Saved -> currentOnSaved()
                CreateQuizEvent.Close -> currentOnBack()
            }
        }
    }
    if (speciesResult != null) {
        val pending by speciesResult.getStateFlow<String?>(SpeciesSelectionResult.KEY, null).collectAsStateWithLifecycle()
        LaunchedEffect(pending) {
            val value = pending ?: return@LaunchedEffect
            // Removed before use, so that a recomposition or a restored state cannot add it twice.
            speciesResult.remove<String>(SpeciesSelectionResult.KEY)
            SpeciesSelectionResult.decode(value)?.let { viewModel.onAction(CreateQuizAction.OnSpeciesAdded(it)) }
        }
    }
    CreateQuizScreen(state = state, onAction = viewModel::onAction, contentPadding = contentPadding)
}

/**
 * Quiz form, in its creation or its edit mode (Figma `469:6116`, species list `52:4099`). Deviations from the mockup are
 * deliberate: no "Friends" visibility, Private by default, no trailing close
 * icon, and the "4 species minimum" hint while the draft has fewer species.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateQuizScreen(
    state: CreateQuizState,
    onAction: (CreateQuizAction) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    // Without a change to lose, the system back keeps its own behavior and animation.
    SystemBackHandler(enabled = state.isDirty) { onAction(CreateQuizAction.OnBack) }
    Scaffold(
        // contentPadding holds the system bottom inset, because the shell shows no navigation bar here.
        // Consuming it keeps imePadding from adding that height again when the keyboard opens.
        modifier = Modifier.fillMaxSize().padding(contentPadding).consumeWindowInsets(contentPadding),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            when (state.mode) {
                                QuizFormMode.Create -> Res.string.create_screen_title
                                QuizFormMode.Edit -> Res.string.edit_screen_title
                            },
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onAction(CreateQuizAction.OnBack) }) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(Res.string.favorites_cd_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        when (state.load) {
            QuizFormLoad.Ready -> QuizForm(state, onAction, Modifier.padding(innerPadding))
            QuizFormLoad.Loading -> Box(Modifier.padding(innerPadding)) { LoadingState() }
            is QuizFormLoad.Failed -> Box(Modifier.padding(innerPadding)) {
                ErrorState(stringResource(state.load.error.loadMessage())) { onAction(CreateQuizAction.OnRetryLoad) }
            }
            QuizFormLoad.NotFound -> Column(
                Modifier.fillMaxSize().padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.height(120.dp)) { MessageState(stringResource(Res.string.detail_not_found)) }
                Button(onClick = { onAction(CreateQuizAction.OnBack) }) { Text(stringResource(Res.string.favorites_cd_back)) }
            }
        }
        state.pendingRemoval?.let { species ->
            RemoveSpeciesDialog(
                species = species,
                onConfirm = { onAction(CreateQuizAction.OnSpeciesRemoved(species.taxonId)) },
                onDismiss = { onAction(CreateQuizAction.OnRemovalDismissed) },
            )
        }
        if (state.pendingDiscard) {
            DiscardDialog(
                onConfirm = { onAction(CreateQuizAction.OnDiscardConfirmed) },
                onDismiss = { onAction(CreateQuizAction.OnDiscardDismissed) },
            )
        }
    }
}

@Composable
private fun QuizForm(state: CreateQuizState, onAction: (CreateQuizAction) -> Unit, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    var actionBarHeight by remember { mutableStateOf(0.dp) }
    // The action bar is drawn over the scrolling content, so the content ends with room for it.
    Box(modifier.fillMaxSize().imePadding()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            TonalTextField(
                value = state.name,
                onValueChange = { onAction(CreateQuizAction.OnNameChange(it)) },
                label = { Text(stringResource(Res.string.create_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            VisibilitySection(state.visibility) { onAction(CreateQuizAction.OnVisibilityChange(it)) }
            SpeciesSection(
                species = state.species,
                canAdd = !state.isAtCapacity,
                onAddSpecies = { onAction(CreateQuizAction.OnAddSpeciesClick) },
                onRemove = { onAction(CreateQuizAction.OnRemoveSpeciesClick(it)) },
            )
            Spacer(Modifier.height(actionBarHeight))
        }
        ActionBar(
            state = state,
            onAction = onAction,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { actionBarHeight = with(density) { it.height.toDp() } },
        )
    }
}

@Composable
private fun VisibilitySection(selected: QuizVisibilityChoice, onSelect: (QuizVisibilityChoice) -> Unit) {
    Column {
        SectionTitle(stringResource(Res.string.create_visibility_title))
        Column(
            modifier = Modifier
                .selectableGroup()
                .clip(RoundedCornerShape(16.dp)),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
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
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            headlineColor = MaterialTheme.colorScheme.onSurface,
            supportingColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        headlineContent = { Text(stringResource(label), style = MaterialTheme.typography.bodyLarge) },
        supportingContent = { Text(stringResource(description), style = MaterialTheme.typography.bodyMedium) },
    )
}

@Composable
private fun SpeciesSection(
    species: List<DraftSpecies>,
    canAdd: Boolean,
    onAddSpecies: () -> Unit,
    onRemove: (taxonId: String) -> Unit,
) {
    val count = species.size
    Column {
        SectionTitle(
            title = stringResource(Res.string.create_species_title),
            trailing = {
                SectionTitleDefaults.TrailingText(pluralStringResource(Res.plurals.detail_species_count, count, count))
            },
        )
        if (count < MIN_SPECIES) {
            Text(
                stringResource(Res.string.create_species_min_hint, MIN_SPECIES),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(SectionTitleDefaults.ContentPadding),
            )
        }
        if (species.isNotEmpty()) {
            Column(
                modifier = Modifier.padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                species.forEach { item -> SpeciesRow(item, onRemove = { onRemove(item.taxonId) }) }
            }
        }
        if (!canAdd) {
            // A disabled button gives no reason by itself, so the cap is written out.
            Text(
                stringResource(Res.string.create_species_max_reached, MAX_SPECIES),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(SectionTitleDefaults.ContentPadding),
            )
        }
        TextButton(modifier = Modifier.fillMaxWidth(), enabled = canAdd, onClick = onAddSpecies) {
            Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(Res.string.create_species_add))
        }
    }
}

/** The names of [this] species as chosen in the settings. Its first name also names it in a label or a message. */
@Composable
private fun DraftSpecies.names(): PlantNames =
    plantNames(vernacularName, scientificNameFull, LocalPlantNameDisplay.current)
        ?: PlantNames(first = scientificNameFull, firstIsScientific = true)

@Composable
private fun SpeciesRow(species: DraftSpecies, onRemove: () -> Unit) {
    val names = species.names()
    val scientificName = names.second
    ListItem(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            headlineColor = MaterialTheme.colorScheme.onSurface,
            supportingColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        headlineContent = {
            Text(
                names.first,
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = if (names.firstIsScientific) FontStyle.Italic else FontStyle.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(if (names.firstIsScientific) PLANT_SCIENTIFIC_NAME_TAG else PLANT_VERNACULAR_NAME_TAG),
            )
        },
        supportingContent = if (scientificName != null) {
            {
                Text(
                    scientificName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag(PLANT_SCIENTIFIC_NAME_TAG),
                )
            }
        } else {
            null
        },
        trailingContent = {
            IconButton(onClick = onRemove) {
                Icon(Lucide.Trash2, contentDescription = stringResource(Res.string.create_species_remove, names.first))
            }
        },
    )
}

/** Removing a species asks first; "Remove" is destructive. */
@Composable
private fun RemoveSpeciesDialog(species: DraftSpecies, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.create_species_remove_title)) },
        text = { Text(stringResource(Res.string.create_species_remove_message, species.names().first)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(Res.string.create_species_remove_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.create_action_cancel)) }
        },
    )
}

@Composable
private fun DiscardDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.edit_discard_title)) },
        text = { Text(stringResource(Res.string.edit_discard_message)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(Res.string.edit_discard_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.edit_discard_dismiss)) }
        },
    )
}

/** "Create the quiz" or "Save", and "Cancel", on one row, on a gradient over the end of the form (Figma `469:6116`). */
@Composable
private fun ActionBar(state: CreateQuizState, onAction: (CreateQuizAction) -> Unit, modifier: Modifier = Modifier) {
    // The species section shows the hint; the disabled button also reads it, because a disabled
    // button gives no reason by itself.
    val disabledReason = if (state.hasEnoughSpecies) null else stringResource(Res.string.create_species_min_hint, MIN_SPECIES)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, MaterialTheme.colorScheme.surface),
                    startY = 1f,
                    endY = 100f,
                ),
            )
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.error?.let { error ->
            Text(
                stringResource(error.message(state.mode)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Button(
                onClick = { onAction(CreateQuizAction.OnSubmit) },
                enabled = state.canSubmit,
                modifier = Modifier.weight(1f).semantics { disabledReason?.let { stateDescription = it } },
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(if (state.mode == QuizFormMode.Edit) Res.string.edit_saving else Res.string.create_publishing),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        stringResource(if (state.mode == QuizFormMode.Edit) Res.string.edit_action_save else Res.string.create_action_publish),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            // Leaving during the request would hide its outcome; the quiz could be created unseen.
            OutlinedButton(
                onClick = { onAction(CreateQuizAction.OnBack) },
                enabled = !state.isSubmitting,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(Res.string.create_action_cancel), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun QuizCreateError.message(mode: QuizFormMode): StringResource {
    val isEdit = mode == QuizFormMode.Edit
    return when (this) {
        QuizCreateError.Network -> Res.string.create_error_network
        QuizCreateError.Server, QuizCreateError.Unknown -> if (isEdit) Res.string.edit_error_server else Res.string.create_error_server
        QuizCreateError.Validation -> Res.string.create_error_validation
        QuizCreateError.Auth -> if (isEdit) Res.string.edit_error_auth else Res.string.create_error_auth
        QuizCreateError.NotFound -> Res.string.edit_error_not_found
    }
}

private fun QuizCreateError.loadMessage(): StringResource =
    if (this == QuizCreateError.Network) Res.string.feed_error_network else Res.string.edit_load_error

@Preview
@Composable
private fun CreateQuizEmptyPreview() {
    PlantaludumTheme { CreateQuizScreen(CreateQuizState(), onAction = {}) }
}

@Preview
@Composable
private fun CreateQuizReadyPreview() {
    PlantaludumTheme {
        CreateQuizScreen(
            CreateQuizState(
                name = "Trees of the Jura",
                species = List(MIN_SPECIES) { DraftSpecies("$it", vernacularName = "Silver fir", scientificNameFull = "Abies alba Mill.") },
            ),
            onAction = {},
        )
    }
}

private val previewQuiz = EditableQuiz(
    name = "Trees of the Jura",
    visibility = QuizVisibilityChoice.Public,
    species = List(MIN_SPECIES) { DraftSpecies("$it", vernacularName = "Silver fir", scientificNameFull = "Abies alba Mill.") },
)

private val previewEdit = CreateQuizState(
    mode = QuizFormMode.Edit,
    original = previewQuiz,
    name = "Trees of the Alps",
    visibility = QuizVisibilityChoice.Public,
    species = previewQuiz.species,
)

@Preview
@Composable
private fun EditQuizPreview() {
    PlantaludumTheme { CreateQuizScreen(previewEdit, onAction = {}) }
}

@Preview(locale = "fr")
@Composable
private fun EditQuizDiscardPreview() {
    PlantaludumTheme { CreateQuizScreen(previewEdit.copy(pendingDiscard = true), onAction = {}) }
}
