package org.plantaludum.mobileapp.features.profile.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.LocaleFormatter
import org.plantaludum.mobileapp.core.ui.components.PhotoThumbnail
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuiz
import org.plantaludum.mobileapp.features.`my-quizzes`.domain.MyQuizzesPreview
import org.plantaludum.mobileapp.features.`my-quizzes`.presentation.components.label
import org.plantaludum.mobileapp.features.profile.presentation.ProfileSection
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PastGame
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.history.components.PastGameRow
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.create_menu_quiz
import plantaludum.shared.generated.resources.games_explore
import plantaludum.shared.generated.resources.play_summary_plants
import plantaludum.shared.generated.resources.profile_game_history
import plantaludum.shared.generated.resources.profile_game_history_empty
import plantaludum.shared.generated.resources.profile_game_history_error
import plantaludum.shared.generated.resources.profile_game_history_loading
import plantaludum.shared.generated.resources.profile_my_quizzes
import plantaludum.shared.generated.resources.profile_my_quizzes_count
import plantaludum.shared.generated.resources.profile_my_quizzes_empty
import plantaludum.shared.generated.resources.profile_my_quizzes_error
import plantaludum.shared.generated.resources.profile_my_quizzes_loading
import plantaludum.shared.generated.resources.profile_retry

internal const val PROFILE_MY_QUIZZES_TITLE_TAG = "profile-my-quizzes-title"
internal const val PROFILE_MY_QUIZZES_LOADING_TAG = "profile-my-quizzes-loading"
internal const val PROFILE_MY_QUIZZES_RETRY_TAG = "profile-my-quizzes-retry"
internal const val PROFILE_CREATE_QUIZ_TAG = "profile-create-quiz"
internal const val PROFILE_GAME_HISTORY_TITLE_TAG = "profile-game-history-title"
internal const val PROFILE_GAME_HISTORY_LOADING_TAG = "profile-game-history-loading"
internal const val PROFILE_GAME_HISTORY_RETRY_TAG = "profile-game-history-retry"
internal const val PROFILE_EXPLORE_TAG = "profile-explore"

internal fun profileQuizTag(quizId: String) = "profile-quiz-$quizId"

/** The title of a section that opens a screen: a heading and a button, with a chevron. */
@Composable
internal fun SectionLink(title: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SectionTitle(
        title = title,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        trailing = { Icon(Lucide.ChevronRight, contentDescription = null, modifier = Modifier.size(20.dp)) },
    )
}

@Composable
internal fun SectionLoading(label: String, tag: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(24.dp).testTag(tag).semantics { contentDescription = label }, strokeWidth = 2.dp)
    }
}

/** A text in place of the content of a section, with one action under it. */
@Composable
internal fun SectionMessage(message: String, action: @Composable () -> Unit = {}) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        action()
    }
}

/**
 * "My quizzes" of a signed-in user: the number of their quizzes in the title, which opens the
 * My quizzes screen, and their latest quizzes in a row of Material cards.
 */
@Composable
internal fun MyQuizzesSection(
    section: ProfileSection<MyQuizzesPreview>,
    onTitleClick: () -> Unit,
    onQuizClick: (quizId: String) -> Unit,
    onCreateClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preview = (section as? ProfileSection.Loaded)?.content
    Column(modifier.fillMaxWidth()) {
        SectionLink(
            // The number is only shown once it is known.
            title = if (preview == null) stringResource(Res.string.profile_my_quizzes)
            else stringResource(Res.string.profile_my_quizzes_count, preview.total),
            onClick = onTitleClick,
            modifier = Modifier.testTag(PROFILE_MY_QUIZZES_TITLE_TAG),
        )
        when {
            section is ProfileSection.Loading ->
                SectionLoading(stringResource(Res.string.profile_my_quizzes_loading), PROFILE_MY_QUIZZES_LOADING_TAG)
            preview == null -> SectionMessage(stringResource(Res.string.profile_my_quizzes_error)) {
                OutlinedButton(onClick = onRetry, modifier = Modifier.testTag(PROFILE_MY_QUIZZES_RETRY_TAG)) {
                    Text(stringResource(Res.string.profile_retry))
                }
            }
            preview.quizzes.isEmpty() -> SectionMessage(stringResource(Res.string.profile_my_quizzes_empty)) {
                Button(onClick = onCreateClick, modifier = Modifier.testTag(PROFILE_CREATE_QUIZ_TAG)) {
                    Text(stringResource(Res.string.create_menu_quiz))
                }
            }
            else -> LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(preview.quizzes, key = { it.id }) { quiz -> MyQuizCard(quiz, onClick = { onQuizClick(quiz.id) }) }
            }
        }
    }
}

