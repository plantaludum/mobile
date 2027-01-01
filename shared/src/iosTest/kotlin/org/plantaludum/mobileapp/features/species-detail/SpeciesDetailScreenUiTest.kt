package org.plantaludum.mobileapp.features.`species-detail`

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.font.FontStyle
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import org.plantaludum.mobileapp.core.ui.components.LIST_LOADING_TAG
import org.plantaludum.mobileapp.core.ui.components.LocalPlantNameDisplay
import org.plantaludum.mobileapp.core.ui.components.MONTH_WHEEL_TAG
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDescription
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.domain.VernacularNameGroup
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.RecogniseGroupKind
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_BACK_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_FROM_DEVICE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_HERO_EMPTY_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_HERO_LOADING_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_HERO_PHOTO_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_KEY_FACT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_NOT_FOUND_BACK_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_PARTS_RETRY_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_PHOTO_COUNT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_SCROLL_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_SHORTCUT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_SUBTITLE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_TOP_BAR_NAME_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_TOP_BAR_SUBTITLE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SPECIES_TOP_BAR_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesDetailAction
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesDetailScreen
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesDetailState
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesPart
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesPhotos
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesSheetTexts
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_DID_YOU_KNOW_CARD_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_DID_YOU_KNOW_COUNTER_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_FLOWERING_NOW_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_FOOTER_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_GROUP_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_LINE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_LOOK_ALIKE_SOURCES_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_LOOK_ALIKE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_NAMES_GROUP_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_RANK_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SEASON_LINE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SECTION_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SEE_ALL_NAMES_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SHOW_MORE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SOURCES_SHEET_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SOURCES_STATE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_SOURCE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_VERIFIED_LEGEND_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SPECIES_VERIFIED_MARK_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.SpeciesSection
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.components.speciesLineName
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.speciesSheetTexts
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_cd_back
import plantaludum.shared.generated.resources.feed_error_network
import plantaludum.shared.generated.resources.feed_error_timeout
import plantaludum.shared.generated.resources.feed_retry
import plantaludum.shared.generated.resources.month_period_range
import plantaludum.shared.generated.resources.month_wheel_flowers
import plantaludum.shared.generated.resources.species_cd_open_gallery
import plantaludum.shared.generated.resources.species_cd_open_page
import plantaludum.shared.generated.resources.species_cd_see_sources
import plantaludum.shared.generated.resources.species_detail_error
import plantaludum.shared.generated.resources.species_detail_not_found
import plantaludum.shared.generated.resources.species_did_you_know_position
import plantaludum.shared.generated.resources.species_fact_annual_herb
import plantaludum.shared.generated.resources.species_flowering_now
import plantaludum.shared.generated.resources.species_no_source
import plantaludum.shared.generated.resources.species_photo_count
import plantaludum.shared.generated.resources.species_rank_family
import plantaludum.shared.generated.resources.species_rank_genus
import plantaludum.shared.generated.resources.species_rank_order
import plantaludum.shared.generated.resources.species_rank_species
import plantaludum.shared.generated.resources.species_section_classification
import plantaludum.shared.generated.resources.species_section_did_you_know
import plantaludum.shared.generated.resources.species_section_good_to_know
import plantaludum.shared.generated.resources.species_section_other_names
import plantaludum.shared.generated.resources.species_section_recognise
import plantaludum.shared.generated.resources.species_section_season
import plantaludum.shared.generated.resources.species_section_sources
import plantaludum.shared.generated.resources.species_section_where
import plantaludum.shared.generated.resources.species_see_all_names
import plantaludum.shared.generated.resources.species_source_classification
import plantaludum.shared.generated.resources.species_source_description
import plantaludum.shared.generated.resources.species_source_kind_isbn
import plantaludum.shared.generated.resources.species_source_kind_url
import plantaludum.shared.generated.resources.species_source_photos
import plantaludum.shared.generated.resources.species_state_unverified
import plantaludum.shared.generated.resources.species_state_verified
import plantaludum.shared.generated.resources.species_verified
import plantaludum.shared.generated.resources.species_verified_count
import plantaludum.shared.generated.resources.species_verified_legend
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val ENGLISH_MONTHS = listOf(
    "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December",
)

private val LANGUAGES = mapOf("fr" to "french", "en" to "english", "de" to "german", "es" to "spanish", "it" to "italian", "nl" to "dutch", "pt" to "portuguese", "sv" to "swedish")

/** Months and languages named the same on every simulator; `zxx` is a language the device cannot name. */
private object FixedNames : LocaleFormatter by PlatformLocaleFormatter {
    override fun monthName(month: Int): String = ENGLISH_MONTHS.getOrNull(month - 1).orEmpty()
    override fun languageName(code: String): String? = LANGUAGES[code]
}

/** The texts of the detail in the language of the simulator, read in the composition under test. */
private class DetailTexts {
    var back = ""
    var retry = ""
    var notFound = ""
    var errorOther = ""
    var errorNetwork = ""
    var errorTimeout = ""
    var photos24 = ""
    var openGallery = ""
    var openPage = ""
    var seeSources = ""
    var verified = ""
    var annualHerb = ""
    var position1Of2 = ""
    var mayToAugust = ""
    var julyToOctober = ""
    var wheelFlowers = ""
    var floweringInJune = ""
    var see23Names = ""
    var verifiedCount = ""
    var verifiedLegend = ""
    var sourceDescription = ""
    var sourcePhotos = ""
    var sourceClassification = ""
    var stateVerified = ""
    var stateUnverified = ""
    var noSource = ""
    var kindIsbn = ""
    var kindUrl = ""
    var ranks = emptyList<String>()
    var sectionTitles = emptyMap<String, String>()
    var sourcesTitle = ""
    lateinit var sheet: SpeciesSheetTexts

