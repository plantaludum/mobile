package org.plantaludum.mobileapp.features.profile.data

import co.touchlab.kermit.Logger
import kotlinx.datetime.LocalDate
import org.plantaludum.api.sdk.model.QuizDtoOut
import org.plantaludum.api.sdk.model.UserProfileDtoOut
import org.plantaludum.api.sdk.model.UserQuizStatisticsDtoOut
import org.plantaludum.mobileapp.core.data.absoluteApiUrl
import org.plantaludum.mobileapp.features.explore.data.network.QuizPageDto
import org.plantaludum.mobileapp.features.profile.domain.AccountWeekDay
import org.plantaludum.mobileapp.features.profile.domain.PublicQuiz
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPage
import org.plantaludum.mobileapp.features.profile.domain.PublicQuizPhoto
import org.plantaludum.mobileapp.features.profile.domain.PublicUserProfile
import org.plantaludum.mobileapp.features.profile.domain.UserPlayFigures
import kotlin.time.Instant

internal fun UserProfileDtoOut.toPublicUserProfile() = PublicUserProfile(
    username = username,
    // A date that cannot be read hides the "Member since" line, and the rest is shown.
    memberSince = memberSince?.let { text ->
        runCatching { Instant.parse(text) }.getOrNull().also { if (it == null) Logger.w { "Member-since date not read" } }
    },
    avatarUrl = absoluteApiUrl(avatarUrl),
)

/** Null when a day of the week has no readable date: the figures are then not shown. */
internal fun UserQuizStatisticsDtoOut.toUserPlayFiguresOrNull(): UserPlayFigures? {
    val days = week.map { day ->
        AccountWeekDay(runCatching { LocalDate.parse(day.date) }.getOrNull() ?: return null, day.completedGameCount)
    }
    return UserPlayFigures(completedGameCount = completedGameCount, week = days)
}

internal fun QuizDtoOut.toPublicQuiz() = PublicQuiz(
    id = id,
    name = name,
    plantCount = species.size,
    photo = species.firstNotNullOfOrNull { it.preview }?.let { PublicQuizPhoto(it.url, it.attributionText, it.licenseType) },
)

internal fun QuizPageDto.toPublicQuizPage() = PublicQuizPage(
    quizzes = items.map { it.toPublicQuiz() },
    page = page,
    totalPages = totalPages,
    total = totalElements.toInt(),
)
