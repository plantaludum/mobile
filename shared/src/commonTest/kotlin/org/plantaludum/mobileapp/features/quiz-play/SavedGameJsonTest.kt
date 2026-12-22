package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.features.`quiz-play`.data.local.decodePhoto
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.shownSpeciesIds
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toEntity
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toGameInProgress
import org.plantaludum.mobileapp.features.`quiz-play`.data.local.toSavedGameOrNull
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameRules
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.NameDisplay
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SavedGame
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SavedGameJsonTest {

    private val fresh = savedGame()
    private val firstQuestion = fresh.state.question!!

    private fun roundTrip(game: SavedGame) = game.toEntity(ownerSubject = null, now = 1_000).toSavedGameOrNull()

    @Test
    fun aGameThatJustStartedComesBackUnchanged() {
        assertEquals(fresh, roundTrip(fresh))
    }

    @Test
    fun everyOutcomeComesBackUnchanged() {
        val game = savedGame(played = listOf(Played.WRONG, Played.RIGHT, Played.SKIPPED, Played.TIME_UP))

        val outcomes = game.state.outcomes
        assertIs<Outcome.Wrong>(outcomes[0])
        assertEquals(listOf(Outcome.Right, Outcome.Skipped, Outcome.TimeUp), outcomes.drop(1))
        assertEquals(4, game.state.index)
        assertEquals(game, roundTrip(game))
    }

    @Test
    fun aFinishedGameComesBackUnchanged() {
        val game = finishedGame(right = 6)
        assertTrue(game.state.isFinished)
        assertEquals(game, roundTrip(game))
    }

    @Test
    fun aGameLeftWhileTheRightAnswerIsShownKeepsItsOutcome() {
        val game = savedGame(played = listOf(Played.WRONG), continued = false)
        assertEquals(0, game.state.index)

        val back = roundTrip(game)

        assertEquals(game, back)
        assertNotNull(back!!.state.outcome)
    }

    @Test
    fun aPlantWithoutAPhotoIsKeptAsAWrongAnswer() {
        val back = roundTrip(fresh)!!
        val withoutPhoto = back.quiz.plants.single { it.photos.isEmpty() }
        assertEquals("5", withoutPhoto.taxonId)
        assertEquals("Plant 5", withoutPhoto.vernacularName)
        assertEquals(fresh.quiz.plants, back.quiz.plants)
    }

    @Test
    fun customSettingsAndTheTimesComeBack() {
        val custom = GameSettings.Custom(GameRules(plantCount = 4, photosPerQuestion = 1, names = NameDisplay.COMMON, timeLimited = true))
        val game = savedGame(settings = custom, status = GameStatus.COMPLETED)
        assertEquals(game, roundTrip(game))
    }

    @Test
    fun theRowCarriesWhatListsShow() {
        val game = savedGame(quizId = "q9", played = listOf(Played.WRONG, Played.SKIPPED))
        val entity = game.toEntity(ownerSubject = "user-1", now = 1_000)

        assertEquals("q9", entity.quizId)
        assertEquals("Quiz q9", entity.quizName)
        assertEquals("user-1", entity.ownerSubject)
        assertEquals(2, entity.questionIndex)
        assertEquals(0, entity.rightCount)
        assertEquals(game.state.questions.size, entity.questionCount)
        assertEquals(50_000, entity.elapsedMs)
        assertEquals(34_000, entity.questionElapsedMs)
        // The photo of the card is one of the question reached, not of a question already answered.
        assertEquals(game.state.question!!.photos.first(), decodePhoto(entity.photoJson))
        assertEquals(3, game.toGameInProgress().questionNumber)
    }

    @Test
    fun anUnreadableValueGivesNoGame() {
        val entity = fresh.toEntity(ownerSubject = null, now = 1_000)

        assertNull(entity.copy(contentJson = "not json").toSavedGameOrNull())
        assertNull(entity.copy(contentJson = """{"plants":[],"questions":[]}""").toSavedGameOrNull())
        assertNull(entity.copy(outcomesJson = "[").toSavedGameOrNull())
        assertNull(entity.copy(outcomesJson = """[{"type":"DOUBLED"}]""").toSavedGameOrNull())
        assertNull(entity.copy(outcomesJson = """[{"type":"WRONG","given":"unknown-plant"}]""").toSavedGameOrNull())
        assertNull(entity.copy(status = "PAUSED").toSavedGameOrNull())
        // Two questions ahead of the outcomes: the position does not fit.
        assertNull(entity.copy(questionIndex = 2).toSavedGameOrNull())
        assertNull(decodePhoto("{"))
    }

    @Test
    fun aQuestionThatRefersToAMissingPhotoGivesNoGame() {
        val entity = fresh.toEntity(ownerSubject = null, now = 1_000)
        val photoId = firstQuestion.photos.first().id
        val broken = entity.contentJson.replace("\"photos\":[$photoId", "\"photos\":[987654321")
        assertTrue(broken != entity.contentJson)
        assertNull(entity.copy(contentJson = broken).toSavedGameOrNull())
    }

    @Test
    fun unknownPropertiesOfANewerVersionAreIgnored() {
        val entity = fresh.toEntity(ownerSubject = null, now = 1_000)
        val newer = entity.contentJson.replaceFirst("{", """{"addedLater":true,""")
        assertEquals(fresh, entity.copy(contentJson = newer).toSavedGameOrNull())
    }

    @Test
    fun aQuestionPassedWithoutAPhotoComesBackUnchanged() {
        val game = savedGame(played = listOf(Played.RIGHT, Played.NOT_SHOWN, Played.SKIPPED))
        val entity = game.toEntity(ownerSubject = null, now = 1_000)

        assertEquals(listOf(Outcome.Right, Outcome.NotShown, Outcome.Skipped), game.state.outcomes)
        assertEquals("""[{"type":"RIGHT"},{"type":"NOT_SHOWN"},{"type":"SKIPPED"}]""", entity.outcomesJson)
        assertEquals(1, entity.rightCount)
        assertEquals(game, entity.toSavedGameOrNull())
    }

    @Test
    fun aGameSavedByThePreviousVersionIsStillRead() {
        val game = savedGame(played = listOf(Played.WRONG, Played.RIGHT, Played.SKIPPED, Played.TIME_UP))
        val given = (game.state.outcomes[0] as Outcome.Wrong).given.taxonId
        val entity = game.toEntity(ownerSubject = null, now = 1_000)
        // What the version without NOT_SHOWN wrote for these outcomes.
        val previous = """[{"type":"WRONG","given":"$given"},{"type":"RIGHT"},{"type":"SKIPPED"},{"type":"TIME_UP"}]"""

        assertEquals(previous, entity.outcomesJson)
        assertEquals(game, entity.copy(outcomesJson = previous).toSavedGameOrNull())
    }

    @Test
    fun theSpeciesOfAGameAreThoseOfTheQuestionsThatWereShown() {
        val game = savedGame(played = listOf(Played.RIGHT, Played.NOT_SHOWN, Played.WRONG) + List(5) { Played.NOT_SHOWN })
        val entity = game.toEntity(ownerSubject = null, now = 1_000)
        val shown = listOf(0, 2).map { game.state.questions[it].plant.taxonId }.toSet()

        assertEquals(shown, shownSpeciesIds(entity.contentJson, entity.outcomesJson))
    }

    @Test
    fun aGameThatCannotBeReadHasNoSpecies() {
        val entity = finishedGame().toEntity(ownerSubject = null, now = 1_000)

        assertEquals(emptySet(), shownSpeciesIds("not json", entity.outcomesJson))
        assertEquals(emptySet(), shownSpeciesIds(entity.contentJson, "not json"))
    }
}
