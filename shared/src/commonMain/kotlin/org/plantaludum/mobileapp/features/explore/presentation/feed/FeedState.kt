package org.plantaludum.mobileapp.features.explore.presentation.feed

import org.plantaludum.mobileapp.core.auth.model.UserProfile
import org.plantaludum.mobileapp.features.explore.domain.Quiz

data class FeedState(
    val quizzes: List<Quiz> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val profile: UserProfile? = null,
)