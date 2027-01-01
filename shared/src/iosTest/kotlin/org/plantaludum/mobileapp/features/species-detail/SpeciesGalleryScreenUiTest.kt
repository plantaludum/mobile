package org.plantaludum.mobileapp.features.`species-detail`

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.request.ErrorResult
import coil3.test.FakeImage
import coil3.test.FakeImageLoaderEngine
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.i18n.PlatformLocaleFormatter
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import org.plantaludum.mobileapp.core.ui.components.LIST_NEXT_PAGE_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.components.LIST_RETRY_TAG
import org.plantaludum.mobileapp.core.ui.components.LocalPlantNameDisplay
import org.plantaludum.mobileapp.core.ui.theme.PlantaludumTheme
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_COUNT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_CREDIT_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_DATE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_FULL_SCREEN_CLOSE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_FULL_SCREEN_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_GRID_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_IMAGE_UNAVAILABLE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_LAYOUT_TOGGLE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_LIST_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_PLACE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_POSITION_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.GALLERY_TITLE_TAG
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.SpeciesGalleryAction
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.SpeciesGalleryLayout
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.SpeciesGalleryScreen
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.SpeciesGalleryState
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.galleryPageTag
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.galleryPhotoTag
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.feed_error_network
import plantaludum.shared.generated.resources.feed_image_unavailable
import plantaludum.shared.generated.resources.species_gallery_cd_close_photo
import plantaludum.shared.generated.resources.species_gallery_position
import plantaludum.shared.generated.resources.species_gallery_show_grid
import plantaludum.shared.generated.resources.species_gallery_show_list
import plantaludum.shared.generated.resources.species_gallery_title
import plantaludum.shared.generated.resources.species_no_photo
import plantaludum.shared.generated.resources.species_photo_count
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val CREDIT = "Adrian Matala — CC BY-NC"

/** Dates and countries as a device in French writes them, whatever the language of the simulator. */
private object FrenchDevice : LocaleFormatter by PlatformLocaleFormatter {
    override fun countryName(isoCode: String): String? = mapOf("FR" to "France")[isoCode]
    override fun formatDate(isoDate: String): String = if (isoDate == "2026-04-12") "12 avril 2026" else isoDate
}

/** The texts of the gallery in the language of the simulator, read in the composition under test. */
private class GalleryTexts {
    var photos24 = ""
    var showList = ""
    var showGrid = ""
    var closePhoto = ""
    var imageUnavailable = ""
    var noPhoto = ""
    var photosTitle = ""
    var errorNetwork = ""
    var position = emptyMap<Int, String>()

    @Composable
    fun Read() {
        photos24 = pluralStringResource(Res.plurals.species_photo_count, 24, 24)
        showList = stringResource(Res.string.species_gallery_show_list)
        showGrid = stringResource(Res.string.species_gallery_show_grid)
        closePhoto = stringResource(Res.string.species_gallery_cd_close_photo)
        imageUnavailable = stringResource(Res.string.feed_image_unavailable)
        noPhoto = stringResource(Res.string.species_no_photo)
        photosTitle = stringResource(Res.string.species_gallery_title)
        errorNetwork = stringResource(Res.string.feed_error_network)
        position = (1..3).associateWith { stringResource(Res.string.species_gallery_position, it, 24) }
    }
}

/** Three photos out of 24: the second one has no place. */
private val gallery = SpeciesGalleryState(
    taxon = coquelicotTaxon(),
    photos = listOf(speciesPhoto(1), speciesPhoto(2, locality = null).copy(countryCode = null), speciesPhoto(3, locality = "Bretagne")),
    totalPhotos = 24,
    isLoading = false,
)

private fun SemanticsNodeInteraction.descriptions(): List<String> =
    fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()

private fun SemanticsNodeInteraction.texts(): List<String> =
    fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

private fun SemanticsNodeInteraction.role() = fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role)

/** The photo gallery of a species: the grid, the list and the photo in full screen. The images come from a fake engine. */
@OptIn(ExperimentalTestApi::class, DelicateCoilApi::class)
class SpeciesGalleryScreenUiTest {

    private val texts = GalleryTexts()
    private val actions = mutableListOf<SpeciesGalleryAction>()

