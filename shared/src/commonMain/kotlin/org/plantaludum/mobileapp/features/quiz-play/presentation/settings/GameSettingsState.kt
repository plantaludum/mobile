package org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings

import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.MIN_PLANTS
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.fittedTo

enum class SettingsTab { SIMPLE, ADVANCED }

data class GameSettingsState(
    /** False until the last settings are read, so that the sheet never shows a default first. */
    val isReady: Boolean = false,
    val tab: SettingsTab = SettingsTab.SIMPLE,
    val level: GameLevel = GameLevel.INTERMEDIATE,
    /**
     * The custom values as stored or as chosen. Their number of plants can exceed the quiz, for
     * instance while its photos are still arriving, so the screen reads [customRules] instead.
     */
    val wantedCustom: GameRules = GameLevel.INTERMEDIATE.rules,
    /** Number of photos of each species of the quiz. */
    val photoCounts: List<Int> = emptyList(),
    /** "Start the game" found a game in progress and asks before abandoning it. */
    val isAbandonConfirmationOpen: Boolean = false,
) {
    val playablePlants: Int get() = photoCounts.count { it > 0 }
    val plantsLeftOut: Int get() = photoCounts.size - playablePlants
    val canPlay: Boolean get() = playablePlants >= MIN_PLANTS

    /** The custom values limited to this quiz. */
    val customRules: GameRules get() = wantedCustom.fittedTo(playablePlants)

    /** The settings of the game that "Start the game" would start. */
    val settings: GameSettings
        get() = when (tab) {
            SettingsTab.SIMPLE -> GameSettings.Level(level)
            SettingsTab.ADVANCED -> GameSettings.Custom(customRules)
        }

    /** Plants that the game of [settings] plays on this quiz, which the game screen compares with what it finds. */
    val announcedPlants: Int get() = settings.rules.plantsPlayed(playablePlants)

    fun summary(level: GameLevel): LevelSummary {
        val plants = level.rules.plantsPlayed(playablePlants)
        return LevelSummary(
            plants = plants,
            playsWholeQuiz = plants == playablePlants,
            questions = plants * 2,
            // The plants are drawn at random, so one plant with a single photo makes the number uncertain.
            questionsAreAMaximum = photoCounts.any { it == 1 },
            photosPerQuestion = level.rules.photosPerQuestion,
            names = level.rules.names,
            timeLimited = level.rules.timeLimited,
        )
    }
}

/** What the one-line description of a level says for this quiz. */
data class LevelSummary(
    val plants: Int,
    /** True when the level plays every playable plant, because it asks for all or for more. */
    val playsWholeQuiz: Boolean,
    val questions: Int,
    val questionsAreAMaximum: Boolean,
    val photosPerQuestion: Int,
    val names: NameDisplay,
    val timeLimited: Boolean,
)

sealed interface GameSettingsAction {
    /**
     * The sheet opens with [proposed], the settings of the last finished game of this quiz, or
     * with those of the last game started on this device when it is null.
     */
    data class OnOpen(val proposed: GameSettings? = null) : GameSettingsAction
    data class OnQuizChange(val photoCounts: List<Int>) : GameSettingsAction
    data class OnTabSelect(val tab: SettingsTab) : GameSettingsAction
    data class OnLevelSelect(val level: GameLevel) : GameSettingsAction
    data class OnPlantCountChange(val count: Int) : GameSettingsAction
    data class OnPhotosChange(val count: Int) : GameSettingsAction
    data class OnNamesChange(val names: NameDisplay) : GameSettingsAction
    data class OnTimeLimitChange(val limited: Boolean) : GameSettingsAction
    data object OnStart : GameSettingsAction

    /** The player accepts to abandon the game in progress, so that the new game starts. */
    data object OnConfirmAbandon : GameSettingsAction

    /** The player keeps the game in progress: the sheet stays open and nothing is stored. */
    data object OnKeepGameInProgress : GameSettingsAction
}

sealed interface GameSettingsEvent {
    /** [announcedPlants] is the number of plants that the sheet said the game would play. */
    data class StartGame(val settings: GameSettings, val announcedPlants: Int) : GameSettingsEvent
}
