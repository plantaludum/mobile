package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.analytics.Analytics
import org.plantaludum.mobileapp.core.analytics.AnalyticsEvent
import org.plantaludum.mobileapp.core.analytics.NoOpAnalytics
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePreparation
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GamePreparer
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameClock
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameIntent
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSync
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PhotoLoader
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QUESTION_TIME_LIMIT
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Question
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SavedGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SeenPhotoRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.comparison
import org.plantaludum.mobileapp.features.`quiz-play`.domain.label
import org.plantaludum.mobileapp.features.`quiz-play`.domain.reduce
import org.plantaludum.mobileapp.features.`quiz-play`.domain.status
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toResult
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Pause between two refreshes of the displayed time, and the latest that the end of the limit is noticed. */
internal val CLOCK_TICK = 100.milliseconds

/** Key of the id of the game on screen in the saved state of the destination. */
internal const val SAVED_GAME_ID = "gameId"

/** Photos of the coming questions loaded together. */
internal const val PHOTOS_LOADED_AT_ONCE = 3

/**
 * One game, from its preparation to its result. The rules live in the domain: this class connects
 * the preparer, the reducer and the clock to the screen, and saves the game on the device.
 *
 * The game on screen is found in this order: the id kept in [savedState], so that the system
 * restores the same game after it killed the process; then [resumedGameId], for a game resumed
 * from the Games screen; and only then a new game of [quizId] with the settings of the route.
 *
 * A new game exists on the device only from its first question on: leaving the preparation leaves
 * nothing behind, and the game in progress is abandoned as late as possible. The game is then
 * saved after each change of outcome or of question, and when the screen goes to the background or
 * is left, which only updates its times. The selected answer is never saved. A write runs in
 * [appScope], so that closing the screen does not cancel it, and a failed write is ignored: the
 * game goes on in memory.
 *
 * The photos are loaded ahead of their question, in the order of the game. A question still waits
 * for the screen to report one of its photos as visible: until then its answers do not react and
 * its time does not run. Whether a photo was visible is never saved.
 *
 * The time runs only while a question with a visible photo waits for an answer, no confirmation is
 * open and the screen is in the foreground.
 *
 * [announcedPlants] is the number of plants that the settings announced, or 0 when it is unknown.
 */
