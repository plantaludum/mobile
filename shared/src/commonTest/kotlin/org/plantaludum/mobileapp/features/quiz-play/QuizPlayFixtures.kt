package org.plantaludum.mobileapp.features.`quiz-play`

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.preferences.Appearance
import org.plantaludum.mobileapp.core.preferences.PlantNameDisplay
import org.plantaludum.mobileapp.core.preferences.UserPreferences
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.ObservationsAvailability
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetail
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailSpecies
import org.plantaludum.mobileapp.features.`quiz-detail`.speciesObservation
import org.plantaludum.mobileapp.features.`quiz-play`.domain.FinishedGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameInProgress
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameIntent
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizPlant
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RecentQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SavedGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.generateQuestions
import org.plantaludum.mobileapp.features.`quiz-play`.domain.reduce
import org.plantaludum.mobileapp.features.`quiz-play`.domain.status
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal fun plant(
    id: Int,
    photos: Int = 3,
    scientific: String? = "Taxon $id",
    common: String? = "Plant $id",
) = QuizPlant(
    taxonId = "$id",
    scientificName = scientific,
    vernacularName = common,
    photos = List(photos) { PlantPhoto(id = id * 100L + it, url = "https://example.org/$id-$it.jpg", attributionText = "Alex", licenseType = "CC_BY") },
)

/** A quiz whose plants have the given numbers of photos, with ids starting at 1. */
internal fun playableQuiz(vararg photoCounts: Int) = PlayableQuiz(
    id = "q1",
    name = "Quiz q1",
    plants = photoCounts.mapIndexed { index, photos -> plant(index + 1, photos) },
)

/** A quiz detail whose species have the given numbers of images, with ids starting at 1. */
internal fun quizDetailWithPhotos(vararg photoCounts: Int, pending: Set<Int> = emptySet()) = QuizDetail(
    id = "q1", name = "Quiz q1", authorName = "alex", authorId = null, isOfficial = false, createdAt = "2026-01-01T00:00:00",
    species = photoCounts.mapIndexed { index, photos ->
        val id = index + 1
        QuizDetailSpecies(
            taxonId = "$id",
            scientificName = "Taxon $id",
            vernacularName = "Plant $id",
            availability = when {
                id in pending -> ObservationsAvailability.PENDING
                photos == 0 -> ObservationsAvailability.UNAVAILABLE
                else -> ObservationsAvailability.READY
            },
            observations = List(photos) { speciesObservation(id * 100L + it) },
        )
    },
)

internal class FakeUserPreferences(lastGameSettings: String? = null) : UserPreferences {
    private val photos = MutableStateFlow(true)
    override val showSpeciesPhotos: Flow<Boolean> = photos
    override suspend fun setShowSpeciesPhotos(show: Boolean) {
        photos.value = show
    }

    val stored = MutableStateFlow(lastGameSettings)
    override val lastGameSettings: Flow<String?> = stored
    override suspend fun setLastGameSettings(settings: String) {
        stored.value = settings
    }

    override val appearance: Flow<Appearance> = MutableStateFlow(Appearance.System)
    override suspend fun setAppearance(appearance: Appearance) = Unit
    override val plantNameDisplay: Flow<PlantNameDisplay> = MutableStateFlow(PlantNameDisplay.BOTH)
    override suspend fun setPlantNameDisplay(display: PlantNameDisplay) = Unit
}

internal enum class Played { RIGHT, WRONG, SKIPPED, TIME_UP, NOT_SHOWN }

/**
 * A game of 8 questions on a quiz of 5 plants, the last of which has no photo. [played] gives what
 * happened on each question answered, and [continued] tells whether "Continue" followed the last one.
 */
