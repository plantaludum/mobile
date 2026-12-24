package org.plantaludum.mobileapp.features.favorites.presentation

import org.plantaludum.mobileapp.core.network.ConnectionRestored
import org.plantaludum.mobileapp.core.network.NoConnectionRestored
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.auth.service.ProfileSource
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.explore.domain.QuizRepository
import org.plantaludum.mobileapp.features.explore.presentation.feed.toFeedError
import org.plantaludum.mobileapp.features.favorites.domain.FavoriteRepository

private val PAGE_SIZE = QuizRepository.DEFAULT_PAGE_SIZE

/** Pages fetched in a row when removals shifted the server offsets and a page brought nothing new. */
private const val MAX_EMPTY_PAGE_SKIPS = 3

/**
 * Favorite quizzes screen. Signed in, the server's liked list is the source (newest like first,
 * paginated); anonymous, the local store is, without network. Offline while signed in, the local
 * snapshots are served, and the server list is asked again when the connection is restored.
 */
class FavoritesViewModel(
    private val favoriteRepository: FavoriteRepository,
    private val profileSource: ProfileSource,
    private val connection: ConnectionRestored = NoConnectionRestored,
) : ViewModel() {

    private val _state = MutableStateFlow(FavoritesState())
    val state = _state.asStateFlow()

    private var loadJob: Job? = null
    private var localJob: Job? = null

    // An answer that belongs to a previous account or a previous reload is dropped.
    private var requestToken = 0

    init {
        favoriteRepository.favoriteIds
            .onEach { ids -> _state.update { it.copy(favoriteIds = ids) } }
            .launchIn(viewModelScope)
        profileSource.profile
            .onEach { profile -> _state.update { it.copy(profile = profile) } }
            .map { it?.subject }
            .distinctUntilChanged()
            .onEach { reload() }
            .launchIn(viewModelScope)
        connection.restored.onEach { reloadAfterRestoredConnection() }.launchIn(viewModelScope)
    }

    fun onAction(action: FavoritesAction) {
        when (action) {
            FavoritesAction.OnRetry -> retry()
            FavoritesAction.OnLoadMore -> loadNextPage()
            is FavoritesAction.OnToggleFavorite -> viewModelScope.launch { favoriteRepository.toggle(action.quiz) }
            // Navigation belongs to the screen root.
            FavoritesAction.OnBack, FavoritesAction.OnProfileClick, is FavoritesAction.OnQuizClick, is FavoritesAction.OnAuthorClick -> Unit
        }
    }

    /** The local list of an anonymous user is not a fallback, so it is not loaded again. */
    private fun reloadAfterRestoredConnection() {
        val current = _state.value
        if (current.isFromCache || current.error != null || current.loadMoreError) retry()
    }

    private fun retry() {
        if (_state.value.loadMoreError) {
            _state.update { it.copy(loadMoreError = false) }
            loadNextPage()
        } else {
            reload()
        }
    }

    private fun reload() {
        val token = ++requestToken
        loadJob?.cancel()
        localJob?.cancel()
        _state.update {
            FavoritesState(favoriteIds = it.favoriteIds, profile = it.profile, isLoading = true)
        }
        if (profileSource.profile.value?.subject == null) {
            showLocalFavorites(isFromCache = false)
            return
        }
        loadJob = viewModelScope.launch {
            favoriteRepository.sync()
            when (val result = favoriteRepository.likedPage(0, PAGE_SIZE)) {
                is Result.Success -> if (token == requestToken) {
                    val page = result.data
                    _state.update {
                        it.copy(
                            quizzes = page.quizzes,
                            isLoading = false,
                            hasLoaded = true,
                            page = page.page,
                            totalPages = page.totalPages,
                            endReached = page.page + 1 >= page.totalPages,
                        )
                    }
                }
                is Result.Error -> if (token == requestToken) {
                    Logger.w { "Favorites list unavailable (${result.error}), falling back to the local store" }
                    val local = favoriteRepository.observeFavoriteQuizzes().first()
                    if (local.isEmpty()) {
                        _state.update { it.copy(isLoading = false, hasLoaded = true, error = result.error.toFeedError()) }
                    } else {
                        showLocalFavorites(isFromCache = true)
                    }
                }
            }
        }
    }

    /** Local favorites with a known snapshot, kept live so that a toggle elsewhere shows here too. */
    private fun showLocalFavorites(isFromCache: Boolean) {
        localJob = favoriteRepository.observeFavoriteQuizzes()
            .onEach { local ->
                _state.update {
                    it.copy(
                        quizzes = local,
                        isLoading = false,
                        hasLoaded = true,
                        endReached = true,
                        isFromCache = isFromCache,
                        error = null,
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    /**
     * Removing a favorite shifts the server offsets, so the next page index is derived from what is
     * still shown and duplicates are merged away. A page that brings nothing new is skipped.
     */
    private fun loadNextPage() {
        val current = _state.value
        if (current.isLoading || current.isLoadingMore || current.endReached || current.loadMoreError) return
        if (current.isFromCache || current.visibleQuizzes.isEmpty()) return
        val token = requestToken
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            var pageIndex = maxOf(current.visibleQuizzes.size / PAGE_SIZE, current.page)
            repeat(MAX_EMPTY_PAGE_SKIPS) {
                val result = favoriteRepository.likedPage(pageIndex, PAGE_SIZE)
                if (token != requestToken) return@launch
                when (result) {
                    is Result.Error -> {
                        _state.update { it.copy(isLoadingMore = false, loadMoreError = true) }
                        return@launch
                    }
                    is Result.Success -> {
                        val page = result.data
                        val before = _state.value.quizzes
                        val merged = (before + page.quizzes).distinctBy { it.id }
                        val lastPage = page.quizzes.isEmpty() || page.page + 1 >= page.totalPages
                        _state.update {
                            it.copy(
                                quizzes = merged,
                                page = page.page,
                                totalPages = page.totalPages,
                                endReached = lastPage,
                                isLoadingMore = merged.size == before.size && !lastPage,
                            )
                        }
                        if (merged.size > before.size || lastPage) return@launch
                        pageIndex = page.page + 1
                    }
                }
            }
            _state.update { it.copy(isLoadingMore = false) }
        }
    }
}
