package org.plantaludum.mobileapp.features.`species-detail`

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.SpeciesGalleryAction
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.SpeciesGalleryLayout
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-gallery`.SpeciesGalleryViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SpeciesGalleryViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repository: FakeSpeciesDetailRepository) = SpeciesGalleryViewModel(COQUELICOT_ID, repository)

    /** A species with 45 photos: pages of 20, 20 and 5. */
    private fun speciesWith45Photos() = FakeSpeciesDetailRepository(
        photos = listOf(answered(photosPage(20, total = 45))),
        nextPages = listOf(answered(photosPage(20, total = 45, page = 1)), answered(photosPage(5, total = 45, page = 2))),
    )

    @Test
    fun theGalleryOpensAsAGridWithTheFirstPageTheTotalAndTheTaxonThatNamesIt() = runTest(dispatcher) {
        val viewModel = viewModel(speciesWith45Photos())
        assertTrue(viewModel.state.value.isLoading)

        advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(SpeciesGalleryLayout.GRID, state.layout)
        assertEquals((1L..20L).toList(), state.photos.map { it.id })
        assertEquals(45, state.totalPhotos)
        assertEquals(coquelicotTaxon(), state.taxon)
        assertNull(state.shownPhoto)
    }

    @Test
    fun reachingTheEndOfTheFirst20PhotosAddsTheNext20ThenTheLast5() = runTest(dispatcher) {
        val repository = speciesWith45Photos()
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAction(SpeciesGalleryAction.OnNearEnd)
        assertTrue(viewModel.state.value.isLoadingNextPage)
        // The list asks again while the page loads: one request only.
        viewModel.onAction(SpeciesGalleryAction.OnNearEnd)
        advanceUntilIdle()

        assertEquals((1L..40L).toList(), viewModel.state.value.photos.map { it.id })
        assertFalse(viewModel.state.value.isLoadingNextPage)
        assertEquals(listOf(1), repository.nextPageReads)

        viewModel.onAction(SpeciesGalleryAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals((1L..45L).toList(), viewModel.state.value.photos.map { it.id })

        viewModel.onAction(SpeciesGalleryAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(listOf(1, 2), repository.nextPageReads)
        assertEquals(45, viewModel.state.value.totalPhotos)
    }

    @Test
    fun aNextPageThatFailsKeepsThePhotosAndOffersARetry() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(
            photos = listOf(answered(photosPage(20, total = 45))),
            nextPages = listOf(failed(SpeciesDetailError.NoConnection), answered(photosPage(20, total = 45, page = 1))),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAction(SpeciesGalleryAction.OnNearEnd)
        advanceUntilIdle()

        assertEquals(20, viewModel.state.value.photos.size)
        assertTrue(viewModel.state.value.hasNextPageFailed)
        assertNull(viewModel.state.value.failure)

        // The end is still in view: the page is not asked again until the user retries.
        viewModel.onAction(SpeciesGalleryAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(listOf(1), repository.nextPageReads)

        viewModel.onAction(SpeciesGalleryAction.OnRetryNextPage)
        advanceUntilIdle()
        assertEquals(40, viewModel.state.value.photos.size)
        assertFalse(viewModel.state.value.hasNextPageFailed)
        assertEquals(listOf(1, 1), repository.nextPageReads)
    }

    @Test
    fun aPhotoAlreadyShownIsNotAddedTwiceWhenThePagesShift() = runTest(dispatcher) {
        val shifted = photosPage(20, total = 46, page = 1).let { it.copy(items = listOf(speciesPhoto(20)) + it.items.dropLast(1)) }
        val viewModel = viewModel(FakeSpeciesDetailRepository(photos = listOf(answered(photosPage(20, total = 45))), nextPages = listOf(answered(shifted))))
        advanceUntilIdle()

        viewModel.onAction(SpeciesGalleryAction.OnNearEnd)
        advanceUntilIdle()

        assertEquals((1L..39L).toList(), viewModel.state.value.photos.map { it.id })
        assertEquals(46, viewModel.state.value.totalPhotos)
    }

    @Test
    fun aFirstPageThatFailsShowsTheErrorAndRetryLoadsItAgain() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(photos = listOf(failed(SpeciesDetailError.Timeout), answered(photosPage(3))))
        val viewModel = viewModel(repository)
        advanceUntilIdle()
        assertEquals(SpeciesDetailError.Timeout, viewModel.state.value.failure)
        assertTrue(viewModel.state.value.photos.isEmpty())

        viewModel.onAction(SpeciesGalleryAction.OnRetry)
        assertTrue(viewModel.state.value.isLoading)
        advanceUntilIdle()

        assertNull(viewModel.state.value.failure)
        assertEquals(3, viewModel.state.value.photos.size)
        assertFalse(viewModel.state.value.hasNoPhoto)
    }

    @Test
    fun theGalleryShowsItsPhotosWhenTheTaxonCannotBeRead() = runTest(dispatcher) {
        val viewModel = viewModel(FakeSpeciesDetailRepository(taxon = listOf(failed()), photos = listOf(answered(photosPage(3)))))
        advanceUntilIdle()

        assertNull(viewModel.state.value.taxon)
        assertEquals(3, viewModel.state.value.photos.size)
    }

    @Test
    fun theLayoutControlSwitchesToTheListAndBack() = runTest(dispatcher) {
        val viewModel = viewModel(speciesWith45Photos())
        advanceUntilIdle()

        viewModel.onAction(SpeciesGalleryAction.OnLayoutToggle)
        assertEquals(SpeciesGalleryLayout.LIST, viewModel.state.value.layout)
        assertEquals(20, viewModel.state.value.photos.size)

        viewModel.onAction(SpeciesGalleryAction.OnLayoutToggle)
        assertEquals(SpeciesGalleryLayout.GRID, viewModel.state.value.layout)
    }

    @Test
    fun aTapShowsThePhotoInFullScreenAndASwipeShowsTheNextOne() = runTest(dispatcher) {
        val viewModel = viewModel(speciesWith45Photos())
        advanceUntilIdle()

        viewModel.onAction(SpeciesGalleryAction.OnPhotoClick(1))
        assertEquals(1, viewModel.state.value.shownPhoto)

        viewModel.onAction(SpeciesGalleryAction.OnPhotoShown(2))
        assertEquals(2, viewModel.state.value.shownPhoto)

        viewModel.onAction(SpeciesGalleryAction.OnPhotoClick(99))
        assertEquals(2, viewModel.state.value.shownPhoto)
    }

    @Test
    fun closingTheFullScreenPhotoKeepsTheLayoutAndReturnsToThePhotoLastShown() = runTest(dispatcher) {
        val viewModel = viewModel(speciesWith45Photos())
        advanceUntilIdle()
        viewModel.onAction(SpeciesGalleryAction.OnLayoutToggle)
        viewModel.onAction(SpeciesGalleryAction.OnPhotoClick(2))
        viewModel.onAction(SpeciesGalleryAction.OnPhotoShown(3))
        viewModel.onAction(SpeciesGalleryAction.OnPhotoShown(4))

        viewModel.onAction(SpeciesGalleryAction.OnPhotoClosed)

        val state = viewModel.state.value
        assertNull(state.shownPhoto)
        assertEquals(SpeciesGalleryLayout.LIST, state.layout)
        assertEquals(4, state.position)
        assertEquals(20, state.photos.size)

        // A swipe that settles after the closing does not open the photo again.
        viewModel.onAction(SpeciesGalleryAction.OnPhotoShown(5))
        assertNull(viewModel.state.value.shownPhoto)
        assertEquals(4, viewModel.state.value.position)
    }

    @Test
    fun swipingToTheLastPhotosInFullScreenLoadsTheNextPage() = runTest(dispatcher) {
        val repository = speciesWith45Photos()
        val viewModel = viewModel(repository)
        advanceUntilIdle()
        viewModel.onAction(SpeciesGalleryAction.OnPhotoClick(10))
        advanceUntilIdle()
        assertEquals(emptyList(), repository.nextPageReads)

        viewModel.onAction(SpeciesGalleryAction.OnPhotoShown(17))
        advanceUntilIdle()

        assertEquals(listOf(1), repository.nextPageReads)
        assertEquals(40, viewModel.state.value.photos.size)
        assertEquals(17, viewModel.state.value.shownPhoto)
    }
}
