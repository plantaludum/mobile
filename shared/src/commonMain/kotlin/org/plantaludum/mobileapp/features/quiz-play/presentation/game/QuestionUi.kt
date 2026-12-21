package org.plantaludum.mobileapp.features.`quiz-play`.presentation.game

import org.jetbrains.compose.resources.StringResource
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameState
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.play_cd_answer_choose
import plantaludum.shared.generated.resources.play_cd_answer_right
import plantaludum.shared.generated.resources.play_cd_answer_validate
import plantaludum.shared.generated.resources.play_cd_answer_wrong
import plantaludum.shared.generated.resources.play_cd_answers_waiting
import plantaludum.shared.generated.resources.play_cd_feedback_skipped
import plantaludum.shared.generated.resources.play_cd_feedback_time_up
import plantaludum.shared.generated.resources.play_feedback_right
import plantaludum.shared.generated.resources.play_feedback_skipped
import plantaludum.shared.generated.resources.play_feedback_time_up
import plantaludum.shared.generated.resources.play_feedback_wrong
import plantaludum.shared.generated.resources.play_hint_choose
import plantaludum.shared.generated.resources.play_hint_validate
import plantaludum.shared.generated.resources.play_skip_not_counted

/** How an answer is drawn. Each mark other than [NONE] has its own colour and, once judged, its own icon. */
enum class AnswerMark { NONE, SELECTED, RIGHT, WRONG }

/** One answer as the screen and the screen reader present it. */
data class AnswerUi(
    val taxonId: String,
    val label: PlantLabel,
    val mark: AnswerMark,
    /** Announced as the action of a tap; null once the answers no longer react. */
    val actionLabel: StringResource?,
    /** Announced with the answer once it is judged. */
    val outcomeLabel: StringResource?,
) {
    val isEnabled: Boolean get() = actionLabel != null
    val isSelected: Boolean get() = mark == AnswerMark.SELECTED
}

/**
 * The answers of the question on screen. While the player can answer, the selected answer offers
 * "Validate" and the others "Choose". Once the right answer is shown, it is marked, and so is a
 * wrong answer that was validated; a selection that was only skipped or timed out is not judged.
 * With [canAnswer] false, no photo of the question is visible yet and the answers do not react.
 */
fun GameState.answersUi(canAnswer: Boolean = true): List<AnswerUi> {
    val question = question ?: return emptyList()
    val outcome = outcome
    return question.answers.map { answer ->
        val mark = when {
            outcome == null -> if (answer.taxonId == selectedTaxonId) AnswerMark.SELECTED else AnswerMark.NONE
            answer.taxonId == question.plant.taxonId -> AnswerMark.RIGHT
            outcome is Outcome.Wrong && outcome.given.taxonId == answer.taxonId -> AnswerMark.WRONG
            else -> AnswerMark.NONE
        }
        AnswerUi(
            taxonId = answer.taxonId,
            label = answer.label,
            mark = mark,
            actionLabel = when {
                outcome != null || !canAnswer -> null
                mark == AnswerMark.SELECTED -> Res.string.play_cd_answer_validate
                else -> Res.string.play_cd_answer_choose
            },
            outcomeLabel = when (mark) {
                AnswerMark.RIGHT -> Res.string.play_cd_answer_right
                AnswerMark.WRONG -> Res.string.play_cd_answer_wrong
                else -> null
            },
        )
    }
}

/** The line under the answers: a hint while the player answers, then what happened. */
data class FeedbackUi(
    /** Displayed text, which never names a plant: the marks on the answers show the right one. */
    val text: StringResource,
    val tone: FeedbackTone,
    /** False when the marks on the answers already say everything on screen. */
    val isShown: Boolean = true,
    /** What a screen reader hears. It takes [rightPlant] when that is set. */
    val spoken: StringResource = text,
    /** Name of the right plant, announced after a question not found. */
    val rightPlant: String? = null,
)

enum class FeedbackTone { HINT, RIGHT, MISSED }

/**
 * With [isPhotoVisible] false, the line says what "Skip" does while the question waits for a
 * photo, and a screen reader also hears that the answers are not available yet.
 */
fun GameState.feedbackUi(isPhotoVisible: Boolean = true): FeedbackUi? {
    val question = question ?: return null
    val rightPlant = question.label.text
    return when (outcome) {
        null -> if (!isPhotoVisible) {
            FeedbackUi(Res.string.play_skip_not_counted, FeedbackTone.HINT, spoken = Res.string.play_cd_answers_waiting)
        } else FeedbackUi(
            text = if (selectedTaxonId == null) Res.string.play_hint_choose else Res.string.play_hint_validate,
            tone = FeedbackTone.HINT,
        )
        Outcome.Right -> FeedbackUi(Res.string.play_feedback_right, FeedbackTone.RIGHT)
        is Outcome.Wrong -> FeedbackUi(
            text = Res.string.play_feedback_wrong,
            tone = FeedbackTone.MISSED,
            isShown = false,
            rightPlant = rightPlant,
        )
        Outcome.Skipped -> FeedbackUi(
            text = Res.string.play_feedback_skipped,
            tone = FeedbackTone.MISSED,
            spoken = Res.string.play_cd_feedback_skipped,
            rightPlant = rightPlant,
        )
        Outcome.TimeUp -> FeedbackUi(
            text = Res.string.play_feedback_time_up,
            tone = FeedbackTone.MISSED,
            spoken = Res.string.play_cd_feedback_time_up,
            rightPlant = rightPlant,
        )
        // Never on screen: passing a question without a photo leads to the next one in the same step.
        Outcome.NotShown -> null
    }
}

/**
 * What a screen reader says of a photo. [plant] stays null until the right answer is shown, so
 * that the description never gives the answer away.
 */
data class PhotoDescription(val number: Int, val count: Int, val plant: String?)

fun GameState.photoDescription(photoIndex: Int): PhotoDescription? {
    val question = question ?: return null
    return PhotoDescription(
        number = photoIndex + 1,
        count = question.photos.size,
        plant = if (outcome == null) null else question.label.text,
    )
}

/** Seconds from which the time left is announced. */
internal const val LAST_SECONDS_ANNOUNCED = 5

/**
 * Whether a screen reader announces this value of the time left. Only the last seconds of a
 * question are announced: reading every second would cover the rest of the screen.
 */
fun announcesTimeLeft(remainingSeconds: Int?, isAnswering: Boolean): Boolean =
    isAnswering && remainingSeconds != null && remainingSeconds in 1..LAST_SECONDS_ANNOUNCED

/** `mm:ss`, with the minutes going past 59 for a very long game. */
fun formatClock(seconds: Long): String {
    val minutes = (seconds / 60).toString().padStart(2, '0')
    val rest = (seconds % 60).toString().padStart(2, '0')
    return "$minutes:$rest"
}