    /** Shows [initial] and applies to it the layout and the full-screen actions, as the ViewModel does. */
    private fun galleryTest(
        initial: SpeciesGalleryState = gallery,
        display: PlantNameDisplay = PlantNameDisplay.BOTH,
        failingPhoto: Long? = null,
        check: ComposeUiTest.() -> Unit,
    ) = runComposeUiTest {
        val engine = FakeImageLoaderEngine.Builder()
            .addInterceptor { chain ->
                if (failingPhoto != null && "photo-$failingPhoto." in chain.request.data.toString()) {
                    ErrorResult(image = null, request = chain.request, throwable = IllegalStateException("no network"))
                } else {
                    null
                }
            }
            .default(FakeImage())
            .build()
        SingletonImageLoader.setUnsafe { context -> ImageLoader.Builder(context).components { add(engine) }.build() }
        try {
            var state by mutableStateOf(initial)
            setContent {
                texts.Read()
                CompositionLocalProvider(LocalPlantNameDisplay provides display) {
                    PlantaludumTheme {
                        SpeciesGalleryScreen(
                            state = state,
                            onAction = { action ->
                                // The lists ask for the next page on their own; the ViewModel tests cover it.
                                if (action != SpeciesGalleryAction.OnNearEnd) actions += action
                                state = when (action) {
                                    SpeciesGalleryAction.OnLayoutToggle -> state.copy(
                                        layout = if (state.layout == SpeciesGalleryLayout.GRID) SpeciesGalleryLayout.LIST else SpeciesGalleryLayout.GRID,
                                    )
                                    is SpeciesGalleryAction.OnPhotoClick -> state.copy(shownPhoto = action.index)
                                    is SpeciesGalleryAction.OnPhotoShown -> if (state.shownPhoto != null) state.copy(shownPhoto = action.index) else state
                                    SpeciesGalleryAction.OnPhotoClosed -> state.copy(shownPhoto = null, position = state.shownPhoto ?: state.position)
                                    else -> state
                                }
                            },
                            formatter = FrenchDevice,
                        )
                    }
                }
            }
            waitForIdle()
            check()
        } finally {
            SingletonImageLoader.reset()
        }
    }

    @Test
    fun theGalleryOpensAsAGridTitledWithTheSpeciesAndItsNumberOfPhotos() = galleryTest {
        onNodeWithTag(GALLERY_GRID_TAG).assertIsDisplayed()
        onNodeWithTag(GALLERY_TITLE_TAG).assertTextEquals("Coquelicot")
        onNodeWithTag(GALLERY_COUNT_TAG).assertTextEquals(texts.photos24)
        assertEquals(0, onAllNodesWithTag(GALLERY_LIST_TAG).fetchSemanticsNodes().size)
    }

    @Test
    fun theTitleFollowsTheChoiceOfTheSpeciesNames() {
        galleryTest(display = PlantNameDisplay.SCIENTIFIC) { onNodeWithTag(GALLERY_TITLE_TAG).assertTextEquals("Papaver rhoeas L.") }
        galleryTest(initial = gallery.copy(taxon = null)) { onNodeWithTag(GALLERY_TITLE_TAG).assertTextEquals(texts.photosTitle) }
    }