@OptIn(ExperimentalUuidApi::class)
class GameViewModel(
    private val quizId: String,
    initialSettings: GameSettings,
    private val resumedGameId: String?,
    announcedPlants: Int,
    private val savedState: SavedStateHandle,
    private val preparer: GamePreparer,
    private val games: QuizGameRepository,
    private val photoLoader: PhotoLoader,
    private val seenPhotos: SeenPhotoRepository,
    private val gameSync: GameSync,
    private val appScope: CoroutineScope,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    private val newGameId: () -> String = { Uuid.random().toString() },
    private val analytics: Analytics = NoOpAnalytics,
) : ViewModel() {

    private val _state = MutableStateFlow<GameUiState>(GameUiState.Loading)
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    private val _events = Channel<GameEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var settings = initialSettings

    /** Kept from the last game prepared or read from the saved game, so that a replay needs no request for the names. */
    private var quiz: PlayableQuiz? = null
    private var gameId: String? = null

    /** Plants that the next game is expected to play: those of the settings, then those of the game before. 0 when unknown. */
    private var announced = announcedPlants

    /** The game that waits behind the preparation for the photos of its question, or for "Play". */
    private var waiting: WaitingGame? = null

    /** Every photo from the question on screen to the last one. A photo that is queued is already [PhotoStatus.LOADING]. */
    private val photoStatus = mutableMapOf<Long, PhotoStatus>()
    private val photoQueue = ArrayDeque<PlantPhoto>()

    /** Parent of every load of a photo, so that leaving or ending the game stops them all at once. */
    private var photoJobs: Job = newPhotoJobs()

    /** Photos already reported as seen for the game on screen, so that each one is written once. */
    private val markedSeen = mutableSetOf<Long>()

    /** The game whose result is shown, kept to open the comparison of a mistake. */
    private var finishedGame: GameState? = null

    /** Settings of the replay that waits for the confirmation to abandon the game in progress. */
    private var pendingReplay: GameSettings? = null
    private var clock = newClock()
    private var isInForeground = false
    private var loadJob: Job? = null
    private var tickerJob: Job? = null

    /** The last write asked for. Each one waits for the one before, so that they reach the device in order. */
    private var lastWrite: Job? = null

    init {
        val savedId = savedState.get<String>(SAVED_GAME_ID) ?: resumedGameId
        if (savedId == null) _state.value = preparing()
        loadJob = viewModelScope.launch {
            val saved = savedId?.let { games.load(it) }?.takeIf { it.status != GameStatus.ABANDONED }
            if (saved != null) resume(saved) else prepare()
        }
    }

    fun onAction(action: GameAction) {
        when (action) {
            is GameAction.OnAnswerTap -> if (isPhotoVisible) play(GameIntent.TapAnswer(action.taxonId))
            GameAction.OnSkip -> play(if (isPhotoVisible) GameIntent.Skip else GameIntent.PassWithoutPhoto)
            GameAction.OnPlay -> playWithFewerPlants()
            is GameAction.OnPhotoVisible -> onPhotoVisible(action.photo)
            is GameAction.OnPhotoFailed -> onPhotoFailed(action.photo)
            is GameAction.OnPhotoRetry -> retryPhoto(action.photo)
            GameAction.OnContinue -> play(GameIntent.Continue)
            GameAction.OnCompare -> compare()
            is GameAction.OnMistakeClick -> reviewMistake(action.questionIndex)
            GameAction.OnCloseComparison -> closeComparison()
            GameAction.OnLeaveClick -> leaveOrAskFirst()
            GameAction.OnBack -> if (!closeComparison()) leaveOrAskFirst()
            GameAction.OnKeepPlaying -> setLeaveConfirmation(open = false)
            GameAction.OnConfirmLeave, GameAction.OnFinish -> leave()
            GameAction.OnRetry -> if (_state.value is GameUiState.Error) retry()
            GameAction.OnReplay -> replay(settings)
            GameAction.OnReplayAtExpert -> replay(GameSettings.Level(GameLevel.EXPERT))
            GameAction.OnConfirmAbandon -> confirmReplay()
            GameAction.OnKeepGameInProgress -> cancelReplay()
            GameAction.OnResume -> {
                isInForeground = true
                syncClock()
            }
            GameAction.OnPause -> {
                isInForeground = false
                syncClock()
                saveTimes()
            }
        }
    }

    private val isPhotoVisible: Boolean get() = (_state.value as? GameUiState.Playing)?.isPhotoVisible == true

    private fun retry() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { prepare() }
    }

    private fun preparing(plants: Int = announced) = GameUiState.Preparing(settings, quiz?.name, plants.takeIf { it > 0 })

    /** Prepares a new game of [quizId] with [settings]. Nothing is written before its first question is shown. */
    private suspend fun prepare() {
        stopLoadingPhotos()
        waiting = null
        _state.value = preparing()
        when (val result = preparer.prepare(quizId, settings.rules, known = quiz)) {
            is GamePreparation.Ready -> onPrepared(result.quiz, GameState(result.questions))
            is GamePreparation.TooFewPlants -> _state.value = GameUiState.TooFewPlants(result.quiz.name)
            GamePreparation.QuizNotFound -> _state.value = GameUiState.NotFound
            is GamePreparation.Failed -> _state.value = GameUiState.Error(result.error)
        }
    }

    private fun onPrepared(prepared: PlayableQuiz, game: GameState) {
        quiz = prepared
        waiting = WaitingGame(game, saved = null)
        val played = game.plantsPlayed
        _state.value = if (played < announced) {
            GameUiState.PlantsRemoved(
                quizName = prepared.name,
                settings = settings,
                plantsWithoutPhoto = prepared.plants.filter { !it.isPlayable }.map { it.label(settings.rules.names) },
                plantsPlayed = played,
                plantsAnnounced = announced,
            )
        } else {
            preparing(played)
        }
        // The photos load behind the message on the plants removed, so that "Play" rarely waits.
        loadPhotosFrom(game)
        showWhenReady()
    }

    private fun playWithFewerPlants() {
        val removed = _state.value as? GameUiState.PlantsRemoved ?: return
        _state.value = preparing(removed.plantsPlayed)
        showWhenReady()
    }

    /** Leaves the preparation for the question of the waiting game, once each of its photos is loaded or has failed. */
    private fun showWhenReady() {
        val ready = waiting ?: return
        if (_state.value !is GameUiState.Preparing) return
        if (ready.game.question?.photos.orEmpty().any { photoStatus[it.id] == PhotoStatus.LOADING }) return
        waiting = null
        if (ready.saved == null) begin(ready.game) else show(ready.saved)
    }

    /**
     * Brings [saved] back: its result at once, or its question where it was left, with its right
     * answer if it was shown, once the photos of this question are loaded.
     */
    private fun resume(saved: SavedGame) {
        quiz = saved.quiz
        settings = saved.settings
        gameId = saved.id
        savedState[SAVED_GAME_ID] = saved.id
        if (saved.state.isFinished) {
            finishedGame = saved.state
            val elapsed = saved.previousQuestionsElapsed + saved.questionElapsed
            _state.value = GameUiState.Finished(saved.quiz.name, saved.state.toResult(settings, elapsed))
            return
        }
        waiting = WaitingGame(saved.state, saved)
        _state.value = preparing(saved.state.plantsPlayed)
        loadPhotosFrom(saved.state)
        showWhenReady()
    }

    private fun show(saved: SavedGame) {
        markedSeen.clear()
        clock = newClock(saved.previousQuestionsElapsed, saved.questionElapsed)
        _state.value = GameUiState.Playing(
            quizName = saved.quiz.name,
            game = saved.state,
            elapsedSeconds = clock.elapsed.inWholeSeconds,
            remainingSeconds = clock.remainingSeconds(),
            photos = statusesOf(saved.state.question),
            isPhotoVisible = false,
        )
        syncClock()
    }

    /** Shows the first question of a new game, which only now exists on the device. */
    private fun begin(game: GameState) {
        val quiz = quiz ?: return
        val id = newGameId()
        gameId = id
        savedState[SAVED_GAME_ID] = id
        finishedGame = null
        markedSeen.clear()
        clock = newClock()
        _state.value = GameUiState.Playing(
            quizName = quiz.name,
            game = game,
            elapsedSeconds = 0,
            remainingSeconds = clock.remainingSeconds(),
            photos = statusesOf(game.question),
            isPhotoVisible = false,
        )
        // The game in progress, if any, is abandoned here and not earlier: a game that could not
        // be prepared, or whose preparation was left, must leave it untouched.
        snapshot(game)?.let { started -> write { games.start(started) } }
        // Here and not in show(): a game that is resumed already started once.
        analytics.capture(AnalyticsEvent.GameStarted(quizId, questionCount = game.questions.size))
        syncClock()
    }

    private fun newPhotoJobs(): Job = SupervisorJob(viewModelScope.coroutineContext.job)

    private fun stopLoadingPhotos() {
        photoJobs.cancel()
        photoJobs = newPhotoJobs()
        photoQueue.clear()
    }

    /**
     * Loads the photos of [game] from its question on screen, in the order of the questions,
     * [PHOTOS_LOADED_AT_ONCE] at a time. The loads belong to `viewModelScope`: closing the screen
     * stops them.
     */
    private fun loadPhotosFrom(game: GameState) {
        stopLoadingPhotos()
        photoStatus.clear()
        val photos = game.questions.drop(game.index).flatMap { it.photos }
        photos.forEach { photoStatus[it.id] = PhotoStatus.LOADING }
        photoQueue.addAll(photos)
        repeat(minOf(PHOTOS_LOADED_AT_ONCE, photos.size)) {
            viewModelScope.launch(photoJobs) {
                while (true) load(photoQueue.removeFirstOrNull() ?: break)
            }
        }
    }

    private suspend fun load(photo: PlantPhoto) {
        val status = if (photoLoader.load(photo)) PhotoStatus.READY else PhotoStatus.FAILED
        setPhotoStatus(photo, status)
        showWhenReady()
    }

    private fun setPhotoStatus(photo: PlantPhoto, status: PhotoStatus) {
        photoStatus[photo.id] = status
        val playing = _state.value as? GameUiState.Playing ?: return
        if (photo.id in playing.photos) _state.value = playing.copy(photos = statusesOf(playing.game.question))
    }

    private fun statusesOf(question: Question?): Map<Long, PhotoStatus> =
        question?.photos.orEmpty().associate { it.id to (photoStatus[it.id] ?: PhotoStatus.READY) }

    /** "Retry" does not wait for its turn in the queue: the player is looking at this photo. */
    private fun retryPhoto(photo: PlantPhoto) {
        if (photoStatus[photo.id] != PhotoStatus.FAILED) return
        setPhotoStatus(photo, PhotoStatus.LOADING)
        viewModelScope.launch(photoJobs) { load(photo) }
    }

    /** The screen could not draw a photo that was loaded, for instance because it left the cache since. */
    private fun onPhotoFailed(photo: PlantPhoto) {
        if (photoStatus[photo.id] == PhotoStatus.READY) setPhotoStatus(photo, PhotoStatus.FAILED)
    }

    /**
     * The screen drew [photo], in a question or in a comparison. It now counts as seen, and the
     * question it belongs to opens: its answers react and its time runs.
     */
    private fun onPhotoVisible(photo: PlantPhoto) {
        val current = _state.value
        if (current !is GameUiState.Playing && current !is GameUiState.Finished) return
        markSeen(photo)
        if (current !is GameUiState.Playing || current.isPhotoVisible || current.comparison != null) return
        if (current.game.question?.photos?.any { it.id == photo.id } != true) return
        _state.value = current.copy(isPhotoVisible = true)
        syncClock()
    }

    private fun markSeen(photo: PlantPhoto) {
        val plant = quiz?.plants?.firstOrNull { plant -> plant.photos.any { it.id == photo.id } } ?: return
        if (!markedSeen.add(photo.id)) return
        appScope.launch { seenPhotos.markSeen(plant.taxonId, photo.id) }
    }

    /** "Replay" starts at once, unless another game is in progress: the player then confirms first. */
    private fun replay(newSettings: GameSettings) {
        val finished = _state.value as? GameUiState.Finished ?: return
        if (finished.isAbandonConfirmationOpen || pendingReplay != null) return
        pendingReplay = newSettings
        viewModelScope.launch {
            // The game that just ended is still in progress on the device until its last write is done.
            lastWrite?.join()
            val current = _state.value as? GameUiState.Finished
            when {
                current == null -> pendingReplay = null
                games.hasGameInProgress() -> _state.value = current.copy(isAbandonConfirmationOpen = true)
                else -> confirmReplay()
            }
        }
    }

    private fun confirmReplay() {
        val newSettings = pendingReplay ?: return
        pendingReplay = null
        if (_state.value !is GameUiState.Finished) return
        settings = newSettings
        // A replay is compared with the game that just ended, not with the settings of the first game.
        announced = finishedGame?.plantsPlayed ?: 0
        retry()
    }

    private fun cancelReplay() {
        pendingReplay = null
        val finished = _state.value as? GameUiState.Finished ?: return
        _state.value = finished.copy(isAbandonConfirmationOpen = false)
    }

    private fun play(intent: GameIntent) {
        val playing = _state.value as? GameUiState.Playing ?: return
        if (playing.isLeaveConfirmationOpen) return
        val next = playing.game.reduce(intent)
        if (next === playing.game) return
        // The clock stops before the state changes, so that the time shown with the answer is final.
        if (!next.isAnswering) clock.pause()
        when {
            next.isFinished -> {
                finishedGame = next
                stopLoadingPhotos()
                _state.value = GameUiState.Finished(playing.quizName, next.toResult(settings, clock.elapsed))
                analytics.capture(
                    AnalyticsEvent.GameFinished(quizId, questionCount = next.questions.size, correctCount = next.rightCount),
                )
            }
            else -> {
                val isNewQuestion = next.index != playing.game.index
                if (isNewQuestion) clock.nextQuestion()
                _state.value = playing.copy(
                    game = next,
                    elapsedSeconds = clock.elapsed.inWholeSeconds,
                    remainingSeconds = clock.remainingSeconds(),
                    comparison = null,
                    photos = if (isNewQuestion) statusesOf(next.question) else playing.photos,
                    isPhotoVisible = playing.isPhotoVisible && !isNewQuestion,
                )
            }
        }
        // A selection alone changes neither the outcomes nor the question, and is never saved.
        if (next.outcomes != playing.game.outcomes || next.index != playing.game.index) saveProgress()
        syncClock()
    }

    private fun compare() {
        val playing = _state.value as? GameUiState.Playing ?: return
        if (playing.isLeaveConfirmationOpen || playing.game.outcome !is Outcome.Wrong) return
        val plants = quiz?.plants ?: return
        _state.value = playing.copy(comparison = playing.game.comparison(playing.game.index, plants))
    }

    private fun reviewMistake(questionIndex: Int) {
        val finished = _state.value as? GameUiState.Finished ?: return
        if (finished.isAbandonConfirmationOpen) return
        val plants = quiz?.plants ?: return
        _state.value = finished.copy(comparison = finishedGame?.comparison(questionIndex, plants))
    }

    /** Returns to the question or to the result behind the comparison; false when none is open. */
    private fun closeComparison(): Boolean = when (val current = _state.value) {
        is GameUiState.Playing if current.comparison != null && !current.isLeaveConfirmationOpen -> {
            _state.value = current.copy(comparison = null)
            true
        }
        is GameUiState.Finished if current.comparison != null -> {
            _state.value = current.copy(comparison = null)
            true
        }
        else -> false
    }

    private fun leaveOrAskFirst() {
        if (_state.value is GameUiState.Playing) setLeaveConfirmation(open = true) else leave()
    }

    private fun setLeaveConfirmation(open: Boolean) {
        val playing = _state.value as? GameUiState.Playing ?: return
        _state.value = playing.copy(isLeaveConfirmationOpen = open)
        syncClock()
    }

    private fun leave() {
        loadJob?.cancel()
        stopLoadingPhotos()
        tickerJob?.cancel()
        clock.pause()
        saveTimes()
        viewModelScope.launch {
            // The screen that comes next reads the games, so it must find this one up to date.
            lastWrite?.join()
            _events.send(GameEvent.Leave)
        }
    }

    /** Saves the times of a game that is played. A finished game was saved when its result appeared. */
    private fun saveTimes() {
        if (_state.value is GameUiState.Playing) saveProgress()
    }

    /** Saves the game on screen: its progress while it is played, its final state once the result is shown. */
    private fun saveProgress() {
        when (val current = _state.value) {
            is GameUiState.Playing -> snapshot(current.game)?.let { game -> write { games.save(game) } }
            is GameUiState.Finished -> finishedGame?.let { snapshot(it) }?.let { game ->
                write {
                    val written = games.complete(game)
                    if (written is Result.Success && game.status == GameStatus.COMPLETED) onGameCompleted()
                }
            }
            else -> Unit
        }
    }

    /**
     * Runs once the final state of a completed game is on the device, so that the sending finds
     * it. A game without any question that counts is abandoned and never gets here.
     */
    private fun onGameCompleted() {
        gameSync.requestSync()
    }

    private fun snapshot(game: GameState): SavedGame? {
        val id = gameId ?: return null
        val quiz = quiz ?: return null
        return SavedGame(
            id = id,
            quiz = quiz,
            settings = settings,
            state = game.copy(selectedTaxonId = null),
            // A finished game has no current question: its whole time counts as past questions.
            previousQuestionsElapsed = if (game.isFinished) clock.elapsed else clock.previousQuestionsElapsed,
            questionElapsed = if (game.isFinished) Duration.ZERO else clock.questionElapsed,
            status = game.status,
        )
    }

    private fun write(block: suspend () -> Unit) {
        val previous = lastWrite
        lastWrite = appScope.launch {
            previous?.join()
            block()
        }
    }

    /**
     * Starts or stops the clock and its ticker, after any change that decides whether the time runs.
     * The ticker is checked on its own, because the clock may already be paused by the caller.
     */
    private fun syncClock() {
        val playing = _state.value as? GameUiState.Playing
        val shouldRun = playing != null && playing.game.isAnswering && playing.isPhotoVisible &&
            !playing.isLeaveConfirmationOpen && isInForeground
        if (shouldRun) {
            clock.resume()
            if (tickerJob?.isActive == true) return
            tickerJob = viewModelScope.launch {
                while (true) {
                    delay(CLOCK_TICK)
                    onTick()
                }
            }
        } else {
            clock.pause()
            tickerJob?.cancel()
            tickerJob = null
            refreshTime()
        }
    }

    private fun onTick() {
        if (clock.remaining?.let { it <= Duration.ZERO } == true) play(GameIntent.TimeUp) else refreshTime()
    }

    private fun refreshTime() {
        val playing = _state.value as? GameUiState.Playing ?: return
        _state.value = playing.copy(elapsedSeconds = clock.elapsed.inWholeSeconds, remainingSeconds = clock.remainingSeconds())
    }

    private fun newClock(previousQuestions: Duration = Duration.ZERO, question: Duration = Duration.ZERO) =
        GameClock(timeSource, QUESTION_TIME_LIMIT.takeIf { settings.rules.timeLimited }, previousQuestions, question)

    /** Rounded up, so that the display reaches 0 only when the time is really up. */
    private fun GameClock.remainingSeconds(): Int? =
        remaining?.let { ((it + 1.seconds - 1.milliseconds).inWholeSeconds).toInt().coerceAtLeast(0) }
}

/** A game behind the preparation. [saved] is the game to resume, or null for a new game, which is not on the device yet. */
private class WaitingGame(val game: GameState, val saved: SavedGame?)
