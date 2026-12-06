package org.plantaludum.mobileapp.features.explore.presentation.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizSort
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.filters_origin_all
import plantaludum.shared.generated.resources.filters_origin_community
import plantaludum.shared.generated.resources.filters_origin_mine
import plantaludum.shared.generated.resources.filters_origin_official
import plantaludum.shared.generated.resources.filters_reset
import plantaludum.shared.generated.resources.filters_section_origin
import plantaludum.shared.generated.resources.filters_section_sort
import plantaludum.shared.generated.resources.filters_sort_newest
import plantaludum.shared.generated.resources.filters_sort_plant_count
import plantaludum.shared.generated.resources.filters_sort_popular
import plantaludum.shared.generated.resources.filters_sort_relevance
import plantaludum.shared.generated.resources.filters_title

/**
 * Bottom sheet holding the origin and sort choices of the Search tab.
 *
 * Each section is a single-choice radio group (announced and navigable as such). A choice applies
 * **in real time**: [onOriginChange]/[onSortChange] restart the search immediately and the sheet
 * stays open. The footer follows the design (`841:4265`): a single outline "Reset" button, full
 * width and 48 dp high, always visible — even with no active filter (user feedback 2026-12-05).
 *
 * The sheet opens fully expanded (`skipPartiallyExpanded = true`) so every section and the Reset
 * button are visible at once on a normal screen (user feedback 2026-12-06). A vertical scroll is
 * kept only as a safety net for very short screens; it never engages when the content fits.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizFilterSheet(
    filters: QuizFilters,
    availableSorts: List<QuizSort>,
    canFilterMine: Boolean,
    onOriginChange: (QuizOrigin) -> Unit,
    onSortChange: (QuizSort) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(Res.string.filters_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )

            FilterSection(title = Res.string.filters_section_origin) {
                QuizFilters.availableOrigins(canFilterMine).forEach { origin ->
                    FilterOptionRow(
                        label = origin.label(),
                        selected = filters.origin == origin,
                        onClick = { onOriginChange(origin) },
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            FilterSection(title = Res.string.filters_section_sort) {
                availableSorts.forEach { sort ->
                    FilterOptionRow(
                        label = sort.label(),
                        selected = filters.sort == sort,
                        onClick = { onSortChange(sort) },
                    )
                }
            }

            // Design 841:4265, single outline action: always visible, full width, 48 dp, pill.
            OutlinedButton(
                onClick = onReset,
                shape = RoundedCornerShape(percent = 50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 24.dp),
            ) {
                Text(stringResource(Res.string.filters_reset))
            }
        }
    }
}

@Composable
private fun FilterSection(
    title: StringResource,
    options: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        Column(modifier = Modifier.selectableGroup()) { options() }
    }
}

@Composable
private fun FilterOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Localized label of an origin choice. */
@Composable
fun QuizOrigin.label(): String = stringResource(
    when (this) {
        QuizOrigin.ALL -> Res.string.filters_origin_all
        QuizOrigin.OFFICIAL -> Res.string.filters_origin_official
        QuizOrigin.COMMUNITY -> Res.string.filters_origin_community
        QuizOrigin.MINE -> Res.string.filters_origin_mine
    }
)

/** Localized label of a sort choice. */
@Composable
fun QuizSort.label(): String = stringResource(
    when (this) {
        QuizSort.NEWEST -> Res.string.filters_sort_newest
        QuizSort.RELEVANCE -> Res.string.filters_sort_relevance
        QuizSort.POPULAR -> Res.string.filters_sort_popular
        QuizSort.PLANT_COUNT -> Res.string.filters_sort_plant_count
    }
)
