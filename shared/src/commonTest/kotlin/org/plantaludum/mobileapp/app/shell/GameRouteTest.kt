package org.plantaludum.mobileapp.app.shell

import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GameRouteTest {

    @Test
    fun aLevelTravelsThroughTheRoute() {
        GameLevel.entries.forEach { level ->
            val settings = GameSettings.Level(level)
            val route = settings.toGameRoute("q1")
            assertEquals("q1", route.quizId)
            assertEquals(settings, route.settings())
        }
    }

    @Test
    fun customSettingsTravelThroughTheRoute() {
        val settings = GameSettings.Custom(GameRules(plantCount = 7, photosPerQuestion = 3, names = NameDisplay.COMMON, timeLimited = true))
        val route = settings.toGameRoute("q1")
        assertNull(route.level)
        assertEquals(settings, route.settings())
    }

    @Test
    fun anUnknownLevelFallsBackToTheValuesOfTheRoute() {
        val route = GameSettings.Level(GameLevel.INTERMEDIATE).toGameRoute("q1").copy(level = "MASTER")
        assertEquals(GameSettings.Custom(GameLevel.INTERMEDIATE.rules), route.settings())
    }
}
