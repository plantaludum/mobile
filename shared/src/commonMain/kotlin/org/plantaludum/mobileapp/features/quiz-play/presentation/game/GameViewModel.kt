package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QUESTION_TIME_LIMIT
import org.plantaludum.mobileapp.features.`quiz-play`.domain.generateQuestions
import org.plantaludum.mobileapp.features.`quiz-play`.domain.reduce
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toPlayableQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.domain.toResult
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** Pause between two refreshes of the displayed time, and the latest that the end of the limit is noticed. */
internal val CLOCK_TICK = 100.milliseconds

/**
 * One game, from the loading of the quiz to its result. The rules live in the domain: this class
 * connects the generator, the reducer and the clock to the screen. The game stays in memory only,
 * so leaving the screen loses it.
 *
 * The time runs only while a question waits for an answer, no confirmation is open and the screen
 * is in the foreground.
 */
class GameViewModel(
    private val quizId: String,
    initialSettings: GameSettings,
    private val repository: QuizDetailRepository,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic,
    private val random: Random = Random.Default,
) : ViewModel() {

    private val _state = MutableStateFlow<GameUiState>(GameUiState.Loading)
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    private val _events = Channel<GameEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var settings = initialSettings

    /** Kept after the first load, so that a replay draws again without a request. */
    private var quiz: PlayableQuiz? = null
    private var clock = newClock()
    private var isInForeground = false
    private var loadJob: Job? = null
    private var tickerJob: Job? = null

    init {
        load()
    }

    fun onAction(action: GameAction) {
        when (action) {
            is GameAction.OnAnswerTap -> play(GameIntent.TapAnswer(action.taxonId))
            GameAction.OnSkip -> play(GameIntent.Skip)
            GameAction.OnContinue -> play(GameIntent.Continue)
            GameAction.OnLeaveClick -> leaveOrAskFirst()
            GameAction.OnKeepPlaying -> setLeaveConfirmation(open = false)
            GameAction.OnConfirmLeave, GameAction.OnFinish -> leave()
            GameAction.OnRetry -> if (_state.value is GameUiState.Error) load()
            GameAction.OnReplay -> replay(settings)
            GameAction.OnReplayAtExpert -> replay(GameSettings.Level(GameLevel.EXPERT))
            GameAction.OnResume -> {
                isInForeground = true
                syncClock()
            }
            GameAction.OnPause -> {
                isInForeground = false
                syncClock()
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        _state.value = GameUiState.Loading
        loadJob = viewModelScope.launch {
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
    }

    private fun startGame() {
        val quiz = quiz ?: return
        val questions = generateQuestions(quiz, settings.rules, random)
        if (questions == null) {
            _state.value = GameUiState.TooFewPlants
            return
        }
        clock = newClock()
        _state.value = GameUiState.Playing(
            quizName = quiz.name,
            game = GameState(questions),
            elapsedSeconds = 0,
            remainingSeconds = clock.remainingSeconds(),
        )
        syncClock()
    }

    private fun replay(newSettings: GameSettings) {
        if (_state.value !is GameUiState.Finished) return
        settings = newSettings
        startGame()
    }

    private fun play(intent: GameIntent) {
        val playing = _state.value as? GameUiState.Playing ?: return
        if (playing.isLeaveConfirmationOpen) return
        val next = playing.game.reduce(intent)
        if (next === playing.game) return
        // The clock stops before the state changes, so that the time shown with the answer is final.
        if (!next.isAnswering) clock.pause()
        when {
            next.isFinished -> _state.value = GameUiState.Finished(playing.quizName, next.toResult(settings, clock.elapsed))
            else -> {
                if (next.index != playing.game.index) clock.nextQuestion()
                _state.value = playing.copy(
                    game = next,
                    elapsedSeconds = clock.elapsed.inWholeSeconds,
                    remainingSeconds = clock.remainingSeconds(),
                )
            }
        }
        syncClock()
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
        viewModelScope.launch { _events.send(GameEvent.Leave) }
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

    private fun newClock() = GameClock(timeSource, QUESTION_TIME_LIMIT.takeIf { settings.rules.timeLimited })

    /** Rounded up, so that the display reaches 0 only when the time is really up. */
    private fun GameClock.remainingSeconds(): Int? =
        remaining?.let { ((it + 1.seconds - 1.milliseconds).inWholeSeconds).toInt().coerceAtLeast(0) }
}
