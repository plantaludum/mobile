package org.plantaludum.mobileapp.features.`species-detail`

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.features.`species-detail`.domain.SpeciesDetailError
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SheetLine
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesDetailAction
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesDetailState
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesDetailViewModel
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesPart
import org.plantaludum.mobileapp.features.`species-detail`.presentation.`species-detail`.SpeciesPhotos
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SpeciesDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repository: FakeSpeciesDetailRepository) = SpeciesDetailViewModel(COQUELICOT_ID, repository)

    private val SpeciesDetailViewModel.content get() = state.value as SpeciesDetailState.Content

    private val pendingPage = answered(photosPage(0, pending = true))

    @Test
    fun theDetailIsLoadingUntilTheTaxonIsReadThenEachPartFillsIn() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository()
        val viewModel = viewModel(repository)
        assertIs<SpeciesDetailState.Loading>(viewModel.state.value)

        advanceUntilIdle()

        assertEquals(coquelicotTaxon(), viewModel.content.taxon)
        assertEquals(SpeciesPart.Loaded(coquelicotNames), viewModel.content.names)
        assertEquals(SpeciesPart.Loaded(coquelicotDescription), viewModel.content.description)
        assertEquals(SpeciesPhotos.Loaded(photosPage(20, total = 24)), viewModel.content.photos)
        assertFalse(viewModel.content.hasFailedParts)
        assertFalse(viewModel.content.isFromDevice)
        assertEquals(listOf(1, 1, 1, 1), listOf(repository.taxonReads, repository.namesReads, repository.descriptionReads, repository.photosReads))
    }

    @Test
    fun aServerErrorShowsAnErrorAndRetryLoadsAgainFromTheLoadingState() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(taxon = listOf(failed(SpeciesDetailError.Other), answered(coquelicotTaxon())))
        val viewModel = viewModel(repository)
        advanceUntilIdle()
        assertEquals(SpeciesDetailState.Error(SpeciesDetailError.Other), viewModel.state.value)
        assertEquals(0, repository.namesReads + repository.descriptionReads + repository.photosReads)

        viewModel.onAction(SpeciesDetailAction.OnRetry)
        assertIs<SpeciesDetailState.Loading>(viewModel.state.value)
        advanceUntilIdle()

        assertIs<SpeciesDetailState.Content>(viewModel.state.value)
        assertEquals(2, repository.taxonReads)
    }

    @Test
    fun aMissingConnectionAndATimeoutAreErrorsOfTheirOwn() = runTest(dispatcher) {
        for (error in listOf(SpeciesDetailError.NoConnection, SpeciesDetailError.Timeout)) {
            val viewModel = viewModel(FakeSpeciesDetailRepository(taxon = listOf(failed(error))))
            advanceUntilIdle()
            assertEquals(SpeciesDetailState.Error(error), viewModel.state.value)
        }
    }

    @Test
    fun anUnknownSpeciesIsNotFoundAndNoOtherPartIsRead() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(taxon = listOf(failed(SpeciesDetailError.NotFound)))
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertIs<SpeciesDetailState.NotFound>(viewModel.state.value)
        assertEquals(0, repository.namesReads + repository.descriptionReads + repository.photosReads)
    }

    @Test
    fun aDescriptionThatFailsLeavesTheRestShownAndItsRetryReadsOnlyTheDescription() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(description = listOf(failed(), answered(coquelicotDescription)))
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        assertEquals(SpeciesPart.Failed, viewModel.content.description)
        assertEquals(SpeciesPart.Loaded(coquelicotNames), viewModel.content.names)
        assertIs<SpeciesPhotos.Loaded>(viewModel.content.photos)
        assertTrue(viewModel.content.hasFailedParts)

        viewModel.onAction(SpeciesDetailAction.OnRetryParts)
        assertEquals(SpeciesPart.Loading, viewModel.content.description)
        assertFalse(viewModel.content.hasFailedParts)
        advanceUntilIdle()

        assertEquals(SpeciesPart.Loaded(coquelicotDescription), viewModel.content.description)
        assertFalse(viewModel.content.hasFailedParts)
        assertEquals(listOf(1, 1, 2, 1), listOf(repository.taxonReads, repository.namesReads, repository.descriptionReads, repository.photosReads))
    }

    @Test
    fun namesAndPhotosThatFailAreReadAgainTogetherAndAPartThatFailsAgainKeepsTheRetry() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(
            names = listOf(failed(SpeciesDetailError.NoConnection)),
            photos = listOf(failed(SpeciesDetailError.Timeout), answered(photosPage(3))),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()
        assertEquals(SpeciesPart.Failed, viewModel.content.names)
        assertEquals(SpeciesPhotos.Failed, viewModel.content.photos)
        assertEquals(SpeciesPart.Loaded(coquelicotDescription), viewModel.content.description)

        viewModel.onAction(SpeciesDetailAction.OnRetryParts)
        advanceUntilIdle()

        assertEquals(SpeciesPhotos.Loaded(photosPage(3)), viewModel.content.photos)
        assertEquals(SpeciesPart.Failed, viewModel.content.names)
        assertTrue(viewModel.content.hasFailedParts)
        assertEquals(listOf(1, 2, 1, 2), listOf(repository.taxonReads, repository.namesReads, repository.descriptionReads, repository.photosReads))
    }

    @Test
    fun theNamesAndTheSectionsAreShownWhileThePhotosReadStillWaits() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(photos = listOf(answered(photosPage(20))), photosDelayMs = 4_000)
        val viewModel = viewModel(repository)

        runCurrent()
        assertEquals(SpeciesPart.Loaded(coquelicotDescription), viewModel.content.description)
        assertEquals(SpeciesPart.Loaded(coquelicotNames), viewModel.content.names)
        assertEquals(SpeciesPhotos.Loading, viewModel.content.photos)

        advanceTimeBy(4_000); runCurrent()
        assertEquals(SpeciesPhotos.Loaded(photosPage(20)), viewModel.content.photos)
        assertEquals(1, repository.photosReads)
    }

    @Test
    fun photosStillFetchedAreReadAgainThreeSecondsAfterTheAnswerAndShownWhenTheyArrive() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(photos = listOf(pendingPage, answered(photosPage(20))))
        val viewModel = viewModel(repository)

        runCurrent()
        assertEquals(SpeciesPhotos.Loading, viewModel.content.photos)
        assertEquals(1, repository.photosReads)
        advanceTimeBy(2_999); runCurrent()
        assertEquals(1, repository.photosReads)
        advanceTimeBy(1); runCurrent()

        assertEquals(2, repository.photosReads)
        assertEquals(SpeciesPhotos.Loaded(photosPage(20)), viewModel.content.photos)
        advanceUntilIdle()
        assertEquals(2, repository.photosReads)
        assertEquals(1, repository.taxonReads)
    }

    @Test
    fun afterTheThirdSilentReadTheSpeciesIsShownWithoutPhotosAndNothingIsReadAgain() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(photos = listOf(pendingPage))
        val viewModel = viewModel(repository)

        advanceTimeBy(8_999); runCurrent()
        assertEquals(3, repository.photosReads)
        assertEquals(SpeciesPhotos.Loading, viewModel.content.photos)
        advanceTimeBy(1); runCurrent()
        assertEquals(4, repository.photosReads)
        assertEquals(SpeciesPhotos.None, viewModel.content.photos)

        advanceUntilIdle()
        assertEquals(4, repository.photosReads)
        assertFalse(viewModel.content.hasFailedParts)
    }

    @Test
    fun noPhotoAndNothingBeingFetchedIsNotReadAgain() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(photos = listOf(answered(photosPage(0))))
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertEquals(SpeciesPhotos.None, viewModel.content.photos)
        assertEquals(1, repository.photosReads)
    }

    @Test
    fun aSilentReadThatFailsStopsTheReads() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(photos = listOf(pendingPage, failed(SpeciesDetailError.NoConnection)))
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        assertEquals(2, repository.photosReads)
        assertEquals(SpeciesPhotos.None, viewModel.content.photos)
        assertFalse(viewModel.content.hasFailedParts)
    }

    @Test
    fun leavingTheScreenStopsTheSilentReads() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(photos = listOf(pendingPage))
        val viewModel = viewModel(repository)
        runCurrent()

        viewModel.viewModelScope.coroutineContext[Job]!!.cancel()
        advanceUntilIdle()

        assertEquals(1, repository.photosReads)
    }

    @Test
    fun aRetryOfTheWholeDetailStopsTheSilentReadsOfTheFormerLoad() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(photos = listOf(pendingPage, answered(photosPage(0))))
        val viewModel = viewModel(repository)
        runCurrent()

        viewModel.onAction(SpeciesDetailAction.OnRetry)
        advanceUntilIdle()

        assertEquals(2, repository.photosReads)
        assertEquals(SpeciesPhotos.None, viewModel.content.photos)
    }

    @Test
    fun aPartReadFromTheDeviceRaisesTheNoticeAndItsPhotosAreNotReadAgain() = runTest(dispatcher) {
        val repository = FakeSpeciesDetailRepository(
            taxon = listOf(answered(coquelicotTaxon(), fromDevice = true)),
            photos = listOf(answered(photosPage(0, pending = true), fromDevice = true)),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        assertTrue(viewModel.content.isFromDevice)
        assertEquals(SpeciesPhotos.None, viewModel.content.photos)
        assertEquals(1, repository.photosReads)

        val onlyDescription = viewModel(FakeSpeciesDetailRepository(description = listOf(answered(coquelicotDescription, fromDevice = true))))
        advanceUntilIdle()
        assertTrue(onlyDescription.content.isFromDevice)
    }

    @Test
    fun aTapOnALineOpensTheSheetOfItsSourcesAndDismissingClosesIt() = runTest(dispatcher) {
        val viewModel = viewModel(FakeSpeciesDetailRepository())
        advanceUntilIdle()
        val line = SheetLine("Saison de floraison", "Mai à août", verified = true, sources = listOf(FLORA_BOOK))

        viewModel.onAction(SpeciesDetailAction.OnLineClick(line))
        assertEquals(line, viewModel.content.sourcesOf)

        viewModel.onAction(SpeciesDetailAction.OnSourcesDismissed)
        assertNull(viewModel.content.sourcesOf)
    }
}
