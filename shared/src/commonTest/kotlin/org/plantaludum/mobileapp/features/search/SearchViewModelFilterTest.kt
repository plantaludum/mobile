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
 * Filter and sort behaviour of the Search ViewModel with the deferred sheet (user feedback
 * 2026-12-04, PLANT-47): choices stay pending until "Apply", which restarts immediately; the
 * sheet's reset only edits the draft; dismissing discards it; relevance is the default sort.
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

    private suspend fun kotlinx.coroutines.test.TestScope.searchOnce(
        vm: SearchViewModel,
        term: String = "flore",
    ) {
        vm.onAction(SearchAction.OnQueryChange(term))
        advanceUntilIdle()
    }

    @Test
    fun relevanceIsTheDefaultSortWithoutAnExplicitChoice() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)

        searchOnce(vm)

        assertEquals(QuizFilters.SearchDefault, vm.state.value.filters)
        assertEquals(QuizSort.RELEVANCE, repo.calls.single().filters.sort)
        assertFalse(vm.state.value.isFiltered)
    }

    @Test
    fun aPendingChoiceDoesNotQueryUntilApply() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)
        searchOnce(vm)
        val before = repo.calls.size

        vm.onAction(SearchAction.OnOpenFilters)
        vm.onAction(SearchAction.OnOriginChange(QuizOrigin.OFFICIAL))
        vm.onAction(SearchAction.OnSortChange(QuizSort.POPULAR))
        runCurrent()

        assertEquals(before, repo.calls.size, "the sheet only edits the draft")
        assertEquals(QuizFilters.SearchDefault, vm.state.value.filters, "applied filters unchanged")
        assertEquals(QuizOrigin.OFFICIAL, vm.state.value.draftFilters.origin)
        assertEquals(QuizSort.POPULAR, vm.state.value.draftFilters.sort)

        vm.onAction(SearchAction.OnApplyFilters)
        // No advanceTimeBy: applying bypasses the typing debounce.
        runCurrent()

        assertEquals(before + 1, repo.calls.size)
        val applied = QuizFilters(QuizOrigin.OFFICIAL, QuizSort.POPULAR)
        assertEquals(applied, vm.state.value.filters)
        assertEquals(applied, repo.calls.last().filters)
        assertEquals("flore", repo.calls.last().name, "the term is kept")
        assertFalse(vm.state.value.isFilterSheetOpen)
    }

    @Test
    fun dismissingTheSheetDiscardsThePendingChoices() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)
        searchOnce(vm)

        vm.onAction(SearchAction.OnOpenFilters)
        vm.onAction(SearchAction.OnOriginChange(QuizOrigin.COMMUNITY))
        vm.onAction(SearchAction.OnDismissFilters)

        assertEquals(QuizFilters.SearchDefault, vm.state.value.filters)
        assertEquals(QuizFilters.SearchDefault, vm.state.value.draftFilters)
        assertFalse(vm.state.value.isFilterSheetOpen)
        assertEquals(1, repo.calls.size, "dismissing never queries")

        // Reopening starts from the applied set, not from the discarded draft.
        vm.onAction(SearchAction.OnOpenFilters)
        assertEquals(QuizFilters.SearchDefault, vm.state.value.draftFilters)
    }

    @Test
    fun changingTheTermKeepsTheAppliedFilters() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)
        searchOnce(vm)

        vm.onAction(SearchAction.OnOpenFilters)
        vm.onAction(SearchAction.OnOriginChange(QuizOrigin.OFFICIAL))
        vm.onAction(SearchAction.OnApplyFilters)
        runCurrent()

        vm.onAction(SearchAction.OnQueryChange("papa"))
        advanceTimeBy(SearchState.DEBOUNCE_MILLIS)
        runCurrent()
        advanceUntilIdle()

        assertEquals("papa", repo.calls.last().name)
        assertEquals(QuizOrigin.OFFICIAL, repo.calls.last().filters.origin)
    }

    @Test
    fun resetInTheSheetOnlyEditsTheDraftUntilApply() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)
        searchOnce(vm)

        vm.onAction(SearchAction.OnOpenFilters)
        vm.onAction(SearchAction.OnSortChange(QuizSort.POPULAR))
        vm.onAction(SearchAction.OnApplyFilters)
        runCurrent()
        assertEquals(QuizSort.POPULAR, vm.state.value.filters.sort)

        vm.onAction(SearchAction.OnOpenFilters)
        vm.onAction(SearchAction.OnResetFilters)
        runCurrent()

        assertEquals(QuizFilters.SearchDefault, vm.state.value.draftFilters)
        assertEquals(QuizSort.POPULAR, vm.state.value.filters.sort, "reset waits for Apply")

        vm.onAction(SearchAction.OnApplyFilters)
        runCurrent()

        assertEquals(QuizFilters.SearchDefault, vm.state.value.filters)
        assertEquals("flore", repo.calls.last().name, "reset keeps the term")
        assertEquals(QuizFilters.SearchDefault, repo.calls.last().filters)
    }

    @Test
    fun theEmptyStateResetClearsTheAppliedFiltersImmediately() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)
        searchOnce(vm)

        vm.onAction(SearchAction.OnOpenFilters)
        vm.onAction(SearchAction.OnOriginChange(QuizOrigin.OFFICIAL))
        vm.onAction(SearchAction.OnApplyFilters)
        runCurrent()

        vm.onAction(SearchAction.OnClearFilters)
        runCurrent()

        assertEquals(QuizFilters.SearchDefault, vm.state.value.filters)
        assertEquals(QuizFilters.SearchDefault, vm.state.value.draftFilters)
        assertEquals("flore", repo.calls.last().name, "the term is kept")
    }

    @Test
    fun aShortTermRemembersTheFiltersWithoutQuerying() = runTest(dispatcher) {
        val repo = FakeSearchRepository()
        val vm = viewModel(repo)

        vm.onAction(SearchAction.OnQueryChange("f"))
        advanceUntilIdle()
        assertTrue(repo.calls.isEmpty(), "below the threshold nothing is queried")

        vm.onAction(SearchAction.OnOpenFilters)
        vm.onAction(SearchAction.OnSortChange(QuizSort.PLANT_COUNT))
        vm.onAction(SearchAction.OnApplyFilters)
        runCurrent()
        assertTrue(repo.calls.isEmpty(), "applying on a short term stays silent")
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

        searchOnce(vm)
        vm.onAction(SearchAction.OnOpenFilters)
        vm.onAction(SearchAction.OnOriginChange(QuizOrigin.MINE))
        vm.onAction(SearchAction.OnApplyFilters)
        runCurrent()

        assertEquals(QuizOrigin.MINE, repo.calls.last().filters.origin)
        assertEquals("subject-1", repo.calls.last().authorId)

        val anonymousRepo = FakeSearchRepository()
        val anonymous = viewModel(anonymousRepo, FakeProfileSource(searchProfile(subject = null)))
        advanceUntilIdle()
        assertFalse(anonymous.state.value.canFilterMine)

        searchOnce(anonymous)
        anonymous.onAction(SearchAction.OnOpenFilters)
        anonymous.onAction(SearchAction.OnOriginChange(QuizOrigin.MINE))
        anonymous.onAction(SearchAction.OnApplyFilters)
        advanceUntilIdle()

        assertEquals(QuizFilters.SearchDefault, anonymous.state.value.filters)
        assertTrue(anonymousRepo.calls.none { it.filters.origin == QuizOrigin.MINE })
    }
}
