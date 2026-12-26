package org.plantaludum.mobileapp.features.`quiz-create`.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.plantaludum.api.sdk.infrastructure.HttpResponse
import org.plantaludum.api.sdk.model.CreateQuizDtoIn
import org.plantaludum.api.sdk.model.QuizDetailDtoOut
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.api.sdk.model.QuizSpeciesDtoIn
import org.plantaludum.api.sdk.model.UpdateQuizDtoIn
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.domain.map
import org.plantaludum.mobileapp.core.domain.onSuccess
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.DraftSpecies
import org.plantaludum.mobileapp.features.`quiz-create`.domain.EditableQuiz
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateError
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizCreateRepository
import org.plantaludum.mobileapp.features.`quiz-create`.domain.QuizVisibilityChoice

/**
 * Creates and edits a quiz through the SDK. The lists show the change at their next load, like any
 * other quiz; only the "My quizzes" section kept for the profile is read again after an edit,
 * because the profile shows what is kept before it asks the server.
 */
class DefaultQuizCreateRepository(
    private val apiClient: ApiClient,
    private val myQuizzes: MyQuizzesRepository,
    private val appScope: CoroutineScope,
) : QuizCreateRepository {

    override suspend fun create(
        name: String,
        visibility: QuizVisibilityChoice,
        taxonIds: List<String>,
    ): Result<String, QuizCreateError> {
        val body = CreateQuizDtoIn(
            name = name,
            visibility = when (visibility) {
                QuizVisibilityChoice.Public -> CreateQuizDtoIn.Visibility.GLOBAL
                QuizVisibilityChoice.Private -> CreateQuizDtoIn.Visibility.PRIVATE
            },
            // No pinned observations: the server chooses the images at play time.
            species = taxonIds.map { QuizSpeciesDtoIn(taxonId = it, observationIds = emptyList()) },
        )
        return request("Quiz creation") { apiClient.quizzes.createQuiz(body) }.map { it.id }
    }

    override suspend fun load(quizId: String): Result<EditableQuiz, QuizCreateError> = coroutineScope {
        // The basic read has the visibility and the pinned observations, the detail has the names.
        val detailRequest = async { request("Quiz detail") { apiClient.quizzes.getQuizDetail(quizId) } }
        val quiz = when (val result = request("Quiz") { apiClient.quizzes.getQuiz(quizId) }) {
            is Result.Error -> {
                detailRequest.cancel()
                return@coroutineScope result
            }
            is Result.Success -> result.data
        }
        detailRequest.await().map { detail -> editableQuiz(quiz, detail) }
    }

    override suspend fun update(
        quizId: String,
        name: String,
        visibility: QuizVisibilityChoice,
        species: List<DraftSpecies>,
    ): EmptyResult<QuizCreateError> {
        val body = UpdateQuizDtoIn(
            name = name,
            visibility = when (visibility) {
                QuizVisibilityChoice.Public -> UpdateQuizDtoIn.Visibility.GLOBAL
                QuizVisibilityChoice.Private -> UpdateQuizDtoIn.Visibility.PRIVATE
            },
            species = species.map { QuizSpeciesDtoIn(taxonId = it.taxonId, observationIds = it.observationIds) },
        )
        return request("Quiz edit") { apiClient.quizzes.updateQuiz(quizId, body) }
            .map { }
            .onSuccess { appScope.launch { myQuizzes.refreshPreview() } }
    }

    // safeCall folds 400, 401, 403 and 404 into UNKNOWN, but the form shows a different message for
    // a refused payload, a session problem and a quiz that is gone, so the status is read here.
    private suspend fun <T : Any> request(label: String, call: suspend () -> HttpResponse<T>): Result<T, QuizCreateError> {
        val response = try {
            call()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(e) { "$label request failed" }
            return Result.Error(QuizCreateError.Network)
        }
        return when (val status = response.status) {
            in 200..299 -> try {
                Result.Success(response.body())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e(e) { "$label answer could not be read" }
                Result.Error(QuizCreateError.Unknown)
            }
            400 -> Result.Error(QuizCreateError.Validation)
            401, 403 -> Result.Error(QuizCreateError.Auth)
            404 -> Result.Error(QuizCreateError.NotFound)
            in 500..599 -> Result.Error(QuizCreateError.Server)
            else -> {
                Logger.w { "Unexpected HTTP status $status for: $label" }
                Result.Error(QuizCreateError.Unknown)
            }
        }
    }
}

private fun editableQuiz(quiz: QuizDtoOut, detail: QuizDetailDtoOut): EditableQuiz {
    val named = detail.species.associateBy { it.taxonId }
    return EditableQuiz(
        name = quiz.name,
        visibility = when (quiz.visibility) {
            QuizDtoOut.Visibility.GLOBAL -> QuizVisibilityChoice.Public
            QuizDtoOut.Visibility.PRIVATE -> QuizVisibilityChoice.Private
            else -> null
        },
        species = quiz.species.map { species ->
            val names = named[species.taxonId]
            DraftSpecies(
                taxonId = species.taxonId,
                vernacularName = names?.vernacularName,
                // A species that the server cannot name shows its id, as on the detail.
                scientificNameFull = names?.scientificName?.takeIf { it.isNotBlank() } ?: species.taxonId,
                observationIds = species.observationIds,
            )
        },
    )
}