    @Composable
    fun Read() {
        back = stringResource(Res.string.favorites_cd_back)
        retry = stringResource(Res.string.feed_retry)
        notFound = stringResource(Res.string.species_detail_not_found)
        errorOther = stringResource(Res.string.species_detail_error)
        errorNetwork = stringResource(Res.string.feed_error_network)
        errorTimeout = stringResource(Res.string.feed_error_timeout)
        photos24 = pluralStringResource(Res.plurals.species_photo_count, 24, 24)
        openGallery = stringResource(Res.string.species_cd_open_gallery)
        openPage = stringResource(Res.string.species_cd_open_page)
        seeSources = stringResource(Res.string.species_cd_see_sources)
        verified = stringResource(Res.string.species_verified)
        annualHerb = stringResource(Res.string.species_fact_annual_herb)
        position1Of2 = stringResource(Res.string.species_did_you_know_position, 1, 2)
        mayToAugust = stringResource(Res.string.month_period_range, "May", "August")
        julyToOctober = stringResource(Res.string.month_period_range, "July", "October")
        wheelFlowers = stringResource(Res.string.month_wheel_flowers, mayToAugust)
        floweringInJune = stringResource(Res.string.species_flowering_now, "June")
        see23Names = pluralStringResource(Res.plurals.species_see_all_names, 23, 23)
        verifiedCount = stringResource(Res.string.species_verified_count, 185, 242)
        verifiedLegend = stringResource(Res.string.species_verified_legend)
        sourceDescription = stringResource(Res.string.species_source_description)
        sourcePhotos = stringResource(Res.string.species_source_photos)
        sourceClassification = stringResource(Res.string.species_source_classification)
        stateVerified = stringResource(Res.string.species_state_verified)
        stateUnverified = stringResource(Res.string.species_state_unverified)
        noSource = stringResource(Res.string.species_no_source)
        kindIsbn = stringResource(Res.string.species_source_kind_isbn)
        kindUrl = stringResource(Res.string.species_source_kind_url)
        ranks = listOf(
            stringResource(Res.string.species_rank_order),
            stringResource(Res.string.species_rank_family),
            stringResource(Res.string.species_rank_genus),
            stringResource(Res.string.species_rank_species),
        )
        sectionTitles = mapOf(
            SpeciesSection.DID_YOU_KNOW.name to stringResource(Res.string.species_section_did_you_know),
            SpeciesSection.RECOGNISE.name to stringResource(Res.string.species_section_recognise),
            SpeciesSection.SEASON.name to stringResource(Res.string.species_section_season),
            SpeciesSection.WHERE.name to stringResource(Res.string.species_section_where),
            SpeciesSection.CLASSIFICATION.name to stringResource(Res.string.species_section_classification),
            SpeciesSection.GOOD_TO_KNOW.name to stringResource(Res.string.species_section_good_to_know),
            SpeciesSection.OTHER_NAMES.name to stringResource(Res.string.species_section_other_names),
        )
        sourcesTitle = stringResource(Res.string.species_section_sources)
        sheet = speciesSheetTexts()
    }
}

private class RecordingBrowser : UriHandler {
    val opened = mutableListOf<String>()
    override fun openUri(uri: String) {
        opened += uri
    }
}

private fun content(
    description: SpeciesPart<SpeciesDescription> = SpeciesPart.Loaded(coquelicotDescription),
    names: SpeciesPart<List<VernacularNameGroup>> = SpeciesPart.Loaded(coquelicotNames),
    photos: SpeciesPhotos = SpeciesPhotos.Loaded(photosPage(20, total = 24)),
    order: String? = "Ranunculales",
    isFromDevice: Boolean = false,
) = SpeciesDetailState.Content(coquelicotTaxon(order), names, description, photos, isFromDevice)

private val withoutDescription = content(description = SpeciesPart.Loaded(noDescription))

private fun SemanticsNodeInteraction.texts(): List<String> =
    fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

private fun SemanticsNodeInteraction.descriptions(): List<String> =
    fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

private fun SemanticsNodeInteraction.role() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)

private fun SemanticsNodeInteraction.clickLabel() = fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick)?.label

private fun inSection(section: SpeciesSection): SemanticsMatcher = hasAnyAncestor(hasTestTag(SPECIES_SECTION_TAG + section.name))

private fun line(label: String): SemanticsMatcher = hasTestTag(SPECIES_LINE_TAG) and hasText(label)

/** The species detail screen: its states, its header, its sections, the verified mark and the sheet of the sources. */
@OptIn(ExperimentalTestApi::class)
class SpeciesDetailScreenUiTest {

    private val texts = DetailTexts()
    private val actions = mutableListOf<SpeciesDetailAction>()
    private val browser = RecordingBrowser()

