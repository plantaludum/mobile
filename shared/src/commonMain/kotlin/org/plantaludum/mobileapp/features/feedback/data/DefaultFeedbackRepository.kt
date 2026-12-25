package org.plantaludum.mobileapp.features.feedback.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import org.plantaludum.api.sdk.model.SubmitFeedbackDtoIn
import org.plantaludum.mobileapp.core.auth.service.AccountGate
import org.plantaludum.mobileapp.core.data.ApiClient
import org.plantaludum.mobileapp.core.domain.AppVersion
import org.plantaludum.mobileapp.core.domain.DeviceInfo
import org.plantaludum.mobileapp.core.domain.DevicePlatform
import org.plantaludum.mobileapp.core.domain.EmptyResult
import org.plantaludum.mobileapp.core.domain.Result
import org.plantaludum.mobileapp.core.i18n.DeviceLanguage
import org.plantaludum.mobileapp.core.i18n.tag
import org.plantaludum.mobileapp.features.feedback.domain.Feedback
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackError
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackRepository
import org.plantaludum.mobileapp.features.feedback.domain.FeedbackType

/**
 * Sends a feedback through the SDK, with the context of the build and of the device. It writes
 * nothing locally: a feedback that is not sent is not kept.
 *
 * [environment] is `prod` for a production build; any other value is sent as `dev`.
 */
class DefaultFeedbackRepository(
    private val apiClient: ApiClient,
    private val accountGate: AccountGate,
    private val appVersion: AppVersion,
    private val deviceInfo: DeviceInfo,
    private val deviceLanguage: DeviceLanguage,
    private val environment: String,
) : FeedbackRepository {

    // safeCall has no outcome for 429, which the form shows with its own message, so the status is
    // read here.
    override suspend fun send(feedback: Feedback): EmptyResult<FeedbackError> {
        // The request carries the token of the signed-in account, which the API uses for the
        // contact email: a token left by a previous account must be dropped first.
        accountGate.currentSubject()
        val device = deviceInfo.device()
        val body = SubmitFeedbackDtoIn(
            type = feedback.type.toDto(),
            message = feedback.message.trim(),
            contactAllowed = feedback.contactAllowed,
            appVersion = appVersion.name().sendable(),
            platform = when (device.platform) {
                DevicePlatform.Android -> SubmitFeedbackDtoIn.Platform.ANDROID
                DevicePlatform.Ios -> SubmitFeedbackDtoIn.Platform.IOS
            },
            osVersion = device.systemVersion.sendable(),
            deviceModel = device.model.sendable(),
            language = deviceLanguage.tag().sendable(),
            environment = if (environment == "prod") SubmitFeedbackDtoIn.Environment.PROD else SubmitFeedbackDtoIn.Environment.DEV,
        )
        val response = try {
            apiClient.feedback.submitFeedback(body)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(e) { "Feedback request failed" }
            return Result.Error(FeedbackError.Network)
        }
        return when (val status = response.status) {
            in 200..299 -> Result.Success(Unit)
            429 -> Result.Error(FeedbackError.TooManyRequests)
            else -> {
                Logger.w { "Unexpected HTTP status $status for the feedback" }
                Result.Error(FeedbackError.Other)
            }
        }
    }
}

// The API refuses a blank context value and one longer than 100 characters. A device that hides a
// value must not make every feedback fail.
private fun String.sendable(): String = trim().take(CONTEXT_MAX_LENGTH).trim().ifEmpty { UNKNOWN }

private fun FeedbackType.toDto(): SubmitFeedbackDtoIn.Type = when (this) {
    FeedbackType.Improvement -> SubmitFeedbackDtoIn.Type.IMPROVEMENT
    FeedbackType.Idea -> SubmitFeedbackDtoIn.Type.IDEA
    FeedbackType.Bug -> SubmitFeedbackDtoIn.Type.BUG
    FeedbackType.Other -> SubmitFeedbackDtoIn.Type.OTHER
}

private const val CONTEXT_MAX_LENGTH = 100
private const val UNKNOWN = "unknown"
