package org.plantaludum.mobileapp.features.credits.data

import org.jetbrains.compose.resources.StringResource
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.acknowledgements_botascopia
import plantaludum.shared.generated.resources.acknowledgements_modulith

/**
 * A project that Plantaludum builds on. Its name, its author and its licence stay in their
 * original language; [sentence] says what Plantaludum owes to it, in the language of the device.
 */
data class CreditedProject(
    val name: String,
    val author: String,
    val url: String,
    /** The name of its licence, or null when it has none. */
    val license: String?,
    val sentence: StringResource,
)

/** The projects listed on the Acknowledgements page, in the order shown. */
internal val CREDITED_PROJECTS: List<CreditedProject> = listOf(
    CreditedProject(
        name = "modulith",
        author = "edreyer",
        url = "https://github.com/edreyer/modulith",
        license = "MIT",
        sentence = Res.string.acknowledgements_modulith,
    ),
    CreditedProject(
        name = "Botascopia",
        author = "Botascopia",
        url = "https://botascopia.inria.fr",
        license = null,
        sentence = Res.string.acknowledgements_botascopia,
    ),
)
