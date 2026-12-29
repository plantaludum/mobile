package org.plantaludum.mobileapp.core.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.runComposeUiTest
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.explore.presentation.feed.components.QuizSpeciesCard
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizScreen
import org.plantaludum.mobileapp.features.`quiz-create`.presentation.CreateQuizState
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailSpecies
import org.plantaludum.mobileapp.features.`quiz-detail`.presentation.components.SpeciesDetailCard
import org.plantaludum.mobileapp.features.`quiz-detail`.speciesObservation
import org.plantaludum.mobileapp.features.`species-select`.domain.SpeciesCandidate
import org.plantaludum.mobileapp.features.`species-select`.presentation.components.SpecieCard
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_species_remove
import plantaludum.shared.generated.resources.create_species_remove_message
import kotlin.test.Test
import kotlin.test.assertEquals

private const val VERNACULAR = "Coquelicot"
private const val SCIENTIFIC = "Papaver rhoeas L."
private const val OTHER_SCIENTIFIC = "Veronica persica Poir."

/** The line that a missing name leaves blank, so that the images of a list stay aligned. */
private const val BLANK = " "

/** The names drawn by each composable that names a plant outside a game, for each choice of the species names. */
@OptIn(ExperimentalTestApi::class)
class PlantNameDisplayUiTest {

    private fun namesTest(display: PlantNameDisplay?, content: @Composable () -> Unit, check: ComposeUiTest.() -> Unit) = runComposeUiTest {
        setContent {
            PlantaludumTheme {
                if (display == null) content() else CompositionLocalProvider(LocalPlantNameDisplay provides display, content = content)
            }
        }
        check()
    }

    private fun ComposeUiTest.textsTagged(tag: String): List<String> = onAllNodesWithTag(tag, useUnmergedTree = true)
        .fetchSemanticsNodes()
        .map { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString { it.text } }

    /** The names drawn upright, then the names drawn in italics. */
    private fun ComposeUiTest.names() = textsTagged(PLANT_VERNACULAR_NAME_TAG) to textsTagged(PLANT_SCIENTIFIC_NAME_TAG)

    private fun ComposeUiTest.described(description: String) =
        onAllNodesWithContentDescription(description, useUnmergedTree = true).fetchSemanticsNodes()

    private fun quizSpecies(vernacular: String?) = QuizSpecies(
        taxonId = "4QHKG", scientificName = SCIENTIFIC, vernacularName = vernacular, imageUrl = "https://example.org/1.jpg",
        attributionText = "Alex", licenseType = "CC_BY",
    )

    @Test
    fun aQuizCardSpeciesShowsBothNamesWithoutAChoiceAndWithBoth() {
        listOf(null, PlantNameDisplay.BOTH).forEach { display ->
            namesTest(display, { QuizSpeciesCard(quizSpecies("coquelicot")) }) {
                assertEquals(listOf(VERNACULAR) to listOf(SCIENTIFIC), names())
                assertEquals(1, described(VERNACULAR).size)
            }
            namesTest(display, { QuizSpeciesCard(quizSpecies(null)) }) {
                assertEquals(listOf(BLANK) to listOf(SCIENTIFIC), names())
                assertEquals(1, described(SCIENTIFIC).size)
            }
        }
    }

    @Test
    fun aQuizCardSpeciesShowsItsVernacularNameAloneWithCommonAndItsScientificNameWithoutOne() {
        namesTest(PlantNameDisplay.COMMON, { QuizSpeciesCard(quizSpecies("coquelicot")) }) {
            assertEquals(listOf(VERNACULAR) to emptyList(), names())
            assertEquals(1, described(VERNACULAR).size)
        }
        namesTest(PlantNameDisplay.COMMON, { QuizSpeciesCard(quizSpecies("  ")) }) {
            assertEquals(emptyList<String>() to listOf(SCIENTIFIC), names())
            assertEquals(1, described(SCIENTIFIC).size)
        }
    }

    @Test
    fun aQuizCardSpeciesShowsItsScientificNameAloneInItalicsWithScientific() {
        listOf("coquelicot", null).forEach { vernacular ->
            namesTest(PlantNameDisplay.SCIENTIFIC, { QuizSpeciesCard(quizSpecies(vernacular)) }) {
                assertEquals(emptyList<String>() to listOf(SCIENTIFIC), names())
                assertEquals(1, described(SCIENTIFIC).size)
                assertEquals(0, described(VERNACULAR).size)
            }
        }
    }

    @Test
    fun theImagesOfACardStayAlignedWhenOnlyOneSpeciesHasAVernacularName() {
        PlantNameDisplay.entries.forEach { display ->
            namesTest(display, {
                Row {
                    QuizSpeciesCard(quizSpecies("coquelicot"), modifier = Modifier.weight(1f))
                    QuizSpeciesCard(quizSpecies(null).copy(scientificName = OTHER_SCIENTIFIC), modifier = Modifier.weight(1f))
                }
            }) {
                val first = if (display == PlantNameDisplay.SCIENTIFIC) SCIENTIFIC else VERNACULAR
                val tops = (described(first) + described(OTHER_SCIENTIFIC)).map { it.positionInRoot.y }
                assertEquals(2, tops.size, display.name)
                assertEquals(tops[0], tops[1], display.name)
            }
        }
    }

    private fun detailSpecies(vernacular: String?, scientific: String? = SCIENTIFIC) = QuizDetailSpecies(
        taxonId = "4QHKG", scientificName = scientific, vernacularName = vernacular,
        availability = ObservationsAvailability.READY, observations = listOf(speciesObservation(1)),
    )

