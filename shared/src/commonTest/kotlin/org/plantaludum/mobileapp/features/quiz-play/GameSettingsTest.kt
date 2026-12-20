package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.fittedTo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameSettingsTest {

    @Test
    fun discoveryPlaysFivePlantsWithThreePhotosBothNamesAndNoLimit() {
        assertEquals(GameRules(5, 3, NameDisplay.BOTH, timeLimited = false), GameLevel.DISCOVERY.rules)
    }

    @Test
    fun intermediatePlaysEightPlantsWithTwoPhotosBothNamesAndNoLimit() {
        assertEquals(GameRules(8, 2, NameDisplay.BOTH, timeLimited = false), GameLevel.INTERMEDIATE.rules)
    }

    @Test
    fun expertPlaysEveryPlantWithOnePhotoScientificNamesAndTheLimit() {
        val rules = GameLevel.EXPERT.rules
        assertEquals(1, rules.photosPerQuestion)
        assertEquals(NameDisplay.SCIENTIFIC, rules.names)
        assertTrue(rules.timeLimited)
        assertEquals(10, rules.plantsPlayed(playablePlants = 10))
        assertEquals(37, rules.plantsPlayed(playablePlants = 37))
    }

    @Test
    fun aLevelLargerThanTheQuizPlaysAllItsPlayablePlants() {
        assertEquals(6, GameLevel.INTERMEDIATE.rules.plantsPlayed(playablePlants = 6))
        assertEquals(8, GameLevel.INTERMEDIATE.rules.plantsPlayed(playablePlants = 12))
    }

    @Test
    fun theFirstSettingsAreIntermediate() {
        assertEquals(GameSettings.Level(GameLevel.INTERMEDIATE), GameSettings.Default)
    }

    @Test
    fun onlyPlantsWithAPhotoArePlayable() {
        val quiz = playableQuiz(3, 0, 1, 2, 0)
        assertEquals(listOf("1", "3", "4"), quiz.playablePlants.map { it.taxonId })
        assertFalse(quiz.canBePlayed)
        assertTrue(playableQuiz(1, 1, 1, 1, 0).canBePlayed)
    }

    @Test
    fun customValuesAreBroughtBackIntoTheRangeOfTheQuiz() {
        val stored = GameRules(plantCount = 9, photosPerQuestion = 7, names = NameDisplay.COMMON, timeLimited = true)
        assertEquals(stored.copy(plantCount = 6, photosPerQuestion = 3), stored.fittedTo(playablePlants = 6))
        assertEquals(4, stored.copy(plantCount = 1).fittedTo(playablePlants = 6).plantCount)
        assertEquals(4, stored.fittedTo(playablePlants = 4).plantCount)
    }
}