    /** Shows [initial] and applies the actions of the sources sheet to it, as the ViewModel does. */
    private fun detailTest(
        initial: SpeciesDetailState,
        display: PlantNameDisplay = PlantNameDisplay.BOTH,
        currentMonth: Int? = 6,
        check: ComposeUiTest.() -> Unit,
    ) = runComposeUiTest {
        var state by mutableStateOf(initial)
        setContent {
            texts.Read()
            CompositionLocalProvider(LocalPlantNameDisplay provides display, LocalUriHandler provides browser) {
                PlantaludumTheme {
                    SpeciesDetailScreen(
                        state = state,
                        onAction = { action ->
                            actions += action
                            val current = state
                            if (current is SpeciesDetailState.Content) {
                                when (action) {
                                    is SpeciesDetailAction.OnLineClick -> state = current.copy(sourcesOf = action.line)
                                    SpeciesDetailAction.OnSourcesDismissed -> state = current.copy(sourcesOf = null)
                                    else -> Unit
                                }
                            }
                        },
                        formatter = FixedNames,
                        currentMonth = currentMonth,
                    )
                }
            }
        }
        waitForIdle()
        check()
    }

    /** True when the top of the node is inside the window. The position is not clipped, unlike the bounds. */
    private fun ComposeUiTest.isInView(tag: String): Boolean {
        val top = onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y
        return top >= 0f && top < onRoot().fetchSemanticsNode().size.height
    }

    @Test
    fun theDetailShowsALoaderUntilTheTaxonIsRead() = detailTest(SpeciesDetailState.Loading) {
        onNodeWithTag(LIST_LOADING_TAG).assertIsDisplayed()
        onNodeWithTag(SPECIES_BACK_TAG).assertIsDisplayed()
    }

    @Test
    fun eachFailureOfTheTaxonReadHasItsOwnMessageAndARetry() {
        val messages = mutableListOf<String>()
        for (error in listOf(SpeciesDetailError.NoConnection, SpeciesDetailError.Timeout, SpeciesDetailError.Other)) {
            actions.clear()
            detailTest(SpeciesDetailState.Error(error)) {
                val expected = when (error) {
                    SpeciesDetailError.NoConnection -> texts.errorNetwork
                    SpeciesDetailError.Timeout -> texts.errorTimeout
                    else -> texts.errorOther
                }
                messages += expected
                onNodeWithText(expected).assertIsDisplayed()
                onNodeWithText(texts.retry).performClick()
                assertEquals(listOf<SpeciesDetailAction>(SpeciesDetailAction.OnRetry), actions)
            }
        }
        assertEquals(3, messages.toSet().size)
    }

    @Test
    fun anUnknownSpeciesShowsItsMessageWithABackButtonAndNoRetry() = detailTest(SpeciesDetailState.NotFound) {
        onNodeWithText(texts.notFound).assertIsDisplayed()
        onNodeWithText(texts.retry).assertDoesNotExist()
        onNodeWithTag(SPECIES_NOT_FOUND_BACK_TAG).assertTextEquals(texts.back).performClick()

        assertEquals(listOf<SpeciesDetailAction>(SpeciesDetailAction.OnBack), actions)
    }

    @Test
    fun theHeaderShowsThePhotoCountTheCreditTheNamesAndTheFamily() = detailTest(content()) {
        onNodeWithTag(SPECIES_PHOTO_COUNT_TAG, useUnmergedTree = true).assertTextEquals(texts.photos24)
        onNodeWithText("Adrian Matala — CC BY-NC").assertIsDisplayed()
        onNodeWithTag("plant-vernacular-name").assertTextEquals("Coquelicot")
        val subtitle = onNodeWithTag(SPECIES_SUBTITLE_TAG).assertTextEquals("Papaver rhoeas L. · Papaveraceae")
        val italic = subtitle.fetchSemanticsNode().config[SemanticsProperties.Text].single().spanStyles.single()
        assertEquals(FontStyle.Italic, italic.item.fontStyle)
        assertEquals(0 to "Papaver rhoeas L.".length, italic.start to italic.end)

        val photo = onNodeWithTag(SPECIES_HERO_PHOTO_TAG)
        assertEquals(Role.Button, photo.role())
        assertEquals(texts.openGallery, photo.clickLabel())
        assertEquals(listOf("Coquelicot"), photo.descriptions())
        photo.performClick()
        assertEquals(listOf<SpeciesDetailAction>(SpeciesDetailAction.OnPhotoClick), actions)
    }

    @Test
    fun aLoadingPlaceholderStandsForThePhotoWhileThePhotosAreRead() = detailTest(content(photos = SpeciesPhotos.Loading)) {
        onNodeWithTag(SPECIES_HERO_LOADING_TAG).assertIsDisplayed()
        onNodeWithTag(SPECIES_HERO_PHOTO_TAG).assertDoesNotExist()
        onNodeWithTag(SPECIES_HERO_EMPTY_TAG).assertDoesNotExist()
        onNodeWithTag(SPECIES_PHOTO_COUNT_TAG, useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag("plant-vernacular-name").assertTextEquals("Coquelicot")
        onNodeWithTag(SPECIES_SECTION_TAG + SpeciesSection.RECOGNISE.name).assertExists()
    }

    @Test
    fun aSpeciesWithoutPhotosShowsAPlaceholderWithoutACreditOrACount() {
        for (photos in listOf(SpeciesPhotos.None, SpeciesPhotos.Failed)) {
            detailTest(content(photos = photos)) {
                val placeholder = onNodeWithTag(SPECIES_HERO_EMPTY_TAG).assertIsDisplayed()
                assertNull(placeholder.fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick))
                onNodeWithTag(SPECIES_HERO_PHOTO_TAG).assertDoesNotExist()
                onNodeWithTag(SPECIES_HERO_LOADING_TAG).assertDoesNotExist()
                onNodeWithTag(SPECIES_PHOTO_COUNT_TAG, useUnmergedTree = true).assertDoesNotExist()
                onNodeWithText("Adrian Matala", substring = true).assertDoesNotExist()
            }
        }
    }

