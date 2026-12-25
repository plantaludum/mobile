package org.plantaludum.mobileapp.features.credits

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.LoadFailure
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PhotoCreditsAction
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PhotoCreditsState
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.PhotoCreditsViewModel
import org.plantaludum.mobileapp.features.credits.presentation.`photo-credits`.publisherAndLicence
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoCreditsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sources = numberedSources(120)
    private val repository = FakePhotoSourcesRepository(sources)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theSourcesAreLoadingThenTheFirst50AreShown() = runTest(dispatcher) {
        val viewModel = PhotoCreditsViewModel(repository)
        assertEquals(PhotoCreditsState(isLoading = true), viewModel.state.value)

        advanceUntilIdle()

        assertEquals(PhotoCreditsState(isLoading = false, sources = sources.take(50)), viewModel.state.value)
        assertEquals(listOf(0), repository.askedPages)
    }

    @Test
    fun theEndOfTheListAddsTheNextPagesUntilTheLastOne() = runTest(dispatcher) {
        val viewModel = PhotoCreditsViewModel(repository)
        advanceUntilIdle()

        viewModel.onAction(PhotoCreditsAction.OnNearEnd)
        assertEquals(true, viewModel.state.value.isLoadingNextPage)
        // A second signal while the page loads asks for nothing more.
        viewModel.onAction(PhotoCreditsAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(sources.take(100), viewModel.state.value.sources)

        viewModel.onAction(PhotoCreditsAction.OnNearEnd)
        advanceUntilIdle()
        viewModel.onAction(PhotoCreditsAction.OnNearEnd)
        advanceUntilIdle()

        assertEquals(PhotoCreditsState(isLoading = false, sources = sources), viewModel.state.value)
        assertEquals(listOf(0, 1, 2), repository.askedPages)
    }

    @Test
    fun noSourceIsAnEmptyListWithoutError() = runTest(dispatcher) {
        repository.sources = emptyList()
        val viewModel = PhotoCreditsViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PhotoCreditsState(isLoading = false), state)
        assertEquals(true, state.hasNoSource)

        viewModel.onAction(PhotoCreditsAction.OnNearEnd)
        viewModel.onAction(PhotoCreditsAction.OnRetryClick)
        advanceUntilIdle()
        assertEquals(listOf(0), repository.askedPages)
    }

    @Test
    fun aMissingConnectionShowsAnErrorAndRetryLoadsTheSources() = runTest(dispatcher) {
        repository.failingPages[0] = DataError.Remote.NO_INTERNET
        val viewModel = PhotoCreditsViewModel(repository)
        advanceUntilIdle()
        assertEquals(PhotoCreditsState(isLoading = false, failure = LoadFailure.NO_CONNECTION), viewModel.state.value)
        assertEquals(false, viewModel.state.value.hasNoSource)

        repository.failingPages.clear()
        viewModel.onAction(PhotoCreditsAction.OnRetryClick)
        assertEquals(PhotoCreditsState(isLoading = true), viewModel.state.value)
        advanceUntilIdle()

        assertEquals(sources.take(50), viewModel.state.value.sources)
        assertEquals(null, viewModel.state.value.failure)
    }

    @Test
    fun tooManyRequestsShowTheErrorOfTheServer() = runTest(dispatcher) {
        repository.failingPages[0] = DataError.Remote.TOO_MANY_REQUESTS
        val viewModel = PhotoCreditsViewModel(repository)
        advanceUntilIdle()

        assertEquals(PhotoCreditsState(isLoading = false, failure = LoadFailure.OTHER), viewModel.state.value)
    }

    @Test
    fun aFailedNextPageKeepsTheListAndItsRetryAddsThePage() = runTest(dispatcher) {
        val viewModel = PhotoCreditsViewModel(repository)
        advanceUntilIdle()
        repository.failingPages[1] = DataError.Remote.NO_INTERNET

        viewModel.onAction(PhotoCreditsAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(PhotoCreditsState(isLoading = false, sources = sources.take(50), hasNextPageFailed = true), viewModel.state.value)

        // The end of the list stays in view: it must not ask again by itself.
        viewModel.onAction(PhotoCreditsAction.OnNearEnd)
        advanceUntilIdle()
        assertEquals(listOf(0, 1), repository.askedPages)

        repository.failingPages.clear()
        viewModel.onAction(PhotoCreditsAction.OnRetryNextPageClick)
        advanceUntilIdle()

        assertEquals(PhotoCreditsState(isLoading = false, sources = sources.take(100)), viewModel.state.value)
    }

    @Test
    fun aSourceAlreadyListedIsNotAddedTwice() = runTest(dispatcher) {
        val viewModel = PhotoCreditsViewModel(repository)
        advanceUntilIdle()
        // A new first source shifts every page by one.
        repository.sources = listOf(inaturalist) + sources

        viewModel.onAction(PhotoCreditsAction.OnNearEnd)
        advanceUntilIdle()

        assertEquals(sources.take(99), viewModel.state.value.sources)
    }

    @Test
    fun theLineOfASourceHoldsItsPublisherAndItsReadableLicenceWhenTheyAreKnown() {
        assertEquals("iNaturalist.org · CC BY-NC", inaturalist.publisherAndLicence())
        assertEquals("CC BY-NC-SA", inaturalist.copy(publisher = null, licenseType = "CC_BY_NC_SA").publisherAndLicence())
        assertEquals("iNaturalist.org", inaturalist.copy(licenseType = null).publisherAndLicence())
        assertEquals("", unreadSource("k").publisherAndLicence())
        assertEquals(listOf("CC0", "CC BY", "CC BY-SA"), listOf("CC0", "CC_BY", "CC_BY_SA").map { inaturalist.copy(publisher = null, licenseType = it).publisherAndLicence() })
    }
}