/** A quiz of the carousel: one button that reads the name, the plants and the visibility in words. */
@Composable
private fun MyQuizCard(quiz: MyQuiz, onClick: () -> Unit) {
    QuizCarouselCard(
        quizId = quiz.id,
        name = quiz.name,
        plantCount = quiz.plantCount,
        photoUrl = quiz.photo?.url,
        onClick = onClick,
        visibility = stringResource(quiz.visibility.label),
    )
}

/**
 * A quiz of a carousel of a profile: one button that reads the name and the plants, then
 * [visibility] in words when the profile is the one of the author.
 */
@Composable
internal fun QuizCarouselCard(
    quizId: String,
    name: String,
    plantCount: Int,
    photoUrl: String?,
    onClick: () -> Unit,
    visibility: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    Card(onClick = onClick, modifier = Modifier.width(200.dp).testTag(profileQuizTag(quizId)).semantics { role = Role.Button }) {
        PhotoThumbnail(
            url = photoUrl?.let { displayImageUrl(it) },
            modifier = Modifier.fillMaxWidth().height(120.dp).clip(CardDefaults.shape),
        )
        Column(Modifier.padding(16.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = listOfNotNull(pluralStringResource(Res.plurals.play_summary_plants, plantCount, plantCount), visibility)
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** "Game history" of a signed-in user: the title opens the Game history screen, over the last finished games. */
@Composable
internal fun LastGamesSection(
    section: ProfileSection<List<PastGame>>,
    nowEpochMillis: Long,
    formatter: LocaleFormatter,
    onTitleClick: () -> Unit,
    onQuizClick: (quizId: String) -> Unit,
    onExploreClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val games = (section as? ProfileSection.Loaded)?.content
    Column(modifier.fillMaxWidth()) {
        SectionLink(
            title = stringResource(Res.string.profile_game_history),
            onClick = onTitleClick,
            modifier = Modifier.testTag(PROFILE_GAME_HISTORY_TITLE_TAG),
        )
        when {
            section is ProfileSection.Loading ->
                SectionLoading(stringResource(Res.string.profile_game_history_loading), PROFILE_GAME_HISTORY_LOADING_TAG)
            games == null -> SectionMessage(stringResource(Res.string.profile_game_history_error)) {
                OutlinedButton(onClick = onRetry, modifier = Modifier.testTag(PROFILE_GAME_HISTORY_RETRY_TAG)) {
                    Text(stringResource(Res.string.profile_retry))
                }
            }
            games.isEmpty() -> SectionMessage(stringResource(Res.string.profile_game_history_empty)) {
                Button(onClick = onExploreClick, modifier = Modifier.testTag(PROFILE_EXPLORE_TAG)) {
                    Text(stringResource(Res.string.games_explore))
                }
            }
            else -> games.forEach { game ->
                PastGameRow(
                    game = game,
                    day = formatter.relativeDay(game.endedAt.toEpochMilliseconds(), nowEpochMillis),
                    showsPlantCount = false,
                    onClick = { onQuizClick(game.quizId) },
                )
            }
        }
    }
}
