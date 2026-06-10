package org.plantaludum.mobileapp.features.onboarding.presentation.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.onError
import org.plantaludum.mobileapp.core.domain.onSuccess
import org.plantaludum.mobileapp.features.onboarding.domain.PlantRepository

class WelcomeViewModel(
    private val plantRepository: PlantRepository
) : ViewModel() {

    private val _state = MutableStateFlow(WelcomeState())
    val state = _state
        .onStart {
            loadBackgroundPlants()
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            _state.value
        )

    fun onAction(action: WelcomeAction) {
        when (action) {
            else -> {}
        }
    }

    private fun loadBackgroundPlants() = viewModelScope.launch {
        plantRepository
            .getRandomPlants(20)
            .onSuccess { plants ->
                Logger.i { plants.toString() }
                _state.update {
                    it.copy(
                        backgroundPlants = plants
                    )
                }
            }
            .onError {
                Logger.e { it.toString() }
            }
    }

}