    @Test
    fun theNamesFollowTheChoiceOfTheSpeciesNames() {
        detailTest(content(), display = PlantNameDisplay.SCIENTIFIC) {
            onNodeWithTag("plant-scientific-name").assertTextEquals("Papaver rhoeas L.")
            onNodeWithTag("plant-vernacular-name").assertDoesNotExist()
            onNodeWithTag(SPECIES_SUBTITLE_TAG).assertTextEquals("Papaveraceae")
        }
        detailTest(content(), display = PlantNameDisplay.COMMON) {
            onNodeWithTag("plant-vernacular-name").assertTextEquals("Coquelicot")
            onNodeWithTag("plant-scientific-name").assertDoesNotExist()
            onNodeWithTag(SPECIES_SUBTITLE_TAG).assertTextEquals("Papaveraceae")
        }
    }

    @Test
    fun theHeaderShowsTheKeyFactsOfTheDescriptionAndNoneWithoutOne() {
        detailTest(content()) {
            val height = texts.sheet.range.upTo(texts.sheet.range.withUnit(texts.sheet.range.number(80.0), "cm"))
            val facts = onAllNodesWithTag(SPECIES_KEY_FACT_TAG).assertCountEquals(3)
            assertEquals(listOf(texts.annualHerb, height, "Indigène"), (0..2).map { facts[it].texts().single() })
        }
        detailTest(withoutDescription) {
            onAllNodesWithTag(SPECIES_KEY_FACT_TAG).assertCountEquals(0)
        }
    }

    @Test
    fun theShortcutsAreLimitedToTheSectionsShown() {
        detailTest(content()) {
            SpeciesSection.shortcuts.forEach { section ->
                val shortcut = onNodeWithTag(SPECIES_SHORTCUT_TAG + section.name).assertTextEquals(texts.sectionTitles.getValue(section.name))
                assertEquals(Role.Button, shortcut.role())
            }
            onNodeWithTag(SPECIES_SHORTCUT_TAG + SpeciesSection.OTHER_NAMES.name).assertDoesNotExist()
        }
        detailTest(withoutDescription) {
            onNodeWithTag(SPECIES_SHORTCUT_TAG + SpeciesSection.CLASSIFICATION.name).assertIsDisplayed()
            (SpeciesSection.shortcuts - SpeciesSection.CLASSIFICATION).forEach { onNodeWithTag(SPECIES_SHORTCUT_TAG + it.name).assertDoesNotExist() }
        }
    }

    @Test
    fun aTapOnAShortcutScrollsToItsSectionWhichStartsUnderTheTopBar() = detailTest(content()) {
        val section = SPECIES_SECTION_TAG + SpeciesSection.WHERE.name
        assertFalse(isInView(section))

        onNodeWithTag(SPECIES_SHORTCUT_TAG + SpeciesSection.WHERE.name).performClick()
        waitForIdle()

        assertTrue(isInView(section))
        onNode(hasText(texts.sectionTitles.getValue(SpeciesSection.WHERE.name)) and inSection(SpeciesSection.WHERE)).assertIsDisplayed()
        val barBottom = onNodeWithTag(SPECIES_TOP_BAR_TAG).assertIsDisplayed().fetchSemanticsNode().boundsInRoot.bottom
        assertEquals(barBottom, onNodeWithTag(section).fetchSemanticsNode().positionInRoot.y, absoluteTolerance = 1f)
    }

