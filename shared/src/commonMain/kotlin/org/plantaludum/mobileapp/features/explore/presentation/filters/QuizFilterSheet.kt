package org.plantaludum.mobileapp.features.explore.presentation.filters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import plantaludum.shared.generated.resources.filters_apply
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
 * Each section is a single-choice radio group (announced and navigable as such). The choices are
 * **deferred**: [filters] is the pending draft, [onApply] commits it, [onReset] restores the tab
 * defaults in the draft, and [onDismiss] discards everything. The action row follows the design
 * (`841:4265`): an outline "Reset" and a primary "Apply", equal width, pill-shaped, 48 dp high.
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
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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

            FilterActions(
                onReset = onReset,
                onApply = onApply,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * Design `841:4265`: "Réinitialiser" (outline) + "Appliquer" (primary), 10 dp apart, each half of
 * the row and 48 dp high. Material 3 small round buttons map to pill-shaped Compose buttons.
 */
@Composable
private fun FilterActions(
    onReset: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onReset,
            shape = RoundedCornerShape(percent = 50),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
        ) {
            Text(stringResource(Res.string.filters_reset))
        }
        Button(
            onClick = onApply,
            shape = RoundedCornerShape(percent = 50),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
        ) {
            Text(stringResource(Res.string.filters_apply))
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
