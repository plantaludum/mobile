package org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CircleHelp
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Leaf
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.Type
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.plantaludum.mobileapp.core.ui.components.TonalTextField
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.components.AbandonGameDialog
import org.plantaludum.mobileapp.features.`quiz-play`.domain.MAX_PHOTOS_PER_QUESTION
import org.plantaludum.mobileapp.features.`quiz-play`.domain.MIN_PHOTOS_PER_QUESTION
import org.plantaludum.mobileapp.features.`quiz-play`.domain.MIN_PLANTS
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QUESTION_TIME_LIMIT
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.play_level_discovery
import plantaludum.shared.generated.resources.play_level_expert
import plantaludum.shared.generated.resources.play_level_intermediate
import plantaludum.shared.generated.resources.play_settings_left_out
import plantaludum.shared.generated.resources.play_settings_limit_description
import plantaludum.shared.generated.resources.play_settings_limit_label
import plantaludum.shared.generated.resources.play_settings_names_both
import plantaludum.shared.generated.resources.play_settings_names_common
import plantaludum.shared.generated.resources.play_settings_names_label
import plantaludum.shared.generated.resources.play_settings_names_scientific
import plantaludum.shared.generated.resources.play_settings_not_possible
import plantaludum.shared.generated.resources.play_settings_photos_label
import plantaludum.shared.generated.resources.play_settings_plants_label
import plantaludum.shared.generated.resources.play_settings_start
import plantaludum.shared.generated.resources.play_settings_tab_advanced
import plantaludum.shared.generated.resources.play_settings_tab_simple
import plantaludum.shared.generated.resources.play_summary_all_plants
import plantaludum.shared.generated.resources.play_result_limit
import plantaludum.shared.generated.resources.play_summary_names_common
import plantaludum.shared.generated.resources.play_summary_names_scientific
import plantaludum.shared.generated.resources.play_summary_photos_per_question
import plantaludum.shared.generated.resources.play_summary_plants
import plantaludum.shared.generated.resources.play_summary_questions
import plantaludum.shared.generated.resources.play_summary_up_to_questions
import plantaludum.shared.generated.resources.play_value_of_total

