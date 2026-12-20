package org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.decodeGameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.encode

/**
 * Settings sheet of a game. It proposes the settings of the last game started on this device, and
 * stores the new ones only when a game starts: closing the sheet keeps the previous ones.
 */
class GameSettingsViewModel(private val preferences: UserPreferences) : ViewModel() {

    private val _state = MutableStateFlow(GameSettingsState())
    val state: StateFlow<GameSettingsState> = _state.asStateFlow()

    private val _events = Channel<GameSettingsEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onAction(action: GameSettingsAction) {
        when (action) {
            GameSettingsAction.OnOpen -> proposeLastSettings()
            is GameSettingsAction.OnQuizChange -> _state.update { it.copy(photoCounts = action.photoCounts) }
            is GameSettingsAction.OnTabSelect -> _state.update { it.copy(tab = action.tab) }
            is GameSettingsAction.OnLevelSelect -> _state.update { it.copy(level = action.level) }
            is GameSettingsAction.OnPlantCountChange -> updateCustom { it.copy(plantCount = action.count) }
            is GameSettingsAction.OnPhotosChange -> updateCustom { it.copy(photosPerQuestion = action.count) }
            is GameSettingsAction.OnNamesChange -> updateCustom { it.copy(names = action.names) }
            is GameSettingsAction.OnTimeLimitChange -> updateCustom { it.copy(timeLimited = action.limited) }
            GameSettingsAction.OnStart -> start()
        }
    }

    private fun proposeLastSettings() {
        viewModelScope.launch {
            val last = decodeGameSettings(preferences.lastGameSettings.first())
            _state.update { current ->
                when (last) {
                    is GameSettings.Level -> current.copy(
                        isReady = true,
                        tab = SettingsTab.SIMPLE,
                        level = last.level,
                        wantedCustom = GameLevel.INTERMEDIATE.rules,
                    )
                    is GameSettings.Custom -> current.copy(
                        isReady = true,
                        tab = SettingsTab.ADVANCED,
                        level = GameLevel.INTERMEDIATE,
                        wantedCustom = last.rules,
                    )
                }
            }
        }
    }

    private fun updateCustom(change: (GameRules) -> GameRules) {
        _state.update { it.copy(wantedCustom = change(it.wantedCustom)) }
    }

    private fun start() {
        val current = _state.value
        if (!current.isReady || !current.canPlay) return
        val settings = current.settings
        viewModelScope.launch {
            preferences.setLastGameSettings(settings.encode())
            _events.send(GameSettingsEvent.StartGame(settings))
        }
    }
}
