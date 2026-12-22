package org.plantaludum.mobileapp.features.`quiz-play`.data.local

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Answer
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Outcome
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantLabel
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.Question
import org.plantaludum.mobileapp.features.`quiz-play`.domain.QuizPlant

/*
 * JSON form of a saved game. These classes are apart from the domain models, so that renaming a
 * domain field cannot break the games already saved. A property keeps its name for ever; a new one
 * needs a default value, because older rows do not have it.
 */

@Serializable
internal data class PhotoJson(val id: Long, val url: String, val attribution: String, val license: String)

@Serializable
internal data class PlantJson(
    val id: String,
    val scientific: String? = null,
    val common: String? = null,
    val photos: List<PhotoJson> = emptyList(),
)

@Serializable
internal data class LabelJson(val common: String? = null, val scientific: String? = null)

@Serializable
internal data class AnswerJson(val plant: String, val label: LabelJson)

/** [plant] and [photos] are ids of the plants of the same [ContentJson]. */
@Serializable
internal data class QuestionJson(val plant: String, val photos: List<Long>, val answers: List<AnswerJson>)

@Serializable
internal data class ContentJson(val plants: List<PlantJson>, val questions: List<QuestionJson>)

/** [given] is the plant of the answer validated, for [WRONG] only. */
@Serializable
internal data class OutcomeJson(val type: String, val given: String? = null) {
    companion object {
        const val RIGHT = "RIGHT"
        const val WRONG = "WRONG"
        const val SKIPPED = "SKIPPED"
        const val TIME_UP = "TIME_UP"
        const val NOT_SHOWN = "NOT_SHOWN"
    }
}

private val gameJson = Json { ignoreUnknownKeys = true }
private val outcomesSerializer = ListSerializer(OutcomeJson.serializer())

internal fun PlantPhoto.toJson() = PhotoJson(id, url, attributionText, licenseType)
internal fun PhotoJson.toDomain() = PlantPhoto(id = id, url = url, attributionText = attribution, licenseType = license)

internal fun encodePhoto(photo: PlantPhoto?): String? = photo?.let { gameJson.encodeToString(PhotoJson.serializer(), it.toJson()) }

/** The photo of a list, or null when there is none or when it cannot be read: a list then shows a placeholder. */
internal fun decodePhoto(json: String?): PlantPhoto? =
    json?.let { runCatching { gameJson.decodeFromString(PhotoJson.serializer(), it).toDomain() }.getOrNull() }

internal fun encodeContent(plants: List<QuizPlant>, questions: List<Question>): String = gameJson.encodeToString(
    ContentJson.serializer(),
    ContentJson(
        plants = plants.map { plant ->
            PlantJson(plant.taxonId, plant.scientificName, plant.vernacularName, plant.photos.map { it.toJson() })
        },
        questions = questions.map { question ->
            QuestionJson(
                plant = question.plant.taxonId,
                photos = question.photos.map { it.id },
                answers = question.answers.map { AnswerJson(it.taxonId, LabelJson(it.label.common, it.label.scientific)) },
            )
        },
    ),
)

internal data class GameContent(val plants: List<QuizPlant>, val questions: List<Question>)

/** The plants and the questions, or null when the value cannot be read or refers to a plant or a photo it does not hold. */
internal fun decodeContent(json: String): GameContent? = runCatching {
    val content = gameJson.decodeFromString(ContentJson.serializer(), json)
    val plants = content.plants.map { plant ->
        QuizPlant(plant.id, plant.scientific, plant.common, plant.photos.map { it.toDomain() })
    }
    val plantsById = plants.associateBy { it.taxonId }
    val questions = content.questions.map { question ->
        val plant = plantsById.getValue(question.plant)
        val photosById = plant.photos.associateBy { it.id }
        val answers = question.answers.map { Answer(it.plant, PlantLabel(it.plant, it.label.common, it.label.scientific)) }
        Question(
            plant = plant,
            label = answers.first { it.taxonId == plant.taxonId }.label,
            photos = question.photos.map { photosById.getValue(it) }.also { require(it.isNotEmpty()) },
            answers = answers,
        )
    }
    require(questions.isNotEmpty())
    GameContent(plants, questions)
}.getOrNull()

internal fun encodeOutcomes(outcomes: List<Outcome>): String = gameJson.encodeToString(
    outcomesSerializer,
    outcomes.map { outcome ->
        when (outcome) {
            Outcome.Right -> OutcomeJson(OutcomeJson.RIGHT)
            is Outcome.Wrong -> OutcomeJson(OutcomeJson.WRONG, given = outcome.given.taxonId)
            Outcome.Skipped -> OutcomeJson(OutcomeJson.SKIPPED)
            Outcome.TimeUp -> OutcomeJson(OutcomeJson.TIME_UP)
            Outcome.NotShown -> OutcomeJson(OutcomeJson.NOT_SHOWN)
        }
    },
)

/**
 * The outcomes of the first [questions], or null when the value cannot be read, holds an unknown
 * outcome, or gives a wrong answer that its question does not offer.
 */
internal fun decodeOutcomes(json: String, questions: List<Question>): List<Outcome>? = runCatching {
    val stored = gameJson.decodeFromString(outcomesSerializer, json)
    require(stored.size <= questions.size)
    stored.mapIndexed { index, outcome ->
        when (outcome.type) {
            OutcomeJson.RIGHT -> Outcome.Right
            OutcomeJson.WRONG -> Outcome.Wrong(questions[index].answers.first { it.taxonId == outcome.given }.label)
            OutcomeJson.SKIPPED -> Outcome.Skipped
            OutcomeJson.TIME_UP -> Outcome.TimeUp
            OutcomeJson.NOT_SHOWN -> Outcome.NotShown
            else -> error("unknown outcome ${outcome.type}")
        }
    }
}.getOrNull()

/**
 * The plants asked by the questions that have an outcome other than [OutcomeJson.NOT_SHOWN].
 * Empty when the content or the outcomes cannot be read. The photos and the answers are not
 * checked, unlike [decodeContent]: a count of species needs none of them.
 */
internal fun shownSpeciesIds(contentJson: String, outcomesJson: String): Set<String> = runCatching {
    val questions = gameJson.decodeFromString(ContentJson.serializer(), contentJson).questions
    val outcomes = gameJson.decodeFromString(outcomesSerializer, outcomesJson)
    questions.zip(outcomes)
        .filter { (_, outcome) -> outcome.type != OutcomeJson.NOT_SHOWN }
        .map { (question, _) -> question.plant }
        .toSet()
}.getOrDefault(emptySet())
