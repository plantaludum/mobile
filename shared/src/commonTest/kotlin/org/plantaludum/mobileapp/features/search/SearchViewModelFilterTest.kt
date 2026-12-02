package org.plantaludum.mobileapp.features.search

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.domain.Quiz
import org.plantaludum.mobileapp.features.explore.domain.QuizFilters
import org.plantaludum.mobileapp.features.explore.domain.QuizOrigin
import org.plantaludum.mobileapp.features.explore.domain.QuizPage
import org.plantaludum.mobileapp.features.explore.domain.QuizSort
import org.plantaludum.mobileapp.features.explore.domain.QuizSpecies
import org.plantaludum.mobileapp.features.search.domain.SearchQuizRepository
import org.plantaludum.mobileapp.features.search.presentation.search.SearchAction
import org.plantaludum.mobileapp.features.search.presentation.search.SearchState
import org.plantaludum.mobileapp.features.search.presentation.search.SearchViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private fun searchFilterQuiz(id: String = "r") = Quiz(
    id = id,
    name = "Quiz $id",
    species = listOf(QuizSpecies(1, "Sci 1", "Vern 1")),
    createdAt = "2026-01-01T10:00:00",
)

private fun searchProfile(subject: String?) = UserProfile(
    subject = subject,
    name = "Test User",
    preferredUsername = "test",
    email = "test@example.org",
    emailVerified = true,
    givenName = "Test",
    familyName = "User",
)

/**
 * Filter and sort behaviour of the Search ViewModel: immediate queries on filter change, term
 * preservation, relevance as the default sort and "My quizzes" identification.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelFilterTest {

    private val dispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeProfileSource(initial: UserProfile? = null) : ProfileSource {
        override val profile = MutableStateFlow(initial)
    }

    private class FakeSearchRepository : SearchQuizRepository {
        data class Call(
            val name: String,
            val filters: QuizFilters,
            val authorId: String?,
            val page: Int,
        )

        val calls = mutableListOf<Call>()

        override suspend fun searchQuizzes(
            name: String,
            filters: QuizFilters,
            authorId: String?,
            page: Int,
            size: Int,
        ): Result<QuizPage, DataError.Remote> {
            calls += Call(name, filters, authorId, page)
            return Result.Success(QuizPage(listOf(searchFilterQuiz()), page, totalPages = 1))
        }
    }

    private fun viewModel(
        repo: FakeSearchRepository = FakeSearchRepository(),
        profileSource: FakeProfileSource = FakeProfileSource(),
    ) = SearchViewModel(repo, profileSource)

    @Test
    fun relevanceIsTheDefaultSortWithoutAnExplicitChoice() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)

        vm.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()

        assertEquals(QuizFilters.SearchDefault, vm.state.value.filters)
        assertEquals(QuizSort.RELEVANCE, repo.calls.single().filters.sort)
        assertFalse(vm.state.value.isFiltered)
    }

    @Test
    fun aFilterChangeQueriesImmediatelyWithoutWaitingForTheDebounce() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)

        vm.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        val before = repo.calls.size

        vm.onAction(SearchAction.OnOriginChange(QuizOrigin.OFFICIAL))
        // No advanceTimeBy: a filter change must not wait for the 300 ms typing debounce.
        runCurrent()

        assertEquals(before + 1, repo.calls.size)
        assertEquals(QuizOrigin.OFFICIAL, repo.calls.last().filters.origin)
        assertEquals("flore", repo.calls.last().name, "the term is kept")
        assertEquals("flore", vm.state.value.term)
    }

    @Test
    fun changingTheTermKeepsTheFilters() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)

        vm.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        vm.onAction(SearchAction.OnOriginChange(QuizOrigin.OFFICIAL))
        runCurrent()

        vm.onAction(SearchAction.OnQueryChange("papa"))
        advanceTimeBy(SearchState.DEBOUNCE_MILLIS)
        runCurrent()
        advanceUntilIdle()

        assertEquals("papa", repo.calls.last().name)
        assertEquals(QuizOrigin.OFFICIAL, repo.calls.last().filters.origin)
    }

    @Test
    fun resetKeepsTheTermAndRestartsTheSearch() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)

        vm.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        vm.onAction(SearchAction.OnSortChange(QuizSort.POPULAR))
        runCurrent()
        assertEquals(QuizSort.POPULAR, vm.state.value.filters.sort)

        vm.onAction(SearchAction.OnResetFilters)
        runCurrent()

        assertEquals(QuizFilters.SearchDefault, vm.state.value.filters)
        assertEquals("flore", repo.calls.last().name)
        assertEquals(QuizFilters.SearchDefault, repo.calls.last().filters)
        assertEquals("flore", vm.state.value.term)
    }

    @Test
    fun aShortTermRemembersTheFiltersWithoutQuerying() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)

        vm.onAction(SearchAction.OnQueryChange("f"))
        advanceUntilIdle()
        assertTrue(repo.calls.isEmpty(), "below the threshold nothing is queried")

        vm.onAction(SearchAction.OnSortChange(QuizSort.PLANT_COUNT))
        runCurrent()
        assertTrue(repo.calls.isEmpty(), "a filter change on a short term stays silent")
        assertEquals(QuizSort.PLANT_COUNT, vm.state.value.filters.sort)

        vm.onAction(SearchAction.OnQueryChange("flore"))
        advanceTimeBy(SearchState.DEBOUNCE_MILLIS)
        runCurrent()
        advanceUntilIdle()

        assertEquals(QuizSort.PLANT_COUNT, repo.calls.single().filters.sort)
    }

    @Test
    fun mineSendsTheSignedInAuthorAndIsHiddenWithoutSubject() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val profileSource = FakeProfileSource(searchProfile(subject = "subject-1"))
        val vm = viewModel(repo, profileSource)
        advanceUntilIdle()
        assertTrue(vm.state.value.canFilterMine)

        vm.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        vm.onAction(SearchAction.OnOriginChange(QuizOrigin.MINE))
        runCurrent()

        assertEquals(QuizOrigin.MINE, repo.calls.last().filters.origin)
        assertEquals("subject-1", repo.calls.last().authorId)

        val anonymousRepo = FakeSearchRepository()
        val anonymous = viewModel(anonymousRepo, FakeProfileSource(searchProfile(subject = null)))
        advanceUntilIdle()
        assertFalse(anonymous.state.value.canFilterMine)

        anonymous.onAction(SearchAction.OnQueryChange("flore"))
        advanceUntilIdle()
        anonymous.onAction(SearchAction.OnOriginChange(QuizOrigin.MINE))
        advanceUntilIdle()

        assertEquals(QuizFilters.SearchDefault, anonymous.state.value.filters)
        assertTrue(anonymousRepo.calls.none { it.filters.origin == QuizOrigin.MINE })
    }
}
