package org.plantaludum.mobileapp.features.credits.presentation.`library-detail`

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.credits.domain.LibraryError
import org.plantaludum.mobileapp.features.credits.domain.LibraryRepository

class LibraryDetailViewModel(
    private val libraryId: String,
    private val repository: LibraryRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(LibraryDetailState())
    val state: StateFlow<LibraryDetailState> = _state.asStateFlow()

    init {
        load()
    }

    fun onAction(action: LibraryDetailAction) {
        when (action) {
            LibraryDetailAction.OnRetryClick -> if (_state.value.hasFailed) load()
            // Navigation and the browser, handled by the screen root.
            LibraryDetailAction.OnBackClick, is LibraryDetailAction.OnWebsiteClick -> Unit
        }
    }

    private fun load() {
        _state.value = LibraryDetailState(isLoading = true)
        viewModelScope.launch {
            _state.value = when (val result = repository.library(libraryId)) {
                is Result.Success -> LibraryDetailState(isLoading = false, library = result.data)
                is Result.Error -> when (result.error) {
                    LibraryError.Unreadable -> LibraryDetailState(isLoading = false, hasFailed = true)
                    LibraryError.NotFound -> LibraryDetailState(isLoading = false, isMissing = true)
                }
            }
        }
    }
}