    @Composable
    private fun DetailCard(species: QuizDetailSpecies) = SpeciesDetailCard(species, PlatformLocaleFormatter)

    @Test
    fun aDetailSpeciesShowsItsNamesAsChosenAndDescribesItsImagesWithTheFirstOne() {
        listOf(
            null to (listOf(VERNACULAR) to listOf(SCIENTIFIC)),
            PlantNameDisplay.BOTH to (listOf(VERNACULAR) to listOf(SCIENTIFIC)),
            PlantNameDisplay.COMMON to (listOf(VERNACULAR) to emptyList()),
            PlantNameDisplay.SCIENTIFIC to (emptyList<String>() to listOf(SCIENTIFIC)),
        ).forEach { (display, expected) ->
            namesTest(display, { DetailCard(detailSpecies("coquelicot")) }) {
                assertEquals(expected, names(), "$display")
                val first = if (display == PlantNameDisplay.SCIENTIFIC) SCIENTIFIC else VERNACULAR
                assertEquals(1, described(first).size, "$display")
            }
        }
    }

    @Test
    fun aDetailSpeciesWithoutAVernacularNameShowsItsScientificNameAndKeepsTheBlankLineWithBoth() {
        listOf(
            PlantNameDisplay.BOTH to (listOf(BLANK) to listOf(SCIENTIFIC)),
            PlantNameDisplay.COMMON to (emptyList<String>() to listOf(SCIENTIFIC)),
            PlantNameDisplay.SCIENTIFIC to (emptyList<String>() to listOf(SCIENTIFIC)),
        ).forEach { (display, expected) ->
            namesTest(display, { DetailCard(detailSpecies(null)) }) {
                assertEquals(expected, names(), display.name)
                assertEquals(1, described(SCIENTIFIC).size, display.name)
            }
        }
    }

    @Test
    fun aDetailSpeciesWithoutAScientificNameShowsItsVernacularNameWithScientific() =
        namesTest(PlantNameDisplay.SCIENTIFIC, { DetailCard(detailSpecies("coquelicot", scientific = null)) }) {
            assertEquals(listOf(VERNACULAR) to emptyList(), names())
        }

    @Test
    fun aDetailSpeciesWithoutAnyNameShowsItsIdWhateverTheChoice() {
        PlantNameDisplay.entries.forEach { display ->
            namesTest(display, { DetailCard(detailSpecies(null, scientific = " ")) }) {
                assertEquals("4QHKG", textsTagged(PLANT_SCIENTIFIC_NAME_TAG).single(), display.name)
                assertEquals(1, described("4QHKG").size, display.name)
            }
        }
    }

    private val draft = listOf(DraftSpecies("1", "coquelicot", SCIENTIFIC), DraftSpecies("2", null, OTHER_SCIENTIFIC))

    @Test
    fun aRowOfTheCreationFormShowsItsNamesAsChosenAndLabelsItsRemoveButtonWithTheFirstOne() {
        listOf(
            null to (listOf(VERNACULAR) to listOf(SCIENTIFIC, OTHER_SCIENTIFIC)),
            PlantNameDisplay.BOTH to (listOf(VERNACULAR) to listOf(SCIENTIFIC, OTHER_SCIENTIFIC)),
            PlantNameDisplay.COMMON to (listOf(VERNACULAR) to listOf(OTHER_SCIENTIFIC)),
            PlantNameDisplay.SCIENTIFIC to (emptyList<String>() to listOf(SCIENTIFIC, OTHER_SCIENTIFIC)),
        ).forEach { (display, expected) ->
            val first = if (display == PlantNameDisplay.SCIENTIFIC) SCIENTIFIC else VERNACULAR
            var removeLabels = emptyList<String>()
            namesTest(display, {
                removeLabels = listOf(first, OTHER_SCIENTIFIC).map { stringResource(Res.string.create_species_remove, it) }
                CreateQuizScreen(CreateQuizState(species = draft), onAction = {})
            }) {
                assertEquals(expected, names(), "$display")
                removeLabels.forEach { assertEquals(1, described(it).size, "$display: $it") }
            }
        }
    }

    @Test
    fun theRemoveConfirmationOfTheCreationFormNamesTheSpeciesByTheFirstNameShown() {
        listOf(
            PlantNameDisplay.BOTH to VERNACULAR,
            PlantNameDisplay.COMMON to VERNACULAR,
            PlantNameDisplay.SCIENTIFIC to SCIENTIFIC,
        ).forEach { (display, first) ->
            var message = ""
            namesTest(display, {
                message = stringResource(Res.string.create_species_remove_message, first)
                CreateQuizScreen(CreateQuizState(species = draft, pendingRemoval = draft.first()), onAction = {})
            }) {
                assertEquals(1, onAllNodesWithText(message, useUnmergedTree = true).fetchSemanticsNodes().size, "${display.name}: $message")
            }
        }
    }

    @Test
    fun aSpeciesOfTheSearchKeepsBothNamesWhateverTheChoice() {
        listOf(PlantNameDisplay.COMMON, PlantNameDisplay.SCIENTIFIC).forEach { display ->
            namesTest(display, {
                SpecieCard(
                    candidate = SpeciesCandidate("4QHKG", SCIENTIFIC, "coquelicot", photo = null),
                    selected = false, enabled = true, onToggle = {}, showPhoto = false,
                )
            }) {
                listOf(VERNACULAR, SCIENTIFIC).forEach {
                    assertEquals(1, onAllNodesWithText(it, useUnmergedTree = true).fetchSemanticsNodes().size, "${display.name}: $it")
                }
            }
        }
    }
}
