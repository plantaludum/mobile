package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.plantaludum.mobileapp.core.domain.DataError
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailRepository
import org.plantaludum.mobileapp.features.`quiz-detail`.domain.QuizDetailResult
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameClock
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameIntent
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameLevel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameStatus
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QUESTION_TIME_LIMIT
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizGameRepository
import org.plantaludum.mobileapp.features.`quiz-play`.domain.SavedGame
import org.plantaludum.mobileapp.features.`quiz-play`.domain.comparison
import org.plantaludum.mobileapp.features.`quiz-play`.domain.generateQuestions
import org.plantaludum.mobileapp.features.`quiz-play`.domain.reduce
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toPlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toResult
import kotlin.random.Random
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

/**
 * One game, from the loading of the quiz to its result. The rules live in the domain: this class
 * connects the generator, the reducer and the clock to the screen, and saves the game on the
 * device.
 *
 * The game on screen is found in this order: the id kept in [savedState], so that the system
 * restores the same game after it killed the process; then [resumedGameId], for a game resumed
 * from the Games screen; and only then a new game of [quizId] with the settings of the route.
 *
 * The game is saved when it starts, after each change of outcome or of question, and when the
 * screen goes to the background or is left, which only updates its times. The selected answer is
 * never saved. A write runs in [appScope], so that closing the screen does not cancel it, and a
 * failed write is ignored: the game goes on in memory.
 *
 * The time runs only while a question waits for an answer, no confirmation is open and the screen
 * is in the foreground.
 */
@OptIn(ExperimentalUuidApi::class)
class GameViewModel(
    private val quizId: String,
    initialSettings: GameSettings,
    private val resumedGameId: String?,
    private val savedState: SavedStateHandle,
    private val repository: QuizDetailRepository,
    private val games: QuizGameRepository,
    private val appScope: CoroutineScope,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    private val random: Random = Random.Default,
    private val newGameId: () -> String = { Uuid.random().toString() },
) : ViewModel() {

    private val _state = MutableStateFlow<GameUiState>(GameUiState.Loading)
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    private val _events = Channel<GameEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var settings = initialSettings

    /** Kept after the first load or read from the saved game, so that a replay draws again without a request. */
    private var quiz: PlayableQuiz? = null
    private var gameId: String? = null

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
        loadJob = viewModelScope.launch {
            val savedId = savedState.get<String>(SAVED_GAME_ID) ?: resumedGameId
            val saved = savedId?.let { games.load(it) }?.takeIf { it.status != GameStatus.ABANDONED }
            if (saved != null) resume(saved) else load()
        }
    }

    fun onAction(action: GameAction) {
        when (action) {
            is GameAction.OnAnswerTap -> play(GameIntent.TapAnswer(action.taxonId))
            GameAction.OnSkip -> play(GameIntent.Skip)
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

    private fun retry() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { load() }
    }

    private suspend fun load() {
        _state.value = GameUiState.Loading
        when (val result = repository.load(quizId)) {
            is QuizDetailResult.Loaded -> {
                quiz = result.detail.toPlayableQuiz()
                startGame()
            }
            // The snapshot of a favorite has one photo per plant at most, which is too few for a game.
            is QuizDetailResult.OfflineSnapshot -> _state.value = GameUiState.Error(DataError.Remote.NO_INTERNET)
            QuizDetailResult.NotFound -> _state.value = GameUiState.NotFound
            is QuizDetailResult.Error -> _state.value = GameUiState.Error(result.error)
        }
    }

    /** Shows [saved] where it was left: on its question, with its right answer if it was shown, or on its result. */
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
        clock = newClock(saved.previousQuestionsElapsed, saved.questionElapsed)
        _state.value = GameUiState.Playing(
            quizName = saved.quiz.name,
            game = saved.state,
            elapsedSeconds = clock.elapsed.inWholeSeconds,
            remainingSeconds = clock.remainingSeconds(),
        )
        syncClock()
    }

    private fun startGame() {
        val quiz = quiz ?: return
        val questions = generateQuestions(quiz, settings.rules, random)
        if (questions == null) {
            _state.value = GameUiState.TooFewPlants
            return
        }
        val id = newGameId()
        gameId = id
        savedState[SAVED_GAME_ID] = id
        finishedGame = null
        clock = newClock()
        val game = GameState(questions)
        _state.value = GameUiState.Playing(
            quizName = quiz.name,
            game = game,
            elapsedSeconds = 0,
            remainingSeconds = clock.remainingSeconds(),
        )
        // The game in progress, if any, is abandoned here and not earlier: a quiz that failed to
        // load must leave it untouched.
        snapshot(game)?.let { started -> write { games.start(started) } }
        syncClock()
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
        startGame()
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
                _state.value = GameUiState.Finished(playing.quizName, next.toResult(settings, clock.elapsed))
            }
            else -> {
                if (next.index != playing.game.index) clock.nextQuestion()
                _state.value = playing.copy(
                    game = next,
                    elapsedSeconds = clock.elapsed.inWholeSeconds,
                    remainingSeconds = clock.remainingSeconds(),
                    comparison = null,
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
            is GameUiState.Finished -> finishedGame?.let { snapshot(it) }?.let { game -> write { games.complete(game) } }
            else -> Unit
        }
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
            status = if (game.isFinished) GameStatus.COMPLETED else GameStatus.IN_PROGRESS,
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
        val shouldRun = playing != null && playing.game.isAnswering && !playing.isLeaveConfirmationOpen && isInForeground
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