/**
 * Settings of a game, shown over the quiz detail or the Games screen. [photoCounts] gives the
 * number of photos of each species of the quiz, and can change while the sheet is open, when
 * photos arrive. [proposed] fills the sheet instead of the settings of the last game started.
 * [onStart] also gets the number of plants that the sheet announced for the game.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameSettingsSheet(
    photoCounts: List<Int>,
    onStart: (settings: GameSettings, announcedPlants: Int) -> Unit,
    onDismiss: () -> Unit,
    proposed: GameSettings? = null,
    viewModel: GameSettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel, proposed) { viewModel.onAction(GameSettingsAction.OnOpen(proposed)) }
    LaunchedEffect(viewModel, photoCounts) { viewModel.onAction(GameSettingsAction.OnQuizChange(photoCounts)) }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is GameSettingsEvent.StartGame -> onStart(event.settings, event.announcedPlants)
            }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        GameSettingsContent(state = state, onAction = viewModel::onAction)
    }
    if (state.isAbandonConfirmationOpen) {
        AbandonGameDialog(
            onKeep = { viewModel.onAction(GameSettingsAction.OnKeepGameInProgress) },
            onAbandon = { viewModel.onAction(GameSettingsAction.OnConfirmAbandon) },
        )
    }
}

/** Content of the settings sheet (Figma `1053:4910` and `1053:5091`). */
@Composable
fun GameSettingsContent(
    state: GameSettingsState,
    onAction: (GameSettingsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().navigationBarsPadding()) {
        PrimaryTabRow(
            selectedTabIndex = state.tab.ordinal,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            SettingsTab.entries.forEach { tab ->
                Tab(
                    selected = tab == state.tab,
                    onClick = { onAction(GameSettingsAction.OnTabSelect(tab)) },
                    text = { Text(stringResource(tab.label)) },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // The sheet keeps its height while the stored settings are read.
            Box(Modifier.fillMaxWidth().heightIn(min = 200.dp)) {
                if (state.isReady) {
                    when (state.tab) {
                        SettingsTab.SIMPLE -> Levels(state, onAction)
                        SettingsTab.ADVANCED -> AdvancedSettings(state, onAction)
                    }
                }
            }
            QuizNotice(state)
            Button(
                onClick = { onAction(GameSettingsAction.OnStart) },
                enabled = state.isReady && state.canPlay,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(Res.string.play_settings_start))
            }
        }
    }
}

private val SettingsTab.label: StringResource
    get() = when (this) {
        SettingsTab.SIMPLE -> Res.string.play_settings_tab_simple
        SettingsTab.ADVANCED -> Res.string.play_settings_tab_advanced
    }

internal val GameLevel.label: StringResource
    get() = when (this) {
        GameLevel.DISCOVERY -> Res.string.play_level_discovery
        GameLevel.INTERMEDIATE -> Res.string.play_level_intermediate
        GameLevel.EXPERT -> Res.string.play_level_expert
    }

/** Plants left out and, below [MIN_PLANTS] playable plants, why the game cannot start. */
@Composable
private fun QuizNotice(state: GameSettingsState) {
    if (!state.isReady || (state.canPlay && state.plantsLeftOut == 0)) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (state.plantsLeftOut > 0) {
            Text(
                text = pluralStringResource(Res.plurals.play_settings_left_out, state.plantsLeftOut, state.plantsLeftOut),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (!state.canPlay) {
            Text(
                text = stringResource(Res.string.play_settings_not_possible, MIN_PLANTS),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Levels(state: GameSettingsState, onAction: (GameSettingsAction) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        GameLevel.entries.forEach { level ->
            val selected = level == state.level
            val content = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
            val detail = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (selected) 16.dp else 4.dp))
                    .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer)
                    .selectable(selected = selected, role = Role.RadioButton) { onAction(GameSettingsAction.OnLevelSelect(level)) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // The row carries the selection, so the button alone must not be a second target.
                RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(top = 2.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(level.label), style = MaterialTheme.typography.titleMedium, color = content)
                    levelSummaryLines(level, state.summary(level)).forEach { line ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(line.icon, contentDescription = null, tint = detail, modifier = Modifier.size(16.dp))
                            Text(line.text, style = MaterialTheme.typography.bodyMedium, color = detail)
                        }
                    }
                }
            }
        }
    }
}

internal data class SummaryLine(val icon: ImageVector, val text: String)

/**
 * What a level plays, one setting per line. The names and the time limit appear only when they
 * differ from both names and no limit. Expert gives no number of questions, as in the mockup: it
 * plays the whole quiz, whose size the detail already shows.
 */
@Composable
internal fun levelSummaryLines(level: GameLevel, summary: LevelSummary): List<SummaryLine> = listOfNotNull(
    SummaryLine(
        Lucide.Leaf,
        if (summary.playsWholeQuiz) stringResource(Res.string.play_summary_all_plants, summary.plants)
        else pluralStringResource(Res.plurals.play_summary_plants, summary.plants, summary.plants),
    ),
    when {
        level == GameLevel.EXPERT -> null
        summary.questionsAreAMaximum -> stringResource(Res.string.play_summary_up_to_questions, summary.questions)
        else -> pluralStringResource(Res.plurals.play_summary_questions, summary.questions, summary.questions)
    }?.let { SummaryLine(Lucide.CircleHelp, it) },
    SummaryLine(
        Lucide.Image,
        pluralStringResource(Res.plurals.play_summary_photos_per_question, summary.photosPerQuestion, summary.photosPerQuestion),
    ),
    when (summary.names) {
        NameDisplay.BOTH -> null
        NameDisplay.COMMON -> stringResource(Res.string.play_summary_names_common)
        NameDisplay.SCIENTIFIC -> stringResource(Res.string.play_summary_names_scientific)
    }?.let { SummaryLine(Lucide.Type, it) },
    if (summary.timeLimited) {
        SummaryLine(Lucide.Timer, stringResource(Res.string.play_result_limit, QUESTION_TIME_LIMIT.inWholeSeconds.toInt()))
    } else {
        null
    },
)

