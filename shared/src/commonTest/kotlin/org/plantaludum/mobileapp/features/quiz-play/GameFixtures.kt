package org.plantaludum.mobileapp.features.`quiz-play`

import org.plantaludum.mobileapp.core.analytics.Analytics
import org.plantaludum.mobileapp.core.analytics.NoOpAnalytics
import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePhotoError
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePhotoRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePreparer
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSync
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PhotoLoader
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SeenPhotoRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toPlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameAction
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameUiState
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.GameViewModel
import kotlin.random.Random

internal data class PhotoRequest(val quizId: String, val photosPerPlant: Int, val seen: Map<String, List<Long>>)

/**
 * The photos of a quiz as the server draws them, without the random order: those never seen
 * first, then the seen ones from the oldest seen. [stock] gives the photos of each plant; without
 * it, [gamePreparer] fills it with the photos of the quiz detail loaded last, and it starts with
 * those of the quiz of `savedGame`, for a replay that loads no detail.
 */
internal class FakeGamePhotoRepository(stock: PlayableQuiz? = null) : GamePhotoRepository {
    val followsTheDetail = stock == null
    var stock: Map<String, List<PlantPhoto>> = (stock ?: playableQuiz(3, 3, 3, 3, 0)).photosByPlant()
    var failure: GamePhotoError? = null
    val requests = mutableListOf<PhotoRequest>()

    override suspend fun draw(quizId: String, photosPerPlant: Int, seen: Map<String, List<Long>>): Result<Map<String, List<PlantPhoto>>, GamePhotoError> {
        requests += PhotoRequest(quizId, photosPerPlant, seen)
        failure?.let { return Result.Error(it) }
        return Result.Success(
            stock.mapValues { (taxonId, photos) ->
                val seenIds = seen[taxonId].orEmpty()
                val (old, new) = photos.partition { it.id in seenIds }
                (new + old.sortedBy { seenIds.indexOf(it.id) }).take(photosPerPlant)
            },
        )
    }
}

internal fun PlayableQuiz.photosByPlant(): Map<String, List<PlantPhoto>> = plants.associate { it.taxonId to it.photos }

/** The seen photos in memory, from the oldest seen to the latest. [marks] lists every write in order. */
internal class FakeSeenPhotoRepository(seen: Map<String, List<Long>> = emptyMap()) : SeenPhotoRepository {
    val seen = seen.mapValues { it.value.toMutableList() }.toMutableMap()
    val marks = mutableListOf<Long>()
    val asked = mutableListOf<List<String>>()

    override suspend fun markSeen(taxonId: String, photoId: Long): EmptyResult<DataError.Local> {
        marks += photoId
        seen.getOrPut(taxonId) { mutableListOf() }.apply {
            remove(photoId)
            add(photoId)
        }
        return Result.Success(Unit)
    }

    override suspend fun seenPhotoIds(taxonIds: List<String>): Map<String, List<Long>> {
        asked += taxonIds
        return seen.filterKeys { it in taxonIds }
    }
}

/**
 * Loads every photo at once, except those of [failing]. With [isHeld], a load waits until the test
 * ends it with [finish]. [started] lists the loads in the order they began.
 */
internal class FakePhotoLoader(var failing: Set<Long> = emptySet(), var isHeld: Boolean = false) : PhotoLoader {
    val started = mutableListOf<Long>()
    private val held = mutableMapOf<Long, CompletableDeferred<Boolean>>()
    val inFlight: Set<Long> get() = held.keys.toSet()

    override suspend fun load(photo: PlantPhoto): Boolean {
        started += photo.id
        if (!isHeld) return photo.id !in failing
        val result = CompletableDeferred<Boolean>()
        held[photo.id] = result
        return result.await()
    }

    fun finish(photoId: Long, loaded: Boolean = true) {
        held.remove(photoId)!!.complete(loaded)
    }

    fun finishAll(loaded: Boolean = true) = inFlight.forEach { finish(it, loaded) }
}

/** Records each request to send the games, with the writes of [games] done before it. */
internal class RecordingGameSync(private val games: FakeQuizGameRepository? = null) : GameSync {
    val writesBeforeEachRequest = mutableListOf<List<String>>()

    override val gamesSent = MutableSharedFlow<Unit>()

    override suspend fun sync() = Unit

    override fun requestSync() {
        writesBeforeEachRequest += games?.writes.orEmpty().toList()
    }
}

/** A preparer whose draws all come from the seed 7. See [FakeGamePhotoRepository] for the photos it serves. */
internal fun gamePreparer(
    quizzes: QuizDetailRepository,
    photos: FakeGamePhotoRepository = FakeGamePhotoRepository(),
    seenPhotos: SeenPhotoRepository = FakeSeenPhotoRepository(),
): GamePreparer {
    val stocking = object : QuizDetailRepository {
        override suspend fun load(quizId: String): QuizDetailResult = quizzes.load(quizId).also { result ->
            if (result is QuizDetailResult.Loaded && photos.followsTheDetail) photos.stock = result.detail.toPlayableQuiz().photosByPlant()
        }
    }
    return GamePreparer(stocking, photos, seenPhotos, Random(7))
}

/** A game of the quiz `q1`, written in the scope of the test and timed by its virtual time. */
internal fun TestScope.newGameViewModel(
    quizzes: QuizDetailRepository,
    games: QuizGameRepository,
    settings: GameSettings,
    resumedGameId: String? = null,
    savedState: SavedStateHandle = SavedStateHandle(),
    announcedPlants: Int = 0,
    photos: FakeGamePhotoRepository = FakeGamePhotoRepository(),
    seenPhotos: SeenPhotoRepository = FakeSeenPhotoRepository(),
    photoLoader: PhotoLoader = FakePhotoLoader(),
    gameSync: GameSync = RecordingGameSync(),
    newGameId: () -> String = { "game" },
    analytics: Analytics = NoOpAnalytics,
) = GameViewModel(
    quizId = "q1",
    initialSettings = settings,
    resumedGameId = resumedGameId,
    announcedPlants = announcedPlants,
    savedState = savedState,
    preparer = gamePreparer(quizzes, photos, seenPhotos),
    games = games,
    photoLoader = photoLoader,
    seenPhotos = seenPhotos,
    gameSync = gameSync,
    appScope = this,
    timeSource = testScheduler.timeSource,
    newGameId = newGameId,
    analytics = analytics,
)

/** Reports the first photo of the question on screen as visible, as the screen does once it is drawn. */
internal fun GameViewModel.showPhoto() {
    val playing = state.value as? GameUiState.Playing ?: return
    val photo = playing.game.question?.photos?.firstOrNull() ?: return
    if (!playing.isPhotoVisible && playing.comparison == null) onAction(GameAction.OnPhotoVisible(photo))
}

/**
 * [action] on a screen that draws each photo at once: the photo of the question on screen is
 * visible before the action and after it. The tests on a question that waits for its photo call
 * `onAction` themselves.
 */
internal fun GameViewModel.perform(action: GameAction) {
    showPhoto()
    onAction(action)
    showPhoto()
}
