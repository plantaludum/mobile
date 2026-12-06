package org.plantaludum.mobileapp.features.explore.presentation.filters

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.composables.icons.lucide.Filter
import com.composables.icons.lucide.ListFilter
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.filters_cd_active_count
import plantaludum.shared.generated.resources.filters_cd_button

/**
 * Filter entry point: a filter icon with a counted badge.
 *
 * The content description announces the current sort and the number of active choices, with the
 * count going through a plural resource ("1 actif" / "2 actifs") so screen readers never hear
 * "1 actifs". The badge itself is not announced separately (FR-015).
 */
@Composable
fun QuizFilterButton(
    activeCount: Int,
    sortLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countLabel = pluralStringResource(
        Res.plurals.filters_cd_active_count,
        activeCount,
        activeCount,
    )
    val contentDescription = stringResource(
        Res.string.filters_cd_button,
        sortLabel,
        countLabel,
    )
    IconButton(onClick = onClick, modifier = modifier) {
        BadgedBox(
            badge = {
                if (activeCount > 0) {
                    Badge { Text(activeCount.toString()) }
                }
            },
        ) {
            Icon(imageVector = Lucide.ListFilter, contentDescription = contentDescription)
        }
    }
}
