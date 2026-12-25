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
import org.plantaludum.mobileapp.features.credits.presentation.libraries.LibrariesAction
import org.plantaludum.mobileapp.features.credits.presentation.libraries.LibrariesState
import org.plantaludum.mobileapp.features.credits.presentation.libraries.LibrariesViewModel
import org.plantaludum.mobileapp.features.credits.presentation.libraries.versionAndLicense
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class LibrariesViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val ktor = library("io.ktor:ktor-client-core", "Ktor", "3.5.0")
    private val repository = FakeLibraryRepository(Result.Success(listOf(library("net.openid:appauth", "appauth"), ktor)))

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun theListIsLoadingThenShownInTheOrderOfTheRepository() = runTest(dispatcher) {
        val viewModel = LibrariesViewModel(repository)
        assertEquals(LibrariesState(isLoading = true), viewModel.state.value)

        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(false to false, state.isLoading to state.hasFailed)
        assertEquals(listOf("appauth", "Ktor"), state.libraries.map { it.name })
    }

    @Test
    fun aListThatCannotBeReadShowsAnErrorAndRetryReadsItAgain() = runTest(dispatcher) {
        repository.answer = Result.Error(LibraryError.Unreadable)
        val viewModel = LibrariesViewModel(repository)
        advanceUntilIdle()
        assertEquals(LibrariesState(isLoading = false, hasFailed = true), viewModel.state.value)

        repository.answer = Result.Success(listOf(ktor))
        viewModel.onAction(LibrariesAction.OnRetryClick)
        assertEquals(LibrariesState(isLoading = true), viewModel.state.value)
        advanceUntilIdle()

        assertEquals(LibrariesState(isLoading = false, libraries = listOf(ktor)), viewModel.state.value)
        assertEquals(2, repository.reads)
    }

    @Test
    fun retryDoesNothingOnAListThatIsShown() = runTest(dispatcher) {
        val viewModel = LibrariesViewModel(repository)
        advanceUntilIdle()
        val shown = viewModel.state.value

        viewModel.onAction(LibrariesAction.OnRetryClick)
        viewModel.onAction(LibrariesAction.OnLibraryClick(ktor.id))
        viewModel.onAction(LibrariesAction.OnBackClick)
        advanceUntilIdle()

        assertEquals(shown, viewModel.state.value)
        assertEquals(1, repository.reads)
    }

    @Test
    fun theLineOfALibraryHoldsItsVersionAndItsLicenceWhenTheyAreKnown() {
        assertEquals("3.5.0 · $APACHE_NAME", ktor.versionAndLicense())
        assertEquals("3.5.0", ktor.copy(licenseName = null).versionAndLicense())
        assertEquals(APACHE_NAME, ktor.copy(version = null).versionAndLicense())
        assertEquals("", ktor.copy(version = null, licenseName = null).versionAndLicense())
    }
}
