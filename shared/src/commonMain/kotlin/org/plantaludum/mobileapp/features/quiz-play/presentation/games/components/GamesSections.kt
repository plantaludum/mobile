package org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.composables.icons.lucide.Binoculars
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Flower
import com.composables.icons.lucide.ImageOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCw
import com.composables.icons.lucide.Trees
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.plantaludum.mobileapp.core.i18n.RelativeDay
import org.plantaludum.mobileapp.core.ui.components.SectionTitle
import org.plantaludum.mobileapp.features.explore.domain.displayImageUrl
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameInProgress
import org.plantaludum.mobileapp.features.`quiz-play`.domain.GameSettings
import org.plantaludum.mobileapp.features.`quiz-play`.domain.PlantPhoto
import org.plantaludum.mobileapp.features.`quiz-play`.domain.RecentQuiz
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.game.components.photoCredit
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.FavoriteCard
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.games.QuizPhotoCredit
import org.plantaludum.mobileapp.features.`quiz-play`.presentation.settings.label
import plantaludum.shared.generated.resources.Res
import plantaludum.shared.generated.resources.favorites_title
import plantaludum.shared.generated.resources.games_day_today
import plantaludum.shared.generated.resources.games_day_yesterday
import plantaludum.shared.generated.resources.games_cd_replay
import plantaludum.shared.generated.resources.games_explore
import plantaludum.shared.generated.resources.games_invitation_message
import plantaludum.shared.generated.resources.games_invitation_title
import plantaludum.shared.generated.resources.games_loading
import plantaludum.shared.generated.resources.games_resume_caption
import plantaludum.shared.generated.resources.games_resume_progress
import plantaludum.shared.generated.resources.play_level_custom
import plantaludum.shared.generated.resources.play_result_credits
import plantaludum.shared.generated.resources.play_summary_plants

internal const val GAMES_RESUME_TAG = "games-resume"
internal const val GAMES_FAVORITES_TITLE_TAG = "games-favorites-title"
internal const val GAMES_INVITATION_TAG = "games-invitation"

internal fun favoriteTag(quizId: String) = "games-favorite-$quizId"
internal fun recentQuizTag(quizId: String) = "games-recent-$quizId"
internal fun recentReplayTag(quizId: String) = "games-replay-$quizId"
internal fun recentLoadingTag(quizId: String) = "games-loading-$quizId"

/** The name of a level, or "Custom" for advanced settings. */
@Composable
private fun GameSettings.levelName(): String = when (this) {
    is GameSettings.Level -> stringResource(level.label)
    is GameSettings.Custom -> stringResource(Res.string.play_level_custom)
}

/**
 * A photo of a quiz, or a placeholder when there is none or when it cannot be loaded. It says
 * nothing to a screen reader: the photo of a question must never name its plant, and elsewhere the
 * name of the quiz is next to it.
 */