internal fun savedGame(
    id: String = "g1",
    quizId: String = "q1",
    settings: GameSettings = GameSettings.Level(GameLevel.INTERMEDIATE),
    played: List<Played> = emptyList(),
    continued: Boolean = true,
    status: GameStatus = GameStatus.IN_PROGRESS,
    previousQuestions: Duration = 50.seconds,
    question: Duration = 34.seconds,
): SavedGame {
    val quiz = playableQuiz(3, 3, 3, 3, 0).copy(id = quizId, name = "Quiz $quizId")
    var state = GameState(generateQuestions(quiz, settings.rules, Random(7))!!)
    played.forEachIndexed { index, kind ->
        val question = state.question!!
        state = when (kind) {
            // Two taps: the first one selects the answer, the second one validates it.
            Played.RIGHT -> GameIntent.TapAnswer(question.plant.taxonId).let { state.reduce(it).reduce(it) }
            Played.WRONG -> GameIntent.TapAnswer(question.answers.first { it.taxonId != question.plant.taxonId }.taxonId)
                .let { state.reduce(it).reduce(it) }
            Played.SKIPPED -> state.reduce(GameIntent.Skip)
            Played.TIME_UP -> state.reduce(GameIntent.TimeUp)
            Played.NOT_SHOWN -> state.reduce(GameIntent.PassWithoutPhoto)
        }
        if (continued || index < played.lastIndex) state = state.reduce(GameIntent.Continue)
    }
    return SavedGame(id, quiz, settings, state, previousQuestionsElapsed = previousQuestions, questionElapsed = question, status = status)
}

/** A whole game with [right] right answers, then skipped questions, as it is when its result is shown. */
internal fun finishedGame(id: String = "g1", quizId: String = "q1", right: Int = 8, settings: GameSettings = GameSettings.Level(GameLevel.INTERMEDIATE)) =
    savedGame(id, quizId, settings, played = List(8) { if (it < right) Played.RIGHT else Played.SKIPPED }, status = GameStatus.COMPLETED)

/**
 * The games in memory, without accounts. [writes] lists every write in order, and [failWrites]
 * makes each one fail without keeping anything, as a full disk would.
 */
internal class FakeQuizGameRepository(vararg stored: SavedGame) : QuizGameRepository {
    val stored = MutableStateFlow(stored.associateBy { it.id })
    val writes = mutableListOf<String>()
    var failWrites = false
    var recent = MutableStateFlow<List<RecentQuiz>>(emptyList())

    operator fun get(id: String): SavedGame = stored.value.getValue(id)
    val inProgress: List<SavedGame> get() = stored.value.values.filter { it.status == GameStatus.IN_PROGRESS }

    override val gameInProgress: Flow<GameInProgress?> = this.stored.map { games ->
        games.values.lastOrNull { it.status == GameStatus.IN_PROGRESS }?.let { game ->
            GameInProgress(
                gameId = game.id, quizId = game.quiz.id, quizName = game.quiz.name, questionNumber = game.state.index + 1,
                questionCount = game.state.questions.size, settings = game.settings, photo = game.state.question?.photos?.firstOrNull(),
            )
        }
    }
    override val recentQuizzes: Flow<List<RecentQuiz>> get() = recent

    val finished = MutableStateFlow<List<FinishedGame>>(emptyList())
    override fun observeFinishedGames(): Flow<List<FinishedGame>> = finished

    override suspend fun hasGameInProgress() = inProgress.isNotEmpty()
    override suspend fun load(gameId: String): SavedGame? = stored.value[gameId]

    override suspend fun start(game: SavedGame) = write("start:${game.id}") {
        stored.value = stored.value.mapValues { (_, other) ->
            if (other.status == GameStatus.IN_PROGRESS) other.copy(status = GameStatus.ABANDONED) else other
        } + (game.id to game)
    }

    override suspend fun save(game: SavedGame) = write("save:${game.id}") { update(game) }
    override suspend fun complete(game: SavedGame) = write("complete:${game.id}") { update(game.copy(status = game.state.status)) }
    override suspend fun abandon(gameId: String) = write("abandon:$gameId") {
        stored.value[gameId]?.let { update(it.copy(status = GameStatus.ABANDONED)) }
    }

    private fun update(game: SavedGame) {
        if (stored.value[game.id]?.status == GameStatus.IN_PROGRESS) stored.value = stored.value + (game.id to game)
    }

    private fun write(what: String, block: () -> Unit): EmptyResult<DataError.Local> {
        writes += what
        if (failWrites) return Result.Error(DataError.Local.UNKNOWN)
        block()
        return Result.Success(Unit)
    }
}
