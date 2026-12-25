package org.plantaludum.mobileapp.features.credits.presentation.libraries

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.credits.domain.LibraryRepository

class LibrariesViewModel(private val repository: LibraryRepository) : ViewModel() {

    private val _state = MutableStateFlow(LibrariesState())
    val state: StateFlow<LibrariesState> = _state.asStateFlow()

    init {
        load()
    }

    fun onAction(action: LibrariesAction) {
        when (action) {
            LibrariesAction.OnRetryClick -> if (_state.value.hasFailed) load()
            // Navigation, handled by the screen root.
            LibrariesAction.OnBackClick, is LibrariesAction.OnLibraryClick -> Unit
        }
    }

    private fun load() {
        _state.value = LibrariesState(isLoading = true)
        viewModelScope.launch {
            _state.value = when (val result = repository.libraries()) {
                is Result.Success -> LibrariesState(isLoading = false, libraries = result.data)
                is Result.Error -> LibrariesState(isLoading = false, hasFailed = true)
            }
        }
    }
}