@Composable
private fun QuizPhoto(photo: PlantPhoto?, modifier: Modifier = Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        if (photo == null) {
            Icon(Lucide.ImageOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
            return@Box
        }
        val painter = rememberAsyncImagePainter(model = displayImageUrl(photo.url))
        val painterState by painter.state.collectAsState()
        Image(painter = painter, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (painterState is AsyncImagePainter.State.Error) {
            Icon(Lucide.ImageOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
        }
    }
}

/**
 * The game to resume: one button that reads the caption, the quiz, the question reached and the
 * level. The photo is one of the question reached, so nothing here names its plant; its credit is
 * over the photo.
 */
@Composable
fun ResumeCard(game: GameInProgress, isChecking: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val loading = stringResource(Res.string.games_loading)
    Card(
        onClick = onClick,
        enabled = !isChecking,
        colors = quizCardColors(),
        modifier = modifier
            .fillMaxWidth()
            .testTag(GAMES_RESUME_TAG)
            .semantics {
                role = Role.Button
                if (isChecking) stateDescription = loading
            },
    ) {
        Box(Modifier.fillMaxWidth().height(RESUME_PHOTO_HEIGHT).clip(CardDefaults.shape)) {
            QuizPhoto(game.photo, Modifier.fillMaxSize())
            game.photo?.let { photo ->
                Text(
                    text = photoCredit(photo),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.6f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(Res.string.games_resume_caption), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                Text(game.quizName, style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                Text(
                    text = stringResource(Res.string.games_resume_progress, game.questionNumber, game.questionCount) +
                        SEPARATOR + game.settings.levelName(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            if (isChecking) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}

/**
 * The colours of a Material filled card, kept while the card is disabled: a card that checks its
 * quiz shows a progress indicator, and must not look unavailable.
 */
@Composable
private fun quizCardColors() = CardDefaults.cardColors().let { it.copy(disabledContainerColor = it.containerColor, disabledContentColor = it.contentColor) }

private val RESUME_PHOTO_HEIGHT = 120.dp
private const val SEPARATOR = " · "

/** The latest favorites in a row of Material cards. The title is a heading and a button that opens the favorites screen. */
@Composable
fun FavoritesSection(
    favorites: List<FavoriteCard>,
    onTitleClick: () -> Unit,
    onFavoriteClick: (quizId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        SectionTitle(
            title = stringResource(Res.string.favorites_title),
            modifier = Modifier
                .testTag(GAMES_FAVORITES_TITLE_TAG)
                .clickable(role = Role.Button, onClick = onTitleClick)
                .heightIn(min = 48.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            trailing = { Icon(Lucide.ChevronRight, contentDescription = null, modifier = Modifier.size(20.dp)) },
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(favorites, key = { it.quizId }) { favorite ->
                Card(
                    onClick = { onFavoriteClick(favorite.quizId) },
                    modifier = Modifier.width(200.dp).testTag(favoriteTag(favorite.quizId)).semantics { role = Role.Button },
                ) {
                    QuizPhoto(favorite.photo, Modifier.fillMaxWidth().height(120.dp).clip(CardDefaults.shape))
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = favorite.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = pluralStringResource(Res.plurals.play_summary_plants, favorite.plantCount, favorite.plantCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** The day of a recent game in words. */
@Composable
private fun RelativeDay.text(): String = when (this) {
    RelativeDay.Today -> stringResource(Res.string.games_day_today)
    RelativeDay.Yesterday -> stringResource(Res.string.games_day_yesterday)
    is RelativeDay.Weekday -> name
    is RelativeDay.Date -> text
}

/**
 * A quiz played recently, as a Material list item. The line is one button that reads the name, the
 * day and the level, and opens the detail of the quiz. The replay button is a second target, which
 * opens the settings of a new game; a progress indicator replaces it while the quiz loads.
 */
@Composable
fun RecentQuizRow(
    recent: RecentQuiz,
    day: RelativeDay,
    isLoading: Boolean,
    onClick: () -> Unit,
    onReplay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loading = stringResource(Res.string.games_loading)
    ListItem(
        headlineContent = { Text(recent.quizName, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(day.text() + SEPARATOR + recent.settings.levelName()) },
        leadingContent = { QuizPhoto(recent.photo, Modifier.size(56.dp).clip(MaterialTheme.shapes.extraSmall)) },
        trailingContent = {
            if (isLoading) {
                // As wide as the button it replaces, so that the texts of the line do not move.
                Box(Modifier.size(48.dp).testTag(recentLoadingTag(recent.quizId)).semantics { contentDescription = loading }, contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            } else {
                IconButton(onClick = onReplay, modifier = Modifier.testTag(recentReplayTag(recent.quizId))) {
                    Icon(Lucide.RotateCw, contentDescription = stringResource(Res.string.games_cd_replay, recent.quizName))
                }
            }
        },
        modifier = modifier.testTag(recentQuizTag(recent.quizId)).clickable(role = Role.Button, onClick = onClick),
    )
}

/**
 * Invitation to a first quiz (Figma `1077:6421`). The shapes hold icons of the app instead of the
 * photos of the mockup, which would each need a credit.
 */
@Composable
fun FirstQuizInvitation(onExplore: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Card(modifier = modifier.fillMaxWidth().testTag(GAMES_INVITATION_TAG)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(colors.primaryContainer).padding(vertical = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(Lucide.Flower, Lucide.Trees, Lucide.Binoculars).forEach { icon ->
                Box(
                    modifier = Modifier.size(80.dp).clip(MaterialTheme.shapes.extraLarge).background(colors.surface),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(36.dp))
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.games_invitation_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(Res.string.games_invitation_message),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onExplore, modifier = Modifier.padding(top = 16.dp)) {
                Text(stringResource(Res.string.games_explore))
            }
        }
    }
}

/** The author and the licence of each small photo of the screen, under the name of its quiz. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizPhotoCredits(credits: List<QuizPhotoCredit>, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.play_result_credits),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            credits.forEach { credit ->
                Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
                    Text(credit.quizName, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = photoCredit(credit.photo),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
