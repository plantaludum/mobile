package org.plantaludum.mobileapp.features.`my-quizzes`.data

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuiz
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizPhoto
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesPreview
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.QuizVisibility
import kotlin.time.Instant

/** The value of the `visibility` parameter of the search for this visibility. */
internal fun QuizVisibility.toSearchParameter(): String = when (this) {
    QuizVisibility.PUBLIC -> QuizDtoOut.Visibility.GLOBAL.value
    QuizVisibility.PRIVATE -> QuizDtoOut.Visibility.PRIVATE.value
    QuizVisibility.UNLISTED -> QuizDtoOut.Visibility.UNLISTED.value
    QuizVisibility.FRIENDS -> QuizDtoOut.Visibility.FRIEND.value
}

internal fun QuizDtoOut.toMyQuiz() = MyQuiz(
    id = id,
    name = name,
    plantCount = species.size,
    photo = species.firstNotNullOfOrNull { it.preview }?.let { MyQuizPhoto(it.url, it.attributionText, it.licenseType) },
    visibility = when (visibility) {
        QuizDtoOut.Visibility.GLOBAL -> QuizVisibility.PUBLIC
        QuizDtoOut.Visibility.UNLISTED -> QuizVisibility.UNLISTED
        QuizDtoOut.Visibility.FRIEND -> QuizVisibility.FRIENDS
        // A visibility that this version does not know is shown as private, the most cautious reading for the author.
        QuizDtoOut.Visibility.PRIVATE, QuizDtoOut.Visibility.UNKNOWN_DEFAULT_OPEN_API -> QuizVisibility.PRIVATE
    },
    updatedAt = serverDateTime(updatedAt),
)

/**
 * The instant of a date of a quiz. The server writes it as a local date and time without a zone,
 * and it runs in UTC, so the value is read as UTC. An offset sent with it, as a later version of
 * the server may do, is read as it is.
 */
internal fun serverDateTime(text: String): Instant? = Instant.parseOrNull(text) ?: try {
    LocalDateTime.parse(text).toInstant(TimeZone.UTC)
} catch (e: IllegalArgumentException) {
    null
}

/*
 * JSON form of the section kept in `account_profile_section`. A property keeps its name for ever;
 * a new one needs a default value, because the rows already kept do not have it.
 */

@Serializable
private class MyQuizPhotoJson(val url: String, val attribution: String? = null, val license: String? = null)

@Serializable
private class MyQuizJson(
    val id: String,
    val name: String,
    val plants: Int,
    val photo: MyQuizPhotoJson? = null,
    val visibility: String,
    val updatedAt: Long? = null,
)

@Serializable
private class MyQuizzesPreviewJson(val total: Int, val quizzes: List<MyQuizJson>)

private val json = Json { ignoreUnknownKeys = true }

internal fun encodePreview(preview: MyQuizzesPreview): String = json.encodeToString(
    MyQuizzesPreviewJson.serializer(),
    MyQuizzesPreviewJson(
        total = preview.total,
        quizzes = preview.quizzes.map { quiz ->
            MyQuizJson(
                id = quiz.id,
                name = quiz.name,
                plants = quiz.plantCount,
                photo = quiz.photo?.let { MyQuizPhotoJson(it.url, it.attributionText, it.licenseType) },
                visibility = quiz.visibility.name,
                updatedAt = quiz.updatedAt?.toEpochMilliseconds(),
            )
        },
    ),
)

/** Throws when [text] is not a section written by [encodePreview]. */
internal fun decodePreview(text: String): MyQuizzesPreview {
    val kept = json.decodeFromString(MyQuizzesPreviewJson.serializer(), text)
    return MyQuizzesPreview(
        total = kept.total,
        quizzes = kept.quizzes.map { quiz ->
            MyQuiz(
                id = quiz.id,
                name = quiz.name,
                plantCount = quiz.plants,
                photo = quiz.photo?.let { MyQuizPhoto(it.url, it.attribution, it.license) },
                visibility = QuizVisibility.entries.firstOrNull { it.name == quiz.visibility } ?: QuizVisibility.PRIVATE,
                updatedAt = quiz.updatedAt?.let(Instant::fromEpochMilliseconds),
            )
        },
    )
}
