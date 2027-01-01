package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import org.jetbrains.compose.resources.stringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.species_cd_open_page

/**
 * Makes the element a button that opens the page of the species it shows. A screen reader
 * announces the texts of the element, then that a tap opens the species page.
 */
@Composable
fun Modifier.opensSpeciesPage(onClick: () -> Unit): Modifier =
    clickable(onClickLabel = stringResource(Res.string.species_cd_open_page), role = Role.Button, onClick = onClick)
