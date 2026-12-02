package org.plantaludum.mobileapp.features.explore.presentation.filters

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.filters_reset

/**
 * One-tap "Reset" shown outside the sheet while a non-default choice is active (FR-006).
 *
 * Kept in the top app bar on Explorer so it stays reachable while scrolling.
 */
@Composable
fun QuizFilterResetAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Text(stringResource(Res.string.filters_reset))
    }
}
