package org.plantaludum.mobileapp.integration.features.profile

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import kotlinx.coroutines.runBlocking
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.profile.presentation.ProfileScreenRoot
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_CREATE_ACCOUNT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_FINISHED_GAMES_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_SIGN_OUT_TAG
import org.plantaludum.mobileapp.features.profile.presentation.components.PROFILE_SPECIES_TAG
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.finishedGame
import org.plantaludum.mobileapp.features.`quiz-play`.savedGame
import org.plantaludum.mobileapp.integration.harness.IntegrationTestScope
import org.plantaludum.mobileapp.integration.harness.integrationTest
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.profile_guest_name
import kotlin.test.Test
import kotlin.test.assertIs

@OptIn(ExperimentalTestApi::class)
class GuestProfileTest {
    @Test
    fun aGuestSeesTheFinishedGameOfTheDeviceThenTheAccountOnceSignedIn() = integrationTest {
        setScreen { ProfileScreenRoot() }

        // Before any game the figures are zeros, not absent.
        awaitText(Res.string.profile_guest_name)
        awaitFigure(PROFILE_FINISHED_GAMES_TAG, "0")
        awaitFigure(PROFILE_SPECIES_TAG, "0")

        // The game is finished through the repository of the game screen, into the real database:
        // the profile is open, so its figures must follow without being opened again.
        val games = app.get<QuizGameRepository>()
        runBlocking {
            assertIs<Result.Success<Unit>>(games.start(savedGame("g1")))
            assertIs<Result.Success<Unit>>(games.complete(finishedGame("g1")))
        }
        awaitFigure(PROFILE_FINISHED_GAMES_TAG, "1")
        // The 8 questions of the game ask 4 plants.
        awaitFigure(PROFILE_SPECIES_TAG, "4")

        app.profile.signIn("user-a", username = "alex")

        awaitText("alex")
        onNodeWithTag(PROFILE_SIGN_OUT_TAG).assertIsDisplayed()
        waitUntil { onAllNodesWithTag(PROFILE_FINISHED_GAMES_TAG).fetchSemanticsNodes().isEmpty() }
        waitUntil { onAllNodesWithTag(PROFILE_CREATE_ACCOUNT_TAG).fetchSemanticsNodes().isEmpty() }
        awaitCalls(0)
    }
}

@OptIn(ExperimentalTestApi::class)
private fun IntegrationTestScope.awaitFigure(tag: String, value: String) {
    waitUntil { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    waitUntil {
        onAllNodesWithTag(tag).fetchSemanticsNodes().any { node ->
            node.config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.text == value }
        }
    }
    onNodeWithTag(tag).performScrollTo().assertIsDisplayed().assertTextContains(value)
}
