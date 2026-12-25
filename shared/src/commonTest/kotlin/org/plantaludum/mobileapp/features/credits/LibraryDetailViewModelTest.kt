package org.plantaludum.mobileapp.features.credits

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.credits.domain.LibraryError
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LibraryDetailAction
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LibraryDetailState
import org.plantaludum.mobileapp.features.credits.presentation.`library-detail`.LibraryDetailViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryDetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val ktor = library("io.ktor:ktor-client-core", "Ktor", "3.5.0", website = "https://ktor.io")
    private val withoutText = library("com.posthog:posthog", "PostHog", "1.4.0", licenseName = "MIT License", licenseText = null)
    private val repository = FakeLibraryRepository(Result.Success(listOf(ktor, withoutText)))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theLibraryOfThePageIsLoadingThenShown() = runTest(dispatcher) {
        val viewModel = LibraryDetailViewModel(ktor.id, repository)
        assertEquals(LibraryDetailState(isLoading = true), viewModel.state.value)

        advanceUntilIdle()

        assertEquals(LibraryDetailState(isLoading = false, library = ktor), viewModel.state.value)
    }

    @Test
    fun aLibraryWithoutALicenceTextIsShownWithTheRest() = runTest(dispatcher) {
        val viewModel = LibraryDetailViewModel(withoutText.id, repository)
        advanceUntilIdle()

        assertEquals(LibraryDetailState(isLoading = false, library = withoutText), viewModel.state.value)
    }

    @Test
    fun anIdentifierThatTheListDoesNotHoldIsMissing() = runTest(dispatcher) {
        val viewModel = LibraryDetailViewModel("swiftpm:AppAuth-iOS", repository)
        advanceUntilIdle()

        assertEquals(LibraryDetailState(isLoading = false, isMissing = true), viewModel.state.value)
    }

    @Test
    fun aListThatCannotBeReadShowsAnErrorAndRetryReadsItAgain() = runTest(dispatcher) {
        repository.answer = Result.Error(LibraryError.Unreadable)
        val viewModel = LibraryDetailViewModel(ktor.id, repository)
        advanceUntilIdle()
        assertEquals(LibraryDetailState(isLoading = false, hasFailed = true), viewModel.state.value)

        repository.answer = Result.Success(listOf(ktor))
        viewModel.onAction(LibraryDetailAction.OnRetryClick)
        advanceUntilIdle()

        assertEquals(LibraryDetailState(isLoading = false, library = ktor), viewModel.state.value)
    }

    @Test
    fun theWebsiteAndBackChangeNothing() = runTest(dispatcher) {
        val viewModel = LibraryDetailViewModel(ktor.id, repository)
        advanceUntilIdle()

        viewModel.onAction(LibraryDetailAction.OnWebsiteClick("https://ktor.io"))
        viewModel.onAction(LibraryDetailAction.OnBackClick)
        viewModel.onAction(LibraryDetailAction.OnRetryClick)
        advanceUntilIdle()

        assertEquals(LibraryDetailState(isLoading = false, library = ktor), viewModel.state.value)
        assertEquals(1, repository.reads)
    }
}