    @Test
    fun eachPhotoOfTheGridHasItsCreditAndIsAButtonDescribedWithTheSpecies() = galleryTest {
        onAllNodesWithTag(GALLERY_CREDIT_TAG).assertCountEquals(3)
        onAllNodesWithTag(GALLERY_CREDIT_TAG).fetchSemanticsNodes().forEach { node ->
            assertEquals(listOf(CREDIT), node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text })
        }
        (0..2).forEach { index ->
            val photo = onNodeWithTag(galleryPhotoTag(index))
            photo.assertHasClickAction()
            assertEquals(Role.Button, photo.role())
            assertEquals(listOf("Coquelicot"), photo.descriptions())
        }
    }

    @Test
    fun theLayoutControlIsAButtonNamedAfterTheLayoutItShows() = galleryTest {
        val toggle = onNodeWithTag(GALLERY_LAYOUT_TOGGLE_TAG)
        toggle.assertHasClickAction()
        assertEquals(Role.Button, toggle.role())
        assertEquals(listOf(texts.showList), toggle.descriptions())

        toggle.performClick()
        waitForIdle()

        onNodeWithTag(GALLERY_LIST_TAG).assertIsDisplayed()
        assertEquals(0, onAllNodesWithTag(GALLERY_GRID_TAG).fetchSemanticsNodes().size)
        assertEquals(listOf(texts.showGrid), onNodeWithTag(GALLERY_LAYOUT_TOGGLE_TAG).descriptions())

        onNodeWithTag(GALLERY_LAYOUT_TOGGLE_TAG).performClick()
        waitForIdle()
        onNodeWithTag(GALLERY_GRID_TAG).assertIsDisplayed()
        assertEquals(listOf<SpeciesGalleryAction>(SpeciesGalleryAction.OnLayoutToggle, SpeciesGalleryAction.OnLayoutToggle), actions)
    }

    @Test
    fun theListShowsTheCreditTheDateAndThePlaceInTheLanguageOfTheAppAndNoLineForAMissingPlace() =
        galleryTest(initial = gallery.copy(photos = gallery.photos.take(2), layout = SpeciesGalleryLayout.LIST)) {
            onNodeWithTag(GALLERY_LIST_TAG).assertIsDisplayed()
            val credits = onAllNodesWithTag(GALLERY_CREDIT_TAG).fetchSemanticsNodes()
            val dates = onAllNodesWithTag(GALLERY_DATE_TAG).fetchSemanticsNodes()
            val places = onAllNodesWithTag(GALLERY_PLACE_TAG).fetchSemanticsNodes()
            // The second photo may be under the fold: what is composed of it still has no place.
            assertTrue(credits.isNotEmpty() && credits.size == dates.size, "credits ${credits.size}, dates ${dates.size}")
            assertEquals(1, places.size)
            onAllNodesWithTag(GALLERY_CREDIT_TAG)[0].assertTextEquals(CREDIT)
            onAllNodesWithTag(GALLERY_DATE_TAG)[0].assertTextEquals("12 avril 2026")
            onNodeWithTag(GALLERY_PLACE_TAG).assertTextEquals("Provence-Alpes-Côte d'Azur, France")
        }

    @Test
    fun aPhotoWithoutAPlaceHasItsCreditAndItsDateOnlyInTheListAndInFullScreen() {
        val withoutPlace = gallery.copy(photos = listOf(gallery.photos[1]), totalPhotos = 1)
        galleryTest(initial = withoutPlace.copy(layout = SpeciesGalleryLayout.LIST)) {
            onNodeWithTag(GALLERY_CREDIT_TAG).assertTextEquals(CREDIT)
            onNodeWithTag(GALLERY_DATE_TAG).assertTextEquals("12 avril 2026")
            assertEquals(0, onAllNodesWithTag(GALLERY_PLACE_TAG).fetchSemanticsNodes().size)
        }
        galleryTest(initial = withoutPlace.copy(shownPhoto = 0)) {
            onNodeWithTag(GALLERY_CREDIT_TAG).assertTextEquals(CREDIT)
            onNodeWithTag(GALLERY_DATE_TAG).assertTextEquals("12 avril 2026")
            assertEquals(0, onAllNodesWithTag(GALLERY_PLACE_TAG).fetchSemanticsNodes().size)
        }
    }

    @Test
    fun aTapShowsThePhotoInFullScreenAndThePositionFollowsASwipe() = galleryTest {
        onNodeWithTag(galleryPhotoTag(1)).performClick()
        waitForIdle()

        onNodeWithTag(GALLERY_FULL_SCREEN_TAG).assertIsDisplayed()
        onNodeWithTag(GALLERY_POSITION_TAG).assertTextEquals(texts.position.getValue(2))
        onNodeWithTag(GALLERY_CREDIT_TAG).assertTextEquals(CREDIT)
        onNodeWithTag(GALLERY_DATE_TAG).assertTextEquals("12 avril 2026")
        assertEquals(0, onAllNodesWithTag(GALLERY_PLACE_TAG).fetchSemanticsNodes().size)

        onNodeWithTag(galleryPageTag(1)).performTouchInput { swipeLeft() }
        waitForIdle()

        onNodeWithTag(GALLERY_POSITION_TAG).assertTextEquals(texts.position.getValue(3))
        onNodeWithTag(GALLERY_PLACE_TAG).assertTextEquals("Bretagne, France")

        onNodeWithTag(galleryPageTag(2)).performTouchInput { swipeRight() }
        waitForIdle()
        onNodeWithTag(galleryPageTag(1)).performTouchInput { swipeRight() }
        waitForIdle()

        onNodeWithTag(GALLERY_POSITION_TAG).assertTextEquals(texts.position.getValue(1))
        onNodeWithTag(GALLERY_PLACE_TAG).assertTextEquals("Provence-Alpes-Côte d'Azur, France")
        assertEquals(
            listOf(
                SpeciesGalleryAction.OnPhotoClick(1), SpeciesGalleryAction.OnPhotoShown(2),
                SpeciesGalleryAction.OnPhotoShown(1), SpeciesGalleryAction.OnPhotoShown(0),
            ),
            actions,
        )
    }

    @Test
    fun closingTheFullScreenPhotoReturnsToTheGalleryInTheSameLayout() = galleryTest(initial = gallery.copy(layout = SpeciesGalleryLayout.LIST)) {
        onNodeWithTag(galleryPhotoTag(0)).performClick()
        waitForIdle()
        val close = onNodeWithTag(GALLERY_FULL_SCREEN_CLOSE_TAG)
        assertEquals(Role.Button, close.role())
        assertEquals(listOf(texts.closePhoto), close.descriptions())

        close.performClick()
        waitForIdle()

        assertEquals(0, onAllNodesWithTag(GALLERY_FULL_SCREEN_TAG).fetchSemanticsNodes().size)
        onNodeWithTag(GALLERY_LIST_TAG).assertIsDisplayed()
        assertEquals(listOf(SpeciesGalleryAction.OnPhotoClick(0), SpeciesGalleryAction.OnPhotoClosed), actions)
    }

    /**
     * [inPhotoButton]: in the grid and in the list the text belongs to the button of its photo, so
     * it is read in the unmerged tree. In full screen it is a node of its own, and the unmerged
     * tree would also hold the gallery that the photo covers.
     */
    private fun ComposeUiTest.assertImageUnavailableWithItsCredit(inPhotoButton: Boolean) {
        waitUntil { onAllNodesWithTag(GALLERY_IMAGE_UNAVAILABLE_TAG, useUnmergedTree = inPhotoButton).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(GALLERY_IMAGE_UNAVAILABLE_TAG, useUnmergedTree = inPhotoButton).assertTextEquals(texts.imageUnavailable)
        onNodeWithTag(GALLERY_CREDIT_TAG).assertTextEquals(CREDIT)
    }

    @Test
    fun aPhotoThatCannotBeDownloadedShowsImageUnavailableWithItsCreditInTheThreeLayouts() {
        val one = gallery.copy(photos = listOf(gallery.photos[0]), totalPhotos = 1)
        galleryTest(initial = one, failingPhoto = 1) {
            assertImageUnavailableWithItsCredit(inPhotoButton = true)
            assertTrue(texts.imageUnavailable in onNodeWithTag(galleryPhotoTag(0)).texts(), "announced with the photo")
        }
        galleryTest(initial = one.copy(layout = SpeciesGalleryLayout.LIST), failingPhoto = 1) { assertImageUnavailableWithItsCredit(inPhotoButton = true) }
        galleryTest(initial = one.copy(shownPhoto = 0), failingPhoto = 1) { assertImageUnavailableWithItsCredit(inPhotoButton = false) }
    }

    @Test
    fun aNextPageThatFailedKeepsThePhotosAndOffersARetryAtTheEnd() {
        galleryTest(initial = gallery.copy(hasNextPageFailed = true)) {
            onAllNodesWithTag(GALLERY_CREDIT_TAG).assertCountEquals(3)
            onNodeWithTag(GALLERY_GRID_TAG).performScrollToIndex(3)
            onNodeWithTag(LIST_NEXT_PAGE_RETRY_TAG).performClick()
            assertTrue(SpeciesGalleryAction.OnRetryNextPage in actions)
        }
        actions.clear()
        galleryTest(initial = gallery.copy(hasNextPageFailed = true, layout = SpeciesGalleryLayout.LIST, photos = gallery.photos.take(1))) {
            onNodeWithTag(GALLERY_CREDIT_TAG).assertTextEquals(CREDIT)
            onNodeWithTag(GALLERY_LIST_TAG).performScrollToIndex(1)
            onNodeWithTag(LIST_NEXT_PAGE_RETRY_TAG).performClick()
            assertTrue(SpeciesGalleryAction.OnRetryNextPage in actions)
        }
    }

    @Test
    fun aFirstPageThatFailedShowsItsMessageWithARetryAndNoLayoutControl() =
        galleryTest(initial = SpeciesGalleryState(taxon = coquelicotTaxon(), isLoading = false, failure = SpeciesDetailError.NoConnection)) {
            onNodeWithText(texts.errorNetwork).assertIsDisplayed()
            assertEquals(0, onAllNodesWithTag(GALLERY_LAYOUT_TOGGLE_TAG).fetchSemanticsNodes().size)
            onNodeWithTag(LIST_RETRY_TAG).performClick()
            assertEquals(listOf<SpeciesGalleryAction>(SpeciesGalleryAction.OnRetry), actions)
        }

    @Test
    fun aSpeciesWithoutPhotosSaysSo() = galleryTest(initial = SpeciesGalleryState(taxon = coquelicotTaxon(), isLoading = false)) {
        onNodeWithText(texts.noPhoto).assertIsDisplayed()
        assertEquals(0, onAllNodesWithTag(GALLERY_COUNT_TAG).fetchSemanticsNodes().size)
    }
}