    /** Scrolls until the top of the node [tag], which is in the header, is [offset] pixels under the top of the detail. */
    private fun ComposeUiTest.scrollHeaderNodeTo(tag: String, offset: Float) {
        val scroll = onNodeWithTag(SPECIES_SCROLL_TAG)
        val distance = onNodeWithTag(tag).fetchSemanticsNode().positionInRoot.y - scroll.fetchSemanticsNode().positionInRoot.y - offset
        scroll.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, distance) }
        waitForIdle()
    }

    private fun ComposeUiTest.italicPart(tag: String): String {
        val text = onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.Text].single()
        val italic = text.spanStyles.single()
        assertEquals(FontStyle.Italic, italic.item.fontStyle)
        return text.text.substring(italic.start, italic.end)
    }

    private fun ComposeUiTest.headings(): List<String> = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).fetchSemanticsNodes()
        .flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } }

    @Test
    fun aTopBarRepeatsTheNamesAndTheFamilyOnceTheyReachTheTopAndLeavesWhenTheyAreBackInView() = detailTest(content()) {
        val name = "plant-vernacular-name"
        val scientificName = hasText("Papaver rhoeas L.", substring = true)
        onNodeWithTag(SPECIES_TOP_BAR_TAG).assertDoesNotExist()
        // The bar is 64 dp high, and it is shown while the names are in its place or above.
        val barHeight = 64 * density.density

        scrollHeaderNodeTo(name, offset = barHeight + 8f)
        onNodeWithTag(SPECIES_TOP_BAR_TAG).assertDoesNotExist()
        assertEquals(1, headings().count { it == "Coquelicot" })

        scrollHeaderNodeTo(name, offset = barHeight - 8f)
        onNodeWithTag(SPECIES_TOP_BAR_TAG).assertIsDisplayed()
        assertEquals(barHeight, onNodeWithTag(SPECIES_TOP_BAR_TAG).fetchSemanticsNode().size.height.toFloat(), absoluteTolerance = 1f)

        scrollHeaderNodeTo(name, offset = 0f)
        onNodeWithTag(SPECIES_TOP_BAR_TAG).assertIsDisplayed()
        onNodeWithTag(SPECIES_TOP_BAR_NAME_TAG).assertTextEquals("Coquelicot")
        onNodeWithTag(SPECIES_TOP_BAR_SUBTITLE_TAG).assertTextEquals("Papaver rhoeas L. · Papaveraceae")
        assertEquals("Papaver rhoeas L.", italicPart(SPECIES_TOP_BAR_SUBTITLE_TAG))
        // A screen reader hears the names in the bar only, while the bar covers those of the header.
        assertEquals(1, headings().count { it == "Coquelicot" })
        onAllNodes(hasText("Coquelicot")).assertCountEquals(1)
        onAllNodes(scientificName).assertCountEquals(1)
        assertTrue(onNodeWithTag(name).texts().isEmpty())
        assertTrue(onNodeWithTag(SPECIES_SUBTITLE_TAG).texts().isEmpty())

        scrollHeaderNodeTo(name, offset = barHeight + 8f)
        onNodeWithTag(SPECIES_TOP_BAR_TAG).assertDoesNotExist()
        onNodeWithTag(name).assertTextEquals("Coquelicot").assertIsDisplayed()
        onNodeWithTag(SPECIES_SUBTITLE_TAG).assertTextEquals("Papaver rhoeas L. · Papaveraceae")
        assertEquals(1, headings().count { it == "Coquelicot" })
        onAllNodes(scientificName).assertCountEquals(1)
    }

    @Test
    fun theTopBarShowsTheScientificNameAloneInItalicsWithTheFamilyWhenTheChoiceIsScientificNames() =
        detailTest(content(), display = PlantNameDisplay.SCIENTIFIC) {
            scrollHeaderNodeTo("plant-scientific-name", offset = 0f)

            onNodeWithTag(SPECIES_TOP_BAR_NAME_TAG).assertTextEquals("Papaver rhoeas L.")
            assertEquals("Papaver rhoeas L.", italicPart(SPECIES_TOP_BAR_NAME_TAG))
            onNodeWithTag(SPECIES_TOP_BAR_SUBTITLE_TAG).assertTextEquals("Papaveraceae")
            assertTrue(onNodeWithTag(SPECIES_TOP_BAR_SUBTITLE_TAG).fetchSemanticsNode().config[SemanticsProperties.Text].single().spanStyles.isEmpty())
            onAllNodes(hasText("Coquelicot")).assertCountEquals(0)
        }

    @Test
    fun theDetailHasOneBackControlWithAndWithoutTheTopBar() = detailTest(content()) {
        val back = hasContentDescription(texts.back)
        onAllNodes(back).assertCountEquals(1)

        scrollHeaderNodeTo("plant-vernacular-name", offset = 0f)
        onNodeWithTag(SPECIES_TOP_BAR_TAG).assertIsDisplayed()
        onAllNodes(back).assertCountEquals(1)
        val button = onNodeWithTag(SPECIES_BACK_TAG).assertIsDisplayed()
        val bar = onNodeWithTag(SPECIES_TOP_BAR_TAG).fetchSemanticsNode().boundsInRoot
        assertTrue(bar.contains(button.fetchSemanticsNode().boundsInRoot.center))
        button.performClick()

        assertEquals(listOf<SpeciesDetailAction>(SpeciesDetailAction.OnBack), actions)
    }

    @Test
    fun theTopBarIsNotShownWhileLoadingOnAnErrorOrForAnUnknownSpecies() {
        for (state in listOf(SpeciesDetailState.Loading, SpeciesDetailState.Error(SpeciesDetailError.Other), SpeciesDetailState.NotFound)) {
            detailTest(state) {
                onNodeWithTag(SPECIES_TOP_BAR_TAG).assertDoesNotExist()
                onNodeWithTag(SPECIES_BACK_TAG).assertIsDisplayed()
            }
        }
    }

    @Test
    fun aSectionWithoutContentIsAbsent() {
        detailTest(withoutDescription) {
            listOf(SpeciesSection.DID_YOU_KNOW, SpeciesSection.RECOGNISE, SpeciesSection.SEASON, SpeciesSection.WHERE, SpeciesSection.GOOD_TO_KNOW)
                .forEach { onNodeWithTag(SPECIES_SECTION_TAG + it.name).assertDoesNotExist() }
            onNodeWithTag(MONTH_WHEEL_TAG).assertDoesNotExist()
            onNodeWithTag(SPECIES_SECTION_TAG + SpeciesSection.CLASSIFICATION.name).assertExists()
            onNodeWithTag(SPECIES_SECTION_TAG + SpeciesSection.OTHER_NAMES.name).assertExists()
        }
        detailTest(content(names = SpeciesPart.Loaded(emptyList()))) {
            onNodeWithTag(SPECIES_SECTION_TAG + SpeciesSection.OTHER_NAMES.name).assertDoesNotExist()
            onNodeWithTag(SPECIES_GROUP_TAG + RecogniseGroupKind.FLOWERS.name).assertExists()
            onNodeWithTag(SPECIES_GROUP_TAG + RecogniseGroupKind.FRUITS.name).assertDoesNotExist()
        }
    }

    @Test
    fun theTwoTextsOfDidYouKnowAreCardsWithACounterAndOneTextHasNone() {
        detailTest(content()) {
            onNodeWithTag(SPECIES_DID_YOU_KNOW_COUNTER_TAG, useUnmergedTree = true).assertTextEquals(texts.position1Of2)
            val first = onAllNodesWithTag(SPECIES_DID_YOU_KNOW_CARD_TAG)[0]
            assertEquals(listOf("Originaire d'Orient, le coquelicot a suivi les céréales.", "Anecdote"), first.texts())
            assertEquals(listOf(texts.verified), first.descriptions())
        }
        val anecdoteOnly = speciesDescription(textField("properties.anecdote", "Anecdote", "Une anecdote."), filled = 1)
        detailTest(content(description = SpeciesPart.Loaded(anecdoteOnly))) {
            onAllNodesWithTag(SPECIES_DID_YOU_KNOW_CARD_TAG).assertCountEquals(1)
            onNodeWithTag(SPECIES_DID_YOU_KNOW_COUNTER_TAG, useUnmergedTree = true).assertDoesNotExist()
        }
    }

    @Test
    fun aGroupShowsFourLinesAndShowMoreRevealsTheOthers() = detailTest(content()) {
        val flowers = hasTestTag(SPECIES_LINE_TAG) and hasAnyAncestor(hasTestTag(SPECIES_GROUP_TAG + RecogniseGroupKind.FLOWERS.name))
        onAllNodes(flowers).assertCountEquals(4)
        onNodeWithTag(SPECIES_SHOW_MORE_TAG + RecogniseGroupKind.LEAVES.name).assertDoesNotExist()
        onNodeWithTag(SPECIES_SHOW_MORE_TAG + RecogniseGroupKind.HABIT.name).assertDoesNotExist()

        onNodeWithTag(SPECIES_SHOW_MORE_TAG + RecogniseGroupKind.FLOWERS.name).performScrollTo().performClick()
        waitForIdle()

        onAllNodes(flowers).assertCountEquals(9)
        onNodeWithTag(SPECIES_SHOW_MORE_TAG + RecogniseGroupKind.FLOWERS.name).assertDoesNotExist()
        assertEquals(listOf("Stature", "érigée"), onNode(line("Stature")).texts())
        assertEquals(listOf("Tige poilue", "oui"), onNode(line("Tige poilue")).texts())
        onNode(line("Hauteur maximale") and inSection(SpeciesSection.RECOGNISE)).assertExists()
    }

    @Test
    fun aLookAlikeWithATaxonIsAButtonAndOneWithoutIsText() = detailTest(content()) {
        val lookAlikes = onAllNodesWithTag(SPECIES_LOOK_ALIKE_TAG).assertCountEquals(2)
        val known = lookAlikes[0]
        assertEquals(listOf("Papaver dubium", "Pétales plus pâles, capsule allongée."), known.texts())
        assertEquals(Role.Button, known.role())
        assertEquals(texts.openPage, known.clickLabel())
        known.performScrollTo().performClick()
        assertEquals(listOf<SpeciesDetailAction>(SpeciesDetailAction.OnLookAlikeClick("6SDQP")), actions)

        onNode(hasText("Papaver argemone") and hasClickAction()).assertDoesNotExist()
        onNodeWithText("Papaver argemone").assertExists()
        onAllNodesWithTag(SPECIES_LOOK_ALIKE_SOURCES_TAG).assertCountEquals(2)
    }

    @Test
    fun theSeasonIsAWheelWithItsPeriodsInWordsAndWhatThePlantDoesThisMonth() {
        detailTest(content(), currentMonth = 6) {
            assertEquals(2, onNodeWithTag(MONTH_WHEEL_TAG).descriptions().single().lines().size)
            val lines = onAllNodesWithTag(SPECIES_SEASON_LINE_TAG).assertCountEquals(2)
            assertEquals(listOf("Saison de floraison", texts.mayToAugust), lines[0].texts())
            assertEquals(listOf(texts.verified), lines[0].descriptions())
            assertEquals(listOf("Saison de fructification", texts.julyToOctober), lines[1].texts())
            assertEquals(emptyList(), lines[1].descriptions())
            onNodeWithTag(SPECIES_FLOWERING_NOW_TAG).assertTextEquals(texts.floweringInJune)
        }
        val floweringOnly = speciesDescription(
            choiceField("morphology.reproductive.flower.season-flower", "Saison de floraison", "may" to "mai", "june" to "juin", "july" to "juillet", "august" to "août"),
            filled = 1,
        )
        detailTest(content(description = SpeciesPart.Loaded(floweringOnly)), currentMonth = 12) {
            assertEquals(listOf(texts.wheelFlowers), onNodeWithTag(MONTH_WHEEL_TAG).descriptions())
            onAllNodesWithTag(SPECIES_SEASON_LINE_TAG).assertCountEquals(1)
            onNodeWithTag(SPECIES_FLOWERING_NOW_TAG).assertDoesNotExist()
        }
    }

    @Test
    fun whereToFindItAndGoodToKnowShowOnlyTheLinesTheDescriptionHolds() = detailTest(content()) {
        val range = texts.sheet.range
        val altitude = range.between(range.number(0.0), range.withUnit(range.number(1700.0), "m"))
        val where = onAllNodes(hasTestTag(SPECIES_LINE_TAG) and inSection(SpeciesSection.WHERE)).assertCountEquals(6)
        assertEquals(listOf("Habitats préférentiels", "Champs, friches et bords de chemins"), where[0].texts())
        assertEquals(listOf("Altitude", altitude), where[1].texts())

        val goodToKnow = onAllNodes(hasTestTag(SPECIES_LINE_TAG) and inSection(SpeciesSection.GOOD_TO_KNOW)).assertCountEquals(1)
        assertEquals(listOf("Usages", "Ornement et décoration"), goodToKnow[0].texts())
    }

    @Test
    fun theClassificationListsTheRanksItKnowsWithTheirNames() {
        detailTest(content()) {
            val ranks = onAllNodesWithTag(SPECIES_RANK_TAG).assertCountEquals(4)
            val expected = listOf("Ranunculales", "Papaveraceae", "Papaver", speciesLineName(coquelicotTaxon())).zip(texts.ranks) { name, rank -> listOf(name, rank) }
            assertEquals(expected, (0..3).map { ranks[it].texts() })
        }
        detailTest(content(order = null)) {
            val ranks = onAllNodesWithTag(SPECIES_RANK_TAG).assertCountEquals(3)
            assertEquals(listOf("Papaveraceae", texts.ranks[1]), ranks[0].texts())
        }
    }

    @Test
    fun otherNamesShowsThreeLanguagesThenAllOfThemWithTheTotal() {
        detailTest(content(), display = PlantNameDisplay.SCIENTIFIC) {
            val groups = onAllNodesWithTag(SPECIES_NAMES_GROUP_TAG).assertCountEquals(3)
            assertEquals(listOf("French", "Coquelicot, Pavot coquelicot, Ponceau"), groups[0].texts())
            assertEquals(listOf("English", "German"), listOf(groups[1].texts().first(), groups[2].texts().first()))

            onNodeWithTag(SPECIES_SEE_ALL_NAMES_TAG).assertTextEquals(texts.see23Names).performScrollTo().performClick()
            waitForIdle()

            val all = onAllNodesWithTag(SPECIES_NAMES_GROUP_TAG).assertCountEquals(9)
            assertEquals(listOf("zxx", "Mak polny, Mak"), all[8].texts())
            onNodeWithTag(SPECIES_SEE_ALL_NAMES_TAG).assertDoesNotExist()
        }
        detailTest(content(names = SpeciesPart.Loaded(coquelicotNames.take(2)))) {
            onAllNodesWithTag(SPECIES_NAMES_GROUP_TAG).assertCountEquals(2)
            onNodeWithTag(SPECIES_SEE_ALL_NAMES_TAG).assertDoesNotExist()
        }
    }

    @Test
    fun theFooterExplainsTheMarkReadsTheVerifiedCountAndNamesTheSources() {
        val inFooter = hasAnyAncestor(hasTestTag(SPECIES_FOOTER_TAG))
        detailTest(content()) {
            assertEquals(listOf(texts.verifiedLegend), onNodeWithTag(SPECIES_VERIFIED_LEGEND_TAG).texts())
            onNode(hasText(texts.verifiedCount, substring = true) and hasText(texts.sourceDescription, substring = true) and inFooter).assertExists()
            assertTrue("185" in texts.verifiedCount && "242" in texts.verifiedCount && "Botascopia" in texts.sourceDescription)
            onNode(hasText(texts.sourcePhotos) and inFooter).assertExists()
            onNode(hasText(texts.sourceClassification) and inFooter).assertExists()
            assertTrue("GBIF" in texts.sourcePhotos && "Catalogue of Life" in texts.sourceClassification)
        }
        detailTest(withoutDescription) {
            onNodeWithTag(SPECIES_VERIFIED_LEGEND_TAG).assertDoesNotExist()
            onNode(hasText("Botascopia", substring = true)).assertDoesNotExist()
            onAllNodesWithTag(SPECIES_VERIFIED_MARK_TAG, useUnmergedTree = true).assertCountEquals(0)
            onNode(hasText(texts.sourcePhotos) and inFooter).assertExists()
            onNode(hasText(texts.sourceClassification) and inFooter).assertExists()
        }
    }

    @Test
    fun aPartThatCouldNotBeLoadedLeavesTheRestShownWithOneRetryAtTheEnd() {
        detailTest(content(description = SpeciesPart.Failed)) {
            onNodeWithTag("plant-vernacular-name").assertTextEquals("Coquelicot")
            onNodeWithTag(SPECIES_SECTION_TAG + SpeciesSection.CLASSIFICATION.name).assertExists()
            onNodeWithTag(SPECIES_SECTION_TAG + SpeciesSection.OTHER_NAMES.name).assertExists()
            onNodeWithTag(SPECIES_SECTION_TAG + SpeciesSection.RECOGNISE.name).assertDoesNotExist()
            onAllNodesWithTag(SPECIES_PARTS_RETRY_TAG).assertCountEquals(1)

            onNodeWithTag(SPECIES_PARTS_RETRY_TAG).performScrollTo().performClick()
            assertEquals(listOf<SpeciesDetailAction>(SpeciesDetailAction.OnRetryParts), actions)
        }
        detailTest(content()) {
            onNodeWithTag(SPECIES_PARTS_RETRY_TAG).assertDoesNotExist()
            onNodeWithTag(SPECIES_FROM_DEVICE_TAG).assertDoesNotExist()
        }
    }

    @Test
    fun aDetailReadFromTheDeviceSaysThatItMayBeOutOfDateAndKeepsTheCreditOfItsPhoto() = detailTest(content(isFromDevice = true)) {
        onNodeWithTag(SPECIES_FROM_DEVICE_TAG).assertIsDisplayed()
        onNodeWithText("Adrian Matala — CC BY-NC").assertIsDisplayed()
    }

    @Test
    fun theMarkIsOnlyOnVerifiedValuesAndAScreenReaderHearsIt() = detailTest(content()) {
        val altitude = onNode(line("Altitude"))
        assertEquals("Altitude", altitude.texts().first())
        assertEquals(listOf(texts.verified), altitude.descriptions())
        assertEquals(Role.Button, altitude.role())
        assertEquals(texts.seeSources, altitude.clickLabel())

        val light = onNode(line("Lumière"))
        assertEquals(listOf("Lumière", "plein soleil"), light.texts())
        assertEquals(emptyList(), light.descriptions())
        assertEquals(texts.seeSources, light.clickLabel())

        onAllNodes(hasTestTag(SPECIES_LINE_TAG) and inSection(SpeciesSection.WHERE)).assertCountEquals(6)
        onAllNodes(hasTestTag(SPECIES_VERIFIED_MARK_TAG) and inSection(SpeciesSection.WHERE), useUnmergedTree = true).assertCountEquals(2)
    }

    @Test
    fun eachSectionTitleIsAHeading() = detailTest(content()) {
        val headings = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).fetchSemanticsNodes()
            .flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } }

        (texts.sectionTitles.values + texts.sourcesTitle).forEach { assertTrue(it in headings, "$it in $headings") }
    }

    @Test
    fun aTapOnAVerifiedLineOpensTheSheetWithItsLabelItsValueItsStateAndItsSources() = detailTest(content()) {
        onAllNodesWithTag(SPECIES_SEASON_LINE_TAG)[0].performScrollTo().performClick()
        waitForIdle()

        val sheet = hasAnyAncestor(hasTestTag(SPECIES_SOURCES_SHEET_TAG))
        onNodeWithTag(SPECIES_SOURCES_SHEET_TAG).assertIsDisplayed()
        onNode(hasText("Saison de floraison") and hasText(texts.mayToAugust) and sheet).assertIsDisplayed()
        onNodeWithTag(SPECIES_SOURCES_STATE_TAG).assertTextEquals(texts.stateVerified)
        val source = onAllNodesWithTag(SPECIES_SOURCE_TAG).assertCountEquals(1)[0]
        assertEquals(listOf(texts.kindIsbn, "9782410013184"), source.texts())
        assertNull(source.fetchSemanticsNode().config.getOrNull(SemanticsActions.OnClick))
    }

    @Test
    fun anUnverifiedValueSaysSoAndItsWebSourceOpensInTheBrowserWhileTheAppStaysOnTheDetail() = detailTest(content()) {
        onNode(line("Lumière")).performScrollTo().performClick()
        waitForIdle()

        val sheet = hasAnyAncestor(hasTestTag(SPECIES_SOURCES_SHEET_TAG))
        onNode(hasText("Lumière") and hasText("plein soleil") and sheet).assertIsDisplayed()
        onNodeWithTag(SPECIES_SOURCES_STATE_TAG).assertTextEquals(texts.stateUnverified)
        val source = onNodeWithTag(SPECIES_SOURCE_TAG)
        assertEquals(listOf(texts.kindUrl, TELA_WEBSITE.reference), source.texts())
        assertEquals(Role.Button, source.role())

        source.performClick()
        waitForIdle()

        assertEquals(listOf(TELA_WEBSITE.reference), browser.opened)
        onNodeWithTag(SPECIES_SOURCES_SHEET_TAG).assertIsDisplayed()
        onNodeWithTag("plant-vernacular-name").assertExists()
    }

    @Test
    fun aValueWithoutASourceSaysThatNoneIsKnown() = detailTest(content()) {
        onNode(line("Pollinisation")).performScrollTo().performClick()
        waitForIdle()

        onNodeWithTag(SPECIES_SOURCES_STATE_TAG).assertTextEquals(texts.stateUnverified)
        onNodeWithText(texts.noSource).assertIsDisplayed()
        onAllNodesWithTag(SPECIES_SOURCE_TAG).assertCountEquals(0)
    }

    @Test
    fun theSourcesOfALookAlikeHaveTheirOwnButton() = detailTest(content()) {
        onAllNodesWithTag(SPECIES_LOOK_ALIKE_SOURCES_TAG)[1].performScrollTo().performClick()
        waitForIdle()

        val opened = actions.single() as SpeciesDetailAction.OnLineClick
        assertEquals("Papaver argemone", opened.line.text)
        onNodeWithTag(SPECIES_SOURCES_SHEET_TAG).assertIsDisplayed()
    }
}
