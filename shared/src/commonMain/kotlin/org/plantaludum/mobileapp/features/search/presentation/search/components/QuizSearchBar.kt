package org.plantaludum.mobileapp.features.search.presentation.search.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.ui.components.PlantaludumSearchBar
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.search_cd_bar
import plantaludum.shared.generated.resources.search_placeholder

/** The [PlantaludumSearchBar] of the search screen, with its own labels. */
@Composable
fun QuizSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
) {
    PlantaludumSearchBar(
        query = query,
        onQueryChange = onQueryChange,
        placeholder = stringResource(Res.string.search_placeholder),
        contentDescription = stringResource(Res.string.search_cd_bar),
        modifier = modifier,
        interactionSource = interactionSource,
    )
}

@Preview
@Composable
fun QuizSearchBarPreview() {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        QuizSearchBar(query = "", onQueryChange = {}, modifier = Modifier.fillMaxWidth())
        QuizSearchBar(query = "flore", onQueryChange = {}, modifier = Modifier.fillMaxWidth())
    }
}