@Composable
private fun AdvancedSettings(state: GameSettingsState, onAction: (GameSettingsAction) -> Unit) {
    val rules = state.customRules
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        SliderSetting(
            label = stringResource(Res.string.play_settings_plants_label),
            value = rules.plantCount,
            min = MIN_PLANTS,
            max = maxOf(MIN_PLANTS, state.playablePlants),
            onChange = { onAction(GameSettingsAction.OnPlantCountChange(it)) },
        )
        SliderSetting(
            label = stringResource(Res.string.play_settings_photos_label),
            value = rules.photosPerQuestion,
            min = MIN_PHOTOS_PER_QUESTION,
            max = MAX_PHOTOS_PER_QUESTION,
            onChange = { onAction(GameSettingsAction.OnPhotosChange(it)) },
        )
        NamesSetting(rules.names, onChange = { onAction(GameSettingsAction.OnNamesChange(it)) })
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = rules.timeLimited, role = Role.Switch) { onAction(GameSettingsAction.OnTimeLimitChange(it)) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                SettingLabel(stringResource(Res.string.play_settings_limit_label))
                Text(
                    text = stringResource(Res.string.play_settings_limit_description, QUESTION_TIME_LIMIT.inWholeSeconds.toInt()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = rules.timeLimited, onCheckedChange = null)
        }
    }
}

/** A select field: three long labels do not fit side by side on a narrow phone, in French least of all. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NamesSetting(selected: NameDisplay, onChange: (NameDisplay) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        TonalTextField(
            value = stringResource(selected.label),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(stringResource(Res.string.play_settings_names_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            NameDisplay.entries.forEach { names ->
                DropdownMenuItem(
                    text = { Text(stringResource(names.label)) },
                    onClick = {
                        onChange(names)
                        expanded = false
                    },
                    trailingIcon = if (names == selected) {
                        { Icon(Lucide.Check, contentDescription = null) }
                    } else {
                        null
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun SettingLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = modifier)
}

private val NameDisplay.label: StringResource
    get() = when (this) {
        NameDisplay.BOTH -> Res.string.play_settings_names_both
        NameDisplay.COMMON -> Res.string.play_settings_names_common
        NameDisplay.SCIENTIFIC -> Res.string.play_settings_names_scientific
    }

/** A slider over whole numbers, with its value always written next to its label. */
@Composable
private fun SliderSetting(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    val valueText = stringResource(Res.string.play_value_of_total, value, max)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            SettingLabel(label, Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        val description = Modifier.semantics {
            contentDescription = label
            stateDescription = valueText
        }
        if (max > min) {
            val sliderState = remember(min, max) {
                SliderState(value.toFloat(), steps = max - min - 1, trackRange = min.toFloat()..max.toFloat())
            }
            sliderState.value = value.toFloat()
            Slider(
                state = sliderState,
                onValueChange = { onChange(it.toInt().coerceIn(min, max)) },
                modifier = description,
            )
        } else {
            // A single possible value: the slider stays, full and disabled, to show that nothing can be chosen.
            Slider(state = remember { SliderState(1f) }, onValueChange = {}, enabled = false, modifier = description)
        }
    }
}

@Preview
@Composable
private fun GameSettingsSimplePreview() {
    PlantaludumTheme {
        GameSettingsContent(
            state = GameSettingsState(isReady = true, photoCounts = List(10) { 3 }),
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow),
        )
    }
}

@Preview
@Composable
private fun GameSettingsSmallQuizPreview() {
    PlantaludumTheme {
        GameSettingsContent(
            state = GameSettingsState(isReady = true, photoCounts = listOf(3, 3, 1, 2, 3, 3, 0)),
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow),
        )
    }
}

@Preview
@Composable
private fun GameSettingsAdvancedPreview() {
    PlantaludumTheme {
        GameSettingsContent(
            state = GameSettingsState(
                isReady = true,
                tab = SettingsTab.ADVANCED,
                wantedCustom = GameRules(plantCount = 7, photosPerQuestion = 2, names = NameDisplay.BOTH, timeLimited = true),
                photoCounts = List(10) { 3 },
            ),
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow),
        )
    }
}

@Preview
@Composable
private fun GameSettingsNotPossiblePreview() {
    PlantaludumTheme {
        GameSettingsContent(
            state = GameSettingsState(isReady = true, photoCounts = listOf(3, 2, 1, 0, 0)),
            onAction = {},
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow),
        )
    }
}
